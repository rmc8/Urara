package com.rmc8.android.urara.ui.profile

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.model.AuthorProfile
import com.rmc8.android.urara.ui.timeline.PostUiModel
import com.rmc8.android.urara.ui.timeline.toUiModel
import com.rmc8.android.urara.ui.util.UiText
import com.rmc8.android.urara.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val profile: AuthorProfile? = null,
    val posts: List<PostUiModel> = emptyList(),
    val currentUserDid: String? = null,
    val isOwnProfile: Boolean = false,
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isUpdatingFollow: Boolean = false,
    val cursor: String? = null,
    val errorMessage: UiText? = null,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val atProtoClient: AtProtoClient,
    private val sessionStore: SessionStore,
) : ViewModel() {

    private val routeActor: String? = savedStateHandle["actor"]
    private var resolvedActor: String? = routeActor?.takeIf { it.isNotBlank() }

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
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
            fetchProfileAndFeed(actor = target, cursor = null, append = false)
        }
    }

    fun loadMore() {
        val target = resolvedActor ?: return
        val state = _uiState.value
        val nextCursor = state.cursor ?: return
        if (state.isLoadingMore || state.isInitialLoading || state.isRefreshing) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            runCatching {
                atProtoClient.getAuthorFeed(actor = target, cursor = nextCursor)
            }.onSuccess { feed ->
                val newPosts = feed.feed.map { it.toUiModel() }
                _uiState.update { current ->
                    val existingUris = current.posts.asSequence().map { it.uri }.toHashSet()
                    current.copy(
                        posts = current.posts + newPosts.filter { it.uri !in existingUris },
                        cursor = feed.cursor,
                        isLoadingMore = false,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoadingMore = false,
                        errorMessage = error.toUiText(R.string.error_profile_load),
                    )
                }
            }
        }
    }

    private suspend fun fetchProfileAndFeed(
        actor: String,
        cursor: String?,
        append: Boolean,
    ) {
        runCatching {
            coroutineScope {
                val profileDeferred = async { atProtoClient.getProfile(actor) }
                val feedDeferred = async { atProtoClient.getAuthorFeed(actor = actor, cursor = cursor) }
                profileDeferred.await() to feedDeferred.await()
            }
        }.onSuccess { (profile, feed) ->
            val mappedPosts = feed.feed.map { it.toUiModel() }
            _uiState.update { current ->
                current.copy(
                    profile = profile,
                    isOwnProfile = current.currentUserDid == profile.did,
                    posts = if (append) current.posts + mappedPosts else mappedPosts,
                    cursor = feed.cursor,
                    isInitialLoading = false,
                    isRefreshing = false,
                    isLoadingMore = false,
                    errorMessage = null,
                )
            }
        }.onFailure { error ->
            _uiState.update {
                it.copy(
                    isInitialLoading = false,
                    isRefreshing = false,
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
        val optimisticViewer = (currentProfile.viewer ?: com.rmc8.android.urara.data.remote.model.ProfileViewerState())
            .copy(following = if (isFollowing) null else "pending")

        _uiState.update {
            it.copy(
                isUpdatingFollow = true,
                profile = currentProfile.copy(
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
                        profile = latestProfile.copy(
                            viewer = (latestProfile.viewer ?: com.rmc8.android.urara.data.remote.model.ProfileViewerState())
                                .copy(following = newFollowUri),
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
        val currentLikeUri = post.viewerLikeUri
        val isCurrentlyLiked = currentLikeUri != null
        updatePost(post.uri) {
            it.copy(
                viewerLikeUri = if (isCurrentlyLiked) null else "pending",
                likeCount = (it.likeCount + if (isCurrentlyLiked) -1 else 1).coerceAtLeast(0),
            )
        }

        viewModelScope.launch {
            runCatching {
                if (isCurrentlyLiked) {
                    atProtoClient.unlikePost(currentLikeUri)
                    null
                } else {
                    atProtoClient.likePost(post.uri, post.cid).uri
                }
            }.onSuccess { newUri ->
                updatePost(post.uri) { it.copy(viewerLikeUri = newUri) }
            }.onFailure {
                updatePost(post.uri) {
                    it.copy(viewerLikeUri = currentLikeUri, likeCount = post.likeCount)
                }
            }
        }
    }

    fun toggleRepost(post: PostUiModel) {
        val currentRepostUri = post.viewerRepostUri
        val isCurrentlyReposted = currentRepostUri != null
        updatePost(post.uri) {
            it.copy(
                viewerRepostUri = if (isCurrentlyReposted) null else "pending",
                repostCount = (it.repostCount + if (isCurrentlyReposted) -1 else 1).coerceAtLeast(0),
            )
        }

        viewModelScope.launch {
            runCatching {
                if (isCurrentlyReposted) {
                    atProtoClient.unrepost(currentRepostUri)
                    null
                } else {
                    atProtoClient.repost(post.uri, post.cid).uri
                }
            }.onSuccess { newUri ->
                updatePost(post.uri) { it.copy(viewerRepostUri = newUri) }
            }.onFailure {
                updatePost(post.uri) {
                    it.copy(viewerRepostUri = currentRepostUri, repostCount = post.repostCount)
                }
            }
        }
    }

    fun deletePost(postUri: String) {
        viewModelScope.launch {
            runCatching {
                atProtoClient.deletePost(postUri)
            }.onSuccess {
                _uiState.update { state ->
                    state.copy(posts = state.posts.filterNot { it.uri == postUri })
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(errorMessage = error.toUiText(R.string.error_post_delete))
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

    private fun updatePost(uri: String, transform: (PostUiModel) -> PostUiModel) {
        _uiState.update { state ->
            state.copy(
                posts = state.posts.map { post ->
                    if (post.uri == uri) transform(post) else post
                },
            )
        }
    }
}
