package com.rmc8.android.urara.ui.util

import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.fake.FakeSessionStore
import com.rmc8.android.urara.ui.timeline.PostUiModel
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
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PostActionsTest {
    private val json = Json { ignoreUnknownKeys = true }

    private fun session() =
        UserSession(
            did = "did:plc:me",
            handle = "me.bsky.social",
            accessJwt = "access",
            refreshJwt = "refresh",
            serviceUrl = "https://bsky.social",
        )

    private fun buildClient(
        status: HttpStatusCode,
        body: String,
    ): AtProtoClient {
        val engine =
            MockEngine {
                respond(
                    content = body,
                    status = status,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
            }
        return AtProtoClient(
            httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
            sessionStore = FakeSessionStore(session()),
            json = json,
        )
    }

    private fun post(
        viewerLikeUri: String? = null,
        viewerRepostUri: String? = null,
        likeCount: Int = 5,
        repostCount: Int = 2,
    ) = PostUiModel(
        uri = "at://did:plc:me/app.bsky.feed.post/p1",
        cid = "cid1",
        authorDisplayName = "Me",
        authorHandle = "me.bsky.social",
        authorAvatarUrl = null,
        text = "Hello",
        facets = emptyList(),
        images = emptyList(),
        relativeTime = UiText.Dynamic("now"),
        repostedBy = null,
        replyCount = 0,
        repostCount = repostCount,
        likeCount = likeCount,
        viewerLikeUri = viewerLikeUri,
        viewerRepostUri = viewerRepostUri,
    )

    @Test
    fun `toggleLike rolls back optimistic update on failure`() =
        runTest {
            val original = post(viewerLikeUri = "at://did:plc:me/app.bsky.feed.like/l1", likeCount = 5)
            var state = listOf(original)
            var errors = 0
            val failed = CompletableDeferred<Unit>()
            val client = buildClient(HttpStatusCode.InternalServerError, """{"error":"InternalServerError"}""")

            PostActions.toggleLike(
                post = original,
                client = client,
                scope = this,
                updatePost = { uri, transform ->
                    state = state.map { if (it.uri == uri) transform(it) else it }
                },
                onError = {
                    errors++
                    failed.complete(Unit)
                },
            )

            assertNull(state.single().viewerLikeUri)
            assertEquals(4, state.single().likeCount)

            failed.await()

            assertEquals("at://did:plc:me/app.bsky.feed.like/l1", state.single().viewerLikeUri)
            assertEquals(5, state.single().likeCount)
            assertEquals(1, errors)
        }

    @Test
    fun `toggleRepost persists returned uri`() =
        runTest {
            val original = post(repostCount = 2)
            var state = listOf(original)
            val completed = CompletableDeferred<Unit>()
            val client =
                buildClient(
                    HttpStatusCode.OK,
                    """{"uri":"at://did:plc:me/app.bsky.feed.repost/r1","cid":"cid1"}""",
                )

            PostActions.toggleRepost(
                post = original,
                client = client,
                scope = this,
                updatePost = { uri, transform ->
                    state = state.map { if (it.uri == uri) transform(it) else it }
                    if (state.single().viewerRepostUri == "at://did:plc:me/app.bsky.feed.repost/r1") {
                        completed.complete(Unit)
                    }
                },
            )

            assertEquals("pending", state.single().viewerRepostUri)
            assertEquals(3, state.single().repostCount)

            completed.await()

            assertEquals("at://did:plc:me/app.bsky.feed.repost/r1", state.single().viewerRepostUri)
            assertEquals(3, state.single().repostCount)
        }

    @Test
    fun `deletePost removes post on success and reports failure`() =
        runTest {
            val original = post()
            var remaining = listOf(original)
            var errors = 0
            val deleted = CompletableDeferred<Unit>()

            PostActions.deletePost(
                postUri = original.uri,
                client = buildClient(HttpStatusCode.OK, "{}"),
                scope = this,
                onSuccess = {
                    remaining = remaining.filterNot { it.uri == original.uri }
                    deleted.complete(Unit)
                },
                onError = { errors++ },
            )
            deleted.await()
            assertEquals(emptyList<PostUiModel>(), remaining)
            assertEquals(0, errors)

            remaining = listOf(original)
            val failed = CompletableDeferred<Unit>()
            PostActions.deletePost(
                postUri = original.uri,
                client = buildClient(HttpStatusCode.InternalServerError, "{}"),
                scope = this,
                onSuccess = { remaining = remaining.filterNot { it.uri == original.uri } },
                onError = {
                    errors++
                    failed.complete(Unit)
                },
            )
            failed.await()
            assertEquals(listOf(original), remaining)
            assertEquals(1, errors)
        }
}
