package com.rmc8.android.urara.ui.profile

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

enum class ActorListMode {
    FOLLOWERS,
    FOLLOWS,
    LIKES,
    REPOSTED_BY,
}

data class ActorListUiState(
    val title: String = "",
    val actors: List<AuthorProfile> = emptyList(),
    val currentUserDid: String? = null,
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val cursor: String? = null,
    val errorMessage: UiText? = null,
)

@HiltViewModel
class ActorListViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val atProtoClient: AtProtoClient,
        private val sessionStore: SessionStore,
    ) : ViewModel() {
        private val mode: ActorListMode =
            runCatching {
                ActorListMode.valueOf(savedStateHandle.get<String>("mode").orEmpty())
            }.getOrDefault(ActorListMode.FOLLOWERS)
        private val target: String = savedStateHandle.get<String>("target").orEmpty()
        private val routeTitle: String = savedStateHandle.get<String>("title").orEmpty()

        private val _uiState = MutableStateFlow(ActorListUiState(title = routeTitle))
        val uiState: StateFlow<ActorListUiState> = _uiState.asStateFlow()

        init {
            viewModelScope.launch {
                val session = sessionStore.getSession()
                _uiState.update { it.copy(currentUserDid = session?.did) }
            }
            loadInitial()
        }

        fun loadInitial() {
            if (target.isBlank()) {
                _uiState.update { it.copy(isInitialLoading = false) }
                return
            }
            viewModelScope.launch {
                _uiState.update { it.copy(isInitialLoading = true, errorMessage = null) }
                fetchActors(cursor = null, append = false)
            }
        }

        fun refresh() {
            if (_uiState.value.isRefreshing || target.isBlank()) return
            viewModelScope.launch {
                _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
                fetchActors(cursor = null, append = false)
            }
        }

        fun loadMore() {
            val state = _uiState.value
            val nextCursor = state.cursor ?: return
            if (state.isLoadingMore || state.isRefreshing || state.isInitialLoading || target.isBlank()) return
            viewModelScope.launch {
                _uiState.update { it.copy(isLoadingMore = true) }
                fetchActors(cursor = nextCursor, append = true)
            }
        }

        private suspend fun fetchActors(
            cursor: String?,
            append: Boolean,
        ) {
            runCatching {
                when (mode) {
                    ActorListMode.FOLLOWERS -> {
                        val res = atProtoClient.getFollowers(actor = target, cursor = cursor)
                        res.followers to res.cursor
                    }

                    ActorListMode.FOLLOWS -> {
                        val res = atProtoClient.getFollows(actor = target, cursor = cursor)
                        res.follows to res.cursor
                    }

                    ActorListMode.LIKES -> {
                        val res = atProtoClient.getLikes(uri = target, cursor = cursor)
                        res.likes.map { it.actor } to res.cursor
                    }

                    ActorListMode.REPOSTED_BY -> {
                        val res = atProtoClient.getRepostedBy(uri = target, cursor = cursor)
                        res.repostedBy to res.cursor
                    }
                }
            }.onSuccess { (items, nextCursor) ->
                _uiState.update { current ->
                    val merged =
                        if (append) {
                            (current.actors + items).distinctBy { it.did }
                        } else {
                            items.distinctBy { it.did }
                        }
                    current.copy(
                        actors = merged,
                        cursor = nextCursor,
                        isInitialLoading = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        errorMessage = null,
                    )
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isInitialLoading = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        errorMessage = throwable.toUiText(R.string.error_profile_load),
                    )
                }
            }
        }

        fun toggleFollow(actor: AuthorProfile) {
            if (actor.did == _uiState.value.currentUserDid) return
            val existingFollowUri = actor.viewer?.following
            val isCurrentlyFollowing = existingFollowUri != null

            updateActor(actor.did) { targetActor ->
                targetActor.copy(
                    viewer =
                        (targetActor.viewer ?: ProfileViewerState()).copy(
                            following = if (isCurrentlyFollowing) null else "pending",
                        ),
                )
            }

            viewModelScope.launch {
                runCatching {
                    if (isCurrentlyFollowing) {
                        atProtoClient.unfollow(existingFollowUri)
                        null
                    } else {
                        atProtoClient.follow(actor.did).uri
                    }
                }.onSuccess { newFollowUri ->
                    updateActor(actor.did) { targetActor ->
                        targetActor.copy(
                            viewer =
                                (targetActor.viewer ?: ProfileViewerState()).copy(
                                    following = newFollowUri,
                                ),
                        )
                    }
                }.onFailure { error ->
                    updateActor(actor.did) { targetActor ->
                        targetActor.copy(
                            viewer =
                                (targetActor.viewer ?: ProfileViewerState()).copy(
                                    following = existingFollowUri,
                                ),
                        )
                    }
                    _uiState.update {
                        it.copy(errorMessage = error.toUiText(R.string.error_follow_update))
                    }
                }
            }
        }

        fun clearError() {
            _uiState.update { it.copy(errorMessage = null) }
        }

        private fun updateActor(
            did: String,
            transform: (AuthorProfile) -> AuthorProfile,
        ) {
            _uiState.update { state ->
                state.copy(
                    actors =
                        state.actors.map { item ->
                            if (item.did == did) transform(item) else item
                        },
                )
            }
        }
    }
