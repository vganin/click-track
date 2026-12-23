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
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.getString
import platform.Foundation.NSURL

@SingleIn(MainControllerScope::class)
@ContributesBinding(MainControllerScope::class)
@Inject
class InAppExportImpl(
    private val clickTrackRepository: ClickTrackRepository,
    private val exportToAudioFile: ExportToAudioFile,
    private val backgroundTasks: ExportBackgroundTasks,
    private val notifications: ExportNotifications,
    private val presenter: ExportPresenter,
    private val previewPlayer: ExportPreviewPlayer,
    private val playerServiceAccess: PlayerServiceAccess,
    private val logger: Logger,
) : InAppExport {
    private val scope = MainScope()
    private val jobs = mutableMapOf<ClickTrackId.Database, Job>()
    private val files = mutableMapOf<ClickTrackId.Database, NSURL>()
    private var listening: Job? = null
    private val messageChannel = Channel<ExportMessage>(Channel.CONFLATED)

    override val states = MutableStateFlow<Map<ClickTrackId.Database, ExportState>>(emptyMap())
    override val openedSheet = MutableStateFlow<ClickTrackId.Database?>(null)
    override val messages = messageChannel.receiveAsFlow()

    init {
        ExportFiles.removeAll()
    }

    override fun start(id: ClickTrackId.Database) {
        if (jobs[id]?.isActive == true) return
        stopListening()
        states.update { it - id }
        files -= id
        notifications.requestAuthorization()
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

    override fun openSheet(id: ClickTrackId.Database) {
        notifications.remove(id)
        openedSheet.value = id
    }

    override fun closeSheet() {
        stopListening()
        openedSheet.value = null
    }

    override fun toggleListening(id: ClickTrackId.Database) {
        val isListening = (states.value[id] as? ExportState.Finished)?.isListening == true
        stopListening()
        val file = files[id]?.takeUnless { isListening } ?: return
        listening = scope.launch {
            setListening(id, true)
            try {
                playerServiceAccess.pause()
                withTimeoutOrNull(PAUSE_TIMEOUT) { isClickTrackPlaying().first { !it } } ?: return@launch
                val stopOnPlayback = launch {
                    isClickTrackPlaying().first { it }
                    stopListening()
                }
                previewPlayer.play(file)
                stopOnPlayback.cancel()
            } finally {
                setListening(id, false)
            }
        }
    }

    override fun saveToFiles(id: ClickTrackId.Database) {
        files[id]?.let(presenter::saveToFiles)
    }

    override fun share(id: ClickTrackId.Database) {
        stopListening()
        files[id]?.let(presenter::share)
    }

    private suspend fun export(id: ClickTrackId.Database) {
        val clickTrack = clickTrackRepository.getById(id).firstOrNull()?.value ?: return
        states.update { it + (id to ExportState.InProgress(clickTrack, progress = 0f)) }

        val backgroundTask = backgroundTasks.begin(
            title = getString(MultiplatformRes.string.export_in_progress, clickTrack.name),
            subtitle = getString(MultiplatformRes.string.export_in_progress_text, clickTrack.durationInTime.toClockString()),
            onCancel = { scope.launch { cancel(id) } },
        )
        var result: ExportState? = null
        try {
            presenter.keepAppRunning {
                val finalState = write(id, clickTrack, backgroundTask)
                result = finalState
                states.update { it + (id to finalState) }
                announce(id, finalState)
            }
        } finally {
            backgroundTask?.finish(isSuccessful = result is ExportState.Finished)
        }
    }

    private suspend fun write(id: ClickTrackId.Database, clickTrack: ClickTrack, backgroundTask: ExportBackgroundTask?): ExportState {
        return try {
            ExportFiles.remove(id)
            val exportJob = currentCoroutineContext()[Job]
            var reportedPercent = 0
            val file = exportToAudioFile.export(clickTrack, ExportFiles.createDirectory(id)) { progress ->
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
            files[id] = file
            ExportState.Finished(clickTrack, ExportFiles.formattedSize(file), isListening = false)
        } catch (t: Throwable) {
            currentCoroutineContext().ensureActive()
            logger.logError(TAG, "Failed to export track", t)
            ExportState.Failed(clickTrack, ExportFailureReason.of(clickTrack.durationInTime, ExportFiles.usableBytes()))
        }
    }

    private suspend fun announce(id: ClickTrackId.Database, state: ExportState) {
        when {
            presenter.isAppInBackground -> notifications.show(id, state)
            openedSheet.value != id -> messageChannel.send(ExportMessage(id, state))
        }
    }

    private fun isClickTrackPlaying() = playerServiceAccess.playbackState().map { it?.progress?.isPaused == false }

    private fun stopListening() {
        listening?.cancel()
        listening = null
    }

    private fun setListening(id: ClickTrackId.Database, isListening: Boolean) {
        states.update { states ->
            val state = states[id] as? ExportState.Finished ?: return@update states
            states + (id to state.copy(isListening = isListening))
        }
    }

    private companion object {
        const val TAG = "InAppExport"
        val PAUSE_TIMEOUT = 2.seconds
    }
}
