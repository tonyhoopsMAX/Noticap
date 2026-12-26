package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// ---------------------------------------------------------------------------
// 1. ORBIT GATE — Precision Pulse-Timing Arcade
// ---------------------------------------------------------------------------

private enum class OrbitPhase { READY, PLAYING, ENDED }

private fun angularDistanceDeg(a: Float, b: Float): Float {
    val diff = abs((a - b) % 360f)
    return min(diff, 360f - diff)
}

@Composable
fun OrbitGateGame(
    onScoreComplete: (coinsEarned: Int) -> Unit,
    onSyncHit: () -> Unit,
) {
    var phase by remember { mutableStateOf(OrbitPhase.READY) }
    var orbAngleDeg by remember { mutableFloatStateOf(270f) }
    var targetCenterDeg by remember { mutableFloatStateOf(90f) }
    var direction by remember { mutableFloatStateOf(1f) }
    var streak by remember { mutableIntStateOf(0) }
    var bestStreak by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var lastHitLabel by remember { mutableStateOf("Tap when the orb enters the gate") }
    var lastCoinsEarned by remember { mutableIntStateOf(0) }
    var pulseStrength by remember { mutableFloatStateOf(0f) }

    val gateHalfSweepDeg = max(16f, 34f - streak * 1.4f)
    val sweetSpotHalfSweepDeg = gateHalfSweepDeg * 0.36f
    val angularSpeedDegPerSec = min(335f, 155f + streak * 14f)

    LaunchedEffect(phase) {
        if (phase != OrbitPhase.PLAYING) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (phase == OrbitPhase.PLAYING) {
            val now = withFrameNanos { it }
            val dtSec = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = now
            orbAngleDeg = ((orbAngleDeg + direction * angularSpeedDegPerSec * dtSec) % 360f + 360f) % 360f
            if (pulseStrength > 0f) {
                pulseStrength = (pulseStrength - dtSec * 3.2f).coerceAtLeast(0f)
            }
        }
    }

    fun startRun() {
        streak = 0
        score = 0
        lastCoinsEarned = 0
        direction = 1f
        orbAngleDeg = 270f
        targetCenterDeg = (45 + Random.nextInt(270)).toFloat()
        pulseStrength = 0f
        lastHitLabel = "Tap anywhere on the ring inside the gate!"
        phase = OrbitPhase.PLAYING
    }

    fun handleSyncTap() {
        if (phase != OrbitPhase.PLAYING) {
            startRun()
            return
        }
        val dist = angularDistanceDeg(orbAngleDeg, targetCenterDeg)
        if (dist <= gateHalfSweepDeg) {
            val isPerfect = dist <= sweetSpotHalfSweepDeg
            streak += 1
            bestStreak = max(bestStreak, streak)
            val multiplier = 1 + (streak / 4)
            val pts = (if (isPerfect) 10 else 6) * multiplier
            score += pts
            pulseStrength = 1f
            lastHitLabel = if (isPerfect) {
                "PERFECT +$pts · x$multiplier"
            } else {
                "SYNC +$pts"
            }
            direction = -direction
            // Jump target to opposite hemisphere so there is always reaction room
            val shift = 110f + Random.nextFloat() * 140f
            targetCenterDeg = (targetCenterDeg + shift) % 360f
            onSyncHit()
        } else {
            val earned = if (score > 0) (score / 4).coerceIn(2, 28) else 0
            lastCoinsEarned = earned
            lastHitLabel = if (earned > 0) {
                "Missed gate · +$earned Calm Coins!"
            } else {
                "Missed the gate — try again!"
            }
            phase = OrbitPhase.ENDED
            if (earned > 0) {
                onScoreComplete(earned)
            }
        }
    }

    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val surfaceLow = MaterialTheme.colorScheme.surfaceContainerLow
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Live HUD chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = "Score $score · Streak x$streak",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            Text(
                text = "Best streak: $bestStreak",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Interactive Radar Arena
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = surfaceLow,
            modifier = Modifier
                .fillMaxWidth()
                .height(228.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = ::handleSyncTap,
                )
                .testTag("arcade_orbit_arena"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val trackRadius = size.minDimension * 0.36f

                    // Pulse burst ring on hit
                    if (pulseStrength > 0.01f) {
                        drawCircle(
                            color = tertiary.copy(alpha = pulseStrength * 0.35f),
                            radius = trackRadius + (1f - pulseStrength) * 26.dp.toPx(),
                            center = center,
                            style = Stroke(width = 4.dp.toPx()),
                        )
                    }

                    // Base orbital track
                    drawCircle(
                        color = surfaceHigh,
                        radius = trackRadius,
                        center = center,
                        style = Stroke(width = 16.dp.toPx()),
                    )

                    // Outer harmonic gate arc
                    drawArc(
                        color = primary.copy(alpha = 0.42f),
                        startAngle = targetCenterDeg - gateHalfSweepDeg,
                        sweepAngle = gateHalfSweepDeg * 2f,
                        useCenter = false,
                        topLeft = Offset(center.x - trackRadius, center.y - trackRadius),
                        size = Size(trackRadius * 2f, trackRadius * 2f),
                        style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round),
                    )

                    // Inner sweet-spot gold arc
                    drawArc(
                        color = tertiary,
                        startAngle = targetCenterDeg - sweetSpotHalfSweepDeg,
                        sweepAngle = sweetSpotHalfSweepDeg * 2f,
                        useCenter = false,
                        topLeft = Offset(center.x - trackRadius, center.y - trackRadius),
                        size = Size(trackRadius * 2f, trackRadius * 2f),
                        style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round),
                    )

                    // Orbiting Focus Orb
                    val rad = Math.toRadians(orbAngleDeg.toDouble())
                    val orbCenter = Offset(
                        x = center.x + trackRadius * cos(rad).toFloat(),
                        y = center.y + trackRadius * sin(rad).toFloat(),
                    )
                    drawCircle(
                        color = primary.copy(alpha = 0.25f),
                        radius = 16.dp.toPx(),
                        center = orbCenter,
                    )
                    drawCircle(
                        color = if (phase == OrbitPhase.ENDED) outlineVariant else primary,
                        radius = 10.dp.toPx(),
                        center = orbCenter,
                    )
                }

                // Center readout
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 36.dp),
                ) {
                    Icon(
                        imageVector = when (phase) {
                            OrbitPhase.ENDED -> Icons.Rounded.EmojiEvents
                            OrbitPhase.PLAYING -> Icons.Rounded.Bolt
                            OrbitPhase.READY -> Icons.Rounded.TouchApp
                        },
                        contentDescription = null,
                        tint = if (phase == OrbitPhase.ENDED) tertiary else primary,
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when (phase) {
                            OrbitPhase.READY -> "Orbit Gate"
                            OrbitPhase.PLAYING -> if (streak > 0) "x$streak" else "SYNC"
                            OrbitPhase.ENDED -> if (lastCoinsEarned > 0) "+$lastCoinsEarned Coins" else "Run Ended"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        Text(
            text = lastHitLabel,
            style = MaterialTheme.typography.bodySmall,
            color = if (phase == OrbitPhase.ENDED && lastCoinsEarned > 0) primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )

        Button(
            onClick = ::handleSyncTap,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("arcade_orbit_action"),
        ) {
            Text(
                text = when (phase) {
                    OrbitPhase.READY -> "Start Orbit Gate"
                    OrbitPhase.PLAYING -> "Tap Sync!"
                    OrbitPhase.ENDED -> "Instant Retry"
                },
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 2. BLINK PATH — Spatial Memory Sequence Puzzle
// ---------------------------------------------------------------------------

private enum class BlinkPhase { READY, SHOWING, INPUT, WAVE_CLEAR, GAME_OVER }

private fun buildConnectedPath(length: Int): List<Int> {
    val chosen = mutableListOf<Int>()
    var current = Random.nextInt(9)
    chosen.add(current)
    while (chosen.size < length) {
        val row = current / 3
        val col = current % 3
        val neighbors = (0..8).filter { candidate ->
            candidate !in chosen &&
                abs(candidate / 3 - row) <= 1 &&
                abs(candidate % 3 - col) <= 1
        }
        current = if (neighbors.isNotEmpty()) {
            neighbors.random()
        } else {
            (0..8).filter { it !in chosen }.random()
        }
        chosen.add(current)
    }
    return chosen
}

@Composable
fun BlinkPathGame(
    onWaveWin: (coinsEarned: Int) -> Unit,
    onStepTap: () -> Unit,
) {
    var phase by remember { mutableStateOf(BlinkPhase.READY) }
    var wave by remember { mutableIntStateOf(1) }
    var sequence by remember { mutableStateOf(listOf<Int>()) }
    var highlightedCell by remember { mutableStateOf<Int?>(null) }
    var highlightedStep by remember { mutableIntStateOf(0) }
    var inputIndex by remember { mutableIntStateOf(0) }
    var wrongCell by remember { mutableStateOf<Int?>(null) }
    var sessionCoins by remember { mutableIntStateOf(0) }
    var timeRemainingMs by remember { mutableLongStateOf(9000L) }
    val maxTimeMs = 9000L

    LaunchedEffect(phase, wave) {
        when (phase) {
            BlinkPhase.SHOWING -> {
                wrongCell = null
                inputIndex = 0
                delay(280L)
                val stepDuration = max(270L, 460L - wave * 28L)
                sequence.forEachIndexed { idx, cellIdx ->
                    highlightedCell = cellIdx
                    highlightedStep = idx + 1
                    delay(stepDuration)
                    highlightedCell = null
                    delay(120L)
                }
                timeRemainingMs = maxTimeMs
                phase = BlinkPhase.INPUT
            }

            BlinkPhase.INPUT -> {
                while (phase == BlinkPhase.INPUT && timeRemainingMs > 0L) {
                    delay(50L)
                    timeRemainingMs = (timeRemainingMs - 50L).coerceAtLeast(0L)
                }
                if (phase == BlinkPhase.INPUT && timeRemainingMs <= 0L) {
                    phase = BlinkPhase.GAME_OVER
                }
            }

            BlinkPhase.WAVE_CLEAR -> {
                delay(850L)
                wave += 1
                val nextLen = (wave + 2).coerceAtMost(7)
                sequence = buildConnectedPath(nextLen)
                phase = BlinkPhase.SHOWING
            }

            else -> Unit
        }
    }

    fun startNewRun() {
        wave = 1
        sessionCoins = 0
        wrongCell = null
        sequence = buildConnectedPath(3)
        phase = BlinkPhase.SHOWING
    }

    fun handleTileTap(cellIdx: Int) {
        if (phase != BlinkPhase.INPUT) return
        if (sequence[inputIndex] == cellIdx) {
            inputIndex += 1
            onStepTap()
            if (inputIndex >= sequence.size) {
                val reward = 4 + wave * 2
                sessionCoins += reward
                onWaveWin(reward)
                phase = BlinkPhase.WAVE_CLEAR
            }
        } else {
            wrongCell = cellIdx
            phase = BlinkPhase.GAME_OVER
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = when (phase) {
                    BlinkPhase.READY -> "Memorize the glowing node sequence"
                    BlinkPhase.SHOWING -> "Watch Wave $wave (${sequence.size} steps)…"
                    BlinkPhase.INPUT -> "Trace path: $inputIndex / ${sequence.size}"
                    BlinkPhase.WAVE_CLEAR -> "Wave $wave cleared! +${4 + wave * 2}★"
                    BlinkPhase.GAME_OVER -> "Earned +$sessionCoins★ across ${wave - 1} waves"
                },
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (phase == BlinkPhase.WAVE_CLEAR) FontWeight.SemiBold else FontWeight.Normal,
                color = when (phase) {
                    BlinkPhase.WAVE_CLEAR -> MaterialTheme.colorScheme.primary
                    BlinkPhase.GAME_OVER -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
            ) {
                Text(
                    text = "Wave $wave",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        LinearProgressIndicator(
            progress = {
                when (phase) {
                    BlinkPhase.INPUT -> (timeRemainingMs.toFloat() / maxTimeMs.toFloat()).coerceIn(0f, 1f)
                    BlinkPhase.WAVE_CLEAR -> 1f
                    else -> 0f
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
        )

        // 3x3 Spatial Grid
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (row in 0 until 3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    for (col in 0 until 3) {
                        val idx = row * 3 + col
                        val stepOrder = sequence.indexOf(idx)
                        val isTraced = phase in listOf(BlinkPhase.INPUT, BlinkPhase.WAVE_CLEAR) &&
                            stepOrder != -1 && stepOrder < inputIndex
                        val isLit = highlightedCell == idx
                        val isWrong = wrongCell == idx

                        val tileColor by animateColorAsState(
                            targetValue = when {
                                isWrong -> MaterialTheme.colorScheme.errorContainer
                                isLit -> MaterialTheme.colorScheme.primary
                                isTraced -> MaterialTheme.colorScheme.primaryContainer
                                phase == BlinkPhase.WAVE_CLEAR -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            label = "blink_tile_color",
                        )

                        val tileScale by animateFloatAsState(
                            targetValue = if (isLit) 1.06f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "blink_tile_scale",
                        )

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = tileColor,
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .scale(tileScale)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(enabled = phase == BlinkPhase.INPUT && !isTraced) {
                                    handleTileTap(idx)
                                }
                                .testTag("arcade_blink_cell_$idx"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                when {
                                    isWrong -> Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Wrong node",
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                    isLit -> Text(
                                        text = "$highlightedStep",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                    isTraced -> Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Traced node",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    else -> Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.outlineVariant),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = ::startNewRun,
            enabled = phase == BlinkPhase.READY || phase == BlinkPhase.GAME_OVER,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("arcade_blink_start"),
        ) {
            Text(
                text = when (phase) {
                    BlinkPhase.READY -> "Start Blink Path"
                    BlinkPhase.SHOWING -> "Watch sequence…"
                    BlinkPhase.INPUT -> "Tracing Wave $wave…"
                    BlinkPhase.WAVE_CLEAR -> "Advancing…"
                    BlinkPhase.GAME_OVER -> "Play Again"
                },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 3. HUE FLOW — Zero-Timer Gradient Spectrum Zen Puzzle
// ---------------------------------------------------------------------------

private data class HuePalette(
    val name: String,
    val topLeft: Color,
    val topRight: Color,
    val bottomLeft: Color,
    val bottomRight: Color,
)

private val calmHuePalettes = listOf(
    HuePalette(
        name = "Dawn Horizon",
        topLeft = Color(0xFFE07A5F),
        topRight = Color(0xFFF2CC8F),
        bottomLeft = Color(0xFF3D405B),
        bottomRight = Color(0xFF81B29A),
    ),
    HuePalette(
        name = "Lagoon Mist",
        topLeft = Color(0xFF264653),
        topRight = Color(0xFF2A9D8F),
        bottomLeft = Color(0xFFE76F51),
        bottomRight = Color(0xFFE9C46A),
    ),
    HuePalette(
        name = "Twilight Berry",
        topLeft = Color(0xFF5E548E),
        topRight = Color(0xFFE0B1CB),
        bottomLeft = Color(0xFF231942),
        bottomRight = Color(0xFF9F86C0),
    ),
)

private val lockedCornerIndices = setOf(0, 3, 12, 15)

private fun buildTargetGradient(palette: HuePalette): List<Color> = List(16) { idx ->
    val r = idx / 4
    val c = idx % 4
    val top = lerp(palette.topLeft, palette.topRight, c / 3f)
    val bottom = lerp(palette.bottomLeft, palette.bottomRight, c / 3f)
    lerp(top, bottom, r / 3f)
}

private fun buildScrambledTileMapping(): List<Int> {
    val movable = (0 until 16).filter { it !in lockedCornerIndices }
    var shuffled = movable.shuffled()
    var attempts = 0
    while (shuffled.zip(movable).count { (a, b) -> a == b } > 3 && attempts < 10) {
        shuffled = movable.shuffled()
        attempts++
    }
    var mIdx = 0
    return List(16) { idx ->
        if (idx in lockedCornerIndices) idx else shuffled[mIdx++]
    }
}

@Composable
fun HueFlowGame(
    onWin: (coinsEarned: Int) -> Unit,
    onGoodSwap: () -> Unit,
) {
    var paletteIndex by remember { mutableIntStateOf(0) }
    val palette = calmHuePalettes[paletteIndex % calmHuePalettes.size]
    val targetColors = remember(paletteIndex) { buildTargetGradient(palette) }
    val tileAssignments = remember {
        mutableStateListOf<Int>().apply { addAll(buildScrambledTileMapping()) }
    }
    var selectedSlot by remember { mutableStateOf<Int?>(null) }
    var swaps by remember { mutableIntStateOf(0) }
    var rewardClaimed by remember { mutableStateOf(false) }

    val alignedMovableCount = (0 until 16).count { slot ->
        slot !in lockedCornerIndices && tileAssignments[slot] == slot
    }
    val solved = alignedMovableCount == 12

    LaunchedEffect(solved) {
        if (solved && !rewardClaimed) {
            rewardClaimed = true
            onWin(20)
        }
    }

    fun resetSpectrum(advancePalette: Boolean) {
        if (advancePalette) {
            paletteIndex = (paletteIndex + 1) % calmHuePalettes.size
        }
        tileAssignments.clear()
        tileAssignments.addAll(buildScrambledTileMapping())
        selectedSlot = null
        swaps = 0
        rewardClaimed = false
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = if (solved) Icons.Rounded.AutoAwesome else Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (solved) {
                        "Spectrum restored! +20★"
                    } else {
                        "${palette.name} · Tap two tiles to swap"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (solved) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (solved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = "$alignedMovableCount/12 · $swaps",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        // 4x4 Interactive Hue Matrix
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (row in 0 until 4) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (col in 0 until 4) {
                        val slot = row * 4 + col
                        val isAnchor = slot in lockedCornerIndices
                        val isSelected = selectedSlot == slot
                        val colorIdx = tileAssignments[slot]
                        val tileColor = targetColors[colorIdx]
                        val scale by animateFloatAsState(
                            targetValue = if (isSelected) 0.90f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "hue_tile_scale",
                        )

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .scale(scale)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tileColor)
                                .clickable(enabled = !isAnchor && !solved) {
                                    val first = selectedSlot
                                    if (first == null) {
                                        selectedSlot = slot
                                    } else if (first == slot) {
                                        selectedSlot = null
                                    } else {
                                        val tmp = tileAssignments[first]
                                        tileAssignments[first] = tileAssignments[slot]
                                        tileAssignments[slot] = tmp
                                        selectedSlot = null
                                        swaps += 1
                                        onGoodSwap()
                                    }
                                }
                                .testTag("arcade_hue_slot_$slot"),
                        ) {
                            when {
                                isAnchor -> Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.85f)),
                                )
                                isSelected -> Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.92f)),
                                )
                            }
                        }
                    }
                }
            }
        }

        FilledTonalButton(
            onClick = { resetSpectrum(advancePalette = true) },
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("arcade_hue_reset"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (solved) "Next Spectrum (+20★)" else "New Spectrum")
        }
    }
}
