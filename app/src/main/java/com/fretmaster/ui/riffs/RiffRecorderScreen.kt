package com.fretmaster.ui.riffs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fretmaster.FretMasterApp
import com.fretmaster.audio.WavCodec
import com.fretmaster.components.PermissionRationaleDialog
import com.fretmaster.components.StudioHeroPanel
import com.fretmaster.components.StudioIconButton
import com.fretmaster.components.StudioPanel
import com.fretmaster.components.StudioPillButton
import com.fretmaster.components.StudioScreen
import com.fretmaster.components.StudioSmallShape
import com.fretmaster.components.rememberMicPermission
import com.fretmaster.data.repository.RiffTake
import com.fretmaster.ui.theme.CardSurface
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
import java.util.Locale

@Composable
fun RiffRecorderScreen(
    onBack: () -> Unit,
    viewModel: RiffRecorderViewModel = viewModel(
        factory = RiffRecorderViewModel.Factory(
            LocalContext.current.applicationContext as FretMasterApp,
        ),
    ),
) {
    val state by viewModel.state.collectAsState()
    val permission = rememberMicPermission()
    val lifecycleOwner = LocalLifecycleOwner.current
    var takeToDelete by remember { mutableStateOf<RiffTake?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) viewModel.stopAll()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopAll()
        }
    }

    StudioScreen(
        title = "Riff Recorder",
        subtitle = "Catch ideas fast",
        accent = NeonCyan,
        onBack = onBack,
        actions = {
            if (state.isRecording || state.playingId != null) {
                StudioIconButton(
                    icon = Icons.Default.Stop,
                    contentDescription = "Stop audio",
                    accent = NeonPink,
                    onClick = viewModel::stopAll,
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
                title = "Record the idea",
                subtitle = "One tap to capture a riff, one tap to hear it back.",
                icon = Icons.Default.Mic,
                accent = NeonCyan,
            )

            if (!permission.isGranted) {
                MicrophonePanel(onRequest = permission.requestPermission)
            } else {
                RecorderPanel(
                    state = state,
                    onToggleRecording = {
                        if (state.isRecording) viewModel.stopRecording() else viewModel.startRecording()
                    },
                    onDismissError = viewModel::clearError,
                )
            }

            TakesPanel(
                takes = state.takes,
                playingId = state.playingId,
                onPlay = viewModel::playTake,
                onDelete = { takeToDelete = it },
            )

            Text(
                text = "Takes live inside FretMaster only. Deleting one removes the file from this phone.",
                style = MaterialTheme.typography.bodySmall.copy(color = TextDimGray),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
            Spacer(Modifier.height(16.dp))
        }
    }

    if (permission.showRationale) {
        PermissionRationaleDialog(
            permanentlyDenied = permission.isPermanentlyDenied,
            onDismiss = permission.dismissRationale,
            onRequestAgain = {
                permission.dismissRationale()
                permission.requestPermission()
            },
            onOpenSettings = {
                permission.dismissRationale()
                permission.openSettings()
            },
        )
    }

    takeToDelete?.let { take ->
        AlertDialog(
            onDismissRequest = { takeToDelete = null },
            containerColor = CardSurface,
            title = { Text("Delete this take?", color = TextWhite) },
            text = {
                Text(
                    "The recording from ${take.displayName} will be removed from your phone. This cannot be undone.",
                    color = TextGray,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteTake(take)
                        takeToDelete = null
                    }
                ) {
                    Text("Delete", color = NeonPink, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { takeToDelete = null }) {
                    Text("Keep", color = TextGray)
                }
            },
        )
    }
}

@Composable
private fun MicrophonePanel(onRequest: () -> Unit) {
    StudioPanel(accent = NeonCoral) {
        Text(
            text = "Microphone needed",
            style = MaterialTheme.typography.titleMedium.copy(
                color = TextWhite,
                fontWeight = FontWeight.Bold,
            ),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "FretMaster records through the microphone. Audio is only saved when you press record, and it never leaves this device.",
            style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
        )
        Spacer(Modifier.height(12.dp))
        StudioPillButton(
            text = "Allow microphone",
            onClick = onRequest,
            accent = NeonCoral,
            icon = Icons.Default.Mic,
        )
    }
}

@Composable
private fun RecorderPanel(
    state: RiffRecorderState,
    onToggleRecording: () -> Unit,
    onDismissError: () -> Unit,
) {
    StudioPanel(accent = if (state.isRecording) NeonPink else NeonCyan) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(
                        (if (state.isRecording) NeonPink else NeonCoral).copy(alpha = 0.16f),
                    )
                    .border(
                        1.dp,
                        (if (state.isRecording) NeonPink else NeonCoral).copy(alpha = 0.55f),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                        .background(if (state.isRecording) NeonPink else NeonCoral)
                        .clickable(enabled = !state.isFinalizing, onClick = onToggleRecording),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (state.isRecording) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = if (state.isRecording) "Stop recording" else "Start recording",
                        tint = Color(0xFF14100E),
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = WavCodec.formatDuration(state.elapsedMs),
            style = MaterialTheme.typography.displaySmall.copy(
                color = if (state.isRecording) NeonPink else TextWhite,
                fontWeight = FontWeight.ExtraBold,
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = when {
                state.isRecording -> "Recording · tap stop to keep this take"
                state.isFinalizing -> "Saving take…"
                else -> "Up to 5 minutes per take"
            },
            style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(12.dp))
        LevelMeter(state.level, active = state.isRecording)

        state.error?.let { message ->
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall.copy(color = NeonCoral),
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onDismissError) {
                    Text("Dismiss", color = NeonCyan)
                }
            }
        }
    }
}

@Composable
private fun LevelMeter(level: Float, active: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(20.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        repeat(METER_BARS) { index ->
            val threshold = (index + 1).toFloat() / METER_BARS
            val lit = active && level >= threshold
            val color = when {
                !lit -> StrokeSubtle.copy(alpha = 0.45f)
                index >= METER_BARS - 4 -> NeonCoral
                index >= METER_BARS - 8 -> NeonCyan
                else -> NeonMint
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(color),
            )
        }
    }
}

@Composable
private fun TakesPanel(
    takes: List<RiffTake>,
    playingId: String?,
    onPlay: (RiffTake) -> Unit,
    onDelete: (RiffTake) -> Unit,
) {
    StudioPanel(accent = NeonViolet) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "TAKES",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = NeonViolet,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                ),
                modifier = Modifier.weight(1f),
            )
            Text(
                text = takes.size.toString().padStart(2, '0'),
                style = MaterialTheme.typography.labelSmall.copy(color = TextDimGray),
            )
        }
        Spacer(Modifier.height(8.dp))

        if (takes.isEmpty()) {
            Text(
                text = "No takes yet. Record your first idea above and it will appear here.",
                style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                modifier = Modifier.padding(vertical = 8.dp),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                takes.forEach { take ->
                    TakeRow(
                        take = take,
                        isPlaying = playingId == take.id,
                        onPlay = { onPlay(take) },
                        onDelete = { onDelete(take) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TakeRow(
    take: RiffTake,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onDelete: () -> Unit,
) {
    val accent = if (isPlaying) NeonMint else NeonCyan
    Surface(
        onClick = onPlay,
        shape = StudioSmallShape,
        color = RaisedSurface.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, if (isPlaying) accent.copy(alpha = 0.75f) else StrokeSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Stop take" else "Play take",
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
            ) {
                Text(
                    text = take.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Text(
                    text = "${WavCodec.formatDuration(take.durationMs)} · ${fileSize(take)}",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete take",
                    tint = NeonPink,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

private fun fileSize(take: RiffTake): String {
    val bytes = take.file.length()
    return if (bytes >= 1_048_576L) {
        String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
    } else {
        String.format(Locale.US, "%.0f KB", bytes / 1024.0)
    }
}

private const val METER_BARS = 24
