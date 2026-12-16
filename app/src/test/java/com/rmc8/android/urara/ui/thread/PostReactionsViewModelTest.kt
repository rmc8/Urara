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

class PostReactionsViewModelTest {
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
    fun `loads reposts and likes and toggles follow with rollback on failure`() =
        runTest {
            var failFollow = false
            val engine =
                MockEngine { request ->
                    val path = request.url.encodedPath
                    when {
                        path.endsWith("app.bsky.feed.getRepostedBy") -> {
                            ok(
                                """
                                {
                                  "cursor": "r1",
                                  "repostedBy": [
                                    {"did": "did:plc:a", "handle": "a.bsky.social", "viewer": {}}
                                  ]
                                }
                                """.trimIndent(),
                            )
                        }

                        path.endsWith("app.bsky.feed.getLikes") -> {
                            ok(
                                """
                                {
                                  "likes": [
                                    {"actor": {"did": "did:plc:b", "handle": "b.bsky.social"}}
                                  ]
                                }
                                """.trimIndent(),
                            )
                        }

                        path.endsWith("com.atproto.repo.createRecord") -> {
                            if (failFollow) {
                                respond(
                                    content = """{"error":"InternalServerError"}""",
                                    status = HttpStatusCode.InternalServerError,
                                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                                )
                            } else {
                                ok("""{"uri":"at://did:plc:me/app.bsky.graph.follow/f1","cid":"fcid"}""")
                            }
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
                PostReactionsViewModel(
                    savedStateHandle = SavedStateHandle(mapOf("postUri" to "at://did:plc:a/app.bsky.feed.post/1")),
                    atProtoClient = client,
                    sessionStore = sessionStore,
                )

            val loaded = viewModel.uiState.first { !it.reposts.isLoading && !it.likes.isLoading }
            assertEquals(listOf("did:plc:a"), loaded.reposts.actors.map { it.did })
            assertEquals(listOf("did:plc:b"), loaded.likes.actors.map { it.did })
            assertEquals("r1", loaded.reposts.cursor)

            viewModel.toggleFollow(loaded.reposts.actors.first())
            val followed =
                viewModel.uiState.first {
                    it.reposts.actors
                        .first()
                        .viewer
                        ?.following == "at://did:plc:me/app.bsky.graph.follow/f1"
                }
            assertEquals(
                "at://did:plc:me/app.bsky.graph.follow/f1",
                followed.reposts.actors
                    .first()
                    .viewer
                    ?.following,
            )
            assertNull(
                followed.likes.actors
                    .first()
                    .viewer
                    ?.following,
            )

            viewModel.toggleFollow(followed.reposts.actors.first())
            val unfollowed =
                viewModel.uiState.first {
                    it.reposts.actors
                        .first()
                        .viewer
                        ?.following == null && !it.reposts.isLoading
                }
            assertNull(
                unfollowed.reposts.actors
                    .first()
                    .viewer
                    ?.following,
            )

            failFollow = true
            viewModel.toggleFollow(unfollowed.reposts.actors.first())
            val rolledBack = viewModel.uiState.first { it.errorMessage != null }
            assertNull(
                rolledBack.reposts.actors
                    .first()
                    .viewer
                    ?.following,
            )
            viewModel.cancelScopeForTest()
        }
}
