package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.bpm_value
import clicktrack.multiplatform.generated.resources.play_click_track_repeat
import clicktrack.multiplatform.generated.resources.play_click_track_repeat_cues
import clicktrack.multiplatform.generated.resources.play_click_track_repeat_off
import clicktrack.multiplatform.generated.resources.play_click_track_repeat_track
import clicktrack.multiplatform.generated.resources.play_click_track_section_hint
import clicktrack.multiplatform.generated.resources.play_click_track_section_repeat
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.CueSectionPicker
import com.vsevolodganin.clicktrack.model.tempoText
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_CLICK_TRACK_1
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.ui.theme.controlContainer
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun RepeatSheet(
    isOpened: Boolean,
    clickTrack: ClickTrack,
    section: CueSection?,
    currentCueIndex: () -> Int,
    onLoopChange: (Boolean) -> Unit,
    onSectionChange: (CueSection) -> Unit,
    onDismiss: () -> Unit,
) {
    SlidingBottomSheet(isOpened = isOpened, onDismiss = onDismiss) {
        RepeatSheetContent(
            clickTrack = clickTrack,
            section = section,
            currentCueIndex = remember { currentCueIndex() },
            onLoopChange = {
                onLoopChange(it)
                onDismiss()
            },
            onSectionChange = {
                onSectionChange(it)
                onDismiss()
            },
        )
    }
}

@Composable
private fun RepeatSheetContent(
    clickTrack: ClickTrack,
    section: CueSection?,
    currentCueIndex: Int,
    onLoopChange: (Boolean) -> Unit,
    onSectionChange: (CueSection) -> Unit,
    modifier: Modifier = Modifier,
) {
    var picker by rememberSaveable(stateSaver = CueSectionPickerSaver) { mutableStateOf(section?.let(::CueSectionPicker)) }
    val pickedSection = picker?.section
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = pickedSection?.first ?: currentCueIndex)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(text = stringResource(Res.string.play_click_track_repeat), style = MaterialTheme.typography.titleLarge)
        SegmentedChoice(
            options = RepeatMode.entries,
            selected = when {
                pickedSection != null -> RepeatMode.CUES
                clickTrack.loop -> RepeatMode.TRACK
                else -> RepeatMode.OFF
            },
            onSelect = { mode ->
                when (mode) {
                    RepeatMode.OFF -> {
                        picker = null
                        onLoopChange(false)
                    }
                    RepeatMode.TRACK -> {
                        picker = null
                        onLoopChange(true)
                    }
                    RepeatMode.CUES -> if (picker == null) picker = CueSectionPicker(CueSection(currentCueIndex, currentCueIndex))
                }
            },
            label = { stringResource(it.label) },
        )
        Text(
            text = stringResource(Res.string.play_click_track_section_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyColumn(
            modifier = Modifier.weight(1f, fill = false),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(clickTrack.cues.size) { index ->
                CueRow(
                    clickTrack = clickTrack,
                    index = index,
                    isSelected = pickedSection != null && index in pickedSection.indices,
                    onClick = { picker = (picker ?: CueSectionPicker(CueSection(index, index))).pick(index) },
                )
            }
        }
        PrimarySheetButton(
            text = stringResource(Res.string.play_click_track_section_repeat),
            onClick = { pickedSection?.let(onSectionChange) },
            modifier = Modifier.fillMaxWidth(),
            enabled = pickedSection != null,
        )
    }
}

@Composable
private fun CueRow(clickTrack: ClickTrack, index: Int, isSelected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val cue = clickTrack.cues[index]
    val tempoText = cue.tempoText(clickTrack.tempoOffset)

    Surface(
        selected = isSelected,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (isSelected) colors.inverseSurface else colors.controlContainer,
        contentColor = if (isSelected) colors.inverseOnSurface else colors.onSurface,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = (index + 1).toString(), style = MaterialTheme.typography.bodyMedium)
            Text(
                text = clickTrack.cueDisplayName(index),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TempoText(
                text = listOf(
                    if (cue.finalBpm == cue.bpm) stringResource(Res.string.bpm_value, tempoText) else tempoText,
                    "${cue.timeSignature.noteCount}/${cue.timeSignature.noteValue}",
                ).joinToString(),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

private enum class RepeatMode(val label: StringResource) {
    OFF(Res.string.play_click_track_repeat_off),
    TRACK(Res.string.play_click_track_repeat_track),
    CUES(Res.string.play_click_track_repeat_cues),
}

private val CueSectionPickerSaver = listSaver<CueSectionPicker?, Any>(
    save = { picker -> picker?.let { listOf(it.section.first, it.section.last, it.isPickingLast) }.orEmpty() },
    restore = { (first, last, isPickingLast) -> CueSectionPicker(CueSection(first as Int, last as Int), isPickingLast as Boolean) },
)

@Preview
@Composable
fun RepeatSheetPreview(section: CueSection? = CueSection(1, 2)) = ClickTrackTheme {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(modifier = Modifier.padding(20.dp)) {
            RepeatSheetContent(
                clickTrack = PREVIEW_CLICK_TRACK_1.value,
                section = section,
                currentCueIndex = 0,
                onLoopChange = {},
                onSectionChange = {},
            )
        }
    }
}
