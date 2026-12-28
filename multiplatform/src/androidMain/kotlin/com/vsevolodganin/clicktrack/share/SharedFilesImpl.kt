package com.vsevolodganin.clicktrack.share

import android.content.ClipData
import android.content.ContentResolver
import android.content.Intent
import android.content.pm.LabeledIntent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import com.vsevolodganin.clicktrack.MainActivity
import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.multiplatform.R
import com.vsevolodganin.clicktrack.utils.log.Logger
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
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
        if (uri != null) importer.open { readText(uri) }
    }

    private val authority = "${activity.packageName}.shared-files"
    private var fileToSave = activity.savedStateRegistry.consumeRestoredStateForKey(TAG)?.getString(FILE_TO_SAVE)
    private val saveLauncher = activity.registerForActivityResult(ActivityResultContracts.CreateDocument(JSON_TYPE)) { target ->
        val source = fileToSave?.toUri()
        if (source != null && target != null) save(source, target)
    }

    init {
        activity.savedStateRegistry.registerSavedStateProvider(TAG) { Bundle().apply { putString(FILE_TO_SAVE, fileToSave) } }
    }

    override suspend fun share(name: String, text: String) {
        val file = try {
            withContext(Dispatchers.IO) { write(name, text) }
        } catch (e: IOException) {
            logger.logError(TAG, "Failed to write a file to share", e)
            return
        }
        val uri = FileProvider.getUriForFile(activity, authority, file)
        withContext(Dispatchers.Main) { activity.startActivity(shareIntent(uri)) }
    }

    override fun choose() = launcher.launch(OPENABLE_TYPES)

    override fun open(uri: String) = importer.open(isFromOtherApp = true) { readText(uri.toUri()) }

    fun save(uri: Uri) {
        fileToSave = uri.toString()
        saveLauncher.launch(uri.lastPathSegment.orEmpty())
    }

    private fun save(source: Uri, target: Uri) {
        activity.lifecycleScope.launch {
            val isSaved = withContext(Dispatchers.IO) { copy(source, target) }
            if (!isSaved) Toast.makeText(activity, R.string.save_file_failed, Toast.LENGTH_LONG).show()
        }
    }

    private fun copy(source: Uri, target: Uri): Boolean = try {
        contentResolver.openInputStream(source)!!.use { input ->
            contentResolver.openOutputStream(target)!!.use { output -> input.copyTo(output) }
        }
        true
    } catch (e: Exception) {
        logger.logError(TAG, "Failed to save a file", e)
        false
    }

    private fun write(name: String, text: String): File {
        val directory = activity.cacheDir.resolve(DIRECTORY).resolve(UUID.randomUUID().toString()).apply { mkdirs() }
        return directory.resolve(name).apply { writeText(text) }
    }

    private fun readText(uri: Uri): SharedFileText = try {
        val maxSize = ClickTrackFileFormat.MAX_FILE_SIZE
        val bytes = contentResolver.openInputStream(uri)!!.buffered().use { it.iterator().asSequence().take(maxSize + 1).toList() }
        if (bytes.size > maxSize) SharedFileText.TooLarge else SharedFileText.Text(bytes.toByteArray().decodeToString())
    } catch (e: Exception) {
        logger.logError(TAG, "Failed to read a file", e)
        SharedFileText.Unreadable
    }

    private fun shareIntent(uri: Uri): Intent {
        val intent = Intent(Intent.ACTION_SEND)
            .setType(JSON_TYPE)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .apply { clipData = ClipData.newRawUri(null, uri) }
        val saveIntent = Intent(Intent.ACTION_CREATE_DOCUMENT, uri, activity, MainActivity::class.java)
        val labeledSaveIntent = LabeledIntent(saveIntent, activity.packageName, R.string.save_file, R.drawable.ic_save_file)
        return Intent.createChooser(intent, null)
            .putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(labeledSaveIntent))
            .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(activity.componentName))
    }

    private companion object {
        const val TAG = "SharedFiles"
        const val FILE_TO_SAVE = "file_to_save"
        const val DIRECTORY = "shared"
        const val JSON_TYPE = "application/json"
        val OPENABLE_TYPES = arrayOf("application/*", "text/*")
    }
}
