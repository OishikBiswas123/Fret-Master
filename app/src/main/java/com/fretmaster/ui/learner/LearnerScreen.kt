package com.fretmaster.ui.learner

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fretmaster.components.ChordDiagram
import com.fretmaster.components.StudioChip
import com.fretmaster.components.StudioHeroPanel
import com.fretmaster.components.StudioPanel
import com.fretmaster.components.StudioScreen
import com.fretmaster.components.StudioShape
import com.fretmaster.components.StudioSmallShape
import com.fretmaster.data.model.ChordShape
import com.fretmaster.ui.theme.BrassGold
import com.fretmaster.ui.theme.CardSurface
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.RaisedSurface
import com.fretmaster.ui.theme.StrokeSubtle
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite

@Composable
fun LearnerScreen(onBack: () -> Unit, viewModel: LearnerViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val backAction = {
        if (state.viewMode == LearnerViewMode.PRACTICE) viewModel.backToBrowse() else onBack()
    }

    StudioScreen(title = "Chord Lessons", subtitle = "Shapes, voicings, sound", accent = BrassGold, onBack = backAction) { padding ->
        when (state.viewMode) {
            LearnerViewMode.BROWSE -> BrowseContent(state, viewModel.filteredChords, viewModel::selectCategory, viewModel::selectChord, Modifier.padding(padding))
            LearnerViewMode.PRACTICE -> PracticeContent(viewModel.currentChord, state.currentChordIndex, viewModel.filteredChords.size, state.isPlaying, viewModel::playCurrentChord, viewModel::nextChord, viewModel::previousChord, viewModel::backToBrowse, Modifier.padding(padding))
        }
    }
}

@Composable
private fun BrowseContent(
    state: LearnerState,
    filteredChords: List<ChordShape>,
    onSelectCategory: (String) -> Unit,
    onSelectChord: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        StudioHeroPanel("Chord library", "Browse familiar shapes, study fingerings, and hear each voicing.", Icons.Default.LibraryMusic, BrassGold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(end = 10.dp)) {
            item { StudioChip(selected = state.selectedCategory == "All", onClick = { onSelectCategory("All") }, label = "All", accent = BrassGold) }
            items(state.categories) { cat ->
                StudioChip(selected = state.selectedCategory == cat.name, onClick = { onSelectCategory(cat.name) }, label = cat.name, accent = BrassGold)
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(filteredChords) { index, chord -> ChordCard(chord = chord, onClick = { onSelectChord(index) }) }
        }
    }
}

@Composable
private fun ChordCard(chord: ChordShape, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = StudioShape, color = CardSurface.copy(alpha = 0.94f), border = BorderStroke(1.dp, StrokeSubtle)) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(shape = StudioSmallShape, color = RaisedSurface.copy(alpha = 0.72f), border = BorderStroke(1.dp, StrokeSubtle)) {
                ChordDiagram(chord = chord, modifier = Modifier.padding(8.dp).width(132.dp).height(150.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(chord.name, style = MaterialTheme.typography.titleLarge.copy(color = TextWhite, fontWeight = FontWeight.ExtraBold))
            Text(chord.description, style = MaterialTheme.typography.bodySmall.copy(color = TextGray), maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun PracticeContent(
    chord: ChordShape?,
    currentIndex: Int,
    totalChords: Int,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        StudioHeroPanel("Practice mode", "Move through the set and train your ear with each chord.", Icons.Default.LibraryMusic, ElectricBlue)
        chord?.let { c ->
            StudioPanel(accent = BrassGold) {
                Text("${currentIndex + 1} / $totalChords", style = MaterialTheme.typography.labelLarge.copy(color = BrassGold), modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(8.dp))
                Surface(shape = StudioShape, color = RaisedSurface, border = BorderStroke(1.dp, StrokeSubtle), modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    ChordDiagram(chord = c, modifier = Modifier.padding(14.dp).width(230.dp).height(250.dp))
                }
                Spacer(Modifier.height(14.dp))
                Text(c.name, style = MaterialTheme.typography.displayMedium.copy(color = TextWhite, fontWeight = FontWeight.ExtraBold), modifier = Modifier.align(Alignment.CenterHorizontally))
                Text(c.description, style = MaterialTheme.typography.bodyLarge.copy(color = TextGray), textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    IconButton(onClick = onPrevious, enabled = currentIndex > 0) { Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = TextWhite) }
                    Button(onClick = onPlay, enabled = !isPlaying, shape = StudioSmallShape, colors = ButtonDefaults.buttonColors(containerColor = BrassGold)) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isPlaying) "Playing" else "Hear Chord")
                    }
                    IconButton(onClick = onNext, enabled = currentIndex < totalChords - 1) { Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = TextWhite) }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}
