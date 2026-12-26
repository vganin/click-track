package com.vsevolodganin.clicktrack.wear.ui

import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.vsevolodganin.clicktrack.wear.WearMode
import com.vsevolodganin.clicktrack.wear.wearApplication
import kotlin.test.Test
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

    @get:Rule
    val compose = createComposeRule()

    init {
        shadowOf(application.packageManager).addActivityIfNotPresent(ComponentName(application, ComponentActivity::class.java))
    }

    @Test
    fun `given the metronome when the tempo changes then the screen shows it`() {
        compose.setContent { WearApp(metronome, isAmbient = false, onTogglePlay = {}) }
        compose.onNodeWithContentDescription("120 BPM").assertIsDisplayed()

        compose.onNodeWithContentDescription("Increase tempo").performClick()

        compose.onNodeWithContentDescription("121 BPM").assertIsDisplayed()
    }

    @Test
    fun `given the metronome when it starts playing then the button stops it`() {
        compose.setContent { WearApp(metronome, isAmbient = false, onTogglePlay = { metronome.playing.value = WearMode.METRONOME }) }

        compose.onNodeWithContentDescription("Play").performClick()

        compose.onNodeWithContentDescription("Stop").assertIsDisplayed()
    }

    @Test
    fun `given a playing polyrhythm when the app opens then its screen is shown and edits the chosen value`() {
        metronome.playing.value = WearMode.POLYRHYTHM
        compose.setContent { WearApp(metronome, isAmbient = false, onTogglePlay = {}) }

        compose.onNodeWithContentDescription("Outer ring, 3").performClick()
        compose.onNodeWithContentDescription("Increase").performClick()

        compose.onNodeWithContentDescription("Outer ring, 4").assertIsDisplayed()
    }
}
