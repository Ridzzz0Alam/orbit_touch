package com.orbittouch.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Customize menu", style = MaterialTheme.typography.titleMedium)
            Text(
                if (sel == null) {
                    "Tap a button, then another to swap them. Tap one to replace or remove it."
                } else {
                    "Tap where ${layout[sel].label(context).replace('\n', ' ')} should go, " +
                        "or replace / remove it."
                },
                style = MaterialTheme.typography.bodyMedium,
            )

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

            if (sel != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { pickTarget = PickTarget.Replace(sel) }) { Text("Replace") }
                    OutlinedButton(
                        onClick = {
                            onLayoutChange(layout.filterIndexed { i, _ -> i != sel })
                            selected = null
                        },
                        enabled = layout.size > OrbSettings.MIN_MENU_ITEMS,
                    ) { Text("Remove") }
                    OutlinedButton(onClick = { selected = null }) { Text("Done") }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { pickTarget = PickTarget.Add },
                        enabled = layout.size < OrbSettings.MAX_MENU_ITEMS,
                    ) { Text("Add item") }
                    OutlinedButton(onClick = onReset) { Text("Reset to default") }
                }
            }
            Text(
                "${layout.size} of ${OrbSettings.MAX_MENU_ITEMS} items. Tip: add \"Device\" for " +
                    "volume, mute, flashlight, rotation lock, split screen, Wi-Fi and Bluetooth.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }

    pickTarget?.let { target ->
        EntryPickerDialog(
            title = if (target is PickTarget.Add) "Add to menu" else "Replace with",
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
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .width((columns * 96 + 16).dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xF01C1C1E))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            layout.chunked(columns).forEachIndexed { row, entries ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    entries.forEachIndexed { col, entry ->
                        val index = row * columns + col
                        MenuTile(
                            entry = entry,
                            isSelected = selected == index,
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
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val label = remember(entry) { entry.label(context) }
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .then(
                if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                else Modifier
            )
            .background(if (isSelected) Color(0x33FFFFFF) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        EntryIcon(entry, Modifier.size(28.dp))
        Text(
            label,
            color = Color.White,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            lineHeight = 13.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
