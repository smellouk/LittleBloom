# CLAUDE.md

Little Bloom — an offline-only baby-care companion for parents of a newborn with laryngomalacia
(feeding tracker + reminders, diapers, sleep, growth, symptom journal). Kotlin Multiplatform +
Compose Multiplatform for Android and iOS. Open source, Apache-2.0. Package:
`io.github.smellouk.littlebloom`.

This is a small app with one maintainer. Prefer simple, boring, well-tested code over abstraction.
Don't add modules, layers, or libraries unless a doc or ADR calls for them.

## Docs (read the relevant one before changing an area)

| Doc | When |
|---|---|
| `docs/PRD.md` | What the app must and must not do. Source of truth for scope. |
| `docs/ARCHITECTURE.md` | Modules, layer rules, data conventions, platform ports |
| `docs/REMINDERS.md` | Anything touching reminders, alarms, notifications |
| `docs/TESTING.md` | Which tests a change needs, screenshot and E2E workflow |
| `docs/design/DESIGN_SYSTEM.md`, `docs/design/SCREENS.md` | Any UI work |
| `iosApp/README.md` | iOS builds, XcodeGen, reminders and the feeding Live Activity |
| `docs/SECURITY_MODEL.md` | Crypto, storage, backup, logging, crash reporting |
| `docs/adr/` | Why decisions were made. Add an ADR when changing one. |
| `docs/ROADMAP.md` | Phase plan and current status |
| `docs/legal/` | Disclaimer, terms, privacy notice (EN/DE) — bundled into the app; versioning rules in its README |

## Non-negotiable rules

1. **No medical interpretation.** Never add diagnosis, severity scoring, "normal/abnormal"
   labels, percentile alerts, or prescribed feeding intervals (no default reminder interval).
   Reminder text must never suggest delaying a feed. Safety copy changes need a note in the PR
   that they require clinical review.
2. **Offline-only.** No network calls, no analytics, no SDKs that phone home. The `foss` flavor has
   no `INTERNET` permission and no Google/Firebase dependency.
3. **Crashlytics only in `androidApp/src/play` and `iosApp`**, behind the `CrashReporter` port, off
   until the user opts in. Never attach custom keys, logs, or breadcrumbs. Never put user data
   (names, notes, measurements, record contents) in exception messages or logs.
4. **Health data stays encrypted at rest.** DB via SQLCipher on Android and iOS (ADR-0003);
   attachments and backups AES-GCM; keys only in Keystore/Keychain. Never write plaintext health data to shared/external storage or caches that
   outlive viewing.
5. **Emergency screen is reachable in one tap from every main screen.** Don't break this.
6. **German and English for every user-facing string.** No hard-coded UI text.
7. **Legal texts live only in `docs/legal/{en,de}/`** (copied into the app at build time). Never
   duplicate or paraphrase them in code. A material change bumps `version` in both languages,
   which forces re-acceptance. Changes to disclaimer/terms/privacy need the maintainer's explicit
   approval.

## Architecture in one screen

```
androidApp (foss|play) / iosApp (Swift)  →  shared (features, nav, DI)
  →  core:designsystem | core:domain ← core:data, core:platform ;  core:model ; core:testing
```

- Feature = `XxxUiState` + `XxxAction` + `XxxViewModel` + stateless `XxxScreen(state, onAction)`
  + thin `XxxRoute`. Screens never receive ViewModels.
- ViewModels depend only on `core:domain`. `core:data` / `core:platform` are wired only in `di`.
- Ports (repositories, `AlarmScheduler`, `CrashReporter`, …) are interfaces in `core:domain`.
- Inject `Clock`, `TimeZoneProvider`, `DispatcherProvider`. Never use `Clock.System`,
  `Dispatchers.*`, or `TimeZone.currentSystemDefault()` outside `di` (Konsist enforces this).
- Feeding timers use the stored side durations and active-side start time so pauses are excluded.
  A baby has one running timer at most: starting a feed ends its sleep, and sleep can't start during a feed.
  Android's ongoing notification and the iOS Lock Screen and Dynamic Island share the same session clock.
  Apply the lock-screen name preference to active timers as well as scheduled reminders.
- Each baby has a saved illustration collection and display mode. Welcome and Settings → Appearance
  host the theme chooser. Home displays the active baby's theme. Alerts use the receiving baby's artwork.
- Storage: UUID ids, `created_at`/`updated_at`/`deleted_at` (soft delete), epoch millis UTC,
  grams / millimetres / seconds as integers. Schema changes need a `.sqm` migration.
- Swift-only APIs (AlarmKit, Firebase) are implemented in `iosApp` and injected into Kotlin.
- Flavors exist only in `androidApp`.

## Commands

```bash
./gradlew check                          # everything that runs on CI for a PR
./gradlew :core:domain:allTests          # incl. iOS simulator (macOS)
./gradlew recordRoborazziAndroidHostTest  # update screenshot goldens after intentional UI change
./gradlew verifyRoborazziAndroidHostTest
./gradlew ktlintFormat detekt
./gradlew :androidApp:installFossDebug   # run on device/emulator
maestro test e2e/maestro/                # E2E (needs installed debug build)
```

iOS: open `iosApp/iosApp.xcodeproj` and run the `iosApp` scheme to build the app and its widget
extension. For target or resource changes, edit `iosApp/project.yml` and regenerate the project
with XcodeGen as described in `iosApp/README.md`.

## Definition of done for a change

- Tests for the affected layer(s) per `docs/TESTING.md` §3; `./gradlew check` passes.
- UI changes: screenshots re-recorded and the diff looked at; DE + EN strings added; works in
  Night theme and at 200 % font scale; touch targets ≥ 48 dp.
- Reminder changes: `ReminderPlannerTest` updated, `docs/REMINDERS.md` updated if behaviour changed.
- User-facing change in a release: add an entry to `whatsnew/{en,de}.json` and to `CHANGELOG.md`.
- Schema changes: migration + repository test; backup DTOs updated with a format version bump if
  needed.
- New dependency: Apache-2.0-compatible license, works offline, not in `foss` if it's Google
  Play Services/Firebase. Add to `gradle/libs.versions.toml`, never inline versions.

## Style

- Kotlin official style (ktlint), detekt clean. Explicit API mode in `core:*` modules.
- Test names: `subject_condition_expectedResult` (no backtick names — Kotlin/Native).
- Fakes in `core:testing` over mocking libraries.
- Keep comments for *why*, not *what*.

## Commits

Follow [Conventional Commits 1.0](https://www.conventionalcommits.org/en/v1.0.0/):

```
<type>(<scope>): <subject>

<body>

<footer>
```

- **type:** `feat`, `fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `ci`, `chore`,
  `revert`
- **scope** (optional): `feeding`, `reminders`, `diaper`, `sleep`, `symptoms`, `growth`,
  `settings`, `backup`, `emergency`, `onboarding`, `home`, `designsystem`, `data`, `domain`,
  `platform`, `android`, `ios`, `deps`, `i18n`
- **subject:** imperative mood ("add", not "added"), lowercase, no trailing period, ≤ 72 chars
  for the whole header
- **body:** optional; explain *what* and *why*, wrapped at 72 chars, separated by a blank line
- **footer:** `BREAKING CHANGE: …` (or `!` after type/scope), `Refs: #123`, `Closes #123`
- One logical change per commit; tests go in the same commit as the code they cover.

Examples:

```
feat(feeding): allow switching breast side during a session
fix(reminders): keep planned alarm when snooze is cancelled
docs(adr): record navigation 3 decision
build(deps): bump sqldelight to 2.x.y
```
