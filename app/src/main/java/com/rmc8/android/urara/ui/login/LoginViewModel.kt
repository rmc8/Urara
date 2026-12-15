package com.rmc8.android.urara.ui.login

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.data.remote.AtProtoClient
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class LoginUiState(
    val serviceUrl: String = SessionStore.DEFAULT_PDS_URL,
    val identifier: String = "",
    val appPassword: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val atProtoClient: AtProtoClient,
    private val sessionStore: SessionStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onServiceUrlChange(value: String) {
        _uiState.update { it.copy(serviceUrl = value, errorMessage = null) }
    }

    fun onIdentifierChange(value: String) {
        _uiState.update { it.copy(identifier = value, errorMessage = null) }
    }

    fun onAppPasswordChange(value: String) {
        _uiState.update { it.copy(appPassword = value, errorMessage = null) }
    }

    fun login() {
        val state = _uiState.value
        if (state.identifier.isBlank() || state.appPassword.isBlank()) {
            _uiState.update { it.copy(errorMessage = "ハンドルとアプリパスワードを入力してください") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val normalizedUrl = AtProtoClient.normalizeServiceUrl(state.serviceUrl)
            runCatching {
                atProtoClient.createSession(
                    serviceUrl = normalizedUrl,
                    identifier = state.identifier,
                    appPassword = state.appPassword,
                )
            }.onSuccess { response ->
                sessionStore.saveSession(
                    UserSession(
                        did = response.did,
                        handle = response.handle,
                        accessJwt = response.accessJwt,
                        refreshJwt = response.refreshJwt,
                        serviceUrl = normalizedUrl,
                    ),
                )
                _uiState.update { it.copy(isLoading = false) }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "ログインに失敗しました",
                    )
                }
            }
        }
    }
}
