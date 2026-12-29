# Releasing

## Versioning

- Semantic versioning `MAJOR.MINOR.PATCH`, git tag `vX.Y.Z`.
- Android `versionCode = MAJOR * 10000 + MINOR * 100 + PATCH`.
- iOS `CFBundleShortVersionString` = version, `CFBundleVersion` = same integer as `versionCode`.
- Single source of truth: `gradle.properties` (`littlebloom.versionName` and `littlebloom.versionCode`), read by Gradle and by an
  Xcode build phase.

## Pre-release checklist

- [ ] `./gradlew check` and E2E workflow green on `main`
- [ ] `CHANGELOG.md` updated; in-app `whatsnew/{en,de}.json` entry for user-facing changes;
      store release notes (DE/EN) in `fastlane/metadata/`
- [ ] Legal texts changed? `version` bumped in both languages if material; legal review done
- [ ] Any changed safety/medical copy reviewed by a paediatrician or midwife (record date in PR)
- [ ] `fossRelease` dependency audit: no `com.google.firebase` / `com.google.android.gms`
- [ ] `fossRelease` merged manifest has no `INTERNET` permission
- [ ] Manual reminder matrix ([REMINDERS.md](REMINDERS.md) §6) on real devices
- [ ] Backup from previous release restores in the new release
- [ ] DB migration from previous release tested on a device with real data
- [ ] Night theme + 200 % font + TalkBack/VoiceOver smoke test of Home, Feeding, Emergency

## Android

| Channel | Artifact | Signing |
|---|---|---|
| Google Play | `playRelease` AAB | Play App Signing; upload key in CI secrets |
| GitHub Releases | `fossRelease` APK | Release key in CI secrets |
| F-Droid | Built by F-Droid from the tag (`foss` flavor) | F-Droid key, or reproducible build matching our signature |

- F-Droid metadata lives in `fastlane/metadata/android/{en-US,de-DE}/` (title, descriptions,
  screenshots, changelogs).
- Aim for **reproducible builds** so F-Droid can publish our signed APK: pinned JDK, no build
  timestamps, `vcsInfo` off, deterministic resources.
- Google Play: complete the **Data safety** form (no data collected except optional crash logs;
  health data not collected) and the **Health apps** declaration. Exact-alarm permission
  declaration: core feature is user-configured reminders.

## TestFlight and App Store

- Apple Developer Program required (99 €/year). TestFlight → App Store.
- `GoogleService-Info.plist` injected by CI; Crashlytics dSYM upload in a build phase.
- App Privacy "nutrition label": Crash Data — not linked to identity, not used for tracking,
  optional.
- AlarmKit usage description and Time Sensitive Notifications capability must be present.

## GitHub Android releases

The Android job in the mobile release workflow builds the offline APK. Configure `KEYSTORE_BASE64` and
`KEYSTORE_PASSWORD` as Actions secrets. The release key uses alias `littlebloom-release` and
the same password for the key and keystore. Keep an encrypted backup of the original keystore.

Use **Actions → Mobile release → Run workflow** on `main` to build a signed test artifact.
For a public release, complete the checklist above, set the version in Gradle, add a
`## [X.Y.Z]` section to CHANGELOG.md, and push the matching `vX.Y.Z` tag.
CI opens the signed, minified APK on a clean emulator (`scripts/check-apk-launch.sh`) and publishes
nothing if the Welcome screen does not appear.
CI verifies the APK against the README certificate fingerprint and attaches the APK and
`SHA256SUMS` to the GitHub Release with that version’s changelog.

## AltStore Classic

The tag workflow also packages the arm64 iPhone Release build with the feeding Live Activity extension.
It publishes the IPA, its SHA-256 checksum and the matching AltStore catalogue on the GitHub release.
Pages copies the catalogue from the latest public release to `/LittleBloom/altstore.json`.
AltStore re-signs the package with each tester’s Apple Account.

Test installation with extensions enabled, saving a feeding, the Lock Screen Live Activity,
reminders and an AltStore refresh on a physical iPhone before marking the build device-tested.
