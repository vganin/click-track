package com.vsevolodganin.clicktrack.sync

import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

@Serializable
data class SyncState(
    val deviceId: String,
    val clickTracks: List<SyncedClickTrack>,
    val orderChangedAt: Long,
    val settings: Map<String, SyncedSetting>,
)

@Serializable
data class SyncedClickTrack(
    val id: String,
    val version: SyncVersion,
    val changedAt: Long,
    val value: String?,
)

@Serializable
data class SyncedSetting(val value: String, val changedAt: Long)

@JvmInline
@Serializable
value class SyncVersion(private val changeCounts: Map<String, Long> = emptyMap()) {
    val isUnchanged: Boolean get() = changeCounts.isEmpty()

    fun changedOn(deviceId: String) = SyncVersion(changeCounts + (deviceId to (changeCounts[deviceId] ?: 0) + 1))

    fun includes(other: SyncVersion): Boolean = other.changeCounts.all { (deviceId, count) -> (changeCounts[deviceId] ?: 0) >= count }

    operator fun plus(other: SyncVersion) = SyncVersion(
        (changeCounts.keys + other.changeCounts.keys).associateWith { maxOf(changeCounts[it] ?: 0, other.changeCounts[it] ?: 0) },
    )

    override fun toString(): String = changeCounts.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }
}
