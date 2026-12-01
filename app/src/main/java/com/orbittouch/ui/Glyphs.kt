package com.orbittouch.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.orbittouch.actions.MenuEntry
import com.orbittouch.actions.OrbAction

/** The orb menu's dark grey, used behind white glyphs in the settings screen. */
val OrbDark = Color(0xFF1C1C1E)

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

private fun pathFor(entry: MenuEntry): String = when (entry) {
    is MenuEntry.Action -> entry.action.pathData
    is MenuEntry.Gesture -> MenuEntry.GESTURE_PATH
    is MenuEntry.App -> OrbAction.HOME.pathData
}

/** White glyph for actions/gestures; the real app icon for app shortcuts. */
@Composable
fun EntryIcon(entry: MenuEntry, modifier: Modifier = Modifier, tint: Color = Color.White) {
    if (entry is MenuEntry.App) {
        val context = LocalContext.current
        val bitmap = remember(entry.packageName) {
            runCatching {
                context.packageManager.getApplicationIcon(entry.packageName)
                    .toBitmap(96, 96).asImageBitmap()
            }.getOrNull()
        }
        if (bitmap != null) {
            Image(bitmap, contentDescription = null, modifier = modifier)
            return
        }
    }
    val path = pathFor(entry)
    val vector = remember(path) { glyphVector(path) }
    Icon(vector, contentDescription = null, tint = tint, modifier = modifier)
}

/** An [EntryIcon] on a dark circle, so white glyphs show up in the light theme too. */
@Composable
fun EntryBadge(entry: MenuEntry, size: Dp = 36.dp) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(OrbDark),
        contentAlignment = Alignment.Center,
    ) {
        EntryIcon(entry, Modifier.size(size * 0.6f))
    }
}
