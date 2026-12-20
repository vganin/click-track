package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.calibration_done
import clicktrack.multiplatform.generated.resources.calibration_instruction
import clicktrack.multiplatform.generated.resources.calibration_instruction_done
import clicktrack.multiplatform.generated.resources.calibration_instruction_idle
import clicktrack.multiplatform.generated.resources.calibration_measured_offset
import clicktrack.multiplatform.generated.resources.calibration_offset_explanation
import clicktrack.multiplatform.generated.resources.calibration_progress
import clicktrack.multiplatform.generated.resources.calibration_reset
import clicktrack.multiplatform.generated.resources.calibration_save
import clicktrack.multiplatform.generated.resources.calibration_saved_offset
import clicktrack.multiplatform.generated.resources.calibration_screen_title
import clicktrack.multiplatform.generated.resources.calibration_start
import clicktrack.multiplatform.generated.resources.calibration_start_over
import clicktrack.multiplatform.generated.resources.calibration_tap
import clicktrack.multiplatform.generated.resources.calibration_tap_again
import clicktrack.multiplatform.generated.resources.general_milliseconds
import com.vsevolodganin.clicktrack.calibration.AudioOffsetCalibrationState
import com.vsevolodganin.clicktrack.calibration.AudioOffsetCalibrationViewModel
import com.vsevolodganin.clicktrack.ui.piece.DarkTopAppBarWithBack
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.ui.theme.accentTextColor
import com.vsevolodganin.clicktrack.utils.compose.isSystemInLandscape
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.stringResource

@Composable
fun AudioOffsetCalibrationScreenView(viewModel: AudioOffsetCalibrationViewModel, modifier: Modifier = Modifier) {
    Scaffold(
        topBar = {
            DarkTopAppBarWithBack(
                onBackClick = viewModel::onBackClick,
                title = { Text(stringResource(Res.string.calibration_screen_title)) },
            )
        },
        modifier = modifier,
    ) { paddingValues ->
        val state by viewModel.state.collectAsState()
        if (isSystemInLandscape()) {
            Row(
                modifier = Modifier
                    .padding(paddingValues)
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TapArea(state = state, onTap = viewModel::onTap, modifier = Modifier.weight(1f))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Results(state = state, viewModel = viewModel)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .padding(paddingValues)
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                TapArea(
                    state = state,
                    onTap = viewModel::onTap,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
                Results(state = state, viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun TapArea(state: AudioOffsetCalibrationState, onTap: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = stringResource(
                when {
                    state.isComplete -> Res.string.calibration_instruction_done
                    state.isPlaying -> Res.string.calibration_instruction
                    else -> Res.string.calibration_instruction_idle
                },
            ),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Button(
            onClick = onTap,
            shape = CircleShape,
            modifier = Modifier.size(176.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(
                        when {
                            state.isComplete -> Res.string.calibration_done
                            state.isPlaying -> Res.string.calibration_tap
                            else -> Res.string.calibration_start
                        },
                    ).uppercase(),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (state.isPlaying || state.isComplete) {
                    Text(
                        text = if (state.isComplete) {
                            stringResource(Res.string.calibration_tap_again)
                        } else {
                            stringResource(Res.string.calibration_progress, state.tapCount, state.requiredTapCount)
                        },
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }

        val progressDescription = stringResource(Res.string.calibration_progress, state.tapCount, state.requiredTapCount)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.semantics { contentDescription = progressDescription },
        ) {
            repeat(state.requiredTapCount) { index ->
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(
                            color = if (index <
                                state.tapCount
                            ) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            shape = CircleShape,
                        ),
                )
            }
        }
    }
}

@Composable
private fun Results(state: AudioOffsetCalibrationState, viewModel: AudioOffsetCalibrationViewModel) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            if (state.measuredOffset !=
                                null
                            ) {
                                Res.string.calibration_measured_offset
                            } else {
                                Res.string.calibration_saved_offset
                            },
                        ).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accentTextColor(),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(Res.string.calibration_offset_explanation),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = formatOffset(state.measuredOffset ?: state.savedOffset),
                    fontSize = 26.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }
            if (state.savedOffset != Duration.ZERO && state.measuredOffset == null) {
                TextButton(
                    onClick = viewModel::onResetClick,
                    colors = ButtonDefaults.textButtonColors(contentColor = accentTextColor()),
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(stringResource(Res.string.calibration_reset))
                }
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(
            onClick = viewModel::onStartOverClick,
            enabled = state.tapCount > 0,
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
        ) {
            Text(stringResource(Res.string.calibration_start_over))
        }
        Button(
            onClick = viewModel::onSaveClick,
            enabled = state.measuredOffset != null,
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
        ) {
            Text(stringResource(Res.string.calibration_save))
        }
    }
}

@Composable
internal fun formatOffset(offset: Duration): String {
    val millis = offset.inWholeMilliseconds
    return stringResource(Res.string.general_milliseconds, if (millis > 0) "+$millis" else "$millis")
}

@Preview
@Composable
fun AudioOffsetCalibrationScreenPreview() = ClickTrackTheme {
    AudioOffsetCalibrationScreenView(
        viewModel = object : AudioOffsetCalibrationViewModel {
            override val state: StateFlow<AudioOffsetCalibrationState> = MutableStateFlow(
                AudioOffsetCalibrationState(
                    isPlaying = true,
                    tapCount = 3,
                    requiredTapCount = 8,
                    savedOffset = 40.milliseconds,
                    measuredOffset = null,
                ),
            )

            override fun onBackClick() = Unit

            override fun onTap() = Unit

            override fun onStartOverClick() = Unit

            override fun onSaveClick() = Unit

            override fun onResetClick() = Unit
        },
    )
}
