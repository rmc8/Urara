package com.rmc8.android.urara.fake

import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.local.UserSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine

class FakeSessionStore(
    initialSession: UserSession? = null,
) : SessionStore {
    private val accountsState = MutableStateFlow(listOfNotNull(initialSession))
    private val activeDidState = MutableStateFlow(initialSession?.did)

    override val accountsFlow: Flow<List<UserSession>> = accountsState.asStateFlow()
    override val sessionFlow: Flow<UserSession?> =
        combine(accountsState, activeDidState) { accounts, activeDid ->
            accounts.firstOrNull { it.did == activeDid } ?: accounts.firstOrNull()
        }

    override suspend fun getSession(): UserSession? {
        val activeDid = activeDidState.value
        return accountsState.value.firstOrNull { it.did == activeDid } ?: accountsState.value.firstOrNull()
    }

    override suspend fun getAccounts(): List<UserSession> = accountsState.value

    override suspend fun getAccount(did: String): UserSession? = accountsState.value.firstOrNull { it.did == did }

    override suspend fun saveSession(session: UserSession) {
        val existing = accountsState.value.firstOrNull { it.did == session.did }
        val merged =
            session.copy(
                displayName = session.displayName ?: existing?.displayName,
                avatarUrl = session.avatarUrl ?: existing?.avatarUrl,
            )
        accountsState.value = accountsState.value.filterNot { it.did == session.did } + merged
        activeDidState.value = merged.did
    }

    override suspend fun updateAccount(session: UserSession) {
        val existing = accountsState.value.firstOrNull { it.did == session.did }
        val merged =
            session.copy(
                displayName = session.displayName ?: existing?.displayName,
                avatarUrl = session.avatarUrl ?: existing?.avatarUrl,
            )
        accountsState.value =
            if (existing != null) {
                accountsState.value.map { if (it.did == session.did) merged else it }
            } else {
                accountsState.value + merged
            }
        if (activeDidState.value == null) {
            activeDidState.value = merged.did
        }
    }

    override suspend fun updateAccountProfile(
        did: String,
        displayName: String?,
        avatarUrl: String?,
    ) {
        accountsState.value =
            accountsState.value.map { account ->
                if (account.did == did) {
                    account.copy(
                        displayName = displayName?.takeIf { it.isNotBlank() } ?: account.displayName,
                        avatarUrl = avatarUrl?.takeIf { it.isNotBlank() } ?: account.avatarUrl,
                    )
                } else {
                    account
                }
            }
    }

    override suspend fun markSessionExpired(did: String) {
        accountsState.value =
            accountsState.value.map { account ->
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
    }

    override suspend fun switchAccount(did: String): Boolean {
        if (accountsState.value.none { it.did == did }) return false
        activeDidState.value = did
        return true
    }

    override suspend fun removeAccount(did: String) {
        val remaining = accountsState.value.filterNot { it.did == did }
        accountsState.value = remaining
        if (activeDidState.value == did || remaining.none { it.did == activeDidState.value }) {
            activeDidState.value = remaining.firstOrNull()?.did
        }
    }

    override suspend fun clear() {
        val active = getSession()
        if (active == null || accountsState.value.size <= 1) {
            accountsState.value = emptyList()
            activeDidState.value = null
        } else {
            removeAccount(active.did)
        }
    }
}
