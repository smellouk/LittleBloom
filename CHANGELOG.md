# Changelog

All notable changes to this project are documented here.
Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) ·
Versioning: [Semantic Versioning](https://semver.org/).

This is the **developer** changelog. User-facing "What's new" texts shown in the app live in
`shared/src/commonMain/composeResources/files/whatsnew/{en,de,fr,ar}.json` (see `docs/ARCHITECTURE.md`).

## [Unreleased]

## [1.3.1] - 2026-12-29

- Arabic learning resources start with the safe sleep article; the swallowing PDF moves to second because its site sometimes blocks visitors.

## [1.3.0] - 2026-12-29

- Fix the Android release build closing at launch. 1.1.0 and 1.2.0 were affected: R8 removed constructors that the widget library and its WorkManager database need. Updating keeps records saved in 1.0.0.
- Feeding overview: the last seven days of breastfeeds and bottles, day by day, with breastfeeding time and bottle volume kept apart, the median and longest time between feeds, a day/night split, milk types, and the feed count of the same period a week earlier.
- Log the last bottle again in one tap from the Feeding tab or Home's feeding sheet, with Undo.
- Summaries with bottles label the times as breastfeeding, and leave them out when only bottles were recorded.
- In light mode, the title, wordmark and status bar icons turn white where the header picture is dark, such as the Feeding tab in Felt Cove, Birch Bay and Pearl Pool.

## [1.2.0] - 2026-12-28

- Log and edit bottle feeds with an amount in mL or US fl oz and an optional milk type. Feeding history, backups and exports include bottle entries.
- Daily summaries count breastfeeds and bottles together and show the total bottle volume. Breastfeeding duration averages and next-side suggestions use breastfeeding sessions.
- Choose metric or US customary units directly below Theme on the Welcome screen or in Settings. The choice applies to birth measurements, growth records, and bottle volumes.

## [1.1.0] - 2026-12-18

- Return to an ongoing feeding from the timer bar. It hides in Settings and where the screen already shows the timer.
- Tap Feeding on Home and choose left or right. Finish the current feeding before starting sleep for that baby. Starting a feeding ends and saves that baby's running sleep.
- Set daily quiet hours for each baby in Reminders.
- See today’s feeds, diapers and sleep in the Home Screen widget, in the baby's theme. Start a feed or sleep there in one tap, follow the timer, switch sides, pause, or stop and save. Android notifications and iPhone Live Activities show the running timer the same way, with the same buttons.
- Short animations when screens, lists, counts and timers change, in the app, the widget and the running-timer notification. Settings → Appearance → Animations turns them off; the phone's reduced-motion setting always wins.
- Observations take photos, videos and audio files chosen from the phone's pickers. The in-app camera and audio recorder are gone, and with them the `CAMERA` and `RECORD_AUDIO` permissions on Android and the camera, microphone and photo library read keys on iOS (ADR-0010). iOS keeps the add-only photo library key for "Save Image/Video" in the share sheet.
- Privacy notice version 2 describes what the widget, reminders and running timers show on the Home Screen and Lock Screen, links that open in the browser, and that the app no longer uses the camera or microphone. People who accepted version 1 see the update screen, with a short summary of the change, on their next launch.
- Terms of use: reminders are not delivered during quiet hours (wording, version unchanged).

## [1.0.0] - 2026-12-14

First public Android release for parents of newborns with laryngomalacia. Download
`LittleBloom-1.0.0.apk` for Android 8 or later. This edition works offline.

- Record feeds, sleep, diapers and growth for each baby.
- Save observations and prepare a PDF or CSV for appointments.
- Browse clinic resources and family experiences in the learning library.
- Use the app in English, German, French or Arabic.

## Pre-release development history

### Changed
- All four baby themes now share the elevated layout and feeding controls. Care and navigation icons follow the active baby’s accent in Light, Dark and Night.
- Group the active feeding timer, side selection and pause/save controls into one card on Otter Tide Home and Feeding. Add quick access to care records and language filters to Learn.
- Otter Tide now uses sunrise and moonlit lake illustrations, with coordinated surfaces and feeding controls across the app.
- Align Home’s feeding summary and reminder warning with the page margins. Learn now lists German articles first in German and offers a German-language source filter in either app language.
- Home opens with the active baby’s illustrated family scene, last feeding and quick log. Each baby has a saved illustration collection and display mode, including a matching Night scene. Theme is available on Welcome and in Settings → Appearance. Reminders use the scheduled baby’s artwork. The launcher has a new otter icon.
- Parent-first visual redesign across all screens: warm paper and green palette, content-sized
  headers, readable navigation, full-width primary recording action, simpler Feeding summary,
  consistent preference rows, calmer empty states and keyboard-aware save bars. All screen-state
  fixtures now default to Light/Dark/Night × EN/DE × 100/200 % with a small phone at 200 %.
- Encrypt the iOS database with SQLCipher and migrate existing plaintext records without losing data.
- Home redesigned around seeing the day and recording: Left/Right start buttons moved to the
  Feeding tab only, one "Start feeding" action (2 taps to a feed), a small running-feed status
  strip instead of a control panel, one summary surface for today, latest weight with its date,
  observations with attachment markers, at most one delivery warning, housekeeping after care
  content. The Feeding tab shows a single delivery warning and "Add past feeding".
- Simplified after an expert UX review: onboarding is 4 steps (notifications, crash-report
  choice and backup tip now appear when they matter); Home separates the previous feed from the
  one running; reminder card says plainly when a reminder may not sound; alarm offers exactly two
  start buttons; "Stop & save" everywhere; neutral "Last finished" side wording; Journal tab with
  "Observations"; visible recording strip; plainer backup/restore/export; Emergency leads with
  "Call 112 immediately if your baby has:"; Night-theme buttons are outlined; better 200 % text.

### Added
- Parents can keep the screen on during an active feeding on Android and iOS from Settings → Appearance.

- Android’s ongoing feeding notification freezes the elapsed time while paused. Tapping it opens the recorded baby’s timer.
- Ongoing feeds on iPhone now show a Live Activity with elapsed time, feeding side and the baby’s artwork on the Lock Screen and Dynamic Island. Tap it to reopen that feeding timer.
- Learn about laryngomalacia (FR-26), available from Settings and Journal: bundled EN/DE
  resources, source-language labels and a browser confirmation once per app session. Includes
  a weekly CI link checker. Resource selection and safety copy require clinical review.
- Settings → Privacy: optional hiding of baby names in lock-screen reminder alerts and feeding notifications (on by default).
- Multiple babies (twins or more, PRD FR-25): every record belongs to a baby; a fast switcher
  (header chip + sheet, one-tap swap with two babies, hidden with one baby); tandem feeding with
  one running strip and ongoing notification per baby; feeding reminders per baby whose alerts
  name the baby; Settings → Babies (add, edit, colour, reorder, archive, delete with typed-name
  confirmation); optional "Twins or more? Add another baby" in onboarding; export per baby or
  all babies.
- Database schema 2 (`migrations/1.sqm`): existing data is kept and assigned to the existing
  baby; reminder plan/state become per baby. Backup data version 2 (older backups restore into
  their single baby).
- Settings → Start page (Home / Feeding) for fresh launches; returning to the app keeps your
  place, first onboarding completion lands on Home.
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
- SQLCipher-encrypted database (Android and iOS), encrypted attachments, no cloud backup of health data.
- Tests: domain, data, ViewModel, Robolectric platform tests, Roborazzi screenshots, Konsist
  architecture rules, Maestro end-to-end flows.
- Project documentation: PRD, architecture, ADRs, testing strategy, reminder spec, security model,
  legal texts (disclaimer, terms, privacy notice) in English and German.
