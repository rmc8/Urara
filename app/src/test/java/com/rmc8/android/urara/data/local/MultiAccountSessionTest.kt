package com.rmc8.android.urara.data.local

import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.AtProtoErrorReason
import com.rmc8.android.urara.data.remote.AtProtoException
import com.rmc8.android.urara.fake.FakeSessionStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiAccountSessionTest {
    private val json = Json { ignoreUnknownKeys = true }

    private fun account(
        did: String,
        handle: String,
        accessJwt: String = "access-$did",
        refreshJwt: String = "refresh-$did",
    ) = UserSession(
        did = did,
        handle = handle,
        accessJwt = accessJwt,
        refreshJwt = refreshJwt,
        serviceUrl = "https://bsky.social",
    )

    @Test
    fun switchAndRemoveAccountsUpdatesActiveSessionAndFlow() =
        runTest {
            val store = FakeSessionStore(account("did:plc:one", "one.bsky.social"))
            val second = account("did:plc:two", "two.bsky.social")
            store.saveSession(second)

            assertEquals(2, store.getAccounts().size)
            assertEquals("did:plc:two", store.getSession()?.did)
            assertEquals("did:plc:two", store.sessionFlow.first()?.did)

            assertTrue(store.switchAccount("did:plc:one"))
            assertEquals("did:plc:one", store.getSession()?.did)
            assertEquals("did:plc:one", store.sessionFlow.first()?.did)

            assertFalse(store.switchAccount("did:plc:missing"))

            store.updateAccountProfile("did:plc:two", displayName = "Account Two", avatarUrl = "https://cdn/2.png")
            assertEquals("Account Two", store.getAccount("did:plc:two")?.displayName)

            store.removeAccount("did:plc:one")
            assertEquals(1, store.getAccounts().size)
            assertEquals("did:plc:two", store.getSession()?.did)

            store.clear()
            assertTrue(store.getAccounts().isEmpty())
            assertNull(store.getSession())
        }

    @Test
    fun createPostWithTargetAccountDidUsesTargetTokenAndRepoWithoutSwitchingActive() =
        runTest {
            val store = FakeSessionStore(account("did:plc:primary", "primary.bsky.social"))
            store.saveSession(account("did:plc:secondary", "secondary.bsky.social"))
            assertTrue(store.switchAccount("did:plc:primary"))

            var capturedAuthHeader: String? = null
            var capturedRepo: String? = null
            val engine =
                MockEngine { request ->
                    when (request.url.encodedPath) {
                        "/xrpc/com.atproto.repo.createRecord" -> {
                            capturedAuthHeader = request.headers[HttpHeaders.Authorization]
                            val bodyText = (request.body as TextContent).text
                            capturedRepo =
                                json
                                    .parseToJsonElement(bodyText)
                                    .jsonObject["repo"]
                                    ?.jsonPrimitive
                                    ?.content
                            respond(
                                content = """{"uri":"at://did:plc:secondary/app.bsky.feed.post/1","cid":"bafy1"}""",
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        else -> {
                            error("Unexpected request: ${request.url.encodedPath}")
                        }
                    }
                }
            val client =
                AtProtoClient(
                    httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
                    sessionStore = store,
                    json = json,
                )

            val response =
                client.createPost(
                    text = "Posting from secondary",
                    accountDid = "did:plc:secondary",
                )

            assertEquals("at://did:plc:secondary/app.bsky.feed.post/1", response.uri)
            assertEquals("Bearer access-did:plc:secondary", capturedAuthHeader)
            assertEquals("did:plc:secondary", capturedRepo)
            // Active session remains primary
            assertEquals("did:plc:primary", store.getSession()?.did)
        }

    @Test
    fun failedRefreshMarksAccountExpiredWithoutRemovingIt() =
        runTest {
            val store = FakeSessionStore(account("did:plc:primary", "primary.bsky.social"))
            store.saveSession(account("did:plc:secondary", "secondary.bsky.social"))
            assertTrue(store.switchAccount("did:plc:primary"))

            val engine =
                MockEngine { request ->
                    when (request.url.encodedPath) {
                        "/xrpc/com.atproto.repo.createRecord" -> {
                            respond(
                                content = """{"error":"ExpiredToken","message":"Token has expired"}""",
                                status = HttpStatusCode.BadRequest,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        "/xrpc/com.atproto.server.refreshSession" -> {
                            respond(
                                content = """{"error":"ExpiredToken","message":"Refresh token expired"}""",
                                status = HttpStatusCode.BadRequest,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        else -> {
                            error("Unexpected request: ${request.url.encodedPath}")
                        }
                    }
                }
            val client =
                AtProtoClient(
                    httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
                    sessionStore = store,
                    json = json,
                )

            val exception =
                runCatching {
                    client.createPost(text = "Hello", accountDid = "did:plc:secondary")
                }.exceptionOrNull() as? AtProtoException

            assertEquals(AtProtoErrorReason.SESSION_EXPIRED, exception?.reason)
            val secondary = store.getAccount("did:plc:secondary")
            assertTrue(secondary?.isSessionExpired == true)
            assertEquals("secondary.bsky.social", secondary?.handle)
            assertEquals("did:plc:primary", store.getSession()?.did)
        }
}
