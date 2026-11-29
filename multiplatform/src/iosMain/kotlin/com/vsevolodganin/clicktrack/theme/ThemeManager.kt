package com.vsevolodganin.clicktrack.theme

import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSProcessInfoPowerStateDidChangeNotification
import platform.Foundation.lowPowerModeEnabled
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIViewController

@SingleIn(MainControllerScope::class)
@Inject
class ThemeManager(
    private val userPreferences: UserPreferencesRepository,
) {
    suspend fun applyTo(viewController: UIViewController) {
        combine(userPreferences.theme.flow, isLowPowerModeEnabled(), ::userInterfaceStyle)
            .distinctUntilChanged()
            .collect { style ->
                viewController.overrideUserInterfaceStyle = style
                viewController.view.window?.overrideUserInterfaceStyle = style
            }
    }

    private fun userInterfaceStyle(theme: Theme, isLowPowerModeEnabled: Boolean): UIUserInterfaceStyle {
        return when (theme) {
            Theme.LIGHT -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
            Theme.DARK -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
            Theme.SYSTEM -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
            Theme.AUTO -> if (isLowPowerModeEnabled) {
                UIUserInterfaceStyle.UIUserInterfaceStyleDark
            } else {
                UIUserInterfaceStyle.UIUserInterfaceStyleLight
            }
        }
    }

    private fun isLowPowerModeEnabled(): Flow<Boolean> = callbackFlow {
        val processInfo = NSProcessInfo.processInfo
        val observer = NSNotificationCenter.defaultCenter.addObserverForName(
            name = NSProcessInfoPowerStateDidChangeNotification,
            `object` = null,
            queue = null,
        ) { _ ->
            trySend(processInfo.lowPowerModeEnabled)
        }
        send(processInfo.lowPowerModeEnabled)
        awaitClose { NSNotificationCenter.defaultCenter.removeObserver(observer) }
    }.distinctUntilChanged()
}
