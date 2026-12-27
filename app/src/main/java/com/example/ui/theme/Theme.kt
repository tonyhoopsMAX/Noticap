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
import com.example.util.LocalAppLanguage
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

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

private fun buildCalmColorScheme(isDark: Boolean, isAmoled: Boolean): ColorScheme {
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

    return if (isDark || isAmoled) {
        darkColorScheme(
            primary = CalmMintDark,
            onPrimary = CalmOnMintDark,
            primaryContainer = CalmMintContainerDark,
            onPrimaryContainer = CalmOnMintContainerDark,
            secondary = Color(0xFF8CC5B6),
            onSecondary = CalmOnMintDark,
            secondaryContainer = Color(0xFF142E28),
            onSecondaryContainer = Color(0xFFD2ECE5),
            tertiary = CalmWarningDark,
            onTertiary = Color(0xFF2E2004),
            tertiaryContainer = CalmWarningContainerDark,
            onTertiaryContainer = CalmOnWarningContainerDark,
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
            primary = CalmMintLight,
            onPrimary = CalmOnMintLight,
            primaryContainer = CalmMintContainerLight,
            onPrimaryContainer = CalmOnMintContainerLight,
            secondary = Color(0xFF285F52),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE0EFEA),
            onSecondaryContainer = Color(0xFF0E2B24),
            tertiary = CalmWarningLight,
            onTertiary = Color.White,
            tertiaryContainer = CalmWarningContainerLight,
            onTertiaryContainer = CalmOnWarningContainerLight,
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

private fun buildSemanticColors(isDark: Boolean, isAmoled: Boolean): SemanticColors {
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

    val colorScheme = buildCalmColorScheme(isDark, isAmoled)
    val semanticColors = buildSemanticColors(isDark, isAmoled)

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
        LocalAppStrings provides stringsForLanguage(AppLanguage.ENGLISH),
        LocalAppLanguage provides AppLanguage.ENGLISH,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content,
        )
    }
}
