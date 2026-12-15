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

private val LightColors = lightColorScheme(
    primary = Color(0xFF00629E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFE5FF),
    onPrimaryContainer = Color(0xFF001D34),
    secondary = Color(0xFF526070),
    surface = Color(0xFFFDFCFF),
    background = Color(0xFFFDFCFF),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF99CBFF),
    onPrimary = Color(0xFF003355),
    primaryContainer = Color(0xFF004A78),
    onPrimaryContainer = Color(0xFFCFE5FF),
    secondary = Color(0xFFBAC8DB),
    surface = Color(0xFF0F1419),
    background = Color(0xFF0F1419),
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
        lightPrimary = Color(0xFF005FA3),
        lightOnPrimary = Color.White,
        lightContainer = Color(0xFFD1E4FF),
        lightOnContainer = Color(0xFF001D36),
        darkPrimary = Color(0xFF9ECAFF),
        darkOnPrimary = Color(0xFF003258),
        darkContainer = Color(0xFF00497D),
        darkOnContainer = Color(0xFFD1E4FF),
    ),
    AccentColorOption.INDIGO to AccentPalette(
        lightPrimary = Color(0xFF3949AB),
        lightOnPrimary = Color.White,
        lightContainer = Color(0xFFDEE1FF),
        lightOnContainer = Color(0xFF0A1557),
        darkPrimary = Color(0xFFBAC3FF),
        darkOnPrimary = Color(0xFF1B2878),
        darkContainer = Color(0xFF2B3990),
        darkOnContainer = Color(0xFFDEE1FF),
    ),
    AccentColorOption.TEAL to AccentPalette(
        lightPrimary = Color(0xFF006970),
        lightOnPrimary = Color.White,
        lightContainer = Color(0xFF9DF0F8),
        lightOnContainer = Color(0xFF002022),
        darkPrimary = Color(0xFF7AD3DB),
        darkOnPrimary = Color(0xFF00363A),
        darkContainer = Color(0xFF004F54),
        darkOnContainer = Color(0xFF9DF0F8),
    ),
    AccentColorOption.EMERALD to AccentPalette(
        lightPrimary = Color(0xFF006B54),
        lightOnPrimary = Color.White,
        lightContainer = Color(0xFF8FF8D5),
        lightOnContainer = Color(0xFF002117),
        darkPrimary = Color(0xFF72DBB9),
        darkOnPrimary = Color(0xFF00382A),
        darkContainer = Color(0xFF00513F),
        darkOnContainer = Color(0xFF8FF8D5),
    ),
    AccentColorOption.YELLOW to AccentPalette(
        lightPrimary = Color(0xFF785900),
        lightOnPrimary = Color.White,
        lightContainer = Color(0xFFFFDF98),
        lightOnContainer = Color(0xFF251A00),
        darkPrimary = Color(0xFFF3C043),
        darkOnPrimary = Color(0xFF3F2D00),
        darkContainer = Color(0xFF5B4300),
        darkOnContainer = Color(0xFFFFDF98),
    ),
    AccentColorOption.ORANGE to AccentPalette(
        lightPrimary = Color(0xFFB34400),
        lightOnPrimary = Color.White,
        lightContainer = Color(0xFFFFDBCB),
        lightOnContainer = Color(0xFF391100),
        darkPrimary = Color(0xFFFFB690),
        darkOnPrimary = Color(0xFF5E2100),
        darkContainer = Color(0xFF883200),
        darkOnContainer = Color(0xFFFFDBCB),
    ),
    AccentColorOption.RED to AccentPalette(
        lightPrimary = Color(0xFFB3261E),
        lightOnPrimary = Color.White,
        lightContainer = Color(0xFFF9DEDC),
        lightOnContainer = Color(0xFF410E0B),
        darkPrimary = Color(0xFFF2B8B5),
        darkOnPrimary = Color(0xFF601410),
        darkContainer = Color(0xFF8C1D18),
        darkOnContainer = Color(0xFFF9DEDC),
    ),
    AccentColorOption.PINK to AccentPalette(
        lightPrimary = Color(0xFFB0226A),
        lightOnPrimary = Color.White,
        lightContainer = Color(0xFFFFD8E7),
        lightOnContainer = Color(0xFF3E0021),
        darkPrimary = Color(0xFFFFAFD2),
        darkOnPrimary = Color(0xFF630037),
        darkContainer = Color(0xFF8D0050),
        darkOnContainer = Color(0xFFFFD8E7),
    ),
    AccentColorOption.ROSE to AccentPalette(
        lightPrimary = Color(0xFF9C4058),
        lightOnPrimary = Color.White,
        lightContainer = Color(0xFFFFD9DF),
        lightOnContainer = Color(0xFF3F0017),
        darkPrimary = Color(0xFFFFB1C0),
        darkOnPrimary = Color(0xFF5F112B),
        darkContainer = Color(0xFF7E2941),
        darkOnContainer = Color(0xFFFFD9DF),
    ),
    AccentColorOption.VIOLET to AccentPalette(
        lightPrimary = Color(0xFF6750A4),
        lightOnPrimary = Color.White,
        lightContainer = Color(0xFFEADDFF),
        lightOnContainer = Color(0xFF21005D),
        darkPrimary = Color(0xFFD0BCFF),
        darkOnPrimary = Color(0xFF381E72),
        darkContainer = Color(0xFF4F378B),
        darkOnContainer = Color(0xFFEADDFF),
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
        darkTheme -> DarkColors
        else -> LightColors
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
