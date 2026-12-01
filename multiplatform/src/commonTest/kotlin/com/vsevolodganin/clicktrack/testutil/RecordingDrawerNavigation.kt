package com.vsevolodganin.clicktrack.testutil

import com.vsevolodganin.clicktrack.drawer.DrawerNavigation

class RecordingDrawerNavigation : DrawerNavigation {
    var isOpened: Boolean? = null
        private set

    override fun openDrawer() {
        isOpened = true
    }

    override fun closeDrawer() {
        isOpened = false
    }
}
