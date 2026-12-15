package com.fretmaster.data.repository

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Setlist(
    val id: Long,
    val name: String,
    val songIds: List<Long> = emptyList(),
)

/**
 * Setlists are small and relational only to the Song table, so they live in
 * SharedPreferences as JSON instead of requiring a database migration.
 */
class SetlistStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("song_setlists", Context.MODE_PRIVATE)

    fun load(): List<Setlist> {
        val raw = prefs.getString(KEY_SETLISTS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val name = item.optString("name", "").trim()
                    if (name.isBlank()) continue
                    val ids = item.optJSONArray("songIds") ?: JSONArray()
                    val songIds = buildList {
                        for (idIndex in 0 until ids.length()) {
                            val id = ids.optLong(idIndex, -1L)
                            if (id > 0) add(id)
                        }
                    }
                    add(
                        Setlist(
                            id = item.optLong("id", index + 1L),
                            name = name,
                            songIds = songIds,
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(setlists: List<Setlist>) {
        val array = JSONArray()
        setlists.forEach { setlist ->
            val ids = JSONArray()
            setlist.songIds.forEach { ids.put(it) }
            array.put(
                JSONObject()
                    .put("id", setlist.id)
                    .put("name", setlist.name)
                    .put("songIds", ids)
            )
        }
        prefs.edit().putString(KEY_SETLISTS, array.toString()).apply()
    }

    private companion object {
        const val KEY_SETLISTS = "setlists_v1"
    }
}
