package com.fretmaster.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.sp
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.NeonCoral
import com.fretmaster.ui.theme.NeonCyan
import com.fretmaster.ui.theme.NeonMint
import com.fretmaster.ui.theme.NeonPink
import com.fretmaster.ui.theme.NeonViolet
import com.fretmaster.ui.theme.StrokeSubtle
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite

data class FeatureItem(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val iconBgColor: Color,
    val route: String,
)

/** A home-screen section. Keeping tools grouped stops the list becoming a pile. */
data class FeatureGroup(
    val title: String,
    val caption: String,
    val features: List<FeatureItem>,
)

val featureGroups = listOf(
    FeatureGroup(
        title = "Practice",
        caption = "Stay in tune and in time.",
        features = listOf(
            FeatureItem("Instrument Tuner", "Tune guitar, bass, or ukulele with a live visual pitch rail.", Icons.Default.Tune, NeonViolet, "tuner"),
            FeatureItem("Metronome", "Practice with steady tempo, accents, subdivisions, and tap tempo.", Icons.Default.Schedule, NeonCoral, "metronome"),
            FeatureItem("Drum Machine", "Build a groove from six synthesized voices and ten starting feels.", Icons.Default.GraphicEq, NeonPink, "drum_machine"),
            FeatureItem("Riff Recorder", "Capture an idea in one tap, then hear it back and keep the good ones.", Icons.Default.Mic, ElectricBlue, "riff_recorder"),
            FeatureItem("Slow Downer", "Drop the tempo of any audio while the pitch stays exactly the same.", Icons.Default.Speed, NeonMint, "slow_downer"),
            FeatureItem("Scale Finder", "Discover vocal range, comfortable keys, and useful intervals.", Icons.Default.Straighten, NeonCyan, "scale_finder"),
        ),
    ),
    FeatureGroup(
        title = "Learn",
        caption = "See the neck, name the shape, train the ear.",
        features = listOf(
            FeatureItem("Fretboard Map", "See any scale across the neck with roots, formulas, and playable notes.", Icons.Default.GridOn, NeonMint, "fretboard_map"),
            FeatureItem("Reverse Chord Finder", "Tap frets to build a shape and let FretMaster name it.", Icons.Default.Search, NeonPink, "chord_finder"),
            FeatureItem("Ear Training", "Ten-question rounds for notes, intervals, and chord quality.", Icons.Default.Hearing, NeonCyan, "ear_training"),
            FeatureItem("Chord Lessons", "Browse guitar and ukulele shapes and hear how each voicing should sound.", Icons.AutoMirrored.Filled.VolumeUp, NeonPink, "learner"),
            FeatureItem("Circle of Fifths", "Explore key signatures, diatonic chords, progressions, and smart capo positions.", Icons.Default.Explore, NeonMint, "circle_of_fifths"),
        ),
    ),
    FeatureGroup(
        title = "Songs",
        caption = "Keep charts, change key, and order the set.",
        features = listOf(
            FeatureItem("Chord Transposer", "Move songs into a better key without losing the chart.", Icons.Default.MusicNote, ElectricBlue, "transposer"),
            FeatureItem("Songbook & Setlists", "Open saved charts and build ordered setlists for gigs and practice.", Icons.Default.LibraryMusic, NeonViolet, "songbook"),
        ),
    ),
)

/** Flat list kept for the home-screen total and any screen that needs every tool. */
val features = featureGroups.flatMap { it.features }

@Composable
fun FeatureCard(
    feature: FeatureItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = tween(120),
        label = "pressScale",
    )
    val accent = feature.iconBgColor
    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        accent.copy(alpha = 0.16f),
                        Color(0xFF11162A).copy(alpha = 0.92f),
                        Color(0xFF0B0E18).copy(alpha = 0.94f),
                    ),
                ),
            )
            .border(
                1.dp,
                Brush.horizontalGradient(
                    listOf(accent.copy(alpha = 0.50f), StrokeSubtle.copy(alpha = 0.55f)),
                ),
                shape,
            ),
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            color = Color.Transparent,
            interactionSource = interactionSource,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = (index + 1).toString().padStart(2, '0'),
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = accent.copy(alpha = 0.75f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    ),
                    modifier = Modifier.width(24.dp),
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(accent.copy(alpha = 0.30f), accent.copy(alpha = 0.08f)),
                            ),
                        )
                        .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(15.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = feature.icon,
                        contentDescription = feature.title,
                        modifier = Modifier.size(24.dp),
                        tint = accent,
                    )
                }

                Spacer(Modifier.width(13.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = feature.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = TextWhite,
                        ),
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = feature.description,
                        style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                        maxLines = 3,
                    )
                }

                Spacer(Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.12f))
                        .border(1.dp, accent.copy(alpha = 0.40f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Open",
                        tint = accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun FeatureSectionHeader(
    modifier: Modifier = Modifier,
    count: Int = features.size,
    title: String = "Practice tools",
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.verticalGradient(listOf(NeonCyan, NeonViolet, NeonPink)),
                ),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(color = TextWhite, fontWeight = FontWeight.Bold),
            modifier = Modifier.weight(1f),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.GraphicEq,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = count.toString().padStart(2, '0'),
                style = MaterialTheme.typography.labelSmall.copy(color = TextGray),
            )
        }
    }
}
