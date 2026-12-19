package com.rmc8.android.urara.ui.login

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.rmc8.android.urara.data.local.AccentColorOption
import com.rmc8.android.urara.data.local.ThemeSettings
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.fake.FakeSessionStore
import com.rmc8.android.urara.ui.theme.UraraTheme
import com.rmc8.android.urara.util.cancelScopeForTest
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LoginScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `clicking sign in with empty fields shows validation message`() {
        val client =
            AtProtoClient(
                httpClient = HttpClient(MockEngine { error("Should not be called") }),
                sessionStore = FakeSessionStore(),
                json = Json { ignoreUnknownKeys = true },
            )
        val viewModel = LoginViewModel(client, FakeSessionStore())
        viewModel.onIdentifierChange("")
        viewModel.onAppPasswordChange("")

        composeRule.setContent {
            UraraTheme(
                themeSettings =
                    ThemeSettings(
                        lightAccentColor = AccentColorOption.BLUE,
                        darkAccentColor = AccentColorOption.BLUE,
                    ),
            ) {
                LoginScreen(viewModel = viewModel)
            }
        }

        composeRule.onNodeWithText("Sign in with App Password").performScrollTo().performClick()
        composeRule.onNodeWithText("Sign in").performScrollTo().performClick()
        composeRule.onNodeWithText("Please enter your handle and App Password.").performScrollTo().assertIsDisplayed()
        runBlocking { viewModel.cancelScopeForTest() }
    }
}
