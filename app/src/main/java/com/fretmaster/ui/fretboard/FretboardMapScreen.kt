package com.fretmaster.ui.fretboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fretmaster.FretMasterApp
import com.fretmaster.components.FretMark
import com.fretmaster.components.FretMarkKind
import com.fretmaster.components.FretboardCanvas
import com.fretmaster.components.StudioChip
import com.fretmaster.components.StudioHeroPanel
import com.fretmaster.components.StudioIconButton
import com.fretmaster.components.StudioPanel
import com.fretmaster.components.StudioPillButton
import com.fretmaster.components.StudioScreen
import com.fretmaster.music.SCALE_LIBRARY
import com.fretmaster.music.STANDARD_GUITAR
import com.fretmaster.music.chromaticRootName
import com.fretmaster.music.lowestRootMidiOnGuitar
import com.fretmaster.music.midiAtPosition
import com.fretmaster.music.prefersFlatsForRoot
import com.fretmaster.music.scalePitchClasses
import com.fretmaster.ui.theme.NeonCyan
import com.fretmaster.ui.theme.NeonMint
import com.fretmaster.ui.theme.NeonPink
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite

@Composable
fun FretboardMapScreen(
    onBack: () -> Unit,
    initialRootPitch: Int? = null,
    initialMinor: Boolean = false,
    viewModel: ScaleMapViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val app = LocalContext.current.applicationContext as FretMasterApp
    val settings by app.settingsStore.settings.collectAsState()
    var presetApplied by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(initialRootPitch, initialMinor) {
        if (presetApplied) return@LaunchedEffect
        val root = initialRootPitch ?: return@LaunchedEffect
        presetApplied = true
        viewModel.selectRoot(root)
        viewModel.selectScale(if (initialMinor) 1 else 0)
    }
    val scale = state.scale
    val useFlats = prefersFlatsForRoot(state.rootPitch)
    val rootName = chromaticRootName(state.rootPitch, useFlats)
    val pitchClasses = remember(state.rootPitch, state.scaleIndex) {
        scalePitchClasses(state.rootPitch, scale)
    }
    val marks = remember(state.rootPitch, state.scaleIndex, state.activeMidi) {
        buildList {
            for (string in 0 until STANDARD_GUITAR.stringCount) {
                for (fret in 0..12) {
                    val midi = midiAtPosition(STANDARD_GUITAR, string, fret)
                    val pitch = midi.mod(12)
                    if (pitch !in pitchClasses) continue
                    val kind = when {
                        state.activeMidi == midi -> FretMarkKind.SELECTED
                        pitch == state.rootPitch -> FretMarkKind.ROOT
                        else -> FretMarkKind.NOTE
                    }
                    add(
                        FretMark(
                            string = string,
                            fret = fret,
                            label = chromaticRootName(pitch, useFlats),
                            kind = kind,
                        ),
                    )
                }
            }
        }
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
        title = "Fretboard Map",
        subtitle = "Scales across the neck",
        accent = NeonCyan,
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
                title = "$rootName ${scale.name}",
                subtitle = scale.description,
                icon = Icons.Default.GridOn,
                accent = NeonCyan,
            )

            StudioPanel(accent = NeonCyan) {
                Text(
                    text = "ROOT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = NeonCyan,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    ),
                )
                Spacer(Modifier.height(8.dp))
                ChipGrid(
                    items = (0..11).map { chromaticRootName(it, prefersFlatsForRoot(it)) },
                    selectedIndex = state.rootPitch,
                    columns = 4,
                    accent = NeonCyan,
                    onSelect = viewModel::selectRoot,
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "SCALE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = NeonCyan,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    ),
                )
                Spacer(Modifier.height(8.dp))
                ChipGrid(
                    items = SCALE_LIBRARY.map { it.shortName },
                    selectedIndex = state.scaleIndex,
                    columns = 3,
                    accent = NeonCyan,
                    onSelect = viewModel::selectScale,
                )
            }

            StudioPanel(accent = NeonMint) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Neck",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = TextWhite,
                            fontWeight = FontWeight.Bold,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    LegendDot(color = NeonMint, label = "Root")
                    Spacer(Modifier.size(10.dp))
                    LegendDot(color = NeonMint.copy(alpha = 0.40f), label = "Scale")
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Tap any dot to hear that note.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                )
                Spacer(Modifier.height(10.dp))
                FretboardCanvas(
                    marks = marks,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                    leftHanded = settings.leftHanded,
                    accent = NeonMint,
                    onFretTap = { string, fret ->
                        val midi = midiAtPosition(STANDARD_GUITAR, string, fret)
                        if (midi.mod(12) in pitchClasses) viewModel.playNote(midi)
                    },
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioPillButton(
                        text = "Play scale",
                        onClick = viewModel::playScale,
                        accent = NeonMint,
                        icon = Icons.Default.PlayArrow,
                        modifier = Modifier.weight(1f),
                    )
                    StudioPillButton(
                        text = "Root note",
                        onClick = {
                            viewModel.playNote(lowestRootMidiOnGuitar(state.rootPitch))
                        },
                        accent = NeonCyan,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            StudioPanel(accent = NeonPink) {
                Text(
                    text = "FORMULA",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = NeonPink,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    ),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = scale.formula,
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = scale.description,
                    style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.size(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = TextGray),
        )
    }
}

@Composable
private fun ChipGrid(
    items: List<String>,
    selectedIndex: Int,
    columns: Int,
    accent: Color,
    onSelect: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.withIndex().chunked(columns).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { (index, label) ->
                    StudioChip(
                        selected = index == selectedIndex,
                        onClick = { onSelect(index) },
                        label = label,
                        accent = accent,
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - row.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
