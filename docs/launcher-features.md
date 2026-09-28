# Home launcher features

MindfulWork should behave as a real Home app, not a regular activity. Recents / Overview, the lock screen, and Quick Settings stay **system-themed** — a third-party launcher cannot restyle those.

## Already in the app

- Registers as Home (`HOME` + `DEFAULT`) and as a normal app icon
- Asks to become default Home on first open, then again after a random delay
- Home stays edge-to-edge; Back on Home does nothing; the Home task is hidden from Recents
- Chosen Home apps, All Apps, Settings, Usage Insights
- Theme / hide icons / monochrome
- All Apps search
- All Apps **Recent** section (apps opened recently, from Usage access)
- Home bottom-right icons are three quick apps (Phone, Settings, Camera by default)
- Daily nudge and calm streak sit on the right edge above the quick apps, turned upright like a spine. The nudge has a one-pixel bar of time used against that app’s limit (or the daily limit)
- A small ring above the clock shows today’s screen time against the daily limit
- Breathing pause before opening an app that is already at its per-app limit (launches from MindfulWork only)
- Short first-run setup, or a one-time “quick setup” hint for existing installs, plus Settings → Quick setup
- Focus score counts up inside a thin ring; theme changes crossfade; All apps rises in and the A–Z rail previews the letter under your thumb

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

- The system Recents / Overview screen is **System UI**. Samsung/Google keep their theme. A third-party launcher cannot restyle Recents, the lock screen, or Quick Settings.
- We hide the launcher card in Recents. We do **not** try to skin Overview.
- All apps (the full menu) has its own **Recent** list. That list is not Overview.

## Recent open apps (full menu)

- [x] All apps shows a **Recent** section above the A–Z list when you are not searching
- [x] Order comes from Usage Stats (recent foreground events, then last-used over the past week)
- [x] Usage access is the same permission Usage Insights already uses. If it is off, the section explains why and offers **Grant access**. Denying it does not crash, and the rest of the list still works
- [x] Tap opens the app. Long-press uses the same actions as the rest of All apps (open, Home, pin, app info, uninstall)
- [x] Empty state when nothing has been opened recently

## Home bottom-right icons

- [x] The three Home icons at the bottom right are quick apps, not a fixed Home / Stats / Settings tab bar
- [x] Unset defaults: **Phone**, **Settings** (MindfulWork settings), **Camera**. Phone and Camera open the installed app when one is found, otherwise the system dialer or camera
- [x] Settings → Bottom icons picks any installed app, or Phone, Camera, System Settings, Settings, or Usage Insights
- [x] Choices persist across restarts. A removed app falls back to that slot’s default
- [x] Long-press a filled app icon for the usual app actions
- [x] Settings and Usage Insights keep their Home / Stats / Settings navigation icons, so screen time stays one tap from Settings

## Calm layer (1.0.7)

- [x] All apps list rises and fades in over about 360ms. Remove animations shows the list immediately
- [x] A–Z rail enlarges the letter under the thumb, shows a round preview, and ticks haptics only when the letter changes
- [x] Opening an app from Home, All apps, Recents, or a quick slot checks that app’s limit first. At or over the limit, a breathing screen (4s in / 4s out) appears, then **Open anyway** or **Close**. Back closes. No usage permission means no pause. Apps opened outside MindfulWork are not watched
- [x] Focus score counts up from 0 and the ring fills over about a second. Reduced motion shows the final score
- [x] Light / dark / monochrome crossfade by fading the previous frame out (~350 ms). Reduced motion snaps
- [x] Home shows “1h 10m on Instagram today” for the top real app at 10 minutes or more, rotated on the right edge above the quick apps, with a one-pixel bar. The bar uses that app’s limit, or the daily limit when the app has none. Over the limit the bar is full
- [x] A ring above the clock is today’s screen time as a percent of the daily limit. No usage access, no positive daily limit, or no time recorded hides it
- [x] “3 days calmer” (or “1 day calmer”) shares that right edge when each recent day, including today, stayed under every limit that exists. Needs usage access and at least one limit. Stored locally so it survives restarts
- [x] Fresh installs get a 3-step setup (up to 5 Home apps, one optional limit, theme). Existing installs get a dismissible hint once, and Settings always has Quick setup
- [x] Long-press a Home app for Set limit, Hide (with Undo), and View usage. Long-press on empty Home still opens Settings

## Advanced / later (not required to “be a launcher”)

- Widgets, folders, extra Home pages, icon packs, grid size
- Gestures beyond swipe-down for the shade (e.g. swipe up = All Apps)
- Notification dots / badges, app shortcuts, suggestions
- Live wallpaper picker, blur, clock/weather “at a glance”
- Hidden apps, private space, backup of Home layout
- Assist / search sheet, tablet taskbar, split-screen from Home
- Kiosk / lock-task (different product)
- Theming Recents (not possible as a third-party Home)
