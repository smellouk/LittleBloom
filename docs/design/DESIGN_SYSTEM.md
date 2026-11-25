# Little Bloom — Design System

| | |
|---|---|
| Status | v2 — after Codex review rounds (see `DESIGN_REVIEW.md`) |
| Source of truth for features | `docs/PRD.md` (v1.2) |
| Base | Material 3 (Compose Multiplatform `androidx.compose.material3`) |
| Companion docs | `SCREENS.md` (per-screen specs), `DESIGN_REVIEW.md` (review log) |

---

## 0. Inspiration and what we took from it

Reference: *"Baby Tracker & Parenting App UI Design ✦ Newborn Care Log"* by Sahil Dobariya / Heloxone
Design Studio on Dribbble (shot 26965035). A plain HTTP fetch is blocked by a bot challenge; the
shot **was viewed** through a real browser session on 2026-11-25. Dribbble lists its palette as
`#E1DFE4 #AEACB1 #C4B2CC #9042EE #1D0904 #635B56 #F0A066 #A74B3F`.

**What we took (as inspiration only — no assets, illustrations or layouts are copied):**

- Mood: soft, airy, nurturing. Cool lavender-grey surfaces, one violet accent, a warm peach/apricot
  counter-accent.
- Big rounded cards (≈24 dp radius), pill-shaped filter/type chips with a leading icon bubble.
- "Quick log" pattern: a type selector (Feed / Sleep / Diaper) followed by large segmented choices.
- Timeline rows: circular tinted icon bubble + title + small meta line.
- Generous white space; one bold heading per screen.

**What we deliberately did *not* take, and why:**

| In the shot | Our decision |
|---|---|
| Grey-on-grey inactive chip labels (very low contrast) | Fails WCAG AA; all our labels ≥ 4.5:1 |
| Floating, translucent "glass" bottom bar with 4 items | We need 5 tabs (PRD §5); blur is expensive in CMP and hurts contrast. Use the standard M3 `NavigationBar` |
| Large hero illustration on Home | Wastes the first screen; at 3 am the dashboard must show data. Illustrations only in empty states/onboarding, drawn in-house and released under the project licence |
| Bottle / Solid feed types, ml amounts, "%" insights | Out of MVP scope (breastfeeding only) and drifts toward interpretation |
| Saturated violet `#9042EE` | Too vivid for night use; we use a muted violet `#65499C` (light) and amber in Night |

---

## 1. Design principles

1. **Calm by default.** Low saturation, soft surfaces, no red except for the emergency feature. No
   badges with counts that create pressure ("3 overdue!"), no streaks, no gamification.
2. **Sleep-deprived-proof.** One primary action per screen, big targets (≥ 48 dp, primary actions
   ≥ 56 dp), short labels, undo instead of "Are you sure?" for reversible actions, nothing that
   requires precise gestures (no swipe-only actions, no long-press-only actions).
3. **One hand, one thumb.** Primary actions live in the bottom 60 % of the screen. Destructive actions
   are never in the thumb's resting spot.
4. **Reassuring, neutral voice.** Facts, not judgements: "Last feeding 2 h 10 min ago", never
   "Baby is hungry" or "Too long since last feed". The app **never** diagnoses, scores, interprets,
   or prescribes (PRD FR-04, FR-06, FR-07, FR-08).
5. **Emergency is the only loud thing.** One dedicated red, used *only* for the emergency entry
   point and emergency screen. Form validation and system problems use the neutral/warning styles,
   so the red keeps its meaning.
6. **Never lose data, never surprise.** Every save gives haptic + visual confirmation; every delete
   offers Undo; permission problems are explained in plain words with a direct "Fix" link.
7. **Dark at night means dark.** The Night theme is a first-class theme, not a dark-mode variant: low
   luminance, warm, low blue, no white flashes during transitions or dialogs.

---

## 2. Color

### 2.1 Theme modes

| Mode | When | Notes |
|---|---|---|
| Light | Default during the day | Lavender-tinted neutrals, violet primary, apricot secondary |
| Dark | System dark mode | Standard M3 dark tonal mapping of the same hues |
| Night | Manual toggle, or scheduled (default **off**; user picks e.g. 21:00–07:00), or "follow system dark" replaced by Night | Warm amber/brown, max text luminance Y ≈ 0.38 (vs 0.76 in Dark), no blue-dominant colours |

Settings → Appearance: `System (Light/Dark)` · `Light` · `Dark` · `Night` · `Night on schedule`.
A **moon quick-toggle** sits in the Home and Feeding-timer top app bars so it can be switched
without leaving the feeding flow.

Night rules beyond colour:
- Optional "Dim screen while Night is active" (Android: `WindowManager.LayoutParams.screenBrightness`
  for the activity only; iOS: not available for app windows → omit). Default off.
- Never animate from a light surface to a dark one; theme switch is an instant swap (no crossfade
  through bright frames).
- Alarm/full-screen alert inherits Night if active (no bright full-screen flash).
- Photo/video thumbnails in Night get a 40 % scrim until tapped.

### 2.2 Material 3 role mapping

All values hex sRGB. **Every role is set explicitly** in code — `lightColorScheme()` /
`darkColorScheme()` fill omitted roles with *baseline M3 purple* defaults, not values derived from
ours, which would leak into Night. Additional roles:

| M3 role | Light | Dark | Night |
|---|---|---|---|
| surfaceVariant | `#E6E0E8` | `#36343B` | `#281E18` |
| surfaceTint | = primary | = primary | = primary |
| surfaceDim | `#DED8DD` | `#141218` | `#0D0907` |
| surfaceBright | `#FDF8FC` | `#3B383E` | `#2E231C` |
| scrim | `#000000` | `#000000` | `#000000` |
| *Fixed roles (if exposed by the M3 version used) | = the matching `*Container` / `on*Container` of the same theme | | |

**Tonal elevation is disabled in all themes** (`LocalTonalElevationEnabled provides false` inside
`LittleBloomTheme`): we use explicit `surfaceContainer*` colours instead, so no tint overlay ever
lightens Night surfaces. Verify rendered component colours with screenshot tests.

`outlineVariant` is decorative (dividers) and is **never** the only boundary of an interactive
control; interactive boundaries use `outline` (≥ 3:1).

M3 `error` is used for **form validation only** (text + icon, never a filled red block).

### 2.3 Extended semantic tokens (`LittleBloomColors`)

Each record type has an **accent** (icons, chart lines, 3:1 against surfaces) and a **container /
onContainer** pair (chips, icon bubbles, tinted cards, 4.5:1 text). Colour is never the only cue —
every type also has its own icon and text label.

| Token | Light | Dark | Night |
|---|---|---|---|
| feeding | `#9A3F6A` | `#FFAFD0` | `#D79A9A` |
| feedingContainer / onFeedingContainer | `#FFD8E7` / `#3D0022` | `#7B2852` / `#FFD8E7` | `#3A1F1F` / `#E8BDB8` |
| diaperWet | `#21628A` | `#93CCFA` | `#9FB0A8` |
| diaperWetContainer / on… | `#CCE5FF` / `#001D31` | `#004A6E` / `#CCE5FF` | `#1F2624` / `#C3CFC8` |
| diaperDirty | `#7B5800` | `#EDC14E` | `#C9A76A` |
| diaperDirtyContainer / on… | `#FFE08F` / `#261A00` | `#5C4200` / `#FFE08F` | `#32270F` / `#E0C796` |
| sleep | `#4A5A9C` | `#B8C4FF` | `#B1A2C0` |
| sleepContainer / on… | `#DDE1FF` / `#00164E` | `#324282` / `#DDE1FF` | `#2A2230` / `#D0C3DA` |
| symptom | `#2B6A64` | `#A0D1C9` | `#A7B08A` |
| symptomContainer / on… | `#BCEDE5` / `#00201D` | `#0F504B` / `#BCEDE5` | `#262A17` / `#CBD2AE` |
| growth | `#4A6A2C` | `#B0D391` | `#BFAE7C` |
| growthContainer / on… | `#CCEFAB` / `#0F2000` | `#335117` / `#CCEFAB` | `#2E2814` / `#DCCD9F` |
| **emergency** | `#B71C1C` | `#D32F2F` | `#B83A2C` |
| **onEmergency** | `#FFFFFF` | `#FFFFFF` | `#FFE3DC` |
| emergencyContainer / on… | `#FFE2DE` / `#5F0B0B` | `#5C1414` / `#FFDAD6` | `#3E120D` / `#F4B4A6` |
| warning (permission banners) | `#7A5900` | `#F0C04A` | `#D7AE5A` |
| warningContainer / onWarningContainer | `#FFEFC7` / `#261A00` | `#4A3800` / `#FFEFC7` | `#3A2C0E` / `#E9CB8E` |

Symptom deliberately uses a calm teal, **not** red/orange: logging an observation is a neutral
journal action, not an alarm.

Night record colours are intentionally close to each other (desaturated, warm). In Night, the icon
and label carry the distinction; colour is a secondary hint.

### 2.4 Contrast verification (computed, WCAG 2.x relative-luminance formula)

Computed with a script (sRGB → linear → `L = 0.2126R + 0.7152G + 0.0722B`, ratio
`(L1+0.05)/(L2+0.05)`), not by eye. 150 pairs checked, **0 failures**. Thresholds: 4.5:1 for text,
3:1 for non-text UI (icons, outlines, chart lines; WCAG 1.4.11). Selected key pairs:

| Pair | Light | Dark | Night |
|---|---|---|---|
| onSurface / surface (body text) | 16.27 | 14.35 | 8.09 |
| onSurfaceVariant / surface (secondary text) | 8.91 | 10.91 | 6.36 |
| onSurfaceVariant / surfaceContainerHighest | 7.21 | 7.20 | 5.23 |
| onPrimary / primary (filled button) | 7.03 | 7.72 | 7.95 |
| onPrimaryContainer / primaryContainer | 13.32 | 7.69 | 8.30 |
| primary / surface (text button, link) | 6.70 | 10.91 | 9.22 |
| outline / surface (field border, 3:1) | 4.28 | 5.89 | 3.94 |
| onEmergency / emergency (Call 112 button) | 6.57 | 4.98 | 4.69 |
| emergency / surface (emergency icon/outline, 3:1) | 6.26 | 3.73 | 3.47 |
| onWarningContainer / warningContainer | 14.98 | 9.92 | 8.66 |
| inversePrimary / inverseSurface (snackbar Undo) | 7.73 | 5.43 | 5.18 |
| on{Type}Container / {type}Container (min of 6 types) | 13.26 | 7.08 | 8.89 |
| {type} accent / surface (min of 6 types, 3:1) | 5.90 | 10.85 | 8.31 |

Every pair, per theme, is listed in **Appendix A**.

Re-run the check whenever a token changes (see Appendix A for the method).

---

## 3. Typography

### 3.1 Families (both SIL Open Font License 1.1, Google Fonts)

| Use | Family | Why |
|---|---|---|
| Display, headline, title | **Nunito** (variable, wght 200–1000) | Rounded terminals → soft, friendly; full Latin Extended (ä ö ü ß ẞ) |
| Body, label, all numbers | **Inter** (variable, wght 100–900) | Excellent legibility at small sizes and large font scales; real tabular figures (`tnum`), distinct `1/l/I` |

- Fonts are **bundled** in `composeResources/font/` (no downloadable fonts: the app is offline and the
  F-Droid flavour has no Google Play Services). Ship only the weights used: Nunito 600/700, Inter
  400/500/600 (static instances or one variable file each; budget ≈ 600 KB total).
- Include both OFL licence texts in the About → Open-source licences screen.

### 3.2 Type scale (M3 roles, sp)

| M3 role | Family / weight | Size / line height | Typical use |
|---|---|---|---|
| displayLarge | Inter 500 `tnum` | 64 / 72 | Running feeding/sleep timer (custom: `timerDisplay`) |
| displayMedium | Inter 500 `tnum` | 45 / 52 | Alarm screen "time since last feeding" |
| displaySmall | Nunito 700 | 36 / 44 | Onboarding headings |
| headlineLarge | Nunito 700 | 32 / 40 | — (reserved) |
| headlineMedium | Nunito 700 | 28 / 36 | Screen titles (large top bar) |
| headlineSmall | Nunito 700 | 24 / 32 | Emergency screen headline, dialog titles |
| titleLarge | Nunito 700 | 22 / 28 | Top app bar title, section headers |
| titleMedium | Inter 600 | 16 / 24 | Card titles, list item headlines |
| titleSmall | Inter 600 | 14 / 20 | Sub-section labels |
| bodyLarge | Inter 400 | 16 / 24 | **Default body text** (minimum for reading text) |
| bodyMedium | Inter 400 | 14 / 20 | Meta lines (timestamps, durations) |
| bodySmall | Inter 400 | 12 / 16 | Only for non-essential captions (chart axis labels) |
| labelLarge | Inter 600 | 16 / 24 | Buttons (bumped from M3's 14 for night readability) |
| labelMedium | Inter 500 | 12 / 16 | Nav bar labels, chips |
| labelSmall | Inter 500 | 11 / 16 | Chart ticks only |

Rules:
- All numbers that change while visible (timers, counters, durations, times in lists) use
  `fontFeatureSettings = "tnum"` so digits don't jitter. Verify on iOS (Skia paragraph supports
  OpenType features) on a device before release; fallback is a monospaced-digit font, **not**
  per-digit boxes (which would fragment the accessible value).
- Times are always **24 h** in both locales (`HH:mm`); durations as `1 h 05 min` / `1 Std. 05 Min.`
  in prose and `1:05:12` on timers.
- No ALL CAPS (hurts German readability and screen readers); sentence case everywhere.
- Font scaling: honour the platform scale up to **200 %** with **no app-imposed cap** (Android 14+
  applies its own non-linear curve to large text; iOS Dynamic Type likewise). Layouts reflow
  (stack instead of truncate).
- Timer digits are the one place where width can run out (`1:05:12` at 64 sp × 2). The base style
  stays `displayLarge` and is scaled by the platform like any other text (on Android 14+ the
  system's own non-linear curve applies to sp automatically). The app never shrinks the base style
  in response to a larger font scale. If the scaled value doesn't fit the width, the timer
  **reflows into labelled rows** (`BoxWithConstraints`): `1 h` / `05 min` / `12 s` — each row
  same size, units in `titleLarge`. The accessible value stays one node ("1 Stunde 5 Minuten 12
  Sekunden").
- Never `maxLines = 1` + ellipsis on anything essential (labels, buttons, banner text). Allowed only
  for user-entered notes previews.

---

## 4. Shape, spacing, elevation

### 4.1 Shape (M3 `Shapes`)

| Token | Radius | Use |
|---|---|---|
| extraSmall | 8 dp | Text fields, small tags |
| small | 12 dp | Chips, snackbars |
| medium | 16 dp | List cards, timeline row containers |
| large | 24 dp | Stat cards, quick-action tiles, sheets (top corners) |
| extraLarge | 32 dp | Feeding timer side buttons, dialogs |
| full | 50 % | Icon bubbles, FAB, pills, nav indicator |

### 4.2 Spacing — 4 dp grid

`space1=4  space2=8  space3=12  space4=16  space5=20  space6=24  space8=32  space10=40  space12=48`

- Screen horizontal padding: 16 dp (compact), 24 dp (medium width ≥ 600 dp).
- Gap between cards: 12 dp. Card inner padding: 16 dp.
- Min touch target: **48 × 48 dp** for everything; **56 dp** height for primary buttons; **≥ 96 dp**
  height for the feeding side buttons and the Home "Start feeding" buttons.
- Spacing between adjacent targets ≥ 8 dp (reduces mis-taps when exhausted).
- Compact controls (filter chips, time-shortcut chips, ⓘ icons, steppers, attachment remove ×,
  "Show as table" toggle) each get a **visible or invisible 48 × 48 dp hit region that does not
  overlap a neighbour's**. Chip rows scroll horizontally or wrap (`FlowRow`); never shrink hit areas
  to fit. Verify hit bounds with the Android layout inspector / Accessibility Scanner.

### 4.3 Elevation

Flat, tonal design. Use M3 tonal surfaces (`surfaceContainer*`), not shadows:

| Level | Surface | Use |
|---|---|---|
| 0 | surface | Screen background |
| 1 | surfaceContainerLow | Cards on Home, lists |
| 2 | surfaceContainer | Bottom nav, bottom sheets |
| 3 | surfaceContainerHigh | Dialogs, menus |
| — | Shadow only on FAB (3 dp) | |

In Night, shadows are disabled entirely (invisible and add rendering cost).

---

## 5. Motion

| Token | Duration | Easing | Use |
|---|---|---|---|
| short | 150 ms | Emphasized decelerate | Ripples, chip selection, check marks |
| medium | 250 ms | Emphasized | Sheets, expanding cards |
| long | 350 ms | Emphasized | Screen transitions (fade-through) |

- **Reduced motion respected**: read the platform setting (Android
  `Settings.Global.ANIMATOR_DURATION_SCALE == 0` or `TRANSITION_ANIMATION_SCALE == 0`; iOS
  `UIAccessibility.isReduceMotionEnabled`) via an `expect/actual` and expose it as
  `LocalReducedMotion`. When true: transitions become instant cross-fades ≤ 100 ms or none; no
  pulsing, no scale effects, no chart draw-in animation.
- Running timer: digits update once per second, **no pulsing ring, no blinking colon**. A small
  static "Running" chip with a dot is enough.
- No auto-playing animation anywhere in Night.

## 6. Haptics

| Event | Haptic | Notes |
|---|---|---|
| Record saved (feeding stop, diaper, symptom, growth) | `HapticFeedbackType.Confirm` | PRD night requirement |
| Feeding/sleep started, side switched | `HapticFeedbackType.ToggleOn` / `SegmentTick` | |
| Delete (before Undo) | `HapticFeedbackType.Reject` | Light, not alarming |
| Long-press / drag | `LongPress` | |

Uses Compose `LocalHapticFeedback` (the extended `HapticFeedbackType` set is available in common
code from Compose Multiplatform 1.8; on older versions use an `expect/actual`). Respect the system
haptics setting; app toggle in Settings → Accessibility (default on). Haptics are always paired
with a visual confirmation — never the only feedback.

---

## 7. Iconography

**Set: Material Symbols Rounded** (Google, **Apache-2.0**), weight 400, grade 0, optical size 24,
**fill 0** for unselected / **fill 1** for selected nav items. Rounded matches Nunito.

- Import only the used icons as Compose `ImageVector`s (convert the SVGs into
  `composeResources/drawable/` or generate `ImageVector` code). Do not depend on
  `material-icons-extended` (huge and frozen at the old Material Icons set).
- Gaps in the set (dirty diaper) are drawn in-house on the same 24 dp grid / 2 dp stroke / rounded
  caps, licensed Apache-2.0 with the project. No third-party baby illustrations.
- Icon-only buttons always have a `contentDescription`; icons inside labelled buttons are decorative
  (`contentDescription = null`).

| Concept | Icon (Material Symbols name) |
|---|---|
| Feeding / breastfeeding | `breastfeeding` |
| Left / right side | Text glyphs **"L" / "R"** in a circle (same letters in DE *Links/Rechts* and EN) |
| Diaper (generic) | `baby_changing_station` |
| Diaper wet | `water_drop` |
| Diaper dirty | in-house `diaper_dirty` (simple circle-cluster glyph) |
| Sleep | `bedtime` |
| Symptom observation | `air` (breathing) — journal context; not a medical glyph |
| Growth | `monitor_weight` (weight), `straighten` (length), `face` (head circ.), `show_chart` (chart) |
| Emergency | `emergency` (star of life) + `call` for the dial button |
| Reminder | `alarm`; off: `alarm_off`; paused: `pause_circle` |
| Permission problem | `warning` (in warning colour — not error red) |
| Timer | `timer`; stop `stop_circle`; switch side `swap_horiz` |
| Attachments | `photo_camera`, `mic`, `videocam`, `attach_file` |
| Night mode toggle | `dark_mode` / `light_mode` |
| Disclaimer link, info | `info` |
| Legal / about | `gavel` (terms), `shield` (privacy), `code` (source), `new_releases` (What's new) |
| Backup / restore | `backup`, `settings_backup_restore`, `lock` (encrypted) |
| Nav: Home / Feeding / Symptoms / Growth / Settings | `home` / `breastfeeding` / `air` / `monitor_weight` / `settings` |

---

## 8. Components

All sizes in dp. "Night:" notes only where behaviour differs from Dark.

### 8.1 Top app bar (all main tabs)

- `TopAppBar` (small, start-aligned title) on every main tab, Home included. Height 64.
- **Trailing actions (fixed order, every main tab):** `[Night toggle]` (Home + Feeding only)
  `[Emergency]`. The emergency action is always the right-most item → one tap from every main
  screen (PRD FR-12).
- **Emergency action**: `FilledTonalButton`-style pill, 48 high, `emergencyContainer` background,
  `onEmergencyContainer` icon `emergency` + label "Notfall" / "Emergency". The **label is always
  visible**. When title + actions don't fit on one row (large font scale, long DE titles), the
  screen switches to `MediumTopAppBar` (title on its own row below the actions), so the emergency
  pill keeps its label. `contentDescription` "Notfall-Informationen" / "Emergency information".
- Uses the container (not the saturated red) to stay calm on every screen; the full red appears
  only on the Emergency screen itself.

### 8.2 Bottom navigation

- M3 `NavigationBar`, 5 items, `surfaceContainer`. **Labels always shown** on every item. Height
  80 at 100 %, grows with content (labels may wrap to 2 lines; centred). Known limit: at 200 %
  a 5-item bar on a 360 dp phone gives each label ~72 dp; the short labels below fit on 2 lines at
  24 sp. The current screen's full title is always shown in the top bar at full scale.
- Labels (short keys, separate from screen titles):

| Key | EN | DE |
|---|---|---|
| nav_home | Home | Start |
| nav_feeding | Feeding | Stillen |
| nav_symptoms | Symptoms | Symptome |
| nav_growth | Growth | Wachstum |
| nav_settings | Settings | Optionen *(screen title: "Einstellungen")* |

  "Einstellungen" (≈ 84 dp at 12 sp) does not fit a 72 dp slot on a 360 dp phone, hence the
  shorter nav label "Optionen" (open question for the user, see `DESIGN_REVIEW.md`).
- Feeding tab shows a small dot badge (no number) while a feeding timer runs; Growth tab shows the
  dot while a sleep session runs (sleep lives under Growth per PRD §5).

### 8.3 Recording actions (Home) and the feeding start row (Feeding)

Home is for seeing the day and recording; the Feeding tab owns side choice and the timer
(2026-11-25 Home review, PRD FR-02).

1. **Home "Record something"** — `Start feeding` (primary: `feedingContainer` fill, no border) ·
   `Log diaper` · `Start sleep` · `Add observation` (quiet: `surfaceContainerLow`, 1 dp `outline`,
   24 dp icon in `onSurfaceVariant`, no icon bubble). `medium` shape, min 56 high for the
   primary and 48 for the others; two equal columns with an 8 dp gap only when every label fits
   on one line at half width, otherwise one column (always at font scale ≥ 1.5). A lone last tile takes the full width (never a blank cell).
   Start feeding navigates to the Feeding root (2 taps to a feed) and is hidden while one runs.
   Running sleep becomes a full-width block "Sleeping · 42 min ›" with a separate
   `[Stop & save sleep]` (`LbSecondaryButton`).
2. **Feeding start row** (Feeding tab only) — two large buttons side by side, each ≥ 96 high,
   `large` shape: `[ L  Start left ]  [ R  Start right ]`, `feedingContainer`, with the neutral
   "Last finished: Left" line above. Pinned bottom bar directly above the navigation bar,
   content-sized, visible on arrival at any font scale. While a feeding runs the same area holds
   the timer controls (8.6).
3. **Running status strip** (Home only) — content-sized strip above the navigation,
   `feedingContainer`: "Feeding · Left · 7:42" (`titleMedium`, tabular figures) + "View timer ›";
   "Feeding paused · 7:42" when paused. One tap target (≥ 56 dp) to the timer; no switch/stop
   controls. At font scale ≥ 1.5 "View timer" moves under the status. Not announced per tick.

### 8.4 Stat card

- `large` shape, `surfaceContainerLow`, padding 16, min height 88.
- Layout: icon bubble (32) + label (`bodyMedium`, onSurfaceVariant) on top; value (`titleLarge`
  Inter 600 `tnum`, onSurface) below; optional meta line (`bodyMedium`).
- Examples: "Stillmahlzeiten heute · **6**", "Windeln heute · **4 nass · 2 Stuhl**",
  "Schlaf heute · **9 h 20 min**", "Letztes Gewicht · **4,21 kg** · vor 3 Tagen".
- Tappable (whole card) → relevant detail screen. Semantics: merged, read as one sentence.
- 2-column grid on compact width; 1 column when font scale ≥ 1.3 or width < 360.

### 8.5 Timeline row

- Height ≥ 64 (grows with text). Leading 40 icon bubble in `{type}Container`; headline
  (`titleMedium`), supporting line (`bodyMedium`, onSurfaceVariant), trailing time `HH:mm`
  (`bodyMedium tnum`).
- Feeding: "Stillen · L 12 min, R 8 min" / meta "Abstand zur vorherigen: 2 h 40 min".
- Tap → edit sheet. Overflow `more_vert` (48) → Edit / Delete. No swipe-only actions; swipe to delete
  may be added *in addition* with Undo.
- Day headers: sticky, `titleSmall`, "Heute", "Gestern", then `EEEE, d. MMMM` (locale-aware).

### 8.6 Feeding timer

Full spec in `SCREENS.md §3`. Component rules:
- Timer digits: `displayLarge` 64 sp `tnum`, format `m:ss` < 1 h, `h:mm:ss` ≥ 1 h. Total elapsed is
  the hero number; per-side times below (`titleLarge tnum`).
- **Side switch**: two side buttons sharing the remaining width equally (8 dp gap), min 120 high
  (content-driven), `extraLarge` shape; stacked vertically if labels would exceed 2 lines.
  Active side = `feedingContainer` fill, 3 dp `feeding` border, `onFeedingContainer` text and an
  explicit "Aktiv / Active" label (not colour alone). Inactive side = `surfaceContainerHigh` fill,
  1 dp `outline` border, label "Tippen zum Wechseln / Tap to switch". Tapping the inactive side
  switches immediately (no confirm) with `SegmentTick` haptic.
- **Pause** (secondary, outlined, 56) and **Stop & save** (primary filled, 56, full width) are in a
  **pinned bottom bar** (above the nav bar); the timer content scrolls behind it at large font
  scale, so Stop is always reachable. Stop saves **every** session (no minimum duration) and shows a
  snackbar with *Undo*; notes are added from the saved record (row → edit), not the snackbar.
- Semantics: the timer text has `contentDescription` "Stillen, links aktiv, 12 Minuten 47 Sekunden"
  readable on focus; it is **not** a live region. Discrete changes (started, side switched, paused,
  stopped) are announced once via `LiveRegionMode.Polite` on a separate status node.
- Side buttons: `Role.RadioButton`-like semantics with `selected = true/false` and state
  description "aktiv" / "active".
- State is derived from stored timestamps (PRD FR-03); UI recomputes on resume, so the display is
  always correct after app kill.
- Compact variant (Home card): icon + "Stillen läuft · L" + elapsed `titleLarge tnum` + `[Wechseln]`
  `[Stopp]` buttons (48 high). The card's text is merged for screen readers, but the two buttons
  remain separate focusable actions (do not merge the whole card).

### 8.7 Reminder card (Home + Feeding) and delivery banner

Two **independent** pieces of state, always shown together when both apply:
1. **Schedule state** (reminder card) — what the app has scheduled.
2. **Delivery capability** (permission banner) — whether the OS lets it ring.

Reminder card (one of):

| Schedule state | Visual | Copy (EN / DE) |
|---|---|---|
| Scheduled | `surfaceContainerLow`, `alarm` icon | "Next feeding reminder · 14:30" / "Nächste Still-Erinnerung · 14:30" (adds the date if not today: "Tue 25 Nov, 01:30" / "Di., 25.11., 01:30") |
| Not set up | Same, with text button | "Reminders not set up · Set up" / "Erinnerungen nicht eingerichtet · Einrichten" |
| Off | `alarm_off`, onSurfaceVariant | "Reminders are off · Turn on" / "Erinnerungen sind aus · Einschalten" |
| Paused | `pause_circle` | "Paused until 06:00 · Resume" / "Pausiert bis 06:00 · Fortsetzen" |
| No reminder scheduled (on, but no future alert) | `alarm_off` | "No reminder scheduled · set after the next feeding" / "Keine Erinnerung geplant · wird nach dem nächsten Stillen gesetzt" (+ recovery action) |
| Snoozed (one-off pending) | extra line under any state | "Snoozed reminder · 14:40" / "Schlummer-Erinnerung · 14:40" |

Copy never says "due", "overdue", "late" or "not time yet" (PRD FR-04).

**Delivery banner** (`LbPermissionBanner`; M3 banner pattern; not dismissible while the problem
exists; shown only when reminders are on or paused):
- `warningContainer` background, `warning` icon, `onWarningContainer` text, `large` shape.
- **Home**: at most one compact warning, inside the last-feed card under the one-row reminder
  state (`LbReminderRow` qualifier + "2 settings to check" + `[Check settings]` 48 dp) → Reminder
  settings, where the full list is. On Home the reminder is a single row with no inline buttons.
- **Feeding tab / Reminder settings**: the full form; the reminder card below it then shows no
  qualifier (one warning per screen).
- Title: "Reminders may not ring" / "Erinnerungen klingeln eventuell nicht".
- Checks are **mode-specific** (only those relevant to the chosen alert style) and each row names
  the exact problem with its own `[Open settings]` button deep-linking to the specific system
  screen: notifications off; notification channel muted; exact alarms not allowed (Android 12+);
  battery optimisation active (Android, informational); full-screen alerts not allowed (Android 14+,
  Alarm style only — wording: "Alarms may show as a notification instead of full screen"); iOS:
  notifications off, Time-Sensitive off, AlarmKit not authorised (iOS 26+, Alarm style only).
- Re-checked on every `ON_RESUME`. When a check passes, confirm **only what was observed**:
  "Notifications are allowed again" — never "Reminders will ring". Offer `[Send test reminder]`.
- Always-visible footnote in Reminder settings: "Silent mode, Do Not Disturb and some battery
  savers can still delay reminders." (matches terms §3).

### 8.8 Emergency button & screen

- Entry: top app bar action (8.1) on every main tab + Android app shortcut / iOS quick action.
  (Home's former bottom "Emergency information" row was removed: one labelled entry is enough.)
- Screen spec in `SCREENS.md §12`. Component: **Call 112 button** — full width, min height 72 (label wraps), pinned at the bottom,
  `emergency` fill, `onEmergency` text `headlineSmall` "112 anrufen" / "Call 112", leading `call`
  icon 32. Opens the system dialer with 112 pre-filled (`ACTION_DIAL` / `tel:` URL), **never**
  auto-places the call.
- This is the only place a filled `emergency` red appears. No vibrating, flashing or sounds.

### 8.9 Empty states

- Centered column, max width 320: small in-house spot illustration (≤ 120 dp, decorative, drawn
  in its own colours with `Image`, never tinted, hidden from screen readers) · `titleMedium` one
  line · `bodyLarge` one sentence · one primary button.
- Tone: inviting, not guilt-inducing. "No feedings recorded yet today." + "Start feeding". Never
  "You haven't logged…".
- Every illustration has Light, Dark and Night variants (`art/illus_<name>{,_dark,_night}.svg`).
  `LbIllustration` / `lbIllustrationPainter()` pick the variant from the *app* theme
  (`LittleBloomTheme.resolvedTheme`), not the system setting. Night variants are warm and dim
  (amber, brown, dusty rose; no lavender or blue), so they are shown in Night too.

### 8.10 FAB usage

- **No FAB on Home** (quick actions cover it) and **no FAB on Feeding** (the timer is the action).
- `ExtendedFloatingActionButton` (label always visible) on: Symptoms ("Beobachtung" / "Add
  observation"), Growth ("Messung" / "Add measurement"), Feeding history ("Nachtragen" / "Add past
  feeding"). Collapses to icon-only on scroll **only** when reduced motion is off; content
  description keeps the label.
- FAB never overlaps the last list item: lists get 88 dp bottom padding.

### 8.11 Dialogs

- Use sparingly: only for irreversible or high-impact choices (Restore backup, delete attachment
  permanently, turn off reminders).
- M3 `AlertDialog`, `surfaceContainerHigh`, title `headlineSmall`, body `bodyLarge`.
- Buttons: confirm on the right, written as the action ("Wiederherstellen" not "OK"); destructive
  confirm uses `error` **text** colour, never filled red. Dismiss on the left ("Abbrechen").
- German buttons that don't fit side by side stack vertically (`FlowRow` fallback).
- Night: dialog uses Night tokens; scrim `#000000` at 60 %.

### 8.12 Snackbars with Undo

- `inverseSurface` / `inverseOnSurface`, action in `inversePrimary`. Bottom, above nav bar.
- Every save and delete shows one: "Stillen gespeichert · 20 min" `[Rückgängig]`.
- **One action per snackbar** (Undo). Other follow-ups (add note, edit) are always available on
  the record itself, so nothing depends on catching a transient message.
- Duration: 10 s when it carries Undo; scaled by the platform's accessibility timeout
  (Android `AccessibilityManager.getRecommendedTimeoutMillis`; iOS: `Indefinite` while VoiceOver is
  running) — never shorter than 10 s.
- **Undo is valid for exactly as long as the snackbar is shown.** Deletes are soft (row hidden) and
  committed when the snackbar is dismissed or times out. If the process dies while a soft delete is
  pending, the record is **restored** on next launch (fail-safe: never lose data).
- Undo is transaction-specific:
  - **Create** → Undo deletes the new record (and its attachments).
  - **Edit** → Undo restores the previous field values and attachment associations (attachments
    removed during the edit are only purged when the snackbar is dismissed).
  - **Delete** → Undo restores the record (soft delete, above).

### 8.13 Bottom sheets

- `ModalBottomSheet` for quick logs (diaper, sleep edit, timeline edit) — only ever opened by the
  parent's action, never automatically. Top radius 24. Drag handle 48 touch area **plus** an
  explicit close `✕` (48) in the header. Always has an explicit **Save** button (no "drag to save"). Opens at full content
  height (`skipPartiallyExpanded = true`) to avoid half-visible forms.

### 8.14 Forms & pickers

- Text fields: `OutlinedTextField`, label always visible (no placeholder-only).
- Time/date default to **now**; edit via M3 `TimePicker` (24 h, `is24Hour = true`) and
  `DatePicker`. Quick chips for past times: "Jetzt", "−15 min", "−30 min", "−1 h".
- Numeric inputs: `KeyboardType.Decimal`, accept both `,` and `.` as decimal separator, display in
  locale format (DE `4,21 kg`).
- Validation messages below the field in `error` colour with `error` icon; plain wording.

### 8.15 Onboarding stepper (`LbOnboardingScaffold`)

- **Content-sized header** (also used by the Legal reader and re-acceptance; replaces fixed-height
  app bars there): row 1 = Back (48) · flexible space · Night toggle (onboarding only) · Emergency
  pill (label always visible); row 2 = step text "Schritt 2 von 4" or the document title, wrapping
  freely; row 3 = segmented progress indicator (one segment per step; done `primaryContainer`,
  current `primary`, todo 1 dp `outline`; semantics: "Schritt 2 von 4").
- Pinned bottom area with the primary button: **min** height 56, label wraps without limit, the
  pinned area is content-sized and the scrolling body is inset by its measured height. Same rule for
  every pinned button and for 48 dp text links ("min 48", never fixed).
- Illustrations dropped at font scale ≥ 1.5.
- Persistence: only the **step index** lives in plain preferences. Entered profile values
  (name, date of birth, measurements) are stored as a draft in the **encrypted database** and the
  draft is cleared on completion and by "Delete all data".
- Legal steps (disclaimer, terms) have no Skip affordance; optional steps show `Später / Later` as a
  text button above the primary button.

### 8.16 Legal reader (`LbMarkdownDocument`)

- Renders bundled Markdown (`composeResources/files/legal/{en,de}/*.md`): front matter → meta line
  "Version 1 · aktualisiert 25.11.2026"; H1 → top-bar title; H2 `titleLarge` + `heading()`;
  body `bodyLarge` with 1.5× line height, 16 dp paragraph spacing, max ~70 chars per line.
- Relative `.md` links navigate in-app; external links confirm "Opens in your browser" first.
- The disclaimer's emergency section renders inside an `emergencyContainer` box.
- Reused for the onboarding disclaimer (inline), re-acceptance "Read full text", What's new
  history and open-source licence texts.
- Library: `multiplatform-markdown-renderer-m3` (Mike Penz, Apache-2.0) or a small custom renderer.

### 8.17 Disclaimer link (`LbNotMedicalDeviceLink`)

- Small text button with `info` icon: "Keine medizinische App" / "Not a medical device",
  `bodyMedium`, `primary`, min 48 dp tall (grows when the label wraps). Present at the bottom of Home and on the Emergency screen;
  opens the Legal reader on the disclaimer. Calm, never red.

### 8.18 What's new card & acceptance screen

- What's new: a **compact, non-modal, dismissible notice on Home** (not a bottom sheet), placed
  after the care content: title, the first item's headline, `[Got it]` and `[All updates]` (the
  history has the details). Because it is inline, Emergency (top bar) and Start feeding stay one
  tap away and nothing is blocked.
- Rule for app-owned **modal** surfaces over main screens (bottom sheets, dialogs): they are only
  ever opened by the parent's own action, always have an explicit close control, and are never
  opened automatically. Emergency is then at most close + 1 tap.
- Re-acceptance: full screen, cards per changed document (name, version, curated "what changed"
  1–3 bullets, `Read full text →`), pinned primary button whose label matches the combination of
  changed texts (SCREENS §13), secondary `Record a feeding first`, Emergency action in the header.

### 8.19 Charts (Growth, summaries)

- Custom Compose `Canvas` (no chart library needed; avoids licence/size concerns). Line 2 dp in
  `growth` accent, points 6 dp, grid lines `outlineVariant`, axis labels `labelSmall` onSurfaceVariant.
- Optional WHO reference curves (when licence verified): dashed 1 dp `outline`, labelled with text
  ("WHO-Referenz 50."), **no** shaded zones, no colour-coded "normal"/"abnormal".
- Every chart has a "Show as table" toggle (accessible alternative; screen readers get the table).

---

### 8.20 Baby identity (multiple babies, PRD FR-25)

- **`LbBabyAvatar`**: a circle in the baby's colour (container tone) with the initial
  (on-container tone). Six colours (`BabyColor`: Lavender, Peach, Mint, Sky blue, Rose, Sun
  yellow), each with a light and a dark tone pair (dark on Dark and Night). Always next to the
  name: colour is a recognition aid, never the only cue.
- **`LbBabyChip`**: avatar + name (+ detail such as the age) in a 48 dp tonal pill with ▾ when it
  opens the switcher; without ▾ and without background it is a plain "whose data" label.
- `LbTopAppBar(titleContent = …)` carries the chip; at large font scale the title and chip wrap
  (FlowRow) inside the medium top bar.
- Colour picker: six 48 dp swatches previewing the avatar, a radio group with spoken colour names,
  selected = 2 dp outline in `onSurface`.

## 9. Writing & localisation

### 9.1 Voice

- Short, neutral, factual. Second person ("you") in EN; **"du"** in DE (warm, standard in parenting
  apps, and consistent with the bundled legal texts in `docs/legal/de/`, which already use "du").
- Never: diagnose, rate, compare to norms, recommend intervals or sleep positions.
  - ✗ "Feeding is overdue" ✓ "Last feeding 3 h 05 min ago"
  - ✗ "Stridor seems worse" ✓ "4 observations in 'Noisy breathing' this week"
  - ✗ "Weight below average" ✓ "4,21 kg · +120 g since 12.11."
- Safety copy (emergency, disclaimer) is final only after paediatrician/midwife review (FR-12).
- Disclaimer tone: "additional support, not a medical app" — reassuring, not scary. Lead with what
  the app *does* (helps organise everyday care), then what it doesn't (no medical advice, doesn't
  replace your paediatrician). Only the emergency section uses emphatic wording.

### 9.2 German text expansion

- Budget **+30 %** length (up to +50–100 % for short labels: "Save" → "Speichern").
- Every text container must survive the DE string at 200 % font scale on a 360 dp-wide screen:
  wrap, don't truncate; buttons grow in height; button rows switch to vertical stacks.
- Avoid composite strings built from fragments ("Start" + side) — use full sentences with
  placeholders so translators can reorder: `feeding_start_side = "%1$s starten"`.
- Long compounds: enable hyphenation for body text (`Hyphens.Auto`) — avoid in buttons; prefer
  shorter words instead (e.g. "Erinnerungen" not "Stillerinnerungseinstellungen").
- Plurals via resources plurals (`1 Windel` / `2 Windeln`).

### 9.3 Formats

| | EN | DE |
|---|---|---|
| Time | `14:30` (24 h in both) | `14:30` |
| Date short | `25 Nov` | `25. Nov.` |
| Duration | `1 h 05 min` | `1 Std. 05 Min.` |
| Decimal | `4.21 kg` | `4,21 kg` |
| Units | metric only: kg/g, cm | |

Use `kotlinx-datetime` + platform formatters via `expect/actual` for locale-aware date names.

---

## 10. Accessibility checklist (applies to every component)

- Contrast per §2.4; never colour-only meaning.
- Targets ≥ 48 dp; `Modifier.minimumInteractiveComponentSize()` on custom controls.
- Screen-reader labels: every icon button; merged semantics for cards/rows ("Stillen, links 12
  Minuten, rechts 8 Minuten, 14:30"); timers are **not** live regions — elapsed time is read on focus; only discrete state
  changes (start/switch/pause/stop) are announced once via a separate polite status node.
- Cards with inner buttons: merge the text, keep buttons separately focusable. Sheets move focus to
  their title on open and back to the opener on close. Pickers expose selected values as state.
  Charts are hidden from screen readers in favour of the "Show as table" alternative.
- Tested with TalkBack **and** VoiceOver before release.
- Headings: `Modifier.semantics { heading() }` on section titles.
- Focus order follows visual order; the Emergency action is reachable within the first 3 swipes on
  every screen (top bar).
- 200 % font scale tested on 360 × 640 dp in DE.
- No time limits except snackbars (handled in 8.12); the alarm screen never auto-dismisses before
  the platform does.

---

## 11. Compose implementation notes

### 11.1 Structure

```
ui/theme/
  Color.kt          // raw palette per theme: LightTokens, DarkTokens, NightTokens
  ColorSchemes.kt   // lightColorScheme(...), darkColorScheme(...), nightColorScheme(...)
  ExtendedColors.kt // @Immutable data class LittleBloomColors + LocalLittleBloomColors
  Type.kt           // Nunito/Inter FontFamily via Res.font.*, Typography, timerDisplay
  Shape.kt          // Shapes
  Spacing.kt        // object Spacing { val s1 = 4.dp ... } or LocalSpacing
  Motion.kt         // LocalReducedMotion (expect/actual), duration tokens
  Theme.kt          // LittleBloomTheme
```

### 11.2 Theme entry point

```kotlin
enum class ThemeMode { System, Light, Dark, Night }

@Composable
fun LittleBloomTheme(
    mode: ThemeMode,
    nightScheduleActive: Boolean,      // computed in VM from schedule + clock
    content: @Composable () -> Unit,
) {
    val resolved = when {
        nightScheduleActive || mode == ThemeMode.Night -> Resolved.Night
        mode == ThemeMode.Dark || (mode == ThemeMode.System && isSystemInDarkTheme()) -> Resolved.Dark
        else -> Resolved.Light
    }
    val (scheme, ext) = when (resolved) {
        Resolved.Light -> LightColorScheme to LightExtendedColors
        Resolved.Dark -> DarkColorScheme to DarkExtendedColors
        Resolved.Night -> NightColorScheme to NightExtendedColors
    }
    CompositionLocalProvider(
        LocalLittleBloomColors provides ext,
        LocalReducedMotion provides rememberReducedMotion(),
        LocalTonalElevationEnabled provides false, // explicit surfaceContainer* colours only
    ) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography(), shapes = AppShapes, content = content)
    }
}

object LittleBloomTheme {
    val colors: LittleBloomColors @Composable @ReadOnlyComposable get() = LocalLittleBloomColors.current
}
```

- **No dynamic colour** (Material You): it would break verified contrast pairs, Night, and the
  reserved emergency red.
- `LittleBloomColors` fields: `feeding, feedingContainer, onFeedingContainer, diaperWet…,
  diaperDirty…, sleep…, symptom…, growth…, emergency, onEmergency, emergencyContainer,
  onEmergencyContainer, warning, warningContainer, onWarningContainer, isNight: Boolean`.
- Add a helper `RecordType.colors(): TypeColors(accent, container, onContainer)` so components take a
  `RecordType` instead of raw colours.
- Status/navigation bars: edge-to-edge; set light/dark system-bar icons from the resolved theme
  (Night → light icons).
- **Launch frames (no bright flash at night):** the first frames are drawn by the OS before any
  app code can resolve a schedule.
  - Android 12+: call `UiModeManager.setApplicationNightMode(MODE_NIGHT_YES)` whenever the user's
    mode is Dark, Night **or Night-on-schedule** (any time of day), so the system splash and window
    background use the dark `values-night` resources. Splash background `#0D0907` in
    `values-night` (Night-compatible for Dark users too), `#FDF8FC` otherwise. A dark splash in the
    daytime is harmless; a light one at 3 am is not. Android 8–11: same via
    `AppCompatDelegate.setDefaultNightMode` + window background.
  - iOS: the launch screen is static and follows the **system** appearance; we set its
    background to the system background colour (no logo flash). A user with Night in-app but
    a light system appearance may see one light launch frame — documented limitation;
    recommendation in Settings → Appearance: "Tip: set your phone to dark mode at night too".
  - The Night schedule is resolved **before** the first Compose frame (synchronously from
    preferences + clock), so the app's own first frame is always correct.
- Fonts: `FontFamily(Font(Res.font.inter_regular, FontWeight.Normal), …)` — `Font()` from
  `org.jetbrains.compose.resources` is `@Composable`, so build `Typography` inside a composable and
  `remember` it.

### 11.3 Platform assumptions to verify (pin in `gradle/libs.versions.toml`)

| Assumption | Requirement | Verify on |
|---|---|---|
| Extended `HapticFeedbackType` (Confirm, Reject, ToggleOn, SegmentTick) in common code | Compose Multiplatform ≥ 1.8 | Android + iOS device (iOS mapping to `UIImpactFeedbackGenerator`/notification feedback) |
| `fontFeatureSettings = "tnum"` | Skia paragraph on iOS | iOS device |
| `Hyphens.Auto` for German body text | Android only today; iOS falls back to no hyphenation | both |
| Reduced-motion `expect/actual` reacts to live changes | — | both |
| Variable-font axes in `composeResources` | Prefer **static** instances for predictability | both |
| `multiplatform-markdown-renderer-m3` | Apache-2.0, supports CMP iOS | both |

### 11.4 Naming conventions

- Colour tokens: M3 role names verbatim; extended tokens `camelCase` `{type}` / `{type}Container` /
  `on{Type}Container`.
- Components: `Lb` prefix for app components wrapping M3 (`LbStatCard`, `LbTimelineRow`,
  `LbEmergencyAction`, `LbPermissionBanner`, `LbQuickActionTile`, `LbFeedingSideButton`,
  `LbEmptyState`).
- String keys: `screen_element_purpose` (`home_feeding_start_left`, `reminder_banner_title`).
  Safety strings prefixed `safety_` so reviewers can find all of them.
- Previews: every component has Light / Dark / Night × fontScale 1.0 / 2.0 × EN / DE previews
  (screenshot tests later — Roborazzi/Paparazzi on Android).

---

## Appendix A — Full contrast table (generated)

Method: Python script implementing WCAG 2.x relative luminance:

```python
def lum(hex):
    r, g, b = (int(hex[i:i+2], 16) / 255 for i in (1, 3, 5))
    f = lambda c: c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4
    return 0.2126 * f(r) + 0.7152 * f(g) + 0.0722 * f(b)

def ratio(a, b):
    hi, lo = sorted((lum(a), lum(b)), reverse=True)
    return (hi + 0.05) / (lo + 0.05)
```

Required: 4.5:1 text, 3.0:1 non-text UI.

### A.1 Light
| Foreground | Background | Ratio | Required | Result |
|---|---|---|---|---|
| onPrimary `#FFFFFF` | primary `#65499C` | 7.03:1 | 4.5:1 | PASS |
| onPrimaryContainer `#21005D` | primaryContainer `#EADDFF` | 13.32:1 | 4.5:1 | PASS |
| onSecondaryContainer `#311300` | secondaryContainer `#FFDCC6` | 13.32:1 | 4.5:1 | PASS |
| onTertiaryContainer `#002113` | tertiaryContainer `#C2ECD2` | 13.22:1 | 4.5:1 | PASS |
| onSurface `#1D1B20` | surface `#FDF8FC` | 16.27:1 | 4.5:1 | PASS |
| onSurfaceVariant `#49454E` | surface `#FDF8FC` | 8.91:1 | 4.5:1 | PASS |
| onSurface `#1D1B20` | surfaceContainerLow `#F8F2F8` | 15.49:1 | 4.5:1 | PASS |
| onSurfaceVariant `#49454E` | surfaceContainerLow `#F8F2F8` | 8.49:1 | 4.5:1 | PASS |
| onSurface `#1D1B20` | surfaceContainerHighest `#E6E0E8` | 13.17:1 | 4.5:1 | PASS |
| onSurfaceVariant `#49454E` | surfaceContainerHighest `#E6E0E8` | 7.21:1 | 4.5:1 | PASS |
| primary `#65499C` | surface `#FDF8FC` | 6.70:1 | 4.5:1 | PASS |
| primary `#65499C` | surfaceContainerLow `#F8F2F8` | 6.38:1 | 4.5:1 | PASS |
| secondary `#8B4F24` | surface `#FDF8FC` | 6.17:1 | 3.0:1 | PASS |
| outline `#7A757F` | surface `#FDF8FC` | 4.28:1 | 3.0:1 | PASS |
| outline `#7A757F` | surfaceContainerLow `#F8F2F8` | 4.07:1 | 3.0:1 | PASS |
| error `#B3261E` | surface `#FDF8FC` | 6.23:1 | 4.5:1 | PASS |
| onError `#FFFFFF` | error `#B3261E` | 6.54:1 | 4.5:1 | PASS |
| onErrorContainer `#410E0B` | errorContainer `#F9DEDC` | 12.77:1 | 4.5:1 | PASS |
| inverseOnSurface `#F5EFF7` | inverseSurface `#322F35` | 11.65:1 | 4.5:1 | PASS |
| inversePrimary `#D0BCFF` | inverseSurface `#322F35` | 7.73:1 | 4.5:1 | PASS |
| onSurfaceVariant `#49454E` | surfaceContainerHigh `#ECE6ED` | 7.62:1 | 4.5:1 | PASS |
| primary `#65499C` | surfaceContainer `#F2ECF3` | 6.05:1 | 4.5:1 | PASS |
| onEmergency `#FFFFFF` | emergency `#B71C1C` | 6.57:1 | 4.5:1 | PASS |
| emergency `#B71C1C` | surface `#FDF8FC` | 6.26:1 | 3.0:1 | PASS |
| onEmergencyContainer `#5F0B0B` | emergencyContainer `#FFE2DE` | 11.16:1 | 4.5:1 | PASS |
| emergency `#B71C1C` | surfaceContainer `#F2ECF3` | 5.65:1 | 3.0:1 | PASS |
| primary `#65499C` | surfaceContainerHighest `#E6E0E8` | 5.42:1 | 3.0:1 | PASS |
| onSurface `#1D1B20` | surfaceContainer `#F2ECF3` | 14.69:1 | 4.5:1 | PASS |
| onSurfaceVariant `#49454E` | surfaceContainer `#F2ECF3` | 8.05:1 | 4.5:1 | PASS |
| onSurface `#1D1B20` | surfaceContainerHigh `#ECE6ED` | 13.91:1 | 4.5:1 | PASS |
| onWarningContainer `#261A00` | warningContainer `#FFEFC7` | 14.98:1 | 4.5:1 | PASS |
| warning `#7A5900` | surface `#FDF8FC` | 6.14:1 | 3.0:1 | PASS |
| onFeedingContainer `#3D0022` | feedingContainer `#FFD8E7` | 13.29:1 | 4.5:1 | PASS |
| feeding `#9A3F6A` | surface `#FDF8FC` | 6.08:1 | 3.0:1 | PASS |
| feeding `#9A3F6A` | surfaceContainerLow `#F8F2F8` | 5.78:1 | 3.0:1 | PASS |
| onDiaperWetContainer `#001D31` | diaperWetContainer `#CCE5FF` | 13.29:1 | 4.5:1 | PASS |
| diaperWet `#21628A` | surface `#FDF8FC` | 6.29:1 | 3.0:1 | PASS |
| diaperWet `#21628A` | surfaceContainerLow `#F8F2F8` | 5.99:1 | 3.0:1 | PASS |
| onDiaperDirtyContainer `#261A00` | diaperDirtyContainer `#FFE08F` | 13.26:1 | 4.5:1 | PASS |
| diaperDirty `#7B5800` | surface `#FDF8FC` | 6.18:1 | 3.0:1 | PASS |
| diaperDirty `#7B5800` | surfaceContainerLow `#F8F2F8` | 5.88:1 | 3.0:1 | PASS |
| onSleepContainer `#00164E` | sleepContainer `#DDE1FF` | 13.30:1 | 4.5:1 | PASS |
| sleep `#4A5A9C` | surface `#FDF8FC` | 6.19:1 | 3.0:1 | PASS |
| sleep `#4A5A9C` | surfaceContainerLow `#F8F2F8` | 5.89:1 | 3.0:1 | PASS |
| onSymptomContainer `#00201D` | symptomContainer `#BCEDE5` | 13.38:1 | 4.5:1 | PASS |
| symptom `#2B6A64` | surface `#FDF8FC` | 5.98:1 | 3.0:1 | PASS |
| symptom `#2B6A64` | surfaceContainerLow `#F8F2F8` | 5.69:1 | 3.0:1 | PASS |
| onGrowthContainer `#0F2000` | growthContainer `#CCEFAB` | 13.45:1 | 4.5:1 | PASS |
| growth `#4A6A2C` | surface `#FDF8FC` | 5.90:1 | 3.0:1 | PASS |
| growth `#4A6A2C` | surfaceContainerLow `#F8F2F8` | 5.62:1 | 3.0:1 | PASS |

Relative luminance of onSurface text: Y = 0.011


### A.2 Dark
| Foreground | Background | Ratio | Required | Result |
|---|---|---|---|---|
| onPrimary `#371E73` | primary `#D0BCFF` | 7.72:1 | 4.5:1 | PASS |
| onPrimaryContainer `#EADDFF` | primaryContainer `#4D3383` | 7.69:1 | 4.5:1 | PASS |
| onSecondaryContainer `#FFDCC6` | secondaryContainer `#6E390F` | 7.23:1 | 4.5:1 | PASS |
| onTertiaryContainer `#C2ECD2` | tertiaryContainer `#284E3B` | 7.23:1 | 4.5:1 | PASS |
| onSurface `#E6E0E9` | surface `#141218` | 14.35:1 | 4.5:1 | PASS |
| onSurfaceVariant `#CAC4D0` | surface `#141218` | 10.91:1 | 4.5:1 | PASS |
| onSurface `#E6E0E9` | surfaceContainerLow `#1D1B20` | 13.17:1 | 4.5:1 | PASS |
| onSurfaceVariant `#CAC4D0` | surfaceContainerLow `#1D1B20` | 10.02:1 | 4.5:1 | PASS |
| onSurface `#E6E0E9` | surfaceContainerHighest `#36343B` | 9.47:1 | 4.5:1 | PASS |
| onSurfaceVariant `#CAC4D0` | surfaceContainerHighest `#36343B` | 7.20:1 | 4.5:1 | PASS |
| primary `#D0BCFF` | surface `#141218` | 10.91:1 | 4.5:1 | PASS |
| primary `#D0BCFF` | surfaceContainerLow `#1D1B20` | 10.02:1 | 4.5:1 | PASS |
| secondary `#FFB785` | surface `#141218` | 10.95:1 | 3.0:1 | PASS |
| outline `#948F99` | surface `#141218` | 5.89:1 | 3.0:1 | PASS |
| outline `#948F99` | surfaceContainerLow `#1D1B20` | 5.41:1 | 3.0:1 | PASS |
| error `#FFB4AB` | surface `#141218` | 10.95:1 | 4.5:1 | PASS |
| onError `#690005` | error `#FFB4AB` | 7.72:1 | 4.5:1 | PASS |
| onErrorContainer `#FFDAD6` | errorContainer `#93000A` | 7.24:1 | 4.5:1 | PASS |
| inverseOnSurface `#322F35` | inverseSurface `#E6E0E9` | 10.17:1 | 4.5:1 | PASS |
| inversePrimary `#65499C` | inverseSurface `#E6E0E9` | 5.43:1 | 4.5:1 | PASS |
| onSurfaceVariant `#CAC4D0` | surfaceContainerHigh `#2B2930` | 8.42:1 | 4.5:1 | PASS |
| primary `#D0BCFF` | surfaceContainer `#211F26` | 9.56:1 | 4.5:1 | PASS |
| onEmergency `#FFFFFF` | emergency `#D32F2F` | 4.98:1 | 4.5:1 | PASS |
| emergency `#D32F2F` | surface `#141218` | 3.73:1 | 3.0:1 | PASS |
| onEmergencyContainer `#FFDAD6` | emergencyContainer `#5C1414` | 10.38:1 | 4.5:1 | PASS |
| emergency `#D32F2F` | surfaceContainer `#211F26` | 3.27:1 | 3.0:1 | PASS |
| primary `#D0BCFF` | surfaceContainerHighest `#36343B` | 7.20:1 | 3.0:1 | PASS |
| onSurface `#E6E0E9` | surfaceContainer `#211F26` | 12.57:1 | 4.5:1 | PASS |
| onSurfaceVariant `#CAC4D0` | surfaceContainer `#211F26` | 9.56:1 | 4.5:1 | PASS |
| onSurface `#E6E0E9` | surfaceContainerHigh `#2B2930` | 11.08:1 | 4.5:1 | PASS |
| onWarningContainer `#FFEFC7` | warningContainer `#4A3800` | 9.92:1 | 4.5:1 | PASS |
| warning `#F0C04A` | surface `#141218` | 10.93:1 | 3.0:1 | PASS |
| onFeedingContainer `#FFD8E7` | feedingContainer `#7B2852` | 7.16:1 | 4.5:1 | PASS |
| feeding `#FFAFD0` | surface `#141218` | 10.89:1 | 3.0:1 | PASS |
| feeding `#FFAFD0` | surfaceContainerLow `#1D1B20` | 10.00:1 | 3.0:1 | PASS |
| onDiaperWetContainer `#CCE5FF` | diaperWetContainer `#004A6E` | 7.36:1 | 4.5:1 | PASS |
| diaperWet `#93CCFA` | surface `#141218` | 10.85:1 | 3.0:1 | PASS |
| diaperWet `#93CCFA` | surfaceContainerLow `#1D1B20` | 9.97:1 | 3.0:1 | PASS |
| onDiaperDirtyContainer `#FFE08F` | diaperDirtyContainer `#5C4200` | 7.30:1 | 4.5:1 | PASS |
| diaperDirty `#EDC14E` | surface `#141218` | 10.92:1 | 3.0:1 | PASS |
| diaperDirty `#EDC14E` | surfaceContainerLow `#1D1B20` | 10.03:1 | 3.0:1 | PASS |
| onSleepContainer `#DDE1FF` | sleepContainer `#324282` | 7.28:1 | 4.5:1 | PASS |
| sleep `#B8C4FF` | surface `#141218` | 10.96:1 | 3.0:1 | PASS |
| sleep `#B8C4FF` | surfaceContainerLow `#1D1B20` | 10.06:1 | 3.0:1 | PASS |
| onSymptomContainer `#BCEDE5` | symptomContainer `#0F504B` | 7.22:1 | 4.5:1 | PASS |
| symptom `#A0D1C9` | surface `#141218` | 11.03:1 | 3.0:1 | PASS |
| symptom `#A0D1C9` | surfaceContainerLow `#1D1B20` | 10.13:1 | 3.0:1 | PASS |
| onGrowthContainer `#CCEFAB` | growthContainer `#335117` | 7.08:1 | 4.5:1 | PASS |
| growth `#B0D391` | surface `#141218` | 11.13:1 | 3.0:1 | PASS |
| growth `#B0D391` | surfaceContainerLow `#1D1B20` | 10.22:1 | 3.0:1 | PASS |

Relative luminance of onSurface text: Y = 0.760


### A.3 Night
| Foreground | Background | Ratio | Required | Result |
|---|---|---|---|---|
| onPrimary `#2A1800` | primary `#D9A86C` | 7.95:1 | 4.5:1 | PASS |
| onPrimaryContainer `#E8C49A` | primaryContainer `#3D2A16` | 8.30:1 | 4.5:1 | PASS |
| onSecondaryContainer `#DDB89C` | secondaryContainer `#352218` | 8.19:1 | 4.5:1 | PASS |
| onTertiaryContainer `#CFCA9F` | tertiaryContainer `#2C2A16` | 8.69:1 | 4.5:1 | PASS |
| onSurface `#BFA083` | surface `#0D0907` | 8.09:1 | 4.5:1 | PASS |
| onSurfaceVariant `#A88D76` | surface `#0D0907` | 6.36:1 | 4.5:1 | PASS |
| onSurface `#BFA083` | surfaceContainerLow `#140E0B` | 7.81:1 | 4.5:1 | PASS |
| onSurfaceVariant `#A88D76` | surfaceContainerLow `#140E0B` | 6.14:1 | 4.5:1 | PASS |
| onSurface `#BFA083` | surfaceContainerHighest `#281E18` | 6.65:1 | 4.5:1 | PASS |
| onSurfaceVariant `#A88D76` | surfaceContainerHighest `#281E18` | 5.23:1 | 4.5:1 | PASS |
| primary `#D9A86C` | surface `#0D0907` | 9.22:1 | 4.5:1 | PASS |
| primary `#D9A86C` | surfaceContainerLow `#140E0B` | 8.90:1 | 4.5:1 | PASS |
| secondary `#C99A7A` | surface `#0D0907` | 7.92:1 | 3.0:1 | PASS |
| outline `#806B5B` | surface `#0D0907` | 3.94:1 | 3.0:1 | PASS |
| outline `#806B5B` | surfaceContainerLow `#140E0B` | 3.80:1 | 3.0:1 | PASS |
| error `#E89A84` | surface `#0D0907` | 8.86:1 | 4.5:1 | PASS |
| onError `#2E0C04` | error `#E89A84` | 8.02:1 | 4.5:1 | PASS |
| onErrorContainer `#F0B9A8` | errorContainer `#4A1C12` | 8.33:1 | 4.5:1 | PASS |
| inverseOnSurface `#1A120E` | inverseSurface `#BFA083` | 7.54:1 | 4.5:1 | PASS |
| inversePrimary `#4A2C0A` | inverseSurface `#BFA083` | 5.18:1 | 4.5:1 | PASS |
| onSurfaceVariant `#A88D76` | surfaceContainerHigh `#201813` | 5.61:1 | 4.5:1 | PASS |
| primary `#D9A86C` | surfaceContainer `#19120E` | 8.61:1 | 4.5:1 | PASS |
| onEmergency `#FFE3DC` | emergency `#B83A2C` | 4.69:1 | 4.5:1 | PASS |
| emergency `#B83A2C` | surface `#0D0907` | 3.47:1 | 3.0:1 | PASS |
| onEmergencyContainer `#F4B4A6` | emergencyContainer `#3E120D` | 9.19:1 | 4.5:1 | PASS |
| emergency `#B83A2C` | surfaceContainer `#19120E` | 3.24:1 | 3.0:1 | PASS |
| primary `#D9A86C` | surfaceContainerHighest `#281E18` | 7.58:1 | 3.0:1 | PASS |
| onSurface `#BFA083` | surfaceContainer `#19120E` | 7.56:1 | 4.5:1 | PASS |
| onSurfaceVariant `#A88D76` | surfaceContainer `#19120E` | 5.94:1 | 4.5:1 | PASS |
| onSurface `#BFA083` | surfaceContainerHigh `#201813` | 7.13:1 | 4.5:1 | PASS |
| onWarningContainer `#E9CB8E` | warningContainer `#3A2C0E` | 8.66:1 | 4.5:1 | PASS |
| warning `#D7AE5A` | surface `#0D0907` | 9.53:1 | 3.0:1 | PASS |
| onFeedingContainer `#E8BDB8` | feedingContainer `#3A1F1F` | 8.89:1 | 4.5:1 | PASS |
| feeding `#D79A9A` | surface `#0D0907` | 8.48:1 | 3.0:1 | PASS |
| feeding `#D79A9A` | surfaceContainerLow `#140E0B` | 8.18:1 | 3.0:1 | PASS |
| onDiaperWetContainer `#C3CFC8` | diaperWetContainer `#1F2624` | 9.61:1 | 4.5:1 | PASS |
| diaperWet `#9FB0A8` | surface `#0D0907` | 8.73:1 | 3.0:1 | PASS |
| diaperWet `#9FB0A8` | surfaceContainerLow `#140E0B` | 8.43:1 | 3.0:1 | PASS |
| onDiaperDirtyContainer `#E0C796` | diaperDirtyContainer `#32270F` | 8.92:1 | 4.5:1 | PASS |
| diaperDirty `#C9A76A` | surface `#0D0907` | 8.70:1 | 3.0:1 | PASS |
| diaperDirty `#C9A76A` | surfaceContainerLow `#140E0B` | 8.40:1 | 3.0:1 | PASS |
| onSleepContainer `#D0C3DA` | sleepContainer `#2A2230` | 9.12:1 | 4.5:1 | PASS |
| sleep `#B1A2C0` | surface `#0D0907` | 8.31:1 | 3.0:1 | PASS |
| sleep `#B1A2C0` | surfaceContainerLow `#140E0B` | 8.02:1 | 3.0:1 | PASS |
| onSymptomContainer `#CBD2AE` | symptomContainer `#262A17` | 9.38:1 | 4.5:1 | PASS |
| symptom `#A7B08A` | surface `#0D0907` | 8.70:1 | 3.0:1 | PASS |
| symptom `#A7B08A` | surfaceContainerLow `#140E0B` | 8.40:1 | 3.0:1 | PASS |
| onGrowthContainer `#DCCD9F` | growthContainer `#2E2814` | 9.29:1 | 4.5:1 | PASS |
| growth `#BFAE7C` | surface `#0D0907` | 9.03:1 | 3.0:1 | PASS |
| growth `#BFAE7C` | surfaceContainerLow `#140E0B` | 8.71:1 | 3.0:1 | PASS |

Relative luminance of onSurface text: Y = 0.379

