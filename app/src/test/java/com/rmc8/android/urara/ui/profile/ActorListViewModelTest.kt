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
import org.junit.Rule
import org.junit.Test

class ActorListViewModelTest {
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

    @Test
    fun `paginates followers without duplicates and toggles follow`() =
        runTest {
            val engine =
                MockEngine { request ->
                    val path = request.url.encodedPath
                    when {
                        path.endsWith("app.bsky.graph.getFollowers") -> {
                            if (request.url.parameters["cursor"] == null) {
                                ok(
                                    """
                                    {
                                      "cursor": "page-2",
                                      "followers": [
                                        {"did": "did:plc:a", "handle": "a.bsky.social", "viewer": {}},
                                        {"did": "did:plc:b", "handle": "b.bsky.social", "viewer": {}}
                                      ]
                                    }
                                    """.trimIndent(),
                                )
                            } else {
                                ok(
                                    """
                                    {
                                      "followers": [
                                        {"did": "did:plc:b", "handle": "b.bsky.social", "viewer": {}},
                                        {"did": "did:plc:c", "handle": "c.bsky.social", "viewer": {}}
                                      ]
                                    }
                                    """.trimIndent(),
                                )
                            }
                        }

                        path.endsWith("com.atproto.repo.createRecord") -> {
                            ok(
                                """{"uri":"at://did:plc:me/app.bsky.graph.follow/f1","cid":"fcid"}""",
                            )
                        }

                        path.endsWith("com.atproto.repo.deleteRecord") -> {
                            ok("{}")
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
                ActorListViewModel(
                    savedStateHandle =
                        SavedStateHandle(
                            mapOf(
                                "mode" to "FOLLOWERS",
                                "target" to "did:plc:bob",
                                "title" to "Followers",
                            ),
                        ),
                    atProtoClient = client,
                    sessionStore = sessionStore,
                )

            val loaded = viewModel.uiState.first { !it.isInitialLoading }
            assertEquals("Followers", loaded.title)
            assertEquals(listOf("did:plc:a", "did:plc:b"), loaded.actors.map { it.did })
            assertEquals("page-2", loaded.cursor)
            assertEquals("did:plc:me", loaded.currentUserDid)

            viewModel.loadMore()
            val paged = viewModel.uiState.first { !it.isLoadingMore && it.actors.size == 3 }
            assertEquals(listOf("did:plc:a", "did:plc:b", "did:plc:c"), paged.actors.map { it.did })
            assertNull(paged.cursor)

            viewModel.toggleFollow(paged.actors.first())
            val followed =
                viewModel.uiState.first {
                    it.actors
                        .first()
                        .viewer
                        ?.following == "at://did:plc:me/app.bsky.graph.follow/f1"
                }
            assertEquals(
                "at://did:plc:me/app.bsky.graph.follow/f1",
                followed.actors
                    .first()
                    .viewer
                    ?.following,
            )

            viewModel.toggleFollow(followed.actors.first())
            val unfollowed =
                viewModel.uiState.first {
                    it.actors
                        .first()
                        .viewer
                        ?.following == null && !it.isInitialLoading
                }
            assertNull(
                unfollowed.actors
                    .first()
                    .viewer
                    ?.following,
            )
            viewModel.cancelScopeForTest()
        }
}
