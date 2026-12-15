package com.rmc8.android.urara.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.rmc8.android.urara.ui.components.DeletePostConfirmDialog
import com.rmc8.android.urara.ui.components.FullscreenImageDialog
import com.rmc8.android.urara.ui.components.PostItem
import com.rmc8.android.urara.ui.components.UserAvatar
import com.rmc8.android.urara.ui.timeline.PostImageUiModel
import com.rmc8.android.urara.ui.util.CountFormatter
import com.rmc8.android.urara.ui.util.RichTextFacetBuilder
import com.rmc8.android.urara.ui.util.asString
import com.rmc8.android.urara.ui.util.buildRichText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    showBackButton: Boolean,
    onBackClick: () -> Unit,
    onPostClick: (String) -> Unit,
    onAuthorClick: (String) -> Unit,
    bottomBarPadding: PaddingValues = PaddingValues(0.dp),
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    var imageViewerState by remember { mutableStateOf<Pair<List<PostImageUiModel>, Int>?>(null) }
    var pendingDeleteUri by remember { mutableStateOf<String?>(null) }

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
        topBar = {
            Column {
                TopAppBar(
                    expandedHeight = 48.dp,
                    title = {
                        Text(
                            text = uiState.profile?.displayName?.takeIf { it.isNotBlank() }
                                ?: uiState.profile?.handle?.let { "@$it" }
                                ?: stringResource(R.string.nav_profile),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        if (showBackButton) {
                            IconButton(onClick = onBackClick) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                )
                            }
                        }
                    },
                    actions = {
                        if (!showBackButton && uiState.isOwnProfile) {
                            IconButton(onClick = viewModel::logout) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = stringResource(R.string.cd_sign_out),
                                )
                            }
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
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .padding(bottom = bottomBarPadding.calculateBottomPadding()),
        ) {
            if (uiState.isInitialLoading && uiState.profile == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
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
                                onToggleFollow = viewModel::toggleFollow,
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
                            ProfileTab.LISTS -> {
                                if (uiState.lists.isEmpty()) {
                                    item(key = "profile_empty_lists") { ProfileEmptyTabState() }
                                } else {
                                    items(uiState.lists, key = { it.uri }) { list ->
                                        ProfileListCard(list = list)
                                    }
                                }
                            }
                            ProfileTab.STARTER_PACKS -> {
                                if (uiState.starterPacks.isEmpty()) {
                                    item(key = "profile_empty_packs") { ProfileEmptyTabState() }
                                } else {
                                    items(uiState.starterPacks, key = { it.uri }) { pack ->
                                        ProfileStarterPackCard(pack = pack)
                                    }
                                }
                            }
                            else -> {
                                if (uiState.posts.isEmpty()) {
                                    item(key = "profile_empty_posts") { ProfileEmptyTabState() }
                                } else {
                                    items(
                                        items = uiState.posts,
                                        key = { "${uiState.selectedTab.name}_${it.uri}_${it.repostedBy.orEmpty()}" },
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
                                            onExternalLinkClick = { url -> uriHandler.openUri(url) },
                                            onAuthorClick = onAuthorClick,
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

@Composable
private fun ProfileHeader(
    profile: AuthorProfile,
    isOwnProfile: Boolean,
    isUpdatingFollow: Boolean,
    onToggleFollow: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .background(MaterialTheme.colorScheme.primaryContainer),
        ) {
            if (!profile.banner.isNullOrBlank()) {
                AsyncImage(
                    model = profile.banner,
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
                Box(
                    modifier = Modifier
                        .offset(y = (-24).dp)
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(3.dp, MaterialTheme.colorScheme.surface, CircleShape),
                ) {
                    UserAvatar(
                        avatarUrl = profile.avatar,
                        size = 64.dp,
                    )
                }

                if (!isOwnProfile) {
                    val isFollowing = profile.viewer?.following != null
                    Box(modifier = Modifier.padding(top = 8.dp)) {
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
                if (!profile.handle.endsWith(".bsky.social") && profile.handle.contains(".")) {
                    Icon(
                        imageVector = Icons.Outlined.Language,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Text(
                    text = "@${profile.handle}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
            }

            val bio = profile.description
            if (!bio.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                val accentColor = MaterialTheme.colorScheme.primary
                val annotatedBio = remember(bio, accentColor) {
                    val facets = RichTextFacetBuilder.buildSyncFacets(bio)
                    buildRichText(bio, facets, accentColor)
                }
                Text(
                    text = annotatedBio,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                StatText(count = profile.followersCount, label = stringResource(R.string.profile_followers_label))
                StatText(count = profile.followsCount, label = stringResource(R.string.profile_following_label))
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
private fun ProfileListCard(list: ListView) {
    OutlinedCard(
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = list.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!list.description.isNullOrBlank()) {
                Text(
                    text = list.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ProfileStarterPackCard(pack: StarterPackViewBasic) {
    OutlinedCard(
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = pack.record.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!pack.record.description.isNullOrBlank()) {
                Text(
                    text = pack.record.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
