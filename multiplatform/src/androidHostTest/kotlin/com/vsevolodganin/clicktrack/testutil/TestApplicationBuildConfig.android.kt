package com.vsevolodganin.clicktrack.testutil

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.vsevolodganin.clicktrack.common.ApplicationBuildConfig

actual fun createTestApplicationBuildConfig(): ApplicationBuildConfig =
    ApplicationBuildConfig(ApplicationProvider.getApplicationContext<Application>())
