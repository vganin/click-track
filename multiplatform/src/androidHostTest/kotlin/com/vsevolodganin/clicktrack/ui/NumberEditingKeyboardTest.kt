package com.vsevolodganin.clicktrack.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vsevolodganin.clicktrack.ui.screen.EditCuePreview
import com.vsevolodganin.clicktrack.ui.screen.PolyrhythmsScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.TrainingScreenPreview
import kotlin.test.Test
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-w411dp-h800dp-xhdpi")
class NumberEditingKeyboardTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var visibleHeight by mutableStateOf(FULL_HEIGHT)

    @Test
    fun `given cue length is being typed when keyboard covers it then whole length row stays visible`() {
        setContent { EditCuePreview() }
        startTypingLastNumber()

        showKeyboard(leavingHeight = 280.dp)

        assertVisible("Cancel", composeRule.onNodeWithContentDescription("Cancel").getUnclippedBoundsInRoot().bottom, 280.dp)
        assertVisible("Bars", composeRule.onNodeWithText("Bars").getUnclippedBoundsInRoot().bottom, 280.dp)
    }

    @Test
    fun `given training step length is being typed when keyboard covers it then its unit choice stays visible`() {
        setContent { TrainingScreenPreview() }
        startTypingNumber(index = 2)

        showKeyboard(leavingHeight = 480.dp)

        val createButtonTop = composeRule.onNodeWithText("Create click track").getUnclippedBoundsInRoot().top
        assertVisible("Bars", composeRule.onNodeWithText("Bars").getUnclippedBoundsInRoot().bottom, createButtonTop)
    }

    @Test
    fun `given polyrhythm tempo is being typed when keyboard covers it then its buttons stay visible`() {
        setContent { PolyrhythmsScreenPreview() }
        startTypingLastNumber()

        showKeyboard(leavingHeight = 400.dp)

        assertVisible("Cancel", composeRule.onNodeWithContentDescription("Cancel").getUnclippedBoundsInRoot().bottom, 400.dp)
    }

    private fun setContent(content: @Composable () -> Unit) = composeRule.setContent {
        Box(modifier = Modifier.height(visibleHeight)) { content() }
    }

    private fun startTypingLastNumber() = startTypingNumber(composeRule.onAllNodes(isNumberField).fetchSemanticsNodes().lastIndex)

    private fun startTypingNumber(index: Int) {
        composeRule.onAllNodes(isNumberField)[index].performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
    }

    private fun showKeyboard(leavingHeight: Dp) {
        repeat(KEYBOARD_FRAMES) { frame ->
            visibleHeight = FULL_HEIGHT - (FULL_HEIGHT - leavingHeight) * ((frame + 1f) / KEYBOARD_FRAMES)
            composeRule.waitForIdle()
        }
    }

    private fun assertVisible(name: String, bottom: Dp, visibleBottom: Dp) =
        assertTrue(bottom <= visibleBottom, "$name ends at $bottom, but only $visibleBottom is visible")
}

private val isNumberField = SemanticsMatcher("is a number that can be typed") { node ->
    node.config.getOrNull(SemanticsActions.OnClick)?.label in setOf("Edit tempo", "Type a number")
}
private val FULL_HEIGHT = 800.dp
private const val KEYBOARD_FRAMES = 10
