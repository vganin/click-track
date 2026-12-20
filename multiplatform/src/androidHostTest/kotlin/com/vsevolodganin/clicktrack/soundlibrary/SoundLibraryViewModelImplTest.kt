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
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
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
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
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
        every { getDisplayName("named") } returns "Named sound.wav"
        every { hasReadPermission(any()) } returns true
        every { isAccessible(any()) } returns true
        every { isAccessible("broken") } returns false
    }
    private val player = FakePlayerServiceAccess()
    private val soundChooser = mockk<SoundChooser>(relaxed = true)
    private val soundWaveforms = mockk<SoundWaveforms> {
        coEvery { this@mockk.get(any()) } returns listOf(0.5f, 0.25f)
    }
    private val userId = ClickSoundsId.Database(1)
    private val beepId = ClickSoundsId.Builtin(BuiltinClickSounds.BEEP)

    private fun viewModel(context: TestComponentContext = componentContext) = SoundLibraryViewModelImpl(
        componentContext = context.context,
        navigation = navigation.navigation,
        userPreferences = preferences,
        clickSoundsRepository = repository,
        documentMetadataHelper = documentMetadataHelper,
        playerServiceAccess = player,
        soundChooser = soundChooser,
        soundWaveforms = soundWaveforms,
    )

    private suspend fun SoundLibraryViewModelImpl.awaitUserItem(predicate: (UserSoundsItem) -> Boolean = { true }) =
        state.awaitValue { state -> state?.userItems?.any(predicate) == true }!!.userItems.first(predicate)

    private suspend fun SoundLibraryViewModelImpl.awaitState(predicate: (SoundLibraryState) -> Boolean) =
        state.awaitValue { state -> state != null && predicate(state) }!!

    private fun playing(id: ClickSoundsId) = PlaybackState(ClickTrackId.Builtin.ClickSoundsTest(id), PlayProgress(1.seconds))

    @Test
    fun `given no user sounds when creating view model then builtin sounds are listed with default selected`() = runTest {
        val viewModel = viewModel()

        val state = viewModel.awaitState { true }

        assertEquals(BuiltinClickSounds.entries.map { BuiltinSoundsItem(it, selected = it == BuiltinClickSounds.BEEP) }, state.builtinItems)
    }

    @Test
    fun `given metronome tempo when creating view model then previews use it`() = runTest {
        preferences.metronomeBpm.value = 90.bpm
        preferences.metronomeTimeSignature.value = TimeSignature(3, 4)

        val state = viewModel().awaitState { it.previewBpm == 90.bpm && it.previewTimeSignature == TimeSignature(3, 4) }

        assertEquals(90.bpm, state.previewBpm)
    }

    @Test
    fun `given user sounds with named and missing sources when creating view model then slots are described`() = runTest {
        repository.insert(ClickSounds(ClickSoundSource("named", volume = 0.5f, pitch = -2), null))

        val item = viewModel().awaitUserItem { it.strongBeat.waveform.isNotEmpty() }

        assertEquals(
            UserSoundsItem(
                id = userId,
                name = "",
                fallbackName = "Named sound",
                strongBeat = SoundSlot("Named sound.wav", hasError = false, volume = 0.5f, pitch = -2, waveform = listOf(0.5f, 0.25f)),
                weakBeat = SoundSlot(null, hasError = false, volume = 1f, pitch = 0, waveform = emptyList()),
                isWeakBeatSameAsStrong = false,
                selected = false,
                isPlaying = false,
            ),
            item,
        )
    }

    @Test
    fun `given user sounds with a name when creating view model then the name is shown`() = runTest {
        repository.insert(ClickSounds(ClickSoundSource("named"), null, name = "Studio kit"))

        val item = viewModel().awaitUserItem()

        assertEquals("Studio kit", item.name)
    }

    @Test
    fun `given user sounds with inaccessible weak source when creating view model then weak slot is broken`() = runTest {
        repository.insert(ClickSounds(ClickSoundSource("named"), ClickSoundSource("broken")))

        val item = viewModel().awaitUserItem()

        assertEquals(ClickSoundType.WEAK, item.firstBrokenSlot)
    }

    @Test
    fun `given user sounds being previewed when creating view model then they are shown as playing`() = runTest {
        repository.insert(ClickSounds(null, null))
        player.playbackState.value = playing(userId)

        val item = viewModel().awaitUserItem { it.isPlaying }

        assertEquals(userId, item.id)
    }

    @Test
    fun `given builtin sounds being previewed when creating view model then progress is exposed`() = runTest {
        player.playbackState.value = playing(beepId)

        val state = viewModel().awaitState { state -> state.builtinItems.any { it.isPlaying } }

        assertEquals(player.playbackState.value?.progress, state.previewProgress)
    }

    @Test
    fun `given sound library when back is clicked then screen is popped`() {
        val viewModel = viewModel()

        viewModel.onBackClick()

        assertEquals(listOf(ScreenConfiguration.ClickTrackList), navigation.stack)
    }

    @Test
    fun `given sound library when adding sounds then new sounds open in editor`() = runTest {
        val viewModel = viewModel()

        viewModel.onAddNewClick()

        assertEquals(SoundEditorState(userId, isNew = true), viewModel.awaitState { it.editor != null }.editor)
    }

    @Test
    fun `given sound library when adding sounds then strong beat file is requested`() = runTest {
        val viewModel = viewModel()

        viewModel.onAddNewClick()

        coVerify(timeout = 5000) { soundChooser.launchFor(userId, ClickSoundType.STRONG) }
    }

    @Test
    fun `given playable user sounds when clicking them then they are selected and one bar is previewed`() = runTest {
        repository.insert(ClickSounds(ClickSoundSource("named"), null))
        val viewModel = viewModel().also { it.awaitUserItem() }

        viewModel.onItemClick(userId)

        val start = assertIs<Call.Start>(player.calls.single())
        assertEquals(false, assertIs<ClickTrackId.Builtin.ClickSoundsTest>(start.id).loop)
        assertEquals(userId, preferences.selectedSoundsId.value)
    }

    @Test
    fun `given empty user sounds when clicking them then they are selected without preview`() = runTest {
        repository.insert(ClickSounds(null, null))
        val viewModel = viewModel().also { it.awaitUserItem() }

        viewModel.onItemClick(userId)

        viewModel.awaitUserItem { it.selected }
        assertEquals(emptyList(), player.calls)
    }

    @Test
    fun `given builtin sounds when clicking them then one bar of them is previewed`() = runTest {
        val claves = ClickSoundsId.Builtin(BuiltinClickSounds.CLAVES)
        val viewModel = viewModel().also { it.awaitState { true } }

        viewModel.onItemClick(claves)

        assertEquals(claves, assertIs<Call.Start>(player.calls.single()).soundsId)
    }

    @Test
    fun `given idle sounds when toggling preview then looped preview starts`() = runTest {
        val viewModel = viewModel().also { it.awaitState { true } }

        viewModel.onItemPreviewToggle(beepId)

        val start = assertIs<Call.Start>(player.calls.single())
        assertEquals(true, assertIs<ClickTrackId.Builtin.ClickSoundsTest>(start.id).loop)
    }

    @Test
    fun `given playing user sounds when toggling preview then playback stops`() = runTest {
        repository.insert(ClickSounds(ClickSoundSource("named"), null))
        player.playbackState.value = playing(userId)
        val viewModel = viewModel().also { it.awaitUserItem { item -> item.isPlaying } }

        viewModel.onItemPreviewToggle(userId)

        assertEquals(listOf<Call>(Call.Stop), player.calls)
    }

    @Test
    fun `given broken user sounds when toggling preview then nothing happens`() = runTest {
        repository.insert(ClickSounds(ClickSoundSource("broken"), null))
        val viewModel = viewModel().also { it.awaitUserItem() }

        viewModel.onItemPreviewToggle(userId)

        assertEquals(emptyList(), player.calls)
    }

    @Test
    fun `given selected user sounds when removing them then default sounds are selected`() = runTest {
        repository.insert(ClickSounds(null, null))
        preferences.selectedSoundsId.value = userId
        val viewModel = viewModel().also { it.awaitUserItem() }

        viewModel.onItemRemove(userId)

        viewModel.awaitState { it.userItems.isEmpty() }
        assertEquals(beepId, preferences.selectedSoundsId.value)
    }

    @Test
    fun `given other sounds selected when removing user sounds then selection is kept`() = runTest {
        repository.insert(ClickSounds(null, null))
        preferences.selectedSoundsId.value = ClickSoundsId.Builtin(BuiltinClickSounds.CLAVES)
        val viewModel = viewModel().also { it.awaitUserItem() }

        viewModel.onItemRemove(userId)

        repository.getAll().awaitValue { it.isEmpty() }
        assertEquals(ClickSoundsId.Builtin(BuiltinClickSounds.CLAVES), preferences.selectedSoundsId.value)
    }

    @Test
    fun `given named user sounds when removing them then removal can be undone`() = runTest {
        repository.insert(ClickSounds(ClickSoundSource("named"), null, name = "Kit"))
        val viewModel = viewModel().also { it.awaitUserItem() }

        viewModel.onItemRemove(userId)

        assertEquals("Kit", viewModel.awaitState { it.removedItem != null }.removedItem?.name)
    }

    @Test
    fun `given removed selected sounds when undoing then they are restored and selected again`() = runTest {
        repository.insert(ClickSounds(ClickSoundSource("named"), null))
        preferences.selectedSoundsId.value = userId
        val viewModel = viewModel().also { it.awaitUserItem() }
        viewModel.onItemRemove(userId)
        viewModel.awaitState { it.removedItem != null }

        viewModel.onUndoRemove()

        viewModel.awaitUserItem { it.selected }
        assertNull(viewModel.state.value?.removedItem)
    }

    @Test
    fun `given removal message when dismissing it then it is cleared`() = runTest {
        repository.insert(ClickSounds(null, null))
        val viewModel = viewModel().also { it.awaitUserItem() }
        viewModel.onItemRemove(userId)
        viewModel.awaitState { it.removedItem != null }

        viewModel.onRemovedMessageDismiss()

        viewModel.awaitState { it.removedItem == null }
    }

    @Test
    fun `given user sounds when selecting strong beat sound then chooser is launched`() = runTest {
        val viewModel = viewModel()

        viewModel.onItemSoundSelect(userId, ClickSoundType.STRONG)

        coVerify(timeout = 5000) { soundChooser.launchFor(userId, ClickSoundType.STRONG) }
    }

    @Test
    fun `given user sounds when editing them then editor opens`() = runTest {
        repository.insert(ClickSounds(null, null))
        val viewModel = viewModel().also { it.awaitUserItem() }

        viewModel.onItemEdit(userId)

        assertEquals(userId, viewModel.awaitState { it.editedItem != null }.editedItem?.id)
    }

    @Test
    fun `given new sounds left empty when closing editor then they are removed`() = runTest {
        val viewModel = viewModel()
        viewModel.onAddNewClick()
        viewModel.awaitState { it.editor != null }

        viewModel.onEditorDismiss()

        repository.getAll().awaitValue { it.isEmpty() }
    }

    @Test
    fun `given new sounds with strong beat when closing editor then they are selected`() = runTest {
        val viewModel = viewModel()
        viewModel.onAddNewClick()
        viewModel.awaitState { it.editor != null }
        repository.updateFile(userId, ClickSoundType.STRONG, "named")

        viewModel.onEditorDismiss()

        viewModel.awaitUserItem { it.selected }
    }

    @Test
    fun `given user sounds when changing name then it is stored`() = runTest {
        repository.insert(ClickSounds(null, null))
        val viewModel = viewModel().also { it.awaitUserItem() }

        viewModel.onNameChange(userId, "Kit")

        viewModel.awaitUserItem { it.name == "Kit" }
    }

    @Test
    fun `given named user sounds when clearing name then stored name is removed`() = runTest {
        repository.insert(ClickSounds(null, null, name = "Kit"))
        val viewModel = viewModel().also { it.awaitUserItem() }

        viewModel.onNameChange(userId, " ")

        repository.getAll().awaitValue { it.single().value.name == null }
    }

    @Test
    fun `given strong beat when reusing it for weak beats then weak beat is a quieter copy`() = runTest {
        repository.insert(ClickSounds(ClickSoundSource("named", pitch = 3), null))
        val viewModel = viewModel().also { it.awaitUserItem() }

        viewModel.onSameSoundForWeakBeatChange(userId, true)

        val weakBeat = repository.getAll().awaitValue { it.single().value.weakBeat != null }.single().value.weakBeat
        assertEquals(ClickSoundSource("named", volume = ClickSoundSource.SAME_SOUND_WEAK_VOLUME, pitch = 0), weakBeat)
    }

    @Test
    fun `given reused strong beat when turning reuse off then weak beat is cleared`() = runTest {
        repository.insert(ClickSounds(ClickSoundSource("named"), ClickSoundSource("named", volume = 0.6f)))
        val viewModel = viewModel().also { it.awaitUserItem() }

        viewModel.onSameSoundForWeakBeatChange(userId, false)

        repository.getAll().awaitValue { it.single().value.weakBeat == null }
    }

    @Test
    fun `given user sounds when changing volume beyond range then it is clamped`() = runTest {
        repository.insert(ClickSounds(ClickSoundSource("named"), null))
        val viewModel = viewModel().also { it.awaitUserItem() }

        viewModel.onVolumeChange(userId, ClickSoundType.STRONG, 2f)

        viewModel.awaitUserItem { it.strongBeat.volume == 1f }
    }

    @Test
    fun `given user sounds when changing pitch then it is stored`() = runTest {
        repository.insert(ClickSounds(null, ClickSoundSource("named")))
        val viewModel = viewModel().also { it.awaitUserItem() }

        viewModel.onPitchChange(userId, ClickSoundType.WEAK, -5)

        viewModel.awaitUserItem { it.weakBeat.pitch == -5 }
    }

    @Test
    fun `given sound preview playing when screen pauses then playback stops`() = runTest {
        player.playbackState.value = playing(beepId)
        viewModel().awaitState { state -> state.builtinItems.any { it.isPlaying } }

        componentContext.lifecycle.pause()

        assertEquals(listOf<Call>(Call.Stop), player.calls)
    }

    @Test
    fun `given nothing playing when screen pauses then playback is untouched`() = runTest {
        viewModel().awaitState { true }

        componentContext.lifecycle.pause()

        assertEquals(emptyList(), player.calls)
    }

    @Test
    fun `given open editor when recreating view model then state is restored immediately`() = runTest {
        repository.insert(ClickSounds(null, null))
        viewModel().also { it.awaitUserItem() }.apply {
            onItemEdit(userId)
            awaitState { it.editor != null }
        }

        val recreated = viewModel(componentContext.recreate())

        assertEquals(SoundEditorState(userId, isNew = false), recreated.state.value?.editor)
        assertEquals(1, repository.getAll().first().size)
    }
}
