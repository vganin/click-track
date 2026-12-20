package com.vsevolodganin.clicktrack

import com.vsevolodganin.clicktrack.drawer.DrawerViewModel
import com.vsevolodganin.clicktrack.feedback.PlaybackFeedback

interface RootViewModel {
    val drawer: DrawerViewModel
    val screens: ScreenStackState
    val playbackFeedback: PlaybackFeedback
}
