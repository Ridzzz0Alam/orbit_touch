# Orbit Touch — version history

Each version collects the changes from a stretch of work. The version lives in
`app/build.gradle.kts` (`versionName` / `versionCode`) and shows in Android's App info. This
list is also shown inside the app: tap the version tag at the bottom of the Orb tab ("What's new").

**How versions go up** (`MAJOR.MINOR.PATCH`):
- Since 2026-12-15 the version changes only when the owner says so (usually "that's all for
  today"). Everything done until then is collected under "Next version" at the top.
- Each new version moves the last digit up by one: 0.6.7 → 0.6.8 → … → 0.6.9, then 0.7.0
- `versionCode` (Android's internal number) only ever goes up, so it can be ahead of the version name
- 1.0.0 once Phases 1–5 are finished

Versions before 0.4.1 were numbered afterwards from the git history; those builds themselves still
reported "1.0".

---

## 0.7.0 — 2026-12-22 (versionCode 34)
- New: **Tap again to close.** Tapping Notifications or Control Center while that panel is already open now closes it. Tapping the other one still switches between them.
- Fixed: **Rotating the phone no longer moves the orb.** The orb and the volume bar stay on the side you put them when you turn the phone sideways, and go back to the same height when you turn it upright again.
- Fixed: In landscape, the orb and the volume bar no longer sit under the camera cutout or the navigation buttons.
- Fixed: Tapping the orb or the volume bar while it is still sliding to the edge no longer leaves it stranded partway.

## 0.6.9 — 2026-12-18 (versionCode 33)
- Improved: **The orb stays where you put it.** It remembers which side and how high you last left it, and comes back to that spot after a restart, a phone reboot or an app update, just like the volume bar already did.

## 0.6.8 — 2026-12-15 (versionCode 32)
- New: **Glimpse screen wake.** Lights up your lock screen when notifications arrive from your chosen apps (or all apps), with quiet hours, Do Not Disturb support, and pocket mode so the screen stays off in your pocket or bag.
- New: **Lock-screen notification pill.** Shows a compact pop-up pill at the top of the lock screen. Tap the arrow to read the full message, tap the pill to open the app, or swipe away. Includes a privacy toggle to hide message text and a live preview in settings.
- New: **Hide in apps.** Automatically hides the floating orb (and optionally the volume bar) while full-screen apps like games or videos are open, then brings it back when you leave.
- New: **Stop alerts.** Sends a notification with a quick shortcut if Android turns Orbit Touch off after an update or battery clean-up.
- Improved: **Cleaner, safer settings.** Asks before resetting your orb, menu, or deleting gestures, folds away extra Glimpse options while off, and adds an "All apps" badge along with this "What's new" screen.
- Fixed: **Smoother & more reliable.** Faster app icon loading, accurate Quick Settings tile status, and no screen shut-off during phone calls.

## 0.6.7 — 2026-12-13 (versionCode 17)
- Changed back: the menu's opening and closing animation is exactly as it was in 0.6.4 again.
  You preferred the original look over the reworked animation of 0.6.5 and 0.6.6, so both of
  those changes (including the faster start from 0.6.6) were undone.

## 0.6.6 — 2026-12-13 (versionCode 16)
- Faster: the menu now starts opening sooner after you tap the orb. Measured on the OnePlus 7:
  from 160–290 ms down to about 90–130 ms.
  - The menu's tiles are prepared ahead of time and reused, instead of being rebuilt on every
    tap. They're refreshed quietly a moment after the menu closes, and right away when you change
    the menu, so renamed apps and gestures still show up.
  - The menu's window is created once and then only shown and hidden, instead of being created
    and thrown away every time. While hidden it isn't drawn, doesn't catch touches, and uses
    almost no memory.
- Note: if a double-tap action is set, a single tap still waits for the "Double-tap window"
  time (in settings) to make sure no second tap is coming.

## 0.6.5 — 2026-12-13 (versionCode 15)
- Fixed: opening and closing the menu stuttered on the OnePlus 7. Measured there before → after:
  the slowest frames went from about 100 ms to about 16–20 ms (smooth 60 frames a second).
  - The animation now starts only once the menu is really on screen, so it no longer jumps ahead.
  - The orb is no longer hidden in a way that made Android rebuild its window mid-animation; it
    stays under the growing menu and is turned see-through once the menu is fully open.
  - When closing, the orb comes back under the shrinking menu before the menu goes away, so there
    is no blank moment.
  - The menu is drawn once and then just scaled while it moves, instead of being redrawn on every
    frame; the tiles grow together with the menu instead of fading in separately.

## 0.6.4 — 2026-12-13 (versionCode 14)
- Changed: the menu's size now follows how many items it has. With a few items it's a small ring;
  each item you add makes the ring a bit bigger, up to nearly the screen's width with 12. The tiles
  stay full size the whole time (before, the ring was always the same size and the tiles shrank
  with 10–12 items). The Device submenu, with 11 controls, uses the big ring. The menu editor
  preview grows and shrinks the same way.

## 0.6.3 — 2026-12-13 (versionCode 13)
- Fixed: with 10–12 items in the ring (and in the full Device submenu), two-line names like
  "Eye comfort", "Mobile data" and "Control Center" lost their second line. The icon circle and
  text now shrink a little along with the tiles, so both lines always fit. The menu editor preview
  got the same fix. Labels also no longer grow with the phone's font size setting, since the tiles
  have a fixed size.

## 0.6.2 — 2026-12-13 (versionCode 12)
- New: "Eye comfort" (blue light filter) in the Device submenu, and available for the main menu and
  the orb's taps. It opens the phone's own page with the on/off switch at the top: "Eye comfort
  shield" on the S23, "Eye comfort" on the OnePlus. If a phone won't open that page, Display
  settings open instead.
- The Device submenu ring now holds 11 controls around the Back button.

## 0.6.1 — 2026-12-13 (versionCode 11)
- New: "Mobile data" and "Location" in the Device submenu, and available for the main menu and the
  orb's tap / double tap / long press. Like Wi-Fi and Bluetooth they open the switch for you
  (Android doesn't let apps flip them directly): Mobile data opens the small Internet pop-up with
  the SIM switch, Location opens the Location page with its on/off switch at the top.
- The Device submenu ring now holds 10 controls around the Back button.

## 0.6.0 — 2026-12-13 (versionCode 10)
- Changed: the menu is always the iPhone-style ring now. The "Classic Grid" style and its switch in
  the menu editor are gone.
- New: the ring holds all 12 items. From 9 items on, the fifth item (Home by default) sits in the
  middle and the rest go around it; with 10–12 items the tiles get a little smaller and the ring a
  little wider so nothing overlaps. Before, more than 9 items fell back to the grid.
- The menu editor preview shows exactly the same ring as the real menu.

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
