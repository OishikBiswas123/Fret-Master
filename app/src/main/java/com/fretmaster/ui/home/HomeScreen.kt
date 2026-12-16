package com.fretmaster.ui.home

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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.fretmaster.FretMasterApp
import com.fretmaster.components.AnimatedBackground
import com.fretmaster.components.FeatureCard
import com.fretmaster.components.FeatureSectionHeader
import com.fretmaster.components.NeonCard
import com.fretmaster.components.NeonGuitarHero
import com.fretmaster.components.NeonHairline
import com.fretmaster.components.featureGroups
import com.fretmaster.components.features
import com.fretmaster.data.repository.DraftStore
import com.fretmaster.data.repository.PracticeLogStore
import com.fretmaster.data.repository.TransposerDraft
import com.fretmaster.music.PracticeStats
import com.fretmaster.music.computePracticeStats
import com.fretmaster.ui.settings.SettingsSheet
import com.fretmaster.ui.theme.CardSurface
import com.fretmaster.ui.theme.DeepBlack
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.LocalStageMode
import com.fretmaster.ui.theme.NeonCyan
import com.fretmaster.ui.theme.NeonMint
import com.fretmaster.ui.theme.NeonPink
import com.fretmaster.ui.theme.NeonViolet
import com.fretmaster.ui.theme.RaisedSurface
import com.fretmaster.ui.theme.StrokeSubtle
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite

@Composable
fun HomeScreen(onNavigate: (String) -> Unit) {
    val app = LocalContext.current.applicationContext as FretMasterApp
    val settings by app.settingsStore.settings.collectAsState()
    var showSettings by remember { mutableStateOf(false) }
    val stageMode = LocalStageMode.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (stageMode) Color.Black else DeepBlack),
    ) {
        if (!stageMode) {
            AnimatedBackground(modifier = Modifier.fillMaxSize())
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState()),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(470.dp),
            ) {
                NeonGuitarHero(modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 12.dp, end = 16.dp)
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    RaisedSurface.copy(alpha = 0.92f),
                                    DeepBlack.copy(alpha = 0.55f),
                                ),
                            ),
                        )
                        .border(
                            1.dp,
                            Brush.linearGradient(
                                listOf(NeonCyan.copy(alpha = 0.55f), NeonPink.copy(alpha = 0.45f)),
                            ),
                            CircleShape,
                        )
                        .clickable { showSettings = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = TextWhite,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(18.dp))

                val draft = remember { DraftStore(app).load() }
                if (draft != null) {
                    ContinueCard(draft = draft, onClick = { onNavigate("transposer") })
                    Spacer(Modifier.height(18.dp))
                }

                var practiceStats by remember {
                    mutableStateOf(
                        computePracticeStats(PracticeLogStore(app).load()),
                    )
                }
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            practiceStats = computePracticeStats(PracticeLogStore(app).load())
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }
                PracticeSummaryCard(
                    stats = practiceStats,
                    onClick = { onNavigate("progress") },
                )
                Spacer(Modifier.height(22.dp))

                Text(
                    text = "${features.size} stage-ready tools",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Practice, learn, and move songs into your key.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                )

                featureGroups.forEach { group ->
                    Spacer(Modifier.height(18.dp))
                    FeatureSectionHeader(title = group.title, count = group.features.size)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = group.caption,
                        style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        group.features.forEachIndexed { index, feature ->
                            FeatureCard(
                                feature = feature,
                                onClick = { onNavigate(feature.route) },
                                index = index,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))
                NeonHairline()
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "FRETMASTER · NEON STUDIO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = TextWhite.copy(alpha = 0.55f),
                            letterSpacing = 1.2.sp,
                        ),
                    )
                    Text(
                        text = "V1.0",
                        style = MaterialTheme.typography.labelSmall.copy(color = NeonCyan.copy(alpha = 0.7f)),
                    )
                }
                Spacer(Modifier.height(26.dp))
            }
        }
    }

    if (showSettings) {
        SettingsSheet(
            settings = settings,
            onA4Change = app.settingsStore::setA4,
            onLeftHandedChange = app.settingsStore::setLeftHanded,
            onStageModeChange = app.settingsStore::setStageMode,
            onDismiss = { showSettings = false },
        )
    }
}

@Composable
private fun ContinueCard(draft: TransposerDraft, onClick: () -> Unit) {
    val firstLine = draft.text.lineSequence()
        .map { it.trim() }
        .firstOrNull { it.isNotEmpty() }
        .orEmpty()
        .take(38)
    val title = draft.title.ifBlank { "Untitled chart" }
    val shift = when {
        draft.offset == 0 -> "original key"
        draft.offset > 0 -> "+${draft.offset} semitones"
        else -> "${draft.offset} semitones"
    }
    val detail = if (draft.title.isBlank()) {
        "$firstLine · $shift"
    } else {
        "Continue editing · $shift"
    }

    NeonCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        borderColors = listOf(
            NeonPink.copy(alpha = 0.60f),
            NeonViolet.copy(alpha = 0.35f),
            StrokeSubtle.copy(alpha = 0.55f),
        ),
        fill = Brush.horizontalGradient(
            listOf(
                NeonPink.copy(alpha = 0.16f),
                RaisedSurface.copy(alpha = 0.88f),
                CardSurface.copy(alpha = 0.95f),
            ),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(NeonPink.copy(alpha = 0.16f))
                    .border(1.dp, NeonPink.copy(alpha = 0.50f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = NeonPink,
                    modifier = Modifier.size(21.dp),
                )
            }
            Spacer(Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PICK UP WHERE YOU LEFT OFF",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = NeonPink,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                    maxLines = 1,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = NeonPink.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun PracticeSummaryCard(stats: PracticeStats, onClick: () -> Unit) {
    NeonCard(
        modifier = Modifier.fillMaxWidth(),
        borderColors = listOf(NeonMint.copy(alpha = 0.55f), NeonCyan.copy(alpha = 0.30f)),
    ) {
        Surface(
            onClick = onClick,
            color = Color.Transparent,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(NeonMint.copy(alpha = 0.14f))
                        .border(1.dp, NeonMint.copy(alpha = 0.45f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = NeonMint,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(13.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (stats.streakDays > 0) {
                            "${stats.streakDays}-day streak"
                        } else {
                            "Practice log"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = TextWhite,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Text(
                        text = if (stats.hasPractice) {
                            "${stats.weekMinutes} min this week · see progress"
                        } else {
                            "Your practice time will appear here"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                        maxLines = 1,
                    )
                }
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = NeonMint.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
