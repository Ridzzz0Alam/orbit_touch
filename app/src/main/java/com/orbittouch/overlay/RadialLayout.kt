package com.orbittouch.overlay

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.sin

/**
 * Geometry of the iPhone-style radial menu, shared by [MenuPanel] and the settings preview so both
 * look the same. All sizes are in dp at full size; callers scale them down on small screens.
 *
 * - 1 item: alone in the centre.
 * - 2–8 items: evenly spaced on one ring.
 * - 9–12 items: item [CENTER_INDEX] (Home by default) in the centre, the rest on the ring. From 10
 *   items the tiles get a little smaller and the ring wider so neighbours never overlap.
 */
data class RadialLayout(
    /** Index of the entry drawn in the centre, or null if the centre is empty. */
    val centerIndex: Int?,
    /** Entry indices on the ring, clockwise from the top. */
    val ringIndices: List<Int>,
    val cellDp: Float,
    val ringRadiusDp: Float,
    val panelDp: Float,
) {
    companion object {
        const val CENTER_INDEX = 4
        private const val BASE_CELL_DP = 76f
        private const val BASE_RING_DP = 102f
        private const val BASE_PANEL_DP = 296f
        private const val GAP_DP = 4f
        private const val EDGE_DP = 10f

        fun forCount(count: Int): RadialLayout {
            val all = (0 until count).toList()
            val center = when {
                count == 1 -> 0
                count >= 9 -> CENTER_INDEX
                else -> null
            }
            val ring = all.filter { it != center }
            val k = ring.size
            if (k <= 8) {
                return RadialLayout(center, ring, BASE_CELL_DP, BASE_RING_DP, BASE_PANEL_DP)
            }
            // 9–11 on the ring: shrink tiles 4 dp per extra item, widen the ring to fit them.
            val cell = BASE_CELL_DP - 4f * (k - 8)
            val radius = max(BASE_RING_DP, (cell + GAP_DP) / (2f * sin(PI / k).toFloat()))
            val panel = max(BASE_PANEL_DP, ceil(2f * radius + cell + 2f * EDGE_DP))
            return RadialLayout(center, ring, cell, radius, panel)
        }
    }
}
