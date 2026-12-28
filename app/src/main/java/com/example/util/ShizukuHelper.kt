package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class ShizukuMode(val label: String, val subtitle: String) {
    NONE("Standard", "No elevated bridge — uses Android Notification Access"),
    WIRELESS_DEBUG("Wireless Debug", "Pair Shizuku on Android 11+ using Wireless Debugging"),
    ROOT("Root (su)", "Start/check Shizuku bridge via Magisk / KernelSU / APatch"),
}

data class ShizukuStatusSnapshot(
    val shizukuInstalled: Boolean = false,
    val shizukuVersionName: String? = null,
    val wirelessDebugEnabled: Boolean? = null,
    val devOptionsEnabled: Boolean? = null,
    val rootBinaryDetected: Boolean = false,
    val rootBinaryPath: String? = null,
    val lastProbeOutput: String? = null,
    val checkedAtMs: Long = 0L,
)

object ShizukuHelper {

    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    const val SHIZUKU_DOCS_URL = "https://shizuku.rikka.app/guide/setup/"
    const val WIRELESS_ADB_START_CMD =
        "adb shell sh /storage/emulated/0/Android/data/moe.shizuku.privileged.api/start.sh"
    const val ROOT_START_CMD =
        "su -c \"sh /storage/emulated/0/Android/data/moe.shizuku.privileged.api/start.sh\""

    private val knownSuPaths = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/data/local/su",
        "/data/local/bin/su",
        "/data/local/xbin/su",
        "/su/bin/su",
        "/system/sd/xbin/su",
        "/system/bin/failsafe/su",
        "/vendor/bin/su",
    )

    fun inspectStatus(context: Context): ShizukuStatusSnapshot {
        val pkgInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    SHIZUKU_PACKAGE,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
            }
        }.getOrNull()

        val devEnabled = runCatching {
            Settings.Global.getInt(
                context.contentResolver,
                Settings.Global.DEVELOPMENT_SETTINGS_ENABLED,
                0,
            ) == 1
        }.getOrNull()

        val wifiAdbEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                Settings.Global.getInt(context.contentResolver, "adb_wifi_enabled", 0) == 1
            }.getOrNull()
        } else {
            null
        }

        val detectedSu = knownSuPaths.firstOrNull { path ->
            runCatching { File(path).exists() && File(path).canExecute() }.getOrDefault(false)
        } ?: findSuViaWhich()

        return ShizukuStatusSnapshot(
            shizukuInstalled = pkgInfo != null,
            shizukuVersionName = pkgInfo?.versionName,
            wirelessDebugEnabled = wifiAdbEnabled,
            devOptionsEnabled = devEnabled,
            rootBinaryDetected = detectedSu != null,
            rootBinaryPath = detectedSu,
            checkedAtMs = System.currentTimeMillis(),
        )
    }

    private fun findSuViaWhich(): String? {
        return runCatching {
            val proc = Runtime.getRuntime().exec(arrayOf("which", "su"))
            val path = proc.inputStream.bufferedReader().readLine()?.trim()
            proc.waitFor()
            path?.takeIf { it.isNotEmpty() && File(it).exists() }
        }.getOrNull()
    }

    /**
     * Runs a safe read-only root identity check (`su -c id`) when requested by the user.
     * Triggers the device's Magisk / KernelSU / APatch prompt if rooted.
     */
    suspend fun probeRootIdentity(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val proc = ProcessBuilder("su", "-c", "id")
                .redirectErrorStream(true)
                .start()
            val output = proc.inputStream.bufferedReader().use { it.readText().trim() }
            val exitCode = proc.waitFor()
            if (exitCode == 0 && output.contains("uid=0")) {
                "Root granted: $output"
            } else if (output.isNotBlank()) {
                error("Root denied or unavailable (exit $exitCode): $output")
            } else {
                error("Root access denied (exit $exitCode). Approve NotiCap Next in Magisk/KernelSU or use Wireless Debug.")
            }
        }
    }

    /**
     * Optional helper: if the user explicitly triggers Shizuku startup via Root.
     */
    suspend fun startShizukuViaRoot(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val script = "/storage/emulated/0/Android/data/$SHIZUKU_PACKAGE/start.sh"
            val proc = ProcessBuilder("su", "-c", "sh $script")
                .redirectErrorStream(true)
                .start()
            val output = proc.inputStream.bufferedReader().use { it.readText().trim() }
            val exitCode = proc.waitFor()
            if (exitCode == 0) {
                output.ifBlank { "Shizuku root start script executed successfully." }
            } else {
                error(output.ifBlank { "Failed to start Shizuku via root (exit $exitCode)." })
            }
        }
    }

    fun openDeveloperOptions(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent); true }.getOrDefault(false) ||
            DeviceIntegration.openAppDetailsSettings(context)
    }

    fun openShizukuOrGuide(context: Context): Boolean {
        if (DeviceIntegration.isAppInstalled(context, SHIZUKU_PACKAGE)) {
            return DeviceIntegration.launchApp(context, SHIZUKU_PACKAGE)
        }
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(SHIZUKU_DOCS_URL)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
