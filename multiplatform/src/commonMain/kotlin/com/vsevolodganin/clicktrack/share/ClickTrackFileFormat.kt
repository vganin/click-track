package com.vsevolodganin.clicktrack.share

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.ClickTrack
import dev.zacsweers.metro.Inject
import kotlin.time.Duration.Companion.days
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
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull

sealed interface ClickTrackFileContent {
    data class ClickTracks(val clickTracks: List<ClickTrack>) : ClickTrackFileContent
}

sealed interface ClickTrackFileError : ClickTrackFileContent {
    data object Unreadable : ClickTrackFileError

    data object TooLarge : ClickTrackFileError

    data class NotJson(val details: String) : ClickTrackFileError

    data object NoClickTracks : ClickTrackFileError

    data object TooManyClickTracks : ClickTrackFileError

    data class NotSupported(val details: String) : ClickTrackFileError

    data class InvalidClickTrack(val name: String, val value: WrongValue) : ClickTrackFileError

    data class Mistake(val details: String) : ClickTrackFileError
}

enum class WrongValue { TEMPO, TIME_SIGNATURE, LENGTH, SIZE }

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
        val clickTracks = try {
            json.decodeFromString<ClickTrackFile>(content).clickTracks
        } catch (e: IllegalArgumentException) {
            val details = e.details()
            if (UNRECOGNIZED.any(details::contains)) return ClickTrackFileError.NotSupported(details)
            return findWrongValue(root) ?: ClickTrackFileError.Mistake(details)
        }
        return when {
            clickTracks.isEmpty() -> ClickTrackFileError.NoClickTracks
            clickTracks.size > MAX_CLICK_TRACK_COUNT -> ClickTrackFileError.TooManyClickTracks
            else -> findWrongValue(root) ?: findUnplayable(clickTracks) ?: ClickTrackFileContent.ClickTracks(clickTracks)
        }
    }

    private fun findWrongValue(root: JsonObject): ClickTrackFileError? {
        val clickTracks = root[CLICK_TRACKS_KEY] as? JsonArray ?: return null
        return clickTracks.withIndex().firstNotNullOfOrNull { (index, clickTrack) ->
            val cues = clickTrack["cues"] as? JsonArray
            cues?.firstNotNullOfOrNull(::wrongValue)?.let { invalid(clickTrack["name"].primitive()?.contentOrNull, index, it) }
        }
    }

    private fun wrongValue(cue: JsonElement): WrongValue? {
        val tempo = cue["bpm"]["value"].primitive()?.intOrNull
        val signature = cue["timeSignature"]
        val noteCount = signature["noteCount"].primitive()?.intOrNull
        val noteValue = (signature["noteValue"] ?: signature["noteDuration"]).primitive()?.intOrNull
        val length = cue["duration"]["value"].primitive()
        val isTime = cue["duration"]["type"].primitive()?.contentOrNull.orEmpty().endsWith("time", ignoreCase = true)
        val lengthNumber = if (isTime) length?.doubleOrNull else length?.intOrNull?.toDouble()
        return when {
            tempo == null || tempo !in BeatsPerMinute.VALID_TEMPO_RANGE -> WrongValue.TEMPO
            noteCount !in NOTE_COUNT || noteValue !in NOTE_VALUE -> WrongValue.TIME_SIGNATURE
            lengthNumber == null || lengthNumber < 0 -> WrongValue.LENGTH
            else -> null
        }
    }

    private fun findUnplayable(clickTracks: List<ClickTrack>): ClickTrackFileError? {
        return clickTracks.withIndex().firstNotNullOfOrNull { (index, clickTrack) ->
            when {
                clickTrack.durationInTime !in DURATION -> invalid(clickTrack.name, index, WrongValue.LENGTH)
                Json.encodeToString(clickTrack).length > MAX_CLICK_TRACK_SIZE -> invalid(clickTrack.name, index, WrongValue.SIZE)
                else -> null
            }
        }
    }

    private fun invalid(name: String?, index: Int, value: WrongValue) =
        ClickTrackFileError.InvalidClickTrack(name.orEmpty().ifBlank { "#${index + 1}" }.take(MAX_NAME_LENGTH), value)

    companion object {
        const val MAX_FILE_SIZE = 8 * 1024 * 1024
    }
}

@Serializable
private class ClickTrackFile(val clickTracks: List<ClickTrack>)

private operator fun JsonElement?.get(key: String): JsonElement? = (this as? JsonObject)?.get(key)

private fun JsonElement?.primitive() = this as? JsonPrimitive

private fun Exception.details() = message.orEmpty().lineSequence().first().take(MAX_DETAILS_LENGTH)

private const val CLICK_TRACKS_KEY = "clickTracks"
private const val BYTE_ORDER_MARK = "\uFEFF"
private const val MAX_CLICK_TRACK_SIZE = 500_000
private const val MAX_CLICK_TRACK_COUNT = 1000
private const val MAX_NAME_LENGTH = 50
private const val MAX_DETAILS_LENGTH = 300
private val NOTE_COUNT = 1..99
private val NOTE_VALUE = 1..64
private val UNRECOGNIZED = listOf("unknown key", "Serializer for subclass", "does not contain element with name")
private val DURATION = 1.milliseconds..1000.days
