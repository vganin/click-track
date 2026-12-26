package com.vsevolodganin.clicktrack.sync

class MergedClickTrack(val kept: SyncedClickTrack, val copied: SyncedClickTrack? = null)

fun merge(local: SyncedClickTrack, remote: SyncedClickTrack): MergedClickTrack {
    val isRemoteKnown = local.version.includes(remote.version)
    val isLocalKnown = remote.version.includes(local.version)
    if (isRemoteKnown && !isLocalKnown) return MergedClickTrack(local)
    if (isLocalKnown && !isRemoteKnown) return MergedClickTrack(remote)

    val (older, newer) = listOf(local, remote).sortedWith(BY_PRECEDENCE)
    val isConflict = !isRemoteKnown && older.value != null && older.value != newer.value
    return MergedClickTrack(
        kept = newer.copy(version = local.version + remote.version),
        copied = if (isConflict) {
            older.copy(id = "${older.id}/${older.version}", version = SyncVersion())
        } else {
            null
        },
    )
}

fun mergeOrder(base: List<String>, other: List<String>): List<String> {
    val known = base.toSet()
    val lastKnownIndex = other.indexOfLast { it in known }
    val result = base.toMutableList()
    other.take(lastKnownIndex + 1).forEachIndexed { index, id ->
        if (id !in known) result.add(if (index == 0) 0 else result.indexOf(other[index - 1]) + 1, id)
    }
    return result + other.drop(lastKnownIndex + 1)
}

private val BY_PRECEDENCE = compareBy<SyncedClickTrack>({ it.value != null }, { it.changedAt }, { it.value.orEmpty() })
