# Product Requirements Document — Little Bloom

**Baby Care Companion — Laryngomalacia Edition**

| | |
|---|---|
| Version | 1.4 |
| Status | Approved for MVP |
| Platforms | Android, iOS (Kotlin Multiplatform + Compose Multiplatform) |
| License | Apache-2.0 (open source) |
| Primary users | Parents of a newborn diagnosed with laryngomalacia |

> **Changes from v1.0:** shared parent access and cross-device sync removed from scope (moved to
> Future possibilities). App is fully offline. Encrypted backup/restore promoted to *Must have*.
> Crash reporting (opt-in) defined.
> **v1.2:** added onboarding (FR-14), legal texts & About (FR-15), What's new (FR-16).
> **v1.3:** onboarding shortened to 4 steps after UX review; notifications, crash-report opt-in
> and backup tip moved to the moment they matter.
> **v1.4:** Home redesign (FR-02: one Start feeding shortcut, running status strip, no duplicated
> feeding controls), explicit start opens the Feeding root (FR-03), start page setting (FR-24),
> app-wide first use (FR-14).
> **v1.5 (app 1.1.0):** running-feeding bar where the timer is out of sight, Feeding in the record grid, a baby
> either feeds or sleeps, daily quiet hours (FR-04), widget and timer controls (FR-22).
> **v1.6 (app 1.3.0):** feeding overview and one-tap repeat of the last bottle (FR-03).

---

## 1. Product vision

A simple, reliable app that helps parents manage their newborn's daily care, track breastfeeding,
receive feeding reminders, monitor symptoms, and follow their baby's growth.

It reduces the mental load of remembering daily activities and makes it easy to keep consistent
records.

**Core principle:** simple, reassuring, and easy to use — especially during sleep-deprived days and
nights.

## 2. Product objectives

1. Make breastfeeding tracking effortless.
2. Provide configurable breastfeeding reminders.
3. Maintain a history of feeding activities.
4. Track diapers, sleep, and growth.
5. Record laryngomalacia-related observations.
6. Provide a clear overview of the baby's daily activities.
7. Work entirely without an internet connection.
8. Never lose data: provide encrypted backup and restore.

## 3. Privacy & connectivity principles

- **Offline-only.** All features work without network access. There is no backend, no account, no
  sync.
- **No data leaves the device**, except:
  - files the user explicitly exports or backs up to a location they choose;
  - **opt-in** crash reports (Android `play` flavor and iOS only — see §7). Crash reports never
    contain health data, names, notes, or record contents.
- The Android `foss` flavor (F-Droid) contains no Google/Firebase code at all.
- No advertising, analytics, or tracking of any kind.
- Data at rest is encrypted (database and attachments).

## 4. Functional requirements

### FR-01: Baby profile

Parents must be able to:
- Create a baby profile (more than one baby: FR-25).
- Enter the baby's name and date of birth.
- Record birth weight and length.
- Update profile information.

### FR-02: Home dashboard

Home is the place to **see the day and record the next thing**; the Feeding tab is the place to
choose a side and manage a feed (2026-11-25 Home review). Home never repeats Feeding's controls.

The dashboard must display:
- Number of feedings today (count only; totals and averages live on the Feeding tab).
- Last breastfeeding session (time since start, time and per-side durations, last finished side).
  It opens that record.
- Next scheduled breastfeeding reminder, or a clear one-row state ("Reminders not set up",
  "Reminders off", "Reminders paused until …").
- Wet and dirty diaper counts today.
- Sleep duration today (and a running sleep session, if any).
- Latest recorded weight **with its date** (it may be older than today).
- The two most recent symptom observations (with an attachment marker) and a link to the Journal.
- At most **one** delivery warning whenever device settings would prevent reminders from firing
  (see FR-04).

While a feeding runs, a small persistent status strip ("Feeding · Left · 7:42 — View timer";
"Feeding paused" when paused) sits above the navigation and opens the timer. Home and the Feeding tab show
that timer themselves, so there the strip only appears for another baby's feed. Settings and the
pages inside it have no strip.

Quick actions ("Record something"):
- **Feeding** — the first tile of the record grid, same design as the others; opens a bottom sheet
  with Start left and Start right. Starting takes
  **2 taps** from Home (Feeding → Start left/right) and stays on Home, which then shows the timer, and **1 tap** when the start page is
  Feeding (see Settings, FR-24). Hidden while a feeding runs.
- Log diaper.
- Start / stop sleep tracking (stop is a separate control from the running state). Start sleep is
  hidden while a feeding runs.
- Add symptom observation.

The daily summary rows open their histories (Feedings → feeding history, Diapers, Sleep); there is
no separate "Feeding history" action. Emergency stays one labelled tap away in the header.
Empty states say "recorded" ("No feedings recorded yet"): an empty log does not mean the baby has
not fed or slept. Occasional housekeeping (backup tip, What's new) comes after the care content.

### FR-03: Feeding tracker

**Record a feeding**
- The idle Feeding tab shows the Start left / Start right controls immediately (with "Last
  finished: …"), then the suggested-side explanation and today's summary, the reminder state with
  a single delivery warning, the history entry and "Add past feeding".
- An explicit request for the timer (the reminder alarm's Start feeding, the running strip) opens the **Feeding root**: the start controls when idle, the timer while a session runs.
  It never restores a previously open history or edit screen.
- Start and finish a feeding session with a timer.
- Record left breast, right breast, or both; switch sides during a session.
- Record duration for each breast.
- Log a bottle with the amount consumed in mL or US fl oz, an editable date and time, and an optional milk type. Daily counts include both feeding methods. Bottle volume is totaled in mL. Duration averages and next-side suggestions use breastfeeding sessions.
- Log the last bottle again in one tap, from the Feeding tab or Home's feeding sheet. The button names
  the amount and milk type; Undo removes the entry, and a double tap logs once.
- Add optional notes.
- Add a feeding manually after the fact (start time + durations).
- Edit or delete an incorrect record.
- A baby has at most one running timer. Sleep can't start while that baby's feeding runs. Starting a
  feeding ends and saves that baby's running sleep, so a feed is never delayed.
- A running timer must survive the app being closed or killed (state is derived from stored
  timestamps, never from an in-memory counter).

**View feeding history**
- All feeding sessions, chronologically.
- Feeding times and durations.
- Daily totals.
- Interval between consecutive sessions.
- Filter by day or date range.

**Feeding overview**
- The last seven days including today, breastfeeds and bottles together: feeds per day, breastfeeding
  time, bottle volume, and milk types. Breastfeeding time and bottle volume are never combined or
  converted into each other.
- Median and longest time between feeds (start to start), and feeds by day (06:00–22:00) and night.
- The feed count of the same period a week earlier, up to the same time of day; hidden unless that
  period was recorded from its first day.
- Recorded facts only: no targets, ratings, alerts, or suggestions about when or how much to feed.

**Feeding summary**
- Total feeding sessions.
- Total breastfeeding duration.
- Average session duration.
- Most recent feeding time.
- Suggested next side (the side *not* finished last) — informational only.

### FR-04: Breastfeeding alarm and reminders (core feature)

Parents must be able to:
- Configure a reminder interval (measured from the **start** of the last feeding by default;
  configurable to "from end").
- Configure specific daily reminder times.
- Enable or disable reminders.
- Receive phone notifications.
- Receive an audible, alarm-style alert where the platform supports it.
- Snooze an alert.
- Mark a feeding as started directly from the alert.
- Have the next reminder recalculated automatically after a logged feeding (interval mode).
- See the next scheduled reminder on the dashboard.
- Pause reminders temporarily (until a chosen time).
- Set optional daily quiet hours per baby, off by default, with no suggested times.
- Change reminder settings at any time.

Reminder behaviour rules:
- Intervals and times come from the parents' healthcare professional. The app **must not prescribe**
  feeding intervals and ships with **no default interval** — parents must enter one.
- Reminder text must never suggest delaying a feed when the baby shows hunger cues
  (e.g. "Feeding reminder" — not "Not time yet").
- Snoozing creates a one-off alert and **never cancels or shifts** future scheduled reminders.
- Reminders are rescheduled after device reboot, time/time-zone change, and app update.
- If notifications, exact alarms, or full-screen alerts are disabled, or battery optimisation is
  likely to block alarms, the app must clearly inform the parent and link to the relevant setting.

### FR-05: Diaper tracking

Record: wet, dirty, or both; date and time (defaults to now, editable); optional notes.

Display: daily wet count, daily dirty count, historical records. Edit and delete records.

### FR-06: Laryngomalacia symptom journal

Observation categories:
- Noisy breathing / stridor
- Feeding difficulties
- Coughing during feeding
- Choking episodes
- Reflux or vomiting
- Changes in breathing effort
- General behaviour and alertness
- Other

Each observation includes: date and time, category, description, optional photo / audio / video
attachments chosen from the phone's photos or files (stored encrypted; the app doesn't use the
camera or microphone, ADR-0010), optional additional notes.

Observations are viewable chronologically and filterable by category. Edit and delete supported.

The app **must not** diagnose symptoms, score severity, or interpret observations.

### FR-07: Weight and growth tracking

- Record weight, length, head circumference (each optional per entry).
- View historical measurements; edit and delete.
- Display growth charts of the baby's own measurements over time.
- Optional reference curves (WHO Child Growth Standards) — display only, no percentile alerts or
  interpretation. *Data licence must be verified before bundling.*

### FR-08: Sleep tracking

- Start and end a sleep session (timer survives app kill).
- Add / edit sessions manually.
- View sleep duration; daily and weekly history.
- The app must not recommend sleep positions or substitute for safe-sleep guidance.

### FR-09: Backup, restore and export

- Create an **encrypted backup** (password-protected) of all data including attachments, saved to a
  user-chosen location.
- Restore from a backup (replaces current data after confirmation).
- Periodic backup reminder (default weekly, configurable/disable).
- Platform cloud auto-backup (Android Auto Backup, iCloud device backup) must **not** include
  unencrypted health data.
- Export selected records for a date range:
  - **PDF report** for healthcare professionals (feeding, diapers, sleep, growth, symptoms).
  - **CSV** per record type.

> A backup exported on one phone can be restored on another phone. This is a manual, one-way
> hand-over — not sync.

### FR-10: Daily and historical summaries

Daily feeding, diaper and sleep summaries; growth history; symptom history; weekly overview.

### FR-11: Offline operation

All features work without connectivity. The app requests no network permission in the `foss`
flavor.

### FR-12: Safety information

- An emergency information screen reachable in **one tap from every main screen**, available
  offline.
- States that serious breathing difficulty, breathing pauses, or blue/grey lips require immediate
  medical attention.
- One-tap "Call 112" (Germany / EU emergency number) via the system dialer.
- Clearly states the app is **not a medical monitoring device** and does not replace professional
  medical care, and links to the full disclaimer (FR-15).
- Safety copy (DE + EN) must be reviewed by a paediatrician or midwife before release.

### FR-13: App security

- Optional app lock (device biometrics / passcode).
- Database and attachments encrypted at rest; keys in Android Keystore / iOS Keychain.
- Sensitive screens excluded from the recent-apps preview (optional setting).

### FR-14: Onboarding

Shown on first launch only. **Goal: a tired parent reaches Home in under a minute.** Only what is
legally required or needed to show the baby's day is asked up front (revised after the
2026-11-25 UX review):

1. **Welcome** — app name, one-sentence purpose, "works offline, your records stay on this phone".
2. **Disclaimer** — full disclaimer text (FR-15). The parent must actively confirm
   ("I understand") to continue. Not skippable.
3. **Terms of use & privacy notice** — short summary with links to the full texts; the parent
   accepts to continue. Not skippable.
4. **Baby profile** — name and date of birth required; birth weight/length optional and collapsed.

Deferred to the moment they matter (no longer onboarding steps):
- **Notification permission** — requested when the parent first sets up reminders.
- **Crash reports** (Android `play` and iOS only) — opt-in toggle in Settings → Privacy, **off** by
  default; never prompted on first launch.
- **Backup tip** — a dismissible Home card once there is something worth protecting (after 7 days
  of use or the first backup reminder interval), explaining that data lives only on this phone.
  "First use" is app-wide: it is recorded when the main app is first reached after onboarding,
  whatever the start page.

Rules:
- Accepted disclaimer/terms/privacy **versions** and acceptance timestamps are stored locally.
  When a legal text's version increases materially, the parent is asked to review and accept it
  again on next launch.
- Onboarding progress survives process death; interrupting it resumes at the same step.
- The Emergency screen is reachable from onboarding too.
- First completion of onboarding always lands on Home, whatever the start page setting; the start
  page is never asked during onboarding.

### FR-15: Legal texts and About

All legal texts are bundled in the app (available offline) in German and English, rendered from
the same source files as the repository docs (`docs/legal/`).

- **Disclaimer** — states that Little Bloom offers **additional support** for organising everyday
  care; it is **not a medical app or medical device**; it does **not** give medical advice,
  diagnoses or treatment recommendations; and it does **not** replace the paediatrician, midwife or
  other healthcare professionals. Includes the emergency instruction (112).
- **Privacy notice** — what is stored, what can leave the device (exports, opt-in crash reports),
  GDPR rights, how to delete data.
- **Terms of use** — free open-source software provided "as is", intended use, no medical use,
  user responsibilities, liability, governing law.
- **Open-source licences** — list of third-party libraries, fonts and icons with their licences.
- **About** — app version, build flavor, source-code link, contact/issue link.

Accessible from Settings → About & legal. The disclaimer is also linked from the Emergency screen
and Home (small "Not a medical device" link).

### FR-16: What's new (changelog)

- After an app **update** (not on fresh install), if the new version has user-facing changes, show
  a "What's new" sheet once. Dismissable; never blocks recording a feeding.
- Settings → About → What's new shows the full in-app history of all versions.
- Entries are curated, user-friendly, in German and English (separate from the developer
  `CHANGELOG.md`).
- Last-seen version is stored locally.

### FR-24: Start page

Settings → Appearance → **Start page: Home / Feeding** (default Home). Copy: "Used when opening
the app afresh. Returning to the app keeps your place." Two choices only: no "last used" option
and no automatic change based on behaviour.

Routing precedence:
1. Onboarding (resumes its saved step) and legal re-acceptance (with its "Record a feeding first"
   exception, which opens Feeding) come first; the setting cannot bypass them.
2. An active reminder alarm and explicit notification actions win (Start feeding from the alarm
   opens the Feeding root; Snooze/Dismiss return to the interrupted screen).
3. A fresh launch opens the selected tab. Feeding opens its root: start controls, or the timer if a
   feed runs.
4. Returning from the background, or restoring after process death, keeps the current screen.
5. First onboarding completion lands on Home.
6. Changing the setting saves at once and applies on the next fresh launch; it does not navigate
   away from Settings.

### FR-25: Multiple babies (twins or more)

Families with twins or more keep each baby's records apart, in one app, before the first release.

- **Profiles.** Any number of babies, each with name, date of birth, optional birth weight and
  length, a display colour (six choices, shown as an avatar with the initial next to the name —
  colour is never the only cue) and a position in the list. A baby can be **archived** (hidden
  from the switcher, no reminders, data kept and included in backups and exports) or **deleted**
  (the profile and all of its records, media and reminders; strong confirmation: the parent
  types the name; refused while it is the only shown baby — "Delete all data" covers that).
- **Every record belongs to one baby** (feedings, diapers, sleep, measurements, observations
  with attachments, reminder plan and state). Screens, summaries, history and charts only ever
  show the active baby's records.
- **Fast switcher.** With two or more babies, the main tabs' headers show the active baby (colour
  avatar and name; on Home also the age) as a chip; one tap opens a sheet with every baby
  (colour, name, age, a running feed's timer, "Showing now") and "Add baby"; one tap switches.
  With exactly two babies Home also has a one-tap swap button. Sub-screens show whose data it is
  (not tappable). With one baby none of this appears: a single-baby family sees today's UI.
- **Tandem feeding.** Running feed and sleep timers are per baby: starting a feed for one baby
  never stops another's. Home shows one status strip per other baby being fed, naming the baby
  ("Feeding · Mila · Left 7:42"); a strip of another baby switches to that baby and opens the
  timer. The ongoing notification (Android) is per baby and names the baby.
- **Feeding reminders per baby.** Each baby has its own plan and alarms (FR-04 rules apply per
  baby). The alert, notification and in-app alarm screen name the baby ("Feeding reminder ·
  Mila"); Start feeding / Snooze act on that baby only. Archived and deleted babies get no
  reminders.
- **Settings → Babies:** add, edit, reorder (Move up/down), archive / show again, delete.
  With one baby Settings keeps the profile row plus a low-key "Twins or more? Add a baby".
- **Onboarding:** after the baby profile, an optional link "Twins or more? Add another baby"
  saves this baby and starts a blank form for the next one; no extra step for single-baby
  families.
- **Export** lets the parent choose one baby or all babies (one section per baby, titled with the
  name). **Backup** always contains every baby (data version 2); older single-baby backups
  restore into the first baby.
- **Upgrade:** data from before multiple babies is kept and belongs to the existing baby
  (schema migration 1 → 2).

### FR-26: Learning resources (Must)

Settings → Help & learning and the Journal information area open a bundled learning page.
It presents articles, personal parent videos, clinician explanations and established support
communities, with publisher and source-language labels. EN and DE use the same reviewed links;
English sources have translated titles and summaries in DE. Experiences vary; parents are
encouraged to discuss questions with their paediatrician. The introduction, safety note and
resource selection require clinical review before release.

The page works offline. No players, thumbnails, favicons, previews or link checks run inside the
app. The first link opened in an app session requires a browser confirmation naming the
publisher; cancelling does not grant consent. Confirming uses the system browser through
`ExternalActions`, and consent is shared across visits until process restart. Emergency remains
one tap away. Text wraps at 200 %; all targets are at least 48 dp.

Source review: `docs/resources/LARYNGOMALACIA_RESOURCES.md`. Versioned EN/DE JSON is bundled in
Compose resources. CI checks schema consistency and HTTPS links; a weekly external link checker
opens or updates an issue when a link fails. Availability checks are not clinical review.

---

## 5. Main navigation

Five primary sections:

| Tab | Content |
|---|---|
| **Home** | Daily overview, quick recording (feeding, diaper, sleep, observation), running-feed status, emergency access |
| **Feeding** | Timer, history, summary, reminder settings |
| **Symptoms** | Laryngomalacia journal |
| **Growth** | Weight, length, head circumference, sleep history |
| **Settings** | Baby profile, reminders, theme and start page, backup/export, privacy & crash reporting, language, About & legal (disclaimer, terms, privacy notice, licences, what's new) |

## 6. Non-functional requirements

| Area | Requirement |
|---|---|
| Usability | Minimal steps; feeding start ≤ 2 taps; large tap targets (≥ 48 dp); one-handed use |
| Night use | Dim, warm dark "night" theme; no bright flashes; haptic confirmation on save |
| Accessibility | WCAG 2.2 AA contrast; screen reader labels; font scaling up to 200 % |
| Languages | German and English from day one; locale-aware 24 h time and metric units |
| Reliability | Reminders fire on time when OS permissions allow; no data loss on crash/kill |
| Security | Encryption at rest; no network for health data; optional app lock |
| Privacy | GDPR-compliant; crash reporting opt-in and off by default |
| Performance | Cold start < 1.5 s on mid-range device; dashboard renders from local DB instantly |
| Distribution | Google Play (`play`), F-Droid (`foss`), Apple App Store |
| Minimum OS | Android 8.0 (API 26); iOS 17 (alarm-style alerts on iOS 26+ via AlarmKit) |

## 7. Crash reporting

- Firebase Crashlytics in Android `play` flavor and iOS only. None in `foss`.
- **Off by default**; enabled only after explicit opt-in; can be revoked any time.
- No custom keys, logs, or breadcrumbs containing personal or health data. No Firebase Analytics.

## 8. MVP scope

| Feature | Priority |
|---|---|
| Baby profile | Must |
| Home dashboard | Must |
| Breastfeeding tracker | Must |
| Breastfeeding reminders | Must |
| Diaper tracker | Must |
| Symptom journal | Must |
| Emergency information | Must |
| Onboarding | Must |
| Disclaimer, terms, privacy notice, licences | Must |
| What's new | Should |
| Encrypted backup / restore | Must |
| Offline operation | Must (inherent) |
| Sleep tracker | Should |
| Weight & growth tracker | Should |
| Historical summaries | Should |
| PDF / CSV export | Could |
| App lock | Could |

## 9. Future possibilities

- Shared parent access / device-to-device sync (local network, end-to-end encrypted, no server).
- Advanced feeding statistics; customizable reminder profiles.
- Pumping tracking.

None of these may introduce automated medical diagnosis or claims of breathing surveillance.

## 9a. Planned after MVP (from parent research)

Evidence and sources: [research/PARENT_PAIN_POINTS.md](research/PARENT_PAIN_POINTS.md).
All items record facts or show the parents' own doctor's instructions — no interpretation.

### v1.1.x — "Show the doctor what happens at home"

**FR-17: Breathing-episode capture.** One tap (Home, home-screen widget, Android Quick Settings
tile) starts a video or audio recording immediately — no form first. Afterwards, optional
one-tap context chips: *during feeding · asleep · crying · after feeding · on back · on side*.
Saved encrypted into the symptom journal, auto-linked to the running feeding/sleep.

**FR-18: Feed quick-tags.** Optional one-tap tags on a feeding: *paused to breathe · coughed ·
choked · spit-up/reflux · kept upright after*. Never required; never scored.

**FR-19: Visit report.** "Prepare for appointment" builds a timeline since the last visit: weight
trend, feeds per day and durations, wet/dirty diapers, observations with clips playable on the
phone (they don't leave the device), and a "Questions for the doctor" notepad filled during the
week. Exportable as PDF (without media).

### v1.2

**FR-20: Medication log & reminders.** Parents enter what their doctor prescribed (name, dose as
free text, times); log given/skipped; reuses the reminder engine. The app never suggests
medications or doses.

**FR-21: "When to call" card.** Parents write down their own doctor's instructions on when to
call; shown next to the 112 emergency signs. No app-authored medical thresholds.

**FR-22: Faster night logging.** Shipped in 1.1.0: a Home Screen widget with today's feedings,
diapers, sleep and last feeding. It starts a left feeding, right feeding or sleep in one tap without
opening the app, then shows the timer with side switching, pause / resume and stop. The Android
notification and the iOS Live Activity of a running timer offer the same buttons. Still open:
lock-screen controls that start a feeding.

**FR-23: Oximeter reading log** (for families whose doctor prescribed a pulse oximeter).
Intended purpose: **documentation for later review** — the app records what the parent's own
monitor displays; it does not monitor the baby.

- *Snapshot:* "Log reading" → one photo → OCR suggests SpO2 % and pulse → parent confirms/edits →
  saved with optional context chips (asleep · feeding · crying · awake · position).
- *Recording session:* parent starts a session and chooses its length; the phone, on a stand
  pointed at the monitor (never in the cot), reads the display at a fixed interval and stores
  values with timestamps plus periodic verification frames. Session stops automatically at the
  chosen end or when the parent stops it.
- Processing: each captured frame is processed on-device (OCR) into SpO2 % and pulse values with
  timestamps; the app builds the **timeline automatically** — one point per reading, gaps where
  the display was unreadable, session context (start/end, chips) attached.
- Review: the session opens as a timeline/chart (SpO2 and pulse over time, zoomable), linked to
  feedings/sleep that overlapped; parent can correct values or tap a point to see its frame;
  sessions appear in the visit report (FR-19) and are exportable (PDF/CSV).
- *Import:* monitor export files (CSV) where the device provides them.

Hard rules (keep the app a recorder, not a monitor):
- No alerts, alarms, notifications, thresholds, "normal" ranges, colour-coded zones or analysis —
  ever. During a session the screen shows only "Recording · ends at 06:30", not a live readout.
- Unreadable frames are stored as gaps, never guessed. Every OCR value keeps its confidence and a
  frame for verification.
- Clear in-app statement before each session: "This records your monitor's display for later
  review. It does not watch your baby — your monitor's alarms do."
- Session warnings: keep phone charging, screen stays on, phone outside the sleep space.
- Platform: foreground only (iOS does not allow background camera). OCR via Apple Vision (iOS)
  and ML Kit (Android `play` flavor); the `foss` flavor records verification frames + manual entry.
- Before release: regulatory check of the intended-purpose wording (EU MDR / MDCG 2019-11).

### v2

Shared parent access (§9) — the #1 complaint about baby trackers in app reviews.

## 10. Success criteria

- Parents consistently record breastfeeding sessions.
- Configured reminders fire reliably when OS permissions allow.
- Last feeding and next reminder are identifiable at a glance.
- Daily care records are easy to maintain.
- Laryngomalacia observations can be recorded and reviewed.
- All features work without internet.
- Data can be backed up and restored without loss.

## 11. Product philosophy

This product is not intended to replace medical professionals or become a medical monitoring device.
Its purpose is to help parents stay organised, keep consistent records, and feel more confident with
everyday newborn care.

*A small companion for a very important job: taking care of your baby.*
