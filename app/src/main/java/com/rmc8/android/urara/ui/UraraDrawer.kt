package com.rmc8.android.urara.ui

import com.rmc8.android.urara.ui.util.CountFormatter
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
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
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.local.AppPreferencesStore
import com.rmc8.android.urara.data.local.DraftStore
import com.rmc8.android.urara.data.local.LocalAppSettings
import com.rmc8.android.urara.data.local.PostDraft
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
import com.rmc8.android.urara.ui.profile.StarterPackDetailScreen
import com.rmc8.android.urara.ui.profile.ProfileViewModel
import com.rmc8.android.urara.ui.search.SearchScreen
import com.rmc8.android.urara.ui.settings.AdvancedSettingsScreen
import com.rmc8.android.urara.ui.settings.ContentAndMediaSettingsScreen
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

@Composable
internal fun UraraDrawerSheet(
    currentProfile: AuthorProfile?,
    currentUserHandle: String,
    onNavigate: (Any) -> Unit,
    onSwitchAccountClick: () -> Unit,
    onSignOutClick: () -> Unit,
) {
                    ModalDrawerSheet(modifier = Modifier.width(300.dp)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onNavigate(MyProfileRoute)
                                }
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            UserAvatar(
                                avatarUrl = currentProfile?.avatar,
                                size = 56.dp,
                            )
                            val resolvedHandle = currentProfile?.handle?.takeIf { it.isNotBlank() }
                                ?: currentUserHandle.orEmpty()
                            Text(
                                text = currentProfile?.displayName?.takeIf { it.isNotBlank() }
                                    ?: resolvedHandle.ifBlank { stringResource(R.string.nav_profile) },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (resolvedHandle.isNotBlank()) {
                                Text(
                                    text = "@$resolvedHandle",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            val profile = currentProfile
                            if (profile != null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "${CountFormatter.formatCompact(profile.followersCount)} ${stringResource(R.string.profile_followers_label)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "${CountFormatter.formatCompact(profile.followsCount)} ${stringResource(R.string.profile_following_label)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            NavigationDrawerItem(
                                label = { Text(stringResource(R.string.drawer_switch_account)) },
                                selected = false,
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.ManageAccounts,
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    onSwitchAccountClick()
                                },
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                            NavigationDrawerItem(
                                label = { Text(stringResource(R.string.profile_edit)) },
                                selected = false,
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    onNavigate(EditProfileRoute)
                                },
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                            NavigationDrawerItem(
                                label = { Text(stringResource(R.string.drawer_feeds)) },
                                selected = false,
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Tag,
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    onNavigate(FeedsRoute)
                                },
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                            NavigationDrawerItem(
                                label = { Text(stringResource(R.string.drawer_bookmarks)) },
                                selected = false,
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.BookmarkBorder,
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    onNavigate(BookmarksRoute)
                                },
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                            NavigationDrawerItem(
                                label = { Text(stringResource(R.string.drawer_theme)) },
                                selected = false,
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Palette,
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    onNavigate(ThemeSettingsRoute)
                                },
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                            NavigationDrawerItem(
                                label = { Text(stringResource(R.string.drawer_language)) },
                                selected = false,
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Language,
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    onNavigate(LanguageSettingsRoute)
                                },
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                            NavigationDrawerItem(
                                label = { Text(stringResource(R.string.drawer_advanced_settings)) },
                                selected = false,
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Tune,
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    onNavigate(AdvancedSettingsRoute)
                                },
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        }
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        NavigationDrawerItem(
                            label = { Text(stringResource(R.string.cd_sign_out)) },
                            selected = false,
                            icon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                onSignOutClick()
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
}
