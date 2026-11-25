#!/bin/sh
# Builds the Kotlin `Shared` framework for the current Xcode configuration/SDK into
# shared/build/xcode-frameworks (see FRAMEWORK_SEARCH_PATHS in project.yml).
set -eu

if [ "${OVERRIDE_KOTLIN_BUILD_IDE_SUPPORTED:-}" = "YES" ]; then
  echo "Skipping Gradle build task invocation due to OVERRIDE_KOTLIN_BUILD_IDE_SUPPORTED"
  exit 0
fi

# Xcode doesn't inherit the login shell; find a JDK if none is configured.
if [ -z "${JAVA_HOME:-}" ] && [ -x /usr/libexec/java_home ]; then
  JAVA_HOME="$(/usr/libexec/java_home 2>/dev/null || true)"
  export JAVA_HOME
fi

cd "$SRCROOT/.."
./gradlew :shared:embedAndSignAppleFrameworkForXcode
