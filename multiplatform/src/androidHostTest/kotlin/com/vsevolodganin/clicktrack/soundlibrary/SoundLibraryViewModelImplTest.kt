package com.vsevolodganin.clicktrack.soundlibrary

import com.arkivanov.essenty.lifecycle.pause
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundSource
import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.model.ClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.storage.ClickSoundsRepository
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess.Call
import com.vsevolodganin.clicktrack.testutil.MainDispatcherTest
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Test

class SoundLibraryViewModelImplTest : MainDispatcherTest() {
    private val componentContext = TestComponentContext()
    private val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.SoundLibrary))
    private val preferences = TestUserPreferences().repository
    private val repository = ClickSoundsRepository(createTestDatabase(), Json)
    private val documentMetadataHelper = mockk<DocumentMetadataHelper> {
        every { getDisplayName(any()) } returns null
        every { getDisplayName("named") } returns "Named sound"
        every { hasReadPermission(any()) } returns true
        every { isAccessible(any()) } returns true
        every { isAccessible("broken") } returns false
    }
    private val player = FakePlayerServiceAccess()
    private val soundChooser = mockk<SoundChooser>(relaxed = true)
    private val userId = ClickSoundsId.Database(1)

    private fun viewModel(context: TestComponentContext = componentContext) = SoundLibraryViewModelImpl(
        componentContext = context.context,
        navigation = navigation.navigation,
        userPreferences = preferences,
        clickSoundsRepository = repository,
        documentMetadataHelper = documentMetadataHelper,
        playerServiceAccess = player,
        soundChooser = soundChooser,
    )

    private suspend fun SoundLibraryViewModelImpl.awaitUserItem(predicate: (SelectableClickSoundsItem.UserDefined) -> Boolean = { true }) =
        state.awaitValue { state -> state?.items?.filterIsInstance<SelectableClickSoundsItem.UserDefined>()?.any(predicate) == true }!!
            .items.filterIsInstance<SelectableClickSoundsItem.UserDefined>().first(predicate)

    @Test
    fun `given no user sounds when creating view model then builtin sounds are listed with default selected`() = runTest {
        val viewModel = viewModel()

        val state = viewModel.state.awaitValue { it != null }!!

        assertEquals(
            BuiltinClickSounds.entries.map {
                SelectableClickSoundsItem.Builtin(
                    it,
                    isPlaying = false,
                    selected =
                        it == BuiltinClickSounds.BEEP,
                )
            },
            state.items,
        )
    }

    @Test
    fun `given user sounds with named and missing sources when creating view model then they are described`() = runTest {
        repository.insert(ClickSounds(ClickSoundSource("named"), null))

        val item = viewModel().awaitUserItem()

        assertEquals(
            SelectableClickSoundsItem.UserDefined(
                id = userId,
                strongBeat = SoundFile("Named sound", hasError = false),
                weakBeat = null,
                isPlaying = false,
                selected = false,
            ),
            item,
        )
    }

    @Test
    fun `given user sounds with inaccessible source when creating view model then only that source has an error and no name`() = runTest {
        repository.insert(ClickSounds(ClickSoundSource("named"), ClickSoundSource("broken")))

        val item = viewModel().awaitUserItem()

        assertEquals(SoundFile("Named sound", hasError = false), item.strongBeat)
        assertEquals(SoundFile(null, hasError = true), item.weakBeat)
        assertEquals(true, item.hasError)
        assertEquals(true, item.canPlay)
    }

    @Test
    fun `given user sounds being tested when creating view model then they are shown as playing`() = runTest {
        repository.insert(ClickSounds(null, null))
        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.ClickSoundsTest(userId), PlayProgress(1.seconds))

        val item = viewModel().awaitUserItem { it.isPlaying }

        assertEquals(userId, item.id)
    }

    @Test
    fun `given sound library when back is clicked then screen is popped`() {
        val viewModel = viewModel()

        viewModel.onBackClick()

        assertEquals(listOf(ScreenConfiguration.ClickTrackList), navigation.stack)
    }

    @Test
    fun `given sound library when adding sounds then empty user sounds appear`() = runTest {
        val viewModel = viewModel()

        viewModel.onAddNewClick()

        val item = viewModel.awaitUserItem()
        assertEquals(listOf(null, null), listOf(item.strongBeat, item.weakBeat))
        assertEquals(false, item.canPlay)
    }

    @Test
    fun `given user sounds when clicking them then they become selected`() = runTest {
        repository.insert(ClickSounds(null, null))
        val viewModel = viewModel()

        viewModel.onItemClick(userId)

        viewModel.awaitUserItem { it.selected }
    }

    @Test
    fun `given selected user sounds when removing them then default sounds are selected`() = runTest {
        repository.insert(ClickSounds(null, null))
        preferences.selectedSoundsId.value = userId
        val viewModel = viewModel()

        viewModel.onItemRemove(userId)

        viewModel.state.awaitValue { state -> state?.items?.all { it is SelectableClickSoundsItem.Builtin } == true }
        assertEquals(ClickSoundsId.Builtin(BuiltinClickSounds.BEEP), preferences.selectedSoundsId.value)
    }

    @Test
    fun `given other sounds selected when removing user sounds then selection is kept`() = runTest {
        repository.insert(ClickSounds(null, null))
        preferences.selectedSoundsId.value = ClickSoundsId.Builtin(BuiltinClickSounds.CLAVES)
        val viewModel = viewModel()

        viewModel.onItemRemove(userId)

        repository.getAll().awaitValue { it.isEmpty() }
        assertEquals(ClickSoundsId.Builtin(BuiltinClickSounds.CLAVES), preferences.selectedSoundsId.value)
    }

    @Test
    fun `given user sounds when selecting strong beat sound then chooser is launched`() = runTest {
        val viewModel = viewModel()

        viewModel.onItemSoundSelect(userId, ClickSoundType.STRONG)

        coVerify(timeout = 5000) { soundChooser.launchFor(userId, ClickSoundType.STRONG) }
    }

    @Test
    fun `given idle user sounds when toggling test then sound test starts`() = runTest {
        repository.insert(ClickSounds(null, null))
        val viewModel = viewModel().also { it.awaitUserItem() }

        viewModel.onItemSoundTestToggle(userId)

        val start = assertIs<Call.Start>(player.calls.single())
        assertEquals(userId, assertIs<ClickTrackId.Builtin.ClickSoundsTest>(start.id).soundsId)
        assertEquals(userId, start.soundsId)
    }

    @Test
    fun `given idle builtin sounds when toggling test then sound test starts`() = runTest {
        val soundsId = ClickSoundsId.Builtin(BuiltinClickSounds.COWBELL)
        val viewModel = viewModel().also { it.state.awaitValue { state -> state != null } }

        viewModel.onItemSoundTestToggle(soundsId)

        val start = assertIs<Call.Start>(player.calls.single())
        assertEquals(soundsId, assertIs<ClickTrackId.Builtin.ClickSoundsTest>(start.id).soundsId)
        assertEquals(soundsId, start.soundsId)
    }

    @Test
    fun `given builtin sounds being tested when screen pauses then playback stops`() = runTest {
        val soundsId = ClickSoundsId.Builtin(BuiltinClickSounds.COWBELL)
        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.ClickSoundsTest(soundsId), PlayProgress(1.seconds))
        viewModel().state.awaitValue { state -> state?.items?.singleOrNull { it.isPlaying }?.id == soundsId }

        componentContext.lifecycle.pause()

        assertEquals(listOf<Call>(Call.Stop), player.calls)
    }

    @Test
    fun `given playing user sounds when toggling test then playback stops`() = runTest {
        repository.insert(ClickSounds(null, null))
        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.ClickSoundsTest(userId), PlayProgress(1.seconds))
        val viewModel = viewModel().also { it.awaitUserItem { item -> item.isPlaying } }

        viewModel.onItemSoundTestToggle(userId)

        assertEquals(listOf<Call>(Call.Stop), player.calls)
    }

    @Test
    fun `given unknown sounds when toggling test then nothing happens`() = runTest {
        val viewModel = viewModel().also { it.state.awaitValue { state -> state != null } }

        viewModel.onItemSoundTestToggle(ClickSoundsId.Database(42))

        assertEquals(emptyList(), player.calls)
    }

    @Test
    fun `given sound test playing when screen pauses then playback stops`() = runTest {
        repository.insert(ClickSounds(null, null))
        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.ClickSoundsTest(userId), PlayProgress(1.seconds))
        viewModel().awaitUserItem { it.isPlaying }

        componentContext.lifecycle.pause()

        assertEquals(listOf<Call>(Call.Stop), player.calls)
    }

    @Test
    fun `given nothing playing when screen pauses then playback is untouched`() = runTest {
        viewModel().state.awaitValue { it != null }

        componentContext.lifecycle.pause()

        assertEquals(emptyList(), player.calls)
    }

    @Test
    fun `given listed sounds when recreating view model then state is restored immediately`() = runTest {
        repository.insert(ClickSounds(null, null))
        viewModel().awaitUserItem()

        val recreated = viewModel(componentContext.recreate())

        assertEquals(BuiltinClickSounds.entries.size + 1, recreated.state.value?.items?.size)
        assertEquals(1, repository.getAll().first().size)
    }

    @Test
    fun `given selected items with sounds in use when removing them then one undo restores everything`() = runTest {
        repeat(3) { repository.insert(ClickSounds(null, null)) }
        preferences.selectedSoundsId.value = userId
        val viewModel = viewModel().also { it.awaitUserItem { item -> item.selected } }
        viewModel.onItemSelectionToggle(userId)
        viewModel.onItemSelectionToggle(ClickSoundsId.Database(3))

        viewModel.onSelectionRemove()

        viewModel.removedIds.awaitValue { it == listOf(userId, ClickSoundsId.Database(3)) }
        assertEquals(listOf(ClickSoundsId.Database(2)), repository.getAll().first().map { it.id })
        assertEquals(ClickSoundsId.Builtin(BuiltinClickSounds.BEEP), preferences.selectedSoundsId.value)
        assertEquals(emptySet(), viewModel.selectionIds.value)
        viewModel.onUndoRemove()
        viewModel.awaitUserItem { it.selected && it.id == userId }
        assertEquals(3, repository.getAll().first().size)
    }

    @Test
    fun `given user sounds when selecting all then builtin sounds are not selected`() = runTest {
        repeat(2) { repository.insert(ClickSounds(null, null)) }
        val viewModel = viewModel().also { it.awaitUserItem { item -> item.id == ClickSoundsId.Database(2) } }

        viewModel.onSelectionToggleAll()

        assertEquals(setOf(ClickSoundsId.Database(1), ClickSoundsId.Database(2)), viewModel.selectionIds.value)
    }

    @Test
    fun `given playing user sounds when removing them then playback stops`() = runTest {
        repository.insert(ClickSounds(null, null))
        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.ClickSoundsTest(userId), PlayProgress(1.seconds))
        val viewModel = viewModel().also { it.awaitUserItem { item -> item.isPlaying } }

        viewModel.onItemRemove(userId)

        assertEquals(listOf<Call>(Call.Stop), player.calls)
    }

    @Test
    fun `given removed sounds when adding new ones then removal can not be undone`() = runTest {
        repository.insert(ClickSounds(null, null))
        val viewModel = viewModel().also { it.awaitUserItem() }
        viewModel.onItemRemove(userId)
        viewModel.removedIds.awaitValue { it.isNotEmpty() }

        viewModel.onAddNewClick()

        viewModel.removedIds.awaitValue { it.isEmpty() }
    }
}
