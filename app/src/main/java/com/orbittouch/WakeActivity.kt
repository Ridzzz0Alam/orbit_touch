package com.orbittouch

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper

/**
 * Invisible screen used by Glimpse to light up the lock screen. Showing an activity that asks to
 * turn the screen on is Android's supported way to do this (no wake lock needed). It closes
 * itself straight away; the lock screen underneath stays lit until Glimpse switches it off.
 */
class WakeActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
    }

    override fun onResume() {
        super.onResume()
        // Give the system a moment to turn the screen on before getting out of the way.
        handler.postDelayed({ finish() }, FINISH_DELAY_MS)
    }

    override fun onPause() {
        // Anything that covers this screen (unlocking, a call) means it's done its job.
        handler.removeCallbacksAndMessages(null)
        finish()
        super.onPause()
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    private companion object {
        const val FINISH_DELAY_MS = 600L
    }
}
