package com.vsevolodganin.clicktrack.sync

import android.app.Application
import android.net.Uri
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.Asset
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.utils.log.Logger
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import java.io.IOException
import java.util.concurrent.ExecutionException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

interface WearSyncOwner {
    val wearSync: WearSync
}

@SingleIn(ApplicationScope::class)
@Inject
class WearSync(
    application: Application,
    private val repository: SyncRepository,
    private val json: Json,
    private val logger: Lazy<Logger>,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val dataClient by lazy { Wearable.getDataClient(application) }
    private val nodeClient by lazy { Wearable.getNodeClient(application) }

    @OptIn(FlowPreview::class)
    fun start() {
        scope.launch {
            repository.awaitReady()
            receive()
            var published: SyncState? = null
            repository.changes.debounce(PUBLISH_DELAY).collect {
                val state = repository.state()
                if (state != published && publish(state)) published = state
            }
        }
    }

    suspend fun receive() {
        if (!repository.isReady) return
        for (state in receivedStates()) repository.merge(state)
    }

    private suspend fun publish(state: SyncState): Boolean = whenAvailable {
        val request = PutDataMapRequest.create(PATH).apply {
            dataMap.putAsset(STATE, Asset.createFromBytes(json.encodeToString(state).encodeToByteArray()))
        }
        dataClient.putDataItem(request.asPutDataRequest().setUrgent()).await()
        true
    } ?: false

    private suspend fun receivedStates(): List<SyncState> = whenAvailable {
        val localNode = nodeClient.localNode.await().id
        val uri = Uri.Builder().scheme(PutDataRequest.WEAR_URI_SCHEME).path(PATH).build()
        val items = dataClient.getDataItems(uri).await()
        try {
            items.filter { it.uri.host != localNode }
                .mapNotNull { DataMapItem.fromDataItem(it).dataMap.getAsset(STATE) }
                .mapNotNull(::read)
        } finally {
            items.release()
        }
    }.orEmpty()

    private fun read(asset: Asset): SyncState? = try {
        val bytes = dataClient.getFdForAsset(asset).await().inputStream.use { it.readBytes() }
        json.decodeFromString<SyncState>(bytes.decodeToString())
    } catch (e: SerializationException) {
        logger.value.logError(TAG, "Can't read the state of another device", e)
        null
    }

    private suspend fun <T> whenAvailable(block: () -> T): T? = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (e: ExecutionException) {
            if (e.cause !is ApiException) logger.value.logError(TAG, "Failed to sync", e)
            null
        } catch (e: IOException) {
            logger.value.logError(TAG, "Failed to sync", e)
            null
        }
    }

    private fun <T> Task<T>.await(): T = Tasks.await(this)

    private companion object {
        const val TAG = "WearSync"
        const val PATH = "/sync"
        const val STATE = "state"
        val PUBLISH_DELAY = 1.seconds
    }
}
