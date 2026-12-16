package com.rmc8.android.urara.data.remote

import com.rmc8.android.urara.data.remote.model.ChatMessageInput
import com.rmc8.android.urara.data.remote.model.ConvoIdRequest
import com.rmc8.android.urara.data.remote.model.ConvoView
import com.rmc8.android.urara.data.remote.model.DeleteMessageForSelfRequest
import com.rmc8.android.urara.data.remote.model.GetConvoResponse
import com.rmc8.android.urara.data.remote.model.GetMessagesResponse
import com.rmc8.android.urara.data.remote.model.GetRecordResponse
import com.rmc8.android.urara.data.remote.model.ListConvosResponse
import com.rmc8.android.urara.data.remote.model.MessageReactionRequest
import com.rmc8.android.urara.data.remote.model.PutRecordRequest
import com.rmc8.android.urara.data.remote.model.ReactionActionResponse
import com.rmc8.android.urara.data.remote.model.SendMessageRequest
import com.rmc8.android.urara.data.remote.model.UpdateReadRequest
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

internal class AtProtoChatApi(
    private val t: AtProtoTransport,
) {
    suspend fun getChatDeclarationAllowIncoming(): String {
        val record =
            runCatching {
                t.executeAuthorized<GetRecordResponse> { session ->
                    t.httpClient.get("${session.serviceUrl}/xrpc/com.atproto.repo.getRecord") {
                        applyAuth(t, session)
                        parameter("repo", session.did)
                        parameter("collection", "chat.bsky.actor.declaration")
                        parameter("rkey", "self")
                    }
                }
            }.getOrNull()
        return record
            ?.value
            ?.get("allowIncoming")
            ?.jsonPrimitive
            ?.contentOrNull ?: "following"
    }

    suspend fun setChatDeclarationAllowIncoming(allowIncoming: String) {
        val record =
            buildJsonObject {
                put("\$type", JsonPrimitive("chat.bsky.actor.declaration"))
                put("allowIncoming", JsonPrimitive(allowIncoming))
            }
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.putRecord") {
                applyAuth(t, session)
                contentType(ContentType.Application.Json)
                setBody(
                    PutRecordRequest(
                        repo = session.did,
                        collection = "chat.bsky.actor.declaration",
                        rkey = "self",
                        record = record,
                    ),
                )
            }
        }
    }

    suspend fun listConvos(
        cursor: String? = null,
        limit: Int = 30,
    ): ListConvosResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/chat.bsky.convo.listConvos") {
                applyAuth(t, session)
                header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }

    suspend fun getConvoForMembers(memberDid: String): ConvoView {
        val response: GetConvoResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/chat.bsky.convo.getConvoForMembers") {
                    applyAuth(t, session)
                    header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                    parameter("members", memberDid)
                }
            }
        return response.convo
    }

    suspend fun getConvoMessages(
        convoId: String,
        cursor: String? = null,
        limit: Int = 50,
    ): GetMessagesResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/chat.bsky.convo.getMessages") {
                applyAuth(t, session)
                header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                parameter("convoId", convoId)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }

    suspend fun sendConvoMessage(
        convoId: String,
        text: String,
    ): JsonObject =
        t.executeAuthorized { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/chat.bsky.convo.sendMessage") {
                applyAuth(t, session)
                header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                contentType(ContentType.Application.Json)
                setBody(
                    SendMessageRequest(
                        convoId = convoId,
                        message = ChatMessageInput(text = text),
                    ),
                )
            }
        }

    suspend fun markConvoRead(
        convoId: String,
        messageId: String? = null,
    ) {
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/chat.bsky.convo.updateRead") {
                applyAuth(t, session)
                header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                contentType(ContentType.Application.Json)
                setBody(UpdateReadRequest(convoId = convoId, messageId = messageId))
            }
        }
    }

    suspend fun getConvo(convoId: String): ConvoView {
        val response: GetConvoResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/chat.bsky.convo.getConvo") {
                    applyAuth(t, session)
                    header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                    parameter("convoId", convoId)
                }
            }
        return response.convo
    }

    suspend fun acceptConvo(convoId: String) {
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/chat.bsky.convo.acceptConvo") {
                applyAuth(t, session)
                header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                contentType(ContentType.Application.Json)
                setBody(ConvoIdRequest(convoId = convoId))
            }
        }
    }

    suspend fun muteConvo(convoId: String): ConvoView {
        val response: GetConvoResponse =
            t.executeAuthorized { session ->
                t.httpClient.post("${session.serviceUrl}/xrpc/chat.bsky.convo.muteConvo") {
                    applyAuth(t, session)
                    header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                    contentType(ContentType.Application.Json)
                    setBody(ConvoIdRequest(convoId = convoId))
                }
            }
        return response.convo
    }

    suspend fun unmuteConvo(convoId: String): ConvoView {
        val response: GetConvoResponse =
            t.executeAuthorized { session ->
                t.httpClient.post("${session.serviceUrl}/xrpc/chat.bsky.convo.unmuteConvo") {
                    applyAuth(t, session)
                    header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                    contentType(ContentType.Application.Json)
                    setBody(ConvoIdRequest(convoId = convoId))
                }
            }
        return response.convo
    }

    suspend fun leaveConvo(convoId: String) {
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/chat.bsky.convo.leaveConvo") {
                applyAuth(t, session)
                header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                contentType(ContentType.Application.Json)
                setBody(ConvoIdRequest(convoId = convoId))
            }
        }
    }

    suspend fun addMessageReaction(
        convoId: String,
        messageId: String,
        value: String,
    ): JsonObject {
        val response: ReactionActionResponse =
            t.executeAuthorized { session ->
                t.httpClient.post("${session.serviceUrl}/xrpc/chat.bsky.convo.addReaction") {
                    applyAuth(t, session)
                    header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                    contentType(ContentType.Application.Json)
                    setBody(
                        MessageReactionRequest(
                            convoId = convoId,
                            messageId = messageId,
                            value = value,
                        ),
                    )
                }
            }
        return response.message
    }

    suspend fun removeMessageReaction(
        convoId: String,
        messageId: String,
        value: String,
    ): JsonObject {
        val response: ReactionActionResponse =
            t.executeAuthorized { session ->
                t.httpClient.post("${session.serviceUrl}/xrpc/chat.bsky.convo.removeReaction") {
                    applyAuth(t, session)
                    header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                    contentType(ContentType.Application.Json)
                    setBody(
                        MessageReactionRequest(
                            convoId = convoId,
                            messageId = messageId,
                            value = value,
                        ),
                    )
                }
            }
        return response.message
    }

    suspend fun deleteMessageForSelf(
        convoId: String,
        messageId: String,
    ) {
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/chat.bsky.convo.deleteMessageForSelf") {
                applyAuth(t, session)
                header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                contentType(ContentType.Application.Json)
                setBody(
                    DeleteMessageForSelfRequest(
                        convoId = convoId,
                        messageId = messageId,
                    ),
                )
            }
        }
    }
}
