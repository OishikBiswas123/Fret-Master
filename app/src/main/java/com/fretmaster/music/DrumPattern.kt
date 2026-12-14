package com.fretmaster.music

/** One bar of sixteenth notes, the grid every drum pattern is written on. */
const val DRUM_STEPS = 16

const val DRUM_MIN_BPM = 40
const val DRUM_MAX_BPM = 220

/**
 * The six voices a guitarist actually needs for a practice groove. Keeping the
 * kit small means the whole pattern fits on a phone screen without scrolling a
 * sideways grid.
 */
enum class DrumVoice(val label: String, val shortLabel: String) {
    KICK("Kick", "Kick"),
    SNARE("Snare", "Snare"),
    CLOSED_HAT("Closed hat", "Hat"),
    OPEN_HAT("Open hat", "Open"),
    CLAP("Clap", "Clap"),
    LOW_TOM("Low tom", "Tom"),
}

/**
 * Immutable 16-step pattern. Every voice always has exactly [DRUM_STEPS] cells,
 * so a missing row can never crash the sequencer.
 */
data class DrumPattern(val rows: Map<DrumVoice, List<Boolean>>) {

    init {
        DrumVoice.entries.forEach { voice ->
            require(rows[voice]?.size == DRUM_STEPS) {
                "Drum row ${voice.name} must have $DRUM_STEPS steps"
            }
        }
    }

    fun steps(voice: DrumVoice): List<Boolean> = rows.getValue(voice)

    fun isOn(voice: DrumVoice, step: Int): Boolean = rows.getValue(voice).getOrElse(step) { false }

    fun toggle(voice: DrumVoice, step: Int): DrumPattern {
        if (step !in 0 until DRUM_STEPS) return this
        val updated = rows.getValue(voice).toMutableList()
        updated[step] = !updated[step]
        return copy(rows = rows + (voice to updated))
    }

    fun clear(): DrumPattern = empty()

    fun count(voice: DrumVoice): Int = rows.getValue(voice).count { it }

    fun totalHits(): Int = DrumVoice.entries.sumOf { count(it) }

    fun isEmpty(): Boolean = totalHits() == 0

    /** Bitmask used by the pattern store; bit 0 is step 1. */
    fun encode(voice: DrumVoice): Int {
        var mask = 0
        rows.getValue(voice).forEachIndexed { index, on ->
            if (on) mask = mask or (1 shl index)
        }
        return mask
    }

    companion object {
        fun empty(): DrumPattern = DrumPattern(
            DrumVoice.entries.associateWith { List(DRUM_STEPS) { false } },
        )

        fun fromMasks(masks: Map<DrumVoice, Int>): DrumPattern = DrumPattern(
            DrumVoice.entries.associateWith { voice ->
                val mask = masks[voice] ?: 0
                List(DRUM_STEPS) { step -> (mask and (1 shl step)) != 0 }
            },
        )
    }
}

data class DrumPreset(
    val name: String,
    val bpm: Int,
    val feel: String,
    val pattern: DrumPattern,
)

/**
 * A small, honest library of common grooves. They are starting points: every
 * cell can be edited, and an edited pattern is labelled "My groove".
 */
val DRUM_PRESETS: List<DrumPreset> = listOf(
    DrumPreset(
        name = "Rock",
        bpm = 110,
        feel = "Steady backbeat with an eighth-note hat.",
        pattern = drumPattern(
            kick = "x.......x.x.....",
            snare = "....x.......x...",
            closedHat = "x.x.x.x.x.x.x.x.",
        ),
    ),
    DrumPreset(
        name = "Pop",
        bpm = 100,
        feel = "Clean kick on one and three, snare on two and four.",
        pattern = drumPattern(
            kick = "x.......x.......",
            snare = "....x.......x...",
            closedHat = "x.x.x.x.x.x.x.x.",
        ),
    ),
    DrumPreset(
        name = "Dance",
        bpm = 124,
        feel = "Four on the floor with off-beat hats and a clap.",
        pattern = drumPattern(
            kick = "x...x...x...x...",
            snare = "....x.......x...",
            closedHat = "..x...x...x...x.",
            clap = "....x.......x...",
        ),
    ),
    DrumPreset(
        name = "Disco",
        bpm = 116,
        feel = "Four on the floor with an open hat lift.",
        pattern = drumPattern(
            kick = "x...x...x...x...",
            snare = "....x.......x...",
            closedHat = "x.x.x.x.x.x.x.x.",
            openHat = "..x...x...x...x.",
            clap = "....x.......x...",
        ),
    ),
    DrumPreset(
        name = "Funk",
        bpm = 96,
        feel = "Syncopated kick and sixteenth-note hats.",
        pattern = drumPattern(
            kick = "x..x..x...x.x...",
            snare = "....x..x..x.x...",
            closedHat = "xxxxxxxxxxxxxxxx",
            openHat = "......x.........",
        ),
    ),
    DrumPreset(
        name = "Blues",
        bpm = 88,
        feel = "Laid-back shuffle feel for twelve-bar practice.",
        pattern = drumPattern(
            kick = "x.....x...x.....",
            snare = "....x.......x...",
            closedHat = "x.xxx.xxx.xxx.xx",
        ),
    ),
    DrumPreset(
        name = "Reggae",
        bpm = 74,
        feel = "One drop: kick and snare together on beat three.",
        pattern = drumPattern(
            kick = "...x............",
            snare = "...x............",
            closedHat = "..x...x...x...x.",
        ),
    ),
    DrumPreset(
        name = "Metal",
        bpm = 160,
        feel = "Driving double-kick pattern at speed.",
        pattern = drumPattern(
            kick = "x.xxx.xxx.xxx.xx",
            snare = "....x.......x...",
            closedHat = "x.x.x.x.x.x.x.x.",
        ),
    ),
    DrumPreset(
        name = "Hip hop",
        bpm = 86,
        feel = "Loose kick placement with a solid backbeat.",
        pattern = drumPattern(
            kick = "x......x..x.....",
            snare = "....x.......x...",
            closedHat = "x.x.x.x.x.x.x.x.",
        ),
    ),
    DrumPreset(
        name = "Ballad",
        bpm = 72,
        feel = "Slow quarter-note pulse with room to sing.",
        pattern = drumPattern(
            kick = "x.......x.......",
            snare = "....x.......x...",
            closedHat = "x...x...x...x...",
            lowTom = "..............x.",
        ),
    ),
)

private const val EMPTY_DRUM_ROW = "................"

private fun drumPattern(
    kick: String,
    snare: String,
    closedHat: String,
    openHat: String = EMPTY_DRUM_ROW,
    clap: String = EMPTY_DRUM_ROW,
    lowTom: String = EMPTY_DRUM_ROW,
): DrumPattern = DrumPattern(
    mapOf(
        DrumVoice.KICK to parseDrumRow(kick),
        DrumVoice.SNARE to parseDrumRow(snare),
        DrumVoice.CLOSED_HAT to parseDrumRow(closedHat),
        DrumVoice.OPEN_HAT to parseDrumRow(openHat),
        DrumVoice.CLAP to parseDrumRow(clap),
        DrumVoice.LOW_TOM to parseDrumRow(lowTom),
    ),
)

private fun parseDrumRow(row: String): List<Boolean> {
    require(row.length == DRUM_STEPS) { "Drum row must be $DRUM_STEPS characters: $row" }
    return row.map { it == 'x' || it == 'X' }
}
