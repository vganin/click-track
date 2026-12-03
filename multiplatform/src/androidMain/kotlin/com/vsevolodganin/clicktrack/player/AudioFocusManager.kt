package com.vsevolodganin.clicktrack.player

import android.media.AudioManager
import android.media.AudioManager.AUDIOFOCUS_GAIN
import android.media.AudioManager.AUDIOFOCUS_LOSS
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.audio.AudioFocusRequestCompat
import androidx.media3.common.audio.AudioManagerCompat
import androidx.media3.common.util.UnstableApi
import com.vsevolodganin.clicktrack.di.component.PlayerServiceScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@OptIn(UnstableApi::class)
@SingleIn(PlayerServiceScope::class)
@Inject
class AudioFocusManager(
    private val audioManager: AudioManager,
) {
    private val hasFocus = MutableStateFlow(false)

    private val focusRequest = AudioFocusRequestCompat.Builder(AudioManagerCompat.AUDIOFOCUS_GAIN)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .setWillPauseWhenDucked(false)
        .setOnAudioFocusChangeListener { focusChange ->
            when (focusChange) {
                AUDIOFOCUS_GAIN -> {
                    hasFocus.tryEmit(true)
                }
                AUDIOFOCUS_LOSS -> {
                    hasFocus.tryEmit(false)
                }
            }
        }
        .build()

    fun hasFocus(): StateFlow<Boolean> = hasFocus

    fun requestAudioFocus(): Boolean {
        return when (AudioManagerCompat.requestAudioFocus(audioManager, focusRequest)) {
            AudioManager.AUDIOFOCUS_REQUEST_GRANTED -> true
            else -> false
        }.also {
            hasFocus.value = it
        }
    }

    fun releaseAudioFocus() {
        AudioManagerCompat.abandonAudioFocusRequest(audioManager, focusRequest)
        hasFocus.value = false
    }
}
