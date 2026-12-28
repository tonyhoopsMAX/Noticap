package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.CapPreset
import com.example.data.HyperOsProfile
import com.example.data.LimitWindow
import com.example.data.NotiCapUiState
import com.example.ui.components.ExpressiveSectionLabel
import com.example.ui.components.ExpressiveSettingRow
import com.example.ui.components.ExpressiveSettingSwitchRow
import com.example.ui.components.SegmentedPosition
import com.example.ui.theme.AppFontStyle
import com.example.ui.theme.LocalSemanticColors
import com.example.util.AppLanguage
import com.example.util.DeviceIntegration
import com.example.util.LocalAppStrings

@Composable
fun SettingsScreen(
    state: NotiCapUiState,
    onUpdateGlobalDefault: (Int, LimitWindow) -> Unit,
    onApplyGlobalToManual: () -> Unit,
    onApplyPreset: (CapPreset) -> Unit,
    onSetRepeatBreakthrough: (Boolean) -> Unit,
    onSetAutoPurgeDays: (Int) -> Unit,
    onSetHyperOsProfile: (HyperOsProfile) -> Unit,
    onToggleChecklist: (String) -> Unit,
    onRequestPostNotifPermission: () -> Unit,
    onOpenOemBatterySaver: () -> Unit,
    onOpenRuleTester: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPlans: () -> Unit = {},
    onSetSmartDigest: (Boolean) -> Unit = {},
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    onOpenLady: () -> Unit = {},
    onOpenShizuku: () -> Unit = {},
    onOpenAppVersion: () -> Unit = {},
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onSelectFontStyle: (AppFontStyle) -> Unit = {},
) {
    val semantic = LocalSemanticColors.current
    val strings = LocalAppStrings.current
    var activeSheet by rememberSaveable { mutableStateOf<SettingsSheetType?>(null) }

    val checklistDone = state.checklist.completedCount(state.hyperOsProfile)
    val checklistTotal = state.checklist.totalCount(state.hyperOsProfile)
    val isListenerStopped = !state.listenerPermissionGranted || !state.serviceRunning
    val hasBatteryWarning = !state.checklist.batteryNoRestrictions ||
        (state.hyperOsProfile.supportsAutostartSetting && !state.checklist.autostartEnabled)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "settings_header") {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        // Loxy AI Troubleshooter & Auto-Fix
        item(key = "settings_lady_card") {
            ExpressiveSettingRow(
                icon = Icons.Rounded.AutoAwesome,
                title = "Loxy AI · Troubleshooter",
                subtitle = "Diagnose broken permissions, listener drops & run safe auto-fixes",
                position = SegmentedPosition.SINGLE,
                iconBg = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.primary,
                badgeText = "AI",
                badgeBg = MaterialTheme.colorScheme.primaryContainer,
                badgeFg = MaterialTheme.colorScheme.primary,
                onClick = onOpenLady,
                modifier = Modifier.testTag("settings_row_lady"),
            )
        }

        // Active Plan & Dev Preview Switcher
        item(key = "settings_plan_card") {
            val ent = state.entitlement
            ExpressiveSettingRow(
                icon = Icons.Outlined.WorkspacePremium,
                title = "Plan: ${ent.activeLabel}",
                subtitle = if (ent.tier.hasUnlimitedApps) {
                    "Unlimited apps · nonstop capping · tap to switch preview tier"
                } else {
                    "${ent.effectiveMaxApps} apps max · 5h/day · ${ent.adsRemainingToday}/3 rewarded ads left"
                },
                position = SegmentedPosition.SINGLE,
                iconBg = semantic.proAmberContainer,
                iconTint = semantic.proAmber,
                badgeText = ent.tier.shortBadge,
                badgeBg = semantic.proAmberContainer,
                badgeFg = semantic.onProAmberContainer,
                onClick = onOpenPlans,
                modifier = Modifier.testTag("settings_row_plans"),
            )
        }

        if (isListenerStopped) {
            item(key = "settings_stopped_alert") {
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Security,
                    title = if (!state.listenerPermissionGranted) {
                        "Notification Access is off"
                    } else {
                        "Filtering service stopped"
                    },
                    subtitle = "Tap to restore filtering so app caps can run.",
                    position = SegmentedPosition.SINGLE,
                    iconBg = MaterialTheme.colorScheme.error,
                    iconTint = MaterialTheme.colorScheme.onError,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    titleColor = MaterialTheme.colorScheme.onErrorContainer,
                    subtitleColor = MaterialTheme.colorScheme.onErrorContainer,
                    badgeText = "Fix",
                    badgeBg = MaterialTheme.colorScheme.error,
                    badgeFg = MaterialTheme.colorScheme.onError,
                    onClick = { onToggleChecklist("notificationAccess") },
                    modifier = Modifier.testTag("settings_urgent_listener_row"),
                )
            }
        }

        // Group 1: Protection & OEM
        item(key = "group_protection") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ExpressiveSectionLabel(title = "Protection & OEM")
                Spacer(modifier = Modifier.height(6.dp))
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Tune,
                    title = "Presets & default cap",
                    subtitle = buildString {
                        state.activePreset?.let { append("${it.label} preset · ") }
                        append("${state.globalDefaultLimit} / ${state.globalDefaultWindow.shortLabel}")
                    },
                    position = SegmentedPosition.TOP,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = { activeSheet = SettingsSheetType.RULES_PRESETS },
                    modifier = Modifier.testTag("settings_row_rules_presets"),
                )
                val (badgeLabel, badgeBg, badgeFg) = when {
                    isListenerStopped -> Triple(
                        "Stopped",
                        MaterialTheme.colorScheme.errorContainer,
                        MaterialTheme.colorScheme.onErrorContainer,
                    )
                    hasBatteryWarning -> Triple(
                        "Check",
                        semantic.warningContainer,
                        semantic.onWarningContainer,
                    )
                    else -> Triple(
                        "Ready",
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Security,
                    title = "Permissions & OEM battery guide",
                    subtitle = "${state.hyperOsProfile.label} · $checklistDone/$checklistTotal checks ready" +
                        if (DeviceIntegration.isStrictChineseOem()) " · Strict battery rules" else "",
                    position = SegmentedPosition.MIDDLE,
                    iconBg = when {
                        isListenerStopped -> MaterialTheme.colorScheme.errorContainer
                        hasBatteryWarning -> semantic.warningContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    iconTint = when {
                        isListenerStopped -> MaterialTheme.colorScheme.error
                        hasBatteryWarning -> semantic.warning
                        else -> MaterialTheme.colorScheme.primary
                    },
                    badgeText = badgeLabel,
                    badgeBg = badgeBg,
                    badgeFg = badgeFg,
                    onClick = { activeSheet = SettingsSheetType.KEEP_ALIVE_OEM },
                    modifier = Modifier.testTag("settings_row_keep_alive"),
                )
                ExpressiveSettingSwitchRow(
                    icon = Icons.Outlined.Security,
                    title = "Repeat breakthrough",
                    subtitle = "Let urgent repeat alerts (3+ in 10 min) break through caps",
                    checked = state.repeatBreakthroughEnabled,
                    onCheckedChange = onSetRepeatBreakthrough,
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                )
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Science,
                    title = "Test filtering rules locally",
                    subtitle = "Simulate incoming alerts, VIPs, and OTPs safely",
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onOpenRuleTester,
                    modifier = Modifier.testTag("open_rule_tester_button"),
                )
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Terminal,
                    title = "Shizuku & elevated pairing",
                    subtitle = buildString {
                        append(state.shizukuMode.label)
                        if (state.shizukuStatus.rootBinaryDetected) append(" · Root detected")
                        else if (state.shizukuStatus.shizukuInstalled) append(" · Shizuku installed")
                        else append(" · Wireless debug or Root")
                    },
                    position = SegmentedPosition.BOTTOM,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.primary,
                    badgeText = if (state.shizukuStatus.rootBinaryDetected) "Root" else if (state.shizukuStatus.shizukuInstalled) "Ready" else "Pair",
                    badgeBg = if (state.shizukuStatus.rootBinaryDetected) semantic.warningContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    badgeFg = if (state.shizukuStatus.rootBinaryDetected) semantic.onWarningContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onOpenShizuku,
                    modifier = Modifier.testTag("settings_row_shizuku"),
                )
            }
        }

        // Group 2: QoL & Longevity
        item(key = "group_qol") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ExpressiveSectionLabel(title = "QoL & longevity")
                Spacer(modifier = Modifier.height(6.dp))
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Translate,
                    title = "${strings.languageLabel} & ${strings.fontStyleLabel.lowercase()}",
                    subtitle = "${state.appLanguage.nativeLabel} · ${state.appFontStyle.label}",
                    position = SegmentedPosition.TOP,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = { activeSheet = SettingsSheetType.LANGUAGE_FONT },
                    modifier = Modifier.testTag("settings_row_language_font"),
                )
                ExpressiveSettingSwitchRow(
                    icon = Icons.Outlined.Layers,
                    title = "Smart digest bundles",
                    subtitle = "Group overflow alerts into quiet low-priority summaries",
                    checked = state.smartDigestEnabled,
                    onCheckedChange = onSetSmartDigest,
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                )
                ExpressiveSettingRow(
                    icon = Icons.Outlined.CloudUpload,
                    title = "Export local backup (JSON)",
                    subtitle = if (state.entitlement.tier.hasBackupAndExport) {
                        "Save all rules, channels & settings via file picker"
                    } else {
                        "Included with Monthly Pro & Annual Pro"
                    },
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = {
                        if (state.entitlement.tier.hasBackupAndExport) onExportBackup() else onOpenPlans()
                    },
                    modifier = Modifier.testTag("settings_export_backup"),
                )
                ExpressiveSettingRow(
                    icon = Icons.Outlined.CloudDownload,
                    title = "Restore local backup (JSON)",
                    subtitle = if (state.entitlement.tier.hasBackupAndExport) {
                        "Import saved rules without storage permissions"
                    } else {
                        "Included with Monthly Pro & Annual Pro"
                    },
                    position = SegmentedPosition.BOTTOM,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = {
                        if (state.entitlement.tier.hasBackupAndExport) onImportBackup() else onOpenPlans()
                    },
                    modifier = Modifier.testTag("settings_import_backup"),
                )
            }
        }

        // Group 3: Help & About
        item(key = "group_help") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ExpressiveSectionLabel(title = "Help & about")
                Spacer(modifier = Modifier.height(6.dp))
                ExpressiveSettingRow(
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                    title = "NotiCap Next guide (3 pages)",
                    subtitle = "What the app does, 5 tabs, Metrics & Leaderboard",
                    position = SegmentedPosition.TOP,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onOpenGuide,
                    modifier = Modifier.testTag("settings_open_guide_button"),
                )
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Gavel,
                    title = "Privacy & terms",
                    subtitle = "Local-first · no accounts, no remote tracking",
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onOpenTerms,
                    modifier = Modifier.testTag("settings_open_terms_button"),
                )
                ExpressiveSettingRow(
                    icon = Icons.Rounded.PlayCircleOutline,
                    title = "Setup walkthrough",
                    subtitle = "Revisit starter profile and battery tips",
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onReplayOnboarding,
                    modifier = Modifier.testTag("replay_onboarding_button"),
                )
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Info,
                    title = "App version",
                    subtitle = "NotiCap Next v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}) · Licenses & updates",
                    position = SegmentedPosition.BOTTOM,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.primary,
                    badgeText = "v${BuildConfig.VERSION_NAME}",
                    badgeBg = MaterialTheme.colorScheme.primaryContainer,
                    badgeFg = MaterialTheme.colorScheme.primary,
                    onClick = onOpenAppVersion,
                    modifier = Modifier.testTag("settings_row_app_version"),
                )
            }
        }

        // Honest local-first footer
        item(key = "settings_privacy_footer") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PrivacyTip,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Local-first telemetry",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "All capping rules, held alerts, and hardware metrics stay on your device. Telemetry polling pauses automatically off-screen to save battery.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    val openSheet = activeSheet
    if (openSheet != null) {
        SettingsDetailSheet(
            sheetType = openSheet,
            state = state,
            onDismiss = { activeSheet = null },
            onUpdateGlobalDefault = onUpdateGlobalDefault,
            onApplyGlobalToManual = onApplyGlobalToManual,
            onApplyPreset = onApplyPreset,
            onSetAutoPurgeDays = onSetAutoPurgeDays,
            onSetHyperOsProfile = onSetHyperOsProfile,
            onToggleChecklist = onToggleChecklist,
            onRequestPostNotifPermission = onRequestPostNotifPermission,
            onOpenOemBatterySaver = onOpenOemBatterySaver,
            onSelectLanguage = onSelectLanguage,
            onSelectFontStyle = onSelectFontStyle,
        )
    }
}
