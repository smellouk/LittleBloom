# ADR-0009: Home Screen widget data and actions

- Status: Accepted
- Date: 2026-12-17

## Context

Parents want to see today's counts and start a feeding or sleep without opening the app (PRD FR-22).
On iOS a widget runs in its own process and can't open the SQLCipher database, so the app has to hand
it data. Health data must stay encrypted at rest, with keys only in the Keystore or Keychain.

## Decision

- The widget shows the active baby's day in words (feeds, diapers, sleep, last feed) and starts a left
  feed, right feed or sleep. While a timer exists it looks like a music player: artwork, time, and
  buttons for the side, pause / resume and stop, which ends and saves. It has no progress bar, because
  a feed has no expected length.
  The actions go through the same use cases as the app. The app does not come to the foreground.
- A button carries the timer's id, so a tap on an outdated widget never changes a newer timer.
- The artwork and colours come from the baby's theme (`WidgetCover`), checked for text contrast in tests.
- **Android:** Jetpack Glance (Apache-2.0), so the widget is written in Compose like the rest of the
  app. It is rendered by the app process from the database. Glance stores widget ids and layout
  structure, not records. The launcher holds the rendered text, as it does for a notification. The
  ticking clock is a `Chronometer` in an `AndroidRemoteViews`, because Glance has none.
- **iOS:** SwiftUI, because Compose can't run in a widget extension. The app writes one snapshot
  (counts, date, last feed, timer, artwork names, and the baby's name only with several babies) to the App Group container. It is encrypted with AES-256-GCM (CryptoKit) under a
  random key used for nothing else. The key is in the Keychain, shared through the App Group access
  group and `AfterFirstUnlockThisDeviceOnly`. The file is excluded from backups and removed when there
  is nothing to show. The widget extension can only read. The database key is never shared.
- Widget buttons on iOS are `LiveActivityIntent`s, which the system runs in the app's process.

## Consequences

+ Starting a timer takes one tap, and the widget can't break the rules for running timers.
+ The shared container holds no readable health data.
− Glance brings in WorkManager with `WAKE_LOCK` and `FOREGROUND_SERVICE`. The network permission it
  also asks for is removed from `foss`.
− Today's counts are visible to anyone who can see the Home Screen. Adding the widget is the parent's choice.
− A snapshot from an earlier day shows no counts until the app runs again.
