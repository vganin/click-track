package com.vsevolodganin.clicktrack.share

import android.content.ClipData
import android.content.ComponentName
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.utils.log.Logger
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@SingleIn(MainControllerScope::class)
@ContributesBinding(MainControllerScope::class)
@Inject
class SharedFilesImpl(
    private val activity: AppCompatActivity,
    private val importer: ClickTrackImporter,
    private val contentResolver: ContentResolver,
    private val logger: Logger,
) : SharedFiles {
    private val launcher = activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) open(uri)
    }

    override suspend fun share(name: String, text: String) {
        val file = try {
            withContext(Dispatchers.IO) { write(name, text) }
        } catch (e: IOException) {
            logger.logError(TAG, "Failed to write a file to share", e)
            return
        }
        val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.shared-files", file)
        withContext(Dispatchers.Main) { activity.startActivity(shareIntent(uri)) }
    }

    override fun choose() = launcher.launch(OPENABLE_TYPES)

    override fun open(uri: String) = open(uri.toUri())

    private fun open(uri: Uri) = importer.open { readText(uri) }

    private fun write(name: String, text: String): File {
        val root = activity.cacheDir.resolve(DIRECTORY)
        val oldestKept = System.currentTimeMillis() - KEEP_TIME.inWholeMilliseconds
        root.listFiles()?.filter { it.lastModified() < oldestKept }?.forEach(File::deleteRecursively)
        val directory = root.resolve(UUID.randomUUID().toString()).apply { mkdirs() }
        return directory.resolve(name).apply { writeText(text) }
    }

    private fun readText(uri: Uri): SharedFileText {
        return try {
            contentResolver.openInputStream(uri)?.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    output.write(buffer, 0, count)
                    if (output.size() > ClickTrackFileFormat.MAX_FILE_SIZE) return SharedFileText.TooLarge
                }
                SharedFileText.Text(output.toByteArray().decodeToString())
            } ?: SharedFileText.Unreadable
        } catch (e: IOException) {
            unreadable(e)
        } catch (e: RuntimeException) {
            unreadable(e)
        }
    }

    private fun unreadable(cause: Exception): SharedFileText {
        logger.logError(TAG, "Failed to read a file", cause)
        return SharedFileText.Unreadable
    }

    private fun shareIntent(uri: Uri): Intent {
        val intent = Intent(Intent.ACTION_SEND)
            .setType(JSON_TYPE)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .apply { clipData = ClipData.newRawUri(null, uri) }
        return Intent.createChooser(intent, null)
            .putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(Intent(null, uri, activity, SaveFileActivity::class.java)))
            .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(activity, OpenFileActivity::class.java)))
    }

    private companion object {
        const val TAG = "SharedFiles"
        const val DIRECTORY = "shared"
        const val JSON_TYPE = "application/json"
        val OPENABLE_TYPES = arrayOf("application/*", "text/*")
        val KEEP_TIME = 1.days
    }
}
