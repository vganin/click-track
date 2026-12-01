package com.vsevolodganin.clicktrack.ui.piece

import com.vsevolodganin.clicktrack.model.NotePattern
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.performClick
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.testutil.ComposeTest
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SubdivisionsChooserTest : ComposeTest() {
    private val chosen = mutableListOf<NotePattern>()

    private fun setChooser(noteValue: Int, alwaysExpanded: Boolean) {
        composeRule.setContent {
            ClickTrackTheme {
                SubdivisionsChooser(
                    pattern = NotePattern.STRAIGHT_X1,
                    timeSignature = TimeSignature(4, noteValue),
                    onSubdivisionChoose = { chosen += it },
                    alwaysExpanded = alwaysExpanded,
                )
            }
        }
    }

    @Test
    fun `given whole note expanded chooser when clicking each option then each choice is reported`() = checkAllOptions(1)

    @Test
    fun `given half note expanded chooser when clicking each option then each choice is reported`() = checkAllOptions(2)

    @Test
    fun `given quarter note expanded chooser when clicking each option then each choice is reported`() = checkAllOptions(4)

    @Test
    fun `given eighth note expanded chooser when clicking each option then each choice is reported`() = checkAllOptions(8)

    @Test
    fun `given sixteenth note expanded chooser when clicking each option then each choice is reported`() = checkAllOptions(16)

    @Test
    fun `given thirty second note chooser when clicking each option then each choice is reported`() = checkAllOptions(32)

    @Test
    fun `given collapsed chooser when clicking chevron then more options are shown`() {
        setChooser(noteValue = 4, alwaysExpanded = false)
        val collapsedCount = clickables().fetchSemanticsNodes().size

        clickables()[collapsedCount - 1].performClickSafely()

        assertTrue(clickables().fetchSemanticsNodes().size > collapsedCount)
    }

    @Test
    fun `given non positive note value when rendering chooser then it fails`() {
        val result = runCatching { setChooser(noteValue = 0, alwaysExpanded = true) }

        assertTrue(result.isFailure)
    }

    private fun checkAllOptions(noteValue: Int) {
        setChooser(noteValue, alwaysExpanded = true)

        val clicked = clickEach()

        assertEquals(clicked, chosen.size)
        assertTrue(chosen.isNotEmpty())
    }

    private fun SemanticsNodeInteraction.performClickSafely() {
        performClick()
        composeRule.waitForIdle()
    }
}
