package com.vsevolodganin.clicktrack.testutil

import com.vsevolodganin.clicktrack.feedback.BeatEffects
import com.vsevolodganin.clicktrack.feedback.BeatFlash
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeBeatEffects : BeatEffects {
    override val isActive = MutableStateFlow(false)
    override val flashes = MutableSharedFlow<BeatFlash>()
}
