# Little Bloom — Screen Specifications

Companion to `DESIGN_SYSTEM.md` (tokens & components) and `docs/PRD.md` (requirements).
Wireframes are schematic (≈ 360 dp wide phone, EN copy with DE where length matters). `[ ]` =
button, `( )` = chip/toggle, `▣` = icon bubble, `⚠` = warning icon, `✚` = emergency icon.

Global rules for every main tab (Home, Feeding, Symptoms, Growth, Settings):
- Top app bar right-most action = **Emergency** (`LbEmergencyAction`) → Emergency screen in 1 tap.
- Bottom `NavigationBar` with 5 tabs; tab state preserved (each tab its own back stack).
- If a reminder delivery problem exists, `LbPermissionBanner` appears on Home (compact, *below* the
  feeding card) and Feeding / Reminder settings (full), never on Symptoms/Growth.
- Every save → haptic `Confirm` + snackbar with Undo (where reversible). Corrections (edit/delete)
  are always available on the record itself, independent of the snackbar.
- **Emergency is never locked away:** the app-lock screen and every onboarding / re-acceptance step
  show the Emergency action. The Emergency screen is static and shows no baby data when opened
  from the lock screen or before onboarding is complete.
- App lock (if enabled) is shown before any screen; it does not count toward tap budgets. The
  launcher shortcut / reminder action "Start feeding" records the start timestamp **before** the
  lock is shown (no data is revealed by that), then the lock appears.

Tap budget summary (from a cold app launch, landing on Home):

| Task | Taps | Path |
|---|---|---|
| Start feeding | **1** | Home → pinned start bar `[L starten]` / `[R starten]` (visible at any font scale) |
| Start feeding (launcher) | 1 | Long-press icon → "Start feeding" shortcut (Android shortcut / iOS Home-Screen quick action) |
| Start feeding from reminder | 1 | Notification / alarm action "Start feeding" (Android; iOS see §6) |
| Switch side | 1 | Timer → inactive side button |
| Stop & save feeding | 1 | Timer → `[Stop & save]` |
| Log diaper (now) | **2** | Home → Diaper → `[Wet]`/`[Dirty]`/`[Both]` (saves immediately, §7) |
| Emergency screen | 1 | Any main tab, lock screen, onboarding → top-bar Emergency |
| Call 112 | 2 | Emergency → `[Call 112]` (+ confirm in system dialer) |

---

## 1. Onboarding (PRD FR-14)

**Purpose:** set up the app in about a minute, make the parent consciously accept the disclaimer and
terms, set up the profile, optionally allow notifications — without feeling like a legal wall.

**Shell (all steps)** — `LbOnboardingScaffold` (DS §8.15):
- Content-sized header: row 1 = Back (from step 2) · Night toggle · **Emergency** pill (FR-14);
  row 2 = "Schritt 2 von 7" / "Step 2 of 7" (wraps); row 3 = segmented progress indicator.
- Bottom: pinned, content-sized area with one primary button (min 56 dp, full width, label wraps)
  and an optional secondary text button above it. Body scrolls, inset by the pinned area's
  measured height. At font scale ≥ 1.5 illustrations are dropped.
- **Resume after kill:** the step index is kept in preferences; entered profile values are kept as
  an encrypted draft in the database (cleared on completion / "Delete all data"). Relaunch resumes
  at the same step with values restored. Acceptance is only recorded when the step's button is
  pressed.
- Required vs skippable: steps 2 and 3 can't be skipped (Back goes to the previous step). Step 4
  requires name and date of birth; birth weight/length are optional. Steps 5 and 6 can be passed
  without granting/enabling anything. Step 7 is informational.
- Theme: follows system by default; the **Night toggle** in the header switches to Night for the
  whole onboarding (incl. legal reading) and is kept as the app setting afterwards.

| # | Step | Required? | Primary / secondary action |
|---|---|---|---|
| 1 | Welcome | — | `[Los geht's / Get started]` |
| 2 | Disclaimer | **Yes, not skippable** | `[Ich verstehe / I understand]` |
| 3 | Terms & privacy summary | **Yes, not skippable** | `[Akzeptieren und weiter / Accept and continue]` |
| 4 | Baby profile | **required** (name + DOB); measurements optional | `[Weiter / Continue]` |
| 5 | Reminders & notifications | skippable | `[Benachrichtigungen erlauben]` → then `[Weiter]` / `Später` |
| 6 | Crash reports (play + iOS only) | optional, **off** | `[Weiter]` (switch "Absturzberichte senden") |
| 7 | Backup tip | — | `[Fertig / Done]` → Home |

**1 · Welcome** — app name, small in-house illustration, one sentence: "Little Bloom helps you keep
track of feedings, diapers, sleep, growth and your own observations." Second line with `lock`
icon: "Works fully offline. Your records are stored only on this phone — nothing is sent anywhere
unless you choose to export or back up." Language follows the system; a small
"Sprache: Deutsch ▾" text button (48 dp) lets the parent switch EN/DE right here.

**2 · Disclaimer** — renders the **full** bundled disclaimer (`legal/{lang}/disclaimer.md`) inline
with the Legal reader component (§15) — calm intro card on top:

```
┌────────────────────────────────────┐
│ ←   Step 2 of 7  ▰▰▱▱▱▱▱  [✚ Emergency]
├────────────────────────────────────┤
│ ▣ (primaryContainer, `favorite`)   │
│ Additional support —               │  headlineSmall (Nunito)
│ not a medical app                  │
│                                    │
│ Little Bloom helps you organise    │  bodyLarge, rendered from
│ your baby's everyday care…         │  disclaimer.md (front matter
│ • not a medical app and not a      │  stripped; H1 hidden because
│   medical device                   │  the card title replaces it)
│ • does not give medical advice…    │
│ • does not replace your            │
│   paediatrician…                   │
│ ┌ In an emergency ───────────────┐ │  emergencyContainer box
│ │ … call 112 immediately         │ │  (from the "## In an emergency"
│ └────────────────────────────────┘ │   section, styled by the reader)
├────────────────────────────────────┤
│ [          I understand          ] │  pinned
└────────────────────────────────────┘
```
- The button is enabled immediately (no forced scroll-to-bottom: hostile at night and with screen
  readers); the full text is on the screen, not behind a link.
- Tone: friendly, short headline; the emergency box is the only tinted-red element.
- Stores `disclaimerAcceptedVersion` + timestamp.

**3 · Terms of use & privacy notice** — two summary cards, each 3 bullets max, each with
`Volltext lesen / Read full text →` (opens Legal reader, returns to this step):
- Terms: "Free, open-source, provided as is" · "Not for medical use" · "You're responsible for backups
  — reminders can't be guaranteed".
- Privacy: "No accounts, no servers" · "Nothing leaves your phone unless you export or back up" ·
  "Crash reports only if you turn them on".
- Primary `[Accept and continue]`. Stores `termsAcceptedVersion`, `privacyAcceptedVersion`
  (privacy notice is "acknowledged", wording in the button covers both: DE
  "Akzeptieren und weiter").
- No checkbox (one clear button is the act of acceptance).

**4 · Baby profile** — name (required), date of birth (required, not in the future), birth weight
(optional, kg/g toggle), birth length (optional, cm). Inline validation only after the field was
touched or Continue pressed.

**5 · Reminders & notifications** — explains: "Little Bloom can remind you about feedings. You set
the times yourself, as advised by your healthcare team. There is no preset interval."
Sequence:
1. Primary `[Allow notifications]` → OS prompt (Android 13+ `POST_NOTIFICATIONS`; iOS prompt).
2. Android 12+ only, if exact alarms aren't allowed: a second row "Allow exact timing" with
   `[Open settings]` (`SCHEDULE_EXACT_ALARM` screen); on return (`ON_RESUME`) the row updates.
3. Result rows (text + icon, not colour only): "Notifications: allowed ✓ / not allowed",
   "Exact timing: allowed ✓ / not allowed". Wording makes clear this is permission only:
   "Reminders aren't set up yet — you can add your times in Feeding → Reminders."
4. After the first attempt (granted **or** denied) the primary button becomes `[Weiter / Continue]`.
   `Später / Later` is available at any point. **No interval input here.**

**6 · Crash reports** (play flavour + iOS; step absent in `foss`, indicator then shows 6 steps) —
switch **off** by default, label "Send crash reports" / "Absturzberichte senden" (not "anonymous":
Crashlytics uses an installation identifier). Text: what is sent / never sent
(2 bullet lists; "sent" includes device model, OS and app version, error details and a random
installation ID), link "Privacy notice →". `[Continue]` regardless of the switch.

**7 · Backup tip** — `backup` icon, "Your data lives only on this phone", "If you lose or reset your
phone, it's gone — unless you made a backup. Backups are encrypted with a password you choose."
Secondary `Backup reminder: weekly (change in Settings)`. `[Done]` → Home (first-day empty state).
No backup is forced here (no data yet).

States: validation errors inline; permission denied → no nag; process death → resume (above);
language switch on step 1 re-renders all later steps; legal file missing/corrupt (build error,
should never ship) → fallback text "The legal text couldn't be loaded. Please reinstall." and block.

---

## 2. Home

**Purpose:** answer at a glance "when did baby last feed, which side, when's the next reminder",
and start the most common actions in one tap.

Content hierarchy (top → bottom):
1. Top bar: baby name + age ("Mila · 5 Wochen"), Night toggle, Emergency.
2. **Feeding card** (first scrolling content): last feeding ("Started 2 h 10 min ago · 11:45 ·
   L 12 min, R 8 min"), reminder line (schedule state, DS §8.7).
3. What's new card (only once after an update, dismissible, §14a).
4. Compact delivery banner (only if a problem; one line + `[Check]` → Reminder settings).
5. Secondary quick actions (2 × 2): Diaper · Sleep start/stop · Observation · Feeding history.
6. Today stat cards: Feedings today · Diapers (wet/dirty) · Sleep today · Last weight.
7. Recent observations (max 2 rows, "See all" → Symptoms tab).
8. "Emergency information" tonal row (secondary entry).
9. Footer link "ⓘ Not a medical device" / "ⓘ Keine medizinische App" (`bodyMedium`, `primary`,
   min 48 dp target) → Legal reader (Disclaimer). Always present, never hidden by state.
10. **Pinned feeding start bar** (outside the scroll, directly above the nav bar):
    `[L Start left] [R Start right]` with the suggested side marked — always visible on launch,
    at any font scale and with any number of banners (DS §8.3). Becomes running-timer controls
    while a feeding runs.

"Time since last feeding" counts from the **start** of the last feeding, matching the reminder
default; the line says so: "Started 2 h 10 min ago".

```
┌────────────────────────────────────┐
│ Mila · 5 weeks          ☾  [✚ Emergency]
├────────────────────────────────────┤
│ ┌ Feeding ───────────────────────┐ │  ↕ scrolling content
│ │ ▣ Last feeding                 │ │
│ │   Started 2 h 10 min ago       │ │
│ │   11:45 · L 12 min · R 8 min   │ │
│ │ ⏰ Next reminder · 14:30        │ │
│ └────────────────────────────────┘ │
│ ┌──────────────┐┌──────────────┐   │
│ │▣ Diaper      ││▣ Start sleep │   │
│ └──────────────┘└──────────────┘   │
│ ┌──────────────┐┌──────────────┐   │
│ │▣ Observation ││▣ Feeding hist│   │
│ └──────────────┘└──────────────┘   │
│ Today                              │
│ ┌──────────────┐┌──────────────┐   │
│ │Feedings   6  ││Diapers 4 · 2 │   │
│ └──────────────┘└──────────────┘   │
│ ┌──────────────┐┌──────────────┐   │
│ │Sleep 9 h 20  ││Weight 4,21 kg│   │
│ └──────────────┘└──────────────┘   │
│ Recent observations       See all  │
│ ▣ Noisy breathing · 10:05          │
│ [ ✚ Emergency information        ] │
│      ⓘ Not a medical device        │
├────────────────────────────────────┤
│ ┌─────────────┐┌─────────────────┐ │  PINNED start bar
│ │ L Start left││ R Start right   │ │  (min 96 dp, feedingContainer;
│ │             ││   Suggested     │ │   suggested side bordered)
│ └─────────────┘└─────────────────┘ │
├────────────────────────────────────┤
│ Home Feeding Symptoms Growth Option│
└────────────────────────────────────┘
```

States:
| State | Behaviour |
|---|---|
| Empty (first day) | Feeding card: "No feedings recorded yet."; pinned start bar without suggested side. Stats show "0" / "—", not hidden. Observations section hidden. |
| Loading | Renders from local DB instantly; no spinners. If a query is slow (> 300 ms), show skeleton blocks in `surfaceContainerHigh` (no shimmer animation). |
| Populated | As wireframe. |
| Feeding running | Pinned bar becomes running controls: "Feeding · Left · 07:42" + `[Switch to R]` `[Stop]`; tap the bar's text → Feeding timer. Feeding card shows "In progress". Feeding tab shows dot. |
| Sleep running | Sleep tile shows "Sleeping · 0:42 · Stop". Sleep stat shows running total. |
| Reminders off / paused / not set up | Reminder line per `DESIGN_SYSTEM.md §8.7`, with the action inline. |
| Permission missing | Compact banner after the feeding card (the start bar is pinned, so it is unaffected); full details in Reminder settings. The reminder line inside the feeding card still shows the schedule state (next time / off / paused). |
| Error (DB unreadable / decrypt failed) | Full-screen calm error: "Your data couldn't be opened." `[Try again]` `[Restore from backup]` + Emergency stays reachable. |

Interactions: tap feeding card body → Feeding tab; tap stat → detail; pull-to-refresh not used
(data is live).

---

## 3. Feeding timer (Feeding tab, top section / own screen while running)

**Purpose:** run a breastfeeding session one-handed in the dark, switch sides, stop & save.

Feeding tab layout when **idle**: pinned start bar (as Home) + reminder card + summary preview + "History"
entry + "Reminder settings" entry. When **running**, the timer screen occupies the tab:

```
┌────────────────────────────────────┐
│ ← Feeding               ☾ [✚]      │
├────────────────────────────────────┤
│          ● Running · Left          │
│                                    │
│             12:47                  │  ← displayLarge, tnum
│           total time               │
│                                    │
│   Left 9:02          Right 3:45    │
│                                    │
│ ┌───────────────┐┌───────────────┐ │
│ │      L        ││      R        │ │
│ │    Left       ││   Right       │ │
│ │   ACTIVE      ││  Tap to switch│ │
│ └───────────────┘└───────────────┘ │  ≥120 dp tall
│                                    │
│  Started 21:14                     │
│                                    │
│ ─ ─ ─ pinned bottom bar ─ ─ ─ ─ ─  │
│ [ Pause ]                          │
│ [          Stop & save          ]  │
├────────────────────────────────────┤
│ nav bar                            │
└────────────────────────────────────┘
```

States:
| State | Behaviour |
|---|---|
| Running | As above. Screen stays awake **only** if user enables "Keep screen on during feeding" (default off — battery + light). |
| Paused | Digits in onSurfaceVariant; status chip "Paused"; `[Resume]` replaces `[Pause]`. Paused time not counted. |
| Both sides done | Nothing special; parent may switch back and forth freely. |
| Restored after kill | Computed from timestamps; snackbar not shown (seamless). |
| Long-running timer (> 2 h, a *recording* sanity check, not a feeding threshold) | Neutral inline note "This timer is still recording. You can correct the start or end time after saving." — no alarm, no red, no notification. |
| Stop | Saves **every** session (no minimum), haptic Confirm, navigates to Feeding tab idle with snackbar "Feeding saved · 20 min [Undo]". If interval reminders are on, the reminder card updates to new time. |

Notifications: Android shows a low-importance ongoing notification "Feeding · Left · started 21:14"
with actions `Switch side` and `Stop` (silent, no sound/vibration). iOS shows **no** notification
for a running timer in MVP (Time-Sensitive is reserved for reminders; Live Activity is future
scope).

The session records the **last active side** at stop time = "finishing side", used for the
suggested next side.

Manual entry ("Add past feeding", from history FAB): sheet with start date/time, duration per side
(number steppers ±1 min with 48 dp buttons, + direct typing), **finishing side** (`L` / `R` /
`Not sure`; preselected if only one side has a duration), optional note, `[Save]`. Saving a past
feeding recalculates interval reminders only if it is now the latest feeding.

---

## 4. Feeding history & summary

**Purpose:** review sessions, intervals, daily totals; inform the parent's conversation with the
healthcare professional (no judgement).

```
┌────────────────────────────────────┐
│ ← Feeding history         [✚]      │
├────────────────────────────────────┤
│ (Today) (7 days) (Custom…)         │
│ ┌ Summary · Today ───────────────┐ │
│ │ Sessions 6   Total 1 h 52 min  │ │
│ │ Average 18 min  Last 11:45     │ │
│ │ Suggested next side: R  ⓘ      │ │
│ └────────────────────────────────┘ │
│ Today                    6 · 1:52  │
│ ▣ 11:45  L 12 · R 8 min   20 min   │
│          2 h 40 min since previous │
│ ▣ 09:05  R 15 min         15 min   │
│          3 h 10 min since previous │
│ Yesterday                7 · 2:05  │
│ ▣ …                                │
│                  [ + Add past feeding ]
└────────────────────────────────────┘
```

- Filter: chips Today / 7 days / Custom (date-range picker). Day headers show daily total count +
  duration.
- "since previous" = start-to-start interval (label says "since previous start" in a11y text).
- ⓘ next to suggested side → tooltip: "Based on the side not finished last. Just a hint."
  If the last finishing side is unknown, the line is hidden.
- Tap row → edit sheet (times, sides, durations, note, `[Delete]` text button in error colour →
  soft delete + Undo).
- States: empty ("No feedings in this period."), loading (skeleton), error (row-level: "Couldn't
  load. [Retry]"), long lists paginated by day (lazy).

---

## 5. Reminder settings

**Purpose:** configure reminders exactly as instructed by the healthcare professional.

```
┌────────────────────────────────────┐
│ ← Feeding reminders       [✚]      │
├────────────────────────────────────┤
│ ⚠ Reminders may not ring           │
│   Exact alarms are not allowed.    │
│   [ Open settings ]                │
├────────────────────────────────────┤
│ Reminders                    (on)  │
│                                    │
│ Mode                               │
│ ( Interval ) ( Fixed times )       │
│                                    │
│ Interval *                         │
│ [  2  ] h [ 30 ] min               │
│ Use the interval from your         │
│ doctor or midwife.                 │
│ Count from  (Start ●) (End)        │
│                                    │
│ Alert style                        │
│ ( Notification ) ( Alarm )         │
│ Snooze length   [ 10 min ▾ ]       │
│                                    │
│ Pause reminders  [ Until 06:00 ▾ ] │
│                                    │
│ Next reminder: 14:30               │
│ Test reminder  [ Send test ]       │
└────────────────────────────────────┘
```

- **No default interval**: field empty; master switch can't be turned on until a value or a time is
  set (helper text explains why, no error red until user tries to save).
- Fixed-times mode: list of times (24 h) with `[+ Add time]`; each row deletable.
- MVP: **one mode at a time** (Interval *or* Fixed times) for a simpler mental model. *Open question
  for the user* whether combined mode is needed.
- Alert style:
  - **Notification** — high-priority notification with sound (default).
  - **Alarm** — Android: alarm-audio-stream sound + full-screen intent where allowed; if
    full-screen isn't allowed or the phone is unlocked, Android shows a heads-up notification
    with the same actions and the same sound (stated in helper text: "May appear as a
    notification while you're using your phone"). iOS 26+: AlarmKit alarm. iOS 17–25: option
    hidden; helper text "On this iPhone, reminders use notifications".
- Snooze length: 5 / 10 / 15 / 20 min (snooze is one-off, explained in helper text: "Snoozing doesn't
  change later reminders.").
- Pause: until a chosen time (time picker) with presets "1 h", "Until 06:00", "Until tomorrow".
- "Send test" fires a notification in 5 s so parents can verify sound/permissions.
- States: reminders off (fields stay editable so parents can prepare settings before turning on),
  permission missing (banner), paused (chip "Paused until 06:00 · Resume" at top).
- Interval shown as words, never as a clock-like value: "alle 2 Std. 30 Min." / "every 2 h 30 min".

**Scheduling rules (state table — engineering contract):**

| Event | Interval mode | Fixed-times mode |
|---|---|---|
| Feeding started (count from start) | Next = start + interval | unchanged |
| Feeding ended (count from end) | Next = end + interval. While a feeding runs, no interval reminder fires; card shows "After this feeding" | unchanged |
| Past feeding added / latest feeding edited or deleted | Recompute from the (new) latest feeding | unchanged |
| No feeding yet | Card: "Reminder starts after the first recorded feeding" | Next fixed time |
| Snooze | One-off alert at now + snooze; scheduled reminders untouched; if a scheduled one falls inside the snooze window both fire | same |
| Pause until T | Nothing fires before T; at T recompute from the latest feeding. If that instant is already past → **no reminder scheduled** (see below) | Next fixed time after T |
| Reboot / app update / time or time-zone change | Reschedule from stored data (absolute instants for interval; local wall-clock for fixed times) | same |
| Reminder time already in the past after recompute | Not fired retroactively → **no reminder scheduled** state | — (fixed times always have a next one) |
| Mode switched | Cancel all of old mode, schedule new | same |

**"No reminder scheduled"** is an explicit card state whenever reminders are on but no future
alert exists, always with a reason and a recovery: "No reminder scheduled — the next one is set
after the next recorded feeding · Start feeding" (interval, past due after pause/recompute) or
"…no times added · Add time". The dashboard never implies an active schedule just because the
switch is on.


---

## 6. Alarm / full-screen alert

**Purpose:** wake/alert the parent, let them start the feeding or snooze in one tap, without a
blinding screen.

Platform mapping (app-owned UI only where stated):

| Platform / style | Presentation | Actions |
|---|---|---|
| Android, Notification | heads-up notification | `Start feeding · R`, `Snooze` (tap → app alert screen). No suggestion → `Start left`, `Start right`, `Snooze` (Android allows 3 actions) |
| Android, Alarm, locked + FSI allowed | full-screen activity below (app-owned, themed) | all buttons below |
| Android, Alarm, unlocked or FSI denied | heads-up notification, alarm sound | `Start feeding · R`, `Snooze`, `Dismiss` (no suggestion → `Start left`, `Start right`, `Snooze`; dismiss by swipe) |
| iOS 17+, Notification | system notification (Time-Sensitive if allowed) | Category chosen at scheduling time: `Start feeding · R` + `Snooze`, or with no suggestion `Start left` + `Start right` + `Snooze`. Never an invented side |
| iOS 26+, Alarm | AlarmKit system UI (not themeable — Night not guaranteed) | Stop = dismiss; secondary button = **Snooze** (countdown); tapping the alarm opens the app's alert screen with `Start feeding`. Needs a native Swift spike before committing |


```
┌────────────────────────────────────┐
│                                    │
│          Feeding reminder          │  headlineSmall
│               14:30                │  displayMedium tnum
│                                    │
│    Last feeding started 2 h 30 min │
│    ago · Left                      │
│                                    │
│                                    │
│ [        Start feeding         ]   │  primary 72 dp
│ [ Start left ]   [ Start right ]   │  tonal 56 dp
│ [ Snooze 10 min ]   [ Dismiss ]    │  outlined 56 dp
│                                    │
└────────────────────────────────────┘
```

- App-owned alert screen uses the active theme; in Night it is Night (never a white screen).
  System-owned UI (notifications, AlarmKit) follows the OS appearance. Sound/vibration per system;
  volume ramps up over 10 s (gentle wake, Android only).
- "Start feeding" starts the suggested side (labelled: "Start feeding · Right") and opens the timer;
  the explicit L/R buttons are secondary. With **no suggestion** (first feeding / unknown finishing
  side) the primary button is replaced by two equal primary buttons `[Start left]` `[Start right]`.
  Dismiss = stop this alert only.
- Copy: "Feeding reminder" — never "Time to feed!" or "Not time yet".
- Snooze creates a one-off alert; scheduled reminders unchanged (text confirms in snackbar).
- Accessibility: buttons ≥ 56 dp, large text, screen reader reads title + last feeding.
- Notification variant actions: `Start feeding`, `Snooze`, (tap body → app).

---

## 7. Diaper quick-log sheet

**Purpose:** log a diaper in ≤ 2 taps from Home.

Opened from Home "Diaper" tile (tap 1). The sheet shows three large choice buttons that **save
immediately** (tap 2) with time = now:

```
┌────────────────────────────────────┐
│ ───                                │
│ Log diaper              Now · 14:02│
│ ┌──────────┐┌──────────┐┌────────┐ │
│ │ ▣ Wet    ││ ▣ Dirty  ││ ▣ Both │ │  ≥ 88 dp tall
│ └──────────┘└──────────┘└────────┘ │
│ Change time or add a note  ▾       │
│ ─────── (expanded) ───────         │
│ Time  [ 14:02 ]  (Now)(−15)(−30)   │
│ Note  [                        ]   │
│ [ Wet ] [ Dirty ] [ Both ] = save  │
└────────────────────────────────────┘
```

- Tapping Wet/Dirty/Both saves with the time shown, closes the sheet, haptic, snackbar
  "Diaper saved · wet · 14:02 [Undo]" (one action; edit via the record).
- Expanding "Change time or add a note" first lets the parent adjust before tapping a type.
- DE labels: "Nass" / "Stuhl" / "Beides"; title "Windel eintragen". Buttons stack vertically at font
  scale ≥ 1.5.
- **Diaper history** (Home → Diapers stat card): day list with day headers ("Heute · 4 nass · 2 Stuhl"),
  date navigation `‹ Today ›` + date picker, each row → edit sheet (type, time, note, `[Delete]`).
  There is **no combined all-records timeline in MVP**; each record type has its own history
  (Feeding history §4, Diaper history here, Symptoms §8, Growth/Sleep §9).

---

## 8. Symptoms list + add observation

**Purpose:** a neutral journal of laryngomalacia-related observations, easy to show the doctor.

List:
```
┌────────────────────────────────────┐
│ Observations          [Emergency]  │
├────────────────────────────────────┤
│ ⓘ Your own notes for you and your  │  compact, "Got it" dismisses
│   doctor. The app doesn't…  Got it │  (list + form, per app session)
│ [ Category: All ▾ ]                │  opens a sheet: All + 8 categories
│ Today                              │
│ ▣ Noisy breathing          10:05   │
│   "Louder when lying on back…"     │
│   1 audio recording                │
│ ▣ Coughing during feeding  07:30   │
│ Yesterday                          │
│ ▣ …                                │
│                 [ + Add observation ]
└────────────────────────────────────┘
```
Bottom list padding keeps the last row and its menu fully above the FAB (also at 200 %).

Add observation (full screen, not a sheet — longer form, attachments):
1. Description — multiline, **required** (PRD FR-06), any non-empty text; label "What did you
   notice?" (no placeholder-only). Voice input from the keyboard is fine. Save stays enabled;
   pressing it with an empty description shows the inline message "Add a few words".
2. Category — labelled field "Category ▾" opening a sheet with the 8 PRD categories (radio rows,
   56 dp), required. "Noisy breathing" shows "Also called stridor" as supporting text.
3. Date & time — compact pair, defaults now.
4. Photos, videos and audio — `[Take photo]` `[Choose photo]` `[Choose video]` `[Record audio]`;
   rows with remove (×, 48 dp).
5. Note — optional, collapsed behind "+ Add note" (shown open when the observation has one).
6. `[Save]` sticky at bottom.

- While recording audio, a strip is pinned above Save (and above the keyboard):
  "Recording audio · 0:23" + `[Stop and attach]`. Save reads "Stop recording and save" with the
  hint "Save stops the recording and attaches it." If the recording can't be kept, the form stays
  open with the problem message; Save again keeps the observation without audio. The status is a
  polite live region announced once, not every second.
- Info line (compact, dismissible): "Your own notes for you and your doctor. The app doesn’t assess
  them." "Got it" hides it on list and form for the app session (no persisted setting yet).
- No severity sliders, no scores, no colour-coded levels (FR-06).
- States: empty ("No observations yet. You can note anything you'd like to show your doctor." +
  `[Add observation]`); filtered empty ("No observations in this category."); attachment too
  large/failed ("Couldn't save the video. Try a shorter clip." — keep form data); permission
  denied for camera/mic → inline explanation + "Open settings"; unsaved changes on back → dialog
  "Discard this observation?" `[Keep editing]` `[Discard]`.
- Attachment viewer: full screen, Night scrim, delete with confirmation dialog (permanent).
- Observation detail: tap a row → read view (all fields, attachments) with `Edit` (same form,
  prefilled) and `Delete` (soft delete + Undo snackbar; attachments are deleted with the record
  when the snackbar is dismissed).

---

## 9. Growth (measurements + chart) + Sleep

Growth tab with a segmented control at top: `( Growth )( Sleep )` (DE: Wachstum / Schlaf).

### 9a. Growth
```
┌────────────────────────────────────┐
│ Growth                    [✚]      │
├────────────────────────────────────┤
│ ( Growth ●)( Sleep )               │
│ (Weight●)(Length)(Head)            │
│ ┌ chart ─────────────────────────┐ │
│ │ kg                          •  │ │
│ │ 4,5                    •       │ │
│ │ 4,0          •                 │ │
│ │ 3,5  •                         │ │
│ │     02.11  09.11  16.11  23.11 │ │
│ └────────────────────────────────┘ │
│ ( ) Show WHO reference   [Table]   │
│ Measurements                       │
│ ▣ 23.11  4,21 kg · 54 cm · 37 cm   │
│ ▣ 16.11  4,05 kg                   │
│ ▣ Birth  3,45 kg · 50 cm           │
│                  [ + Add measurement ]
└────────────────────────────────────┘
```
- Add measurement sheet: date (default today), weight (kg, 2 decimals or grams toggle), length (cm),
  head circumference (cm); at least one required.
- Tap a measurement → edit sheet (same fields + `[Delete]`, soft delete + Undo).
- Measurement rows: date as headline, then one labelled line each ("Weight: 4.21 kg",
  "Length: 54 cm", "Head circumference: 37 cm"). Metric chips say "Head circumference" in full.
- Chart: the newest point is selected and shown as "23 Nov: 4.21 kg"; tapping the chart selects
  the nearest point. "Show measurements as a table" lists date + value (screen-reader equivalent).
- Differences shown neutrally ("+160 g since 16.11."), no percentiles, no colours for up/down.
- WHO toggle hidden entirely until the data licence is verified (FR-07).
- States: empty ("Add the first measurement to see the chart." — birth values from profile appear
  as first point if entered); single point (chart shows point + table, no line); error.

### 9b. Sleep
```
┌────────────────────────────────────┐
│ ( Growth )( Sleep ●)               │
│ ┌ Sleeping now ──────────────────┐ │
│ │  42 min 10 sec [ Stop & save ] │ │
│ └────────────────────────────────┘ │
│ Today, including this sleep: 9 h 20│
│ (Day)(Week)                        │
│ ▮▮▯▮▮▮▯  week bars (Canvas)        │
│ 14:10–15:30   1 h 20 min           │
│ 11:00–12:15   1 h 15 min           │
│                  [ + Add sleep ]   │
└────────────────────────────────────┘
```
- Page title reads "Sleep" while the Sleep segment is selected. The running timer shows units
  ("42 min 10 sec"); the line below says "Today, including this sleep: …" while one runs. No
  7-day total in this line; the bars and history keep the week.
- Start/stop from Home tile or here; timer survives kill.
- No sleep-position or safe-sleep advice anywhere (FR-08); Settings → About links to the
  healthcare-professional guidance disclaimer.
- Weekly bars: one per day, values labelled; "Show as table" for screen readers.
- Daily totals: a session is **split across calendar days by overlap** (23:10–02:00 adds 50 min to
  day 1 and 2 h to day 2), including a running session; the session itself stays one record.
  Day boundaries use local time; DST days are 23/25 h and totals follow real elapsed time.
- `+ Add sleep` sheet: start date/time, end date/time (end after start, validation inline), note.
  Tap a session → same sheet prefilled + `[Delete]`.

---

## 10. Settings

```
┌────────────────────────────────────┐
│ Settings                  [✚]      │
├────────────────────────────────────┤
│ Baby                               │
│  Mila · born 20.10.2026        >   │
│ Reminders                          │
│  Feeding reminders · every 2 h 30 >│
│ Appearance                         │
│  Theme · Night on schedule     >   │
│  Keep screen on while feeding (○)  │
│  Haptic feedback              (●)  │
│ Data                               │
│  Backup & restore              >   │
│  Export (PDF / CSV)            >   │
│  Backup reminder · weekly      >   │
│ Privacy & security                 │
│  App lock                     (○)  │
│  Delete all data               >   │
│  Hide content in app switcher (●)  │
│  Crash reports (off)          (○)  │  play/iOS only
│ Language · System (Deutsch)    >   │
│ Safety                             │
│  Emergency information         >   │
│ About & legal                  >   │
│  Version 1.0.0 (play) · What's new │
└────────────────────────────────────┘
```
- Grouped list, 56 dp rows, switches with text state for screen readers.
- "About & legal" → hub (§16). Disclaimer, terms, privacy, licences and What's new all live there.
- Crash reports row absent in `foss`. Turning on shows a short explainer sheet with `[Turn on]`.
- Language: System / Deutsch / English (in-app per-app language on Android 13+ via system; else
  app-level override).
- Destructive: "Delete all data" at the bottom of **Privacy & security** (matches the path named in
  the bundled privacy notices: Settings → Privacy → Delete all data) → dialog with clear consequence text, a
  "Back up first" link and an error-coloured `[Delete everything]` text button. No type-to-confirm
  (too hard at night); the row's position (bottom of a sub-section, not in the thumb zone) is the
  safeguard.

---

## 11. Backup / Restore

**Purpose:** never lose data; hand over to a new phone.

Layout, in this order, each with an outcome-led line: **Backup** — "Save a password-protected
copy…" with the primary `[Create backup]` and the reminder choice; **Export** — "Create a report
to share…" with `[Create report]` (the only export entry on this screen); **Restore** — "Replace
the records on this phone using a saved backup…" with a secondary `[Choose backup file]` and,
when available, "Undo last restore".

Backup flow:
1. Screen shows last backup ("Last backup: 18.11., 21:03 · 42 MB" or "Never backed up" in warning
   tone, not red).
2. `[Create backup]` → password sheet: password + repeat, show/hide toggle, strength hint (text, not
   colour only), checkbox-free warning: "Without this password the backup can't be restored. We
   can't recover it." `[Continue]`.
3. System file picker (SAF `CreateDocument` / iOS document picker) for location.
4. Progress (determinate, with "Encrypting… 60 %"); cancellable — cancelling deletes the partial
   file.
5. Success: "Backup saved to Downloads/littlebloom-2026-11-25.lbbackup" + haptic.

Restore flow:
1. `[Choose backup file]` → file picker → the picked backup is shown ("Backup from 18 Nov 2026"
   + file name; the date comes from the file name because the manifest is encrypted, so no baby
   name before the password is checked) → password → **confirmation dialog**: "Replace all
   records?" / "All records on this phone will be replaced by this backup." / the selected
   backup / "You can undo this restore for 7 days." / link "Back up current records first" /
   `[Cancel]` `[Replace data]` (error-colour text). A wrong password keeps the password field and
   its error in view.
2. **Validate first:** the backup is decrypted and checked (format, version, integrity) into a
   staging area *before* anything about current data changes. Wrong password / corrupt / newer
   version stop here with current data untouched.
3. **Active work:** if a feeding or sleep timer runs, the confirmation dialog says so and offers
   `[Stop and save timer]` — restore can't start while a timer runs (the parent decides; nothing
   is stopped silently). Observation drafts live in the encrypted database and are part of the
   snapshot below.
4. **Recovery snapshot:** the app automatically writes an encrypted snapshot of the current data
   (database + attachments) to app-private storage, then swaps the staged database in atomically.
   Any failure before the swap completes → current data unchanged ("Restore didn't complete. Your
   current data is unchanged."). The snapshot is kept for 7 days and offered as
   "Undo last restore" on the Backup screen; then deleted.
5. Success → app restarts into Home. After restore, the app re-checks on *this* phone:
   notification/alarm permissions (banner if missing), reschedules reminders from restored
   settings, and **does not** carry over crash-report consent (stays off until opted in on this
   device) or app lock (re-enable on this device).
States: wrong password ("That password doesn't match this backup. Try again."), corrupted file,
incompatible newer version ("This backup is from a newer app version. Update Little Bloom first."),
storage full.

Export (Could): short warning "This report isn't password-protected. Anyone with the file can read
it." → date range (stacked at large text) + record types checkboxes → format "PDF report – easy
to read" with "Change format" revealing "CSV – spreadsheet file" → one primary `[Create report]`
→ then `[Save]` / `[Share]` (file picker / share sheet). Changing any option drops the created
report; a saved copy is removed from the cache right away, a shared one when the screen closes. PDF contains a header line "Records kept by parents. Not a medical assessment."

---

## 12. Emergency

**Purpose:** in a frightening moment, give the one action that matters, instantly, offline.

Visual distinction: the only screen with an `emergencyContainer` header area and the filled
`emergency` button. No other screen looks like this.

```
┌────────────────────────────────────┐
│ ✕                                  │
│ ████████ emergencyContainer ███████│
│ ✚  Emergency                       │  headlineSmall
│                                    │
│ Call 112 right away if your baby:  │  titleMedium
│  • has serious difficulty breathing│  bodyLarge
│  • has pauses in breathing         │
│  • has blue or grey lips or skin   │
│ ███████████████████████████████████│
│                                    │  ↕ scrolls at large text
│ Little Bloom is not a medical      │
│ device. It can't detect emergencies│
│ and doesn't replace medical care.  │
│ ⓘ Read the full disclaimer   →     │
│ Baby: Mila, born 20.10.2026        │  (hidden from lock screen /
├────────────────────────────────────┤   before onboarding)
│ ┌────────────────────────────────┐ │
│ │ 📞      Call 112               │ │  72 dp, emergency fill,
│ └────────────────────────────────┘ │  PINNED
└────────────────────────────────────┘
```

- Opens as a full-screen dialog/route with close (✕) top-left; Back closes. No bottom nav (focus).
- **Call 112 is pinned at the bottom** (always visible); the guidance text above it scrolls at large
  font scales. Order for screen readers: heading → guidance list → Call button → disclaimer.
- Statement (required by FR-12): "Little Bloom is not a medical device. It can't detect
  emergencies and doesn't replace medical care." + `ⓘ Read the full disclaimer`.
- Call button → system dialer with 112 prefilled; the user presses call. On devices without
  telephony (tablet/iPod) → text "Call 112 from any phone" and the number large.
- Content static, bundled, offline. **DE and EN** copy reviewed by a paediatrician/midwife before
  release (FR-12). Number configurable later for other countries (not MVP; 112 works EU-wide).
- Screen reader: heading → list → button order; button label "Call 112, opens phone app".
- In Night theme: same layout with Night emergency tokens (still clearly red-toned, 4.69:1).
- "Read the full disclaimer" (48 dp text button) → Legal reader (Disclaimer), FR-12/FR-15.
- Also reachable from onboarding (top bar), before a profile exists: then the "Baby:" line is
  omitted.
- No sounds, no vibration, no animation on open.

---

## 13. Legal re-acceptance (PRD FR-14 rules)

**Trigger:** on launch, if the bundled `version` front-matter of disclaimer, terms or privacy is
higher than the stored accepted version. Shown **after** app lock, **before** Home — but never
while a reminder alarm is ringing, and never on top of a running feeding timer (if a timer runs,
show it on the next launch where none runs; the timer remains usable).
**Feeding is never blocked:** a feeding started from the launcher shortcut or a reminder action
starts immediately and opens the timer; re-acceptance is deferred until no timer is running.

**Never blocks feeding:** a secondary `Record a feeding first` / `Erst Stillen eintragen` opens the
Feeding timer (side chooser). The updated texts stay pending and the screen returns when the
timer is stopped. The same deferral applies when launched via shortcut/reminder action. Logging a
feed is never gated behind a legal step; everything else is. The **Emergency action** is in the
header.

```
┌────────────────────────────────────┐
│ Updated texts              [✚]     │
├────────────────────────────────────┤
│ We've updated:                     │
│ ┌────────────────────────────────┐ │
│ │ Privacy notice · version 2     │ │
│ │ What changed: crash reports    │ │  1–3 bullets, curated
│ │ now also list the app build.   │ │  (from What's-new style
│ │ Read full text →               │ │   source, not a diff)
│ └────────────────────────────────┘ │
│                                    │
│ Your records are untouched.        │
├────────────────────────────────────┤
│ Record a feeding first             │  text button
│ [       Accept and continue      ] │
│ Not now — close app                │  text button
└────────────────────────────────────┘
```
- Lists only the changed documents. Each card: name, new version, "What changed" summary (curated
  string resource, DE+EN), `Read full text →` (Legal reader).
- Primary button label matches the combination of changed texts:

| Changed | EN | DE |
|---|---|---|
| Disclaimer only | I understand | Ich habe es verstanden |
| Terms (± privacy) | Accept and continue | Akzeptieren und weiter |
| Privacy only | Got it, continue | Zur Kenntnis genommen, weiter |
| Disclaimer + terms (± privacy) | I understand and accept | Verstanden und akzeptiert |

  A line above the button spells it out, e.g. "By continuing you confirm you've read the
  disclaimer and accept the terms of use".
- "Not now — close app" → closes (Android `finish()`; iOS: return to an info state "Accept the
  updated texts to continue" since apps can't close themselves). Data is never deleted.
- Stores new accepted versions + timestamps.

## 14. What's new (PRD FR-16)

### 14a. Card after update
- Condition: app version > `lastSeenVersion` **and** the new version has a curated entry **and** not
  a fresh install. Shown once as a **non-modal card on Home** after the feeding card (DS §8.18) —
  not a sheet, so Emergency and the pinned feeding start bar stay one tap away and nothing is
  covered, even at 200 %. Never shown during onboarding/re-acceptance (queued).
- Dismiss: `✕` (48) or `[Got it / Alles klar]`. `lastSeenVersion` is stored once the card has been
  dismissed **or** shown on 3 launches, whichever comes first, so it never nags and can't loop.

```
┌ What's new in 1.2 ─────────────── ✕ ┐
│ ▣ Night theme on a schedule         │  icon + titleMedium
│   Switches to Night automatically.  │  bodyMedium
│ ▣ Faster diaper logging             │
│   One tap saves wet, dirty or both. │
│ ▣ Fixes                             │
│   Reminders after a time change.    │
│ All updates →          [ Got it ]   │
└─────────────────────────────────────┘
```
- Max 4 items; each = icon, title (≤ 40 chars EN), one sentence. No marketing tone, no emojis.
- Source: bundled `whatsnew/{lang}.json` (or Markdown) entries keyed by version.

### 14b. Full history (Settings → About & legal → What's new)
- List grouped by version (newest first): header "1.2 · 25.11.2026", bullet items. Uses the Legal
  reader typography. Empty state impossible (1.0 entry "First release").

## 15. Legal document reader

**Purpose:** comfortable, offline reading of `legal/{lang}/{disclaimer|terms|privacy}.md` at 3 am,
at 200 % font scale, in any theme.

Source files (v1, 2026-11-25): disclaimer ≈ 35 lines (~250 words), terms ≈ 65 lines, privacy ≈ 60
lines, with H1/H2 headings, bold, bullet lists, relative links (`disclaimer.md`), one emoji (📞).

```
┌────────────────────────────────────┐
│ ←            [Aa]   [✚ Emergency]  │
│ Privacy notice                     │  title row, wraps
├────────────────────────────────────┤
│ Version 1 · updated 25.11.2026     │  bodyMedium, onSurfaceVariant
│                                    │
│ Short version: Little Bloom keeps  │  bodyLarge
│ all your data on your phone. …     │
│                                    │
│ What the app stores                │  titleLarge (H2), heading()
│ Your baby's profile, feeding, …    │
│                                    │
│ What leaves your device            │
│ • Backup or export. Files are …    │
│ • Crash reports (…)                │
│                                    │
│ ───────────                        │
│ Deutsch | English                  │  language switch for this doc
└────────────────────────────────────┘
```
Rendering rules:
- Header: content-sized `LbOnboardingScaffold`-style header (DS §8.15) — actions row, then the
  document title on its own wrapping row; no fixed-height app bar.
- Front matter parsed (`version`, `updated`) and shown as the meta line; never rendered raw.
- H1 → top-bar title (not repeated in body). H2 → `titleLarge` Nunito with `heading()` semantics.
  H3 → `titleMedium`. Paragraph → `bodyLarge` with line height 1.5× (24/16), paragraph spacing 16 dp.
  Lists → 8 dp item spacing, hanging indent. Bold → Inter 600. No italics-only emphasis.
- **Measure**: max line length ~ 70 characters (`widthIn(max = 600.dp)` centered on tablets).
- Text is selectable (copy for a lawyer/partner).
- Links: relative `*.md` links open the other legal doc in the reader; `https` links open the
  system browser **after** a small "Opens in your browser" sheet (the app itself has no network);
  `tel:` not used in legal docs (the emergency number stays plain text + Emergency action).
- The disclaimer's "In an emergency" section is wrapped in an `emergencyContainer` box (matched by
  a stable anchor, e.g. a `<!-- emergency -->` comment or the H2 id) — the only styling exception.
- Emoji: keep as text glyph; in Night it may look bright → acceptable (tiny), or strip `📞` at render
  and use the `call` icon. *Decision: replace with `call` icon via a small preprocessing rule.*
- 200 % font scale: single column, no fixed heights, headings wrap (hyphenation on for body,
  off for headings). `[Aa]` action is **not** a custom font-size control — it only toggles
  "comfortable reading" (larger line height 1.7×); system font scale is respected anyway.
- Night: background `surface`, text `onSurface` (#BFA083, 8.09:1), links `primary` underlined.
- Implementation: `com.mikepenz:multiplatform-markdown-renderer-m3` (Apache-2.0, CMP Android+iOS),
  themed via its typography/colour parameters; or a ~200-line custom renderer for the small subset
  used (headings, paragraphs, bold, lists, links). Either way the input is the bundled
  `composeResources/files/legal/{en,de}/*.md` (copied from `docs/legal/` at build time).
- States: loading (instant, files are local); missing language → fallback EN with note
  "Diese Seite ist nur auf Englisch verfügbar"; parse error → raw text shown (never blank).

## 16. Settings → About & legal hub (PRD FR-15)

```
┌────────────────────────────────────┐
│ ← About & legal           [✚]      │
├────────────────────────────────────┤
│ ▣ Little Bloom                     │
│   Version 1.2.0 (42) · F-Droid     │  flavor: Google Play / F-Droid / App Store
│ What's new                     >   │  → §14b
│ Legal                              │
│  Disclaimer                    >   │  → §15
│  Terms of use                  >   │
│  Privacy notice                >   │
│  Accepted on 25.11.2026 (v1/v1/v1) │  bodyMedium, informational
│ Open source                        │
│  Open-source licences          >   │  → list
│  Source code (GitHub)          ↗   │  external, confirm sheet
│  Report a problem              ↗   │  external (issue tracker)
│ Little Bloom is free software      │
│ (Apache-2.0).                      │
└────────────────────────────────────┘
```
- Long-press/tap on version copies "1.2.0 (42) play" for bug reports (snackbar "Copied").
- **Open-source licences list**: grouped Libraries / Fonts / Icons. Each row: name, licence short
  name (Apache-2.0, OFL-1.1, MIT …); tap → full licence text in the Legal reader. Generated at build
  time (e.g. `aboutlibraries` Gradle plugin, Apache-2.0, has CMP UI) and must include Inter (OFL-1.1),
  Nunito (OFL-1.1), Material Symbols (Apache-2.0), in-house icons (Apache-2.0).
- External links (source, issues) show a sheet "Opens github.com in your browser" `[Open]`
  `[Cancel]` — consistent with the offline promise; `foss` flavour still allowed (browser does
  the networking, not the app).

---

## 17. Cross-screen states reference

| State | Where shown | Pattern |
|---|---|---|
| Timer running (feeding) | Home pinned bar (running controls), Feeding tab dot, Android ongoing notification | `LbRunningBar` |
| Timer running (sleep) | Home sleep tile, Growth tab dot | tile variant |
| Reminders off | Home + Feeding reminder card | neutral text, inline "Turn on" |
| Reminders not set up | Home + Feeding | "Set up" link |
| Paused | Home + Feeding | "Paused until 06:00 · Resume" |
| Permission missing | Home, Feeding, Reminder settings | `LbPermissionBanner` (warning tokens) |
| Backup overdue (> configured period) | Settings row + one gentle Home card (dismissible for 7 days) | warning-free tonal card |
| Data error | Full screen, with Restore + Emergency | calm copy |
| Legal re-acceptance pending | Before Home on launch (§13) | one-screen accept |
| What's new pending | Inline card on Home (§14a) | dismissible, non-modal |
