package com.vsevolodganin.clicktrack.di.component

import com.vsevolodganin.clicktrack.widget.HomeScreenWidgetController
import dev.zacsweers.metro.GraphExtension

@GraphExtension(PlayerServiceScope::class)
interface PlayerServiceComponent {

    val homeScreenWidgetController: HomeScreenWidgetController

    val mainViewControllerComponentFactory: MainViewControllerComponent.Factory

    @GraphExtension.Factory
    fun interface Factory {
        fun create(): PlayerServiceComponent
    }
}
