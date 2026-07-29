package com.fretmaster.data.model

import com.fretmaster.music.midiToNoteName

data class VoiceType(
    val name: String,
    val description: String,
    val minMidi: Int,
    val maxMidi: Int,
    val bestKeys: List<String>,
)

val voiceTypes = listOf(
    VoiceType("Bass", "Deep, rich lowest notes (E2–E3)", 40, 51, listOf("C", "D", "E", "G", "A")),
    VoiceType("Baritone", "Warm middle vocal range (A2–A3)", 45, 57, listOf("D", "E", "F", "G", "A")),
    VoiceType("Tenor", "Higher male range (D3–D4)", 48, 64, listOf("G", "A", "B", "C", "D")),
    VoiceType("Alto", "Lower female range (G3–G4)", 53, 69, listOf("C", "D", "E", "F", "G")),
    VoiceType("Mezzo-Soprano", "Middle female range (A3–A4)", 55, 72, listOf("D", "E", "F", "G", "A")),
    VoiceType("Soprano", "Highest female range (C4–C6)", 60, 84, listOf("A", "B", "C", "D", "E")),
)

fun classifyVoiceType(lowMidi: Int, highMidi: Int): VoiceType? {
    return voiceTypes.minByOrNull { vt ->
        val lowDiff = (vt.minMidi - lowMidi).coerceAtLeast(0)
        val highDiff = (highMidi - vt.maxMidi).coerceAtLeast(0)
        lowDiff + highDiff
    }
}
