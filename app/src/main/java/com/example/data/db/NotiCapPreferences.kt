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
import com.example.ui.theme.ThemeMode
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
    val themeMode: ThemeMode = ThemeMode.DARK,
    val hyperOsProfile: HyperOsProfile = HyperOsProfile.UNIVERSAL,
    val autostartDone: Boolean = false,
    val batteryDone: Boolean = false,
    val lockedRecentsDone: Boolean = false,
    val pauseUnusedDone: Boolean = false,
    val floatingOffDone: Boolean = false,
    val activePreset: CapPreset? = null,
    val repeatBreakthroughEnabled: Boolean = true,
    val calmModeEnabled: Boolean = true,
    val autoPurgeDays: Int = 0,
    val autoLearningEnabled: Boolean = false,
    val learningPeriodDays: Int = 7,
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
        val HYPEROS_PROFILE = stringPreferencesKey("hyperos_profile")
        val AUTOSTART_DONE = booleanPreferencesKey("autostart_done")
        val BATTERY_DONE = booleanPreferencesKey("battery_done")
        val LOCKED_RECENTS_DONE = booleanPreferencesKey("locked_recents_done")
        val PAUSE_UNUSED_DONE = booleanPreferencesKey("pause_unused_done")
        val FLOATING_OFF_DONE = booleanPreferencesKey("floating_off_done")
        val ACTIVE_PRESET = stringPreferencesKey("active_preset")
        val REPEAT_BREAKTHROUGH_ENABLED = booleanPreferencesKey("repeat_breakthrough_enabled")
        val CALM_MODE_ENABLED = booleanPreferencesKey("calm_mode_enabled")
        val AUTO_PURGE_DAYS = intPreferencesKey("auto_purge_days")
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
            } ?: ThemeMode.DARK,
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
            calmModeEnabled = p[Keys.CALM_MODE_ENABLED] ?: true,
            autoPurgeDays = p[Keys.AUTO_PURGE_DAYS] ?: 0,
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
        fun setCalmModeEnabled(enabled: Boolean) { prefs[Keys.CALM_MODE_ENABLED] = enabled }
        fun setAutoPurgeDays(days: Int) { prefs[Keys.AUTO_PURGE_DAYS] = days.coerceIn(0, 90) }
    }
}
