package com.rmc8.android.urara.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.AtProtoException
import com.rmc8.android.urara.data.remote.model.AuthorProfile
import com.rmc8.android.urara.data.remote.model.canBeMessaged
import com.rmc8.android.urara.ui.util.UiText
import com.rmc8.android.urara.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject

data class ConvoUiModel(
    val id: String,
    val peerDid: String,
    val peerDisplayName: String,
    val peerHandle: String,
    val peerAvatarUrl: String?,
    val lastMessageText: String,
    val unreadCount: Int,
)

data class ChatUiState(
    val convos: List<ConvoUiModel> = emptyList(),
    val actorSuggestions: List<AuthorProfile> = emptyList(),
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isSearchingActors: Boolean = false,
    val isCreatingConvo: Boolean = false,
    val errorMessage: UiText? = null,
)

@HiltViewModel
class ChatViewModel
    @Inject
    constructor(
        private val atProtoClient: AtProtoClient,
        private val sessionStore: SessionStore,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(ChatUiState())
        val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()
        private var actorSearchJob: Job? = null
        private var defaultCandidates: List<AuthorProfile> = emptyList()

        init {
            loadInitial()
        }

        fun loadInitial() {
            viewModelScope.launch {
                _uiState.update { it.copy(isInitialLoading = true, errorMessage = null) }
                fetchConvos()
            }
        }

        fun refresh() {
            if (_uiState.value.isRefreshing) return
            viewModelScope.launch {
                _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
                fetchConvos()
            }
        }

        private suspend fun fetchConvos() {
            runCatching {
                val myDid = sessionStore.getSession()?.did
                val response = atProtoClient.listConvos()
                response.convos.map { convo ->
                    val peer = convo.members.firstOrNull { it.did != myDid } ?: convo.members.firstOrNull()
                    val lastText =
                        convo.lastMessage
                            ?.get("text")
                            ?.jsonPrimitive
                            ?.contentOrNull
                            .orEmpty()
                    ConvoUiModel(
                        id = convo.id,
                        peerDid = peer?.did.orEmpty(),
                        peerDisplayName =
                            peer?.displayName?.takeIf { it.isNotBlank() }
                                ?: peer?.handle.orEmpty(),
                        peerHandle = peer?.handle.orEmpty(),
                        peerAvatarUrl = peer?.avatar,
                        lastMessageText = lastText,
                        unreadCount = convo.unreadCount,
                    )
                }
            }.onSuccess { list ->
                _uiState.update {
                    it.copy(
                        convos = list,
                        isInitialLoading = false,
                        isRefreshing = false,
                        errorMessage = null,
                    )
                }
            }.onFailure { throwable ->
                val message =
                    if (throwable is AtProtoException &&
                        (throwable.statusCode == 400 || throwable.statusCode == 401 || throwable.statusCode == 403)
                    ) {
                        UiText.Resource(R.string.dm_scope_hint)
                    } else {
                        throwable.toUiText(R.string.dm_scope_hint)
                    }
                _uiState.update {
                    it.copy(
                        isInitialLoading = false,
                        isRefreshing = false,
                        errorMessage = message,
                    )
                }
            }
        }

        fun loadNewChatCandidates() {
            actorSearchJob?.cancel()
            if (defaultCandidates.isNotEmpty()) {
                _uiState.update { it.copy(actorSuggestions = defaultCandidates, isSearchingActors = false) }
                return
            }
            viewModelScope.launch {
                _uiState.update { it.copy(isSearchingActors = true) }
                runCatching {
                    val myDid = sessionStore.getSession()?.did ?: return@runCatching emptyList()
                    val follows =
                        runCatching {
                            atProtoClient.getFollows(actor = myDid, limit = 50).follows
                        }.getOrDefault(emptyList())
                    follows
                        .filterNot { it.did == myDid }
                        .distinctBy { it.did }
                        .sortedByDescending { it.canBeMessaged() }
                }.onSuccess { candidates ->
                    defaultCandidates = candidates
                    _uiState.update { it.copy(actorSuggestions = candidates, isSearchingActors = false) }
                }.onFailure {
                    _uiState.update { it.copy(isSearchingActors = false) }
                }
            }
        }

        fun searchActorsForNewChat(query: String) {
            actorSearchJob?.cancel()
            val trimmed = query.trim().removePrefix("@")
            if (trimmed.isEmpty()) {
                _uiState.update { it.copy(actorSuggestions = defaultCandidates, isSearchingActors = false) }
                return
            }
            actorSearchJob =
                viewModelScope.launch {
                    delay(180)
                    _uiState.update { it.copy(isSearchingActors = true) }
                    runCatching {
                        val myDid = sessionStore.getSession()?.did
                        atProtoClient
                            .searchActorsTypeahead(query = trimmed, limit = 20)
                            .actors
                            .filterNot { it.did == myDid }
                            .sortedByDescending { it.canBeMessaged() }
                    }.onSuccess { actors ->
                        _uiState.update { it.copy(actorSuggestions = actors, isSearchingActors = false) }
                    }.onFailure {
                        _uiState.update { it.copy(isSearchingActors = false) }
                    }
                }
        }

        fun clearActorSuggestions() {
            actorSearchJob?.cancel()
            _uiState.update { it.copy(actorSuggestions = defaultCandidates, isSearchingActors = false) }
        }

        fun startConversationWith(
            actor: AuthorProfile,
            onConvoReady: (convoId: String, title: String) -> Unit,
        ) {
            if (_uiState.value.isCreatingConvo) return
            viewModelScope.launch {
                _uiState.update { it.copy(isCreatingConvo = true, errorMessage = null) }
                runCatching {
                    atProtoClient.getConvoForMembers(actor.did)
                }.onSuccess { convo ->
                    _uiState.update { it.copy(isCreatingConvo = false, actorSuggestions = emptyList()) }
                    val title = actor.displayName?.takeIf { it.isNotBlank() } ?: actor.handle
                    onConvoReady(convo.id, title)
                    refresh()
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isCreatingConvo = false,
                            errorMessage = error.toUiText(R.string.error_network),
                        )
                    }
                }
            }
        }
    }
