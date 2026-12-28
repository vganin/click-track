package com.vsevolodganin.clicktrack.openedfile

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.navigate
import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import com.arkivanov.essenty.instancekeeper.getOrCreate
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.ScreenStackNavigation
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.player.PlayerServiceAccess
import com.vsevolodganin.clicktrack.share.ClickTrackImporter
import com.vsevolodganin.clicktrack.share.OpenedClickTrack
import com.vsevolodganin.clicktrack.share.OpenedClickTracks
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.utils.decompose.coroutineScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@AssistedInject
class OpenedFileViewModelImpl(
    @Assisted componentContext: ComponentContext,
    private val navigation: ScreenStackNavigation,
    private val openedClickTracks: OpenedClickTracks,
    private val playerServiceAccess: PlayerServiceAccess,
    private val importer: ClickTrackImporter,
    clickTrackRepository: ClickTrackRepository,
) : OpenedFileViewModel, ComponentContext by componentContext {

    @AssistedFactory
    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
        ): OpenedFileViewModelImpl
    }

    private val scope = coroutineScope()

    override val state: StateFlow<OpenedFileState> = combine(
        openedClickTracks.items.filter { it.isNotEmpty() },
        openedClickTracks.deselected,
        clickTrackRepository.getAll().map { stored -> stored.mapTo(mutableSetOf()) { it.value } },
        playerServiceAccess.playbackState(),
        ::createState,
    ).stateIn(
        scope,
        SharingStarted.Eagerly,
        createState(openedClickTracks.items.value, openedClickTracks.deselected.value, stored = emptySet(), playback = null),
    )

    init {
        instanceKeeper.getOrCreate(key = "fileCloser") { FileCloser(openedClickTracks) }

        scope.launch(Dispatchers.Main) {
            if (openedClickTracks.items.value.isEmpty()) close()
        }
    }

    override fun onBackClick() = close()

    override fun onItemTogglePlay(id: ClickTrackId.Opened) {
        val progress = state.value.items.firstOrNull { it.id == id }?.progress
        when {
            progress == null -> playerServiceAccess.start(id)
            progress.isPaused -> playerServiceAccess.resume()
            else -> playerServiceAccess.pause()
        }
    }

    override fun onItemToggleSelection(id: ClickTrackId.Opened) = openedClickTracks.toggleSelection(id)

    override fun onToggleSelectionOfAll() = openedClickTracks.toggleSelectionOfAll()

    override fun onSaveClick() = importer.save()

    private fun close() = navigation.navigate { stack -> stack - ScreenConfiguration.OpenedFile }

    private fun createState(
        items: List<OpenedClickTrack>,
        deselected: Set<ClickTrackId.Opened>,
        stored: Set<ClickTrack>,
        playback: PlaybackState?,
    ) = OpenedFileState(
        items.map {
            OpenedFileState.Item(
                id = it.id,
                clickTrack = it.value,
                progress = playback?.takeIf { playback -> playback.id == it.id }?.progress,
                isSelected = it.id !in deselected,
                isDuplicate = it.value in stored,
            )
        },
    )

    private class FileCloser(private val openedClickTracks: OpenedClickTracks) : InstanceKeeper.Instance {
        override fun onDestroy() = openedClickTracks.close()
    }
}
