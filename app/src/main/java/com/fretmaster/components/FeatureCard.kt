package com.fretmaster.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fretmaster.ui.theme.CardSurface
import com.fretmaster.ui.theme.NeonPink
import com.fretmaster.ui.theme.NeonPurple
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite

data class FeatureItem(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val iconBgColor: Color,
    val route: String,
)

val features = listOf(
    FeatureItem("Chord Transposer", "Transpose chords in any song\ninstantly.", Icons.Default.MusicNote, Color(0xFF2F86FF), "transposer"),
    FeatureItem("Scale Finder", "Find your vocal range\nand optimal keys.", Icons.Default.Straighten, NeonPink, "scale_finder"),
    FeatureItem("Metronome", "Keep perfect timing\nwith precision beats.", Icons.Default.Schedule, NeonPurple, "metronome"),
    FeatureItem("Guitar Tuner", "Tune your guitar quickly\nand accurately.", Icons.Default.Tune, Color(0xFFFF8A2A), "tuner"),
    FeatureItem("Chord Lessons", "Learn guitar chord shapes\nwith clear diagrams.", Icons.AutoMirrored.Filled.VolumeUp, Color(0xFF6EE33D), "learner"),
)

@Composable
fun FeatureCard(
    feature: FeatureItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = tween(100),
        label = "pressScale",
    )
    val shape = RoundedCornerShape(20.dp)

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp)
            .scale(scale),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    feature.iconBgColor.copy(alpha = 0.95f),
                    Color.White.copy(alpha = 0.08f),
                    feature.iconBgColor.copy(alpha = 0.25f),
                ),
            ),
        ),
        interactionSource = interactionSource,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            feature.iconBgColor.copy(alpha = 0.13f),
                            CardSurface.copy(alpha = 0.70f),
                            Color(0xFF080813).copy(alpha = 0.92f),
                        ),
                    ),
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.09f),
                            Color.Transparent,
                        ),
                    ),
                    shape = shape,
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(74.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = feature.icon,
                        contentDescription = feature.title,
                        modifier = Modifier.size(44.dp),
                        tint = feature.iconBgColor,
                    )
                }

                Spacer(Modifier.width(20.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = feature.title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = TextWhite,
                        ),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = feature.description,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = TextGray,
                            lineHeight = MaterialTheme.typography.bodyMedium.lineHeight,
                        ),
                    )
                }

                Spacer(Modifier.width(12.dp))

                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.5.dp, feature.iconBgColor),
                    onClick = onClick,
                ) {
                    IconButton(onClick = onClick) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open",
                            tint = feature.iconBgColor,
                        )
                    }
                }
            }
        }
    }
}
