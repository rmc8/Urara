package com.rmc8.android.urara.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.rmc8.android.urara.ui.login.LoginScreen
import com.rmc8.android.urara.ui.settings.AdvancedSettingsScreen
import com.rmc8.android.urara.ui.settings.ContentAndMediaSettingsScreen
import com.rmc8.android.urara.ui.settings.ExperimentalSettingsScreen
import com.rmc8.android.urara.ui.settings.LanguageSettingsScreen
import com.rmc8.android.urara.ui.settings.ModerationScreen
import com.rmc8.android.urara.ui.settings.NotificationSettingsScreen
import com.rmc8.android.urara.ui.settings.PrivacyAndAccountScreen
import com.rmc8.android.urara.ui.settings.ThemeSettingsScreen

internal fun NavGraphBuilder.uraraSettingsRoutes(ctx: UraraNavContext) {
    with(ctx) {
        composable<ThemeSettingsRoute> {
            ThemeSettingsScreen(
                themeSettings = themeSettings,
                currentAvatarUrl = currentProfile?.avatar,
                currentDisplayName = currentProfile?.displayName,
                currentHandle = currentProfile?.handle ?: currentUserHandle,
                onBackClick = { safePopBack() },
                onSelectThemeMode = appViewModel::setThemeMode,
                onSelectLightAccentColor = appViewModel::setLightAccentColor,
                onSelectDarkAccentColor = appViewModel::setDarkAccentColor,
                onFontScaleChange = appViewModel::setFontScale,
            )
        }
        composable<LanguageSettingsRoute> {
            LanguageSettingsScreen(
                localSettings = localAppSettings,
                onSelectPrimaryPostLanguage = appViewModel::setPrimaryPostLanguage,
                onToggleContentLanguage = appViewModel::toggleContentLanguage,
                onBackClick = { safePopBack() },
            )
        }
        composable<ModerationRoute> {
            ModerationScreen(
                onBackClick = { safePopBack() },
                onAuthorClick = { actor ->
                    navController.navigate(ProfileRoute(actor))
                },
            )
        }
        composable<ContentAndMediaRoute> {
            ContentAndMediaSettingsScreen(
                onBackClick = { safePopBack() },
            )
        }
        composable<NotificationSettingsRoute> {
            NotificationSettingsScreen(
                onBackClick = { safePopBack() },
            )
        }
        composable<PrivacyAndAccountRoute> {
            PrivacyAndAccountScreen(
                handle = currentProfile?.handle ?: currentUserHandle,
                onBackClick = { safePopBack() },
            )
        }
        composable<ExperimentalSettingsRoute> {
            ExperimentalSettingsScreen(
                onBackClick = { safePopBack() },
            )
        }
        composable<AdvancedSettingsRoute> {
            AdvancedSettingsScreen(
                onExperimentalSettingsClick = {
                    navController.navigate(
                        ExperimentalSettingsRoute,
                    )
                },
                activeSession = activeSession,
                currentAvatarUrl = currentProfile?.avatar,
                currentDisplayName = currentProfile?.displayName,
                currentHandle = currentProfile?.handle ?: currentUserHandle,
                onModerationClick = { navController.navigate(ModerationRoute) },
                onContentAndMediaClick = { navController.navigate(ContentAndMediaRoute) },
                onNotificationSettingsClick = {
                    navController.navigate(
                        NotificationSettingsRoute,
                    )
                },
                onPrivacyAndAccountClick = {
                    navController.navigate(
                        PrivacyAndAccountRoute,
                    )
                },
                onBackClick = { safePopBack() },
            )
        }
        composable<AddAccountRoute> { backStack ->
            val route = backStack.toRoute<AddAccountRoute>()
            LoginScreen(
                isAddingAccount = true,
                prefillHandle = route.prefillHandle,
                prefillServiceUrl = route.prefillServiceUrl,
                onBackClick = { safePopBack() },
                onLoginSuccess = { safePopBack() },
            )
        }
    }
}
