package com.vsevolodganin.clicktrack.export

import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.primitiveaudio.PrimitiveAudioExtractor
import com.vsevolodganin.clicktrack.primitiveaudio.PrimitiveAudioMonoRenderer
import com.vsevolodganin.clicktrack.primitiveaudio.PrimitiveAudioProvider
import com.vsevolodganin.clicktrack.soundlibrary.UserSelectedSounds
import com.vsevolodganin.clicktrack.soundlibrary.UserSoundFiles
import com.vsevolodganin.clicktrack.storage.ClickSoundsRepository
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess
import com.vsevolodganin.clicktrack.testutil.MainDispatcherTest
import com.vsevolodganin.clicktrack.testutil.RecordingLogger
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import com.vsevolodganin.clicktrack.testutil.temporaryFileUrl
import com.vsevolodganin.clicktrack.testutil.writeTemporaryFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL

@OptIn(ExperimentalForeignApi::class, ExperimentalCoroutinesApi::class)
class InAppExportImplTest : MainDispatcherTest() {
    private val database = createTestDatabase()
    private val repository = ClickTrackRepository(database, Json)
    private val logger = RecordingLogger()
    private val playerServiceAccess = FakePlayerServiceAccess()
    private val notified = MutableStateFlow<ExportState?>(null)
    private val silentlyNotified = MutableStateFlow<ExportState?>(null)
    private val shared = mutableListOf<NSURL>()
    private val backgroundTask = RecordingBackgroundTask()
    private var isInBackground = false
    private var isIslandPresent = false
    private var areNotificationsAllowed = false
    private val cancelFromSystem = MutableStateFlow<(() -> Unit)?>(null)

    private val notifications = object : ExportNotifications {
        override fun requestAuthorization() = Unit

        override suspend fun show(id: ClickTrackId.Database, state: ExportState): Boolean {
            notified.value = state
            return areNotificationsAllowed
        }

        override suspend fun addSilently(id: ClickTrackId.Database, state: ExportState) {
            silentlyNotified.value = state
        }

        override fun remove(id: ClickTrackId.Database) = Unit
    }

    private val presenter = object : ExportPresenter {
        override val isAppInBackground get() = isInBackground

        override val hasDynamicIsland get() = isIslandPresent

        override fun share(file: NSURL) {
            shared += file
        }

        override fun showInFiles(directory: NSURL) = Unit

        override suspend fun <T> keepAppRunning(block: suspend () -> T): T = block()
    }

    private val backgroundTasks = object : ExportBackgroundTasks {
        override fun begin(title: String, subtitle: String, onCancel: () -> Unit): ExportBackgroundTask {
            cancelFromSystem.value = onCancel
            return backgroundTask
        }
    }

    private val previewPlayer = object : ExportPreviewPlayer {
        override suspend fun play(file: NSURL) = awaitCancellation()
    }

    private val preferences = TestUserPreferences().repository

    private val savedExports = SavedExports(temporaryFileUrl("Documents"))

    private val export = InAppExportImpl(
        clickTrackRepository = repository,
        exportToAudioFile = ExportToAudioFile(
            primitiveAudioMonoRendererFactory = { sampleRate ->
                PrimitiveAudioMonoRenderer(sampleRate, PrimitiveAudioProvider(PrimitiveAudioExtractor(UserSoundFiles(), logger)))
            },
            userSelectedSounds = UserSelectedSounds(preferences, ClickSoundsRepository(database, Json)),
        ),
        savedExports = savedExports,
        backgroundTasks = backgroundTasks,
        notifications = notifications,
        presenter = presenter,
        previewPlayer = previewPlayer,
        playerServiceAccess = playerServiceAccess,
        logger = logger,
    )

    private class RecordingBackgroundTask : ExportBackgroundTask {
        val results = MutableStateFlow<List<Boolean>>(emptyList())
        val isCancelled = MutableStateFlow(false)
        var showsResult = false

        override fun update(progress: Float) = Unit

        override fun finish(title: String, subtitle: String, isSuccessful: Boolean): Boolean {
            results.value += isSuccessful
            return showsResult
        }

        override fun cancel() {
            isCancelled.value = true
        }
    }

    private fun insertTrack(duration: Duration = 2.seconds): ClickTrackId.Database = repository.insert(
        ClickTrack(
            name = "Song",
            cues = listOf(Cue(bpm = 120.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Time(duration))),
            loop = false,
        ),
    )

    private suspend fun awaitResult(id: ClickTrackId.Database): ExportState? =
        export.states.awaitValue { it[id] is ExportState.Finished || it[id] is ExportState.Failed }[id]

    private fun blockDirectoryOf(id: ClickTrackId.Database): NSURL {
        val root = NSURL.fileURLWithPath(NSTemporaryDirectory()).URLByAppendingPathComponent("export")!!
        NSFileManager.defaultManager.createFileAtPath(root.path!!, contents = NSData(), attributes = null)
        return root
    }

    @Test
    fun `given notifications not allowed when export finishes in the app then a message is sent`() = runTest {
        val id = insertTrack()

        export.start(id)

        val message = assertIs<ExportMessage.Result>(export.messages.first())
        assertEquals(id, message.id)
        assertIs<ExportState.Finished>(message.state)
        assertEquals(message.state, notified.awaitValue { it != null })
        assertEquals(listOf(true), backgroundTask.results.awaitValue { it.isNotEmpty() })
    }

    @Test
    fun `given notifications allowed when export finishes in the app then no message is sent`() = runTest {
        val id = insertTrack()
        areNotificationsAllowed = true

        export.start(id)

        assertIs<ExportState.Finished>(notified.awaitValue { it != null })
        assertNull(withTimeoutOrNull(100) { export.messages.first() })
    }

    @Test
    fun `given system progress hidden behind the app when export finishes then a message is sent`() = runTest {
        val id = insertTrack()
        backgroundTask.showsResult = true
        isIslandPresent = true

        export.start(id)

        assertIs<ExportState.Finished>(assertIs<ExportMessage.Result>(export.messages.first()).state)
        assertNull(notified.value)
    }

    @Test
    fun `given app in background when export finishes then a notification is shown`() = runTest {
        val id = insertTrack()
        isInBackground = true

        export.start(id)

        assertIs<ExportState.Finished>(notified.awaitValue { it != null })
        assertNull(withTimeoutOrNull(100) { export.messages.first() })
    }

    @Test
    fun `given open sheet when export finishes then a notification is shown without a message`() = runTest {
        val id = insertTrack()
        export.openSheet(id)

        export.start(id)

        assertIs<ExportState.Finished>(notified.awaitValue { it != null })
        assertNull(withTimeoutOrNull(100) { export.messages.first() })
    }

    @Test
    fun `given result shown by the system when export finishes then the notification is silent`() = runTest {
        val id = insertTrack()
        backgroundTask.showsResult = true

        export.start(id)

        assertIs<ExportState.Finished>(awaitResult(id))
        assertEquals(listOf(true), backgroundTask.results.awaitValue { it.isNotEmpty() })
        assertIs<ExportState.Finished>(silentlyNotified.awaitValue { it != null })
        assertNull(notified.value)
        assertNull(withTimeoutOrNull(100) { export.messages.first() })
    }

    @Test
    fun `given finished export when sharing then the kept file is shared`() = runTest {
        val id = insertTrack()
        export.start(id)
        awaitResult(id)

        export.share(id)

        val file = shared.single()
        assertEquals("Song.m4a", file.lastPathComponent)
        assertTrue(NSFileManager.defaultManager.fileExistsAtPath(file.path!!))
    }

    @Test
    fun `given saved export when exporting the same track again then both files are kept`() = runTest {
        Dispatchers.setMain(Dispatchers.Default.limitedParallelism(1))
        val id = insertTrack()

        withContext(Dispatchers.Main) {
            repeat(2) {
                export.start(id)
                export.messages.first()
            }
        }

        assertNotNull(savedExports.find("Song.m4a"))
        assertNotNull(savedExports.find("Song 2.m4a"))
    }

    @Test
    fun `given saved export when exports start over after a relaunch then the file is kept`() = runTest {
        val id = insertTrack()
        export.start(id)
        awaitResult(id)

        ExportFiles.removeAll()

        assertNotNull(savedExports.find("Song.m4a"))
    }

    @Test
    fun `given export deleted in Files when sharing then it is reported as missing`() = runTest {
        val id = insertTrack()
        export.start(id)
        awaitResult(id)
        export.messages.first()
        NSFileManager.defaultManager.removeItemAtURL(savedExports.find("Song.m4a")!!, error = null)

        export.share(id)

        assertTrue(shared.isEmpty())
        assertIs<ExportState.Missing>(assertIs<ExportMessage.Result>(export.messages.first()).state)
    }

    @Test
    fun `given saved export when restoring it then it is finished without another export`() = runTest {
        val id = insertTrack()
        savedExports.save(writeTemporaryFile("Song.m4a", ByteArray(10)))

        export.restore(id, "Song.m4a")

        assertEquals("Song.m4a", assertIs<ExportState.Finished>(awaitResult(id)).fileName)
        assertNull(savedExports.find("Song 2.m4a"))
    }

    @Test
    fun `given running export when it is cancelled then nothing is saved`() = runTest {
        val id = insertTrack(duration = 2.hours)
        export.start(id)
        cancelFromSystem.awaitValue { it != null }

        export.cancel(id)

        backgroundTask.isCancelled.awaitValue { it }
        assertNull(savedExports.find("Song.m4a"))
    }

    @Test
    fun `given file that cannot be written when exporting then the export fails and is logged`() = runTest {
        val id = insertTrack()
        val blocker = blockDirectoryOf(id)

        export.start(id)

        val state = awaitResult(id)
        NSFileManager.defaultManager.removeItemAtURL(blocker, error = null)
        assertEquals(ExportFailureReason.UNKNOWN, assertIs<ExportState.Failed>(state).reason)
        assertTrue(logger.messages.isNotEmpty())
    }

    @Test
    fun `given running export when the system cancels it then it is forgotten`() = runTest {
        val id = insertTrack(duration = 2.hours)
        export.openSheet(id)
        export.start(id)
        val cancelExport = cancelFromSystem.awaitValue { it != null }!!

        cancelExport()

        backgroundTask.isCancelled.awaitValue { it }
        assertTrue(backgroundTask.results.value.isEmpty())
        assertTrue(export.states.value.isEmpty())
        assertNull(export.openedSheet.value)
    }

    @Test
    fun `given closed sheet when export is running then it goes on`() = runTest {
        val id = insertTrack(duration = 60.seconds)
        export.openSheet(id)
        export.start(id)

        export.closeSheet()

        assertIs<ExportState.Finished>(awaitResult(id))
    }

    @Test
    fun `given finished export when listening then the click track is paused`() = runTest {
        val id = insertTrack()
        export.start(id)
        awaitResult(id)

        export.toggleListening(id)

        assertEquals(listOf<FakePlayerServiceAccess.Call>(FakePlayerServiceAccess.Call.Pause), playerServiceAccess.calls)
        assertTrue(assertIs<ExportState.Finished>(export.states.value[id]).isListening)
    }

    @Test
    fun `given listening when the click track starts playing then listening stops`() = runTest {
        val id = insertTrack()
        export.start(id)
        awaitResult(id)
        export.toggleListening(id)

        playerServiceAccess.playbackState.value = PlaybackState(id, PlayProgress(Duration.ZERO))

        assertEquals(false, assertNotNull(export.states.value[id] as? ExportState.Finished).isListening)
    }
}
