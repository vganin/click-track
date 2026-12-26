package com.vsevolodganin.clicktrack.wear.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButton
import androidx.wear.compose.material3.IconButtonDefaults
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.cue_subdivision_straight
import com.vsevolodganin.clicktrack.model.NoteEvent
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.NotePatternGroup
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.ui.piece.subdivisionIcon
import com.vsevolodganin.clicktrack.ui.piece.subdivisionName
import com.vsevolodganin.clicktrack.wear.R
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource as sharedStringResource

@Composable
fun SubdivisionScreen(pattern: NotePattern, timeSignature: TimeSignature, onSelect: (NotePattern) -> Unit) {
    val options = NotePattern.entries.mapNotNull { option -> subdivisionIcon(option, timeSignature)?.let { option to it } }
    val rows = options.groupBy { (option, _) -> option.group }.values.flatMap { it.chunked(OPTIONS_IN_ROW) }

    val selectedRow = rows.indexOfFirst { row -> row.any { (option, _) -> option == pattern } }
    val listState = rememberTransformingLazyColumnState(initialAnchorItemIndex = if (selectedRow > 0) selectedRow + 1 else 0)

    EditList(title = stringResource(R.string.wear_subdivision), listState) {
        items(rows.size) { index ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val sideWeight = (OPTIONS_IN_ROW - rows[index].size) / 2f
                if (sideWeight > 0) Spacer(Modifier.weight(sideWeight))
                rows[index].forEach { (option, icon) ->
                    OptionButton(option, icon, isSelected = option == pattern, onSelect, Modifier.weight(1f))
                }
                if (sideWeight > 0) Spacer(Modifier.weight(sideWeight))
            }
        }
    }
}

@Composable
private fun OptionButton(
    option: NotePattern,
    icon: DrawableResource,
    isSelected: Boolean,
    onSelect: (NotePattern) -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = option.name()
    IconButton(
        onClick = { onSelect(option) },
        modifier = modifier
            .height(48.dp)
            .semantics {
                contentDescription = description
                selected = isSelected
            },
        colors = if (isSelected) IconButtonDefaults.filledIconButtonColors() else tonalIconButtonColors(),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(option.group.iconSize),
        )
    }
}

@Composable
internal fun NotePattern.name(): String {
    val noteCount = events.count { it.type == NoteEvent.Type.NOTE }
    val name = subdivisionName() ?: sharedStringResource(Res.string.cue_subdivision_straight, noteCount)
    return if (group == NotePatternGroup.STRAIGHT || noteCount == 1) name else "$name ×$noteCount"
}

private val NotePatternGroup.iconSize: DpSize
    get() = when (this) {
        NotePatternGroup.QUINTUPLET, NotePatternGroup.SEPTUPLET -> DpSize(60.dp, 40.dp)
        else -> DpSize(32.dp, 32.dp)
    }

private const val OPTIONS_IN_ROW = 2
