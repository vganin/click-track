package com.vsevolodganin.clicktrack.export

import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.link.AppLink
import com.vsevolodganin.clicktrack.link.AppLinks
import com.vsevolodganin.clicktrack.link.toUrl
import com.vsevolodganin.clicktrack.model.ClickTrackId
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CompletableDeferred
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionProvisional
import platform.UserNotifications.UNAuthorizationOptions
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationInterruptionLevel
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptions
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationResponse
import platform.UserNotifications.UNNotificationSettingEnabled
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.darwin.NSObject

interface ExportNotifications {
    fun requestAuthorization()

    suspend fun show(id: ClickTrackId.Database, state: ExportState): Boolean

    suspend fun addSilently(id: ClickTrackId.Database, state: ExportState)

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

    private var authorization: CompletableDeferred<Unit>? = null

    fun setUp() {
        center.delegate = delegate
    }

    override fun requestAuthorization() {
        authorization = requestAuthorization(UNAuthorizationOptionAlert)
    }

    override suspend fun show(id: ClickTrackId.Database, state: ExportState): Boolean {
        authorization?.await()
        add(id, state, UNNotificationInterruptionLevel.UNNotificationInterruptionLevelActive)
        return canPopUp()
    }

    override suspend fun addSilently(id: ClickTrackId.Database, state: ExportState) {
        requestAuthorization(UNAuthorizationOptionAlert or UNAuthorizationOptionProvisional).await()
        add(id, state, UNNotificationInterruptionLevel.UNNotificationInterruptionLevelPassive)
    }

    private fun requestAuthorization(options: UNAuthorizationOptions): CompletableDeferred<Unit> {
        val answer = CompletableDeferred<Unit>()
        center.requestAuthorizationWithOptions(options) { _, _ -> answer.complete(Unit) }
        return answer
    }

    private suspend fun add(id: ClickTrackId.Database, state: ExportState, level: UNNotificationInterruptionLevel) {
        val text = exportResultText(state) ?: return
        val content = UNMutableNotificationContent()
        content.setInterruptionLevel(level)
        content.setTitle(text.title)
        content.setBody(text.details)
        val link = AppLink.Export(id, (state as? ExportState.Finished)?.fileName)
        content.setUserInfo(mapOf(LINK_KEY to link.toUrl()))
        val isAdded = CompletableDeferred<Unit>()
        center.addNotificationRequest(UNNotificationRequest.requestWithIdentifier(identifier(id), content, trigger = null)) {
            isAdded.complete(Unit)
        }
        isAdded.await()
    }

    override fun remove(id: ClickTrackId.Database) {
        center.removeDeliveredNotificationsWithIdentifiers(listOf(identifier(id)))
    }

    private suspend fun canPopUp(): Boolean {
        val answer = CompletableDeferred<Boolean>()
        center.getNotificationSettingsWithCompletionHandler { settings ->
            answer.complete(settings?.alertSetting == UNNotificationSettingEnabled)
        }
        return answer.await()
    }

    private fun identifier(id: ClickTrackId.Database) = "export/${id.value}"

    private class Delegate(private val appLinks: AppLinks) : NSObject(), UNUserNotificationCenterDelegateProtocol {
        override fun userNotificationCenter(
            center: UNUserNotificationCenter,
            willPresentNotification: UNNotification,
            withCompletionHandler: (UNNotificationPresentationOptions) -> Unit,
        ) {
            val level = willPresentNotification.request.content.interruptionLevel
            val isSilent = level == UNNotificationInterruptionLevel.UNNotificationInterruptionLevelPassive
            withCompletionHandler(
                if (isSilent) {
                    UNNotificationPresentationOptionList
                } else {
                    UNNotificationPresentationOptionBanner or UNNotificationPresentationOptionList
                },
            )
        }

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
