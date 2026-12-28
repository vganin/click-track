package com.vsevolodganin.clicktrack.share

import android.content.Intent
import android.net.Uri
import com.vsevolodganin.clicktrack.MainActivity
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

class OpenFileActivityTest : PlatformTest() {
    private val file = Uri.parse("content://other.app/song.clicktrack.json")

    private fun open(intent: Intent): Intent? {
        val activity = Robolectric.buildActivity(OpenFileActivity::class.java, intent).create().get()
        assertTrue(activity.isFinishing)
        return shadowOf(activity).nextStartedActivity
    }

    @Test
    fun `given files from other apps when opening then the main activity gets them in its own task`() {
        val intents = listOf(
            Intent(Intent.ACTION_VIEW).setDataAndType(file, "application/json"),
            Intent(Intent.ACTION_SEND).setType("application/json").putExtra(Intent.EXTRA_STREAM, file),
        )

        val started = intents.map { open(it)!! }

        for (intent in started) {
            assertEquals(MainActivity::class.java.name, intent.component?.className)
            assertEquals(Intent.ACTION_VIEW, intent.action)
            assertEquals(file, intent.data)
            assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION, intent.flags)
        }
    }

    @Test
    fun `given intents without a new file when opening then nothing is started`() {
        val intents = listOf(
            Intent(Intent.ACTION_VIEW, file).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY),
            Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, "text"),
        )

        val started = intents.map(::open)

        started.forEach(::assertNull)
    }
}
