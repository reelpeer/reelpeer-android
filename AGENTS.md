# AGENTS.md

Instructions for coding agents (Antigravity, Gemini CLI, Claude Code, Codex, Cursor, Copilot, and
others) working in `reelpeer/reelpeer-android`. Humans should start with [README.md](README.md).

## What this is

Native Android & Android TV client (AGPL-3.0, package `org.reelpeer.app`) for self-hosted
[Reelpeer](https://github.com/reelpeer/reelpeer) servers (`v0.5.0+` / `v1.0.0+`). Built with
Kotlin, Jetpack Compose (Material 3), OkHttp, Coil, AndroidX Media3 (ExoPlayer 1.5.0), and
Jellyfin's `media3-ffmpeg-decoder:1.5.0+1` for on-device AC3/EAC3/DTS/TrueHD decoding.

Because playback happens directly from `/stream/...` on-device, zero server-side FFmpeg is needed.

**No hardcoded servers, no torrent sites, no personal infrastructure details.** Users enter their
own Reelpeer server URL at launch.

## Layout

| Path | Role |
|---|---|
| `app/src/main/java/org/reelpeer/app/ReelpeerApp.kt` | App singleton holding `AppPrefs`, `ReelpeerApi`, and tuned Coil `ImageLoader` (memory/disk cache) |
| `app/src/main/java/org/reelpeer/app/data/Models.kt` | `kotlinx.serialization` DTOs matching Reelpeer's REST API |
| `app/src/main/java/org/reelpeer/app/data/AppPrefs.kt` | Server URL & persistent cookie store (`SharedPreferences`) |
| `app/src/main/java/org/reelpeer/app/data/ReelpeerApi.kt` | OkHttp client + persistent `rp_user` cookie jar |
| `app/src/main/java/org/reelpeer/app/data/StreamPicker.kt` | Auto-play release scoring (mirrors server preferences) |
| `app/src/main/java/org/reelpeer/app/ui/Theme.kt` | Dark Material 3 theme + `tvFocusRing` (clipped before `.clickable`, uses `hasFocus` with no duplicate `.focusable()`) |
| `app/src/main/java/org/reelpeer/app/ui/Avatars.kt` | 17 preset vector/gradient profile avatars (`ProfileAvatar`) and D-pad-friendly `AvatarPickerDialog` |
| `app/src/main/java/org/reelpeer/app/ui/Components.kt` | Fixed-height `PosterCard` (`minLines = 2, maxLines = 2`), `ContinueWatchingCard`, `SpotlightBanner`, `CompactPill`, `AutoPlayBar`, PIN keypad, Now Streaming & Prefs dialogs |
| `app/src/main/java/org/reelpeer/app/ui/ConnectScreen.kt` | Server URL entry (prefills `10.0.2.2` on emulators only; blank on real phones/TVs) |
| `app/src/main/java/org/reelpeer/app/ui/ProfilesScreen.kt` | "Who's watching?" + 3×4 numeric PIN keypad |
| `app/src/main/java/org/reelpeer/app/ui/HomeBrowseSearch.kt` | Home, Movies, TV, Anime, and Search screens with Netflix-style Spotlight preview |
| `app/src/main/java/org/reelpeer/app/ui/TitleScreen.kt` | Title details, seasons/episodes, unified `AutoPlayBar`, and release list |
| `app/src/main/java/org/reelpeer/app/tv/TvWatchNext.kt` | Android TV home-screen Play Next (`WatchNextPrograms`) sync & `reelpeer://title/...` deep links |
| `app/src/main/java/org/reelpeer/app/player/PlayerActivity.kt` | Media3 ExoPlayer (`OkHttpDataSource` wrapped in `DefaultDataSource`, FFmpeg audio fallback, D-pad scrubbable `TvSeekBar`, native Audio/Subtitle track picker + external `.srt`/`.vtt` file picker, nested season-pack picker, Next Episode 10s countdown, progress sync, PiP, external player fallback) |
| `app/src/main/java/org/reelpeer/app/MainActivity.kt` | Adaptive Phone bottom bar / TV auto-filled scrollable left rail (`BoxWithConstraints`, 180ms hover/focus tab preview) |
| `app/src/test/java/org/reelpeer/app/StreamPickerTest.kt` | JUnit unit tests for stream scoring |
| `app/proguard-rules.pro` | R8 rules (keeps `androidx.media3.decoder.ffmpeg.**` loaded via reflection) |
| `TODO.md` | Roadmap (signed release GitHub Actions workflow, etc.) |

## Commands

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
export ANDROID_HOME=~/Android/Sdk

./gradlew testDebugUnitTest assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

## Conventions & Gotchas

- **Android TV D-pad focus:** keep `tvFocusRing` on all interactive cards, rail items, and player
  controls. Clip to rounded shape *before* `.clickable()`, and never add a duplicate `.focusable()`
  on top of `.clickable()` (causes double-step D-pad stalls).
- **Player remote controls:** keep the player root backdrop touch-only (`detectTapGestures`), keep
  `PlayerView` non-focusable, and handle D-pad wake/seek/`Back` in `dispatchKeyEvent` so TV remotes
  can always reach buttons and `TvSeekBar`.
- **Media3 + Jellyfin FFmpeg version lock:** keep `media3` (`1.5.0`) aligned with an existing
  Maven Central `org.jellyfin.media3:media3-ffmpeg-decoder:<ver>+<build>` artifact (`1.5.0+1`), and
  preserve `-keep class androidx.media3.decoder.ffmpeg.** { *; }` in `app/proguard-rules.pro`.
- **Stable card heights:** keep `PosterCard` titles locked to `minLines = 2, maxLines = 2` so rows
  never jump vertically on focus.
- **Manifest settings:** keep `allowBackup="false"` and `usesCleartextTraffic="true"` (required for
  LAN / Tailscale HTTP Reelpeer servers).
- **Emulator HEVC note:** x86_64 Android emulators lack 10-bit `Main 10` HEVC hardware decoding
  (`NO_EXCEEDS_CAPABILITIES`), whereas real 4K Android TVs decode it natively. Keep
  `setEnableDecoderFallback(true)` enabled.
- Never store, commit, or log secrets, personal IPs, hostnames, or torrent site names.
