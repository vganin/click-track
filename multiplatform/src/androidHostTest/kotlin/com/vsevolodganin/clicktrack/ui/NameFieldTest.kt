package com.vsevolodganin.clicktrack.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextStyle
import com.vsevolodganin.clicktrack.ui.piece.NameField
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NameFieldTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var name by mutableStateOf("Coda")

    @Test
    fun `given name field when text with line break is entered then it becomes space`() {
        composeRule.setContent { NameField(name = name, onNameChange = { name = it }, textStyle = TextStyle.Default) }

        composeRule.onNode(hasSetTextAction()).performTextReplacement("Second verse\nno drums")

        assertEquals("Second verse no drums", name)
    }
}
