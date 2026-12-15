package com.rmc8.android.urara.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "urara_session")

data class UserSession(
    val did: String,
    val handle: String,
    val accessJwt: String,
    val refreshJwt: String,
    val serviceUrl: String,
)

interface SessionStore {
    val sessionFlow: Flow<UserSession?>
    suspend fun getSession(): UserSession?
    suspend fun saveSession(session: UserSession)
    suspend fun clear()

    companion object {
        const val DEFAULT_PDS_URL = "https://bsky.social"
    }
}

@Singleton
class DataStoreSessionStore @Inject constructor(
    @ApplicationContext private val context: Context,
) : SessionStore {
    private object Keys {
        val DID = stringPreferencesKey("did")
        val HANDLE = stringPreferencesKey("handle")
        val ACCESS_JWT = stringPreferencesKey("access_jwt")
        val REFRESH_JWT = stringPreferencesKey("refresh_jwt")
        val SERVICE_URL = stringPreferencesKey("service_url")
    }

    override val sessionFlow: Flow<UserSession?> = context.sessionDataStore.data.map { prefs ->
        val did = prefs[Keys.DID]
        val handle = prefs[Keys.HANDLE]
        val accessJwt = prefs[Keys.ACCESS_JWT]
        val refreshJwt = prefs[Keys.REFRESH_JWT]
        val serviceUrl = prefs[Keys.SERVICE_URL] ?: SessionStore.DEFAULT_PDS_URL

        if (did != null && handle != null && accessJwt != null && refreshJwt != null) {
            UserSession(
                did = did,
                handle = handle,
                accessJwt = accessJwt,
                refreshJwt = refreshJwt,
                serviceUrl = serviceUrl,
            )
        } else {
            null
        }
    }

    override suspend fun getSession(): UserSession? = sessionFlow.first()

    override suspend fun saveSession(session: UserSession) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.DID] = session.did
            prefs[Keys.HANDLE] = session.handle
            prefs[Keys.ACCESS_JWT] = session.accessJwt
            prefs[Keys.REFRESH_JWT] = session.refreshJwt
            prefs[Keys.SERVICE_URL] = session.serviceUrl
        }
    }

    override suspend fun clear() {
        context.sessionDataStore.edit { it.clear() }
    }
}
