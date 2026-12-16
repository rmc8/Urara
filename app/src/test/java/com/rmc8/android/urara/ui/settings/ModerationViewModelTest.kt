package com.rmc8.android.urara.ui.settings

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

class ModerationViewModelTest {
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
    fun `loads mutes blocks mutedWords and supports unmute unblock and word edits`() =
        runTest {
            var unmutedActor: String? = null
            var deletedBlockRkey: String? = null
            var putPreferencesCalled = 0
            val unmuteRequested = CompletableDeferred<Unit>()
            val unblockRequested = CompletableDeferred<Unit>()
            val secondPreferencesPut = CompletableDeferred<Unit>()

            val engine =
                MockEngine { request ->
                    when (request.url.encodedPath) {
                        "/xrpc/app.bsky.graph.getMutes" -> {
                            respond(
                                content = """{"mutes":[{"did":"did:plc:m1","handle":"muted.bsky.social","displayName":"Muted"}]}""",
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        "/xrpc/app.bsky.graph.getBlocks" -> {
                            respond(
                                content =
                                    """
                                    {"blocks":[{"did":"did:plc:b1","handle":"blocked.bsky.social",
                                    "viewer":{"blocking":"at://did:plc:me/app.bsky.graph.block/blk1"}}]}
                                    """.trimIndent(),
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        "/xrpc/app.bsky.actor.getPreferences" -> {
                            respond(
                                content =
                                    """
                                    {"preferences":[{"${'$'}type":"app.bsky.actor.defs#mutedWordsPref",
                                    "items":[{"id":"w1","value":"spoiler","targets":["content","tag"],
                                    "actorTarget":"all"}]}]}
                                    """.trimIndent(),
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        "/xrpc/app.bsky.graph.unmuteActor" -> {
                            unmutedActor = "did:plc:m1"
                            unmuteRequested.complete(Unit)
                            respond(
                                content = "{}",
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        "/xrpc/com.atproto.repo.deleteRecord" -> {
                            deletedBlockRkey = "blk1"
                            unblockRequested.complete(Unit)
                            respond(
                                content = "{}",
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        "/xrpc/app.bsky.actor.putPreferences" -> {
                            putPreferencesCalled++
                            if (putPreferencesCalled >= 2) secondPreferencesPut.complete(Unit)
                            respond(
                                content = "{}",
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        else -> {
                            error("Unexpected request: ${request.url.encodedPath}")
                        }
                    }
                }

            val httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } }
            val client =
                AtProtoClient(
                    httpClient = httpClient,
                    sessionStore = FakeSessionStore(testSession()),
                    json = json,
                )
            val viewModel = ModerationViewModel(client)
            val loaded = viewModel.uiState.first { !it.isLoading }

            assertEquals(1, loaded.mutes.size)
            assertEquals(1, loaded.blocks.size)
            assertEquals(1, loaded.mutedWords.size)

            viewModel.unmuteActor("did:plc:m1")
            unmuteRequested.await()
            val afterUnmute = viewModel.uiState.first { it.mutes.isEmpty() }
            assertEquals("did:plc:m1", unmutedActor)
            assertTrue(afterUnmute.mutes.isEmpty())

            viewModel.unblockActor(loaded.blocks.first())
            unblockRequested.await()
            val afterUnblock = viewModel.uiState.first { it.blocks.isEmpty() }
            assertEquals("blk1", deletedBlockRkey)
            assertTrue(afterUnblock.blocks.isEmpty())

            viewModel.addMutedWord("crypto")
            val afterAdd = viewModel.uiState.first { it.mutedWords.size == 2 }
            assertEquals(1, putPreferencesCalled)
            assertEquals("crypto", afterAdd.mutedWords.last().value)

            viewModel.removeMutedWord("w1")
            secondPreferencesPut.await()
            val afterRemove = viewModel.uiState.first { !it.isUpdatingWord && it.mutedWords.isEmpty() }
            assertEquals(2, putPreferencesCalled)
            assertTrue(afterRemove.mutedWords.isEmpty())
            httpClient.close()
            viewModel.cancelScopeForTest()
        }
}
