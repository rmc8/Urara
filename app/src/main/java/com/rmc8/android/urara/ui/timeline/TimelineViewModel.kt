package com.rmc8.android.urara.ui.timeline

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.LocalMuteStore
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.local.TimelineCacheStore
import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.model.AuthorProfile
import com.rmc8.android.urara.data.remote.model.Facet
import com.rmc8.android.urara.data.remote.model.FeedViewPost
import com.rmc8.android.urara.data.remote.model.GeneratorView
import com.rmc8.android.urara.data.remote.model.LinkAssociatedRef
import com.rmc8.android.urara.data.remote.model.LinkPreview
import com.rmc8.android.urara.data.remote.model.PostView
import com.rmc8.android.urara.data.remote.model.ReplyRef
import com.rmc8.android.urara.data.remote.model.ReplyRestriction
import com.rmc8.android.urara.data.remote.model.StrongRef
import com.rmc8.android.urara.data.remote.model.TimelineResponse
import com.rmc8.android.urara.ui.util.CustomLinkSpan
import com.rmc8.android.urara.ui.util.ImageAttachmentProcessor
import com.rmc8.android.urara.ui.util.MuteFilter
import com.rmc8.android.urara.ui.util.PostActions
import com.rmc8.android.urara.ui.util.RichTextFacetBuilder
import com.rmc8.android.urara.ui.util.UiText
import com.rmc8.android.urara.ui.util.replacePost
import com.rmc8.android.urara.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URI
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

data class PostImageUiModel(
    val thumbUrl: String,
    val fullsizeUrl: String,
    val alt: String,
)

enum class StandardSiteKind {
    DOCUMENT,
    PUBLICATION,
}

data class ExternalLinkUiModel(
    val uri: String,
    val title: String,
    val description: String,
    val thumbUrl: String?,
    val domain: String,
    val standardSiteKind: StandardSiteKind? = null,
    val standardSiteSubjectUri: String? = null,
    val standardSiteLikeUri: String? = null,
    val standardSiteLikeCount: Int = 0,
)

data class QuotedPostUiModel(
    val uri: String,
    val cid: String? = null,
    val authorDisplayName: String,
    val authorHandle: String,
    val authorAvatarUrl: String?,
    val text: String,
    val editedAt: String? = null,
    val images: List<PostImageUiModel> = emptyList(),
)

enum class QuotedCollectionType {
    FEED,
    LIST,
    STARTER_PACK,
}

data class QuotedCollectionUiModel(
    val uri: String = "",
    val title: String,
    val subtitle: String? = null,
    val description: String? = null,
    val avatarUrl: String? = null,
    val type: QuotedCollectionType = QuotedCollectionType.FEED,
)

enum class QuotedUnavailableReason {
    NOT_FOUND,
    BLOCKED,
    DETACHED,
}

data class PostUiModel(
    val uri: String,
    val cid: String,
    val authorDid: String = "",
    val authorDisplayName: String,
    val authorHandle: String,
    val authorAvatarUrl: String?,
    val text: String,
    val facets: List<Facet>,
    val images: List<PostImageUiModel>,
    val hasVideo: Boolean = false,
    val videoThumbUrl: String? = null,
    val videoPlaylistUrl: String? = null,
    val videoAspectRatio: Float? = null,
    val externalLink: ExternalLinkUiModel? = null,
    val quotedPost: QuotedPostUiModel? = null,
    val quotedUnavailableReason: QuotedUnavailableReason? = null,
    val quotedCollection: QuotedCollectionUiModel? = null,
    val relativeTime: UiText,
    val createdAtIso: String = "",
    val indexedAtIso: String = "",
    val editedAt: String? = null,
    val langs: List<String> = emptyList(),
    val quotedRecordCid: String? = null,
    val via: String? = null,
    val repostedBy: String?,
    val isPinned: Boolean = false,
    val replyRootRef: StrongRef? = null,
    val replyParentAuthorDid: String? = null,
    val replyToHandle: String? = null,
    val replyCount: Int,
    val repostCount: Int,
    val likeCount: Int,
    val quoteCount: Int = 0,
    val viewerLikeUri: String?,
    val viewerRepostUri: String?,
) {
    val contentType: String
        get() =
            when {
                images.isNotEmpty() && quotedPost != null -> "images_quote"
                images.isNotEmpty() -> "images"
                externalLink != null -> "external"
                quotedPost != null -> "quote"
                else -> "text"
            }
}

@Immutable
data class AttachedImageDraft(
    val uri: Uri,
    val alt: String = "",
)

data class ThreadPostSubmitItem(
    val text: String,
    val images: List<AttachedImageDraft> = emptyList(),
)

data class LinkCardDraft(
    val uri: String,
    val title: String = "",
    val description: String = "",
    val thumbUrl: String? = null,
    val isLoading: Boolean = false,
    val associatedRefs: List<LinkAssociatedRef> = emptyList(),
)

enum class TimelineQuickFilter {
    MEDIA_ONLY,
    HIDE_REPOSTS,
    HIDE_REPLIES,
    JAPANESE_ONLY,
}

private val JAPANESE_CHAR_REGEX = Regex("[\\u3040-\\u309F\\u30A0-\\u30FF\\u4E00-\\u9FFF]")

internal fun shouldShowFollowingTimelinePost(
    post: PostUiModel,
    viewerDid: String,
    isFollowingParent: (String) -> Boolean?,
): Boolean {
    val parentDid = post.replyParentAuthorDid ?: return true
    if (parentDid == viewerDid || parentDid == post.authorDid) return true
    return isFollowingParent(parentDid) != false
}

data class TimelineUiState(
    val posts: List<PostUiModel> = emptyList(),
    val feeds: List<GeneratorView> = emptyList(),
    val selectedFeedUri: String? = null,
    val currentUserDid: String? = null,
    val currentUserHandle: String? = null,
    val currentUserDisplayName: String? = null,
    val currentUserAvatarUrl: String? = null,
    val savedAccounts: List<UserSession> = emptyList(),
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isPosting: Boolean = false,
    val quotingPost: PostUiModel? = null,
    val composePrefillText: String? = null,
    val mentionSuggestions: List<AuthorProfile> = emptyList(),
    val cursor: String? = null,
    val activeFilters: Set<TimelineQuickFilter> = emptySet(),
    val muteFilter: MuteFilter = MuteFilter(),
    val errorMessage: UiText? = null,
) {
    val visiblePosts: List<PostUiModel>
        get() {
            val base =
                if (muteFilter.isEmpty) {
                    posts
                } else {
                    posts.filterNot { muteFilter.matches(it.text) }
                }
            return if (activeFilters.isEmpty()) {
                base
            } else {
                base.filter { post ->
                    (
                        !activeFilters.contains(TimelineQuickFilter.MEDIA_ONLY) ||
                            post.images.isNotEmpty() || post.hasVideo
                    ) &&
                        (
                            !activeFilters.contains(TimelineQuickFilter.HIDE_REPOSTS) ||
                                post.repostedBy == null
                        ) &&
                        (
                            !activeFilters.contains(TimelineQuickFilter.HIDE_REPLIES) ||
                                post.replyRootRef == null
                        ) &&
                        (
                            !activeFilters.contains(TimelineQuickFilter.JAPANESE_ONLY) ||
                                JAPANESE_CHAR_REGEX.containsMatchIn(post.text)
                        )
                }
            }
        }
}

@HiltViewModel
class TimelineViewModel
    @Inject
    constructor(
        private val atProtoClient: AtProtoClient,
        private val sessionStore: SessionStore,
        private val timelineCacheStore: TimelineCacheStore,
        private val localMuteStore: LocalMuteStore? = null,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(TimelineUiState())
        val uiState: StateFlow<TimelineUiState> = _uiState.asStateFlow()

        private data class FeedCacheEntry(
            val posts: List<PostUiModel>,
            val cursor: String?,
        )

        private val feedCache = mutableMapOf<String, FeedCacheEntry>()
        private val followingStatusCache = mutableMapOf<String, Boolean>()
        private val replyParentHandleCache = mutableMapOf<String, String>()
        private var mentionSearchJob: Job? = null

        companion object {
            private const val FOLLOWING_FEED_KEY = "__following__"
        }

        init {
            if (localMuteStore != null) {
                viewModelScope.launch {
                    localMuteStore.rulesFlow.collect { rules ->
                        _uiState.update { it.copy(muteFilter = it.muteFilter.copy(localRules = rules)) }
                    }
                }
            }
            viewModelScope.launch {
                loadServerMutedWords()
            }
            viewModelScope.launch {
                sessionStore.accountsFlow.collect { accounts ->
                    _uiState.update { it.copy(savedAccounts = accounts) }
                }
            }
            viewModelScope.launch {
                sessionStore.sessionFlow
                    .distinctUntilChangedBy { it?.did }
                    .collect { session ->
                        feedCache.clear()
                        followingStatusCache.clear()
                        replyParentHandleCache.clear()
                        _uiState.update {
                            it.copy(
                                currentUserDid = session?.did,
                                currentUserHandle = session?.handle,
                                currentUserDisplayName = session?.displayName,
                                currentUserAvatarUrl = session?.avatarUrl,
                                posts = emptyList(),
                                feeds = emptyList(),
                                selectedFeedUri = null,
                                cursor = null,
                                quotingPost = null,
                                errorMessage = null,
                            )
                        }
                        if (session != null) {
                            loadInitial()
                            loadSavedFeeds()
                            loadServerMutedWords()
                            runCatching { atProtoClient.getProfile(session.did) }
                                .onSuccess { profile ->
                                    sessionStore.updateAccountProfile(
                                        did = profile.did,
                                        displayName = profile.displayName,
                                        avatarUrl = profile.avatar,
                                    )
                                    _uiState.update {
                                        it.copy(
                                            currentUserHandle = profile.handle,
                                            currentUserDisplayName = profile.displayName?.takeIf { name -> name.isNotBlank() },
                                            currentUserAvatarUrl = profile.avatar,
                                        )
                                    }
                                }
                        }
                    }
            }
        }

        fun loadInitial() {
            val targetFeedUri = _uiState.value.selectedFeedUri
            val key = targetFeedUri ?: FOLLOWING_FEED_KEY
            viewModelScope.launch {
                val did = _uiState.value.currentUserDid
                val cachedResponse =
                    if (did != null) {
                        runCatching { timelineCacheStore.getCachedTimeline(did, key) }.getOrNull()
                    } else {
                        null
                    }
                if (cachedResponse != null && cachedResponse.feed.isNotEmpty() && _uiState.value.posts.isEmpty()) {
                    val cachedPosts = cachedResponse.feed.map { it.toUiModel() }.distinctBy { it.uri }
                    feedCache[key] = FeedCacheEntry(posts = cachedPosts, cursor = cachedResponse.cursor)
                    _uiState.update { current ->
                        if (current.selectedFeedUri == targetFeedUri) {
                            current.copy(
                                posts = cachedPosts,
                                cursor = cachedResponse.cursor,
                                isInitialLoading = false,
                                errorMessage = null,
                            )
                        } else {
                            current
                        }
                    }
                } else {
                    _uiState.update { it.copy(isInitialLoading = true, errorMessage = null) }
                }
                fetchTimeline(cursor = null, append = false, targetFeedUri = targetFeedUri)
            }
        }

        fun selectFeed(feedUri: String?) {
            if (_uiState.value.selectedFeedUri == feedUri) return
            val key = feedUri ?: FOLLOWING_FEED_KEY
            val cached = feedCache[key]
            if (cached != null) {
                _uiState.update {
                    it.copy(
                        selectedFeedUri = feedUri,
                        posts = cached.posts,
                        cursor = cached.cursor,
                        isInitialLoading = false,
                        isLoadingMore = false,
                        errorMessage = null,
                    )
                }
                return
            }
            _uiState.update {
                it.copy(
                    selectedFeedUri = feedUri,
                    posts = emptyList(),
                    cursor = null,
                    isInitialLoading = true,
                    isLoadingMore = false,
                    errorMessage = null,
                )
            }
            viewModelScope.launch {
                fetchTimeline(cursor = null, append = false, targetFeedUri = feedUri)
            }
        }

        fun toggleQuickFilter(filter: TimelineQuickFilter) {
            _uiState.update { state ->
                val updated =
                    if (filter in state.activeFilters) {
                        state.activeFilters - filter
                    } else {
                        state.activeFilters + filter
                    }
                state.copy(activeFilters = updated)
            }
        }

        fun clearQuickFilters() {
            _uiState.update { it.copy(activeFilters = emptySet()) }
        }

        fun muteTag(tag: String) {
            val normalized = if (tag.startsWith("#")) tag else "#$tag"
            localMuteStore?.addRule(normalized, isRegex = false)
        }

        fun refresh() {
            if (_uiState.value.isRefreshing) return
            val targetFeedUri = _uiState.value.selectedFeedUri
            viewModelScope.launch {
                _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
                followingStatusCache.clear()
                replyParentHandleCache.clear()
                fetchTimeline(cursor = null, append = false, targetFeedUri = targetFeedUri)
                loadSavedFeeds()
                loadServerMutedWords()
            }
        }

        fun getCachedPosts(feedUri: String?): List<PostUiModel>? = feedCache[feedUri ?: FOLLOWING_FEED_KEY]?.posts

        fun refreshSavedFeeds() {
            loadSavedFeeds()
        }

        private suspend fun loadServerMutedWords() {
            runCatching { atProtoClient.getMutedWords() }
                .onSuccess { words ->
                    val active = MuteFilter.activeServerWords(words)
                    _uiState.update { it.copy(muteFilter = it.muteFilter.copy(serverWords = active)) }
                }
        }

        private fun loadSavedFeeds() {
            viewModelScope.launch {
                runCatching {
                    val uris = atProtoClient.getSavedFeedUris(pinnedOnly = true)
                    atProtoClient.getFeedGenerators(uris)
                }.onSuccess { generators ->
                    _uiState.update { state ->
                        val validSelected =
                            state.selectedFeedUri?.takeIf { selected ->
                                generators.any { it.uri == selected }
                            }
                        state.copy(
                            feeds = generators,
                            selectedFeedUri = validSelected,
                        )
                    }
                }
            }
        }

        fun loadMore() {
            val state = _uiState.value
            val nextCursor = state.cursor ?: return
            if (state.isLoadingMore || state.isRefreshing || state.isInitialLoading) return

            viewModelScope.launch {
                _uiState.update { it.copy(isLoadingMore = true) }
                fetchTimeline(cursor = nextCursor, append = true, targetFeedUri = state.selectedFeedUri)
            }
        }

        private suspend fun fetchTimeline(
            cursor: String?,
            append: Boolean,
            targetFeedUri: String? = _uiState.value.selectedFeedUri,
        ) {
            val key = targetFeedUri ?: FOLLOWING_FEED_KEY
            runCatching {
                if (targetFeedUri == null) {
                    atProtoClient.getTimeline(cursor = cursor)
                } else {
                    atProtoClient.getFeed(feedUri = targetFeedUri, cursor = cursor)
                }
            }.onSuccess { response ->
                val mapped: List<PostUiModel>
                val responseForCache: TimelineResponse
                if (targetFeedUri == null) {
                    val filtered = filterFollowingTimeline(response)
                    mapped = filtered.second
                    responseForCache = response.copy(feed = filtered.first)
                } else {
                    mapped = response.feed.map { it.toUiModel() }
                    responseForCache = response
                }
                val existingPosts = feedCache[key]?.posts.orEmpty()
                val merged =
                    if (append) {
                        (existingPosts + mapped).distinctBy { it.uri }
                    } else {
                        mapped.distinctBy { it.uri }
                    }
                feedCache[key] = FeedCacheEntry(posts = merged, cursor = response.cursor)
                if (!append) {
                    val did = _uiState.value.currentUserDid
                    if (did != null) {
                        runCatching { timelineCacheStore.saveTimeline(did, key, responseForCache) }
                    }
                }

                _uiState.update { current ->
                    if (current.selectedFeedUri != targetFeedUri) {
                        current
                    } else {
                        current.copy(
                            posts = merged,
                            cursor = response.cursor,
                            isInitialLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            errorMessage = null,
                        )
                    }
                }
            }.onFailure { error ->
                _uiState.update { current ->
                    if (current.selectedFeedUri != targetFeedUri) {
                        current
                    } else {
                        current.copy(
                            isInitialLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            errorMessage = error.toUiText(R.string.error_timeline_load),
                        )
                    }
                }
            }
        }

        private suspend fun filterFollowingTimeline(response: TimelineResponse): Pair<List<FeedViewPost>, List<PostUiModel>> {
            val mapped = response.feed.map { it.toUiModel() }
            val viewerDid = _uiState.value.currentUserDid ?: return response.feed to mapped
            val unresolvedParentDids =
                mapped
                    .mapNotNull { post ->
                        post.replyParentAuthorDid?.takeIf { did ->
                            did != viewerDid &&
                                did != post.authorDid &&
                                did !in followingStatusCache
                        }
                    }.distinct()
            if (unresolvedParentDids.isNotEmpty()) {
                val profiles =
                    coroutineScope {
                        unresolvedParentDids
                            .map { did ->
                                async {
                                    did to runCatching { atProtoClient.getProfile(did) }.getOrNull()
                                }
                            }.awaitAll()
                    }
                profiles.forEach { (did, profile) ->
                    if (profile != null) {
                        followingStatusCache[did] = profile.viewer?.following != null
                        profile.handle
                            .takeIf { it.isNotBlank() }
                            ?.let { replyParentHandleCache[did] = it }
                    }
                }
            }
            val keptIndices =
                mapped.indices.filter { index ->
                    shouldShowFollowingTimelinePost(
                        post = mapped[index],
                        viewerDid = viewerDid,
                        isFollowingParent = { followingStatusCache[it] },
                    )
                }
            val visibleFeed = keptIndices.map { response.feed[it] }
            val visiblePosts =
                keptIndices.map { index ->
                    val post = mapped[index]
                    val parentDid = post.replyParentAuthorDid
                    if (parentDid == null) {
                        post
                    } else {
                        val handle =
                            when (parentDid) {
                                viewerDid -> _uiState.value.currentUserHandle
                                post.authorDid -> post.authorHandle
                                else -> replyParentHandleCache[parentDid]
                            }
                        post.copy(replyToHandle = handle)
                    }
                }
            return visibleFeed to visiblePosts
        }

        fun toggleLike(post: PostUiModel) {
            PostActions.toggleLike(post, atProtoClient, viewModelScope, ::updatePost)
        }

        fun toggleRepost(post: PostUiModel) {
            PostActions.toggleRepost(post, atProtoClient, viewModelScope, ::updatePost)
        }

        suspend fun fetchLinkPreview(url: String): LinkPreview? = atProtoClient.fetchLinkPreview(url)

        fun setQuoteTarget(post: PostUiModel?) {
            _uiState.update { it.copy(quotingPost = post) }
        }

        fun createPost(
            text: String,
            customLinks: List<CustomLinkSpan> = emptyList(),
            images: List<AttachedImageDraft> = emptyList(),
            videoUri: Uri? = null,
            linkCard: LinkCardDraft? = null,
            langs: List<String> = emptyList(),
            replyRestriction: ReplyRestriction = ReplyRestriction.EVERYONE,
            disableQuotes: Boolean = false,
            extraPosts: List<ThreadPostSubmitItem> = emptyList(),
            accountDid: String? = null,
            context: Context? = null,
            onSuccess: () -> Unit,
        ) {
            val trimmed = text.trim()
            val leadingTrim = text.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
            val adjustedLinks =
                customLinks.mapNotNull { span ->
                    val start = (span.startChar - leadingTrim).coerceAtLeast(0)
                    val end = (span.endChar - leadingTrim).coerceAtMost(trimmed.length)
                    if (start < end) span.copy(startChar = start, endChar = end) else null
                }
            val normalizedLinkUri =
                linkCard?.uri?.trim()?.takeIf {
                    it.startsWith("http://") || it.startsWith("https://")
                }
            val quoteTarget = _uiState.value.quotingPost
            if (trimmed.isEmpty() && images.isEmpty() && videoUri == null && normalizedLinkUri == null && quoteTarget == null) return

            viewModelScope.launch {
                _uiState.update { it.copy(isPosting = true, errorMessage = null) }
                runCatching {
                    val facets =
                        RichTextFacetBuilder.buildFacets(trimmed, adjustedLinks) { handle ->
                            atProtoClient.resolveHandle(handle, accountDid = accountDid)
                        }
                    val mediaEmbed =
                        when {
                            videoUri != null && context != null -> {
                                buildVideoEmbed(context, videoUri, accountDid)
                            }

                            images.isNotEmpty() && context != null -> {
                                buildImagesEmbed(context, images, accountDid)
                            }

                            normalizedLinkUri != null -> {
                                buildExternalEmbed(
                                    uri = normalizedLinkUri,
                                    title = linkCard.title.trim().ifEmpty { normalizedLinkUri },
                                    description = linkCard.description.trim(),
                                    thumbUrl = linkCard.thumbUrl,
                                    associatedRefs = linkCard.associatedRefs,
                                    accountDid = accountDid,
                                )
                            }

                            else -> {
                                null
                            }
                        }
                    val embed =
                        when {
                            quoteTarget != null && mediaEmbed != null -> {
                                buildJsonObject {
                                    put($$"$type", JsonPrimitive("app.bsky.embed.recordWithMedia"))
                                    put("record", buildQuoteRecordRef(quoteTarget))
                                    put("media", mediaEmbed)
                                }
                            }

                            quoteTarget != null -> {
                                buildQuoteRecordRef(quoteTarget)
                            }

                            else -> {
                                mediaEmbed
                            }
                        }
                    val created =
                        atProtoClient.createPost(
                            text = trimmed,
                            facets = facets,
                            embed = embed,
                            langs = langs,
                            accountDid = accountDid,
                        )
                    if (replyRestriction != ReplyRestriction.EVERYONE) {
                        atProtoClient.createThreadgate(
                            postUri = created.uri,
                            restriction = replyRestriction,
                            accountDid = accountDid,
                        )
                    }
                    if (disableQuotes) {
                        atProtoClient.createPostgateDisableQuotes(
                            postUri = created.uri,
                            accountDid = accountDid,
                        )
                    }
                    if (extraPosts.isNotEmpty()) {
                        val rootRef = StrongRef(uri = created.uri, cid = created.cid)
                        var parentRef = rootRef
                        extraPosts.forEach { extra ->
                            val extraText = extra.text.trim()
                            val extraFacets =
                                RichTextFacetBuilder.buildFacets(extraText, emptyList()) { handle ->
                                    atProtoClient.resolveHandle(handle, accountDid = accountDid)
                                }
                            val extraEmbed =
                                if (extra.images.isNotEmpty() && context != null) {
                                    buildImagesEmbed(context, extra.images, accountDid)
                                } else {
                                    null
                                }
                            val nextCreated =
                                atProtoClient.createPost(
                                    text = extraText,
                                    facets = extraFacets,
                                    reply = ReplyRef(root = rootRef, parent = parentRef),
                                    embed = extraEmbed,
                                    langs = langs,
                                    accountDid = accountDid,
                                )
                            parentRef = StrongRef(uri = nextCreated.uri, cid = nextCreated.cid)
                        }
                    }
                }.onSuccess {
                    _uiState.update { it.copy(isPosting = false, quotingPost = null) }
                    onSuccess()
                    if (accountDid == null || accountDid == _uiState.value.currentUserDid) {
                        refresh()
                    }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isPosting = false,
                            errorMessage = error.toUiText(R.string.error_post_create),
                        )
                    }
                }
            }
        }

        private suspend fun buildVideoEmbed(
            context: Context,
            videoUri: Uri,
            accountDid: String? = null,
        ): JsonObject {
            val mimeType = context.contentResolver.getType(videoUri) ?: "video/mp4"
            val bytes =
                context.contentResolver.openInputStream(videoUri)?.use { it.readBytes() }
                    ?: error("Failed to read video file")
            if (bytes.size > 50 * 1024 * 1024) {
                error("Video exceeds 50MB limit")
            }
            val blob =
                atProtoClient.uploadVideo(
                    bytes = bytes,
                    mimeType = mimeType,
                    accountDid = accountDid,
                )
            return buildJsonObject {
                put($$"$type", JsonPrimitive("app.bsky.embed.video"))
                put("video", blob)
            }
        }

        private suspend fun buildImagesEmbed(
            context: Context,
            images: List<AttachedImageDraft>,
            accountDid: String? = null,
        ): JsonObject {
            val uploadedImages =
                images.take(4).map { draft ->
                    val processed =
                        ImageAttachmentProcessor.process(context, draft.uri)
                            ?: error("Failed to process image attachment")
                    val blob = atProtoClient.uploadBlob(processed.bytes, processed.mimeType, accountDid = accountDid)
                    buildJsonObject {
                        put("alt", JsonPrimitive(draft.alt.trim()))
                        put("image", blob)
                        put(
                            "aspectRatio",
                            buildJsonObject {
                                put("width", JsonPrimitive(processed.width))
                                put("height", JsonPrimitive(processed.height))
                            },
                        )
                    }
                }
            return buildJsonObject {
                put($$"$type", JsonPrimitive("app.bsky.embed.images"))
                put("images", buildJsonArray { uploadedImages.forEach { add(it) } })
            }
        }

        private suspend fun buildExternalEmbed(
            uri: String,
            title: String,
            description: String,
            thumbUrl: String?,
            associatedRefs: List<LinkAssociatedRef> = emptyList(),
            accountDid: String? = null,
        ): JsonObject {
            val thumbBlob =
                thumbUrl?.let { url ->
                    atProtoClient.downloadBytes(url)?.let { (bytes, mimeType) ->
                        runCatching { atProtoClient.uploadBlob(bytes, mimeType, accountDid = accountDid) }.getOrNull()
                    }
                }
            return buildJsonObject {
                put($$"$type", JsonPrimitive("app.bsky.embed.external"))
                put(
                    "external",
                    buildJsonObject {
                        put("uri", JsonPrimitive(uri))
                        put("title", JsonPrimitive(title))
                        put("description", JsonPrimitive(description))
                        if (thumbBlob != null) {
                            put("thumb", thumbBlob)
                        }
                        if (associatedRefs.isNotEmpty()) {
                            put(
                                "associatedRefs",
                                buildJsonArray {
                                    associatedRefs.forEach { ref ->
                                        add(
                                            buildJsonObject {
                                                put($$"$type", JsonPrimitive("com.atproto.repo.strongRef"))
                                                put("uri", JsonPrimitive(ref.uri))
                                                put("cid", JsonPrimitive(ref.cid))
                                            },
                                        )
                                    }
                                },
                            )
                        }
                    },
                )
            }
        }

        fun deletePost(postUri: String) {
            PostActions.deletePost(
                postUri = postUri,
                client = atProtoClient,
                scope = viewModelScope,
                onSuccess = {
                    feedCache.keys.toList().forEach { key ->
                        val entry = feedCache[key] ?: return@forEach
                        feedCache[key] = entry.copy(posts = entry.posts.filterNot { it.uri == postUri })
                    }
                    _uiState.update { state ->
                        state.copy(posts = state.posts.filterNot { it.uri == postUri })
                    }
                },
                onError = { error ->
                    _uiState.update { it.copy(errorMessage = error.toUiText(R.string.error_post_delete)) }
                },
            )
        }

        fun muteAuthor(actorDid: String) {
            viewModelScope.launch {
                runCatching { atProtoClient.muteActor(actorDid) }
                    .onSuccess {
                        feedCache.keys.toList().forEach { key ->
                            val entry = feedCache[key] ?: return@forEach
                            feedCache[key] = entry.copy(posts = entry.posts.filterNot { it.authorDid == actorDid })
                        }
                        _uiState.update { state ->
                            state.copy(posts = state.posts.filterNot { it.authorDid == actorDid })
                        }
                    }
            }
        }

        fun blockAuthor(actorDid: String) {
            viewModelScope.launch {
                runCatching { atProtoClient.blockActor(actorDid) }
                    .onSuccess {
                        feedCache.keys.toList().forEach { key ->
                            val entry = feedCache[key] ?: return@forEach
                            feedCache[key] = entry.copy(posts = entry.posts.filterNot { it.authorDid == actorDid })
                        }
                        _uiState.update { state ->
                            state.copy(posts = state.posts.filterNot { it.authorDid == actorDid })
                        }
                    }
            }
        }

        fun clearError() {
            _uiState.update { it.copy(errorMessage = null) }
        }

        fun logout() {
            viewModelScope.launch {
                sessionStore.clear()
            }
        }

        fun updateMentionQuery(query: String?) {
            mentionSearchJob?.cancel()
            val trimmed = query?.trim().orEmpty()
            if (trimmed.isEmpty()) {
                _uiState.update { it.copy(mentionSuggestions = emptyList()) }
                return
            }
            mentionSearchJob =
                viewModelScope.launch {
                    delay(180)
                    runCatching { atProtoClient.searchActorsTypeahead(query = trimmed, limit = 8) }
                        .onSuccess { res ->
                            _uiState.update { it.copy(mentionSuggestions = res.actors) }
                        }.onFailure {
                            _uiState.update { it.copy(mentionSuggestions = emptyList()) }
                        }
                }
        }

        fun clearMentionSuggestions() {
            mentionSearchJob?.cancel()
            _uiState.update { it.copy(mentionSuggestions = emptyList()) }
        }

        fun setComposePrefillText(text: String?) {
            _uiState.update { it.copy(composePrefillText = text) }
        }

        private fun buildQuoteRecordRef(target: PostUiModel): JsonObject =
            buildJsonObject {
                put($$"$type", JsonPrimitive("app.bsky.embed.record"))
                put(
                    "record",
                    buildJsonObject {
                        put("uri", JsonPrimitive(target.uri))
                        put("cid", JsonPrimitive(target.cid))
                    },
                )
            }

        private fun updatePost(
            uri: String,
            transform: (PostUiModel) -> PostUiModel,
        ) {
            feedCache.keys.toList().forEach { key ->
                val entry = feedCache[key] ?: return@forEach
                feedCache[key] = entry.copy(posts = entry.posts.replacePost(uri, transform))
            }
            _uiState.update { state ->
                state.copy(posts = state.posts.replacePost(uri, transform))
            }
        }
    }
