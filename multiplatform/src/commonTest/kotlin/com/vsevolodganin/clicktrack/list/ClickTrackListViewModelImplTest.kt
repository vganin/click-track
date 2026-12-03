package com.vsevolodganin.clicktrack.list

import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.common.NewClickTrackNameSuggester
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.MainDispatcherTest
import com.vsevolodganin.clicktrack.testutil.RecordingDrawerNavigation
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.TestStringResolver
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class ClickTrackListViewModelImplTest : MainDispatcherTest() {
    private val componentContext = TestComponentContext()
    private val navigation = RecordingScreenNavigation()
    private val drawerNavigation = RecordingDrawerNavigation()
    private val repository = ClickTrackRepository(createTestDatabase(), Json)

    private val first = ClickTrack("First", listOf(DefaultCue), loop = false)
    private val second = ClickTrack("Second", listOf(DefaultCue), loop = false)

    private fun viewModel(context: TestComponentContext = componentContext) = ClickTrackListViewModelImpl(
        componentContext = context.context,
        navigation = navigation.navigation,
        drawerNavigation = drawerNavigation,
        clickTrackRepository = repository,
        newClickTrackNameSuggester = NewClickTrackNameSuggester(repository),
        stringResolver = TestStringResolver(),
    )

    @Test
    fun `given stored click tracks when creating view model then they are listed`() = runTest {
        repository.insert(first)
        repository.insert(second)

        val viewModel = viewModel()

        viewModel.state.awaitValue { state -> state.items.map { it.value } == listOf(first, second) }
    }

    @Test
    fun `given list when adding click track then new looped click track is stored and opened for initial edit`() = runTest {
        val viewModel = viewModel()

        viewModel.onAddClick()

        val stack = navigation.stackFlow.awaitValue { it.size == 2 }
        val edit = assertIs<ScreenConfiguration.EditClickTrack>(stack.last())
        assertEquals(true, edit.isInitialEdit)
        val created = repository.getById(edit.id).first()!!.value
        assertEquals(true, created.loop)
        assertEquals(listOf(DefaultCue), created.cues)
    }

    @Test
    fun `given listed click track when clicking it then it is opened for playing`() = runTest {
        val id = repository.insert(first)
        val viewModel = viewModel()

        viewModel.onItemClick(id)

        assertEquals(ScreenConfiguration.PlayClickTrack(id), navigation.stack.last())
    }

    @Test
    fun `given listed click track when removing it then it disappears`() = runTest {
        val id = repository.insert(first)
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.items.size == 1 }

        viewModel.onItemRemove(id)

        viewModel.state.awaitValue { it.items.isEmpty() }
    }

    @Test
    fun `given list when clicking menu then drawer opens`() {
        val viewModel = viewModel()

        viewModel.onMenuClick()

        assertEquals(true, drawerNavigation.isOpened)
    }

    @Test
    fun `given two click tracks when moving first to the end then order changes in state`() = runTest {
        repository.insert(first)
        repository.insert(second)
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.items.size == 2 }

        viewModel.onItemMove(0, 1)

        assertEquals(listOf(second, first), viewModel.state.value.items.map { it.value })
    }

    @Test
    fun `given moved click tracks when move is finished then ordering is stored`() = runTest {
        repository.insert(first)
        repository.insert(second)
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.items.size == 2 }
        viewModel.onItemMove(0, 1)

        viewModel.onItemMoveFinished()

        assertEquals(listOf(second, first), repository.getAll().first().map { it.value })
    }

    @Test
    fun `given listed click tracks when recreating view model then they are restored before loading`() = runTest {
        repository.insert(first)
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.items.size == 1 }

        val recreated = viewModel(componentContext.recreate())

        assertEquals(listOf(first), recreated.state.value.items.map { it.value })
    }
}
