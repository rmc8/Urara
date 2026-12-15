package com.rmc8.android.urara.ui.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.model.AuthorProfile
import com.rmc8.android.urara.data.remote.model.SearchActorsResponse
import com.rmc8.android.urara.data.remote.model.SearchPostsResponse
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

enum class SearchTab {
    POSTS,
    USERS,
}

data class SearchUiState(
    val query: String = "",
    val submittedQuery: String = "",
    val selectedTab: SearchTab = SearchTab.POSTS,
    val posts: List<PostUiModel> = emptyList(),
    val actors: List<AuthorProfile> = emptyList(),
    val currentUserDid: String? = null,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val cursor: String? = null,
    val errorMessage: UiText? = null,
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val atProtoClient: AtProtoClient,
    private val sessionStore: SessionStore,
) : ViewModel() {

    private val initialQuery: String = savedStateHandle["query"] ?: ""
    private val _uiState = MutableStateFlow(SearchUiState(query = initialQuery))
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val session = sessionStore.getSession()
            _uiState.update { it.copy(currentUserDid = session?.did) }
        }
        if (initialQuery.isNotBlank()) {
            search(initialQuery)
        }
    }

    fun onQueryChange(value: String) {
        _uiState.update { it.copy(query = value) }
    }

    fun selectTab(tab: SearchTab) {
        if (_uiState.value.selectedTab == tab) return
        val currentQuery = _uiState.value.submittedQuery.ifBlank { _uiState.value.query.trim() }
        _uiState.update {
            it.copy(
                selectedTab = tab,
                cursor = null,
                errorMessage = null,
            )
        }
        if (currentQuery.isNotBlank()) {
            search(currentQuery)
        }
    }

    fun search(overrideQuery: String? = null) {
        val q = (overrideQuery ?: _uiState.value.query).trim()
        if (q.isEmpty()) return

        _uiState.update {
            it.copy(
                query = q,
                submittedQuery = q,
                isLoading = true,
                cursor = null,
                errorMessage = null,
            )
        }
        viewModelScope.launch {
            executeSearch(query = q, tab = _uiState.value.selectedTab, cursor = null, append = false)
        }
    }

    fun loadMore() {
        val state = _uiState.value
        val nextCursor = state.cursor ?: return
        val q = state.submittedQuery
        if (q.isBlank() || state.isLoading || state.isLoadingMore) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            executeSearch(query = q, tab = state.selectedTab, cursor = nextCursor, append = true)
        }
    }

    private suspend fun executeSearch(
        query: String,
        tab: SearchTab,
        cursor: String?,
        append: Boolean,
    ) {
        runCatching {
            when (tab) {
                SearchTab.POSTS -> atProtoClient.searchPosts(query = query, cursor = cursor)
                SearchTab.USERS -> atProtoClient.searchActors(query = query, cursor = cursor)
            }
        }.onSuccess { result ->
            when (result) {
                is SearchPostsResponse -> {
                    val mapped = result.posts.map { it.toUiModel() }
                    _uiState.update { current ->
                        val existing = current.posts.asSequence().map { it.uri }.toHashSet()
                        current.copy(
                            posts = if (append) {
                                current.posts + mapped.filter { it.uri !in existing }
                            } else {
                                mapped
                            },
                            cursor = result.cursor,
                            isLoading = false,
                            isLoadingMore = false,
                        )
                    }
                }
                is SearchActorsResponse -> {
                    _uiState.update { current ->
                        val existing = current.actors.asSequence().map { it.did }.toHashSet()
                        current.copy(
                            actors = if (append) {
                                current.actors + result.actors.filter { it.did !in existing }
                            } else {
                                result.actors
                            },
                            cursor = result.cursor,
                            isLoading = false,
                            isLoadingMore = false,
                        )
                    }
                }
            }
        }.onFailure { error ->
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isLoadingMore = false,
                    errorMessage = error.toUiText(R.string.error_search_load),
                )
            }
        }
    }

    fun toggleLike(post: PostUiModel) {
        val currentLikeUri = post.viewerLikeUri
        val isCurrentlyLiked = currentLikeUri != null
        updatePost(post.uri) {
            it.copy(
                viewerLikeUri = if (isCurrentlyLiked) null else "pending",
                likeCount = (it.likeCount + if (isCurrentlyLiked) -1 else 1).coerceAtLeast(0),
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
            }.onSuccess { newUri ->
                updatePost(post.uri) { it.copy(viewerLikeUri = newUri) }
            }.onFailure {
                updatePost(post.uri) {
                    it.copy(viewerLikeUri = currentLikeUri, likeCount = post.likeCount)
                }
            }
        }
    }

    fun toggleRepost(post: PostUiModel) {
        val currentRepostUri = post.viewerRepostUri
        val isCurrentlyReposted = currentRepostUri != null
        updatePost(post.uri) {
            it.copy(
                viewerRepostUri = if (isCurrentlyReposted) null else "pending",
                repostCount = (it.repostCount + if (isCurrentlyReposted) -1 else 1).coerceAtLeast(0),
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
            }.onSuccess { newUri ->
                updatePost(post.uri) { it.copy(viewerRepostUri = newUri) }
            }.onFailure {
                updatePost(post.uri) {
                    it.copy(viewerRepostUri = currentRepostUri, repostCount = post.repostCount)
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
                    state.copy(posts = state.posts.filterNot { it.uri == postUri })
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(errorMessage = error.toUiText(R.string.error_post_delete))
                }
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
