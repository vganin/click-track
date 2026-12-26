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
import com.vsevolodganin.clicktrack.sync.ChangeStamps
import com.vsevolodganin.clicktrack.sync.SyncVersion
import com.vsevolodganin.clicktrack.sync.preMadeSyncId
import com.vsevolodganin.clicktrack.sync.serialize
import com.vsevolodganin.clicktrack.sync.toSyncVersion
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
    private val stamps = ChangeStamps(database)

    override fun migrate(fromVersion: Int, toVersion: Int) {
        if (fromVersion == UserPreferencesRepository.Const.NO_APP_VERSION_CODE) {
            for (clickTrack in PreMadeClickTracks.DATA) {
                insert(clickTrack, syncId = preMadeSyncId(clickTrack), version = SyncVersion(), changedAt = 0)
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

    fun insert(clickTrack: ClickTrack): ClickTrackId.Database = database.transactionWithResult {
        insert(
            clickTrack = clickTrack,
            syncId = stamps.newSyncId(),
            version = stamps.changed(SyncVersion()),
            changedAt = stamps.changeTimeAfter(0),
        )
    }

    private fun insert(clickTrack: ClickTrack, syncId: String, version: SyncVersion, changedAt: Long): ClickTrackId.Database {
        return database.sqlClickTrackQueries.run {
            transactionWithResult {
                val count = getCount().executeAsOne()
                insert(
                    name = clickTrack.name,
                    serializedValue = json.encodeToString(clickTrack),
                    ordinal = count,
                    syncId = syncId,
                    version = version.serialize(),
                    changedAt = changedAt,
                )
                lastRowId().executeAsOne()
            }
        }.let(ClickTrackId::Database)
    }

    fun update(id: ClickTrackId.Database, clickTrack: ClickTrack) = edit(id) { clickTrack }

    fun edit(id: ClickTrackId.Database, transform: (ClickTrack) -> ClickTrack) {
        database.sqlClickTrackQueries.run {
            transaction {
                val row = getById(id.value).executeAsOneOrNull() ?: return@transaction
                val clickTrack = transform(row.serializedValue.deserializeToClickTrack())
                val serializedValue = clickTrack.serializeToString()
                if (row.serializedValue == serializedValue) return@transaction
                update(
                    id = id.value,
                    name = clickTrack.name,
                    serializedValue = serializedValue,
                    version = stamps.changed(row.version.toSyncVersion()).serialize(),
                    changedAt = stamps.changeTimeAfter(row.changedAt),
                )
            }
        }
    }

    fun updateOrdering(ordering: List<ClickTrackId.Database>) {
        database.sqlClickTrackQueries.apply {
            transaction {
                ordering.forEachIndexed { index, id ->
                    updateOrdering(index.toLong(), id.value)
                }
                stamps.orderChangedAt = stamps.changeTimeAfter(stamps.orderChangedAt)
            }
        }
    }

    fun remove(ids: Collection<ClickTrackId.Database>): List<RemovedClickTrack> {
        return database.sqlClickTrackQueries.run {
            transactionWithResult {
                ids.mapNotNull { id ->
                    val clickTrack = getById(id.value).executeAsOneOrNull()
                    removeById(id.value)
                    clickTrack?.also(::rememberDeletion)?.let(::RemovedClickTrack)
                }
            }
        }
    }

    fun restore(clickTracks: List<RemovedClickTrack>) {
        database.sqlClickTrackQueries.run {
            transaction {
                for (clickTrack in clickTracks) {
                    val row = clickTrack.row
                    if (getBySyncId(row.syncId).executeAsOneOrNull() != null) continue
                    val deletion = database.sqlSyncQueries.getDeletion(row.syncId).executeAsOneOrNull()
                    val version = stamps.changed((deletion?.version ?: row.version).toSyncVersion()).serialize()
                    val changedAt = stamps.changeTimeAfter(deletion?.changedAt ?: row.changedAt)
                    val isIdTaken = getById(row.id).executeAsOneOrNull() != null
                    if (isIdTaken) {
                        insert(row.name, row.serializedValue, row.ordinal, row.syncId, version, changedAt)
                    } else {
                        restore(row.id, row.name, row.serializedValue, row.ordinal, row.syncId, version, changedAt)
                    }
                    database.sqlSyncQueries.removeDeletion(row.syncId)
                }
            }
        }
    }

    private fun rememberDeletion(row: StorageClickTrack) {
        database.sqlSyncQueries.putDeletion(
            syncId = row.syncId,
            version = stamps.changed(row.version.toSyncVersion()).serialize(),
            changedAt = stamps.changeTimeAfter(row.changedAt),
        )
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
