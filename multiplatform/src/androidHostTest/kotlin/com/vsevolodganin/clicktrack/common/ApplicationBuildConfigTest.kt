package com.vsevolodganin.clicktrack.common

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.test.core.app.ApplicationProvider
import com.vsevolodganin.clicktrack.multiplatform.AndroidMainBuildConfig
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import kotlin.test.assertEquals
import org.junit.Test

class ApplicationBuildConfigTest : PlatformTest() {
    private val application = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `given generated build config when reading application config then values match`() {
        val config = ApplicationBuildConfig(application)

        val values = listOf(config.versionCode, config.versionName, config.isDebug)

        val isDebuggable = application.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        assertEquals(listOf(AndroidMainBuildConfig.VERSION_CODE, AndroidMainBuildConfig.VERSION_NAME, isDebuggable), values)
    }
}
