# CLAUDE.md

Guidance for AI assistants working in `reelpeer-android`.

## What this is

Native Android & Android TV client for a self-hosted Reelpeer server (`v0.5.0+`), built with
Kotlin, Jetpack Compose (Material 3), OkHttp, Coil, and AndroidX Media3 (ExoPlayer).

**No hardcoded servers, no torrent sites, no personal infra details.** Users enter their own
Reelpeer server URL at launch.

## Layout

- `app/src/main/java/org/reelpeer/app/ReelpeerApp.kt`: app singleton holding `AppPrefs` + `ReelpeerApi`.
- `app/src/main/java/org/reelpeer/app/data/`: `Models.kt` (kotlinx.serialization), `AppPrefs.kt`,
  `ReelpeerApi.kt` (OkHttp + persistent `rp_user` cookie jar), `StreamPicker.kt` (auto-play scoring).
- `app/src/main/java/org/reelpeer/app/ui/`: `Theme.kt` (`tvFocusRing`), `Components.kt` (cards, PIN keypad,
  Now Streaming & Prefs dialogs), `ConnectScreen.kt`, `ProfilesScreen.kt`, `HomeBrowseSearch.kt`, `TitleScreen.kt`.
- `app/src/main/java/org/reelpeer/app/player/PlayerActivity.kt`: Media3 ExoPlayer with OkHttpDataSource,
  native track picker, season-pack overlay, next-episode countdown, progress sync, and PiP.
- `app/src/main/java/org/reelpeer/app/MainActivity.kt`: adaptive Phone bottom bar / TV NavigationRail shell.

## Commands

```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk ANDROID_HOME=~/Android/Sdk ./gradlew testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Conventions

- Keep Android TV D-pad focusability (`tvFocusRing`) on all interactive cards, rows, and player buttons.
- Keep `allowBackup="false"` and `usesCleartextTraffic="true"` (for LAN/Tailscale HTTP servers).
- Never store or log secrets, personal IPs, or torrent site names.
