package com.fretmaster.ui.transposer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fretmaster.FretMasterApp
import com.fretmaster.data.db.Song
import com.fretmaster.data.repository.SongRepository
import com.fretmaster.music.Notation
import com.fretmaster.music.suggestedCapo
import com.fretmaster.music.transposeText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
)

class TransposerViewModel(private val repository: SongRepository) : ViewModel() {

    private val _state = MutableStateFlow(TransposerState())
    val state: StateFlow<TransposerState> = _state.asStateFlow()

    val outputText: String
        get() {
            val s = _state.value
            return if (s.inputText.isBlank()) ""
            else transposeText(s.inputText, s.offset, s.notation)
        }

    val capoFret: Int?
        get() = suggestedCapo(_state.value.offset)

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
        _state.update { it.copy(showLibrary = false) }
    }

    fun saveSong(title: String) {
        val s = _state.value
        if (title.isBlank() || s.inputText.isBlank()) return

        viewModelScope.launch {
            val id = repository.insertSong(
                title = title,
                content = s.inputText,
                offset = s.offset,
                notation = s.notation.name,
            )
            _state.update {
                it.copy(
                    currentSongId = id,
                    showSaveDialog = false,
                )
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
                showLibrary = false,
            )
        }
    }

    fun deleteSong(id: Long) {
        viewModelScope.launch {
            repository.deleteSong(id)
            loadSongs()
        }
    }

    class Factory(private val app: FretMasterApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TransposerViewModel(SongRepository(app.dbHelper)) as T
        }
    }
}
