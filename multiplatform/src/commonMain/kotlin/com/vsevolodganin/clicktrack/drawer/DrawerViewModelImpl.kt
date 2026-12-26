package com.vsevolodganin.clicktrack.drawer

import com.arkivanov.decompose.Cancellation
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.subscribe
import com.arkivanov.essenty.lifecycle.doOnStart
import com.arkivanov.essenty.lifecycle.doOnStop
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.ScreenStack
import com.vsevolodganin.clicktrack.ScreenStackNavigation
import com.vsevolodganin.clicktrack.ScreenStackState
import com.vsevolodganin.clicktrack.export.ExportsFolder
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.utils.decompose.coroutineScope
import com.vsevolodganin.clicktrack.utils.decompose.resetTo
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@AssistedInject
class DrawerViewModelImpl(
    @Assisted componentContext: ComponentContext,
    private val stackNavigation: ScreenStackNavigation,
    private val drawerNavigationSource: DrawerNavigationSource,
    screenStackState: ScreenStackState,
    userPreferences: UserPreferencesRepository,
    private val exportsFolder: ExportsFolder,
) : DrawerViewModel, ComponentContext by componentContext {

    @AssistedFactory
    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
        ): DrawerViewModelImpl
    }

    private val scope = coroutineScope()
    private val messageChannel = Channel<DrawerMessage>(Channel.CONFLATED)

    private val _state: MutableStateFlow<DrawerState> = MutableStateFlow(
        DrawerState(
            isOpened = false,
            selectedItem = null,
        ),
    )

    override val state: StateFlow<DrawerState> = _state
    override val messages = messageChannel.receiveAsFlow()

    private val onScreenStackChange = { stack: ScreenStack ->
        _state.update { it.copy(selectedItem = stack.active.configuration.toSelectedItem()) }
    }

    init {
        with(lifecycle) {
            var cancellation: Cancellation? = null
            doOnStart {
                cancellation = drawerNavigationSource.subscribe(::updateOpenedState)
                scope.launch { refreshHasExports() }
            }
            doOnStop { cancellation?.cancel() }
        }

        scope.launch {
            combine(
                userPreferences.metronomeBpm.flow,
                userPreferences.polyrhythm.flow,
                userPreferences.selectedSoundsId.flow,
                ::Triple,
            ).collect { (bpm, polyrhythm, soundsId) ->
                _state.update { it.copy(metronomeBpm = bpm, polyrhythm = polyrhythm, soundsId = soundsId) }
            }
        }

        screenStackState.subscribe(lifecycle, observer = onScreenStackChange)
    }

    override fun navigateToMetronome() = resetTo(ScreenConfiguration.Metronome)

    override fun navigateToTraining() = resetTo(ScreenConfiguration.Training)

    override fun navigateToPolyrhythms() = resetTo(ScreenConfiguration.Polyrhythms)

    override fun navigateToSoundLibrary() = resetTo(ScreenConfiguration.SoundLibrary)

    override fun openExports() {
        closeDrawer()
        scope.launch {
            if (!refreshHasExports()) {
                messageChannel.send(DrawerMessage.NoExports)
                return@launch
            }
            when (val result = exportsFolder.open()) {
                ExportsFolder.Result.Opened -> Unit
                is ExportsFolder.Result.Failed -> messageChannel.send(DrawerMessage.ExportsNotOpened(result.path))
            }
        }
    }

    override fun navigateToSettings() = resetTo(ScreenConfiguration.Settings)

    override fun navigateToAbout() = resetTo(ScreenConfiguration.About)

    private fun resetTo(config: ScreenConfiguration) {
        closeDrawer()
        stackNavigation.resetTo(config)
    }

    override fun openDrawer() = updateOpenedState(isOpened = true)

    override fun closeDrawer() = updateOpenedState(isOpened = false)

    private fun updateOpenedState(isOpened: Boolean) {
        _state.update { it.copy(isOpened = isOpened) }
        if (isOpened) scope.launch { refreshHasExports() }
    }

    private suspend fun refreshHasExports(): Boolean {
        val hasExports = !exportsFolder.isEmpty()
        _state.update { it.copy(hasExports = hasExports) }
        return hasExports
    }

    private fun ScreenConfiguration.toSelectedItem(): DrawerState.SelectedItem? {
        return when (this) {
            ScreenConfiguration.Metronome -> DrawerState.SelectedItem.METRONOME
            ScreenConfiguration.Training -> DrawerState.SelectedItem.TRAINING
            ScreenConfiguration.Settings -> DrawerState.SelectedItem.SETTINGS
            ScreenConfiguration.SoundLibrary -> DrawerState.SelectedItem.SOUND_LIBRARY
            ScreenConfiguration.About -> DrawerState.SelectedItem.ABOUT
            ScreenConfiguration.Polyrhythms -> DrawerState.SelectedItem.POLYRHYTHMS
            ScreenConfiguration.ClickTrackList,
            is ScreenConfiguration.EditClickTrack,
            is ScreenConfiguration.PlayClickTrack,
            ScreenConfiguration.OpenedFile,
            -> null
        }
    }
}
