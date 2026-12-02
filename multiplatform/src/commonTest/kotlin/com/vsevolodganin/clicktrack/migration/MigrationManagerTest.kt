package com.vsevolodganin.clicktrack.migration

import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.createTestApplicationBuildConfig
import kotlin.test.Test
import kotlin.test.assertEquals

class MigrationManagerTest : PlatformTest() {
    private val buildConfig = createTestApplicationBuildConfig()
    private val migrations = mutableListOf<Pair<Int, Int>>()
    private val canMigrate = object : CanMigrate {
        override fun migrate(fromVersion: Int, toVersion: Int) {
            migrations += fromVersion to toVersion
        }
    }

    @Test
    fun `given fresh install when trying to migrate then migrations run from no version`() {
        val preferences = TestUserPreferences().repository

        MigrationManager(preferences, setOf(canMigrate), buildConfig).tryMigrate()

        assertEquals(listOf(UserPreferencesRepository.Const.NO_APP_VERSION_CODE to buildConfig.versionCode), migrations)
    }

    @Test
    fun `given fresh install when trying to migrate then current version is stored`() {
        val preferences = TestUserPreferences().repository

        MigrationManager(preferences, setOf(canMigrate), buildConfig).tryMigrate()

        assertEquals(buildConfig.versionCode, preferences.appVersionCode.value)
    }

    @Test
    fun `given current version stored when trying to migrate then migrations are skipped`() {
        val preferences = TestUserPreferences(mapOf("app_version_code" to buildConfig.versionCode)).repository

        MigrationManager(preferences, setOf(canMigrate), buildConfig).tryMigrate()

        assertEquals(emptyList(), migrations)
    }
}
