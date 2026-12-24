package com.fretmaster.ui.transposer

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fretmaster.FretMasterApp
import com.fretmaster.components.StudioChip
import com.fretmaster.components.StudioHeroPanel
import com.fretmaster.components.StudioIconButton
import com.fretmaster.components.StudioPanel
import com.fretmaster.components.StudioPillButton
import com.fretmaster.components.StudioScreen
import com.fretmaster.components.StudioShape
import com.fretmaster.components.StudioSmallShape
import com.fretmaster.components.StudioTextField
import com.fretmaster.data.db.Song
import com.fretmaster.music.Notation
import com.fretmaster.ui.theme.BrassGold
import com.fretmaster.ui.theme.CardSurface
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.NeonPink
import com.fretmaster.ui.theme.RaisedSurface
import com.fretmaster.ui.theme.StrokeSubtle
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun TransposerScreen(
    onBack: () -> Unit,
    initialOffset: Int = 0,
    initialTargetKey: String = "",
    initialSongId: Long = -1L,
    onOpenSongbook: () -> Unit = {},
    viewModel: TransposerViewModel = viewModel(
        factory = TransposerViewModel.Factory(LocalContext.current.applicationContext as FretMasterApp),
    ),
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        viewModel.onImportFilesPicked(uris)
    }

    LaunchedEffect(initialOffset) {
        if (initialOffset != 0) viewModel.setOffset(initialOffset)
    }

    LaunchedEffect(initialTargetKey) {
        if (initialTargetKey.isNotBlank()) viewModel.applyTargetKey(initialTargetKey)
    }

    LaunchedEffect(initialSongId) {
        if (initialSongId > 0) viewModel.loadSongById(initialSongId)
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    StudioScreen(
        title = "Transposer",
        subtitle = "Move a song into the perfect key",
        accent = BrassGold,
        onBack = onBack,
        snackbarHostState = snackbarHostState,
        actions = {
            StudioIconButton(
                icon = Icons.Default.Save,
                contentDescription = "Save",
                accent = BrassGold,
                onClick = { viewModel.showSaveDialog() },
            )
            StudioIconButton(
                icon = Icons.Default.BookmarkBorder,
                contentDescription = "Library",
                onClick = { viewModel.showLibrary() },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            StudioHeroPanel(
                title = if (state.currentTitle.isBlank()) "Chord workspace" else state.currentTitle,
                subtitle = if (state.currentTitle.isBlank()) {
                    "Paste a chart or import screenshots and PDFs, shift semitones, and keep it readable."
                } else {
                    "Editing a saved song — saving will update it."
                },
                icon = Icons.Default.LibraryMusic,
                accent = BrassGold,
            )
            InputPanel(
                text = state.inputText,
                onTextChange = viewModel::updateInput,
                onClear = viewModel::clearInput,
                onExample = viewModel::loadExample,
                isImporting = state.importing,
                importStatus = state.importStatus,
                onImportClick = {
                    importLauncher.launch(arrayOf("image/*", "application/pdf"))
                },
                onCancelImport = viewModel::cancelImport,
            )
            TransposePanel(
                offset = state.offset,
                notation = state.notation,
                sourceKey = state.sourceKey,
                targetKey = state.targetKey,
                availableKeys = state.availableKeys,
                capoFret = state.capoFret,
                onDecrement = viewModel::decrementOffset,
                onIncrement = viewModel::incrementOffset,
                onReset = viewModel::resetOffset,
                onNotationChange = viewModel::setNotation,
                onTargetKeyChange = viewModel::setTargetKey,
                isKeyPickerEnabled = state.inputText.isNotBlank(),
            )
            OutputPanel(
                outputText = state.outputText,
                onCopy = {
                    clipboard.setText(AnnotatedString(state.outputText))
                    scope.launch { snackbarHostState.showSnackbar("Chart copied") }
                },
                onShare = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, state.outputText)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share chart"))
                },
            )
            Spacer(Modifier.height(18.dp))
        }
    }

    if (state.showSaveDialog) {
        SaveSongDialog(
            initialTitle = state.currentTitle,
            isUpdate = state.currentSongId != null,
            onDismiss = viewModel::hideSaveDialog,
            onSave = viewModel::saveSong,
        )
    }
    if (state.showImportDialog) {
        AlertDialog(
            onDismissRequest = viewModel::cancelImportDialog,
            containerColor = CardSurface,
            shape = StudioShape,
            tonalElevation = 0.dp,
            title = { Text("Add to existing chart?") },
            text = {
                Text("The Source chart already has text. Replace it with the imported chart, or add the import after the current text.")
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = viewModel::confirmImportAppend) {
                        Text("Append", color = ElectricBlue)
                    }
                    Button(
                        onClick = viewModel::confirmImportReplace,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    ) { Text("Replace") }
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelImportDialog) {
                    Text("Cancel")
                }
            },
        )
    }
    if (state.showLibrary) {
        LibrarySheet(
            songs = state.filteredSongs,
            searchQuery = state.searchQuery,
            onSearchChange = viewModel::setSearchQuery,
            onLoad = viewModel::loadSong,
            onRename = viewModel::renameSong,
            onDelete = viewModel::requestDelete,
            onDismiss = viewModel::hideLibrary,
            onOpenSongbook = {
                viewModel.hideLibrary()
                onOpenSongbook()
            },
        )
    }
    state.pendingDelete?.let { song ->
        AlertDialog(
            onDismissRequest = viewModel::cancelDelete,
            containerColor = CardSurface,
            shape = StudioShape,
            tonalElevation = 0.dp,
            title = { Text("Delete song?") },
            text = { Text("\"${song.title}\" will be permanently removed.") },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmDelete,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPink),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDelete) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun InputPanel(
    text: String,
    onTextChange: (String) -> Unit,
    onClear: () -> Unit,
    onExample: () -> Unit,
    isImporting: Boolean,
    importStatus: String?,
    onImportClick: () -> Unit,
    onCancelImport: () -> Unit,
) {
    StudioPanel(accent = ElectricBlue) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Source chart",
                style = MaterialTheme.typography.titleMedium.copy(color = TextWhite, fontWeight = FontWeight.Bold),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onExample) {
                    Text("Example", color = ElectricBlue, style = MaterialTheme.typography.labelLarge)
                }
                IconButton(onClick = onClear) {
                    Icon(Icons.Default.Clear, contentDescription = "Clear chart", tint = TextGray)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        StudioTextField(
            value = text,
            onValueChange = onTextChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
            placeholder = "G  D  Em  C\nTwinkle twinkle little star...",
            accent = ElectricBlue,
            minLines = 8,
            maxLines = 12,
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StudioPillButton(
                text = if (isImporting) "Reading…" else "Import image / PDF",
                icon = Icons.Default.AddPhotoAlternate,
                accent = ElectricBlue,
                onClick = { if (!isImporting) onImportClick() },
            )
            Spacer(Modifier.weight(1f))
            Text(
                "${text.length} characters",
                style = MaterialTheme.typography.labelSmall.copy(color = TextGray),
                textAlign = TextAlign.End,
            )
        }
        if (isImporting) {
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = ElectricBlue,
                trackColor = StrokeSubtle,
            )
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = importStatus ?: "Reading…",
                    style = MaterialTheme.typography.labelSmall.copy(color = TextGray),
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onCancelImport) {
                    Text("Cancel", color = TextGray, style = MaterialTheme.typography.labelMedium)
                }
            }
        } else {
            Spacer(Modifier.height(6.dp))
            Text(
                "Pick one or more screenshots, photos or PDFs — chord text is read on-device.",
                style = MaterialTheme.typography.labelSmall.copy(color = TextGray),
            )
        }
    }
}

@Composable
private fun TransposePanel(
    offset: Int,
    notation: Notation,
    sourceKey: String,
    targetKey: String,
    availableKeys: List<String>,
    capoFret: Int?,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
    onNotationChange: (Notation) -> Unit,
    onTargetKeyChange: (String) -> Unit,
    isKeyPickerEnabled: Boolean,
) {
    var showKeyPicker by remember { mutableStateOf(false) }

    StudioPanel(accent = BrassGold) {
        Text(
            "Key",
            style = MaterialTheme.typography.titleMedium.copy(color = TextWhite, fontWeight = FontWeight.Bold),
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            KeyBadge(label = "FROM", key = sourceKey, accent = TextGray)
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = TextGray,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
            KeyBadge(
                label = "TO",
                key = targetKey,
                accent = BrassGold,
                modifier = Modifier,
                onClick = if (isKeyPickerEnabled) ({ showKeyPicker = true }) else null,
            )
        }
        if (offset != 0) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (offset > 0) "Up $offset semitone${if (offset == 1) "" else "s"}"
                else "Down ${-offset} semitone${if (offset == -1) "" else "s"}",
                style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            StepButton(icon = Icons.Default.Remove, onClick = onDecrement, enabled = offset > -6)
            Text(
                text = if (offset >= 0) "+$offset" else "$offset",
                style = MaterialTheme.typography.displaySmall.copy(color = BrassGold, fontWeight = FontWeight.ExtraBold),
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .width(96.dp),
                textAlign = TextAlign.Center,
            )
            StepButton(icon = Icons.Default.Add, onClick = onIncrement, enabled = offset < 6)
        }
        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StudioPillButton("Reset", onClick = onReset, accent = ElectricBlue)
            StudioChip(selected = notation == Notation.SHARP, onClick = { onNotationChange(Notation.SHARP) }, label = "Sharp", accent = BrassGold)
            StudioChip(selected = notation == Notation.FLAT, onClick = { onNotationChange(Notation.FLAT) }, label = "Flat", accent = BrassGold)
            StudioChip(selected = notation == Notation.SMART, onClick = { onNotationChange(Notation.SMART) }, label = "Smart", accent = BrassGold)
        }
        capoFret?.let {
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = StudioSmallShape,
                color = BrassGold.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.35f)),
            ) {
                Text(
                    text = "Capo on fret $it — or play these shapes $it semitone${if (it == 1) "" else "s"} lower.",
                    style = MaterialTheme.typography.bodySmall.copy(color = BrassGold),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }

    if (showKeyPicker) {
        KeyPickerDialog(
            keys = availableKeys,
            selected = targetKey,
            onSelect = {
                onTargetKeyChange(it)
                showKeyPicker = false
            },
            onDismiss = { showKeyPicker = false },
        )
    }
}

@Composable
private fun KeyBadge(
    label: String,
    key: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val content: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall.copy(color = TextGray),
            )
            Text(
                key,
                style = MaterialTheme.typography.headlineMedium.copy(color = accent, fontWeight = FontWeight.ExtraBold),
            )
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = StudioSmallShape,
            color = RaisedSurface.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { content() }
        }
    } else {
        Column(
            modifier = modifier.padding(horizontal = 22.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) { content() }
    }
}

@Composable
private fun KeyPickerDialog(
    keys: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        shape = StudioShape,
        tonalElevation = 0.dp,
        title = { Text("Target key") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                keys.chunked(4).forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowKeys.forEach { key ->
                            val isSelected = key == selected
                            Surface(
                                onClick = { onSelect(key) },
                                modifier = Modifier.weight(1f),
                                shape = StudioSmallShape,
                                color = if (isSelected) BrassGold.copy(alpha = 0.18f) else RaisedSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) BrassGold.copy(alpha = 0.6f) else StrokeSubtle,
                                ),
                            ) {
                                Text(
                                    text = key,
                                    color = if (isSelected) BrassGold else TextWhite,
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun StepButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = StudioSmallShape,
        color = if (enabled) RaisedSurface else RaisedSurface.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, if (enabled) StrokeSubtle else StrokeSubtle.copy(alpha = 0.4f)),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (enabled) TextWhite else TextGray.copy(alpha = 0.4f),
            modifier = Modifier.padding(14.dp),
        )
    }
}

@Composable
private fun OutputPanel(
    outputText: String,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    StudioPanel(accent = BrassGold) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Transposed chart",
                style = MaterialTheme.typography.titleMedium.copy(color = TextWhite, fontWeight = FontWeight.Bold),
            )
            Row {
                IconButton(onClick = onCopy, enabled = outputText.isNotBlank()) {
                    Icon(
                        Icons.Default.ContentCopy,
                        contentDescription = "Copy chart",
                        tint = if (outputText.isNotBlank()) TextGray else TextGray.copy(alpha = 0.35f),
                    )
                }
                IconButton(onClick = onShare, enabled = outputText.isNotBlank()) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = "Share chart",
                        tint = if (outputText.isNotBlank()) BrassGold else BrassGold.copy(alpha = 0.35f),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (outputText.isBlank()) {
            Text(
                "Your transposed chart will appear here.",
                style = MaterialTheme.typography.bodyMedium.copy(color = TextGray),
            )
        } else {
            Surface(
                shape = StudioSmallShape,
                color = CardSurface.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, StrokeSubtle),
            ) {
                Text(
                    text = outputText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        color = TextWhite,
                    ),
                    modifier = Modifier.padding(14.dp),
                )
            }
        }
    }
}

@Composable
private fun SaveSongDialog(
    initialTitle: String,
    isUpdate: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var title by remember(initialTitle, isUpdate) { mutableStateOf(initialTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        shape = StudioShape,
        tonalElevation = 0.dp,
        title = { Text(if (isUpdate) "Update song" else "Save song") },
        text = {
            StudioTextField(
                value = title,
                onValueChange = { title = it },
                label = "Song title",
                placeholder = "e.g. Twinkle Twinkle",
                accent = BrassGold,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(title) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = BrassGold),
            ) { Text(if (isUpdate) "Update" else "Save", color = com.fretmaster.ui.theme.DeepBlack) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibrarySheet(
    songs: List<Song>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onLoad: (Song) -> Unit,
    onRename: (Song, String) -> Unit,
    onDelete: (Song) -> Unit,
    onDismiss: () -> Unit,
    onOpenSongbook: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
    var renamingSong by remember { mutableStateOf<Song?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardSurface,
        shape = StudioShape,
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp)) {
            Text(
                "Saved songs",
                style = MaterialTheme.typography.headlineSmall.copy(color = TextWhite, fontWeight = FontWeight.Bold),
            )
            Spacer(Modifier.height(12.dp))
            StudioTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = "Search saved songs",
                accent = BrassGold,
                singleLine = true,
            )
            Spacer(Modifier.height(10.dp))
            StudioPillButton(
                text = "Songbook & setlists",
                onClick = onOpenSongbook,
                accent = ElectricBlue,
                icon = Icons.Default.LibraryMusic,
            )
            Spacer(Modifier.height(12.dp))
            if (songs.isEmpty()) {
                Text(
                    text = if (searchQuery.isBlank()) "No saved songs yet. Save a chart to build your library."
                    else "No songs match \"$searchQuery\".",
                    color = TextGray,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 18.dp),
                )
                Spacer(Modifier.height(28.dp))
            } else {
                LazyColumn(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(songs, key = { it.id }) { song ->
                        Surface(
                            onClick = { onLoad(song) },
                            shape = StudioSmallShape,
                            color = RaisedSurface,
                            border = BorderStroke(1.dp, StrokeSubtle),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, top = 10.dp, end = 6.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        song.title,
                                        style = MaterialTheme.typography.titleMedium.copy(color = TextWhite),
                                    )
                                    Text(
                                        dateFormat.format(Date(song.created_at)),
                                        style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                                    )
                                }
                                IconButton(onClick = { renamingSong = song }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Rename", tint = TextGray, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { onDelete(song) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = NeonPink, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    renamingSong?.let { song ->
        var newTitle by remember(song.id) { mutableStateOf(song.title) }
        AlertDialog(
            onDismissRequest = { renamingSong = null },
            containerColor = CardSurface,
            shape = StudioShape,
            tonalElevation = 0.dp,
            title = { Text("Rename song") },
            text = {
                StudioTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    label = "Song title",
                    accent = BrassGold,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRename(song, newTitle)
                        renamingSong = null
                    },
                    enabled = newTitle.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = BrassGold),
                ) { Text("Rename", color = com.fretmaster.ui.theme.DeepBlack) }
            },
            dismissButton = { TextButton(onClick = { renamingSong = null }) { Text("Cancel") } },
        )
    }
}
