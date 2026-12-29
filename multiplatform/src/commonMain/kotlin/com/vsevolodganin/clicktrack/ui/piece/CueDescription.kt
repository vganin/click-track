package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.runtime.Composable
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.cue_duration_beats
import clicktrack.multiplatform.generated.resources.cue_duration_measures
import clicktrack.multiplatform.generated.resources.cue_duration_time
import clicktrack.multiplatform.generated.resources.cue_length_beats
import clicktrack.multiplatform.generated.resources.cue_length_measures
import clicktrack.multiplatform.generated.resources.cue_subdivision_displaced
import clicktrack.multiplatform.generated.resources.cue_subdivision_quintuplets
import clicktrack.multiplatform.generated.resources.cue_subdivision_septuplets
import clicktrack.multiplatform.generated.resources.cue_subdivision_straight
import clicktrack.multiplatform.generated.resources.cue_subdivision_triplets
import clicktrack.multiplatform.generated.resources.cue_vamp
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.NotePatternGroup
import com.vsevolodganin.clicktrack.utils.time.toClockString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun Cue.description(): String = listOfNotNull(
    duration.description(),
    "${timeSignature.noteCount}/${timeSignature.noteValue}",
    pattern.subdivisionName(),
    if (isVamp) stringResource(Res.string.cue_vamp) else null,
).joinToString()

@Composable
fun CueDuration.description(): String = when (this) {
    is CueDuration.Beats -> pluralStringResource(Res.plurals.cue_length_beats, value, value)
    is CueDuration.Measures -> pluralStringResource(Res.plurals.cue_length_measures, value, value)
    is CueDuration.Time -> value.toClockString()
}

fun CueDuration.displayValue(): String = when (this) {
    is CueDuration.Beats -> value.toString()
    is CueDuration.Measures -> value.toString()
    is CueDuration.Time -> value.toClockString()
}

val CueDuration.inputFormat: NumberInputFormat
    get() = when (this) {
        is CueDuration.Beats, is CueDuration.Measures -> NumberInputFormat.COUNT
        is CueDuration.Time -> NumberInputFormat.CLOCK
    }

val CUE_DURATION_TYPES = listOf(CueDuration.Type.MEASURES, CueDuration.Type.BEATS, CueDuration.Type.TIME)

@Composable
fun CueDuration.Type.displayName(): String = stringResource(
    when (this) {
        CueDuration.Type.MEASURES -> Res.string.cue_duration_measures
        CueDuration.Type.BEATS -> Res.string.cue_duration_beats
        CueDuration.Type.TIME -> Res.string.cue_duration_time
    },
)

@Composable
private fun NotePattern.subdivisionName(): String? = when (group) {
    NotePatternGroup.STRAIGHT -> events.size.takeIf { it > 1 }?.let { stringResource(Res.string.cue_subdivision_straight, it) }
    NotePatternGroup.TRIPLET -> stringResource(Res.string.cue_subdivision_triplets)
    NotePatternGroup.QUINTUPLET -> stringResource(Res.string.cue_subdivision_quintuplets)
    NotePatternGroup.SEPTUPLET -> stringResource(Res.string.cue_subdivision_septuplets)
    NotePatternGroup.DISPLACED -> stringResource(Res.string.cue_subdivision_displaced)
}
