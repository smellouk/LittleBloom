# Little Bloom artwork

The launcher uses the otter-family WebP and the monochrome SVG in `icon/`. The original spot
illustrations have SVG sources here. The four selectable collections ship as WebP originals in
`core/designsystem/src/commonMain/composeResources/drawable/`.

## Licence

All artwork in `art/`, and the resources generated from it, is licensed under the project
licence, **Apache-2.0** (see `/LICENSE`). It was created for Little Bloom with the help of AI
tooling. The original SVGs were drawn from the art briefs in `briefs/`. The new launcher uses
OpenAI-generated artwork.

## Assets

| Source | Purpose | Generated resource |
|---|---|---|
| `icon/otter-family.webp` | Adaptive icon foreground (108-unit grid, art inside the 66-unit safe zone) | `androidApp/src/main/res/drawable-nodpi/lb_launcher_otters.webp` |
| `icon/ic_launcher_monochrome.svg` | Android 13+ themed-icon layer (single colour) | `androidApp/src/main/res/drawable/ic_launcher_monochrome.xml` |
| `icon/ic_launcher_background.svg` | Flat background `#CBB9DE` | `@color/ic_launcher_background` in `androidApp/src/main/res/values/colors.xml` |
| `icon/otter-family.webp` | Opaque iOS launcher | `ios/AppIcon-1024.png` and the iOS asset catalogue |
| `illus_welcome.svg` | Onboarding 1: Welcome | `core/designsystem/src/commonMain/composeResources/drawable/illus_welcome.xml` |
| `illus_disclaimer.svg` | Onboarding 2: Disclaimer (gentle, reassuring) | `…/drawable/illus_disclaimer.xml` |
| `illus_notifications.svg` | Onboarding 5: Reminders and notifications | `…/drawable/illus_notifications.xml` |
| `illus_backup.svg` | Onboarding 7: Backup tip | `…/drawable/illus_backup.xml` |
| `illus_empty_feeding.svg` | Empty state: Feedings | `…/drawable/illus_empty_feeding.xml` |
| `illus_empty_symptoms.svg` | Empty state: Observations | `…/drawable/illus_empty_symptoms.xml` |
| `illus_empty_growth.svg` | Empty state: Growth | `…/drawable/illus_empty_growth.xml` |
| `illus_whats_new.svg` | What's new | `…/drawable/illus_whats_new.xml` |
| `illus_<name>_dark.svg` | Dark-theme variant of each illustration above | `…/drawable/illus_<name>_dark.xml` |
| `illus_<name>_night.svg` | Night-theme variant of each illustration above | `…/drawable/illus_<name>_night.xml` |

**Launcher:** a clay otter cradles a pup on lavender. The Android themed icon and notification
status glyph use a simplified silhouette. Run `sh art/tools/export_launcher.sh` to regenerate the
adaptive foreground, monochrome vector and opaque iOS icon. The older flower SVGs and contact
sheets are historical design studies.

The four illustration families ship in the design system as bundled WebP files named
`studio_<family>_<scene>.webp`. Notification thumbnails are small, platform-native PNGs.

**Illustrations:** flat, chunky mid-tone shapes from the design-system palette. Their viewBox is
160×120, and the generated drawables are 120×90 dp. Each illustration has three variants with the
same composition and shapes; only the colours change:
- **Light** (`illus_<name>.svg`, on `#FDF8FC`): pastel shapes on a lavender ground blob at low opacity.
- **Dark** (`illus_<name>_dark.svg`, on `#141218`): a deep muted violet ground (`#2A2436`) instead
  of a light patch, motif slightly desaturated and lower in value (e.g. lavender `#9C8BC4`,
  apricot `#D08E5E`, rose `#C78AA3`, sage `#7FA88D`).
- **Night** (`illus_<name>_night.svg`, on `#0D0907`): warm and dim, no lavender, violet or blue. A
  dim brown ground (`#241A14`); amber-brown `#9C7A55`, soft amber `#A87C5C`, dusty rose `#A4726B`
  and muted olive `#858363`, with deep browns for details. No fill is above relative luminance
  0.25, below the Night text maximum of about 0.38.

Usage rules (DESIGN_SYSTEM.md §8.9, SCREENS.md):
- Draw them with `LbIllustrationImage(LbIllustration.X)` or `lbIllustrationPainter(...)`
  (`core/designsystem/.../component/Illustrations.kt`). These pick the variant from the **app**
  theme (`LittleBloomTheme.resolvedTheme`, i.e. the user's ThemeMode and the Night schedule), not the
  system setting, so do not use Compose resource `-dark` qualifiers.
- Never draw them with `Icon` or a `ColorFilter`: that tints them to a single grey.
- They are decorative, so use `contentDescription = null`.
- They are shown in Night too, using the Night variant.
- Drop illustrations at font scale ≥ 1.5.
- Never use them on the emergency screens.

`previews/` holds rendered PNGs: per-theme renders (`illus_<name>_<theme>.png`, each showing that
theme's variant on its surface), `illustrations_sheet.png` (rows = illustrations, columns = Light,
Dark, Night; regenerate with `bash art/tools/render_sheet.sh`),
`icon_review_{192,48}.png` (Light, Dark, Night, circle mask, monochrome) and
`vectordrawable_roundtrip_dark.png` (the generated XML rendered back, for verification).

## Constraints for new or changed art

See `briefs/common.md`. In short, use plain SVG with `path`, `circle`, `ellipse`, `rect`,
`line`, `polyline`, `polygon` and `g` (translate, scale or rotate only), and `#RRGGBB` colours.
Do not use filters, masks, clip paths, gradients, text or `<use>`. Keep each file under 15 KB
and use only the palette from `docs/design/DESIGN_SYSTEM.md`.

## Regeneration workflow

```sh
# 1. Design / iterate (Codex as designer; the briefs are in briefs/)
codex exec --sandbox workspace-write -C . "Follow art/briefs/illustrations.md and art/briefs/common.md …"
# 2. Critique round (read-only reviewer on a rendered preview)
echo "<critique prompt>" | codex exec --sandbox read-only -C . -i art/previews/illustrations_sheet.png -
# 3. Convert SVG -> VectorDrawable
for f in art/illus_*.svg; do   # includes the _dark and _night variants
  python3 art/tools/svg2vd.py "$f" \
    "core/designsystem/src/commonMain/composeResources/drawable/$(basename "$f" .svg).xml" \
    --width-dp 120 --height-dp 90
done
sh art/tools/export_launcher.sh
# 5. Verify
python3 art/tools/validate_vd.py          # only <vector>/<group>/<path>, portable attributes
bash art/tools/roundtrip_check.sh         # renders the generated XML back to a PNG sheet
bash art/tools/render_sheet.sh            # per-theme previews + illustrations_sheet.png
./gradlew :androidApp:assembleFossDebug
```
