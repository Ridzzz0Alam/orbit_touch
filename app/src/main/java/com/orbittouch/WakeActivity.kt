package com.orbittouch

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager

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
        // Let lock-screen touches pass straight through while this invisible window is alive.
        window.addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)
    }

    override fun onResume() {
        super.onResume()
        // Give the system a moment to turn the screen on before getting out of the way.
        handler.postDelayed({ finishAndRemoveTask() }, FINISH_DELAY_MS)
    }

    override fun onPause() {
        // Anything that covers this screen (unlocking, a call) means it's done its job.
        handler.removeCallbacksAndMessages(null)
        finishAndRemoveTask()
        super.onPause()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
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
