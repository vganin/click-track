package com.vsevolodganin.clicktrack.testutil

import com.vsevolodganin.clicktrack.utils.log.Logger

class RecordingLogger : Logger {
    val messages = mutableListOf<String>()

    override fun logError(tag: String, message: String) {
        messages += message
    }

    override fun logError(tag: String, message: String, throwable: Throwable?) {
        messages += message
    }
}
