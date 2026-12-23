package com.vsevolodganin.clicktrack.export

import android.net.Uri
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import io.mockk.mockk
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Test

class ExportTrackerTest {
    private val tracker = ExportTracker()
    private val id = ClickTrackId.Database(1)
    private val workId = UUID.randomUUID()
    private val clickTrack = ClickTrack("Track", emptyList(), loop = false)
    private val file = mockk<Uri>()
    private val finished = ExportState.Finished(clickTrack, fileSize = "1 MB", isListening = false)

    @Test
    fun `given visible app without notifications when export finishes then a message is sent`() = runTest {
        tracker.isAppVisible = true
        tracker.start(id, workId, clickTrack)

        tracker.finish(id, workId, finished, file, isNotified = false)

        assertEquals(ExportMessage.Result(id, finished), tracker.messages.first())
        assertEquals(file, tracker.file(id))
    }

    @Test
    fun `given result shown as a notification when export finishes then no message is sent`() = runTest {
        tracker.isAppVisible = true
        tracker.start(id, workId, clickTrack)

        tracker.finish(id, workId, finished, file, isNotified = true)

        assertEquals(finished, tracker.states.value[id])
        assertNull(withTimeoutOrNull(100) { tracker.messages.first() })
    }

    @Test
    fun `given open sheet when export finishes then only the sheet shows it`() = runTest {
        tracker.isAppVisible = true
        tracker.start(id, workId, clickTrack)
        tracker.openedSheet.value = id

        tracker.finish(id, workId, finished, file, isNotified = false)

        assertEquals(finished, tracker.states.value[id])
        assertNull(withTimeoutOrNull(100) { tracker.messages.first() })
    }

    @Test
    fun `given app in background when export finishes then no message is sent`() = runTest {
        tracker.start(id, workId, clickTrack)

        tracker.finish(id, workId, finished, file, isNotified = false)

        assertEquals(finished, tracker.states.value[id])
        assertNull(withTimeoutOrNull(100) { tracker.messages.first() })
    }

    @Test
    fun `given export replaced by a newer one when the older one reports then it is ignored`() {
        val newWorkId = UUID.randomUUID()
        tracker.start(id, workId, clickTrack)
        tracker.start(id, newWorkId, clickTrack)
        tracker.openedSheet.value = id

        tracker.updateProgress(id, workId, progress = 0.5f)
        tracker.stop(id, workId)

        assertEquals(ExportState.InProgress(clickTrack, progress = 0f), tracker.states.value[id])
        assertEquals(id, tracker.openedSheet.value)
    }

    @Test
    fun `given open sheet when export is stopped from the notification then the sheet closes`() {
        tracker.start(id, workId, clickTrack)
        tracker.openedSheet.value = id

        tracker.stop(id, workId)

        assertTrue(tracker.states.value.isEmpty())
        assertNull(tracker.openedSheet.value)
    }

    @Test
    fun `given running export when forgetting results then it goes on`() {
        tracker.start(id, workId, clickTrack)

        tracker.forgetResult(id)

        assertEquals(ExportState.InProgress(clickTrack, progress = 0f), tracker.states.value[id])
    }
}
