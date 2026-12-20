package com.vsevolodganin.clicktrack

import com.vsevolodganin.clicktrack.drawer.DrawerNavigationImpl
import com.vsevolodganin.clicktrack.drawer.DrawerViewModelImpl
import com.vsevolodganin.clicktrack.feedback.BeatFeedbackEvent
import com.vsevolodganin.clicktrack.feedback.PlaybackFeedback
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.mutableScreenStackOf
import com.vsevolodganin.clicktrack.testutil.screenStackOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

class RootViewModelImplTest {
    private val componentContext = TestComponentContext()
    private val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.About))
    private val drawerNavigation = DrawerNavigationImpl()
    private val screenStack = mutableScreenStackOf(ScreenConfiguration.ClickTrackList)
    private val drawerViewModel = DrawerViewModelImpl(
        componentContext = TestComponentContext().context,
        stackNavigation = navigation.navigation,
        drawerNavigationSource = drawerNavigation,
        screenStackState = screenStack,
    )

    private val viewModel = RootViewModelImpl(
        componentContext = componentContext.context,
        drawerViewModel = drawerViewModel,
        drawerNavigation = drawerNavigation,
        screenStackNavigation = navigation.navigation,
        screenStackState = screenStack,
        feedback = object : PlaybackFeedback {
            override val keepScreenOn: Flow<Boolean> = emptyFlow()
            override val beats: Flow<BeatFeedbackEvent> = emptyFlow()
        },
    )

    @Test
    fun `given root view model when reading children then drawer and screens are exposed`() {
        val root = viewModel

        val children = root.drawer to root.screens

        assertSame(drawerViewModel, children.first)
        assertSame(screenStack, children.second)
    }

    @Test
    fun `given single screen and closed drawer when back is pressed then it is not handled`() {
        val backDispatcher = componentContext.backDispatcher

        val handled = backDispatcher.back()

        assertFalse(handled)
    }

    @Test
    fun `given screen in back stack when back is pressed then screen is popped`() {
        screenStack.value = screenStackOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.About)

        val handled = componentContext.backDispatcher.back()

        assertTrue(handled)
        assertEquals(listOf(ScreenConfiguration.ClickTrackList), navigation.stack)
    }

    @Test
    fun `given opened drawer over back stack when back is pressed then drawer closes first`() {
        screenStack.value = screenStackOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.About)
        drawerViewModel.openDrawer()

        val handled = componentContext.backDispatcher.back()

        assertTrue(handled)
        assertFalse(drawerViewModel.state.value.isOpened)
        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.About), navigation.stack)
    }
}
