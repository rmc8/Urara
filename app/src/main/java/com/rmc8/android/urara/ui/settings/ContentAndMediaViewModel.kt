package com.rmc8.android.urara.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.AppPreferencesStore
import com.rmc8.android.urara.data.local.LocalAppSettings
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.model.FeedViewPrefs
import com.rmc8.android.urara.data.remote.model.ThreadViewPrefs
import com.rmc8.android.urara.ui.util.UiText
import com.rmc8.android.urara.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ContentAndMediaUiState(
    val feedView: FeedViewPrefs = FeedViewPrefs(),
    val threadView: ThreadViewPrefs = ThreadViewPrefs(),
    val interests: List<String> = emptyList(),
    val isLoading: Boolean = true,
    val isUpdating: Boolean = false,
    val errorMessage: UiText? = null,
)

@HiltViewModel
class ContentAndMediaViewModel @Inject constructor(
    private val atProtoClient: AtProtoClient,
    private val appPreferencesStore: AppPreferencesStore,
) : ViewModel() {

    val localSettings: StateFlow<LocalAppSettings> = appPreferencesStore.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = LocalAppSettings(),
        )

    private val _uiState = MutableStateFlow(ContentAndMediaUiState())
    val uiState: StateFlow<ContentAndMediaUiState> = _uiState.asStateFlow()

    init {
        loadServerPrefs()
    }

    fun loadServerPrefs() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val prefs = atProtoClient.getFeedAndThreadPrefs()
                val interests = runCatching { atProtoClient.getInterests() }.getOrDefault(emptyList())
                prefs to interests
            }.onSuccess { (prefs, interests) ->
                _uiState.update {
                    it.copy(
                        feedView = prefs.feedView,
                        threadView = prefs.threadView,
                        interests = interests,
                        isLoading = false,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.toUiText(R.string.error_network),
                    )
                }
            }
        }
    }

    fun setAutoplayVideos(enabled: Boolean) {
        viewModelScope.launch { appPreferencesStore.setAutoplayVideos(enabled) }
    }

    fun setRequireAltText(enabled: Boolean) {
        viewModelScope.launch { appPreferencesStore.setRequireAltText(enabled) }
    }

    fun setReduceMotion(enabled: Boolean) {
        viewModelScope.launch { appPreferencesStore.setReduceMotion(enabled) }
    }

    fun setHideReactionCounts(enabled: Boolean) {
        viewModelScope.launch { appPreferencesStore.setHideReactionCounts(enabled) }
    }

    fun setEnableExternalMediaEmbeds(enabled: Boolean) {
        viewModelScope.launch { appPreferencesStore.setEnableExternalMediaEmbeds(enabled) }
    }

    fun toggleInterest(tag: String) {
        val trimmed = tag.trim()
        if (trimmed.isEmpty()) return
        val previous = _uiState.value.interests
        val updated = if (trimmed in previous) {
            previous.filterNot { it == trimmed }
        } else {
            previous + trimmed
        }
        _uiState.update { it.copy(interests = updated, isUpdating = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching { atProtoClient.setInterests(updated) }
                .onSuccess { _uiState.update { it.copy(isUpdating = false) } }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            interests = previous,
                            isUpdating = false,
                            errorMessage = error.toUiText(R.string.error_network),
                        )
                    }
                }
        }
    }

    fun updateFeedView(transform: (FeedViewPrefs) -> FeedViewPrefs) {
        val previous = _uiState.value.feedView
        val updated = transform(previous)
        _uiState.update { it.copy(feedView = updated, isUpdating = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching { atProtoClient.updateFeedViewPrefs(updated) }
                .onSuccess { _uiState.update { it.copy(isUpdating = false) } }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            feedView = previous,
                            isUpdating = false,
                            errorMessage = error.toUiText(R.string.error_network),
                        )
                    }
                }
        }
    }

    fun updateThreadView(transform: (ThreadViewPrefs) -> ThreadViewPrefs) {
        val previous = _uiState.value.threadView
        val updated = transform(previous)
        _uiState.update { it.copy(threadView = updated, isUpdating = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching { atProtoClient.updateThreadViewPrefs(updated) }
                .onSuccess { _uiState.update { it.copy(isUpdating = false) } }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            threadView = previous,
                            isUpdating = false,
                            errorMessage = error.toUiText(R.string.error_network),
                        )
                    }
                }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
