package com.rmc8.android.urara.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.AccentColorOption
import com.rmc8.android.urara.data.local.ThemeMode
import com.rmc8.android.urara.data.local.ThemeSettings
import com.rmc8.android.urara.ui.components.UserAvatar
import com.rmc8.android.urara.ui.theme.UraraTheme
import com.rmc8.android.urara.ui.theme.accentPreviewColor
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeSettingsScreen(
    themeSettings: ThemeSettings,
    currentAvatarUrl: String?,
    currentDisplayName: String?,
    currentHandle: String?,
    onBackClick: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectLightAccentColor: (AccentColorOption) -> Unit,
    onSelectDarkAccentColor: (AccentColorOption) -> Unit,
    onFontScaleChange: (Float) -> Unit,
) {
    val isCurrentDark =
        when (themeSettings.themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    var editingDarkAccent by remember { mutableStateOf(isCurrentDark) }
    LaunchedEffect(isCurrentDark) {
        editingDarkAccent = isCurrentDark
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    expandedHeight = 48.dp,
                    title = {
                        Text(
                            text = stringResource(R.string.drawer_theme),
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                            )
                        }
                    },
                )
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Live preview card (reflects selected light/dark accent target)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.theme_preview_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                UraraTheme(
                    themeSettings =
                        themeSettings.copy(
                            themeMode = if (editingDarkAccent) ThemeMode.DARK else ThemeMode.LIGHT,
                            fontScale = 1.0f,
                        ),
                    applySystemBars = false,
                ) {
                    OutlinedCard(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        colors =
                            CardDefaults.outlinedCardColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            UserAvatar(
                                avatarUrl = currentAvatarUrl,
                                size = 40.dp,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = currentDisplayName?.takeIf { it.isNotBlank() } ?: "Urara",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "@${currentHandle?.takeIf { it.isNotBlank() } ?: "urara.bsky.social"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.theme_preview_sample),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = "#Urara  https://bsky.app",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            // Theme Mode (System / Light / Dark)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.theme_mode_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                val modes =
                    listOf(
                        ThemeMode.SYSTEM to R.string.theme_mode_system,
                        ThemeMode.LIGHT to R.string.theme_mode_light,
                        ThemeMode.DARK to R.string.theme_mode_dark,
                    )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { index, (mode, labelRes) ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                            selected = themeSettings.themeMode == mode,
                            onClick = { onSelectThemeMode(mode) },
                        ) {
                            Text(stringResource(labelRes), maxLines = 1)
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            // Accent Color per Theme (Light vs Dark)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.theme_accent_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )

                val targets =
                    listOf(
                        false to R.string.theme_accent_light,
                        true to R.string.theme_accent_dark,
                    )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    targets.forEachIndexed { index, (darkTarget, labelRes) ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = targets.size),
                            selected = editingDarkAccent == darkTarget,
                            onClick = { editingDarkAccent = darkTarget },
                        ) {
                            Text(stringResource(labelRes), maxLines = 1)
                        }
                    }
                }

                val selectedAccent =
                    if (editingDarkAccent) {
                        themeSettings.darkAccentColor
                    } else {
                        themeSettings.lightAccentColor
                    }

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AccentColorOption.entries.chunked(4).forEach { rowOptions ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            rowOptions.forEach { option ->
                                val selected = selectedAccent == option
                                val swatchColor = accentPreviewColor(option, editingDarkAccent)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (selected) {
                                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                                } else {
                                                    Color.Transparent
                                                },
                                            ).border(
                                                width = if (selected) 1.dp else 0.dp,
                                                color =
                                                    if (selected) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        Color.Transparent
                                                    },
                                                shape = RoundedCornerShape(10.dp),
                                            ).clickable {
                                                if (editingDarkAccent) {
                                                    onSelectDarkAccentColor(option)
                                                } else {
                                                    onSelectLightAccentColor(option)
                                                }
                                            }.padding(vertical = 5.dp, horizontal = 4.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier =
                                            Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor ?: MaterialTheme.colorScheme.primaryContainer)
                                                .border(
                                                    width = 0.5.dp,
                                                    color = MaterialTheme.colorScheme.outlineVariant,
                                                    shape = CircleShape,
                                                ),
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint =
                                                    if (swatchColor != null) {
                                                        if (editingDarkAccent) Color(0xFF111418) else Color.White
                                                    } else {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    },
                                                modifier = Modifier.size(16.dp),
                                            )
                                        } else if (option == AccentColorOption.DYNAMIC) {
                                            Icon(
                                                imageVector = Icons.Outlined.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = stringResource(accentLabelRes(option)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color =
                                            if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            // Font Size (0.85x - 1.30x)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.theme_font_size_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${(themeSettings.fontScale * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                val fontScaleState =
                    rememberSliderState(
                        value = themeSettings.fontScale,
                        steps = 8,
                        trackRange = ThemeSettings.MIN_FONT_SCALE..ThemeSettings.MAX_FONT_SCALE,
                    )
                LaunchedEffect(themeSettings.fontScale) {
                    if (fontScaleState.value != themeSettings.fontScale) {
                        fontScaleState.value = themeSettings.fontScale
                    }
                }
                Slider(
                    state = fontScaleState,
                    onValueChange = { raw ->
                        val stepped =
                            ((raw * 20f).roundToInt() / 20f)
                                .coerceIn(ThemeSettings.MIN_FONT_SCALE, ThemeSettings.MAX_FONT_SCALE)
                        fontScaleState.value = stepped
                        onFontScaleChange(stepped)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "85% - 130%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (themeSettings.fontScale != 1.0f) {
                        TextButton(onClick = { onFontScaleChange(1.0f) }) {
                            Text(stringResource(R.string.theme_font_size_reset))
                        }
                    } else {
                        Spacer(modifier = Modifier.height(1.dp))
                    }
                }
            }
        }
    }
}

private fun accentLabelRes(option: AccentColorOption): Int =
    when (option) {
        AccentColorOption.DYNAMIC -> R.string.theme_accent_dynamic
        AccentColorOption.RED -> R.string.theme_color_red
        AccentColorOption.VERMILION -> R.string.theme_color_vermilion
        AccentColorOption.ORANGE -> R.string.theme_color_orange
        AccentColorOption.AMBER -> R.string.theme_color_amber
        AccentColorOption.YELLOW -> R.string.theme_color_yellow
        AccentColorOption.LIME -> R.string.theme_color_lime
        AccentColorOption.OLIVE -> R.string.theme_color_olive
        AccentColorOption.FOREST -> R.string.theme_color_forest
        AccentColorOption.EMERALD -> R.string.theme_color_emerald
        AccentColorOption.TEAL -> R.string.theme_color_teal
        AccentColorOption.CYAN -> R.string.theme_color_cyan
        AccentColorOption.SKY -> R.string.theme_color_sky
        AccentColorOption.CERULEAN -> R.string.theme_color_cerulean
        AccentColorOption.BLUE -> R.string.theme_color_blue
        AccentColorOption.NAVY -> R.string.theme_color_navy
        AccentColorOption.INDIGO -> R.string.theme_color_indigo
        AccentColorOption.VIOLET -> R.string.theme_color_violet
        AccentColorOption.PLUM -> R.string.theme_color_plum
        AccentColorOption.LAVENDER -> R.string.theme_color_lavender
        AccentColorOption.PINK -> R.string.theme_color_pink
        AccentColorOption.ROSE -> R.string.theme_color_rose
        AccentColorOption.BURGUNDY -> R.string.theme_color_burgundy
        AccentColorOption.SLATE -> R.string.theme_color_slate
    }
