package com.vsevolodganin.clicktrack.player

import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

@OptIn(UnstableApi::class)
class MediaSessionButtonsTest : PlatformTest() {
    private val polyrhythm = TwoLayerPolyrhythm(bpm = 80.bpm, layer1 = 3, layer2 = 4)

    @Test
    fun `given tempo actions when player is shown then they are on both sides of pause`() = runTest {
        val content = polyrhythmNotificationContent(polyrhythm, isPaused = false)

        val buttons = content.mediaButtons(showsPlayer = true)

        assertEquals(listOf("Slower by 5", "Faster by 5", "Stop"), buttons.map { it.displayName.toString() })
        assertEquals(
            listOf(CommandButton.SLOT_BACK, CommandButton.SLOT_FORWARD, CommandButton.SLOT_OVERFLOW),
            buttons.map { it.slots[0] },
        )
    }

    @Test
    fun `given tempo actions when player is hidden then only stop is offered`() = runTest {
        val content = polyrhythmNotificationContent(polyrhythm, isPaused = false)

        val buttons = content.mediaButtons(showsPlayer = false)

        assertEquals(listOf(Player.COMMAND_STOP), buttons.map { it.playerCommand })
    }
}
