package top.uxjl.echo.service

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import top.uxjl.echo.config.EchoFeatureConfig

class EchoTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        EchoFeatureConfig.update(applicationContext) {
            it.copy(enableActiveRules = !it.enableActiveRules)
        }
        refreshTile()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val active = EchoFeatureConfig.current(applicationContext).enableActiveRules
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "Echo 降噪"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (active) "主动降噪中" else "纯记录模式"
        }
        tile.updateTile()
    }
}
