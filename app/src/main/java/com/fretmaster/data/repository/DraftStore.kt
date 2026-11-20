package com.fretmaster.data.repository

import android.content.Context
import com.fretmaster.music.Notation

data class TransposerDraft(
    val text: String,
    val offset: Int,
    val notation: Notation,
    val songId: Long?,
    val title: String,
)

/**
 * Keeps the chart the player was working on between launches, so closing the
 * app mid-song never loses the pasted lyrics.
 */
class DraftStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("transposer_draft", Context.MODE_PRIVATE)

    fun load(): TransposerDraft? {
        val text = prefs.getString(KEY_TEXT, null) ?: return null
        if (text.isBlank()) return null
        val notation = prefs.getString(KEY_NOTATION, null)
            ?.let { name -> Notation.entries.firstOrNull { it.name == name } }
            ?: Notation.SHARP
        val id = prefs.getLong(KEY_SONG_ID, -1L).takeIf { it >= 0 }
        return TransposerDraft(
            text = text,
            offset = prefs.getInt(KEY_OFFSET, 0).coerceIn(-6, 6),
            notation = notation,
            songId = id,
            title = prefs.getString(KEY_TITLE, "").orEmpty(),
        )
    }

    fun save(draft: TransposerDraft) {
        prefs.edit()
            .putString(KEY_TEXT, draft.text)
            .putInt(KEY_OFFSET, draft.offset)
            .putString(KEY_NOTATION, draft.notation.name)
            .putLong(KEY_SONG_ID, draft.songId ?: -1L)
            .putString(KEY_TITLE, draft.title)
            .apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val KEY_TEXT = "text"
        const val KEY_OFFSET = "offset"
        const val KEY_NOTATION = "notation"
        const val KEY_SONG_ID = "song_id"
        const val KEY_TITLE = "title"
    }
}
