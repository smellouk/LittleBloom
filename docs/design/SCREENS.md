> **v3 redesign:** shared presentation and large-text rules are in DESIGN_SYSTEM.md and
> REDESIGN_COVERAGE.md. Home puts Quick record before the last-feed overview, with one full-width
> feeding action. Feeding’s detailed summary is collapsed until requested. All screens inherit
> the warm palette, wrapping content-sized headers, consistent form controls and accessible
> navigation. Existing safety wording and business rules remain the source of truth below.

# Little Bloom — Screen Specifications

Companion to `DESIGN_SYSTEM.md` (tokens & components) and `docs/PRD.md` (requirements).
Wireframes are schematic (≈ 360 dp wide phone, EN copy with DE where length matters). `[ ]` =
button, `( )` = chip/toggle, `▣` = icon bubble, `⚠` = warning icon, `✚` = emergency icon.

Global rules for every main tab (Home, Feeding, Symptoms, Growth, Settings):
- Top app bar right-most action = **Emergency** (`LbEmergencyAction`) → Emergency screen in 1 tap.
- Bottom `NavigationBar` with 5 tabs; tab state preserved (each tab its own back stack).
- If a reminder delivery problem exists, exactly one warning per screen: on Home a compact
  qualifier inside the Home reminder card; on Feeding / Reminder settings the full
  `LbPermissionBanner` (the reminder card then shows no second qualifier); never on
  Symptoms/Growth.
- Every save → haptic `Confirm` + snackbar with Undo (where reversible). Corrections (edit/delete)
  are always available on the record itself, independent of the snackbar.
- **Emergency is never locked away:** the app-lock screen and every onboarding / re-acceptance step
  show the Emergency action. The Emergency screen is static and shows no baby data when opened
  from the lock screen or before onboarding is complete.
- App lock (if enabled) is shown before any screen; it does not count toward tap budgets. The
  launcher shortcut / reminder action "Start feeding" records the start timestamp **before** the
  lock is shown (no data is revealed by that), then the lock appears.

Tap budget summary (from a cold app launch):

| Task | Taps | Path |
|---|---|---|
| Start feeding (start page Home, default) | **2** | Home → `[Feeding]` → sheet `[Start left]` / `[Start right]` |
| Start feeding (start page Feeding) | **1** | Feeding root → `[Start left]` / `[Start right]` (pinned, visible at any font scale) |
| Start feeding (launcher) | 1 | Long-press icon → "Start feeding" shortcut (Android shortcut / iOS Home-Screen quick action) |
| Start feeding from reminder | 1 | Notification / alarm action "Start feeding" (Android; iOS see §6) |
| Switch side | 1 | Timer → inactive side button |
| Stop & save feeding | 1 | Timer → `[Stop & save]` |
| Log diaper (now) | **2** | Home → Diaper → `[Wet]`/`[Dirty]`/`[Both]` (saves immediately, §7) |
| Emergency screen | 1 | Any main tab, lock screen, onboarding → top-bar Emergency |
| Call 112 | 2 | Emergency → `[Call 112]` (+ confirm in system dialer) |

---

## 1. Onboarding (PRD FR-14)

**Purpose:** set up the app quickly, make the parent consciously accept the disclaimer and terms,
and enter the baby's name and birth date — without feeling like a legal wall. Four steps since the
2026-11-25 UX review: notification permission is asked when reminders are first set up, the
crash-report opt-in lives only in Settings → Privacy (off by default), and the backup tip is a
later Home card.

**Shell (all steps)** — `LbOnboardingScaffold` (DS §8.15):
- Content-sized header: row 1 = Back (from step 2) · Night toggle ("Turn on/off Night theme") ·
  **Emergency** pill (FR-14); row 2 = "Schritt 2 von 4" / "Step 2 of 4" (wraps); row 3 =
  segmented progress indicator.
- Bottom: pinned, content-sized area with one primary button (min 56 dp, full width, label wraps).
  Body scrolls, inset by the pinned area's measured height. At font scale ≥ 1.5 illustrations
  and decorative heading icons are dropped so the text has the full width.
- **Resume after kill:** the step is kept in preferences; relaunch resumes at the same step.
  Acceptance is only recorded when the step's button is pressed. A stored step from the old
  7-step flow (notifications, crash reports, backup tip) resolves to done: those steps came after
  the profile, which could only be left by saving it.
- Required: steps 2 and 3 can't be skipped (Back goes to the previous step). Step 4 requires name
  and date of birth; birth weight/length are optional.
- Theme: follows system by default; the **Night toggle** in the header switches to Night for the
  whole onboarding (incl. legal reading) and is kept as the app setting afterwards.

| # | Step | Required? | Primary action |
|---|---|---|---|
| 1 | Welcome | — | `[Los geht's / Get started]` |
| 2 | Disclaimer | **Yes, not skippable** | `[Ich verstehe / I understand]` |
| 3 | Terms & privacy summary | **Yes, not skippable** | `[Akzeptieren und weiter / Accept and continue]` |
| 4 | Baby profile | **required** (name + DOB); measurements optional | `[Speichern und loslegen / Save and start]` → Home |

**1 · Welcome** — app name, full-width family illustration from the selected collection, optional Theme chooser, "Track feeds, diapers, sleep, growth and
observations." Second line with `lock` icon: "Works offline; your records stay on this phone."
(Exceptions such as exports are explained in the privacy notice, not here.) Language follows the
system.

**2 · Disclaimer** — renders the **full** bundled disclaimer (`legal/{lang}/disclaimer.md`) inline
with the Legal reader component (§15), under a `favorite` bubble and the title "Additional
support — not a medical app"; the "In an emergency" section is styled as an emergency box.
- The button is enabled immediately (no forced scroll-to-bottom: hostile at night and with screen
  readers); the full text is on the screen, not behind a link.
- Stores `disclaimerAcceptedVersion` + timestamp.

**3 · Terms of use & privacy notice** — first line: "You accept the terms and acknowledge the
privacy notice." Then two summary cards with links `Read terms` / `Read privacy notice` (open the
Legal reader, return to this step):
- Terms: "Free, open source, provided as is" · "Not for medical use" · "Keep a backup of your
  records" · "Phone settings can stop reminders".
- Privacy: "No accounts, no servers" · "Your records stay on this phone unless you export or back
  them up" · "Crash reports only if you turn them on".
- Footer: "You can read both again any time in Settings → About & legal."
- Primary `[Accept and continue]`. Stores `termsAcceptedVersion`, `privacyAcceptedVersion`.
  No checkbox (one clear button is the act of acceptance).

**4 · Baby profile** — "Just a name and date of birth. You can change this later in Settings."
Name (required), date of birth (required, not in the future), then a left-aligned
`+ Add birth measurements (optional)` row that reveals "Birth weight (kg)" (label follows the kg/g
toggle) and "Birth length (cm)". Already filled-in measurements are shown from the start. Inline
validation only after the field was touched or the button pressed. Saving completes onboarding.

Below the form, a low-key text link **"Twins or more? Add another baby"** (`onboarding_add_another_baby`,
PRD FR-25): it validates and saves this baby and starts a blank form for the next one, titled
"Next baby" with "Added: Mila" and the colour picker (preselected with an unused colour). The
primary button then saves the last baby and completes onboarding; tapped on an untouched blank
form it just completes. No extra step for single-baby families: they never need the link.

States: validation errors inline; process death → resume (above); legal file missing/corrupt
(build error, should never ship) → fallback text "The legal text couldn't be loaded. Please
reinstall." and block.

---

## 2. Home

**Purpose:** see the day and record the next thing (2026-11-25 Home review). Feeding controls
live on the Feeding tab; Home has one labelled shortcut into them and never repeats them.

Content hierarchy (top → bottom):
1. **Illustrated cover.** The active baby's collection fills the width of Home and extends behind the system status bar. The clock and system icons stay visible. The toolbar keeps Emergency visible. Families with multiple babies see the shared profile picker in the wordmark position. The illustrated heading shows the baby’s name above “day” (German “heute”), with age on a separate line.
2. **Latest feeding.** The record shows when the last feeding started, time on each side and the finishing side. Tapping it opens the record.
3. **Quick record and reminders.** Five tiles of the same design open the feeding start controls, diaper logging, sleep, weight and note entry. Feeding and sleep are hidden while a feeding runs. At large text sizes they stack. An active sleep session shows its elapsed time and stop action. The reminder row opens Reminder settings and shows the scheduling state and any delivery warning.
4. **Today:** one surface with divider rows Feedings `6` · Diapers `4 wet · 2 dirty` · Sleep
   `9 h 20 min` (or "Nothing recorded"); each opens its history. No feeding total on Home.
5. **Latest weight:** "4.21 kg · Yesterday ›" → Growth; empty: "No weight recorded · Add weight ›"
   → add measurement. Kept outside Today because the value may be older.
6. **Recent observations** (`Journal` link): two rows with category, time and an attachment
   marker; empty: "No observations recorded yet".
7. Housekeeping after the care content: deferred backup tip (PRD FR-14), then a compact What's new
   notice (§14a).
8. Footer link "ⓘ Not a medical device" / "ⓘ Keine medizinische App" → Legal reader (Disclaimer).

No idle feeding panel above the navigation, no "Feeding history" tile (the Feedings row opens it),
no bottom "Emergency information" row (the header action stays). "Last finished" is a factual
memory aid; the suggested-next-side explanation stays on the Feeding tab.

```
┌────────────────────────────────────┐
│ Mila · 5 weeks          ☾  [✚ Emergency]
├────────────────────────────────────┤
│ ┌────────────────────────────────┐ │  ↕ scrolling content
│ │ Last feed started 2 h 10 min  ›│ │
│ │ ago                            │ │
│ │ 11:45 · Left 12 min · Right 8 min
│ │ Last finished: Left            │ │
│ │────────────────────────────────│ │
│ │ ⏰ Next reminder: today 14:30  ›│ │
│ └────────────────────────────────┘ │
│ Record something                   │
│ [Feeding] [Diaper] [Sleep]         │  equal illustrated tiles,
│ [  Weight  ] [   Note   ]          │  three per row
│ Today                              │
│ ┌────────────────────────────────┐ │
│ │ Feedings                   6  ›│ │
│ │ Diapers        4 wet · 2 dirty ›│ │
│ │ Sleep               9 h 20 min ›│ │
│ └────────────────────────────────┘ │
│ ┌────────────────────────────────┐ │
│ │ Latest weight 4.21 kg · Yesterday›│
│ └────────────────────────────────┘ │
│ Recent observations       Journal  │
│ ┌────────────────────────────────┐ │
│ │ Noisy breathing         10:05 ›│ │
│ │ Reflux / vomiting  Tue 24 Nov, 21:40 📎 ›│
│ └────────────────────────────────┘ │
│ [backup tip / What's new, if any]  │
│      ⓘ Not a medical device        │
├────────────────────────────────────┤
│ Home Feeding Journal Growth Settings│
└────────────────────────────────────┘
```

Feed running — Home shows the timer card; a feed of another baby shows as a small status strip
above the navigation:

```
│ ┌────────────────────────────────┐ │
│ │ Previous feed · 11:45         ›│ │
│ │ Left 12 min · Right 8 min      │ │
│ │ Last finished: Left            │ │
│ │────────────────────────────────│ │
│ │ ⏰ Reminder set after this feeding ends ›│
│ └────────────────────────────────┘ │
│ Record something                   │
│ [Diaper] [Weight] [Note]           │  feeding and sleep removed
│ Today …  Latest weight …           │
├────────────────────────────────────┤
│ Feeding · Leo · Left 7:42       ›  │  feeding container, content-sized
├────────────────────────────────────┤
│ Home Feeding Journal Growth Settings│
└────────────────────────────────────┘
```

The strip opens the Feeding timer; switch, pause, notes and stop live there. Paused: "Feeding
paused · 7:42". At 200 % the strip grows ("View timer ›" moves under the status) and Home's
content is inset by its measured height. Screens that show the timer themselves (Home, Feeding tab)
leave the shown baby's strip out; the others show it, except Settings and the pages inside it
(`FeedingBarPlacement.kt`).

First day / empty:

```
│ Mila · 3 days           ☾  [✚ Emergency]
│ ┌────────────────────────────────┐ │
│ │ No feedings recorded yet.      │ │
│ │────────────────────────────────│ │
│ │ ⏰ Reminders not set up · Set up ›│
│ └────────────────────────────────┘ │
│ Record something                   │
│ [Feeding] [Diaper] [Sleep]         │
│ [  Weight  ] [   Note   ]          │
│ Today                              │
│ │ Feedings                   0  ›│ │
│ │ Diapers        0 wet · 0 dirty ›│ │
│ │ Sleep         Nothing recorded ›│ │
│ │ No weight recorded · Add weight›│ │
│ Recent observations                │
│ No observations recorded yet       │
```

No first-day checklist, permission prompt or backup promotion.

States:
| State | Behaviour |
|---|---|
| Empty (first day) | As above: "recorded" wording, zeros shown (not hidden). |
| Loading | Renders from local DB instantly; no spinners. If a query is slow (> 300 ms), show skeleton blocks in `surfaceContainerHigh` (no shimmer animation). |
| Populated | As wireframe. |
| Feeding running | Timer card with side selectors, pause and stop; last-feed card shows "Previous feed · 11:45"; Feeding and Start sleep tiles hidden; Feeding tab shows dot. No strip for this baby. |
| Feeding paused | Timer card says "Paused"; strips elsewhere say "Feeding paused · 7:42". |
| Sleep running | Full-width block "Sleeping · 42 min ›" (opens sleep log) with a separate `[Stop & save sleep]`; the other actions follow in the grid. |
| Reminders off / paused / not set up | One row per the review: "Reminders off ›", "Reminders paused until 06:00 ›", "Reminders not set up · Set up ›" → Reminder settings (no inline buttons on Home). |
| Permission missing | One compact warning inside the last-feed card under the reminder row ("Notifications are off, so it may not show · 2 settings to check `[Check settings]`"). |
| Large font (200 %) | Actions one per row; summary values move under their labels; nothing truncates. |
| Error (DB unreadable / decrypt failed) | Full-screen calm error: "Your data couldn't be opened." `[Try again]` `[Restore from backup]` + Emergency stays reachable. |

Interactions: last-feed text → that feeding's edit screen; reminder row → Reminder settings;
Feedings row → feeding history; Diapers → diaper history; Sleep → sleep log; weight → Growth;
observation → its detail; Journal → Journal tab. Pull-to-refresh not used (data is live).

### 2a. Start page

Settings → Start page (§10) picks the tab a **fresh launch** opens on: Home (default) or Feeding.

| Situation | Behaviour |
|---|---|
| Ordinary fresh launch | Open the selected tab. Feeding opens its root: start controls, or the timer if a feed runs. |
| Return from background | Keep the current screen, scroll position and unsaved work. |
| Restore after process death | The start decision is saved with the navigation state; the restored screen is kept. |
| Reminder alarm / notification action | Shown first, regardless of the setting. Start feeding opens the Feeding root; Snooze/Dismiss return to the interrupted screen. |
| Onboarding incomplete | Resume the saved onboarding step; first completion lands on Home. |
| Legal re-acceptance required | Shown first; "Record a feeding first" opens Feeding. |
| Setting changed | Saved immediately; applies on the next fresh launch; Settings stays open. |

---

### 2b. Baby switcher (PRD FR-25)

Only with **two or more** non-archived babies; with one baby nothing here appears.

- **Profile picker** (`baby_switcher`) shows the active baby’s avatar and name in the shared toolbar. All five tabs use the same control and selection sheet.
- **Sheet** (one tap on the chip): "Switch baby" header with ✕; one 64 dp row per baby in display
  order (`baby_switcher_item_1`, `_2`, …): 40 dp avatar, name, age · "Showing now", a running
  feed's timer ("Feeding · 7:42", feeding colour) or "Sleeping"; ✓ on the active baby. One tap
  switches and closes. Divider, then `+ Add baby` (`baby_add`) → new-baby form, which becomes the
  shown baby once saved.
- On a detail screen, the sheet explains that choosing another baby opens their Home and asks parents to save pending edits first.
- **Running strips:** Home and the Feeding tab show one strip per *other* baby being fed (the shown
  baby's timer is on the screen); other screens show every running feed, the shown baby first. Each
  names the baby: "Feeding · Mila · Left 7:42", "Feeding paused · Leo · 3:10". Tapping another baby's
  strip switches to that baby and opens its timer. Tags: `home_running_strip`, then
  `home_running_strip_2`, …

```
┌────────────────────────────────────┐
│ (M) Mila · 5 weeks ▾   (L)  ☾ [✚]   │   (L) = swap to Leo
├────────────────────────────────────┤
│ …                                  │
├────────────────────────────────────┤
│ Feeding · Mila · Left 7:42  Timer › │
│ Feeding · Leo · Right 2:05  Timer › │
└────────────────────────────────────┘

 Sheet:  Switch baby                ✕
         (M) Mila      5 weeks · Showing now  ✓
         (L) Leo       5 weeks
                       Feeding · 2:05
         ─────────────────────────────
         +  Add baby
```

## 3. Feeding timer (Feeding tab, top section / own screen while running)

**Purpose:** run a breastfeeding session one-handed in the dark, switch sides, stop & save.

Feeding tab layout when **idle** — the place to choose a side:

```
┌────────────────────────────────────┐
│ Feeding                    [✚]     │
├────────────────────────────────────┤
│ ┌ Today ─────────────────────────┐ │
│ │ Sessions 6      Total 1 h 52   │ │
│ │ Average 18 min  Last 11:45     │ │
│ │ Suggested next side: Right     │ │
│ │ Last finished: Left. Just a hint.│
│ └────────────────────────────────┘ │
│ ⚠ Reminders may not ring           │  only if a problem: the ONE warning
│   Notifications are off. [Open settings]
│ [⏰ Next reminder: today 14:30   ›] │  no second qualifier
│ [📈 Feeding overview            ›] │
│ [⏱ Feeding history              ›] │
│ [✎ Add past feeding             ›] │
├────────────────────────────────────┤
│ Last finished: Left                │  PINNED start controls,
│ [ L Start left ] [ R Start right ] │  visible on arrival
│ [Log a bottle] [Log again: 90 mL ] │  repeat: once a bottle exists
├────────────────────────────────────┤
│ nav bar                            │
└────────────────────────────────────┘
```

**Log again** saves a new bottle with the amount and milk type of the latest one, at the current
time, in one tap. The label names what it logs, the snackbar "Bottle saved" offers Undo, and a second
tap within two seconds is ignored. The Home feeding sheet has the same button. From 150 % font scale
it moves from the pinned bar to the top of the scrolling content on the Feeding tab.

In every illustration collection, Home shows the last feeding in a card overlapping the lake illustration. An active session adds the live elapsed time, side selectors, pause or resume and stop with Undo. Home keeps its quick-record shortcuts available during a feed. The Feeding screen opens directly on the timer, with large side buttons, a padded start time, Switch and Pause or Resume, and a full-width Stop & save button. The optional feeding note follows the controls. The shortcut strip also opens the full timer, including another baby’s timer during tandem feeds.

Home's Feeding tile starts from its own sheet and stays on Home. An explicit request to open the
timer (the running strip, the alarm's Start feeding)
always opens this root — never a history or edit screen left open on the tab. When **running**,
the timer screen occupies the tab:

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
| Running | As above. Settings → Appearance → “Keep screen on while feeding” is off by default. When enabled, the screen stays on across tabs while Little Bloom is in the foreground and any baby’s feeding timer is recording. Pausing all feeds, saving the last feed or leaving the app restores normal screen timeout. |
| Paused | Digits in onSurfaceVariant; status chip "Paused"; `[Resume]` replaces `[Pause]`. Paused time not counted. |
| Both sides done | Nothing special; parent may switch back and forth freely. |
| Restored after kill | Computed from timestamps; snackbar not shown (seamless). |
| Long-running timer (> 2 h, a *recording* sanity check, not a feeding threshold) | Neutral inline note "This timer is still recording. You can correct the start or end time after saving." — no alarm, no red, no notification. |
| Stop | Saves **every** session (no minimum), haptic Confirm, navigates to Feeding tab idle with snackbar "Feeding saved · 20 min [Undo]". If interval reminders are on, the reminder card updates to new time. |

Android shows a silent ongoing notification with the baby’s artwork, feeding side and elapsed
time. On iOS, a Live Activity shows the timer on the Lock Screen and on iPhones with Dynamic
Island. Pausing freezes the displayed duration on both platforms. Tapping the notification or
Live Activity opens that baby’s feeding timer. Saving the session clears it. Both offer Pause and
Resume, and sleep has the same notification and Live Activity.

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
- With bottles in the period, the breastfeeding times are labelled as such, and are left out when
  there were only bottles.

### Feeding overview

**Purpose:** the last 7 days of breastfeeds and bottles on one page. Opened from the Feeding tab.

Cards, top to bottom:
1. **Last 7 days, including today** — breastfeeds, time breastfeeding, average, bottles, bottle
   volume. "A week earlier, up to the same time: 44 feeds" appears only if records go back that far.
2. **Day by day** — newest first, one bar per day (DESIGN_SYSTEM §8.19) with its numbers as text.
   A day without records says "No feeds recorded".
3. **Time between feeds** — median and longest, start to start.
4. **Day and night** — feeds from 06:00 to 22:00 and from 22:00 to 06:00.
5. **Milk in bottles** — count and volume per milk type.

The page ends with "Shows recorded feeds only." It never adds targets, judgements, forecasts or a
suggested next time. Empty state: "No feeds recorded in the last 7 days."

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
- Quiet hours: one button picks the start and then the end time, another clears them. Off by default; parents choose the times. The range
  can cross midnight.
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
- **Diaper history** (Home → Today → Diapers row): day list with day headers ("Heute · 4 nass · 2 Stuhl"),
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
4. Photos, videos and audio — added rows with remove (×, 48 dp), then one row of three equal
   tiles `Photo` `Video` `Audio` (icon bubble over a short label, min 72 dp; screen readers hear
   "Choose photo" etc.). They open the system pickers (no permission; the app doesn't use the
   camera or microphone, ADR-0010).
5. Note — optional, collapsed behind "+ Add note" (shown open when the observation has one).
6. `[Save]` sticky at bottom.

- While a picked file is being encrypted, "Saving attachment securely…" with a progress bar shows
  and Save is disabled.
- Info line (compact, dismissible): "Your own notes for you and your doctor. The app doesn’t assess
  them." "Got it" hides it on list and form for the app session (no persisted setting yet).
- No severity sliders, no scores, no colour-coded levels (FR-06).
- States: empty ("No observations yet. You can note anything you'd like to show your doctor." +
  `[Add observation]`); filtered empty ("No observations in this category."); attachment too
  large/failed ("Couldn't save the video. Try a shorter clip." — keep form data); unsaved changes
  on back → dialog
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
- Start/stop from Home tile or here; timer survives kill. Sleep can be paused and resumed. It can't
  start while this baby's feeding runs, and starting a feeding ends and saves it.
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
│  Twins or more? Add a baby     >   │  → Babies (§10a)
│ Reminders                          │
│  Feeding reminders · On        >   │
│ Appearance                         │
│  Theme · Otter Tide · System   >   │  edits this baby’s collection and display mode
│  Start page                    >   │  opens Home / Feeding
│   Home                             │
│   Used when opening the app afresh.│
│   Returning to the app keeps your  │
│   place.                           │
│  Keep screen on while feeding (○)  │
│  Animations                   (●)  │  app, widget, timer notification; DESIGN_SYSTEM.md §5
│  Haptic feedback              (●)  │
│ Data                               │
│  Backup & restore              >   │
│   Save a password-protected copy   │
│  Export                        >   │
│   Create a report to share         │
│  Backup reminder · weekly      >   │
│ Privacy & security                 │
│  App lock                     (○)  │
│  Delete all data               >   │
│  Hide app preview             (●)  │
│  Crash reports (off)          (○)  │  play/iOS only
│ Language · System (Deutsch)    >   │
│ Safety                             │
│  Emergency information         >   │
│ Help & learning                    │
│  Learn about laryngomalacia     >   │
│ About & legal                  >   │
│  Version 1.0.0 (play) · What's new │
└────────────────────────────────────┘
```
- **Babies** (PRD FR-25): with one baby the "Baby" group shows the profile row (`settings_baby`
  → profile) and a low-key "Twins or more? Add a baby" row (`settings_babies`). With two or more
  it becomes a single "Babies" row (`settings_babies`, supporting text "Mila, Leo") → §10a.
- Grouped list, 56 dp rows, switches with text state for screen readers.
- **Start page** (PRD FR-24): dialog with `Home` / `Feeding` radio rows and the same explanation.
  Picking one saves at once and closes the dialog; it applies on the next fresh launch and never
  navigates away from Settings (routing table §2a). Not asked during onboarding.
- "About & legal" → hub (§16). Disclaimer, terms, privacy, licences and What's new all live there.
- Crash reports row absent in `foss`. Turning on shows a short explainer sheet with `[Turn on]`.
- Language: System / Deutsch / English (in-app per-app language on Android 13+ via system; else
  app-level override).
- Privacy: “Show baby’s name on the lock screen” (on by default). Off: Android uses generic
  public notification text, while the alarm screen reveals the name after device unlock; iOS
  notification and AlarmKit titles omit the name. Snooze/start actions still target the same baby.

- Destructive: "Delete all data" at the bottom of **Privacy & security** (matches the path named in
  the bundled privacy notices: Settings → Privacy → Delete all data) → dialog with clear consequence text, a
  "Back up first" link and an error-coloured `[Delete everything]` text button. No type-to-confirm
  (too hard at night); the row's position (bottom of a sub-section, not in the thumb zone) is the
  safeguard.

---

### 10a. Settings → Babies

```
┌────────────────────────────────────┐
│ ← Babies                   [✚]     │
├────────────────────────────────────┤
│ Each baby has their own records and│
│ feeding reminders. Tap a baby to   │
│ edit the profile.                  │
│ (M) Mila                      ⋮    │  babies_row_1 / babies_menu_1
│     5 weeks · Showing now          │
│ (L) Leo                       ⋮    │
│     5 weeks                        │
│ [ + Add baby ]                     │  baby_add
│ Archived                           │
│ Archived babies are hidden from …  │
│ (I) Ida                       ⋮    │  Show again · Delete baby…
└────────────────────────────────────┘
```
- Tap a row → profile form (name, date of birth, measurements, **Colour**: six avatar swatches as
  a radio group with spoken names; offered once there are two babies or when adding).
- ⋮ menu: Edit profile · Move up · Move down · Archive · Delete baby… (error colour). Archived
  rows: Show again · Delete baby….
- **Archive** hides the baby from the switcher and stops its reminders; data stays and is in
  backups and exports. Refused for the last shown baby (snackbar "At least one baby must stay
  shown…").
- **Delete baby…** → dialog "Delete Mila and all of their records?" with the full consequence
  text (profile, all records with photos/audio/video, reminders; other babies unaffected; can't be
  undone; "use Archive instead" to only hide) and a "Type Mila to confirm" field; `[Delete
  permanently]` (error colour) is enabled only when the typed name matches (case-insensitive).
  Unlike "Delete all data" this asks for the name: it removes one baby among others and is easy
  to confuse.
- Export (§11) gets a "Baby" radio group (each baby, "All babies") when there are two or more.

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

- Emergency opens with a single title and close button. The active baby appears as read-only call context. The collapsed “Other medical services” row shows the selected country. Expanding it reveals the national service, where available, and the country selector.
- **Call 112 is pinned at the bottom** (always visible); the guidance text above it scrolls at large
  font scales. Order for screen readers: heading → guidance list → Call button → disclaimer.
- Statement (required by FR-12): "Little Bloom is not a medical device. It can't detect
  emergencies and doesn't replace medical care." + `ⓘ Read the full disclaimer`.
- Call button → system dialer with 112 prefilled; the user presses call. On devices without
  telephony (tablet/iPod) → text "Call 112 from any phone" and the number large.
- Content static, bundled, offline. **DE and EN** copy reviewed by a paediatrician/midwife before
  release (FR-12).
- The pinned 112 call uses the common EU emergency number. The country picker persists the parent’s choice on this device. The default EU entry offers 112 only. Germany additionally offers the non-emergency medical on-call service (116117); France additionally offers SAMU (15). Display language is independent of the country. Sources: [European Commission](https://digital-strategy.ec.europa.eu/en/policies/112), [German medical on-call service](https://www.116117.de/de/englisch.php), [French public service](https://www.service-public.gouv.fr/particuliers/vosdroits/F33954).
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
- Lists only the changed documents. Each card: name, new version, "What changed" summary (the
  document's `changes:` front matter in docs/legal, so legal wording stays out of the code; a
  generic line if missing), `Read full text →` (Legal reader).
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
  a fresh install. Shown once as a **compact non-modal notice on Home** after the care content
  (title, first item, `[Got it]` `[All updates]`) — not a sheet, so Emergency and Start feeding
  stay one tap away and nothing is covered, even at 200 %. Never shown during onboarding/re-acceptance (queued).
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
| Timer running (feeding) | Status strip above the nav ("Feeding · Left · 7:42 — View timer ›") where the timer itself is not on screen (not on Home, the Feeding tab, Settings or its pages), Feeding tab dot, Android ongoing notification | content-sized strip, feeding container |
| Timer running (sleep) | Home "Sleeping · 42 min ›" block with separate `[Stop & save sleep]`, Growth tab dot | full-width block |
| Reminders off | Home: one row "Reminders off ›"; Feeding: reminder card with inline "Turn on" | neutral text |
| Reminders not set up | Home: "Reminders not set up · Set up ›"; Feeding: card with "Set up" | one row on Home |
| Paused | Home: "Reminders paused until 06:00 ›"; Feeding: "Paused until 06:00 · Resume" | |
| Permission missing | Home (one compact qualifier in the last-feed card), Feeding and Reminder settings (full `LbPermissionBanner` only) | one warning per screen |
| Start page = Feeding | Fresh launch opens the Feeding root (start controls / timer); background return keeps the place | §2a |
| Backup overdue (> configured period) | Settings row + one gentle Home notice after the care content (dismissible) | warning-free tonal card |
| Data error | Full screen, with Restore + Emergency | calm copy |
| Legal re-acceptance pending | Before Home on launch (§13) | one-screen accept |
| What's new pending | Inline card on Home (§14a) | dismissible, non-modal |


## 17a. Home Screen widget (PRD FR-22, ADR-0009)

Looks like a music player, in the active baby's theme: artwork at the end, fading into a dark theme
colour behind white text. The artwork follows light and dark mode, and sleep uses the night scene.

| State | Text | Buttons |
|---|---|---|
| Nothing running | Today, then lines with icons: feeds and diapers, sleep, last feed with side | Left, Right, Sleep |
| Feeding | Side and ticking time | Left and Right (current side ringed), Pause, Stop |
| Sleeping | Sleeping and ticking time | Pause, Stop |
| Paused | "Feeding paused" / "Sleep paused", time stands still | Resume instead of Pause |
| No baby | Open Little Bloom to add a baby | none |

- Stop ends and saves. Tapping anywhere else opens the app.
- Buttons are at least 48 dp high on Android. Icons and summary lines that don't fit at large text
  sizes or low heights are left out, in that order of need: counts stay longest.
- No progress bar: a feed has no expected length.

- The running timer's Android notification and iOS Live Activity use the same card. The closed Android
  notification has one line: time, title and Pause / Resume.
- Screen readers hear the title, the elapsed time in words, and each button by what it does; artwork and
  icons are skipped, and the current side is announced as selected.

## 18. Learn about laryngomalacia (FR-26)

Entry: Settings → **Help & learning** → **Learn about laryngomalacia** (`settings_learn`),
or the Journal information area (`journal_learn`). MainScreenScaffold provides Back and the
Emergency action. The Journal link remains available after dismissing its observation notice.

The scrollable page (`learn_screen`) starts with a calm introduction and compact neutral safety
note, followed by Articles, Family experiences, Explained by clinicians, and Support communities.
Rows (`learn_item_<n>`, zero-based across sections) show title, publisher, source language,
optional duration, short summary and an external-browser icon. All text wraps without truncation,
including at 200 %. Rows are at least 48 dp tall; headings have heading semantics and links
announce “Opens in browser”. Colours follow Light, Dark and Night theme tokens.

First link per app process: a modal sheet (`learn_open_confirm`) says “This opens <publisher> in
your browser” with Open browser and Cancel (`learn_open_cancel`). Cancel/back/swipe closes it
without opening or remembering consent. Confirming opens the exact selected bundled URL via
ExternalActions and remembers consent for subsequent Learn links, including after leaving and
returning to the page. A new process asks again. The app itself never fetches anything.

Content comes only from `files/resources/laryngomalacia/{en,de}.json`, parsed with
kotlinx-serialization. English-source titles and summaries are translated in German; the source
language stays visible. A local load error shows a retry action. No medical interpretation,
embedded media, thumbnails or network previews. Resource selection and all safety copy need
clinical review; see the source-review document for limits and rejected candidates.
