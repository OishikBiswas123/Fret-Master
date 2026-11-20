package com.fretmaster.data.repository

import android.content.Context

/** Stores the chord names the player has starred, as a plain string set. */
class FavouriteStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("chord_favourites", Context.MODE_PRIVATE)

    fun load(): Set<String> = prefs.getStringSet(KEY, emptySet())?.toSet() ?: emptySet()

    fun save(names: Set<String>) {
        prefs.edit().putStringSet(KEY, names).apply()
    }

    private companion object {
        const val KEY = "names"
    }
}
