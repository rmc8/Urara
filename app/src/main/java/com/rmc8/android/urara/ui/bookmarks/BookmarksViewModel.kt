package com.rmc8.android.urara.ui.bookmarks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.ui.timeline.PostUiModel
import com.rmc8.android.urara.ui.timeline.toUiModel
import com.rmc8.android.urara.ui.util.UiText
import com.rmc8.android.urara.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BookmarksUiState(
    val posts: List<PostUiModel> = emptyList(),
    val currentUserDid: String? = null,
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val cursor: String? = null,
    val errorMessage: UiText? = null,
)

@HiltViewModel
class BookmarksViewModel @Inject constructor(
    private val atProtoClient: AtProtoClient,
    private val sessionStore: SessionStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BookmarksUiState())
    val uiState: StateFlow<BookmarksUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.update { it.copy(currentUserDid = sessionStore.getSession()?.did) }
        }
        loadInitial()
    }

    fun loadInitial() {
        viewModelScope.launch {
            _uiState.update { it.copy(isInitialLoading = true, errorMessage = null) }
            fetch(cursor = null, append = false)
        }
    }

    fun refresh() {
        if (_uiState.value.isRefreshing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
            fetch(cursor = null, append = false)
        }
    }

    fun loadMore() {
        val state = _uiState.value
        val nextCursor = state.cursor ?: return
        if (state.isLoadingMore || state.isInitialLoading || state.isRefreshing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            fetch(cursor = nextCursor, append = true)
        }
    }

    private suspend fun fetch(cursor: String?, append: Boolean) {
        runCatching {
            atProtoClient.getBookmarks(cursor = cursor)
        }.onSuccess { (rawPosts, nextCursor) ->
            val mapped = rawPosts.map { it.toUiModel() }
            _uiState.update { current ->
                val existing = current.posts.asSequence().map { it.uri }.toHashSet()
                current.copy(
                    posts = if (append) {
                        current.posts + mapped.filter { it.uri !in existing }
                    } else {
                        mapped
                    },
                    cursor = nextCursor,
                    isInitialLoading = false,
                    isRefreshing = false,
                    isLoadingMore = false,
                )
            }
        }.onFailure { error ->
            _uiState.update {
                it.copy(
                    isInitialLoading = false,
                    isRefreshing = false,
                    isLoadingMore = false,
                    errorMessage = error.toUiText(R.string.error_network),
                )
            }
        }
    }

    fun removeBookmark(postUri: String) {
        val previous = _uiState.value.posts
        _uiState.update { it.copy(posts = it.posts.filterNot { p -> p.uri == postUri }) }
        viewModelScope.launch {
            runCatching { atProtoClient.deleteBookmark(postUri) }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            posts = previous,
                            errorMessage = error.toUiText(R.string.error_network),
                        )
                    }
                }
        }
    }

    fun toggleLike(post: PostUiModel) {
        val currentLikeUri = post.viewerLikeUri
        val liked = currentLikeUri != null
        updatePost(post.uri) {
            it.copy(
                viewerLikeUri = if (liked) null else "pending",
                likeCount = (it.likeCount + if (liked) -1 else 1).coerceAtLeast(0),
            )
        }
        viewModelScope.launch {
            runCatching {
                if (liked) {
                    atProtoClient.unlikePost(currentLikeUri)
                    null
                } else {
                    atProtoClient.likePost(post.uri, post.cid).uri
                }
            }.onSuccess { newUri ->
                updatePost(post.uri) { it.copy(viewerLikeUri = newUri) }
            }.onFailure {
                updatePost(post.uri) { it.copy(viewerLikeUri = currentLikeUri, likeCount = post.likeCount) }
            }
        }
    }

    fun toggleRepost(post: PostUiModel) {
        val currentRepostUri = post.viewerRepostUri
        val reposted = currentRepostUri != null
        updatePost(post.uri) {
            it.copy(
                viewerRepostUri = if (reposted) null else "pending",
                repostCount = (it.repostCount + if (reposted) -1 else 1).coerceAtLeast(0),
            )
        }
        viewModelScope.launch {
            runCatching {
                if (reposted) {
                    atProtoClient.unrepost(currentRepostUri)
                    null
                } else {
                    atProtoClient.repost(post.uri, post.cid).uri
                }
            }.onSuccess { newUri ->
                updatePost(post.uri) { it.copy(viewerRepostUri = newUri) }
            }.onFailure {
                updatePost(post.uri) { it.copy(viewerRepostUri = currentRepostUri, repostCount = post.repostCount) }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun updatePost(uri: String, transform: (PostUiModel) -> PostUiModel) {
        _uiState.update { state ->
            state.copy(
                posts = state.posts.map { post ->
                    if (post.uri == uri) transform(post) else post
                },
            )
        }
    }
}
