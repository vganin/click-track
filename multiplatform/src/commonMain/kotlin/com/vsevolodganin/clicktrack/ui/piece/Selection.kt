package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.selection_all
import clicktrack.multiplatform.generated.resources.selection_close
import clicktrack.multiplatform.generated.resources.selection_count
import clicktrack.multiplatform.generated.resources.selection_delete
import clicktrack.multiplatform.generated.resources.selection_none
import clicktrack.multiplatform.generated.resources.selection_start
import com.vsevolodganin.clicktrack.ui.theme.controlContainer
import org.jetbrains.compose.resources.stringResource

@Composable
fun SelectionTopBar(
    count: Int,
    isEverythingSelected: Boolean,
    onClose: () -> Unit,
    onToggleAll: () -> Unit,
    deleteConfirmation: String,
    onDelete: () -> Unit,
    onDeleteUnavailable: (() -> Unit)? = null,
    extraAction: @Composable () -> Unit = {},
) {
    var isConfirmingDeletion by rememberSaveable { mutableStateOf(false) }

    DarkTopAppBar(
        title = { Text(stringResource(Res.string.selection_count, count)) },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(imageVector = Icons.Default.Close, contentDescription = stringResource(Res.string.selection_close))
            }
        },
        actions = {
            extraAction()
            SelectAllButton(isEverythingSelected = isEverythingSelected, onClick = onToggleAll)
            IconButton(onClick = onDeleteUnavailable ?: { isConfirmingDeletion = true }) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(Res.string.selection_delete),
                    modifier = Modifier.alpha(if (onDeleteUnavailable == null) 1f else 0.38f),
                )
            }
        },
    )

    if (isConfirmingDeletion) {
        DeleteConfirmationDialog(
            title = deleteConfirmation,
            onConfirm = onDelete,
            onDismiss = { isConfirmingDeletion = false },
        )
    }
}

@Composable
fun SelectAllButton(isEverythingSelected: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = Icons.Default.SelectAll,
            contentDescription = stringResource(if (isEverythingSelected) Res.string.selection_none else Res.string.selection_all),
        )
    }
}

@Composable
fun SelectableCard(
    isSelecting: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onToggleSelection: () -> Unit,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = isSelected,
    shadowElevation: Dp = 0.dp,
    stackSize: Int = 1,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val stackModifier = if (stackSize > 1) {
        Modifier.stackBehind(color = colors.surfaceContainerHighest, edgeColor = colors.outlineVariant)
    } else {
        Modifier
    }

    Surface(
        modifier = modifier.then(stackModifier),
        shape = MaterialTheme.shapes.medium,
        color = if (isHighlighted) colors.controlContainer.compositeOver(colors.background) else colors.surfaceContainerHigh,
        shadowElevation = shadowElevation,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onLongClickLabel = if (isSelecting) null else stringResource(Res.string.selection_start),
                    onLongClick = onToggleSelection,
                    onClick = if (isSelecting) onToggleSelection else onClick,
                )
                .semantics { if (isSelecting) selected = isSelected },
            content = content,
        )
    }
}

private fun Modifier.stackBehind(color: Color, edgeColor: Color) = drawBehind {
    val cornerRadius = CornerRadius(8.dp.toPx())
    for (level in 2 downTo 1) {
        val inset = (level * 6).dp.toPx()
        val cardOffset = Offset(x = inset, y = (level * 3).dp.toPx())
        val cardSize = Size(width = size.width - inset * 2, height = size.height)
        drawRoundRect(color = color, topLeft = cardOffset, size = cardSize, cornerRadius = cornerRadius)
        drawRoundRect(color = edgeColor, topLeft = cardOffset, size = cardSize, cornerRadius = cornerRadius, style = Stroke(1.dp.toPx()))
    }
}

@Composable
fun KeepDraggedItemInPlace(listState: LazyListState, stackLead: Any?, leadIndex: Int, leadOffset: Int) {
    DisposableEffect(stackLead) {
        if (stackLead != null) listState.requestScrollToItem(index = leadIndex, scrollOffset = -leadOffset)
        onDispose {}
    }
}

@Composable
fun SelectionMark(isSelected: Boolean, modifier: Modifier = Modifier, stackSize: Int = 1) {
    val colors = MaterialTheme.colorScheme

    Box(modifier = modifier.size(38.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(color = if (isSelected) colors.onSurface else Color.Transparent, shape = CircleShape)
                .border(width = 2.dp, color = if (isSelected) colors.onSurface else colors.onSurfaceVariant, shape = CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (stackSize > 1) {
                Text(
                    text = stackSize.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.surface,
                )
            } else if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = colors.surface,
                )
            }
        }
    }
}
