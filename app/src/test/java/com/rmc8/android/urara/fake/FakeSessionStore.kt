package com.rmc8.android.urara.fake

import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.local.UserSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeSessionStore(
    initialSession: UserSession? = null,
) : SessionStore {
    private val state = MutableStateFlow(initialSession)
    override val sessionFlow: Flow<UserSession?> = state.asStateFlow()

    override suspend fun getSession(): UserSession? = state.value

    override suspend fun saveSession(session: UserSession) {
        state.value = session
    }

    override suspend fun clear() {
        state.value = null
    }
}
