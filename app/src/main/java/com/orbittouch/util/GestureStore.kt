package com.orbittouch.util

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** One recorded finger stroke, in screen pixels, with times in ms from the first point. */
data class RecordedGesture(
    val id: String,
    val name: String,
    val points: List<GesturePoint>,
) {
    val durationMs: Long get() = points.lastOrNull()?.timeMs ?: 0L
}

data class GesturePoint(val x: Float, val y: Float, val timeMs: Long)

/** Recorded gestures, stored as JSON in SharedPreferences (built-in org.json, no new dependency). */
object GestureStore {

    private const val PREFS_NAME = "orbit_gestures"
    private const val KEY_GESTURES = "gestures"

    /** Recordings are thinned to this many points; plenty for a smooth path. */
    private const val MAX_POINTS = 120

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun all(context: Context): List<RecordedGesture> {
        val raw = prefs(context).getString(KEY_GESTURES, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { i -> fromJson(array.getJSONObject(i)) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun get(context: Context, id: String): RecordedGesture? = all(context).find { it.id == id }

    fun add(context: Context, name: String, points: List<GesturePoint>): RecordedGesture {
        val gesture = RecordedGesture(UUID.randomUUID().toString(), name, thin(points))
        save(context, all(context) + gesture)
        return gesture
    }

    fun delete(context: Context, id: String) {
        save(context, all(context).filterNot { it.id == id })
    }

    fun nextDefaultName(context: Context): String = "Gesture ${all(context).size + 1}"

    private fun save(context: Context, gestures: List<RecordedGesture>) {
        val array = JSONArray()
        gestures.forEach { array.put(toJson(it)) }
        prefs(context).edit { putString(KEY_GESTURES, array.toString()) }
    }

    private fun thin(points: List<GesturePoint>): List<GesturePoint> {
        if (points.size <= MAX_POINTS) return points
        val step = (points.size - 1).toFloat() / (MAX_POINTS - 1)
        return (0 until MAX_POINTS).map { i -> points[(i * step).toInt().coerceAtMost(points.lastIndex)] }
    }

    private fun toJson(g: RecordedGesture) = JSONObject().apply {
        put("id", g.id)
        put("name", g.name)
        put("points", JSONArray().apply {
            g.points.forEach { p ->
                put(JSONArray().apply {
                    put(p.x.toDouble()); put(p.y.toDouble()); put(p.timeMs)
                })
            }
        })
    }

    private fun fromJson(o: JSONObject): RecordedGesture {
        val pts = o.getJSONArray("points")
        return RecordedGesture(
            id = o.getString("id"),
            name = o.getString("name"),
            points = (0 until pts.length()).map { i ->
                val p = pts.getJSONArray(i)
                GesturePoint(p.getDouble(0).toFloat(), p.getDouble(1).toFloat(), p.getLong(2))
            },
        )
    }
}
