package com.rmc8.android.urara.ui.feeds

import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.model.GeneratorView
import com.rmc8.android.urara.fake.FakeSessionStore
import com.rmc8.android.urara.util.MainDispatcherRule
import com.rmc8.android.urara.util.cancelScopeForTest
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FeedsViewModelTest {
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

    private fun buildClient(handler: suspend (HttpRequestData) -> Pair<HttpStatusCode, String>): AtProtoClient {
        val engine =
            MockEngine { request ->
                val (status, body) = handler(request)
                respond(
                    content = body,
                    status = status,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
            }
        val httpClient =
            HttpClient(engine) {
                install(ContentNegotiation) { json(json) }
            }
        return AtProtoClient(
            httpClient = httpClient,
            sessionStore = FakeSessionStore(testSession()),
            json = json,
        )
    }

    @Test
    fun loadAll_populatesPinnedUnpinnedAndDiscoverFeeds() =
        runTest {
            val client =
                buildClient { request ->
                    when {
                        request.url.encodedPath.endsWith("app.bsky.actor.getPreferences") -> {
                            HttpStatusCode.OK to
                                """
                                {
                                  "preferences": [
                                    {
                                      "${'$'}type": "app.bsky.actor.defs#savedFeedsPrefV2",
                                      "items": [
                                        {"id": "1", "type": "feed", "value": "at://did:plc:a/app.bsky.feed.generator/pin1", "pinned": true},
                                        {"id": "2", "type": "feed", "value": "at://did:plc:b/app.bsky.feed.generator/save1", "pinned": false}
                                      ]
                                    }
                                  ]
                                }
                                """.trimIndent()
                        }

                        request.url.encodedPath.endsWith("app.bsky.feed.getFeedGenerators") -> {
                            HttpStatusCode.OK to
                                """
                                {
                                  "feeds": [
                                    {"uri": "at://did:plc:a/app.bsky.feed.generator/pin1", "displayName": "Pinned One"},
                                    {"uri": "at://did:plc:b/app.bsky.feed.generator/save1", "displayName": "Saved One"}
                                  ]
                                }
                                """.trimIndent()
                        }

                        request.url.encodedPath.endsWith("app.bsky.unspecced.getPopularFeedGenerators") -> {
                            HttpStatusCode.OK to
                                """
                                {
                                  "feeds": [
                                    {"uri": "at://did:plc:c/app.bsky.feed.generator/pop1", "displayName": "Popular One", "likeCount": 42}
                                  ],
                                  "cursor": "next-cursor"
                                }
                                """.trimIndent()
                        }

                        else -> {
                            HttpStatusCode.NotFound to "{}"
                        }
                    }
                }

            val viewModel = FeedsViewModel(client, FakeSessionStore(testSession()))
            val state = viewModel.uiState.first { !it.isLoading }

            assertEquals(listOf("Pinned One"), state.pinnedFeeds.map { it.generator.displayName })
            assertEquals(listOf("Saved One"), state.unpinnedSavedFeeds.map { it.generator.displayName })
            assertEquals(listOf("Popular One"), state.discoverFeeds.map { it.displayName })
            assertEquals("next-cursor", state.discoverCursor)
            viewModel.cancelScopeForTest()
        }

    @Test
    fun togglePinAndReorder_updatesPreferences() =
        runTest {
            var putBodies = 0
            val client =
                buildClient { request ->
                    when {
                        request.url.encodedPath.endsWith("app.bsky.actor.getPreferences") -> {
                            HttpStatusCode.OK to
                                """
                                {
                                  "preferences": [
                                    {
                                      "${'$'}type": "app.bsky.actor.defs#savedFeedsPrefV2",
                                      "items": [
                                        {"id": "1", "type": "feed", "value": "at://did:plc:a/app.bsky.feed.generator/pin1", "pinned": true},
                                        {"id": "2", "type": "feed", "value": "at://did:plc:b/app.bsky.feed.generator/pin2", "pinned": true}
                                      ]
                                    }
                                  ]
                                }
                                """.trimIndent()
                        }

                        request.url.encodedPath.endsWith("app.bsky.feed.getFeedGenerators") -> {
                            HttpStatusCode.OK to
                                """
                                {
                                  "feeds": [
                                    {"uri": "at://did:plc:a/app.bsky.feed.generator/pin1", "displayName": "Pinned One"},
                                    {"uri": "at://did:plc:b/app.bsky.feed.generator/pin2", "displayName": "Pinned Two"}
                                  ]
                                }
                                """.trimIndent()
                        }

                        request.url.encodedPath.endsWith("app.bsky.unspecced.getPopularFeedGenerators") -> {
                            HttpStatusCode.OK to """{"feeds": []}"""
                        }

                        request.url.encodedPath.endsWith("app.bsky.actor.putPreferences") -> {
                            putBodies++
                            HttpStatusCode.OK to "{}"
                        }

                        else -> {
                            HttpStatusCode.NotFound to "{}"
                        }
                    }
                }

            val viewModel = FeedsViewModel(client, FakeSessionStore(testSession()))
            viewModel.uiState.first { !it.isLoading }

            viewModel.movePinnedFeed("at://did:plc:b/app.bsky.feed.generator/pin2", -1)
            val reordered = viewModel.uiState.first { !it.isUpdating && it.hasChanges }
            assertEquals(
                listOf("Pinned Two", "Pinned One"),
                reordered.pinnedFeeds.map { it.generator.displayName },
            )

            val newFeed =
                GeneratorView(
                    uri = "at://did:plc:c/app.bsky.feed.generator/new1",
                    displayName = "New Feed",
                )
            viewModel.togglePinFeed(newFeed)
            val afterPin = viewModel.uiState.first { !it.isUpdating && newFeed.uri in it.pinnedFeedUris }
            assertTrue(newFeed.uri in afterPin.savedFeedUris)
            assertTrue(newFeed.uri in afterPin.pinnedFeedUris)

            viewModel.toggleSaveFeed(newFeed)
            val afterRemove = viewModel.uiState.first { !it.isUpdating && newFeed.uri !in it.savedFeedUris }
            assertFalse(newFeed.uri in afterRemove.savedFeedUris)
            assertTrue(putBodies >= 3)
            viewModel.cancelScopeForTest()
        }
}
