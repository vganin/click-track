package com.vsevolodganin.clicktrack.testutil

import android.app.Application
import android.content.pm.ApplicationInfo
import com.vsevolodganin.clicktrack.common.ApplicationBuildConfig
import io.mockk.every
import io.mockk.mockk

actual fun createTestApplicationBuildConfig(): ApplicationBuildConfig =
    ApplicationBuildConfig(mockk<Application> { every { applicationInfo } returns mockk<ApplicationInfo>() })
