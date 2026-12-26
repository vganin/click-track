package com.vsevolodganin.clicktrack.wear.ui

import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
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
        compose.setContent { WearApp(metronome, isAmbient = false, onTogglePlay = { metronome.isPlaying.value = true }) }

        compose.onNodeWithContentDescription("Play").performClick()

        compose.onNodeWithContentDescription("Stop").assertIsDisplayed()
    }
}
