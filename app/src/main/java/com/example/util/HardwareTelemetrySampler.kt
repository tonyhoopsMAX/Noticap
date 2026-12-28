package com.example.util

import android.app.ActivityManager
import android.app.Notification
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Debug
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.service.notification.StatusBarNotification
import com.example.data.HardwareTelemetrySnapshot
import kotlin.math.abs
import kotlin.math.roundToInt

data class NotifResourceFootprint(
    val payloadBytes: Int,
    val bitmapBytes: Int,
    val estimatedRamBytes: Int,
    val wakeWeight: Int,
    val uidNetDeltaBytes: Long,
)

/**
 * Measures system Battery/RAM health and per-notification status-bar resource overhead
 * (payload bytes, attached bitmaps, estimated SystemUI inflation RAM, wake weight, and
 * UID network byte deltas when exposed by Android OS).
 */
object HardwareTelemetrySampler {

    private val lastUidTrafficBytesByPkg = mutableMapOf<String, Long>()

    /** Conservative estimate for one SystemUI-inflated notification icon. */
    private const val STANDARD_LARGE_ICON_BYTES = 12 * 1024

    /**
     * Image-bearing notification extras.
     *
     * Notification.EXTRA_LARGE_ICON_BIG is @hide in AOSP and is not part of the
     * public SDK, so it cannot be referenced from an app and is not read here.
     */
    private val IMAGE_EXTRA_KEYS = listOf(
        Notification.EXTRA_PICTURE,
        Notification.EXTRA_LARGE_ICON,
    )

    fun sample(context: Context): HardwareTelemetrySnapshot {
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale.toFloat()).roundToInt() else -1

        val statusInt = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = statusInt == BatteryManager.BATTERY_STATUS_CHARGING ||
            statusInt == BatteryManager.BATTERY_STATUS_FULL
        val batteryStatusLabel = when (statusInt) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Idle / Plugged"
            else -> "Unavailable"
        }

        val plugInt = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val plugSource = when (plugInt) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC Adapter"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            BatteryManager.BATTERY_PLUGGED_DOCK -> "Dock"
            else -> "Battery"
        }

        val healthInt = batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1) ?: -1
        val healthLabel = when (healthInt) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Degraded"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over-voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unavailable"
        }

        val tech = batteryIntent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)
            ?.takeIf { it.isNotBlank() } ?: "Unavailable"
        val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val tempC = if (tempTenths != Int.MIN_VALUE && tempTenths > -500 && tempTenths < 1500) {
            tempTenths / 10f
        } else {
            null
        }

        val currentNowRaw = bm?.let {
            runCatching { it.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) }.getOrNull()
        }
        val currentAvgRaw = bm?.let {
            runCatching { it.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE) }.getOrNull()
        }
        val currentNowMa = normalizeCurrentToMa(currentNowRaw)
        val currentAvgMa = normalizeCurrentToMa(currentAvgRaw)
        val powerWatts = if (voltageMv > 0 && currentNowMa != null) {
            (voltageMv / 1000f) * (abs(currentNowMa) / 1000f)
        } else {
            null
        }

        val chargeCounterRaw = bm?.let {
            runCatching { it.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER) }.getOrNull()
        }
        val chargeCounterMah = chargeCounterRaw?.takeIf { it > 0 && it != Int.MIN_VALUE }?.let { raw ->
            if (raw > 50_000) raw / 1000 else raw
        }

        val directCap = bm?.let {
            runCatching { it.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) }
                .getOrNull()?.takeIf { cap -> cap in 0..100 }
        }

        val memInfo = ActivityManager.MemoryInfo()
        val hasMem = runCatching { am?.getMemoryInfo(memInfo); am != null }.getOrDefault(false)
        val ramTotalMb = if (hasMem) memInfo.totalMem / (1024L * 1024L) else 0L
        val ramAvailMb = if (hasMem) memInfo.availMem / (1024L * 1024L) else 0L
        val lowMem = hasMem && memInfo.lowMemory

        val statFs = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val storageTotalGb = statFs?.let { it.totalBytes.toFloat() / (1024f * 1024f * 1024f) } ?: 0f
        val storageFreeGb = statFs?.let { it.availableBytes.toFloat() / (1024f * 1024f * 1024f) } ?: 0f

        val pssMb = runCatching {
            val dmi = Debug.MemoryInfo()
            Debug.getMemoryInfo(dmi)
            dmi.totalPss / 1024f
        }.getOrDefault(0f)

        val secPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Build.VERSION.SECURITY_PATCH.ifBlank { "Unavailable" }
        } else {
            "Unavailable"
        }

        val devModel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}".trim()

        return HardwareTelemetrySnapshot(
            sampledAtMs = System.currentTimeMillis(),
            batteryPercent = batteryPct,
            isCharging = isCharging,
            plugSource = plugSource,
            batteryStatusLabel = batteryStatusLabel,
            batteryHealthLabel = healthLabel,
            batteryTechnology = tech,
            batteryVoltageMv = voltageMv,
            batteryTempCelsius = tempC,
            batteryCurrentNowMa = currentNowMa,
            batteryCurrentAvgMa = currentAvgMa,
            batteryPowerWatts = powerWatts,
            chargeCounterMah = chargeCounterMah,
            capacityPercentDirect = directCap,
            isBatterySaverOn = pm?.isPowerSaveMode == true,
            isDeviceIdleDoze = pm?.isDeviceIdleMode == true,
            ramTotalMb = ramTotalMb,
            ramAvailableMb = ramAvailMb,
            isLowMemory = lowMem,
            storageTotalGb = storageTotalGb,
            storageFreeGb = storageFreeGb,
            processPssMb = pssMb,
            deviceModel = devModel,
            androidRelease = "Android ${Build.VERSION.RELEASE}",
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = secPatch,
        )
    }

    @Suppress("DEPRECATION")
    fun measureNotificationFootprint(
        context: Context,
        sbn: StatusBarNotification,
        notification: Notification,
    ): NotifResourceFootprint {
        val extras = notification.extras
        var payloadBytes = 0

        fun addCharSeq(cs: CharSequence?) {
            if (cs != null) payloadBytes += cs.length * 2
        }

        if (extras != null) {
            addCharSeq(extras.getCharSequence(Notification.EXTRA_TITLE))
            addCharSeq(extras.getCharSequence(Notification.EXTRA_TEXT))
            addCharSeq(extras.getCharSequence(Notification.EXTRA_BIG_TEXT))
            addCharSeq(extras.getCharSequence(Notification.EXTRA_SUB_TEXT))
            addCharSeq(extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE))
            addCharSeq(extras.getCharSequence(Notification.EXTRA_INFO_TEXT))
            addCharSeq(extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT))
            extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.forEach { addCharSeq(it) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                extras.getParcelableArray(Notification.EXTRA_MESSAGES)?.forEach { parcel ->
                    val b = parcel as? Bundle ?: return@forEach
                    addCharSeq(b.getCharSequence("text"))
                    addCharSeq(b.getCharSequence("sender"))
                }
            }
        }
        val actionsCount = notification.actions?.size ?: 0
        notification.actions?.forEach { addCharSeq(it.title) }

        var bitmapBytes = 0
        var sawIcon = false
        if (extras != null) {
            // These extras are polymorphic, so they are read as Any and type-checked.
            // The reified getParcelable<Bitmap>() helper compiles to an unchecked cast
            // and throws ClassCastException whenever the framework returns an Icon.
            for (key in IMAGE_EXTRA_KEYS) {
                val image = extras.extraAsAny(key)
                if (image is Icon) sawIcon = true
                bitmapBytes += imageFootprintBytes(image)
            }
        }
        // Measuring an Icon properly means decoding it, which is too expensive to do for
        // every notification (and Icon.loadDrawable can itself throw), so record a
        // conservative SystemUI-sized estimate instead.
        if (bitmapBytes == 0 && (sawIcon || notification.getLargeIcon() != null)) {
            bitmapBytes += STANDARD_LARGE_ICON_BYTES // Standard SystemUI avatar bitmap cache footprint
        }

        val remoteViewsCount = listOfNotNull(
            notification.contentView,
            notification.bigContentView,
            notification.headsUpContentView,
        ).size

        // SystemUI StatusBarNotification inflation baseline + RemoteViews + action buttons + actual media/text
        val systemUiOverheadBytes = (48 * 1024) +
            (remoteViewsCount * 24 * 1024) +
            (actionsCount * 12 * 1024)
        val estimatedRamBytes = systemUiOverheadBytes + payloadBytes + bitmapBytes

        var wakeWeight = 1
        val isHighPriority = notification.priority >= Notification.PRIORITY_HIGH ||
            notification.category == Notification.CATEGORY_CALL ||
            notification.category == Notification.CATEGORY_ALARM
        if (isHighPriority) wakeWeight++
        if (notification.fullScreenIntent != null || notification.headsUpContentView != null) wakeWeight++
        if (notification.sound != null || notification.vibrate != null || notification.defaults != 0) wakeWeight++
        if (bitmapBytes > 0 || actionsCount >= 2) wakeWeight++
        wakeWeight = wakeWeight.coerceIn(1, 5)

        val uidNetDelta = measureUidTrafficDelta(context, sbn.packageName)

        return NotifResourceFootprint(
            payloadBytes = payloadBytes,
            bitmapBytes = bitmapBytes,
            estimatedRamBytes = estimatedRamBytes,
            wakeWeight = wakeWeight,
            uidNetDeltaBytes = uidNetDelta,
        )
    }

    /**
     * Reads a notification extra without committing to a concrete type.
     *
     * Bundle.getParcelable(key, Class) is the API 33+ overload; below that the
     * deprecated single-argument getParcelable(key) returns a raw Parcelable.
     * Requesting Any::class.java never performs a narrowing cast, so an Icon
     * stored under a Bitmap key comes back as an Icon instead of throwing.
     */
    @Suppress("DEPRECATION")
    private fun Bundle.extraAsAny(key: String): Any? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelable(key, Any::class.java)
        } else {
            getParcelable(key)
        }

    /**
     * Bytes attributed to a single notification image extra.
     *
     * Never casts blindly and never throws: an unknown or null value contributes 0,
     * a recycled bitmap contributes 0, and an Icon is estimated rather than decoded
     * (decoding allocates a bitmap per notification and Icon.loadDrawable can itself
     * throw).
     */
    private fun imageFootprintBytes(image: Any?): Int = when (image) {
        is Bitmap -> if (image.isRecycled) 0 else image.allocationByteCount.coerceAtLeast(0)
        is Icon -> STANDARD_LARGE_ICON_BYTES
        else -> 0
    }

    private fun measureUidTrafficDelta(context: Context, packageName: String): Long {
        val uid = runCatching {
            context.packageManager.getApplicationInfo(packageName, 0).uid
        }.getOrNull() ?: return -1L

        val rx = TrafficStats.getUidRxBytes(uid)
        val tx = TrafficStats.getUidTxBytes(uid)
        if (rx < 0L || tx < 0L) {
            return -1L // TrafficStats.UNSUPPORTED or OS-sandboxed for cross-UID access
        }
        val currentTotal = rx + tx
        return synchronized(lastUidTrafficBytesByPkg) {
            val prev = lastUidTrafficBytesByPkg[packageName]
            lastUidTrafficBytesByPkg[packageName] = currentTotal
            if (prev == null) {
                0L
            } else {
                (currentTotal - prev).coerceAtLeast(0L)
            }
        }
    }

    private fun normalizeCurrentToMa(raw: Int?): Float? {
        if (raw == null || raw == Int.MIN_VALUE || raw == 0) return null
        val absRaw = abs(raw)
        return if (absRaw > 10_000) raw / 1000f else raw.toFloat()
    }
}
