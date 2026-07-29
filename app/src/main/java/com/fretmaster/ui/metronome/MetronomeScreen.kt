package com.fretmaster.ui.metronome

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fretmaster.data.model.ClickSound
import com.fretmaster.data.model.Subdivision
import com.fretmaster.data.model.TimeSignature
import com.fretmaster.ui.theme.CardSurface
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.NeonPurple
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetronomeScreen(
    onBack: () -> Unit,
    viewModel: MetronomeViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Metronome") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = TextWhite,
                    navigationIconContentColor = TextWhite,
                ),
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(16.dp))

            BeatIndicator(
                currentBeat = state.currentBeat,
                totalBeats = state.totalBeats,
                isAccent = state.isAccent,
                modifier = Modifier.size(200.dp),
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Measure ${state.currentMeasure}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextGray,
            )

            Spacer(Modifier.height(24.dp))

            BpmDisplay(
                bpm = state.bpm,
                onIncrement = viewModel::incrementBpm,
                onDecrement = viewModel::decrementBpm,
            )

            Spacer(Modifier.height(8.dp))

            Slider(
                value = state.bpm.toFloat(),
                onValueChange = { viewModel.setBpm(it.toInt()) },
                valueRange = 20f..300f,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                colors = androidx.compose.material3.SliderDefaults.colors(
                    thumbColor = NeonPurple,
                    activeTrackColor = NeonPurple,
                    inactiveTrackColor = Color(0xFF333333),
                ),
            )

            Spacer(Modifier.height(20.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = viewModel::togglePlay,
                    modifier = Modifier.size(72.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isPlaying) Color(0xFFFF4444) else NeonPurple,
                    ),
                ) {
                    Icon(
                        if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (state.isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(32.dp),
                        tint = TextWhite,
                    )
                }

                Button(
                    onClick = viewModel::stop,
                    modifier = Modifier.size(56.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF333333)),
                ) {
                    Icon(
                        Icons.Default.Stop,
                        contentDescription = "Stop",
                        tint = TextGray,
                    )
                }

                Button(
                    onClick = viewModel::tapTempo,
                    modifier = Modifier.size(56.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF333333)),
                ) {
                    Icon(
                        Icons.Default.TouchApp,
                        contentDescription = "Tap Tempo",
                        tint = ElectricBlue,
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            SettingsCards(
                timeSignature = state.timeSignature,
                subdivision = state.subdivision,
                clickSound = state.clickSound,
                accentVolume = state.accentVolume,
                regularVolume = state.regularVolume,
                onTimeSignatureClick = viewModel::toggleTimeSignaturePicker,
                onSubdivisionClick = viewModel::toggleSubdivisionPicker,
                onSoundClick = viewModel::toggleSoundPicker,
                onAccentVolumeChange = viewModel::setAccentVolume,
                onRegularVolumeChange = viewModel::setRegularVolume,
                showTimeSignaturePicker = state.showTimeSignaturePicker,
                showSubdivisionPicker = state.showSubdivisionPicker,
                showSoundPicker = state.showSoundPicker,
                onSelectTimeSignature = viewModel::setTimeSignature,
                onSelectSubdivision = viewModel::setSubdivision,
                onSelectSound = viewModel::setClickSound,
            )

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun BeatIndicator(
    currentBeat: Int,
    totalBeats: Int,
    isAccent: Boolean,
    modifier: Modifier = Modifier,
) {
    val animProgress by animateFloatAsState(
        targetValue = if (currentBeat > 0) 1f else 0f,
        animationSpec = tween(200),
        label = "beat",
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(160.dp)) {
            val angleStep = 360f / totalBeats
            val radius = size.width / 2 - 12f
            val cx = size.width / 2
            val cy = size.height / 2

            for (i in 0 until totalBeats) {
                val isActive = i + 1 == currentBeat
                val angle = Math.toRadians((angleStep * i - 90).toDouble())
                val x = (cx + radius * kotlin.math.cos(angle).toFloat())
                val y = (cy + radius * kotlin.math.sin(angle).toFloat())

                val dotColor = when {
                    isActive && i == 0 -> NeonPurple
                    isActive -> ElectricBlue
                    i == 0 -> NeonPurple.copy(alpha = 0.3f)
                    else -> Color(0xFF333333)
                }
                val dotRadius = if (isActive) 8f else 5f

                drawCircle(
                    color = dotColor,
                    radius = if (isActive) dotRadius * animProgress else dotRadius,
                    center = androidx.compose.ui.geometry.Offset(x, y),
                )

                if (isActive && i == 0) {
                    drawCircle(
                        color = NeonPurple.copy(alpha = 0.2f),
                        radius = dotRadius * 2.5f,
                        center = androidx.compose.ui.geometry.Offset(x, y),
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$currentBeat",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 48.sp,
                    color = if (isAccent) NeonPurple else TextWhite,
                ),
            )
            Text(
                text = "/ $totalBeats",
                style = MaterialTheme.typography.titleMedium,
                color = TextGray,
            )
        }
    }
}

@Composable
private fun BpmDisplay(
    bpm: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        IconButton(onClick = onDecrement) {
            Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = TextGray)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(120.dp)) {
            Text(
                text = "$bpm",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 56.sp,
                    color = TextWhite,
                ),
                textAlign = TextAlign.Center,
            )
            Text(
                text = "BPM",
                style = MaterialTheme.typography.bodyMedium,
                color = TextGray,
            )
        }

        IconButton(onClick = onIncrement) {
            Icon(Icons.Default.Add, contentDescription = "Increase", tint = TextGray)
        }
    }
}

@Composable
private fun SettingsCards(
    timeSignature: TimeSignature,
    subdivision: Subdivision,
    clickSound: ClickSound,
    accentVolume: Float,
    regularVolume: Float,
    onTimeSignatureClick: () -> Unit,
    onSubdivisionClick: () -> Unit,
    onSoundClick: () -> Unit,
    onAccentVolumeChange: (Float) -> Unit,
    onRegularVolumeChange: (Float) -> Unit,
    showTimeSignaturePicker: Boolean,
    showSubdivisionPicker: Boolean,
    showSoundPicker: Boolean,
    onSelectTimeSignature: (TimeSignature) -> Unit,
    onSelectSubdivision: (Subdivision) -> Unit,
    onSelectSound: (ClickSound) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Time Signature", style = MaterialTheme.typography.titleSmall, color = TextGray)
                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onTimeSignatureClick)
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        timeSignature.display,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite,
                    )
                    Text(if (showTimeSignaturePicker) "▲" else "▼", color = TextGray)
                }

                if (showTimeSignaturePicker) {
                    Spacer(Modifier.height(8.dp))
                    TimeSignature.entries.forEach { ts ->
                        Text(
                            text = ts.display,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectTimeSignature(ts) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (ts == timeSignature) NeonPurple else TextGray,
                        )
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardSurface),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Subdivision", style = MaterialTheme.typography.labelSmall, color = TextGray)
                    Text(
                        subdivision.label,
                        modifier = Modifier
                            .clickable(onClick = onSubdivisionClick)
                            .padding(vertical = 4.dp),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite,
                    )
                    if (showSubdivisionPicker) {
                        Subdivision.entries.forEach { sd ->
                            Text(
                                sd.label,
                                modifier = Modifier
                                    .clickable { onSelectSubdivision(sd) }
                                    .padding(vertical = 4.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (sd == subdivision) NeonPurple else TextGray,
                            )
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardSurface),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Sound", style = MaterialTheme.typography.labelSmall, color = TextGray)
                    Text(
                        clickSound.label,
                        modifier = Modifier
                            .clickable(onClick = onSoundClick)
                            .padding(vertical = 4.dp),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite,
                    )
                    if (showSoundPicker) {
                        ClickSound.entries.forEach { s ->
                            Text(
                                s.label,
                                modifier = Modifier
                                    .clickable { onSelectSound(s) }
                                    .padding(vertical = 4.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (s == clickSound) NeonPurple else TextGray,
                            )
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Volume", style = MaterialTheme.typography.titleSmall, color = TextGray)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Accent", modifier = Modifier.width(56.dp), style = MaterialTheme.typography.bodySmall, color = TextGray)
                    Slider(
                        value = accentVolume,
                        onValueChange = onAccentVolumeChange,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = NeonPurple, activeTrackColor = NeonPurple),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Regular", modifier = Modifier.width(56.dp), style = MaterialTheme.typography.bodySmall, color = TextGray)
                    Slider(
                        value = regularVolume,
                        onValueChange = onRegularVolumeChange,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = ElectricBlue, activeTrackColor = ElectricBlue),
                    )
                }
            }
        }
    }
}
