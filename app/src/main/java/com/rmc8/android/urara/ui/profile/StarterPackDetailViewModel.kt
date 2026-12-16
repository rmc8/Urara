package com.rmc8.android.urara.ui.profile

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.model.AuthorProfile
import com.rmc8.android.urara.data.remote.model.ProfileViewerState
import com.rmc8.android.urara.data.remote.model.StarterPackView
import com.rmc8.android.urara.ui.util.UiText
import com.rmc8.android.urara.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StarterPackDetailUiState(
    val starterPack: StarterPackView? = null,
    val members: List<AuthorProfile> = emptyList(),
    val currentUserDid: String? = null,
    val cursor: String? = null,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val isFollowingAll: Boolean = false,
    val errorMessage: UiText? = null,
)

@HiltViewModel
class StarterPackDetailViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val atProtoClient: AtProtoClient,
        private val sessionStore: SessionStore,
    ) : ViewModel() {
        private val starterPackUri: String = checkNotNull(savedStateHandle["starterPackUri"])
        private val _uiState = MutableStateFlow(StarterPackDetailUiState())
        val uiState: StateFlow<StarterPackDetailUiState> = _uiState.asStateFlow()

        init {
            viewModelScope.launch {
                val session = sessionStore.getSession()
                _uiState.update { it.copy(currentUserDid = session?.did) }
                load()
            }
        }

        fun load() {
            viewModelScope.launch {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                runCatching {
                    val pack = atProtoClient.getStarterPack(starterPackUri)
                    val listUri = pack.list?.uri ?: pack.record.list
                    val listRes =
                        if (listUri.isNotBlank()) {
                            runCatching { atProtoClient.getList(listUri = listUri) }.getOrNull()
                        } else {
                            null
                        }
                    val members =
                        listRes?.items?.map { it.subject }
                            ?: pack.listItemsSample.map { it.subject }
                    Triple(pack, members, listRes?.cursor)
                }.onSuccess { (pack, members, cursor) ->
                    _uiState.update {
                        it.copy(
                            starterPack = pack,
                            members = members,
                            cursor = cursor,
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
            val listUri =
                state.starterPack?.list?.uri ?: state.starterPack
                    ?.record
                    ?.list
                    .orEmpty()
            val nextCursor = state.cursor
            if (state.isLoading || state.isLoadingMore || listUri.isBlank() || nextCursor.isNullOrBlank()) return
            viewModelScope.launch {
                _uiState.update { it.copy(isLoadingMore = true) }
                runCatching {
                    atProtoClient.getList(listUri = listUri, cursor = nextCursor)
                }.onSuccess { res ->
                    val more = res.items.map { it.subject }
                    _uiState.update { current ->
                        val existing = current.members.map { it.did }.toSet()
                        current.copy(
                            members = current.members + more.filterNot { it.did in existing },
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

        fun toggleFollow(actor: AuthorProfile) {
            viewModelScope.launch {
                val existing = actor.viewer?.following
                if (existing != null) {
                    updateActor(actor.did) {
                        it.copy(viewer = (it.viewer ?: ProfileViewerState()).copy(following = null))
                    }
                    runCatching { atProtoClient.unfollow(existing) }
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

        fun followAll() {
            val state = _uiState.value
            if (state.isFollowingAll) return
            val targets =
                state.members.filter {
                    it.did != state.currentUserDid && it.viewer?.following == null
                }
            if (targets.isEmpty()) return
            viewModelScope.launch {
                _uiState.update { it.copy(isFollowingAll = true) }
                targets.forEach { actor ->
                    runCatching { atProtoClient.follow(actor.did) }
                        .onSuccess { created ->
                            updateActor(actor.did) {
                                it.copy(viewer = (it.viewer ?: ProfileViewerState()).copy(following = created.uri))
                            }
                        }
                }
                _uiState.update { it.copy(isFollowingAll = false) }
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
                state.copy(members = state.members.map { if (it.did == did) transform(it) else it })
            }
        }
    }
