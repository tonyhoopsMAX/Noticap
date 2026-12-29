package com.example.data.db

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.CapPreset
import com.example.data.HyperOsProfile
import com.example.data.LimitWindow
import com.example.data.PlanTier
import com.example.data.TelemetryPollInterval
import com.example.data.widget.CustomWidgetSpec
import com.example.ui.theme.AppFontStyle
import com.example.ui.theme.ThemeMode
import com.example.util.AppLanguage
import com.example.util.ShizukuMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.notiCapDataStore: DataStore<Preferences> by preferencesDataStore(name = "noticap_prefs")

data class StoredPreferences(
    val onboardingDone: Boolean = false,
    val onboardingStep: Int = 0,
    val masterEnabled: Boolean = true,
    val focusEndTimeMs: Long = 0L,
    val focusDurationMinutes: Int = 0,
    val globalDefaultLimit: Int = 3,
    val globalDefaultWindow: LimitWindow = LimitWindow.DAY,
    val hyperOsProfile: HyperOsProfile = HyperOsProfile.UNIVERSAL,
    val autostartDone: Boolean = false,
    val batteryDone: Boolean = false,
    val lockedRecentsDone: Boolean = false,
    val pauseUnusedDone: Boolean = false,
    val floatingOffDone: Boolean = false,
    val activePreset: CapPreset? = null,
    val repeatBreakthroughEnabled: Boolean = true,
    val autoPurgeDays: Int = 30,
    val smartDigestEnabled: Boolean = true,
    val telemetryPollInterval: TelemetryPollInterval = TelemetryPollInterval.BALANCED,
    // NotiCap Next Plans, Free Limits & Rewarded Ad Quota (Dev Monthly active by default)
    val planTier: PlanTier = PlanTier.MONTHLY_PRO,
    val isDevMonthlyApplied: Boolean = true,
    val planExpiresAtMs: Long = 0L,
    val usageDateKey: String = todayKey(),
    val cappingActiveElapsedMs: Long = 0L,
    val bonusCappingMs: Long = 0L,
    val bonusAppSlots: Int = 0,
    val metricsPeekUntilMs: Long = 0L,
    val rewardedAdsWatchedToday: Int = 0,
    // Enhanced Engine Precision Stats
    val duplicatesSuppressedToday: Int = 0,
    val burstsCoalescedToday: Int = 0,
    val otpFailOpensToday: Int = 0,
    val lastProbeLatencyMs: Long = -1L,
    // Languages, Fonts, Updates, Shizuku & Changelog
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val appFontStyle: AppFontStyle = AppFontStyle.SPACE_GROTESK,
    val autoUpdateEnabled: Boolean = true,
    val shizukuMode: ShizukuMode = ShizukuMode.NONE,
    val lastSeenChangelogVersion: String = "",
    // Appearance, Sound, Navigation, AI controls & Custom Widget
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val inAppSoundsEnabled: Boolean = true,
    val floatingNavBarEnabled: Boolean = true,
    val navBarBlurEnabled: Boolean = true,
    val aiEnabled: Boolean = true,
    val floatingAiEnabled: Boolean = true,
    val customWidgetSpecJson: String = CustomWidgetSpec().toJson(),
) {
    companion object {
        fun todayKey(nowMs: Long = System.currentTimeMillis()): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
    }
}

class NotiCapPreferences(private val context: Context) {

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val ONBOARDING_STEP = intPreferencesKey("onboarding_step")
        val MASTER_ENABLED = booleanPreferencesKey("master_enabled")
        val FOCUS_END_MS = longPreferencesKey("focus_end_ms")
        val FOCUS_DURATION_MIN = intPreferencesKey("focus_duration_min")
        val GLOBAL_LIMIT = intPreferencesKey("global_limit")
        val GLOBAL_WINDOW = stringPreferencesKey("global_window")
        val HYPEROS_PROFILE = stringPreferencesKey("hyperos_profile")
        val AUTOSTART_DONE = booleanPreferencesKey("autostart_done")
        val BATTERY_DONE = booleanPreferencesKey("battery_done")
        val LOCKED_RECENTS_DONE = booleanPreferencesKey("locked_recents_done")
        val PAUSE_UNUSED_DONE = booleanPreferencesKey("pause_unused_done")
        val FLOATING_OFF_DONE = booleanPreferencesKey("floating_off_done")
        val ACTIVE_PRESET = stringPreferencesKey("active_preset")
        val REPEAT_BREAKTHROUGH_ENABLED = booleanPreferencesKey("repeat_breakthrough_enabled")
        val AUTO_PURGE_DAYS = intPreferencesKey("auto_purge_days")
        val SMART_DIGEST_ENABLED = booleanPreferencesKey("smart_digest_enabled")
        val TELEMETRY_POLL_SEC = intPreferencesKey("telemetry_poll_sec")
        // Plans & Rewards
        val PLAN_TIER = stringPreferencesKey("plan_tier")
        val IS_DEV_MONTHLY = booleanPreferencesKey("is_dev_monthly")
        val PLAN_EXPIRES_MS = longPreferencesKey("plan_expires_ms")
        val USAGE_DATE_KEY = stringPreferencesKey("usage_date_key")
        val CAPPING_ELAPSED_MS = longPreferencesKey("capping_elapsed_ms")
        val BONUS_CAPPING_MS = longPreferencesKey("bonus_capping_ms")
        val BONUS_APP_SLOTS = intPreferencesKey("bonus_app_slots")
        val METRICS_PEEK_UNTIL_MS = longPreferencesKey("metrics_peek_until_ms")
        val REWARDED_ADS_TODAY = intPreferencesKey("rewarded_ads_today")
        // Precision Engine Counters
        val DUP_SUPPRESSED_TODAY = intPreferencesKey("dup_suppressed_today")
        val BURSTS_COALESCED_TODAY = intPreferencesKey("bursts_coalesced_today")
        val OTP_FAILOPENS_TODAY = intPreferencesKey("otp_failopens_today")
        val LAST_PROBE_LATENCY_MS = longPreferencesKey("last_probe_latency_ms")
        // Languages, Fonts, Updates, Shizuku & Changelog
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val APP_FONT_STYLE = stringPreferencesKey("app_font_style")
        val AUTO_UPDATE_ENABLED = booleanPreferencesKey("auto_update_enabled")
        val SHIZUKU_MODE = stringPreferencesKey("shizuku_mode")
        val LAST_SEEN_CHANGELOG_VERSION = stringPreferencesKey("last_seen_changelog_version")
        // Appearance, Sound, Navigation, AI controls & Custom Widget
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val IN_APP_SOUNDS_ENABLED = booleanPreferencesKey("in_app_sounds_enabled")
        val FLOATING_NAV_BAR_ENABLED = booleanPreferencesKey("floating_nav_bar_enabled")
        val NAV_BAR_BLUR_ENABLED = booleanPreferencesKey("nav_bar_blur_enabled")
        val AI_ENABLED = booleanPreferencesKey("ai_enabled")
        val FLOATING_AI_ENABLED = booleanPreferencesKey("floating_ai_enabled")
        val CUSTOM_WIDGET_SPEC_JSON = stringPreferencesKey("custom_widget_spec_json")
    }

    val prefsFlow: Flow<StoredPreferences> = context.notiCapDataStore.data.map { p ->
        val savedDate = p[Keys.USAGE_DATE_KEY] ?: StoredPreferences.todayKey()
        val isSameDay = savedDate == StoredPreferences.todayKey()
        val pollSec = p[Keys.TELEMETRY_POLL_SEC] ?: TelemetryPollInterval.BALANCED.seconds
        StoredPreferences(
            onboardingDone = p[Keys.ONBOARDING_DONE] ?: false,
            onboardingStep = p[Keys.ONBOARDING_STEP] ?: 0,
            masterEnabled = p[Keys.MASTER_ENABLED] ?: true,
            focusEndTimeMs = p[Keys.FOCUS_END_MS] ?: 0L,
            focusDurationMinutes = p[Keys.FOCUS_DURATION_MIN] ?: 0,
            globalDefaultLimit = p[Keys.GLOBAL_LIMIT] ?: 3,
            globalDefaultWindow = p[Keys.GLOBAL_WINDOW]?.let { name ->
                LimitWindow.entries.firstOrNull { it.name == name }
            } ?: LimitWindow.DAY,
            hyperOsProfile = p[Keys.HYPEROS_PROFILE]?.let { name ->
                HyperOsProfile.entries.firstOrNull { it.name == name }
            } ?: com.example.util.DeviceIntegration.detectDeviceProfile(),
            autostartDone = p[Keys.AUTOSTART_DONE] ?: false,
            batteryDone = p[Keys.BATTERY_DONE] ?: false,
            lockedRecentsDone = p[Keys.LOCKED_RECENTS_DONE] ?: false,
            pauseUnusedDone = p[Keys.PAUSE_UNUSED_DONE] ?: false,
            floatingOffDone = p[Keys.FLOATING_OFF_DONE] ?: false,
            activePreset = p[Keys.ACTIVE_PRESET]?.let { name ->
                CapPreset.entries.firstOrNull { it.name == name }
            },
            repeatBreakthroughEnabled = p[Keys.REPEAT_BREAKTHROUGH_ENABLED] ?: true,
            autoPurgeDays = p[Keys.AUTO_PURGE_DAYS] ?: 30,
            smartDigestEnabled = p[Keys.SMART_DIGEST_ENABLED] ?: true,
            telemetryPollInterval = TelemetryPollInterval.entries.firstOrNull { it.seconds == pollSec }
                ?: TelemetryPollInterval.BALANCED,
            planTier = p[Keys.PLAN_TIER]?.let { name ->
                PlanTier.entries.firstOrNull { it.name == name }
            } ?: PlanTier.MONTHLY_PRO,
            isDevMonthlyApplied = p[Keys.IS_DEV_MONTHLY] ?: true,
            planExpiresAtMs = p[Keys.PLAN_EXPIRES_MS] ?: 0L,
            usageDateKey = if (isSameDay) savedDate else StoredPreferences.todayKey(),
            cappingActiveElapsedMs = if (isSameDay) (p[Keys.CAPPING_ELAPSED_MS] ?: 0L) else 0L,
            bonusCappingMs = if (isSameDay) (p[Keys.BONUS_CAPPING_MS] ?: 0L) else 0L,
            bonusAppSlots = if (isSameDay) (p[Keys.BONUS_APP_SLOTS] ?: 0) else 0,
            metricsPeekUntilMs = p[Keys.METRICS_PEEK_UNTIL_MS] ?: 0L,
            rewardedAdsWatchedToday = if (isSameDay) (p[Keys.REWARDED_ADS_TODAY] ?: 0) else 0,
            duplicatesSuppressedToday = if (isSameDay) (p[Keys.DUP_SUPPRESSED_TODAY] ?: 0) else 0,
            burstsCoalescedToday = if (isSameDay) (p[Keys.BURSTS_COALESCED_TODAY] ?: 0) else 0,
            otpFailOpensToday = if (isSameDay) (p[Keys.OTP_FAILOPENS_TODAY] ?: 0) else 0,
            lastProbeLatencyMs = p[Keys.LAST_PROBE_LATENCY_MS] ?: -1L,
            appLanguage = p[Keys.APP_LANGUAGE]?.let { code ->
                AppLanguage.entries.firstOrNull { it.code == code }
            } ?: AppLanguage.ENGLISH,
            appFontStyle = p[Keys.APP_FONT_STYLE]?.let { name ->
                AppFontStyle.entries.firstOrNull { it.name == name }
            } ?: AppFontStyle.SPACE_GROTESK,
            autoUpdateEnabled = p[Keys.AUTO_UPDATE_ENABLED] ?: true,
            shizukuMode = p[Keys.SHIZUKU_MODE]?.let { name ->
                ShizukuMode.entries.firstOrNull { it.name == name }
            } ?: ShizukuMode.NONE,
            lastSeenChangelogVersion = p[Keys.LAST_SEEN_CHANGELOG_VERSION] ?: "",
            themeMode = p[Keys.THEME_MODE]?.let { name ->
                ThemeMode.entries.firstOrNull { it.name == name }
            } ?: ThemeMode.SYSTEM,
            inAppSoundsEnabled = p[Keys.IN_APP_SOUNDS_ENABLED] ?: true,
            floatingNavBarEnabled = p[Keys.FLOATING_NAV_BAR_ENABLED] ?: true,
            navBarBlurEnabled = p[Keys.NAV_BAR_BLUR_ENABLED] ?: true,
            aiEnabled = p[Keys.AI_ENABLED] ?: true,
            floatingAiEnabled = p[Keys.FLOATING_AI_ENABLED] ?: true,
            customWidgetSpecJson = p[Keys.CUSTOM_WIDGET_SPEC_JSON] ?: CustomWidgetSpec().toJson(),
        )
    }

    suspend fun getOnce(): StoredPreferences = withContext(Dispatchers.IO) { prefsFlow.first() }

    suspend fun update(transform: (MutablePrefsEditor) -> Unit) {
        withContext(Dispatchers.IO) {
            context.notiCapDataStore.edit { prefs ->
                transform(MutablePrefsEditor(prefs))
            }
        }
    }

    class MutablePrefsEditor(private val prefs: androidx.datastore.preferences.core.MutablePreferences) {
        fun setOnboardingDone(value: Boolean) { prefs[Keys.ONBOARDING_DONE] = value }
        fun setOnboardingStep(value: Int) { prefs[Keys.ONBOARDING_STEP] = value }
        fun setMasterEnabled(value: Boolean) { prefs[Keys.MASTER_ENABLED] = value }
        fun setFocus(endTimeMs: Long, durationMin: Int) {
            prefs[Keys.FOCUS_END_MS] = endTimeMs
            prefs[Keys.FOCUS_DURATION_MIN] = durationMin
        }
        fun setGlobalDefault(limit: Int, window: LimitWindow) {
            prefs[Keys.GLOBAL_LIMIT] = limit
            prefs[Keys.GLOBAL_WINDOW] = window.name
        }
        fun setHyperOsProfile(profile: HyperOsProfile) { prefs[Keys.HYPEROS_PROFILE] = profile.name }
        fun setAutostartDone(done: Boolean) { prefs[Keys.AUTOSTART_DONE] = done }
        fun setBatteryDone(done: Boolean) { prefs[Keys.BATTERY_DONE] = done }
        fun setLockedRecentsDone(done: Boolean) { prefs[Keys.LOCKED_RECENTS_DONE] = done }
        fun setPauseUnusedDone(done: Boolean) { prefs[Keys.PAUSE_UNUSED_DONE] = done }
        fun setFloatingOffDone(done: Boolean) { prefs[Keys.FLOATING_OFF_DONE] = done }
        fun setActivePreset(preset: CapPreset?) {
            if (preset == null) prefs.remove(Keys.ACTIVE_PRESET) else prefs[Keys.ACTIVE_PRESET] = preset.name
        }
        fun setRepeatBreakthroughEnabled(enabled: Boolean) { prefs[Keys.REPEAT_BREAKTHROUGH_ENABLED] = enabled }
        fun setAutoPurgeDays(days: Int) { prefs[Keys.AUTO_PURGE_DAYS] = days.coerceIn(0, 90) }
        fun setSmartDigestEnabled(enabled: Boolean) { prefs[Keys.SMART_DIGEST_ENABLED] = enabled }
        fun setTelemetryPollInterval(interval: TelemetryPollInterval) { prefs[Keys.TELEMETRY_POLL_SEC] = interval.seconds }
        fun setPlan(tier: PlanTier, isDevMonthly: Boolean, expiresAtMs: Long) {
            prefs[Keys.PLAN_TIER] = tier.name
            prefs[Keys.IS_DEV_MONTHLY] = isDevMonthly
            prefs[Keys.PLAN_EXPIRES_MS] = expiresAtMs
        }
        fun setCappingElapsed(dateKey: String, elapsedMs: Long) {
            prefs[Keys.USAGE_DATE_KEY] = dateKey
            prefs[Keys.CAPPING_ELAPSED_MS] = elapsedMs.coerceAtLeast(0L)
        }
        fun setBonusCappingMs(dateKey: String, bonusMs: Long) {
            prefs[Keys.USAGE_DATE_KEY] = dateKey
            prefs[Keys.BONUS_CAPPING_MS] = bonusMs.coerceAtLeast(0L)
        }
        fun setBonusAppSlots(dateKey: String, slots: Int) {
            prefs[Keys.USAGE_DATE_KEY] = dateKey
            prefs[Keys.BONUS_APP_SLOTS] = slots.coerceAtLeast(0)
        }
        fun setMetricsPeekUntilMs(untilMs: Long) {
            prefs[Keys.METRICS_PEEK_UNTIL_MS] = untilMs.coerceAtLeast(0L)
        }
        fun setRewardedAdsWatchedToday(dateKey: String, count: Int) {
            prefs[Keys.USAGE_DATE_KEY] = dateKey
            prefs[Keys.REWARDED_ADS_TODAY] = count.coerceIn(0, 3)
        }
        fun resetDailyLimits(dateKey: String) {
            prefs[Keys.USAGE_DATE_KEY] = dateKey
            prefs[Keys.CAPPING_ELAPSED_MS] = 0L
            prefs[Keys.BONUS_CAPPING_MS] = 0L
            prefs[Keys.BONUS_APP_SLOTS] = 0
            prefs[Keys.REWARDED_ADS_TODAY] = 0
            prefs[Keys.DUP_SUPPRESSED_TODAY] = 0
            prefs[Keys.BURSTS_COALESCED_TODAY] = 0
            prefs[Keys.OTP_FAILOPENS_TODAY] = 0
        }
        fun setEngineCounters(dateKey: String, dup: Int, bursts: Int, otp: Int) {
            prefs[Keys.USAGE_DATE_KEY] = dateKey
            prefs[Keys.DUP_SUPPRESSED_TODAY] = dup.coerceAtLeast(0)
            prefs[Keys.BURSTS_COALESCED_TODAY] = bursts.coerceAtLeast(0)
            prefs[Keys.OTP_FAILOPENS_TODAY] = otp.coerceAtLeast(0)
        }
        fun setLastProbeLatencyMs(latencyMs: Long) {
            prefs[Keys.LAST_PROBE_LATENCY_MS] = latencyMs
        }
        fun setAppLanguage(language: AppLanguage) {
            prefs[Keys.APP_LANGUAGE] = language.code
        }
        fun setAppFontStyle(style: AppFontStyle) {
            prefs[Keys.APP_FONT_STYLE] = style.name
        }
        fun setAutoUpdateEnabled(enabled: Boolean) {
            prefs[Keys.AUTO_UPDATE_ENABLED] = enabled
        }
        fun setShizukuMode(mode: ShizukuMode) {
            prefs[Keys.SHIZUKU_MODE] = mode.name
        }
        fun setLastSeenChangelogVersion(version: String) {
            prefs[Keys.LAST_SEEN_CHANGELOG_VERSION] = version
        }
        fun setThemeMode(mode: ThemeMode) {
            prefs[Keys.THEME_MODE] = mode.name
        }
        fun setInAppSoundsEnabled(enabled: Boolean) {
            prefs[Keys.IN_APP_SOUNDS_ENABLED] = enabled
        }
        fun setFloatingNavBarEnabled(enabled: Boolean) {
            prefs[Keys.FLOATING_NAV_BAR_ENABLED] = enabled
        }
        fun setNavBarBlurEnabled(enabled: Boolean) {
            prefs[Keys.NAV_BAR_BLUR_ENABLED] = enabled
        }
        fun setAiEnabled(enabled: Boolean) {
            prefs[Keys.AI_ENABLED] = enabled
        }
        fun setFloatingAiEnabled(enabled: Boolean) {
            prefs[Keys.FLOATING_AI_ENABLED] = enabled
        }
        fun setCustomWidgetSpecJson(json: String) {
            prefs[Keys.CUSTOM_WIDGET_SPEC_JSON] = json
        }
    }
}
