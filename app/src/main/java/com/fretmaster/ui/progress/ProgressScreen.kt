package com.fretmaster.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fretmaster.components.StudioHeroPanel
import com.fretmaster.components.StudioPanel
import com.fretmaster.components.StudioScreen
import com.fretmaster.data.repository.PracticeLogStore
import com.fretmaster.music.PracticeStats
import com.fretmaster.music.computePracticeStats
import com.fretmaster.ui.theme.NeonCyan
import com.fretmaster.ui.theme.NeonMint
import com.fretmaster.ui.theme.NeonPink
import com.fretmaster.ui.theme.NeonViolet
import com.fretmaster.ui.theme.StrokeSubtle
import com.fretmaster.ui.theme.TextDimGray
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun ProgressScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val stats = remember {
        computePracticeStats(PracticeLogStore(context).load())
    }

    StudioScreen(
        title = "Progress",
        subtitle = "Practice log",
        accent = NeonMint,
        onBack = onBack,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            StudioHeroPanel(
                title = if (stats.streakDays > 0) {
                    "${stats.streakDays}-day streak"
                } else {
                    "Start a streak today"
                },
                subtitle = if (stats.hasPractice) {
                    "${stats.weekMinutes} minutes across the last seven days."
                } else {
                    "Time in a practice tool is logged automatically after 30 seconds."
                },
                icon = Icons.Default.Timeline,
                accent = NeonMint,
            )

            WeekPanel(stats)
            ToolsPanel(stats)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun WeekPanel(stats: PracticeStats) {
    StudioPanel(accent = NeonCyan) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "THIS WEEK",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = NeonCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                ),
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${stats.weekMinutes} min",
                style = MaterialTheme.typography.titleSmall.copy(
                    color = TextWhite,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
        Spacer(Modifier.height(14.dp))

        val peak = stats.days.maxOfOrNull { it.minutes }?.coerceAtLeast(1) ?: 1
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            stats.days.forEach { day ->
                val fraction = day.minutes.toFloat() / peak
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Text(
                        text = if (day.minutes > 0) day.minutes.toString() else "",
                        style = MaterialTheme.typography.labelSmall.copy(color = NeonMint),
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((96 * fraction).coerceAtLeast(4f).dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (day.minutes > 0) {
                                    NeonMint.copy(alpha = 0.55f + 0.35f * fraction)
                                } else {
                                    StrokeSubtle.copy(alpha = 0.4f)
                                },
                            ),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            stats.days.forEach { day ->
                Text(
                    text = day.date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall.copy(color = TextDimGray),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ToolsPanel(stats: PracticeStats) {
    StudioPanel(accent = NeonViolet) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.LocalFireDepartment,
                contentDescription = null,
                tint = NeonPink,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.size(6.dp))
            Text(
                text = "WHERE THE TIME WENT",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = NeonViolet,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                ),
            )
        }
        Spacer(Modifier.height(10.dp))

        if (stats.tools.isEmpty()) {
            Text(
                text = "No sessions yet. Open any practice tool for half a minute and it will show up here.",
                style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
            )
        } else {
            val peak = stats.tools.first().minutes.coerceAtLeast(1)
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                stats.tools.forEach { tool ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = tool.tool,
                            style = MaterialTheme.typography.bodySmall.copy(color = TextWhite),
                            modifier = Modifier.weight(1.4f),
                        )
                        Box(
                            modifier = Modifier
                                .weight(1.6f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(StrokeSubtle.copy(alpha = 0.35f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(tool.minutes.toFloat() / peak)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(NeonViolet.copy(alpha = 0.75f)),
                            )
                        }
                        Text(
                            text = "${tool.minutes}m",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = TextGray,
                                fontWeight = FontWeight.Bold,
                            ),
                            textAlign = TextAlign.End,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        }
    }
}
