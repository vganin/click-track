package com.vsevolodganin.clicktrack.wear

import android.app.Application
import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.metronome.BpmMeter
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.cueAt
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.player.currentCueIndex
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update

@SingleIn(ApplicationScope::class)
@Inject
class WearMetronome(
    private val application: Application,
    private val userPreferences: UserPreferencesRepository,
    private val wearPreferences: WearPreferences,
    private val clickTrackRepository: ClickTrackRepository,
    private val bpmMeter: BpmMeter,
    audioOutputs: AudioOutputs,
) {
    val playback = MutableStateFlow<PlaybackState?>(null)
    val playing = MutableStateFlow<WearMode?>(null)
    val clickTrackStart = MutableStateFlow<ClickTrackStart?>(null)
    val clickTracks: Flow<List<ClickTrackWithDatabaseId>> = clickTrackRepository.getAll()

    val state: Flow<WearMetronomeState> = combine(
        combine(
            userPreferences.metronomeBpm.flow,
            userPreferences.metronomeTimeSignature.flow,
            userPreferences.metronomePattern.flow,
            ::Triple,
        ),
        combine(playing, playback, ::Pair),
        combine(wearPreferences.isSoundOn.flow, userPreferences.selectedSoundsId.flow, ::Pair),
        wearPreferences.isVibrationOn.flow,
        audioOutputs.isAvailable,
    ) { (bpm, timeSignature, pattern), (playing, playback), (isSoundOn, soundsId), isVibrationOn, hasAudioOutput ->
        WearMetronomeState(
            bpm = bpm,
            timeSignature = timeSignature,
            pattern = pattern,
            isPlaying = playing == WearMode.Metronome,
            playback = playback.of(WearMode.Metronome),
            soundsId = soundsId,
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
            isPlaying = playing == WearMode.Polyrhythm,
            playback = playback.of(WearMode.Polyrhythm),
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val shownBpm: Flow<BeatsPerMinute> = playing.flatMapLatest { bpm(it ?: WearMode.Metronome) }

    fun clickTrackState(id: ClickTrackId.Database): Flow<WearClickTrackState?> = combine(
        clickTrackRepository.getById(id),
        playing,
        playback,
        clickTrackStart,
    ) { clickTrack, playing, playback, start ->
        clickTrack ?: return@combine null
        val mode = WearMode.ClickTrack(id)
        WearClickTrackState(
            clickTrack = clickTrack.value,
            isPlaying = playing == mode,
            playback = playback.of(mode),
            start = start?.takeIf { it.id == id },
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun bpm(mode: WearMode): Flow<BeatsPerMinute> = when (mode) {
        WearMode.Metronome -> userPreferences.metronomeBpm.flow
        WearMode.Polyrhythm -> userPreferences.polyrhythm.flow.map { it.bpm }
        is WearMode.ClickTrack -> clickTrackRepository.getById(mode.playableId).filterNotNull().flatMapLatest { (_, clickTrack) ->
            clickTrack.currentCueIndex(playback.map { it.of(mode)?.progressIn(clickTrack.durationInTime) })
                .mapNotNull { clickTrack.cues.getOrNull(it) }
                .map { it.bpm + clickTrack.tempoOffset }
        }
    }.distinctUntilChanged()

    fun startAtCue(id: ClickTrackId.Database, cueIndex: Int) = startAt(id, cueIndex, cueProgress = 0.0)

    fun keepPosition(id: ClickTrackId.Database, clickTrack: ClickTrack) {
        val playback = playback.value.of(WearMode.ClickTrack(id)) ?: return
        val isSeekPending = playback.seekCount != (clickTrackStart.value?.seekCount ?: 0)
        if (isSeekPending) return
        val position = playback.positionIn(clickTrack)
        val cue = clickTrack.cueAt(position)
        if (cue == null || position >= clickTrack.durationInTime || !cue.duration.isPositive()) {
            startAtCue(id, cueIndex = 0)
        } else {
            startAt(id, cue.index, cueProgress = cue.elapsed / cue.duration)
        }
    }

    private fun startAt(id: ClickTrackId.Database, cueIndex: Int, cueProgress: Double) = clickTrackStart.update {
        ClickTrackStart(id, cueIndex, cueProgress, seekCount = (it?.seekCount ?: 0) + 1)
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

    fun setPattern(pattern: NotePattern) {
        userPreferences.metronomePattern.value = pattern
    }

    fun selectSounds(id: ClickSoundsId) {
        userPreferences.selectedSoundsId.value = id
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
