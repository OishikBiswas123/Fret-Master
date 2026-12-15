package com.fretmaster.ui.songbook

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fretmaster.FretMasterApp
import com.fretmaster.components.SegmentedTabs
import com.fretmaster.components.StudioHeroPanel
import com.fretmaster.components.StudioIconButton
import com.fretmaster.components.StudioPanel
import com.fretmaster.components.StudioPillButton
import com.fretmaster.components.StudioScreen
import com.fretmaster.components.StudioSmallShape
import com.fretmaster.components.StudioTextField
import com.fretmaster.data.db.Song
import com.fretmaster.data.repository.Setlist
import com.fretmaster.music.isChordLine
import com.fretmaster.music.isChordToken
import com.fretmaster.music.parseChord
import com.fretmaster.ui.theme.CardSurface
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.NeonCoral
import com.fretmaster.ui.theme.NeonCyan
import com.fretmaster.ui.theme.NeonMint
import com.fretmaster.ui.theme.NeonPink
import com.fretmaster.ui.theme.NeonViolet
import com.fretmaster.ui.theme.RaisedSurface
import com.fretmaster.ui.theme.StrokeSubtle
import com.fretmaster.ui.theme.TextDimGray
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SongbookScreen(
    onBack: () -> Unit,
    onOpenSong: (Long) -> Unit,
    onOpenTransposer: () -> Unit,
    viewModel: SongbookViewModel = viewModel(
        factory = SongbookViewModel.Factory(
            LocalContext.current.applicationContext as FretMasterApp,
        ),
    ),
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    var setlistToDelete by remember { mutableStateOf<Setlist?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.notice) {
        val notice = state.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(notice)
        viewModel.clearNotice(notice)
    }

    StudioScreen(
        title = "Songbook",
        subtitle = "Charts and setlists",
        accent = ElectricBlue,
        onBack = onBack,
        snackbarHostState = snackbarHostState,
        actions = {
            if (state.tab == 1 && state.selectedSetlist == null) {
                StudioIconButton(
                    icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                    contentDescription = "New setlist",
                    accent = ElectricBlue,
                    onClick = viewModel::showCreateSetlist,
                )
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
                title = "Ready for the next session",
                subtitle = "Open a saved chart, or line songs up in the order you will play them.",
                icon = Icons.Default.LibraryMusic,
                accent = ElectricBlue,
            )

            SegmentedTabs(
                items = listOf("Songs", "Setlists"),
                selectedIndex = state.tab,
                accent = ElectricBlue,
                onSelect = viewModel::selectTab,
            )

            if (state.tab == 0) {
                SongsTab(
                    state = state,
                    onQueryChange = viewModel::setQuery,
                    onOpenSong = onOpenSong,
                    onAddToSetlist = viewModel::requestAddToSetlist,
                    onOpenTransposer = onOpenTransposer,
                )
            } else {
                SetlistsTab(
                    state = state,
                    onOpenSetlist = viewModel::openSetlist,
                    onCloseSetlist = viewModel::closeSetlist,
                    onCreateSetlist = viewModel::showCreateSetlist,
                    onOpenSong = onOpenSong,
                    onShowSongPicker = viewModel::showSongPicker,
                    onMoveSong = viewModel::moveSong,
                    onRemoveSong = viewModel::removeSong,
                    onDeleteSetlist = { setlistToDelete = it },
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (state.showCreateSetlist) {
        var name by remember(state.showCreateSetlist) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = viewModel::hideCreateSetlist,
            containerColor = CardSurface,
            title = {
                Text(
                    text = if (state.songPendingAdd != null) "New setlist for this song" else "New setlist",
                    color = TextWhite,
                )
            },
            text = {
                Column {
                    Text(
                        text = "Give it a name you will recognise on the way to practice.",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                    )
                    Spacer(Modifier.height(12.dp))
                    StudioTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = "e.g. Friday gig",
                        accent = ElectricBlue,
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = { viewModel.createSetlist(name) },
                ) {
                    Text("Create", color = ElectricBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::hideCreateSetlist) {
                    Text("Cancel", color = TextGray)
                }
            },
        )
    }

    val pendingSong = state.songPendingAdd
    if (state.showSetlistChooser && pendingSong != null) {
        AlertDialog(
            onDismissRequest = viewModel::hideSetlistChooser,
            containerColor = CardSurface,
            title = { Text("Add to setlist", color = TextWhite) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = "\"${pendingSong.title}\"",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                    )
                    Spacer(Modifier.height(10.dp))
                    if (state.setlists.isEmpty()) {
                        Text(
                            text = "You have no setlists yet. Create one and this song will be added to it.",
                            style = MaterialTheme.typography.bodyMedium.copy(color = TextGray),
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.setlists.forEach { setlist ->
                                Surface(
                                    onClick = { viewModel.chooseSetlist(setlist.id) },
                                    shape = StudioSmallShape,
                                    color = RaisedSurface,
                                    border = BorderStroke(1.dp, StrokeSubtle),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = setlist.name,
                                                style = MaterialTheme.typography.titleSmall.copy(color = TextWhite),
                                            )
                                            Text(
                                                text = songCountLabel(setlist),
                                                style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                                            )
                                        }
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = null,
                                            tint = NeonCyan,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.showCreateSetlistFor(pendingSong) }) {
                    Text("New setlist", color = ElectricBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::hideSetlistChooser) {
                    Text("Close", color = TextGray)
                }
            },
        )
    }

    if (state.showSongPicker) {
        val selected = state.selectedSetlist
        val available = state.songs.filter { song -> selected?.songIds?.contains(song.id) != true }
        AlertDialog(
            onDismissRequest = viewModel::hideSongPicker,
            containerColor = CardSurface,
            title = { Text("Add a song", color = TextWhite) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 340.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    if (available.isEmpty()) {
                        Text(
                            text = "Every saved song is already in this setlist.",
                            style = MaterialTheme.typography.bodyMedium.copy(color = TextGray),
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            available.forEach { song ->
                                Surface(
                                    onClick = { viewModel.addSongToSelectedSetlist(song) },
                                    shape = StudioSmallShape,
                                    color = RaisedSurface,
                                    border = BorderStroke(1.dp, StrokeSubtle),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = song.title,
                                                style = MaterialTheme.typography.titleSmall.copy(color = TextWhite),
                                            )
                                            Text(
                                                text = songSubtitle(song),
                                                style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                                            )
                                        }
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = null,
                                            tint = NeonMint,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::hideSongPicker) {
                    Text("Done", color = NeonMint, fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    setlistToDelete?.let { setlist ->
        AlertDialog(
            onDismissRequest = { setlistToDelete = null },
            containerColor = CardSurface,
            title = { Text("Delete this setlist?", color = TextWhite) },
            text = {
                Text(
                    text = "\"${setlist.name}\" will be removed. The songs themselves stay in your library.",
                    color = TextGray,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteSetlist(setlist.id)
                        setlistToDelete = null
                    }
                ) {
                    Text("Delete", color = NeonPink, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { setlistToDelete = null }) {
                    Text("Keep", color = TextGray)
                }
            },
        )
    }
}

@Composable
private fun SongsTab(
    state: SongbookState,
    onQueryChange: (String) -> Unit,
    onOpenSong: (Long) -> Unit,
    onAddToSetlist: (Song) -> Unit,
    onOpenTransposer: () -> Unit,
) {
    StudioPanel(accent = ElectricBlue) {
        StudioTextField(
            value = state.query,
            onValueChange = onQueryChange,
            placeholder = "Search saved songs",
            accent = ElectricBlue,
            singleLine = true,
        )
        Spacer(Modifier.height(12.dp))

        if (state.songs.isEmpty()) {
            Text(
                text = "No saved charts yet",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = TextWhite,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Paste chords into the Transposer and press Save. They will show up here.",
                style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
            )
            Spacer(Modifier.height(12.dp))
            StudioPillButton(
                text = "Open the Transposer",
                onClick = onOpenTransposer,
                accent = ElectricBlue,
                icon = Icons.Default.MusicNote,
            )
        } else if (state.filteredSongs.isEmpty()) {
            Text(
                text = "No songs match \"${state.query}\".",
                style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.filteredSongs.forEach { song ->
                    SongRow(
                        song = song,
                        onOpen = { onOpenSong(song.id) },
                        onAddToSetlist = { onAddToSetlist(song) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SongRow(
    song: Song,
    onOpen: () -> Unit,
    onAddToSetlist: () -> Unit,
) {
    Surface(
        onClick = onOpen,
        shape = StudioSmallShape,
        color = RaisedSurface.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, StrokeSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, top = 8.dp, end = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ElectricBlue.copy(alpha = 0.14f))
                    .border(1.dp, ElectricBlue.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = ElectricBlue,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 11.dp),
            ) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                Text(
                    text = songSubtitle(song),
                    style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                    maxLines = 1,
                )
            }
            IconButton(onClick = onAddToSetlist) {
                Icon(
                    Icons.AutoMirrored.Filled.PlaylistAdd,
                    contentDescription = "Add to setlist",
                    tint = NeonCyan,
                    modifier = Modifier.size(20.dp),
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = TextDimGray,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SetlistsTab(
    state: SongbookState,
    onOpenSetlist: (Long) -> Unit,
    onCloseSetlist: () -> Unit,
    onCreateSetlist: () -> Unit,
    onOpenSong: (Long) -> Unit,
    onShowSongPicker: () -> Unit,
    onMoveSong: (Long, Int, Int) -> Unit,
    onRemoveSong: (Long, Long) -> Unit,
    onDeleteSetlist: (Setlist) -> Unit,
) {
    val selected = state.selectedSetlist
    if (selected == null) {
        StudioPanel(accent = NeonViolet) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "SETLISTS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = NeonViolet,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = state.setlists.size.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.labelSmall.copy(color = TextDimGray),
                )
            }
            Spacer(Modifier.height(8.dp))
            if (state.setlists.isEmpty()) {
                Text(
                    text = "No setlists yet. Build one for a gig, a lesson, or a practice block.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                )
                Spacer(Modifier.height(12.dp))
                StudioPillButton(
                    text = "New setlist",
                    onClick = onCreateSetlist,
                    accent = NeonViolet,
                    icon = Icons.Default.Add,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.setlists.forEach { setlist ->
                        SetlistCard(
                            setlist = setlist,
                            songs = state.songs,
                            onOpen = { onOpenSetlist(setlist.id) },
                        )
                    }
                }
            }
        }
    } else {
        StudioPanel(accent = NeonMint) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onCloseSetlist) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to setlists",
                        tint = TextWhite,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selected.name,
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = TextWhite,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Text(
                        text = "Tap a song to open it in the Transposer",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                    )
                }
                IconButton(onClick = { onDeleteSetlist(selected) }) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete setlist",
                        tint = NeonPink,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            if (selected.songIds.isEmpty()) {
                Text(
                    text = "This setlist is empty.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                )
                Spacer(Modifier.height(10.dp))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    selected.songIds.forEachIndexed { index, songId ->
                        val song = state.songs.firstOrNull { it.id == songId }
                        if (song == null) {
                            MissingSongRow(
                                position = index + 1,
                                onRemove = { onRemoveSong(selected.id, songId) },
                            )
                        } else {
                            SetlistSongRow(
                                position = index + 1,
                                song = song,
                                canMoveUp = index > 0,
                                canMoveDown = index < selected.songIds.lastIndex,
                                onOpen = { onOpenSong(song.id) },
                                onMoveUp = { onMoveSong(selected.id, index, -1) },
                                onMoveDown = { onMoveSong(selected.id, index, 1) },
                                onRemove = { onRemoveSong(selected.id, songId) },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            StudioPillButton(
                text = "Add a song",
                onClick = onShowSongPicker,
                accent = NeonMint,
                icon = Icons.Default.Add,
            )
        }
    }
}

@Composable
private fun SetlistCard(
    setlist: Setlist,
    songs: List<Song>,
    onOpen: () -> Unit,
) {
    Surface(
        onClick = onOpen,
        shape = StudioSmallShape,
        color = RaisedSurface.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, StrokeSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NeonViolet.copy(alpha = 0.14f))
                    .border(1.dp, NeonViolet.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.PlaylistAdd,
                    contentDescription = null,
                    tint = NeonViolet,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
            ) {
                Text(
                    text = setlist.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Text(
                    text = songCountLabel(setlist, songs),
                    style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = TextDimGray,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SetlistSongRow(
    position: Int,
    song: Song,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpen: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        onClick = onOpen,
        shape = StudioSmallShape,
        color = RaisedSurface.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, StrokeSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, top = 6.dp, end = 2.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = position.toString().padStart(2, '0'),
                style = MaterialTheme.typography.labelMedium.copy(
                    color = NeonMint,
                    fontWeight = FontWeight.Bold,
                ),
                modifier = Modifier.width(24.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                Text(
                    text = songSubtitle(song),
                    style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                    maxLines = 1,
                )
            }
            IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(34.dp)) {
                Icon(
                    Icons.Default.KeyboardArrowUp,
                    contentDescription = "Move up",
                    tint = if (canMoveUp) TextGray else StrokeSubtle,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(34.dp)) {
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    contentDescription = "Move down",
                    tint = if (canMoveDown) TextGray else StrokeSubtle,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(34.dp)) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Remove from setlist",
                    tint = TextDimGray,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun MissingSongRow(position: Int, onRemove: () -> Unit) {
    Surface(
        shape = StudioSmallShape,
        color = CardSurface.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, NeonCoral.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, top = 6.dp, end = 2.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = position.toString().padStart(2, '0'),
                style = MaterialTheme.typography.labelMedium.copy(
                    color = NeonCoral,
                    fontWeight = FontWeight.Bold,
                ),
                modifier = Modifier.width(24.dp),
            )
            Icon(
                Icons.Default.Warning,
                contentDescription = null,
                tint = NeonCoral,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "Song no longer in your library",
                style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
            )
            IconButton(onClick = onRemove, modifier = Modifier.size(34.dp)) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Remove missing song",
                    tint = TextDimGray,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

private fun songSubtitle(song: Song): String {
    val key = chartKey(song.content)
    val date = SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(song.created_at))
    return if (key != null) "Key $key · saved $date" else "Saved $date"
}

private fun chartKey(content: String): String? = content.lineSequence()
    .firstOrNull { isChordLine(it) }
    ?.split(Regex("""\s+"""))
    ?.firstOrNull { isChordToken(it) }
    ?.let { parseChord(it)?.root }

private fun songCountLabel(setlist: Setlist, songs: List<Song> = emptyList()): String {
    val count = setlist.songIds.size
    if (songs.isEmpty()) return if (count == 1) "1 song" else "$count songs"
    val missing = setlist.songIds.count { id -> songs.none { it.id == id } }
    val base = if (count == 1) "1 song" else "$count songs"
    return if (missing > 0) "$base · $missing missing" else base
}
