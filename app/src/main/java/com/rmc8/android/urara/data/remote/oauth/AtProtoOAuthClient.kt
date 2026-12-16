package com.rmc8.android.urara.data.remote.oauth

import com.rmc8.android.urara.data.local.AuthType
import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.data.remote.AtProtoErrorReason
import com.rmc8.android.urara.data.remote.AtProtoException
import com.rmc8.android.urara.data.remote.model.DidDoc
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Parameters
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.URI
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class OAuthProtectedResourceMetadata(
    val resource: String? = null,
    @SerialName("authorization_servers") val authorizationServers: List<String> = emptyList(),
)

@Serializable
data class OAuthAuthorizationServerMetadata(
    val issuer: String,
    @SerialName("authorization_endpoint") val authorizationEndpoint: String,
    @SerialName("token_endpoint") val tokenEndpoint: String,
    @SerialName("pushed_authorization_request_endpoint") val pushedAuthorizationRequestEndpoint: String? = null,
)

@Serializable
data class OAuthParResponse(
    @SerialName("request_uri") val requestUri: String,
    @SerialName("expires_in") val expiresIn: Int? = null,
)

@Serializable
data class OAuthTokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("token_type") val tokenType: String = "DPoP",
    @SerialName("expires_in") val expiresIn: Int? = null,
    val sub: String,
    val scope: String? = null,
)

@Serializable
private data class OAuthErrorResponse(
    val error: String? = null,
    @SerialName("error_description") val errorDescription: String? = null,
)

@Serializable
private data class OAuthResolveHandleResponse(
    val did: String,
)

data class OAuthPendingFlow(
    val state: String,
    val codeVerifier: String,
    val key: OAuthEcKey,
    val issuer: String,
    val tokenEndpoint: String,
    val authorizationEndpoint: String,
    val expectedPdsUrl: String,
)

@Singleton
class AtProtoOAuthClient
    @Inject
    constructor(
        private val httpClient: HttpClient,
        private val json: Json,
    ) {
        private val pendingFlows = ConcurrentHashMap<String, OAuthPendingFlow>()
        private val dpopNoncesByOrigin = ConcurrentHashMap<String, String>()

        companion object {
            const val CLIENT_ID = "https://urara.rmc-8.com/oauth/client-metadata.json"
            const val REDIRECT_URI = "com.rmc-8.urara:/oauth/callback"
            const val SCOPE = "atproto transition:generic transition:chat.bsky"
        }

        fun getNonceForUrl(url: String): String? {
            val origin = originKey(url)
            return dpopNoncesByOrigin[origin]
        }

        fun updateNonceForUrl(
            url: String,
            response: HttpResponse,
        ): String? {
            val nonce = response.headers["DPoP-Nonce"]?.takeIf { it.isNotBlank() } ?: return null
            dpopNoncesByOrigin[originKey(url)] = nonce
            return nonce
        }

        suspend fun startAuthorization(
            serviceUrl: String,
            loginHint: String? = null,
        ): String {
            val normalizedService = normalizeBaseUrl(serviceUrl)
            val cleanedHint = loginHint?.trim()?.removePrefix("@")?.takeIf { it.isNotBlank() }

            // If a handle is given on default bsky.social, try resolving its PDS first for custom PDS support
            val discoveredPds =
                if (cleanedHint != null && normalizedService == "https://bsky.social") {
                    resolvePdsForHandle(cleanedHint) ?: normalizedService
                } else {
                    normalizedService
                }

            val protectedResource = runCatching { fetchProtectedResourceMetadata(discoveredPds) }.getOrNull()
            val authServerUrl =
                protectedResource?.authorizationServers?.firstOrNull()?.let(::normalizeBaseUrl)
                    ?: discoveredPds
            val serverMetadata = fetchAuthorizationServerMetadata(authServerUrl)
            val parEndpoint =
                serverMetadata.pushedAuthorizationRequestEndpoint
                    ?: throw AtProtoException("Authorization server does not support PAR")

            val state = AtProtoOAuthCrypto.generateState()
            val codeVerifier = AtProtoOAuthCrypto.generateCodeVerifier()
            val codeChallenge = AtProtoOAuthCrypto.computeCodeChallengeS256(codeVerifier)
            val ecKey = AtProtoOAuthCrypto.generateEcP256Key()

            val parParams =
                Parameters.build {
                    append("client_id", CLIENT_ID)
                    append("redirect_uri", REDIRECT_URI)
                    append("response_type", "code")
                    append("code_challenge", codeChallenge)
                    append("code_challenge_method", "S256")
                    append("state", state)
                    append("scope", SCOPE)
                    if (cleanedHint != null) {
                        append("login_hint", cleanedHint)
                    }
                }

            val parResponse =
                executeWithDPoPRetry(
                    url = parEndpoint,
                    method = "POST",
                    key = ecKey,
                ) { dpopProof ->
                    httpClient.post(parEndpoint) {
                        header("DPoP", dpopProof)
                        setBody(FormDataContent(parParams))
                    }
                }

            if (!parResponse.status.isSuccess()) {
                val body = runCatching { parResponse.bodyAsText() }.getOrNull().orEmpty()
                throw AtProtoException(
                    message = parseOAuthError(body) ?: "Failed to start OAuth authorization (${parResponse.status.value})",
                    statusCode = parResponse.status.value,
                )
            }

            val parBody: OAuthParResponse = parResponse.body()
            pendingFlows[state] =
                OAuthPendingFlow(
                    state = state,
                    codeVerifier = codeVerifier,
                    key = ecKey,
                    issuer = serverMetadata.issuer,
                    tokenEndpoint = serverMetadata.tokenEndpoint,
                    authorizationEndpoint = serverMetadata.authorizationEndpoint,
                    expectedPdsUrl = discoveredPds,
                )

            val encodedClientId = URLEncoder.encode(CLIENT_ID, "UTF-8")
            val encodedRequestUri = URLEncoder.encode(parBody.requestUri, "UTF-8")
            return "${serverMetadata.authorizationEndpoint}?client_id=$encodedClientId&request_uri=$encodedRequestUri"
        }

        suspend fun completeAuthorization(callbackUri: String): UserSession {
            val uri = URI(callbackUri)
            val params = parseQueryParams(uri.rawQuery.orEmpty())
            val error = params["error"]
            if (!error.isNullOrBlank()) {
                val description = params["error_description"] ?: error
                throw AtProtoException(description)
            }

            val state = params["state"] ?: throw AtProtoException("Missing OAuth state")
            val code = params["code"] ?: throw AtProtoException("Missing OAuth authorization code")
            val iss = params["iss"]

            val pending =
                pendingFlows.remove(state)
                    ?: throw AtProtoException("OAuth state expired or invalid. Please try again.")

            if (!iss.isNullOrBlank() && normalizeBaseUrl(iss) != normalizeBaseUrl(pending.issuer)) {
                throw AtProtoException("OAuth issuer mismatch")
            }

            val tokenParams =
                Parameters.build {
                    append("grant_type", "authorization_code")
                    append("code", code)
                    append("redirect_uri", REDIRECT_URI)
                    append("client_id", CLIENT_ID)
                    append("code_verifier", pending.codeVerifier)
                }

            val tokenResponse =
                executeWithDPoPRetry(
                    url = pending.tokenEndpoint,
                    method = "POST",
                    key = pending.key,
                ) { dpopProof ->
                    httpClient.post(pending.tokenEndpoint) {
                        header("DPoP", dpopProof)
                        setBody(FormDataContent(tokenParams))
                    }
                }

            if (!tokenResponse.status.isSuccess()) {
                val body = runCatching { tokenResponse.bodyAsText() }.getOrNull().orEmpty()
                throw AtProtoException(
                    message = parseOAuthError(body) ?: "OAuth token exchange failed (${tokenResponse.status.value})",
                    statusCode = tokenResponse.status.value,
                )
            }

            val tokenBody: OAuthTokenResponse = tokenResponse.body()
            val verifiedIdentity =
                verifyDidAndPds(
                    did = tokenBody.sub,
                    expectedIssuer = pending.issuer,
                    fallbackPdsUrl = pending.expectedPdsUrl,
                )

            return UserSession(
                did = tokenBody.sub,
                handle = verifiedIdentity.handle ?: tokenBody.sub,
                accessJwt = tokenBody.accessToken,
                refreshJwt = tokenBody.refreshToken.orEmpty(),
                serviceUrl = verifiedIdentity.pdsUrl,
                authType = AuthType.OAUTH,
                oauthIssuer = pending.issuer,
                oauthTokenEndpoint = pending.tokenEndpoint,
                oauthDpopKey = pending.key,
            )
        }

        suspend fun refreshOAuthSession(session: UserSession): UserSession {
            val tokenEndpoint =
                session.oauthTokenEndpoint
                    ?: throw AtProtoException(
                        message = "Missing OAuth token endpoint",
                        reason = AtProtoErrorReason.SESSION_EXPIRED,
                    )
            val ecKey =
                session.oauthDpopKey
                    ?: throw AtProtoException(
                        message = "Missing OAuth DPoP key",
                        reason = AtProtoErrorReason.SESSION_EXPIRED,
                    )
            if (session.refreshJwt.isBlank()) {
                throw AtProtoException(
                    message = "Missing OAuth refresh token",
                    reason = AtProtoErrorReason.SESSION_EXPIRED,
                )
            }

            val refreshParams =
                Parameters.build {
                    append("grant_type", "refresh_token")
                    append("refresh_token", session.refreshJwt)
                    append("client_id", CLIENT_ID)
                }

            val response =
                executeWithDPoPRetry(
                    url = tokenEndpoint,
                    method = "POST",
                    key = ecKey,
                ) { dpopProof ->
                    httpClient.post(tokenEndpoint) {
                        header("DPoP", dpopProof)
                        setBody(FormDataContent(refreshParams))
                    }
                }

            if (!response.status.isSuccess()) {
                throw AtProtoException(
                    message = "Your session has expired. Please sign in again.",
                    statusCode = response.status.value,
                    reason = AtProtoErrorReason.SESSION_EXPIRED,
                )
            }

            val refreshed: OAuthTokenResponse = response.body()
            return session.copy(
                accessJwt = refreshed.accessToken,
                refreshJwt = refreshed.refreshToken ?: session.refreshJwt,
                isSessionExpired = false,
            )
        }

        private suspend fun executeWithDPoPRetry(
            url: String,
            method: String,
            key: OAuthEcKey,
            accessToken: String? = null,
            block: suspend (dpopProof: String) -> HttpResponse,
        ): HttpResponse {
            val firstNonce = getNonceForUrl(url)
            val firstProof =
                AtProtoOAuthCrypto.createDPoPProof(
                    key = key,
                    httpMethod = method,
                    url = url,
                    nonce = firstNonce,
                    accessToken = accessToken,
                )
            val firstResponse = block(firstProof)
            val returnedNonce = updateNonceForUrl(url, firstResponse)
            if (!firstResponse.status.isSuccess() && returnedNonce != null) {
                val rawError = runCatching { firstResponse.bodyAsText() }.getOrNull().orEmpty()
                if (rawError.contains("use_dpop_nonce", ignoreCase = true) || returnedNonce != firstNonce) {
                    val retryProof =
                        AtProtoOAuthCrypto.createDPoPProof(
                            key = key,
                            httpMethod = method,
                            url = url,
                            nonce = returnedNonce,
                            accessToken = accessToken,
                        )
                    val retryResponse = block(retryProof)
                    updateNonceForUrl(url, retryResponse)
                    return retryResponse
                }
            }
            return firstResponse
        }

        private suspend fun fetchProtectedResourceMetadata(pdsUrl: String): OAuthProtectedResourceMetadata {
            val response = httpClient.get("$pdsUrl/.well-known/oauth-protected-resource")
            if (!response.status.isSuccess()) {
                throw AtProtoException("Failed to fetch OAuth protected resource metadata (${response.status.value})")
            }
            return response.body()
        }

        private suspend fun fetchAuthorizationServerMetadata(authServerUrl: String): OAuthAuthorizationServerMetadata {
            val response = httpClient.get("$authServerUrl/.well-known/oauth-authorization-server")
            if (!response.status.isSuccess()) {
                throw AtProtoException("Failed to fetch OAuth authorization server metadata (${response.status.value})")
            }
            return response.body()
        }

        private suspend fun resolvePdsForHandle(handle: String): String? {
            return runCatching {
                val resolveResponse =
                    httpClient.get("https://bsky.social/xrpc/com.atproto.identity.resolveHandle") {
                        parameter("handle", handle)
                    }
                if (!resolveResponse.status.isSuccess()) return@runCatching null
                val did = resolveResponse.body<OAuthResolveHandleResponse>().did
                val doc = fetchDidDocument(did) ?: return@runCatching null
                doc.extractPdsUrl()?.let(::normalizeBaseUrl)
            }.getOrNull()
        }

        private data class VerifiedIdentity(
            val pdsUrl: String,
            val handle: String?,
        )

        private suspend fun verifyDidAndPds(
            did: String,
            expectedIssuer: String,
            fallbackPdsUrl: String,
        ): VerifiedIdentity {
            val doc = fetchDidDocument(did)
            val pdsUrl = doc?.extractPdsUrl()?.let(::normalizeBaseUrl) ?: fallbackPdsUrl
            val resourceMeta = runCatching { fetchProtectedResourceMetadata(pdsUrl) }.getOrNull()
            if (resourceMeta != null && resourceMeta.authorizationServers.isNotEmpty()) {
                val normalizedExpected = normalizeBaseUrl(expectedIssuer)
                val matches = resourceMeta.authorizationServers.any { normalizeBaseUrl(it) == normalizedExpected }
                if (!matches) {
                    throw AtProtoException("OAuth identity verification failed: authorization server mismatch")
                }
            }
            val handle =
                doc
                    ?.alsoKnownAs
                    ?.firstOrNull { it.startsWith("at://") }
                    ?.removePrefix("at://")
                    ?.takeIf { it.isNotBlank() }
            return VerifiedIdentity(pdsUrl = pdsUrl, handle = handle)
        }

        private suspend fun fetchDidDocument(did: String): DidDoc? {
            val url =
                when {
                    did.startsWith("did:plc:") -> {
                        "https://plc.directory/$did"
                    }

                    did.startsWith("did:web:") -> {
                        val host = did.removePrefix("did:web:")
                        "https://$host/.well-known/did.json"
                    }

                    else -> {
                        return null
                    }
                }
            return runCatching {
                val response = httpClient.get(url)
                if (response.status.isSuccess()) response.body<DidDoc>() else null
            }.getOrNull()
        }

        private fun parseOAuthError(rawBody: String): String? {
            val parsed = runCatching { json.decodeFromString<OAuthErrorResponse>(rawBody) }.getOrNull()
            return parsed?.errorDescription?.takeIf { it.isNotBlank() } ?: parsed?.error?.takeIf { it.isNotBlank() }
        }

        private fun normalizeBaseUrl(url: String): String {
            val trimmed = url.trim().trimEnd('/')
            return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
        }

        private fun originKey(url: String): String {
            val uri = URI(url)
            val scheme = uri.scheme?.lowercase() ?: "https"
            val host = uri.host?.lowercase().orEmpty()
            val port = uri.port
            return if (port == -1) "$scheme://$host" else "$scheme://$host:$port"
        }

        private fun parseQueryParams(rawQuery: String): Map<String, String> {
            if (rawQuery.isBlank()) return emptyMap()
            return rawQuery
                .split('&')
                .mapNotNull { part ->
                    val idx = part.indexOf('=')
                    if (idx <= 0) return@mapNotNull null
                    val key = java.net.URLDecoder.decode(part.substring(0, idx), "UTF-8")
                    val value = java.net.URLDecoder.decode(part.substring(idx + 1), "UTF-8")
                    key to value
                }.toMap()
        }
    }
