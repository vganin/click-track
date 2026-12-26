package com.vsevolodganin.clicktrack.share

import com.arkivanov.essenty.lifecycle.LifecycleOwner
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.ScreenStackNavigation
import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.export.InAppExport
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.utils.decompose.coroutineScope
import com.vsevolodganin.clicktrack.utils.decompose.resetTo
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ImportMessage {
    data class Saved(val names: List<String>) : ImportMessage

    data class AlreadySaved(val names: List<String>) : ImportMessage
}

@SingleIn(MainControllerScope::class)
@Inject
class ClickTrackImporter(
    lifecycleOwner: LifecycleOwner,
    private val clickTrackRepository: ClickTrackRepository,
    private val openedClickTracks: OpenedClickTracks,
    private val fileFormat: ClickTrackFileFormat,
    private val navigation: ScreenStackNavigation,
    private val inAppExport: InAppExport,
) {
    private val scope = lifecycleOwner.coroutineScope(Dispatchers.Main)
    private val messageChannel = Channel<ImportMessage>(Channel.CONFLATED)
    private val _error = MutableStateFlow<ClickTrackFileError?>(null)
    private var openJob: Job? = null
    private var saveJob: Job? = null

    val messages: Flow<ImportMessage> = messageChannel.receiveAsFlow()
    val error: StateFlow<ClickTrackFileError?> = _error

    fun open(readText: () -> SharedFileText) {
        openJob?.cancel()
        openJob = scope.launch {
            _error.value = null
            val content = withContext(Dispatchers.Default) {
                when (val text = readText()) {
                    is SharedFileText.Text -> fileFormat.decode(text.value)
                    SharedFileText.TooLarge -> ClickTrackFileError.TooLarge
                    SharedFileText.Unreadable -> ClickTrackFileError.Unreadable
                }
            }
            when (content) {
                is ClickTrackFileContent.ClickTracks -> show(content.clickTracks.distinct())
                is ClickTrackFileError -> _error.value = content
            }
        }
    }

    fun save() {
        if (saveJob?.isActive == true) return
        val clickTracks = openedClickTracks.items.value.map { it.value }
        if (clickTracks.isEmpty()) return
        saveJob = scope.launch { save(clickTracks) }
    }

    fun onErrorDismiss() {
        _error.value = null
    }

    private suspend fun show(clickTracks: List<ClickTrack>) {
        val stored = withContext(Dispatchers.Default) { clickTrackRepository.getAll().first().mapTo(mutableSetOf()) { it.value } }
        if (stored.containsAll(clickTracks)) {
            save(clickTracks)
        } else {
            openedClickTracks.open(clickTracks)
            navigate(ScreenConfiguration.OpenedFile)
        }
    }

    private suspend fun save(clickTracks: List<ClickTrack>) {
        val result = withContext(Dispatchers.Default) { clickTrackRepository.insertMissing(clickTracks) }
        navigate(result.ids.singleOrNull()?.let(ScreenConfiguration::PlayClickTrack) ?: ScreenConfiguration.ClickTrackList)
        messageChannel.send(
            if (result.added.isEmpty()) {
                ImportMessage.AlreadySaved(clickTracks.map { it.name })
            } else {
                ImportMessage.Saved(result.added.map { it.name })
            },
        )
    }

    private fun navigate(configuration: ScreenConfiguration) {
        inAppExport.closeSheet()
        navigation.resetTo(configuration)
    }
}
