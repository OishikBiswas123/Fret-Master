package com.fretmaster.data.repository

import android.content.Context
import com.fretmaster.data.model.ClickSound
import com.fretmaster.data.model.MetronomePreset
import com.fretmaster.data.model.Subdivision
import com.fretmaster.data.model.TimeSignature
import org.json.JSONArray
import org.json.JSONObject

/** Persists metronome presets in SharedPreferences as a small JSON array. */
class PresetStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("metronome_presets", Context.MODE_PRIVATE)

    fun load(): List<MetronomePreset> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        MetronomePreset(
                            name = obj.optString("name", "Preset"),
                            bpm = obj.optInt("bpm", 120).coerceIn(20, 300),
                            timeSignature = enumOrDefault(obj.optString("timeSignature"), TimeSignature.FOUR_FOUR),
                            subdivision = enumOrDefault(obj.optString("subdivision"), Subdivision.QUARTER),
                            clickSound = enumOrDefault(obj.optString("clickSound"), ClickSound.WOOD_BLOCK),
                            accentVolume = obj.optDouble("accentVolume", 1.0).toFloat().coerceIn(0f, 1f),
                            regularVolume = obj.optDouble("regularVolume", 0.7).toFloat().coerceIn(0f, 1f),
                            hapticOnAccent = obj.optBoolean("hapticOnAccent", true),
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(presets: List<MetronomePreset>) {
        val array = JSONArray()
        presets.forEach { preset ->
            array.put(
                JSONObject().apply {
                    put("name", preset.name)
                    put("bpm", preset.bpm)
                    put("timeSignature", preset.timeSignature.name)
                    put("subdivision", preset.subdivision.name)
                    put("clickSound", preset.clickSound.name)
                    put("accentVolume", preset.accentVolume.toDouble())
                    put("regularVolume", preset.regularVolume.toDouble())
                    put("hapticOnAccent", preset.hapticOnAccent)
                }
            )
        }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String, default: T): T {
        return enumValues<T>().firstOrNull { it.name == name } ?: default
    }

    private companion object {
        const val KEY = "presets"
    }
}
