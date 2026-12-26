package com.vsevolodganin.clicktrack.wear

import android.app.Application
import com.vsevolodganin.clicktrack.common.ClickTrackRemover
import com.vsevolodganin.clicktrack.common.NewClickTrackNameSuggester
import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.edit.CueLengthConverter
import com.vsevolodganin.clicktrack.metronome.BpmMeter
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.model.steppedBy
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@SingleIn(ApplicationScope::class)
@Inject
class ClickTrackEditor(
    private val application: Application,
    private val clickTrackRepository: ClickTrackRepository,
    private val clickTrackRemover: ClickTrackRemover,
    private val nameSuggester: NewClickTrackNameSuggester,
    private val bpmMeter: BpmMeter,
) {
    private val dispatcher = Dispatchers.IO.limitedParallelism(1)
    private val scope = CoroutineScope(dispatcher)

    suspend fun create(
        template: String = application.getString(R.string.wear_unnamed_click_track),
        cues: List<Cue> = listOf(DefaultCue),
    ): ClickTrackId.Database = withContext(dispatcher) {
        clickTrackRepository.insert(ClickTrack(name = nameSuggester.suggest(template), cues = cues, loop = false))
    }

    fun remove(id: ClickTrackId.Database) {
        scope.launch { clickTrackRemover.remove(listOf(id)) }
    }

    fun edit(id: ClickTrackId.Database, transform: (ClickTrack) -> ClickTrack) {
        scope.launch { clickTrackRepository.edit(id, transform) }
    }

    fun addCue(id: ClickTrackId.Database) = editCues(id) { it + (it.lastOrNull()?.copy(name = null) ?: DefaultCue) }

    fun duplicateCue(id: ClickTrackId.Database, index: Int) = editCues(id) { cues ->
        val cue = cues.getOrNull(index) ?: return@editCues cues
        cues.take(index + 1) + cue + cues.drop(index + 1)
    }

    fun removeCue(id: ClickTrackId.Database, index: Int) = editCues(id) { cues ->
        if (cues.size > 1) cues.filterIndexed { cueIndex, _ -> cueIndex != index } else cues
    }

    fun moveCue(id: ClickTrackId.Database, from: Int, to: Int) = editCues(id) { cues ->
        if (from in cues.indices && to in cues.indices) cues.toMutableList().apply { add(to, removeAt(from)) } else cues
    }

    fun editCue(id: ClickTrackId.Database, index: Int, transform: (Cue) -> Cue) = editCues(id) { cues ->
        cues.mapIndexed { cueIndex, cue -> if (cueIndex == index) transform(cue) else cue }
    }

    fun tapTempo(id: ClickTrackId.Database, index: Int) {
        bpmMeter.addTap()
        bpmMeter.calculateBpm()?.let { bpm -> editCue(id, index) { it.copy(bpm = bpm) } }
    }

    private fun editCues(id: ClickTrackId.Database, transform: (List<Cue>) -> List<Cue>) =
        edit(id) { it.copy(cues = transform(it.cues)) }
}

enum class CueValue {
    TEMPO,
    TIME_SIGNATURE,
    LENGTH,
}

fun Cue.changed(value: CueValue, difference: Int): Cue = when (value) {
    CueValue.TEMPO -> copy(bpm = bpm + BeatsPerMinuteOffset(difference))
    CueValue.TIME_SIGNATURE -> {
        val noteCount = (timeSignature.noteCount + difference).coerceIn(NOTE_COUNT_RANGE)
        copy(timeSignature = timeSignature.copy(noteCount = noteCount))
    }
    CueValue.LENGTH -> copy(duration = duration.steppedBy(difference))
}

fun Cue.withNextNoteValue(): Cue {
    val nextIndex = (NOTE_VALUES.indexOf(timeSignature.noteValue) + 1) % NOTE_VALUES.size
    return copy(timeSignature = timeSignature.copy(noteValue = NOTE_VALUES[nextIndex]))
}

fun Cue.withNextLengthUnit(converter: CueLengthConverter): Cue {
    val types = CueDuration.Type.entries
    val nextType = types[(types.indexOf(duration.type) + 1) % types.size]
    return copy(duration = converter.convert(cueId = "", duration, nextType, bpm, timeSignature))
}

private val NOTE_COUNT_RANGE = 1..32
private val NOTE_VALUES = listOf(1, 2, 4, 8, 16, 32)
