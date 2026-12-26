package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveBanner
import com.example.data.AmbientEffect
import com.example.data.AppCategory
import com.example.data.AppMode
import com.example.data.AppsFilter
import com.example.data.AutoSignals
import com.example.data.BellHatCosmetic
import com.example.data.CapPreset
import com.example.data.CapPreviewSummary
import com.example.data.ChannelCap
import com.example.data.ConfidenceLevel
import com.example.data.DailyStat
import com.example.data.DemoNotifType
import com.example.data.HeldNotification
import com.example.data.HyperOsProfile
import com.example.data.KeepAliveChecklist
import com.example.data.LimitWindow
import com.example.data.MainTab
import com.example.data.ManagedApp
import com.example.data.MockSeedData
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
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.AppFontStyle
import com.example.ui.theme.ThemeMode
import com.example.util.AppLanguage
import com.example.util.CloudBackupHelper
import com.example.util.DailyQuote
import com.example.util.DeviceIntegration
import com.example.util.FestivalEventManager
import com.example.util.FestivalPreviewMode
import com.example.util.FocusAndStreakManager
import com.example.util.HealthCheckHelper
import com.example.util.HolidaySoundEngine
import com.example.util.NotificationSoundBucket
import com.example.util.QuotesManager
import com.example.util.SoundAction
import com.example.util.SoundBucketPack
import com.example.util.countryByCode
import com.example.widget.NotiCapWidgetProvider
import com.example.work.DigestScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class NotiCapViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = NotiCapRepository(appContext)

    private val _uiState = MutableStateFlow(NotiCapUiState())
    val uiState: StateFlow<NotiCapUiState> = _uiState.asStateFlow()

    private var focusJob: Job? = null
    private var bannerJob: Job? = null
    private var toastJob: Job? = null
    private var testSeq = 1

    private val timeFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val backupFormatter = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
    private val dayLabelFormatter = SimpleDateFormat("EEE", Locale.getDefault())

    init {
        DeviceIntegration.createNotificationChannels(appContext)
        DigestScheduler.ensureScheduled(appContext)
        refreshDevicePermissions()
        viewModelScope.launch(Dispatchers.IO) {
            // Keep database fast & lean across months of daily use
            val thirtyDaysAgo = System.currentTimeMillis() - 30L * 24L * 3_600_000L
            runCatching { repository.dao.pruneOldEvents(thirtyDaysAgo) }
            repository.syncInstalledApps()
        }
        observePersistedState()
        observeChannelCaps()
        refreshDailyQuote(showFeedback = false)
        refreshFestivalEvent(showFeedback = false)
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

    @Volatile private var cachedListenerPerm = false
    @Volatile private var cachedPostNotifPerm = false
    @Volatile private var cachedBatteryOk = false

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
                // Single O(N) pass instead of O(apps * events)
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
                val weeklyStats = computeWeeklyStats(recentEvents, now)
                val dismissedToday = recentEvents.count { it.timestampMs >= todayStart && it.status == "DISMISSED" }
                val exceptionsToday = recentEvents.count { it.timestampMs >= todayStart && it.status == "EXCEPTION" }
                val exactHeldToday = repository.dao.getHeldCountSinceOnce(todayStart)
                val exactAllowedToday = repository.dao.getAllowedCountSinceOnce(todayStart)
                val exactHeldWeek = repository.dao.getHeldCountSinceOnce(weekStart)
                val exactAllowedWeek = repository.dao.getAllowedCountSinceOnce(weekStart)
                val heldInboxCount = repository.dao.getHeldEventsOnce().size
                val remainingFocus = ((prefs.focusEndTimeMs - now) / 1000L).toInt().coerceAtLeast(0)
                val recurringFocusNow = FocusAndStreakManager.isRecurringFocusActive(prefs, now)
                val todayKey = FocusAndStreakManager.currentDateKey(now)
                val weekKey = FocusAndStreakManager.currentWeekKey(now)
                val focusToday = if (prefs.focusMinutesDateKey == todayKey) prefs.focusMinutesToday else 0
                val focusWeek = if (prefs.focusMinutesWeekKey == weekKey) prefs.focusMinutesWeek else 0
                val freezeReady = if (prefs.streakFreezeLastRefillWeek != weekKey) true else prefs.streakFreezeAvailable
                val backupLabel = if (prefs.lastBackupMs > 0L) {
                    synchronized(backupFormatter) { backupFormatter.format(Date(prefs.lastBackupMs)) } + " (local JSON)"
                } else {
                    "No backup yet"
                }
                val cal = Calendar.getInstance()
                ComputedSnapshot(
                    prefs = prefs,
                    listenerConnected = listenerConnected,
                    apps = mappedApps,
                    held = mappedHeld,
                    weekly = weeklyStats,
                    dismissedToday = dismissedToday,
                    exceptionsToday = exceptionsToday,
                    exactHeldToday = exactHeldToday,
                    exactAllowedToday = exactAllowedToday,
                    exactHeldWeek = exactHeldWeek,
                    exactAllowedWeek = exactAllowedWeek,
                    heldInboxCount = heldInboxCount,
                    remainingFocus = remainingFocus,
                    recurringFocusNow = recurringFocusNow,
                    focusMinutesToday = focusToday,
                    focusMinutesWeek = focusWeek,
                    streakFreezeAvailable = freezeReady,
                    backupLabel = backupLabel,
                    hour = cal.get(Calendar.HOUR_OF_DAY),
                    day = cal.get(Calendar.DAY_OF_MONTH),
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
                            simulatedHour = snap.hour,
                            simulatedDay = snap.day,
                            globalDefaultLimit = prefs.globalDefaultLimit,
                            globalDefaultWindow = prefs.globalDefaultWindow,
                            themeMode = prefs.themeMode,
                            accentPalette = prefs.accentPalette,
                            autoEventThemeEnabled = prefs.autoEventThemeEnabled,
                            festivalPreviewMode = prefs.festivalPreviewMode,
                            fontStyle = prefs.fontStyle,
                            appLanguage = prefs.appLanguage,
                            onlineFeaturesEnabled = prefs.onlineFeaturesEnabled,
                            dailyQuote = if (current.isReady) {
                                current.dailyQuote
                            } else if (prefs.lastQuoteText.isNotBlank()) {
                                DailyQuote(prefs.lastQuoteText, prefs.lastQuoteAuthor.ifBlank { "Daily Tip" }, isLive = false)
                            } else {
                                current.dailyQuote
                            },
                            hyperOsProfile = prefs.hyperOsProfile,
                            kofiSupportedAmount = prefs.kofiSupportedAmount,
                            holidaySoundEnabled = prefs.holidaySoundEnabled,
                            calmCoins = prefs.calmCoins,
                            unlockedCosmetics = NotiCapRepository.splitCsv(prefs.unlockedCosmeticsCsv).toSet(),
                            equippedHat = prefs.equippedHat,
                            equippedEffect = prefs.equippedEffect,
                            autoLearningEnabled = prefs.autoLearningEnabled,
                            learningPeriodDays = prefs.learningPeriodDays,
                            lastBackupLabel = snap.backupLabel,
                            countryCode = prefs.countryCode,
                            cloudBackupUserName = prefs.cloudBackupUserName,
                            cloudFolderUri = prefs.cloudFolderUri,
                            cloudLastSyncLabel = prefs.cloudLastSyncLabel,
                            apps = snap.apps,
                            heldNotifications = snap.held,
                            weeklyStats = snap.weekly,
                            checklist = KeepAliveChecklist(
                                notificationAccess = cachedListenerPerm,
                                postNotifications = cachedPostNotifPerm,
                                autostartEnabled = prefs.autostartDone,
                                batteryNoRestrictions = cachedBatteryOk || prefs.batteryDone,
                                lockedInRecents = prefs.lockedRecentsDone,
                                pauseUnusedOff = prefs.pauseUnusedDone,
                                floatingOffForLimited = prefs.floatingOffDone,
                            ),
                            dismissedCountToday = snap.dismissedToday,
                            allowedExceptionsToday = snap.exceptionsToday,
                            exactHeldToday = snap.exactHeldToday,
                            exactAllowedToday = snap.exactAllowedToday,
                            exactHeldWeek = snap.exactHeldWeek,
                            exactAllowedWeek = snap.exactAllowedWeek,
                            heldInboxCount = snap.heldInboxCount,
                            soundBucketPack = prefs.soundBucketPack,
                            playStartSound = prefs.playStartSound,
                            playHeldSound = prefs.playHeldSound,
                            dailyMilestoneTarget = prefs.dailyMilestoneTarget,
                            leaderboardNickname = prefs.leaderboardNickname,
                            leaderboardPublic = prefs.leaderboardPublic,
                            activePreset = prefs.activePreset,
                            showOptionalExtras = prefs.showOptionalExtras,
                            digestEnabled = prefs.digestEnabled,
                            digestTimesCsv = prefs.digestTimesCsv,
                            inboxLockEnabled = prefs.inboxLockEnabled,
                            inboxUnlockedInSession = if (prefs.inboxLockEnabled) current.inboxUnlockedInSession else false,
                            autoPurgeDays = prefs.autoPurgeDays,
                            repeatBreakthroughEnabled = prefs.repeatBreakthroughEnabled,
                            recurringFocusEnabled = prefs.recurringFocusEnabled,
                            recurringFocusActiveNow = snap.recurringFocusNow,
                            recurringFocusDaysCsv = prefs.recurringFocusDaysCsv,
                            recurringFocusStartMinutes = prefs.recurringFocusStartMinutes,
                            recurringFocusEndMinutes = prefs.recurringFocusEndMinutes,
                            calmModeEnabled = prefs.calmModeEnabled,
                            focusMinutesToday = snap.focusMinutesToday,
                            focusMinutesWeek = snap.focusMinutesWeek,
                            focusStreakDays = prefs.focusStreakDays,
                            streakFreezeAvailable = snap.streakFreezeAvailable,
                            isReady = true,
                        )
                    }

                    if (snap.remainingFocus > 0 && focusJob?.isActive != true) {
                        startFocusTicker(prefs.focusEndTimeMs)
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
            val connected = NotiCapListenerService.isConnected.value
            if (listenerPerm && !connected) {
                NotiCapListenerService.requestServiceRebind(appContext)
            }
            _uiState.update { state ->
                state.copy(
                    listenerPermissionGranted = listenerPerm,
                    postNotifPermissionGranted = postNotifPerm,
                    batteryUnrestricted = batteryOk,
                    serviceRunning = listenerPerm && connected,
                    checklist = state.checklist.copy(
                        notificationAccess = listenerPerm,
                        postNotifications = postNotifPerm,
                        batteryNoRestrictions = batteryOk || state.checklist.batteryNoRestrictions,
                    ),
                )
            }
        }
    }

    fun resyncInstalledApps() {
        viewModelScope.launch {
            repository.syncInstalledApps()
            showToast("Synced installed apps from device")
        }
    }

    // --- Navigation & Onboarding ---

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(currentTab = tab, selectedAppId = null) }
        val s = _uiState.value
        if (!s.calmModeEnabled) {
            HolidaySoundEngine.play(appContext, s.holidaySoundEnabled, HolidaySoundEngine.Chime.TAB_SOFT)
        }
    }

    fun setArcadeOpen(open: Boolean) {
        _uiState.update { it.copy(isArcadeOpen = open) }
    }

    fun toggleHolidaySound(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.update { it.setHolidaySound(enabled) } }
        if (enabled && !_uiState.value.calmModeEnabled) {
            HolidaySoundEngine.play(appContext, true, HolidaySoundEngine.Chime.COSMETIC_EQUIP)
        }
        showToast(if (enabled) "Holiday chimes enabled" else "Holiday chimes muted")
    }

    fun earnCalmCoins(amount: Int) {
        if (amount <= 0) return
        viewModelScope.launch {
            val prefs = repository.preferences.getOnce()
            repository.preferences.update { it.setCalmCoins(prefs.calmCoins + amount) }
        }
    }

    fun playCoinChime() {
        val s = _uiState.value
        if (!s.calmModeEnabled) {
            HolidaySoundEngine.play(appContext, s.holidaySoundEnabled, HolidaySoundEngine.Chime.GAME_COIN)
        }
    }

    fun playWinChime() {
        val s = _uiState.value
        if (!s.calmModeEnabled) {
            HolidaySoundEngine.play(appContext, s.holidaySoundEnabled, HolidaySoundEngine.Chime.GAME_WIN)
        }
    }

    fun playIntroMelody() {
        val state = _uiState.value
        if (state.calmModeEnabled) return
        val chime = if (state.effectiveFestivalTheme.useFestiveIcon) {
            HolidaySoundEngine.Chime.INTRO_MELODY
        } else {
            HolidaySoundEngine.Chime.TAB_SOFT
        }
        HolidaySoundEngine.play(appContext, state.holidaySoundEnabled, chime)
    }

    fun playSongPreview() {
        HolidaySoundEngine.play(appContext, enabled = true, chime = HolidaySoundEngine.Chime.INTRO_MELODY)
        showToast("Playing Holiday music-box melody")
    }

    fun unlockOrEquipHat(hat: BellHatCosmetic) {
        viewModelScope.launch {
            val prefs = repository.preferences.getOnce()
            val unlocked = NotiCapRepository.splitCsv(prefs.unlockedCosmeticsCsv).toMutableSet()
            if (hat.name in unlocked || hat.cost == 0) {
                repository.preferences.update { it.setEquippedHat(hat) }
                HolidaySoundEngine.play(appContext, prefs.holidaySoundEnabled, HolidaySoundEngine.Chime.COSMETIC_EQUIP)
                showToast("Equipped ${hat.label}")
            } else if (prefs.calmCoins >= hat.cost) {
                unlocked.add(hat.name)
                repository.preferences.update {
                    it.setCalmCoins(prefs.calmCoins - hat.cost)
                    it.setUnlockedCosmeticsCsv(NotiCapRepository.joinCsv(unlocked.toList()))
                    it.setEquippedHat(hat)
                }
                HolidaySoundEngine.play(appContext, prefs.holidaySoundEnabled, HolidaySoundEngine.Chime.GAME_WIN)
                showToast("Unlocked ${hat.label}!")
            } else {
                showToast("Need ${hat.cost - prefs.calmCoins} more Calm Coins — play a quick mini-game!")
            }
        }
    }

    fun unlockOrEquipEffect(effect: AmbientEffect) {
        viewModelScope.launch {
            val prefs = repository.preferences.getOnce()
            val unlocked = NotiCapRepository.splitCsv(prefs.unlockedCosmeticsCsv).toMutableSet()
            if (effect.name in unlocked || effect.cost == 0) {
                repository.preferences.update { it.setEquippedEffect(effect) }
                HolidaySoundEngine.play(appContext, prefs.holidaySoundEnabled, HolidaySoundEngine.Chime.COSMETIC_EQUIP)
                showToast("Effect: ${effect.label}")
            } else if (prefs.calmCoins >= effect.cost) {
                unlocked.add(effect.name)
                repository.preferences.update {
                    it.setCalmCoins(prefs.calmCoins - effect.cost)
                    it.setUnlockedCosmeticsCsv(NotiCapRepository.joinCsv(unlocked.toList()))
                    it.setEquippedEffect(effect)
                }
                HolidaySoundEngine.play(appContext, prefs.holidaySoundEnabled, HolidaySoundEngine.Chime.GAME_WIN)
                showToast("Unlocked ${effect.label}!")
            } else {
                showToast("Need ${effect.cost - prefs.calmCoins} more Calm Coins!")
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
        val clamped = step.coerceIn(0, 4)
        viewModelScope.launch {
            repository.preferences.update { it.setOnboardingStep(clamped) }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repository.preferences.update { it.setOnboardingDone(true) }
            showToast("NotiCap is ready — protecting this device locally")
        }
    }

    fun replayOnboarding() {
        viewModelScope.launch {
            repository.preferences.update {
                it.setOnboardingDone(false)
                it.setOnboardingStep(0)
            }
        }
    }

    fun toggleChecklistItem(action: String) {
        viewModelScope.launch {
            when (action) {
                "notificationAccess" -> {
                    DeviceIntegration.openNotificationListenerSettings(appContext)
                    showToast("Enable NotiCap under Notification access")
                }
                "postNotifications" -> {
                    DeviceIntegration.openAppNotificationSettings(appContext)
                }
                "autostart" -> {
                    val cur = repository.preferences.getOnce().autostartDone
                    repository.preferences.update { it.setAutostartDone(!cur) }
                    if (!cur) DeviceIntegration.openHyperOsAutostart(appContext)
                }
                "battery" -> {
                    val cur = repository.preferences.getOnce().batteryDone
                    repository.preferences.update { it.setBatteryDone(!cur) }
                    if (!cur) DeviceIntegration.openBatteryOptimizationSettings(appContext)
                }
                "lockRecents" -> {
                    val cur = repository.preferences.getOnce().lockedRecentsDone
                    repository.preferences.update { it.setLockedRecentsDone(!cur) }
                }
                "pauseUnused" -> {
                    val cur = repository.preferences.getOnce().pauseUnusedDone
                    repository.preferences.update { it.setPauseUnusedDone(!cur) }
                    if (!cur) DeviceIntegration.openAppDetailsSettings(appContext)
                }
                "floatingOff" -> {
                    repository.preferences.update { it.setFloatingOffDone(true) }
                    DeviceIntegration.openAppNotificationSettings(appContext)
                }
            }
        }
    }

    fun onPostNotificationPermissionResult(granted: Boolean) {
        refreshDevicePermissions()
        showToast(
            if (granted) "Notification permission granted"
            else "Denied — quiet digests won't post until allowed",
        )
    }

    fun setHyperOsProfile(profile: HyperOsProfile) {
        viewModelScope.launch {
            repository.preferences.update { it.setHyperOsProfile(profile) }
            showToast(
                if (profile == HyperOsProfile.BUDGET_GLOBAL) {
                    "Budget / Global HyperOS checklist active"
                } else {
                    "Standard HyperOS checklist active"
                },
            )
        }
    }

    fun supportOnKofi(amountDollars: Int) {
        showToast("Tips are coming soon.")
    }

    // --- Home Controls ---

    fun toggleMaster(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.update { it.setMasterEnabled(enabled) }
            NotiCapWidgetProvider.requestUpdate(appContext)
        }
        if (enabled && _uiState.value.playStartSound && !_uiState.value.calmModeEnabled) {
            NotificationSoundBucket.play(
                context = appContext,
                enabled = _uiState.value.holidaySoundEnabled,
                pack = _uiState.value.soundBucketPack,
                action = SoundAction.SERVICE_STARTED,
            )
        }
        showToast(if (enabled) "NotiCap protection enabled" else "NotiCap paused — all alerts allowed")
    }

    // --- Notification Sound Bucket ---

    fun setSoundBucketPack(pack: SoundBucketPack) {
        viewModelScope.launch {
            repository.preferences.update { it.setSoundBucketPack(pack) }
        }
        NotificationSoundBucket.play(
            context = appContext,
            enabled = true,
            pack = pack,
            action = SoundAction.SERVICE_STARTED,
            respectRinger = false,
        )
        showToast("Sound bucket: ${pack.label}")
    }

    fun setPlayStartSound(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.update { it.setPlayStartSound(enabled) }
        }
    }

    fun setPlayHeldSound(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.update { it.setPlayHeldSound(enabled) }
        }
    }

    fun setDailyMilestoneTarget(target: Int) {
        viewModelScope.launch {
            repository.preferences.update { it.setDailyMilestoneTarget(target) }
        }
        showToast("Daily milestone reminder set to every $target held alerts")
    }

    fun previewSoundBucketAction(action: SoundAction) {
        NotificationSoundBucket.play(
            context = appContext,
            enabled = true,
            pack = _uiState.value.soundBucketPack,
            action = action,
            respectRinger = false,
        )
    }

    fun openOemBatterySaver() {
        DeviceIntegration.openOemBatterySaver(appContext)
    }

    // --- Live Competition Leaderboard ---

    fun setLeaderboardOpen(open: Boolean) {
        _uiState.update { it.copy(isLeaderboardOpen = open) }
    }

    fun setLeaderboardNickname(name: String) {
        val cleaned = name.take(30)
        _uiState.update { it.copy(leaderboardNickname = cleaned) }
        viewModelScope.launch {
            repository.preferences.update { it.setLeaderboardNickname(cleaned) }
        }
    }

    fun setLeaderboardPublic(isPublic: Boolean) {
        _uiState.update { it.copy(leaderboardPublic = isPublic) }
        viewModelScope.launch {
            repository.preferences.update { it.setLeaderboardPublic(isPublic) }
        }
    }

    fun onLeaderboardScoreSynced(message: String) {
        NotificationSoundBucket.play(
            context = appContext,
            enabled = _uiState.value.holidaySoundEnabled,
            pack = _uiState.value.soundBucketPack,
            action = SoundAction.LEADERBOARD_WIN,
        )
        showToast(message)
    }

    private var restartJob: Job? = null

    fun fixServiceHealth() {
        if (!DeviceIntegration.isNotificationListenerEnabled(appContext)) {
            DeviceIntegration.openNotificationListenerSettings(appContext)
            showToast("Grant Notification Access to start protection")
            return
        }
        if (restartJob?.isActive == true) {
            showToast("Restarting listener — please wait…")
            return
        }
        showToast("Restarting NotiCap listener…")
        restartJob = viewModelScope.launch {
            withContext(Dispatchers.IO) {
                NotiCapListenerService.forceRestartListener(appContext)
            }
            var connected = NotiCapListenerService.isConnected.value
            var checks = 0
            while (!connected && checks < 9) {
                delay(200L)
                connected = NotiCapListenerService.isConnected.value
                checks++
            }
            refreshDevicePermissions()
            if (connected) {
                showToast("Listener reconnected — protection active")
            } else {
                DeviceIntegration.openNotificationListenerSettings(appContext)
                showToast("Toggle NotiCap Off & On in Notification Access to rebind")
            }
        }
    }

    fun openNotificationAccessSettings() {
        DeviceIntegration.openNotificationListenerSettings(appContext)
        showToast("Toggle NotiCap Off & On if Android stopped the listener")
    }

    fun runLiveHealthCheck() {
        if (_uiState.value.isTestingListener) return
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingListener = true) }
            val report = withContext(Dispatchers.IO) {
                HealthCheckHelper.runLiveCheck(appContext)
            }
            _uiState.update {
                it.copy(
                    isTestingListener = false,
                    healthCheckReport = report,
                    listenerPermissionGranted = DeviceIntegration.isNotificationListenerEnabled(appContext),
                    postNotifPermissionGranted = DeviceIntegration.isPostNotificationsGranted(appContext),
                    batteryUnrestricted = report.batteryUnrestricted,
                    serviceRunning = report.listenerConnected,
                )
            }
            showToast(
                when (report.probeSucceeded) {
                    true -> "Live check OK (${report.probeLatencyMs ?: 0}ms)"
                    else -> "Health check finished — see status banner"
                },
            )
        }
    }

    fun startFocus(minutes: Int) {
        val endMs = System.currentTimeMillis() + minutes * 60_000L
        viewModelScope.launch {
            repository.preferences.update { it.setFocus(endMs, minutes) }
            NotiCapWidgetProvider.requestUpdate(appContext)
        }
        startFocusTicker(endMs)
        if (!_uiState.value.calmModeEnabled) {
            HolidaySoundEngine.play(appContext, _uiState.value.holidaySoundEnabled, HolidaySoundEngine.Chime.FOCUS_JINGLE)
        }
        showToast("Focus active for $minutes min — exceptions still ring")
    }

    private fun startFocusTicker(endMs: Long) {
        focusJob?.cancel()
        focusJob = viewModelScope.launch {
            while (true) {
                val rem = ((endMs - System.currentTimeMillis()) / 1000L).toInt()
                if (rem <= 0) {
                    val completedMin = _uiState.value.focusDurationMinutes.coerceAtLeast(1)
                    FocusAndStreakManager.recordCompletedFocusMinutes(repository.preferences, completedMin)
                    repository.preferences.update { it.setFocus(0L, 0) }
                    _uiState.update { it.copy(focusSecondsRemaining = 0, focusDurationMinutes = 0) }
                    NotiCapWidgetProvider.requestUpdate(appContext)
                    showToast("Focus session completed (+$completedMin min toward your calm streak)")
                    break
                }
                _uiState.update { it.copy(focusSecondsRemaining = rem) }
                delay(1000L)
            }
        }
    }

    fun stopFocus() {
        val totalMin = _uiState.value.focusDurationMinutes
        val remSec = _uiState.value.focusSecondsRemaining
        val elapsedMin = if (totalMin > 0 && remSec > 0) {
            ((totalMin * 60 - remSec) / 60).coerceAtLeast(0)
        } else 0
        focusJob?.cancel()
        viewModelScope.launch {
            if (elapsedMin >= 1) {
                FocusAndStreakManager.recordCompletedFocusMinutes(repository.preferences, elapsedMin)
            }
            repository.preferences.update { it.setFocus(0L, 0) }
            NotiCapWidgetProvider.requestUpdate(appContext)
        }
        showToast(
            if (elapsedMin >= 1) "Focus ended (+$elapsedMin min logged to your streak)"
            else "Focus session ended",
        )
    }

    fun extendFocus(extraMinutes: Int = 15) {
        val currentSec = _uiState.value.focusSecondsRemaining
        if (currentSec <= 0) {
            startFocus(extraMinutes)
            return
        }
        val newEndMs = System.currentTimeMillis() + (currentSec + extraMinutes * 60) * 1000L
        val newTotalMins = (_uiState.value.focusDurationMinutes + extraMinutes).coerceAtLeast(extraMinutes)
        viewModelScope.launch {
            repository.preferences.update { it.setFocus(newEndMs, newTotalMins) }
            NotiCapWidgetProvider.requestUpdate(appContext)
        }
        startFocusTicker(newEndMs)
        showToast("Extended focus by +${extraMinutes}m")
    }

    // --- Apps List, Search & Bulk Editing ---

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setAppsFilter(filter: AppsFilter) {
        _uiState.update { it.copy(appsFilter = filter) }
    }

    fun toggleBulkSelect(appId: String) {
        _uiState.update { state ->
            val current = state.selectedAppIdsForBulk.toMutableSet()
            if (!current.add(appId)) current.remove(appId)
            state.copy(selectedAppIdsForBulk = current)
        }
    }

    fun clearBulkSelection() {
        _uiState.update { it.copy(selectedAppIdsForBulk = emptySet()) }
    }

    fun applyBulkRule(mode: AppMode, limit: Int, window: LimitWindow) {
        val ids = _uiState.value.selectedAppIdsForBulk
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val all = repository.dao.getAllRulesOnce()
            val updated = all.filter { it.packageName in ids }.map {
                it.copy(
                    modeName = mode.name,
                    limitCount = limit.coerceIn(0, 100),
                    windowName = window.name,
                    updatedAtMs = System.currentTimeMillis(),
                )
            }
            if (updated.isNotEmpty()) repository.dao.upsertRules(updated)
            _uiState.update { it.copy(selectedAppIdsForBulk = emptySet()) }
            val desc = when (mode) {
                AppMode.UNLIMITED -> "Unlimited"
                AppMode.AUTO -> "Auto"
                AppMode.FIRST_THEN_HOLD -> "1st Only / ${window.shortLabel}"
                AppMode.MANUAL -> "$limit / ${window.shortLabel}"
            }
            showToast("Updated ${ids.size} apps to $desc")
        }
    }

    // --- App Detail Editing (persisted to Room) ---

    fun updateAppMode(appId: String, mode: AppMode) = mutateRule(appId) { it.copy(modeName = mode.name) }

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
            val list = NotiCapRepository.splitCsv(rule.vipContactsCsv)
            rule.copy(vipContactsCsv = NotiCapRepository.joinCsv(list + trimmed))
        }
        showToast("Added $trimmed to VIP contacts")
    }

    fun removeVipContact(appId: String, name: String) = mutateRule(appId) { rule ->
        val list = NotiCapRepository.splitCsv(rule.vipContactsCsv).filterNot { it == name }
        rule.copy(vipContactsCsv = NotiCapRepository.joinCsv(list))
    }

    fun addPriorityKeyword(appId: String, keyword: String) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return
        mutateRule(appId) { rule ->
            val list = NotiCapRepository.splitCsv(rule.priorityKeywordsCsv)
            rule.copy(priorityKeywordsCsv = NotiCapRepository.joinCsv(list + trimmed))
        }
    }

    fun removePriorityKeyword(appId: String, keyword: String) = mutateRule(appId) { rule ->
        val list = NotiCapRepository.splitCsv(rule.priorityKeywordsCsv).filterNot { it == keyword }
        rule.copy(priorityKeywordsCsv = NotiCapRepository.joinCsv(list))
    }

    fun toggleQuietSchedule(appId: String, enabled: Boolean) =
        mutateRule(appId) { it.copy(quietEnabled = enabled) }

    fun updateQuietScheduleHours(appId: String, startHour: Int, endHour: Int) = mutateRule(appId) {
        it.copy(
            quietStartHour = startHour.coerceIn(0, 23),
            quietEndHour = endHour.coerceIn(0, 23),
        )
    }

    fun grantTemporaryPass(packageName: String, untilMs: Long) {
        viewModelScope.launch {
            repository.grantTemporaryPass(packageName, untilMs)
            val appName = repository.dao.getRule(packageName)?.appName ?: "App"
            showToast(
                if (untilMs > System.currentTimeMillis()) {
                    "Temporary Pass active for $appName"
                } else {
                    "Temporary Pass ended for $appName"
                },
            )
        }
    }

    fun upsertChannelCap(
        packageName: String,
        channelName: String,
        limitCount: Int,
        window: LimitWindow,
        mode: AppMode,
    ) {
        val clean = channelName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.upsertChannelCap(
                packageName = packageName,
                channelName = clean,
                limitCount = limitCount,
                window = window,
                mode = mode,
            )
            showToast("Saved chat cap for '$clean'")
        }
    }

    fun deleteChannelCap(id: Long) {
        viewModelScope.launch {
            repository.deleteChannelCap(id)
            showToast("Removed chat cap")
        }
    }

    fun toggleAppRepeatBreakthrough(appId: String, enabled: Boolean) =
        mutateRule(appId) { it.copy(repeatBreakthroughEnabled = enabled) }

    suspend fun computeCapPreview(
        packageName: String,
        mode: AppMode,
        limit: Int,
        window: LimitWindow,
    ): CapPreviewSummary = repository.computeCapPreview(packageName, mode, limit, window)

    suspend fun getRecentSendersForApp(packageName: String): List<String> = withContext(Dispatchers.IO) {
        val weekAgo = System.currentTimeMillis() - 7L * 24L * 3_600_000L
        repository.dao.getEventsForAppSince(packageName, weekAgo)
            .asReversed()
            .flatMap { listOf(it.channelTag, it.sender) }
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.equals("Notification", ignoreCase = true) }
            .distinct()
            .take(8)
    }

    fun acceptAutoSuggestion(appId: String) {
        viewModelScope.launch {
            val rule = repository.dao.getRule(appId) ?: return@launch
            repository.dao.updateRule(
                rule.copy(
                    modeName = AppMode.AUTO.name,
                    limitCount = rule.suggestedLimit.coerceIn(1, 20),
                    windowName = LimitWindow.DAY.name,
                    suggestionStateName = SuggestionState.ACCEPTED.name,
                ),
            )
            showToast("${rule.appName} updated to ${rule.suggestedLimit} / day")
        }
    }

    fun rejectAutoSuggestion(appId: String) {
        mutateRule(appId) { it.copy(suggestionStateName = SuggestionState.REJECTED.name) }
        showToast("Suggestion dismissed")
    }

    fun acceptAllSuggestions() {
        val pending = _uiState.value.apps.filter {
            it.mode == AppMode.AUTO && it.signals.suggestionState == SuggestionState.PENDING
        }
        if (pending.isEmpty()) return
        viewModelScope.launch {
            val rules = repository.dao.getAllRulesOnce()
            val pendingIds = pending.map { it.id }.toSet()
            val updated = rules.filter { it.packageName in pendingIds }.map {
                it.copy(
                    modeName = AppMode.AUTO.name,
                    limitCount = it.suggestedLimit.coerceIn(1, 20),
                    windowName = LimitWindow.DAY.name,
                    suggestionStateName = SuggestionState.ACCEPTED.name,
                    updatedAtMs = System.currentTimeMillis(),
                )
            }
            if (updated.isNotEmpty()) repository.dao.upsertRules(updated)
            showToast("Accepted ${updated.size} Auto suggestions")
        }
    }

    fun rejectAllSuggestions() {
        val pending = _uiState.value.apps.filter {
            it.mode == AppMode.AUTO && it.signals.suggestionState == SuggestionState.PENDING
        }
        if (pending.isEmpty()) return
        viewModelScope.launch {
            val rules = repository.dao.getAllRulesOnce()
            val pendingIds = pending.map { it.id }.toSet()
            val updated = rules.filter { it.packageName in pendingIds }.map {
                it.copy(suggestionStateName = SuggestionState.REJECTED.name)
            }
            if (updated.isNotEmpty()) repository.dao.upsertRules(updated)
            showToast("Dismissed ${updated.size} suggestions")
        }
    }

    fun resetAppLearning(appId: String) {
        viewModelScope.launch {
            val prefs = repository.preferences.getOnce()
            val rule = repository.dao.getRule(appId) ?: return@launch
            repository.dao.updateRule(
                rule.copy(
                    openedCount = 0,
                    dismissedCount = 0,
                    ignoredCount = 0,
                    firstSeenMs = System.currentTimeMillis(),
                    suggestedLimit = prefs.globalDefaultLimit,
                    confidenceName = ConfidenceLevel.LOW.name,
                    suggestionReason = "Learning reset — gathering fresh signals",
                    suggestionStateName = SuggestionState.PENDING.name,
                ),
            )
            showToast("Learning data reset for ${rule.appName}")
        }
    }

    fun resetAllLearnedData() {
        viewModelScope.launch {
            val prefs = repository.preferences.getOnce()
            val now = System.currentTimeMillis()
            val all = repository.dao.getAllRulesOnce().map {
                it.copy(
                    openedCount = 0,
                    dismissedCount = 0,
                    ignoredCount = 0,
                    firstSeenMs = now,
                    suggestedLimit = prefs.globalDefaultLimit,
                    confidenceName = ConfidenceLevel.LOW.name,
                    suggestionReason = "Learning reset — day 0 of ${prefs.learningPeriodDays}",
                    suggestionStateName = SuggestionState.PENDING.name,
                )
            }
            if (all.isNotEmpty()) repository.dao.upsertRules(all)
            showToast("All learned behavior data deleted")
        }
    }

    private fun mutateRule(appId: String, transform: (AppRuleEntity) -> AppRuleEntity) {
        viewModelScope.launch {
            val existing = repository.dao.getRule(appId) ?: return@launch
            repository.dao.updateRule(transform(existing).copy(updatedAtMs = System.currentTimeMillis()))
        }
    }

    // --- Held Inbox (real Room + real PendingIntent launch) ---

    fun openHeldNotification(
        id: String,
        preferExactIntent: Boolean = true,
        removeFromHeld: Boolean = true,
        launcherContext: Context? = null,
        allowAppFallback: Boolean = true,
    ) {
        val item = _uiState.value.heldNotifications.find { it.id == id } ?: return
        val appName = _uiState.value.apps.find { it.id == item.appId }?.name ?: item.appId
        val numericId = id.toLongOrNull()
        val launchCtx = launcherContext ?: appContext

        // Try exact original PendingIntent (eventId -> sbnKey -> package+sender thread), with foreground Activity privilege
        val cached = if (preferExactIntent) {
            NotiCapListenerService.getCachedIntent(
                eventId = numericId,
                sbnKey = item.sbnKey,
                packageName = item.appId,
                sender = item.sender,
            )
        } else null

        val launchedExact = if (cached != null) {
            DeviceIntegration.launchPendingIntent(launchCtx, cached)
        } else false

        if (launchedExact) {
            if (removeFromHeld) {
                NotiCapListenerService.removeCachedIntent(numericId, item.sbnKey, item.appId, item.sender)
                if (numericId != null) {
                    viewModelScope.launch {
                        repository.dao.removeFromHeldInbox(numericId)
                        repository.recordUserSignal(item.appId, openedDelta = 1)
                    }
                }
            }
            showToast("Opened notification in $appName")
            return
        }

        if (!allowAppFallback) {
            showToast("Notification link expired — full alert kept in Held")
            return
        }

        val launched = DeviceIntegration.launchApp(launchCtx, item.appId)
        if (!launched) {
            showToast("Couldn't open $appName — app may not be installed")
            return
        }

        if (removeFromHeld && !preferExactIntent) {
            NotiCapListenerService.removeCachedIntent(numericId, item.sbnKey, item.appId, item.sender)
            if (numericId != null) {
                viewModelScope.launch {
                    repository.dao.removeFromHeldInbox(numericId)
                    repository.recordUserSignal(item.appId, openedDelta = 1)
                }
            }
            showToast("Opened $appName")
        } else if (preferExactIntent) {
            showToast("Alert link expired — opened $appName (kept in Held)")
        } else {
            showToast("Opened $appName")
        }
    }

    fun openHeldNotificationUrl(url: String) {
        if (!DeviceIntegration.openUrl(appContext, url)) {
            showToast("Couldn't open link in browser")
        }
    }

    fun notifyCopiedNotificationText() {
        showToast("Notification text copied")
    }

    fun openOriginatingAppSettings(packageName: String, appName: String) {
        if (!DeviceIntegration.openAppDetailsSettings(appContext, packageName)) {
            showToast("Couldn't open app info for $appName")
        }
    }

    fun deleteHeldNotification(id: String) {
        val item = _uiState.value.heldNotifications.find { it.id == id } ?: return
        val numericId = id.toLongOrNull() ?: return
        NotiCapListenerService.removeCachedIntent(numericId, item.sbnKey, item.appId, item.sender)

        viewModelScope.launch {
            repository.dao.removeFromHeldInbox(numericId)
            repository.recordUserSignal(item.appId, dismissedDelta = 1)
        }
        showToast("Deleted alert from ${item.sender}")
    }

    fun alwaysAllowSender(id: String) {
        val item = _uiState.value.heldNotifications.find { it.id == id } ?: return
        val numericId = id.toLongOrNull() ?: return
        viewModelScope.launch {
            val rule = repository.dao.getRule(item.appId)
            if (rule != null) {
                val vips = NotiCapRepository.splitCsv(rule.vipContactsCsv)
                repository.dao.updateRule(
                    rule.copy(vipContactsCsv = NotiCapRepository.joinCsv(vips + item.sender)),
                )
            }
            repository.dao.removeFromHeldInbox(numericId)
        }
        showToast("${item.sender} added to VIP contacts — always allowed")
    }

    fun allowHeldOnce(id: String, launcherContext: Context? = null) {
        val item = _uiState.value.heldNotifications.find { it.id == id } ?: return
        val numericId = id.toLongOrNull() ?: return
        viewModelScope.launch {
            repository.dao.markHeldAllowedOnce(numericId, "Allowed once from audit")
            repository.recordUserSignal(item.appId, openedDelta = 1)
            NotiCapWidgetProvider.requestUpdate(appContext)
        }
        val launchCtx = launcherContext ?: appContext
        val cached = NotiCapListenerService.getCachedIntent(numericId, item.sbnKey, item.appId, item.sender)
        if (cached != null) {
            DeviceIntegration.launchPendingIntent(launchCtx, cached)
            NotiCapListenerService.removeCachedIntent(numericId, item.sbnKey, item.appId, item.sender)
        }
        showToast("Allowed once from ${item.sender}")
    }

    fun resumeAppFor30Min(packageName: String) {
        val untilMs = System.currentTimeMillis() + 30L * 60_000L
        grantTemporaryPass(packageName, untilMs)
    }

    fun raiseAppCapPlusOne(packageName: String) {
        viewModelScope.launch {
            val rule = repository.dao.getRule(packageName) ?: return@launch
            val nextLimit = (rule.limitCount + 1).coerceIn(1, 100)
            val nextMode = if (rule.modeName == AppMode.FIRST_THEN_HOLD.name) {
                AppMode.MANUAL.name
            } else {
                rule.modeName
            }
            repository.dao.updateRule(
                rule.copy(
                    modeName = nextMode,
                    limitCount = nextLimit,
                    updatedAtMs = System.currentTimeMillis(),
                ),
            )
            showToast("${rule.appName} cap raised to $nextLimit")
        }
    }

    fun toggleHeldPin(id: String) {
        val item = _uiState.value.heldNotifications.find { it.id == id } ?: return
        val numericId = id.toLongOrNull() ?: return
        val nextPinned = !item.isPinned
        viewModelScope.launch {
            repository.dao.setHeldPinned(numericId, nextPinned)
        }
        showToast(if (nextPinned) "Pinned to top of Held Inbox" else "Unpinned")
    }

    fun snoozeHeldOneHour(id: String) {
        val item = _uiState.value.heldNotifications.find { it.id == id } ?: return
        val numericId = id.toLongOrNull() ?: return
        val untilMs = System.currentTimeMillis() + 60L * 60_000L
        viewModelScope.launch {
            repository.dao.setHeldSnoozedUntil(numericId, untilMs)
            DigestScheduler.scheduleSnoozeReminder(appContext, numericId, 60L * 60_000L)
        }
        showToast("Snoozed ${item.sender} for 1 hour")
    }

    fun toggleHeldRead(id: String) {
        val item = _uiState.value.heldNotifications.find { it.id == id } ?: return
        val numericId = id.toLongOrNull() ?: return
        val nextRead = !item.isRead
        viewModelScope.launch {
            repository.dao.setHeldRead(numericId, nextRead)
        }
    }

    fun markAllHeldRead() {
        viewModelScope.launch {
            repository.dao.markAllHeldRead()
        }
        showToast("Marked all held items read")
    }

    fun unlockInboxInSession() {
        _uiState.update { it.copy(inboxUnlockedInSession = true) }
    }

    fun lockInboxOnBackground() {
        if (_uiState.value.inboxLockEnabled && _uiState.value.inboxUnlockedInSession) {
            _uiState.update { it.copy(inboxUnlockedInSession = false) }
        }
    }

    fun clearAllHeld() {
        val ids = _uiState.value.heldNotifications.mapNotNull { it.id.toLongOrNull() }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.dao.clearHeldInbox()
            NotiCapWidgetProvider.requestUpdate(appContext)
        }
        _uiState.update { it.copy(recentlyClearedHeldIds = ids) }
        showToast(
            text = "Cleared ${ids.size} held notifications",
            actionLabel = "Undo",
            isUndoClearHeld = true,
        )
    }

    fun clearHeldForApp(appId: String, appName: String) {
        val ids = _uiState.value.heldNotifications
            .filter { it.appId == appId }
            .mapNotNull { it.id.toLongOrNull() }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.dao.clearHeldInboxForApp(appId)
            NotiCapWidgetProvider.requestUpdate(appContext)
        }
        _uiState.update { it.copy(recentlyClearedHeldIds = ids) }
        showToast(
            text = "Cleared ${ids.size} from $appName",
            actionLabel = "Undo",
            isUndoClearHeld = true,
        )
    }

    fun pruneOldHistoryNow() {
        viewModelScope.launch(Dispatchers.IO) {
            val cutoff = System.currentTimeMillis() - 30L * 24L * 3_600_000L
            runCatching { repository.dao.pruneOldEvents(cutoff) }
        }
        showToast("Cleaned up old event history (30+ days)")
    }

    fun undoClearHeld() {
        val ids = _uiState.value.recentlyClearedHeldIds
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.dao.restoreToHeldInbox(ids)
            NotiCapWidgetProvider.requestUpdate(appContext)
        }
        _uiState.update { it.copy(recentlyClearedHeldIds = emptyList(), toast = null) }
        showToast("Restored ${ids.size} notifications")
    }

    // --- Settings ---

    fun updateGlobalDefault(limit: Int, window: LimitWindow) {
        viewModelScope.launch {
            repository.preferences.update { it.setGlobalDefault(limit.coerceIn(0, 100), window) }
        }
    }

    fun applyGlobalDefaultToManualApps() {
        viewModelScope.launch {
            val prefs = repository.preferences.getOnce()
            val updated = repository.dao.getAllRulesOnce()
                .filter { it.modeName == AppMode.MANUAL.name }
                .map {
                    it.copy(
                        limitCount = prefs.globalDefaultLimit,
                        windowName = prefs.globalDefaultWindow.name,
                    )
                }
            if (updated.isNotEmpty()) repository.dao.upsertRules(updated)
            showToast("Applied ${prefs.globalDefaultLimit} / ${prefs.globalDefaultWindow.shortLabel} to Manual apps")
        }
    }

    fun applyCapPreset(preset: CapPreset) {
        viewModelScope.launch {
            val count = repository.applyCapPreset(preset)
            _uiState.update { it.copy(activePreset = preset) }
            showToast("${preset.label} preset applied across $count apps (Banking & 2FA stay Unlimited)")
        }
    }

    fun setShowOptionalExtras(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.update { it.setShowOptionalExtras(enabled) }
            _uiState.update {
                it.copy(
                    showOptionalExtras = enabled,
                    isArcadeOpen = if (enabled) it.isArcadeOpen else false,
                    isLeaderboardOpen = if (enabled) it.isLeaderboardOpen else false,
                )
            }
            showToast(
                if (enabled) "Optional extras (Arcade & Leaderboard) enabled"
                else "Optional extras hidden — calm focus mode active",
            )
        }
    }

    fun setDigestConfig(enabled: Boolean, timesCsv: String) {
        viewModelScope.launch {
            repository.preferences.update { it.setDigestConfig(enabled, timesCsv) }
            DigestScheduler.ensureScheduled(appContext)
        }
        showToast(if (enabled) "Scheduled digests ON ($timesCsv)" else "Scheduled digests OFF")
    }

    fun sendDigestPreviewNow() {
        viewModelScope.launch {
            if (!DeviceIntegration.isPostNotificationsGranted(appContext)) {
                showToast("Allow Post Notifications first to preview digests")
                return@launch
            }
            val sent = withContext(Dispatchers.IO) {
                DigestScheduler.sendPreviewDigestNow(appContext)
            }
            showToast(
                if (sent) "Sent digest summary to your notification shade"
                else "Held Inbox is empty — hold an alert first to preview a digest",
            )
        }
    }

    fun setInboxLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.update { it.setInboxLockEnabled(enabled) }
        }
        _uiState.update { it.copy(inboxLockEnabled = enabled, inboxUnlockedInSession = !enabled) }
        showToast(if (enabled) "Biometric Inbox Lock enabled" else "Inbox Lock disabled")
    }

    fun setAutoPurgeDays(days: Int) {
        viewModelScope.launch {
            repository.preferences.update { it.setAutoPurgeDays(days) }
            if (days > 0) {
                val cutoff = System.currentTimeMillis() - days.toLong() * 24L * 60L * 60L * 1000L
                val purged = withContext(Dispatchers.IO) {
                    repository.dao.autoPurgeUnpinnedHeldOlderThan(cutoff)
                }
                if (purged > 0) NotiCapWidgetProvider.requestUpdate(appContext)
            }
        }
        showToast(if (days > 0) "Auto-purge unpinned held items after $days days" else "Auto-purge disabled")
    }

    fun setGlobalRepeatBreakthrough(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.update { it.setRepeatBreakthroughEnabled(enabled) }
        }
        showToast(if (enabled) "Repeat breakthrough enabled (3+ in 10m)" else "Repeat breakthrough disabled")
    }

    fun setRecurringFocusConfig(enabled: Boolean, daysCsv: String, startMin: Int, endMin: Int) {
        viewModelScope.launch {
            repository.preferences.update {
                it.setRecurringFocusConfig(enabled, daysCsv, startMin, endMin)
            }
            NotiCapWidgetProvider.requestUpdate(appContext)
        }
        showToast(if (enabled) "Recurring Focus schedule updated" else "Recurring Focus schedule paused")
    }

    fun setCalmModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.update { it.setCalmModeEnabled(enabled) }
        }
        showToast(if (enabled) "Calm Mode ON — gentle motion & muted chimes" else "Calm Mode OFF")
    }

    fun pinHomeWidget() {
        val ok = NotiCapWidgetProvider.requestPinWidget(appContext)
        showToast(
            if (ok) "Follow the prompt to place NotiCap Widget on your home screen"
            else "Long-press your home screen -> Widgets -> NotiCap to add",
        )
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.preferences.update { it.setThemeMode(mode) } }
    }

    fun setAccentPalette(palette: AccentPalette) {
        viewModelScope.launch { repository.preferences.update { it.setAccentPalette(palette) } }
    }

    fun setFontStyle(style: AppFontStyle) {
        viewModelScope.launch { repository.preferences.update { it.setFontStyle(style) } }
        showToast("Font: ${style.label}")
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.preferences.update { it.setAppLanguage(language) }
            val quote = QuotesManager.randomLocalQuote(language, _uiState.value.dailyQuote.text)
            repository.preferences.update { it.setLastQuote(quote.text, quote.author) }
            _uiState.update { it.copy(appLanguage = language, dailyQuote = quote) }
        }
        showToast("Language: ${language.nativeLabel}")
    }

    fun setCountryCode(code: String) {
        val info = countryByCode(code)
        viewModelScope.launch {
            repository.preferences.update { it.setCountryCode(info.code) }
            _uiState.update { it.copy(countryCode = info.code) }
        }
        showToast("${info.name}")
        refreshFestivalEvent(showFeedback = false)
    }

    fun setCloudBackupUserName(name: String) {
        viewModelScope.launch {
            repository.preferences.update { it.setCloudBackupUserName(name) }
        }
        _uiState.update { it.copy(cloudBackupUserName = name) }
    }

    fun saveBackupToCloudTree(treeUri: Uri, rawUserName: String) {
        if (_uiState.value.isBackingUpToCloud) return
        val cleaned = CloudBackupHelper.sanitizeFolderName(rawUserName)
        viewModelScope.launch {
            _uiState.update { it.copy(isBackingUpToCloud = true) }
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    treeUri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            val json = withContext(Dispatchers.IO) { repository.exportBackupJson() }
            val result = CloudBackupHelper.saveBackupToTree(
                context = appContext,
                treeUri = treeUri,
                rawUserName = cleaned,
                jsonPayload = json,
            )
            result.onSuccess { relativePath ->
                val stamp = synchronized(backupFormatter) { backupFormatter.format(Date()) }
                val label = "$relativePath · $stamp"
                repository.preferences.update {
                    it.setCloudBackupUserName(cleaned)
                    it.setCloudFolder(treeUri.toString(), label)
                    it.setLastBackupMs(System.currentTimeMillis())
                }
                _uiState.update {
                    it.copy(
                        isBackingUpToCloud = false,
                        cloudBackupUserName = cleaned,
                        cloudFolderUri = treeUri.toString(),
                        cloudLastSyncLabel = label,
                    )
                }
                showToast("Saved to $relativePath")
            }.onFailure { err ->
                _uiState.update { it.copy(isBackingUpToCloud = false) }
                showToast("Cloud save failed: ${err.message ?: "check folder access"}")
            }
        }
    }

    fun setOnlineFeaturesEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.update { it.setOnlineFeaturesEnabled(enabled) } }
        showToast(if (enabled) "Internet enabled for live quotes & event themes" else "Offline mode — using local calendar & tips")
        if (enabled) {
            refreshDailyQuote(showFeedback = false)
            refreshFestivalEvent(showFeedback = false)
        }
    }

    fun setAutoEventThemeEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.update { it.setAutoEventThemeEnabled(enabled) } }
        showToast(if (enabled) "Dynamic festival themes enabled" else "Using your manual accent palette")
    }

    fun setFestivalPreviewMode(mode: FestivalPreviewMode) {
        viewModelScope.launch { repository.preferences.update { it.setFestivalPreviewMode(mode) } }
        showToast(
            if (mode == FestivalPreviewMode.AUTO) "Auto live event theme active"
            else "Previewing ${mode.label} theme & icon",
        )
    }

    fun refreshFestivalEvent(showFeedback: Boolean = true) {
        if (_uiState.value.isSyncingFestival) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingFestival = true) }
            val prefs = repository.preferences.getOnce()
            val eventState = FestivalEventManager.fetchLiveEventState(
                allowOnline = prefs.onlineFeaturesEnabled,
                countryCode = prefs.countryCode,
            )
            _uiState.update { it.copy(liveFestivalState = eventState, isSyncingFestival = false) }
            if (showFeedback) {
                showToast(
                    if (eventState.isLiveFromInternet) {
                        "Synced events · Next: ${eventState.nextEventTitle}"
                    } else {
                        "Offline calendar · Next: ${eventState.nextEventTitle}"
                    },
                )
            }
        }
    }

    fun refreshDailyQuote(showFeedback: Boolean = true) {
        if (_uiState.value.isFetchingQuote) return
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingQuote = true) }
            val prefs = repository.preferences.getOnce()
            val prevText = _uiState.value.dailyQuote.text
            val quote = QuotesManager.fetchFreshQuote(
                allowOnline = prefs.onlineFeaturesEnabled,
                language = prefs.appLanguage,
                previousText = prevText,
            )
            repository.preferences.update { it.setLastQuote(quote.text, quote.author) }
            _uiState.update { it.copy(dailyQuote = quote, isFetchingQuote = false) }
            if (showFeedback) {
                showToast(if (quote.isLive) "Loaded fresh online quote" else "Showing tip in ${prefs.appLanguage.nativeLabel}")
            }
        }
    }

    fun toggleAutoLearning(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.update { it.setAutoLearning(enabled) } }
        showToast(if (enabled) "Auto learning enabled" else "Auto learning paused")
    }

    fun setLearningPeriodDays(days: Int) {
        viewModelScope.launch { repository.preferences.update { it.setLearningPeriodDays(days) } }
    }

    // --- Real SAF Backup & Restore ---

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val json = repository.exportBackupJson()
                    appContext.contentResolver.openOutputStream(uri)?.use { os ->
                        os.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open output stream")
                    repository.preferences.update { it.setLastBackupMs(System.currentTimeMillis()) }
                    true
                }.getOrDefault(false)
            }
            showToast(if (ok) "Backup saved locally as JSON" else "Backup failed — please retry")
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = appContext.contentResolver.openInputStream(uri)?.use { ins ->
                        ins.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Unable to open input stream")
                    repository.importBackupJson(json)
                }
            }
            result.onSuccess { count ->
                showToast("Restored $count app rules from backup")
            }.onFailure {
                showToast("Invalid backup file")
            }
        }
    }

    // --- Rule Test Sheet (runs through the REAL Room decision engine!) ---

    fun setDemoSheetOpen(open: Boolean) {
        _uiState.update { it.copy(isDemoSheetOpen = open) }
    }

    fun dismissBanner() {
        bannerJob?.cancel()
        _uiState.update { it.copy(activeBanner = null) }
    }

    fun interactWithBanner(opened: Boolean) {
        val banner = _uiState.value.activeBanner ?: return
        bannerJob?.cancel()
        _uiState.update { it.copy(activeBanner = null) }
        viewModelScope.launch {
            repository.recordUserSignal(
                banner.appId,
                openedDelta = if (opened) 1 else 0,
                dismissedDelta = if (opened) 0 else 1,
            )
        }
        showToast(
            if (opened) "Opened ${banner.appName} test alert · recorded in Room"
            else "Dismissed ${banner.appName} test alert · recorded in Room",
        )
    }

    fun sendTestNotifications(appId: String, count: Int, type: DemoNotifType = DemoNotifType.NORMAL) {
        viewModelScope.launch {
            val rule = repository.dao.getRule(appId) ?: return@launch
            val samples = MockSeedData.sampleMessagesFor(appId.substringAfterLast('.'))
            var lastAllowedBanner: ActiveBanner? = null
            var heldCount = 0
            var dismissedCount = 0

            repeat(count) { i ->
                val seq = testSeq++
                val (sender, preview) = when (type) {
                    DemoNotifType.OTP_OR_BANK -> "Bank OTP" to "Your verification code is ${400000 + seq * 17}"
                    DemoNotifType.CALL_OR_ALARM -> "Phone Alarm" to if (i == 0) "Incoming call from VIP" else "Alarm ringing"
                    DemoNotifType.NORMAL -> samples[(seq + i) % samples.size]
                }
                val forcedEx = when (type) {
                    DemoNotifType.OTP_OR_BANK -> "OTP / Banking"
                    DemoNotifType.CALL_OR_ALARM -> "Call / Alarm"
                    DemoNotifType.NORMAL -> null
                }
                val decision = repository.evaluateIncomingNotification(
                    sbnKey = "local_test_${appId}_$seq",
                    packageName = appId,
                    sender = sender,
                    preview = preview,
                    category = null,
                    timestampMs = System.currentTimeMillis(),
                    forceExceptionReason = forcedEx,
                )
                when (decision.verdict) {
                    FilterVerdict.ALLOW, FilterVerdict.EXCEPTION -> {
                        lastAllowedBanner = ActiveBanner(
                            id = "b$seq",
                            appId = appId,
                            appName = rule.appName,
                            appColor = Color(rule.colorArgb),
                            appIconKey = rule.iconKey,
                            sender = sender,
                            preview = preview,
                            exceptionReason = decision.exceptionReason,
                        )
                    }
                    FilterVerdict.HOLD, FilterVerdict.BUNDLE -> heldCount++
                    FilterVerdict.DISMISS -> dismissedCount++
                }
            }

            _uiState.update { it.copy(isDemoSheetOpen = false, activeBanner = lastAllowedBanner ?: it.activeBanner) }
            if (lastAllowedBanner != null) {
                scheduleBannerAutoHide()
            } else if (heldCount > 0) {
                showToast("$heldCount held silently in Room inbox")
            } else if (dismissedCount > 0) {
                showToast("$dismissedCount dismissed by overflow rule")
            }
        }
    }

    fun simulateUserSignal(appId: String, opened: Boolean) {
        viewModelScope.launch {
            repository.recordUserSignal(
                appId,
                openedDelta = if (opened) 2 else 0,
                dismissedDelta = if (opened) 0 else 2,
            )
            val appName = repository.dao.getRule(appId)?.appName ?: "app"
            _uiState.update { it.copy(isDemoSheetOpen = false) }
            showToast(
                if (opened) "Recorded +2 opened signals for $appName"
                else "Recorded +2 dismissed signals for $appName",
            )
        }
    }

    private fun scheduleBannerAutoHide() {
        bannerJob?.cancel()
        bannerJob = viewModelScope.launch {
            delay(4800L)
            _uiState.update { it.copy(activeBanner = null) }
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        _uiState.update { it.copy(toast = null) }
    }

    fun showToast(text: String, actionLabel: String? = null, isUndoClearHeld: Boolean = false) {
        toastJob?.cancel()
        val id = System.currentTimeMillis()
        _uiState.update {
            it.copy(toast = ToastMessage(id, text, actionLabel, isUndoClearHeld))
        }
        toastJob = viewModelScope.launch {
            delay(if (isUndoClearHeld) 5000L else 2800L)
            _uiState.update { s -> if (s.toast?.id == id) s.copy(toast = null) else s }
        }
    }

    fun formatFocusCountdown(seconds: Int): String {
        val m = seconds / 60
        val s = seconds % 60
        return "%02d:%02d".format(m, s)
    }

    fun estimatedFocusMinutesSaved(): Int {
        val heldTotal = _uiState.value.weeklyStats.sumOf { it.held }
        return (heldTotal * 0.65f).roundToInt()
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

    private fun computeWeeklyStats(events: List<NotificationEventEntity>, nowMs: Long): List<DailyStat> {
        val result = mutableListOf<DailyStat>()
        for (daysAgo in 6 downTo 0) {
            val calStart = Calendar.getInstance().apply {
                timeInMillis = nowMs
                add(Calendar.DAY_OF_YEAR, -daysAgo)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startMs = calStart.timeInMillis
            val endMs = startMs + 24L * 3_600_000L
            val dayEvents = events.filter { it.timestampMs in startMs until endMs }
            result.add(
                DailyStat(
                    dayLabel = dayLabelFormatter.format(Date(startMs)),
                    allowed = dayEvents.count { it.status == "ALLOWED" || it.status == "EXCEPTION" },
                    held = dayEvents.count { it.status == "HELD" || it.status == "DISMISSED" },
                ),
            )
        }
        return result
    }

    private data class ComputedSnapshot(
        val prefs: StoredPreferences,
        val listenerConnected: Boolean,
        val apps: List<ManagedApp>,
        val held: List<HeldNotification>,
        val weekly: List<DailyStat>,
        val dismissedToday: Int,
        val exceptionsToday: Int,
        val exactHeldToday: Int,
        val exactAllowedToday: Int,
        val exactHeldWeek: Int,
        val exactAllowedWeek: Int,
        val heldInboxCount: Int,
        val remainingFocus: Int,
        val recurringFocusNow: Boolean,
        val focusMinutesToday: Int,
        val focusMinutesWeek: Int,
        val streakFreezeAvailable: Boolean,
        val backupLabel: String,
        val hour: Int,
        val day: Int,
    )

    private data class Quint<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E,
    )
}
