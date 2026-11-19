package com.fretmaster.music

enum class Notation { SHARP, FLAT, SMART }

/** Characters that may appear inside a chord quality (e.g. "m7b5", "6/9", "(add9)"). */
private val QUALITY_REGEX = Regex("""^(?:maj|min|m|M|dim|aug|sus|add|alt|no|°|ø|\+|[-#b]|\d{1,2}|/|[()])*$""")

/** Trailing slash bass, e.g. the "/G#" in "E/G#". */
private val slashBassRegex = Regex("""/([A-G](?:[#b])?)$""")

/** A run of characters that could plausibly be a chord, starting on a note letter. */
private val chordCandidateRegex = Regex("""(?<![A-Za-z.])[A-G][A-Za-z0-9°ø+#\-/()]*""")

private val rootRegex = Regex("""^[A-G](?:[#b])?""")

private fun stripSlashBass(token: String): Pair<String, String?> {
    val match = slashBassRegex.find(token) ?: return token to null
    return token.substring(0, match.range.first) to match.groupValues[1]
}

/**
 * True when [token] is a chord symbol we understand.
 *
 * Deliberately conservative: only root + recognisable chord vocabulary is
 * accepted, so ordinary words that happen to start with A–G are left alone.
 */
fun isChordToken(token: String): Boolean {
    val trimmed = token.trim()
    if (trimmed.isEmpty()) return false
    if (trimmed.equals("N.C.", ignoreCase = true) || trimmed.equals("NC", ignoreCase = true)) return true

    val (body, _) = stripSlashBass(trimmed)
    val root = rootRegex.find(body) ?: return false
    if (root.range.first != 0) return false
    val quality = body.substring(root.value.length)
    return QUALITY_REGEX.matches(quality)
}

fun isChordLine(line: String): Boolean {
    val trimmed = line.trim()
    if (trimmed.isEmpty()) return false
    return trimmed.split(Regex("""\s+""")).all { isChordToken(it) }
}

data class ParsedChord(
    val root: String,
    val quality: String = "",
    val bassNote: String? = null,
)

fun parseChord(chord: String): ParsedChord? {
    if (!isChordToken(chord)) return null
    val trimmed = chord.trim()
    val (body, bass) = stripSlashBass(trimmed)
    val root = rootRegex.find(body) ?: return null
    val quality = body.substring(root.value.length)
    return ParsedChord(root.value, quality, bass)
}

fun transposeChord(chord: String, semitones: Int, useFlats: Boolean = false): String {
    val parsed = parseChord(chord) ?: return chord
    val newRoot = transposeNote(parsed.root, semitones, useFlats)
    val bass = parsed.bassNote?.let { "/${transposeNote(it, semitones, useFlats)}" } ?: ""
    return "$newRoot${parsed.quality}$bass"
}

/**
 * Transposes every chord token in the text, leaving whitespace, alignment and
 * lyric lines untouched.
 */
fun transposeText(text: String, semitones: Int, notation: Notation): String {
    if (text.isEmpty()) return text
    val useFlats = when (notation) {
        Notation.FLAT -> true
        Notation.SHARP -> false
        Notation.SMART -> detectPrefersFlats(text)
    }
    return text.lines().joinToString("\n") { line ->
        if (!isChordLine(line)) {
            line
        } else {
            // Replace in place so the user's original spacing is preserved exactly.
            chordCandidateRegex.replace(line) { match ->
                val token = match.value
                if (isChordToken(token)) transposeChord(token, semitones, useFlats) else token
            }
        }
    }
}

/**
 * Picks flat or sharp spelling from the chords actually present in the chart.
 * Only chord tokens are inspected, so a 'b' inside a lyric never affects it.
 */
fun detectPrefersFlats(text: String): Boolean {
    var flats = 0
    var sharps = 0
    for (line in text.lines()) {
        if (!isChordLine(line)) continue
        for (token in line.split(Regex("""\s+"""))) {
            val parsed = parseChord(token) ?: continue
            if (isFlatNote(parsed.root)) flats++ else if (parsed.root.contains('#')) sharps++
            parsed.bassNote?.let { bass ->
                if (isFlatNote(bass)) flats++ else if (bass.contains('#')) sharps++
            }
        }
    }
    return flats > sharps
}

fun suggestedCapo(offset: Int): Int? = when {
    offset > 0 -> offset
    offset < 0 -> 12 + offset
    else -> null
}
