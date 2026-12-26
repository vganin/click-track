package com.vsevolodganin.clicktrack.di.component

import com.arkivanov.decompose.ComponentContext
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.Provides
import platform.UIKit.UIViewController

@GraphExtension(MainControllerScope::class)
interface MainViewControllerComponent {

    val mainViewController: UIViewController

    @GraphExtension.Factory
    fun interface Factory {
        fun create(@Provides componentContext: ComponentContext): MainViewControllerComponent
    }
}
