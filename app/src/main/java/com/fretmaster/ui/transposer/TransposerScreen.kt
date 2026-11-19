package com.fretmaster.ui.transposer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fretmaster.FretMasterApp
import com.fretmaster.components.StudioHeroPanel
import com.fretmaster.components.StudioPanel
import com.fretmaster.components.StudioPillButton
import com.fretmaster.components.StudioScreen
import com.fretmaster.components.StudioShape
import com.fretmaster.components.StudioSmallShape
import com.fretmaster.data.db.Song
import com.fretmaster.music.Notation
import com.fretmaster.ui.theme.BrassGold
import com.fretmaster.ui.theme.CardSurface
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.RaisedSurface
import com.fretmaster.ui.theme.StrokeSubtle
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TransposerScreen(
    onBack: () -> Unit,
    viewModel: TransposerViewModel = viewModel(
        factory = TransposerViewModel.Factory(LocalContext.current.applicationContext as FretMasterApp),
    ),
) {
    val state by viewModel.state.collectAsState()

    StudioScreen(
        title = "Transposer",
        subtitle = "Move a song into the perfect key",
        accent = BrassGold,
        onBack = onBack,
        actions = {
            IconButton(onClick = { viewModel.showSaveDialog() }) {
                Icon(Icons.Default.Save, contentDescription = "Save", tint = BrassGold)
            }
            IconButton(onClick = { viewModel.showLibrary() }) {
                Icon(Icons.Default.BookmarkBorder, contentDescription = "Library", tint = TextWhite)
            }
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
                title = "Chord workspace",
                subtitle = "Paste lyrics with chords, shift semitones, and keep the chart readable.",
                icon = Icons.Default.LibraryMusic,
                accent = BrassGold,
            )
            InputPanel(text = state.inputText, onTextChange = viewModel::updateInput)
            TransposePanel(
                offset = state.offset,
                notation = state.notation,
                capoFret = viewModel.capoFret,
                onDecrement = viewModel::decrementOffset,
                onIncrement = viewModel::incrementOffset,
                onReset = viewModel::resetOffset,
                onNotationChange = viewModel::setNotation,
            )
            OutputPanel(outputText = viewModel.outputText)
            Spacer(Modifier.height(18.dp))
        }
    }

    if (state.showSaveDialog) SaveSongDialog(onDismiss = viewModel::hideSaveDialog, onSave = viewModel::saveSong)
    if (state.showLibrary) {
        LibrarySheet(
            songs = state.savedSongs,
            onLoad = viewModel::loadSong,
            onDelete = viewModel::deleteSong,
            onDismiss = viewModel::hideLibrary,
        )
    }
}

@Composable
private fun InputPanel(text: String, onTextChange: (String) -> Unit) {
    StudioPanel(accent = ElectricBlue) {
        Text("Source chart", style = MaterialTheme.typography.titleMedium.copy(color = TextWhite, fontWeight = FontWeight.Bold))
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, color = TextWhite),
            placeholder = { Text("G  D  Em  C\nTwinkle twinkle little star...", color = TextGray) },
            shape = StudioSmallShape,
        )
    }
}

@Composable
private fun TransposePanel(
    offset: Int,
    notation: Notation,
    capoFret: Int?,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
    onNotationChange: (Notation) -> Unit,
) {
    StudioPanel(accent = BrassGold) {
        Text("Transpose amount", style = MaterialTheme.typography.titleMedium.copy(color = TextWhite, fontWeight = FontWeight.Bold))
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            StepButton(icon = Icons.Default.Remove, onClick = onDecrement)
            Text(
                text = if (offset >= 0) "+$offset" else "$offset",
                style = MaterialTheme.typography.displayMedium.copy(color = BrassGold, fontWeight = FontWeight.ExtraBold),
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            StepButton(icon = Icons.Default.Add, onClick = onIncrement)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            StudioPillButton("Reset", onClick = onReset, accent = ElectricBlue)
            FilterChip(selected = notation == Notation.SHARP, onClick = { onNotationChange(Notation.SHARP) }, label = { Text("Sharp") })
            FilterChip(selected = notation == Notation.FLAT, onClick = { onNotationChange(Notation.FLAT) }, label = { Text("Flat") })
            FilterChip(selected = notation == Notation.SMART, onClick = { onNotationChange(Notation.SMART) }, label = { Text("Smart") })
        }
        capoFret?.let {
            Spacer(Modifier.height(10.dp))
            Text("Capo on fret $it", style = MaterialTheme.typography.bodyMedium.copy(color = BrassGold))
        }
    }
}

@Composable
private fun StepButton(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = StudioSmallShape,
        color = RaisedSurface,
        border = BorderStroke(1.dp, StrokeSubtle),
    ) {
        Icon(icon, contentDescription = null, tint = TextWhite, modifier = Modifier.padding(14.dp))
    }
}

@Composable
private fun OutputPanel(outputText: String) {
    if (outputText.isBlank()) return
    StudioPanel(accent = BrassGold) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Transposed chart", style = MaterialTheme.typography.titleMedium.copy(color = TextWhite, fontWeight = FontWeight.Bold))
            Row {
                IconButton(onClick = { }) { Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = TextGray) }
                IconButton(onClick = { }) { Icon(Icons.Default.Share, contentDescription = "Share", tint = BrassGold) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Surface(shape = StudioSmallShape, color = CardSurface.copy(alpha = 0.72f), border = BorderStroke(1.dp, StrokeSubtle)) {
            Text(
                text = outputText,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, color = TextWhite),
                modifier = Modifier.padding(14.dp),
            )
        }
    }
}

@Composable
private fun SaveSongDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var title by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Song") },
        text = { OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Song Title") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { Button(onClick = { onSave(title) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibrarySheet(songs: List<Song>, onLoad: (Song) -> Unit, onDelete: (Long) -> Unit, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState()
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = CardSurface, shape = StudioShape) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text("Saved Songs", style = MaterialTheme.typography.headlineMedium.copy(color = TextWhite, fontWeight = FontWeight.Bold))
            Spacer(Modifier.height(12.dp))
            if (songs.isEmpty()) {
                Text("No saved songs yet.", color = TextGray)
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(songs) { song ->
                        Surface(onClick = { onLoad(song) }, shape = StudioSmallShape, color = RaisedSurface, border = BorderStroke(1.dp, StrokeSubtle)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(song.title, style = MaterialTheme.typography.titleMedium.copy(color = TextWhite))
                                    Text(dateFormat.format(Date(song.created_at)), style = MaterialTheme.typography.bodySmall.copy(color = TextGray))
                                }
                                IconButton(onClick = { onDelete(song.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
