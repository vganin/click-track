package com.vsevolodganin.clicktrack.export

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationManagerCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.essenty.lifecycle.stop
import com.vsevolodganin.clicktrack.common.MediaStoreAccess
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.multiplatform.R
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.FakeExportsFolder
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess
import com.vsevolodganin.clicktrack.testutil.MainDispatcherTest
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import com.vsevolodganin.clicktrack.utils.android.PermissionsHelper
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class InAppExportImplTest : MainDispatcherTest() {
    private val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    private val componentContext = TestComponentContext()
    private val tracker = ExportTracker()
    private val repository = ClickTrackRepository(createTestDatabase(), Json)
    private val clickTrack = ClickTrack(
        name = "Track",
        cues = listOf(Cue(bpm = 60.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Beats(10))),
        loop = false,
    )
    private val id = repository.insert(clickTrack)
    private val file = Uri.parse("content://media/external/audio/media/1")
    private val workManager = mockk<WorkManager>(relaxed = true)
    private val notificationManager = mockk<NotificationManagerCompat>(relaxed = true)
    private val permissionsHelper = mockk<PermissionsHelper>()
    private val mediaStoreAccess = mockk<MediaStoreAccess> { every { hasAudioFile(any()) } returns true }
    private val exportsFolder = FakeExportsFolder()
    private val player = FakePlayerServiceAccess()
    private val previewPlayer = object : ExportPreviewPlayer {
        override suspend fun play(file: Uri) = awaitCancellation()
    }

    private val export = InAppExportImpl(
        activity = activity,
        lifecycleOwner = componentContext.context,
        tracker = tracker,
        clickTrackRepository = repository,
        workManager = workManager,
        notificationManager = notificationManager,
        permissionsHelper = permissionsHelper,
        mediaStoreAccess = mediaStoreAccess,
        exportsFolder = exportsFolder,
        previewPlayer = previewPlayer,
        playerServiceAccess = player,
    )

    private fun finishExport() {
        val workId = UUID.randomUUID()
        tracker.start(id, workId, clickTrack)
        tracker.finish(id, workId, ExportState.Finished(clickTrack, fileSize = "1 MB", isListening = false), file, isNotified = false)
    }

    private fun verifyEnqueued(times: Int) = verify(exactly = times) {
        workManager.enqueueUniqueWork(id.toString(), ExistingWorkPolicy.REPLACE, any<OneTimeWorkRequest>())
    }

    private suspend fun awaitListening(isListening: Boolean) =
        export.states.awaitValue { (it[id] as? ExportState.Finished)?.isListening == isListening }

    @Test
    fun `given modern android when starting export then work is enqueued without asking permission`() = runTest {
        export.start(id)

        export.states.awaitValue { id in it }
        assertEquals(ExportState.InProgress(clickTrack, progress = 0f), export.states.value[id])
        verify(timeout = 1000) { workManager.enqueueUniqueWork(id.toString(), any(), any<OneTimeWorkRequest>()) }
        coVerify(exactly = 0) { permissionsHelper.requestPermission(any()) }
    }

    @Test
    @Config(sdk = [28])
    fun `given old android with storage permission denied when starting export then the sheet closes`() = runTest {
        coEvery { permissionsHelper.requestPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) } returns false
        export.openSheet(id)

        export.start(id)

        export.openedSheet.awaitValue { it == null }
        verifyEnqueued(times = 0)
    }

    @Test
    @Config(sdk = [28])
    fun `given old android with storage permission granted when starting export then work is enqueued`() = runTest {
        coEvery { permissionsHelper.requestPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) } returns true

        export.start(id)

        export.states.awaitValue { id in it }
        verify(timeout = 1000) { workManager.enqueueUniqueWork(id.toString(), any(), any<OneTimeWorkRequest>()) }
    }

    @Test
    fun `given running export of the same click track when starting it again then it goes on`() = runTest {
        val workId = UUID.randomUUID()
        tracker.start(id, workId, clickTrack)
        tracker.updateProgress(id, workId, progress = 0.5f)

        export.start(id)

        assertEquals(ExportState.InProgress(clickTrack, progress = 0.5f), export.states.value[id])
        verifyEnqueued(times = 0)
    }

    @Test
    fun `given running export of an edited click track when starting it again then it starts over`() = runTest {
        tracker.start(id, UUID.randomUUID(), clickTrack.copy(name = "Old name"))

        export.start(id)

        export.states.awaitValue { it[id]?.clickTrack == clickTrack }
        verify(timeout = 1000) { workManager.enqueueUniqueWork(id.toString(), ExistingWorkPolicy.REPLACE, any<OneTimeWorkRequest>()) }
    }

    @Test
    fun `given running export when cancelling it then work is cancelled and the sheet closes`() {
        tracker.start(id, UUID.randomUUID(), clickTrack)
        export.openSheet(id)

        export.cancel(id)

        verify { workManager.cancelUniqueWork(id.toString()) }
        assertTrue(export.states.value.isEmpty())
        assertNull(export.openedSheet.value)
    }

    @Test
    fun `given finished export when sharing it then its file is shared`() = runTest {
        finishExport()

        export.share(id)

        val chooser = awaitStartedActivity()
        val shareIntent = chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals(file, shareIntent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java))
    }

    @Test
    fun `given deleted file when sharing it then it is reported as missing and its notification is removed`() = runTest {
        finishExport()
        export.messages.first()
        every { mediaStoreAccess.hasAudioFile(file) } returns false

        export.share(id)

        assertIs<ExportState.Missing>(assertIs<ExportMessage.Result>(export.messages.first()).state)
        verify(timeout = 1000) { notificationManager.cancel(id.value.toString(), R.id.notification_export_result) }
        assertNull(shadowOf(activity).nextStartedActivity)
    }

    @Test
    fun `given finished export when listening then playback is paused until listening is toggled again`() = runBlocking {
        finishExport()

        export.toggleListening(id)
        awaitListening(true)
        export.toggleListening(id)

        awaitListening(false)
        assertEquals(listOf<FakePlayerServiceAccess.Call>(FakePlayerServiceAccess.Call.Pause), player.calls)
    }

    @Test
    fun `given listening when the app goes to the background then listening stops`() = runBlocking {
        finishExport()
        export.toggleListening(id)
        awaitListening(true)

        componentContext.lifecycle.stop()

        awaitListening(false)
        assertFalse(tracker.isAppVisible)
    }

    @Test
    fun `given finished export with its sheet open when returning to the app then its notification stays`() {
        finishExport()
        export.openSheet(id)
        componentContext.lifecycle.stop()

        componentContext.lifecycle.resume()

        verify(exactly = 0) { notificationManager.cancel(any(), any()) }
        assertTrue(tracker.isAppVisible)
    }

    @Test
    fun `given folder that cannot be opened when showing it then the sheet closes and a message tells where it is`() = runTest {
        exportsFolder.result = ExportsFolder.Result.Failed("Music/ClickTrack")
        export.openSheet(id)

        export.showInFiles()

        assertEquals(ExportMessage.FolderNotOpened("Music/ClickTrack"), export.messages.first())
        assertNull(export.openedSheet.value)
    }

    @Test
    fun `given open sheet when the app is closed then the sheet does not come back`() {
        export.openSheet(id)

        componentContext.lifecycle.destroy()

        assertNull(export.openedSheet.value)
    }

    private suspend fun awaitStartedActivity(): Intent = withContext(Dispatchers.Default) {
        withTimeout(10.seconds) {
            var intent = shadowOf(activity).nextStartedActivity
            while (intent == null) {
                delay(20.milliseconds)
                intent = shadowOf(activity).nextStartedActivity
            }
            intent
        }
    }
}
