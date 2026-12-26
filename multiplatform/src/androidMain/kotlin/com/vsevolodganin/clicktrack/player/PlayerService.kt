package com.vsevolodganin.clicktrack.player

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.annotation.OptIn
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSession
import com.google.common.util.concurrent.ListenableFuture
import com.vsevolodganin.clicktrack.IntentFactory
import com.vsevolodganin.clicktrack.applicationComponent
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.CuePosition
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.PlayableId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.model.cueAt
import com.vsevolodganin.clicktrack.model.nextCueIndex
import com.vsevolodganin.clicktrack.model.previousCueIndex
import com.vsevolodganin.clicktrack.model.startOfCue
import com.vsevolodganin.clicktrack.multiplatform.R
import com.vsevolodganin.clicktrack.notification.NotificationChannels
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.utils.log.Logger
import dev.zacsweers.metro.Inject
import kotlin.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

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

        fun startMetronomeIntent(context: Context): Intent = serviceIntent(context).setAction(ACTION_START_METRONOME)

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

        fun previousCue(context: Context) {
            context.startService(
                serviceIntent(context).apply {
                    action = ACTION_PREVIOUS_CUE
                },
            )
        }

        fun nextCue(context: Context) {
            context.startService(
                serviceIntent(context).apply {
                    action = ACTION_NEXT_CUE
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
        private const val ACTION_START_METRONOME = "start_metronome"
        private const val ACTION_STOP = "stop"
        private const val ACTION_PAUSE = "pause"
        private const val ACTION_RESUME = "resume"
        private const val ACTION_PREVIOUS_CUE = "previous_cue"
        private const val ACTION_NEXT_CUE = "next_cue"
        private const val ACTION_SLOWER = "slower"
        private const val ACTION_FASTER = "faster"

        private const val MEDIA_SESSION_ID = "ClickTrackMediaSession"

        private const val TAG = "PlayerService"
    }

    @Serializable
    private data class State(
        val id: PlayableId,
        val startAtProgress: Double?,
        val soundsId: ClickSoundsId?,
        val isPaused: Boolean,
        val seekCount: Int = 0,
    )

    private val mediaSessionPlayer by lazy(LazyThreadSafetyMode.NONE) {
        MediaSessionPlayer(
            looper = mainLooper,
            onPlayWhenReadyChange = { playWhenReady -> state.update { it?.copy(isPaused = !playWhenReady) } },
            onPreviousCue = ::seekToPreviousCue,
            onNextCue = ::seekToNextCue,
            onStop = { state.value = null },
        )
    }

    private val mediaArtworkLoader = MediaArtworkLoader()
    private var mediaSession: MediaSession? = null
    private var mediaNotificationController: ListenableFuture<MediaController>? = null

    private var foregroundNotificationId: Int? = null

    private val pendingIntentFlags by lazy(LazyThreadSafetyMode.NONE) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
    }
    private val controlIntents by lazy(LazyThreadSafetyMode.NONE) {
        PlayingNowAction.entries.associateWith { action ->
            val intent = serviceIntent(this).setAction(
                when (action) {
                    PlayingNowAction.PREVIOUS_CUE -> ACTION_PREVIOUS_CUE
                    PlayingNowAction.NEXT_CUE -> ACTION_NEXT_CUE
                    PlayingNowAction.SLOWER -> ACTION_SLOWER
                    PlayingNowAction.FASTER -> ACTION_FASTER
                    PlayingNowAction.PAUSE -> ACTION_PAUSE
                    PlayingNowAction.RESUME -> ACTION_RESUME
                    PlayingNowAction.STOP -> ACTION_STOP
                },
            )
            PendingIntent.getService(this, 0, intent, pendingIntentFlags)
        }
    }

    private val state = MutableStateFlow<State?>(null)
    private var seekCount = 0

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
    private lateinit var playingNow: PlayingNow

    @Inject
    private lateinit var logger: Logger

    override fun onCreate() {
        super.onCreate()

        applicationComponent.playerServiceComponentFactory
            .create()
            .inject(this)

        notificationManager.cancel(R.id.notification_player)
        initializePlayer()

        latencyTracker.start()
    }

    override fun onDestroy() {
        super.onDestroy()
        notificationManager.cancel(R.id.notification_player)
        playingNow.set(null)
        releaseMediaSession()
        mediaSessionPlayer.release()
        disposePlayer()
        latencyTracker.stop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val arguments = intent.getStringExtra(EXTRA_START_ARGUMENTS)?.let { Json.decodeFromString<State>(it) }
                    ?: throw RuntimeException("No start arguments were supplied")
                start(arguments)
            }
            ACTION_START_METRONOME -> {
                enterForeground()
                start(State(ClickTrackId.Builtin.Metronome, startAtProgress = null, soundsId = null, isPaused = false))
            }
            ACTION_STOP -> state.value = null
            ACTION_PAUSE -> state.update { it?.copy(isPaused = true) }
            ACTION_RESUME -> state.update { it?.copy(isPaused = false) }
            ACTION_PREVIOUS_CUE -> seekToPreviousCue()
            ACTION_NEXT_CUE -> seekToNextCue()
            ACTION_SLOWER -> changeTempo(-PLAYING_NOW_TEMPO_STEP)
            ACTION_FASTER -> changeTempo(PLAYING_NOW_TEMPO_STEP)
            else -> {
                logger.logError(TAG, "Undefined intent received = $intent, flags = $flags, startId = $startId")
                state.value = null
            }
        }

        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = PlayerServiceBinder(player.playbackState())

    private fun start(arguments: State) {
        state.update { previous ->
            arguments.copy(seekCount = if (arguments.startAtProgress == null) previous?.seekCount ?: seekCount else ++seekCount)
        }
    }

    private fun enterForeground() {
        if (foregroundNotificationId != null) return
        val controls = userPreferences.playbackControls.value.orAvailable()
        showForegroundNotification(
            id = if (controls.showsNotification) R.id.notification_playing_now else R.id.notification_player,
            notification = startingNotification(this, notificationChannels.playingNow),
        )
    }

    private fun initializePlayer() {
        scope.apply {
            launch { audioFocusComponent() }
            launch { foregroundComponent() }
            launch { mediaSessionProgressComponent() }
            launch { playbackComponent() }
            launch { playingNowComponent() }
            launch { player.keepSelectedSoundsReady() }
        }
    }

    private fun disposePlayer() = scope.cancel()

    private fun seekToPreviousCue() = seekToCue { it.previousCueIndex() }

    private fun seekToNextCue() = seekToCue { nextCueIndex(it.index) }

    private fun seekToCue(selectCue: ClickTrack.(CuePosition) -> Int?) {
        val id = state.value?.id as? ClickTrackId ?: return
        scope.launch {
            val clickTrack = playableContentProvider.clickTrackFlow(id).first() ?: return@launch
            val duration = clickTrack.durationInTime.takeIf(Duration::isPositive) ?: return@launch
            val currentPosition = progressOf(id).first()?.realPosition ?: return@launch
            val cueIndex = clickTrack.cueAt(currentPosition)?.let { clickTrack.selectCue(it) } ?: return@launch
            state.update { current ->
                if (current?.id == id) {
                    current.copy(
                        startAtProgress = clickTrack.startOfCue(cueIndex) / duration,
                        seekCount = ++seekCount,
                    )
                } else {
                    current
                }
            }
        }
    }

    private fun changeTempo(difference: Int) = userPreferences.changeTempo(state.value?.id, difference)

    private fun progressOf(id: PlayableId): Flow<PlayProgress?> {
        return player.playbackState().map { playbackState -> playbackState?.takeIf { it.id == id }?.progress }
    }

    private suspend fun audioFocusComponent() {
        combine(
            userPreferences.playsWithOtherAudioFlow,
            audioFocusManager.hasFocus(),
        ) { playsWithOtherAudio, hasFocus -> playsWithOtherAudio || hasFocus }
            .dropWhile { isAllowedToPlay -> !isAllowedToPlay }
            .collect { isAllowedToPlay ->
                if (!isAllowedToPlay) {
                    state.emit(null)
                }
            }
    }

    private suspend fun foregroundComponent() {
        val controlsFlow = userPreferences.playbackControls.flow.map { it.orAvailable() }
        state.combine(controlsFlow, ::Pair).collectLatest { (args, controls) ->
            val id = args?.id
            val tapIntent = when (id) {
                null -> null
                is ClickTrackId -> intentFactory.navigate(id)
                TwoLayerPolyrhythmId -> intentFactory.navigatePolyrhythms()
            }
            if (id == null || tapIntent == null) {
                if (state.value == null) stopForeground()
            } else {
                notificationContent(id, args.isPaused)
                    .distinctUntilChanged()
                    .collectLatest { content -> startForeground(content, tapIntent, controls) }
            }
        }
    }

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun mediaSessionProgressComponent() {
        state.map { it?.id }
            .distinctUntilChanged()
            .flatMapLatest { id -> if (id == null) flowOf(null) else progressOf(id) }
            .collect(mediaSessionPlayer::setProgress)
    }

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    private fun notificationContent(id: PlayableId, isPaused: Boolean): Flow<PlayingNowNotificationContent> = when (id) {
        ClickTrackId.Builtin.Metronome ->
            playableContentProvider.clickTrackFlow(ClickTrackId.Builtin.Metronome)
                .filterNotNull()
                .map { metronomeNotificationContent(it, isPaused) }
        is ClickTrackId ->
            playableContentProvider.clickTrackFlow(id)
                .filterNotNull()
                .flatMapLatest { clickTrack ->
                    clickTrack.currentCueIndex(progressOf(id))
                        .map { clickTrackNotificationContent(clickTrack, it, isPaused) }
                }
        TwoLayerPolyrhythmId ->
            playableContentProvider.twoLayerPolyrhythmFlow()
                .map { polyrhythmNotificationContent(it, isPaused) }
    }

    private suspend fun playbackComponent() = coroutineScope {
        launch {
            fun State.toPlayerInput() = Player.Input(id, startAtProgress, soundsId, seekCount, isPaused)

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
                if (foregroundNotificationId != null) stopForeground()
            }
        }
    }

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun playingNowComponent() {
        state.map { state -> state?.let { it.id to it.isPaused } }
            .distinctUntilChanged()
            .flatMapLatest { playing ->
                if (playing == null) {
                    flowOf(null)
                } else {
                    val (id, isPaused) = playing
                    playableContentProvider.playingNowItem(id, isPaused, progressOf(id))
                }
            }
            .collect(playingNow::set)
    }

    private suspend fun startForeground(content: PlayingNowNotificationContent, tapIntent: Intent, controls: PlaybackControls) {
        val launchAppIntent = PendingIntent.getActivity(this, 0, tapIntent, pendingIntentFlags)
        val artwork = if (controls.showsPlayer) mediaArtworkLoader.load(content.artwork) else null

        mediaSessionPlayer.setContent(
            MediaSessionPlayer.Content(
                title = content.title,
                subtitle = content.text,
                isPaused = content.isPaused,
                canChangeCue = controls.showsPlayer && content.track != null,
                artwork = artwork,
                duration = content.track?.takeIf { controls.showsPlayer }?.clickTrack?.durationInTime,
            ),
        )
        val session = obtainMediaSession(
            sessionActivity = launchAppIntent,
            buttons = content.mediaButtons(showsPlayer = controls.showsPlayer),
        )

        val playerNotification = if (controls.showsPlayer) {
            playerNotificationBuilder(
                context = this,
                channelId = notificationChannels.playingNow,
                content = content,
                contentIntent = launchAppIntent,
                actionIntents = controlIntents,
                sessionToken = session.platformToken,
                artwork = artwork?.bitmap,
            ).build()
        } else {
            null
        }

        if (controls.showsNotification) {
            val notification = playingNowNotificationBuilder(
                context = this,
                channelId = notificationChannels.playingNow,
                content = content,
                contentIntent = launchAppIntent,
                actionIntents = controlIntents,
            ).build()
            showForegroundNotification(R.id.notification_playing_now, notification)
            if (playerNotification != null) {
                showNotification(R.id.notification_player, playerNotification)
            } else {
                notificationManager.cancel(R.id.notification_player)
            }
        } else if (playerNotification != null) {
            showForegroundNotification(R.id.notification_player, playerNotification)
        }
    }

    private fun showForegroundNotification(id: Int, notification: Notification) {
        if (foregroundNotificationId == id) {
            showNotification(id, notification.apply { flags = flags or Notification.FLAG_FOREGROUND_SERVICE })
        } else {
            startForeground(id, notification)
            foregroundNotificationId = id
        }
    }

    private fun showNotification(id: Int, notification: Notification) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            notificationManager.notify(id, notification)
        }
    }

    private fun stopForeground() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        foregroundNotificationId = null
        notificationManager.cancel(R.id.notification_player)
        releaseMediaSession()
        mediaSessionPlayer.setContent(null)
    }

    private fun obtainMediaSession(sessionActivity: PendingIntent, buttons: List<CommandButton>): MediaSession {
        val session = mediaSession ?: MediaSession.Builder(this, mediaSessionPlayer)
            .setId(MEDIA_SESSION_ID)
            .setBitmapLoader(mediaArtworkLoader)
            .setCallback(MediaSessionCallback(onTempoChange = ::changeTempo))
            .build()
            .also {
                mediaSession = it
                mediaNotificationController = connectMediaNotificationController(it)
            }
        session.setSessionActivity(sessionActivity)
        if (session.mediaButtonPreferences != buttons) {
            session.setMediaButtonPreferences(buttons)
        }
        return session
    }

    private fun connectMediaNotificationController(session: MediaSession): ListenableFuture<MediaController> {
        return MediaController.Builder(this, session.token)
            .setConnectionHints(Bundle().apply { putBoolean(MediaController.KEY_MEDIA_NOTIFICATION_CONTROLLER_FLAG, true) })
            .setApplicationLooper(mainLooper)
            .buildAsync()
    }

    private fun releaseMediaSession() {
        mediaNotificationController?.let(MediaController::releaseFuture)
        mediaNotificationController = null
        mediaSession?.release()
        mediaSession = null
    }

    private fun requestAudioFocus(): Boolean {
        return userPreferences.playsWithOtherAudio || audioFocusManager.requestAudioFocus()
    }
}
