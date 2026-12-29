# Little Bloom — Design System

| | |
|---|---|
| Status | v3 — parent-first visual and accessibility redesign |
| Source of truth for features | `docs/PRD.md` |
| Base | Material 3 (Compose Multiplatform `androidx.compose.material3`) |
| Companion docs | `SCREENS.md` (per-screen specs), `DESIGN_REVIEW.md` (review log) |

---

## 0. Visual direction (v3)

The v3 interface uses warm paper surfaces, a deep green primary accent, rounded rectangular
controls, soft activity colours and clear title/body hierarchy. It keeps Material’s platform
behaviour while replacing the default toolbar, navigation and preference-list presentation.
The parent’s next task has priority over summaries and configuration. Avoid decorative dashboards,
metrics that look like scores, and several equally prominent actions.

See [REDESIGN_COVERAGE.md](REDESIGN_COVERAGE.md) for the screen/state review matrix.

### Historical inspiration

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
| Large hero illustration on Home | A scrollable illustrated heading introduces the baby’s day. The latest feed and feeding shortcut follow immediately. At larger text sizes the heading has the full width. |
| Solid food tracking and "%" insights | Outside the current feeding workflow |
| Saturated violet `#9042EE` | Too vivid for night use; we use a muted violet `#315F50` (light) and amber in Night |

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
Welcome and Settings → Appearance → Theme open the same chooser. Each baby has a saved collection and display mode. Switching profiles restores both. Otter Tide, Felt Cove,
Birch Bay and Pearl Pool each include a family portrait, night and library scenes, three quick-log illustrations, Settings sliders and a stacking toy for Growth. Light and Dark use the chosen palette. Night uses muted plum for Otter Tide, rose for Felt Cove, amber for Birch Bay and sea glass for Pearl Pool. The night scene replaces the daytime family portrait. Each image is bundled for offline use.
The main tab and library covers extend behind the status bar. Forms use a compact header in the same collection colours. Its wordmark and the coral Emergency button sit below the clock and system icons. The baby’s name and age sit beside the illustration.

Every illustration collection uses paper cards with a 2 dp daylight shadow, rounded icon tiles, and
two-line record rows across Home, history, Learn, and Settings. Care and navigation icons use the active collection’s accent. Secondary actions use its tinted fill. In Dark and Night, raised cards use the active collection’s dim surface palette. Quick-record tiles use an accent fill with at least 3:1 contrast against the page and 4.5:1 for their labels.
Illustrated headers show the artwork edge to edge behind the title and status bar. The toolbar fades to a solid surface as the page scrolls. Where the picture is dark in light mode (Feeding in Felt Cove, Birch Bay and Pearl Pool, and Home in Felt Cove), the title, wordmark and status bar icons are white, and turn dark again as the toolbar fades.
Keep warning icons, explanatory text, and settings actions together inside the reminder card.
At large text sizes, decorative timeline icons give way to the record text.

Night rules beyond colour:
- Optional "Dim screen while Night is active" (Android: `WindowManager.LayoutParams.screenBrightness`
  for the activity only; iOS: not available for app windows → omit). Default off.
- Choosing a collection or display mode reveals the new palette in a circle from the selected control.
  Reduced motion applies the selection immediately.
- Alarm/full-screen alert inherits Night if active (no bright full-screen flash).
- Photo/video thumbnails in Night get a 40 % scrim until tapped.

### 2.2 Material 3 role mapping

All values hex sRGB. **Every role is set explicitly** in code — `lightColorScheme()` /
`darkColorScheme()` fill omitted roles with *baseline M3 purple* defaults, not values derived from
ours, which would leak into Night. Additional roles:

| M3 role | Light | Dark | Night |
|---|---|---|---|
| surfaceVariant | `#E5E6DE` | `#303B33` | `#281E18` |
| surfaceTint | = primary | = primary | = primary |
| surfaceDim | `#DADDD2` | `#131A16` | `#0D0907` |
| surfaceBright | `#FAF8F2` | `#354138` | `#2E231C` |
| scrim | `#000000` | `#000000` | `#000000` |
| *Fixed roles (if exposed by the M3 version used) | = the matching `*Container` / `on*Container` of the same theme | | |

**Tonal elevation is disabled in all themes** (`LocalTonalElevationEnabled provides false` inside
`LittleBloomTheme`): we use explicit `surfaceContainer*` colours instead, so no tint overlay ever
lightens Night surfaces. Verify rendered component colours with screenshot tests.

Use tonal fills for cards, fields, segments and chips in every theme. Text-entry fields have a visible baseline before focus. Standard fields show a decorative pencil, and password fields show the visibility control. Focus strengthens the baseline and tints the fill. Selected segments show a check mark.

M3 `error` is used for **form validation only** (text + icon, never a filled red block).

### 2.3 Extended semantic tokens (`LittleBloomColors`)

Each record type has an **accent** (icons, chart lines, 3:1 against surfaces) and a **container /
onContainer** pair (chips, icon bubbles, tinted cards, 4.5:1 text). Colour is never the only cue —
every type also has its own icon and text label.

| Token | Light | Dark | Night |
|---|---|---|---|
| feeding | `#9A3F6A` | `#FFAFD0` | `#D79A9A` |
| feedingContainer / onFeedingContainer | `#F4E0DC` / `#3D0022` | `#7B2852` / `#F4E0DC` | `#3A1F1F` / `#E8BDB8` |
| diaperWet | `#21628A` | `#93CCFA` | `#9FB0A8` |
| diaperWetContainer / on… | `#E2ECEB` / `#001D31` | `#004A6E` / `#E2ECEB` | `#1F2624` / `#C3CFC8` |
| diaperDirty | `#7B5800` | `#EDC14E` | `#C9A76A` |
| diaperDirtyContainer / on… | `#F0E5CC` / `#261A00` | `#5C4200` / `#F0E5CC` | `#32270F` / `#E0C796` |
| sleep | `#4A5A9C` | `#B8C4FF` | `#B1A2C0` |
| sleepContainer / on… | `#E4E6F0` / `#00164E` | `#324282` / `#E4E6F0` | `#2A2230` / `#D0C3DA` |
| symptom | `#2B6A64` | `#A0D1C9` | `#A7B08A` |
| symptomContainer / on… | `#DCEBE0` / `#00201D` | `#0F504B` / `#DCEBE0` | `#262A17` / `#CBD2AE` |
| growth | `#4A6A2C` | `#B0D391` | `#BFAE7C` |
| growthContainer / on… | `#E5EBCF` / `#0F2000` | `#335117` / `#E5EBCF` | `#2E2814` / `#DCCD9F` |
| **emergency** | `#B71C1C` | `#D32F2F` | `#B83A2C` |
| **onEmergency** | `#FFFFFF` | `#FFFFFF` | `#FFE3DC` |
| emergencyContainer / on… | `#FFE2DE` / `#5F0B0B` | `#5C1414` / `#FFDAD6` | `#3E120D` / `#F4B4A6` |
| warning (permission banners) | `#7A5900` | `#F0C04A` | `#D7AE5A` |
| warningContainer / onWarningContainer | `#FFEFC7` / `#261A00` | `#4A3800` / `#FFEFC7` | `#3A2C0E` / `#E9CB8E` |

Symptom deliberately uses a calm teal, **not** red/orange: logging an observation is a neutral
journal action, not an alarm.

Night record colours are intentionally close to each other (desaturated, warm). In Night, the icon
and label carry the distinction; colour is a secondary hint.

### 2.4 Contrast verification

`core/designsystem/src/commonTest/.../ContrastTest.kt` checks rendered colour roles in Light,
Dark and Night: text ≥ 4.5:1, selection marks and activity icons ≥ 3:1 across all surface roles.
It also checks primary/secondary containers, activity containers, warning and emergency colours,
and inverse snackbar text/actions. Disabled controls are excluded; colour never carries meaning
on its own. The palette tables are an inventory; automated tests validate the current values.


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
| extraSmall | 12 dp | Text fields, small tags |
| small | 16 dp | Chips, snackbars |
| medium | 20 dp | List cards, timeline row containers |
| large | 24 dp | Stat cards, quick-action tiles, sheets (top corners) |
| extraLarge | 24 dp | Feeding timer side buttons, dialogs |
| full | 50 % | Icon bubbles, FAB, pills, nav indicator |

### 4.2 Spacing — 4 dp grid

`space1=4  space2=8  space3=12  space4=16  space5=20  space6=24  space8=32  space10=40  space12=48`

- Screen horizontal padding: 16 dp (compact), 24 dp (medium width ≥ 600 dp).
- Gap between cards: 12 dp. Card inner padding: 16 dp.
- Min touch target: **48 × 48 dp** for everything; **56 dp** height for primary buttons; **≥ 96 dp**
  height for timer side buttons; feeding start buttons are ≥ 72 dp and Home’s primary ≥ 56 dp.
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

Motion shows what changed after a tap. It is short, plays once, and never delays an action.

| Token | Duration | Easing | Use |
|---|---|---|---|
| short | 150 ms | Emphasized decelerate | Presses, icon and colour changes, things that leave |
| medium | 250 ms | Emphasized | Bars and cards that appear, rolling counts |
| long | 350 ms | Emphasized | Moving between screens |

| Where | What moves |
|---|---|
| Tabs | Fade through. Tabs have no order, so nothing slides. |
| Sub-screens | Fade and slide by a tenth of the width; Back goes the other way (`ScreenMotion.kt`) |
| Running bar, running sleep on Home | Expands and shrinks (`LbExpandable`) |
| Today's feed and diaper counts | The number rolls (`LbRollingValue`) |
| Record tiles | Shrink to 96 % while pressed (`lbPressScale`) |
| Side buttons, pause and play | Cross-fade |
| History lists | New, removed and moved rows glide (`LbListRow`) |
| Growth chart | Draws in once, not in Night |
| Widget, running-timer notification, Live Activity | Android: the text slides in when the timer or a count changes (`CareCardMotion`). iOS: counts roll and pause turns into play. |

- **Off switch**: Settings → Appearance → Animations (on by default) covers the app, the widget and
  the notification.
- **The phone decides first**: with Android's animator scale at 0 or iOS Reduce Motion on, nothing
  moves, whatever the setting says. Read it through `LittleBloomTheme.reducedMotion`, which joins
  both. Without motion the new state shows at once.
- **Emergency and the reminder alarm never animate.**
- Running timer: digits update once per second, **no pulsing ring, no blinking colon**. A small
  static "Running" chip with a dot is enough.
- No looping or auto-playing animation anywhere, no parallax, no spinning, no large zoom.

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
| Attachments | `photo_camera` (photo), `mic` (audio), `videocam` (video), `attach_file` |
| Night mode toggle | `dark_mode` / `light_mode` |
| Disclaimer link, info | `info` |
| Legal / about | `gavel` (terms), `shield` (privacy), `code` (source), `new_releases` (What's new) |
| Backup / restore | `backup`, `settings_backup_restore`, `lock` (encrypted) |
| Nav: Home / Feeding / Symptoms / Growth / Settings | `home` / `breastfeeding` / `air` / `monitor_weight` / `settings` |

---

## 8. Components

All sizes in dp. "Night:" notes only where behaviour differs from Dark.

### 8.1 Top app bar (all main tabs)

A custom, content-sized two-row header replaces fixed-height Material app bars. The first row
holds Back, the quiet brand mark, contextual controls and the always-labelled Emergency action.
The second row holds the full, start-aligned title and optional baby identity. No fixed-height
medium toolbar, ellipsis or scaled-down title. Emergency appears within the first three
screen-reader stops. Onboarding/legal flow headers use the same spacing and wrapping pattern.

### 8.2 Bottom navigation

Five stable destinations: Home/Start, Feeding/Stillen, Journal/Tagebuch, Growth/Wachstum and
Settings/Optionen. A soft rectangular selected background and icon/text identify the current tab.
At ordinary font scales all labels wrap naturally. At ≥ 150 % the icons keep their full touch
regions and accessible names; the selected destination has a full-width, full-scale label below
the row. Do not auto-size or shrink labels to fit five columns. Running timers retain their
labelled dot state. Minimum tab target is 48 dp; the row uses a 56 dp minimum height.

### 8.3 Recording actions (Home) and the feeding start row (Feeding)

Home is for seeing the day and recording; the Feeding tab owns side choice and the timer
(2026-11-25 Home review, PRD FR-02).

1. **Home "Quick record"** — `Feeding` · `Log diaper` · `Start sleep` · `Add observation` (quiet: `surfaceContainerLow`, raised fill,
   24 dp icon in `onSurfaceVariant`, no icon bubble). `medium` shape, min 48 high. Two equal columns with an 8 dp gap only when every label fits
   on one line at half width, otherwise one column (always at font scale ≥ 1.5). A lone last tile takes the full width (never a blank cell).
   Feeding opens a bottom sheet with the two start buttons of the Feeding start row (2 taps to a
   feed) and a secondary **Log a bottle** button. The same bottle action appears below the side buttons on the idle Feeding tab. Once a bottle was
   recorded, **Log again: 90 mL · Formula** sits beside it (stacked when the labels don't fit). The shortcut is hidden while a timer runs.
   Running sleep becomes a full-width block "Sleeping · 42 min ›" with a separate
   `[Stop & save sleep]` (`LbSecondaryButton`).
2. **Feeding start row** (Feeding tab only) — two large buttons side by side, each ≥ 72 high,
   `large` shape: `[ L  Start left ]  [ R  Start right ]`, `feedingContainer`, with the neutral
   "Last finished: Left" line above. Pinned bottom bar directly above the navigation bar,
   content-sized, visible on arrival at any font scale. While a feeding runs the same area holds
   the timer controls (8.6).
3. **Running status strip** (where the timer is not on screen; another baby's feed on Home) —
   content-sized strip above the navigation,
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
  Active side = `feedingContainer` fill,  `onFeedingContainer` text and an
  explicit "Aktiv / Active" label (not colour alone). Inactive side = `surfaceContainerHigh` fill,
  tonal fill, label "Tippen zum Wechseln / Tap to switch". Tapping the inactive side
  switches immediately (no confirm) with `SegmentTick` haptic.
- **Pause** (secondary, tonal, 56) and **Stop & save** (primary filled, 56, full width) are in a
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

- Quiet rounded panel, centred column, max width 320: small in-house spot illustration (≤ 96 dp, decorative, drawn
  in its own colours with `Image`, never tinted, hidden from screen readers and omitted at large text) · `titleMedium` one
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
- FAB labels wrap without auto-sizing. Lists retain generous bottom clearance and are checked at
  200 % on 360 dp. Save/action bars use IME padding so the keyboard cannot cover the action.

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

- Text fields: warm filled paper with a tinted focus state, 16 dp corner, always-visible
  label (no placeholder-only). Date/time controls stack when their values do not fit.
- Settings and About use the same padded preference rows, decorative icon tiles, supporting
  text and trailing chevron/switch. At large text switches move below the text.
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
  current `primary`, todo `surfaceContainerHighest`; semantics: "Schritt 2 von 4").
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
- Optional WHO reference curves (when licence verified): dashed raised fill, labelled with text
  ("WHO-Referenz 50."), **no** shaded zones, no colour-coded "normal"/"abnormal".
- Feeding overview day bars: horizontal, one per day on a shared scale. Breastfeeds are a solid
  accent fill, bottles a container fill with a 2 dp accent outline, so they differ without relying on
  hue. The exact numbers stand as text under each bar, which replaces the table toggle.
- Every other chart has a "Show as table" toggle (accessible alternative; screen readers get the table).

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
  selected = an accent check badge.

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
    `values-night` (Night-compatible for Dark users too), `#FAF8F2` otherwise. A dark splash in the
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

## Appendix A — Validation sources

The current palette is defined in `ColorSchemes.kt` and `ExtendedColors.kt`. `ContrastTest`
checks those actual values rather than a second copied palette. Luminance uses linear sRGB,
contrast = `(max(L1,L2) + .05) / (min(L1,L2) + .05)`.

Accessibility reference: [W3C Reflow](https://www.w3.org/WAI/WCAG22/Understanding/reflow)
and [WCAG 2.2](https://www.w3.org/TR/WCAG22/). These inform the review; passing screenshots and
contrast tests is not a claim of full WCAG compliance or a substitute for assistive-technology
and parent usability testing.
