<div align="center">

# Orbit Touch

**An iPhone-style AssistiveTouch floating button for Android — plus lock-screen notification wake.**

Drag a tiny orb anywhere on screen. Tap it for a one-handed ring menu of shortcuts, apps, and saved gestures.  
Built in Kotlin for personal use — lightweight, private, and completely offline.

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

Orbit Touch gives you fast, one-handed access to phone controls without reaching for hardware buttons or the top of the screen:

- **Floating orb** — Drag it anywhere; it snaps to the nearest edge, fades when idle, and hides automatically on the lock screen or during screenshots. Customize **single tap**, **double tap**, and **long press** to run any action, app, or gesture.
- **One-handed ring menu** — Opens right next to the orb with **1–12 items** you pick and arrange: system actions (Home, Back, Recents, Lock, Screenshot, Notifications, Quick Settings, Volume, Power menu), a **Device** submenu (flashlight, mute, rotation lock, split screen, Wi-Fi, Bluetooth, Mobile data, Location, Eye comfort), and any installed app.
- **Recorded gestures** — Draw a tap, swipe, or path once and replay it anywhere from the orb or menu.
- **Floating volume bar** — Optional movable **+ / −** strip that snaps to the edge and fades just like the orb. Tap for one step, or hold to repeat.
- **Glimpse lock-screen wake** — Lights up your lock screen when notifications arrive from chosen apps (or all apps) and shows a compact pop-up pill at the top. Tap the arrow to read the full message, tap the pill to open the app, or swipe away. Includes **Hide message text**, **Pocket mode**, **Quiet hours**, and **Do Not Disturb** support.
- **Smart hiding & stop alerts** — Auto-hide the orb (and optionally the volume bar) inside apps you choose, like games or video. Toggle everything from a **Quick Settings tile**, and get a quick alert if Android ever switches Orbit Touch off.

---

## Screenshots

> Captured on a OnePlus 7 (Android 12).

### Floating orb, ring menu & Glimpse pill

| Floating orb | Ring menu |
|:---:|:---:|
| <img src="docs/screenshots/floating-orb.png" width="230" /> | <img src="docs/screenshots/radial-menu.png" width="230" /> |

<p align="center">
  <img src="docs/screenshots/preview-pill.png" width="420" alt="Glimpse notification pill preview" /><br/>
  <sub><b>Glimpse notification pill</b> — compact by default, tap the arrow to expand, swipe to dismiss.</sub>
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

The setup card inside the app guides you through each step:

1. **Android 13+ only:** If the Accessibility toggle is greyed out, open **App info → ⋮ → Allow restricted settings**.
2. Go to **Settings → Accessibility → Installed apps → Orbit Touch → On**. The orb appears right away.
3. Tap **Allow** on the battery prompt so Android doesn't put Orbit Touch to sleep.
4. *(Optional)* Grant **Notification access** on the Glimpse tab to enable lock-screen wake, **Notifications** (Android 13+) for stop alerts, **Modify system settings** for Rotation lock, and add the **Orbit Touch** Quick Settings tile.

<details>
<summary><b>Phone-specific tips to keep Orbit Touch running (Samsung & OnePlus)</b></summary>

- **Samsung:** Settings → Battery → Background usage limits → **Never sleeping apps** → add Orbit Touch.
- **OnePlus:** App info → Battery → **Don't optimize**, allow **Auto-launch** (so the boot check can run), and lock Orbit Touch in Recents.
- **Via ADB:** `adb shell dumpsys deviceidle whitelist +com.orbittouch`

</details>

---

## Privacy & battery

- **100% offline** — Orbit Touch doesn't even request the internet permission. Settings and recorded gestures stay on your device.
- **No screen reading** — The accessibility service never reads text on your screen; *Hide in apps* only checks which app is currently in front.
- **Notifications stay private** — Glimpse only uses notification details to wake the screen and show the temporary preview pill. Nothing is logged, stored, or sent anywhere.
- **Battery friendly** — Zero polling loops, zero wake locks, and no permanent foreground notification. Pocket mode checks the proximity sensor for a fraction of a second only when a notification arrives.

---

## Under the hood

Orbit Touch is a single-module Kotlin app built with **no third-party dependencies** beyond AndroidX and Jetpack Compose (even all icons are drawn from inline SVG paths).

| Layer | Built with |
|---|---|
| Language & build | Kotlin 2.4.21 · Gradle 9.9.1 (Kotlin DSL + version catalog) · AGP 9.5.3 |
| Settings UI | Jetpack Compose (BOM 2026.11.01) · Material 3 |
| Overlays | Classic Android Views using `TYPE_ACCESSIBILITY_OVERLAY` |
| System integration | `AccessibilityService` · `NotificationListenerService` · `TileService` |
| Storage | `SharedPreferences` + JSON for recorded gestures |
| SDK targets | `minSdk 31` · `targetSdk 37` · `compileSdk 37.2` |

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
│   ├── RadialLayout.kt                # 1–12 item ring layout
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
└── ui/                                # Compose screens: Orb, Menu editor, Gestures, Glimpse, What's new
```

</details>

<details>
<summary><b>Permissions explained</b></summary>

| Permission | Purpose |
|---|---|
| Accessibility service | Draw the floating overlays and run system actions & gestures |
| Notification access | Glimpse: detect new notifications and display the lock-screen pill |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Ask Android to exempt Orbit Touch from aggressive battery killing |
| `WRITE_SETTINGS` | Optional — only needed if you use the Rotation lock action |
| `POST_NOTIFICATIONS` | Optional (Android 13+) — show an alert if Android stops Orbit Touch |
| `RECEIVE_BOOT_COMPLETED` | Check once after a reboot that Orbit Touch restarted cleanly |
| `SEC_EYECOMFORT_BROADCAST` | Samsung only — open the Eye comfort shield page |

</details>

---

## Roadmap & known limits

- [x] Floating orb, customizable 1–12 item ring menu, tap actions & floating volume bar
- [x] Recorded single-finger gestures & app shortcuts
- [x] Glimpse screen wake, lock-screen pill preview, pocket mode & quiet hours
- [x] Hide in chosen apps & stop-alert watchdog
- [ ] Multi-finger gestures (such as pinch)
- *Note:* Wi-Fi, Bluetooth, Mobile data, and Location open Android's own toggle sheet because Android restricts apps from flipping them directly.

See [CHANGELOG.md](CHANGELOG.md) for release notes and [PROGRESS.md](PROGRESS.md) for dev notes.

---

**Author:** [Ridzzz0Alam](https://github.com/Ridzzz0Alam) — feedback and ideas are welcome via issues.
