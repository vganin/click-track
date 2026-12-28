package com.vsevolodganin.clicktrack.share

import com.arkivanov.decompose.router.stack.navigate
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
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ImportMessage(val savedNames: List<String>)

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
    private var saveJob: Job? = null

    val messages: Flow<ImportMessage> = messageChannel.receiveAsFlow()
    val error: StateFlow<ClickTrackFileError?> = _error

    fun open(isFromOtherApp: Boolean = false, readText: () -> SharedFileText) {
        scope.launch {
            _error.value = null
            val content = withContext(Dispatchers.Default) {
                when (val text = readText()) {
                    is SharedFileText.Text -> fileFormat.decode(text.value)
                    SharedFileText.TooLarge -> ClickTrackFileError.TooLarge
                    SharedFileText.Unreadable -> ClickTrackFileError.Unreadable
                }
            }
            when (content) {
                is ClickTrackFileContent.ClickTracks -> show(content.clickTracks, isFromOtherApp)
                is ClickTrackFileError -> _error.value = content
            }
        }
    }

    fun save() {
        if (saveJob?.isActive == true) return
        val clickTracks = openedClickTracks.selected
        if (clickTracks.isEmpty()) return
        saveJob = scope.launch { save(clickTracks) }
    }

    fun onErrorDismiss() {
        _error.value = null
    }

    private fun show(clickTracks: List<ClickTrack>, isFromOtherApp: Boolean) {
        openedClickTracks.open(clickTracks, isFromOtherApp)
        navigate(ScreenConfiguration.OpenedFile)
    }

    private suspend fun save(clickTracks: List<ClickTrack>) {
        val ids = withContext(Dispatchers.Default) { clickTrackRepository.insertAll(clickTracks) }
        val savedId = ids.singleOrNull()
        if (savedId != null) {
            navigate(ScreenConfiguration.PlayClickTrack(savedId))
        } else {
            navigation.navigate { stack -> stack - ScreenConfiguration.OpenedFile }
        }
        messageChannel.send(ImportMessage(clickTracks.map { it.name }))
    }

    private fun navigate(configuration: ScreenConfiguration) {
        inAppExport.closeSheet()
        navigation.resetTo(configuration)
    }
}
