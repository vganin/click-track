package com.vsevolodganin.clicktrack.link

import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayableId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

sealed interface AppLink {
    data class Playable(val id: PlayableId) : AppLink

    data class Export(val id: ClickTrackId.Database) : AppLink
}

@SingleIn(ApplicationScope::class)
@Inject
class AppLinks {
    private val channel = Channel<AppLink>(Channel.CONFLATED)

    val opened: Flow<AppLink> = channel.receiveAsFlow()

    fun open(link: AppLink) {
        channel.trySend(link)
    }

    fun open(url: String) {
        parseAppLink(url)?.let(::open)
    }
}

fun AppLink.toUrl(): String = SCHEME + when (this) {
    is AppLink.Export -> "$EXPORT/${id.value}"
    is AppLink.Playable -> when (val id = id) {
        is ClickTrackId.Database -> "$CLICK_TRACK/${id.value}"
        is ClickTrackId.Builtin -> METRONOME
        TwoLayerPolyrhythmId -> POLYRHYTHMS
    }
}

fun parseAppLink(url: String): AppLink? {
    if (!url.startsWith(SCHEME)) return null
    val parts = url.removePrefix(SCHEME).split('/')
    val id = parts.getOrNull(1)?.toLongOrNull()?.let(ClickTrackId::Database)
    return when (parts.first()) {
        CLICK_TRACK -> id?.let(AppLink::Playable)
        EXPORT -> id?.let(AppLink::Export)
        METRONOME -> AppLink.Playable(ClickTrackId.Builtin.Metronome)
        POLYRHYTHMS -> AppLink.Playable(TwoLayerPolyrhythmId)
        else -> null
    }
}

private const val SCHEME = "clicktrack://"
private const val CLICK_TRACK = "click-track"
private const val EXPORT = "export"
private const val METRONOME = "metronome"
private const val POLYRHYTHMS = "polyrhythms"
