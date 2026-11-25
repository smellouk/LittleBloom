#!/bin/sh
# GoogleService-Info.plist is git-ignored (CI writes it from secrets). Copy it into the app bundle
# only if one exists at iosApp/iosApp/GoogleService-Info.plist; without it the app runs with a
# no-op crash reporter.
set -eu

SRC="$SRCROOT/iosApp/GoogleService-Info.plist"
DEST="$TARGET_BUILD_DIR/$UNLOCALIZED_RESOURCES_FOLDER_PATH/GoogleService-Info.plist"

if [ -f "$SRC" ]; then
  cp "$SRC" "$DEST"
  echo "Copied GoogleService-Info.plist into the app bundle"
else
  rm -f "$DEST"
  echo "No GoogleService-Info.plist; crash reporting is a no-op in this build"
fi
