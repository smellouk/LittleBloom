#!/bin/bash
# Package the Release-iphoneos product for re-signing by AltStore Classic.
set -euo pipefail
app=${1:?Pass the built LittleBloom.app}
output=${2:?Pass an output directory}
mkdir -p "$output"
output=$(cd "$output" && pwd)
stage=$(mktemp -d)
trap 'rm -rf "$stage"' EXIT
mkdir "$stage/Payload"
ditto "$app" "$stage/Payload/LittleBloom.app"
app="$stage/Payload/LittleBloom.app"
widget="$app/PlugIns/FeedingActivityWidget.appex"
test -d "$widget"
for bundle in "$widget" "$app"; do
  plist="$bundle/Info.plist"
  [[ $(plutil -extract DTPlatformName raw "$plist") == iphoneos ]]
  executable=$(plutil -extract CFBundleExecutable raw "$plist")
  xcrun lipo "$bundle/$executable" -verify_arch arm64
done
# Carry the requested entitlements for inspection before personal re-signing.
find "$app" -depth \( -name '*.framework' -o -name '*.dylib' \) -exec codesign --force --sign - {} \;
codesign --force --sign - --entitlements iosApp/Configuration/Widget.entitlements "$widget"
codesign --force --sign - --entitlements iosApp/iosApp/iosApp.entitlements "$app"
codesign --verify --deep --strict "$app"
version=$(plutil -extract CFBundleShortVersionString raw "$app/Info.plist")
if [[ ${GITHUB_REF_TYPE:-} == tag && ${GITHUB_REF_NAME:-} != "v$version" ]]; then
  echo "The IPA version does not match the release tag." >&2
  exit 1
fi
ipa="LittleBloom-$version.ipa"
(cd "$stage" && /usr/bin/zip -qry "$ipa" Payload)
mv "$stage/$ipa" "$output/$ipa"
(cd "$output" && shasum -a 256 "$ipa" > "$ipa.sha256")
python3 scripts/altstore-source.py "$app" "$output/$ipa" > "$output/altstore.json"
