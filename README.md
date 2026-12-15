<div align="center">

# Orbit Touch

**A floating assistive button for Android, in the style of iPhone's AssistiveTouch, built with Kotlin.**

A small orb stays on top of every app. Tap it for a ring menu of system actions, your favourite apps
and recorded gestures. Glimpse lights up the lock screen when a notification arrives and shows it
on a preview card.

![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Android](https://img.shields.io/badge/Android-12%2B%20(API%2031)-34A853?logo=android&logoColor=white)
![AccessibilityService](https://img.shields.io/badge/AccessibilityService-overlays-2563EB)
![No dependencies](https://img.shields.io/badge/extra%20libraries-none-2563EB)

<img src="docs/screenshots/banner.png" alt="Orbit Touch: the floating orb, the ring menu and the settings screens" width="100%" />

</div>

---

## Contents

- [Overview](#overview)
- [Features](#features)
- [Screenshots](#screenshots)
- [Tech stack](#tech-stack)
- [Architecture](#architecture)
- [How it works](#how-it-works)
- [Project structure](#project-structure)
- [Getting started](#getting-started)
- [Permissions](#permissions)
- [Battery and privacy](#battery-and-privacy)
- [Limitations and roadmap](#limitations-and-roadmap)
- [Author](#author)

## Overview

Orbit Touch is a single-module Android app written in Kotlin. Its core is an
**AccessibilityService** that draws the orb, the menu, the volume buttons and the Glimpse card as
accessibility overlays and runs actions with `performGlobalAction()` and `dispatchGesture()`.
Because the system binds the service itself, it keeps running without a foreground service, a
permanent notification or the "draw over other apps" permission.

Everything stays on the phone: settings live in SharedPreferences, recorded gestures are stored as
JSON, and the app has no internet permission at all. It is a personal project and is not published
on the Play Store.

Highlights:

- **Floating orb:** drag it anywhere. It snaps to the nearest edge, fades when idle and hides on the lock screen.
- **Ring menu:** 1–12 items you choose and arrange, opening right next to the orb for one-handed use.
- **Tap actions:** single tap, double tap and long press each run any action, app or gesture.
- **Recorded gestures:** draw a swipe or path once, replay it anywhere.
- **Floating volume buttons:** an optional movable + / − bar.
- **Glimpse:** wakes the lock screen for new notifications, with a preview card, pocket mode and quiet hours.

## Features

### The orb
- Drag the orb anywhere. When you let go it snaps to the nearest side edge and remembers the spot.
- After a few seconds it fades to a see-through idle state, and a touch brings it back.
- It hides itself on the lock screen and while a screenshot is taken.
- **Single tap**, **double tap** and **long press** can each be set to any built-in action, an app,
  a recorded gesture or nothing. Defaults: open menu, lock screen, nothing.
- **Appearance:** orb size, idle opacity, fade delay and double-tap speed. Changes apply live.

### The menu
- An iPhone-style **ring** of 1–12 items. The ring grows with the number of items, and labels are never cut off.
- It opens next to the orb, so it's reachable with one hand.
- Built-in actions: **Notifications**, **Control Center** (Quick Settings), **Screenshot**, **Back**,
  **Home**, **Recents**, **Lock**, **Volume**, **Power menu**.
- **Device** submenu: Volume +, Volume −, Mute, Flashlight, Rotation lock, Split screen, and
  shortcuts to the Wi-Fi, Bluetooth, Mobile data, Location and Eye comfort switches.
- **App shortcuts:** any installed app can go in the menu.
- **Menu editor:** tap a tile to replace or remove it, or tap two tiles to swap them.

### Recorded gestures
- Record a tap, a swipe or a whole path with one finger, and give it a name.
- Replay it from the menu or from one of the orb's taps. The orb hides itself while the gesture runs,
  so the touches reach the app underneath.

### Floating volume buttons
- An optional + / − bar that you can move. It snaps to an edge and fades like the orb.
- Tap for one step, hold to keep going.

### Glimpse
- When a notification arrives while the screen is off, the lock screen lights up, then switches off
  again by itself after the time you choose (0–10 s, or the phone's own timeout).
- **Preview card:** the app, title and message on a card at the top of the lock screen. Tap it to
  open the notification (the phone asks you to unlock first), or swipe it away. **Hide message text**
  shows only the app name.
- **Pocket mode:** the proximity sensor is checked first, so the screen stays dark in a pocket, a bag or face down.
- **Apps:** choose which apps may wake the screen, or switch on **All apps**.
- **Quiet time:** quiet hours, and an option to follow Do Not Disturb.
- Silent notifications, ongoing ones (music, downloads) and quiet updates never wake the screen.

### Show and hide
- In the app, the orb and the volume buttons each have their own switch.
- The **Quick Settings tile** hides or shows both together, from anywhere.

## Screenshots

> Taken on a OnePlus 7 (Android 12). The preview card shows a test notification sent over adb.

### The orb and the menu

| Floating orb | Ring menu | Preview card on the lock screen |
|:---:|:---:|:---:|
| <img src="docs/screenshots/floating-orb.png" width="230" /> | <img src="docs/screenshots/radial-menu.png" width="230" /> | <img src="docs/screenshots/lock-card.png" width="300" /> |

### Settings

| Orb | Orb touches and appearance | Menu editor | Gestures |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/orb-tab.png" width="200" /> | <img src="docs/screenshots/appearance.png" width="200" /> | <img src="docs/screenshots/menu-editor.png" width="200" /> | <img src="docs/screenshots/gestures.png" width="200" /> |

| Glimpse | Preview card, pocket mode and quiet time |
|:---:|:---:|
| <img src="docs/screenshots/glimpse.png" width="200" /> | <img src="docs/screenshots/glimpse-options.png" width="200" /> |

## Tech stack

| Area | Library / tool | Version |
|---|---|---|
| Language | Kotlin (AGP built-in Kotlin support) | 2.4.21 |
| Settings UI | Jetpack Compose (BOM), Material 3 | 2026.11.01 |
| Overlays | Classic Android Views drawn as `TYPE_ACCESSIBILITY_OVERLAY` | |
| Core | `AccessibilityService`, `NotificationListenerService`, `TileService` | |
| AndroidX | Core KTX, Activity Compose, Lifecycle | 1.19.1 / 1.13.0 / 2.11.1 |
| Storage | SharedPreferences, recorded gestures as JSON | |
| Build | Gradle (Kotlin DSL, version catalog), Android Gradle Plugin | 9.9.1 / 9.5.3 |
| Platform | `minSdk 31`, `targetSdk 37`, `compileSdk 37.2` | |

There are no extra libraries beyond AndroidX and Compose. Even the icons are SVG paths drawn by the app itself.

## Architecture

The services run in the same process as the settings screen and share one SharedPreferences file.
Every change on the settings screen is saved straight away, and the services pick it up live
through a change listener.

```mermaid
flowchart TB
    subgraph UI["Settings · Jetpack Compose"]
        direction LR
        MA["MainActivity"] --> Tabs["Tabs<br/>Orb · Menu · Gestures · Glimpse"]
        Tabs --> Pickers["Menu editor · entry picker<br/>gesture recorder · app chooser"]
    end

    subgraph Store["Storage"]
        direction LR
        Prefs[("SharedPreferences<br/>OrbSettings · GlimpseSettings")]
        Gest[("GestureStore<br/>JSON")]
    end

    subgraph Services["Services bound by the system"]
        direction LR
        A11y["OrbitAccessibilityService"]
        NL["GlimpseListenerService<br/>notification listener"]
        Tile["OrbTileService<br/>Quick Settings tile"]
    end

    subgraph Overlays["Overlays · classic Views"]
        direction LR
        Orb["FloatingOrb"]
        Menu["MenuPanel + RadialLayout"]
        Vol["VolumeButtons"]
        Card["GlimpseCard"]
    end

    UI -->|"saves settings"| Store
    Tile -->|"hide / show all"| Prefs
    Prefs -->|"change listener"| A11y
    A11y --> Overlays
    A11y -->|"performGlobalAction · dispatchGesture"| Sys["Android system"]
    NL -->|"wake · card · switch off"| A11y
    NL -->|"WakeActivity turns the screen on"| Sys
```

## How it works

### A tap on the orb

```mermaid
sequenceDiagram
    actor U as User
    participant O as FloatingOrb
    participant S as OrbitAccessibilityService
    participant M as MenuPanel
    participant R as ActionRunner

    U->>O: single tap
    O->>S: onSingleTap (waits for a possible double tap)
    S->>M: show() next to the orb
    U->>M: taps "Screenshot"
    M->>S: handleEntry(Screenshot)
    S->>O: hide (so it's not in the picture)
    S->>R: performGlobalAction(TAKE_SCREENSHOT)
    S->>O: show again
```

### Glimpse: a notification arrives

```mermaid
sequenceDiagram
    participant N as Another app
    participant L as GlimpseListenerService
    participant P as Proximity sensor
    participant W as WakeActivity
    participant S as OrbitAccessibilityService

    N->>L: onNotificationPosted
    L->>L: chosen app? not silent, ongoing or an update?<br/>not quiet hours or Do Not Disturb? screen off?
    L->>P: pocket mode: one reading, then the sensor is off again
    P-->>L: far (not covered)
    L->>W: start (setTurnScreenOn + setShowWhenLocked)
    W-->>W: screen on, closes itself
    L->>S: showGlimpseCard(app, title, text)
    Note over L,S: after the screen-on time, if still locked:<br/>performGlobalAction(LOCK_SCREEN) switches the screen off
```

Glimpse doesn't use a wake lock. Android's supported way to light the screen is an activity that
asks to turn the screen on, so `WakeActivity` does that and closes itself straight away.

## Project structure

```
app/src/main/java/com/orbittouch/
├── MainActivity.kt              # settings screen host, saves every change
├── WakeActivity.kt              # invisible screen that lights the lock screen for Glimpse
├── service/
│   ├── OrbitAccessibilityService.kt   # draws the overlays, runs actions, hides on the lock screen
│   ├── GlimpseListenerService.kt      # notification listener: wake rules, pocket mode, card
│   └── OrbTileService.kt              # Quick Settings tile
├── overlay/
│   ├── FloatingOrb.kt           # drag, edge snap, fade, tap / double tap / long press
│   ├── MenuPanel.kt             # the menu window and its Device submenu
│   ├── RadialLayout.kt          # the iPhone-style ring of 1-12 items
│   ├── VolumeButtons.kt         # movable + / - bar
│   ├── GlimpseCard.kt           # preview card on the lock screen
│   └── GlyphDrawable.kt         # icons drawn from SVG paths
├── actions/
│   ├── OrbAction.kt             # every built-in action
│   ├── MenuEntry.kt             # action, app or recorded gesture
│   └── ActionRunner.kt          # performs actions and replays gestures
├── util/
│   ├── OrbSettings.kt           # orb, menu, tap and tile settings
│   ├── GlimpseSettings.kt       # Glimpse settings
│   ├── GestureStore.kt          # recorded gestures as JSON
│   └── SetupChecks.kt           # permission checks and shortcuts to system settings
└── ui/                          # Compose: settings tabs, menu editor, pickers, gesture recorder, Glimpse tab
```

## Getting started

### Requirements
- Android Studio, or the Gradle wrapper on the command line
- Android SDK platform `android-37.2` (compileSdk 37.2), JDK 17 or newer
- A phone with Android 12 (API 31) or newer

### Build and run

```bash
git clone git@github.com:Ridzzz0Alam/orbit_touch.git
cd orbit_touch

./gradlew :app:assembleDebug
./gradlew :app:installDebug          # phone connected over USB or wireless debugging
adb shell am start -n com.orbittouch/.MainActivity
```

### First-time setup on the phone

The app's setup card walks through these:

1. **Android 13+ only:** if the Orbit Touch switch in Accessibility is greyed out, open
   App info → ⋮ → **Allow restricted settings**.
2. Settings → Accessibility → Installed apps → **Orbit Touch → On**. The orb appears.
3. Tap **Allow** to remove battery limits.
4. Optional: allow **Modify system settings**, needed only for the Rotation lock button.
5. Optional: add the **Orbit Touch** tile in Quick Settings.
6. For Glimpse: on the Glimpse tab, tap **Open notification access** and turn on **Orbit Touch Glimpse**.

Phone-specific extras:
- **Samsung:** Battery → Background usage limits → Never sleeping apps → add Orbit Touch.
- **OnePlus:** App info → Battery → Don't optimize, and lock the app in Recents.
- From a PC: `adb shell dumpsys deviceidle whitelist +com.orbittouch`

## Permissions

| Permission | Why |
|---|---|
| Accessibility service | Draw the orb, menu, volume bar and Glimpse card, and run system actions and gestures |
| Notification access | Glimpse: know when a notification arrives and show it on the preview card |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Show the system dialog that removes battery limits |
| `WRITE_SETTINGS` | Only for the Rotation lock button (granted by you on a system page) |
| `SEC_EYECOMFORT_BROADCAST` | Samsung only: open the Eye comfort shield page |

The app has **no internet permission**.

## Battery and privacy

- No polling loops and no wake locks: everything reacts to events (a touch, a notification, the screen turning on or off).
- Pocket mode switches the proximity sensor on for less than a second when a notification arrives, then off again.
- The accessibility service doesn't read screen content.
- Notifications are used only to decide whether to wake the screen and to show them on the card.
  Nothing is saved or sent anywhere.

## Limitations and roadmap

- [ ] Multi-finger gestures such as pinch (recorded gestures are one finger only)
- [ ] Hide the orb in chosen apps, for example games
- [ ] Watchdog notification if Android turns the accessibility service off, plus a check after reboot
- [ ] Guide screen for Samsung and OnePlus battery settings
- [ ] Wi-Fi, Bluetooth, Mobile data and Location open the system switch, because Android doesn't
      let apps flip them directly

Version history: [CHANGELOG.md](CHANGELOG.md) · Progress notes: [PROGRESS.md](PROGRESS.md)

## Author

**Ridzzz0Alam** · [GitHub](https://github.com/Ridzzz0Alam)

If you have feedback or ideas, feel free to open an issue.
