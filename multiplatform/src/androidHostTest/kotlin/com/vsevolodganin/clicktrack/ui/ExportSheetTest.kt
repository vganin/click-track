package com.vsevolodganin.clicktrack.ui

import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.vsevolodganin.clicktrack.export.ExportFailureReason
import com.vsevolodganin.clicktrack.export.ExportState
import com.vsevolodganin.clicktrack.play.PlayClickTrackState
import com.vsevolodganin.clicktrack.play.PlayClickTrackViewModel
import com.vsevolodganin.clicktrack.testutil.FakeInAppExport
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_CLICK_TRACK_1
import com.vsevolodganin.clicktrack.ui.screen.PlayClickTrackScreenView
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import io.mockk.every
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-w400dp-h800dp-xhdpi")
class ExportSheetTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val export = FakeInAppExport()
    private val id = PREVIEW_CLICK_TRACK_1.id
    private val clickTrack = PREVIEW_CLICK_TRACK_1.value
    private val viewModel = mockk<PlayClickTrackViewModel>(relaxed = true) {
        every { state } returns MutableStateFlow(PlayClickTrackState(PREVIEW_CLICK_TRACK_1, playProgress = null))
        every { inAppExport } returns export
        every { onExportClick() } answers { export.openSheet(id) }
    }

    @Test
    fun `given export sheet opened from the menu when going back once then it closes`() {
        composeRule.setContent { ClickTrackTheme { PlayClickTrackScreenView(viewModel) } }
        composeRule.onNodeWithContentDescription("More").performClick()
        composeRule.onNodeWithText("Export as audio file").performClick()
        composeRule.onNodeWithText("You can close this. The export will go on.").assertIsDisplayed()

        composeRule.runOnUiThread { (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed() }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("You can close this. The export will go on.").assertDoesNotExist()
        assertNull(export.openedSheet.value)
    }

    @Test
    fun `given sheet of a running export when it finishes then the sheet changes its height gradually`() {
        export.states.value = mapOf(id to ExportState.InProgress(clickTrack, progress = 0.5f))
        export.openedSheet.value = id
        composeRule.setContent { ClickTrackTheme { PlayClickTrackScreenView(viewModel) } }
        val initialTop = topOf("Exporting “${clickTrack.name}”")
        composeRule.mainClock.autoAdvance = false

        export.states.value = mapOf(id to ExportState.Failed(clickTrack, ExportFailureReason.UNKNOWN))
        composeRule.mainClock.advanceTimeBy(150)
        val topDuringChange = topOf("Couldn’t export “${clickTrack.name}”")
        composeRule.mainClock.autoAdvance = true
        val finalTop = topOf("Couldn’t export “${clickTrack.name}”")

        assertTrue(topDuringChange > initialTop && topDuringChange < finalTop, "$initialTop, $topDuringChange, $finalTop")
    }

    @Test
    fun `given export sheet when the export is cancelled then the sheet slides away with its content`() {
        export.states.value = mapOf(id to ExportState.InProgress(clickTrack, progress = 0.5f))
        export.openedSheet.value = id
        composeRule.setContent { ClickTrackTheme { PlayClickTrackScreenView(viewModel) } }
        val initialTop = topOf("50%")
        composeRule.mainClock.autoAdvance = false

        export.states.value = emptyMap()
        export.openedSheet.value = null
        composeRule.mainClock.advanceTimeBy(80)
        val topDuringClosing = topOf("50%")
        composeRule.mainClock.autoAdvance = true

        composeRule.waitForIdle()
        assertTrue(topDuringClosing > initialTop, "$initialTop, $topDuringClosing")
        composeRule.onNodeWithText("50%").assertDoesNotExist()
    }

    private fun topOf(text: String): Float = composeRule.onNodeWithText(text).fetchSemanticsNode().positionOnScreen.y
}
