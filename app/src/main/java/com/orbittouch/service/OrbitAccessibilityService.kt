package com.orbittouch.service

import android.accessibilityservice.AccessibilityService
import android.app.ActivityOptions
import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import com.orbittouch.actions.ActionRunner
import com.orbittouch.actions.MenuEntry
import com.orbittouch.actions.OrbAction
import com.orbittouch.overlay.FloatingOrb
import com.orbittouch.overlay.GlimpseCard
import com.orbittouch.overlay.GlimpsePreview
import com.orbittouch.overlay.MenuPanel
import com.orbittouch.overlay.OrbTouchConfig
import com.orbittouch.overlay.VolumeButtons
import com.orbittouch.util.OrbConfig
import com.orbittouch.util.OrbSettings
import com.orbittouch.util.Watchdog
import java.lang.ref.WeakReference

class OrbitAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var orb: FloatingOrb? = null
    private var menu: MenuPanel? = null
    private var runner: ActionRunner? = null
    private var volumeButtons: VolumeButtons? = null
    private var glimpseCard: GlimpseCard? = null
    private lateinit var config: OrbConfig

    // The orb is hidden if any reason applies.
    private var hiddenTemporarily = false // screenshot or gesture playback in progress
    private var hiddenForLockScreen = false
    private var hiddenByUser = false // orb switched off in the app, or everything hidden by the tile
    private var hiddenByTile = false
    private var hiddenForMenu = false
    private var systemUiInFront = false // last window that came to the front belongs to System UI
    private var hiddenInApp = false // an app chosen under "Hide in apps" is in front
    private var frontApp: String? = null // last real app that came to the front

    /** Reacts to changes from the settings screen or the Quick Settings tile, immediately. */
    private val settingsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        config = OrbSettings.load(this)
        when (key) {
            OrbSettings.KEY_ORB_ENABLED, OrbSettings.KEY_HIDDEN_BY_TILE -> {
                readUserHidden()
                if (hiddenByUser) menu?.dismiss()
                applyOrbVisibility()
                Log.i(TAG, "Orb ${if (hiddenByUser) "hidden" else "shown"}, hidden by tile: $hiddenByTile")
            }
            OrbSettings.KEY_VOLUME_BUTTONS -> applyVolumeButtons()
            OrbSettings.KEY_HIDE_IN_APPS, OrbSettings.KEY_HIDE_VOLUME_IN_APPS -> updateHiddenInApp()
            in OrbSettings.ORB_KEYS -> {
                orb?.updateConfig(touchConfig(config))
                volumeButtons?.updateFade(config.idleAlpha, config.fadeDelayMs)
            }
        }
    }

    /** Hides the orb while the screen is off or the lock screen is showing. Event-driven, no polling. */
    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    glimpseCard?.hide(animate = false)
                    menu?.dismiss()
                    setLockScreenHidden(true)
                }
                // Screen on without a keyguard (e.g. no lock set, or still within the lock timeout).
                Intent.ACTION_SCREEN_ON -> setLockScreenHidden(isKeyguardLocked())
                // The user dismissed the lock screen.
                Intent.ACTION_USER_PRESENT -> {
                    glimpseCard?.hide()
                    setLockScreenHidden(false)
                }
            }
        }
    }
    private var receiverRegistered = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        config = OrbSettings.load(this)
        runner = ActionRunner(this).also { it.start() }
        current = WeakReference(this)
        Watchdog.clear(this) // running again: drop any "Orbit Touch is off" warning
        glimpseCard = GlimpseCard(
            this,
            getSystemService(WindowManager::class.java),
            onOpen = ::openGlimpse,
            onDismiss = {
                GlimpseListenerService.onCardDismissed()
                Log.d(TAG, "Glimpse card dismissed")
            },
            onExpandChanged = { expanded -> GlimpseListenerService.onCardInteracted(expanded) },
        )

        // The service's own WindowManager carries the token needed for accessibility overlays.
        val wm = getSystemService(WindowManager::class.java)
        menu = MenuPanel(
            this,
            wm,
            onEntry = { handleEntry(it, fromMenu = true) },
            layoutProvider = { config.menu },
            orbBoundsProvider = { orb?.boundsOnScreen() },
            onVisibilityChanged = { visible ->
                hiddenForMenu = visible
                applyOrbVisibility()
                if (!visible && !hiddenTemporarily && !hiddenForLockScreen && !hiddenByUser) {
                    orb?.wakeAndScheduleFade()
                }
            },
        )
        val (orbOnRight, orbY) = OrbSettings.orbPosition(this)
        orb = FloatingOrb(
            this,
            wm,
            config = touchConfig(config),
            onSingleTap = { handleEntry(config.singleTap, fromMenu = false) },
            onDoubleTap = { handleEntry(config.doubleTap, fromMenu = false) },
            onLongPress = { handleEntry(config.longPress, fromMenu = false) },
            startOnRight = orbOnRight,
            initialY = orbY,
            onMoved = { right, newY -> OrbSettings.setOrbPosition(this, right, newY) },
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
        readUserHidden()
        applyVolumeButtons()
        // The service can (re)connect while the phone is locked, e.g. right after a reboot.
        setLockScreenHidden(isKeyguardLocked())
        Log.i(TAG, "Service connected, orb shown")
    }

    private fun touchConfig(c: OrbConfig) = OrbTouchConfig(
        sizeDp = c.orbSizeDp,
        idleAlpha = c.idleAlpha,
        fadeDelayMs = c.fadeDelayMs,
        doubleTapEnabled = c.doubleTap != MenuEntry.NONE,
        doubleTapWindowMs = c.doubleTapWindowMs,
        longPressEnabled = c.longPress != MenuEntry.NONE,
    )

    private fun isKeyguardLocked(): Boolean =
        getSystemService(KeyguardManager::class.java).isKeyguardLocked

    private fun setLockScreenHidden(hidden: Boolean) {
        hiddenForLockScreen = hidden
        if (!hidden) glimpseCard?.hide()
        applyOrbVisibility()
    }

    private fun readUserHidden() {
        hiddenByTile = config.hiddenByTile
        hiddenByUser = !config.orbEnabled || hiddenByTile
    }

    private fun applyOrbVisibility() {
        orb?.setHidden(hiddenTemporarily || hiddenForLockScreen || hiddenByUser || hiddenForMenu || hiddenInApp)
        // The app's orb switch leaves the volume bar alone; the Quick Settings tile hides both.
        volumeButtons?.setHidden(
            hiddenTemporarily || hiddenForLockScreen || hiddenByTile ||
                (hiddenInApp && config.hideVolumeInApps),
        )
    }

    /** Shows or removes the floating volume buttons to match their switch in settings. */
    private fun applyVolumeButtons() {
        if (config.volumeButtonsEnabled) {
            if (volumeButtons == null) {
                val (onRight, y) = OrbSettings.volumeButtonsPosition(this)
                volumeButtons = VolumeButtons(
                    this,
                    getSystemService(WindowManager::class.java),
                    idleAlpha = config.idleAlpha,
                    fadeDelayMs = config.fadeDelayMs,
                    startOnRight = onRight,
                    initialY = y,
                    onMoved = { right, newY -> OrbSettings.setVolumeButtonsPosition(this, right, newY) },
                ).also { it.show() }
                applyOrbVisibility()
                Log.i(TAG, "Volume buttons shown")
            }
        } else if (volumeButtons != null) {
            volumeButtons?.remove()
            volumeButtons = null
            Log.i(TAG, "Volume buttons removed")
        }
    }

    private fun setHiddenTemporarily(hidden: Boolean) {
        hiddenTemporarily = hidden
        applyOrbVisibility()
    }

    /** Runs whatever a menu cell or an orb touch is set to do. */
    private fun handleEntry(entry: MenuEntry, fromMenu: Boolean) {
        if (hiddenByUser) return
        val panel = menu ?: return
        val action = (entry as? MenuEntry.Action)?.action
        when {
            action == OrbAction.NONE -> Unit

            action == OrbAction.OPEN_MENU ->
                if (panel.isShowing) panel.dismiss(animate = true) else panel.show()

            action == OrbAction.DEVICE_MENU -> panel.showDevice()

            // Volume steps keep the menu open so you can tap them repeatedly.
            fromMenu && action?.keepsMenuOpen == true -> perform(entry)

            action == OrbAction.SCREENSHOT -> {
                // Hide the orb first so dismissing the menu doesn't flash it back on screen.
                setHiddenTemporarily(true)
                panel.dismiss(animate = false)
                handler.postDelayed({
                    perform(entry)
                    handler.postDelayed({ setHiddenTemporarily(false) }, 900)
                }, 350)
            }

            entry is MenuEntry.Gesture -> {
                // Hide the orb so the replayed touches reach the app underneath, not the orb.
                setHiddenTemporarily(true)
                panel.dismiss(animate = false)
                handler.postDelayed({
                    val ok = runner?.playGesture(entry.id) {
                        handler.post { setHiddenTemporarily(false) }
                    } ?: false
                    if (!ok) Log.w(TAG, "Gesture ${entry.id} could not be played")
                }, 250)
            }

            // Samsung ignores "open notifications" while Quick Settings is pulled down (and
            // vice versa), so close the system panel first, then open the one asked for.
            systemUiInFront && (action == OrbAction.NOTIFICATIONS || action == OrbAction.QUICK_SETTINGS) -> {
                panel.dismiss(animate = true)
                Log.d(TAG, "System panel open: closing it before ${action.name}")
                performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
                // Wait for the panel to finish closing; a request sent mid-animation is ignored.
                handler.postDelayed({ perform(entry) }, 600)
            }

            else -> {
                panel.dismiss(animate = true)
                // Small delay lets the collapse start before e.g. Recents animates in.
                handler.postDelayed({ perform(entry) }, 140)
            }
        }
    }

    /** Tapped the Glimpse card: open the notification. On the lock screen Android asks to unlock first. */
    private fun openGlimpse(preview: GlimpsePreview) {
        glimpseCard?.hide()
        val intent = preview.contentIntent
        GlimpseListenerService.onCardOpened(preview, cancelIfAutoCancel = intent != null)
        if (intent == null) return
        try {
            // The card is our visible window, so the system lets this start the app.
            val options = if (Build.VERSION.SDK_INT >= 36) {
                ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_IF_VISIBLE,
                ).toBundle()
            } else if (Build.VERSION.SDK_INT >= 34) {
                @Suppress("DEPRECATION")
                ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
                ).toBundle()
            } else {
                null
            }
            intent.send(this, 0, null, null, null, null, options)
            Log.i(TAG, "Glimpse: opened notification from ${preview.packageName}")
        } catch (e: PendingIntent.CanceledException) {
            Log.w(TAG, "Glimpse: the notification can no longer be opened", e)
        } catch (e: RuntimeException) {
            Log.w(TAG, "Glimpse: could not open notification", e)
        }
    }

    private fun perform(entry: MenuEntry) {
        if (runner?.run(entry) == false) Log.w(TAG, "System refused ${entry.token}")
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        menu?.dismiss()
        orb?.onScreenChanged()
        volumeButtons?.onScreenChanged()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Remember whether System UI (notification shade / Quick Settings) is in front. Our own
        // overlays also send events; they say nothing about what is underneath, so skip them.
        val pkg = event?.packageName?.toString()
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && pkg != null && pkg != packageName) {
            systemUiInFront = pkg == SYSTEM_UI
            // The shade, system dialogs and the keyboard sit on top of an app without leaving it,
            // so they don't change "Hide in apps"; any real app (or the home screen) does.
            if (pkg != SYSTEM_UI && pkg != ANDROID && pkg != currentKeyboard()) {
                frontApp = pkg
                updateHiddenInApp()
            }
        }
        // Backup for a missed USER_PRESENT: any window change after unlocking brings the orb back.
        if (hiddenForLockScreen && !isKeyguardLocked()) setLockScreenHidden(false)
    }

    /** Hides the orb (and, if chosen, the volume bar) while an app from "Hide in apps" is in front. */
    private fun updateHiddenInApp() {
        val hide = frontApp != null && frontApp in config.hideInApps
        if (hide != hiddenInApp) {
            hiddenInApp = hide
            if (hide) menu?.dismiss()
            Log.d(TAG, "Hide in apps: ${if (hide) "hidden in $frontApp" else "shown"}")
        }
        applyOrbVisibility()
    }

    private fun currentKeyboard(): String? =
        Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            ?.substringBefore('/')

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
        if (current?.get() === this) current = null
        handler.removeCallbacksAndMessages(null)
        if (receiverRegistered) {
            unregisterReceiver(screenStateReceiver)
            receiverRegistered = false
            OrbSettings.unregisterListener(this, settingsListener)
        }
        glimpseCard?.hide(animate = false)
        glimpseCard = null
        runner?.stop()
        runner = null
        menu?.dismiss()
        orb?.remove()
        volumeButtons?.remove()
        volumeButtons = null
        menu = null
        orb = null
    }

    companion object {
        private const val TAG = "OrbitTouch"
        private const val SYSTEM_UI = "com.android.systemui"
        private const val ANDROID = "android"

        /** The running service, if any. Used by Glimpse to switch the screen off again. */
        @Volatile private var current: WeakReference<OrbitAccessibilityService>? = null

        /** True while the service is connected (same process as everything else). */
        val isRunning: Boolean get() = current?.get() != null

        /** Locks the phone and turns the screen off. False if the service isn't running. */
        fun lockScreenNow(): Boolean =
            current?.get()?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) ?: false

        /** Shows (or updates) the Glimpse card. False if the service isn't running. Main thread. */
        fun showGlimpseCard(preview: GlimpsePreview, icon: Drawable?): Boolean {
            val card = current?.get()?.glimpseCard ?: return false
            card.show(preview, icon)
            return card.isShowing
        }

        fun hideGlimpseCard() {
            current?.get()?.glimpseCard?.hide()
        }
    }
}
