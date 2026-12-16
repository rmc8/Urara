package com.rmc8.android.urara.data.remote

import com.rmc8.android.urara.data.local.AuthType
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.data.remote.model.AtProtoErrorResponse
import com.rmc8.android.urara.data.remote.model.CreateRecordResponse
import com.rmc8.android.urara.data.remote.model.DeleteRecordRequest
import com.rmc8.android.urara.data.remote.model.GetRecordResponse
import com.rmc8.android.urara.data.remote.model.PutRecordRequest
import com.rmc8.android.urara.data.remote.model.SessionResponse
import com.rmc8.android.urara.data.remote.oauth.AtProtoOAuthClient
import com.rmc8.android.urara.data.remote.oauth.AtProtoOAuthCrypto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

internal class AtProtoTransport(
    internal val httpClient: HttpClient,
    internal val sessionStore: SessionStore,
    internal val json: Json,
    internal val oAuthClient: AtProtoOAuthClient,
    private val refreshMutex: kotlinx.coroutines.sync.Mutex = kotlinx.coroutines.sync.Mutex(),
) {
    internal fun getDPoPNonce(url: String): String? = oAuthClient.getNonceForUrl(url)

    internal fun updateDPoPNonce(
        url: String,
        response: HttpResponse,
    ): String? = oAuthClient.updateNonceForUrl(url, response)

    internal suspend inline fun <reified T> executeAuthorized(
        accountDid: String? = null,
        crossinline block: suspend (UserSession) -> HttpResponse,
    ): T {
        val current =
            if (accountDid != null) {
                sessionStore.getAccount(accountDid)
            } else {
                sessionStore.getSession()
            } ?: throw AtProtoException(
                message = "No active login session found.",
                reason = AtProtoErrorReason.NO_SESSION,
            )
        if (current.isSessionExpired || current.accessJwt.isBlank()) {
            throw AtProtoException(
                message = "Your session has expired. Please sign in again.",
                reason = AtProtoErrorReason.SESSION_EXPIRED,
            )
        }

        var response = block(current)
        if (current.authType == AuthType.OAUTH) {
            val requestUrl =
                runCatching {
                    response.call.request.url
                        .toString()
                }.getOrDefault(current.serviceUrl)
            val returnedNonce = updateDPoPNonce(requestUrl, response)
            if (!response.status.isSuccess() && returnedNonce != null) {
                val nonceCheckBody = runCatching { response.bodyAsText() }.getOrNull().orEmpty()
                if (nonceCheckBody.contains("use_dpop_nonce", ignoreCase = true)) {
                    response = block(current)
                    updateDPoPNonce(requestUrl, response)
                }
            }
        }
        if (response.status.isSuccess()) {
            return decodeSuccess(response)
        }
        val errorBody = runCatching { response.bodyAsText() }.getOrNull().orEmpty()
        if (shouldRefreshToken(response.status, errorBody)) {
            val refreshed = refreshSession(current.did, current.accessJwt)
            val retried = block(refreshed)
            if (refreshed.authType == AuthType.OAUTH) {
                val retryUrl =
                    runCatching {
                        retried.call.request.url
                            .toString()
                    }.getOrDefault(refreshed.serviceUrl)
                updateDPoPNonce(retryUrl, retried)
            }
            return decodeOrThrow(retried)
        }
        throw buildAtProtoException(response.status.value, errorBody)
    }

    internal fun shouldRefreshToken(
        status: HttpStatusCode,
        rawBody: String,
    ): Boolean {
        if (status == HttpStatusCode.Unauthorized) return true
        if (status != HttpStatusCode.BadRequest) return false
        val apiError =
            runCatching {
                json.decodeFromString<AtProtoErrorResponse>(rawBody)
            }.getOrNull()
        return apiError?.error.equals("ExpiredToken", ignoreCase = true) ||
            apiError?.message?.contains("expired", ignoreCase = true) == true
    }

    internal suspend fun refreshSession(
        accountDid: String,
        expiredAccessJwt: String,
    ): UserSession {
        return refreshMutex.withLock {
            val latest =
                sessionStore.getAccount(accountDid)
                    ?: throw AtProtoException(
                        message = "No active login session found.",
                        reason = AtProtoErrorReason.NO_SESSION,
                    )

            // 別コルーチンがすでにリフレッシュ済みなら再発行しない
            if (latest.accessJwt != expiredAccessJwt && !latest.isSessionExpired && latest.accessJwt.isNotBlank()) {
                return@withLock latest
            }
            if (latest.isSessionExpired || latest.refreshJwt.isBlank()) {
                sessionStore.markSessionExpired(accountDid)
                throw AtProtoException(
                    message = "Your session has expired. Please sign in again.",
                    reason = AtProtoErrorReason.SESSION_EXPIRED,
                )
            }

            if (latest.authType == AuthType.OAUTH) {
                val updated =
                    runCatching { oAuthClient.refreshOAuthSession(latest) }
                        .getOrElse { error ->
                            sessionStore.markSessionExpired(accountDid)
                            throw (error as? AtProtoException) ?: AtProtoException(
                                message = "Your session has expired. Please sign in again.",
                                reason = AtProtoErrorReason.SESSION_EXPIRED,
                            )
                        }
                sessionStore.updateAccount(updated)
                return@withLock updated
            }

            val response =
                httpClient.post("${latest.serviceUrl}/xrpc/com.atproto.server.refreshSession") {
                    bearerAuth(latest.refreshJwt)
                }
            if (!response.status.isSuccess()) {
                sessionStore.markSessionExpired(accountDid)
                throw AtProtoException(
                    message = "Your session has expired. Please sign in again.",
                    statusCode = response.status.value,
                    reason = AtProtoErrorReason.SESSION_EXPIRED,
                )
            }
            val refreshed: SessionResponse = response.body()
            val updated =
                latest.copy(
                    did = refreshed.did,
                    handle = refreshed.handle,
                    accessJwt = refreshed.accessJwt,
                    refreshJwt = refreshed.refreshJwt,
                    serviceUrl = refreshed.didDoc?.extractPdsUrl() ?: latest.serviceUrl,
                    isSessionExpired = false,
                )
            sessionStore.updateAccount(updated)
            updated
        }
    }

    internal suspend inline fun <reified T> decodeSuccess(response: HttpResponse): T =
        if (T::class == Unit::class) {
            Unit as T
        } else {
            response.body()
        }

    internal suspend inline fun <reified T> decodeOrThrow(response: HttpResponse): T {
        if (response.status.isSuccess()) {
            return decodeSuccess(response)
        }
        val rawBody = runCatching { response.bodyAsText() }.getOrNull().orEmpty()
        throw buildAtProtoException(response.status.value, rawBody)
    }

    internal fun buildAtProtoException(
        statusCode: Int,
        rawBody: String,
    ): AtProtoException {
        val apiError =
            runCatching {
                json.decodeFromString<AtProtoErrorResponse>(rawBody)
            }.getOrNull()
        val apiMessage = apiError?.message ?: apiError?.error
        return AtProtoException(
            message = apiMessage ?: "Network error ($statusCode)",
            errorCode = apiError?.error,
            statusCode = statusCode,
            reason = if (apiMessage == null) AtProtoErrorReason.HTTP_ERROR else null,
        )
    }

    internal suspend fun getSelfRecordOrNull(
        collection: String,
        rkey: String,
    ): GetRecordResponse? =
        try {
            executeAuthorized<GetRecordResponse> { session ->
                httpClient.get("${session.serviceUrl}/xrpc/com.atproto.repo.getRecord") {
                    applyAuth(this@AtProtoTransport, session)
                    parameter("repo", session.did)
                    parameter("collection", collection)
                    parameter("rkey", rkey)
                }
            }
        } catch (e: AtProtoException) {
            if (e.reason == AtProtoErrorReason.HTTP_ERROR || e.statusCode == 400 || e.statusCode == 404) {
                null
            } else {
                throw e
            }
        }

    internal suspend fun putSelfRecord(
        collection: String,
        rkey: String,
        record: JsonObject,
        swapRecord: String? = null,
    ): CreateRecordResponse =
        executeAuthorized { session ->
            httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.putRecord") {
                applyAuth(this@AtProtoTransport, session)
                contentType(ContentType.Application.Json)
                setBody(
                    PutRecordRequest(
                        repo = session.did,
                        collection = collection,
                        rkey = rkey,
                        record = record,
                        swapRecord = swapRecord,
                    ),
                )
            }
        }

    internal suspend fun deleteRecord(
        collection: String,
        recordUri: String,
    ) {
        val rkey = recordUri.substringAfterLast('/')
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.deleteRecord") {
                applyAuth(this@AtProtoTransport, session)
                contentType(ContentType.Application.Json)
                setBody(
                    DeleteRecordRequest(
                        repo = session.did,
                        collection = collection,
                        rkey = rkey,
                    ),
                )
            }
        }
    }
}

internal fun HttpRequestBuilder.applyAuth(
    t: AtProtoTransport,
    session: UserSession,
) {
    if (session.authType == AuthType.OAUTH) {
        val key =
            session.oauthDpopKey
                ?: throw AtProtoException(
                    message = "Your session has expired. Please sign in again.",
                    reason = AtProtoErrorReason.SESSION_EXPIRED,
                )
        val requestUrl = url.buildString()
        val nonce = t.getDPoPNonce(requestUrl)
        val proof =
            AtProtoOAuthCrypto.createDPoPProof(
                key = key,
                httpMethod = method.value,
                url = requestUrl,
                nonce = nonce,
                accessToken = session.accessJwt,
            )
        header(HttpHeaders.Authorization, "DPoP ${session.accessJwt}")
        header("DPoP", proof)
    } else {
        bearerAuth(session.accessJwt)
    }
}
