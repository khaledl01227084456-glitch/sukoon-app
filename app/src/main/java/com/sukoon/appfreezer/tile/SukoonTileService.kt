package com.sukoon.appfreezer.tile

import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import com.sukoon.appfreezer.data.AppPrefs
import com.sukoon.appfreezer.engine.ProtectionController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class SukoonTileService : TileService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        refreshTileVisuals()
    }

    override fun onClick() {
        super.onClick()
        val tile = qsTile
        tile?.subtitle = "جاري التنفيذ..."
        tile?.updateTile()

        serviceScope.launch {
            val controller = ProtectionController(applicationContext)
            val result = controller.toggleMasterShield()
            Toast.makeText(applicationContext, result.message, Toast.LENGTH_SHORT).show()
            refreshTileVisuals()
        }
    }

    private fun refreshTileVisuals() {
        val tile = qsTile ?: return
        val prefs = AppPrefs(applicationContext)
        val count = prefs.selectedPackages.size
        val locked = prefs.isShieldLocked

        tile.state = if (locked) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = if (locked) "سكون: مقفول" else "سكون: مفتوح"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (count == 0) "اختار تطبيقات" else "$count تطبيق محدد"
        }
        tile.updateTile()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        fun requestUpdate(context: Context) {
            runCatching {
                requestListeningState(
                    context,
                    ComponentName(context, SukoonTileService::class.java)
                )
            }
        }
    }
}
