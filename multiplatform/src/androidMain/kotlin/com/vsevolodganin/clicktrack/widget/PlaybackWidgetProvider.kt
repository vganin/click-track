package com.vsevolodganin.clicktrack.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.vsevolodganin.clicktrack.applicationComponent
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch

class PlaybackWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = PlaybackWidgetAction.entries.firstOrNull { it.intentAction == intent.action }
        if (action != null) {
            launch(context) { perform(action) }
        } else {
            super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        launch(context) { update() }
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle?) {
        launch(context) { update() }
    }

    @OptIn(DelicateCoroutinesApi::class)
    private fun launch(context: Context, block: suspend PlaybackWidget.() -> Unit) {
        val widget = context.applicationComponent.playbackWidget
        val pendingResult = goAsync()
        GlobalScope.launch(Dispatchers.Main) {
            try {
                widget.block()
            } finally {
                pendingResult?.finish()
            }
        }
    }

    companion object {
        fun intent(context: Context, action: PlaybackWidgetAction): Intent {
            return Intent(context, PlaybackWidgetProvider::class.java)
                .setAction(action.intentAction)
                .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        }

        private val PlaybackWidgetAction.intentAction: String get() = "com.vsevolodganin.clicktrack.widget.$name"
    }
}
