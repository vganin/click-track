package com.vsevolodganin.clicktrack.export

import com.vsevolodganin.clicktrack.model.ClickSoundSource
import com.vsevolodganin.clicktrack.model.ClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.primitiveaudio.PrimitiveAudioExtractor
import com.vsevolodganin.clicktrack.primitiveaudio.PrimitiveAudioMonoRenderer
import com.vsevolodganin.clicktrack.primitiveaudio.PrimitiveAudioProvider
import com.vsevolodganin.clicktrack.soundlibrary.UserSelectedSounds
import com.vsevolodganin.clicktrack.soundlibrary.UserSoundFiles
import com.vsevolodganin.clicktrack.storage.ClickSoundsRepository
import com.vsevolodganin.clicktrack.testutil.RecordingLogger
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import com.vsevolodganin.clicktrack.testutil.writeTemporaryWav
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import platform.AVFoundation.AVURLAsset
import platform.Foundation.NSFileManager

@OptIn(ExperimentalForeignApi::class)
class ExportToAudioFileTest {
    private val userSoundFiles = UserSoundFiles()
    private val logger = RecordingLogger()
    private val preferences = TestUserPreferences().repository
    private val clickSoundsRepository = ClickSoundsRepository(createTestDatabase(), Json)
    private val export = ExportToAudioFile(
        primitiveAudioMonoRendererFactory = { sampleRate ->
            PrimitiveAudioMonoRenderer(sampleRate, PrimitiveAudioProvider(PrimitiveAudioExtractor(userSoundFiles, logger)))
        },
        userSelectedSounds = UserSelectedSounds(preferences, clickSoundsRepository),
    )

    private val directory = ExportFiles.createDirectory(ClickTrackId.Database(1))
    private var progress = 0f

    private val clickTrack = ClickTrack(
        name = "Song: Part/1",
        cues = listOf(Cue(bpm = 120.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Time(2.seconds))),
        loop = false,
    )

    @Test
    fun `given selected user sounds when exporting then m4a file of click track duration is written`() = runTest {
        val sound = writeTemporaryWav("click.wav", ShortArray(400) { 8000 }, sampleRate = 8000, channelCount = 1).absoluteString!!
        clickSoundsRepository.insert(ClickSounds(ClickSoundSource(sound), ClickSoundSource(sound)))
        preferences.selectedSoundsId.value = ClickSoundsId.Database(1)
        preferences.selectedSoundsId.flow.awaitValue { it == ClickSoundsId.Database(1) }

        val url = export.export(clickTrack, directory) { progress = it }

        assertTrue(NSFileManager.defaultManager.fileExistsAtPath(url.path!!))
        val seconds = AVURLAsset(uRL = url, options = null).duration.useContents { value.toDouble() / timescale }
        assertEquals(2.0, seconds, 0.1)
        assertEquals(1f, progress, 0.01f)
    }

    @Test
    fun `given name with forbidden characters when exporting then file name is sanitized`() = runTest {
        val track = clickTrack

        val url = export.export(track, directory) {}

        assertEquals("Song_ Part_1.m4a", url.lastPathComponent)
    }

    @Test
    fun `given blank name when exporting then default file name is used`() = runTest {
        val track = clickTrack.copy(name = " ")

        val url = export.export(track, directory) {}

        assertEquals("Click Track.m4a", url.lastPathComponent)
    }
}
