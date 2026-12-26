package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.AppFontStyle
import com.example.ui.theme.ThemeMode
import com.example.util.AppLanguage
import com.example.util.DailyQuote
import com.example.util.FestivalEventManager
import com.example.util.FestivalPreviewMode
import com.example.util.FestivalThemeId
import com.example.util.HealthCheckReport
import com.example.util.LiveFestivalState
import com.example.util.QuotesManager
import com.example.util.SoundBucketPack

enum class MainTab(val label: String) {
    HOME("Home"),
    APPS("Apps"),
    HELD("Held"),
    INSIGHTS("Insights"),
    SETTINGS("Settings"),
}

enum class LimitWindow(val label: String, val shortLabel: String) {
    MINUTE("Minute", "min"),
    HOUR("Hour", "hr"),
    DAY("Day", "day"),
    WEEK("Week", "wk"),
}

enum class AppMode(val label: String) {
    MANUAL("Manual"),
    AUTO("Auto"),
    FIRST_THEN_HOLD("1st Only"),
    UNLIMITED("Unlimited"),
}

enum class OverflowAction(val label: String, val description: String) {
    HOLD("Hold silently", "Save in Held inbox with no sound or popup"),
    BUNDLE("Bundle into summary", "Group extra alerts into one quiet digest"),
    DISMISS("Dismiss", "Drop extra alerts permanently"),
}

enum class ConfidenceLevel(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
}

enum class AppsFilter(val label: String) {
    ALL("All"),
    LIMITED("Limited"),
    AUTO("Auto"),
    UNLIMITED("Unlimited"),
}

enum class HeldFilter(val label: String) {
    ALL("All"),
    PINNED("Pinned"),
    UNREAD("Unread"),
    SNOOZED("Snoozed"),
}

enum class AppCategory(val label: String) {
    MESSAGING("Messaging"),
    SOCIAL("Social"),
    VIDEO("Video"),
    EMAIL("Email"),
    SHOPPING("Shopping"),
    GAME("Game"),
    BANKING("Banking"),
}

enum class DemoNotifType(val label: String) {
    NORMAL("Normal"),
    OTP_OR_BANK("OTP / Bank"),
    CALL_OR_ALARM("Call / Alarm"),
}

enum class CapPreset(
    val label: String,
    val tagline: String,
    val summary: String,
) {
    WORK(
        label = "Work",
        tagline = "Messaging & Email open · Social capped",
        summary = "Messaging & Email 8/day · Social & Video 2/day · Shopping & Games 1/day · Banking Unlimited",
    ),
    STUDENT(
        label = "Student",
        tagline = "Focus-first for study & classes",
        summary = "Messaging 5/day · Email 6/day · Social & Video 1/day · Games 1/wk · Banking Unlimited",
    ),
    MINIMAL(
        label = "Minimal",
        tagline = "Ultra-calm · 1/day for noisy apps",
        summary = "Messaging & Email 3/day · Social, Video & Shopping 1/day · Games 1/wk · Banking Unlimited",
    ),
}

data class AutoSignals(
    val opened: Int,
    val dismissed: Int,
    val ignored: Int,
    val peakHourLabel: String,
    val learningDaysElapsed: Int,
    val suggestedLimit: Int,
    val confidence: ConfidenceLevel,
    val reason: String,
    val suggestionState: SuggestionState = SuggestionState.PENDING,
) {
    val total: Int get() = (opened + dismissed + ignored).coerceAtLeast(1)
    val openRate: Float get() = opened.toFloat() / total.toFloat()
}

enum class SuggestionState {
    PENDING,
    ACCEPTED,
    REJECTED,
}

data class QuietSchedule(
    val enabled: Boolean = false,
    val startHour: Int = 22,
    val endHour: Int = 7,
) {
    fun format(): String {
        val s = "%02d:00".format(startHour)
        val e = "%02d:00".format(endHour)
        return "$s – $e"
    }
}

data class ChannelCap(
    val id: Long,
    val packageName: String,
    val channelName: String,
    val limitCount: Int,
    val window: LimitWindow,
    val mode: AppMode,
) {
    val ruleLabel: String
        get() = when (mode) {
            AppMode.UNLIMITED -> "Unlimited"
            AppMode.FIRST_THEN_HOLD -> "1st Only / ${window.shortLabel}"
            AppMode.MANUAL, AppMode.AUTO -> "$limitCount / ${window.shortLabel}"
        }
}

data class CapPreviewSummary(
    val hasHistory: Boolean,
    val yesterdayTotal: Int,
    val yesterdayWouldHold: Int,
    val sevenDayTotal: Int,
    val sevenDayWouldHold: Int,
    val headline: String,
)

data class ManagedApp(
    val id: String,
    val name: String,
    val category: AppCategory,
    val iconKey: String,
    val color: Color,
    val mode: AppMode,
    val limit: Int,
    val window: LimitWindow,
    val overflowAction: OverflowAction = OverflowAction.HOLD,
    val usedInWindow: Int = 0,
    val allowedToday: Int = 0,
    val heldToday: Int = 0,
    val vipContacts: List<String> = emptyList(),
    val priorityKeywords: List<String> = emptyList(),
    val quietSchedule: QuietSchedule = QuietSchedule(),
    val alwaysAllowAll: Boolean = false,
    val tempPassUntilMs: Long = 0L,
    val repeatBreakthroughEnabled: Boolean = true,
    val signals: AutoSignals,
) {
    val isTempPassActive: Boolean
        get() = tempPassUntilMs > System.currentTimeMillis()

    val effectiveLimit: Int
        get() = when (mode) {
            AppMode.UNLIMITED -> Int.MAX_VALUE
            AppMode.FIRST_THEN_HOLD -> 1
            AppMode.AUTO, AppMode.MANUAL -> limit
        }

    val ruleLabel: String
        get() = when (mode) {
            AppMode.UNLIMITED -> "Unlimited"
            AppMode.FIRST_THEN_HOLD -> "1st Only / ${window.shortLabel}"
            AppMode.AUTO -> "Auto · $limit / ${window.shortLabel}"
            AppMode.MANUAL -> "$limit / ${window.shortLabel}"
        }

    val usageProgress: Float
        get() = when {
            mode == AppMode.UNLIMITED -> 0.15f
            mode == AppMode.FIRST_THEN_HOLD -> if (usedInWindow > 0) 1f else 0f
            limit <= 0 -> 1f
            else -> (usedInWindow.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
        }
}

data class HeldNotification(
    val id: String,
    val appId: String,
    val sender: String,
    val preview: String,
    val minutesAgo: Int,
    val bundledCount: Int = 1,
    val timestampLabel: String,
    val timestampMs: Long = 0L,
    val sbnKey: String = "",
    val holdReason: String? = null,
    val isPinned: Boolean = false,
    val isRead: Boolean = false,
    val snoozedUntilMs: Long = 0L,
    val duplicateCount: Int = 1,
    val duplicateTimestamps: List<Long> = emptyList(),
    val channelTag: String = "",
) {
    val isSnoozed: Boolean
        get() = snoozedUntilMs > System.currentTimeMillis()
}

data class ActiveBanner(
    val id: String,
    val appId: String,
    val appName: String,
    val appColor: Color,
    val appIconKey: String,
    val sender: String,
    val preview: String,
    val exceptionReason: String? = null,
)

data class DailyStat(
    val dayLabel: String,
    val allowed: Int,
    val held: Int,
)

enum class HyperOsProfile(
    val label: String,
    val subtitle: String,
    val supportsRecentsLock: Boolean = false,
    val supportsAutostartSetting: Boolean = true,
    val supportsFloatingWindowStep: Boolean = true,
    val autostartTitle: String = "Enable background autostart",
    val autostartSubtitle: String = "Allows NotiCap to resume automatically after reboot",
    val batterySubtitle: String = "Prevents Android from putting NotiCap to sleep",
    val note: String? = null,
) {
    UNIVERSAL(
        label = "Standard Android",
        subtitle = "Pixel, Motorola, Nothing, Sony & stock Android devices",
        supportsRecentsLock = false,
        supportsAutostartSetting = false,
        supportsFloatingWindowStep = false,
        batterySubtitle = "Set Battery usage to Unrestricted so NotiCap stays active",
        note = "Stock Android doesn't need vendor autostart or Recents lock. Just allow unrestricted battery & turn off Pause unused activity.",
    ),
    SAMSUNG(
        label = "Samsung One UI",
        subtitle = "Galaxy devices with Sleeping apps & Battery limits",
        supportsRecentsLock = true,
        supportsAutostartSetting = false,
        supportsFloatingWindowStep = true,
        batterySubtitle = "Set to Unrestricted and exclude NotiCap from Sleeping apps",
        note = "On Galaxy phones, add NotiCap to Never sleeping apps under Battery settings.",
    ),
    ONEPLUS_OPPO(
        label = "OnePlus / Oppo / Realme",
        subtitle = "OxygenOS, ColorOS & Realme UI background launch rules",
        supportsRecentsLock = true,
        supportsAutostartSetting = true,
        supportsFloatingWindowStep = true,
        autostartTitle = "Allow Auto-launch",
        autostartSubtitle = "Allows NotiCap to stay active after closing apps",
        batterySubtitle = "Allow background activity and disable battery optimization",
    ),
    VIVO_HONOR(
        label = "Vivo / iQOO / Honor",
        subtitle = "Funtouch OS, OriginOS & MagicOS power guards",
        supportsRecentsLock = true,
        supportsAutostartSetting = true,
        supportsFloatingWindowStep = true,
        autostartTitle = "Enable Auto-start",
        autostartSubtitle = "Required so the system doesn't kill the listener",
        batterySubtitle = "Allow high background power usage / manual launch",
    ),
    STANDARD(
        label = "Xiaomi / HyperOS",
        subtitle = "Full MIUI / HyperOS with Recents lock & floating windows",
        supportsRecentsLock = true,
        supportsAutostartSetting = true,
        supportsFloatingWindowStep = true,
        autostartTitle = "Enable Autostart",
        autostartSubtitle = "Allows NotiCap to resume after a phone reboot",
        batterySubtitle = "Set Battery Saver to No restrictions",
    ),
    BUDGET_GLOBAL(
        label = "Budget / Global HyperOS",
        subtitle = "Stripped builds without Split screen, Recents lock, or floating windows",
        supportsRecentsLock = false,
        supportsAutostartSetting = true,
        supportsFloatingWindowStep = false,
        autostartTitle = "Enable Autostart",
        autostartSubtitle = "Allows NotiCap to resume after a phone reboot",
        batterySubtitle = "Set Battery Saver to No restrictions",
        note = "Split screen, Recents lock, and Floating windows are often stripped on global/budget HyperOS phones and are skipped automatically.",
    ),
}

data class KeepAliveChecklist(
    val notificationAccess: Boolean = false,
    val postNotifications: Boolean = false,
    val autostartEnabled: Boolean = false,
    val batteryNoRestrictions: Boolean = false,
    val lockedInRecents: Boolean = false,
    val pauseUnusedOff: Boolean = false,
    val floatingOffForLimited: Boolean = false,
) {
    fun completedCount(profile: HyperOsProfile): Int {
        var count = 0
        if (notificationAccess) count++
        if (postNotifications) count++
        if (batteryNoRestrictions) count++
        if (profile.supportsAutostartSetting && autostartEnabled) count++
        if (profile.supportsRecentsLock && lockedInRecents) count++ else if (!profile.supportsRecentsLock && pauseUnusedOff) count++
        if (profile.supportsFloatingWindowStep && floatingOffForLimited) count++
        return count
    }

    fun totalCount(profile: HyperOsProfile): Int {
        var total = 4
        if (profile.supportsAutostartSetting) total++
        if (profile.supportsFloatingWindowStep) total++
        return total
    }
}

data class ToastMessage(
    val id: Long,
    val text: String,
    val actionLabel: String? = null,
    val isUndoClearHeld: Boolean = false,
)

enum class BellHatCosmetic(val label: String, val cost: Int, val symbol: String) {
    SANTA_CAP("Santa Cap", 0, "cap"),
    GOLDEN_STAR("Gold Star", 25, "star"),
    PINE_WREATH("Pine Wreath", 40, "pine"),
    FROST_CROWN("Frost Crown", 60, "crown"),
    SPARKLE_HALO("New Year Halo", 85, "spark"),
}

enum class AmbientEffect(val label: String, val cost: Int) {
    OFF("Off", 0),
    GENTLE_SNOW("Gentle Snow", 0),
    GOLD_SPARKLES("Gold Sparkles", 35),
}

data class NotiCapUiState(
    val showOnboarding: Boolean = true,
    val onboardingStep: Int = 0,
    val currentTab: MainTab = MainTab.HOME,
    val selectedAppId: String? = null,
    val masterEnabled: Boolean = true,
    val serviceRunning: Boolean = false,
    val listenerPermissionGranted: Boolean = false,
    val postNotifPermissionGranted: Boolean = false,
    val batteryUnrestricted: Boolean = false,
    val focusSecondsRemaining: Int = 0,
    val focusDurationMinutes: Int = 0,
    val simulatedHour: Int = 14,
    val simulatedDay: Int = 1,
    val globalDefaultLimit: Int = 3,
    val globalDefaultWindow: LimitWindow = LimitWindow.DAY,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val accentPalette: AccentPalette = AccentPalette.OCEAN,
    val autoEventThemeEnabled: Boolean = true,
    val festivalPreviewMode: FestivalPreviewMode = FestivalPreviewMode.AUTO,
    val liveFestivalState: LiveFestivalState = FestivalEventManager.resolveLocalState(),
    val isSyncingFestival: Boolean = false,
    val fontStyle: AppFontStyle = AppFontStyle.DEFAULT,
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val onlineFeaturesEnabled: Boolean = true,
    val dailyQuote: DailyQuote = QuotesManager.randomLocalQuote(),
    val isFetchingQuote: Boolean = false,
    val hyperOsProfile: HyperOsProfile = HyperOsProfile.UNIVERSAL,
    val kofiSupportedAmount: Int? = null,
    val holidaySoundEnabled: Boolean = true,
    val calmCoins: Int = 20,
    val unlockedCosmetics: Set<String> = setOf("SANTA_CAP", "OFF", "GENTLE_SNOW"),
    val equippedHat: BellHatCosmetic = BellHatCosmetic.SANTA_CAP,
    val equippedEffect: AmbientEffect = AmbientEffect.OFF,
    val isArcadeOpen: Boolean = false,
    val autoLearningEnabled: Boolean = true,
    val learningPeriodDays: Int = 7,
    val lastBackupLabel: String = "No backup yet",
    val countryCode: String = "GLOBAL",
    val cloudBackupUserName: String = "",
    val cloudFolderUri: String = "",
    val cloudLastSyncLabel: String = "",
    val isBackingUpToCloud: Boolean = false,
    val apps: List<ManagedApp> = emptyList(),
    val channelCaps: List<ChannelCap> = emptyList(),
    val heldNotifications: List<HeldNotification> = emptyList(),
    val weeklyStats: List<DailyStat> = emptyList(),
    val checklist: KeepAliveChecklist = KeepAliveChecklist(),
    val activeBanner: ActiveBanner? = null,
    val searchQuery: String = "",
    val heldSearchQuery: String = "",
    val heldFilter: HeldFilter = HeldFilter.ALL,
    val heldAppFilterId: String? = null,
    val appsFilter: AppsFilter = AppsFilter.ALL,
    val selectedAppIdsForBulk: Set<String> = emptySet(),
    val isDemoSheetOpen: Boolean = false,
    val toast: ToastMessage? = null,
    val recentlyClearedHeldIds: List<Long> = emptyList(),
    val dismissedCountToday: Int = 0,
    val allowedExceptionsToday: Int = 0,
    val exactHeldToday: Int = 0,
    val exactAllowedToday: Int = 0,
    val exactHeldWeek: Int = 0,
    val exactAllowedWeek: Int = 0,
    val heldInboxCount: Int = 0,
    val soundBucketPack: SoundBucketPack = SoundBucketPack.CALM_ZEN,
    val playStartSound: Boolean = true,
    val playHeldSound: Boolean = false,
    val dailyMilestoneTarget: Int = 25,
    val leaderboardNickname: String = "",
    val leaderboardPublic: Boolean = true,
    val isLeaderboardOpen: Boolean = false,
    val activePreset: CapPreset? = null,
    val showOptionalExtras: Boolean = false,
    // New QoL UI State
    val healthCheckReport: HealthCheckReport = HealthCheckReport(),
    val isTestingListener: Boolean = false,
    val digestEnabled: Boolean = false,
    val digestTimesCsv: String = "13:00,18:00",
    val inboxLockEnabled: Boolean = false,
    val inboxUnlockedInSession: Boolean = false,
    val autoPurgeDays: Int = 0,
    val repeatBreakthroughEnabled: Boolean = true,
    val recurringFocusEnabled: Boolean = false,
    val recurringFocusActiveNow: Boolean = false,
    val recurringFocusDaysCsv: String = "2,3,4,5,6",
    val recurringFocusStartMinutes: Int = 540,
    val recurringFocusEndMinutes: Int = 720,
    val calmModeEnabled: Boolean = false,
    val focusMinutesToday: Int = 0,
    val focusMinutesWeek: Int = 0,
    val focusStreakDays: Int = 0,
    val streakFreezeAvailable: Boolean = true,
    val isReady: Boolean = false,
) {
    val totalAllowedToday: Int get() = maxOf(exactAllowedToday, apps.sumOf { it.allowedToday })
    val totalHeldToday: Int get() = maxOf(heldInboxCount, heldNotifications.size)
    val totalHeldRecordedToday: Int get() = maxOf(exactHeldToday, apps.sumOf { it.heldToday })
    val isFocusActive: Boolean get() = focusSecondsRemaining > 0 || recurringFocusActiveNow
    val hasMissingRequiredPermission: Boolean
        get() = !listenerPermissionGranted || !postNotifPermissionGranted
    val pendingSuggestionsCount: Int
        get() = apps.count { it.mode == AppMode.AUTO && it.signals.suggestionState == SuggestionState.PENDING }
    val effectiveFestivalTheme: FestivalThemeId
        get() = when (festivalPreviewMode) {
            FestivalPreviewMode.AUTO -> if (autoEventThemeEnabled) liveFestivalState.activeTheme else FestivalThemeId.NORMAL
            FestivalPreviewMode.NORMAL -> FestivalThemeId.NORMAL
            FestivalPreviewMode.NEW_YEAR -> FestivalThemeId.NEW_YEAR
            FestivalPreviewMode.CHRISTMAS -> FestivalThemeId.CHRISTMAS
            FestivalPreviewMode.EARTH_DAY -> FestivalThemeId.EARTH_DAY
        }
    val effectiveAccentPalette: AccentPalette
        get() = when {
            festivalPreviewMode != FestivalPreviewMode.AUTO -> effectiveFestivalTheme.palette
            autoEventThemeEnabled -> liveFestivalState.activeTheme.palette
            else -> accentPalette
        }
}
