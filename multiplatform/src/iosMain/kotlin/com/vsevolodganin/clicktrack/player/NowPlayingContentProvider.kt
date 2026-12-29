package com.vsevolodganin.clicktrack.player

import clicktrack.multiplatform.generated.resources.bpm_value
import clicktrack.multiplatform.generated.resources.cue_default_name
import clicktrack.multiplatform.generated.resources.now_playing_metronome
import clicktrack.multiplatform.generated.resources.player_service_notification_cue
import clicktrack.multiplatform.generated.resources.player_service_notification_next_cue
import clicktrack.multiplatform.generated.resources.player_service_notification_next_end
import clicktrack.multiplatform.generated.resources.player_service_notification_polyrhythm_title
import com.vsevolodganin.clicktrack.di.component.PlayerServiceScope
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.PlayableId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.model.fitted
import com.vsevolodganin.clicktrack.model.nextCueIndex
import com.vsevolodganin.clicktrack.model.startOfCue
import com.vsevolodganin.clicktrack.model.tempoText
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
    fun content(
        id: PlayableId,
        isPaused: Boolean,
        progress: Flow<PlayProgress?>,
        section: CueSection? = null,
    ): Flow<NowPlayingContent?> = when (id) {
        is ClickTrackId.Builtin.ClickSoundsTest -> flowOf(null)
        ClickTrackId.Builtin.Metronome ->
            playableContentProvider.clickTrackFlow(ClickTrackId.Builtin.Metronome)
                .filterNotNull()
                .map { metronomeContent(it, isPaused) }
        is ClickTrackId ->
            playableContentProvider.clickTrackFlow(id)
                .filterNotNull()
                .flatMapLatest { clickTrack ->
                    combine(progress.repeatedAfterCountIn(), clickTrack.currentCueIndex(progress)) { currentProgress, cueIndex ->
                        clickTrackContent(
                            id = id,
                            clickTrack = clickTrack,
                            cueIndex = cueIndex,
                            position = currentProgress?.realPosition ?: Duration.ZERO,
                            isPaused = isPaused,
                            section = clickTrack.fitted(section),
                        )
                    }
                }
        TwoLayerPolyrhythmId ->
            playableContentProvider.twoLayerPolyrhythmFlow()
                .map { polyrhythmContent(it, isPaused) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun Flow<PlayProgress?>.repeatedAfterCountIn(): Flow<PlayProgress?> = transformLatest { progress ->
        emit(progress)
        val countInLeft = -(progress?.realPosition ?: Duration.ZERO)
        if (countInLeft.isPositive()) {
            delay(countInLeft)
            emit(progress)
        }
    }

    private suspend fun clickTrackContent(
        id: ClickTrackId,
        clickTrack: ClickTrack,
        cueIndex: Int,
        position: Duration,
        isPaused: Boolean,
        section: CueSection?,
    ): NowPlayingContent? {
        val cue = clickTrack.cues.getOrNull(cueIndex) ?: return null
        val nextCueIndex = clickTrack.nextCueIndex(cueIndex, section)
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
                hasNextCue = nextCueIndex != null,
                cueName = clickTrack.cueName(cueIndex),
                nextLabel = if (nextCueIndex != null) {
                    getString(MultiplatformRes.string.player_service_notification_next_cue, clickTrack.cueDescription(nextCueIndex))
                } else {
                    getString(MultiplatformRes.string.player_service_notification_next_end)
                },
                cueDuration = cueDuration,
                cueRemaining = (clickTrack.startOfCue(cueIndex) + cueDuration - position).coerceAtLeast(Duration.ZERO),
            ),
        )
    }

    private suspend fun ClickTrack.cueName(index: Int): String {
        return cues[index].name?.takeIf(String::isNotBlank) ?: getString(MultiplatformRes.string.cue_default_name, index + 1)
    }

    private suspend fun ClickTrack.cueDescription(index: Int): String {
        val cue = cues[index]
        return getString(
            MultiplatformRes.string.player_service_notification_cue,
            cueName(index),
            cue.tempoText(tempoOffset),
            cue.timeSignature.noteCount,
            cue.timeSignature.noteValue,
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
