package com.vsevolodganin.clicktrack.theme

import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSProcessInfo
import platform.Foundation.lowPowerModeEnabled
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIViewController

@OptIn(ExperimentalCoroutinesApi::class)
class ThemeManagerTest {
    private val preferences = TestUserPreferences().repository
    private val viewController = UIViewController()

    private fun styleFor(theme: Theme) = runTest {
        preferences.theme.value = theme
        backgroundScope.launch { ThemeManager(preferences).applyTo(viewController) }

        runCurrent()

        return@runTest
    }.let { viewController.overrideUserInterfaceStyle }

    @Test
    fun `given light theme when applying then light style is forced`() {
        val theme = Theme.LIGHT

        val style = styleFor(theme)

        assertEquals(UIUserInterfaceStyle.UIUserInterfaceStyleLight, style)
    }

    @Test
    fun `given dark theme when applying then dark style is forced`() {
        val theme = Theme.DARK

        val style = styleFor(theme)

        assertEquals(UIUserInterfaceStyle.UIUserInterfaceStyleDark, style)
    }

    @Test
    fun `given system theme when applying then style is not overridden`() {
        val theme = Theme.SYSTEM

        val style = styleFor(theme)

        assertEquals(UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified, style)
    }

    @Test
    fun `given auto theme when applying then style follows low power mode`() {
        val expected = if (NSProcessInfo.processInfo.lowPowerModeEnabled) {
            UIUserInterfaceStyle.UIUserInterfaceStyleDark
        } else {
            UIUserInterfaceStyle.UIUserInterfaceStyleLight
        }

        val style = styleFor(Theme.AUTO)

        assertEquals(expected, style)
    }
}
