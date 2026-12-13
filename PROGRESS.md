# Orbit Touch — progress log

Last updated: 2026-12-13. Read this first when picking the project back up, together with
`CLAUDE.md` / `AGENTS.md` (rules for agents) and `README.md` (overview).

## Where things stand

| Phase | What it covers | Status |
|---|---|---|
| 1+2 | Floating orb + menu panel | ✅ Done and pushed |
| 3 | Gestures & actions | ✅ Tested on the OnePlus 7 (2026-12-13); pinch / multi-finger gestures not done |
| 4 | Staying alive | ⬜ Not started |
| 5 | Settings | 🟡 Built parts tested on the OnePlus 7 (2026-12-13); "hide orb in chosen apps" not done |

## Done and confirmed on the OnePlus 7

- Orb appears, drags smoothly, snaps to the nearer edge, can't go under the status/navigation bar.
- Fades after idle, solid again on touch.
- Double tap locks the screen; 300 ms felt slow, so it was cut to 200 ms (now adjustable).
- Orb hides on the lock screen and comes back after unlocking.
- "Show orb" switch turns the orb off and on.
- Accessibility service enabled, battery whitelist set, standby bucket exempted.

## Samsung S23 Ultra (2026-12-12)

- Debug build installed over wireless debugging (found via `adb mdns services`, model SM-S918B).
- Accessibility service enabled; **the orb shows up** on the S23. Nothing else tested there yet.
- When both phones are connected, every adb command needs `-s <serial>`.

## Floating volume buttons (2026-12-13)

Added to replace a paid volume-button app. Off by default; "Volume Bar" switch on the Orb tab.
Checked on the OnePlus 7 (via adb taps/drags): drag snaps to the edge and the position is saved and
restored after a restart; tap +/− changes volume one step; holding repeats; the switch shows/removes
the bar; gray discs match the orb. Not yet checked: after a real reboot, and on the S23.

The settings app was also redesigned the same day (Orb / Menu / Gestures tabs, new theme in
`ui/OrbitTheme.kt`); all three tabs open without crashes on the OnePlus 7.

## Phase 3 + 5 test pass on the OnePlus 7 (2026-12-13, driven over adb)

Passed:
- Single tap opens the menu; with double tap set to "Nothing" it opens straight away.
- Long press (set to Screenshot) takes a screenshot.
- Tap-action picker saves the chosen action (double tap set to Nothing, then back to Lock).
- Appearance sliders: size resizes the live orb; idle opacity visibly dims the faded orb;
  fade delay saves. All restored afterwards.
- Device submenu: Volume +/- (menu stays open), Mute on/off, Flashlight on/off, Rotation lock
  on/off, Split screen on/off, Wi-Fi and Bluetooth panels open, Back returns to the main menu.
- App shortcut (Settings) shows its icon in the menu and opens the app.
- Recorded gesture: recorded a swipe, added it to the menu, replay swiped the home screen to the
  next page; deleting it also removed it from the menu.
- Menu editor: swap, replace, add up to 12 (Add is blocked at 12), remove.
- Quick Settings tile: toggles the orb (Shown / Hidden).
- App name "Orbit Touch"; launcher icon matches the orb.

Fixed during the test: removing the **last** tile in the menu editor crashed the app
(`MenuEditor.kt`, the hint text read a stale index while fading out).

Not tested yet: Lock action (can't unlock over adb), menu Reset and the 1-item minimum, the tile's
"Service off" state.

Note for later: deleting a gesture happens on one tap with no confirmation.

## Still unchecked from Phase 1+2

- Each of the original 9 menu buttons, especially Screenshot (orb and menu must not be in the image).
- Rotating the phone keeps the orb on screen and snapped to an edge.
- Orb still there after 30 min with the screen off, and after a reboot.

## Remaining work

- **Phase 3:** multi-finger gestures (e.g. pinch) for recording/replay.
- **Phase 4:** watchdog notification if the accessibility service gets disabled;
  `POST_NOTIFICATIONS`; boot check; guide screen for Samsung "Never sleeping apps" and OnePlus
  battery settings.
- **Phase 5:** hide the orb in chosen apps (using `TYPE_WINDOW_STATE_CHANGED`).
- Optional cleanups:
  - Replace the deprecated `Slider` overload in `ui/SettingsScreen.kt` (build warning only).
  - Delete the unused template `.webp` launcher bitmaps in `mipmap-*dpi/` (minSdk 31 only uses the
    adaptive icon) — ask the owner first.

## Key decisions and gotchas

- **minSdk 31:** the OnePlus 7 runs Android 12 (API 31), not 13 as `OrbitTouch_ALL_IN_ONE.md` says.
- **compileSdk 37.2:** Compose BOM 2026.11.01 needs compileSdk 37.1+; platform `android-37.2` is
  installed and `app/build.gradle.kts` uses `release(37) { minorApiLevel = 2 }`.
- **Screen broadcasts must be registered EXPORTED.** On Android 12, `RECEIVER_NOT_EXPORTED` adds an
  app-only permission that SystemUI (sender of `USER_PRESENT`) lacks, so the unlock was skipped and the
  orb stayed hidden. A window-change event also unhides it as a backup.
- **Storage:** SharedPreferences, not DataStore (owner chose no new dependency). Menu stored as
  `|`-separated tokens (`A:HOME`, `P:<package>`, `G:<gesture id>`); the old comma format is migrated.
- **Gestures** are stored in screen pixels, so they replay at the same spot; one finger only.
- **Git:** commit only as the owner, no AI co-author lines, push after each completed phase.
- `adb` lives at `~/Android/Sdk/platform-tools/adb` (not on PATH). Wireless debugging port changes
  after reboot: `adb connect <ip>:<port>`.
