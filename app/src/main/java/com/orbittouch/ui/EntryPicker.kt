package com.orbittouch.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.orbittouch.actions.MenuEntry
import com.orbittouch.actions.OrbAction
import com.orbittouch.util.GestureStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class PickerTab(val title: String) { ACTIONS("Actions"), APPS("Apps"), GESTURES("Gestures") }

private data class AppItem(val packageName: String, val label: String)

/**
 * Lets the user choose an action, an app or a recorded gesture.
 * [forOrb] adds "Open menu" and "Nothing", which only make sense for orb touches.
 */
@Composable
fun EntryPickerDialog(
    title: String,
    forOrb: Boolean,
    onPick: (MenuEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(PickerTab.ACTIONS) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f),
        ) {
            Column(Modifier.padding(vertical = 20.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PickerTab.entries.forEach { t ->
                        TextButton(onClick = { tab = t }) {
                            Text(
                                t.title,
                                fontWeight = if (t == tab) FontWeight.Bold else FontWeight.Normal,
                                color = if (t == tab) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Column(Modifier.weight(1f)) {
                    when (tab) {
                        PickerTab.ACTIONS -> ActionList(forOrb, onPick)
                        PickerTab.APPS -> AppList(onPick)
                        PickerTab.GESTURES -> GestureList(onPick)
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(horizontal = 12.dp),
                ) { Text("Cancel") }
            }
        }
    }
}

@Composable
private fun ActionList(forOrb: Boolean, onPick: (MenuEntry) -> Unit) {
    val actions = remember(forOrb) {
        val orbOnly = listOf(OrbAction.OPEN_MENU, OrbAction.NONE)
        val rest = OrbAction.entries.filter { it.allowedInMenu }
        if (forOrb) orbOnly + rest else rest
    }
    LazyColumn {
        items(actions) { action ->
            val entry = MenuEntry.Action(action)
            PickerRow(entry, action.label.replace('\n', ' ')) { onPick(entry) }
        }
    }
}

@Composable
private fun AppList(onPick: (MenuEntry) -> Unit) {
    val context = LocalContext.current
    val apps by produceState<List<AppItem>?>(initialValue = null) {
        value = withContext(Dispatchers.Default) { loadLaunchableApps(context) }
    }
    val list = apps
    if (list == null) {
        CircularProgressIndicator(Modifier.padding(24.dp))
        return
    }
    LazyColumn {
        items(list, key = { it.packageName }) { app ->
            val entry = MenuEntry.App(app.packageName)
            PickerRow(entry, app.label) { onPick(entry) }
        }
    }
}

@Composable
private fun GestureList(onPick: (MenuEntry) -> Unit) {
    val context = LocalContext.current
    val gestures = remember { GestureStore.all(context) }
    if (gestures.isEmpty()) {
        Text(
            "No gestures yet. Record one in the Gestures section of the settings screen.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(24.dp),
        )
        return
    }
    LazyColumn {
        items(gestures, key = { it.id }) { g ->
            val entry = MenuEntry.Gesture(g.id)
            PickerRow(entry, g.name) { onPick(entry) }
        }
    }
}

@Composable
private fun PickerRow(entry: MenuEntry, label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        EntryBadge(entry)
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

private fun loadLaunchableApps(context: Context): List<AppItem> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .map { AppItem(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
        .filter { it.packageName != context.packageName }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}
