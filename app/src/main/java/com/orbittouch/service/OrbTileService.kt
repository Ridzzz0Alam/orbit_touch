package com.orbittouch.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.orbittouch.util.OrbSettings
import com.orbittouch.util.SetupChecks

/**
 * Quick Settings tile that hides or shows the orb and the floating volume buttons together.
 * It doesn't touch their own switches in the app; the accessibility service reacts to the change.
 */
class OrbTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    override fun onClick() {
        super.onClick()
        OrbSettings.setHiddenByTile(this, !OrbSettings.isHiddenByTile(this))
        refresh()
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val serviceOn = SetupChecks.isAccessibilityEnabled(this)
        val orbOn = !OrbSettings.isHiddenByTile(this)
        tile.state = when {
            !serviceOn -> Tile.STATE_UNAVAILABLE
            orbOn -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
        tile.subtitle = when {
            !serviceOn -> "Service off"
            orbOn -> "Shown"
            else -> "Hidden"
        }
        tile.updateTile()
    }
}
