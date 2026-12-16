package com.rmc8.android.urara.ui.profile

import android.content.Context
import android.net.Uri
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.model.ProfileLink
import com.rmc8.android.urara.data.remote.model.ProfileLinkUpdate
import com.rmc8.android.urara.ui.util.ImageAttachmentProcessor
import com.rmc8.android.urara.ui.util.UiText
import com.rmc8.android.urara.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class ProfileLinkDraft(
    val localId: String = UUID.randomUUID().toString(),
    val existingUri: String? = null,
    val title: String = "",
    val url: String = "",
)

data class EditProfileUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val displayName: String = "",
    val description: String = "",
    val pronouns: String = "",
    val currentAvatarUrl: String? = null,
    val pendingAvatarUri: Uri? = null,
    val removeAvatar: Boolean = false,
    val currentBannerUrl: String? = null,
    val pendingBannerUri: Uri? = null,
    val removeBanner: Boolean = false,
    val links: List<ProfileLinkDraft> = emptyList(),
    val originalLinks: List<ProfileLink> = emptyList(),
    val errorMessage: UiText? = null,
)

@HiltViewModel
class EditProfileViewModel
    @Inject
    constructor(
        private val atProtoClient: AtProtoClient,
        private val sessionStore: SessionStore,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(EditProfileUiState())
        val uiState: StateFlow<EditProfileUiState> = _uiState.asStateFlow()

        init {
            loadProfile()
        }

        fun loadProfile() {
            viewModelScope.launch {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                runCatching {
                    val did =
                        sessionStore.getSession()?.did
                            ?: error("No active login session found.")
                    atProtoClient.getProfile(did)
                }.onSuccess { profile ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            displayName = profile.displayName.orEmpty(),
                            description = profile.description.orEmpty(),
                            pronouns = profile.pronouns.orEmpty(),
                            currentAvatarUrl = profile.avatar,
                            currentBannerUrl = profile.banner,
                            links =
                                profile.links.map { link ->
                                    ProfileLinkDraft(
                                        localId = link.uri.ifBlank { UUID.randomUUID().toString() },
                                        existingUri = link.uri.takeIf { uri -> uri.isNotBlank() },
                                        title = link.title,
                                        url = link.url,
                                    )
                                },
                            originalLinks = profile.links,
                        )
                    }
                }.onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = throwable.toUiText(R.string.error_profile_load),
                        )
                    }
                }
            }
        }

        fun onDisplayNameChange(value: String) {
            if (value.length <= 64) {
                _uiState.update { it.copy(displayName = value) }
            }
        }

        fun onDescriptionChange(value: String) {
            if (value.length <= 256) {
                _uiState.update { it.copy(description = value) }
            }
        }

        fun onPronounsChange(value: String) {
            if (value.length <= 32) {
                _uiState.update { it.copy(pronouns = value) }
            }
        }

        fun onAvatarPicked(uri: Uri) {
            _uiState.update {
                it.copy(
                    pendingAvatarUri = uri,
                    removeAvatar = false,
                )
            }
        }

        fun onRemoveAvatar() {
            _uiState.update {
                it.copy(
                    pendingAvatarUri = null,
                    currentAvatarUrl = null,
                    removeAvatar = true,
                )
            }
        }

        fun onBannerPicked(uri: Uri) {
            _uiState.update {
                it.copy(
                    pendingBannerUri = uri,
                    removeBanner = false,
                )
            }
        }

        fun onRemoveBanner() {
            _uiState.update {
                it.copy(
                    pendingBannerUri = null,
                    currentBannerUrl = null,
                    removeBanner = true,
                )
            }
        }

        fun onAddLink() {
            _uiState.update {
                it.copy(links = it.links + ProfileLinkDraft())
            }
        }

        fun onUpdateLinkTitle(
            localId: String,
            title: String,
        ) {
            if (title.length > 64) return
            _uiState.update { state ->
                state.copy(
                    links =
                        state.links.map { link ->
                            if (link.localId == localId) link.copy(title = title) else link
                        },
                )
            }
        }

        fun onUpdateLinkUrl(
            localId: String,
            url: String,
        ) {
            _uiState.update { state ->
                state.copy(
                    links =
                        state.links.map { link ->
                            if (link.localId == localId) link.copy(url = url) else link
                        },
                )
            }
        }

        fun onRemoveLink(localId: String) {
            _uiState.update { state ->
                state.copy(links = state.links.filterNot { it.localId == localId })
            }
        }

        fun save(context: Context) {
            val snapshot = _uiState.value
            if (snapshot.isSaving || snapshot.isLoading) return

            val normalizedLinks = mutableListOf<ProfileLinkUpdate>()
            for (draft in snapshot.links) {
                val rawUrl = draft.url.trim()
                val rawTitle = draft.title.trim()
                if (rawUrl.isEmpty() && rawTitle.isEmpty()) continue
                val normalizedUrl =
                    if (rawUrl.startsWith("http://", ignoreCase = true) ||
                        rawUrl.startsWith("https://", ignoreCase = true)
                    ) {
                        rawUrl
                    } else {
                        "https://$rawUrl"
                    }
                if (rawUrl.isEmpty() || !Patterns.WEB_URL.matcher(normalizedUrl).matches()) {
                    _uiState.update {
                        it.copy(errorMessage = UiText.Resource(R.string.profile_edit_invalid_url))
                    }
                    return
                }
                normalizedLinks +=
                    ProfileLinkUpdate(
                        existingUri = draft.existingUri,
                        url = normalizedUrl,
                        title = rawTitle,
                    )
            }

            viewModelScope.launch {
                _uiState.update { it.copy(isSaving = true, errorMessage = null) }
                runCatching {
                    val avatarBlob =
                        snapshot.pendingAvatarUri?.let { uri ->
                            val processed =
                                ImageAttachmentProcessor.process(context, uri)
                                    ?: error("Failed to process avatar image.")
                            atProtoClient.uploadBlob(processed.bytes, processed.mimeType)
                        }
                    val bannerBlob =
                        snapshot.pendingBannerUri?.let { uri ->
                            val processed =
                                ImageAttachmentProcessor.process(context, uri)
                                    ?: error("Failed to process banner image.")
                            atProtoClient.uploadBlob(processed.bytes, processed.mimeType)
                        }

                    val (linkRefs, removedLinkUris) =
                        atProtoClient.upsertProfileLinks(
                            originalLinks = snapshot.originalLinks,
                            updatedLinks = normalizedLinks,
                        )
                    atProtoClient.updateProfile(
                        displayName = snapshot.displayName,
                        description = snapshot.description,
                        pronouns = snapshot.pronouns,
                        newAvatarBlob = avatarBlob,
                        removeAvatar = snapshot.removeAvatar,
                        newBannerBlob = bannerBlob,
                        removeBanner = snapshot.removeBanner,
                        linkRefs = linkRefs,
                    )
                    atProtoClient.deleteRemovedProfileLinks(removedLinkUris)
                }.onSuccess {
                    _uiState.update { it.copy(isSaving = false, isSaved = true) }
                }.onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = throwable.toUiText(R.string.error_profile_load),
                        )
                    }
                }
            }
        }

        fun clearError() {
            _uiState.update { it.copy(errorMessage = null) }
        }
    }
