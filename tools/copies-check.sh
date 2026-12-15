#!/usr/bin/env bash
# Runs Gradle tasks into build-copies, one run at a time, and prints only the end of the output.
# Usage: tools/check.sh [tasks...]   (default: compileJava)
cd "$(dirname "$0")/.." || exit 1
lock=build-copies.lock
find "$lock" -maxdepth 0 -mmin +20 -exec rmdir {} \; 2>/dev/null
until mkdir "$lock" 2>/dev/null; do sleep 5; done
trap 'rmdir "$lock"' EXIT
[ $# -eq 0 ] && set -- compileJava
./gradlew.bat --no-daemon --console=plain -q -I tools/copies-build.gradle "$@" 2>&1 \
  | grep -vE '^(Note: |warning: \[options\]|$)' | tail -n 60
echo "check.sh exit: ${PIPESTATUS[0]}"
