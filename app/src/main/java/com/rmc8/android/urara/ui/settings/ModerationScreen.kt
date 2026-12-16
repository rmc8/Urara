package com.rmc8.android.urara.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.remote.model.AuthorProfile
import com.rmc8.android.urara.data.remote.model.LabelerViewInfo
import com.rmc8.android.urara.ui.components.UserAvatar
import com.rmc8.android.urara.ui.util.asString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModerationScreen(
    onBackClick: () -> Unit,
    onAuthorClick: (String) -> Unit,
    viewModel: ModerationViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var newWord by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(uiState.errorMessage) {
        val msg = uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg.asString(context))
        viewModel.clearError()
    }

    val tabs =
        listOf(
            stringResource(R.string.moderation_tab_mutes),
            stringResource(R.string.moderation_tab_blocks),
            stringResource(R.string.moderation_tab_words),
            stringResource(R.string.moderation_tab_filters),
        )

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    expandedHeight = 48.dp,
                    title = {
                        Text(
                            text = stringResource(R.string.drawer_moderation),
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
                SecondaryScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    edgePadding = 8.dp,
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
            when (selectedTab) {
                0 -> {
                    ActorModerationList(
                        actors = uiState.mutes,
                        emptyText = stringResource(R.string.moderation_empty_mutes),
                        actionLabel = stringResource(R.string.moderation_unmute),
                        onAuthorClick = onAuthorClick,
                        onActionClick = { actor -> viewModel.unmuteActor(actor.did) },
                        modifier = Modifier.padding(innerPadding),
                    )
                }

                1 -> {
                    ActorModerationList(
                        actors = uiState.blocks,
                        emptyText = stringResource(R.string.moderation_empty_blocks),
                        actionLabel = stringResource(R.string.moderation_unblock),
                        onAuthorClick = onAuthorClick,
                        onActionClick = { actor -> viewModel.unblockActor(actor) },
                        modifier = Modifier.padding(innerPadding),
                    )
                }

                2 -> {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                    ) {
                        var muteMode by remember { mutableStateOf(0) } // 0=Server, 1=Local, 2=Regex
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            OutlinedTextField(
                                value = newWord,
                                onValueChange = { newWord = it },
                                label = { Text(stringResource(R.string.moderation_add_word_label)) },
                                singleLine = true,
                                enabled = !uiState.isUpdatingWord,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = {
                                    when (muteMode) {
                                        0 -> viewModel.addMutedWord(newWord)
                                        1 -> viewModel.addLocalMuteRule(newWord, isRegex = false)
                                        2 -> viewModel.addLocalMuteRule(newWord, isRegex = true)
                                    }
                                    newWord = ""
                                },
                                enabled = newWord.isNotBlank() && !uiState.isUpdatingWord,
                            ) {
                                if (uiState.isUpdatingWord) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                } else {
                                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                                }
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = 8.dp),
                        ) {
                            FilterChip(
                                selected = muteMode == 0,
                                onClick = { muteMode = 0 },
                                label = { Text(stringResource(R.string.moderation_mode_server)) },
                            )
                            FilterChip(
                                selected = muteMode == 1,
                                onClick = { muteMode = 1 },
                                label = { Text(stringResource(R.string.moderation_mode_local)) },
                            )
                            FilterChip(
                                selected = muteMode == 2,
                                onClick = { muteMode = 2 },
                                label = { Text(stringResource(R.string.moderation_mode_regex)) },
                            )
                        }
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        if (uiState.mutedWords.isEmpty() && uiState.localMuteRules.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.moderation_empty_words),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                items(
                                    items = uiState.localMuteRules,
                                    key = { "local:${it.id}" },
                                ) { rule ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 10.dp),
                                    ) {
                                        Text(
                                            text = if (rule.isRegex) "[Regex] ${rule.pattern}" else "[Local] ${rule.pattern}",
                                            style = MaterialTheme.typography.bodyLarge,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        IconButton(
                                            onClick = { viewModel.removeLocalMuteRule(rule.id) },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = stringResource(R.string.moderation_remove_word),
                                            )
                                        }
                                    }
                                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                }
                                items(
                                    items = uiState.mutedWords,
                                    key = { it.id ?: it.value },
                                ) { word ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 10.dp),
                                    ) {
                                        Text(
                                            text = word.value,
                                            style = MaterialTheme.typography.bodyLarge,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        IconButton(
                                            onClick = { viewModel.removeMutedWord(word.id ?: word.value) },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = stringResource(R.string.moderation_remove_word),
                                            )
                                        }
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

                else -> {
                    ContentFilterSettingsTab(
                        adultContentEnabled = uiState.contentPrefs.adultContentEnabled,
                        labelVisibilities = uiState.contentPrefs.labelVisibilities,
                        labelers = uiState.labelers,
                        isUpdating = uiState.isUpdatingFilter,
                        onToggleAdultContent = viewModel::setAdultContentEnabled,
                        onSelectLabelVisibility = viewModel::setContentLabelVisibility,
                        onRemoveLabeler = viewModel::removeSubscribedLabeler,
                        onAuthorClick = onAuthorClick,
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                    )
                }
            }
        }
    }
}

@Composable
private fun ContentFilterSettingsTab(
    adultContentEnabled: Boolean,
    labelVisibilities: Map<String, String>,
    labelers: List<LabelerViewInfo>,
    isUpdating: Boolean,
    onToggleAdultContent: (Boolean) -> Unit,
    onSelectLabelVisibility: (String, String) -> Unit,
    onRemoveLabeler: (String) -> Unit,
    onAuthorClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val labelRows =
        listOf(
            "porn" to stringResource(R.string.moderation_label_porn),
            "sexual" to stringResource(R.string.moderation_label_sexual),
            "graphic-media" to stringResource(R.string.moderation_label_graphic),
            "nudity" to stringResource(R.string.moderation_label_nudity),
        )
    val visibilityOptions =
        listOf(
            "hide" to stringResource(R.string.moderation_vis_hide),
            "warn" to stringResource(R.string.moderation_vis_warn),
            "ignore" to stringResource(R.string.moderation_vis_show),
        )

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.moderation_adult_content_title),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = stringResource(R.string.moderation_adult_content_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = adultContentEnabled,
                onCheckedChange = onToggleAdultContent,
                enabled = !isUpdating,
            )
        }
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )

        labelRows.forEach { (key, title) ->
            val current = labelVisibilities[key] ?: if (key == "porn") "hide" else "warn"
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    visibilityOptions.forEach { (visValue, visLabel) ->
                        FilterChip(
                            selected = current == visValue,
                            onClick = { onSelectLabelVisibility(key, visValue) },
                            enabled = !isUpdating && (adultContentEnabled || key != "porn"),
                            label = { Text(visLabel, maxLines = 1) },
                        )
                    }
                }
            }
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }

        Text(
            text = stringResource(R.string.moderation_section_labelers),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp),
        )
        if (labelers.isEmpty()) {
            Text(
                text = stringResource(R.string.moderation_empty_labelers),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        } else {
            labelers.forEach { labeler ->
                val creator = labeler.creator
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable(enabled = creator != null) {
                                creator?.did?.let(onAuthorClick)
                            }.padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    UserAvatar(avatarUrl = creator?.avatar, size = 38.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text =
                                creator?.displayName?.takeIf { it.isNotBlank() }
                                    ?: creator?.handle
                                    ?: labeler.uri,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        creator?.handle?.let {
                            Text(
                                text = "@$it",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (creator != null) {
                        OutlinedButton(
                            onClick = { onRemoveLabeler(creator.did) },
                            enabled = !isUpdating,
                        ) {
                            Text(stringResource(R.string.moderation_labeler_remove))
                        }
                    }
                }
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }
    }
}

@Composable
private fun ActorModerationList(
    actors: List<AuthorProfile>,
    emptyText: String,
    actionLabel: String,
    onAuthorClick: (String) -> Unit,
    onActionClick: (AuthorProfile) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (actors.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        LazyColumn(modifier = modifier.fillMaxSize()) {
            items(actors, key = { it.did }) { actor ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable { onAuthorClick(actor.did) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    UserAvatar(avatarUrl = actor.avatar, size = 40.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = actor.displayName?.takeIf { it.isNotBlank() } ?: "@${actor.handle}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "@${actor.handle}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(onClick = { onActionClick(actor) }) {
                        Text(actionLabel)
                    }
                }
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }
    }
}
