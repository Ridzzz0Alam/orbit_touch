<div align="center">

# Orbit Touch

**An iPhone-style AssistiveTouch floating button for Android, with lock-screen notification wake.**

Drag a tiny orb anywhere on screen and tap it for a one-handed ring menu of shortcuts, apps, and saved gestures.  
Built in Kotlin for personal use so it stays lightweight, private, and completely offline.

![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Android](https://img.shields.io/badge/Android-12%2B%20(API%2031)-34A853?logo=android&logoColor=white)
![Offline](https://img.shields.io/badge/Internet%20permission-None-2563EB)
![Dependencies](https://img.shields.io/badge/Extra%20libraries-None-2563EB)

<img src="docs/screenshots/banner.png" alt="Orbit Touch floating orb, ring menu, and settings" width="100%" />

</div>

---

## Quick jump

[What it does](#what-it-does) · [Screenshots](#screenshots) · [Get started](#get-started) · [Privacy & battery](#privacy--battery) · [Under the hood](#under-the-hood) · [Roadmap](#roadmap--known-limits)

---

## What it does

Orbit Touch gives you fast, one-handed access to phone controls without reaching for hardware buttons or the top of the screen.

- **Floating orb.** Drag it anywhere on screen and it snaps to the nearest edge, fades when idle, and hides automatically on the lock screen or during screenshots. You can assign **single tap**, **double tap**, and **long press** to run any action, app, or gesture.
- **One-handed ring menu.** Opens right next to the orb with **1 to 12 items** that you pick and arrange. It includes system actions (Home, Back, Recents, Lock, Screenshot, Notifications, Quick Settings, Volume, and Power menu), a **Device** submenu (flashlight, mute, rotation lock, split screen, Wi-Fi, Bluetooth, Mobile data, Location, and Eye comfort), and shortcuts to any installed app.
- **Recorded gestures.** Draw a tap, swipe, or path once and replay it anywhere from the orb or menu.
- **Floating volume bar.** An optional movable **+ / −** strip that snaps to the edge and fades just like the orb. Tap for one step or hold to keep adjusting.
- **Glimpse lock-screen wake.** Lights up your lock screen when notifications arrive from chosen apps (or all apps) and shows a compact pop-up pill at the top. Tap the arrow to read the full message, tap the pill to open the app, or swipe it away. Includes **Hide message text**, **Pocket mode**, **Quiet hours**, and **Do Not Disturb** support.
- **Smart hiding and stop alerts.** Automatically hide the orb (and optionally the volume bar) inside apps you choose, such as games or video. Toggle everything from a **Quick Settings tile**, and get a quick alert if Android ever switches Orbit Touch off.

---

## Screenshots

> Captured on a OnePlus 7 (Android 12).

### Floating orb, ring menu & Glimpse pill

| Floating orb | Ring menu |
|:---:|:---:|
| <img src="docs/screenshots/floating-orb.png" width="230" /> | <img src="docs/screenshots/radial-menu.png" width="230" /> |

<p align="center">
  <img src="docs/screenshots/preview-pill.png" width="420" alt="Glimpse notification pill preview" /><br/>
  <sub><b>Glimpse notification pill.</b> Compact by default, tap the arrow to expand, or swipe to dismiss.</sub>
</p>

### Settings app

| Orb | Appearance & Hide in apps | Menu editor | Gestures |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/orb-tab.png" width="200" /> | <img src="docs/screenshots/appearance.png" width="200" /> | <img src="docs/screenshots/menu-editor.png" width="200" /> | <img src="docs/screenshots/gestures.png" width="200" /> |

| Glimpse | Preview pill, pocket mode & quiet hours |
|:---:|:---:|
| <img src="docs/screenshots/glimpse.png" width="200" /> | <img src="docs/screenshots/glimpse-options.png" width="200" /> |

---

## Get started

> Orbit Touch is built for personal use and isn't on the Play Store. You build and install it directly onto your phone.

### 1. Build & install

You'll need **Android Studio** (or JDK 17+), Android SDK platform `android-37.2`, and a phone running **Android 12 (API 31) or newer**.

```bash
git clone git@github.com:Ridzzz0Alam/orbit_touch.git
cd orbit_touch

./gradlew :app:installDebug
adb shell am start -n com.orbittouch/.MainActivity
```

### 2. Turn it on

The setup card inside the app walks you through each step.

1. **On Android 13 and newer**, if the Accessibility toggle is greyed out, open **App info → ⋮ → Allow restricted settings**.
2. Go to **Settings → Accessibility → Installed apps → Orbit Touch → On** and the orb appears right away.
3. Tap **Allow** on the battery prompt so Android doesn't put Orbit Touch to sleep.
4. *(Optional)* Turn on **Notification access** on the Glimpse tab for lock-screen wake, allow **Notifications** (Android 13+) for stop alerts, allow **Modify system settings** for Rotation lock, and add the **Orbit Touch** Quick Settings tile.

<details>
<summary><b>Phone-specific tips to keep Orbit Touch running (Samsung & OnePlus)</b></summary>

- **On Samsung phones**, open Settings → Battery → Background usage limits → **Never sleeping apps** and add Orbit Touch.
- **On OnePlus phones**, open App info → Battery → **Don't optimize**, allow **Auto-launch** so the check after a restart can run, and lock Orbit Touch in Recents.
- **From a computer over ADB**, run `adb shell dumpsys deviceidle whitelist +com.orbittouch`.

</details>

---

## Privacy & battery

- **Completely offline.** Orbit Touch doesn't even request the internet permission, so your settings and recorded gestures stay on your device.
- **No screen reading.** The accessibility service never reads text on your screen, and *Hide in apps* only checks which app is currently open.
- **Notifications stay private.** Glimpse only uses notification details to wake the screen and show the temporary preview pill. Nothing is logged, stored, or sent anywhere.
- **Battery friendly.** There are no polling loops, no wake locks, and no permanent foreground notification. Pocket mode checks the proximity sensor for a fraction of a second only when a notification arrives.

---

## Under the hood

Orbit Touch is a single-module Kotlin app built with **no third-party dependencies** beyond AndroidX and Jetpack Compose, and even all icons are drawn from inline SVG paths.

| Layer | Built with |
|---|---|
| Language & build | Kotlin 2.4.21, Gradle 9.9.1 (Kotlin DSL + version catalog), and AGP 9.5.3 |
| Settings UI | Jetpack Compose (BOM 2026.11.01) and Material 3 |
| Overlays | Classic Android Views using `TYPE_ACCESSIBILITY_OVERLAY` |
| System integration | `AccessibilityService`, `NotificationListenerService`, and `TileService` |
| Storage | `SharedPreferences` and JSON for recorded gestures |
| SDK targets | `minSdk 31`, `targetSdk 37`, and `compileSdk 37.2` |

### Architecture

Settings changes save immediately to `SharedPreferences`, and the running services pick them up live without restarting.

<img src="docs/diagrams/architecture.png" alt="Orbit Touch architecture diagram" width="100%" />

<details>
<summary><b>How each flow works (diagrams)</b></summary>

All diagrams live as editable Excalidraw files in [`docs/diagrams`](docs/diagrams).

#### Tap on the orb
<img src="docs/diagrams/tap-on-the-orb.png" alt="Tap on the orb flow" width="100%" />

#### Glimpse notification flow
<img src="docs/diagrams/glimpse-flow.png" alt="Glimpse notification flow" width="100%" />

*Instead of using wake locks, Glimpse briefly opens an invisible `WakeActivity` with `setTurnScreenOn` and closes it right away.*

#### Hide in apps
<img src="docs/diagrams/hide-in-apps.png" alt="Hide in apps decision flow" width="100%" />

#### Staying alive (watchdog)
<img src="docs/diagrams/staying-alive.png" alt="Watchdog flow" width="100%" />

</details>

<details>
<summary><b>Project layout</b></summary>

```text
app/src/main/java/com/orbittouch/
├── MainActivity.kt                    # Settings screen host
├── WakeActivity.kt                    # Invisible screen that wakes the lock screen for Glimpse
├── service/
│   ├── OrbitAccessibilityService.kt   # Overlays, global actions, lock-screen & per-app hiding
│   ├── GlimpseListenerService.kt      # Notification listener, pocket mode, pill & watchdog trigger
│   ├── BootReceiver.kt                # Re-checks service status after reboot or update
│   └── OrbTileService.kt              # Quick Settings tile
├── overlay/
│   ├── FloatingOrb.kt                 # Drag, edge snap, fade, single/double/long press
│   ├── MenuPanel.kt                   # Radial menu window & Device submenu
│   ├── RadialLayout.kt                # 1 to 12 item ring layout
│   ├── VolumeButtons.kt               # Floating + / − bar
│   ├── GlimpseCard.kt                 # Lock-screen notification pill
│   └── GlyphDrawable.kt               # Vector icons from SVG paths
├── actions/
│   ├── OrbAction.kt                   # Built-in system & device actions
│   ├── MenuEntry.kt                   # Action, app shortcut, or recorded gesture
│   └── ActionRunner.kt                # Runs actions & replays recorded gestures
├── util/
│   ├── OrbSettings.kt                 # Orb, menu, tap, and hide-in-apps preferences
│   ├── GlimpseSettings.kt             # Glimpse preferences
│   ├── GestureStore.kt                # Recorded gestures stored as JSON
│   ├── SetupChecks.kt                 # Permission checks & system settings shortcuts
│   └── Watchdog.kt                    # Alerts when the accessibility service stops
└── ui/                                # Compose screens for Orb, Menu editor, Gestures, Glimpse, and What's new
```

</details>

<details>
<summary><b>Permissions explained</b></summary>

| Permission | Purpose |
|---|---|
| Accessibility service | Draws the floating overlays and runs system actions and gestures |
| Notification access | Lets Glimpse detect new notifications and display the lock-screen pill |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Asks Android to exempt Orbit Touch from aggressive battery killing |
| `WRITE_SETTINGS` | Optional permission that is only needed if you use the Rotation lock action |
| `POST_NOTIFICATIONS` | Optional permission on Android 13 and newer to show an alert if Android stops Orbit Touch |
| `RECEIVE_BOOT_COMPLETED` | Checks once after a reboot that Orbit Touch restarted cleanly |
| `SEC_EYECOMFORT_BROADCAST` | Used on Samsung phones to open the Eye comfort shield page |

</details>

---

## Roadmap & known limits

- [x] Floating orb, customizable 1 to 12 item ring menu, tap actions, and floating volume bar
- [x] Recorded single-finger gestures and app shortcuts
- [x] Glimpse screen wake, lock-screen pill preview, pocket mode, and quiet hours
- [x] Hide in chosen apps and stop-alert watchdog
- [ ] Multi-finger gestures such as pinch
- Wi-Fi, Bluetooth, Mobile data, and Location open Android's own toggle sheet because Android restricts apps from flipping them directly.

See [CHANGELOG.md](CHANGELOG.md) for release notes and [PROGRESS.md](PROGRESS.md) for dev notes.

---

Built by [Ridzzz0Alam](https://github.com/Ridzzz0Alam). Feedback and ideas are welcome through GitHub issues.
