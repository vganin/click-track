package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.bpm_value
import clicktrack.multiplatform.generated.resources.delete_confirmation
import clicktrack.multiplatform.generated.resources.general_pause
import clicktrack.multiplatform.generated.resources.general_play
import clicktrack.multiplatform.generated.resources.general_stop
import clicktrack.multiplatform.generated.resources.metronome_bpm_label
import clicktrack.multiplatform.generated.resources.metronome_subdivision
import clicktrack.multiplatform.generated.resources.play_click_track_bar_position
import clicktrack.multiplatform.generated.resources.play_click_track_continue
import clicktrack.multiplatform.generated.resources.play_click_track_continue_to
import clicktrack.multiplatform.generated.resources.play_click_track_count_in
import clicktrack.multiplatform.generated.resources.play_click_track_cue_position
import clicktrack.multiplatform.generated.resources.play_click_track_delete
import clicktrack.multiplatform.generated.resources.play_click_track_delete_description
import clicktrack.multiplatform.generated.resources.play_click_track_duplicate
import clicktrack.multiplatform.generated.resources.play_click_track_duplicate_description
import clicktrack.multiplatform.generated.resources.play_click_track_edit
import clicktrack.multiplatform.generated.resources.play_click_track_end
import clicktrack.multiplatform.generated.resources.play_click_track_export_to_audio_file
import clicktrack.multiplatform.generated.resources.play_click_track_export_to_audio_file_description
import clicktrack.multiplatform.generated.resources.play_click_track_more
import clicktrack.multiplatform.generated.resources.play_click_track_next
import clicktrack.multiplatform.generated.resources.play_click_track_next_bar
import clicktrack.multiplatform.generated.resources.play_click_track_next_cue
import clicktrack.multiplatform.generated.resources.play_click_track_next_in_bars
import clicktrack.multiplatform.generated.resources.play_click_track_position
import clicktrack.multiplatform.generated.resources.play_click_track_previous_cue
import clicktrack.multiplatform.generated.resources.play_click_track_repeat
import clicktrack.multiplatform.generated.resources.play_click_track_share
import clicktrack.multiplatform.generated.resources.play_click_track_share_description
import clicktrack.multiplatform.generated.resources.play_click_track_vamp_status
import com.vsevolodganin.clicktrack.export.ExportState
import com.vsevolodganin.clicktrack.metronome.tempoMarking
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.model.CueBars
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.barsAt
import com.vsevolodganin.clicktrack.model.cueAt
import com.vsevolodganin.clicktrack.model.cueStartNear
import com.vsevolodganin.clicktrack.model.isRepeated
import com.vsevolodganin.clicktrack.model.nearestPlayedPosition
import com.vsevolodganin.clicktrack.model.nextCueIndex
import com.vsevolodganin.clicktrack.model.repeatedSection
import com.vsevolodganin.clicktrack.model.startOfBar
import com.vsevolodganin.clicktrack.model.startOfCue
import com.vsevolodganin.clicktrack.model.tempoAt
import com.vsevolodganin.clicktrack.model.tempoText
import com.vsevolodganin.clicktrack.play.PlayClickTrackState
import com.vsevolodganin.clicktrack.play.PlayClickTrackViewModel
import com.vsevolodganin.clicktrack.play.idlePosition
import com.vsevolodganin.clicktrack.play.isSounding
import com.vsevolodganin.clicktrack.ui.piece.BarRing
import com.vsevolodganin.clicktrack.ui.piece.BeatIndicator
import com.vsevolodganin.clicktrack.ui.piece.CueStrip
import com.vsevolodganin.clicktrack.ui.piece.DarkTopAppBarWithBack
import com.vsevolodganin.clicktrack.ui.piece.DeleteConfirmationDialog
import com.vsevolodganin.clicktrack.ui.piece.ExportSheetContent
import com.vsevolodganin.clicktrack.ui.piece.OptionRow
import com.vsevolodganin.clicktrack.ui.piece.PlayPauseIcon
import com.vsevolodganin.clicktrack.ui.piece.RepeatSheet
import com.vsevolodganin.clicktrack.ui.piece.SlidingBottomSheet
import com.vsevolodganin.clicktrack.ui.piece.TempoText
import com.vsevolodganin.clicktrack.ui.piece.cueDisplayName
import com.vsevolodganin.clicktrack.ui.piece.subdivisionIcon
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_CLICK_TRACK_1
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_GRADUAL_TEMPO_CLICK_TRACK
import com.vsevolodganin.clicktrack.ui.preview.PreviewInAppExport
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.ui.theme.controlContainer
import com.vsevolodganin.clicktrack.utils.compose.isReducedMotionEnabled
import com.vsevolodganin.clicktrack.utils.compose.isSystemInLandscape
import com.vsevolodganin.clicktrack.utils.compose.sheetContentTransform
import com.vsevolodganin.clicktrack.utils.time.toClockString
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun PlayClickTrackScreenView(viewModel: PlayClickTrackViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        topBar = { TopBar(viewModel, state ?: return@Scaffold) },
        modifier = modifier,
    ) { paddingValues ->
        val currentState = state ?: return@Scaffold
        if (currentState.clickTrack.value.cues.isEmpty()) return@Scaffold

        Content(
            viewModel = viewModel,
            state = currentState,
            modifier = Modifier.padding(paddingValues),
        )
    }
}

@Composable
private fun Content(viewModel: PlayClickTrackViewModel, state: PlayClickTrackState, modifier: Modifier = Modifier) {
    val playback = rememberPlayback(state)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (isSystemInLandscape()) {
            LandscapeContent(viewModel, state, playback, isShort = maxHeight < 330.dp)
        } else {
            PortraitContent(viewModel, state, playback, minHeight = maxHeight)
        }
    }
}

@Composable
private fun PortraitContent(viewModel: PlayClickTrackViewModel, state: PlayClickTrackState, playback: Playback, minHeight: Dp) {
    val scrollState = rememberScrollState()

    PortraitLayout(
        beats = { Beats(playback = playback, modifier = Modifier.fillMaxSize().continueOnTap(playback, viewModel::onContinue)) },
        currentCue = {
            CurrentCue(
                playback = playback,
                tempoSize = 88.sp,
                modifier = Modifier.continueOnTap(playback, viewModel::onContinue),
            )
        },
        nextCue = { NextCue(playback = playback, onContinue = viewModel::onContinue) },
        position = { PositionStrip(playback = playback, onSeek = viewModel::onSeek, stripHeight = PORTRAIT_MAX_STRIP_HEIGHT) },
        controls = { Controls(viewModel = viewModel, state = state, playback = playback, ringSize = PORTRAIT_MAX_RING_SIZE) },
        barPosition = { BarPosition(playback) },
        modifier = Modifier
            .verticalScroll(scrollState, enabled = scrollState.maxValue > 0)
            .heightIn(min = minHeight)
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
    )
}

@Composable
private fun PortraitLayout(
    beats: @Composable () -> Unit,
    currentCue: @Composable () -> Unit,
    nextCue: @Composable () -> Unit,
    position: @Composable () -> Unit,
    controls: @Composable () -> Unit,
    barPosition: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(
        contents = listOf(beats, currentCue, nextCue, position, controls, barPosition),
        modifier = modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val (beatsMeasurable, currentCueMeasurable, nextCueMeasurable) = measurables.take(3).map { it.first() }
        val (positionMeasurable, controlsMeasurable, barPositionMeasurable) = measurables.drop(3).map { it.first() }
        val width = constraints.maxWidth
        val smallGap = 8.dp.roundToPx()
        val largeGap = 16.dp.roundToPx()

        val nextCuePlaceable = nextCueMeasurable.measure(Constraints(maxWidth = width))
        val barPositionPlaceable = barPositionMeasurable.measure(Constraints(maxWidth = width))

        val maxBeatsHeight = PORTRAIT_MAX_BEATS_HEIGHT.roundToPx()
        val maxCurrentCueHeight = currentCueMeasurable.maxIntrinsicHeight(width)
        val maxPositionHeight = positionMeasurable.maxIntrinsicHeight(width)
        val minRingSize = PORTRAIT_MIN_RING_SIZE.roundToPx()
        val maxRingSize = (width - (CONTROL_BUTTON_SIZE + 12.dp).roundToPx() * 2).coerceIn(minRingSize, PORTRAIT_MAX_RING_SIZE.roundToPx())

        val fixedHeight = nextCuePlaceable.height + barPositionPlaceable.height + smallGap * 4 + largeGap
        var lacking = fixedHeight + maxBeatsHeight + maxCurrentCueHeight + maxPositionHeight + maxRingSize - constraints.minHeight

        fun shrink(size: Int, minSize: Int, share: Float = 1f): Int {
            val shrunkSize = (size - (lacking.coerceAtLeast(0) * share).roundToInt()).coerceAtLeast(minSize)
            lacking -= size - shrunkSize
            return shrunkSize
        }

        val beatsHeight = shrink(maxBeatsHeight, PORTRAIT_MIN_BEATS_HEIGHT.roundToPx())
        val stripShrinkage = (PORTRAIT_MAX_STRIP_HEIGHT - PORTRAIT_MIN_STRIP_HEIGHT).roundToPx()
        val positionHeight = shrink(maxPositionHeight, maxPositionHeight - stripShrinkage)
        val sharedRingSize = shrink(maxRingSize, minRingSize, share = 0.5f)
        val currentCueHeight = shrink(maxCurrentCueHeight, maxCurrentCueHeight - PORTRAIT_MAX_TEMPO_SHRINKAGE.roundToPx())
        val ringSize = shrink(sharedRingSize, minRingSize)

        val beatsPlaceable = beatsMeasurable.measure(Constraints.fixed(width, beatsHeight))
        val currentCuePlaceable = currentCueMeasurable.measure(Constraints(maxWidth = width, maxHeight = currentCueHeight))
        val positionPlaceable = positionMeasurable.measure(Constraints(maxWidth = width, maxHeight = positionHeight))
        val controlsPlaceable = controlsMeasurable.measure(Constraints(maxWidth = width, maxHeight = ringSize))

        val shrinkablePlaceables = listOf(beatsPlaceable, currentCuePlaceable, positionPlaceable, controlsPlaceable)
        val contentHeight = fixedHeight + shrinkablePlaceables.sumOf { it.height }
        val height = maxOf(constraints.minHeight, contentHeight)
        val gap = (height - contentHeight) / 3

        layout(width, height) {
            var y = 0

            fun Placeable.placeNext() {
                place((width - this.width) / 2, y)
                y += this.height
            }

            beatsPlaceable.placeNext()
            y += gap + smallGap
            currentCuePlaceable.placeNext()
            y += smallGap + gap
            nextCuePlaceable.placeNext()
            y += largeGap
            positionPlaceable.placeNext()
            y += gap + smallGap
            controlsPlaceable.placeNext()
            y += smallGap
            barPositionPlaceable.placeNext()
        }
    }
}

@Composable
private fun LandscapeContent(viewModel: PlayClickTrackViewModel, state: PlayClickTrackState, playback: Playback, isShort: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Beats(playback = playback, modifier = Modifier.height(64.dp).continueOnTap(playback, viewModel::onContinue))
            CurrentCue(
                playback = playback,
                tempoSize = if (isShort) 56.sp else 88.sp,
                modifier = Modifier.continueOnTap(playback, viewModel::onContinue),
            )
            NextCue(playback = playback, onContinue = viewModel::onContinue)
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Controls(viewModel = viewModel, state = state, playback = playback, ringSize = if (isShort) 160.dp else 208.dp)
            PositionStrip(playback = playback, onSeek = viewModel::onSeek, stripHeight = 40.dp)
        }
    }
}

@Composable
private fun Beats(playback: Playback, modifier: Modifier = Modifier) {
    val clickTrack = playback.clickTrack
    val cueIndex = playback.playedCueIndex.value
    val cue = clickTrack.cues[cueIndex]

    BeatIndicator(
        tempoCurve = remember(cue, clickTrack.tempoOffset) { cue.tempoCurve(clickTrack.tempoOffset) },
        timeSignature = cue.timeSignature,
        pattern = cue.pattern,
        accents = cue.accents.orEmpty(),
        areMarksVisible = !playback.isCountingIn,
        progress = remember(clickTrack, playback.progress, cueIndex) { playback.progress?.since(clickTrack.startOfCue(cueIndex)) },
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun CurrentCue(playback: Playback, tempoSize: TextUnit, modifier: Modifier = Modifier) {
    val clickTrack = playback.clickTrack
    val cueIndex = playback.cueIndex.value
    val cue = clickTrack.cues[cueIndex]
    val bpm = playback.tempo.value
    val isTempoConstant = cue.tempoCurve(clickTrack.tempoOffset).isConstant
    val tempoDescription = if (isTempoConstant) bpm.tempoMarking.displayName else cue.tempoText(clickTrack.tempoOffset)

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = clickTrack.cueDisplayName(cueIndex),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = bpm.value.toString(),
            modifier = Modifier
                .weight(1f, fill = false)
                .shrinkToHeight(),
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = tempoSize,
                lineHeight = tempoSize,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum",
            ),
        )
        if (playback.isHeld.value) {
            VampStatus()
        } else {
            TempoText(
                text = "${stringResource(Res.string.metronome_bpm_label)} · $tempoDescription",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun VampStatus() {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = Icons.Default.Repeat, contentDescription = null, modifier = Modifier.size(16.dp))
        Text(
            text = stringResource(Res.string.play_click_track_vamp_status),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun Modifier.shrinkToHeight(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
    val scale = if (placeable.height > constraints.maxHeight) constraints.maxHeight / placeable.height.toFloat() else 1f
    layout(width = (placeable.width * scale).roundToInt(), height = (placeable.height * scale).roundToInt()) {
        placeable.placeWithLayer(IntOffset.Zero) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

private fun Modifier.continueOnTap(playback: Playback, onContinue: () -> Unit): Modifier =
    if (playback.isHeld.value) fillMaxWidth().pointerInput(onContinue) { detectTapGestures { onContinue() } } else this

@Composable
private fun NextCue(playback: Playback, onContinue: () -> Unit) {
    if (playback.isHeld.value) {
        ContinueButton(playback = playback, onClick = onContinue)
    } else {
        NextCueInfo(playback)
    }
}

@Composable
private fun ContinueButton(playback: Playback, onClick: () -> Unit) {
    val clickTrack = playback.clickTrack
    val nextIndex = clickTrack.nextCueIndex(playback.cueIndex.value)

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .pulseOnBeat(playback),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .height(NEXT_CUE_HEIGHT)
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (nextIndex == null) {
                    stringResource(Res.string.play_click_track_continue)
                } else {
                    stringResource(Res.string.play_click_track_continue_to, clickTrack.cueDisplayName(nextIndex))
                },
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
        }
    }
}

private fun Modifier.pulseOnBeat(playback: Playback): Modifier =
    if (playback.progress?.isPaused != false || isReducedMotionEnabled()) {
        this
    } else {
        graphicsLayer {
            val scale = 1f + PULSE_GROWTH * (1f - playback.beatFraction()).pow(2)
            scaleX = scale
            scaleY = scale
        }
    }

@Composable
private fun NextCueRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .height(NEXT_CUE_HEIGHT)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun RowScope.NextCueName(clickTrack: ClickTrack, nextIndex: Int?) {
    Text(
        text = if (nextIndex == null) stringResource(Res.string.play_click_track_end) else clickTrack.cueDisplayName(nextIndex),
        modifier = Modifier.weight(1f),
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun NextCueInfo(playback: Playback) {
    val colors = MaterialTheme.colorScheme
    val clickTrack = playback.clickTrack
    val cueIndex = playback.cueIndex.value
    val nextIndex = clickTrack.nextCueIndex(cueIndex)
    val barsLeft = playback.barsLeft.value
    val isPlayingCue = playback.progress != null && !playback.isCountingIn
    val isSoon = nextIndex != null && isPlayingCue && !playback.isPreviewing && barsLeft == 1

    val containerColor by animateColorAsState(if (isSoon) colors.inverseSurface else colors.surfaceContainerHigh)
    val contentColor by animateColorAsState(if (isSoon) colors.inverseOnSurface else colors.onSurface)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        contentColor = contentColor,
    ) {
        NextCueRow {
            Text(
                text = when {
                    !isPlayingCue || nextIndex == null -> stringResource(Res.string.play_click_track_next)
                    isSoon -> stringResource(Res.string.play_click_track_next_bar)
                    else -> pluralStringResource(Res.plurals.play_click_track_next_in_bars, barsLeft, barsLeft)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (isSoon) contentColor else colors.onSurfaceVariant,
            )
            NextCueName(clickTrack, nextIndex)
            if (nextIndex != null) {
                NextCueChanges(clickTrack = clickTrack, cueIndex = cueIndex, nextIndex = nextIndex)
            }
        }
    }
}

@Composable
private fun NextCueChanges(clickTrack: ClickTrack, cueIndex: Int, nextIndex: Int) {
    val cue = clickTrack.cues[cueIndex]
    val next = clickTrack.cues[nextIndex]
    val isPatternChanged = next.pattern != cue.pattern
    val isTempoChanged = next.bpm != cue.finalBpm || next.endBpm != null
    val timeSignature = next.timeSignature
    val tempoText = next.tempoText(clickTrack.tempoOffset)
    val tempo = if (next.finalBpm == next.bpm) stringResource(Res.string.bpm_value, tempoText) else tempoText

    val changes = listOfNotNull(
        tempo.takeIf { !isPatternChanged || isTempoChanged },
        "${timeSignature.noteCount}/${timeSignature.noteValue}".takeIf { !isPatternChanged || timeSignature != cue.timeSignature },
    )
    if (changes.isNotEmpty()) {
        TempoText(text = changes.joinToString(), style = MaterialTheme.typography.bodyLarge)
    }

    val icon = if (isPatternChanged) subdivisionIcon(next.pattern, timeSignature) else null
    if (icon != null) {
        Icon(
            painter = painterResource(icon),
            contentDescription = stringResource(Res.string.metronome_subdivision),
            modifier = Modifier.size(width = 56.dp, height = 28.dp),
        )
    }
}

@Composable
private fun PositionStrip(playback: Playback, onSeek: (Duration) -> Unit, stripHeight: Dp) {
    val clickTrack = playback.clickTrack
    val duration = clickTrack.durationInTime
    val section = playback.section
    val currentOnSeek by rememberUpdatedState(onSeek)
    val currentPreview by rememberUpdatedState(playback.preview)
    val hapticFeedback = LocalHapticFeedback.current
    var dragged by remember(clickTrack) { mutableStateOf<Duration?>(null) }
    val heldPosition = dragged ?: playback.heldPosition
    val shownPosition by remember(playback) { derivedStateOf { dragged ?: playback.position.value } }
    val shownSeconds by remember(playback) { derivedStateOf { shownPosition.inWholeSeconds } }
    val shownCueIndex by remember(playback) { derivedStateOf { clickTrack.cueAt(shownPosition)?.index ?: 0 } }
    val description = stringResource(Res.string.play_click_track_position)

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CueStrip(
            clickTrack = clickTrack,
            progress =
                heldPosition?.let { PlayProgress(position = it, isPaused = true) } ?: playback.progress
                    ?: PlayProgress(position = playback.idlePosition, isPaused = true),
            isPlayheadVisible = true,
            section = section,
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .height(stripHeight)
                .semantics {
                    contentDescription = description
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = if (duration > Duration.ZERO) (playback.position.value / duration).toFloat().coerceIn(0f, 1f) else 0f,
                        range = 0f..1f,
                    )
                    setProgress {
                        currentOnSeek(duration * it.toDouble())
                        true
                    }
                }
                .pointerInput(clickTrack, section) {
                    fun positionAt(x: Float) = duration * (x / size.width).toDouble().coerceIn(0.0, MAX_SEEK_FRACTION)
                    fun durationOf(width: Dp) = duration * (width.toPx() / size.width).toDouble()

                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        var snappedCue: Int? = null
                        var isDragging = false

                        fun moveTo(x: Float) {
                            val position = clickTrack.nearestPlayedPosition(positionAt(x))
                            val cueStart = clickTrack.cueStartNear(position, durationOf(CUE_SNAP_DISTANCE))
                                ?.takeIf { section == null || it in section.indices }
                            if (cueStart != null && cueStart != snappedCue) {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            }
                            snappedCue = cueStart
                            dragged = cueStart?.let(clickTrack::startOfCue) ?: position
                        }

                        moveTo(down.position.x)
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                isDragging = isDragging || abs(change.position.x - down.position.x) > viewConfiguration.touchSlop
                                if (isDragging) moveTo(change.position.x)
                                change.consume()
                                if (change.changedToUpIgnoreConsumed()) {
                                    dragged?.let { target ->
                                        currentPreview.hold(target)
                                        currentOnSeek(target)
                                        currentPreview.release()
                                    }
                                    break
                                }
                            }
                        } finally {
                            dragged = null
                        }
                    }
                },
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val texts = listOf(
                shownSeconds.seconds.toClockString(),
                if (playback.isCountingIn && dragged == null) {
                    stringResource(Res.string.play_click_track_count_in)
                } else {
                    stringResource(Res.string.play_click_track_cue_position, shownCueIndex + 1, clickTrack.cues.size)
                },
                duration.toClockString(),
            )
            for (text in texts) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Controls(viewModel: PlayClickTrackViewModel, state: PlayClickTrackState, playback: Playback, ringSize: Dp) {
    val playDescription = stringResource(if (state.isSounding) Res.string.general_pause else Res.string.general_play)
    var heldBar by remember(playback.clickTrack) { mutableStateOf<Int?>(null) }
    var heldCueIndex by remember(playback.clickTrack) { mutableStateOf(0) }

    Row(
        modifier = Modifier
            .widthIn(max = 368.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            ControlButton(
                icon = Icons.Default.Stop,
                description = stringResource(Res.string.general_stop),
                onClick = viewModel::onStop,
                enabled = state.playProgress != null,
            )
            ControlButton(
                icon = Icons.Default.SkipPrevious,
                description = stringResource(Res.string.play_click_track_previous_cue),
                onClick = viewModel::onPreviousCue,
            )
        }

        Box(contentAlignment = Alignment.Center) {
            BarRing(
                bars = { playback.bars.value },
                isActive = playback.progress != null,
                heldBar = heldBar,
                onHoldBar = { bar ->
                    if (bar == null) {
                        heldBar = null
                        playback.preview.cancel()
                    } else {
                        if (heldBar == null) heldCueIndex = playback.cueIndex.value
                        heldBar = bar
                        playback.preview.hold(playback.clickTrack.startOfBar(heldCueIndex, bar))
                    }
                },
                onBarSelect = { bar ->
                    val cueIndex = if (heldBar == null) playback.cueIndex.value else heldCueIndex
                    viewModel.onSeek(playback.clickTrack.startOfBar(cueIndex, bar))
                    playback.preview.release()
                },
                modifier = Modifier
                    .sizeIn(maxWidth = ringSize, maxHeight = ringSize)
                    .aspectRatio(1f),
            )
            LargeFloatingActionButton(
                onClick = viewModel::onTogglePlay,
                modifier = Modifier.semantics { contentDescription = playDescription },
                shape = CircleShape,
            ) {
                val shownBar = heldBar
                if (shownBar == null) {
                    PlayPauseIcon(isPlaying = state.isSounding, modifier = Modifier.size(40.dp))
                } else {
                    Text(
                        text = (shownBar + 1).toString(),
                        style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            RepeatButton(viewModel, state)
            ControlButton(
                icon = Icons.Default.SkipNext,
                description = stringResource(Res.string.play_click_track_next_cue),
                onClick = viewModel::onNextCue,
            )
        }
    }
}

@Composable
private fun ControlButton(icon: ImageVector, description: String, onClick: () -> Unit, enabled: Boolean = true) {
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(CONTROL_BUTTON_SIZE),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.controlContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Icon(imageVector = icon, contentDescription = description)
    }
}

@Composable
private fun RepeatButton(viewModel: PlayClickTrackViewModel, state: PlayClickTrackState) {
    val clickTrack = state.clickTrack.value
    val section = clickTrack.repeatedSection
    var isSheetOpened by rememberSaveable { mutableStateOf(false) }

    FilledIconToggleButton(
        checked = clickTrack.isRepeated,
        onCheckedChange = {
            if (clickTrack.cues.size >
                1
            ) {
                isSheetOpened = true
            } else {
                viewModel.onLoopChange(!clickTrack.isRepeated)
            }
        },
        modifier = Modifier.size(CONTROL_BUTTON_SIZE),
        colors = IconButtonDefaults.filledIconToggleButtonColors(
            containerColor = MaterialTheme.colorScheme.controlContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            checkedContainerColor = MaterialTheme.colorScheme.inverseSurface,
            checkedContentColor = MaterialTheme.colorScheme.inverseOnSurface,
        ),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(imageVector = Icons.Default.Repeat, contentDescription = stringResource(Res.string.play_click_track_repeat))
            if (section != null) {
                Text(
                    text = section.cueNumbers,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = with(LocalDensity.current) { 12.dp.toSp() },
                        lineHeight = with(LocalDensity.current) { 14.dp.toSp() },
                    ),
                    maxLines = 1,
                )
            }
        }
    }

    RepeatSheet(
        isOpened = isSheetOpened,
        clickTrack = clickTrack,
        section = section,
        currentCueIndex = {
            clickTrack.cueAt(state.pendingSeek ?: state.playProgress?.realPosition ?: state.idlePosition)?.index ?: 0
        },
        onLoopChange = viewModel::onLoopChange,
        onSectionChange = viewModel::onSectionChange,
        onDismiss = { isSheetOpened = false },
    )
}

@Composable
private fun BarPosition(playback: Playback, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(Res.string.play_click_track_bar_position, playback.currentBar.value, playback.barCount.value),
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun TopBar(viewModel: PlayClickTrackViewModel, state: PlayClickTrackState) {
    var isMoreSheetOpened by rememberSaveable { mutableStateOf(false) }
    val openedExportSheet = viewModel.inAppExport.openedSheet.collectAsState().value
    val isExportSheetOpened = openedExportSheet == state.clickTrack.id
    var isConfirmingDeletion by rememberSaveable { mutableStateOf(false) }

    DarkTopAppBarWithBack(
        onBackClick = viewModel::onBackClick,
        title = { Text(text = state.clickTrack.value.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        actions = {
            var editEnabled by remember { mutableStateOf(true) }
            IconButton(
                onClick = {
                    viewModel.onEditClick()
                    editEnabled = false
                },
                enabled = editEnabled,
            ) {
                Icon(imageVector = Icons.Default.Edit, contentDescription = stringResource(Res.string.play_click_track_edit))
            }

            IconButton(onClick = { isMoreSheetOpened = true }) {
                Icon(imageVector = Icons.Default.MoreVert, contentDescription = stringResource(Res.string.play_click_track_more))
            }
        },
    )

    LaunchedEffect(isExportSheetOpened) {
        if (isExportSheetOpened) isMoreSheetOpened = false
    }

    MoreSheet(
        isOpened = isMoreSheetOpened || isExportSheetOpened,
        viewModel = viewModel,
        clickTrack = state.clickTrack,
        isExporting = isExportSheetOpened,
        onExport = viewModel::onExportClick,
        onDismiss = {
            isMoreSheetOpened = false
            viewModel.inAppExport.closeSheet()
        },
        onDelete = { isConfirmingDeletion = true },
    )

    if (isConfirmingDeletion) {
        DeleteConfirmationDialog(
            title = stringResource(Res.string.delete_confirmation, state.clickTrack.value.name),
            onConfirm = viewModel::onRemoveClick,
            onDismiss = { isConfirmingDeletion = false },
        )
    }
}

@Composable
private fun MoreSheet(
    isOpened: Boolean,
    viewModel: PlayClickTrackViewModel,
    clickTrack: ClickTrackWithDatabaseId,
    isExporting: Boolean,
    onExport: () -> Unit,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) = SlidingBottomSheet(isOpened = isOpened, onDismiss = onDismiss) {
    val exports by viewModel.inAppExport.states.collectAsState()
    var content by remember { mutableStateOf<MoreSheetContent>(MoreSheetContent.Options) }
    if (isOpened) {
        content = when {
            isExporting -> MoreSheetContent.Export(
                exports[clickTrack.id]
                    ?: (content as? MoreSheetContent.Export)?.state
                    ?: ExportState.InProgress(clickTrack.value, progress = 0f),
            )
            else -> MoreSheetContent.Options
        }
    }

    AnimatedContent(
        targetState = content,
        transitionSpec = { sheetContentTransform() },
        contentKey = { (it as? MoreSheetContent.Export)?.state?.let { export -> export::class } ?: it },
    ) { shownContent ->
        when (shownContent) {
            MoreSheetContent.Options -> MoreOptions(
                onDuplicate = {
                    onDismiss()
                    viewModel.onDuplicateClick()
                },
                onShare = {
                    onDismiss()
                    viewModel.onShareClick()
                },
                onExport = onExport,
                onDelete = {
                    onDismiss()
                    onDelete()
                },
            )
            is MoreSheetContent.Export -> Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                ExportSheetContent(
                    state = shownContent.state,
                    inAppExport = viewModel.inAppExport,
                    id = clickTrack.id,
                    onDismiss = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun MoreOptions(
    onDuplicate: () -> Unit,
    onShare: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OptionRow(
            icon = Icons.Default.ContentCopy,
            title = stringResource(Res.string.play_click_track_duplicate),
            description = stringResource(Res.string.play_click_track_duplicate_description),
            onClick = onDuplicate,
        )
        OptionRow(
            icon = Icons.Default.Share,
            title = stringResource(Res.string.play_click_track_share),
            description = stringResource(Res.string.play_click_track_share_description),
            onClick = onShare,
        )
        OptionRow(
            icon = Icons.Default.FileUpload,
            title = stringResource(Res.string.play_click_track_export_to_audio_file),
            description = stringResource(Res.string.play_click_track_export_to_audio_file_description),
            onClick = onExport,
        )
        OptionRow(
            icon = Icons.Default.Delete,
            title = stringResource(Res.string.play_click_track_delete),
            description = stringResource(Res.string.play_click_track_delete_description),
            onClick = onDelete,
        )
    }
}

private sealed interface MoreSheetContent {
    data object Options : MoreSheetContent

    data class Export(val state: ExportState) : MoreSheetContent
}

@Stable
private class SeekPreview {
    var position by mutableStateOf<Duration?>(null)
        private set
    var isReleased by mutableStateOf(false)
        private set

    fun hold(position: Duration) {
        this.position = position
        isReleased = false
    }

    fun release() {
        isReleased = true
    }

    fun cancel() {
        if (!isReleased) position = null
    }

    fun clear() {
        position = null
        isReleased = false
    }
}

private class Playback(
    val clickTrack: ClickTrack,
    val progress: PlayProgress?,
    val idlePosition: Duration,
    heldCueIndex: Int?,
    val preview: SeekPreview,
    pendingSeek: Duration?,
    playedPosition: State<Duration>,
) {
    val section: CueSection? = clickTrack.repeatedSection
    val heldPosition: Duration? by derivedStateOf { preview.position ?: pendingSeek }
    val position: State<Duration> = derivedStateOf { heldPosition ?: playedPosition.value.coerceAtLeast(Duration.ZERO) }
    val isPreviewing: Boolean by derivedStateOf { preview.position != null && !preview.isReleased }

    val isCountingIn: Boolean by derivedStateOf { heldPosition == null && playedPosition.value.isNegative() }

    private val cue = derivedStateOf { checkNotNull(clickTrack.cueAt(position.value)) }

    val playedCueIndex: State<Int> = derivedStateOf { checkNotNull(clickTrack.cueAt(playedPosition.value)).index }
    val cueIndex: State<Int> = derivedStateOf { cue.value.index }
    val isHeld: State<Boolean> = derivedStateOf { heldPosition == null && !isCountingIn && cueIndex.value == heldCueIndex }
    val tempo: State<BeatsPerMinute> = derivedStateOf { clickTrack.tempoAt(cue.value) }
    val bars: State<CueBars> = derivedStateOf { clickTrack.barsAt(cue.value) }
    val currentBar: State<Int> = derivedStateOf { bars.value.current }
    val barCount: State<Int> = derivedStateOf { bars.value.count }
    val barsLeft: State<Int> = derivedStateOf { bars.value.left }

    fun beatFraction(): Float {
        val cue = cue.value
        val beats = clickTrack.cues[cue.index].tempoCurve(clickTrack.tempoOffset).beatsAt(cue.elapsed)
        return (beats - floor(beats)).toFloat()
    }
}

@Composable
private fun rememberPlayback(state: PlayClickTrackState): Playback {
    val clickTrack = state.clickTrack.value
    val progress = state.playProgress
    val pendingSeek = state.pendingSeek
    val playedPosition = remember(clickTrack, progress) { mutableStateOf(progress?.realPosition ?: state.idlePosition) }
    val preview = remember(clickTrack) { SeekPreview() }
    val currentProgress = rememberUpdatedState(progress to pendingSeek)

    LaunchedEffect(playedPosition) {
        if (progress == null || progress.isPaused) return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            playedPosition.value = progress.realPosition
        }
    }

    LaunchedEffect(preview, preview.isReleased) {
        if (!preview.isReleased) return@LaunchedEffect
        withTimeoutOrNull(SEEK_TIMEOUT) {
            snapshotFlow { currentProgress.value }.drop(1).first()
        }
        preview.clear()
    }

    return remember(playedPosition, preview, pendingSeek, state.heldCueIndex) {
        Playback(clickTrack, progress, state.idlePosition, state.heldCueIndex, preview, pendingSeek, playedPosition)
    }
}

private val CONTROL_BUTTON_SIZE = 56.dp
private val NEXT_CUE_HEIGHT = 52.dp
private const val PULSE_GROWTH = 0.03f
private val PORTRAIT_MAX_BEATS_HEIGHT = 112.dp
private val PORTRAIT_MIN_BEATS_HEIGHT = 48.dp
private val PORTRAIT_MAX_STRIP_HEIGHT = 56.dp
private val PORTRAIT_MIN_STRIP_HEIGHT = 32.dp
private val PORTRAIT_MAX_RING_SIZE = 208.dp
private val PORTRAIT_MIN_RING_SIZE = 144.dp
private val PORTRAIT_MAX_TEMPO_SHRINKAGE = 48.sp
private const val MAX_SEEK_FRACTION = 0.999
private val CUE_SNAP_DISTANCE = 16.dp
private val SEEK_TIMEOUT = 500.milliseconds

@Preview
@Composable
fun PlayClickTrackScreenPreview(
    position: Duration = 1200.milliseconds,
    clickTrack: ClickTrackWithDatabaseId = PREVIEW_CLICK_TRACK_1,
    section: CueSection? = null,
    heldCueIndex: Int? = null,
) = ClickTrackTheme {
    PlayClickTrackScreenView(
        viewModel = object : PlayClickTrackViewModel {
            override val state: StateFlow<PlayClickTrackState?> = MutableStateFlow(
                PlayClickTrackState(
                    clickTrack = clickTrack.copy(value = clickTrack.value.copy(section = section)),
                    playProgress = PlayProgress(position = position, isPaused = true),
                    heldCueIndex = heldCueIndex,
                ),
            )
            override val inAppExport = PreviewInAppExport

            override fun onBackClick() = Unit

            override fun onTogglePlay() = Unit

            override fun onStop() = Unit

            override fun onSeek(position: Duration) = Unit

            override fun onPreviousCue() = Unit

            override fun onNextCue() = Unit

            override fun onLoopChange(isLooped: Boolean) = Unit

            override fun onSectionChange(section: CueSection) = Unit

            override fun onContinue() = Unit

            override fun onEditClick() = Unit

            override fun onRemoveClick() = Unit

            override fun onDuplicateClick() = Unit

            override fun onShareClick() = Unit

            override fun onExportClick() = Unit
        },
    )
}

@Preview
@Composable
fun PlayClickTrackSectionScreenPreview() = PlayClickTrackScreenPreview(position = 5.seconds, section = CueSection(1, 2))

@Preview
@Composable
fun PlayClickTrackMoreOptionsPreview() = ClickTrackTheme {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        MoreOptions(onDuplicate = {}, onShare = {}, onExport = {}, onDelete = {}, modifier = Modifier.padding(20.dp))
    }
}

@Preview
@Composable
fun PlayClickTrackVampScreenPreview() = PlayClickTrackScreenPreview(position = 5.seconds, heldCueIndex = 1)

@Preview
@Composable
fun GradualTempoPlayClickTrackScreenPreview() =
    PlayClickTrackScreenPreview(position = 7.seconds, clickTrack = PREVIEW_GRADUAL_TEMPO_CLICK_TRACK)
