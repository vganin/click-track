package com.vsevolodganin.clicktrack.wear.ui

import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.wear.WearMode
import com.vsevolodganin.clicktrack.wear.positionIn
import com.vsevolodganin.clicktrack.wear.wearApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w192dp-h192dp-round-watch-xhdpi")
class WearAppTest {
    private val application = RuntimeEnvironment.getApplication()
    private val metronome = application.wearApplication.component.metronome
    private val editor = application.wearApplication.component.clickTrackEditor
    private val training = application.wearApplication.component.training

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    init {
        shadowOf(application.packageManager).addActivityIfNotPresent(ComponentName(application, ComponentActivity::class.java))
    }

    @Test
    fun `given the metronome when the tempo changes then the screen shows it`() {
        compose.setContent { WearApp(metronome, editor, training, isAmbient = false, onTogglePlay = {}) }
        compose.onNodeWithContentDescription("120 BPM").assertIsDisplayed()

        compose.onNodeWithContentDescription("Increase tempo").performClick()

        compose.onNodeWithContentDescription("121 BPM").assertIsDisplayed()
    }

    @Test
    fun `given the metronome when it starts playing then the button stops it`() {
        compose.setContent {
            WearApp(metronome, editor, training, isAmbient = false, onTogglePlay = { metronome.playing.value = WearMode.Metronome })
        }

        compose.onNodeWithContentDescription("Play").performClick()

        compose.onNodeWithContentDescription("Stop").assertIsDisplayed()
    }

    @Test
    fun `given the menu when the watch dims and wakes up then the menu is still open`() {
        var isAmbient by mutableStateOf(false)
        compose.setContent { WearApp(metronome, editor, training, isAmbient = isAmbient, onTogglePlay = {}) }
        compose.onNodeWithContentDescription("Menu").performClick()

        isAmbient = true
        compose.waitForIdle()
        isAmbient = false

        compose.onNodeWithText("Menu").assertIsDisplayed()
    }

    @Test
    fun `given a playing polyrhythm when the app opens then its screen is shown and edits the chosen value`() {
        metronome.playing.value = WearMode.Polyrhythm
        compose.setContent { WearApp(metronome, editor, training, isAmbient = false, onTogglePlay = {}) }

        compose.onNodeWithContentDescription("Outer ring, 3").performClick()
        compose.onNodeWithContentDescription("Increase").performClick()

        compose.onNodeWithContentDescription("Outer ring, 4").assertIsDisplayed()
    }

    @Test
    fun `given a click track when the next cue is chosen then playback starts from it`() {
        val clickTrack = ClickTrack(name = "Test song", cues = listOf(DefaultCue, DefaultCue.copy(bpm = 90.bpm)), loop = false)
        val id = application.wearApplication.component.clickTrackRepository.insert(clickTrack)
        metronome.playing.value = WearMode.ClickTrack(id)
        compose.setContent { WearApp(metronome, editor, training, isAmbient = false, onTogglePlay = {}) }
        awaitDescription("120 BPM")

        compose.onNodeWithContentDescription("Next cue").performClick()

        compose.onNodeWithContentDescription("90 BPM").assertIsDisplayed()
        compose.onNodeWithContentDescription("Next cue").assertIsNotEnabled()
        assertEquals(1, metronome.clickTrackStart.value?.cueIndex)
    }

    @Test
    fun `given a playing click track when it is paused then its position is kept`() {
        val clickTrack = ClickTrack(name = "Paused song", cues = List(2) { DefaultCue }, loop = false)
        val id = application.wearApplication.component.clickTrackRepository.insert(clickTrack)
        val position = clickTrack.durationInTime * 0.75
        metronome.playback.value = PlaybackState(id, PlayProgress(position, isPaused = true), duration = clickTrack.durationInTime)

        metronome.keepPosition(id, clickTrack)

        val start = metronome.clickTrackStart.value
        assertEquals(1, start?.cueIndex)
        assertEquals(position.inWholeMilliseconds, start.positionIn(clickTrack).inWholeMilliseconds)
    }

    @Test
    fun `given a click track with a cue chosen during playback when it is paused at once then the chosen cue is kept`() {
        val clickTrack = ClickTrack(name = "Sought song", cues = List(2) { DefaultCue }, loop = false)
        val id = application.wearApplication.component.clickTrackRepository.insert(clickTrack)
        metronome.playback.value = PlaybackState(id, PlayProgress(Duration.ZERO, isPaused = true), duration = clickTrack.durationInTime)
        metronome.startAtCue(id, cueIndex = 1)

        metronome.keepPosition(id, clickTrack)

        assertEquals(1, metronome.clickTrackStart.value?.cueIndex)
    }

    @Test
    fun `given a click track when its cue is edited then the change is stored`() {
        val repository = application.wearApplication.component.clickTrackRepository
        val id = repository.insert(ClickTrack(name = "Edited song", cues = listOf(DefaultCue), loop = false))
        metronome.playing.value = WearMode.ClickTrack(id)
        compose.setContent { WearApp(metronome, editor, training, isAmbient = false, onTogglePlay = {}) }
        awaitDescription("120 BPM")
        metronome.playing.value = null
        awaitDescription("Edit")

        compose.onNodeWithContentDescription("Edit").performClick()
        compose.onNodeWithText("Cue 1").performClick()
        compose.onNodeWithText("Tempo").performClick()
        compose.onNodeWithContentDescription("Increase").performClick()

        compose.waitUntil(5_000) { compose.onAllNodesWithText("121").fetchSemanticsNodes().isNotEmpty() }
        val cue = runBlocking { repository.getById(id).first() }?.value?.cues?.single()
        assertEquals(DefaultCue.copy(bpm = 121.bpm), cue)
    }

    @Test
    fun `given the menu when a subdivision is chosen then the metronome uses it`() {
        compose.setContent { WearApp(metronome, editor, training, isAmbient = false, onTogglePlay = {}) }

        compose.onNodeWithContentDescription("Menu").performClick()
        clickInList("Subdivision")
        compose.onNodeWithContentDescription("2 per beat").performClick()

        assertEquals(NotePattern.STRAIGHT_X2, application.wearApplication.component.userPreferences.metronomePattern.value)
    }

    @Test
    fun `given the training screen when its click track is created then the click track opens`() {
        compose.setContent { WearApp(metronome, editor, training, isAmbient = false, onTogglePlay = {}) }

        compose.onNodeWithContentDescription("Menu").performClick()
        clickInList("Training")
        clickInList("Start at")
        compose.onNodeWithContentDescription("Increase").performClick()
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        clickInList("Create click track")

        awaitDescription("121 BPM")
        compose.onNodeWithContentDescription("Next cue").performClick()
        compose.onNodeWithContentDescription("126 BPM").assertIsDisplayed()
    }

    private fun clickInList(text: String) {
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))
        compose.onNodeWithText(text).performClick()
    }

    private fun awaitDescription(text: String) = compose.waitUntil(5_000) {
        compose.onAllNodesWithContentDescription(text).fetchSemanticsNodes().isNotEmpty()
    }
}
