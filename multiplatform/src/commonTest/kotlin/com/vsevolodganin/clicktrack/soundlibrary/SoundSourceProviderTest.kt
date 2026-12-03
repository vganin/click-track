package com.vsevolodganin.clicktrack.soundlibrary

import com.vsevolodganin.clicktrack.model.ClickSoundSource
import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.model.ClickSounds
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.bpm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow

class SoundSourceProviderTest {
    @Test
    fun `given no sounds when providing source then null is returned`() {
        val provider = SoundSourceProvider(MutableStateFlow(null))

        val source = provider.provide(ClickSoundType.STRONG)

        assertNull(source)
    }

    @Test
    fun `given sounds updated after creation when providing sources then current sources are returned`() {
        val sounds = MutableStateFlow<ClickSounds?>(null)
        val provider = SoundSourceProvider(sounds)
        sounds.value = ClickSounds(ClickSoundSource("strong"), ClickSoundSource("weak"))

        val sources = listOf(provider.provide(ClickSoundType.STRONG), provider.provide(ClickSoundType.WEAK))

        assertEquals(listOf(ClickSoundSource("strong"), ClickSoundSource("weak")), sources)
    }

    @Test
    fun `given sound test when creating its click track then it is a looped measure at 120 bpm`() {
        val expectedDuration = 2.seconds

        val clickTrack = soundTestClickTrack()

        assertEquals(true, clickTrack.loop)
        assertEquals(120.bpm, clickTrack.cues.single().bpm)
        assertEquals(CueDuration.Beats(4), clickTrack.cues.single().duration)
        assertEquals(expectedDuration, clickTrack.durationInTime)
    }
}
