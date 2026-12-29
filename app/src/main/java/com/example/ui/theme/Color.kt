package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class ThemeMode(val label: String, val subtitle: String) {
    SYSTEM("System", "Follow Android light/dark setting"),
    LIGHT("Light", "Bright airy Pixel canvas"),
    DARK("Dark", "Crisp deep slate canvas"),
}

data class SemanticColors(
    val allowed: Color,
    val allowedContainer: Color,
    val onAllowedContainer: Color,
    val held: Color,
    val heldContainer: Color,
    val onHeldContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val exception: Color,
    val exceptionContainer: Color,
    val onExceptionContainer: Color,
    val proAmber: Color,
    val proAmberContainer: Color,
    val onProAmberContainer: Color,
)

// --- Bright Pixel M3 Expressive — Dark Palette ---
val CobaltBackground = Color(0xFF0C1220)
val CobaltSurfaceLowest = Color(0xFF080D18)
val CobaltSurfaceLow = Color(0xFF131B2D)
val CobaltSurface = Color(0xFF172136)
val CobaltSurfaceHigh = Color(0xFF1E2B45)
val CobaltSurfaceHighest = Color(0xFF283959)
val CobaltOutline = Color(0xFF3E537D)
val CobaltOutlineVariant = Color(0xFF283755)
val CobaltOnSurface = Color(0xFFF3F7FF)
val CobaltOnSurfaceVariant = Color(0xFFA6B6D6)

val CobaltPrimary = Color(0xFF6CB2FF)
val CobaltOnPrimary = Color(0xFF002652)
val CobaltPrimaryContainer = Color(0xFF163D78)
val CobaltOnPrimaryContainer = Color(0xFFDCEBFF)

val EmeraldAccent = Color(0xFF34E0A1)
val EmeraldOn = Color(0xFF003221)
val EmeraldContainer = Color(0xFF0B3D2C)
val EmeraldOnContainer = Color(0xFFBBFCE3)

val SkyTelemetry = Color(0xFF45C8FF)
val SkyOnTelemetry = Color(0xFF002B3F)
val SkyTelemetryContainer = Color(0xFF0A3950)
val SkyOnTelemetryContainer = Color(0xFFCDEFFF)

val GoldAmber = Color(0xFFFFC83D)
val GoldAmberContainer = Color(0xFF422D00)
val GoldOnAmberContainer = Color(0xFFFFEBB5)

val RoseCoral = Color(0xFFFF758F)
val RoseOnCoral = Color(0xFF490016)
val RoseCoralContainer = Color(0xFF4B1424)
val RoseOnCoralContainer = Color(0xFFFFD8DF)

// --- Bright Pixel M3 Expressive — Light Palette ---
val PixelLightBackground = Color(0xFFF4F8FF)
val PixelLightSurfaceLowest = Color(0xFFFFFFFF)
val PixelLightSurfaceLow = Color(0xFFFFFFFF)
val PixelLightSurface = Color(0xFFEDF3FF)
val PixelLightSurfaceHigh = Color(0xFFE3ECFF)
val PixelLightSurfaceHighest = Color(0xFFD6E4FF)
val PixelLightOutline = Color(0xFF7587AA)
val PixelLightOutlineVariant = Color(0xFFD0DCF2)
val PixelLightOnSurface = Color(0xFF0E172A)
val PixelLightOnSurfaceVariant = Color(0xFF4A5B7A)

val PixelLightPrimary = Color(0xFF0B63F6)
val PixelLightOnPrimary = Color(0xFFFFFFFF)
val PixelLightPrimaryContainer = Color(0xFFD8E7FF)
val PixelLightOnPrimaryContainer = Color(0xFF001E57)

val PixelLightEmerald = Color(0xFF00A870)
val PixelLightOnEmerald = Color(0xFFFFFFFF)
val PixelLightEmeraldContainer = Color(0xFFD1FAEB)
val PixelLightOnEmeraldContainer = Color(0xFF003220)

val PixelLightSky = Color(0xFF008FD1)
val PixelLightOnSky = Color(0xFFFFFFFF)
val PixelLightSkyContainer = Color(0xFFD4F1FF)
val PixelLightOnSkyContainer = Color(0xFF002B42)

val PixelLightAmber = Color(0xFFD98200)
val PixelLightAmberContainer = Color(0xFFFFF0C7)
val PixelLightOnAmberContainer = Color(0xFF3E2200)

val PixelLightCoral = Color(0xFFE03558)
val PixelLightOnCoral = Color(0xFFFFFFFF)
val PixelLightCoralContainer = Color(0xFFFFDFE6)
val PixelLightOnCoralContainer = Color(0xFF490012)

// Bright chart & brand accent picks
val BrandWhatsApp = Color(0xFF16C163)
val BrandInstagram = Color(0xFFF03C86)
val BrandYouTube = Color(0xFFFF3D33)
val BrandGmail = Color(0xFFEA4335)
val BrandTelegram = Color(0xFF1DA1F2)
val BrandSnapchat = Color(0xFFFFCC00)
val BrandFacebook = Color(0xFF1877F2)
val BrandShopping = Color(0xFFFF7A21)
val BrandGame = Color(0xFF7C4DFF)
val BrandBank = Color(0xFF00A39A)
