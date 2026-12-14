package com.fretmaster.ui.circle

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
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
import com.fretmaster.components.StudioPillButton
import com.fretmaster.components.StudioScreen
import com.fretmaster.music.CircleKey
import com.fretmaster.music.KeyChord
import com.fretmaster.music.KeyMode
import com.fretmaster.music.Progression
import com.fretmaster.music.capoForSoundingKey
import com.fretmaster.music.circleKeyFor
import com.fretmaster.music.circleOfFifths
import com.fretmaster.music.diatonicChords
import com.fretmaster.music.fitCapoToVoice
import com.fretmaster.music.midiToNoteName
import com.fretmaster.music.progressionsFor
import com.fretmaster.music.relativeKey
import com.fretmaster.music.useFlatsForKey
import com.fretmaster.ui.theme.CardSurface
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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CircleOfFifthsScreen(
    onBack: () -> Unit,
    onApplyKey: (String) -> Unit,
    onOpenScaleFinder: () -> Unit,
    viewModel: CircleOfFifthsViewModel = viewModel(
        factory = CircleOfFifthsViewModel.Factory(
            androidx.compose.ui.platform.LocalContext.current.applicationContext as FretMasterApp,
        ),
    ),
) {
    val state by viewModel.state.collectAsState()
    val keys = remember { circleOfFifths() }
    val chords = remember(state.pitch, state.mode, state.useFlats) {
        diatonicChords(state.pitch, state.mode, state.useFlats)
    }
    val progressions = remember(state.mode) { progressionsFor(state.mode) }
    val keyName = remember(state.pitch, state.useFlats) {
        noteNameFor(state.pitch, state.useFlats)
    }
    val signature = remember(state.pitch, state.mode) {
        signatureFor(state.pitch, state.mode)
    }
    val relative = remember(state.pitch, state.mode) {
        val (pitch, mode) = relativeKey(state.pitch, state.mode)
        noteNameFor(pitch, useFlatsForKey(pitch, mode)) to mode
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
        title = "Circle of Fifths",
        subtitle = "Keys · progressions · capo",
        accent = NeonViolet,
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
                title = "$keyName ${if (state.mode == KeyMode.MAJOR) "major" else "minor"}",
                subtitle = "$signature · relative ${relative.first} ${if (relative.second == KeyMode.MAJOR) "major" else "minor"}",
                icon = Icons.Default.MusicNote,
                accent = NeonViolet,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioChip(
                    selected = state.mode == KeyMode.MAJOR,
                    onClick = { viewModel.setMode(KeyMode.MAJOR) },
                    label = "Major",
                    accent = NeonViolet,
                    modifier = Modifier.weight(1f),
                )
                StudioChip(
                    selected = state.mode == KeyMode.MINOR,
                    onClick = { viewModel.setMode(KeyMode.MINOR) },
                    label = "Minor",
                    accent = NeonPink,
                    modifier = Modifier.weight(1f),
                )
            }

            StudioPanel(accent = NeonViolet) {
                Text(
                    "Tap a key",
                    style = MaterialTheme.typography.headlineSmall.copy(color = TextWhite, fontWeight = FontWeight.ExtraBold),
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    "The outer ring is major, the inner ring is its relative minor.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                )
                Spacer(Modifier.height(8.dp))
                CircleWheel(
                    keys = keys,
                    selectedPitch = state.pitch,
                    selectedMode = state.mode,
                    accentOuter = NeonCyan,
                    accentInner = NeonPink,
                    onSelect = { pitch, mode -> viewModel.selectKey(pitch, mode) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(330.dp),
                )
            }

            StudioPanel(accent = ElectricBlue) {
                Text(
                    "Diatonic chords",
                    style = MaterialTheme.typography.headlineSmall.copy(color = TextWhite, fontWeight = FontWeight.ExtraBold),
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    "Tap a chord to hear it. The roman numerals show its role in the key.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                )
                Spacer(Modifier.height(12.dp))
                chords.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEachIndexed { index, chord ->
                            val degree = chords.indexOf(chord)
                            ChordTile(
                                chord = chord,
                                active = state.activeDegree == degree,
                                accent = NeonViolet,
                                onClick = { viewModel.playChord(chord) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(4 - row.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                    if (row != chords.chunked(4).last()) Spacer(Modifier.height(8.dp))
                }
            }

            StudioPanel(accent = NeonCyan) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Progressions",
                        style = MaterialTheme.typography.headlineSmall.copy(color = TextWhite, fontWeight = FontWeight.ExtraBold),
                        modifier = Modifier.weight(1f),
                    )
                    if (state.isPlaying) {
                        Text(
                            "PLAYING",
                            style = MaterialTheme.typography.labelSmall.copy(color = NeonCyan, fontWeight = FontWeight.Bold),
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    "Tap a progression to hear the chords in order.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                )
                Spacer(Modifier.height(12.dp))
                progressions.forEachIndexed { index, progression ->
                    val playing = state.playingProgression == progression.name
                    ProgressionRow(
                        progression = progression,
                        chords = chords,
                        playing = playing,
                        accent = if (state.mode == KeyMode.MAJOR) NeonCyan else NeonPink,
                        onClick = { viewModel.playProgression(progression) },
                    )
                    if (index < progressions.lastIndex) Spacer(Modifier.height(8.dp))
                }
            }

            CapoMatcherPanel(
                state = state,
                keyName = keyName,
                onApplyKey = onApplyKey,
                onOpenScaleFinder = onOpenScaleFinder,
            )

            StudioPillButton(
                text = "Open $keyName in Transposer",
                onClick = { onApplyKey(keyName) },
                accent = NeonViolet,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.AutoMirrored.Filled.ArrowForward,
            )
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun CircleWheel(
    keys: List<CircleKey>,
    selectedPitch: Int,
    selectedMode: KeyMode,
    accentOuter: Color,
    accentInner: Color,
    onSelect: (Int, KeyMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
    }
    val centrePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
    }

    Canvas(
        modifier = modifier.pointerInput(keys) {
            detectTapGestures { offset ->
                val centre = Offset(size.width / 2f, size.height / 2f)
                val outerRadius = min(size.width, size.height) / 2f - 26.dp.toPx()
                val innerRadius = outerRadius - 54.dp.toPx()
                val dx = offset.x - centre.x
                val dy = offset.y - centre.y
                val distance = hypot(dx, dy)
                val midRadius = (outerRadius + innerRadius) / 2f
                if (distance < innerRadius - 26.dp.toPx()) return@detectTapGestures
                val angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble()))
                val index = ((angle + 90.0) / 30.0).roundToInt().mod(12)
                val key = keys.getOrNull(index) ?: return@detectTapGestures
                if (distance >= midRadius) {
                    onSelect(key.pitch, KeyMode.MAJOR)
                } else {
                    onSelect((key.pitch + 9).mod(12), KeyMode.MINOR)
                }
            }
        },
    ) {
        val centre = Offset(size.width / 2f, size.height / 2f)
        val outerRadius = min(size.width, size.height) / 2f - 26.dp.toPx()
        val innerRadius = outerRadius - 54.dp.toPx()
        val outerCell = 20.dp.toPx()
        val innerCell = 16.dp.toPx()

        drawCircle(
            color = StrokeSubtle.copy(alpha = 0.45f),
            radius = outerRadius,
            center = centre,
            style = Stroke(width = 1.dp.toPx()),
        )
        drawCircle(
            color = StrokeSubtle.copy(alpha = 0.35f),
            radius = innerRadius,
            center = centre,
            style = Stroke(width = 1.dp.toPx()),
        )

        keys.forEachIndexed { index, key ->
            val angle = Math.toRadians(-90.0 + index * 30.0)
            val outerPosition = Offset(
                x = centre.x + (cos(angle) * outerRadius).toFloat(),
                y = centre.y + (sin(angle) * outerRadius).toFloat(),
            )
            val minorPitch = (key.pitch + 9).mod(12)
            val majorSelected = selectedMode == KeyMode.MAJOR && key.pitch == selectedPitch
            val minorSelected = selectedMode == KeyMode.MINOR && minorPitch == selectedPitch

            drawCircle(
                color = if (majorSelected) accentOuter.copy(alpha = 0.28f) else RaisedSurface.copy(alpha = 0.80f),
                radius = outerCell,
                center = outerPosition,
            )
            drawCircle(
                color = if (majorSelected) accentOuter else StrokeSubtle,
                radius = outerCell,
                center = outerPosition,
                style = Stroke(width = if (majorSelected) 2.dp.toPx() else 1.dp.toPx()),
            )
            labelPaint.color = if (majorSelected) accentOuter.toArgb() else TextWhite.toArgb()
            labelPaint.textSize = 14.sp.toPx()
            drawContext.canvas.nativeCanvas.drawText(
                key.name,
                outerPosition.x,
                outerPosition.y + labelPaint.textSize * 0.35f,
                labelPaint,
            )

            val innerPosition = Offset(
                x = centre.x + (cos(angle) * innerRadius).toFloat(),
                y = centre.y + (sin(angle) * innerRadius).toFloat(),
            )
            val minorName = minorNameFor(key)
            drawCircle(
                color = if (minorSelected) accentInner.copy(alpha = 0.26f) else CardSurface.copy(alpha = 0.85f),
                radius = innerCell,
                center = innerPosition,
            )
            drawCircle(
                color = if (minorSelected) accentInner else StrokeSubtle.copy(alpha = 0.85f),
                radius = innerCell,
                center = innerPosition,
                style = Stroke(width = if (minorSelected) 2.dp.toPx() else 1.dp.toPx()),
            )
            labelPaint.color = if (minorSelected) accentInner.toArgb() else TextDimGray.toArgb()
            labelPaint.textSize = 11.sp.toPx()
            drawContext.canvas.nativeCanvas.drawText(
                minorName,
                innerPosition.x,
                innerPosition.y + labelPaint.textSize * 0.35f,
                labelPaint,
            )
        }

        // Centre read-out.
        val majorKey = keys.firstOrNull { it.pitch == selectedPitch }
        val centreName = if (selectedMode == KeyMode.MAJOR) {
            majorKey?.name ?: noteNameFor(selectedPitch, false)
        } else {
            noteNameFor(selectedPitch, useFlatsForKey(selectedPitch, KeyMode.MINOR))
        }
        centrePaint.color = TextWhite.toArgb()
        centrePaint.textSize = 30.sp.toPx()
        val nameBaseline = centre.y - 4.dp.toPx()
        drawContext.canvas.nativeCanvas.drawText(centreName, centre.x, nameBaseline, centrePaint)
        centrePaint.color = if (selectedMode == KeyMode.MAJOR) accentOuter.toArgb() else accentInner.toArgb()
        centrePaint.textSize = 10.sp.toPx()
        centrePaint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        drawContext.canvas.nativeCanvas.drawText(
            if (selectedMode == KeyMode.MAJOR) "MAJOR" else "MINOR",
            centre.x,
            nameBaseline + 18.dp.toPx(),
            centrePaint,
        )
        centrePaint.typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }
}

@Composable
private fun ChordTile(
    chord: KeyChord,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (active) accent.copy(alpha = 0.24f) else RaisedSurface.copy(alpha = 0.55f),
        border = BorderStroke(
            1.dp,
            if (active) accent.copy(alpha = 0.95f) else StrokeSubtle.copy(alpha = 0.85f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                chord.name,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = TextWhite,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            Text(
                chord.roman,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (active) accent else TextGray,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ProgressionRow(
    progression: Progression,
    chords: List<KeyChord>,
    playing: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (playing) accent.copy(alpha = 0.16f) else RaisedSurface.copy(alpha = 0.50f))
            .border(
                1.dp,
                if (playing) accent.copy(alpha = 0.85f) else StrokeSubtle.copy(alpha = 0.80f),
                RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = if (playing) 0.30f else 0.14f))
                .border(1.dp, accent.copy(alpha = 0.65f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (playing) Icons.Default.Stop else Icons.Default.PlayArrow,
                contentDescription = if (playing) "Stop" else "Play ${progression.name}",
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                progression.name,
                style = MaterialTheme.typography.titleSmall.copy(color = TextWhite, fontWeight = FontWeight.Bold),
            )
            Text(
                progression.degrees.mapNotNull { chords.getOrNull(it)?.name }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall.copy(color = if (playing) accent else TextGray),
            )
        }
        Text(
            progression.degrees.size.toString(),
            style = MaterialTheme.typography.labelSmall.copy(color = TextDimGray),
        )
    }
}

@Composable
private fun CapoMatcherPanel(
    state: CircleOfFifthsState,
    keyName: String,
    onApplyKey: (String) -> Unit,
    onOpenScaleFinder: () -> Unit,
) {
    StudioPanel(accent = NeonMint) {
        Text(
            "Capo & key matcher",
            style = MaterialTheme.typography.headlineSmall.copy(color = TextWhite, fontWeight = FontWeight.ExtraBold),
        )
        Spacer(Modifier.height(3.dp))
        Text(
            "Uses the comfortable range saved by the Scale Finder.",
            style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
        )
        Spacer(Modifier.height(12.dp))
        val low = state.vocalLowMidi
        val high = state.vocalHighMidi
        if (low == null || high == null) {
            Text(
                "Scan your voice once to unlock capo suggestions.",
                style = MaterialTheme.typography.bodyMedium.copy(color = TextGray),
            )
            Spacer(Modifier.height(10.dp))
            StudioPillButton(
                text = "Find my vocal range",
                onClick = onOpenScaleFinder,
                accent = NeonMint,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Default.Mic,
            )
            return@StudioPanel
        }

        val fit = remember(low, high, state.useFlats) {
            fitCapoToVoice(low, high, state.useFlats)
        }
        val currentKeyCapo = remember(state.pitch, state.useFlats) {
            capoForSoundingKey(state.pitch, state.useFlats)
        }

        Text(
            "Your comfortable range",
            style = MaterialTheme.typography.labelLarge.copy(color = TextGray),
        )
        Text(
            "${midiToNoteName(low)} – ${midiToNoteName(high)}",
            style = MaterialTheme.typography.titleMedium.copy(color = TextWhite, fontWeight = FontWeight.Bold),
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CapoFact(
                title = "Best for your voice",
                value = fit.soundingKey,
                detail = "${fit.shapeKey} shapes · capo ${fit.capo}",
                accent = NeonMint,
                modifier = Modifier.weight(1f),
            )
            CapoFact(
                title = "This key",
                value = keyName,
                detail = "${currentKeyCapo.first} shapes · capo ${currentKeyCapo.second}",
                accent = NeonCyan,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StudioPillButton(
                text = "Use ${fit.soundingKey}",
                onClick = { onApplyKey(fit.soundingKey) },
                accent = NeonMint,
                modifier = Modifier.weight(1f),
                icon = Icons.Default.MusicNote,
            )
            StudioPillButton(
                text = "Re-scan",
                onClick = onOpenScaleFinder,
                accent = NeonCyan,
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Mic,
            )
        }
    }
}

@Composable
private fun CapoFact(
    title: String,
    value: String,
    detail: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.10f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(10.dp),
    ) {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(color = accent, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
        Text(
            value,
            style = MaterialTheme.typography.headlineSmall.copy(color = TextWhite, fontWeight = FontWeight.ExtraBold),
        )
        Text(
            detail,
            style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
            maxLines = 1,
        )
    }
}

private fun noteNameFor(pitch: Int, useFlats: Boolean): String {
    val names = if (useFlats) com.fretmaster.music.FLAT_NAMES else com.fretmaster.music.NOTE_NAMES
    return names[pitch.mod(12)]
}

private fun minorNameFor(major: CircleKey): String {
    val pitch = (major.pitch + 9).mod(12)
    val names = if (major.useFlats) com.fretmaster.music.FLAT_NAMES else com.fretmaster.music.NOTE_NAMES
    return names[pitch]
}

private fun signatureFor(pitch: Int, mode: KeyMode): String {
    val majorPitch = if (mode == KeyMode.MAJOR) pitch else (pitch + 3).mod(12)
    return circleKeyFor(majorPitch).signature
}
