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
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.primitiveaudio.PrimitiveAudioPlayer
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
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.registerInstanceFactory
import io.mockk.slot
import io.mockk.verify
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Test

class PlayerTest : PlatformTest() {
    private class PlayCall(
        val startingAt: Duration,
        val singleIterationDuration: Duration,
        val events: Sequence<PlayerEvent>,
        val soundSourceProvider: SoundSourceProvider,
    )

    private val database = createTestDatabase()
    private val preferences = TestUserPreferences().repository
    private val clickTrackRepository = ClickTrackRepository(database, Json)
    private val clickSoundsRepository = ClickSoundsRepository(database, Json)
    private val logger = mockk<Logger>(relaxed = true)
    private val calls = MutableStateFlow(emptyList<PlayCall>())
    private val endedCallCount = MutableStateFlow(0)
    private var suspendPlayback = false
    private val startingAtSlot = slot<Duration>()
    private val iterationSlot = slot<Duration>()
    private val audioPlayer = mockk<PrimitiveAudioPlayer> {
        registerInstanceFactory<(Duration) -> Unit> { {} }
        coEvery { play(capture(startingAtSlot), capture(iterationSlot), any(), any(), any()) } coAnswers {
            val reportProgress = arg<(Duration) -> Unit>(3)
            reportProgress(startingAtSlot.captured)
            calls.value += PlayCall(
                startingAt = startingAtSlot.captured,
                singleIterationDuration = iterationSlot.captured,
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
    private val latencyTracker = mockk<LatencyTracker> {
        every { latencyState } returns MutableStateFlow(Duration.ZERO)
    }
    private val player = Player(
        playerDispatcher = Dispatchers.Default,
        primitiveAudioPlayer = audioPlayer,
        clickSoundsRepository = clickSoundsRepository,
        playableContentProvider = PlayableContentProvider(clickTrackRepository, preferences, TestStringResolver()),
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

    @Test
    fun `given stored click track when playing without progress then it plays from start`() = runTest {
        val id = clickTrackRepository.insert(clickTrack)

        player.play(flowOf(Player.Input(id, startAtProgress = null, soundsId = null)))

        val call = calls.value.single()
        assertEquals(Duration.ZERO, call.startingAt)
        assertEquals(4.seconds, call.singleIterationDuration)
        assertEquals(5, call.events.count())
    }

    @Test
    fun `given no sounds requested when playing then user selected sounds are used`() = runTest {
        val id = clickTrackRepository.insert(clickTrack)

        player.play(flowOf(Player.Input(id, startAtProgress = null, soundsId = null)))

        val provider = calls.value.single().soundSourceProvider
        calls.awaitValue { provider.provide(ClickSoundType.STRONG) == BuiltinClickSounds.BEEP.sounds.strongBeat }
    }

    @Test
    fun `given stored click track when playing from half progress then it starts in the middle`() = runTest {
        val id = clickTrackRepository.insert(clickTrack)

        player.play(flowOf(Player.Input(id, startAtProgress = 0.5, soundsId = null)))

        assertEquals(2.seconds, calls.value.single().startingAt)
    }

    @Test
    fun `given builtin sounds requested when playing then they are provided`() = runTest {
        val id = clickTrackRepository.insert(clickTrack)

        player.play(flowOf(Player.Input(id, startAtProgress = null, soundsId = ClickSoundsId.Builtin(BuiltinClickSounds.CLAVES))))

        assertEquals(BuiltinClickSounds.CLAVES.sounds.weakBeat, calls.value.single().soundSourceProvider.provide(ClickSoundType.WEAK))
    }

    @Test
    fun `given database sounds requested when playing then they are provided`() = runTest {
        clickSoundsRepository.insert(ClickSounds(ClickSoundSource("strong"), ClickSoundSource("weak")))
        val id = clickTrackRepository.insert(clickTrack)

        player.play(flowOf(Player.Input(id, startAtProgress = null, soundsId = ClickSoundsId.Database(1))))

        val provider = calls.value.single().soundSourceProvider
        calls.awaitValue { provider.provide(ClickSoundType.STRONG) == ClickSoundSource("strong") }
    }

    @Test
    fun `given non looped click track when playing from the end then nothing is played`() = runTest {
        val id = clickTrackRepository.insert(clickTrack)

        player.play(flowOf(Player.Input(id, startAtProgress = 1.0, soundsId = null)))

        assertEquals(emptyList(), calls.value)
    }

    @Test
    fun `given looped click track when playing from the end then it restarts`() = runTest {
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))

        player.play(flowOf(Player.Input(id, startAtProgress = 1.0, soundsId = null)))

        assertEquals(Duration.ZERO, calls.value.single().startingAt)
    }

    @Test
    fun `given click track without cues when playing then error is logged and nothing is played`() = runTest {
        val id = clickTrackRepository.insert(clickTrack.copy(cues = emptyList()))

        player.play(flowOf(Player.Input(id, startAtProgress = null, soundsId = null)))

        assertEquals(emptyList(), calls.value)
        verify { logger.logError(any(), any()) }
    }

    @Test
    fun `given polyrhythm when playing from beyond the end then it restarts`() = runTest {
        preferences.polyrhythm.value = TwoLayerPolyrhythm(60.bpm, 3, 2)

        player.play(flowOf(Player.Input(TwoLayerPolyrhythmId, startAtProgress = 1.5, soundsId = null)))

        val call = calls.value.single()
        assertEquals(Duration.ZERO, call.startingAt)
        assertEquals(3.seconds, call.singleIterationDuration)
    }

    @Test
    fun `given polyrhythm when playing then events loop infinitely`() = runTest {
        preferences.polyrhythm.value = TwoLayerPolyrhythm(60.bpm, 3, 2)

        player.play(flowOf(Player.Input(TwoLayerPolyrhythmId, startAtProgress = null, soundsId = null)))

        assertEquals(100, calls.value.single().events.take(100).count())
    }

    @Test
    fun `given polyrhythm when playing from half progress then it starts in the middle`() = runTest {
        preferences.polyrhythm.value = TwoLayerPolyrhythm(60.bpm, 4, 3)

        player.play(flowOf(Player.Input(TwoLayerPolyrhythmId, startAtProgress = 0.5, soundsId = null)))

        assertEquals(2.seconds, calls.value.single().startingAt)
    }

    @Test
    fun `given unplayable polyrhythm when playing then error is logged and nothing is played`() = runTest {
        preferences.polyrhythm.value = TwoLayerPolyrhythm(60.bpm, 0, 2)

        player.play(flowOf(Player.Input(TwoLayerPolyrhythmId, startAtProgress = null, soundsId = null)))

        assertEquals(emptyList(), calls.value)
        verify { logger.logError(any(), any()) }
    }

    @Test
    fun `given click track when it starts playing then playback state reports it`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))

        backgroundScope.launch(Dispatchers.Default) { player.play(flowOf(Player.Input(id, startAtProgress = 0.25, soundsId = null))) }

        val state = player.playbackState().awaitValue { it != null }!!
        assertEquals(id, state.id)
        assertEquals(false, state.progress.isPaused)
    }

    @Test
    fun `given playing click track when pausing then playback state is paused`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))
        backgroundScope.launch(Dispatchers.Default) { player.play(flowOf(Player.Input(id, startAtProgress = 0.25, soundsId = null))) }
        calls.awaitValue { it.size == 1 }

        player.pause()

        player.playbackState().awaitValue { it?.progress?.isPaused == true }
    }

    @Test
    fun `given paused click track when resuming then playback continues from saved progress`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))
        backgroundScope.launch(Dispatchers.Default) { player.play(flowOf(Player.Input(id, startAtProgress = 0.25, soundsId = null))) }
        calls.awaitValue { it.size == 1 }
        player.pause()
        endedCallCount.awaitValue { it == 1 }

        player.resume()

        calls.awaitValue { it.size == 2 }
        assertTrue(calls.value[1].startingAt >= 1.seconds)
    }

    @Test
    fun `given playing click track when playback is cancelled then playback state is cleared`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))
        val job = backgroundScope.launch(Dispatchers.Default) {
            player.play(flowOf(Player.Input(id, startAtProgress = null, soundsId = null)))
        }
        player.playbackState().awaitValue { it != null }

        job.cancel()

        player.playbackState().awaitValue { it == null }
    }

    @Test
    fun `given playing click track when it is edited then playback restarts from current position`() = runTest {
        suspendPlayback = true
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))
        backgroundScope.launch(Dispatchers.Default) { player.play(flowOf(Player.Input(id, startAtProgress = 0.5, soundsId = null))) }
        calls.awaitValue { it.size == 1 }

        clickTrackRepository.update(id, clickTrack.copy(name = "Renamed", loop = true))

        calls.awaitValue { it.size == 2 }
        assertTrue(calls.value[1].startingAt >= 2.seconds)
    }

    @Test
    fun `given count in enabled when playing click track from start then one measure at first cue tempo plays first`() = runTest {
        preferences.countIn.value = true
        val id = clickTrackRepository.insert(
            clickTrack.copy(cues = listOf(Cue(bpm = 120.bpm, timeSignature = TimeSignature(3, 4), duration = CueDuration.Measures(2)))),
        )

        player.play(flowOf(Player.Input(id, startAtProgress = null, soundsId = null)))

        val (countIn, track) = calls.value
        assertEquals(Duration.ZERO, countIn.startingAt)
        assertEquals(1.5.seconds, countIn.singleIterationDuration)
        assertEquals(4, countIn.events.count())
        assertEquals(Duration.ZERO, track.startingAt)
        assertEquals(3.seconds, track.singleIterationDuration)
    }

    @Test
    fun `given count in disabled when playing click track from start then only the track plays`() = runTest {
        preferences.countIn.value = false
        val id = clickTrackRepository.insert(clickTrack)

        player.play(flowOf(Player.Input(id, startAtProgress = null, soundsId = null)))

        assertEquals(4.seconds, calls.value.single().singleIterationDuration)
    }

    @Test
    fun `given count in enabled when playing click track from the middle then there is no count in`() = runTest {
        preferences.countIn.value = true
        val id = clickTrackRepository.insert(clickTrack)

        player.play(flowOf(Player.Input(id, startAtProgress = 0.5, soundsId = null)))

        assertEquals(2.seconds, calls.value.single().startingAt)
    }

    @Test
    fun `given count in enabled when playing looped click track then count in plays only once`() = runTest {
        preferences.countIn.value = true
        val id = clickTrackRepository.insert(clickTrack.copy(loop = true))

        player.play(flowOf(Player.Input(id, startAtProgress = null, soundsId = null)))

        assertEquals(2, calls.value.size)
        assertEquals(100, calls.value[1].events.take(100).count())
    }

    @Test
    fun `given count in enabled when playing builtin metronome then there is no count in`() = runTest {
        preferences.countIn.value = true

        player.play(flowOf(Player.Input(ClickTrackId.Builtin.Metronome, startAtProgress = null, soundsId = null)))

        assertEquals(1, calls.value.size)
    }

    @Test
    fun `given count in enabled when counting in then playback position is negative`() = runTest {
        preferences.countIn.value = true
        suspendPlayback = true
        val id = clickTrackRepository.insert(clickTrack)

        backgroundScope.launch(Dispatchers.Default) { player.play(flowOf(Player.Input(id, startAtProgress = null, soundsId = null))) }

        val state = player.playbackState().awaitValue { it != null }!!
        assertTrue(state.progress.realPosition < Duration.ZERO)
        assertEquals(1, calls.value.size)
    }

    @Test
    fun `given count in enabled when pausing during count in then resuming counts in again`() = runTest {
        preferences.countIn.value = true
        suspendPlayback = true
        val id = clickTrackRepository.insert(clickTrack)
        backgroundScope.launch(Dispatchers.Default) { player.play(flowOf(Player.Input(id, startAtProgress = null, soundsId = null))) }
        calls.awaitValue { it.size == 1 }
        player.pause()
        endedCallCount.awaitValue { it == 1 }

        player.resume()

        calls.awaitValue { it.size == 2 }
        assertEquals(calls.value[0].singleIterationDuration, calls.value[1].singleIterationDuration)
        assertEquals(Duration.ZERO, calls.value[1].startingAt)
    }
}
