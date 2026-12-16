package com.rmc8.android.urara.ui.search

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
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SearchViewModelTest {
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
            serviceUrl = "https://bsky.social",
        )

    @Test
    fun `initial query runs searchPosts and switching tab runs searchActors`() =
        runTest {
            val engine =
                MockEngine { request ->
                    val path = request.url.encodedPath
                    when {
                        path.endsWith("app.bsky.feed.searchPosts") -> {
                            respond(
                                content =
                                    """
                                    {
                                      "posts": [
                                        {
                                          "uri": "at://did:plc:a/app.bsky.feed.post/1",
                                          "cid": "cid1",
                                          "author": { "did": "did:plc:a", "handle": "alice.bsky.social", "displayName": "Alice" },
                                          "record": { "text": "Hello #urara", "createdAt": "2026-12-15T00:00:00Z" }
                                        }
                                      ]
                                    }
                                    """.trimIndent(),
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        path.endsWith("app.bsky.actor.searchActors") -> {
                            respond(
                                content =
                                    """
                                    {
                                      "actors": [
                                        {
                                          "did": "did:plc:b",
                                          "handle": "urara.bsky.social",
                                          "displayName": "Urara Official"
                                        }
                                      ]
                                    }
                                    """.trimIndent(),
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        else -> {
                            error("Unexpected request: $path")
                        }
                    }
                }
            val client =
                AtProtoClient(
                    httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
                    sessionStore = FakeSessionStore(testSession()),
                    json = json,
                )
            val viewModel =
                SearchViewModel(
                    savedStateHandle = SavedStateHandle(mapOf("query" to "#urara")),
                    atProtoClient = client,
                    sessionStore = FakeSessionStore(testSession()),
                )

            val postsLoaded = viewModel.uiState.first { !it.isLoading && it.posts.isNotEmpty() }
            assertEquals("#urara", postsLoaded.submittedQuery)
            assertEquals("Hello #urara", postsLoaded.posts.first().text)

            viewModel.selectTab(SearchTab.USERS)
            val usersLoaded = viewModel.uiState.first { !it.isLoading && it.actors.isNotEmpty() }
            assertEquals(SearchTab.USERS, usersLoaded.selectedTab)
            assertEquals("Urara Official", usersLoaded.actors.first().displayName)
            viewModel.cancelScopeForTest()
        }
}
