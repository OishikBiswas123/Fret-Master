package com.fretmaster.ui.songbook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fretmaster.FretMasterApp
import com.fretmaster.data.db.Song
import com.fretmaster.data.repository.Setlist
import com.fretmaster.data.repository.SetlistStore
import com.fretmaster.data.repository.SongRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SongbookState(
    val songs: List<Song> = emptyList(),
    val setlists: List<Setlist> = emptyList(),
    val query: String = "",
    val tab: Int = 0,
    val selectedSetlistId: Long? = null,
    val showCreateSetlist: Boolean = false,
    val showSetlistChooser: Boolean = false,
    val showSongPicker: Boolean = false,
    val songPendingAdd: Song? = null,
    val notice: String? = null,
) {
    val filteredSongs: List<Song>
        get() = if (query.isBlank()) songs
        else songs.filter { it.title.contains(query, ignoreCase = true) }

    val selectedSetlist: Setlist?
        get() = setlists.firstOrNull { it.id == selectedSetlistId }
}

/**
 * Connects the existing Song library to ordered setlists. Songs stay in the
 * SQLDelight table; setlists only store song ids.
 */
class SongbookViewModel(
    private val songRepository: SongRepository,
    private val setlistStore: SetlistStore,
) : ViewModel() {

    private val _state = MutableStateFlow(
        SongbookState(setlists = setlistStore.load())
    )
    val state: StateFlow<SongbookState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val songs = songRepository.getAllSongs()
            _state.update { it.copy(songs = songs) }
        }
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query) }
    }

    fun selectTab(index: Int) {
        _state.update {
            it.copy(
                tab = index.coerceIn(0, 1),
                selectedSetlistId = if (index == 1) it.selectedSetlistId else null,
            )
        }
    }

    fun openSetlist(id: Long) {
        _state.update { it.copy(selectedSetlistId = id, tab = 1) }
    }

    fun closeSetlist() {
        _state.update { it.copy(selectedSetlistId = null) }
    }

    fun showCreateSetlist() {
        _state.update {
            it.copy(
                showCreateSetlist = true,
                showSetlistChooser = false,
                songPendingAdd = null,
            )
        }
    }

    fun showCreateSetlistFor(song: Song) {
        _state.update {
            it.copy(
                showCreateSetlist = true,
                showSetlistChooser = false,
                songPendingAdd = song,
            )
        }
    }

    fun hideCreateSetlist() {
        _state.update { it.copy(showCreateSetlist = false, songPendingAdd = null) }
    }

    fun createSetlist(name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        val current = _state.value
        val pending = current.songPendingAdd
        val newId = (current.setlists.maxOfOrNull { it.id } ?: 0L) + 1L
        val setlist = Setlist(
            id = newId,
            name = trimmed,
            songIds = if (pending != null) listOf(pending.id) else emptyList(),
        )
        val updated = current.setlists + setlist
        setlistStore.save(updated)
        _state.update {
            it.copy(
                setlists = updated,
                showCreateSetlist = false,
                showSetlistChooser = false,
                songPendingAdd = null,
                selectedSetlistId = setlist.id,
                tab = 1,
                notice = if (pending != null) {
                    "Added \"${pending.title}\" to $trimmed"
                } else {
                    "Setlist \"$trimmed\" created"
                },
            )
        }
    }

    fun deleteSetlist(id: Long) {
        val remaining = _state.value.setlists.filterNot { it.id == id }
        setlistStore.save(remaining)
        _state.update {
            it.copy(
                setlists = remaining,
                selectedSetlistId = if (it.selectedSetlistId == id) null else it.selectedSetlistId,
                notice = "Setlist deleted",
            )
        }
    }

    fun requestAddToSetlist(song: Song) {
        _state.update { it.copy(showSetlistChooser = true, songPendingAdd = song) }
    }

    fun hideSetlistChooser() {
        _state.update { it.copy(showSetlistChooser = false, songPendingAdd = null) }
    }

    fun chooseSetlist(setlistId: Long) {
        val song = _state.value.songPendingAdd ?: return
        addSong(setlistId, song)
    }

    fun showSongPicker() {
        _state.update { it.copy(showSongPicker = true) }
    }

    fun hideSongPicker() {
        _state.update { it.copy(showSongPicker = false) }
    }

    fun addSongToSelectedSetlist(song: Song) {
        val setlistId = _state.value.selectedSetlistId ?: return
        addSong(setlistId, song)
    }

    private fun addSong(setlistId: Long, song: Song) {
        val current = _state.value
        val setlist = current.setlists.firstOrNull { it.id == setlistId } ?: return
        if (song.id in setlist.songIds) {
            _state.update {
                it.copy(
                    showSetlistChooser = false,
                    showSongPicker = false,
                    songPendingAdd = null,
                    notice = "\"${song.title}\" is already in ${setlist.name}",
                )
            }
            return
        }
        val updated = current.setlists.map {
            if (it.id == setlistId) it.copy(songIds = it.songIds + song.id) else it
        }
        setlistStore.save(updated)
        _state.update {
            it.copy(
                setlists = updated,
                showSetlistChooser = false,
                showSongPicker = false,
                songPendingAdd = null,
                notice = "Added \"${song.title}\" to ${setlist.name}",
            )
        }
    }

    fun removeSong(setlistId: Long, songId: Long) {
        val updated = _state.value.setlists.map {
            if (it.id == setlistId) it.copy(songIds = it.songIds - songId) else it
        }
        setlistStore.save(updated)
        _state.update { it.copy(setlists = updated) }
    }

    fun moveSong(setlistId: Long, index: Int, delta: Int) {
        val updated = _state.value.setlists.map { setlist ->
            if (setlist.id != setlistId) {
                setlist
            } else {
                val target = index + delta
                val ids = setlist.songIds
                if (index !in ids.indices || target !in ids.indices) {
                    setlist
                } else {
                    val swapped = ids.toMutableList()
                    val moved = swapped[index]
                    swapped[index] = swapped[target]
                    swapped[target] = moved
                    setlist.copy(songIds = swapped)
                }
            }
        }
        setlistStore.save(updated)
        _state.update { it.copy(setlists = updated) }
    }

    fun clearNotice(notice: String) {
        _state.update { if (it.notice == notice) it.copy(notice = null) else it }
    }

    class Factory(private val app: FretMasterApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SongbookViewModel(
                songRepository = SongRepository(app.dbHelper),
                setlistStore = SetlistStore(app),
            ) as T
        }
    }
}
