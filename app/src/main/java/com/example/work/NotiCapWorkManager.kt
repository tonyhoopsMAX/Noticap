package com.example.work

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.MainActivity
import com.example.R
import com.example.data.db.NotiCapRepository
import com.example.util.DeviceIntegration
import com.example.util.FocusAndStreakManager
import java.util.Calendar
import java.util.concurrent.TimeUnit

class ScheduledDigestWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repo = NotiCapRepository(applicationContext)
        val prefs = repo.preferences.getOnce()
        val now = System.currentTimeMillis()

        // 1. Run Auto-Purge of unpinned held items when configured
        if (prefs.autoPurgeDays > 0) {
            val cutoff = now - prefs.autoPurgeDays.toLong() * 24L * 60L * 60L * 1000L
            repo.dao.autoPurgeUnpinnedHeldOlderThan(cutoff)
        }

        // 2. Check Scheduled Digest slots
        if (!prefs.digestEnabled) return Result.success()
        if (!DeviceIntegration.isPostNotificationsGranted(applicationContext)) return Result.success()

        val slots = DigestScheduler.parseDigestSlots(prefs.digestTimesCsv)
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val todayKey = FocusAndStreakManager.currentDateKey(now)

        val dueSlot = slots.firstOrNull { slot ->
            val slotMin = slot.first * 60 + slot.second
            val key = "${todayKey}_${slot.first}:${slot.second}"
            nowMinutes in slotMin..(slotMin + 45) && prefs.lastDigestSentKey != key
        } ?: return Result.success()

        val unreadHeld = repo.dao.getHeldEventsOnce().filter { !it.isRead }
        if (unreadHeld.isEmpty()) return Result.success()

        val sent = DigestScheduler.postDigestNotification(applicationContext, unreadHeld)
        if (sent) {
            val sentKey = "${todayKey}_${dueSlot.first}:${dueSlot.second}"
            repo.preferences.update { it.setLastDigestSentKey(sentKey) }
        }
        return Result.success()
    }
}

class SnoozeWakeupWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val eventId = inputData.getLong(KEY_EVENT_ID, -1L)
        if (eventId <= 0L) return Result.success()

        val repo = NotiCapRepository(applicationContext)
        val event = repo.dao.getEventById(eventId) ?: return Result.success()
        repo.dao.setHeldSnoozedUntil(eventId, 0L)

        if (!event.inHeldInbox) return Result.success()
        if (!DeviceIntegration.isPostNotificationsGranted(applicationContext)) return Result.success()

        DeviceIntegration.createNotificationChannels(applicationContext)
        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            applicationContext,
            eventId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(applicationContext, DeviceIntegration.DIGEST_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_noticap_stat)
            .setContentTitle("Snoozed alert from ${event.appName}")
            .setContentText("${event.sender}: ${event.preview}")
            .setStyle(NotificationCompat.BigTextStyle().bigText("${event.sender}: ${event.preview}"))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(30_000 + eventId.toInt(), notif)
        }
        return Result.success()
    }

    companion object {
        const val KEY_EVENT_ID = "event_id"
    }
}

object DigestScheduler {

    private const val PERIODIC_DIGEST_WORK = "noticap_periodic_digest_and_purge"
    private const val DIGEST_NOTIF_ID = 9501

    fun ensureScheduled(context: Context) {
        val request = PeriodicWorkRequestBuilder<ScheduledDigestWorker>(15, TimeUnit.MINUTES)
            .build()
        runCatching {
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                PERIODIC_DIGEST_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }

    fun scheduleSnoozeReminder(context: Context, eventId: Long, delayMs: Long) {
        val req = OneTimeWorkRequestBuilder<SnoozeWakeupWorker>()
            .setInitialDelay(delayMs.coerceAtLeast(5_000L), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(SnoozeWakeupWorker.KEY_EVENT_ID to eventId))
            .build()
        runCatching {
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                "noticap_snooze_$eventId",
                ExistingWorkPolicy.REPLACE,
                req,
            )
        }
    }

    fun parseDigestSlots(csv: String): List<Pair<Int, Int>> =
        csv.split(',')
            .mapNotNull { token ->
                val parts = token.trim().split(':')
                if (parts.size != 2) return@mapNotNull null
                val h = parts[0].toIntOrNull()?.coerceIn(0, 23) ?: return@mapNotNull null
                val m = parts[1].toIntOrNull()?.coerceIn(0, 59) ?: return@mapNotNull null
                h to m
            }
            .distinct()

    fun formatSlot(hour: Int, minute: Int): String =
        "%02d:%02d".format(hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    suspend fun sendPreviewDigestNow(context: Context): Boolean {
        val repo = NotiCapRepository(context.applicationContext)
        val held = repo.dao.getHeldEventsOnce()
        val items = held.filter { !it.isRead }.ifEmpty { held }.take(6)
        if (items.isEmpty()) return false
        return postDigestNotification(context, items)
    }

    fun postDigestNotification(
        context: Context,
        items: List<com.example.data.db.NotificationEventEntity>,
    ): Boolean {
        if (items.isEmpty() || !DeviceIntegration.isPostNotificationsGranted(context)) return false
        DeviceIntegration.createNotificationChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            DIGEST_NOTIF_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val inboxStyle = NotificationCompat.InboxStyle()
            .setBigContentTitle("${items.size} held notifications in NotiCap")
            .setSummaryText("Scheduled NotiCap Digest")
        items.take(5).forEach { ev ->
            val countTag = if (ev.duplicateCount > 1) " (×${ev.duplicateCount})" else ""
            inboxStyle.addLine("${ev.appName}$countTag — ${ev.sender}: ${ev.preview.take(70)}")
        }
        val extraCount = (items.size - 5).coerceAtLeast(0)
        if (extraCount > 0) {
            inboxStyle.addLine("+ $extraCount more inside Held Inbox")
        }

        val notif = NotificationCompat.Builder(context, DeviceIntegration.DIGEST_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_noticap_stat)
            .setContentTitle("NotiCap Digest · ${items.size} held alerts")
            .setContentText("Tap to review quietly in your Held Inbox")
            .setStyle(inboxStyle)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(DIGEST_NOTIF_ID, notif)
            true
        }.getOrDefault(false)
    }
}
