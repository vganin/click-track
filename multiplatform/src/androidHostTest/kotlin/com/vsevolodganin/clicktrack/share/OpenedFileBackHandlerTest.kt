package com.vsevolodganin.clicktrack.share

import android.app.Activity
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.mutableScreenStackOf
import com.vsevolodganin.clicktrack.testutil.screenStackOf
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import org.junit.Test

class OpenedFileBackHandlerTest {
    private val edit = ScreenConfiguration.EditClickTrack(ClickTrackId.Database(4))
    private val stack = arrayOf(ScreenConfiguration.ClickTrackList, edit, ScreenConfiguration.OpenedFile)
    private val activity = mockk<Activity>(relaxed = true)
    private val componentContext = TestComponentContext()
    private val navigation = RecordingScreenNavigation(stack.toList())
    private val stackState = mutableScreenStackOf(*stack)
    private val openedClickTracks = OpenedClickTracks()
    private val clickTracks = listOf(ClickTrack("Song", listOf(DefaultCue), loop = false))

    private fun register() = OpenedFileBackHandler(
        activity = activity,
        componentContext = componentContext.context,
        navigation = navigation.navigation,
        stackState = stackState,
        openedClickTracks = openedClickTracks,
    ).register()

    @Test
    fun `given file opened from another app when going back then the screen closes and that app is shown`() {
        every { activity.moveTaskToBack(false) } returns true
        openedClickTracks.open(clickTracks, isFromOtherApp = true)
        register()

        componentContext.backDispatcher.back()

        verify(exactly = 1) { activity.moveTaskToBack(false) }
        verify(exactly = 0) { activity.finish() }
        assertEquals(listOf(ScreenConfiguration.ClickTrackList, edit), navigation.stack)
    }

    @Test
    fun `given file opened inside the window of another app when going back then the activity finishes`() {
        every { activity.moveTaskToBack(false) } returns false
        openedClickTracks.open(clickTracks, isFromOtherApp = true)
        register()

        componentContext.backDispatcher.back()

        verify(exactly = 1) { activity.finish() }
        assertEquals(listOf(ScreenConfiguration.ClickTrackList, edit), navigation.stack)
    }

    @Test
    fun `given file opened from the app itself when going back then only the screen closes`() {
        openedClickTracks.open(clickTracks)
        register()

        componentContext.backDispatcher.back()

        verify(exactly = 0) { activity.moveTaskToBack(any()) }
        verify(exactly = 0) { activity.finish() }
        assertEquals(listOf(ScreenConfiguration.ClickTrackList, edit), navigation.stack)
    }

    @Test
    fun `given file opened from another app when leaving its screen then back is left to other screens`() {
        openedClickTracks.open(clickTracks, isFromOtherApp = true)
        register()

        stackState.value = screenStackOf(ScreenConfiguration.ClickTrackList, edit)

        assertFalse(componentContext.backDispatcher.back())
    }
}
