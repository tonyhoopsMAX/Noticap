package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppMode
import com.example.data.AppsFilter
import com.example.data.CapPreset
import com.example.data.LimitWindow
import com.example.data.ManagedApp
import com.example.data.NotiCapUiState
import com.example.ui.components.AppIconBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExpressiveSearchPill
import com.example.ui.components.ExpressiveWavyProgress
import com.example.ui.components.LocalCalmMode
import com.example.ui.components.ModePill
import com.example.ui.components.PermissionAlertBanner
import com.example.ui.components.SegmentedPosition
import com.example.ui.components.TemporaryPassSheet
import com.example.ui.components.segmentedPositionFor
import com.example.ui.components.segmentedShape
import com.example.ui.components.wobbleShape
import com.example.ui.theme.LocalSemanticColors

private enum class AppsSort(val label: String) {
    NOISIEST("Noisiest"),
    NAME("A–Z"),
    MOST_USED("Most used"),
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppsScreen(
    state: NotiCapUiState,
    onSearchChange: (String) -> Unit,
    onFilterChange: (AppsFilter) -> Unit,
    onOpenAppDetail: (String) -> Unit,
    onToggleBulkSelect: (String) -> Unit,
    onClearBulkSelection: () -> Unit,
    onApplyBulkRule: (AppMode, Int, LimitWindow) -> Unit,
    onGrantTempPass: (pkg: String, untilMs: Long) -> Unit = { _, _ -> },
    onApplyPreset: (CapPreset) -> Unit = {},
    onSyncApps: () -> Unit = {},
    onFixService: () -> Unit = {},
) {
    val haptics = LocalHapticFeedback.current
    val calmMode = LocalCalmMode.current
    var bulkModeActive by remember { mutableStateOf(false) }
    var showBulkDialog by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf(AppsSort.NOISIEST) }
    var passTargetApp by remember { mutableStateOf<ManagedApp?>(null) }

    val inSelectMode = bulkModeActive || state.selectedAppIdsForBulk.isNotEmpty()

    val filterCounts = remember(state.apps) {
        mapOf(
            AppsFilter.ALL to state.apps.size,
            AppsFilter.LIMITED to state.apps.count {
                it.mode == AppMode.MANUAL || it.mode == AppMode.AUTO || it.mode == AppMode.FIRST_THEN_HOLD
            },
            AppsFilter.AUTO to state.apps.count { it.mode == AppMode.AUTO },
            AppsFilter.UNLIMITED to state.apps.count { it.mode == AppMode.UNLIMITED },
        )
    }

    val filteredApps = remember(state.apps, state.searchQuery, state.appsFilter, sortMode) {
        val base = state.apps.filter { app ->
            val matchesQuery = state.searchQuery.isBlank() ||
                app.name.contains(state.searchQuery, ignoreCase = true) ||
                app.category.label.contains(state.searchQuery, ignoreCase = true)
            val matchesFilter = when (state.appsFilter) {
                AppsFilter.ALL -> true
                AppsFilter.LIMITED -> app.mode == AppMode.MANUAL || app.mode == AppMode.AUTO || app.mode == AppMode.FIRST_THEN_HOLD
                AppsFilter.AUTO -> app.mode == AppMode.AUTO
                AppsFilter.UNLIMITED -> app.mode == AppMode.UNLIMITED
            }
            matchesQuery && matchesFilter
        }
        when (sortMode) {
            AppsSort.NOISIEST -> base.sortedByDescending { it.heldToday + it.allowedToday }
            AppsSort.NAME -> base.sortedBy { it.name.lowercase() }
            AppsSort.MOST_USED -> base.sortedByDescending { it.usageProgress }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "Apps",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${state.apps.size} monitored · ${state.apps.count { it.mode != AppMode.UNLIMITED }} capped",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (!calmMode) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSyncApps()
                        },
                        modifier = Modifier.testTag("sync_apps_button"),
                    ) {
                        Icon(imageVector = Icons.Rounded.Refresh, contentDescription = "Sync installed apps")
                    }
                    TextButton(
                        onClick = {
                            if (inSelectMode) {
                                bulkModeActive = false
                                onClearBulkSelection()
                            } else {
                                bulkModeActive = true
                            }
                        },
                        modifier = Modifier.testTag("bulk_select_toggle"),
                    ) {
                        Icon(
                            imageVector = if (inSelectMode) Icons.Rounded.Close else Icons.Outlined.Checklist,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (inSelectMode) "Cancel" else "Select")
                    }
                }
            }
        }

        if (!state.listenerPermissionGranted) {
            item(key = "apps_missing_listener") {
                PermissionAlertBanner(
                    title = "Rules paused — Notification Access is off",
                    reason = "Your per-app caps are saved, but NotiCap can't apply them until Notification Access is enabled.",
                    actionLabel = "Enable Notification Access",
                    onAction = onFixService,
                )
            }
        }

        item {
            AnimatedVisibility(visible = inSelectMode) {
                Surface(
                    shape = wobbleShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${state.selectedAppIdsForBulk.size} selected",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                            )
                            TextButton(
                                onClick = {
                                    filteredApps.forEach { app ->
                                        if (app.id !in state.selectedAppIdsForBulk) {
                                            onToggleBulkSelect(app.id)
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("bulk_select_all_button"),
                            ) {
                                Text(text = "Select all (${filteredApps.size})", maxLines = 1, softWrap = false)
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { showBulkDialog = true },
                            enabled = state.selectedAppIdsForBulk.isNotEmpty(),
                            shape = wobbleShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("bulk_edit_button"),
                        ) {
                            Text("Edit rule", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        if (!inSelectMode && state.searchQuery.isBlank()) {
            item(key = "apps_presets_strip") {
                Column(
                    modifier = Modifier.padding(bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Quick presets",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Banking & 2FA stay Unlimited",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CapPreset.entries.forEach { preset ->
                            val active = state.activePreset == preset
                            FilterChip(
                                selected = active,
                                onClick = {
                                    if (!calmMode) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onApplyPreset(preset)
                                },
                                label = {
                                    Text(
                                        text = if (active) "${preset.label} ✓" else preset.label,
                                        maxLines = 1,
                                    )
                                },
                                modifier = Modifier.testTag("preset_${preset.name.lowercase()}"),
                            )
                        }
                    }
                }
            }
        }

        item {
            ExpressiveSearchPill(
                query = state.searchQuery,
                onQueryChange = onSearchChange,
                placeholder = "Search apps or categories",
                modifier = Modifier
                    .padding(bottom = 10.dp)
                    .testTag("apps_search_input"),
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = false,
                    onClick = {
                        val entries = AppsSort.entries
                        sortMode = entries[(sortMode.ordinal + 1) % entries.size]
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Sort,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text(sortMode.label) },
                    modifier = Modifier.testTag("sort_${sortMode.name.lowercase()}"),
                )
                AppsFilter.entries.forEach { filter ->
                    val count = filterCounts[filter] ?: 0
                    FilterChip(
                        selected = state.appsFilter == filter,
                        onClick = { onFilterChange(filter) },
                        label = { Text("${filter.label} ($count)") },
                        modifier = Modifier.testTag("filter_${filter.name.lowercase()}"),
                    )
                }
            }
        }

        if (filteredApps.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No matching apps",
                    subtitle = "Try another filter or clear your search query.",
                )
            }
        } else {
            itemsIndexed(filteredApps, key = { _, app -> app.id }) { idx, app ->
                val isSelected = app.id in state.selectedAppIdsForBulk
                AppRowCard(
                    app = app,
                    position = segmentedPositionFor(idx, filteredApps.size),
                    inSelectMode = inSelectMode,
                    isSelected = isSelected,
                    modifier = Modifier.animateItem(),
                    onClick = {
                        if (inSelectMode) onToggleBulkSelect(app.id) else onOpenAppDetail(app.id)
                    },
                    onLongClick = {
                        if (!calmMode) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        bulkModeActive = true
                        onToggleBulkSelect(app.id)
                    },
                    onOpenTempPass = { passTargetApp = app },
                )
            }
        }
    }

    if (showBulkDialog) {
        BulkEditDialog(
            count = state.selectedAppIdsForBulk.size,
            defaultLimit = state.globalDefaultLimit,
            defaultWindow = state.globalDefaultWindow,
            onDismiss = { showBulkDialog = false },
            onApply = { mode, limit, window ->
                onApplyBulkRule(mode, limit, window)
                bulkModeActive = false
                showBulkDialog = false
            },
        )
    }

    val target = passTargetApp
    if (target != null) {
        TemporaryPassSheet(
            app = target,
            onDismiss = { passTargetApp = null },
            onGrantPassUntil = { untilMs -> onGrantTempPass(target.id, untilMs) },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppRowCard(
    app: ManagedApp,
    position: SegmentedPosition,
    inSelectMode: Boolean,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenTempPass: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val atCap = app.mode != AppMode.UNLIMITED && app.usedInWindow >= app.effectiveLimit
    val shape = segmentedShape(position)
    Surface(
        shape = shape,
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        tonalElevation = if (isSelected) 2.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("app_row_${app.id}"),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (inSelectMode) {
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                    contentDescription = if (isSelected) "Selected" else "Not selected",
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
            }

            AppIconBadge(
                iconKey = app.iconKey,
                color = app.color,
                size = 44.dp,
                packageName = app.id,
            )
            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = app.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    if (app.isTempPassActive) {
                        Surface(
                            color = semantic.allowedContainer,
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = "Pass ON",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.onAllowedContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    ModePill(mode = app.mode)
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = when {
                            app.mode == AppMode.UNLIMITED -> "Never held · ${app.allowedToday} today"
                            app.mode == AppMode.FIRST_THEN_HOLD -> "1st per chat / ${app.window.shortLabel}"
                            else -> "${app.usedInWindow} / ${app.limit} per ${app.window.shortLabel}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (atCap) semantic.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (app.heldToday > 0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${app.heldToday} held",
                            style = MaterialTheme.typography.labelSmall,
                            color = semantic.held,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                ExpressiveWavyProgress(
                    progress = app.usageProgress,
                    color = when {
                        app.isTempPassActive -> semantic.allowed
                        app.mode == AppMode.UNLIMITED -> semantic.allowed
                        atCap -> semantic.warning
                        else -> MaterialTheme.colorScheme.primary
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    strokeWidth = 3.2.dp,
                    amplitude = 2.dp,
                )
            }

            if (!inSelectMode && app.mode != AppMode.UNLIMITED) {
                IconButton(
                    onClick = onOpenTempPass,
                    modifier = Modifier.testTag("app_row_pass_${app.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Timer,
                        contentDescription = "Temporary Pass for ${app.name}",
                        tint = if (app.isTempPassActive) semantic.allowed else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(8.dp))
            }
        }
    }
}

@Composable
private fun BulkEditDialog(
    count: Int,
    defaultLimit: Int,
    defaultWindow: LimitWindow,
    onDismiss: () -> Unit,
    onApply: (AppMode, Int, LimitWindow) -> Unit,
) {
    var mode by remember { mutableStateOf(AppMode.MANUAL) }
    var limit by remember { mutableIntStateOf(defaultLimit) }
    var window by remember { mutableStateOf(defaultWindow) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit $count apps") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AppMode.entries.forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m.label) },
                        )
                    }
                }
                if (mode != AppMode.UNLIMITED && mode != AppMode.FIRST_THEN_HOLD) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        IconButton(onClick = { if (limit > 0) limit-- }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease limit")
                        }
                        Text(text = "$limit", style = MaterialTheme.typography.headlineSmall)
                        IconButton(onClick = { if (limit < 100) limit++ }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase limit")
                        }
                    }
                }
                if (mode != AppMode.UNLIMITED) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LimitWindow.entries.forEach { w ->
                            FilterChip(
                                selected = window == w,
                                onClick = { window = w },
                                label = { Text(w.label) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onApply(mode, limit, window) }) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
