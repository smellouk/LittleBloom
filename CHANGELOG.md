# Changelog

All notable changes to this project are documented here.
Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) ·
Versioning: [Semantic Versioning](https://semver.org/).

This is the **developer** changelog. User-facing "What's new" texts shown in the app live in
`shared/src/commonMain/composeResources/files/whatsnew/{en,de}.json` (see `docs/ARCHITECTURE.md`).

## [Unreleased]

### Added
- Android and iOS apps (Kotlin Multiplatform + Compose Multiplatform), fully offline.
- Four-step onboarding: welcome, disclaimer, terms and privacy acceptance, baby profile; legal
  re-acceptance when texts change. Opt-in crash reports (play/iOS only) in Settings → Privacy.
- Home dashboard with one-tap feeding start, today's stats and quick actions.
- Breastfeeding timer (left/right, switch, pause), history with daily totals and intervals,
  manual entries, edit/delete with undo.
- Feeding reminders (interval or fixed times, snooze, pause) with exact alarms on Android and
  AlarmKit / time-sensitive notifications on iOS; full-screen alarm screen; permission health check.
- Diaper log, sleep tracking, growth measurements with charts.
- Laryngomalacia symptom journal with encrypted photo, audio and video attachments.
- Encrypted `.lbbackup` backup/restore with undo, PDF/CSV export.
- Emergency screen reachable from every screen; legal reader, About, open-source licences,
  What's new.
- Light, Dark and Night themes; English and German.
- SQLCipher-encrypted database (Android), encrypted attachments, no cloud backup of health data.
- Tests: domain, data, ViewModel, Robolectric platform tests, Roborazzi screenshots, Konsist
  architecture rules, Maestro end-to-end flows.
- Project documentation: PRD, architecture, ADRs, testing strategy, reminder spec, security model,
  legal texts (disclaimer, terms, privacy notice) in English and German.
