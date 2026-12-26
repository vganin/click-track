package com.vsevolodganin.clicktrack.sync

import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository.UserPropertyAccess
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.serialization.json.Json

@SingleIn(ApplicationScope::class)
@Inject
class SyncedPreferences(userPreferences: UserPreferencesRepository, private val json: Json) {
    class SyncedPreference<T>(
        val name: String,
        private val property: UserPropertyAccess<T>,
        private val encode: (T) -> String?,
        private val decode: (String) -> T?,
    ) {
        val value: String? get() = encode(property.value)
        val isDefault: Boolean get() = property.value == property.defaultValue
        val changes: Flow<Unit> = property.flow.map {}

        fun set(value: String): Boolean {
            val decoded = try {
                decode(value)
            } catch (_: IllegalArgumentException) {
                null
            } ?: return false
            property.value = decoded
            return true
        }
    }

    val all: List<SyncedPreference<*>> = listOf(
        SyncedPreference("metronome_bpm", userPreferences.metronomeBpm, { it.value.toString() }, { it.toInt().bpm }),
        jsonPreference("metronome_pattern", userPreferences.metronomePattern),
        jsonPreference("metronome_time_signature", userPreferences.metronomeTimeSignature),
        jsonPreference("metronome_beat_accents", userPreferences.metronomeBeatAccents),
        jsonPreference("polyrhythm", userPreferences.polyrhythm),
        jsonPreference("training", userPreferences.trainingState),
        SyncedPreference(
            name = "selected_sounds",
            property = userPreferences.selectedSoundsId,
            encode = { (it as? ClickSoundsId.Builtin)?.value?.storageKey },
            decode = { key -> BuiltinClickSounds.entries.firstOrNull { it.storageKey == key }?.let(ClickSoundsId::Builtin) },
        ),
    )

    val changes: Flow<Unit> = merge(*all.map { it.changes }.toTypedArray())

    private inline fun <reified T : Any> jsonPreference(name: String, property: UserPropertyAccess<T>) = SyncedPreference(
        name = name,
        property = property,
        encode = { json.encodeToString(it) },
        decode = { json.decodeFromString<T>(it) },
    )
}
