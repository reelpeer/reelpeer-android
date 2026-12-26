# Reelpeer for Android & Android TV

Native Kotlin + Jetpack Compose + Media3 (ExoPlayer) client for [Reelpeer](https://github.com/reelpeer/reelpeer) servers (`v0.5.0+`).

Because Android plays MKV, H.264, HEVC, multi-channel audio, and embedded subtitles directly on-device via Media3, this client streams raw video straight from your Reelpeer server (`/stream/...`) with **zero server-side ffmpeg transcoding required** — ideal for low-power ARM servers.

```mermaid
flowchart TB
    subgraph Device["Android Phone, Tablet & Android TV"]
        direction LR
        UI["Jetpack Compose UI (Phone Bar / TV Rail · Spotlight · PIN)"]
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

- **Server connect**: point to any Reelpeer server (LAN IP, Tailscale IP, or HTTPS URL).
- **Profiles & household**: "Who's watching?" screen with a 3×4 numeric PIN keypad, per-profile playback preferences, and Kids/Teen maturity support.
- **Phone, Tablet & Android TV**: adaptive Material 3 dark UI with a bottom bar on phones, a left navigation rail on tablets/TVs, D-pad focus rings, and an Android TV Leanback launcher entry.
- **Browse, Search & Watchlist**: Home (Continue watching / Up next, Watchlist, curated rows), Movies, TV shows, Anime, and Search.
- **Native Media3 player**:
  - Pre-buffering progress screen with Skip waiting
  - Auto-resume & watch progress sync across all your devices
  - Instant on-device Audio & Subtitle track switching
  - Season-pack file picker overlay (doesn't interrupt playback if dismissed)
  - Next Episode button + 10-second auto-advance countdown (with instant season-pack reuse)
  - Picture-in-Picture (PiP) & Open in External Player (VLC / MX) fallback

## Build

Requires JDK 21 and Android SDK (API 35).

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
export ANDROID_HOME=~/Android/Sdk
./gradlew testDebugUnitTest assembleRelease
```

Install onto a running Android emulator or ADB device (phone or Android TV):

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

When testing against a Reelpeer server running on the same host as the Android emulator, connect to `http://10.0.2.2:8772` (or `http://10.0.2.2:8774` for a dev stack).

## License

AGPL-3.0, see [LICENSE](LICENSE).

Key third-party components:
- AndroidX / Jetpack Compose / Media3 (ExoPlayer) — Apache-2.0
- [Jellyfin Media3 FFmpeg Decoder](https://github.com/jellyfin/jellyfin-android) — GPL-3.0 / LGPL
- OkHttp, Coil, Kotlin — Apache-2.0
