package com.fretmaster.ui.scale

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fretmaster.components.PermissionRationaleDialog
import com.fretmaster.components.rememberMicPermission

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScaleFinderScreen(
    onBack: () -> Unit,
    onNavigateToTransposer: (Int) -> Unit = {},
    viewModel: ScaleFinderViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val micPermission = rememberMicPermission()

    if (micPermission.showRationale) {
        PermissionRationaleDialog(
            onDismiss = { micPermission.dismissRationale() },
            onRequestAgain = { micPermission.requestPermission() },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Scale Finder") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(12.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (state.step) {
                ScanStep.IDLE -> IdleContent(onStart = {
                    if (micPermission.isGranted) viewModel.startScan()
                    else micPermission.requestPermission()
                })
                ScanStep.SCANNING_LOW -> ScanningContent(
                    phase = "low",
                    currentNote = state.currentNote,
                    frequency = state.currentFrequency,
                    elapsedMs = state.elapsedMs,
                    onStop = viewModel::stopScan,
                )
                ScanStep.SCANNING_HIGH -> ScanningContent(
                    phase = "high",
                    currentNote = state.currentNote,
                    frequency = state.currentFrequency,
                    elapsedMs = state.elapsedMs,
                    onStop = viewModel::stopScan,
                )
                ScanStep.COMPLETE -> ResultContent(
                    lowNote = state.lowNote,
                    highNote = state.highNote,
                    voiceType = state.voiceType,
                    onReset = viewModel::reset,
                    onApplyKey = { key ->
                        val offset = calculateOffsetForKey(key)
                        onNavigateToTransposer(offset)
                    },
                )
            }
        }
    }
}

@Composable
private fun IdleContent(onStart: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(32.dp))
        Text(
            text = "Find Your Vocal Range",
            style = MaterialTheme.typography.headlineMedium,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Sing your lowest and highest note\nfor the app to analyze your voice type.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(32.dp))
        Button(onClick = onStart) {
            Icon(Icons.Default.Mic, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text("Start Voice Scan")
        }
    }
}

@Composable
private fun ScanningContent(
    phase: String,
    currentNote: String,
    frequency: Float,
    elapsedMs: Int,
    onStop: () -> Unit,
) {
    val pulse by animateFloatAsState(
        targetValue = if (currentNote.isNotEmpty()) 1.15f else 1.0f,
        animationSpec = tween(300),
        label = "pulse",
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(16.dp))
        Text(
            text = if (phase == "low") "Sing your LOWEST note" else "Sing your HIGHEST note",
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Hold the note steady...",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(32.dp))

        Box(
            modifier = Modifier
                .size(140.dp)
                .scale(pulse)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.Mic,
                contentDescription = "Mic",
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = currentNote.ifEmpty { "—" },
            style = MaterialTheme.typography.headlineLarge,
        )

        if (frequency > 0) {
            Text(
                text = "%.1f Hz".format(frequency),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(8.dp))

        val progress = (elapsedMs / 7000f).coerceAtMost(1f)
        Text(
            text = "${(progress * 100).toInt()}%",
            style = MaterialTheme.typography.bodySmall,
        )

        Spacer(Modifier.height(24.dp))

        Button(onClick = onStop) {
            Icon(Icons.Default.Stop, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text("Done — Next Step")
        }
    }
}

@Composable
private fun ResultContent(
    lowNote: String,
    highNote: String,
    voiceType: com.fretmaster.data.model.VoiceType?,
    onReset: () -> Unit,
    onApplyKey: (String) -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(16.dp))
        Text("Your Vocal Range", style = MaterialTheme.typography.headlineMedium)

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Card(modifier = Modifier.weight(1f).padding(end = 4.dp)) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Low", style = MaterialTheme.typography.titleMedium)
                    Text(lowNote, style = MaterialTheme.typography.headlineLarge)
                }
            }
            Card(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("High", style = MaterialTheme.typography.titleMedium)
                    Text(highNote, style = MaterialTheme.typography.headlineLarge)
                }
            }
        }

        voiceType?.let { vt ->
            Spacer(Modifier.height(16.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Voice Type", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(vt.name, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        vt.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Best keys for you: ${vt.bestKeys.joinToString(", ")}",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "Tap a key to apply it in the Chord Transposer:",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                vt.bestKeys.forEach { key ->
                    Button(onClick = { onApplyKey(key) }) {
                        Text(key)
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Button(onClick = onReset) {
            Text("Scan Again")
        }
    }
}

private fun calculateOffsetForKey(targetKey: String): Int {
    val keys = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    val cIndex = keys.indexOf("C")
    val targetIndex = keys.indexOf(targetKey)
    if (targetIndex < 0) return 0
    return ((targetIndex - cIndex) % 12 + 12) % 12
}
