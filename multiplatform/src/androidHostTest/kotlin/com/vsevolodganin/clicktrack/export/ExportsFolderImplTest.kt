package com.vsevolodganin.clicktrack.export

import android.app.Activity
import android.content.Intent
import android.provider.DocumentsContract
import com.vsevolodganin.clicktrack.common.MediaStoreAccess
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import io.mockk.mockk
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

class ExportsFolderImplTest : PlatformTest() {
    private val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    private val folder = ExportsFolderImpl(
        activity = activity,
        mediaStoreAccess = MediaStoreAccess(mockk(relaxed = true), mockk(relaxed = true)),
        logger = mockk(relaxed = true),
    )

    @Test
    fun `given app that shows folders when opening exports then it gets their folder`() = runTest {
        val expectedUri = "content://com.android.externalstorage.documents/document/primary%3AMusic%2FClickTrack"

        val result = folder.open()

        val intent = shadowOf(activity).nextStartedActivity
        assertEquals(ExportsFolder.Result.Opened, result)
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(expectedUri, intent.dataString)
        assertEquals(DocumentsContract.Document.MIME_TYPE_DIR, intent.type)
    }

    @Test
    @Config(sdk = [28])
    fun `given old android when opening exports then music folder is opened`() = runTest {
        val expectedUri = "content://com.android.externalstorage.documents/document/primary%3AMusic"

        folder.open()

        assertEquals(expectedUri, shadowOf(activity).nextStartedActivity.dataString)
    }

    @Test
    fun `given no app that shows folders when opening exports then path is returned`() = runTest {
        shadowOf(activity.application).checkActivities(true)

        val result = folder.open()

        assertEquals(ExportsFolder.Result.Failed("Music/ClickTrack"), result)
        assertNull(shadowOf(activity).nextStartedActivity)
    }
}
