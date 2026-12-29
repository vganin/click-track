package com.vsevolodganin.clicktrack.edit

import com.benasher44.uuid.uuid4
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.following
import com.vsevolodganin.clicktrack.model.repeatedSection
import kotlinx.serialization.Serializable

@Serializable
data class EditClickTrackState(
    val name: String,
    val loop: Boolean,
    val tempoOffset: BeatsPerMinuteOffset,
    val cues: List<EditCueState>,
    val section: CueSection? = null,
    val selectedCueId: String? = null,
) {
    val selectedCueIndex: Int get() = cues.indexOfFirst { it.id == selectedCueId }.coerceAtLeast(0)

    val selectedCue: EditCueState? get() = cues.getOrNull(selectedCueIndex)
}

@Serializable
data class EditCueState(
    val id: String = uuid4().toString(),
    val cue: Cue,
)

fun EditClickTrackState.withCues(
    newCues: List<EditCueState>,
    movedIds: Set<String> = emptySet(),
    before: EditClickTrackState = this,
) = copy(
    cues = newCues,
    section = before.section?.following(before.cues.map { it.id }, newCues.map { it.id }, movedIds),
)

fun ClickTrack.toEditState() = EditClickTrackState(
    name = name,
    loop = loop,
    tempoOffset = tempoOffset,
    cues = cues.map { EditCueState(cue = it) },
    section = repeatedSection,
)

fun EditClickTrackState.toClickTrack() = ClickTrack(
    name = name.trim(),
    cues = cues.map { it.cue.copy(name = it.cue.name?.trim()) },
    loop = loop,
    tempoOffset = tempoOffset,
    section = section,
)
