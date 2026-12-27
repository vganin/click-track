package com.vsevolodganin.clicktrack.di.component

import android.app.Application
import com.vsevolodganin.clicktrack.MainApplication
import com.vsevolodganin.clicktrack.player.PlayingNow
import com.vsevolodganin.clicktrack.widget.PlaybackWidget
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides

@DependencyGraph(ApplicationScope::class)
interface ApplicationComponent {

    fun inject(mainApplication: MainApplication)

    val mainActivityComponentFactory: MainActivityComponent.Factory
    val exportWorkerComponentFactory: ExportWorkerComponent.Factory
    val playerServiceComponentFactory: PlayerServiceComponent.Factory
    val playingNow: PlayingNow
    val playbackWidget: PlaybackWidget

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides application: Application): ApplicationComponent
    }
}
