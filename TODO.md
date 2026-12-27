# TODO

Planned work for upcoming releases:

## CI & Release Signing
- [x] Add push/PR CI workflow (`ubuntu-latest`, JDK 21, Gradle cache) running `./gradlew testDebugUnitTest assembleDebug`.
- [x] Add tag-triggered (`v*`) Release workflow building `assembleRelease` and attaching `reelpeer-android-<tag>.apk` to GitHub Releases.
- [ ] Provision a dedicated release signing keystore in GitHub Actions Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASS`, `KEY_ALIAS`, `KEY_PASS`) to replace the fallback debug signing config.

## Features & Polish
- [ ] External `.srt` / `.vtt` subtitle file picker on Android phones/tablets.
- [ ] Android TV voice search / Play Next channel integration.
- [ ] Phone & Android TV screenshots in `README.md`.
