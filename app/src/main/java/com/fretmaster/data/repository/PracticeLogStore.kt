package com.fretmaster.data.repository

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class PracticeSession(
    val tool: String,
    val startedAt: Long,
    val durationMs: Long,
)

/**
 * Practice sessions are append-only and small, so they live in JSON in
 * SharedPreferences instead of needing a database migration on existing
 * installs. The log keeps the newest [MAX_SESSIONS] entries.
 */
class PracticeLogStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("practice_log", Context.MODE_PRIVATE)

    fun load(): List<PracticeSession> {
        val raw = prefs.getString(KEY_SESSIONS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val tool = item.optString("tool", "").trim()
                    val duration = item.optLong("ms", 0L)
                    if (tool.isBlank() || duration <= 0L) continue
                    add(
                        PracticeSession(
                            tool = tool,
                            startedAt = item.optLong("at", 0L),
                            durationMs = duration,
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun append(session: PracticeSession) {
        val updated = load() + session
        val trimmed = if (updated.size > MAX_SESSIONS) {
            updated.takeLast(MAX_SESSIONS)
        } else {
            updated
        }
        val array = JSONArray()
        trimmed.forEach { entry ->
            array.put(
                JSONObject()
                    .put("tool", entry.tool)
                    .put("at", entry.startedAt)
                    .put("ms", entry.durationMs)
            )
        }
        prefs.edit().putString(KEY_SESSIONS, array.toString()).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_SESSIONS).apply()
    }

    private companion object {
        const val KEY_SESSIONS = "sessions_v1"
        const val MAX_SESSIONS = 2000
    }
}
