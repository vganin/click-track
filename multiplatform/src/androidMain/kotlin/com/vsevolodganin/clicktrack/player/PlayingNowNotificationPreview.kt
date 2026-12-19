package com.vsevolodganin.clicktrack.player

import android.app.Notification
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import clicktrack.multiplatform.generated.resources.player_service_notification_pause
import clicktrack.multiplatform.generated.resources.player_service_notification_playing_now
import clicktrack.multiplatform.generated.resources.player_service_notification_resume
import clicktrack.multiplatform.generated.resources.player_service_notification_stop
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.utils.MultiplatformRes
import com.vsevolodganin.clicktrack.utils.compose.LightModePreview
import org.jetbrains.compose.resources.stringResource

@LightModePreview
@Composable
fun PlayingNowNotificationPreview() = ClickTrackTheme {
    val context = LocalContext.current
    val content = PlayingNowNotificationContent(
        title = stringResource(MultiplatformRes.string.player_service_notification_playing_now),
        text = "Metronome",
        isPaused = false,
        stopLabel = stringResource(MultiplatformRes.string.player_service_notification_stop),
        pauseLabel = stringResource(MultiplatformRes.string.player_service_notification_pause),
        resumeLabel = stringResource(MultiplatformRes.string.player_service_notification_resume),
    )
    val notification = remember(content) {
        buildPlayingNowNotification(
            context = context,
            channelId = "preview",
            content = content,
            intents = PlayingNowNotificationIntents(content = null, stop = null, pause = null, resume = null),
        )
    }
    val builder = remember(notification) { Notification.Builder.recoverBuilder(context, notification) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        NotificationViews(builder.createContentView())
        NotificationViews(builder.createBigContentView())
    }
}

@Composable
private fun NotificationViews(remoteViews: RemoteViews) {
    AndroidView(
        modifier = Modifier.fillMaxWidth(),
        factory = { context ->
            FrameLayout(context).apply {
                addView(remoteViews.apply(context, this))
            }
        },
    )
}
