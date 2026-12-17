package com.fretmaster.ui.slowdown

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fretmaster.FretMasterApp
import com.fretmaster.audio.WavCodec
import com.fretmaster.components.StudioHeroPanel
import com.fretmaster.components.StudioIconButton
import com.fretmaster.components.StudioPanel
import com.fretmaster.components.StudioPillButton
import com.fretmaster.components.StudioScreen
import com.fretmaster.components.StudioSmallShape
import com.fretmaster.data.repository.RiffTake
import com.fretmaster.music.MAX_PRACTICE_SPEED
import com.fretmaster.music.MIN_PRACTICE_SPEED
import com.fretmaster.music.formatPitchChip
import com.fretmaster.music.formatPitchSemitones
import com.fretmaster.music.formatPracticeSpeed
import com.fretmaster.ui.theme.ElectricBlue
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
fun SlowDownerScreen(
    onBack: () -> Unit,
    initialTakeId: String? = null,
    viewModel: SlowDownViewModel = viewModel(
        factory = SlowDownViewModel.Factory(
            LocalContext.current.applicationContext as FretMasterApp,
        ),
    ),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var initialApplied by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.takes, initialTakeId) {
        if (initialApplied || initialTakeId == null) return@LaunchedEffect
        val take = state.takes.firstOrNull { it.id == initialTakeId } ?: return@LaunchedEffect
        initialApplied = true
        viewModel.loadTake(take)
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.loadUri(context, uri)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) viewModel.stopPlayback()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopPlayback()
        }
    }

    StudioScreen(
        title = "Slow Downer",
        subtitle = "Tempo & pitch lab",
        accent = NeonViolet,
        onBack = onBack,
        actions = {
            if (state.isPlaying) {
                StudioIconButton(
                    icon = Icons.Default.Stop,
                    contentDescription = "Stop playback",
                    accent = NeonPink,
                    onClick = viewModel::stopPlayback,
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
                title = "Learn it by ear",
                subtitle = "Loop a part, then bend tempo and pitch independently until it clicks.",
                icon = Icons.Default.Speed,
                accent = NeonViolet,
            )

            ImportPanel(
                onPick = { picker.launch(arrayOf("audio/*")) },
                loadedName = if (state.sourceKey?.startsWith("uri:") == true) state.sourceName else null,
            )

            if (state.isLoading) {
                Text(
                    text = "Opening audio…",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }

            state.sourceName?.let { name ->
                PlayerPanel(
                    state = state,
                    onToggle = viewModel::togglePlayback,
                    onSpeed = viewModel::setSpeed,
                    onPitch = viewModel::setPitch,
                    onReset = viewModel::resetTempoAndPitch,
                    onToggleLoop = viewModel::toggleLoop,
                    onSeek = viewModel::seekTo,
                    onDismissError = viewModel::clearError,
                    sourceName = name,
                )
            }

            TakesPanel(
                takes = state.takes,
                activeKey = state.sourceKey,
                onLoad = viewModel::loadTake,
            )

            Text(
                text = "Tempo runs 0.5×–2× and pitch shifts ±12 semitones, independently. Extreme settings can sound synthetic.",
                style = MaterialTheme.typography.bodySmall.copy(color = TextDimGray),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ImportPanel(onPick: () -> Unit, loadedName: String?) {
    StudioPanel(accent = ElectricBlue) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "AUDIO FILE",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = ElectricBlue,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                ),
                modifier = Modifier.weight(1f),
            )
            if (loadedName != null) {
                Icon(
                    Icons.Default.GraphicEq,
                    contentDescription = null,
                    tint = NeonMint,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (loadedName != null) {
                "Loaded: $loadedName"
            } else {
                "Bring in a song, a lesson recording, or a backing track from this phone."
            },
            style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
            maxLines = 2,
        )
        Spacer(Modifier.height(12.dp))
        StudioPillButton(
            text = if (loadedName != null) "Choose another file" else "Choose audio file",
            onClick = onPick,
            accent = ElectricBlue,
            icon = Icons.Default.FolderOpen,
        )
    }
}

@Composable
private fun PlayerPanel(
    state: SlowDownState,
    onToggle: () -> Unit,
    onSpeed: (Float) -> Unit,
    onPitch: (Int) -> Unit,
    onReset: () -> Unit,
    onToggleLoop: () -> Unit,
    onSeek: (Long) -> Unit,
    onDismissError: () -> Unit,
    sourceName: String,
) {
    StudioPanel(accent = NeonViolet) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = sourceName,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = TextWhite,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            if (state.speed != 1f || state.pitchSemitones != 0) {
                TextButton(onClick = onReset) {
                    Text("Reset", color = NeonCyan)
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(NeonViolet.copy(alpha = 0.16f))
                    .border(1.dp, NeonViolet.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(NeonViolet)
                        .clickable(enabled = state.isLoaded, onClick = onToggle),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (state.isPlaying) "Pause" else "Play",
                        tint = Color(0xFF120C1E),
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        SpeedScrubber(
            positionMs = state.positionMs,
            durationMs = state.durationMs,
            enabled = state.isLoaded && state.durationMs > 0,
            onSeek = onSeek,
        )

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "TEMPO",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = TextDimGray,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                ),
                modifier = Modifier.weight(1f),
            )
            Text(
                text = formatPracticeSpeed(state.speed),
                style = MaterialTheme.typography.headlineSmall.copy(
                    color = NeonCyan,
                    fontWeight = FontWeight.ExtraBold,
                ),
            )
        }

        Slider(
            value = state.speed,
            onValueChange = onSpeed,
            valueRange = MIN_PRACTICE_SPEED..MAX_PRACTICE_SPEED,
            steps = 29,
            colors = SliderDefaults.colors(
                thumbColor = NeonCyan,
                activeTrackColor = NeonCyan.copy(alpha = 0.8f),
                inactiveTrackColor = StrokeSubtle.copy(alpha = 0.7f),
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            SlowDownViewModel.SPEED_STEPS.forEach { speed ->
                SpeedChip(
                    label = formatPracticeSpeed(speed),
                    onClick = { onSpeed(speed) },
                    accent = NeonCyan,
                    selected = kotlin.math.abs(state.speed - speed) < 0.001f,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "PITCH",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = TextDimGray,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                ),
                modifier = Modifier.weight(1f),
            )
            Text(
                text = formatPitchSemitones(state.pitchSemitones),
                style = MaterialTheme.typography.headlineSmall.copy(
                    color = NeonPink,
                    fontWeight = FontWeight.ExtraBold,
                ),
            )
        }

        Slider(
            value = state.pitchSemitones.toFloat(),
            onValueChange = { onPitch(kotlin.math.round(it).toInt()) },
            valueRange = -12f..12f,
            steps = 23,
            colors = SliderDefaults.colors(
                thumbColor = NeonPink,
                activeTrackColor = NeonPink.copy(alpha = 0.8f),
                inactiveTrackColor = StrokeSubtle.copy(alpha = 0.7f),
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            SlowDownViewModel.PITCH_STEPS.forEach { pitch ->
                SpeedChip(
                    label = formatPitchChip(pitch),
                    onClick = { onPitch(pitch) },
                    accent = NeonPink,
                    selected = state.pitchSemitones == pitch,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Surface(
            onClick = onToggleLoop,
            shape = StudioSmallShape,
            color = if (state.loop) NeonMint.copy(alpha = 0.14f) else RaisedSurface.copy(alpha = 0.6f),
            border = BorderStroke(
                1.dp,
                if (state.loop) NeonMint.copy(alpha = 0.55f) else StrokeSubtle,
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Default.Loop,
                    contentDescription = null,
                    tint = if (state.loop) NeonMint else TextDimGray,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = "Loop the section",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = if (state.loop) TextWhite else TextGray,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (state.loop) "ON" else "OFF",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (state.loop) NeonMint else TextDimGray,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }

        state.error?.let { message ->
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall.copy(color = NeonPink),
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
private fun SpeedScrubber(
    positionMs: Long,
    durationMs: Long,
    enabled: Boolean,
    onSeek: (Long) -> Unit,
) {
    var scrub by remember { mutableStateOf<Float?>(null) }
    val fraction = when {
        scrub != null -> scrub!!
        durationMs > 0 -> (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
        else -> 0f
    }

    Slider(
        value = fraction,
        onValueChange = { scrub = it },
        onValueChangeFinished = {
            scrub?.let { value -> onSeek((value * durationMs).toLong()) }
            scrub = null
        },
        enabled = enabled,
        colors = SliderDefaults.colors(
            thumbColor = NeonMint,
            activeTrackColor = NeonMint.copy(alpha = 0.8f),
            inactiveTrackColor = StrokeSubtle.copy(alpha = 0.7f),
        ),
    )
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = WavCodec.formatDuration(positionMs),
            style = MaterialTheme.typography.labelSmall.copy(color = TextDimGray),
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = WavCodec.formatDuration(durationMs),
            style = MaterialTheme.typography.labelSmall.copy(color = TextDimGray),
        )
    }
}

@Composable
private fun SpeedChip(
    label: String,
    onClick: () -> Unit,
    accent: Color,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.22f) else RaisedSurface.copy(alpha = 0.55f))
            .border(1.dp, if (selected) accent.copy(alpha = 0.7f) else StrokeSubtle, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = if (selected) TextWhite else TextGray,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TakesPanel(
    takes: List<RiffTake>,
    activeKey: String?,
    onLoad: (RiffTake) -> Unit,
) {
    StudioPanel(accent = NeonCyan) {
        Text(
            text = "YOUR TAKES",
            style = MaterialTheme.typography.labelSmall.copy(
                color = NeonCyan,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
            ),
        )
        Spacer(Modifier.height(6.dp))
        if (takes.isEmpty()) {
            Text(
                text = "Recorded riffs appear here. Record one in the Riff Recorder, then stretch its tempo or shift its pitch.",
                style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                takes.forEach { take ->
                    val active = activeKey == "take:${take.id}"
                    Surface(
                        onClick = { onLoad(take) },
                        shape = StudioSmallShape,
                        color = RaisedSurface.copy(alpha = 0.78f),
                        border = BorderStroke(
                            1.dp,
                            if (active) NeonCyan.copy(alpha = 0.75f) else StrokeSubtle,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = if (active) NeonCyan else TextDimGray,
                                modifier = Modifier.size(18.dp),
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 10.dp),
                            ) {
                                Text(
                                    text = take.displayName,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = TextWhite,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    maxLines = 1,
                                )
                                Text(
                                    text = WavCodec.formatDuration(take.durationMs),
                                    style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                                )
                            }
                            Text(
                                text = if (active) "LOADED" else "LOAD",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (active) NeonCyan else TextDimGray,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}
