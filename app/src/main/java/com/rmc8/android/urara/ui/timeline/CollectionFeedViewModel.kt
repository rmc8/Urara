package com.rmc8.android.urara.ui.timeline

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.ui.util.PostActions
import com.rmc8.android.urara.ui.util.UiText
import com.rmc8.android.urara.ui.util.replacePost
import com.rmc8.android.urara.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class CollectionFeedMode {
    FEED,
    LIST,
}

data class CollectionFeedUiState(
    val title: String = "",
    val posts: List<PostUiModel> = emptyList(),
    val currentUserDid: String? = null,
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val cursor: String? = null,
    val errorMessage: UiText? = null,
)

@HiltViewModel
class CollectionFeedViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val atProtoClient: AtProtoClient,
        private val sessionStore: SessionStore,
    ) : ViewModel() {
        private val mode: CollectionFeedMode =
            runCatching {
                CollectionFeedMode.valueOf(savedStateHandle.get<String>("mode").orEmpty())
            }.getOrDefault(CollectionFeedMode.FEED)
        private val uri: String = savedStateHandle.get<String>("uri").orEmpty()
        private val routeTitle: String = savedStateHandle.get<String>("title").orEmpty()

        private val _uiState = MutableStateFlow(CollectionFeedUiState(title = routeTitle))
        val uiState: StateFlow<CollectionFeedUiState> = _uiState.asStateFlow()

        init {
            viewModelScope.launch {
                val session = sessionStore.getSession()
                _uiState.update { it.copy(currentUserDid = session?.did) }
            }
            loadInitial()
        }

        fun loadInitial() {
            if (uri.isBlank()) {
                _uiState.update { it.copy(isInitialLoading = false) }
                return
            }
            viewModelScope.launch {
                _uiState.update { it.copy(isInitialLoading = true, errorMessage = null) }
                fetchFeed(cursor = null, append = false)
            }
        }

        fun refresh() {
            if (_uiState.value.isRefreshing || uri.isBlank()) return
            viewModelScope.launch {
                _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
                fetchFeed(cursor = null, append = false)
            }
        }

        fun loadMore() {
            val state = _uiState.value
            val nextCursor = state.cursor ?: return
            if (state.isLoadingMore || state.isRefreshing || state.isInitialLoading || uri.isBlank()) return
            viewModelScope.launch {
                _uiState.update { it.copy(isLoadingMore = true) }
                fetchFeed(cursor = nextCursor, append = true)
            }
        }

        private suspend fun fetchFeed(
            cursor: String?,
            append: Boolean,
        ) {
            runCatching {
                when (mode) {
                    CollectionFeedMode.FEED -> atProtoClient.getFeed(feedUri = uri, cursor = cursor)
                    CollectionFeedMode.LIST -> atProtoClient.getListFeed(listUri = uri, cursor = cursor)
                }
            }.onSuccess { response ->
                val mapped = response.feed.map { it.toUiModel() }
                _uiState.update { current ->
                    val merged =
                        if (append) {
                            (current.posts + mapped).distinctBy { it.uri }
                        } else {
                            mapped.distinctBy { it.uri }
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
                        errorMessage = error.toUiText(R.string.error_timeline_load),
                    )
                }
            }
        }

        fun toggleLike(post: PostUiModel) {
            PostActions.toggleLike(post, atProtoClient, viewModelScope, ::updatePost)
        }

        fun toggleRepost(post: PostUiModel) {
            PostActions.toggleRepost(post, atProtoClient, viewModelScope, ::updatePost)
        }

        fun deletePost(postUri: String) {
            PostActions.deletePost(
                postUri = postUri,
                client = atProtoClient,
                scope = viewModelScope,
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(posts = state.posts.filterNot { it.uri == postUri })
                    }
                },
                onError = { error ->
                    _uiState.update { it.copy(errorMessage = error.toUiText(R.string.error_post_delete)) }
                },
            )
        }

        fun clearError() {
            _uiState.update { it.copy(errorMessage = null) }
        }

        private fun updatePost(
            uri: String,
            transform: (PostUiModel) -> PostUiModel,
        ) {
            _uiState.update { state ->
                state.copy(posts = state.posts.replacePost(uri, transform))
            }
        }
    }
