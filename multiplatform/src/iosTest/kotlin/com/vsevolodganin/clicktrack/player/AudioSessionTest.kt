package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.testutil.RecordingLogger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryOptionMixWithOthers
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionInterruptionNotification
import platform.AVFAudio.AVAudioSessionInterruptionTypeBegan
import platform.AVFAudio.AVAudioSessionInterruptionTypeEnded
import platform.AVFAudio.AVAudioSessionInterruptionTypeKey
import platform.AVFAudio.AVAudioSessionRouteChangeNotification
import platform.AVFAudio.AVAudioSessionRouteChangeReasonKey
import platform.AVFAudio.AVAudioSessionRouteChangeReasonOldDeviceUnavailable
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNumber

@OptIn(ExperimentalCoroutinesApi::class)
class AudioSessionTest {
    private val audioSession = AudioSession(RecordingLogger())
    private val session = AVAudioSession.sharedInstance()

    private fun postInterruption(type: ULong) {
        NSNotificationCenter.defaultCenter.postNotificationName(
            AVAudioSessionInterruptionNotification,
            `object` = session,
            userInfo = mapOf<Any?, Any?>(AVAudioSessionInterruptionTypeKey to NSNumber(unsignedLong = type)),
        )
    }

    @Test
    fun `given mixing allowed when configuring then playback category mixes with others`() {
        val mixWithOthers = true

        audioSession.configure(mixWithOthers)

        assertEquals(AVAudioSessionCategoryPlayback, session.category)
        assertEquals(AVAudioSessionCategoryOptionMixWithOthers, session.categoryOptions and AVAudioSessionCategoryOptionMixWithOthers)
    }

    @Test
    fun `given mixing disallowed when configuring then playback category does not mix`() {
        val mixWithOthers = false

        audioSession.configure(mixWithOthers)

        assertEquals(0uL, session.categoryOptions and AVAudioSessionCategoryOptionMixWithOthers)
    }

    @Test
    fun `given observed interruptions when interruption begins then it is reported`() = runTest {
        var interruptions = 0
        backgroundScope.launch { audioSession.interruptions().collect { interruptions++ } }
        runCurrent()

        postInterruption(AVAudioSessionInterruptionTypeBegan)
        runCurrent()

        assertEquals(1, interruptions)
    }

    @Test
    fun `given observed interruptions when interruption ends then nothing is reported`() = runTest {
        var interruptions = 0
        backgroundScope.launch { audioSession.interruptions().collect { interruptions++ } }
        runCurrent()

        postInterruption(AVAudioSessionInterruptionTypeEnded)
        runCurrent()

        assertEquals(0, interruptions)
    }

    @Test
    fun `given observed disconnections when the output device disappears then it is reported`() = runTest {
        var disconnections = 0
        backgroundScope.launch { audioSession.outputDisconnections().collect { disconnections++ } }
        runCurrent()

        NSNotificationCenter.defaultCenter.postNotificationName(
            AVAudioSessionRouteChangeNotification,
            `object` = session,
            userInfo = mapOf<Any?, Any?>(
                AVAudioSessionRouteChangeReasonKey to NSNumber(unsignedLong = AVAudioSessionRouteChangeReasonOldDeviceUnavailable),
            ),
        )
        runCurrent()

        assertEquals(1, disconnections)
    }

    @Test
    fun `given followed setting when it changes then the category follows it`() = runTest {
        val mixWithOthers = MutableStateFlow(false)
        backgroundScope.launch { audioSession.followMixing(mixWithOthers) }
        runCurrent()

        mixWithOthers.value = true
        runCurrent()

        assertEquals(AVAudioSessionCategoryOptionMixWithOthers, session.categoryOptions and AVAudioSessionCategoryOptionMixWithOthers)
    }

    @Test
    fun `given observed failures when playback fails then it is reported`() = runTest {
        var failures = 0
        backgroundScope.launch { audioSession.playbackFailures().collect { failures++ } }
        runCurrent()

        audioSession.reportPlaybackFailure()
        runCurrent()

        assertEquals(1, failures)
    }
}
