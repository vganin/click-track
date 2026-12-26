package com.vsevolodganin.clicktrack.sync

import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.WearableListenerService
import com.vsevolodganin.clicktrack.utils.cast
import kotlinx.coroutines.runBlocking

class WearSyncService : WearableListenerService() {
    override fun onDataChanged(events: DataEventBuffer) = runBlocking {
        applicationContext.cast<WearSyncOwner>().wearSync.receive()
    }
}
