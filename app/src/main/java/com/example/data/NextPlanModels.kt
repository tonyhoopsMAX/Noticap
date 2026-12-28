package com.example.data

enum class PlanTier(
    val displayName: String,
    val shortBadge: String,
    val priceLabel: String,
    val billingCycle: String,
    val tagline: String,
    val savingsBadge: String? = null,
    val maxCappedApps: Int,
    val dailyCappingLimitMs: Long,
    val hasDeepMetrics: Boolean,
    val hasAnalyticsTrends: Boolean,
    val hasBackupAndExport: Boolean,
    val hasAllProfiles: Boolean,
    val hasCustomPolling: Boolean,
    val hasUnlimitedChannelCaps: Boolean,
    val hasSmartDigests: Boolean,
    val maxRetentionDays: Int,
) {
    FREE(
        displayName = "Free",
        shortBadge = "FREE",
        priceLabel = "$0",
        billingCycle = "forever",
        tagline = "10 capped apps · 5h/day capping · midnight reset",
        maxCappedApps = 10,
        dailyCappingLimitMs = 5L * 60L * 60L * 1000L,
        hasDeepMetrics = false,
        hasAnalyticsTrends = false,
        hasBackupAndExport = false,
        hasAllProfiles = false,
        hasCustomPolling = false,
        hasUnlimitedChannelCaps = false,
        hasSmartDigests = false,
        maxRetentionDays = 7,
    ),
    DAILY_PASS(
        displayName = "Daily Pass",
        shortBadge = "DAILY",
        priceLabel = "$0.99",
        billingCycle = "24 hours",
        tagline = "24h nonstop unlock for focus sprints & travel days",
        maxCappedApps = Int.MAX_VALUE,
        dailyCappingLimitMs = Long.MAX_VALUE,
        hasDeepMetrics = true,
        hasAnalyticsTrends = false,
        hasBackupAndExport = false,
        hasAllProfiles = false,
        hasCustomPolling = false,
        hasUnlimitedChannelCaps = true,
        hasSmartDigests = true,
        maxRetentionDays = 14,
    ),
    MONTHLY_PRO(
        displayName = "Monthly Pro",
        shortBadge = "PRO",
        priceLabel = "$2.99",
        billingCycle = "per month",
        tagline = "Unlimited capping, per-app Net/RAM/Battery metrics, backup & trends",
        savingsBadge = "DEV ACTIVE",
        maxCappedApps = Int.MAX_VALUE,
        dailyCappingLimitMs = Long.MAX_VALUE,
        hasDeepMetrics = true,
        hasAnalyticsTrends = true,
        hasBackupAndExport = true,
        hasAllProfiles = true,
        hasCustomPolling = false,
        hasUnlimitedChannelCaps = true,
        hasSmartDigests = true,
        maxRetentionDays = 30,
    ),
    ANNUAL_PRO(
        displayName = "Annual Pro",
        shortBadge = "PRO+",
        priceLabel = "$19.99",
        billingCycle = "per year",
        tagline = "Everything in Pro + custom polling, 5 profiles & 90d logs",
        savingsBadge = "SAVE 45%",
        maxCappedApps = Int.MAX_VALUE,
        dailyCappingLimitMs = Long.MAX_VALUE,
        hasDeepMetrics = true,
        hasAnalyticsTrends = true,
        hasBackupAndExport = true,
        hasAllProfiles = true,
        hasCustomPolling = true,
        hasUnlimitedChannelCaps = true,
        hasSmartDigests = true,
        maxRetentionDays = 90,
    );

    val isPaid: Boolean get() = this != FREE
    val hasUnlimitedApps: Boolean get() = maxCappedApps == Int.MAX_VALUE
    val hasNonstopCapping: Boolean get() = dailyCappingLimitMs == Long.MAX_VALUE
}

enum class RewardedAdReward(
    val title: String,
    val subtitle: String,
    val shortAction: String,
) {
    SKIP_RESET_PLUS_2H(
        title = "+2 Hours Nonstop Capping",
        subtitle = "Skip the 5-hour wait and keep capping immediately",
        shortAction = "+2h capping",
    ),
    BONUS_FIVE_SLOTS(
        title = "+5 Extra App Cap Slots",
        subtitle = "Cap up to 5 more noisy apps until midnight reset",
        shortAction = "+5 app slots",
    ),
    METRICS_PEEK_24H(
        title = "24h Deep Metrics Peek",
        subtitle = "Unlock per-app Net, RAM, Battery draw & 7-day leaderboard",
        shortAction = "24h metrics",
    ),
}

object NextPlanConstants {
    const val FREE_BASE_CAPPED_APPS = 10
    const val FREE_BASE_CAPPING_MS = 5L * 60L * 60L * 1000L
    const val MAX_REWARDED_ADS_PER_DAY = 3
    const val AD_BONUS_CAPPING_MS = 2L * 60L * 60L * 1000L
    const val AD_BONUS_APP_SLOTS = 5
    const val AD_METRICS_PEEK_MS = 24L * 60L * 60L * 1000L
    const val DAILY_PASS_DURATION_MS = 24L * 60L * 60L * 1000L
}

data class EntitlementSnapshot(
    val tier: PlanTier = PlanTier.MONTHLY_PRO,
    val isDevMonthlyApplied: Boolean = true,
    val planExpiresAtMs: Long = 0L,
    val usageDateKey: String = "",
    val activeElapsedMs: Long = 0L,
    val bonusCappingMs: Long = 0L,
    val bonusAppSlots: Int = 0,
    val metricsPeekUntilMs: Long = 0L,
    val rewardedAdsWatchedToday: Int = 0,
    val nowMs: Long = System.currentTimeMillis(),
) {
    val effectiveMaxApps: Int
        get() = if (tier.hasUnlimitedApps) Int.MAX_VALUE else tier.maxCappedApps + bonusAppSlots

    val effectiveDailyCappingLimitMs: Long
        get() = if (tier.hasNonstopCapping) Long.MAX_VALUE else tier.dailyCappingLimitMs + bonusCappingMs

    val remainingCappingMs: Long
        get() = if (tier.hasNonstopCapping) Long.MAX_VALUE else (effectiveDailyCappingLimitMs - activeElapsedMs).coerceAtLeast(0L)

    val isDailyLimitExhausted: Boolean
        get() = !tier.hasNonstopCapping && activeElapsedMs >= effectiveDailyCappingLimitMs

    val cappingProgressFraction: Float
        get() = if (tier.hasNonstopCapping) 0f else (activeElapsedMs.toFloat() / effectiveDailyCappingLimitMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    val adsRemainingToday: Int
        get() = (NextPlanConstants.MAX_REWARDED_ADS_PER_DAY - rewardedAdsWatchedToday).coerceAtLeast(0)

    val canWatchRewardedAd: Boolean
        get() = adsRemainingToday > 0

    val hasMetricsPeekActive: Boolean
        get() = metricsPeekUntilMs > nowMs

    val canViewDeepMetrics: Boolean
        get() = tier.hasDeepMetrics || hasMetricsPeekActive

    val canViewAnalyticsTrends: Boolean
        get() = tier.hasAnalyticsTrends || hasMetricsPeekActive

    val activeLabel: String
        get() = if (tier == PlanTier.MONTHLY_PRO && isDevMonthlyApplied) {
            "Monthly Pro · Dev"
        } else {
            tier.displayName
        }
}

enum class TelemetryPollInterval(val seconds: Int, val label: String) {
    FAST(1, "1s"),
    BALANCED(3, "3s"),
    ECO(5, "5s"),
}

data class HardwareTelemetrySnapshot(
    val sampledAtMs: Long = 0L,
    // System Battery
    val batteryPercent: Int = -1,
    val isCharging: Boolean = false,
    val plugSource: String = "Battery",
    val batteryStatusLabel: String = "Unavailable",
    val batteryHealthLabel: String = "Unavailable",
    val batteryTechnology: String = "Unavailable",
    val batteryVoltageMv: Int = -1,
    val batteryTempCelsius: Float? = null,
    val batteryCurrentNowMa: Float? = null,
    val batteryCurrentAvgMa: Float? = null,
    val batteryPowerWatts: Float? = null,
    val chargeCounterMah: Int? = null,
    val capacityPercentDirect: Int? = null,
    val isBatterySaverOn: Boolean = false,
    val isDeviceIdleDoze: Boolean = false,
    // System Memory & Storage
    val ramTotalMb: Long = 0L,
    val ramAvailableMb: Long = 0L,
    val isLowMemory: Boolean = false,
    val storageTotalGb: Float = 0f,
    val storageFreeGb: Float = 0f,
    val processPssMb: Float = 0f,
    // Device OS Context
    val deviceModel: String = "",
    val androidRelease: String = "",
    val sdkInt: Int = 0,
    val securityPatch: String = "Unavailable",
) {
    val ramUsedMb: Long get() = (ramTotalMb - ramAvailableMb).coerceAtLeast(0L)
    val ramUsedFraction: Float
        get() = if (ramTotalMb <= 0L) 0f else (ramUsedMb.toFloat() / ramTotalMb.toFloat()).coerceIn(0f, 1f)
    val storageUsedGb: Float get() = (storageTotalGb - storageFreeGb).coerceAtLeast(0f)
    val storageUsedFraction: Float
        get() = if (storageTotalGb <= 0f) 0f else (storageUsedGb / storageTotalGb).coerceIn(0f, 1f)
}

enum class LeaderboardSort(val label: String) {
    TOTAL_ALERTS("Most Alerts"),
    MOST_HELD("Most Held"),
    RAM_AND_WAKE("RAM & Battery"),
    NETWORK_BYTES("Network"),
}

data class AppResourceMetric(
    val packageName: String,
    val appName: String,
    val totalToday: Int,
    val allowedToday: Int,
    val heldToday: Int,
    val totalPayloadBytes: Long,
    val totalBitmapBytes: Long,
    val totalEstimatedRamBytes: Long,
    val totalWakeWeight: Int,
    val estimatedBatteryDrainMah: Float,
    val estimatedBatterySavedMah: Float,
    val uidNetworkBytes: Long,
    val hasSandboxedNetwork: Boolean,
) {
    val totalRamKb: Float get() = totalEstimatedRamBytes / 1024f
    val payloadKb: Float get() = totalPayloadBytes / 1024f
    val bitmapKb: Float get() = totalBitmapBytes / 1024f
    val avgRamKbPerAlert: Float get() = if (totalToday <= 0) 0f else totalRamKb / totalToday.toFloat()
    val quietRatePercent: Int
        get() = if (totalToday <= 0) 0 else ((heldToday * 100f) / totalToday.toFloat()).toInt().coerceIn(0, 100)

    fun formatNetworkLabel(): String = when {
        uidNetworkBytes > 0L -> formatBytesCompact(uidNetworkBytes)
        hasSandboxedNetwork -> "OS-sandboxed"
        else -> "0 B"
    }

    fun formatRamLabel(): String = formatBytesCompact(totalEstimatedRamBytes)
}

fun formatBytesCompact(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f KB", bytes / 1024f)
        else -> String.format(java.util.Locale.US, "%.2f MB", bytes / (1024f * 1024f))
    }
}

data class EnginePrecisionStats(
    val duplicatesSuppressedToday: Int = 0,
    val burstsCoalescedToday: Int = 0,
    val otpFailOpensToday: Int = 0,
    val lastProbeLatencyMs: Long? = null,
    val estimatedWakeupsAvoidedToday: Int = 0,
    val estimatedMinutesSavedToday: Int = 0,
)

data class AppShareEntry(
    val packageName: String,
    val appName: String,
    val heldCount: Int,
    val allowedCount: Int,
) {
    val total: Int get() = heldCount + allowedCount
}

data class AnalyticsSummary(
    val totalHeld7d: Int = 0,
    val totalAllowed7d: Int = 0,
    val totalExceptions7d: Int = 0,
    val quietRatePercent: Int = 0,
    val avgHeldPerDay: Float = 0f,
    val totalStatusBarRamKbToday: Float = 0f,
    val savedStatusBarRamKbToday: Float = 0f,
    val totalBatterySavedMahToday: Float = 0f,
    val totalMeasuredNetBytesToday: Long = 0L,
    val topNoisyApps: List<AppShareEntry> = emptyList(),
)
