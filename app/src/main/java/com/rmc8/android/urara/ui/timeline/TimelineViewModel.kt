package com.rmc8.android.urara.ui.timeline

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.model.Facet
import com.rmc8.android.urara.data.remote.model.FeedViewPost
import com.rmc8.android.urara.data.remote.model.PostView
import com.rmc8.android.urara.data.remote.model.StrongRef
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URI
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

@Immutable
data class PostImageUiModel(
    val thumbUrl: String,
    val fullsizeUrl: String,
    val alt: String,
)

@Immutable
data class ExternalLinkUiModel(
    val uri: String,
    val title: String,
    val description: String,
    val thumbUrl: String?,
    val domain: String,
)

@Immutable
data class QuotedPostUiModel(
    val uri: String,
    val authorDisplayName: String,
    val authorHandle: String,
    val authorAvatarUrl: String?,
    val text: String,
    val images: ImmutableList<PostImageUiModel> = persistentListOf(),
)

@Immutable
data class PostUiModel(
    val uri: String,
    val cid: String,
    val authorDid: String = "",
    val authorDisplayName: String,
    val authorHandle: String,
    val authorAvatarUrl: String?,
    val text: String,
    val facets: ImmutableList<Facet>,
    val images: ImmutableList<PostImageUiModel>,
    val externalLink: ExternalLinkUiModel? = null,
    val quotedPost: QuotedPostUiModel? = null,
    val relativeTime: String,
    val repostedBy: String?,
    val replyRootRef: StrongRef? = null,
    val replyCount: Int,
    val repostCount: Int,
    val likeCount: Int,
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

@Immutable
data class TimelineUiState(
    val posts: ImmutableList<PostUiModel> = persistentListOf(),
    val currentUserDid: String? = null,
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isPosting: Boolean = false,
    val cursor: String? = null,
    val errorMessage: String? = null,
)

@HiltViewModel
class TimelineViewModel @Inject constructor(
    private val atProtoClient: AtProtoClient,
    private val sessionStore: SessionStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TimelineUiState())
    val uiState: StateFlow<TimelineUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val session = sessionStore.getSession()
            _uiState.update { it.copy(currentUserDid = session?.did) }
        }
        loadInitial()
    }

    fun loadInitial() {
        viewModelScope.launch {
            _uiState.update { it.copy(isInitialLoading = true, errorMessage = null) }
            fetchTimeline(cursor = null, append = false)
        }
    }

    fun refresh() {
        if (_uiState.value.isRefreshing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
            fetchTimeline(cursor = null, append = false)
        }
    }

    fun loadMore() {
        val state = _uiState.value
        val nextCursor = state.cursor ?: return
        if (state.isLoadingMore || state.isRefreshing || state.isInitialLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            fetchTimeline(cursor = nextCursor, append = true)
        }
    }

    private suspend fun fetchTimeline(cursor: String?, append: Boolean) {
        runCatching {
            atProtoClient.getTimeline(cursor = cursor)
        }.onSuccess { response ->
            val mapped = response.feed.map { it.toUiModel() }
            _uiState.update { current ->
                val merged = if (append) {
                    (current.posts + mapped).distinctBy { it.uri }.toImmutableList()
                } else {
                    mapped.distinctBy { it.uri }.toImmutableList()
                }
                current.copy(
                    posts = merged,
                    cursor = response.cursor,
                    isInitialLoading = false,
                    isRefreshing = false,
                    isLoadingMore = false,
                    errorMessage = null,
                )
            }
        }.onFailure { error ->
            _uiState.update {
                it.copy(
                    isInitialLoading = false,
                    isRefreshing = false,
                    isLoadingMore = false,
                    errorMessage = error.message ?: "タイムラインの取得に失敗しました",
                )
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

    fun createPost(text: String, onSuccess: () -> Unit) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isPosting = true, errorMessage = null) }
            runCatching {
                atProtoClient.createPost(trimmed)
            }.onSuccess {
                _uiState.update { it.copy(isPosting = false) }
                onSuccess()
                refresh()
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isPosting = false,
                        errorMessage = error.message ?: "投稿に失敗しました",
                    )
                }
            }
        }
    }

    fun deletePost(postUri: String) {
        viewModelScope.launch {
            runCatching {
                atProtoClient.deletePost(postUri)
            }.onSuccess {
                _uiState.update { state ->
                    state.copy(posts = state.posts.filterNot { it.uri == postUri }.toImmutableList())
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(errorMessage = error.message ?: "投稿の削除に失敗しました")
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

    private fun updatePost(uri: String, transform: (PostUiModel) -> PostUiModel) {
        _uiState.update { state ->
            state.copy(
                posts = state.posts.map { post ->
                    if (post.uri == uri) transform(post) else post
                }.toImmutableList(),
            )
        }
    }
}

internal fun FeedViewPost.toUiModel(): PostUiModel {
    val repostedBy = reason?.let { r ->
        val type = r["\$type"]?.jsonPrimitive?.contentOrNull
        if (type == "app.bsky.feed.defs#reasonRepost") {
            val by = r["by"]?.jsonObject
            by?.get("displayName")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: by?.get("handle")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        } else {
            null
        }
    }
    return post.toUiModel(repostedBy = repostedBy)
}

internal fun PostView.toUiModel(repostedBy: String? = null): PostUiModel {
    return PostUiModel(
        uri = uri,
        cid = cid,
        authorDid = author.did,
        authorDisplayName = author.displayName?.takeIf { it.isNotBlank() } ?: author.handle,
        authorHandle = author.handle,
        authorAvatarUrl = author.avatar,
        text = record.text,
        facets = record.facets.toImmutableList(),
        images = extractImages(embed).toImmutableList(),
        externalLink = extractExternalLink(embed),
        quotedPost = extractQuotedPost(embed),
        relativeTime = formatRelativeTime(record.createdAt.ifBlank { indexedAt }),
        repostedBy = repostedBy,
        replyRootRef = record.reply?.root,
        replyCount = replyCount,
        repostCount = repostCount,
        likeCount = likeCount,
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

    return ExternalLinkUiModel(
        uri = uri,
        title = title.ifBlank { domain },
        description = description,
        thumbUrl = thumbUrl,
        domain = domain,
    )
}

private fun extractQuotedPost(embed: JsonObject?): QuotedPostUiModel? {
    if (embed == null) return null
    val type = embed["\$type"]?.jsonPrimitive?.contentOrNull ?: return null
    val viewRecord = when (type) {
        "app.bsky.embed.record#view" -> embed["record"]?.jsonObject
        "app.bsky.embed.recordWithMedia#view" -> embed["record"]?.jsonObject?.get("record")?.jsonObject
        else -> null
    } ?: return null

    if (viewRecord["\$type"]?.jsonPrimitive?.contentOrNull != "app.bsky.embed.record#viewRecord") {
        return null
    }

    val uri = viewRecord["uri"]?.jsonPrimitive?.contentOrNull ?: return null
    val author = viewRecord["author"]?.jsonObject ?: return null
    val handle = author["handle"]?.jsonPrimitive?.contentOrNull.orEmpty()
    val displayName = author["displayName"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: handle
    val avatarUrl = author["avatar"]?.jsonPrimitive?.contentOrNull
    val valueText = viewRecord["value"]?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull.orEmpty()
    val quotedImages = viewRecord["embeds"]?.jsonArray
        ?.flatMap { extractImages(it.jsonObject) }
        .orEmpty()
        .toImmutableList()

    return QuotedPostUiModel(
        uri = uri,
        authorDisplayName = displayName,
        authorHandle = handle,
        authorAvatarUrl = avatarUrl,
        text = valueText,
        images = quotedImages,
    )
}

private fun formatRelativeTime(isoTimestamp: String): String {
    if (isoTimestamp.isBlank()) return ""
    return runCatching {
        val created = Instant.parse(isoTimestamp)
        val duration = Duration.between(created, Instant.now())
        val minutes = duration.toMinutes()
        when {
            minutes < 1 -> "今"
            minutes < 60 -> "${minutes}分"
            minutes < 60 * 24 -> "${duration.toHours()}時間"
            else -> "${duration.toDays()}日"
        }
    }.getOrDefault("")
}
