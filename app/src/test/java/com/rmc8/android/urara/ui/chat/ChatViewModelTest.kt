package com.rmc8.android.urara.ui.chat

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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class ChatViewModelTest {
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
    fun `loads convos builds suggestions and opens a new conversation`() =
        runTest {
            val engine =
                MockEngine { request ->
                    when (request.url.encodedPath) {
                        "/xrpc/chat.bsky.convo.listConvos" -> {
                            ok(
                                """
                                {
                                  "convos": [
                                    {
                                      "id": "c1",
                                      "members": [
                                        {"did": "did:plc:me", "handle": "me.bsky.social"},
                                        {"did": "did:plc:peer", "handle": "peer.bsky.social", "displayName": "Peer"}
                                      ],
                                      "lastMessage": {"text": "Hi there"},
                                      "unreadCount": 2
                                    }
                                  ]
                                }
                                """.trimIndent(),
                            )
                        }

                        "/xrpc/app.bsky.graph.getFollows" -> {
                            ok(
                                """
                                {
                                  "follows": [
                                    {"did": "did:plc:me", "handle": "me.bsky.social"},
                                    {"did": "did:plc:peer", "handle": "peer.bsky.social", "associated": {"chat": {"allowIncoming": "none"}}},
                                    {"did": "did:plc:other", "handle": "other.bsky.social", "displayName": "Other", "associated": {"chat": {"allowIncoming": "all"}}}
                                  ]
                                }
                                """.trimIndent(),
                            )
                        }

                        "/xrpc/chat.bsky.convo.getConvoForMembers" -> {
                            ok(
                                """{"convo":{"id":"c2"}}""",
                            )
                        }

                        else -> {
                            error("Unexpected request: ${request.url.encodedPath}")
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
            val viewModel = ChatViewModel(client, sessionStore)

            val loaded = viewModel.uiState.first { !it.isInitialLoading }
            assertEquals(1, loaded.convos.size)
            val convo = loaded.convos.single()
            assertEquals("did:plc:peer", convo.peerDid)
            assertEquals("Peer", convo.peerDisplayName)
            assertEquals("Hi there", convo.lastMessageText)
            assertEquals(2, convo.unreadCount)

            viewModel.loadNewChatCandidates()
            val withSuggestions = viewModel.uiState.first { !it.isSearchingActors && it.actorSuggestions.isNotEmpty() }
            assertEquals(listOf("did:plc:other", "did:plc:peer"), withSuggestions.actorSuggestions.map { it.did })

            val opened = CompletableDeferred<Pair<String, String>>()
            viewModel.startConversationWith(withSuggestions.actorSuggestions.first()) { convoId, title ->
                opened.complete(convoId to title)
            }
            val (convoId, title) = opened.await()
            assertEquals("c2", convoId)
            assertEquals("Other", title)
            val afterOpen = viewModel.uiState.first { !it.isCreatingConvo && it.actorSuggestions.isEmpty() }
            assertFalse(afterOpen.isCreatingConvo)
            assertEquals(emptyList<Any>(), afterOpen.actorSuggestions)
            viewModel.cancelScopeForTest()
        }
}
