package com.vsevolodganin.clicktrack.wear

import android.app.Application
import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.metronome.BpmMeter
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine

@SingleIn(ApplicationScope::class)
@Inject
class WearMetronome(
    private val application: Application,
    private val userPreferences: UserPreferencesRepository,
    private val wearPreferences: WearPreferences,
    private val bpmMeter: BpmMeter,
    audioOutputs: AudioOutputs,
) {
    val playback = MutableStateFlow<PlaybackState?>(null)
    val playing = MutableStateFlow<WearMode?>(null)

    val state: Flow<WearMetronomeState> = combine(
        combine(userPreferences.metronomeBpm.flow, userPreferences.metronomeTimeSignature.flow, ::Pair),
        combine(playing, playback, ::Pair),
        wearPreferences.isSoundOn.flow,
        wearPreferences.isVibrationOn.flow,
        audioOutputs.isAvailable,
    ) { (bpm, timeSignature), (playing, playback), isSoundOn, isVibrationOn, hasAudioOutput ->
        WearMetronomeState(
            bpm = bpm,
            beatCount = timeSignature.noteCount,
            isPlaying = playing == WearMode.METRONOME,
            playback = playback.of(WearMode.METRONOME),
            isSoundOn = isSoundOn,
            isVibrationOn = isVibrationOn,
            hasAudioOutput = hasAudioOutput,
        )
    }

    val polyrhythmState: Flow<WearPolyrhythmState> = combine(
        userPreferences.polyrhythm.flow,
        playing,
        playback,
    ) { polyrhythm, playing, playback ->
        WearPolyrhythmState(
            polyrhythm = polyrhythm,
            isPlaying = playing == WearMode.POLYRHYTHM,
            playback = playback.of(WearMode.POLYRHYTHM),
        )
    }

    fun togglePlay(mode: WearMode) {
        if (playing.value == mode) MetronomeService.stop(application) else MetronomeService.start(application, mode)
    }

    fun changeTempo(difference: Int) = userPreferences.metronomeBpm.edit { it + BeatsPerMinuteOffset(difference) }

    fun tapTempo() {
        bpmMeter.addTap()
        bpmMeter.calculateBpm()?.let { userPreferences.metronomeBpm.value = it }
    }

    fun setBeatCount(beatCount: Int) = userPreferences.metronomeTimeSignature.edit {
        it.copy(noteCount = beatCount.coerceIn(BEAT_COUNT_RANGE))
    }

    fun changePolyrhythmTempo(difference: Int) = userPreferences.polyrhythm.edit {
        it.copy(bpm = it.bpm + BeatsPerMinuteOffset(difference))
    }

    fun changeLayer1(difference: Int) = userPreferences.polyrhythm.edit {
        it.copy(layer1 = (it.layer1 + difference).coerceIn(TwoLayerPolyrhythm.VALID_LAYER_RANGE))
    }

    fun changeLayer2(difference: Int) = userPreferences.polyrhythm.edit {
        it.copy(layer2 = (it.layer2 + difference).coerceIn(TwoLayerPolyrhythm.VALID_LAYER_RANGE))
    }

    fun setSoundOn(isOn: Boolean) = wearPreferences.isSoundOn.set(isOn)

    fun setVibrationOn(isOn: Boolean) = wearPreferences.isVibrationOn.set(isOn)

    private fun PlaybackState?.of(mode: WearMode): PlaybackState? = takeIf { it?.id == mode.playableId }

    companion object {
        val BEAT_COUNT_RANGE = 1..16
    }
}
