package com.vsevolodganin.clicktrack.testutil

import com.vsevolodganin.clicktrack.share.SharedFiles
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSharedFiles : SharedFiles {
    data class SharedFile(val name: String, val text: String)

    val shared = MutableStateFlow<SharedFile?>(null)
    var chooseCount = 0
        private set

    override suspend fun share(name: String, text: String) {
        shared.value = SharedFile(name, text)
    }

    val openedUris = mutableListOf<String>()

    override fun choose() {
        chooseCount++
    }

    override fun open(uri: String) {
        openedUris += uri
    }
}
