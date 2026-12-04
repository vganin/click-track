package com.vsevolodganin.clicktrack.metronome

import com.vsevolodganin.clicktrack.model.BeatsPerMinute

enum class TempoMarking(val displayName: String, val lowerBound: Int) {
    LARGHISSIMO("Larghissimo", 1),
    GRAVE("Grave", 25),
    LARGO("Largo", 40),
    LARGHETTO("Larghetto", 60),
    ADAGIO("Adagio", 66),
    ANDANTE("Andante", 76),
    MODERATO("Moderato", 108),
    ALLEGRO("Allegro", 120),
    VIVACE("Vivace", 156),
    PRESTO("Presto", 176),
    PRESTISSIMO("Prestissimo", 200),
}

val BeatsPerMinute.tempoMarking: TempoMarking
    get() = TempoMarking.entries.last { it.lowerBound <= value }
