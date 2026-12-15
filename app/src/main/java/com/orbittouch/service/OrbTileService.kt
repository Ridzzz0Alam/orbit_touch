package com.orbittouch.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.orbittouch.util.OrbSettings
import com.orbittouch.util.SetupChecks

/**
 * Quick Settings tile that hides or shows the orb and the floating volume buttons together.
 * It doesn't touch their own switches in the app, unless both are turned off in the app (then
 * tapping the tile turns the orb back on). The accessibility service reacts to the change.
 */
class OrbTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    override fun onClick() {
        super.onClick()
        if (!SetupChecks.isAccessibilityEnabled(this)) {
            refresh()
            return
        }
        val config = OrbSettings.load(this)
        if (!config.orbEnabled && !config.volumeButtonsEnabled) {
            OrbSettings.setOrbEnabled(this, true)
        } else {
            OrbSettings.setHiddenByTile(this, !config.hiddenByTile)
        }
        refresh()
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val serviceOn = SetupChecks.isAccessibilityEnabled(this)
        val config = OrbSettings.load(this)
        val anyEnabled = config.orbEnabled || config.volumeButtonsEnabled
        val shown = anyEnabled && !config.hiddenByTile
        tile.state = when {
            !serviceOn -> Tile.STATE_UNAVAILABLE
            shown -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
        tile.subtitle = when {
            !serviceOn -> "Service off"
            !anyEnabled -> "Off in app"
            shown -> "Shown"
            else -> "Hidden"
        }
        tile.updateTile()
    }
}
