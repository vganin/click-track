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
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ImportMessage {
    data class Added(val names: List<String>) : ImportMessage

    data class AlreadyAdded(val names: List<String>) : ImportMessage

    data object InvalidFile : ImportMessage

    data object FileFromNewerVersion : ImportMessage
}

@SingleIn(MainControllerScope::class)
@Inject
class ClickTrackImporter(
    lifecycleOwner: LifecycleOwner,
    private val clickTrackRepository: ClickTrackRepository,
    private val fileFormat: ClickTrackFileFormat,
    private val navigation: ScreenStackNavigation,
    private val inAppExport: InAppExport,
) {
    private val scope = lifecycleOwner.coroutineScope(Dispatchers.Main)
    private val messageChannel = Channel<ImportMessage>(Channel.CONFLATED)

    val messages: Flow<ImportMessage> = messageChannel.receiveAsFlow()

    fun import(readText: () -> String?) {
        scope.launch {
            val content = withContext(Dispatchers.Default) { readText()?.let(fileFormat::decode) }
            when (content) {
                is ClickTrackFileContent.ClickTracks -> add(content.clickTracks)
                ClickTrackFileContent.FromNewerVersion -> messageChannel.send(ImportMessage.FileFromNewerVersion)
                ClickTrackFileContent.Invalid, null -> messageChannel.send(ImportMessage.InvalidFile)
            }
        }
    }

    private suspend fun add(clickTracks: List<ClickTrack>) {
        val result = withContext(Dispatchers.Default) { clickTrackRepository.insertMissing(clickTracks.distinct()) }
        inAppExport.closeSheet()
        navigation.resetTo(result.ids.singleOrNull()?.let(ScreenConfiguration::PlayClickTrack) ?: ScreenConfiguration.ClickTrackList)
        messageChannel.send(
            if (result.added.isEmpty()) {
                ImportMessage.AlreadyAdded(clickTracks.distinct().map { it.name })
            } else {
                ImportMessage.Added(result.added.map { it.name })
            },
        )
    }
}
