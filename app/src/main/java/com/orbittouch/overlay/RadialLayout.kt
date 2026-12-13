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
 * - 9–12 items: item [CENTER_INDEX] (Home by default) in the centre, the rest on the ring.
 *
 * Tiles always keep their full size; the ring (and so the whole menu) grows with the number of
 * items, just wide enough that neighbours never touch: small with a few items, big with 12. If it
 * would be wider than the screen, [MenuPanel] shrinks everything to fit.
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
    /** Inside one tile: icon circle, icon, label text size and line height, gap between them (dp). */
    data class Tile(val discDp: Float, val iconDp: Float, val textDp: Float, val lineDp: Float, val gapDp: Float)

    companion object {
        const val CENTER_INDEX = 4

        /**
         * Scales a tile's contents with its size so the icon plus a two-line label ("Eye comfort",
         * "Control Center") always fit, even on the tighter 10-12 item ring.
         */
        fun tile(cellDp: Float): Tile {
            val disc = cellDp * 0.55f
            val text = (cellDp / BASE_CELL_DP * 10.5f).coerceIn(9.5f, 10.5f)
            return Tile(
                discDp = disc,
                iconDp = disc * 0.57f,
                textDp = text,
                lineDp = text * 1.18f,
                gapDp = if (cellDp < 70f) 2f else 4f,
            )
        }

        private const val BASE_CELL_DP = 76f
        /** Space between neighbouring tiles on the ring. */
        private const val GAP_DP = 6f
        /** Smallest ring, so 2–3 items don't sit cramped together. */
        private const val MIN_RING_DP = 56f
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
            val cell = BASE_CELL_DP
            if (k == 0) return RadialLayout(center, ring, cell, 0f, ceil(cell + 2f * EDGE_DP))
            // Ring just big enough for k tiles side by side, and clear of the centre tile if any.
            val fit = (cell + GAP_DP) / (2f * sin(PI / k).toFloat())
            val minRing = if (center != null) cell + GAP_DP else MIN_RING_DP
            val radius = max(fit, minRing)
            val panel = ceil(2f * radius + cell + 2f * EDGE_DP)
            return RadialLayout(center, ring, cell, radius, panel)
        }
    }
}
