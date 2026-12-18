package com.rmc8.android.urara.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.History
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
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLayoutResult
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
import com.rmc8.android.urara.ui.PostEditOverlay
import com.rmc8.android.urara.ui.applyEditOverlay
import com.rmc8.android.urara.ui.timeline.ExternalLinkUiModel
import com.rmc8.android.urara.ui.timeline.PostImageUiModel
import com.rmc8.android.urara.ui.timeline.PostUiModel
import com.rmc8.android.urara.ui.timeline.QuotedCollectionType
import com.rmc8.android.urara.ui.timeline.QuotedCollectionUiModel
import com.rmc8.android.urara.ui.timeline.QuotedPostUiModel
import com.rmc8.android.urara.ui.timeline.QuotedUnavailableReason
import com.rmc8.android.urara.ui.timeline.StandardSiteKind
import com.rmc8.android.urara.ui.util.CountFormatter
import com.rmc8.android.urara.ui.util.PostEditRules
import com.rmc8.android.urara.ui.util.asString
import com.rmc8.android.urara.ui.util.buildRichText
import com.skydoves.compose.stability.runtime.TraceRecomposition
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

val LocalHideReactionCounts = compositionLocalOf { false }
val LocalImageLayoutMode = compositionLocalOf { ImageLayoutMode.GRID }

data class StandardSiteReactionState(
    val reactionUri: String?,
    val likeCount: Int,
)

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
    val standardSiteReactions: Map<String, StandardSiteReactionState> = emptyMap(),
    val onStandardSiteReact: ((ExternalLinkUiModel) -> Unit)? = null,
    val editedPosts: Map<String, PostEditOverlay> = emptyMap(),
    val onEditPost: ((PostUiModel) -> Unit)? = null,
    val onOpenEditHistory: ((PostUiModel) -> Unit)? = null,
)

val LocalPostExtraActions = compositionLocalOf { PostExtraActions() }
val LocalAccountReportAction = compositionLocalOf<((did: String, reasonType: String, note: String) -> Unit)?> { null }

@TraceRecomposition(traceStates = true)
@Composable
fun PostItem(
    postModel: PostUiModel,
    onPostClick: () -> Unit,
    onLikeClick: () -> Unit,
    onRepostClick: () -> Unit,
    onImageClick: (List<PostImageUiModel>, Int) -> Unit,
    onExternalLinkClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onReplyClick: () -> Unit = onPostClick,
    onAuthorClick: ((String) -> Unit)? = null,
    onTagClick: ((String) -> Unit)? = null,
    onMuteTag: ((String) -> Unit)? = null,
    showPostInspector: Boolean = false,
    zenMode: Boolean = false,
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
    val extraActions = LocalPostExtraActions.current
    val post = extraActions.editedPosts[postModel.uri]?.let { postModel.applyEditOverlay(it) } ?: postModel
    PostItemContent(
        post = post,
        onPostClick = onPostClick,
        onLikeClick = onLikeClick,
        onRepostClick = onRepostClick,
        onImageClick = onImageClick,
        onExternalLinkClick = onExternalLinkClick,
        modifier = modifier,
        onReplyClick = onReplyClick,
        onAuthorClick = onAuthorClick,
        onTagClick = onTagClick,
        onMuteTag = onMuteTag,
        showPostInspector = showPostInspector,
        zenMode = zenMode,
        onVideoClick = onVideoClick,
        onQuoteClick = onQuoteClick,
        onCollectionClick = onCollectionClick,
        onRepostCountClick = onRepostCountClick,
        onLikeCountClick = onLikeCountClick,
        onQuoteCountClick = onQuoteCountClick,
        isOwnPost = isOwnPost,
        onDeleteClick = onDeleteClick,
        onMuteAuthorClick = onMuteAuthorClick,
        onBlockAuthorClick = onBlockAuthorClick,
        isFocused = isFocused,
        showTopThreadLine = showTopThreadLine,
        showBottomThreadLine = showBottomThreadLine,
    )
}

@Composable
private fun PostItemContent(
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
    onMuteTag: ((String) -> Unit)? = null,
    showPostInspector: Boolean = false,
    zenMode: Boolean = false,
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
    val currentOnPostClick by rememberUpdatedState(onPostClick)
    if (!isFocused && post.uri in extraActions.hiddenPostUris) {
        return
    }

    Column(
        modifier =
            modifier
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

        if (!post.replyToHandle.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 34.dp, bottom = 6.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Reply,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.post_replying_to, post.replyToHandle),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        val canOpenAuthor = onAuthorClick != null && post.authorDid.isNotBlank()
        Row(
            modifier =
                Modifier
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
                    modifier =
                        Modifier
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
                modifier =
                    Modifier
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
                        modifier =
                            Modifier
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
                    if (!post.editedAt.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.post_edited),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier =
                                Modifier.clickable(enabled = extraActions.onOpenEditHistory != null) {
                                    extraActions.onOpenEditHistory?.invoke(post)
                                },
                        )
                    }
                }

                if (post.text.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val annotatedText =
                        remember(post.uri, post.text, accentColor, onAuthorClick, onTagClick) {
                            buildRichText(
                                text = post.text,
                                facets = post.facets,
                                accentColor = accentColor,
                                onMentionClick = onAuthorClick,
                                onTagClick = onTagClick,
                            )
                        }
                    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
                    var longPressedTag by remember { mutableStateOf<String?>(null) }
                    Text(
                        text = annotatedText,
                        onTextLayout = { textLayoutResult = it },
                        modifier =
                            Modifier.pointerInput(annotatedText) {
                                detectTapGestures(
                                    onTap = { currentOnPostClick() },
                                    onLongPress = { pos ->
                                        val layout = textLayoutResult ?: return@detectTapGestures
                                        val offset = layout.getOffsetForPosition(pos)
                                        val tag =
                                            annotatedText
                                                .getLinkAnnotations(offset, offset)
                                                .mapNotNull { (it.item as? LinkAnnotation.Clickable)?.tag }
                                                .firstOrNull { it.startsWith("tag:") }
                                                ?.removePrefix("tag:")
                                        if (!tag.isNullOrBlank()) {
                                            longPressedTag = tag
                                        }
                                    },
                                )
                            },
                        style =
                            if (isFocused) {
                                MaterialTheme.typography.bodyLarge
                            } else {
                                MaterialTheme.typography.bodyMedium
                            },
                    )
                    val activeTag = longPressedTag
                    if (activeTag != null) {
                        val context = LocalContext.current
                        AlertDialog(
                            onDismissRequest = { longPressedTag = null },
                            title = { Text("#$activeTag") },
                            text = {
                                Column {
                                    if (onTagClick != null) {
                                        TextButton(
                                            onClick = {
                                                longPressedTag = null
                                                onTagClick(activeTag)
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(stringResource(R.string.hashtag_menu_search))
                                        }
                                    }
                                    if (onMuteTag != null) {
                                        TextButton(
                                            onClick = {
                                                longPressedTag = null
                                                onMuteTag(activeTag)
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(stringResource(R.string.hashtag_menu_mute))
                                        }
                                    }
                                    TextButton(
                                        onClick = {
                                            context
                                                .getSystemService(android.content.ClipboardManager::class.java)
                                                ?.setPrimaryClip(
                                                    android.content.ClipData.newPlainText(
                                                        "tag",
                                                        "#$activeTag",
                                                    ),
                                                )
                                            longPressedTag = null
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(stringResource(R.string.hashtag_menu_copy))
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { longPressedTag = null }) {
                                    Text(stringResource(R.string.cd_close))
                                }
                            },
                        )
                    }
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
                    val reaction =
                        post.externalLink.standardSiteSubjectUri
                            ?.let { extraActions.standardSiteReactions[it] }
                    ExternalLinkCard(
                        link =
                            if (reaction != null) {
                                post.externalLink.copy(
                                    standardSiteLikeUri = reaction.reactionUri,
                                    standardSiteLikeCount = reaction.likeCount,
                                )
                            } else {
                                post.externalLink
                            },
                        onClick = { onExternalLinkClick(post.externalLink.uri) },
                        onStandardSiteReact = extraActions.onStandardSiteReact,
                    )
                }

                if (post.quotedPost != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    QuotedPostCard(
                        quoted = post.quotedPost,
                        onImageClick = { index -> onImageClick(post.quotedPost.images, index) },
                        quotedCid = post.quotedRecordCid,
                    )
                } else if (post.quotedCollection != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    QuotedCollectionCard(
                        collection = post.quotedCollection,
                        onClick =
                            if (onCollectionClick != null &&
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
                    val fullTimestamp =
                        remember(post.createdAtIso) {
                            formatFullDateTime(post.createdAtIso)
                        }
                    val metadataParts =
                        buildList {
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
                            tint =
                                if (post.viewerRepostUri != null) {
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
                        icon =
                            if (post.viewerLikeUri != null) {
                                Icons.Default.Favorite
                            } else {
                                Icons.Default.FavoriteBorder
                            },
                        contentDescription = stringResource(R.string.cd_like),
                        count = post.likeCount,
                        tint =
                            if (post.viewerLikeUri != null) {
                                Color(0xFFF91880)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        onClick = onLikeClick,
                    )
                    var showMoreMenu by remember { mutableStateOf(false) }
                    var showSelectCopyDialog by remember { mutableStateOf(false) }
                    var showInspectorDialog by remember { mutableStateOf(false) }
                    if (showInspectorDialog) {
                        val context = LocalContext.current
                        AlertDialog(
                            onDismissRequest = { showInspectorDialog = false },
                            title = { Text(stringResource(R.string.post_menu_inspect)) },
                            text = {
                                SelectionContainer {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("AT-URI:\n${post.uri}", style = MaterialTheme.typography.bodySmall)
                                        Text("CID:\n${post.cid}", style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            "Author DID:\n${post.authorDid}",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        if (!post.via.isNullOrBlank()) {
                                            Text("Via: ${post.via}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        if (post.createdAtIso.isNotBlank()) {
                                            Text(
                                                "Created: ${post.createdAtIso}",
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        context
                                            .getSystemService(android.content.ClipboardManager::class.java)
                                            ?.setPrimaryClip(android.content.ClipData.newPlainText("uri", post.uri))
                                        showInspectorDialog = false
                                    },
                                ) {
                                    Text(stringResource(R.string.post_inspector_copy_uri))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showInspectorDialog = false }) {
                                    Text(stringResource(R.string.cd_close))
                                }
                            },
                        )
                    }
                    if (showSelectCopyDialog) {
                        AlertDialog(
                            onDismissRequest = { showSelectCopyDialog = false },
                            title = { Text(stringResource(R.string.post_menu_select_copy)) },
                            text = {
                                SelectionContainer {
                                    Text(
                                        text = post.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showSelectCopyDialog = false }) {
                                    Text(stringResource(R.string.cd_close))
                                }
                            },
                        )
                    }
                    val context = LocalContext.current
                    val extraActions = LocalPostExtraActions.current
                    val isBookmarked = post.uri in extraActions.bookmarkedUris
                    Box {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier =
                                Modifier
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
                                        val clipboard =
                                            context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("post", post.text))
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.post_menu_select_copy)) },
                                    onClick = {
                                        showMoreMenu = false
                                        showSelectCopyDialog = true
                                    },
                                )
                            }
                            if (showPostInspector) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.post_menu_inspect)) },
                                    onClick = {
                                        showMoreMenu = false
                                        showInspectorDialog = true
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.post_menu_share)) },
                                onClick = {
                                    showMoreMenu = false
                                    val rkey = post.uri.substringAfterLast('/')
                                    val shareUrl = "https://bsky.app/profile/${post.authorHandle}/post/$rkey"
                                    val sendIntent =
                                        Intent(Intent.ACTION_SEND).apply {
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
                                val isPinnedPost =
                                    post.isPinned ||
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
                            if (isOwnPost &&
                                extraActions.onEditPost != null &&
                                PostEditRules.canEditPost(
                                    isOwnPost = true,
                                    editedAt = post.editedAt,
                                    indexedAt = post.indexedAtIso,
                                    createdAt = post.createdAtIso,
                                )
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_edit)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        extraActions.onEditPost.invoke(post)
                                    },
                                )
                            }
                            if (!post.editedAt.isNullOrBlank() && extraActions.onOpenEditHistory != null) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.post_edit_history)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.History,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        extraActions.onOpenEditHistory.invoke(post)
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
        modifier =
            Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                .clip(RoundedCornerShape(20.dp))
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    onClick = onClick,
                ).padding(horizontal = 8.dp),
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
