package com.rmc8.android.urara.ui.chat

import androidx.lifecycle.SavedStateHandle
import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.fake.FakeSessionStore
import com.rmc8.android.urara.util.MainDispatcherRule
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ChatConvoViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val json = Json { ignoreUnknownKeys = true }

    private fun testSession() = UserSession(
        did = "did:plc:me",
        handle = "me.bsky.social",
        accessJwt = "access",
        refreshJwt = "refresh",
        serviceUrl = "https://bsky.social",
    )

    @Test
    fun `loads messages marks read and sends new message`() = runTest {
        var markedReadCalled = false
        val engine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/xrpc/chat.bsky.convo.getMessages" -> respond(
                    content = """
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
                "/xrpc/chat.bsky.convo.updateRead" -> {
                    markedReadCalled = true
                    respond(
                        content = "{}",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
                "/xrpc/chat.bsky.convo.sendMessage" -> respond(
                    content = """{"id":"m3","text":"Third","sender":{"did":"did:plc:me"},"sentAt":"2026-12-15T10:02:00Z"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
                else -> error("Unexpected request: ${request.url.encodedPath}")
            }
        }

        val client = AtProtoClient(
            httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
            sessionStore = FakeSessionStore(testSession()),
            json = json,
        )
        val viewModel = ChatConvoViewModel(
            atProtoClient = client,
            sessionStore = FakeSessionStore(testSession()),
            savedStateHandle = SavedStateHandle(mapOf("convoId" to "convo-1")),
        )

        val loaded = viewModel.uiState.first { !it.isLoading }
        testScheduler.advanceUntilIdle()
        assertTrue(markedReadCalled)
        assertEquals(listOf("First", "Second"), loaded.messages.map { it.text })

        viewModel.sendMessage("Third")
        val afterSend = viewModel.uiState.first { it.messages.size == 3 }
        assertEquals(listOf("First", "Second", "Third"), afterSend.messages.map { it.text })
    }
}
