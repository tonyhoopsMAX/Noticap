package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppMode
import com.example.data.DailyStat
import com.example.data.NotiCapUiState
import com.example.data.SuggestionState
import com.example.ui.components.AppIconBadge
import com.example.ui.components.ExpressiveWavyProgress
import com.example.ui.components.SectionHeader
import com.example.ui.components.segmentedPositionFor
import com.example.ui.components.segmentedShape
import com.example.ui.theme.LocalSemanticColors
import com.example.util.LocalAppStrings

@Composable
fun InsightsScreen(
    state: NotiCapUiState,
    focusMinutesSaved: Int,
    onAcceptSuggestion: (String) -> Unit,
    onRejectSuggestion: (String) -> Unit,
    onOpenAppDetail: (String) -> Unit,
    onAcceptAllSuggestions: () -> Unit = {},
    onRejectAllSuggestions: () -> Unit = {},
    onOpenLeaderboard: () -> Unit = {},
) {
    val semantic = LocalSemanticColors.current
    val strings = LocalAppStrings.current
    var showAllApps by remember { mutableStateOf(false) }

    val totalWeeklyHeld = remember(state.weeklyStats) { state.weeklyStats.sumOf { it.held } }
    val totalWeeklyAllowed = remember(state.weeklyStats) { state.weeklyStats.sumOf { it.allowed } }
    val avgDailyHeld = remember(totalWeeklyHeld) { (totalWeeklyHeld / 7f).let { "%.1f".format(it) } }

    val rankedApps = remember(state.apps) {
        state.apps.sortedWith(
            compareByDescending<com.example.data.ManagedApp> { it.heldToday }
                .thenByDescending { it.signals.openRate },
        )
    }
    val maxHeldToday = remember(rankedApps) {
        rankedApps.maxOfOrNull { it.heldToday } ?: 0
    }
    val visibleApps = remember(rankedApps, showAllApps) {
        if (showAllApps || rankedApps.size <= 6) rankedApps else rankedApps.take(6)
    }
    val pendingSuggestions = remember(state.apps) {
        state.apps.filter { it.mode == AppMode.AUTO && it.signals.suggestionState == SuggestionState.PENDING }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "insights_header") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.insightsTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Last 7 days · computed on device",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Single dominant statistic — neutral calm surface
        item(key = "insights_hero") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "$totalWeeklyHeld",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "alerts held this week",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Estimated $focusMinutesSaved min focus saved · $avgDailyHeld avg/day · $totalWeeklyAllowed allowed",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Weekly chart — single calm visualization
        item(key = "insights_weekly_chart") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Weekly activity",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            LegendDot("Allowed", MaterialTheme.colorScheme.outline)
                            LegendDot("Held", MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    if (totalWeeklyHeld == 0 && totalWeeklyAllowed == 0) {
                        Text(
                            text = "No activity recorded yet. Once notifications arrive, daily allowed and held counts will appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp),
                        )
                    } else {
                        WeeklyBarChart(
                            stats = state.weeklyStats,
                            allowedColor = MaterialTheme.colorScheme.outline,
                            heldColor = MaterialTheme.colorScheme.primary,
                            baselineColor = MaterialTheme.colorScheme.outlineVariant,
                        )
                    }
                }
            }
        }

        // Actionable cap suggestions
        if (pendingSuggestions.isNotEmpty()) {
            item(key = "insights_suggestions_header") {
                SectionHeader(
                    title = "Cap suggestions",
                    subtitle = "First ${state.learningPeriodDays} days only suggest — never change silently",
                    showWavyAccent = true,
                    trailing = if (pendingSuggestions.size >= 2) {
                        {
                            TextButton(
                                onClick = onAcceptAllSuggestions,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("insights_accept_all_button"),
                            ) {
                                Text("Accept all")
                            }
                        }
                    } else {
                        null
                    },
                )
            }
            items(pendingSuggestions, key = { "sug_${it.id}" }) { app ->
                val s = app.signals
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIconBadge(
                                iconKey = app.iconKey,
                                color = app.color,
                                size = 38.dp,
                                packageName = app.id,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = semantic.warning,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${app.name}: ${app.limit} → ${s.suggestedLimit} / day",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Text(
                                    text = "${s.confidence.label} confidence · peak ${s.peakHourLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = s.reason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onAcceptSuggestion(app.id) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("insight_accept_${app.id}"),
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Accept")
                            }
                            OutlinedButton(
                                onClick = { onRejectSuggestion(app.id) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("insight_reject_${app.id}"),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }
            if (pendingSuggestions.size >= 2) {
                item(key = "insights_dismiss_all") {
                    TextButton(
                        onClick = onRejectAllSuggestions,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("insights_reject_all_button"),
                    ) {
                        Text("Dismiss all suggestions")
                    }
                }
            }
        }

        // Top noisy / held apps
        item(key = "insights_top_apps") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = if (maxHeldToday > 0) "Most held apps today" else "App engagement",
                    subtitle = if (maxHeldToday > 0) {
                        "Apps generating the most held alerts"
                    } else {
                        "Higher open rates raise Auto suggestions; dismissals lower them"
                    },
                    showWavyAccent = true,
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    visibleApps.forEachIndexed { idx, app ->
                        val ratePct = (app.signals.openRate * 100).toInt()
                        val progress = if (maxHeldToday > 0) {
                            (app.heldToday.toFloat() / maxHeldToday.toFloat()).coerceIn(0f, 1f)
                        } else {
                            app.signals.openRate.coerceIn(0f, 1f)
                        }
                        val metricLabel = if (maxHeldToday > 0) {
                            "${app.heldToday} held · $ratePct% opened"
                        } else {
                            "$ratePct% opened"
                        }
                        val rowShape = segmentedShape(segmentedPositionFor(idx, visibleApps.size), outer = 20.dp, inner = 6.dp)
                        Surface(
                            shape = rowShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .clickable { onOpenAppDetail(app.id) },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AppIconBadge(
                                    iconKey = app.iconKey,
                                    color = app.color,
                                    size = 34.dp,
                                    packageName = app.id,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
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
                                            text = app.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = metricLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                    ExpressiveWavyProgress(
                                        progress = progress,
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        strokeWidth = 3.dp,
                                        amplitude = 1.6.dp,
                                    )
                                }
                            }
                        }
                    }
                }
                if (rankedApps.size > 6) {
                    TextButton(
                        onClick = { showAllApps = !showAllApps },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .heightIn(min = 48.dp)
                            .testTag("insights_toggle_all_apps"),
                    ) {
                        Text(if (showAllApps) "Show fewer" else "Show all ${rankedApps.size} apps")
                    }
                }
            }
        }

        // One brief optional educational tip
        item(key = "insights_tip") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "How caps stay accurate",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Tap any app above to fine-tune hourly or daily limits, add VIP senders, or set Quiet Hours. Focus time saved is an estimate based on held alerts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Optional Focus Sanctuary leaderboard (hidden unless enabled in Settings -> Optional extras)
        if (state.showOptionalExtras) {
            item(key = "insights_live_leaderboard") {
                val dailyFocusGoal = 30
                val progress = (state.focusMinutesToday.toFloat() / dailyFocusGoal.toFloat()).coerceIn(0f, 1f)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenLeaderboard)
                        .testTag("insights_leaderboard_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Focus Sanctuary leaderboard",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${state.focusMinutesToday}/$dailyFocusGoal focus min today · ${state.focusStreakDays}d streak",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        ExpressiveWavyProgress(
                            progress = progress,
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            strokeWidth = 3.dp,
                            amplitude = 1.6.dp,
                        )
                        Button(
                            onClick = onOpenLeaderboard,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("open_leaderboard_button"),
                        ) {
                            Text("Open Focus leaderboard")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun WeeklyBarChart(
    stats: List<DailyStat>,
    allowedColor: Color,
    heldColor: Color,
    baselineColor: Color,
) {
    val maxVal = remember(stats) {
        stats.maxOfOrNull { maxOf(it.allowed, it.held) }?.coerceAtLeast(10) ?: 10
    }
    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp),
        ) {
            if (stats.isEmpty()) return@Canvas
            val baselineY = size.height - 1f
            drawLine(
                color = baselineColor,
                start = Offset(0f, baselineY),
                end = Offset(size.width, baselineY),
                strokeWidth = 1.dp.toPx(),
            )

            val groupWidth = size.width / stats.size
            val barWidth = (groupWidth * 0.26f).coerceAtMost(26f)
            val gap = barWidth * 0.28f

            stats.forEachIndexed { idx, stat ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val allowedH = (stat.allowed.toFloat() / maxVal) * (baselineY - 10f)
                val heldH = (stat.held.toFloat() / maxVal) * (baselineY - 10f)

                if (allowedH > 0f) {
                    drawRoundRect(
                        color = allowedColor,
                        topLeft = Offset(centerX - barWidth - gap / 2f, baselineY - allowedH),
                        size = Size(barWidth, allowedH),
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                }
                if (heldH > 0f) {
                    drawRoundRect(
                        color = heldColor,
                        topLeft = Offset(centerX + gap / 2f, baselineY - heldH),
                        size = Size(barWidth, heldH),
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            stats.forEach { stat ->
                Text(
                    text = stat.dayLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
