package com.vsevolodganin.clicktrack.soundlibrary

import android.content.ContentResolver
import android.content.UriPermission
import android.database.MatrixCursor
import android.net.Uri
import android.provider.OpenableColumns
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import com.vsevolodganin.clicktrack.utils.log.Logger
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test

class DocumentMetadataHelperTest : PlatformTest() {
    private val uri = "content://sounds/1"
    private val contentResolver = mockk<ContentResolver>()
    private val logger = mockk<Logger>(relaxed = true)
    private val helper = DocumentMetadataHelper(contentResolver, logger)

    private fun queryReturns(cursor: MatrixCursor?) {
        every { contentResolver.query(Uri.parse(uri), null, null, null, null, null) } returns cursor
    }

    private fun queryThrows() {
        every { contentResolver.query(Uri.parse(uri), null, null, null, null, null) } throws SecurityException()
    }

    @Test
    fun `given document with row when checking accessibility then it is accessible`() {
        queryReturns(MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME)).apply { addRow(arrayOf("Name")) })

        val accessible = helper.isAccessible(uri)

        assertTrue(accessible)
    }

    @Test
    fun `given empty document when checking accessibility then it is not accessible`() {
        queryReturns(MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME)))

        val accessible = helper.isAccessible(uri)

        assertFalse(accessible)
    }

    @Test
    fun `given missing document when checking accessibility then it is not accessible`() {
        queryReturns(null)

        val accessible = helper.isAccessible(uri)

        assertFalse(accessible)
    }

    @Test
    fun `given revoked access when checking accessibility then it is not accessible`() {
        queryThrows()

        val accessible = helper.isAccessible(uri)

        assertFalse(accessible)
    }

    @Test
    fun `given persisted read permission when checking permission then it is granted`() {
        every { contentResolver.persistedUriPermissions } returns listOf(permission(uri, read = true))

        val granted = helper.hasReadPermission(uri)

        assertTrue(granted)
    }

    @Test
    fun `given only other or write permissions when checking permission then it is not granted`() {
        every { contentResolver.persistedUriPermissions } returns
            listOf(permission("content://other", read = true), permission(uri, read = false))

        val granted = helper.hasReadPermission(uri)

        assertFalse(granted)
    }

    @Test
    fun `given document with display name when getting name then it is returned`() {
        queryReturns(MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME)).apply { addRow(arrayOf("Click.wav")) })

        val name = helper.getDisplayName(uri)

        assertEquals("Click.wav", name)
    }

    @Test
    fun `given document without display name column when getting name then null is returned`() {
        queryReturns(MatrixCursor(arrayOf("other")).apply { addRow(arrayOf("value")) })

        val name = helper.getDisplayName(uri)

        assertNull(name)
    }

    @Test
    fun `given empty or missing document when getting name then null is returned`() {
        queryReturns(MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME)))

        val name = helper.getDisplayName(uri)

        assertNull(name)
    }

    @Test
    fun `given revoked access when getting name then error is logged and null is returned`() {
        queryThrows()

        val name = helper.getDisplayName(uri)

        assertNull(name)
        verify { logger.logError(any(), any(), any<SecurityException>()) }
    }

    private fun permission(uri: String, read: Boolean) = mockk<UriPermission> {
        every { this@mockk.uri } returns Uri.parse(uri)
        every { isReadPermission } returns read
    }
}
