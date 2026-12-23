package com.vsevolodganin.clicktrack.export

import android.Manifest
import android.app.Activity
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.work.WorkManager
import com.arkivanov.essenty.lifecycle.LifecycleOwner
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.arkivanov.essenty.lifecycle.doOnStart
import com.arkivanov.essenty.lifecycle.doOnStop
import com.vsevolodganin.clicktrack.common.MediaStoreAccess
import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.player.PlayerServiceAccess
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.utils.android.PermissionsHelper
import com.vsevolodganin.clicktrack.utils.decompose.coroutineScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@SingleIn(MainControllerScope::class)
@ContributesBinding(MainControllerScope::class)
@Inject
class InAppExportImpl(
    private val activity: Activity,
    lifecycleOwner: LifecycleOwner,
    private val tracker: ExportTracker,
    private val clickTrackRepository: ClickTrackRepository,
    private val workManager: WorkManager,
    private val notificationManager: NotificationManagerCompat,
    private val permissionsHelper: PermissionsHelper,
    private val mediaStoreAccess: MediaStoreAccess,
    private val exportsFolder: ExportsFolder,
    private val previewPlayer: ExportPreviewPlayer,
    playerServiceAccess: PlayerServiceAccess,
) : InAppExport {
    private val scope = lifecycleOwner.coroutineScope(Dispatchers.Main)
    private val listening = ExportListening(scope, tracker.states, playerServiceAccess)

    override val states get() = tracker.states
    override val openedSheet get() = tracker.openedSheet
    override val messages get() = tracker.messages

    init {
        lifecycleOwner.lifecycle.apply {
            doOnStart {
                tracker.isAppVisible = true
                openedSheet.value?.let(notificationManager::cancelExportResult)
            }
            doOnStop {
                tracker.isAppVisible = false
                listening.stop()
            }
            doOnDestroy {
                if (!activity.isChangingConfigurations) closeSheet()
            }
        }
    }

    override fun start(id: ClickTrackId.Database) {
        listening.stop()
        tracker.forgetResult(id)
        scope.launch {
            val clickTrack = clickTrackRepository.getById(id).firstOrNull()?.value ?: return@launch
            if (states.value[id]?.clickTrack == clickTrack) return@launch
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P && !requestStoragePermission()) {
                openedSheet.compareAndSet(id, null)
                return@launch
            }
            notificationManager.cancelExportResult(id)
            val request = ExportWorker.createWorkRequest(id)
            tracker.start(id, request.id, clickTrack)
            workManager.enqueueExport(id, request)
        }
    }

    override fun cancel(id: ClickTrackId.Database) {
        listening.stop()
        tracker.forget(id)
        workManager.cancelExport(id)
    }

    override fun openSheet(id: ClickTrackId.Database) {
        notificationManager.cancelExportResult(id)
        openedSheet.value = id
        scope.launch { savedFile(id) }
    }

    override fun closeSheet() {
        listening.stop()
        openedSheet.value = null
    }

    override fun toggleListening(id: ClickTrackId.Database) {
        scope.launch {
            val file = savedFile(id) ?: return@launch listening.stop()
            listening.toggle(id) { previewPlayer.play(file) }
        }
    }

    override fun showInFiles() {
        listening.stop()
        scope.launch {
            val result = exportsFolder.open()
            if (result is ExportsFolder.Result.Failed) {
                closeSheet()
                tracker.reportFolderNotOpened(result.path)
            }
        }
    }

    override fun share(id: ClickTrackId.Database) {
        listening.stop()
        scope.launch {
            savedFile(id)?.let { activity.startActivity(shareAudioIntent(it)) }
        }
    }

    private suspend fun savedFile(id: ClickTrackId.Database): Uri? {
        val file = tracker.file(id) ?: return null
        if (withContext(Dispatchers.IO) { mediaStoreAccess.hasAudioFile(file) }) return file
        tracker.reportMissing(id, file)
        return null
    }

    private suspend fun requestStoragePermission(): Boolean {
        return permissionsHelper.requestPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == true
    }
}
