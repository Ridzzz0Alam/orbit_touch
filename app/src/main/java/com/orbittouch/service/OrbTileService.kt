package com.orbittouch.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.orbittouch.util.OrbSettings
import com.orbittouch.util.SetupChecks

/**
 * Quick Settings tile that shows or hides the orb. It only flips the same "Show orb" setting
 * as the app's switch; the accessibility service reacts to the change.
 */
class OrbTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    override fun onClick() {
        super.onClick()
        OrbSettings.setOrbEnabled(this, !OrbSettings.isOrbEnabled(this))
        refresh()
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val serviceOn = SetupChecks.isAccessibilityEnabled(this)
        val orbOn = OrbSettings.isOrbEnabled(this)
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
