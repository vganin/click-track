package com.vsevolodganin.clicktrack

import com.arkivanov.decompose.childContext
import com.arkivanov.essenty.backhandler.BackCallback
import com.vsevolodganin.clicktrack.drawer.DrawerNavigationImpl
import com.vsevolodganin.clicktrack.drawer.DrawerViewModelImpl
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.settings.ScreenOnMode
import com.vsevolodganin.clicktrack.testutil.FakeBeatEffects
import com.vsevolodganin.clicktrack.testutil.FakeExportsFolder
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.mutableScreenStackOf
import com.vsevolodganin.clicktrack.testutil.screenStackOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

class RootViewModelImplTest {
    private val preferences = TestUserPreferences().repository
    private val player = FakePlayerServiceAccess()
    private val componentContext = TestComponentContext()
    private val screenBackPresses = mutableListOf<Unit>()
    private val screenBackCallback = BackCallback(isEnabled = false) { screenBackPresses += Unit }
        .also { componentContext.context.childContext("screen").backHandler.register(it) }
    private val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.About))
    private val drawerNavigation = DrawerNavigationImpl()
    private val screenStack = mutableScreenStackOf(ScreenConfiguration.ClickTrackList)
    private val drawerViewModel = DrawerViewModelImpl(
        componentContext = TestComponentContext().context,
        stackNavigation = navigation.navigation,
        drawerNavigationSource = drawerNavigation,
        screenStackState = screenStack,
        userPreferences = TestUserPreferences().repository,
        exportsFolder = FakeExportsFolder(),
    )

    private val viewModel = RootViewModelImpl(
        componentContext = componentContext.context,
        drawerViewModel = drawerViewModel,
        drawerNavigation = drawerNavigation,
        screenStackNavigation = navigation.navigation,
        screenStackState = screenStack,
        beatEffects = FakeBeatEffects(),
        userPreferences = preferences,
        playerServiceAccess = player,
    )

    private suspend fun openDrawer() {
        val isBackHandled = MutableStateFlow(componentContext.backDispatcher.isEnabled)
        componentContext.backDispatcher.addEnabledChangedListener { isBackHandled.value = it }
        drawerViewModel.openDrawer()
        isBackHandled.awaitValue { it }
    }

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
    fun `given opened drawer over back stack when back is pressed then drawer closes first`() = runTest {
        openDrawer()
        screenStack.value = screenStackOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.About)

        val handled = componentContext.backDispatcher.back()

        assertTrue(handled)
        assertFalse(drawerViewModel.state.value.isOpened)
        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.About), navigation.stack)
    }

    @Test
    fun `given screen that handles back when back is pressed then screen is not popped`() {
        screenStack.value = screenStackOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.About)
        screenBackCallback.isEnabled = true

        componentContext.backDispatcher.back()

        assertEquals(1, screenBackPresses.size)
        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.About), navigation.stack)
    }

    @Test
    fun `given opened drawer over screen that handles back when back is pressed then drawer closes first`() = runTest {
        openDrawer()
        screenBackCallback.isEnabled = true

        componentContext.backDispatcher.back()

        assertFalse(drawerViewModel.state.value.isOpened)
        assertEquals(0, screenBackPresses.size)
    }

    private fun play(isPaused: Boolean = false) {
        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.Metronome, PlayProgress(Duration.ZERO, isPaused))
    }

    @Test
    fun `given default settings when metronome plays and is paused then screen is kept on only while it plays`() = runTest {
        play()
        viewModel.isScreenKeptOn.awaitValue { it }

        play(isPaused = true)

        assertFalse(viewModel.isScreenKeptOn.awaitValue { !it })
    }

    @Test
    fun `given metronome playing when keeping the screen on is turned off then it is not kept on`() = runTest {
        play()
        viewModel.isScreenKeptOn.awaitValue { it }

        preferences.screenOnMode.value = ScreenOnMode.OFF

        assertFalse(viewModel.isScreenKeptOn.awaitValue { !it })
    }

    @Test
    fun `given nothing playing when screen is kept on for the open app then it is kept on`() = runTest {
        val mode = ScreenOnMode.WHEN_APP_IS_OPEN

        preferences.screenOnMode.value = mode

        assertTrue(viewModel.isScreenKeptOn.awaitValue { it })
    }
}
