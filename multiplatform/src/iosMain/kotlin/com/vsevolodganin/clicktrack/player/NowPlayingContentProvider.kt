package com.vsevolodganin.clicktrack.player

import clicktrack.multiplatform.generated.resources.bpm_value
import clicktrack.multiplatform.generated.resources.now_playing_metronome
import clicktrack.multiplatform.generated.resources.player_service_notification_polyrhythm_title
import com.vsevolodganin.clicktrack.di.component.PlayerServiceScope
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayableId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.model.nextCueIndex
import com.vsevolodganin.clicktrack.model.startOfCue
import com.vsevolodganin.clicktrack.utils.MultiplatformRes
import com.vsevolodganin.clicktrack.utils.string
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.time.Duration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import org.jetbrains.compose.resources.getString

@SingleIn(PlayerServiceScope::class)
@Inject
class NowPlayingContentProvider(
    private val playableContentProvider: PlayableContentProvider,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun content(id: PlayableId, isPaused: Boolean, playback: Flow<PlaybackState?>): Flow<NowPlayingContent?> = when (id) {
        is ClickTrackId.Builtin.ClickSoundsTest -> flowOf(null)
        ClickTrackId.Builtin.Metronome ->
            playableContentProvider.clickTrackFlow(ClickTrackId.Builtin.Metronome)
                .filterNotNull()
                .map { metronomeContent(it, isPaused) }
        is ClickTrackId ->
            playableContentProvider.clickTrackFlow(id)
                .filterNotNull()
                .flatMapLatest { clickTrack ->
                    combine(
                        playback.repeatedAfterCountIn(),
                        clickTrack.currentCueIndex(playback.map { it?.progress }),
                    ) { currentPlayback, cueIndex ->
                        clickTrackContent(
                            id = id,
                            clickTrack = clickTrack,
                            cueIndex = cueIndex,
                            position = currentPlayback?.progress?.realPosition ?: Duration.ZERO,
                            isPaused = isPaused,
                            isHeld = cueIndex == currentPlayback?.heldCueIndex,
                        )
                    }
                }
        TwoLayerPolyrhythmId ->
            playableContentProvider.twoLayerPolyrhythmFlow()
                .map { polyrhythmContent(it, isPaused) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun Flow<PlaybackState?>.repeatedAfterCountIn(): Flow<PlaybackState?> = transformLatest { playback ->
        emit(playback)
        val countInLeft = -(playback?.progress?.realPosition ?: Duration.ZERO)
        if (countInLeft.isPositive()) {
            delay(countInLeft)
            emit(playback)
        }
    }

    private suspend fun clickTrackContent(
        id: ClickTrackId,
        clickTrack: ClickTrack,
        cueIndex: Int,
        position: Duration,
        isPaused: Boolean,
        isHeld: Boolean,
    ): NowPlayingContent? {
        val cue = clickTrack.cues.getOrNull(cueIndex) ?: return null
        val cueDuration = cue.durationAsTimeWithBpmOffset(clickTrack.tempoOffset)
        return NowPlayingContent(
            id = id,
            title = clickTrack.name,
            subtitle = clickTrack.cueDescription(cueIndex),
            isPaused = isPaused,
            artwork = clickTrack.cueArtwork(cueIndex),
            track = NowPlayingContent.Track(
                duration = clickTrack.durationInTime,
                position = position.coerceIn(Duration.ZERO, clickTrack.durationInTime),
                cueIndex = cueIndex,
                hasNextCue = clickTrack.nextCueIndex(cueIndex) != null,
                cueName = clickTrack.cueName(cueIndex),
                nextLabel = clickTrack.nextCueLabel(cueIndex, isHeld),
                cueDuration = cueDuration,
                cueRemaining = if (isHeld) {
                    null
                } else {
                    (clickTrack.startOfCue(cueIndex) + cueDuration - position).coerceAtLeast(Duration.ZERO)
                },
            ),
        )
    }

    private suspend fun metronomeContent(metronome: ClickTrack, isPaused: Boolean): NowPlayingContent {
        val cue = metronome.cues.single()
        return NowPlayingContent(
            id = ClickTrackId.Builtin.Metronome,
            title = metronome.name,
            subtitle = getString(
                MultiplatformRes.string.now_playing_metronome,
                cue.bpm.value,
                cue.timeSignature.noteCount,
                cue.timeSignature.noteValue,
            ),
            isPaused = isPaused,
            artwork = metronomeArtwork(metronome),
            track = null,
        )
    }

    private suspend fun polyrhythmContent(polyrhythm: TwoLayerPolyrhythm, isPaused: Boolean) = NowPlayingContent(
        id = TwoLayerPolyrhythmId,
        title = getString(
            MultiplatformRes.string.player_service_notification_polyrhythm_title,
            polyrhythm.layer1,
            polyrhythm.layer2,
        ),
        subtitle = getString(MultiplatformRes.string.bpm_value, polyrhythm.bpm.value),
        isPaused = isPaused,
        artwork = polyrhythmArtwork(polyrhythm),
        track = null,
    )
}
