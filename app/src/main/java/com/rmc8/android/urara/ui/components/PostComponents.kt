package com.rmc8.android.urara.ui.components

import android.content.ClipData
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.ImageLayoutMode
import com.rmc8.android.urara.ui.timeline.ExternalLinkUiModel
import com.rmc8.android.urara.ui.timeline.PostImageUiModel
import com.rmc8.android.urara.ui.timeline.PostUiModel
import com.rmc8.android.urara.ui.timeline.QuotedCollectionType
import com.rmc8.android.urara.ui.timeline.QuotedCollectionUiModel
import com.rmc8.android.urara.ui.timeline.QuotedPostUiModel
import com.rmc8.android.urara.ui.timeline.QuotedUnavailableReason
import com.rmc8.android.urara.ui.timeline.StandardSiteKind
import com.rmc8.android.urara.ui.util.CountFormatter
import com.rmc8.android.urara.ui.util.asString
import com.rmc8.android.urara.ui.util.buildRichText
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

val LocalHideReactionCounts = compositionLocalOf { false }
val LocalImageLayoutMode = compositionLocalOf { ImageLayoutMode.GRID }

data class PostExtraActions(
    val bookmarkedUris: Set<String> = emptySet(),
    val onToggleBookmark: ((PostUiModel) -> Unit)? = null,
    val onReportPost: ((PostUiModel) -> Unit)? = null,
    val onOpenReactions: ((PostUiModel) -> Unit)? = null,
    val hiddenPostUris: Set<String> = emptySet(),
    val mutedThreadRoots: Set<String> = emptySet(),
    val onHidePost: ((PostUiModel) -> Unit)? = null,
    val onToggleMuteThread: ((PostUiModel) -> Unit)? = null,
    val pinnedPostUri: String? = null,
    val onTogglePinPost: ((PostUiModel) -> Unit)? = null,
)

val LocalPostExtraActions = compositionLocalOf { PostExtraActions() }
val LocalAccountReportAction = compositionLocalOf<((did: String, reasonType: String, note: String) -> Unit)?> { null }

@Composable
fun PostItem(
    post: PostUiModel,
    onPostClick: () -> Unit,
    onLikeClick: () -> Unit,
    onRepostClick: () -> Unit,
    onImageClick: (List<PostImageUiModel>, Int) -> Unit,
    onExternalLinkClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onReplyClick: () -> Unit = onPostClick,
    onAuthorClick: ((String) -> Unit)? = null,
    onTagClick: ((String) -> Unit)? = null,
    onVideoClick: ((String) -> Unit)? = null,
    onQuoteClick: (() -> Unit)? = null,
    onCollectionClick: ((QuotedCollectionUiModel) -> Unit)? = null,
    onRepostCountClick: (() -> Unit)? = null,
    onLikeCountClick: (() -> Unit)? = null,
    onQuoteCountClick: (() -> Unit)? = null,
    isOwnPost: Boolean = false,
    onDeleteClick: (() -> Unit)? = null,
    onMuteAuthorClick: (() -> Unit)? = null,
    onBlockAuthorClick: (() -> Unit)? = null,
    isFocused: Boolean = false,
    showTopThreadLine: Boolean = false,
    showBottomThreadLine: Boolean = false,
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val extraActions = LocalPostExtraActions.current
    if (!isFocused && post.uri in extraActions.hiddenPostUris) {
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onPostClick)
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = if (showTopThreadLine) 0.dp else 12.dp,
                bottom = if (showBottomThreadLine) 0.dp else 12.dp,
            ),
    ) {
        if (post.isPinned) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 34.dp, bottom = 6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.PushPin,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.post_pinned),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else if (!post.repostedBy.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 34.dp, bottom = 6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Repeat,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.post_reposted_by, post.repostedBy),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        val canOpenAuthor = onAuthorClick != null && post.authorDid.isNotBlank()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxHeight(),
            ) {
                if (showTopThreadLine) {
                    VerticalDivider(
                        modifier = Modifier.height(12.dp),
                        thickness = 2.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(enabled = canOpenAuthor) {
                            onAuthorClick?.invoke(post.authorDid)
                        },
                ) {
                    UserAvatar(
                        avatarUrl = post.authorAvatarUrl,
                        size = 42.dp,
                    )
                }
                if (showBottomThreadLine) {
                    Spacer(modifier = Modifier.height(4.dp))
                    VerticalDivider(
                        modifier = Modifier.weight(1f),
                        thickness = 2.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(
                        top = if (showTopThreadLine) 12.dp else 0.dp,
                        bottom = if (showBottomThreadLine) 12.dp else 0.dp,
                    ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = canOpenAuthor) {
                                onAuthorClick?.invoke(post.authorDid)
                            },
                    ) {
                        Text(
                            text = post.authorDisplayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "@${post.authorHandle}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    val relativeTimeText = post.relativeTime.asString()
                    if (relativeTimeText.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = relativeTimeText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }

                if (post.text.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val annotatedText = remember(post.uri, post.text, accentColor, onAuthorClick, onTagClick) {
                        buildRichText(
                            text = post.text,
                            facets = post.facets,
                            accentColor = accentColor,
                            onMentionClick = onAuthorClick,
                            onTagClick = onTagClick,
                        )
                    }
                    Text(
                        text = annotatedText,
                        style = if (isFocused) {
                            MaterialTheme.typography.bodyLarge
                        } else {
                            MaterialTheme.typography.bodyMedium
                        },
                    )
                }

                if (post.images.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    PostImageGrid(
                        images = post.images,
                        onImageClick = { index -> onImageClick(post.images, index) },
                    )
                }

                if (post.hasVideo) {
                    Spacer(modifier = Modifier.height(8.dp))
                    VideoThumbnailCard(
                        thumbUrl = post.videoThumbUrl,
                        aspectRatio = post.videoAspectRatio ?: (16f / 9f),
                        onClick = {
                            val playlist = post.videoPlaylistUrl
                            if (!playlist.isNullOrBlank() && onVideoClick != null) {
                                onVideoClick(playlist)
                            } else {
                                onPostClick()
                            }
                        },
                    )
                }

                if (post.externalLink != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    ExternalLinkCard(
                        link = post.externalLink,
                        onClick = { onExternalLinkClick(post.externalLink.uri) },
                    )
                }

                if (post.quotedPost != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    QuotedPostCard(
                        quoted = post.quotedPost,
                        onImageClick = { index -> onImageClick(post.quotedPost.images, index) },
                    )
                } else if (post.quotedCollection != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    QuotedCollectionCard(
                        collection = post.quotedCollection,
                        onClick = if (onCollectionClick != null &&
                            post.quotedCollection.uri.isNotBlank() &&
                            post.quotedCollection.type != QuotedCollectionType.STARTER_PACK
                        ) {
                            { onCollectionClick(post.quotedCollection) }
                        } else {
                            null
                        },
                    )
                } else if (post.quotedUnavailableReason != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    QuotedUnavailableCard(reason = post.quotedUnavailableReason)
                }

                if (isFocused) {
                    val fullTimestamp = remember(post.createdAtIso) {
                        formatFullDateTime(post.createdAtIso)
                    }
                    val metadataParts = buildList {
                        if (!fullTimestamp.isNullOrBlank()) add(fullTimestamp)
                        if (!post.via.isNullOrBlank()) add("via ${post.via}")
                    }
                    if (metadataParts.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = metadataParts.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                val hideReactionCounts = LocalHideReactionCounts.current
                if (!hideReactionCounts && isFocused &&
                    post.quoteCount > 0 && onQuoteCountClick != null
                ) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "${CountFormatter.formatCompact(post.quoteCount)} ${stringResource(R.string.post_quotes_label)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable(onClick = onQuoteCountClick),
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ActionCount(
                        icon = Icons.Default.ChatBubbleOutline,
                        contentDescription = stringResource(R.string.cd_reply),
                        count = post.replyCount,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = onReplyClick,
                    )
                    Box {
                        var showRepostMenu by remember { mutableStateOf(false) }
                        ActionCount(
                            icon = Icons.Default.Repeat,
                            contentDescription = stringResource(R.string.cd_repost),
                            count = post.repostCount,
                            tint = if (post.viewerRepostUri != null) {
                                Color(0xFF00BA7C)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            onClick = {
                                if (onQuoteClick != null) {
                                    showRepostMenu = true
                                } else {
                                    onRepostClick()
                                }
                            },
                        )
                        if (onQuoteClick != null) {
                            DropdownMenu(
                                expanded = showRepostMenu,
                                onDismissRequest = { showRepostMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(
                                                if (post.viewerRepostUri != null) {
                                                    R.string.quote_unrepost
                                                } else {
                                                    R.string.quote_repost
                                                },
                                            ),
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(imageVector = Icons.Default.Repeat, contentDescription = null)
                                    },
                                    onClick = {
                                        showRepostMenu = false
                                        onRepostClick()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.quote_post)) },
                                    leadingIcon = {
                                        Icon(imageVector = Icons.Default.FormatQuote, contentDescription = null)
                                    },
                                    onClick = {
                                        showRepostMenu = false
                                        onQuoteClick()
                                    },
                                )
                            }
                        }
                    }
                    ActionCount(
                        icon = if (post.viewerLikeUri != null) {
                            Icons.Default.Favorite
                        } else {
                            Icons.Default.FavoriteBorder
                        },
                        contentDescription = stringResource(R.string.cd_like),
                        count = post.likeCount,
                        tint = if (post.viewerLikeUri != null) {
                            Color(0xFFF91880)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        onClick = onLikeClick,
                    )
                    var showMoreMenu by remember { mutableStateOf(false) }
                    val context = LocalContext.current
                    val extraActions = LocalPostExtraActions.current
                    val isBookmarked = post.uri in extraActions.bookmarkedUris
                    Box {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { showMoreMenu = true },
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreHoriz,
                                contentDescription = stringResource(R.string.cd_more_options),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                        ) {
                            if (post.text.isNotBlank()) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.post_menu_copy_text)) },
                                    onClick = {
                                        showMoreMenu = false
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("post", post.text))
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.post_menu_share)) },
                                onClick = {
                                    showMoreMenu = false
                                    val rkey = post.uri.substringAfterLast('/')
                                    val shareUrl = "https://bsky.app/profile/${post.authorHandle}/post/$rkey"
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareUrl)
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(sendIntent, null))
                                    }
                                },
                            )
                            if (onQuoteClick != null) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.quote_post)) },
                                    onClick = {
                                        showMoreMenu = false
                                        onQuoteClick()
                                    },
                                )
                            }
                            if (extraActions.onOpenReactions != null &&
                                (post.repostCount > 0 || post.likeCount > 0 || isFocused)
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.post_menu_view_reactions)) },
                                    onClick = {
                                        showMoreMenu = false
                                        extraActions.onOpenReactions.invoke(post)
                                    },
                                )
                            }
                            if (extraActions.onToggleBookmark != null) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(
                                                if (isBookmarked) {
                                                    R.string.post_menu_remove_bookmark
                                                } else {
                                                    R.string.post_menu_bookmark
                                                },
                                            ),
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        extraActions.onToggleBookmark.invoke(post)
                                    },
                                )
                            }
                            if (!isOwnPost && extraActions.onHidePost != null) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.post_menu_hide)) },
                                    onClick = {
                                        showMoreMenu = false
                                        extraActions.onHidePost.invoke(post)
                                    },
                                )
                            }
                            if (extraActions.onToggleMuteThread != null) {
                                val threadRoot = post.replyRootRef?.uri ?: post.uri
                                val isThreadMuted = threadRoot in extraActions.mutedThreadRoots
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(
                                                if (isThreadMuted) {
                                                    R.string.post_menu_unmute_thread
                                                } else {
                                                    R.string.post_menu_mute_thread
                                                },
                                            ),
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        extraActions.onToggleMuteThread.invoke(post)
                                    },
                                )
                            }
                            if (!isOwnPost && extraActions.onReportPost != null) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.post_menu_report)) },
                                    onClick = {
                                        showMoreMenu = false
                                        extraActions.onReportPost.invoke(post)
                                    },
                                )
                            }
                            if (!isOwnPost && onMuteAuthorClick != null) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.profile_mute)) },
                                    onClick = {
                                        showMoreMenu = false
                                        onMuteAuthorClick()
                                    },
                                )
                            }
                            if (!isOwnPost && onBlockAuthorClick != null) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.profile_block)) },
                                    onClick = {
                                        showMoreMenu = false
                                        onBlockAuthorClick()
                                    },
                                )
                            }
                            if (isOwnPost && extraActions.onTogglePinPost != null) {
                                val isPinnedPost = post.isPinned ||
                                    (extraActions.pinnedPostUri != null && extraActions.pinnedPostUri == post.uri)
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(
                                                if (isPinnedPost) R.string.action_unpin_post else R.string.action_pin_post,
                                            ),
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.PushPin,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        extraActions.onTogglePinPost.invoke(post)
                                    },
                                )
                            }
                            if (isOwnPost && onDeleteClick != null) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.action_delete),
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        onDeleteClick()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PostImageGrid(
    images: List<PostImageUiModel>,
    onImageClick: (Int) -> Unit,
) {
    if (LocalImageLayoutMode.current == ImageLayoutMode.HORIZONTAL_SQUARE && images.size > 1) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        ) {
            images.forEachIndexed { index, image ->
                GridImageItem(
                    image = image,
                    onClick = { onImageClick(index) },
                    modifier = Modifier.size(168.dp),
                )
            }
        }
        return
    }

    when (images.size) {
        1 -> {
            GridImageItem(
                image = images[0],
                onClick = { onImageClick(0) },
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
            )
        }
        2 -> {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                images.forEachIndexed { index, image ->
                    GridImageItem(
                        image = image,
                        onClick = { onImageClick(index) },
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f),
                    )
                }
            }
        }
        3 -> {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
            ) {
                GridImageItem(
                    image = images[0],
                    onClick = { onImageClick(0) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                ) {
                    GridImageItem(
                        image = images[1],
                        onClick = { onImageClick(1) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                    GridImageItem(
                        image = images[2],
                        onClick = { onImageClick(2) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                }
            }
        }
        else -> {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                images.chunked(2).forEachIndexed { rowIndex, rowImages ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        rowImages.forEachIndexed { colIndex, image ->
                            val index = rowIndex * 2 + colIndex
                            GridImageItem(
                                image = image,
                                onClick = { onImageClick(index) },
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(4f / 3f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UserAvatar(
    avatarUrl: String?,
    size: androidx.compose.ui.unit.Dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(size * 0.55f),
        )
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun GridImageItem(
    image: PostImageUiModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    AsyncImage(
        model = image.thumbUrl,
        contentDescription = image.alt.ifEmpty { null },
        contentScale = ContentScale.Crop,
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClick = onClick),
    )
}

@Composable
fun ExternalLinkCard(
    link: ExternalLinkUiModel,
    onClick: () -> Unit,
) {
    OutlinedCard(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            if (!link.thumbUrl.isNullOrBlank()) {
                AsyncImage(
                    model = link.thumbUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.91f),
                )
            }
            Column(modifier = Modifier.padding(12.dp)) {
                if (link.standardSiteKind != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(bottom = 6.dp),
                    ) {
                        Icon(
                            imageVector = if (link.standardSiteKind == StandardSiteKind.PUBLICATION) {
                                Icons.AutoMirrored.Outlined.MenuBook
                            } else {
                                Icons.AutoMirrored.Outlined.Article
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = stringResource(
                                    if (link.standardSiteKind == StandardSiteKind.PUBLICATION) {
                                        R.string.standard_site_publication
                                    } else {
                                        R.string.standard_site_article
                                    },
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = link.domain,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                } else {
                    Text(
                        text = link.domain,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }
                Text(
                    text = link.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (link.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = link.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (link.standardSiteKind == StandardSiteKind.DOCUMENT) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${stringResource(R.string.standard_site_read)} ↗",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
fun QuotedPostCard(
    quoted: QuotedPostUiModel,
    onImageClick: (Int) -> Unit,
) {
    OutlinedCard(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(
                    avatarUrl = quoted.authorAvatarUrl,
                    size = 18.dp,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = quoted.authorDisplayName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "@${quoted.authorHandle}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (quoted.text.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = quoted.text,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (quoted.images.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                PostImageGrid(
                    images = quoted.images,
                    onImageClick = onImageClick,
                )
            }
        }
    }
}

@Composable
private fun ActionCount(
    icon: ImageVector,
    contentDescription: String,
    count: Int,
    tint: Color,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
        if (count > 0 && !LocalHideReactionCounts.current) {
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = tint,
            )
        }
    }
}

@Composable
fun FullscreenImageDialog(
    images: List<PostImageUiModel>,
    initialIndex: Int,
    onDismiss: () -> Unit,
) {
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, (images.size - 1).coerceAtLeast(0)),
        pageCount = { images.size },
    )
    var isCurrentPageZoomed by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        isCurrentPageZoomed = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isCurrentPageZoomed,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                ZoomableFullscreenImagePage(
                    image = images[page],
                    isCurrentPage = page == pagerState.currentPage,
                    onZoomChanged = { zoomed ->
                        if (page == pagerState.currentPage) {
                            isCurrentPageZoomed = zoomed
                        }
                    },
                    onDismiss = onDismiss,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (images.size > 1) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${images.size}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(start = 12.dp),
                    )
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = Color.White,
                    )
                }
            }

            val currentAlt = images.getOrNull(pagerState.currentPage)?.alt.orEmpty()
            if (currentAlt.isNotBlank()) {
                Text(
                    text = currentAlt,
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.6f))
                        .navigationBarsPadding()
                        .padding(16.dp),
                )
            }
        }
    }
}

@Composable
private fun ZoomableFullscreenImagePage(
    image: PostImageUiModel,
    isCurrentPage: Boolean,
    onZoomChanged: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var isFullsizeLoaded by remember(image.fullsizeUrl) { mutableStateOf(false) }
    var scale by remember(image.fullsizeUrl) { mutableFloatStateOf(1f) }
    var offset by remember(image.fullsizeUrl) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(isCurrentPage) {
        if (!isCurrentPage && scale > 1f) {
            scale = 1f
            offset = Offset.Zero
        }
    }

    LaunchedEffect(scale) {
        onZoomChanged(scale > 1.01f)
    }

    fun clampOffset(targetOffset: Offset, targetScale: Float): Offset {
        if (targetScale <= 1.01f || containerSize == IntSize.Zero) return Offset.Zero
        val maxX = (containerSize.width * (targetScale - 1f)) / 2f
        val maxY = (containerSize.height * (targetScale - 1f)) / 2f
        return Offset(
            x = targetOffset.x.coerceIn(-maxX, maxX),
            y = targetOffset.y.coerceIn(-maxY, maxY),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .pointerInput(image.fullsizeUrl) {
                detectTapGestures(
                    onTap = { onDismiss() },
                    onDoubleTap = { tapOffset ->
                        if (scale > 1.01f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            val targetScale = 2.5f
                            val centerX = containerSize.width / 2f
                            val centerY = containerSize.height / 2f
                            val targetOffset = Offset(
                                x = (centerX - tapOffset.x) * (targetScale - 1f),
                                y = (centerY - tapOffset.y) * (targetScale - 1f),
                            )
                            scale = targetScale
                            offset = clampOffset(targetOffset, targetScale)
                        }
                    },
                )
            }
            .pointerInput(image.fullsizeUrl) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pointerCount = event.changes.count { it.pressed }
                        if (pointerCount >= 2 || scale > 1.01f) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val newScale = (scale * zoomChange).coerceIn(1f, 4f)
                            if (newScale <= 1.01f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = newScale
                                offset = clampOffset(offset + panChange, newScale)
                            }
                            event.changes.forEach { change ->
                                if (change.positionChanged()) {
                                    change.consume()
                                }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = image.thumbUrl,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
            AsyncImage(
                model = image.fullsizeUrl,
                contentDescription = image.alt.ifEmpty { null },
                contentScale = ContentScale.Fit,
                onSuccess = { isFullsizeLoaded = true },
                onError = { isFullsizeLoaded = true },
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (!isFullsizeLoaded) {
            CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.size(32.dp),
            )
        }
    }
}

@Composable
fun DeletePostConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_dialog_title)) },
        text = { Text(stringResource(R.string.delete_dialog_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
fun EmptyWithRetryState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = onRetry) {
            Text(stringResource(R.string.action_retry))
        }
    }
}

@Composable
private fun VideoThumbnailCard(
    thumbUrl: String?,
    aspectRatio: Float,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (!thumbUrl.isNullOrBlank()) {
            AsyncImage(
                model = thumbUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Icon(
            imageVector = Icons.Filled.PlayCircleFilled,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.size(52.dp),
        )
    }
}

@Composable
private fun QuotedCollectionCard(
    collection: QuotedCollectionUiModel,
    onClick: (() -> Unit)? = null,
) {
    OutlinedCard(
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                },
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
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
                if (!collection.avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = collection.avatarUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = when (collection.type) {
                            QuotedCollectionType.FEED -> Icons.Default.RssFeed
                            QuotedCollectionType.LIST -> Icons.AutoMirrored.Outlined.ListAlt
                            QuotedCollectionType.STARTER_PACK -> Icons.Outlined.Groups
                        },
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
                Text(
                    text = collection.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!collection.subtitle.isNullOrBlank()) {
                    Text(
                        text = collection.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!collection.description.isNullOrBlank()) {
                    Text(
                        text = collection.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuotedUnavailableCard(reason: QuotedUnavailableReason) {
    val textRes = when (reason) {
        QuotedUnavailableReason.NOT_FOUND -> R.string.embed_post_not_found
        QuotedUnavailableReason.BLOCKED -> R.string.embed_post_blocked
        QuotedUnavailableReason.DETACHED -> R.string.embed_post_detached
    }
    OutlinedCard(
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(textRes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(12.dp),
        )
    }
}

@Composable
fun FullscreenVideoDialog(
    playlistUrl: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val player = remember(playlistUrl) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(playlistUrl))
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(player) {
        onDispose {
            player.release()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding(),
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            this.player = player
                            useController = true
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
fun ReportReasonDialog(
    title: String,
    onDismiss: () -> Unit,
    onSubmit: (reasonType: String, note: String) -> Unit,
) {
    val reasons = listOf(
        "com.atproto.moderation.defs#reasonSpam" to stringResource(R.string.report_reason_spam),
        "com.atproto.moderation.defs#reasonViolation" to stringResource(R.string.report_reason_violation),
        "com.atproto.moderation.defs#reasonMisleading" to stringResource(R.string.report_reason_misleading),
        "com.atproto.moderation.defs#reasonSexual" to stringResource(R.string.report_reason_sexual),
        "com.atproto.moderation.defs#reasonRude" to stringResource(R.string.report_reason_rude),
        "com.atproto.moderation.defs#reasonOther" to stringResource(R.string.report_reason_other),
    )
    var selectedReason by remember { mutableStateOf(reasons.first().first) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                reasons.forEach { (key, label) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedReason = key }
                            .padding(vertical = 4.dp),
                    ) {
                        RadioButton(
                            selected = selectedReason == key,
                            onClick = null,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.report_note_label)) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(selectedReason, note.trim()) }) {
                Text(stringResource(R.string.report_submit))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

private fun formatFullDateTime(isoTime: String): String? {
    if (isoTime.isBlank()) return null
    return runCatching {
        val instant = Instant.parse(isoTime)
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withZone(ZoneId.systemDefault())
            .format(instant)
    }.getOrNull()
}

@Composable
fun ScrollToTopButton(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 2.dp,
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.ArrowUpward,
                    contentDescription = stringResource(R.string.cd_scroll_to_top),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
