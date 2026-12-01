package com.orbittouch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.orbittouch.util.SetupChecks
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.orbittouch.actions.OrbAction
import com.orbittouch.util.OrbSettings

/** Setup screen: shows what is done and opens the right settings page for what is not. */
class MainActivity : ComponentActivity() {

    private var accessibilityOn by mutableStateOf(false)
    private var batteryUnrestricted by mutableStateOf(false)
    private var menuLayout by mutableStateOf(OrbAction.MENU_LAYOUT)
    private var orbEnabled by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val scheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            MaterialTheme(colorScheme = scheme) {
                SetupScreen(
                    accessibilityOn = accessibilityOn,
                    batteryUnrestricted = batteryUnrestricted,
                    adbCommand = "adb shell dumpsys deviceidle whitelist +$packageName",
                    onOpenAppInfo = { startActivity(SetupChecks.appDetailsIntent(this)) },
                    onOpenAccessibility = {
                        startActivity(SetupChecks.accessibilitySettingsIntent())
                    },
                    onRequestBattery = {
                        startActivity(SetupChecks.ignoreBatteryOptimizationIntent(this))
                    },
                    orbEnabled = orbEnabled,
                    onOrbEnabledChange = { enabled ->
                        OrbSettings.setOrbEnabled(this, enabled)
                        orbEnabled = enabled
                    },
                    menuLayout = menuLayout,
                    onMenuLayoutChange = { newLayout ->
                        OrbSettings.setMenuLayout(this, newLayout)
                        menuLayout = newLayout
                    },
                    onResetMenuLayout = {
                        OrbSettings.resetMenuLayout(this)
                        menuLayout = OrbSettings.menuLayout(this)
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Re-check every time the user comes back from a settings page.
        accessibilityOn = SetupChecks.isAccessibilityEnabled(this)
        batteryUnrestricted = SetupChecks.isIgnoringBatteryOptimizations(this)
        menuLayout = OrbSettings.menuLayout(this)
        orbEnabled = OrbSettings.isOrbEnabled(this)
    }
}

@Composable
private fun SetupScreen(
    accessibilityOn: Boolean,
    batteryUnrestricted: Boolean,
    adbCommand: String,
    onOpenAppInfo: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onRequestBattery: () -> Unit,
    orbEnabled: Boolean,
    onOrbEnabledChange: (Boolean) -> Unit,
    menuLayout: List<OrbAction>,
    onMenuLayoutChange: (List<OrbAction>) -> Unit,
    onResetMenuLayout: () -> Unit,
) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("OrbitTouch", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Do these steps once on each phone. The orb appears as soon as step 2 is done.",
                style = MaterialTheme.typography.bodyMedium,
            )

            StepCard(
                number = 1,
                title = "Allow restricted settings",
                body = "Only needed if the OrbitTouch switch in Accessibility is greyed out. " +
                    "Open App info → ⋮ (top right) → Allow restricted settings.",
                done = null,
                actionLabel = "Open app info",
                onAction = onOpenAppInfo,
            )
            StepCard(
                number = 2,
                title = "Turn on the OrbitTouch service",
                body = "Accessibility → Installed apps (or Downloaded apps) → OrbitTouch → On.",
                done = accessibilityOn,
                actionLabel = "Open Accessibility",
                onAction = onOpenAccessibility,
            )
            StepCard(
                number = 3,
                title = "Remove battery limits",
                body = "Lets Android leave OrbitTouch running in the background.",
                done = batteryUnrestricted,
                actionLabel = "Allow",
                onAction = onRequestBattery,
            )

            Card(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Show orb", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (accessibilityOn) "Turn the floating orb on or off. The service stays enabled."
                            else "Finish step 2 first; the orb needs the OrbitTouch service.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Switch(checked = orbEnabled, onCheckedChange = onOrbEnabledChange)
                }
            }

            MenuEditorCard(
                layout = menuLayout,
                onLayoutChange = onMenuLayoutChange,
                onReset = onResetMenuLayout,
            )

            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Phone-specific extras", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Samsung: Settings → Battery → Background usage limits → Never sleeping apps → add OrbitTouch. " +
                            "Also App info → Battery → Unrestricted.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "OnePlus: App info → Battery → Don't optimize / allow background activity, " +
                            "and lock OrbitTouch in the recent apps screen.",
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

/** Tap one tile, then another, to swap them. Saved immediately; the orb menu uses it next time it opens. */
@Composable
private fun MenuEditorCard(
    layout: List<OrbAction>,
    onLayoutChange: (List<OrbAction>) -> Unit,
    onReset: () -> Unit,
) {
    var selected by remember { mutableStateOf<Int?>(null) }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Customize menu", style = MaterialTheme.typography.titleMedium)
            Text(
                if (selected == null) "Tap a button, then tap another to swap them."
                else "Now tap where ${layout[selected!!].label.replace('\n', ' ')} should go.",
                style = MaterialTheme.typography.bodyMedium,
            )

            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xF01C1C1E))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                layout.chunked(3).forEachIndexed { row, actions ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        actions.forEachIndexed { col, action ->
                            val index = row * 3 + col
                            MenuTile(
                                action = action,
                                isSelected = selected == index,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    val first = selected
                                    when (first) {
                                        null -> selected = index
                                        index -> selected = null
                                        else -> {
                                            val swapped = layout.toMutableList()
                                            swapped[first] = layout[index]
                                            swapped[index] = layout[first]
                                            onLayoutChange(swapped)
                                            selected = null
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }

            Text(
                "Tip: double-tap the orb to lock the screen.",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedButton(
                onClick = {
                    selected = null
                    onReset()
                },
            ) { Text("Reset to default") }
        }
    }
}

@Composable
private fun MenuTile(
    action: OrbAction,
    isSelected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val icon = remember(action) { glyphVector(action.pathData) }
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
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
        Text(
            action.label,
            color = Color.White,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            lineHeight = 13.sp,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** Same 24x24 path data the overlay's GlyphDrawable draws, as a Compose vector. */
private fun glyphVector(pathData: String): ImageVector =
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
