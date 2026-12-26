package com.example.util

import com.example.data.db.NotiCapPreferences
import com.example.data.db.StoredPreferences
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class HealthCheckReport(
    val checkedAtMs: Long = System.currentTimeMillis(),
    val listenerConnected: Boolean = false,
    val postAlertsGranted: Boolean = false,
    val batteryUnrestricted: Boolean = false,
    val probeSucceeded: Boolean? = null,
    val probeLatencyMs: Long? = null,
    val summary: String = "Tap Run check to test live notification interception",
)

object FocusAndStreakManager {

    fun isRecurringFocusActive(prefs: StoredPreferences, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!prefs.recurringFocusEnabled) return false
        val days = parseDaysCsv(prefs.recurringFocusDaysCsv)
        if (days.isEmpty()) return false
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val start = prefs.recurringFocusStartMinutes.coerceIn(0, 1439)
        val end = prefs.recurringFocusEndMinutes.coerceIn(0, 1439)
        if (start == end) return false
        return if (start < end) {
            dayOfWeek in days && minuteOfDay in start until end
        } else {
            // Overnight schedule (e.g. 22:00 - 06:00)
            val prevDay = if (dayOfWeek == Calendar.SUNDAY) Calendar.SATURDAY else dayOfWeek - 1
            (dayOfWeek in days && minuteOfDay >= start) || (prevDay in days && minuteOfDay < end)
        }
    }

    fun parseDaysCsv(csv: String): Set<Int> =
        csv.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in Calendar.SUNDAY..Calendar.SATURDAY }
            .toSet()

    fun formatMinutesOfDay(minutes: Int): String {
        val m = minutes.coerceIn(0, 1439)
        val h = m / 60
        val min = m % 60
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, min)
        }
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
    }

    fun currentDateKey(nowMs: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))

    fun currentWeekKey(nowMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            timeInMillis = nowMs
        }
        val year = cal.get(Calendar.YEAR)
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        return "%04d-W%02d".format(Locale.US, year, week)
    }

    fun daysBetweenDateKeys(olderKey: String, newerKey: String): Int? {
        if (olderKey.isBlank() || newerKey.isBlank()) return null
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val d1 = runCatching { fmt.parse(olderKey) }.getOrNull() ?: return null
        val d2 = runCatching { fmt.parse(newerKey) }.getOrNull() ?: return null
        val diff = ((d2.time - d1.time) / (24L * 60L * 60L * 1000L)).toInt()
        return diff
    }

    suspend fun recordCompletedFocusMinutes(
        preferences: NotiCapPreferences,
        minutes: Int,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        val safeMinutes = minutes.coerceAtLeast(1)
        val prefs = preferences.getOnce()
        val todayKey = currentDateKey(nowMs)
        val weekKey = currentWeekKey(nowMs)

        val nextToday = if (prefs.focusMinutesDateKey == todayKey) {
            prefs.focusMinutesToday + safeMinutes
        } else {
            safeMinutes
        }
        val nextWeek = if (prefs.focusMinutesWeekKey == weekKey) {
            prefs.focusMinutesWeek + safeMinutes
        } else {
            safeMinutes
        }

        // Weekly Streak Freeze automatically refills at the start of a new week
        var freezeAvailable = if (prefs.streakFreezeLastRefillWeek != weekKey) {
            true
        } else {
            prefs.streakFreezeAvailable
        }
        var refillWeek = if (prefs.streakFreezeLastRefillWeek != weekKey) {
            weekKey
        } else {
            prefs.streakFreezeLastRefillWeek
        }

        val dayDiff = daysBetweenDateKeys(prefs.lastFocusStreakDateKey, todayKey)
        val nextStreak = when {
            prefs.lastFocusStreakDateKey.isBlank() -> 1
            dayDiff == null -> 1
            dayDiff <= 0 -> prefs.focusStreakDays.coerceAtLeast(1)
            dayDiff == 1 -> prefs.focusStreakDays.coerceAtLeast(0) + 1
            dayDiff == 2 && freezeAvailable -> {
                freezeAvailable = false
                refillWeek = weekKey
                prefs.focusStreakDays.coerceAtLeast(0) + 1
            }
            else -> 1
        }

        preferences.update { ed ->
            ed.setFocusStats(
                todayMinutes = nextToday,
                weekMinutes = nextWeek,
                dateKey = todayKey,
                weekKey = weekKey,
                streakDays = nextStreak,
                lastStreakDateKey = todayKey,
                freezeAvailable = freezeAvailable,
                freezeRefillWeek = refillWeek,
            )
        }
    }
}
