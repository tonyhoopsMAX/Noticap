package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalSemanticColors
import com.example.util.NotiCapSoundPlayer
import com.example.util.UiSound
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class BurstParticle(
    val angleRad: Float,
    val distanceFactor: Float,
    val radiusDp: Float,
    val colorSlot: Int, // 0=primary, 1=secondary, 2=tertiary, 3=warning, 4=held
    val isDiamond: Boolean,
    val twinklePhase: Float,
)

private val SPLASH_PARTICLES = listOf(
    BurstParticle(angleRad = 0.25f, distanceFactor = 0.96f, radiusDp = 4.6f, colorSlot = 1, isDiamond = true, twinklePhase = 0.0f),
    BurstParticle(angleRad = 0.78f, distanceFactor = 1.18f, radiusDp = 3.2f, colorSlot = 3, isDiamond = false, twinklePhase = 0.8f),
    BurstParticle(angleRad = 1.32f, distanceFactor = 0.92f, radiusDp = 4.0f, colorSlot = 0, isDiamond = true, twinklePhase = 1.6f),
    BurstParticle(angleRad = 1.85f, distanceFactor = 1.24f, radiusDp = 3.5f, colorSlot = 4, isDiamond = false, twinklePhase = 2.4f),
    BurstParticle(angleRad = 2.38f, distanceFactor = 1.02f, radiusDp = 4.8f, colorSlot = 2, isDiamond = true, twinklePhase = 3.1f),
    BurstParticle(angleRad = 2.90f, distanceFactor = 1.16f, radiusDp = 3.0f, colorSlot = 1, isDiamond = false, twinklePhase = 3.9f),
    BurstParticle(angleRad = 3.45f, distanceFactor = 0.98f, radiusDp = 4.2f, colorSlot = 3, isDiamond = true, twinklePhase = 4.7f),
    BurstParticle(angleRad = 3.98f, distanceFactor = 1.22f, radiusDp = 3.4f, colorSlot = 0, isDiamond = false, twinklePhase = 5.4f),
    BurstParticle(angleRad = 4.52f, distanceFactor = 0.94f, radiusDp = 4.5f, colorSlot = 4, isDiamond = true, twinklePhase = 0.5f),
    BurstParticle(angleRad = 5.05f, distanceFactor = 1.14f, radiusDp = 3.1f, colorSlot = 2, isDiamond = false, twinklePhase = 1.3f),
    BurstParticle(angleRad = 5.58f, distanceFactor = 1.05f, radiusDp = 4.0f, colorSlot = 1, isDiamond = true, twinklePhase = 2.1f),
    BurstParticle(angleRad = 6.02f, distanceFactor = 1.26f, radiusDp = 2.8f, colorSlot = 3, isDiamond = false, twinklePhase = 2.9f),
)

/**
 * Rich, multi-stage animated Pixel M3 Expressive splash screen shown once per cold start.
 * Features a drifting aurora canvas, scalloped rotating halo, sonar ripples, 3D bell swing
 * with glossy specular sweep, particle burst, staggered letter reveal, orbiting micro-badges,
 * and a luminous phased progress bar. Tap anywhere to skip immediately.
 */
@Composable
fun FreshSplashOverlay(
    visible: Boolean,
    onFinished: () -> Unit,
    durationMs: Long = 2600L,
) {
    val wordmark = stringResource(R.string.splash_wordmark)
    val letterProgress = remember(wordmark) { List(wordmark.length) { Animatable(0f) } }

    val iconAlpha = remember { Animatable(0f) }
    val iconScale = remember { Animatable(0.45f) }
    val iconTilt = remember { Animatable(-16f) }
    val frameScale = remember { Animatable(0.55f) }
    val frameAlpha = remember { Animatable(0f) }
    val shimmerSweep = remember { Animatable(-0.5f) }
    val burstProgress = remember { Animatable(0f) }
    val badgeScale = remember { Animatable(0f) }
    val badgeSheen = remember { Animatable(-0.4f) }
    val taglineProgress = remember { Animatable(0f) }
    val chipsProgress = remember { Animatable(0f) }
    val orbitProgress = remember { Animatable(0f) }
    val progress = remember { Animatable(0f) }
    val skipHintAlpha = remember { Animatable(0f) }

    val infinite = rememberInfiniteTransition(label = "splash_ambient")
    val ambientAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ambient_angle",
    )
    val auroraDrift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7_500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "aurora_drift",
    )
    val pulsePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sonar_pulse",
    )
    val floatBob by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "icon_bob",
    )

    val phaseIndex by remember {
        derivedStateOf {
            when {
                progress.value < 0.36f -> 0
                progress.value < 0.78f -> 1
                else -> 2
            }
        }
    }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect

        // Smooth bottom progress sweep across entire splash duration
        launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMs.toInt(), easing = FastOutSlowInEasing),
            )
        }

        // Stage 1: Scalloped halo & 3D emblem pop-in with bell swing physics
        launch { frameAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing)) }
        launch {
            frameScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
            )
        }
        launch { iconAlpha.animateTo(1f, tween(260, easing = FastOutSlowInEasing)) }
        launch {
            iconScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
        launch {
            iconTilt.animateTo(11f, tween(180, easing = FastOutSlowInEasing))
            iconTilt.animateTo(-7f, tween(160, easing = FastOutSlowInEasing))
            iconTilt.animateTo(4f, tween(140, easing = FastOutSlowInEasing))
            iconTilt.animateTo(-1.5f, tween(120, easing = FastOutSlowInEasing))
            iconTilt.animateTo(0f, tween(140, easing = FastOutSlowInEasing))
        }

        // Stage 1b: Sparkle burst, subtle chime & orbiting micro-badges
        launch {
            delay(180L)
            NotiCapSoundPlayer.play(UiSound.AI_SPARK)
            launch { burstProgress.animateTo(1f, tween(1_150, easing = FastOutSlowInEasing)) }
            launch { orbitProgress.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) }
        }

        // Stage 1c: Glossy specular sheen sweep across 3D emblem
        launch {
            delay(460L)
            shimmerSweep.animateTo(1.6f, tween(780, easing = FastOutSlowInEasing))
        }

        // Stage 2: Per-letter spring wordmark reveal
        launch {
            delay(360L)
            letterProgress.forEachIndexed { index, anim ->
                launch {
                    delay(index * 42L)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                }
            }
        }

        // Stage 2b: Pop-in NEXT pill badge + sheen sweep
        launch {
            delay(740L)
            badgeScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
            badgeSheen.animateTo(1.6f, tween(680, easing = FastOutSlowInEasing))
        }

        // Stage 3: Tagline & micro-feature chips cascade
        launch {
            delay(860L)
            taglineProgress.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        }
        launch {
            delay(1_040L)
            chipsProgress.animateTo(1f, tween(460, easing = FastOutSlowInEasing))
        }
        launch {
            delay(1_100L)
            skipHintAlpha.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        }

        delay(durationMs)
        onFinished()
    }

    val isDark = LocalIsDarkTheme.current
    val semantic = LocalSemanticColors.current
    val background = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surfaceLowest = MaterialTheme.colorScheme.surfaceContainerLowest
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val outline = MaterialTheme.colorScheme.outlineVariant
    val onBackground = MaterialTheme.colorScheme.onBackground
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    val density = LocalDensity.current
    val phaseText = when (phaseIndex) {
        0 -> stringResource(R.string.splash_phase_init)
        1 -> stringResource(R.string.splash_phase_sync)
        else -> stringResource(R.string.splash_phase_ready)
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(360, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 1.07f, animationSpec = tween(380, easing = FastOutSlowInEasing)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("splash_screen")
                .background(background)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onFinished,
                ),
        ) {
            // Layer 0: Full-bleed drifting aurora mesh & subtle constellation ring
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val minDim = size.minDimension
                val meshAlpha = if (isDark) 0.28f else 0.24f

                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = meshAlpha), Color.Transparent),
                        center = Offset(
                            x = w * (0.50f + 0.14f * cos(auroraDrift)),
                            y = h * (0.37f + 0.05f * sin(auroraDrift)),
                        ),
                        radius = minDim * 0.78f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(secondary.copy(alpha = meshAlpha * 0.78f), Color.Transparent),
                        center = Offset(
                            x = w * (0.76f - 0.12f * sin(auroraDrift)),
                            y = h * (0.29f + 0.08f * cos(auroraDrift * 1.2f)),
                        ),
                        radius = minDim * 0.54f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(semantic.held.copy(alpha = meshAlpha * 0.45f), Color.Transparent),
                        center = Offset(
                            x = w * (0.22f + 0.10f * sin(auroraDrift * 0.9f)),
                            y = h * (0.64f - 0.06f * cos(auroraDrift)),
                        ),
                        radius = minDim * 0.52f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(semantic.warning.copy(alpha = meshAlpha * 0.36f), Color.Transparent),
                        center = Offset(
                            x = w * (0.74f + 0.08f * cos(auroraDrift)),
                            y = h * (0.70f - 0.05f * sin(auroraDrift)),
                        ),
                        radius = minDim * 0.42f,
                    ),
                )

                // Soft rotating fine dot ring behind hero area
                val haloCenter = Offset(w * 0.5f, h * 0.40f)
                val dotCount = 24
                val ringRadius = minDim * 0.40f
                rotate(degrees = -ambientAngle * 0.45f, pivot = haloCenter) {
                    for (i in 0 until dotCount) {
                        val theta = (i * 2.0 * PI / dotCount).toFloat()
                        val pt = Offset(
                            x = haloCenter.x + cos(theta) * ringRadius,
                            y = haloCenter.y + sin(theta) * ringRadius,
                        )
                        val dotColor = if (i % 3 == 0) primary else if (i % 3 == 1) secondary else tertiary
                        val dotAlpha = (0.12f + 0.12f * sin(theta * 2f + auroraDrift)) * frameAlpha.value
                        drawCircle(
                            color = dotColor.copy(alpha = dotAlpha.coerceIn(0f, 0.32f)),
                            radius = if (i % 4 == 0) 3.2.dp.toPx() else 2.dp.toPx(),
                            center = pt,
                        )
                    }
                }
            }

            // Main centered hero showcase inside safe system insets
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Hero Emblem Stage
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(236.dp),
                    ) {
                        // Expanding sonar ripples + scalloped rotating Pixel cookie halo + burst particles
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val baseRadius = size.minDimension * 0.33f

                            // 3 staggered expanding sonar/shield ripples
                            for (i in 0 until 3) {
                                val t = (pulsePhase + i / 3f) % 1f
                                val r = baseRadius + t * size.minDimension * 0.25f
                                val rippleAlpha = ((1f - t) * (1f - t) * 0.42f * frameAlpha.value)
                                val rippleColor = when (i) {
                                    0 -> primary
                                    1 -> tertiary
                                    else -> secondary
                                }
                                drawCircle(
                                    color = rippleColor.copy(alpha = rippleAlpha),
                                    radius = r,
                                    center = center,
                                    style = Stroke(width = (1.5f + (1f - t) * 1.5f).dp.toPx()),
                                )
                            }

                            // Rotating M3 Expressive scalloped 10-lobe halo frame
                            val haloScale = frameScale.value * (0.98f + 0.025f * sin(auroraDrift * 2f))
                            val outerR = size.minDimension * 0.36f * haloScale
                            val scallopPath = buildScallopPath(
                                center = center,
                                radius = outerR,
                                lobes = 10,
                                depthFraction = 0.085f,
                            )
                            rotate(degrees = ambientAngle, pivot = center) {
                                drawPath(
                                    path = scallopPath,
                                    brush = Brush.sweepGradient(
                                        colors = listOf(
                                            primary.copy(alpha = 0.30f * frameAlpha.value),
                                            secondary.copy(alpha = 0.26f * frameAlpha.value),
                                            semantic.warning.copy(alpha = 0.22f * frameAlpha.value),
                                            semantic.held.copy(alpha = 0.22f * frameAlpha.value),
                                            primary.copy(alpha = 0.30f * frameAlpha.value),
                                        ),
                                        center = center,
                                    ),
                                )
                                drawPath(
                                    path = scallopPath,
                                    brush = Brush.sweepGradient(
                                        colors = listOf(
                                            primary.copy(alpha = 0.85f * frameAlpha.value),
                                            tertiary.copy(alpha = 0.65f * frameAlpha.value),
                                            secondary.copy(alpha = 0.82f * frameAlpha.value),
                                            semantic.warning.copy(alpha = 0.65f * frameAlpha.value),
                                            primary.copy(alpha = 0.85f * frameAlpha.value),
                                        ),
                                        center = center,
                                    ),
                                    style = Stroke(width = 2.dp.toPx()),
                                )
                            }

                            // Geometric burst sparkles radiating from icon center
                            val bp = burstProgress.value
                            if (bp > 0.01f) {
                                val fade = if (bp < 0.25f) bp / 0.25f else 1f - (bp - 0.25f) * 0.55f
                                SPLASH_PARTICLES.forEach { p ->
                                    val dist = baseRadius * (0.95f + bp * 0.92f * p.distanceFactor)
                                    val driftAngle = p.angleRad + bp * 0.22f
                                    val pos = Offset(
                                        x = center.x + cos(driftAngle) * dist,
                                        y = center.y + sin(driftAngle) * dist - bp * 8.dp.toPx(),
                                    )
                                    val twinkle = 0.6f + 0.4f * sin(auroraDrift * 3f + p.twinklePhase)
                                    val alpha = (fade * twinkle).coerceIn(0f, 0.95f)
                                    val color = when (p.colorSlot) {
                                        0 -> primary
                                        1 -> secondary
                                        2 -> tertiary
                                        3 -> semantic.warning
                                        else -> semantic.held
                                    }.copy(alpha = alpha)
                                    val rPx = p.radiusDp.dp.toPx() * (0.65f + 0.35f * twinkle)
                                    if (p.isDiamond) {
                                        drawSparkDiamond(pos, rPx * 1.45f, color)
                                    } else {
                                        drawCircle(color = color, radius = rPx, center = pos)
                                    }
                                }
                            }
                        }

                        // Orbiting frosted micro-satellites (quiet shield & spark)
                        val orbitAngleRad = Math.toRadians(ambientAngle * 1.35).toFloat()
                        val orbitRx = with(density) { 88.dp.toPx() }
                        val orbitRy = with(density) { 64.dp.toPx() }
                        OrbitSatelliteBadge(
                            icon = Icons.Rounded.Shield,
                            tint = secondary,
                            bg = surfaceLowest.copy(alpha = if (isDark) 0.90f else 0.96f),
                            borderColor = secondary.copy(alpha = 0.55f),
                            size = 34.dp,
                            modifier = Modifier.graphicsLayer {
                                val enter = orbitProgress.value
                                translationX = cos(orbitAngleRad) * orbitRx * enter
                                translationY = sin(orbitAngleRad) * orbitRy * enter
                                scaleX = enter
                                scaleY = enter
                                alpha = enter
                            },
                        )
                        OrbitSatelliteBadge(
                            icon = Icons.Rounded.AutoAwesome,
                            tint = semantic.warning,
                            bg = surfaceLowest.copy(alpha = if (isDark) 0.90f else 0.96f),
                            borderColor = semantic.warning.copy(alpha = 0.55f),
                            size = 30.dp,
                            modifier = Modifier.graphicsLayer {
                                val enter = orbitProgress.value
                                val opp = orbitAngleRad + PI.toFloat()
                                translationX = cos(opp) * orbitRx * 0.92f * enter
                                translationY = sin(opp) * orbitRy * 0.92f * enter
                                scaleX = enter
                                scaleY = enter
                                alpha = enter
                            },
                        )

                        // Floating 3D Bell Emblem with clean full-bleed crop & glossy specular sheen
                        val emblemShape = RoundedCornerShape(36.dp)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(126.dp)
                                .graphicsLayer {
                                    scaleX = iconScale.value
                                    scaleY = iconScale.value
                                    alpha = iconAlpha.value
                                    rotationZ = iconTilt.value
                                    translationY = floatBob.dp.toPx() * iconAlpha.value
                                    shadowElevation = 22.dp.toPx()
                                    shape = emblemShape
                                    clip = true
                                    ambientShadowColor = primary
                                    spotShadowColor = primary
                                }
                                .clip(emblemShape)
                                .border(
                                    width = 2.dp,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = if (isDark) 0.65f else 0.92f),
                                            primary.copy(alpha = 0.45f),
                                            secondary.copy(alpha = 0.45f),
                                        ),
                                    ),
                                    shape = emblemShape,
                                ),
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_noticap_next_3d_fg),
                                contentDescription = stringResource(R.string.splash_icon_cd),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )

                            // Diagonal glossy specular highlight sweep
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sweep = shimmerSweep.value
                                if (sweep in -0.45f..1.55f) {
                                    val bandCenter = size.width * sweep
                                    val bandWidth = size.width * 0.36f
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.White.copy(alpha = 0.48f),
                                                Color.Transparent,
                                            ),
                                            start = Offset(bandCenter - bandWidth, 0f),
                                            end = Offset(bandCenter + bandWidth, size.height),
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Per-letter spring-revealed wordmark + NEXT pill with highlight sheen
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            wordmark.forEachIndexed { index, ch ->
                                val lp = letterProgress[index].value
                                Text(
                                    text = ch.toString(),
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.8).sp,
                                    ),
                                    color = onBackground,
                                    modifier = Modifier.graphicsLayer {
                                        alpha = lp.coerceIn(0f, 1f)
                                        translationY = (1f - lp) * 20.dp.toPx()
                                        scaleX = 0.72f + 0.28f * lp
                                        scaleY = 0.72f + 0.28f * lp
                                    },
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = badgeScale.value
                                    scaleY = badgeScale.value
                                    alpha = badgeScale.value.coerceIn(0f, 1f)
                                    rotationZ = (1f - badgeScale.value) * -12f
                                }
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = listOf(primary, tertiary),
                                    ),
                                )
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(10.dp),
                                ),
                        ) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val sweep = badgeSheen.value
                                if (sweep in -0.35f..1.55f) {
                                    val cx = size.width * sweep
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.White.copy(alpha = 0.55f),
                                                Color.Transparent,
                                            ),
                                            start = Offset(cx - 18.dp.toPx(), 0f),
                                            end = Offset(cx + 18.dp.toPx(), size.height),
                                        ),
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.splash_badge_next),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.4.sp,
                                ),
                                color = onPrimary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = stringResource(R.string.splash_tagline),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Medium,
                        ),
                        color = onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer {
                            val tp = taglineProgress.value
                            alpha = tp
                            translationY = (1f - tp) * 12.dp.toPx()
                        },
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // Cascading feature micro-chips
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SplashMicroChip(
                            icon = Icons.Rounded.NotificationsPaused,
                            label = stringResource(R.string.splash_chip_shield),
                            accent = primary,
                            surfaceColor = primaryContainer.copy(alpha = if (isDark) 0.55f else 0.85f),
                            outlineColor = primary.copy(alpha = 0.35f),
                            progress = ((chipsProgress.value - 0.00f) / 0.55f).coerceIn(0f, 1f),
                        )
                        SplashMicroChip(
                            icon = Icons.Rounded.Bolt,
                            label = stringResource(R.string.splash_chip_telemetry),
                            accent = secondary,
                            surfaceColor = semantic.allowedContainer.copy(alpha = if (isDark) 0.55f else 0.85f),
                            outlineColor = secondary.copy(alpha = 0.35f),
                            progress = ((chipsProgress.value - 0.22f) / 0.55f).coerceIn(0f, 1f),
                        )
                        SplashMicroChip(
                            icon = Icons.Rounded.AutoAwesome,
                            label = stringResource(R.string.splash_chip_ai),
                            accent = semantic.warning,
                            surfaceColor = semantic.warningContainer.copy(alpha = if (isDark) 0.55f else 0.85f),
                            outlineColor = semantic.warning.copy(alpha = 0.38f),
                            progress = ((chipsProgress.value - 0.44f) / 0.56f).coerceIn(0f, 1f),
                        )
                    }
                }

                // Bottom phased progress bar, version badge & subtle skip hint
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 32.dp)
                        .padding(bottom = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AnimatedContent(
                        targetState = phaseText,
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInVertically { it / 2 }) togetherWith
                                (fadeOut(tween(180)) + slideOutVertically { -it / 2 })
                        },
                        label = "splash_phase_text",
                    ) { label ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.3.sp,
                            ),
                            color = onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Luminous rounded progress capsule with glowing spark head
                    Canvas(
                        modifier = Modifier
                            .width(196.dp)
                            .height(12.dp),
                    ) {
                        val trackHeight = 5.dp.toPx()
                        val yTop = (size.height - trackHeight) / 2f
                        val p = progress.value.coerceIn(0f, 1f)

                        drawRoundRect(
                            color = outline.copy(alpha = if (isDark) 0.55f else 0.72f),
                            topLeft = Offset(0f, yTop),
                            size = Size(size.width, trackHeight),
                            cornerRadius = CornerRadius(trackHeight / 2f),
                        )

                        val fillWidth = (size.width * p).coerceAtLeast(trackHeight)
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(primary, tertiary, secondary),
                            ),
                            topLeft = Offset(0f, yTop),
                            size = Size(fillWidth, trackHeight),
                            cornerRadius = CornerRadius(trackHeight / 2f),
                        )

                        val headCenter = Offset(fillWidth.coerceAtMost(size.width - 2.dp.toPx()), size.height / 2f)
                        drawCircle(
                            color = secondary.copy(alpha = 0.38f),
                            radius = 6.dp.toPx(),
                            center = headCenter,
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 2.6.dp.toPx(),
                            center = headCenter,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(surfaceHigh.copy(alpha = if (isDark) 0.65f else 0.85f))
                                .border(1.dp, outline.copy(alpha = 0.5f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                ),
                                color = onSurfaceVariant,
                            )
                        }

                        Text(
                            text = stringResource(R.string.splash_skip_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = onSurfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier.graphicsLayer { alpha = skipHintAlpha.value },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrbitSatelliteBadge(
    icon: ImageVector,
    tint: Color,
    bg: Color,
    borderColor: Color,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .border(1.2.dp, borderColor, CircleShape),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.54f),
        )
    }
}

@Composable
private fun SplashMicroChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    surfaceColor: Color,
    outlineColor: Color,
    progress: Float,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .graphicsLayer {
                alpha = progress
                translationY = (1f - progress) * 14.dp.toPx()
                scaleX = 0.84f + 0.16f * progress
                scaleY = 0.84f + 0.16f * progress
            }
            .clip(RoundedCornerShape(50))
            .background(surfaceColor)
            .border(1.dp, outlineColor, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun buildScallopPath(
    center: Offset,
    radius: Float,
    lobes: Int,
    depthFraction: Float,
): Path {
    val path = Path()
    val steps = 160
    for (i in 0..steps) {
        val t = (i.toFloat() / steps) * (2f * PI).toFloat()
        val r = radius * (1f + depthFraction * cos(t * lobes))
        val x = center.x + r * cos(t)
        val y = center.y + r * sin(t)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun DrawScope.drawSparkDiamond(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val inner = radius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}
