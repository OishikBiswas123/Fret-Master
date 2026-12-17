package com.fretmaster.ui.metronome

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fretmaster.FretMasterApp
import com.fretmaster.components.NeonDragHandle
import com.fretmaster.components.StudioHeroPanel
import com.fretmaster.components.StudioIconButton
import com.fretmaster.components.StudioPanel
import com.fretmaster.components.StudioScreen
import com.fretmaster.components.StudioShape
import com.fretmaster.components.StudioSmallShape
import com.fretmaster.components.StudioTextField
import com.fretmaster.data.model.ClickSound
import com.fretmaster.data.model.MetronomePreset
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
fun MetronomeScreen(
    onBack: () -> Unit,
    viewModel: MetronomeViewModel = viewModel(
        factory = MetronomeViewModel.Factory(LocalContext.current.applicationContext as FretMasterApp),
    ),
) {
    val state by viewModel.state.collectAsState()
    val displayBeat = if (state.currentBeat == 0) 1 else state.currentBeat
    val displayTotalBeats = if (state.totalBeats == 0) state.timeSignature.beats else state.totalBeats
    val displayMeasure = if (state.currentMeasure == 0) 1 else state.currentMeasure

    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(state.isPlaying) {
        view.keepScreenOn = state.isPlaying
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) viewModel.stop()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            view.keepScreenOn = false
        }
    }
    LaunchedEffect(state.currentMeasure, state.currentBeat) {
        if (state.isPlaying && state.isAccent && state.hapticOnAccent) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    StudioScreen(
        title = "Metronome",
        subtitle = "Tempo, accents, feel",
        accent = NeonPink,
        onBack = onBack,
        actions = {
            StudioIconButton(
                icon = Icons.Default.BookmarkBorder,
                contentDescription = "Presets",
                accent = NeonPink,
                onClick = viewModel::showPresets,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            StudioHeroPanel(
                "Rhythm engine",
                "Dial in practice tempo with subdivision and volume control.",
                Icons.Default.Schedule,
                NeonPink,
            )
            StudioPanel(accent = NeonPink) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        BeatIndicator(
                            displayBeat,
                            displayTotalBeats,
                            state.isAccent,
                            Modifier
                                .sizeIn(maxWidth = 150.dp)
                                .fillMaxWidth()
                                .aspectRatio(1f),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BpmDisplay(state.bpm, viewModel::incrementBpm, viewModel::decrementBpm)
                        Text("Measure $displayMeasure", style = MaterialTheme.typography.bodyMedium.copy(color = TextGray))
                    }
                }
                Slider(
                    value = state.bpm.toFloat(),
                    onValueChange = { viewModel.setBpm(it.toInt()) },
                    valueRange = 20f..300f,
                    colors = SliderDefaults.colors(thumbColor = NeonPink, activeTrackColor = NeonPink, inactiveTrackColor = StrokeSubtle),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = viewModel::togglePlay,
                        modifier = Modifier.weight(1f).height(56.dp),
                        shape = StudioSmallShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.isPlaying) NeonPink.copy(alpha = 0.85f) else NeonPink,
                        ),
                    ) {
                        Icon(
                            if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color(0xFF1A0E10),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (state.isPlaying) "Pause" else "Play",
                            color = Color(0xFF1A0E10),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    ControlButton(Icons.Default.Stop, "Stop", viewModel::stop, TextGray)
                    ControlButton(Icons.Default.TouchApp, "Tap", viewModel::tapTempo, ElectricBlue)
                }
            }
            SettingsCards(
                timeSignature = state.timeSignature,
                subdivision = state.subdivision,
                clickSound = state.clickSound,
                accentVolume = state.accentVolume,
                regularVolume = state.regularVolume,
                hapticOnAccent = state.hapticOnAccent,
                onHapticChange = viewModel::setHaptic,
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
            Spacer(Modifier.height(18.dp))
        }
    }

    if (state.showPresets) {
        PresetSheet(
            presets = state.presets,
            currentName = state.presetName,
            onSave = viewModel::savePreset,
            onLoad = viewModel::loadPreset,
            onDelete = viewModel::deletePreset,
            onDismiss = viewModel::hidePresets,
        )
    }
}

@Composable
private fun ControlButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit, accent: Color) {
    Surface(
        onClick = onClick,
        shape = StudioSmallShape,
        color = RaisedSurface,
        border = BorderStroke(1.dp, StrokeSubtle),
        modifier = Modifier.height(56.dp),
    ) {
        Row(modifier = Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = label, tint = accent)
        }
    }
}

@Composable
private fun BeatIndicator(currentBeat: Int, totalBeats: Int, isAccent: Boolean, modifier: Modifier = Modifier) {
    Surface(shape = StudioShape, color = CardSurface.copy(alpha = 0.58f), border = BorderStroke(1.dp, StrokeSubtle), modifier = modifier) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val angleStep = 360f / totalBeats
                val cx = size.width / 2
                val cy = size.height / 2
                val activeRadius = 8.dp.toPx()
                val inactiveRadius = 4.dp.toPx()
                val haloScale = 2.6f
                // Keep the active dot's full halo inside the card: the orbit
                // radius must leave room for the halo plus a small margin.
                val maxHalo = activeRadius * haloScale
                val edgeGap = 3.dp.toPx()
                val radius = (minOf(size.width, size.height) / 2f - maxHalo - edgeGap)
                    .coerceAtLeast(0f)
                drawCircle(
                    color = StrokeSubtle.copy(alpha = 0.55f),
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx()),
                )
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
                    if (isActive) {
                        drawCircle(dotColor.copy(alpha = 0.18f), radius = activeRadius * haloScale, center = Offset(x, y))
                    }
                    drawCircle(dotColor, radius = if (isActive) activeRadius else inactiveRadius, center = Offset(x, y))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "$currentBeat",
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isAccent) NeonPink else TextWhite,
                    ),
                )
                Text("/ $totalBeats", style = MaterialTheme.typography.labelLarge.copy(color = TextGray))
            }
        }
    }
}

@Composable
private fun BpmDisplay(bpm: Int, onIncrement: () -> Unit, onDecrement: () -> Unit) {
    val measurer = rememberTextMeasurer()
    val maxWidthPx = with(LocalDensity.current) { BPM_NUMBER_WIDTH.toPx() }
    val baseStyle = MaterialTheme.typography.displayLarge.copy(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 44.sp,
        color = TextWhite,
    )
    val text = "$bpm"
    val measuredWidth = measurer.measure(
        text = text,
        style = baseStyle,
        maxLines = 1,
        softWrap = false,
    ).size.width
    // Shrink just enough to fit, so 90 and 300 never clip or wrap even at a
    // larger system font size.
    val scale = if (measuredWidth > maxWidthPx) maxWidthPx / measuredWidth else 1f

    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onDecrement, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = TextGray, modifier = Modifier.size(22.dp))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(BPM_NUMBER_WIDTH)) {
            Text(
                text,
                style = baseStyle.copy(fontSize = 44.sp * scale),
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("BPM", style = MaterialTheme.typography.labelLarge.copy(color = BrassGold))
        }
        IconButton(onClick = onIncrement, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Default.Add, contentDescription = "Increase", tint = TextGray, modifier = Modifier.size(22.dp))
        }
    }
}

private val BPM_NUMBER_WIDTH = 104.dp

@Composable
private fun SettingsCards(
    timeSignature: TimeSignature,
    subdivision: Subdivision,
    clickSound: ClickSound,
    accentVolume: Float,
    regularVolume: Float,
    hapticOnAccent: Boolean,
    onHapticChange: (Boolean) -> Unit,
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
        SettingDropdown("Time signature", timeSignature.display, showTimeSignaturePicker, onTimeSignatureClick) {
            TimeSignature.entries.forEach {
                Text(
                    it.display,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectTimeSignature(it) }
                        .padding(10.dp),
                    color = if (it == timeSignature) NeonPink else TextGray,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                SettingDropdown("Subdivision", subdivision.label, showSubdivisionPicker, onSubdivisionClick) {
                    Subdivision.entries.forEach {
                        Text(
                            it.label,
                            modifier = Modifier.clickable { onSelectSubdivision(it) }.padding(vertical = 7.dp),
                            color = if (it == subdivision) NeonPink else TextGray,
                        )
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                SettingDropdown("Sound", clickSound.label, showSoundPicker, onSoundClick) {
                    ClickSound.entries.forEach {
                        Text(
                            it.label,
                            modifier = Modifier.clickable { onSelectSound(it) }.padding(vertical = 7.dp),
                            color = if (it == clickSound) NeonPink else TextGray,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Volume", style = MaterialTheme.typography.titleSmall.copy(color = TextWhite))
        VolumeSlider("Accent", accentVolume, onAccentVolumeChange, NeonPink)
        VolumeSlider("Regular", regularVolume, onRegularVolumeChange, ElectricBlue)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "Haptic accent",
                style = MaterialTheme.typography.bodyMedium.copy(color = TextGray),
            )
            Switch(
                checked = hapticOnAccent,
                onCheckedChange = onHapticChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = NeonPink,
                    checkedTrackColor = NeonPink.copy(alpha = 0.4f),
                ),
            )
        }
    }
}

@Composable
private fun SettingDropdown(
    label: String,
    value: String,
    expanded: Boolean,
    onClick: () -> Unit,
    expandedContent: @Composable () -> Unit,
) {
    Surface(
        shape = StudioSmallShape,
        color = RaisedSurface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, StrokeSubtle),
        onClick = onClick,
    ) {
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
        Slider(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = StrokeSubtle),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PresetSheet(
    presets: List<MetronomePreset>,
    currentName: String,
    onSave: (String) -> Unit,
    onLoad: (MetronomePreset) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    var name by remember { mutableStateOf(currentName.ifBlank { "My preset" }) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardSurface,
        shape = StudioShape,
        dragHandle = { NeonDragHandle() },
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp)) {
            Text(
                "Metronome presets",
                style = MaterialTheme.typography.headlineSmall.copy(color = TextWhite, fontWeight = FontWeight.Bold),
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StudioTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.weight(1f),
                    placeholder = "Preset name",
                    accent = NeonPink,
                    singleLine = true,
                )
                Button(
                    onClick = { onSave(name) },
                    enabled = name.isNotBlank(),
                    shape = StudioSmallShape,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPink),
                ) {
                    Text("Save", color = Color(0xFF1A0E10), fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(14.dp))
            if (presets.isEmpty()) {
                Text(
                    "No presets yet. Set a tempo and sound, then save it here.",
                    color = TextGray,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
                Spacer(Modifier.height(28.dp))
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(presets, key = { it.name }) { preset ->
                        Surface(
                            onClick = { onLoad(preset) },
                            shape = StudioSmallShape,
                            color = RaisedSurface,
                            border = BorderStroke(1.dp, StrokeSubtle),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, top = 10.dp, end = 6.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(preset.name, style = MaterialTheme.typography.titleMedium.copy(color = TextWhite))
                                    Text(
                                        "${preset.bpm} BPM · ${preset.timeSignature.display} · ${preset.subdivision.label} · ${preset.clickSound.label}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                                    )
                                }
                                IconButton(onClick = { onDelete(preset.name) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete preset", tint = NeonPink, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
