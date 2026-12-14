package com.fretmaster.ui.fretboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fretmaster.FretMasterApp
import com.fretmaster.components.FretMark
import com.fretmaster.components.FretMarkKind
import com.fretmaster.components.FretboardCanvas
import com.fretmaster.components.StudioHeroPanel
import com.fretmaster.components.StudioIconButton
import com.fretmaster.components.StudioPanel
import com.fretmaster.components.StudioPillButton
import com.fretmaster.components.StudioScreen
import com.fretmaster.music.STANDARD_GUITAR
import com.fretmaster.music.chordMidiName
import com.fretmaster.music.frettedNoteAt
import com.fretmaster.ui.theme.NeonPink
import com.fretmaster.ui.theme.NeonViolet
import com.fretmaster.ui.theme.TextDimGray
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite

@Composable
fun ReverseChordFinderScreen(
    onBack: () -> Unit,
    viewModel: ChordFinderViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val app = LocalContext.current.applicationContext as FretMasterApp
    val settings by app.settingsStore.settings.collectAsState()

    val marks = remember(state.selected) {
        state.selected.map { position ->
            val note = frettedNoteAt(STANDARD_GUITAR, position.string, position.fret)
            FretMark(
                string = position.string,
                fret = position.fret,
                label = chordMidiName(note.midi),
                kind = FretMarkKind.SELECTED,
            )
        }
    }
    val notesByPitch = remember(state.selected) {
        state.selected
            .map { frettedNoteAt(STANDARD_GUITAR, it.string, it.fret) }
            .sortedBy { it.midi }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) viewModel.stop()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stop()
        }
    }

    StudioScreen(
        title = "Reverse Chord Finder",
        subtitle = "Tap frets · name the shape",
        accent = NeonPink,
        onBack = onBack,
        actions = {
            if (state.isPlaying) {
                StudioIconButton(
                    icon = Icons.Default.Stop,
                    contentDescription = "Stop playback",
                    accent = NeonPink,
                    onClick = viewModel::stop,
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
                title = state.bestMatch?.name ?: "Build a chord",
                subtitle = when {
                    state.selected.isEmpty() -> "Tap a fret on any string to add a note."
                    state.selected.size == 1 -> "Add a second note to hear a chord."
                    state.bestMatch != null -> "Best match from the notes you chose."
                    else -> "Keep shaping it — no standard chord name yet."
                },
                icon = Icons.Default.Search,
                accent = NeonPink,
            )

            StudioPanel(accent = NeonViolet) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "NECK",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = NeonViolet,
                            fontWeight = FontWeight.Bold,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${state.noteCount} / 6 notes",
                        style = MaterialTheme.typography.labelSmall.copy(color = TextGray),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "One fret per string. Tap a chosen fret again to clear that string.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                )
                Spacer(Modifier.height(10.dp))
                FretboardCanvas(
                    marks = marks,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    leftHanded = settings.leftHanded,
                    accent = NeonPink,
                    onFretTap = viewModel::toggleFret,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioPillButton(
                        text = "Play chord",
                        onClick = viewModel::playChord,
                        accent = NeonPink,
                        icon = Icons.Default.PlayArrow,
                        modifier = Modifier.weight(1f),
                    )
                    StudioPillButton(
                        text = "Clear",
                        onClick = viewModel::clear,
                        accent = NeonViolet,
                        icon = Icons.Default.DeleteSweep,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            StudioPanel(accent = NeonPink) {
                if (state.selected.isEmpty()) {
                    Text(
                        text = "Nothing selected yet",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = TextWhite,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Start with the bass note, then add the notes above it. The app names open, barre, seventh, suspended and power-chord shapes.",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                    )
                } else if (state.selected.size == 1) {
                    Text(
                        text = "Add another note",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = TextWhite,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "One note on its own is not a chord yet. Tap a fret on a different string.",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                    )
                } else {
                    val best = state.bestMatch
                    Text(
                        text = best?.name ?: "No standard name",
                        style = MaterialTheme.typography.displayMedium.copy(
                            color = if (best != null) TextWhite else TextDimGray,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    if (best != null) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Root ${chordMidiName(best.rootPitch)} · Bass ${chordMidiName(best.bassPitch)}",
                            style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "NOTES LOW TO HIGH",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = NeonPink,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = notesByPitch.joinToString("  ") { chordMidiName(it.midi) },
                        style = MaterialTheme.typography.titleMedium.copy(color = TextWhite),
                    )
                    if (state.alternatives.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "ALSO COULD BE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = TextDimGray,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = state.alternatives.joinToString("   ·   ") { it.name },
                            style = MaterialTheme.typography.titleSmall.copy(color = TextWhite),
                        )
                    }
                    if (best == null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Try moving one note a fret, or clearing a note that is doubling another. Honest answer: this shape has no common guitar name.",
                            style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Names use the lowest note as the bass, so inversions show up as slash chords like C/E.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextDimGray),
                )
            }
        }
    }
}
