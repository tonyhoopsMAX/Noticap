package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsPaused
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
                            "7-day peace flow & app leaderboard"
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
                    listOf("App Resources", "7-Day Trends").forEachIndexed { idx, label ->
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
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    softWrap = false,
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
                        if (trendsUnlocked) {
                            SevenDayAnalyticsCard(stats = state.dailyStats, summary = state.analyticsSummary)
                        } else {
                            ProMetricsLockCard(
                                title = "7-day notification flow & CSV/JSON exports",
                                body = "Unlock the 7-day Held vs Allowed chart, quiet rate scoring, and full per-app resource exports.",
                                adsRemaining = entitlement.adsRemainingToday,
                                onWatchAd = onWatchAdForMetricsPeek,
                                onViewPlans = onOpenPlans,
                            )
                        }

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
                            ExportMetricsCard(
                                canExport = entitlement.tier.hasBackupAndExport,
                                onExportCsv = onExportCsv,
                                onExportJson = onExportJson,
                                onOpenPlans = onOpenPlans,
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SectionLabel(
                    icon = Icons.Outlined.BatteryChargingFull,
                    title = "Device health",
                    modifier = Modifier.weight(1f),
                )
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

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = if (canCustomPoll) "Sampling rate" else "Sampling rate · 3s (Annual: 1s / 5s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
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
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (canCustomPoll || interval == TelemetryPollInterval.BALANCED) {
                                        onChangePollInterval(interval)
                                    } else {
                                        onOpenPlans()
                                    }
                                },
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = interval.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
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
            SectionLabel(icon = Icons.Outlined.Memory, title = "Status-bar footprint (today)")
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
        SectionLabel(icon = Icons.Outlined.Wifi, title = "Per-app alert cost (today)")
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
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
                    sub = "Msg ${"%.1f".format(Locale.US, metric.payloadKb)}K",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                ResourceStatPill(
                    label = "Battery",
                    value = "${"%.2f".format(Locale.US, metric.estimatedBatteryDrainMah)} mAh",
                    sub = "Saved ${"%.2f".format(Locale.US, metric.estimatedBatterySavedMah)}",
                    accent = semantic.proAmber,
                    modifier = Modifier.weight(1f),
                )
                ResourceStatPill(
                    label = "Network",
                    value = metric.formatNetworkLabel(),
                    sub = "UID delta",
                    accent = semantic.exception,
                    modifier = Modifier.weight(1f),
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
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = TelemetryMonoFamily, fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SectionLabel(
                    icon = Icons.Outlined.EmojiEvents,
                    title = "Leaderboard",
                    modifier = Modifier.weight(1f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(false to "Today", true to "7d").forEach { (is7d, lbl) ->
                        val active = showSevenDay == is7d
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = if (active) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) else null,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showSevenDay = is7d },
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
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
                        LeaderboardSort.MOST_HELD -> "${item.heldToday} (${item.quietRatePercent}%)"
                        LeaderboardSort.RAM_AND_WAKE -> item.formatRamLabel()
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
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(rankColor.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "#$rank",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = TelemetryMonoFamily, fontWeight = FontWeight.Bold),
                                        color = rankColor,
                                        maxLines = 1,
                                        softWrap = false,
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
                                        text = if (sort == LeaderboardSort.RAM_AND_WAKE) {
                                            "${item.heldToday} held · ${"%.2f".format(Locale.US, item.estimatedBatteryDrainMah)} mAh"
                                        } else {
                                            "${item.heldToday} held · ${item.allowedToday} shown"
                                        },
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
                                    softWrap = false,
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
            SectionLabel(icon = Icons.Outlined.Security, title = "Capping precision (today)")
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
    val heldColor = semantic.allowed
    val allowedColor = primaryColor
    val maxVal = stats.maxOfOrNull { it.allowed + it.held }?.coerceAtLeast(1) ?: 1

    var selectedDayIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var showHowItWorks by rememberSaveable { mutableStateOf(false) }

    val effectiveIndex = (selectedDayIndex ?: stats.lastIndex).coerceIn(0, (stats.size - 1).coerceAtLeast(0))
    val selectedDay = stats.getOrNull(effectiveIndex)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("seven_day_analytics_card"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // Header Row: Title, icon and quiet rate score
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(primaryColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "7-Day Peace Flow",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Last 7 days at a glance",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Peace score badge
                val quietPercent = summary.quietRatePercent
                val scoreColor = when {
                    quietPercent >= 70 -> semantic.allowed
                    quietPercent >= 40 -> MaterialTheme.colorScheme.primary
                    else -> semantic.warning
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = scoreColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (quietPercent >= 70) Icons.Rounded.Check else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = scoreColor,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "$quietPercent% Quiet",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = scoreColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            // 3 Quick Glance Overview Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickMetricTile(
                    label = "Silenced",
                    value = "${summary.totalHeld7d}",
                    sub = "Kept quiet",
                    color = semantic.allowed,
                    modifier = Modifier.weight(1f),
                )
                QuickMetricTile(
                    label = "Allowed",
                    value = "${summary.totalAllowed7d}",
                    sub = "Delivered",
                    color = primaryColor,
                    modifier = Modifier.weight(1f),
                )
                QuickMetricTile(
                    label = "Daily Avg",
                    value = "${"%.0f".format(Locale.US, summary.avgHeldPerDay)}",
                    sub = "Quiet / day",
                    color = semantic.exception,
                    modifier = Modifier.weight(1f),
                )
            }

            if (stats.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsPaused,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp),
                        )
                        Text(
                            text = "No notification history yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "As alerts arrive throughout the week, your 7-day peace chart will populate here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            } else {
                // Interactive 7-Day Bar Chart
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Tap a day to inspect",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LegendDot(color = heldColor, label = "Held")
                            LegendDot(color = allowedColor, label = "Allowed")
                        }
                    }

                    // 7-day bar row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(156.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        stats.forEachIndexed { idx, day ->
                            val isSelected = idx == effectiveIndex
                            val isToday = idx == stats.lastIndex
                            val totalDay = day.total
                            val totalFrac = (totalDay.toFloat() / maxVal).coerceIn(0f, 1f)
                            val heldFracOfTotal = if (totalDay > 0) day.held.toFloat() / totalDay else 0f
                            val allowedFracOfTotal = if (totalDay > 0) day.allowed.toFloat() / totalDay else 0f

                            val barMaxHeightDp = 96.dp
                            val totalBarHeightDp = (barMaxHeightDp * totalFrac).coerceAtLeast(if (totalDay > 0) 8.dp else 4.dp)
                            val heldHeightDp = totalBarHeightDp * heldFracOfTotal
                            val allowedHeightDp = totalBarHeightDp * allowedFracOfTotal

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedDayIndex = idx },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                            ) {
                                // Day alert count badge
                                Text(
                                    text = if (totalDay > 0) "$totalDay" else "—",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (isSelected) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip,
                                    modifier = Modifier.padding(bottom = 4.dp),
                                )

                                // Vertical Bar Pill
                                Box(
                                    modifier = Modifier
                                        .width(22.dp)
                                        .height(barMaxHeightDp),
                                    contentAlignment = Alignment.BottomCenter,
                                ) {
                                    // Background Track
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(
                                                if (isSelected) {
                                                    primaryColor.copy(alpha = 0.12f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f)
                                                },
                                            )
                                            .then(
                                                if (isSelected) {
                                                    Modifier.border(1.5.dp, primaryColor, RoundedCornerShape(11.dp))
                                                } else Modifier,
                                            ),
                                    )

                                    if (totalDay > 0) {
                                        Column(
                                            modifier = Modifier
                                                .width(22.dp)
                                                .height(totalBarHeightDp)
                                                .clip(RoundedCornerShape(11.dp)),
                                            verticalArrangement = Arrangement.Bottom,
                                        ) {
                                            if (allowedHeightDp > 0.dp) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(allowedHeightDp)
                                                        .background(allowedColor),
                                                )
                                            }
                                            if (heldHeightDp > 0.dp) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(heldHeightDp)
                                                        .background(heldColor),
                                                )
                                            }
                                        }
                                    } else {
                                        // Minimal quiet dot
                                        Box(
                                            modifier = Modifier
                                                .padding(bottom = 6.dp)
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.outlineVariant),
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // Crisp 3-letter Day Label (Mon, Tue, Wed…)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isSelected) primaryColor else Color.Transparent,
                                ) {
                                    Text(
                                        text = day.dayLabel.take(3),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else if (isToday) {
                                            primaryColor
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                    )
                                }
                                // Subtle dot below Today so it stays obvious without cramping the label
                                Box(
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(if (isToday) primaryColor else Color.Transparent),
                                )
                            }
                        }
                    }

                    // Selected Day Detail Inspector Card
                    if (selectedDay != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    val isToday = effectiveIndex == stats.lastIndex
                                    val dayName = if (isToday) "Today · ${selectedDay.dayLabel}" else selectedDay.dayLabel
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = dayName,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (isToday) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = primaryColor.copy(alpha = 0.16f),
                                            ) {
                                                Text(
                                                    text = "TODAY",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = primaryColor,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = "${selectedDay.total} alerts",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }

                                // Ratio indicator bar
                                if (selectedDay.total > 0) {
                                    val heldFrac = selectedDay.held.toFloat() / selectedDay.total
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                    ) {
                                        if (selectedDay.held > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(heldFrac.coerceAtLeast(0.01f))
                                                    .fillMaxHeight()
                                                    .background(heldColor),
                                            )
                                        }
                                        if (selectedDay.allowed > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .weight((1f - heldFrac).coerceAtLeast(0.01f))
                                                    .fillMaxHeight()
                                                    .background(allowedColor),
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    DayStatPill(
                                        label = "Silenced",
                                        count = selectedDay.held,
                                        color = heldColor,
                                        modifier = Modifier.weight(1f),
                                    )
                                    DayStatPill(
                                        label = "Delivered",
                                        count = selectedDay.allowed,
                                        color = allowedColor,
                                        modifier = Modifier.weight(1f),
                                    )
                                    DayStatPill(
                                        label = "Peace Rate",
                                        count = selectedDay.quietRatePercent,
                                        suffix = "%",
                                        color = if (selectedDay.quietRatePercent >= 60) heldColor else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                // Clear human summary message
                                val verdict = when {
                                    selectedDay.total == 0 -> "🌿 Peaceful day — zero notifications were posted."
                                    selectedDay.quietRatePercent >= 75 -> "🛡️ High focus — 75%+ of alerts were quietly filtered off your status bar."
                                    selectedDay.quietRatePercent in 40..74 -> "⚖️ Balanced alerts — essential messages came through while noise was filtered."
                                    else -> "🔔 Busy day — most incoming alerts were allowed through directly."
                                }
                                Text(
                                    text = verdict,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Accordion: Simple, clear "How this works"
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showHowItWorks = !showHowItWorks },
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "How this chart works",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = if (showHowItWorks) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showHowItWorks) "Collapse" else "Expand",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    AnimatedVisibility(visible = showHowItWorks) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            HowItWorksItem(
                                title = "100% Private & On-Device",
                                body = "No telemetry, notification text, or logs ever leave your phone. Calculations happen entirely on device.",
                            )
                            HowItWorksItem(
                                title = "Real Resource Savings",
                                body = "Each silenced alert stops screen wakeups, vibration motor spin, and SystemUI notification shade re-renders.",
                            )
                            HowItWorksItem(
                                title = "Automatic 7-Day Window",
                                body = "Stats automatically roll over daily so you always see your most recent 7 days of notification habits.",
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickMetricTile(
    label: String,
    value: String,
    sub: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.32f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = color,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DayStatPill(
    label: String,
    count: Int,
    suffix: String = "",
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.28f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "$count$suffix",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = color,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HowItWorksItem(
    title: String,
    body: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
                    Text(
                        text = if (canExport) "Export CSV" else "CSV (Pro)",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = { if (canExport) onExportJson() else onOpenPlans() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text(
                        text = if (canExport) "Export JSON" else "JSON (Pro)",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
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
                    Text(
                        text = "Ad peek ($adsRemaining/3)",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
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
                    Text(
                        text = "View Plans",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = TelemetryMonoFamily),
                color = accent,
                maxLines = 1,
                softWrap = false,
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
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
        )
    }
}
