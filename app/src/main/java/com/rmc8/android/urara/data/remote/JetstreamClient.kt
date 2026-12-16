package com.rmc8.android.urara.data.remote

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

data class JetstreamPostEvent(
    val did: String,
    val rkey: String,
    val text: String,
    val createdAt: String?,
)

@Singleton
class JetstreamClient
    @Inject
    constructor() {
        private val okHttpClient = OkHttpClient()
        private val json = Json { ignoreUnknownKeys = true }

        fun observePosts(wantedDids: List<String>): Flow<JetstreamPostEvent> =
            callbackFlow {
                val params =
                    buildList {
                        add("wantedCollections=app.bsky.feed.post")
                        wantedDids
                            .asSequence()
                            .filter { it.startsWith("did:") }
                            .distinct()
                            .take(100)
                            .forEach { did ->
                                add("wantedDids=${URLEncoder.encode(did, "UTF-8")}")
                            }
                    }.joinToString("&")

                val request =
                    Request
                        .Builder()
                        .url("wss://jetstream2.us-east.bsky.network/subscribe?$params")
                        .build()

                val listener =
                    object : WebSocketListener() {
                        override fun onMessage(
                            webSocket: WebSocket,
                            text: String,
                        ) {
                            parsePostEvent(text)?.let { trySend(it) }
                        }

                        override fun onFailure(
                            webSocket: WebSocket,
                            t: Throwable,
                            response: Response?,
                        ) {
                            close()
                        }

                        override fun onClosed(
                            webSocket: WebSocket,
                            code: Int,
                            reason: String,
                        ) {
                            close()
                        }
                    }

                val webSocket = okHttpClient.newWebSocket(request, listener)
                awaitClose {
                    webSocket.close(1000, "closed")
                }
            }

        internal fun parsePostEvent(rawJson: String): JetstreamPostEvent? {
            val root = runCatching { json.parseToJsonElement(rawJson).jsonObject }.getOrNull() ?: return null
            if (root["kind"]?.jsonPrimitive?.contentOrNull != "commit") return null
            val did = root["did"]?.jsonPrimitive?.contentOrNull ?: return null
            val commit = root["commit"]?.jsonObject ?: return null
            if (commit["operation"]?.jsonPrimitive?.contentOrNull != "create") return null
            if (commit["collection"]?.jsonPrimitive?.contentOrNull != "app.bsky.feed.post") return null
            val rkey = commit["rkey"]?.jsonPrimitive?.contentOrNull ?: return null
            val record = commit["record"]?.jsonObject ?: return null
            val text = record["text"]?.jsonPrimitive?.contentOrNull ?: return null
            val createdAt = record["createdAt"]?.jsonPrimitive?.contentOrNull
            return JetstreamPostEvent(
                did = did,
                rkey = rkey,
                text = text,
                createdAt = createdAt,
            )
        }
    }
