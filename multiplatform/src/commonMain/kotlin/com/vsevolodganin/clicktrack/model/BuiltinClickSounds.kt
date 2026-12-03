package com.vsevolodganin.clicktrack.model

import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.sound_library_beep
import clicktrack.multiplatform.generated.resources.sound_library_claves
import clicktrack.multiplatform.generated.resources.sound_library_cowbell
import clicktrack.multiplatform.generated.resources.sound_library_drum_kit
import org.jetbrains.compose.resources.StringResource

enum class BuiltinClickSounds(
    val nameResource: StringResource,
    val storageKey: String,
    private val strongBeatFile: String,
    private val weakBeatFile: String,
) {
    BEEP(
        nameResource = Res.string.sound_library_beep,
        storageKey = "beep",
        strongBeatFile = "beep_strong.wav",
        weakBeatFile = "beep_weak.wav",
    ),
    CLAVES(
        nameResource = Res.string.sound_library_claves,
        storageKey = "claves",
        strongBeatFile = "claves_strong.wav",
        weakBeatFile = "claves_weak.wav",
    ),
    COWBELL(
        nameResource = Res.string.sound_library_cowbell,
        storageKey = "cowbell",
        strongBeatFile = "cowbell_strong.wav",
        weakBeatFile = "cowbell_weak.wav",
    ),
    DRUMS(
        nameResource = Res.string.sound_library_drum_kit,
        storageKey = "drum kit",
        strongBeatFile = "drumkit_base.wav",
        weakBeatFile = "drumkit_hat.wav",
    ),
    ;

    val sounds: ClickSounds by lazy {
        ClickSounds(
            strongBeat = ClickSoundSource(Res.getUri("files/$strongBeatFile")),
            weakBeat = ClickSoundSource(Res.getUri("files/$weakBeatFile")),
        )
    }
}
