# Orbit Touch — version history

Every change that goes onto the phones is an update with its own version. The version lives in
`app/build.gradle.kts` (`versionName` / `versionCode`) and shows in Android's App info. Later this
list will also be shown inside the app.

**How versions go up** (`MAJOR.MINOR.PATCH`):
- New feature or visible change → MINOR (0.4.1 → 0.5.0)
- Bug fix or small tweak → PATCH (0.4.1 → 0.4.2)
- `versionCode` goes up by 1 with every update, no matter what kind
- 1.0.0 once Phases 1–5 are finished

Versions before 0.4.1 were numbered afterwards from the git history; those builds themselves still
reported "1.0".

---

## 0.5.0 — 2026-12-13 (versionCode 9)
- Changed: the menu now opens next to the orb instead of in the middle of the screen — on the orb's
  side, at the orb's height, kept clear of the status and navigation bars — so it can be used
  one-handed. It still grows out of the orb and shrinks back into it.

## 0.4.1 — 2026-12-13 (versionCode 8)
Commit `7a1f469`, version number set in the following commit.
- Fixed: double tap sometimes opened the menu instead of running its action. The double-tap window
  now runs from the first tap's lift to the second tap's touch-down, like Android's own detection.
  Checked with real taps on both phones: 51–92 ms between taps, no misses.
- Fixed: with Quick Settings open, "Notifications" did nothing on the S23 (and the reverse).
  The open system panel is now closed first, then the requested one opens.
- Tap timings are written to the log (tag `OrbitTouch`) for tuning.

## 0.4.0 — 2026-12-13 (versionCode 7)
Commit `b4de9d2`.
- New: iPhone-style radial menu (default), with a Radial / Classic Grid switch and live preview in
  the menu editor. More than 9 items fall back to the grid.
- New: the menu grows out of the orb and shrinks back into it; the orb hides while the menu is open.
- Fixed: the app screen did not update when the orb was switched off from the Quick Settings tile.
- Changed: status "Paused" now reads "Deactivated"; menu panel more opaque.

## 0.3.1 — 2026-12-13 (versionCode 6)
Commit `98e29de`.
- Fixed: removing the last tile in the menu editor crashed the app.

## 0.3.0 — 2026-12-13 (versionCode 5)
Commit `2c9ca46`.
- New: floating volume buttons — movable + / − bar, snaps to an edge, fades like the orb,
  remembers its position, tap for one step, hold to repeat. Off by default.
- New: redesigned settings app with Orb / Menu / Gestures tabs and a new theme.

## 0.2.0 — 2026-12-01 (versionCode 4)
Commit `8419ce2`.
- New: single / double / long press can each run any action, app or recorded gesture.
- New: Device submenu (volume, mute, flashlight, rotation lock, split screen, Wi-Fi, Bluetooth).
- New: app shortcuts and recorded gestures in the menu; menu editor (1–12 items).
- New: appearance settings (size, idle opacity, fade delay, double-tap speed); Quick Settings tile.

## 0.1.2 — 2026-12-01 (versionCode 3)
Commit `8677959`.
- Changed: launcher icon matches the floating orb.

## 0.1.1 — 2026-12-01 (versionCode 2)
Commit `fea0cb8`.
- Fixed: orb stayed hidden after unlocking.
- New: "Show orb" switch.

## 0.1.0 — 2026-12-01 (versionCode 1)
Commit `e9799cd`.
- First version: floating orb (drag, snap to edge, idle fade, hidden on the lock screen) and the
  menu panel.
