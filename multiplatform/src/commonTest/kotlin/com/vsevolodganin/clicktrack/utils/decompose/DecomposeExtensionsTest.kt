package com.vsevolodganin.clicktrack.utils.decompose

import com.arkivanov.essenty.lifecycle.LifecycleOwner
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.create
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.statekeeper.StateKeeperDispatcher
import com.arkivanov.essenty.statekeeper.StateKeeperOwner
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive

class DecomposeExtensionsTest {
    @Test
    fun `given created lifecycle when creating coroutine scope then scope is active`() {
        val owner = lifecycleOwner()

        val scope = owner.coroutineScope(Dispatchers.Unconfined)

        assertTrue(scope.isActive)
    }

    @Test
    fun `given scope bound to lifecycle when lifecycle is destroyed then scope is cancelled`() {
        val owner = lifecycleOwner()
        val scope = owner.coroutineScope(Dispatchers.Unconfined)

        owner.lifecycle.destroy()

        assertFalse(scope.isActive)
    }

    @Test
    fun `given no saved state when consuming state then null is returned`() {
        val owner = stateKeeperOwner(StateKeeperDispatcher())

        val state = owner.consumeSavedState<String>()

        assertNull(state)
    }

    @Test
    fun `given registered state when recreating with saved state then state is restored`() {
        val dispatcher = StateKeeperDispatcher()
        stateKeeperOwner(dispatcher).registerSaveStateFor(MutableStateFlow("saved"))
        val recreated = stateKeeperOwner(StateKeeperDispatcher(dispatcher.save()))

        val state = recreated.consumeSavedState<String>()

        assertEquals("saved", state)
    }

    @Test
    fun `given deep stack when resetting to configuration then root is kept and rest is replaced`() {
        val navigation =
            RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.Metronome, ScreenConfiguration.About))

        navigation.navigation.resetTo(ScreenConfiguration.Settings)

        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.Settings), navigation.stack)
    }

    @Test
    fun `given configuration on top when pushing it if unique then stack is unchanged`() {
        val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.Metronome))

        navigation.navigation.pushIfUnique(ScreenConfiguration.Metronome)

        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.Metronome), navigation.stack)
    }

    @Test
    fun `given other configuration on top when pushing if unique then configuration is pushed`() {
        val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.Metronome))

        navigation.navigation.pushIfUnique(ScreenConfiguration.About)

        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.Metronome, ScreenConfiguration.About), navigation.stack)
    }

    @Test
    fun `given edit screen in stack when resetting to configuration then edit screen stays below it`() {
        val edit = ScreenConfiguration.EditClickTrack(ClickTrackId.Database(1))
        val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, edit, ScreenConfiguration.About))

        navigation.navigation.resetTo(ScreenConfiguration.Settings)

        assertEquals(listOf(ScreenConfiguration.ClickTrackList, edit, ScreenConfiguration.Settings), navigation.stack)
    }

    @Test
    fun `given play screen below edit screen when resetting to it then it moves to the top`() {
        val play = ScreenConfiguration.PlayClickTrack(ClickTrackId.Database(1))
        val edit = ScreenConfiguration.EditClickTrack(ClickTrackId.Database(1))
        val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, play, edit))

        navigation.navigation.resetTo(play)

        assertEquals(listOf(ScreenConfiguration.ClickTrackList, edit, play), navigation.stack)
    }

    @Test
    fun `given configuration in back stack when pushing it if unique then it moves to the top`() {
        val navigation =
            RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.Metronome, ScreenConfiguration.About))

        navigation.navigation.pushIfUnique(ScreenConfiguration.Metronome)

        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.About, ScreenConfiguration.Metronome), navigation.stack)
    }

    private fun lifecycleOwner() = object : LifecycleOwner {
        override val lifecycle = LifecycleRegistry().apply { create() }
    }

    private fun stateKeeperOwner(dispatcher: StateKeeperDispatcher) = object : StateKeeperOwner {
        override val stateKeeper = dispatcher
    }
}
