package com.vsevolodganin.clicktrack.language

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.arkivanov.essenty.lifecycle.LifecycleOwner
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.create
import com.arkivanov.essenty.lifecycle.resume
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import org.junit.After
import org.junit.Test
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@Config(sdk = [32])
class LanguageStoreImplTest : PlatformTest() {
    private val registry = LifecycleRegistry().apply { create() }
    private val lifecycleOwner = object : LifecycleOwner {
        override val lifecycle = registry
    }

    @After
    fun tearDown() {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
    }

    @Test
    fun `given no app locale when creating store then system language is reported`() {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())

        val store = LanguageStoreImpl(lifecycleOwner)

        assertEquals(AppLanguage.SYSTEM, store.appLanguage.value)
    }

    @Test
    fun `given russian app locale when creating store then russian is reported`() {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.create(LOCALE_RU))

        val store = LanguageStoreImpl(lifecycleOwner)

        assertEquals(AppLanguage.RUSSIAN, store.appLanguage.value)
    }

    @Test
    fun `given store when choosing english then english app locale is applied`() {
        val store = LanguageStoreImpl(lifecycleOwner)

        store.appLanguage.value = AppLanguage.ENGLISH

        assertEquals("en", AppCompatDelegate.getApplicationLocales()[0]?.language)
    }

    @Test
    fun `given english chosen when choosing system then app locales are cleared`() {
        val store = LanguageStoreImpl(lifecycleOwner)
        store.appLanguage.value = AppLanguage.ENGLISH

        store.appLanguage.value = AppLanguage.SYSTEM

        assertEquals(true, AppCompatDelegate.getApplicationLocales().isEmpty)
    }

    @Test
    fun `given locale changed outside when lifecycle resumes then store is refreshed`() {
        val store = LanguageStoreImpl(lifecycleOwner)
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.create(LOCALE_RU))

        registry.resume()

        assertEquals(AppLanguage.RUSSIAN, store.appLanguage.value)
    }
}
