package com.fretmaster.data.repository

import android.content.Context
import com.fretmaster.music.DRUM_MAX_BPM
import com.fretmaster.music.DRUM_MIN_BPM
import com.fretmaster.music.DrumPattern
import com.fretmaster.music.DrumVoice
import org.json.JSONObject

data class DrumSnapshot(
    val bpm: Int,
    val volume: Float,
    val presetName: String,
    val pattern: DrumPattern,
)

/** Persists the groove the player was editing, so it survives app restarts. */
class DrumPatternStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("drum_pattern", Context.MODE_PRIVATE)

    fun load(): DrumSnapshot? {
        val raw = prefs.getString(KEY_PATTERN, null) ?: return null
        return runCatching {
            val root = JSONObject(raw)
            val rows = root.optJSONObject("rows") ?: JSONObject()
            val masks = DrumVoice.entries.associateWith { voice -> rows.optInt(voice.name, 0) }
            DrumSnapshot(
                bpm = root.optInt("bpm", 110).coerceIn(DRUM_MIN_BPM, DRUM_MAX_BPM),
                volume = root.optDouble("volume", 0.9).toFloat().coerceIn(0f, 1f),
                presetName = root.optString("presetName", "My groove").ifBlank { "My groove" },
                pattern = DrumPattern.fromMasks(masks),
            )
        }.getOrNull()
    }

    fun save(snapshot: DrumSnapshot) {
        val rows = JSONObject()
        DrumVoice.entries.forEach { voice ->
            rows.put(voice.name, snapshot.pattern.encode(voice))
        }
        val root = JSONObject()
            .put("bpm", snapshot.bpm.coerceIn(DRUM_MIN_BPM, DRUM_MAX_BPM))
            .put("volume", snapshot.volume.coerceIn(0f, 1f).toDouble())
            .put("presetName", snapshot.presetName)
            .put("rows", rows)
        prefs.edit().putString(KEY_PATTERN, root.toString()).apply()
    }

    private companion object {
        const val KEY_PATTERN = "current_groove_v1"
    }
}
