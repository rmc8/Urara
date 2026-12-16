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

class StarterPackDetailViewModelTest {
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
    fun `loads starter pack members and follows everyone except self`() =
        runTest {
            val followBodies = mutableListOf<String>()
            val engine =
                MockEngine { request ->
                    val path = request.url.encodedPath
                    when {
                        path.endsWith("app.bsky.graph.getStarterPack") -> {
                            ok(
                                """
                                {
                                  "starterPack": {
                                    "uri": "at://did:plc:owner/app.bsky.graph.starterpack/sp1",
                                    "record": {
                                      "name": "Cool pack",
                                      "list": "at://did:plc:owner/app.bsky.graph.list/l1"
                                    }
                                  }
                                }
                                """.trimIndent(),
                            )
                        }

                        path.endsWith("app.bsky.graph.getList") -> {
                            ok(
                                """
                                {
                                  "cursor": "page-2",
                                  "list": {"uri": "at://did:plc:owner/app.bsky.graph.list/l1", "name": "Cool list"},
                                  "items": [
                                    {"uri": "at://did:plc:owner/app.bsky.graph.listitem/i1", "subject": {"did": "did:plc:a", "handle": "a.bsky.social"}},
                                    {"uri": "at://did:plc:owner/app.bsky.graph.listitem/i2", "subject": {"did": "did:plc:me", "handle": "me.bsky.social"}}
                                  ]
                                }
                                """.trimIndent(),
                            )
                        }

                        path.endsWith("com.atproto.repo.createRecord") -> {
                            followBodies += (request.body as io.ktor.http.content.TextContent).text
                            ok("""{"uri":"at://did:plc:me/app.bsky.graph.follow/f-${followBodies.size}","cid":"fcid"}""")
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
                StarterPackDetailViewModel(
                    savedStateHandle =
                        SavedStateHandle(
                            mapOf("starterPackUri" to "at://did:plc:owner/app.bsky.graph.starterpack/sp1"),
                        ),
                    atProtoClient = client,
                    sessionStore = sessionStore,
                )

            val loaded = viewModel.uiState.first { !it.isLoading }
            assertEquals("Cool pack", loaded.starterPack?.record?.name)
            assertEquals(listOf("did:plc:a", "did:plc:me"), loaded.members.map { it.did })
            assertEquals("page-2", loaded.cursor)
            assertEquals("did:plc:me", loaded.currentUserDid)

            viewModel.followAll()
            val followed =
                viewModel.uiState.first {
                    !it.isFollowingAll && it.members
                        .first()
                        .viewer
                        ?.following == "at://did:plc:me/app.bsky.graph.follow/f-1"
                }
            assertEquals(1, followBodies.size)
            assertTrue(followBodies.first().contains("app.bsky.graph.follow"))
            assertTrue(followBodies.first().contains("did:plc:a"))
            assertNull(followed.members[1].viewer?.following)
            viewModel.cancelScopeForTest()
        }
}
