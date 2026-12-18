package com.rmc8.android.urara.ui.feeds

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import com.rmc8.android.urara.data.remote.model.GeneratorView
import com.rmc8.android.urara.ui.components.UserAvatar
import com.rmc8.android.urara.ui.util.CountFormatter
import com.rmc8.android.urara.ui.util.asString
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedsScreen(
    onBackClick: () -> Unit,
    onOpenFeed: (GeneratorView) -> Unit,
    onFeedsUpdated: () -> Unit,
    viewModel: FeedsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val currentHasChanges by rememberUpdatedState(uiState.hasChanges)
    val currentOnFeedsUpdated by rememberUpdatedState(onFeedsUpdated)
    DisposableEffect(Unit) {
        onDispose {
            if (currentHasChanges) {
                currentOnFeedsUpdated()
            }
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        val msg = uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg.asString(context))
    }

    val tabs =
        listOf(
            stringResource(R.string.feeds_tab_my_feeds),
            stringResource(R.string.feeds_tab_discover),
        )
    val pagerState =
        rememberPagerState(
            initialPage = selectedTab,
            pageCount = { tabs.size },
        )
    LaunchedEffect(selectedTab) {
        if (pagerState.currentPage != selectedTab) {
            pagerState.animateScrollToPage(selectedTab)
        }
    }
    SideEffect(pagerState.settledPage) {
        if (selectedTab != pagerState.settledPage) {
            selectedTab = pagerState.settledPage
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    expandedHeight = 48.dp,
                    title = {
                        Text(
                            text = stringResource(R.string.drawer_feeds),
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                if (uiState.hasChanges) {
                                    onFeedsUpdated()
                                }
                                onBackClick()
                            },
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                            )
                        }
                    },
                )
                SecondaryTabRow(selectedTabIndex = selectedTab) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        if (uiState.isLoading) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            HorizontalPager(
                state = pagerState,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(padding),
            ) { page ->
                when (page) {
                    0 -> {
                        MyFeedsTab(
                            uiState = uiState,
                            modifier = Modifier.fillMaxSize(),
                            onOpenFeed = onOpenFeed,
                            onTogglePin = viewModel::togglePinFeed,
                            onToggleSave = viewModel::toggleSaveFeed,
                            onMovePinned = viewModel::movePinnedFeed,
                            onDiscoverClick = { selectedTab = 1 },
                        )
                    }

                    else -> {
                        DiscoverFeedsTab(
                            uiState = uiState,
                            modifier = Modifier.fillMaxSize(),
                            onSearchQueryChange = viewModel::onSearchQueryChange,
                            onOpenFeed = onOpenFeed,
                            onToggleSave = viewModel::toggleSaveFeed,
                            onTogglePin = viewModel::togglePinFeed,
                            onLoadMore = viewModel::loadMoreDiscover,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MyFeedsTab(
    uiState: FeedsUiState,
    modifier: Modifier = Modifier,
    onOpenFeed: (GeneratorView) -> Unit,
    onTogglePin: (GeneratorView) -> Unit,
    onToggleSave: (GeneratorView) -> Unit,
    onMovePinned: (String, Int) -> Unit,
    onDiscoverClick: () -> Unit,
) {
    val pinned = uiState.pinnedFeeds
    val unpinned = uiState.unpinnedSavedFeeds
    val created = uiState.createdFeeds

    if (pinned.isEmpty() && unpinned.isEmpty() && created.isEmpty()) {
        Box(
            modifier = modifier.padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.feeds_empty_saved),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = onDiscoverClick) {
                    Text(stringResource(R.string.feeds_discover_cta))
                }
            }
        }
        return
    }

    LazyColumn(modifier = modifier) {
        item(key = "header_pinned") {
            SectionHeader(title = stringResource(R.string.feeds_section_pinned))
        }
        if (pinned.isEmpty()) {
            item(key = "empty_pinned") {
                Text(
                    text = stringResource(R.string.feeds_empty_pinned),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        } else {
            itemsIndexed(
                items = pinned,
                key = { _, entry -> "pinned_${entry.generator.uri}" },
            ) { index, entry ->
                SavedFeedRow(
                    generator = entry.generator,
                    isPinned = true,
                    canMoveUp = index > 0,
                    canMoveDown = index < pinned.lastIndex,
                    isUpdating = uiState.isUpdating,
                    onClick = { onOpenFeed(entry.generator) },
                    onTogglePin = { onTogglePin(entry.generator) },
                    onRemove = { onToggleSave(entry.generator) },
                    onMoveUp = { onMovePinned(entry.generator.uri, -1) },
                    onMoveDown = { onMovePinned(entry.generator.uri, +1) },
                )
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }

        item(key = "header_saved") {
            Spacer(modifier = Modifier.height(8.dp))
            SectionHeader(title = stringResource(R.string.feeds_section_saved))
        }
        if (unpinned.isEmpty()) {
            item(key = "empty_saved") {
                Text(
                    text = stringResource(R.string.feeds_empty_unpinned),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        } else {
            items(
                items = unpinned,
                key = { entry -> "saved_${entry.generator.uri}" },
            ) { entry ->
                SavedFeedRow(
                    generator = entry.generator,
                    isPinned = false,
                    canMoveUp = false,
                    canMoveDown = false,
                    isUpdating = uiState.isUpdating,
                    onClick = { onOpenFeed(entry.generator) },
                    onTogglePin = { onTogglePin(entry.generator) },
                    onRemove = { onToggleSave(entry.generator) },
                    onMoveUp = {},
                    onMoveDown = {},
                )
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }

        if (created.isNotEmpty()) {
            item(key = "header_created") {
                Spacer(modifier = Modifier.height(8.dp))
                SectionHeader(title = stringResource(R.string.feeds_section_created))
            }
            val savedUris = uiState.savedFeedUris
            val pinnedUris = uiState.pinnedFeedUris
            items(
                items = created,
                key = { feed -> "created_${feed.uri}" },
            ) { feed ->
                DiscoverFeedRow(
                    generator = feed,
                    isSaved = feed.uri in savedUris,
                    isPinned = feed.uri in pinnedUris,
                    isUpdating = uiState.isUpdating,
                    onClick = { onOpenFeed(feed) },
                    onToggleSave = { onToggleSave(feed) },
                    onTogglePin = { onTogglePin(feed) },
                )
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }
    }
}

@Composable
private fun DiscoverFeedsTab(
    uiState: FeedsUiState,
    modifier: Modifier = Modifier,
    onSearchQueryChange: (String) -> Unit,
    onOpenFeed: (GeneratorView) -> Unit,
    onToggleSave: (GeneratorView) -> Unit,
    onTogglePin: (GeneratorView) -> Unit,
    onLoadMore: () -> Unit,
) {
    val listState = rememberLazyListState()
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(listState, uiState.discoverFeeds.size, uiState.discoverCursor) {
        val feedCount = uiState.discoverFeeds.size
        if (uiState.discoverCursor == null || feedCount == 0) return@LaunchedEffect
        snapshotFlow {
            val lastVisible =
                listState.layoutInfo.visibleItemsInfo
                    .lastOrNull()
                    ?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= feedCount - 4
        }.distinctUntilChanged().collect { nearEnd ->
            if (nearEnd) {
                currentOnLoadMore()
            }
        }
    }

    Column(modifier = modifier) {
        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchQueryChange,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            placeholder = { Text(stringResource(R.string.feeds_search_hint)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                )
            },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cd_close),
                        )
                    }
                }
            },
            singleLine = true,
        )

        if (uiState.isSearching) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
            }
        } else if (uiState.discoverFeeds.isEmpty()) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.feeds_empty_discover),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            val savedUris = uiState.savedFeedUris
            val pinnedUris = uiState.pinnedFeedUris
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
            ) {
                items(
                    items = uiState.discoverFeeds,
                    key = { it.uri },
                ) { feed ->
                    val isSaved = feed.uri in savedUris
                    val isPinned = feed.uri in pinnedUris
                    DiscoverFeedRow(
                        generator = feed,
                        isSaved = isSaved,
                        isPinned = isPinned,
                        isUpdating = uiState.isUpdating,
                        onClick = { onOpenFeed(feed) },
                        onToggleSave = { onToggleSave(feed) },
                        onTogglePin = { onTogglePin(feed) },
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
                if (uiState.isLoadingMore) {
                    item(key = "loading_more") {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        }
                    }
                } else if (uiState.discoverCursor != null) {
                    item(key = "load_more_btn") {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            TextButton(onClick = onLoadMore) {
                                Text(stringResource(R.string.feeds_load_more))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
    )
}

@Composable
private fun SavedFeedRow(
    generator: GeneratorView,
    isPinned: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    isUpdating: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onRemove: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        UserAvatar(
            avatarUrl = generator.avatar,
            size = 42.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = generator.displayName.ifBlank { generator.uri },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            generator.creator?.handle?.takeIf { it.isNotBlank() }?.let { handle ->
                Text(
                    text = "@$handle",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            generator.description?.takeIf { it.isNotBlank() }?.let { desc ->
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (isPinned) {
            IconButton(
                onClick = onMoveUp,
                enabled = canMoveUp && !isUpdating,
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowUpward,
                    contentDescription = stringResource(R.string.feeds_cd_move_up),
                    tint =
                        if (canMoveUp) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                        },
                )
            }
            IconButton(
                onClick = onMoveDown,
                enabled = canMoveDown && !isUpdating,
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowDownward,
                    contentDescription = stringResource(R.string.feeds_cd_move_down),
                    tint =
                        if (canMoveDown) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                        },
                )
            }
        }
        IconButton(
            onClick = onTogglePin,
            enabled = !isUpdating,
        ) {
            Icon(
                imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                contentDescription =
                    stringResource(
                        if (isPinned) R.string.feeds_cd_unpin else R.string.feeds_cd_pin,
                    ),
                tint =
                    if (isPinned) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
        }
        IconButton(
            onClick = onRemove,
            enabled = !isUpdating,
        ) {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = stringResource(R.string.feeds_cd_remove),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DiscoverFeedRow(
    generator: GeneratorView,
    isSaved: Boolean,
    isPinned: Boolean,
    isUpdating: Boolean,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
    onTogglePin: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        UserAvatar(
            avatarUrl = generator.avatar,
            size = 42.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = generator.displayName.ifBlank { generator.uri },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val metaParts =
                buildList {
                    generator.creator
                        ?.handle
                        ?.takeIf { it.isNotBlank() }
                        ?.let { add("@$it") }
                    generator.likeCount?.let {
                        add(stringResource(R.string.feeds_likes_count, CountFormatter.formatCompact(it)))
                    }
                }
            if (metaParts.isNotEmpty()) {
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            generator.description?.takeIf { it.isNotBlank() }?.let { desc ->
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(
            onClick = onTogglePin,
            enabled = !isUpdating,
        ) {
            Icon(
                imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                contentDescription =
                    stringResource(
                        if (isPinned) R.string.feeds_cd_unpin else R.string.feeds_cd_pin,
                    ),
                tint =
                    if (isPinned) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
        }
        IconButton(
            onClick = onToggleSave,
            enabled = !isUpdating,
        ) {
            Icon(
                imageVector = if (isSaved) Icons.Default.Check else Icons.Default.Add,
                contentDescription =
                    stringResource(
                        if (isSaved) R.string.feeds_cd_remove else R.string.feeds_cd_save,
                    ),
                tint =
                    if (isSaved) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
        }
    }
}
