package com.fretmaster.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import com.fretmaster.ui.settings.SettingsSheet
import com.fretmaster.ui.theme.DeepBlack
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
