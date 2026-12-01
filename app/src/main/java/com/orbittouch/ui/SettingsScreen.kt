package com.orbittouch.ui

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.orbittouch.actions.MenuEntry
import com.orbittouch.util.OrbConfig
import com.orbittouch.util.OrbSettings
import com.orbittouch.util.RecordedGesture
import kotlin.math.roundToInt

/** Live state shown on the settings screen. */
data class SetupState(
    val accessibilityOn: Boolean,
    val batteryUnrestricted: Boolean,
    val canWriteSettings: Boolean,
    val config: OrbConfig,
    val gestures: List<RecordedGesture>,
)

/** Everything the settings screen can ask the activity to do. */
class SettingsCallbacks(
    val openAppInfo: () -> Unit,
    val openAccessibility: () -> Unit,
    val requestBattery: () -> Unit,
    val openWriteSettings: () -> Unit,
    val setOrbEnabled: (Boolean) -> Unit,
    val setTapAction: (key: String, entry: MenuEntry) -> Unit,
    val setDoubleTapMs: (Long) -> Unit,
    val setOrbSizeDp: (Int) -> Unit,
    val setIdleAlpha: (Float) -> Unit,
    val setFadeDelayMs: (Long) -> Unit,
    val resetOrb: () -> Unit,
    val setMenu: (List<MenuEntry>) -> Unit,
    val resetMenu: () -> Unit,
    val recordGesture: () -> Unit,
    val deleteGesture: (RecordedGesture) -> Unit,
)

@Composable
fun SettingsScreen(state: SetupState, adbCommand: String, cb: SettingsCallbacks) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Orbit Touch", style = MaterialTheme.typography.headlineMedium)

            SetupSection(state, adbCommand, cb)

            SectionTitle("Orb")
            ShowOrbCard(state, cb)
            TapActionsCard(state.config, cb)
            AppearanceCard(state.config, cb)

            SectionTitle("Menu")
            MenuEditorCard(
                layout = state.config.menu,
                onLayoutChange = cb.setMenu,
                onReset = cb.resetMenu,
            )

            SectionTitle("Gestures")
            GesturesCard(state.gestures, cb)

            QuickTileHint()
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(top = 8.dp),
    )
}

// ---------------------------------------------------------------- Setup

@Composable
private fun SetupSection(state: SetupState, adbCommand: String, cb: SettingsCallbacks) {
    Text(
        "Do these steps once on each phone. The orb appears as soon as the service is on.",
        style = MaterialTheme.typography.bodyMedium,
    )
    var step = 1
    // "Allow restricted settings" only exists on Android 13 and newer.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        StepCard(
            number = step++,
            title = "Allow restricted settings",
            body = "Only needed if the Orbit Touch switch in Accessibility is greyed out. " +
                "Open App info → ⋮ (top right) → Allow restricted settings.",
            done = null,
            actionLabel = "Open app info",
            onAction = cb.openAppInfo,
        )
    }
    StepCard(
        number = step++,
        title = "Turn on the Orbit Touch service",
        body = "Accessibility → Installed apps (or Downloaded apps) → Orbit Touch → On.",
        done = state.accessibilityOn,
        actionLabel = "Open Accessibility",
        onAction = cb.openAccessibility,
    )
    StepCard(
        number = step++,
        title = "Remove battery limits",
        body = "Lets Android leave Orbit Touch running in the background.",
        done = state.batteryUnrestricted,
        actionLabel = "Allow",
        onAction = cb.requestBattery,
    )
    StepCard(
        number = step,
        title = "Allow rotation lock (optional)",
        body = "Only for the Rotation button. Turn on \"Modify system settings\" for Orbit Touch.",
        done = state.canWriteSettings,
        actionLabel = "Open setting",
        onAction = cb.openWriteSettings,
    )

    Card(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Phone-specific extras", style = MaterialTheme.typography.titleMedium)
            Text(
                "Samsung: Settings → Battery → Background usage limits → Never sleeping apps → " +
                    "add Orbit Touch. Also App info → Battery → Unrestricted.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "OnePlus: App info → Battery → Don't optimize / allow background activity, " +
                    "and lock Orbit Touch in the recent apps screen.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text("Both, from your PC:", style = MaterialTheme.typography.bodyMedium)
            SelectionContainer {
                Text(
                    adbCommand,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun StepCard(
    number: Int,
    title: String,
    body: String,
    done: Boolean?,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "$number. $title",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (done != null) {
                    Text(
                        if (done) "Done" else "Not yet",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (done) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error,
                    )
                }
            }
            Text(body, style = MaterialTheme.typography.bodyMedium)
            if (done != true) {
                Button(onClick = onAction) { Text(actionLabel) }
            }
        }
    }
}

// ---------------------------------------------------------------- Orb

@Composable
private fun ShowOrbCard(state: SetupState, cb: SettingsCallbacks) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Show orb", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (state.accessibilityOn) "Turn the floating orb on or off. The service stays enabled."
                    else "Turn on the Orbit Touch service first; the orb needs it.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Switch(checked = state.config.orbEnabled, onCheckedChange = cb.setOrbEnabled)
        }
    }
}

private data class TapSlot(val key: String, val title: String)

private val TAP_SLOTS = listOf(
    TapSlot(OrbSettings.KEY_SINGLE_TAP, "Single tap"),
    TapSlot(OrbSettings.KEY_DOUBLE_TAP, "Double tap"),
    TapSlot(OrbSettings.KEY_LONG_PRESS, "Long press"),
)

@Composable
private fun TapActionsCard(config: OrbConfig, cb: SettingsCallbacks) {
    val context = LocalContext.current
    var picking by remember { mutableStateOf<TapSlot?>(null) }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Tap actions", style = MaterialTheme.typography.titleMedium)
            Text(
                "Choose what each touch on the orb does: any action, app or recorded gesture.",
                style = MaterialTheme.typography.bodyMedium,
            )
            TAP_SLOTS.forEach { slot ->
                val entry = when (slot.key) {
                    OrbSettings.KEY_SINGLE_TAP -> config.singleTap
                    OrbSettings.KEY_DOUBLE_TAP -> config.doubleTap
                    else -> config.longPress
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { picking = slot }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    EntryBadge(entry)
                    Column(Modifier.weight(1f)) {
                        Text(slot.title, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            entry.label(context).replace('\n', ' '),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text("Change", color = MaterialTheme.colorScheme.primary)
                }
            }

            if (config.doubleTap != MenuEntry.NONE) {
                HorizontalDivider()
                LabeledSlider(
                    label = "Double-tap speed",
                    valueText = "${config.doubleTapWindowMs} ms",
                    value = config.doubleTapWindowMs.toFloat(),
                    range = OrbSettings.DOUBLE_TAP_MS_RANGE.first.toFloat()..
                        OrbSettings.DOUBLE_TAP_MS_RANGE.last.toFloat(),
                    steps = 13, // 20 ms steps
                    onChange = { cb.setDoubleTapMs((it / 20f).roundToInt() * 20L) },
                )
                Text(
                    "Lower opens the single-tap action sooner, but double taps must be quicker. " +
                        "Set double tap to \"Nothing\" and single tap reacts instantly.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }

    picking?.let { slot ->
        EntryPickerDialog(
            title = slot.title,
            forOrb = true,
            onPick = {
                cb.setTapAction(slot.key, it)
                picking = null
            },
            onDismiss = { picking = null },
        )
    }
}

@Composable
private fun AppearanceCard(config: OrbConfig, cb: SettingsCallbacks) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Appearance", style = MaterialTheme.typography.titleMedium)
            Text(
                "Changes apply to the orb right away.",
                style = MaterialTheme.typography.bodyMedium,
            )
            LabeledSlider(
                label = "Size",
                valueText = "${config.orbSizeDp} dp",
                value = config.orbSizeDp.toFloat(),
                range = OrbSettings.ORB_SIZE_DP_RANGE.first.toFloat()..
                    OrbSettings.ORB_SIZE_DP_RANGE.last.toFloat(),
                steps = 7, // 5 dp steps
                onChange = { cb.setOrbSizeDp((it / 5f).roundToInt() * 5) },
            )
            LabeledSlider(
                label = "Opacity when idle",
                valueText = "${(config.idleAlpha * 100).roundToInt()} %",
                value = config.idleAlpha,
                range = OrbSettings.IDLE_ALPHA_RANGE,
                steps = 8, // 10 % steps
                onChange = { cb.setIdleAlpha((it * 10f).roundToInt() / 10f) },
            )
            LabeledSlider(
                label = "Fade after",
                valueText = "${config.fadeDelayMs / 1000} s",
                value = config.fadeDelayMs.toFloat(),
                range = OrbSettings.FADE_DELAY_MS_RANGE.first.toFloat()..
                    OrbSettings.FADE_DELAY_MS_RANGE.last.toFloat(),
                steps = 8, // 1 s steps
                onChange = { cb.setFadeDelayMs((it / 1000f).roundToInt() * 1000L) },
            )
            OutlinedButton(onClick = cb.resetOrb) { Text("Reset orb and tap settings") }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(valueText, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range, steps = steps)
    }
}

// ---------------------------------------------------------------- Gestures

@Composable
private fun GesturesCard(gestures: List<RecordedGesture>, cb: SettingsCallbacks) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Recorded gestures", style = MaterialTheme.typography.titleMedium)
            Text(
                "Record a tap, swipe or path once, then add it to the menu or a tap action. " +
                    "It replays at the same spot on the screen.",
                style = MaterialTheme.typography.bodyMedium,
            )
            gestures.forEach { g ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EntryBadge(MenuEntry.Gesture(g.id))
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(start = 16.dp),
                    ) {
                        Text(g.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "${g.durationMs} ms",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    TextButton(onClick = { cb.deleteGesture(g) }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Button(onClick = cb.recordGesture) { Text("Record new gesture") }
        }
    }
}

@Composable
private fun QuickTileHint() {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Quick Settings tile", style = MaterialTheme.typography.titleMedium)
            Text(
                "Pull down Quick Settings → tap the pencil (edit) → drag \"Orbit Touch\" into your " +
                    "tiles. Then you can show or hide the orb from anywhere.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
