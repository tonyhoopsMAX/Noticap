package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LocalFireDepartment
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
import androidx.compose.ui.platform.testTag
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
import com.example.ui.components.wobbleShape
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

    val openRateApps = remember(state.apps) {
        state.apps.sortedByDescending { it.signals.openRate }
    }
    val visibleOpenRateApps = remember(openRateApps, showAllApps) {
        if (showAllApps || openRateApps.size <= 8) openRateApps else openRateApps.take(8)
    }
    val pendingSuggestions = remember(state.apps) {
        state.apps.filter { it.mode == AppMode.AUTO && it.signals.suggestionState == SuggestionState.PENDING }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(
                    text = strings.insightsTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Last 7 days · computed locally on device",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Interruptions Avoided Hero
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = semantic.heldContainer,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(semantic.heldContainer)
                        .padding(20.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Interruptions avoided",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "$totalWeeklyHeld",
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "≈ $focusMinutesSaved min saved · avg $avgDailyHeld held/day",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = semantic.allowedContainer,
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "$totalWeeklyAllowed",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = semantic.onAllowedContainer,
                                )
                                Text(
                                    text = "Allowed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semantic.onAllowedContainer,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Focus Streak & Gentle Weekly Freeze Card (always helpful, never spam-driven)
        item(key = "insights_focus_streak") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth().testTag("insights_focus_streak_card"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(wobbleShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocalFireDepartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${state.focusStreakDays}-day calm Focus streak",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${state.focusMinutesToday} min today · ${state.focusMinutesWeek} min this week",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (state.streakFreezeAvailable) semantic.allowedContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AcUnit,
                                contentDescription = null,
                                tint = if (state.streakFreezeAvailable) semantic.onAllowedContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (state.streakFreezeAvailable) "Freeze ready" else "Used this wk",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.streakFreezeAvailable) semantic.onAllowedContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Optional Focus Sanctuary Leaderboard (hidden by default; ranks completed Focus minutes & streaks, not raw spam)
        if (state.showOptionalExtras) {
            item(key = "insights_live_leaderboard") {
                val dailyFocusGoal = 30
                val progress = (state.focusMinutesToday.toFloat() / dailyFocusGoal.toFloat()).coerceIn(0f, 1f)
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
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
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(wobbleShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EmojiEvents,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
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
                            strokeWidth = 3.5.dp,
                            amplitude = 2.dp,
                        )
                        Button(
                            onClick = onOpenLeaderboard,
                            shape = wobbleShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_leaderboard_button"),
                        ) {
                            Icon(Icons.Outlined.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Focus leaderboard")
                        }
                    }
                }
            }
        }

        // Weekly Chart
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Allowed vs Held",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            LegendDot("Allowed", semantic.allowed)
                            LegendDot("Held", MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    if (totalWeeklyHeld == 0 && totalWeeklyAllowed == 0) {
                        Text(
                            text = "No activity logged yet. Once Notification Access is enabled, your daily allowed vs held bars will appear here automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 18.dp),
                        )
                    } else {
                        WeeklyBarChart(
                            stats = state.weeklyStats,
                            allowedColor = semantic.allowed,
                            heldColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Auto Suggestions
        if (pendingSuggestions.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionHeader(
                        title = "Auto suggestions",
                        subtitle = "First ${state.learningPeriodDays} days only suggest—never change silently",
                    )
                    if (pendingSuggestions.size >= 2) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = onAcceptAllSuggestions,
                                modifier = Modifier.testTag("insights_accept_all_button"),
                            ) {
                                Text("Accept all (${pendingSuggestions.size})")
                            }
                            TextButton(
                                onClick = onRejectAllSuggestions,
                                modifier = Modifier.testTag("insights_reject_all_button"),
                            ) {
                                Text("Dismiss all")
                            }
                        }
                    }
                }
            }
            items(pendingSuggestions, key = { "sug_${it.id}" }) { app ->
                val s = app.signals
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = semantic.exceptionContainer,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIconBadge(
                                iconKey = app.iconKey,
                                color = app.color,
                                size = 38.dp,
                                packageName = app.id,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = semantic.exception,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${app.name}: ${app.limit} → ${s.suggestedLimit} / day",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Text(
                                    text = "${s.confidence.label} confidence · Peak ${s.peakHourLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semantic.exception,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = s.reason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onAcceptSuggestion(app.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("insight_accept_${app.id}"),
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Accept")
                            }
                            OutlinedButton(
                                onClick = { onRejectSuggestion(app.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("insight_reject_${app.id}"),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reject")
                            }
                        }
                    }
                }
            }
        }

        // Open rate per app
        item {
            SectionHeader(
                title = "Open rate per app",
                subtitle = "Higher open rates raise Auto limits; dismissals lower them",
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                visibleOpenRateApps.forEachIndexed { idx, app ->
                    val ratePct = (app.signals.openRate * 100).toInt()
                    val rowShape = segmentedShape(segmentedPositionFor(idx, visibleOpenRateApps.size))
                    Surface(
                        shape = rowShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .clickable { onOpenAppDetail(app.id) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIconBadge(
                                iconKey = app.iconKey,
                                color = app.color,
                                size = 34.dp,
                                packageName = app.id,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = app.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "$ratePct% opened",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                ExpressiveWavyProgress(
                                    progress = app.signals.openRate.coerceIn(0f, 1f),
                                    color = app.color,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    strokeWidth = 3.2.dp,
                                    amplitude = 1.9.dp,
                                )
                            }
                        }
                    }
                }
                if (openRateApps.size > 8) {
                    TextButton(
                        onClick = { showAllApps = !showAllApps },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 6.dp)
                            .testTag("insights_toggle_all_apps"),
                    ) {
                        Text(if (showAllApps) "Show fewer" else "Show all ${openRateApps.size} apps")
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun WeeklyBarChart(
    stats: List<DailyStat>,
    allowedColor: androidx.compose.ui.graphics.Color,
    heldColor: androidx.compose.ui.graphics.Color,
) {
    val maxVal = remember(stats) {
        stats.maxOfOrNull { maxOf(it.allowed, it.held) }?.coerceAtLeast(10) ?: 10
    }
    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
        ) {
            if (stats.isEmpty()) return@Canvas
            val groupWidth = size.width / stats.size
            val barWidth = (groupWidth * 0.28f).coerceAtMost(28f)
            val gap = barWidth * 0.28f

            stats.forEachIndexed { idx, stat ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val allowedH = (stat.allowed.toFloat() / maxVal) * (size.height - 12f)
                val heldH = (stat.held.toFloat() / maxVal) * (size.height - 12f)

                drawRoundRect(
                    color = allowedColor,
                    topLeft = Offset(centerX - barWidth - gap / 2f, size.height - allowedH),
                    size = Size(barWidth, allowedH),
                    cornerRadius = CornerRadius(10f, 10f),
                )
                drawRoundRect(
                    color = heldColor,
                    topLeft = Offset(centerX + gap / 2f, size.height - heldH),
                    size = Size(barWidth, heldH),
                    cornerRadius = CornerRadius(10f, 10f),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            stats.forEach { stat ->
                Text(
                    text = stat.dayLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}
