package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.CapPreviewSummary
import com.example.data.MainTab
import com.example.ui.components.ArcadeCosmeticsSheet
import com.example.ui.components.FloatingToastPill
import com.example.ui.components.GuideHandbookSheet
import com.example.ui.components.HeadsUpNotificationBanner
import com.example.ui.components.IndieTermsSheet
import com.example.ui.components.LeaderboardSheet
import com.example.ui.components.LocalCalmMode
import com.example.ui.components.NotiCapBottomBar
import com.example.ui.components.RuleTestSheet
import com.example.ui.screens.AppDetailScreen
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.HeldScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashIntroScreen
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.NotiCapTheme
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.NotiCapViewModel

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: NotiCapViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            CompositionLocalProvider(LocalCalmMode provides state.calmModeEnabled) {
                NotiCapTheme(
                    themeMode = state.themeMode,
                    accentPalette = state.effectiveAccentPalette,
                    fontStyle = state.fontStyle,
                    appLanguage = state.appLanguage,
                ) {
                    NotiCapRoot(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun NotiCapRoot(viewModel: NotiCapViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val activityContext = LocalContext.current
    val selectedApp = state.selectedAppId?.let { id -> state.apps.find { it.id == id } }
    var showIntroSplash by rememberSaveable { mutableStateOf(true) }
    var showGuideSheet by rememberSaveable { mutableStateOf(false) }
    var showTermsSheet by rememberSaveable { mutableStateOf(false) }
    var termsFromOnboarding by rememberSaveable { mutableStateOf(false) }
    var termsAccepted by rememberSaveable { mutableStateOf(false) }
    val isDark = when (state.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    // Refresh real Notification Access / POST_NOTIFICATIONS / Battery statuses when returning from Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.refreshDevicePermissions()
                Lifecycle.Event.ON_STOP -> viewModel.lockInboxOnBackground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Real runtime POST_NOTIFICATIONS permission launcher (API 33+)
    val postNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onPostNotificationPermissionResult(granted)
    }

    // Real Storage Access Framework (SAF) JSON backup/restore launchers (zero storage permissions!)
    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) viewModel.exportBackupToUri(uri)
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.importBackupFromUri(uri)
    }

    val cloudTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) viewModel.saveBackupToCloudTree(uri, state.cloudBackupUserName)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (showIntroSplash) {
            SplashIntroScreen(
                isDark = isDark,
                onAppearPlayMelody = viewModel::playIntroMelody,
                onFinish = { showIntroSplash = false },
            )
        } else if (state.showOnboarding) {
            OnboardingScreen(
                step = state.onboardingStep,
                checklist = state.checklist,
                hyperOsProfile = state.hyperOsProfile,
                selectedLanguage = state.appLanguage,
                selectedCountryCode = state.countryCode,
                activePreset = state.activePreset,
                onSelectLanguage = viewModel::setAppLanguage,
                onSelectCountry = viewModel::setCountryCode,
                onApplyPreset = viewModel::applyCapPreset,
                termsAccepted = termsAccepted,
                onToggleTermsAccepted = { termsAccepted = it },
                onOpenGuide = { showGuideSheet = true },
                onOpenTerms = {
                    termsFromOnboarding = true
                    showTermsSheet = true
                },
                onSetStep = viewModel::setOnboardingStep,
                onToggleChecklist = viewModel::toggleChecklistItem,
                onSetHyperOsProfile = viewModel::setHyperOsProfile,
                onRequestPostNotifPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.toggleChecklistItem("postNotifications")
                    }
                },
                onFinish = viewModel::completeOnboarding,
            )
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (selectedApp == null) {
                        NotiCapBottomBar(
                            currentTab = state.currentTab,
                            heldCount = state.totalHeldToday,
                            pendingSuggestions = state.pendingSuggestionsCount,
                            hasMissingPermission = state.hasMissingRequiredPermission || !state.serviceRunning,
                            onSelectTab = viewModel::selectTab,
                        )
                    }
                },
                floatingActionButton = {
                    if (selectedApp == null && state.currentTab == MainTab.HOME && !state.serviceRunning) {
                        ExtendedFloatingActionButton(
                            onClick = { viewModel.setDemoSheetOpen(true) },
                            icon = { Icon(Icons.Rounded.Science, contentDescription = null) },
                            text = { Text("Test rules") },
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.testTag("test_rules_fab"),
                        )
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    AnimatedContent(
                        targetState = selectedApp,
                        transitionSpec = {
                            if (targetState != null) {
                                (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 5 } +
                                    fadeIn(tween(200))) togetherWith
                                    fadeOut(tween(140))
                            } else {
                                fadeIn(tween(180)) togetherWith
                                    (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 5 } +
                                        fadeOut(tween(160)))
                            }
                        },
                        contentKey = { it?.id },
                        label = "app_detail_nav",
                    ) { activeDetailApp ->
                        if (activeDetailApp != null) {
                            val capPreview by produceState<CapPreviewSummary?>(
                                initialValue = null,
                                activeDetailApp.id,
                                activeDetailApp.mode,
                                activeDetailApp.limit,
                                activeDetailApp.window,
                            ) {
                                value = viewModel.computeCapPreview(
                                    activeDetailApp.id,
                                    activeDetailApp.mode,
                                    activeDetailApp.limit,
                                    activeDetailApp.window,
                                )
                            }
                            val recentSenders by produceState<List<String>>(
                                initialValue = emptyList(),
                                activeDetailApp.id,
                            ) {
                                value = viewModel.getRecentSendersForApp(activeDetailApp.id)
                            }

                            AppDetailScreen(
                                app = activeDetailApp,
                                learningPeriodDays = state.learningPeriodDays,
                                channelCaps = state.channelCaps.filter { it.packageName == activeDetailApp.id },
                                recentSenders = recentSenders,
                                capPreview = capPreview,
                                onBack = viewModel::closeAppDetail,
                                onModeChange = { viewModel.updateAppMode(activeDetailApp.id, it) },
                                onLimitChange = { viewModel.updateAppLimit(activeDetailApp.id, it) },
                                onWindowChange = { viewModel.updateAppWindow(activeDetailApp.id, it) },
                                onOverflowChange = { viewModel.updateAppOverflow(activeDetailApp.id, it) },
                                onGrantTempPass = { untilMs -> viewModel.grantTemporaryPass(activeDetailApp.id, untilMs) },
                                onUpsertChannelCap = { channelName, limit, window, mode ->
                                    viewModel.upsertChannelCap(activeDetailApp.id, channelName, limit, window, mode)
                                },
                                onDeleteChannelCap = viewModel::deleteChannelCap,
                                onToggleRepeatBreakthrough = { viewModel.toggleAppRepeatBreakthrough(activeDetailApp.id, it) },
                                onAddVip = { viewModel.addVipContact(activeDetailApp.id, it) },
                                onRemoveVip = { viewModel.removeVipContact(activeDetailApp.id, it) },
                                onAddKeyword = { viewModel.addPriorityKeyword(activeDetailApp.id, it) },
                                onRemoveKeyword = { viewModel.removePriorityKeyword(activeDetailApp.id, it) },
                                onToggleQuiet = { viewModel.toggleQuietSchedule(activeDetailApp.id, it) },
                                onUpdateQuietHours = { start, end ->
                                    viewModel.updateQuietScheduleHours(activeDetailApp.id, start, end)
                                },
                                onAcceptSuggestion = { viewModel.acceptAutoSuggestion(activeDetailApp.id) },
                                onResetLearning = { viewModel.resetAppLearning(activeDetailApp.id) },
                            )
                        } else {
                            AnimatedContent(
                                targetState = state.currentTab,
                                transitionSpec = {
                                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.985f, animationSpec = tween(180))) togetherWith
                                        fadeOut(tween(120))
                                },
                                label = "main_tab",
                            ) { tab ->
                                when (tab) {
                                    MainTab.HOME -> HomeScreen(
                                        state = state,
                                        countdownText = viewModel.formatFocusCountdown(state.focusSecondsRemaining),
                                        onToggleMaster = viewModel::toggleMaster,
                                        onStartFocus = viewModel::startFocus,
                                        onStopFocus = viewModel::stopFocus,
                                        onFixService = viewModel::fixServiceHealth,
                                        onOpenNotificationAccess = viewModel::openNotificationAccessSettings,
                                        onRequestPostNotifPermission = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                viewModel.toggleChecklistItem("postNotifications")
                                            }
                                        },
                                        onOpenBatterySettings = { viewModel.toggleChecklistItem("battery") },
                                        onOpenAppDetail = viewModel::openAppDetail,
                                        onViewHeld = { viewModel.selectTab(MainTab.HELD) },
                                        onOpenRuleTester = { viewModel.setDemoSheetOpen(true) },
                                        onRunHealthCheck = viewModel::runLiveHealthCheck,
                                        onExtendFocus = { viewModel.extendFocus(15) },
                                        onRefreshQuote = { viewModel.refreshDailyQuote(showFeedback = true) },
                                        onOpenInsights = { viewModel.selectTab(MainTab.INSIGHTS) },
                                        onViewAllApps = { viewModel.selectTab(MainTab.APPS) },
                                    )
                                    MainTab.APPS -> AppsScreen(
                                        state = state,
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onFilterChange = viewModel::setAppsFilter,
                                        onOpenAppDetail = viewModel::openAppDetail,
                                        onToggleBulkSelect = viewModel::toggleBulkSelect,
                                        onClearBulkSelection = viewModel::clearBulkSelection,
                                        onApplyBulkRule = viewModel::applyBulkRule,
                                        onGrantTempPass = viewModel::grantTemporaryPass,
                                        onApplyPreset = viewModel::applyCapPreset,
                                        onSyncApps = viewModel::resyncInstalledApps,
                                        onFixService = viewModel::fixServiceHealth,
                                        onUpdateAppMode = viewModel::updateAppMode,
                                        onUpdateAppLimit = viewModel::updateAppLimit,
                                        onUpdateAppWindow = viewModel::updateAppWindow,
                                        onUpdateAppOverflow = viewModel::updateAppOverflow,
                                        onToggleAppQuiet = viewModel::toggleQuietSchedule,
                                    )
                                    MainTab.HELD -> HeldScreen(
                                        state = state,
                                        onOpen = { notifId ->
                                            viewModel.openHeldNotification(
                                                id = notifId,
                                                preferExactIntent = true,
                                                removeFromHeld = true,
                                                launcherContext = activityContext,
                                            )
                                        },
                                        onDelete = viewModel::deleteHeldNotification,
                                        onAlwaysAllowSender = viewModel::alwaysAllowSender,
                                        onClearAll = viewModel::clearAllHeld,
                                        onClearApp = viewModel::clearHeldForApp,
                                        onFixService = viewModel::fixServiceHealth,
                                        onOpenWithApp = { id, preferExact, removeAfter, ctx ->
                                            viewModel.openHeldNotification(
                                                id = id,
                                                preferExactIntent = preferExact,
                                                removeFromHeld = removeAfter,
                                                launcherContext = ctx,
                                            )
                                        },
                                        onOpenAppSettings = viewModel::openOriginatingAppSettings,
                                        onOpenUrl = viewModel::openHeldNotificationUrl,
                                        onCopiedText = viewModel::notifyCopiedNotificationText,
                                        onTogglePin = viewModel::toggleHeldPin,
                                        onSnooze1h = viewModel::snoozeHeldOneHour,
                                        onToggleRead = viewModel::toggleHeldRead,
                                        onMarkAllRead = viewModel::markAllHeldRead,
                                        onAllowOnce = { id -> viewModel.allowHeldOnce(id, activityContext) },
                                        onResume30mForApp = viewModel::resumeAppFor30Min,
                                        onRaiseCapForApp = viewModel::raiseAppCapPlusOne,
                                        onCapChannel = { pkg, channelName, limit, window, mode ->
                                            viewModel.upsertChannelCap(pkg, channelName, limit, window, mode)
                                        },
                                        onUnlockInbox = viewModel::unlockInboxInSession,
                                        onLockError = { err -> viewModel.showToast(err) },
                                    )
                                    MainTab.INSIGHTS -> InsightsScreen(
                                        state = state,
                                        focusMinutesSaved = viewModel.estimatedFocusMinutesSaved(),
                                        onAcceptSuggestion = viewModel::acceptAutoSuggestion,
                                        onRejectSuggestion = viewModel::rejectAutoSuggestion,
                                        onOpenAppDetail = viewModel::openAppDetail,
                                        onAcceptAllSuggestions = viewModel::acceptAllSuggestions,
                                        onRejectAllSuggestions = viewModel::rejectAllSuggestions,
                                        onOpenLeaderboard = { viewModel.setLeaderboardOpen(true) },
                                    )
                                    MainTab.SETTINGS -> SettingsScreen(
                                        state = state,
                                        onUpdateGlobalDefault = viewModel::updateGlobalDefault,
                                        onApplyGlobalToManual = viewModel::applyGlobalDefaultToManualApps,
                                        onSetThemeMode = viewModel::setThemeMode,
                                        onSetAccentPalette = viewModel::setAccentPalette,
                                        onSetFontStyle = viewModel::setFontStyle,
                                        onSetAppLanguage = viewModel::setAppLanguage,
                                        onSetCountryCode = viewModel::setCountryCode,
                                        onToggleOnlineFeatures = viewModel::setOnlineFeaturesEnabled,
                                        onToggleAutoEventTheme = viewModel::setAutoEventThemeEnabled,
                                        onSetFestivalPreviewMode = viewModel::setFestivalPreviewMode,
                                        onRefreshFestivalEvents = { viewModel.refreshFestivalEvent(showFeedback = true) },
                                        onSetHyperOsProfile = viewModel::setHyperOsProfile,
                                        onSupportKofi = viewModel::supportOnKofi,
                                        onToggleAutoLearning = viewModel::toggleAutoLearning,
                                        onSetLearningPeriod = viewModel::setLearningPeriodDays,
                                        onDeleteLearnedData = viewModel::resetAllLearnedData,
                                        onToggleChecklist = viewModel::toggleChecklistItem,
                                        onRequestPostNotifPermission = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                viewModel.toggleChecklistItem("postNotifications")
                                            }
                                        },
                                        onReplayOnboarding = viewModel::replayOnboarding,
                                        onBackup = { backupLauncher.launch("noticap_backup.json") },
                                        onRestore = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                                        onSetCloudBackupUserName = viewModel::setCloudBackupUserName,
                                        onCloudBackup = { cloudTreeLauncher.launch(null) },
                                        onOpenRuleTester = { viewModel.setDemoSheetOpen(true) },
                                        onToggleHolidaySound = viewModel::toggleHolidaySound,
                                        onOpenArcade = { viewModel.setArcadeOpen(true) },
                                        onPreviewSong = viewModel::playSongPreview,
                                        onPruneHistory = viewModel::pruneOldHistoryNow,
                                        onOpenGuide = { showGuideSheet = true },
                                        onOpenTerms = {
                                            termsFromOnboarding = false
                                            showTermsSheet = true
                                        },
                                        onSelectSoundPack = viewModel::setSoundBucketPack,
                                        onToggleStartSound = viewModel::setPlayStartSound,
                                        onToggleHeldSound = viewModel::setPlayHeldSound,
                                        onSelectMilestoneTarget = viewModel::setDailyMilestoneTarget,
                                        onPreviewSoundAction = viewModel::previewSoundBucketAction,
                                        onOpenOemBatterySaver = viewModel::openOemBatterySaver,
                                        onApplyPreset = viewModel::applyCapPreset,
                                        onToggleOptionalExtras = viewModel::setShowOptionalExtras,
                                        onSetDigestConfig = viewModel::setDigestConfig,
                                        onSendDigestPreview = viewModel::sendDigestPreviewNow,
                                        onSetInboxLock = viewModel::setInboxLockEnabled,
                                        onSetAutoPurgeDays = viewModel::setAutoPurgeDays,
                                        onSetRecurringFocus = viewModel::setRecurringFocusConfig,
                                        onSetCalmMode = viewModel::setCalmModeEnabled,
                                        onSetRepeatBreakthrough = viewModel::setGlobalRepeatBreakthrough,
                                        onPinHomeWidget = viewModel::pinHomeWidget,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top Heads-up Banner (shown when running local rule tests)
        HeadsUpNotificationBanner(
            banner = state.activeBanner,
            onOpen = { viewModel.interactWithBanner(opened = true) },
            onDismiss = { viewModel.interactWithBanner(opened = false) },
            onClose = viewModel::dismissBanner,
        )

        // Bottom Toast / Undo Pill
        FloatingToastPill(
            toast = state.toast,
            onAction = {
                if (state.toast?.isUndoClearHeld == true) {
                    viewModel.undoClearHeld()
                } else {
                    viewModel.dismissToast()
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (state.showOnboarding || selectedApp != null) 28.dp else 94.dp),
        )

        // Local Rule Tester Sheet (runs against real Room DB & decision engine)
        if (state.isDemoSheetOpen) {
            RuleTestSheet(
                apps = state.apps,
                onDismiss = { viewModel.setDemoSheetOpen(false) },
                onSendTestNotifications = viewModel::sendTestNotifications,
                onRecordSignal = viewModel::simulateUserSignal,
            )
        }

        // Optional Holiday Arcade & Calm Coin Cosmetics Sheet (hidden unless Optional Extras enabled)
        if (state.showOptionalExtras && state.isArcadeOpen) {
            ArcadeCosmeticsSheet(
                calmCoins = state.calmCoins,
                unlockedCosmetics = state.unlockedCosmetics,
                equippedHat = state.equippedHat,
                equippedEffect = state.equippedEffect,
                onDismiss = { viewModel.setArcadeOpen(false) },
                onEarnCoins = viewModel::earnCalmCoins,
                onUnlockOrEquipHat = viewModel::unlockOrEquipHat,
                onUnlockOrEquipEffect = viewModel::unlockOrEquipEffect,
                onPlayCoinSound = viewModel::playCoinChime,
                onPlayWinSound = viewModel::playWinChime,
            )
        }

        // Full A–Z Guide Handbook Sheet (accessible from Setup & Settings)
        if (showGuideSheet) {
            GuideHandbookSheet(
                onDismiss = { showGuideSheet = false },
                onOpenTerms = {
                    showGuideSheet = false
                    termsFromOnboarding = state.showOnboarding
                    showTermsSheet = true
                },
            )
        }

        // Indie-Developer Free App Terms & Conditions Sheet
        if (showTermsSheet) {
            IndieTermsSheet(
                onDismiss = { showTermsSheet = false },
                showAcceptAction = termsFromOnboarding,
                onAccept = {
                    termsAccepted = true
                    showTermsSheet = false
                },
            )
        }

        // Optional Live Competition Leaderboard Sheet (hidden unless Optional Extras enabled)
        if (state.showOptionalExtras && state.isLeaderboardOpen) {
            LeaderboardSheet(
                nickname = state.leaderboardNickname,
                countryCode = state.countryCode,
                isPublic = state.leaderboardPublic,
                heldToday = state.exactHeldToday,
                allowedToday = state.exactAllowedToday,
                heldWeek = state.exactHeldWeek,
                allowedWeek = state.exactAllowedWeek,
                focusMinutesToday = state.focusMinutesToday,
                focusMinutesWeek = state.focusMinutesWeek,
                focusStreakDays = state.focusStreakDays,
                streakFreezeAvailable = state.streakFreezeAvailable,
                onlineEnabled = state.onlineFeaturesEnabled,
                onNicknameChange = viewModel::setLeaderboardNickname,
                onPublicChange = viewModel::setLeaderboardPublic,
                onScoreSynced = viewModel::onLeaderboardScoreSynced,
                onDismiss = { viewModel.setLeaderboardOpen(false) },
            )
        }
    }
}
