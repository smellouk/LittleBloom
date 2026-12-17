# Roadmap

Status legend: ☐ not started · ◐ in progress · ☑ done

Phase 5 is partial: sleep, growth and summaries are done; app lock is not built yet.

| Phase | Scope | Exit criteria | Status |
|---|---|---|---|
| **0. Foundation** | Gradle + `build-logic`, modules, flavors `foss`/`play`, iOS host app, Koin, navigation shell with 5 tabs, `LittleBloomTheme` (Light/Dark/Night), DE/EN resources, CI, ktlint/detekt/Konsist/Roborazzi wired. **Spikes:** SQLCipher on iOS with SQLDelight; AlarmKit bridge from Swift. | `./gradlew check` green; app launches on both platforms; both spikes proven or ADR updated | ☑ |
| **1. Core logging** | Onboarding (welcome, disclaimer, terms & privacy acceptance, profile, notifications, crash opt-in, backup tip), About & legal screens, open-source licences, Home dashboard, feeding timer + history + summary, diaper quick-log, Emergency screen | Feeding start ≤ 2 taps; screenshots + Maestro `onboarding`, `feeding_timer`, `diaper`, `emergency` | ☑ |
| **2. Reminders** | Planner, coordinator, Android alarms + receivers, iOS AlarmKit / notifications, snooze, pause, permission health banner | Full `ReminderPlannerTest` matrix; Maestro `reminder_fires`; manual device matrix passed | ☑ |
| **3. Symptom journal** | Categories, observations, encrypted photo/audio/video attachments | Maestro `symptom`; attachment encryption tests | ☑ |
| **4. Backup & export** | `.lbbackup` backup/restore, backup reminder, PDF report, CSV | Round-trip tests incl. attachments; Maestro `backup_restore` | ☑ |
| **5. Should-haves** | Sleep tracker, growth measurements + charts, daily/weekly summaries, app lock | Screenshots; domain tests for summaries | ◐ |
| **5b. What's new** | In-app What's new sheet + history | Maestro `whats_new` | ☑ |
| **6. Release** | **Blockers:** real-device reminder matrix, clinical review of safety copy, legal review of terms/privacy. Then: privacy policy published, store listings (DE/EN), Play internal → production, F-Droid submission, App Store | [RELEASING.md](RELEASING.md) checklist | ☐ |

## After MVP (planned)

| Release | Scope | Why |
|---|---|---|
| **v1.1.0** | FR-22 Home Screen widget and timer controls in notifications / Live Activities, daily quiet hours, running-feeding bar (done, not released) | One-handed logging at night |
| **v1.1.x** | FR-17 breathing-episode capture, FR-18 feed quick-tags, FR-19 visit report | Parents struggle to show intermittent stridor and feeding issues to doctors; clinicians ask for recordings |
| **v1.2** | FR-20 medication log & reminders, FR-21 "When to call" card, FR-22 lock-screen controls, FR-23 oximeter reading log (snapshots, timed recording sessions, import) | Reflux medication routines; anxiety; 3 am friction; prescribed home oximetry hard to report |
| **v2** | Shared parent access (device-to-device sync) | #1 complaint about baby trackers |

Evidence: [research/PARENT_PAIN_POINTS.md](research/PARENT_PAIN_POINTS.md).

## Later (not planned)

See PRD §9 — shared parent access via device-to-device sync, bottle/pumping tracking.
