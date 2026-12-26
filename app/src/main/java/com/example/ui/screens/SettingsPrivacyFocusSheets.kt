package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoDelete
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.NotiCapUiState
import com.example.ui.components.ExpressiveSectionLabel
import com.example.ui.components.SegmentedPosition
import com.example.ui.components.segmentedShape
import com.example.ui.components.wobbleShape
import com.example.util.BiometricLockHelper
import com.example.util.FocusAndStreakManager
import com.example.work.DigestScheduler
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InboxPrivacySheetContent(
    state: NotiCapUiState,
    onSetDigestConfig: (enabled: Boolean, timesCsv: String) -> Unit,
    onSendDigestPreview: () -> Unit,
    onSetInboxLock: (Boolean) -> Unit,
    onSetAutoPurgeDays: (Int) -> Unit,
) {
    val context = LocalContext.current
    val canBiometric = remember(context) { BiometricLockHelper.canAuthenticate(context) }
    val slots = remember(state.digestTimesCsv) { DigestScheduler.parseDigestSlots(state.digestTimesCsv) }
    var showAddSlotDialog by remember { mutableStateOf(false) }

    Text(
        text = "Inbox Digests, Lock & Auto-Purge",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )

    // Scheduled Digests
    Surface(
        shape = segmentedShape(SegmentedPosition.TOP),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Scheduled held digests", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "One combined summary at your chosen times instead of manual checking",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = state.digestEnabled,
                    onCheckedChange = { enabled ->
                        onSetDigestConfig(enabled, state.digestTimesCsv.ifBlank { "13:00,18:00" })
                    },
                    modifier = Modifier.testTag("digest_enabled_switch"),
                )
            }

            ExpressiveSectionLabel("Digest delivery times")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                slots.forEach { (hour, min) ->
                    val formatted = DigestScheduler.formatSlot(hour, min)
                    InputChip(
                        selected = true,
                        onClick = {
                            if (slots.size > 1) {
                                val nextCsv = slots.filterNot { it.first == hour && it.second == min }
                                    .joinToString(",") { DigestScheduler.formatSlot(it.first, it.second) }
                                onSetDigestConfig(state.digestEnabled, nextCsv)
                            }
                        },
                        label = { Text(formatted) },
                        trailingIcon = if (slots.size > 1) {
                            { Icon(Icons.Rounded.Close, contentDescription = "Remove $formatted", modifier = Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier.testTag("digest_slot_$formatted"),
                    )
                }
                OutlinedButton(
                    onClick = { showAddSlotDialog = true },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("digest_add_slot_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add time")
                }
            }

            FilledTonalButton(
                onClick = onSendDigestPreview,
                shape = wobbleShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("digest_preview_button"),
            ) {
                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Send preview digest now", maxLines = 1, softWrap = false)
            }
        }
    }

    // Biometric Inbox Lock
    Surface(
        shape = segmentedShape(SegmentedPosition.MIDDLE),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Fingerprint,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Biometric Inbox Lock", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (canBiometric) {
                            "Require fingerprint, face, or device PIN to read Held Inbox"
                        } else {
                            "Set up a device screen lock or fingerprint in Android Settings first"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = state.inboxLockEnabled,
                onCheckedChange = { wantEnable ->
                    if (wantEnable && !canBiometric) return@Switch
                    onSetInboxLock(wantEnable)
                },
                enabled = canBiometric || state.inboxLockEnabled,
                modifier = Modifier.testTag("inbox_lock_switch"),
            )
        }
    }

    // Auto-Purge
    Surface(
        shape = segmentedShape(SegmentedPosition.BOTTOM),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.AutoDelete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Auto-purge unpinned held alerts", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Pinned items are always kept safe",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(0 to "Off", 7 to "7 days", 14 to "14 days", 30 to "30 days").forEach { (days, label) ->
                    FilterChip(
                        selected = state.autoPurgeDays == days,
                        onClick = { onSetAutoPurgeDays(days) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("auto_purge_$days"),
                    )
                }
            }
        }
    }

    if (showAddSlotDialog) {
        var newHour by remember { mutableIntStateOf(9) }
        var newMinute by remember { mutableIntStateOf(0) }
        AlertDialog(
            onDismissRequest = { showAddSlotDialog = false },
            title = { Text("Add digest time") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Selected time: ${DigestScheduler.formatSlot(newHour, newMinute)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Hour")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { newHour = (newHour + 23) % 24 }) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease hour")
                            }
                            Text("%02d".format(newHour), style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = { newHour = (newHour + 1) % 24 }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase hour")
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Minute")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { newMinute = (newMinute + 45) % 60 }) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease minute")
                            }
                            Text("%02d".format(newMinute), style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = { newMinute = (newMinute + 15) % 60 }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase minute")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val added = DigestScheduler.formatSlot(newHour, newMinute)
                        val combined = (slots.map { DigestScheduler.formatSlot(it.first, it.second) } + added)
                            .distinct()
                            .sorted()
                            .joinToString(",")
                        onSetDigestConfig(true, combined)
                        showAddSlotDialog = false
                    },
                ) {
                    Text("Save time")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddSlotDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun FocusCalmSheetContent(
    state: NotiCapUiState,
    onSetRecurringFocus: (enabled: Boolean, daysCsv: String, startMin: Int, endMin: Int) -> Unit,
    onSetCalmMode: (Boolean) -> Unit,
    onSetRepeatBreakthrough: (Boolean) -> Unit,
    onPinHomeWidget: () -> Unit,
) {
    val activeDays = remember(state.recurringFocusDaysCsv) {
        FocusAndStreakManager.parseDaysCsv(state.recurringFocusDaysCsv)
    }
    val orderedWeekdays = listOf(
        Calendar.MONDAY to "M",
        Calendar.TUESDAY to "T",
        Calendar.WEDNESDAY to "W",
        Calendar.THURSDAY to "T",
        Calendar.FRIDAY to "F",
        Calendar.SATURDAY to "S",
        Calendar.SUNDAY to "S",
    )

    Text(
        text = "Recurring Focus, Calm Mode & Controls",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )

    // Recurring Focus Schedule
    Surface(
        shape = segmentedShape(SegmentedPosition.TOP),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Recurring Focus schedule", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (state.recurringFocusActiveNow) {
                                "Active right now · Exceptions & alarms still pass"
                            } else {
                                "Automatically hold non-essential alerts on chosen days"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = state.recurringFocusEnabled,
                    onCheckedChange = { enabled ->
                        onSetRecurringFocus(
                            enabled,
                            state.recurringFocusDaysCsv.ifBlank { "2,3,4,5,6" },
                            state.recurringFocusStartMinutes,
                            state.recurringFocusEndMinutes,
                        )
                    },
                    modifier = Modifier.testTag("recurring_focus_switch"),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                orderedWeekdays.forEach { (calDay, label) ->
                    val selected = calDay in activeDays
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val next = activeDays.toMutableSet().apply {
                                if (!add(calDay)) remove(calDay)
                            }
                            if (next.isNotEmpty()) {
                                onSetRecurringFocus(
                                    state.recurringFocusEnabled,
                                    next.sorted().joinToString(","),
                                    state.recurringFocusStartMinutes,
                                    state.recurringFocusEndMinutes,
                                )
                            }
                        },
                        label = { Text(label) },
                        modifier = Modifier.testTag("recurring_day_$calDay"),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Starts ${FocusAndStreakManager.formatMinutesOfDay(state.recurringFocusStartMinutes)}",
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            val next = (state.recurringFocusStartMinutes - 30 + 1440) % 1440
                            onSetRecurringFocus(
                                state.recurringFocusEnabled,
                                state.recurringFocusDaysCsv,
                                next,
                                state.recurringFocusEndMinutes,
                            )
                        },
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Earlier start")
                    }
                    IconButton(
                        onClick = {
                            val next = (state.recurringFocusStartMinutes + 30) % 1440
                            onSetRecurringFocus(
                                state.recurringFocusEnabled,
                                state.recurringFocusDaysCsv,
                                next,
                                state.recurringFocusEndMinutes,
                            )
                        },
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Later start")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Ends ${FocusAndStreakManager.formatMinutesOfDay(state.recurringFocusEndMinutes)}",
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            val next = (state.recurringFocusEndMinutes - 30 + 1440) % 1440
                            onSetRecurringFocus(
                                state.recurringFocusEnabled,
                                state.recurringFocusDaysCsv,
                                state.recurringFocusStartMinutes,
                                next,
                            )
                        },
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Earlier end")
                    }
                    IconButton(
                        onClick = {
                            val next = (state.recurringFocusEndMinutes + 30) % 1440
                            onSetRecurringFocus(
                                state.recurringFocusEnabled,
                                state.recurringFocusDaysCsv,
                                state.recurringFocusStartMinutes,
                                next,
                            )
                        },
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Later end")
                    }
                }
            }
        }
    }

    // Calm Mode
    Surface(
        shape = segmentedShape(SegmentedPosition.MIDDLE),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Spa,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Calm Mode (sensory-friendly)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Reduces UI animations, settles waves, and silences haptics & chimes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = state.calmModeEnabled,
                onCheckedChange = onSetCalmMode,
                modifier = Modifier.testTag("calm_mode_switch"),
            )
        }
    }

    // Repeat Breakthrough global default
    Surface(
        shape = segmentedShape(SegmentedPosition.MIDDLE),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Repeat,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Repeat breakthrough safety", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "If the same sender messages 3+ times in 10 min, let it through caps",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = state.repeatBreakthroughEnabled,
                onCheckedChange = onSetRepeatBreakthrough,
                modifier = Modifier.testTag("repeat_breakthrough_global_switch"),
            )
        }
    }

    // Pin Widget & Quick Tile Info
    Surface(
        shape = segmentedShape(SegmentedPosition.BOTTOM),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Widgets,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Quick Settings Tile & Home Widget", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Start 30m Focus or Pause Caps from your Android Quick Settings shade or home screen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            FilledTonalButton(
                onClick = onPinHomeWidget,
                shape = wobbleShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("pin_widget_button"),
            ) {
                Icon(Icons.Outlined.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Pin NotiCap Home Widget", maxLines = 1, softWrap = false)
            }
        }
    }
}
