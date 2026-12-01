# OrbitTouch — complete bundle (setup + agent prompt + all source files)

> For the agent: Part A is what the human does first. Part B is your brief. Part C contains every starter file —
> create each one at the exact path shown (relative to the project root), with the exact content, before Task 1.

---

# PART A — Human setup


1. Android Studio → **New Project → Empty Activity**
   - Name: `OrbitTouch`
   - Package name: `com.orbittouch`
   - Save location: e.g. `~/AndroidStudioProjects/OrbitTouch`
   - Minimum SDK: **API 33 (Android 13)**
   - Build configuration language: **Kotlin DSL**
2. Let the first Gradle sync finish.
3. Connect the OnePlus: `adb connect <ip>:<port>` → `adb devices`.
4. Open GLM in the project folder and give it this whole file.
   It creates every file from Part C, replacing the template's versions.

---

# PART B — Agent brief


You are a senior Android engineer working in my local project on Debian 13.
Read this whole brief before touching anything. Work step by step, run every build yourself,
read the output, and fix errors before moving on. Stop and ask me before any decision
that changes the architecture, adds a dependency, or deletes files I did not mention.

## 1. What we are building

**OrbitTouch** is a personal Android clone of iPhone's AssistiveTouch: a small floating
"orb" that stays on top of every app. Dragging moves it, releasing snaps it to the nearest
side edge, and it fades when idle. Tapping it opens a dark rounded 3x3 menu panel:

| Notifications | Control Center | Screenshot |
|---|---|---|
| Back | **Home** | Recents |
| Lock | Volume | Power |

It is for personal use only and will NOT be published on the Play Store, so restricted
permissions and the Accessibility API are fine.

## 2. Fixed technical decisions (do not change)

- Language: **Kotlin**. Build scripts: **Gradle Kotlin DSL** with the version catalog the template created.
- Package / namespace / applicationId: **`com.orbittouch`**
- **minSdk 33** (Android 13), **compileSdk 37 and targetSdk 37** (Android 17).
- Core: an **AccessibilityService** (`OrbitAccessibilityService`) that draws the overlays with
  `TYPE_ACCESSIBILITY_OVERLAY` and runs actions with `performGlobalAction()`.
  Do NOT use `SYSTEM_ALERT_WINDOW` / `TYPE_APPLICATION_OVERLAY`, and do NOT add a foreground service.
  The accessibility binding is what keeps the app alive against battery management.
- Overlays use classic Android **Views** (no Compose inside overlays).
  **Jetpack Compose + Material 3** is used only for `MainActivity` (setup/settings UI).
- No new third-party dependencies without asking me first. AndroidX libraries that the
  Empty Activity template already includes are fine.

## 3. Devices

- **OnePlus 7 (Android 13)** — the dev/test phone, connected via **wireless debugging**.
- **Samsung S23 Ultra (latest Android / One UI)** — the daily phone; only install there when I ask.

Before building, run `adb devices`. If no device is listed, tell me to reconnect
(`adb connect <ip>:<port>` — the port changes after reboot / Wi-Fi reconnect) and wait.
If more than one device is listed, always target the OnePlus with `-s <serial>` / `ANDROID_SERIAL`.

## 4. Project state when you start

I created the project in Android Studio with **New Project → Empty Activity**
(name `OrbitTouch`, package `com.orbittouch`, min SDK API 33, Kotlin DSL).
**Your first job (Task 0):** create every file from PART C of this document at the exact
path shown, overwriting the template's version where one exists. If the template's
`MainActivity.kt` is anywhere other than `app/src/main/java/com/orbittouch/MainActivity.kt`,
delete it so there is only one. These starter files are the source of truth:

```
app/src/main/AndroidManifest.xml
app/src/main/res/values/strings.xml
app/src/main/res/xml/accessibility_service_config.xml
app/src/main/java/com/orbittouch/MainActivity.kt
app/src/main/java/com/orbittouch/actions/OrbAction.kt
app/src/main/java/com/orbittouch/overlay/FloatingOrb.kt
app/src/main/java/com/orbittouch/overlay/MenuPanel.kt
app/src/main/java/com/orbittouch/overlay/GlyphDrawable.kt
app/src/main/java/com/orbittouch/service/OrbitAccessibilityService.kt
app/src/main/java/com/orbittouch/util/SetupChecks.kt
```

## 5. Your tasks, in order

### Task 1 — Verify the project
1. Show me the tree under `app/src/main`.
2. Confirm `app/build.gradle.kts` has `namespace = "com.orbittouch"`,
   `applicationId = "com.orbittouch"`, `minSdk = 33`, `targetSdk = 37`, and compileSdk 37
   (either `compileSdk = 37` or the newer `compileSdk { version = release(37) }` form — keep
   whichever style the template used). Fix only these values if they differ.
3. Confirm `res/values/themes.xml` defines `Theme.OrbitTouch` (the manifest uses it).
4. Delete template files that the starter files make redundant ONLY if they cause build
   errors (e.g. a template `ui/theme/` package is fine to keep — leave it alone).
5. Confirm `androidx.core:core-ktx` is a dependency (needed for `PathParser`).

### Task 2 — Build
Run `./gradlew :app:assembleDebug`. Fix compile errors in the smallest possible way, keeping
the design and behaviour of the starter files. Report every change you made and why.
Treat warnings as informational unless they break the build.

### Task 3 — Install and launch on the OnePlus
```
./gradlew :app:installDebug
adb shell am start -n com.orbittouch/.MainActivity
```
Then tell me to finish the on-phone setup myself (the app's setup screen guides it):
1. If the Accessibility switch is greyed out: App info → ⋮ → Allow restricted settings.
2. Accessibility → Installed apps → OrbitTouch → On.
3. Tap "Allow" for battery optimization.

After I confirm, run these and show the output:
```
adb shell settings get secure enabled_accessibility_services
adb shell dumpsys deviceidle whitelist +com.orbittouch
adb logcat -d -s OrbitTouch:*
```
Note: `dumpsys deviceidle whitelist` resets after a factory reset, not after a reboot.

### Task 4 — Test checklist (ask me to confirm each on the phone)
- [ ] Orb appears on the left edge after enabling the service.
- [ ] Dragging moves it smoothly; releasing snaps it to the nearer side with a slight bounce.
- [ ] It cannot be dragged under the status bar or navigation bar.
- [ ] It fades to ~40% after 3 s idle and becomes solid when touched.
- [ ] Tap opens the 3x3 menu with a dimmed background; tapping outside closes it.
- [ ] Each of the 9 buttons works: Notifications, Control Center, Screenshot (orb and menu
      must NOT appear in the screenshot), Back, Home, Recents, Lock, Volume, Power.
- [ ] Rotating the phone keeps the orb on screen and snapped to an edge.
- [ ] Orb still there after: locking/unlocking, 30 min with screen off, and a reboot.

For anything that fails, read `adb logcat` (filter `OrbitTouch` and `AndroidRuntime`),
find the cause, propose a fix, then apply it.

### Task 5 — Commit
Initialise git if it is not already, add a sensible Android `.gitignore`
(ignore `build/`, `.gradle/`, `local.properties`, `.idea/` except shared configs, `*.apk`),
and commit with the message `Phase 1+2: floating orb and menu panel`.

## 6. Rules for this project

- Keep each class focused: `service/` (lifecycle only), `overlay/` (views),
  `actions/` (what actions do), `util/` (setup checks). Put new code in the right package.
- All overlay windows must use `TYPE_ACCESSIBILITY_OVERLAY` and be created from the service context.
- Always remove overlay views in `onUnbind`/`onDestroy` — never leak windows.
- Never block the main thread; no polling loops or wake locks. Battery matters.
- Log with tag `OrbitTouch`.
- After each change: build, install, and tell me exactly what to test.
- Do not start the next phase until I say so.

## 7. Roadmap (for context only — do NOT implement yet)

- **Phase 3 — Gestures & actions:** single tap / double tap / long press on the orb, each
  mapped to an action I choose; custom swipe & pinch gestures via `dispatchGesture()`;
  launch any app or shortcut from the menu; a "Device" submenu (volume up/down, mute,
  rotation lock, flashlight).
- **Phase 4 — Staying alive:** a watchdog that posts a notification if the accessibility
  service gets disabled (e.g. after a system update); `POST_NOTIFICATIONS` permission;
  boot check; a guide screen for Samsung "Never sleeping apps" and OnePlus battery settings.
- **Phase 5 — Settings:** customise the menu grid, orb size and idle opacity, fade delay,
  hide the orb in selected apps (using `TYPE_WINDOW_STATE_CHANGED` events), stored with
  DataStore.

---

# PART C — Starter files

## `app/src/main/AndroidManifest.xml`

````xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <!-- Lets the app show the system "ignore battery optimizations" dialog.
         Fine for a personal app; Play Store would restrict it. -->
    <uses-permission
        android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"
        tools:ignore="BatteryLife" />

    <application
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.OrbitTouch">

        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:theme="@style/Theme.OrbitTouch">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <!-- The heart of the app: draws the orb + menu and performs system actions.
             Bound by the system (not a normal background service), so it survives
             battery management far better than a foreground service would. -->
        <service
            android:name=".service.OrbitAccessibilityService"
            android:exported="true"
            android:label="@string/app_name"
            android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE">
            <intent-filter>
                <action android:name="android.accessibilityservice.AccessibilityService" />
            </intent-filter>
            <meta-data
                android:name="android.accessibilityservice"
                android:resource="@xml/accessibility_service_config" />
        </service>
    </application>
</manifest>
````

## `app/src/main/res/values/strings.xml`

````xml
<resources>
    <string name="app_name">OrbitTouch</string>
    <string name="accessibility_service_description">Shows a floating orb that opens a quick menu for Home, Back, Recents, notifications, quick settings, lock screen, screenshots and more. OrbitTouch does not read screen content.</string>
</resources>
````

## `app/src/main/res/xml/accessibility_service_config.xml`

````xml
<?xml version="1.0" encoding="utf-8"?>
<!-- Minimal event subscription keeps the service cheap on battery.
     canPerformGestures is enabled now so Phase 3 (custom gestures) needs no config change. -->
<accessibility-service xmlns:android="http://schemas.android.com/apk/res/android"
    android:accessibilityEventTypes="typeWindowStateChanged"
    android:accessibilityFeedbackType="feedbackGeneric"
    android:accessibilityFlags="flagDefault"
    android:canPerformGestures="true"
    android:canRetrieveWindowContent="false"
    android:description="@string/accessibility_service_description"
    android:notificationTimeout="100" />
````

## `app/src/main/java/com/orbittouch/MainActivity.kt`

````kotlin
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

/** Setup screen: shows what is done and opens the right settings page for what is not. */
class MainActivity : ComponentActivity() {

    private var accessibilityOn by mutableStateOf(false)
    private var batteryUnrestricted by mutableStateOf(false)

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
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Re-check every time the user comes back from a settings page.
        accessibilityOn = SetupChecks.isAccessibilityEnabled(this)
        batteryUnrestricted = SetupChecks.isIgnoringBatteryOptimizations(this)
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
````

## `app/src/main/java/com/orbittouch/actions/OrbAction.kt`

````kotlin
package com.orbittouch.actions

import android.accessibilityservice.AccessibilityService
import android.media.AudioManager

/**
 * Every action the orb menu can trigger.
 * [pathData] is a 24x24 vector path (Material-style) drawn by GlyphDrawable,
 * so no drawable XML files are needed for the menu icons.
 */
enum class OrbAction(val label: String, val pathData: String) {
    NOTIFICATIONS(
        "Notifications",
        "M12,22c1.1,0 2,-0.9 2,-2h-4c0,1.1 0.89,2 2,2zM18,16v-5c0,-3.07 -1.64,-5.64 -4.5,-6.32V4c0,-0.83 -0.67,-1.5 -1.5,-1.5s-1.5,0.67 -1.5,1.5v0.68C7.63,5.36 6,7.92 6,11v5l-2,2v1h16v-1l-2,-2z"
    ),
    QUICK_SETTINGS(
        "Control\nCenter",
        "M17,7H7c-2.76,0 -5,2.24 -5,5s2.24,5 5,5h10c2.76,0 5,-2.24 5,-5s-2.24,-5 -5,-5zM17,15c-1.66,0 -3,-1.34 -3,-3s1.34,-3 3,-3 3,1.34 3,3 -1.34,3 -3,3z"
    ),
    SCREENSHOT(
        "Screenshot",
        "M3,3h6v2H5v4H3zM15,3h6v6h-2V5h-4zM3,15h2v4h4v2H3zM19,15h2v6h-6v-2h4z"
    ),
    BACK(
        "Back",
        "M20,11H7.83l5.59,-5.59L12,4l-8,8 8,8 1.41,-1.41L7.83,13H20v-2z"
    ),
    HOME(
        "Home",
        "M10,20v-6h4v6h5v-8h3L12,3 2,12h3v8z"
    ),
    RECENTS(
        "Recents",
        "M3,5h13v14H3zM18,7h3v10h-3z"
    ),
    LOCK_SCREEN(
        "Lock",
        "M18,8h-1V6c0,-2.76 -2.24,-5 -5,-5S7,3.24 7,6v2H6c-1.1,0 -2,0.9 -2,2v10c0,1.1 0.9,2 2,2h12c1.1,0 2,-0.9 2,-2V10c0,-1.1 -0.9,-2 -2,-2zM12,17c-1.1,0 -2,-0.9 -2,-2s0.9,-2 2,-2 2,0.9 2,2 -0.9,2 -2,2zM15.1,8H8.9V6c0,-1.71 1.39,-3.1 3.1,-3.1 1.71,0 3.1,1.39 3.1,3.1v2z"
    ),
    VOLUME(
        "Volume",
        "M3,9v6h4l5,5V4L7,9H3zM16.5,12c0,-1.77 -1.02,-3.29 -2.5,-4.03v8.05c1.48,-0.73 2.5,-2.25 2.5,-4.02zM14,3.23v2.06c2.89,0.86 5,3.54 5,6.71s-2.11,5.85 -5,6.71v2.06c4.01,-0.91 7,-4.49 7,-8.77s-2.99,-7.86 -7,-8.77z"
    ),
    POWER_MENU(
        "Power",
        "M13,3h-2v10h2V3zM17.83,5.17l-1.42,1.42C17.99,7.86 19,9.81 19,12c0,3.87 -3.13,7 -7,7s-7,-3.13 -7,-7c0,-2.19 1.01,-4.14 2.58,-5.42L6.17,5.17C4.23,6.82 3,9.26 3,12c0,4.97 4.03,9 9,9s9,-4.03 9,-9c0,-2.74 -1.23,-5.18 -3.17,-6.83z"
    );

    /** Runs the action. Returns false if the system refused it. */
    fun perform(service: AccessibilityService): Boolean = when (this) {
        NOTIFICATIONS -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
        QUICK_SETTINGS -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
        SCREENSHOT -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
        BACK -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
        HOME -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
        RECENTS -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
        LOCK_SCREEN -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
        POWER_MENU -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
        VOLUME -> {
            service.getSystemService(AudioManager::class.java).adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                AudioManager.ADJUST_SAME,
                AudioManager.FLAG_SHOW_UI,
            )
            true
        }
    }

    companion object {
        /** 3x3 grid, read left-to-right, top-to-bottom. Home sits in the centre. */
        val MENU_LAYOUT = listOf(
            NOTIFICATIONS, QUICK_SETTINGS, SCREENSHOT,
            BACK, HOME, RECENTS,
            LOCK_SCREEN, VOLUME, POWER_MENU,
        )
    }
}
````

## `app/src/main/java/com/orbittouch/overlay/FloatingOrb.kt`

````kotlin
package com.orbittouch.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * The floating orb: draggable, snaps to the nearest side edge, fades when idle.
 * Must be created from an AccessibilityService context so TYPE_ACCESSIBILITY_OVERLAY works
 * without the "draw over other apps" permission.
 */
class FloatingOrb(
    private val context: Context,
    private val windowManager: WindowManager,
    private val onTap: () -> Unit,
) {
    private val density = context.resources.displayMetrics.density
    private fun dp(value: Int): Int = (value * density).roundToInt()

    private val size = dp(56)
    private val edgeMargin = dp(4)
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val handler = Handler(Looper.getMainLooper())

    private val view = OrbView(context).apply {
        contentDescription = "OrbitTouch menu"
    }

    private val params = WindowManager.LayoutParams(
        size,
        size,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        layoutInDisplayCutoutMode =
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        x = edgeMargin
        y = dp(320)
    }

    private var snapAnimator: ValueAnimator? = null
    private val fadeRunnable = Runnable {
        view.animate().alpha(IDLE_ALPHA).setDuration(250).start()
    }

    // Drag state
    private var downRawX = 0f
    private var downRawY = 0f
    private var startX = 0
    private var startY = 0
    private var dragging = false

    var isShowing = false
        private set

    @SuppressLint("ClickableViewAccessibility")
    fun show() {
        if (isShowing) return
        view.setOnTouchListener { v, event -> handleTouch(v, event) }
        windowManager.addView(view, params)
        isShowing = true
        clampToScreen()
        scheduleFade()
    }

    fun remove() {
        handler.removeCallbacksAndMessages(null)
        snapAnimator?.cancel()
        if (isShowing) {
            windowManager.removeViewImmediate(view)
            isShowing = false
        }
    }

    /** Temporarily hide (e.g. so it does not appear in a screenshot). */
    fun setHidden(hidden: Boolean) {
        view.visibility = if (hidden) View.INVISIBLE else View.VISIBLE
    }

    /** Call after rotation / screen size change. */
    fun onScreenChanged() {
        if (!isShowing) return
        clampToScreen()
        snapToEdge(animate = false)
    }

    private fun handleTouch(v: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                snapAnimator?.cancel()
                handler.removeCallbacks(fadeRunnable)
                v.animate().cancel()
                v.alpha = 1f
                v.scaleX = 0.92f
                v.scaleY = 0.92f
                downRawX = event.rawX
                downRawY = event.rawY
                startX = params.x
                startY = params.y
                dragging = false
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - downRawX
                val dy = event.rawY - downRawY
                if (!dragging && hypot(dx, dy) > touchSlop) dragging = true
                if (dragging) {
                    params.x = startX + dx.roundToInt()
                    params.y = startY + dy.roundToInt()
                    clampToScreen()
                }
            }

            MotionEvent.ACTION_UP -> {
                v.scaleX = 1f
                v.scaleY = 1f
                if (dragging) {
                    snapToEdge(animate = true)
                } else {
                    v.performClick()
                    onTap()
                }
                scheduleFade()
            }

            MotionEvent.ACTION_CANCEL -> {
                v.scaleX = 1f
                v.scaleY = 1f
                if (dragging) snapToEdge(animate = true)
                scheduleFade()
            }
        }
        return true
    }

    private data class Area(val left: Int, val top: Int, val right: Int, val bottom: Int)

    /** Usable area: full screen minus status/nav bars and cutouts (vertically). */
    private fun usableArea(): Area {
        val metrics = windowManager.currentWindowMetrics
        val bounds = metrics.bounds
        val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
            WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
        )
        return Area(
            left = 0,
            top = insets.top,
            right = bounds.width() - size,
            bottom = bounds.height() - insets.bottom - size,
        )
    }

    private fun clampToScreen() {
        val area = usableArea()
        params.x = params.x.coerceIn(area.left, maxOf(area.left, area.right))
        params.y = params.y.coerceIn(area.top, maxOf(area.top, area.bottom))
        updateLayout()
    }

    private fun snapToEdge(animate: Boolean) {
        val area = usableArea()
        val screenWidth = area.right + size
        val target = if (params.x + size / 2 < screenWidth / 2) {
            area.left + edgeMargin
        } else {
            area.right - edgeMargin
        }
        snapAnimator?.cancel()
        if (!animate) {
            params.x = target
            updateLayout()
            return
        }
        snapAnimator = ValueAnimator.ofInt(params.x, target).apply {
            duration = 260
            interpolator = OvershootInterpolator(1.1f)
            addUpdateListener {
                params.x = it.animatedValue as Int
                updateLayout()
            }
            start()
        }
    }

    private fun updateLayout() {
        if (isShowing && view.isAttachedToWindow) {
            windowManager.updateViewLayout(view, params)
        }
    }

    private fun scheduleFade() {
        handler.removeCallbacks(fadeRunnable)
        handler.postDelayed(fadeRunnable, FADE_DELAY_MS)
    }

    /** Dark rounded square with three concentric white rings, like the iOS button. */
    private class OrbView(context: Context) : View(context) {
        private val background = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCC1C1C1E.toInt()
        }
        private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            val corner = w * 0.28f
            canvas.drawRoundRect(0f, 0f, w, h, corner, corner, background)
            val cx = w / 2f
            val cy = h / 2f
            ring.alpha = 60
            canvas.drawCircle(cx, cy, w * 0.36f, ring)
            ring.alpha = 110
            canvas.drawCircle(cx, cy, w * 0.29f, ring)
            ring.alpha = 255
            canvas.drawCircle(cx, cy, w * 0.21f, ring)
        }

        override fun performClick(): Boolean {
            super.performClick()
            return true
        }
    }

    companion object {
        private const val IDLE_ALPHA = 0.4f
        private const val FADE_DELAY_MS = 3000L
    }
}
````

## `app/src/main/java/com/orbittouch/overlay/MenuPanel.kt`

````kotlin
package com.orbittouch.overlay

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.orbittouch.actions.OrbAction
import kotlin.math.roundToInt

/**
 * Full-screen overlay with a dim backdrop and a centred dark panel (3x3 grid).
 * Tapping outside the panel closes it.
 */
class MenuPanel(
    private val context: Context,
    private val windowManager: WindowManager,
    private val onAction: (OrbAction) -> Unit,
) {
    private val density = context.resources.displayMetrics.density
    private fun dp(value: Int): Int = (value * density).roundToInt()

    private lateinit var panel: View
    private val root: FrameLayout = buildRoot()

    private val params = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
    ).apply {
        layoutInDisplayCutoutMode =
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    }

    var isShowing = false
        private set

    fun show() {
        if (isShowing) return
        root.alpha = 0f
        panel.scaleX = 0.85f
        panel.scaleY = 0.85f
        windowManager.addView(root, params)
        isShowing = true
        root.animate().alpha(1f).setDuration(150).start()
        panel.animate()
            .scaleX(1f).scaleY(1f)
            .setDuration(200)
            .setInterpolator(OvershootInterpolator(1.2f))
            .start()
    }

    /** Removes immediately so a following action (e.g. screenshot) sees a clean screen. */
    fun dismiss() {
        if (!isShowing) return
        isShowing = false
        root.animate().cancel()
        panel.animate().cancel()
        windowManager.removeViewImmediate(root)
    }

    private fun buildRoot(): FrameLayout {
        val grid = GridLayout(context).apply {
            columnCount = 3
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = GradientDrawable().apply {
                cornerRadius = dp(28).toFloat()
                setColor(0xF01C1C1E.toInt())
            }
            isClickable = true // swallow taps so they don't close the menu
        }
        OrbAction.MENU_LAYOUT.forEach { action ->
            grid.addView(
                buildCell(action),
                GridLayout.LayoutParams().apply {
                    width = dp(88)
                    height = dp(88)
                },
            )
        }
        panel = grid

        return FrameLayout(context).apply {
            setBackgroundColor(0x40000000)
            setOnClickListener { dismiss() }
            addView(
                grid,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER,
                ),
            )
        }
    }

    private fun buildCell(action: OrbAction): View {
        val mask = GradientDrawable().apply {
            cornerRadius = dp(18).toFloat()
            setColor(Color.WHITE)
        }
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), null, mask)
            isClickable = true
            contentDescription = action.label.replace('\n', ' ')
            setOnClickListener { onAction(action) }

            addView(
                ImageView(context).apply {
                    setImageDrawable(GlyphDrawable(action.pathData, Color.WHITE))
                    scaleType = ImageView.ScaleType.FIT_CENTER
                },
                LinearLayout.LayoutParams(dp(30), dp(30)),
            )
            addView(
                TextView(context).apply {
                    text = action.label
                    setTextColor(Color.WHITE)
                    textSize = 11f
                    gravity = Gravity.CENTER
                    maxLines = 2
                },
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { topMargin = dp(6) },
            )
        }
    }
}
````

## `app/src/main/java/com/orbittouch/overlay/GlyphDrawable.kt`

````kotlin
package com.orbittouch.overlay

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import androidx.core.graphics.PathParser

/** Draws a 24x24 SVG-style path scaled to its bounds. Used for the menu icons. */
class GlyphDrawable(pathData: String, color: Int) : Drawable() {

    private val source: Path = PathParser.createPathFromPathData(pathData)
    private val scaled = Path()
    private val matrix = Matrix()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }

    override fun onBoundsChange(bounds: Rect) {
        matrix.setScale(bounds.width() / 24f, bounds.height() / 24f)
        matrix.postTranslate(bounds.left.toFloat(), bounds.top.toFloat())
        scaled.reset()
        source.transform(matrix, scaled)
        scaled.fillType = Path.FillType.EVEN_ODD
    }

    override fun draw(canvas: Canvas) {
        canvas.drawPath(scaled, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
````

## `app/src/main/java/com/orbittouch/service/OrbitAccessibilityService.kt`

````kotlin
package com.orbittouch.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.res.Configuration
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.orbittouch.actions.OrbAction
import com.orbittouch.overlay.FloatingOrb
import com.orbittouch.overlay.MenuPanel

class OrbitAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var orb: FloatingOrb? = null
    private var menu: MenuPanel? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        // The service's own WindowManager carries the token needed for accessibility overlays.
        val wm = getSystemService(WindowManager::class.java)
        menu = MenuPanel(this, wm, onAction = ::runAction)
        orb = FloatingOrb(this, wm, onTap = ::toggleMenu).also { it.show() }
        Log.i(TAG, "Service connected, orb shown")
    }

    private fun toggleMenu() {
        val panel = menu ?: return
        if (panel.isShowing) panel.dismiss() else panel.show()
    }

    private fun runAction(action: OrbAction) {
        menu?.dismiss()
        if (action == OrbAction.SCREENSHOT) {
            // Hide the orb and wait for the menu to leave the screen before capturing.
            orb?.setHidden(true)
            handler.postDelayed({
                perform(action)
                handler.postDelayed({ orb?.setHidden(false) }, 900)
            }, 350)
        } else {
            // Small delay lets the overlay disappear before e.g. Recents animates in.
            handler.postDelayed({ perform(action) }, 120)
        }
    }

    private fun perform(action: OrbAction) {
        if (!action.perform(this)) Log.w(TAG, "System refused action $action")
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        menu?.dismiss()
        orb?.onScreenChanged()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Not used yet. Later: hide the orb in chosen apps (e.g. games).
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        cleanup()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        cleanup()
        super.onDestroy()
    }

    private fun cleanup() {
        handler.removeCallbacksAndMessages(null)
        menu?.dismiss()
        orb?.remove()
        menu = null
        orb = null
    }

    companion object {
        private const val TAG = "OrbitTouch"
    }
}
````

## `app/src/main/java/com/orbittouch/util/SetupChecks.kt`

````kotlin
package com.orbittouch.util

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import com.orbittouch.service.OrbitAccessibilityService

/** Checks and shortcuts for the one-time setup on each phone. */
object SetupChecks {

    fun isAccessibilityEnabled(context: Context): Boolean {
        val expected = ComponentName(context, OrbitAccessibilityService::class.java)
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == expected }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean =
        context.getSystemService(PowerManager::class.java)
            .isIgnoringBatteryOptimizations(context.packageName)

    fun accessibilitySettingsIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)

    /** App info page, where "⋮ → Allow restricted settings" lives on Android 13+. */
    fun appDetailsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        )

    @SuppressLint("BatteryLife")
    fun ignoreBatteryOptimizationIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:${context.packageName}"),
        )
}
````

