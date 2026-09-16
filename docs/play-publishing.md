# MindfulWork Play signing and AAB build

Package: `com.app.mindfulwork`. Display name: **MindfulWork**.

Same upload keystore as **InFlow** and **OmniClip**. Do **not** generate a new `.jks`. Do **not** put the password in git. Do **not** copy the keystore into this repo.

---

## Play Console

| | |
|--|--|
| Developer | Rakesh Jadhav, personal, `5161164664754744789` |
| App | `4972421417353415777` (`com.app.mindfulwork`) |
| Dashboard | https://play.google.com/console/u/0/developers/5161164664754744789/app/4972421417353415777/app-dashboard |
| App signing | https://play.google.com/console/u/0/developers/5161164664754744789/app/4972421417353415777/keymanagement |
| Store listing | https://play.google.com/console/u/0/developers/5161164664754744789/app/4972421417353415777/store-listings/default/edit |
| Production | Track is **Active**. Last public update **14 Sep 2023**. |
| Contact | `thisisganesh353@gmail.com` |
| Privacy | https://free-handsome-whippet.glitch.me/ |

---

## Keystore (same as InFlow)

Sign every AAB with the **upload** key (`alias upload`). Google keeps the Play App Signing private key. Users install APKs signed by Play, not by this `.jks`.

| Cert | SHA-1 | Where | Use |
|------|-------|--------|-----|
| **Upload** | `F9:B7:19:01:44:1D:26:7F:FC:87:50:8F:4E:4C:1B:32:AE:B6:E7:78` | `omniclip-upload.jks` (not in repo) | Sign the AAB you upload |
| **Play App Signing** | Play Console → App integrity → App signing key | Google | What devices install |
| Machine **debug** | local `~/.android/debug.keystore` | this PC only | Sideload debug APKs |

### Where the files live

Never commit `*.jks`, `*.pass`, `*.pem`.

**This Windows machine (same files InFlow uses):**

| File | Path |
|------|------|
| Keystore | `C:\Users\rakesh-lp\Downloads\omniclip-upload.jks` |
| Password | `C:\Users\rakesh-lp\Downloads\omniclip-upload.pass` (store + key, same value) |
| Upload cert PEM | `C:\Users\rakesh-lp\Downloads\omniclip-upload-cert.pem` |

**Linux machine:**

| File | Path |
|------|------|
| Keystore | `/home/rakesh/secure/omniclip-upload.jks` |
| Password | `/home/rakesh/secure/omniclip-upload.pass` |

**Google Drive backup** (folder `apk` → `omniclip app sign keys`):

- `omniclip-upload.jks`
- `omniclip-upload.pass`
- `omniclip-upload-cert.pem`
- `README-omniclip-upload.txt`

If Downloads is empty, copy the Drive files there. Gradle reads env vars; it does not look inside this repo.

### Upload key reset (MindfulWork only)

The 2023 MindfulWork upload keystore is gone. Reset was requested **16 Sep 2026** (reason **I lost my upload key**, cert `omniclip-upload-cert.pem`).

Google accepted it. Email fingerprints match this keystore (SHA-1 `F9:B7:…:78`, MD5 `51:06:B1:…:DA`).

**New upload key is valid from 18 Sep 2026, 1:35 PM UTC.** Until then Play will not accept any AAB/APK. Do **not** cancel the request. Do **not** file another reset.

After that timestamp, upload `app-release.aab` signed with this same `omniclip-upload.jks`. If the local AAB is stale, rebuild with the commands below. Next `versionCode` must stay **104** or higher until 104 is on a track, then bump.

---

## Build the signed AAB

`app/build.gradle.kts` uses env vars, same pattern as InFlow:

- `KEYSTORE_PATH`
- `STORE_PASSWORD`
- `KEY_PASSWORD`
- `KEY_ALIAS` (default `upload`)

Bump `versionCode` / `versionName` in `app/build.gradle.kts` if Play already has that code. Last built: **104 / 1.0.4**.

### Windows

```powershell
$env:KEYSTORE_PATH = "C:\Users\rakesh-lp\Downloads\omniclip-upload.jks"
$env:STORE_PASSWORD = (Get-Content "C:\Users\rakesh-lp\Downloads\omniclip-upload.pass" -Raw).Trim()
$env:KEY_PASSWORD = $env:STORE_PASSWORD
$env:KEY_ALIAS = "upload"
.\gradlew.bat :app:signingReport   # release SHA-1 must be F9:B7:...:78
.\gradlew.bat :app:bundleRelease
```

### Linux

```bash
export KEYSTORE_PATH=/home/rakesh/secure/omniclip-upload.jks
export STORE_PASSWORD="$(cat /home/rakesh/secure/omniclip-upload.pass)"
export KEY_PASSWORD="$STORE_PASSWORD"
export KEY_ALIAS=upload
./gradlew :app:signingReport   # release SHA-1 must be F9:B7:...:78
./gradlew :app:bundleRelease
```

AAB (gitignored):

```text
app\build\outputs\bundle\release\app-release.aab
```

Debug APK (not for Play):

```bat
gradlew.bat :app:assembleDebug
```

`app\build\outputs\apk\debug\app-debug.apk`

If `signingReport` **release** SHA-1 is not `F9:B7:...:78`, stop. Wrong file, wrong alias, or env vars not set — Play will reject it.

---

## After the AAB

1. Wait until **18 Sep 2026, 1:35 PM UTC** (new upload key valid).
2. Play Console → Production → **Create new release**.
3. Upload `app-release.aab`. Save as draft. Do not start rollout until screenshots are ready.
4. Listing icon: `designs/play-high-res-icon-512.png` (512×512). Screenshots are a separate pass.

Do not invent `my-upload-key.jks`. Lost key again = another Play reset, then wait.
