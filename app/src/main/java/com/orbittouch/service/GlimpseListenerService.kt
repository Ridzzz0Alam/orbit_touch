package com.orbittouch.service

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.content.ContextCompat
import com.orbittouch.WakeActivity
import com.orbittouch.overlay.GlimpsePreview
import com.orbittouch.util.GlimpseConfig
import com.orbittouch.util.GlimpseSettings
import com.orbittouch.util.Watchdog
import java.lang.ref.WeakReference

/**
 * Glimpse: when a notification from a chosen app arrives while the screen is off, light up the
 * lock screen for a few seconds, then switch it off again. Purely event-driven: nothing runs
 * between notifications, and nothing at all while Glimpse is switched off.
 */
class GlimpseListenerService : NotificationListenerService() {

    private val handler = Handler(Looper.getMainLooper())

    /** Notifications already seen, so updates marked "alert only once" don't wake again. */
    private val seenKeys = LinkedHashSet<String>()

    private var offPending = false
    /** The screen is on because Glimpse turned it on (not because the user is using the phone). */
    private var litByGlimpse = false
    /** Elapsed realtime of the last WakeActivity launch, to coalesce rapid bursts. */
    private var lastWakeAt = 0L

    private val screenOff = Runnable {
        offPending = false
        val power = getSystemService(PowerManager::class.java)
        val keyguard = getSystemService(KeyguardManager::class.java)
        val audio = getSystemService(AudioManager::class.java)
        // Only switch off if nobody has unlocked the phone and no call is ringing/active.
        if (power.isInteractive && keyguard.isKeyguardLocked && audio.mode == AudioManager.MODE_NORMAL) {
            val done = OrbitAccessibilityService.lockScreenNow()
            Log.i(TAG, if (done) "Glimpse: screen off again" else "Glimpse: could not switch screen off (service off)")
        }
    }

    /** The user pressed power or unlocked: they're in charge now, so drop the pending switch-off. */
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            handler.removeCallbacks(screenOff)
            offPending = false
            litByGlimpse = false
            lastWakeAt = 0L
            cardKey = null
            if (intent.action == Intent.ACTION_USER_PRESENT) {
                cancelPocketCheck()
            }
        }
    }
    private var receiverRegistered = false

    // ---- Watchdog (Phase 4) ----
    // This listener is a second service Android keeps running, so it can notice when the
    // accessibility service is switched off, and warn, even though that service is gone.

    private val watchdogCheck = Runnable { Watchdog.check(this, allowNotRunning = true) }

    private val accessibilityObserver = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean) {
            Watchdog.check(this@GlimpseListenerService, allowNotRunning = false)
            // Switched on again: give Android a moment to connect it, then make sure it did.
            handler.removeCallbacks(watchdogCheck)
            handler.postDelayed(watchdogCheck, Watchdog.CONNECT_GRACE_MS)
        }
    }
    private var observerRegistered = false

    override fun onListenerConnected() {
        super.onListenerConnected()
        current = WeakReference(this)
        if (!observerRegistered) {
            contentResolver.registerContentObserver(
                Settings.Secure.getUriFor(Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES),
                false,
                accessibilityObserver,
            )
            observerRegistered = true
        }
        // Right after boot or an update the service may still be connecting.
        Watchdog.check(this, allowNotRunning = false)
        handler.postDelayed(watchdogCheck, Watchdog.CONNECT_GRACE_MS)
        // Seed with already-active notifications so silent updates to pre-existing ones don't wake.
        seenKeys.clear()
        runCatching {
            activeNotifications?.takeLast(MAX_SEEN_KEYS)?.forEach { seenKeys.add(it.key) }
        }
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            // Protected system broadcasts; EXPORTED so SystemUI's USER_PRESENT gets through (see
            // OrbitAccessibilityService for the Android 12 detail).
            ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
            receiverRegistered = true
        }
        Log.i(TAG, "Glimpse: notification listener connected")
    }

    override fun onListenerDisconnected() {
        cleanup()
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        cleanup()
        super.onDestroy()
    }

    private fun cleanup() {
        if (current?.get() === this) current = null
        if (observerRegistered) {
            contentResolver.unregisterContentObserver(accessibilityObserver)
            observerRegistered = false
        }
        cancelPocketCheck()
        handler.removeCallbacksAndMessages(null)
        seenKeys.clear()
        offPending = false
        litByGlimpse = false
        lastWakeAt = 0L
        cardKey = null
        if (receiverRegistered) {
            unregisterReceiver(screenReceiver)
            receiverRegistered = false
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        seenKeys.remove(sbn.key)
        // Read or dismissed elsewhere (e.g. on another device): take the card away too.
        if (sbn.key == cardKey) {
            cardKey = null
            OrbitAccessibilityService.hideGlimpseCard()
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification, rankingMap: RankingMap?) {
        val config = GlimpseSettings.load(this)
        if (!config.enabled || sbn.packageName == packageName || !config.allows(sbn.packageName)) return
        // When "All apps" is on, skip non-launchable system packages (android, SystemUI, etc.).
        if (config.allApps && packageManager.getLaunchIntentForPackage(sbn.packageName) == null) {
            Log.d(TAG, "Glimpse: skipping non-launchable system package ${sbn.packageName}")
            return
        }

        val n = sbn.notification
        val firstTime = seenKeys.add(sbn.key)
        if (seenKeys.size > MAX_SEEN_KEYS) seenKeys.remove(seenKeys.first())

        val reason = when {
            !sbn.isClearable || n.flags and Notification.FLAG_ONGOING_EVENT != 0 -> "ongoing"
            n.flags and Notification.FLAG_GROUP_SUMMARY != 0 -> "group summary"
            !firstTime && n.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0 -> "silent update"
            else -> null
        } ?: rankingReason(sbn, rankingMap, config.followDnd)
            ?: if (config.isQuietNow()) "quiet hours" else null

        if (reason == null && getSystemService(PowerManager::class.java).isInteractive) {
            // Only act if the phone is still locked; never pop up a lock-screen card while unlocked.
            if (getSystemService(KeyguardManager::class.java).isKeyguardLocked) {
                if (litByGlimpse && offPending && config.screenOnSeconds > 0) {
                    armScreenOff(config.screenOnSeconds)
                }
                showCard(sbn, config)
            }
            Log.d(TAG, "Glimpse: screen already on for ${sbn.packageName}")
            return
        }
        if (reason != null) {
            Log.d(TAG, "Glimpse: not waking for ${sbn.packageName} ($reason)")
            return
        }
        if (config.pocketMode) {
            // Several notifications during one check: the newest one wins.
            pendingPocket = sbn
            if (pocketCheck == null) startPocketCheck()
        } else {
            wakeFor(sbn, config)
        }
    }

    private fun wakeFor(sbn: StatusBarNotification, config: GlimpseConfig) {
        if (wake(sbn.packageName, config.screenOnSeconds)) showCard(sbn, config)
    }

    // ---- Pocket mode ----

    private var pendingPocket: StatusBarNotification? = null
    private var pocketCheck: SensorEventListener? = null
    private val pocketTimeout = Runnable { finishPocketCheck(covered = null) }

    private fun cancelPocketCheck() {
        handler.removeCallbacks(pocketTimeout)
        pocketCheck?.let { getSystemService(SensorManager::class.java).unregisterListener(it) }
        pocketCheck = null
        pendingPocket = null
    }

    /**
     * Reads the proximity sensor once (it's off the rest of the time). Covered = in a pocket, a bag
     * or face down: don't wake. No answer within a moment: wake anyway, better than missing it.
     */
    private fun startPocketCheck() {
        val sm = getSystemService(SensorManager::class.java)
        val sensor = sm.getDefaultSensor(Sensor.TYPE_PROXIMITY, true)
            ?: sm.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        if (sensor == null) {
            Log.d(TAG, "Glimpse: no proximity sensor, pocket mode skipped")
            finishPocketCheck(covered = null)
            return
        }
        val nearBelow = sensor.maximumRange.coerceAtMost(NEAR_CM)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val cm = event.values.firstOrNull() ?: return
                Log.d(TAG, "Glimpse: proximity ${cm}cm (max ${sensor.maximumRange}, wake-up ${sensor.isWakeUpSensor})")
                finishPocketCheck(covered = cm < nearBelow)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        pocketCheck = listener
        if (!sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_FASTEST, handler)) {
            pocketCheck = null
            finishPocketCheck(covered = null)
            return
        }
        handler.postDelayed(pocketTimeout, POCKET_TIMEOUT_MS)
    }

    private fun finishPocketCheck(covered: Boolean?) {
        val sbn = pendingPocket
        cancelPocketCheck()
        if (sbn == null) return
        if (covered == true) {
            Log.i(TAG, "Glimpse: sensor covered (pocket), not waking for ${sbn.packageName}")
            return
        }
        if (covered == null) {
            Log.d(TAG, "Glimpse: no proximity reading in time, waking anyway")
        }
        // Re-check state in case the user turned Glimpse off or unlocked during the sensor wait.
        val config = GlimpseSettings.load(this)
        if (!config.enabled || !config.allows(sbn.packageName)) return
        val power = getSystemService(PowerManager::class.java)
        val keyguard = getSystemService(KeyguardManager::class.java)
        if (power.isInteractive) {
            if (keyguard.isKeyguardLocked) {
                if (litByGlimpse && offPending && config.screenOnSeconds > 0) {
                    armScreenOff(config.screenOnSeconds)
                }
                showCard(sbn, config)
            }
            return
        }
        wakeFor(sbn, config)
    }

    // ---- Preview card ----

    private var cardKey: String? = null

    private fun showCard(sbn: StatusBarNotification, config: GlimpseConfig) {
        if (!config.previewCard) return
        val n = sbn.notification
        val pm = packageManager
        val label = runCatching {
            pm.getApplicationLabel(pm.getApplicationInfo(sbn.packageName, 0)).toString()
        }.getOrDefault(sbn.packageName)
        val extras = n.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()
        // The notification is only shown on the card; nothing is saved or sent anywhere.
        val preview = GlimpsePreview(
            key = sbn.key,
            packageName = sbn.packageName,
            appLabel = label,
            title = if (config.previewHideText) null else title,
            text = if (config.previewHideText) "New notification" else text,
            postTime = sbn.postTime,
            contentIntent = n.contentIntent,
            autoCancel = n.flags and Notification.FLAG_AUTO_CANCEL != 0,
        )
        val icon = runCatching { pm.getApplicationIcon(sbn.packageName) }.getOrNull()
        if (OrbitAccessibilityService.showGlimpseCard(preview, icon)) cardKey = sbn.key
    }

    /** Silent notifications and (if wanted) ones that Do Not Disturb holds back don't wake. */
    private fun rankingReason(sbn: StatusBarNotification, map: RankingMap?, followDnd: Boolean): String? {
        val ranking = Ranking()
        if (map == null || !map.getRanking(sbn.key, ranking)) return null
        return when {
            ranking.importance < NotificationManager.IMPORTANCE_DEFAULT -> "silent"
            ranking.isSuspended -> "app paused"
            followDnd && !ranking.matchesInterruptionFilter() -> "Do Not Disturb"
            else -> null
        }
    }

    /** True if the screen-on screen could be started (or was just started for a burst). */
    private fun wake(pkg: String, seconds: Int): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (litByGlimpse && now - lastWakeAt < WAKE_DEBOUNCE_MS) {
            if (seconds > 0) armScreenOff(seconds)
            Log.d(TAG, "Glimpse: wake already in flight for $pkg")
            return true
        }
        try {
            startActivity(
                Intent(this, WakeActivity::class.java).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS,
                ),
            )
        } catch (e: RuntimeException) {
            Log.w(TAG, "Glimpse: could not wake the screen", e)
            return false
        }
        lastWakeAt = now
        litByGlimpse = true
        if (seconds > 0) {
            armScreenOff(seconds)
            Log.i(TAG, "Glimpse: woke screen for $pkg, off again in $seconds s")
        } else {
            Log.i(TAG, "Glimpse: woke screen for $pkg, the phone's own timeout switches it off")
        }
        return true
    }

    private fun armScreenOff(seconds: Int) {
        handler.removeCallbacks(screenOff)
        handler.postDelayed(screenOff, seconds * 1000L)
        offPending = true
    }

    /** The card was tapped: let the user unlock in peace, and clear the notification if it asks for that. */
    private fun cardOpened(preview: GlimpsePreview, cancelIfAutoCancel: Boolean) {
        handler.removeCallbacks(screenOff)
        offPending = false
        cardKey = null
        if (cancelIfAutoCancel && preview.autoCancel) runCatching { cancelNotification(preview.key) }
    }

    private fun cardDismissed() {
        cardKey = null
    }

    /** Expanding the card gives the user enough time to read; collapsing restores the normal timer. */
    private fun cardInteracted(expanded: Boolean) {
        if (!litByGlimpse || !offPending) return
        val seconds = GlimpseSettings.load(this).screenOnSeconds
        if (seconds > 0) {
            armScreenOff(if (expanded) seconds.coerceAtLeast(EXPAND_MIN_SECONDS) else seconds)
        }
    }

    companion object {
        private const val TAG = "OrbitTouch"
        private const val MAX_SEEN_KEYS = 200
        private const val NEAR_CM = 5f
        private const val POCKET_TIMEOUT_MS = 700L
        private const val WAKE_DEBOUNCE_MS = 1_500L
        private const val EXPAND_MIN_SECONDS = 8

        @Volatile private var current: WeakReference<GlimpseListenerService>? = null

        fun onCardOpened(preview: GlimpsePreview, cancelIfAutoCancel: Boolean = true) {
            current?.get()?.cardOpened(preview, cancelIfAutoCancel)
        }

        fun onCardDismissed() {
            current?.get()?.cardDismissed()
        }

        fun onCardInteracted(expanded: Boolean) {
            current?.get()?.cardInteracted(expanded)
        }
    }
}
