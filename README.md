# Orbit Touch

A floating assistive button for Android, in the style of iPhone's AssistiveTouch. A small orb stays
on top of every app; tap it for a quick menu of system actions, your favourite apps and recorded
gestures.

Personal project, not published on the Play Store.

## Features

- **Floating orb:** drag it anywhere. It snaps to the nearest side edge, fades when idle and hides
  on the lock screen.
- **Tap actions:** single tap, double tap and long press can each run any action, app or gesture.
  Defaults: open menu / lock screen / nothing.
- **Menu:** 1 to 12 items you choose and arrange. Built-in actions:
  - Notifications, Control Center (quick settings), Screenshot (the orb hides itself from it)
  - Back, Home, Recents, Lock, Volume, Power menu
  - **Device** submenu: Volume +/−, Mute, Flashlight, Rotation lock, Split screen, Wi-Fi, Bluetooth
- **App shortcuts:** put any installed app in the menu.
- **Recorded gestures:** draw a tap, swipe or path once and replay it from the menu or a tap action.
- **Appearance:** orb size, idle opacity, fade delay and double-tap speed, applied live.
- **Show / hide:** a switch in the app and a Quick Settings tile.
- No internet access, no ads, no analytics. It doesn't read screen content.

## How it works

Orbit Touch is an Android **AccessibilityService**. It draws the orb and menu as accessibility
overlays (`TYPE_ACCESSIBILITY_OVERLAY`) and performs actions with `performGlobalAction()` and
`dispatchGesture()`. Because the system binds the service, it survives battery management without a
foreground service or the "draw over other apps" permission.

```
app/src/main/java/com/orbittouch/
├── MainActivity.kt      setup + settings screen (Jetpack Compose)
├── service/             accessibility service, Quick Settings tile
├── overlay/             floating orb and menu panel (classic Views)
├── actions/             what each action does
├── util/                settings and gesture storage, setup checks
└── ui/                  Compose screens: settings, menu editor, pickers, gesture recorder
```

## Requirements

- Android 12 (API 31) or newer
- Android Studio / Android SDK with platform `android-37.2` (compileSdk 37.2)
- JDK 17+

## Build and install

```bash
./gradlew :app:assembleDebug
./gradlew :app:installDebug          # phone connected over USB or wireless debugging
adb shell am start -n com.orbittouch/.MainActivity
```

## First-time setup on the phone

The app's setup screen walks through these:

1. **Android 13+ only:** if the Orbit Touch switch in Accessibility is greyed out, open
   App info → ⋮ → **Allow restricted settings**.
2. Settings → Accessibility → Installed apps → **Orbit Touch → On**. The orb appears.
3. Tap **Allow** to remove battery limits.
4. Optional: allow **Modify system settings**, needed only for the Rotation lock button.
5. Optional: add the **Orbit Touch** tile in Quick Settings to show or hide the orb.

Phone-specific extras:
- **Samsung:** Battery → Background usage limits → Never sleeping apps → add Orbit Touch.
- **OnePlus:** App info → Battery → Don't optimize, and lock the app in Recents.
- From a PC: `adb shell dumpsys deviceidle whitelist +com.orbittouch`

## Status

Phases 1 and 2 (orb and menu) are done. Most of Phases 3 and 5 are built and waiting for testing.
See [PROGRESS.md](PROGRESS.md) for details and what's next.

Version history: see [CHANGELOG.md](CHANGELOG.md).
