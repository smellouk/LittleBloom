# Handover to Codex — Little Bloom open gaps

> Written 2026-11-27 at `main` (commit `3cdaf35`). Read this whole file before starting any task.

## 1. What this project is

Little Bloom is a free, **offline-only**, open-source (Apache-2.0) baby-care app for parents of a
newborn with **laryngomalacia**: breastfeeding timer and reminders, diapers, sleep, growth, an
observations journal with encrypted photo/audio/video, encrypted backup/restore, PDF/CSV export,
an emergency screen, and multiple babies with a fast switcher. Android + iOS from one codebase.

It is **additional support, not a medical app**. It never diagnoses, scores, interprets or
prescribes.

## 2. Read these first (in this order)

1. `CLAUDE.md`: non-negotiable rules, architecture in one screen, commands, definition of done,
   commit convention. **These rules apply to you exactly as written.**
2. `docs/PRD.md`: requirements (FR-xx). `docs/ROADMAP.md`: status.
3. `docs/ARCHITECTURE.md`, `docs/REMINDERS.md`, `docs/SECURITY_MODEL.md`, `docs/TESTING.md`.
4. `docs/design/DESIGN_SYSTEM.md`, `docs/design/SCREENS.md` for any UI work.
5. `docs/adr/` for why things are the way they are (especially ADR-0003 for the iOS DB).

## 3. Stack and layout (short)

- Kotlin 2.4.21, Compose Multiplatform 1.12.2, AGP 9.5, Gradle 9.9.2, JDK 21, Xcode 26.6.
- Modules: `core:model`, `core:domain` (ports + use cases), `core:data` (SQLDelight 2 + SQLCipher on
  Android, schema **v2**), `core:platform` (Android alarms/notifications), `core:designsystem`,
  `core:testing` (fakes), `shared` (features, navigation, Koin), `androidApp` (flavors `foss` /
  `play`), `iosApp` (XcodeGen project, Swift AlarmKit/notifications/Crashlytics bridges).
- UDF per feature: `XxxUiState` / `XxxAction` / `XxxViewModel` / stateless `XxxScreen` / `XxxRoute`.
- ViewModels may only depend on `core:domain` types (Konsist enforces this).

## 4. How to verify (must stay green)

```bash
./gradlew check --continue              # unit, data, ViewModel, Konsist, KoinGraphTest, screenshots, lint, foss audits
./gradlew :shared:recordRoborazziAndroidHostTest :core:designsystem:recordRoborazziAndroidHostTest   # after UI changes; look at the diffs
./gradlew :androidApp:assembleFossDebug
adb -s <serial> install -r -g androidApp/build/outputs/apk/foss/debug/androidApp-foss-debug.apk
maestro --device <serial> test e2e/maestro/          # 9 flows, all must pass
cd iosApp && xcodebuild -project iosApp.xcodeproj -scheme iosApp \
  -destination 'platform=iOS Simulator,name=iPhone 17' build
```

Commits follow Conventional Commits (see `CLAUDE.md` → Commits). One logical change per commit,
with tests in the same commit. Work on a branch; never push or merge to `main` unless the owner
asks you to.

## 5. Open gaps

Each gap has an owner type:

- **[CODE]**: you can implement it.
- **[PREP]**: you can prepare material, but a human must act.
- **[HUMAN]**: not for you; listed so you don't attempt it.

### G1 [CODE] iOS database encryption (SQLCipher), release blocker

**Today:** Android uses SQLCipher (raw 256-bit key wrapped by Android Keystore). On iOS, the
SQLDelight `NativeSqliteDriver` runs on **system SQLite**, protected only by iOS Data Protection
(`NSFileProtectionCompleteUntilFirstUserAuthentication`) and excluded from iCloud backup. See
ADR-0003 "Update 2026-11-25" and `core/data/src/iosMain/.../db/DatabaseFactory.ios.kt`.
Attachments and backups are already AES-GCM on both platforms.

**Do:**
- Link SQLCipher into the iOS app **instead of** system `libsqlite3`:
  - SPM package `https://github.com/sqlcipher/SQLCipher.swift` or the official SQLCipher
    XCFramework.
  - Remove `-lsqlite3` from `iosApp/project.yml`.
  - Set SQLDelight `linkSqlite = false` for iOS if needed.
  - Configure SQLiter via `DatabaseConfiguration.encryptionConfig` with the key from the existing
    Keychain `MasterKeyStore`, in raw-key form.
- **Migrate existing plaintext databases** (testers have data): on first launch with the new build,
  detect a plaintext DB, `ATTACH` an encrypted copy, `SELECT sqlcipher_export('encrypted')`, verify
  row counts, swap files atomically, and keep the plaintext copy only until verification passes,
  then securely delete it. A crash mid-way must never lose data.
- Keep schema migrations (`1.sqm`, v1→v2) working on the encrypted DB.
- Update ADR-0003 (new status), `docs/SECURITY_MODEL.md` §3, `docs/ARCHITECTURE.md` §4,
  `CLAUDE.md` rule 4 and `docs/ROADMAP.md` (remove the blocker).

**Acceptance:**
- iOS app builds, and the DB file is unreadable by plain `sqlite3`: verify on the simulator via
  `xcrun simctl get_app_container booted io.github.smellouk.littlebloom data`.
- Upgrading from the current build keeps all data, including multiple babies and attachments.
- `:core:data` iOS compile passes.
- A new test covers the migration decision logic.

### G2 [CODE] Optional "hide baby names on the lock screen"

**Today:** reminder alerts say "Feeding reminder · Mila", which is needed to tell twins apart. It is
documented as T11 in `docs/SECURITY_MODEL.md`.

**Do:**
- Add a setting in Settings → Privacy, `Show baby's name on the lock screen` (default **on**). It is
  stored in `AppSettings`, additive with a default, mapped in `core:data` settings.
- Android: when off, the reminder notification uses `VISIBILITY_PRIVATE` with a `publicVersion`
  without the name ("Feeding reminder"). The full-screen alarm also shows the name only after
  unlock.
- iOS: when off, notification content omits the name, or uses `hiddenPreviewsBodyPlaceholder`; the
  AlarmKit alert title omits the name.
- Strings in EN and DE (informal "du").
- Tests: notifier/ViewModel tests and a Settings screenshot.
- Update T11.

### G3 [CODE] App lock (PRD FR-13, "Could")

**Do:**
- Add an optional biometric/device-credential lock: Android `androidx.biometric`
  (`BIOMETRIC_STRONG or DEVICE_CREDENTIAL`), iOS `LocalAuthentication` via a Swift-implemented
  domain port.
- **Emergency must stay reachable from the lock screen**: an Emergency button on the lock overlay
  (PRD FR-12, `CLAUDE.md` rule 5).
- The lock applies on cold start and after N minutes in the background (default 1 min).
- **Alarm handling:** a reminder alarm can still be snoozed or dismissed without unlocking, but
  starting a feeding requires unlock, or explicitly allow it with no data shown. Decide, and
  document the decision in SCREENS.md.
- Add the setting to Settings → Privacy.
- Tests: the routing-precedence tests in the app gate, and a Maestro flow if feasible (biometrics
  can be enrolled on the emulator with `adb -e emu finger touch 1`).

### G4 [CODE] 200 % text polish (design system)

From `docs/design/DESIGN_REVIEW.md` and the Home redesign report:

- At 200 %, `LbNavigationBar` labels shrink instead of wrapping. Allow two-line labels, or use
  icon-only with a selected-label pattern, while keeping accessible names.
- At 200 %, `LbTopAppBar` puts the title under the actions on every tab and uses a lot of height.
  Make it more compact: smaller emergency pill (keep its label and 48 dp target), title wraps
  beside the actions.
- On 360 dp phones the Home baby-switcher chip can hide its ▾. Keep it visible, or move age into
  the switcher sheet.
- Re-record the goldens and check DE at 200 % on a 360×640 device qualifier
  (`LB_SMALL_DEVICE_QUALIFIERS`).

### G5 [CODE] Maestro on iOS

Maestro flows pass on Android only. On iOS the Compose `testTag` → accessibility-identifier mapping
didn't resolve reliably (the date picker step failed).

**Do:**
- Make the 9 flows run on the iOS simulator. Use a common expect/actual such as
  `Modifier.testTagsAsResourceIds()` (already exists); on iOS check `testTag` →
  `accessibilityIdentifier` behaviour in Compose Multiplatform 1.12, and expose tags inside
  dialogs and sheets too.
- Parametrise the `appId` (`io.github.smellouk.littlebloom.debug` on Android vs
  `io.github.smellouk.littlebloom` on iOS) with Maestro env variables.
- Add the iOS job to `.github/workflows/e2e.yml` (macOS runner).

### G6 [PREP] Clinical review pack

Prepare `docs/review/CLINICAL_REVIEW_PACK.md` for a paediatrician or midwife. List **every**
safety-relevant user-facing text in EN and DE, with its screen and its string key:

- the Emergency screen;
- the disclaimer (`docs/legal/*/disclaimer.md`);
- reminder and alarm texts;
- the observation info line;
- the onboarding disclaimer summary;
- the "Last finished" and "Suggested next side" wording;
- the Laryngomalacia resources page (if built).

Add a sign-off table (reviewer, date, decision per item). **Do not change the wording yourself.**

### G7 [PREP] Legal review pack

Prepare `docs/review/LEGAL_REVIEW_PACK.md` for a German lawyer:

- the terms and privacy notice (EN/DE);
- the in-app summaries of them (onboarding terms step, settings descriptions);
- what data is processed where (opt-in Crashlytics in play/iOS with an installation ID, no other
  network);
- the questions to answer: Impressum needed? MDR intended-purpose wording for future FR-23
  (oximeter log)? Liability clause OK under German law for free software?

**Do not edit `docs/legal/*`.**

### G8 [HUMAN] Real-device reminder matrix

Owner task. The checklist is in `docs/REMINDERS.md` §6 and `docs/RELEASING.md`. You may improve
the checklist, but you can't run it.

### G9 [CODE] Laryngomalacia resources page

See the separate prompt: `docs/handover/PROMPT_LARYNGOMALACIA_RESOURCES.md`.

## 6. Smaller known issues (nice to fix while nearby)

- `docs/SECURITY_MODEL.md` threat table lists T11 before T10.
- iOS: the next **interval** reminder after an unattended one is only scheduled once the app runs
  again (fixed daily times are fine). This is documented in `iosApp/README.md`; consider a
  "safety net" notification series.
- Feeding tab idle: a compact summary with "Show more" was suggested by UX review but not done.
- `ObservationInfoNotice` dismissal is per session only (no persisted flag).

## 7. Hard rules (repeated because they matter)

- No network calls, analytics or tracking SDKs. The `foss` flavor has no `INTERNET` permission
  (the CI audits fail otherwise). Opening a link in the system browser is fine.
- No medical interpretation, scoring or prescribed intervals, ever.
- No user data in logs, exception messages or crash reports.
- Every user-facing string in EN **and** DE (informal "du").
- Emergency reachable in one tap from every main screen.
- Legal texts live only in `docs/legal/` (copied at build time); never paraphrase them in code.
- Keep `./gradlew check` and all Maestro flows green.

## 8. Suggested order

G1 → G2 → G6/G7 (prep packs) → G9 → G3 → G4 → G5.
