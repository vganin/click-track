package com.vsevolodganin.clicktrack.export

interface ExportBackgroundTasks {
    fun begin(title: String, subtitle: String, onCancel: () -> Unit): ExportBackgroundTask?
}

interface ExportBackgroundTask {
    fun update(progress: Float)

    fun finish(title: String, subtitle: String, isSuccessful: Boolean): Boolean

    fun cancel()
}
