package com.rmc8.android.urara.data.remote.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class ListConvosResponse(
    val convos: List<ConvoView> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class ConvoView(
    val id: String,
    val rev: String = "",
    val members: List<ConvoMember> = emptyList(),
    val lastMessage: JsonObject? = null,
    val muted: Boolean = false,
    val status: String? = null,
    val unreadCount: Int = 0,
)

@Serializable
data class GetConvoResponse(
    val convo: ConvoView,
)

@Serializable
data class ConvoMember(
    val did: String,
    val handle: String = "",
    val displayName: String? = null,
    val avatar: String? = null,
)

@Serializable
data class GetMessagesResponse(
    val messages: List<JsonObject> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class ChatMessageInput(
    val text: String,
)

@Serializable
data class SendMessageRequest(
    val convoId: String,
    val message: ChatMessageInput,
)

@Serializable
data class UpdateReadRequest(
    val convoId: String,
    val messageId: String? = null,
)

@Serializable
data class ConvoIdRequest(
    val convoId: String,
)

@Serializable
data class MessageReactionRequest(
    val convoId: String,
    val messageId: String,
    val value: String,
)

@Serializable
data class DeleteMessageForSelfRequest(
    val convoId: String,
    val messageId: String,
)

@Serializable
data class ReactionActionResponse(
    val message: JsonObject,
)
