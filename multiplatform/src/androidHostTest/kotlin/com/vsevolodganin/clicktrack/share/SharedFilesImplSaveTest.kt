package com.vsevolodganin.clicktrack.share

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import com.vsevolodganin.clicktrack.testutil.awaitOnMainLooper
import io.mockk.mockk
import java.io.ByteArrayOutputStream
import java.io.FileNotFoundException
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.shadows.ShadowToast

class SharedFilesImplSaveTest : PlatformTest() {
    private val target = Uri.parse("content://documents/1")
    private val saved = ByteArrayOutputStream()

    private class Screen(val controller: ActivityController<AppCompatActivity>, state: Bundle? = null) {
        val activity: AppCompatActivity = controller.get()
        val sharedFiles: SharedFilesImpl
        val source: Uri = Uri.parse("content://${activity.packageName}.shared-files/1/Song.clicktrack.json")

        init {
            activity.setTheme(androidx.appcompat.R.style.Theme_AppCompat)
            controller.create(state)
            sharedFiles = SharedFilesImpl(activity, mockk(), activity.contentResolver, mockk(relaxed = true))
            controller.start().resume()
            shadowOf(activity.contentResolver).registerInputStream(source, "text".byteInputStream())
        }
    }

    private fun screen(state: Bundle? = null) = Screen(Robolectric.buildActivity(AppCompatActivity::class.java), state)

    @Test
    fun `given shared file when saving then a place is asked for with its name`() {
        val screen = screen()

        screen.sharedFiles.save(screen.source)

        val request = shadowOf(screen.activity).nextStartedActivityForResult.intent
        assertEquals(Intent.ACTION_CREATE_DOCUMENT, request.action)
        assertEquals("application/json", request.type)
        assertEquals("Song.clicktrack.json", request.getStringExtra(Intent.EXTRA_TITLE))
    }

    @Test
    fun `given file of another provider when saving then it is ignored`() {
        val screen = screen()

        screen.sharedFiles.save(Uri.parse("content://other/Song.clicktrack.json"))

        assertNull(shadowOf(screen.activity).nextStartedActivityForResult)
    }

    @Test
    fun `given chosen place when saving then the file is written there`() {
        val screen = screen()
        shadowOf(screen.activity.contentResolver).registerOutputStream(target, saved)
        screen.sharedFiles.save(screen.source)
        val request = shadowOf(screen.activity).nextStartedActivityForResult

        shadowOf(screen.activity).receiveResult(request.intent, Activity.RESULT_OK, Intent().setData(target))
        awaitOnMainLooper { saved.size() > 0 }

        assertEquals("text", saved.toByteArray().decodeToString())
    }

    @Test
    fun `given app closed while choosing a place when it is chosen then the file is written there`() {
        val closed = screen()
        closed.sharedFiles.save(closed.source)
        val request = shadowOf(closed.activity).nextStartedActivityForResult
        val state = Bundle()
        closed.controller.pause().stop().saveInstanceState(state).destroy()
        val restored = screen(state)
        shadowOf(restored.activity.contentResolver).registerOutputStream(target, saved)

        restored.activity.activityResultRegistry.dispatchResult(request.requestCode, Activity.RESULT_OK, Intent().setData(target))
        awaitOnMainLooper { saved.size() > 0 }

        assertEquals("text", saved.toByteArray().decodeToString())
    }

    @Test
    fun `given place that cannot be written when saving then the failure is reported`() {
        val screen = screen()
        shadowOf(screen.activity.contentResolver).registerOutputStreamSupplier(target) { throw FileNotFoundException() }
        screen.sharedFiles.save(screen.source)
        val request = shadowOf(screen.activity).nextStartedActivityForResult

        shadowOf(screen.activity).receiveResult(request.intent, Activity.RESULT_OK, Intent().setData(target))
        awaitOnMainLooper { ShadowToast.getLatestToast() != null }

        assertEquals("Couldn’t save the file", ShadowToast.getTextOfLatestToast())
    }
}
