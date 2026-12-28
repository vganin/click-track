package com.vsevolodganin.clicktrack.share

interface SharedFiles {
    suspend fun share(name: String, text: String)

    fun choose()
}

sealed interface SharedFileText {
    data class Text(val value: String) : SharedFileText

    data object TooLarge : SharedFileText

    data object Unreadable : SharedFileText
}
