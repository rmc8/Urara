package com.rmc8.android.urara.ui.thread

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rmc8.android.urara.R
import com.rmc8.android.urara.ui.components.DeletePostConfirmDialog
import com.rmc8.android.urara.ui.components.FullscreenImageDialog
import com.rmc8.android.urara.ui.components.FullscreenVideoDialog
import com.rmc8.android.urara.ui.components.PostItem
import com.rmc8.android.urara.ui.timeline.PostImageUiModel
import com.rmc8.android.urara.ui.timeline.PostUiModel
import com.rmc8.android.urara.ui.timeline.QuotedCollectionUiModel
import com.rmc8.android.urara.ui.util.asString
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostQuotesScreen(
    onBackClick: () -> Unit,
    onPostClick: (String) -> Unit,
    onAuthorClick: (String) -> Unit = {},
    onTagClick: (String) -> Unit = {},
    onQuoteClick: (PostUiModel) -> Unit = {},
    onCollectionClick: (QuotedCollectionUiModel) -> Unit = {},
    viewModel: PostQuotesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val listState = rememberLazyListState()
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
            total > 0 && lastVisible >= total - 4
        }.distinctUntilChanged().collect { nearEnd ->
            if (nearEnd) {
                viewModel.loadMore()
            }
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message.asString(context))
        viewModel.clearError()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                expandedHeight = 48.dp,
                title = {
                    Text(
                        text = stringResource(R.string.post_quotes_title),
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
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier =
                Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(innerPadding),
        ) {
            when {
                uiState.isLoading && uiState.posts.isEmpty() -> {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                uiState.posts.isEmpty() -> {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.post_quotes_empty),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding =
                            PaddingValues(
                                top = innerPadding.calculateTopPadding(),
                                bottom = innerPadding.calculateBottomPadding() + 16.dp,
                            ),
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
                                onMuteAuthorClick = { viewModel.muteAuthor(post.authorDid) },
                                onBlockAuthorClick = { viewModel.blockAuthor(post.authorDid) },
                            )
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                        }
                        if (uiState.isLoadingMore) {
                            item(key = "quotes_loading_more") {
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator()
                                }
                            }
                        }
                    }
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
                viewModel.deletePost(deleteTarget)
                pendingDeleteUri = null
            },
            onDismiss = { pendingDeleteUri = null },
        )
    }
}
