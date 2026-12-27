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
        allowed = CalmMintLight,
        allowedContainer = CalmMintContainerLight,
        onAllowedContainer = CalmOnMintContainerLight,
        held = Color(0xFF3E5650),
        heldContainer = Color(0xFFE5EFEC),
        onHeldContainer = Color(0xFF1A302A),
        warning = CalmWarningLight,
        warningContainer = CalmWarningContainerLight,
        onWarningContainer = CalmOnWarningContainerLight,
        exception = Color(0xFF285F6B),
        exceptionContainer = Color(0xFFDCEEF2),
        onExceptionContainer = Color(0xFF0E323A),
    )
}

// Calm Control shapes: clean 20dp cards, 12-14dp small controls, restrained curvature
val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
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
        isAmoled -> Color(0xFF091311)
        isDark -> DarkSurface
        else -> LightSurface
    }
    val surfaceContainer = when {
        isAmoled -> Color(0xFF0D1816)
        isDark -> Color(0xFF112622)
        else -> Color(0xFFEEF4F2)
    }
    val surfaceContainerHigh = when {
        isAmoled -> AmoledSurfaceVariant
        isDark -> DarkSurfaceVariant
        else -> Color(0xFFE5EFEC)
    }
    val outline = if (isAmoled) AmoledOutline else if (isDark) DarkOutline else LightOutline
    val outlineVariant = if (isAmoled) AmoledOutlineVariant else if (isDark) DarkOutlineVariant else LightOutlineVariant
    val onSurface = if (isDark || isAmoled) DarkOnSurface else LightOnSurface
    val onSurfaceVariant = if (isDark || isAmoled) DarkOnSurfaceVariant else LightOnSurfaceVariant

    val (primary, onPrimary, primaryContainer, onPrimaryContainer, secondary, secondaryContainer, onSecondaryContainer, tertiary, tertiaryContainer, onTertiaryContainer) =
        when (palette) {
            AccentPalette.OCEAN -> if (isDark || isAmoled) {
                PaletteTokens(
                    CalmMintDark, CalmOnMintDark, CalmMintContainerDark, CalmOnMintContainerDark,
                    Color(0xFF8CC5B6), Color(0xFF142E28), Color(0xFFD2ECE5),
                    CalmWarningDark, CalmWarningContainerDark, CalmOnWarningContainerDark,
                )
            } else {
                PaletteTokens(
                    CalmMintLight, CalmOnMintLight, CalmMintContainerLight, CalmOnMintContainerLight,
                    Color(0xFF285F52), Color(0xFFE0EFEA), Color(0xFF0E2B24),
                    CalmWarningLight, CalmWarningContainerLight, CalmOnWarningContainerLight,
                )
            }
            AccentPalette.FOREST -> if (isDark || isAmoled) {
                PaletteTokens(
                    Color(0xFF77DAA9), Color(0xFF042618), Color(0xFF123B2A), Color(0xFFC2F5DC),
                    Color(0xFF9ACFA8), Color(0xFF1B3325), Color(0xFFD2EAD8),
                    CalmWarningDark, CalmWarningContainerDark, CalmOnWarningContainerDark,
                )
            } else {
                PaletteTokens(
                    Color(0xFF1F7A5A), Color.White, Color(0xFFCBF2E0), Color(0xFF043825),
                    Color(0xFF3E6B4F), Color(0xFFDCEEE0), Color(0xFF10301C),
                    CalmWarningLight, CalmWarningContainerLight, CalmOnWarningContainerLight,
                )
            }
            AccentPalette.SUNSET -> if (isDark || isAmoled) {
                PaletteTokens(
                    Color(0xFFF2A98A), Color(0xFF3E1605), Color(0xFF552715), Color(0xFFFFDACB),
                    Color(0xFFE2BE86), Color(0xFF3F3014), Color(0xFFFFE7C6),
                    CalmMintDark, CalmMintContainerDark, CalmOnMintContainerDark,
                )
            } else {
                PaletteTokens(
                    Color(0xFFB84E27), Color.White, Color(0xFFFCE0D5), Color(0xFF421504),
                    Color(0xFF915B19), Color(0xFFFAEBCC), Color(0xFF3A2002),
                    CalmMintLight, CalmMintContainerLight, CalmOnMintContainerLight,
                )
            }
            AccentPalette.LAVENDER -> if (isDark || isAmoled) {
                PaletteTokens(
                    Color(0xFFC5B9F5), Color(0xFF281759), Color(0xFF392B68), Color(0xFFE6DEFF),
                    Color(0xFF9EB9E8), Color(0xFF1C2E4F), Color(0xFFDCE7FB),
                    CalmMintDark, CalmMintContainerDark, CalmOnMintContainerDark,
                )
            } else {
                PaletteTokens(
                    Color(0xFF5F4899), Color.White, Color(0xFFEAE2FC), Color(0xFF1F0E4F),
                    Color(0xFF3A5C92), Color(0xFFDCE6F7), Color(0xFF0F264A),
                    CalmMintLight, CalmMintContainerLight, CalmOnMintContainerLight,
                )
            }
            AccentPalette.HOLIDAY -> if (isDark || isAmoled) {
                PaletteTokens(
                    Color(0xFFF298A6), Color(0xFF440B16), Color(0xFF5E1E2B), Color(0xFFFFDEE3),
                    CalmMintDark, CalmMintContainerDark, CalmOnMintContainerDark,
                    CalmWarningDark, CalmWarningContainerDark, CalmOnWarningContainerDark,
                )
            } else {
                PaletteTokens(
                    Color(0xFFB8354B), Color.White, Color(0xFFFCE0E4), Color(0xFF450914),
                    CalmMintLight, CalmMintContainerLight, CalmOnMintContainerLight,
                    CalmWarningLight, CalmWarningContainerLight, CalmOnWarningContainerLight,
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
            onTertiary = Color(0xFF2E2004),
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
            surfaceContainerHighest = Color(0xFF1B342E),
            outline = outline,
            outlineVariant = outlineVariant,
            error = CalmErrorDark,
            onError = CalmOnErrorDark,
            errorContainer = CalmErrorContainerDark,
            onErrorContainer = CalmOnErrorContainerDark,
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
            surfaceContainerHighest = Color(0xFFDCE7E3),
            outline = outline,
            outlineVariant = outlineVariant,
            error = CalmErrorLight,
            onError = CalmOnErrorLight,
            errorContainer = CalmErrorContainerLight,
            onErrorContainer = CalmOnErrorContainerLight,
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
    // Held is intentionally calm & neutral (information, not a reward/achievement).
    // Mint = interactive/active, Amber = warning, Red = error (on ColorScheme).
    return if (isDark || isAmoled) {
        SemanticColors(
            allowed = CalmMintDark,
            allowedContainer = CalmMintContainerDark,
            onAllowedContainer = CalmOnMintContainerDark,
            held = Color(0xFFA7B8B2),
            heldContainer = if (isAmoled) Color(0xFF12211D) else Color(0xFF142A25),
            onHeldContainer = Color(0xFFE6EFEC),
            warning = CalmWarningDark,
            warningContainer = CalmWarningContainerDark,
            onWarningContainer = CalmOnWarningContainerDark,
            exception = Color(0xFF8CCBD6),
            exceptionContainer = Color(0xFF123036),
            onExceptionContainer = Color(0xFFCDECEF),
        )
    } else {
        SemanticColors(
            allowed = CalmMintLight,
            allowedContainer = CalmMintContainerLight,
            onAllowedContainer = CalmOnMintContainerLight,
            held = Color(0xFF3E5650),
            heldContainer = Color(0xFFE5EFEC),
            onHeldContainer = Color(0xFF1A302A),
            warning = CalmWarningLight,
            warningContainer = CalmWarningContainerLight,
            onWarningContainer = CalmOnWarningContainerLight,
            exception = Color(0xFF216270),
            exceptionContainer = Color(0xFFDAEFF3),
            onExceptionContainer = Color(0xFF0B313A),
        )
    }
}

@Composable
fun NotiCapTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentPalette: AccentPalette = AccentPalette.OCEAN,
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
