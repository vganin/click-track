package com.vsevolodganin.clicktrack

import android.app.Application
import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.vsevolodganin.clicktrack.export.ExportState
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.share.SharedFilesImpl
import com.vsevolodganin.clicktrack.testutil.FakeInAppExport
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.mutableScreenStackOf
import io.mockk.mockk
import io.mockk.verify
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import org.junit.Test

class IntentProcessorTest : PlatformTest() {
    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val intentFactory = IntentFactory(application)
    private val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.About))
    private val inAppExport = FakeInAppExport()
    private val sharedFiles = mockk<SharedFilesImpl>(relaxed = true)
    private val processor = IntentProcessor(
        navigation = navigation.navigation,
        stackState = mutableScreenStackOf(ScreenConfiguration.ClickTrackList),
        inAppExport = inAppExport,
        sharedFiles = sharedFiles,
    )
    private val fileUri = "content://files/Song.clicktrack.json"

    @Test
    fun `given click track intent when processing then play screen is shown over root`() {
        val intent = intentFactory.navigateClickTrack(ClickTrackId.Database(4))

        processor.process(intent)

        assertEquals(
            listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.PlayClickTrack(ClickTrackId.Database(4))),
            navigation.stack,
        )
    }

    @Test
    fun `given known export when processing its intent then play screen is shown with the export sheet`() {
        val id = ClickTrackId.Database(4)
        inAppExport.states.value = mapOf(id to ExportState.InProgress(ClickTrack("Track", emptyList(), loop = false), progress = 0.5f))

        processor.process(intentFactory.navigateExport(id))

        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.PlayClickTrack(id)), navigation.stack)
        assertEquals(id, inAppExport.openedSheet.value)
    }

    @Test
    fun `given export forgotten after a restart when processing its intent then only play screen is shown`() {
        val id = ClickTrackId.Database(4)

        processor.process(intentFactory.navigateExport(id))

        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.PlayClickTrack(id)), navigation.stack)
        assertNull(inAppExport.openedSheet.value)
    }

    @Test
    fun `given open export sheet when processing intent to another place then the sheet is closed`() {
        inAppExport.openSheet(ClickTrackId.Database(4))

        processor.process(intentFactory.navigateMetronome())

        assertNull(inAppExport.openedSheet.value)
    }

    @Test
    fun `given polyrhythms intent when processing then polyrhythms screen is shown over root`() {
        val intent = intentFactory.navigatePolyrhythms()

        processor.process(intent)

        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.Polyrhythms), navigation.stack)
    }

    @Test
    fun `given metronome id when building navigation intent then metronome screen is shown on processing`() {
        val intent = intentFactory.navigate(ClickTrackId.Builtin.Metronome)!!

        processor.process(intent)

        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.Metronome), navigation.stack)
    }

    @Test
    fun `given database id when building navigation intent then it targets main activity`() {
        val id = ClickTrackId.Database(4)

        val intent = intentFactory.navigate(id)!!

        assertEquals(MainActivity::class.java.name, intent.component?.className)
        assertEquals(Intent.ACTION_VIEW, intent.action)
    }

    @Test
    fun `given intents to different places when making pending intents then they are kept apart`() {
        val intents = listOf(
            intentFactory.navigateClickTrack(ClickTrackId.Database(4)),
            intentFactory.navigateClickTrack(ClickTrackId.Database(5)),
            intentFactory.navigateExport(ClickTrackId.Database(4)),
            intentFactory.navigateMetronome(),
            intentFactory.navigatePolyrhythms(),
        )

        val pendingIntents = intents.map { PendingIntent.getActivity(application, 0, it, PendingIntent.FLAG_IMMUTABLE) }

        assertEquals(intents.size, pendingIntents.toSet().size)
    }

    @Test
    fun `given sounds test id when building navigation intent then there is none`() {
        val id = ClickTrackId.Builtin.ClickSoundsTest(ClickSoundsId.Database(1))

        val intent = intentFactory.navigate(id)

        assertNull(intent)
    }

    @Test
    fun `given click track intent without id when processing then it fails`() {
        val intent = intentFactory.navigateClickTrack(ClickTrackId.Database(4)).apply { removeExtra("click_track_id") }

        assertFailsWith<IllegalArgumentException> { processor.process(intent) }
    }

    @Test
    fun `given unrelated intents when processing then navigation is unchanged`() {
        val intents = listOf(Intent(Intent.ACTION_MAIN), Intent(Intent.ACTION_VIEW).putExtra("destination", "unknown"))

        intents.forEach(processor::process)

        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.About), navigation.stack)
    }

    @Test
    fun `given files opened and shared from other apps when processing then they are opened`() {
        val intents = listOf(
            Intent(Intent.ACTION_VIEW, Uri.parse(fileUri)),
            Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, Uri.parse(fileUri)),
        )

        intents.forEach(processor::process)

        verify(exactly = 2) { sharedFiles.open(Uri.parse(fileUri)) }
    }

    @Test
    fun `given file to save when processing then it is saved without leaving the screen`() {
        val file = Uri.parse(fileUri)

        processor.process(Intent(Intent.ACTION_CREATE_DOCUMENT, file))

        verify(exactly = 1) { sharedFiles.save(file) }
        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.About), navigation.stack)
    }

    @Test
    fun `given files that must not be opened when processing then they are ignored`() {
        val intents = listOf(
            Intent(Intent.ACTION_VIEW, Uri.parse(fileUri)).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY),
            Intent(Intent.ACTION_VIEW, Uri.parse("file:///data/data/com.vsevolodganin.clicktrack/databases/db")),
            Intent(Intent.ACTION_VIEW),
            Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, "text"),
        )

        intents.forEach(processor::process)

        verify(exactly = 0) { sharedFiles.open(any()) }
    }

    @Test
    fun `given opened file when processing its navigation intent then the opened file screen is shown`() {
        val intent = intentFactory.navigate(ClickTrackId.Opened(3))!!

        processor.process(intent)

        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.OpenedFile), navigation.stack)
    }
}
