package com.vsevolodganin.clicktrack.di.module

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.uikit.LocalUIViewController
import androidx.compose.ui.window.ComposeUIViewController
import com.vsevolodganin.clicktrack.RootViewModel
import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.export.InAppExport
import com.vsevolodganin.clicktrack.language.LanguageStore
import com.vsevolodganin.clicktrack.link.AppLinkHandler
import com.vsevolodganin.clicktrack.migration.MigrationManager
import com.vsevolodganin.clicktrack.share.ClickTrackImporter
import com.vsevolodganin.clicktrack.theme.ThemeManager
import com.vsevolodganin.clicktrack.ui.RootView
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import platform.UIKit.UIViewController

@ContributesTo(MainControllerScope::class)
@BindingContainer
class MainViewControllerModule {

    @SingleIn(MainControllerScope::class)
    @Provides
    fun provideMainViewController(
        rootViewModel: RootViewModel,
        migrationManager: MigrationManager,
        themeManager: ThemeManager,
        languageStore: LanguageStore,
        inAppExport: InAppExport,
        appLinkHandler: AppLinkHandler,
        clickTrackImporter: ClickTrackImporter,
    ): UIViewController {
        return ComposeUIViewController {
            DisposableEffect(Unit) {
                migrationManager.tryMigrate()
                onDispose {}
            }

            LaunchedEffect(Unit) {
                appLinkHandler.handleLinks()
            }

            val viewController = LocalUIViewController.current
            LaunchedEffect(viewController) {
                themeManager.applyTo(viewController)
            }

            val appLanguage by languageStore.appLanguage.collectAsState()
            key(appLanguage) {
                RootView(rootViewModel, inAppExport, clickTrackImporter.messages)
            }
        }
    }
}
