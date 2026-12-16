package com.rmc8.android.urara.ui

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.rmc8.android.urara.ui.profile.ActorListMode
import com.rmc8.android.urara.ui.profile.EditProfileScreen
import com.rmc8.android.urara.ui.profile.ProfileScreen
import com.rmc8.android.urara.ui.profile.ProfileSearchScreen
import com.rmc8.android.urara.ui.profile.ProfileViewModel
import com.rmc8.android.urara.ui.profile.StarterPackDetailScreen
import com.rmc8.android.urara.ui.timeline.CollectionFeedMode
import com.rmc8.android.urara.ui.timeline.TimelineViewModel

internal fun NavGraphBuilder.uraraProfileRoutes(ctx: UraraNavContext) {
    with(ctx) {
        composable<MyProfileRoute> { backStackEntry ->
            val profileViewModel: ProfileViewModel = hiltViewModel(backStackEntry)
            val timelineEntry =
                remember(backStackEntry) {
                    runCatching { navController.getBackStackEntry(TimelineRoute) }.getOrNull()
                }
            val timelineViewModel: TimelineViewModel? =
                timelineEntry?.let { hiltViewModel(it) }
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
                onBackClick = { safePopBack() },
                onComposeClick = { prefill ->
                    timelineViewModel?.setComposePrefillText(prefill)
                    navController.navigate(ComposePostRoute)
                },
                onOpenMessage = { convoId, title ->
                    navController.navigate(
                        ChatConvoRoute(
                            convoId = convoId,
                            title = title,
                        ),
                    )
                },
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
                onFollowersClick = { did ->
                    navController.navigate(
                        ActorListRoute(
                            ActorListMode.FOLLOWERS.name,
                            did,
                            followersTitle,
                        ),
                    )
                },
                onFollowingClick = { did ->
                    navController.navigate(
                        ActorListRoute(ActorListMode.FOLLOWS.name, did, followingTitle),
                    )
                },
                onFeedClick = { uri, title ->
                    navController.navigate(
                        CollectionFeedRoute(CollectionFeedMode.FEED.name, uri, title),
                    )
                },
                onListClick = { uri, title ->
                    navController.navigate(
                        CollectionFeedRoute(CollectionFeedMode.LIST.name, uri, title),
                    )
                },
                onStarterPackClick = { uri ->
                    navController.navigate(StarterPackDetailRoute(uri))
                },
                onSearchPostsClick = { did, handle ->
                    navController.navigate(ProfileSearchRoute(did, handle))
                },
                onEditProfileClick = {
                    navController.navigate(EditProfileRoute)
                },
                viewModel = profileViewModel,
            )
        }
        composable<ProfileRoute> { backStackEntry ->
            val profileViewModel: ProfileViewModel = hiltViewModel(backStackEntry)
            val timelineEntry =
                remember(backStackEntry) {
                    runCatching { navController.getBackStackEntry(TimelineRoute) }.getOrNull()
                }
            val timelineViewModel: TimelineViewModel? =
                timelineEntry?.let { hiltViewModel(it) }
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
                onBackClick = { safePopBack() },
                onComposeClick = { prefill ->
                    timelineViewModel?.setComposePrefillText(prefill)
                    navController.navigate(ComposePostRoute)
                },
                onOpenMessage = { convoId, title ->
                    navController.navigate(
                        ChatConvoRoute(
                            convoId = convoId,
                            title = title,
                        ),
                    )
                },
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
                onFollowersClick = { did ->
                    navController.navigate(
                        ActorListRoute(
                            ActorListMode.FOLLOWERS.name,
                            did,
                            followersTitle,
                        ),
                    )
                },
                onFollowingClick = { did ->
                    navController.navigate(
                        ActorListRoute(ActorListMode.FOLLOWS.name, did, followingTitle),
                    )
                },
                onFeedClick = { uri, title ->
                    navController.navigate(
                        CollectionFeedRoute(CollectionFeedMode.FEED.name, uri, title),
                    )
                },
                onListClick = { uri, title ->
                    navController.navigate(
                        CollectionFeedRoute(CollectionFeedMode.LIST.name, uri, title),
                    )
                },
                onStarterPackClick = { uri ->
                    navController.navigate(StarterPackDetailRoute(uri))
                },
                onSearchPostsClick = { did, handle ->
                    navController.navigate(ProfileSearchRoute(did, handle))
                },
                onEditProfileClick = {
                    navController.navigate(EditProfileRoute)
                },
                viewModel = profileViewModel,
            )
        }
        composable<ProfileSearchRoute> { backStack ->
            val route = backStack.toRoute<ProfileSearchRoute>()
            val timelineEntry =
                remember(backStack) {
                    runCatching { navController.getBackStackEntry(TimelineRoute) }.getOrNull()
                }
            val timelineViewModel: TimelineViewModel? =
                timelineEntry?.let { hiltViewModel(it) }
            ProfileSearchScreen(
                handle = route.handle,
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
        composable<StarterPackDetailRoute> {
            StarterPackDetailScreen(
                onBackClick = { safePopBack() },
                onAuthorClick = { actor ->
                    navController.navigate(ProfileRoute(actor))
                },
            )
        }
        composable<EditProfileRoute> {
            EditProfileScreen(
                onBackClick = { safePopBack() },
                onSaved = {
                    appViewModel.refreshCurrentProfile()
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set("profile_updated", true)
                    safePopBack()
                },
            )
        }
    }
}
