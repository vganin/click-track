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

    fun insert(clickSounds: ClickSounds): ClickSoundsId.Database {
        return database.sqlClickSoundsQueries.transactionWithResult {
            database.sqlClickSoundsQueries.insert(serializedValue = clickSounds.serializeToString())
            ClickSoundsId.Database(database.sqlClickSoundsQueries.lastInsertedId().executeAsOne())
        }
    }

    fun restore(data: UserClickSounds) {
        database.sqlClickSoundsQueries.insertWithId(
            id = data.id.value,
            serializedValue = data.value.serializeToString(),
        )
    }

    fun update(id: ClickSoundsId.Database, clickSounds: ClickSounds) {
        database.sqlClickSoundsQueries.update(
            id = id.value,
            serializedValue = clickSounds.serializeToString(),
        )
    }

    fun update(id: ClickSoundsId.Database, transform: (ClickSounds) -> ClickSounds) {
        database.sqlClickSoundsQueries.transaction {
            val current = database.sqlClickSoundsQueries.getById(id.value).executeAsOneOrNull()?.toCommon() ?: return@transaction
            update(id, transform(current.value))
        }
    }

    fun updateFile(id: ClickSoundsId.Database, type: ClickSoundType, uri: String) {
        update(id) { sounds ->
            val previous = sounds.beatByType(type)
            val source = previous?.copy(uri = uri) ?: ClickSoundSource(uri)
            val updated = sounds.withBeat(type, source)
            if (type == ClickSoundType.STRONG && sounds.isWeakBeatSameAsStrong) {
                updated.copy(weakBeat = sounds.weakBeat?.copy(uri = uri))
            } else {
                updated
            }
        }
    }

    fun getByIdNow(id: ClickSoundsId.Database): UserClickSounds? {
        return database.sqlClickSoundsQueries.getById(id.value).executeAsOneOrNull()?.toCommon()
    }

    fun update(data: UserClickSounds) = update(data.id, data.value)

    fun remove(id: ClickSoundsId.Database) {
        database.sqlClickSoundsQueries.removeById(id.value)
    }

    private fun StorageClickSounds.toCommon() = UserClickSounds(
        id = ClickSoundsId.Database(id),
        value = serializedValue.deserializeToClickSounds(),
    )

    private fun ClickSounds.serializeToString(): String = json.encodeToString(this)

    private fun String.deserializeToClickSounds(): ClickSounds = json.decodeFromString(this)
}
