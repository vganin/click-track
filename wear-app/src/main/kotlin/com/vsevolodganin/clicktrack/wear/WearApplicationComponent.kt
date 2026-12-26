package com.vsevolodganin.clicktrack.wear

import android.app.Application
import com.vsevolodganin.clicktrack.common.ApplicationBuildConfig
import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.di.component.PlayerServiceScope
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.sync.WearSync
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.Provides

@DependencyGraph(ApplicationScope::class)
interface WearApplicationComponent {

    val metronome: WearMetronome
    val clickTrackEditor: ClickTrackEditor
    val training: WearTraining
    val wearSync: WearSync
    val clickTrackRepository: ClickTrackRepository
    val userPreferences: UserPreferencesRepository
    val applicationBuildConfig: ApplicationBuildConfig
    val playerComponentFactory: WearPlayerComponent.Factory

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides application: Application): WearApplicationComponent
    }
}

@GraphExtension(PlayerServiceScope::class)
interface WearPlayerComponent {

    fun inject(service: MetronomeService)

    @GraphExtension.Factory
    fun interface Factory {
        fun create(): WearPlayerComponent
    }
}
