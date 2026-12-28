package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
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

val LocalSemanticColors = staticCompositionLocalOf {
    SemanticColors(
        allowed = NextTealDark,
        allowedContainer = NextTealContainerDark,
        onAllowedContainer = NextOnTealContainerDark,
        held = DarkOnSurfaceVariant,
        heldContainer = DarkSurfaceVariant,
        onHeldContainer = DarkOnSurface,
        warning = NextAmberDark,
        warningContainer = NextAmberContainerDark,
        onWarningContainer = NextOnAmberContainerDark,
        exception = NextInfoDark,
        exceptionContainer = NextInfoContainerDark,
        onExceptionContainer = NextOnInfoContainerDark,
        proAmber = NextAmberDark,
        proAmberContainer = NextAmberContainerDark,
        onProAmberContainer = NextOnAmberContainerDark,
    )
}

private val NextShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun NotiCapTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val isAmoled = themeMode == ThemeMode.AMOLED

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = NextTealDark,
            onPrimary = NextOnTealDark,
            primaryContainer = NextTealContainerDark,
            onPrimaryContainer = NextOnTealContainerDark,
            secondary = NextAmberDark,
            onSecondary = NextOnAmberDark,
            secondaryContainer = NextAmberContainerDark,
            onSecondaryContainer = NextOnAmberContainerDark,
            tertiary = NextInfoDark,
            onTertiary = Color(0xFF062133),
            tertiaryContainer = NextInfoContainerDark,
            onTertiaryContainer = NextOnInfoContainerDark,
            background = if (isAmoled) AmoledBackground else DarkBackground,
            onBackground = DarkOnSurface,
            surface = if (isAmoled) AmoledBackground else DarkBackground,
            onSurface = DarkOnSurface,
            surfaceVariant = if (isAmoled) AmoledSurfaceVariant else DarkSurfaceVariant,
            onSurfaceVariant = DarkOnSurfaceVariant,
            surfaceContainerLowest = if (isAmoled) AmoledBackground else DarkBackground,
            surfaceContainerLow = if (isAmoled) AmoledSurface else DarkSurface,
            surfaceContainer = if (isAmoled) AmoledSurface else DarkSurface,
            surfaceContainerHigh = if (isAmoled) AmoledSurfaceVariant else DarkSurfaceVariant,
            surfaceContainerHighest = if (isAmoled) AmoledSurfaceVariant else DarkSurfaceHighest,
            outline = if (isAmoled) AmoledOutline else DarkOutline,
            outlineVariant = if (isAmoled) AmoledOutlineVariant else DarkOutlineVariant,
            error = NextErrorDark,
            onError = NextOnErrorDark,
            errorContainer = NextErrorContainerDark,
            onErrorContainer = NextOnErrorContainerDark,
        )
    } else {
        lightColorScheme(
            primary = NextTealLight,
            onPrimary = NextOnTealLight,
            primaryContainer = NextTealContainerLight,
            onPrimaryContainer = NextOnTealContainerLight,
            secondary = NextAmberLight,
            onSecondary = NextOnAmberLight,
            secondaryContainer = NextAmberContainerLight,
            onSecondaryContainer = NextOnAmberContainerLight,
            tertiary = NextInfoLight,
            onTertiary = Color.White,
            tertiaryContainer = NextInfoContainerLight,
            onTertiaryContainer = NextOnInfoContainerLight,
            background = LightBackground,
            onBackground = LightOnSurface,
            surface = LightBackground,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightOnSurfaceVariant,
            surfaceContainerLowest = LightSurface,
            surfaceContainerLow = LightSurface,
            surfaceContainer = LightSurface,
            surfaceContainerHigh = LightSurfaceVariant,
            surfaceContainerHighest = LightSurfaceHighest,
            outline = LightOutline,
            outlineVariant = LightOutlineVariant,
            error = NextErrorLight,
            onError = NextOnErrorLight,
            errorContainer = NextErrorContainerLight,
            onErrorContainer = NextOnErrorContainerLight,
        )
    }

    val semanticColors = if (isDark) {
        SemanticColors(
            allowed = NextTealDark,
            allowedContainer = NextTealContainerDark,
            onAllowedContainer = NextOnTealContainerDark,
            held = DarkOnSurfaceVariant,
            heldContainer = if (isAmoled) AmoledSurfaceVariant else DarkSurfaceVariant,
            onHeldContainer = DarkOnSurface,
            warning = NextAmberDark,
            warningContainer = NextAmberContainerDark,
            onWarningContainer = NextOnAmberContainerDark,
            exception = NextInfoDark,
            exceptionContainer = NextInfoContainerDark,
            onExceptionContainer = NextOnInfoContainerDark,
            proAmber = NextAmberDark,
            proAmberContainer = NextAmberContainerDark,
            onProAmberContainer = NextOnAmberContainerDark,
        )
    } else {
        SemanticColors(
            allowed = NextTealLight,
            allowedContainer = NextTealContainerLight,
            onAllowedContainer = NextOnTealContainerLight,
            held = LightOnSurfaceVariant,
            heldContainer = LightSurfaceVariant,
            onHeldContainer = LightOnSurface,
            warning = NextAmberLight,
            warningContainer = NextAmberContainerLight,
            onWarningContainer = NextOnAmberContainerLight,
            exception = NextInfoLight,
            exceptionContainer = NextInfoContainerLight,
            onExceptionContainer = NextOnInfoContainerLight,
            proAmber = NextAmberLight,
            proAmberContainer = NextAmberContainerLight,
            onProAmberContainer = NextOnAmberContainerLight,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildTypography(),
            shapes = NextShapes,
            content = content,
        )
    }
}
