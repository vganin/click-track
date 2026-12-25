package com.vsevolodganin.clicktrack.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import com.vsevolodganin.clicktrack.ui.screen.MetronomeScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.PlayClickTrackScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.PolyrhythmsScreenPreview
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class FitsScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var textScale by mutableStateOf(1f)

    @Test
    @Config(qualifiers = MEDIUM_PHONE)
    fun `given medium phone when play screen is shown then it fits`() = assertFits(ALL_TEXT_SCALES) { PlayClickTrackScreenPreview() }

    @Test
    @Config(qualifiers = MEDIUM_PHONE)
    fun `given medium phone when metronome is shown then it fits`() = assertFits(ALL_TEXT_SCALES) { MetronomeScreenPreview() }

    @Test
    @Config(qualifiers = MEDIUM_PHONE)
    fun `given medium phone when polyrhythms are shown then they fit`() = assertFits(ALL_TEXT_SCALES) { PolyrhythmsScreenPreview() }

    @Test
    @Config(qualifiers = SHORT_PHONE)
    fun `given short phone when play screen is shown then it fits`() = assertFits(ALL_TEXT_SCALES) { PlayClickTrackScreenPreview() }

    @Test
    @Config(qualifiers = SHORT_PHONE)
    fun `given short phone when metronome is shown then it fits`() = assertFits(ALL_TEXT_SCALES) { MetronomeScreenPreview() }

    @Test
    @Config(qualifiers = SHORT_PHONE)
    fun `given short phone when polyrhythms are shown then they fit`() = assertFits(ALL_TEXT_SCALES) { PolyrhythmsScreenPreview() }

    @Test
    @Config(qualifiers = SMALL_PHONE)
    fun `given small phone when play screen is shown then it fits`() = assertFits(ALL_TEXT_SCALES) { PlayClickTrackScreenPreview() }

    @Test
    @Config(qualifiers = SMALL_PHONE)
    fun `given small phone when metronome is shown then it fits`() = assertFits(ALL_TEXT_SCALES) { MetronomeScreenPreview() }

    @Test
    @Config(qualifiers = SMALL_PHONE)
    fun `given small phone when polyrhythms are shown then they fit`() = assertFits(ALL_TEXT_SCALES) { PolyrhythmsScreenPreview() }

    @Test
    @Config(qualifiers = LANDSCAPE_PHONE)
    fun `given landscape phone when metronome is shown then it fits`() = assertFits(ALL_TEXT_SCALES) { MetronomeScreenPreview() }

    @Test
    @Config(qualifiers = LANDSCAPE_PHONE)
    fun `given landscape phone when polyrhythms are shown then they fit`() = assertFits(ALL_TEXT_SCALES) { PolyrhythmsScreenPreview() }

    private fun assertFits(textScales: List<Float>, content: @Composable () -> Unit) {
        composeRule.setContent {
            val density = Density(density = LocalDensity.current.density, fontScale = textScale)
            CompositionLocalProvider(LocalDensity provides density, content = content)
        }

        val overflows = textScales.associateWith { scale ->
            textScale = scale
            composeRule.waitForIdle()
            composeRule.onAllNodes(isVerticallyScrollable).fetchSemanticsNodes()
                .maxOf { it.config[SemanticsProperties.VerticalScrollAxisRange].maxValue() / it.layoutInfo.density.density }
        }

        assertEquals(textScales.associateWith { 0f }, overflows, "Overflow in dp by text scale")
    }
}

private val isVerticallyScrollable = SemanticsMatcher("scrolls vertically") { node ->
    node.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null
}
private const val MEDIUM_PHONE = "en-w393dp-h759dp-xhdpi"
private const val SHORT_PHONE = "en-w375dp-h647dp-xhdpi"
private const val SMALL_PHONE = "en-w360dp-h592dp-xhdpi"
private const val LANDSCAPE_PHONE = "en-w734dp-h372dp-land-xhdpi"
private val DEFAULT_TEXT = listOf(1f)
private val ALL_TEXT_SCALES = listOf(1f, 1.1f, 1.2f, 1.3f)
