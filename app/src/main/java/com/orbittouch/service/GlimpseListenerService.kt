package com.orbittouch.service

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.content.ContextCompat
import com.orbittouch.WakeActivity
import com.orbittouch.util.GlimpseSettings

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

    private val screenOff = Runnable {
        offPending = false
        val power = getSystemService(PowerManager::class.java)
        val keyguard = getSystemService(KeyguardManager::class.java)
        // Only switch off if nobody has unlocked the phone in the meantime.
        if (power.isInteractive && keyguard.isKeyguardLocked) {
            val done = OrbitAccessibilityService.lockScreenNow()
            Log.i(TAG, if (done) "Glimpse: screen off again" else "Glimpse: could not switch screen off (service off)")
        }
    }

    /** The user pressed power or unlocked: they're in charge now, so drop the pending switch-off. */
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            handler.removeCallbacks(screenOff)
            offPending = false
        }
    }
    private var receiverRegistered = false

    override fun onListenerConnected() {
        super.onListenerConnected()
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
        handler.removeCallbacksAndMessages(null)
        offPending = false
        if (receiverRegistered) {
            unregisterReceiver(screenReceiver)
            receiverRegistered = false
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        seenKeys.remove(sbn.key)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification, rankingMap: RankingMap?) {
        val config = GlimpseSettings.load(this)
        if (!config.enabled || sbn.packageName == packageName || !config.allows(sbn.packageName)) return

        val n = sbn.notification
        val firstTime = seenKeys.add(sbn.key)
        if (seenKeys.size > 200) seenKeys.remove(seenKeys.first())

        val reason = when {
            !sbn.isClearable || n.flags and Notification.FLAG_ONGOING_EVENT != 0 -> "ongoing"
            n.flags and Notification.FLAG_GROUP_SUMMARY != 0 -> "group summary"
            !firstTime && n.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0 -> "silent update"
            else -> null
        } ?: rankingReason(sbn, rankingMap, config.followDnd)
            ?: if (config.isQuietNow()) "quiet hours" else null

        if (reason == null && getSystemService(PowerManager::class.java).isInteractive) {
            // Already lit by an earlier Glimpse: keep it on a little longer for the new one.
            if (offPending && config.screenOnSeconds > 0) armScreenOff(config.screenOnSeconds)
            Log.d(TAG, "Glimpse: screen already on for ${sbn.packageName}")
            return
        }
        if (reason != null) {
            Log.d(TAG, "Glimpse: not waking for ${sbn.packageName} ($reason)")
            return
        }
        wake(sbn.packageName, config.screenOnSeconds)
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

    private fun wake(pkg: String, seconds: Int) {
        try {
            startActivity(
                Intent(this, WakeActivity::class.java).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS,
                ),
            )
        } catch (e: RuntimeException) {
            Log.w(TAG, "Glimpse: could not wake the screen", e)
            return
        }
        if (seconds > 0) {
            armScreenOff(seconds)
            Log.i(TAG, "Glimpse: woke screen for $pkg, off again in $seconds s")
        } else {
            Log.i(TAG, "Glimpse: woke screen for $pkg, the phone's own timeout switches it off")
        }
    }

    private fun armScreenOff(seconds: Int) {
        handler.removeCallbacks(screenOff)
        handler.postDelayed(screenOff, seconds * 1000L)
        offPending = true
    }

    companion object {
        private const val TAG = "OrbitTouch"
    }
}
