#!/usr/bin/env bash
# Installs a release APK on the connected emulator and fails unless the Welcome screen opens.
# Release builds are minified, so they can crash where the debug build used by the E2E suite works.
set -euo pipefail

apk=${1:?Usage: check-apk-launch.sh <apk>}
package=io.github.smellouk.littlebloom

# A slow emulator can show "System UI isn't responding" on top of the app, which hides its screen.
adb shell settings put global hide_error_dialogs 1
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null

adb install "$apk"
adb logcat -b crash -c
adb shell am start -W -n "$package/.android.MainActivity"

opened=false
for _ in $(seq 20); do
  # A dump can fail while the screen is moving, so try again.
  screen=$(adb exec-out uiautomator dump /dev/tty 2>/dev/null || true)
  if [[ "$screen" == *'resource-id="onboarding_next"'* ]]; then
    opened=true
    break
  fi
  sleep 2
done

# The widget and its background work start with the process, a little after the first screen.
sleep 5
crashes=$(adb logcat -b crash -d)
if [[ "$opened" != true || "$crashes" == *"$package"* ]] || ! adb shell pidof "$package" >/dev/null; then
  echo "$crashes"
  adb shell dumpsys window | grep mCurrentFocus || true
  echo "::error::The release APK does not open on a clean install."
  exit 1
fi
echo "The release APK opens."
