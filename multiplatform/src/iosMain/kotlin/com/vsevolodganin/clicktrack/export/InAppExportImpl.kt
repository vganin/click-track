package com.vsevolodganin.clicktrack.export

import clicktrack.multiplatform.generated.resources.export_in_progress
import clicktrack.multiplatform.generated.resources.export_in_progress_text
import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.player.PlayerServiceAccess
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.utils.MultiplatformRes
import com.vsevolodganin.clicktrack.utils.log.Logger
import com.vsevolodganin.clicktrack.utils.string
import com.vsevolodganin.clicktrack.utils.time.toClockString
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import platform.Foundation.NSURL

@SingleIn(MainControllerScope::class)
@ContributesBinding(MainControllerScope::class)
@Inject
class InAppExportImpl(
    private val clickTrackRepository: ClickTrackRepository,
    private val exportToAudioFile: ExportToAudioFile,
    private val savedExports: SavedExports,
    private val backgroundTasks: ExportBackgroundTasks,
    private val notifications: ExportNotifications,
    private val presenter: ExportPresenter,
    private val previewPlayer: ExportPreviewPlayer,
    playerServiceAccess: PlayerServiceAccess,
    private val logger: Logger,
) : InAppExport {
    private val scope = MainScope()
    private val jobs = mutableMapOf<ClickTrackId.Database, Job>()
    private val files = mutableMapOf<ClickTrackId.Database, NSURL>()
    private val messageChannel = Channel<ExportMessage>(Channel.CONFLATED)

    override val states = MutableStateFlow<Map<ClickTrackId.Database, ExportState>>(emptyMap())
    override val openedSheet = MutableStateFlow<ClickTrackId.Database?>(null)
    override val messages = messageChannel.receiveAsFlow()

    private val listening = ExportListening(scope, states, playerServiceAccess)

    init {
        ExportFiles.removeAll()
    }

    override fun start(id: ClickTrackId.Database) {
        if (jobs[id]?.isActive == true) return
        listening.stop()
        states.update { it - id }
        files -= id
        notifications.remove(id)
        val job = scope.launch(start = CoroutineStart.LAZY) { export(id) }
        jobs[id] = job
        job.invokeOnCompletion {
            scope.launch { if (jobs[id] === job) jobs -= id }
        }
        job.start()
    }

    override fun cancel(id: ClickTrackId.Database) {
        jobs.remove(id)?.cancel()
        states.update { it - id }
        if (openedSheet.value == id) closeSheet()
    }

    fun restore(id: ClickTrackId.Database, fileName: String) {
        if (id in states.value) return
        scope.launch {
            val clickTrack = clickTrackRepository.getById(id).firstOrNull()?.value ?: return@launch
            if (id in states.value) return@launch
            val file = savedExports.find(fileName)
            if (file != null) files[id] = file
            states.update { it + (id to (file?.let { finished(clickTrack, file) } ?: ExportState.Missing(clickTrack))) }
        }
    }

    override fun openSheet(id: ClickTrackId.Database) {
        openedSheet.value = id
        savedFile(id)
    }

    override fun closeSheet() {
        listening.stop()
        openedSheet.value = null
    }

    override fun toggleListening(id: ClickTrackId.Database) {
        val file = savedFile(id) ?: return listening.stop()
        listening.toggle(id) { previewPlayer.play(file) }
    }

    override fun showInFiles() {
        listening.stop()
        presenter.showInFiles(savedExports.directory)
    }

    override fun share(id: ClickTrackId.Database) {
        listening.stop()
        savedFile(id)?.let(presenter::share)
    }

    private fun savedFile(id: ClickTrackId.Database): NSURL? {
        val file = files[id] ?: return null
        if (savedExports.exists(file)) return file

        files -= id
        notifications.remove(id)
        val clickTrack = states.value[id]?.clickTrack ?: return null
        val state = ExportState.Missing(clickTrack)
        states.update { it + (id to state) }
        if (openedSheet.value != id) messageChannel.trySend(ExportMessage.Result(id, state))
        return null
    }

    private suspend fun export(id: ClickTrackId.Database) {
        val clickTrack = clickTrackRepository.getById(id).firstOrNull()?.value ?: return
        states.update { it + (id to ExportState.InProgress(clickTrack, progress = 0f)) }

        val backgroundTask = backgroundTasks.begin(
            title = getString(MultiplatformRes.string.export_in_progress, clickTrack.name),
            subtitle = getString(MultiplatformRes.string.export_in_progress_text, clickTrack.durationInTime.toClockString()),
            onCancel = { scope.launch { cancel(id) } },
        )
        if (backgroundTask == null) notifications.requestAuthorization()
        try {
            presenter.keepAppRunning {
                val result = write(id, clickTrack, backgroundTask)
                states.update { it + (id to result) }
                announce(id, result, backgroundTask)
            }
        } finally {
            backgroundTask?.cancel()
        }
    }

    private suspend fun write(id: ClickTrackId.Database, clickTrack: ClickTrack, backgroundTask: ExportBackgroundTask?): ExportState {
        return try {
            ExportFiles.remove(id)
            val exportJob = currentCoroutineContext()[Job]
            var reportedPercent = 0
            val temporaryFile = exportToAudioFile.export(clickTrack, ExportFiles.createDirectory(id)) { progress ->
                val percent = (progress * 100).roundToInt()
                if (percent > reportedPercent) {
                    reportedPercent = percent
                    backgroundTask?.update(progress)
                    states.update { states ->
                        val isCurrent = exportJob?.isActive == true && states[id] is ExportState.InProgress
                        if (isCurrent) states + (id to ExportState.InProgress(clickTrack, progress)) else states
                    }
                }
            }
            currentCoroutineContext().ensureActive()
            val file = savedExports.save(temporaryFile)
            files[id] = file
            finished(clickTrack, file)
        } catch (t: Throwable) {
            currentCoroutineContext().ensureActive()
            logger.logError(TAG, "Failed to export track", t)
            ExportState.Failed(clickTrack, ExportFailureReason.of(clickTrack.durationInTime, ExportFiles.usableBytes()))
        }
    }

    private fun finished(clickTrack: ClickTrack, file: NSURL) = ExportState.Finished(
        clickTrack = clickTrack,
        fileName = file.lastPathComponent!!,
        fileSize = ExportFiles.formattedSize(file),
        isListening = false,
    )

    private suspend fun announce(id: ClickTrackId.Database, state: ExportState, backgroundTask: ExportBackgroundTask?) {
        val text = exportResultText(state) ?: return
        if (backgroundTask?.finish(text.title, text.details, isSuccessful = state is ExportState.Finished) == true) {
            if (presenter.hasDynamicIsland) showMessage(id, state)
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                presenter.keepAppRunning { notifications.addSilently(id, state) }
            }
            return
        }
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            presenter.keepAppRunning {
                if (!notifications.show(id, state)) showMessage(id, state)
            }
        }
    }

    private fun showMessage(id: ClickTrackId.Database, state: ExportState) {
        if (!presenter.isAppInBackground && openedSheet.value != id) messageChannel.trySend(ExportMessage.Result(id, state))
    }

    private companion object {
        const val TAG = "InAppExport"
    }
}
