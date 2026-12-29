package com.vsevolodganin.clicktrack.edit

import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.common.NewClickTrackNameSuggester
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.MainDispatcherTest
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.TestStringResolver
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class EditClickTrackViewModelImplTest : MainDispatcherTest() {
    private val componentContext = TestComponentContext()
    private val repository = ClickTrackRepository(createTestDatabase(), Json)
    private val clickTrack = ClickTrack(
        name = "Track",
        cues = listOf(DefaultCue.copy(name = "First"), DefaultCue.copy(name = "Second")),
        loop = false,
        section = CueSection(1, 1),
    )
    private val id = repository.insert(clickTrack)

    private fun viewModel(
        context: TestComponentContext = componentContext,
        id: ClickTrackId.Database? = this.id,
        navigation: RecordingScreenNavigation = RecordingScreenNavigation(),
    ) = EditClickTrackViewModelImpl(
        componentContext = context.context,
        config = ScreenConfiguration.EditClickTrack(id),
        navigation = navigation.navigation,
        clickTrackRepository = repository,
        newClickTrackNameSuggester = NewClickTrackNameSuggester(repository),
        stringResolver = TestStringResolver(),
    )

    private suspend fun loadedViewModel(
        id: ClickTrackId.Database? = this.id,
        navigation: RecordingScreenNavigation = RecordingScreenNavigation(),
    ) = viewModel(id = id, navigation = navigation).also {
        it.state.awaitValue { state -> state != null }
    }

    private suspend fun storedClickTrack(id: ClickTrackId.Database = this.id) = repository.getById(id).first()!!.value

    private val EditClickTrackViewModel.clickTrack get() = state.value!!.toClickTrack()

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
    fun `given unchanged click track when back is clicked then screen is popped`() = runTest {
        val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.EditClickTrack(id)))
        val viewModel = loadedViewModel(navigation = navigation)

        viewModel.onBackClick()

        assertEquals(listOf<ScreenConfiguration>(ScreenConfiguration.ClickTrackList), navigation.stack)
    }

    @Test
    fun `given edit screen opened from list when done is clicked then play screen replaces it`() = runTest {
        val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.EditClickTrack(id)))
        val viewModel = loadedViewModel(navigation = navigation)

        viewModel.onDoneClick()

        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.PlayClickTrack(id)), navigation.stack)
    }

    @Test
    fun `given edit screen opened from play screen when done is clicked then play screen is shown once`() = runTest {
        val navigation = RecordingScreenNavigation(
            listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.PlayClickTrack(id), ScreenConfiguration.EditClickTrack(id)),
        )
        val viewModel = loadedViewModel(navigation = navigation)

        viewModel.onDoneClick()

        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.PlayClickTrack(id)), navigation.stack)
    }

    @Test
    fun `given loaded click track when changing its options then they are applied`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onNameChange(" Renamed ")
        viewModel.onTempoOffsetChange(BeatsPerMinuteOffset(-7))

        val expected = clickTrack.copy(name = "Renamed", tempoOffset = BeatsPerMinuteOffset(-7))
        assertEquals(expected, viewModel.clickTrack)
    }

    @Test
    fun `given loaded click track when changing cue then it is applied`() = runTest {
        val viewModel = loadedViewModel()
        val cueId = viewModel.cueId(1)

        viewModel.onCueNameChange(cueId, " Intro ")
        viewModel.onCueBpmChange(cueId, 140.bpm)
        viewModel.onCueTimeSignatureChange(cueId, TimeSignature(5, 8))
        viewModel.onCueDurationChange(cueId, CueDuration.Measures(8))
        viewModel.onCuePatternChange(cueId, NotePattern.STRAIGHT_X4)
        viewModel.onCueVampChange(cueId, true)

        val expected = DefaultCue.copy(
            name = "Intro",
            bpm = 140.bpm,
            timeSignature = TimeSignature(5, 8),
            duration = CueDuration.Measures(8),
            pattern = NotePattern.STRAIGHT_X4,
            isVamp = true,
        )
        assertEquals(listOf(clickTrack.cues[0], expected), viewModel.clickTrack.cues)
    }

    @Test
    fun `given cue in bars when changing duration type then length is converted`() = runTest {
        val viewModel = loadedViewModel()
        val cueId = viewModel.cueId(0)
        viewModel.onCueDurationChange(cueId, CueDuration.Measures(3))

        viewModel.onCueDurationTypeChange(cueId, CueDuration.Type.BEATS)

        assertEquals(CueDuration.Beats(12), viewModel.clickTrack.cues[0].duration)
    }

    @Test
    fun `given loaded click track when adding cue then last cue is copied without name and selected`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onCueBpmChange(viewModel.cueId(1), 90.bpm)

        viewModel.onAddCueClick()

        assertEquals(DefaultCue.copy(bpm = 90.bpm), viewModel.clickTrack.cues.last())
        assertEquals(2, viewModel.state.value!!.selectedCueIndex)
    }

    @Test
    fun `given cue when turning gradual tempo on and off then end tempo appears and disappears`() = runTest {
        val viewModel = loadedViewModel()
        val cueId = viewModel.cueId(1)

        val endTempos = List(2) {
            viewModel.onCueGradualTempoToggle(cueId)
            viewModel.clickTrack.cues[1].endBpm
        }

        assertEquals(listOf(140.bpm, null), endTempos)
    }

    @Test
    fun `given cue with end tempo when changing it repeatedly then one undo returns it`() = runTest {
        val viewModel = loadedViewModel()
        val cueId = viewModel.cueId(1)
        viewModel.onCueGradualTempoToggle(cueId)
        viewModel.onCueEndBpmChange(cueId, 141.bpm)
        viewModel.onCueEndBpmChange(cueId, 142.bpm)

        viewModel.onUndoClick()

        assertEquals(140.bpm, viewModel.clickTrack.cues[1].endBpm)
    }

    @Test
    fun `given last cue with end tempo when adding cue then it goes on at that tempo`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onCueGradualTempoToggle(viewModel.cueId(1))

        viewModel.onAddCueClick()

        assertEquals(DefaultCue.copy(bpm = 140.bpm), viewModel.clickTrack.cues.last())
    }

    @Test
    fun `given cue with end tempo when switching length to time then the average tempo is used`() = runTest {
        val viewModel = loadedViewModel()
        val cueId = viewModel.cueId(1)
        viewModel.onCueBpmChange(cueId, 60.bpm)
        viewModel.onCueGradualTempoToggle(cueId)
        viewModel.onCueEndBpmChange(cueId, 180.bpm)
        viewModel.onCueDurationChange(cueId, CueDuration.Beats(8))

        viewModel.onCueDurationTypeChange(cueId, CueDuration.Type.TIME)

        assertEquals(CueDuration.Time(4.seconds), viewModel.clickTrack.cues[1].duration)
    }

    @Test
    fun `given click track without cues when adding cue then default cue is added`() = runTest {
        val emptyId = repository.insert(ClickTrack("Empty", emptyList(), loop = false))
        val viewModel = loadedViewModel(emptyId)

        viewModel.onAddCueClick()

        assertEquals(listOf(DefaultCue), viewModel.clickTrack.cues)
    }

    @Test
    fun `given loaded click track when duplicating cue then copy is put after it and selected`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onCueDuplicate(viewModel.cueId(0))

        assertEquals(listOf<String?>("First", "First general_copy_suffix", "Second"), viewModel.cueNames)
        assertEquals(1, viewModel.state.value!!.selectedCueIndex)
    }

    @Test
    fun `given cue without a name when duplicating it then copy has no name either`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onCueNameChange(viewModel.cueId(0), "")

        viewModel.onCueDuplicate(viewModel.cueId(0))

        assertEquals(listOf(null, "Second"), viewModel.cueNames.drop(1))
    }

    @Test
    fun `given selected cue when removing it then previous cue is selected and message is shown`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onCueSelect(viewModel.cueId(1))

        viewModel.onCueRemove(viewModel.cueId(1))

        assertEquals(listOf(clickTrack.cues[0]), viewModel.clickTrack.cues)
        assertEquals(0, viewModel.state.value!!.selectedCueIndex)
        assertEquals(RemovedCues(firstName = "Second", firstIndex = 1, count = 1), viewModel.removedCues.value)
    }

    @Test
    fun `given single cue when removing it then it is kept`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onCueRemove(viewModel.cueId(0))
        viewModel.onRemovedMessageDismiss()

        viewModel.onCueRemove(viewModel.cueId(0))

        assertEquals(listOf<String?>("Second"), viewModel.cueNames)
        assertNull(viewModel.removedCues.value)
    }

    @Test
    fun `given removed cue when changing something else then message is hidden`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onCueRemove(viewModel.cueId(0))

        viewModel.onNameChange("Renamed")

        assertNull(viewModel.removedCues.value)
    }

    @Test
    fun `given removed cue when undoing then it is back in its place`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onCueRemove(viewModel.cueId(0))

        viewModel.onUndoClick()

        assertEquals(clickTrack, viewModel.clickTrack)
        assertNull(viewModel.removedCues.value)
        assertEquals(false, viewModel.canUndo.value)
    }

    @Test
    fun `given several changes when undoing all then original click track is back`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onNameChange("Renamed")
        viewModel.onTempoOffsetChange(BeatsPerMinuteOffset(-7))
        viewModel.onItemMove(1, 0)
        viewModel.onItemMoveFinished()
        viewModel.onAddCueClick()

        while (viewModel.canUndo.value) viewModel.onUndoClick()

        assertEquals(clickTrack, viewModel.clickTrack)
    }

    @Test
    fun `given added cue when undoing then last remaining cue is selected`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onAddCueClick()

        viewModel.onUndoClick()

        assertEquals(viewModel.cueId(1), viewModel.state.value!!.selectedCueId)
    }

    @Test
    fun `given changes before opening cue sheet when undoing in it then they are kept`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onNameChange("Renamed")
        viewModel.onCueSheetOpened()
        viewModel.onCueBpmChange(viewModel.cueId(0), 90.bpm)

        repeat(2) { viewModel.onCueSheetUndoClick() }

        assertEquals(clickTrack.copy(name = "Renamed"), viewModel.clickTrack)
        assertEquals(false, viewModel.canUndoInCueSheet.value)
        assertEquals(true, viewModel.canUndo.value)
    }

    @Test
    fun `given change of another cue in cue sheet when undoing then that cue is selected`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onCueSheetOpened()
        viewModel.onCueBpmChange(viewModel.cueId(0), 90.bpm)
        viewModel.onCueSelect(viewModel.cueId(1))

        viewModel.onCueSheetUndoClick()

        assertEquals(viewModel.cueId(0), viewModel.state.value!!.selectedCueId)
    }

    @Test
    fun `given selected cue when moving it then order changes and selection follows`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onCueSelect(viewModel.cueId(1))

        viewModel.onItemMove(1, 0)
        viewModel.onItemMoveFinished()

        assertEquals(listOf<String?>("Second", "First"), viewModel.clickTrack.cues.map { it.name })
        assertEquals(0, viewModel.state.value!!.selectedCueIndex)
    }

    @Test
    fun `given changed click track when recreating view model then state is restored immediately`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onNameChange("Renamed")

        val recreated = viewModel(componentContext.recreate())

        assertEquals(viewModel.state.value, recreated.state.value)
    }

    @Test
    fun `given changed click track when nothing is saved yet then stored one stays the same`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onNameChange("Renamed")

        assertEquals(clickTrack, storedClickTrack())
    }

    @Test
    fun `given changed click track when done is clicked then it is stored`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onNameChange("Renamed")

        viewModel.onDoneClick()

        assertEquals(clickTrack.copy(name = "Renamed"), storedClickTrack())
    }

    @Test
    fun `given changed click track when going back with system button then confirmation is shown`() = runTest {
        val navigation = RecordingScreenNavigation(editStack())
        val viewModel = loadedViewModel(navigation = navigation)
        viewModel.onNameChange("Renamed")

        componentContext.backDispatcher.back()

        assertEquals(true, viewModel.isLeaveConfirmationShown.value)
        assertEquals(editStack(), navigation.stack)
    }

    @Test
    fun `given change that was undone when back is clicked then screen is popped`() = runTest {
        val navigation = RecordingScreenNavigation(editStack())
        val viewModel = loadedViewModel(navigation = navigation)
        viewModel.onNameChange("Renamed")
        viewModel.onUndoClick()

        viewModel.onBackClick()

        assertEquals(editStack().dropLast(1), navigation.stack)
    }

    @Test
    fun `given leave confirmation when saving then click track is stored and screen is popped`() = runTest {
        val navigation = RecordingScreenNavigation(editStack())
        val viewModel = loadedViewModel(navigation = navigation)
        viewModel.onNameChange("Renamed")
        viewModel.onBackClick()

        viewModel.onLeaveSave()

        assertEquals(clickTrack.copy(name = "Renamed"), storedClickTrack())
        assertEquals(editStack().dropLast(1), navigation.stack)
    }

    @Test
    fun `given leave confirmation when discarding then click track stays the same and screen is popped`() = runTest {
        val navigation = RecordingScreenNavigation(editStack())
        val viewModel = loadedViewModel(navigation = navigation)
        viewModel.onNameChange("Renamed")
        viewModel.onBackClick()

        viewModel.onLeaveDiscard()

        assertEquals(clickTrack, storedClickTrack())
        assertEquals(editStack().dropLast(1), navigation.stack)
    }

    @Test
    fun `given leave confirmation when cancelling then editing continues`() = runTest {
        val navigation = RecordingScreenNavigation(editStack())
        val viewModel = loadedViewModel(navigation = navigation)
        viewModel.onNameChange("Renamed")
        viewModel.onBackClick()

        viewModel.onLeaveCancel()

        assertEquals(false, viewModel.isLeaveConfirmationShown.value)
        assertEquals("Renamed", viewModel.clickTrack.name)
        assertEquals(editStack(), navigation.stack)
    }

    @Test
    fun `given new click track when going back without changes then nothing is stored`() = runTest {
        val navigation = RecordingScreenNavigation(editStack(id = null))
        val viewModel = loadedViewModel(id = null, navigation = navigation)

        viewModel.onBackClick()

        assertEquals(listOf("Track"), repository.getAllNames())
        assertEquals(editStack().dropLast(1), navigation.stack)
    }

    @Test
    fun `given new click track when done is clicked twice then it is stored once and opened`() = runTest {
        val navigation = RecordingScreenNavigation(editStack(id = null))
        val viewModel = loadedViewModel(id = null, navigation = navigation)

        viewModel.onDoneClick()
        viewModel.onDoneClick()

        val created = repository.getAll().first().last()
        assertEquals(listOf("Track", "general_unnamed_click_track_template 1"), repository.getAllNames())
        assertEquals(viewModel.clickTrack, created.value)
        assertEquals(true, created.value.loop)
        assertEquals(listOf(DefaultCue), created.value.cues)
        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.PlayClickTrack(created.id)), navigation.stack)
    }

    @Test
    fun `given unsaved changes when recreating view model then going back still asks`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onNameChange("Renamed")
        val recreated = viewModel(componentContext.recreate())

        recreated.onBackClick()

        assertEquals(true, recreated.isLeaveConfirmationShown.value)
    }

    @Test
    fun `given unchanged click track when recreating view model then going back does not ask`() = runTest {
        loadedViewModel()
        val recreated = viewModel(componentContext.recreate())

        recreated.onBackClick()

        assertEquals(false, recreated.isLeaveConfirmationShown.value)
    }

    private fun editStack(id: ClickTrackId.Database? = this.id) =
        listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.EditClickTrack(id))

    @Test
    fun `given selected cues when removing them then one undo brings them back`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onAddCueClick()
        val cues = viewModel.clickTrack.cues
        viewModel.onCueSelectionToggle(viewModel.cueId(0))
        viewModel.onCueSelectionToggle(viewModel.cueId(2))

        viewModel.onSelectionRemove()

        assertEquals(listOf<String?>("Second"), viewModel.cueNames)
        assertEquals(RemovedCues(firstName = "First", firstIndex = 0, count = 2), viewModel.removedCues.value)
        assertEquals(emptySet(), viewModel.selectionIds.value)
        viewModel.onUndoClick()
        assertEquals(cues, viewModel.clickTrack.cues)
    }

    @Test
    fun `given all cues selected when removing them then they are kept`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onSelectionToggleAll()

        viewModel.onSelectionRemove()

        assertEquals(listOf<String?>("First", "Second"), viewModel.cueNames)
        assertEquals(2, viewModel.selectionIds.value.size)
    }

    @Test
    fun `given unsaved changes and selected cue when going back then only selection ends`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onNameChange("Changed")
        viewModel.onCueSelectionToggle(viewModel.cueId(0))

        componentContext.backDispatcher.back()

        assertEquals(emptySet(), viewModel.selectionIds.value)
        assertEquals(false, viewModel.isLeaveConfirmationShown.value)
    }

    @Test
    fun `given repeated cue when dragging another one across it and back then the same cue repeats`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onAddCueClick()

        viewModel.onItemMoveStarted(viewModel.cueId(0))
        viewModel.onItemMove(0, 1)
        val sectionWhileDragging = viewModel.clickTrack.section
        viewModel.onItemMove(1, 2)
        viewModel.onItemMove(2, 0)
        viewModel.onItemMoveFinished()

        assertEquals(CueSection(0, 0), sectionWhileDragging)
        assertEquals(CueSection(1, 1), viewModel.clickTrack.section)
    }

    @Test
    fun `given repeated cue when choosing the whole track then it repeats and undo returns the cue`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onLoopChange(true)

        assertEquals(clickTrack.copy(loop = true, section = null), viewModel.clickTrack)
        viewModel.onUndoClick()
        assertEquals(clickTrack, viewModel.clickTrack)
    }

    @Test
    fun `given chosen cues when done is clicked then they are stored`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onSectionChange(CueSection(0, 1))

        viewModel.onDoneClick()

        assertEquals(clickTrack.copy(section = CueSection(0, 1)), storedClickTrack())
    }

    @Test
    fun `given repeated cue when removing it and undoing then it repeats again`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onCueRemove(viewModel.cueId(1))
        val sectionAfterRemoval = viewModel.clickTrack.section

        viewModel.onUndoClick()

        assertNull(sectionAfterRemoval)
        assertEquals(CueSection(1, 1), viewModel.clickTrack.section)
    }

    @Test
    fun `given selected cues when dragging one of them then all move together as one step`() = runTest {
        val viewModel = loadedViewModel()
        repeat(2) { viewModel.onAddCueClick() }
        val ids = viewModel.state.value!!.cues.map { it.id }
        viewModel.onCueSelectionToggle(ids[0])
        viewModel.onCueSelectionToggle(ids[2])

        viewModel.onItemMoveStarted(ids[0])
        viewModel.onItemMove(0, 1)
        viewModel.onItemMove(1, 2)
        viewModel.onItemMoveFinished()

        assertEquals(listOf(ids[1], ids[3], ids[0], ids[2]), viewModel.state.value!!.cues.map { it.id })
        assertEquals(setOf(ids[0], ids[2]), viewModel.selectionIds.value)
        viewModel.onUndoClick()
        assertEquals(ids, viewModel.state.value!!.cues.map { it.id })
    }

    @Test
    fun `given vamp at the end when adding cue then the new one is not a vamp`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onCueVampChange(viewModel.cueId(1), true)

        viewModel.onAddCueClick()

        assertEquals(listOf(false, true, false), viewModel.clickTrack.cues.map { it.isVamp })
    }
}
