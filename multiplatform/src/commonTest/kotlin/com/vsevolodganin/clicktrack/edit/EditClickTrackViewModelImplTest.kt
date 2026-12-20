package com.vsevolodganin.clicktrack.edit

import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.common.BpmValidator
import com.vsevolodganin.clicktrack.common.ClickTrackValidator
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
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class EditClickTrackViewModelImplTest : MainDispatcherTest() {
    private val componentContext = TestComponentContext()
    private val repository = ClickTrackRepository(createTestDatabase(), Json)
    private val clickTrack = ClickTrack("Track", listOf(DefaultCue, DefaultCue.copy(name = "Second")), loop = false)
    private val id = repository.insert(clickTrack)
    private val navigation = RecordingScreenNavigation(
        listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.EditClickTrack(id, isInitialEdit = true)),
    )

    private fun viewModel(
        context: TestComponentContext = componentContext,
        config: ScreenConfiguration.EditClickTrack = ScreenConfiguration.EditClickTrack(id, isInitialEdit = true),
    ) = EditClickTrackViewModelImpl(
        componentContext = context.context,
        config = config,
        navigation = navigation.navigation,
        clickTrackRepository = repository,
        clickTrackValidator = ClickTrackValidator(BpmValidator()),
    )

    private suspend fun loadedViewModel() = viewModel().also { it.state.awaitValue { state -> state != null } }

    private suspend fun storedClickTrack(predicate: (ClickTrack) -> Boolean) =
        repository.getById(id).awaitValue { it != null && predicate(it.value) }!!.value

    @Test
    fun `given initial edit when loading then forward button is shown`() = runTest {
        val viewModel = viewModel()

        val state = viewModel.state.awaitValue { it != null }!!

        assertEquals(clickTrack.name, state.name)
        assertEquals(listOf("1", "2"), state.cues.map { it.displayPosition })
        assertEquals(true, state.showForwardButton)
    }

    @Test
    fun `given regular edit when loading then forward button is hidden`() = runTest {
        val viewModel = viewModel(config = ScreenConfiguration.EditClickTrack(id, isInitialEdit = false))

        val state = viewModel.state.awaitValue { it != null }!!

        assertEquals(false, state.showForwardButton)
    }

    @Test
    fun `given missing click track when loading then state stays empty`() = runTest {
        val missing = ClickTrackId.Database(100)

        val viewModel = viewModel(config = ScreenConfiguration.EditClickTrack(missing, isInitialEdit = false))
        viewModel.onNameChange("Ignored")

        assertNull(viewModel.state.value)
    }

    @Test
    fun `given edit screen when back is clicked then screen is popped`() {
        val viewModel = viewModel()

        viewModel.onBackClick()

        assertEquals(listOf(ScreenConfiguration.ClickTrackList), navigation.stack)
    }

    @Test
    fun `given initial edit when forward is clicked then play screen replaces edit screen`() {
        val viewModel = viewModel()

        viewModel.onForwardClick()

        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.PlayClickTrack(id)), navigation.stack)
    }

    @Test
    fun `given loaded click track when changing name then trimmed name is stored`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onNameChange(" Renamed ")

        storedClickTrack { it.name == "Renamed" }
    }

    @Test
    fun `given loaded click track when changing loop then it is stored`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onLoopChange(true)

        storedClickTrack { it.loop }
    }

    @Test
    fun `given loaded click track when changing tempo offset then it is stored`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onTempoOffsetChange(-7)

        storedClickTrack { it.tempoOffset == BeatsPerMinuteOffset(-7) }
    }

    @Test
    fun `given loaded click track when adding cue then default cue is appended`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onAddNewCueClick()

        assertEquals(3, storedClickTrack { it.cues.size == 3 }.cues.size)
        assertEquals("3", viewModel.state.value!!.cues.last().displayPosition)
    }

    @Test
    fun `given loaded click track when removing cue then it is removed`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onCueRemove(0)

        assertEquals("Second", storedClickTrack { it.cues.size == 1 }.cues.single().name)
    }

    @Test
    fun `given loaded click track when duplicating cue then copy is stored right after it`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onCueDuplicate(1)

        assertEquals(listOf("", "Second", "Second"), storedClickTrack { it.cues.size == 3 }.cues.map { it.name })
    }

    @Test
    fun `given loaded click track when duplicating cue then copy gets its own id and next position`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onCueDuplicate(0)

        val cues = viewModel.state.value!!.cues
        assertEquals(listOf("1", "2", "3"), cues.map { it.displayPosition })
        assertNotEquals(cues[0].id, cues[1].id)
    }

    @Test
    fun `given loaded click track when changing cue name then it is stored`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onCueNameChange(0, "Intro")

        storedClickTrack { it.cues[0].name == "Intro" }
    }

    @Test
    fun `given loaded click track when setting valid cue bpm then it is stored`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onCueBpmChange(0, 140)

        storedClickTrack { it.cues[0].bpm == 140.bpm }
    }

    @Test
    fun `given loaded click track when setting invalid cue bpm then error is shown and coerced bpm is stored`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onCueBpmChange(0, 0)

        viewModel.state.awaitValue { it?.cues?.get(0)?.errors == setOf(EditCueState.Error.BPM) }
        storedClickTrack { it.cues[0].bpm == 1.bpm }
    }

    @Test
    fun `given loaded click track when changing cue time signature then it is stored`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onCueTimeSignatureChange(0, TimeSignature(5, 8))

        storedClickTrack { it.cues[0].timeSignature == TimeSignature(5, 8) }
    }

    @Test
    fun `given measures cue when changing measures duration then it is stored`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onCueDurationChange(0, CueDuration.Measures(8))

        storedClickTrack { it.cues[0].duration == CueDuration.Measures(8) }
    }

    @Test
    fun `given loaded click track when changing inactive durations then they are kept in state`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onCueDurationChange(0, CueDuration.Beats(6))
        viewModel.onCueDurationChange(0, CueDuration.Time(9.seconds))

        val cue = viewModel.state.awaitValue { it?.cues?.get(0)?.time == CueDuration.Time(9.seconds) }!!.cues[0]
        assertEquals(CueDuration.Beats(6), cue.beats)
    }

    @Test
    fun `given loaded click track when changing duration type then active duration is stored`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onCueDurationTypeChange(0, CueDuration.Type.BEATS)

        storedClickTrack { it.cues[0].duration.type == CueDuration.Type.BEATS }
    }

    @Test
    fun `given loaded click track when changing cue pattern then it is stored`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onCuePatternChange(1, NotePattern.STRAIGHT_X4)

        storedClickTrack { it.cues[1].pattern == NotePattern.STRAIGHT_X4 }
    }

    @Test
    fun `given loaded click track when moving cue then order is stored`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onItemMove(1, 0)

        storedClickTrack { it.cues.first().name == "Second" }
    }

    @Test
    fun `given moved cue when move is finished then positions are renumbered`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onItemMove(1, 0)

        viewModel.onItemMoveFinished()

        val state = viewModel.state.awaitValue { it?.cues?.first()?.displayPosition == "1" && it.cues.first().name == "Second" }!!
        assertEquals(listOf("1", "2"), state.cues.map { it.displayPosition })
    }

    @Test
    fun `given loaded click track when recreating view model then state is restored immediately`() = runTest {
        loadedViewModel()

        val recreated = viewModel(componentContext.recreate())

        assertEquals("Track", recreated.state.value?.name)
    }
}
