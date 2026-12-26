package com.vsevolodganin.clicktrack.wear

import android.app.Application
import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.di.component.PlayerServiceScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.Provides

@DependencyGraph(ApplicationScope::class)
interface WearApplicationComponent {

    val metronome: WearMetronome
    val metronomeServiceComponentFactory: MetronomeServiceComponent.Factory

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides application: Application): WearApplicationComponent
    }
}

@GraphExtension(PlayerServiceScope::class)
interface MetronomeServiceComponent {

    fun inject(service: MetronomeService)

    @GraphExtension.Factory
    fun interface Factory {
        fun create(): MetronomeServiceComponent
    }
}
