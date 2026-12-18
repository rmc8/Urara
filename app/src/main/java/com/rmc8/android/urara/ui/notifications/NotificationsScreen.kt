package com.rmc8.android.urara.ui.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rmc8.android.urara.R
import com.rmc8.android.urara.ui.components.EmptyWithRetryState
import com.rmc8.android.urara.ui.components.ScrollToTopButton
import com.rmc8.android.urara.ui.components.UserAvatar
import com.rmc8.android.urara.ui.util.asString
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    onPostClick: (String) -> Unit,
    onAuthorClick: (String) -> Unit,
    currentAvatarUrl: String? = null,
    onMenuClick: () -> Unit = {},
    onOwnProfileClick: () -> Unit = {},
    bottomBarPadding: PaddingValues = PaddingValues(0.dp),
    viewModel: NotificationsViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val allListState = rememberLazyListState()
    val mentionsListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs =
        listOf(
            stringResource(R.string.notif_tab_all),
            stringResource(R.string.notif_tab_mentions),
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

    SideEffect(Unit) {
        viewModel.loadInitial()
    }

    SideEffect(selectedTab) {
        if (selectedTab == 1) {
            viewModel.loadMentionsIfNeeded()
        }
    }

    LaunchedEffect(selectedTab, allListState, mentionsListState) {
        val activeState = if (selectedTab == 0) allListState else mentionsListState
        snapshotFlow {
            val lastVisible =
                activeState.layoutInfo.visibleItemsInfo
                    .lastOrNull()
                    ?.index ?: 0
            val total = activeState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 5
        }.distinctUntilChanged().collect { nearEnd ->
            if (nearEnd) {
                if (selectedTab == 0) {
                    viewModel.loadMore()
                } else {
                    viewModel.loadMoreMentions()
                }
            }
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message.asString(context))
            viewModel.clearError()
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    expandedHeight = 48.dp,
                    navigationIcon = {
                        IconButton(onClick = onMenuClick) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = stringResource(R.string.cd_menu),
                            )
                        }
                    },
                    title = {
                        Text(
                            text = stringResource(R.string.nav_notifications),
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    actions = {
                        IconButton(onClick = onOwnProfileClick) {
                            if (!currentAvatarUrl.isNullOrBlank()) {
                                UserAvatar(
                                    avatarUrl = currentAvatarUrl,
                                    size = 28.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = stringResource(R.string.nav_profile),
                                )
                            }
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
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
                    .padding(bottom = bottomBarPadding.calculateBottomPadding()),
        ) {
            when {
                uiState.isInitialLoading && uiState.groupedNotifications.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                uiState.groupedNotifications.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        EmptyWithRetryState(
                            message = stringResource(R.string.notif_empty),
                            onRetry = viewModel::loadInitial,
                        )
                    }
                }

                else -> {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        val itemsForPage =
                            if (page == 0) {
                                uiState.groupedNotifications
                            } else {
                                uiState.mentions.map { n ->
                                    GroupedNotificationUiModel(
                                        id = n.uri,
                                        reason = n.reason,
                                        actors =
                                            listOf(
                                                NotificationActorUi(
                                                    did = n.authorDid,
                                                    displayName = n.authorDisplayName,
                                                    handle = n.authorHandle,
                                                    avatarUrl = n.authorAvatarUrl,
                                                ),
                                            ),
                                        targetPostUri = n.targetPostUri,
                                        previewText = n.previewText,
                                        relativeTime = n.relativeTime,
                                        isRead = n.isRead,
                                    )
                                }
                            }
                        if (page == 1 && uiState.isMentionsLoading && itemsForPage.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator()
                            }
                        } else if (itemsForPage.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                EmptyWithRetryState(
                                    message = stringResource(R.string.notif_empty),
                                    onRetry = viewModel::loadInitial,
                                )
                            }
                        } else {
                            LazyColumn(
                                state = if (page == 0) allListState else mentionsListState,
                                contentPadding = PaddingValues(bottom = 16.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(
                                    items = itemsForPage,
                                    key = { "${page}_${it.id}" },
                                ) { item ->
                                    val primaryDid =
                                        item.actors
                                            .firstOrNull()
                                            ?.did
                                            .orEmpty()
                                    NotificationRow(
                                        item = item,
                                        onClick = {
                                            if (item.reason == "follow" || item.targetPostUri == null) {
                                                if (primaryDid.isNotBlank()) onAuthorClick(primaryDid)
                                            } else {
                                                onPostClick(item.targetPostUri)
                                            }
                                        },
                                        onAuthorClick = onAuthorClick,
                                    )
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                    )
                                }

                                val isPageLoadingMore = if (page == 0) uiState.isLoadingMore else uiState.isMentionsLoadingMore
                                if (isPageLoadingMore) {
                                    item(key = "notif_loading_more_$page") {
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
                                }
                            }
                        }
                    }
                }
            }
            val activeNotifListState = if (pagerState.currentPage == 0) allListState else mentionsListState
            val showScrollToTop by remember(activeNotifListState) {
                derivedStateOf {
                    activeNotifListState.firstVisibleItemIndex > 0 || activeNotifListState.firstVisibleItemScrollOffset > 400
                }
            }
            ScrollToTopButton(
                visible = showScrollToTop,
                onClick = {
                    coroutineScope.launch {
                        activeNotifListState.animateScrollToItem(0)
                    }
                },
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, bottom = 16.dp),
            )
        }
    }
}

@Composable
private fun NotificationRow(
    item: GroupedNotificationUiModel,
    onClick: () -> Unit,
    onAuthorClick: (String) -> Unit,
) {
    val (icon, tint, textRes) =
        when (item.reason) {
            "like" -> Triple(Icons.Default.Favorite, Color(0xFFF91880), R.string.notif_liked)
            "repost" -> Triple(Icons.Default.Repeat, Color(0xFF00BA7C), R.string.notif_reposted)
            "follow" -> Triple(Icons.Default.PersonAdd, MaterialTheme.colorScheme.primary, R.string.notif_followed)
            "reply" -> Triple(Icons.Outlined.ChatBubbleOutline, MaterialTheme.colorScheme.primary, R.string.notif_replied)
            "mention" -> Triple(Icons.Outlined.AlternateEmail, MaterialTheme.colorScheme.primary, R.string.notif_mentioned)
            "quote" -> Triple(Icons.Default.FormatQuote, MaterialTheme.colorScheme.primary, R.string.notif_quoted)
            else -> Triple(Icons.Default.Notifications, MaterialTheme.colorScheme.onSurfaceVariant, R.string.notif_interacted)
        }

    val rowBackground =
        if (!item.isRead) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surface
        }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(rowBackground)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier =
                Modifier
                    .width(32.dp)
                    .padding(top = 4.dp),
            contentAlignment = Alignment.TopEnd,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item.actors.take(5).forEach { actor ->
                    Box(
                        modifier =
                            Modifier
                                .clip(CircleShape)
                                .clickable { onAuthorClick(actor.did) },
                    ) {
                        UserAvatar(
                            avatarUrl = actor.avatarUrl,
                            size = 32.dp,
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                val relTime = item.relativeTime.asString()
                if (relTime.isNotEmpty()) {
                    Text(
                        text = relTime,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            val firstActorName =
                item.actors
                    .firstOrNull()
                    ?.displayName
                    .orEmpty()
            val actorText =
                if (item.actors.size > 1) {
                    stringResource(R.string.notif_and_others, firstActorName, item.actors.size - 1)
                } else {
                    firstActorName
                }
            Text(
                text = stringResource(textRes, actorText),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (!item.isRead) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (!item.previewText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.previewText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
