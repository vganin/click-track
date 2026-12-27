package com.vsevolodganin.clicktrack

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.value.subscribe
import com.arkivanov.essenty.backhandler.BackCallback
import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.drawer.DrawerNavigation
import com.vsevolodganin.clicktrack.drawer.DrawerViewModel
import com.vsevolodganin.clicktrack.feedback.BeatEffects
import com.vsevolodganin.clicktrack.player.PlayerServiceAccess
import com.vsevolodganin.clicktrack.settings.keepsScreenOn
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.utils.decompose.coroutineScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@SingleIn(MainControllerScope::class)
@ContributesBinding(
    scope = MainControllerScope::class,
    binding = binding<RootViewModel>(),
)
@Inject
class RootViewModelImpl(
    private val componentContext: ComponentContext,
    private val drawerViewModel: DrawerViewModel,
    private val drawerNavigation: DrawerNavigation,
    private val screenStackNavigation: ScreenStackNavigation,
    private val screenStackState: ScreenStackState,
    override val beatEffects: BeatEffects,
    userPreferences: UserPreferencesRepository,
    playerServiceAccess: PlayerServiceAccess,
) : RootViewModel, ComponentContext by componentContext {
    private val scope = coroutineScope()

    override val drawer get() = drawerViewModel
    override val screens get() = screenStackState

    override val isScreenKeptOn: StateFlow<Boolean> =
        combine(userPreferences.screenOnMode.flow, playerServiceAccess.playbackState()) { screenOnMode, playbackState ->
            screenOnMode.keepsScreenOn(isPlaying = playbackState?.progress?.isPaused == false)
        }.stateIn(scope, SharingStarted.Eagerly, initialValue = false)

    init {
        implementScreenStackBackCallback()
        implementDrawerBackCallback()
    }

    private fun implementScreenStackBackCallback() {
        val callback = BackCallback(
            isEnabled = screenStackState.value.backStack.isNotEmpty(),
            priority = BackCallback.PRIORITY_MIN,
            onBack = screenStackNavigation::pop,
        )
        screenStackState.subscribe(lifecycle) { state ->
            callback.isEnabled = state.backStack.isNotEmpty()
        }
        backHandler.register(callback)
    }

    private fun implementDrawerBackCallback() {
        val callback = BackCallback(
            isEnabled = drawerViewModel.state.value.isOpened,
            priority = BackCallback.PRIORITY_MAX,
            onBack = drawerNavigation::closeDrawer,
        )
        scope.launch(context = Dispatchers.Unconfined, start = CoroutineStart.UNDISPATCHED) {
            drawerViewModel.state.collect { state ->
                callback.isEnabled = state.isOpened
            }
        }
        backHandler.register(callback)
    }
}
