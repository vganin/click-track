package com.vsevolodganin.clicktrack.storage

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.vsevolodganin.clicktrack.Database
import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.migration.CanMigrate
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.premade.PreMadeClickTracks
import com.vsevolodganin.clicktrack.storage.ClickTrack as StorageClickTrack
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

class RemovedClickTrack internal constructor(internal val row: StorageClickTrack) {
    val name: String get() = row.name
}

@SingleIn(ApplicationScope::class)
@Inject
class ClickTrackRepository(
    private val database: Database,
    private val json: Json,
) : CanMigrate {
    override fun migrate(fromVersion: Int, toVersion: Int) {
        if (fromVersion == UserPreferencesRepository.Const.NO_APP_VERSION_CODE) {
            for (clickTrack in PreMadeClickTracks.DATA) {
                insert(clickTrack)
            }
        }
    }

    fun getAll(): Flow<List<ClickTrackWithDatabaseId>> {
        return database.sqlClickTrackQueries.getAll().asFlow()
            .mapToList(Dispatchers.IO)
            .map { listOfCLickTracks ->
                listOfCLickTracks
                    .sortedBy { it.ordinal }
                    .map { it.toCommon() }
            }
    }

    fun getAllNames(): List<String> {
        return database.sqlClickTrackQueries.getAllNames().executeAsList()
    }

    fun getById(id: ClickTrackId.Database): Flow<ClickTrackWithDatabaseId?> {
        return database.sqlClickTrackQueries.getById(id.value).asFlow()
            .mapToOneOrNull(Dispatchers.IO)
            .map { it?.toCommon() }
    }

    fun insert(clickTrack: ClickTrack): ClickTrackId.Database {
        return database.sqlClickTrackQueries.run {
            transactionWithResult {
                val count = getCount().executeAsOne()
                insert(
                    name = clickTrack.name,
                    serializedValue = json.encodeToString(clickTrack),
                    ordinal = count,
                )
                lastRowId().executeAsOne()
            }
        }.let(ClickTrackId::Database)
    }

    fun insertAll(clickTracks: List<ClickTrack>): List<ClickTrackId.Database> {
        return database.sqlClickTrackQueries.transactionWithResult { clickTracks.map(::insert) }
    }

    fun duplicate(id: ClickTrackId.Database, name: String): ClickTrackId.Database? {
        return database.sqlClickTrackQueries.run {
            transactionWithResult {
                val original = getById(id.value).executeAsOneOrNull()?.toCommon() ?: return@transactionWithResult null
                val ordering = getAll().executeAsList().sortedBy { it.ordinal }.map { ClickTrackId.Database(it.id) }
                val copyId = insert(original.value.copy(name = name))
                val copyIndex = ordering.indexOf(id) + 1
                updateOrdering(ordering.take(copyIndex) + copyId + ordering.drop(copyIndex))
                copyId
            }
        }
    }

    fun update(id: ClickTrackId.Database, clickTrack: ClickTrack) {
        database.sqlClickTrackQueries.update(
            id = id.value,
            name = clickTrack.name,
            serializedValue = clickTrack.serializeToString(),
        )
    }

    fun updateOrdering(ordering: List<ClickTrackId.Database>) {
        database.sqlClickTrackQueries.apply {
            transaction {
                ordering.forEachIndexed { index, id ->
                    updateOrdering(index.toLong(), id.value)
                }
            }
        }
    }

    fun remove(ids: Collection<ClickTrackId.Database>): List<RemovedClickTrack> {
        return database.sqlClickTrackQueries.run {
            transactionWithResult {
                ids.mapNotNull { id ->
                    val clickTrack = getById(id.value).executeAsOneOrNull()
                    removeById(id.value)
                    clickTrack?.let(::RemovedClickTrack)
                }
            }
        }
    }

    fun restore(clickTracks: List<RemovedClickTrack>) {
        database.sqlClickTrackQueries.run {
            transaction {
                for (clickTrack in clickTracks) {
                    val row = clickTrack.row
                    val isIdTaken = getById(row.id).executeAsOneOrNull() != null
                    if (isIdTaken) {
                        insert(name = row.name, serializedValue = row.serializedValue, ordinal = row.ordinal)
                    } else {
                        restore(id = row.id, name = row.name, serializedValue = row.serializedValue, ordinal = row.ordinal)
                    }
                }
            }
        }
    }

    private fun StorageClickTrack.toCommon(): ClickTrackWithDatabaseId {
        return ClickTrackWithDatabaseId(
            id = ClickTrackId.Database(id),
            value = serializedValue.deserializeToClickTrack(),
        )
    }

    private fun ClickTrack.serializeToString(): String = json.encodeToString(this)

    private fun String.deserializeToClickTrack(): ClickTrack = json.decodeFromString(this)
}
