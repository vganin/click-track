package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.PlayableId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

sealed interface PlayingNowItem {
    val id: PlayableId
    val isPaused: Boolean

    data class Metronome(override val isPaused: Boolean) : PlayingNowItem {
        override val id = ClickTrackId.Builtin.Metronome
    }

    data class Polyrhythm(override val isPaused: Boolean) : PlayingNowItem {
        override val id = TwoLayerPolyrhythmId
    }

    data class Track(
        override val id: ClickTrackId.Database,
        val clickTrack: ClickTrack,
        val cueIndex: Int,
        override val isPaused: Boolean,
    ) : PlayingNowItem
}

@OptIn(ExperimentalCoroutinesApi::class)
fun PlayableContentProvider.playingNowItem(
    id: PlayableId,
    isPaused: Boolean,
    progress: Flow<PlayProgress?>,
): Flow<PlayingNowItem?> = when (id) {
    ClickTrackId.Builtin.Metronome -> flowOf(PlayingNowItem.Metronome(isPaused))
    is ClickTrackId.Builtin.ClickSoundsTest -> flowOf(null)
    TwoLayerPolyrhythmId -> flowOf(PlayingNowItem.Polyrhythm(isPaused))
    is ClickTrackId.Database ->
        clickTrackFlow(id)
            .filterNotNull()
            .flatMapLatest { clickTrack ->
                clickTrack.currentCueIndex(progress)
                    .map { cueIndex -> PlayingNowItem.Track(id, clickTrack, cueIndex, isPaused) }
            }
}
