package com.orbittouch.service

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import com.orbittouch.actions.OrbAction
import com.orbittouch.overlay.FloatingOrb
import com.orbittouch.overlay.MenuPanel
import com.orbittouch.util.OrbSettings

class OrbitAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var orb: FloatingOrb? = null
    private var menu: MenuPanel? = null

    // The orb is hidden if any reason applies.
    private var hiddenForScreenshot = false
    private var hiddenForLockScreen = false
    private var hiddenByUser = false

    /** Reacts to the "Show orb" switch in the app (same process, so this fires immediately). */
    private val settingsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == OrbSettings.KEY_ORB_ENABLED) {
            hiddenByUser = !OrbSettings.isOrbEnabled(this)
            if (hiddenByUser) menu?.dismiss()
            applyOrbVisibility()
            Log.i(TAG, "Orb ${if (hiddenByUser) "turned off" else "turned on"} in settings")
        }
    }

    /** Hides the orb while the screen is off or the lock screen is showing. Event-driven, no polling. */
    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    menu?.dismiss()
                    setLockScreenHidden(true)
                }
                // Screen on without a keyguard (e.g. no lock set, or still within the lock timeout).
                Intent.ACTION_SCREEN_ON -> setLockScreenHidden(isKeyguardLocked())
                // The user dismissed the lock screen.
                Intent.ACTION_USER_PRESENT -> setLockScreenHidden(false)
            }
        }
    }
    private var receiverRegistered = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        // The service's own WindowManager carries the token needed for accessibility overlays.
        val wm = getSystemService(WindowManager::class.java)
        menu = MenuPanel(
            this,
            wm,
            onAction = ::runAction,
            layoutProvider = { OrbSettings.menuLayout(this) },
        )
        orb = FloatingOrb(
            this,
            wm,
            onTap = ::toggleMenu,
            onDoubleTap = { runAction(DOUBLE_TAP_ACTION) },
        ).also { it.show() }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        // EXPORTED is required here: on Android 12, NOT_EXPORTED adds an app-only permission that
        // SystemUI (the sender of USER_PRESENT) does not hold, so the unlock was never received.
        // These are protected system broadcasts, so no other app can send them.
        ContextCompat.registerReceiver(
            this, screenStateReceiver, filter, ContextCompat.RECEIVER_EXPORTED,
        )
        receiverRegistered = true
        OrbSettings.registerListener(this, settingsListener)
        hiddenByUser = !OrbSettings.isOrbEnabled(this)
        // The service can (re)connect while the phone is locked, e.g. right after a reboot.
        setLockScreenHidden(isKeyguardLocked())
        Log.i(TAG, "Service connected, orb shown")
    }

    private fun isKeyguardLocked(): Boolean =
        getSystemService(KeyguardManager::class.java).isKeyguardLocked

    private fun setLockScreenHidden(hidden: Boolean) {
        hiddenForLockScreen = hidden
        applyOrbVisibility()
    }

    private fun applyOrbVisibility() {
        orb?.setHidden(hiddenForScreenshot || hiddenForLockScreen || hiddenByUser)
    }

    private fun toggleMenu() {
        if (hiddenByUser) return
        val panel = menu ?: return
        if (panel.isShowing) panel.dismiss() else panel.show()
    }

    private fun runAction(action: OrbAction) {
        menu?.dismiss()
        if (action == OrbAction.SCREENSHOT) {
            // Hide the orb and wait for the menu to leave the screen before capturing.
            hiddenForScreenshot = true
            applyOrbVisibility()
            handler.postDelayed({
                perform(action)
                handler.postDelayed({
                    hiddenForScreenshot = false
                    applyOrbVisibility()
                }, 900)
            }, 350)
        } else {
            // Small delay lets the overlay disappear before e.g. Recents animates in.
            handler.postDelayed({ perform(action) }, 120)
        }
    }

    private fun perform(action: OrbAction) {
        if (!action.perform(this)) Log.w(TAG, "System refused action $action")
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        menu?.dismiss()
        orb?.onScreenChanged()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Backup for a missed USER_PRESENT: any window change after unlocking brings the orb back.
        if (hiddenForLockScreen && !isKeyguardLocked()) setLockScreenHidden(false)
        // Later: hide the orb in chosen apps (e.g. games).
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        cleanup()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        cleanup()
        super.onDestroy()
    }

    private fun cleanup() {
        handler.removeCallbacksAndMessages(null)
        if (receiverRegistered) {
            unregisterReceiver(screenStateReceiver)
            receiverRegistered = false
            OrbSettings.unregisterListener(this, settingsListener)
        }
        menu?.dismiss()
        orb?.remove()
        menu = null
        orb = null
    }

    companion object {
        private const val TAG = "OrbitTouch"
        private val DOUBLE_TAP_ACTION = OrbAction.LOCK_SCREEN
    }
}
