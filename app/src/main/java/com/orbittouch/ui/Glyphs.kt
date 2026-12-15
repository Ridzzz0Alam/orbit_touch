package com.orbittouch.ui

import android.content.Context
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.orbittouch.actions.MenuEntry
import com.orbittouch.actions.OrbAction
import com.orbittouch.util.GesturePoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

/** The orb menu's dark obsidian grey, used behind white glyphs in the settings screen. */
val OrbDark = Color(0xFF1C1C1E)

/** 24x24 Material-style SVG paths for UI icons (keeps the app zero-extra-dependency). */
object UiGlyphs {
    const val ORB_TAB =
        "M12,2a10,10 0 1,1 0,20a10,10 0 1,1 0,-20zM12,5.5a6.5,6.5 0 1,0 0,13a6.5,6.5 0 1,0 0,-13zM12,8.5a3.5,3.5 0 1,1 0,7a3.5,3.5 0 1,1 0,-7z"
    const val MENU_TAB =
        "M4,4h6v6H4zM14,4h6v6h-6zM4,14h6v6H4zM14,14h6v6h-6z"
    const val GESTURE_TAB = MenuEntry.GESTURE_PATH
    const val CHECK =
        "M9,16.17L4.83,12l-1.42,1.41L9,19 21,7l-1.41,-1.41z"
    const val CHEVRON_RIGHT =
        "M10,6L8.59,7.41 13.17,12l-4.58,4.59L10,18l6,-6z"
    const val CHEVRON_DOWN =
        "M7.41,8.59L12,13.17l4.59,-4.58L18,10l-6,6 -6,-6z"
    const val ADD =
        "M19,13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z"
    const val DELETE =
        "M6,19c0,1.1 0.9,2 2,2h8c1.1,0 2,-0.9 2,-2V7H6v12zM19,4h-3.5l-1,-1h-5l-1,1H5v2h14V4z"
    const val REFRESH =
        "M17.65,6.35A7.958,7.958 0 0,0 12,4c-4.42,0 -7.99,3.58 -7.99,8s3.57,8 7.99,8c3.73,0 6.84,-2.55 7.73,-6h-2.08A5.99,5.99 0 0,1 12,18c-3.31,0 -6,-2.69 -6,-6s2.69,-6 6,-6c1.66,0 3.14,0.69 4.22,1.78L13,11h7V4l-2.35,2.35z"
    const val SEARCH =
        "M15.5,14h-0.79l-0.28,-0.27A6.471,6.471 0 0,0 16,9.5 6.5,6.5 0 1,0 9.5,16c1.61,0 3.09,-0.59 4.23,-1.57l0.27,0.28v0.79l5,4.99L20.49,19l-4.99,-5zM9.5,14C7.01,14 5,11.99 5,9.5S7.01,5 9.5,5 14,7.01 14,9.5 11.99,14 9.5,14z"
    const val CLOSE =
        "M19,6.41L17.59,5 12,10.59 6.41,5 5,6.41 10.59,12 5,17.59 6.41,19 12,13.41 17.59,19 19,17.59 13.41,12z"
    const val COPY =
        "M16,1H4c-1.1,0 -2,0.9 -2,2v14h2V3h12V1zM19,5H8c-1.1,0 -2,0.9 -2,2v14c0,1.1 0.9,2 2,2h11c1.1,0 2,-0.9 2,-2V7c0,-1.1 -0.9,-2 -2,-2zM19,21H8V7h11v14z"
    const val SWAP =
        "M6.99,11L3,15l3.99,4v-3H14v-2H6.99v-3zM21,9l-3.99,-4v3H10v2h7.01v3L21,9z"
    const val VOLUME_BAR =
        "M9,2h6c1.66,0 3,1.34 3,3v14c0,1.66 -1.34,3 -3,3H9c-1.66,0 -3,-1.34 -3,-3V5c0,-1.66 1.34,-3 3,-3zM11,6v2H9v2h2v2h2v-2h2V8h-2V6h-2zM9,16v2h6v-2H9z"
    const val SHIELD =
        "M12,1L3,5v6c0,5.55 3.84,10.74 9,12 5.16,-1.26 9,-6.45 9,-12V5l-9,-4zM10,17l-4,-4 1.41,-1.41L10,14.17l6.59,-6.59L18,9l-8,8z"
    const val TILE =
        "M3,3h8v8H3zM13,3h8v8h-8zM3,13h8v8H3zM13,13h8v8h-8z"
    const val BELL =
        "M12,22c1.1,0 2,-0.9 2,-2h-4c0,1.1 0.9,2 2,2zM18,16v-5c0,-3.07 -1.64,-5.64 -4.5,-6.32V4c0,-0.83 -0.67,-1.5 -1.5,-1.5s-1.5,0.67 -1.5,1.5v0.68C7.63,5.36 6,7.92 6,11v5l-2,2v1h16v-1l-2,-2z"
    const val SPARKLE =
        "M12,2l2.4,7.2L22,12l-7.6,2.8L12,22l-2.4,-7.2L2,12l7.6,-2.8z"
}

/** Same 24x24 path data the overlay's GlyphDrawable draws, as a Compose vector. */
fun glyphVector(pathData: String): ImageVector =
    ImageVector.Builder(
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).addPath(
        pathData = addPathNodes(pathData),
        fill = SolidColor(Color.White),
        pathFillType = PathFillType.EvenOdd,
    ).build()

@Composable
fun UiIcon(
    pathData: String,
    tint: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val vector = remember(pathData) { glyphVector(pathData) }
    Icon(vector, contentDescription = contentDescription, tint = tint, modifier = modifier)
}

private fun pathFor(entry: MenuEntry): String = when (entry) {
    is MenuEntry.Action -> entry.action.pathData
    is MenuEntry.Gesture -> MenuEntry.GESTURE_PATH
    is MenuEntry.App -> OrbAction.HOME.pathData
}

/** App icons as small bitmaps, kept in memory while the app runs (about 36 KB each). */
private object AppIconCache {
    private val cache = LruCache<String, ImageBitmap>(300)

    fun get(pkg: String): ImageBitmap? = cache.get(pkg)

    fun load(context: Context, pkg: String): ImageBitmap? =
        cache.get(pkg) ?: runCatching {
            context.packageManager.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap()
        }.getOrNull()?.also { cache.put(pkg, it) }
}

/** White glyph for actions/gestures; the real app icon for app shortcuts. */
@Composable
fun EntryIcon(entry: MenuEntry, modifier: Modifier = Modifier, tint: Color = Color.White) {
    if (entry is MenuEntry.App) {
        val context = LocalContext.current
        val pkg = entry.packageName
        val cached = AppIconCache.get(pkg)
        // Icons load off the main thread and are cached, so long app lists stay smooth.
        // Always update value when pkg changes so reused slots never stay stuck on an old icon.
        val loaded by produceState(initialValue = (cached != null) to cached, key1 = pkg) {
            val hit = AppIconCache.get(pkg)
            if (hit != null) {
                value = true to hit
            } else {
                value = false to null
                val icon = withContext(Dispatchers.Default) { AppIconCache.load(context, pkg) }
                value = true to icon
            }
        }
        val (done, icon) = loaded
        when {
            icon != null -> Image(icon, contentDescription = null, modifier = modifier)
            !done -> Spacer(modifier)
            else -> {
                val vector = remember { glyphVector(OrbAction.HOME.pathData) }
                Icon(vector, contentDescription = null, tint = tint, modifier = modifier)
            }
        }
        return
    }
    val path = pathFor(entry)
    val vector = remember(path) { glyphVector(path) }
    Icon(vector, contentDescription = null, tint = tint, modifier = modifier)
}

/** An [EntryIcon] on a sleek dark squircle, so white glyphs pop in both themes. */
@Composable
fun EntryBadge(
    entry: MenuEntry,
    size: Dp = 40.dp,
    containerColor: Color = OrbDark,
) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.32f))
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        EntryIcon(entry, Modifier.size(size * 0.56f))
    }
}

/**
 * Live Compose drawing of the actual Orbit Touch orb (rounded square + three concentric rings),
 * matching [com.orbittouch.overlay.FloatingOrb].
 */
@Composable
fun OrbPreviewGlyph(
    size: Dp,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val corner = w * 0.28f
        drawRoundRect(
            color = Color(0xFF1C1C1E).copy(alpha = 0.85f * alpha),
            cornerRadius = CornerRadius(corner, corner),
        )
        val center = Offset(w / 2f, h / 2f)
        drawCircle(Color.White.copy(alpha = (60f / 255f) * alpha), radius = w * 0.36f, center = center)
        drawCircle(Color.White.copy(alpha = (110f / 255f) * alpha), radius = w * 0.29f, center = center)
        drawCircle(Color.White.copy(alpha = alpha), radius = w * 0.21f, center = center)
    }
}

/** Mini visual thumbnail of a recorded gesture's path normalized into a dark rounded box. */
@Composable
fun GesturePathThumbnail(
    points: List<GesturePoint>,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
) {
    Canvas(
        modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(OrbDark),
    ) {
        if (points.isEmpty()) return@Canvas
        val pad = this.size.minDimension * 0.22f
        val avail = this.size.minDimension - pad * 2f

        val minX = points.minOf { it.x }
        val maxX = points.maxOf { it.x }
        val minY = points.minOf { it.y }
        val maxY = points.maxOf { it.y }
        val span = max(maxX - minX, maxY - minY)

        fun map(p: GesturePoint): Offset {
            if (span < 1f) return Offset(this.size.width / 2f, this.size.height / 2f)
            val dx = (avail - (maxX - minX) / span * avail) / 2f
            val dy = (avail - (maxY - minY) / span * avail) / 2f
            return Offset(
                x = pad + dx + (p.x - minX) / span * avail,
                y = pad + dy + (p.y - minY) / span * avail,
            )
        }

        val mapped = points.map(::map)
        if (mapped.size > 1) {
            val path = Path().apply {
                moveTo(mapped.first().x, mapped.first().y)
                mapped.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(
                path = path,
                color = Color(0xFF6EB6FF).copy(alpha = 0.35f),
                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawPath(
                path = path,
                color = Color.White,
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
        drawCircle(Color(0xFF6EB6FF), radius = 3.5.dp.toPx(), center = mapped.first())
        if (mapped.size > 1) {
            drawCircle(Color(0xFFFF7B7B), radius = 2.8.dp.toPx(), center = mapped.last())
        }
    }
}
