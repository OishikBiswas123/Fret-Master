package com.fretmaster.music

enum class Notation { SHARP, FLAT, SMART }

private val flatKeyRoots = setOf("F", "Bb", "Eb", "Ab", "Db", "Gb")
private val flatKeyMinors = setOf("Dm", "Gm", "Cm", "Fm", "Bbm", "Ebm")

private val chordRegex = Regex(
    """^[A-G][#b]?(?:m(?!aj)|maj|min|M|sus|aug|dim|add|[°ø+\-])?\d{0,2}(?:/[A-G][#b]?)?$"""
)

fun isChordToken(token: String): Boolean = token.isNotEmpty() && chordRegex.matches(token)

fun isChordLine(line: String): Boolean {
    val trimmed = line.trim()
    if (trimmed.isEmpty()) return false
    return trimmed.split(Regex("\\s+")).all { isChordToken(it) }
}

data class ParsedChord(
    val root: String,
    val quality: String = "",
    val bassNote: String? = null,
)

fun parseChord(chord: String): ParsedChord? {
    if (!isChordToken(chord)) return null
    val match = Regex("""^([A-G][#b]?)(.*?)(?:/([A-G][#b]?))?$""").find(chord) ?: return null
    val root = match.groupValues[1]
    val quality = match.groupValues[2]
    val bassNote = match.groupValues[3].ifEmpty { null }
    return ParsedChord(root, quality, bassNote)
}

fun transposeChord(chord: String, semitones: Int, useFlats: Boolean = false): String {
    val parsed = parseChord(chord) ?: return chord
    val newRoot = transposeNote(parsed.root, semitones, useFlats)
    val bass = parsed.bassNote?.let { "/${transposeNote(it, semitones, useFlats)}" } ?: ""
    return "$newRoot${parsed.quality}$bass"
}

fun transposeText(text: String, semitones: Int, notation: Notation): String {
    val useFlats = when (notation) {
        Notation.FLAT -> true
        Notation.SHARP -> false
        Notation.SMART -> detectPrefersFlats(text)
    }
    return text.lines().joinToString("\n") { line ->
        if (isChordLine(line)) {
            line.split(Regex("(\\s+)"))
                .joinToString("") { token ->
                    if (token.isBlank()) token else transposeChord(token, semitones, useFlats)
                }
        } else {
            line
        }
    }
}

fun detectPrefersFlats(text: String): Boolean {
    val sharps = text.count { it == '#' }
    val flats = text.count { it == 'b' }
    if (sharps != flats) return flats > sharps
    val lines = text.lines()
    val flatChordCount = lines.count { line ->
        flatKeyRoots.any { line.contains(it) } || flatKeyMinors.any { line.contains(it) }
    }
    val sharpChordCount = lines.count { line ->
        setOf("G", "D", "A", "E", "B", "F#", "Em", "Bm", "F#m", "C#m", "G#m", "D#m")
            .any { line.contains(it) && !flatKeyRoots.contains(it) }
    }
    return flatChordCount > sharpChordCount
}

fun suggestedCapo(offset: Int): Int? = when {
    offset > 0 -> offset
    offset < 0 -> 12 + offset
    else -> null
}
