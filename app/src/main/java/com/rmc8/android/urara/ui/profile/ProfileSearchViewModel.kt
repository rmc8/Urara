package com.rmc8.android.urara.ui.profile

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

data class ProfileSearchUiState(
    val query: String = "",
    val posts: List<PostUiModel> = emptyList(),
    val currentUserDid: String? = null,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasSearched: Boolean = false,
    val cursor: String? = null,
    val errorMessage: UiText? = null,
)

@HiltViewModel
class ProfileSearchViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val atProtoClient: AtProtoClient,
    private val sessionStore: SessionStore,
) : ViewModel() {

    private val actor: String = checkNotNull(savedStateHandle["actor"])
    private val _uiState = MutableStateFlow(ProfileSearchUiState())
    val uiState: StateFlow<ProfileSearchUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val session = sessionStore.getSession()
            _uiState.update { it.copy(currentUserDid = session?.did) }
        }
    }

    fun updateQuery(query: String) {
        _uiState.update { it.copy(query = query) }
    }

    fun search() {
        val trimmed = _uiState.value.query.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, hasSearched = true, errorMessage = null) }
            runCatching {
                atProtoClient.searchPosts(query = trimmed, author = actor, sort = "latest")
            }.onSuccess { res ->
                _uiState.update {
                    it.copy(
                        posts = res.posts.map { post -> post.toUiModel() },
                        cursor = res.cursor,
                        isLoading = false,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.toUiText(R.string.error_network),
                    )
                }
            }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        val nextCursor = state.cursor
        val trimmed = state.query.trim()
        if (state.isLoading || state.isLoadingMore || nextCursor.isNullOrBlank() || trimmed.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            runCatching {
                atProtoClient.searchPosts(query = trimmed, author = actor, sort = "latest", cursor = nextCursor)
            }.onSuccess { res ->
                val more = res.posts.map { it.toUiModel() }
                _uiState.update { current ->
                    val existing = current.posts.map { it.uri }.toSet()
                    current.copy(
                        posts = current.posts + more.filterNot { it.uri in existing },
                        cursor = res.cursor,
                        isLoadingMore = false,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoadingMore = false,
                        errorMessage = error.toUiText(R.string.error_network),
                    )
                }
            }
        }
    }

    fun toggleLike(post: PostUiModel) {
        viewModelScope.launch {
            val existing = post.viewerLikeUri
            if (existing != null) {
                updatePost(post.uri) {
                    it.copy(viewerLikeUri = null, likeCount = (it.likeCount - 1).coerceAtLeast(0))
                }
                runCatching { atProtoClient.unlikePost(existing) }
                    .onFailure { updatePost(post.uri) { post } }
            } else {
                updatePost(post.uri) {
                    it.copy(viewerLikeUri = "pending", likeCount = it.likeCount + 1)
                }
                runCatching { atProtoClient.likePost(post.uri, post.cid) }
                    .onSuccess { created -> updatePost(post.uri) { it.copy(viewerLikeUri = created.uri) } }
                    .onFailure { updatePost(post.uri) { post } }
            }
        }
    }

    fun toggleRepost(post: PostUiModel) {
        viewModelScope.launch {
            val existing = post.viewerRepostUri
            if (existing != null) {
                updatePost(post.uri) {
                    it.copy(viewerRepostUri = null, repostCount = (it.repostCount - 1).coerceAtLeast(0))
                }
                runCatching { atProtoClient.unrepost(existing) }
                    .onFailure { updatePost(post.uri) { post } }
            } else {
                updatePost(post.uri) {
                    it.copy(viewerRepostUri = "pending", repostCount = it.repostCount + 1)
                }
                runCatching { atProtoClient.repost(post.uri, post.cid) }
                    .onSuccess { created -> updatePost(post.uri) { it.copy(viewerRepostUri = created.uri) } }
                    .onFailure { updatePost(post.uri) { post } }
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
                    _uiState.update { it.copy(errorMessage = error.toUiText(R.string.error_post_delete)) }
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
