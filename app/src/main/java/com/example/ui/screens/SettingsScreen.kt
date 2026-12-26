package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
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
import com.example.ui.components.segmentedPositionFor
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
    onReplayIntro: () -> Unit = {},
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
    val hasOemAlert = !state.listenerPermissionGranted ||
        !state.postNotifPermissionGranted ||
        !state.checklist.batteryNoRestrictions ||
        (state.hyperOsProfile.supportsAutostartSetting && !state.checklist.autostartEnabled)

    val showProtection = matches(
        "rule", "preset", "work", "student", "minimal", "limit", "auto", "learn",
        "permission", "notification", "battery", "oem", "xiaomi", "hyperos", "autostart", "test",
        "digest", "lock", "biometric", "purge", "recurring", "focus", "calm", "breakthrough", "widget", "tile",
    )
    val showSounds = matches("sound", "bucket", "chime", "milestone", "bell", "zen", "arcade", "coin", "song", "audio")
    val showPersonalization = matches("theme", "appearance", "dark", "amoled", "color", "accent", "font", "language", "country", "festival", "online", "holiday", "world")
    val showBackup = matches("cloud", "backup", "restore", "drive", "terabox", "export", "history", "clean")
    val showLabHelp = matches("plugin", "shizuku", "experimental", "guide", "handbook", "terms", "walkthrough", "intro", "tip", "support", "optional", "extras", "arcade", "leaderboard")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header + Search Bar
        item(key = "settings_header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column {
                    Text(
                        text = strings.settingsTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Organized controls · fast access · local-first privacy",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ExpressiveSearchPill(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search settings, sounds, OEM battery…",
                    modifier = Modifier.testTag("settings_search_input"),
                )
            }
        }

        // Urgent Red Alert Island whenever any required permission/keep-alive is missing
        if (hasOemAlert && q.isBlank()) {
            item(key = "settings_urgent_alerts") {
                val alerts = buildList {
                    if (!state.listenerPermissionGranted) {
                        add(
                            Triple(
                                "Notification Access is off",
                                "NotiCap cannot cap or hold alerts until turned ON.",
                                { onToggleChecklist("notificationAccess") },
                            ),
                        )
                    }
                    if (!state.postNotifPermissionGranted) {
                        add(
                            Triple(
                                "Post notifications is off",
                                "Daily milestone reminders & bundled digests cannot appear.",
                                { onRequestPostNotifPermission() },
                            ),
                        )
                    }
                    if (!state.checklist.batteryNoRestrictions) {
                        add(
                            Triple(
                                "Battery optimization may pause capping",
                                "Tap to allow Unrestricted background battery for NotiCap.",
                                { onToggleChecklist("battery") },
                            ),
                        )
                    }
                    if (state.hyperOsProfile.supportsAutostartSetting && !state.checklist.autostartEnabled) {
                        add(
                            Triple(
                                state.hyperOsProfile.autostartTitle + " is off",
                                "Required on ${state.hyperOsProfile.label} so capping survives reboot.",
                                { onToggleChecklist("autostart") },
                            ),
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ExpressiveSectionLabel(
                        title = "Action required",
                        trailing = "${alerts.size} needs attention",
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    alerts.forEachIndexed { idx, (title, subtitle, action) ->
                        ExpressiveSettingRow(
                            icon = if (idx == 0) Icons.Outlined.Security else Icons.Outlined.BatteryChargingFull,
                            title = title,
                            subtitle = subtitle,
                            position = segmentedPositionFor(idx, alerts.size),
                            iconBg = MaterialTheme.colorScheme.error,
                            iconTint = MaterialTheme.colorScheme.onError,
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            titleColor = MaterialTheme.colorScheme.onErrorContainer,
                            subtitleColor = MaterialTheme.colorScheme.onErrorContainer,
                            badgeText = "Fix",
                            badgeBg = MaterialTheme.colorScheme.error,
                            badgeFg = MaterialTheme.colorScheme.onError,
                            onClick = action,
                        )
                    }
                }
            }
        }

        // Group 1: Protection & Rules
        if (showProtection) {
            item(key = "group_protection") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ExpressiveSectionLabel("Protection & rules")
                    Spacer(modifier = Modifier.height(4.dp))
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.Tune,
                        title = "Presets, default rule & auto learning",
                        subtitle = buildString {
                            state.activePreset?.let { append("${it.label} preset · ") }
                            append("${state.globalDefaultLimit} / ${state.globalDefaultWindow.shortLabel} · ")
                            append(if (state.autoLearningEnabled) "Learning ON (${state.learningPeriodDays}d)" else "Manual only")
                        },
                        position = SegmentedPosition.TOP,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { activeSheet = SettingsSheetType.RULES_LEARNING },
                        modifier = Modifier.testTag("settings_row_rules_learning"),
                    )
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.Fingerprint,
                        title = "Inbox digests, lock & auto-purge",
                        subtitle = buildString {
                            append(if (state.digestEnabled) "Digests (${state.digestTimesCsv})" else "Digests OFF")
                            append(" · ")
                            append(if (state.inboxLockEnabled) "Biometric lock ON" else "Unlocked")
                            if (state.autoPurgeDays > 0) append(" · Purge ${state.autoPurgeDays}d")
                        },
                        position = SegmentedPosition.MIDDLE,
                        iconBg = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = { activeSheet = SettingsSheetType.INBOX_PRIVACY },
                        modifier = Modifier.testTag("settings_row_inbox_privacy"),
                    )
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.Spa,
                        title = "Recurring Focus, Calm Mode & widget",
                        subtitle = buildString {
                            append(if (state.recurringFocusEnabled) "Schedule ON" else "Schedule OFF")
                            if (state.calmModeEnabled) append(" · Calm Mode ON")
                            if (state.repeatBreakthroughEnabled) append(" · Breakthrough ON")
                        },
                        position = SegmentedPosition.MIDDLE,
                        iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                        iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                        badgeText = if (state.calmModeEnabled) "Calm" else null,
                        onClick = { activeSheet = SettingsSheetType.FOCUS_CALM },
                        modifier = Modifier.testTag("settings_row_focus_calm"),
                    )
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.Security,
                        title = "Permissions & OEM keep-alive",
                        subtitle = "${state.hyperOsProfile.label} · $checklistDone/$checklistTotal safeguards ready" +
                            if (DeviceIntegration.isStrictChineseOem()) " · Strict battery rules" else "",
                        position = SegmentedPosition.MIDDLE,
                        iconBg = if (hasOemAlert) MaterialTheme.colorScheme.errorContainer else semantic.allowedContainer,
                        iconTint = if (hasOemAlert) MaterialTheme.colorScheme.error else semantic.allowed,
                        badgeText = if (hasOemAlert) "Check" else "Ready",
                        badgeBg = if (hasOemAlert) MaterialTheme.colorScheme.errorContainer else semantic.allowedContainer,
                        badgeFg = if (hasOemAlert) MaterialTheme.colorScheme.error else semantic.onAllowedContainer,
                        onClick = { activeSheet = SettingsSheetType.KEEP_ALIVE_OEM },
                        modifier = Modifier.testTag("settings_row_keep_alive"),
                    )
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.Science,
                        title = "Test filtering rules locally",
                        subtitle = "Simulate incoming alerts, VIPs & keywords safely",
                        position = SegmentedPosition.BOTTOM,
                        iconBg = semantic.exceptionContainer,
                        iconTint = semantic.exception,
                        onClick = onOpenRuleTester,
                        modifier = Modifier.testTag("open_rule_tester_button"),
                    )
                }
            }
        }

        // Group 2: Alerts & Sound Bucket
        if (showSounds) {
            item(key = "group_sounds") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ExpressiveSectionLabel("Alerts & sound bucket")
                    Spacer(modifier = Modifier.height(4.dp))
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.GraphicEq,
                        title = "Notification sound bucket",
                        subtitle = "${state.soundBucketPack.label} · Milestone every ${state.dailyMilestoneTarget} held",
                        position = SegmentedPosition.TOP,
                        iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                        iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                        badgeText = if (state.holidaySoundEnabled) "Active" else "Muted",
                        onClick = { activeSheet = SettingsSheetType.SOUND_BUCKET },
                        modifier = Modifier.testTag("settings_row_sound_bucket"),
                    )
                    ExpressiveSettingSwitchRow(
                        icon = Icons.Outlined.MusicNote,
                        title = "In-app chimes & sounds",
                        subtitle = "Play soft synthesized cues on start, held & milestones",
                        checked = state.holidaySoundEnabled,
                        onCheckedChange = onToggleHolidaySound,
                        position = if (state.showOptionalExtras) SegmentedPosition.MIDDLE else SegmentedPosition.BOTTOM,
                        iconBg = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        switchModifier = Modifier.testTag("holiday_sound_toggle"),
                    )
                    if (state.showOptionalExtras) {
                        ExpressiveSettingRow(
                            icon = Icons.Outlined.SportsEsports,
                            title = "Calm Arcade & cosmetics",
                            subtitle = "Play quick mini-games & unlock splash badges",
                            position = SegmentedPosition.BOTTOM,
                            iconBg = semantic.heldContainer,
                            iconTint = semantic.onHeldContainer,
                            badgeText = "${state.calmCoins} ★",
                            onClick = onOpenArcade,
                            modifier = Modifier.testTag("settings_open_arcade_button"),
                        )
                    }
                }
            }
        }

        // Group 3: Personalization & Themes
        if (showPersonalization) {
            item(key = "group_personalization") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ExpressiveSectionLabel("Personalization")
                    Spacer(modifier = Modifier.height(4.dp))
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.Palette,
                        title = "Appearance, palette & fonts",
                        subtitle = "${state.themeMode.label} · ${state.accentPalette.label} · ${state.fontStyle.label}",
                        position = SegmentedPosition.TOP,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { activeSheet = SettingsSheetType.APPEARANCE },
                        modifier = Modifier.testTag("settings_row_appearance"),
                    )
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.Language,
                        title = "${strings.languageLabel} & ${g.countryLabel}",
                        subtitle = "${state.appLanguage.nativeLabel} · ${state.countryCode.uppercase()}",
                        position = SegmentedPosition.MIDDLE,
                        iconBg = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = { activeSheet = SettingsSheetType.LANGUAGE_REGION },
                        modifier = Modifier.testTag("settings_row_language_region"),
                    )
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.Public,
                        title = strings.onlineSectionTitle,
                        subtitle = "${state.effectiveFestivalTheme.label} · Next: ${state.liveFestivalState.nextEventTitle} (${state.liveFestivalState.daysUntilNextEvent}d)",
                        position = SegmentedPosition.BOTTOM,
                        iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                        iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                        badgeText = if (state.onlineFeaturesEnabled) "Online" else "Offline",
                        onClick = { activeSheet = SettingsSheetType.ONLINE_THEMES },
                        modifier = Modifier.testTag("settings_row_online_themes"),
                    )
                }
            }
        }

        // Group 4: Cloud & Local Backup
        if (showBackup) {
            item(key = "group_backup") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ExpressiveSectionLabel("Cloud & data backup")
                    Spacer(modifier = Modifier.height(4.dp))
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.CloudUpload,
                        title = g.cloudTitle,
                        subtitle = if (state.cloudLastSyncLabel.isNotBlank()) {
                            "NotiCap/$safeUserFolder · ${state.cloudLastSyncLabel}"
                        } else {
                            "Folder NotiCap/$safeUserFolder · Local: ${state.lastBackupLabel}"
                        },
                        position = SegmentedPosition.SINGLE,
                        iconBg = semantic.allowedContainer,
                        iconTint = semantic.onAllowedContainer,
                        onClick = { activeSheet = SettingsSheetType.CLOUD_BACKUP },
                        modifier = Modifier.testTag("settings_row_cloud_backup"),
                    )
                }
            }
        }

        // Group 5: Labs, Guide & Indie Info
        if (showLabHelp) {
            item(key = "group_labs_help") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ExpressiveSectionLabel("Guide, labs & info")
                    Spacer(modifier = Modifier.height(4.dp))
                    ExpressiveSettingRow(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        title = g.guideTitle,
                        subtitle = "Complete A–Z handbook on caps, Held inbox, Focus & VIPs",
                        position = SegmentedPosition.TOP,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = onOpenGuide,
                        modifier = Modifier.testTag("settings_open_guide_button"),
                    )
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.Gavel,
                        title = "Terms & conditions",
                        subtitle = "Simple indie free-app terms — no trackers, no ads",
                        position = SegmentedPosition.MIDDLE,
                        iconBg = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = onOpenTerms,
                        modifier = Modifier.testTag("settings_open_terms_button"),
                    )
                    ExpressiveSettingRow(
                        icon = Icons.Rounded.PlayCircleOutline,
                        title = "Replay setup walkthrough & intro",
                        subtitle = "Revisit language, country, OEM battery tips & intro quote",
                        position = SegmentedPosition.MIDDLE,
                        iconBg = semantic.exceptionContainer,
                        iconTint = semantic.exception,
                        onClick = onReplayOnboarding,
                        modifier = Modifier.testTag("replay_onboarding_button"),
                    )
                    ExpressiveSettingSwitchRow(
                        icon = Icons.Outlined.SportsEsports,
                        title = "Optional extras (Arcade & Leaderboard)",
                        subtitle = "Hidden by default to keep NotiCap focused and calm",
                        checked = state.showOptionalExtras,
                        onCheckedChange = onToggleOptionalExtras,
                        position = SegmentedPosition.MIDDLE,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHighest,
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("settings_optional_extras_row"),
                        switchModifier = Modifier.testTag("settings_optional_extras_switch"),
                    )
                    ExpressiveSettingSwitchRow(
                        icon = Icons.Outlined.Extension,
                        title = "Plugins & Shizuku mode",
                        subtitle = "Warning: upcoming feature, not tested yet, coming soon.",
                        checked = false,
                        onCheckedChange = null,
                        enabled = false,
                        badgeText = "Untested",
                        position = SegmentedPosition.MIDDLE,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHighest,
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("experimental_plugins_card"),
                        switchModifier = Modifier.testTag("experimental_shizuku_switch"),
                    )
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.LocalCafe,
                        title = "Global tips support",
                        subtitle = "Every feature stays free & ad-free · global tips coming soon",
                        position = SegmentedPosition.BOTTOM,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHighest,
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        badgeText = "Soon",
                        enabled = false,
                        showChevron = false,
                        onClick = {},
                        modifier = Modifier.testTag("support_tips_coming_soon_button"),
                    )
                }
            }
        }

        if (!showProtection && !showSounds && !showPersonalization && !showBackup && !showLabHelp) {
            item(key = "settings_empty_search") {
                EmptyStateCard(
                    title = "No matching settings",
                    subtitle = "Try another keyword like sound, theme, language, cloud, or battery.",
                )
            }
        }

        // Replay splash shortcut + Private by design footer
        if (q.isBlank()) {
            item(key = "settings_privacy_footer") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(
                        onClick = onReplayIntro,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("replay_intro_button"),
                    ) {
                        Text("Replay splash intro & daily quote")
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = semantic.allowedContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PrivacyTip,
                                contentDescription = null,
                                tint = semantic.allowed,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = strings.privateByDesign,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = semantic.onAllowedContainer,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Everything is processed right here on your device. No notification text, contacts, or learning signals are ever uploaded anywhere.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.onAllowedContainer,
                                )
                            }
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
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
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
