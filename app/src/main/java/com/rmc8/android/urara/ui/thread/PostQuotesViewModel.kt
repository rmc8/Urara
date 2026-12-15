package com.rmc8.android.urara.ui.thread

import androidx.lifecycle.SavedStateHandle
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

data class PostQuotesUiState(
    val posts: List<PostUiModel> = emptyList(),
    val currentUserDid: String? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val cursor: String? = null,
    val errorMessage: UiText? = null,
)

@HiltViewModel
class PostQuotesViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val atProtoClient: AtProtoClient,
    private val sessionStore: SessionStore,
) : ViewModel() {

    private val postUri: String = checkNotNull(savedStateHandle["postUri"])
    private val _uiState = MutableStateFlow(PostQuotesUiState())
    val uiState: StateFlow<PostQuotesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val session = sessionStore.getSession()
            _uiState.update { it.copy(currentUserDid = session?.did) }
            load(isRefresh = false)
        }
    }

    fun refresh() {
        viewModelScope.launch { load(isRefresh = true) }
    }

    fun loadMore() {
        val current = _uiState.value
        val nextCursor = current.cursor
        if (current.isLoading || current.isLoadingMore || nextCursor.isNullOrBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true, errorMessage = null) }
            runCatching { atProtoClient.getQuotes(uri = postUri, cursor = nextCursor) }
                .onSuccess { res ->
                    val more = res.posts.map { it.toUiModel() }
                    _uiState.update { state ->
                        val existing = state.posts.map { it.uri }.toSet()
                        state.copy(
                            posts = state.posts + more.filterNot { it.uri in existing },
                            cursor = res.cursor,
                            isLoadingMore = false,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingMore = false,
                            errorMessage = error.toUiText(R.string.error_network),
                        )
                    }
                }
        }
    }

    private suspend fun load(isRefresh: Boolean) {
        _uiState.update {
            if (isRefresh) it.copy(isRefreshing = true, errorMessage = null)
            else it.copy(isLoading = true, errorMessage = null)
        }
        runCatching { atProtoClient.getQuotes(uri = postUri) }
            .onSuccess { res ->
                _uiState.update {
                    it.copy(
                        posts = res.posts.map { post -> post.toUiModel() },
                        cursor = res.cursor,
                        isLoading = false,
                        isRefreshing = false,
                    )
                }
            }
            .onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = error.toUiText(R.string.error_network),
                    )
                }
            }
    }

    fun toggleLike(post: PostUiModel) {
        viewModelScope.launch {
            val existingLike = post.viewerLikeUri
            if (existingLike != null) {
                updatePost(post.uri) {
                    it.copy(viewerLikeUri = null, likeCount = (it.likeCount - 1).coerceAtLeast(0))
                }
                runCatching { atProtoClient.unlikePost(existingLike) }
                    .onFailure { error ->
                        updatePost(post.uri) { post }
                        _uiState.update { it.copy(errorMessage = error.toUiText(R.string.error_network)) }
                    }
            } else {
                updatePost(post.uri) {
                    it.copy(viewerLikeUri = "pending", likeCount = it.likeCount + 1)
                }
                runCatching { atProtoClient.likePost(post.uri, post.cid) }
                    .onSuccess { created -> updatePost(post.uri) { it.copy(viewerLikeUri = created.uri) } }
                    .onFailure { error ->
                        updatePost(post.uri) { post }
                        _uiState.update { it.copy(errorMessage = error.toUiText(R.string.error_network)) }
                    }
            }
        }
    }

    fun toggleRepost(post: PostUiModel) {
        viewModelScope.launch {
            val existingRepost = post.viewerRepostUri
            if (existingRepost != null) {
                updatePost(post.uri) {
                    it.copy(viewerRepostUri = null, repostCount = (it.repostCount - 1).coerceAtLeast(0))
                }
                runCatching { atProtoClient.unrepost(existingRepost) }
                    .onFailure { error ->
                        updatePost(post.uri) { post }
                        _uiState.update { it.copy(errorMessage = error.toUiText(R.string.error_network)) }
                    }
            } else {
                updatePost(post.uri) {
                    it.copy(viewerRepostUri = "pending", repostCount = it.repostCount + 1)
                }
                runCatching { atProtoClient.repost(post.uri, post.cid) }
                    .onSuccess { created -> updatePost(post.uri) { it.copy(viewerRepostUri = created.uri) } }
                    .onFailure { error ->
                        updatePost(post.uri) { post }
                        _uiState.update { it.copy(errorMessage = error.toUiText(R.string.error_network)) }
                    }
            }
        }
    }

    fun deletePost(postUri: String) {
        viewModelScope.launch {
            runCatching { atProtoClient.deletePost(postUri) }
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(posts = state.posts.filterNot { it.uri == postUri })
                    }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(errorMessage = error.toUiText(R.string.error_network)) }
                }
        }
    }

    fun muteAuthor(did: String) {
        viewModelScope.launch {
            runCatching { atProtoClient.muteActor(did) }
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(posts = state.posts.filterNot { it.authorDid == did })
                    }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(errorMessage = error.toUiText(R.string.error_network)) }
                }
        }
    }

    fun blockAuthor(did: String) {
        viewModelScope.launch {
            runCatching { atProtoClient.blockActor(did) }
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(posts = state.posts.filterNot { it.authorDid == did })
                    }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(errorMessage = error.toUiText(R.string.error_network)) }
                }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun updatePost(uri: String, transform: (PostUiModel) -> PostUiModel) {
        _uiState.update { state ->
            state.copy(posts = state.posts.map { if (it.uri == uri) transform(it) else it })
        }
    }
}
