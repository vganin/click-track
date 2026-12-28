package com.vsevolodganin.clicktrack.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.arkivanov.decompose.Child
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.value.MutableValue
import com.vsevolodganin.clicktrack.RootViewModel
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.ScreenStackState
import com.vsevolodganin.clicktrack.ScreenViewModel
import com.vsevolodganin.clicktrack.drawer.DrawerMessage
import com.vsevolodganin.clicktrack.drawer.DrawerState
import com.vsevolodganin.clicktrack.drawer.DrawerViewModel
import com.vsevolodganin.clicktrack.list.ClickTrackListState
import com.vsevolodganin.clicktrack.list.ClickTrackListViewModel
import com.vsevolodganin.clicktrack.list.DockState
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.share.ClickTrackImporter
import com.vsevolodganin.clicktrack.testutil.FakeBeatEffects
import com.vsevolodganin.clicktrack.testutil.FakeInAppExport
import io.mockk.every
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-w400dp-h800dp-xhdpi")
class DrawerMessagesTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `given home screen with dock when there are no exports then message says how to export above the dock`() {
        val message = DrawerMessage.NoExports

        showHomeWith(message)

        val text = composeRule.onNodeWithText("Open a click track and choose “Export as audio file”.").assertIsDisplayed()
        val dockButton = composeRule.onNodeWithContentDescription("Play").assertIsDisplayed()
        composeRule.onNodeWithText("No exports yet").assertIsDisplayed()
        assertTrue(text.getUnclippedBoundsInRoot().bottom < dockButton.getUnclippedBoundsInRoot().top)
    }

    @Test
    fun `given home screen when folder cannot be opened then message tells where it is`() {
        val message = DrawerMessage.ExportsNotOpened("Music/ClickTrack")

        showHomeWith(message)

        composeRule.onNodeWithText("Couldn’t open the folder").assertIsDisplayed()
        composeRule.onNodeWithText("Your exports are in Music/ClickTrack.").assertIsDisplayed()
    }

    private val metronome = DockState.Metronome(90.bpm, TimeSignature(4, 4), accents = emptyList(), progress = null)

    private fun showHomeWith(message: DrawerMessage) {
        val listViewModel = mockk<ClickTrackListViewModel>(relaxed = true) {
            every { state } returns MutableStateFlow(ClickTrackListState(emptyList()))
            every { dock } returns MutableStateFlow(metronome)
            every { this@mockk.message } returns MutableStateFlow(null)
            every { stackLeadId } returns MutableStateFlow(null)
            every { selectedIds } returns MutableStateFlow(emptySet())
        }
        val drawerViewModel = mockk<DrawerViewModel>(relaxed = true) {
            every { state } returns MutableStateFlow(DrawerState(isOpened = false, selectedItem = null))
            every { messages } returns flowOf(message)
        }
        val rootViewModel = object : RootViewModel {
            override val drawer = drawerViewModel
            override val beatEffects = FakeBeatEffects()
            override val isScreenKeptOn = MutableStateFlow(false)
            override val screens: ScreenStackState = MutableValue(
                ChildStack(Child.Created(ScreenConfiguration.ClickTrackList, ScreenViewModel.ClickTrackList(listViewModel))),
            )
        }
        val importer = mockk<ClickTrackImporter> {
            every { messages } returns emptyFlow()
            every { error } returns MutableStateFlow(null)
        }
        composeRule.setContent { RootView(rootViewModel, FakeInAppExport(), importer) }
    }
}
