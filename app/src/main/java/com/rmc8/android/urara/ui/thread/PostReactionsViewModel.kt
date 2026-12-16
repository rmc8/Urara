package com.rmc8.android.urara.ui.thread

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.model.AuthorProfile
import com.rmc8.android.urara.data.remote.model.ProfileViewerState
import com.rmc8.android.urara.ui.util.UiText
import com.rmc8.android.urara.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class PostReactionsTab {
    REPOSTS,
    LIKES,
}

data class ReactionActorsPageState(
    val actors: List<AuthorProfile> = emptyList(),
    val cursor: String? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
)

data class PostReactionsUiState(
    val reposts: ReactionActorsPageState = ReactionActorsPageState(),
    val likes: ReactionActorsPageState = ReactionActorsPageState(),
    val currentUserDid: String? = null,
    val errorMessage: UiText? = null,
)

@HiltViewModel
class PostReactionsViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val atProtoClient: AtProtoClient,
        private val sessionStore: SessionStore,
    ) : ViewModel() {
        private val postUri: String = checkNotNull(savedStateHandle["postUri"])
        private val _uiState = MutableStateFlow(PostReactionsUiState())
        val uiState: StateFlow<PostReactionsUiState> = _uiState.asStateFlow()

        init {
            viewModelScope.launch {
                val session = sessionStore.getSession()
                _uiState.update { it.copy(currentUserDid = session?.did) }
                loadTab(PostReactionsTab.REPOSTS, isRefresh = false)
                loadTab(PostReactionsTab.LIKES, isRefresh = false)
            }
        }

        fun refresh(tab: PostReactionsTab) {
            viewModelScope.launch { loadTab(tab, isRefresh = true) }
        }

        fun loadMore(tab: PostReactionsTab) {
            val page =
                when (tab) {
                    PostReactionsTab.REPOSTS -> _uiState.value.reposts
                    PostReactionsTab.LIKES -> _uiState.value.likes
                }
            val nextCursor = page.cursor
            if (page.isLoading || page.isLoadingMore || nextCursor.isNullOrBlank()) return

            viewModelScope.launch {
                updateTabState(tab) { it.copy(isLoadingMore = true) }
                runCatching {
                    when (tab) {
                        PostReactionsTab.REPOSTS -> {
                            val res = atProtoClient.getRepostedBy(uri = postUri, cursor = nextCursor)
                            res.repostedBy to res.cursor
                        }

                        PostReactionsTab.LIKES -> {
                            val res = atProtoClient.getLikes(uri = postUri, cursor = nextCursor)
                            res.likes.map { it.actor } to res.cursor
                        }
                    }
                }.onSuccess { (more, cursor) ->
                    updateTabState(tab) { current ->
                        val existing = current.actors.map { it.did }.toSet()
                        current.copy(
                            actors = current.actors + more.filterNot { it.did in existing },
                            cursor = cursor,
                            isLoadingMore = false,
                        )
                    }
                }.onFailure { error ->
                    updateTabState(tab) { it.copy(isLoadingMore = false) }
                    _uiState.update { it.copy(errorMessage = error.toUiText(R.string.error_network)) }
                }
            }
        }

        private suspend fun loadTab(
            tab: PostReactionsTab,
            isRefresh: Boolean,
        ) {
            updateTabState(tab) {
                if (isRefresh) it.copy(isRefreshing = true) else it.copy(isLoading = true)
            }
            runCatching {
                when (tab) {
                    PostReactionsTab.REPOSTS -> {
                        val res = atProtoClient.getRepostedBy(uri = postUri)
                        res.repostedBy to res.cursor
                    }

                    PostReactionsTab.LIKES -> {
                        val res = atProtoClient.getLikes(uri = postUri)
                        res.likes.map { it.actor } to res.cursor
                    }
                }
            }.onSuccess { (actors, cursor) ->
                updateTabState(tab) {
                    it.copy(
                        actors = actors,
                        cursor = cursor,
                        isLoading = false,
                        isRefreshing = false,
                    )
                }
            }.onFailure { error ->
                updateTabState(tab) { it.copy(isLoading = false, isRefreshing = false) }
                _uiState.update { it.copy(errorMessage = error.toUiText(R.string.error_network)) }
            }
        }

        fun toggleFollow(actor: AuthorProfile) {
            viewModelScope.launch {
                val existingFollow = actor.viewer?.following
                if (existingFollow != null) {
                    updateActor(actor.did) {
                        it.copy(viewer = (it.viewer ?: ProfileViewerState()).copy(following = null))
                    }
                    runCatching { atProtoClient.unfollow(existingFollow) }
                        .onFailure { error ->
                            updateActor(actor.did) { actor }
                            _uiState.update { it.copy(errorMessage = error.toUiText(R.string.error_network)) }
                        }
                } else {
                    updateActor(actor.did) {
                        it.copy(viewer = (it.viewer ?: ProfileViewerState()).copy(following = "pending"))
                    }
                    runCatching { atProtoClient.follow(actor.did) }
                        .onSuccess { created ->
                            updateActor(actor.did) {
                                it.copy(viewer = (it.viewer ?: ProfileViewerState()).copy(following = created.uri))
                            }
                        }.onFailure { error ->
                            updateActor(actor.did) { actor }
                            _uiState.update { it.copy(errorMessage = error.toUiText(R.string.error_network)) }
                        }
                }
            }
        }

        fun clearError() {
            _uiState.update { it.copy(errorMessage = null) }
        }

        private fun updateTabState(
            tab: PostReactionsTab,
            transform: (ReactionActorsPageState) -> ReactionActorsPageState,
        ) {
            _uiState.update { state ->
                when (tab) {
                    PostReactionsTab.REPOSTS -> state.copy(reposts = transform(state.reposts))
                    PostReactionsTab.LIKES -> state.copy(likes = transform(state.likes))
                }
            }
        }

        private fun updateActor(
            did: String,
            transform: (AuthorProfile) -> AuthorProfile,
        ) {
            _uiState.update { state ->
                state.copy(
                    reposts =
                        state.reposts.copy(
                            actors = state.reposts.actors.map { if (it.did == did) transform(it) else it },
                        ),
                    likes =
                        state.likes.copy(
                            actors = state.likes.actors.map { if (it.did == did) transform(it) else it },
                        ),
                )
            }
        }
    }
