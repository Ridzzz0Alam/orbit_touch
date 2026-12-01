package com.orbittouch.util

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.orbittouch.actions.OrbAction

/**
 * User settings, stored in SharedPreferences. The activity and the accessibility service run
 * in the same process and share the same in-memory SharedPreferences instance, so a change
 * saved in the activity is seen the next time the menu opens.
 */
object OrbSettings {

    private const val PREFS_NAME = "orbit_settings"
    private const val KEY_MENU_LAYOUT = "menu_layout"
    const val KEY_ORB_ENABLED = "orb_enabled"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** The 3x3 menu order. Falls back to the default if nothing is saved or it is invalid. */
    fun menuLayout(context: Context): List<OrbAction> {
        val raw = prefs(context).getString(KEY_MENU_LAYOUT, null) ?: return OrbAction.MENU_LAYOUT
        val parsed = raw.split(',').mapNotNull { name -> OrbAction.entries.find { it.name == name } }
        // Must be exactly the same set of actions, each once (guards against renamed actions).
        val valid = parsed.size == OrbAction.MENU_LAYOUT.size &&
            parsed.toSet() == OrbAction.MENU_LAYOUT.toSet()
        return if (valid) parsed else OrbAction.MENU_LAYOUT
    }

    fun setMenuLayout(context: Context, layout: List<OrbAction>) {
        prefs(context).edit { putString(KEY_MENU_LAYOUT, layout.joinToString(",") { it.name }) }
    }

    /** The in-app on/off switch for the orb. The accessibility service itself stays on. */
    fun isOrbEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ORB_ENABLED, true)

    fun setOrbEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_ORB_ENABLED, enabled) }
    }

    /** Keep a strong reference to [listener]; SharedPreferences only holds it weakly. */
    fun registerListener(context: Context, listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs(context).registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(context: Context, listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs(context).unregisterOnSharedPreferenceChangeListener(listener)
    }

    fun resetMenuLayout(context: Context) {
        prefs(context).edit { remove(KEY_MENU_LAYOUT) }
    }
}
