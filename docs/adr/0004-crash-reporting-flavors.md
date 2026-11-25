# ADR-0004: Crashlytics only in `play` flavor and iOS, opt-in

- Status: Accepted
- Date: 2026-11-25

## Context

Crash visibility is valuable, but F-Droid forbids proprietary SDKs and the app promises no data collection.

## Decision

Android flavors `foss` (no Firebase, no `INTERNET` permission) and `play` (Crashlytics). iOS ships Crashlytics + CrashKiOS. All behind a `CrashReporter` port. Collection disabled by default and enabled only after explicit opt-in; no Analytics, no custom keys, logs or breadcrumbs. Firebase config files are git-ignored and injected by CI.

## Consequences

+ F-Droid-compatible build; GDPR-friendly consent model.
− Two Android variants to build and test (CI builds both).
− Few users will opt in → limited crash data.
