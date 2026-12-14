package com.fretmaster.music

/** A chord inside a key, with the roman numeral used to explain it. */
data class KeyChord(
    val roman: String,
    val name: String,
    val rootPitch: Int,
    val intervals: List<Int>,
)

enum class KeyMode { MAJOR, MINOR }

/** One of the twelve keys arranged around the circle of fifths. */
data class CircleKey(
    val name: String,
    val pitch: Int,
    val useFlats: Boolean,
    /** How many sharps (+) or flats (-) the key signature has. */
    val accidentals: Int,
    /** Example notation of the signature, e.g. "1 sharp (F#)" or "no sharps or flats". */
    val signature: String,
)

private val MAJOR_QUALITIES = listOf(
    listOf(0, 4, 7),
    listOf(0, 3, 7),
    listOf(0, 3, 7),
    listOf(0, 4, 7),
    listOf(0, 4, 7),
    listOf(0, 3, 7),
    listOf(0, 3, 6),
)
private val MAJOR_SUFFIXES = listOf("", "m", "m", "", "", "m", "dim")
private val MAJOR_ROMANS = listOf("I", "ii", "iii", "IV", "V", "vi", "vii°")

private val MINOR_QUALITIES = listOf(
    listOf(0, 3, 7),
    listOf(0, 3, 6),
    listOf(0, 4, 7),
    listOf(0, 3, 7),
    listOf(0, 3, 7),
    listOf(0, 4, 7),
    listOf(0, 4, 7),
)
private val MINOR_SUFFIXES = listOf("m", "dim", "", "m", "m", "", "")
private val MINOR_ROMANS = listOf("i", "ii°", "III", "iv", "v", "VI", "VII")

/** The circle, clockwise from C. Flat keys follow the sharp keys. */
private val CIRCLE = listOf(
    CircleKey("C", 0, false, 0, "no sharps or flats"),
    CircleKey("G", 7, false, 1, "1 sharp (F#)"),
    CircleKey("D", 2, false, 2, "2 sharps (F#, C#)"),
    CircleKey("A", 9, false, 3, "3 sharps (F#, C#, G#)"),
    CircleKey("E", 4, false, 4, "4 sharps (F#, C#, G#, D#)"),
    CircleKey("B", 11, false, 5, "5 sharps (F#, C#, G#, D#, A#)"),
    CircleKey("F#", 6, false, 6, "6 sharps (F#, C#, G#, D#, A#, E#)"),
    CircleKey("Db", 1, true, -5, "5 flats (Bb, Eb, Ab, Db, Gb)"),
    CircleKey("Ab", 8, true, -4, "4 flats (Bb, Eb, Ab, Db)"),
    CircleKey("Eb", 3, true, -3, "3 flats (Bb, Eb, Ab)"),
    CircleKey("Bb", 10, true, -2, "2 flats (Bb, Eb)"),
    CircleKey("F", 5, true, -1, "1 flat (Bb)"),
)

fun circleOfFifths(): List<CircleKey> = CIRCLE

fun circleKeyFor(pitch: Int, useFlats: Boolean = false): CircleKey {
    val pc = pitch.mod(12)
    return CIRCLE.firstOrNull { it.pitch == pc && it.useFlats == useFlats }
        ?: CIRCLE.first { it.pitch == pc }
}

/**
 * Minor keys borrow the spelling of their relative major, so D minor is written
 * with flats (relative of F major) while F# minor is written with sharps.
 */
fun useFlatsForKey(pitch: Int, mode: KeyMode): Boolean = when (mode) {
    KeyMode.MAJOR -> circleKeyFor(pitch).useFlats
    KeyMode.MINOR -> circleKeyFor((pitch + 3).mod(12)).useFlats
}

/** Chords that naturally belong to a key, in scale-degree order. */
fun diatonicChords(rootPitch: Int, mode: KeyMode, useFlats: Boolean = false): List<KeyChord> {
    val qualities = if (mode == KeyMode.MAJOR) MAJOR_QUALITIES else MINOR_QUALITIES
    val suffixes = if (mode == KeyMode.MAJOR) MAJOR_SUFFIXES else MINOR_SUFFIXES
    val romans = if (mode == KeyMode.MAJOR) MAJOR_ROMANS else MINOR_ROMANS
    // Major scale degrees, then natural minor (b3 b6 b7).
    val steps = if (mode == KeyMode.MAJOR) {
        listOf(0, 2, 4, 5, 7, 9, 11)
    } else {
        listOf(0, 2, 3, 5, 7, 8, 10)
    }
    val names = if (useFlats) FLAT_NAMES else NOTE_NAMES
    return steps.indices.map { degree ->
        val pitch = (rootPitch + steps[degree]).mod(12)
        KeyChord(
            roman = romans[degree],
            name = names[pitch] + suffixes[degree],
            rootPitch = pitch,
            intervals = qualities[degree],
        )
    }
}

/** Reveals the relative minor (or major) of a key. */
fun relativeKey(rootPitch: Int, mode: KeyMode): Pair<Int, KeyMode> = when (mode) {
    KeyMode.MAJOR -> (rootPitch + 9).mod(12) to KeyMode.MINOR
    KeyMode.MINOR -> (rootPitch + 3).mod(12) to KeyMode.MAJOR
}

data class Progression(
    val name: String,
    val degrees: List<Int>,
)

fun progressionsFor(mode: KeyMode): List<Progression> = if (mode == KeyMode.MAJOR) {
    listOf(
        Progression("Pop", listOf(0, 4, 5, 3)),
        Progression("Two–five–one", listOf(1, 4, 0)),
        Progression("Three-chord", listOf(0, 3, 4)),
        Progression("Fifties", listOf(0, 5, 3, 4)),
        Progression("Sad pop", listOf(5, 3, 0, 4)),
        Progression("12-bar blues", listOf(0, 0, 0, 0, 3, 3, 0, 0, 4, 3, 0, 4)),
    )
} else {
    listOf(
        Progression("Minor pop", listOf(0, 5, 2, 6)),
        Progression("Minor folk", listOf(0, 3, 4, 0)),
        Progression("Epic", listOf(5, 6, 0, 0)),
        Progression("Andalusian", listOf(0, 6, 5, 4)),
    )
}

/**
 * Picks a sounding key that fills a singer's comfortable range, then finds the
 * easiest shape key + capo fret that reaches it.
 *
 * The tonic sits at the bottom of the range, so the key's scale runs up through
 * the notes the singer is most comfortable with. This is a starting suggestion,
 * not a replacement for trying the song in a few keys.
 */
data class CapoFit(
    val soundingKey: String,
    val soundingPitch: Int,
    val shapeKey: String,
    val shapePitch: Int,
    val capo: Int,
    val soundingNotes: String,
)

private val EASY_SHAPE_KEYS = listOf(7, 0, 2, 9, 4, 5, 11, 10, 3, 1, 6, 8)

/**
 * The friendliest open-chord shapes that can produce [soundingPitch] with a capo
 * on fret 0..7. Returns the shape key name and the capo fret.
 */
fun capoForSoundingKey(soundingPitch: Int, useFlats: Boolean = false): Pair<String, Int> {
    val names = if (useFlats) FLAT_NAMES else NOTE_NAMES
    for (shapePitch in EASY_SHAPE_KEYS) {
        val capo = (soundingPitch - shapePitch).mod(12)
        if (capo <= 7) return names[shapePitch] to capo
    }
    val shapePitch = EASY_SHAPE_KEYS.first()
    return names[shapePitch] to (soundingPitch - shapePitch).mod(12)
}

fun fitCapoToVoice(
    lowMidi: Int,
    highMidi: Int,
    useFlats: Boolean = false,
): CapoFit {
    val names = if (useFlats) FLAT_NAMES else NOTE_NAMES

    // The tonic at the bottom of the comfortable range gives a key whose scale
    // reaches up into the rest of the range instead of sitting above it.
    val bestPitch = lowMidi.mod(12)
    val sounding = names[bestPitch]

    // Shape key + capo: capo + shape = sounding, preferring familiar open keys
    // and a capo that leaves room for open chords (fret 0..7).
    var bestShape = EASY_SHAPE_KEYS.first()
    var bestCapo = Int.MAX_VALUE
    for (shapePitch in EASY_SHAPE_KEYS) {
        val capo = (bestPitch - shapePitch).mod(12)
        if (capo <= 7 && capo < bestCapo) {
            bestCapo = capo
            bestShape = shapePitch
        }
    }
    if (bestCapo == Int.MAX_VALUE) {
        bestShape = EASY_SHAPE_KEYS.first()
        bestCapo = (bestPitch - bestShape).mod(12)
    }

    val shapeName = names[bestShape]
    val soundingNotes = "$sounding · $shapeName shapes · capo $bestCapo"
    return CapoFit(
        soundingKey = sounding,
        soundingPitch = bestPitch,
        shapeKey = shapeName,
        shapePitch = bestShape,
        capo = bestCapo,
        soundingNotes = soundingNotes,
    )
}
