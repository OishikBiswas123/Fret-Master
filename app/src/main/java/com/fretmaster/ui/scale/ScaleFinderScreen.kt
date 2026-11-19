package com.fretmaster.ui.scale

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fretmaster.components.PermissionRationaleDialog
import com.fretmaster.components.StudioHeroPanel
import com.fretmaster.components.StudioPanel
import com.fretmaster.components.StudioPillButton
import com.fretmaster.components.StudioScreen
import com.fretmaster.components.StudioShape
import com.fretmaster.components.rememberMicPermission
import com.fretmaster.ui.theme.BrassGold
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.RaisedSurface
import com.fretmaster.ui.theme.StrokeSubtle
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite

@Composable
fun ScaleFinderScreen(onBack: () -> Unit, onNavigateToTransposer: (Int) -> Unit = {}, viewModel: ScaleFinderViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val micPermission = rememberMicPermission()

    if (micPermission.showRationale) {
        PermissionRationaleDialog(onDismiss = { micPermission.dismissRationale() }, onRequestAgain = { micPermission.requestPermission() })
    }

    StudioScreen(title = "Scale Finder", subtitle = "Find range and strong keys", accent = ElectricBlue, onBack = onBack) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 14.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            StudioHeroPanel("Voice scan", "Capture your lowest and highest note, then apply recommended keys to songs.", Icons.Default.GraphicEq, ElectricBlue)
            when (state.step) {
                ScanStep.IDLE -> IdleContent {
                    if (micPermission.isGranted) viewModel.startScan() else micPermission.requestPermission()
                }
                ScanStep.SCANNING_LOW -> ScanningContent("low", state.currentNote, state.currentFrequency, state.elapsedMs, viewModel::stopScan)
                ScanStep.SCANNING_HIGH -> ScanningContent("high", state.currentNote, state.currentFrequency, state.elapsedMs, viewModel::stopScan)
                ScanStep.COMPLETE -> ResultContent(state.lowNote, state.highNote, state.voiceType, viewModel::reset) { key -> onNavigateToTransposer(calculateOffsetForKey(key)) }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun IdleContent(onStart: () -> Unit) {
    StudioPanel(accent = ElectricBlue) {
        Text("Ready when you are", style = MaterialTheme.typography.headlineSmall.copy(color = TextWhite, fontWeight = FontWeight.ExtraBold))
        Spacer(Modifier.height(8.dp))
        Text("Sing your lowest comfortable note, then your highest. Keep it steady for a clean scan.", style = MaterialTheme.typography.bodyLarge.copy(color = TextGray))
        Spacer(Modifier.height(22.dp))
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(58.dp), shape = StudioShape, colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)) {
            Icon(Icons.Default.Mic, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text("Start Voice Scan")
        }
    }
}

@Composable
private fun ScanningContent(phase: String, currentNote: String, frequency: Float, elapsedMs: Int, onStop: () -> Unit) {
    val pulse by animateFloatAsState(targetValue = if (currentNote.isNotEmpty()) 1.12f else 1.0f, animationSpec = tween(300), label = "pulse")
    val progress = (elapsedMs / 7000f).coerceAtMost(1f)
    StudioPanel(accent = ElectricBlue) {
        Text(if (phase == "low") "Sing your lowest note" else "Sing your highest note", style = MaterialTheme.typography.titleLarge.copy(color = TextWhite, fontWeight = FontWeight.Bold), modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(22.dp))
        Box(modifier = Modifier.size(156.dp).scale(pulse).clip(CircleShape).background(Brush.radialGradient(listOf(ElectricBlue.copy(alpha = 0.42f), RaisedSurface))), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Mic, contentDescription = "Mic", modifier = Modifier.size(68.dp), tint = TextWhite)
        }
        Spacer(Modifier.height(16.dp))
        Text(currentNote.ifEmpty { "--" }, style = MaterialTheme.typography.displayMedium.copy(color = BrassGold, fontWeight = FontWeight.ExtraBold), modifier = Modifier.align(Alignment.CenterHorizontally))
        Text(if (frequency > 0) "%.1f Hz".format(frequency) else "Hold the note steady", style = MaterialTheme.typography.bodyMedium.copy(color = TextGray), modifier = Modifier.align(Alignment.CenterHorizontally))
        Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelLarge.copy(color = ElectricBlue), modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp))
        Spacer(Modifier.height(18.dp))
        Button(onClick = onStop, modifier = Modifier.fillMaxWidth().height(56.dp), shape = StudioShape, colors = ButtonDefaults.buttonColors(containerColor = BrassGold)) {
            Icon(Icons.Default.Stop, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text("Done - Next Step")
        }
    }
}

@Composable
private fun ResultContent(lowNote: String, highNote: String, voiceType: com.fretmaster.data.model.VoiceType?, onReset: () -> Unit, onApplyKey: (String) -> Unit) {
    StudioPanel(accent = BrassGold) {
        Text("Your vocal range", style = MaterialTheme.typography.headlineSmall.copy(color = TextWhite, fontWeight = FontWeight.ExtraBold))
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            NoteResult("Low", lowNote, Modifier.weight(1f))
            NoteResult("High", highNote, Modifier.weight(1f))
        }
        voiceType?.let { vt ->
            Spacer(Modifier.height(16.dp))
            Surface(shape = StudioShape, color = RaisedSurface, border = BorderStroke(1.dp, StrokeSubtle)) {
                Column(Modifier.padding(16.dp)) {
                    Text(vt.name, style = MaterialTheme.typography.headlineMedium.copy(color = ElectricBlue, fontWeight = FontWeight.ExtraBold))
                    Text(vt.description, style = MaterialTheme.typography.bodyMedium.copy(color = TextGray))
                    Spacer(Modifier.height(12.dp))
                    Text("Best keys", style = MaterialTheme.typography.labelLarge.copy(color = TextWhite))
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        vt.bestKeys.forEach { key -> StudioPillButton(key, { onApplyKey(key) }, BrassGold, Modifier.weight(1f)) }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        StudioPillButton("Scan Again", onReset, ElectricBlue, Modifier.fillMaxWidth())
    }
}

@Composable
private fun NoteResult(label: String, note: String, modifier: Modifier) {
    Surface(modifier = modifier, shape = StudioShape, color = RaisedSurface, border = BorderStroke(1.dp, StrokeSubtle)) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelLarge.copy(color = TextGray))
            Text(note, style = MaterialTheme.typography.displaySmall.copy(color = TextWhite, fontWeight = FontWeight.ExtraBold), textAlign = TextAlign.Center)
        }
    }
}

private fun calculateOffsetForKey(targetKey: String): Int {
    val keys = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    val targetIndex = keys.indexOf(targetKey)
    if (targetIndex < 0) return 0
    return ((targetIndex - keys.indexOf("C")) % 12 + 12) % 12
}
