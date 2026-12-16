package com.rmc8.android.urara.ui.login

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.BuildConfig
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.AtProtoException
import com.rmc8.android.urara.data.remote.oauth.AtProtoOAuthClient
import com.rmc8.android.urara.data.remote.oauth.OAuthCallbackBus
import com.rmc8.android.urara.ui.util.UiText
import com.rmc8.android.urara.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import io.ktor.client.HttpClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.io.IOException
import javax.inject.Inject

@Immutable
data class LoginUiState(
    val serviceUrl: String =
        if (BuildConfig.DEBUG && BuildConfig.DEV_BSKY_SERVICE_URL.isNotBlank()) {
            BuildConfig.DEV_BSKY_SERVICE_URL
        } else {
            SessionStore.DEFAULT_PDS_URL
        },
    val identifier: String = if (BuildConfig.DEBUG) BuildConfig.DEV_BSKY_IDENTIFIER else "",
    val appPassword: String = if (BuildConfig.DEBUG) BuildConfig.DEV_BSKY_APP_PASSWORD else "",
    val isLoading: Boolean = false,
    val errorMessage: UiText? = null,
)

@HiltViewModel
class LoginViewModel
    @Inject
    constructor(
        private val atProtoClient: AtProtoClient,
        private val sessionStore: SessionStore,
        private val oAuthClient: AtProtoOAuthClient,
        private val oAuthCallbackBus: OAuthCallbackBus,
    ) : ViewModel() {
        constructor(
            atProtoClient: AtProtoClient,
            sessionStore: SessionStore,
        ) : this(
            atProtoClient = atProtoClient,
            sessionStore = sessionStore,
            oAuthClient = AtProtoOAuthClient(HttpClient(), Json { ignoreUnknownKeys = true }),
            oAuthCallbackBus = OAuthCallbackBus(),
        )

        private val _uiState = MutableStateFlow(LoginUiState())
        val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

        private var pendingOAuthSuccessCallback: (() -> Unit)? = null

        init {
            viewModelScope.launch {
                oAuthCallbackBus.callbacks.collect { uri ->
                    oAuthCallbackBus.clearReplay()
                    completeOAuthLogin(uri.toString())
                }
            }
        }

        fun onServiceUrlChange(value: String) {
            _uiState.update { it.copy(serviceUrl = value, errorMessage = null) }
        }

        fun onIdentifierChange(value: String) {
            _uiState.update { it.copy(identifier = value, errorMessage = null) }
        }

        fun onAppPasswordChange(value: String) {
            _uiState.update { it.copy(appPassword = value, errorMessage = null) }
        }

        fun prepareForAddAccount(
            prefillHandle: String? = null,
            prefillServiceUrl: String? = null,
        ) {
            _uiState.update {
                LoginUiState(
                    serviceUrl = prefillServiceUrl?.takeIf { url -> url.isNotBlank() } ?: SessionStore.DEFAULT_PDS_URL,
                    identifier = prefillHandle.orEmpty(),
                    appPassword = "",
                    isLoading = false,
                    errorMessage = null,
                )
            }
        }

        fun startOAuthLogin(
            onLaunchCustomTab: (String) -> Unit,
            onSuccess: () -> Unit = {},
        ) {
            val state = _uiState.value
            pendingOAuthSuccessCallback = onSuccess
            viewModelScope.launch {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                val normalizedUrl = AtProtoClient.normalizeServiceUrl(state.serviceUrl)
                runCatching {
                    oAuthClient.startAuthorization(
                        serviceUrl = normalizedUrl,
                        loginHint = state.identifier,
                    )
                }.onSuccess { authUrl ->
                    _uiState.update { it.copy(isLoading = false) }
                    onLaunchCustomTab(authUrl)
                }.onFailure { error ->
                    pendingOAuthSuccessCallback = null
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = formatLoginError(error),
                        )
                    }
                }
            }
        }

        private suspend fun completeOAuthLogin(callbackUri: String) {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                oAuthClient.completeAuthorization(callbackUri)
            }.onSuccess { session ->
                sessionStore.saveSession(session)
                _uiState.update { it.copy(isLoading = false) }
                val callback = pendingOAuthSuccessCallback
                pendingOAuthSuccessCallback = null
                callback?.invoke()
            }.onFailure { error ->
                pendingOAuthSuccessCallback = null
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = formatLoginError(error),
                    )
                }
            }
        }

        fun login(onSuccess: () -> Unit = {}) {
            val state = _uiState.value
            val cleanedIdentifier = state.identifier.trim().removePrefix("@")
            if (cleanedIdentifier.isEmpty() || state.appPassword.isBlank()) {
                _uiState.update { it.copy(errorMessage = UiText.Resource(R.string.error_missing_credentials)) }
                return
            }

            viewModelScope.launch {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                val normalizedUrl = AtProtoClient.normalizeServiceUrl(state.serviceUrl)
                runCatching {
                    atProtoClient.createSession(
                        serviceUrl = normalizedUrl,
                        identifier = cleanedIdentifier,
                        appPassword = state.appPassword,
                    )
                }.onSuccess { response ->
                    val resolvedPdsUrl = response.didDoc?.extractPdsUrl() ?: normalizedUrl
                    sessionStore.saveSession(
                        UserSession(
                            did = response.did,
                            handle = response.handle,
                            accessJwt = response.accessJwt,
                            refreshJwt = response.refreshJwt,
                            serviceUrl = resolvedPdsUrl,
                        ),
                    )
                    _uiState.update { it.copy(isLoading = false) }
                    onSuccess()
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = formatLoginError(error),
                        )
                    }
                }
            }
        }

        private fun formatLoginError(error: Throwable): UiText =
            when (error) {
                is AtProtoException -> {
                    when {
                        error.errorCode == "AuthFactorTokenRequired" -> {
                            UiText.Resource(R.string.error_2fa_required)
                        }

                        error.statusCode == 401 ||
                            error.errorCode == "AuthenticationRequired" ||
                            error.message?.contains("Invalid identifier or password", ignoreCase = true) == true -> {
                            UiText.Resource(R.string.error_invalid_credentials)
                        }

                        else -> {
                            error.toUiText(R.string.error_login_failed)
                        }
                    }
                }

                is IOException -> {
                    UiText.Resource(R.string.error_network)
                }

                else -> {
                    error.toUiText(R.string.error_login_failed)
                }
            }
    }
