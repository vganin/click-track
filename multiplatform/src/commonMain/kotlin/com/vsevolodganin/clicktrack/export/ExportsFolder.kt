package com.vsevolodganin.clicktrack.export

interface ExportsFolder {
    suspend fun isEmpty(): Boolean

    suspend fun open(): Result

    sealed interface Result {
        data object Opened : Result

        data class Failed(val path: String) : Result
    }
}
