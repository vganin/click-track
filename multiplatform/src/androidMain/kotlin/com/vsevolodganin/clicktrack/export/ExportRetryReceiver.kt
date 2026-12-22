package com.vsevolodganin.clicktrack.export

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.work.WorkManager
import com.vsevolodganin.clicktrack.model.ClickTrackId

class ExportRetryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_CLICK_TRACK_ID, -1L)
            .takeIf { it >= 0 }
            ?.let(ClickTrackId::Database)
            ?: return

        NotificationManagerCompat.from(context).cancelExportResult(id)
        WorkManager.getInstance(context).enqueueExport(id)
    }

    companion object {
        fun intent(context: Context, id: ClickTrackId.Database): Intent {
            return Intent(context, ExportRetryReceiver::class.java)
                .setData("clicktrack:export/${id.value}".toUri())
                .putExtra(EXTRA_CLICK_TRACK_ID, id.value)
        }

        private const val EXTRA_CLICK_TRACK_ID = "click_track_id"
    }
}
