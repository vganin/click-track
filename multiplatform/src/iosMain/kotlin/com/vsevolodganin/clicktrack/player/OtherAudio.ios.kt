package com.vsevolodganin.clicktrack.player

actual val PlaybackControls.canPlayWithOtherAudio: Boolean get() = this != PlaybackControls.PLAYER
