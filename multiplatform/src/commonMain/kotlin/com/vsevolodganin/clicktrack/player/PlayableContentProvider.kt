package com.vsevolodganin.clicktrack.player

import clicktrack.multiplatform.generated.resources.general_metronome_click_track_title
import com.vsevolodganin.clicktrack.common.StringResolver
import com.vsevolodganin.clicktrack.di.component.PlayerServiceScope
import com.vsevolodganin.clicktrack.metronome.metronomeClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.share.OpenedClickTracks
import com.vsevolodganin.clicktrack.soundlibrary.soundTestClickTrack
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.utils.MultiplatformRes
import com.vsevolodganin.clicktrack.utils.string
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@SingleIn(PlayerServiceScope::class)
@Inject
class PlayableContentProvider(
    private val clickTrackRepository: ClickTrackRepository,
    private val openedClickTracks: OpenedClickTracks,
    private val userPreferences: UserPreferencesRepository,
    private val stringResolver: StringResolver,
) {
    fun clickTrackFlow(id: ClickTrackId): Flow<ClickTrack?> {
        return when (id) {
            is ClickTrackId.Database -> {
                clickTrackRepository.getById(id).map { it?.value }
            }
            is ClickTrackId.Opened -> {
                openedClickTracks.items.map { items -> items.firstOrNull { it.id == id }?.value }.distinctUntilChanged()
            }
            is ClickTrackId.Builtin.ClickSoundsTest -> {
                flowOf(soundTestClickTrack())
            }
            is ClickTrackId.Builtin.Metronome -> flow {
                val name = stringResolver.resolve(MultiplatformRes.string.general_metronome_click_track_title)
                emitAll(metronomeFlow(name))
            }
        }
    }

    private fun metronomeFlow(name: String): Flow<ClickTrack> = combine(
        userPreferences.metronomeBpm.flow,
        userPreferences.metronomePattern.flow,
        userPreferences.metronomeTimeSignature.flow,
        userPreferences.metronomeBeatAccents.flow,
    ) { bpm, pattern, timeSignature, accents ->
        metronomeClickTrack(
            name = name,
            bpm = bpm,
            pattern = pattern,
            timeSignature = timeSignature,
            accents = accents,
        )
    }

    fun twoLayerPolyrhythmFlow(): Flow<TwoLayerPolyrhythm> = userPreferences.polyrhythm.flow
}
