package com.fretmaster.ui.transposer

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fretmaster.FretMasterApp
import com.fretmaster.data.db.Song
import com.fretmaster.data.repository.DraftStore
import com.fretmaster.data.repository.SongRepository
import com.fretmaster.data.repository.TransposerDraft
import com.fretmaster.music.Notation
import com.fretmaster.music.appendImportedText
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
import com.fretmaster.ocr.ChartImportEngine
import com.fretmaster.ocr.ChartImportResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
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
    val importing: Boolean = false,
    val importStatus: String? = null,
    val showImportDialog: Boolean = false,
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

class TransposerViewModel(
    private val repository: SongRepository,
    private val draftStore: DraftStore,
    private val importEngine: ChartImportEngine,
) : ViewModel() {

    private val _state = MutableStateFlow(TransposerState())
    val state: StateFlow<TransposerState> = _state.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private var draftJob: Job? = null
    private var importJob: Job? = null
    private var pendingImportUris: List<Uri> = emptyList()

    /**
     * Target key requested by the Scale Finder. It can only be resolved once a
     * chart is present, because the shift depends on the chart's own key.
     */
    private var pendingTargetKey: String? = null

    init {
        draftStore.load()?.let { draft ->
            _state.value = TransposerState(
                inputText = draft.text,
                offset = draft.offset,
                notation = draft.notation,
                currentSongId = draft.songId,
                currentTitle = draft.title,
            )
            // The song may have been deleted while the app was closed.
            draft.songId?.let { id ->
                viewModelScope.launch {
                    if (repository.getSongById(id) == null) {
                        _state.update { it.copy(currentSongId = null, currentTitle = "") }
                        persistDraft()
                    }
                }
            }
        }
    }

    fun loadSongs() {
        viewModelScope.launch {
            val songs = repository.getAllSongs()
            _state.update { it.copy(savedSongs = songs) }
        }
    }

    fun updateInput(text: String) {
        _state.update { it.copy(inputText = text) }
        applyPendingTargetKey()
        persistDraft()
    }

    /**
     * Applies a key chosen in the Scale Finder against the chart's own key, so
     * the result is the requested key rather than a blind semitone shift.
     */
    fun applyTargetKey(key: String) {
        if (noteToIndex(key) < 0) return
        if (hasChart()) {
            setTargetKey(key)
        } else {
            pendingTargetKey = key
        }
    }

    private fun hasChart(): Boolean = _state.value.inputText.lineSequence().any { isChordLine(it) }

    private fun applyPendingTargetKey() {
        val key = pendingTargetKey ?: return
        if (!hasChart()) return
        pendingTargetKey = null
        setTargetKey(key)
    }

    fun setOffset(offset: Int) {
        _state.update { it.copy(offset = offset.coerceIn(-6, 6)) }
        persistDraft()
    }

    fun incrementOffset() = setOffset(_state.value.offset + 1)

    fun decrementOffset() = setOffset(_state.value.offset - 1)

    fun resetOffset() = setOffset(0)

    fun setNotation(notation: Notation) {
        _state.update { it.copy(notation = notation) }
        persistDraft()
    }

    fun setTargetKey(target: String) {
        val s = _state.value
        val targetPitch = noteToIndex(target)
        val sourcePitch = noteToIndex(s.sourceKey)
        if (targetPitch < 0 || sourcePitch < 0) return
        val offset = shortestSemitoneOffset(sourcePitch, targetPitch)
        _state.update { it.copy(offset = offset) }
        persistDraft()
    }

    fun clearInput() {
        _state.update {
            it.copy(inputText = "", currentSongId = null, currentTitle = "", offset = 0)
        }
        draftJob?.cancel()
        draftStore.clear()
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
        applyPendingTargetKey()
        persistDraft()
    }

    // ---- Screenshot / PDF import ----

    /**
     * Called with the files picked from the document picker. If the chart box
     * already has text we ask whether to replace or append before reading.
     */
    fun onImportFilesPicked(uris: List<Uri>) {
        if (uris.isEmpty() || _state.value.importing) return
        if (_state.value.inputText.isBlank()) {
            startImport(uris, replace = true)
        } else {
            pendingImportUris = uris
            _state.update { it.copy(showImportDialog = true) }
        }
    }

    fun confirmImportReplace() = confirmImport(replace = true)

    fun confirmImportAppend() = confirmImport(replace = false)

    fun cancelImportDialog() {
        pendingImportUris = emptyList()
        _state.update { it.copy(showImportDialog = false) }
    }

    /** Cancels an in-flight import; pages already read are discarded. */
    fun cancelImport() {
        importJob?.cancel()
    }

    private fun confirmImport(replace: Boolean) {
        val uris = pendingImportUris
        pendingImportUris = emptyList()
        _state.update { it.copy(showImportDialog = false) }
        if (uris.isNotEmpty()) startImport(uris, replace)
    }

    private fun startImport(uris: List<Uri>, replace: Boolean) {
        _state.update { it.copy(importing = true, importStatus = "Opening files…") }
        importJob = viewModelScope.launch {
            try {
                val result = importEngine.import(uris) { progress ->
                    _state.update { it.copy(importStatus = progress.label) }
                }
                applyImportResult(result, replace)
            } catch (_: CancellationException) {
                _messages.trySend("Import cancelled")
            } catch (_: Exception) {
                _messages.trySend("Couldn't read the selected files")
            } finally {
                _state.update { it.copy(importing = false, importStatus = null) }
                importJob = null
            }
        }
    }

    private fun applyImportResult(result: ChartImportResult, replace: Boolean) {
        val imported = result.text.trim()
        if (imported.isBlank()) {
            _messages.trySend(result.problems.firstOrNull() ?: "No chord text found in the selected files")
            return
        }
        val s = _state.value
        val newText = if (replace || s.inputText.isBlank()) {
            imported
        } else {
            appendImportedText(s.inputText, imported)
        }
        _state.update {
            it.copy(
                inputText = newText,
                offset = if (replace) 0 else it.offset,
            )
        }
        applyPendingTargetKey()
        persistDraft()

        val pagesLabel = if (result.pages == 1) "1 page" else "${result.pages} pages"
        val filesLabel = if (result.files == 1) "1 file" else "${result.files} files"
        val skipped = result.problems.size
        val message = when {
            skipped == 0 -> "Imported $pagesLabel from $filesLabel"
            else -> "Imported $pagesLabel · $skipped file${if (skipped == 1) "" else "s"} skipped"
        }
        _messages.trySend(message)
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
            persistDraft()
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
        applyPendingTargetKey()
        persistDraft()
    }

    fun loadSongById(id: Long) {
        viewModelScope.launch {
            val song = repository.getSongById(id) ?: return@launch
            loadSong(song)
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
                persistDraft()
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
                persistDraft()
            }
            _state.update { it.copy(pendingDelete = null) }
            loadSongs()
            _messages.send("Song deleted")
        }
    }

    private fun persistDraft() {
        draftJob?.cancel()
        draftJob = viewModelScope.launch {
            delay(350)
            writeDraftNow()
        }
    }

    private fun writeDraftNow() {
        val s = _state.value
        if (s.inputText.isBlank()) {
            draftStore.clear()
        } else {
            draftStore.save(
                TransposerDraft(
                    text = s.inputText,
                    offset = s.offset,
                    notation = s.notation,
                    songId = s.currentSongId,
                    title = s.currentTitle,
                )
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        draftJob?.cancel()
        importJob?.cancel()
        writeDraftNow()
    }

    class Factory(private val app: FretMasterApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TransposerViewModel(
                repository = SongRepository(app.dbHelper),
                draftStore = DraftStore(app),
                importEngine = ChartImportEngine(app),
            ) as T
        }
    }
}
