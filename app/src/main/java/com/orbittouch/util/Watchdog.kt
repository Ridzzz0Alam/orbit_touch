package com.orbittouch.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.orbittouch.R
import com.orbittouch.service.OrbitAccessibilityService

/**
 * Staying alive: warns with a notification when Orbit Touch's accessibility service is off, or is
 * switched on but never connected (e.g. stuck after an update). Android doesn't let an app turn
 * its own accessibility service back on, so the warning opens the switch. Only ever reacts to
 * events (setting changed, boot, update, Glimpse listener connected); nothing polls.
 */
object Watchdog {

    private const val TAG = "OrbitTouch"
    private const val CHANNEL_ID = "service_status"
    private const val NOTIFICATION_ID = 1001

    /** How long Android gets to connect the service after boot, an update or switching it on. */
    const val CONNECT_GRACE_MS = 15_000L

    enum class Problem { OFF, NOT_RUNNING }

    /** What's wrong right now, if anything. */
    fun problem(context: Context): Problem? = when {
        !SetupChecks.isAccessibilityEnabled(context) -> Problem.OFF
        !OrbitAccessibilityService.isRunning -> Problem.NOT_RUNNING
        else -> null
    }

    /** Checks and shows or clears the warning. [allowNotRunning] = false right after a change, when
     *  the service may simply not have connected yet. */
    fun check(context: Context, allowNotRunning: Boolean) {
        val p = problem(context)
        when {
            p == Problem.OFF -> warn(context, p)
            p == Problem.NOT_RUNNING && allowNotRunning -> warn(context, p)
            p == null -> clear(context)
        }
    }

    fun clear(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    private fun warn(context: Context, problem: Problem) {
        if (!OrbSettings.load(context).watchdogEnabled) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "Watchdog: service ${problem.name}, but notifications aren't allowed")
            return
        }
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context,
            0,
            SetupChecks.accessibilitySettingsIntent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val (title, text) = when (problem) {
            Problem.OFF -> "Orbit Touch is off" to
                "The orb is gone because its accessibility service was switched off. Tap to turn it back on."
            Problem.NOT_RUNNING -> "Orbit Touch isn't running" to
                "Its accessibility service is on but didn't start. Tap, then turn Orbit Touch off and on again."
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_orb)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            Log.i(TAG, "Watchdog: warned, service ${problem.name}")
        } catch (e: SecurityException) {
            Log.w(TAG, "Watchdog: could not post the warning", e)
        }
    }

    private fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Service status", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Warns you when Orbit Touch's accessibility service stops, so the orb doesn't just vanish."
            },
        )
    }
}
