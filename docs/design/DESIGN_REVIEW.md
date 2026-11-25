# Little Bloom — Design Review Log

Independent review of `DESIGN_SYSTEM.md` and `SCREENS.md` against `docs/PRD.md`, done with the
**Codex CLI** (`codex exec --sandbox read-only --ephemeral`, non-interactive, read-only). The prompt
asked for a prioritised list (P0 must fix / P1 should fix / P2 nice to have) covering night
usability, accessibility/contrast, tap counts, emotional tone, medical-safety wording, German
localisation, Compose Multiplatform feasibility and consistency.

Process notes:
- The first invocation failed locally before Codex started (`timeout: command not found` — macOS
  has no GNU `timeout`); it was rerun without the wrapper. No Codex output was lost or invented.
- While round 1 was running, the PRD moved to **v1.2** (FR-14 onboarding, FR-15 legal & About,
  FR-16 What's new). Codex reviewed against v1.2, so several round-1 findings overlap with that
  scope update. Both were addressed in the same revision.
- Contrast claims were re-verified by rerunning the contrast script after every colour change
  (`DESIGN_SYSTEM.md`, Appendix A).

Legend: ✅ accepted · ◐ partly accepted · ✗ rejected.

---

## Round 1 — 30 findings (6 × P0, 22 × P1, 2 × P2)

| ID | P | Finding (summary) | Decision | What changed |
|---|---|---|---|---|
| R1-01 | P0 | Onboarding follows old PRD: three disclaimer bullets instead of the full text, no terms/privacy acceptance, no stored versions, no backup tip | ✅ | Onboarding rewritten as 7 steps (SCREENS §1): full disclaimer rendered inline, terms & privacy summary + accept, versions/timestamps stored, backup tip, progress indicator, resume after kill. New §13 re-acceptance. DS header now points to PRD v1.2 |
| R1-02 | P0 | Emergency can be blocked by app lock and onboarding | ✅ | Emergency action on the app-lock screen and every onboarding/re-acceptance step; Emergency screen hides baby data when opened from there (SCREENS global rules, §1, §12) |
| R1-03 | P0 | Feeding start can be pushed below the fold by up to 3 permission banners at 200 % DE | ✅ | Feeding card is always the first Home content; delivery banner on Home is a **compact one-liner placed after** the feeding card, with full details in Reminder settings. Must be verified on 360×640 dp, DE, 200 %, with all problems present (DS §8.3, §8.7; SCREENS §2) |
| R1-04 | P0 | Silently discarding stops under 10 s loses data | ✅ | Every explicitly stopped session is saved; correction via edit/delete (SCREENS §3, DS §8.6) |
| R1-05 | P0 | Night snackbar action `#6E4A1E` on `#BFA083` = 3.22:1, and the pair was missing from the table | ✅ | Reproduced (3.22:1). Night `inversePrimary` → `#4A2C0A` (5.18:1). Added `inversePrimary/inverseSurface` and more real pairings to the script; table regenerated (150 pairs, 0 failures) |
| R1-06 | P0 | `min(fontScale, 1.5)` cap on display text contradicts the 200 % requirement and Android guidance | ✅ | Cap removed. Timer picks the largest base style that still fits after scaling, else wraps hours to their own line; never smaller than at 100 % (DS §3.2) |
| R1-07 | P1 | At large text, the Emergency label and unselected nav labels disappear | ✅ | Emergency label always visible (switch to `MediumTopAppBar` when space runs out). Nav labels always shown and may wrap to 2 lines (DS §8.1, §8.2) |
| R1-08 | P1 | "Each ≥ 50 % width" + 8 dp gap is impossible; no large-text arrangement | ✅ | Equal shares of the remaining width, stack when labels exceed 2 lines, content-driven heights; Pause/Stop in a pinned bottom bar (DS §8.3, §8.6; SCREENS §3) |
| R1-09 | P1 | 48 dp rule unresolved for chips, steppers, ⓘ icons, inline actions | ✅ | Rule added: non-overlapping 48×48 dp hit regions, rows wrap/scroll, verify with Accessibility Scanner (DS §4.2) |
| R1-10 | P1 | Emergency: missing disclaimer link and "doesn't replace care" statement; Call 112 can scroll away; only DE review mentioned | ✅ | Call 112 pinned at the bottom; FR-12 statement and disclaimer link added; DE **and** EN clinical review (SCREENS §12) |
| R1-11 | P1 | About/legal, What's new and Home "Not a medical device" link unspecified | ✅ | New SCREENS §14 (What's new sheet + history), §15 (Legal reader), §16 (About & legal hub); Home + Emergency link; components DS §8.15–8.18 |
| R1-12 | P1 | "Everything stays on this phone" contradicts exports/backups/crash reports | ✅ | Welcome copy scoped: records stored only on this phone, nothing sent unless you export or back up; crash reports explained separately in their own step |
| R1-13 | P1 | Banner *replaces* the reminder card, hiding the schedule | ✅ | Schedule state and delivery capability modelled separately and shown together (DS §8.7); snoozed one-off line added |
| R1-14 | P1 | "Reminders can ring again" overpromises | ✅ | Confirm only what was observed ("Notifications are allowed again"), offer test reminder; checks are alert-style specific; footnote on silent mode/DND (DS §8.7) |
| R1-15 | P1 | Rescheduling rules undefined (reboot, TZ change, from-end during feeding, past entries, pauses, snooze collisions); open questions unresolved | ✅ | Scheduling state table added (SCREENS §5). "Fields editable while off" resolved. *Interval vs fixed times*: decided one mode at a time for MVP (kept as a question for the user, not left undecided) |
| R1-16 | P1 | AlarmKit can't deliver the full custom alarm contract or Night | ✅ | Per-platform mapping table (SCREENS §6): AlarmKit = Stop + Snooze (countdown); tapping opens the app alert screen with Start feeding; Night guaranteed only for app-owned UI; flagged as needing a native Swift spike |
| R1-17 | P1 | Android "Alarm" wrongly tied to full-screen permission | ✅ | Alarm style = alarm-stream sound + FSI where allowed; falls back to heads-up with same sound/actions when unlocked or FSI denied; helper text says so (SCREENS §5, §6) |
| R1-18 | P1 | Running timer as Time-Sensitive iOS notification is unjustified | ✅ | iOS: no notification for a running timer in MVP; Android: low-importance silent ongoing notification (SCREENS §3) |
| R1-19 | P1 | Omitted M3 roles fall back to baseline defaults, not derived values | ✅ | Correct — statement fixed. Added explicit `surfaceVariant`, `surfaceTint` (black in Night to disable tint), `surfaceDim`, `surfaceBright`, `scrim`, *Fixed roles; "every role set explicitly" rule (DS §2.2) |
| R1-20 | P1 | "No bright launch" not feasible as specified; iOS missing | ◐ | Android 12+: `UiModeManager.setApplicationNightMode(YES)` whenever Dark/Night/Night-on-schedule is selected (dark splash any time of day is acceptable). iOS: launch screen follows system appearance — documented limitation + user tip. Schedule resolved synchronously before first Compose frame (DS §11.2). Partly: we can't guarantee iOS |
| R1-21 | P1 | Suggested side lacks input (manual entries) and fallback | ✅ | Finishing side recorded at stop; manual entry has `L / R / Not sure`; no suggestion → no marker, and alarm shows equal L/R buttons (SCREENS §3, §4, §6) |
| R1-22 | P1 | "Still running? Stop now" sounds like feeding advice | ✅ | Reworded to a recording note: "This timer is still recording. You can correct the start or end time after saving." |
| R1-23 | P1 | Assigning sleep to start day makes "Sleep today" wrong | ✅ | Daily totals split by overlap per calendar day incl. running session; DST handled (SCREENS §9b) |
| R1-24 | P1 | Description made optional contrary to FR-06; edit flows for symptoms/growth/sleep missing | ✅ | Description required (any non-empty text, voice input OK). Added observation detail/edit/delete, measurement edit, manual sleep entry/edit (SCREENS §8, §9) |
| R1-25 | P1 | "History" has conflicting destinations; no combined timeline specified | ✅ | Home tile renamed "Feeding history" (PRD quick action). Explicitly no combined timeline in MVP; Diaper history specified (SCREENS §2, §7) |
| R1-26 | P1 | Restore ignores sleep timers/drafts, no atomicity, permissions on new phone | ✅ | Active records saved first; atomic staged restore; post-restore re-check of permissions, reminders rescheduled, crash consent and app lock not carried over (SCREENS §11) |
| R1-27 | P1 | Undo lifetime (indefinite for screen readers) contradicts 10 s soft delete | ✅ | Undo valid exactly as long as the snackbar is shown; platform accessibility timeout honoured; soft delete committed on dismissal; pending soft delete restored after process death; one action per snackbar (DS §8.12) |
| R1-28 | P1 | Live-region timer will spam; merged cards hide actions | ✅ | Timer not a live region, discrete state announcements only; merged text but separate buttons; focus rules for sheets; TalkBack + VoiceOver testing (DS §8.6, §10) |
| R1-29 | P2 | Platform assumptions (CMP 1.8 haptics, `tnum`, hyphenation, fonts) not pinned/verified; per-digit fallback breaks a11y | ✅ | Verification table added (DS §11.3); per-digit fallback replaced by monospaced-digit font fallback. Version pinning itself belongs to the build docs (outside `docs/design/`) |
| R1-30 | P2 | Language choice only in Settings although onboarding has legal acceptance; mixed duration formats; "every 2:30"; du/Sie open | ✅ | Language switch on Welcome step; **du** settled (matches bundled DE legal texts); intervals written as "alle 2 Std. 30 Min."; dates added to next/paused reminders that aren't today |

Nothing was rejected outright in round 1; R1-20 was only partly feasible (iOS launch screen).

---

## Round 2 — 18 findings

Prompt: verify the round-1 resolutions, then review the new FR-14/15/16 surfaces (7-step
onboarding, re-acceptance, What's new, legal reader, About & legal hub, "Not a medical device"
link) against the bundled `docs/legal/{en,de}` texts, with the same lenses as round 1. Codex's
closing line: *"Apart from these findings, the docs are ready for implementation."*

| ID | P | Finding (summary) | Decision | What changed |
|---|---|---|---|---|
| R2-01 | P0 | Feeding start can still fall below the fold: the hero card's own metadata precedes the buttons (R1-03 not really fixed) | ✅ | Feeding start row is now a **pinned bar above the nav bar** on Home (outside the scroll), content padded by its measured height. Becomes running controls during a feeding (DS §8.3; SCREENS §2 wireframe redrawn) |
| R2-02 | P0 | A What's-new `ModalBottomSheet` blocks the one-tap Emergency action | ✅ | What's new is now a **non-modal inline card** on Home. New rule: app-owned modal sheets/dialogs open only by the parent's action, never automatically, and always have an explicit close (DS §8.13, §8.18; SCREENS §14a) |
| R2-03 | P1 | Re-acceptance blocks ordinary launches from logging a feed | ✅ | `Record a feeding first` secondary action on the re-acceptance screen; texts stay pending and return after the timer stops (SCREENS §13). *Legal note for the user below* |
| R2-04 | P1 | Shrinking the timer base style still counteracts font scaling | ✅ | Base style kept; platform scaling applies; when it doesn't fit, the timer reflows into labelled h / min / s rows with one accessible value (DS §3.2) |
| R2-05 | P1 | Onboarding / reader headers have no large-text arrangement | ✅ | Content-sized header: actions row (Back · Night · Emergency), wrapping title/step row, progress row (DS §8.15; SCREENS §1, §15) |
| R2-06 | P1 | Fixed 56/48 dp heights conflict with label wrapping | ✅ | All are **minimum** heights; labels wrap without limit; pinned areas content-sized; scroll inset by measured height |
| R2-07 | P1 | "Undo deletes the just-saved record" would delete an edited record | ✅ | Undo semantics per transaction: create / edit (restore previous values + attachment links) / delete (DS §8.12) |
| R2-08 | P1 | Restore: "pre-restore safety copy" never created; failure could leave a timer stopped | ✅ | Validate backup first → explicit `[Stop and save timer]` choice (restore can't run with a running timer) → automatic encrypted recovery snapshot → atomic swap; "Undo last restore" for 7 days (SCREENS §11) |
| R2-09 | P1 | Reminders can end up unscheduled with no dashboard state | ✅ | Explicit "No reminder scheduled" state with reason + recovery action in DS §8.7 and the SCREENS §5 table |
| R2-10 | P1 | Notification "Start feeding" undefined when there's no suggested side | ✅ | Notification category chosen at scheduling time: with no suggestion it offers `Start left` / `Start right` / `Snooze` — still 1 tap, never an invented side (SCREENS §6) |
| R2-11 | P1 | Onboarding draft (name, DOB, weights) persisted unencrypted in DataStore | ✅ | Only the step index in preferences; profile draft in the encrypted DB, cleared on completion and on "Delete all data" |
| R2-12 | P1 | "Anonymous crash reports" overstates privacy (Crashlytics installation ID) | ✅ (design) / ↗ (legal) | Switch label "Send crash reports" / "Absturzberichte senden"; explainer lists the installation ID. **The bundled privacy notices (`docs/legal/*/privacy.md`, outside this folder) don't mention the installation identifier — handed to the main agent to align** |
| R2-13 | P1 | Permission step has no defined completion | ✅ | Explicit sequence: notifications → (Android 12+) exact alarms via settings with `ON_RESUME` refresh → result rows → button becomes `Continue`; result wording separates permission from "reminders set up" |
| R2-14 | P2 | "Steps 4–7 skippable" contradicts required profile | ✅ | Required/skippable rules stated per step |
| R2-15 | P2 | Night not available during onboarding legal reading | ✅ | Night toggle in the onboarding header, kept as the app setting afterwards |
| R2-16 | P2 | One acknowledgement-only button when disclaimer + terms change | ✅ | Button label + explanatory line per combination of changed documents, EN + DE table (SCREENS §13) |
| R2-17 | P2 | Privacy notices say Settings → Privacy → Delete all data, Settings spec had it under Data | ✅ | "Delete all data" moved to Settings → Privacy & security (design follows the legal text) |
| R2-18 | P2 | Role matrix incomplete; black `surfaceTint` is an overlay, not a disable | ◐ | **Rejected in part:** `onSecondary`, `tertiary`, `onTertiary`, `outlineVariant` were already in DS §2.2 (re-checked). **Accepted:** `surfaceTint` = primary in all themes and tonal elevation disabled via `LocalTonalElevationEnabled provides false`; screenshot verification of rendered colours |

No third round was run (the brief allowed up to two). Remaining items are verification tasks
(device tests listed in DS §11.3 and the 360×640 / DE / 200 % checks), not open design gaps.

---

## Home redesign re-review — 2026-11-25

Prompt: does the implemented Home redesign (owner decisions: Left/Right start only on Feeding,
one "Start feeding" on Home, a running status strip, a Home/Feeding start page) resolve the
diagnosis in `HOME_REVIEW_2026-11-25.md`, and what still confuses a tired parent? Run as
`codex exec --sandbox read-only - --image …` with 7 screenshots (Home normal / running Night /
empty / Night / running 200 % DE, Feeding idle with a delivery problem, Settings start page) and
read access to the code and specs.

Diagnosis verdict: resolved — Feeding dominating twice, history competing with recording, empty
states, duplicated Feeding warnings; partly — daily picture arriving late, 200 % scanning, past
above present while running, Night visual noise. Codex found no P0 and no rule violation in
medical wording, targets, Night contrast (muted ≈ 6.1:1, text ≈ 7.8:1, strip ≈ 8.9:1, outlines
≈ 3.8:1) or DE/EN strings.

| ID | P | Finding (summary) | Decision | What changed |
|---|---|---|---|---|
| H-01 | bug | `openFeedingRequest` stays positive after handling, so a nav host re-entering composition (e.g. after legal re-acceptance) replays an old alarm "Start feeding" | ✅ | App resets the request once the nav host has opened the Feeding root (`onFeedingRequestHandled`) |
| H-02 | P2 | "Last feed started 2 h 10 min ago" wraps "ago" onto its own line | ✅ | Headline uses `titleMedium`; fits one line at 360 dp in EN and DE |
| H-03 | P2 | "Add observation" wraps while neighbours don't, enlarging both lower tiles | ✅ | One column as soon as any label would wrap at half width; secondary tiles compacted to 48 dp (primary Start feeding stays 56 dp), so Today and Latest weight are still on the first screen |
| H-04 | P1 | Daily picture still partly late: big last-feed card and spacing | ◐ | Addressed through H-02/H-03 (Today + weight now above the fold at 100 %). No further cuts: the card is the first question at 3 am |
| H-05 | P1 | At 200 % the header and previous-feed card dominate; only two actions visible | ◐ | Not changed here: the large-font top bar (title moves under the actions) is the shared `LbTopAppBar` behaviour on every tab. Recorded for a design-system pass |
| H-06 | P1 | Bottom navigation labels shrink at 200 % instead of wrapping | ✗ (deferred) | Pre-existing, app-wide `LbNavigationBar` trade-off: M3's bar is fixed height and wrapping breaks words ("Feedi/ng"). Needs a custom bar; out of scope for the Home change. Open item for a design-system pass |
| H-07 | P2 | Night: many similarly outlined surfaces | ✗ | Outlines are the DS rule for tappable surfaces in Night (fill ≈ 1.04:1 against the background, outline ≈ 3.8:1). Already reduced: no icon bubbles, one Today surface instead of four cards, borderless primary action and housekeeping |

---

## Open questions for the user

1. **Settings nav label in German:** "Einstellungen" doesn't fit a 5-item nav bar on a 360 dp
   phone, so the design uses **"Optionen"** (the screen title stays "Einstellungen"). OK, or prefer
   "Mehr"?
2. **Reminder modes:** MVP allows *either* an interval *or* fixed daily times, not both at once.
   Do you need both active together?
3. **Re-acceptance deferral (R2-03):** the design lets a parent record a feeding before accepting
   updated terms (everything else stays gated). Please confirm this is acceptable legally.
4. **Privacy notice wording (R2-12):** add that crash reports include a random installation ID
   (EN + DE). Outside `docs/design/`, so not changed here.
5. **iOS AlarmKit (R1-16):** the alarm-style mapping (Stop + Snooze; Start feeding via opening the
   app) needs a native Swift spike before it's committed.
6. **WHO growth curves:** UI is specified but stays hidden until the data licence is verified
   (PRD FR-07).
