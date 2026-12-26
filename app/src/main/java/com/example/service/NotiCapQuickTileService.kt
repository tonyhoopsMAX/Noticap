package com.example.service

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.data.db.NotiCapPreferences
import com.example.widget.NotiCapWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class NotiCapQuickTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        syncTileState()
    }

    override fun onClick() {
        super.onClick()
        val prefsStore = NotiCapPreferences(applicationContext)
        scope.launch {
            val prefs = prefsStore.getOnce()
            val now = System.currentTimeMillis()
            val inFocus = prefs.masterEnabled && prefs.focusEndTimeMs > now
            prefsStore.update { ed ->
                when {
                    // Guarding -> start 30m Focus
                    prefs.masterEnabled && !inFocus -> {
                        ed.setMasterEnabled(true)
                        ed.setFocus(now + 30L * 60_000L, 30)
                    }
                    // Focus active -> pause all caps
                    inFocus -> {
                        ed.setFocus(0L, 0)
                        ed.setMasterEnabled(false)
                    }
                    // Paused -> resume normal Guarding
                    else -> {
                        ed.setFocus(0L, 0)
                        ed.setMasterEnabled(true)
                    }
                }
            }
            NotiCapWidgetProvider.requestUpdate(applicationContext)
            syncTileState()
        }
    }

    private fun syncTileState() {
        val prefsStore = NotiCapPreferences(applicationContext)
        scope.launch {
            val prefs = prefsStore.getOnce()
            val now = System.currentTimeMillis()
            val inFocus = prefs.masterEnabled && prefs.focusEndTimeMs > now
            val tile = qsTile ?: return@launch
            when {
                !prefs.masterEnabled -> {
                    tile.state = Tile.STATE_INACTIVE
                    tile.label = "Caps Paused"
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        tile.subtitle = "Tap to guard"
                    }
                }
                inFocus -> {
                    tile.state = Tile.STATE_ACTIVE
                    val mins = (((prefs.focusEndTimeMs - now) / 60_000L) + 1L).coerceAtLeast(1L)
                    tile.label = "Focus ON"
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        tile.subtitle = "${mins}m left"
                    }
                }
                else -> {
                    tile.state = Tile.STATE_ACTIVE
                    tile.label = "NotiCap"
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        tile.subtitle = "Guarding · Tap Focus"
                    }
                }
            }
            runCatching { tile.updateTile() }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
