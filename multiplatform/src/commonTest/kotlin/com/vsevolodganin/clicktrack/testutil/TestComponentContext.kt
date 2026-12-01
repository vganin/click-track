package com.vsevolodganin.clicktrack.testutil

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.backhandler.BackDispatcher
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.essenty.statekeeper.SerializableContainer
import com.arkivanov.essenty.statekeeper.StateKeeperDispatcher

class TestComponentContext(savedState: SerializableContainer? = null) {
    val lifecycle = LifecycleRegistry().apply { resume() }
    val stateKeeper = StateKeeperDispatcher(savedState)
    val backDispatcher = BackDispatcher()
    val context: ComponentContext = DefaultComponentContext(
        lifecycle = lifecycle,
        stateKeeper = stateKeeper,
        backHandler = backDispatcher,
    )

    fun recreate(): TestComponentContext = TestComponentContext(stateKeeper.save())
}
