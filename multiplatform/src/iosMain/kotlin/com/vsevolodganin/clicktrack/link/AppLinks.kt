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

    data class File(val url: String) : AppLink

    data class Export(val id: ClickTrackId.Database, val fileName: String? = null) : AppLink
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

fun AppLink.toUrl(): String = when (this) {
    is AppLink.File -> url
    is AppLink.Export -> SCHEME + listOfNotNull(EXPORT, id.value, fileName).joinToString("/")
    is AppLink.Playable -> SCHEME + when (val id = id) {
        is ClickTrackId.Opened -> "$OPENED_FILE/${id.value}"
        is ClickTrackId.Database -> "$CLICK_TRACK/${id.value}"
        is ClickTrackId.Builtin -> METRONOME
        TwoLayerPolyrhythmId -> POLYRHYTHMS
    }
}

fun parseAppLink(url: String): AppLink? {
    if (url.startsWith(FILE_SCHEME)) return AppLink.File(url)
    if (!url.startsWith(SCHEME)) return null
    val parts = url.removePrefix(SCHEME).split('/', limit = 3)
    val number = parts.getOrNull(1)?.toLongOrNull()
    val id = number?.let(ClickTrackId::Database)
    return when (parts.first()) {
        CLICK_TRACK -> id?.let(AppLink::Playable)
        EXPORT -> id?.let { AppLink.Export(it, fileName = parts.getOrNull(2)) }
        OPENED_FILE -> number?.let { AppLink.Playable(ClickTrackId.Opened(it)) }
        METRONOME -> AppLink.Playable(ClickTrackId.Builtin.Metronome)
        POLYRHYTHMS -> AppLink.Playable(TwoLayerPolyrhythmId)
        else -> null
    }
}

private const val SCHEME = "clicktrack://"
private const val FILE_SCHEME = "file://"
private const val OPENED_FILE = "opened-file"
private const val CLICK_TRACK = "click-track"
private const val EXPORT = "export"
private const val METRONOME = "metronome"
private const val POLYRHYTHMS = "polyrhythms"
