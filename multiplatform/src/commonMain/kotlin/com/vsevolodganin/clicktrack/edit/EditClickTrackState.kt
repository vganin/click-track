package com.vsevolodganin.clicktrack.edit

import com.benasher44.uuid.uuid4
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.asTimeGiven
import com.vsevolodganin.clicktrack.model.bpm
import kotlin.time.Duration
import kotlinx.serialization.Serializable

@Serializable
data class EditClickTrackState(
    val id: ClickTrackId.Database,
    val name: String,
    val loop: Boolean,
    val tempoOffset: BeatsPerMinuteOffset,
    val cues: List<EditCueState>,
    val showForwardButton: Boolean,
)

@Serializable
data class EditCueState(
    val id: String = uuid4().toString(),
    val displayPosition: String,
    val name: String,
    val bpm: Int,
    val timeSignature: TimeSignature,
    val activeDurationType: CueDuration.Type,
    val beats: CueDuration.Beats,
    val measures: CueDuration.Measures,
    val time: CueDuration.Time,
    val pattern: NotePattern,
    val errors: Set<Error>,
) {
    enum class Error {
        BPM,
    }

    val duration: CueDuration
        get() = when (activeDurationType) {
            CueDuration.Type.BEATS -> beats
            CueDuration.Type.MEASURES -> measures
            CueDuration.Type.TIME -> time
        }
}

fun EditCueState.durationAsTime(tempoOffset: BeatsPerMinuteOffset): Duration = duration.asTimeGiven(bpm.bpm + tempoOffset, timeSignature)

val EditClickTrackState.totalDuration: Duration
    get() = cues.fold(Duration.ZERO) { total, cue -> total + cue.durationAsTime(tempoOffset) }
