package com.fretmaster.ui.tuner

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fretmaster.audio.ColorBand
import com.fretmaster.audio.TunerStatus
import com.fretmaster.components.PermissionRationaleDialog
import com.fretmaster.components.rememberMicPermission
import com.fretmaster.data.model.GUITAR_STRINGS
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TunerScreen(
    onBack: () -> Unit,
    viewModel: TunerViewModel = viewModel(),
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
                title = { Text("Guitar Tuner") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = state.mode == TunerMode.AUTO,
                            onClick = { viewModel.setMode(TunerMode.AUTO) },
                            label = { Text("AUTO") },
                        )
                        FilterChip(
                            selected = state.mode == TunerMode.MANUAL,
                            onClick = { viewModel.setMode(TunerMode.MANUAL) },
                            label = { Text("MANUAL") },
                        )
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
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(16.dp))

            val reading = state.reading

            TunerMeter(
                cents = reading?.cents ?: 0f,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.2f),
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = reading?.noteName ?: "—",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-3).sp,
                ),
            )

            if (reading != null) {
                Text(
                    text = "%.1f Hz".format(reading.frequency),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(8.dp))

            val statusText = when (reading?.status) {
                TunerStatus.IN_TUNE -> "In Tune"
                TunerStatus.LOW -> "Too Low"
                TunerStatus.HIGH -> "Too High"
                null -> "Listening..."
                TunerStatus.LISTENING -> "Listening..."
            }

            val statusColor = when (reading?.status) {
                TunerStatus.IN_TUNE -> Color(0xFF4CAF50)
                TunerStatus.LOW, TunerStatus.HIGH -> Color(0xFFFF9800)
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Text(
                text = statusText,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = statusColor,
            )

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                GUITAR_STRINGS.forEach { s ->
                    val isActive = when (state.mode) {
                        TunerMode.AUTO -> reading?.targetString?.name == s.name
                        TunerMode.MANUAL -> state.selectedString?.name == s.name
                    }
                    val bgColor = when {
                        isActive && reading?.status == TunerStatus.IN_TUNE -> Color(0xFF4CAF50)
                        isActive -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.setMode(TunerMode.MANUAL)
                            viewModel.selectString(s.name)
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = bgColor,
                        ),
                        modifier = Modifier.width(48.dp),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            s.name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            if (state.isListening) {
                Button(
                    onClick = viewModel::stopTuner,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text("Stop")
                }
            } else {
                Button(onClick = {
                    if (micPermission.isGranted) viewModel.startTuner()
                    else micPermission.requestPermission()
                }) {
                    Text("Start Tuner")
                }
            }
        }
    }
}

@Composable
private fun TunerMeter(
    cents: Float,
    modifier: Modifier = Modifier,
) {
    val needleAngle by animateFloatAsState(
        targetValue = (cents / 50f) * 58f,
        animationSpec = tween(100),
        label = "needle",
    )

    Canvas(modifier = modifier) {
        val centerX = size.width / 2
        val centerY = size.height * 0.75f
        val radius = size.width * 0.4f

        val arcStartAngle = 180f - 58f
        val arcSweepAngle = 116f

        drawArc(
            color = Color(0xFFE0E0E0),
            startAngle = arcStartAngle,
            sweepAngle = arcSweepAngle,
            useCenter = false,
            topLeft = Offset(centerX - radius, centerY - radius),
            size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2),
            style = Stroke(width = 4f),
        )

        val tickCount = 11
        val tickStartAngle = arcStartAngle
        for (i in 0 until tickCount) {
            val angle = Math.toRadians((tickStartAngle + (arcSweepAngle * i / (tickCount - 1))).toDouble())
            val innerR = radius - 10f
            val outerR = radius - 2f
            val isCenter = i == tickCount / 2
            val tickR1 = if (isCenter) innerR - 8f else innerR
            drawLine(
                color = Color(0xFF9E9E9E),
                start = Offset(
                    centerX + (tickR1 * cos(angle)).toFloat(),
                    centerY + (tickR1 * sin(angle)).toFloat(),
                ),
                end = Offset(
                    centerX + (outerR * cos(angle)).toFloat(),
                    centerY + (outerR * sin(angle)).toFloat(),
                ),
                strokeWidth = if (isCenter) 3f else 1.5f,
            )
        }

        val needleColor = when {
            kotlin.math.abs(cents) <= 3f -> Color(0xFF4CAF50)
            kotlin.math.abs(cents) <= 10f -> Color(0xFFFFC107)
            else -> Color(0xFFF44336)
        }

        rotate(degrees = needleAngle, pivot = Offset(centerX, centerY)) {
            drawLine(
                color = needleColor,
                start = Offset(centerX, centerY - radius * 0.1f),
                end = Offset(centerX, centerY - radius * 0.85f),
                strokeWidth = 3f,
            )

            drawCircle(
                color = needleColor,
                radius = 6f,
                center = Offset(centerX, centerY),
            )
        }
    }
}
