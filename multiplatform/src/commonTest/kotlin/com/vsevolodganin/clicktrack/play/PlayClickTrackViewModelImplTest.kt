package com.vsevolodganin.clicktrack.play

import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.common.ClickTrackRemover
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.share.ClickTrackFileFormat
import com.vsevolodganin.clicktrack.share.ClickTrackSharing
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.FakeInAppExport
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess.Call
import com.vsevolodganin.clicktrack.testutil.FakeSharedFiles
import com.vsevolodganin.clicktrack.testutil.MainDispatcherTest
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.TestStringResolver
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class PlayClickTrackViewModelImplTest : MainDispatcherTest() {
    private val componentContext = TestComponentContext()
    private val repository = ClickTrackRepository(createTestDatabase(), Json)
    private val cue = Cue(bpm = 60.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Beats(10))
    private val clickTrack = ClickTrack("Track", List(3) { cue }, loop = false)
    private val id = repository.insert(clickTrack)
    private val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.PlayClickTrack(id)))
    private val player = FakePlayerServiceAccess()
    private val inAppExport = FakeInAppExport()
    private val sharedFiles = FakeSharedFiles()

    private fun viewModel(context: TestComponentContext = componentContext) = PlayClickTrackViewModelImpl(
        componentContext = context.context,
        config = ScreenConfiguration.PlayClickTrack(id),
        navigation = navigation.navigation,
        clickTrackRepository = repository,
        clickTrackRemover = ClickTrackRemover(repository),
        playerServiceAccess = player,
        inAppExport = inAppExport,
        sharing = ClickTrackSharing(repository, ClickTrackFileFormat(), sharedFiles, TestStringResolver()),
    )

    private suspend fun readyViewModel() = viewModel().also { it.state.awaitValue { state -> state != null } }

    private fun playing(isPaused: Boolean = false, position: Duration = 1.seconds, seekCount: Int = 0, section: CueSection? = null) {
        player.playbackState.value = PlaybackState(id, PlayProgress(position, isPaused = isPaused), seekCount, section = section)
    }

    private suspend fun playingViewModel() = viewModel().also { it.state.awaitValue { state -> state?.isSounding == true } }

    private suspend fun pausedViewModel() = viewModel().also { it.state.awaitValue { state -> state?.playProgress?.isPaused == true } }

    @Test
    fun `given stored click track when creating view model then it is shown without progress`() = runTest {
        val viewModel = viewModel()

        val state = viewModel.state.awaitValue { it != null }!!

        assertEquals(clickTrack, state.clickTrack.value)
        assertNull(state.playProgress)
    }

    @Test
    fun `given click track playing when creating view model then progress is shown`() = runTest {
        playing()

        val viewModel = viewModel()

        viewModel.state.awaitValue { it?.isSounding == true }
    }

    @Test
    fun `given play screen when back is clicked then screen is popped`() {
        val viewModel = viewModel()

        viewModel.onBackClick()

        assertEquals(listOf(ScreenConfiguration.ClickTrackList), navigation.stack)
    }

    @Test
    fun `given stopped click track when toggling play then it starts`() = runTest {
        val viewModel = readyViewModel()

        viewModel.onTogglePlay()

        assertEquals(listOf<Call>(Call.Start(id, null, null)), player.calls)
    }

    @Test
    fun `given playing click track when toggling play then it pauses`() = runTest {
        playing()
        val viewModel = playingViewModel()

        viewModel.onTogglePlay()

        assertEquals(listOf<Call>(Call.Pause), player.calls)
    }

    @Test
    fun `given paused click track when toggling play then it resumes`() = runTest {
        playing(isPaused = true)
        val viewModel = pausedViewModel()

        viewModel.onTogglePlay()

        assertEquals(listOf<Call>(Call.Resume), player.calls)
    }

    @Test
    fun `given playing click track when stopping then it stops`() = runTest {
        playing()
        val viewModel = playingViewModel()

        viewModel.onStop()

        assertEquals(listOf<Call>(Call.Stop), player.calls)
    }

    @Test
    fun `given playing click track when seeking then playback restarts from there`() = runTest {
        playing()
        val viewModel = playingViewModel()

        viewModel.onSeek(15.seconds)

        assertEquals(listOf<Call>(Call.Start(id, 0.5, null)), player.calls)
    }

    @Test
    fun `given playing click track when seeking then target is pending until player reaches it`() = runTest {
        playing()
        val viewModel = playingViewModel()

        viewModel.onSeek(15.seconds)

        viewModel.state.awaitValue { it?.pendingSeek == 15.seconds }
        playing(position = 2.seconds)
        viewModel.state.awaitValue { it?.pendingSeek == 15.seconds }
        playing(position = 15.seconds, seekCount = 1)
        viewModel.state.awaitValue { it?.pendingSeek == null }
    }

    @Test
    fun `given two seeks when player reaches the first one then the second is still pending`() = runTest {
        playing()
        val viewModel = playingViewModel()
        viewModel.onSeek(15.seconds)
        viewModel.onSeek(20.seconds)

        playing(position = 15.seconds, seekCount = 1)

        viewModel.state.awaitValue { (it?.playProgress?.realPosition ?: Duration.ZERO) >= 15.seconds && it?.pendingSeek == 20.seconds }
    }

    @Test
    fun `given pending seek when playback stops then it is forgotten`() = runTest {
        playing()
        val viewModel = playingViewModel()
        viewModel.onSeek(15.seconds)

        player.playbackState.value = null

        viewModel.state.awaitValue { it?.playProgress == null && it?.pendingSeek == null }
    }

    @Test
    fun `given stopped click track when seeking then position is shown without playing`() = runTest {
        val viewModel = readyViewModel()

        viewModel.onSeek(15.seconds)

        viewModel.state.awaitValue { it?.playProgress?.realPosition == 15.seconds }
        assertEquals(emptyList(), player.calls)
    }

    @Test
    fun `given sought position when toggling play then playback starts from there`() = runTest {
        playing(isPaused = true)
        val viewModel = pausedViewModel()
        viewModel.onSeek(15.seconds)

        viewModel.onTogglePlay()

        assertEquals(listOf<Call>(Call.Start(id, 0.5, null)), player.calls)
    }

    @Test
    fun `given sought position when stopping then it is forgotten`() = runTest {
        val viewModel = readyViewModel()
        viewModel.onSeek(15.seconds)
        viewModel.state.awaitValue { it?.playProgress != null }

        viewModel.onStop()

        viewModel.state.awaitValue { it?.playProgress == null }
    }

    @Test
    fun `given paused in the middle of a cue when going to previous cue then its start is shown`() = runTest {
        playing(isPaused = true, position = 14.seconds)
        val viewModel = pausedViewModel()

        viewModel.onPreviousCue()

        viewModel.state.awaitValue { it?.playProgress?.realPosition == 10.seconds }
    }

    @Test
    fun `given paused at the start of a cue when going to previous cue then previous cue is shown`() = runTest {
        playing(isPaused = true, position = 11.seconds)
        val viewModel = pausedViewModel()

        viewModel.onPreviousCue()

        viewModel.state.awaitValue { it?.playProgress?.realPosition == 0.seconds }
    }

    @Test
    fun `given paused click track when going to next cue then its start is shown`() = runTest {
        playing(isPaused = true, position = 14.seconds)
        val viewModel = pausedViewModel()

        viewModel.onNextCue()

        viewModel.state.awaitValue { it?.playProgress?.realPosition == 20.seconds }
    }

    @Test
    fun `given paused in last cue when going to next cue then position stays`() = runTest {
        playing(isPaused = true, position = 24.seconds)
        val viewModel = pausedViewModel()

        viewModel.onNextCue()

        assertEquals(24.seconds, viewModel.state.value?.playProgress?.realPosition)
    }

    @Test
    fun `given click track without loop when repeating the whole track then it is stored looped`() = runTest {
        val viewModel = readyViewModel()

        viewModel.onLoopChange(true)

        viewModel.state.awaitValue { it?.clickTrack?.value?.loop == true }
    }

    @Test
    fun `given player repeating a section when repeating the whole track then the section ends`() = runTest {
        playing(section = CueSection(0, 1))
        val viewModel = viewModel()
        viewModel.state.awaitValue { it?.section == CueSection(0, 1) }

        viewModel.onLoopChange(true)

        viewModel.state.awaitValue { it?.section == null && it?.clickTrack?.value?.loop == true }
        assertEquals(listOf<Call>(Call.ChangeSection(null)), player.calls)
    }

    @Test
    fun `given playing click track when removing it then playback stops`() = runTest {
        playing()
        val viewModel = playingViewModel()

        viewModel.onRemoveClick()

        navigation.stackFlow.awaitValue { it == listOf(ScreenConfiguration.ClickTrackList) }
        assertEquals(listOf<Call>(Call.Stop), player.calls)
    }

    @Test
    fun `given play screen when edit is clicked then click track is opened for editing`() {
        val viewModel = viewModel()

        viewModel.onEditClick()

        assertEquals(ScreenConfiguration.EditClickTrack(id), navigation.stack.last())
    }

    @Test
    fun `given play screen when remove is clicked then click track is removed and screen is popped`() = runTest {
        val viewModel = viewModel()

        viewModel.onRemoveClick()

        navigation.stackFlow.awaitValue { it == listOf(ScreenConfiguration.ClickTrackList) }
        assertNull(repository.getById(id).first())
    }

    @Test
    fun `given play screen when export is clicked then export starts and its sheet opens`() = runTest {
        val viewModel = viewModel()

        viewModel.onExportClick()

        assertEquals(listOf(id), inAppExport.started)
        assertEquals(id, inAppExport.openedSheet.value)
    }

    @Test
    fun `given shown click track when recreating view model then state is restored immediately`() = runTest {
        readyViewModel()

        val recreated = viewModel(componentContext.recreate())

        assertEquals(clickTrack, recreated.state.value?.clickTrack?.value)
    }

    @Test
    fun `given stopped click track when choosing section then playback starts with it`() = runTest {
        val viewModel = readyViewModel()
        viewModel.onSectionChange(CueSection(1, 2))
        viewModel.state.awaitValue { it?.section == CueSection(1, 2) }

        viewModel.onTogglePlay()

        assertEquals(listOf<Call>(Call.Start(id, null, null, CueSection(1, 2))), player.calls)
    }

    @Test
    fun `given playing click track when choosing section then player is told and the choice is shown at once`() = runTest {
        playing()
        val viewModel = playingViewModel()

        viewModel.onSectionChange(CueSection(1, 1))

        viewModel.state.awaitValue { it?.section == CueSection(1, 1) }
        assertEquals(listOf<Call>(Call.ChangeSection(CueSection(1, 1))), player.calls)
    }

    @Test
    fun `given section change when player reports the old one then the choice stays`() = runTest {
        playing()
        val viewModel = playingViewModel()
        viewModel.onSectionChange(CueSection(1, 1))

        playing(position = 2.seconds)

        viewModel.state.awaitValue { (it?.playProgress?.realPosition ?: Duration.ZERO) >= 2.seconds }
        assertEquals(CueSection(1, 1), viewModel.state.value?.section)
    }

    @Test
    fun `given player repeating a section when creating view model then it is shown`() = runTest {
        playing(section = CueSection(0, 1))

        val viewModel = viewModel()

        viewModel.state.awaitValue { it?.section == CueSection(0, 1) }
    }

    @Test
    fun `given section when playback stops then section stays`() = runTest {
        playing(section = CueSection(0, 1))
        val viewModel = viewModel()
        viewModel.state.awaitValue { it?.section == CueSection(0, 1) }

        player.playbackState.value = null

        viewModel.state.awaitValue { it != null && it.playProgress == null }
        assertEquals(CueSection(0, 1), viewModel.state.value?.section)
    }

    @Test
    fun `given section when seeking outside it then position stays inside`() = runTest {
        val viewModel = readyViewModel()
        viewModel.onSectionChange(CueSection(1, 1))
        viewModel.state.awaitValue { it?.section != null }

        viewModel.onSeek(5.seconds)

        viewModel.state.awaitValue { it?.playProgress?.realPosition == 10.seconds }
    }

    @Test
    fun `given sought position outside the section when choosing it then the position is dropped`() = runTest {
        val viewModel = readyViewModel()
        viewModel.onSeek(5.seconds)
        viewModel.state.awaitValue { it?.playProgress != null }

        viewModel.onSectionChange(CueSection(1, 1))

        val state = viewModel.state.awaitValue { it?.section != null && it.playProgress == null }!!
        assertEquals(10.seconds, state.idlePosition)
    }

    @Test
    fun `given last cue of the section when going to next cue then the section starts over`() = runTest {
        playing(isPaused = true, position = 24.seconds, section = CueSection(1, 2))
        val viewModel = pausedViewModel()

        viewModel.onNextCue()

        viewModel.state.awaitValue { it?.playProgress?.realPosition == 10.seconds }
    }

    @Test
    fun `given section when recreating view model then it is restored`() = runTest {
        val viewModel = readyViewModel()
        viewModel.onSectionChange(CueSection(1, 1))
        viewModel.state.awaitValue { it?.section != null }

        val recreated = viewModel(componentContext.recreate())

        assertEquals(CueSection(1, 1), recreated.state.value?.section)
    }

    @Test
    fun `given held vamp when continuing then player is told and the vamp is not shown as held anymore`() = runTest {
        player.playbackState.value = PlaybackState(id, PlayProgress(1.seconds), heldCueIndex = 0)
        val viewModel = viewModel()
        viewModel.state.awaitValue { it?.heldCueIndex == 0 }

        viewModel.onContinue()

        viewModel.state.awaitValue { it != null && it.heldCueIndex == null }
        assertEquals(listOf<Call>(Call.ContinuePastVamp), player.calls)
    }

    @Test
    fun `given continued vamp when the next one is held then it is shown`() = runTest {
        player.playbackState.value = PlaybackState(id, PlayProgress(1.seconds), heldCueIndex = 0)
        val viewModel = viewModel()
        viewModel.state.awaitValue { it?.heldCueIndex == 0 }
        viewModel.onContinue()

        player.playbackState.value = PlaybackState(id, PlayProgress(1.seconds), heldCueIndex = 1, continueCount = 1)

        viewModel.state.awaitValue { it?.heldCueIndex == 1 }
    }

    @Test
    fun `given paused vamp when creating view model then there is nothing to continue`() = runTest {
        player.playbackState.value = PlaybackState(id, PlayProgress(1.seconds, isPaused = true), heldCueIndex = 0)

        val viewModel = pausedViewModel()

        assertNull(viewModel.state.value?.heldCueIndex)
    }

    @Test
    fun `given click track when sharing it then its file is shared`() = runTest {
        val viewModel = readyViewModel()

        viewModel.onShareClick()

        val file = sharedFiles.shared.awaitValue { it != null }!!
        assertEquals("Track.clicktrack.json", file.name)
        assertEquals(ClickTrackFileFormat().encode(listOf(clickTrack)), file.text)
    }
}
