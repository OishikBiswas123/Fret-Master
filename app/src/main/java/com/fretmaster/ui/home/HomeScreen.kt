package com.fretmaster.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fretmaster.components.AnimatedBackground
import com.fretmaster.components.FeatureCard
import com.fretmaster.components.NeonGuitarHero
import com.fretmaster.components.features
import com.fretmaster.ui.theme.DeepBlack

@Composable
fun HomeScreen(onNavigate: (String) -> Unit) {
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
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(16.dp))

            NeonGuitarHero(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(440.dp),
            )

            Spacer(Modifier.height(8.dp))

            features.forEach { feature ->
                FeatureCard(
                    feature = feature,
                    onClick = { onNavigate(feature.route) },
                )
            }

            Spacer(Modifier.height(36.dp))
        }
    }
}