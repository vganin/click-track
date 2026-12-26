package com.vsevolodganin.clicktrack.wear

import android.app.Application
import android.media.AudioAttributes
import android.os.Build
import android.os.Process
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.utils.coroutine.createSingleThreadCoroutineDispatcher
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.time.Duration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@SingleIn(ApplicationScope::class)
@Inject
class BeatVibrator(
    private val application: Application,
    private val userPreferences: UserPreferencesRepository,
    private val wearPreferences: WearPreferences,
    private val clickTrackRepository: ClickTrackRepository,
) {
    private val dispatcher by lazy {
        createSingleThreadCoroutineDispatcher("ClickTrackVibrator", Process.THREAD_PRIORITY_URGENT_AUDIO)
    }
    private val vibrator by lazy { application.getSystemService(Vibrator::class.java) }

    suspend fun vibrate(mode: WearMode, playback: Flow<PlaybackState?>) = withContext(dispatcher) {
        var beats = emptyList<Beat>()
        val follower = BeatFollower { beatIndex, interval -> vibrate(beats[beatIndex].accent, interval) }
        combine(
            playback.map { state ->
                state?.takeIf { it.id == mode.playableId }
            },
            pattern(mode),
            wearPreferences.isVibrationOn.flow,
            ::Triple,
        )
            .collectLatest { (playback, pattern, isVibrationOn) ->
                val duration = playback?.duration
                if (duration != null && isVibrationOn) {
                    beats = pattern.beats(duration)
                    follower.follow(playback.progress, BeatGrid(duration, beats.map { it.time }, pattern.isRepeated))
                }
            }
    }

    private fun pattern(mode: WearMode): Flow<BeatPattern> = when (mode) {
        WearMode.Metronome -> combine(
            userPreferences.metronomeTimeSignature.flow,
            userPreferences.metronomeBeatAccents.flow,
        ) { timeSignature, accents ->
            BeatPattern.metronome(timeSignature.noteCount, accents)
        }
        WearMode.Polyrhythm -> userPreferences.polyrhythm.flow.map(BeatPattern::polyrhythm)
        is WearMode.ClickTrack -> clickTrackRepository.getById(mode.playableId).filterNotNull().map { BeatPattern.clickTrack(it.value) }
    }

    private fun vibrate(accent: BeatAccent, interval: Duration) {
        val (duration, amplitude) = when (accent) {
            BeatAccent.STRONG -> STRONG_DURATION_MILLIS to STRONG_AMPLITUDE
            BeatAccent.WEAK -> WEAK_DURATION_MILLIS to WEAK_AMPLITUDE
            BeatAccent.MUTED -> return
        }
        val effect = VibrationEffect.createOneShot(minOf(duration, interval.inWholeMilliseconds / 2).coerceAtLeast(1), amplitude)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            vibrateBeforeTiramisu(effect)
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrateBeforeTiramisu(effect: VibrationEffect) = vibrator.vibrate(
        effect,
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build(),
    )

    private companion object {
        const val STRONG_DURATION_MILLIS = 80L
        const val STRONG_AMPLITUDE = 255
        const val WEAK_DURATION_MILLIS = 35L
        const val WEAK_AMPLITUDE = 160
    }
}
