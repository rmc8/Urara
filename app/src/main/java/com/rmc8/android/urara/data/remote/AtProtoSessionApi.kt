package com.rmc8.android.urara.data.remote

import com.rmc8.android.urara.data.remote.model.CreateSessionRequest
import com.rmc8.android.urara.data.remote.model.ResolveHandleResponse
import com.rmc8.android.urara.data.remote.model.SessionResponse
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.Json

internal class AtProtoSessionApi(
    private val t: AtProtoTransport,
) {
    suspend fun createSession(
        serviceUrl: String,
        identifier: String,
        appPassword: String,
    ): SessionResponse {
        val baseUrl = AtProtoClient.normalizeServiceUrl(serviceUrl)
        val response =
            t.httpClient.post("$baseUrl/xrpc/com.atproto.server.createSession") {
                contentType(ContentType.Application.Json)
                setBody(CreateSessionRequest(identifier = identifier.trim(), password = appPassword))
            }
        return t.decodeOrThrow(response)
    }

    suspend fun resolveHandle(
        handle: String,
        accountDid: String? = null,
    ): String? =
        runCatching {
            val response: ResolveHandleResponse =
                t.executeAuthorized(accountDid = accountDid) { session ->
                    t.httpClient.get("${session.serviceUrl}/xrpc/com.atproto.identity.resolveHandle") {
                        applyAuth(t, session)
                        parameter("handle", handle)
                    }
                }
            response.did
        }.getOrNull()
}
