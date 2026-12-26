package com.example.util

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AccentPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class FestivalThemeId(
    val label: String,
    val palette: AccentPalette,
    val useFestiveIcon: Boolean,
    val splashBgLight: Color,
    val greeting: String,
    val chipLabel: String?,
) {
    NORMAL(
        label = "Everyday Calm",
        palette = AccentPalette.OCEAN,
        useFestiveIcon = false,
        splashBgLight = Color(0xFFC8EFDC),
        greeting = "Everyday calm theme",
        chipLabel = null,
    ),
    NEW_YEAR(
        label = "New Year",
        palette = AccentPalette.LAVENDER,
        useFestiveIcon = false,
        splashBgLight = Color(0xFFE8DEFF),
        greeting = "Happy New Year!",
        chipLabel = "New Year",
    ),
    VALENTINE(
        label = "Valentine's",
        palette = AccentPalette.SUNSET,
        useFestiveIcon = false,
        splashBgLight = Color(0xFFFFDDD0),
        greeting = "Spread a little kindness today",
        chipLabel = "Valentine's",
    ),
    WOMENS_DAY(
        label = "Women's Day",
        palette = AccentPalette.LAVENDER,
        useFestiveIcon = false,
        splashBgLight = Color(0xFFE8DEFF),
        greeting = "Celebrating Women's Day",
        chipLabel = "Women's Day",
    ),
    EARTH_DAY(
        label = "Earth Day",
        palette = AccentPalette.FOREST,
        useFestiveIcon = false,
        splashBgLight = Color(0xFFCBF2E0),
        greeting = "Happy Earth Day",
        chipLabel = "Earth Day",
    ),
    AUTUMN_HALLOWEEN(
        label = "Autumn / Halloween",
        palette = AccentPalette.SUNSET,
        useFestiveIcon = false,
        splashBgLight = Color(0xFFFFE5CC),
        greeting = "Cozy autumn vibes",
        chipLabel = "Autumn",
    ),
    CHRISTMAS(
        label = "Winter & Christmas",
        palette = AccentPalette.HOLIDAY,
        useFestiveIcon = true,
        splashBgLight = Color(0xFFD2F1E1),
        greeting = "Season's greetings!",
        chipLabel = "Holiday",
    ),
}

enum class FestivalPreviewMode(val label: String) {
    AUTO("Auto (Live)"),
    NORMAL("Normal"),
    NEW_YEAR("New Year"),
    CHRISTMAS("Holiday"),
    EARTH_DAY("Earth Day"),
}

data class LiveFestivalState(
    val activeTheme: FestivalThemeId = FestivalThemeId.NORMAL,
    val activeEventTitle: String = FestivalThemeId.NORMAL.label,
    val nextEventTitle: String = "New Year's Day",
    val nextEventDateLabel: String = "Jan 1",
    val daysUntilNextEvent: Int = 7,
    val isLiveFromInternet: Boolean = false,
    val lastSyncedLabel: String = "Calendar",
)

/**
 * Resolves the app's dynamic worldwide festival / event theme.
 * After Christmas (Dec 25 onward), NotiCap automatically returns to the calm everyday theme
 * and everyday bell icon until New Year (Dec 30–Jan 2) or the next worldwide event arrives.
 * When online access is enabled, syncs live worldwide holidays from Nager.Date over HTTPS.
 */
object FestivalEventManager {

    private const val HOLIDAY_API_URL = "https://date.nager.at/api/v3/NextPublicHolidaysWorldwide"

    fun resolveLocalState(nowMs: Long = System.currentTimeMillis()): LiveFestivalState {
        val active = resolveCalendarFestival(nowMs)
        val (nextTitle, nextDateLabel, daysAway) = resolveNextCalendarEvent(nowMs)
        return LiveFestivalState(
            activeTheme = active,
            activeEventTitle = active.label,
            nextEventTitle = nextTitle,
            nextEventDateLabel = nextDateLabel,
            daysUntilNextEvent = daysAway,
            isLiveFromInternet = false,
            lastSyncedLabel = "Calendar",
        )
    }

    fun resolveCalendarFestival(nowMs: Long = System.currentTimeMillis()): FestivalThemeId {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val month = cal.get(Calendar.MONTH) + 1 // 1..12
        val day = cal.get(Calendar.DAY_OF_MONTH)

        return when {
            // Christmas window ends after Dec 24 so post-Christmas immediately switches back to Everyday Calm
            month == 12 && day in 18..24 -> FestivalThemeId.CHRISTMAS
            // New Year celebration window
            (month == 12 && day >= 30) || (month == 1 && day <= 2) -> FestivalThemeId.NEW_YEAR
            // Valentine's
            month == 2 && day in 13..14 -> FestivalThemeId.VALENTINE
            // International Women's Day
            month == 3 && day == 8 -> FestivalThemeId.WOMENS_DAY
            // Earth Day
            month == 4 && day in 21..22 -> FestivalThemeId.EARTH_DAY
            // Autumn / Halloween
            (month == 10 && day >= 28) || (month == 11 && day == 1) -> FestivalThemeId.AUTUMN_HALLOWEEN
            // Normal calm everyday theme everywhere else (including Dec 25–29!)
            else -> FestivalThemeId.NORMAL
        }
    }

    private fun resolveNextCalendarEvent(nowMs: Long): Triple<String, String, Int> {
        val today = startOfDay(nowMs)
        val year = Calendar.getInstance().apply { timeInMillis = nowMs }.get(Calendar.YEAR)
        val fmt = SimpleDateFormat("MMM d", Locale.getDefault())

        val candidates = listOf(
            dateMillis(year, 1, 1) to "New Year's Day",
            dateMillis(year, 2, 14) to "Valentine's Day",
            dateMillis(year, 3, 8) to "Women's Day",
            dateMillis(year, 4, 22) to "Earth Day",
            dateMillis(year, 10, 31) to "Halloween",
            dateMillis(year, 12, 24) to "Christmas Eve",
            dateMillis(year + 1, 1, 1) to "New Year's Day",
        )

        val upcoming = candidates.firstOrNull { (ms, _) -> ms > today }
            ?: (dateMillis(year + 1, 1, 1) to "New Year's Day")

        val daysAway = ((upcoming.first - today) / 86_400_000L).toInt().coerceAtLeast(1)
        return Triple(upcoming.second, fmt.format(Date(upcoming.first)), daysAway)
    }

    suspend fun fetchLiveEventState(
        allowOnline: Boolean,
        countryCode: String = "GLOBAL",
        nowMs: Long = System.currentTimeMillis(),
    ): LiveFestivalState = withContext(Dispatchers.IO) {
        val fallback = resolveLocalState(nowMs)
        if (!allowOnline) return@withContext fallback

        val normalized = countryCode.trim().uppercase(Locale.US)
        val parsed = runCatching {
            if (normalized.length == 2 && normalized != "GL") {
                fetchFromNagerApi(
                    url = "https://date.nager.at/api/v3/NextPublicHolidays/$normalized",
                    nowMs = nowMs,
                    fallback = fallback,
                )
            } else null
        }.getOrNull() ?: runCatching {
            fetchFromNagerApi(url = HOLIDAY_API_URL, nowMs = nowMs, fallback = fallback)
        }.getOrNull()

        parsed ?: fallback
    }

    private fun fetchFromNagerApi(url: String, nowMs: Long, fallback: LiveFestivalState): LiveFestivalState? {
        val body = httpGet(url) ?: return null
        val arr = JSONArray(body)
        if (arr.length() == 0) return null

        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val displayFmt = SimpleDateFormat("MMM d", Locale.getDefault())
        val todayStr = isoFmt.format(Date(nowMs))
        val todayStart = startOfDay(nowMs)

        var matchedToday: Pair<FestivalThemeId, String>? = null
        var nearestGlobal: Triple<Long, String, String>? = null

        for (i in 0 until arr.length().coerceAtMost(80)) {
            val obj = arr.optJSONObject(i) ?: continue
            val dateStr = obj.optString("date").trim()
            val name = obj.optString("name").trim()
            val isGlobal = obj.optBoolean("global", false)
            if (dateStr.isEmpty() || name.isEmpty()) continue

            val eventMs = runCatching { isoFmt.parse(dateStr)?.time }.getOrNull() ?: continue
            val mappedTheme = mapHolidayNameToTheme(name)

            if (dateStr == todayStr && mappedTheme != null && matchedToday == null) {
                matchedToday = mappedTheme to name
            }

            if (eventMs > todayStart && (isGlobal || mappedTheme != null)) {
                val existing = nearestGlobal
                if (existing == null || eventMs < existing.first) {
                    nearestGlobal = Triple(eventMs, name, displayFmt.format(Date(eventMs)))
                }
            }
        }

        val activeTheme = matchedToday?.first ?: fallback.activeTheme
        val activeTitle = matchedToday?.second ?: activeTheme.label
        val nextTitle = nearestGlobal?.second ?: fallback.nextEventTitle
        val nextDate = nearestGlobal?.third ?: fallback.nextEventDateLabel
        val daysAway = nearestGlobal?.let {
            ((it.first - todayStart) / 86_400_000L).toInt().coerceAtLeast(1)
        } ?: fallback.daysUntilNextEvent

        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        return LiveFestivalState(
            activeTheme = activeTheme,
            activeEventTitle = activeTitle,
            nextEventTitle = nextTitle,
            nextEventDateLabel = nextDate,
            daysUntilNextEvent = daysAway,
            isLiveFromInternet = true,
            lastSyncedLabel = "Live · ${timeFmt.format(Date(nowMs))}",
        )
    }

    private fun mapHolidayNameToTheme(rawName: String): FestivalThemeId? {
        val n = rawName.lowercase(Locale.US)
        return when {
            "new year" in n -> FestivalThemeId.NEW_YEAR
            "valentine" in n -> FestivalThemeId.VALENTINE
            "women" in n -> FestivalThemeId.WOMENS_DAY
            "earth day" in n -> FestivalThemeId.EARTH_DAY
            "halloween" in n -> FestivalThemeId.AUTUMN_HALLOWEEN
            // Keep Christmas strictly out of post-Dec-25 auto-matching
            "christmas" in n -> {
                val cal = Calendar.getInstance()
                val m = cal.get(Calendar.MONTH) + 1
                val d = cal.get(Calendar.DAY_OF_MONTH)
                if (m == 12 && d in 18..24) FestivalThemeId.CHRISTMAS else null
            }
            else -> null
        }
    }

    private fun httpGet(urlString: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4500
                readTimeout = 4500
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "NotiCap/1.0")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    val text = reader.readText()
                    if (text.length <= 65_536) text else null
                }
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun startOfDay(ms: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = ms
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun dateMillis(year: Int, month1Based: Int, day: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month1Based - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
