package com.rmc8.android.urara.ui.login

import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.fake.FakeSessionStore
import com.rmc8.android.urara.ui.util.UiText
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
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            encodeDefaults = true
        }

    @Test
    fun `login with blank fields sets validation error`() =
        runTest {
            val client =
                AtProtoClient(
                    httpClient = HttpClient(MockEngine { error("Should not be called") }),
                    sessionStore = FakeSessionStore(),
                    json = json,
                )
            val viewModel = LoginViewModel(client, FakeSessionStore())
            viewModel.onIdentifierChange("")
            viewModel.onAppPasswordChange("")

            viewModel.login()

            assertEquals(UiText.Resource(R.string.error_missing_credentials), viewModel.uiState.value.errorMessage)
            viewModel.cancelScopeForTest()
        }

    @Test
    fun `login strips leading at-sign and saves resolved PDS URL`() =
        runTest {
            var capturedBody = ""
            val engine =
                MockEngine { request: HttpRequestData ->
                    capturedBody = (request.body as TextContent).text
                    respond(
                        content =
                            """
                            {
                              "did": "did:plc:abc",
                              "handle": "alice.bsky.social",
                              "accessJwt": "acc",
                              "refreshJwt": "ref",
                              "didDoc": {
                                "service": [
                                  {
                                    "id": "#atproto_pds",
                                    "type": "AtprotoPersonalDataServer",
                                    "serviceEndpoint": "https://pds.custom.example"
                                  }
                                ]
                              }
                            }
                            """.trimIndent(),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
            val sessionStore = FakeSessionStore()
            val client =
                AtProtoClient(
                    httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
                    sessionStore = sessionStore,
                    json = json,
                )
            val viewModel = LoginViewModel(client, sessionStore)
            viewModel.onServiceUrlChange("https://bsky.social")
            viewModel.onIdentifierChange(" @alice.bsky.social ")
            viewModel.onAppPasswordChange("xxxx-xxxx-xxxx-xxxx")

            viewModel.login()
            viewModel.uiState.first { !it.isLoading }

            assertTrue(capturedBody.contains(""""identifier":"alice.bsky.social""""))
            val saved = sessionStore.getSession()
            assertNotNull(saved)
            assertEquals("https://pds.custom.example", saved?.serviceUrl)
            assertNull(viewModel.uiState.value.errorMessage)
            viewModel.cancelScopeForTest()
        }

    @Test
    fun `login maps 401 error to invalid credentials resource`() =
        runTest {
            val engine =
                MockEngine {
                    respond(
                        content = """{"error":"AuthenticationRequired","message":"Invalid identifier or password"}""",
                        status = HttpStatusCode.Unauthorized,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
            val sessionStore = FakeSessionStore()
            val client =
                AtProtoClient(
                    httpClient = HttpClient(engine) { install(ContentNegotiation) { json(json) } },
                    sessionStore = sessionStore,
                    json = json,
                )
            val viewModel = LoginViewModel(client, sessionStore)
            viewModel.onIdentifierChange("alice.bsky.social")
            viewModel.onAppPasswordChange("wrong-pass")

            viewModel.login()
            viewModel.uiState.first { !it.isLoading && it.errorMessage != null }

            assertEquals(UiText.Resource(R.string.error_invalid_credentials), viewModel.uiState.value.errorMessage)
            viewModel.cancelScopeForTest()
        }
}
