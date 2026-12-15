package com.rmc8.android.urara.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.ui.login.LoginScreen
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
data object ComposePostRoute

@Serializable
data class PostThreadRoute(val postUri: String)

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
            NavHost(navController = navController, startDestination = TimelineRoute) {
                composable<TimelineRoute> {
                    TimelineScreen(
                        onPostClick = { postUri ->
                            navController.navigate(PostThreadRoute(postUri))
                        },
                        onComposeClick = {
                            navController.navigate(ComposePostRoute)
                        },
                    )
                }
                composable<ComposePostRoute> { backStackEntry ->
                    val parentEntry = remember(backStackEntry) {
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
                    )
                }
            }
        }
    }
}
