package com.rmc8.android.urara.ui.thread

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.ui.timeline.PostUiModel
import com.rmc8.android.urara.ui.timeline.toUiModel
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
class PostQuotesViewModel
    @Inject
    constructor(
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

        private suspend fun load(isRefresh: Boolean) {
            _uiState.update {
                if (isRefresh) {
                    it.copy(isRefreshing = true, errorMessage = null)
                } else {
                    it.copy(isLoading = true, errorMessage = null)
                }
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
                }.onFailure { error ->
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
            PostActions.toggleLike(
                post = post,
                client = atProtoClient,
                scope = viewModelScope,
                updatePost = ::updatePost,
                onError = { error ->
                    _uiState.update { it.copy(errorMessage = error.toUiText(R.string.error_network)) }
                },
            )
        }

        fun toggleRepost(post: PostUiModel) {
            PostActions.toggleRepost(
                post = post,
                client = atProtoClient,
                scope = viewModelScope,
                updatePost = ::updatePost,
                onError = { error ->
                    _uiState.update { it.copy(errorMessage = error.toUiText(R.string.error_network)) }
                },
            )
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
                    _uiState.update { it.copy(errorMessage = error.toUiText(R.string.error_network)) }
                },
            )
        }

        fun muteAuthor(did: String) {
            viewModelScope.launch {
                runCatching { atProtoClient.muteActor(did) }
                    .onSuccess {
                        _uiState.update { state ->
                            state.copy(posts = state.posts.filterNot { it.authorDid == did })
                        }
                    }.onFailure { error ->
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
                    }.onFailure { error ->
                        _uiState.update { it.copy(errorMessage = error.toUiText(R.string.error_network)) }
                    }
            }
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
