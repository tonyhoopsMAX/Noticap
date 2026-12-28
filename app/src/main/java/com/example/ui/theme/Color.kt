package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Obsidian"),
    AMOLED("AMOLED"),
    LIGHT("Light"),
}

enum class AccentPalette(val label: String, val swatch: Color) {
    TEAL("Precision Teal", Color(0xFF2DD4BF)),
    AMBER("Signal Amber", Color(0xFFF59E0B)),
    OCEAN("Calm Teal", Color(0xFF0F766E)),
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

// NotiCap Next — Obsidian Precision (Dark)
val DarkBackground = Color(0xFF080A0C)
val DarkSurface = Color(0xFF111519)
val DarkSurfaceVariant = Color(0xFF181E24)
val DarkSurfaceHighest = Color(0xFF202830)
val DarkOutline = Color(0xFF263038)
val DarkOutlineVariant = Color(0xFF1C242B)
val DarkOnSurface = Color(0xFFF1F5F9)
val DarkOnSurfaceVariant = Color(0xFF94A3B8)
val DarkTertiaryText = Color(0xFF64748B)

// NotiCap Next — AMOLED True Black
val AmoledBackground = Color(0xFF000000)
val AmoledSurface = Color(0xFF090C0F)
val AmoledSurfaceVariant = Color(0xFF11161B)
val AmoledOutline = Color(0xFF202930)
val AmoledOutlineVariant = Color(0xFF161D22)

// NotiCap Next — Crisp Cool Light
val LightBackground = Color(0xFFF4F7F8)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE7EEF0)
val LightSurfaceHighest = Color(0xFFDAE4E8)
val LightOutline = Color(0xFFBAC8CE)
val LightOutlineVariant = Color(0xFFD5E0E4)
val LightOnSurface = Color(0xFF0C1418)
val LightOnSurfaceVariant = Color(0xFF475569)

// Precision Teal Accent Tokens (active capping, healthy telemetry, primary actions)
val NextTealDark = Color(0xFF2DD4BF)
val NextOnTealDark = Color(0xFF042F2E)
val NextTealContainerDark = Color(0xFF0F2D2C)
val NextOnTealContainerDark = Color(0xFF99F6E4)

val NextTealLight = Color(0xFF0F766E)
val NextOnTealLight = Color(0xFFFFFFFF)
val NextTealContainerLight = Color(0xFFCCFBF1)
val NextOnTealContainerLight = Color(0xFF042F2E)

// Signal Amber Accent Tokens (Pro, Daily Pass, rewarded ad credits, warnings)
val NextAmberDark = Color(0xFFF59E0B)
val NextOnAmberDark = Color(0xFF291800)
val NextAmberContainerDark = Color(0xFF2E2109)
val NextOnAmberContainerDark = Color(0xFFFDE68A)

val NextAmberLight = Color(0xFFB45309)
val NextOnAmberLight = Color(0xFFFFFFFF)
val NextAmberContainerLight = Color(0xFFFEF3C7)
val NextOnAmberContainerLight = Color(0xFF451A03)

// Critical Coral / Error Tokens (stopped listener, severe thermal, destructive)
val NextErrorDark = Color(0xFFF87171)
val NextOnErrorDark = Color(0xFF450A0A)
val NextErrorContainerDark = Color(0xFF3F1416)
val NextOnErrorContainerDark = Color(0xFFFECACA)

val NextErrorLight = Color(0xFFB91C1C)
val NextOnErrorLight = Color(0xFFFFFFFF)
val NextErrorContainerLight = Color(0xFFFEE2E2)
val NextOnErrorContainerLight = Color(0xFF450A0A)

// Secondary Slate Blue (info / exceptions / neutral telemetry series)
val NextInfoDark = Color(0xFF38BDF8)
val NextInfoContainerDark = Color(0xFF0E2534)
val NextOnInfoContainerDark = Color(0xFFBAE6FD)

val NextInfoLight = Color(0xFF0369A1)
val NextInfoContainerLight = Color(0xFFE0F2FE)
val NextOnInfoContainerLight = Color(0xFF0C4A6E)

// Brand icon fallback colors
val BrandWhatsApp = Color(0xFF1E9E56)
val BrandInstagram = Color(0xFFD63E7A)
val BrandYouTube = Color(0xFFD93025)
val BrandGmail = Color(0xFFC53929)
val BrandTelegram = Color(0xFF1E88E5)
val BrandSnapchat = Color(0xFFC9A600)
val BrandFacebook = Color(0xFF1867C0)
val BrandShopping = Color(0xFFE06620)
val BrandGame = Color(0xFF6B42C7)
val BrandBank = Color(0xFF0F766E)
