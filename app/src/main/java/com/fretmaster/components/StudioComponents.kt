package com.fretmaster.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fretmaster.ui.theme.CardSurface
import com.fretmaster.ui.theme.DeepBlack
import com.fretmaster.ui.theme.LocalStageMode
import com.fretmaster.ui.theme.NeonViolet
import com.fretmaster.ui.theme.RaisedSurface
import com.fretmaster.ui.theme.StrokeSubtle
import com.fretmaster.ui.theme.TextDimGray
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite

val StudioShape = RoundedCornerShape(24.dp)
val StudioSmallShape = RoundedCornerShape(16.dp)

@Composable
fun StudioScreen(
    title: String,
    subtitle: String,
    accent: Color,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val stageMode = LocalStageMode.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (stageMode) Color.Black else DeepBlack),
    ) {
        if (!stageMode) {
            AnimatedBackground(Modifier.fillMaxSize())
        }
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                if (snackbarHostState != null) SnackbarHost(hostState = snackbarHostState)
            },
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 10.dp, start = 12.dp, end = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(RaisedSurface.copy(alpha = 0.72f))
                                .border(
                                    1.dp,
                                    Brush.linearGradient(
                                        listOf(accent.copy(alpha = 0.55f), StrokeSubtle.copy(alpha = 0.55f)),
                                    ),
                                    RoundedCornerShape(14.dp),
                                ),
                        ) {
                            IconButton(onClick = onBack, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = TextWhite,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 14.dp),
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = TextWhite,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                            Text(
                                text = subtitle.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(color = accent),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), content = actions)
                    }
                    Spacer(Modifier.height(10.dp))
                    NeonHairline(colors = listOf(accent, NeonViolet, accent))
                }
            },
            content = { padding -> content(padding) },
        )
    }
}

@Composable
fun StudioIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
) {
    Box(
        modifier = modifier
            .size(42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(RaisedSurface.copy(alpha = 0.72f))
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.60f), StrokeSubtle.copy(alpha = 0.50f)),
                ),
                RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = accent, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun StudioPanel(
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    content: @Composable ColumnScope.() -> Unit,
) {
    NeonCard(
        modifier = modifier.fillMaxWidth(),
        shape = StudioShape,
        borderColors = listOf(
            accent.copy(alpha = 0.55f),
            NeonViolet.copy(alpha = 0.30f),
            StrokeSubtle.copy(alpha = 0.60f),
        ),
        fill = Brush.verticalGradient(
            colors = listOf(
                accent.copy(alpha = 0.14f),
                RaisedSurface.copy(alpha = 0.72f),
                CardSurface.copy(alpha = 0.94f),
            ),
        ),
    ) {
        Column(modifier = Modifier.padding(18.dp), content = content)
    }
}

@Composable
fun StudioHeroPanel(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
) {
    StudioPanel(modifier = modifier, accent = accent) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.10f)),
                        ),
                    )
                    .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                )
            }
            trailing?.invoke()
        }
    }
}

@Composable
fun StudioPillButton(
    text: String,
    onClick: () -> Unit,
    accent: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.textButtonColors(
            containerColor = accent.copy(alpha = 0.16f),
        ),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
        }
        Text(text, color = TextWhite, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun StudioTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = 8,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = label?.let { { Text(it) } },
        placeholder = placeholder?.let { { Text(it, color = TextDimGray) } },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        textStyle = textStyle.copy(color = TextWhite),
        shape = StudioSmallShape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = TextWhite,
            unfocusedTextColor = TextWhite,
            focusedBorderColor = accent,
            unfocusedBorderColor = StrokeSubtle.copy(alpha = 0.9f),
            focusedLabelColor = accent,
            unfocusedLabelColor = TextGray,
            cursorColor = accent,
            focusedContainerColor = RaisedSurface.copy(alpha = 0.55f),
            unfocusedContainerColor = RaisedSurface.copy(alpha = 0.40f),
        ),
    )
}

@Composable
fun StudioChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
) {
    val shape = RoundedCornerShape(50)
    val background = if (selected) {
        Brush.horizontalGradient(
            listOf(accent.copy(alpha = 0.34f), NeonViolet.copy(alpha = 0.22f)),
        )
    } else {
        Brush.horizontalGradient(
            listOf(RaisedSurface.copy(alpha = 0.60f), RaisedSurface.copy(alpha = 0.38f)),
        )
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(background)
            .border(
                1.dp,
                if (selected) accent.copy(alpha = 0.85f) else StrokeSubtle.copy(alpha = 0.75f),
                shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                color = if (selected) TextWhite else TextGray,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
        )
    }
}

/**
 * Compact segmented control: one equal-width surface per option.
 * Used for instrument pickers (guitar/ukulele, acoustic/electric).
 */
@Composable
fun SegmentedTabs(
    items: List<String>,
    selectedIndex: Int,
    accent: Color,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(StudioSmallShape)
            .background(RaisedSurface.copy(alpha = 0.52f))
            .border(1.dp, StrokeSubtle.copy(alpha = 0.8f), StudioSmallShape)
            .padding(4.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            items.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val shape = RoundedCornerShape(12.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(
                            if (selected) {
                                Brush.horizontalGradient(
                                    listOf(accent.copy(alpha = 0.46f), NeonViolet.copy(alpha = 0.30f)),
                                )
                            } else {
                                Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                            },
                        )
                        .border(
                            1.dp,
                            if (selected) accent.copy(alpha = 0.75f) else Color.Transparent,
                            shape,
                        )
                        .clickable { onSelect(index) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = if (selected) TextWhite else TextGray.copy(alpha = 0.9f),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                    )
                }
            }
        }
    }
}
