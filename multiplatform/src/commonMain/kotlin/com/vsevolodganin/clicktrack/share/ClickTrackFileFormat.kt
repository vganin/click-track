package com.vsevolodganin.clicktrack.share

import com.vsevolodganin.clicktrack.model.ClickTrack
import dev.zacsweers.metro.Inject
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

sealed interface ClickTrackFileContent {
    data class ClickTracks(val clickTracks: List<ClickTrack>) : ClickTrackFileContent
}

sealed interface ClickTrackFileError : ClickTrackFileContent {
    data object Unreadable : ClickTrackFileError

    data object TooLarge : ClickTrackFileError

    data class NotJson(val details: String) : ClickTrackFileError

    data object NoClickTracks : ClickTrackFileError

    data class NotSupported(val details: String) : ClickTrackFileError
}

@Inject
class ClickTrackFileFormat {
    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        prettyPrint = true
        prettyPrintIndent = "  "
    }

    fun encode(clickTracks: List<ClickTrack>): String = json.encodeToString(ClickTrackFile(clickTracks))

    fun decode(text: String): ClickTrackFileContent {
        if (text.length > MAX_FILE_SIZE) return ClickTrackFileError.TooLarge
        val content = text.removePrefix(BYTE_ORDER_MARK)
        val root = try {
            json.parseToJsonElement(content)
        } catch (e: SerializationException) {
            return ClickTrackFileError.NotJson(e.details())
        }
        if (root !is JsonObject || CLICK_TRACKS_KEY !in root) return ClickTrackFileError.NoClickTracks
        return try {
            val clickTracks = json.decodeFromString<ClickTrackFile>(content).clickTracks
            require(clickTracks.size in CLICK_TRACK_COUNT) { "$CLICK_TRACKS_KEY: ${clickTracks.size} items" }
            clickTracks.forEach(::check)
            ClickTrackFileContent.ClickTracks(clickTracks)
        } catch (e: IllegalArgumentException) {
            ClickTrackFileError.NotSupported(e.details())
        }
    }

    private fun check(clickTrack: ClickTrack) = with(clickTrack) {
        val label = name.take(MAX_LABEL_LENGTH)
        require(durationInTime in DURATION) { "$label: duration is $durationInTime" }
        cues.map { it.timeSignature }.forEach {
            require(it.noteCount in NOTE_COUNT && it.noteValue in NOTE_VALUE) {
                "$label: time signature is ${it.noteCount}/${it.noteValue}"
            }
        }
        require(Json.encodeToString(clickTrack).length <= MAX_CLICK_TRACK_SIZE) { "$label: too large" }
    }

    companion object {
        const val MAX_FILE_SIZE = 8 * 1024 * 1024
    }
}

@Serializable
private class ClickTrackFile(val clickTracks: List<ClickTrack>)

private fun Exception.details() = message.orEmpty().lineSequence().first().take(MAX_DETAILS_LENGTH)

private const val CLICK_TRACKS_KEY = "clickTracks"
private const val BYTE_ORDER_MARK = "\uFEFF"
private const val MAX_CLICK_TRACK_SIZE = 500_000
private const val MAX_LABEL_LENGTH = 50
private const val MAX_DETAILS_LENGTH = 300
private val CLICK_TRACK_COUNT = 1..1000
private val NOTE_COUNT = 1..99
private val NOTE_VALUE = 1..64
private val DURATION = 1.milliseconds..1000.days
