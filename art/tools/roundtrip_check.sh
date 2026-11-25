#!/usr/bin/env bash
# Converts the generated VectorDrawables back to SVG and renders a contact sheet on the Dark
# background, so the Android output can be eyeballed against the source SVGs.
# usage: art/tools/roundtrip_check.sh   (run from the repo root; needs python3 + ImageMagick)
set -euo pipefail
out=$(mktemp -d)
for f in core/designsystem/src/commonMain/composeResources/drawable/illus_*.xml \
         androidApp/src/main/res/drawable/ic_launcher_*.xml; do
  n=$(basename "$f" .xml)
  python3 art/tools/vd2svg.py "$f" "$out/$n.svg"
  magick -background '#141218' -density 192 "$out/$n.svg" -flatten "$out/$n.png"
done
magick montage "$out"/*.png -tile 5x -geometry 240x180+6+6 -background '#55505a' \
  art/previews/vectordrawable_roundtrip_dark.png
echo "wrote art/previews/vectordrawable_roundtrip_dark.png"
