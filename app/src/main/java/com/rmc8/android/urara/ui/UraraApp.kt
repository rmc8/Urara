package com.rmc8.android.urara.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.navigation.toRoute
import com.rmc8.android.urara.R
import com.rmc8.android.urara.SharedPostPayload
import com.rmc8.android.urara.data.local.AccentColorOption
import com.rmc8.android.urara.data.local.AppPreferencesStore
import com.rmc8.android.urara.data.local.DraftStore
import com.rmc8.android.urara.data.local.LocalAppSettings
import com.rmc8.android.urara.data.local.PostDraft
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.local.ThemeMode
import com.rmc8.android.urara.data.local.ThemePreferencesStore
import com.rmc8.android.urara.data.local.ThemeSettings
import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.model.AuthorProfile
import com.rmc8.android.urara.ui.bookmarks.BookmarksScreen
import com.rmc8.android.urara.ui.chat.ChatConvoScreen
import com.rmc8.android.urara.ui.chat.ChatScreen
import com.rmc8.android.urara.ui.components.LocalAccountReportAction
import com.rmc8.android.urara.ui.components.LocalHideReactionCounts
import com.rmc8.android.urara.ui.components.LocalImageLayoutMode
import com.rmc8.android.urara.ui.components.LocalPostExtraActions
import com.rmc8.android.urara.ui.components.PostExtraActions
import com.rmc8.android.urara.ui.components.ReportReasonDialog
import com.rmc8.android.urara.ui.components.UserAvatar
import com.rmc8.android.urara.ui.feeds.FeedsScreen
import com.rmc8.android.urara.ui.login.LoginScreen
import com.rmc8.android.urara.ui.notifications.NotificationsScreen
import com.rmc8.android.urara.ui.notifications.NotificationsViewModel
import com.rmc8.android.urara.ui.profile.ActorListMode
import com.rmc8.android.urara.ui.profile.ActorListScreen
import com.rmc8.android.urara.ui.profile.EditProfileScreen
import com.rmc8.android.urara.ui.profile.ProfileScreen
import com.rmc8.android.urara.ui.profile.ProfileSearchScreen
import com.rmc8.android.urara.ui.profile.ProfileViewModel
import com.rmc8.android.urara.ui.profile.StarterPackDetailScreen
import com.rmc8.android.urara.ui.search.SearchScreen
import com.rmc8.android.urara.ui.settings.AdvancedSettingsScreen
import com.rmc8.android.urara.ui.settings.ContentAndMediaSettingsScreen
import com.rmc8.android.urara.ui.settings.ExperimentalSettingsScreen
import com.rmc8.android.urara.ui.settings.LanguageSettingsScreen
import com.rmc8.android.urara.ui.settings.ModerationScreen
import com.rmc8.android.urara.ui.settings.NotificationSettingsScreen
import com.rmc8.android.urara.ui.settings.PrivacyAndAccountScreen
import com.rmc8.android.urara.ui.settings.ThemeSettingsScreen
import com.rmc8.android.urara.ui.theme.UraraTheme
import com.rmc8.android.urara.ui.thread.PostQuotesScreen
import com.rmc8.android.urara.ui.thread.PostReactionsScreen
import com.rmc8.android.urara.ui.thread.PostThreadScreen
import com.rmc8.android.urara.ui.timeline.CollectionFeedMode
import com.rmc8.android.urara.ui.timeline.CollectionFeedScreen
import com.rmc8.android.urara.ui.timeline.ComposePostScreen
import com.rmc8.android.urara.ui.timeline.PostUiModel
import com.rmc8.android.urara.ui.timeline.QuotedCollectionType
import com.rmc8.android.urara.ui.timeline.QuotedCollectionUiModel
import com.rmc8.android.urara.ui.timeline.TimelineScreen
import com.rmc8.android.urara.ui.timeline.TimelineViewModel
import com.rmc8.android.urara.ui.util.BskyDeepLink
import com.rmc8.android.urara.ui.util.CountFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import javax.inject.Inject

@kotlinx.serialization.Serializable
data object ExperimentalSettingsRoute

@Composable
fun UraraApp(
    appViewModel: AppViewModel = hiltViewModel(),
    pendingSharePayload: SharedPostPayload? = null,
    onConsumeSharePayload: () -> Unit = {},
    pendingDeepLink: BskyDeepLink? = null,
    onConsumeDeepLink: () -> Unit = {},
) {
    val authState by appViewModel.authState.collectAsStateWithLifecycle()
    val themeSettings by appViewModel.themeSettings.collectAsStateWithLifecycle()
    val localAppSettings by appViewModel.localAppSettings.collectAsStateWithLifecycle()
    val drafts by appViewModel.drafts.collectAsStateWithLifecycle()
    val bookmarkedUris by appViewModel.bookmarkedUris.collectAsStateWithLifecycle()
    val hiddenPostUris by appViewModel.hiddenPostUris.collectAsStateWithLifecycle()
    val mutedThreadRoots by appViewModel.mutedThreadRoots.collectAsStateWithLifecycle()
    val standardSiteReactions by appViewModel.standardSiteReactions.collectAsStateWithLifecycle()

    UraraTheme(themeSettings = themeSettings) {
        CompositionLocalProvider(
            LocalHideReactionCounts provides (localAppSettings.hideReactionCounts || localAppSettings.zenMode),
            LocalImageLayoutMode provides localAppSettings.imageLayoutMode,
        ) {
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
                    val activeSession by appViewModel.activeSession.collectAsStateWithLifecycle()
                    val currentUserDid by appViewModel.currentUserDid.collectAsStateWithLifecycle()
                    val savedAccounts by appViewModel.savedAccounts.collectAsStateWithLifecycle()
                    val notificationsViewModel: NotificationsViewModel = hiltViewModel()
                    LaunchedEffect(currentUserDid) {
                        if (currentUserDid != null) {
                            notificationsViewModel.resetForAccountChange()
                            appViewModel.refreshCurrentProfile()
                        }
                    }
                    key(currentUserDid) {
                        val navController = rememberNavController()
                        val notifState by notificationsViewModel.uiState.collectAsStateWithLifecycle()
                        val currentProfile by appViewModel.currentProfile.collectAsStateWithLifecycle()
                        val currentUserHandle by appViewModel.currentUserHandle.collectAsStateWithLifecycle()
                        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                        val drawerScope = rememberCoroutineScope()
                        var showAccountSwitcher by remember { mutableStateOf(false) }
                        var showSignOutConfirm by remember { mutableStateOf(false) }
                        var pendingReportPost by remember { mutableStateOf<PostUiModel?>(null) }
                        val appSnackbarHostState = remember { SnackbarHostState() }
                        val context = LocalContext.current
                        val resources = LocalResources.current

                        LaunchedEffect(pendingSharePayload) {
                            if (pendingSharePayload != null) {
                                navController.navigate(ComposePostRoute) {
                                    launchSingleTop = true
                                }
                            }
                        }

                        LaunchedEffect(pendingDeepLink) {
                            val deepLink = pendingDeepLink ?: return@LaunchedEffect
                            when (deepLink) {
                                is BskyDeepLink.Profile -> {
                                    navController.navigate(ProfileRoute(deepLink.actor))
                                }

                                is BskyDeepLink.Post -> {
                                    val did = appViewModel.resolveActorDid(deepLink.actor) ?: deepLink.actor
                                    navController.navigate(
                                        PostThreadRoute("at://$did/app.bsky.feed.post/${deepLink.rkey}"),
                                    )
                                }

                                is BskyDeepLink.Feed -> {
                                    val did = appViewModel.resolveActorDid(deepLink.actor) ?: deepLink.actor
                                    navController.navigate(
                                        CollectionFeedRoute(
                                            mode = CollectionFeedMode.FEED.name,
                                            uri = "at://$did/app.bsky.feed.generator/${deepLink.rkey}",
                                            title = deepLink.actor,
                                        ),
                                    )
                                }

                                is BskyDeepLink.GraphList -> {
                                    val did = appViewModel.resolveActorDid(deepLink.actor) ?: deepLink.actor
                                    navController.navigate(
                                        CollectionFeedRoute(
                                            mode = CollectionFeedMode.LIST.name,
                                            uri = "at://$did/app.bsky.graph.list/${deepLink.rkey}",
                                            title = deepLink.actor,
                                        ),
                                    )
                                }

                                is BskyDeepLink.StarterPack -> {
                                    val did = appViewModel.resolveActorDid(deepLink.actor) ?: deepLink.actor
                                    navController.navigate(
                                        StarterPackDetailRoute("at://$did/app.bsky.graph.starterpack/${deepLink.rkey}"),
                                    )
                                }
                            }
                            onConsumeDeepLink()
                        }

                        LaunchedEffect(currentUserDid) {
                            if (currentUserDid != null) {
                                appViewModel.refreshBookmarks()
                            }
                        }
                        val comingSoonText = stringResource(R.string.tab_coming_soon)
                        val followersTitle = stringResource(R.string.actor_list_followers)
                        val followingTitle = stringResource(R.string.actor_list_following)
                        val likesTitle = stringResource(R.string.actor_list_likes)
                        val repostsTitle = stringResource(R.string.actor_list_reposts)
                        val backStackEntry by navController.currentBackStackEntryAsState()
                        val currentDest = backStackEntry?.destination

                        LaunchedEffect(Unit) {
                            appViewModel.refreshCurrentProfileIfNeeded()
                        }
                        val showBottomBar =
                            currentDest?.let { dest ->
                                dest.hasRoute<TimelineRoute>() ||
                                    dest.hasRoute<SearchRoute>() ||
                                    dest.hasRoute<NotificationsRoute>() ||
                                    dest.hasRoute<ChatRoute>()
                            } ?: true

                        val navigateTopLevel: (Any) -> Unit = { route ->
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                        val safePopBack: () -> Unit = {
                            if (navController.previousBackStackEntry != null) {
                                navController.popBackStack()
                            }
                        }
                        val navigateFromDrawer: (Any) -> Unit = { route ->
                            drawerScope.launch { drawerState.close() }
                            navController.navigate(route) {
                                launchSingleTop = true
                            }
                        }
                        BackHandler(enabled = drawerState.isOpen) {
                            drawerScope.launch { drawerState.close() }
                        }

                        ModalNavigationDrawer(
                            drawerState = drawerState,
                            gesturesEnabled = showBottomBar,
                            drawerContent = {
                                UraraDrawerSheet(
                                    currentProfile = currentProfile,
                                    currentUserHandle = currentUserHandle.orEmpty(),
                                    onNavigate = { route -> navigateFromDrawer(route) },
                                    onSwitchAccountClick = {
                                        drawerScope.launch { drawerState.close() }
                                        showAccountSwitcher = true
                                    },
                                    onSignOutClick = {
                                        drawerScope.launch { drawerState.close() }
                                        showSignOutConfirm = true
                                    },
                                )
                            },
                        ) {
                            Scaffold(
                                snackbarHost = { SnackbarHost(hostState = appSnackbarHostState) },
                                bottomBar = {
                                    if (showBottomBar) {
                                        Surface(tonalElevation = 2.dp) {
                                            Column(
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .windowInsetsPadding(NavigationBarDefaults.windowInsets),
                                            ) {
                                                HorizontalDivider(
                                                    thickness = 0.5.dp,
                                                    color = MaterialTheme.colorScheme.outlineVariant,
                                                )
                                                Row(
                                                    modifier =
                                                        Modifier
                                                            .fillMaxWidth()
                                                            .height(52.dp),
                                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    TOP_LEVEL_TABS.forEach { tab ->
                                                        val selected =
                                                            when (tab.route) {
                                                                TimelineRoute -> currentDest?.hasRoute<TimelineRoute>() == true
                                                                SearchRoute -> currentDest?.hasRoute<SearchRoute>() == true
                                                                NotificationsRoute -> currentDest?.hasRoute<NotificationsRoute>() == true
                                                                ChatRoute -> currentDest?.hasRoute<ChatRoute>() == true
                                                                else -> false
                                                            }
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier =
                                                                Modifier
                                                                    .weight(1f)
                                                                    .fillMaxSize()
                                                                    .clickable {
                                                                        navigateTopLevel(tab.route)
                                                                    },
                                                        ) {
                                                            BadgedBox(
                                                                badge = {
                                                                    if (tab.route == NotificationsRoute && notifState.unreadCount > 0) {
                                                                        Badge {
                                                                            Text(
                                                                                text =
                                                                                    if (notifState.unreadCount > 99) {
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
                                                                    tint =
                                                                        if (selected) {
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
                                val bottomPadding =
                                    if (showBottomBar) {
                                        PaddingValues(bottom = outerPadding.calculateBottomPadding())
                                    } else {
                                        PaddingValues(0.dp)
                                    }

                                val openCollection: (QuotedCollectionUiModel) -> Unit = { collection ->
                                    val mode =
                                        when (collection.type) {
                                            QuotedCollectionType.FEED -> CollectionFeedMode.FEED
                                            QuotedCollectionType.LIST -> CollectionFeedMode.LIST
                                            QuotedCollectionType.STARTER_PACK -> null
                                        }
                                    if (mode != null && collection.uri.isNotBlank()) {
                                        navController.navigate(
                                            CollectionFeedRoute(
                                                mode = mode.name,
                                                uri = collection.uri,
                                                title = collection.title,
                                            ),
                                        )
                                    }
                                }
                                CompositionLocalProvider(
                                    LocalPostExtraActions provides
                                        PostExtraActions(
                                            bookmarkedUris = bookmarkedUris,
                                            standardSiteReactions = standardSiteReactions,
                                            onStandardSiteReact = { link ->
                                                appViewModel.toggleStandardSiteReaction(link)
                                            },
                                            onToggleBookmark = { post ->
                                                appViewModel.toggleBookmark(post) { added, success ->
                                                    drawerScope.launch {
                                                        appSnackbarHostState.showSnackbar(
                                                            resources.getString(
                                                                when {
                                                                    !success -> R.string.error_network
                                                                    added -> R.string.bookmark_added
                                                                    else -> R.string.bookmark_removed
                                                                },
                                                            ),
                                                        )
                                                    }
                                                }
                                            },
                                            onReportPost = { post -> pendingReportPost = post },
                                            onOpenReactions = { post ->
                                                navController.navigate(PostReactionsRoute(post.uri))
                                            },
                                            hiddenPostUris = hiddenPostUris,
                                            mutedThreadRoots = mutedThreadRoots,
                                            onHidePost = { post ->
                                                appViewModel.hidePost(post) { ok ->
                                                    drawerScope.launch {
                                                        appSnackbarHostState.showSnackbar(
                                                            resources.getString(
                                                                if (ok) R.string.post_hidden_notice else R.string.error_network,
                                                            ),
                                                        )
                                                    }
                                                }
                                            },
                                            onToggleMuteThread = { post ->
                                                appViewModel.toggleMuteThread(post) { muted, ok ->
                                                    drawerScope.launch {
                                                        appSnackbarHostState.showSnackbar(
                                                            resources.getString(
                                                                when {
                                                                    !ok -> R.string.error_network
                                                                    muted -> R.string.thread_muted_notice
                                                                    else -> R.string.thread_unmuted_notice
                                                                },
                                                            ),
                                                        )
                                                    }
                                                }
                                            },
                                        ),
                                    LocalAccountReportAction provides { did, reasonType, note ->
                                        appViewModel.reportAccount(did, reasonType, note) { ok ->
                                            drawerScope.launch {
                                                appSnackbarHostState.showSnackbar(
                                                    resources.getString(
                                                        if (ok) R.string.report_submitted else R.string.error_network,
                                                    ),
                                                )
                                            }
                                        }
                                    },
                                ) {
                                    NavHost(
                                        navController = navController,
                                        startDestination = TimelineRoute,
                                    ) {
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
                            }
                        }
                        UraraGlobalDialogs(
                            expiredSession = activeSession?.takeIf { it.isSessionExpired },
                            isOnAddAccountRoute = currentDest?.hasRoute<AddAccountRoute>() == true,
                            savedAccounts = savedAccounts,
                            currentUserDid = currentUserDid,
                            showAccountSwitcher = showAccountSwitcher,
                            showSignOutConfirm = showSignOutConfirm,
                            pendingReportPost = pendingReportPost,
                            onNavigateToAddAccount = { handle, serviceUrl ->
                                navController.navigate(
                                    if (handle != null || serviceUrl != null) {
                                        AddAccountRoute(
                                            prefillHandle = handle.orEmpty(),
                                            prefillServiceUrl = serviceUrl.orEmpty(),
                                        )
                                    } else {
                                        AddAccountRoute()
                                    },
                                )
                            },
                            onShowAccountSwitcher = { showAccountSwitcher = it },
                            onSelectAccount = { did -> appViewModel.switchAccount(did) },
                            onRemoveAccount = { did -> appViewModel.removeAccount(did) },
                            onLogout = { appViewModel.logout() },
                            onDismissSignOutConfirm = { showSignOutConfirm = false },
                            onDismissReport = { pendingReportPost = null },
                            onSubmitReport = { target, reasonType, note ->
                                pendingReportPost = null
                                appViewModel.reportPost(target, reasonType, note) { ok ->
                                    drawerScope.launch {
                                        appSnackbarHostState.showSnackbar(
                                            resources.getString(
                                                if (ok) R.string.report_submitted else R.string.error_network,
                                            ),
                                        )
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
