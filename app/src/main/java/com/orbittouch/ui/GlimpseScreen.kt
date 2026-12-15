package com.orbittouch.ui

import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.orbittouch.actions.MenuEntry
import com.orbittouch.util.GlimpseConfig
import com.orbittouch.util.GlimpseSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.math.roundToInt

/** Up to this many chosen apps are listed one by one in the Apps card. */
private const val SHORT_LIST = 8
private const val ICON_STRIP = 7

/** What the Glimpse tab can ask the activity to do. */
class GlimpseCallbacks(
    val openNotificationAccess: () -> Unit,
    val setEnabled: (Boolean) -> Unit,
    val setAppAllowed: (pkg: String, allowed: Boolean) -> Unit,
    val setAllApps: (Boolean) -> Unit,
    /** Switches "All apps" off and keeps exactly these apps ticked. */
    val setChosenApps: (Set<String>) -> Unit,
    val setScreenOnSeconds: (Int) -> Unit,
    val setQuietEnabled: (Boolean) -> Unit,
    val setQuietStart: (Int) -> Unit,
    val setQuietEnd: (Int) -> Unit,
    val setFollowDnd: (Boolean) -> Unit,
    val setPocketMode: (Boolean) -> Unit,
    val setPreviewCard: (Boolean) -> Unit,
    val setPreviewHideText: (Boolean) -> Unit,
)

@Composable
fun GlimpseTab(state: SetupState, cb: GlimpseCallbacks) {
    val g = state.glimpse
    val active = g.enabled && state.notificationAccessOn
    GlimpseMainCard(state, cb)
    AnimatedVisibility(
        visible = active,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            GlimpseAppsCard(g, cb)
            SectionCard(
                title = "Screen on time",
                subtitle = "0 lets the phone's own timeout decide.",
            ) {
                LabeledSlider(
                    label = "Stay on for",
                    valueText = if (g.screenOnSeconds == 0) "Phone default" else "${g.screenOnSeconds} s",
                    value = g.screenOnSeconds.toFloat(),
                    range = GlimpseSettings.SCREEN_ON_S_RANGE.first.toFloat()..
                        GlimpseSettings.SCREEN_ON_S_RANGE.last.toFloat(),
                    steps = GlimpseSettings.SCREEN_ON_S_RANGE.last - GlimpseSettings.SCREEN_ON_S_RANGE.first - 1,
                    onChange = { cb.setScreenOnSeconds(it.roundToInt()) },
                )
            }
            GlimpsePreviewCard(g, cb)
            SectionCard(
                title = "Pocket mode",
                subtitle = "Stays dark in a pocket, bag, or face down.",
            ) {
                SwitchRow(
                    title = "Pocket mode",
                    hint = if (g.pocketMode) "Don't wake when the sensor is covered" else "Off",
                    checked = g.pocketMode,
                    onChange = cb.setPocketMode,
                )
            }
            GlimpseQuietCard(g, cb)
        }
    }
}

@Composable
private fun GlimpsePreviewCard(g: GlimpseConfig, cb: GlimpseCallbacks) {
    SectionCard(
        title = "Preview card",
        subtitle = "Compact notification pill at the top of the lock screen.",
    ) {
        SwitchRow(
            title = "Show preview card",
            hint = if (g.previewCard) "Tap to open, swipe to dismiss" else "Off",
            checked = g.previewCard,
            onChange = cb.setPreviewCard,
        )
        AnimatedVisibility(
            visible = g.previewCard,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlimpsePillMockup(hideText = g.previewHideText)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SwitchRow(
                    title = "Hide message text",
                    hint = "Only show which app it's from",
                    checked = g.previewHideText,
                    onChange = cb.setPreviewHideText,
                )
            }
        }
    }
}

/** Interactive miniature preview of [com.orbittouch.overlay.GlimpseCard]'s lock-screen pill. */
@Composable
private fun GlimpsePillMockup(hideText: Boolean) {
    var expanded by remember { mutableStateOf(false) }
    val chevronAngle by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "pillPreviewChevron",
    )
    val stageGradient = Brush.linearGradient(
        colors = listOf(Color(0xFF131A29), Color(0xFF0E1320), Color(0xFF182238)),
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF121724),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(stageGradient)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                onClick = { expanded = !expanded },
                shape = RoundedCornerShape(if (expanded) 22.dp else 28.dp),
                color = Color(0xF234343A),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .animateContentSize(),
            ) {
                Row(
                    modifier = Modifier.padding(
                        start = 8.dp,
                        top = if (expanded) 10.dp else 7.dp,
                        end = 10.dp,
                        bottom = if (expanded) 12.dp else 7.dp,
                    ),
                    verticalAlignment = if (expanded) Alignment.Top else Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF3B82F6)),
                        contentAlignment = Alignment.Center,
                    ) {
                        UiIcon(UiGlyphs.BELL, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = buildAnnotatedString {
                            if (hideText) {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Messages") }
                                append(if (expanded) "\n" else "  ")
                                append("New notification")
                                if (expanded) {
                                    append("\n")
                                    withStyle(SpanStyle(color = Color.White.copy(alpha = 0.63f))) {
                                        append("17:45")
                                    }
                                }
                            } else {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Alex") }
                                append(if (expanded) "\n" else "  ")
                                append("Are you free for coffee later?")
                                if (expanded) {
                                    append("\n")
                                    withStyle(SpanStyle(color = Color.White.copy(alpha = 0.63f))) {
                                        append("Messages · 17:45")
                                    }
                                }
                            }
                        },
                        color = Color.White,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        maxLines = if (expanded) 4 else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(start = 10.dp),
                    )
                    UiIcon(
                        UiGlyphs.CHEVRON_DOWN,
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .size(22.dp)
                            .rotate(chevronAngle),
                    )
                }
            }
            Text(
                if (expanded) "Tap pill to collapse" else "Tap pill to preview expanded",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF93A1BD),
            )
        }
    }
}

@Composable
private fun GlimpseMainCard(state: SetupState, cb: GlimpseCallbacks) {
    val g = state.glimpse
    SectionCard(
        title = "Glimpse",
        subtitle = "Lights up the lock screen for new notifications.",
    ) {
        SwitchRow(
            title = "Wake screen for notifications",
            hint = when {
                !state.notificationAccessOn -> "Needs notification access first"
                !g.enabled -> "Off"
                g.allApps -> "Every app can wake the screen"
                g.apps.isEmpty() -> "Choose at least one app below"
                else -> "${g.apps.size} app${if (g.apps.size == 1) "" else "s"} can wake the screen"
            },
            checked = g.enabled && state.notificationAccessOn,
            enabled = state.notificationAccessOn,
            onChange = cb.setEnabled,
        )
        if (!state.notificationAccessOn) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                "Turn on \"Orbit Touch Glimpse\" in Notification access. Nothing is saved or sent anywhere.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilledTonalButton(onClick = cb.openNotificationAccess) { Text("Open notification access") }
        }
        if (!state.accessibilityOn) {
            Text(
                "Accessibility service is off — needed for the preview card and auto screen-off.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun GlimpseAppsCard(g: GlimpseConfig, cb: GlimpseCallbacks) {
    val context = LocalContext.current
    var choosing by remember { mutableStateOf(false) }
    val apps by produceState<List<AppItem>?>(initialValue = null) {
        value = withContext(Dispatchers.Default) { loadLaunchableApps(context) }
    }
    val labels = remember(apps) { apps?.associate { it.packageName to it.label }.orEmpty() }

    SectionCard(
        title = "Apps",
        subtitle = "Only these apps wake the screen.",
    ) {
        if (g.allApps) {
            val activeColor = OrbitStatusColors.active()
            val total = apps?.size
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = activeColor.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, activeColor.copy(alpha = 0.30f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { choosing = true },
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(activeColor.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            UiIcon(UiGlyphs.CHECK, tint = activeColor, modifier = Modifier.size(14.dp))
                        }
                        Text(
                            if (total != null) "All $total apps selected" else "All apps selected",
                            style = MaterialTheme.typography.titleSmall,
                            color = activeColor,
                        )
                    }
                    val loadedApps = apps
                    if (!loadedApps.isNullOrEmpty()) {
                        AppIconStrip(packages = remember(loadedApps) { loadedApps.map { it.packageName } })
                    }
                    Text(
                        "Includes new apps you install later.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else if (g.apps.isEmpty()) {
            Text(
                "No apps chosen yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else if (g.apps.size > SHORT_LIST) {
            // A long choice (e.g. "all but one") as a compact summary; edit it in "Choose apps".
            val sorted = remember(g.apps, labels) { g.apps.sortedBy { (labels[it] ?: it).lowercase() } }
            val total = apps?.size
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { choosing = true }
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    if (total != null) "${g.apps.size} of $total apps chosen" else "${g.apps.size} apps chosen",
                    style = MaterialTheme.typography.bodyLarge,
                )
                AppIconStrip(packages = sorted)
            }
        } else {
            g.apps.sortedBy { (labels[it] ?: it).lowercase() }.forEach { pkg ->
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    EntryBadge(MenuEntry.App(pkg), size = 34.dp)
                    Text(
                        labels[pkg] ?: pkg,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { cb.setAppAllowed(pkg, false) }) {
                        UiIcon(
                            UiGlyphs.CLOSE,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                            contentDescription = "Remove",
                        )
                    }
                }
            }
        }
        FilledTonalButton(onClick = { choosing = true }) { Text("Choose apps") }
    }

    if (choosing) {
        AppChooserDialog(
            apps = apps,
            chosen = g.apps,
            allApps = g.allApps,
            onToggle = cb.setAppAllowed,
            onAllApps = cb.setAllApps,
            onChosenApps = cb.setChosenApps,
            onDismiss = { choosing = false },
        )
    }
}

@Composable
internal fun AppChooserDialog(
    apps: List<AppItem>?,
    chosen: Set<String>,
    allApps: Boolean,
    onToggle: (String, Boolean) -> Unit,
    onAllApps: (Boolean) -> Unit,
    onChosenApps: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
    title: String = "Apps that wake the screen",
    /** Shows the "All apps" switch (Glimpse); "Hide in apps" uses the plain list. */
    showAllApps: Boolean = true,
) {
    // With "All apps" on, every app shows ticked. Unticking one turns "All apps" off and keeps
    // all the others ticked; ticking the last missing one turns "All apps" back on.
    fun toggle(pkg: String, on: Boolean) {
        val all = apps.orEmpty().map { it.packageName }.toSet()
        when {
            allApps && !on -> onChosenApps(all - pkg)
            allApps -> Unit
            showAllApps && on && all.isNotEmpty() && (chosen + pkg).containsAll(all) -> {
                onToggle(pkg, true)
                onAllApps(true)
            }
            else -> onToggle(pkg, on)
        }
    }
    var query by rememberSaveable { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(0.92f).fillMaxHeight(0.84f),
        ) {
            Column(Modifier.padding(top = 20.dp, bottom = 12.dp)) {
                val total = apps?.size
                val selectedCount = if (allApps) total ?: 0 else apps?.count { it.packageName in chosen } ?: chosen.size
                val activeColor = OrbitStatusColors.active()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                }
                val badgeBg = when {
                    allApps -> activeColor.copy(alpha = 0.14f)
                    selectedCount > 0 -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                }
                val badgeFg = when {
                    allApps -> activeColor
                    selectedCount > 0 -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val badgeText = when {
                    allApps && total != null -> "All $total selected"
                    allApps -> "All selected"
                    selectedCount == 0 -> "None selected"
                    total != null -> "$selectedCount of $total selected"
                    else -> "$selectedCount selected"
                }
                Surface(
                    shape = CircleShape,
                    color = badgeBg,
                    modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 6.dp, bottom = 2.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (allApps) {
                            UiIcon(UiGlyphs.CHECK, tint = badgeFg, modifier = Modifier.size(14.dp))
                        }
                        Text(badgeText, style = MaterialTheme.typography.labelMedium, color = badgeFg)
                    }
                }
                if (showAllApps) Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .toggleable(value = allApps, role = Role.Switch, onValueChange = onAllApps)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("All apps", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Any app can wake the screen, also new ones",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = allApps, onCheckedChange = null)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search apps") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                )
                Box(Modifier.weight(1f)) {
                    if (apps == null) {
                        CircularProgressIndicator(Modifier.align(Alignment.Center))
                    } else {
                        val q = query.trim()
                        // Chosen apps first so they're easy to find again.
                        val shown = remember(apps, q) {
                            apps.filter { q.isEmpty() || it.label.contains(q, ignoreCase = true) }
                                .sortedBy { if (it.packageName in chosen) 0 else 1 }
                        }
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        ) {
                            items(shown, key = { it.packageName }) { app ->
                                val on = allApps || app.packageName in chosen
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .toggleable(
                                            value = on,
                                            role = Role.Checkbox,
                                            onValueChange = { toggle(app.packageName, it) },
                                        )
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    EntryBadge(MenuEntry.App(app.packageName), size = 36.dp)
                                    Text(app.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                    Checkbox(checked = on, onCheckedChange = null)
                                }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Done") }
                }
            }
        }
    }
}

@Composable
private fun GlimpseQuietCard(g: GlimpseConfig, cb: GlimpseCallbacks) {
    val context = LocalContext.current
    fun pick(current: Int, onSet: (Int) -> Unit) {
        TimePickerDialog(
            context,
            { _, h, m -> onSet(h * 60 + m) },
            current / 60,
            current % 60,
            DateFormat.is24HourFormat(context),
        ).show()
    }

    SectionCard(title = "Quiet time", subtitle = "Times when notifications never wake the screen.") {
        SwitchRow(
            title = "Follow Do Not Disturb",
            hint = "Don't wake for notifications that Do Not Disturb silences",
            checked = g.followDnd,
            onChange = cb.setFollowDnd,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        SwitchRow(
            title = "Quiet hours",
            hint = if (g.quietEnabled) "${formatTime(context, g.quietStartMin)} – ${formatTime(context, g.quietEndMin)}"
            else "Off",
            checked = g.quietEnabled,
            onChange = cb.setQuietEnabled,
        )
        if (g.quietEnabled) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(onClick = { pick(g.quietStartMin, cb.setQuietStart) }, modifier = Modifier.weight(1f)) {
                    Text("From ${formatTime(context, g.quietStartMin)}")
                }
                FilledTonalButton(onClick = { pick(g.quietEndMin, cb.setQuietEnd) }, modifier = Modifier.weight(1f)) {
                    Text("Until ${formatTime(context, g.quietEndMin)}")
                }
            }
        }
    }
}

@Composable
internal fun SwitchRow(
    title: String,
    hint: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun AppIconStrip(packages: List<String>) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        packages.take(ICON_STRIP).forEach { EntryBadge(MenuEntry.App(it), size = 30.dp) }
        val extra = packages.size - ICON_STRIP
        if (extra > 0) {
            Text(
                "+$extra",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatTime(context: android.content.Context, minutes: Int): String {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, minutes / 60)
        set(Calendar.MINUTE, minutes % 60)
    }
    return DateFormat.getTimeFormat(context).format(cal.time)
}
