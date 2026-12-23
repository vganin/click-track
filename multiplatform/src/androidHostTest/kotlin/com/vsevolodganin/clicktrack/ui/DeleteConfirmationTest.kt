package com.vsevolodganin.clicktrack.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import com.vsevolodganin.clicktrack.list.ClickTrackListState
import com.vsevolodganin.clicktrack.list.ClickTrackListViewModel
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.play.PlayClickTrackState
import com.vsevolodganin.clicktrack.play.PlayClickTrackViewModel
import com.vsevolodganin.clicktrack.testutil.FakeInAppExport
import com.vsevolodganin.clicktrack.ui.screen.ClickTrackListScreenView
import com.vsevolodganin.clicktrack.ui.screen.PlayClickTrackScreenView
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlin.test.Test
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-w400dp-h800dp-xhdpi")
class DeleteConfirmationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val clickTracks = listOf("First", "Second", "Third").mapIndexed { index, name ->
        ClickTrackWithDatabaseId(
            id = ClickTrackId.Database(index.toLong()),
            value = ClickTrack(
                name = name,
                cues = listOf(Cue(bpm = 60.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Beats(4))),
                loop = false,
            ),
        )
    }

    @Test
    fun `given several selected when delete is pressed then it asks with their count and deletes nothing yet`() {
        val viewModel = showList(selectedCount = 2)

        composeRule.onNodeWithContentDescription("Delete selected").performClick()

        composeRule.onNodeWithText("Delete 2 click tracks?").assertIsDisplayed()
        verify(exactly = 0) { viewModel.onSelectionRemove() }
    }

    @Test
    fun `given deletion question when cancelled then nothing is deleted and selection stays`() {
        val viewModel = showList(selectedCount = 1)
        composeRule.onNodeWithContentDescription("Delete selected").performClick()
        composeRule.onNodeWithText("Delete “First”?").assertIsDisplayed()

        composeRule.onNodeWithText("Cancel").performClick()

        composeRule.onNodeWithText("Delete “First”?").assertDoesNotExist()
        composeRule.onNodeWithText("1 selected").assertIsDisplayed()
        verify(exactly = 0) { viewModel.onSelectionRemove() }
        verify(exactly = 0) { viewModel.onSelectionClose() }
    }

    @Test
    fun `given deletion question when confirmed then selection is deleted`() {
        val viewModel = showList(selectedCount = 2)
        composeRule.onNodeWithContentDescription("Delete selected").performClick()

        composeRule.onNodeWithText("Delete").performClick()

        verify(exactly = 1) { viewModel.onSelectionRemove() }
    }

    @Test
    fun `given list when delete is pressed after a swipe then it is deleted without a question`() {
        val viewModel = showList(selectedCount = 0)

        composeRule.onNodeWithText("First").performTouchInput { swipeLeft(startX = centerX, endX = centerX - 300f) }
        val itemCenter = composeRule.onNodeWithText("First").getUnclippedBoundsInRoot().let { (it.top + it.bottom) / 2 }
        composeRule.onRoot().performTouchInput { click(Offset(x = right - 56.dp.toPx(), y = itemCenter.toPx())) }
        composeRule.waitForIdle()

        verify(exactly = 1) { viewModel.onItemRemove(clickTracks.first().id) }
    }

    @Test
    fun `given play screen when delete is chosen in the menu then it asks before deleting`() {
        val viewModel = mockk<PlayClickTrackViewModel>(relaxed = true) {
            every { inAppExport } returns FakeInAppExport()
            every { state } returns MutableStateFlow(PlayClickTrackState(clickTracks.first(), playProgress = null))
        }
        composeRule.setContent { ClickTrackTheme { PlayClickTrackScreenView(viewModel) } }
        composeRule.onNodeWithContentDescription("More").performClick()

        composeRule.onNodeWithText("Delete click track").performClick()

        composeRule.onNodeWithText("Delete “First”?").assertIsDisplayed()
        verify(exactly = 0) { viewModel.onRemoveClick() }
    }

    private fun showList(selectedCount: Int): ClickTrackListViewModel {
        val viewModel = mockk<ClickTrackListViewModel>(relaxed = true) {
            every { state } returns MutableStateFlow(ClickTrackListState(clickTracks))
            every { dock } returns MutableStateFlow(null)
            every { message } returns MutableStateFlow(null)
            every { stackLeadId } returns MutableStateFlow(null)
            every { selectedIds } returns MutableStateFlow(clickTracks.take(selectedCount).map { it.id }.toSet())
        }
        composeRule.setContent { ClickTrackTheme { ClickTrackListScreenView(viewModel) } }
        return viewModel
    }
}
