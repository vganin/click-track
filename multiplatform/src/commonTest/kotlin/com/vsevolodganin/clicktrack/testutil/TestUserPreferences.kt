package com.vsevolodganin.clicktrack.testutil

import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.coroutines.FlowSettings
import com.russhwolf.settings.coroutines.toFlowSettings
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalSettingsApi::class)
class TestUserPreferences(
    initial: Map<String, Any> = emptyMap(),
) {
    val settings: FlowSettings = MapSettings(*initial.toList().toTypedArray()).toFlowSettings(Dispatchers.Default.limitedParallelism(1))
    val repository = UserPreferencesRepository(settings, Json)
}

suspend fun <T> Flow<T>.awaitValue(predicate: (T) -> Boolean): T = withContext(Dispatchers.Default) {
    withTimeout(10.seconds) { first(predicate) }
}
