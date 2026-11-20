package com.fretmaster.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fretmaster.components.StudioShape
import com.fretmaster.components.StudioSmallShape
import com.fretmaster.data.repository.AppSettings
import com.fretmaster.data.repository.SettingsStore
import com.fretmaster.ui.theme.BrassGold
import com.fretmaster.ui.theme.CardSurface
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.RaisedSurface
import com.fretmaster.ui.theme.StrokeSubtle
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: AppSettings,
    onA4Change: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardSurface,
        shape = StudioShape,
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Tune, contentDescription = null, tint = BrassGold, modifier = Modifier.size(24.dp))
                Spacer(Modifier.size(10.dp))
                Text(
                    "Settings",
                    style = MaterialTheme.typography.headlineSmall.copy(color = TextWhite, fontWeight = FontWeight.ExtraBold),
                )
            }
            Spacer(Modifier.height(16.dp))

            Surface(
                shape = StudioSmallShape,
                color = RaisedSurface,
                border = BorderStroke(1.dp, StrokeSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Reference pitch",
                            style = MaterialTheme.typography.titleMedium.copy(color = TextWhite, fontWeight = FontWeight.Bold),
                        )
                        Text(
                            "A4 ${settings.a4.roundToInt()} Hz",
                            style = MaterialTheme.typography.titleMedium.copy(color = BrassGold, fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        "Tunes the whole instrument to your reference. Standard concert pitch is 440 Hz.",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                    )
                    Slider(
                        value = settings.a4,
                        onValueChange = onA4Change,
                        valueRange = SettingsStore.MIN_A4..SettingsStore.MAX_A4,
                        steps = (SettingsStore.MAX_A4 - SettingsStore.MIN_A4).toInt() - 1,
                        colors = SliderDefaults.colors(
                            thumbColor = BrassGold,
                            activeTrackColor = BrassGold,
                            inactiveTrackColor = StrokeSubtle,
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "${SettingsStore.MIN_A4.toInt()} Hz",
                            style = MaterialTheme.typography.labelSmall.copy(color = TextGray),
                        )
                        Text(
                            "${SettingsStore.MAX_A4.toInt()} Hz",
                            style = MaterialTheme.typography.labelSmall.copy(color = TextGray),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    TextButton(
                        onClick = { onA4Change(440f) },
                        enabled = settings.a4 != 440f,
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Icon(
                            Icons.Default.RestartAlt,
                            contentDescription = null,
                            tint = if (settings.a4 != 440f) ElectricBlue else TextGray,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            "Reset to 440 Hz",
                            color = if (settings.a4 != 440f) ElectricBlue else TextGray,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "FretMaster · guitar practice studio",
                style = MaterialTheme.typography.labelMedium.copy(color = TextGray),
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}
