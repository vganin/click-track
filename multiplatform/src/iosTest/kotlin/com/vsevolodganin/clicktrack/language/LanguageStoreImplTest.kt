package com.vsevolodganin.clicktrack.language

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import platform.Foundation.NSUserDefaults

class LanguageStoreImplTest {
    private val userDefaults = NSUserDefaults.standardUserDefaults

    @AfterTest
    fun tearDown() {
        userDefaults.removeObjectForKey("AppleLanguages")
    }

    @Test
    fun `given store when choosing english then english is written to app languages`() {
        val store = LanguageStoreImpl()

        store.appLanguage.value = AppLanguage.ENGLISH

        assertEquals(listOf("en"), userDefaults.stringArrayForKey("AppleLanguages"))
    }

    @Test
    fun `given store when choosing russian then russian is written to app languages`() {
        val store = LanguageStoreImpl()

        store.appLanguage.value = AppLanguage.RUSSIAN

        assertEquals(listOf("ru"), userDefaults.stringArrayForKey("AppleLanguages"))
    }

    @Test
    fun `given russian chosen when choosing system then app override is removed`() {
        val store = LanguageStoreImpl()
        store.appLanguage.value = AppLanguage.RUSSIAN

        store.appLanguage.value = AppLanguage.SYSTEM

        assertNotEquals(listOf("ru"), userDefaults.stringArrayForKey("AppleLanguages"))
    }
}
