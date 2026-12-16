package com.rmc8.android.urara.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.AtProtoException
import com.rmc8.android.urara.data.remote.model.AppPasswordInfo
import com.rmc8.android.urara.ui.util.UiText
import com.rmc8.android.urara.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PrivacyAndAccountUiState(
    val allowIncomingDm: String = "following",
    val accountEmail: String? = null,
    val emailAuthFactor: Boolean = false,
    val appPasswords: List<AppPasswordInfo> = emptyList(),
    val appPasswordsUnsupported: Boolean = false,
    val createdAppPassword: String? = null,
    val isLoading: Boolean = true,
    val isUpdating: Boolean = false,
    val isExporting: Boolean = false,
    val errorMessage: UiText? = null,
)

@HiltViewModel
class PrivacyAndAccountViewModel
    @Inject
    constructor(
        private val atProtoClient: AtProtoClient,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(PrivacyAndAccountUiState())
        val uiState: StateFlow<PrivacyAndAccountUiState> = _uiState.asStateFlow()

        init {
            loadAll()
        }

        fun loadAll() {
            viewModelScope.launch {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                val dmDeferred = async { runCatching { atProtoClient.getChatDeclarationAllowIncoming() } }
                val passwordsDeferred = async { runCatching { atProtoClient.listAppPasswords() } }
                val emailDeferred = async { runCatching { atProtoClient.getAccountEmailInfo() } }

                val dmResult = dmDeferred.await()
                val passwordsResult = passwordsDeferred.await()
                val emailInfo = emailDeferred.await().getOrNull()

                _uiState.update {
                    it.copy(
                        allowIncomingDm = dmResult.getOrDefault("following"),
                        accountEmail = emailInfo?.first,
                        emailAuthFactor = emailInfo?.second ?: false,
                        appPasswords = passwordsResult.getOrDefault(emptyList()),
                        appPasswordsUnsupported = passwordsResult.isFailure,
                        isLoading = false,
                        errorMessage = dmResult.exceptionOrNull()?.toUiText(R.string.error_network),
                    )
                }
            }
        }

        fun setAllowIncomingDm(mode: String) {
            val previous = _uiState.value.allowIncomingDm
            if (previous == mode) return
            _uiState.update { it.copy(allowIncomingDm = mode, isUpdating = true, errorMessage = null) }
            viewModelScope.launch {
                runCatching { atProtoClient.setChatDeclarationAllowIncoming(mode) }
                    .onSuccess { _uiState.update { it.copy(isUpdating = false) } }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(
                                allowIncomingDm = previous,
                                isUpdating = false,
                                errorMessage = error.toUiText(R.string.error_network),
                            )
                        }
                    }
            }
        }

        fun createAppPassword(
            name: String,
            privileged: Boolean = false,
        ) {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return
            viewModelScope.launch {
                _uiState.update { it.copy(isUpdating = true, errorMessage = null) }
                runCatching { atProtoClient.createAppPassword(trimmed, privileged) }
                    .onSuccess { created ->
                        _uiState.update {
                            it.copy(
                                createdAppPassword = created.password,
                                appPasswords =
                                    listOf(
                                        AppPasswordInfo(
                                            name = created.name,
                                            createdAt = created.createdAt,
                                            privileged = created.privileged,
                                        ),
                                    ) + it.appPasswords,
                                isUpdating = false,
                            )
                        }
                    }.onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isUpdating = false,
                                errorMessage = error.toUiText(R.string.error_network),
                            )
                        }
                    }
            }
        }

        fun revokeAppPassword(name: String) {
            val previous = _uiState.value.appPasswords
            _uiState.update {
                it.copy(
                    appPasswords = it.appPasswords.filterNot { p -> p.name == name },
                    isUpdating = true,
                )
            }
            viewModelScope.launch {
                runCatching { atProtoClient.revokeAppPassword(name) }
                    .onSuccess { _uiState.update { it.copy(isUpdating = false) } }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(
                                appPasswords = previous,
                                isUpdating = false,
                                errorMessage = error.toUiText(R.string.error_network),
                            )
                        }
                    }
            }
        }

        fun exportRepo(onBytesReady: (ByteArray) -> Unit) {
            viewModelScope.launch {
                _uiState.update { it.copy(isExporting = true, errorMessage = null) }
                runCatching { atProtoClient.exportRepoCarBytes() }
                    .onSuccess { bytes ->
                        _uiState.update { it.copy(isExporting = false) }
                        onBytesReady(bytes)
                    }.onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isExporting = false,
                                errorMessage = error.toUiText(R.string.error_network),
                            )
                        }
                    }
            }
        }

        fun dismissCreatedPassword() {
            _uiState.update { it.copy(createdAppPassword = null) }
        }

        fun clearError() {
            _uiState.update { it.copy(errorMessage = null) }
        }

        fun setEmailAuthFactor(enabled: Boolean) {
            val email = _uiState.value.accountEmail ?: return
            viewModelScope.launch {
                _uiState.update { it.copy(isUpdating = true, errorMessage = null) }
                runCatching { atProtoClient.updateEmailAuthFactor(email, enabled) }
                    .onSuccess {
                        _uiState.update { it.copy(emailAuthFactor = enabled, isUpdating = false) }
                    }.onFailure { error ->
                        val message =
                            (error as? AtProtoException)?.statusCode?.let { code ->
                                UiText.Resource(R.string.error_http_status, code)
                            } ?: error.toUiText(R.string.error_network)
                        _uiState.update {
                            it.copy(
                                isUpdating = false,
                                errorMessage = message,
                            )
                        }
                    }
            }
        }
    }
