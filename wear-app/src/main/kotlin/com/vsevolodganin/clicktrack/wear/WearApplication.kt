package com.vsevolodganin.clicktrack.wear

import android.app.Application
import android.content.Context
import com.vsevolodganin.clicktrack.sync.WearSync
import com.vsevolodganin.clicktrack.sync.WearSyncOwner
import com.vsevolodganin.clicktrack.utils.cast
import dev.zacsweers.metro.createGraphFactory

class WearApplication : Application(), WearSyncOwner {

    val component: WearApplicationComponent by lazy(LazyThreadSafetyMode.NONE) {
        createGraphFactory<WearApplicationComponent.Factory>().create(this)
    }

    override val wearSync: WearSync get() = component.wearSync

    val playerComponent: WearPlayerComponent by lazy(LazyThreadSafetyMode.NONE) {
        component.playerComponentFactory.create()
    }

    override fun onCreate() {
        super.onCreate()
        migrate()
        wearSync.start()
    }

    private fun migrate() {
        component.userPreferences.appVersionCode.edit { fromVersion ->
            val toVersion = component.applicationBuildConfig.versionCode
            if (fromVersion != toVersion) component.clickTrackRepository.migrate(fromVersion, toVersion)
            toVersion
        }
    }
}

val Context.wearApplication: WearApplication
    get() = applicationContext.cast()
