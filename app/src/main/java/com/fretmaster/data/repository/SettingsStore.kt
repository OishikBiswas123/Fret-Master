package com.fretmaster.data.repository

import android.content.Context
import com.fretmaster.data.model.ChordInstrument
import com.fretmaster.data.model.ClickSound
import com.fretmaster.data.model.Subdivision
import com.fretmaster.data.model.TimeSignature
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class MetronomeSettings(
    val bpm: Int = 120,
    val timeSignature: TimeSignature = TimeSignature.FOUR_FOUR,
    val subdivision: Subdivision = Subdivision.QUARTER,
    val clickSound: ClickSound = ClickSound.WOOD_BLOCK,
    val accentVolume: Float = 1.0f,
    val regularVolume: Float = 0.7f,
    val hapticOnAccent: Boolean = true,
) {
    fun sanitized(): MetronomeSettings = copy(
        bpm = bpm.coerceIn(MIN_BPM, MAX_BPM),
        accentVolume = accentVolume.coerceIn(0f, 1f),
        regularVolume = regularVolume.coerceIn(0f, 1f),
    )

    companion object {
        const val MIN_BPM = 20
        const val MAX_BPM = 300
    }
}

data class AppSettings(
    /** Reference pitch for A4 in Hz. Orchestras and baroque tunings vary from 415 to 444. */
    val a4: Float = 440f,
    /** Instrument whose chord library was last open in Chord Lessons. */
    val chordInstrument: ChordInstrument = ChordInstrument.GUITAR,
    val metronome: MetronomeSettings = MetronomeSettings(),
    /** Mirrors every chord diagram and fretboard for left-handed players. */
    val leftHanded: Boolean = false,
    /** Pure black, high-contrast mode that keeps the screen awake. */
    val stageMode: Boolean = false,
    /** Comfortable vocal range from the Scale Finder, used to suggest capo/shape keys. */
    val vocalLowMidi: Int? = null,
    val vocalHighMidi: Int? = null,
) {
    val hasVocalRange: Boolean
        get() = vocalLowMidi != null && vocalHighMidi != null && vocalHighMidi > vocalLowMidi
}

/** App-wide preferences backed by SharedPreferences and exposed as a hot StateFlow. */
class SettingsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(
        AppSettings(
            a4 = prefs.getFloat(KEY_A4, 440f).coerceIn(MIN_A4, MAX_A4),
            chordInstrument = readEnum(KEY_CHORD_INSTRUMENT, ChordInstrument.GUITAR),
            metronome = readMetronome(),
            leftHanded = prefs.getBoolean(KEY_LEFT_HANDED, false),
            stageMode = prefs.getBoolean(KEY_STAGE_MODE, false),
            vocalLowMidi = prefs.getInt(KEY_VOCAL_LOW, -1).takeIf { it >= 0 },
            vocalHighMidi = prefs.getInt(KEY_VOCAL_HIGH, -1).takeIf { it >= 0 },
        )
    )
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun setA4(value: Float) {
        val clamped = value.coerceIn(MIN_A4, MAX_A4)
        prefs.edit().putFloat(KEY_A4, clamped).apply()
        _settings.update { it.copy(a4 = clamped) }
    }

    fun setChordInstrument(instrument: ChordInstrument) {
        prefs.edit().putString(KEY_CHORD_INSTRUMENT, instrument.name).apply()
        _settings.update { it.copy(chordInstrument = instrument) }
    }

    fun setLeftHanded(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LEFT_HANDED, enabled).apply()
        _settings.update { it.copy(leftHanded = enabled) }
    }

    fun setStageMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_STAGE_MODE, enabled).apply()
        _settings.update { it.copy(stageMode = enabled) }
    }

    fun setVocalRange(lowMidi: Int, highMidi: Int) {
        val low = lowMidi.coerceIn(24, 96)
        val high = highMidi.coerceIn(low + 1, 108)
        prefs.edit()
            .putInt(KEY_VOCAL_LOW, low)
            .putInt(KEY_VOCAL_HIGH, high)
            .apply()
        _settings.update { it.copy(vocalLowMidi = low, vocalHighMidi = high) }
    }

    fun clearVocalRange() {
        prefs.edit().remove(KEY_VOCAL_LOW).remove(KEY_VOCAL_HIGH).apply()
        _settings.update { it.copy(vocalLowMidi = null, vocalHighMidi = null) }
    }

    fun setMetronome(value: MetronomeSettings) {
        val clean = value.sanitized()
        prefs.edit()
            .putInt(KEY_METRONOME_BPM, clean.bpm)
            .putString(KEY_METRONOME_TIME_SIGNATURE, clean.timeSignature.name)
            .putString(KEY_METRONOME_SUBDIVISION, clean.subdivision.name)
            .putString(KEY_METRONOME_CLICK_SOUND, clean.clickSound.name)
            .putFloat(KEY_METRONOME_ACCENT_VOLUME, clean.accentVolume)
            .putFloat(KEY_METRONOME_REGULAR_VOLUME, clean.regularVolume)
            .putBoolean(KEY_METRONOME_HAPTIC, clean.hapticOnAccent)
            .apply()
        _settings.update { it.copy(metronome = clean) }
    }

    private fun readMetronome(): MetronomeSettings = MetronomeSettings(
        bpm = prefs.getInt(KEY_METRONOME_BPM, MetronomeSettings().bpm),
        timeSignature = readEnum(KEY_METRONOME_TIME_SIGNATURE, TimeSignature.FOUR_FOUR),
        subdivision = readEnum(KEY_METRONOME_SUBDIVISION, Subdivision.QUARTER),
        clickSound = readEnum(KEY_METRONOME_CLICK_SOUND, ClickSound.WOOD_BLOCK),
        accentVolume = prefs.getFloat(KEY_METRONOME_ACCENT_VOLUME, 1.0f),
        regularVolume = prefs.getFloat(KEY_METRONOME_REGULAR_VOLUME, 0.7f),
        hapticOnAccent = prefs.getBoolean(KEY_METRONOME_HAPTIC, true),
    ).sanitized()

    private inline fun <reified T : Enum<T>> readEnum(key: String, default: T): T {
        val stored = prefs.getString(key, null) ?: return default
        return runCatching { enumValueOf<T>(stored) }.getOrDefault(default)
    }

    companion object {
        const val MIN_A4 = 430f
        const val MAX_A4 = 450f
        private const val KEY_A4 = "a4_hz"
        private const val KEY_CHORD_INSTRUMENT = "chord_instrument"
        private const val KEY_METRONOME_BPM = "metronome_bpm"
        private const val KEY_METRONOME_TIME_SIGNATURE = "metronome_time_signature"
        private const val KEY_METRONOME_SUBDIVISION = "metronome_subdivision"
        private const val KEY_METRONOME_CLICK_SOUND = "metronome_click_sound"
        private const val KEY_METRONOME_ACCENT_VOLUME = "metronome_accent_volume"
        private const val KEY_METRONOME_REGULAR_VOLUME = "metronome_regular_volume"
        private const val KEY_METRONOME_HAPTIC = "metronome_haptic"
        private const val KEY_LEFT_HANDED = "left_handed"
        private const val KEY_STAGE_MODE = "stage_mode"
        private const val KEY_VOCAL_LOW = "vocal_low_midi"
        private const val KEY_VOCAL_HIGH = "vocal_high_midi"
    }
}
