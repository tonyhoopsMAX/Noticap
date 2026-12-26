package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.util.AppLanguage
import com.example.util.LocalAppStrings
import com.example.util.stringsForLanguage

val LocalSemanticColors = staticCompositionLocalOf {
    SemanticColors(
        allowed = Color(0xFF0E7C5F),
        allowedContainer = Color(0xFFD5F3E8),
        onAllowedContainer = Color(0xFF063A2C),
        held = Color(0xFF0F6B7E),
        heldContainer = Color(0xFFD2ECF2),
        onHeldContainer = Color(0xFF06343E),
        warning = Color(0xFFB45309),
        warningContainer = Color(0xFFFEF3C7),
        onWarningContainer = Color(0xFF5A2A03),
        exception = Color(0xFF4F46E5),
        exceptionContainer = Color(0xFFE0E7FF),
        onExceptionContainer = Color(0xFF1E1B4B),
    )
}

val AppShapes = Shapes(
    small = RoundedCornerShape(topStart = 12.dp, topEnd = 8.dp, bottomEnd = 12.dp, bottomStart = 8.dp),
    medium = RoundedCornerShape(topStart = 20.dp, topEnd = 14.dp, bottomEnd = 20.dp, bottomStart = 14.dp),
    large = RoundedCornerShape(topStart = 26.dp, topEnd = 20.dp, bottomEnd = 26.dp, bottomStart = 20.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private fun buildColorScheme(palette: AccentPalette, isDark: Boolean, isAmoled: Boolean): ColorScheme {
    val bg = when {
        isAmoled -> AmoledBackground
        isDark -> DarkBackground
        else -> LightBackground
    }
    val surface = when {
        isAmoled -> AmoledSurface
        isDark -> DarkSurface
        else -> LightSurface
    }
    val surfaceVariant = when {
        isAmoled -> AmoledSurfaceVariant
        isDark -> DarkSurfaceVariant
        else -> LightSurfaceVariant
    }
    val surfaceContainerLow = when {
        isAmoled -> Color(0xFF07090B)
        isDark -> Color(0xFF12181B)
        else -> Color(0xFFFFFFFF)
    }
    val surfaceContainer = when {
        isAmoled -> Color(0xFF0E1114)
        isDark -> Color(0xFF182126)
        else -> Color(0xFFF0F4F6)
    }
    val surfaceContainerHigh = when {
        isAmoled -> Color(0xFF15191D)
        isDark -> Color(0xFF202B31)
        else -> Color(0xFFE7EDF0)
    }
    val outline = if (isAmoled) AmoledOutline else if (isDark) DarkOutline else LightOutline
    val outlineVariant = if (isAmoled) AmoledOutlineVariant else if (isDark) DarkOutlineVariant else LightOutlineVariant
    val onSurface = if (isDark || isAmoled) DarkOnSurface else LightOnSurface
    val onSurfaceVariant = if (isDark || isAmoled) DarkOnSurfaceVariant else LightOnSurfaceVariant

    val (primary, onPrimary, primaryContainer, onPrimaryContainer, secondary, secondaryContainer, onSecondaryContainer, tertiary, tertiaryContainer, onTertiaryContainer) =
        when (palette) {
            AccentPalette.OCEAN -> if (isDark || isAmoled) {
                PaletteTokens(
                    Color(0xFF67D5E8), Color(0xFF00363F), Color(0xFF004F5C), Color(0xFFB5F0FA),
                    Color(0xFF7AD8B6), Color(0xFF124D3A), Color(0xFFC1F5DF),
                    Color(0xFFFFB871), Color(0xFF5D3408), Color(0xFFFFDEC0),
                )
            } else {
                PaletteTokens(
                    Color(0xFF0F6B7E), Color(0xFFFFFFFF), Color(0xFFCDEEF5), Color(0xFF04303A),
                    Color(0xFF1B7A5D), Color(0xFFCFEFE3), Color(0xFF063829),
                    Color(0xFFB55D12), Color(0xFFFFE5CC), Color(0xFF472002),
                )
            }
            AccentPalette.FOREST -> if (isDark || isAmoled) {
                PaletteTokens(
                    Color(0xFF77DAA9), Color(0xFF003822), Color(0xFF0D5236), Color(0xFFB9F6D6),
                    Color(0xFF9ACFA8), Color(0xFF214A2F), Color(0xFFD0F0D9),
                    Color(0xFFEAC16C), Color(0xFF543F0C), Color(0xFFFFE6B3),
                )
            } else {
                PaletteTokens(
                    Color(0xFF1F7A5A), Color(0xFFFFFFFF), Color(0xFFCBF2E0), Color(0xFF043825),
                    Color(0xFF3E6B4F), Color(0xFFD6EBD9), Color(0xFF10301C),
                    Color(0xFF9B6A12), Color(0xFFFDEAC4), Color(0xFF3D2702),
                )
            }
            AccentPalette.SUNSET -> if (isDark || isAmoled) {
                PaletteTokens(
                    Color(0xFFFFB08F), Color(0xFF571E07), Color(0xFF7A2E11), Color(0xFFFFDACB),
                    Color(0xFFF0BE82), Color(0xFF593E12), Color(0xFFFFE5C2),
                    Color(0xFF81D2CE), Color(0xFF0F4C4A), Color(0xFFC4F2EF),
                )
            } else {
                PaletteTokens(
                    Color(0xFFC85A32), Color(0xFFFFFFFF), Color(0xFFFFDDD0), Color(0xFF461603),
                    Color(0xFFA0641B), Color(0xFFFCE7C5), Color(0xFF3F2303),
                    Color(0xFF1C7573), Color(0xFFC9EFED), Color(0xFF043332),
                )
            }
            AccentPalette.LAVENDER -> if (isDark || isAmoled) {
                PaletteTokens(
                    Color(0xFFCBBFFF), Color(0xFF341E72), Color(0xFF4B338C), Color(0xFFE6DEFF),
                    Color(0xFFA8C6FF), Color(0xFF1E3E72), Color(0xFFD9E6FF),
                    Color(0xFFFFB1C8), Color(0xFF66243B), Color(0xFFFFD8E4),
                )
            } else {
                PaletteTokens(
                    Color(0xFF6750A4), Color(0xFFFFFFFF), Color(0xFFE8DEFF), Color(0xFF210E59),
                    Color(0xFF3C639F), Color(0xFFD7E5FF), Color(0xFF0F2B57),
                    Color(0xFFA13F61), Color(0xFFFFDAE6), Color(0xFF470B23),
                )
            }
            AccentPalette.HOLIDAY -> if (isDark || isAmoled) {
                PaletteTokens(
                    Color(0xFFFF93A3), Color(0xFF5A0E1E), Color(0xFF7B2135), Color(0xFFFFDCE1),
                    Color(0xFF79E0BC), Color(0xFF0F4C39), Color(0xFFC4FAE5),
                    Color(0xFFF4C86A), Color(0xFF503A07), Color(0xFFFFEAB9),
                )
            } else {
                PaletteTokens(
                    Color(0xFFC93B52), Color(0xFFFFFFFF), Color(0xFFFFDFE3), Color(0xFF4D0B18),
                    Color(0xFF1E6B56), Color(0xFFD2F1E1), Color(0xFF063326),
                    Color(0xFFB97D14), Color(0xFFFDF0CE), Color(0xFF3E2600),
                )
            }
        }

    return if (isDark || isAmoled) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onPrimary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onPrimary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = bg,
            onBackground = onSurface,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            surfaceContainerLowest = bg,
            surfaceContainerLow = surfaceContainerLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            surfaceContainerHighest = surfaceVariant,
            outline = outline,
            outlineVariant = outlineVariant,
            error = Color(0xFFFF8A80),
            onError = Color(0xFF4C0806),
            errorContainer = Color(0xFF6D1916),
            onErrorContainer = Color(0xFFFFDAD6),
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = Color.White,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = bg,
            onBackground = onSurface,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = surfaceContainerLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            surfaceContainerHighest = surfaceVariant,
            outline = outline,
            outlineVariant = outlineVariant,
            error = Color(0xFFC62828),
            onError = Color.White,
            errorContainer = Color(0xFFFFE1DF),
            onErrorContainer = Color(0xFF510605),
        )
    }
}

private data class PaletteTokens(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
)

private fun buildSemanticColors(isDark: Boolean, isAmoled: Boolean): SemanticColors {
    return if (isDark || isAmoled) {
        SemanticColors(
            allowed = Color(0xFF5AD9A6),
            allowedContainer = Color(0xFF0E3B2C),
            onAllowedContainer = Color(0xFFBAF5DC),
            held = Color(0xFF6AD0E5),
            heldContainer = Color(0xFF0E3742),
            onHeldContainer = Color(0xFFC4F1FA),
            warning = Color(0xFFFFC15E),
            warningContainer = Color(0xFF473108),
            onWarningContainer = Color(0xFFFFE5B4),
            exception = Color(0xFFA7B4FF),
            exceptionContainer = Color(0xFF232B5E),
            onExceptionContainer = Color(0xFFDDE2FF),
        )
    } else {
        SemanticColors(
            allowed = Color(0xFF0E7C5F),
            allowedContainer = Color(0xFFD5F3E8),
            onAllowedContainer = Color(0xFF063A2C),
            held = Color(0xFF0F6B7E),
            heldContainer = Color(0xFFD2ECF2),
            onHeldContainer = Color(0xFF06343E),
            warning = Color(0xFFB45309),
            warningContainer = Color(0xFFFEF3C7),
            onWarningContainer = Color(0xFF5A2A03),
            exception = Color(0xFF4338CA),
            exceptionContainer = Color(0xFFE0E7FF),
            onExceptionContainer = Color(0xFF1E1B4B),
        )
    }
}

@Composable
fun NotiCapTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    accentPalette: AccentPalette = AccentPalette.HOLIDAY,
    fontStyle: AppFontStyle = AppFontStyle.DEFAULT,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val isAmoled = themeMode == ThemeMode.AMOLED
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.AMOLED -> true
    }

    val colorScheme = buildColorScheme(accentPalette, isDark, isAmoled)
    val semanticColors = buildSemanticColors(isDark, isAmoled)
    val typography = buildTypography(fontStyle)
    val strings = stringsForLanguage(appLanguage)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalSemanticColors provides semanticColors,
        LocalAppStrings provides strings,
        com.example.util.LocalAppLanguage provides appLanguage,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = AppShapes,
            content = content,
        )
    }
}
