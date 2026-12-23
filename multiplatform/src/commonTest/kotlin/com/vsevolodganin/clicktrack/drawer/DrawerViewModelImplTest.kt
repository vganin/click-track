package com.vsevolodganin.clicktrack.drawer

import com.arkivanov.essenty.lifecycle.stop
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.export.ExportsFolder
import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.testutil.FakeExportsFolder
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.mutableScreenStackOf
import com.vsevolodganin.clicktrack.testutil.screenStackOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class DrawerViewModelImplTest {
    private val componentContext = TestComponentContext()
    private val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.About))
    private val drawerNavigation = DrawerNavigationImpl()
    private val screenStack = mutableScreenStackOf(ScreenConfiguration.ClickTrackList)

    private val userPreferences = TestUserPreferences()
    private val exportsFolder = FakeExportsFolder()

    private val viewModel = DrawerViewModelImpl(
        componentContext = componentContext.context,
        stackNavigation = navigation.navigation,
        drawerNavigationSource = drawerNavigation,
        screenStackState = screenStack,
        userPreferences = userPreferences.repository,
        exportsFolder = exportsFolder,
    )

    @Test
    fun `given list screen when reading state then drawer is closed without selection`() {
        val state = viewModel.state

        val value = state.value

        assertEquals(false to null, value.isOpened to value.selectedItem)
    }

    @Test
    fun `given drawer when settings of its destinations change then it shows them`() = runTest {
        val polyrhythm = TwoLayerPolyrhythm(bpm = 100.bpm, layer1 = 5, layer2 = 4)
        val soundsId = ClickSoundsId.Builtin(BuiltinClickSounds.COWBELL)

        userPreferences.repository.metronomeBpm.value = 77.bpm
        userPreferences.repository.polyrhythm.value = polyrhythm
        userPreferences.repository.selectedSoundsId.value = soundsId

        viewModel.state.awaitValue { it.metronomeBpm == 77.bpm && it.polyrhythm == polyrhythm && it.soundsId == soundsId }
    }

    @Test
    fun `given first export finished when opening drawer then it shows that there are exports`() = runTest {
        viewModel.state.awaitValue { it.hasExports == false }
        exportsFolder.isEmpty = false

        viewModel.openDrawer()

        viewModel.state.awaitValue { it.hasExports == true }
    }

    @Test
    fun `given exports when opening them then drawer closes and folder is opened`() = runTest {
        exportsFolder.isEmpty = false
        viewModel.openDrawer()

        viewModel.openExports()

        assertEquals(false, viewModel.state.value.isOpened)
        exportsFolder.openCount.awaitValue { it == 1 }
    }

    @Test
    fun `given no exports when opening them then message says so and folder stays closed`() = runTest {
        exportsFolder.isEmpty = true

        viewModel.openExports()

        assertEquals(DrawerMessage.NoExports, viewModel.messages.first())
        assertEquals(0, exportsFolder.openCount.value)
    }

    @Test
    fun `given folder that no app can open when opening exports then message tells where they are`() = runTest {
        exportsFolder.isEmpty = false
        exportsFolder.result = ExportsFolder.Result.Failed("Music/ClickTrack")

        viewModel.openExports()

        assertEquals(DrawerMessage.ExportsNotOpened("Music/ClickTrack"), viewModel.messages.first())
    }

    @Test
    fun `given closed drawer when opening it then it is opened`() {
        val drawer = viewModel

        drawer.openDrawer()

        assertEquals(true, viewModel.state.value.isOpened)
    }

    @Test
    fun `given opened drawer when closing it then it is closed`() {
        viewModel.openDrawer()

        viewModel.closeDrawer()

        assertEquals(false, viewModel.state.value.isOpened)
    }

    @Test
    fun `given started lifecycle when drawer navigation opens drawer then it is opened`() {
        val source = drawerNavigation

        source.openDrawer()

        assertEquals(true, viewModel.state.value.isOpened)
    }

    @Test
    fun `given stopped lifecycle when drawer navigation opens drawer then it stays closed`() {
        componentContext.lifecycle.stop()

        drawerNavigation.openDrawer()

        assertEquals(false, viewModel.state.value.isOpened)
    }

    @Test
    fun `given drawer screens when each becomes active then matching item is selected`() {
        val expected = mapOf(
            ScreenConfiguration.Metronome to DrawerState.SelectedItem.METRONOME,
            ScreenConfiguration.Training to DrawerState.SelectedItem.TRAINING,
            ScreenConfiguration.Settings to DrawerState.SelectedItem.SETTINGS,
            ScreenConfiguration.SoundLibrary to DrawerState.SelectedItem.SOUND_LIBRARY,
            ScreenConfiguration.About to DrawerState.SelectedItem.ABOUT,
            ScreenConfiguration.Polyrhythms to DrawerState.SelectedItem.POLYRHYTHMS,
            ScreenConfiguration.PlayClickTrack(ClickTrackId.Database(1)) to null,
            ScreenConfiguration.EditClickTrack(ClickTrackId.Database(1)) to null,
            ScreenConfiguration.ClickTrackList to null,
        )

        val selected = expected.keys.associateWith { configuration ->
            screenStack.value = screenStackOf(ScreenConfiguration.ClickTrackList, configuration)
            viewModel.state.value.selectedItem
        }

        assertEquals(expected, selected)
    }

    @Test
    fun `given opened drawer when navigating to each destination then drawer closes and destination replaces stack`() {
        val destinations = listOf<Pair<DrawerViewModel.() -> Unit, ScreenConfiguration>>(
            DrawerViewModel::navigateToMetronome to ScreenConfiguration.Metronome,
            DrawerViewModel::navigateToTraining to ScreenConfiguration.Training,
            DrawerViewModel::navigateToPolyrhythms to ScreenConfiguration.Polyrhythms,
            DrawerViewModel::navigateToSoundLibrary to ScreenConfiguration.SoundLibrary,
            DrawerViewModel::navigateToSettings to ScreenConfiguration.Settings,
            DrawerViewModel::navigateToAbout to ScreenConfiguration.About,
        )

        val results = destinations.map { (navigate, _) ->
            viewModel.openDrawer()
            viewModel.navigate()
            viewModel.state.value.isOpened to navigation.stack
        }

        assertEquals(destinations.map { (_, destination) -> false to listOf(ScreenConfiguration.ClickTrackList, destination) }, results)
    }
}
