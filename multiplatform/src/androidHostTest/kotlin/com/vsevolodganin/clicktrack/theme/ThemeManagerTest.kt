package com.vsevolodganin.clicktrack.theme

import androidx.appcompat.app.AppCompatDelegate
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitOnMainLooper
import kotlin.test.assertEquals
import org.junit.Test

class ThemeManagerTest : PlatformTest() {
    private val preferences = TestUserPreferences().repository
    private val themeManager = ThemeManager(preferences)

    @Test
    fun `given stored dark theme when starting then night mode is enabled`() {
        preferences.theme.value = Theme.DARK

        themeManager.start()

        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, AppCompatDelegate.getDefaultNightMode())
    }

    @Test
    fun `given started manager when switching theme then night mode follows`() {
        themeManager.start()
        val expected = mapOf(
            Theme.LIGHT to AppCompatDelegate.MODE_NIGHT_NO,
            Theme.AUTO to AppCompatDelegate.MODE_NIGHT_AUTO_BATTERY,
            Theme.SYSTEM to AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
        )

        val applied = expected.keys.associateWith { theme ->
            preferences.theme.value = theme
            awaitOnMainLooper { AppCompatDelegate.getDefaultNightMode() == expected.getValue(theme) }
            AppCompatDelegate.getDefaultNightMode()
        }

        assertEquals(expected, applied)
    }
}
