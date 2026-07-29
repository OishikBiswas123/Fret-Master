package com.fretmaster.data.repository

import com.fretmaster.data.db.DatabaseHelper
import com.fretmaster.data.db.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SongRepository(private val dbHelper: DatabaseHelper) {

    private val queries get() = dbHelper.database.songQueries

    suspend fun getAllSongs(): List<Song> = withContext(Dispatchers.IO) {
        queries.getAll().executeAsList()
    }

    suspend fun getSongById(id: Long): Song? = withContext(Dispatchers.IO) {
        queries.getById(id).executeAsOneOrNull()
    }

    suspend fun searchByTitle(title: String): List<Song> = withContext(Dispatchers.IO) {
        queries.searchByTitle(title).executeAsList()
    }

    suspend fun insertSong(
        title: String,
        content: String,
        offset: Int,
        notation: String,
    ): Long = withContext(Dispatchers.IO) {
        queries.insert(
            title = title,
            content = content,
            offset_value = offset.toLong(),
            notation = notation,
            created_at = System.currentTimeMillis(),
        )
        queries.lastInsertId().executeAsOne()
    }

    suspend fun updateSong(
        id: Long,
        title: String,
        content: String,
        offset: Int,
        notation: String,
    ) = withContext(Dispatchers.IO) {
        queries.update(
            title = title,
            content = content,
            offset_value = offset.toLong(),
            notation = notation,
            id = id,
        )
    }

    suspend fun deleteSong(id: Long) = withContext(Dispatchers.IO) {
        queries.delete(id)
    }
}
