package com.example

import android.app.Application
import android.app.Notification
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppMode
import com.example.data.AppResourceMetric
import com.example.data.CapPreset
import com.example.data.EntitlementSnapshot
import com.example.data.LeaderboardSort
import com.example.data.LimitWindow
import com.example.data.MainTab
import com.example.data.NextPlanConstants
import com.example.data.PlanTier
import com.example.data.db.FilterVerdict
import com.example.data.db.NotiCapRepository
import com.example.util.HardwareTelemetrySampler
import com.example.viewmodel.NotiCapViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ViewModelLaunchTest {
    @Test
    fun `instantiate NotiCapViewModel and verify NotiCap Next defaults and leaderboard sort`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val store = androidx.lifecycle.ViewModelStore()
        try {
            val factory = ViewModelProvider.AndroidViewModelFactory.getInstance(app)
            val vm = ViewModelProvider(store, factory)[NotiCapViewModel::class.java]
            assertEquals(5, MainTab.entries.size)
            assertTrue(MainTab.entries.contains(MainTab.METRICS))
            assertEquals(MainTab.HOME, vm.uiState.value.currentTab)
            assertEquals(PlanTier.MONTHLY_PRO, vm.uiState.value.entitlement.tier)
            assertTrue("Dev Monthly Pro should be applied by default", vm.uiState.value.entitlement.isDevMonthlyApplied)
            assertTrue("Master filtering should default ON", vm.uiState.value.masterEnabled)
            assertEquals(LeaderboardSort.TOTAL_ALERTS, vm.uiState.value.leaderboardSort)

            vm.setLeaderboardSort(LeaderboardSort.RAM_AND_WAKE)
            assertEquals(LeaderboardSort.RAM_AND_WAKE, vm.uiState.value.leaderboardSort)

            vm.setLeaderboardSort(LeaderboardSort.NETWORK_BYTES)
            assertEquals(LeaderboardSort.NETWORK_BYTES, vm.uiState.value.leaderboardSort)

            assertEquals(com.example.util.AppLanguage.ENGLISH, vm.uiState.value.appLanguage)
            assertEquals(com.example.ui.theme.AppFontStyle.SPACE_GROTESK, vm.uiState.value.appFontStyle)
            assertTrue(vm.uiState.value.autoUpdateEnabled)
            assertEquals(com.example.util.ShizukuMode.NONE, vm.uiState.value.shizukuMode)
            assertEquals(com.example.ui.theme.ThemeMode.SYSTEM, vm.uiState.value.themeMode)
            assertTrue(vm.uiState.value.inAppSoundsEnabled)
            assertTrue(vm.uiState.value.floatingNavBarEnabled)
            assertTrue(vm.uiState.value.navBarBlurEnabled)
            assertTrue(vm.uiState.value.aiEnabled)
            assertTrue(vm.uiState.value.floatingAiEnabled)
        } finally {
            store.clear()
        }
    }

    @Test
    fun `custom widget spec round trips json and renders all pixel shapes`() {
        val original = com.example.data.widget.CustomWidgetSpec(
            title = "Mint Guard",
            subtitle = "Zero clutter",
            shape = com.example.data.widget.WidgetShape.CLOUD,
            metricFocus = com.example.data.widget.WidgetMetricFocus.BATTERY_RAM,
            colorTheme = com.example.data.widget.WidgetColorTheme.MINT_EMERALD,
            showStatusBadge = true,
        )
        val restored = com.example.data.widget.CustomWidgetSpec.fromJson(original.toJson())
        assertEquals(original, restored)

        val snap = com.example.data.widget.WidgetLiveSnapshot(
            heldToday = 14,
            batteryPercent = 82,
            ramSavedKb = 640.5,
            focusActive = false,
            masterEnabled = true,
        )
        com.example.data.widget.WidgetShape.entries.forEach { shape ->
            val bmp = com.example.widget.WidgetShapeRenderer.renderBitmap(restored, snap, overrideShape = shape)
            assertTrue(bmp.width > 0 && bmp.height > 0)
            bmp.recycle()
        }
    }

    @Test
    fun `update checker compares semantic versions accurately`() {
        assertTrue(com.example.util.UpdateChecker.isVersionNewer("0.9.1", "0.9.0-next"))
        assertTrue(com.example.util.UpdateChecker.isVersionNewer("1.0.0", "0.9.9"))
        assertFalse(com.example.util.UpdateChecker.isVersionNewer("0.9.0", "0.9.0-next"))
        assertFalse(com.example.util.UpdateChecker.isVersionNewer("0.8.9", "0.9.0"))
    }

    @Test
    fun `free entitlement enforces 10 apps, 5h limit, and 3 daily rewarded ads`() {
        val base = EntitlementSnapshot(
            tier = PlanTier.FREE,
            isDevMonthlyApplied = false,
            activeElapsedMs = 0L,
            bonusCappingMs = 0L,
            bonusAppSlots = 0,
            rewardedAdsWatchedToday = 0,
        )
        assertEquals(10, base.effectiveMaxApps)
        assertEquals(NextPlanConstants.FREE_BASE_CAPPING_MS, base.effectiveDailyCappingLimitMs)
        assertEquals(3, base.adsRemainingToday)
        assertFalse(base.isDailyLimitExhausted)
        assertFalse(base.canViewDeepMetrics)

        val exhausted = base.copy(activeElapsedMs = NextPlanConstants.FREE_BASE_CAPPING_MS)
        assertTrue(exhausted.isDailyLimitExhausted)

        val rewarded = exhausted.copy(
            bonusCappingMs = NextPlanConstants.AD_BONUS_CAPPING_MS,
            bonusAppSlots = NextPlanConstants.AD_BONUS_APP_SLOTS,
            metricsPeekUntilMs = System.currentTimeMillis() + NextPlanConstants.AD_METRICS_PEEK_MS,
            rewardedAdsWatchedToday = 3,
        )
        assertFalse(rewarded.isDailyLimitExhausted)
        assertEquals(15, rewarded.effectiveMaxApps)
        assertEquals(0, rewarded.adsRemainingToday)
        assertFalse(rewarded.canWatchRewardedAd)
        assertTrue(rewarded.canViewDeepMetrics)
    }

    @Test
    fun `hardware telemetry sampler returns valid battery and ram snapshot without crashing`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val snapshot = HardwareTelemetrySampler.sample(app)
        assertTrue(snapshot.sampledAtMs > 0L)
        assertTrue(snapshot.sdkInt > 0)
        assertTrue(snapshot.ramTotalMb >= 0L)
        assertTrue(snapshot.androidRelease.startsWith("Android "))
    }

    @Test
    fun `app resource metric formats network bytes, sandboxed fallback, and status bar ram`() {
        val sandboxed = AppResourceMetric(
            packageName = "com.example.chat",
            appName = "Chat",
            totalToday = 10,
            allowedToday = 4,
            heldToday = 6,
            totalPayloadBytes = 4096L,
            totalBitmapBytes = 24_576L,
            totalEstimatedRamBytes = 520_192L,
            totalWakeWeight = 20,
            estimatedBatteryDrainMah = 0.08f,
            estimatedBatterySavedMah = 0.12f,
            uidNetworkBytes = 0L,
            hasSandboxedNetwork = true,
        )
        assertEquals("OS-sandboxed", sandboxed.formatNetworkLabel())
        assertTrue(sandboxed.totalRamKb > 500f)
        assertEquals(60, sandboxed.quietRatePercent)

        val measuredNet = sandboxed.copy(uidNetworkBytes = 2048L, hasSandboxedNetwork = false)
        assertEquals("2.0 KB", measuredNet.formatNetworkLabel())
    }

    @Test
    fun `free daily 5h limit exhaustion fails open instead of holding alerts`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)

        val todayKey = com.example.data.db.StoredPreferences.todayKey()
        try {
            repo.preferences.update {
                it.setPlan(PlanTier.FREE, isDevMonthly = false, expiresAtMs = 0L)
                it.setCappingElapsed(todayKey, NextPlanConstants.FREE_BASE_CAPPING_MS)
                it.setBonusCappingMs(todayKey, 0L)
            }

            val pkg = "com.example.noisyapp"
            val rule = repo.ensureRuleExists(pkg, 0, LimitWindow.DAY)
            repo.dao.upsertRule(rule.copy(limitCount = 0, modeName = AppMode.MANUAL.name))

            val decision = repo.evaluateIncomingNotification(
                sbnKey = "sbn_free_exhausted_1",
                packageName = pkg,
                sender = "Promo",
                preview = "50% off sale today",
                category = null,
            )
            assertEquals(FilterVerdict.EXCEPTION, decision.verdict)
            assertEquals("Free 5h daily capping limit reached", decision.exceptionReason)
        } finally {
            // Restore Dev Monthly Pro for subsequent tests
            repo.preferences.update {
                it.setPlan(PlanTier.MONTHLY_PRO, isDevMonthly = true, expiresAtMs = 0L)
                it.setCappingElapsed(todayKey, 0L)
            }
        }
    }

    @Test
    fun `presets apply caps cleanly while preserving banking unlimited and Android 15 OTP fail-open`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)

        repo.ensureRuleExists("com.instagram.android", 3, LimitWindow.DAY)
        repo.ensureRuleExists("com.example.mybank", 3, LimitWindow.DAY)
        val smsRule = repo.ensureRuleExists("com.google.android.apps.messaging", 3, LimitWindow.DAY)

        repo.applyCapPreset(CapPreset.MINIMAL)
        val updatedSocial = repo.dao.getRule("com.instagram.android")!!
        val updatedBank = repo.dao.getRule("com.example.mybank")!!
        assertEquals(1, updatedSocial.limitCount)
        assertEquals(AppMode.UNLIMITED.name, updatedBank.modeName)
        assertTrue(updatedBank.alwaysAllowAll)

        // Verify new Weekend & Travel presets also run cleanly
        repo.applyCapPreset(CapPreset.WEEKEND)
        repo.applyCapPreset(CapPreset.TRAVEL)

        // Force zero cap on Messages and verify redacted Android 15+ OTP, SMS OTP, and debit alert pass
        repo.dao.upsertRule(smsRule.copy(limitCount = 0, modeName = AppMode.MANUAL.name))
        val redactedDecision = repo.evaluateIncomingNotification(
            sbnKey = "sbn_redacted_1",
            packageName = "com.google.android.apps.messaging",
            sender = "Bank",
            preview = "Sensitive notification content hidden",
            category = Notification.CATEGORY_MESSAGE,
            isSensitiveRedacted = true,
            isDefaultSmsApp = true,
        )
        assertEquals(FilterVerdict.EXCEPTION, redactedDecision.verdict)

        val smsOtpDecision = repo.evaluateIncomingNotification(
            sbnKey = "sbn_sms_otp_2",
            packageName = "com.google.android.apps.messaging",
            sender = "Alert",
            preview = "Your verification code is 492811",
            category = Notification.CATEGORY_MESSAGE,
            isSensitiveRedacted = false,
            isDefaultSmsApp = true,
        )
        assertEquals(FilterVerdict.EXCEPTION, smsOtpDecision.verdict)

        val passkeyDecision = repo.evaluateIncomingNotification(
            sbnKey = "sbn_passkey_3",
            packageName = "com.google.android.apps.messaging",
            sender = "Security",
            preview = "2FA passkey sign-in request approved",
            category = Notification.CATEGORY_MESSAGE,
            isSensitiveRedacted = false,
            isDefaultSmsApp = true,
        )
        assertEquals(FilterVerdict.EXCEPTION, passkeyDecision.verdict)
    }

    @Test
    fun `first then hold mode allows initial alert and holds subsequent repeats`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)

        val rule = repo.ensureRuleExists("com.whatsapp", 1, LimitWindow.DAY)
        repo.dao.upsertRule(rule.copy(modeName = AppMode.FIRST_THEN_HOLD.name))

        val firstAlert = repo.evaluateIncomingNotification(
            sbnKey = "sbn_wa_1",
            packageName = "com.whatsapp",
            sender = "Alice",
            preview = "Hello there!",
            category = Notification.CATEGORY_MESSAGE,
        )
        assertEquals(FilterVerdict.ALLOW, firstAlert.verdict)

        val secondAlert = repo.evaluateIncomingNotification(
            sbnKey = "sbn_wa_2",
            packageName = "com.whatsapp",
            sender = "Alice",
            preview = "Are you free today?",
            category = Notification.CATEGORY_MESSAGE,
        )
        assertEquals(FilterVerdict.HOLD, secondAlert.verdict)
    }

    @Test
    fun `temporary pass bypasses cap while active and returns to cap after expiry`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)

        val pkg = "com.ubercab"
        val rule = repo.ensureRuleExists(pkg, 0, LimitWindow.DAY)
        repo.dao.upsertRule(rule.copy(modeName = AppMode.MANUAL.name, limitCount = 0, repeatBreakthroughEnabled = false))

        // Normal check -> HOLD
        val heldBefore = repo.evaluateIncomingNotification(
            sbnKey = "sbn_uber_1",
            packageName = pkg,
            sender = "Uber",
            preview = "Driver approaching",
            category = null,
        )
        assertEquals(FilterVerdict.HOLD, heldBefore.verdict)

        // Grant 30 min pass
        repo.grantTemporaryPass(pkg, System.currentTimeMillis() + 1800000L)
        val allowedDuringPass = repo.evaluateIncomingNotification(
            sbnKey = "sbn_uber_2",
            packageName = pkg,
            sender = "Uber",
            preview = "Driver has arrived!",
            category = null,
        )
        assertEquals(FilterVerdict.EXCEPTION, allowedDuringPass.verdict)
        assertEquals("Temporary Pass active", allowedDuringPass.exceptionReason)

        // Clear pass
        repo.grantTemporaryPass(pkg, 0L)
        val heldAfterPass = repo.evaluateIncomingNotification(
            sbnKey = "sbn_uber_3",
            packageName = pkg,
            sender = "Uber",
            preview = "Rate your ride",
            category = null,
        )
        assertEquals(FilterVerdict.HOLD, heldAfterPass.verdict)
    }

    @Test
    fun `channel cap targets noisy group chat while leaving global app untouched`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)

        val pkg = "com.slack"
        val rule = repo.ensureRuleExists(pkg, 10, LimitWindow.DAY)
        repo.dao.upsertRule(rule.copy(limitCount = 10, modeName = AppMode.MANUAL.name))

        // Cap #random at 1 per day
        repo.upsertChannelCap(
            packageName = pkg,
            channelName = "#random",
            limitCount = 1,
            window = LimitWindow.DAY,
            mode = AppMode.MANUAL,
        )

        // First message in #random -> ALLOW
        val firstRandom = repo.evaluateIncomingNotification(
            sbnKey = "sbn_slack_1",
            packageName = pkg,
            sender = "Bob",
            preview = "Look at this meme",
            category = Notification.CATEGORY_MESSAGE,
            channelTag = "#random",
        )
        assertEquals(FilterVerdict.ALLOW, firstRandom.verdict)

        // Second message in #random -> HOLD because channel cap hit
        val secondRandom = repo.evaluateIncomingNotification(
            sbnKey = "sbn_slack_2",
            packageName = pkg,
            sender = "Charlie",
            preview = "Haha nice meme",
            category = Notification.CATEGORY_MESSAGE,
            channelTag = "#random",
        )
        assertEquals(FilterVerdict.HOLD, secondRandom.verdict)

        // Message in #urgent-work -> ALLOW because it's not #random and slack global cap is 10
        val urgentWork = repo.evaluateIncomingNotification(
            sbnKey = "sbn_slack_3",
            packageName = pkg,
            sender = "Boss",
            preview = "Deployment ready for review",
            category = Notification.CATEGORY_MESSAGE,
            channelTag = "#urgent-work",
        )
        assertEquals(FilterVerdict.ALLOW, urgentWork.verdict)
    }

    @Test
    fun `repeat breakthrough lets 3 rapid messages within 10 minutes pass through cap`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)

        val pkg = "com.telegram.messenger"
        val rule = repo.ensureRuleExists(pkg, 0, LimitWindow.DAY)
        // Clear priority keywords so they don't trigger priority exception
        repo.dao.upsertRule(rule.copy(limitCount = 0, modeName = AppMode.MANUAL.name, priorityKeywordsCsv = "", repeatBreakthroughEnabled = true))

        // First message -> HOLD (cap is 0)
        val m1 = repo.evaluateIncomingNotification(
            sbnKey = "sbn_tg_1",
            packageName = pkg,
            sender = "Mom",
            preview = "Where are you right now?",
            category = Notification.CATEGORY_MESSAGE,
        )
        assertEquals(FilterVerdict.HOLD, m1.verdict)

        // Second message -> HOLD
        val m2 = repo.evaluateIncomingNotification(
            sbnKey = "sbn_tg_2",
            packageName = pkg,
            sender = "Mom",
            preview = "Are you at home?",
            category = Notification.CATEGORY_MESSAGE,
        )
        assertEquals(FilterVerdict.HOLD, m2.verdict)

        // Third message from same sender within 10m -> EXCEPTION (Breakthrough)
        val m3 = repo.evaluateIncomingNotification(
            sbnKey = "sbn_tg_3",
            packageName = pkg,
            sender = "Mom",
            preview = "Please check your messages",
            category = Notification.CATEGORY_MESSAGE,
        )
        assertEquals(FilterVerdict.EXCEPTION, m3.verdict)
        assertEquals("Repeat breakthrough (3+ in 10m)", m3.exceptionReason)
    }

    @Test
    fun `duplicate collapsing increments count for identical alerts on same day`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)

        val pkg = "com.food.delivery"
        val rule = repo.ensureRuleExists(pkg, 0, LimitWindow.DAY)
        repo.dao.upsertRule(rule.copy(limitCount = 0, modeName = AppMode.MANUAL.name))

        val d1 = repo.evaluateIncomingNotification(
            sbnKey = "sbn_food_1",
            packageName = pkg,
            sender = "FoodApp",
            preview = "Your order is being prepared",
            category = null,
        )
        assertEquals(FilterVerdict.HOLD, d1.verdict)

        val d2 = repo.evaluateIncomingNotification(
            sbnKey = "sbn_food_2",
            packageName = pkg,
            sender = "FoodApp",
            preview = "Your order is being prepared",
            category = null,
        )
        assertEquals(FilterVerdict.HOLD, d2.verdict)

        val heldEvents = repo.dao.getHeldEventsOnce()
        val collapsed = heldEvents.firstOrNull { it.packageName == pkg }
        assertNotNull(collapsed)
        assertEquals(2, collapsed!!.duplicateCount)
    }
}
