package com.rmc8.android.urara.ui.timeline

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.rmc8.android.urara.ui.util.asString
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionFeedScreen(
    onBackClick: () -> Unit,
    onPostClick: (String) -> Unit,
    onAuthorClick: (String) -> Unit,
    onTagClick: (String) -> Unit,
    onQuoteClick: (PostUiModel) -> Unit = {},
    onCollectionClick: (QuotedCollectionUiModel) -> Unit = {},
    viewModel: CollectionFeedViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val showScrollToTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 400
        }
    }
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    var imageViewerState by remember { mutableStateOf<Pair<List<PostImageUiModel>, Int>?>(null) }
    var videoViewerUrl by remember { mutableStateOf<String?>(null) }
    var pendingDeleteUri by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(listState) {
        snapshotFlow {
            val lastVisible =
                listState.layoutInfo.visibleItemsInfo
                    .lastOrNull()
                    ?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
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
            Column {
                TopAppBar(
                    expandedHeight = 48.dp,
                    title = {
                        Text(
                            text = uiState.title,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
        ) {
            when {
                uiState.isInitialLoading && uiState.posts.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                uiState.posts.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        EmptyWithRetryState(
                            message = stringResource(R.string.profile_empty_tab),
                            onRetry = viewModel::loadInitial,
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(
                            items = uiState.posts,
                            key = { it.uri },
                            contentType = { it.contentType },
                        ) { post ->
                            PostItem(
                                postModel = post,
                                onPostClick = { onPostClick(post.uri) },
                                onLikeClick = { viewModel.toggleLike(post) },
                                onRepostClick = { viewModel.toggleRepost(post) },
                                onImageClick = { images, index -> imageViewerState = images to index },
                                onVideoClick = { playlistUrl -> videoViewerUrl = playlistUrl },
                                onQuoteClick = { onQuoteClick(post) },
                                onCollectionClick = onCollectionClick,
                                onExternalLinkClick = { uri -> runCatching { uriHandler.openUri(uri) } },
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
                        if (uiState.isLoadingMore) {
                            item(key = "collection_loading_more") {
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
            ScrollToTopButton(
                visible = showScrollToTop,
                onClick = {
                    coroutineScope.launch {
                        listState.animateScrollToItem(0)
                    }
                },
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, bottom = innerPadding.calculateBottomPadding() + 16.dp),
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
}
