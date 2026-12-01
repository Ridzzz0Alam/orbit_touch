package com.orbittouch.actions

import android.accessibilityservice.AccessibilityService
import android.media.AudioManager

/**
 * Every action the orb menu can trigger.
 * [pathData] is a 24x24 vector path (Material-style) drawn by GlyphDrawable,
 * so no drawable XML files are needed for the menu icons.
 */
enum class OrbAction(val label: String, val pathData: String) {
    NOTIFICATIONS(
        "Notifications",
        "M12,22c1.1,0 2,-0.9 2,-2h-4c0,1.1 0.89,2 2,2zM18,16v-5c0,-3.07 -1.64,-5.64 -4.5,-6.32V4c0,-0.83 -0.67,-1.5 -1.5,-1.5s-1.5,0.67 -1.5,1.5v0.68C7.63,5.36 6,7.92 6,11v5l-2,2v1h16v-1l-2,-2z"
    ),
    QUICK_SETTINGS(
        "Control\nCenter",
        "M17,7H7c-2.76,0 -5,2.24 -5,5s2.24,5 5,5h10c2.76,0 5,-2.24 5,-5s-2.24,-5 -5,-5zM17,15c-1.66,0 -3,-1.34 -3,-3s1.34,-3 3,-3 3,1.34 3,3 -1.34,3 -3,3z"
    ),
    SCREENSHOT(
        "Screenshot",
        "M3,3h6v2H5v4H3zM15,3h6v6h-2V5h-4zM3,15h2v4h4v2H3zM19,15h2v6h-6v-2h4z"
    ),
    BACK(
        "Back",
        "M20,11H7.83l5.59,-5.59L12,4l-8,8 8,8 1.41,-1.41L7.83,13H20v-2z"
    ),
    HOME(
        "Home",
        "M10,20v-6h4v6h5v-8h3L12,3 2,12h3v8z"
    ),
    RECENTS(
        "Recents",
        "M3,5h13v14H3zM18,7h3v10h-3z"
    ),
    LOCK_SCREEN(
        "Lock",
        "M18,8h-1V6c0,-2.76 -2.24,-5 -5,-5S7,3.24 7,6v2H6c-1.1,0 -2,0.9 -2,2v10c0,1.1 0.9,2 2,2h12c1.1,0 2,-0.9 2,-2V10c0,-1.1 -0.9,-2 -2,-2zM12,17c-1.1,0 -2,-0.9 -2,-2s0.9,-2 2,-2 2,0.9 2,2 -0.9,2 -2,2zM15.1,8H8.9V6c0,-1.71 1.39,-3.1 3.1,-3.1 1.71,0 3.1,1.39 3.1,3.1v2z"
    ),
    VOLUME(
        "Volume",
        "M3,9v6h4l5,5V4L7,9H3zM16.5,12c0,-1.77 -1.02,-3.29 -2.5,-4.03v8.05c1.48,-0.73 2.5,-2.25 2.5,-4.02zM14,3.23v2.06c2.89,0.86 5,3.54 5,6.71s-2.11,5.85 -5,6.71v2.06c4.01,-0.91 7,-4.49 7,-8.77s-2.99,-7.86 -7,-8.77z"
    ),
    POWER_MENU(
        "Power",
        "M13,3h-2v10h2V3zM17.83,5.17l-1.42,1.42C17.99,7.86 19,9.81 19,12c0,3.87 -3.13,7 -7,7s-7,-3.13 -7,-7c0,-2.19 1.01,-4.14 2.58,-5.42L6.17,5.17C4.23,6.82 3,9.26 3,12c0,4.97 4.03,9 9,9s9,-4.03 9,-9c0,-2.74 -1.23,-5.18 -3.17,-6.83z"
    );

    /** Runs the action. Returns false if the system refused it. */
    fun perform(service: AccessibilityService): Boolean = when (this) {
        NOTIFICATIONS -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
        QUICK_SETTINGS -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
        SCREENSHOT -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
        BACK -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
        HOME -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
        RECENTS -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
        LOCK_SCREEN -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
        POWER_MENU -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
        VOLUME -> {
            service.getSystemService(AudioManager::class.java).adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                AudioManager.ADJUST_SAME,
                AudioManager.FLAG_SHOW_UI,
            )
            true
        }
    }

    companion object {
        /** 3x3 grid, read left-to-right, top-to-bottom. Home sits in the centre. */
        val MENU_LAYOUT = listOf(
            NOTIFICATIONS, QUICK_SETTINGS, SCREENSHOT,
            BACK, HOME, RECENTS,
            LOCK_SCREEN, VOLUME, POWER_MENU,
        )
    }
}
