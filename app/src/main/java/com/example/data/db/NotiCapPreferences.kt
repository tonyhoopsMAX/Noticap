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
import com.example.data.AmbientEffect
import com.example.data.BellHatCosmetic
import com.example.data.CapPreset
import com.example.data.HyperOsProfile
import com.example.data.LimitWindow
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.AppFontStyle
import com.example.ui.theme.ThemeMode
import com.example.util.AppLanguage
import com.example.util.FestivalPreviewMode
import com.example.util.SoundBucketPack
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.notiCapDataStore: DataStore<Preferences> by preferencesDataStore(name = "noticap_prefs")

data class StoredPreferences(
    val onboardingDone: Boolean = false,
    val onboardingStep: Int = 0,
    val masterEnabled: Boolean = true,
    val focusEndTimeMs: Long = 0L,
    val focusDurationMinutes: Int = 0,
    val globalDefaultLimit: Int = 3,
    val globalDefaultWindow: LimitWindow = LimitWindow.DAY,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val accentPalette: AccentPalette = AccentPalette.OCEAN,
    val autoEventThemeEnabled: Boolean = true,
    val festivalPreviewMode: FestivalPreviewMode = FestivalPreviewMode.AUTO,
    val hyperOsProfile: HyperOsProfile = HyperOsProfile.UNIVERSAL,
    val holidaySoundEnabled: Boolean = true,
    val calmCoins: Int = 20,
    val unlockedCosmeticsCsv: String = "SANTA_CAP,OFF,GENTLE_SNOW",
    val equippedHat: BellHatCosmetic = BellHatCosmetic.SANTA_CAP,
    val equippedEffect: AmbientEffect = AmbientEffect.GENTLE_SNOW,
    val autoLearningEnabled: Boolean = true,
    val learningPeriodDays: Int = 7,
    val lastBackupMs: Long = 0L,
    val autostartDone: Boolean = false,
    val batteryDone: Boolean = false,
    val lockedRecentsDone: Boolean = false,
    val pauseUnusedDone: Boolean = false,
    val floatingOffDone: Boolean = false,
    val kofiSupportedAmount: Int? = null,
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val fontStyle: AppFontStyle = AppFontStyle.DEFAULT,
    val onlineFeaturesEnabled: Boolean = true,
    val lastQuoteText: String = "",
    val lastQuoteAuthor: String = "",
    val countryCode: String = "GLOBAL",
    val cloudBackupUserName: String = "",
    val cloudFolderUri: String = "",
    val cloudLastSyncLabel: String = "",
    val soundBucketPack: SoundBucketPack = SoundBucketPack.CALM_ZEN,
    val playStartSound: Boolean = true,
    val playHeldSound: Boolean = false,
    val dailyMilestoneTarget: Int = 25,
    val lastMilestoneDateKey: String = "",
    val lastMilestoneNotifiedCount: Int = 0,
    val lastServiceStartSoundMs: Long = 0L,
    val leaderboardNickname: String = "",
    val leaderboardPublic: Boolean = true,
    val activePreset: CapPreset? = null,
    val showOptionalExtras: Boolean = false,
    // New QoL fields (P0-P2)
    val digestEnabled: Boolean = false,
    val digestTimesCsv: String = "13:00,18:00",
    val lastDigestSentKey: String = "",
    val inboxLockEnabled: Boolean = false,
    val autoPurgeDays: Int = 0,
    val repeatBreakthroughEnabled: Boolean = true,
    val recurringFocusEnabled: Boolean = false,
    val recurringFocusDaysCsv: String = "2,3,4,5,6",
    val recurringFocusStartMinutes: Int = 540,
    val recurringFocusEndMinutes: Int = 720,
    val calmModeEnabled: Boolean = false,
    val focusMinutesToday: Int = 0,
    val focusMinutesWeek: Int = 0,
    val focusMinutesDateKey: String = "",
    val focusMinutesWeekKey: String = "",
    val focusStreakDays: Int = 0,
    val lastFocusStreakDateKey: String = "",
    val streakFreezeAvailable: Boolean = true,
    val streakFreezeLastRefillWeek: String = "",
)

class NotiCapPreferences(private val context: Context) {

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val ONBOARDING_STEP = intPreferencesKey("onboarding_step")
        val MASTER_ENABLED = booleanPreferencesKey("master_enabled")
        val FOCUS_END_MS = longPreferencesKey("focus_end_ms")
        val FOCUS_DURATION_MIN = intPreferencesKey("focus_duration_min")
        val GLOBAL_LIMIT = intPreferencesKey("global_limit")
        val GLOBAL_WINDOW = stringPreferencesKey("global_window")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val HYPEROS_PROFILE = stringPreferencesKey("hyperos_profile")
        val AUTO_LEARNING = booleanPreferencesKey("auto_learning")
        val LEARNING_PERIOD = intPreferencesKey("learning_period")
        val LAST_BACKUP_MS = longPreferencesKey("last_backup_ms")
        val AUTOSTART_DONE = booleanPreferencesKey("autostart_done")
        val BATTERY_DONE = booleanPreferencesKey("battery_done")
        val LOCKED_RECENTS_DONE = booleanPreferencesKey("locked_recents_done")
        val PAUSE_UNUSED_DONE = booleanPreferencesKey("pause_unused_done")
        val FLOATING_OFF_DONE = booleanPreferencesKey("floating_off_done")
        val KOFI_AMOUNT = intPreferencesKey("kofi_amount")
        val HOLIDAY_SOUND = booleanPreferencesKey("holiday_sound")
        val CALM_COINS = intPreferencesKey("calm_coins")
        val UNLOCKED_COSMETICS = stringPreferencesKey("unlocked_cosmetics")
        val EQUIPPED_HAT = stringPreferencesKey("equipped_hat")
        val EQUIPPED_EFFECT = stringPreferencesKey("equipped_effect")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val ONLINE_ENABLED = booleanPreferencesKey("online_features_enabled")
        val LAST_QUOTE_TEXT = stringPreferencesKey("last_quote_text")
        val LAST_QUOTE_AUTHOR = stringPreferencesKey("last_quote_author")
        val AUTO_EVENT_THEME = booleanPreferencesKey("auto_event_theme_enabled")
        val FESTIVAL_PREVIEW = stringPreferencesKey("festival_preview_mode")
        val COUNTRY_CODE = stringPreferencesKey("country_code")
        val CLOUD_USER_NAME = stringPreferencesKey("cloud_backup_user_name")
        val CLOUD_FOLDER_URI = stringPreferencesKey("cloud_folder_uri")
        val CLOUD_LAST_SYNC = stringPreferencesKey("cloud_last_sync_label")
        val SOUND_BUCKET_PACK = stringPreferencesKey("sound_bucket_pack")
        val PLAY_START_SOUND = booleanPreferencesKey("play_start_sound")
        val PLAY_HELD_SOUND = booleanPreferencesKey("play_held_sound")
        val DAILY_MILESTONE_TARGET = intPreferencesKey("daily_milestone_target")
        val LAST_MILESTONE_DATE = stringPreferencesKey("last_milestone_date_key")
        val LAST_MILESTONE_COUNT = intPreferencesKey("last_milestone_notified_count")
        val LAST_START_SOUND_MS = longPreferencesKey("last_service_start_sound_ms")
        val LEADERBOARD_NICKNAME = stringPreferencesKey("leaderboard_nickname")
        val LEADERBOARD_PUBLIC = booleanPreferencesKey("leaderboard_public")
        val ACTIVE_PRESET = stringPreferencesKey("active_preset")
        val SHOW_OPTIONAL_EXTRAS = booleanPreferencesKey("show_optional_extras")
        // New QoL keys
        val DIGEST_ENABLED = booleanPreferencesKey("digest_enabled")
        val DIGEST_TIMES_CSV = stringPreferencesKey("digest_times_csv")
        val LAST_DIGEST_SENT_KEY = stringPreferencesKey("last_digest_sent_key")
        val INBOX_LOCK_ENABLED = booleanPreferencesKey("inbox_lock_enabled")
        val AUTO_PURGE_DAYS = intPreferencesKey("auto_purge_days")
        val REPEAT_BREAKTHROUGH_ENABLED = booleanPreferencesKey("repeat_breakthrough_enabled")
        val RECURRING_FOCUS_ENABLED = booleanPreferencesKey("recurring_focus_enabled")
        val RECURRING_FOCUS_DAYS_CSV = stringPreferencesKey("recurring_focus_days_csv")
        val RECURRING_FOCUS_START_MIN = intPreferencesKey("recurring_focus_start_min")
        val RECURRING_FOCUS_END_MIN = intPreferencesKey("recurring_focus_end_min")
        val CALM_MODE_ENABLED = booleanPreferencesKey("calm_mode_enabled")
        val FOCUS_MIN_TODAY = intPreferencesKey("focus_min_today")
        val FOCUS_MIN_WEEK = intPreferencesKey("focus_min_week")
        val FOCUS_MIN_DATE_KEY = stringPreferencesKey("focus_min_date_key")
        val FOCUS_MIN_WEEK_KEY = stringPreferencesKey("focus_min_week_key")
        val FOCUS_STREAK_DAYS = intPreferencesKey("focus_streak_days")
        val LAST_FOCUS_STREAK_DATE_KEY = stringPreferencesKey("last_focus_streak_date_key")
        val STREAK_FREEZE_AVAILABLE = booleanPreferencesKey("streak_freeze_available")
        val STREAK_FREEZE_REFILL_WEEK = stringPreferencesKey("streak_freeze_refill_week")
    }

    val prefsFlow: Flow<StoredPreferences> = context.notiCapDataStore.data.map { p ->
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
            themeMode = p[Keys.THEME_MODE]?.let { name ->
                ThemeMode.entries.firstOrNull { it.name == name }
            } ?: ThemeMode.LIGHT,
            accentPalette = p[Keys.ACCENT_PALETTE]?.let { name ->
                AccentPalette.entries.firstOrNull { it.name == name }
            } ?: AccentPalette.OCEAN,
            autoEventThemeEnabled = p[Keys.AUTO_EVENT_THEME] ?: true,
            festivalPreviewMode = p[Keys.FESTIVAL_PREVIEW]?.let { name ->
                FestivalPreviewMode.entries.firstOrNull { it.name == name }
            } ?: FestivalPreviewMode.AUTO,
            hyperOsProfile = p[Keys.HYPEROS_PROFILE]?.let { name ->
                HyperOsProfile.entries.firstOrNull { it.name == name }
            } ?: com.example.util.DeviceIntegration.detectDeviceProfile(),
            holidaySoundEnabled = p[Keys.HOLIDAY_SOUND] ?: true,
            calmCoins = p[Keys.CALM_COINS] ?: 20,
            unlockedCosmeticsCsv = p[Keys.UNLOCKED_COSMETICS] ?: "SANTA_CAP,OFF,GENTLE_SNOW",
            equippedHat = p[Keys.EQUIPPED_HAT]?.let { name ->
                BellHatCosmetic.entries.firstOrNull { it.name == name }
            } ?: BellHatCosmetic.SANTA_CAP,
            equippedEffect = p[Keys.EQUIPPED_EFFECT]?.let { name ->
                AmbientEffect.entries.firstOrNull { it.name == name }
            } ?: AmbientEffect.GENTLE_SNOW,
            autoLearningEnabled = p[Keys.AUTO_LEARNING] ?: true,
            learningPeriodDays = p[Keys.LEARNING_PERIOD] ?: 7,
            lastBackupMs = p[Keys.LAST_BACKUP_MS] ?: 0L,
            autostartDone = p[Keys.AUTOSTART_DONE] ?: false,
            batteryDone = p[Keys.BATTERY_DONE] ?: false,
            lockedRecentsDone = p[Keys.LOCKED_RECENTS_DONE] ?: false,
            pauseUnusedDone = p[Keys.PAUSE_UNUSED_DONE] ?: false,
            floatingOffDone = p[Keys.FLOATING_OFF_DONE] ?: false,
            kofiSupportedAmount = p[Keys.KOFI_AMOUNT]?.takeIf { it > 0 },
            appLanguage = p[Keys.APP_LANGUAGE]?.let { name ->
                AppLanguage.entries.firstOrNull { it.name == name }
            } ?: AppLanguage.ENGLISH,
            fontStyle = p[Keys.FONT_STYLE]?.let { name ->
                AppFontStyle.entries.firstOrNull { it.name == name }
            } ?: AppFontStyle.DEFAULT,
            onlineFeaturesEnabled = p[Keys.ONLINE_ENABLED] ?: true,
            lastQuoteText = p[Keys.LAST_QUOTE_TEXT] ?: "",
            lastQuoteAuthor = p[Keys.LAST_QUOTE_AUTHOR] ?: "",
            countryCode = p[Keys.COUNTRY_CODE] ?: "GLOBAL",
            cloudBackupUserName = p[Keys.CLOUD_USER_NAME] ?: "",
            cloudFolderUri = p[Keys.CLOUD_FOLDER_URI] ?: "",
            cloudLastSyncLabel = p[Keys.CLOUD_LAST_SYNC] ?: "",
            soundBucketPack = p[Keys.SOUND_BUCKET_PACK]?.let { name ->
                SoundBucketPack.entries.firstOrNull { it.name == name }
            } ?: SoundBucketPack.CALM_ZEN,
            playStartSound = p[Keys.PLAY_START_SOUND] ?: true,
            playHeldSound = p[Keys.PLAY_HELD_SOUND] ?: false,
            dailyMilestoneTarget = (p[Keys.DAILY_MILESTONE_TARGET] ?: 25).coerceIn(5, 500),
            lastMilestoneDateKey = p[Keys.LAST_MILESTONE_DATE] ?: "",
            lastMilestoneNotifiedCount = p[Keys.LAST_MILESTONE_COUNT] ?: 0,
            lastServiceStartSoundMs = p[Keys.LAST_START_SOUND_MS] ?: 0L,
            leaderboardNickname = p[Keys.LEADERBOARD_NICKNAME] ?: "",
            leaderboardPublic = p[Keys.LEADERBOARD_PUBLIC] ?: true,
            activePreset = p[Keys.ACTIVE_PRESET]?.let { name ->
                CapPreset.entries.firstOrNull { it.name == name }
            },
            showOptionalExtras = p[Keys.SHOW_OPTIONAL_EXTRAS] ?: false,
            digestEnabled = p[Keys.DIGEST_ENABLED] ?: false,
            digestTimesCsv = p[Keys.DIGEST_TIMES_CSV] ?: "13:00,18:00",
            lastDigestSentKey = p[Keys.LAST_DIGEST_SENT_KEY] ?: "",
            inboxLockEnabled = p[Keys.INBOX_LOCK_ENABLED] ?: false,
            autoPurgeDays = p[Keys.AUTO_PURGE_DAYS] ?: 0,
            repeatBreakthroughEnabled = p[Keys.REPEAT_BREAKTHROUGH_ENABLED] ?: true,
            recurringFocusEnabled = p[Keys.RECURRING_FOCUS_ENABLED] ?: false,
            recurringFocusDaysCsv = p[Keys.RECURRING_FOCUS_DAYS_CSV] ?: "2,3,4,5,6",
            recurringFocusStartMinutes = p[Keys.RECURRING_FOCUS_START_MIN] ?: 540,
            recurringFocusEndMinutes = p[Keys.RECURRING_FOCUS_END_MIN] ?: 720,
            calmModeEnabled = p[Keys.CALM_MODE_ENABLED] ?: false,
            focusMinutesToday = p[Keys.FOCUS_MIN_TODAY] ?: 0,
            focusMinutesWeek = p[Keys.FOCUS_MIN_WEEK] ?: 0,
            focusMinutesDateKey = p[Keys.FOCUS_MIN_DATE_KEY] ?: "",
            focusMinutesWeekKey = p[Keys.FOCUS_MIN_WEEK_KEY] ?: "",
            focusStreakDays = p[Keys.FOCUS_STREAK_DAYS] ?: 0,
            lastFocusStreakDateKey = p[Keys.LAST_FOCUS_STREAK_DATE_KEY] ?: "",
            streakFreezeAvailable = p[Keys.STREAK_FREEZE_AVAILABLE] ?: true,
            streakFreezeLastRefillWeek = p[Keys.STREAK_FREEZE_REFILL_WEEK] ?: "",
        )
    }

    suspend fun getOnce(): StoredPreferences = prefsFlow.first()

    suspend fun update(transform: (MutablePrefsEditor) -> Unit) {
        context.notiCapDataStore.edit { prefs ->
            transform(MutablePrefsEditor(prefs))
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
        fun setThemeMode(mode: ThemeMode) { prefs[Keys.THEME_MODE] = mode.name }
        fun setAccentPalette(palette: AccentPalette) { prefs[Keys.ACCENT_PALETTE] = palette.name }
        fun setHyperOsProfile(profile: HyperOsProfile) { prefs[Keys.HYPEROS_PROFILE] = profile.name }
        fun setAutoLearning(enabled: Boolean) { prefs[Keys.AUTO_LEARNING] = enabled }
        fun setLearningPeriodDays(days: Int) { prefs[Keys.LEARNING_PERIOD] = days }
        fun setLastBackupMs(ms: Long) { prefs[Keys.LAST_BACKUP_MS] = ms }
        fun setAutostartDone(done: Boolean) { prefs[Keys.AUTOSTART_DONE] = done }
        fun setBatteryDone(done: Boolean) { prefs[Keys.BATTERY_DONE] = done }
        fun setLockedRecentsDone(done: Boolean) { prefs[Keys.LOCKED_RECENTS_DONE] = done }
        fun setPauseUnusedDone(done: Boolean) { prefs[Keys.PAUSE_UNUSED_DONE] = done }
        fun setFloatingOffDone(done: Boolean) { prefs[Keys.FLOATING_OFF_DONE] = done }
        fun setKofiAmount(amount: Int) { prefs[Keys.KOFI_AMOUNT] = amount }
        fun setHolidaySound(enabled: Boolean) { prefs[Keys.HOLIDAY_SOUND] = enabled }
        fun setCalmCoins(coins: Int) { prefs[Keys.CALM_COINS] = coins.coerceAtLeast(0) }
        fun setUnlockedCosmeticsCsv(csv: String) { prefs[Keys.UNLOCKED_COSMETICS] = csv }
        fun setEquippedHat(hat: BellHatCosmetic) { prefs[Keys.EQUIPPED_HAT] = hat.name }
        fun setEquippedEffect(effect: AmbientEffect) { prefs[Keys.EQUIPPED_EFFECT] = effect.name }
        fun setAppLanguage(language: AppLanguage) { prefs[Keys.APP_LANGUAGE] = language.name }
        fun setFontStyle(style: AppFontStyle) { prefs[Keys.FONT_STYLE] = style.name }
        fun setOnlineFeaturesEnabled(enabled: Boolean) { prefs[Keys.ONLINE_ENABLED] = enabled }
        fun setLastQuote(text: String, author: String) {
            prefs[Keys.LAST_QUOTE_TEXT] = text
            prefs[Keys.LAST_QUOTE_AUTHOR] = author
        }
        fun setAutoEventThemeEnabled(enabled: Boolean) { prefs[Keys.AUTO_EVENT_THEME] = enabled }
        fun setFestivalPreviewMode(mode: FestivalPreviewMode) { prefs[Keys.FESTIVAL_PREVIEW] = mode.name }
        fun setCountryCode(code: String) { prefs[Keys.COUNTRY_CODE] = code }
        fun setCloudBackupUserName(name: String) { prefs[Keys.CLOUD_USER_NAME] = name }
        fun setCloudFolder(uri: String, syncLabel: String) {
            prefs[Keys.CLOUD_FOLDER_URI] = uri
            prefs[Keys.CLOUD_LAST_SYNC] = syncLabel
        }
        fun setSoundBucketPack(pack: SoundBucketPack) { prefs[Keys.SOUND_BUCKET_PACK] = pack.name }
        fun setPlayStartSound(enabled: Boolean) { prefs[Keys.PLAY_START_SOUND] = enabled }
        fun setPlayHeldSound(enabled: Boolean) { prefs[Keys.PLAY_HELD_SOUND] = enabled }
        fun setDailyMilestoneTarget(target: Int) { prefs[Keys.DAILY_MILESTONE_TARGET] = target.coerceIn(5, 500) }
        fun setMilestoneProgress(dateKey: String, count: Int) {
            prefs[Keys.LAST_MILESTONE_DATE] = dateKey
            prefs[Keys.LAST_MILESTONE_COUNT] = count
        }
        fun setLastServiceStartSoundMs(ms: Long) { prefs[Keys.LAST_START_SOUND_MS] = ms }
        fun setLeaderboardNickname(name: String) { prefs[Keys.LEADERBOARD_NICKNAME] = name.take(30) }
        fun setLeaderboardPublic(isPublic: Boolean) { prefs[Keys.LEADERBOARD_PUBLIC] = isPublic }
        fun setActivePreset(preset: CapPreset?) {
            if (preset == null) prefs.remove(Keys.ACTIVE_PRESET) else prefs[Keys.ACTIVE_PRESET] = preset.name
        }
        fun setShowOptionalExtras(enabled: Boolean) { prefs[Keys.SHOW_OPTIONAL_EXTRAS] = enabled }

        fun setDigestConfig(enabled: Boolean, timesCsv: String) {
            prefs[Keys.DIGEST_ENABLED] = enabled
            prefs[Keys.DIGEST_TIMES_CSV] = timesCsv
        }
        fun setLastDigestSentKey(key: String) { prefs[Keys.LAST_DIGEST_SENT_KEY] = key }
        fun setInboxLockEnabled(enabled: Boolean) { prefs[Keys.INBOX_LOCK_ENABLED] = enabled }
        fun setAutoPurgeDays(days: Int) { prefs[Keys.AUTO_PURGE_DAYS] = days.coerceIn(0, 90) }
        fun setRepeatBreakthroughEnabled(enabled: Boolean) { prefs[Keys.REPEAT_BREAKTHROUGH_ENABLED] = enabled }
        fun setRecurringFocusConfig(
            enabled: Boolean,
            daysCsv: String,
            startMinutes: Int,
            endMinutes: Int,
        ) {
            prefs[Keys.RECURRING_FOCUS_ENABLED] = enabled
            prefs[Keys.RECURRING_FOCUS_DAYS_CSV] = daysCsv
            prefs[Keys.RECURRING_FOCUS_START_MIN] = startMinutes.coerceIn(0, 1439)
            prefs[Keys.RECURRING_FOCUS_END_MIN] = endMinutes.coerceIn(0, 1439)
        }
        fun setCalmModeEnabled(enabled: Boolean) { prefs[Keys.CALM_MODE_ENABLED] = enabled }
        fun setFocusStats(
            todayMinutes: Int,
            weekMinutes: Int,
            dateKey: String,
            weekKey: String,
            streakDays: Int,
            lastStreakDateKey: String,
            freezeAvailable: Boolean,
            freezeRefillWeek: String,
        ) {
            prefs[Keys.FOCUS_MIN_TODAY] = todayMinutes.coerceAtLeast(0)
            prefs[Keys.FOCUS_MIN_WEEK] = weekMinutes.coerceAtLeast(0)
            prefs[Keys.FOCUS_MIN_DATE_KEY] = dateKey
            prefs[Keys.FOCUS_MIN_WEEK_KEY] = weekKey
            prefs[Keys.FOCUS_STREAK_DAYS] = streakDays.coerceAtLeast(0)
            prefs[Keys.LAST_FOCUS_STREAK_DATE_KEY] = lastStreakDateKey
            prefs[Keys.STREAK_FREEZE_AVAILABLE] = freezeAvailable
            prefs[Keys.STREAK_FREEZE_REFILL_WEEK] = freezeRefillWeek
        }
    }
}
