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
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

sealed interface ClickTrackFileContent {
    data class ClickTracks(val clickTracks: List<ClickTrack>) : ClickTrackFileContent

    data object Invalid : ClickTrackFileContent

    data object FromNewerVersion : ClickTrackFileContent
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
        if (text.length > MAX_FILE_SIZE) return ClickTrackFileContent.Invalid
        val content = text.removePrefix(BYTE_ORDER_MARK)
        return try {
            val header = json.decodeFromString<ClickTrackFileHeader>(content)
            when {
                header.format != FORMAT || header.version < 1 -> ClickTrackFileContent.Invalid
                header.version > VERSION -> ClickTrackFileContent.FromNewerVersion
                else -> {
                    val clickTracks = json.decodeFromString<ClickTrackFile>(content).clickTracks
                    require(clickTracks.size in 1..MAX_CLICK_TRACK_COUNT)
                    ClickTrackFileContent.ClickTracks(clickTracks.map { it.toClickTrack() })
                }
            }
        } catch (_: SerializationException) {
            ClickTrackFileContent.Invalid
        } catch (_: IllegalArgumentException) {
            ClickTrackFileContent.Invalid
        }
    }

    companion object {
        const val MAX_FILE_SIZE = 8 * 1024 * 1024
    }
}

private const val FORMAT = "click-track"
private const val VERSION = 1
private const val BYTE_ORDER_MARK = "\uFEFF"
private const val MAX_CLICK_TRACK_COUNT = 1000
private const val MAX_CUE_COUNT = 2000
private const val MAX_NAME_LENGTH = 1000
private const val MAX_CUE_NAME_LENGTH = 200
private const val MAX_COUNT = 1_000_000
private val TIME_RANGE = 1.milliseconds..1000.days

@Serializable
private class ClickTrackFileHeader(
    val format: String,
    val version: Int,
)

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
) {
    fun toClickTrack(): ClickTrack {
        require(cues.size in 1..MAX_CUE_COUNT)
        require(tempoOffset in -BeatsPerMinute.MAX.value..BeatsPerMinute.MAX.value)
        return ClickTrack(
            name = name.take(MAX_NAME_LENGTH),
            cues = cues.map(SharedCue::toCue),
            loop = loop,
            tempoOffset = BeatsPerMinuteOffset(tempoOffset),
        )
    }
}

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
        require(beatsPerBar in BEATS_PER_BAR && beatNoteValue in BEAT_NOTE_VALUES)
        return Cue(
            name = name?.take(MAX_CUE_NAME_LENGTH),
            bpm = BeatsPerMinute(tempo),
            timeSignature = TimeSignature(beatsPerBar, beatNoteValue),
            duration = length.toCueDuration(),
            pattern = subdivision,
            accents = accents?.take(beatsPerBar),
        )
    }

    private companion object {
        val BEATS_PER_BAR = 1..99
        val BEAT_NOTE_VALUES = 1..64
    }
}

@Serializable
private class SharedLength(
    val bars: Int? = null,
    val beats: Int? = null,
    val seconds: Double? = null,
) {
    fun toCueDuration(): CueDuration {
        require(listOfNotNull(bars, beats, seconds).size == 1)
        return when {
            bars != null -> CueDuration.Measures(bars.also { require(it in 1..MAX_COUNT) })
            beats != null -> CueDuration.Beats(beats.also { require(it in 1..MAX_COUNT) })
            else -> CueDuration.Time(seconds!!.seconds.also { require(it in TIME_RANGE) })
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
