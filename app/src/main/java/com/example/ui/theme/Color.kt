package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED("AMOLED"),
}

enum class AccentPalette(val label: String, val swatch: Color) {
    OCEAN("Ocean", Color(0xFF0F6B7E)),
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

// Shared neutral surfaces (fresh crisp opaque tones — zero muddy transparency)
val LightBackground = Color(0xFFF3FAF7)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE3F0EB)
val LightOutline = Color(0xFFB7CFC6)
val LightOutlineVariant = Color(0xFFD3E4DD)
val LightOnSurface = Color(0xFF142722)
val LightOnSurfaceVariant = Color(0xFF425E56)

val DarkBackground = Color(0xFF0E1417)
val DarkSurface = Color(0xFF161E22)
val DarkSurfaceVariant = Color(0xFF212C32)
val DarkOutline = Color(0xFF3E4E56)
val DarkOutlineVariant = Color(0xFF29353C)
val DarkOnSurface = Color(0xFFE4EEF2)
val DarkOnSurfaceVariant = Color(0xFF9FB2BC)

val AmoledBackground = Color(0xFF000000)
val AmoledSurface = Color(0xFF0B0E10)
val AmoledSurfaceVariant = Color(0xFF161B1E)
val AmoledOutline = Color(0xFF2F383D)
val AmoledOutlineVariant = Color(0xFF1F262A)

// App brand tile colors (calm, legible)
val BrandWhatsApp = Color(0xFF1E9E56)
val BrandInstagram = Color(0xFFD63E7A)
val BrandYouTube = Color(0xFFD93025)
val BrandGmail = Color(0xFFC53929)
val BrandTelegram = Color(0xFF1E88E5)
val BrandSnapchat = Color(0xFFC9A600)
val BrandFacebook = Color(0xFF1867C0)
val BrandShopping = Color(0xFFE06620)
val BrandGame = Color(0xFF6B42C7)
val BrandBank = Color(0xFF0F6B7E)

// Default template aliases (kept to avoid any stray refs)
val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)
val Purple40 = Color(0xFF6650A4)
val PurpleGrey40 = Color(0xFF625B71)
val Pink40 = Color(0xFF7D5260)
