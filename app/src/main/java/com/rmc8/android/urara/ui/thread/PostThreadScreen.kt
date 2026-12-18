package com.rmc8.android.urara.ui.thread

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostThreadScreen(
    onBackClick: () -> Unit,
    onPostClick: (String) -> Unit,
    onAuthorClick: (String) -> Unit = {},
    onTagClick: (String) -> Unit = {},
    onQuoteClick: (PostUiModel) -> Unit = {},
    onCollectionClick: (QuotedCollectionUiModel) -> Unit = {},
    onLikesClick: (String) -> Unit = {},
    onRepostsClick: (String) -> Unit = {},
    onQuotesClick: (String) -> Unit = {},
    viewModel: PostThreadViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    var replyText by remember { mutableStateOf("") }
    var imageViewerState by remember { mutableStateOf<Pair<List<PostImageUiModel>, Int>?>(null) }
    var videoViewerUrl by remember { mutableStateOf<String?>(null) }
    var pendingDeleteUri by remember { mutableStateOf<String?>(null) }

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
                            text = stringResource(R.string.thread_title),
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
        bottomBar = {
            if (uiState.focusPost != null) {
                if (uiState.canReply) {
                    ReplyComposerBar(
                        text = replyText,
                        isSending = uiState.isSendingReply,
                        onTextChange = { if (it.length <= 300) replyText = it },
                        onSendClick = {
                            viewModel.sendReply(replyText) {
                                replyText = ""
                            }
                        },
                    )
                } else {
                    ReplyNotAllowedBar()
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        if (uiState.isLoading && uiState.focusPost == null) {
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
            LazyColumn(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .consumeWindowInsets(innerPadding),
                contentPadding =
                    PaddingValues(
                        top = innerPadding.calculateTopPadding(),
                        bottom = innerPadding.calculateBottomPadding() + 16.dp,
                    ),
            ) {
                itemsIndexed(
                    items = uiState.parents,
                    key = { _, it -> "parent_${it.uri}" },
                    contentType = { _, it -> it.contentType },
                ) { index, parent ->
                    PostItem(
                        postModel = parent,
                        onPostClick = { onPostClick(parent.uri) },
                        onLikeClick = { viewModel.toggleLike(parent) },
                        onRepostClick = { viewModel.toggleRepost(parent) },
                        onImageClick = { images, index -> imageViewerState = images to index },
                        onVideoClick = { playlistUrl -> videoViewerUrl = playlistUrl },
                        onQuoteClick = { onQuoteClick(parent) },
                        onCollectionClick = onCollectionClick,
                        onExternalLinkClick = { uri -> runCatching { uriHandler.openUri(uri) } },
                        onAuthorClick = onAuthorClick,
                        onTagClick = onTagClick,
                        isOwnPost = uiState.currentUserDid != null && uiState.currentUserDid == parent.authorDid,
                        onDeleteClick = { pendingDeleteUri = parent.uri },
                        showTopThreadLine = index > 0,
                        showBottomThreadLine = true,
                    )
                }

                val focus = uiState.focusPost
                if (focus != null) {
                    item(key = "focus_${focus.uri}", contentType = focus.contentType) {
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                            PostItem(
                                postModel = focus,
                                onPostClick = {},
                                onLikeClick = { viewModel.toggleLike(focus) },
                                onRepostClick = { viewModel.toggleRepost(focus) },
                                onImageClick = { images, index -> imageViewerState = images to index },
                                onVideoClick = { playlistUrl -> videoViewerUrl = playlistUrl },
                                onQuoteClick = { onQuoteClick(focus) },
                                onCollectionClick = onCollectionClick,
                                onRepostCountClick = { onRepostsClick(focus.uri) },
                                onQuoteCountClick = { onQuotesClick(focus.uri) },
                                onLikeCountClick = { onLikesClick(focus.uri) },
                                onExternalLinkClick = { uri -> runCatching { uriHandler.openUri(uri) } },
                                onAuthorClick = onAuthorClick,
                                onTagClick = onTagClick,
                                isOwnPost = uiState.currentUserDid != null && uiState.currentUserDid == focus.authorDid,
                                onDeleteClick = { pendingDeleteUri = focus.uri },
                                isFocused = true,
                                showTopThreadLine = uiState.parents.isNotEmpty(),
                            )
                        }
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                    }
                }

                items(
                    items = uiState.replies,
                    key = { "reply_${it.uri}" },
                    contentType = { it.contentType },
                ) { reply ->
                    PostItem(
                        postModel = reply,
                        onPostClick = { onPostClick(reply.uri) },
                        onLikeClick = { viewModel.toggleLike(reply) },
                        onRepostClick = { viewModel.toggleRepost(reply) },
                        onImageClick = { images, index -> imageViewerState = images to index },
                        onVideoClick = { playlistUrl -> videoViewerUrl = playlistUrl },
                        onQuoteClick = { onQuoteClick(reply) },
                        onCollectionClick = onCollectionClick,
                        onExternalLinkClick = { uri -> runCatching { uriHandler.openUri(uri) } },
                        onAuthorClick = onAuthorClick,
                        onTagClick = onTagClick,
                        isOwnPost = uiState.currentUserDid != null && uiState.currentUserDid == reply.authorDid,
                        onDeleteClick = { pendingDeleteUri = reply.uri },
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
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
                viewModel.deletePost(deleteTarget, onFocusDeleted = onBackClick)
            },
            onDismiss = { pendingDeleteUri = null },
        )
    }
}

@Composable
private fun ReplyComposerBar(
    text: String,
    isSending: Boolean,
    onTextChange: (String) -> Unit,
    onSendClick: () -> Unit,
) {
    Surface(
        tonalElevation = 2.dp,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = onTextChange,
                    placeholder = { Text(stringResource(R.string.thread_reply_placeholder)) },
                    maxLines = 4,
                    enabled = !isSending,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                FilledIconButton(
                    onClick = onSendClick,
                    enabled = !isSending && text.isNotBlank(),
                    modifier = Modifier.size(48.dp),
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.cd_send_reply),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplyNotAllowedBar() {
    Surface(
        tonalElevation = 2.dp,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.thread_reply_not_allowed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
