package com.vsevolodganin.clicktrack.player

import android.app.Application
import android.content.Context
import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AudioFocusManagerTest : PlatformTest() {
    private val audioManager = ApplicationProvider.getApplicationContext<Application>().getSystemService(
        Context.AUDIO_SERVICE,
    ) as AudioManager
    private val manager = AudioFocusManager(audioManager)

    @Test
    fun `given granting system when requesting focus then focus is held`() {
        shadowOf(audioManager).setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_GRANTED)

        val granted = manager.requestAudioFocus()

        assertTrue(granted)
        assertTrue(manager.hasFocus().value)
    }

    @Test
    fun `given denying system when requesting focus then focus is not held`() {
        shadowOf(audioManager).setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_FAILED)

        val granted = manager.requestAudioFocus()

        assertFalse(granted)
        assertFalse(manager.hasFocus().value)
    }

    @Test
    fun `given held focus when releasing then focus request is abandoned`() {
        manager.requestAudioFocus()

        manager.releaseAudioFocus()

        assertFalse(manager.hasFocus().value)
        assertEquals(true, shadowOf(audioManager).lastAbandonedAudioFocusRequest != null)
    }

    @Test
    fun `given held focus when system takes it away then focus is lost`() {
        manager.requestAudioFocus()

        shadowOf(audioManager).lastAudioFocusRequest.listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS)

        assertFalse(manager.hasFocus().value)
    }

    @Test
    fun `given lost focus when system returns it then focus is held again`() {
        manager.requestAudioFocus()
        val listener = shadowOf(audioManager).lastAudioFocusRequest.listener
        listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS)

        listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN)

        assertTrue(manager.hasFocus().value)
    }

    @Test
    fun `given held focus when transient loss happens then focus is kept`() {
        manager.requestAudioFocus()

        shadowOf(audioManager).lastAudioFocusRequest.listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)

        assertTrue(manager.hasFocus().value)
    }
}
