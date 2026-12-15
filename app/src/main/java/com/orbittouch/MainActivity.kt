package com.orbittouch

import android.Manifest
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.orbittouch.actions.MenuEntry
import com.orbittouch.ui.GestureRecorderScreen
import com.orbittouch.ui.GlimpseCallbacks
import com.orbittouch.ui.OrbitTouchTheme
import com.orbittouch.ui.SettingsCallbacks
import com.orbittouch.ui.SettingsScreen
import com.orbittouch.ui.SetupState
import com.orbittouch.util.GestureStore
import com.orbittouch.util.GlimpseSettings
import com.orbittouch.util.OrbSettings
import com.orbittouch.util.SetupChecks
import com.orbittouch.util.Watchdog

/** Setup + settings screen. Every change is saved straight away; the service picks it up live. */
class MainActivity : ComponentActivity() {

    private var state by mutableStateOf<SetupState?>(null)
    private var recording by mutableStateOf(false)

    /** Changes made outside this screen (e.g. the Quick Settings tile, which does not pause the
     *  activity when the shade is pulled down over it) show up immediately. */
    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> reload() }

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { reload() }

    /** Android 13+: ask once (or again after one "Don't allow"); otherwise open the app's notification page. */
    private fun requestNotifications() {
        val canAsk = Build.VERSION.SDK_INT >= 33 && (
            !OrbSettings.askedNotifications(this) ||
                shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
            )
        if (canAsk) {
            OrbSettings.setAskedNotifications(this)
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            runCatching { startActivity(SetupChecks.appNotificationSettingsIntent(this)) }
        }
    }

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
            setVolumeButtonsEnabled = { save { OrbSettings.setVolumeButtonsEnabled(this, it) } },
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
            requestNotifications = ::requestNotifications,
            openBatterySettings = {
                runCatching { startActivity(SetupChecks.batterySettingsIntent()) }
                    .onFailure { runCatching { startActivity(SetupChecks.appDetailsIntent(this)) } }
            },
            setWatchdog = { on ->
                save {
                    OrbSettings.setWatchdogEnabled(this, on)
                    if (on) Watchdog.check(this, allowNotRunning = true) else Watchdog.clear(this)
                }
            },
            glimpse = GlimpseCallbacks(
                openNotificationAccess = {
                    runCatching {
                        startActivity(SetupChecks.notificationAccessIntent(this))
                    }.onFailure {
                        runCatching { startActivity(SetupChecks.notificationAccessListIntent()) }
                    }
                },
                setEnabled = { save { GlimpseSettings.setEnabled(this, it) } },
                setAppAllowed = { pkg, on -> save { GlimpseSettings.setAppAllowed(this, pkg, on) } },
                setAllApps = { save { GlimpseSettings.setAllApps(this, it) } },
                setChosenApps = { save { GlimpseSettings.setChosenApps(this, it) } },
                setScreenOnSeconds = { save { GlimpseSettings.setScreenOnSeconds(this, it) } },
                setQuietEnabled = { save { GlimpseSettings.setQuietEnabled(this, it) } },
                setQuietStart = { save { GlimpseSettings.setQuietStart(this, it) } },
                setQuietEnd = { save { GlimpseSettings.setQuietEnd(this, it) } },
                setFollowDnd = { save { GlimpseSettings.setFollowDnd(this, it) } },
                setPocketMode = { save { GlimpseSettings.setPocketMode(this, it) } },
                setPreviewCard = { save { GlimpseSettings.setPreviewCard(this, it) } },
                setPreviewHideText = { save { GlimpseSettings.setPreviewHideText(this, it) } },
            ),
        )

        setContent {
            OrbitTouchTheme {
                val current = state ?: return@OrbitTouchTheme
                AnimatedContent(
                    targetState = recording,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "mainContent",
                ) { isRecording ->
                    if (isRecording) {
                        GestureRecorderScreen(
                            defaultName = GestureStore.nextDefaultName(this@MainActivity),
                            onSave = { name, points ->
                                save { GestureStore.add(this@MainActivity, name, points) }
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
    }

    override fun onStart() {
        super.onStart()
        OrbSettings.registerListener(this, prefsListener)
    }

    override fun onStop() {
        OrbSettings.unregisterListener(this, prefsListener)
        super.onStop()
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
            notificationAccessOn = SetupChecks.isNotificationAccessEnabled(this),
            glimpse = GlimpseSettings.load(this),
            notificationsAllowed = SetupChecks.canPostNotifications(this),
        )
    }
}
