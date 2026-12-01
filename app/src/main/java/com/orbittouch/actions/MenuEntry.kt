package com.orbittouch.actions

import android.content.Context
import android.content.pm.PackageManager
import com.orbittouch.util.GestureStore

/**
 * One thing the orb can do: a built-in [OrbAction], launching an app, or replaying a recorded
 * gesture. Stored as a short text token ("A:HOME", "P:com.whatsapp", "G:<id>").
 */
sealed interface MenuEntry {
    val token: String

    data class Action(val action: OrbAction) : MenuEntry {
        override val token: String get() = "A:${action.name}"
    }

    data class App(val packageName: String) : MenuEntry {
        override val token: String get() = "P:$packageName"
    }

    data class Gesture(val id: String) : MenuEntry {
        override val token: String get() = "G:$id"
    }

    /** Human-readable name; may contain '\n' for two-line menu labels. */
    fun label(context: Context): String = when (this) {
        is Action -> action.label
        is App -> appLabel(context, packageName) ?: "Missing app"
        is Gesture -> GestureStore.get(context, id)?.name ?: "Deleted gesture"
    }

    /** False for an uninstalled app or a deleted gesture; such entries are skipped in the menu. */
    fun isAvailable(context: Context): Boolean = when (this) {
        is Action -> true
        is App -> appLabel(context, packageName) != null
        is Gesture -> GestureStore.get(context, id) != null
    }

    companion object {
        val NONE: MenuEntry = Action(OrbAction.NONE)

        /** Icon for recorded gestures (Material "touch app"). */
        const val GESTURE_PATH =
            "M9,11.24V7.5C9,6.12 10.12,5 11.5,5S14,6.12 14,7.5v3.74c1.21,-0.81 2,-2.18 2,-3.74C16,5.01 13.99,3 11.5,3S7,5.01 7,7.5c0,1.56 0.79,2.93 2,3.74zM18.84,15.87l-4.54,-2.26c-0.17,-0.07 -0.35,-0.11 -0.54,-0.11H13v-6c0,-0.83 -0.67,-1.5 -1.5,-1.5S10,6.67 10,7.5v10.74l-3.43,-0.72c-0.08,-0.01 -0.15,-0.03 -0.24,-0.03 -0.31,0 -0.59,0.13 -0.79,0.33l-0.79,0.8 4.94,4.94c0.27,0.27 0.65,0.44 1.06,0.44h6.79c0.75,0 1.33,-0.55 1.44,-1.28l0.75,-5.27c0.01,-0.07 0.02,-0.14 0.02,-0.2 0,-0.62 -0.38,-1.16 -0.91,-1.38z"

        /** Grid columns for a menu of [count] items: 1, 2x2, or 3 wide. */
        fun columnsFor(count: Int): Int = when {
            count <= 1 -> 1
            count == 2 || count == 4 -> 2
            else -> 3
        }

        fun parse(token: String): MenuEntry? {
            val value = token.substringAfter(':', "")
            if (value.isEmpty()) return null
            return when (token.substringBefore(':')) {
                "A" -> OrbAction.entries.find { it.name == value }?.let(::Action)
                "P" -> App(value)
                "G" -> Gesture(value)
                else -> null
            }
        }

        private fun appLabel(context: Context, packageName: String): String? = try {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }
}
