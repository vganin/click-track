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
import clicktrack.multiplatform.generated.resources.play_click_track_section
import clicktrack.multiplatform.generated.resources.play_click_track_section_hint
import clicktrack.multiplatform.generated.resources.play_click_track_section_repeat
import clicktrack.multiplatform.generated.resources.play_click_track_section_stop
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.CueSectionPicker
import com.vsevolodganin.clicktrack.model.tempoText
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_CLICK_TRACK_1
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.ui.theme.controlContainer
import org.jetbrains.compose.resources.stringResource

@Composable
fun CueSectionSheetContent(
    clickTrack: ClickTrack,
    section: CueSection?,
    currentCueIndex: Int,
    onSectionChange: (CueSection?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var picker by rememberSaveable(stateSaver = CueSectionPickerSaver) {
        mutableStateOf(CueSectionPicker(section ?: CueSection(currentCueIndex, currentCueIndex)))
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = picker.section.first)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = stringResource(Res.string.play_click_track_section), style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(Res.string.play_click_track_section_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f, fill = false),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(clickTrack.cues.size) { index ->
                CueRow(
                    clickTrack = clickTrack,
                    index = index,
                    isSelected = index in picker.section.indices,
                    onClick = { picker = picker.pick(index) },
                )
            }
        }
        SheetButtonRow {
            if (section != null) {
                SecondarySheetButton(
                    text = stringResource(Res.string.play_click_track_section_stop),
                    onClick = { onSectionChange(null) },
                    modifier = Modifier.weight(1f),
                )
            }
            PrimarySheetButton(
                text = stringResource(Res.string.play_click_track_section_repeat),
                onClick = { onSectionChange(picker.section) },
                modifier = Modifier.weight(1f),
            )
        }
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

private val CueSectionPickerSaver = listSaver<CueSectionPicker, Any>(
    save = { listOf(it.section.first, it.section.last, it.isPickingLast) },
    restore = { (first, last, isPickingLast) -> CueSectionPicker(CueSection(first as Int, last as Int), isPickingLast as Boolean) },
)

@Preview
@Composable
fun CueSectionSheetPreview() = ClickTrackTheme {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(modifier = Modifier.padding(20.dp)) {
            CueSectionSheetContent(
                clickTrack = PREVIEW_CLICK_TRACK_1.value,
                section = CueSection(1, 2),
                currentCueIndex = 1,
                onSectionChange = {},
            )
        }
    }
}
