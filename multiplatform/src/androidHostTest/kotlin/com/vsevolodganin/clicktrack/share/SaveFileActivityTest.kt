package com.vsevolodganin.clicktrack.share

import android.app.Activity
import android.content.Intent
import android.net.Uri
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import com.vsevolodganin.clicktrack.testutil.awaitOnMainLooper
import java.io.ByteArrayOutputStream
import java.io.FileNotFoundException
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowToast

class SaveFileActivityTest : PlatformTest() {
    private val source = Uri.parse("content://shared/Song.clicktrack.json")
    private val target = Uri.parse("content://documents/1")
    private val activity = Robolectric.buildActivity(SaveFileActivity::class.java, Intent(null, source)).setup().get()
    private val request = shadowOf(activity).nextStartedActivityForResult.intent
    private val resolver = shadowOf(activity.contentResolver)

    init {
        resolver.registerInputStream(source, "text".byteInputStream())
    }

    @Test
    fun `given file when saving then a place is asked for with its name`() {
        assertEquals(Intent.ACTION_CREATE_DOCUMENT, request.action)
        assertEquals("application/json", request.type)
        assertEquals("Song.clicktrack.json", request.getStringExtra(Intent.EXTRA_TITLE))
    }

    @Test
    fun `given chosen place when saving then the file is written there`() {
        val output = ByteArrayOutputStream()
        resolver.registerOutputStream(target, output)

        shadowOf(activity).receiveResult(request, Activity.RESULT_OK, Intent().setData(target))
        awaitOnMainLooper { activity.isFinishing }

        assertEquals("text", output.toByteArray().decodeToString())
        assertNull(ShadowToast.getLatestToast())
    }

    @Test
    fun `given place that cannot be written when saving then the failure is reported`() {
        resolver.registerOutputStreamSupplier(target) { throw FileNotFoundException() }

        shadowOf(activity).receiveResult(request, Activity.RESULT_OK, Intent().setData(target))
        awaitOnMainLooper { activity.isFinishing }

        assertEquals("Couldn’t save the file", ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun `given place selection when it is cancelled then the activity closes`() {
        shadowOf(activity).receiveResult(request, Activity.RESULT_CANCELED, null)

        assertTrue(activity.isFinishing)
        assertNull(ShadowToast.getLatestToast())
    }
}
