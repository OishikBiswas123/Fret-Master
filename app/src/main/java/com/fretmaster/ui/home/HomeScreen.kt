package com.fretmaster.ui.home

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fretmaster.FretMasterApp
import com.fretmaster.components.AnimatedBackground
import com.fretmaster.components.FeatureCard
import com.fretmaster.components.FeatureSectionHeader
import com.fretmaster.components.NeonGuitarHero
import com.fretmaster.components.features
import com.fretmaster.data.repository.DraftStore
import com.fretmaster.data.repository.TransposerDraft
import com.fretmaster.ui.settings.SettingsSheet
import com.fretmaster.ui.theme.BrassGold
import com.fretmaster.ui.theme.CardSurface
import com.fretmaster.ui.theme.DeepBlack
import com.fretmaster.ui.theme.RaisedSurface
import com.fretmaster.ui.theme.StrokeSubtle
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite

@Composable
fun HomeScreen(onNavigate: (String) -> Unit) {
    val app = LocalContext.current.applicationContext as FretMasterApp
    val settings by app.settingsStore.settings.collectAsState()
    var showSettings by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepBlack),
    ) {
        AnimatedBackground(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
        ) {
            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(390.dp),
            ) {
                NeonGuitarHero(modifier = Modifier.fillMaxSize())
                Surface(
                    onClick = { showSettings = true },
                    shape = CircleShape,
                    color = DeepBlack.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, StrokeSubtle),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = TextWhite,
                        modifier = Modifier
                            .padding(9.dp)
                            .size(20.dp),
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            val draft = remember { DraftStore(app).load() }
            if (draft != null) {
                ContinueCard(draft = draft, onClick = { onNavigate("transposer") })
                Spacer(Modifier.height(22.dp))
            }

            FeatureSectionHeader()
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Everything you need for a focused guitar session.",
                style = MaterialTheme.typography.bodyMedium.copy(color = TextGray),
            )

            Spacer(Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                features.forEach { feature ->
                    FeatureCard(
                        feature = feature,
                        onClick = { onNavigate(feature.route) },
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = "Built for fast practice: open a tool, make the change, keep playing.",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = TextWhite.copy(alpha = 0.62f),
                    fontWeight = FontWeight.Medium,
                ),
                modifier = Modifier.padding(bottom = 28.dp),
            )
        }
    }

    if (showSettings) {
        SettingsSheet(
            settings = settings,
            onA4Change = app.settingsStore::setA4,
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

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.32f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RaisedSurface,
                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.28f)),
            ) {
                Icon(
                    Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = BrassGold,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(20.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PICK UP WHERE YOU LEFT OFF",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = BrassGold,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = TextWhite,
                        fontWeight = FontWeight.SemiBold,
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
                tint = TextWhite.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
