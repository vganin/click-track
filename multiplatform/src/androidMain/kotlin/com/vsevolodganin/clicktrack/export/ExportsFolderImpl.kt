package com.vsevolodganin.clicktrack.export

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.DocumentsContract
import com.vsevolodganin.clicktrack.common.MediaStoreAccess
import com.vsevolodganin.clicktrack.common.audioFolder
import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.utils.log.Logger
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@ContributesBinding(MainControllerScope::class)
@Inject
class ExportsFolderImpl(
    private val activity: Activity,
    private val mediaStoreAccess: MediaStoreAccess,
    private val logger: Logger,
) : ExportsFolder {

    override suspend fun isEmpty(): Boolean = withContext(Dispatchers.IO) { !mediaStoreAccess.mayHaveAudioFiles() }

    override suspend fun open(): ExportsFolder.Result {
        val path = audioFolder
        val uri = DocumentsContract.buildDocumentUri(EXTERNAL_STORAGE_AUTHORITY, "$PRIMARY_VOLUME:$path")
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, DocumentsContract.Document.MIME_TYPE_DIR)
        return try {
            activity.startActivity(intent)
            ExportsFolder.Result.Opened
        } catch (e: ActivityNotFoundException) {
            logger.logError(TAG, "No app can open the exports folder", e)
            ExportsFolder.Result.Failed(path)
        } catch (e: SecurityException) {
            logger.logError(TAG, "Not allowed to open the exports folder", e)
            ExportsFolder.Result.Failed(path)
        }
    }

    private companion object {
        const val TAG = "ExportsFolder"
        const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"
        const val PRIMARY_VOLUME = "primary"
    }
}
