package com.example.util

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.Debug
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.view.Display
import com.example.data.HardwareTelemetrySnapshot
import com.example.data.ThermalLevel
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Samples real device hardware, battery, SoC, thermal, memory, and storage metrics
 * using least-privilege Android SDK APIs (zero mock values, graceful fallbacks).
 */
object HardwareTelemetrySampler {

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

        val thermalLevel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pm != null) {
            when (runCatching { pm.currentThermalStatus }.getOrDefault(-1)) {
                PowerManager.THERMAL_STATUS_NONE -> ThermalLevel.NONE
                PowerManager.THERMAL_STATUS_LIGHT -> ThermalLevel.LIGHT
                PowerManager.THERMAL_STATUS_MODERATE -> ThermalLevel.MODERATE
                PowerManager.THERMAL_STATUS_SEVERE -> ThermalLevel.SEVERE
                PowerManager.THERMAL_STATUS_CRITICAL -> ThermalLevel.CRITICAL
                PowerManager.THERMAL_STATUS_EMERGENCY,
                PowerManager.THERMAL_STATUS_SHUTDOWN,
                -> ThermalLevel.EMERGENCY
                else -> ThermalLevel.UNKNOWN
            }
        } else {
            ThermalLevel.UNKNOWN
        }

        val socVendor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MANUFACTURER.takeIf { it.isNotBlank() && !it.equals(Build.UNKNOWN, true) }
                ?: Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
        } else {
            Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
        }
        val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.takeIf { it.isNotBlank() && !it.equals(Build.UNKNOWN, true) }
                ?: Build.HARDWARE.ifBlank { Build.BOARD }
        } else {
            Build.HARDWARE.ifBlank { Build.BOARD }
        }
        val hardwareBoard = listOf(Build.HARDWARE, Build.BOARD)
            .filter { it.isNotBlank() && !it.equals(Build.UNKNOWN, true) }
            .distinct()
            .joinToString(" · ")
            .ifBlank { "Unavailable" }
        val abi = Build.SUPPORTED_ABIS?.firstOrNull().orEmpty().ifBlank { "Unavailable" }

        val cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val cpuFreqSummary = readCpuFreqSummary(cpuCores)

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

        val refreshHz = runCatching {
            val dm = context.getSystemService(DisplayManager::class.java)
            dm?.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate?.roundToInt()?.takeIf { it > 0 }
        }.getOrNull()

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
            socManufacturer = socVendor,
            socModel = socModel,
            hardwareBoard = hardwareBoard,
            supportedAbi = abi,
            cpuCoreCount = cpuCores,
            cpuFreqMhzSummary = cpuFreqSummary,
            thermalLevel = thermalLevel,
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
            displayRefreshHz = refreshHz,
        )
    }

    private fun normalizeCurrentToMa(raw: Int?): Float? {
        if (raw == null || raw == Int.MIN_VALUE || raw == 0) return null
        val absRaw = abs(raw)
        // Most Android devices report microamps; some report milliamps directly
        return if (absRaw > 10_000) raw / 1000f else raw.toFloat()
    }

    private fun readCpuFreqSummary(coreCount: Int): String {
        val freqs = (0 until coreCount.coerceAtMost(16)).mapNotNull { idx ->
            runCatching {
                val f = File("/sys/devices/system/cpu/cpu$idx/cpufreq/scaling_cur_freq")
                if (f.canRead()) {
                    val khz = f.readText().trim().toLongOrNull()
                    if (khz != null && khz > 0L) (khz / 1000L).toInt() else null
                } else null
            }.getOrNull()
        }
        if (freqs.isEmpty()) return "OS restricted ($coreCount cores)"
        val minMhz = freqs.minOrNull() ?: return "Unavailable"
        val maxMhz = freqs.maxOrNull() ?: return "Unavailable"
        return if (minMhz == maxMhz) "$maxMhz MHz" else "$minMhz–$maxMhz MHz"
    }
}
