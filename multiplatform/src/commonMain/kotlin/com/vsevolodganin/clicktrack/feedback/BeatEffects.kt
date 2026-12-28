package com.vsevolodganin.clicktrack.feedback

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.doOnStart
import com.arkivanov.essenty.lifecycle.doOnStop
import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.PlayableId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.player.PlayableContentProvider
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.player.PlayerServiceAccess
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository.Const.COUNT_IN_BARS_RANGE
import com.vsevolodganin.clicktrack.utils.decompose.coroutineScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.launch

data class BeatFlash(val isStrong: Boolean)

interface BeatEffects {
    val flashes: SharedFlow<BeatFlash>
}

@SingleIn(MainControllerScope::class)
@ContributesBinding(MainControllerScope::class, binding = binding<BeatEffects>())
@Inject
class BeatEffectsImpl(
    componentContext: ComponentContext,
    private val playerServiceAccess: PlayerServiceAccess,
    private val playableContentProvider: PlayableContentProvider,
    private val userPreferences: UserPreferencesRepository,
    private val vibrator: BeatVibrator,
) : BeatEffects {
    private class HeardBeats(val timeline: BeatTimeline, val progress: PlayProgress)

    private class PlayedBeat(val beat: Beat, val timeline: BeatTimeline, val playedAt: TimeMark)

    private val scope = componentContext.coroutineScope()
    private var job: Job? = null

    override val flashes = MutableSharedFlow<BeatFlash>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    init {
        componentContext.lifecycle.doOnStart {
            job?.cancel()
            job = scope.launch {
                userPreferences.beatEffectsFlow.collectLatest { if (it.isAnyOn) playEffects(it) }
            }
        }
        componentContext.lifecycle.doOnStop { job?.cancel() }
    }

    private suspend fun playEffects(settings: BeatEffectsSettings) {
        val flashLimiter = FlashLimiter()
        var lastBeat: PlayedBeat? = null
        heardBeats().collectLatest { heard ->
            if (heard == null || heard.progress.isPaused) return@collectLatest
            for (beat in heard.timeline.beatsFrom(heard.progress.realPosition - MAX_LATENESS)) {
                delay(heard.progress.timeUntil(beat.at) ?: continue)
                if (lastBeat?.isSameAs(beat, heard.timeline) == true) continue
                lastBeat = PlayedBeat(beat, heard.timeline, TimeSource.Monotonic.markNow())
                if (settings.vibrate) vibrator.vibrate(beat.isStrong)
                if (settings.flash && flashLimiter.tryFlash(beat, heard.timeline)) flashes.tryEmit(BeatFlash(beat.isStrong))
            }
        }
    }

    private fun PlayedBeat.isSameAs(other: Beat, otherTimeline: BeatTimeline): Boolean {
        val phase = beat.at / timeline.duration
        val otherPhase = other.at / otherTimeline.duration
        val distance = (otherPhase - phase).mod(1.0)
        val isSamePlace = minOf(distance, 1 - distance) < SAME_PHASE_TOLERANCE
        return isSamePlace && playedAt.elapsedNow() < minOf(MAX_REPEAT_DELAY, otherTimeline.duration / 2)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun heardBeats(): Flow<HeardBeats?> = playerServiceAccess.playbackState()
        .map { it?.id }
        .distinctUntilChanged()
        .flatMapLatest { id ->
            if (id == null) return@flatMapLatest flowOf(null)
            combine(timelines(id), playerServiceAccess.playbackState()) { timeline, playbackState ->
                if (timeline == null || playbackState?.id != id) null else timeline to playbackState
            }
                .runningFold(null as HeardBeats?) { previous, heard ->
                    heard?.let { (timeline, playbackState) -> heardBeats(previous, timeline, playbackState) }
                }
        }

    private fun heardBeats(previous: HeardBeats?, newest: BeatTimeline, playbackState: PlaybackState): HeardBeats {
        val timeline =
            previous?.timeline?.takeIf { it.duration == playbackState.duration && newest.duration != playbackState.duration } ?: newest
        return HeardBeats(timeline, playbackState.progressIn(timeline.duration))
    }

    private fun timelines(id: PlayableId): Flow<BeatTimeline?> = when (id) {
        is ClickTrackId.Builtin.ClickSoundsTest -> flowOf(null)
        is ClickTrackId.Database ->
            playableContentProvider.clickTrackFlow(id).distinctUntilChanged().map { it?.beatTimeline(COUNT_IN_BARS_RANGE.last) }
        is ClickTrackId -> playableContentProvider.clickTrackFlow(id).distinctUntilChanged().map { it?.beatTimeline() }
        TwoLayerPolyrhythmId -> playableContentProvider.twoLayerPolyrhythmFlow().map { it.beatTimeline() }
    }

    private companion object {
        val MAX_LATENESS: Duration = 25.milliseconds
        val MAX_REPEAT_DELAY: Duration = 100.milliseconds
        const val SAME_PHASE_TOLERANCE = 1e-6
    }
}
