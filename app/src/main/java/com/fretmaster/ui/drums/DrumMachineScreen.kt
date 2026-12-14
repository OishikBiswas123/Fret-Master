package com.fretmaster.ui.drums

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fretmaster.FretMasterApp
import com.fretmaster.components.StudioChip
import com.fretmaster.components.StudioHeroPanel
import com.fretmaster.components.StudioIconButton
import com.fretmaster.components.StudioPanel
import com.fretmaster.components.StudioScreen
import com.fretmaster.components.StudioSmallShape
import com.fretmaster.music.DRUM_MAX_BPM
import com.fretmaster.music.DRUM_MIN_BPM
import com.fretmaster.music.DRUM_PRESETS
import com.fretmaster.music.DRUM_STEPS
import com.fretmaster.music.DrumPattern
import com.fretmaster.music.DrumPreset
import com.fretmaster.music.DrumVoice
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

@Composable
fun DrumMachineScreen(
    onBack: () -> Unit,
    viewModel: DrumMachineViewModel = viewModel(
        factory = DrumMachineViewModel.Factory(
            LocalContext.current.applicationContext as FretMasterApp,
        ),
    ),
) {
    val state by viewModel.state.collectAsState()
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
        title = "Drum Machine",
        subtitle = "Beats for practice",
        accent = NeonCoral,
        onBack = onBack,
        actions = {
            if (state.isPlaying) {
                StudioIconButton(
                    icon = Icons.Default.Stop,
                    contentDescription = "Stop groove",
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
                title = if (state.presetName == CUSTOM_GROOVE_NAME) {
                    CUSTOM_GROOVE_NAME
                } else {
                    "${state.presetName} groove"
                },
                subtitle = "Six voices, sixteen steps, no drum kit required.",
                icon = Icons.Default.GraphicEq,
                accent = NeonCoral,
            )

            TransportPanel(
                state = state,
                onBpmChange = viewModel::setBpm,
                onIncrement = viewModel::incrementBpm,
                onDecrement = viewModel::decrementBpm,
                onTogglePlay = viewModel::togglePlay,
                onTapTempo = viewModel::tapTempo,
                onVolumeChange = viewModel::setVolume,
            )

            PresetPanel(
                currentName = state.presetName,
                onSelect = viewModel::loadPreset,
            )

            SequencerPanel(
                pattern = state.pattern,
                currentStep = state.currentStep,
                isPlaying = state.isPlaying,
                onToggle = viewModel::toggleStep,
                onPreview = viewModel::previewVoice,
                onClear = viewModel::clearPattern,
            )

            Text(
                text = "Tip: kick on 1 and 3, snare on 2 and 4 is the backbone of most songs. Add a hat to feel the pulse.",
                style = MaterialTheme.typography.bodySmall.copy(color = TextDimGray),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TransportPanel(
    state: DrumMachineState,
    onBpmChange: (Int) -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onTogglePlay: () -> Unit,
    onTapTempo: () -> Unit,
    onVolumeChange: (Float) -> Unit,
) {
    StudioPanel(accent = NeonCoral) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onDecrement, modifier = Modifier.size(38.dp)) {
                Icon(
                    Icons.Default.Remove,
                    contentDescription = "Decrease tempo",
                    tint = TextGray,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = state.bpm.toString(),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 42.sp,
                            color = TextWhite,
                        ),
                    )
                    Text(
                        text = "BPM",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = NeonCoral,
                            fontWeight = FontWeight.Bold,
                        ),
                        modifier = Modifier.padding(start = 5.dp, bottom = 6.dp),
                    )
                }
                Text(
                    text = when {
                        state.isPlaying -> "Playing · step ${state.displayStep} of $DRUM_STEPS"
                        state.pattern.isEmpty() -> "Empty pattern"
                        else -> "Ready"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (state.isPlaying) NeonMint else TextGray,
                    ),
                )
            }
            IconButton(onClick = onIncrement, modifier = Modifier.size(38.dp)) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "Increase tempo",
                    tint = TextGray,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Slider(
            value = state.bpm.toFloat(),
            onValueChange = { onBpmChange(it.toInt()) },
            valueRange = DRUM_MIN_BPM.toFloat()..DRUM_MAX_BPM.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = NeonCoral,
                activeTrackColor = NeonCoral,
                inactiveTrackColor = StrokeSubtle,
            ),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onTogglePlay,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                shape = StudioSmallShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.isPlaying) NeonMint else NeonCoral,
                ),
            ) {
                Icon(
                    if (state.isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color(0xFF14100E),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (state.isPlaying) "Stop" else "Play",
                    color = Color(0xFF14100E),
                    fontWeight = FontWeight.Bold,
                )
            }
            TransportButton(
                icon = Icons.Default.TouchApp,
                label = "Tap tempo",
                accent = ElectricBlue,
                onClick = onTapTempo,
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Volume",
                style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                modifier = Modifier.width(58.dp),
            )
            Slider(
                value = state.volume,
                onValueChange = onVolumeChange,
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(
                    thumbColor = NeonCyan,
                    activeTrackColor = NeonCyan,
                    inactiveTrackColor = StrokeSubtle,
                ),
            )
        }
    }
}

@Composable
private fun TransportButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = StudioSmallShape,
        color = RaisedSurface,
        border = BorderStroke(1.dp, StrokeSubtle),
        modifier = Modifier.height(54.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun PresetPanel(
    currentName: String,
    onSelect: (DrumPreset) -> Unit,
) {
    StudioPanel(accent = NeonViolet) {
        Text(
            text = "GROOVE LIBRARY",
            style = MaterialTheme.typography.labelSmall.copy(
                color = NeonViolet,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
            ),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Pick a feel, then shape the steps to your taste.",
            style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
        )
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DRUM_PRESETS.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { preset ->
                        StudioChip(
                            selected = preset.name == currentName,
                            onClick = { onSelect(preset) },
                            label = preset.name,
                            accent = NeonViolet,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(3 - row.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SequencerPanel(
    pattern: DrumPattern,
    currentStep: Int,
    isPlaying: Boolean,
    onToggle: (DrumVoice, Int) -> Unit,
    onPreview: (DrumVoice) -> Unit,
    onClear: () -> Unit,
) {
    StudioPanel(accent = NeonMint) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SEQUENCER",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = NeonMint,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    ),
                )
                Text(
                    text = "Two rows of eight · x marks a hit",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                )
            }
            Text(
                text = if (isPlaying) "STEP ${currentStep + 1}" else "$DRUM_STEPS STEPS",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (isPlaying) NeonMint else TextDimGray,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = onClear, modifier = Modifier.size(34.dp)) {
                Icon(
                    Icons.Default.DeleteSweep,
                    contentDescription = "Clear pattern",
                    tint = NeonPink,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        DrumVoice.entries.forEach { voice ->
            VoiceRow(
                voice = voice,
                pattern = pattern,
                currentStep = currentStep,
                isPlaying = isPlaying,
                onToggle = onToggle,
                onPreview = onPreview,
            )
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun VoiceRow(
    voice: DrumVoice,
    pattern: DrumPattern,
    currentStep: Int,
    isPlaying: Boolean,
    onToggle: (DrumVoice, Int) -> Unit,
    onPreview: (DrumVoice) -> Unit,
) {
    val accent = voiceColor(voice)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = { onPreview(voice) },
            shape = RoundedCornerShape(12.dp),
            color = accent.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            modifier = Modifier
                .width(60.dp)
                .height(51.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = voice.shortLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = accent,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Text(
                    text = "${pattern.count(voice)}",
                    style = MaterialTheme.typography.labelSmall.copy(color = TextDimGray),
                )
            }
        }
        Spacer(Modifier.width(7.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            for (half in 0 until 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    for (column in 0 until 8) {
                        val step = half * 8 + column
                        StepCell(
                            on = pattern.isOn(voice, step),
                            downbeat = step % 4 == 0,
                            playing = isPlaying && step == currentStep,
                            accent = accent,
                            label = "${voice.label} step ${step + 1}",
                            onClick = { onToggle(voice, step) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepCell(
    on: Boolean,
    downbeat: Boolean,
    playing: Boolean,
    accent: Color,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(5.dp)
    val background = when {
        on -> accent.copy(alpha = if (playing) 1f else 0.82f)
        playing -> accent.copy(alpha = 0.28f)
        downbeat -> RaisedSurface
        else -> CardSurface.copy(alpha = 0.85f)
    }
    val borderColor = when {
        playing -> Color.White.copy(alpha = 0.9f)
        on -> accent.copy(alpha = 0.9f)
        downbeat -> StrokeSubtle
        else -> StrokeSubtle.copy(alpha = 0.55f)
    }
    Box(
        modifier = modifier
            .height(24.dp)
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .semantics { contentDescription = "$label ${if (on) "on" else "off"}" }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (on) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (playing) Color.White else Color(0xFF10131C)),
            )
        }
    }
}

private fun voiceColor(voice: DrumVoice): Color = when (voice) {
    DrumVoice.KICK -> NeonPink
    DrumVoice.SNARE -> NeonCyan
    DrumVoice.CLOSED_HAT -> NeonMint
    DrumVoice.OPEN_HAT -> ElectricBlue
    DrumVoice.CLAP -> NeonViolet
    DrumVoice.LOW_TOM -> NeonCoral
}

private const val CUSTOM_GROOVE_NAME = "My groove"
