package com.vsevolodganin.clicktrack.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.core.view.allViews
import com.arkivanov.decompose.Child
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.value.MutableValue
import com.vsevolodganin.clicktrack.RootViewModel
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.ScreenStackState
import com.vsevolodganin.clicktrack.ScreenViewModel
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
import io.mockk.verify
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-w400dp-h800dp-xhdpi")
class RootViewScreenOnTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val isScreenKeptOn = MutableStateFlow(false)
    private val listViewModel = mockk<ClickTrackListViewModel>(relaxed = true)

    private fun isAnyViewKeepingScreenOn() = composeRule.activity.window.decorView.allViews.any { it.keepScreenOn }

    @Test
    fun `given home screen when screen is kept on then the window keeps it on and controls still work`() {
        showHome()
        val before = isAnyViewKeepingScreenOn()

        isScreenKeptOn.value = true
        composeRule.onNodeWithContentDescription("Play").performClick()

        assertFalse(before)
        assertTrue(isAnyViewKeepingScreenOn())
        verify { listViewModel.onDockTogglePlay() }
    }

    @Test
    fun `given screen kept on when it is no longer needed then the window lets it turn off`() {
        isScreenKeptOn.value = true
        showHome()
        composeRule.waitForIdle()

        isScreenKeptOn.value = false
        composeRule.waitForIdle()

        assertFalse(isAnyViewKeepingScreenOn())
    }

    private val metronome = DockState.Metronome(90.bpm, TimeSignature(4, 4), accents = emptyList(), progress = null)

    private fun showHome() {
        listViewModel.apply {
            every { state } returns MutableStateFlow(ClickTrackListState(emptyList()))
            every { dock } returns MutableStateFlow(metronome)
            every { message } returns MutableStateFlow(null)
            every { stackLeadId } returns MutableStateFlow(null)
            every { selectedIds } returns MutableStateFlow(emptySet())
        }
        val drawerViewModel = mockk<DrawerViewModel>(relaxed = true) {
            every { state } returns MutableStateFlow(DrawerState(isOpened = false, selectedItem = null))
            every { messages } returns emptyFlow()
        }
        val rootViewModel = object : RootViewModel {
            override val drawer = drawerViewModel
            override val beatEffects = FakeBeatEffects()
            override val isScreenKeptOn = this@RootViewScreenOnTest.isScreenKeptOn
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
