package com.vsevolodganin.clicktrack.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.ui.piece.SubdivisionSheet
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import kotlin.test.Test
import kotlin.test.assertNotEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-w411dp-h800dp-xhdpi")
class SubdivisionSheetTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var isOpened by mutableStateOf(false)
    private var pattern by mutableStateOf(NotePattern.STRAIGHT_X1)

    @Test
    fun `given closed subdivision sheet when opening it then its title is shown`() {
        setContent()

        isOpened = true

        composeRule.onNodeWithText("Subdivision").assertExists()
    }

    @Test
    fun `given opened subdivision sheet when choosing a subdivision then it is applied and the sheet closes`() {
        setContent()
        isOpened = true

        composeRule.onAllNodes(hasClickAction() and hasAnyAncestor(isDialog())).onLast().performSemanticsAction(SemanticsActions.OnClick)

        composeRule.onNodeWithText("Subdivision").assertDoesNotExist()
        assertNotEquals(NotePattern.STRAIGHT_X1, pattern)
    }

    private fun setContent() = composeRule.setContent {
        ClickTrackTheme {
            SubdivisionSheet(
                isOpened = isOpened,
                pattern = pattern,
                timeSignature = TimeSignature(4, 4),
                onPatternChange = { pattern = it },
                onDismiss = { isOpened = false },
            )
        }
    }
}
