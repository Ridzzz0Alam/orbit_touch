package com.orbittouch.util

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.orbittouch.actions.MenuEntry
import com.orbittouch.actions.OrbAction

/** Everything the user can change, read in one go. */
data class OrbConfig(
    val orbEnabled: Boolean,
    val menu: List<MenuEntry>,
    val singleTap: MenuEntry,
    val doubleTap: MenuEntry,
    val longPress: MenuEntry,
    val doubleTapWindowMs: Long,
    val orbSizeDp: Int,
    val idleAlpha: Float,
    val fadeDelayMs: Long,
    val volumeButtonsEnabled: Boolean,
    /** The Quick Settings tile hid everything (orb and volume bar) without changing their switches. */
    val hiddenByTile: Boolean,
    /** Warn with a notification when the accessibility service stops (Phase 4). */
    val watchdogEnabled: Boolean,
    /** Phase 5: apps in which the orb gets out of the way. */
    val hideInApps: Set<String>,
    /** Whether the volume bar hides in those apps too. */
    val hideVolumeInApps: Boolean,
)

/**
 * User settings, stored in SharedPreferences. The activity, the accessibility service and the
 * Quick Settings tile run in the same process and share one in-memory SharedPreferences instance,
 * so the service's change listener sees edits immediately.
 */
object OrbSettings {

    private const val PREFS_NAME = "orbit_settings"
    private const val KEY_MENU_LEGACY = "menu_layout" // v1: comma-separated OrbAction names
    const val KEY_MENU = "menu_items"
    const val KEY_ORB_ENABLED = "orb_enabled"
    const val KEY_SINGLE_TAP = "tap_single"
    const val KEY_DOUBLE_TAP = "tap_double"
    const val KEY_LONG_PRESS = "tap_long"
    const val KEY_DOUBLE_TAP_MS = "double_tap_ms"
    const val KEY_ORB_SIZE_DP = "orb_size_dp"
    const val KEY_IDLE_ALPHA = "idle_alpha"
    const val KEY_FADE_DELAY_MS = "fade_delay_ms"
    const val KEY_VOLUME_BUTTONS = "volume_buttons_enabled"
    const val KEY_HIDDEN_BY_TILE = "hidden_by_tile"
    const val KEY_WATCHDOG = "watchdog_enabled"
    const val KEY_HIDE_IN_APPS = "hide_in_apps"
    const val KEY_HIDE_VOLUME_IN_APPS = "hide_volume_in_apps"
    private const val KEY_ASKED_NOTIFICATIONS = "asked_notifications"
    /** No longer used (the grid style was removed in 0.6.0); cleared on the next menu save. */
    private const val KEY_MENU_RADIAL = "menu_radial"
    private const val KEY_VOLUME_ON_RIGHT = "volume_buttons_on_right"
    private const val KEY_VOLUME_Y = "volume_buttons_y"
    private const val KEY_ORB_ON_RIGHT = "orb_on_right"
    private const val KEY_ORB_Y = "orb_y"

    const val MIN_MENU_ITEMS = 1
    const val MAX_MENU_ITEMS = 12
    val DOUBLE_TAP_MS_RANGE = 120L..400L
    val ORB_SIZE_DP_RANGE = 40..80
    val IDLE_ALPHA_RANGE = 0.1f..1f
    val FADE_DELAY_MS_RANGE = 1000L..10000L

    private val DEFAULT_SINGLE = MenuEntry.Action(OrbAction.OPEN_MENU)
    private val DEFAULT_DOUBLE = MenuEntry.Action(OrbAction.LOCK_SCREEN)
    private val DEFAULT_LONG = MenuEntry.NONE
    val DEFAULT_MENU: List<MenuEntry> = OrbAction.MENU_LAYOUT.map { MenuEntry.Action(it) }

    /** Keys whose change affects the orb's look or touch handling. */
    val ORB_KEYS = setOf(
        KEY_SINGLE_TAP, KEY_DOUBLE_TAP, KEY_LONG_PRESS, KEY_DOUBLE_TAP_MS,
        KEY_ORB_SIZE_DP, KEY_IDLE_ALPHA, KEY_FADE_DELAY_MS,
    )

    /** Written on every drop; not part of [OrbConfig], so nothing needs reloading. */
    val POSITION_KEYS = setOf(KEY_ORB_ON_RIGHT, KEY_ORB_Y, KEY_VOLUME_ON_RIGHT, KEY_VOLUME_Y)

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(context: Context): OrbConfig {
        val p = prefs(context)
        return OrbConfig(
            orbEnabled = p.getBoolean(KEY_ORB_ENABLED, true),
            menu = menuLayout(context),
            singleTap = entry(p, KEY_SINGLE_TAP, DEFAULT_SINGLE),
            doubleTap = entry(p, KEY_DOUBLE_TAP, DEFAULT_DOUBLE),
            longPress = entry(p, KEY_LONG_PRESS, DEFAULT_LONG),
            doubleTapWindowMs = p.getLong(KEY_DOUBLE_TAP_MS, 200L).coerceIn(DOUBLE_TAP_MS_RANGE),
            orbSizeDp = p.getInt(KEY_ORB_SIZE_DP, 56).coerceIn(ORB_SIZE_DP_RANGE),
            idleAlpha = p.getFloat(KEY_IDLE_ALPHA, 0.4f).coerceIn(IDLE_ALPHA_RANGE),
            fadeDelayMs = p.getLong(KEY_FADE_DELAY_MS, 3000L).coerceIn(FADE_DELAY_MS_RANGE),
            volumeButtonsEnabled = p.getBoolean(KEY_VOLUME_BUTTONS, false),
            hiddenByTile = p.getBoolean(KEY_HIDDEN_BY_TILE, false),
            watchdogEnabled = p.getBoolean(KEY_WATCHDOG, true),
            hideInApps = p.getStringSet(KEY_HIDE_IN_APPS, null)?.toSet().orEmpty(),
            hideVolumeInApps = p.getBoolean(KEY_HIDE_VOLUME_IN_APPS, true),
        )
    }

    private fun entry(p: SharedPreferences, key: String, default: MenuEntry): MenuEntry =
        p.getString(key, null)?.let(MenuEntry::parse) ?: default

    // ---- Menu ----

    fun menuLayout(context: Context): List<MenuEntry> {
        val p = prefs(context)
        val raw = p.getString(KEY_MENU, null)
        val parsed = if (raw != null) {
            raw.split('|').mapNotNull(MenuEntry::parse)
        } else {
            // Migrate the v1 format (only built-in actions, comma-separated).
            p.getString(KEY_MENU_LEGACY, null)?.split(',')
                ?.mapNotNull { name -> OrbAction.entries.find { it.name == name } }
                ?.map { MenuEntry.Action(it) }
                .orEmpty()
        }
        return parsed.take(MAX_MENU_ITEMS).ifEmpty { DEFAULT_MENU }
    }

    fun setMenuLayout(context: Context, layout: List<MenuEntry>) {
        val clean = layout.take(MAX_MENU_ITEMS).ifEmpty { DEFAULT_MENU }
        prefs(context).edit {
            putString(KEY_MENU, clean.joinToString("|") { it.token })
            remove(KEY_MENU_RADIAL)
        }
    }

    fun resetMenuLayout(context: Context) {
        prefs(context).edit {
            remove(KEY_MENU)
            remove(KEY_MENU_LEGACY)
            remove(KEY_MENU_RADIAL)
        }
    }

    // ---- Orb ----

    /** The app's own switches: each one only affects its own overlay. Turning one on also undoes
     *  a hide from the Quick Settings tile, otherwise the switch would seem to do nothing. */
    fun setOrbEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit {
            putBoolean(KEY_ORB_ENABLED, enabled)
            if (enabled) putBoolean(KEY_HIDDEN_BY_TILE, false)
        }
    }

    fun setVolumeButtonsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit {
            putBoolean(KEY_VOLUME_BUTTONS, enabled)
            if (enabled) putBoolean(KEY_HIDDEN_BY_TILE, false)
        }
    }

    fun setHideInApps(context: Context, packages: Set<String>) =
        prefs(context).edit { putStringSet(KEY_HIDE_IN_APPS, packages.toSet()) }

    fun setHideInApp(context: Context, pkg: String, hide: Boolean) {
        val now = load(context).hideInApps
        setHideInApps(context, if (hide) now + pkg else now - pkg)
    }

    fun setHideVolumeInApps(context: Context, hide: Boolean) =
        prefs(context).edit { putBoolean(KEY_HIDE_VOLUME_IN_APPS, hide) }

    fun setWatchdogEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit { putBoolean(KEY_WATCHDOG, enabled) }

    /** Whether the notification permission prompt was shown once (Android 13+). */
    fun askedNotifications(context: Context): Boolean = prefs(context).getBoolean(KEY_ASKED_NOTIFICATIONS, false)

    fun setAskedNotifications(context: Context) =
        prefs(context).edit { putBoolean(KEY_ASKED_NOTIFICATIONS, true) }

    /** Quick Settings tile: hides or shows the orb and the volume bar together. */
    fun isHiddenByTile(context: Context): Boolean = prefs(context).getBoolean(KEY_HIDDEN_BY_TILE, false)

    fun setHiddenByTile(context: Context, hidden: Boolean) {
        prefs(context).edit { putBoolean(KEY_HIDDEN_BY_TILE, hidden) }
    }

    /** Where the volume bar was last dropped: right edge or not, and its top in pixels (-1 = never moved). */
    fun volumeButtonsPosition(context: Context): Pair<Boolean, Int> {
        val p = prefs(context)
        return p.getBoolean(KEY_VOLUME_ON_RIGHT, false) to p.getInt(KEY_VOLUME_Y, -1)
    }

    fun setVolumeButtonsPosition(context: Context, onRight: Boolean, y: Int) {
        prefs(context).edit {
            putBoolean(KEY_VOLUME_ON_RIGHT, onRight)
            putInt(KEY_VOLUME_Y, y)
        }
    }

    /** Where the orb was last dropped: right edge or not, and its top in pixels (-1 = never moved). */
    fun orbPosition(context: Context): Pair<Boolean, Int> {
        val p = prefs(context)
        return p.getBoolean(KEY_ORB_ON_RIGHT, false) to p.getInt(KEY_ORB_Y, -1)
    }

    fun setOrbPosition(context: Context, onRight: Boolean, y: Int) {
        prefs(context).edit {
            putBoolean(KEY_ORB_ON_RIGHT, onRight)
            putInt(KEY_ORB_Y, y)
        }
    }

    fun setTapAction(context: Context, key: String, entry: MenuEntry) {
        require(key == KEY_SINGLE_TAP || key == KEY_DOUBLE_TAP || key == KEY_LONG_PRESS)
        prefs(context).edit { putString(key, entry.token) }
    }

    fun setDoubleTapWindowMs(context: Context, ms: Long) =
        prefs(context).edit { putLong(KEY_DOUBLE_TAP_MS, ms.coerceIn(DOUBLE_TAP_MS_RANGE)) }

    fun setOrbSizeDp(context: Context, dp: Int) =
        prefs(context).edit { putInt(KEY_ORB_SIZE_DP, dp.coerceIn(ORB_SIZE_DP_RANGE)) }

    fun setIdleAlpha(context: Context, alpha: Float) =
        prefs(context).edit { putFloat(KEY_IDLE_ALPHA, alpha.coerceIn(IDLE_ALPHA_RANGE)) }

    fun setFadeDelayMs(context: Context, ms: Long) =
        prefs(context).edit { putLong(KEY_FADE_DELAY_MS, ms.coerceIn(FADE_DELAY_MS_RANGE)) }

    /** Restores look and tap settings (not the menu, which has its own reset). */
    fun resetOrb(context: Context) {
        prefs(context).edit { ORB_KEYS.forEach { remove(it) } }
    }

    /** After deleting a gesture, drop it from the menu and from any tap slot. */
    fun removeEverywhere(context: Context, entry: MenuEntry) {
        val config = load(context)
        if (entry in config.menu) setMenuLayout(context, config.menu - entry)
        listOf(
            KEY_SINGLE_TAP to config.singleTap,
            KEY_DOUBLE_TAP to config.doubleTap,
            KEY_LONG_PRESS to config.longPress,
        ).forEach { (key, current) ->
            if (current == entry) {
                prefs(context).edit { remove(key) }
            }
        }
    }

    // ---- Listening ----

    /** Keep a strong reference to [listener]; SharedPreferences only holds it weakly. */
    fun registerListener(context: Context, listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs(context).registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(context: Context, listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs(context).unregisterOnSharedPreferenceChangeListener(listener)
    }
}
