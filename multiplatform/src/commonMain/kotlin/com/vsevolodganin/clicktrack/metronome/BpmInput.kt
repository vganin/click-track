package com.vsevolodganin.clicktrack.metronome

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.bpm

fun sanitizeBpmInput(text: String): String = text.filter { it in '0'..'9' }.take(MAX_BPM_INPUT_LENGTH)

fun bpmFromInput(text: String): BeatsPerMinute? = sanitizeBpmInput(text).toIntOrNull()?.bpm

private const val MAX_BPM_INPUT_LENGTH = 3
