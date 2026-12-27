# TODO

All planned `v1.0`–`v1.1` milestones are complete:

## CI & Release Signing
- [x] Add push/PR CI workflow (`ubuntu-latest`, JDK 21, Gradle cache) running `./gradlew testDebugUnitTest assembleDebug`.
- [x] Add tag-triggered (`v*`) Release workflow building `assembleRelease` and attaching `reelpeer-android-<tag>.apk` to GitHub Releases.
- [x] Provision a dedicated release signing keystore in GitHub Actions Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASS`, `KEY_ALIAS`, `KEY_PASS`).

## Features & Polish
- [x] External `.srt` / `.vtt` subtitle file picker in the Media3 player.
- [x] Android TV Voice Search (`RecognizerIntent` + `ACTION_SEARCH`) and home-screen Play Next (`WatchNextPrograms` + `reelpeer://title/...` deep links) integration.
- [x] Phone & Android TV screenshots in `README.md`.
