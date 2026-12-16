package com.rmc8.android.urara.ui.settings

import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.fake.FakeSessionStore
import com.rmc8.android.urara.ui.util.UiText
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
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class PrivacyAndAccountViewModelTest {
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
    fun loadAndModifyDmAndAppPasswords_updatesState() =
        runTest {
            val engine =
                MockEngine { request ->
                    when {
                        request.url.encodedPath.endsWith("com.atproto.repo.getRecord") -> {
                            respond(
                                content = """{"uri":"at://did:plc:me/chat.bsky.actor.declaration/self","cid":"cid1","value":{"allowIncoming":"all"}}""",
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        request.url.encodedPath.endsWith("com.atproto.repo.putRecord") -> {
                            respond(
                                content = """{"uri":"at://did:plc:me/chat.bsky.actor.declaration/self","cid":"cid2"}""",
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        request.url.encodedPath.endsWith("com.atproto.server.listAppPasswords") -> {
                            respond(
                                content = """{"passwords":[{"name":"Urara","createdAt":"2026-01-01T00:00:00Z","privileged":false}]}""",
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        request.url.encodedPath.endsWith("com.atproto.server.createAppPassword") -> {
                            respond(
                                content = """{"name":"TestKey","password":"abcd-efgh-ijkl-mnop","createdAt":"2026-01-02T00:00:00Z"}""",
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        request.url.encodedPath.endsWith("com.atproto.server.revokeAppPassword") -> {
                            respond(
                                content = "{}",
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        else -> {
                            respond("{}", HttpStatusCode.NotFound)
                        }
                    }
                }
            val httpClient =
                HttpClient(engine) {
                    install(ContentNegotiation) { json(json) }
                }
            val client =
                AtProtoClient(
                    httpClient = httpClient,
                    sessionStore = FakeSessionStore(testSession()),
                    json = json,
                )
            val viewModel = PrivacyAndAccountViewModel(client)

            val initial = viewModel.uiState.first { !it.isLoading }
            assertEquals("all", initial.allowIncomingDm)
            assertFalse(initial.appPasswordsUnsupported)
            assertEquals(listOf("Urara"), initial.appPasswords.map { it.name })

            viewModel.setAllowIncomingDm("none")
            val afterDm = viewModel.uiState.first { !it.isUpdating && it.allowIncomingDm == "none" }
            assertEquals("none", afterDm.allowIncomingDm)

            viewModel.createAppPassword("TestKey")
            val afterCreate = viewModel.uiState.first { !it.isUpdating && it.createdAppPassword != null }
            assertEquals("abcd-efgh-ijkl-mnop", afterCreate.createdAppPassword)
            assertEquals(listOf("TestKey", "Urara"), afterCreate.appPasswords.map { it.name })

            viewModel.revokeAppPassword("Urara")
            val afterRevoke = viewModel.uiState.first { !it.isUpdating && it.appPasswords.size == 1 }
            assertEquals(listOf("TestKey"), afterRevoke.appPasswords.map { it.name })
            viewModel.cancelScopeForTest()
        }

    @Test
    fun setEmailAuthFactor_surfacesHttpStatusWhenServerRejects() =
        runTest {
            val engine =
                MockEngine { request ->
                    val jsonHeaders = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                    when {
                        request.url.encodedPath.endsWith("com.atproto.server.getSession") -> {
                            respond(
                                content = """{"email":"me@example.com","emailAuthFactor":false}""",
                                status = HttpStatusCode.OK,
                                headers = jsonHeaders,
                            )
                        }

                        request.url.encodedPath.endsWith("com.atproto.server.listAppPasswords") -> {
                            respond(
                                content = """{"passwords":[]}""",
                                status = HttpStatusCode.OK,
                                headers = jsonHeaders,
                            )
                        }

                        request.url.encodedPath.endsWith("com.atproto.server.updateEmail") -> {
                            respond(
                                content = """{"error":"InvalidToken","message":"Bad token scope"}""",
                                status = HttpStatusCode.BadRequest,
                                headers = jsonHeaders,
                            )
                        }

                        else -> {
                            respond("""{"value":{"allowIncoming":"all"}}""", HttpStatusCode.OK, jsonHeaders)
                        }
                    }
                }
            val client =
                AtProtoClient(
                    httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
                    sessionStore = FakeSessionStore(testSession()),
                    json = json,
                )
            val viewModel = PrivacyAndAccountViewModel(client)

            val initial = viewModel.uiState.first { !it.isLoading }
            assertEquals("me@example.com", initial.accountEmail)

            viewModel.setEmailAuthFactor(true)
            val afterFailure = viewModel.uiState.first { !it.isUpdating && it.errorMessage != null }
            assertFalse(afterFailure.emailAuthFactor)
            assertEquals(
                UiText.Resource(R.string.error_http_status, 400),
                afterFailure.errorMessage,
            )
            viewModel.cancelScopeForTest()
        }
}
