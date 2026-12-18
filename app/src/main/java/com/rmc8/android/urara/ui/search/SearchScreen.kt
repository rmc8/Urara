package com.rmc8.android.urara.ui.search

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.remote.model.AuthorProfile
import com.rmc8.android.urara.ui.components.DeletePostConfirmDialog
import com.rmc8.android.urara.ui.components.FullscreenImageDialog
import com.rmc8.android.urara.ui.components.FullscreenVideoDialog
import com.rmc8.android.urara.ui.components.PostItem
import com.rmc8.android.urara.ui.components.ScrollToTopButton
import com.rmc8.android.urara.ui.components.UserAvatar
import com.rmc8.android.urara.ui.timeline.PostImageUiModel
import com.rmc8.android.urara.ui.timeline.PostUiModel
import com.rmc8.android.urara.ui.timeline.QuotedCollectionUiModel
import com.rmc8.android.urara.ui.util.asString
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@Composable
fun SearchScreen(
    showBackButton: Boolean,
    onBackClick: () -> Unit,
    onPostClick: (String) -> Unit,
    onAuthorClick: (String) -> Unit,
    onTagClick: (String) -> Unit,
    onQuoteClick: (PostUiModel) -> Unit = {},
    onCollectionClick: (QuotedCollectionUiModel) -> Unit = {},
    currentAvatarUrl: String? = null,
    onMenuClick: () -> Unit = {},
    onOwnProfileClick: () -> Unit = {},
    bottomBarPadding: PaddingValues = PaddingValues(0.dp),
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val postsListState = rememberLazyListState()
    val usersListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val pagerState =
        rememberPagerState(
            initialPage = uiState.selectedTab.ordinal,
            pageCount = { SearchTab.entries.size },
        )
    val snackbarHostState = remember { SnackbarHostState() }
    val uriHandler = LocalUriHandler.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val context = LocalContext.current
    var imageViewerState by remember { mutableStateOf<Pair<List<PostImageUiModel>, Int>?>(null) }
    var videoViewerUrl by remember { mutableStateOf<String?>(null) }
    var pendingDeleteUri by remember { mutableStateOf<String?>(null) }
    var showFilterSheet by remember { mutableStateOf(false) }
    val queryFieldState = rememberTextFieldState(initialText = uiState.query)

    SideEffect(uiState.query) {
        if (queryFieldState.text.toString() != uiState.query) {
            queryFieldState.setTextAndPlaceCursorAtEnd(uiState.query)
        }
    }

    LaunchedEffect(queryFieldState) {
        snapshotFlow { queryFieldState.text.toString() }
            .distinctUntilChanged()
            .collect { query -> viewModel.onQueryChange(query) }
    }

    LaunchedEffect(uiState.selectedTab) {
        val target = uiState.selectedTab.ordinal
        if (pagerState.currentPage != target) {
            pagerState.animateScrollToPage(target)
        }
    }

    SideEffect(pagerState.settledPage) {
        val tab = SearchTab.entries.getOrNull(pagerState.settledPage) ?: return@SideEffect
        if (uiState.selectedTab != tab) {
            viewModel.selectTab(tab)
        }
    }

    val activeListState = if (uiState.selectedTab == SearchTab.POSTS) postsListState else usersListState
    LaunchedEffect(activeListState) {
        snapshotFlow {
            val lastVisible =
                activeListState.layoutInfo.visibleItemsInfo
                    .lastOrNull()
                    ?.index ?: 0
            val total = activeListState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 5
        }.distinctUntilChanged().collect { nearEnd ->
            if (nearEnd) {
                viewModel.loadMore()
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
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding(),
            ) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (showBackButton) {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                            )
                        }
                    } else {
                        IconButton(onClick = onMenuClick) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = stringResource(R.string.cd_menu),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier =
                            Modifier
                                .weight(1f)
                                .height(44.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (uiState.query.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.search_placeholder),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BasicTextField(
                                    state = queryFieldState,
                                    lineLimits = TextFieldLineLimits.SingleLine,
                                    textStyle =
                                        MaterialTheme.typography.bodyLarge.copy(
                                            color = MaterialTheme.colorScheme.onSurface,
                                        ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    onKeyboardAction =
                                        KeyboardActionHandler {
                                            keyboardController?.hide()
                                            viewModel.search()
                                        },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (uiState.query.isNotEmpty()) {
                                IconButton(
                                    onClick = { viewModel.onQueryChange("") },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.cd_close),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                    if (!showBackButton) {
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
                    }
                }

                PrimaryTabRow(selectedTabIndex = uiState.selectedTab.ordinal) {
                    Tab(
                        selected = uiState.selectedTab == SearchTab.POSTS,
                        onClick = { viewModel.selectTab(SearchTab.POSTS) },
                        text = { Text(stringResource(R.string.search_tab_posts)) },
                    )
                    Tab(
                        selected = uiState.selectedTab == SearchTab.USERS,
                        onClick = { viewModel.selectTab(SearchTab.USERS) },
                        text = { Text(stringResource(R.string.search_tab_users)) },
                    )
                }
                if (uiState.selectedTab == SearchTab.POSTS) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = uiState.filters.sort == SearchSort.TOP,
                            onClick = { viewModel.selectSort(SearchSort.TOP) },
                            label = { Text(stringResource(R.string.search_sort_top)) },
                        )
                        FilterChip(
                            selected = uiState.filters.sort == SearchSort.LATEST,
                            onClick = { viewModel.selectSort(SearchSort.LATEST) },
                            label = { Text(stringResource(R.string.search_sort_latest)) },
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        val activeCount = uiState.filters.activeFilterCount
                        FilterChip(
                            selected = activeCount > 0,
                            onClick = { showFilterSheet = true },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = {
                                Text(
                                    if (activeCount > 0) {
                                        stringResource(R.string.search_filters_count, activeCount)
                                    } else {
                                        stringResource(R.string.search_filters)
                                    },
                                )
                            },
                        )
                    }
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
                val pageTab = SearchTab.entries[page]
                val pageLoading = if (pageTab == SearchTab.POSTS) uiState.isLoadingPosts else uiState.isLoadingActors
                val pageLoadingMore = if (pageTab == SearchTab.POSTS) uiState.isLoadingMorePosts else uiState.isLoadingMoreActors
                when {
                    pageLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    uiState.submittedQuery.isBlank() -> {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.search_empty_prompt),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    pageTab == SearchTab.POSTS && uiState.posts.isEmpty() -> {
                        EmptySearchResult()
                    }

                    pageTab == SearchTab.USERS && uiState.actors.isEmpty() -> {
                        EmptySearchResult()
                    }

                    else -> {
                        LazyColumn(
                            state = if (pageTab == SearchTab.POSTS) postsListState else usersListState,
                            contentPadding = PaddingValues(bottom = 16.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            when (pageTab) {
                                SearchTab.POSTS -> {
                                    items(
                                        items = uiState.posts,
                                        key = { "search_${it.uri}" },
                                        contentType = { it.contentType },
                                    ) { post ->
                                        PostItem(
                                            postModel = post,
                                            onPostClick = { onPostClick(post.uri) },
                                            onReplyClick = { onPostClick(post.uri) },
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
                                            isOwnPost = uiState.currentUserDid != null && uiState.currentUserDid == post.authorDid,
                                            onDeleteClick = { pendingDeleteUri = post.uri },
                                        )
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                        )
                                    }
                                }

                                SearchTab.USERS -> {
                                    items(
                                        items = uiState.actors,
                                        key = { "actor_${it.did}" },
                                    ) { actor ->
                                        SearchActorRow(
                                            actor = actor,
                                            onClick = { onAuthorClick(actor.did) },
                                        )
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                        )
                                    }
                                }
                            }

                            if (pageLoadingMore) {
                                item(key = "search_loading_more") {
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
            val pageListStateForTop = if (pagerState.currentPage == SearchTab.POSTS.ordinal) postsListState else usersListState
            val showScrollToTop by remember(pageListStateForTop) {
                derivedStateOf {
                    pageListStateForTop.firstVisibleItemIndex > 0 || pageListStateForTop.firstVisibleItemScrollOffset > 400
                }
            }
            ScrollToTopButton(
                visible = showScrollToTop,
                onClick = {
                    coroutineScope.launch {
                        pageListStateForTop.animateScrollToItem(0)
                    }
                },
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, bottom = 16.dp),
            )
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

    if (showFilterSheet) {
        SearchFilterBottomSheet(
            initialFilters = uiState.filters,
            onDismiss = { showFilterSheet = false },
            onApply = { updated ->
                showFilterSheet = false
                viewModel.applyFilters(updated)
            },
        )
    }
}
