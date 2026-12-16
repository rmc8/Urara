package com.rmc8.android.urara.data.remote.oauth

import com.rmc8.android.urara.data.local.AuthType
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.fake.FakeSessionStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI
import java.util.Base64

class AtProtoOAuthClientTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val base64UrlDecoder = Base64.getUrlDecoder()

    @Test
    fun `normalizeHtu strips query fragment and default ports`() {
        assertEquals(
            "https://bsky.social/xrpc/com.atproto.repo.createRecord",
            AtProtoOAuthCrypto.normalizeHtu("HTTPS://Bsky.Social:443/xrpc/com.atproto.repo.createRecord?foo=bar#frag"),
        )
        assertEquals(
            "https://pds.example.com:8443/oauth/token",
            AtProtoOAuthCrypto.normalizeHtu("https://pds.example.com:8443/oauth/token?x=1"),
        )
    }

    @Test
    fun `createDPoPProof produces valid ES256 header payload and ath`() {
        val key = AtProtoOAuthCrypto.generateEcP256Key()
        val jwt =
            AtProtoOAuthCrypto.createDPoPProof(
                key = key,
                httpMethod = "POST",
                url = "https://pds.example.com/xrpc/com.atproto.repo.createRecord?foo=1",
                nonce = "server-nonce-1",
                accessToken = "my-access-token",
                nowEpochSeconds = 1_700_000_000L,
            )
        val parts = jwt.split(".")
        assertEquals(3, parts.size)

        val headerJson = json.parseToJsonElement(String(base64UrlDecoder.decode(parts[0]))).jsonObject
        assertEquals("dpop+jwt", headerJson["typ"]?.jsonPrimitive?.content)
        assertEquals("ES256", headerJson["alg"]?.jsonPrimitive?.content)
        assertEquals(
            "P-256",
            headerJson["jwk"]
                ?.jsonObject
                ?.get("crv")
                ?.jsonPrimitive
                ?.content,
        )

        val payloadJson = json.parseToJsonElement(String(base64UrlDecoder.decode(parts[1]))).jsonObject
        assertEquals("POST", payloadJson["htm"]?.jsonPrimitive?.content)
        assertEquals(
            "https://pds.example.com/xrpc/com.atproto.repo.createRecord",
            payloadJson["htu"]?.jsonPrimitive?.content,
        )
        assertEquals("server-nonce-1", payloadJson["nonce"]?.jsonPrimitive?.content)
        assertEquals(
            AtProtoOAuthCrypto.computeAccessTokenHash("my-access-token"),
            payloadJson["ath"]?.jsonPrimitive?.content,
        )
        assertEquals(64, base64UrlDecoder.decode(parts[2]).size)
    }

    @Test
    fun `full OAuth PAR callback token exchange and DPoP PDS request`() =
        runTest {
            var parCalls = 0
            var capturedPdsAuthHeader: String? = null
            var capturedPdsDpopHeader: String? = null

            val engine =
                MockEngine { request ->
                    val path = request.url.encodedPath
                    val host = request.url.host
                    when {
                        host == "pds.example" && path == "/.well-known/oauth-protected-resource" -> {
                            respond(
                                content = """{"resource":"https://pds.example","authorization_servers":["https://auth.example"]}""",
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        host == "auth.example" && path == "/.well-known/oauth-authorization-server" -> {
                            respond(
                                content =
                                    """
                                    {
                                      "issuer":"https://auth.example",
                                      "authorization_endpoint":"https://auth.example/oauth/authorize",
                                      "token_endpoint":"https://auth.example/oauth/token",
                                      "pushed_authorization_request_endpoint":"https://auth.example/oauth/par"
                                    }
                                    """.trimIndent(),
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        host == "auth.example" && path == "/oauth/par" -> {
                            parCalls++
                            if (parCalls == 1) {
                                respond(
                                    content = """{"error":"use_dpop_nonce"}""",
                                    status = HttpStatusCode.BadRequest,
                                    headers =
                                        headersOf(
                                            HttpHeaders.ContentType to listOf(ContentType.Application.Json.toString()),
                                            "DPoP-Nonce" to listOf("par-nonce-1"),
                                        ),
                                )
                            } else {
                                respond(
                                    content = """{"request_uri":"urn:ietf:params:oauth:request_uri:abc","expires_in":60}""",
                                    status = HttpStatusCode.Created,
                                    headers =
                                        headersOf(
                                            HttpHeaders.ContentType to listOf(ContentType.Application.Json.toString()),
                                            "DPoP-Nonce" to listOf("par-nonce-2"),
                                        ),
                                )
                            }
                        }

                        host == "auth.example" && path == "/oauth/token" -> {
                            respond(
                                content =
                                    """
                                    {
                                      "access_token":"oauth-access-1",
                                      "refresh_token":"oauth-refresh-1",
                                      "token_type":"DPoP",
                                      "expires_in":3600,
                                      "sub":"did:plc:oauthuser",
                                      "scope":"atproto transition:generic"
                                    }
                                    """.trimIndent(),
                                status = HttpStatusCode.OK,
                                headers =
                                    headersOf(
                                        HttpHeaders.ContentType to listOf(ContentType.Application.Json.toString()),
                                        "DPoP-Nonce" to listOf("token-nonce-1"),
                                    ),
                            )
                        }

                        host == "plc.directory" && path == "/did:plc:oauthuser" -> {
                            respond(
                                content =
                                    """
                                    {
                                      "id":"did:plc:oauthuser",
                                      "alsoKnownAs":["at://alice.example"],
                                      "service":[{"id":"#atproto_pds","type":"AtprotoPersonalDataServer","serviceEndpoint":"https://pds.example"}]
                                    }
                                    """.trimIndent(),
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        host == "pds.example" && path == "/xrpc/com.atproto.repo.createRecord" -> {
                            capturedPdsAuthHeader = request.headers[HttpHeaders.Authorization]
                            capturedPdsDpopHeader = request.headers["DPoP"]
                            respond(
                                content = """{"uri":"at://did:plc:oauthuser/app.bsky.feed.post/1","cid":"bafy1"}""",
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        else -> {
                            error("Unexpected request: $host$path")
                        }
                    }
                }

            val httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } }
            val oauthClient = AtProtoOAuthClient(httpClient, json)
            val authUrl = oauthClient.startAuthorization("https://pds.example", "alice.example")
            assertEquals(2, parCalls)
            assertTrue(authUrl.startsWith("https://auth.example/oauth/authorize?"))

            val stateField = oauthClient.javaClass.getDeclaredField("pendingFlows").apply { isAccessible = true }

            @Suppress("UNCHECKED_CAST")
            val pendingMap = stateField.get(oauthClient) as Map<String, OAuthPendingFlow>
            val state = pendingMap.keys.single()

            val callbackUri = "com.rmc-8.urara:/oauth/callback?code=auth-code-1&state=$state&iss=${URI("https://auth.example")}"
            val session = oauthClient.completeAuthorization(callbackUri)
            assertEquals(AuthType.OAUTH, session.authType)
            assertEquals("did:plc:oauthuser", session.did)
            assertEquals("alice.example", session.handle)
            assertEquals("https://pds.example", session.serviceUrl)
            assertNotNull(session.oauthDpopKey)

            val sessionStore = FakeSessionStore(session)
            val atProtoClient = AtProtoClient(httpClient, sessionStore, json, oauthClient)
            atProtoClient.createPost(text = "Hello OAuth")

            assertEquals("DPoP oauth-access-1", capturedPdsAuthHeader)
            assertNotNull(capturedPdsDpopHeader)
        }

    @Test
    fun `startAuthorization falls back to authorization-server when protected-resource is 404`() =
        runTest {
            val engine =
                MockEngine { request ->
                    val path = request.url.encodedPath
                    when (path) {
                        "/.well-known/oauth-protected-resource" -> {
                            respond(
                                content = "Not Found",
                                status = HttpStatusCode.NotFound,
                            )
                        }

                        "/.well-known/oauth-authorization-server" -> {
                            respond(
                                content =
                                    """
                                    {
                                      "issuer":"https://bsky.social",
                                      "authorization_endpoint":"https://bsky.social/oauth/authorize",
                                      "token_endpoint":"https://bsky.social/oauth/token",
                                      "pushed_authorization_request_endpoint":"https://bsky.social/oauth/par"
                                    }
                                    """.trimIndent(),
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        "/oauth/par" -> {
                            respond(
                                content = """{"request_uri":"urn:ietf:params:oauth:request_uri:entryway","expires_in":60}""",
                                status = HttpStatusCode.Created,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        else -> {
                            error("Unexpected request: $path")
                        }
                    }
                }
            val httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } }
            val oauthClient = AtProtoOAuthClient(httpClient, json)
            val authUrl = oauthClient.startAuthorization("https://bsky.social", loginHint = "")
            assertTrue(authUrl.startsWith("https://bsky.social/oauth/authorize?"))
        }
}
