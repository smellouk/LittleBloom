#!/bin/sh
# Uploads dSYMs to Crashlytics. Does nothing unless a GoogleService-Info.plist was bundled and the
# build produced a dSYM (Release), so local and PR builds never talk to the network.
set -eu

PLIST="$TARGET_BUILD_DIR/$UNLOCALIZED_RESOURCES_FOLDER_PATH/GoogleService-Info.plist"
if [ ! -f "$PLIST" ]; then
  echo "No GoogleService-Info.plist in bundle; skipping dSYM upload"
  exit 0
fi
if [ "${DEBUG_INFORMATION_FORMAT:-}" != "dwarf-with-dsym" ]; then
  echo "No dSYM for this configuration; skipping dSYM upload"
  exit 0
fi

RUN="${BUILD_DIR%/Build/*}/SourcePackages/checkouts/firebase-ios-sdk/Crashlytics/run"
if [ ! -x "$RUN" ]; then
  echo "warning: Crashlytics run script not found at $RUN; skipping dSYM upload"
  exit 0
fi
"$RUN"
