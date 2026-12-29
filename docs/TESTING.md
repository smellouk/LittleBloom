# Testing strategy

Goal: every layer is testable in isolation, the risky parts (reminders, data integrity, backup)
are tested exhaustively, and UI regressions are caught by screenshots — without a slow, flaky
suite.

## 1. The pyramid

| # | Layer | Tool | Location | Runs |
|---|---|---|---|---|
| 1 | Domain unit | `kotlin.test`, assertk, Turbine | `core/domain/src/commonTest` | Every PR (JVM) + iOS sim on `main` |
| 2 | Data / persistence | SQLDelight JDBC in-memory driver | `core/data/src/androidHostTest` | Every PR |
| 3 | ViewModel | `kotlinx-coroutines-test`, Turbine, fakes | `shared/src/commonTest` | Every PR |
| 4 | Compose UI behaviour | `runComposeUiTest` (CMP) | `shared/src/commonTest`, `core/designsystem/src/commonTest` | Every PR |
| 5 | Screenshot | **Roborazzi** (Robolectric) | `*/src/androidHostTest` | Every PR (verify) |
| 6 | Architecture | **Konsist** | `shared/src/androidHostTest/.../ArchitectureTest.kt` | Every PR |
| 7 | Platform integration | Robolectric; AndroidX Test on emulator; XCTest | `core/platform/src/androidHostTest`, `androidApp/src/test` (draws the widget), `androidApp/src/androidTest`, `iosApp/Tests` | Every PR (Robolectric); `main` (emulator) |
| 8 | End-to-end | **Maestro** | `e2e/maestro/` | `main` + nightly + before release |
| 9 | Manual | Real devices | [RELEASING.md](RELEASING.md) checklist | Before release |

## 2. Rules

- **Fakes over mocks.** Every port in `core:domain` has a fake in `core:testing`
  (`FakeFeedingRepository`, `FakeAlarmScheduler`, `TestClock`, …). Use Mokkery only when a fake
  would be silly.
- **No real time.** Inject `TestClock` / `TestTimeZoneProvider`; use
  `StandardTestDispatcher` via `DispatcherProvider`. Tests never `delay` on real time.
- **Test names** are camelCase-with-underscores (K/N-safe):
  `nextReminder_pauseActive_clampsIntervalToPauseEnd`.
- **Builders** for fixtures: `aFeeding(startedAt = …)` in `core:testing`.
- A bug fix starts with a failing test.

### Content tests (unit, every PR)

- Every legal doc exists in EN and DE with **identical `version`** and valid front matter.
- `whatsnew/en.json` and `de.json` have the same versions and item counts; the current app version
  has an entry if `CHANGELOG.md` lists user-facing changes for it.
- `RequiredConsentsUseCase`: new install, accepted current, outdated version → re-accept.

## 3. What to test per change

| You changed… | Required tests |
|---|---|
| Domain rule / use case | Unit tests covering edge cases (layer 1) |
| SQL query / schema | Repository test (layer 2) + migration file + `verifySqlDelightMigration` |
| ViewModel | State transitions per `Action` (layer 3) |
| A screen / component | Update fixtures; record screenshots (layer 5); behaviour test for non-trivial interaction (layer 4) |
| Platform code | Robolectric or XCTest where possible; otherwise add to manual checklist |
| User flow | Maestro flow if it's a critical path (see §6) |

## 4. Screenshot testing (Roborazzi)

- Screenshot **stateless** `XxxScreen` composables and design-system components with fixture
  states — never ViewModels or real data.
- Matrix for every screen: themes **Light / Dark / Night** × locales **EN / DE**.
  Key screens (Home, Feeding timer, Emergency, Alarm) additionally at **font scale 2.0**.
- Device: a single Robolectric qualifier (`w411dp-h891dp-xxhdpi`, SDK 35, native graphics) to
  keep goldens stable.
- Goldens committed under `<module>/src/androidHostTest/screenshots/`, named
  `<name>_<light|dark|night>_<en|de>[_fs2.0].png`. Each image is cropped to the composable.

### Setup

Roborazzi + Robolectric run on the KMP Android **host tests** (`androidHostTest`) of the module
that owns the UI — no separate screenshot module. A module opts in with the convention plugin:

```kotlin
plugins {
    id("littlebloom.kmp.compose")
    id("littlebloom.screenshot")   // build-logic/src/main/kotlin/littlebloom.screenshot.gradle.kts
}
```

The plugin applies Roborazzi, adds Robolectric/Roborazzi/JUnit to `androidHostTest`, points
Roborazzi at `src/androidHostTest/screenshots`, keeps the test JVM small (1.5 GB), makes
`check` verify the goldens, and compiles the shared helpers from
`core/designsystem/src/screenshotTestFixtures/` into the module's host tests:

- `LbScreenshotTest` — base class (Robolectric runner, native graphics, the device qualifier).
- `captureThemed(name, themes, locales, fontScales, padding) { … }` — renders the content in
  `LittleBloomTheme` (reduced motion on) for every theme × locale × font scale and records one PNG
  per combination. Defaults: all three themes, EN + DE, font scales 1.0 and 2.0. At 2.0 the default
  device is 360 × 640 dp so every state is checked on the small-phone layout. The locale is applied to
  Android resources, Compose resources and `Locale.getDefault()`.

### Adding a test (features)

```kotlin
// shared/src/androidHostTest/kotlin/.../feeding/FeedingScreenScreenshotTest.kt
class FeedingScreenScreenshotTest : LbScreenshotTest() {
    @Test
    fun running() = captureThemed("feeding/running", fontScales = listOf(1f, 2f)) {
        FeedingScreen(state = FeedingFixtures.running, onAction = {})
    }
}
```

Pass fixture state only; strings come from the feature's own resources, so the EN/DE images show
the real translations. Use `locales = listOf(LbScreenshotLocale.EN)` only for content without text.
Full-screen composables (`Scaffold`) fill the 411 × 891 dp window; wrap them in a fixed-height
`Box` if you need a shorter image.

### Commands

```bash
./gradlew recordRoborazziAndroidHostTest                 # update goldens of every module
./gradlew :core:designsystem:recordRoborazziAndroidHostTest
./gradlew verifyRoborazziAndroidHostTest                 # CI (also part of `check`)
./gradlew compareRoborazziAndroidHostTest                # diff images in build/outputs/roborazzi
```

After recording, **look at the changed PNGs** (git diff shows them) before committing; Night must
stay dim and warm. Design-system goldens: one image per component group plus the theme samplers
(`theme/colors_*`, `theme/typography_*`); feeding timer, top bar, start bar, emergency and
permission banner also at font scale 2.0.

Android 14+ scales large text non-linearly, and Robolectric (SDK 35) does too: at font scale 2.0
a 64 sp timer grows far less than 2×. `component/timer_display_reflow_*` forces a narrow width to
cover the row layout.

iOS rendering uses the same Compose code; it is covered by Maestro screenshots and manual review
rather than pixel goldens.

## 5. Architecture tests (Konsist)

Encoded rules from [ARCHITECTURE.md](ARCHITECTURE.md):

- Classes ending in `ViewModel` live in `feature.*` and import nothing from `core.data` /
  `core.platform`.
- `XxxScreen` composables take no ViewModel parameter.
- No usage of `Clock.System`, `Dispatchers.` or `TimeZone.currentSystemDefault()` outside `di`.
- No `println` / Kermit logging of entity objects in `core.data`.

## 6. End-to-end (Maestro)

Flows in `e2e/maestro/`, run against the **`fossDebug`** Android build (and the iOS simulator
locally). Debug builds expose test hooks behind `BuildConfig.DEBUG` only:
`littlebloom://debug/reset`, `littlebloom://debug/seed?scenario=…`,
`littlebloom://debug/reminder?in=10s`.

| Flow | Covers |
|---|---|
| `onboarding.yaml` | Welcome → disclaimer (must confirm) → terms/privacy → profile → notifications → backup tip; resume after kill |
| `feeding_timer.yaml` | Start (≤ 2 taps), switch side, stop, appears in history |
| `reminder_fires.yaml` | Test reminder → notification → *Start feeding* action |
| `diaper.yaml` | Quick log from Home; counts update |
| `symptom.yaml` | Add observation with photo |
| `whats_new.yaml` | Seeded older `lastSeenVersion` → sheet shown once, then never again |
| `backup_restore.yaml` | Backup → reset → restore → data present |
| `emergency.yaml` | Reachable from every tab; call button present |
| `learn.yaml` | Settings → Learn → resource → confirmation → cancel; Emergency and Journal entry |

```bash
./gradlew :androidApp:installFossDebug
maestro test e2e/maestro/
```

## 7. Commands

```bash
./gradlew check                     # all host tests, lint, detekt, ktlint, Konsist, verifyRoborazzi
./gradlew :core:domain:allTests     # domain tests on all targets (incl. iOS simulator, macOS only)
./gradlew koverHtmlReport           # coverage
./gradlew :androidApp:connectedFossDebugAndroidTest   # emulator tests
```

## 8. CI

| Workflow | Trigger | Jobs |
|---|---|---|
| `ci.yml` | PR, push to `main` | ubuntu: `./gradlew check assembleFossDebug assemblePlayDebug` + foss dependency audit · macOS (`main` only): iOS tests + framework build |
| `pr-title.yml` | PR opened/edited | Checks the PR title against Conventional Commits (`amannn/action-semantic-pull-request`) |
| `e2e.yml` | push to `main`, nightly | Android emulator + Maestro |
| `release.yml` | tag `v*` | signed AAB (`play`), APK (`foss`), launch check of the signed APK on an emulator, GitHub Release |

## 9. iOS database encryption upgrades

Use an isolated simulator and synthetic data, never a parent's only database. Build/install the
old app first, or copy a schema snapshot into the app-private database directory **and set
`PRAGMA user_version` to the snapshot version** (SQLDelight's snapshot files themselves use 0).
Seed multiple babies, care records and an observation with an encrypted attachment. Include
uncheckpointed WAL writes. Install the new app without uninstalling and launch it.

Verify all records and attachment relationships are still present and attachment bytes/decryption
are unchanged. With the original Keychain `database` key, SQLCipher must report `integrity_check`
`ok` and `user_version = 2`; compare all table counts. Plain system `sqlite3` must reject
`SELECT count(*) FROM sqlite_master` on the file. Locate it with
`xcrun simctl get_app_container <test-device> io.github.smellouk.littlebloom data`, then
`Library/Application Support/littlebloom/databases/littlebloom.db`. No `.plaintext` or `.encrypted`
scratch file should remain. Repeat for schema 1 (encryption then v1 → v2), a fresh install and a
second launch. Simulate interruption before/after replacement; the next launch must retry safely.

G1 verification (2026-11-28): Xcode simulator build, data iOS compile and full `check` passed.
Isolated iPhone 17 / iOS 26.5: synthetic schema-2 database with pending WAL writes, two babies,
one observation and attachment migrated; original raw Keychain key read back matching counts,
relationship and integrity; attachment bytes unchanged; plain SQLite rejected the result. The
same readback checks passed after encrypting a schema-1 fixture and upgrading it to schema 2.
Recovery ordering/failures/wrong-key decisions are covered by `DatabaseEncryptionMigrationTest`.
