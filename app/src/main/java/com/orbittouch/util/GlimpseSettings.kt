package com.orbittouch.util

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import java.util.Calendar

/** Glimpse settings: wake the screen when a notification arrives. */
data class GlimpseConfig(
    val enabled: Boolean,
    /** Every app may wake the screen (also ones installed later); [apps] is then ignored. */
    val allApps: Boolean,
    /** Packages allowed to wake the screen. Empty = none. */
    val apps: Set<String>,
    /** How long the lock screen stays lit before it is switched off again.
     *  0 = don't switch it off; the phone's own screen timeout decides. */
    val screenOnSeconds: Int,
    val quietEnabled: Boolean,
    /** Minutes after midnight. Start after end means the quiet time runs past midnight. */
    val quietStartMin: Int,
    val quietEndMin: Int,
    val followDnd: Boolean,
    /** Read the proximity sensor first and don't wake if it's covered (pocket, bag, face down). */
    val pocketMode: Boolean,
    /** Show the notification on a card at the top of the lock screen. */
    val previewCard: Boolean,
    /** The card shows only the app name, not the title and message. */
    val previewHideText: Boolean,
) {
    fun allows(pkg: String): Boolean = allApps || pkg in apps

    fun isQuietNow(now: Calendar = Calendar.getInstance()): Boolean {
        if (!quietEnabled || quietStartMin == quietEndMin) return false
        val m = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        return if (quietStartMin < quietEndMin) m in quietStartMin until quietEndMin
        else m >= quietStartMin || m < quietEndMin
    }
}

/** Stored in the same SharedPreferences file as the orb settings, so one listener sees both. */
object GlimpseSettings {

    private const val PREFS_NAME = "orbit_settings"
    const val KEY_ENABLED = "glimpse_enabled"
    const val KEY_APPS = "glimpse_apps"
    const val KEY_ALL_APPS = "glimpse_all_apps"
    const val KEY_SCREEN_ON_S = "glimpse_screen_on_s"
    const val KEY_QUIET = "glimpse_quiet"
    const val KEY_QUIET_START = "glimpse_quiet_start"
    const val KEY_QUIET_END = "glimpse_quiet_end"
    const val KEY_FOLLOW_DND = "glimpse_follow_dnd"
    const val KEY_POCKET = "glimpse_pocket"
    const val KEY_PREVIEW = "glimpse_preview"
    const val KEY_PREVIEW_HIDE_TEXT = "glimpse_preview_hide_text"

    val SCREEN_ON_S_RANGE = 0..10

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(context: Context): GlimpseConfig {
        val p = prefs(context)
        return GlimpseConfig(
            enabled = p.getBoolean(KEY_ENABLED, false),
            allApps = p.getBoolean(KEY_ALL_APPS, false),
            apps = p.getStringSet(KEY_APPS, emptySet()).orEmpty().toSet(),
            screenOnSeconds = p.getInt(KEY_SCREEN_ON_S, 5).coerceIn(SCREEN_ON_S_RANGE),
            quietEnabled = p.getBoolean(KEY_QUIET, false),
            quietStartMin = p.getInt(KEY_QUIET_START, 22 * 60),
            quietEndMin = p.getInt(KEY_QUIET_END, 7 * 60),
            followDnd = p.getBoolean(KEY_FOLLOW_DND, true),
            pocketMode = p.getBoolean(KEY_POCKET, true),
            previewCard = p.getBoolean(KEY_PREVIEW, true),
            previewHideText = p.getBoolean(KEY_PREVIEW_HIDE_TEXT, false),
        )
    }

    fun setEnabled(context: Context, on: Boolean) =
        prefs(context).edit { putBoolean(KEY_ENABLED, on) }

    fun setAppAllowed(context: Context, pkg: String, allowed: Boolean) {
        val current = load(context).apps
        prefs(context).edit { putStringSet(KEY_APPS, if (allowed) current + pkg else current - pkg) }
    }

    /** The "All apps" switch. Switching it off by hand unticks every app, so you start fresh. */
    fun setAllApps(context: Context, on: Boolean) =
        prefs(context).edit {
            putBoolean(KEY_ALL_APPS, on)
            if (!on) putStringSet(KEY_APPS, emptySet())
        }

    /** Turns "All apps" off and keeps exactly [apps] chosen, in one save. */
    fun setChosenApps(context: Context, apps: Set<String>) =
        prefs(context).edit {
            putBoolean(KEY_ALL_APPS, false)
            putStringSet(KEY_APPS, apps)
        }

    fun setScreenOnSeconds(context: Context, s: Int) =
        prefs(context).edit { putInt(KEY_SCREEN_ON_S, s.coerceIn(SCREEN_ON_S_RANGE)) }

    fun setQuietEnabled(context: Context, on: Boolean) =
        prefs(context).edit { putBoolean(KEY_QUIET, on) }

    fun setQuietStart(context: Context, minutes: Int) =
        prefs(context).edit { putInt(KEY_QUIET_START, minutes.coerceIn(0, 24 * 60 - 1)) }

    fun setQuietEnd(context: Context, minutes: Int) =
        prefs(context).edit { putInt(KEY_QUIET_END, minutes.coerceIn(0, 24 * 60 - 1)) }

    fun setPocketMode(context: Context, on: Boolean) =
        prefs(context).edit { putBoolean(KEY_POCKET, on) }

    fun setPreviewCard(context: Context, on: Boolean) =
        prefs(context).edit { putBoolean(KEY_PREVIEW, on) }

    fun setPreviewHideText(context: Context, on: Boolean) =
        prefs(context).edit { putBoolean(KEY_PREVIEW_HIDE_TEXT, on) }

    fun setFollowDnd(context: Context, on: Boolean) =
        prefs(context).edit { putBoolean(KEY_FOLLOW_DND, on) }
}
