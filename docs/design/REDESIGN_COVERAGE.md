# Parent-first redesign: screen and state coverage

The redesign applies to the app’s full screen inventory through shared palette, header,
navigation, forms, action bars, preference rows and feedback components. It is implemented in
Compose; these are actual screen fixtures, not a separate mockup that can drift from the app.

## Parent scenarios

| Parent’s situation | Design response | Review cases |
|---|---|---|
| First launch, no previous experience | One step at a time; welcoming illustration; full legal text readable; profile detail optional | welcome, consent, empty/filled/invalid profile, resume |
| One hand, about to record a feed | One full-width Home action; two equal side choices on Feeding; detail on request | empty/typical Home, Feeding idle, prior side, start page |
| Feeding is in progress | Clear timer, active side and explicit stop/save; notes on demand; discreet Home strip | running, paused, long-running, tandem feeding |
| A quick diaper or sleep entry | Current time available, labelled choices, optional detail and explicit Save | quick/expanded sheet, wet/dirty/both, sleep idle/running/edit |
| Worried about an observation | Neutral Journal with direct capture; category/description labels, saved media and repair feedback | empty/populated/filtered Journal, form errors, recording, detail/media failure |
| Growth or an appointment | Own measurements with units, chart and accessible table; edit and export consistently styled | empty/chart/table, valid/invalid edit, date range/section/export failure |
| More than one baby | Visible identity, wrapping names, reliable drop-down and explicit switching | twins, tandem timers, archived profiles, add/colour, export selection |
| Reminder delivery needs attention | Schedule and delivery status remain distinct; one clear repair route | not set up, interval/fixed, paused, delivery issues, alarm/no last side |
| Protecting or moving records | Backup before restore, clear destructive confirmation and calm specific recovery copy | every BackupProblem, each busy operation, password mismatch, recovery, timer guard |
| Needs help or legal information | Same header, readable paragraphs and consistent link rows | Learn loading/failed/confirmation; About, licences, history, legal fallback/re-acceptance |
| Emergency, before or after onboarding | Always-labelled action; dedicated red screen; pinned call action | with/without baby, small screen, every main tab |
| Low vision / tired at night | Full-scale text, dark warm Night, content-sized headers, large action bars and no auto-sized text | every fixture × EN/DE × Light/Dark/Night × 100/200 % |

## Implemented visual rules

- Warm paper/forest-green palette, muted activity containers, shared rounded rectangular controls.
- Home puts Quick record first and makes the feed action a full row. Other tasks are quieter.
- Feeding expands its detailed statistics only when asked. Recording actions remain available.
- Content-sized headers replace fixed Material medium app bars. Full title and Emergency remain readable.
- Navigation never shrinks text. At large text the selected tab gets a full-width label; all tabs
  retain accessible names, selected state and minimum 48 dp targets.
- Add actions move into a measured bottom bar at large text so they cannot cover list content.
- Form actions respect the keyboard. Date/time fields adapt; confirmation content scrolls.
- Settings/About share custom preference rows and move switches under text at large sizes.
- Quiet loading states replace blank content. Empty states have a small illustration at ordinary
  size and prioritise text/actions at large size.

## Automated screen-state inventory

The shared screenshot helper defaults to all three themes, both languages and 100/200 % text.
The 200 % variant uses a 360 × 640 dp device. Tests may supply a special device or scale explicitly.
The following are fixture scenarios; they cover meaningful state classes, not every possible
combination of all data values. Arbitrary names and records are handled by wrapping and scrolling.

| Fixture source | Cases |
|---|---|
| [RecoveryStatesScreenshotTest](../../shared/src/androidHostTest/kotlin/io/github/smellouk/littlebloom/design/RecoveryStatesScreenshotTest.kt) | backupProblems, backupBusy, exportProblems, exportBusy, learnLoading, learnFailed, journalLoading, journalFilterEmpty, observationMissing, observationMediaFailed, feedingHistoryLoading, profileLoading |
| [AboutScreenshotTest](../../shared/src/androidHostTest/kotlin/io/github/smellouk/littlebloom/feature/about/AboutScreenshotTest.kt) | aboutLegal, whatsNewHistory, licenses, licenseText |
| [BabiesScreenshotTest](../../shared/src/androidHostTest/kotlin/io/github/smellouk/littlebloom/feature/babies/BabiesScreenshotTest.kt) | home_twinsTandemFeeding, home_twins_smallDeviceDe, switcherSheet, feeding_tabHeaderWithBaby, settingsBabies, settings_withTwins, addBabyForm_withColour, onboarding_nextBaby, export_chooseBaby |
| [BackupScreenshotTest](../../shared/src/androidHostTest/kotlin/io/github/smellouk/littlebloom/feature/backup/BackupScreenshotTest.kt) | neverBackedUp, restoreWrongPassword, passwordSheet, restoreConfirm, restoreConfirmTimerRunning, export, exportReady, exportError |
| [DiaperScreenshotTest](../../shared/src/androidHostTest/kotlin/io/github/smellouk/littlebloom/feature/diaper/DiaperScreenshotTest.kt) | sheet, sheetExpanded, history, edit |
| [EmergencyScreenshotTest](../../shared/src/androidHostTest/kotlin/io/github/smellouk/littlebloom/feature/emergency/EmergencyScreenshotTest.kt) | bundledDisclaimer_yieldsTheThreeWarningSigns, withBaby, beforeOnboarding, smallDevice |
| [FeedingScreenshotTest](../../shared/src/androidHostTest/kotlin/io/github/smellouk/littlebloom/feature/feeding/FeedingScreenshotTest.kt) | timerRunning, timerPausedLongRunning, idle, history, historyEmpty, edit, addWithError |
| [GrowthScreenshotTest](../../shared/src/androidHostTest/kotlin/io/github/smellouk/littlebloom/feature/growth/GrowthScreenshotTest.kt) | growthEmpty, growthTypical, sleepRunning, sleepIdle, measurementFormErrors, measurementFormEdit, sleepEditError, sleepHistory |
| [HomeScreenshotTest](../../shared/src/androidHostTest/kotlin/io/github/smellouk/littlebloom/feature/home/HomeScreenshotTest.kt) | empty, typical, typicalFullLength, feedingRunning, feedingPaused, sleepRunning, emptyWithNavigation, permissionProblem, backupTip, withNavigation, runningWithNavigation, whatsNew |
| [LearnScreenshotTest](../../shared/src/androidHostTest/kotlin/io/github/smellouk/littlebloom/feature/learn/LearnScreenshotTest.kt) | learn, learn_largeGerman, learn_largeResourceRow, learn_confirm |
| [LegalScreenshotTest](../../shared/src/androidHostTest/kotlin/io/github/smellouk/littlebloom/feature/legal/LegalScreenshotTest.kt) | reader_disclaimer, reader_privacy, reader_englishFallback, reader_loadFailed, reaccept_privacyOnly, reaccept_disclaimerAndTerms, reaccept_iosNotNow |
| [OnboardingScreenshotTest](../../shared/src/androidHostTest/kotlin/io/github/smellouk/littlebloom/feature/onboarding/OnboardingScreenshotTest.kt) | welcome, disclaimer, disclaimer_loadFailed, terms, profile_empty, profile_errors, profile_filled |
| [ReminderScreenshotTest](../../shared/src/androidHostTest/kotlin/io/github/smellouk/littlebloom/feature/reminders/ReminderScreenshotTest.kt) | notSetUp, interval, fixed, paused, alarm, alarmNoSuggestion |
| [SettingsScreenshotTest](../../shared/src/androidHostTest/kotlin/io/github/smellouk/littlebloom/feature/settings/SettingsScreenshotTest.kt) | settings_play, settings_foss, themeDialog, settings_startPageFeeding, startPageDialog, deleteDialog, deleteDialog_failed, babyProfile |
| [SymptomsScreenshotTest](../../shared/src/androidHostTest/kotlin/io/github/smellouk/littlebloom/feature/symptoms/SymptomsScreenshotTest.kt) | listEmpty, listTypical, formErrors, formRecording, detail |

## Accessibility and release review

`ContrastTest` checks the actual theme tokens. `RedesignAccessibilityTest` exercises navigation
selection, names and target sizes in German at 200 %, plus a long-title header with Emergency.
Screenshots are reviewed visually; end-to-end flows exercise the actual app.

Reference: [W3C Reflow](https://www.w3.org/WAI/WCAG22/Understanding/reflow). Enlarging text must
preserve content and operation; shrinking labels is not a large-text solution. This is a design
and test target, not a declaration of full WCAG conformance.

TalkBack/VoiceOver reading order, switch access, real-device keyboard behaviour, landscape and
parent usability sessions remain required before release. A visually reviewed screenshot cannot
establish that every task is understandable to a tired parent. No legal or clinical wording is
rewritten as part of the visual redesign.

## Validation results

- Android debug APK build passed; preview launched on emulator-5554 with existing data preserved.
- `./gradlew check --continue` passed, including contrast checks, screenshot verification and
  all four accessibility interaction tests (navigation, Emergency, optional feeding details and
  scrolling Settings at large text).
- The final recorded matrix contains 222 design-system and 1,330 shared-screen PNGs across
  supported fixture combinations, themes, English/German and normal/200 % text.
- The full state matrix additionally exposed indeterminate progress animations ignoring reduced
  motion. Backup, export and attachment progress now retain their status text without animation
  when reduced motion is enabled. This also makes snapshot capture deterministic.
- All 10 Maestro flows passed on disposable read-only emulator-5556: onboarding, start page,
  feeding timer, diaper, growth/sleep, observations, multiple babies, Emergency, learning and backup.
  The preview emulator and its records were kept separate.
- The iPhone 17 simulator build passed with `xcodebuild`.
