package com.vsevolodganin.clicktrack.share

interface SharedFiles {
    suspend fun share(name: String, text: String)

    fun choose()
}
