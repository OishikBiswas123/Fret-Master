package com.fretmaster.ui.learner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fretmaster.FretMasterApp
import com.fretmaster.components.ChordDiagram
import com.fretmaster.components.NeonDragHandle
import com.fretmaster.components.SegmentedTabs
import com.fretmaster.components.StudioChip
import com.fretmaster.components.StudioHeroPanel
import com.fretmaster.components.StudioPanel
import com.fretmaster.components.StudioScreen
import com.fretmaster.components.StudioShape
import com.fretmaster.components.StudioSmallShape
import com.fretmaster.components.StudioTextField
import com.fretmaster.data.model.ChordInstrument
import com.fretmaster.data.model.ChordShape
import com.fretmaster.ui.theme.NeonPink
import com.fretmaster.ui.theme.CardSurface
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.RaisedSurface
import com.fretmaster.ui.theme.StrokeSubtle
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite

@Composable
fun LearnerScreen(
    onBack: () -> Unit,
    viewModel: LearnerViewModel = viewModel(
        factory = LearnerViewModel.Factory(LocalContext.current.applicationContext as FretMasterApp),
    ),
) {
    val state by viewModel.state.collectAsState()
    val app = LocalContext.current.applicationContext as FretMasterApp
    val settings by app.settingsStore.settings.collectAsState()
    val leftHanded = settings.leftHanded
    val backAction = {
        if (state.viewMode == LearnerViewMode.PRACTICE) viewModel.backToBrowse() else onBack()
    }

    StudioScreen(
        title = "Chord Lessons",
        subtitle = "Shapes, voicings, sound",
        accent = NeonPink,
        onBack = backAction,
    ) { padding ->
        when (state.viewMode) {
            LearnerViewMode.BROWSE -> BrowseContent(
                state = state,
                filteredChords = viewModel.filteredChords,
                onSelectInstrument = viewModel::setInstrument,
                onQueryChange = viewModel::setQuery,
                onToggleFavouritesOnly = viewModel::toggleFavouritesOnly,
                onSelectCategory = viewModel::selectCategory,
                onSelectChord = viewModel::selectChord,
                onToggleFavourite = viewModel::toggleFavourite,
                leftHanded = leftHanded,
                modifier = Modifier.padding(padding),
            )
            LearnerViewMode.PRACTICE -> PracticeContent(
                chord = viewModel.currentChord,
                isFavourite = viewModel.currentChord?.let { state.isFavourite(it.name) } == true,
                currentIndex = state.currentChordIndex,
                totalChords = viewModel.filteredChords.size,
                isPlaying = state.isPlaying,
                onPlay = viewModel::playCurrentChord,
                onNext = viewModel::nextChord,
                onPrevious = viewModel::previousChord,
                onToggleFavourite = { viewModel.currentChord?.let { viewModel.toggleFavourite(it.name) } },
                leftHanded = leftHanded,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun BrowseContent(
    state: LearnerState,
    filteredChords: List<ChordShape>,
    onSelectInstrument: (ChordInstrument) -> Unit,
    onQueryChange: (String) -> Unit,
    onToggleFavouritesOnly: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onSelectChord: (Int) -> Unit,
    onToggleFavourite: (String) -> Unit,
    leftHanded: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var showCategories by remember { mutableStateOf(false) }
    val countLabel = if (state.favouritesOnly) {
        "${filteredChords.size} favourite${if (filteredChords.size == 1) "" else "s"}"
    } else {
        "${filteredChords.size} chord${if (filteredChords.size == 1) "" else "s"}"
    }
    val gridState = rememberLazyGridState()
    // A new filter or instrument is a new set: start it from the top.
    LaunchedEffect(state.instrument, state.selectedCategory, state.query, state.favouritesOnly) {
        gridState.scrollToItem(0)
    }
    // The filter row stays pinned under the app bar; everything below it
    // travels with the grid so the chord list gets the rest of the screen.
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StudioChip(
                    selected = state.favouritesOnly,
                    onClick = onToggleFavouritesOnly,
                    label = "★ Favourites (${state.favouriteCount})",
                    accent = NeonPink,
                )
                StudioChip(
                    selected = state.selectedCategory == "All" && !state.favouritesOnly,
                    onClick = { onSelectCategory("All") },
                    label = "All",
                    accent = NeonPink,
                )
                StudioChip(
                    selected = state.selectedCategory != "All" && !state.favouritesOnly,
                    onClick = { showCategories = true },
                    label = if (state.selectedCategory == "All") "Category ▾" else "${state.selectedCategory} ▾",
                    accent = NeonPink,
                )
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = gridState,
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    StudioHeroPanel(
                        "Chord library",
                        "Browse guitar and ukulele shapes, study fingerings, and hear each voicing.",
                        Icons.Default.LibraryMusic,
                        NeonPink,
                    )
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SegmentedTabs(
                        items = ChordInstrument.entries.map { it.title },
                        selectedIndex = state.instrument.ordinal,
                        accent = NeonPink,
                        onSelect = { index -> onSelectInstrument(ChordInstrument.entries[index]) },
                    )
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    StudioTextField(
                        value = state.query,
                        onValueChange = onQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = "Search chords, e.g. Cadd9 or Am7",
                        accent = NeonPink,
                        singleLine = true,
                    )
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        countLabel,
                        style = MaterialTheme.typography.labelMedium.copy(color = TextGray),
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
                if (filteredChords.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        StudioPanel(accent = NeonPink) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = NeonPink,
                                modifier = Modifier.align(Alignment.CenterHorizontally).size(34.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                if (state.favouritesOnly && state.favouriteCount == 0) "No favourites yet" else "No chords match",
                                style = MaterialTheme.typography.titleMedium.copy(color = TextWhite, fontWeight = FontWeight.Bold),
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            )
                            Text(
                                if (state.favouritesOnly && state.favouriteCount == 0) {
                                    "Tap the star on any chord to keep it close at hand."
                                } else {
                                    "Try a different spelling, like \"F#m\" or \"Cmaj7\"."
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(color = TextGray),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            )
                        }
                    }
                } else {
                    itemsIndexed(filteredChords) { index, chord ->
                        ChordCard(
                            chord = chord,
                            isFavourite = state.isFavourite(chord.name),
                            leftHanded = leftHanded,
                            onClick = { onSelectChord(index) },
                            onToggleFavourite = { onToggleFavourite(chord.name) },
                        )
                    }
                }
            }
        }
        if (showCategories) {
            ModalBottomSheet(
                onDismissRequest = { showCategories = false },
                containerColor = CardSurface,
                dragHandle = { NeonDragHandle() },
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp).padding(bottom = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        "Chord category",
                        style = MaterialTheme.typography.titleMedium.copy(color = TextWhite, fontWeight = FontWeight.Bold),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StudioChip(
                            selected = state.selectedCategory == "All",
                            onClick = {
                                onSelectCategory("All")
                                showCategories = false
                            },
                            label = "All",
                            accent = NeonPink,
                        )
                        state.categories.forEach { cat ->
                            StudioChip(
                                selected = state.selectedCategory == cat.name,
                                onClick = {
                                    onSelectCategory(cat.name)
                                    showCategories = false
                                },
                                label = cat.name,
                                accent = NeonPink,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChordCard(
    chord: ChordShape,
    isFavourite: Boolean,
    onClick: () -> Unit,
    onToggleFavourite: () -> Unit,
    leftHanded: Boolean = false,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = StudioShape,
        color = CardSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, StrokeSubtle),
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box {
                Surface(shape = StudioSmallShape, color = RaisedSurface.copy(alpha = 0.72f), border = BorderStroke(1.dp, StrokeSubtle)) {
                    ChordDiagram(
                        chord = chord,
                        leftHanded = leftHanded,
                        modifier = Modifier.padding(8.dp).width(132.dp).height(150.dp),
                    )
                }
                IconButton(
                    onClick = onToggleFavourite,
                    modifier = Modifier.align(Alignment.TopEnd).size(34.dp),
                ) {
                    Icon(
                        imageVector = if (isFavourite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = if (isFavourite) "Remove ${chord.name} from favourites" else "Add ${chord.name} to favourites",
                        tint = if (isFavourite) NeonPink else TextGray,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(chord.name, style = MaterialTheme.typography.titleLarge.copy(color = TextWhite, fontWeight = FontWeight.ExtraBold))
            Text(
                chord.description,
                style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PracticeContent(
    chord: ChordShape?,
    isFavourite: Boolean,
    currentIndex: Int,
    totalChords: Int,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleFavourite: () -> Unit,
    leftHanded: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        StudioHeroPanel(
            "Practice mode",
            "Move through the set and train your ear with each chord.",
            Icons.Default.LibraryMusic,
            NeonPink,
        )
        chord?.let { c ->
            StudioPanel(accent = NeonPink) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        "${currentIndex + 1} / $totalChords",
                        style = MaterialTheme.typography.labelLarge.copy(color = NeonPink),
                    )
                    IconButton(onClick = onToggleFavourite) {
                        Icon(
                            imageVector = if (isFavourite) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = if (isFavourite) "Remove from favourites" else "Add to favourites",
                            tint = if (isFavourite) NeonPink else TextGray,
                        )
                    }
                }
                Surface(
                    shape = StudioShape,
                    color = RaisedSurface,
                    border = BorderStroke(1.dp, StrokeSubtle),
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    ChordDiagram(
                        chord = c,
                        leftHanded = leftHanded,
                        modifier = Modifier.padding(14.dp).width(230.dp).height(250.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    c.name,
                    style = MaterialTheme.typography.displayMedium.copy(color = TextWhite, fontWeight = FontWeight.ExtraBold),
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Text(
                    c.description,
                    style = MaterialTheme.typography.bodyLarge.copy(color = TextGray),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    IconButton(onClick = onPrevious, enabled = currentIndex > 0) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = TextWhite)
                    }
                    Button(
                        onClick = onPlay,
                        shape = StudioSmallShape,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPink),
                    ) {
                        Icon(
                            if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color(0xFF171207),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isPlaying) "Stop" else "Hear chord",
                            color = Color(0xFF171207),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    IconButton(onClick = onNext, enabled = currentIndex < totalChords - 1) {
                        Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = TextWhite)
                    }
                }
            }
        } ?: StudioPanel(accent = NeonPink) {
            Text(
                "Nothing selected. Go back and pick a chord.",
                style = MaterialTheme.typography.bodyLarge.copy(color = TextGray),
            )
        }
        Spacer(Modifier.height(18.dp))
    }
}
