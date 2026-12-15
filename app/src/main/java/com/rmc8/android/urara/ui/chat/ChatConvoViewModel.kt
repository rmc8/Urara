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
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject

data class ChatMessageUiModel(
    val id: String,
    val text: String,
    val senderDid: String,
    val sentAt: String,
    val isDeleted: Boolean = false,
)

data class ChatConvoUiState(
    val messages: List<ChatMessageUiModel> = emptyList(),
    val currentUserDid: String? = null,
    val isLoading: Boolean = true,
    val isSending: Boolean = false,
    val errorMessage: UiText? = null,
)

@HiltViewModel
class ChatConvoViewModel @Inject constructor(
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
                atProtoClient.getConvoMessages(convoId)
            }.onSuccess { response ->
                val parsed = response.messages.mapNotNull(::parseMessage).reversed()
                _uiState.update { it.copy(messages = parsed, isLoading = false) }
                val latestId = parsed.lastOrNull()?.id
                if (latestId != null) {
                    runCatching { atProtoClient.markConvoRead(convoId, latestId) }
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
                _uiState.update { state ->
                    state.copy(
                        isSending = false,
                        messages = if (sent != null) state.messages + sent else state.messages,
                    )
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

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun parseMessage(obj: JsonObject): ChatMessageUiModel? {
        val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return null
        val type = obj["\$type"]?.jsonPrimitive?.contentOrNull
        val senderDid = obj["sender"]?.jsonObject?.get("did")?.jsonPrimitive?.contentOrNull.orEmpty()
        val sentAt = obj["sentAt"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val isDeleted = type?.contains("deletedMessageView", ignoreCase = true) == true
        val text = if (isDeleted) "" else obj["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
        return ChatMessageUiModel(
            id = id,
            text = text,
            senderDid = senderDid,
            sentAt = sentAt,
            isDeleted = isDeleted,
        )
    }
}
