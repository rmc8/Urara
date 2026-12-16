package com.rmc8.android.urara.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.model.FilterableNotificationPref
import com.rmc8.android.urara.data.remote.model.NotificationPreferencesBody
import com.rmc8.android.urara.data.remote.model.PutNotificationPreferencesV2Request
import com.rmc8.android.urara.ui.util.UiText
import com.rmc8.android.urara.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class NotificationSettingType {
    LIKE,
    REPLY,
    REPOST,
    MENTION,
    QUOTE,
    FOLLOW,
}

data class NotificationSettingsUiState(
    val prefs: NotificationPreferencesBody = NotificationPreferencesBody(),
    val isLoading: Boolean = true,
    val isUpdating: Boolean = false,
    val errorMessage: UiText? = null,
)

@HiltViewModel
class NotificationSettingsViewModel
    @Inject
    constructor(
        private val atProtoClient: AtProtoClient,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(NotificationSettingsUiState())
        val uiState: StateFlow<NotificationSettingsUiState> = _uiState.asStateFlow()

        init {
            load()
        }

        fun load() {
            viewModelScope.launch {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                runCatching { atProtoClient.getNotificationPreferences() }
                    .onSuccess { prefs ->
                        _uiState.update { it.copy(prefs = prefs, isLoading = false) }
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

        fun updateCategory(
            type: NotificationSettingType,
            transform: (FilterableNotificationPref) -> FilterableNotificationPref,
        ) {
            val previous = _uiState.value.prefs
            val updatedPref: FilterableNotificationPref
            val updatedBody: NotificationPreferencesBody
            val request: PutNotificationPreferencesV2Request

            when (type) {
                NotificationSettingType.LIKE -> {
                    updatedPref = transform(previous.like)
                    updatedBody = previous.copy(like = updatedPref)
                    request = PutNotificationPreferencesV2Request(like = updatedPref)
                }

                NotificationSettingType.REPLY -> {
                    updatedPref = transform(previous.reply)
                    updatedBody = previous.copy(reply = updatedPref)
                    request = PutNotificationPreferencesV2Request(reply = updatedPref)
                }

                NotificationSettingType.REPOST -> {
                    updatedPref = transform(previous.repost)
                    updatedBody = previous.copy(repost = updatedPref)
                    request = PutNotificationPreferencesV2Request(repost = updatedPref)
                }

                NotificationSettingType.MENTION -> {
                    updatedPref = transform(previous.mention)
                    updatedBody = previous.copy(mention = updatedPref)
                    request = PutNotificationPreferencesV2Request(mention = updatedPref)
                }

                NotificationSettingType.QUOTE -> {
                    updatedPref = transform(previous.quote)
                    updatedBody = previous.copy(quote = updatedPref)
                    request = PutNotificationPreferencesV2Request(quote = updatedPref)
                }

                NotificationSettingType.FOLLOW -> {
                    updatedPref = transform(previous.follow)
                    updatedBody = previous.copy(follow = updatedPref)
                    request = PutNotificationPreferencesV2Request(follow = updatedPref)
                }
            }

            _uiState.update { it.copy(prefs = updatedBody, isUpdating = true, errorMessage = null) }
            viewModelScope.launch {
                runCatching { atProtoClient.updateNotificationPreferences(request) }
                    .onSuccess { serverPrefs ->
                        _uiState.update { it.copy(prefs = serverPrefs, isUpdating = false) }
                    }.onFailure { error ->
                        _uiState.update {
                            it.copy(
                                prefs = previous,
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
