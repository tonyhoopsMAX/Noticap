package com.example.data.widget

import android.content.Context
import org.json.JSONObject

enum class WidgetShape(val label: String, val subtitle: String) {
    CIRCLE("Pixel Circle", "Expressive circular badge widget"),
    CLOUD("Pixel Cloud", "Soft scalloped cloud silhouette"),
    PILL_CARD("Pixel Card", "Rounded expressive glance card"),
}

enum class WidgetMetricFocus(val label: String) {
    HELD_TODAY("Held today"),
    FOCUS_TIMER("Focus status"),
    BATTERY_RAM("Battery & RAM"),
    TOP_APP("Noisiest app"),
}

enum class WidgetColorTheme(
    val label: String,
    val bgColorArgb: Int,
    val accentColorArgb: Int,
    val onBgColorArgb: Int,
    val onAccentColorArgb: Int,
) {
    SKY_BLUE(
        label = "Pixel Sky",
        bgColorArgb = 0xFFDCEBFF.toInt(),
        accentColorArgb = 0xFF0B63F6.toInt(),
        onBgColorArgb = 0xFF00205A.toInt(),
        onAccentColorArgb = 0xFFFFFFFF.toInt(),
    ),
    MINT_EMERALD(
        label = "Fresh Mint",
        bgColorArgb = 0xFFD1FAEB.toInt(),
        accentColorArgb = 0xFF00A870.toInt(),
        onBgColorArgb = 0xFF003220.toInt(),
        onAccentColorArgb = 0xFFFFFFFF.toInt(),
    ),
    SUN_AMBER(
        label = "Sunshine",
        bgColorArgb = 0xFFFFF0C7.toInt(),
        accentColorArgb = 0xFFD98200.toInt(),
        onBgColorArgb = 0xFF3E2200.toInt(),
        onAccentColorArgb = 0xFFFFFFFF.toInt(),
    ),
    CORAL_ROSE(
        label = "Coral Pop",
        bgColorArgb = 0xFFFFDFE6.toInt(),
        accentColorArgb = 0xFFE03558.toInt(),
        onBgColorArgb = 0xFF490012.toInt(),
        onAccentColorArgb = 0xFFFFFFFF.toInt(),
    ),
    BERRY_VIOLET(
        label = "Iris Glow",
        bgColorArgb = 0xFFEAE3FF.toInt(),
        accentColorArgb = 0xFF6B4EFF.toInt(),
        onBgColorArgb = 0xFF210F66.toInt(),
        onAccentColorArgb = 0xFFFFFFFF.toInt(),
    ),
}

data class CustomWidgetSpec(
    val title: String = "Held Quietly",
    val subtitle: String = "NotiCap Next",
    val shape: WidgetShape = WidgetShape.CLOUD,
    val metricFocus: WidgetMetricFocus = WidgetMetricFocus.HELD_TODAY,
    val colorTheme: WidgetColorTheme = WidgetColorTheme.SKY_BLUE,
    val showStatusBadge: Boolean = true,
) {
    fun toJson(): String = JSONObject().apply {
        put("title", title)
        put("subtitle", subtitle)
        put("shape", shape.name)
        put("metricFocus", metricFocus.name)
        put("colorTheme", colorTheme.name)
        put("showStatusBadge", showStatusBadge)
    }.toString()

    companion object {
        fun fromJson(raw: String?): CustomWidgetSpec {
            if (raw.isNullOrBlank()) return CustomWidgetSpec()
            return runCatching {
                val obj = JSONObject(raw)
                CustomWidgetSpec(
                    title = obj.optString("title").ifBlank { "Held Quietly" }.take(28),
                    subtitle = obj.optString("subtitle").ifBlank { "NotiCap Next" }.take(36),
                    shape = WidgetShape.entries.firstOrNull { it.name == obj.optString("shape") } ?: WidgetShape.CLOUD,
                    metricFocus = WidgetMetricFocus.entries.firstOrNull { it.name == obj.optString("metricFocus") }
                        ?: WidgetMetricFocus.HELD_TODAY,
                    colorTheme = WidgetColorTheme.entries.firstOrNull { it.name == obj.optString("colorTheme") }
                        ?: WidgetColorTheme.SKY_BLUE,
                    showStatusBadge = obj.optBoolean("showStatusBadge", true),
                )
            }.getOrDefault(CustomWidgetSpec())
        }
    }
}

data class WidgetLiveSnapshot(
    val heldToday: Int = 0,
    val allowedToday: Int = 0,
    val batteryPercent: Int = -1,
    val ramSavedKb: Double = 0.0,
    val focusActive: Boolean = false,
    val focusLabel: String = "Ready",
    val topAppName: String = "All quiet",
    val topAppCount: Int = 0,
    val masterEnabled: Boolean = true,
)

/**
 * Lightweight SharedPreferences bridge so Android home screen AppWidgets can
 * render fresh metrics and the user's AI-customized widget spec even in a background process.
 */
object WidgetStateStore {
    private const val PREFS_NAME = "noticap_widget_state"
    private const val KEY_SPEC_JSON = "spec_json"
    private const val KEY_HELD = "held_today"
    private const val KEY_ALLOWED = "allowed_today"
    private const val KEY_BATTERY = "battery_pct"
    private const val KEY_RAM_KB = "ram_saved_kb"
    private const val KEY_FOCUS_ACTIVE = "focus_active"
    private const val KEY_FOCUS_LABEL = "focus_label"
    private const val KEY_TOP_APP = "top_app_name"
    private const val KEY_TOP_COUNT = "top_app_count"
    private const val KEY_MASTER = "master_enabled"

    fun saveSpec(context: Context, spec: CustomWidgetSpec) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SPEC_JSON, spec.toJson())
            .apply()
    }

    fun loadSpec(context: Context): CustomWidgetSpec {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SPEC_JSON, null)
        return CustomWidgetSpec.fromJson(raw)
    }

    fun saveLiveSnapshot(context: Context, snapshot: WidgetLiveSnapshot) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_HELD, snapshot.heldToday)
            .putInt(KEY_ALLOWED, snapshot.allowedToday)
            .putInt(KEY_BATTERY, snapshot.batteryPercent)
            .putFloat(KEY_RAM_KB, snapshot.ramSavedKb.toFloat())
            .putBoolean(KEY_FOCUS_ACTIVE, snapshot.focusActive)
            .putString(KEY_FOCUS_LABEL, snapshot.focusLabel)
            .putString(KEY_TOP_APP, snapshot.topAppName)
            .putInt(KEY_TOP_COUNT, snapshot.topAppCount)
            .putBoolean(KEY_MASTER, snapshot.masterEnabled)
            .apply()
    }

    fun loadLiveSnapshot(context: Context): WidgetLiveSnapshot {
        val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return WidgetLiveSnapshot(
            heldToday = p.getInt(KEY_HELD, 0),
            allowedToday = p.getInt(KEY_ALLOWED, 0),
            batteryPercent = p.getInt(KEY_BATTERY, -1),
            ramSavedKb = p.getFloat(KEY_RAM_KB, 0f).toDouble(),
            focusActive = p.getBoolean(KEY_FOCUS_ACTIVE, false),
            focusLabel = p.getString(KEY_FOCUS_LABEL, "Ready") ?: "Ready",
            topAppName = p.getString(KEY_TOP_APP, "All quiet") ?: "All quiet",
            topAppCount = p.getInt(KEY_TOP_COUNT, 0),
            masterEnabled = p.getBoolean(KEY_MASTER, true),
        )
    }
}
