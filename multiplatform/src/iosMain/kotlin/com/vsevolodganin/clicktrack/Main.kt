package com.vsevolodganin.clicktrack

import com.arkivanov.decompose.ComponentContext
import com.vsevolodganin.clicktrack.di.component.ApplicationComponent
import com.vsevolodganin.clicktrack.di.component.PlayerServiceComponent
import com.vsevolodganin.clicktrack.export.ExportBackgroundTasks
import com.vsevolodganin.clicktrack.player.PlaybackActivity
import com.vsevolodganin.clicktrack.widget.HomeScreenWidget
import dev.zacsweers.metro.createGraphFactory
import platform.UIKit.UIViewController

fun createApplicationComponent(
    playbackActivity: PlaybackActivity,
    exportBackgroundTasks: ExportBackgroundTasks,
    homeScreenWidget: HomeScreenWidget,
): ApplicationComponent {
    return createGraphFactory<ApplicationComponent.Factory>()
        .create(playbackActivity, exportBackgroundTasks, homeScreenWidget)
        .also { it.exportNotifications.setUp() }
}

fun createMainViewController(
    playerServiceComponent: PlayerServiceComponent,
    componentContext: ComponentContext,
): UIViewController {
    playerServiceComponent.homeScreenWidgetController
    return playerServiceComponent
        .mainViewControllerComponentFactory
        .create(componentContext)
        .mainViewController
}
