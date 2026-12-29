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
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.util.AppLanguage
import com.example.util.LocalAppLanguage
import com.example.util.LocalAppStrings
import com.example.util.stringsForLanguage

val LocalSemanticColors = staticCompositionLocalOf {
    SemanticColors(
        allowed = EmeraldAccent,
        allowedContainer = EmeraldContainer,
        onAllowedContainer = EmeraldOnContainer,
        held = RoseCoral,
        heldContainer = RoseCoralContainer,
        onHeldContainer = RoseOnCoralContainer,
        warning = GoldAmber,
        warningContainer = GoldAmberContainer,
        onWarningContainer = GoldOnAmberContainer,
        exception = SkyTelemetry,
        exceptionContainer = SkyTelemetryContainer,
        onExceptionContainer = SkyOnTelemetryContainer,
        proAmber = GoldAmber,
        proAmberContainer = GoldAmberContainer,
        onProAmberContainer = GoldOnAmberContainer,
    )
}

val LocalIsDarkTheme = staticCompositionLocalOf { true }

private val PixelExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private val NextDarkColorScheme = darkColorScheme(
    primary = CobaltPrimary,
    onPrimary = CobaltOnPrimary,
    primaryContainer = CobaltPrimaryContainer,
    onPrimaryContainer = CobaltOnPrimaryContainer,
    secondary = EmeraldAccent,
    onSecondary = EmeraldOn,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldOnContainer,
    tertiary = SkyTelemetry,
    onTertiary = SkyOnTelemetry,
    tertiaryContainer = SkyTelemetryContainer,
    onTertiaryContainer = SkyOnTelemetryContainer,
    background = CobaltBackground,
    onBackground = CobaltOnSurface,
    surface = CobaltBackground,
    onSurface = CobaltOnSurface,
    surfaceVariant = CobaltSurfaceHigh,
    onSurfaceVariant = CobaltOnSurfaceVariant,
    surfaceContainerLowest = CobaltSurfaceLowest,
    surfaceContainerLow = CobaltSurfaceLow,
    surfaceContainer = CobaltSurface,
    surfaceContainerHigh = CobaltSurfaceHigh,
    surfaceContainerHighest = CobaltSurfaceHighest,
    outline = CobaltOutline,
    outlineVariant = CobaltOutlineVariant,
    error = RoseCoral,
    onError = RoseOnCoral,
    errorContainer = RoseCoralContainer,
    onErrorContainer = RoseOnCoralContainer,
)

private val NextLightColorScheme = lightColorScheme(
    primary = PixelLightPrimary,
    onPrimary = PixelLightOnPrimary,
    primaryContainer = PixelLightPrimaryContainer,
    onPrimaryContainer = PixelLightOnPrimaryContainer,
    secondary = PixelLightEmerald,
    onSecondary = PixelLightOnEmerald,
    secondaryContainer = PixelLightEmeraldContainer,
    onSecondaryContainer = PixelLightOnEmeraldContainer,
    tertiary = PixelLightSky,
    onTertiary = PixelLightOnSky,
    tertiaryContainer = PixelLightSkyContainer,
    onTertiaryContainer = PixelLightOnSkyContainer,
    background = PixelLightBackground,
    onBackground = PixelLightOnSurface,
    surface = PixelLightBackground,
    onSurface = PixelLightOnSurface,
    surfaceVariant = PixelLightSurfaceHigh,
    onSurfaceVariant = PixelLightOnSurfaceVariant,
    surfaceContainerLowest = PixelLightSurfaceLowest,
    surfaceContainerLow = PixelLightSurfaceLow,
    surfaceContainer = PixelLightSurface,
    surfaceContainerHigh = PixelLightSurfaceHigh,
    surfaceContainerHighest = PixelLightSurfaceHighest,
    outline = PixelLightOutline,
    outlineVariant = PixelLightOutlineVariant,
    error = PixelLightCoral,
    onError = PixelLightOnCoral,
    errorContainer = PixelLightCoralContainer,
    onErrorContainer = PixelLightOnCoralContainer,
)

private val DarkSemanticColors = SemanticColors(
    allowed = EmeraldAccent,
    allowedContainer = EmeraldContainer,
    onAllowedContainer = EmeraldOnContainer,
    held = RoseCoral,
    heldContainer = RoseCoralContainer,
    onHeldContainer = RoseOnCoralContainer,
    warning = GoldAmber,
    warningContainer = GoldAmberContainer,
    onWarningContainer = GoldOnAmberContainer,
    exception = SkyTelemetry,
    exceptionContainer = SkyTelemetryContainer,
    onExceptionContainer = SkyOnTelemetryContainer,
    proAmber = GoldAmber,
    proAmberContainer = GoldAmberContainer,
    onProAmberContainer = GoldOnAmberContainer,
)

private val LightSemanticColors = SemanticColors(
    allowed = PixelLightEmerald,
    allowedContainer = PixelLightEmeraldContainer,
    onAllowedContainer = PixelLightOnEmeraldContainer,
    held = PixelLightCoral,
    heldContainer = PixelLightCoralContainer,
    onHeldContainer = PixelLightOnCoralContainer,
    warning = PixelLightAmber,
    warningContainer = PixelLightAmberContainer,
    onWarningContainer = PixelLightOnAmberContainer,
    exception = PixelLightSky,
    exceptionContainer = PixelLightSkyContainer,
    onExceptionContainer = PixelLightOnSkyContainer,
    proAmber = PixelLightAmber,
    proAmberContainer = PixelLightAmberContainer,
    onProAmberContainer = PixelLightOnAmberContainer,
)

@Composable
fun NotiCapTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    fontStyle: AppFontStyle = AppFontStyle.SPACE_GROTESK,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !useDark
                isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    val colorScheme = if (useDark) NextDarkColorScheme else NextLightColorScheme
    val semanticColors = if (useDark) DarkSemanticColors else LightSemanticColors
    val localizedStrings = remember(appLanguage) { stringsForLanguage(appLanguage) }
    val typography = remember(fontStyle) { buildTypography(fontStyle) }
    val layoutDirection = if (appLanguage == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalSemanticColors provides semanticColors,
        LocalIsDarkTheme provides useDark,
        LocalAppLanguage provides appLanguage,
        LocalAppStrings provides localizedStrings,
        LocalLayoutDirection provides layoutDirection,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = PixelExpressiveShapes,
            content = content,
        )
    }
}
