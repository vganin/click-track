package com.vsevolodganin.clicktrack.edit

import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.MainDispatcherTest
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class EditClickTrackViewModelImplTest : MainDispatcherTest() {
    private val componentContext = TestComponentContext()
    private val repository = ClickTrackRepository(createTestDatabase(), Json)
    private val clickTrack = ClickTrack("Track", listOf(DefaultCue.copy(name = "First"), DefaultCue.copy(name = "Second")), loop = false)
    private val id = repository.insert(clickTrack)

    private fun viewModel(
        context: TestComponentContext = componentContext,
        id: ClickTrackId.Database = this.id,
        navigation: RecordingScreenNavigation = RecordingScreenNavigation(),
    ) = EditClickTrackViewModelImpl(
        componentContext = context.context,
        config = ScreenConfiguration.EditClickTrack(id),
        navigation = navigation.navigation,
        clickTrackRepository = repository,
    )

    private suspend fun loadedViewModel(id: ClickTrackId.Database = this.id) = viewModel(id = id).also {
        it.state.awaitValue { state -> state != null }
    }

    private suspend fun storedClickTrack(id: ClickTrackId.Database = this.id) = repository.getById(id).first()!!.value

    private val EditClickTrackViewModel.cueNames get() = state.value!!.cues.map { it.cue.name }

    private fun EditClickTrackViewModel.cueId(index: Int) = state.value!!.cues[index].id

    @Test
    fun `given click track when loading then its values are shown and nothing can be undone`() = runTest {
        val viewModel = viewModel()

        val state = viewModel.state.awaitValue { it != null }!!

        assertEquals(clickTrack, state.toClickTrack())
        assertEquals(false, viewModel.canUndo.value)
    }

    @Test
    fun `given missing click track when changing name then state stays empty`() = runTest {
        val viewModel = viewModel(id = ClickTrackId.Database(100))

        viewModel.onNameChange("Ignored")

        assertNull(viewModel.state.value)
    }

    @Test
    fun `given edit screen when back is clicked then screen is popped`() {
        val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.EditClickTrack(id)))
        val viewModel = viewModel(navigation = navigation)

        viewModel.onBackClick()

        assertEquals(listOf<ScreenConfiguration>(ScreenConfiguration.ClickTrackList), navigation.stack)
    }

    @Test
    fun `given edit screen opened from list when done is clicked then play screen replaces it`() {
        val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.EditClickTrack(id)))
        val viewModel = viewModel(navigation = navigation)

        viewModel.onDoneClick()

        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.PlayClickTrack(id)), navigation.stack)
    }

    @Test
    fun `given edit screen opened from play screen when done is clicked then play screen is shown once`() {
        val navigation = RecordingScreenNavigation(
            listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.PlayClickTrack(id), ScreenConfiguration.EditClickTrack(id)),
        )
        val viewModel = viewModel(navigation = navigation)

        viewModel.onDoneClick()

        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.PlayClickTrack(id)), navigation.stack)
    }

    @Test
    fun `given loaded click track when changing its options then they are stored`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onNameChange(" Renamed ")
        viewModel.onToggleLoop()
        viewModel.onTempoOffsetChange(BeatsPerMinuteOffset(-7))

        val expected = clickTrack.copy(name = "Renamed", loop = true, tempoOffset = BeatsPerMinuteOffset(-7))
        assertEquals(expected, storedClickTrack())
    }

    @Test
    fun `given loaded click track when changing cue then it is stored`() = runTest {
        val viewModel = loadedViewModel()
        val cueId = viewModel.cueId(1)

        viewModel.onCueNameChange(cueId, " Intro ")
        viewModel.onCueBpmChange(cueId, 140.bpm)
        viewModel.onCueTimeSignatureChange(cueId, TimeSignature(5, 8))
        viewModel.onCueDurationChange(cueId, CueDuration.Measures(8))
        viewModel.onCuePatternChange(cueId, NotePattern.STRAIGHT_X4)

        val expected = DefaultCue.copy(
            name = "Intro",
            bpm = 140.bpm,
            timeSignature = TimeSignature(5, 8),
            duration = CueDuration.Measures(8),
            pattern = NotePattern.STRAIGHT_X4,
        )
        assertEquals(listOf(clickTrack.cues[0], expected), storedClickTrack().cues)
    }

    @Test
    fun `given cue in bars when changing duration type then length is converted`() = runTest {
        val viewModel = loadedViewModel()
        val cueId = viewModel.cueId(0)
        viewModel.onCueDurationChange(cueId, CueDuration.Measures(3))

        viewModel.onCueDurationTypeChange(cueId, CueDuration.Type.BEATS)

        assertEquals(CueDuration.Beats(12), storedClickTrack().cues[0].duration)
    }

    @Test
    fun `given loaded click track when adding cue then last cue is copied without name and selected`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onCueBpmChange(viewModel.cueId(1), 90.bpm)

        viewModel.onAddCueClick()

        assertEquals(DefaultCue.copy(bpm = 90.bpm), storedClickTrack().cues.last())
        assertEquals(2, viewModel.state.value!!.selectedCueIndex)
    }

    @Test
    fun `given click track without cues when adding cue then default cue is added`() = runTest {
        val emptyId = repository.insert(ClickTrack("Empty", emptyList(), loop = false))
        val viewModel = loadedViewModel(emptyId)

        viewModel.onAddCueClick()

        assertEquals(listOf(DefaultCue), storedClickTrack(emptyId).cues)
    }

    @Test
    fun `given loaded click track when duplicating cue then copy is put after it and selected`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onCueDuplicate(viewModel.cueId(0))

        assertEquals(listOf<String?>("First", "First", "Second"), storedClickTrack().cues.map { it.name })
        assertEquals(1, viewModel.state.value!!.selectedCueIndex)
    }

    @Test
    fun `given selected cue when removing it then previous cue is selected and message is shown`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onCueSelect(viewModel.cueId(1))

        viewModel.onCueRemove(viewModel.cueId(1))

        assertEquals(listOf(clickTrack.cues[0]), storedClickTrack().cues)
        assertEquals(0, viewModel.state.value!!.selectedCueIndex)
        assertEquals(RemovedCue(name = "Second", index = 1), viewModel.removedCue.value)
    }

    @Test
    fun `given single cue when removing it then it is kept`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onCueRemove(viewModel.cueId(0))
        viewModel.onRemovedMessageDismiss()

        viewModel.onCueRemove(viewModel.cueId(0))

        assertEquals(listOf<String?>("Second"), viewModel.cueNames)
        assertNull(viewModel.removedCue.value)
    }

    @Test
    fun `given removed cue when changing something else then message is hidden`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onCueRemove(viewModel.cueId(0))

        viewModel.onToggleLoop()

        assertNull(viewModel.removedCue.value)
    }

    @Test
    fun `given removed cue when undoing then it is back in its place`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onCueRemove(viewModel.cueId(0))

        viewModel.onUndoClick()

        assertEquals(clickTrack, storedClickTrack())
        assertNull(viewModel.removedCue.value)
        assertEquals(false, viewModel.canUndo.value)
    }

    @Test
    fun `given several changes when undoing all then original click track is stored`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onNameChange("Renamed")
        viewModel.onToggleLoop()
        viewModel.onItemMove(1, 0)
        viewModel.onItemMoveFinished()
        viewModel.onAddCueClick()

        while (viewModel.canUndo.value) viewModel.onUndoClick()

        assertEquals(clickTrack, storedClickTrack())
    }

    @Test
    fun `given added cue when undoing then last remaining cue is selected`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onAddCueClick()

        viewModel.onUndoClick()

        assertEquals(viewModel.cueId(1), viewModel.state.value!!.selectedCueId)
    }

    @Test
    fun `given selected cue when moving it then order is stored and selection follows`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onCueSelect(viewModel.cueId(1))

        viewModel.onItemMove(1, 0)
        viewModel.onItemMoveFinished()

        assertEquals(listOf<String?>("Second", "First"), storedClickTrack().cues.map { it.name })
        assertEquals(0, viewModel.state.value!!.selectedCueIndex)
    }

    @Test
    fun `given changed click track when recreating view model then state is restored immediately`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onNameChange("Renamed")

        val recreated = viewModel(componentContext.recreate())

        assertEquals(viewModel.state.value, recreated.state.value)
    }
}
