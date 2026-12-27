package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.ExpressiveWavyProgress
import com.example.ui.components.LocalCalmMode
import com.example.util.DailyQuote
import com.example.util.FestivalThemeId
import com.example.util.QuotesManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Calm Control launch splash screen:
 * Clean animated bell emblem with subtle concentric ring wave and signature wavy progress line.
 * Launch-only — no replay button is exposed in Settings.
 */
@Composable
fun SplashIntroScreen(
    isDark: Boolean,
    festivalTheme: FestivalThemeId = FestivalThemeId.NORMAL,
    nextEventSummary: String? = null,
    dailyQuote: DailyQuote = QuotesManager.randomLocalQuote(),
    onAppearPlayMelody: () -> Unit,
    onFinish: () -> Unit,
) {
    val calmMode = LocalCalmMode.current
    val emblemAlpha = remember { Animatable(if (calmMode) 1f else 0f) }
    val emblemScale = remember { Animatable(if (calmMode) 1f else 0.90f) }
    val ringExpand = remember { Animatable(if (calmMode) 1f else 0.65f) }
    val bellTilt = remember { Animatable(0f) }
    val progress = remember { Animatable(0f) }

    val bg = MaterialTheme.colorScheme.background
    val surface = MaterialTheme.colorScheme.surfaceContainerLow
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    LaunchedEffect(Unit) {
        onAppearPlayMelody()
        val durationMs = if (calmMode) 750 else 1250
        if (!calmMode) {
            launch {
                emblemAlpha.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
            }
            launch {
                emblemScale.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
            }
            launch {
                ringExpand.animateTo(1f, tween(760, easing = FastOutSlowInEasing))
            }
            launch {
                delay(120L)
                bellTilt.animateTo(-10f, tween(120, easing = FastOutSlowInEasing))
                bellTilt.animateTo(9f, tween(140, easing = FastOutSlowInEasing))
                bellTilt.animateTo(-4f, tween(120, easing = FastOutSlowInEasing))
                bellTilt.animateTo(0f, tween(120, easing = FastOutSlowInEasing))
            }
        }
        launch {
            progress.animateTo(1f, tween(durationMs, easing = LinearEasing))
        }
        delay(durationMs + 140L)
        onFinish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onFinish,
            )
            .testTag("splash_intro_screen"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Centerpiece: animated bell emblem with subtle concentric wave rings
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = emblemAlpha.value
                    scaleX = emblemScale.value
                    scaleY = emblemScale.value
                },
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(168.dp),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxR = size.minDimension / 2f
                        val outerR = maxR * (0.72f + 0.24f * ringExpand.value)
                        val innerR = maxR * (0.58f + 0.16f * ringExpand.value)
                        drawCircle(
                            color = primary.copy(alpha = if (isDark) 0.16f else 0.12f),
                            radius = outerR,
                            center = center,
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                        drawCircle(
                            color = primary.copy(alpha = if (isDark) 0.28f else 0.22f),
                            radius = innerR,
                            center = center,
                            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = surface,
                        border = BorderStroke(1.dp, outlineVariant),
                        tonalElevation = 0.dp,
                        modifier = Modifier.size(88.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(primaryContainer.copy(alpha = if (isDark) 0.55f else 0.65f)),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "NotiCap bell emblem",
                                tint = primary,
                                modifier = Modifier
                                    .size(40.dp)
                                    .graphicsLayer { rotationZ = bellTilt.value },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "NotiCap",
                    style = MaterialTheme.typography.headlineLarge,
                    color = onSurface,
                    maxLines = 1,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Quiet, app-by-app notification limits",
                    style = MaterialTheme.typography.bodyMedium,
                    color = onSurfaceVariant,
                    maxLines = 1,
                )
            }

            // Signature subtle wavy progress line at the bottom
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 180.dp)
                    .padding(bottom = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                ExpressiveWavyProgress(
                    progress = progress.value,
                    color = primary,
                    trackColor = outlineVariant,
                    strokeWidth = 3.dp,
                    amplitude = 2.dp,
                    wavelength = 20.dp,
                )
            }
        }
    }
}
