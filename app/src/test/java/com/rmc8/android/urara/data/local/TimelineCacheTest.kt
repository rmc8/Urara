package com.rmc8.android.urara.data.local

import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.model.AuthorProfile
import com.rmc8.android.urara.data.remote.model.FeedViewPost
import com.rmc8.android.urara.data.remote.model.PostRecord
import com.rmc8.android.urara.data.remote.model.PostView
import com.rmc8.android.urara.data.remote.model.TimelineResponse
import com.rmc8.android.urara.fake.FakeSessionStore
import com.rmc8.android.urara.ui.timeline.TimelineViewModel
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
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private class FakeTimelineCacheStore : TimelineCacheStore {
    private val map = mutableMapOf<Pair<String, String>, TimelineResponse>()

    override suspend fun getCachedTimeline(
        accountDid: String,
        feedKey: String,
    ): TimelineResponse? = map[accountDid to feedKey]

    override suspend fun saveTimeline(
        accountDid: String,
        feedKey: String,
        response: TimelineResponse,
    ) {
        map[accountDid to feedKey] = response
    }

    override suspend fun clearForAccount(accountDid: String) {
        map.keys.removeAll { it.first == accountDid }
    }

    override suspend fun clearAll() {
        map.clear()
    }
}

class TimelineCacheTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `emits cached timeline immediately before network refresh`() =
        runTest {
            val session =
                UserSession(
                    did = "did:plc:me",
                    handle = "me.bsky.social",
                    accessJwt = "access",
                    refreshJwt = "refresh",
                    serviceUrl = "https://bsky.social",
                )
            val cacheStore = FakeTimelineCacheStore()
            cacheStore.saveTimeline(
                accountDid = "did:plc:me",
                feedKey = "__following__",
                response =
                    TimelineResponse(
                        feed =
                            listOf(
                                FeedViewPost(
                                    post =
                                        PostView(
                                            uri = "at://did:plc:a/app.bsky.feed.post/cached1",
                                            cid = "cid1",
                                            author = AuthorProfile(did = "did:plc:a", handle = "a.bsky.social"),
                                            record =
                                                PostRecord(
                                                    text = "Cached post",
                                                    createdAt = "2026-12-15T10:00:00Z",
                                                ),
                                            indexedAt = "2026-12-15T10:00:00Z",
                                        ),
                                ),
                            ),
                    ),
            )

            val releaseTimelineResponse = CompletableDeferred<Unit>()
            val engine =
                MockEngine { request ->
                    when (request.url.encodedPath) {
                        "/xrpc/app.bsky.feed.getTimeline" -> {
                            releaseTimelineResponse.await()
                            respond(
                                content = """{"feed":[]}""",
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        "/xrpc/app.bsky.actor.getPreferences" -> {
                            respond(
                                content = """{"preferences":[]}""",
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        "/xrpc/app.bsky.actor.getProfile" -> {
                            respond(
                                content = """{"did":"did:plc:me","handle":"me.bsky.social"}""",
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
                    sessionStore = FakeSessionStore(session),
                    json = json,
                )

            val viewModel = TimelineViewModel(client, FakeSessionStore(session), cacheStore)
            val cachedState = viewModel.uiState.first { it.posts.isNotEmpty() }
            assertEquals("Cached post", cachedState.posts.single().text)
            releaseTimelineResponse.complete(Unit)
            viewModel.cancelScopeForTest()
        }
}
