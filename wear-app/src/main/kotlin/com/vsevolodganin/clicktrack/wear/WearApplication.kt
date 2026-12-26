package com.vsevolodganin.clicktrack.wear

import android.app.Application
import android.content.Context
import com.vsevolodganin.clicktrack.utils.cast
import dev.zacsweers.metro.createGraphFactory

class WearApplication : Application() {

    val component: WearApplicationComponent by lazy(LazyThreadSafetyMode.NONE) {
        createGraphFactory<WearApplicationComponent.Factory>().create(this)
    }
}

val Context.wearComponent: WearApplicationComponent
    get() = applicationContext.cast<WearApplication>().component
