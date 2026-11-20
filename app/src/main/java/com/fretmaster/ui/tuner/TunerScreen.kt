package com.fretmaster.ui.tuner

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fretmaster.FretMasterApp
import com.fretmaster.audio.TunerStatus
import com.fretmaster.components.PermissionRationaleDialog
import com.fretmaster.components.StudioChip
import com.fretmaster.components.StudioHeroPanel
import com.fretmaster.components.StudioPanel
import com.fretmaster.components.StudioScreen
import com.fretmaster.components.StudioShape
import com.fretmaster.components.StudioSmallShape
import com.fretmaster.components.rememberMicPermission
import com.fretmaster.data.model.GUITAR_STRINGS
import com.fretmaster.ui.theme.BrassGold
import com.fretmaster.ui.theme.CardSurface
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.FretGreen
import com.fretmaster.ui.theme.RaisedSurface
import com.fretmaster.ui.theme.StrokeSubtle
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TunerScreen(
    onBack: () -> Unit,
    viewModel: TunerViewModel = viewModel(
        factory = TunerViewModel.Factory(LocalContext.current.applicationContext as FretMasterApp),
    ),
) {
    val state by viewModel.state.collectAsState()
    val micPermission = rememberMicPermission()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Never keep the microphone open while the app is in the background.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) viewModel.stopTuner()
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
        title = "Guitar Tuner",
        subtitle = "Fast visual pitch lock",
        accent = FretGreen,
        onBack = onBack,
        actions = {
            StudioChip(selected = state.mode == TunerMode.AUTO, onClick = { viewModel.setMode(TunerMode.AUTO) }, label = "Auto", accent = FretGreen)
            StudioChip(selected = state.mode == TunerMode.MANUAL, onClick = { viewModel.setMode(TunerMode.MANUAL) }, label = "Manual", accent = FretGreen)
        },
    ) { padding ->
        val reading = state.reading
        val statusText = when (reading?.status) {
            TunerStatus.IN_TUNE -> "In Tune"
            TunerStatus.LOW -> "Too Low"
            TunerStatus.HIGH -> "Too High"
            TunerStatus.LISTENING, null -> if (state.isListening) "Listening" else "Ready"
        }
        val statusColor = when (reading?.status) {
            TunerStatus.IN_TUNE -> FretGreen
            TunerStatus.LOW, TunerStatus.HIGH -> BrassGold
            else -> TextGray
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            StudioHeroPanel("Precision tuner", "Pick a string or let FretMaster detect it while you play.", Icons.Default.GraphicEq, FretGreen)

            StudioPanel(accent = FretGreen) {
                TunerMeter(cents = reading?.cents ?: 0f, modifier = Modifier.fillMaxWidth().aspectRatio(1.55f))
                Spacer(Modifier.height(8.dp))
                Text(
                    text = reading?.noteName ?: "--",
                    style = MaterialTheme.typography.displayLarge.copy(color = TextWhite, fontWeight = FontWeight.ExtraBold),
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleMedium.copy(color = statusColor, fontWeight = FontWeight.Bold),
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (reading != null) {
                        val sign = if (reading.cents >= 0) "+" else ""
                        val calibration = if (state.a4 != 440f) "  ·  A4 %.0f Hz".format(state.a4) else ""
                        "%.1f Hz  ·  %s%.0f cents%s".format(reading.frequency, sign, reading.cents, calibration)
                    } else {
                        "Play a single string and hold it"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }

            if (state.error.isNotBlank()) {
                StudioPanel(accent = MaterialTheme.colorScheme.error) {
                    Text(
                        text = state.error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GUITAR_STRINGS.forEach { s ->
                    val isActive = when (state.mode) {
                        TunerMode.AUTO -> reading?.targetString?.name == s.name
                        TunerMode.MANUAL -> state.selectedString?.name == s.name
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.setMode(TunerMode.MANUAL)
                            viewModel.selectString(s.name)
                        },
                        modifier = Modifier.weight(1f),
                        shape = StudioSmallShape,
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = if (isActive) FretGreen.copy(alpha = 0.22f) else RaisedSurface),
                        border = BorderStroke(1.dp, if (isActive) FretGreen else StrokeSubtle),
                    ) {
                        Text(s.name, color = if (isActive) FretGreen else TextWhite, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Button(
                onClick = {
                    if (state.isListening) viewModel.stopTuner()
                    else if (micPermission.isGranted) viewModel.startTuner()
                    else micPermission.requestPermission()
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = StudioSmallShape,
                colors = ButtonDefaults.buttonColors(containerColor = if (state.isListening) MaterialTheme.colorScheme.error else FretGreen),
            ) {
                Icon(if (state.isListening) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (state.isListening) "Stop Tuner" else "Start Tuner")
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun TunerMeter(cents: Float, modifier: Modifier = Modifier) {
    val needleAngle by animateFloatAsState(
        targetValue = (cents / 50f).coerceIn(-1f, 1f) * 58f,
        animationSpec = tween(120),
        label = "needle",
    )
    val needleColor = when {
        kotlin.math.abs(cents) <= 3f -> FretGreen
        kotlin.math.abs(cents) <= 10f -> BrassGold
        else -> Color(0xFFE56B6F)
    }

    Surface(shape = StudioShape, color = CardSurface.copy(alpha = 0.48f), border = BorderStroke(1.dp, StrokeSubtle)) {
        Box(modifier = modifier.padding(10.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width / 2f
                val centerY = size.height * 0.86f
                val radius = minOf(size.width * 0.42f, size.height * 0.72f)
                val arcStart = 210f
                val arcSweep = 120f
                val stroke = 10.dp.toPx()

                drawArc(
                    color = StrokeSubtle,
                    startAngle = arcStart,
                    sweepAngle = arcSweep,
                    useCenter = false,
                    topLeft = Offset(centerX - radius, centerY - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                drawArc(
                    color = FretGreen.copy(alpha = 0.34f),
                    startAngle = 260f,
                    sweepAngle = 20f,
                    useCenter = false,
                    topLeft = Offset(centerX - radius, centerY - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )

                for (i in 0..12) {
                    val angle = Math.toRadians((arcStart + arcSweep * i / 12f).toDouble())
                    val major = i == 6
                    val inner = radius - if (major) 30.dp.toPx() else 20.dp.toPx()
                    val outer = radius - stroke * 0.7f
                    drawLine(
                        color = if (major) FretGreen else TextGray.copy(alpha = 0.55f),
                        start = Offset(
                            centerX + inner * cos(angle).toFloat(),
                            centerY + inner * sin(angle).toFloat(),
                        ),
                        end = Offset(
                            centerX + outer * cos(angle).toFloat(),
                            centerY + outer * sin(angle).toFloat(),
                        ),
                        strokeWidth = if (major) 2.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                rotate(degrees = needleAngle, pivot = Offset(centerX, centerY)) {
                    drawLine(
                        color = needleColor.copy(alpha = 0.20f),
                        start = Offset(centerX, centerY),
                        end = Offset(centerX, centerY - radius * 0.82f),
                        strokeWidth = 12.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = needleColor,
                        start = Offset(centerX, centerY - radius * 0.06f),
                        end = Offset(centerX, centerY - radius * 0.80f),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                drawCircle(needleColor.copy(alpha = 0.22f), radius = 14.dp.toPx(), center = Offset(centerX, centerY))
                drawCircle(CardSurface, radius = 10.dp.toPx(), center = Offset(centerX, centerY))
                drawCircle(needleColor, radius = 6.dp.toPx(), center = Offset(centerX, centerY))
            }
        }
    }
}
