package com.rmc8.android.urara.ui.profile

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.remote.model.AuthorProfile
import com.rmc8.android.urara.data.remote.model.ListView
import com.rmc8.android.urara.data.remote.model.StarterPackViewBasic
import com.rmc8.android.urara.data.remote.model.canBeMessaged
import com.rmc8.android.urara.ui.components.DeletePostConfirmDialog
import com.rmc8.android.urara.ui.components.FullscreenImageDialog
import com.rmc8.android.urara.ui.components.FullscreenVideoDialog
import com.rmc8.android.urara.ui.components.LocalAccountReportAction
import com.rmc8.android.urara.ui.components.LocalPostExtraActions
import com.rmc8.android.urara.ui.components.PostItem
import com.rmc8.android.urara.ui.components.ReportReasonDialog
import com.rmc8.android.urara.ui.components.ScrollToTopButton
import com.rmc8.android.urara.ui.components.UserAvatar
import com.rmc8.android.urara.ui.timeline.PostImageUiModel
import com.rmc8.android.urara.ui.timeline.PostUiModel
import com.rmc8.android.urara.ui.timeline.QuotedCollectionUiModel
import com.rmc8.android.urara.ui.util.CountFormatter
import com.rmc8.android.urara.ui.util.RichTextFacetBuilder
import com.rmc8.android.urara.ui.util.asString
import com.rmc8.android.urara.ui.util.buildRichText
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    showBackButton: Boolean,
    onBackClick: () -> Unit,
    onPostClick: (String) -> Unit,
    onAuthorClick: (String) -> Unit,
    onTagClick: (String) -> Unit = {},
    onQuoteClick: (PostUiModel) -> Unit = {},
    onCollectionClick: (QuotedCollectionUiModel) -> Unit = {},
    onFollowersClick: (String) -> Unit = {},
    onFollowingClick: (String) -> Unit = {},
    onFeedClick: (String, String) -> Unit = { _, _ -> },
    onListClick: (String, String) -> Unit = { _, _ -> },
    onStarterPackClick: (String) -> Unit = {},
    onSearchPostsClick: (did: String, handle: String) -> Unit = { _, _ -> },
    onEditProfileClick: () -> Unit = {},
    onComposeClick: (String?) -> Unit = {},
    onOpenMessage: (convoId: String, title: String) -> Unit = { _, _ -> },
    bottomBarPadding: PaddingValues = PaddingValues(0.dp),
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    var imageViewerState by remember { mutableStateOf<Pair<List<PostImageUiModel>, Int>?>(null) }
    var videoViewerUrl by remember { mutableStateOf<String?>(null) }
    var pendingDeleteUri by remember { mutableStateOf<String?>(null) }
    var pendingReportAccountDid by remember { mutableStateOf<String?>(null) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var showAddToListDialog by remember { mutableStateOf(false) }
    var showAddToStarterPackDialog by remember { mutableStateOf(false) }
    var showCreateListDialog by remember { mutableStateOf(false) }
    var editingList by remember { mutableStateOf<ListView?>(null) }
    var deletingList by remember { mutableStateOf<ListView?>(null) }
    val accountReportAction = LocalAccountReportAction.current
    var showOverflowMenu by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val isScrolledPastBanner by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 180
        }
    }
    val showScrollToTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 400
        }
    }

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
        contentWindowInsets = WindowInsets(0.dp),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = bottomBarPadding.calculateBottomPadding()),
        ) {
            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = viewModel::refresh,
                modifier = Modifier.fillMaxSize(),
            ) {
            if (uiState.isInitialLoading && uiState.profile == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                val baseExtraActions = LocalPostExtraActions.current
                val profileExtraActions = remember(baseExtraActions, uiState.isOwnProfile, uiState.profile?.pinnedPost?.uri) {
                    if (uiState.isOwnProfile) {
                        baseExtraActions.copy(
                            pinnedPostUri = uiState.profile?.pinnedPost?.uri,
                            onTogglePinPost = viewModel::togglePinPost,
                        )
                    } else {
                        baseExtraActions
                    }
                }
                CompositionLocalProvider(LocalPostExtraActions provides profileExtraActions) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val profile = uiState.profile
                    if (profile != null) {
                        item(key = "profile_header") {
                            ProfileHeader(
                                profile = profile,
                                isOwnProfile = uiState.isOwnProfile,
                                isUpdatingFollow = uiState.isUpdatingFollow,
                                isOpeningMessage = uiState.isOpeningMessage,
                                onToggleFollow = viewModel::toggleFollow,
                                onMessageClick = { viewModel.openDirectMessage(onOpenMessage) },
                                onEditProfileClick = onEditProfileClick,
                                onBannerClick = { bannerUrl ->
                                    imageViewerState = listOf(PostImageUiModel(bannerUrl, bannerUrl, "")) to 0
                                },
                                onAvatarClick = { avatarUrl ->
                                    imageViewerState = listOf(PostImageUiModel(avatarUrl, avatarUrl, "")) to 0
                                },
                                onFollowersClick = { onFollowersClick(profile.did) },
                                onFollowingClick = { onFollowingClick(profile.did) },
                                onLinkClick = { url -> runCatching { uriHandler.openUri(url) } },
                                onMentionClick = onAuthorClick,
                                onTagClick = onTagClick,
                            )
                        }
                        item(key = "profile_tabs") {
                            ProfileTabsBar(
                                selectedTab = uiState.selectedTab,
                                onSelectTab = viewModel::selectTab,
                            )
                        }
                    }

                    if (uiState.isTabLoading) {
                        item(key = "profile_tab_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            }
                        }
                    } else {
                        when (uiState.selectedTab) {
                            ProfileTab.MEDIA -> {
                                if (uiState.posts.isEmpty()) {
                                    item(key = "profile_empty_media") { ProfileEmptyTabState() }
                                } else {
                                    val rows = uiState.posts.chunked(3)
                                    items(
                                        items = rows,
                                        key = { row -> "media_${row.first().uri}" },
                                    ) { row ->
                                        ProfileMediaGridRow(
                                            posts = row,
                                            onImageClick = { images -> imageViewerState = images to 0 },
                                        )
                                    }
                                }
                            }
                            ProfileTab.VIDEOS -> {
                                if (uiState.posts.isEmpty()) {
                                    item(key = "profile_empty_videos") { ProfileEmptyTabState() }
                                } else {
                                    val rows = uiState.posts.chunked(3)
                                    items(
                                        items = rows,
                                        key = { row -> "video_${row.first().uri}" },
                                    ) { row ->
                                        ProfileVideoGridRow(
                                            posts = row,
                                            onPostClick = onPostClick,
                                        )
                                    }
                                }
                            }
                            ProfileTab.FEEDS -> {
                                if (uiState.feeds.isEmpty()) {
                                    item(key = "profile_empty_feeds") { ProfileEmptyTabState() }
                                } else {
                                    items(uiState.feeds, key = { it.uri }) { feed ->
                                        ProfileCollectionRow(
                                            title = feed.displayName,
                                            description = feed.description,
                                            avatarUrl = feed.avatar,
                                            fallbackIcon = Icons.Default.RssFeed,
                                            count = feed.likeCount,
                                            onClick = { onFeedClick(feed.uri, feed.displayName) },
                                        )
                                    }
                                }
                            }
                            ProfileTab.LISTS -> {
                                if (uiState.isOwnProfile) {
                                    item(key = "profile_create_list") {
                                        CreateListRow(onClick = { showCreateListDialog = true })
                                    }
                                }
                                if (uiState.lists.isEmpty()) {
                                    item(key = "profile_empty_lists") { ProfileEmptyTabState() }
                                } else {
                                    items(uiState.lists, key = { it.uri }) { list ->
                                        ProfileCollectionRow(
                                            title = list.name,
                                            description = list.description,
                                            avatarUrl = list.avatar,
                                            fallbackIcon = Icons.AutoMirrored.Outlined.ListAlt,
                                            count = list.listItemCount,
                                            onClick = { onListClick(list.uri, list.name) },
                                            trailing = if (uiState.isOwnProfile) {
                                                {
                                                    var menuOpen by remember { mutableStateOf(false) }
                                                    Box {
                                                        IconButton(onClick = { menuOpen = true }) {
                                                            Icon(
                                                                imageVector = Icons.Default.MoreVert,
                                                                contentDescription = stringResource(R.string.cd_more_options),
                                                            )
                                                        }
                                                        DropdownMenu(
                                                            expanded = menuOpen,
                                                            onDismissRequest = { menuOpen = false },
                                                        ) {
                                                            DropdownMenuItem(
                                                                text = { Text(stringResource(R.string.list_edit)) },
                                                                onClick = {
                                                                    menuOpen = false
                                                                    editingList = list
                                                                },
                                                            )
                                                            DropdownMenuItem(
                                                                text = { Text(stringResource(R.string.list_delete)) },
                                                                onClick = {
                                                                    menuOpen = false
                                                                    deletingList = list
                                                                },
                                                            )
                                                        }
                                                    }
                                                }
                                            } else {
                                                null
                                            },
                                        )
                                    }
                                }
                            }
                            ProfileTab.STARTER_PACKS -> {
                                if (uiState.starterPacks.isEmpty()) {
                                    item(key = "profile_empty_packs") { ProfileEmptyTabState() }
                                } else {
                                    items(uiState.starterPacks, key = { it.uri }) { pack ->
                                        ProfileCollectionRow(
                                            title = pack.record.name,
                                            description = pack.record.description,
                                            avatarUrl = null,
                                            fallbackIcon = Icons.Outlined.Groups,
                                            count = pack.listItemCount,
                                            onClick = { onStarterPackClick(pack.uri) },
                                        )
                                    }
                                }
                            }
                            else -> {
                                if (uiState.posts.isEmpty()) {
                                    item(key = "profile_empty_posts") { ProfileEmptyTabState() }
                                } else {
                                    items(
                                        items = uiState.posts,
                                        key = { "${uiState.selectedTab.name}_${it.uri}_${it.repostedBy.orEmpty()}_${it.isPinned}" },
                                        contentType = { it.contentType },
                                    ) { post ->
                                        PostItem(
                                            post = post,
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
                                            onQuoteClick = { onQuoteClick(post) },
                                            onCollectionClick = onCollectionClick,
                                            onExternalLinkClick = { url -> uriHandler.openUri(url) },
                                            onAuthorClick = onAuthorClick,
                                            onTagClick = onTagClick,
                                            isOwnPost = uiState.currentUserDid != null && post.authorDid == uiState.currentUserDid,
                                            onDeleteClick = { pendingDeleteUri = post.uri },
                                        )
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.isLoadingMore) {
                        item(key = "profile_loading_more") {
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

            val topBarBackground by animateColorAsState(
                targetValue = if (isScrolledPastBanner) {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                } else {
                    Color.Transparent
                },
                label = "profile_top_bar_bg",
            )
            val buttonContainerColor by animateColorAsState(
                targetValue = if (isScrolledPastBanner) {
                    Color.Transparent
                } else {
                    Color.Black.copy(alpha = 0.45f)
                },
                label = "profile_top_bar_btn_bg",
            )
            val buttonTint by animateColorAsState(
                targetValue = if (isScrolledPastBanner) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    Color.White
                },
                label = "profile_top_bar_btn_tint",
            )

            Surface(
                color = topBarBackground,
                shadowElevation = if (isScrolledPastBanner) 2.dp else 0.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        if (showBackButton) {
                            IconButton(
                                onClick = onBackClick,
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(buttonContainerColor, CircleShape),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                    tint = buttonTint,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.size(36.dp))
                        }

                        AnimatedVisibility(
                            visible = isScrolledPastBanner && uiState.profile != null,
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            val headerProfile = uiState.profile
                            if (headerProfile != null) {
                                Column {
                                    Text(
                                        text = headerProfile.displayName?.takeIf { it.isNotBlank() } ?: headerProfile.handle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "@${headerProfile.handle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val activeProfile = uiState.profile
                        if (activeProfile != null) {
                            IconButton(
                                onClick = { onSearchPostsClick(activeProfile.did, activeProfile.handle) },
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(buttonContainerColor, CircleShape),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = stringResource(R.string.nav_search),
                                    tint = buttonTint,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Box {
                                IconButton(
                                    onClick = { showOverflowMenu = true },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(buttonContainerColor, CircleShape),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = stringResource(R.string.cd_more_options),
                                        tint = buttonTint,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.profile_share)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        val shareUrl = "https://bsky.app/profile/${activeProfile.handle}"
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareUrl)
                                        }
                                        context.startActivity(Intent.createChooser(intent, null))
                                    },
                                )
                                if (uiState.isOwnProfile) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.profile_edit)) },
                                        onClick = {
                                            showOverflowMenu = false
                                            onEditProfileClick()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.cd_sign_out)) },
                                        onClick = {
                                            showOverflowMenu = false
                                            showSignOutConfirm = true
                                        },
                                    )
                                } else {
                                    val isMuted = activeProfile.viewer?.muted == true
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                stringResource(
                                                    if (isMuted) R.string.profile_unmute else R.string.profile_mute,
                                                ),
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            viewModel.toggleMute()
                                        },
                                    )
                                    val isBlocked = activeProfile.viewer?.blocking != null
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                stringResource(
                                                    if (isBlocked) R.string.profile_unblock else R.string.profile_block,
                                                ),
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            viewModel.toggleBlock()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.profile_report)) },
                                        onClick = {
                                            showOverflowMenu = false
                                            pendingReportAccountDid = activeProfile.did
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.profile_add_to_list)) },
                                        onClick = {
                                            showOverflowMenu = false
                                            viewModel.loadListsWithMembership()
                                            showAddToListDialog = true
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.profile_add_to_starter_pack)) },
                                        onClick = {
                                            showOverflowMenu = false
                                            viewModel.loadStarterPackMemberships()
                                            showAddToStarterPackDialog = true
                                        },
                                    )
                                }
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
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, bottom = bottomBarPadding.calculateBottomPadding() + 16.dp),
            )

            val composeProfile = uiState.profile
            if (composeProfile != null) {
                FloatingActionButton(
                    onClick = {
                        val prefill = if (uiState.isOwnProfile) null else "@${composeProfile.handle} "
                        onComposeClick(prefill)
                    },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 16.dp, bottom = bottomBarPadding.calculateBottomPadding() + 16.dp),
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

    val reportDid = pendingReportAccountDid
    if (reportDid != null && accountReportAction != null) {
        ReportReasonDialog(
            title = stringResource(R.string.profile_report),
            onDismiss = { pendingReportAccountDid = null },
            onSubmit = { reasonType, note ->
                pendingReportAccountDid = null
                accountReportAction(reportDid, reasonType, note)
            },
        )
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text(stringResource(R.string.sign_out_confirm_title)) },
            text = { Text(stringResource(R.string.sign_out_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutConfirm = false
                        viewModel.logout()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.cd_sign_out),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showCreateListDialog) {
        ListEditorDialog(
            title = stringResource(R.string.list_create_title),
            showPurposeSelector = true,
            isSaving = uiState.isUpdatingList,
            onDismiss = { showCreateListDialog = false },
            onSave = { name, description, purpose ->
                viewModel.createList(name, description, purpose) { saved ->
                    if (saved) showCreateListDialog = false
                }
            },
        )
    }

    val listBeingEdited = editingList
    if (listBeingEdited != null) {
        ListEditorDialog(
            title = stringResource(R.string.list_edit_title),
            initialName = listBeingEdited.name,
            initialDescription = listBeingEdited.description.orEmpty(),
            initialPurpose = listBeingEdited.purpose,
            isSaving = uiState.isUpdatingList,
            onDismiss = { editingList = null },
            onSave = { name, description, purpose ->
                viewModel.updateList(listBeingEdited.uri, name, purpose, description) { saved ->
                    if (saved) editingList = null
                }
            },
        )
    }

    val listBeingDeleted = deletingList
    if (listBeingDeleted != null) {
        AlertDialog(
            onDismissRequest = { if (!uiState.isUpdatingList) deletingList = null },
            title = { Text(stringResource(R.string.list_delete_confirm_title)) },
            text = { Text(stringResource(R.string.list_delete_confirm_message, listBeingDeleted.name)) },
            confirmButton = {
                TextButton(
                    enabled = !uiState.isUpdatingList,
                    onClick = {
                        viewModel.deleteList(listBeingDeleted.uri) { deleted ->
                            if (deleted) deletingList = null
                        }
                    },
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !uiState.isUpdatingList,
                    onClick = { deletingList = null },
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showAddToListDialog) {
        MembershipSelectionDialog(
            title = stringResource(R.string.profile_add_to_list),
            emptyMessage = stringResource(R.string.profile_no_lists),
            isLoading = uiState.isLoadingMemberships,
            isUpdating = uiState.isUpdatingMembership,
            entries = uiState.listsWithMembership.map { item ->
                MembershipDialogEntry(
                    key = item.list.uri,
                    title = item.list.name,
                    subtitle = item.list.description,
                    checked = item.listItem != null,
                    onToggle = { viewModel.toggleListMembership(item) },
                )
            },
            onDismiss = { showAddToListDialog = false },
        )
    }

    if (showAddToStarterPackDialog) {
        MembershipSelectionDialog(
            title = stringResource(R.string.profile_add_to_starter_pack),
            emptyMessage = stringResource(R.string.profile_no_starter_packs),
            isLoading = uiState.isLoadingMemberships,
            isUpdating = uiState.isUpdatingMembership,
            entries = uiState.starterPackTargets.map { target ->
                MembershipDialogEntry(
                    key = target.pack.uri,
                    title = target.pack.record.name,
                    subtitle = target.pack.record.description,
                    checked = target.membershipUri != null,
                    onToggle = { viewModel.toggleStarterPackMembership(target) },
                )
            },
            onDismiss = { showAddToStarterPackDialog = false },
        )
    }
}

private data class MembershipDialogEntry(
    val key: String,
    val title: String,
    val subtitle: String?,
    val checked: Boolean,
    val onToggle: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MembershipSelectionDialog(
    title: String,
    emptyMessage: String,
    isLoading: Boolean,
    isUpdating: Boolean,
    entries: List<MembershipDialogEntry>,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, bottom = 8.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_close),
                    )
                }
            }
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                }
                entries.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = emptyMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 16.dp),
                    ) {
                        entries.forEach { entry ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isUpdating) { entry.onToggle() }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                            ) {
                                Checkbox(
                                    checked = entry.checked,
                                    onCheckedChange = null,
                                    enabled = !isUpdating,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (!entry.subtitle.isNullOrBlank()) {
                                        Text(
                                            text = entry.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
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
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileHeader(
    profile: AuthorProfile,
    isOwnProfile: Boolean,
    isUpdatingFollow: Boolean,
    isOpeningMessage: Boolean,
    onToggleFollow: () -> Unit,
    onMessageClick: () -> Unit,
    onEditProfileClick: () -> Unit,
    onBannerClick: (String) -> Unit,
    onAvatarClick: (String) -> Unit,
    onFollowersClick: () -> Unit,
    onFollowingClick: () -> Unit,
    onLinkClick: (String) -> Unit,
    onMentionClick: (String) -> Unit,
    onTagClick: (String) -> Unit,
) {
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bannerUrl = profile.banner
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(statusBarTop + 120.dp)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .then(
                    if (!bannerUrl.isNullOrBlank()) {
                        Modifier.clickable { onBannerClick(bannerUrl) }
                    } else {
                        Modifier
                    },
                ),
        ) {
            if (!bannerUrl.isNullOrBlank()) {
                AsyncImage(
                    model = bannerUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                val avatarUrl = profile.avatar
                Box(
                    modifier = Modifier
                        .offset(y = (-24).dp)
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(3.dp, MaterialTheme.colorScheme.surface, CircleShape)
                        .then(
                            if (!avatarUrl.isNullOrBlank()) {
                                Modifier.clickable { onAvatarClick(avatarUrl) }
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    UserAvatar(
                        avatarUrl = avatarUrl,
                        size = 64.dp,
                    )
                }

                if (isOwnProfile) {
                    Box(modifier = Modifier.padding(top = 8.dp)) {
                        OutlinedButton(
                            onClick = onEditProfileClick,
                            shape = RoundedCornerShape(20.dp),
                        ) {
                            Text(stringResource(R.string.profile_edit))
                        }
                    }
                } else {
                    val isFollowing = profile.viewer?.following != null
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 8.dp),
                    ) {
                        if (profile.canBeMessaged()) {
                            OutlinedIconButton(
                                onClick = onMessageClick,
                                enabled = !isOpeningMessage,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MailOutline,
                                    contentDescription = stringResource(R.string.nav_dm),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        if (isFollowing) {
                            OutlinedButton(
                                onClick = onToggleFollow,
                                enabled = !isUpdatingFollow,
                                shape = RoundedCornerShape(20.dp),
                            ) {
                                Text(stringResource(R.string.profile_following))
                            }
                        } else {
                            Button(
                                onClick = onToggleFollow,
                                enabled = !isUpdatingFollow,
                                shape = RoundedCornerShape(20.dp),
                            ) {
                                Text(stringResource(R.string.profile_follow))
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = profile.displayName?.takeIf { it.isNotBlank() } ?: profile.handle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                if (profile.verification?.verifiedStatus == "valid") {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val isCustomDomain = !profile.handle.endsWith(".bsky.social") && profile.handle.contains(".")
                if (isCustomDomain) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "@${profile.handle}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                } else {
                    Text(
                        text = "@${profile.handle}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!profile.pronouns.isNullOrBlank()) {
                    Text(
                        text = "· ${profile.pronouns}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (profile.viewer?.followedBy != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.profile_follows_you),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                if (profile.viewer?.muted == true) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.profile_muted_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                if (profile.viewer?.blocking != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.profile_blocked_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            val bio = profile.description
            if (!bio.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                val accentColor = MaterialTheme.colorScheme.primary
                val annotatedBio = remember(bio, accentColor) {
                    val facets = RichTextFacetBuilder.buildSyncFacets(bio)
                    buildRichText(bio, facets, accentColor, onMentionClick = onMentionClick, onTagClick = onTagClick)
                }
                Text(
                    text = annotatedBio,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            val validLinks = profile.links.filter {
                it.url.startsWith("http://") || it.url.startsWith("https://")
            }
            if (validLinks.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    validLinks.forEach { link ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onLinkClick(link.url) },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                if (!link.icon.isNullOrBlank()) {
                                    AsyncImage(
                                        model = link.icon,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Link,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                                Text(
                                    text = link.title.ifBlank {
                                        link.url.removePrefix("https://").removePrefix("http://").substringBefore("/")
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(modifier = Modifier.clickable(onClick = onFollowersClick)) {
                    StatText(count = profile.followersCount, label = stringResource(R.string.profile_followers_label))
                }
                Box(modifier = Modifier.clickable(onClick = onFollowingClick)) {
                    StatText(count = profile.followsCount, label = stringResource(R.string.profile_following_label))
                }
                StatText(count = profile.postsCount, label = stringResource(R.string.profile_posts_label))
            }
        }
    }
}

@Composable
private fun StatText(count: Int, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = CountFormatter.formatCompact(count),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ProfileTabsBar(
    selectedTab: ProfileTab,
    onSelectTab: (ProfileTab) -> Unit,
) {
    PrimaryScrollableTabRow(
        selectedTabIndex = selectedTab.ordinal,
        edgePadding = 12.dp,
    ) {
        ProfileTab.entries.forEach { tab ->
            val labelRes = when (tab) {
                ProfileTab.POSTS -> R.string.profile_tab_posts
                ProfileTab.REPLIES -> R.string.profile_tab_replies
                ProfileTab.MEDIA -> R.string.profile_tab_media
                ProfileTab.VIDEOS -> R.string.profile_tab_videos
                ProfileTab.FEEDS -> R.string.profile_tab_feeds
                ProfileTab.LISTS -> R.string.profile_tab_lists
                ProfileTab.STARTER_PACKS -> R.string.profile_tab_starter_packs
            }
            Tab(
                selected = tab == selectedTab,
                onClick = { onSelectTab(tab) },
                text = { Text(stringResource(labelRes), maxLines = 1) },
            )
        }
    }
}

@Composable
private fun ProfileEmptyTabState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.profile_empty_tab),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ProfileMediaGridRow(
    posts: List<com.rmc8.android.urara.ui.timeline.PostUiModel>,
    onImageClick: (List<PostImageUiModel>) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (col in 0 until 3) {
            val post = posts.getOrNull(col)
            if (post != null && post.images.isNotEmpty()) {
                val firstImage = post.images.first()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onImageClick(post.images) },
                ) {
                    AsyncImage(
                        model = firstImage.thumbUrl,
                        contentDescription = firstImage.alt.ifBlank { null },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (post.images.size > 1) {
                        Icon(
                            imageVector = Icons.Outlined.Collections,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(18.dp),
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ProfileVideoGridRow(
    posts: List<com.rmc8.android.urara.ui.timeline.PostUiModel>,
    onPostClick: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (col in 0 until 3) {
            val post = posts.getOrNull(col)
            if (post != null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onPostClick(post.uri) },
                ) {
                    if (!post.videoThumbUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = post.videoThumbUrl,
                            contentDescription = post.text.takeIf { it.isNotBlank() },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.PlayCircleFilled,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(34.dp),
                    )
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CreateListRow(onClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                text = stringResource(R.string.list_create),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}

@Composable
private fun ListEditorDialog(
    title: String,
    initialName: String = "",
    initialDescription: String = "",
    initialPurpose: String = "app.bsky.graph.defs#curatelist",
    showPurposeSelector: Boolean = false,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String?, purpose: String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }
    var purpose by remember { mutableStateOf(initialPurpose) }
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.list_name_label)) },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.list_description_label)) },
                    minLines = 2,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (showPurposeSelector) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = purpose == "app.bsky.graph.defs#curatelist",
                            onClick = { purpose = "app.bsky.graph.defs#curatelist" },
                            enabled = !isSaving,
                            label = { Text(stringResource(R.string.list_purpose_curated)) },
                        )
                        FilterChip(
                            selected = purpose == "app.bsky.graph.defs#modlist",
                            onClick = { purpose = "app.bsky.graph.defs#modlist" },
                            enabled = !isSaving,
                            label = { Text(stringResource(R.string.list_purpose_moderation)) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && !isSaving,
                onClick = {
                    onSave(
                        name.trim(),
                        description.trim().takeIf { it.isNotEmpty() },
                        purpose,
                    )
                },
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun ProfileCollectionRow(
    title: String,
    description: String?,
    avatarUrl: String?,
    fallbackIcon: ImageVector,
    count: Int?,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null) {
                        Modifier.clickable(onClick = onClick)
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                if (!avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (count != null && count > 0) {
                        Text(
                            text = CountFormatter.formatCompact(count),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (!description.isNullOrBlank()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            trailing?.invoke()
        }
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}
