# Home launcher features

MindfulWork should behave as a real Home app, not a regular activity. Recents / Overview, the lock screen, and Quick Settings stay **system-themed** — a third-party launcher cannot restyle those.

## Already in the app

- Registers as Home (`HOME` + `DEFAULT`) and as a normal app icon
- Asks to become default Home on first open, then again after a random delay
- Home stays edge-to-edge; Back on Home does nothing; the Home task is hidden from Recents
- Chosen Home apps, All Apps, Settings, Usage Insights
- Theme / hide icons / monochrome
- All Apps search

## Basic Home behavior (this round)

- [x] Home button / swipe-home returns here when MindfulWork is the default Home
- [x] Home is not a normal app card in Recents
- [x] System wallpaper shows through Home (scrim so text stays readable)
- [x] Status bar + nav bar match the launcher (light/dark icons, transparent bars)
- [x] Pull down notifications / Quick Settings from the top of Home
- [x] App drawer (All Apps) with search
- [x] Open / add-or-remove Home / App info / Uninstall from a long-press
- [x] Refresh when apps are installed, updated, or removed (and drop missing Home pins)
  - Process-lifetime `LauncherApps.Callback` (including load-complete) plus `PACKAGE_ADDED` / `REMOVED` broadcasts; All Apps retries after install so new apps are not missed; uninstalls are dropped from All Apps and Home pins without restarting
- [x] Work-profile apps when the system exposes them
- [x] Empty Home hint + first-run seed of a few apps
- [x] Rotation / fold: Home still fills the screen

## Recents / “all open apps”

- That screen is **System UI**, not this launcher. Samsung/Google keep their Recents theme.
- A third-party launcher cannot restyle Recents, the lock screen, or Quick Settings.
- We hide the launcher card in Recents. We do **not** try to skin Overview.

## Advanced / later (not required to “be a launcher”)

- Widgets, folders, dock, extra Home pages, icon packs, grid size
- Gestures beyond swipe-down for the shade (e.g. swipe up = All Apps)
- Notification dots / badges, app shortcuts, suggestions
- Live wallpaper picker, blur, clock/weather “at a glance”
- Hidden apps, private space, backup of Home layout
- Assist / search sheet, tablet taskbar, split-screen from Home
- Kiosk / lock-task (different product)
- Theming Recents (not possible as a third-party Home)
