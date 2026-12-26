# TODO

Planned work for upcoming releases:

## GitHub Actions CI & Signed APK Releases
- [ ] Add a push/PR CI workflow (`ubuntu-latest`, JDK 21, Gradle cache) running `./gradlew testDebugUnitTest`.
- [ ] Add a tag-triggered (`v*`) Release workflow that builds a release APK (`assembleRelease`), signs it using a proper release keystore stored in GitHub Actions Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASS`, `KEY_ALIAS`, `KEY_PASS`), and attaches `reelpeer-android-<tag>.apk` to the GitHub Release (never upload long-lived workflow artifacts on private repos to stay well within free storage limits).
- [ ] Verify clean upgrade path when moving from debug-signed sideloaded APKs to release-keystore-signed APKs (one-time uninstall/reinstall).

## Features & Polish
- [ ] External `.srt` / `.vtt` subtitle file picker on Android phones/tablets.
- [ ] Android TV voice search / Play Next channel integration.
- [ ] Screenshots for `README.md` before going public.
