package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.model.lastPosition
import com.vsevolodganin.clicktrack.model.rangeOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext

class CurrentCueIndexTest {
    private val clickTrack = ClickTrack(
        name = "Track",
        cues = List(3) { Cue(bpm = 60.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Time(200.milliseconds)) },
        loop = false,
    )

    @Test
    fun `given nothing playing when observing current cue then it is the first one`() = runTest {
        val progress = flowOf(null)

        val indices = clickTrack.currentCueIndex(progress).toList()

        assertEquals(listOf(0), indices)
    }

    @Test
    fun `given paused playback when observing current cue then it does not move on`() = runTest {
        val progress = flowOf(PlayProgress(250.milliseconds, isPaused = true))

        val indices = clickTrack.currentCueIndex(progress).toList()

        assertEquals(listOf(1), indices)
    }

    @Test
    fun `given playing track when observing current cue then every cue is reported in turn`() = runTest {
        val progress = flowOf(PlayProgress(Duration.ZERO))

        val indices = withContext(Dispatchers.Default) { clickTrack.currentCueIndex(progress).take(3).toList() }

        assertEquals(listOf(0, 1, 2), indices)
    }

    @Test
    fun `given position past the end when observing current cue then it is the last one`() = runTest {
        val progress = flowOf(PlayProgress(10.seconds))

        val indices = clickTrack.currentCueIndex(progress).toList()

        assertEquals(listOf(2), indices)
    }

    @Test
    fun `given progress limited to the first cue when its time is over then the next cue is not reported`() = runTest {
        val limit = clickTrack.rangeOf(CueSection(0, 0)).lastPosition
        val progress = flowOf(PlayProgress(position = limit * 2, notAfter = limit))

        val index = clickTrack.currentCueIndex(progress).first()

        assertEquals(0, index)
    }
}
