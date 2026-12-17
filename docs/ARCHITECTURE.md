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
| `core:platform` | KMP | Platform implementations of domain ports: `AlarmScheduler`, `ReminderHealthProvider`, `ReminderNotifier`, `NotificationPermissionRequester`, `ExternalActions`, `ScreenSecurity` (key storage lives in `core:data`) | `domain`, `model` |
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

- **SQLDelight 2** with one database `LittleBloomDatabase` (package `core.data.db`, dialect
  `sqlite-3-38` for `INSERT … ON CONFLICT DO UPDATE`), opened through `DatabaseFactory`.
- **Encryption at rest** (ADR-0003):
  - Android: SQLCipher (`net.zetetic:sqlcipher-android`) via `AndroidSqliteDriver` +
    `SupportOpenHelperFactory`, keyed with a random 256-bit raw key (`x'…'` form, no passphrase KDF).
  - iOS: `NativeSqliteDriver` / SQLiter `encryptionConfig` with the Keychain raw key. The host
    links the official SQLCipher Swift package; SQLDelight `linkSqlite = false` prevents system
    SQLite linkage. The database directory (`Application Support/littlebloom/databases`) also
    uses `NSFileProtectionCompleteUntilFirstUserAuthentication` and is excluded from backup.
    Legacy plaintext databases are exported with `sqlcipher_export`, preserving `user_version`,
    verified (integrity and every table count), then atomically replaced before schema migrations
    run. Interrupted exports retry from the original; interrupted cleanup verifies the encrypted
    database before erasing the retained plaintext inode. See ADR-0003 for durability/erasure limits.
- **`MasterKeyStore`** holds 256-bit secrets per alias (`database`, `attachments`, `recovery`),
  generated once: Android wraps them with a non-exportable Android Keystore AES-256-GCM key and
  stores `iv || ciphertext` in the private SharedPreferences file `littlebloom_keys`; iOS keeps
  them as Keychain generic-password items (`kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly`).
  A stored key that can't be unwrapped is an error, never silently replaced.
- Migrations: `.sqm` files in `core/data/src/commonMain/sqldelight/migrations/` (`<from>.sqm`
  migrates schema `<from>` to `<from>+1`), schema snapshots in
  `core/data/src/commonMain/sqldelight/databases/<version>.db` (committed),
  `verifyMigrations = true` (`./gradlew :core:data:verifySqlDelightMigration`). The current
  schema is version 3; regenerate the snapshot with `generateCommonMainLittleBloomDatabaseSchema`
  and add a `MigrationTest` case that runs the migration on a copy of the previous snapshot.
- New columns are **appended** (`ALTER TABLE … ADD COLUMN`) and declared at the end of the
  `CREATE TABLE` in the `.sq` file, so migrated and freshly created tables have the same column
  order (backup restore inserts whole rows with `INSERT INTO x VALUES ?`).

#### Schema history

| Version | Change |
|---|---|
| 1 | First schema (one baby). |
| 2 | Multiple babies (PRD FR-25, `migrations/1.sqm`): `baby` gets `color`, `archived_at`, `position`; `feeding`, `diaper`, `sleep`, `measurement`, `observation` get `baby_id` (+ `(baby_id, time)` indexes) and every existing row is assigned to the existing baby (the newest live one, like schema 1's "current baby"; rows of a database without any baby keep `''` and are adopted by the first baby saved). `reminder_plan` / `reminder_state` are rebuilt with `baby_id` as primary key (SQLite can't drop the old `CHECK (id = 1)`); the single old row moves to that baby. |
| 3 | App 1.1.0 (`migrations/2.sqm`): `reminder_plan` gets `quiet_start` / `quiet_end` (local times, both NULL when off); `sleep` gets `pause_changes` (instants at which the sleep was paused or resumed, empty for none). |

### Conventions (keep future sync possible)

Every record table has:

| Column | Type | Notes |
|---|---|---|
| `id` | TEXT | UUID v4 (`kotlin.uuid.Uuid`) — never auto-increment |
| `created_at` | INTEGER | epoch millis UTC |
| `updated_at` | INTEGER | epoch millis UTC — set by every write |
| `deleted_at` | INTEGER NULL | soft delete; queries filter `deleted_at IS NULL`; purged after 30 days |

- Instants stored as **epoch millis UTC**; converted to local time only in presentation.
- "Today" = local date in the injected `TimeZoneProvider`.
- Weights in **grams**, lengths in **millimetres**, durations in **seconds** — all integers.
- Repositories: `observe*` flows use `asFlow().mapToList(dispatcher)`, emit immediately and on
  every change, newest first, soft-deleted rows hidden, ranges half-open `[from, to)`
  (sleep: sessions *overlapping* the range). `upsert` of a soft-deleted id revives it.
- **Records belong to a baby** (PRD FR-25). Record queries take an explicit `babyId`; the only
  cross-baby queries are named so (`observeRunningAllBabies`, `selectAllBabies` for backup and
  export). Models carry their `babyId`; `upsert` never changes the baby of an existing row.
  `get(id)` reads by the globally unique id. View models never pick a baby themselves: they scope
  their flows with `ActiveBabyProvider.flatMapActive { babyId -> … }` (the active baby is
  `AppSettings.activeBabyId` if it exists and isn't archived, else the first shown baby) and pass
  the active baby id to writes; edits keep the record's own baby.
- `DataPurger.purgeDeleted()` hard-deletes rows soft-deleted more than 30 days ago (run on app
  start). `DataWiper.wipeAll()` hard-deletes every row, file and setting.

### Entities (MVP)

| Table | Key fields |
|---|---|
| `baby` | name, birth_date (ISO `yyyy-MM-dd`), birth_weight_g, birth_length_mm, color? (`BabyColor` name), archived_at?, position |
| `feeding` | baby_id, started_at, ended_at?, left_sec, right_sec, active_side?, side_started_at?, note |
| `diaper` | baby_id, at, kind (WET/DIRTY/BOTH), note |
| `sleep` | baby_id, started_at, ended_at?, note |
| `measurement` | baby_id, at, weight_g?, length_mm?, head_circ_mm?, note |
| `observation` | baby_id, at, category, description, note (attachments belong to the observation's baby) |
| `attachment` | observation_id, kind (PHOTO/AUDIO/VIDEO), file_name, mime, size_bytes, sha256 (of plaintext) |
| `reminder_plan` | one row per baby (`baby_id` primary key): enabled, interval_min?, interval_anchor (START/END), fixed_times (JSON `["HH:MM"]`), paused_until? |
| `reminder_state` | one row per baby (`baby_id` primary key): last_fired_anchor?, snooze_until?, last_fixed_fired_at? |
| `legal_consent` | document, version (unique together), accepted_at |

Time columns are indexed. Deleting a baby (Settings → Babies) hard-deletes the baby row, all of
its records, attachment rows and files and its reminder rows in one go (`deleteWithRecords`).
Settings that aren't records (theme, onboarding step, crash opt-in, backup reminder, last
backup, app lock, secure screen, active baby id) use `multiplatform-settings`
(SharedPreferences `littlebloom_settings` / `NSUserDefaults`; non-sensitive values only).

### Attachments

- Stored under app-private storage `attachments/<uuid>.bin` (`filesDir`), AES-256-GCM via
  `cryptography-kotlin`, streamed in 64 KiB chunks so large videos never sit in memory:

  ```
  "LBA1" | version u8 | wrapped file key (nonce 12 | AES-GCM(master key, file key) 32+16)
         | nonce prefix (8) | chunks
  chunk_i = AES-GCM(file key, nonce = prefix || i u32, aad = header || i u32 || last u8)
  ```

  Each file has a random file key wrapped by the `attachments` master key. Binding the chunk
  index and a "last chunk" flag into the AAD detects reordering, truncation and appended data.
- The temporary source file is deleted after encryption. Decrypted copies go to
  `cache/attachments-plain/` only for viewing/sharing; `clearCache()` (app start) wipes them
  and `cache/export/`. `cache/import/` (unencrypted camera output, recordings and picked files not
  yet consumed) is emptied synchronously in `AppStartup.run()` before any UI can create a new
  one. `DataWiper.wipeAll()` wipes all three.
- Deleting a symptom from the list soft-deletes it and its attachments at once but keeps the
  encrypted files for the undo window (`deleteWithUndo` / `undoDelete`); `finishDelete` removes
  them when the window ends, and `DataPurger.purgeDeleted()` removes any left after a restart.

### Backup format (`.lbbackup`)

```
magic "LBBK" | format_version u16 | kdf u8 | iterations u32 | salt_len u8 | salt (16)
| nonce_prefix (8) | chunk_size u32 (65536) | key_check (16)
└── chunked AES-256-GCM stream (same construction as attachments, AAD = whole header):
      container = entry* 0x00
      entry     = 0x01 | name_len u16 | name | (len u32 | bytes)* | u32 0
      entries   : manifest.json  (format/data/schema version, app version, created_at, counts)
                  data.json      (kotlinx-serialization, versioned DTOs — not raw DB rows)
                  attachments/<uuid>.bin  (plaintext media, so encrypted only by the backup key)
```

- kdf 1 = PBKDF2-HMAC-SHA256, **600 000 iterations**, random 16-byte salt → 256-bit key.
  `key_check = SHA-256("LBBK-key-check" || key)[0..16)` separates *wrong password* from
  *corrupt file*. kdf 0 = raw device key (recovery snapshot only).
- Contents: baby, feedings, diapers, sleep, measurements, observations + attachments, reminder
  plan. Not included (device-specific): reminder firing state, legal consents, app settings
  (crash-report consent and app lock must be re-enabled on the new device).
- Memory: everything is streamed in 64 KiB chunks except `data.json` (all records without
  media), which is built/parsed in memory and capped at 64 MiB on restore; manifest ≤ 64 KiB.
- **Restore** (`BackupService.restore`):
  1. *Validate + stage:* header (magic, version → `UNSUPPORTED_VERSION` if newer), key check
     (`WRONG_PASSWORD`), every chunk authenticated, manifest/data versions and counts, DTO
     values, attachment size + SHA-256 (`CORRUPT_FILE`). Attachments are re-encrypted with the
     device master key into new `attachments/<new-uuid>.bin` files — nothing else changes yet.
  2. *Recovery snapshot:* the current data is written as a `.lbbackup` keyed with the
     `recovery` master key to `files/recovery/last-restore.lbsnap` (kept 7 days,
     `RestoreRecovery.undoLastRestore()`).
  3. *Swap:* all record rows are replaced in **one transaction**. Other writers (e.g. a feeding
     started from a reminder notification) don't share the backup lock, so the transaction first
     re-checks: a running feeding/sleep aborts with `TIMER_RUNNING`, any change since the
     snapshot with `DATA_CHANGED`; nothing is replaced and the previous snapshot is kept (the new
     one only replaces it after commit).
  4. Only after commit are the old attachment files (and decrypted caches) deleted. Any failure
     before commit deletes the staged files and leaves current data untouched.


`data.json` is versioned by `dataVersion` (manifest and payload). **Version 2** (multiple babies)
adds `babyId` to every record, `color` / `archivedAt` / `position` to babies and replaces the
single `reminderPlan` with `reminderPlans` (one per baby). Restore migrates older data forward
(`BackupData.migrated()`: a version-1 backup has one baby, which gets every record and the
plan; version-1 records without any baby are rejected as corrupt) and then validates that every
record and plan belongs to a baby in the backup. Backups always contain every baby, archived
ones included. The container (`formatVersion`) is unchanged.

### Export

- `ExportService` writes unencrypted files to `cache/export/`; the export screen deletes the file
  as soon as the save dialog finishes (saved, cancelled or failed), and a shared file when the
  screen closes (the share sheet reports no result). Labels come from a
  `ReportStrings` (EN/DE) supplied by the UI layer through `ReportStringsProvider`.
- **CSV:** one UTF-8 file with BOM and CRLF; a disclaimer line, the period, then each selected
  section as a title row + header row + data rows, separated by a blank line (no zip). Local
  times in the injected `TimeZoneProvider`, ISO dates, durations `h:mm:ss`, values in g / mm;
  cells starting with `= + - @` are prefixed with `'` (formula injection).
- **Babies:** `export(…, babyId)` exports one baby or, with `null`, every baby (archived ones
  included) in display order; every section table is titled with the baby's name
  ("Feeding · Mila") and holds only that baby's rows.
- **PDF:** hand-written PDF 1.4 in common code (A4 landscape, Courier/WinAnsi so column layout
  needs no font metrics): header line "Little Bloom — not a medical device" on every page, then
  one plain table per section. No interpretation. Characters outside Windows-1252 print as `?`.

## 5. Platform layer

Ports live in `core:domain`; implementations in `core:platform` (or in Swift for iOS-only APIs).

| Port | Android | iOS |
|---|---|---|
| `AlarmScheduler` | `AlarmManager.setAlarmClock` → `ReminderAlarmReceiver` | **Swift** `ReminderAlarmScheduler`: AlarmKit (iOS 26+) or `UNUserNotificationCenter` (time-sensitive) — injected from Swift at startup |
| `ReminderNotifier` | NotificationChannel `feeding_reminders` (alarm sound, full-screen intent) | Notification category with actions |
| `ReminderHealthProvider` | notifications, `canScheduleExactAlarms`, `canUseFullScreenIntent`, battery optimisation | notification settings, AlarmKit authorization |
| `SecureKeyStore` | Android Keystore | Keychain |
| `MediaCapture` | Activity Result contracts (camera, `MediaRecorder`) | `UIImagePickerController` / AVFoundation |
| `FileGateway` | Storage Access Framework | `UIDocumentPickerViewController` |
| `CrashReporter` | `foss`: no-op · `play`: Crashlytics | Crashlytics + CrashKiOS |

The Home Screen widget and the running-timer notification / Live Activity are fed by the shared
`DayWidget` and timer use cases. Android renders the widget with Jetpack Glance in
`androidApp` (`DayWidgetProvider`), which takes its artwork and colours from `core:designsystem`;
iOS uses SwiftUI and reads an encrypted snapshot in the widget extension (ADR-0009).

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
- **Acceptance:** `LegalConsentRepository` stores accepted `{doc, version, acceptedAt}` in the database (`legal_consent`).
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
