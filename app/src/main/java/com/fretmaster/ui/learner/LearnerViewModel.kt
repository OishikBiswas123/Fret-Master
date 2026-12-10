package com.fretmaster.ui.learner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fretmaster.FretMasterApp
import com.fretmaster.audio.ChordPlayer
import com.fretmaster.data.model.ChordCategory
import com.fretmaster.data.model.ChordShape
import com.fretmaster.data.repository.FavouriteStore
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
    val query: String = "",
    val favouritesOnly: Boolean = false,
    val favourites: Set<String> = emptySet(),
    val currentChordIndex: Int = 0,
    val isPlaying: Boolean = false,
)

class LearnerViewModel(private val favouriteStore: FavouriteStore) : ViewModel() {

    private val _state = MutableStateFlow(LearnerState(favourites = favouriteStore.load()))
    val state: StateFlow<LearnerState> = _state.asStateFlow()

    private val player = ChordPlayer()

    val filteredChords: List<ChordShape>
        get() {
            val s = _state.value
            val byCategory = if (s.selectedCategory == "All") {
                s.categories.flatMap { it.chords }
            } else {
                s.categories.find { it.name == s.selectedCategory }?.chords ?: emptyList()
            }
            val trimmed = s.query.trim()
            val normalizedQuery = normalizeChordText(trimmed)
            return byCategory.filter { chord ->
                val matchesQuery = normalizedQuery.isEmpty() ||
                        normalizeChordText(chord.name).contains(normalizedQuery) ||
                        normalizeChordText(chord.description).contains(normalizedQuery)
                val matchesFavourite = !s.favouritesOnly || chord.name in s.favourites
                matchesQuery && matchesFavourite
            }
        }

    /**
     * Makes search forgiving about spacing and long quality words, so "C add 9",
     * "Cadd9" and "c major 9" all find the same shapes.
     */
    private fun normalizeChordText(text: String): String = text
        .lowercase()
        .replace("major", "maj")
        .replace("minor", "m")
        .replace("dominant", "")
        .replace("sharp", "#")
        .replace("flat", "b")
        .replace(Regex("""[\s()]"""), "")

    val currentChord: ChordShape?
        get() = filteredChords.getOrNull(_state.value.currentChordIndex)

    fun selectCategory(category: String) {
        _state.update { it.copy(selectedCategory = category, currentChordIndex = 0) }
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query, currentChordIndex = 0) }
    }

    fun toggleFavouritesOnly() {
        _state.update { it.copy(favouritesOnly = !it.favouritesOnly, currentChordIndex = 0) }
    }

    fun toggleFavourite(name: String) {
        val updated = if (name in _state.value.favourites) {
            _state.value.favourites - name
        } else {
            _state.value.favourites + name
        }
        favouriteStore.save(updated)
        _state.update { it.copy(favourites = updated) }
        // Removing the last favourite while the favourites filter is active can
        // empty the list; keep the practice carousel on a valid chord.
        val lastIndex = filteredChords.size - 1
        if (_state.value.currentChordIndex > lastIndex) {
            _state.update { it.copy(currentChordIndex = lastIndex.coerceAtLeast(0)) }
        }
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
        if (_state.value.isPlaying) {
            player.stop()
            _state.update { it.copy(isPlaying = false) }
            return
        }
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

    fun backToBrowse() = _state.update { it.copy(viewMode = LearnerViewMode.BROWSE) }

    override fun onCleared() {
        super.onCleared()
        player.stop()
    }

    class Factory(private val app: FretMasterApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LearnerViewModel(FavouriteStore(app)) as T
        }
    }
}
