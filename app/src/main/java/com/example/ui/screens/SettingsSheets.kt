package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PauseCircleOutline
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CapPreset
import com.example.data.HyperOsProfile
import com.example.data.LimitWindow
import com.example.data.NotiCapUiState
import com.example.ui.components.ExpressiveSectionLabel
import com.example.ui.components.SegmentedPosition
import com.example.ui.components.SoundBucketCard
import com.example.ui.components.segmentedPositionFor
import com.example.ui.components.segmentedShape
import com.example.ui.components.wobbleShape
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
import com.example.util.SupportedCountries
import com.example.util.guideStringsFor

enum class SettingsSheetType {
    APPEARANCE,
    LANGUAGE_REGION,
    SOUND_BUCKET,
    RULES_LEARNING,
    INBOX_PRIVACY,
    FOCUS_CALM,
    KEEP_ALIVE_OEM,
    ONLINE_THEMES,
    CLOUD_BACKUP,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsDetailSheet(
    sheetType: SettingsSheetType,
    state: NotiCapUiState,
    onDismiss: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentPalette: (AccentPalette) -> Unit,
    onSetFontStyle: (AppFontStyle) -> Unit,
    onSetAppLanguage: (AppLanguage) -> Unit,
    onSetCountryCode: (String) -> Unit,
    onToggleHolidaySound: (Boolean) -> Unit,
    onPreviewSong: () -> Unit,
    onOpenArcade: () -> Unit,
    onSelectSoundPack: (SoundBucketPack) -> Unit,
    onToggleStartSound: (Boolean) -> Unit,
    onToggleHeldSound: (Boolean) -> Unit,
    onSelectMilestoneTarget: (Int) -> Unit,
    onPreviewSoundAction: (SoundAction) -> Unit,
    onUpdateGlobalDefault: (Int, LimitWindow) -> Unit,
    onApplyGlobalToManual: () -> Unit,
    onToggleAutoLearning: (Boolean) -> Unit,
    onSetLearningPeriod: (Int) -> Unit,
    onRequestDeleteLearnedData: () -> Unit,
    onSetHyperOsProfile: (HyperOsProfile) -> Unit,
    onToggleChecklist: (String) -> Unit,
    onRequestPostNotifPermission: () -> Unit,
    onOpenOemBatterySaver: () -> Unit,
    onToggleOnlineFeatures: (Boolean) -> Unit,
    onToggleAutoEventTheme: (Boolean) -> Unit,
    onSetFestivalPreviewMode: (FestivalPreviewMode) -> Unit,
    onRefreshFestivalEvents: () -> Unit,
    onSetCloudBackupUserName: (String) -> Unit,
    onCloudBackup: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onPruneHistory: () -> Unit,
    onApplyPreset: (CapPreset) -> Unit = {},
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (sheetType) {
                SettingsSheetType.APPEARANCE -> {
                    Text(
                        text = "Appearance & Typography",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    ExpressiveSectionLabel("Theme mode")
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = state.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = idx,
                                    count = ThemeMode.entries.size,
                                ),
                                modifier = Modifier.testTag("theme_${mode.name.lowercase()}"),
                            ) {
                                Text(mode.label, maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    ExpressiveSectionLabel("Accent palette")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AccentPalette.entries.forEach { palette ->
                            val selected = state.accentPalette == palette
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onSetAccentPalette(palette) }
                                    .testTag("palette_${palette.name.lowercase()}"),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(palette.swatch)
                                            .border(
                                                width = if (selected) 3.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else Color.White.copy(alpha = 0.25f),
                                                shape = CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = "${palette.label} selected",
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = palette.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    ExpressiveSectionLabel(strings.fontStyleLabel)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        AppFontStyle.entries.forEachIndexed { idx, style ->
                            val selected = state.fontStyle == style
                            Surface(
                                shape = segmentedShape(segmentedPositionFor(idx, AppFontStyle.entries.size)),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(segmentedShape(segmentedPositionFor(idx, AppFontStyle.entries.size)))
                                    .clickable { onSetFontStyle(style) }
                                    .testTag("font_${style.name.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = style.displayFamily),
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface,
                                    )
                                    RadioButton(selected = selected, onClick = { onSetFontStyle(style) })
                                }
                            }
                        }
                    }
                }

                SettingsSheetType.LANGUAGE_REGION -> {
                    Text(
                        text = "${strings.languageLabel} & ${g.countryLabel}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    ExpressiveSectionLabel(strings.languageLabel)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        AppLanguage.entries.forEachIndexed { idx, lang ->
                            val selected = state.appLanguage == lang
                            Surface(
                                shape = segmentedShape(segmentedPositionFor(idx, AppLanguage.entries.size)),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(segmentedShape(segmentedPositionFor(idx, AppLanguage.entries.size)))
                                    .clickable { onSetAppLanguage(lang) }
                                    .testTag("language_${lang.code}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = lang.nativeLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface,
                                    )
                                    RadioButton(selected = selected, onClick = { onSetAppLanguage(lang) })
                                }
                            }
                        }
                    }

                    ExpressiveSectionLabel(g.countryLabel)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        SupportedCountries.forEachIndexed { idx, country ->
                            val selected = state.countryCode.equals(country.code, ignoreCase = true)
                            Surface(
                                shape = segmentedShape(segmentedPositionFor(idx, SupportedCountries.size)),
                                color = if (selected) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(segmentedShape(segmentedPositionFor(idx, SupportedCountries.size)))
                                    .clickable { onSetCountryCode(country.code) }
                                    .testTag("country_${country.code.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "${country.name} (${country.code})",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                                        else MaterialTheme.colorScheme.onSurface,
                                    )
                                    RadioButton(selected = selected, onClick = { onSetCountryCode(country.code) })
                                }
                            }
                        }
                    }
                }

                SettingsSheetType.SOUND_BUCKET -> {
                    Text(
                        text = "Sounds, Chimes & Bucket",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                                        imageVector = Icons.Outlined.MusicNote,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "In-app chimes & sounds",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = if (state.showOptionalExtras) {
                                                "Synthesized notes on start, hold, milestones & mini-games"
                                            } else {
                                                "Synthesized notes on start, hold & milestones"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Switch(
                                    checked = state.holidaySoundEnabled,
                                    onCheckedChange = onToggleHolidaySound,
                                    modifier = Modifier.testTag("holiday_sound_toggle"),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onPreviewSong,
                                    shape = wobbleShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_preview_song_button"),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Play chime preview", maxLines = 1, softWrap = false)
                                }
                                if (state.showOptionalExtras) {
                                    FilledTonalButton(
                                        onClick = {
                                            onDismiss()
                                            onOpenArcade()
                                        },
                                        shape = wobbleShape(16.dp),
                                        modifier = Modifier
                                            .weight(1.3f)
                                            .heightIn(min = 48.dp)
                                            .testTag("settings_open_arcade_button"),
                                    ) {
                                        Icon(Icons.Outlined.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Arcade · ${state.calmCoins}★", maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }

                    SoundBucketCard(
                        selectedPack = state.soundBucketPack,
                        soundsEnabled = state.holidaySoundEnabled,
                        playStartSound = state.playStartSound,
                        playHeldSound = state.playHeldSound,
                        dailyMilestoneTarget = state.dailyMilestoneTarget,
                        onSelectPack = onSelectSoundPack,
                        onToggleStartSound = onToggleStartSound,
                        onToggleHeldSound = onToggleHeldSound,
                        onSelectMilestoneTarget = onSelectMilestoneTarget,
                        onPreviewAction = onPreviewSoundAction,
                    )
                }

                SettingsSheetType.RULES_LEARNING -> {
                    Text(
                        text = "Presets, Default Rule & Auto Learning",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Surface(
                        shape = segmentedShape(SegmentedPosition.TOP),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Starter presets (1-tap)", style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CapPreset.entries.forEach { preset ->
                                    FilterChip(
                                        selected = state.activePreset == preset,
                                        onClick = { onApplyPreset(preset) },
                                        label = { Text(preset.label) },
                                        modifier = Modifier.testTag("settings_preset_${preset.name.lowercase()}"),
                                    )
                                }
                            }
                            Text(
                                text = state.activePreset?.summary
                                    ?: "Pick Work, Student, or Minimal to configure all apps cleanly while keeping Banking & 2FA Unlimited.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Surface(
                        shape = segmentedShape(SegmentedPosition.MIDDLE),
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
                                Column {
                                    Text("Global default limit", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${state.globalDefaultLimit} / ${state.globalDefaultWindow.shortLabel}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            onUpdateGlobalDefault(state.globalDefaultLimit - 1, state.globalDefaultWindow)
                                        },
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease global default")
                                    }
                                    Text(
                                        text = "${state.globalDefaultLimit}",
                                        style = MaterialTheme.typography.titleLarge,
                                    )
                                    IconButton(
                                        onClick = {
                                            onUpdateGlobalDefault(state.globalDefaultLimit + 1, state.globalDefaultWindow)
                                        },
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Increase global default")
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                LimitWindow.entries.forEach { w ->
                                    FilterChip(
                                        selected = state.globalDefaultWindow == w,
                                        onClick = { onUpdateGlobalDefault(state.globalDefaultLimit, w) },
                                        label = { Text(w.label) },
                                    )
                                }
                            }
                            FilledTonalButton(
                                onClick = onApplyGlobalToManual,
                                shape = wobbleShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("apply_global_default_button"),
                            ) {
                                Text("Apply to all Manual apps")
                            }
                        }
                    }

                    Surface(
                        shape = segmentedShape(SegmentedPosition.BOTTOM),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Auto learning", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Adapts caps between 1 and 20/day from opens & dismissals",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = state.autoLearningEnabled,
                                    onCheckedChange = onToggleAutoLearning,
                                    modifier = Modifier.testTag("auto_learning_toggle"),
                                )
                            }
                            Text("Suggest-only learning period", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(7, 14, 30).forEach { days ->
                                    FilterChip(
                                        selected = state.learningPeriodDays == days,
                                        onClick = { onSetLearningPeriod(days) },
                                        label = { Text("$days days") },
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onRequestDeleteLearnedData,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                shape = wobbleShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("delete_learned_data_button"),
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Delete learned data")
                            }
                        }
                    }
                }

                SettingsSheetType.INBOX_PRIVACY -> {
                    InboxPrivacySheetContent(
                        state = state,
                        onSetDigestConfig = onSetDigestConfig,
                        onSendDigestPreview = onSendDigestPreview,
                        onSetInboxLock = onSetInboxLock,
                        onSetAutoPurgeDays = onSetAutoPurgeDays,
                    )
                }

                SettingsSheetType.FOCUS_CALM -> {
                    FocusCalmSheetContent(
                        state = state,
                        onSetRecurringFocus = onSetRecurringFocus,
                        onSetCalmMode = onSetCalmMode,
                        onSetRepeatBreakthrough = onSetRepeatBreakthrough,
                        onPinHomeWidget = onPinHomeWidget,
                    )
                }

                SettingsSheetType.KEEP_ALIVE_OEM -> {
                    Text(
                        text = "Permissions & OEM Keep-Alive",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    ChecklistActionCard(
                        icon = Icons.Outlined.Security,
                        title = "Notification Access",
                        subtitle = if (state.listenerPermissionGranted) {
                            "Enabled — NotiCap can cap apps and hold extras locally"
                        } else {
                            "Required — not enabled. NotiCap can't cap notifications until you turn this ON."
                        },
                        checked = state.listenerPermissionGranted,
                        isCriticalMissing = !state.listenerPermissionGranted,
                        onClick = { onToggleChecklist("notificationAccess") },
                    )
                    ChecklistActionCard(
                        icon = Icons.Outlined.NotificationsActive,
                        title = "Post notifications",
                        subtitle = if (state.postNotifPermissionGranted) {
                            "Enabled — quiet bundled digests & milestone reminders can display"
                        } else {
                            "Required — off. Milestone alerts & digests can't show until allowed."
                        },
                        checked = state.postNotifPermissionGranted,
                        isCriticalMissing = !state.postNotifPermissionGranted,
                        onClick = {
                            if (!state.postNotifPermissionGranted) onRequestPostNotifPermission()
                            else onToggleChecklist("postNotifications")
                        },
                    )
                    ExpressiveSectionLabel("Device OS profile")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HyperOsProfile.entries.forEach { profile ->
                            FilterChip(
                                selected = state.hyperOsProfile == profile,
                                onClick = { onSetHyperOsProfile(profile) },
                                label = { Text(profile.label) },
                                modifier = Modifier.testTag("settings_profile_${profile.name.lowercase()}"),
                            )
                        }
                    }
                    Text(
                        text = state.hyperOsProfile.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (state.hyperOsProfile.supportsAutostartSetting) {
                        ChecklistActionCard(
                            icon = Icons.Outlined.RocketLaunch,
                            title = state.hyperOsProfile.autostartTitle,
                            subtitle = if (state.checklist.autostartEnabled) {
                                state.hyperOsProfile.autostartSubtitle
                            } else {
                                "Not enabled — OEM battery guards may kill NotiCap after reboot."
                            },
                            checked = state.checklist.autostartEnabled,
                            isCriticalMissing = !state.checklist.autostartEnabled,
                            onClick = { onToggleChecklist("autostart") },
                        )
                    }
                    ChecklistActionCard(
                        icon = Icons.Outlined.BatteryChargingFull,
                        title = "Battery: Unrestricted",
                        subtitle = if (state.checklist.batteryNoRestrictions) {
                            state.hyperOsProfile.batterySubtitle
                        } else {
                            "Not enabled — OS battery saver can pause capping. Tap to allow."
                        },
                        checked = state.checklist.batteryNoRestrictions,
                        isCriticalMissing = !state.checklist.batteryNoRestrictions,
                        onClick = { onToggleChecklist("battery") },
                    )
                    if (state.hyperOsProfile.supportsRecentsLock) {
                        ChecklistActionCard(
                            icon = Icons.Outlined.Lock,
                            title = "Lock in Recents",
                            subtitle = "Survive Clear All",
                            checked = state.checklist.lockedInRecents,
                            onClick = { onToggleChecklist("lockRecents") },
                        )
                    } else {
                        ChecklistActionCard(
                            icon = Icons.Outlined.PauseCircleOutline,
                            title = "Pause unused activity: OFF",
                            subtitle = "Standard Android safeguard so permissions stay active",
                            checked = state.checklist.pauseUnusedOff,
                            onClick = { onToggleChecklist("pauseUnused") },
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (DeviceIntegration.isStrictChineseOem()) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = if (DeviceIntegration.isStrictChineseOem()) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = DeviceIntegration.strictOemAdvice(state.hyperOsProfile),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (DeviceIntegration.isStrictChineseOem()) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenOemBatterySaver,
                                shape = wobbleShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("open_oem_battery_saver_button"),
                            ) {
                                Text("Open OS battery / background rules", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }

                SettingsSheetType.ONLINE_THEMES -> {
                    Text(
                        text = strings.onlineSectionTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Surface(
                        shape = segmentedShape(SegmentedPosition.TOP),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Public,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(strings.onlineToggleTitle, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        strings.onlineToggleSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = state.onlineFeaturesEnabled,
                                onCheckedChange = onToggleOnlineFeatures,
                                modifier = Modifier.testTag("online_features_toggle"),
                            )
                        }
                    }

                    Surface(
                        shape = segmentedShape(SegmentedPosition.BOTTOM),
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
                                        imageVector = Icons.Outlined.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Active: ${state.effectiveFestivalTheme.label}",
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        Text(
                                            text = "Next: ${state.liveFestivalState.nextEventTitle} (${state.liveFestivalState.nextEventDateLabel} · in ${state.liveFestivalState.daysUntilNextEvent}d)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (state.liveFestivalState.isLiveFromInternet) {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    },
                                ) {
                                    Text(
                                        text = if (state.liveFestivalState.isLiveFromInternet) "Live" else "Local",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (state.liveFestivalState.isLiveFromInternet) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Auto festival & world-day theme",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(
                                    checked = state.autoEventThemeEnabled,
                                    onCheckedChange = onToggleAutoEventTheme,
                                    modifier = Modifier.testTag("auto_event_theme_toggle"),
                                )
                            }

                            Text(
                                text = "Preview event theme & splash icon",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FestivalPreviewMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = state.festivalPreviewMode == mode,
                                        onClick = { onSetFestivalPreviewMode(mode) },
                                        label = { Text(mode.label) },
                                        modifier = Modifier.testTag("festival_preview_${mode.name.lowercase()}"),
                                    )
                                }
                            }

                            FilledTonalButton(
                                onClick = onRefreshFestivalEvents,
                                enabled = !state.isSyncingFestival,
                                shape = wobbleShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("refresh_festival_events_button"),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (state.isSyncingFestival) "Syncing worldwide events…" else "Sync worldwide events now",
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }

                SettingsSheetType.CLOUD_BACKUP -> {
                    val safeUserFolder = CloudBackupHelper.sanitizeFolderName(state.cloudBackupUserName)
                    Text(
                        text = g.cloudTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Surface(
                        shape = segmentedShape(SegmentedPosition.TOP),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = g.cloudSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = state.cloudBackupUserName,
                                onValueChange = onSetCloudBackupUserName,
                                label = { Text(g.cloudNameLabel) },
                                placeholder = { Text("e.g. Rafi") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cloud_username_input"),
                            )
                            Text(
                                text = "NotiCap/$safeUserFolder/noticap_backup.json",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (state.cloudLastSyncLabel.isNotBlank()) {
                                Text(
                                    text = "${g.cloudSavedPrefix}${state.cloudLastSyncLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.allowed,
                                )
                            }
                            Button(
                                onClick = onCloudBackup,
                                enabled = !state.isBackingUpToCloud,
                                shape = wobbleShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("cloud_backup_button"),
                            ) {
                                Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (state.isBackingUpToCloud) "Saving…" else g.cloudSaveBtn, maxLines = 2)
                            }
                            Text(
                                text = g.cloudHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Surface(
                        shape = segmentedShape(SegmentedPosition.BOTTOM),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Last local backup: ${state.lastBackupLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                FilledTonalButton(
                                    onClick = onBackup,
                                    shape = wobbleShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("backup_button"),
                                ) {
                                    Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Back up", maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = onRestore,
                                    shape = wobbleShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("restore_button"),
                                ) {
                                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Restore", maxLines = 1, softWrap = false)
                                }
                            }
                            OutlinedButton(
                                onClick = onPruneHistory,
                                shape = wobbleShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("prune_history_button"),
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Clean up history older than 30 days", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
