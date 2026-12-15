package com.rmc8.android.urara.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(name = "urara_theme_settings")

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class AccentColorOption {
    DYNAMIC,
    BLUE,
    EMERALD,
    VIOLET,
    ROSE,
    AMBER,
}

data class ThemeSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColor: AccentColorOption = AccentColorOption.DYNAMIC,
    val fontScale: Float = 1.0f,
) {
    companion object {
        const val MIN_FONT_SCALE = 0.85f
        const val MAX_FONT_SCALE = 1.30f
    }
}

interface ThemePreferencesStore {
    val settingsFlow: Flow<ThemeSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setAccentColor(accentColor: AccentColorOption)
    suspend fun setFontScale(scale: Float)
}

@Singleton
class DataStoreThemePreferencesStore @Inject constructor(
    @ApplicationContext private val context: Context,
) : ThemePreferencesStore {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val FONT_SCALE = floatPreferencesKey("font_scale")
    }

    override val settingsFlow: Flow<ThemeSettings> = context.themeDataStore.data.map { prefs ->
        val mode = prefs[Keys.THEME_MODE]?.let { raw ->
            runCatching { ThemeMode.valueOf(raw) }.getOrNull()
        } ?: ThemeMode.SYSTEM
        val accent = prefs[Keys.ACCENT_COLOR]?.let { raw ->
            runCatching { AccentColorOption.valueOf(raw) }.getOrNull()
        } ?: AccentColorOption.DYNAMIC
        val scale = (prefs[Keys.FONT_SCALE] ?: 1.0f)
            .coerceIn(ThemeSettings.MIN_FONT_SCALE, ThemeSettings.MAX_FONT_SCALE)
        ThemeSettings(
            themeMode = mode,
            accentColor = accent,
            fontScale = scale,
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.themeDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    override suspend fun setAccentColor(accentColor: AccentColorOption) {
        context.themeDataStore.edit { prefs ->
            prefs[Keys.ACCENT_COLOR] = accentColor.name
        }
    }

    override suspend fun setFontScale(scale: Float) {
        val clamped = scale.coerceIn(ThemeSettings.MIN_FONT_SCALE, ThemeSettings.MAX_FONT_SCALE)
        context.themeDataStore.edit { prefs ->
            prefs[Keys.FONT_SCALE] = clamped
        }
    }
}
