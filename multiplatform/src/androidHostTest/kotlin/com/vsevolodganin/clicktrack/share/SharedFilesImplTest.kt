package com.vsevolodganin.clicktrack.share

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.pm.LabeledIntent
import android.content.pm.ProviderInfo
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import com.vsevolodganin.clicktrack.MainActivity
import com.vsevolodganin.clicktrack.multiplatform.R
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import com.vsevolodganin.clicktrack.testutil.awaitOnMainLooper
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verifyOrder
import java.io.ByteArrayInputStream
import java.io.FileNotFoundException
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

class SharedFilesImplTest : PlatformTest() {
    private val readText = slot<() -> SharedFileText>()
    private val importer = mockk<ClickTrackImporter> { every { open(any(), capture(readText)) } returns Unit }
    private val activity: AppCompatActivity
    private val sharedFiles: SharedFilesImpl
    private val pickedUri = Uri.parse("content://picked/file")

    init {
        val controller = Robolectric.buildActivity(AppCompatActivity::class.java)
        activity = controller.get()
        activity.setTheme(androidx.appcompat.R.style.Theme_AppCompat)
        controller.create()
        sharedFiles = SharedFilesImpl(activity, importer, activity.contentResolver, mockk(relaxed = true))
        controller.start().resume()
    }

    private fun registerFileProvider() {
        val info = ProviderInfo().apply {
            packageName = activity.packageName
            name = FileProvider::class.java.name
            authority = "${activity.packageName}.shared-files"
            grantUriPermissions = true
            metaData = Bundle().apply { putInt("android.support.FILE_PROVIDER_PATHS", R.xml.shared_files) }
        }
        shadowOf(activity.packageManager).addOrUpdateProvider(info)
        Robolectric.buildContentProvider(FileProvider::class.java).create(info)
    }

    private fun pick(content: ByteArray) {
        shadowOf(activity.contentResolver).registerInputStream(pickedUri, ByteArrayInputStream(content))
        sharedFiles.choose()
        val request = shadowOf(activity).nextStartedActivityForResult
        shadowOf(activity).receiveResult(request.intent, Activity.RESULT_OK, Intent().setData(pickedUri))
    }

    @Test
    fun `given text when sharing then another app gets a readable json file`() {
        registerFileProvider()

        CoroutineScope(Dispatchers.Default).launch { sharedFiles.share("Song.clicktrack.json", "text") }
        awaitOnMainLooper { shadowOf(activity).peekNextStartedActivity() != null }

        val chooser = shadowOf(activity).nextStartedActivity
        val intent = IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java)!!
        val uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)!!
        assertEquals("application/json", intent.type)
        assertEquals("Song.clicktrack.json", uri.lastPathSegment)
        assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION, intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
        assertEquals("text", activity.contentResolver.openInputStream(uri)!!.reader().readText())
        val excluded = IntentCompat.getParcelableArrayExtra(chooser, Intent.EXTRA_EXCLUDE_COMPONENTS, ComponentName::class.java)!!
        assertEquals<Any>(activity.componentName, excluded.single())
        val added = IntentCompat.getParcelableArrayExtra(chooser, Intent.EXTRA_INITIAL_INTENTS, Intent::class.java)!!.single() as Intent
        assertEquals(MainActivity::class.java.name, added.component?.className)
        assertEquals(uri, added.data)
        assertEquals("Save to file", (added as LabeledIntent).loadLabel(activity.packageManager))
    }

    @Test
    fun `given picker when choosing a file then json and files of unknown types are offered`() {
        sharedFiles.choose()

        val intent = shadowOf(activity).nextStartedActivityForResult.intent
        assertEquals(Intent.ACTION_OPEN_DOCUMENT, intent.action)
        assertContentEquals(arrayOf("application/*", "text/*"), intent.getStringArrayExtra(Intent.EXTRA_MIME_TYPES))
    }

    @Test
    fun `given files from the picker and from another app when opening then only the latter is from another app`() {
        pick("Song".encodeToByteArray())
        sharedFiles.open(pickedUri.toString())

        verifyOrder {
            importer.open(isFromOtherApp = false, readText = any())
            importer.open(isFromOtherApp = true, readText = any())
        }
    }

    @Test
    fun `given picker when a file is picked then its text is opened`() {
        pick("Песня".encodeToByteArray())

        val text = readText.captured()

        assertEquals(SharedFileText.Text("Песня"), text)
    }

    @Test
    fun `given picker when a too large file is picked then it is reported`() {
        pick(ByteArray(ClickTrackFileFormat.MAX_FILE_SIZE + 1))

        val text = readText.captured()

        assertEquals(SharedFileText.TooLarge, text)
    }

    @Test
    fun `given providers that fail when opening their files then the files are unreadable`() {
        val errors = listOf(FileNotFoundException(), SecurityException(), IllegalArgumentException())

        val texts = errors.mapIndexed { index, error ->
            val uri = Uri.parse("content://failing/$index")
            shadowOf(activity.contentResolver).registerInputStreamSupplier(uri) { throw error }
            sharedFiles.open(uri.toString())
            readText.captured()
        }

        assertEquals(errors.map { SharedFileText.Unreadable }, texts)
    }
}
