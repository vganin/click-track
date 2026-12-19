package com.vsevolodganin.clicktrack

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.vsevolodganin.clicktrack.player.PlayingNowNotificationPreview

@PreviewTest
@Preview(device = NOTIFICATION_DEVICE)
@Composable
fun PlayingNowNotification() = PlayingNowNotificationPreview()

@PreviewTest
@Preview(device = NOTIFICATION_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkPlayingNowNotification() = PlayingNowNotificationPreview()

private const val NOTIFICATION_DEVICE = "spec:width=400dp,height=400dp,dpi=320"
