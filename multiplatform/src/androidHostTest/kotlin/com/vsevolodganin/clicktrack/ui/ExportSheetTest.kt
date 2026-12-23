package com.vsevolodganin.clicktrack.ui

import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
}
