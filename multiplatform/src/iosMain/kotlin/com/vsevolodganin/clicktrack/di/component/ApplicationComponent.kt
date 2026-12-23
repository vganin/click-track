package com.vsevolodganin.clicktrack.di.component

import com.vsevolodganin.clicktrack.export.ExportBackgroundTasks
import com.vsevolodganin.clicktrack.export.ExportNotificationsImpl
import com.vsevolodganin.clicktrack.link.AppLinks
import com.vsevolodganin.clicktrack.player.PlaybackActivity
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides

@DependencyGraph(ApplicationScope::class)
interface ApplicationComponent {

    val mainViewApplicationComponentFactory: MainViewControllerComponent.Factory

    val exportNotifications: ExportNotificationsImpl

    val appLinks: AppLinks

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides playbackActivity: PlaybackActivity,
            @Provides exportBackgroundTasks: ExportBackgroundTasks,
        ): ApplicationComponent
    }
}
