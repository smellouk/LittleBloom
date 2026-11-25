#!/usr/bin/env bash
# Renders every illustration in its own theme variant on the matching app surface and builds the
# contact sheet (rows = illustrations, columns = Light / Dark / Night).
#   Light: art/illus_<name>.svg       on #FDF8FC
#   Dark:  art/illus_<name>_dark.svg  on #141218
#   Night: art/illus_<name>_night.svg on #0D0907
# usage: art/tools/render_sheet.sh   (run from the repo root; needs ImageMagick)
set -euo pipefail
names="welcome disclaimer notifications backup empty_feeding empty_symptoms empty_growth whats_new"
tiles=()
for n in $names; do
  for theme in light dark night; do
    case $theme in
      light) src="art/illus_$n.svg";        bg='#FDF8FC' ;;
      dark)  src="art/illus_${n}_dark.svg";  bg='#141218' ;;
      night) src="art/illus_${n}_night.svg"; bg='#0D0907' ;;
    esac
    out="art/previews/illus_${n}_${theme}.png"
    magick -background "$bg" -density 384 "$src" -flatten -resize 320x240 "$out"
    tiles+=("$out")
  done
done
magick montage "${tiles[@]}" -tile 3x -geometry 320x240+8+8 -background '#948F99' \
  art/previews/illustrations_sheet.png
echo "wrote art/previews/illustrations_sheet.png"
