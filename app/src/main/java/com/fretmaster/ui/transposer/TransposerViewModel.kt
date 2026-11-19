package com.fretmaster.ui.transposer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fretmaster.FretMasterApp
import com.fretmaster.data.db.Song
import com.fretmaster.data.repository.SongRepository
import com.fretmaster.music.Notation
import com.fretmaster.music.chromaticRoots
import com.fretmaster.music.detectPrefersFlats
import com.fretmaster.music.isChordLine
import com.fretmaster.music.isChordToken
import com.fretmaster.music.noteToIndex
import com.fretmaster.music.parseChord
import com.fretmaster.music.shortestSemitoneOffset
import com.fretmaster.music.suggestedCapo
import com.fretmaster.music.transposeNote
import com.fretmaster.music.transposeText
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TransposerState(
    val inputText: String = "",
    val offset: Int = 0,
    val notation: Notation = Notation.SHARP,
    val savedSongs: List<Song> = emptyList(),
    val showSaveDialog: Boolean = false,
    val showLibrary: Boolean = false,
    val currentSongId: Long? = null,
    val currentTitle: String = "",
    val searchQuery: String = "",
    val pendingDelete: Song? = null,
) {
    val outputText: String
        get() = if (inputText.isBlank()) "" else transposeText(inputText, offset, notation)

    val filteredSongs: List<Song>
        get() = if (searchQuery.isBlank()) savedSongs
        else savedSongs.filter { it.title.contains(searchQuery, ignoreCase = true) }

    val capoFret: Int? get() = suggestedCapo(offset)

    private val prefersFlats: Boolean
        get() = when (notation) {
            Notation.FLAT -> true
            Notation.SHARP -> false
            Notation.SMART -> detectPrefersFlats(inputText)
        }

    /** Root of the first chord in the chart, used as the source key. */
    val sourceKey: String
        get() {
            val firstChord = inputText.lineSequence()
                .firstOrNull { isChordLine(it) }
                ?.split(Regex("""\s+"""))
                ?.firstOrNull { isChordToken(it) }
                ?: return "C"
            return parseChord(firstChord)?.root ?: "C"
        }

    val targetKey: String get() = transposeNote(sourceKey, offset, prefersFlats)

    val availableKeys: List<String> get() = chromaticRoots(prefersFlats)
}

class TransposerViewModel(private val repository: SongRepository) : ViewModel() {

    private val _state = MutableStateFlow(TransposerState())
    val state: StateFlow<TransposerState> = _state.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun loadSongs() {
        viewModelScope.launch {
            val songs = repository.getAllSongs()
            _state.update { it.copy(savedSongs = songs) }
        }
    }

    fun updateInput(text: String) {
        _state.update { it.copy(inputText = text) }
    }

    fun setOffset(offset: Int) {
        _state.update { it.copy(offset = offset.coerceIn(-6, 6)) }
    }

    fun incrementOffset() = setOffset(_state.value.offset + 1)

    fun decrementOffset() = setOffset(_state.value.offset - 1)

    fun resetOffset() = setOffset(0)

    fun setNotation(notation: Notation) {
        _state.update { it.copy(notation = notation) }
    }

    fun setTargetKey(target: String) {
        val s = _state.value
        val targetPitch = noteToIndex(target)
        val sourcePitch = noteToIndex(s.sourceKey)
        if (targetPitch < 0 || sourcePitch < 0) return
        val offset = shortestSemitoneOffset(sourcePitch, targetPitch)
        _state.update { it.copy(offset = offset) }
    }

    fun clearInput() {
        _state.update {
            it.copy(inputText = "", currentSongId = null, currentTitle = "", offset = 0)
        }
    }

    fun loadExample() {
        _state.update {
            it.copy(
                inputText = "G  D  Em  C\nTwinkle twinkle little star\nHow I wonder what you are",
                offset = 0,
                notation = Notation.SHARP,
                currentSongId = null,
                currentTitle = "",
            )
        }
    }

    fun showSaveDialog() {
        _state.update { it.copy(showSaveDialog = true) }
    }

    fun hideSaveDialog() {
        _state.update { it.copy(showSaveDialog = false) }
    }

    fun showLibrary() {
        loadSongs()
        _state.update { it.copy(showLibrary = true) }
    }

    fun hideLibrary() {
        _state.update { it.copy(showLibrary = false, pendingDelete = null) }
    }

    fun setSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun requestDelete(song: Song) {
        _state.update { it.copy(pendingDelete = song) }
    }

    fun cancelDelete() {
        _state.update { it.copy(pendingDelete = null) }
    }

    fun saveSong(title: String) {
        val s = _state.value
        if (title.isBlank() || s.inputText.isBlank()) return

        viewModelScope.launch {
            val existingId = s.currentSongId
            if (existingId == null) {
                val id = repository.insertSong(
                    title = title.trim(),
                    content = s.inputText,
                    offset = s.offset,
                    notation = s.notation.name,
                )
                _state.update {
                    it.copy(currentSongId = id, currentTitle = title.trim(), showSaveDialog = false)
                }
                _messages.send("Song saved")
            } else {
                repository.updateSong(
                    id = existingId,
                    title = title.trim(),
                    content = s.inputText,
                    offset = s.offset,
                    notation = s.notation.name,
                )
                _state.update {
                    it.copy(currentTitle = title.trim(), showSaveDialog = false)
                }
                _messages.send("Song updated")
            }
            loadSongs()
        }
    }

    fun loadSong(song: Song) {
        val notation = try { Notation.valueOf(song.notation) } catch (_: Exception) { Notation.SHARP }
        _state.update {
            it.copy(
                inputText = song.content,
                offset = song.offset_value.toInt(),
                notation = notation,
                currentSongId = song.id,
                currentTitle = song.title,
                showLibrary = false,
            )
        }
    }

    fun renameSong(song: Song, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.updateSong(
                id = song.id,
                title = title.trim(),
                content = song.content,
                offset = song.offset_value.toInt(),
                notation = song.notation,
            )
            if (_state.value.currentSongId == song.id) {
                _state.update { it.copy(currentTitle = title.trim()) }
            }
            loadSongs()
            _messages.send("Song renamed")
        }
    }

    fun confirmDelete() {
        val song = _state.value.pendingDelete ?: return
        viewModelScope.launch {
            repository.deleteSong(song.id)
            if (_state.value.currentSongId == song.id) {
                _state.update { it.copy(currentSongId = null, currentTitle = "") }
            }
            _state.update { it.copy(pendingDelete = null) }
            loadSongs()
            _messages.send("Song deleted")
        }
    }

    class Factory(private val app: FretMasterApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TransposerViewModel(SongRepository(app.dbHelper)) as T
        }
    }
}
