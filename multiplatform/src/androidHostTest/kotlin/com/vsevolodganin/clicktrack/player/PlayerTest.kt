package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundSource
import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.model.ClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.model.cueAt
import com.vsevolodganin.clicktrack.primitiveaudio.PlaybackSegment
import com.vsevolodganin.clicktrack.primitiveaudio.PlayedPosition
import com.vsevolodganin.clicktrack.primitiveaudio.PrimitiveAudioPlayer
import com.vsevolodganin.clicktrack.share.OpenedClickTracks
import com.vsevolodganin.clicktrack.soundlibrary.SoundSourceProvider
import com.vsevolodganin.clicktrack.soundlibrary.UserSelectedSounds
import com.vsevolodganin.clicktrack.storage.ClickSoundsRepository
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import com.vsevolodganin.clicktrack.testutil.TestStringResolver
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import com.vsevolodganin.clicktrack.utils.log.Logger
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.registerInstanceFactory
import io.mockk.slot
import io.mockk.verify
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.junit.Test

class PlayerTest : PlatformTest() {
    private class PlayCall(
        val startingAt: Duration,
        val segments: Sequence<PlaybackSegment>,
        val events: Sequence<PlayerEvent>,
        val soundSourceProvider: SoundSourceProvider,
    )

    private val database = createTestDatabase()
    private val preferences = TestUserPreferences().repository
    private val clickTrackRepository = ClickTrackRepository(database, Json)
    private val openedClickTracks = OpenedClickTracks()
    private val clickSoundsRepository = ClickSoundsRepository(database, Json)
    private val logger = mockk<Logger>(relaxed = true)
    private val calls = MutableStateFlow(emptyList<PlayCall>())
    private val endedCallCount = MutableStateFlow(0)
    private var suspendPlayback = false
    private var reportsStart = true
    private var lastReportProgress: (PlayedPosition) -> Unit = {}
    private val input = MutableStateFlow<Player.Input?>(null)
    private val startingAtSlot = slot<Duration>()
    private val segmentsSlot = slot<Sequence<PlaybackSegment>>()
    private val audioPlayer = mockk<PrimitiveAudioPlayer> {
        registerInstanceFactory<(PlayedPosition) -> Unit> { {} }
        every { playingPosition() } answers { playingPosition.value }
        every { prepare(any()) } just Runs
        every { stop() } just Runs
        coEvery { play(capture(startingAtSlot), capture(segmentsSlot), any(), any(), any()) } coAnswers {
            val reportProgress = arg<(PlayedPosition) -> Unit>(3)
            lastReportProgress = reportProgress
            if (reportsStart) reportProgress(PlayedPosition(startingAtSlot.captured, segmentsSlot.captured.first()))
            calls.value += PlayCall(
                startingAt = startingAtSlot.captured,
                segments = segmentsSlot.captured,
                events = arg(2),
                soundSourceProvider = arg(4),
            )
            try {
                if (suspendPlayback) awaitCancellation()
            } finally {
                endedCallCount.value += 1
            }
        }
    }
    private val playingPosition = MutableStateFlow<Duration?>(null)
    private val latency = MutableStateFlow(Duration.ZERO)
    private val latencyTracker = mockk<LatencyTracker> {
        every { latencyState } returns latency
    }
    private val player = Player(
        playerDispatcher = Dispatchers.Default,
        primitiveAudioPlayer = audioPlayer,
        clickSoundsRepository = clickSoundsRepository,
        playableContentProvider = PlayableContentProvider(clickTrackRepository, openedClickTracks, preferences, TestStringResolver()),
        userSelectedSounds = UserSelectedSounds(preferences, clickSoundsRepository),
        userPreferences = preferences,
        latencyTracker = latencyTracker,
        logger = logger,
    )

    private val clickTrack = ClickTrack(
        name = "Track",
        cues = listOf(Cue(bpm = 60.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Measures(1))),
        loop = false,
    )
    private val threeCues = clickTrack.copy(cues = List(3) { clickTrack.cues.single() })
    private val vampInTheMiddle = threeCues.copy(cues = List(3) { clickTrack.cues.single().copy(isVamp = it == 1) })

    @Test
    fun `given stored click track when playing without progress then it plays from start`() = runTest {
        val id = clickTrackRepository.insert(clickTrack)

        playInput(Player.Input(id, startAtProgress = null, soundsId = null))

        val call = calls.value.single()
        assertEquals(Duration.ZERO, call.startingAt)
        assertEquals(4.seconds, call.segments.first().range.endExclusive)
        assertEquals(5, call.events.count())
    }

    @Test
    fun `given opened click track when its file is closed then playback ends`() = runTest {
        suspendPlayback = true
        openedClickTracks.open(listOf(clickTrack))
        val playback = launch(Dispatchers.Default) {
            player.play(MutableStateFlow(Player.Input(openedClickTracks.items.value.single().id, startAtProgress = null, soundsId = null)))
        }
        calls.awaitValue { it.size == 1 }

        openedClickTracks.close()

        playback.join()
        player.playbackState().awaitValue { it == null }
    }

    @Test
    fun `given no sounds requested when playing then user selected sounds are used`() = runTest {
        val id = clickTrackRepository.insert(clickTrack)

        playInput(Player.Input(id, startAtProgress = null, soundsId = null))

        val provider = calls.value.single().soundSourceProvider
        calls.awaitValue { provider.provide(ClickSoundType.STRONG) == BuiltinClickSounds.BEEP.sounds.strongBeat }
    }

    @Test
    fun `given stored click track when playing from half progress then it starts in the middle`() = runTest {
        val id = clickTrackRepository.insert(clickTrack)

        playInput(Player.Input(id, startAtProgress = 0.5, soundsId = null))

        assertEquals(2.seconds, calls.value.single().startingAt)
    }

    @Test
    fun `given builtin sounds requested when playing then they are provided`() = runTest {
        val id = clickTrackRepository.insert(clickTrack)

        playInput(Player.Input(id, startAtProgress = null, soundsId = ClickSoundsId.Builtin(BuiltinClickSounds.CLAVES)))

        assertEquals(BuiltinClickSounds.CLAVES.sounds.weakBeat, calls.value.single().soundSourceProvider.provide(ClickSoundType.WEAK))
    }

    @Test
    fun `given database sounds requested when playing then they are provided`() = runTest {
        clickSoundsRepository.insert(ClickSounds(ClickSoundSource("strong"), ClickSoundSource("weak")))
        val id = clickTrackRepository.insert(clickTrack)

        playInput(Player.Input(id, startAtProgress = null, soundsId = ClickSoundsId.Database(1)))

        val provider = calls.value.single().soundSourceProvider
        calls.awaitValue { provider.provide(ClickSoundType.STRONG) == ClickSoundSource("strong") }
    }

    @Test
    fun `given non looped click track when playing from the end then nothing is played`() = runTest {
        val id = clickTrackRepository.insert(clickTrack)

        playInput(Player.Input(id, startAtProgress = 1.0, soundsId = null))

        assertEquals(emptyList(), calls.value)
    }

    @Test
    fun `given looped click track when playing from the end then it restarts`() = runTest {
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))

        playInput(Player.Input(id, startAtProgress = 1.0, soundsId = null))

        assertEquals(Duration.ZERO, calls.value.single().startingAt)
    }

    @Test
    fun `given click track without cues when playing then error is logged and nothing is played`() = runTest {
        val id = clickTrackRepository.insert(clickTrack.copy(cues = emptyList()))

        playInput(Player.Input(id, startAtProgress = null, soundsId = null))

        assertEquals(emptyList(), calls.value)
        verify { logger.logError(any(), any()) }
    }

    @Test
    fun `given polyrhythm when playing from beyond the end then it restarts`() = runTest {
        preferences.polyrhythm.value = TwoLayerPolyrhythm(60.bpm, 3, 2)

        playInput(Player.Input(TwoLayerPolyrhythmId, startAtProgress = 1.5, soundsId = null))

        val call = calls.value.single()
        assertEquals(Duration.ZERO, call.startingAt)
        assertEquals(3.seconds, call.segments.first().range.endExclusive)
    }

    @Test
    fun `given polyrhythm when playing then events loop infinitely`() = runTest {
        preferences.polyrhythm.value = TwoLayerPolyrhythm(60.bpm, 3, 2)

        playInput(Player.Input(TwoLayerPolyrhythmId, startAtProgress = null, soundsId = null))

        assertEquals(100, calls.value.single().events.take(100).count())
    }

    @Test
    fun `given polyrhythm when playing from half progress then it starts in the middle`() = runTest {
        preferences.polyrhythm.value = TwoLayerPolyrhythm(60.bpm, 4, 3)

        playInput(Player.Input(TwoLayerPolyrhythmId, startAtProgress = 0.5, soundsId = null))

        assertEquals(2.seconds, calls.value.single().startingAt)
    }

    @Test
    fun `given unplayable polyrhythm when playing then error is logged and nothing is played`() = runTest {
        preferences.polyrhythm.value = TwoLayerPolyrhythm(60.bpm, 0, 2)

        playInput(Player.Input(TwoLayerPolyrhythmId, startAtProgress = null, soundsId = null))

        assertEquals(emptyList(), calls.value)
        verify { logger.logError(any(), any()) }
    }

    @Test
    fun `given click track when it starts playing then playback state reports it`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))

        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.25, soundsId = null)) }

        val state = player.playbackState().awaitValue { it != null }!!
        assertEquals(id, state.id)
        assertEquals(false, state.progress.isPaused)
    }

    @Test
    fun `given playing click track when pausing then playback state is paused`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.25, soundsId = null)) }
        calls.awaitValue { it.size == 1 }

        pause()

        player.playbackState().awaitValue { it?.progress?.isPaused == true }
    }

    @Test
    fun `given paused click track when resuming then playback continues from saved progress`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.25, soundsId = null)) }
        calls.awaitValue { it.size == 1 }
        pause()
        endedCallCount.awaitValue { it == 1 }

        resume()

        calls.awaitValue { it.size == 2 }
        assertTrue(calls.value[1].startingAt >= 1.seconds)
    }

    @Test
    fun `given paused click track when seeking then it stays paused at the new position and resumes from it`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.0, soundsId = null)) }
        calls.awaitValue { it.size == 1 }
        pause()
        endedCallCount.awaitValue { it == 1 }

        input.value = Player.Input(id, startAtProgress = 0.5, soundsId = null, seekCount = 1, isPaused = true)

        player.playbackState().awaitValue { it?.progress?.isPaused == true && it.progress.realPosition == 2.seconds }
        resume()
        calls.awaitValue { it.size == 2 }
        assertEquals(2.seconds, calls.value[1].startingAt)
    }

    @Test
    fun `given playing click track when seeking to the same position again then playback restarts from it`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.5, soundsId = null, seekCount = 1)) }
        calls.awaitValue { it.size == 1 }

        input.update { it?.copy(seekCount = 2) }

        calls.awaitValue { it.size == 2 }
        assertEquals(2.seconds, calls.value[1].startingAt)
    }

    @Test
    fun `given playing click track when playback is cancelled then playback state is cleared`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))
        val job = backgroundScope.launch(Dispatchers.Default) {
            playInput(Player.Input(id, startAtProgress = null, soundsId = null))
        }
        player.playbackState().awaitValue { it != null }

        job.cancel()

        player.playbackState().awaitValue { it == null }
    }

    @Test
    fun `given playing click track when it is edited then playback restarts from current position`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.5, soundsId = null)) }
        calls.awaitValue { it.size == 1 }

        clickTrackRepository.update(id, clickTrack.copy(name = "Renamed", loop = true))

        calls.awaitValue { it.size == 2 }
        assertTrue(calls.value[1].startingAt >= 2.seconds)
    }

    @Test
    fun `given paused click track when it is edited then it stays at the paused position and resumes from it`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.25, soundsId = null)) }
        calls.awaitValue { it.size == 1 }
        pause()
        endedCallCount.awaitValue { it == 1 }
        val pausedAt = player.playbackState().awaitSettledPause()

        waitInRealTime(500.milliseconds)
        clickTrackRepository.update(id, clickTrack.copy(name = "Renamed", loop = true))
        waitInRealTime(200.milliseconds)

        assertEquals(pausedAt, player.playbackState().awaitSettledPause())
        resume()
        calls.awaitValue { it.size == 2 }
        assertEquals(pausedAt, calls.value[1].startingAt)
    }

    @Test
    fun `given paused click track when latency changes then position stays the same`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.25, soundsId = null)) }
        calls.awaitValue { it.size == 1 }
        pause()
        endedCallCount.awaitValue { it == 1 }
        val pausedAt = player.playbackState().awaitSettledPause()

        latency.value = 200.milliseconds

        assertEquals(pausedAt, player.playbackState().awaitSettledPause())
    }

    @Test
    fun `given latency when pausing then playback resumes from the heard position`() = runTest {
        suspendPlayback = true
        latency.value = 500.milliseconds
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.5, soundsId = null)) }
        calls.awaitValue { it.size == 1 }

        pause()

        val pausedAt = player.playbackState().awaitSettledPause()
        assertTrue(pausedAt >= 1.5.seconds)
        endedCallCount.awaitValue { it == 1 }
        resume()
        calls.awaitValue { it.size == 2 }
        assertEquals(pausedAt, calls.value[1].startingAt)
    }

    @Test
    fun `given playing click track when selected sounds change then playback restarts from current position with them`() = runTest {
        suspendPlayback = true
        clickSoundsRepository.insert(ClickSounds(ClickSoundSource("first"), null))
        clickSoundsRepository.insert(ClickSounds(ClickSoundSource("second"), null))
        preferences.selectedSoundsId.value = ClickSoundsId.Database(1)
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.5, soundsId = null)) }
        calls.awaitValue { it.size == 1 }

        preferences.selectedSoundsId.value = ClickSoundsId.Database(2)

        calls.awaitValue { it.size == 2 }
        assertEquals(ClickSoundSource("first"), calls.value[0].soundSourceProvider.provide(ClickSoundType.STRONG))
        assertEquals(ClickSoundSource("second"), calls.value[1].soundSourceProvider.provide(ClickSoundType.STRONG))
        assertTrue(calls.value[1].startingAt >= 2.seconds)
    }

    @Test
    fun `given playing click track when unrelated sounds are added then playback goes on`() = runTest {
        suspendPlayback = true
        clickSoundsRepository.insert(ClickSounds(ClickSoundSource("first"), null))
        preferences.selectedSoundsId.value = ClickSoundsId.Database(1)
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = null, soundsId = null)) }
        calls.awaitValue { it.size == 1 }

        clickSoundsRepository.insert(ClickSounds(ClickSoundSource("second"), null))

        waitInRealTime(200.milliseconds)
        assertEquals(1, calls.value.size)
    }

    @Test
    fun `given playing audio when click track is edited then playback continues from the position being played`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.0, soundsId = null)) }
        calls.awaitValue { it.size == 1 }
        playingPosition.value = 3.seconds

        clickTrackRepository.update(id, clickTrack.copy(cues = clickTrack.cues.map { it.copy(bpm = 120.bpm) }, loop = true))

        calls.awaitValue { it.size == 2 }
        assertEquals(1.5.seconds, calls.value[1].startingAt)
    }

    @Test
    fun `given seek that is not heard yet when pausing then it stays paused at the sought position`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.0, soundsId = null)) }
        calls.awaitValue { it.size == 1 }
        reportsStart = false
        input.value = Player.Input(id, startAtProgress = 0.5, soundsId = null, seekCount = 1)
        calls.awaitValue { it.size == 2 }

        pause()

        val state = player.playbackState().awaitValue { it?.progress?.isPaused == true && it.seekCount == 1 }!!
        assertEquals(2.seconds, state.progress.realPosition)
    }

    @Test
    fun `given paused click track when seeking and resuming at once then only the new position is played and shown`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.0, soundsId = null)) }
        calls.awaitValue { it.size == 1 }
        pause()
        player.playbackState().awaitValue { it?.progress?.isPaused == true }
        val shownWhilePlaying = MutableStateFlow(emptyList<Duration>())
        backgroundScope.launch(Dispatchers.Default) {
            player.playbackState().collect { state ->
                if (state?.progress?.isPaused == false) shownWhilePlaying.value += state.progress.realPosition
            }
        }

        input.value = Player.Input(id, startAtProgress = 0.5, soundsId = null, seekCount = 1)

        calls.awaitValue { it.size == 2 }
        shownWhilePlaying.awaitValue { it.isNotEmpty() }
        waitInRealTime(200.milliseconds)
        assertEquals(2, calls.value.size)
        assertEquals(2.seconds, calls.value[1].startingAt)
        assertTrue(shownWhilePlaying.value.all { it >= 2.seconds })
    }

    @Test
    fun `given output latency when starting then playback is shown at once and waits at the start`() = runTest {
        suspendPlayback = true
        latency.value = 5.seconds
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.5, soundsId = null)) }

        val state = player.playbackState().awaitValue { it != null }!!

        assertEquals(false, state.progress.isPaused)
        assertEquals(2.seconds, state.progress.realPosition)
    }

    @Test
    fun `given section when playing then only its cues repeat`() = runTest {
        val id = clickTrackRepository.insert(threeCues.copy(section = CueSection(1, 2)))

        playInput(Player.Input(id, startAtProgress = null, soundsId = null))

        val call = calls.value.single()
        assertEquals(4.seconds, call.startingAt)
        assertEquals(4.seconds..<12.seconds, call.segments.first().range)
        assertEquals(100, call.events.take(100).count())
    }

    @Test
    fun `given section when playing from the middle of it then it starts there`() = runTest {
        val id = clickTrackRepository.insert(threeCues.copy(section = CueSection(1, 1)))

        playInput(Player.Input(id, startAtProgress = 0.5, soundsId = null))

        val call = calls.value.single()
        assertEquals(6.seconds, call.startingAt)
        assertEquals(listOf(Duration.ZERO, 1.seconds, 1.seconds, 1.seconds), call.events.take(4).map { it.duration }.toList())
    }

    @Test
    fun `given playing click track when choosing section around the position then playback continues from it`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(threeCues)
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.5, soundsId = null)) }
        calls.awaitValue { it.size == 1 }
        playingPosition.value = 6.5.seconds

        clickTrackRepository.update(id, threeCues.copy(section = CueSection(1, 1)))

        calls.awaitValue { it.size == 2 }
        assertEquals(6500, calls.value[1].startingAt.inWholeMilliseconds)
    }

    @Test
    fun `given playing click track when choosing section elsewhere then playback jumps to its start`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(threeCues)
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.5, soundsId = null)) }
        calls.awaitValue { it.size == 1 }
        playingPosition.value = 6.5.seconds

        clickTrackRepository.update(id, threeCues.copy(section = CueSection(2, 2)))

        calls.awaitValue { it.size == 2 }
        assertEquals(8.seconds, calls.value[1].startingAt)
    }

    @Test
    fun `given paused click track when choosing section elsewhere then it is paused at its start`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(threeCues)
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.5, soundsId = null)) }
        calls.awaitValue { it.size == 1 }
        pause()
        endedCallCount.awaitValue { it == 1 }

        clickTrackRepository.update(id, threeCues.copy(section = CueSection(2, 2)))

        val state = player.playbackState().awaitValue { it?.progress?.realPosition == 8.seconds }!!
        assertTrue(state.progress.isPaused)
        assertEquals(1, calls.value.size)
    }

    @Test
    fun `given repeating section when its end is overdue then position does not leave it`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(threeCues.copy(section = CueSection(1, 1)))
        backgroundScope.launch(Dispatchers.Default) {
            playInput(Player.Input(id, startAtProgress = null, soundsId = null))
        }
        calls.awaitValue { it.size == 1 }

        lastReportProgress(PlayedPosition(7.9.seconds, calls.value.single().segments.first()))

        val state = player.playbackState().awaitValue { (it?.progress?.realPosition ?: Duration.ZERO) >= 7.9.seconds }!!
        waitInRealTime(300.milliseconds)
        assertEquals(1, threeCues.cueAt(state.progress.realPosition)?.index)
    }

    @Test
    fun `given repeating section when its end is overdue and click track is edited then playback continues`() = runTest {
        suspendPlayback = true
        val section = threeCues.copy(section = CueSection(1, 1))
        val id = clickTrackRepository.insert(section)
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = null, soundsId = null)) }
        calls.awaitValue { it.size == 1 }
        lastReportProgress(PlayedPosition(7.99.seconds, calls.value.single().segments.first()))
        playingPosition.value = 4.02.seconds
        waitInRealTime(100.milliseconds)

        clickTrackRepository.update(id, section.copy(name = "Renamed"))

        calls.awaitValue { it.size == 2 }
        assertEquals(4020, calls.value[1].startingAt.inWholeMilliseconds)
    }

    @Test
    fun `given section beyond the click track when playing then the whole click track is played`() = runTest {
        val id = clickTrackRepository.insert(threeCues.copy(section = CueSection(5, 6)))

        playInput(Player.Input(id, startAtProgress = null, soundsId = null))

        assertEquals(Duration.ZERO..<12.seconds, calls.value.single().segments.first().range)
    }

    @Test
    fun `given vamp cue when playing then it is held`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(vampInTheMiddle)

        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.5, soundsId = null)) }

        val state = player.playbackState().awaitValue { it?.heldCueIndex != null }!!
        assertEquals(1, state.heldCueIndex)
        assertEquals(
            listOf(Duration.ZERO..<8.seconds, 4.seconds..<8.seconds),
            calls.value.single().segments.take(2).map {
                it.range
            }.toList(),
        )
    }

    @Test
    fun `given vamp that has just started over when pausing before it is heard then it is paused at the start of the vamp`() = runTest {
        suspendPlayback = true
        latency.value = 500.milliseconds
        val id = clickTrackRepository.insert(vampInTheMiddle)
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.5, soundsId = null)) }
        calls.awaitValue { it.size == 1 }
        lastReportProgress(PlayedPosition(4.seconds, calls.value.single().segments.elementAt(1)))

        pause()

        assertEquals(4.seconds, player.playbackState().awaitSettledPause())
    }

    @Test
    fun `given opened click track with a vamp when playing then the vamp is played once`() = runTest {
        suspendPlayback = true
        openedClickTracks.open(listOf(vampInTheMiddle))
        val id = openedClickTracks.items.value.single().id

        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = null, soundsId = null)) }

        calls.awaitValue { it.size == 1 }
        assertEquals(listOf(Duration.ZERO..<12.seconds), calls.value.single().segments.map { it.range }.toList())
    }

    @Test
    fun `given held vamp when continuing then its repetition goes on and the rest follows`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(vampInTheMiddle)
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.5, soundsId = null)) }
        calls.awaitValue { it.size == 1 }
        playingPosition.value = 6.5.seconds

        continuePastVamp()

        calls.awaitValue { it.size == 2 }
        assertEquals(6500, calls.value[1].startingAt.inWholeMilliseconds)
        assertEquals(listOf(Duration.ZERO..<12.seconds), calls.value[1].segments.map { it.range }.toList())
        val state = player.playbackState().awaitValue { it?.continueCount == 1 }!!
        assertNull(state.heldCueIndex)
    }

    @Test
    fun `given vamp that was continued when seeking back to it then it is held again`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(vampInTheMiddle)
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.5, soundsId = null)) }
        calls.awaitValue { it.size == 1 }
        continuePastVamp()
        calls.awaitValue { it.size == 2 }

        input.update { it?.copy(startAtProgress = 0.4, seekCount = 1) }

        calls.awaitValue { it.size == 3 }
        player.playbackState().awaitValue { it?.heldCueIndex == 1 }
    }

    @Test
    fun `given vamp that was continued when pausing and resuming inside it then it stays released`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(vampInTheMiddle)
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.4, soundsId = null)) }
        calls.awaitValue { it.size == 1 }
        continuePastVamp()
        calls.awaitValue { it.size == 2 }
        pause()
        endedCallCount.awaitValue { it == 2 }

        resume()

        calls.awaitValue { it.size == 3 }
        assertNull(calls.value[2].segments.first().heldCueIndex)
    }

    @Test
    fun `given looped click track when it comes back to a continued vamp then an edit does not release it`() = runTest {
        suspendPlayback = true
        val looped = vampInTheMiddle.copy(loop = true)
        val id = clickTrackRepository.insert(looped)
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.4, soundsId = null)) }
        calls.awaitValue { it.size == 1 }
        continuePastVamp()
        calls.awaitValue { it.size == 2 }
        lastReportProgress(PlayedPosition(5.seconds, calls.value[1].segments.elementAt(1)))

        clickTrackRepository.update(id, looped.copy(name = "Renamed"))

        calls.awaitValue { it.size == 3 }
        assertEquals(1, calls.value[2].segments.first().heldCueIndex)
    }

    @Test
    fun `given count in when playing stored click track from start then count in precedes it`() = runTest {
        preferences.countInBars.value = 1
        val id = clickTrackRepository.insert(clickTrack)

        playInput(Player.Input(id, startAtProgress = null, soundsId = null))

        val call = calls.value.single()
        assertEquals((-4).seconds, call.startingAt)
        assertEquals(4.seconds, call.segments.first().range.endExclusive)
        assertEquals(9, call.events.count())
    }

    @Test
    fun `given count in when playing looped click track then it counts in once`() = runTest {
        preferences.countInBars.value = 1
        val id = clickTrackRepository.insert(clickTrack.copy(cues = clickTrack.cues.map { it.copy(bpm = 120.bpm) }, loop = true))

        playInput(Player.Input(id, startAtProgress = 0.0, soundsId = null))

        val call = calls.value.single()
        assertEquals((-2).seconds, call.startingAt)
        assertEquals(100, call.events.take(100).count())
    }

    @Test
    fun `given count in when playing from half progress then there is no count in`() = runTest {
        preferences.countInBars.value = 2
        val id = clickTrackRepository.insert(clickTrack)

        playInput(Player.Input(id, startAtProgress = 0.5, soundsId = null))

        assertEquals(2.seconds, calls.value.single().startingAt)
    }

    @Test
    fun `given count in when playing metronome then there is no count in`() = runTest {
        preferences.countInBars.value = 2

        playInput(Player.Input(ClickTrackId.Builtin.Metronome, startAtProgress = null, soundsId = null))

        assertEquals(Duration.ZERO, calls.value.single().startingAt)
    }

    @Test
    fun `given playing count in when pausing and resuming then it is shown at the start and counts in again`() = runTest {
        suspendPlayback = true
        preferences.countInBars.value = 1
        val id = clickTrackRepository.insert(clickTrack)
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = null, soundsId = null)) }
        calls.awaitValue { it.size == 1 }

        pause()

        assertEquals(Duration.ZERO, player.playbackState().awaitSettledPause())
        resume()
        calls.awaitValue { it.size == 2 }
        assertEquals((-4).seconds, calls.value[1].startingAt)
    }

    @Test
    fun `given playing count in when click track is edited then count in continues`() = runTest {
        suspendPlayback = true
        preferences.countInBars.value = 1
        val id = clickTrackRepository.insert(clickTrack)
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = null, soundsId = null)) }
        calls.awaitValue { it.size == 1 }
        playingPosition.value = (-1).seconds

        clickTrackRepository.update(id, clickTrack.copy(loop = true))

        calls.awaitValue { it.size == 2 }
        assertEquals((-1).seconds, calls.value[1].startingAt)
        assertEquals(
            listOf(ClickSoundType.WEAK, ClickSoundType.STRONG),
            calls.value[1].events.filter { it.duration.isPositive() }.take(2).map { it.soundType }.toList(),
        )
    }

    @Test
    fun `given count in when click track is edited exactly at the start of an iteration then it does not count in again`() = runTest {
        suspendPlayback = true
        preferences.countInBars.value = 1
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = null, soundsId = null)) }
        calls.awaitValue { it.size == 1 }
        playingPosition.value = Duration.ZERO

        clickTrackRepository.update(id, clickTrack.copy(loop = false))

        calls.awaitValue { it.size == 2 }
        assertEquals(Duration.ZERO, calls.value[1].startingAt)
    }

    @Test
    fun `given count in when playing section from the first cue then count in precedes it once`() = runTest {
        preferences.countInBars.value = 1
        val id = clickTrackRepository.insert(threeCues.copy(section = CueSection(0, 1)))

        playInput(Player.Input(id, startAtProgress = null, soundsId = null))

        val call = calls.value.single()
        assertEquals((-4).seconds, call.startingAt)
        assertEquals(Duration.ZERO..<8.seconds, call.segments.first().range)
        assertEquals(100, call.events.take(100).count())
    }

    @Test
    fun `given count in when playing section from a later cue then there is no count in`() = runTest {
        preferences.countInBars.value = 1
        val id = clickTrackRepository.insert(threeCues.copy(section = CueSection(1, 1)))

        playInput(Player.Input(id, startAtProgress = null, soundsId = null))

        assertEquals(4.seconds, calls.value.single().startingAt)
    }

    @Test
    fun `given playing count in when choosing section with the first cue then count in continues`() = runTest {
        suspendPlayback = true
        preferences.countInBars.value = 1
        val id = clickTrackRepository.insert(threeCues)
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = null, soundsId = null)) }
        calls.awaitValue { it.size == 1 }
        playingPosition.value = (-1).seconds

        clickTrackRepository.update(id, threeCues.copy(section = CueSection(0, 0)))

        calls.awaitValue { it.size == 2 }
        assertEquals((-1).seconds, calls.value[1].startingAt)
    }

    @Test
    fun `given playing count in when choosing section with a later cue then playback jumps to it`() = runTest {
        suspendPlayback = true
        preferences.countInBars.value = 1
        val id = clickTrackRepository.insert(threeCues)
        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = null, soundsId = null)) }
        calls.awaitValue { it.size == 1 }
        playingPosition.value = (-1).seconds

        clickTrackRepository.update(id, threeCues.copy(section = CueSection(1, 1)))

        calls.awaitValue { it.size == 2 }
        assertEquals(4.seconds, calls.value[1].startingAt)
    }

    @Test
    fun `given section with gradual tempo when playing then every repetition lasts as long as the cue`() = runTest {
        val gradualCue = threeCues.cues[1].copy(endBpm = 120.bpm)
        val id = clickTrackRepository.insert(
            threeCues.copy(cues = listOf(threeCues.cues[0], gradualCue, threeCues.cues[2]), section = CueSection(1, 1)),
        )

        playInput(Player.Input(id, startAtProgress = null, soundsId = null))

        val call = calls.value.single()
        val cueDuration = call.segments.first().range.endExclusive - call.segments.first().range.start
        val beats = call.events.filter { it.duration.isPositive() }.take(8).map { it.duration }.toList()
        assertTrue(cueDuration < 4.seconds)
        assertTrue((beats.take(4).fold(Duration.ZERO, Duration::plus) - cueDuration).absoluteValue < 1.milliseconds)
        assertEquals(beats.take(4), beats.drop(4))
    }

    @Test
    fun `given count in when the first cue is a vamp then count in precedes it once`() = runTest {
        suspendPlayback = true
        preferences.countInBars.value = 1
        val id = clickTrackRepository.insert(threeCues.copy(cues = List(3) { clickTrack.cues.single().copy(isVamp = it == 0) }))

        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = null, soundsId = null)) }

        val call = calls.awaitValue { it.size == 1 }.single()
        assertEquals((-4).seconds, call.startingAt)
        assertEquals(List(3) { Duration.ZERO..<4.seconds }, call.segments.take(3).map { it.range }.toList())
        assertEquals(8, call.events.take(100).filter { it.duration.isPositive() }.take(8).count { it.duration == 1.seconds })
    }

    @Test
    fun `given looped click track when playing then its position is not limited to one repetition`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))

        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = null, soundsId = null)) }

        val state = player.playbackState().awaitValue { it != null }!!
        assertTrue(state.progress.timeUntil(5.seconds)!!.isFinite())
    }

    @Test
    fun `given held vamp when playing then its beats do not lead into the next cue`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(vampInTheMiddle)

        backgroundScope.launch(Dispatchers.Default) { playInput(Player.Input(id, startAtProgress = 0.5, soundsId = null)) }

        val state = player.playbackState().awaitValue { it?.heldCueIndex != null }!!
        assertTrue(state.progress.timeUntil(7.seconds)!!.isFinite())
        assertEquals(Duration.INFINITE, state.progress.timeUntil(8.seconds))
    }

    private suspend fun playInput(value: Player.Input) {
        input.value = value
        player.play(input.filterNotNull())
    }

    private fun pause() = input.update { it?.copy(isPaused = true) }

    private fun continuePastVamp() = input.update { it?.copy(startAtProgress = null, continueCount = it.continueCount + 1) }

    private fun resume() = input.update { it?.copy(isPaused = false) }

    private suspend fun Flow<PlaybackState?>.awaitSettledPause(): Duration {
        awaitValue { it?.progress?.isPaused == true }
        waitInRealTime(200.milliseconds)
        return first()!!.progress.realPosition
    }

    private suspend fun waitInRealTime(duration: Duration) = withContext(Dispatchers.Default) { delay(duration) }
}
