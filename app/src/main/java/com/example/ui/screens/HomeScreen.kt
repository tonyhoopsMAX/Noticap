package com.example.ui.screens

import androidx.compose.animation.animateContentSize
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
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppMode
import com.example.data.ManagedApp
import com.example.data.NotiCapUiState
import com.example.ui.components.AppIconBadge
import com.example.ui.components.ExpressiveWavyProgress
import com.example.ui.components.LocalCalmMode
import com.example.ui.components.PermissionAlertBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedPosition
import com.example.ui.components.segmentedPositionFor
import com.example.ui.components.segmentedShape
import com.example.ui.components.springyClickable
import com.example.ui.components.wobbleShape
import com.example.ui.theme.LocalSemanticColors
import com.example.util.DailyQuote
import com.example.util.DeviceIntegration
import com.example.util.FocusAndStreakManager
import com.example.util.LocalAppStrings

@Composable
fun HomeScreen(
    state: NotiCapUiState,
    countdownText: String,
    onToggleMaster: (Boolean) -> Unit,
    onStartFocus: (Int) -> Unit,
    onStopFocus: () -> Unit,
    onFixService: () -> Unit,
    onOpenNotificationAccess: () -> Unit = onFixService,
    onRequestPostNotifPermission: () -> Unit = {},
    onOpenBatterySettings: () -> Unit = {},
    onOpenAppDetail: (String) -> Unit,
    onViewHeld: () -> Unit,
    onOpenRuleTester: () -> Unit = {},
    onRunHealthCheck: () -> Unit = {},
    onExtendFocus: () -> Unit = {},
    onRefreshQuote: () -> Unit = {},
    onOpenInsights: () -> Unit = {},
) {
    val semantic = LocalSemanticColors.current
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    val calmMode = LocalCalmMode.current
    var showFocusPicker by remember { mutableStateOf(false) }

    val noisiestApps = remember(state.apps) {
        state.apps.sortedByDescending { it.heldToday + it.allowedToday }.take(5)
    }
    val cappedAppsCount = remember(state.apps) {
        state.apps.count { it.mode != AppMode.UNLIMITED }
    }
    val totalToday = (state.totalAllowedToday + state.totalHeldRecordedToday).coerceAtLeast(1)
    val heldShare = state.totalHeldRecordedToday.toFloat() / totalToday.toFloat()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header + Master Toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NotiCap",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        text = when {
                            !state.listenerPermissionGranted -> "Notification access off · not protecting"
                            !state.serviceRunning -> "Listener stopped · tap Fix below"
                            !state.masterEnabled -> "Protection paused · all alerts pass"
                            state.recurringFocusActiveNow -> "Recurring Focus active · exceptions allowed"
                            else -> "$cappedAppsCount apps capped · extras held privately"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = when {
                            !state.listenerPermissionGranted || !state.serviceRunning -> MaterialTheme.colorScheme.error
                            !state.masterEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
                            else -> semantic.allowed
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (state.masterEnabled) semantic.allowedContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                    ) {
                        Text(
                            text = if (state.masterEnabled) "ON" else "OFF",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (state.masterEnabled) semantic.onAllowedContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Switch(
                            checked = state.masterEnabled,
                            onCheckedChange = {
                                if (!calmMode) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleMaster(it)
                            },
                            modifier = Modifier.testTag("master_toggle"),
                        )
                    }
                }
            }
        }

        // Critical Permission & Service Health Alerts
        if (!state.listenerPermissionGranted) {
            item(key = "home_missing_listener") {
                PermissionAlertBanner(
                    title = "Notification Access is off",
                    reason = "NotiCap can't read, cap, or hold notifications because this setting hasn't been enabled. Turn it ON so the app can run.",
                    actionLabel = "Enable Notification Access",
                    onAction = onFixService,
                    modifier = Modifier.testTag("fix_service_button"),
                )
            }
        } else if (!state.serviceRunning) {
            item(key = "home_listener_stopped") {
                PermissionAlertBanner(
                    title = "Listener stopped by Android",
                    reason = "Android didn't bind NotiCap yet (common after an update or battery optimization). Tap Restart listener, or open Notification Access settings to toggle NotiCap Off & On.",
                    actionLabel = "Restart listener",
                    onAction = onFixService,
                    secondaryActionLabel = "Open Notification Access settings",
                    onSecondaryAction = onOpenNotificationAccess,
                    modifier = Modifier.testTag("fix_service_button"),
                )
            }
        }
        if (!state.postNotifPermissionGranted) {
            item(key = "home_missing_post_notif") {
                PermissionAlertBanner(
                    title = "Post notifications permission is off",
                    reason = "Quiet digests, snooze wakeups, and live Health Check probes need notification permission.",
                    actionLabel = "Allow notifications",
                    onAction = onRequestPostNotifPermission,
                    modifier = Modifier.testTag("fix_post_notif_button"),
                )
            }
        }

        // Hero Summary: Allowed vs Held
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = when {
                                state.effectiveFestivalTheme != com.example.util.FestivalThemeId.NORMAL ->
                                    "${state.effectiveFestivalTheme.label} · Caps & Held Inbox"
                                else -> "Caps & private Held inbox"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = semantic.exceptionContainer,
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = semantic.onExceptionContainer,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${state.allowedExceptionsToday} exceptions passed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semantic.onExceptionContainer,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MetricTile(
                            value = "${state.totalAllowedToday}",
                            label = "In status bar",
                            accent = semantic.allowed,
                            bg = semantic.allowedContainer,
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            value = "${state.totalHeldRecordedToday}",
                            label = "Saved in Held",
                            accent = semantic.held,
                            bg = semantic.heldContainer,
                            modifier = Modifier
                                .weight(1f)
                                .springyClickable(onClick = onViewHeld),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${(heldShare * 100).toInt()}% held silently",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                            Text(
                                text = "${state.totalHeldToday} waiting in Held",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        ExpressiveWavyProgress(
                            progress = heldShare,
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = semantic.allowedContainer,
                        )
                    }
                }
            }
        }

        // Daily quote
        item(key = "home_daily_quote") {
            DailyQuoteCard(
                quote = state.dailyQuote,
                isRefreshing = state.isFetchingQuote,
                label = strings.dailyQuoteLabel,
                badgeText = if (state.dailyQuote.isLive) strings.onlineTag else strings.offlineTag,
                onRefresh = {
                    if (!calmMode) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onRefreshQuote()
                },
            )
        }

        // Focus Now + Recurring Focus card
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = if (state.isFocusActive) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (state.isFocusActive) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.secondaryContainer,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DoNotDisturbOn,
                                contentDescription = null,
                                tint = if (state.isFocusActive) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    state.focusSecondsRemaining > 0 -> "Focus session active"
                                    state.recurringFocusActiveNow -> "Scheduled Focus active"
                                    else -> strings.focusNow
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (state.isFocusActive) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = when {
                                    state.isFocusActive -> "Designed to let calls, alarms, VIPs & detected OTPs through"
                                    state.recurringFocusEnabled -> {
                                        val s = FocusAndStreakManager.formatMinutesOfDay(state.recurringFocusStartMinutes)
                                        val e = FocusAndStreakManager.formatMinutesOfDay(state.recurringFocusEndMinutes)
                                        "Auto schedule: $s – $e · or start a quick session"
                                    }
                                    else -> "Pause non-essential alerts for 15, 30, or 60 min"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (state.isFocusActive) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (state.focusSecondsRemaining > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = countdownText,
                                    style = MaterialTheme.typography.displaySmallMono(),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = {
                                        if (!calmMode) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onExtendFocus()
                                    },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("focus_extend_button"),
                                ) {
                                    Text("+15m")
                                }
                                Button(
                                    onClick = {
                                        if (!calmMode) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onStopFocus()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        contentColor = MaterialTheme.colorScheme.primaryContainer,
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("focus_stop_button"),
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("End")
                                }
                            }
                        }
                    } else if (showFocusPicker) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(15, 30, 60).forEach { mins ->
                                FilledTonalButton(
                                    onClick = {
                                        if (!calmMode) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onStartFocus(mins)
                                        showFocusPicker = false
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("focus_${mins}_button"),
                                ) {
                                    Text("${mins}m")
                                }
                            }
                        }
                    } else {
                        Button(
                            onClick = { showFocusPicker = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("focus_now_button"),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.startFocus)
                        }
                    }
                }
            }
        }

        // Health Check + One-Tap Live Test Probe + Battery Banner
        item(key = "home_health_check") {
            val batteryMissing = !state.checklist.batteryNoRestrictions
            val listenerBad = !state.listenerPermissionGranted || !state.serviceRunning
            val hasWarning = batteryMissing || listenerBad
            val report = state.healthCheckReport

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (hasWarning) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth().testTag("home_health_check_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (hasWarning) MaterialTheme.colorScheme.error
                                    else semantic.allowedContainer,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (hasWarning) Icons.Outlined.ErrorOutline else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (hasWarning) MaterialTheme.colorScheme.onError else semantic.allowed,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Health check",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (hasWarning) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (batteryMissing) {
                                    DeviceIntegration.strictOemAdvice(state.hyperOsProfile)
                                } else {
                                    report.summary
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (hasWarning) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Live status chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        HealthChip(
                            label = if (state.serviceRunning && state.listenerPermissionGranted) "Listener ON" else "Listener OFF",
                            healthy = state.serviceRunning && state.listenerPermissionGranted,
                        )
                        HealthChip(
                            label = if (state.batteryUnrestricted) "Battery Unrestricted" else "Battery Restricted",
                            healthy = state.batteryUnrestricted,
                        )
                        HealthChip(
                            label = if (state.postNotifPermissionGranted) "Alerts Allowed" else "Alerts Blocked",
                            healthy = state.postNotifPermissionGranted,
                        )
                        if (report.probeSucceeded == true && report.probeLatencyMs != null) {
                            HealthChip(label = "Probe ${report.probeLatencyMs}ms", healthy = true)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onRunHealthCheck,
                            enabled = !state.isTestingListener,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_health_probe_button"),
                        ) {
                            if (state.isTestingListener) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Outlined.HealthAndSafety, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.isTestingListener) "Testing…" else "Test listener",
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        if (batteryMissing) {
                            Button(
                                onClick = onOpenBatterySettings,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError,
                                ),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("home_fix_battery_button"),
                            ) {
                                Text("Unrestrict", maxLines = 1, softWrap = false)
                            }
                        } else {
                            OutlinedButton(
                                onClick = onOpenRuleTester,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("home_test_rules_button"),
                            ) {
                                Icon(Icons.Outlined.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Rule sim", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        // Pending Auto Suggestions quick callout
        if (state.pendingSuggestionsCount > 0) {
            item {
                Surface(
                    shape = wobbleShape(18.dp),
                    color = semantic.exceptionContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(wobbleShape(18.dp))
                        .clickable(onClick = onOpenInsights),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = semantic.exception,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "${state.pendingSuggestionsCount} Auto suggestions waiting in Insights",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = semantic.onExceptionContainer,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Open Insights",
                            tint = semantic.onExceptionContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Noisiest Apps Today
        item {
            SectionHeader(
                title = "Noisiest apps today",
                subtitle = "Tap any app to adjust its limit or mode",
            )
        }

        if (noisiestApps.isNotEmpty()) {
            item(key = "home_noisiest_group") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    noisiestApps.forEachIndexed { idx, app ->
                        NoisyAppRow(
                            app = app,
                            position = segmentedPositionFor(idx, noisiestApps.size),
                            onClick = { onOpenAppDetail(app.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthChip(label: String, healthy: Boolean) {
    val semantic = LocalSemanticColors.current
    Surface(
        color = if (healthy) semantic.allowedContainer else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (healthy) semantic.onAllowedContainer else MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun MetricTile(
    value: String,
    label: String,
    accent: androidx.compose.ui.graphics.Color,
    bg: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = wobbleShape(18.dp),
        color = bg,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.displayMedium,
                color = accent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NoisyAppRow(
    app: ManagedApp,
    position: SegmentedPosition,
    onClick: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    Surface(
        shape = segmentedShape(position),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(segmentedShape(position))
            .clickable(onClick = onClick)
            .testTag("noisy_app_${app.id}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIconBadge(
                iconKey = app.iconKey,
                color = app.color,
                size = 42.dp,
                packageName = app.id,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${app.allowedToday} allowed · ${app.heldToday} held",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                color = if (app.heldToday > 0) semantic.heldContainer else semantic.allowedContainer,
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(
                    text = app.ruleLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (app.heldToday > 0) semantic.onHeldContainer else semantic.onAllowedContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open ${app.name}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun DailyQuoteCard(
    quote: DailyQuote,
    isRefreshing: Boolean,
    label: String,
    badgeText: String,
    onRefresh: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_daily_quote_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        color = if (quote.isLive) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (quote.isLive) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    modifier = Modifier.testTag("refresh_quote_button"),
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh daily quote",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            Text(
                text = "\u201C${quote.text}\u201D",
                style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(end = 10.dp),
            )
            Text(
                text = "\u2014 ${quote.author}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 10.dp),
            )
        }
    }
}

@Composable
private fun androidx.compose.material3.Typography.displaySmallMono() = headlineMedium.copy(
    fontFamily = labelMedium.fontFamily,
    fontWeight = FontWeight.Bold,
)
