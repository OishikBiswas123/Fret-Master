package com.fretmaster.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fretmaster.components.NeonCard
import com.fretmaster.components.NeonHairline
import com.fretmaster.components.StudioShape
import com.fretmaster.components.StudioSmallShape
import com.fretmaster.data.repository.AppSettings
import com.fretmaster.data.repository.SettingsStore
import com.fretmaster.ui.theme.CardSurface
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.InkBlack
import com.fretmaster.ui.theme.NeonCyan
import com.fretmaster.ui.theme.NeonPink
import com.fretmaster.ui.theme.NeonViolet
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
    onLeftHandedChange: (Boolean) -> Unit,
    onStageModeChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardSurface,
        contentColor = TextWhite,
        shape = StudioShape,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(NeonCyan, NeonViolet, NeonPink),
                        ),
                    ),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(NeonCyan.copy(alpha = 0.16f))
                        .border(1.dp, NeonCyan.copy(alpha = 0.50f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        "Settings",
                        style = MaterialTheme.typography.headlineSmall.copy(color = TextWhite, fontWeight = FontWeight.Bold),
                    )
                    Text(
                        "STUDIO PREFERENCES",
                        style = MaterialTheme.typography.labelSmall.copy(color = NeonCyan),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            NeonHairline(colors = listOf(NeonCyan, NeonViolet, NeonPink))
            Spacer(Modifier.height(16.dp))

            NeonCard(
                modifier = Modifier.fillMaxWidth(),
                shape = StudioSmallShape,
                borderColors = listOf(NeonCyan.copy(alpha = 0.60f), NeonViolet.copy(alpha = 0.30f), StrokeSubtle.copy(alpha = 0.55f)),
                fill = Brush.verticalGradient(
                    listOf(InkBlack, CardSurface.copy(alpha = 0.98f)),
                ),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(NeonCyan),
                            )
                            Text(
                                "A4 ${settings.a4.roundToInt()} Hz",
                                style = MaterialTheme.typography.titleMedium.copy(color = NeonCyan, fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                    Spacer(Modifier.height(3.dp))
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
                            thumbColor = NeonCyan,
                            activeTrackColor = NeonCyan,
                            inactiveTrackColor = RaisedSurface,
                            activeTickColor = InkBlack,
                            inactiveTickColor = StrokeSubtle,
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
                        shape = RoundedCornerShape(12.dp),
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

            Spacer(Modifier.height(14.dp))

            NeonCard(
                modifier = Modifier.fillMaxWidth(),
                shape = StudioSmallShape,
                borderColors = listOf(NeonViolet.copy(alpha = 0.55f), NeonPink.copy(alpha = 0.30f), StrokeSubtle.copy(alpha = 0.55f)),
                fill = Brush.verticalGradient(
                    listOf(InkBlack, CardSurface.copy(alpha = 0.98f)),
                ),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "Play style",
                        style = MaterialTheme.typography.titleMedium.copy(color = TextWhite, fontWeight = FontWeight.Bold),
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "Make FretMaster fit how you actually hold the guitar.",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                    )
                    Spacer(Modifier.height(14.dp))
                    SettingToggleRow(
                        title = "Left-handed mode",
                        detail = "Mirror chord diagrams for a left-handed guitar.",
                        checked = settings.leftHanded,
                        accent = NeonViolet,
                        onCheckedChange = onLeftHandedChange,
                    )
                    Spacer(Modifier.height(10.dp))
                    SettingToggleRow(
                        title = "Stage mode",
                        detail = "Pure black, bright text, screen stays awake.",
                        checked = settings.stageMode,
                        accent = NeonPink,
                        onCheckedChange = onStageModeChange,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "FretMaster · guitar practice studio",
                    style = MaterialTheme.typography.labelMedium.copy(color = TextGray),
                )
                Text(
                    "V1.0",
                    style = MaterialTheme.typography.labelMedium.copy(color = NeonPink.copy(alpha = 0.8f)),
                )
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    detail: String,
    checked: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall.copy(color = TextWhite, fontWeight = FontWeight.SemiBold),
            )
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = InkBlack,
                checkedTrackColor = accent,
                checkedBorderColor = accent,
                uncheckedThumbColor = TextGray,
                uncheckedTrackColor = RaisedSurface,
                uncheckedBorderColor = StrokeSubtle,
            ),
        )
    }
}
