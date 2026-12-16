package com.rmc8.android.urara.ui.thread

import androidx.lifecycle.SavedStateHandle
import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.fake.FakeSessionStore
import com.rmc8.android.urara.util.MainDispatcherRule
import com.rmc8.android.urara.util.cancelScopeForTest
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class PostQuotesViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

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

    private fun postJson(
        id: String,
        text: String,
    ) = """
        {
          "uri": "at://did:plc:a/app.bsky.feed.post/$id",
          "cid": "cid-$id",
          "author": {"did": "did:plc:a", "handle": "a.bsky.social"},
          "record": {"text": "$text", "createdAt": "2026-12-15T00:00:00Z"}
        }
        """.trimIndent()

    @Test
    fun `loads quotes paginates without duplicates and toggles like`() =
        runTest {
            val engine =
                MockEngine { request ->
                    val path = request.url.encodedPath
                    when {
                        path.endsWith("app.bsky.feed.getQuotes") -> {
                            val cursor = request.url.parameters["cursor"]
                            if (cursor == null) {
                                ok(
                                    """
                                    {
                                      "cursor": "page-2",
                                      "posts": [${postJson("1", "first")}, ${postJson("2", "second")}]
                                    }
                                    """.trimIndent(),
                                )
                            } else {
                                assertEquals("page-2", cursor)
                                ok(
                                    """
                                    {
                                      "posts": [${postJson("2", "second")}, ${postJson("3", "third")}]
                                    }
                                    """.trimIndent(),
                                )
                            }
                        }

                        path.endsWith("com.atproto.repo.createRecord") -> {
                            ok(
                                """{"uri":"at://did:plc:me/app.bsky.feed.like/l1","cid":"lcid"}""",
                            )
                        }

                        else -> {
                            error("Unexpected request: $path")
                        }
                    }
                }
            val sessionStore = FakeSessionStore(testSession())
            val client =
                AtProtoClient(
                    httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
                    sessionStore = sessionStore,
                    json = json,
                )
            val viewModel =
                PostQuotesViewModel(
                    savedStateHandle = SavedStateHandle(mapOf("postUri" to "at://did:plc:a/app.bsky.feed.post/root")),
                    atProtoClient = client,
                    sessionStore = sessionStore,
                )

            val loaded = viewModel.uiState.first { !it.isLoading }
            assertEquals(listOf("first", "second"), loaded.posts.map { it.text })
            assertEquals("page-2", loaded.cursor)
            assertEquals("did:plc:me", loaded.currentUserDid)

            viewModel.loadMore()
            val paged = viewModel.uiState.first { !it.isLoadingMore && it.posts.size == 3 }
            assertEquals(listOf("first", "second", "third"), paged.posts.map { it.text })
            assertNull(paged.cursor)

            viewModel.toggleLike(paged.posts.first())
            val liked =
                viewModel.uiState.first {
                    it.posts.first().viewerLikeUri == "at://did:plc:me/app.bsky.feed.like/l1"
                }
            assertEquals(1, liked.posts.first().likeCount)
            viewModel.cancelScopeForTest()
        }
}
