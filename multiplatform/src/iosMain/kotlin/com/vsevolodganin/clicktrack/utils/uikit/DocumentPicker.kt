package com.vsevolodganin.clicktrack.utils.uikit

import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.Foundation.NSURL
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIModalPresentationFormSheet
import platform.UniformTypeIdentifiers.UTType
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@SingleIn(MainControllerScope::class)
@Inject
class DocumentPicker {
    private var pickerDelegate: PickerDelegate? = null

    suspend fun pick(type: UTType): NSURL? = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            val delegate = PickerDelegate { file ->
                pickerDelegate = null
                if (continuation.isActive) continuation.resume(file)
            }
            pickerDelegate = delegate
            val picker = UIDocumentPickerViewController(
                forOpeningContentTypes = listOf(type),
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
