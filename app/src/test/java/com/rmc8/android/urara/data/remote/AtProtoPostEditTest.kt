package com.rmc8.android.urara.data.remote

import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.data.remote.model.ByteSlice
import com.rmc8.android.urara.data.remote.model.Facet
import com.rmc8.android.urara.fake.FakeSessionStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AtProtoPostEditTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            encodeDefaults = true
        }

    @Test
    fun `editPost updates text and facets while preserving other record fields`() =
        runTest {
            val putBodies = mutableListOf<String>()
            val engine =
                MockEngine { request ->
                    val headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                    if (request.method == HttpMethod.Get) {
                        respond(
                            content =
                                """
                                {
                                  "uri": "at://did:plc:me/app.bsky.feed.post/3k",
                                  "cid": "cidold",
                                  "value": {
                                    "${"$"}type": "app.bsky.feed.post",
                                    "text": "old",
                                    "langs": ["ja"],
                                    "createdAt": "2026-12-15T00:00:00Z",
                                    "reply": {
                                      "root": {"uri": "at://did:plc:other/app.bsky.feed.post/root", "cid": "rootcid"},
                                      "parent": {"uri": "at://did:plc:other/app.bsky.feed.post/parent", "cid": "parentcid"}
                                    }
                                  }
                                }
                                """.trimIndent(),
                            status = HttpStatusCode.OK,
                            headers = headers,
                        )
                    } else {
                        putBodies += (request.body as TextContent).text
                        respond(
                            content = """{"uri":"at://did:plc:me/app.bsky.feed.post/3k","cid":"cidnew"}""",
                            status = HttpStatusCode.OK,
                            headers = headers,
                        )
                    }
                }
            val sessionStore =
                FakeSessionStore(
                    UserSession(
                        did = "did:plc:me",
                        handle = "me.bsky.social",
                        accessJwt = "acc",
                        refreshJwt = "ref",
                        serviceUrl = "https://bsky.social",
                    ),
                )
            val client =
                AtProtoClient(
                    httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
                    sessionStore = sessionStore,
                    json = json,
                )

            val facets =
                listOf(
                    Facet(
                        index = ByteSlice(byteStart = 0, byteEnd = 5),
                        features =
                            listOf(
                                buildJsonObject {
                                    put($$"$type", JsonPrimitive("app.bsky.richtext.facet#link"))
                                    put("uri", JsonPrimitive("https://example.com"))
                                },
                            ),
                    ),
                )

            val result =
                client.editPost(
                    postUri = "at://did:plc:me/app.bsky.feed.post/3k",
                    text = "hello",
                    facets = facets,
                )

            assertEquals("cidnew", result.cid)
            val body = putBodies.single()
            assertTrue(body, body.contains("\"text\":\"hello\""))
            assertTrue(body, body.contains("\"swapRecord\":\"cidold\""))
            assertTrue(body, body.contains("\"langs\":[\"ja\"]"))
            assertTrue(body, body.contains("\"createdAt\":\"2026-12-15T00:00:00Z\""))
            assertTrue(body, body.contains("\"uri\":\"https://example.com\""))
        }

    @Test
    fun `editPost rejects another account's post`() =
        runTest {
            val engine =
                MockEngine {
                    respond(
                        content = "{}",
                        status = HttpStatusCode.OK,
                    )
                }
            val sessionStore =
                FakeSessionStore(
                    UserSession(
                        did = "did:plc:me",
                        handle = "me.bsky.social",
                        accessJwt = "acc",
                        refreshJwt = "ref",
                        serviceUrl = "https://bsky.social",
                    ),
                )
            val client =
                AtProtoClient(
                    httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
                    sessionStore = sessionStore,
                    json = json,
                )

            val failure =
                runCatching {
                    client.editPost(
                        postUri = "at://did:plc:other/app.bsky.feed.post/3k",
                        text = "hello",
                    )
                }.exceptionOrNull()

            assertTrue(failure is AtProtoException)
        }
}
