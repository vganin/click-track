package com.vsevolodganin.clicktrack.feedback

import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.player.PlayableContentProvider
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.player.PlayerEvent
import com.vsevolodganin.clicktrack.player.PlayerServiceAccess
import com.vsevolodganin.clicktrack.player.countInPlayerEvents
import com.vsevolodganin.clicktrack.player.loop
import com.vsevolodganin.clicktrack.player.toPlayerEvents
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlin.time.Duration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

data class BeatFeedbackSettings(val flash: Boolean, val vibrate: Boolean) {
    val isEnabled: Boolean get() = flash || vibrate
}

data class BeatFeedbackEvent(val isStrong: Boolean, val settings: BeatFeedbackSettings)

interface PlaybackFeedback {
    val keepScreenOn: Flow<Boolean>
    val beats: Flow<BeatFeedbackEvent>
}

@SingleIn(MainControllerScope::class)
@ContributesBinding(MainControllerScope::class, binding = binding<PlaybackFeedback>())
@Inject
class PlaybackFeedbackImpl(
    private val playerServiceAccess: PlayerServiceAccess,
    private val playableContentProvider: PlayableContentProvider,
    private val userPreferences: UserPreferencesRepository,
) : PlaybackFeedback {
    override val keepScreenOn: Flow<Boolean> = combine(
        userPreferences.keepScreenOn.flow,
        playerServiceAccess.playbackState(),
    ) { keepScreenOn, playbackState ->
        keepScreenOn && playbackState != null && !playbackState.progress.isPaused
    }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    override val beats: Flow<BeatFeedbackEvent> = combine(
        userPreferences.flashOnBeat.flow,
        userPreferences.vibrateOnBeat.flow,
        ::BeatFeedbackSettings,
    ).distinctUntilChanged().flatMapLatest { settings ->
        if (!settings.isEnabled) return@flatMapLatest emptyFlow()
        playerServiceAccess.playbackState().flatMapLatest { playbackState ->
            if (playbackState == null || playbackState.progress.isPaused) return@flatMapLatest emptyFlow()
            timeline(playbackState).flatMapLatest { ticks ->
                tickFlow(playbackState, ticks).map { BeatFeedbackEvent(isStrong = it.isStrong, settings = settings) }
            }
        }
    }

    private fun timeline(playbackState: PlaybackState): Flow<Sequence<BeatTick>> {
        return when (val id = playbackState.id) {
            is ClickTrackId.Database -> playableContentProvider.clickTrackFlow(id).map { clickTrack ->
                clickTrack ?: return@map emptySequence()
                val countIn = if (playbackState.progress.signedPosition < Duration.ZERO) {
                    clickTrack.countInPlayerEvents(userPreferences.countInBars.value).toList()
                } else {
                    emptyList()
                }
                countIn.asSequence().plus(clickTrack.toPlayerEvents().loop(clickTrack.loop))
                    .beatTicks(startsAt = -countIn.totalDuration())
            }
            ClickTrackId.Builtin.Metronome -> playableContentProvider.clickTrackFlow(ClickTrackId.Builtin.Metronome).map { clickTrack ->
                clickTrack?.toPlayerEvents()?.loop(true)?.beatTicks() ?: emptySequence()
            }
            TwoLayerPolyrhythmId -> playableContentProvider.twoLayerPolyrhythmFlow().map { polyrhythm ->
                polyrhythm.toPlayerEvents().loop(true).beatTicks()
            }
            else -> emptyFlow()
        }
    }

    private fun tickFlow(playbackState: PlaybackState, ticks: Sequence<BeatTick>): Flow<BeatTick> = flow {
        val progress = playbackState.progress
        for (tick in ticks.upcoming(progress.signedPosition)) {
            val wait = tick.at - progress.signedPosition
            if (wait.isPositive()) delay(wait)
            emit(tick)
        }
    }

    private fun List<PlayerEvent>.totalDuration(): Duration = fold(Duration.ZERO) { acc, event -> acc + event.duration }
}
