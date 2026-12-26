package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.db.NotiCapPreferences
import com.example.data.db.NotiCapRepository
import com.example.util.FocusAndStreakManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NotiCapWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        scope.launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == ACTION_WIDGET_TOGGLE_PAUSE || action == ACTION_WIDGET_TOGGLE_FOCUS) {
            val pendingResult = goAsync()
            scope.launch {
                try {
                    val prefsStore = NotiCapPreferences(context.applicationContext)
                    val prefs = prefsStore.getOnce()
                    val now = System.currentTimeMillis()
                    prefsStore.update { ed ->
                        when (action) {
                            ACTION_WIDGET_TOGGLE_PAUSE -> {
                                val nextMaster = !prefs.masterEnabled
                                ed.setMasterEnabled(nextMaster)
                                if (!nextMaster) {
                                    ed.setFocus(0L, 0)
                                }
                            }
                            ACTION_WIDGET_TOGGLE_FOCUS -> {
                                val inFocus = prefs.focusEndTimeMs > now
                                if (inFocus) {
                                    ed.setFocus(0L, 0)
                                } else {
                                    ed.setMasterEnabled(true)
                                    ed.setFocus(now + 30L * 60_000L, 30)
                                }
                            }
                        }
                    }
                    val manager = AppWidgetManager.getInstance(context)
                    val ids = manager.getAppWidgetIds(ComponentName(context, NotiCapWidgetProvider::class.java))
                    updateWidgets(context, manager, ids)
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_WIDGET_TOGGLE_PAUSE = "com.example.ACTION_WIDGET_TOGGLE_PAUSE"
        const val ACTION_WIDGET_TOGGLE_FOCUS = "com.example.ACTION_WIDGET_TOGGLE_FOCUS"

        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun requestUpdate(context: Context) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val ids = manager.getAppWidgetIds(ComponentName(appCtx, NotiCapWidgetProvider::class.java))
            if (ids.isEmpty()) return
            scope.launch {
                updateWidgets(appCtx, manager, ids)
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val appWidgetManager = AppWidgetManager.getInstance(context)
            if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, NotiCapWidgetProvider::class.java)
            return runCatching {
                appWidgetManager.requestPinAppWidget(provider, null, null)
            }.getOrDefault(false)
        }

        private suspend fun updateWidgets(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            val repo = NotiCapRepository(context.applicationContext)
            val prefs = repo.preferences.getOnce()
            val heldToday = runCatching { repo.getExactHeldCountToday() }.getOrDefault(0)
            val allowedToday = runCatching { repo.getExactAllowedCountToday() }.getOrDefault(0)
            val now = System.currentTimeMillis()
            val inFocus = prefs.focusEndTimeMs > now || FocusAndStreakManager.isRecurringFocusActive(prefs, now)

            val statusText = when {
                !prefs.masterEnabled -> "Paused"
                inFocus -> "Focus ON"
                else -> "Guarding"
            }
            val pauseLabel = if (prefs.masterEnabled) "Pause Caps" else "Resume Caps"
            val focusLabel = if (prefs.focusEndTimeMs > now) "End Focus" else "Focus 30m"

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context,
                700,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val focusIntent = Intent(context, NotiCapWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_TOGGLE_FOCUS
            }
            val focusPi = PendingIntent.getBroadcast(
                context,
                701,
                focusIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val pauseIntent = Intent(context, NotiCapWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_TOGGLE_PAUSE
            }
            val pausePi = PendingIntent.getBroadcast(
                context,
                702,
                pauseIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_noticap).apply {
                    setTextViewText(R.id.widget_status_badge, statusText)
                    setTextViewText(R.id.widget_metrics, "$heldToday held • $allowedToday allowed today")
                    setTextViewText(R.id.widget_btn_focus, focusLabel)
                    setTextViewText(R.id.widget_btn_pause, pauseLabel)
                    setInt(
                        R.id.widget_btn_focus,
                        "setBackgroundResource",
                        if (inFocus) R.drawable.widget_pill_accent_bg else R.drawable.widget_pill_bg,
                    )
                    setInt(
                        R.id.widget_btn_pause,
                        "setBackgroundResource",
                        if (!prefs.masterEnabled) R.drawable.widget_pill_accent_bg else R.drawable.widget_pill_bg,
                    )
                    setOnClickPendingIntent(R.id.widget_header, openPi)
                    setOnClickPendingIntent(R.id.widget_metrics, openPi)
                    setOnClickPendingIntent(R.id.widget_btn_focus, focusPi)
                    setOnClickPendingIntent(R.id.widget_btn_pause, pausePi)
                }
                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
