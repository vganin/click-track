package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

expect val PlaybackControls.canPlayWithOtherAudio: Boolean

val UserPreferencesRepository.playsWithOtherAudio: Boolean
    get() = ignoreAudioFocus.value && playbackControls.value.orAvailable().canPlayWithOtherAudio

val UserPreferencesRepository.playsWithOtherAudioFlow: Flow<Boolean>
    get() = combine(ignoreAudioFocus.flow, playbackControls.flow) { ignoreAudioFocus, controls ->
        ignoreAudioFocus && controls.orAvailable().canPlayWithOtherAudio
    }.distinctUntilChanged()
