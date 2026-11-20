package com.fretmaster.data.repository

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AppSettings(
    /** Reference pitch for A4 in Hz. Orchestras and baroque tunings vary from 415 to 444. */
    val a4: Float = 440f,
)

/** App-wide preferences backed by SharedPreferences and exposed as a hot StateFlow. */
class SettingsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(
        AppSettings(a4 = prefs.getFloat(KEY_A4, 440f).coerceIn(MIN_A4, MAX_A4))
    )
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun setA4(value: Float) {
        val clamped = value.coerceIn(MIN_A4, MAX_A4)
        prefs.edit().putFloat(KEY_A4, clamped).apply()
        _settings.update { it.copy(a4 = clamped) }
    }

    companion object {
        const val MIN_A4 = 430f
        const val MAX_A4 = 450f
        private const val KEY_A4 = "a4_hz"
    }
}
