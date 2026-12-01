#!/bin/sh
set -eu
cd "$(dirname "$0")/../.."
android_res=androidApp/src/main/res
mkdir -p "$android_res/drawable-nodpi"
magick art/icon/otter-family.webp -resize 254x254 -gravity center -background none -extent 432x432 -strip -quality 94 "$android_res/drawable-nodpi/lb_launcher_otters.webp"
magick art/icon/otter-family.webp -resize 820x820 -gravity center -background '#CBB9DE' -extent 1024x1024 -alpha remove -alpha off -strip art/ios/AppIcon-1024.png
cp art/ios/AppIcon-1024.png iosApp/iosApp/Resources/Assets.xcassets/AppIcon.appiconset/AppIcon-1024.png
python3 art/tools/svg2vd.py art/icon/ic_launcher_monochrome.svg "$android_res/drawable/ic_launcher_monochrome.xml"
