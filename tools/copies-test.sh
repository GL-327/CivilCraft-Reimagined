#!/usr/bin/env bash
# Visits copies in a hidden client and prints what it found. Usage: tools/copies-test.sh 2,3,4   (nothing for all of them)
cd "$(dirname "$0")/.." || exit 1
export CC_COPIES="$1"
rm -f build-copies/run/clientGameTest/screenshots/copy-* build/run/clientGameTest/screenshots/copy-*
# A chunk that cannot be made leaves the client waiting for ever, so the run is ended as soon as the log says so.
( while sleep 5; do if grep -q 'Exception generating new chunk' build-copies/hidden-desktop.log 2>/dev/null; then sleep 3; powershell.exe -NoProfile -Command "Get-CimInstance Win32_Process -Filter \"name='java.exe'\" | Where-Object { \$_.CommandLine -like '*civilcraft.test=copies*' -and \$_.CommandLine -like '*copies-rework*' } | ForEach-Object { Stop-Process -Id \$_.ProcessId -Force }"; exit; fi; done ) &
watch=$!
rm -f build-copies/hidden-desktop.log
powershell.exe -NoProfile -File tools/run-hidden.ps1 -Command '.\gradlew.bat --no-daemon --console=plain --init-script tools/copies-build.gradle runClientGameTest -Ptests=copies' -Log 'build-copies\hidden-desktop.log' -TimeoutSeconds "${2:-1500}"
code=$?; kill $watch 2>/dev/null; echo "exit $code"
grep -E '\[copies\]|^Caused|AssertionError|IllegalState|IllegalArgument|/ERROR\]|crash' build-copies/hidden-desktop.log | cut -c1-600 | sort -u | head -60
find . -name 'copy-*.png' -newer tools/copies-test.sh 2>/dev/null | head -40
