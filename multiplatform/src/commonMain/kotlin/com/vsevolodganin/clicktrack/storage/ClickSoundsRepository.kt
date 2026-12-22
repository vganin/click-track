package com.vsevolodganin.clicktrack.storage

import app.cash.sqldelight.coroutines.asFlow
import com.vsevolodganin.clicktrack.Database
import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.model.ClickSoundSource
import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.model.ClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.UserClickSounds
import com.vsevolodganin.clicktrack.storage.ClickSounds as StorageClickSounds
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

@SingleIn(ApplicationScope::class)
@Inject
class ClickSoundsRepository(
    private val database: Database,
    private val json: Json,
) {
    fun getAll(): Flow<List<UserClickSounds>> {
        return database.sqlClickSoundsQueries.getAll().asFlow()
            .map { it.executeAsList().map { elem -> elem.toCommon() } }
    }

    fun getById(id: ClickSoundsId.Database): Flow<UserClickSounds?> {
        return database.sqlClickSoundsQueries.getById(id.value).asFlow()
            .map { it.executeAsOneOrNull()?.toCommon() }
    }

    fun insert(clickSounds: ClickSounds) {
        database.sqlClickSoundsQueries.insert(
            serializedValue = json.encodeToString(clickSounds),
        )
    }

    fun update(id: ClickSoundsId.Database, clickSounds: ClickSounds) {
        database.sqlClickSoundsQueries.update(
            id = id.value,
            serializedValue = clickSounds.serializeToString(),
        )
    }

    fun update(id: ClickSoundsId.Database, type: ClickSoundType, source: ClickSoundSource) {
        database.sqlClickSoundsQueries.transaction {
            val current = database.sqlClickSoundsQueries.getById(id.value).executeAsOneOrNull()?.toCommon() ?: return@transaction
            val updated = when (type) {
                ClickSoundType.STRONG -> current.copy(value = current.value.copy(strongBeat = source))
                ClickSoundType.WEAK -> current.copy(value = current.value.copy(weakBeat = source))
            }
            update(updated)
        }
    }

    fun update(data: UserClickSounds) = update(data.id, data.value)

    fun remove(ids: Collection<ClickSoundsId.Database>): List<UserClickSounds> {
        return database.sqlClickSoundsQueries.run {
            transactionWithResult {
                ids.mapNotNull { id ->
                    val clickSounds = getById(id.value).executeAsOneOrNull()
                    removeById(id.value)
                    clickSounds?.toCommon()
                }
            }
        }
    }

    fun restore(clickSounds: List<UserClickSounds>) {
        database.sqlClickSoundsQueries.run {
            transaction {
                for (sounds in clickSounds) {
                    restore(id = sounds.id.value, serializedValue = sounds.value.serializeToString())
                }
            }
        }
    }

    private fun StorageClickSounds.toCommon() = UserClickSounds(
        id = ClickSoundsId.Database(id),
        value = serializedValue.deserializeToClickSounds(),
    )

    private fun ClickSounds.serializeToString(): String = json.encodeToString(this)

    private fun String.deserializeToClickSounds(): ClickSounds = json.decodeFromString(this)
}
