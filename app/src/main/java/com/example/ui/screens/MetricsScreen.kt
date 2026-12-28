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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppResourceMetric
import com.example.data.DailyStat
import com.example.data.HardwareTelemetrySnapshot
import com.example.data.LeaderboardSort
import com.example.data.ManagedApp
import com.example.data.NotiCapUiState
import com.example.data.TelemetryPollInterval
import com.example.data.formatBytesCompact
import com.example.ui.components.AppIconBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.TelemetryMonoFamily
import java.util.Locale

@Composable
fun MetricsScreen(
    state: NotiCapUiState,
    onRefreshNow: () -> Unit,
    onChangePollInterval: (TelemetryPollInterval) -> Unit,
    onLeaderboardSortChange: (LeaderboardSort) -> Unit,
    onOpenAppDetail: (String) -> Unit,
    onOpenPlans: () -> Unit,
    onWatchAdForMetricsPeek: () -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
) {
    var sectionIndex by rememberSaveable { mutableIntStateOf(0) }
    val hw = state.hardwareTelemetry
    val entitlement = state.entitlement
    val deepUnlocked = entitlement.canViewDeepMetrics
    val trendsUnlocked = entitlement.canViewAnalyticsTrends
    val appLookup = remember(state.apps) { state.apps.associateBy { it.id } }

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
                            "Per-app Net, RAM & Battery status-bar cost"
                        } else {
                            "App leaderboard & 7-day notification flow"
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
                    listOf("App Resources", "Leaderboard").forEachIndexed { idx, label ->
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
                        DeviceHealthSummaryCard(
                            hw = hw,
                            pollInterval = state.telemetryPollInterval,
                            onChangePollInterval = onChangePollInterval,
                            canCustomPoll = entitlement.tier.hasCustomPolling,
                            onOpenPlans = onOpenPlans,
                        )
                        StatusBarCostSummaryCard(summary = state.analyticsSummary)

                        if (deepUnlocked) {
                            PerAppResourceBreakdownSection(
                                metrics = state.appResourceMetricsToday,
                                appLookup = appLookup,
                                onOpenAppDetail = onOpenAppDetail,
                            )
                        } else {
                            ProMetricsLockCard(
                                title = "Per-app Network, RAM & Battery breakdown",
                                body = "Inspect how much SystemUI RAM, payload/bitmap memory, wake-up battery mAh, and per-UID network bytes each app uses when posting status-bar alerts.",
                                adsRemaining = entitlement.adsRemainingToday,
                                onWatchAd = onWatchAdForMetricsPeek,
                                onViewPlans = onOpenPlans,
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        LeaderboardCard(
                            todayMetrics = state.appResourceMetricsToday,
                            sevenDayMetrics = state.appResourceMetrics7d,
                            sort = state.leaderboardSort,
                            onSortChange = onLeaderboardSortChange,
                            appLookup = appLookup,
                            onOpenAppDetail = onOpenAppDetail,
                        )

                        EnginePrecisionCard(state = state)

                        if (trendsUnlocked) {
                            SevenDayAnalyticsCard(stats = state.dailyStats, summary = state.analyticsSummary)
                            ExportMetricsCard(
                                canExport = entitlement.tier.hasBackupAndExport,
                                onExportCsv = onExportCsv,
                                onExportJson = onExportJson,
                                onOpenPlans = onOpenPlans,
                            )
                        } else {
                            ProMetricsLockCard(
                                title = "7-day notification flow & CSV/JSON exports",
                                body = "Unlock the 7-day Held vs Allowed chart, quiet rate scoring, and full per-app resource exports.",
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
private fun DeviceHealthSummaryCard(
    hw: HardwareTelemetrySnapshot,
    pollInterval: TelemetryPollInterval,
    onChangePollInterval: (TelemetryPollInterval) -> Unit,
    canCustomPoll: Boolean,
    onOpenPlans: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val batText = if (hw.batteryPercent >= 0) "${hw.batteryPercent}%" else "—"
    val tempText = hw.batteryTempCelsius?.let { "${"%.1f".format(Locale.US, it)}°C" } ?: "—"
    val ramText = if (hw.ramTotalMb > 0L) "${hw.ramUsedMb}/${hw.ramTotalMb} MB" else "Unavailable"

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("metrics_device_summary"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SectionLabel(icon = Icons.Outlined.BatteryChargingFull, title = "Device power & memory")
                StatusMicroPill(
                    text = if (hw.isCharging) "CHG · $batText" else batText,
                    color = if (hw.isCharging) semantic.allowed else MaterialTheme.colorScheme.primary,
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(label = "Battery temp", value = tempText, modifier = Modifier.weight(1f))
                MetricTile(label = "System RAM", value = ramText, modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = "Listener RAM",
                    value = "${"%.1f".format(Locale.US, hw.processPssMb)} MB",
                    accent = semantic.exception,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "Free storage",
                    value = if (hw.storageTotalGb > 0f) "${"%.1f".format(Locale.US, hw.storageFreeGb)} GB" else "—",
                    modifier = Modifier.weight(1f),
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (canCustomPoll) "Sampling rate" else "Sampling · 3s (Annual: 1s/5s)",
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
private fun StatusBarCostSummaryCard(summary: com.example.data.AnalyticsSummary) {
    val semantic = LocalSemanticColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("metrics_statusbar_summary"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel(icon = Icons.Outlined.Memory, title = "Status-bar resource footprint (today)")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = "Total alert RAM",
                    value = "${"%.1f".format(Locale.US, summary.totalStatusBarRamKbToday)} KB",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "RAM held back",
                    value = "${"%.1f".format(Locale.US, summary.savedStatusBarRamKbToday)} KB",
                    accent = semantic.allowed,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = "Wake energy saved",
                    value = "${"%.2f".format(Locale.US, summary.totalBatterySavedMahToday)} mAh",
                    accent = semantic.proAmber,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "Measured Net",
                    value = if (summary.totalMeasuredNetBytesToday > 0L) {
                        formatBytesCompact(summary.totalMeasuredNetBytesToday)
                    } else {
                        "OS-sandboxed"
                    },
                    accent = semantic.exception,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = "RAM & wake battery combine measured notification payload/bitmap bytes and SystemUI shade overhead. Network bytes reflect live TrafficStats deltas when permitted by Android.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PerAppResourceBreakdownSection(
    metrics: List<AppResourceMetric>,
    appLookup: Map<String, ManagedApp>,
    onOpenAppDetail: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel(icon = Icons.Outlined.Wifi, title = "Per-app notification cost (today)")
        if (metrics.isEmpty()) {
            EmptyStateCard(
                title = "No app resource samples today",
                subtitle = "When apps post notifications—or when you trigger a Rule Test—NotiCap Next logs their RAM, payload/bitmap size, wake energy, and network footprint here.",
            )
        } else {
            metrics.forEach { metric ->
                val managed = appLookup[metric.packageName]
                AppResourceCard(
                    metric = metric,
                    managedApp = managed,
                    onClick = { onOpenAppDetail(metric.packageName) },
                )
            }
        }
    }
}

@Composable
private fun AppResourceCard(
    metric: AppResourceMetric,
    managedApp: ManagedApp?,
    onClick: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("resource_card_${metric.packageName}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppIconBadge(
                    iconKey = managedApp?.iconKey ?: "apps",
                    color = managedApp?.color ?: MaterialTheme.colorScheme.primary,
                    size = 38.dp,
                    packageName = metric.packageName,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = metric.appName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${metric.totalToday} alerts · ${metric.allowedToday} shown · ${metric.heldToday} held",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open app rules",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ResourceStatPill(
                    label = "Shade RAM",
                    value = metric.formatRamLabel(),
                    sub = "Msg ${"%.1f".format(Locale.US, metric.payloadKb)}K · Img ${"%.1f".format(Locale.US, metric.bitmapKb)}K",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                ResourceStatPill(
                    label = "Battery wake",
                    value = "${"%.2f".format(Locale.US, metric.estimatedBatteryDrainMah)} mAh",
                    sub = "Saved ${"%.2f".format(Locale.US, metric.estimatedBatterySavedMah)} mAh",
                    accent = semantic.proAmber,
                    modifier = Modifier.weight(1f),
                )
                ResourceStatPill(
                    label = "Network",
                    value = metric.formatNetworkLabel(),
                    sub = "UID delta",
                    accent = semantic.exception,
                    modifier = Modifier.weight(0.95f),
                )
            }
        }
    }
}

@Composable
private fun ResourceStatPill(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = TelemetryMonoFamily, fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LeaderboardCard(
    todayMetrics: List<AppResourceMetric>,
    sevenDayMetrics: List<AppResourceMetric>,
    sort: LeaderboardSort,
    onSortChange: (LeaderboardSort) -> Unit,
    appLookup: Map<String, ManagedApp>,
    onOpenAppDetail: (String) -> Unit,
) {
    val semantic = LocalSemanticColors.current
    var showSevenDay by rememberSaveable { mutableStateOf(true) }
    val source = if (showSevenDay) sevenDayMetrics else todayMetrics

    val sorted = remember(source, sort) {
        when (sort) {
            LeaderboardSort.TOTAL_ALERTS -> source.sortedByDescending { it.totalToday }
            LeaderboardSort.MOST_HELD -> source.sortedByDescending { it.heldToday }
            LeaderboardSort.RAM_AND_WAKE -> source.sortedByDescending { it.totalEstimatedRamBytes }
            LeaderboardSort.NETWORK_BYTES -> source.sortedByDescending { it.uidNetworkBytes }
        }
    }
    val topCount = sorted.maxOfOrNull {
        when (sort) {
            LeaderboardSort.TOTAL_ALERTS -> it.totalToday.toFloat()
            LeaderboardSort.MOST_HELD -> it.heldToday.toFloat()
            LeaderboardSort.RAM_AND_WAKE -> it.totalEstimatedRamBytes.toFloat()
            LeaderboardSort.NETWORK_BYTES -> it.uidNetworkBytes.coerceAtLeast(1L).toFloat()
        }
    }?.coerceAtLeast(1f) ?: 1f

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("metrics_leaderboard_card"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SectionLabel(icon = Icons.Outlined.EmojiEvents, title = "Notification leaderboard")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(false to "Today", true to "7 days").forEach { (is7d, lbl) ->
                        val active = showSevenDay == is7d
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showSevenDay = is7d },
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LeaderboardSort.entries.forEach { option ->
                    FilterChip(
                        selected = sort == option,
                        onClick = { onSortChange(option) },
                        label = { Text(option.label, maxLines = 1, softWrap = false) },
                        modifier = Modifier.testTag("leaderboard_sort_${option.name.lowercase()}"),
                    )
                }
            }

            if (sorted.isEmpty()) {
                Text(
                    text = "No ranked apps yet. Incoming notifications or a Rule Test will populate the leaderboard.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                sorted.take(12).forEachIndexed { idx, item ->
                    val rank = idx + 1
                    val rankColor = when (rank) {
                        1 -> semantic.proAmber
                        2 -> MaterialTheme.colorScheme.onSurface
                        3 -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val managed = appLookup[item.packageName]
                    val barFrac = when (sort) {
                        LeaderboardSort.TOTAL_ALERTS -> item.totalToday.toFloat() / topCount
                        LeaderboardSort.MOST_HELD -> item.heldToday.toFloat() / topCount
                        LeaderboardSort.RAM_AND_WAKE -> item.totalEstimatedRamBytes.toFloat() / topCount
                        LeaderboardSort.NETWORK_BYTES -> item.uidNetworkBytes.toFloat() / topCount
                    }.coerceIn(0.04f, 1f)

                    val headlineMetric = when (sort) {
                        LeaderboardSort.TOTAL_ALERTS -> "${item.totalToday} alerts"
                        LeaderboardSort.MOST_HELD -> "${item.heldToday} held (${item.quietRatePercent}%)"
                        LeaderboardSort.RAM_AND_WAKE -> "${item.formatRamLabel()} · ${"%.2f".format(Locale.US, item.estimatedBatteryDrainMah)} mAh"
                        LeaderboardSort.NETWORK_BYTES -> item.formatNetworkLabel()
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenAppDetail(item.packageName) }
                            .testTag("leaderboard_row_$rank"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(rankColor.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "#$rank",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = TelemetryMonoFamily, fontWeight = FontWeight.Bold),
                                        color = rankColor,
                                    )
                                }
                                AppIconBadge(
                                    iconKey = managed?.iconKey ?: "apps",
                                    color = managed?.color ?: MaterialTheme.colorScheme.primary,
                                    size = 32.dp,
                                    packageName = item.packageName,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.appName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${item.heldToday} held · ${item.allowedToday} shown · ${item.formatRamLabel()} RAM",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = headlineMetric,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = TelemetryMonoFamily, fontWeight = FontWeight.SemiBold),
                                    color = rankColor,
                                    maxLines = 1,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { barFrac },
                                color = if (rank == 1) semantic.proAmber else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                            )
                        }
                    }
                }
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
            SectionLabel(icon = Icons.Outlined.Security, title = "Capping core precision (today)")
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
                    value = stats.lastProbeLatencyMs?.let { "$it ms" } ?: "Not tested",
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
    val semantic = LocalSemanticColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val heldColor = semantic.held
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
                    color = primaryColor,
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
                            color = primaryColor.copy(alpha = 0.2f),
                            topLeft = Offset(cx - barW / 2f, size.height - totalH),
                            size = Size(barW, totalH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        )
                        if (heldH > 0f) {
                            drawRoundRect(
                                color = heldColor,
                                topLeft = Offset(cx - barW / 2f, size.height - heldH),
                                size = Size(barW, heldH),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            )
                        }
                        if (allowedH > 0f) {
                            drawRoundRect(
                                color = primaryColor,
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
                    LegendDot(color = heldColor, label = "Held")
                    LegendDot(color = primaryColor, label = "Allowed / Exception")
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
                text = "Save per-app Network, RAM & Battery logs and 7-day notification analytics locally.",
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
