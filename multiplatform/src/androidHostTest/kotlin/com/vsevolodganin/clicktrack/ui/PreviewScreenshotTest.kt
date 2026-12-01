package com.vsevolodganin.clicktrack.ui

import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.vsevolodganin.clicktrack.ui.preview.ScreenshotTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runners.model.Statement
import java.util.Locale
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import sergio.sastre.composable.preview.scanner.android.AndroidComposablePreviewScanner
import sergio.sastre.composable.preview.scanner.android.AndroidPreviewInfo
import sergio.sastre.composable.preview.scanner.android.screenshotid.AndroidPreviewScreenshotIdBuilder
import sergio.sastre.composable.preview.scanner.core.preview.ComposablePreview

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-xhdpi")
class PreviewScreenshotTest(private val preview: ComposablePreview<AndroidPreviewInfo>) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun previews(): List<ComposablePreview<AndroidPreviewInfo>> = AndroidComposablePreviewScanner()
            .scanPackageTrees("com.vsevolodganin.clicktrack")
            .includePrivatePreviews()
            .includeIfAnnotatedWithAnyOf(ScreenshotTest::class.java)
            .getPreviews()
    }

    @get:Rule(order = 0)
    val qualifiersRule = TestRule { base, _ ->
        object : Statement() {
            override fun evaluate() {
                val info = preview.previewInfo
                val isNight = info.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
                RuntimeEnvironment.setQualifiers(if (isNight) "+night" else "+notnight")
                val defaultLocale = Locale.getDefault()
                if (info.locale.isNotEmpty()) {
                    RuntimeEnvironment.setQualifiers("+${info.locale}")
                    Locale.setDefault(Locale.forLanguageTag(info.locale))
                }
                DEVICE_SPEC.find(info.device)?.destructured?.let { (width, height) ->
                    RuntimeEnvironment.setQualifiers("+w${width}dp-h${height}dp")
                }
                try {
                    base.evaluate()
                } finally {
                    Locale.setDefault(defaultLocale)
                }
            }
        }
    }

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `given preview when rendering then it matches reference screenshot`() {
        composeRule.mainClock.autoAdvance = false

        composeRule.setContent { preview() }
        composeRule.mainClock.advanceTimeBy(ANIMATION_TIME_MILLIS)

        composeRule.onRoot().captureRoboImage(
            "src/androidHostTest/screenshots/previews/${AndroidPreviewScreenshotIdBuilder(preview).build()}.png",
        )
    }
}

private const val ANIMATION_TIME_MILLIS = 1_000L
private val DEVICE_SPEC = Regex("width=(\\d+)dp,height=(\\d+)dp")
