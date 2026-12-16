package com.rmc8.android.urara.data.remote

import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.data.remote.model.ReplyRestriction
import com.rmc8.android.urara.fake.FakeSessionStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Test

class AtProtoClientPostOptionsTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            encodeDefaults = true
        }

    @Test
    fun `createPost includes langs and createThreadgate sets matching rkey and rule`() =
        runTest {
            val bodies = mutableListOf<String>()
            val engine =
                MockEngine { request ->
                    bodies += (request.body as TextContent).text
                    respond(
                        content = """{"uri":"at://did:plc:me/app.bsky.feed.post/3ktest","cid":"cid1"}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
            val sessionStore =
                FakeSessionStore(
                    UserSession(
                        did = "did:plc:me",
                        handle = "me.bsky.social",
                        accessJwt = "acc",
                        refreshJwt = "ref",
                        serviceUrl = "https://bsky.social",
                    ),
                )
            val client =
                AtProtoClient(
                    httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
                    sessionStore = sessionStore,
                    json = json,
                )

            val created = client.createPost(text = "Hello", langs = listOf("ja"))
            client.createThreadgate(postUri = created.uri, restriction = ReplyRestriction.FOLLOWING)

            assertTrue(bodies[0].contains(""""langs":["ja"]"""))
            assertTrue(bodies[0].contains(""""via":"Urara (Android)""""))
            assertTrue(bodies[1].contains(""""collection":"app.bsky.feed.threadgate""""))
            assertTrue(bodies[1].contains(""""rkey":"3ktest""""))
            assertTrue(bodies[1].contains(""""app.bsky.feed.threadgate#followingRule""""))
        }
}
