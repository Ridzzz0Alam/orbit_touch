package com.orbittouch.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.orbittouch.actions.MenuEntry
import com.orbittouch.overlay.MenuPanel
import com.orbittouch.overlay.RadialLayout
import com.orbittouch.util.OrbSettings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Where a pick from the [EntryPickerDialog] goes. */
private sealed interface PickTarget {
    data class Replace(val index: Int) : PickTarget
    data object Add : PickTarget
}

/**
 * Edits the orb's main menu (iPhone-style ring, 1-12 items): tap a tile then another to swap,
 * replace or remove the selected tile, or add new items. Saved immediately.
 */
@Composable
fun MenuEditorCard(
    layout: List<MenuEntry>,
    onLayoutChange: (List<MenuEntry>) -> Unit,
    onReset: () -> Unit,
) {
    val context = LocalContext.current
    var selected by remember { mutableStateOf<Int?>(null) }
    var pickTarget by remember { mutableStateOf<PickTarget?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    // The layout can shrink (e.g. a deleted gesture) while a tile is selected.
    val sel = selected?.takeIf { it in layout.indices }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Customize Menu", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Live layout of the floating orb panel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                ) {
                    Text(
                        "${layout.size} / ${OrbSettings.MAX_MENU_ITEMS}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            // Contextual status hint banner
            AnimatedContent(
                targetState = sel,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "editorHint",
            ) { currentSel ->
                val isSelecting = currentSel != null
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelecting) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        UiIcon(
                            pathData = if (isSelecting) UiGlyphs.SWAP else UiGlyphs.SPARKLE,
                            tint = if (isSelecting) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        // While fading out after a removal, currentSel can point past the end of
                        // the shorter layout, so look it up safely.
                        val selectedEntry = currentSel?.let { layout.getOrNull(it) }
                        Text(
                            if (selectedEntry == null) {
                                "Tap any tile to replace or remove it, or tap two tiles to swap places."
                            } else {
                                "Selected ${selectedEntry.label(context).replace('\n', ' ')} — tap another tile to swap."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSelecting) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            val onTileClick: (Int) -> Unit = { index ->
                when (sel) {
                    null -> selected = index
                    index -> selected = null
                    else -> {
                        val swapped = layout.toMutableList()
                        swapped[sel] = layout[index]
                        swapped[index] = layout[sel]
                        onLayoutChange(swapped)
                        selected = null
                    }
                }
            }

            MenuRadialPreview(
                layout = layout,
                selected = sel,
                onTileClick = onTileClick,
            )

            AnimatedContent(
                targetState = sel != null,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "editorActions",
            ) { hasSelection ->
                if (hasSelection && sel != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { pickTarget = PickTarget.Replace(sel) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text("Replace")
                        }
                        FilledTonalButton(
                            onClick = {
                                onLayoutChange(layout.filterIndexed { i, _ -> i != sel })
                                selected = null
                            },
                            enabled = layout.size > OrbSettings.MIN_MENU_ITEMS,
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text("Remove")
                        }
                        OutlinedButton(
                            onClick = { selected = null },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp),
                        ) {
                            Text("Done")
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { pickTarget = PickTarget.Add },
                            enabled = layout.size < OrbSettings.MAX_MENU_ITEMS,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            UiIcon(
                                UiGlyphs.ADD,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Add item")
                        }
                        TextButton(onClick = { confirmReset = true }) {
                            UiIcon(
                                UiGlyphs.REFRESH,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text("Reset")
                        }
                    }
                }
            }
        }
    }

    pickTarget?.let { target ->
        EntryPickerDialog(
            title = if (target is PickTarget.Add) "Add to menu" else "Replace tile",
            forOrb = false,
            onPick = { entry ->
                when (target) {
                    is PickTarget.Replace -> onLayoutChange(
                        layout.toMutableList().also { it[target.index] = entry }
                    )
                    PickTarget.Add -> onLayoutChange(layout + entry)
                }
                pickTarget = null
                selected = null
            },
            onDismiss = { pickTarget = null },
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset menu?") },
            text = { Text("This restores the default menu items.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmReset = false
                        selected = null
                        onReset()
                    },
                ) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Cancel") }
            },
        )
    }
}

/** Live interactive preview of [MenuPanel]'s ring, using the same [RadialLayout] geometry. */
@Composable
private fun MenuRadialPreview(
    layout: List<MenuEntry>,
    selected: Int?,
    onTileClick: (Int) -> Unit,
) {
    val spec = RadialLayout.forCount(layout.size)
    val stageBrush = Brush.verticalGradient(
        colors = listOf(Color(0xF524252B), Color(0xF518191E)),
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(vertical = 18.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Slightly smaller than the real menu, and shrunk further if the card is narrow.
        val scale = minOf(0.93f, maxWidth.value / spec.panelDp)
        val cellSize = (spec.cellDp * scale).dp
        val radius = spec.ringRadiusDp * scale

        Box(
            modifier = Modifier
                .size((spec.panelDp * scale).dp)
                .clip(RoundedCornerShape(32.dp))
                .background(stageBrush)
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(32.dp)),
            contentAlignment = Alignment.Center,
        ) {
            spec.centerIndex?.let { i ->
                RadialTile(
                    entry = layout[i],
                    isSelected = selected == i,
                    dimmed = selected != null && selected != i,
                    centerHighlight = layout.size > 1,
                    cellDp = cellSize.value,
                    modifier = Modifier.size(cellSize),
                    onClick = { onTileClick(i) },
                )
            }
            val step = (2.0 * PI) / spec.ringIndices.size.coerceAtLeast(1)
            spec.ringIndices.forEachIndexed { pos, i ->
                val angle = -PI / 2.0 + pos * step
                RadialTile(
                    entry = layout[i],
                    isSelected = selected == i,
                    dimmed = selected != null && selected != i,
                    centerHighlight = false,
                    cellDp = cellSize.value,
                    modifier = Modifier
                        .offset(x = (radius * cos(angle)).dp, y = (radius * sin(angle)).dp)
                        .size(cellSize),
                    onClick = { onTileClick(i) },
                )
            }
        }
    }
}

@Composable
private fun RadialTile(
    entry: MenuEntry,
    isSelected: Boolean,
    dimmed: Boolean,
    centerHighlight: Boolean,
    cellDp: Float,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val label = remember(entry) { entry.label(context) }
    val tile = RadialLayout.tile(cellDp)
    // Label sizes are in dp (fixed tile), converted for Text, which takes sp.
    val textSize = with(LocalDensity.current) { tile.textDp.dp.toSp() }
    val lineHeight = with(LocalDensity.current) { tile.lineDp.dp.toSp() }

    val tileScale by animateFloatAsState(
        targetValue = when {
            isSelected -> 1.08f
            dimmed -> 0.94f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "radialTileScale",
    )
    val discBg by animateColorAsState(
        targetValue = when {
            isSelected -> Color(0xFF6EB6FF).copy(alpha = 0.34f)
            centerHighlight -> Color.White.copy(alpha = 0.14f)
            else -> Color.White.copy(alpha = 0.08f)
        },
        label = "radialDiscBg",
    )
    val discBorder by animateColorAsState(
        targetValue = when {
            isSelected -> Color(0xFF6EB6FF)
            centerHighlight -> Color.White.copy(alpha = 0.28f)
            else -> Color.Transparent
        },
        label = "radialDiscBorder",
    )

    Column(
        modifier = modifier
            .scale(tileScale)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(tile.discDp.dp)
                .clip(CircleShape)
                .background(discBg)
                .border(if (isSelected) 2.dp else 1.dp, discBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            EntryIcon(entry, Modifier.size(tile.iconDp.dp))
        }
        Text(
            label,
            color = if (dimmed) Color.White.copy(alpha = 0.68f) else Color.White,
            fontSize = textSize,
            textAlign = TextAlign.Center,
            lineHeight = lineHeight,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = tile.gapDp.dp),
        )
    }
}
