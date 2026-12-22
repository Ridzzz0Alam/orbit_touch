# Orbit Touch — progress log

Last updated: 2026-12-22. Read this first when picking the project back up, together with
`CLAUDE.md` / `AGENTS.md` (rules for agents), `README.md` (overview) and `CHANGELOG.md`
(every update with its version).

**Current version: 0.7.0 (versionCode 34)**, released 2026-12-22 at the end of the day, APK on GitHub Releases. Not on the S23 yet. New changes go under "Next version" in CHANGELOG.md until the owner says that's all for the day.

## 2026-12-22 — released as 0.7.0

- Tapping Notifications / Control Center while that panel is open closes it; the other button
  switches (`ef2d3cf`).
- Fixes from a review the owner supplied (`dc5d186`): lock screen and other System UI windows no
  longer count as an open panel, a pending panel switch can be cancelled, the orb and volume bar
  keep their edge and height through rotation and avoid side insets in landscape, tapping mid-snap
  no longer strands them, drops no longer reload the settings.
- Confirmed by the owner on the OnePlus 7. **Not tried on the S23 yet**: it advertised wireless
  debugging but refused connections (VPN?), so the owner installs the APK there by hand. Check that
  Samsung's panels close and switch there.
- Pinch / multi-finger gestures are still the only open item before 1.0.0.

## 2026-12-18 — released as 0.6.9

- The orb now saves which edge it snapped to and its height when dropped (`KEY_ORB_ON_RIGHT` /
  `KEY_ORB_Y` in `OrbSettings`, `onMoved` in `FloatingOrb`, same pattern as the volume bar) and
  starts there when the service connects. Tested by the owner on the OnePlus 7, pushed (`249e1f9`),
  installed on both phones (the S23 reconnected by itself). Released as 0.6.9 (versionCode 33)
  when the owner said "that's all for today".
- Ideas offered to the owner, none chosen yet: backup/restore of settings and gestures
  (recommended), edge peek, move above the keyboard, per-app tap actions, swipe on the orb, menu
  folders, more built-in actions, Glimpse per-app screen-on time / keyword filter / repeat reminder.
  Pinch / multi-finger gestures are still the only open item before 1.0.0.

## 2026-12-15 — released as 0.6.8

**End of day summary.** Everything from today shipped as one version, **0.6.8 (versionCode 32)**,
pushed (`b0df1c1`) and installed on both phones. Done today:
- Quick Settings tile hides the orb and the volume bar together; in the app each has its own switch.
- **Glimpse phase:** wake the lock screen for chosen / all apps, screen-on time 0-10 s, quiet hours,
  Do Not Disturb, pocket mode, Samsung-style notification pill with expand (≥ 8 s) and swipe.
- **Phase 4 (staying alive):** watchdog warning notification, boot / update check, Notifications
  setup step. The owner removed my "Keep Orbit Touch running" card and keeps the UI their own way
  (see memory: don't touch the UI unless asked).
- **Phase 5 finished:** "Hide in apps" (orb, and optionally the volume bar).
- Owner's own work: What's new screen (changelog bundled as an asset), Glimpse pill live preview,
  confirmations before reset / delete, many fixes.
- README rewritten with new screenshots and Excalidraw-style diagrams (`docs/diagrams`, editable
  `.excalidraw` files next to the PNGs).
- New version rule: the version only changes when the owner says "that's all for today".

The notes below use the per-change version numbers that were used during the day
(0.6.8 … 0.8.1); those builds were all folded into the released 0.6.8.

- 0.6.8: turning the orb off (tile or "Show orb") also hides the volume buttons. Confirmed, pushed.
- The owner chose a **Glimpse phase before Phase 4** (like the "Glimpse Notifications" app) and
  approved the architecture change: `service/GlimpseListenerService` (notification listener) +
  invisible `WakeActivity` that turns the screen on over the lock screen; no wake locks.
- 0.6.9 = Glimpse step 1 (Glimpse tab): wake for chosen apps, screen-on time 5-30 s (then the
  screen is switched off via the accessibility service's lock action), quiet hours, follow Do Not
  Disturb. Confirmed on the OnePlus 7, pushed with 0.7.0.
- 0.7.0: screen-on time 0-10 s (0 = phone's own timeout), "All apps" option, and the app's orb /
  volume switches are separate again while the Quick Settings tile hides both. Confirmed, pushed.
- 0.7.1: with "All apps" on, the list shows every app ticked; unticking one turns "All apps" off
  and keeps the rest ticked. Confirmed, pushed.
- 0.7.2: unticking was slow (app icons loaded on the main thread, and the Apps card suddenly listed
  100+ apps). Icons now load in the background with a cache; long choices show as a summary.
  Confirmed, pushed.
- 0.7.3: ticking every app again switches "All apps" back on.
- 0.7.4: switching "All apps" off by hand unticks every app. 0.7.3 + 0.7.4 confirmed, pushed.
- 0.7.5 = Glimpse step 2: preview card on the lock screen (`overlay/GlimpseCard.kt`, an
  accessibility overlay; tap opens the notification's contentIntent, swipe dismisses, "Hide
  message text") and pocket mode (one proximity reading per notification, wake-up sensor; no
  answer within 700 ms = wake anyway). Checked over adb: wake, card and switch-off work; the
  OnePlus 7's proximity reads 5.0 cm (= far, max range 5.0) when uncovered. Covered not yet
  tested. Note: the real Glimpse app is also installed on the OnePlus 7 and sometimes lights the
  screen first; the card is then still shown. New README with screenshots in `docs/screenshots/`.
  Confirmed by the owner on the OnePlus 7 (loves the card), pushed.
- 0.7.6: the owner's own fixes (menu-editor app icons, no switch-off during calls, card/unlock
  races, tile "Off in app", skip non-launchable apps with "All apps", settings display fixes).
  Reviewed, confirmed on both phones, pushed. Note: with "All apps" on, adb test notifications
  (com.android.shell) no longer wake the screen. The S23 skips the preview card (it has its own);
  turn "Show preview card" off there.
- 0.7.7: preview card restyled like Samsung's pop-up (pill, round icon, sender in bold, one line,
  ▾ expands), max ~74% of the screen wide. 0.7.8: the owner's follow-up fixes (expand keeps the
  screen on at least 8 s, line breaks flattened, precise ▾ hit area, no touches while dismissing).
  Pushed; installed on both phones.
- 0.7.9 = Phase 4 (staying alive): watchdog warning notification (off / on-but-not-running),
  reboot and update check, notifications setup step, "Keep Orbit Touch running" card. OnePlus's
  OplusAppStartupManager blocks the app from starting for MY_PACKAGE_REPLACED (and likely
  BOOT_COMPLETED) unless auto-launch is allowed; the Glimpse listener's check covers that.
  adb can't toggle the accessibility setting on the OnePlus, so the off/on test is the owner's.
  Confirmed by the owner on the OnePlus, pushed. On the S23 the update check runs (Samsung
  doesn't block it). Phase 4 done.

## Where we stopped (2026-12-13)

Paused by the owner after 0.6.7 was confirmed on both phones. Everything is pushed.

Done on 2026-12-13 after 0.5.0 (all confirmed on both phones, see `CHANGELOG.md`):
- 0.6.0: classic grid removed; the iPhone-style ring holds 1-12 items (`overlay/RadialLayout.kt`).
- 0.6.1-0.6.2: Mobile data, Location and Eye comfort in the Device submenu (they open the
  system switch; apps can't flip these directly). Samsung's Eye comfort page needs the normal
  permission `com.samsung.android.permission.SEC_EYECOMFORT_BROADCAST` (in the manifest).
- 0.6.3-0.6.4: labels never cut off; the ring/menu size follows the number of items.
- 0.6.5-0.6.6: reworked open/close animation and faster opening — the owner disliked the look,
  so 0.6.7 restored the original animation (menu code identical to 0.6.4). Don't change the
  animation again unless the owner asks.
- Version rule from now on: each update moves only the last digit (0.6.7 → 0.6.8 … 0.6.9 → 0.7.0).
- Turned down: auto-tapping Quick Settings tiles (would need reading the screen).
- Known: after a reinstall the S23 can leave the accessibility service stuck "binding" (no orb);
  turning Orbit Touch off and on in Accessibility settings fixes it.
Next up (when the owner says so): Phases 1–5 are done. The only open item before **1.0.0** is
Phase 3's multi-finger gestures (pinch): build them, or agree to drop them. Next version number:
0.6.9, only when the owner says the day's work is done.

## Where things stand

| Phase | What it covers | Status |
|---|---|---|
| 1+2 | Floating orb + menu panel | ✅ Done and pushed |
| 3 | Gestures & actions | ✅ Tested on the OnePlus 7 (2026-12-13); pinch / multi-finger gestures not done |
| Glimpse | Wake screen for notifications | ✅ Steps 1 and 2 done (0.7.5), tested on the OnePlus 7 |
| 4 | Staying alive | ✅ Done on 2026-12-15 (tested on the OnePlus 7) |
| 5 | Settings | ✅ Done on 2026-12-15, including "Hide in apps" (tested on the OnePlus 7) |
| extra | Floating volume buttons, radial menu, redesigned app | ✅ Tested on both phones (2026-12-13) |

## Done and confirmed on the OnePlus 7

- Orb appears, drags smoothly, snaps to the nearer edge, can't go under the status/navigation bar.
- Fades after idle, solid again on touch.
- Double tap locks the screen; 300 ms felt slow, so it was cut to 200 ms (now adjustable).
- Orb hides on the lock screen and comes back after unlocking.
- "Show orb" switch turns the orb off and on.
- Accessibility service enabled, battery whitelist set, standby bucket exempted.

## Samsung S23 Ultra

- Debug build installed over wireless debugging (found via `adb mdns services`, model SM-S918B).
- 2026-12-13: has the same build as the OnePlus (now 0.6.7; earlier 0.4.1). Tested there: radial menu, switching
  between Notifications and Quick Settings, double tap.
- The app shows "2 of 3 permissions enabled" on the S23 — check which one is missing.
- When both phones are connected, every adb command needs `-s <serial>`, and install with
  `adb -s <serial> install -r app/build/outputs/apk/debug/app-debug.apk`
  (`./gradlew installDebug` installs on every connected phone).
- Samsung's `dumpsys window` prints window positions as `frame=[..]`, not `mFrame=`.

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

## Fixed on 2026-12-13 after testing

- Double tap sometimes opened the menu: the window now ends at the second touch-down (0.4.1).
  Real taps measured 51–92 ms apart on both phones.
- S23: "Notifications" did nothing while Quick Settings was open (and the reverse): the open panel
  is closed first, then the requested one opens 600 ms later (0.4.1). Small catch: after the
  owner closes the panel by swiping, the app may not notice, so the next switch waits 600 ms
  unnecessarily (still works).

## Still unchecked from Phase 1+2

- Menu buttons: all checked on 2026-12-13 except Lock.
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
- **Versions:** the version changes only when the owner says so (see CLAUDE.md); until then changes go under "Next version" in CHANGELOG.md.
- `adb` lives at `~/Android/Sdk/platform-tools/adb` (not on PATH). Wireless debugging port changes
  after reboot: `adb connect <ip>:<port>`.
