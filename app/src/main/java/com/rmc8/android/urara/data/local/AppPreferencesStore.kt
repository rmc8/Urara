package com.rmc8.android.urara.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "urara_app_settings")

enum class ImageLayoutMode(
    val storageValue: String,
) {
    GRID("grid"),
    HORIZONTAL_SQUARE("horizontal_square"),
    ;

    companion object {
        fun fromStorageValue(value: String?): ImageLayoutMode = entries.firstOrNull { it.storageValue == value } ?: GRID
    }
}

data class LocalAppSettings(
    val autoplayVideos: Boolean = true,
    val requireAltText: Boolean = false,
    val showTimelineQuickFilterBar: Boolean = false,
    val showPostInspector: Boolean = false,
    val zenMode: Boolean = false,
    val mediaGalleryMode: Boolean = false,
    val reduceMotion: Boolean = false,
    val hideReactionCounts: Boolean = false,
    val enableExternalMediaEmbeds: Boolean = true,
    val imageLayoutMode: ImageLayoutMode = ImageLayoutMode.GRID,
    val primaryPostLanguage: String = Locale.getDefault().language.ifBlank { "en" },
    val contentLanguages: Set<String> = emptySet(),
)

interface AppPreferencesStore {
    val settingsFlow: Flow<LocalAppSettings>

    suspend fun setAutoplayVideos(enabled: Boolean)

    suspend fun setRequireAltText(enabled: Boolean)

    suspend fun setShowTimelineQuickFilterBar(enabled: Boolean)

    suspend fun setShowPostInspector(enabled: Boolean)

    suspend fun setZenMode(enabled: Boolean)

    suspend fun setMediaGalleryMode(enabled: Boolean)

    suspend fun setReduceMotion(enabled: Boolean)

    suspend fun setHideReactionCounts(enabled: Boolean)

    suspend fun setEnableExternalMediaEmbeds(enabled: Boolean)

    suspend fun setImageLayoutMode(mode: ImageLayoutMode)

    suspend fun setPrimaryPostLanguage(languageCode: String)

    suspend fun setContentLanguages(languageCodes: Set<String>)
}

@Singleton
class DataStoreAppPreferencesStore
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : AppPreferencesStore {
        private object Keys {
            val AUTOPLAY_VIDEOS = booleanPreferencesKey("autoplay_videos")
            val REQUIRE_ALT_TEXT = booleanPreferencesKey("require_alt_text")
            val SHOW_TIMELINE_QUICK_FILTER_BAR = booleanPreferencesKey("show_timeline_quick_filter_bar")
            val SHOW_POST_INSPECTOR = booleanPreferencesKey("show_post_inspector")
            val ZEN_MODE = booleanPreferencesKey("zen_mode")
            val MEDIA_GALLERY_MODE = booleanPreferencesKey("media_gallery_mode")
            val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
            val HIDE_REACTION_COUNTS = booleanPreferencesKey("hide_reaction_counts")
            val ENABLE_EXTERNAL_MEDIA_EMBEDS = booleanPreferencesKey("enable_external_media_embeds")
            val IMAGE_LAYOUT_MODE = stringPreferencesKey("image_layout_mode")
            val PRIMARY_POST_LANGUAGE = stringPreferencesKey("primary_post_language")
            val CONTENT_LANGUAGES = stringSetPreferencesKey("content_languages")
        }

        override val settingsFlow: Flow<LocalAppSettings> =
            context.appDataStore.data.map { prefs ->
                LocalAppSettings(
                    autoplayVideos = prefs[Keys.AUTOPLAY_VIDEOS] ?: true,
                    requireAltText = prefs[Keys.REQUIRE_ALT_TEXT] ?: false,
                    showTimelineQuickFilterBar = prefs[Keys.SHOW_TIMELINE_QUICK_FILTER_BAR] ?: false,
                    showPostInspector = prefs[Keys.SHOW_POST_INSPECTOR] ?: false,
                    zenMode = prefs[Keys.ZEN_MODE] ?: false,
                    mediaGalleryMode = prefs[Keys.MEDIA_GALLERY_MODE] ?: false,
                    reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
                    hideReactionCounts = prefs[Keys.HIDE_REACTION_COUNTS] ?: false,
                    enableExternalMediaEmbeds = prefs[Keys.ENABLE_EXTERNAL_MEDIA_EMBEDS] ?: true,
                    imageLayoutMode = ImageLayoutMode.fromStorageValue(prefs[Keys.IMAGE_LAYOUT_MODE]),
                    primaryPostLanguage =
                        prefs[Keys.PRIMARY_POST_LANGUAGE]
                            ?: Locale.getDefault().language.ifBlank { "en" },
                    contentLanguages = prefs[Keys.CONTENT_LANGUAGES] ?: emptySet(),
                )
            }

        override suspend fun setAutoplayVideos(enabled: Boolean) {
            context.appDataStore.edit { it[Keys.AUTOPLAY_VIDEOS] = enabled }
        }

        override suspend fun setRequireAltText(enabled: Boolean) {
            context.appDataStore.edit { it[Keys.REQUIRE_ALT_TEXT] = enabled }
        }

        override suspend fun setShowTimelineQuickFilterBar(enabled: Boolean) {
            context.appDataStore.edit { it[Keys.SHOW_TIMELINE_QUICK_FILTER_BAR] = enabled }
        }

        override suspend fun setShowPostInspector(enabled: Boolean) {
            context.appDataStore.edit { it[Keys.SHOW_POST_INSPECTOR] = enabled }
        }

        override suspend fun setZenMode(enabled: Boolean) {
            context.appDataStore.edit { it[Keys.ZEN_MODE] = enabled }
        }

        override suspend fun setMediaGalleryMode(enabled: Boolean) {
            context.appDataStore.edit { it[Keys.MEDIA_GALLERY_MODE] = enabled }
        }

        override suspend fun setReduceMotion(enabled: Boolean) {
            context.appDataStore.edit { it[Keys.REDUCE_MOTION] = enabled }
        }

        override suspend fun setHideReactionCounts(enabled: Boolean) {
            context.appDataStore.edit { it[Keys.HIDE_REACTION_COUNTS] = enabled }
        }

        override suspend fun setEnableExternalMediaEmbeds(enabled: Boolean) {
            context.appDataStore.edit { it[Keys.ENABLE_EXTERNAL_MEDIA_EMBEDS] = enabled }
        }

        override suspend fun setImageLayoutMode(mode: ImageLayoutMode) {
            context.appDataStore.edit { it[Keys.IMAGE_LAYOUT_MODE] = mode.storageValue }
        }

        override suspend fun setPrimaryPostLanguage(languageCode: String) {
            context.appDataStore.edit { it[Keys.PRIMARY_POST_LANGUAGE] = languageCode }
        }

        override suspend fun setContentLanguages(languageCodes: Set<String>) {
            context.appDataStore.edit { it[Keys.CONTENT_LANGUAGES] = languageCodes }
        }
    }
