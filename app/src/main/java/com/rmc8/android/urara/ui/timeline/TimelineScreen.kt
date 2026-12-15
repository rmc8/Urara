package com.rmc8.android.urara.ui.timeline

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.remote.model.LinkPreview
import com.rmc8.android.urara.ui.components.DeletePostConfirmDialog
import com.rmc8.android.urara.ui.components.FullscreenImageDialog
import com.rmc8.android.urara.ui.components.PostItem
import com.rmc8.android.urara.ui.util.RichTextFacetBuilder
import com.rmc8.android.urara.ui.util.asString
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineScreen(
    onPostClick: (String) -> Unit,
    viewModel: TimelineViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    var showComposeSheet by remember { mutableStateOf(false) }
    var imageViewerState by remember { mutableStateOf<Pair<List<PostImageUiModel>, Int>?>(null) }
    var pendingDeleteUri by remember { mutableStateOf<String?>(null) }
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 5
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            viewModel.loadMore()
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
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            Column {
                CenterAlignedTopAppBar(
                    title = {
                        Icon(
                            painter = painterResource(R.drawable.ic_urara_logo),
                            contentDescription = stringResource(R.string.app_name),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                    },
                    actions = {
                        IconButton(onClick = viewModel::logout) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = stringResource(R.string.cd_sign_out),
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior,
                )
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showComposeSheet = true },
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
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
        ) {
            if (uiState.isInitialLoading && uiState.posts.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        bottom = innerPadding.calculateBottomPadding() + 88.dp,
                    ),
                ) {
                    items(
                        items = uiState.posts,
                        key = { it.uri },
                        contentType = { it.contentType },
                    ) { post ->
                        PostItem(
                            post = post,
                            onPostClick = { onPostClick(post.uri) },
                            onLikeClick = { viewModel.toggleLike(post) },
                            onRepostClick = { viewModel.toggleRepost(post) },
                            onImageClick = { images, index ->
                                imageViewerState = images to index
                            },
                            onExternalLinkClick = { uri ->
                                runCatching { uriHandler.openUri(uri) }
                            },
                            isOwnPost = uiState.currentUserDid != null && uiState.currentUserDid == post.authorDid,
                            onDeleteClick = { pendingDeleteUri = post.uri },
                        )
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                    }

                    if (uiState.isLoadingMore) {
                        item(key = "loading_more", contentType = "loading") {
                            Box(
                                modifier = Modifier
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

    if (showComposeSheet) {
        ComposePostBottomSheet(
            isPosting = uiState.isPosting,
            onFetchLinkPreview = viewModel::fetchLinkPreview,
            onDismiss = { showComposeSheet = false },
            onSubmit = { text, images, linkCard ->
                viewModel.createPost(
                    text = text,
                    images = images,
                    linkCard = linkCard,
                    context = context,
                ) {
                    showComposeSheet = false
                }
            },
        )
    }

    val viewer = imageViewerState
    if (viewer != null) {
        FullscreenImageDialog(
            images = viewer.first,
            initialIndex = viewer.second,
            onDismiss = { imageViewerState = null },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ComposePostBottomSheet(
    isPosting: Boolean,
    onFetchLinkPreview: suspend (String) -> LinkPreview?,
    onDismiss: () -> Unit,
    onSubmit: (String, List<AttachedImageDraft>, LinkCardDraft?) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    var attachedImages by remember { mutableStateOf<List<AttachedImageDraft>>(emptyList()) }
    var linkCard by remember { mutableStateOf<LinkCardDraft?>(null) }
    var dismissedDetectedUrl by remember { mutableStateOf<String?>(null) }
    var altEditIndex by remember { mutableStateOf<Int?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val remaining = 300 - text.length

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4),
    ) { uris ->
        if (uris.isNotEmpty()) {
            val merged = (attachedImages + uris.map { AttachedImageDraft(it) }).take(4)
            attachedImages = merged
            linkCard = null
        }
    }

    val detectedUrl = remember(text) { RichTextFacetBuilder.extractFirstUrl(text) }
    LaunchedEffect(detectedUrl, attachedImages.isEmpty()) {
        if (detectedUrl != null &&
            attachedImages.isEmpty() &&
            linkCard == null &&
            dismissedDetectedUrl != detectedUrl
        ) {
            linkCard = LinkCardDraft(uri = detectedUrl, isLoading = true)
            val preview = onFetchLinkPreview(detectedUrl)
            linkCard = if (preview != null) {
                LinkCardDraft(
                    uri = preview.uri,
                    title = preview.title,
                    description = preview.description,
                    thumbUrl = preview.thumbUrl,
                    isLoading = false,
                )
            } else {
                LinkCardDraft(uri = detectedUrl, isLoading = false)
            }
        }
    }

    val canSubmit = !isPosting && (
        text.isNotBlank() ||
            attachedImages.isNotEmpty() ||
            linkCard?.uri?.trim()?.let { it.startsWith("http://") || it.startsWith("https://") } == true
        )

    ModalBottomSheet(
        onDismissRequest = { if (!isPosting) onDismiss() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !isPosting,
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Text(
                    text = stringResource(R.string.composer_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Button(
                    onClick = { onSubmit(text, attachedImages, linkCard) },
                    enabled = canSubmit,
                    shape = RoundedCornerShape(20.dp),
                ) {
                    if (isPosting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text(stringResource(R.string.composer_submit))
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 300) text = it },
                placeholder = { Text(stringResource(R.string.composer_placeholder)) },
                minLines = 4,
                maxLines = 8,
                enabled = !isPosting,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            if (attachedImages.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                AttachedImagesStrip(
                    images = attachedImages,
                    enabled = !isPosting,
                    onEditAlt = { index -> altEditIndex = index },
                    onRemove = { index ->
                        attachedImages = attachedImages.filterIndexed { i, _ -> i != index }
                    },
                )
            }

            val currentLink = linkCard
            if (currentLink != null) {
                Spacer(modifier = Modifier.height(8.dp))
                LinkCardEditor(
                    draft = currentLink,
                    enabled = !isPosting,
                    onChange = { linkCard = it },
                    onFetchPreview = { url ->
                        coroutineScope.launch {
                            linkCard = currentLink.copy(isLoading = true)
                            val preview = onFetchLinkPreview(url)
                            linkCard = if (preview != null) {
                                LinkCardDraft(
                                    uri = preview.uri,
                                    title = preview.title,
                                    description = preview.description,
                                    thumbUrl = preview.thumbUrl,
                                    isLoading = false,
                                )
                            } else {
                                currentLink.copy(isLoading = false)
                            }
                        }
                    },
                    onDismiss = {
                        dismissedDetectedUrl = currentLink.uri
                        linkCard = null
                    },
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = {
                        imagePickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    enabled = !isPosting && attachedImages.size < 4,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = stringResource(R.string.cd_attach_image),
                    )
                }
                IconButton(
                    onClick = {
                        if (linkCard == null) {
                            linkCard = LinkCardDraft(uri = detectedUrl ?: "https://")
                        } else {
                            dismissedDetectedUrl = linkCard?.uri
                            linkCard = null
                        }
                    },
                    enabled = !isPosting && attachedImages.isEmpty(),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Link,
                        contentDescription = stringResource(R.string.cd_attach_link),
                    )
                }
                LinearProgressIndicator(
                    progress = { (text.length / 300f).coerceIn(0f, 1f) },
                    modifier = Modifier.weight(1f),
                    color = if (remaining <= 20) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
                Text(
                    text = "$remaining",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (remaining <= 20) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }

    val targetAltIndex = altEditIndex
    if (targetAltIndex != null && targetAltIndex in attachedImages.indices) {
        AltTextDialog(
            initialAlt = attachedImages[targetAltIndex].alt,
            onDismiss = { altEditIndex = null },
            onSave = { newAlt ->
                attachedImages = attachedImages.mapIndexed { i, item ->
                    if (i == targetAltIndex) item.copy(alt = newAlt) else item
                }
                altEditIndex = null
            },
        )
    }
}

@Composable
private fun AttachedImagesStrip(
    images: List<AttachedImageDraft>,
    enabled: Boolean,
    onEditAlt: (Int) -> Unit,
    onRemove: (Int) -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        itemsIndexed(images) { index, item ->
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(12.dp)),
            ) {
                AsyncImage(
                    model = item.uri,
                    contentDescription = item.alt.ifBlank { null },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                IconButton(
                    onClick = { onRemove(index) },
                    enabled = enabled,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(24.dp)
                        .background(Color.Black.copy(alpha = 0.6f), CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Surface(
                    color = if (item.alt.isNotBlank()) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        Color.Black.copy(alpha = 0.65f)
                    },
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(4.dp)
                        .clickable(enabled = enabled) { onEditAlt(index) },
                ) {
                    Text(
                        text = if (item.alt.isNotBlank()) "ALT ✓" else "+ ALT",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LinkCardEditor(
    draft: LinkCardDraft,
    enabled: Boolean,
    onChange: (LinkCardDraft) -> Unit,
    onFetchPreview: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    OutlinedCard(
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (draft.isLoading) {
                        stringResource(R.string.composer_link_loading)
                    } else {
                        stringResource(R.string.cd_attach_link)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(
                    onClick = onDismiss,
                    enabled = enabled,
                    modifier = Modifier.size(24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = draft.uri,
                    onValueChange = { onChange(draft.copy(uri = it)) },
                    label = { Text(stringResource(R.string.composer_link_url_label)) },
                    singleLine = true,
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = { onFetchPreview(draft.uri.trim()) },
                    enabled = enabled && !draft.isLoading && draft.uri.trim().startsWith("http"),
                ) {
                    if (draft.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.composer_link_fetch),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = draft.title,
                onValueChange = { onChange(draft.copy(title = it)) },
                label = { Text(stringResource(R.string.composer_link_title_label)) },
                singleLine = true,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = draft.description,
                onValueChange = { onChange(draft.copy(description = it)) },
                label = { Text(stringResource(R.string.composer_link_description_label)) },
                maxLines = 2,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AltTextDialog(
    initialAlt: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var alt by remember(initialAlt) { mutableStateOf(initialAlt) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.composer_alt_label)) },
        text = {
            OutlinedTextField(
                value = alt,
                onValueChange = { if (it.length <= 1000) alt = it },
                placeholder = { Text(stringResource(R.string.composer_alt_placeholder)) },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(alt) }) {
                Text(stringResource(R.string.composer_alt_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
