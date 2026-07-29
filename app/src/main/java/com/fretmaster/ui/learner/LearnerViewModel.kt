package com.fretmaster.ui.learner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fretmaster.audio.ChordPlayer
import com.fretmaster.data.model.ChordCategory
import com.fretmaster.data.model.ChordShape
import com.fretmaster.music.chordCategories
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LearnerViewMode { BROWSE, PRACTICE }

data class LearnerState(
    val viewMode: LearnerViewMode = LearnerViewMode.BROWSE,
    val categories: List<ChordCategory> = chordCategories,
    val selectedCategory: String = "All",
    val currentChordIndex: Int = 0,
    val isPlaying: Boolean = false,
)

class LearnerViewModel : ViewModel() {

    private val _state = MutableStateFlow(LearnerState())
    val state: StateFlow<LearnerState> = _state.asStateFlow()

    private val player = ChordPlayer()

    val filteredChords: List<ChordShape>
        get() {
            val s = _state.value
            return if (s.selectedCategory == "All") {
                s.categories.flatMap { it.chords }
            } else {
                s.categories.find { it.name == s.selectedCategory }?.chords ?: emptyList()
            }
        }

    val currentChord: ChordShape?
        get() = filteredChords.getOrNull(_state.value.currentChordIndex)

    fun selectCategory(category: String) {
        _state.update { it.copy(selectedCategory = category, currentChordIndex = 0) }
    }

    fun setViewMode(mode: LearnerViewMode) {
        _state.update { it.copy(viewMode = mode, currentChordIndex = 0) }
    }

    fun selectChord(index: Int) {
        _state.update { it.copy(viewMode = LearnerViewMode.PRACTICE, currentChordIndex = index) }
    }

    fun nextChord() {
        val s = _state.value
        val max = filteredChords.size - 1
        if (s.currentChordIndex < max) {
            _state.update { it.copy(currentChordIndex = s.currentChordIndex + 1) }
        }
    }

    fun previousChord() {
        val s = _state.value
        if (s.currentChordIndex > 0) {
            _state.update { it.copy(currentChordIndex = s.currentChordIndex - 1) }
        }
    }

    fun playCurrentChord() {
        val chord = currentChord ?: return
        _state.update { it.copy(isPlaying = true) }
        viewModelScope.launch {
            try {
                player.play(chord)
            } catch (_: Exception) {
            } finally {
                _state.update { it.copy(isPlaying = false) }
            }
        }
    }

    fun backToBrowse() {
        _state.update { it.copy(viewMode = LearnerViewMode.BROWSE) }
    }
}
