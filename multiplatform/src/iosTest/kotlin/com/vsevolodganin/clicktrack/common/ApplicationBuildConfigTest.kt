package com.vsevolodganin.clicktrack.common

import kotlin.experimental.ExperimentalNativeApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalNativeApi::class)
class ApplicationBuildConfigTest {
    @Test
    fun `given test binary when reading build config then values come from bundle and binary`() {
        val config = ApplicationBuildConfig()

        val versionCode = config.versionCode

        assertTrue(versionCode >= 0)
        assertEquals(Platform.isDebugBinary, config.isDebug)
    }
}
