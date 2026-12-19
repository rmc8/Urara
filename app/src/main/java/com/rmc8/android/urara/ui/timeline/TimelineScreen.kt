package com.rmc8.android.urara.ui.timeline

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rmc8.android.urara.R
import com.rmc8.android.urara.ui.components.DeletePostConfirmDialog
import com.rmc8.android.urara.ui.components.EmptyWithRetryState
import com.rmc8.android.urara.ui.components.FullscreenImageDialog
import com.rmc8.android.urara.ui.components.FullscreenVideoDialog
import com.rmc8.android.urara.ui.components.PostItem
import com.rmc8.android.urara.ui.components.ScrollToTopButton
import com.rmc8.android.urara.ui.components.UserAvatar
import com.rmc8.android.urara.ui.util.RichTextFacetBuilder
import com.rmc8.android.urara.ui.util.asString
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.grid.items as gridItems

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineScreen(
    onPostClick: (String) -> Unit,
    onComposeClick: () -> Unit,
    onQuoteClick: (PostUiModel) -> Unit = {},
    onCollectionClick: (QuotedCollectionUiModel) -> Unit = {},
    onAuthorClick: (String) -> Unit = {},
    onTagClick: (String) -> Unit = {},
    showQuickFilterBar: Boolean = false,
    showPostInspector: Boolean = false,
    zenMode: Boolean = false,
    mediaGalleryMode: Boolean = false,
    onMenuClick: () -> Unit = {},
    onOwnProfileClick: () -> Unit = {},
    currentAvatarUrl: String? = null,
    bottomBarPadding: PaddingValues = PaddingValues(0.dp),
    viewModel: TimelineViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    var imageViewerState by remember { mutableStateOf<Pair<List<PostImageUiModel>, Int>?>(null) }
    var videoViewerUrl by remember { mutableStateOf<String?>(null) }
    var pendingDeleteUri by remember { mutableStateOf<String?>(null) }
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var activeListState by remember { mutableStateOf<LazyListState?>(null) }
    var showComposeFab by remember { mutableStateOf(true) }

    LaunchedEffect(activeListState) {
        showComposeFab = true
        val listState = activeListState ?: return@LaunchedEffect
        var lastIndex = listState.firstVisibleItemIndex
        var lastOffset = listState.firstVisibleItemScrollOffset
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            val atTop = index == 0 && offset == 0
            val scrollingDown = index > lastIndex || (index == lastIndex && offset > lastOffset)
            showComposeFab = atTop || !scrollingDown
            lastIndex = index
            lastOffset = offset
        }
    }

    val tabCount = 1 + uiState.feeds.size
    val initialVirtualPage =
        remember(tabCount) {
            if (tabCount <= 1) 0 else (Int.MAX_VALUE / 2) - ((Int.MAX_VALUE / 2) % tabCount)
        }
    val pagerState =
        rememberPagerState(
            initialPage = initialVirtualPage,
            pageCount = { if (tabCount > 1) Int.MAX_VALUE else 1 },
        )

    LaunchedEffect(tabCount) {
        if (tabCount > 1 && pagerState.currentPage < tabCount) {
            val mid = (Int.MAX_VALUE / 2) - ((Int.MAX_VALUE / 2) % tabCount)
            pagerState.scrollToPage(mid)
        }
    }

    SideEffect(pagerState.settledPage, uiState.feeds) {
        if (tabCount <= 1) return@SideEffect
        val realIndex = ((pagerState.settledPage % tabCount) + tabCount) % tabCount
        val targetUri = if (realIndex == 0) null else uiState.feeds.getOrNull(realIndex - 1)?.uri
        viewModel.selectFeed(targetUri)
    }

    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message.asString(context))
            viewModel.clearError()
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            Column {
                CenterAlignedTopAppBar(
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
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    activeListState?.animateScrollToItem(0)
                                }
                            },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_urara_logo),
                                contentDescription = stringResource(R.string.cd_scroll_to_top),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                            )
                        }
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
                    scrollBehavior = scrollBehavior,
                )
                if (uiState.feeds.isNotEmpty()) {
                    val selectedIndex =
                        if (tabCount <= 1) {
                            0
                        } else {
                            ((pagerState.currentPage % tabCount) + tabCount) % tabCount
                        }
                    val animateToFeedTab: (Int) -> Unit = { targetIndex ->
                        coroutineScope.launch {
                            val currentReal = ((pagerState.currentPage % tabCount) + tabCount) % tabCount
                            var delta = targetIndex - currentReal
                            if (delta > tabCount / 2) {
                                delta -= tabCount
                            } else if (delta < -tabCount / 2) {
                                delta += tabCount
                            }
                            pagerState.animateScrollToPage(pagerState.currentPage + delta)
                        }
                    }
                    SecondaryScrollableTabRow(
                        selectedTabIndex = selectedIndex,
                        edgePadding = 12.dp,
                        divider = {},
                    ) {
                        Tab(
                            selected = selectedIndex == 0,
                            onClick = { animateToFeedTab(0) },
                            text = {
                                Text(
                                    text = stringResource(R.string.timeline_tab_following),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                        uiState.feeds.forEachIndexed { index, feed ->
                            Tab(
                                selected = selectedIndex == index + 1,
                                onClick = { animateToFeedTab(index + 1) },
                                text = {
                                    Text(
                                        text = feed.displayName,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                }
                AnimatedVisibility(visible = showQuickFilterBar || uiState.activeFilters.isNotEmpty()) {
                    TimelineQuickFilterBar(
                        activeFilters = uiState.activeFilters,
                        onToggleFilter = viewModel::toggleQuickFilter,
                        onClearFilters = viewModel::clearQuickFilters,
                    )
                }
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 80.dp),
            )
        },
    ) { innerPadding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
                    .padding(bottom = bottomBarPadding.calculateBottomPadding()),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val realIndex = if (tabCount <= 1) 0 else ((page % tabCount) + tabCount) % tabCount
                val pageFeedUri = if (realIndex == 0) null else uiState.feeds.getOrNull(realIndex - 1)?.uri
                val isActivePage = pageFeedUri == uiState.selectedFeedUri
                val pagePosts =
                    if (isActivePage) uiState.visiblePosts else viewModel.getCachedPosts(pageFeedUri).orEmpty()
                val pageListState = rememberLazyListState()
                LaunchedEffect(pageListState, isActivePage) {
                    if (isActivePage) activeListState = pageListState
                }
                val showScrollToTop by remember(pageListState) {
                    derivedStateOf {
                        pageListState.firstVisibleItemIndex > 0 || pageListState.firstVisibleItemScrollOffset > 400
                    }
                }
                LaunchedEffect(pageListState, isActivePage) {
                    snapshotFlow {
                        if (!isActivePage) return@snapshotFlow false
                        val lastVisible =
                            pageListState.layoutInfo.visibleItemsInfo
                                .lastOrNull()
                                ?.index ?: 0
                        val total = pageListState.layoutInfo.totalItemsCount
                        val nearEnd = total > 0 && lastVisible >= total - 5
                        nearEnd && !uiState.isInitialLoading && !uiState.isLoadingMore
                    }.distinctUntilChanged().collect { shouldLoad ->
                        if (shouldLoad) {
                            viewModel.loadMore()
                        }
                    }
                }

                PullToRefreshBox(
                    isRefreshing = isActivePage && uiState.isRefreshing,
                    onRefresh = viewModel::refresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if ((isActivePage && uiState.isInitialLoading && pagePosts.isEmpty()) || (!isActivePage && pagePosts.isEmpty())) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    } else if (pagePosts.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isActivePage && uiState.activeFilters.isNotEmpty() && uiState.posts.isNotEmpty()) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(24.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.timeline_filter_empty),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    androidx.compose.material3.OutlinedButton(
                                        onClick = viewModel::clearQuickFilters,
                                    ) {
                                        Text(stringResource(R.string.timeline_filter_clear))
                                    }
                                }
                            } else {
                                EmptyWithRetryState(
                                    message = stringResource(R.string.profile_empty_tab),
                                    onRetry = viewModel::loadInitial,
                                )
                            }
                        }
                    } else if (mediaGalleryMode) {
                        val mediaPosts = pagePosts.filter { it.images.isNotEmpty() || it.videoThumbUrl != null }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            gridItems(
                                items = mediaPosts,
                                key = { it.uri },
                                contentType = { "media" },
                            ) { post ->
                                val thumb = post.images.firstOrNull()?.thumbUrl ?: post.videoThumbUrl
                                coil3.compose.AsyncImage(
                                    model = thumb,
                                    contentDescription = post.text.take(40),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clickable { onPostClick(post.uri) },
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            state = pageListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding =
                                PaddingValues(
                                    bottom = innerPadding.calculateBottomPadding() + 88.dp,
                                ),
                        ) {
                            items(
                                items = pagePosts,
                                key = { it.uri },
                                contentType = { it.contentType },
                            ) { post ->
                                PostItem(
                                    postModel = post,
                                    onPostClick = { onPostClick(post.uri) },
                                    onLikeClick = { viewModel.toggleLike(post) },
                                    onRepostClick = { viewModel.toggleRepost(post) },
                                    onImageClick = { images, index ->
                                        imageViewerState = images to index
                                    },
                                    onVideoClick = { playlistUrl ->
                                        videoViewerUrl = playlistUrl
                                    },
                                    onQuoteClick = {
                                        onQuoteClick(post)
                                    },
                                    onCollectionClick = onCollectionClick,
                                    onExternalLinkClick = { uri ->
                                        runCatching { uriHandler.openUri(uri) }
                                    },
                                    onAuthorClick = onAuthorClick,
                                    onTagClick = onTagClick,
                                    onMuteTag = viewModel::muteTag,
                                    showPostInspector = showPostInspector,
                                    zenMode = zenMode,
                                    isOwnPost = uiState.currentUserDid != null && uiState.currentUserDid == post.authorDid,
                                    onDeleteClick = { pendingDeleteUri = post.uri },
                                    onMuteAuthorClick = { viewModel.muteAuthor(post.authorDid) },
                                    onBlockAuthorClick = { viewModel.blockAuthor(post.authorDid) },
                                )
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                            }

                            if (isActivePage && uiState.isLoadingMore) {
                                item(key = "loading_more", contentType = "loading") {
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
                    ScrollToTopButton(
                        visible = showScrollToTop,
                        onClick = {
                            coroutineScope.launch {
                                pageListState.animateScrollToItem(0)
                            }
                        },
                        modifier =
                            Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 16.dp, bottom = 16.dp),
                    )
                }
            }
            AnimatedVisibility(
                visible = showComposeFab,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 16.dp),
            ) {
                FloatingActionButton(
                    onClick = onComposeClick,
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.cd_new_post),
                    )
                }
            }
        }
    }

    val viewer = imageViewerState
    if (viewer != null) {
        FullscreenImageDialog(
            images = viewer.first,
            initialIndex = viewer.second,
            onDismiss = { imageViewerState = null },
        )
    }

    val videoUrl = videoViewerUrl
    if (videoUrl != null) {
        FullscreenVideoDialog(
            playlistUrl = videoUrl,
            onDismiss = { videoViewerUrl = null },
        )
    }

    val deleteTarget = pendingDeleteUri
    if (deleteTarget != null) {
        DeletePostConfirmDialog(
            onConfirm = {
                pendingDeleteUri = null
                viewModel.deletePost(deleteTarget)
            },
            onDismiss = { pendingDeleteUri = null },
        )
    }
}

@Composable
private fun TimelineQuickFilterBar(
    activeFilters: Set<TimelineQuickFilter>,
    onToggleFilter: (TimelineQuickFilter) -> Unit,
    onClearFilters: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        FilterChip(
            selected = activeFilters.isEmpty(),
            onClick = onClearFilters,
            label = { Text(stringResource(R.string.timeline_filter_all)) },
        )
        FilterChip(
            selected = TimelineQuickFilter.MEDIA_ONLY in activeFilters,
            onClick = { onToggleFilter(TimelineQuickFilter.MEDIA_ONLY) },
            label = { Text(stringResource(R.string.timeline_filter_media_only)) },
        )
        FilterChip(
            selected = TimelineQuickFilter.HIDE_REPOSTS in activeFilters,
            onClick = { onToggleFilter(TimelineQuickFilter.HIDE_REPOSTS) },
            label = { Text(stringResource(R.string.timeline_filter_hide_reposts)) },
        )
        FilterChip(
            selected = TimelineQuickFilter.HIDE_REPLIES in activeFilters,
            onClick = { onToggleFilter(TimelineQuickFilter.HIDE_REPLIES) },
            label = { Text(stringResource(R.string.timeline_filter_hide_replies)) },
        )
        FilterChip(
            selected = TimelineQuickFilter.JAPANESE_ONLY in activeFilters,
            onClick = { onToggleFilter(TimelineQuickFilter.JAPANESE_ONLY) },
            label = { Text(stringResource(R.string.timeline_filter_japanese_only)) },
        )
    }
}
