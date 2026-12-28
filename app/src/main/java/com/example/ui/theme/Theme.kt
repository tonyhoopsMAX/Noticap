package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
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

private val NextShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val NextColorScheme = darkColorScheme(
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

private val NextSemanticColors = SemanticColors(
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

@Composable
fun NotiCapTheme(
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    fontStyle: AppFontStyle = AppFontStyle.SPACE_GROTESK,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    val localizedStrings = remember(appLanguage) { stringsForLanguage(appLanguage) }
    val typography = remember(fontStyle) { buildTypography(fontStyle) }
    val layoutDirection = if (appLanguage == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalSemanticColors provides NextSemanticColors,
        LocalAppLanguage provides appLanguage,
        LocalAppStrings provides localizedStrings,
        LocalLayoutDirection provides layoutDirection,
    ) {
        MaterialTheme(
            colorScheme = NextColorScheme,
            typography = typography,
            shapes = NextShapes,
            content = content,
        )
    }
}
