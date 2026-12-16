package com.rmc8.android.urara.ui.profile

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.LocalMuteRule
import com.rmc8.android.urara.data.local.LocalMuteStore
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.model.AuthorProfile
import com.rmc8.android.urara.data.remote.model.GeneratorView
import com.rmc8.android.urara.data.remote.model.GetActorFeedsResponse
import com.rmc8.android.urara.data.remote.model.GetActorStarterPacksResponse
import com.rmc8.android.urara.data.remote.model.GetListsResponse
import com.rmc8.android.urara.data.remote.model.ListItemView
import com.rmc8.android.urara.data.remote.model.ListView
import com.rmc8.android.urara.data.remote.model.ListWithMembership
import com.rmc8.android.urara.data.remote.model.StarterPackViewBasic
import com.rmc8.android.urara.data.remote.model.StrongRef
import com.rmc8.android.urara.ui.timeline.PostUiModel
import com.rmc8.android.urara.ui.timeline.toUiModel
import com.rmc8.android.urara.ui.util.PostActions
import com.rmc8.android.urara.ui.util.UiText
import com.rmc8.android.urara.ui.util.replacePost
import com.rmc8.android.urara.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

enum class ProfileTab(
    val feedFilter: String?,
) {
    POSTS("posts_no_replies"),
    REPLIES("posts_with_replies"),
    MEDIA("posts_with_media"),
    VIDEOS("posts_with_video"),
    FEEDS(null),
    LISTS(null),
    STARTER_PACKS(null),
}

data class StarterPackMembershipTarget(
    val pack: StarterPackViewBasic,
    val membershipUri: String? = null,
)

data class ProfileUiState(
    val profile: AuthorProfile? = null,
    val selectedTab: ProfileTab = ProfileTab.POSTS,
    val posts: List<PostUiModel> = emptyList(),
    val feeds: List<GeneratorView> = emptyList(),
    val lists: List<ListView> = emptyList(),
    val starterPacks: List<StarterPackViewBasic> = emptyList(),
    val listsWithMembership: List<ListWithMembership> = emptyList(),
    val starterPackTargets: List<StarterPackMembershipTarget> = emptyList(),
    val currentUserDid: String? = null,
    val isOwnProfile: Boolean = false,
    val isInitialLoading: Boolean = true,
    val isTabLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isUpdatingFollow: Boolean = false,
    val isUpdatingModeration: Boolean = false,
    val isLoadingMemberships: Boolean = false,
    val isUpdatingMembership: Boolean = false,
    val isUpdatingList: Boolean = false,
    val isOpeningMessage: Boolean = false,
    val cursor: String? = null,
    val localMuteRules: List<LocalMuteRule> = emptyList(),
    val mutedWordValues: List<String> = emptyList(),
    val errorMessage: UiText? = null,
) {
    val visiblePosts: List<PostUiModel>
        get() =
            if (localMuteRules.isEmpty() && mutedWordValues.isEmpty()) {
                posts
            } else {
                posts.filterNot { post ->
                    LocalMuteStore.matches(post.text, localMuteRules) ||
                        mutedWordValues.any { word -> post.text.contains(word, ignoreCase = true) }
                }
            }
}

@HiltViewModel
class ProfileViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val atProtoClient: AtProtoClient,
        private val sessionStore: SessionStore,
        private val localMuteStore: LocalMuteStore? = null,
    ) : ViewModel() {
        private val routeActor: String? = savedStateHandle["actor"]
        private var resolvedActor: String? = routeActor?.takeIf { it.isNotBlank() }

        private val _uiState = MutableStateFlow(ProfileUiState())
        val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

        init {
            if (localMuteStore != null) {
                viewModelScope.launch {
                    localMuteStore.rulesFlow.collect { rules ->
                        _uiState.update { it.copy(localMuteRules = rules) }
                    }
                }
            }
            viewModelScope.launch {
                runCatching { atProtoClient.getMutedWords() }
                    .onSuccess { words ->
                        val now = Instant.now()
                        val active =
                            words
                                .filter { word ->
                                    val expires = word.expiresAt
                                    word.value.isNotBlank() && (
                                        expires == null ||
                                            runCatching { Instant.parse(expires).isAfter(now) }.getOrDefault(true)
                                    )
                                }.map { it.value }
                        _uiState.update { it.copy(mutedWordValues = active) }
                    }
            }
            loadInitial()
        }

        fun loadInitial() {
            viewModelScope.launch {
                _uiState.update { it.copy(isInitialLoading = true, errorMessage = null) }
                val session = sessionStore.getSession()
                val target = resolvedActor ?: session?.did
                if (target == null) {
                    _uiState.update {
                        it.copy(
                            isInitialLoading = false,
                            errorMessage = UiText.Resource(R.string.error_no_session),
                        )
                    }
                    return@launch
                }
                resolvedActor = target
                _uiState.update {
                    it.copy(
                        currentUserDid = session?.did,
                        isOwnProfile = session?.did == target || session?.handle == target,
                    )
                }
                fetchProfileAndFeed(actor = target, cursor = null, append = false)
            }
        }

        fun refresh() {
            val target = resolvedActor ?: return
            if (_uiState.value.isRefreshing) return
            viewModelScope.launch {
                _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
                fetchProfileAndTab(actor = target, tab = _uiState.value.selectedTab, cursor = null, append = false)
            }
        }

        fun selectTab(tab: ProfileTab) {
            if (_uiState.value.selectedTab == tab) return
            val target = resolvedActor ?: return
            _uiState.update {
                it.copy(
                    selectedTab = tab,
                    posts = if (tab.feedFilter != null) emptyList() else it.posts,
                    cursor = null,
                    isTabLoading = true,
                    errorMessage = null,
                )
            }
            viewModelScope.launch {
                fetchTabContent(actor = target, tab = tab, cursor = null, append = false)
            }
        }

        fun loadMore() {
            val target = resolvedActor ?: return
            val state = _uiState.value
            val nextCursor = state.cursor ?: return
            if (state.isLoadingMore || state.isInitialLoading || state.isRefreshing || state.isTabLoading) return

            viewModelScope.launch {
                _uiState.update { it.copy(isLoadingMore = true) }
                fetchTabContent(actor = target, tab = state.selectedTab, cursor = nextCursor, append = true)
            }
        }

        private suspend fun fetchProfileAndFeed(
            actor: String,
            cursor: String?,
            append: Boolean,
        ) {
            fetchProfileAndTab(actor = actor, tab = _uiState.value.selectedTab, cursor = cursor, append = append)
        }

        private suspend fun fetchProfileAndTab(
            actor: String,
            tab: ProfileTab,
            cursor: String?,
            append: Boolean,
        ) {
            runCatching {
                coroutineScope {
                    val profileDeferred = async { atProtoClient.getProfile(actor) }
                    val tabDeferred =
                        async {
                            when (tab) {
                                ProfileTab.FEEDS -> atProtoClient.getActorFeeds(actor = actor, cursor = cursor)
                                ProfileTab.LISTS -> atProtoClient.getLists(actor = actor, cursor = cursor)
                                ProfileTab.STARTER_PACKS -> atProtoClient.getActorStarterPacks(actor = actor, cursor = cursor)
                                else -> atProtoClient.getAuthorFeed(actor = actor, cursor = cursor, filter = tab.feedFilter)
                            }
                        }
                    profileDeferred.await() to tabDeferred.await()
                }
            }.onSuccess { (profile, tabResult) ->
                when (tabResult) {
                    is GetActorFeedsResponse -> {
                        _uiState.update { current ->
                            current.copy(
                                profile = profile,
                                isOwnProfile = current.currentUserDid == profile.did,
                                feeds = if (append) current.feeds + tabResult.feeds else tabResult.feeds,
                                cursor = tabResult.cursor,
                                isInitialLoading = false,
                                isTabLoading = false,
                                isRefreshing = false,
                                isLoadingMore = false,
                                errorMessage = null,
                            )
                        }
                    }

                    is GetListsResponse -> {
                        _uiState.update { current ->
                            current.copy(
                                profile = profile,
                                isOwnProfile = current.currentUserDid == profile.did,
                                lists = if (append) current.lists + tabResult.lists else tabResult.lists,
                                cursor = tabResult.cursor,
                                isInitialLoading = false,
                                isTabLoading = false,
                                isRefreshing = false,
                                isLoadingMore = false,
                                errorMessage = null,
                            )
                        }
                    }

                    is GetActorStarterPacksResponse -> {
                        _uiState.update { current ->
                            current.copy(
                                profile = profile,
                                isOwnProfile = current.currentUserDid == profile.did,
                                starterPacks =
                                    if (append) {
                                        current.starterPacks + tabResult.starterPacks
                                    } else {
                                        tabResult.starterPacks
                                    },
                                cursor = tabResult.cursor,
                                isInitialLoading = false,
                                isTabLoading = false,
                                isRefreshing = false,
                                isLoadingMore = false,
                                errorMessage = null,
                            )
                        }
                    }

                    is com.rmc8.android.urara.data.remote.model.TimelineResponse -> {
                        val mappedPosts = filterPostsForTab(tab, tabResult.feed.map { it.toUiModel() })
                        _uiState.update { current ->
                            val existingUris =
                                current.posts
                                    .asSequence()
                                    .map { it.uri }
                                    .toHashSet()
                            current.copy(
                                profile = profile,
                                isOwnProfile = current.currentUserDid == profile.did,
                                posts =
                                    if (append) {
                                        current.posts + mappedPosts.filter { it.uri !in existingUris }
                                    } else {
                                        mappedPosts
                                    },
                                cursor = tabResult.cursor,
                                isInitialLoading = false,
                                isTabLoading = false,
                                isRefreshing = false,
                                isLoadingMore = false,
                                errorMessage = null,
                            )
                        }
                    }
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isInitialLoading = false,
                        isTabLoading = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        errorMessage = error.toUiText(R.string.error_profile_load),
                    )
                }
            }
        }

        private suspend fun fetchTabContent(
            actor: String,
            tab: ProfileTab,
            cursor: String?,
            append: Boolean,
        ) {
            runCatching {
                when (tab) {
                    ProfileTab.FEEDS -> atProtoClient.getActorFeeds(actor = actor, cursor = cursor)
                    ProfileTab.LISTS -> atProtoClient.getLists(actor = actor, cursor = cursor)
                    ProfileTab.STARTER_PACKS -> atProtoClient.getActorStarterPacks(actor = actor, cursor = cursor)
                    else -> atProtoClient.getAuthorFeed(actor = actor, cursor = cursor, filter = tab.feedFilter)
                }
            }.onSuccess { result ->
                when (result) {
                    is GetActorFeedsResponse -> {
                        _uiState.update { current ->
                            current.copy(
                                feeds = if (append) current.feeds + result.feeds else result.feeds,
                                cursor = result.cursor,
                                isTabLoading = false,
                                isLoadingMore = false,
                            )
                        }
                    }

                    is GetListsResponse -> {
                        _uiState.update { current ->
                            current.copy(
                                lists = if (append) current.lists + result.lists else result.lists,
                                cursor = result.cursor,
                                isTabLoading = false,
                                isLoadingMore = false,
                            )
                        }
                    }

                    is com.rmc8.android.urara.data.remote.model.GetActorStarterPacksResponse -> {
                        _uiState.update { current ->
                            current.copy(
                                starterPacks =
                                    if (append) {
                                        current.starterPacks + result.starterPacks
                                    } else {
                                        result.starterPacks
                                    },
                                cursor = result.cursor,
                                isTabLoading = false,
                                isLoadingMore = false,
                            )
                        }
                    }

                    is com.rmc8.android.urara.data.remote.model.TimelineResponse -> {
                        val mappedPosts = filterPostsForTab(tab, result.feed.map { it.toUiModel() })
                        _uiState.update { current ->
                            val existingUris =
                                current.posts
                                    .asSequence()
                                    .map { it.uri }
                                    .toHashSet()
                            current.copy(
                                posts =
                                    if (append) {
                                        current.posts + mappedPosts.filter { it.uri !in existingUris }
                                    } else {
                                        mappedPosts
                                    },
                                cursor = result.cursor,
                                isTabLoading = false,
                                isLoadingMore = false,
                            )
                        }
                    }
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isTabLoading = false,
                        isLoadingMore = false,
                        errorMessage = error.toUiText(R.string.error_profile_load),
                    )
                }
            }
        }

        fun toggleFollow() {
            val currentProfile = _uiState.value.profile ?: return
            if (_uiState.value.isOwnProfile || _uiState.value.isUpdatingFollow) return

            val existingFollowUri = currentProfile.viewer?.following
            val isFollowing = existingFollowUri != null
            val optimisticCount = (currentProfile.followersCount + if (isFollowing) -1 else 1).coerceAtLeast(0)
            val optimisticViewer =
                (
                    currentProfile.viewer ?: com.rmc8.android.urara.data.remote.model
                        .ProfileViewerState()
                ).copy(following = if (isFollowing) null else "pending")

            _uiState.update {
                it.copy(
                    isUpdatingFollow = true,
                    profile =
                        currentProfile.copy(
                            followersCount = optimisticCount,
                            viewer = optimisticViewer,
                        ),
                )
            }

            viewModelScope.launch {
                runCatching {
                    if (isFollowing) {
                        atProtoClient.unfollow(existingFollowUri)
                        null
                    } else {
                        atProtoClient.follow(currentProfile.did).uri
                    }
                }.onSuccess { newFollowUri ->
                    _uiState.update { state ->
                        val latestProfile = state.profile ?: return@update state
                        state.copy(
                            isUpdatingFollow = false,
                            profile =
                                latestProfile.copy(
                                    viewer =
                                        (
                                            latestProfile.viewer
                                                ?: com.rmc8.android.urara.data.remote.model
                                                    .ProfileViewerState()
                                        ).copy(following = newFollowUri),
                                ),
                        )
                    }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isUpdatingFollow = false,
                            profile = currentProfile,
                            errorMessage = error.toUiText(R.string.error_follow_update),
                        )
                    }
                }
            }
        }

        fun toggleLike(post: PostUiModel) {
            PostActions.toggleLike(post, atProtoClient, viewModelScope, ::updatePost)
        }

        fun toggleRepost(post: PostUiModel) {
            PostActions.toggleRepost(post, atProtoClient, viewModelScope, ::updatePost)
        }

        fun deletePost(postUri: String) {
            PostActions.deletePost(
                postUri = postUri,
                client = atProtoClient,
                scope = viewModelScope,
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(posts = state.posts.filterNot { it.uri == postUri })
                    }
                },
                onError = { error ->
                    _uiState.update { it.copy(errorMessage = error.toUiText(R.string.error_post_delete)) }
                },
            )
        }

        fun togglePinPost(post: PostUiModel) {
            val currentState = _uiState.value
            val currentlyPinned = post.isPinned || (currentState.profile?.pinnedPost?.uri == post.uri)
            val targetRef = if (currentlyPinned) null else StrongRef(uri = post.uri, cid = post.cid)
            viewModelScope.launch {
                runCatching {
                    atProtoClient.setPinnedPost(targetRef)
                }.onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            profile = state.profile?.copy(pinnedPost = targetRef),
                            posts =
                                state.posts.map { p ->
                                    p.copy(isPinned = targetRef != null && p.uri == targetRef.uri)
                                },
                        )
                    }
                    refresh()
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(errorMessage = error.toUiText(R.string.error_network))
                    }
                }
            }
        }

        fun toggleMute() {
            val currentProfile = _uiState.value.profile ?: return
            if (_uiState.value.isOwnProfile || _uiState.value.isUpdatingModeration) return

            val wasMuted = currentProfile.viewer?.muted == true
            val optimisticViewer =
                (
                    currentProfile.viewer ?: com.rmc8.android.urara.data.remote.model
                        .ProfileViewerState()
                ).copy(muted = !wasMuted)

            _uiState.update {
                it.copy(
                    isUpdatingModeration = true,
                    profile = currentProfile.copy(viewer = optimisticViewer),
                )
            }

            viewModelScope.launch {
                runCatching {
                    if (wasMuted) {
                        atProtoClient.unmuteActor(currentProfile.did)
                    } else {
                        atProtoClient.muteActor(currentProfile.did)
                    }
                }.onSuccess {
                    _uiState.update { it.copy(isUpdatingModeration = false) }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isUpdatingModeration = false,
                            profile = currentProfile,
                            errorMessage = error.toUiText(R.string.error_profile_load),
                        )
                    }
                }
            }
        }

        fun toggleBlock() {
            val currentProfile = _uiState.value.profile ?: return
            if (_uiState.value.isOwnProfile || _uiState.value.isUpdatingModeration) return

            val existingBlockUri = currentProfile.viewer?.blocking
            val wasBlocked = existingBlockUri != null
            val optimisticViewer =
                (
                    currentProfile.viewer ?: com.rmc8.android.urara.data.remote.model
                        .ProfileViewerState()
                ).copy(blocking = if (wasBlocked) null else "pending")

            _uiState.update {
                it.copy(
                    isUpdatingModeration = true,
                    profile = currentProfile.copy(viewer = optimisticViewer),
                )
            }

            viewModelScope.launch {
                runCatching {
                    if (wasBlocked) {
                        atProtoClient.unblockActor(existingBlockUri)
                        null
                    } else {
                        atProtoClient.blockActor(currentProfile.did).uri
                    }
                }.onSuccess { newBlockUri ->
                    _uiState.update { state ->
                        val latest = state.profile ?: return@update state
                        state.copy(
                            isUpdatingModeration = false,
                            profile =
                                latest.copy(
                                    viewer =
                                        (
                                            latest.viewer ?: com.rmc8.android.urara.data.remote.model
                                                .ProfileViewerState()
                                        ).copy(
                                            blocking = newBlockUri,
                                            // Blocking removes any follow relationship, so the
                                            // "Follows you" chip must not linger.
                                            followedBy = if (newBlockUri != null) null else latest.viewer?.followedBy,
                                        ),
                                ),
                        )
                    }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isUpdatingModeration = false,
                            profile = currentProfile,
                            errorMessage = error.toUiText(R.string.error_profile_load),
                        )
                    }
                }
            }
        }

        fun loadListsWithMembership() {
            val targetDid = _uiState.value.profile?.did ?: return
            viewModelScope.launch {
                _uiState.update { it.copy(isLoadingMemberships = true) }
                runCatching {
                    atProtoClient.getListsWithMembership(actor = targetDid).listsWithMembership
                }.onSuccess { items ->
                    _uiState.update {
                        it.copy(
                            listsWithMembership = items,
                            isLoadingMemberships = false,
                        )
                    }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingMemberships = false,
                            errorMessage = error.toUiText(R.string.error_network),
                        )
                    }
                }
            }
        }

        fun toggleListMembership(item: ListWithMembership) {
            val targetDid = _uiState.value.profile?.did ?: return
            if (_uiState.value.isUpdatingMembership) return
            val existingUri = item.listItem?.uri
            viewModelScope.launch {
                _uiState.update { it.copy(isUpdatingMembership = true) }
                if (existingUri != null) {
                    runCatching {
                        atProtoClient.removeListItem(existingUri)
                    }.onSuccess {
                        _uiState.update { state ->
                            state.copy(
                                isUpdatingMembership = false,
                                listsWithMembership =
                                    state.listsWithMembership.map { entry ->
                                        if (entry.list.uri == item.list.uri) entry.copy(listItem = null) else entry
                                    },
                            )
                        }
                    }.onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isUpdatingMembership = false,
                                errorMessage = error.toUiText(R.string.error_network),
                            )
                        }
                    }
                } else {
                    runCatching {
                        atProtoClient.addListItem(listUri = item.list.uri, subjectDid = targetDid)
                    }.onSuccess { created ->
                        _uiState.update { state ->
                            state.copy(
                                isUpdatingMembership = false,
                                listsWithMembership =
                                    state.listsWithMembership.map { entry ->
                                        if (entry.list.uri == item.list.uri) {
                                            entry.copy(listItem = ListItemView(uri = created.uri))
                                        } else {
                                            entry
                                        }
                                    },
                            )
                        }
                    }.onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isUpdatingMembership = false,
                                errorMessage = error.toUiText(R.string.error_network),
                            )
                        }
                    }
                }
            }
        }

        fun createStarterPack(
            name: String,
            description: String?,
            onDone: (Boolean) -> Unit,
        ) {
            if (_uiState.value.isUpdatingList) return
            viewModelScope.launch {
                _uiState.update { it.copy(isUpdatingList = true, errorMessage = null) }
                runCatching {
                    atProtoClient.createStarterPack(name = name, description = description)
                }.onSuccess {
                    _uiState.update { it.copy(isUpdatingList = false) }
                    refresh()
                    onDone(true)
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isUpdatingList = false,
                            errorMessage = error.toUiText(R.string.error_network),
                        )
                    }
                    onDone(false)
                }
            }
        }

        fun createList(
            name: String,
            description: String?,
            purpose: String,
            onDone: (Boolean) -> Unit,
        ) {
            if (_uiState.value.isUpdatingList) return
            viewModelScope.launch {
                _uiState.update { it.copy(isUpdatingList = true, errorMessage = null) }
                runCatching {
                    atProtoClient.createList(name = name, purpose = purpose, description = description)
                }.onSuccess {
                    _uiState.update { it.copy(isUpdatingList = false) }
                    refreshLists()
                    onDone(true)
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isUpdatingList = false,
                            errorMessage = error.toUiText(R.string.error_network),
                        )
                    }
                    onDone(false)
                }
            }
        }

        fun updateList(
            listUri: String,
            name: String,
            purpose: String,
            description: String?,
            onDone: (Boolean) -> Unit,
        ) {
            if (_uiState.value.isUpdatingList) return
            viewModelScope.launch {
                _uiState.update { it.copy(isUpdatingList = true, errorMessage = null) }
                runCatching {
                    atProtoClient.updateList(
                        listUri = listUri,
                        name = name,
                        purpose = purpose,
                        description = description,
                    )
                }.onSuccess {
                    _uiState.update { it.copy(isUpdatingList = false) }
                    refreshLists()
                    onDone(true)
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isUpdatingList = false,
                            errorMessage = error.toUiText(R.string.error_network),
                        )
                    }
                    onDone(false)
                }
            }
        }

        fun deleteList(
            listUri: String,
            onDone: (Boolean) -> Unit,
        ) {
            if (_uiState.value.isUpdatingList) return
            viewModelScope.launch {
                _uiState.update { it.copy(isUpdatingList = true, errorMessage = null) }
                runCatching {
                    atProtoClient.deleteList(listUri)
                }.onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            isUpdatingList = false,
                            lists = state.lists.filterNot { it.uri == listUri },
                        )
                    }
                    refreshLists()
                    onDone(true)
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isUpdatingList = false,
                            errorMessage = error.toUiText(R.string.error_network),
                        )
                    }
                    onDone(false)
                }
            }
        }

        private fun refreshLists() {
            val target = resolvedActor ?: _uiState.value.profile?.did ?: return
            viewModelScope.launch {
                runCatching {
                    atProtoClient.getLists(actor = target)
                }.onSuccess { response ->
                    _uiState.update { it.copy(lists = response.lists) }
                }
            }
        }

        fun loadStarterPackMemberships() {
            val targetDid = _uiState.value.profile?.did ?: return
            val ownDid = _uiState.value.currentUserDid ?: return
            viewModelScope.launch {
                _uiState.update { it.copy(isLoadingMemberships = true) }
                runCatching {
                    val packs = atProtoClient.getActorStarterPacks(actor = ownDid).starterPacks
                    val ownMembershipsByList = atProtoClient.listOwnListItemsForSubject(targetDid)
                    packs.filter { it.record.list.isNotBlank() }.map { pack ->
                        StarterPackMembershipTarget(
                            pack = pack,
                            membershipUri = ownMembershipsByList[pack.record.list],
                        )
                    }
                }.onSuccess { targets ->
                    _uiState.update {
                        it.copy(
                            starterPackTargets = targets,
                            isLoadingMemberships = false,
                        )
                    }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingMemberships = false,
                            errorMessage = error.toUiText(R.string.error_network),
                        )
                    }
                }
            }
        }

        fun toggleStarterPackMembership(target: StarterPackMembershipTarget) {
            val targetDid = _uiState.value.profile?.did ?: return
            val listUri =
                target.pack.record.list
                    .takeIf { it.isNotBlank() } ?: return
            if (_uiState.value.isUpdatingMembership) return
            val existingUri = target.membershipUri
            viewModelScope.launch {
                _uiState.update { it.copy(isUpdatingMembership = true) }
                if (existingUri != null) {
                    runCatching {
                        atProtoClient.removeListItem(existingUri)
                    }.onSuccess {
                        _uiState.update { state ->
                            state.copy(
                                isUpdatingMembership = false,
                                starterPackTargets =
                                    state.starterPackTargets.map { entry ->
                                        if (entry.pack.uri == target.pack.uri) entry.copy(membershipUri = null) else entry
                                    },
                            )
                        }
                    }.onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isUpdatingMembership = false,
                                errorMessage = error.toUiText(R.string.error_network),
                            )
                        }
                    }
                } else {
                    runCatching {
                        atProtoClient.addListItem(listUri = listUri, subjectDid = targetDid)
                    }.onSuccess { created ->
                        _uiState.update { state ->
                            state.copy(
                                isUpdatingMembership = false,
                                starterPackTargets =
                                    state.starterPackTargets.map { entry ->
                                        if (entry.pack.uri == target.pack.uri) {
                                            entry.copy(membershipUri = created.uri)
                                        } else {
                                            entry
                                        }
                                    },
                            )
                        }
                    }.onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isUpdatingMembership = false,
                                errorMessage = error.toUiText(R.string.error_network),
                            )
                        }
                    }
                }
            }
        }

        fun openDirectMessage(onConvoReady: (convoId: String, title: String) -> Unit) {
            val profile = _uiState.value.profile ?: return
            if (_uiState.value.isOpeningMessage) return
            viewModelScope.launch {
                _uiState.update { it.copy(isOpeningMessage = true) }
                runCatching {
                    atProtoClient.getConvoForMembers(profile.did)
                }.onSuccess { convo ->
                    _uiState.update { it.copy(isOpeningMessage = false) }
                    val title = profile.displayName?.takeIf { it.isNotBlank() } ?: profile.handle
                    onConvoReady(convo.id, title)
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isOpeningMessage = false,
                            errorMessage = error.toUiText(R.string.error_network),
                        )
                    }
                }
            }
        }

        fun logout() {
            viewModelScope.launch {
                sessionStore.clear()
            }
        }

        fun clearError() {
            _uiState.update { it.copy(errorMessage = null) }
        }

        private fun filterPostsForTab(
            tab: ProfileTab,
            posts: List<PostUiModel>,
        ): List<PostUiModel> =
            when (tab) {
                ProfileTab.MEDIA -> posts.filter { it.images.isNotEmpty() }
                ProfileTab.VIDEOS -> posts.filter { it.hasVideo }
                else -> posts
            }

        private fun updatePost(
            uri: String,
            transform: (PostUiModel) -> PostUiModel,
        ) {
            _uiState.update { state ->
                state.copy(posts = state.posts.replacePost(uri, transform))
            }
        }
    }
