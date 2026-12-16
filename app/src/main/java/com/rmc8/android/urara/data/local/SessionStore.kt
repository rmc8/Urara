package com.rmc8.android.urara.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rmc8.android.urara.data.remote.oauth.OAuthEcKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "urara_session")

@Serializable
enum class AuthType {
    APP_PASSWORD,
    OAUTH,
}

@Serializable
data class UserSession(
    val did: String,
    val handle: String,
    val accessJwt: String,
    val refreshJwt: String,
    val serviceUrl: String,
    val displayName: String? = null,
    val avatarUrl: String? = null,
    val isSessionExpired: Boolean = false,
    val authType: AuthType = AuthType.APP_PASSWORD,
    val oauthIssuer: String? = null,
    val oauthTokenEndpoint: String? = null,
    val oauthDpopKey: OAuthEcKey? = null,
)

interface SessionStore {
    val sessionFlow: Flow<UserSession?>
    val accountsFlow: Flow<List<UserSession>>

    suspend fun getSession(): UserSession?

    suspend fun getAccounts(): List<UserSession>

    suspend fun getAccount(did: String): UserSession?

    suspend fun saveSession(session: UserSession)

    suspend fun updateAccount(session: UserSession)

    suspend fun updateAccountProfile(
        did: String,
        displayName: String?,
        avatarUrl: String?,
    )

    suspend fun markSessionExpired(did: String)

    suspend fun switchAccount(did: String): Boolean

    suspend fun removeAccount(did: String)

    suspend fun clear()

    companion object {
        const val DEFAULT_PDS_URL = "https://bsky.social"
    }
}

@Singleton
class DataStoreSessionStore
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val cipher: SessionCipher,
    ) : SessionStore {
        private val json =
            Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            }

        private object Keys {
            val ACCOUNTS_JSON = stringPreferencesKey("accounts_json")
            val ACTIVE_DID = stringPreferencesKey("active_did")

            // Legacy single-account keys (kept for seamless migration)
            val DID = stringPreferencesKey("did")
            val HANDLE = stringPreferencesKey("handle")
            val ACCESS_JWT = stringPreferencesKey("access_jwt")
            val REFRESH_JWT = stringPreferencesKey("refresh_jwt")
            val SERVICE_URL = stringPreferencesKey("service_url")
        }

        private fun decodeAccounts(prefs: Preferences): List<UserSession> {
            val raw = prefs[Keys.ACCOUNTS_JSON]
            if (!raw.isNullOrBlank()) {
                return runCatching { json.decodeFromString<List<UserSession>>(cipher.decrypt(raw)) }
                    .getOrDefault(emptyList())
            }
            val legacyDid = prefs[Keys.DID]
            val legacyHandle = prefs[Keys.HANDLE]
            val legacyAccess = prefs[Keys.ACCESS_JWT]
            val legacyRefresh = prefs[Keys.REFRESH_JWT]
            val legacyService = prefs[Keys.SERVICE_URL] ?: SessionStore.DEFAULT_PDS_URL
            return if (legacyDid != null && legacyHandle != null && legacyAccess != null && legacyRefresh != null) {
                listOf(
                    UserSession(
                        did = legacyDid,
                        handle = legacyHandle,
                        accessJwt = legacyAccess,
                        refreshJwt = legacyRefresh,
                        serviceUrl = legacyService,
                    ),
                )
            } else {
                emptyList()
            }
        }

        private fun resolveActiveSession(
            prefs: Preferences,
            accounts: List<UserSession>,
        ): UserSession? {
            if (accounts.isEmpty()) return null
            val activeDid = prefs[Keys.ACTIVE_DID]
            return accounts.firstOrNull { it.did == activeDid } ?: accounts.first()
        }

        private fun clearLegacyKeys(prefs: androidx.datastore.preferences.core.MutablePreferences) {
            prefs.remove(Keys.DID)
            prefs.remove(Keys.HANDLE)
            prefs.remove(Keys.ACCESS_JWT)
            prefs.remove(Keys.REFRESH_JWT)
            prefs.remove(Keys.SERVICE_URL)
        }

        override val accountsFlow: Flow<List<UserSession>> =
            context.sessionDataStore.data.map { prefs ->
                decodeAccounts(prefs)
            }

        override val sessionFlow: Flow<UserSession?> =
            context.sessionDataStore.data.map { prefs ->
                val accounts = decodeAccounts(prefs)
                resolveActiveSession(prefs, accounts)
            }

        override suspend fun getSession(): UserSession? = sessionFlow.first()

        override suspend fun getAccounts(): List<UserSession> = accountsFlow.first()

        override suspend fun getAccount(did: String): UserSession? = getAccounts().firstOrNull { it.did == did }

        override suspend fun saveSession(session: UserSession) {
            context.sessionDataStore.edit { prefs ->
                val current = decodeAccounts(prefs)
                val existing = current.firstOrNull { it.did == session.did }
                val merged =
                    session.copy(
                        displayName = session.displayName ?: existing?.displayName,
                        avatarUrl = session.avatarUrl ?: existing?.avatarUrl,
                    )
                val updated = current.filterNot { it.did == session.did } + merged
                prefs[Keys.ACCOUNTS_JSON] = cipher.encrypt(json.encodeToString(updated))
                prefs[Keys.ACTIVE_DID] = merged.did
                clearLegacyKeys(prefs)
            }
        }

        override suspend fun updateAccount(session: UserSession) {
            context.sessionDataStore.edit { prefs ->
                val current = decodeAccounts(prefs)
                val existing = current.firstOrNull { it.did == session.did }
                val merged =
                    session.copy(
                        displayName = session.displayName ?: existing?.displayName,
                        avatarUrl = session.avatarUrl ?: existing?.avatarUrl,
                    )
                val updated =
                    if (existing != null) {
                        current.map { if (it.did == session.did) merged else it }
                    } else {
                        current + merged
                    }
                prefs[Keys.ACCOUNTS_JSON] = cipher.encrypt(json.encodeToString(updated))
                if (prefs[Keys.ACTIVE_DID] == null) {
                    prefs[Keys.ACTIVE_DID] = merged.did
                }
                clearLegacyKeys(prefs)
            }
        }

        override suspend fun updateAccountProfile(
            did: String,
            displayName: String?,
            avatarUrl: String?,
        ) {
            val existing =
                decodeAccounts(context.sessionDataStore.data.first())
                    .firstOrNull { it.did == did } ?: return
            val newDisplayName = displayName?.takeIf { it.isNotBlank() } ?: existing.displayName
            val newAvatarUrl = avatarUrl?.takeIf { it.isNotBlank() } ?: existing.avatarUrl
            if (newDisplayName == existing.displayName && newAvatarUrl == existing.avatarUrl) return
            context.sessionDataStore.edit { prefs ->
                val current = decodeAccounts(prefs)
                if (current.none { it.did == did }) return@edit
                val updated =
                    current.map { account ->
                        if (account.did == did) {
                            account.copy(
                                displayName = displayName?.takeIf { it.isNotBlank() } ?: account.displayName,
                                avatarUrl = avatarUrl?.takeIf { it.isNotBlank() } ?: account.avatarUrl,
                            )
                        } else {
                            account
                        }
                    }
                prefs[Keys.ACCOUNTS_JSON] = cipher.encrypt(json.encodeToString(updated))
                clearLegacyKeys(prefs)
            }
        }

        override suspend fun markSessionExpired(did: String) {
            context.sessionDataStore.edit { prefs ->
                val current = decodeAccounts(prefs)
                if (current.none { it.did == did }) return@edit
                val updated =
                    current.map { account ->
                        if (account.did == did) {
                            account.copy(
                                accessJwt = "",
                                refreshJwt = "",
                                isSessionExpired = true,
                            )
                        } else {
                            account
                        }
                    }
                prefs[Keys.ACCOUNTS_JSON] = cipher.encrypt(json.encodeToString(updated))
                clearLegacyKeys(prefs)
            }
        }

        override suspend fun switchAccount(did: String): Boolean {
            var switched = false
            context.sessionDataStore.edit { prefs ->
                val current = decodeAccounts(prefs)
                if (current.any { it.did == did }) {
                    prefs[Keys.ACCOUNTS_JSON] = cipher.encrypt(json.encodeToString(current))
                    prefs[Keys.ACTIVE_DID] = did
                    clearLegacyKeys(prefs)
                    switched = true
                }
            }
            return switched
        }

        override suspend fun removeAccount(did: String) {
            context.sessionDataStore.edit { prefs ->
                val current = decodeAccounts(prefs)
                val remaining = current.filterNot { it.did == did }
                val activeDid = prefs[Keys.ACTIVE_DID] ?: current.firstOrNull()?.did
                if (remaining.isEmpty()) {
                    prefs.clear()
                } else {
                    prefs[Keys.ACCOUNTS_JSON] = cipher.encrypt(json.encodeToString(remaining))
                    if (activeDid == did || remaining.none { it.did == activeDid }) {
                        prefs[Keys.ACTIVE_DID] = remaining.first().did
                    }
                    clearLegacyKeys(prefs)
                }
            }
        }

        override suspend fun clear() {
            context.sessionDataStore.edit { prefs ->
                val current = decodeAccounts(prefs)
                val active = resolveActiveSession(prefs, current)
                if (active == null || current.size <= 1) {
                    prefs.clear()
                } else {
                    val remaining = current.filterNot { it.did == active.did }
                    prefs[Keys.ACCOUNTS_JSON] = cipher.encrypt(json.encodeToString(remaining))
                    prefs[Keys.ACTIVE_DID] = remaining.first().did
                    clearLegacyKeys(prefs)
                }
            }
        }
    }
