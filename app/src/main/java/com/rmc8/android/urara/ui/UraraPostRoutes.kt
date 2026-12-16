package com.rmc8.android.urara.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.rmc8.android.urara.ui.chat.ChatConvoScreen
import com.rmc8.android.urara.ui.chat.ChatScreen
import com.rmc8.android.urara.ui.profile.ActorListMode
import com.rmc8.android.urara.ui.thread.PostQuotesScreen
import com.rmc8.android.urara.ui.thread.PostReactionsScreen
import com.rmc8.android.urara.ui.thread.PostThreadScreen
import com.rmc8.android.urara.ui.timeline.ComposePostScreen
import com.rmc8.android.urara.ui.timeline.TimelineViewModel
import kotlinx.coroutines.launch

internal fun NavGraphBuilder.uraraPostRoutes(ctx: UraraNavContext) {
    with(ctx) {
        composable<ChatRoute> {
            ChatScreen(
                showBackButton = false,
                onAuthorClick = { actor ->
                    navController.navigate(ProfileRoute(actor))
                },
                onConvoClick = { convoId, title ->
                    navController.navigate(
                        ChatConvoRoute(
                            convoId = convoId,
                            title = title,
                        ),
                    )
                },
                currentAvatarUrl = currentProfile?.avatar,
                onMenuClick = { drawerScope.launch { drawerState.open() } },
                onOwnProfileClick = { navController.navigate(MyProfileRoute) },
                bottomBarPadding = bottomPadding,
            )
        }
        composable<ChatConvoRoute> { backStack ->
            val route = backStack.toRoute<ChatConvoRoute>()
            ChatConvoScreen(
                title = route.title,
                onBackClick = { safePopBack() },
            )
        }
        composable<ComposePostRoute> { backStack ->
            val parentEntry =
                remember(backStack) {
                    navController.getBackStackEntry(TimelineRoute)
                }
            val timelineViewModel: TimelineViewModel = hiltViewModel(parentEntry)
            ComposePostScreen(
                onBackClick = { safePopBack() },
                onAddAccountClick = { navController.navigate(AddAccountRoute()) },
                onReauthAccountClick = { account ->
                    navController.navigate(
                        AddAccountRoute(
                            prefillHandle = account.handle,
                            prefillServiceUrl = account.serviceUrl,
                        ),
                    )
                },
                defaultPostLanguage = localAppSettings.primaryPostLanguage,
                requireAltText = localAppSettings.requireAltText,
                drafts = drafts,
                onSaveDraft = appViewModel::saveDraft,
                onDeleteDraft = appViewModel::deleteDraft,
                pendingSharePayload = pendingSharePayload,
                onConsumeSharePayload = onConsumeSharePayload,
                viewModel = timelineViewModel,
            )
        }
        composable<PostThreadRoute> { backStack ->
            val timelineEntry =
                remember(backStack) {
                    runCatching { navController.getBackStackEntry(TimelineRoute) }.getOrNull()
                }
            val timelineViewModel: TimelineViewModel? =
                timelineEntry?.let { hiltViewModel(it) }
            PostThreadScreen(
                onBackClick = { safePopBack() },
                onPostClick = { postUri ->
                    navController.navigate(PostThreadRoute(postUri))
                },
                onAuthorClick = { actor ->
                    navController.navigate(ProfileRoute(actor))
                },
                onTagClick = { tag ->
                    navController.navigate(TagSearchRoute("#$tag"))
                },
                onQuoteClick = { post ->
                    timelineViewModel?.setQuoteTarget(post)
                    navController.navigate(ComposePostRoute)
                },
                onCollectionClick = openCollection,
                onLikesClick = { uri ->
                    navController.navigate(
                        ActorListRoute(ActorListMode.LIKES.name, uri, likesTitle),
                    )
                },
                onRepostsClick = { uri ->
                    navController.navigate(
                        ActorListRoute(
                            ActorListMode.REPOSTED_BY.name,
                            uri,
                            repostsTitle,
                        ),
                    )
                },
                onQuotesClick = { uri ->
                    navController.navigate(PostQuotesRoute(uri))
                },
            )
        }
        composable<PostQuotesRoute> { backStack ->
            val timelineEntry =
                remember(backStack) {
                    runCatching { navController.getBackStackEntry(TimelineRoute) }.getOrNull()
                }
            val timelineViewModel: TimelineViewModel? =
                timelineEntry?.let { hiltViewModel(it) }
            PostQuotesScreen(
                onBackClick = { safePopBack() },
                onPostClick = { postUri ->
                    navController.navigate(PostThreadRoute(postUri))
                },
                onAuthorClick = { actor ->
                    navController.navigate(ProfileRoute(actor))
                },
                onTagClick = { tag ->
                    navController.navigate(TagSearchRoute("#$tag"))
                },
                onQuoteClick = { post ->
                    timelineViewModel?.setQuoteTarget(post)
                    navController.navigate(ComposePostRoute)
                },
                onCollectionClick = openCollection,
            )
        }
        composable<PostReactionsRoute> {
            PostReactionsScreen(
                onBackClick = { safePopBack() },
                onAuthorClick = { actor ->
                    navController.navigate(ProfileRoute(actor))
                },
            )
        }
    }
}
