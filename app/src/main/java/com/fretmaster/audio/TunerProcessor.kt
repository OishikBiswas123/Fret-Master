package com.fretmaster.audio

import com.fretmaster.data.model.GUITAR_STRINGS
import com.fretmaster.data.model.GuitarStringDef

enum class TunerStatus { LISTENING, LOW, HIGH, IN_TUNE }

enum class ColorBand { FAR, CLOSE, PERFECT }

data class TunerReading(
    val frequency: Float,
    val midi: Double,
    val cents: Float,
    val status: TunerStatus,
    val colorBand: ColorBand,
    val targetString: GuitarStringDef?,
    val noteName: String,
)

fun computeTunerReading(
    frequency: Float,
    targetString: GuitarStringDef?,
    centsOverride: Float? = null,
    a4: Float = 440f,
): TunerReading {
    val midi = 12.0 * Math.log(frequency.toDouble() / a4) / Math.log(2.0) + 69.0
    val target = targetString ?: resolveNearestString(frequency, a4)
    val targetFreq = target.frequency * (a4 / 440f)
    val rawCents = (1200.0 * Math.log(frequency.toDouble() / targetFreq.toDouble()) / Math.log(2.0)).toFloat()
    val cents = (centsOverride ?: rawCents).coerceIn(-50f, 50f)

    val noteNames = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    val midiRounded = Math.round(midi).toInt()
    val noteName = "${noteNames[((midiRounded % 12) + 12) % 12]}"

    return TunerReading(
        frequency = frequency,
        midi = midi,
        cents = cents,
        status = getStatus(cents),
        colorBand = getColorBand(cents),
        targetString = target,
        noteName = noteName,
    )
}

fun resolveNearestString(frequency: Float, a4: Float = 440f): GuitarStringDef {
    return GUITAR_STRINGS.minByOrNull { s ->
        val target = s.frequency * (a4 / 440f)
        Math.abs(1200.0 * Math.log(frequency.toDouble() / target.toDouble()) / Math.log(2.0))
    } ?: GUITAR_STRINGS[0]
}

fun resolveStringByName(name: String): GuitarStringDef? {
    return GUITAR_STRINGS.find { it.name.equals(name, ignoreCase = true) }
}

private fun getStatus(cents: Float): TunerStatus {
    if (Math.abs(cents) <= 3f) return TunerStatus.IN_TUNE
    return if (cents < 0) TunerStatus.LOW else TunerStatus.HIGH
}

private fun getColorBand(cents: Float): ColorBand {
    return when {
        Math.abs(cents) <= 3f -> ColorBand.PERFECT
        Math.abs(cents) <= 10f -> ColorBand.CLOSE
        else -> ColorBand.FAR
    }
}
