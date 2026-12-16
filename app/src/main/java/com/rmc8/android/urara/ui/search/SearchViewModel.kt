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

enum class SearchTab {
    POSTS,
    USERS,
}

enum class SearchSort(
    val apiValue: String,
) {
    TOP("top"),
    LATEST("latest"),
}

data class SearchFilters(
    val sort: SearchSort = SearchSort.TOP,
    val lang: String = "",
    val author: String = "",
    val domain: String = "",
    val since: String = "",
    val until: String = "",
) {
    val activeFilterCount: Int
        get() = listOf(lang, author, domain, since, until).count { it.isNotBlank() }

    fun cacheKey(query: String): String = "$query|${sort.apiValue}|${lang.trim()}|${author.trim()}|${domain.trim()}|${since.trim()}|${until.trim()}"
}

data class SearchUiState(
    val query: String = "",
    val submittedQuery: String = "",
    val selectedTab: SearchTab = SearchTab.POSTS,
    val filters: SearchFilters = SearchFilters(),
    val posts: List<PostUiModel> = emptyList(),
    val actors: List<AuthorProfile> = emptyList(),
    val currentUserDid: String? = null,
    val isLoadingPosts: Boolean = false,
    val isLoadingActors: Boolean = false,
    val isLoadingMorePosts: Boolean = false,
    val isLoadingMoreActors: Boolean = false,
    val postsCursor: String? = null,
    val actorsCursor: String? = null,
    val postsLoadedKey: String? = null,
    val actorsLoadedKey: String? = null,
    val errorMessage: UiText? = null,
) {
    val isLoading: Boolean
        get() = if (selectedTab == SearchTab.POSTS) isLoadingPosts else isLoadingActors

    val isLoadingMore: Boolean
        get() = if (selectedTab == SearchTab.POSTS) isLoadingMorePosts else isLoadingMoreActors
}

@HiltViewModel
class SearchViewModel
    @Inject
    constructor(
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
            val state = _uiState.value
            if (state.selectedTab == tab) return
            _uiState.update {
                it.copy(
                    selectedTab = tab,
                    errorMessage = null,
                )
            }
            val q = state.submittedQuery
            if (q.isBlank()) return

            when (tab) {
                SearchTab.POSTS -> {
                    val expectedKey = state.filters.cacheKey(q)
                    if (state.postsLoadedKey != expectedKey && !state.isLoadingPosts) {
                        _uiState.update { it.copy(isLoadingPosts = true, postsCursor = null) }
                        viewModelScope.launch {
                            executeSearch(
                                query = q,
                                tab = SearchTab.POSTS,
                                cursor = null,
                                append = false,
                                filters = state.filters,
                            )
                        }
                    }
                }

                SearchTab.USERS -> {
                    if (state.actorsLoadedKey != q && !state.isLoadingActors) {
                        _uiState.update { it.copy(isLoadingActors = true, actorsCursor = null) }
                        viewModelScope.launch {
                            executeSearch(
                                query = q,
                                tab = SearchTab.USERS,
                                cursor = null,
                                append = false,
                                filters = state.filters,
                            )
                        }
                    }
                }
            }
        }

        fun selectSort(sort: SearchSort) {
            val current = _uiState.value
            if (current.filters.sort == sort) return
            applyFilters(current.filters.copy(sort = sort))
        }

        fun applyFilters(filters: SearchFilters) {
            val state = _uiState.value
            _uiState.update { it.copy(filters = filters, postsLoadedKey = null) }
            val q = state.submittedQuery
            if (q.isBlank()) return
            _uiState.update { it.copy(isLoadingPosts = true, postsCursor = null, errorMessage = null) }
            viewModelScope.launch {
                executeSearch(query = q, tab = SearchTab.POSTS, cursor = null, append = false, filters = filters)
            }
        }

        fun search(overrideQuery: String? = null) {
            val q = (overrideQuery ?: _uiState.value.query).trim()
            if (q.isEmpty()) return

            val state = _uiState.value
            val activeTab = state.selectedTab
            _uiState.update {
                it.copy(
                    query = q,
                    submittedQuery = q,
                    isLoadingPosts = activeTab == SearchTab.POSTS,
                    isLoadingActors = activeTab == SearchTab.USERS,
                    postsCursor = if (activeTab == SearchTab.POSTS) null else it.postsCursor,
                    actorsCursor = if (activeTab == SearchTab.USERS) null else it.actorsCursor,
                    postsLoadedKey = null,
                    actorsLoadedKey = null,
                    errorMessage = null,
                )
            }
            viewModelScope.launch {
                executeSearch(query = q, tab = activeTab, cursor = null, append = false, filters = state.filters)
            }
        }

        fun loadMore() {
            val state = _uiState.value
            val q = state.submittedQuery
            if (q.isBlank()) return
            when (state.selectedTab) {
                SearchTab.POSTS -> {
                    val nextCursor = state.postsCursor ?: return
                    if (state.isLoadingPosts || state.isLoadingMorePosts) return
                    viewModelScope.launch {
                        _uiState.update { it.copy(isLoadingMorePosts = true) }
                        executeSearch(
                            query = q,
                            tab = SearchTab.POSTS,
                            cursor = nextCursor,
                            append = true,
                            filters = state.filters,
                        )
                    }
                }

                SearchTab.USERS -> {
                    val nextCursor = state.actorsCursor ?: return
                    if (state.isLoadingActors || state.isLoadingMoreActors) return
                    viewModelScope.launch {
                        _uiState.update { it.copy(isLoadingMoreActors = true) }
                        executeSearch(
                            query = q,
                            tab = SearchTab.USERS,
                            cursor = nextCursor,
                            append = true,
                            filters = state.filters,
                        )
                    }
                }
            }
        }

        private suspend fun executeSearch(
            query: String,
            tab: SearchTab,
            cursor: String?,
            append: Boolean,
            filters: SearchFilters,
        ) {
            runCatching {
                when (tab) {
                    SearchTab.POSTS -> {
                        atProtoClient.searchPosts(
                            query = query,
                            cursor = cursor,
                            sort = filters.sort.apiValue,
                            lang = filters.lang,
                            author = filters.author,
                            domain = filters.domain,
                            since = filters.since,
                            until = filters.until,
                        )
                    }

                    SearchTab.USERS -> {
                        atProtoClient.searchActors(query = query, cursor = cursor)
                    }
                }
            }.onSuccess { result ->
                when (result) {
                    is SearchPostsResponse -> {
                        val mapped = result.posts.map { it.toUiModel() }
                        _uiState.update { current ->
                            val existing =
                                current.posts
                                    .asSequence()
                                    .map { it.uri }
                                    .toHashSet()
                            current.copy(
                                posts =
                                    if (append) {
                                        current.posts + mapped.filter { it.uri !in existing }
                                    } else {
                                        mapped
                                    },
                                postsCursor = result.cursor,
                                postsLoadedKey = filters.cacheKey(query),
                                isLoadingPosts = false,
                                isLoadingMorePosts = false,
                            )
                        }
                    }

                    is SearchActorsResponse -> {
                        _uiState.update { current ->
                            val existing =
                                current.actors
                                    .asSequence()
                                    .map { it.did }
                                    .toHashSet()
                            current.copy(
                                actors =
                                    if (append) {
                                        current.actors + result.actors.filter { it.did !in existing }
                                    } else {
                                        result.actors
                                    },
                                actorsCursor = result.cursor,
                                actorsLoadedKey = query,
                                isLoadingActors = false,
                                isLoadingMoreActors = false,
                            )
                        }
                    }
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoadingPosts = if (tab == SearchTab.POSTS) false else it.isLoadingPosts,
                        isLoadingActors = if (tab == SearchTab.USERS) false else it.isLoadingActors,
                        isLoadingMorePosts = if (tab == SearchTab.POSTS) false else it.isLoadingMorePosts,
                        isLoadingMoreActors = if (tab == SearchTab.USERS) false else it.isLoadingMoreActors,
                        errorMessage = error.toUiText(R.string.error_search_load),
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
