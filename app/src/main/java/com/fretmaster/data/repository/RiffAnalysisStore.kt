package com.fretmaster.data.repository

import android.content.Context
import com.fretmaster.music.RiffAnalysis
import org.json.JSONObject
import java.io.File

/**
 * Caches the offline analysis per take. The stamp includes size and modified
 * time, so re-recording over a name or trimming a file naturally invalidates
 * the cached result.
 */
class RiffAnalysisStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("riff_analysis", Context.MODE_PRIVATE)

    fun get(file: File): RiffAnalysis? {
        val raw = prefs.getString(file.name, null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            if (json.optString("stamp") != stampOf(file)) return@runCatching null
            val key = if (json.has("key")) json.optInt("key") else null
            RiffAnalysis(
                keyPitch = key,
                isMinor = json.optBoolean("minor", false),
                bpm = if (json.has("bpm")) json.optInt("bpm") else null,
                centsOffset = if (json.has("cents")) json.optDouble("cents").toFloat() else null,
                confidence = json.optDouble("confidence", 0.0).toFloat(),
            )
        }.getOrNull()
    }

    fun put(file: File, analysis: RiffAnalysis) {
        runCatching {
            val json = JSONObject()
                .put("stamp", stampOf(file))
                .put("confidence", analysis.confidence.toDouble())
            analysis.keyPitch?.let { json.put("key", it) }
            if (analysis.keyPitch != null) json.put("minor", analysis.isMinor)
            analysis.bpm?.let { json.put("bpm", it) }
            analysis.centsOffset?.let { json.put("cents", it.toDouble()) }
            prefs.edit().putString(file.name, json.toString()).apply()
        }
    }

    fun remove(file: File) {
        prefs.edit().remove(file.name).apply()
    }

    private fun stampOf(file: File): String = "${file.length()}:${file.lastModified()}"
}
