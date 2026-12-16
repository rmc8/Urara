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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class NotificationSettingsViewModelTest {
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
    fun loadAndUpdateCategory_persistsServerPreferences() =
        runTest {
            val engine =
                MockEngine { request ->
                    when {
                        request.url.encodedPath.endsWith("app.bsky.notification.getPreferences") -> {
                            respond(
                                content =
                                    """
                                    {
                                      "preferences": {
                                        "like": {"include": "all", "list": true, "push": true},
                                        "reply": {"include": "follows", "list": true, "push": true},
                                        "repost": {"include": "all", "list": true, "push": true},
                                        "mention": {"include": "all", "list": true, "push": true},
                                        "quote": {"include": "all", "list": true, "push": true},
                                        "follow": {"include": "all", "list": true, "push": true}
                                      }
                                    }
                                    """.trimIndent(),
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        request.url.encodedPath.endsWith("app.bsky.notification.putPreferencesV2") -> {
                            respond(
                                content =
                                    """
                                    {
                                      "preferences": {
                                        "like": {"include": "follows", "list": false, "push": false},
                                        "reply": {"include": "follows", "list": true, "push": true},
                                        "repost": {"include": "all", "list": true, "push": true},
                                        "mention": {"include": "all", "list": true, "push": true},
                                        "quote": {"include": "all", "list": true, "push": true},
                                        "follow": {"include": "all", "list": true, "push": true}
                                      }
                                    }
                                    """.trimIndent(),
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
            val viewModel = NotificationSettingsViewModel(client)

            val initial = viewModel.uiState.first { !it.isLoading }
            assertEquals("follows", initial.prefs.reply.include)

            viewModel.updateCategory(NotificationSettingType.LIKE) {
                it.copy(include = "follows", list = false, push = false)
            }
            val updated = viewModel.uiState.first { !it.isUpdating && !it.prefs.like.list }
            assertFalse(updated.prefs.like.list)
            assertEquals("follows", updated.prefs.like.include)
            viewModel.cancelScopeForTest()
        }
}
