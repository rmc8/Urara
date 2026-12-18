package com.rmc8.android.urara.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rmc8.android.urara.R
import com.rmc8.android.urara.SharedPostPayload
import com.rmc8.android.urara.ui.components.LocalAccountReportAction
import com.rmc8.android.urara.ui.components.LocalHideReactionCounts
import com.rmc8.android.urara.ui.components.LocalImageLayoutMode
import com.rmc8.android.urara.ui.components.LocalPostExtraActions
import com.rmc8.android.urara.ui.components.PostEditDialog
import com.rmc8.android.urara.ui.components.PostEditHistoryDialog
import com.rmc8.android.urara.ui.components.PostExtraActions
import com.rmc8.android.urara.ui.login.LoginScreen
import com.rmc8.android.urara.ui.notifications.NotificationsViewModel
import com.rmc8.android.urara.ui.theme.UraraTheme
import com.rmc8.android.urara.ui.timeline.CollectionFeedMode
import com.rmc8.android.urara.ui.timeline.PostUiModel
import com.rmc8.android.urara.ui.timeline.QuotedCollectionType
import com.rmc8.android.urara.ui.timeline.QuotedCollectionUiModel
import com.rmc8.android.urara.ui.util.BskyDeepLink
import com.rmc8.android.urara.ui.util.CustomLinkSpan
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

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
    val postEditOverlays by appViewModel.postEditOverlays.collectAsStateWithLifecycle()
    val postEditUi by appViewModel.postEditUi.collectAsStateWithLifecycle()
    val postEditHistoryUi by appViewModel.postEditHistoryUi.collectAsStateWithLifecycle()
    val postEditMentionSuggestions by appViewModel.postEditMentionSuggestions.collectAsStateWithLifecycle()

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
                    SideEffect(currentUserDid) {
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

                        SideEffect(pendingSharePayload) {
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

                        SideEffect(currentUserDid) {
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

                        SideEffect(Unit) {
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
                                /*
                                 * The drawer sheet is expensive to compose (profile header,
                                 * navigation items, icons) and ModalNavigationDrawer always
                                 * invokes drawerContent, even while closed. Defer composing it
                                 * until the drawer is opened, dragged, or has been opened once.
                                 */
                                var hasBeenOpened by remember { mutableStateOf(false) }
                                if (!hasBeenOpened) {
                                    LaunchedEffect(drawerState) {
                                        var lastOffset: Float? = null
                                        snapshotFlow { drawerState.drawerOffset.value }
                                            .collect { offset ->
                                                if (offset.isFinite()) {
                                                    val previous = lastOffset
                                                    if (previous != null && offset != previous) {
                                                        hasBeenOpened = true
                                                    }
                                                    lastOffset = offset
                                                }
                                            }
                                    }
                                }
                                val isDrawerRevealed =
                                    !drawerState.isClosed ||
                                        drawerState.targetValue == DrawerValue.Open
                                if (hasBeenOpened || isDrawerRevealed) {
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
                                }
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
                                            editedPosts = postEditOverlays,
                                            onEditPost = { post -> appViewModel.openPostEdit(post) },
                                            onOpenEditHistory = { post -> appViewModel.openPostEditHistory(post) },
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
                                    UraraNavHost(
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
                                }
                            }
                        }
                        if (postEditUi.visible) {
                            val onMentionQueryChange: (String?) -> Unit =
                                remember(appViewModel) {
                                    { query ->
                                        appViewModel.updatePostEditMentionQuery(query)
                                    }
                                }
                            val onPostEditDismiss =
                                remember(appViewModel) {
                                    { appViewModel.closePostEdit() }
                                }
                            val onPostEditSave:
                                (String, List<CustomLinkSpan>, List<String>, List<String>?, List<String>) -> Unit =
                                remember(appViewModel) {
                                    { text, customLinks, langs, alts, labels ->
                                        appViewModel.savePostEdit(text, customLinks, langs, alts, labels)
                                    }
                                }
                            PostEditDialog(
                                state = postEditUi,
                                mentionSuggestions = postEditMentionSuggestions,
                                onMentionQueryChange = onMentionQueryChange,
                                onDismiss = onPostEditDismiss,
                                onSave = onPostEditSave,
                            )
                        }
                        if (postEditHistoryUi.visible) {
                            val onPostEditHistoryDismiss =
                                remember(appViewModel) {
                                    { appViewModel.closePostEditHistory() }
                                }
                            PostEditHistoryDialog(
                                state = postEditHistoryUi,
                                onDismiss = onPostEditHistoryDismiss,
                            )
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

/*
 * The drawer's offset is exposed as a State through the deprecated property; currentOffset
 * throws before the drawer's anchors are laid out, so observe the State instead to detect
 * drags that start while the drawer is still closed.
 */
@Suppress("DEPRECATION")
private val DrawerState.drawerOffset: State<Float>
    get() = offset
