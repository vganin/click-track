package com.vsevolodganin.clicktrack.wear

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.wear.ongoing.OngoingActivity
import androidx.wear.ongoing.Status
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.interval
import com.vsevolodganin.clicktrack.model.startOfCue
import com.vsevolodganin.clicktrack.multiplatform.R as SharedR
import com.vsevolodganin.clicktrack.player.AudioFocusManager
import com.vsevolodganin.clicktrack.player.LatencyTracker
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.player.Player
import com.vsevolodganin.clicktrack.player.currentCueIndex
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import dev.zacsweers.metro.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class MetronomeService : Service() {

    private val scope = CoroutineScope(Dispatchers.Main.immediate)

    @Inject
    private lateinit var metronome: WearMetronome

    @Inject
    private lateinit var player: Player

    @Inject
    private lateinit var latencyTracker: LatencyTracker

    @Inject
    private lateinit var audioFocusManager: AudioFocusManager

    @Inject
    private lateinit var audioOutputs: AudioOutputs

    @Inject
    private lateinit var beatVibrator: BeatVibrator

    @Inject
    private lateinit var userPreferences: UserPreferencesRepository

    @Inject
    private lateinit var clickTrackRepository: ClickTrackRepository

    @Inject
    private lateinit var wearPreferences: WearPreferences

    @Inject
    private lateinit var notificationManager: NotificationManagerCompat

    private val wakeLock by lazy(LazyThreadSafetyMode.NONE) {
        getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ClickTrack::Metronome")
    }

    private var playback: Job? = null
    private var currentCueIndex: Int? = null
    private var latestContent: NotificationContent? = null

    override fun onCreate() {
        super.onCreate()
        wearApplication.playerComponent.inject(this)
        notificationManager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(getString(R.string.wear_metronome))
                .build(),
        )
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
        } else {
            start(intent?.getStringExtra(EXTRA_MODE)?.let(WearMode::fromKey) ?: WearMode.Metronome)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
        if (wakeLock.isHeld) wakeLock.release()
        rememberCue()
        metronome.playing.value = null
        metronome.playback.value = null
    }

    private fun start(mode: WearMode) {
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification(latestContent?.takeIf { metronome.playing.value == mode } ?: initialNotificationContent(mode)),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
        if (metronome.playing.value == mode && playback != null) return
        playback?.cancel()
        rememberCue()
        latestContent = null
        metronome.playback.value = null
        if (!wakeLock.isHeld) wakeLock.acquire()
        metronome.playing.value = mode
        playback = scope.launch {
            launch { beatVibrator.vibrate(mode, metronome.playback) }
            launch { keepNotificationUpdated(mode) }
            if (mode is WearMode.ClickTrack) launch { followClickTrack(mode.playableId) }
            combine(wearPreferences.isSoundOn.flow, audioOutputs.isAvailable, Boolean::and)
                .distinctUntilChanged()
                .collectLatest { isAudible -> if (isAudible) playWithSound(mode) else playSilently(mode) }
        }
    }

    private fun rememberCue() {
        val mode = metronome.playing.value as? WearMode.ClickTrack ?: return
        currentCueIndex?.let { metronome.startAtCue(mode.playableId, it) }
        currentCueIndex = null
    }

    private suspend fun playWithSound(mode: WearMode) = playerMutex.withLock {
        if (!audioFocusManager.requestAudioFocus()) {
            stopSelf()
            return@withLock
        }
        latencyTracker.start()
        try {
            coroutineScope {
                launch {
                    audioFocusManager.hasFocus().first { hasFocus -> !hasFocus }
                    stopSelf()
                }
                launch {
                    player.playbackState().filterNotNull().collect(metronome.playback)
                }
                player.play(playerInput(mode))
                ensureActive()
                onEnded(mode)
            }
        } finally {
            latencyTracker.stop()
            audioFocusManager.releaseAudioFocus()
        }
    }

    private suspend fun playerInput(mode: WearMode): Flow<Player.Input> {
        var continuedProgress = progress(mode)
        if (mode !is WearMode.ClickTrack) {
            return flowOf(Player.Input(mode.playableId, startAtProgress = continuedProgress ?: 0.0, soundsId = null))
        }
        return metronome.clickTrackStart.map { start ->
            val clickTrack = clickTrackRepository.getById(mode.playableId).filterNotNull().first().value
            val startAtProgress = continuedProgress ?: (startPosition(mode, clickTrack, start) / clickTrack.durationInTime)
            continuedProgress = null
            Player.Input(mode.playableId, startAtProgress, soundsId = null, seekCount = start?.seekCount ?: 0)
        }
    }

    private suspend fun playSilently(mode: WearMode) = when (mode) {
        WearMode.Metronome -> combine(
            userPreferences.metronomeBpm.flow,
            userPreferences.metronomeTimeSignature.flow,
        ) { bpm, timeSignature ->
            bpm.interval * timeSignature.noteCount
        }.let { repeatSilently(mode, it) }
        WearMode.Polyrhythm -> repeatSilently(mode, userPreferences.polyrhythm.flow.map { it.durationInTime })
        is WearMode.ClickTrack -> playClickTrackSilently(mode)
    }

    private suspend fun repeatSilently(mode: WearMode, barDuration: Flow<Duration>) {
        barDuration.distinctUntilChanged().collect { duration ->
            showSilentPlayback(mode, position = duration * (progress(mode) ?: 0.0), duration)
        }
    }

    private suspend fun playClickTrackSilently(mode: WearMode.ClickTrack) {
        var reachedSeekCount = metronome.clickTrackStart.value?.seekCount
        combine(clickTrackRepository.getById(mode.playableId).filterNotNull(), metronome.clickTrackStart, ::Pair)
            .collectLatest { (clickTrack, start) ->
                val duration = clickTrack.value.durationInTime
                val continuedProgress = progress(mode).takeIf { start?.seekCount == reachedSeekCount }
                val position = continuedProgress?.let { duration * it } ?: startPosition(mode, clickTrack.value, start)
                reachedSeekCount = start?.seekCount
                showSilentPlayback(mode, position, duration)
                if (!clickTrack.value.loop) {
                    delay(duration - position)
                    onEnded(mode)
                }
            }
    }

    private fun showSilentPlayback(mode: WearMode, position: Duration, duration: Duration) {
        metronome.playback.value = PlaybackState(id = mode.playableId, progress = PlayProgress(position), duration = duration)
    }

    private fun startPosition(mode: WearMode.ClickTrack, clickTrack: ClickTrack, start: ClickTrackStart?): Duration =
        clickTrack.startOfCue(with(metronome) { start.cueIndexIn(mode.playableId, clickTrack) })

    private fun progress(mode: WearMode): Double? {
        val state = metronome.playback.value?.takeIf { it.id == mode.playableId } ?: return null
        val duration = state.duration?.takeIf(Duration::isPositive) ?: return null
        return (state.progress.realPosition / duration).mod(1.0)
    }

    private suspend fun followClickTrack(id: ClickTrackId.Database) = clickTrackRepository.getById(id).collectLatest { clickTrack ->
        if (clickTrack == null || clickTrack.value.cues.isEmpty()) {
            stopSelf()
            return@collectLatest
        }
        val progress = metronome.playback.map { state ->
            state?.takeIf { it.id == id }?.progressIn(clickTrack.value.durationInTime)
        }
        clickTrack.value.currentCueIndex(progress.filterNotNull()).collect { currentCueIndex = it }
    }

    private fun onEnded(mode: WearMode) {
        if (mode is WearMode.ClickTrack) currentCueIndex = 0
        stopSelf()
    }

    private suspend fun keepNotificationUpdated(mode: WearMode) {
        val title = when (mode) {
            is WearMode.ClickTrack -> clickTrackRepository.getById(mode.playableId).filterNotNull().map { it.value.name }
            else -> flowOf(initialNotificationContent(mode).title)
        }
        combine(title, metronome.bpm(mode), ::NotificationContent).collectLatest { content ->
            latestContent = content
            delay(NOTIFICATION_UPDATE_DELAY)
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                notificationManager.notify(NOTIFICATION_ID, notification(content))
            }
        }
    }

    private class NotificationContent(val title: String, val bpm: BeatsPerMinute?)

    private fun initialNotificationContent(mode: WearMode) = when (mode) {
        WearMode.Metronome -> NotificationContent(getString(R.string.wear_metronome), userPreferences.metronomeBpm.value)
        WearMode.Polyrhythm -> NotificationContent(getString(R.string.wear_polyrhythm), userPreferences.polyrhythm.value.bpm)
        is WearMode.ClickTrack -> NotificationContent(getString(R.string.wear_click_track), bpm = null)
    }

    private fun notification(content: NotificationContent): Notification {
        val openIntent = PendingIntent.getActivity(this, 0, Intent(this, WearActivity::class.java), PENDING_INTENT_FLAGS)
        val stopIntent = PendingIntent.getService(this, 0, intent(this).setAction(ACTION_STOP), PENDING_INTENT_FLAGS)
        val tempo = content.bpm?.let { getString(R.string.wear_tempo, it.value) }
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(SharedR.drawable.ic_notification)
            .setContentTitle(content.title)
            .setContentText(tempo)
            .setContentIntent(openIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setOngoing(true)
            .addAction(SharedR.drawable.ic_notification_stop, getString(R.string.wear_stop), stopIntent)
        OngoingActivity.Builder(applicationContext, NOTIFICATION_ID, builder)
            .setStaticIcon(SharedR.drawable.ic_notification)
            .setTouchIntent(openIntent)
            .setStatus(Status.forPart(Status.TextPart(tempo ?: content.title)))
            .build()
            .apply(applicationContext)
        return builder.build()
    }

    companion object {
        fun start(context: Context, mode: WearMode) {
            context.startForegroundService(intent(context).putExtra(EXTRA_MODE, mode.key))
        }

        fun stop(context: Context) {
            context.stopService(intent(context))
        }

        private fun intent(context: Context) = Intent(context, MetronomeService::class.java)

        private val playerMutex = Mutex()

        private const val ACTION_STOP = "stop"
        private const val EXTRA_MODE = "mode"
        private const val CHANNEL_ID = "metronome"
        private const val PENDING_INTENT_FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        private val NOTIFICATION_ID = R.id.notification_metronome
        private val NOTIFICATION_UPDATE_DELAY = 500.milliseconds
    }
}
