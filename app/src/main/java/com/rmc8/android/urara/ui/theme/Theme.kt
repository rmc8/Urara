package com.rmc8.android.urara.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.rmc8.android.urara.data.local.AccentColorOption
import com.rmc8.android.urara.data.local.ThemeMode
import com.rmc8.android.urara.data.local.ThemeSettings

private val NeutralLightColors = lightColorScheme(
    primary = Color(0xFF1B5E8A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E9F8),
    onPrimaryContainer = Color(0xFF0A273B),
    secondary = Color(0xFF565E66),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6E9ED),
    onSecondaryContainer = Color(0xFF1C2024),
    surface = Color(0xFFFCFCFD),
    onSurface = Color(0xFF17191C),
    onSurfaceVariant = Color(0xFF5C626B),
    surfaceContainerLow = Color(0xFFF5F6F8),
    surfaceContainer = Color(0xFFF0F2F5),
    surfaceContainerHigh = Color(0xFFE9ECEF),
    background = Color(0xFFFCFCFD),
    onBackground = Color(0xFF17191C),
    outline = Color(0xFF888E96),
    outlineVariant = Color(0xFFDDE1E6),
)

private val NeutralDarkColors = darkColorScheme(
    primary = Color(0xFF8DC2EA),
    onPrimary = Color(0xFF0A2F4A),
    primaryContainer = Color(0xFF16476B),
    onPrimaryContainer = Color(0xFFD6E9F8),
    secondary = Color(0xFFB5BCC4),
    onSecondary = Color(0xFF23282D),
    secondaryContainer = Color(0xFF2C3137),
    onSecondaryContainer = Color(0xFFE1E5EA),
    surface = Color(0xFF101316),
    onSurface = Color(0xFFE9ECEF),
    onSurfaceVariant = Color(0xFF9BA3AE),
    surfaceContainerLow = Color(0xFF161A1E),
    surfaceContainer = Color(0xFF1B2025),
    surfaceContainerHigh = Color(0xFF23282E),
    background = Color(0xFF101316),
    onBackground = Color(0xFFE9ECEF),
    outline = Color(0xFF6B727C),
    outlineVariant = Color(0xFF2B3037),
)

private data class AccentPalette(
    val lightPrimary: Color,
    val lightOnPrimary: Color,
    val lightContainer: Color,
    val lightOnContainer: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkContainer: Color,
    val darkOnContainer: Color,
)

private val ACCENT_PALETTES = mapOf(
    AccentColorOption.BLUE to AccentPalette(
        lightPrimary = Color(0xFF1B5E8A),
        lightOnPrimary = Color.White,
        lightContainer = Color(0xFFD8E8F5),
        lightOnContainer = Color(0xFF0C2A3E),
        darkPrimary = Color(0xFF8CC0E6),
        darkOnPrimary = Color(0xFF0D2E45),
        darkContainer = Color(0xFF1A4666),
        darkOnContainer = Color(0xFFD8E8F5),
    ),
    AccentColorOption.INDIGO to AccentPalette(
        lightPrimary = Color(0xFF3F4E9E),
        lightOnPrimary = Color.White,
        lightContainer = Color(0xFFE0E4F7),
        lightOnContainer = Color(0xFF161E4A),
        darkPrimary = Color(0xFFAFB9EC),
        darkOnPrimary = Color(0xFF1B2459),
        darkContainer = Color(0xFF2E3A78),
        darkOnContainer = Color(0xFFE0E4F7),
    ),
    AccentColorOption.TEAL to AccentPalette(
        lightPrimary = Color(0xFF14666B),
        lightOnPrimary = Color.White,
        lightContainer = Color(0xFFD1ECEE),
        lightOnContainer = Color(0xFF092C2E),
        darkPrimary = Color(0xFF7AC9CE),
        darkOnPrimary = Color(0xFF0B3235),
        darkContainer = Color(0xFF154C50),
        darkOnContainer = Color(0xFFD1ECEE),
    ),
    AccentColorOption.EMERALD to AccentPalette(
        lightPrimary = Color(0xFF1D6951),
        lightOnPrimary = Color.White,
        lightContainer = Color(0xFFD3ECE2),
        lightOnContainer = Color(0xFF0B2D22),
        darkPrimary = Color(0xFF7CC8AE),
        darkOnPrimary = Color(0xFF0C3225),
        darkContainer = Color(0xFF194D3B),
        darkOnContainer = Color(0xFFD3ECE2),
    ),
    AccentColorOption.YELLOW to AccentPalette(
        lightPrimary = Color(0xFF7A5B0C),
        lightOnPrimary = Color.White,
        lightContainer = Color(0xFFF5E7BF),
        lightOnContainer = Color(0xFF2E2102),
        darkPrimary = Color(0xFFE0C068),
        darkOnPrimary = Color(0xFF382800),
        darkContainer = Color(0xFF55400D),
        darkOnContainer = Color(0xFFF5E7BF),
    ),
    AccentColorOption.ORANGE to AccentPalette(
        lightPrimary = Color(0xFFA24B1C),
        lightOnPrimary = Color.White,
        lightContainer = Color(0xFFF7DFD2),
        lightOnContainer = Color(0xFF3B1806),
        darkPrimary = Color(0xFFE7A47E),
        darkOnPrimary = Color(0xFF471E08),
        darkContainer = Color(0xFF6B3215),
        darkOnContainer = Color(0xFFF7DFD2),
    ),
    AccentColorOption.RED to AccentPalette(
        lightPrimary = Color(0xFFA63434),
        lightOnPrimary = Color.White,
        lightContainer = Color(0xFFF6DADA),
        lightOnContainer = Color(0xFF3E1010),
        darkPrimary = Color(0xFFE49B9B),
        darkOnPrimary = Color(0xFF471313),
        darkContainer = Color(0xFF6D2323),
        darkOnContainer = Color(0xFFF6DADA),
    ),
    AccentColorOption.PINK to AccentPalette(
        lightPrimary = Color(0xFF9F3567),
        lightOnPrimary = Color.White,
        lightContainer = Color(0xFFF5DAE7),
        lightOnContainer = Color(0xFF3A1024),
        darkPrimary = Color(0xFFE3A0BF),
        darkOnPrimary = Color(0xFF47132B),
        darkContainer = Color(0xFF6C2446),
        darkOnContainer = Color(0xFFF5DAE7),
    ),
    AccentColorOption.ROSE to AccentPalette(
        lightPrimary = Color(0xFF8E4354),
        lightOnPrimary = Color.White,
        lightContainer = Color(0xFFF2DDE2),
        lightOnContainer = Color(0xFF36141C),
        darkPrimary = Color(0xFFDCA4B0),
        darkOnPrimary = Color(0xFF421922),
        darkContainer = Color(0xFF622D39),
        darkOnContainer = Color(0xFFF2DDE2),
    ),
    AccentColorOption.VIOLET to AccentPalette(
        lightPrimary = Color(0xFF65509A),
        lightOnPrimary = Color.White,
        lightContainer = Color(0xFFE6DFF5),
        lightOnContainer = Color(0xFF231842),
        darkPrimary = Color(0xFFC2B2E8),
        darkOnPrimary = Color(0xFF2B1F4C),
        darkContainer = Color(0xFF473771),
        darkOnContainer = Color(0xFFE6DFF5),
    ),
    AccentColorOption.SLATE to AccentPalette(
        lightPrimary = Color(0xFF3E4752),
        lightOnPrimary = Color.White,
        lightContainer = Color(0xFFE1E5EA),
        lightOnContainer = Color(0xFF1A1F24),
        darkPrimary = Color(0xFFC4CBD4),
        darkOnPrimary = Color(0xFF1F242A),
        darkContainer = Color(0xFF384049),
        darkOnContainer = Color(0xFFE1E5EA),
    ),
)

fun accentPreviewColor(option: AccentColorOption, isDark: Boolean): Color? {
    val palette = ACCENT_PALETTES[option] ?: return null
    return if (isDark) palette.darkPrimary else palette.lightPrimary
}

@Composable
fun UraraTheme(
    themeSettings: ThemeSettings = ThemeSettings(),
    applySystemBars: Boolean = true,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeSettings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val activeAccent = if (darkTheme) {
        themeSettings.darkAccentColor
    } else {
        themeSettings.lightAccentColor
    }

    val baseScheme: ColorScheme = when {
        activeAccent == AccentColorOption.DYNAMIC &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> NeutralDarkColors
        else -> NeutralLightColors
    }

    val palette = ACCENT_PALETTES[activeAccent]
    val colorScheme = if (palette != null) {
        if (darkTheme) {
            baseScheme.copy(
                primary = palette.darkPrimary,
                onPrimary = palette.darkOnPrimary,
                primaryContainer = palette.darkContainer,
                onPrimaryContainer = palette.darkOnContainer,
            )
        } else {
            baseScheme.copy(
                primary = palette.lightPrimary,
                onPrimary = palette.lightOnPrimary,
                primaryContainer = palette.lightContainer,
                onPrimaryContainer = palette.lightOnContainer,
            )
        }
    } else {
        baseScheme
    }

    val baseDensity = LocalDensity.current
    val clampedScale = themeSettings.fontScale.coerceIn(
        ThemeSettings.MIN_FONT_SCALE,
        ThemeSettings.MAX_FONT_SCALE,
    )
    val scaledDensity = Density(
        density = baseDensity.density,
        fontScale = baseDensity.fontScale * clampedScale,
    )

    val view = LocalView.current
    if (applySystemBars && !view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
