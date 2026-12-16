package com.rmc8.android.urara.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.ImageLayoutMode
import com.rmc8.android.urara.ui.util.asString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentAndMediaSettingsScreen(
    onBackClick: () -> Unit,
    viewModel: ContentAndMediaViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val localSettings by viewModel.localSettings.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message.asString(context))
        viewModel.clearError()
    }

    val threadSortOptions =
        listOf(
            "hotness" to stringResource(R.string.settings_thread_sort_hotness),
            "oldest" to stringResource(R.string.settings_thread_sort_oldest),
            "newest" to stringResource(R.string.settings_thread_sort_newest),
            "most-likes" to stringResource(R.string.settings_thread_sort_most_likes),
        )

    Scaffold(
        topBar = {
            TopAppBar(
                expandedHeight = 48.dp,
                title = {
                    Text(
                        text = stringResource(R.string.drawer_content_media),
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
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState()),
            ) {
                SettingsSectionHeader(stringResource(R.string.settings_section_media_accessibility))
                ToggleSettingRow(
                    title = stringResource(R.string.settings_autoplay_videos),
                    subtitle = stringResource(R.string.settings_autoplay_videos_desc),
                    checked = localSettings.autoplayVideos,
                    onCheckedChange = viewModel::setAutoplayVideos,
                )
                ToggleSettingRow(
                    title = stringResource(R.string.settings_require_alt_text),
                    subtitle = stringResource(R.string.settings_require_alt_text_desc),
                    checked = localSettings.requireAltText,
                    onCheckedChange = viewModel::setRequireAltText,
                )
                ToggleSettingRow(
                    title = stringResource(R.string.settings_reduce_motion),
                    subtitle = stringResource(R.string.settings_reduce_motion_desc),
                    checked = localSettings.reduceMotion,
                    onCheckedChange = viewModel::setReduceMotion,
                )
                ToggleSettingRow(
                    title = stringResource(R.string.settings_hide_reaction_counts),
                    subtitle = stringResource(R.string.settings_hide_reaction_counts_desc),
                    checked = localSettings.hideReactionCounts,
                    onCheckedChange = viewModel::setHideReactionCounts,
                )
                ToggleSettingRow(
                    title = stringResource(R.string.settings_external_media_embeds),
                    subtitle = stringResource(R.string.settings_external_media_embeds_desc),
                    checked = localSettings.enableExternalMediaEmbeds,
                    onCheckedChange = viewModel::setEnableExternalMediaEmbeds,
                )

                SettingsSectionHeader(stringResource(R.string.settings_section_image_layout))
                val imageLayoutOptions =
                    listOf(
                        ImageLayoutMode.GRID to stringResource(R.string.settings_image_layout_grid),
                        ImageLayoutMode.HORIZONTAL_SQUARE to stringResource(R.string.settings_image_layout_horizontal_square),
                    )
                imageLayoutOptions.forEach { (mode, label) ->
                    val selected = localSettings.imageLayoutMode == mode
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.setImageLayoutMode(mode) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        RadioButton(
                            selected = selected,
                            onClick = null,
                        )
                    }
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }

                SettingsSectionHeader(stringResource(R.string.settings_section_following_feed))
                ToggleSettingRow(
                    title = stringResource(R.string.settings_hide_replies),
                    subtitle = null,
                    checked = uiState.feedView.hideReplies,
                    enabled = !uiState.isUpdating,
                    onCheckedChange = { checked ->
                        viewModel.updateFeedView { it.copy(hideReplies = checked) }
                    },
                )
                ToggleSettingRow(
                    title = stringResource(R.string.settings_hide_reposts),
                    subtitle = null,
                    checked = uiState.feedView.hideReposts,
                    enabled = !uiState.isUpdating,
                    onCheckedChange = { checked ->
                        viewModel.updateFeedView { it.copy(hideReposts = checked) }
                    },
                )
                ToggleSettingRow(
                    title = stringResource(R.string.settings_hide_quote_posts),
                    subtitle = null,
                    checked = uiState.feedView.hideQuotePosts,
                    enabled = !uiState.isUpdating,
                    onCheckedChange = { checked ->
                        viewModel.updateFeedView { it.copy(hideQuotePosts = checked) }
                    },
                )

                SettingsSectionHeader(stringResource(R.string.settings_section_thread))
                ToggleSettingRow(
                    title = stringResource(R.string.settings_thread_prioritize_followed),
                    subtitle = null,
                    checked = uiState.threadView.prioritizeFollowedUsers,
                    enabled = !uiState.isUpdating,
                    onCheckedChange = { checked ->
                        viewModel.updateThreadView { it.copy(prioritizeFollowedUsers = checked) }
                    },
                )
                threadSortOptions.forEach { (sortKey, label) ->
                    val selected = uiState.threadView.sort == sortKey
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !uiState.isUpdating) {
                                    viewModel.updateThreadView { it.copy(sort = sortKey) }
                                }.padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        RadioButton(
                            selected = selected,
                            onClick = null,
                        )
                    }
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp),
    )
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled) { onCheckedChange(!checked) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
    HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}
