package com.vsevolodganin.clicktrack.share

import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import dev.zacsweers.metro.Inject
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.contract
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.MissingFieldException
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

sealed interface ClickTrackFileContent {
    data class ClickTracks(val clickTracks: List<ClickTrack>) : ClickTrackFileContent
}

sealed interface ClickTrackFileError : ClickTrackFileContent {
    data object Unreadable : ClickTrackFileError

    data object TooLarge : ClickTrackFileError

    data class NotJson(val details: String) : ClickTrackFileError

    data object NoClickTracks : ClickTrackFileError

    data class InvalidClickTracks(val details: String) : ClickTrackFileError

    data object FromNewerVersion : ClickTrackFileError
}

@Inject
class ClickTrackFileFormat {
    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        prettyPrint = true
        prettyPrintIndent = "  "
    }

    fun encode(clickTracks: List<ClickTrack>): String = json.encodeToString(ClickTrackFile(clickTracks = clickTracks.map(::toShared)))

    fun decode(text: String): ClickTrackFileContent {
        if (text.length > MAX_FILE_SIZE) return ClickTrackFileError.TooLarge
        val root = try {
            json.parseToJsonElement(text.removePrefix(BYTE_ORDER_MARK))
        } catch (e: SerializationException) {
            return ClickTrackFileError.NotJson(e.shortMessage())
        }
        if (root !is JsonObject) return ClickTrackFileError.NoClickTracks
        val format = root[FORMAT_KEY]
        return try {
            when {
                format != null && format != JsonPrimitive(FORMAT) -> ClickTrackFileError.NoClickTracks
                root.version() > VERSION -> ClickTrackFileError.FromNewerVersion
                CLICK_TRACKS_KEY !in root && format == null -> ClickTrackFileError.NoClickTracks
                else -> ClickTrackFileContent.ClickTracks(root.clickTracks())
            }
        } catch (e: InvalidClickTracksException) {
            ClickTrackFileError.InvalidClickTracks(e.details)
        }
    }

    private fun JsonObject.version(): Int {
        val value = this[VERSION_KEY] ?: return VERSION
        val version = (value as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull
        checkFile(version != null && version >= 1) { "$VERSION_KEY: $value isn't a version" }
        return version
    }

    private fun JsonObject.clickTracks(): List<ClickTrack> {
        val clickTracks = list(CLICK_TRACKS_KEY)
        checkFile(clickTracks.size in 1..MAX_CLICK_TRACK_COUNT) {
            "$CLICK_TRACKS_KEY: ${clickTracks.size} items, but 1–$MAX_CLICK_TRACK_COUNT are allowed"
        }
        return clickTracks.mapIndexed { index, element ->
            at("$CLICK_TRACKS_KEY[$index]") { clickTrack(element) }
        }
    }

    private fun clickTrack(element: JsonElement): ClickTrack {
        checkFile(element is JsonObject) { "an object is expected" }
        val header = decode(SharedClickTrackHeader.serializer(), element)
        val cues = element.list(CUES_KEY)
        checkFile(cues.size in 1..MAX_CUE_COUNT) { "$CUES_KEY: ${cues.size} items, but 1–$MAX_CUE_COUNT are allowed" }
        checkRange("tempoOffset", header.tempoOffset, -BeatsPerMinute.MAX.value..BeatsPerMinute.MAX.value)
        return ClickTrack(
            name = header.name.take(MAX_NAME_LENGTH),
            cues = cues.mapIndexed { index, cue -> at("$CUES_KEY[$index]") { cue(cue) } },
            loop = header.loop,
            tempoOffset = BeatsPerMinuteOffset(header.tempoOffset),
        )
    }

    private fun cue(element: JsonElement): Cue {
        checkFile(element is JsonObject) { "an object is expected" }
        checkNames("subdivision", listOfNotNull(element["subdivision"]), NotePattern.entries)
        checkNames("accents", (element["accents"] as? JsonArray).orEmpty(), BeatAccent.entries)
        return decode(SharedCue.serializer(), element).toCue()
    }

    @OptIn(ExperimentalSerializationApi::class)
    private fun <T> decode(deserializer: DeserializationStrategy<T>, element: JsonElement): T = try {
        json.decodeFromJsonElement(deserializer, element)
    } catch (e: MissingFieldException) {
        throw InvalidClickTracksException("${e.missingFields.joinToString()} is missing")
    } catch (e: SerializationException) {
        throw InvalidClickTracksException(e.shortMessage())
    }

    companion object {
        const val MAX_FILE_SIZE = 8 * 1024 * 1024
    }
}

private const val FORMAT_KEY = "format"
private const val VERSION_KEY = "version"
private const val CLICK_TRACKS_KEY = "clickTracks"
private const val CUES_KEY = "cues"
private const val FORMAT = "click-track"
private const val VERSION = 1
private const val BYTE_ORDER_MARK = "\uFEFF"
private const val MAX_CLICK_TRACK_COUNT = 1000
private const val MAX_CUE_COUNT = 2000
private const val MAX_NAME_LENGTH = 1000
private const val MAX_CUE_NAME_LENGTH = 200
private const val MAX_COUNT = 1_000_000
private val BEATS_PER_BAR = 1..99
private val BEAT_NOTE_VALUES = 1..64
private val TIME_RANGE = 1.milliseconds..1000.days

private class InvalidClickTracksException(val details: String) : Exception(details)

@OptIn(ExperimentalContracts::class)
private inline fun checkFile(isValid: Boolean, details: () -> String) {
    contract { returns() implies isValid }
    if (!isValid) throw InvalidClickTracksException(details())
}

private fun checkRange(field: String, value: Int, range: IntRange) {
    checkFile(value in range) { "$field: $value isn't in ${range.first}–${range.last}" }
}

private fun checkNames(field: String, values: List<JsonElement>, allowed: List<Enum<*>>) {
    val unknown = values.firstOrNull { value -> value != JsonNull && allowed.none { JsonPrimitive(it.name) == value } }
    checkFile(unknown == null) { "$field: $unknown isn't one of ${allowed.joinToString { it.name }}" }
}

private inline fun <T> at(path: String, read: () -> T): T = try {
    read()
} catch (e: InvalidClickTracksException) {
    throw InvalidClickTracksException("$path → ${e.details}")
}

private fun JsonObject.list(key: String): JsonArray {
    val value = this[key]
    checkFile(value != null) { "$key is missing" }
    checkFile(value is JsonArray) { "$key: a list is expected" }
    return value
}

private fun SerializationException.shortMessage(): String {
    return message.orEmpty().lineSequence().first().replace(CLASS_PACKAGE, "").take(MAX_DETAILS_LENGTH)
}

private val CLASS_PACKAGE = Regex("""com\.vsevolodganin\.(\w+\.)*""")
private const val MAX_DETAILS_LENGTH = 300

@OptIn(ExperimentalSerializationApi::class)
@Serializable
private class ClickTrackFile(
    @EncodeDefault val format: String = FORMAT,
    @EncodeDefault val version: Int = VERSION,
    val clickTracks: List<SharedClickTrack>,
)

@Serializable
private class SharedClickTrack(
    val name: String,
    val loop: Boolean = false,
    val tempoOffset: Int = 0,
    val cues: List<SharedCue>,
)

@Serializable
private class SharedClickTrackHeader(
    val name: String,
    val loop: Boolean = false,
    val tempoOffset: Int = 0,
)

@Serializable
private class SharedCue(
    val name: String? = null,
    val tempo: Int,
    val beatsPerBar: Int,
    val beatNoteValue: Int,
    val length: SharedLength,
    val subdivision: NotePattern = NotePattern.STRAIGHT_X1,
    val accents: List<BeatAccent>? = null,
) {
    fun toCue(): Cue {
        checkRange("tempo", tempo, 1..BeatsPerMinute.MAX.value)
        checkRange("beatsPerBar", beatsPerBar, BEATS_PER_BAR)
        checkRange("beatNoteValue", beatNoteValue, BEAT_NOTE_VALUES)
        return Cue(
            name = name?.take(MAX_CUE_NAME_LENGTH),
            bpm = BeatsPerMinute(tempo),
            timeSignature = TimeSignature(beatsPerBar, beatNoteValue),
            duration = length.toCueDuration(),
            pattern = subdivision,
            accents = accents?.take(beatsPerBar),
        )
    }
}

@Serializable
private class SharedLength(
    val bars: Int? = null,
    val beats: Int? = null,
    val seconds: Double? = null,
) {
    fun toCueDuration(): CueDuration {
        checkFile(listOfNotNull(bars, beats, seconds).size == 1) { "length: exactly one of bars, beats and seconds is expected" }
        return when {
            bars != null -> CueDuration.Measures(bars.also { checkRange("length.bars", it, 1..MAX_COUNT) })
            beats != null -> CueDuration.Beats(beats.also { checkRange("length.beats", it, 1..MAX_COUNT) })
            else -> {
                val duration = seconds!!.seconds
                checkFile(duration in TIME_RANGE) { "length.seconds: $seconds isn't in the range from 1 millisecond to 1000 days" }
                CueDuration.Time(duration)
            }
        }
    }
}

private fun toShared(clickTrack: ClickTrack) = SharedClickTrack(
    name = clickTrack.name,
    loop = clickTrack.loop,
    tempoOffset = clickTrack.tempoOffset.value,
    cues = clickTrack.cues.map { cue ->
        SharedCue(
            name = cue.name,
            tempo = cue.bpm.value,
            beatsPerBar = cue.timeSignature.noteCount.coerceAtLeast(1),
            beatNoteValue = cue.timeSignature.noteValue.coerceAtLeast(1),
            length = when (val duration = cue.duration) {
                is CueDuration.Measures -> SharedLength(bars = duration.value.coerceAtLeast(1))
                is CueDuration.Beats -> SharedLength(beats = duration.value.coerceAtLeast(1))
                is CueDuration.Time -> SharedLength(seconds = duration.value.coerceAtLeast(TIME_RANGE.start).toDouble(DurationUnit.SECONDS))
            },
            subdivision = cue.pattern,
            accents = cue.accents,
        )
    },
)
