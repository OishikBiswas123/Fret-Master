package com.fretmaster.ui.learner

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fretmaster.components.ChordDiagram

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearnerScreen(
    onBack: () -> Unit,
    viewModel: LearnerViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Chord Lessons") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (state.viewMode == LearnerViewMode.PRACTICE) viewModel.backToBrowse()
                        else onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    ) { padding ->
        when (state.viewMode) {
            LearnerViewMode.BROWSE -> BrowseContent(
                state = state,
                filteredChords = viewModel.filteredChords,
                onSelectCategory = viewModel::selectCategory,
                onSelectChord = viewModel::selectChord,
                modifier = Modifier.padding(padding),
            )
            LearnerViewMode.PRACTICE -> PracticeContent(
                chord = viewModel.currentChord,
                currentIndex = state.currentChordIndex,
                totalChords = viewModel.filteredChords.size,
                isPlaying = state.isPlaying,
                onPlay = viewModel::playCurrentChord,
                onNext = viewModel::nextChord,
                onPrevious = viewModel::previousChord,
                onBack = viewModel::backToBrowse,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun BrowseContent(
    state: LearnerState,
    filteredChords: List<com.fretmaster.data.model.ChordShape>,
    onSelectCategory: (String) -> Unit,
    onSelectChord: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 8.dp),
        ) {
            item {
                FilterChip(
                    selected = state.selectedCategory == "All",
                    onClick = { onSelectCategory("All") },
                    label = { Text("All") },
                )
            }
            items(state.categories) { cat ->
                FilterChip(
                    selected = state.selectedCategory == cat.name,
                    onClick = { onSelectCategory(cat.name) },
                    label = { Text(cat.name) },
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(filteredChords) { index, chord ->
                ChordCard(
                    chord = chord,
                    onClick = { onSelectChord(index) },
                )
            }
        }
    }
}

@Composable
private fun ChordCard(
    chord: com.fretmaster.data.model.ChordShape,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ChordDiagram(chord = chord)
            Spacer(Modifier.height(4.dp))
            Text(
                text = chord.name,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = chord.description,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PracticeContent(
    chord: com.fretmaster.data.model.ChordShape?,
    currentIndex: Int,
    totalChords: Int,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "${currentIndex + 1} / $totalChords",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
        )

        Spacer(Modifier.height(16.dp))

        chord?.let { c ->
            ChordDiagram(
                chord = c,
                modifier = Modifier
                    .width(240.dp)
                    .height(260.dp),
            )

            Spacer(Modifier.height(16.dp))

            Text(
                text = c.name,
                style = MaterialTheme.typography.displayMedium,
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = c.description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onPrevious, enabled = currentIndex > 0) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Previous")
                }

                Button(
                    onClick = onPlay,
                    enabled = !isPlaying,
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isPlaying) "Playing..." else "Hear Chord")
                }

                IconButton(onClick = onNext, enabled = currentIndex < totalChords - 1) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Next")
                }
            }
        }
    }
}
