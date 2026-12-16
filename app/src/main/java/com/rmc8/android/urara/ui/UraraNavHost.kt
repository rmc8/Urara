package com.rmc8.android.urara.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.DrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import com.rmc8.android.urara.SharedPostPayload
import com.rmc8.android.urara.data.local.LocalAppSettings
import com.rmc8.android.urara.data.local.PostDraft
import com.rmc8.android.urara.data.local.ThemeSettings
import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.data.remote.model.AuthorProfile
import com.rmc8.android.urara.ui.notifications.NotificationsViewModel
import com.rmc8.android.urara.ui.timeline.QuotedCollectionUiModel
import kotlinx.coroutines.CoroutineScope

internal class UraraNavContext(
    val navController: NavHostController,
    val safePopBack: () -> Unit,
    val openCollection: (QuotedCollectionUiModel) -> Unit,
    val drawerScope: CoroutineScope,
    val drawerState: DrawerState,
    val appViewModel: AppViewModel,
    val notificationsViewModel: NotificationsViewModel,
    val currentProfile: AuthorProfile?,
    val currentUserHandle: String?,
    val localAppSettings: LocalAppSettings,
    val bottomPadding: PaddingValues,
    val followersTitle: String,
    val followingTitle: String,
    val likesTitle: String,
    val repostsTitle: String,
    val activeSession: UserSession?,
    val pendingSharePayload: SharedPostPayload?,
    val onConsumeSharePayload: () -> Unit,
    val themeSettings: ThemeSettings,
    val drafts: List<PostDraft>,
)

@Composable
internal fun UraraNavHost(
    navController: NavHostController,
    safePopBack: () -> Unit,
    openCollection: (QuotedCollectionUiModel) -> Unit,
    drawerScope: CoroutineScope,
    drawerState: DrawerState,
    appViewModel: AppViewModel,
    notificationsViewModel: NotificationsViewModel,
    currentProfile: AuthorProfile?,
    currentUserHandle: String?,
    localAppSettings: LocalAppSettings,
    bottomPadding: PaddingValues,
    followersTitle: String,
    followingTitle: String,
    likesTitle: String,
    repostsTitle: String,
    activeSession: UserSession?,
    pendingSharePayload: SharedPostPayload?,
    onConsumeSharePayload: () -> Unit,
    themeSettings: ThemeSettings,
    drafts: List<PostDraft>,
) {
    val ctx =
        UraraNavContext(
            navController = navController,
            safePopBack = safePopBack,
            openCollection = openCollection,
            drawerScope = drawerScope,
            drawerState = drawerState,
            appViewModel = appViewModel,
            notificationsViewModel = notificationsViewModel,
            currentProfile = currentProfile,
            currentUserHandle = currentUserHandle,
            localAppSettings = localAppSettings,
            bottomPadding = bottomPadding,
            followersTitle = followersTitle,
            followingTitle = followingTitle,
            likesTitle = likesTitle,
            repostsTitle = repostsTitle,
            activeSession = activeSession,
            pendingSharePayload = pendingSharePayload,
            onConsumeSharePayload = onConsumeSharePayload,
            themeSettings = themeSettings,
            drafts = drafts,
        )
    NavHost(
        navController = navController,
        startDestination = TimelineRoute,
    ) {
        uraraHomeRoutes(ctx)
        uraraProfileRoutes(ctx)
        uraraSettingsRoutes(ctx)
        uraraPostRoutes(ctx)
    }
}
