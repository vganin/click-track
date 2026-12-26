package com.vsevolodganin.clicktrack.sync

import app.cash.sqldelight.coroutines.asFlow
import com.vsevolodganin.clicktrack.Database
import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.premade.PreMadeClickTracks
import com.vsevolodganin.clicktrack.storage.ClickTrack as StorageClickTrack
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@SingleIn(ApplicationScope::class)
@Inject
class SyncRepository(
    private val database: Database,
    private val userPreferences: UserPreferencesRepository,
    private val syncedPreferences: SyncedPreferences,
    private val json: Json,
) {
    private val mutex = Mutex()
    private val stamps = ChangeStamps(database)
    private val clickTracks = database.sqlClickTrackQueries
    private val sync = database.sqlSyncQueries

    val isReady: Boolean get() = userPreferences.appVersionCode.value != UserPreferencesRepository.Const.NO_APP_VERSION_CODE

    val changes: Flow<Unit> = merge(clickTracks.getAll().asFlow().map {}, syncedPreferences.changes)

    suspend fun awaitReady() {
        userPreferences.appVersionCode.flow.first { it != UserPreferencesRepository.Const.NO_APP_VERSION_CODE }
    }

    suspend fun state(): SyncState = locked { currentState() }

    suspend fun merge(remote: SyncState) = locked {
        mergeClickTracks(currentState(), remote)
        mergeSettings(remote.settings)
    }

    private suspend fun <T> locked(block: () -> T): T = withContext(Dispatchers.IO) {
        mutex.withLock {
            database.transactionWithResult {
                identifyPreMadeClickTracks()
                block()
            }
        }
    }

    private fun currentState(): SyncState {
        val existing = clickTracks.getAll().executeAsList().sortedBy { it.ordinal }.map { it.toSynced() }
        val deletions = sync.getAllDeletions().executeAsList().map {
            SyncedClickTrack(id = it.syncId, version = it.version.toSyncVersion(), changedAt = it.changedAt, value = null)
        }
        return SyncState(
            deviceId = stamps.deviceId,
            clickTracks = existing + deletions,
            orderChangedAt = stamps.orderChangedAt,
            settings = currentSettings(),
        )
    }

    private fun mergeClickTracks(local: SyncState, remote: SyncState) {
        val remoteOrder = mutableListOf<String>()
        for (clickTrack in remote.clickTracks.filter(::isReadable)) {
            remoteOrder += clickTrack.id
            mergeClickTrack(clickTrack)?.let {
                remoteOrder += it.id
                mergeClickTrack(it)
            }
        }

        val rowIds = clickTracks.getAll().executeAsList().associate { it.syncId to it.id }
        val localOrder = clickTracks.getAll().executeAsList().sortedBy { it.ordinal }.map { it.syncId }
        val knownOrder = localOrder.filter { id -> local.clickTracks.any { it.id == id && it.value != null } }
        val existingRemoteOrder = remoteOrder.filter { it in rowIds }
        val isRemoteOrderNewer = compareValuesBy(remote, local, { it.orderChangedAt }, { it.deviceId }) > 0
        val order = if (isRemoteOrderNewer) mergeOrder(existingRemoteOrder, knownOrder) else mergeOrder(knownOrder, existingRemoteOrder)
        if (order != localOrder) {
            order.forEachIndexed { index, id -> clickTracks.updateOrdering(index.toLong(), rowIds.getValue(id)) }
        }
        if (remote.orderChangedAt > local.orderChangedAt) stamps.orderChangedAt = remote.orderChangedAt
    }

    private fun mergeClickTrack(remote: SyncedClickTrack): SyncedClickTrack? {
        val row = clickTracks.getBySyncId(remote.id).executeAsOneOrNull()
        val deletion = sync.getDeletion(remote.id).executeAsOneOrNull()
        val local = row?.toSynced()
            ?: deletion?.let { SyncedClickTrack(it.syncId, it.version.toSyncVersion(), it.changedAt, value = null) }
        val merged = if (local == null) MergedClickTrack(remote) else merge(local, remote)
        if (merged.kept != local) store(merged.kept, row)
        return merged.copied?.renamedAsCopy()
    }

    private fun store(clickTrack: SyncedClickTrack, row: StorageClickTrack?) {
        val version = clickTrack.version.serialize()
        if (clickTrack.value == null) {
            row?.let { clickTracks.removeById(it.id) }
            sync.putDeletion(clickTrack.id, version, clickTrack.changedAt)
            return
        }
        val name = json.decodeFromString<ClickTrack>(clickTrack.value).name
        sync.removeDeletion(clickTrack.id)
        if (row == null) {
            clickTracks.insert(
                name = name,
                serializedValue = clickTrack.value,
                ordinal = clickTracks.getCount().executeAsOne(),
                syncId = clickTrack.id,
                version = version,
                changedAt = clickTrack.changedAt,
            )
        } else {
            clickTracks.update(
                id = row.id,
                name = name,
                serializedValue = clickTrack.value,
                version = version,
                changedAt = clickTrack.changedAt,
            )
        }
    }

    private fun currentSettings(): Map<String, SyncedSetting> = buildMap {
        for (preference in syncedPreferences.all) {
            val name = SETTING_PREFIX + preference.name
            val value = preference.value
            val stored = sync.getValue(name).executeAsOneOrNull()
            val changedAt = when {
                stored == null -> if (preference.isDefault) 0 else 1
                stored.value_ == value -> stored.changedAt
                else -> stamps.changeTimeAfter(stored.changedAt)
            }
            if (stored == null || stored.changedAt != changedAt) sync.putValue(name, value, changedAt)
            if (value != null) put(preference.name, SyncedSetting(value, changedAt))
        }
    }

    private fun mergeSettings(remote: Map<String, SyncedSetting>) {
        for (preference in syncedPreferences.all) {
            val name = SETTING_PREFIX + preference.name
            val remoteSetting = remote[preference.name] ?: continue
            val local = sync.getValue(name).executeAsOne()
            if (compareValuesBy(remoteSetting, SyncedSetting(local.value_.orEmpty(), local.changedAt), { it.changedAt }, { it.value }) <=
                0
            ) {
                continue
            }
            if (preference.set(remoteSetting.value)) sync.putValue(name, remoteSetting.value, remoteSetting.changedAt)
        }
    }

    private fun identifyPreMadeClickTracks() {
        if (sync.getValue(PRE_MADE).executeAsOneOrNull() != null) return
        for (preMade in PreMadeClickTracks.DATA) {
            val syncId = preMadeSyncId(preMade)
            if (clickTracks.getBySyncId(syncId).executeAsOneOrNull() != null) continue
            if (sync.getDeletion(syncId).executeAsOneOrNull() != null) continue
            val unchanged = clickTracks.getAll().executeAsList().firstOrNull {
                it.version.toSyncVersion().isUnchanged && json.decodeFromString<ClickTrack>(it.serializedValue) == preMade
            }
            if (unchanged != null) {
                clickTracks.updateSyncId(syncId, unchanged.id)
            } else {
                sync.putDeletion(syncId, stamps.changed(SyncVersion()).serialize(), 0)
            }
        }
        sync.putValue(PRE_MADE, null, 0)
    }

    private fun isReadable(clickTrack: SyncedClickTrack): Boolean = clickTrack.value == null || read(clickTrack.value) != null

    private fun read(value: String): ClickTrack? = try {
        json.decodeFromString<ClickTrack>(value)
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun SyncedClickTrack.renamedAsCopy(): SyncedClickTrack {
        val fields = json.decodeFromString<JsonObject>(value ?: return this)
        val name = json.decodeFromString<ClickTrack>(value).name
        return copy(value = json.encodeToString(JsonObject(fields + ("name" to JsonPrimitive("$name (2)")))))
    }

    private fun StorageClickTrack.toSynced() = SyncedClickTrack(
        id = syncId,
        version = version.toSyncVersion(),
        changedAt = changedAt,
        value = serializedValue,
    )

    companion object {
        private const val SETTING_PREFIX = "setting/"
        private const val PRE_MADE = "pre_made"
    }
}

internal fun preMadeSyncId(clickTrack: ClickTrack): String = "pre-made/${clickTrack.name}"
