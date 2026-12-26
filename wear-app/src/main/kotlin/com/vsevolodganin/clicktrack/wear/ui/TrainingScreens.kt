package com.vsevolodganin.clicktrack.wear.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Text
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.training_create
import clicktrack.multiplatform.generated.resources.training_end_after_time
import clicktrack.multiplatform.generated.resources.training_end_at_tempo
import clicktrack.multiplatform.generated.resources.training_every
import clicktrack.multiplatform.generated.resources.training_screen_title
import clicktrack.multiplatform.generated.resources.training_slow_down
import clicktrack.multiplatform.generated.resources.training_slow_down_by
import clicktrack.multiplatform.generated.resources.training_speed_up
import clicktrack.multiplatform.generated.resources.training_speed_up_by
import clicktrack.multiplatform.generated.resources.training_starting_tempo
import clicktrack.multiplatform.generated.resources.training_steps
import clicktrack.multiplatform.generated.resources.training_stop_after
import clicktrack.multiplatform.generated.resources.training_stop_at
import com.vsevolodganin.clicktrack.training.TrainingEndingKind
import com.vsevolodganin.clicktrack.training.TrainingMode
import com.vsevolodganin.clicktrack.training.TrainingSettings
import com.vsevolodganin.clicktrack.wear.R
import com.vsevolodganin.clicktrack.wear.TrainingValue
import com.vsevolodganin.clicktrack.wear.WearTrainingState
import org.jetbrains.compose.resources.pluralStringResource as sharedPluralStringResource
import org.jetbrains.compose.resources.stringResource as sharedStringResource

@Composable
fun TrainingScreen(
    state: WearTrainingState,
    onValueClick: (TrainingValue) -> Unit,
    onCreate: () -> Unit,
    listState: TransformingLazyColumnState = rememberTransformingLazyColumnState(),
) {
    EditList(title = sharedStringResource(Res.string.training_screen_title), listState) {
        items(TrainingValue.entries.size) { index ->
            val value = TrainingValue.entries[index]
            EditButton(state.settings.title(value), state.settings.text(value), onClick = { onValueClick(value) })
        }
        item {
            val stepCount = state.clickTrack.cues.size
            val steps = sharedPluralStringResource(Res.plurals.training_steps, stepCount, stepCount)
            Button(
                onClick = onCreate,
                modifier = Modifier.fillMaxWidth(),
                secondaryLabel = { Text("$steps, ${state.clickTrack.durationInTime.clockText()}") },
                label = { Text(sharedStringResource(Res.string.training_create)) },
            )
        }
    }
}

@Composable
fun TrainingValueScreen(settings: TrainingSettings, value: TrainingValue, onChange: (difference: Int) -> Unit, onModeClick: () -> Unit) =
    ValueScreen(
        title = settings.title(value),
        number = when (value) {
            TrainingValue.STARTING_TEMPO -> settings.startingTempo.value.toString()
            TrainingValue.TEMPO_CHANGE -> settings.tempoChange.value.toString()
            TrainingValue.SEGMENT_LENGTH -> settings.segmentLength.number()
            TrainingValue.ENDING -> when (settings.endingKind) {
                TrainingEndingKind.BY_TEMPO -> settings.endingTempo.value.toString()
                TrainingEndingKind.BY_TIME -> settings.endingTime.clockText()
            }
        },
        mode = settings.mode(value),
        onChange = onChange,
        onModeClick = onModeClick,
    )

@Composable
private fun TrainingSettings.title(value: TrainingValue): String = sharedStringResource(
    when (value) {
        TrainingValue.STARTING_TEMPO -> Res.string.training_starting_tempo
        TrainingValue.TEMPO_CHANGE -> when (mode) {
            TrainingMode.INCREASE_TEMPO -> Res.string.training_speed_up_by
            TrainingMode.DECREASE_TEMPO -> Res.string.training_slow_down_by
        }
        TrainingValue.SEGMENT_LENGTH -> Res.string.training_every
        TrainingValue.ENDING -> when (endingKind) {
            TrainingEndingKind.BY_TEMPO -> Res.string.training_stop_at
            TrainingEndingKind.BY_TIME -> Res.string.training_stop_after
        }
    },
)

@Composable
private fun TrainingSettings.text(value: TrainingValue): String = when (value) {
    TrainingValue.STARTING_TEMPO -> stringResource(R.string.wear_tempo, startingTempo.value)
    TrainingValue.TEMPO_CHANGE -> stringResource(R.string.wear_tempo, tempoChange.value)
    TrainingValue.SEGMENT_LENGTH -> segmentLength.text()
    TrainingValue.ENDING -> when (endingKind) {
        TrainingEndingKind.BY_TEMPO -> stringResource(R.string.wear_tempo, endingTempo.value)
        TrainingEndingKind.BY_TIME -> endingTime.clockText()
    }
}

@Composable
private fun TrainingSettings.mode(value: TrainingValue): ValueMode? = when (value) {
    TrainingValue.STARTING_TEMPO -> tapMode()
    TrainingValue.TEMPO_CHANGE -> if (endingKind == TrainingEndingKind.BY_TIME) {
        ValueMode(
            sharedStringResource(
                when (mode) {
                    TrainingMode.INCREASE_TEMPO -> Res.string.training_speed_up
                    TrainingMode.DECREASE_TEMPO -> Res.string.training_slow_down
                },
            ),
        )
    } else {
        null
    }
    TrainingValue.SEGMENT_LENGTH -> segmentLength.unitMode()
    TrainingValue.ENDING -> ValueMode(
        sharedStringResource(
            when (endingKind) {
                TrainingEndingKind.BY_TEMPO -> Res.string.training_end_at_tempo
                TrainingEndingKind.BY_TIME -> Res.string.training_end_after_time
            },
        ),
    )
}
