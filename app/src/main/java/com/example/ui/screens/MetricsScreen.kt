package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DailyStat
import com.example.data.HardwareTelemetrySnapshot
import com.example.data.NotiCapUiState
import com.example.data.RewardedAdReward
import com.example.data.TelemetryPollInterval
import com.example.data.ThermalLevel
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.TelemetryMonoFamily
import java.util.Locale
import kotlin.math.abs

@Composable
fun MetricsScreen(
    state: NotiCapUiState,
    onRefreshNow: () -> Unit,
    onChangePollInterval: (TelemetryPollInterval) -> Unit,
    onOpenPlans: () -> Unit,
    onWatchAdForMetricsPeek: () -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
) {
    var sectionIndex by rememberSaveable { mutableIntStateOf(0) }
    val semantic = LocalSemanticColors.current
    val hw = state.hardwareTelemetry
    val entitlement = state.entitlement
    val deepUnlocked = entitlement.canViewDeepMetrics
    val trendsUnlocked = entitlement.canViewAnalyticsTrends

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("metrics_screen_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "metrics_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Metrics",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (sectionIndex == 0) {
                            "Live hardware · pauses off-screen"
                        } else {
                            "7-day capping & engine precision"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onRefreshNow,
                    modifier = Modifier.testTag("metrics_refresh_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Refresh telemetry",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        item(key = "metrics_segmented_switch") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf("Hardware & SoC", "Notification Analytics").forEachIndexed { idx, label ->
                        val selected = sectionIndex == idx
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { sectionIndex = idx }
                                .testTag("metrics_tab_$idx"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "metrics_active_content") {
            AnimatedContent(
                targetState = sectionIndex,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "metrics_section",
            ) { activeIdx ->
                if (activeIdx == 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        BatteryHeroCard(hw = hw, pollInterval = state.telemetryPollInterval, onChangePollInterval = onChangePollInterval, canCustomPoll = entitlement.tier.hasCustomPolling, onOpenPlans = onOpenPlans)

                        if (deepUnlocked) {
                            LivePowerGridCard(hw = hw)
                            SocComputeCard(hw = hw)
                            MemoryStorageCard(hw = hw)
                        } else {
                            ProMetricsLockCard(
                                title = "Deep SoC, current & thermal telemetry",
                                body = "See live mA current draw, wattage, battery voltage, °C temperature, thermal throttling, SoC chip details, and CPU frequencies.",
                                adsRemaining = entitlement.adsRemainingToday,
                                onWatchAd = onWatchAdForMetricsPeek,
                                onViewPlans = onOpenPlans,
                            )
                            MemoryStorageCard(hw = hw)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        EnginePrecisionCard(state = state)

                        if (trendsUnlocked) {
                            SevenDayAnalyticsCard(stats = state.dailyStats, summary = state.analyticsSummary)
                            TopNoisyBreakdownCard(state = state)
                            ExportMetricsCard(
                                canExport = entitlement.tier.hasBackupAndExport,
                                onExportCsv = onExportCsv,
                                onExportJson = onExportJson,
                                onOpenPlans = onOpenPlans,
                            )
                        } else {
                            ProMetricsLockCard(
                                title = "7-day notification trends & exports",
                                body = "Unlock daily Held vs Allowed charts, noisy app share breakdown, quiet rate scoring, and CSV/JSON exports.",
                                adsRemaining = entitlement.adsRemainingToday,
                                onWatchAd = onWatchAdForMetricsPeek,
                                onViewPlans = onOpenPlans,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BatteryHeroCard(
    hw: HardwareTelemetrySnapshot,
    pollInterval: TelemetryPollInterval,
    onChangePollInterval: (TelemetryPollInterval) -> Unit,
    canCustomPoll: Boolean,
    onOpenPlans: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val pct = hw.batteryPercent.coerceIn(0, 100)
    val ringColor = when {
        hw.batteryPercent < 0 -> MaterialTheme.colorScheme.outline
        hw.isCharging -> MaterialTheme.colorScheme.primary
        pct <= 20 -> MaterialTheme.colorScheme.error
        pct <= 40 -> semantic.warning
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("metrics_battery_hero"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                    val trackColor = MaterialTheme.colorScheme.outlineVariant
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 9.dp.toPx()
                        val inset = strokePx / 2f
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - strokePx, size.height - strokePx),
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )
                        if (hw.batteryPercent >= 0) {
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = (pct / 100f) * 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - strokePx, size.height - strokePx),
                                style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (hw.batteryPercent >= 0) "$pct%" else "—",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = TelemetryMonoFamily),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (hw.isCharging) "CHG" else "BAT",
                            style = MaterialTheme.typography.labelSmall,
                            color = ringColor,
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${hw.batteryStatusLabel} · ${hw.plugSource}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Health: ${hw.batteryHealthLabel} · ${hw.batteryTechnology}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusMicroPill(
                            text = if (hw.isBatterySaverOn) "Saver ON" else "Saver OFF",
                            color = if (hw.isBatterySaverOn) semantic.warning else MaterialTheme.colorScheme.primary,
                        )
                        StatusMicroPill(
                            text = hw.thermalLevel.label,
                            color = thermalColor(hw.thermalLevel, semantic.warning, MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (canCustomPoll) "Polling rate" else "Polling · 3s (Annual: 1s/5s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TelemetryPollInterval.entries.forEach { interval ->
                        val active = pollInterval == interval
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (canCustomPoll || interval == TelemetryPollInterval.BALANCED) {
                                        onChangePollInterval(interval)
                                    } else {
                                        onOpenPlans()
                                    }
                                },
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = interval.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LivePowerGridCard(hw: HardwareTelemetrySnapshot) {
    val semantic = LocalSemanticColors.current
    val currentText = hw.batteryCurrentNowMa?.let { "${"%.0f".format(Locale.US, abs(it))} mA" } ?: "Unavailable"
    val avgCurrentText = hw.batteryCurrentAvgMa?.let { "${"%.0f".format(Locale.US, abs(it))} mA" } ?: "Unavailable"
    val voltageText = if (hw.batteryVoltageMv > 0) "${hw.batteryVoltageMv} mV" else "Unavailable"
    val tempText = hw.batteryTempCelsius?.let { "${"%.1f".format(Locale.US, it)} °C" } ?: "Unavailable"
    val powerText = hw.batteryPowerWatts?.let { "${"%.2f".format(Locale.US, it)} W" } ?: "Unavailable"
    val chargeText = hw.chargeCounterMah?.let { "$it mAh" } ?: "Unavailable"

    val tempHigh = (hw.batteryTempCelsius ?: 0f) >= 40f

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel(icon = Icons.Outlined.Bolt, title = "Battery electrical telemetry")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(label = "Current now", value = currentText, modifier = Modifier.weight(1f))
                MetricTile(label = "Power draw", value = powerText, modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(label = "Voltage", value = voltageText, modifier = Modifier.weight(1f))
                MetricTile(
                    label = "Temperature",
                    value = tempText,
                    accent = if (tempHigh) semantic.warning else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(label = "Avg current", value = avgCurrentText, modifier = Modifier.weight(1f))
                MetricTile(label = "Charge counter", value = chargeText, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SocComputeCard(hw: HardwareTelemetrySnapshot) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(icon = Icons.Outlined.Speed, title = "SoC & compute platform")
            SpecRow("SoC model", hw.socModel)
            SpecRow("SoC vendor", hw.socManufacturer)
            SpecRow("Board / HW", hw.hardwareBoard)
            SpecRow("CPU cores", "${hw.cpuCoreCount} cores · ${hw.supportedAbi}")
            SpecRow("CPU frequency", hw.cpuFreqMhzSummary)
            SpecRow("Display rate", hw.displayRefreshHz?.let { "$it Hz" } ?: "Unavailable")
            SpecRow("Device", hw.deviceModel)
            SpecRow("OS / Patch", "${hw.androidRelease} (API ${hw.sdkInt}) · ${hw.securityPatch}")
        }
    }
}

@Composable
private fun MemoryStorageCard(hw: HardwareTelemetrySnapshot) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SectionLabel(icon = Icons.Outlined.Memory, title = "Memory & storage")

            ResourceBarBlock(
                label = "System RAM",
                value = if (hw.ramTotalMb > 0L) {
                    "${hw.ramUsedMb} / ${hw.ramTotalMb} MB"
                } else {
                    "Unavailable"
                },
                fraction = hw.ramUsedFraction,
                barColor = MaterialTheme.colorScheme.primary,
            )

            ResourceBarBlock(
                label = "Internal storage",
                value = if (hw.storageTotalGb > 0f) {
                    "${"%.1f".format(Locale.US, hw.storageFreeGb)} GB free of ${"%.1f".format(Locale.US, hw.storageTotalGb)} GB"
                } else {
                    "Unavailable"
                },
                fraction = hw.storageUsedFraction,
                barColor = MaterialTheme.colorScheme.secondary,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Storage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "NotiCap Next RAM footprint",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "${"%.1f".format(Locale.US, hw.processPssMb)} MB",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun EnginePrecisionCard(state: NotiCapUiState) {
    val stats = state.engineStats
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel(icon = Icons.Outlined.Security, title = "Enhanced capping core (today)")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = "Wake-ups saved",
                    value = stats.estimatedWakeupsAvoidedToday.toString(),
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "Focus min saved",
                    value = "${stats.estimatedMinutesSavedToday} min",
                    modifier = Modifier.weight(1f),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = "Bursts coalesced",
                    value = stats.burstsCoalescedToday.toString(),
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "Dupes skipped",
                    value = stats.duplicatesSuppressedToday.toString(),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = "OTP fail-opens",
                    value = stats.otpFailOpensToday.toString(),
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "Probe latency",
                    value = stats.lastProbeLatencyMs?.let { "${it} ms" } ?: "Not tested",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SevenDayAnalyticsCard(
    stats: List<DailyStat>,
    summary: com.example.data.AnalyticsSummary,
) {
    val teal = MaterialTheme.colorScheme.primary
    val amber = MaterialTheme.colorScheme.secondary
    val maxVal = stats.maxOfOrNull { it.allowed + it.held }?.coerceAtLeast(1) ?: 1

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "7-day flow",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                StatusMicroPill(
                    text = "${summary.quietRatePercent}% held",
                    color = teal,
                )
            }
            Text(
                text = "${summary.totalHeld7d} held · ${summary.totalAllowed7d} allowed · ${summary.totalExceptions7d} exceptions",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (stats.isEmpty()) {
                Text(
                    text = "No notification history recorded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .padding(top = 6.dp),
                ) {
                    val slotW = size.width / stats.size.coerceAtLeast(1)
                    val barW = (slotW * 0.52f).coerceAtMost(28.dp.toPx())
                    val usableH = size.height - 6.dp.toPx()
                    stats.forEachIndexed { idx, d ->
                        val cx = idx * slotW + slotW / 2f
                        val heldH = (d.held.toFloat() / maxVal) * usableH
                        val allowedH = (d.allowed.toFloat() / maxVal) * usableH
                        val totalH = (heldH + allowedH).coerceAtLeast(if (d.held + d.allowed == 0) 3.dp.toPx() else 0f)
                        drawRoundRect(
                            color = teal.copy(alpha = 0.2f),
                            topLeft = Offset(cx - barW / 2f, size.height - totalH),
                            size = Size(barW, totalH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        )
                        if (heldH > 0f) {
                            drawRoundRect(
                                color = teal,
                                topLeft = Offset(cx - barW / 2f, size.height - heldH),
                                size = Size(barW, heldH),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            )
                        }
                        if (allowedH > 0f) {
                            drawRoundRect(
                                color = amber,
                                topLeft = Offset(cx - barW / 2f, size.height - heldH - allowedH),
                                size = Size(barW, allowedH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    stats.forEach { d ->
                        Text(
                            text = d.dayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    LegendDot(color = teal, label = "Held")
                    LegendDot(color = amber, label = "Allowed / Exception")
                }
            }
        }
    }
}

@Composable
private fun TopNoisyBreakdownCard(state: NotiCapUiState) {
    val entries = state.analyticsSummary.topNoisyApps
    val maxTotal = entries.maxOfOrNull { it.total }?.coerceAtLeast(1) ?: 1

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Noisiest apps (7 days)",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (entries.isEmpty()) {
                Text(
                    text = "Run a quick Rule Test from Home or let notifications arrive to populate analytics.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                entries.forEach { entry ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = entry.appName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${entry.heldCount} held / ${entry.allowedCount} ok",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (entry.total.toFloat() / maxTotal.toFloat()).coerceIn(0f, 1f) },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportMetricsCard(
    canExport: Boolean,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onOpenPlans: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(icon = Icons.Outlined.Download, title = "Export telemetry report")
            Text(
                text = "Save hardware readings and 7-day notification logs locally using Android's file picker.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { if (canExport) onExportCsv() else onOpenPlans() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text(if (canExport) "Export CSV" else "CSV (Pro)")
                }
                OutlinedButton(
                    onClick = { if (canExport) onExportJson() else onOpenPlans() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text(if (canExport) "Export JSON" else "JSON (Pro)")
                }
            }
        }
    }
}

@Composable
private fun ProMetricsLockCard(
    title: String,
    body: String,
    adsRemaining: Int,
    onWatchAd: () -> Unit,
    onViewPlans: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = semantic.proAmberContainer.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, semantic.proAmber.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = semantic.proAmber,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onWatchAd,
                    enabled = adsRemaining > 0,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.PlayCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ad peek ($adsRemaining/3)")
                }
                Button(
                    onClick = onViewPlans,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = semantic.proAmber,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text("View Plans")
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(icon: ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = TelemetryMonoFamily),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = TelemetryMonoFamily, fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ResourceBarBlock(
    label: String,
    value: String,
    fraction: Float,
    barColor: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                value,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
        )
    }
}

@Composable
private fun StatusMicroPill(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun thermalColor(level: ThermalLevel, amber: Color, red: Color, teal: Color): Color = when (level) {
    ThermalLevel.NONE -> teal
    ThermalLevel.LIGHT, ThermalLevel.MODERATE -> amber
    ThermalLevel.SEVERE, ThermalLevel.CRITICAL, ThermalLevel.EMERGENCY -> red
    ThermalLevel.UNKNOWN -> amber
}
