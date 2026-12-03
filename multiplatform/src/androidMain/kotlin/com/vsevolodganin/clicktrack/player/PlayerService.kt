package com.vsevolodganin.clicktrack.player

import android.Manifest
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import androidx.annotation.OptIn
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationCompat.FLAG_FOREGROUND_SERVICE
import androidx.core.app.NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE
import androidx.core.app.NotificationCompat.VISIBILITY_PUBLIC
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.res.ResourcesCompat
import androidx.media3.common.Player as Media3Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaStyleNotificationHelper.MediaStyle
import clicktrack.multiplatform.generated.resources.player_service_notification_pause
import clicktrack.multiplatform.generated.resources.player_service_notification_playing_now
import clicktrack.multiplatform.generated.resources.player_service_notification_polyrhythm_title
import clicktrack.multiplatform.generated.resources.player_service_notification_resume
import clicktrack.multiplatform.generated.resources.player_service_notification_stop
import com.vsevolodganin.clicktrack.IntentFactory
import com.vsevolodganin.clicktrack.applicationComponent
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayableId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.multiplatform.R
import com.vsevolodganin.clicktrack.notification.NotificationChannels
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.utils.MultiplatformRes
import com.vsevolodganin.clicktrack.utils.log.Logger
import com.vsevolodganin.clicktrack.utils.string
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.getString

@OptIn(UnstableApi::class)
class PlayerService : Service() {
    companion object {
        fun start(context: Context, id: PlayableId, atProgress: Double?, soundsId: ClickSoundsId?) {
            val arguments = State(id, atProgress, soundsId, isPaused = false)
            val intent = serviceIntent(context).apply {
                action = ACTION_START
                putExtra(EXTRA_START_ARGUMENTS, Json.encodeToString(arguments))
            }
            context.startService(intent)
        }

        fun pause(context: Context) {
            context.startService(
                serviceIntent(context).apply {
                    action = ACTION_PAUSE
                },
            )
        }

        fun resume(context: Context) {
            context.startService(
                serviceIntent(context).apply {
                    action = ACTION_RESUME
                },
            )
        }

        fun stop(context: Context) {
            context.startService(
                serviceIntent(context).apply {
                    action = ACTION_STOP
                },
            )
        }

        fun bind(context: Context, serviceConnection: ServiceConnection) {
            if (!context.bindService(serviceIntent(context), serviceConnection, BIND_AUTO_CREATE)) {
                throw RuntimeException("Wasn't able to connect to player service")
            }
        }

        private fun serviceIntent(context: Context): Intent = Intent(context, PlayerService::class.java)

        private const val EXTRA_START_ARGUMENTS = "start_arguments"
        private const val ACTION_START = "start"
        private const val ACTION_STOP = "stop"
        private const val ACTION_PAUSE = "pause"
        private const val ACTION_RESUME = "resume"

        private const val MEDIA_SESSION_ID = "ClickTrackMediaSession"

        private const val TAG = "PlayerService"
    }

    @Serializable
    private data class State(
        val id: PlayableId,
        val startAtProgress: Double?,
        val soundsId: ClickSoundsId?,
        val isPaused: Boolean,
    )

    private val mediaSessionPlayer by lazy(LazyThreadSafetyMode.NONE) {
        MediaSessionPlayer(
            looper = mainLooper,
            onPlayWhenReadyChange = { playWhenReady -> state.update { it?.copy(isPaused = !playWhenReady) } },
            onStop = { state.value = null },
        )
    }

    private var mediaSession: MediaSession? = null

    private var isNotificationDisplayed = false

    private val pendingIntentFlags by lazy(LazyThreadSafetyMode.NONE) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
    }
    private val stopIntent by lazy(LazyThreadSafetyMode.NONE) {
        PendingIntent.getService(this, 0, serviceIntent(this).apply { action = ACTION_STOP }, pendingIntentFlags)
    }
    private val pauseIntent by lazy(LazyThreadSafetyMode.NONE) {
        PendingIntent.getService(this, 0, serviceIntent(this).apply { action = ACTION_PAUSE }, pendingIntentFlags)
    }
    private val resumeIntent by lazy(LazyThreadSafetyMode.NONE) {
        PendingIntent.getService(this, 0, serviceIntent(this).apply { action = ACTION_RESUME }, pendingIntentFlags)
    }

    private val state = MutableStateFlow<State?>(null)

    @Inject
    private lateinit var scope: CoroutineScope

    @Inject
    private lateinit var player: Player

    @Inject
    private lateinit var playableContentProvider: PlayableContentProvider

    @Inject
    private lateinit var userPreferences: UserPreferencesRepository

    @Inject
    private lateinit var intentFactory: IntentFactory

    @Inject
    private lateinit var notificationManager: NotificationManagerCompat

    @Inject
    private lateinit var notificationChannels: NotificationChannels

    @Inject
    private lateinit var audioFocusManager: AudioFocusManager

    @Inject
    private lateinit var latencyTracker: LatencyTracker

    @Inject
    private lateinit var logger: Logger

    override fun onCreate() {
        super.onCreate()

        applicationComponent.playerServiceComponentFactory
            .create()
            .inject(this)

        initializePlayer()

        latencyTracker.start()
    }

    override fun onDestroy() {
        super.onDestroy()
        releaseMediaSession()
        mediaSessionPlayer.release()
        disposePlayer()
        latencyTracker.stop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> state.value = intent.getStringExtra(EXTRA_START_ARGUMENTS)?.let(Json.Default::decodeFromString)
                ?: throw RuntimeException("No start arguments were supplied")
            ACTION_STOP -> state.value = null
            ACTION_PAUSE -> state.update { it?.copy(isPaused = true) }
            ACTION_RESUME -> state.update { it?.copy(isPaused = false) }
            else -> {
                logger.logError(TAG, "Undefined intent received = $intent, flags = $flags, startId = $startId")
                state.value = null
            }
        }

        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = PlayerServiceBinder(player.playbackState())

    private fun initializePlayer() {
        scope.apply {
            launch { audioFocusComponent() }
            launch { foregroundComponent() }
            launch { playbackComponent() }
        }
    }

    private fun disposePlayer() = scope.cancel()

    private suspend fun audioFocusComponent() {
        combine(
            userPreferences.ignoreAudioFocus.flow,
            audioFocusManager.hasFocus(),
        ) { ignoreAudioFocus, hasFocus -> ignoreAudioFocus || hasFocus }
            .collect { isAllowedToPlay ->
                if (!isAllowedToPlay) {
                    state.emit(null)
                }
            }
    }

    private suspend fun foregroundComponent() {
        state.collectLatest { args ->
            if (args != null) {
                when (val id = args.id) {
                    is ClickTrackId -> {
                        when (val tapIntent = intentFactory.navigate(id)) {
                            null -> stopForeground()
                            else -> {
                                playableContentProvider.clickTrackFlow(id)
                                    .filterNotNull()
                                    .map { it.name }
                                    .distinctUntilChanged()
                                    .collectLatest { name ->
                                        startForeground(
                                            contentText = name,
                                            tapIntent = tapIntent,
                                            isPaused = args.isPaused,
                                        )
                                    }
                            }
                        }
                    }
                    TwoLayerPolyrhythmId -> {
                        playableContentProvider.twoLayerPolyrhythmFlow()
                            .collectLatest { polyrhythm ->
                                startForeground(
                                    contentText = getString(
                                        MultiplatformRes.string.player_service_notification_polyrhythm_title,
                                        polyrhythm.layer1,
                                        polyrhythm.layer2,
                                    ),
                                    tapIntent = intentFactory.navigatePolyrhythms(),
                                    isPaused = args.isPaused,
                                )
                            }
                    }
                }
            } else {
                stopForeground()
            }
        }
    }

    private suspend fun playbackComponent() = coroutineScope {
        launch {
            state.map { it?.isPaused }.distinctUntilChanged().collectLatest { isPaused ->
                when (isPaused) {
                    true -> player.pause()
                    false -> player.resume()
                    null -> Unit
                }
            }
        }

        launch {
            fun State.toPlayerInput() = Player.Input(id, startAtProgress, soundsId)

            state.map { it != null }.distinctUntilChanged().collectLatest { startPlay ->
                if (startPlay && requestAudioFocus()) {
                    player.play(
                        state
                            .filterNotNull()
                            .map(State::toPlayerInput)
                            .distinctUntilChanged(),
                    )
                }

                audioFocusManager.releaseAudioFocus()
                state.emit(null)
            }
        }
    }

    private suspend fun startForeground(contentText: String, tapIntent: Intent, isPaused: Boolean) {
        val launchAppIntent = PendingIntent.getActivity(this, 0, tapIntent, pendingIntentFlags)
        val playingNow = getString(MultiplatformRes.string.player_service_notification_playing_now)

        mediaSessionPlayer.setContent(
            MediaSessionPlayer.Content(
                title = contentText,
                subtitle = playingNow,
                isPaused = isPaused,
            ),
        )
        val session = obtainMediaSession(sessionActivity = launchAppIntent)

        val notificationBuilder = NotificationCompat.Builder(this, notificationChannels.playingNow)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ResourcesCompat.getColor(resources, R.color.blood_red, null))
            .setColorized(true)
            .setContentTitle(playingNow)
            .setContentText(contentText)
            .setContentIntent(launchAppIntent)
            .setDeleteIntent(stopIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(FOREGROUND_SERVICE_IMMEDIATE)
            .setOngoing(true)
            .addAction(R.drawable.ic_notification_stop, getString(MultiplatformRes.string.player_service_notification_stop), stopIntent)
            .run {
                if (isPaused) {
                    addAction(
                        R.drawable.ic_notification_play,
                        getString(MultiplatformRes.string.player_service_notification_resume),
                        resumeIntent,
                    )
                } else {
                    addAction(
                        R.drawable.ic_notification_pause,
                        getString(MultiplatformRes.string.player_service_notification_pause),
                        pauseIntent,
                    )
                }
            }
            .setStyle(
                MediaStyle(session)
                    .setShowActionsInCompactView(0, 1),
            )

        if (isNotificationDisplayed) {
            val notification = notificationBuilder
                .build()
                .apply { flags = flags or FLAG_FOREGROUND_SERVICE }
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                notificationManager.notify(R.id.notification_playing_now, notification)
            }
        } else {
            val notification = notificationBuilder.build()
            startForeground(R.id.notification_playing_now, notification)
            isNotificationDisplayed = true
        }
    }

    private fun stopForeground() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        isNotificationDisplayed = false
        releaseMediaSession()
        mediaSessionPlayer.setContent(null)
    }

    private suspend fun obtainMediaSession(sessionActivity: PendingIntent): MediaSession {
        val session = mediaSession ?: MediaSession.Builder(this, mediaSessionPlayer)
            .setId(MEDIA_SESSION_ID)
            .setMediaButtonPreferences(
                listOf(
                    CommandButton.Builder(CommandButton.ICON_STOP)
                        .setPlayerCommand(Media3Player.COMMAND_STOP)
                        .setDisplayName(getString(MultiplatformRes.string.player_service_notification_stop))
                        .build(),
                ),
            )
            .build()
            .also { mediaSession = it }
        session.setSessionActivity(sessionActivity)
        return session
    }

    private fun releaseMediaSession() {
        mediaSession?.release()
        mediaSession = null
    }

    private fun requestAudioFocus(): Boolean {
        return userPreferences.ignoreAudioFocus.value || audioFocusManager.requestAudioFocus()
    }
}
