# Architecture

Little Bloom is a small, offline-only Kotlin Multiplatform app. The architecture optimises for
**maintainability and testability by a single maintainer** — not for team scale. Layers are
enforced by Gradle module boundaries so mistakes fail the build instead of code review.

## 1. Overview

```
┌──────────────────────────────────────────────────────────────┐
│ androidApp (Android)            iosApp (Xcode / Swift)       │  ← app shells, platform glue,
│  foss / play flavors             Firebase, AlarmKit bridge   │    crash reporting impls
└───────────────┬──────────────────────────────┬───────────────┘
                │                              │ (Shared.framework)
┌───────────────▼──────────────────────────────▼───────────────┐
│ shared   — navigation, DI graph, feature screens + ViewModels │  ← presentation
└───────┬───────────────┬──────────────────────┬───────────────┘
        │               │                      │
┌───────▼──────┐ ┌──────▼───────┐      ┌───────▼────────┐
│ core:design- │ │ core:domain  │◄─────┤ core:data      │  ← SQLDelight, repositories,
│ system       │ │ use cases,   │      │ backup, crypto │    backup/export
│ theme, UI    │ │ ports, rules │◄──┐  └────────────────┘
└──────────────┘ └──────┬───────┘   │  ┌────────────────┐
                        │           └──┤ core:platform  │  ← alarms, notifications,
                 ┌──────▼───────┐      │ expect/actual  │    keystore, media, files
                 │ core:model   │      └────────────────┘
                 └──────────────┘
```

## 2. Modules

| Module | Type | Responsibility | May depend on |
|---|---|---|---|
| `core:model` | KMP | Pure entities and value types (`Feeding`, `Diaper`, `Grams`, `BreastSide`…) | kotlinx-datetime only |
| `core:domain` | KMP | Use cases, business rules (`ReminderPlanner`, summaries), **ports** (repository & platform interfaces) | `model` |
| `core:data` | KMP | SQLDelight schema + repository implementations, backup/restore, export, encryption | `domain`, `model` |
| `core:platform` | KMP | `expect`/`actual` + interface impls: `AlarmScheduler`, `PermissionStatusProvider`, `SecureKeyStore`, `MediaCapture`, `FileGateway` | `domain`, `model` |
| `core:designsystem` | KMP + Compose | `LittleBloomTheme`, tokens, reusable components. **No business logic.** | — |
| `core:testing` | KMP | Fakes, `TestClock`, fixtures/builders shared by all tests | `domain`, `model` |
| `shared` | KMP + Compose | Feature screens, ViewModels, navigation, Koin graph, `App()` entry; exports iOS framework `Shared` | all `core:*` |
| `androidApp` | Android app | `MainActivity`, manifest, broadcast receivers, flavors `foss` / `play`, `CrashReporter` impls | `shared` |
| `iosApp` | Xcode | SwiftUI host, Firebase (SPM), AlarmKit implementation of `AlarmScheduler` (Swift) | `Shared.framework` |
| `build-logic` | Gradle | Convention plugins (`littlebloom.kmp.library`, `littlebloom.compose`, …) | — |

**Hard rules** (enforced with Konsist architecture tests in `shared/src/androidHostTest`):

- ViewModels depend only on `core:domain` types — never on `core:data` or `core:platform` classes.
- `core:data` and `core:platform` are referenced from `shared` **only** in the `di` package.
- `core:designsystem` knows nothing about the domain.
- No `Clock.System`, `TimeZone.currentSystemDefault()`, `Dispatchers.*` or `Random` outside DI
  modules — inject `Clock`, `TimeZoneProvider`, `DispatcherProvider`.

### Packages

Root package: `io.github.smellouk.littlebloom`

```
core.model / core.domain.{feeding,diaper,sleep,symptom,growth,reminder,backup}
core.data.{db,repository,backup,export,crypto}
core.platform.{alarm,notification,permission,keystore,media,file}
core.designsystem.{theme,component,icon}
feature.{onboarding,home,feeding,diaper,sleep,symptoms,growth,settings,backup,emergency}
navigation, di
```

## 3. Presentation pattern (UDF)

Each feature package contains:

| File | Role |
|---|---|
| `XxxUiState` | Immutable data class; everything the screen renders |
| `XxxAction` | Sealed interface of user intents |
| `XxxViewModel` | `androidx.lifecycle.ViewModel` (KMP). Exposes `StateFlow<XxxUiState>`, `fun onAction(XxxAction)`, optional one-shot `Flow<XxxEvent>` |
| `XxxScreen` | **Stateless** composable `(state, onAction)` — screenshot- and UI-tested directly |
| `XxxRoute` | Thin composable that obtains the ViewModel (Koin), collects state, forwards to `XxxScreen` |

- State is derived from repository `Flow`s with `combine` + `stateIn(WhileSubscribed(5s))`.
- Timers (feeding, sleep) render elapsed time from a stored `startedAt` and a ticking
  `Clock`-driven flow — never from an in-memory counter — so they survive process death.
- Previews and screenshot tests use `XxxScreen` with fixture states from a `PreviewParameterProvider`.

## 4. Data layer

### Storage

- **SQLDelight 2** with one database `LittleBloomDatabase`.
- **SQLCipher** encryption at rest:
  - Android: `net.zetetic:sqlcipher-android` via `AndroidSqliteDriver` + `SupportOpenHelperFactory`.
  - iOS: SQLDelight `NativeSqliteDriver` (SQLiter) with `encryptionConfig`, linked against SQLCipher
    instead of system `libsqlite3`. *Validated by a spike in Phase 0 — highest technical risk.*
- DB key: 256-bit random, generated on first launch, wrapped by Android Keystore / stored in iOS
  Keychain (`kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly`).
- Migrations: `.sqm` files, schema snapshots committed, `verifyMigrations = true`.

### Conventions (keep future sync possible)

Every record table has:

| Column | Type | Notes |
|---|---|---|
| `id` | TEXT | UUID v4 (`kotlin.uuid.Uuid`) — never auto-increment |
| `created_at` | INTEGER | epoch millis UTC |
| `updated_at` | INTEGER | epoch millis UTC |
| `deleted_at` | INTEGER NULL | soft delete; queries filter `deleted_at IS NULL`; purged after 30 days |

- Instants stored as **epoch millis UTC**; converted to local time only in presentation.
- "Today" = local date in the injected `TimeZoneProvider`.
- Weights in **grams**, lengths in **millimetres**, durations in **seconds** — all integers.

### Entities (MVP)

| Table | Key fields |
|---|---|
| `baby` | name, birth_date, birth_weight_g, birth_length_mm |
| `feeding` | started_at, ended_at?, left_sec, right_sec, active_side?, side_started_at?, note |
| `diaper` | at, kind (WET/DIRTY/BOTH), note |
| `sleep` | started_at, ended_at? |
| `measurement` | at, weight_g?, length_mm?, head_circ_mm? |
| `observation` | at, category, description, note |
| `attachment` | observation_id, kind (PHOTO/AUDIO/VIDEO), file_name, mime, size_bytes, sha256 |
| `reminder_plan` | enabled, interval_min?, interval_anchor (START/END), fixed_times (JSON), paused_until? |
| `reminder_state` | last_fired_anchor, snooze_until? |

Settings that aren't records (theme, language, crash opt-in, backup reminder) use
`multiplatform-settings` (non-sensitive values only).

### Attachments

- Stored under app-private storage `attachments/<uuid>.bin`, encrypted with AES-256-GCM
  (`cryptography-kotlin`), chunked for large video files.
- Decrypted to a temp cache only for viewing/sharing; cache cleared on app start.

### Backup format (`.lbbackup`)

```
magic "LBBK" | format_version u16 | kdf params (PBKDF2-SHA256, iterations, salt) | nonce
└── AES-256-GCM encrypted ZIP:
      manifest.json  (app version, schema version, created_at, counts)
      data.json      (kotlinx-serialization, versioned DTOs — not raw DB)
      attachments/<uuid>.bin (re-encrypted with backup key)
```

Restore validates manifest + schema version, migrates DTOs forward, and replaces data inside a
single transaction (old attachments deleted only after commit).

## 5. Platform layer

Ports live in `core:domain`; implementations in `core:platform` (or in Swift for iOS-only APIs).

| Port | Android | iOS |
|---|---|---|
| `AlarmScheduler` | `AlarmManager.setAlarmClock` → `ReminderReceiver` | **Swift** `AlarmKitScheduler` (iOS 26+) or `UNUserNotificationCenter` (time-sensitive) — injected from Swift at startup |
| `ReminderNotifier` | NotificationChannel `feeding_reminders` (alarm sound, full-screen intent) | Notification category with actions |
| `PermissionStatusProvider` | notifications, `canScheduleExactAlarms`, `canUseFullScreenIntent`, battery optimisation | notification settings, AlarmKit authorization |
| `SecureKeyStore` | Android Keystore | Keychain |
| `MediaCapture` | Activity Result contracts (camera, `MediaRecorder`) | `UIImagePickerController` / AVFoundation |
| `FileGateway` | Storage Access Framework | `UIDocumentPickerViewController` |
| `CrashReporter` | `foss`: no-op · `play`: Crashlytics | Crashlytics + CrashKiOS |

Swift-only APIs (AlarmKit, Firebase) are implemented in `iosApp` against Kotlin interfaces and
passed into `Shared` via `KoinIos.start(alarmScheduler:, crashReporter:)`.

See [REMINDERS.md](REMINDERS.md) for the reminder engine in detail.

## 6. Cross-cutting

| Concern | Choice |
|---|---|
| DI | Koin (+ `koin-compose-viewmodel`); `verify()` test for the graph |
| Navigation | Compose Multiplatform Navigation, type-safe `@Serializable` routes (see ADR-0008) |
| i18n | Compose resources: `composeResources/values/strings.xml` (EN), `values-de/` (DE) |
| Images | Coil 3 with a custom fetcher that decrypts attachments |
| Date/time | `kotlin.time.Clock`/`Instant`, kotlinx-datetime for local dates |
| Serialization | kotlinx-serialization (backup DTOs, routes) |
| Crypto | `dev.whyoleg.cryptography` (AES-GCM, PBKDF2, SHA-256) |
| Logging | Kermit; release builds log nothing that contains user data |
| Build | Gradle version catalog + convention plugins in `build-logic/` |
| Static analysis | ktlint, detekt, Android Lint, Konsist (architecture rules) |
| Coverage | Kover (report only; no hard gate except `core:domain` ≥ 90 %) |

## 7. Onboarding, legal and What's new

- **Legal texts:** source of truth is `docs/legal/{en,de}/{disclaimer,terms,privacy}.md` with
  `version` front matter. Gradle task `syncLegalTexts` copies them into
  `shared/src/commonMain/composeResources/files/legal/` before resource generation; the app
  renders them with a Markdown renderer (`multiplatform-markdown-renderer`). Never edit the copies.
- **Acceptance:** `LegalConsentRepository` stores accepted `{doc, version, acceptedAt}` in settings.
  `RequiredConsentsUseCase` compares with bundled versions; any outdated consent routes to the
  re-acceptance screen before Home.
- **Onboarding:** `feature.onboarding` with a step state machine (`OnboardingStep`), progress
  persisted after each step so it resumes after process death. The crash-reporting step is shown
  only when `BuildInfo.hasCrashReporting` (false for `foss`).
- **What's new:** `composeResources/files/whatsnew/{en,de}.json` — a list of
  `{version, date, items[]}`. `WhatsNewUseCase` shows the sheet once when
  `currentVersion > lastSeenVersion` *and* there is an entry for a version in that range; never on
  fresh install (onboarding sets `lastSeenVersion`).
- **Open-source licences:** generated by the AboutLibraries Gradle plugin (KMP) at build time,
  plus a manual entry for fonts and icons.
- **About:** version, flavor, source-code link from `BuildInfo` (injected per platform/flavor).

## 8. Build variants

| Target | Variant | Crash reporting | Network permission | Distribution |
|---|---|---|---|---|
| Android | `fossRelease` | none | **none** | F-Droid, GitHub Releases |
| Android | `playRelease` | Crashlytics (opt-in) | `INTERNET` (Crashlytics only) | Google Play |
| iOS | Release | Crashlytics (opt-in) | n/a | App Store |

- Product flavors exist only in `androidApp` (KMP library modules don't support flavors).
  Flavor-specific code lives in `androidApp/src/foss` and `androidApp/src/play`.
- `google-services.json` and `GoogleService-Info.plist` are **git-ignored**; CI writes them from
  secrets. A placeholder file is used for PR builds.
- `foss` must not contain any `com.google.firebase` / `com.google.android.gms` classes — verified
  in CI by inspecting the dependency graph.
