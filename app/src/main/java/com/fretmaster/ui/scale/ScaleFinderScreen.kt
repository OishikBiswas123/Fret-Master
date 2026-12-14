package com.fretmaster.ui.scale

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fretmaster.FretMasterApp
import com.fretmaster.components.PermissionRationaleDialog
import com.fretmaster.components.StudioHeroPanel
import com.fretmaster.components.StudioPanel
import com.fretmaster.components.StudioPillButton
import com.fretmaster.components.StudioScreen
import com.fretmaster.components.StudioShape
import com.fretmaster.components.rememberMicPermission
import com.fretmaster.data.model.VoiceType
import com.fretmaster.ui.theme.NeonCyan
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.NeonPink
import com.fretmaster.ui.theme.RaisedSurface
import com.fretmaster.ui.theme.StrokeSubtle
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite
import kotlinx.coroutines.flow.StateFlow

@Composable
fun ScaleFinderScreen(
    onBack: () -> Unit,
    onNavigateToTransposer: (String) -> Unit = {},
    viewModel: ScaleFinderViewModel = viewModel(
        factory = ScaleFinderViewModel.Factory(
            LocalContext.current.applicationContext as FretMasterApp,
        ),
    ),
) {
    val state by viewModel.state.collectAsState()
    val micPermission = rememberMicPermission()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) viewModel.cancelScan()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (micPermission.showRationale) {
        PermissionRationaleDialog(
            permanentlyDenied = micPermission.isPermanentlyDenied,
            onDismiss = { micPermission.dismissRationale() },
            onRequestAgain = { micPermission.requestPermission() },
            onOpenSettings = micPermission.openSettings,
        )
    }

    StudioScreen(
        title = "Scale Finder",
        subtitle = "Find your range and strongest keys",
        accent = NeonCyan,
        onBack = onBack,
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
                "Voice scan",
                "Sing or hum across your range, then apply a suggested key.",
                Icons.Default.GraphicEq,
                NeonCyan,
            )

            if (state.error.isNotBlank()) {
                StudioPanel(accent = NeonPink) {
                    Text(
                        text = state.error,
                        color = NeonPink,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            when (state.step) {
                ScanStep.IDLE -> IdleContent {
                    if (micPermission.isGranted) viewModel.startScan() else micPermission.requestPermission()
                }
                ScanStep.LISTENING -> ScanningContent(
                    currentNote = state.currentNote,
                    frequency = state.currentFrequency,
                    liveLowNote = state.liveLowNote,
                    liveHighNote = state.liveHighNote,
                    liveLowMidi = state.liveLowMidi,
                    liveHighMidi = state.liveHighMidi,
                    elapsedMs = state.elapsedMs,
                    waveform = viewModel.waveform,
                    onFinish = viewModel::finishScan,
                    onCancel = viewModel::cancelScan,
                )
                ScanStep.COMPLETE -> ResultContent(
                    lowNote = state.lowNote,
                    highNote = state.highNote,
                    lowMidi = state.lowMidi,
                    highMidi = state.highMidi,
                    comfortableLowNote = state.comfortableLowNote,
                    comfortableHighNote = state.comfortableHighNote,
                    comfortableLowMidi = state.comfortableLowMidi,
                    comfortableHighMidi = state.comfortableHighMidi,
                    voiceType = state.voiceType,
                    shortSample = state.shortSample,
                    onReset = viewModel::reset,
                    onApplyKey = onNavigateToTransposer,
                )
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun IdleContent(onStart: () -> Unit) {
    StudioPanel(accent = ElectricBlue) {
        Text(
            "Ready when you are",
            style = MaterialTheme.typography.headlineSmall.copy(color = TextWhite, fontWeight = FontWeight.ExtraBold),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Hum a song you know, or slide from your lowest note up to your highest comfortable one. " +
                "No steady note needed — the scan follows you.",
            style = MaterialTheme.typography.bodyLarge.copy(color = TextGray),
        )
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = StudioShape,
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
        ) {
            Icon(Icons.Default.Mic, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text("Start voice scan")
        }
    }
}

@Composable
private fun ScanningContent(
    currentNote: String,
    frequency: Float,
    liveLowNote: String,
    liveHighNote: String,
    liveLowMidi: Int,
    liveHighMidi: Int,
    elapsedMs: Int,
    waveform: StateFlow<FloatArray>,
    onFinish: () -> Unit,
    onCancel: () -> Unit,
) {
    val progress = (elapsedMs / 20_000f).coerceIn(0f, 1f)

    StudioPanel(accent = ElectricBlue) {
        Text(
            "Sing or hum your range",
            style = MaterialTheme.typography.titleLarge.copy(color = TextWhite, fontWeight = FontWeight.Bold),
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "Start low, slide up to your highest comfortable note.",
            style = MaterialTheme.typography.bodyMedium.copy(color = TextGray),
            modifier = Modifier.align(Alignment.CenterHorizontally),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        LiveWaveform(waveform)
        Spacer(Modifier.height(14.dp))
        Text(
            currentNote.ifEmpty { "--" },
            style = MaterialTheme.typography.displayMedium.copy(color = NeonCyan, fontWeight = FontWeight.ExtraBold),
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Text(
            if (frequency > 0) "%.1f Hz".format(frequency) else "Listening…",
            style = MaterialTheme.typography.bodyMedium.copy(color = TextGray),
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            LiveNoteChip("Lowest so far", liveLowNote, Modifier.weight(1f))
            LiveNoteChip("Highest so far", liveHighNote, Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        RangeBar(lowMidi = liveLowMidi, highMidi = liveHighMidi)
        Spacer(Modifier.height(12.dp))
        // Simple progress track toward the listening cap.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(StudioShape)
                .background(RaisedSurface),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(6.dp)
                    .clip(StudioShape)
                    .background(ElectricBlue),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Finishes by itself when you pause, or tap Finish when you're done.",
            style = MaterialTheme.typography.labelSmall.copy(color = TextGray),
            modifier = Modifier.align(Alignment.CenterHorizontally),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onFinish,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = StudioShape,
            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
        ) {
            Icon(Icons.Default.Stop, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text("Finish scan", color = Color(0xFF171207))
        }
        TextButton(onClick = onCancel, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Cancel scan", color = TextGray)
        }
    }
}

@Composable
private fun LiveWaveform(waveform: StateFlow<FloatArray>) {
    val samples by waveform.collectAsState()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp),
        shape = StudioShape,
        color = RaisedSurface,
        border = BorderStroke(1.dp, StrokeSubtle),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, ElectricBlue.copy(alpha = 0.12f)),
                    ),
                ),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                val centerY = size.height / 2f
                drawLine(
                    color = StrokeSubtle,
                    start = Offset(0f, centerY),
                    end = Offset(size.width, centerY),
                    strokeWidth = 1f,
                )
                if (samples.size < 2) return@Canvas

                val step = size.width / (samples.size - 1)
                val barWidth = (step * 0.42f).coerceAtLeast(1.5f)
                for (index in samples.indices) {
                    val amplitude = samples[index].coerceIn(0f, 1f)
                    if (amplitude < 0.02f) continue
                    val x = index * step
                    val halfHeight = centerY * amplitude
                    val color = lerp(
                        ElectricBlue,
                        NeonCyan,
                        index.toFloat() / (samples.size - 1),
                    )
                    drawLine(
                        color = color.copy(alpha = 0.16f),
                        start = Offset(x, centerY - halfHeight),
                        end = Offset(x, centerY + halfHeight),
                        strokeWidth = barWidth * 2.8f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = color,
                        start = Offset(x, centerY - halfHeight),
                        end = Offset(x, centerY + halfHeight),
                        strokeWidth = barWidth,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveNoteChip(label: String, note: String, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = StudioShape,
        color = RaisedSurface,
        border = BorderStroke(1.dp, StrokeSubtle),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(color = TextGray))
            Text(
                note.ifEmpty { "—" },
                style = MaterialTheme.typography.titleLarge.copy(
                    color = if (note.isEmpty()) TextGray else NeonCyan,
                    fontWeight = FontWeight.ExtraBold,
                ),
            )
        }
    }
}

@Composable
private fun ResultContent(
    lowNote: String,
    highNote: String,
    lowMidi: Int,
    highMidi: Int,
    comfortableLowNote: String,
    comfortableHighNote: String,
    comfortableLowMidi: Int,
    comfortableHighMidi: Int,
    voiceType: VoiceType?,
    shortSample: Boolean,
    onReset: () -> Unit,
    onApplyKey: (String) -> Unit,
) {
    val comfortableText = if (comfortableLowNote == comfortableHighNote) {
        comfortableLowNote
    } else {
        "$comfortableLowNote – $comfortableHighNote"
    }
    val fullText = if (lowNote == highNote) lowNote else "$lowNote – $highNote"

    StudioPanel(accent = NeonCyan) {
        Text(
            "Your voice",
            style = MaterialTheme.typography.headlineSmall.copy(color = TextWhite, fontWeight = FontWeight.ExtraBold),
        )
        Spacer(Modifier.height(14.dp))
        Surface(shape = StudioShape, color = RaisedSurface, border = BorderStroke(1.dp, StrokeSubtle)) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(
                    "Comfortable range",
                    style = MaterialTheme.typography.labelLarge.copy(color = TextGray),
                )
                Text(
                    comfortableText,
                    style = MaterialTheme.typography.displaySmall.copy(
                        color = NeonCyan,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Full range $fullText",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextGray),
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        RangeBar(
            lowMidi = lowMidi,
            highMidi = highMidi,
            comfortableLowMidi = comfortableLowMidi,
            comfortableHighMidi = comfortableHighMidi,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            RangeLegend(NeonCyan, "Comfortable")
            RangeLegend(ElectricBlue.copy(alpha = 0.35f), "Full range")
        }
        if (shortSample) {
            Spacer(Modifier.height(12.dp))
            Text(
                "Short sample — scan again and sing a little longer for a steadier result.",
                style = MaterialTheme.typography.bodyMedium.copy(color = TextGray),
            )
        }
        if (voiceType == null) {
            Spacer(Modifier.height(16.dp))
            Text(
                "That was a short range. Scan again and hum from your lowest note all the way up " +
                    "to your highest comfortable note to get a voice type and suggested keys.",
                style = MaterialTheme.typography.bodyMedium.copy(color = TextGray),
            )
        } else {
            Spacer(Modifier.height(16.dp))
            Surface(shape = StudioShape, color = RaisedSurface, border = BorderStroke(1.dp, StrokeSubtle)) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        voiceType.name,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            color = ElectricBlue,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                    )
                    Text(
                        voiceType.description,
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextGray),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Suggested keys for your voice",
                        style = MaterialTheme.typography.labelLarge.copy(color = TextWhite),
                    )
                    Spacer(Modifier.height(8.dp))
                    voiceType.bestKeys.chunked(3).forEach { rowKeys ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        ) {
                            rowKeys.forEach { key ->
                                StudioPillButton(key, { onApplyKey(key) }, NeonCyan, Modifier.weight(1f))
                            }
                            repeat(3 - rowKeys.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        StudioPillButton("Scan again", onReset, ElectricBlue, Modifier.fillMaxWidth())
    }
}

@Composable
private fun RangeLegend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.size(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(color = TextGray))
    }
}

@Composable
private fun RangeBar(
    lowMidi: Int,
    highMidi: Int,
    comfortableLowMidi: Int = lowMidi,
    comfortableHighMidi: Int = highMidi,
) {
    val minMidi = 36  // C2
    val maxMidi = 84  // C6
    val hasRange = lowMidi > 0 && highMidi > 0
    val startFraction = fractionOf(lowMidi, minMidi, maxMidi)
    val endFraction = fractionOf(highMidi, minMidi, maxMidi)
    val comfortStartFraction = fractionOf(comfortableLowMidi, minMidi, maxMidi)
    val comfortEndFraction = fractionOf(comfortableHighMidi, minMidi, maxMidi)

    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp),
        ) {
            val radius = size.height / 2f
            drawRoundRect(
                color = RaisedSurface,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(radius, radius),
            )
            if (hasRange) {
                val startX = size.width * startFraction
                val endX = size.width * endFraction
                drawRoundRect(
                    color = ElectricBlue.copy(alpha = 0.30f),
                    topLeft = Offset(startX, 0f),
                    size = Size((endX - startX).coerceAtLeast(size.height), size.height),
                    cornerRadius = CornerRadius(radius, radius),
                )
                val comfortStartX = size.width * comfortStartFraction
                val comfortEndX = size.width * comfortEndFraction
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(ElectricBlue, NeonCyan)),
                    topLeft = Offset(comfortStartX, 0f),
                    size = Size((comfortEndX - comfortStartX).coerceAtLeast(size.height), size.height),
                    cornerRadius = CornerRadius(radius, radius),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("C2", style = MaterialTheme.typography.labelSmall.copy(color = TextGray))
            Text("C6", style = MaterialTheme.typography.labelSmall.copy(color = TextGray))
        }
    }
}

private fun fractionOf(midi: Int, minMidi: Int, maxMidi: Int): Float =
    ((midi - minMidi).toFloat() / (maxMidi - minMidi)).coerceIn(0f, 1f)
