package com.vsevolodganin.clicktrack.utils.settings

import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.coroutines.FlowSettings
import com.russhwolf.settings.coroutines.toFlowSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

@OptIn(ExperimentalSettingsApi::class)
class PreferenceKeyTest {
    private val settings: FlowSettings = MapSettings().toFlowSettings(Dispatchers.Unconfined)

    private val keys = listOf(
        PreferenceKey.Boolean("boolean") to true,
        PreferenceKey.Int("int") to 42,
        PreferenceKey.Long("long") to 42L,
        PreferenceKey.String("string") to "value",
    )

    @Test
    fun `given empty settings when reading keys then values are missing`() = runTest {
        val readKeys = keys.map { (key, _) -> key }

        val values = readKeys.map { it.get(settings) to it.flow(settings).first() }

        assertEquals(List(keys.size) { null to null }, values)
    }

    @Test
    fun `given empty settings when putting values then they are readable`() = runTest {
        val entries = keys

        entries.forEach { (key, value) -> key.putAny(value) }

        entries.forEach { (key, value) ->
            assertEquals(value, key.get(settings))
            assertEquals(value, key.flow(settings).first())
        }
    }

    @Test
    fun `given stored values when putting null then keys are removed`() = runTest {
        keys.forEach { (key, value) -> key.putAny(value) }

        keys.forEach { (key, _) -> key.putAny(null) }

        keys.forEach { (key, _) ->
            assertNull(key.get(settings))
            assertFalse(settings.hasKey(key.name))
        }
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun PreferenceKey<*>.putAny(value: Any?) = (this as PreferenceKey<Any>).put(settings, value)
}
