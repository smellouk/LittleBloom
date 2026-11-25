# Releasing

## Versioning

- Semantic versioning `MAJOR.MINOR.PATCH`, git tag `vX.Y.Z`.
- Android `versionCode = MAJOR * 10000 + MINOR * 100 + PATCH`.
- iOS `CFBundleShortVersionString` = version, `CFBundleVersion` = same integer as `versionCode`.
- Single source of truth: `gradle.properties` (`littlebloom.version`), read by Gradle and by an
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

## iOS

- Apple Developer Program required (99 €/year). TestFlight → App Store.
- `GoogleService-Info.plist` injected by CI; Crashlytics dSYM upload in a build phase.
- App Privacy "nutrition label": Crash Data — not linked to identity, not used for tracking,
  optional.
- AlarmKit usage description and Time Sensitive Notifications capability must be present.

## Release

```bash
git tag v1.0.0 && git push origin v1.0.0   # triggers release.yml
```

`release.yml` builds and signs `playRelease` (AAB) and `fossRelease` (APK), creates a GitHub
Release with the APK and checksums, and uploads the AAB to the Play internal track.
