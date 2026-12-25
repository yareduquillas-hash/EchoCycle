package com.echocycle.app.system

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.echocycle.app.data.EchoRepository
import com.echocycle.app.model.ChannelType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class EchoCycleTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        scope.launch { refreshTile() }
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            val updated = EchoRepository.updateState(applicationContext) { cur ->
                cur.copy(notificationRotationEnabled = !cur.notificationRotationEnabled)
            }
            if (updated.notificationRotationEnabled) {
                val clip = updated.activePack(ChannelType.NOTIFICATION)?.activeClip
                if (clip != null && SystemToneApplier.canWriteSettings(applicationContext)) {
                    SystemToneApplier.applySystemTone(
                        applicationContext,
                        ChannelType.NOTIFICATION,
                        clip.mediaStoreUri
                    )
                }
            }
            refreshTile()
        }
    }

    private suspend fun refreshTile() {
        val state = EchoRepository.getState(applicationContext)
        val tile = qsTile ?: return
        val enabled = state.notificationRotationEnabled
        val pack = state.activePack(ChannelType.NOTIFICATION)

        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "EchoCycle"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                !enabled -> "Pausado"
                pack != null -> pack.name
                else -> "Sin pack"
            }
        }
        tile.updateTile()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
