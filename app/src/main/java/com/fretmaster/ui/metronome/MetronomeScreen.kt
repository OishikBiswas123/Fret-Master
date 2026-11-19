package com.fretmaster.ui.metronome

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fretmaster.components.StudioHeroPanel
import com.fretmaster.components.StudioPanel
import com.fretmaster.components.StudioScreen
import com.fretmaster.components.StudioShape
import com.fretmaster.components.StudioSmallShape
import com.fretmaster.data.model.ClickSound
import com.fretmaster.data.model.Subdivision
import com.fretmaster.data.model.TimeSignature
import com.fretmaster.ui.theme.BrassGold
import com.fretmaster.ui.theme.CardSurface
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.NeonPink
import com.fretmaster.ui.theme.RaisedSurface
import com.fretmaster.ui.theme.StrokeSubtle
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite

@Composable
fun MetronomeScreen(onBack: () -> Unit, viewModel: MetronomeViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()

    StudioScreen(title = "Metronome", subtitle = "Tempo, accents, feel", accent = NeonPink, onBack = onBack) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 14.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            StudioHeroPanel("Rhythm engine", "Dial in practice tempo with subdivision and volume control.", Icons.Default.Schedule, NeonPink)
            StudioPanel(accent = NeonPink) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                    BeatIndicator(state.currentBeat, state.totalBeats, state.isAccent, Modifier.size(150.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BpmDisplay(state.bpm, viewModel::incrementBpm, viewModel::decrementBpm)
                        Text("Measure ${state.currentMeasure}", style = MaterialTheme.typography.bodyMedium.copy(color = TextGray))
                    }
                }
                Slider(
                    value = state.bpm.toFloat(),
                    onValueChange = { viewModel.setBpm(it.toInt()) },
                    valueRange = 20f..300f,
                    colors = SliderDefaults.colors(thumbColor = NeonPink, activeTrackColor = NeonPink, inactiveTrackColor = StrokeSubtle),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = viewModel::togglePlay,
                        modifier = Modifier.weight(1f).height(56.dp),
                        shape = StudioSmallShape,
                        colors = ButtonDefaults.buttonColors(containerColor = if (state.isPlaying) Color(0xFFE56B6F) else NeonPink),
                    ) {
                        Icon(if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (state.isPlaying) "Pause" else "Play")
                    }
                    ControlButton(Icons.Default.Stop, "Stop", viewModel::stop, TextGray)
                    ControlButton(Icons.Default.TouchApp, "Tap", viewModel::tapTempo, ElectricBlue)
                }
            }
            SettingsCards(
                state.timeSignature,
                state.subdivision,
                state.clickSound,
                state.accentVolume,
                state.regularVolume,
                viewModel::toggleTimeSignaturePicker,
                viewModel::toggleSubdivisionPicker,
                viewModel::toggleSoundPicker,
                viewModel::setAccentVolume,
                viewModel::setRegularVolume,
                state.showTimeSignaturePicker,
                state.showSubdivisionPicker,
                state.showSoundPicker,
                viewModel::setTimeSignature,
                viewModel::setSubdivision,
                viewModel::setClickSound,
            )
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun ControlButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit, accent: Color) {
    Surface(onClick = onClick, shape = StudioSmallShape, color = RaisedSurface, border = BorderStroke(1.dp, StrokeSubtle), modifier = Modifier.height(56.dp)) {
        Row(modifier = Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = label, tint = accent)
        }
    }
}

@Composable
private fun BeatIndicator(currentBeat: Int, totalBeats: Int, isAccent: Boolean, modifier: Modifier = Modifier) {
    val animProgress by animateFloatAsState(targetValue = if (currentBeat > 0) 1f else 0f, animationSpec = tween(200), label = "beat")
    Surface(shape = StudioShape, color = CardSurface.copy(alpha = 0.58f), border = BorderStroke(1.dp, StrokeSubtle), modifier = modifier) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(130.dp)) {
                val angleStep = 360f / totalBeats
                val radius = size.width / 2 - 12f
                val cx = size.width / 2
                val cy = size.height / 2
                for (i in 0 until totalBeats) {
                    val isActive = i + 1 == currentBeat
                    val angle = Math.toRadians((angleStep * i - 90).toDouble())
                    val x = cx + radius * kotlin.math.cos(angle).toFloat()
                    val y = cy + radius * kotlin.math.sin(angle).toFloat()
                    val dotColor = when {
                        isActive && i == 0 -> NeonPink
                        isActive -> ElectricBlue
                        i == 0 -> NeonPink.copy(alpha = 0.35f)
                        else -> StrokeSubtle
                    }
                    drawCircle(dotColor, radius = if (isActive) 9f * animProgress else 5f, center = Offset(x, y))
                    if (isActive) drawCircle(dotColor.copy(alpha = 0.18f), radius = 22f, center = Offset(x, y))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$currentBeat", style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold, color = if (isAccent) NeonPink else TextWhite))
                Text("/ $totalBeats", style = MaterialTheme.typography.labelLarge.copy(color = TextGray))
            }
        }
    }
}

@Composable
private fun BpmDisplay(bpm: Int, onIncrement: () -> Unit, onDecrement: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        IconButton(onClick = onDecrement) { Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = TextGray) }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(112.dp)) {
            Text("$bpm", style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 54.sp, color = TextWhite), textAlign = TextAlign.Center)
            Text("BPM", style = MaterialTheme.typography.labelLarge.copy(color = BrassGold))
        }
        IconButton(onClick = onIncrement) { Icon(Icons.Default.Add, contentDescription = "Increase", tint = TextGray) }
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
    StudioPanel(accent = ElectricBlue) {
        SettingDropdown("Time Signature", timeSignature.display, showTimeSignaturePicker, onTimeSignatureClick) {
            TimeSignature.entries.forEach { Text(it.display, modifier = Modifier.fillMaxWidth().clickable { onSelectTimeSignature(it) }.padding(10.dp), color = if (it == timeSignature) NeonPink else TextGray) }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) { SettingDropdown("Subdivision", subdivision.label, showSubdivisionPicker, onSubdivisionClick) { Subdivision.entries.forEach { Text(it.label, modifier = Modifier.clickable { onSelectSubdivision(it) }.padding(vertical = 7.dp), color = if (it == subdivision) NeonPink else TextGray) } } }
            Column(Modifier.weight(1f)) { SettingDropdown("Sound", clickSound.label, showSoundPicker, onSoundClick) { ClickSound.entries.forEach { Text(it.label, modifier = Modifier.clickable { onSelectSound(it) }.padding(vertical = 7.dp), color = if (it == clickSound) NeonPink else TextGray) } } }
        }
        Spacer(Modifier.height(12.dp))
        Text("Volume", style = MaterialTheme.typography.titleSmall.copy(color = TextWhite))
        VolumeSlider("Accent", accentVolume, onAccentVolumeChange, NeonPink)
        VolumeSlider("Regular", regularVolume, onRegularVolumeChange, ElectricBlue)
    }
}

@Composable
private fun SettingDropdown(label: String, value: String, expanded: Boolean, onClick: () -> Unit, expandedContent: @Composable () -> Unit) {
    Surface(shape = StudioSmallShape, color = RaisedSurface.copy(alpha = 0.72f), border = BorderStroke(1.dp, StrokeSubtle), onClick = onClick) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium.copy(color = TextGray))
            Text(value, style = MaterialTheme.typography.titleMedium.copy(color = TextWhite, fontWeight = FontWeight.Bold))
            if (expanded) expandedContent()
        }
    }
}

@Composable
private fun VolumeSlider(label: String, value: Float, onChange: (Float) -> Unit, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.width(62.dp), style = MaterialTheme.typography.bodySmall.copy(color = TextGray))
        Slider(value = value, onValueChange = onChange, modifier = Modifier.weight(1f), colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = StrokeSubtle))
    }
}
