package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.ai.LadyChatMessage
import com.example.ai.LadyDiagnosticEngine
import com.example.ai.LadyDiagnosticPlan
import com.example.ai.LadyFixActionId
import com.example.ai.LadyRecommendedAction
import com.example.data.ActiveBanner
import com.example.data.AppCategory
import com.example.data.AppMode
import com.example.data.AppsFilter
import com.example.data.AutoSignals
import com.example.data.CapPreset
import com.example.data.CapPreviewSummary
import com.example.data.ChannelCap
import com.example.data.ConfidenceLevel
import com.example.data.DemoNotifType
import com.example.data.HeldNotification
import com.example.data.HyperOsProfile
import com.example.data.KeepAliveChecklist
import com.example.data.LimitWindow
import com.example.data.MainTab
import com.example.data.ManagedApp
import com.example.data.NotiCapUiState
import com.example.data.OverflowAction
import com.example.data.QuietSchedule
import com.example.data.SuggestionState
import com.example.data.ToastMessage
import com.example.data.db.AppRuleEntity
import com.example.data.db.ChannelCapEntity
import com.example.data.db.FilterVerdict
import com.example.data.db.NotiCapRepository
import com.example.data.db.NotificationEventEntity
import com.example.data.db.StoredPreferences
import com.example.service.NotiCapListenerService
import com.example.util.DeviceIntegration
import com.example.util.HealthCheckHelper
import android.os.SystemClock
import com.example.data.AnalyticsSummary
import com.example.data.AppResourceMetric
import com.example.data.AppShareEntry
import com.example.data.DailyStat
import com.example.data.EnginePrecisionStats
import com.example.data.EntitlementSnapshot
import com.example.data.HardwareTelemetrySnapshot
import com.example.data.LeaderboardSort
import com.example.data.NextPlanConstants
import com.example.data.PlanTier
import com.example.data.RewardedAdReward
import com.example.data.TelemetryPollInterval
import com.example.data.widget.CustomWidgetSpec
import com.example.data.widget.WidgetLiveSnapshot
import com.example.data.widget.WidgetShape
import com.example.data.widget.WidgetStateStore
import com.example.ui.theme.AppFontStyle
import com.example.ui.theme.ThemeMode
import com.example.util.AppLanguage
import com.example.util.HardwareTelemetrySampler
import com.example.util.NotiCapSoundPlayer
import com.example.util.ShizukuHelper
import com.example.util.ShizukuMode
import com.example.util.UiSound
import com.example.util.UpdateCheckResult
import com.example.util.UpdateChecker
import com.example.widget.NotiCapWidgetUpdater
import com.example.widget.WidgetPinHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class NotiCapViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = NotiCapRepository(appContext)
    private val ladyEngine = LadyDiagnosticEngine()

    private val _uiState = MutableStateFlow(NotiCapUiState())
    val uiState: StateFlow<NotiCapUiState> = _uiState.asStateFlow()
    private var ladySeq = 1L
    private var hasAutoCheckedUpdates = false

    private var focusJob: Job? = null
    private var bannerJob: Job? = null
    private var toastJob: Job? = null
    private var telemetryJob: Job? = null
    private var cappingSessionJob: Job? = null
    private var isAppInForeground = true
    private var lastSessionTickElapsedMs = 0L
    private var testSeq = 1

    private val timeFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dayFormatter = SimpleDateFormat("EEE", Locale.getDefault())

    @Volatile private var cachedListenerPerm = false
    @Volatile private var cachedPostNotifPerm = false
    @Volatile private var cachedBatteryOk = false

    init {
        DeviceIntegration.createNotificationChannels(appContext)
        refreshDevicePermissions()
        viewModelScope.launch(Dispatchers.IO) {
            val thirtyDaysAgo = System.currentTimeMillis() - 30L * 24L * 3_600_000L
            runCatching { repository.dao.pruneOldEvents(thirtyDaysAgo) }
            repository.syncInstalledApps()
        }
        observePersistedState()
        observeChannelCaps()
        refreshHardwareTelemetryNow()
        refreshShizukuStatus()
    }

    private fun observeChannelCaps() {
        viewModelScope.launch {
            repository.channelCapsFlow.collect { entities ->
                val mapped = entities.map { entity ->
                    ChannelCap(
                        id = entity.id,
                        packageName = entity.packageName,
                        channelName = entity.channelName,
                        limitCount = entity.limitCount,
                        window = LimitWindow.entries.firstOrNull { it.name == entity.windowName } ?: LimitWindow.DAY,
                        mode = AppMode.entries.firstOrNull { it.name == entity.modeName } ?: AppMode.MANUAL,
                    )
                }
                _uiState.update { it.copy(channelCaps = mapped) }
            }
        }
    }

    @OptIn(FlowPreview::class)
    private fun observePersistedState() {
        val sevenDaysAgo = System.currentTimeMillis() - 7L * 24L * 3_600_000L
        viewModelScope.launch {
            combine(
                repository.preferences.prefsFlow,
                repository.rulesFlow,
                repository.heldEventsFlow.debounce(80L),
                repository.dao.observeEventsSince(sevenDaysAgo).debounce(80L),
                NotiCapListenerService.isConnected,
            ) { prefs, rules, heldEvents, recentEvents, listenerConnected ->
                Quint(prefs, rules, heldEvents, recentEvents, listenerConnected)
            }.map { (prefs, rules, heldEvents, recentEvents, listenerConnected) ->
                val now = System.currentTimeMillis()
                val todayStart = repository.startOfTodayMillis(now)
                val weekStart = repository.windowStartMillis(LimitWindow.WEEK, now)
                val eventsByPkg = recentEvents.groupBy { it.packageName }

                val mappedApps = rules.map { entity ->
                    mapEntityToApp(entity, eventsByPkg[entity.packageName].orEmpty(), todayStart, now)
                }
                val mappedHeld = heldEvents.map { ev ->
                    val minsAgo = ((now - ev.timestampMs) / 60_000L).toInt().coerceAtLeast(0)
                    val dupTimestamps = ev.duplicateTimestampsCsv
                        .split(',')
                        .mapNotNull { it.trim().toLongOrNull() }
                        .ifEmpty { listOf(ev.timestampMs) }
                    HeldNotification(
                        id = ev.id.toString(),
                        appId = ev.packageName,
                        sender = ev.sender,
                        preview = ev.preview,
                        minutesAgo = minsAgo,
                        bundledCount = ev.bundledCount,
                        timestampLabel = synchronized(timeFormatter) { timeFormatter.format(Date(ev.timestampMs)) },
                        timestampMs = ev.timestampMs,
                        sbnKey = ev.sbnKey,
                        holdReason = ev.holdReason,
                        isPinned = ev.isPinned,
                        isRead = ev.isRead,
                        snoozedUntilMs = ev.snoozedUntilMs,
                        duplicateCount = ev.duplicateCount,
                        duplicateTimestamps = dupTimestamps,
                        channelTag = ev.channelTag,
                    )
                }
                val exactHeldToday = repository.dao.getHeldCountSinceOnce(todayStart)
                val exactAllowedToday = repository.dao.getAllowedCountSinceOnce(todayStart)
                val exactHeldWeek = repository.dao.getHeldCountSinceOnce(weekStart)
                val heldInboxCount = repository.dao.getHeldEventsOnce().size
                val remainingFocus = ((prefs.focusEndTimeMs - now) / 1000L).toInt().coerceAtLeast(0)

                val effectiveTier = if (prefs.planTier == PlanTier.DAILY_PASS &&
                    prefs.planExpiresAtMs in 1L..now
                ) {
                    PlanTier.FREE
                } else {
                    prefs.planTier
                }
                val entitlement = EntitlementSnapshot(
                    tier = effectiveTier,
                    isDevMonthlyApplied = prefs.isDevMonthlyApplied && effectiveTier == PlanTier.MONTHLY_PRO,
                    planExpiresAtMs = prefs.planExpiresAtMs,
                    usageDateKey = prefs.usageDateKey,
                    activeElapsedMs = prefs.cappingActiveElapsedMs,
                    bonusCappingMs = prefs.bonusCappingMs,
                    bonusAppSlots = prefs.bonusAppSlots,
                    metricsPeekUntilMs = prefs.metricsPeekUntilMs,
                    rewardedAdsWatchedToday = prefs.rewardedAdsWatchedToday,
                    nowMs = now,
                )

                val dailyStats = computeSevenDayStats(recentEvents, now)
                val appResourceMetricsToday = computeAppResourceMetrics(
                    events = recentEvents.filter { it.timestampMs >= todayStart },
                    apps = mappedApps,
                )
                val appResourceMetrics7d = computeAppResourceMetrics(
                    events = recentEvents,
                    apps = mappedApps,
                )
                val analyticsSummary = computeAnalyticsSummary(recentEvents, mappedApps, appResourceMetricsToday)
                val wakeupsAvoided = exactHeldToday + prefs.burstsCoalescedToday + prefs.duplicatesSuppressedToday
                val engineStats = EnginePrecisionStats(
                    duplicatesSuppressedToday = prefs.duplicatesSuppressedToday,
                    burstsCoalescedToday = prefs.burstsCoalescedToday,
                    otpFailOpensToday = prefs.otpFailOpensToday,
                    lastProbeLatencyMs = prefs.lastProbeLatencyMs.takeIf { it >= 0L },
                    estimatedWakeupsAvoidedToday = wakeupsAvoided,
                    estimatedMinutesSavedToday = ((exactHeldToday * 1.4f)).toInt(),
                )

                ComputedSnapshot(
                    prefs = prefs,
                    listenerConnected = listenerConnected,
                    apps = mappedApps,
                    held = mappedHeld,
                    exactHeldToday = exactHeldToday,
                    exactAllowedToday = exactAllowedToday,
                    exactHeldWeek = exactHeldWeek,
                    heldInboxCount = heldInboxCount,
                    remainingFocus = remainingFocus,
                    entitlement = entitlement,
                    dailyStats = dailyStats,
                    appResourceMetricsToday = appResourceMetricsToday,
                    appResourceMetrics7d = appResourceMetrics7d,
                    analyticsSummary = analyticsSummary,
                    engineStats = engineStats,
                )
            }.flowOn(Dispatchers.Default)
                .collect { snap ->
                    val prefs = snap.prefs
                    _uiState.update { current ->
                        current.copy(
                            showOnboarding = !prefs.onboardingDone,
                            onboardingStep = prefs.onboardingStep,
                            masterEnabled = prefs.masterEnabled,
                            serviceRunning = cachedListenerPerm && snap.listenerConnected,
                            listenerPermissionGranted = cachedListenerPerm,
                            postNotifPermissionGranted = cachedPostNotifPerm,
                            batteryUnrestricted = cachedBatteryOk,
                            focusSecondsRemaining = snap.remainingFocus,
                            focusDurationMinutes = if (snap.remainingFocus > 0) prefs.focusDurationMinutes else 0,
                            globalDefaultLimit = prefs.globalDefaultLimit,
                            globalDefaultWindow = prefs.globalDefaultWindow,
                            hyperOsProfile = prefs.hyperOsProfile,
                            activePreset = prefs.activePreset,
                            apps = snap.apps,
                            heldNotifications = snap.held,
                            checklist = KeepAliveChecklist(
                                notificationAccess = cachedListenerPerm,
                                postNotifications = cachedPostNotifPerm,
                                autostartEnabled = prefs.autostartDone,
                                batteryNoRestrictions = cachedBatteryOk || prefs.batteryDone,
                                lockedInRecents = prefs.lockedRecentsDone,
                                pauseUnusedOff = prefs.pauseUnusedDone,
                                floatingOffForLimited = prefs.floatingOffDone,
                            ),
                            exactHeldToday = snap.exactHeldToday,
                            exactAllowedToday = snap.exactAllowedToday,
                            exactHeldWeek = snap.exactHeldWeek,
                            heldInboxCount = snap.heldInboxCount,
                            repeatBreakthroughEnabled = prefs.repeatBreakthroughEnabled,
                            autoPurgeDays = prefs.autoPurgeDays,
                            smartDigestEnabled = prefs.smartDigestEnabled,
                            telemetryPollInterval = prefs.telemetryPollInterval,
                            entitlement = snap.entitlement,
                            dailyStats = snap.dailyStats,
                            appResourceMetricsToday = snap.appResourceMetricsToday,
                            appResourceMetrics7d = snap.appResourceMetrics7d,
                            analyticsSummary = snap.analyticsSummary,
                            engineStats = snap.engineStats,
                            appLanguage = prefs.appLanguage,
                            appFontStyle = prefs.appFontStyle,
                            autoUpdateEnabled = prefs.autoUpdateEnabled,
                            shizukuMode = prefs.shizukuMode,
                            lastSeenChangelogVersion = prefs.lastSeenChangelogVersion,
                            themeMode = prefs.themeMode,
                            inAppSoundsEnabled = prefs.inAppSoundsEnabled,
                            floatingNavBarEnabled = prefs.floatingNavBarEnabled,
                            navBarBlurEnabled = prefs.navBarBlurEnabled,
                            aiEnabled = prefs.aiEnabled,
                            floatingAiEnabled = prefs.floatingAiEnabled,
                            customWidgetSpec = CustomWidgetSpec.fromJson(prefs.customWidgetSpecJson),
                            isReady = true,
                        )
                    }
                    NotiCapSoundPlayer.enabled = prefs.inAppSoundsEnabled
                    val widgetSpec = CustomWidgetSpec.fromJson(prefs.customWidgetSpecJson)
                    WidgetStateStore.saveSpec(appContext, widgetSpec)
                    WidgetStateStore.saveLiveSnapshot(appContext, buildWidgetLiveSnapshot())
                    NotiCapWidgetUpdater.refreshAll(appContext)
                    if (snap.remainingFocus > 0 && focusJob?.isActive != true) {
                        startFocusTicker(prefs.focusEndTimeMs)
                    }
                    syncFreeSessionTicker(snap.entitlement, prefs.masterEnabled)
                    if (prefs.onboardingDone && prefs.autoUpdateEnabled && !hasAutoCheckedUpdates) {
                        hasAutoCheckedUpdates = true
                        checkForUpdates(silentIfCurrent = true)
                    }
                }
        }
    }

    fun refreshDevicePermissions() {
        viewModelScope.launch(Dispatchers.IO) {
            val listenerPerm = DeviceIntegration.isNotificationListenerEnabled(appContext)
            val postNotifPerm = DeviceIntegration.isPostNotificationsGranted(appContext)
            val batteryOk = DeviceIntegration.isBatteryUnrestricted(appContext)
            cachedListenerPerm = listenerPerm
            cachedPostNotifPerm = postNotifPerm
            cachedBatteryOk = batteryOk
            val listenerConnected = NotiCapListenerService.isConnected.value
            if (listenerPerm && !listenerConnected) {
                NotiCapListenerService.requestServiceRebind(appContext)
            }
            _uiState.update { current ->
                current.copy(
                    listenerPermissionGranted = listenerPerm,
                    postNotifPermissionGranted = postNotifPerm,
                    batteryUnrestricted = batteryOk,
                    serviceRunning = listenerPerm && listenerConnected,
                    checklist = current.checklist.copy(
                        notificationAccess = listenerPerm,
                        postNotifications = postNotifPerm,
                        batteryNoRestrictions = batteryOk || current.checklist.batteryNoRestrictions,
                    ),
                )
            }
        }
    }

    fun resyncInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.syncInstalledApps()
            withContext(Dispatchers.Main) {
                showToast("App list synced")
            }
        }
    }

    fun selectTab(tab: MainTab) {
        if (_uiState.value.currentTab != tab) {
            NotiCapSoundPlayer.play(UiSound.TAP)
        }
        _uiState.update { it.copy(currentTab = tab, selectedAppId = null) }
        if (tab == MainTab.METRICS) {
            refreshHardwareTelemetryNow()
            startMetricsPollingIfActive()
        } else {
            stopMetricsPolling()
        }
    }

    fun onAppLifecycleChanged(inForeground: Boolean) {
        isAppInForeground = inForeground
        if (inForeground && _uiState.value.currentTab == MainTab.METRICS) {
            refreshHardwareTelemetryNow()
            startMetricsPollingIfActive()
        } else if (!inForeground) {
            stopMetricsPolling()
        }
    }

    fun refreshHardwareTelemetryNow() {
        viewModelScope.launch(Dispatchers.IO) {
            val snap = HardwareTelemetrySampler.sample(appContext)
            _uiState.update { it.copy(hardwareTelemetry = snap) }
        }
    }

    private fun startMetricsPollingIfActive() {
        telemetryJob?.cancel()
        if (!isAppInForeground || _uiState.value.currentTab != MainTab.METRICS) return
        telemetryJob = viewModelScope.launch(Dispatchers.IO) {
            while (isAppInForeground && _uiState.value.currentTab == MainTab.METRICS) {
                val snap = HardwareTelemetrySampler.sample(appContext)
                _uiState.update { it.copy(hardwareTelemetry = snap) }
                val intervalSec = _uiState.value.telemetryPollInterval.seconds.coerceIn(1, 10)
                delay(intervalSec * 1000L)
            }
        }
    }

    private fun stopMetricsPolling() {
        telemetryJob?.cancel()
        telemetryJob = null
    }

    private fun syncFreeSessionTicker(entitlement: EntitlementSnapshot, masterEnabled: Boolean) {
        val shouldTick = !entitlement.tier.hasNonstopCapping && masterEnabled && !entitlement.isDailyLimitExhausted
        if (!shouldTick) {
            cappingSessionJob?.cancel()
            cappingSessionJob = null
            lastSessionTickElapsedMs = 0L
            return
        }
        if (cappingSessionJob?.isActive == true) return
        lastSessionTickElapsedMs = SystemClock.elapsedRealtime()
        cappingSessionJob = viewModelScope.launch {
            while (true) {
                delay(10_000L)
                val nowElapsed = SystemClock.elapsedRealtime()
                val delta = (nowElapsed - lastSessionTickElapsedMs).coerceIn(0L, 60_000L)
                lastSessionTickElapsedMs = nowElapsed
                val prefs = repository.preferences.getOnce()
                val todayKey = StoredPreferences.todayKey()
                val nextElapsed = if (prefs.usageDateKey == todayKey) prefs.cappingActiveElapsedMs + delta else delta
                repository.preferences.update { ed ->
                    ed.setCappingElapsed(todayKey, nextElapsed)
                }
            }
        }
    }

    fun openAppDetail(appId: String) {
        _uiState.update { it.copy(selectedAppId = appId) }
    }

    fun closeAppDetail() {
        _uiState.update { it.copy(selectedAppId = null) }
    }

    fun setOnboardingStep(step: Int) {
        val clamped = step.coerceIn(0, 2)
        _uiState.update { it.copy(onboardingStep = clamped) }
        viewModelScope.launch {
            repository.preferences.update { it.setOnboardingStep(clamped) }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.preferences.update {
                it.setOnboardingDone(true)
                it.setLastSeenChangelogVersion(BuildConfig.VERSION_NAME)
            }
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        currentTab = MainTab.HOME,
                        selectedAppId = null,
                        showPostSetupChangelog = true,
                        lastSeenChangelogVersion = BuildConfig.VERSION_NAME,
                    )
                }
            }
        }
    }

    fun dismissPostSetupChangelog() {
        _uiState.update { it.copy(showPostSetupChangelog = false) }
    }

    // --- Languages & Fonts ---
    fun setAppLanguage(language: AppLanguage) {
        _uiState.update { it.copy(appLanguage = language) }
        viewModelScope.launch {
            repository.preferences.update { it.setAppLanguage(language) }
            showToast("Language: ${language.nativeLabel}")
        }
    }

    fun setAppFontStyle(style: AppFontStyle) {
        _uiState.update { it.copy(appFontStyle = style) }
        viewModelScope.launch {
            repository.preferences.update { it.setAppFontStyle(style) }
            showToast("Font: ${style.label}")
        }
    }

    // --- App Version, Licenses & Updates ---
    fun setAppVersionScreenOpen(open: Boolean) {
        _uiState.update { it.copy(showAppVersionScreen = open) }
    }

    fun setAutoUpdateEnabled(enabled: Boolean) {
        _uiState.update { it.copy(autoUpdateEnabled = enabled) }
        viewModelScope.launch {
            repository.preferences.update { it.setAutoUpdateEnabled(enabled) }
            showToast(if (enabled) "Auto-update checks enabled" else "Auto-update checks disabled")
        }
    }

    fun checkForUpdates(silentIfCurrent: Boolean = false) {
        if (_uiState.value.updateCheckResult is UpdateCheckResult.Checking) return
        viewModelScope.launch {
            _uiState.update { it.copy(updateCheckResult = UpdateCheckResult.Checking) }
            val result = UpdateChecker.checkLatestRelease(BuildConfig.VERSION_NAME)
            _uiState.update { it.copy(updateCheckResult = result) }
            when (result) {
                is UpdateCheckResult.UpdateAvailable ->
                    showToast("Update available: v${result.latestVersion}")
                is UpdateCheckResult.UpToDate -> if (!silentIfCurrent) {
                    showToast("You're up to date on v${result.currentVersion}")
                }
                is UpdateCheckResult.Error -> if (!silentIfCurrent) {
                    showToast(result.message)
                }
                else -> Unit
            }
        }
    }

    fun openExternalUrl(url: String) {
        val ok = DeviceIntegration.openUrl(appContext, url)
        if (!ok) showToast("Couldn't open link")
    }

    // --- Shizuku Wireless Debugging & Root ---
    fun setShizukuSheetOpen(open: Boolean) {
        _uiState.update { it.copy(showShizukuSheet = open) }
        if (open) refreshShizukuStatus()
    }

    fun setShizukuMode(mode: ShizukuMode) {
        _uiState.update { it.copy(shizukuMode = mode) }
        viewModelScope.launch {
            repository.preferences.update { it.setShizukuMode(mode) }
            showToast("Pairing mode: ${mode.label}")
        }
    }

    fun refreshShizukuStatus() {
        viewModelScope.launch(Dispatchers.IO) {
            val prevOutput = _uiState.value.shizukuStatus.lastProbeOutput
            val snap = ShizukuHelper.inspectStatus(appContext).copy(lastProbeOutput = prevOutput)
            _uiState.update { it.copy(shizukuStatus = snap) }
        }
    }

    fun openDeveloperOptions() {
        if (!ShizukuHelper.openDeveloperOptions(appContext)) {
            showToast("Open Settings → System → Developer options")
        }
    }

    fun openShizukuOrGuide() {
        if (!ShizukuHelper.openShizukuOrGuide(appContext)) {
            showToast("Couldn't open Shizuku")
        }
    }

    fun probeRootIdentity() {
        if (_uiState.value.isShizukuBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isShizukuBusy = true) }
            val result = ShizukuHelper.probeRootIdentity()
            val message = result.getOrElse { it.message ?: "Root check failed." }
            _uiState.update {
                it.copy(
                    isShizukuBusy = false,
                    shizukuStatus = it.shizukuStatus.copy(
                        lastProbeOutput = message,
                        checkedAtMs = System.currentTimeMillis(),
                    ),
                )
            }
            showToast(if (result.isSuccess) "Root verified" else "Root unavailable")
        }
    }

    fun startShizukuViaRoot() {
        if (_uiState.value.isShizukuBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isShizukuBusy = true) }
            val result = ShizukuHelper.startShizukuViaRoot()
            val message = result.getOrElse { it.message ?: "Couldn't start Shizuku via root." }
            _uiState.update {
                it.copy(
                    isShizukuBusy = false,
                    shizukuStatus = it.shizukuStatus.copy(
                        lastProbeOutput = message,
                        checkedAtMs = System.currentTimeMillis(),
                    ),
                )
            }
            showToast(if (result.isSuccess) "Shizuku start triggered" else "Start via root failed")
        }
    }

    // --- Appearance, Sound, Navigation, AI Toggle & Home Screen Widgets ---
    fun setThemeMode(mode: ThemeMode) {
        NotiCapSoundPlayer.play(UiSound.TAP)
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch { repository.preferences.update { it.setThemeMode(mode) } }
    }

    fun setInAppSoundsEnabled(enabled: Boolean) {
        NotiCapSoundPlayer.enabled = enabled
        if (enabled) NotiCapSoundPlayer.play(UiSound.TOGGLE_ON)
        _uiState.update { it.copy(inAppSoundsEnabled = enabled) }
        viewModelScope.launch { repository.preferences.update { it.setInAppSoundsEnabled(enabled) } }
    }

    fun setFloatingNavBarEnabled(enabled: Boolean) {
        NotiCapSoundPlayer.play(if (enabled) UiSound.TOGGLE_ON else UiSound.TOGGLE_OFF)
        _uiState.update { it.copy(floatingNavBarEnabled = enabled) }
        viewModelScope.launch { repository.preferences.update { it.setFloatingNavBarEnabled(enabled) } }
    }

    fun setNavBarBlurEnabled(enabled: Boolean) {
        NotiCapSoundPlayer.play(if (enabled) UiSound.TOGGLE_ON else UiSound.TOGGLE_OFF)
        _uiState.update { it.copy(navBarBlurEnabled = enabled) }
        viewModelScope.launch { repository.preferences.update { it.setNavBarBlurEnabled(enabled) } }
    }

    fun setAiEnabled(enabled: Boolean) {
        NotiCapSoundPlayer.play(if (enabled) UiSound.AI_SPARK else UiSound.TOGGLE_OFF)
        _uiState.update {
            it.copy(
                aiEnabled = enabled,
                showLadySheet = if (!enabled) false else it.showLadySheet,
            )
        }
        viewModelScope.launch { repository.preferences.update { it.setAiEnabled(enabled) } }
        showToast(if (enabled) "Loxy AI turned ON" else "Loxy AI turned OFF")
    }

    fun setFloatingAiEnabled(enabled: Boolean) {
        NotiCapSoundPlayer.play(if (enabled) UiSound.TOGGLE_ON else UiSound.TOGGLE_OFF)
        _uiState.update { it.copy(floatingAiEnabled = enabled) }
        viewModelScope.launch { repository.preferences.update { it.setFloatingAiEnabled(enabled) } }
    }

    fun buildWidgetLiveSnapshot(): WidgetLiveSnapshot {
        val s = _uiState.value
        val topApp = s.apps.maxByOrNull { it.heldToday + it.allowedToday }
        return WidgetLiveSnapshot(
            heldToday = s.totalHeldRecordedToday,
            allowedToday = s.totalAllowedToday,
            batteryPercent = s.hardwareTelemetry.batteryPercent,
            ramSavedKb = s.analyticsSummary.savedStatusBarRamKbToday.toDouble(),
            focusActive = s.focusSecondsRemaining > 0,
            focusLabel = formatFocusCountdown(s.focusSecondsRemaining),
            topAppName = topApp?.name ?: "All quiet",
            topAppCount = topApp?.let { it.heldToday + it.allowedToday } ?: 0,
            masterEnabled = s.masterEnabled,
        )
    }

    fun setWidgetStudioSheetOpen(open: Boolean) {
        if (open) {
            NotiCapSoundPlayer.play(UiSound.TAP)
            WidgetStateStore.saveLiveSnapshot(appContext, buildWidgetLiveSnapshot())
        }
        _uiState.update { it.copy(showWidgetStudioSheet = open, widgetPromptError = null) }
    }

    fun updateCustomWidgetSpec(spec: CustomWidgetSpec) {
        NotiCapSoundPlayer.play(UiSound.TAP)
        _uiState.update { it.copy(customWidgetSpec = spec, widgetPromptError = null) }
        WidgetStateStore.saveSpec(appContext, spec)
        WidgetStateStore.saveLiveSnapshot(appContext, buildWidgetLiveSnapshot())
        NotiCapWidgetUpdater.refreshAll(appContext)
        viewModelScope.launch { repository.preferences.update { it.setCustomWidgetSpecJson(spec.toJson()) } }
    }

    fun generateWidgetWithAi(prompt: String) {
        if (!_uiState.value.aiEnabled) {
            showToast("Turn ON Loxy AI in Settings first")
            return
        }
        val trimmed = prompt.trim()
        if (trimmed.isEmpty() || _uiState.value.isGeneratingWidget) return
        NotiCapSoundPlayer.play(UiSound.AI_SPARK)
        _uiState.update { it.copy(isGeneratingWidget = true, widgetPromptError = null) }
        viewModelScope.launch {
            try {
                val spec = ladyEngine.generateCustomWidgetSpec(trimmed, buildLadyDiagnosticsSnapshot())
                _uiState.update { it.copy(isGeneratingWidget = false, customWidgetSpec = spec) }
                WidgetStateStore.saveSpec(appContext, spec)
                WidgetStateStore.saveLiveSnapshot(appContext, buildWidgetLiveSnapshot())
                NotiCapWidgetUpdater.refreshAll(appContext)
                repository.preferences.update { it.setCustomWidgetSpecJson(spec.toJson()) }
                NotiCapSoundPlayer.play(UiSound.SUCCESS)
                showToast("Designed ${spec.shape.label} widget")
            } catch (e: TimeoutCancellationException) {
                _uiState.update { it.copy(isGeneratingWidget = false, widgetPromptError = "Widget design timed out. Please try again.") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = if (e.localizedMessage?.contains("FirebaseApp", ignoreCase = true) == true) {
                    "Restart NotiCap Next online to initialize Loxy AI."
                } else {
                    e.localizedMessage ?: "Couldn't design widget right now."
                }
                _uiState.update { it.copy(isGeneratingWidget = false, widgetPromptError = msg) }
            }
        }
    }

    fun pinWidgetToHomeScreen(shape: WidgetShape?) {
        NotiCapSoundPlayer.play(UiSound.SUCCESS)
        WidgetStateStore.saveSpec(appContext, _uiState.value.customWidgetSpec)
        WidgetStateStore.saveLiveSnapshot(appContext, buildWidgetLiveSnapshot())
        NotiCapWidgetUpdater.refreshAll(appContext)
        val message = WidgetPinHelper.pinToHomeScreen(appContext, shape)
        showToast(message)
    }

    // --- Loxy AI Troubleshooting & Auto-Fix ---
    fun setLadySheetOpen(open: Boolean) {
        if (open && !_uiState.value.aiEnabled) {
            showToast("Loxy AI is turned off in Settings")
            return
        }
        if (open) NotiCapSoundPlayer.play(UiSound.AI_SPARK)
        _uiState.update { it.copy(showLadySheet = open) }
        if (open) {
            refreshDevicePermissions()
            refreshShizukuStatus()
        }
    }

    private fun buildLadyDiagnosticsSnapshot(): com.example.ai.LadyDiagnosticsSnapshot {
        val s = _uiState.value
        return com.example.ai.LadyDiagnosticsSnapshot(
            masterEnabled = s.masterEnabled,
            listenerPermissionGranted = s.listenerPermissionGranted,
            serviceRunning = s.serviceRunning,
            postNotifPermissionGranted = s.postNotifPermissionGranted,
            batteryUnrestricted = s.batteryUnrestricted,
            focusSecondsRemaining = s.focusSecondsRemaining,
            oemProfileLabel = s.hyperOsProfile.label,
            androidVersion = "Android ${android.os.Build.VERSION.RELEASE}",
            sdkInt = android.os.Build.VERSION.SDK_INT,
            planLabel = s.entitlement.activeLabel,
            dailyLimitExhausted = s.entitlement.isDailyLimitExhausted,
            cappedAppsCount = s.cappedAppsCount,
            totalHeldToday = s.totalHeldRecordedToday,
            totalAllowedToday = s.totalAllowedToday,
            lastProbeLatencyMs = s.healthCheckReport.probeLatencyMs ?: s.engineStats.lastProbeLatencyMs,
            shizukuInstalled = s.shizukuStatus.shizukuInstalled,
            wirelessDebugEnabled = s.shizukuStatus.wirelessDebugEnabled,
            rootBinaryDetected = s.shizukuStatus.rootBinaryDetected,
            appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
        )
    }

    fun runLadyDiagnosis() {
        if (_uiState.value.isLadyThinking) return
        val userMsgId = ladySeq++
        _uiState.update {
            it.copy(
                isLadyThinking = true,
                ladyMessages = it.ladyMessages + LadyChatMessage(
                    id = userMsgId,
                    isFromUser = true,
                    text = "Run full diagnostic scan & suggest auto-fixes",
                ),
            )
        }
        viewModelScope.launch {
            try {
                val snapshot = buildLadyDiagnosticsSnapshot()
                val plan = ladyEngine.runStructuredDiagnosis(snapshot)
                val replyText = "${plan.headline}\n${plan.summary}"
                _uiState.update {
                    it.copy(
                        isLadyThinking = false,
                        ladyLastStatusLevel = plan.statusLevel,
                        ladyMessages = it.ladyMessages + LadyChatMessage(
                            id = ladySeq++,
                            isFromUser = false,
                            text = replyText,
                            actions = plan.actions,
                        ),
                    )
                }
            } catch (e: TimeoutCancellationException) {
                android.util.Log.e("NotiCapViewModel", "Loxy AI diagnosis timed out; using on-device fallback", e)
                replyWithLocalDiagnostics()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Firebase not initialised, App Check rejection, HTTP 429/5xx or any other
                // transport failure: fall back to the on-device diagnostic instead of an error.
                android.util.Log.e("NotiCapViewModel", "Loxy AI diagnosis failed; using on-device fallback", e)
                replyWithLocalDiagnostics()
            }
        }
    }

    fun askLady(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty() || _uiState.value.isLadyThinking) return
        val historyBefore = _uiState.value.ladyMessages
        val userMsg = LadyChatMessage(id = ladySeq++, isFromUser = true, text = trimmed)
        val assistantMsgId = ladySeq++
        _uiState.update {
            it.copy(
                isLadyThinking = true,
                ladyMessages = it.ladyMessages + userMsg,
            )
        }
        viewModelScope.launch {
            // Declared outside the try so the catch blocks can tell whether a partial
            // streamed reply was already added to the chat.
            var streamingAdded = false
            try {
                val snapshot = buildLadyDiagnosticsSnapshot()
                val fullReply = ladyEngine.streamChatReply(
                    history = historyBefore,
                    userQuestion = trimmed,
                    snapshot = snapshot,
                ) { partial ->
                    _uiState.update { state ->
                        val updated = if (!streamingAdded) {
                            streamingAdded = true
                            state.ladyMessages + LadyChatMessage(
                                id = assistantMsgId,
                                isFromUser = false,
                                text = partial,
                            )
                        } else {
                            state.ladyMessages.map { msg ->
                                if (msg.id == assistantMsgId) msg.copy(text = partial) else msg
                            }
                        }
                        state.copy(ladyMessages = updated)
                    }
                }
                _uiState.update { state ->
                    val updated = if (!streamingAdded) {
                        state.ladyMessages + LadyChatMessage(
                            id = assistantMsgId,
                            isFromUser = false,
                            text = fullReply,
                        )
                    } else {
                        state.ladyMessages.map { msg ->
                            if (msg.id == assistantMsgId) msg.copy(text = fullReply) else msg
                        }
                    }
                    state.copy(isLadyThinking = false, ladyMessages = updated)
                }
            } catch (e: TimeoutCancellationException) {
                android.util.Log.e("NotiCapViewModel", "Loxy AI chat timed out; using on-device fallback", e)
                replyWithLocalDiagnosticsForChat(assistantMsgId, streamingAdded)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Firebase not initialised, App Check rejection, HTTP 429/5xx or any other
                // transport failure: fall back to the on-device diagnostic instead of an error.
                android.util.Log.e("NotiCapViewModel", "Loxy AI chat failed; using on-device fallback", e)
                replyWithLocalDiagnosticsForChat(assistantMsgId, streamingAdded)
            }
        }
    }

    /**
     * On-device diagnostic fallback. Performs no network calls at all, so it always
     * produces an answer and replaces the error the user would otherwise see when
     * Firebase AI is unreachable - App Check rejection, Firebase not initialised, a
     * timeout, or an HTTP 429/5xx response.
     */
    private suspend fun runLocalDiagnostics(context: Context): LadyDiagnosticPlan {
        // Re-read the permission state straight from the system instead of trusting the
        // cached UI state, so the fallback reflects what is actually true right now.
        val listenerGranted = DeviceIntegration.isNotificationListenerEnabled(context)
        val postNotifGranted = DeviceIntegration.isPostNotificationsGranted(context)
        val batteryUnrestricted = DeviceIntegration.isBatteryUnrestricted(context)
        return withContext(Dispatchers.Default) {
            ladyEngine.buildLocalPlan(
                buildLadyDiagnosticsSnapshot().copy(
                    listenerPermissionGranted = listenerGranted,
                    postNotifPermissionGranted = postNotifGranted,
                    batteryUnrestricted = batteryUnrestricted,
                ),
            )
        }
    }

    /** Appends the on-device diagnostic as a normal Loxy reply, never as an error. */
    private suspend fun replyWithLocalDiagnostics() {
        val plan = runCatching { runLocalDiagnostics(appContext) }.getOrNull()
        if (plan == null) {
            appendLadyError("Loxy AI couldn't reach Firebase AI right now.")
            return
        }
        _uiState.update {
            it.copy(
                isLadyThinking = false,
                ladyLastStatusLevel = plan.statusLevel,
                ladyMessages = it.ladyMessages + LadyChatMessage(
                    id = ladySeq++,
                    isFromUser = false,
                    text = "${plan.headline}\n${plan.summary}",
                    actions = plan.actions,
                ),
            )
        }
    }

    /**
     * Chat variant of [replyWithLocalDiagnostics]: reuses the streaming placeholder when
     * one was already added, so the local answer replaces the partial text instead of
     * leaving a half-streamed message next to a second reply.
     */
    private suspend fun replyWithLocalDiagnosticsForChat(assistantMsgId: Long, streamingAdded: Boolean) {
        val plan = runCatching { runLocalDiagnostics(appContext) }.getOrNull()
        if (plan == null) {
            appendLadyError("Loxy AI couldn't reach Firebase AI right now.")
            return
        }
        val localText = "${plan.headline}\n${plan.summary}"
        _uiState.update { state ->
            val updated = if (streamingAdded) {
                state.ladyMessages.map { msg ->
                    if (msg.id == assistantMsgId) {
                        msg.copy(text = localText, actions = plan.actions, isError = false)
                    } else {
                        msg
                    }
                }
            } else {
                state.ladyMessages + LadyChatMessage(
                    id = assistantMsgId,
                    isFromUser = false,
                    text = localText,
                    actions = plan.actions,
                )
            }
            state.copy(
                isLadyThinking = false,
                ladyLastStatusLevel = plan.statusLevel,
                ladyMessages = updated,
            )
        }
    }

    private fun appendLadyError(message: String) {
        val userFriendly = when {
            message.contains("Default FirebaseApp is not initialized", ignoreCase = true) ->
                "Firebase initialization is pending. Please restart NotiCap Next with an active internet connection to initialize Loxy AI."
            message.contains("App Check", ignoreCase = true) ->
                "App Check verification failed. Ensure you are running the genuine signed NotiCap Next build."
            else -> message
        }
        _uiState.update {
            it.copy(
                isLadyThinking = false,
                ladyMessages = it.ladyMessages + LadyChatMessage(
                    id = ladySeq++,
                    isFromUser = false,
                    text = userFriendly,
                    isError = true,
                ),
            )
        }
    }

    fun executeLadyAction(
        messageId: Long,
        actionId: LadyFixActionId,
        onRequestPostNotif: () -> Unit,
    ) {
        when (actionId) {
            LadyFixActionId.ENABLE_MASTER -> toggleMaster(true)
            LadyFixActionId.STOP_FOCUS -> stopFocus()
            LadyFixActionId.REBIND_LISTENER -> fixServiceHealth()
            LadyFixActionId.RUN_LIVE_PROBE -> runLiveHealthCheck()
            LadyFixActionId.RESYNC_APPS -> resyncInstalledApps()
            LadyFixActionId.OPEN_NOTIF_ACCESS -> openNotificationAccessSettings()
            LadyFixActionId.OPEN_BATTERY_SETTINGS -> openOemBatterySaver()
            LadyFixActionId.REQUEST_POST_NOTIF -> onRequestPostNotif()
            LadyFixActionId.OPEN_SHIZUKU_PAIRING -> {
                setLadySheetOpen(false)
                setShizukuSheetOpen(true)
            }
            LadyFixActionId.OPEN_PLANS -> {
                setLadySheetOpen(false)
                setPlansSheetOpen(true)
            }
        }
        _uiState.update { state ->
            state.copy(
                ladyMessages = state.ladyMessages.map { msg ->
                    if (msg.id == messageId) {
                        msg.copy(
                            actions = msg.actions.map { act ->
                                if (act.actionId == actionId) act.copy(applied = true) else act
                            },
                        )
                    } else {
                        msg
                    }
                },
            )
        }
    }

    fun autoFixAllSafeLadyActions(onRequestPostNotif: () -> Unit) {
        val pending = _uiState.value.ladyMessages.flatMap { msg ->
            msg.actions
                .filter { it.actionId.isSafeAutoFix && !it.applied }
                .map { msg.id to it.actionId }
        }
        pending.forEach { (msgId, actId) ->
            executeLadyAction(msgId, actId, onRequestPostNotif)
        }
        if (pending.isNotEmpty()) {
            showToast("Applied ${pending.size} safe auto-fix${if (pending.size == 1) "" else "es"}")
        }
    }

    fun replayOnboarding() {
        viewModelScope.launch {
            repository.preferences.update {
                it.setOnboardingStep(0)
                it.setOnboardingDone(false)
            }
        }
    }

    fun toggleChecklistItem(action: String) {
        when (action) {
            "notificationAccess" -> {
                DeviceIntegration.openNotificationListenerSettings(appContext)
                showToast("Enable NotiCap Next in Notification access")
            }
            "postNotifications" -> {
                DeviceIntegration.openAppNotificationSettings(appContext)
            }
            "battery" -> {
                val opened = DeviceIntegration.openBatteryOptimizationSettings(appContext)
                if (!opened) {
                    DeviceIntegration.openAppDetailsSettings(appContext)
                }
                viewModelScope.launch {
                    repository.preferences.update { it.setBatteryDone(true) }
                }
            }
            "autostart" -> {
                val opened = DeviceIntegration.openHyperOsAutostart(appContext)
                viewModelScope.launch {
                    repository.preferences.update { it.setAutostartDone(true) }
                }
                showToast(
                    if (opened) "Turn ON Autostart for NotiCap Next" else "Opened app settings",
                )
            }
            "lockedInRecents" -> {
                viewModelScope.launch {
                    val cur = repository.preferences.getOnce().lockedRecentsDone
                    repository.preferences.update { it.setLockedRecentsDone(!cur) }
                }
            }
            "pauseUnusedOff" -> {
                DeviceIntegration.openAppDetailsSettings(appContext)
                viewModelScope.launch {
                    repository.preferences.update { it.setPauseUnusedDone(true) }
                }
            }
            "floatingOffForLimited" -> {
                viewModelScope.launch {
                    val cur = repository.preferences.getOnce().floatingOffDone
                    repository.preferences.update { it.setFloatingOffDone(!cur) }
                }
            }
        }
    }

    fun onPostNotificationPermissionResult(granted: Boolean) {
        cachedPostNotifPerm = granted
        _uiState.update {
            it.copy(
                postNotifPermissionGranted = granted,
                checklist = it.checklist.copy(postNotifications = granted),
            )
        }
    }

    fun setHyperOsProfile(profile: HyperOsProfile) {
        viewModelScope.launch {
            repository.preferences.update { it.setHyperOsProfile(profile) }
        }
    }

    fun openOemBatterySaver() {
        val opened = DeviceIntegration.openOemBatterySaver(appContext)
        if (!opened) {
            DeviceIntegration.openBatteryOptimizationSettings(appContext)
        }
    }

    fun toggleMaster(enabled: Boolean) {
        NotiCapSoundPlayer.play(if (enabled) UiSound.TOGGLE_ON else UiSound.TOGGLE_OFF)
        viewModelScope.launch {
            repository.preferences.update { it.setMasterEnabled(enabled) }
            showToast(if (enabled) "Filtering resumed" else "Filtering paused")
        }
    }

    fun fixServiceHealth() {
        if (!DeviceIntegration.isNotificationListenerEnabled(appContext)) {
            DeviceIntegration.openNotificationListenerSettings(appContext)
            showToast("Turn ON Notification access for NotiCap Next")
            return
        }
        val restarted = NotiCapListenerService.forceRestartListener(appContext)
        refreshDevicePermissions()
        showToast(if (restarted) "Rebinding notification listener…" else "Checking listener status")
    }

    fun openNotificationAccessSettings() {
        DeviceIntegration.openNotificationListenerSettings(appContext)
    }

    fun runLiveHealthCheck() {
        if (_uiState.value.isTestingListener) return
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingListener = true) }
            val report = HealthCheckHelper.runLiveCheck(appContext)
            _uiState.update { it.copy(healthCheckReport = report, isTestingListener = false) }
            showToast(report.summary)
        }
    }

    fun startFocus(minutes: Int) {
        val safeMinutes = minutes.coerceIn(5, 240)
        val endMs = System.currentTimeMillis() + safeMinutes * 60_000L
        viewModelScope.launch {
            repository.preferences.update { it.setFocus(endMs, safeMinutes) }
            startFocusTicker(endMs)
            showToast("Focus on for $safeMinutes min")
        }
    }

    fun stopFocus() {
        focusJob?.cancel()
        focusJob = null
        viewModelScope.launch {
            repository.preferences.update { it.setFocus(0L, 0) }
            _uiState.update { it.copy(focusSecondsRemaining = 0, focusDurationMinutes = 0) }
            showToast("Focus ended")
        }
    }

    fun extendFocus(extraMinutes: Int = 15) {
        viewModelScope.launch {
            val prefs = repository.preferences.getOnce()
            val base = maxOf(prefs.focusEndTimeMs, System.currentTimeMillis())
            val newEnd = base + extraMinutes * 60_000L
            val newDuration = prefs.focusDurationMinutes + extraMinutes
            repository.preferences.update { it.setFocus(newEnd, newDuration) }
            startFocusTicker(newEnd)
            showToast("Extended Focus by $extraMinutes min")
        }
    }

    private fun startFocusTicker(endMs: Long) {
        focusJob?.cancel()
        focusJob = viewModelScope.launch {
            while (true) {
                val remaining = ((endMs - System.currentTimeMillis()) / 1000L).toInt()
                if (remaining <= 0) {
                    repository.preferences.update { it.setFocus(0L, 0) }
                    _uiState.update { it.copy(focusSecondsRemaining = 0, focusDurationMinutes = 0) }
                    showToast("Focus session finished")
                    break
                }
                _uiState.update { it.copy(focusSecondsRemaining = remaining) }
                delay(1000L)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setAppsFilter(filter: AppsFilter) {
        _uiState.update { it.copy(appsFilter = filter) }
    }

    fun toggleBulkSelect(appId: String) {
        _uiState.update { current ->
            val next = if (appId in current.selectedAppIdsForBulk) {
                current.selectedAppIdsForBulk - appId
            } else {
                current.selectedAppIdsForBulk + appId
            }
            current.copy(selectedAppIdsForBulk = next)
        }
    }

    fun clearBulkSelection() {
        _uiState.update { it.copy(selectedAppIdsForBulk = emptySet()) }
    }

    fun applyBulkRule(mode: AppMode, limit: Int, window: LimitWindow) {
        val ids = _uiState.value.selectedAppIdsForBulk.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            ids.forEach { pkg ->
                repository.dao.getRule(pkg)?.let { rule ->
                    repository.dao.upsertRule(
                        rule.copy(
                            modeName = mode.name,
                            limitCount = limit.coerceIn(0, 100),
                            windowName = window.name,
                        ),
                    )
                }
            }
            withContext(Dispatchers.Main) {
                clearBulkSelection()
                showToast("Updated ${ids.size} apps")
            }
        }
    }

    private fun mutateRule(appId: String, transform: (AppRuleEntity) -> AppRuleEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = repository.dao.getRule(appId) ?: return@launch
            repository.dao.upsertRule(transform(current))
        }
    }

    fun updateAppMode(appId: String, mode: AppMode) {
        val state = _uiState.value
        val existingApp = state.apps.find { it.id == appId }
        val wantsCapped = mode != AppMode.UNLIMITED
        val wasCapped = existingApp != null && existingApp.mode != AppMode.UNLIMITED && !existingApp.alwaysAllowAll
        if (wantsCapped && !wasCapped && !state.entitlement.tier.hasUnlimitedApps &&
            state.cappedAppsCount >= state.entitlement.effectiveMaxApps
        ) {
            _uiState.update { it.copy(slotLimitBlockedAppName = existingApp?.name ?: "This app") }
            return
        }
        mutateRule(appId) { it.copy(modeName = mode.name) }
    }

    fun dismissSlotLimitDialog() {
        _uiState.update { it.copy(slotLimitBlockedAppName = null) }
    }

    fun updateAppLimit(appId: String, newLimit: Int) =
        mutateRule(appId) { it.copy(limitCount = newLimit.coerceIn(0, 100)) }

    fun updateAppWindow(appId: String, window: LimitWindow) =
        mutateRule(appId) { it.copy(windowName = window.name) }

    fun updateAppOverflow(appId: String, action: OverflowAction) =
        mutateRule(appId) { it.copy(overflowActionName = action.name) }

    fun addVipContact(appId: String, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        mutateRule(appId) { rule ->
            val updated = (NotiCapRepository.splitCsv(rule.vipContactsCsv) + trimmed).distinct()
            rule.copy(vipContactsCsv = updated.joinToString(","))
        }
    }

    fun removeVipContact(appId: String, name: String) = mutateRule(appId) { rule ->
        val updated = NotiCapRepository.splitCsv(rule.vipContactsCsv).filterNot { it.equals(name, true) }
        rule.copy(vipContactsCsv = updated.joinToString(","))
    }

    fun addPriorityKeyword(appId: String, keyword: String) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return
        mutateRule(appId) { rule ->
            val updated = (NotiCapRepository.splitCsv(rule.priorityKeywordsCsv) + trimmed).distinct()
            rule.copy(priorityKeywordsCsv = updated.joinToString(","))
        }
    }

    fun removePriorityKeyword(appId: String, keyword: String) = mutateRule(appId) { rule ->
        val updated = NotiCapRepository.splitCsv(rule.priorityKeywordsCsv).filterNot { it.equals(keyword, true) }
        rule.copy(priorityKeywordsCsv = updated.joinToString(","))
    }

    fun toggleQuietSchedule(appId: String, enabled: Boolean) =
        mutateRule(appId) { it.copy(quietEnabled = enabled) }

    fun updateQuietScheduleHours(appId: String, startHour: Int, endHour: Int) = mutateRule(appId) {
        it.copy(quietStartHour = startHour.coerceIn(0, 23), quietEndHour = endHour.coerceIn(0, 23))
    }

    fun grantTemporaryPass(packageName: String, untilMs: Long) {
        mutateRule(packageName) { it.copy(tempPassUntilMs = untilMs) }
        showToast(if (untilMs > System.currentTimeMillis()) "Temporary pass granted" else "Pass cleared")
    }

    fun upsertChannelCap(
        packageName: String,
        channelName: String,
        limit: Int,
        window: LimitWindow,
        mode: AppMode,
    ) {
        val cleanName = channelName.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.dao.upsertChannelCap(
                ChannelCapEntity(
                    packageName = packageName,
                    channelName = cleanName,
                    limitCount = limit.coerceIn(0, 100),
                    windowName = window.name,
                    modeName = mode.name,
                ),
            )
        }
    }

    fun deleteChannelCap(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.dao.deleteChannelCap(id)
        }
    }

    fun toggleAppRepeatBreakthrough(appId: String, enabled: Boolean) =
        mutateRule(appId) { it.copy(repeatBreakthroughEnabled = enabled) }

    suspend fun computeCapPreview(
        packageName: String,
        mode: AppMode,
        limit: Int,
        window: LimitWindow,
    ): CapPreviewSummary = withContext(Dispatchers.IO) {
        repository.computeCapPreview(packageName, mode, limit, window)
    }

    suspend fun getRecentSendersForApp(packageName: String): List<String> = withContext(Dispatchers.IO) {
        val sinceMs = System.currentTimeMillis() - 14L * 24 * 60 * 60 * 1000L
        repository.dao.getEventsForAppSince(packageName, sinceMs)
            .map { it.sender.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(12)
    }

    fun openHeldNotification(
        id: String,
        preferExactIntent: Boolean = true,
        removeFromHeld: Boolean = true,
        launcherContext: Context? = null,
    ) {
        val numericId = id.toLongOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val ev = repository.dao.getEventById(numericId) ?: return@launch
            val ctx = launcherContext ?: appContext
            val cachedPi = if (preferExactIntent) {
                NotiCapListenerService.getCachedIntent(
                    eventId = ev.id,
                    sbnKey = ev.sbnKey,
                    packageName = ev.packageName,
                    sender = ev.sender,
                )
            } else {
                null
            }
            var opened = false
            if (cachedPi != null) {
                opened = runCatching {
                    cachedPi.send()
                    true
                }.getOrDefault(false)
            }
            if (!opened) {
                opened = DeviceIntegration.launchApp(ctx, ev.packageName)
            }
            if (removeFromHeld && opened) {
                repository.dao.removeFromHeldInbox(ev.id)
                NotiCapListenerService.removeCachedIntent(ev.id, ev.sbnKey, ev.packageName, ev.sender)
            }
            if (!opened) {
                withContext(Dispatchers.Main) {
                    showToast("Couldn't open app directly")
                }
            }
        }
    }

    fun openHeldNotificationUrl(url: String) {
        DeviceIntegration.openUrl(appContext, url)
    }

    fun notifyCopiedNotificationText() {
        showToast("Copied text")
    }

    fun openOriginatingAppSettings(packageName: String, appName: String) {
        DeviceIntegration.openAppNotificationSettings(appContext, packageName)
        showToast("Opened $appName notification settings")
    }

    fun deleteHeldNotification(id: String) {
        val numericId = id.toLongOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.dao.removeFromHeldInbox(numericId)
            withContext(Dispatchers.Main) {
                showToast("Removed from Held inbox")
            }
        }
    }

    fun alwaysAllowSender(id: String) {
        val numericId = id.toLongOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val ev = repository.dao.getEventById(numericId) ?: return@launch
            repository.dao.getRule(ev.packageName)?.let { rule ->
                val updated = (NotiCapRepository.splitCsv(rule.vipContactsCsv) + ev.sender).distinct()
                repository.dao.upsertRule(rule.copy(vipContactsCsv = updated.joinToString(",")))
            }
            repository.dao.removeFromHeldInbox(numericId)
            withContext(Dispatchers.Main) {
                showToast("${ev.sender} added as VIP")
            }
        }
    }

    fun allowHeldOnce(id: String, launcherContext: Context? = null) {
        openHeldNotification(id, preferExactIntent = true, removeFromHeld = true, launcherContext = launcherContext)
    }

    fun resumeAppFor30Min(packageName: String) {
        grantTemporaryPass(packageName, System.currentTimeMillis() + 30L * 60_000L)
    }

    fun raiseAppCapPlusOne(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val rule = repository.dao.getRule(packageName) ?: return@launch
            val next = (rule.limitCount + 1).coerceAtMost(100)
            repository.dao.upsertRule(rule.copy(limitCount = next))
            withContext(Dispatchers.Main) {
                showToast("${rule.appName} cap raised to $next")
            }
        }
    }

    fun toggleHeldPin(id: String) {
        val numericId = id.toLongOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val ev = repository.dao.getEventById(numericId) ?: return@launch
            repository.dao.setHeldPinned(numericId, !ev.isPinned)
        }
    }

    fun snoozeHeldOneHour(id: String) {
        val numericId = id.toLongOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val ev = repository.dao.getEventById(numericId) ?: return@launch
            val now = System.currentTimeMillis()
            val next = if (ev.snoozedUntilMs > now) 0L else now + 60L * 60_000L
            repository.dao.setHeldSnoozedUntil(numericId, next)
            withContext(Dispatchers.Main) {
                showToast(if (next > 0L) "Snoozed for 1 hour" else "Snooze cleared")
            }
        }
    }

    fun toggleHeldRead(id: String) {
        val numericId = id.toLongOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val ev = repository.dao.getEventById(numericId) ?: return@launch
            repository.dao.setHeldRead(numericId, !ev.isRead)
        }
    }

    fun markAllHeldRead() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.dao.markAllHeldRead()
            withContext(Dispatchers.Main) { showToast("All marked read") }
        }
    }

    fun clearAllHeld() {
        viewModelScope.launch(Dispatchers.IO) {
            val currentIds = repository.dao.getHeldEventsOnce().map { it.id }
            if (currentIds.isEmpty()) return@launch
            repository.dao.clearHeldInbox()
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(recentlyClearedHeldIds = currentIds) }
                showToast("Cleared ${currentIds.size} held alerts", actionLabel = "Undo", isUndoClearHeld = true)
            }
        }
    }

    fun clearHeldForApp(appId: String, appName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val ids = repository.dao.getHeldEventsOnce().filter { it.packageName == appId }.map { it.id }
            if (ids.isEmpty()) return@launch
            repository.dao.clearHeldInboxForApp(appId)
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(recentlyClearedHeldIds = ids) }
                showToast("Cleared $appName alerts", actionLabel = "Undo", isUndoClearHeld = true)
            }
        }
    }

    fun undoClearHeld() {
        val ids = _uiState.value.recentlyClearedHeldIds
        if (ids.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.dao.restoreToHeldInbox(ids)
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(recentlyClearedHeldIds = emptyList()) }
                showToast("Restored ${ids.size} alerts")
            }
        }
    }

    fun updateGlobalDefault(limit: Int, window: LimitWindow) {
        viewModelScope.launch {
            repository.preferences.update { it.setGlobalDefault(limit.coerceIn(0, 100), window) }
        }
    }

    fun applyGlobalDefaultToManualApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val prefs = repository.preferences.getOnce()
            repository.dao.getAllRulesOnce()
                .filter { it.modeName == AppMode.MANUAL.name }
                .forEach { rule ->
                    repository.dao.upsertRule(
                        rule.copy(
                            limitCount = prefs.globalDefaultLimit,
                            windowName = prefs.globalDefaultWindow.name,
                        ),
                    )
                }
            withContext(Dispatchers.Main) {
                showToast("Applied default rule to capped apps")
            }
        }
    }

    fun applyCapPreset(preset: CapPreset) {
        viewModelScope.launch(Dispatchers.IO) {
            val count = repository.applyCapPreset(preset)
            withContext(Dispatchers.Main) {
                showToast("${preset.label} preset applied to $count apps")
            }
        }
    }

    fun setGlobalRepeatBreakthrough(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.update { it.setRepeatBreakthroughEnabled(enabled) }
        }
    }

    fun setLeaderboardSort(sort: LeaderboardSort) {
        _uiState.update { it.copy(leaderboardSort = sort) }
    }

    fun setAutoPurgeDays(days: Int) {
        viewModelScope.launch {
            repository.preferences.update { it.setAutoPurgeDays(days) }
        }
    }

    fun setSmartDigestEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.update { it.setSmartDigestEnabled(enabled) }
        }
    }

    fun setTelemetryPollInterval(interval: TelemetryPollInterval) {
        viewModelScope.launch {
            repository.preferences.update { it.setTelemetryPollInterval(interval) }
            if (_uiState.value.currentTab == MainTab.METRICS && isAppInForeground) {
                startMetricsPollingIfActive()
            }
            showToast("Telemetry refresh: ${interval.label}")
        }
    }

    // --- Plans, Dev Switcher & Rewarded Ad Flow ---

    fun setPlansSheetOpen(open: Boolean) {
        _uiState.update { it.copy(showPlansSheet = open) }
    }

    fun selectPlanTier(tier: PlanTier) {
        // The production edition must sell plans through Google Play Billing. Real billing is
        // not wired up yet, and it cannot work for a sideloaded APK anyway, so block the
        // switch with an explanation instead of silently granting a paid tier for free.
        // The dev edition keeps simulated switching so testers can exercise every plan.
        if (BuildConfig.ENABLE_IAP && tier != PlanTier.FREE) {
            showToast("Paid plans are sold through Google Play. Install NotiCap Next from Google Play to upgrade.")
            return
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val expiresAt = when (tier) {
                PlanTier.DAILY_PASS -> now + NextPlanConstants.DAILY_PASS_DURATION_MS
                PlanTier.FREE, PlanTier.MONTHLY_PRO, PlanTier.ANNUAL_PRO -> 0L
            }
            val isDevMonthly = tier == PlanTier.MONTHLY_PRO
            repository.preferences.update { ed ->
                ed.setPlan(tier = tier, isDevMonthly = isDevMonthly, expiresAtMs = expiresAt)
            }
            showToast(
                when (tier) {
                    PlanTier.FREE -> "Switched to Free preview (10 apps · 5h/day)"
                    PlanTier.DAILY_PASS -> "Daily Pass active (24h nonstop)"
                    PlanTier.MONTHLY_PRO -> "Monthly Pro active (Dev package)"
                    PlanTier.ANNUAL_PRO -> "Annual Pro active (All features)"
                },
            )
        }
    }

    fun simulateDailyLimitExhausted() {
        viewModelScope.launch {
            val today = StoredPreferences.todayKey()
            repository.preferences.update { ed ->
                ed.setPlan(PlanTier.FREE, isDevMonthly = false, expiresAtMs = 0L)
                ed.setCappingElapsed(today, NextPlanConstants.FREE_BASE_CAPPING_MS + 60_000L)
            }
            showToast("Simulated 5h Free limit reached")
        }
    }

    fun resetDailyLimitsAndAds() {
        viewModelScope.launch {
            val today = StoredPreferences.todayKey()
            repository.preferences.update { ed ->
                ed.resetDailyLimits(today)
                ed.setMetricsPeekUntilMs(0L)
            }
            showToast("Daily timer, bonus slots & 3/3 ads reset")
        }
    }

    fun requestRewardedAd(reward: RewardedAdReward) {
        val entitlement = _uiState.value.entitlement
        if (!entitlement.canWatchRewardedAd) {
            showToast("Daily ad limit reached (3/3 used today)")
            return
        }
        _uiState.update { it.copy(pendingAdReward = reward, slotLimitBlockedAppName = null) }
    }

    fun dismissRewardedAd() {
        _uiState.update { it.copy(pendingAdReward = null) }
    }

    fun completeRewardedAd(reward: RewardedAdReward) {
        viewModelScope.launch {
            val prefs = repository.preferences.getOnce()
            if (prefs.rewardedAdsWatchedToday >= NextPlanConstants.MAX_REWARDED_ADS_PER_DAY) {
                _uiState.update { it.copy(pendingAdReward = null) }
                showToast("All 3 daily rewarded ads used")
                return@launch
            }
            val today = StoredPreferences.todayKey()
            val nextAdCount = (prefs.rewardedAdsWatchedToday + 1).coerceAtMost(NextPlanConstants.MAX_REWARDED_ADS_PER_DAY)
            repository.preferences.update { ed ->
                ed.setRewardedAdsWatchedToday(today, nextAdCount)
                when (reward) {
                    RewardedAdReward.SKIP_RESET_PLUS_2H ->
                        ed.setBonusCappingMs(today, prefs.bonusCappingMs + NextPlanConstants.AD_BONUS_CAPPING_MS)
                    RewardedAdReward.BONUS_FIVE_SLOTS ->
                        ed.setBonusAppSlots(today, prefs.bonusAppSlots + NextPlanConstants.AD_BONUS_APP_SLOTS)
                    RewardedAdReward.METRICS_PEEK_24H ->
                        ed.setMetricsPeekUntilMs(System.currentTimeMillis() + NextPlanConstants.AD_METRICS_PEEK_MS)
                }
            }
            _uiState.update { it.copy(pendingAdReward = null) }
            showToast("Unlocked ${reward.shortAction} · ${3 - nextAdCount}/3 ads left")
        }
    }

    // --- Local Backup, Restore & Telemetry Export (SAF, zero storage permissions) ---

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    suspend fun importBackupJson(json: String): Int = repository.importBackupJson(json)

    fun exportMetricsCsv(): String {
        val state = _uiState.value
        val hw = state.hardwareTelemetry
        val sb = StringBuilder()
        sb.appendLine("metric,value")
        sb.appendLine("device_model,\"${hw.deviceModel}\"")
        sb.appendLine("android_release,\"${hw.androidRelease} (API ${hw.sdkInt})\"")
        sb.appendLine("battery_percent,${hw.batteryPercent}")
        sb.appendLine("battery_status,\"${hw.batteryStatusLabel}\"")
        sb.appendLine("battery_voltage_mv,${hw.batteryVoltageMv}")
        sb.appendLine("battery_temp_c,${hw.batteryTempCelsius ?: "N/A"}")
        sb.appendLine("battery_current_ma,${hw.batteryCurrentNowMa ?: "N/A"}")
        sb.appendLine("ram_used_mb,${hw.ramUsedMb}")
        sb.appendLine("ram_total_mb,${hw.ramTotalMb}")
        sb.appendLine("storage_free_gb,${"%.2f".format(Locale.US, hw.storageFreeGb)}")
        sb.appendLine("storage_total_gb,${"%.2f".format(Locale.US, hw.storageTotalGb)}")
        sb.appendLine("held_today,${state.totalHeldRecordedToday}")
        sb.appendLine("allowed_today,${state.totalAllowedToday}")
        sb.appendLine("status_bar_ram_kb_today,${"%.1f".format(Locale.US, state.analyticsSummary.totalStatusBarRamKbToday)}")
        sb.appendLine("battery_saved_mah_today,${"%.3f".format(Locale.US, state.analyticsSummary.totalBatterySavedMahToday)}")
        sb.appendLine("duplicates_suppressed_today,${state.engineStats.duplicatesSuppressedToday}")
        sb.appendLine("bursts_coalesced_today,${state.engineStats.burstsCoalescedToday}")
        sb.appendLine("otp_failopens_today,${state.engineStats.otpFailOpensToday}")
        sb.appendLine()
        sb.appendLine("app_name,package_name,total_today,allowed_today,held_today,ram_kb,wake_weight,battery_saved_mah,uid_net_delta")
        state.appResourceMetricsToday.forEach { m ->
            sb.appendLine(
                "\"${m.appName}\",${m.packageName},${m.totalToday},${m.allowedToday},${m.heldToday}," +
                    "${"%.1f".format(Locale.US, m.totalRamKb)},${m.totalWakeWeight}," +
                    "${"%.3f".format(Locale.US, m.estimatedBatterySavedMah)},\"${m.formatNetworkLabel()}\"",
            )
        }
        sb.appendLine()
        sb.appendLine("day,allowed,held")
        state.dailyStats.forEach { d ->
            sb.appendLine("${d.dayLabel},${d.allowed},${d.held}")
        }
        return sb.toString()
    }

    fun exportMetricsJson(): String {
        val state = _uiState.value
        val hw = state.hardwareTelemetry
        val root = JSONObject()
        root.put("app", "NotiCap Next 0.9.0-next")
        root.put("plan", state.entitlement.activeLabel)
        root.put("exportedAtMs", System.currentTimeMillis())
        root.put(
            "deviceHealth",
            JSONObject().apply {
                put("device", hw.deviceModel)
                put("android", hw.androidRelease)
                put("sdk", hw.sdkInt)
                put("batteryPercent", hw.batteryPercent)
                put("batteryVoltageMv", hw.batteryVoltageMv)
                put("batteryTempC", hw.batteryTempCelsius ?: JSONObject.NULL)
                put("batteryCurrentMa", hw.batteryCurrentNowMa ?: JSONObject.NULL)
                put("ramUsedMb", hw.ramUsedMb)
                put("ramTotalMb", hw.ramTotalMb)
                put("storageFreeGb", hw.storageFreeGb)
                put("storageTotalGb", hw.storageTotalGb)
            },
        )
        root.put(
            "perAppNotificationResources",
            JSONArray().apply {
                state.appResourceMetricsToday.forEach { m ->
                    put(JSONObject().apply {
                        put("appName", m.appName)
                        put("packageName", m.packageName)
                        put("totalToday", m.totalToday)
                        put("allowedToday", m.allowedToday)
                        put("heldToday", m.heldToday)
                        put("statusBarRamKb", m.totalRamKb)
                        put("payloadBytes", m.totalPayloadBytes)
                        put("bitmapBytes", m.totalBitmapBytes)
                        put("wakeWeight", m.totalWakeWeight)
                        put("batterySavedMah", m.estimatedBatterySavedMah)
                        put("networkDelta", m.formatNetworkLabel())
                    })
                }
            },
        )
        root.put(
            "analytics7d",
            JSONArray().apply {
                state.dailyStats.forEach { d ->
                    put(JSONObject().apply {
                        put("day", d.dayLabel)
                        put("allowed", d.allowed)
                        put("held", d.held)
                    })
                }
            },
        )
        return root.toString(2)
    }

    fun setDemoSheetOpen(open: Boolean) {
        _uiState.update { it.copy(isDemoSheetOpen = open) }
    }

    fun dismissBanner() {
        bannerJob?.cancel()
        _uiState.update { it.copy(activeBanner = null) }
    }

    fun interactWithBanner(opened: Boolean) {
        val b = _uiState.value.activeBanner ?: return
        dismissBanner()
        simulateUserSignal(b.appId, opened = opened)
    }

    fun sendTestNotifications(appId: String, count: Int, type: DemoNotifType = DemoNotifType.NORMAL) {
        val app = _uiState.value.apps.find { it.id == appId } ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            var held = 0
            var allowed = 0
            repeat(count.coerceIn(1, 10)) { idx ->
                val seq = testSeq++
                val sender = when (type) {
                    DemoNotifType.OTP_OR_BANK -> "Security Code"
                    DemoNotifType.CALL_OR_ALARM -> "Incoming Call"
                    DemoNotifType.NORMAL -> "${app.name} Test"
                }
                val preview = when (type) {
                    DemoNotifType.OTP_OR_BANK -> "Your verification code is ${482100 + seq}"
                    DemoNotifType.CALL_OR_ALARM -> "Missed call from Mom"
                    DemoNotifType.NORMAL -> "Sample alert #$seq for rule testing"
                }
                val category = when (type) {
                    DemoNotifType.CALL_OR_ALARM -> android.app.Notification.CATEGORY_CALL
                    else -> android.app.Notification.CATEGORY_MESSAGE
                }
                val payloadSize = (sender.length + preview.length) * 2
                val wake = when (type) {
                    DemoNotifType.CALL_OR_ALARM -> 4
                    DemoNotifType.OTP_OR_BANK -> 2
                    DemoNotifType.NORMAL -> 1
                }
                val decision = repository.evaluateIncomingNotification(
                    sbnKey = "local_test_${now}_$seq",
                    packageName = app.id,
                    sender = sender,
                    preview = preview,
                    category = category,
                    timestampMs = now + idx * 10L,
                    payloadBytes = payloadSize,
                    bitmapBytes = 0,
                    estimatedRamBytes = (48 * 1024) + payloadSize,
                    wakeWeight = wake,
                    uidNetDeltaBytes = -1L,
                )
                if (decision.verdict == FilterVerdict.ALLOW || decision.verdict == FilterVerdict.EXCEPTION) {
                    allowed++
                    if (idx == 0) {
                        withContext(Dispatchers.Main) {
                            showBanner(
                                ActiveBanner(
                                    id = "banner_$seq",
                                    appId = app.id,
                                    appName = app.name,
                                    appColor = app.color,
                                    appIconKey = app.iconKey,
                                    sender = sender,
                                    preview = preview,
                                    exceptionReason = decision.exceptionReason,
                                ),
                            )
                        }
                    }
                } else {
                    held++
                }
            }
            withContext(Dispatchers.Main) {
                showToast("Rule test: $allowed allowed, $held held")
            }
        }
    }

    private fun showBanner(banner: ActiveBanner) {
        bannerJob?.cancel()
        _uiState.update { it.copy(activeBanner = banner) }
        bannerJob = viewModelScope.launch {
            delay(4500L)
            _uiState.update { it.copy(activeBanner = null) }
        }
    }

    fun simulateUserSignal(appId: String, opened: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.recordUserSignal(
                packageName = appId,
                openedDelta = if (opened) 1 else 0,
                dismissedDelta = if (!opened) 1 else 0,
            )
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        _uiState.update { it.copy(toast = null) }
    }

    fun showToast(text: String, actionLabel: String? = null, isUndoClearHeld: Boolean = false) {
        toastJob?.cancel()
        val msg = ToastMessage(
            id = System.currentTimeMillis(),
            text = text,
            actionLabel = actionLabel,
            isUndoClearHeld = isUndoClearHeld,
        )
        _uiState.update { it.copy(toast = msg) }
        toastJob = viewModelScope.launch {
            delay(if (isUndoClearHeld) 5500L else 2800L)
            _uiState.update { it.copy(toast = null) }
        }
    }

    fun formatFocusCountdown(seconds: Int): String {
        val m = seconds / 60
        val s = seconds % 60
        return "%02d:%02d".format(m, s)
    }

    private fun mapEntityToApp(
        entity: AppRuleEntity,
        recentEvents: List<NotificationEventEntity>,
        todayStart: Long,
        nowMs: Long,
    ): ManagedApp {
        val window = LimitWindow.entries.firstOrNull { it.name == entity.windowName } ?: LimitWindow.DAY
        val windowStart = repository.windowStartMillis(window, nowMs)
        val appEvents = recentEvents.filter { it.packageName == entity.packageName }
        val usedInWindow = appEvents.count { it.timestampMs >= windowStart && it.status == "ALLOWED" }
        val allowedToday = appEvents.count {
            it.timestampMs >= todayStart && (it.status == "ALLOWED" || it.status == "EXCEPTION")
        }
        val heldToday = appEvents.count {
            it.timestampMs >= todayStart && (it.status == "HELD" || it.status == "DISMISSED")
        }
        val daysElapsed = ((nowMs - entity.firstSeenMs) / (24L * 60L * 60L * 1000L)).toInt().coerceAtLeast(0)

        return ManagedApp(
            id = entity.packageName,
            name = entity.appName,
            category = AppCategory.entries.firstOrNull { it.name == entity.categoryName } ?: AppCategory.SOCIAL,
            iconKey = entity.iconKey,
            color = Color(entity.colorArgb),
            mode = AppMode.entries.firstOrNull { it.name == entity.modeName } ?: AppMode.MANUAL,
            limit = entity.limitCount,
            window = window,
            overflowAction = OverflowAction.entries.firstOrNull { it.name == entity.overflowActionName } ?: OverflowAction.HOLD,
            usedInWindow = usedInWindow,
            allowedToday = allowedToday,
            heldToday = heldToday,
            vipContacts = NotiCapRepository.splitCsv(entity.vipContactsCsv),
            priorityKeywords = NotiCapRepository.splitCsv(entity.priorityKeywordsCsv),
            quietSchedule = QuietSchedule(entity.quietEnabled, entity.quietStartHour, entity.quietEndHour),
            alwaysAllowAll = entity.alwaysAllowAll,
            tempPassUntilMs = entity.tempPassUntilMs,
            repeatBreakthroughEnabled = entity.repeatBreakthroughEnabled,
            signals = AutoSignals(
                opened = entity.openedCount,
                dismissed = entity.dismissedCount,
                ignored = entity.ignoredCount,
                peakHourLabel = entity.peakHourBucket,
                learningDaysElapsed = daysElapsed,
                suggestedLimit = entity.suggestedLimit,
                confidence = ConfidenceLevel.entries.firstOrNull { it.name == entity.confidenceName } ?: ConfidenceLevel.LOW,
                reason = entity.suggestionReason,
                suggestionState = SuggestionState.entries.firstOrNull { it.name == entity.suggestionStateName } ?: SuggestionState.PENDING,
            ),
        )
    }

    private fun computeSevenDayStats(events: List<NotificationEventEntity>, nowMs: Long): List<DailyStat> {
        val cal = Calendar.getInstance()
        return (6 downTo 0).map { daysAgo ->
            cal.timeInMillis = nowMs - daysAgo * 24L * 3_600_000L
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val start = cal.timeInMillis
            val end = start + 24L * 3_600_000L
            val dayEvents = events.filter { it.timestampMs in start until end }
            val allowed = dayEvents.count { it.status == "ALLOWED" || it.status == "EXCEPTION" }
            val held = dayEvents.count { it.status == "HELD" || it.status == "BUNDLE" || it.status == "DISMISSED" }
            val label = synchronized(dayFormatter) { dayFormatter.format(Date(start)) }
            DailyStat(dayLabel = label, allowed = allowed, held = held)
        }
    }

    private fun computeAppResourceMetrics(
        events: List<NotificationEventEntity>,
        apps: List<ManagedApp>,
    ): List<AppResourceMetric> {
        val appMap = apps.associateBy { it.id }
        return events
            .groupBy { it.packageName }
            .map { (pkg, list) ->
                val heldCount = list.count { it.status == "HELD" || it.status == "BUNDLE" || it.status == "DISMISSED" }
                val allowedCount = list.count { it.status == "ALLOWED" || it.status == "EXCEPTION" }
                val totalCount = heldCount + allowedCount
                val payloadBytes = list.sumOf { it.payloadBytes.toLong().coerceAtLeast(0L) }
                val bitmapBytes = list.sumOf { it.bitmapBytes.toLong().coerceAtLeast(0L) }
                val ramBytes = list.sumOf { ev ->
                    val raw = ev.estimatedRamBytes.toLong()
                    if (raw > 0L) raw else (48L * 1024L)
                }
                val wakeWeight = list.sumOf { it.wakeWeight.coerceAtLeast(1) }
                val heldWakeWeight = list
                    .filter { it.status == "HELD" || it.status == "BUNDLE" || it.status == "DISMISSED" }
                    .sumOf { it.wakeWeight.coerceAtLeast(1) }
                val netBytes = list.filter { it.uidNetDeltaBytes >= 0L }.sumOf { it.uidNetDeltaBytes }
                val hasSandboxed = list.any { it.uidNetDeltaBytes < 0L }

                // Honest status-bar wake/screen/shade battery estimate: ~0.014 mAh per unit wake weight
                val totalDrainMah = wakeWeight * 0.014f
                val savedMah = heldWakeWeight * 0.014f

                AppResourceMetric(
                    packageName = pkg,
                    appName = appMap[pkg]?.name ?: list.firstOrNull()?.appName ?: pkg,
                    totalToday = totalCount,
                    allowedToday = allowedCount,
                    heldToday = heldCount,
                    totalPayloadBytes = payloadBytes,
                    totalBitmapBytes = bitmapBytes,
                    totalEstimatedRamBytes = ramBytes,
                    totalWakeWeight = wakeWeight,
                    estimatedBatteryDrainMah = totalDrainMah,
                    estimatedBatterySavedMah = savedMah,
                    uidNetworkBytes = netBytes,
                    hasSandboxedNetwork = hasSandboxed,
                )
            }
            .sortedByDescending { it.totalToday }
    }

    private fun computeAnalyticsSummary(
        events: List<NotificationEventEntity>,
        apps: List<ManagedApp>,
        todayMetrics: List<AppResourceMetric>,
    ): AnalyticsSummary {
        val held = events.count { it.status == "HELD" || it.status == "BUNDLE" || it.status == "DISMISSED" }
        val allowed = events.count { it.status == "ALLOWED" }
        val exceptions = events.count { it.status == "EXCEPTION" }
        val total = (held + allowed + exceptions).coerceAtLeast(1)
        val quietRate = if (held + allowed + exceptions == 0) 0 else ((held * 100f) / total.toFloat()).toInt()
        val appMap = apps.associateBy { it.id }
        val topNoisy = events
            .groupBy { it.packageName }
            .map { (pkg, list) ->
                AppShareEntry(
                    packageName = pkg,
                    appName = appMap[pkg]?.name ?: list.firstOrNull()?.appName ?: pkg,
                    heldCount = list.count { it.status == "HELD" || it.status == "BUNDLE" || it.status == "DISMISSED" },
                    allowedCount = list.count { it.status == "ALLOWED" || it.status == "EXCEPTION" },
                )
            }
            .sortedByDescending { it.total }
            .take(5)

        val totalRamKb = todayMetrics.sumOf { it.totalEstimatedRamBytes }.toFloat() / 1024f
        val savedRamKb = todayMetrics.sumOf { metric ->
            if (metric.totalToday <= 0) 0.0 else (metric.totalRamKb * (metric.heldToday.toDouble() / metric.totalToday.toDouble()))
        }.toFloat()
        val savedBatteryMah = todayMetrics.sumOf { it.estimatedBatterySavedMah.toDouble() }.toFloat()
        val totalMeasuredNet = todayMetrics.sumOf { it.uidNetworkBytes.coerceAtLeast(0L) }

        return AnalyticsSummary(
            totalHeld7d = held,
            totalAllowed7d = allowed,
            totalExceptions7d = exceptions,
            quietRatePercent = quietRate,
            avgHeldPerDay = held / 7f,
            totalStatusBarRamKbToday = totalRamKb,
            savedStatusBarRamKbToday = savedRamKb,
            totalBatterySavedMahToday = savedBatteryMah,
            totalMeasuredNetBytesToday = totalMeasuredNet,
            topNoisyApps = topNoisy,
        )
    }

    private data class ComputedSnapshot(
        val prefs: StoredPreferences,
        val listenerConnected: Boolean,
        val apps: List<ManagedApp>,
        val held: List<HeldNotification>,
        val exactHeldToday: Int,
        val exactAllowedToday: Int,
        val exactHeldWeek: Int,
        val heldInboxCount: Int,
        val remainingFocus: Int,
        val entitlement: EntitlementSnapshot,
        val dailyStats: List<DailyStat>,
        val appResourceMetricsToday: List<AppResourceMetric>,
        val appResourceMetrics7d: List<AppResourceMetric>,
        val analyticsSummary: AnalyticsSummary,
        val engineStats: EnginePrecisionStats,
    )

    private data class Quint<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E,
    )
}
