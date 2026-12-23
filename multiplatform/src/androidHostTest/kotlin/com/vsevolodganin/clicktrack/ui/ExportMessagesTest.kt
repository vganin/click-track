package com.vsevolodganin.clicktrack.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.vsevolodganin.clicktrack.export.ExportFailureReason
import com.vsevolodganin.clicktrack.export.ExportMessage
import com.vsevolodganin.clicktrack.export.ExportState
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.testutil.FakeInAppExport
import com.vsevolodganin.clicktrack.ui.piece.ExportMessages
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-w400dp-h800dp-xhdpi")
class ExportMessagesTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val inAppExport = FakeInAppExport()
    private val id = ClickTrackId.Database(1)
    private val clickTrack = ClickTrack("Track", emptyList(), loop = false)

    private fun show(message: ExportMessage) {
        inAppExport.messageChannel.trySend(message)
        composeRule.setContent { ClickTrackTheme { ExportMessages(inAppExport) } }
    }

    @Test
    fun `given finished export when its message is shown then the file can be shared`() {
        show(ExportMessage.Result(id, ExportState.Finished(clickTrack, fileSize = "1 MB", isListening = false)))
        composeRule.onNodeWithText("“Track” exported").assertIsDisplayed()

        composeRule.onNodeWithText("Share").performClick()

        composeRule.runOnIdle { assertEquals(listOf(id), inAppExport.shared) }
    }

    @Test
    fun `given failed export when its message is shown then export can be started again`() {
        show(ExportMessage.Result(id, ExportState.Failed(clickTrack, ExportFailureReason.UNKNOWN)))
        composeRule.onNodeWithText("Couldn’t export “Track”").assertIsDisplayed()

        composeRule.onNodeWithText("Try again").performClick()

        composeRule.runOnIdle { assertEquals(listOf(id), inAppExport.started) }
    }

    @Test
    fun `given folder that cannot be opened when the message is shown then it tells where the exports are`() {
        val message = ExportMessage.FolderNotOpened("Music/ClickTrack")

        show(message)

        composeRule.onNodeWithText("Couldn’t open the folder. Your exports are in Music/ClickTrack.").assertIsDisplayed()
    }
}
