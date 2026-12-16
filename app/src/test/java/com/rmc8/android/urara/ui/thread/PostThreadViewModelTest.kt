package com.rmc8.android.urara.ui.thread

import androidx.lifecycle.SavedStateHandle
import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.fake.FakeSessionStore
import com.rmc8.android.urara.util.MainDispatcherRule
import com.rmc8.android.urara.util.cancelScopeForTest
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PostThreadViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            encodeDefaults = true
        }

    private fun threadJson(focusUri: String = "at://did:plc:2/app.bsky.feed.post/focus"): String =
        """
        {
          "thread": {
            "${"$"}type": "app.bsky.feed.defs#threadViewPost",
            "parent": {
              "${"$"}type": "app.bsky.feed.defs#threadViewPost",
              "parent": {
                "${"$"}type": "app.bsky.feed.defs#threadViewPost",
                "post": {
                  "uri": "at://did:plc:1/app.bsky.feed.post/root",
                  "cid": "cid-root",
                  "author": { "did": "did:plc:1", "handle": "root.bsky.social" },
                  "record": { "text": "root post", "createdAt": "2026-12-15T00:00:00Z" }
                }
              },
              "post": {
                "uri": "at://did:plc:1/app.bsky.feed.post/mid",
                "cid": "cid-mid",
                "author": { "did": "did:plc:1", "handle": "mid.bsky.social" },
                "record": { "text": "mid post", "createdAt": "2026-12-15T00:01:00Z" }
              }
            },
            "post": {
              "uri": "$focusUri",
              "cid": "cid-focus",
              "author": { "did": "did:plc:2", "handle": "focus.bsky.social" },
              "record": {
                "text": "focus post",
                "createdAt": "2026-12-15T00:02:00Z",
                "reply": {
                  "root": { "uri": "at://did:plc:1/app.bsky.feed.post/root", "cid": "cid-root" },
                  "parent": { "uri": "at://did:plc:1/app.bsky.feed.post/mid", "cid": "cid-mid" }
                }
              }
            },
            "replies": [
              {
                "${"$"}type": "app.bsky.feed.defs#threadViewPost",
                "post": {
                  "uri": "at://did:plc:3/app.bsky.feed.post/reply1",
                  "cid": "cid-reply1",
                  "author": { "did": "did:plc:3", "handle": "reply.bsky.social" },
                  "record": { "text": "nice post", "createdAt": "2026-12-15T00:03:00Z" }
                }
              },
              {
                "${"$"}type": "app.bsky.feed.defs#notFoundPost",
                "uri": "at://did:plc:4/app.bsky.feed.post/deleted"
              }
            ]
          }
        }
        """.trimIndent()

    @Test
    fun `loadThread parses parent chain in chronological order and ignores notFound replies`() =
        runTest {
            val engine =
                MockEngine {
                    respond(
                        content = threadJson(),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
            val sessionStore =
                FakeSessionStore(
                    UserSession("did:plc:me", "me.bsky.social", "acc", "ref", "https://pds.example"),
                )
            val client =
                AtProtoClient(
                    httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
                    sessionStore = sessionStore,
                    json = json,
                )

            val viewModel =
                PostThreadViewModel(
                    savedStateHandle = SavedStateHandle(mapOf("postUri" to "at://did:plc:2/app.bsky.feed.post/focus")),
                    atProtoClient = client,
                    sessionStore = sessionStore,
                    json = json,
                )

            val state = viewModel.uiState.first { !it.isLoading }
            assertEquals(2, state.parents.size)
            assertEquals("root post", state.parents[0].text)
            assertEquals("mid post", state.parents[1].text)
            assertNotNull(state.focusPost)
            assertEquals("focus post", state.focusPost?.text)
            assertEquals(1, state.replies.size)
            assertEquals("nice post", state.replies[0].text)
            viewModel.cancelScopeForTest()
        }

    @Test
    fun `sendReply preserves thread root and sets focus post as parent`() =
        runTest {
            var createRecordBody = ""
            val engine =
                MockEngine { request ->
                    val path = request.url.encodedPath
                    when {
                        path.endsWith("app.bsky.feed.getPostThread") -> {
                            respond(
                                content = threadJson(),
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        path.endsWith("com.atproto.repo.createRecord") -> {
                            createRecordBody = (request.body as TextContent).text
                            respond(
                                content = """{"uri":"at://did:plc:me/app.bsky.feed.post/new","cid":"cid-new"}""",
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        else -> {
                            error("Unexpected request: $path")
                        }
                    }
                }
            val sessionStore =
                FakeSessionStore(
                    UserSession("did:plc:me", "me.bsky.social", "acc", "ref", "https://pds.example"),
                )
            val client =
                AtProtoClient(
                    httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
                    sessionStore = sessionStore,
                    json = json,
                )
            val viewModel =
                PostThreadViewModel(
                    savedStateHandle = SavedStateHandle(mapOf("postUri" to "at://did:plc:2/app.bsky.feed.post/focus")),
                    atProtoClient = client,
                    sessionStore = sessionStore,
                    json = json,
                )
            viewModel.uiState.first { !it.isLoading }

            var callbackCalled = false
            viewModel.sendReply("返信テスト") { callbackCalled = true }
            viewModel.uiState.first { !it.isSendingReply && callbackCalled }

            assertTrue(createRecordBody.contains(""""text":"返信テスト""""))
            assertTrue(createRecordBody.contains(""""uri":"at://did:plc:1/app.bsky.feed.post/root""""))
            assertTrue(createRecordBody.contains(""""uri":"at://did:plc:2/app.bsky.feed.post/focus""""))
            viewModel.cancelScopeForTest()
        }

    @Test
    fun `threadgate without allow rules disables replies`() =
        runTest {
            var createCalled = false
            val engine =
                MockEngine { request ->
                    val path = request.url.encodedPath
                    val jsonHeaders = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                    when {
                        path.endsWith("app.bsky.feed.getPostThread") -> {
                            respond(
                                content = threadJson(),
                                status = HttpStatusCode.OK,
                                headers = jsonHeaders,
                            )
                        }

                        path.endsWith("com.atproto.repo.getRecord") -> {
                            respond(
                                content =
                                    """
                                    {"uri":"at://did:plc:2/app.bsky.feed.threadgate/focus","cid":"cid-gate",
                                    "value":{"${'$'}type":"app.bsky.feed.threadgate","post":"at://did:plc:2/app.bsky.feed.post/focus",
                                    "allow":[],"createdAt":"2026-12-15T00:00:00Z"}}
                                    """.trimIndent(),
                                status = HttpStatusCode.OK,
                                headers = jsonHeaders,
                            )
                        }

                        path.endsWith("com.atproto.repo.createRecord") -> {
                            createCalled = true
                            respond(
                                content = """{"uri":"at://did:plc:me/app.bsky.feed.post/new","cid":"cid-new"}""",
                                status = HttpStatusCode.OK,
                                headers = jsonHeaders,
                            )
                        }

                        else -> {
                            error("Unexpected request: $path")
                        }
                    }
                }
            val sessionStore =
                FakeSessionStore(
                    UserSession("did:plc:me", "me.bsky.social", "acc", "ref", "https://pds.example"),
                )
            val client =
                AtProtoClient(
                    httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
                    sessionStore = sessionStore,
                    json = json,
                )
            val viewModel =
                PostThreadViewModel(
                    savedStateHandle = SavedStateHandle(mapOf("postUri" to "at://did:plc:2/app.bsky.feed.post/focus")),
                    atProtoClient = client,
                    sessionStore = sessionStore,
                    json = json,
                )

            val state = viewModel.uiState.first { !it.isLoading }
            assertFalse(state.canReply)

            var callbackCalled = false
            viewModel.sendReply("blocked reply") { callbackCalled = true }
            assertFalse(createCalled)
            assertFalse(callbackCalled)
            viewModel.cancelScopeForTest()
        }
}
