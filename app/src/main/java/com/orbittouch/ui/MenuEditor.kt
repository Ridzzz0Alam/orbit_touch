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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.orbittouch.actions.MenuEntry
import com.orbittouch.util.OrbSettings

/** Where a pick from the [EntryPickerDialog] goes. */
private sealed interface PickTarget {
    data class Replace(val index: Int) : PickTarget
    data object Add : PickTarget
}

/**
 * Edits the orb's main menu: tap a tile, then another, to swap them; with a tile selected you
 * can replace or remove it; "Add item" appends. Saved immediately.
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
                        color = MaterialTheme.colorScheme.primary,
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

            MenuGrid(
                layout = layout,
                selected = sel,
                onTileClick = { index ->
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
                },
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
                        TextButton(onClick = onReset) {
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
}

@Composable
private fun MenuGrid(layout: List<MenuEntry>, selected: Int?, onTileClick: (Int) -> Unit) {
    val columns = MenuEntry.columnsFor(layout.size)
    val stageBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF1F222B), Color(0xFF16181F)),
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(vertical = 18.dp, horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .width((columns * 92 + 20).dp)
                .clip(RoundedCornerShape(26.dp))
                .background(stageBrush)
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            layout.chunked(columns).forEachIndexed { row, entries ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    entries.forEachIndexed { col, entry ->
                        val index = row * columns + col
                        MenuTile(
                            entry = entry,
                            isSelected = selected == index,
                            dimmed = selected != null && selected != index,
                            modifier = Modifier.weight(1f),
                            onClick = { onTileClick(index) },
                        )
                    }
                    // Keep the last row's tiles the same width as the others.
                    repeat(columns - entries.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun MenuTile(
    entry: MenuEntry,
    isSelected: Boolean,
    dimmed: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val label = remember(entry) { entry.label(context) }
    val shape = RoundedCornerShape(18.dp)

    val tileScale by animateFloatAsState(
        targetValue = when {
            isSelected -> 1.06f
            dimmed -> 0.95f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "tileScale",
    )
    val tileBg by animateColorAsState(
        targetValue = if (isSelected) Color(0xFF6EB6FF).copy(alpha = 0.24f)
        else Color.White.copy(alpha = 0.05f),
        label = "tileBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) Color(0xFF6EB6FF)
        else Color.White.copy(alpha = 0.06f),
        label = "tileBorder",
    )

    Column(
        modifier = modifier
            .scale(tileScale)
            .aspectRatio(1f)
            .clip(shape)
            .background(tileBg)
            .border(if (isSelected) 2.dp else 1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        EntryIcon(entry, Modifier.size(28.dp))
        Text(
            label,
            color = if (dimmed) Color.White.copy(alpha = 0.72f) else Color.White,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            lineHeight = 13.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 5.dp),
        )
    }
}
