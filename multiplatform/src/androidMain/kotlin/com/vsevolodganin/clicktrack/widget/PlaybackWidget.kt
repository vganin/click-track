package com.vsevolodganin.clicktrack.widget

import android.app.Application
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentCallbacks
import android.content.ComponentName
import android.content.Intent
import android.content.res.Configuration
import androidx.core.app.PendingIntentCompat
import com.vsevolodganin.clicktrack.IntentFactory
import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.player.PLAYING_NOW_TEMPO_STEP
import com.vsevolodganin.clicktrack.player.PlayerService
import com.vsevolodganin.clicktrack.player.PlayingNow
import com.vsevolodganin.clicktrack.player.changeTempo
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@OptIn(DelicateCoroutinesApi::class)
@SingleIn(ApplicationScope::class)
@Inject
class PlaybackWidget(
    private val application: Application,
    private val userPreferences: UserPreferencesRepository,
    private val playingNow: PlayingNow,
    private val intentFactory: IntentFactory,
) {
    private val updateMutex = Mutex()

    private val contentFlow = combine(
        userPreferences.metronomeBpm.flow,
        userPreferences.metronomeTimeSignature.flow,
        playingNow.item,
        ::metronomeWidgetContent,
    )

    fun start() {
        GlobalScope.launch(Dispatchers.Default) {
            contentFlow.collectLatest {
                delay(UPDATE_DELAY)
                update()
            }
        }
        application.registerComponentCallbacks(
            object : ComponentCallbacks {
                override fun onConfigurationChanged(newConfig: Configuration) {
                    GlobalScope.launch { update() }
                }

                @Deprecated("Deprecated in Java")
                override fun onLowMemory() = Unit
            },
        )
    }

    suspend fun update() = withContext(Dispatchers.Default) {
        updateMutex.withLock {
            val manager: AppWidgetManager = AppWidgetManager.getInstance(application) ?: return@withLock
            val widgetIds = manager.getAppWidgetIds(ComponentName(application, PlaybackWidgetProvider::class.java))
            if (widgetIds.isEmpty()) return@withLock

            val content = contentFlow.first()
            val intents = intents()
            widgetIds.forEach { id ->
                manager.updateAppWidget(id, playbackWidgetViews(application, content, intents, manager.getAppWidgetOptions(id)))
            }
        }
    }

    suspend fun perform(action: PlaybackWidgetAction) {
        when (action) {
            PlaybackWidgetAction.START_METRONOME -> Unit
            PlaybackWidgetAction.RESUME -> if (isMetronomeActive()) PlayerService.resume(application)
            PlaybackWidgetAction.STOP -> if (isMetronomeActive()) PlayerService.stop(application)
            PlaybackWidgetAction.SLOWER -> userPreferences.changeTempo(ClickTrackId.Builtin.Metronome, -PLAYING_NOW_TEMPO_STEP)
            PlaybackWidgetAction.FASTER -> userPreferences.changeTempo(ClickTrackId.Builtin.Metronome, PLAYING_NOW_TEMPO_STEP)
        }
        update()
    }

    private fun isMetronomeActive() = playingNow.item.value?.id == ClickTrackId.Builtin.Metronome

    private fun intents() = PlaybackWidgetIntents(
        open = pendingActivity(intentFactory.navigateMetronome()),
        actions = PlaybackWidgetAction.entries.associateWith { action ->
            if (action == PlaybackWidgetAction.START_METRONOME) {
                PendingIntentCompat.getForegroundService(
                    application,
                    0,
                    PlayerService.startMetronomeIntent(application),
                    PendingIntent.FLAG_UPDATE_CURRENT,
                    false,
                )
            } else {
                checkNotNull(
                    PendingIntentCompat.getBroadcast(
                        application,
                        0,
                        PlaybackWidgetProvider.intent(application, action),
                        PendingIntent.FLAG_UPDATE_CURRENT,
                        false,
                    ),
                )
            }
        },
    )

    private fun pendingActivity(intent: Intent): PendingIntent {
        return checkNotNull(PendingIntentCompat.getActivity(application, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT, false))
    }

    private companion object {
        val UPDATE_DELAY = 100.milliseconds
    }
}
