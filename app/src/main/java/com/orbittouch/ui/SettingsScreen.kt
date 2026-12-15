package com.orbittouch.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.res.Configuration
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.orbittouch.actions.MenuEntry
import com.orbittouch.actions.OrbAction
import com.orbittouch.util.GesturePoint
import com.orbittouch.util.GlimpseConfig
import com.orbittouch.util.OrbConfig
import com.orbittouch.util.OrbSettings
import com.orbittouch.util.RecordedGesture
import com.orbittouch.util.SetupChecks
import kotlin.math.roundToInt

/** Live state shown on the settings screen. */
data class SetupState(
    val accessibilityOn: Boolean,
    val batteryUnrestricted: Boolean,
    val canWriteSettings: Boolean,
    val config: OrbConfig,
    val gestures: List<RecordedGesture>,
    val notificationAccessOn: Boolean,
    val glimpse: GlimpseConfig,
    val notificationsAllowed: Boolean,
)

/** Everything the settings screen can ask the activity to do. */
class SettingsCallbacks(
    val openAppInfo: () -> Unit,
    val openAccessibility: () -> Unit,
    val requestBattery: () -> Unit,
    val openWriteSettings: () -> Unit,
    val setOrbEnabled: (Boolean) -> Unit,
    val setVolumeButtonsEnabled: (Boolean) -> Unit,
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
    val glimpse: GlimpseCallbacks,
    val requestNotifications: () -> Unit,
    val openBatterySettings: () -> Unit,
    val setWatchdog: (Boolean) -> Unit,
)

private enum class SettingsTab(val label: String, val iconPath: String) {
    ORB("Orb", UiGlyphs.ORB_TAB),
    MENU("Menu", UiGlyphs.MENU_TAB),
    GESTURES("Gestures", UiGlyphs.GESTURE_TAB),
    GLIMPSE("Glimpse", UiGlyphs.BELL),
}

@Composable
fun SettingsScreen(state: SetupState, adbCommand: String, cb: SettingsCallbacks) {
    var currentTab by rememberSaveable { mutableStateOf(SettingsTab.ORB) }
    var setupExpanded by rememberSaveable(state.accessibilityOn) {
        mutableStateOf(!state.accessibilityOn)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 0.dp,
            ) {
                SettingsTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentTab = tab },
                        icon = {
                            UiIcon(
                                pathData = tab.iconPath,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        },
                        label = {
                            Text(
                                tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            TopHeader(
                state = state,
                onStatusClick = {
                    currentTab = SettingsTab.ORB
                    setupExpanded = !setupExpanded
                },
            )

            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    fadeIn(tween(200)) togetherWith fadeOut(tween(140))
                },
                label = "settingsTab",
                modifier = Modifier.weight(1f),
            ) { tab ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    when (tab) {
                        SettingsTab.ORB -> {
                            HeroStatusCard(state, cb)
                            SetupAccordionCard(
                                state = state,
                                expanded = setupExpanded,
                                onToggleExpand = { setupExpanded = !setupExpanded },
                                cb = cb,
                            )
                            KeepRunningCard(state, adbCommand, cb)
                            TapActionsCard(state.config, cb)
                            AppearanceCard(state.config, cb)
                        }

                        SettingsTab.MENU -> {
                            MenuEditorCard(
                                layout = state.config.menu,
                                onLayoutChange = cb.setMenu,
                                onReset = cb.resetMenu,
                            )
                            DeviceSubmenuPreviewCard()
                        }

                        SettingsTab.GESTURES -> {
                            GesturesCard(state.gestures, cb)
                            QuickTileCard(state)
                        }

                        SettingsTab.GLIMPSE -> GlimpseTab(state, cb.glimpse)
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Top Header

@Composable
private fun TopHeader(
    state: SetupState,
    onStatusClick: () -> Unit,
) {
    val activeColor = OrbitStatusColors.active()
    val warningColor = OrbitStatusColors.warning()
    val isLive = state.accessibilityOn && !state.config.hiddenByTile &&
        (state.config.orbEnabled || state.config.volumeButtonsEnabled)
    val statusColor by animateColorAsState(
        targetValue = when {
            !state.accessibilityOn -> warningColor
            isLive -> activeColor
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "statusColor",
    )
    val statusText = when {
        !state.accessibilityOn -> "Setup needed"
        isLive -> "Active"
        else -> "Deactivated"
    }

    val pulseTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isLive) 0.35f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseAlpha",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "Orbit Touch",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                when {
                    !state.accessibilityOn -> "Enable the service to float over apps"
                    isLive && state.config.orbEnabled && state.config.volumeButtonsEnabled -> "Orb & volume bar floating"
                    isLive && state.config.volumeButtonsEnabled -> "Volume bar floating over apps"
                    isLive -> "Floating over every app"
                    else -> "Service ready · hidden"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Surface(
            onClick = onStatusClick,
            shape = CircleShape,
            color = statusColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.32f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusColor.copy(alpha = pulseAlpha)),
                )
                Text(
                    statusText,
                    style = MaterialTheme.typography.labelLarge,
                    color = statusColor,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Hero & Quick Toggles

@Composable
private fun HeroStatusCard(state: SetupState, cb: SettingsCallbacks) {
    val isLive = state.accessibilityOn && state.config.orbEnabled && !state.config.hiddenByTile
    var previewIdle by remember { mutableStateOf(false) }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "orbPressScale",
    )
    val previewAlpha by animateFloatAsState(
        targetValue = when {
            !isLive -> 0.28f
            previewIdle -> state.config.idleAlpha
            else -> 1f
        },
        animationSpec = tween(250),
        label = "heroOrbAlpha",
    )
    val previewSize by animateDpAsState(
        targetValue = state.config.orbSizeDp.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "heroOrbSize",
    )

    val breath = rememberInfiniteTransition(label = "orbitBreath")
    val ringExpand by breath.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ringExpand",
    )

    val stageGradient = Brush.linearGradient(
        colors = listOf(Color(0xFF131A29), Color(0xFF0E1320), Color(0xFF182238)),
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Dark Orbital Stage Hero
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFF121724),
            border = BorderStroke(
                1.dp,
                if (isLive) Color(0xFF6EB6FF).copy(alpha = 0.28f)
                else Color.White.copy(alpha = 0.08f),
            ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(stageGradient)
                    .padding(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Interactive live orb stage
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .semantics(mergeDescendants = true) {
                                contentDescription = if (previewIdle) {
                                    "Live orb preview in idle fade state. Tap to wake."
                                } else {
                                    "Live orb preview. Tap to test idle fade."
                                }
                            }
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                role = Role.Button,
                            ) { previewIdle = !previewIdle },
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val glowAlpha = if (isLive) 0.14f + 0.08f * ringExpand else 0.04f
                            drawCircle(
                                color = Color(0xFF6EB6FF).copy(alpha = glowAlpha),
                                radius = size.minDimension * (0.34f + 0.06f * ringExpand),
                                center = Offset(cx, cy),
                                style = Stroke(width = 1.5.dp.toPx()),
                            )
                            drawCircle(
                                color = Color(0xFF6EB6FF).copy(alpha = glowAlpha * 0.55f),
                                radius = size.minDimension * (0.44f + 0.04f * ringExpand),
                                center = Offset(cx, cy),
                                style = Stroke(width = 1.dp.toPx()),
                            )
                        }
                        OrbPreviewGlyph(
                            size = previewSize.coerceAtMost(76.dp),
                            alpha = previewAlpha,
                            modifier = Modifier.scale(pressScale),
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            if (isLive) "Live Preview" else if (!state.accessibilityOn) "Service Off" else "Orb Hidden",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Text(
                            when {
                                !state.accessibilityOn ->
                                    "Turn on Accessibility below so Orbit Touch can float over apps."
                                previewIdle ->
                                    "Showing idle fade (${(state.config.idleAlpha * 100).roundToInt()}%). Tap orb to wake."
                                else ->
                                    "${state.config.orbSizeDp} dp · fades to ${(state.config.idleAlpha * 100).roundToInt()}% after ${state.config.fadeDelayMs / 1000}s. Tap orb to test fade."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFB5C0D8),
                        )
                        if (!state.accessibilityOn) {
                            Spacer(Modifier.height(2.dp))
                            Button(
                                onClick = cb.openAccessibility,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF6EB6FF),
                                    contentColor = Color(0xFF002345),
                                ),
                            ) {
                                Text("Enable Service", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // Side-by-side quick control tiles: Floating Orb & Volume Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            QuickToggleTile(
                title = "Floating Orb",
                subtitle = when {
                    !state.config.orbEnabled -> "Hidden"
                    state.config.hiddenByTile -> "Hidden by tile"
                    else -> "Visible"
                },
                iconPath = UiGlyphs.ORB_TAB,
                checked = state.config.orbEnabled && !state.config.hiddenByTile,
                onCheckedChange = cb.setOrbEnabled,
                modifier = Modifier.weight(1f),
            )
            QuickToggleTile(
                title = "Volume Bar",
                subtitle = when {
                    !state.config.volumeButtonsEnabled -> "Hidden"
                    state.config.hiddenByTile -> "Hidden by tile"
                    else -> "Visible"
                },
                iconPath = UiGlyphs.VOLUME_BAR,
                checked = state.config.volumeButtonsEnabled && !state.config.hiddenByTile,
                onCheckedChange = cb.setVolumeButtonsEnabled,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun QuickToggleTile(
    title: String,
    subtitle: String,
    iconPath: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.surfaceContainer,
        label = "toggleBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.outlineVariant,
        label = "toggleBorder",
    )
    val iconBg by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        label = "toggleIconBg",
    )
    val iconTint by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "toggleIconTint",
    )

    Surface(
        onClick = { onCheckedChange(!checked) },
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    UiIcon(iconPath, tint = iconTint, modifier = Modifier.size(20.dp))
                }
                Switch(
                    checked = checked,
                    onCheckedChange = null,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Collapsible Setup

@Composable
private fun SetupAccordionCard(
    state: SetupState,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    cb: SettingsCallbacks,
) {
    val requiredDone = listOf(state.accessibilityOn, state.batteryUnrestricted).count { it }
    val checks = listOf(
        state.accessibilityOn, state.batteryUnrestricted, state.canWriteSettings, state.notificationsAllowed,
    )
    val totalChecked = checks.count { it }
    val allCoreReady = requiredDone == 2
    val chevronAngle by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "setupChevron",
    )
    val badgeColor = if (allCoreReady) OrbitStatusColors.active() else OrbitStatusColors.warning()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (!allCoreReady) badgeColor.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    UiIcon(UiGlyphs.SHIELD, tint = badgeColor, modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        if (allCoreReady) "Phone setup ready" else "Finish phone setup",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        "$totalChecked of ${checks.size} permissions enabled · tap to see them",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                UiIcon(
                    UiGlyphs.CHEVRON_DOWN,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(chevronAngle),
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LinearProgressIndicator(
                        progress = { totalChecked / checks.size.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = badgeColor,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        strokeCap = StrokeCap.Round,
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        SetupStepRow(
                            title = "Allow restricted settings",
                            body = "Only if Accessibility is greyed out: App info → ⋮ → Allow restricted settings.",
                            done = null,
                            actionLabel = "App info",
                            onAction = cb.openAppInfo,
                        )
                    }

                    SetupStepRow(
                        title = "Accessibility service",
                        body = "Installed apps → Orbit Touch → On.",
                        done = state.accessibilityOn,
                        actionLabel = "Enable",
                        onAction = cb.openAccessibility,
                    )

                    SetupStepRow(
                        title = "Unrestricted battery",
                        body = "Stops Android from killing the floating orb in the background.",
                        done = state.batteryUnrestricted,
                        actionLabel = "Allow",
                        onAction = cb.requestBattery,
                    )

                    SetupStepRow(
                        title = "Rotation lock (optional)",
                        body = "Allows the Rotation button to toggle auto-rotate.",
                        done = state.canWriteSettings,
                        actionLabel = "Allow",
                        onAction = cb.openWriteSettings,
                    )

                    SetupStepRow(
                        title = "Notifications",
                        body = "Lets Orbit Touch warn you if Android switches it off.",
                        done = state.notificationsAllowed,
                        actionLabel = "Allow",
                        onAction = cb.requestNotifications,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Keep running (Phase 4)

@Composable
private fun KeepRunningCard(state: SetupState, adbCommand: String, cb: SettingsCallbacks) {
    val context = LocalContext.current
    SectionCard(
        title = "Keep Orbit Touch running",
        subtitle = "Phones switch background apps off to save battery. These steps stop that, " +
            "and the warning tells you if it happens anyway.",
    ) {
        SwitchRow(
            title = "Warn me if Orbit Touch stops",
            hint = when {
                !state.notificationsAllowed -> "Needs notifications: allow them in the setup card above"
                !state.notificationAccessOn -> "Works best with Glimpse's notification access on"
                else -> "A notification if the accessibility service is off or didn't start"
            },
            checked = state.config.watchdogEnabled,
            onChange = cb.setWatchdog,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        val samsung = SetupChecks.isSamsung
        val onePlus = SetupChecks.isOnePlus
        if (samsung || !onePlus) {
            GuideSteps(
                title = if (samsung) "On this Samsung" else "Samsung",
                steps = listOf(
                    "Open Battery settings below",
                    "Background usage limits → Never sleeping apps",
                    "Tap + and add Orbit Touch",
                ),
                actionLabel = "Open Battery settings",
                onAction = cb.openBatterySettings,
            )
        }
        if (onePlus || !samsung) {
            GuideSteps(
                title = if (onePlus) "On this OnePlus" else "OnePlus",
                steps = listOf(
                    "App info → Battery → Don't optimize",
                    "Allow auto-launch for Orbit Touch (App info → Battery, or Settings → Apps → Auto launch), " +
                        "so it can check itself after a restart",
                    "Open Recents, and lock Orbit Touch there (the lock icon on its card)",
                ),
                actionLabel = "Open App info",
                onAction = cb.openAppInfo,
            )
        }
        Text(
            "From a computer, this also keeps Android from putting it to sleep:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SelectionContainer(Modifier.weight(1f)) {
                        Text(
                            adbCommand,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    IconButton(
                        onClick = {
                            val cm = context.getSystemService(ClipboardManager::class.java)
                            cm.setPrimaryClip(ClipData.newPlainText("adb", adbCommand))
                            Toast.makeText(context, "Copied ADB command", Toast.LENGTH_SHORT).show()
                        },
                    ) {
                        UiIcon(
                            UiGlyphs.COPY,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                            contentDescription = "Copy command",
                        )
                    }
                }
            }
    }
}

@Composable
private fun GuideSteps(title: String, steps: List<String>, actionLabel: String, onAction: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        steps.forEachIndexed { i, step ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${i + 1}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    step,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        FilledTonalButton(onClick = onAction) { Text(actionLabel) }
    }
}

@Composable
private fun SetupStepRow(
    title: String,
    body: String,
    done: Boolean?,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val activeColor = OrbitStatusColors.active()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(
                    when (done) {
                        true -> activeColor.copy(alpha = 0.18f)
                        false -> MaterialTheme.colorScheme.errorContainer
                        null -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (done == true) {
                UiIcon(UiGlyphs.CHECK, tint = activeColor, modifier = Modifier.size(15.dp))
            } else {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (done == false) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                )
            }
        }

        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (done != true) {
            FilledTonalButton(
                onClick = onAction,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

// ---------------------------------------------------------------- Tap Actions

private data class TapSlot(val key: String, val title: String, val hint: String)

private val TAP_SLOTS = listOf(
    TapSlot(OrbSettings.KEY_SINGLE_TAP, "Single tap", "Quick primary action"),
    TapSlot(OrbSettings.KEY_DOUBLE_TAP, "Double tap", "Fast second shortcut"),
    TapSlot(OrbSettings.KEY_LONG_PRESS, "Long press", "Hold on the orb"),
)

@Composable
private fun TapActionsCard(config: OrbConfig, cb: SettingsCallbacks) {
    val context = LocalContext.current
    var picking by remember { mutableStateOf<TapSlot?>(null) }

    SectionCard(
        title = "Orb Touches",
        subtitle = "Assign any system action, app, or recorded gesture.",
    ) {
        TAP_SLOTS.forEachIndexed { index, slot ->
            val entry = when (slot.key) {
                OrbSettings.KEY_SINGLE_TAP -> config.singleTap
                OrbSettings.KEY_DOUBLE_TAP -> config.doubleTap
                else -> config.longPress
            }
            if (index > 0) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    modifier = Modifier.padding(start = 56.dp),
                )
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { picking = slot }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                EntryBadge(entry, size = 42.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(slot.title, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        slot.hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        entry.label(context).replace('\n', ' '),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
                UiIcon(
                    UiGlyphs.CHEVRON_RIGHT,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = config.doubleTap != MenuEntry.NONE,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
                LabeledSlider(
                    label = "Double-tap window",
                    valueText = "${config.doubleTapWindowMs} ms",
                    value = config.doubleTapWindowMs.toFloat(),
                    range = OrbSettings.DOUBLE_TAP_MS_RANGE.first.toFloat()..
                        OrbSettings.DOUBLE_TAP_MS_RANGE.last.toFloat(),
                    steps = 13,
                    onChange = { cb.setDoubleTapMs((it / 20f).roundToInt() * 20L) },
                )
                Text(
                    "Lower triggers single tap faster; set double tap to \"Nothing\" for instant single tap.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

// ---------------------------------------------------------------- Appearance

@Composable
private fun AppearanceCard(config: OrbConfig, cb: SettingsCallbacks) {
    SectionCard(
        title = "Appearance & Behavior",
        subtitle = "Adjustments update the live orb and volume bar immediately.",
    ) {
        LabeledSlider(
            label = "Orb size",
            valueText = "${config.orbSizeDp} dp",
            value = config.orbSizeDp.toFloat(),
            range = OrbSettings.ORB_SIZE_DP_RANGE.first.toFloat()..
                OrbSettings.ORB_SIZE_DP_RANGE.last.toFloat(),
            steps = 7,
            onChange = { cb.setOrbSizeDp((it / 5f).roundToInt() * 5) },
        )
        LabeledSlider(
            label = "Idle opacity",
            valueText = "${(config.idleAlpha * 100).roundToInt()}%",
            value = config.idleAlpha,
            range = OrbSettings.IDLE_ALPHA_RANGE,
            steps = 8,
            onChange = { cb.setIdleAlpha((it * 10f).roundToInt() / 10f) },
        )
        LabeledSlider(
            label = "Fade delay",
            valueText = "${config.fadeDelayMs / 1000} s",
            value = config.fadeDelayMs.toFloat(),
            range = OrbSettings.FADE_DELAY_MS_RANGE.first.toFloat()..
                OrbSettings.FADE_DELAY_MS_RANGE.last.toFloat(),
            steps = 8,
            onChange = { cb.setFadeDelayMs((it / 1000f).roundToInt() * 1000L) },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = cb.resetOrb) {
                UiIcon(
                    UiGlyphs.REFRESH,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Reset orb & taps")
            }
        }
    }
}

@Composable
internal fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Text(
                    valueText,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            steps = steps,
        )
    }
}

// ---------------------------------------------------------------- Device Submenu Preview

@Composable
private fun DeviceSubmenuPreviewCard() {
    SectionCard(
        title = "Device Submenu",
        subtitle = "Add \"Device\" to your menu to get quick access to all ${OrbAction.DEVICE_LAYOUT.size} controls below.",
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OrbAction.DEVICE_LAYOUT.chunked(4).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { action ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            EntryBadge(MenuEntry.Action(action), size = 34.dp)
                            Text(
                                action.label.replace('\n', ' '),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Gestures & Tile

@Composable
private fun GesturesCard(gestures: List<RecordedGesture>, cb: SettingsCallbacks) {
    SectionCard(
        title = "Recorded Gestures",
        subtitle = "Record a tap, swipe, or path once, then trigger it over any app from the orb or menu.",
    ) {
        if (gestures.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(vertical = 24.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    UiIcon(
                        UiGlyphs.GESTURE_TAB,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Text("No gestures recorded yet", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Capture repetitive swipes or taps and replay them in one touch.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                gestures.forEach { g ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        GesturePathThumbnail(g.points, size = 48.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(g.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "${g.durationMs} ms · ${g.points.size} pts",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { cb.deleteGesture(g) }) {
                            UiIcon(
                                UiGlyphs.DELETE,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp),
                                contentDescription = "Delete ${g.name}",
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = cb.recordGesture,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
        ) {
            UiIcon(UiGlyphs.ADD, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Record new gesture")
        }
    }
}

@Composable
private fun QuickTileCard(state: SetupState) {
    val active = state.accessibilityOn && !state.config.hiddenByTile
    SectionCard(
        title = "Quick Settings Tile",
        subtitle = "Pull down Quick Settings → Edit → drag \"Orbit Touch\" into your tiles to hide or show the orb and the volume bar together from anywhere.",
    ) {
        // Mini visual preview of the QS tile
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                )
                .border(
                    1.dp,
                    if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    else MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(18.dp),
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                    ),
                contentAlignment = Alignment.Center,
            ) {
                UiIcon(
                    UiGlyphs.ORB_TAB,
                    tint = if (active) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column {
                Text("Orbit Touch", style = MaterialTheme.typography.titleMedium)
                Text(
                    when {
                        !state.accessibilityOn -> "Service off"
                        !state.config.hiddenByTile -> "Shown"
                        else -> "Hidden"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Shared Card Wrapper

@Composable
internal fun SectionCard(
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            content()
        }
    }
}

// ---------------------------------------------------------------- Previews

private fun previewState(accessibilityOn: Boolean = true) = SetupState(
    accessibilityOn = accessibilityOn,
    batteryUnrestricted = true,
    canWriteSettings = true,
    config = OrbConfig(
        orbEnabled = true,
        menu = OrbSettings.DEFAULT_MENU,
        singleTap = MenuEntry.Action(OrbAction.OPEN_MENU),
        doubleTap = MenuEntry.Action(OrbAction.LOCK_SCREEN),
        longPress = MenuEntry.NONE,
        doubleTapWindowMs = 200L,
        orbSizeDp = 56,
        idleAlpha = 0.4f,
        fadeDelayMs = 3000L,
        volumeButtonsEnabled = true,
        hiddenByTile = false,
        watchdogEnabled = true,
    ),
    gestures = listOf(
        RecordedGesture(
            id = "demo",
            name = "Swipe Back",
            points = listOf(
                GesturePoint(100f, 500f, 0),
                GesturePoint(300f, 470f, 120),
                GesturePoint(600f, 510f, 260),
            ),
        ),
    ),
    notificationAccessOn = true,
    glimpse = GlimpseConfig(
        enabled = true,
        allApps = false,
        apps = emptySet(),
        screenOnSeconds = 5,
        quietEnabled = false,
        quietStartMin = 22 * 60,
        quietEndMin = 7 * 60,
        followDnd = true,
        pocketMode = true,
        previewCard = true,
        previewHideText = false,
    ),
    notificationsAllowed = true,
)

private val NoOpCallbacks = SettingsCallbacks(
    openAppInfo = {},
    openAccessibility = {},
    requestBattery = {},
    openWriteSettings = {},
    setOrbEnabled = {},
    setVolumeButtonsEnabled = {},
    setTapAction = { _, _ -> },
    setDoubleTapMs = {},
    setOrbSizeDp = {},
    setIdleAlpha = {},
    setFadeDelayMs = {},
    resetOrb = {},
    setMenu = {},
    resetMenu = {},
    recordGesture = {},
    deleteGesture = {},
    glimpse = GlimpseCallbacks({}, {}, { _, _ -> }, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}),
    requestNotifications = {},
    openBatterySettings = {},
    setWatchdog = {},
)

@Preview(name = "Settings Dark", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SettingsScreenDarkPreview() {
    OrbitTouchTheme(darkTheme = true) {
        SettingsScreen(
            state = previewState(),
            adbCommand = "adb shell dumpsys deviceidle whitelist +com.orbittouch",
            cb = NoOpCallbacks,
        )
    }
}

@Preview(name = "Settings Light", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun SettingsScreenLightPreview() {
    OrbitTouchTheme(darkTheme = false) {
        SettingsScreen(
            state = previewState(),
            adbCommand = "adb shell dumpsys deviceidle whitelist +com.orbittouch",
            cb = NoOpCallbacks,
        )
    }
}
