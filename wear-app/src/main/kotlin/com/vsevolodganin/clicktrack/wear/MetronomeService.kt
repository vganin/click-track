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
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.interval
import com.vsevolodganin.clicktrack.multiplatform.R as SharedR
import com.vsevolodganin.clicktrack.player.AudioFocusManager
import com.vsevolodganin.clicktrack.player.LatencyTracker
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.player.Player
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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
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
    private lateinit var wearPreferences: WearPreferences

    @Inject
    private lateinit var notificationManager: NotificationManagerCompat

    private val wakeLock by lazy(LazyThreadSafetyMode.NONE) {
        getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ClickTrack::Metronome")
    }

    private var playback: Job? = null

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
        if (intent?.action == ACTION_STOP) stopSelf() else start()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
        if (wakeLock.isHeld) wakeLock.release()
        metronome.isPlaying.value = false
        metronome.playback.value = null
    }

    private fun start() {
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification(userPreferences.metronomeBpm.value),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
        if (playback != null) return
        wakeLock.acquire()
        metronome.isPlaying.value = true
        playback = scope.launch {
            launch { beatVibrator.vibrate(metronome.playback) }
            launch { keepNotificationUpdated() }
            combine(wearPreferences.isSoundOn.flow, audioOutputs.isAvailable, Boolean::and)
                .distinctUntilChanged()
                .collectLatest { isAudible -> if (isAudible) playWithSound() else playSilently() }
        }
    }

    private suspend fun playWithSound() = playerMutex.withLock {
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
                player.play(flowOf(Player.Input(ClickTrackId.Builtin.Metronome, startAtProgress = barProgress() ?: 0.0, soundsId = null)))
                ensureActive()
                stopSelf()
            }
        } finally {
            latencyTracker.stop()
            audioFocusManager.releaseAudioFocus()
        }
    }

    private suspend fun playSilently() {
        combine(userPreferences.metronomeBpm.flow, userPreferences.metronomeTimeSignature.flow) { bpm, timeSignature ->
            bpm.interval * timeSignature.noteCount
        }
            .distinctUntilChanged()
            .collect { barDuration ->
                metronome.playback.value = PlaybackState(
                    id = ClickTrackId.Builtin.Metronome,
                    progress = PlayProgress(barDuration * (barProgress() ?: 0.0)),
                    duration = barDuration,
                )
            }
    }

    private fun barProgress(): Double? {
        val state = metronome.playback.value ?: return null
        val duration = state.duration?.takeIf(Duration::isPositive) ?: return null
        return (state.progress.realPosition / duration).mod(1.0)
    }

    private suspend fun keepNotificationUpdated() {
        userPreferences.metronomeBpm.flow.drop(1).collectLatest { bpm ->
            delay(NOTIFICATION_UPDATE_DELAY)
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                notificationManager.notify(NOTIFICATION_ID, notification(bpm))
            }
        }
    }

    private fun notification(bpm: BeatsPerMinute): Notification {
        val openIntent = PendingIntent.getActivity(this, 0, Intent(this, WearActivity::class.java), PENDING_INTENT_FLAGS)
        val stopIntent = PendingIntent.getService(this, 0, intent(this).setAction(ACTION_STOP), PENDING_INTENT_FLAGS)
        val tempo = getString(R.string.wear_tempo, bpm.value)
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(SharedR.drawable.ic_notification)
            .setContentTitle(getString(R.string.wear_metronome))
            .setContentText(tempo)
            .setContentIntent(openIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setOngoing(true)
            .addAction(SharedR.drawable.ic_notification_stop, getString(R.string.wear_stop), stopIntent)
        OngoingActivity.Builder(applicationContext, NOTIFICATION_ID, builder)
            .setStaticIcon(SharedR.drawable.ic_notification)
            .setTouchIntent(openIntent)
            .setStatus(Status.forPart(Status.TextPart(tempo)))
            .build()
            .apply(applicationContext)
        return builder.build()
    }

    companion object {
        fun start(context: Context) {
            context.startForegroundService(intent(context))
        }

        fun stop(context: Context) {
            context.stopService(intent(context))
        }

        private fun intent(context: Context) = Intent(context, MetronomeService::class.java)

        private val playerMutex = Mutex()

        private const val ACTION_STOP = "stop"
        private const val CHANNEL_ID = "metronome"
        private const val PENDING_INTENT_FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        private val NOTIFICATION_ID = R.id.notification_metronome
        private val NOTIFICATION_UPDATE_DELAY = 500.milliseconds
    }
}
