package com.vsevolodganin.clicktrack.drawer

sealed interface DrawerMessage {
    data object NoExports : DrawerMessage

    data class ExportsNotOpened(val path: String) : DrawerMessage
}
