package com.rmc8.android.urara.ui.notifications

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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class NotificationsViewModelTest {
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
    fun `loads unread count then notifications and marks seen`() =
        runTest {
            var updateSeenCalled = false
            val engine =
                MockEngine { request ->
                    val path = request.url.encodedPath
                    when {
                        path.endsWith("app.bsky.notification.getUnreadCount") -> {
                            respond(
                                content = """{"count":3}""",
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        path.endsWith("app.bsky.notification.listNotifications") -> {
                            respond(
                                content =
                                    """
                                    {
                                      "notifications": [
                                        {
                                          "uri": "at://did:plc:a/app.bsky.feed.like/1",
                                          "author": { "did": "did:plc:a", "handle": "alice.bsky.social", "displayName": "Alice" },
                                          "reason": "like",
                                          "reasonSubject": "at://did:plc:me/app.bsky.feed.post/99",
                                          "isRead": false,
                                          "indexedAt": "2026-12-15T00:00:00Z"
                                        },
                                        {
                                          "uri": "at://did:plc:b/app.bsky.graph.follow/2",
                                          "author": { "did": "did:plc:b", "handle": "bob.bsky.social" },
                                          "reason": "follow",
                                          "isRead": true,
                                          "indexedAt": "2026-12-15T00:00:00Z"
                                        },
                                        {
                                          "uri": "at://did:plc:c/app.bsky.feed.post/3",
                                          "author": { "did": "did:plc:c", "handle": "carol.bsky.social", "displayName": "Carol" },
                                          "reason": "reply",
                                          "record": { "text": "Nice post!" },
                                          "isRead": false,
                                          "indexedAt": "2026-12-15T00:00:00Z"
                                        }
                                      ]
                                    }
                                    """.trimIndent(),
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        path.endsWith("app.bsky.notification.updateSeen") -> {
                            updateSeenCalled = true
                            respond(
                                content = """{}""",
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
            val viewModel = NotificationsViewModel(client)
            val initial = viewModel.uiState.first { it.unreadCount == 2 }
            assertEquals(2, initial.unreadCount)

            viewModel.loadInitial()
            val loaded = viewModel.uiState.first { !it.isInitialLoading && it.unreadCount == 0 }
            assertTrue(updateSeenCalled)
            assertEquals(3, loaded.notifications.size)
            assertEquals("at://did:plc:me/app.bsky.feed.post/99", loaded.notifications[0].targetPostUri)
            assertNull(loaded.notifications[1].targetPostUri)
            assertEquals("at://did:plc:c/app.bsky.feed.post/3", loaded.notifications[2].targetPostUri)
            assertEquals("Nice post!", loaded.notifications[2].previewText)
            viewModel.cancelScopeForTest()
        }
}
