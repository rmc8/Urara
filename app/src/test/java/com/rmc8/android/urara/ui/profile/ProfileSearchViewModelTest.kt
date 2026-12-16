package com.rmc8.android.urara.ui.profile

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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ProfileSearchViewModelTest {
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
          "uri": "at://did:plc:bob/app.bsky.feed.post/$id",
          "cid": "cid-$id",
          "author": {"did": "did:plc:bob", "handle": "bob.bsky.social"},
          "record": {"text": "$text", "createdAt": "2026-12-15T00:00:00Z"}
        }
        """.trimIndent()

    @Test
    fun `search sends author filter and paginates without duplicates`() =
        runTest {
            var searchCalls = 0
            val engine =
                MockEngine { request ->
                    assertTrue(request.url.encodedPath.endsWith("app.bsky.feed.searchPosts"))
                    assertEquals("bob.bsky.social", request.url.parameters["author"])
                    assertEquals("latest", request.url.parameters["sort"])
                    searchCalls++
                    when (request.url.parameters["cursor"]) {
                        null -> {
                            assertEquals("hello", request.url.parameters["q"])
                            ok(
                                """
                                {
                                  "cursor": "page-2",
                                  "posts": [${postJson("1", "hello one")}, ${postJson("2", "hello two")}]
                                }
                                """.trimIndent(),
                            )
                        }

                        "page-2" -> {
                            ok(
                                """
                                {
                                  "posts": [${postJson("2", "hello two")}, ${postJson("3", "hello three")}]
                                }
                                """.trimIndent(),
                            )
                        }

                        else -> {
                            error("Unexpected cursor: ${request.url.parameters["cursor"]}")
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
                ProfileSearchViewModel(
                    savedStateHandle = SavedStateHandle(mapOf("actor" to "bob.bsky.social")),
                    atProtoClient = client,
                    sessionStore = sessionStore,
                )

            viewModel.updateQuery("  hello  ")
            viewModel.search()
            val searched = viewModel.uiState.first { it.hasSearched && !it.isLoading }
            assertEquals(listOf("hello one", "hello two"), searched.posts.map { it.text })
            assertEquals("page-2", searched.cursor)

            viewModel.loadMore()
            val paged = viewModel.uiState.first { !it.isLoadingMore && it.posts.size == 3 }
            assertEquals(listOf("hello one", "hello two", "hello three"), paged.posts.map { it.text })
            assertNull(paged.cursor)
            assertEquals(2, searchCalls)
            viewModel.cancelScopeForTest()
        }

    @Test
    fun `blank query does not issue a request`() =
        runTest {
            val engine = MockEngine { error("No request should be made") }
            val sessionStore = FakeSessionStore(testSession())
            val client =
                AtProtoClient(
                    httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
                    sessionStore = sessionStore,
                    json = json,
                )
            val viewModel =
                ProfileSearchViewModel(
                    savedStateHandle = SavedStateHandle(mapOf("actor" to "bob.bsky.social")),
                    atProtoClient = client,
                    sessionStore = sessionStore,
                )

            viewModel.updateQuery("   ")
            viewModel.search()

            assertEquals(false, viewModel.uiState.value.hasSearched)
            viewModel.cancelScopeForTest()
        }
}
