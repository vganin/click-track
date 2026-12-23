package com.vsevolodganin.clicktrack

import com.arkivanov.decompose.ComponentContext
import com.vsevolodganin.clicktrack.di.component.ApplicationComponent
import com.vsevolodganin.clicktrack.export.ExportBackgroundTasks
import com.vsevolodganin.clicktrack.player.PlaybackActivity
import dev.zacsweers.metro.createGraphFactory
import platform.UIKit.UIViewController

fun createApplicationComponent(
    playbackActivity: PlaybackActivity,
    exportBackgroundTasks: ExportBackgroundTasks,
): ApplicationComponent {
    return createGraphFactory<ApplicationComponent.Factory>()
        .create(playbackActivity, exportBackgroundTasks)
        .also { it.exportNotifications.handleTaps() }
}

fun createMainViewController(
    applicationComponent: ApplicationComponent,
    componentContext: ComponentContext,
): UIViewController {
    return applicationComponent
        .mainViewApplicationComponentFactory
        .create(componentContext)
        .mainViewController
}
