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
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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

internal data class MembershipDialogEntry(
    val key: String,
    val title: String,
    val subtitle: String?,
    val checked: Boolean,
    val onToggle: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MembershipSelectionDialog(
    title: String,
    emptyMessage: String,
    isLoading: Boolean,
    isUpdating: Boolean,
    entries: List<MembershipDialogEntry>,
    onDismiss: () -> Unit,
) {
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier =
                    Modifier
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
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                }

                entries.isEmpty() -> {
                    Box(
                        modifier =
                            Modifier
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
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(max = 420.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 16.dp),
                    ) {
                        entries.forEach { entry ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier =
                                    Modifier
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
internal fun ProfileHeader(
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
            modifier =
                Modifier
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
            modifier =
                Modifier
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
                    modifier =
                        Modifier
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
                val annotatedBio =
                    remember(bio, accentColor) {
                        val facets = RichTextFacetBuilder.buildSyncFacets(bio)
                        buildRichText(bio, facets, accentColor, onMentionClick = onMentionClick, onTagClick = onTagClick)
                    }
                Text(
                    text = annotatedBio,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            val validLinks =
                profile.links.filter {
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
                            modifier =
                                Modifier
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
                                        modifier =
                                            Modifier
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
                                    text =
                                        link.title.ifBlank {
                                            link.url
                                                .removePrefix("https://")
                                                .removePrefix("http://")
                                                .substringBefore("/")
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
internal fun StatText(
    count: Int,
    label: String,
) {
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
internal fun ProfileTabsBar(
    selectedTab: ProfileTab,
    onSelectTab: (ProfileTab) -> Unit,
) {
    PrimaryScrollableTabRow(
        selectedTabIndex = selectedTab.ordinal,
        edgePadding = 12.dp,
    ) {
        ProfileTab.entries.forEach { tab ->
            val labelRes =
                when (tab) {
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
internal fun ProfileEmptyTabState() {
    Box(
        modifier =
            Modifier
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
internal fun ProfileMediaGridRow(
    posts: List<com.rmc8.android.urara.ui.timeline.PostUiModel>,
    onImageClick: (List<PostImageUiModel>) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (col in 0 until 3) {
            val post = posts.getOrNull(col)
            if (post != null && post.images.isNotEmpty()) {
                val firstImage = post.images.first()
                Box(
                    modifier =
                        Modifier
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
                            modifier =
                                Modifier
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
internal fun ProfileVideoGridRow(
    posts: List<com.rmc8.android.urara.ui.timeline.PostUiModel>,
    onPostClick: (String) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (col in 0 until 3) {
            val post = posts.getOrNull(col)
            if (post != null) {
                Box(
                    modifier =
                        Modifier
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
                        modifier =
                            Modifier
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
internal fun CreateListRow(onClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClick)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier =
                    Modifier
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
internal fun ListEditorDialog(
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
internal fun ProfileCollectionRow(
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
            modifier =
                Modifier
                    .fillMaxWidth()
                    .then(
                        if (onClick != null) {
                            Modifier.clickable(onClick = onClick)
                        } else {
                            Modifier
                        },
                    ).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier =
                    Modifier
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
