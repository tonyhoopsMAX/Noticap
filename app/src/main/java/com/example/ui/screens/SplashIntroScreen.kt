package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.ExpressiveWavyProgress
import com.example.ui.components.LocalCalmMode
import com.example.ui.components.ScallopedCookieShape
import com.example.util.DailyQuote
import com.example.util.FestivalThemeId
import com.example.util.LocalAppStrings
import com.example.util.QuotesManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Flagship opaque Material 3 Expressive splash screen.
 * Features an opaque multi-stop tonal gradient backdrop, harmonic calm-shield wave geometry,
 * overlapping shield crest badge, tracked editorial wordmark, and staggered quote card.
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
    val strings = LocalAppStrings.current
    val calmMode = LocalCalmMode.current
    val crestScale = remember { Animatable(if (calmMode) 1f else 0.72f) }
    val ringsScale = remember { Animatable(if (calmMode) 1f else 0.60f) }
    val cardSlide = remember { Animatable(if (calmMode) 0f else 24f) }
    val progress = remember { Animatable(0f) }

    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val onPrimaryContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val tertiaryContainer = MaterialTheme.colorScheme.tertiaryContainer
    val surfaceLow = MaterialTheme.colorScheme.surfaceContainerLow
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    val bgTop = if (isDark) {
        MaterialTheme.colorScheme.background
    } else {
        lerp(festivalTheme.splashBgLight, Color.White, 0.35f)
    }
    val bgMid = if (isDark) {
        lerp(MaterialTheme.colorScheme.surface, primaryContainer, 0.16f)
    } else {
        festivalTheme.splashBgLight
    }
    val bgBottom = if (isDark) {
        MaterialTheme.colorScheme.background
    } else {
        lerp(MaterialTheme.colorScheme.background, primaryContainer, 0.28f)
    }

    val ringPrimary = if (isDark) primary.copy(alpha = 0.28f) else primary.copy(alpha = 0.20f)
    val ringSecondary = if (isDark) primaryContainer.copy(alpha = 0.38f) else primary.copy(alpha = 0.11f)

    val iconRes = if (festivalTheme.useFestiveIcon) {
        R.drawable.ic_noticap_festive
    } else {
        R.drawable.img_noticap_normal_1798201667065
    }

    LaunchedEffect(Unit) {
        onAppearPlayMelody()
        if (!calmMode) {
            launch {
                crestScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow,
                    ),
                )
            }
            launch {
                ringsScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                )
            }
            launch {
                cardSlide.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                )
            }
        }
        val durationMs = when {
            calmMode -> 1300
            festivalTheme.useFestiveIcon -> 3200
            else -> 2300
        }
        launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMs, easing = LinearEasing),
            )
        }
        delay(durationMs + 220L)
        onFinish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(bgTop, bgMid, bgBottom),
                ),
            )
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
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top editorial header: Symmetrical centered shield / festival status badge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = surfaceLow,
                    tonalElevation = 2.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (festivalTheme.useFestiveIcon) {
                                Icons.Rounded.AutoAwesome
                            } else {
                                Icons.Rounded.Shield
                            },
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = festivalTheme.chipLabel ?: "Calm Shield",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = onSurface,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            // Centerpiece: Concentric harmonic shield geometry + layered brand crest + editorial typography
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(216.dp),
                ) {
                    // Architectural vector wave rings — lightweight zero-overdraw canvas geometry
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(ringsScale.value),
                    ) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxR = size.minDimension / 2f

                        drawCircle(
                            color = ringSecondary,
                            radius = maxR * 0.96f,
                            center = center,
                            style = Stroke(
                                width = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f), 0f),
                                cap = StrokeCap.Round,
                            ),
                        )
                        drawCircle(
                            color = ringPrimary,
                            radius = maxR * 0.80f,
                            center = center,
                            style = Stroke(width = 1.6.dp.toPx()),
                        )
                        drawArc(
                            color = primary.copy(alpha = 0.42f),
                            startAngle = -50f,
                            sweepAngle = 110f,
                            useCenter = false,
                            topLeft = Offset(center.x - maxR * 0.88f, center.y - maxR * 0.88f),
                            size = androidx.compose.ui.geometry.Size(maxR * 1.76f, maxR * 1.76f),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = primary.copy(alpha = 0.42f),
                            startAngle = 130f,
                            sweepAngle = 110f,
                            useCenter = false,
                            topLeft = Offset(center.x - maxR * 0.88f, center.y - maxR * 0.88f),
                            size = androidx.compose.ui.geometry.Size(maxR * 1.76f, maxR * 1.76f),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }

                    // Layered scalloped crest + overlapping quiet-bell status seal
                    Box(
                        modifier = Modifier.scale(crestScale.value),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = ScallopedCookieShape(lobes = 10, depthFraction = 0.055f),
                            color = surfaceLow,
                            border = BorderStroke(2.dp, primaryContainer),
                            shadowElevation = 8.dp,
                            modifier = Modifier.size(144.dp),
                        ) {
                            Image(
                                painter = painterResource(id = iconRes),
                                contentDescription = if (festivalTheme.useFestiveIcon) {
                                    "NotiCap festive bell icon"
                                } else {
                                    "NotiCap everyday bell icon"
                                },
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = primary,
                            border = BorderStroke(2.5.dp, bgMid),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 6.dp, y = 2.dp)
                                .size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsPaused,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "ON-DEVICE NOTIFICATION GUARD",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.8.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = primary,
                    maxLines = 1,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "NotiCap",
                    style = MaterialTheme.typography.displayLarge.copy(letterSpacing = (-1).sp),
                    fontWeight = FontWeight.Bold,
                    color = onSurface,
                    maxLines = 1,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (festivalTheme != FestivalThemeId.NORMAL) {
                        festivalTheme.greeting
                    } else {
                        strings.splashTagline
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (nextEventSummary != null && festivalTheme.chipLabel == null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = tertiaryContainer,
                    ) {
                        Text(
                            text = nextEventSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Editorial Daily Quote Card with accent rail and staggered slide entrance
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = surfaceLow,
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { translationY = cardSlide.value },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(54.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(primary),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = strings.dailyQuoteLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.FormatQuote,
                                    contentDescription = null,
                                    tint = primaryContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Text(
                                text = "“${dailyQuote.text}”",
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = FontStyle.Italic,
                                color = onSurface,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "— ${dailyQuote.author}",
                                style = MaterialTheme.typography.labelSmall,
                                color = onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Bottom loading dock
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = surfaceLow,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 280.dp)
                    .padding(bottom = 8.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    ExpressiveWavyProgress(
                        progress = progress.value,
                        color = primary,
                        trackColor = onPrimaryContainer.copy(alpha = 0.14f),
                        strokeWidth = 3.5.dp,
                        amplitude = 2.2.dp,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.splashTapContinue,
                        style = MaterialTheme.typography.labelSmall,
                        color = onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
