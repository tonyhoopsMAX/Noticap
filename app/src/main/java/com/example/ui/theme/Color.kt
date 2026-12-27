package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED("AMOLED"),
}

enum class AccentPalette(val label: String, val swatch: Color) {
    OCEAN("Calm Teal", Color(0xFF0E6B56)),
    FOREST("Forest", Color(0xFF1F7A5A)),
    SUNSET("Sunset", Color(0xFFC85A32)),
    LAVENDER("Lavender", Color(0xFF6750A4)),
    HOLIDAY("Holiday", Color(0xFFC93B52)),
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
)

// Calm Control Light theme — crisp off-white canvas, pure white surfaces, accessible teal ink
val LightBackground = Color(0xFFF5F8F7)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE5EFEC)
val LightOutline = Color(0xFFB7CBC4)
val LightOutlineVariant = Color(0xFFCEDAD5)
val LightOnSurface = Color(0xFF0E221D)
val LightOnSurfaceVariant = Color(0xFF455C55)

// Calm Control Dark theme — deep teal surfaces, quiet precision, mint accent
val DarkBackground = Color(0xFF071512)
val DarkSurface = Color(0xFF0E211D)
val DarkSurfaceVariant = Color(0xFF142A25)
val DarkOutline = Color(0xFF2A403A)
val DarkOutlineVariant = Color(0xFF213630)
val DarkOnSurface = Color(0xFFF2F6F4)
val DarkOnSurfaceVariant = Color(0xFFA7B8B2)

// Calm Control AMOLED theme — true black canvas with deep teal surfaces
val AmoledBackground = Color(0xFF000000)
val AmoledSurface = Color(0xFF091311)
val AmoledSurfaceVariant = Color(0xFF101D1A)
val AmoledOutline = Color(0xFF233530)
val AmoledOutlineVariant = Color(0xFF1A2925)

// Calm Control Core Accent Tokens
val CalmMintDark = Color(0xFF79D9C0)
val CalmOnMintDark = Color(0xFF06241D)
val CalmMintContainerDark = Color(0xFF153830)
val CalmOnMintContainerDark = Color(0xFFC5F2E6)

val CalmMintLight = Color(0xFF0E6B56)
val CalmOnMintLight = Color(0xFFFFFFFF)
val CalmMintContainerLight = Color(0xFFD6EFE8)
val CalmOnMintContainerLight = Color(0xFF052E24)

val CalmWarningDark = Color(0xFFE2B45F)
val CalmWarningContainerDark = Color(0xFF3A2D12)
val CalmOnWarningContainerDark = Color(0xFFF6DFB0)

val CalmWarningLight = Color(0xFF9A6400)
val CalmWarningContainerLight = Color(0xFFFDF0CE)
val CalmOnWarningContainerLight = Color(0xFF442A00)

val CalmErrorDark = Color(0xFFF28B82)
val CalmOnErrorDark = Color(0xFF3E0A07)
val CalmErrorContainerDark = Color(0xFF4A1D1B)
val CalmOnErrorContainerDark = Color(0xFFFFDAD6)

val CalmErrorLight = Color(0xFFBA2D25)
val CalmOnErrorLight = Color(0xFFFFFFFF)
val CalmErrorContainerLight = Color(0xFFFDE4E2)
val CalmOnErrorContainerLight = Color(0xFF4D0D0A)

// App brand tile colors (calm, legible fallback tints)
val BrandWhatsApp = Color(0xFF1E9E56)
val BrandInstagram = Color(0xFFD63E7A)
val BrandYouTube = Color(0xFFD93025)
val BrandGmail = Color(0xFFC53929)
val BrandTelegram = Color(0xFF1E88E5)
val BrandSnapchat = Color(0xFFC9A600)
val BrandFacebook = Color(0xFF1867C0)
val BrandShopping = Color(0xFFE06620)
val BrandGame = Color(0xFF6B42C7)
val BrandBank = Color(0xFF0E6B56)

// Default template aliases (kept to avoid any stray refs)
val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)
val Purple40 = Color(0xFF6650A4)
val PurpleGrey40 = Color(0xFF625B71)
val Pink40 = Color(0xFF7D5260)
