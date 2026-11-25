# Little Bloom art brief (common to all assets)

Project: "Little Bloom", an open-source (Apache-2.0), fully offline baby-care companion for tired
parents of a newborn with laryngomalacia (noisy breathing). It is used at 3 am. Mood: calm, soft,
airy, nurturing, reassuring; never clinical, never alarming. Low saturation, rounded friendly
shapes, flat vector, few paths. Original work only.

Hard "no" list: text or letters, medical crosses, red, baby faces, stethoscopes/syringes,
third-party assets, large bright/white areas (the art must not glow on dark screens).

## Palette (sRGB hex); stay within these
- Violet (primary):          #65499C deep, small accents/lines only
- Lavender mid:              #B9A3E3
- Lavender light:            #D0BCFF (small areas only)
- Apricot (warm secondary):  #F0A066 mid, #FFB785 light, #8B4F24 deep
- Peach light:               #FFDCC6 (small areas only)
- Sage green (tertiary):     #8FBF9F mid, #C2ECD2 light (small), #4A6A2C deep
- Teal deep:                 #2B6A64
- Soft rose:                 #E79BB9 mid, #9A3F6A deep
- Neutral grey-violet:       #948F99
- App backgrounds the art sits on: Light #FDF8FC, Dark #141218, Night #0D0907 (warm near-black).
  The art must read on all three. Prefer mid-tone fills; use deep tones only for thin details that
  sit on top of mid-tone shapes (not directly on the background), so nothing disappears on dark.

## Technical constraints (strict)
- Plain SVG 1.1 with a viewBox. No <style>, CSS classes, filters, masks, clipPath, blur,
  patterns, <image>, <text>, <use>, <symbol>, <defs>. Avoid transforms (if used: translate only, on <g>).
  No gradients.
- Allowed elements: svg, g, path, circle, ellipse, rect (rx ok), line, polyline, polygon.
  Allowed attributes: fill, stroke, stroke-width, stroke-linecap, stroke-linejoin, fill-opacity,
  stroke-opacity, fill-rule, plus geometry. Colours as #RRGGBB only.
- Every shape has an explicit fill (or fill="none").
- Converted later to Android VectorDrawable: keep geometry simple (aim < 25 shapes), rounded
  joins/caps, coordinates rounded to 1 decimal.
- File size < 15 KB each (aim < 5 KB).

## Preview and self-iteration
ImageMagick is available. Render and composite previews, e.g.:

    magick -background none -density 384 art/foo.svg -resize 512x512 art/previews/foo.png
    magick -size 512x512 xc:'#141218' art/previews/foo.png -gravity center -composite art/previews/foo_dark.png

Render on all three backgrounds, LOOK at the PNGs (open the image files), and refine at least once
before finishing. Keep previews under art/previews/.
