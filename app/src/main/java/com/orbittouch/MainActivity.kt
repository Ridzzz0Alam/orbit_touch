package com.orbittouch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.orbittouch.actions.MenuEntry
import com.orbittouch.ui.GestureRecorderScreen
import com.orbittouch.ui.SettingsCallbacks
import com.orbittouch.ui.SettingsScreen
import com.orbittouch.ui.SetupState
import com.orbittouch.util.GestureStore
import com.orbittouch.util.OrbSettings
import com.orbittouch.util.SetupChecks

/** Setup + settings screen. Every change is saved straight away; the service picks it up live. */
class MainActivity : ComponentActivity() {

    private var state by mutableStateOf<SetupState?>(null)
    private var recording by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        reload()
        val callbacks = SettingsCallbacks(
            openAppInfo = { startActivity(SetupChecks.appDetailsIntent(this)) },
            openAccessibility = { startActivity(SetupChecks.accessibilitySettingsIntent()) },
            requestBattery = { startActivity(SetupChecks.ignoreBatteryOptimizationIntent(this)) },
            openWriteSettings = { startActivity(SetupChecks.writeSettingsIntent(this)) },
            setOrbEnabled = { save { OrbSettings.setOrbEnabled(this, it) } },
            setTapAction = { key, entry -> save { OrbSettings.setTapAction(this, key, entry) } },
            setDoubleTapMs = { save { OrbSettings.setDoubleTapWindowMs(this, it) } },
            setOrbSizeDp = { save { OrbSettings.setOrbSizeDp(this, it) } },
            setIdleAlpha = { save { OrbSettings.setIdleAlpha(this, it) } },
            setFadeDelayMs = { save { OrbSettings.setFadeDelayMs(this, it) } },
            resetOrb = { save { OrbSettings.resetOrb(this) } },
            setMenu = { save { OrbSettings.setMenuLayout(this, it) } },
            resetMenu = { save { OrbSettings.resetMenuLayout(this) } },
            recordGesture = { recording = true },
            deleteGesture = { g ->
                save {
                    GestureStore.delete(this, g.id)
                    OrbSettings.removeEverywhere(this, MenuEntry.Gesture(g.id))
                }
            },
        )

        setContent {
            val scheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            MaterialTheme(colorScheme = scheme) {
                val current = state ?: return@MaterialTheme
                if (recording) {
                    GestureRecorderScreen(
                        defaultName = GestureStore.nextDefaultName(this),
                        onSave = { name, points ->
                            save { GestureStore.add(this, name, points) }
                            recording = false
                        },
                        onCancel = { recording = false },
                    )
                } else {
                    SettingsScreen(
                        state = current,
                        adbCommand = "adb shell dumpsys deviceidle whitelist +$packageName",
                        cb = callbacks,
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Re-check every time the user comes back from a settings page or the Quick Settings tile.
        reload()
    }

    private fun save(block: () -> Unit) {
        block()
        reload()
    }

    private fun reload() {
        state = SetupState(
            accessibilityOn = SetupChecks.isAccessibilityEnabled(this),
            batteryUnrestricted = SetupChecks.isIgnoringBatteryOptimizations(this),
            canWriteSettings = SetupChecks.canWriteSettings(this),
            config = OrbSettings.load(this),
            gestures = GestureStore.all(this),
        )
    }
}
