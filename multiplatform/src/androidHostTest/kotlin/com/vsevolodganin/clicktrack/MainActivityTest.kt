package com.vsevolodganin.clicktrack

import android.content.Intent
import android.net.Uri
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

class MainActivityTest : PlatformTest() {
    @Test
    fun `given file opened in the task of another app when starting then the app restarts in its own task`() {
        val file = Uri.parse("content://other.app/song.clicktrack.json")
        val opened = Intent(Intent.ACTION_VIEW)
            .setDataAndType(file, "application/json")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val controller = Robolectric.buildActivity(MainActivity::class.java, opened)
        val activity = controller.get()
        shadowOf(activity).setIsTaskRoot(false)

        controller.create()

        val restarted = shadowOf(activity).nextStartedActivity
        assertTrue(activity.isFinishing)
        assertEquals(file, restarted.data)
        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION, restarted.flags)
    }
}
