package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.share.OpenedClickTracks
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.TestStringResolver
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class NowPlayingContentProviderTest {
    private val repository = ClickTrackRepository(createTestDatabase(), Json)
    private val provider = NowPlayingContentProvider(
        PlayableContentProvider(repository, OpenedClickTracks(), TestUserPreferences().repository, TestStringResolver()),
    )

    private val clickTrack = ClickTrack(
        name = "Song",
        cues = listOf(
            Cue(name = "Verse", bpm = 120.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Time(10.seconds)),
            Cue(name = "Bridge", bpm = 90.bpm, timeSignature = TimeSignature(3, 4), duration = CueDuration.Time(20.seconds)),
        ),
        loop = false,
    )

    private suspend fun content(track: ClickTrack, position: Duration): NowPlayingContent {
        val id = repository.insert(track)
        val playback = flowOf(PlaybackState(id, PlayProgress(position, isPaused = true)))
        return assertNotNull(provider.content(id, isPaused = true, playback).first())
    }

    @Test
    fun `given position in the first cue when providing content then the cue and the next one are described`() = runTest {
        val position = 4.seconds

        val content = content(clickTrack, position)

        val track = assertNotNull(content.track)
        assertEquals("Song", content.title)
        assertEquals("Verse", track.cueName)
        assertEquals(6.seconds, track.cueRemaining)
        assertEquals(30.seconds, track.duration)
        assertEquals(true, track.nextLabel.contains("Bridge") && track.nextLabel.contains("90"))
    }

    @Test
    fun `given position in the last cue when providing content then no next cue is offered`() = runTest {
        val position = 15.seconds

        val content = content(clickTrack, position)

        assertEquals(1, content.track?.cueIndex)
        assertEquals(false, content.track?.hasNextCue)
        assertEquals(90, content.artwork.bpm.value)
    }

    @Test
    fun `given looped track in the last cue when providing content then the first cue is next`() = runTest {
        val looped = clickTrack.copy(loop = true)

        val content = content(looped, position = 15.seconds)

        assertEquals(true, content.track?.hasNextCue)
        assertEquals(true, content.track?.nextLabel?.contains("Verse"))
    }

    @Test
    fun `given count in when it ends then content is provided again from the start of the track`() = runTest {
        val id = repository.insert(clickTrack)
        val playback = flowOf(PlaybackState(id, PlayProgress((-1).seconds)))

        val contents = provider.content(id, isPaused = false, playback).filterNotNull().distinctUntilChanged().take(2).toList()

        val remaining = contents.map { assertNotNull(it.track?.cueRemaining) }
        assertEquals(listOf(Duration.ZERO, Duration.ZERO), contents.map { assertNotNull(it.track).position })
        assertTrue(remaining.first() > 10.seconds)
        assertTrue(remaining.last() <= remaining.first())
    }

    @Test
    fun `given polyrhythm when providing content then there is no track`() = runTest {
        val id = TwoLayerPolyrhythmId

        val content = assertNotNull(provider.content(id, isPaused = false, flowOf(null)).first())

        assertNull(content.track)
        assertNull(content.artwork.strip)
    }

    @Test
    fun `given sound test when providing content then there is none`() = runTest {
        val id = ClickTrackId.Builtin.ClickSoundsTest(ClickSoundsId.Database(1))

        val content = provider.content(id, isPaused = false, flowOf(null)).first()

        assertNull(content)
    }

    @Test
    fun `given track content when making activity state then it has the cue and its remaining time`() = runTest {
        val content = content(clickTrack, position = 4.seconds)

        val state = content.toActivityState()

        val track = assertNotNull(state.track)
        assertEquals("Verse", state.title)
        assertEquals(6.0, track.cueRemainingSeconds)
    }

    @Test
    fun `given gradual tempo change when making activity state then strip has the end and both heights of each cue`() = runTest {
        val gradual = clickTrack.copy(cues = listOf(clickTrack.cues[0], clickTrack.cues[1].copy(endBpm = 120.bpm)))
        val content = content(gradual, position = 4.seconds)

        val state = content.toActivityState()

        assertEquals(listOf(333, 1000, 1000, 1000, 400, 1000), assertNotNull(state.track).strip)
    }

    @Test
    fun `given track content when making activity state then it names the track and offers its cues`() = runTest {
        val content = content(clickTrack, position = 4.seconds)

        val state = content.toActivityState()

        assertEquals("Song", state.trackName)
        assertEquals(
            listOf(PlayingNowAction.PREVIOUS_CUE, PlayingNowAction.RESUME, PlayingNowAction.NEXT_CUE, PlayingNowAction.STOP),
            state.buttons.map { it.action },
        )
    }

    @Test
    fun `given cue named like its track when making activity state then the name is shown once`() = runTest {
        val content = content(clickTrack.copy(name = "Verse"), position = 4.seconds)

        val state = content.toActivityState()

        assertEquals("Verse", state.title)
        assertNull(state.trackName)
    }

    @Test
    fun `given polyrhythm when making activity state then its tempo can be changed`() = runTest {
        val content = assertNotNull(provider.content(TwoLayerPolyrhythmId, isPaused = false, flowOf(null)).first())

        val state = content.toActivityState()

        assertNull(state.trackName)
        assertEquals(
            listOf(PlayingNowAction.SLOWER, PlayingNowAction.PAUSE, PlayingNowAction.FASTER, PlayingNowAction.STOP),
            state.buttons.map { it.action },
        )
    }

    @Test
    fun `given repeated cue when providing content then the same cue is next`() = runTest {
        val content = content(clickTrack.copy(section = CueSection(1, 1)), position = 15.seconds)

        assertEquals(true, content.track?.hasNextCue)
        assertEquals(true, content.track?.nextLabel?.contains("Bridge"))
    }

    @Test
    fun `given held vamp when providing content then nothing is counted down to the next cue`() = runTest {
        val id = repository.insert(clickTrack)
        val playback = flowOf(PlaybackState(id, PlayProgress(4.seconds), heldCueIndex = 0))

        val content = assertNotNull(provider.content(id, isPaused = false, playback).first())

        assertNull(content.track?.cueRemaining)
        assertNull(content.toActivityState().track?.cueRemainingSeconds)
        assertEquals(true, content.track?.nextLabel?.contains("Bridge"))
        assertEquals(true, content.track?.nextLabel != content(clickTrack, position = 4.seconds).track?.nextLabel)
    }

    @Test
    fun `given vamp further ahead when providing content then the current cue is still counted down`() = runTest {
        val id = repository.insert(clickTrack)
        val playback = flowOf(PlaybackState(id, PlayProgress(4.seconds), heldCueIndex = 1))

        val content = assertNotNull(provider.content(id, isPaused = false, playback).first())

        assertNotNull(content.track?.cueRemaining)
    }
}
