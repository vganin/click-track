package com.vsevolodganin.clicktrack.testutil

import com.vsevolodganin.clicktrack.feedback.BeatEffects
import com.vsevolodganin.clicktrack.feedback.BeatFlash
import kotlinx.coroutines.flow.MutableSharedFlow

class FakeBeatEffects : BeatEffects {
    override val flashes = MutableSharedFlow<BeatFlash>()
}
