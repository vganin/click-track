package com.vsevolodganin.clicktrack.soundlibrary

import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.model.ClickSoundSource
import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.storage.ClickSoundsRepository
import com.vsevolodganin.clicktrack.utils.uikit.topViewController
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.Foundation.NSURL
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIModalPresentationFormSheet
import platform.UniformTypeIdentifiers.UTTypeAudio
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@SingleIn(MainControllerScope::class)
@Inject
actual class SoundChooser(
    private val clickSoundsRepository: ClickSoundsRepository,
    private val userSoundFiles: UserSoundFiles,
) {
    private var pickerDelegate: PickerDelegate? = null

    actual suspend fun launchFor(
        id: ClickSoundsId.Database,
        type: ClickSoundType,
    ) {
        val pickedFile = pickAudioFile() ?: return
        val uri = withContext(Dispatchers.Default) { userSoundFiles.import(pickedFile) } ?: return
        clickSoundsRepository.update(id, type, ClickSoundSource(uri))
        val referencedUris = clickSoundsRepository.getAll().first()
            .flatMap { it.value.asIterable }
            .mapTo(mutableSetOf(), ClickSoundSource::uri)
        withContext(Dispatchers.Default) { userSoundFiles.removeUnreferenced(referencedUris) }
    }

    private suspend fun pickAudioFile(): NSURL? = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            val delegate = PickerDelegate { file ->
                pickerDelegate = null
                if (continuation.isActive) continuation.resume(file)
            }
            pickerDelegate = delegate
            val picker = UIDocumentPickerViewController(
                forOpeningContentTypes = listOf(UTTypeAudio),
                asCopy = true,
            ).apply {
                this.delegate = delegate
                modalPresentationStyle = UIModalPresentationFormSheet
                allowsMultipleSelection = false
            }

            continuation.invokeOnCancellation {
                dispatch_async(dispatch_get_main_queue()) {
                    pickerDelegate = null
                    picker.delegate = null
                    picker.dismissViewControllerAnimated(true, completion = null)
                }
            }

            val presenter = topViewController()
            if (presenter == null) {
                pickerDelegate = null
                continuation.resume(null)
            } else {
                presenter.presentViewController(picker, animated = true, completion = null)
            }
        }
    }

    private class PickerDelegate(
        private val onResult: (NSURL?) -> Unit,
    ) : NSObject(), UIDocumentPickerDelegateProtocol {

        override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
            onResult(didPickDocumentsAtURLs.firstOrNull() as? NSURL)
        }

        override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
            onResult(null)
        }
    }
}
