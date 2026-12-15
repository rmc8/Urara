package com.rmc8.android.urara.ui.timeline

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.local.TimelineCacheStore
import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.model.AuthorProfile
import com.rmc8.android.urara.data.remote.model.Facet
import com.rmc8.android.urara.data.remote.model.FeedViewPost
import com.rmc8.android.urara.data.remote.model.GeneratorView
import com.rmc8.android.urara.data.remote.model.LinkPreview
import com.rmc8.android.urara.data.remote.model.PostView
import com.rmc8.android.urara.data.remote.model.ReplyRef
import com.rmc8.android.urara.data.remote.model.ReplyRestriction
import com.rmc8.android.urara.data.remote.model.StrongRef
import com.rmc8.android.urara.ui.util.CustomLinkSpan
import com.rmc8.android.urara.ui.util.ImageAttachmentProcessor
import com.rmc8.android.urara.ui.util.RichTextFacetBuilder
import com.rmc8.android.urara.ui.util.UiText
import com.rmc8.android.urara.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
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
)

data class QuotedPostUiModel(
    val uri: String,
    val authorDisplayName: String,
    val authorHandle: String,
    val authorAvatarUrl: String?,
    val text: String,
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
    val via: String? = null,
    val repostedBy: String?,
    val isPinned: Boolean = false,
    val replyRootRef: StrongRef? = null,
    val replyCount: Int,
    val repostCount: Int,
    val likeCount: Int,
    val quoteCount: Int = 0,
    val viewerLikeUri: String?,
    val viewerRepostUri: String?,
) {
    val contentType: String
        get() = when {
            images.isNotEmpty() && quotedPost != null -> "images_quote"
            images.isNotEmpty() -> "images"
            externalLink != null -> "external"
            quotedPost != null -> "quote"
            else -> "text"
        }
}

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
)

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
    val errorMessage: UiText? = null,
)

@HiltViewModel
class TimelineViewModel @Inject constructor(
    private val atProtoClient: AtProtoClient,
    private val sessionStore: SessionStore,
    private val timelineCacheStore: TimelineCacheStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TimelineUiState())
    val uiState: StateFlow<TimelineUiState> = _uiState.asStateFlow()

    private data class FeedCacheEntry(
        val posts: List<PostUiModel>,
        val cursor: String?,
    )

    private val feedCache = mutableMapOf<String, FeedCacheEntry>()
    private var mentionSearchJob: Job? = null

    companion object {
        private const val FOLLOWING_FEED_KEY = "__following__"
    }

    init {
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
            val cachedResponse = if (did != null) {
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

    fun refresh() {
        if (_uiState.value.isRefreshing) return
        val targetFeedUri = _uiState.value.selectedFeedUri
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
            fetchTimeline(cursor = null, append = false, targetFeedUri = targetFeedUri)
            loadSavedFeeds()
        }
    }

    fun getCachedPosts(feedUri: String?): List<PostUiModel>? =
        feedCache[feedUri ?: FOLLOWING_FEED_KEY]?.posts

    fun refreshSavedFeeds() {
        loadSavedFeeds()
    }

    private fun loadSavedFeeds() {
        viewModelScope.launch {
            runCatching {
                val uris = atProtoClient.getSavedFeedUris(pinnedOnly = true)
                atProtoClient.getFeedGenerators(uris)
            }.onSuccess { generators ->
                _uiState.update { state ->
                    val validSelected = state.selectedFeedUri?.takeIf { selected ->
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
            val mapped = response.feed.map { it.toUiModel() }
            val existingPosts = feedCache[key]?.posts.orEmpty()
            val merged = if (append) {
                (existingPosts + mapped).distinctBy { it.uri }
            } else {
                mapped.distinctBy { it.uri }
            }
            feedCache[key] = FeedCacheEntry(posts = merged, cursor = response.cursor)
            if (!append) {
                val did = _uiState.value.currentUserDid
                if (did != null) {
                    runCatching { timelineCacheStore.saveTimeline(did, key, response) }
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

    fun toggleLike(post: PostUiModel) {
        val currentLikeUri = post.viewerLikeUri
        val isCurrentlyLiked = currentLikeUri != null

        // 楽観的 UI 更新
        updatePost(post.uri) { target ->
            target.copy(
                viewerLikeUri = if (isCurrentlyLiked) null else "pending",
                likeCount = (target.likeCount + if (isCurrentlyLiked) -1 else 1).coerceAtLeast(0),
            )
        }

        viewModelScope.launch {
            runCatching {
                if (isCurrentlyLiked) {
                    atProtoClient.unlikePost(currentLikeUri)
                    null
                } else {
                    atProtoClient.likePost(post.uri, post.cid).uri
                }
            }.onSuccess { newLikeUri ->
                updatePost(post.uri) { it.copy(viewerLikeUri = newLikeUri) }
            }.onFailure {
                // 失敗時はロールバック
                updatePost(post.uri) {
                    it.copy(
                        viewerLikeUri = currentLikeUri,
                        likeCount = post.likeCount,
                    )
                }
            }
        }
    }

    fun toggleRepost(post: PostUiModel) {
        val currentRepostUri = post.viewerRepostUri
        val isCurrentlyReposted = currentRepostUri != null

        updatePost(post.uri) { target ->
            target.copy(
                viewerRepostUri = if (isCurrentlyReposted) null else "pending",
                repostCount = (target.repostCount + if (isCurrentlyReposted) -1 else 1).coerceAtLeast(0),
            )
        }

        viewModelScope.launch {
            runCatching {
                if (isCurrentlyReposted) {
                    atProtoClient.unrepost(currentRepostUri)
                    null
                } else {
                    atProtoClient.repost(post.uri, post.cid).uri
                }
            }.onSuccess { newRepostUri ->
                updatePost(post.uri) { it.copy(viewerRepostUri = newRepostUri) }
            }.onFailure {
                updatePost(post.uri) {
                    it.copy(
                        viewerRepostUri = currentRepostUri,
                        repostCount = post.repostCount,
                    )
                }
            }
        }
    }

    suspend fun fetchLinkPreview(url: String): LinkPreview? {
        return atProtoClient.fetchLinkPreview(url)
    }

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
        val adjustedLinks = customLinks.mapNotNull { span ->
            val start = (span.startChar - leadingTrim).coerceAtLeast(0)
            val end = (span.endChar - leadingTrim).coerceAtMost(trimmed.length)
            if (start < end) span.copy(startChar = start, endChar = end) else null
        }
        val normalizedLinkUri = linkCard?.uri?.trim()?.takeIf {
            it.startsWith("http://") || it.startsWith("https://")
        }
        val quoteTarget = _uiState.value.quotingPost
        if (trimmed.isEmpty() && images.isEmpty() && videoUri == null && normalizedLinkUri == null && quoteTarget == null) return

        viewModelScope.launch {
            _uiState.update { it.copy(isPosting = true, errorMessage = null) }
            runCatching {
                val facets = RichTextFacetBuilder.buildFacets(trimmed, adjustedLinks) { handle ->
                    atProtoClient.resolveHandle(handle, accountDid = accountDid)
                }
                val mediaEmbed = when {
                    videoUri != null && context != null -> buildVideoEmbed(context, videoUri, accountDid)
                    images.isNotEmpty() && context != null -> buildImagesEmbed(context, images, accountDid)
                    normalizedLinkUri != null -> buildExternalEmbed(
                        uri = normalizedLinkUri,
                        title = linkCard.title.trim().ifEmpty { normalizedLinkUri },
                        description = linkCard.description.trim(),
                        thumbUrl = linkCard.thumbUrl,
                        accountDid = accountDid,
                    )
                    else -> null
                }
                val embed = when {
                    quoteTarget != null && mediaEmbed != null -> buildJsonObject {
                        put($$"$type", JsonPrimitive("app.bsky.embed.recordWithMedia"))
                        put("record", buildQuoteRecordRef(quoteTarget))
                        put("media", mediaEmbed)
                    }
                    quoteTarget != null -> buildQuoteRecordRef(quoteTarget)
                    else -> mediaEmbed
                }
                val created = atProtoClient.createPost(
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
                        val extraFacets = RichTextFacetBuilder.buildFacets(extraText, emptyList()) { handle ->
                            atProtoClient.resolveHandle(handle, accountDid = accountDid)
                        }
                        val extraEmbed = if (extra.images.isNotEmpty() && context != null) {
                            buildImagesEmbed(context, extra.images, accountDid)
                        } else {
                            null
                        }
                        val nextCreated = atProtoClient.createPost(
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
        val bytes = context.contentResolver.openInputStream(videoUri)?.use { it.readBytes() }
            ?: error("Failed to read video file")
        if (bytes.size > 50 * 1024 * 1024) {
            error("Video exceeds 50MB limit")
        }
        val blob = atProtoClient.uploadVideo(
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
        val uploadedImages = images.take(4).map { draft ->
            val processed = ImageAttachmentProcessor.process(context, draft.uri)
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
        accountDid: String? = null,
    ): JsonObject {
        val thumbBlob = thumbUrl?.let { url ->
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
                },
            )
        }
    }

    fun deletePost(postUri: String) {
        viewModelScope.launch {
            runCatching {
                atProtoClient.deletePost(postUri)
            }.onSuccess {
                feedCache.keys.toList().forEach { key ->
                    val entry = feedCache[key] ?: return@forEach
                    feedCache[key] = entry.copy(posts = entry.posts.filterNot { it.uri == postUri })
                }
                _uiState.update { state ->
                    state.copy(posts = state.posts.filterNot { it.uri == postUri })
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(errorMessage = error.toUiText(R.string.error_post_delete))
                }
            }
        }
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
        mentionSearchJob = viewModelScope.launch {
            delay(180)
            runCatching { atProtoClient.searchActorsTypeahead(query = trimmed, limit = 8) }
                .onSuccess { res ->
                    _uiState.update { it.copy(mentionSuggestions = res.actors) }
                }
                .onFailure {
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

    private fun buildQuoteRecordRef(target: PostUiModel): JsonObject = buildJsonObject {
        put($$"$type", JsonPrimitive("app.bsky.embed.record"))
        put(
            "record",
            buildJsonObject {
                put("uri", JsonPrimitive(target.uri))
                put("cid", JsonPrimitive(target.cid))
            },
        )
    }

    private fun updatePost(uri: String, transform: (PostUiModel) -> PostUiModel) {
        feedCache.keys.toList().forEach { key ->
            val entry = feedCache[key] ?: return@forEach
            feedCache[key] = entry.copy(
                posts = entry.posts.map { post ->
                    if (post.uri == uri) transform(post) else post
                },
            )
        }
        _uiState.update { state ->
            state.copy(
                posts = state.posts.map { post ->
                    if (post.uri == uri) transform(post) else post
                },
            )
        }
    }
}

internal fun FeedViewPost.toUiModel(): PostUiModel {
    val reasonType = reason?.get("\$type")?.jsonPrimitive?.contentOrNull
    val repostedBy = if (reasonType == "app.bsky.feed.defs#reasonRepost") {
        val by = reason["by"]?.jsonObject
        by?.get("displayName")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: by?.get("handle")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
    } else {
        null
    }
    val isPinned = reasonType == "app.bsky.feed.defs#reasonPin"
    return post.toUiModel(repostedBy = repostedBy, isPinned = isPinned)
}

internal fun PostView.toUiModel(
    repostedBy: String? = null,
    isPinned: Boolean = false,
): PostUiModel {
    val videoInfo = extractVideoInfo(embed)
    val quoteInfo = extractQuotedEmbed(embed)
    return PostUiModel(
        uri = uri,
        cid = cid,
        authorDid = author.did,
        authorDisplayName = author.displayName?.takeIf { it.isNotBlank() } ?: author.handle,
        authorHandle = author.handle,
        authorAvatarUrl = author.avatar,
        text = record.text,
        facets = record.facets,
        images = extractImages(embed),
        hasVideo = videoInfo.hasVideo,
        videoThumbUrl = videoInfo.thumbUrl,
        videoPlaylistUrl = videoInfo.playlistUrl,
        videoAspectRatio = videoInfo.aspectRatio,
        externalLink = extractExternalLink(embed),
        quotedPost = quoteInfo.post,
        quotedUnavailableReason = quoteInfo.unavailableReason,
        quotedCollection = quoteInfo.collection,
        relativeTime = formatRelativeTime(record.createdAt.ifBlank { indexedAt }),
        createdAtIso = record.createdAt.ifBlank { indexedAt },
        via = record.via?.trim()?.takeIf { it.isNotBlank() },
        repostedBy = repostedBy,
        isPinned = isPinned,
        replyRootRef = record.reply?.root,
        replyCount = replyCount,
        repostCount = repostCount,
        likeCount = likeCount,
        quoteCount = quoteCount,
        viewerLikeUri = viewer?.like,
        viewerRepostUri = viewer?.repost,
    )
}

private fun extractImages(embed: JsonObject?): List<PostImageUiModel> {
    if (embed == null) return emptyList()
    val type = embed["\$type"]?.jsonPrimitive?.contentOrNull ?: return emptyList()
    val imagesArray = when (type) {
        "app.bsky.embed.images#view" -> embed["images"]?.jsonArray
        "app.bsky.embed.recordWithMedia#view" -> {
            val media = embed["media"]?.jsonObject
            if (media?.get("\$type")?.jsonPrimitive?.contentOrNull == "app.bsky.embed.images#view") {
                media["images"]?.jsonArray
            } else {
                null
            }
        }
        else -> null
    } ?: return emptyList()

    return imagesArray.mapNotNull { element ->
        val obj = element.jsonObject
        val thumb = obj["thumb"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
        val fullsize = obj["fullsize"]?.jsonPrimitive?.contentOrNull ?: thumb
        val alt = obj["alt"]?.jsonPrimitive?.contentOrNull.orEmpty()
        PostImageUiModel(thumbUrl = thumb, fullsizeUrl = fullsize, alt = alt)
    }
}

private data class VideoEmbedInfo(
    val hasVideo: Boolean = false,
    val thumbUrl: String? = null,
    val playlistUrl: String? = null,
    val aspectRatio: Float? = null,
)

private fun extractVideoInfo(embed: JsonObject?): VideoEmbedInfo {
    if (embed == null) return VideoEmbedInfo()
    val type = embed["\$type"]?.jsonPrimitive?.contentOrNull ?: return VideoEmbedInfo()
    val videoObj = when (type) {
        "app.bsky.embed.video#view" -> embed
        "app.bsky.embed.recordWithMedia#view" -> {
            val media = embed["media"]?.jsonObject
            if (media?.get("\$type")?.jsonPrimitive?.contentOrNull == "app.bsky.embed.video#view") {
                media
            } else {
                null
            }
        }
        else -> null
    } ?: return VideoEmbedInfo()
    val thumb = videoObj["thumbnail"]?.jsonPrimitive?.contentOrNull
    val playlist = videoObj["playlist"]?.jsonPrimitive?.contentOrNull
    val ratioObj = videoObj["aspectRatio"]?.jsonObject
    val w = ratioObj?.get("width")?.jsonPrimitive?.contentOrNull?.toFloatOrNull()
    val h = ratioObj?.get("height")?.jsonPrimitive?.contentOrNull?.toFloatOrNull()
    val aspectRatio = if (w != null && h != null && w > 0f && h > 0f) {
        (w / h).coerceIn(0.5f, 2.2f)
    } else {
        null
    }
    return VideoEmbedInfo(
        hasVideo = true,
        thumbUrl = thumb,
        playlistUrl = playlist,
        aspectRatio = aspectRatio,
    )
}

private fun extractExternalLink(embed: JsonObject?): ExternalLinkUiModel? {
    if (embed == null) return null
    val type = embed["\$type"]?.jsonPrimitive?.contentOrNull ?: return null
    val externalObj = when (type) {
        "app.bsky.embed.external#view" -> embed["external"]?.jsonObject
        "app.bsky.embed.recordWithMedia#view" -> {
            val media = embed["media"]?.jsonObject
            if (media?.get("\$type")?.jsonPrimitive?.contentOrNull == "app.bsky.embed.external#view") {
                media["external"]?.jsonObject
            } else {
                null
            }
        }
        else -> null
    } ?: return null

    val uri = externalObj["uri"]?.jsonPrimitive?.contentOrNull
        ?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
        ?: return null
    val title = externalObj["title"]?.jsonPrimitive?.contentOrNull.orEmpty()
    val description = externalObj["description"]?.jsonPrimitive?.contentOrNull.orEmpty()
    val thumbUrl = externalObj["thumb"]?.jsonPrimitive?.contentOrNull
    val domain = runCatching { URI(uri).host?.removePrefix("www.") }.getOrNull().orEmpty().ifBlank { uri }
    val standardSiteKind = extractStandardSiteKind(externalObj["associatedRefs"]?.jsonArray)

    return ExternalLinkUiModel(
        uri = uri,
        title = title.ifBlank { domain },
        description = description,
        thumbUrl = thumbUrl,
        domain = domain,
        standardSiteKind = standardSiteKind,
    )
}

internal fun extractStandardSiteKind(associatedRefs: kotlinx.serialization.json.JsonArray?): StandardSiteKind? {
    if (associatedRefs == null || associatedRefs.isEmpty()) return null
    val collections = associatedRefs.mapNotNull { element ->
        val refUri = runCatching { element.jsonObject["uri"]?.jsonPrimitive?.contentOrNull }.getOrNull()
            ?: return@mapNotNull null
        if (!refUri.startsWith("at://")) return@mapNotNull null
        refUri.removePrefix("at://").split('/').getOrNull(1)
    }
    if (collections.none { it.startsWith("site.standard.") }) return null
    val isPublicationOnly = collections.any { it == "site.standard.publication" } &&
        collections.none { it == "site.standard.document" }
    return if (isPublicationOnly) StandardSiteKind.PUBLICATION else StandardSiteKind.DOCUMENT
}

private data class QuotedEmbedResult(
    val post: QuotedPostUiModel? = null,
    val unavailableReason: QuotedUnavailableReason? = null,
    val collection: QuotedCollectionUiModel? = null,
)

private fun extractQuotedEmbed(embed: JsonObject?): QuotedEmbedResult {
    if (embed == null) return QuotedEmbedResult()
    val type = embed["\$type"]?.jsonPrimitive?.contentOrNull ?: return QuotedEmbedResult()
    val viewRecord = when (type) {
        "app.bsky.embed.record#view" -> embed["record"]?.jsonObject
        "app.bsky.embed.recordWithMedia#view" -> embed["record"]?.jsonObject?.get("record")?.jsonObject
        else -> null
    } ?: return QuotedEmbedResult()

    val recordType = viewRecord["\$type"]?.jsonPrimitive?.contentOrNull
    return when (recordType) {
        "app.bsky.embed.record#viewRecord" -> {
            val uri = viewRecord["uri"]?.jsonPrimitive?.contentOrNull ?: return QuotedEmbedResult()
            val author = viewRecord["author"]?.jsonObject ?: return QuotedEmbedResult()
            val handle = author["handle"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val displayName = author["displayName"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: handle
            val avatarUrl = author["avatar"]?.jsonPrimitive?.contentOrNull
            val valueText = viewRecord["value"]?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull.orEmpty()
            val quotedImages = viewRecord["embeds"]?.jsonArray
                ?.flatMap { extractImages(it.jsonObject) }
                .orEmpty()
            QuotedEmbedResult(
                post = QuotedPostUiModel(
                    uri = uri,
                    authorDisplayName = displayName,
                    authorHandle = handle,
                    authorAvatarUrl = avatarUrl,
                    text = valueText,
                    images = quotedImages,
                ),
            )
        }
        "app.bsky.embed.record#viewNotFound" -> QuotedEmbedResult(
            unavailableReason = QuotedUnavailableReason.NOT_FOUND,
        )
        "app.bsky.embed.record#viewBlocked" -> QuotedEmbedResult(
            unavailableReason = QuotedUnavailableReason.BLOCKED,
        )
        "app.bsky.embed.record#viewDetached" -> QuotedEmbedResult(
            unavailableReason = QuotedUnavailableReason.DETACHED,
        )
        "app.bsky.feed.defs#generatorView" -> {
            val uri = viewRecord["uri"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val title = viewRecord["displayName"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val creatorHandle = viewRecord["creator"]?.jsonObject?.get("handle")?.jsonPrimitive?.contentOrNull
            val description = viewRecord["description"]?.jsonPrimitive?.contentOrNull
            val avatar = viewRecord["avatar"]?.jsonPrimitive?.contentOrNull
            QuotedEmbedResult(
                collection = QuotedCollectionUiModel(
                    uri = uri,
                    title = title,
                    subtitle = creatorHandle?.let { "@$it" },
                    description = description,
                    avatarUrl = avatar,
                    type = QuotedCollectionType.FEED,
                ),
            )
        }
        "app.bsky.graph.defs#listView" -> {
            val uri = viewRecord["uri"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val title = viewRecord["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val creatorHandle = viewRecord["creator"]?.jsonObject?.get("handle")?.jsonPrimitive?.contentOrNull
            val description = viewRecord["description"]?.jsonPrimitive?.contentOrNull
            val avatar = viewRecord["avatar"]?.jsonPrimitive?.contentOrNull
            QuotedEmbedResult(
                collection = QuotedCollectionUiModel(
                    uri = uri,
                    title = title,
                    subtitle = creatorHandle?.let { "@$it" },
                    description = description,
                    avatarUrl = avatar,
                    type = QuotedCollectionType.LIST,
                ),
            )
        }
        "app.bsky.graph.defs#starterPackViewBasic" -> {
            val recordObj = viewRecord["record"]?.jsonObject
            val title = recordObj?.get("name")?.jsonPrimitive?.contentOrNull.orEmpty()
            val description = recordObj?.get("description")?.jsonPrimitive?.contentOrNull
            val creatorHandle = viewRecord["creator"]?.jsonObject?.get("handle")?.jsonPrimitive?.contentOrNull
            QuotedEmbedResult(
                collection = QuotedCollectionUiModel(
                    title = title,
                    subtitle = creatorHandle?.let { "@$it" },
                    description = description,
                    avatarUrl = null,
                    type = QuotedCollectionType.STARTER_PACK,
                ),
            )
        }
        else -> QuotedEmbedResult()
    }
}

internal fun formatRelativeTime(isoTimestamp: String): UiText {
    if (isoTimestamp.isBlank()) return UiText.Dynamic("")
    return runCatching {
        val created = Instant.parse(isoTimestamp)
        val duration = Duration.between(created, Instant.now())
        val minutes = duration.toMinutes()
        when {
            minutes < 1 -> UiText.Resource(R.string.time_now)
            minutes < 60 -> UiText.Resource(R.string.time_minutes, minutes)
            minutes < 60 * 24 -> UiText.Resource(R.string.time_hours, duration.toHours())
            else -> UiText.Resource(R.string.time_days, duration.toDays())
        }
    }.getOrDefault(UiText.Dynamic(""))
}
