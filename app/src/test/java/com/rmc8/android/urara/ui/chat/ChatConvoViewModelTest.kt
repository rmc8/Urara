package com.rmc8.android.urara.ui.chat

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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ChatConvoViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val json = Json { ignoreUnknownKeys = true }

    private fun testSession() =
        UserSession(
            did = "did:plc:me",
            handle = "me.bsky.social",
            accessJwt = "access",
            refreshJwt = "refresh",
            serviceUrl = "https://bsky.social",
        )

    @Test
    fun `loads messages marks read and sends new message`() =
        runTest {
            var markedReadCalled = false
            val engine =
                MockEngine { request ->
                    when (request.url.encodedPath) {
                        "/xrpc/chat.bsky.convo.getMessages" -> {
                            respond(
                                content =
                                    """
                                    {
                                      "messages": [
                                        {"id":"m2","text":"Second","sender":{"did":"did:plc:peer"},"sentAt":"2026-12-15T10:01:00Z"},
                                        {"id":"m1","text":"First","sender":{"did":"did:plc:me"},"sentAt":"2026-12-15T10:00:00Z"}
                                      ]
                                    }
                                    """.trimIndent(),
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        "/xrpc/chat.bsky.convo.updateRead" -> {
                            markedReadCalled = true
                            respond(
                                content = "{}",
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        "/xrpc/chat.bsky.convo.sendMessage" -> {
                            respond(
                                content = """{"id":"m3","text":"Third","sender":{"did":"did:plc:me"},"sentAt":"2026-12-15T10:02:00Z"}""",
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        else -> {
                            error("Unexpected request: ${request.url.encodedPath}")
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
                ChatConvoViewModel(
                    atProtoClient = client,
                    sessionStore = FakeSessionStore(testSession()),
                    savedStateHandle = SavedStateHandle(mapOf("convoId" to "convo-1")),
                )

            val loaded = viewModel.uiState.first { !it.isLoading }
            assertTrue(markedReadCalled)
            assertEquals(listOf("First", "Second"), loaded.messages.map { it.text })

            viewModel.sendMessage("Third")
            val afterSend = viewModel.uiState.first { it.messages.size == 3 }
            assertEquals(listOf("First", "Second", "Third"), afterSend.messages.map { it.text })
            viewModel.cancelScopeForTest()
        }

    @Test
    fun `handles reactions delete mute accept and leave`() =
        runTest {
            val engine =
                MockEngine { request ->
                    fun ok(content: String) =
                        respond(
                            content = content,
                            status = HttpStatusCode.OK,
                            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                        )
                    when (request.url.encodedPath) {
                        "/xrpc/chat.bsky.convo.getMessages" -> {
                            ok(
                                """
                                {
                                  "messages": [
                                    {"id":"m1","text":"Hi","sender":{"did":"did:plc:me"},"sentAt":"2026-12-15T10:00:00Z"}
                                  ]
                                }
                                """.trimIndent(),
                            )
                        }

                        "/xrpc/chat.bsky.convo.updateRead" -> {
                            ok("{}")
                        }

                        "/xrpc/chat.bsky.convo.getConvo" -> {
                            ok(
                                """{"convo":{"id":"convo-1","muted":false,"status":"pending"}}""",
                            )
                        }

                        "/xrpc/chat.bsky.convo.addReaction" -> {
                            ok(
                                """
                                {
                                  "message": {
                                    "id":"m1","text":"Hi","sender":{"did":"did:plc:me"},"sentAt":"2026-12-15T10:00:00Z",
                                    "reactions":[{"value":"👍","sender":{"did":"did:plc:me"}}]
                                  }
                                }
                                """.trimIndent(),
                            )
                        }

                        "/xrpc/chat.bsky.convo.removeReaction" -> {
                            ok(
                                """
                                {
                                  "message": {
                                    "id":"m1","text":"Hi","sender":{"did":"did:plc:me"},"sentAt":"2026-12-15T10:00:00Z",
                                    "reactions":[]
                                  }
                                }
                                """.trimIndent(),
                            )
                        }

                        "/xrpc/chat.bsky.convo.deleteMessageForSelf" -> {
                            ok("{}")
                        }

                        "/xrpc/chat.bsky.convo.muteConvo" -> {
                            ok(
                                """{"convo":{"id":"convo-1","muted":true,"status":"pending"}}""",
                            )
                        }

                        "/xrpc/chat.bsky.convo.unmuteConvo" -> {
                            ok(
                                """{"convo":{"id":"convo-1","muted":false,"status":"pending"}}""",
                            )
                        }

                        "/xrpc/chat.bsky.convo.acceptConvo" -> {
                            ok("{}")
                        }

                        "/xrpc/chat.bsky.convo.leaveConvo" -> {
                            ok("{}")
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
            val viewModel =
                ChatConvoViewModel(
                    atProtoClient = client,
                    sessionStore = sessionStore,
                    savedStateHandle = SavedStateHandle(mapOf("convoId" to "convo-1")),
                )

            val loaded = viewModel.uiState.first { !it.isLoading }
            val message = loaded.messages.single()
            assertEquals("pending", loaded.convoStatus)
            assertTrue(loaded.isRequester)

            viewModel.toggleReaction(message, "👍")
            val reacted =
                viewModel.uiState.first {
                    it.messages
                        .single()
                        .reactions
                        .isNotEmpty()
                }
            assertEquals(
                "👍",
                reacted.messages
                    .single()
                    .reactions
                    .single()
                    .value,
            )

            viewModel.toggleReaction(reacted.messages.single(), "👍")
            val unreacted =
                viewModel.uiState.first {
                    it.messages
                        .single()
                        .reactions
                        .isEmpty()
                }
            assertEquals(1, unreacted.messages.size)

            viewModel.toggleMuteConvo()
            val muted = viewModel.uiState.first { it.isMuted }
            assertEquals(true, muted.isMuted)

            viewModel.toggleMuteConvo()
            val unmuted = viewModel.uiState.first { !it.isMuted && !it.isUpdatingConvo }
            assertEquals(false, unmuted.isMuted)

            viewModel.acceptConvo()
            val accepted = viewModel.uiState.first { it.convoStatus == "accepted" }
            assertEquals("accepted", accepted.convoStatus)

            val left = CompletableDeferred<Unit>()
            viewModel.leaveConvo { left.complete(Unit) }
            left.await()

            viewModel.deleteMessageForSelf(unreacted.messages.single())
            val deleted = viewModel.uiState.first { it.messages.isEmpty() }
            assertTrue(deleted.messages.isEmpty())
            viewModel.cancelScopeForTest()
        }

    @Test
    fun `isRequester is false when the first message is from the peer`() =
        runTest {
            val engine =
                MockEngine { request ->
                    fun ok(content: String) =
                        respond(
                            content = content,
                            status = HttpStatusCode.OK,
                            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                        )
                    when (request.url.encodedPath) {
                        "/xrpc/chat.bsky.convo.getMessages" -> {
                            ok(
                                """
                                {
                                  "messages": [
                                    {"id":"m1","text":"Hi","sender":{"did":"did:plc:peer"},"sentAt":"2026-12-15T10:00:00Z"}
                                  ]
                                }
                                """.trimIndent(),
                            )
                        }

                        "/xrpc/chat.bsky.convo.updateRead" -> {
                            ok("{}")
                        }

                        "/xrpc/chat.bsky.convo.getConvo" -> {
                            ok(
                                """{"convo":{"id":"convo-1","muted":false,"status":"request"}}""",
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
            val viewModel =
                ChatConvoViewModel(
                    atProtoClient = client,
                    sessionStore = sessionStore,
                    savedStateHandle = SavedStateHandle(mapOf("convoId" to "convo-1")),
                )

            val loaded = viewModel.uiState.first { !it.isLoading }
            assertEquals("request", loaded.convoStatus)
            assertEquals(false, loaded.isRequester)
            viewModel.cancelScopeForTest()
        }

    @Test
    fun `empty conversation is requester and sending first message refreshes status`() =
        runTest {
            var convoCalls = 0
            val engine =
                MockEngine { request ->
                    fun ok(content: String) =
                        respond(
                            content = content,
                            status = HttpStatusCode.OK,
                            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                        )
                    when (request.url.encodedPath) {
                        "/xrpc/chat.bsky.convo.getMessages" -> {
                            ok("{\"messages\":[]}")
                        }

                        "/xrpc/chat.bsky.convo.getConvo" -> {
                            convoCalls++
                            ok(
                                if (convoCalls == 1) {
                                    """{"convo":{"id":"convo-1","muted":false,"status":"request"}}"""
                                } else {
                                    """{"convo":{"id":"convo-1","muted":false,"status":"accepted"}}"""
                                },
                            )
                        }

                        "/xrpc/chat.bsky.convo.sendMessage" -> {
                            ok(
                                """{"id":"m1","text":"Hello","sender":{"did":"did:plc:me"},"sentAt":"2026-12-15T10:00:00Z"}""",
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
            val viewModel =
                ChatConvoViewModel(
                    atProtoClient = client,
                    sessionStore = sessionStore,
                    savedStateHandle = SavedStateHandle(mapOf("convoId" to "convo-1")),
                )

            val loaded = viewModel.uiState.first { !it.isLoading }
            assertEquals("request", loaded.convoStatus)
            assertTrue(loaded.isRequester)

            viewModel.sendMessage("Hello")
            val afterSend = viewModel.uiState.first { it.messages.isNotEmpty() && it.convoStatus == "accepted" }
            assertEquals("accepted", afterSend.convoStatus)
            assertTrue(afterSend.isRequester)
            assertEquals(2, convoCalls)
            viewModel.cancelScopeForTest()
        }
}
