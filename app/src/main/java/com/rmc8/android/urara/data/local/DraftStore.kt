package com.rmc8.android.urara.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.draftsDataStore: DataStore<Preferences> by preferencesDataStore(name = "urara_drafts")

@Serializable
data class PostDraft(
    val id: String,
    val text: String,
    val lang: String = "en",
    val imageUris: List<String> = emptyList(),
    val imageAlts: List<String> = emptyList(),
    val updatedAtMs: Long = System.currentTimeMillis(),
)

interface DraftStore {
    val draftsFlow: Flow<List<PostDraft>>

    suspend fun saveDraft(draft: PostDraft)

    suspend fun deleteDraft(id: String)
}

@Singleton
class DataStoreDraftStore
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val json: Json,
    ) : DraftStore {
        private val draftsKey = stringPreferencesKey("drafts_json")

        override val draftsFlow: Flow<List<PostDraft>> =
            context.draftsDataStore.data.map { prefs ->
                val raw = prefs[draftsKey] ?: return@map emptyList()
                runCatching { json.decodeFromString<List<PostDraft>>(raw) }
                    .getOrDefault(emptyList())
                    .sortedByDescending { it.updatedAtMs }
            }

        override suspend fun saveDraft(draft: PostDraft) {
            context.draftsDataStore.edit { prefs ->
                val current =
                    prefs[draftsKey]
                        ?.let { runCatching { json.decodeFromString<List<PostDraft>>(it) }.getOrDefault(emptyList()) }
                        ?: emptyList()
                val updated =
                    (listOf(draft) + current.filterNot { it.id == draft.id })
                        .sortedByDescending { it.updatedAtMs }
                        .take(50)
                prefs[draftsKey] = json.encodeToString(updated)
            }
        }

        override suspend fun deleteDraft(id: String) {
            context.draftsDataStore.edit { prefs ->
                val current =
                    prefs[draftsKey]
                        ?.let { runCatching { json.decodeFromString<List<PostDraft>>(it) }.getOrDefault(emptyList()) }
                        ?: emptyList()
                val updated = current.filterNot { it.id == id }
                prefs[draftsKey] = json.encodeToString(updated)
            }
        }
    }
