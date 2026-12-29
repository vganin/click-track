package com.vsevolodganin.clicktrack.feedback

import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.essenty.lifecycle.stop
import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.player.PlayableContentProvider
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.settings.ScreenOnMode
import com.vsevolodganin.clicktrack.share.OpenedClickTracks
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.TestStringResolver
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json

class BeatEffectsImplTest {
    private val preferences = TestUserPreferences().repository
    private val player = FakePlayerServiceAccess()
    private val componentContext = TestComponentContext()
    private val vibrations = MutableStateFlow(emptyList<Boolean>())
    private val clickTracks = ClickTrackRepository(createTestDatabase(), Json)
    private val effects = BeatEffectsImpl(
        componentContext = componentContext.context,
        playerServiceAccess = player,
        playableContentProvider = PlayableContentProvider(
            clickTracks,
            OpenedClickTracks(),
            preferences,
            TestStringResolver(),
        ),
        userPreferences = preferences,
        vibrator = { isStrong -> vibrations.update { it + isStrong } },
    )

    @AfterTest
    fun tearDown() {
        componentContext.lifecycle.stop()
    }

    private fun playMetronome(position: Duration, isPaused: Boolean = false, notBefore: Duration? = null, duration: Duration = 2.seconds) {
        player.playbackState.value =
            PlaybackState(ClickTrackId.Builtin.Metronome, PlayProgress(position, isPaused, notBefore), duration = duration)
    }

    @Test
    fun `given vibration on when metronome crosses the bar then weak and strong beats vibrate once each`() = runBlocking {
        preferences.vibrateOnBeat.value = true

        playMetronome(1400.milliseconds)

        vibrations.awaitValue { it.size == 2 }
        delay(200.milliseconds)
        assertEquals(listOf(false, true), vibrations.value)
    }

    @Test
    fun `given flash on when metronome reaches the bar then a strong flash is shown without vibration`() = runBlocking {
        preferences.flashOnBeat.value = true
        val flash = async(start = CoroutineStart.UNDISPATCHED) { effects.flashes.first() }

        playMetronome(1800.milliseconds)

        assertEquals(BeatFlash(isStrong = true), flash.await())
        assertEquals(emptyList(), vibrations.value)
    }

    @Test
    fun `given output latency when playback starts then the first beat waits until it is heard`() = runBlocking {
        preferences.vibrateOnBeat.value = true
        val start = TimeSource.Monotonic.markNow()

        playMetronome(position = (-300).milliseconds, notBefore = Duration.ZERO)

        vibrations.awaitValue { it.isNotEmpty() }
        assertTrue(start.elapsedNow() >= 290.milliseconds)
    }

    @Test
    fun `given next loop when its position is reported at the beat then the beat is not repeated`() = runBlocking {
        preferences.vibrateOnBeat.value = true
        playMetronome(1900.milliseconds)
        vibrations.awaitValue { it.isNotEmpty() }

        playMetronome(Duration.ZERO)

        delay(200.milliseconds)
        assertEquals(listOf(true), vibrations.value)
    }

    @Test
    fun `given longer bar when the old one is still heard then beats follow the old one`() = runBlocking {
        preferences.vibrateOnBeat.value = true
        playMetronome(1450.milliseconds)
        vibrations.awaitValue { it.isNotEmpty() }

        preferences.metronomeTimeSignature.value = TimeSignature(5, 4)

        vibrations.awaitValue { it.size == 2 }
        assertEquals(listOf(false, true), vibrations.value)
    }

    @Test
    fun `given polyrhythm when it plays then its hits vibrate`() = runBlocking {
        preferences.vibrateOnBeat.value = true

        player.playbackState.value = PlaybackState(TwoLayerPolyrhythmId, PlayProgress(700.milliseconds), duration = 1.5.seconds)

        assertEquals(listOf(false, true), vibrations.awaitValue { it.size == 2 })
    }

    @Test
    fun `given hidden app when metronome plays then nothing vibrates until the app is back`() = runBlocking {
        preferences.vibrateOnBeat.value = true
        componentContext.lifecycle.stop()
        playMetronome(Duration.ZERO)
        delay(700.milliseconds)
        val whileHidden = vibrations.value

        componentContext.lifecycle.resume()

        vibrations.awaitValue { it.isNotEmpty() }
        assertEquals(emptyList(), whileHidden)
    }

    @Test
    fun `given effects off when metronome plays then nothing happens`() = runBlocking {
        playMetronome(1900.milliseconds)

        delay(300.milliseconds)

        assertEquals(emptyList(), vibrations.value)
    }

    @Test
    fun `given paused metronome when it stays on a beat then nothing vibrates`() = runBlocking {
        preferences.vibrateOnBeat.value = true

        playMetronome(Duration.ZERO, isPaused = true)

        delay(300.milliseconds)
        assertEquals(emptyList(), vibrations.value)
    }

    @Test
    fun `given count in when it leads into a click track then its beats and the first beat of the track vibrate`() = runBlocking {
        preferences.vibrateOnBeat.value = true
        val cue = Cue(bpm = 120.bpm, timeSignature = TimeSignature(2, 4), duration = CueDuration.Measures(4))
        val id = clickTracks.insert(ClickTrack(name = "Track", cues = listOf(cue), loop = false))

        player.playbackState.value =
            PlaybackState(id, PlayProgress((-1100).milliseconds, notBefore = (-1).seconds), duration = 4.seconds)

        assertEquals(listOf(true, false, true), vibrations.awaitValue { it.size == 3 })
    }

    @Test
    fun `given playing metronome when it stops then its next beats do not vibrate`() = runBlocking {
        preferences.vibrateOnBeat.value = true
        playMetronome(1900.milliseconds)
        vibrations.awaitValue { it.isNotEmpty() }

        player.playbackState.value = null

        delay(800.milliseconds)
        assertEquals(listOf(true), vibrations.value)
    }

    @Test
    fun `given playing metronome when it pauses then its next beats do not vibrate until it goes on`() = runBlocking {
        preferences.vibrateOnBeat.value = true
        playMetronome(1900.milliseconds)
        vibrations.awaitValue { it.isNotEmpty() }

        playMetronome(100.milliseconds, isPaused = true)
        delay(800.milliseconds)
        val whilePaused = vibrations.value
        playMetronome(100.milliseconds)

        assertEquals(listOf(true), whilePaused)
        assertEquals(listOf(true, false), vibrations.awaitValue { it.size == 2 })
    }

    @Test
    fun `given playing metronome when a sound test replaces it then its beats do not vibrate`() = runBlocking {
        preferences.vibrateOnBeat.value = true
        playMetronome(1900.milliseconds)
        vibrations.awaitValue { it.isNotEmpty() }

        val id = ClickTrackId.Builtin.ClickSoundsTest(ClickSoundsId.Builtin(BuiltinClickSounds.BEEP))
        player.playbackState.value = PlaybackState(id, PlayProgress(Duration.ZERO))

        delay(800.milliseconds)
        assertEquals(listOf(true), vibrations.value)
    }

    @Test
    fun `given sound test when it plays then nothing vibrates`() = runBlocking {
        preferences.vibrateOnBeat.value = true
        val id = ClickTrackId.Builtin.ClickSoundsTest(ClickSoundsId.Builtin(BuiltinClickSounds.BEEP))

        player.playbackState.value = PlaybackState(id, PlayProgress(Duration.ZERO))

        delay(300.milliseconds)
        assertEquals(emptyList(), vibrations.value)
    }

    @Test
    fun `given screen is not kept on when metronome plays then nothing vibrates`() = runBlocking {
        preferences.vibrateOnBeat.value = true
        preferences.screenOnMode.value = ScreenOnMode.OFF

        playMetronome(1900.milliseconds)

        delay(300.milliseconds)
        assertEquals(emptyList(), vibrations.value)
    }

    @Test
    fun `given repeated section when it starts over then the beat after it does not vibrate`() = runBlocking {
        preferences.vibrateOnBeat.value = true
        val metronome = PlaybackState(
            id = ClickTrackId.Builtin.Metronome,
            progress = PlayProgress(position = 900.milliseconds, notAfter = 999.milliseconds),
            duration = 2.seconds,
        )

        player.playbackState.value = metronome
        delay(300.milliseconds)
        player.playbackState.value = metronome.copy(progress = PlayProgress(position = 480.milliseconds, notAfter = 999.milliseconds))

        vibrations.awaitValue { it.isNotEmpty() }
        delay(200.milliseconds)
        assertEquals(1, vibrations.value.size)
    }
}
