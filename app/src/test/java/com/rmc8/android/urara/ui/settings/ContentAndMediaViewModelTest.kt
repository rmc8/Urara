package com.rmc8.android.urara.ui.settings

import com.rmc8.android.urara.data.local.AppPreferencesStore
import com.rmc8.android.urara.data.local.ImageLayoutMode
import com.rmc8.android.urara.data.local.LocalAppSettings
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private class FakeAppPreferencesStore : AppPreferencesStore {
    private val state = MutableStateFlow(LocalAppSettings())
    override val settingsFlow: Flow<LocalAppSettings> = state

    override suspend fun setAutoplayVideos(enabled: Boolean) {
        state.value = state.value.copy(autoplayVideos = enabled)
    }

    override suspend fun setRequireAltText(enabled: Boolean) {
        state.value = state.value.copy(requireAltText = enabled)
    }

    override suspend fun setReduceMotion(enabled: Boolean) {
        state.value = state.value.copy(reduceMotion = enabled)
    }

    override suspend fun setHideReactionCounts(enabled: Boolean) {
        state.value = state.value.copy(hideReactionCounts = enabled)
    }

    override suspend fun setEnableExternalMediaEmbeds(enabled: Boolean) {
        state.value = state.value.copy(enableExternalMediaEmbeds = enabled)
    }

    override suspend fun setImageLayoutMode(mode: ImageLayoutMode) {
        state.value = state.value.copy(imageLayoutMode = mode)
    }

    override suspend fun setPrimaryPostLanguage(languageCode: String) {
        state.value = state.value.copy(primaryPostLanguage = languageCode)
    }

    override suspend fun setShowTimelineQuickFilterBar(enabled: Boolean) {
        state.value = state.value.copy(showTimelineQuickFilterBar = enabled)
    }

    override suspend fun setShowPostInspector(enabled: Boolean) {
        state.value = state.value.copy(showPostInspector = enabled)
    }

    override suspend fun setZenMode(enabled: Boolean) {
        state.value = state.value.copy(zenMode = enabled)
    }

    override suspend fun setMediaGalleryMode(enabled: Boolean) {
        state.value = state.value.copy(mediaGalleryMode = enabled)
    }

    override suspend fun setContentLanguages(languageCodes: Set<String>) {
        state.value = state.value.copy(contentLanguages = languageCodes)
    }
}

class ContentAndMediaViewModelTest {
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
    fun loadAndUpdatePrefs_updatesLocalAndServerState() =
        runTest {
            var putCalls = 0
            val engine =
                MockEngine { request ->
                    when {
                        request.url.encodedPath.endsWith("app.bsky.actor.getPreferences") -> {
                            respond(
                                content =
                                    """
                                    {
                                      "preferences": [
                                        {
                                          "${'$'}type": "app.bsky.actor.defs#feedViewPref",
                                          "feed": "home",
                                          "hideReplies": true,
                                          "hideReposts": false,
                                          "hideQuotePosts": false
                                        },
                                        {
                                          "${'$'}type": "app.bsky.actor.defs#threadViewPref",
                                          "sort": "newest",
                                          "prioritizeFollowedUsers": false
                                        }
                                      ]
                                    }
                                    """.trimIndent(),
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )
                        }

                        request.url.encodedPath.endsWith("app.bsky.actor.putPreferences") -> {
                            putCalls++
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
            val fakeStore = FakeAppPreferencesStore()
            val viewModel = ContentAndMediaViewModel(client, fakeStore)

            val initial = viewModel.uiState.first { !it.isLoading }
            assertTrue(initial.feedView.hideReplies)
            assertEquals("newest", initial.threadView.sort)
            assertFalse(initial.threadView.prioritizeFollowedUsers)

            viewModel.updateFeedView { it.copy(hideReposts = true) }
            val afterFeed = viewModel.uiState.first { !it.isUpdating && it.feedView.hideReposts }
            assertTrue(afterFeed.feedView.hideReposts)

            viewModel.updateThreadView { it.copy(sort = "oldest") }
            val afterThread = viewModel.uiState.first { !it.isUpdating && it.threadView.sort == "oldest" }
            assertEquals("oldest", afterThread.threadView.sort)

            viewModel.setRequireAltText(true)
            assertTrue(fakeStore.settingsFlow.first().requireAltText)
            assertEquals(ImageLayoutMode.GRID, fakeStore.settingsFlow.first().imageLayoutMode)
            viewModel.setImageLayoutMode(ImageLayoutMode.HORIZONTAL_SQUARE)
            assertEquals(ImageLayoutMode.HORIZONTAL_SQUARE, fakeStore.settingsFlow.first().imageLayoutMode)
            assertEquals(2, putCalls)
            viewModel.cancelScopeForTest()
        }
}
