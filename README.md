# MindfulWork

Kotlin + Jetpack Compose home launcher (`com.app.mindfulwork`). Rebuilt from scratch to match the Home, Settings, and Usage Insights screens, using the **Vercel Geist** palette and **Geist Sans** / **Newsreader** (quote) type.

## Screens

- **Home (MENU)** — daily quote, chosen app list, clock. Tap **STATS** for insights. Tap the clock or **MENU**, or long-press the screen, for Settings. **All apps** opens the full drawer.
- **Settings** — edit which apps appear on Home, hide icons, monochrome, light/dark/system (Geist), daily limit, batch notifications, reset.
- **Usage Insights** — screen time, hourly chart, top distractions with per-app limits, focus score.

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
