# MindfulWork

Kotlin + Jetpack Compose home launcher (`com.app.mindfulwork`). Rebuilt from scratch to match the Home, Settings, and Usage Insights screens, using the **Vercel Geist** palette and **Geist Sans** / **Newsreader** (quote) type.

## Screens

- **Home (MENU)** — daily quote, chosen app list, clock with a screen-time ring, and the top-app line plus calm-day streak turned up the right edge above the quick apps. Long-press a Home app to set a limit, hide it, or view its usage. Long-press empty space for Settings. **All apps** opens the full drawer.
- **Settings** — quick setup, edit which apps appear on Home, hide icons, monochrome, light/dark/system (Geist, crossfaded), daily limit, batch notifications, reset.
- **Usage Insights** — screen time, hourly chart, top distractions with per-app limits, focus score with a ring.
- **Breathing pause** — if you open an app from MindfulWork and today’s time is already at that app’s limit, a short breathing screen asks you to open it anyway or go back.
- **Quick setup** — three short steps on a fresh install. Existing installs see a dismissible hint once; Settings keeps the entry.

## Set as default launcher

After install: Home button → **MindfulWork**. Grant **Usage access** on the Insights screen for live stats. Grant **Notification access** if you enable batching (snoozes alerts for 2 hours).

## Theme

Geist tokens (light / dark):

| Token | Light | Dark |
| --- | --- | --- |
| background-100 | `#FFFFFF` | `#0A0A0A` |
| gray-1000 (text) | `#171717` | `#EDEDED` |
| gray-900 | `#4D4D4D` | `#A1A1A1` |
| gray-400 (border) | `#EAEAEA` | `#2E2E2E` |
| font | Geist Sans | Geist Sans |

## Build

Uses the same Gradle toolchain as the Inflow app (Gradle 9.6.1, AGP 9.3.1, daemon JDK 21):

```bat
gradlew.bat :app:assembleDebug
```

Debug APK: `app\build\outputs\apk\debug\app-debug.apk`

Play AAB + keystore (same `omniclip-upload.jks` as InFlow): see [docs/play-publishing.md](docs/play-publishing.md).
