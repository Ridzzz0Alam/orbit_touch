# Orbit Touch — version history

Each version collects the changes from a stretch of work. The version lives in
`app/build.gradle.kts` (`versionName` / `versionCode`) and shows in Android's App info. Later this
list will also be shown inside the app.

**How versions go up** (`MAJOR.MINOR.PATCH`):
- Since 2026-12-15 the version changes only when the owner says so (usually "that's all for
  today"). Everything done until then is collected under "Next version" at the top.
- Each new version moves the last digit up by one: 0.6.7 → 0.6.8 → … → 0.6.9, then 0.7.0
- `versionCode` (Android's internal number) only ever goes up, so it can be ahead of the version name
- 1.0.0 once Phases 1–5 are finished

Versions before 0.4.1 were numbered afterwards from the git history; those builds themselves still
reported "1.0".

---

## Next version (not numbered yet) — changes since 0.6.7
These changes are already on the phone. They get the version number 0.6.8 when the day's work is done.

- New: **Version tag & in-app "What's new"** at the bottom of the Orb tab. Tap it to see the
  installed version and read the full version history inside the app.
- New: **Live preview of the Glimpse notification pill** on the Glimpse tab. Tap the pill to test
  expanding and collapsing it, and watch it update immediately when toggling "Hide message text".
- Improved: the Glimpse tab now has shorter, cleaner descriptions and folds away its extra options
  while Glimpse is switched off.
- Improved: deleting a recorded gesture or tapping Reset (orb or menu) now asks for confirmation
  first, so you can't wipe them by accident.
- Fixed: the Quick Settings tile preview on the Gestures tab now matches the real tile ("Off in
  app" when both the orb and volume bar are off), and the "Hide in apps" row now has a divider and
  arrow matching the other rows.

- New: **Hide in apps** (Orb tab → Appearance & Behavior). Pick apps such as games or video, and the
  orb gets out of the way while one of them is open, then comes back when you leave it.
  - "Hide the volume bar too" decides whether the + / − bar hides as well (on by default).
  - Pulling down the notification shade or typing on the keyboard doesn't bring the orb back;
    switching to another app or the home screen does.

- Improved: in Glimpse's Apps card, "All apps" now stands out clearly with a highlighted badge,
  total app count, and row of app icons (tapping it opens Choose apps). The Choose apps dialog also
  shows a live count badge ("All N selected", "X of N selected", or "None selected").

- Changed: cleaned up the Orb tab — removed the subtitle text below the "Orbit Touch" heading.

- New: **Warning when Orbit Touch stops.** If Android switches off Orbit Touch's accessibility
  service (after an update, a crash or a battery clean-up), you get a notification instead of the
  orb just disappearing. Tap it to go straight to the switch.
  - It also warns when the service is switched on but didn't start, which can happen after an
    update. Turning Orbit Touch off and on again fixes that.
  - It checks once after the phone restarts and after each update of the app.
  - It works best with Glimpse's notification access on. You can turn the warning off with
    "Warn if Orbit Touch stops" in the setup card.
- New: **Notifications** step in the setup card. Android 13 and newer asks once, so the warning can appear.

- Changed: expanding the preview card with ▾ keeps the screen on for at least 8 seconds, so
  there's time to read the whole message. Collapsing it goes back to your normal screen-on time.
- Fixed: messages with line breaks stay on one line in the small card, and the expanded card no
  longer shows the app name twice.
- Fixed: the ▾ arrow only reacts to taps on the arrow itself, and touching a card that's already
  sliding away no longer brings it back.

- Changed: the Glimpse preview card now looks like Samsung's pop-up notification: a compact pill
  at the top with a round app icon, the sender in bold and the message on one line. It's about
  three quarters of the screen wide and centred, and narrower for short messages.
  - Tap the ▾ arrow to expand it and read the whole message, with the app name and time.
  - Tap anywhere else to open the notification, or swipe it sideways or up to dismiss it, as before.

- Fixed: replacing or swapping app shortcuts in the menu editor now updates the app icon right away
  instead of keeping the previous app's icon, and icons no longer flash a Home icon while loading.
- Fixed: Glimpse no longer switches off the screen during a phone call, no longer wakes for silent
  updates to notifications that were already there before a restart, and skips hidden system
  services when "All apps" is turned on.
- Fixed: unlocking the phone right as a notification arrives (or while pocket mode is checking the
  sensor) can no longer pop up the preview card over an unlocked app, and a new notification
  arriving right after dismissing the card no longer makes the new card disappear.
- Fixed: lock-screen taps work right away when Glimpse wakes the screen, and swiping the preview
  card sideways glides smoothly all the way off the screen edge.
- Fixed: the Quick Settings tile now shows "Off in app" when both the orb and volume bar are turned
  off inside the app (and tapping it turns the orb back on).
- Fixed: small display fixes in settings (volume-bar-only header text, Device submenu preview now
  lists all 11 controls in an even grid, and the Glimpse switch reflects when notification access is
  off).

- New: **Preview card** in Glimpse. When a notification lights up the screen, a card at the top
  of the lock screen shows the app, the title and the message. Tap it to open the notification
  (the phone asks you to unlock first), or swipe it sideways or up to dismiss it. It disappears
  when the screen goes off, when you unlock, or when the notification is cleared elsewhere.
  - "Hide message text" shows only which app it's from.
- New: **Pocket mode** in Glimpse (on at first). The proximity sensor is checked first, so the
  screen stays dark in a pocket, a bag or face down. The sensor is only switched on for a moment
  when a notification arrives.
- The card also appears when the phone is locked and the screen is already on (for example, when
  another app lit it for the same notification).
- New README with screenshots.

- Fixed: switching "All apps" off in Glimpse's app list now unticks every app, instead of leaving
  them all ticked. Unticking a single app still keeps all the others ticked.

- Fixed: in Glimpse's app list, ticking every app again now switches "All apps" back on by itself.

- Faster: unticking an app in Glimpse's list no longer stutters. App icons now load in the
  background and are remembered, which also makes the app lists in the menu editor smoother.
- Changed: when more than 8 apps are chosen, Glimpse's Apps card shows the number and a row of
  icons instead of one long list. Use "Choose apps" to change them.

- Changed: with "All apps" on, Glimpse's app list now shows every app ticked. Untick any app and
  "All apps" switches off by itself, with all the other apps still ticked.

- Changed: Glimpse's screen-on time is now 0–10 seconds (5 at first). 0 means Orbit Touch doesn't
  switch the screen off itself and the phone's own screen timeout decides.
- New: "All apps" switch at the top of Glimpse's app list. Every app, including ones installed later,
  can then wake the screen.
- Changed: the "Floating Orb" and "Volume Bar" switches in the app now only affect their own
  button again. The Quick Settings tile still hides and shows both together. While the tile has
  hidden them, turning either switch on in the app brings things back.

- New: **Glimpse** tab. When a notification arrives while the screen is off, the lock screen
  lights up so you can see it without touching the phone, then switches off again by itself.
  - Choose which apps may wake the screen (none are chosen at first).
  - Choose how long the screen stays on (5–30 seconds). Unlocking keeps it on as normal.
  - Quiet hours (for example 22:00–07:00) and an option to follow Do Not Disturb.
  - Silent notifications, ongoing ones (music, downloads) and quiet updates never wake the screen.
  - Needs "Notification access" turned on once for "Orbit Touch Glimpse". It only looks at which
    app a notification comes from; messages are never read or saved.

- Changed: turning the orb off from the Quick Settings tile (or the "Show orb" switch) now hides
  the floating volume buttons too. Turning the orb back on brings both back.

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
