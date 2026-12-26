package com.vsevolodganin.clicktrack.widget

import com.vsevolodganin.clicktrack.di.component.PlayerServiceScope
import com.vsevolodganin.clicktrack.language.LanguageStore
import com.vsevolodganin.clicktrack.link.AppLink
import com.vsevolodganin.clicktrack.link.toUrl
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.player.PLAYING_NOW_TEMPO_STEP
import com.vsevolodganin.clicktrack.player.PlayableContentProvider
import com.vsevolodganin.clicktrack.player.PlayerServiceAccessImpl
import com.vsevolodganin.clicktrack.player.PlayingNowItem
import com.vsevolodganin.clicktrack.player.changeTempo
import com.vsevolodganin.clicktrack.player.playingNowItem
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.ui.piece.cueStripSegments
import com.vsevolodganin.clicktrack.utils.uikit.keepAppRunning
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import platform.Foundation.NSNotificationCenter
import platform.UIKit.UIApplicationWillTerminateNotification

@SingleIn(PlayerServiceScope::class)
@Inject
class HomeScreenWidgetController(
    private val scope: CoroutineScope,
    private val widget: HomeScreenWidget,
    private val player: PlayerServiceAccessImpl,
    private val playableContentProvider: PlayableContentProvider,
    private val userPreferences: UserPreferencesRepository,
    private val languageStore: LanguageStore,
) {
    private val updates = MutableSharedFlow<Unit>()
    private var idleState: HomeScreenWidgetState? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    private val playingNow = player.playbackState()
        .map { playback -> playback?.let { it.id to it.progress.isPaused } }
        .distinctUntilChanged()
        .flatMapLatest { playing ->
            if (playing == null) {
                flowOf(null)
            } else {
                val (id, isPaused) = playing
                val progress = player.playbackState().map { playback -> playback?.takeIf { it.id == id }?.progress }
                playableContentProvider.playingNowItem(id, isPaused, progress)
            }
        }

    init {
        scope.launch { showContent() }
        scope.launch { content(flowOf(null)).collect { idleState = it.toState() } }
        showIdleStateOnTermination()
    }

    suspend fun perform(action: PlaybackWidgetAction) = keepAppRunning("PerformWidgetAction") {
        coroutineScope {
            val update = async(start = CoroutineStart.UNDISPATCHED) { withTimeoutOrNull(MAX_UPDATE_TIME) { updates.first() } }
            when (action) {
                PlaybackWidgetAction.START_METRONOME -> player.start(ClickTrackId.Builtin.Metronome)
                PlaybackWidgetAction.SLOWER -> changeTempo(-PLAYING_NOW_TEMPO_STEP)
                PlaybackWidgetAction.FASTER -> changeTempo(PLAYING_NOW_TEMPO_STEP)
                PlaybackWidgetAction.PAUSE -> player.pause()
                PlaybackWidgetAction.RESUME -> player.resume()
                PlaybackWidgetAction.STOP -> player.stop()
                PlaybackWidgetAction.PREVIOUS_CUE -> player.seekToPreviousCue()
                PlaybackWidgetAction.NEXT_CUE -> player.seekToNextCue()
            }
            update.await()
        }
        Unit
    }

    private suspend fun changeTempo(difference: Int) {
        userPreferences.changeTempo(player.playbackState().first()?.id ?: ClickTrackId.Builtin.Metronome, difference)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun showContent() {
        content(playingNow)
            .mapLatest { content ->
                delay(UPDATE_DELAY)
                content.toState()
            }
            .collect { state ->
                widget.update(state)
                updates.emit(Unit)
            }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun content(playingNow: Flow<PlayingNowItem?>): Flow<PlaybackWidgetContent> =
        languageStore.appLanguage.flatMapLatest { userPreferences.playbackWidgetContent(playingNow) }

    private fun showIdleStateOnTermination() {
        NSNotificationCenter.defaultCenter.addObserverForName(
            name = UIApplicationWillTerminateNotification,
            `object` = null,
            queue = null,
        ) {
            idleState?.let(widget::update)
        }
    }

    private fun PlaybackWidgetContent.toState() = HomeScreenWidgetState(
        content = this,
        strip = track?.item?.clickTrack?.cueStripSegments().orEmpty()
            .flatMap { listOf(it.start, it.end, it.fillLevel) }
            .map { (it * STRIP_SCALE).roundToInt() },
        cueIndex = track?.item?.cueIndex ?: 0,
        url = AppLink.Playable(id).toUrl(),
    )

    private companion object {
        val UPDATE_DELAY = 50.milliseconds
        val MAX_UPDATE_TIME = 2.seconds
        const val STRIP_SCALE = 1000
    }
}
