package com.vsevolodganin.clicktrack.ui.piece.soundlibrary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.general_done
import clicktrack.multiplatform.generated.resources.sound_library_delete
import clicktrack.multiplatform.generated.resources.sound_library_edit_title
import clicktrack.multiplatform.generated.resources.sound_library_name
import clicktrack.multiplatform.generated.resources.sound_library_new_title
import clicktrack.multiplatform.generated.resources.sound_library_no_file
import clicktrack.multiplatform.generated.resources.sound_library_pick_file
import clicktrack.multiplatform.generated.resources.sound_library_pitch
import clicktrack.multiplatform.generated.resources.sound_library_pitch_value
import clicktrack.multiplatform.generated.resources.sound_library_replace
import clicktrack.multiplatform.generated.resources.sound_library_same_sound
import clicktrack.multiplatform.generated.resources.sound_library_same_sound_slot
import clicktrack.multiplatform.generated.resources.sound_library_strong_beat_full
import clicktrack.multiplatform.generated.resources.sound_library_untitled
import clicktrack.multiplatform.generated.resources.sound_library_use_strong_sound
import clicktrack.multiplatform.generated.resources.sound_library_volume
import clicktrack.multiplatform.generated.resources.sound_library_weak_beat_full
import clicktrack.multiplatform.generated.resources.sound_library_weak_beat_prompt
import com.vsevolodganin.clicktrack.model.ClickSoundSource
import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.soundlibrary.SoundSlot
import com.vsevolodganin.clicktrack.soundlibrary.UserSoundsItem
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

interface SoundEditorActions {
    fun onPreviewToggle()

    fun onNameChange(name: String)

    fun onFileSelect(type: ClickSoundType)

    fun onSameSoundForWeakBeatChange(isSame: Boolean)

    fun onVolumeChange(type: ClickSoundType, volume: Float)

    fun onPitchChange(type: ClickSoundType, pitch: Int)

    fun onRemove()

    fun onDone()
}

@Composable
fun SoundEditorView(
    item: UserSoundsItem,
    isNew: Boolean,
    actions: SoundEditorActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(if (isNew) Res.string.sound_library_new_title else Res.string.sound_library_edit_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            if (item.canPreview) {
                PreviewButton(
                    isPlaying = item.isPlaying,
                    soundName = item.displayName(),
                    onClick = actions::onPreviewToggle,
                )
            }
        }

        var name by remember(item.id) { mutableStateOf(item.name) }
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                actions.onNameChange(it)
            },
            label = { Text(stringResource(Res.string.sound_library_name)) },
            placeholder = { Text(item.fallbackName ?: stringResource(Res.string.sound_library_untitled)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        SlotEditor(
            item = item,
            type = ClickSoundType.STRONG,
            title = Res.string.sound_library_strong_beat_full,
            actions = actions,
        )

        HorizontalDivider()

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.sound_library_same_sound),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f).padding(end = 16.dp),
            )
            Switch(
                checked = item.isWeakBeatSameAsStrong,
                onCheckedChange = actions::onSameSoundForWeakBeatChange,
                enabled = item.strongBeat.fileName != null,
            )
        }

        if (item.weakBeat.fileName == null && item.strongBeat.fileName != null) {
            WeakBeatPrompt(actions)
        } else {
            SlotEditor(
                item = item,
                type = ClickSoundType.WEAK,
                title = Res.string.sound_library_weak_beat_full,
                actions = actions,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(
                onClick = actions::onRemove,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(stringResource(Res.string.sound_library_delete))
            }
            Button(onClick = actions::onDone) {
                Text(stringResource(Res.string.general_done))
            }
        }
    }
}

@Composable
private fun SlotEditor(
    item: UserSoundsItem,
    type: ClickSoundType,
    title: StringResource,
    actions: SoundEditorActions,
) {
    val slot = item.slot(type)
    val isSameAsStrong = type == ClickSoundType.WEAK && item.isWeakBeatSameAsStrong

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                SlotLabel(type = type, text = stringResource(title), hasError = slot.hasError)
                Text(
                    text = when {
                        isSameAsStrong -> stringResource(Res.string.sound_library_same_sound_slot)
                        else -> slot.fileName ?: stringResource(Res.string.sound_library_no_file)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (slot.hasError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.MiddleEllipsis,
                )
            }
            if (!isSameAsStrong) {
                TextButton(onClick = { actions.onFileSelect(type) }) {
                    Text(
                        stringResource(
                            if (slot.fileName ==
                                null
                            ) {
                                Res.string.sound_library_pick_file
                            } else {
                                Res.string.sound_library_replace
                            },
                        ),
                    )
                }
            }
        }

        if (slot.fileName != null) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                SoundWaveform(
                    peaks = slot.waveform,
                    volume = slot.volume,
                    color = slotColor(type),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            VolumeSlider(slot = slot, onVolumeChange = { actions.onVolumeChange(type, it) })
            PitchSlider(slot = slot, onPitchChange = { actions.onPitchChange(type, it) })
        }
    }
}

@Composable
private fun VolumeSlider(slot: SoundSlot, onVolumeChange: (Float) -> Unit) {
    val sliderState = remember(slot.volume) {
        SliderState(value = slot.volume, trackRange = ClickSoundSource.VOLUME_RANGE)
    }
    val percent = "${(sliderState.value * 100).roundToInt()}%"
    LabeledSlider(label = stringResource(Res.string.sound_library_volume), value = percent) {
        Slider(
            state = sliderState,
            onValueChange = { sliderState.value = it },
            onValueChangeFinished = { onVolumeChange(sliderState.value) },
            colors = sliderColors(),
            modifier = Modifier.semantics { stateDescription = percent },
        )
    }
}

@Composable
private fun PitchSlider(slot: SoundSlot, onPitchChange: (Int) -> Unit) {
    val sliderState = remember(slot.pitch) {
        SliderState(
            value = slot.pitch.toFloat(),
            steps = ClickSoundSource.PITCH_RANGE.count() - 2,
            trackRange = ClickSoundSource.PITCH_RANGE.first.toFloat()..ClickSoundSource.PITCH_RANGE.last.toFloat(),
        )
    }
    val semitones = sliderState.value.roundToInt()
    val formatted = stringResource(Res.string.sound_library_pitch_value, if (semitones > 0) "+$semitones" else "$semitones")
    LabeledSlider(label = stringResource(Res.string.sound_library_pitch), value = formatted) {
        Slider(
            state = sliderState,
            onValueChange = { sliderState.value = it },
            onValueChangeFinished = { onPitchChange(sliderState.value.roundToInt()) },
            colors = sliderColors(),
            modifier = Modifier.semantics { stateDescription = formatted },
        )
    }
}

@Composable
private fun sliderColors() = SliderDefaults.colors(
    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    inactiveTickColor = MaterialTheme.colorScheme.onSurfaceVariant,
    activeTickColor = MaterialTheme.colorScheme.onPrimary,
)

@Composable
private fun LabeledSlider(label: String, value: String, slider: @Composable () -> Unit) {
    Column {
        Row {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        slider()
    }
}

@Composable
private fun WeakBeatPrompt(actions: SoundEditorActions) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SlotLabel(type = ClickSoundType.WEAK, text = stringResource(Res.string.sound_library_weak_beat_full), hasError = false)
            Text(
                text = stringResource(Res.string.sound_library_weak_beat_prompt),
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { actions.onSameSoundForWeakBeatChange(true) }) {
                    Text(stringResource(Res.string.sound_library_use_strong_sound))
                }
                OutlinedButton(
                    onClick = { actions.onFileSelect(ClickSoundType.WEAK) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                ) {
                    Text(stringResource(Res.string.sound_library_pick_file))
                }
            }
        }
    }
}
