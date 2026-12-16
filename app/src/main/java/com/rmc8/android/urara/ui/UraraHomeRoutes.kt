package com.rmc8.android.urara.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.rmc8.android.urara.ui.bookmarks.BookmarksScreen
import com.rmc8.android.urara.ui.feeds.FeedsScreen
import com.rmc8.android.urara.ui.notifications.NotificationsScreen
import com.rmc8.android.urara.ui.profile.ActorListScreen
import com.rmc8.android.urara.ui.search.SearchScreen
import com.rmc8.android.urara.ui.timeline.CollectionFeedMode
import com.rmc8.android.urara.ui.timeline.CollectionFeedScreen
import com.rmc8.android.urara.ui.timeline.TimelineScreen
import com.rmc8.android.urara.ui.timeline.TimelineViewModel
import kotlinx.coroutines.launch

internal fun NavGraphBuilder.uraraHomeRoutes(ctx: UraraNavContext) {
    with(ctx) {
        composable<TimelineRoute> { backStack ->
            val timelineViewModel: TimelineViewModel = hiltViewModel(backStack)
            TimelineScreen(
                showQuickFilterBar = localAppSettings.showTimelineQuickFilterBar,
                showPostInspector = localAppSettings.showPostInspector,
                zenMode = localAppSettings.zenMode,
                mediaGalleryMode = localAppSettings.mediaGalleryMode,
                onPostClick = { postUri ->
                    navController.navigate(PostThreadRoute(postUri))
                },
                onComposeClick = {
                    timelineViewModel.setQuoteTarget(null)
                    navController.navigate(ComposePostRoute)
                },
                onQuoteClick = { post ->
                    timelineViewModel.setQuoteTarget(post)
                    navController.navigate(ComposePostRoute)
                },
                onCollectionClick = openCollection,
                onAuthorClick = { actor ->
                    navController.navigate(ProfileRoute(actor))
                },
                onTagClick = { tag ->
                    navController.navigate(TagSearchRoute("#$tag"))
                },
                onMenuClick = {
                    appViewModel.refreshCurrentProfileIfNeeded()
                    drawerScope.launch { drawerState.open() }
                },
                onOwnProfileClick = {
                    appViewModel.refreshCurrentProfileIfNeeded()
                    navController.navigate(MyProfileRoute)
                },
                currentAvatarUrl = currentProfile?.avatar,
                bottomBarPadding = bottomPadding,
                viewModel = timelineViewModel,
            )
        }
        composable<SearchRoute> {
            val timelineEntry =
                remember(navController.currentBackStackEntry) {
                    runCatching { navController.getBackStackEntry(TimelineRoute) }.getOrNull()
                }
            val timelineViewModel: TimelineViewModel? =
                timelineEntry?.let { hiltViewModel(it) }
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
                onQuoteClick = { post ->
                    timelineViewModel?.setQuoteTarget(post)
                    navController.navigate(ComposePostRoute)
                },
                onCollectionClick = openCollection,
                currentAvatarUrl = currentProfile?.avatar,
                onMenuClick = { drawerScope.launch { drawerState.open() } },
                onOwnProfileClick = { navController.navigate(MyProfileRoute) },
                bottomBarPadding = bottomPadding,
            )
        }
        composable<TagSearchRoute> {
            val timelineEntry =
                remember(navController.currentBackStackEntry) {
                    runCatching { navController.getBackStackEntry(TimelineRoute) }.getOrNull()
                }
            val timelineViewModel: TimelineViewModel? =
                timelineEntry?.let { hiltViewModel(it) }
            SearchScreen(
                showBackButton = true,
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
        composable<NotificationsRoute> {
            NotificationsScreen(
                onPostClick = { postUri ->
                    navController.navigate(PostThreadRoute(postUri))
                },
                onAuthorClick = { actor ->
                    navController.navigate(ProfileRoute(actor))
                },
                currentAvatarUrl = currentProfile?.avatar,
                onMenuClick = { drawerScope.launch { drawerState.open() } },
                onOwnProfileClick = { navController.navigate(MyProfileRoute) },
                bottomBarPadding = bottomPadding,
                viewModel = notificationsViewModel,
            )
        }
        composable<FeedsRoute> {
            val timelineEntry =
                remember(navController.currentBackStackEntry) {
                    runCatching { navController.getBackStackEntry(TimelineRoute) }.getOrNull()
                }
            val timelineViewModel: com.rmc8.android.urara.ui.timeline.TimelineViewModel? =
                timelineEntry?.let { hiltViewModel(it) }
            FeedsScreen(
                onBackClick = { safePopBack() },
                onOpenFeed = { generator ->
                    navController.navigate(
                        CollectionFeedRoute(
                            mode = CollectionFeedMode.FEED.name,
                            uri = generator.uri,
                            title = generator.displayName.ifBlank { generator.uri },
                        ),
                    )
                },
                onFeedsUpdated = { timelineViewModel?.refreshSavedFeeds() },
            )
        }
        composable<BookmarksRoute> {
            val timelineEntry =
                remember(navController.currentBackStackEntry) {
                    runCatching { navController.getBackStackEntry(TimelineRoute) }.getOrNull()
                }
            val timelineViewModel: TimelineViewModel? =
                timelineEntry?.let { hiltViewModel(it) }
            BookmarksScreen(
                onBackClick = { safePopBack() },
                onPostClick = { postUri ->
                    navController.navigate(
                        PostThreadRoute(
                            postUri,
                        ),
                    )
                },
                onAuthorClick = { actor -> navController.navigate(ProfileRoute(actor)) },
                onTagClick = { tag -> navController.navigate(TagSearchRoute("#$tag")) },
                onQuoteClick = { post ->
                    timelineViewModel?.setQuoteTarget(post)
                    navController.navigate(ComposePostRoute)
                },
                onCollectionClick = openCollection,
            )
        }
        composable<ActorListRoute> {
            ActorListScreen(
                onBackClick = { safePopBack() },
                onAuthorClick = { actor ->
                    navController.navigate(ProfileRoute(actor))
                },
            )
        }
        composable<CollectionFeedRoute> { backStack ->
            val timelineEntry =
                remember(backStack) {
                    runCatching { navController.getBackStackEntry(TimelineRoute) }.getOrNull()
                }
            val timelineViewModel: TimelineViewModel? =
                timelineEntry?.let { hiltViewModel(it) }
            CollectionFeedScreen(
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
    }
}
