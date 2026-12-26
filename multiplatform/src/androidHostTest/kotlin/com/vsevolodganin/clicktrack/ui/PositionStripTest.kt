package com.vsevolodganin.clicktrack.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.play.PlayClickTrackState
import com.vsevolodganin.clicktrack.play.PlayClickTrackViewModel
import com.vsevolodganin.clicktrack.testutil.FakeInAppExport
import com.vsevolodganin.clicktrack.ui.screen.PlayClickTrackScreenView
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-w400dp-h800dp-xhdpi")
class PositionStripTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val clickTrack = ClickTrack(
        name = "",
        cues = listOf(40, 4, 56).map { Cue(bpm = 60.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Beats(it)) },
        loop = false,
    )
    private val seek = slot<Duration>()

    @Test
    fun `given finger lands near cue start when tapped then it goes to cue start`() {
        setContent()

        touchStrip { tapAt(0.37f) }

        assertEquals(40.seconds, seek.captured)
    }

    @Test
    fun `given finger lands away from cue start when tapped then it goes to the exact spot`() {
        setContent()

        touchStrip { tapAt(0.2f) }

        assertEquals(20, seek.captured.inWholeSeconds)
    }

    @Test
    fun `given short cue when its middle is tapped then it goes to the exact spot`() {
        setContent()

        touchStrip { tapAt(0.4205f) }

        assertEquals(42, seek.captured.inWholeSeconds)
    }

    @Test
    fun `given finger lands on cue start when dragged away then it leaves cue start`() {
        setContent()

        touchStrip {
            down(at(0.37f))
            moveTo(at(0.2f))
            up()
        }

        assertEquals(20, seek.captured.inWholeSeconds)
    }

    @Test
    fun `given section when tapped before it then it goes to the section start`() {
        setContent(section = CueSection(1, 2))

        touchStrip { tapAt(0.2f) }

        assertEquals(40.seconds, seek.captured)
    }

    @Test
    fun `given playback when seeking to the last bar of a cue then next bar is announced before the player confirms`() {
        setContent(playProgress = PlayProgress(position = Duration.ZERO), pendingSeek = 38.seconds)

        composeRule.mainClock.advanceTimeBy(100)

        composeRule.onNodeWithText("Next bar").assertExists()
    }

    private fun setContent(playProgress: PlayProgress? = null, pendingSeek: Duration? = null, section: CueSection? = null) {
        val viewModel = mockk<PlayClickTrackViewModel>(relaxed = true) {
            every { inAppExport } returns FakeInAppExport()
            every { state } returns MutableStateFlow(
                PlayClickTrackState(
                    ClickTrackWithDatabaseId(ClickTrackId.Database(1), clickTrack),
                    playProgress = playProgress,
                    pendingSeek = pendingSeek,
                    section = section,
                ),
            )
            every { onSeek(capture(seek)) } just Runs
        }
        composeRule.mainClock.autoAdvance = playProgress == null
        composeRule.setContent { ClickTrackTheme { PlayClickTrackScreenView(viewModel) } }
    }

    private fun touchStrip(gesture: TouchInjectionScope.() -> Unit) {
        composeRule.onNodeWithContentDescription("Position in the click track").performTouchInput(gesture)
        composeRule.waitForIdle()
    }

    private fun TouchInjectionScope.tapAt(fraction: Float) {
        down(at(fraction))
        up()
    }

    private fun TouchInjectionScope.at(fraction: Float) = Offset(width * fraction, centerY)
}
