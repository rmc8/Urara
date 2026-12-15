package com.rmc8.android.urara.ui.profile

import androidx.lifecycle.SavedStateHandle
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.fake.FakeSessionStore
import com.rmc8.android.urara.ui.util.UiText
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class ProfileViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    private fun testSession() = UserSession(
        did = "did:plc:me",
        handle = "me.bsky.social",
        accessJwt = "acc",
        refreshJwt = "ref",
        serviceUrl = "https://bsky.social",
    )

    @Test
    fun `loads profile and author feed and toggles follow optimistically`() = runTest {
        val engine = MockEngine { request ->
            val path = request.url.encodedPath
            when {
                path.endsWith("app.bsky.actor.getProfile") -> respond(
                    content = """
                        {
                          "did": "did:plc:bob",
                          "handle": "bob.bsky.social",
                          "displayName": "Bob",
                          "description": "Hello Bluesky",
                          "followersCount": 10,
                          "followsCount": 5,
                          "postsCount": 2,
                          "viewer": {}
                        }
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
                path.endsWith("app.bsky.feed.getAuthorFeed") -> respond(
                    content = """
                        {
                          "feed": [
                            {
                              "post": {
                                "uri": "at://did:plc:bob/app.bsky.feed.post/1",
                                "cid": "cid1",
                                "author": { "did": "did:plc:bob", "handle": "bob.bsky.social", "displayName": "Bob" },
                                "record": { "text": "Bob's post", "createdAt": "2026-12-15T00:00:00Z" }
                              }
                            }
                          ]
                        }
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
                path.endsWith("com.atproto.repo.createRecord") -> respond(
                    content = """{"uri":"at://did:plc:me/app.bsky.graph.follow/f1","cid":"fcid"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
                path.endsWith("com.atproto.repo.deleteRecord") -> respond(
                    content = """{}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
                else -> error("Unexpected request: $path")
            }
        }
        val client = AtProtoClient(
            httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
            sessionStore = FakeSessionStore(testSession()),
            json = json,
        )
        val viewModel = ProfileViewModel(
            savedStateHandle = SavedStateHandle(mapOf("actor" to "did:plc:bob")),
            atProtoClient = client,
            sessionStore = FakeSessionStore(testSession()),
        )

        val loaded = viewModel.uiState.first { !it.isInitialLoading }
        assertEquals("Bob", loaded.profile?.displayName)
        assertFalse(loaded.isOwnProfile)
        assertEquals(1, loaded.posts.size)
        assertEquals("Bob's post", loaded.posts.first().text)

        viewModel.toggleFollow()
        val followed = viewModel.uiState.first { !it.isUpdatingFollow }
        assertEquals(11, followed.profile?.followersCount)
        assertEquals("at://did:plc:me/app.bsky.graph.follow/f1", followed.profile?.viewer?.following)

        viewModel.toggleFollow()
        val unfollowed = viewModel.uiState.first { !it.isUpdatingFollow }
        assertEquals(10, unfollowed.profile?.followersCount)
        assertNull(unfollowed.profile?.viewer?.following)
    }

    @Test
    fun `toggleFollow rolls back on network failure`() = runTest {
        val engine = MockEngine { request ->
            val path = request.url.encodedPath
            when {
                path.endsWith("app.bsky.actor.getProfile") -> respond(
                    content = """{"did":"did:plc:bob","handle":"bob.bsky.social","followersCount":10,"viewer":{}}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
                path.endsWith("app.bsky.feed.getAuthorFeed") -> respond(
                    content = """{"feed":[]}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
                else -> respond(
                    content = """{"error":"InternalServerError"}""",
                    status = HttpStatusCode.InternalServerError,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
            }
        }
        val client = AtProtoClient(
            httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
            sessionStore = FakeSessionStore(testSession()),
            json = json,
        )
        val viewModel = ProfileViewModel(
            savedStateHandle = SavedStateHandle(mapOf("actor" to "did:plc:bob")),
            atProtoClient = client,
            sessionStore = FakeSessionStore(testSession()),
        )
        viewModel.uiState.first { !it.isInitialLoading }

        viewModel.toggleFollow()
        val afterFail = viewModel.uiState.first { !it.isUpdatingFollow }
        assertEquals(10, afterFail.profile?.followersCount)
        assertNull(afterFail.profile?.viewer?.following)
        assertNotNull(afterFail.errorMessage)
        assertEquals(UiText.Dynamic("InternalServerError"), afterFail.errorMessage)
    }
}
