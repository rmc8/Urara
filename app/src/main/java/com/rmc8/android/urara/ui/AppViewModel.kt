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
import com.rmc8.android.urara.data.remote.model.PostEditException
import com.rmc8.android.urara.data.remote.model.PostEditFailure
import com.rmc8.android.urara.ui.bookmarks.BookmarksScreen
import com.rmc8.android.urara.ui.chat.ChatConvoScreen
import com.rmc8.android.urara.ui.chat.ChatScreen
import com.rmc8.android.urara.ui.components.LocalAccountReportAction
import com.rmc8.android.urara.ui.components.LocalHideReactionCounts
import com.rmc8.android.urara.ui.components.LocalImageLayoutMode
import com.rmc8.android.urara.ui.components.LocalPostExtraActions
import com.rmc8.android.urara.ui.components.PostExtraActions
import com.rmc8.android.urara.ui.components.ReportReasonDialog
import com.rmc8.android.urara.ui.components.StandardSiteReactionState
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
import com.rmc8.android.urara.ui.timeline.ExternalLinkUiModel
import com.rmc8.android.urara.ui.timeline.PostUiModel
import com.rmc8.android.urara.ui.timeline.QuotedCollectionType
import com.rmc8.android.urara.ui.timeline.QuotedCollectionUiModel
import com.rmc8.android.urara.ui.timeline.StandardSiteKind
import com.rmc8.android.urara.ui.timeline.TimelineScreen
import com.rmc8.android.urara.ui.timeline.TimelineViewModel
import com.rmc8.android.urara.ui.timeline.toUiModel
import com.rmc8.android.urara.ui.util.BskyDeepLink
import com.rmc8.android.urara.ui.util.CountFormatter
import com.rmc8.android.urara.ui.util.CustomLinkSpan
import com.rmc8.android.urara.ui.util.PostEditRules
import com.rmc8.android.urara.ui.util.RichTextFacetBuilder
import com.rmc8.android.urara.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.time.Instant
import javax.inject.Inject

sealed interface AuthState {
    data object Loading : AuthState

    data object Unauthenticated : AuthState

    data object Authenticated : AuthState
}

@HiltViewModel
class AppViewModel
    @Inject
    constructor(
        private val sessionStore: SessionStore,
        private val atProtoClient: AtProtoClient,
        private val themePreferencesStore: ThemePreferencesStore,
        private val appPreferencesStore: AppPreferencesStore,
        private val draftStore: DraftStore,
    ) : ViewModel() {
        val authState: StateFlow<AuthState> =
            sessionStore.sessionFlow
                .map { session ->
                    if (session == null) AuthState.Unauthenticated else AuthState.Authenticated
                }.stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = AuthState.Loading,
                )

        val themeSettings: StateFlow<ThemeSettings> =
            themePreferencesStore.settingsFlow
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = ThemeSettings(),
                )

        val localAppSettings: StateFlow<LocalAppSettings> =
            appPreferencesStore.settingsFlow
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = LocalAppSettings(),
                )

        val drafts: StateFlow<List<PostDraft>> =
            draftStore.draftsFlow
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = emptyList(),
                )

        private val _bookmarkedUris = MutableStateFlow<Set<String>>(emptySet())
        val bookmarkedUris: StateFlow<Set<String>> = _bookmarkedUris.asStateFlow()

        val currentUserDid: StateFlow<String?> =
            sessionStore.sessionFlow
                .map { it?.did }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = null,
                )

        val currentUserHandle: StateFlow<String?> =
            sessionStore.sessionFlow
                .map { it?.handle }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = null,
                )

        val activeSession: StateFlow<UserSession?> =
            sessionStore.sessionFlow
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = null,
                )

        val savedAccounts: StateFlow<List<UserSession>> =
            sessionStore.accountsFlow
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = emptyList(),
                )

        private val _currentProfile = MutableStateFlow<AuthorProfile?>(null)
        val currentProfile: StateFlow<AuthorProfile?> = _currentProfile.asStateFlow()
        private val _hiddenPostUris = MutableStateFlow<Set<String>>(emptySet())
        val hiddenPostUris: StateFlow<Set<String>> = _hiddenPostUris.asStateFlow()
        private val _mutedThreadRoots = MutableStateFlow<Set<String>>(emptySet())
        val mutedThreadRoots: StateFlow<Set<String>> = _mutedThreadRoots.asStateFlow()
        private val _standardSiteReactions = MutableStateFlow<Map<String, StandardSiteReactionState>>(emptyMap())
        val standardSiteReactions: StateFlow<Map<String, StandardSiteReactionState>> = _standardSiteReactions.asStateFlow()
        private val _postEditOverlays = MutableStateFlow<Map<String, PostEditOverlay>>(emptyMap())
        val postEditOverlays: StateFlow<Map<String, PostEditOverlay>> = _postEditOverlays.asStateFlow()
        private val _postEditUi = MutableStateFlow(PostEditUiState())
        val postEditUi: StateFlow<PostEditUiState> = _postEditUi.asStateFlow()
        private val _postEditHistoryUi = MutableStateFlow(PostEditHistoryUiState())
        val postEditHistoryUi: StateFlow<PostEditHistoryUiState> = _postEditHistoryUi.asStateFlow()
        private val _postEditMentionSuggestions = MutableStateFlow<List<AuthorProfile>>(emptyList())
        val postEditMentionSuggestions: StateFlow<List<AuthorProfile>> = _postEditMentionSuggestions.asStateFlow()
        private var postEditMentionSearchJob: Job? = null

        init {
            viewModelScope.launch {
                // Collect only the active account id: fetchProfileFor() writes the profile back
                // into the session store, which re-emits sessionFlow. Keying on the did alone
                // keeps that write from re-triggering this collector in a loop.
                sessionStore.sessionFlow
                    .map { it?.did }
                    .distinctUntilChanged()
                    .collect { did ->
                        _postEditOverlays.value = emptyMap()
                        _postEditUi.value = PostEditUiState()
                        _postEditHistoryUi.value = PostEditHistoryUiState()
                        clearPostEditMentionSuggestions()
                        if (did == null) {
                            _currentProfile.value = null
                            _hiddenPostUris.value = emptySet()
                            _mutedThreadRoots.value = emptySet()
                        } else {
                            fetchProfileFor(did)
                            runCatching { atProtoClient.getHiddenPosts() }
                                .onSuccess { _hiddenPostUris.value = it }
                        }
                    }
            }
        }

        fun refreshCurrentProfile() {
            viewModelScope.launch {
                val did = sessionStore.getSession()?.did ?: return@launch
                fetchProfileFor(did)
            }
        }

        fun refreshCurrentProfileIfNeeded() {
            if (_currentProfile.value == null) {
                refreshCurrentProfile()
            }
        }

        private suspend fun fetchProfileFor(did: String) {
            runCatching { atProtoClient.getProfile(did) }
                .onSuccess {
                    _currentProfile.value = it
                    sessionStore.updateAccountProfile(
                        did = it.did,
                        displayName = it.displayName,
                        avatarUrl = it.avatar,
                    )
                }
        }

        suspend fun resolveActorDid(actor: String): String? {
            if (actor.startsWith("did:")) return actor
            return runCatching { atProtoClient.resolveHandle(actor) }.getOrNull()
        }

        fun switchAccount(did: String) {
            viewModelScope.launch {
                sessionStore.switchAccount(did)
            }
        }

        fun removeAccount(did: String) {
            viewModelScope.launch {
                sessionStore.removeAccount(did)
            }
        }

        fun logout() {
            viewModelScope.launch {
                sessionStore.clear()
            }
        }

        fun setThemeMode(mode: ThemeMode) {
            viewModelScope.launch {
                themePreferencesStore.setThemeMode(mode)
            }
        }

        fun setPrimaryPostLanguage(languageCode: String) {
            viewModelScope.launch {
                appPreferencesStore.setPrimaryPostLanguage(languageCode)
            }
        }

        fun toggleContentLanguage(languageCode: String) {
            viewModelScope.launch {
                val current = localAppSettings.value.contentLanguages
                val updated = if (languageCode in current) current - languageCode else current + languageCode
                appPreferencesStore.setContentLanguages(updated)
            }
        }

        fun hidePost(
            post: PostUiModel,
            onResult: (Boolean) -> Unit,
        ) {
            viewModelScope.launch {
                runCatching { atProtoClient.hidePost(post.uri) }
                    .onSuccess { updated ->
                        _hiddenPostUris.value = updated
                        onResult(true)
                    }.onFailure { onResult(false) }
            }
        }

        fun toggleMuteThread(
            post: PostUiModel,
            onResult: (muted: Boolean, success: Boolean) -> Unit,
        ) {
            val rootUri = post.replyRootRef?.uri ?: post.uri
            val currentlyMuted = rootUri in _mutedThreadRoots.value
            viewModelScope.launch {
                runCatching {
                    if (currentlyMuted) {
                        atProtoClient.unmuteThread(rootUri)
                    } else {
                        atProtoClient.muteThread(rootUri)
                    }
                }.onSuccess {
                    _mutedThreadRoots.value =
                        if (currentlyMuted) {
                            _mutedThreadRoots.value - rootUri
                        } else {
                            _mutedThreadRoots.value + rootUri
                        }
                    onResult(!currentlyMuted, true)
                }.onFailure {
                    onResult(currentlyMuted, false)
                }
            }
        }

        fun setLightAccentColor(option: AccentColorOption) {
            viewModelScope.launch {
                themePreferencesStore.setLightAccentColor(option)
            }
        }

        fun setDarkAccentColor(option: AccentColorOption) {
            viewModelScope.launch {
                themePreferencesStore.setDarkAccentColor(option)
            }
        }

        fun setFontScale(scale: Float) {
            viewModelScope.launch {
                themePreferencesStore.setFontScale(scale)
            }
        }

        fun saveDraft(draft: PostDraft) {
            viewModelScope.launch { draftStore.saveDraft(draft) }
        }

        fun deleteDraft(id: String) {
            viewModelScope.launch { draftStore.deleteDraft(id) }
        }

        fun refreshBookmarks() {
            viewModelScope.launch {
                runCatching {
                    atProtoClient
                        .getBookmarks(limit = 50)
                        .first
                        .map { it.uri }
                        .toSet()
                }.onSuccess { _bookmarkedUris.value = it }
            }
        }

        fun toggleBookmark(
            post: PostUiModel,
            onResult: (added: Boolean, success: Boolean) -> Unit,
        ) {
            val wasBookmarked = post.uri in _bookmarkedUris.value
            _bookmarkedUris.value =
                if (wasBookmarked) {
                    _bookmarkedUris.value - post.uri
                } else {
                    _bookmarkedUris.value + post.uri
                }
            viewModelScope.launch {
                val result =
                    runCatching {
                        if (wasBookmarked) {
                            atProtoClient.deleteBookmark(post.uri)
                        } else {
                            atProtoClient.createBookmark(post.uri, post.cid)
                        }
                    }
                if (result.isFailure) {
                    _bookmarkedUris.value =
                        if (wasBookmarked) {
                            _bookmarkedUris.value + post.uri
                        } else {
                            _bookmarkedUris.value - post.uri
                        }
                }
                onResult(!wasBookmarked, result.isSuccess)
            }
        }

        fun toggleStandardSiteReaction(link: ExternalLinkUiModel) {
            val subjectUri = link.standardSiteSubjectUri ?: return
            val kind = link.standardSiteKind ?: return
            if (_standardSiteReactions.value[subjectUri]?.reactionUri == "pending") return
            val isPublication = kind == StandardSiteKind.PUBLICATION
            val existing = _standardSiteReactions.value[subjectUri]
            val currentUri = if (existing != null) existing.reactionUri else link.standardSiteLikeUri
            val baseCount = existing?.likeCount ?: link.standardSiteLikeCount
            val optimisticUri = if (currentUri != null) null else "pending"
            val optimisticCount =
                if (currentUri != null) {
                    (baseCount - 1).coerceAtLeast(0)
                } else {
                    baseCount + 1
                }
            _standardSiteReactions.update {
                it + (subjectUri to StandardSiteReactionState(optimisticUri, optimisticCount))
            }
            viewModelScope.launch {
                runCatching {
                    atProtoClient.toggleStandardSiteReaction(subjectUri, isPublication, currentUri)
                }.onSuccess { newUri ->
                    _standardSiteReactions.update {
                        it + (subjectUri to StandardSiteReactionState(newUri, optimisticCount))
                    }
                }.onFailure {
                    _standardSiteReactions.update {
                        it + (subjectUri to StandardSiteReactionState(currentUri, baseCount))
                    }
                }
            }
        }

        fun reportPost(
            post: PostUiModel,
            reasonType: String,
            note: String,
            onResult: (Boolean) -> Unit,
        ) {
            viewModelScope.launch {
                val ok =
                    runCatching {
                        atProtoClient.createPostReport(post.uri, post.cid, reasonType, note)
                    }.isSuccess
                onResult(ok)
            }
        }

        fun reportAccount(
            did: String,
            reasonType: String,
            note: String,
            onResult: (Boolean) -> Unit,
        ) {
            viewModelScope.launch {
                val ok =
                    runCatching {
                        atProtoClient.createAccountReport(did, reasonType, note)
                    }.isSuccess
                onResult(ok)
            }
        }

        fun openPostEdit(post: PostUiModel) {
            val canEdit =
                PostEditRules.canEditPost(
                    isOwnPost = true,
                    editedAt = post.editedAt,
                    indexedAt = post.indexedAtIso,
                    createdAt = post.createdAtIso,
                )
            if (!canEdit) {
                _postEditUi.value =
                    PostEditUiState(
                        visible = true,
                        post = post,
                        blocked = PostEditBlocked.EXPIRED,
                    )
                return
            }
            _postEditUi.value =
                PostEditUiState(
                    visible = true,
                    loading = true,
                    post = post,
                )
            viewModelScope.launch {
                runCatching {
                    val target = atProtoClient.getPostEditTarget(post.uri)
                    val profile =
                        runCatching { atProtoClient.getProfile(post.authorDid) }.getOrNull()
                    val waitDays =
                        PostEditRules.accountEditWaitDays(
                            profile?.createdAt,
                            System.currentTimeMillis(),
                        )
                    val blocked =
                        when {
                            PostEditRules.editTimeRemaining(post.indexedAtIso, post.createdAtIso) <= 0L -> {
                                PostEditBlocked.EXPIRED
                            }

                            waitDays > 0 -> {
                                PostEditBlocked.ACCOUNT_TOO_NEW
                            }

                            post.cid.isNotBlank() && target.cid != post.cid -> {
                                PostEditBlocked.CHANGED
                            }

                            else -> {
                                null
                            }
                        }
                    _postEditUi.update { current ->
                        if (current.post?.uri != post.uri) {
                            current
                        } else {
                            current.copy(
                                loading = false,
                                target = target,
                                blocked = blocked,
                                waitDays = waitDays,
                            )
                        }
                    }
                }.onFailure { error ->
                    _postEditUi.update { current ->
                        if (current.post?.uri != post.uri) {
                            current
                        } else {
                            current.copy(
                                loading = false,
                                error = error.toUiText(R.string.error_post_edit),
                            )
                        }
                    }
                }
            }
        }

        fun closePostEdit() {
            if (_postEditUi.value.saving) return
            _postEditUi.value = PostEditUiState()
            clearPostEditMentionSuggestions()
        }

        fun updatePostEditMentionQuery(query: String?) {
            postEditMentionSearchJob?.cancel()
            val trimmed = query?.trim().orEmpty()
            if (trimmed.isEmpty()) {
                _postEditMentionSuggestions.value = emptyList()
                return
            }
            postEditMentionSearchJob =
                viewModelScope.launch {
                    delay(180)
                    runCatching { atProtoClient.searchActorsTypeahead(query = trimmed, limit = 8) }
                        .onSuccess { response ->
                            _postEditMentionSuggestions.value = response.actors
                        }.onFailure {
                            _postEditMentionSuggestions.value = emptyList()
                        }
                }
        }

        private fun clearPostEditMentionSuggestions() {
            postEditMentionSearchJob?.cancel()
            _postEditMentionSuggestions.value = emptyList()
        }

        fun savePostEdit(
            text: String,
            customLinks: List<CustomLinkSpan>,
            langs: List<String>,
            alts: List<String>?,
            newLabels: List<String>,
        ) {
            val state = _postEditUi.value
            val post = state.post ?: return
            val target = state.target ?: return
            if (state.saving) return
            val trimmed = text.trim()
            if (trimmed.isEmpty()) return
            val leadingTrim = text.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
            val adjustedLinks =
                customLinks.mapNotNull { span ->
                    val start = (span.startChar - leadingTrim).coerceAtLeast(0)
                    val end = (span.endChar - leadingTrim).coerceAtMost(trimmed.length)
                    if (start < end) span.copy(startChar = start, endChar = end) else null
                }
            _postEditUi.update { it.copy(saving = true, error = null) }
            viewModelScope.launch {
                runCatching {
                    val facets =
                        RichTextFacetBuilder.buildFacets(trimmed, adjustedLinks) { handle ->
                            atProtoClient.resolveHandle(handle)
                        }
                    val response =
                        atProtoClient.updatePostEdit(
                            postUri = post.uri,
                            expectedCid = target.cid,
                            text = trimmed,
                            facets = facets,
                            langs = langs,
                            alts = alts,
                            newLabels = newLabels,
                        )
                    response to facets
                }.onSuccess { (response, facets) ->
                    val overlay =
                        PostEditOverlay(
                            text = trimmed,
                            cid = response.cid,
                            editedAt = Instant.now().toString(),
                            langs = langs,
                            imageAlts = alts,
                            facets = facets,
                        )
                    _postEditOverlays.update { it + (post.uri to overlay) }
                    _postEditUi.value = PostEditUiState()
                    clearPostEditMentionSuggestions()
                }.onFailure { error ->
                    val blocked =
                        when ((error as? PostEditException)?.failure) {
                            PostEditFailure.EXPIRED -> {
                                PostEditBlocked.EXPIRED
                            }

                            PostEditFailure.ACCOUNT_TOO_NEW -> {
                                PostEditBlocked.ACCOUNT_TOO_NEW
                            }

                            PostEditFailure.CHANGED, PostEditFailure.NOT_CONFIRMED -> {
                                PostEditBlocked.CHANGED
                            }

                            else -> {
                                null
                            }
                        }
                    _postEditUi.update { current ->
                        if (!current.saving) {
                            current
                        } else {
                            current.copy(
                                saving = false,
                                blocked = blocked ?: current.blocked,
                                target = if (blocked != null) null else current.target,
                                error =
                                    if (blocked == null) {
                                        error.toUiText(R.string.error_post_edit)
                                    } else {
                                        null
                                    },
                            )
                        }
                    }
                }
            }
        }

        fun openPostEditHistory(post: PostUiModel) {
            _postEditHistoryUi.value =
                PostEditHistoryUiState(
                    visible = true,
                    loading = true,
                    postUri = post.uri,
                )
            viewModelScope.launch {
                runCatching { atProtoClient.getPostVersions(post.uri) }
                    .onSuccess { versions ->
                        _postEditHistoryUi.update { current ->
                            if (current.postUri != post.uri) {
                                current
                            } else {
                                current.copy(
                                    loading = false,
                                    versions = versions.map { it.toUiModel() },
                                )
                            }
                        }
                    }.onFailure { error ->
                        _postEditHistoryUi.update { current ->
                            if (current.postUri != post.uri) {
                                current
                            } else {
                                current.copy(
                                    loading = false,
                                    error = error.toUiText(R.string.error_network),
                                )
                            }
                        }
                    }
            }
        }

        fun closePostEditHistory() {
            _postEditHistoryUi.value = PostEditHistoryUiState()
        }
    }
