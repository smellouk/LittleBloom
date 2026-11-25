# Home page review — Codex, 2026-11-25

Make Home the place to **see the day and record the next thing**. Make Feeding the place to **choose a side and manage a feed**.

I recommend removing Home’s pinned left/right buttons. Starting a feed remains within the PRD’s two-tap limit: **Feeding tab → Start left/right**. Keep a clearly labelled **Start feeding** shortcut on Home for discoverability; it opens the same Feeding start screen.
### Diagnosis
The screenshots show a hierarchy problem, not missing features:
- **Feeding dominates twice.** Home shows a large feeding/reminder card and a large pinned feeding panel. In real-device capture **#9**, the start panel and navigation consume roughly the bottom quarter. In **#10**, the running panel and navigation consume roughly the bottom third.
- **The daily picture arrives too late.** In **#2**, sleep and weight are below the initial viewport. Recent observations are much further down in **#1**. Home reads as a feeding screen with other records attached.
- **History gets the same visual priority as recording.** “Feeding history” occupies one of four large quick-action tiles, although the Feeding tab, last-feeding card, and feedings-today card already lead into feeding information.
- **Empty states consume more space than useful data.** In **#4/#9**, “Reminders not set up” and its separate “Set up” button occupy a substantial block before basic logging actions.
- **At 200%, wrapping works but scanning deteriorates.** In **#6**, the header and feeding/reminder card occupy most of the available content area. Making every component taller preserves text but weakens the overview.
- **The running state puts the past above the present.** **#3/#10** lead with “Previous feeding,” while the current feed is in a separate, oversized bottom panel.
- **Feeding itself repeats warnings.** **#7** says notifications are off in both a full banner and the reminder card.
- **Night mode retains the same visual noise.** **#5** replaces bright colours appropriately, but the many outlined cards and repeated icon bubbles still compete for attention.
The [parent research](docs/research/PARENT_PAIN_POINTS.md) supports prioritising low-friction recording and useful recall. It does not justify adding a breathing score, clinical interpretation, or more warning surfaces. These recommendations are a design assessment, not findings from observing parents using this build.
### Proposed Home
Use this order. The wireframes show content hierarchy, not a requirement to fit everything onto one screen.
| Order | Section | Exact content and actions |
|---|---|---|
| 1 | Compact header | **Mila · 5 weeks**, Night toggle, **Emergency**. Emergency stays visible while scrolling. |
| 2 | Last feeding + reminder | **Last feed started 2 h 10 min ago**; “11:45 · Left 12 min · Right 8 min”; “Last finished: Left.” Separate compact row: **Next reminder · Today 14:30**. Feeding details open that record; reminder row opens Reminder settings. |
| 3 | Record something | **Start feeding**, **Log diaper**, **Start sleep**, **Add observation**. Two columns where labels fit; one column when needed. Start feeding is the primary action; the others use quieter styling. |
| 4 | Today | Three compact, tappable rows: **Feedings — 6**; **Diapers — 4 wet · 2 dirty**; **Sleep — 9 h 20 min**. Each opens its relevant history. |
| 5 | Latest weight | **4.21 kg · Yesterday →**. A separate row, outside “Today,” because the measurement may be older. Opens Growth. |
| 6 | Recent observations | Two rows with category, timestamp, and an attachment indicator when applicable. **Journal →** opens all observations; each row opens the record. |
| 7 | Occasional housekeeping | Deferred backup tip, then a compact dismissible update notice. Both come after the parent’s records and actions. |
| 8 | Footer | Existing **Not a medical device** link. Keep it accessible, but visually secondary. |
| Fixed | Bottom navigation | Home, Feeding, Journal, Growth, Settings. No idle feeding panel above it. |
“Last finished” is a factual memory aid. Keep the **suggested next side** explanation in Feeding; do not make Home prescribe which side to use.
Remove feeding total duration from Home’s daily summary. It remains available in Feeding, alongside average duration and other feeding detail.
For reminders:
- Not configured: **Reminders not set up · Set up →**, in one row.
- Disabled: **Reminders off →**.
- Paused: **Reminders paused until 06:00 →**.
- Delivery problem: one adjacent message, such as **Notifications are off; reminders may not appear. [Check]**. Do not repeat it elsewhere on Home.
- During feeding: show the actual scheduling state. Do not imply a fixed-time reminder is deferred unless that is how it works.
#### Normal state
```text
Mila · 5 weeks              ☾  [Emergency]
Last feed started 2 h 10 min ago        >
11:45 · Left 12 min · Right 8 min
Last finished: Left
----------------------------------------
Next reminder · Today 14:30             >
[ Start feeding ]   [ Log diaper      ]
[ Start sleep   ]   [ Add observation ]
TODAY
Feedings                           6    >
Diapers              4 wet · 2 dirty    >
Sleep                     9 h 20 min    >
Latest weight
4.21 kg · Yesterday                     >
RECENT OBSERVATIONS             Journal >
Noisy breathing · Today 10:05            >
Reflux / vomiting · Yesterday 21:40      >
[Occasional backup / update notice]
          Not a medical device
Home    Feeding    Journal    Growth    Settings
```
#### Feed running
Use a **small persistent status strip above navigation**, not a second timer control panel:
**Feeding · Left · 7:42 — View timer →**
It opens the current timer. Switching, pausing, notes, and stopping live in Feeding. On the Feeding timer screen, hide this strip because the timer is already visible.
Previous feed · Today 11:45              >
Left 12 min · Right 8 min
Reminder after this feed ends           >
                  [example: interval mode]
[ Log diaper ] [ Start sleep ]
[ Add observation          ]
Latest weight / Recent observations ...
                  ↕ scroll
Feeding · Left · 7:42     [View timer >]
Remove the Start feeding tile while a feed runs; do not leave a blank grid cell. If paused, the strip explicitly says **Feeding paused** and shows recorded duration.
If sleep also runs, its action becomes **Sleeping · 42 min**, with a separate **Stop & save sleep** button. Tapping elapsed sleep opens its details; it must not unexpectedly stop recording.
#### First day / empty
Mila · 3 days               ☾  [Emergency]
No feedings recorded yet
Reminders not set up · Set up            >
Feedings                           0    >
Diapers              0 wet · 0 dirty    >
Sleep                Nothing recorded  >
No weight recorded · Add weight         >
RECENT OBSERVATIONS
No observations recorded yet
Use “recorded” consistently: an empty log does not mean the baby has not fed or slept. No first-day checklist, reminder permission prompt, or backup promotion.
### What belongs where
Avoiding duplication should mean avoiding **repeated controls and competing detail**, not removing useful context from Home.
| Item | Home | Owning destination |
| Start left/right | Remove. One “Start feeding” navigation shortcut only. | Feeding: immediately available start controls. |
| Current feed | Small persistent status + View timer. | Feeding: full timer, side selection, switch, pause/resume, stop/save, notes. |
| Last feed | Compact factual summary. | Feeding/history: full record and correction. |
| Feedings today | Count only. | Feeding: total, average, intervals, day/range history. |
| Next reminder | Time/state plus one delivery warning if needed. | Feeding: compact reminder access. Reminder settings: configuration and delivery troubleshooting. |
| Feeding history | Remove dedicated quick-action tile. Count row opens history. | Feeding: labelled History entry and Add past feeding. |
| Emergency | Keep one persistent labelled header action. Remove bottom “Emergency information” row. | Same Emergency destination from every main screen, onboarding, and lock screen. |
| Diapers and sleep | Quick recording + daily summary. | Respective histories provide corrections and detail. |
| Weight | Latest value **with date**. | Growth: measurements, chart, entry, editing. |
| Observations | Add action + two recent entries. | Journal: full list, attachments, editing. |
| Disclaimer | Retain small footer link. | Full text in Legal; safety information in Emergency. |
The idle Feeding screen should lead with its left/right start controls, last-finished-side hint, reminder state, and feeding summary. A delivery problem needs **one full warning**, not the two shown in screenshot #7.
**Critical navigation detail:** tapping Feeding from Home must expose start controls immediately when idle. Restoring a previously visited feeding-history detail would break the two-tap promise. Preserve that detail separately, but make an explicit start request open the Feeding root.
### Default start page
**Add it, with two choices initially: Home and Feeding. Default: Home.**
Home serves parents tracking several kinds of care. Feeding suits someone using the app primarily as a breastfeeding timer and reduces starting to one tap. The costs are another preference and a less consistent entry experience; keep the scope small.
Settings copy:
> **Start page**  
> Home / Feeding  
> Used when opening the app afresh. Returning to the app keeps your place.
Do not ask during onboarding, automatically change it based on behaviour, or add “last used” as a third option.
| Situation | Behaviour |
|---|---|
| Ordinary fresh launch | Open the selected tab. Feeding opens its root, with start controls immediately available. |
| Return from background | Keep the current screen, scroll position, and unsaved work. |
| Restore after OS process death | Restore the existing task when restoration is available; do not treat every process restart as a fresh launch. |
| Explicit shortcut or notification action | Honour the requested destination/action, regardless of preference. |
| Reminder alarm active | Show the alarm experience first. Start feeding opens the timer; Snooze/Dismiss returns to the interrupted screen, or the selected start page if there was none. |
| Onboarding incomplete | Resume the saved onboarding step. The preference cannot bypass it. First completion lands on Home. |
| Updated legal acceptance required | Preserve the existing re-acceptance flow and its “Record a feeding first” exception. The setting cannot bypass acceptance. |
| Feed already running | Respect the selected tab. Feeding shows the timer; Home shows the persistent status strip. Do not silently change the preference. |
| App lock enabled | Preserve existing lock and shortcut behaviour. Apply destination routing after the required gate. Emergency remains reachable. |
| Preference changed | Save immediately; apply on the next fresh opening. Do not navigate away from Settings. |
There is also an implementation dependency: `HomeViewModel` currently initialises `firstUseAt`. Move that responsibility to app-level startup; otherwise someone defaulting to Feeding may never start the deferred backup-tip clock.
### Hierarchy, night use, and accessibility
- **Compress decoration before content.** Reduce repeated bubbles, large corner radii, thick outlines, and card padding. Use one daily-summary surface with dividers instead of four large cards. Keep touch areas large.
- **Use a deliberate reading order:** last-feed elapsed time, next reminder, recording actions, daily totals. Baby age should not compete with the last feed.
- **Keep ordinary recording within thumb reach.** Removing the idle pinned panel frees space. The always-visible Feeding tab guarantees access even after scrolling.
- **At 200%, reflow by available width.** Actions become full-width rows; summary values move below labels; timestamps wrap. Reduce decorative gaps and omit redundant icons. Never shrink text, truncate essential labels, or require horizontal scrolling.
- **Keep the running strip content-sized.** It may grow at 200%; inset scrolling content by its measured height. Avoid fixed-height clipping.
- **Keep Night warm and low luminance**, but measure text, muted metadata, focus indicators, and controls against the PRD’s contrast requirements. Screenshot #5 alone cannot establish compliance.
- **Make state explicit in words.** Running, Paused, Reminders off, and Sleeping cannot rely on colour or dots.
- **Use ≥48 dp targets**, clear focus order, section headings, contextual accessible names, and tabular timer digits. Do not announce every timer tick to screen readers.
- **Avoid evaluation of the baby.** No green “doing well,” diaper targets, feeding grades, or weight warnings derived from these summaries.
### Required documentation changes
The required dashboard data in [PRD FR-02](docs/PRD.md:66) can all remain. The redesign needs these specification changes:
- **FR-02:** distinguish Home’s two-tap feeding entry from Feeding’s one-tap side controls; define compact summary links instead of a dedicated history tile; specify persistent running status.
- **FR-03:** specify that explicit start navigation opens the idle Feeding root and an existing session opens its timer.
- **FR-14:** retain onboarding and deferred permission rules. Clarify app-wide “first use,” preserve the delayed backup tip, and specify first completion → Home.
- **Settings/navigation requirements:** add the start-page preference and the routing rules above.
- **SCREENS §2–§3:** replace Home’s pinned start/running controls, wireframes, state descriptions, and Feeding’s “as Home” reference.
- **SCREENS global tap table:** change Home feeding start from one tap to two; retain one-tap start when Feeding is the selected entry page.
- Update Settings, alarm, re-acceptance, and cross-screen-state sections accordingly, plus affected design-system component guidance.
Also resolve two existing documentation mismatches: §2 says the running feeding card shows “In progress,” while the code and screenshots show **Previous feeding**; backup and update cards currently precede quick actions in code.
### Implementation priorities
| Priority | Work |
| **P0** | Replace Home’s idle start panel with the single feed shortcut; guarantee two-tap start through navigation; add compact running status; retain persistent Emergency; remove duplicate history/emergency rows; compress last feed/reminder, daily summary, and empty states. |
| **P0** | Verify real-device safe areas, scrolling behind fixed elements, 200% EN/DE text, screen readers, Night contrast, and feeding/sleep running together. Verify all PRD-required information remains available. |
| **P1** | Add Start page with routing precedence and restoration tests; move first-use bookkeeping out of Home; consolidate delivery warnings; move housekeeping below care content. |
| **P1** | Test the redesign with parents doing concrete tasks: find the last feed, start one, log a diaper, capture an observation, and recover a running timer one-handed. Measure mistakes and hesitation as well as tap count. |
| **P2** | Refine spacing and copy from those sessions. Revisit action ordering only with evidence; avoid a customisable dashboard initially. |
The first implementation should fix Home’s hierarchy before adding personalisation. A start-page preference is useful, but it should not become the workaround for an overcrowded Home.
