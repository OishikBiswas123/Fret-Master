package com.fretmaster.ui.tuner

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fretmaster.FretMasterApp
import com.fretmaster.R
import com.fretmaster.audio.TunerStatus
import com.fretmaster.components.PermissionRationaleDialog
import com.fretmaster.components.SegmentedTabs
import com.fretmaster.components.StudioChip
import com.fretmaster.components.StudioPanel
import com.fretmaster.components.StudioScreen
import com.fretmaster.components.StudioShape
import com.fretmaster.components.rememberMicPermission
import com.fretmaster.data.model.GuitarStringDef
import com.fretmaster.data.model.TunerInstrument
import com.fretmaster.ui.theme.BrassGold
import com.fretmaster.ui.theme.FretGreen
import com.fretmaster.ui.theme.RaisedSurface
import com.fretmaster.ui.theme.StrokeSubtle
import com.fretmaster.ui.theme.TextDimGray
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite

private val AcousticGlow = Color(0xFFC77DFF)
private val ElectricGlow = Color(0xFF5AD1FF)
private val BassGlow = Color(0xFF9A6BFF)
private val UkuleleGlow = Color(0xFFFF7AB6)

private fun accentFor(state: TunerUiState): Color = when (state.instrument) {
    TunerInstrument.GUITAR ->
        if (state.body == GuitarBody.ELECTRIC) ElectricGlow else AcousticGlow
    TunerInstrument.BASS -> BassGlow
    TunerInstrument.UKULELE -> UkuleleGlow
}

@Composable
fun TunerScreen(
    onBack: () -> Unit,
    viewModel: TunerViewModel = viewModel(
        factory = TunerViewModel.Factory(LocalContext.current.applicationContext as FretMasterApp),
    ),
) {
    val state by viewModel.state.collectAsState()
    val waveform by viewModel.waveform.collectAsState()
    val micPermission = rememberMicPermission()
    val lifecycleOwner = LocalLifecycleOwner.current
    var askedForPermission by remember { mutableStateOf(false) }

    // Hands-free: start as soon as permission is available.
    LaunchedEffect(micPermission.isGranted) {
        if (micPermission.isGranted) viewModel.startTuner()
    }

    // Ask once when the tuner is opened; the rationale dialog handles denial.
    LaunchedEffect(Unit) {
        if (!micPermission.isGranted && !askedForPermission) {
            askedForPermission = true
            micPermission.requestPermission()
        }
    }

    // Release the microphone when the app is backgrounded or the tuner is left.
    val micGranted by rememberUpdatedState(micPermission.isGranted)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (micGranted) viewModel.startTuner()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> viewModel.stopTuner()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopTuner()
        }
    }

    if (micPermission.showRationale) {
        PermissionRationaleDialog(
            permanentlyDenied = micPermission.isPermanentlyDenied,
            onDismiss = { micPermission.dismissRationale() },
            onRequestAgain = { micPermission.requestPermission() },
            onOpenSettings = micPermission.openSettings,
        )
    }

    val accent = accentFor(state)
    val subtitle = when (state.instrument) {
        TunerInstrument.GUITAR ->
            if (state.body == GuitarBody.ELECTRIC) "Electric · Standard" else "Acoustic · Standard"
        TunerInstrument.BASS -> "Bass · E A D G"
        TunerInstrument.UKULELE -> "Ukulele · High-G"
    }

    StudioScreen(
        title = "Tuner",
        subtitle = subtitle,
        accent = accent,
        onBack = onBack,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SegmentedTabs(
                    items = TunerInstrument.entries.map { it.title },
                    selectedIndex = state.instrument.ordinal,
                    accent = accent,
                    onSelect = { index -> viewModel.setInstrument(TunerInstrument.entries[index]) },
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    if (maxWidth < 380.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            InstrumentBodySelector(
                                instrument = state.instrument,
                                body = state.body,
                                accent = accent,
                                onBodySelect = viewModel::setBody,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                ModeChips(
                                    mode = state.mode,
                                    accent = accent,
                                    onSelect = viewModel::setMode,
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            InstrumentBodySelector(
                                instrument = state.instrument,
                                body = state.body,
                                accent = accent,
                                onBodySelect = viewModel::setBody,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            ModeChips(
                                mode = state.mode,
                                accent = accent,
                                onSelect = viewModel::setMode,
                            )
                        }
                    }
                }

                TunerReadout(
                    state = state,
                    accent = accent,
                    waveform = waveform,
                    permissionGranted = micPermission.isGranted,
                    onEnableMic = {
                        if (micPermission.isPermanentlyDenied) micPermission.openSettings()
                        else micPermission.requestPermission()
                    },
                )

                TunerStage(
                    state = state,
                    accent = accent,
                    onPegClick = viewModel::playReference,
                    onResetProgress = viewModel::resetTunedStrings,
                )

                if (state.error.isNotBlank()) {
                    StudioPanel(accent = MaterialTheme.colorScheme.error) {
                        Text(
                            text = state.error,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun BodyTabs(
    body: GuitarBody,
    accent: Color,
    onSelect: (GuitarBody) -> Unit,
    modifier: Modifier = Modifier,
) {
    SegmentedTabs(
        items = listOf("Acoustic", "Electric"),
        selectedIndex = if (body == GuitarBody.ACOUSTIC) 0 else 1,
        accent = accent,
        onSelect = { onSelect(if (it == 0) GuitarBody.ACOUSTIC else GuitarBody.ELECTRIC) },
        modifier = modifier,
    )
}

@Composable
private fun InstrumentBodySelector(
    instrument: TunerInstrument,
    body: GuitarBody,
    accent: Color,
    onBodySelect: (GuitarBody) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (instrument == TunerInstrument.GUITAR) {
        BodyTabs(
            body = body,
            accent = accent,
            onSelect = onBodySelect,
            modifier = modifier,
        )
    } else {
        Text(
            text = when (instrument) {
                TunerInstrument.BASS -> "4-string bass"
                TunerInstrument.UKULELE -> "High-G ukulele"
                TunerInstrument.GUITAR -> ""
            },
            style = MaterialTheme.typography.labelMedium.copy(color = TextDimGray),
            modifier = modifier,
        )
    }
}

@Composable
private fun ModeChips(
    mode: TunerMode,
    accent: Color,
    onSelect: (TunerMode) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        StudioChip(
            selected = mode == TunerMode.AUTO,
            onClick = { onSelect(TunerMode.AUTO) },
            label = "Auto",
            accent = accent,
        )
        Spacer(Modifier.width(4.dp))
        StudioChip(
            selected = mode == TunerMode.MANUAL,
            onClick = { onSelect(TunerMode.MANUAL) },
            label = "Manual",
            accent = accent,
        )
    }
}

@Composable
private fun TunerReadout(
    state: TunerUiState,
    accent: Color,
    waveform: FloatArray,
    permissionGranted: Boolean,
    onEnableMic: () -> Unit,
) {
    val reading = state.reading
    val reference = state.referencePlaying
    val active = reading != null && reference == null
    val inTune = active && reading?.status == TunerStatus.IN_TUNE
    val allTuned = state.allTuned && (reading == null || reading.status == TunerStatus.IN_TUNE)
    val note = reference
        ?: state.activeString?.label
        ?: reading?.noteName
        ?: "–"
    val stringNumber = state.strings.indexOfFirst { it.label == state.activeString?.label } + 1
    val cents = reading?.cents

    val statusText = when {
        !permissionGranted -> "Microphone off"
        reference != null -> "Playing $reference"
        reading == null -> when {
            allTuned -> "All tuned"
            state.isListening -> "Listening…"
            else -> ""
        }
        reading.status == TunerStatus.IN_TUNE -> if (allTuned) "All tuned" else "In tune"
        reading.status == TunerStatus.LOW -> "Tune up"
        else -> "Tune down"
    }
    val statusColor = when {
        !permissionGranted -> TextDimGray
        reference != null -> accent
        inTune || (reading == null && allTuned) -> FretGreen
        reading == null -> TextDimGray
        else -> BrassGold
    }
    val centsColor = when {
        !active -> TextDimGray
        inTune -> FretGreen
        kotlin.math.abs(cents ?: 0f) <= 10f -> BrassGold
        else -> accent
    }

    StudioPanel(accent = accent) {
        Column {
            Row(
                modifier = Modifier.height(64.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.width(92.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.displaySmall.copy(
                            color = when {
                                reference != null -> accent
                                inTune || allTuned -> FretGreen
                                !active -> TextDimGray
                                else -> TextWhite
                            },
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        maxLines = 1,
                    )
                    if (stringNumber > 0) {
                        Text(
                            text = "String $stringNumber",
                            style = MaterialTheme.typography.labelSmall.copy(color = TextDimGray),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    if (statusText.isNotEmpty()) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = statusColor,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (active) "%.1f Hz".format(reading.frequency) else "-- Hz",
                            style = MaterialTheme.typography.bodyMedium.copy(color = TextGray),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (active && cents != null) {
                                val sign = if (cents >= 0) "+" else "−"
                                "%s%.0f cents".format(sign, kotlin.math.abs(cents))
                            } else {
                                "-- cents"
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = centsColor,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }
                if (!permissionGranted) {
                    StudioChip(
                        selected = false,
                        onClick = onEnableMic,
                        label = "Enable mic",
                        accent = accent,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            TuneNeedle(
                cents = cents ?: 0f,
                accent = accent,
                active = active,
                waveform = waveform,
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = "♪ Tap a string to hear the note",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = TextDimGray.copy(alpha = 0.85f),
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TunerStage(
    state: TunerUiState,
    accent: Color,
    onPegClick: (String) -> Unit,
    onResetProgress: () -> Unit,
) {
    val strings = state.strings
    val reading = state.reading
    val activeLabel = state.activeString?.label
    val inTune = reading?.status == TunerStatus.IN_TUNE
    val stageAccent = if (state.allTuned) FretGreen else accent

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp),
        shape = StudioShape,
        color = Color(0xFF0B0F14),
        border = BorderStroke(1.dp, stageAccent.copy(alpha = 0.30f)),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val stageWidth = maxWidth
            val stageHeight = 340.dp
            val pegSize = 46.dp
            val pegSpacing = 58.dp
            val split = (strings.size + 1) / 2

            StageBackground(
                accent = stageAccent,
                modifier = Modifier.fillMaxSize(),
            )

            Image(
                painter = painterResource(imageFor(state.instrument, state.body)),
                contentDescription = when (state.instrument) {
                    TunerInstrument.GUITAR -> "Guitar"
                    TunerInstrument.BASS -> "Bass guitar"
                    TunerInstrument.UKULELE -> "Ukulele"
                },
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxHeight(0.86f)
                    .fillMaxWidth(0.70f),
            )

            strings.forEachIndexed { index, stringDef ->
                val (x, y) = pegPosition(
                    index = index,
                    count = strings.size,
                    split = split,
                    pegSize = pegSize,
                    spacing = pegSpacing,
                    stageWidth = stageWidth,
                    stageHeight = stageHeight,
                )
                val isActive = activeLabel == stringDef.label
                val isTuned = stringDef.label in state.tunedStrings
                val isInTune = inTune && reading?.targetString?.label == stringDef.label

                PegButton(
                    string = stringDef,
                    active = isActive,
                    tuned = isTuned,
                    inTune = isInTune,
                    accent = accent,
                    onClick = { onPegClick(stringDef.label) },
                    modifier = Modifier.offset(x = x, y = y),
                )
            }

            if (activeLabel != null) {
                val activeIndex = strings.indexOfFirst { it.label == activeLabel }
                if (activeIndex >= 0) {
                    val (pegX, pegY) = pegPosition(
                        index = activeIndex,
                        count = strings.size,
                        split = split,
                        pegSize = pegSize,
                        spacing = pegSpacing,
                        stageWidth = stageWidth,
                        stageHeight = stageHeight,
                    )
                    val onLeft = activeIndex < split
                    val bubbleWidth = 54.dp
                    val bubbleHeight = 30.dp
                    val targetX = if (onLeft) pegX + pegSize + 6.dp else pegX - 6.dp - bubbleWidth
                    val targetY = pegY + (pegSize - bubbleHeight) / 2f
                    val bubbleX by animateDpAsState(targetValue = targetX, animationSpec = tween(240), label = "bubbleX")
                    val bubbleY by animateDpAsState(targetValue = targetY, animationSpec = tween(240), label = "bubbleY")

                    Surface(
                        modifier = Modifier
                            .offset(x = bubbleX, y = bubbleY)
                            .size(width = bubbleWidth, height = bubbleHeight),
                        shape = CircleShape,
                        color = if (inTune) FretGreen else accent,
                        shadowElevation = 6.dp,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = activeLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = Color(0xFF0B0F14),
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                            )
                        }
                    }
                }
            }

            // Header row inside the stage.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF0B0F14).copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, stageAccent.copy(alpha = 0.30f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(if (state.isListening) FretGreen else TextDimGray, CircleShape),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (state.isListening) "LIVE" else "IDLE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (state.isListening) FretGreen else TextGray,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                            ),
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                if (state.tunedStrings.isNotEmpty()) {
                    Surface(
                        onClick = onResetProgress,
                        shape = CircleShape,
                        color = Color(0xFF0B0F14).copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, stageAccent.copy(alpha = 0.30f)),
                    ) {
                        Text(
                            text = "${state.tunedStrings.size}/${strings.size} tuned  ·  reset",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = stageAccent,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                }
            }
        }
    }
}

private fun pegPosition(
    index: Int,
    count: Int,
    split: Int,
    pegSize: Dp,
    spacing: Dp,
    stageWidth: Dp,
    stageHeight: Dp,
): Pair<Dp, Dp> {
    val columnHeight = pegSize + spacing * (split - 1).toFloat()
    val startY = (stageHeight - columnHeight) / 2f
    val sidePadding = 8.dp
    return if (index < split) {
        val row = split - 1 - index
        sidePadding to (startY + spacing * row.toFloat())
    } else {
        val row = index - split
        (stageWidth - sidePadding - pegSize) to (startY + spacing * row.toFloat())
    }
}

@Composable
private fun PegButton(
    string: GuitarStringDef,
    active: Boolean,
    tuned: Boolean,
    inTune: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor = when {
        inTune -> FretGreen
        active -> accent
        tuned -> FretGreen.copy(alpha = 0.65f)
        else -> StrokeSubtle
    }
    val fillColor = when {
        inTune -> FretGreen.copy(alpha = 0.26f)
        active -> accent.copy(alpha = 0.20f)
        tuned -> FretGreen.copy(alpha = 0.10f)
        else -> RaisedSurface.copy(alpha = 0.82f)
    }
    val textColor = when {
        inTune || tuned -> FretGreen
        active -> TextWhite
        else -> TextGray
    }

    Box(modifier = modifier.size(46.dp)) {
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxSize(),
            shape = CircleShape,
            color = fillColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = if (active || inTune) 5.dp else 0.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = string.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = textColor,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }

        if (tuned) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(16.dp)
                    .background(FretGreen, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Tuned",
                    tint = Color(0xFF0B0F14),
                    modifier = Modifier.size(11.dp),
                )
            }
        }
    }
}

@Composable
private fun StageBackground(accent: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "stage")
    val pulse by transition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )
    val motePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "motes",
    )

    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF121822),
                    Color(0xFF0B0F14),
                    Color(0xFF080B0F),
                ),
            ),
        )

        // Fine studio grid.
        val step = 24.dp.toPx()
        var x = 0f
        while (x <= size.width) {
            drawLine(
                color = TextWhite.copy(alpha = 0.035f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1f,
            )
            x += step
        }
        var y = 0f
        while (y <= size.height) {
            drawLine(
                color = TextWhite.copy(alpha = 0.035f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f,
            )
            y += step
        }

        // Coloured halo behind the instrument.
        val glowCenter = Offset(size.width / 2f, size.height * 0.54f)
        val glowRadius = size.width * 0.54f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = 0.34f * pulse),
                    accent.copy(alpha = 0.10f * pulse),
                    Color.Transparent,
                ),
                center = glowCenter,
                radius = glowRadius,
            ),
            radius = glowRadius,
            center = glowCenter,
        )

        // Pedestal shadow.
        val pedestalWidth = size.width * 0.44f
        val pedestalHeight = 30.dp.toPx()
        val pedestalCenter = Offset(size.width / 2f, size.height * 0.90f)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = 0.34f * pulse),
                    Color.Transparent,
                ),
                center = pedestalCenter,
                radius = pedestalWidth / 2f,
            ),
            topLeft = Offset(pedestalCenter.x - pedestalWidth / 2f, pedestalCenter.y - pedestalHeight / 2f),
            size = Size(pedestalWidth, pedestalHeight),
        )

        // Slow floating motes.
        for (i in 0 until 16) {
            val seed = i * 97 + 13
            val baseX = ((seed * 37) % 1000) / 1000f * size.width
            val baseY = ((seed * 53) % 1000) / 1000f * size.height
            val wrapped = (baseY - motePhase * size.height * 1.3f) % size.height
            val dotY = if (wrapped < 0f) wrapped + size.height else wrapped
            val dotAlpha = 0.08f + 0.16f * ((i % 4) / 3f)
            drawCircle(
                color = accent.copy(alpha = dotAlpha),
                radius = (1f + (i % 3) * 0.7f).dp.toPx(),
                center = Offset(baseX, dotY),
            )
        }

        // Vignette at the top and bottom keeps the instrument in focus.
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF0B0F14).copy(alpha = 0.85f),
                    Color.Transparent,
                ),
                startY = 0f,
                endY = size.height * 0.18f,
            ),
        )
    }
}

@Composable
private fun TuneNeedle(
    cents: Float,
    accent: Color,
    active: Boolean,
    waveform: FloatArray,
) {
    val normalized by animateFloatAsState(
        targetValue = (cents / 50f).coerceIn(-1f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 4000f,
        ),
        label = "pitchNeedle",
    )
    val inTune = active && kotlin.math.abs(cents) <= 3f
    val needleColor = when {
        !active -> TextDimGray
        inTune -> FretGreen
        kotlin.math.abs(cents) <= 10f -> BrassGold
        else -> accent
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("FLAT", style = MaterialTheme.typography.labelSmall.copy(color = TextDimGray, fontWeight = FontWeight.Bold))
            Text(
                text = if (inTune) "✓ IN TUNE" else "CENTS",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (inTune) FretGreen else TextDimGray,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                ),
            )
            Text("SHARP", style = MaterialTheme.typography.labelSmall.copy(color = TextDimGray, fontWeight = FontWeight.Bold))
        }
        Spacer(Modifier.height(4.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
        ) {
            val left = 8.dp.toPx()
            val right = size.width - 8.dp.toPx()
            val centerY = size.height / 2f
            val trackWidth = right - left
            val centerX = left + trackWidth / 2f
            val trackHeight = 10.dp.toPx()

            // Faint live waveform behind the rail.
            if (waveform.size >= 2) {
                val step = trackWidth / (waveform.size - 1)
                val barWidth = (step * 0.42f).coerceAtLeast(1.5f)
                waveform.forEachIndexed { index, raw ->
                    val amplitude = raw.coerceIn(0f, 1f)
                    if (amplitude < 0.02f) return@forEachIndexed
                    val x = left + index * step
                    val halfHeight = centerY * amplitude * 0.95f
                    drawLine(
                        color = accent.copy(alpha = 0.10f + 0.10f * amplitude),
                        start = Offset(x, centerY - halfHeight),
                        end = Offset(x, centerY + halfHeight),
                        strokeWidth = barWidth * 2.4f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = accent.copy(alpha = 0.18f + 0.14f * amplitude),
                        start = Offset(x, centerY - halfHeight * 0.55f),
                        end = Offset(x, centerY + halfHeight * 0.55f),
                        strokeWidth = barWidth,
                        cap = StrokeCap.Round,
                    )
                }
            }

            // Base rail.
            drawRoundRect(
                color = StrokeSubtle.copy(alpha = 0.85f),
                topLeft = Offset(left, centerY - trackHeight / 2f),
                size = Size(trackWidth, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f),
            )

            // ±10 cents "close" zone, then the ±3 cents green zone.
            val closeHalf = trackWidth * (10f / 100f)
            drawRoundRect(
                color = BrassGold.copy(alpha = if (active) 0.16f else 0.06f),
                topLeft = Offset(centerX - closeHalf, centerY - trackHeight / 2f),
                size = Size(closeHalf * 2f, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f),
            )
            val zoneHalf = trackWidth * (3f / 100f)
            drawRoundRect(
                color = FretGreen.copy(alpha = if (active) 0.34f else 0.12f),
                topLeft = Offset(centerX - zoneHalf, centerY - trackHeight / 2f),
                size = Size(zoneHalf * 2f, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f),
            )

            // Ticks.
            for (i in -5..5) {
                val tx = centerX + (trackWidth / 2f) * (i / 5f)
                val tickHeight = if (i == 0) 18.dp.toPx() else if (i % 5 == 0) 14.dp.toPx() else 8.dp.toPx()
                drawLine(
                    color = if (i == 0) FretGreen.copy(alpha = 0.8f) else TextGray.copy(alpha = 0.35f),
                    start = Offset(tx, centerY - tickHeight / 2f),
                    end = Offset(tx, centerY + tickHeight / 2f),
                    strokeWidth = if (i == 0) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Needle with a soft glow so it reads like guitartuna's indicator.
            val nx = centerX + normalized * (trackWidth / 2f)
            drawLine(
                color = needleColor.copy(alpha = 0.20f),
                start = Offset(nx, centerY - 20.dp.toPx()),
                end = Offset(nx, centerY + 20.dp.toPx()),
                strokeWidth = 14.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(color = needleColor.copy(alpha = 0.20f), radius = 15.dp.toPx(), center = Offset(nx, centerY))
            drawLine(
                color = needleColor,
                start = Offset(nx, centerY - 18.dp.toPx()),
                end = Offset(nx, centerY + 18.dp.toPx()),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(color = needleColor, radius = 8.dp.toPx(), center = Offset(nx, centerY))
            drawCircle(color = Color(0xFF0B0F14), radius = 3.dp.toPx(), center = Offset(nx, centerY))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf("−50", "−25", "0", "+25", "+50").forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = TextDimGray.copy(alpha = 0.75f),
                    ),
                )
            }
        }
    }
}

private fun imageFor(instrument: TunerInstrument, body: GuitarBody): Int = when (instrument) {
    TunerInstrument.GUITAR ->
        if (body == GuitarBody.ELECTRIC) R.drawable.electric_guitar_hero else R.drawable.acoustic_guitar_hero
    TunerInstrument.BASS -> R.drawable.bass_hero
    TunerInstrument.UKULELE -> R.drawable.ukulele_hero
}
