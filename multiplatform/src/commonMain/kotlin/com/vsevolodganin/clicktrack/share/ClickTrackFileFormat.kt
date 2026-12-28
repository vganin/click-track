package com.vsevolodganin.clicktrack.share

import com.vsevolodganin.clicktrack.model.ClickTrack
import dev.zacsweers.metro.Inject
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement

sealed interface ClickTrackFileContent {
    data class ClickTracks(val clickTracks: List<ClickTrack>) : ClickTrackFileContent
}

sealed interface ClickTrackFileError : ClickTrackFileContent {
    data object Unreadable : ClickTrackFileError

    data object TooLarge : ClickTrackFileError

    data class NotJson(val details: String) : ClickTrackFileError

    data object NoClickTracks : ClickTrackFileError

    data class NotSupported(val details: String) : ClickTrackFileError

    data class Mistake(val clickTrackName: String?, val details: String) : ClickTrackFileError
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
        val root = try {
            json.parseToJsonElement(text)
        } catch (e: SerializationException) {
            return ClickTrackFileError.NotJson(e.details())
        }
        val elements = (root as? JsonObject)?.get(CLICK_TRACKS_KEY) as? JsonArray ?: return ClickTrackFileError.NoClickTracks
        return try {
            val clickTracks = json.decodeFromString<ClickTrackFile>(text).clickTracks.onEach(::validate)
            if (clickTracks.isEmpty()) ClickTrackFileError.NoClickTracks else ClickTrackFileContent.ClickTracks(clickTracks)
        } catch (e: IllegalArgumentException) {
            val details = e.details()
            if (UNRECOGNIZED.any(details::contains)) {
                ClickTrackFileError.NotSupported(details)
            } else {
                ClickTrackFileError.Mistake(elements.firstOrNull(::hasMistake)?.name(), details)
            }
        }
    }

    private fun hasMistake(element: JsonElement) = runCatching { validate(json.decodeFromJsonElement(element)) }.isFailure

    private fun JsonElement.name() = ((this as? JsonObject)?.get("name") as? JsonPrimitive)?.contentOrNull

    private fun validate(clickTrack: ClickTrack) {
        clickTrack.cues.forEach { cue ->
            val (noteCount, noteValue) = cue.timeSignature
            require(noteCount in 1..99 && noteValue in 1..64) {
                "Time signature should be from 1/1 to 99/64 but was: $noteCount/$noteValue"
            }
        }
        val duration = clickTrack.durationInTime
        require(duration in PLAYABLE_DURATION_RANGE) { "Click track should last from 50 ms to 100 hours but was: $duration" }
    }

    companion object {
        const val MAX_FILE_SIZE = 1024 * 1024
    }
}

@Serializable
private class ClickTrackFile(val clickTracks: List<ClickTrack>)

private fun Exception.details() = message.orEmpty().lineSequence().first()

private const val CLICK_TRACKS_KEY = "clickTracks"
private val PLAYABLE_DURATION_RANGE = 50.milliseconds..100.hours
private val UNRECOGNIZED = listOf("unknown key", "Serializer for subclass", "does not contain element with name")
