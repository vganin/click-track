package com.vsevolodganin.clicktrack.testutil

import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import org.junit.Rule

abstract class ComposeTest : PlatformTest() {
    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    fun clickables(): SemanticsNodeInteractionCollection = composeRule.onAllNodes(hasClickAction(), useUnmergedTree = true)

    fun clickEach(): Int {
        val count = clickables().fetchSemanticsNodes().size
        repeat(count) { index ->
            if (index < clickables().fetchSemanticsNodes().size) clickables()[index].performClick()
        }
        return count
    }
}
