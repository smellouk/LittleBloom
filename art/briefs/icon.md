# Brief: app icon

Read art/briefs/common.md first (palette, constraints, preview workflow).

Design the Little Bloom app icon: a simple, calm, friendly mark. Concept direction: a small
sprouting bloom/bud (2 leaves + a rounded bud or soft 3-5-petal bloom) with a subtle heart or
droplet hint (e.g. the bud is heart/droplet shaped, or a tiny heart in the centre). Bold, simple
silhouette that reads at 48 px: at most ~6 shapes, no thin lines under 4 units, no tiny details.
No text, no medical cross, no baby face.

Write these files (all viewBox="0 0 108 108", Android adaptive icon grid):
1. art/icon/ic_launcher_foreground.svg: transparent background; ALL artwork inside the central
   66x66 safe zone (x,y within 21..87), ideally visually ~ 56 units tall, optically centred.
2. art/icon/ic_launcher_background.svg: a single full-bleed rect, one flat colour. Choose between
   warm cream #FFF6EE or soft lavender #EADDFF (pick whichever gives the foreground the best
   contrast and calmest feel; you may tune the hex slightly within the palette family).
3. art/icon/ic_launcher_monochrome.svg: same silhouette as the foreground as ONE solid colour
   #000000 (shapes may be merged; inner detail expressed as cut-outs via fill-rule evenodd or gaps),
   same safe zone. This is the Android 13 themed-icon layer, so it must read as a single-colour glyph.
4. art/icon/app_icon_full.svg: viewBox 0 0 108 108, background + foreground composed (used to
   produce the 1024 iOS PNG). No rounded corners.

Preview: render app_icon_full at 48x48 and 192x192 and also masked as a circle; check legibility
at 48 px and refine. Previews in art/previews/icon_*.png.
