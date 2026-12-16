package com.rmc8.android.urara.data.remote

import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.fake.FakeSessionStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AtProtoClientListThreadTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            encodeDefaults = true
        }

    private fun testSession() =
        UserSession(
            did = "did:plc:me",
            handle = "me.bsky.social",
            accessJwt = "acc",
            refreshJwt = "ref",
            serviceUrl = "https://pds.example",
        )

    private fun MockRequestHandleScope.ok(content: String) =
        respond(
            content = content,
            status = HttpStatusCode.OK,
            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
        )

    private fun client(engine: MockEngine): AtProtoClient =
        AtProtoClient(
            httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
            sessionStore = FakeSessionStore(testSession()),
            json = json,
        )

    @Test
    fun `createList writes a graph list record`() =
        runTest {
            var body = ""
            val engine =
                MockEngine { request ->
                    assertTrue(request.url.encodedPath.endsWith("com.atproto.repo.createRecord"))
                    body = (request.body as TextContent).text
                    ok("""{"uri":"at://did:plc:me/app.bsky.graph.list/new","cid":"cid-new"}""")
                }

            val created =
                client(engine).createList(
                    name = "  Friends  ",
                    description = "  My list  ",
                )

            assertEquals("at://did:plc:me/app.bsky.graph.list/new", created.uri)
            assertTrue(body.contains(""""${"$"}type":"app.bsky.graph.list""""))
            assertTrue(body.contains(""""purpose":"app.bsky.graph.defs#curatelist""""))
            assertTrue(body.contains(""""name":"Friends""""))
            assertTrue(body.contains(""""description":"My list""""))
            assertTrue(body.contains(""""createdAt":""""))
        }

    @Test
    fun `updateList preserves createdAt and clears blank description`() =
        runTest {
            var putBody = ""
            val engine =
                MockEngine { request ->
                    val path = request.url.encodedPath
                    when {
                        path.endsWith("com.atproto.repo.getRecord") -> {
                            ok(
                                """
                                {
                                  "uri": "at://did:plc:me/app.bsky.graph.list/l1",
                                  "cid": "old-cid",
                                  "value": {
                                    "${"$"}type": "app.bsky.graph.list",
                                    "purpose": "app.bsky.graph.defs#curatelist",
                                    "name": "Old",
                                    "description": "Old description",
                                    "createdAt": "2026-01-01T00:00:00Z"
                                  }
                                }
                                """.trimIndent(),
                            )
                        }

                        path.endsWith("com.atproto.repo.putRecord") -> {
                            putBody = (request.body as TextContent).text
                            ok("""{"uri":"at://did:plc:me/app.bsky.graph.list/l1","cid":"new-cid"}""")
                        }

                        else -> {
                            error("Unexpected request: $path")
                        }
                    }
                }

            client(engine).updateList(
                listUri = "at://did:plc:me/app.bsky.graph.list/l1",
                name = "Renamed",
                purpose = "app.bsky.graph.defs#modlist",
                description = "   ",
            )

            assertTrue(putBody.contains(""""name":"Renamed""""))
            assertTrue(putBody.contains(""""purpose":"app.bsky.graph.defs#modlist""""))
            assertTrue(putBody.contains(""""createdAt":"2026-01-01T00:00:00Z""""))
            assertTrue(!putBody.contains(""""description""""))
            assertTrue(putBody.contains(""""swapRecord":"old-cid""""))
        }

    @Test
    fun `deleteList removes the graph list record`() =
        runTest {
            var body = ""
            val engine =
                MockEngine { request ->
                    assertTrue(request.url.encodedPath.endsWith("com.atproto.repo.deleteRecord"))
                    body = (request.body as TextContent).text
                    ok("{}")
                }

            client(engine).deleteList("at://did:plc:me/app.bsky.graph.list/l1")

            assertTrue(body.contains(""""collection":"app.bsky.graph.list""""))
            assertTrue(body.contains(""""rkey":"l1""""))
        }

    @Test
    fun `muteThread and unmuteThread send the root uri`() =
        runTest {
            val paths = mutableListOf<String>()
            val bodies = mutableListOf<String>()
            val engine =
                MockEngine { request ->
                    paths += request.url.encodedPath
                    bodies += (request.body as TextContent).text
                    ok("{}")
                }
            val client = client(engine)

            client.muteThread("at://did:plc:me/app.bsky.feed.post/root")
            client.unmuteThread("at://did:plc:me/app.bsky.feed.post/root")

            assertTrue(paths[0].endsWith("app.bsky.graph.muteThread"))
            assertTrue(paths[1].endsWith("app.bsky.graph.unmuteThread"))
            assertTrue(bodies.all { it.contains(""""root":"at://did:plc:me/app.bsky.feed.post/root"""") })
        }

    @Test
    fun `hidePost appends uri to existing hiddenPostsPref`() =
        runTest {
            var putBody = ""
            val engine =
                MockEngine { request ->
                    val path = request.url.encodedPath
                    when {
                        path.endsWith("app.bsky.actor.getPreferences") -> {
                            ok(
                                """
                                {
                                  "preferences": [
                                    {
                                      "${"$"}type": "app.bsky.actor.defs#hiddenPostsPref",
                                      "items": ["at://did:plc:me/app.bsky.feed.post/old"]
                                    }
                                  ]
                                }
                                """.trimIndent(),
                            )
                        }

                        path.endsWith("app.bsky.actor.putPreferences") -> {
                            putBody = (request.body as TextContent).text
                            ok("{}")
                        }

                        else -> {
                            error("Unexpected request: $path")
                        }
                    }
                }

            val hidden = client(engine).hidePost("at://did:plc:me/app.bsky.feed.post/new")

            assertNotNull(hidden)
            assertEquals(
                setOf(
                    "at://did:plc:me/app.bsky.feed.post/old",
                    "at://did:plc:me/app.bsky.feed.post/new",
                ),
                hidden,
            )
            assertTrue(putBody.contains("app.bsky.actor.defs#hiddenPostsPref"))
            assertTrue(putBody.contains("at://did:plc:me/app.bsky.feed.post/old"))
            assertTrue(putBody.contains("at://did:plc:me/app.bsky.feed.post/new"))
        }
}
