package com.rmc8.android.urara.ui.chat

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.ui.util.UiText
import com.rmc8.android.urara.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject

data class ChatReactionUiModel(
    val value: String,
    val senderDid: String,
)

data class ChatMessageUiModel(
    val id: String,
    val text: String,
    val senderDid: String,
    val sentAt: String,
    val isDeleted: Boolean = false,
    val reactions: List<ChatReactionUiModel> = emptyList(),
)

data class ChatConvoUiState(
    val messages: List<ChatMessageUiModel> = emptyList(),
    val currentUserDid: String? = null,
    val convoStatus: String? = null,
    val isRequester: Boolean = false,
    val isMuted: Boolean = false,
    val isLoading: Boolean = true,
    val isSending: Boolean = false,
    val isUpdatingConvo: Boolean = false,
    val errorMessage: UiText? = null,
)

@HiltViewModel
class ChatConvoViewModel
    @Inject
    constructor(
        private val atProtoClient: AtProtoClient,
        private val sessionStore: SessionStore,
        savedStateHandle: SavedStateHandle,
    ) : ViewModel() {
        private val convoId: String = savedStateHandle["convoId"] ?: ""

        private val _uiState = MutableStateFlow(ChatConvoUiState())
        val uiState: StateFlow<ChatConvoUiState> = _uiState.asStateFlow()

        init {
            loadMessages()
        }

        fun loadMessages() {
            if (convoId.isBlank()) return
            viewModelScope.launch {
                val currentDid = sessionStore.getSession()?.did
                _uiState.update { it.copy(currentUserDid = currentDid, isLoading = true, errorMessage = null) }
                runCatching {
                    val convo = runCatching { atProtoClient.getConvo(convoId) }.getOrNull()
                    val response = atProtoClient.getConvoMessages(convoId)
                    convo to response
                }.onSuccess { (convo, response) ->
                    val parsed = response.messages.mapNotNull(::parseMessage).reversed()
                    val latestId = parsed.lastOrNull()?.id
                    if (latestId != null) {
                        runCatching { atProtoClient.markConvoRead(convoId, latestId) }
                    }
                    _uiState.update {
                        it.copy(
                            messages = parsed,
                            convoStatus = convo?.status ?: it.convoStatus,
                            // An empty conversation has no messages to infer from; it can only
                            // exist because the current user started it from "New message".
                            isRequester =
                                if (parsed.isEmpty()) {
                                    true
                                } else {
                                    parsed.first().senderDid == currentDid
                                },
                            isMuted = convo?.muted ?: it.isMuted,
                            isLoading = false,
                        )
                    }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.toUiText(R.string.dm_scope_hint),
                        )
                    }
                }
            }
        }

        fun sendMessage(text: String) {
            val trimmed = text.trim()
            if (trimmed.isEmpty() || convoId.isBlank()) return
            viewModelScope.launch {
                _uiState.update { it.copy(isSending = true, errorMessage = null) }
                runCatching {
                    atProtoClient.sendConvoMessage(convoId, trimmed)
                }.onSuccess { raw ->
                    val sent = parseMessage(raw)
                    val wasEmpty = _uiState.value.messages.isEmpty()
                    _uiState.update { state ->
                        state.copy(
                            isSending = false,
                            messages = if (sent != null) state.messages + sent else state.messages,
                            isRequester = if (wasEmpty) true else state.isRequester,
                        )
                    }
                    if (wasEmpty) {
                        // The server-side convo transitions from request to accepted for the
                        // sender once the first message is sent; refresh so the banner clears.
                        runCatching { atProtoClient.getConvo(convoId) }.onSuccess { convo ->
                            _uiState.update { state ->
                                state.copy(
                                    convoStatus = convo.status ?: state.convoStatus,
                                    isMuted = convo.muted ?: state.isMuted,
                                )
                            }
                        }
                    }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSending = false,
                            errorMessage = error.toUiText(R.string.error_dm_send),
                        )
                    }
                }
            }
        }

        fun toggleReaction(
            message: ChatMessageUiModel,
            emoji: String,
        ) {
            val currentDid = _uiState.value.currentUserDid ?: return
            if (convoId.isBlank() || message.isDeleted) return
            val hasReacted = message.reactions.any { it.value == emoji && it.senderDid == currentDid }
            viewModelScope.launch {
                runCatching {
                    if (hasReacted) {
                        atProtoClient.removeMessageReaction(convoId, message.id, emoji)
                    } else {
                        atProtoClient.addMessageReaction(convoId, message.id, emoji)
                    }
                }.onSuccess { updatedObj ->
                    val updatedMsg = parseMessage(updatedObj)
                    if (updatedMsg != null) {
                        _uiState.update { state ->
                            state.copy(
                                messages =
                                    state.messages.map {
                                        if (it.id == updatedMsg.id) updatedMsg else it
                                    },
                            )
                        }
                    }
                }.onFailure { error ->
                    _uiState.update { it.copy(errorMessage = error.toUiText(R.string.error_network)) }
                }
            }
        }

        fun deleteMessageForSelf(message: ChatMessageUiModel) {
            if (convoId.isBlank()) return
            viewModelScope.launch {
                runCatching {
                    atProtoClient.deleteMessageForSelf(convoId, message.id)
                }.onSuccess {
                    _uiState.update { state ->
                        state.copy(messages = state.messages.filterNot { it.id == message.id })
                    }
                }.onFailure { error ->
                    _uiState.update { it.copy(errorMessage = error.toUiText(R.string.error_network)) }
                }
            }
        }

        fun acceptConvo() {
            if (convoId.isBlank() || _uiState.value.isUpdatingConvo) return
            viewModelScope.launch {
                _uiState.update { it.copy(isUpdatingConvo = true) }
                runCatching {
                    atProtoClient.acceptConvo(convoId)
                }.onSuccess {
                    _uiState.update { it.copy(convoStatus = "accepted", isUpdatingConvo = false) }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isUpdatingConvo = false,
                            errorMessage = error.toUiText(R.string.error_network),
                        )
                    }
                }
            }
        }

        fun toggleMuteConvo() {
            if (convoId.isBlank() || _uiState.value.isUpdatingConvo) return
            val currentlyMuted = _uiState.value.isMuted
            viewModelScope.launch {
                _uiState.update { it.copy(isUpdatingConvo = true) }
                runCatching {
                    if (currentlyMuted) atProtoClient.unmuteConvo(convoId) else atProtoClient.muteConvo(convoId)
                }.onSuccess { updated ->
                    _uiState.update { it.copy(isMuted = updated.muted, isUpdatingConvo = false) }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isUpdatingConvo = false,
                            errorMessage = error.toUiText(R.string.error_network),
                        )
                    }
                }
            }
        }

        fun leaveConvo(onLeft: () -> Unit) {
            if (convoId.isBlank() || _uiState.value.isUpdatingConvo) return
            viewModelScope.launch {
                _uiState.update { it.copy(isUpdatingConvo = true) }
                runCatching {
                    atProtoClient.leaveConvo(convoId)
                }.onSuccess {
                    _uiState.update { it.copy(isUpdatingConvo = false) }
                    onLeft()
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isUpdatingConvo = false,
                            errorMessage = error.toUiText(R.string.error_network),
                        )
                    }
                }
            }
        }

        fun clearError() {
            _uiState.update { it.copy(errorMessage = null) }
        }

        private fun parseMessage(obj: JsonObject): ChatMessageUiModel? {
            val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return null
            val type = obj["\$type"]?.jsonPrimitive?.contentOrNull
            val senderDid =
                obj["sender"]
                    ?.jsonObject
                    ?.get("did")
                    ?.jsonPrimitive
                    ?.contentOrNull
                    .orEmpty()
            val sentAt = obj["sentAt"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val isDeleted = type?.contains("deletedMessageView", ignoreCase = true) == true
            val text = if (isDeleted) "" else obj["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val reactions =
                obj["reactions"]
                    ?.jsonArray
                    ?.mapNotNull { item ->
                        val reactionObj = item.jsonObject
                        val value = reactionObj["value"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                        val did =
                            reactionObj["sender"]
                                ?.jsonObject
                                ?.get("did")
                                ?.jsonPrimitive
                                ?.contentOrNull
                                .orEmpty()
                        ChatReactionUiModel(value = value, senderDid = did)
                    }.orEmpty()
            return ChatMessageUiModel(
                id = id,
                text = text,
                senderDid = senderDid,
                sentAt = sentAt,
                isDeleted = isDeleted,
                reactions = reactions,
            )
        }
    }
