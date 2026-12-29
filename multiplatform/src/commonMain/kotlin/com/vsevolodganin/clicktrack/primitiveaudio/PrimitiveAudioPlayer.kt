package com.vsevolodganin.clicktrack.primitiveaudio

import com.vsevolodganin.clicktrack.player.PlayerEvent
import com.vsevolodganin.clicktrack.soundlibrary.SoundSourceProvider
import kotlin.time.Duration

expect class PrimitiveAudioPlayer {

    suspend fun play(
        startingAt: Duration,
        segments: Sequence<PlaybackSegment>,
        playerEvents: Sequence<PlayerEvent>,
        reportProgress: (PlayedPosition) -> Unit,
        soundSourceProvider: SoundSourceProvider,
    )

    fun prepare(soundSourceProvider: SoundSourceProvider)

    fun playingPosition(): Duration?

    fun stop()

    fun getLatencyMs(): Int
}
