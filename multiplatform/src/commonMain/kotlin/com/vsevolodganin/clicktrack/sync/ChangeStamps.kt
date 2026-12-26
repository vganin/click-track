package com.vsevolodganin.clicktrack.sync

import com.benasher44.uuid.uuid4
import com.vsevolodganin.clicktrack.Database
import kotlin.time.Clock
import kotlinx.serialization.json.Json

internal class ChangeStamps(private val database: Database) {
    val deviceId: String
        get() = database.sqlSyncQueries.run {
            transactionWithResult {
                getValue(DEVICE_ID).executeAsOneOrNull()?.value_
                    ?: uuid4().toString().take(DEVICE_ID_LENGTH).also { putValue(DEVICE_ID, it, 0) }
            }
        }

    var orderChangedAt: Long
        get() = database.sqlSyncQueries.getValue(ORDER).executeAsOneOrNull()?.changedAt ?: 0
        set(value) {
            database.sqlSyncQueries.putValue(ORDER, null, value)
        }

    fun newSyncId(): String = uuid4().toString()

    fun changeTimeAfter(previous: Long): Long = maxOf(Clock.System.now().toEpochMilliseconds(), previous + 1)

    fun changed(version: SyncVersion): SyncVersion = version.changedOn(deviceId)

    companion object {
        private const val DEVICE_ID = "device_id"
        private const val DEVICE_ID_LENGTH = 13
        private const val ORDER = "order"
    }
}

internal fun SyncVersion.serialize(): String = Json.encodeToString(this)

internal fun String.toSyncVersion(): SyncVersion = Json.decodeFromString(this)
