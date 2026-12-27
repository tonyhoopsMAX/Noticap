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
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CapPreset
import com.example.data.HyperOsProfile
import com.example.data.LimitWindow
import com.example.data.NotiCapUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExpressiveSearchPill
import com.example.ui.components.ExpressiveSectionLabel
import com.example.ui.components.ExpressiveSettingRow
import com.example.ui.components.ExpressiveSettingSwitchRow
import com.example.ui.components.SegmentedPosition
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.AppFontStyle
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.ThemeMode
import com.example.util.AppLanguage
import com.example.util.CloudBackupHelper
import com.example.util.DeviceIntegration
import com.example.util.FestivalPreviewMode
import com.example.util.LocalAppLanguage
import com.example.util.LocalAppStrings
import com.example.util.SoundAction
import com.example.util.SoundBucketPack
import com.example.util.guideStringsFor

@Composable
fun SettingsScreen(
    state: NotiCapUiState,
    onUpdateGlobalDefault: (Int, LimitWindow) -> Unit,
    onApplyGlobalToManual: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentPalette: (AccentPalette) -> Unit,
    onSetFontStyle: (AppFontStyle) -> Unit = {},
    onSetAppLanguage: (AppLanguage) -> Unit = {},
    onSetCountryCode: (String) -> Unit = {},
    onToggleOnlineFeatures: (Boolean) -> Unit = {},
    onToggleAutoEventTheme: (Boolean) -> Unit = {},
    onSetFestivalPreviewMode: (FestivalPreviewMode) -> Unit = {},
    onRefreshFestivalEvents: () -> Unit = {},
    onSetHyperOsProfile: (HyperOsProfile) -> Unit,
    onSupportKofi: (Int) -> Unit,
    onToggleAutoLearning: (Boolean) -> Unit,
    onSetLearningPeriod: (Int) -> Unit,
    onDeleteLearnedData: () -> Unit,
    onToggleChecklist: (String) -> Unit,
    onRequestPostNotifPermission: () -> Unit = {},
    onReplayOnboarding: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onSetCloudBackupUserName: (String) -> Unit = {},
    onCloudBackup: () -> Unit = {},
    onOpenRuleTester: () -> Unit = {},
    onToggleHolidaySound: (Boolean) -> Unit = {},
    onOpenArcade: () -> Unit = {},
    onPreviewSong: () -> Unit = {},
    onPruneHistory: () -> Unit = {},
    onOpenGuide: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    onSelectSoundPack: (SoundBucketPack) -> Unit = {},
    onToggleStartSound: (Boolean) -> Unit = {},
    onToggleHeldSound: (Boolean) -> Unit = {},
    onSelectMilestoneTarget: (Int) -> Unit = {},
    onPreviewSoundAction: (SoundAction) -> Unit = {},
    onOpenOemBatterySaver: () -> Unit = {},
    onApplyPreset: (CapPreset) -> Unit = {},
    onToggleOptionalExtras: (Boolean) -> Unit = {},
    onSetDigestConfig: (Boolean, String) -> Unit = { _, _ -> },
    onSendDigestPreview: () -> Unit = {},
    onSetInboxLock: (Boolean) -> Unit = {},
    onSetAutoPurgeDays: (Int) -> Unit = {},
    onSetRecurringFocus: (Boolean, String, Int, Int) -> Unit = { _, _, _, _ -> },
    onSetCalmMode: (Boolean) -> Unit = {},
    onSetRepeatBreakthrough: (Boolean) -> Unit = {},
    onPinHomeWidget: () -> Unit = {},
) {
    val semantic = LocalSemanticColors.current
    val strings = LocalAppStrings.current
    val g = guideStringsFor(LocalAppLanguage.current)
    var searchQuery by remember { mutableStateOf("") }
    var activeSheet by rememberSaveable { mutableStateOf<SettingsSheetType?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val q = searchQuery.trim().lowercase()
    fun matches(vararg keywords: String): Boolean =
        q.isBlank() || keywords.any { it.lowercase().contains(q) }

    val safeUserFolder = CloudBackupHelper.sanitizeFolderName(state.cloudBackupUserName)
    val checklistDone = state.checklist.completedCount(state.hyperOsProfile)
    val checklistTotal = state.checklist.totalCount(state.hyperOsProfile)
    val isListenerStopped = !state.listenerPermissionGranted || !state.serviceRunning
    val hasBatteryWarning = !state.postNotifPermissionGranted ||
        !state.checklist.batteryNoRestrictions ||
        (state.hyperOsProfile.supportsAutostartSetting && !state.checklist.autostartEnabled)

    val showProtection = matches(
        "rule", "preset", "work", "student", "minimal", "limit", "auto", "learn", "exception",
        "permission", "notification", "battery", "oem", "xiaomi", "hyperos", "autostart", "test",
        "digest", "lock", "biometric", "purge", "breakthrough",
    )
    val showFocus = matches("recurring", "focus", "quiet", "schedule", "calm", "widget", "tile")
    val showAppearanceSounds = matches(
        "theme", "appearance", "dark", "amoled", "color", "accent", "font", "language", "country",
        "festival", "online", "holiday", "world", "sound", "bucket", "chime", "milestone", "bell", "zen", "audio",
    )
    val showBackup = matches("cloud", "backup", "restore", "drive", "terabox", "export", "history", "clean")
    val showOptionalExtras = matches("optional", "extras", "arcade", "leaderboard", "cosmetic", "plugin", "shizuku", "experimental")
    val showHelpAbout = matches("guide", "handbook", "privacy", "terms", "walkthrough", "tip", "support", "version", "about")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "settings_header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                ExpressiveSearchPill(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search settings, battery, sounds",
                    modifier = Modifier.testTag("settings_search_input"),
                )
            }
        }

        // Red urgent row ONLY when Notification Access or listener service is actually stopped
        if (isListenerStopped && q.isBlank()) {
            item(key = "settings_stopped_alert") {
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Security,
                    title = if (!state.listenerPermissionGranted) {
                        "Notification Access is off"
                    } else {
                        "Filtering service stopped"
                    },
                    subtitle = "Tap to restore filtering so caps can run reliably.",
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

        // 1. Protection and exceptions
        if (showProtection) {
            item(key = "group_protection") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ExpressiveSectionLabel(title = "Protection and exceptions", showWavyAccent = true)
                    Spacer(modifier = Modifier.height(6.dp))
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.Tune,
                        title = "Presets, default rule & auto learning",
                        subtitle = buildString {
                            state.activePreset?.let { append("${it.label} preset · ") }
                            append("${state.globalDefaultLimit} / ${state.globalDefaultWindow.shortLabel} · ")
                            append(if (state.autoLearningEnabled) "Learning on (${state.learningPeriodDays}d)" else "Manual only")
                        },
                        position = SegmentedPosition.TOP,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        onClick = { activeSheet = SettingsSheetType.RULES_LEARNING },
                        modifier = Modifier.testTag("settings_row_rules_learning"),
                    )
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.Fingerprint,
                        title = "Inbox digests, lock & auto-purge",
                        subtitle = buildString {
                            append(if (state.digestEnabled) "Digests (${state.digestTimesCsv})" else "Digests off")
                            append(" · ")
                            append(if (state.inboxLockEnabled) "Lock on" else "Unlocked")
                            if (state.autoPurgeDays > 0) append(" · Purge ${state.autoPurgeDays}d")
                        },
                        position = SegmentedPosition.MIDDLE,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        onClick = { activeSheet = SettingsSheetType.INBOX_PRIVACY },
                        modifier = Modifier.testTag("settings_row_inbox_privacy"),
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
                        title = "Permissions & OEM keep-alive",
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
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.Science,
                        title = "Test filtering rules locally",
                        subtitle = "Simulate incoming alerts, VIPs, and keywords safely",
                        position = SegmentedPosition.BOTTOM,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        onClick = onOpenRuleTester,
                        modifier = Modifier.testTag("open_rule_tester_button"),
                    )
                }
            }
        }

        // 2. Focus and Quiet Hours
        if (showFocus) {
            item(key = "group_focus") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ExpressiveSectionLabel(title = "Focus and Quiet Hours", showWavyAccent = true)
                    Spacer(modifier = Modifier.height(6.dp))
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.Spa,
                        title = "Recurring Focus, Calm Mode & widget",
                        subtitle = buildString {
                            append(if (state.recurringFocusEnabled) "Schedule on" else "Schedule off")
                            if (state.calmModeEnabled) append(" · Calm Mode on")
                            if (state.repeatBreakthroughEnabled) append(" · Repeat breakthrough on")
                        },
                        position = SegmentedPosition.SINGLE,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        badgeText = if (state.calmModeEnabled) "Calm" else null,
                        onClick = { activeSheet = SettingsSheetType.FOCUS_CALM },
                        modifier = Modifier.testTag("settings_row_focus_calm"),
                    )
                }
            }
        }

        // 3. Appearance and sounds
        if (showAppearanceSounds) {
            item(key = "group_appearance_sounds") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ExpressiveSectionLabel(title = "Appearance and sounds", showWavyAccent = true)
                    Spacer(modifier = Modifier.height(6.dp))
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.Palette,
                        title = "Appearance, palette & fonts",
                        subtitle = "${state.themeMode.label} · ${state.accentPalette.label} · ${state.fontStyle.label}",
                        position = SegmentedPosition.TOP,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        onClick = { activeSheet = SettingsSheetType.APPEARANCE },
                        modifier = Modifier.testTag("settings_row_appearance"),
                    )
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.Language,
                        title = "${strings.languageLabel} & ${g.countryLabel}",
                        subtitle = "${state.appLanguage.nativeLabel} · ${state.countryCode.uppercase()}",
                        position = SegmentedPosition.MIDDLE,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        onClick = { activeSheet = SettingsSheetType.LANGUAGE_REGION },
                        modifier = Modifier.testTag("settings_row_language_region"),
                    )
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.GraphicEq,
                        title = "Notification sound bucket",
                        subtitle = "${state.soundBucketPack.label} · Milestone every ${state.dailyMilestoneTarget} held",
                        position = SegmentedPosition.MIDDLE,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        badgeText = if (state.holidaySoundEnabled) "Active" else "Off",
                        onClick = { activeSheet = SettingsSheetType.SOUND_BUCKET },
                        modifier = Modifier.testTag("settings_row_sound_bucket"),
                    )
                    ExpressiveSettingSwitchRow(
                        icon = Icons.Outlined.MusicNote,
                        title = "In-app chimes & sounds",
                        subtitle = "Soft synthesized cues on start, held, and milestones",
                        checked = state.holidaySoundEnabled,
                        onCheckedChange = onToggleHolidaySound,
                        position = SegmentedPosition.MIDDLE,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        switchModifier = Modifier.testTag("holiday_sound_toggle"),
                    )
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.Public,
                        title = strings.onlineSectionTitle,
                        subtitle = "${state.effectiveFestivalTheme.label} · Next: ${state.liveFestivalState.nextEventTitle} (${state.liveFestivalState.daysUntilNextEvent}d)",
                        position = SegmentedPosition.BOTTOM,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        badgeText = if (state.onlineFeaturesEnabled) "Online" else "Off",
                        onClick = { activeSheet = SettingsSheetType.ONLINE_THEMES },
                        modifier = Modifier.testTag("settings_row_online_themes"),
                    )
                }
            }
        }

        // 4. Backup and restore
        if (showBackup) {
            item(key = "group_backup") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ExpressiveSectionLabel(title = "Backup and restore", showWavyAccent = true)
                    Spacer(modifier = Modifier.height(6.dp))
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.CloudUpload,
                        title = g.cloudTitle,
                        subtitle = if (state.cloudLastSyncLabel.isNotBlank()) {
                            "NotiCap/$safeUserFolder · ${state.cloudLastSyncLabel}"
                        } else {
                            "Folder NotiCap/$safeUserFolder · Local: ${state.lastBackupLabel}"
                        },
                        position = SegmentedPosition.SINGLE,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        onClick = { activeSheet = SettingsSheetType.CLOUD_BACKUP },
                        modifier = Modifier.testTag("settings_row_cloud_backup"),
                    )
                }
            }
        }

        // 5. Optional extras
        if (showOptionalExtras) {
            item(key = "group_optional_extras") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ExpressiveSectionLabel(title = "Optional extras", showWavyAccent = true)
                    Spacer(modifier = Modifier.height(6.dp))
                    ExpressiveSettingSwitchRow(
                        icon = Icons.Outlined.SportsEsports,
                        title = "Arcade & Focus leaderboard",
                        subtitle = "Hidden by default to keep NotiCap quiet and focused",
                        checked = state.showOptionalExtras,
                        onCheckedChange = onToggleOptionalExtras,
                        position = SegmentedPosition.TOP,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("settings_optional_extras_row"),
                        switchModifier = Modifier.testTag("settings_optional_extras_switch"),
                    )
                    if (state.showOptionalExtras) {
                        ExpressiveSettingRow(
                            icon = Icons.Outlined.SportsEsports,
                            title = "Calm Arcade & cosmetics",
                            subtitle = "Play quick mini-games and unlock badges",
                            position = SegmentedPosition.MIDDLE,
                            iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                            iconTint = MaterialTheme.colorScheme.onSurface,
                            badgeText = "${state.calmCoins} ★",
                            onClick = onOpenArcade,
                            modifier = Modifier.testTag("settings_open_arcade_button"),
                        )
                    }
                    ExpressiveSettingSwitchRow(
                        icon = Icons.Outlined.Extension,
                        title = "Plugins & Shizuku mode",
                        subtitle = "Upcoming feature — not tested yet, coming soon.",
                        checked = false,
                        onCheckedChange = null,
                        enabled = false,
                        badgeText = "Soon",
                        position = SegmentedPosition.BOTTOM,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("experimental_plugins_card"),
                        switchModifier = Modifier.testTag("experimental_shizuku_switch"),
                    )
                }
            }
        }

        // 6. Help, privacy and about
        if (showHelpAbout) {
            item(key = "group_help_about") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ExpressiveSectionLabel(title = "Help, privacy and about", showWavyAccent = true)
                    Spacer(modifier = Modifier.height(6.dp))
                    ExpressiveSettingRow(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        title = g.guideTitle,
                        subtitle = "A–Z handbook for caps, Held inbox, Focus, and VIPs",
                        position = SegmentedPosition.TOP,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        onClick = onOpenGuide,
                        modifier = Modifier.testTag("settings_open_guide_button"),
                    )
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.Gavel,
                        title = "Privacy & terms",
                        subtitle = "On-device by default — no ads, no trackers",
                        position = SegmentedPosition.MIDDLE,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        onClick = onOpenTerms,
                        modifier = Modifier.testTag("settings_open_terms_button"),
                    )
                    ExpressiveSettingRow(
                        icon = Icons.Rounded.PlayCircleOutline,
                        title = "Setup walkthrough",
                        subtitle = "Revisit language, preset, and battery tips",
                        position = SegmentedPosition.MIDDLE,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        onClick = onReplayOnboarding,
                        modifier = Modifier.testTag("replay_onboarding_button"),
                    )
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.LocalCafe,
                        title = "Global tips support",
                        subtitle = "Free and ad-free · global tips coming soon",
                        position = SegmentedPosition.MIDDLE,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        badgeText = "Soon",
                        enabled = false,
                        showChevron = false,
                        onClick = {},
                        modifier = Modifier.testTag("support_tips_coming_soon_button"),
                    )
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.Info,
                        title = "NotiCap version",
                        subtitle = "0.9.0 beta",
                        position = SegmentedPosition.BOTTOM,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        showChevron = false,
                        onClick = {},
                    )
                }
            }
        }

        if (!showProtection && !showFocus && !showAppearanceSounds && !showBackup && !showOptionalExtras && !showHelpAbout) {
            item(key = "settings_empty_search") {
                EmptyStateCard(
                    title = "No matching settings",
                    subtitle = "Try another keyword like sound, theme, language, backup, or battery.",
                )
            }
        }

        // Quiet honest privacy footer (no replay splash button)
        if (q.isBlank()) {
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
                                text = "On-device by default",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Filtering runs locally on your phone. Notification text, contacts, and learning signals stay on your device unless you explicitly opt in to optional cloud features.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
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
            onSetThemeMode = onSetThemeMode,
            onSetAccentPalette = onSetAccentPalette,
            onSetFontStyle = onSetFontStyle,
            onSetAppLanguage = onSetAppLanguage,
            onSetCountryCode = onSetCountryCode,
            onToggleHolidaySound = onToggleHolidaySound,
            onPreviewSong = onPreviewSong,
            onOpenArcade = onOpenArcade,
            onSelectSoundPack = onSelectSoundPack,
            onToggleStartSound = onToggleStartSound,
            onToggleHeldSound = onToggleHeldSound,
            onSelectMilestoneTarget = onSelectMilestoneTarget,
            onPreviewSoundAction = onPreviewSoundAction,
            onUpdateGlobalDefault = onUpdateGlobalDefault,
            onApplyGlobalToManual = onApplyGlobalToManual,
            onToggleAutoLearning = onToggleAutoLearning,
            onSetLearningPeriod = onSetLearningPeriod,
            onRequestDeleteLearnedData = { showResetConfirm = true },
            onSetHyperOsProfile = onSetHyperOsProfile,
            onToggleChecklist = onToggleChecklist,
            onRequestPostNotifPermission = onRequestPostNotifPermission,
            onOpenOemBatterySaver = onOpenOemBatterySaver,
            onToggleOnlineFeatures = onToggleOnlineFeatures,
            onToggleAutoEventTheme = onToggleAutoEventTheme,
            onSetFestivalPreviewMode = onSetFestivalPreviewMode,
            onRefreshFestivalEvents = onRefreshFestivalEvents,
            onSetCloudBackupUserName = onSetCloudBackupUserName,
            onCloudBackup = onCloudBackup,
            onBackup = onBackup,
            onRestore = onRestore,
            onPruneHistory = onPruneHistory,
            onApplyPreset = onApplyPreset,
            onSetDigestConfig = onSetDigestConfig,
            onSendDigestPreview = onSendDigestPreview,
            onSetInboxLock = onSetInboxLock,
            onSetAutoPurgeDays = onSetAutoPurgeDays,
            onSetRecurringFocus = onSetRecurringFocus,
            onSetCalmMode = onSetCalmMode,
            onSetRepeatBreakthrough = onSetRepeatBreakthrough,
            onPinHomeWidget = onPinHomeWidget,
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Delete learned data?") },
            text = {
                Text("This clears all open/dismiss counts and restarts the Auto learning period from day 0. Your manual limits stay intact.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteLearnedData()
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}
