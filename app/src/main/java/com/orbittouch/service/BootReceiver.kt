package com.orbittouch.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.orbittouch.util.Watchdog

/**
 * Runs once after a reboot and after each update of the app. If the accessibility service is off,
 * the watchdog warns straight away. (If it's on but never connects, the Glimpse listener, which
 * also starts at boot, warns a little later.)
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return
        Log.i("OrbitTouch", "Watchdog: ${intent.action?.substringAfterLast('.')}, checking the service")
        Watchdog.check(context, allowNotRunning = false)
    }
}
