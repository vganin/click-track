package com.vsevolodganin.clicktrack.common

import com.vsevolodganin.clicktrack.multiplatform.AndroidMainBuildConfig
import org.junit.Test
import kotlin.test.assertEquals

class ApplicationBuildConfigTest {
    @Test
    fun `given generated build config when reading application config then values match`() {
        val config = ApplicationBuildConfig()

        val values = listOf(config.versionCode, config.versionName, config.isDebug)

        assertEquals(listOf(AndroidMainBuildConfig.VERSION_CODE, AndroidMainBuildConfig.VERSION_NAME, AndroidMainBuildConfig.DEBUG), values)
    }
}
