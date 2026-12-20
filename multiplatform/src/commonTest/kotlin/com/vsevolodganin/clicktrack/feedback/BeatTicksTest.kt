package com.vsevolodganin.clicktrack.feedback

import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.player.PlayerEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class BeatTicksTest {
    private val events = sequenceOf(
        PlayerEvent(500.milliseconds, ClickSoundType.STRONG),
        PlayerEvent(500.milliseconds, null),
        PlayerEvent(500.milliseconds, ClickSoundType.WEAK),
    )

    @Test
    fun `given events with a rest when building ticks then only sounding events tick`() {
        val ticks = events.beatTicks()

        assertEquals(listOf(BeatTick(0.seconds, isStrong = true), BeatTick(1.seconds, isStrong = false)), ticks.toList())
    }

    @Test
    fun `given negative start when building ticks then ticks are shifted`() {
        val ticks = events.beatTicks(startsAt = (-1).seconds)

        assertEquals(listOf((-1).seconds, 0.seconds), ticks.map { it.at }.toList())
    }

    @Test
    fun `given position between ticks when taking upcoming ticks then passed ticks are skipped`() {
        val ticks = events.beatTicks()

        val upcoming = ticks.upcoming(400.milliseconds)

        assertEquals(listOf(1.seconds), upcoming.map { it.at }.toList())
    }

    @Test
    fun `given position just after a tick when taking upcoming ticks then that tick is kept`() {
        val ticks = events.beatTicks()

        val upcoming = ticks.upcoming(1.seconds + 5.milliseconds)

        assertEquals(listOf(1.seconds), upcoming.map { it.at }.toList())
    }
}
