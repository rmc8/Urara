package com.rmc8.android.urara.data.remote

import com.rmc8.android.urara.data.local.UserSession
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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class AtProtoClientTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            encodeDefaults = true
        }

    @Test
    fun `createSession extracts PDS URL from didDoc`() =
        runTest {
            val engine =
                MockEngine { request ->
                    assertEquals("https://bsky.social/xrpc/com.atproto.server.createSession", request.url.toString())
                    respond(
                        content =
                            """
                            {
                              "did": "did:plc:123",
                              "handle": "alice.bsky.social",
                              "accessJwt": "acc1",
                              "refreshJwt": "ref1",
                              "didDoc": {
                                "service": [
                                  {
                                    "id": "#atproto_pds",
                                    "type": "AtprotoPersonalDataServer",
                                    "serviceEndpoint": "https://morel.us-east.host.bsky.network/"
                                  }
                                ]
                              }
                            }
                            """.trimIndent(),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
            val client =
                AtProtoClient(
                    httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
                    sessionStore = FakeSessionStore(),
                    json = json,
                )

            val response = client.createSession("bsky.social", "alice.bsky.social", "app-pass")
            assertEquals("https://morel.us-east.host.bsky.network", response.didDoc?.extractPdsUrl())
        }

    @Test
    fun `concurrent 401 responses trigger refreshSession only once`() =
        runTest {
            val refreshCount = AtomicInteger(0)
            val engine =
                MockEngine { request ->
                    val path = request.url.encodedPath
                    val authHeader = request.headers[HttpHeaders.Authorization]
                    when {
                        path.endsWith("com.atproto.server.refreshSession") -> {
                            val count = refreshCount.incrementAndGet()
                            respond(
                                content =
                                    """
                                    {
                                      "did": "did:plc:123",
                                      "handle": "alice.bsky.social",
                                      "accessJwt": "new-access-$count",
                                      "refreshJwt": "new-refresh-$count"
                                    }
                                    """.trimIndent(),
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        authHeader == "Bearer old-access" -> {
                            respond(
                                content = """{"error":"ExpiredToken","message":"Token expired"}""",
                                status = HttpStatusCode.Unauthorized,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        else -> {
                            respond(
                                content = """{"feed":[],"cursor":"next-1"}""",
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }
                    }
                }

            val sessionStore =
                FakeSessionStore(
                    UserSession(
                        did = "did:plc:123",
                        handle = "alice.bsky.social",
                        accessJwt = "old-access",
                        refreshJwt = "old-refresh",
                        serviceUrl = "https://pds.example",
                    ),
                )
            val client =
                AtProtoClient(
                    httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
                    sessionStore = sessionStore,
                    json = json,
                )

            val results =
                listOf(
                    async { client.getTimeline() },
                    async { client.getTimeline() },
                ).awaitAll()

            assertEquals(1, refreshCount.get())
            assertEquals("next-1", results[0].cursor)
            assertEquals("next-1", results[1].cursor)
            assertEquals("new-access-1", sessionStore.getSession()?.accessJwt)
        }

    @Test
    fun `concurrent 400 ExpiredToken responses trigger refreshSession only once`() =
        runTest {
            val refreshCount = AtomicInteger(0)
            val engine =
                MockEngine { request ->
                    val path = request.url.encodedPath
                    val authHeader = request.headers[HttpHeaders.Authorization]
                    when {
                        path.endsWith("com.atproto.server.refreshSession") -> {
                            val count = refreshCount.incrementAndGet()
                            respond(
                                content =
                                    """
                                    {
                                      "did": "did:plc:123",
                                      "handle": "alice.bsky.social",
                                      "accessJwt": "new-access-$count",
                                      "refreshJwt": "new-refresh-$count"
                                    }
                                    """.trimIndent(),
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        authHeader == "Bearer old-access" -> {
                            respond(
                                content = """{"error":"ExpiredToken","message":"Token has expired"}""",
                                status = HttpStatusCode.BadRequest,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        else -> {
                            respond(
                                content = """{"feed":[],"cursor":"next-400"}""",
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }
                    }
                }

            val sessionStore =
                FakeSessionStore(
                    UserSession(
                        did = "did:plc:123",
                        handle = "alice.bsky.social",
                        accessJwt = "old-access",
                        refreshJwt = "old-refresh",
                        serviceUrl = "https://pds.example",
                    ),
                )
            val client =
                AtProtoClient(
                    httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
                    sessionStore = sessionStore,
                    json = json,
                )

            val results =
                listOf(
                    async { client.getTimeline() },
                    async { client.getTimeline() },
                ).awaitAll()

            assertEquals(1, refreshCount.get())
            assertEquals("next-400", results[0].cursor)
            assertEquals("next-400", results[1].cursor)
            assertEquals("new-access-1", sessionStore.getSession()?.accessJwt)
        }
}
