package com.fretmaster.music

/**
 * Turns raw OCR text (from screenshots or PDF pages) into a chart the transposer
 * understands.
 *
 * OCR output is noisy: music accidentals arrive as unicode glyphs, chord lines
 * often carry bar lines or brackets, and letters get misread (`rn` for `m`).
 * This cleaner is deliberately conservative — it only rewrites lines whose
 * tokens all resolve to chord symbols, so lyric lines and section headers are
 * left untouched for the user to edit.
 */
fun cleanOcrChart(raw: String): String {
    val normalized = normalizeOcrCharacters(raw)
    val lines = normalized.lines().map { line ->
        val trimmed = line.trim()
        if (trimmed.isEmpty()) {
            ""
        } else {
            val collapsed = trimmed.replace(MULTI_SPACE, " ")
            repairedChordLine(collapsed) ?: collapsed
        }
    }
    return collapseBlankLines(lines)
}

/** Joins cleaned pages (in pick order) into one chart. Blank pages are dropped. */
fun joinImportedPages(pages: List<String>): String =
    pages.map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n\n")

/** Adds an imported chart after the existing text, separated by one blank line. */
fun appendImportedText(existing: String, imported: String): String {
    val addition = imported.trim()
    if (addition.isEmpty()) return existing
    if (existing.isBlank()) return addition
    return existing.trimEnd() + "\n\n" + addition
}

private val MULTI_SPACE = Regex("""[ ]{2,}""")

/** Tokens that only separate chords: `-`, `:`, repeat marks left after bars are stripped. */
private val SEPARATOR_TOKEN = Regex("""^[-–—:]+$""")

private fun normalizeOcrCharacters(text: String): String {
    val out = StringBuilder(text.length)
    for (ch in text) {
        when (ch) {
            '\r' -> Unit
            '\u00A0', '\u2007', '\u202F', '\t' -> out.append(' ')
            '\u266F', '\uFF03' -> out.append('#') // ♯, fullwidth #
            '\u266D' -> out.append('b') // ♭
            '\u2018', '\u2019', '\u201B' -> out.append('\'')
            '\u201C', '\u201D' -> out.append('"')
            '\u2013', '\u2014' -> out.append('-')
            '\uFF5C' -> out.append('|') // fullwidth bar
            in '\u200B'..'\u200D', '\uFEFF' -> Unit
            else -> out.append(ch)
        }
    }
    return out.toString()
}

/**
 * Rewrites [line] as a clean chord line when every token can be repaired into a
 * chord symbol. Returns `null` when the line is not a pure chord line (lyrics,
 * section headers, prose).
 */
private fun repairedChordLine(line: String): String? {
    val rawTokens = line.replace('|', ' ').split(' ').filter { it.isNotEmpty() }
    if (rawTokens.isEmpty()) return null
    val chords = ArrayList<String>(rawTokens.size)
    for (rawToken in rawTokens) {
        if (SEPARATOR_TOKEN.matches(rawToken)) continue
        val chord = repairChordToken(rawToken) ?: return null
        chords += chord
    }
    if (chords.isEmpty()) return null
    return chords.joinToString(" ")
}

private fun repairChordToken(rawToken: String): String? {
    if (isChordToken(rawToken)) return rawToken

    val unwrapped = stripWrappers(rawToken)
    if (isChordToken(unwrapped)) return unwrapped

    // OCR often glues punctuation onto a chord: "G," or "(D)." at line ends.
    val stripped = unwrapped.trimEnd(',', '.', ';', ':', '!', '?', '"', '\'')
    if (stripped.isNotEmpty() && isChordToken(stripped)) return stripped

    // `rn` is the classic OCR misread of `m` (Arn -> Am, Frn7 -> Fm7).
    if (stripped.contains("rn")) {
        val fixed = stripped.replace("rn", "m")
        if (isChordToken(fixed)) return fixed
    }
    return null
}

/** Removes matching wrappers like `(G)`, `[Am]`, `{D7}` without touching `C(add9)`. */
private fun stripWrappers(token: String): String {
    var result = token
    while (result.length >= 3) {
        val first = result.first()
        val last = result.last()
        val wrapped = (first == '(' && last == ')') ||
            (first == '[' && last == ']') ||
            (first == '{' && last == '}')
        if (!wrapped) break
        result = result.substring(1, result.length - 1).trim()
    }
    return result
}

private fun collapseBlankLines(lines: List<String>): String {
    val result = ArrayList<String>(lines.size)
    for (line in lines) {
        if (line.isEmpty() && (result.isEmpty() || result.last().isEmpty())) continue
        result += line
    }
    while (result.isNotEmpty() && result.last().isEmpty()) {
        result.removeAt(result.size - 1)
    }
    return result.joinToString("\n")
}
