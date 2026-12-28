package com.vsevolodganin.clicktrack.soundlibrary

import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.model.ClickSoundSource
import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.storage.ClickSoundsRepository
import com.vsevolodganin.clicktrack.utils.uikit.DocumentPicker
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import platform.UniformTypeIdentifiers.UTTypeAudio

@SingleIn(MainControllerScope::class)
@Inject
actual class SoundChooser(
    private val clickSoundsRepository: ClickSoundsRepository,
    private val userSoundFiles: UserSoundFiles,
    private val documentPicker: DocumentPicker,
) {
    actual suspend fun launchFor(
        id: ClickSoundsId.Database,
        type: ClickSoundType,
    ) {
        val pickedFile = documentPicker.pick(UTTypeAudio) ?: return
        val uri = withContext(Dispatchers.Default) { userSoundFiles.import(pickedFile) } ?: return
        clickSoundsRepository.update(id, type, ClickSoundSource(uri))
        val referencedUris = clickSoundsRepository.getAll().first()
            .flatMap { it.value.asIterable }
            .mapTo(mutableSetOf(), ClickSoundSource::uri)
        withContext(Dispatchers.Default) { userSoundFiles.removeUnreferenced(referencedUris) }
    }
}
