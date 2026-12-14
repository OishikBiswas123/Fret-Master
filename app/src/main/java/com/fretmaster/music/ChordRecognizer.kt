package com.fretmaster.music

/** One possible name for a set of fretted notes. */
data class ChordMatch(
    val name: String,
    val rootPitch: Int,
    val suffix: String,
    val bassPitch: Int,
    val score: Int,
    val pitchClasses: Set<Int>,
)

private data class ChordTemplate(
    val suffix: String,
    val intervals: List<Int>,
    /** Slightly lower scores for incomplete voicings such as 7(no5). */
    val qualityBonus: Int = 0,
)

private val CHORD_TEMPLATES = listOf(
    ChordTemplate("", listOf(0, 4, 7)),
    ChordTemplate("m", listOf(0, 3, 7)),
    ChordTemplate("dim", listOf(0, 3, 6)),
    ChordTemplate("aug", listOf(0, 4, 8)),
    ChordTemplate("sus2", listOf(0, 2, 7)),
    ChordTemplate("sus4", listOf(0, 5, 7)),
    ChordTemplate("5", listOf(0, 7)),
    ChordTemplate("6", listOf(0, 4, 7, 9)),
    ChordTemplate("m6", listOf(0, 3, 7, 9)),
    ChordTemplate("7", listOf(0, 4, 7, 10)),
    ChordTemplate("maj7", listOf(0, 4, 7, 11)),
    ChordTemplate("m7", listOf(0, 3, 7, 10)),
    ChordTemplate("m7♭5", listOf(0, 3, 6, 10)),
    ChordTemplate("dim7", listOf(0, 3, 6, 9)),
    ChordTemplate("mMaj7", listOf(0, 3, 7, 11)),
    ChordTemplate("7sus4", listOf(0, 5, 7, 10)),
    ChordTemplate("7sus2", listOf(0, 2, 7, 10)),
    ChordTemplate("add9", listOf(0, 2, 4, 7)),
    ChordTemplate("m(add9)", listOf(0, 2, 3, 7)),
    ChordTemplate("6/9", listOf(0, 2, 4, 7, 9)),
    ChordTemplate("9", listOf(0, 2, 4, 7, 10)),
    ChordTemplate("maj9", listOf(0, 2, 4, 7, 11)),
    ChordTemplate("m9", listOf(0, 2, 3, 7, 10)),
    // Guitar shapes often drop the fifth; offer them only as a fallback.
    ChordTemplate("7(no5)", listOf(0, 4, 10), qualityBonus = -25),
    ChordTemplate("maj7(no5)", listOf(0, 4, 11), qualityBonus = -25),
    ChordTemplate("m7(no5)", listOf(0, 3, 10), qualityBonus = -25),
    ChordTemplate("6(no5)", listOf(0, 4, 9), qualityBonus = -30),
    ChordTemplate("m6(no5)", listOf(0, 3, 9), qualityBonus = -30),
)

/**
 * Names a set of fretted notes. The lowest sounding note wins ties between
 * enharmonic names such as C6 and Am7, and inversions are written as slash
 * chords (C/E).
 *
 * This deliberately recognises common guitar vocabulary rather than every
 * theoretical jazz voicing; an unrecognised shape returns an empty list.
 */
fun identifyChord(notes: List<FrettedNote>): List<ChordMatch> {
    if (notes.isEmpty()) return emptyList()
    val pitchClasses = notes.map { it.pitchClass }.toSet()
    if (pitchClasses.size < 2) return emptyList()
    val bassMidi = notes.minOf { it.midi }
    val bassPitch = bassMidi.mod(12)

    val matches = mutableListOf<ChordMatch>()
    for (root in 0..11) {
        for (template in CHORD_TEMPLATES) {
            val expected = template.intervals.map { (root + it).mod(12) }.toSet()
            if (expected != pitchClasses) continue
            var score = 100 + template.qualityBonus
            if (bassPitch == root) score += 30 else if (bassPitch in expected) score += 8
            val rootName = CHORD_ROOT_NAMES[root]
            val slash = if (bassPitch != root && bassPitch in expected) {
                "/${CHORD_ROOT_NAMES[bassPitch]}"
            } else {
                ""
            }
            matches += ChordMatch(
                name = rootName + template.suffix + slash,
                rootPitch = root,
                suffix = template.suffix,
                bassPitch = bassPitch,
                score = score,
                pitchClasses = pitchClasses,
            )
        }
    }
    return matches
        .sortedWith(compareByDescending<ChordMatch> { it.score }.thenBy { it.name })
        .distinctBy { it.name }
        .take(6)
}

/** Note names used by the chord tools, with the friendliest common spellings. */
fun chordNoteName(pitch: Int): String = CHORD_ROOT_NAMES[pitch.mod(12)]

fun chordMidiName(midi: Int): String = chordNoteName(midi.mod(12))
