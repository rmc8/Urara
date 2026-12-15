package com.rmc8.android.urara.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.ui.login.LoginScreen
import com.rmc8.android.urara.ui.notifications.NotificationsScreen
import com.rmc8.android.urara.ui.notifications.NotificationsViewModel
import com.rmc8.android.urara.ui.profile.EditProfileScreen
import com.rmc8.android.urara.ui.profile.ProfileScreen
import com.rmc8.android.urara.ui.profile.ProfileViewModel
import com.rmc8.android.urara.ui.search.SearchScreen
import com.rmc8.android.urara.ui.thread.PostThreadScreen
import com.rmc8.android.urara.ui.timeline.ComposePostScreen
import com.rmc8.android.urara.ui.timeline.TimelineScreen
import com.rmc8.android.urara.ui.timeline.TimelineViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.Serializable
import javax.inject.Inject

sealed interface AuthState {
    data object Loading : AuthState
    data object Unauthenticated : AuthState
    data object Authenticated : AuthState
}

@HiltViewModel
class AppViewModel @Inject constructor(
    sessionStore: SessionStore,
) : ViewModel() {
    val authState: StateFlow<AuthState> = sessionStore.sessionFlow
        .map { session ->
            if (session == null) AuthState.Unauthenticated else AuthState.Authenticated
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AuthState.Loading,
        )
}

@Serializable
data object LoginRoute

@Serializable
data object TimelineRoute

@Serializable
data object SearchRoute

@Serializable
data object NotificationsRoute

@Serializable
data object MyProfileRoute

@Serializable
data class ProfileRoute(val actor: String)

@Serializable
data class TagSearchRoute(val query: String)

@Serializable
data object ComposePostRoute

@Serializable
data object EditProfileRoute

@Serializable
data class PostThreadRoute(val postUri: String)

private data class TopLevelTab(
    val route: Any,
    val labelResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val TOP_LEVEL_TABS = listOf(
    TopLevelTab(TimelineRoute, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    TopLevelTab(SearchRoute, R.string.nav_search, Icons.Filled.Search, Icons.Outlined.Search),
    TopLevelTab(NotificationsRoute, R.string.nav_notifications, Icons.Filled.Notifications, Icons.Outlined.Notifications),
    TopLevelTab(MyProfileRoute, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person),
)

@Composable
fun UraraApp(
    appViewModel: AppViewModel = hiltViewModel(),
) {
    val authState by appViewModel.authState.collectAsStateWithLifecycle()

    when (authState) {
        AuthState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        }

        AuthState.Unauthenticated -> {
            val navController = rememberNavController()
            NavHost(navController = navController, startDestination = LoginRoute) {
                composable<LoginRoute> {
                    LoginScreen()
                }
            }
        }

        AuthState.Authenticated -> {
            val navController = rememberNavController()
            val notificationsViewModel: NotificationsViewModel = hiltViewModel()
            val notifState by notificationsViewModel.uiState.collectAsStateWithLifecycle()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentDest = backStackEntry?.destination
            val showBottomBar = currentDest?.let { dest ->
                dest.hasRoute<TimelineRoute>() ||
                    dest.hasRoute<SearchRoute>() ||
                    dest.hasRoute<NotificationsRoute>() ||
                    dest.hasRoute<MyProfileRoute>()
            } ?: true

            Scaffold(
                bottomBar = {
                    if (showBottomBar) {
                        Surface(tonalElevation = 2.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(NavigationBarDefaults.windowInsets),
                            ) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TOP_LEVEL_TABS.forEach { tab ->
                                        val selected = when (tab.route) {
                                            TimelineRoute -> currentDest?.hasRoute<TimelineRoute>() == true
                                            SearchRoute -> currentDest?.hasRoute<SearchRoute>() == true
                                            NotificationsRoute -> currentDest?.hasRoute<NotificationsRoute>() == true
                                            MyProfileRoute -> currentDest?.hasRoute<MyProfileRoute>() == true
                                            else -> false
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                                .clickable {
                                                    navController.navigate(tab.route) {
                                                        popUpTo(navController.graph.findStartDestination().id) {
                                                            saveState = true
                                                        }
                                                        launchSingleTop = true
                                                        restoreState = true
                                                    }
                                                },
                                        ) {
                                            BadgedBox(
                                                badge = {
                                                    if (tab.route == NotificationsRoute && notifState.unreadCount > 0) {
                                                        Badge {
                                                            Text(
                                                                text = if (notifState.unreadCount > 99) {
                                                                    "99+"
                                                                } else {
                                                                    notifState.unreadCount.toString()
                                                                },
                                                            )
                                                        }
                                                    }
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = stringResource(tab.labelResId),
                                                    tint = if (selected) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.size(24.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
            ) { outerPadding ->
                val bottomPadding = if (showBottomBar) {
                    PaddingValues(bottom = outerPadding.calculateBottomPadding())
                } else {
                    PaddingValues(0.dp)
                }

                NavHost(
                    navController = navController,
                    startDestination = TimelineRoute,
                ) {
                    composable<TimelineRoute> {
                        TimelineScreen(
                            onPostClick = { postUri ->
                                navController.navigate(PostThreadRoute(postUri))
                            },
                            onComposeClick = {
                                navController.navigate(ComposePostRoute)
                            },
                            onAuthorClick = { actor ->
                                navController.navigate(ProfileRoute(actor))
                            },
                            onTagClick = { tag ->
                                navController.navigate(TagSearchRoute("#$tag"))
                            },
                            bottomBarPadding = bottomPadding,
                        )
                    }
                    composable<SearchRoute> {
                        SearchScreen(
                            showBackButton = false,
                            onBackClick = {},
                            onPostClick = { postUri ->
                                navController.navigate(PostThreadRoute(postUri))
                            },
                            onAuthorClick = { actor ->
                                navController.navigate(ProfileRoute(actor))
                            },
                            onTagClick = { tag ->
                                navController.navigate(TagSearchRoute("#$tag"))
                            },
                            bottomBarPadding = bottomPadding,
                        )
                    }
                    composable<TagSearchRoute> {
                        SearchScreen(
                            showBackButton = true,
                            onBackClick = { navController.popBackStack() },
                            onPostClick = { postUri ->
                                navController.navigate(PostThreadRoute(postUri))
                            },
                            onAuthorClick = { actor ->
                                navController.navigate(ProfileRoute(actor))
                            },
                            onTagClick = { tag ->
                                navController.navigate(TagSearchRoute("#$tag"))
                            },
                        )
                    }
                    composable<NotificationsRoute> {
                        NotificationsScreen(
                            onPostClick = { postUri ->
                                navController.navigate(PostThreadRoute(postUri))
                            },
                            onAuthorClick = { actor ->
                                navController.navigate(ProfileRoute(actor))
                            },
                            bottomBarPadding = bottomPadding,
                            viewModel = notificationsViewModel,
                        )
                    }
                    composable<MyProfileRoute> { backStackEntry ->
                        val profileViewModel: ProfileViewModel = hiltViewModel(backStackEntry)
                        val profileUpdated by backStackEntry.savedStateHandle
                            .getStateFlow("profile_updated", false)
                            .collectAsStateWithLifecycle()
                        LaunchedEffect(profileUpdated) {
                            if (profileUpdated) {
                                backStackEntry.savedStateHandle["profile_updated"] = false
                                profileViewModel.refresh()
                            }
                        }
                        ProfileScreen(
                            showBackButton = false,
                            onBackClick = {},
                            onPostClick = { postUri ->
                                navController.navigate(PostThreadRoute(postUri))
                            },
                            onAuthorClick = { actor ->
                                navController.navigate(ProfileRoute(actor))
                            },
                            onTagClick = { tag ->
                                navController.navigate(TagSearchRoute("#$tag"))
                            },
                            onEditProfileClick = {
                                navController.navigate(EditProfileRoute)
                            },
                            bottomBarPadding = bottomPadding,
                            viewModel = profileViewModel,
                        )
                    }
                    composable<ProfileRoute> { backStackEntry ->
                        val profileViewModel: ProfileViewModel = hiltViewModel(backStackEntry)
                        val profileUpdated by backStackEntry.savedStateHandle
                            .getStateFlow("profile_updated", false)
                            .collectAsStateWithLifecycle()
                        LaunchedEffect(profileUpdated) {
                            if (profileUpdated) {
                                backStackEntry.savedStateHandle["profile_updated"] = false
                                profileViewModel.refresh()
                            }
                        }
                        ProfileScreen(
                            showBackButton = true,
                            onBackClick = { navController.popBackStack() },
                            onPostClick = { postUri ->
                                navController.navigate(PostThreadRoute(postUri))
                            },
                            onAuthorClick = { actor ->
                                navController.navigate(ProfileRoute(actor))
                            },
                            onTagClick = { tag ->
                                navController.navigate(TagSearchRoute("#$tag"))
                            },
                            onEditProfileClick = {
                                navController.navigate(EditProfileRoute)
                            },
                            viewModel = profileViewModel,
                        )
                    }
                    composable<EditProfileRoute> {
                        EditProfileScreen(
                            onBackClick = { navController.popBackStack() },
                            onSaved = {
                                navController.previousBackStackEntry
                                    ?.savedStateHandle
                                    ?.set("profile_updated", true)
                                navController.popBackStack()
                            },
                        )
                    }
                    composable<ComposePostRoute> { backStack ->
                        val parentEntry = remember(backStack) {
                            navController.getBackStackEntry(TimelineRoute)
                        }
                        val timelineViewModel: TimelineViewModel = hiltViewModel(parentEntry)
                        ComposePostScreen(
                            onBackClick = { navController.popBackStack() },
                            viewModel = timelineViewModel,
                        )
                    }
                    composable<PostThreadRoute> {
                        PostThreadScreen(
                            onBackClick = { navController.popBackStack() },
                            onPostClick = { postUri ->
                                navController.navigate(PostThreadRoute(postUri))
                            },
                            onAuthorClick = { actor ->
                                navController.navigate(ProfileRoute(actor))
                            },
                            onTagClick = { tag ->
                                navController.navigate(TagSearchRoute("#$tag"))
                            },
                        )
                    }
                }
            }
        }
    }
}
