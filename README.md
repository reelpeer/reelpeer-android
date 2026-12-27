# Reelpeer for Android & Android TV

Native Kotlin + Jetpack Compose + Media3 (ExoPlayer) client for self-hosted [Reelpeer](https://github.com/reelpeer/reelpeer) servers (`v1.0.0+`).

**Website & Docs:** [reelpeer.github.io/android.html](https://reelpeer.github.io/android.html) &middot; **Downloads:** [GitHub Releases](https://github.com/reelpeer/reelpeer-android/releases/latest)

Because Android plays MKV, H.264, HEVC, multi-channel audio, and embedded subtitles directly on-device via Media3 + Jellyfin's FFmpeg audio decoder, this client streams raw video straight from your Reelpeer server (`/stream/...`) with **zero server-side FFmpeg transcoding required** — ideal for low-power ARM servers running the `:lite` server image.

**Reelpeer Android includes no hardcoded servers or torrent sources.** On first launch, enter the URL of your own self-hosted Reelpeer server.

## Screenshots

| Android TV / Landscape (Left Rail & Spotlight) |
|---|
| ![Android TV Home](docs/screenshots/tv-home.png) |

| Phone Home | Profiles, Avatars & PIN |
|---|---|
| ![Phone Home](docs/screenshots/phone-home.png) | ![Profiles & Avatars](docs/screenshots/phone-profiles.png) |

```mermaid
flowchart TB
    subgraph Device["Android Phone, Tablet & Android TV"]
        direction LR
        UI["Jetpack Compose UI (Phone Bar / TV Rail · Spotlight · Avatars · PIN)"]
        Player["Media3 ExoPlayer (OkHttp · Jellyfin FFmpeg Audio)"]
        Ext["External Player (VLC / MX fallback)"]
    end

    subgraph Server["Self-Hosted Reelpeer Server (:8772)"]
        direction LR
        API["REST API (Profiles · Catalogue · Search · Progress)"]
        Stream["/stream/... (Direct Range proxy · zero server FFmpeg)"]
    end

    subgraph Engine["Torrent Engine (Internal)"]
        Eng["TorrServer RAM (:8090) or rqbit Disk (:3030)"]
    end

    UI <-->|"Cookie auth & JSON"| API
    UI -->|"Auto-pick / Season-pack / Resume"| Player
    UI -.->|"Open externally"| Ext

    API <--> Eng
    Eng --> Stream
    Stream -->|"Raw MKV / HEVC / Multi-Audio / Subs"| Player
    Stream -.->|"Raw stream"| Ext
    Player -->|"Watch progress sync"| API
```

## Features

- **Server connect**: point to any Reelpeer server (LAN IP, Tailscale IP, or HTTPS URL) with saved server history.
- **Profiles, avatars & household**: branded splash screen, "Who's watching?" switcher, all 17 built-in character/gradient avatars editable in Settings, 3×4 D-pad numeric PIN keypad, per-profile playback preferences, and Kids/Teen maturity support.
- **Phone, Tablet & Android TV**: adaptive Material 3 dark UI with a bottom bar on phones, an auto-filled scrollable left rail with hover/focus preview on tablets and TVs, Netflix-style Spotlight banners, D-pad focus rings, and an Android TV Leanback launcher banner.
- **Instant cached browsing & Voice Search**: 5-minute in-memory catalog & metadata caching with zero-flash tab switching, preserved scroll positions, persistent search results when returning from title pages, native Voice Search microphone button, and Android TV **Play Next** home-screen channel sync with deep links.
- **Native Media3 player**:
  - Hardware H.264/HEVC decoding with on-device FFmpeg audio fallback (AC3, EAC3, DTS, TrueHD)
  - Pre-buffering progress screen with Skip waiting
  - D-pad scrubbable seekbar, auto-resume, and cross-device watch progress sync
  - Instant on-device Audio & Subtitle track switching + external `.srt` / `.vtt` subtitle file picker
  - Nested season-pack file picker overlay (doesn't interrupt playback if dismissed)
  - Next Episode button + 10-second auto-advance countdown (with instant season-pack reuse)
  - Picture-in-Picture (PiP) & Open in External Player (VLC / MX) fallback

## Install

Download the latest APK from [GitHub Releases](https://github.com/reelpeer/reelpeer-android/releases/latest) and install it on your Android phone, tablet, or Android TV:

- **Phone / Tablet:** tap the downloaded APK (allow installing from unknown sources when prompted).
- **Android TV (via ADB):**
  ```bash
  adb connect <tv-ip>:5555
  adb install -r reelpeer-android-v1.1.0.apk
  ```

## Build from Source

Requires JDK 21 and Android SDK (API 35).

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
export ANDROID_HOME=~/Android/Sdk
./gradlew testDebugUnitTest assembleRelease
```

Install onto a running Android emulator or ADB device:

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

When testing against a Reelpeer server running on the same host as the Android emulator, connect to `http://10.0.2.2:8772`.

## License

AGPL-3.0, see [LICENSE](LICENSE).

Key third-party components:
- AndroidX / Jetpack Compose / Media3 (ExoPlayer) — Apache-2.0
- [Jellyfin Media3 FFmpeg Decoder](https://github.com/jellyfin/jellyfin-android) — GPL-3.0 / LGPL
- OkHttp, Coil, Kotlin — Apache-2.0
