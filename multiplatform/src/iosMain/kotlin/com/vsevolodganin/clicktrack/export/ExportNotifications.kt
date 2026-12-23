package com.vsevolodganin.clicktrack.export

import clicktrack.multiplatform.generated.resources.export_failed_storage
import clicktrack.multiplatform.generated.resources.export_failed_unknown
import clicktrack.multiplatform.generated.resources.export_notification_failed
import clicktrack.multiplatform.generated.resources.export_notification_finished
import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.link.AppLink
import com.vsevolodganin.clicktrack.link.AppLinks
import com.vsevolodganin.clicktrack.link.toUrl
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.utils.MultiplatformRes
import com.vsevolodganin.clicktrack.utils.string
import com.vsevolodganin.clicktrack.utils.time.toClockString
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import org.jetbrains.compose.resources.getString
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionProvisional
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationResponse
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.darwin.NSObject

interface ExportNotifications {
    fun requestAuthorization()

    suspend fun show(id: ClickTrackId.Database, state: ExportState)

    fun remove(id: ClickTrackId.Database)
}

@SingleIn(ApplicationScope::class)
@ContributesBinding(ApplicationScope::class)
@Inject
class ExportNotificationsImpl(
    private val appLinks: AppLinks,
) : ExportNotifications {
    private val center get() = UNUserNotificationCenter.currentNotificationCenter()

    private val delegate = Delegate(appLinks)

    fun handleTaps() {
        center.delegate = delegate
    }

    override fun requestAuthorization() {
        center.requestAuthorizationWithOptions(
            UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionProvisional,
        ) { _, _ -> }
    }

    override suspend fun show(id: ClickTrackId.Database, state: ExportState) {
        val body = when (state) {
            is ExportState.InProgress, is ExportState.Missing -> return
            is ExportState.Finished -> getString(
                MultiplatformRes.string.export_notification_finished,
                state.clickTrack.durationInTime.toClockString(),
                state.fileSize,
            )
            is ExportState.Failed -> getString(
                MultiplatformRes.string.export_notification_failed,
                getString(
                    when (state.reason) {
                        ExportFailureReason.NOT_ENOUGH_STORAGE -> MultiplatformRes.string.export_failed_storage
                        ExportFailureReason.UNKNOWN -> MultiplatformRes.string.export_failed_unknown
                    },
                ),
            )
        }
        val content = UNMutableNotificationContent()
        content.setTitle(state.clickTrack.name)
        content.setBody(body)
        val link = AppLink.Export(id, (state as? ExportState.Finished)?.fileName)
        content.setUserInfo(mapOf(LINK_KEY to link.toUrl()))
        center.addNotificationRequest(UNNotificationRequest.requestWithIdentifier(identifier(id), content, trigger = null), null)
    }

    override fun remove(id: ClickTrackId.Database) {
        center.removeDeliveredNotificationsWithIdentifiers(listOf(identifier(id)))
    }

    private fun identifier(id: ClickTrackId.Database) = "export/${id.value}"

    private class Delegate(private val appLinks: AppLinks) : NSObject(), UNUserNotificationCenterDelegateProtocol {
        override fun userNotificationCenter(
            center: UNUserNotificationCenter,
            didReceiveNotificationResponse: UNNotificationResponse,
            withCompletionHandler: () -> Unit,
        ) {
            (didReceiveNotificationResponse.notification.request.content.userInfo[LINK_KEY] as? String)?.let(appLinks::open)
            withCompletionHandler()
        }
    }

    private companion object {
        const val LINK_KEY = "link"
    }
}
