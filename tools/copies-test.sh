#!/usr/bin/env bash
# Visits copies in a hidden client and prints what it found. Usage: tools/copies-test.sh 2,3,4   (nothing for all of them)
# tools/copies-test.sh fight 16,19 [seconds]  plays the fights and the gear of those copies (all of them with no list); findings go to build-copies/copyfight.txt
# tools/copies-test.sh play  plays them through once instead; any other test name after play: runs that, as in play:smoke,menus
cd "$(dirname "$0")/.." || exit 1
test=copies; case "$1" in play) test=copyplay; set -- "" "$2";; play:*) test="${1#play:}"; set -- "" "$2";; fight) test=copyfight; set -- "$2" "$3";; esac
export CC_COPIES="$1"
rm -f build-copies/run/clientGameTest/screenshots/copy-* build/run/clientGameTest/screenshots/copy-*
# A chunk that cannot be made leaves the client waiting for ever, so the run is ended as soon as the log says so.
( while sleep 5; do if grep -q 'Exception generating new chunk' build-copies/hidden-desktop.log 2>/dev/null; then sleep 3; powershell.exe -NoProfile -Command "Get-CimInstance Win32_Process -Filter \"name='java.exe'\" | Where-Object { \$_.CommandLine -like '*civilcraft.test=*' -and \$_.CommandLine -like '*copies-rework*' } | ForEach-Object { Stop-Process -Id \$_.ProcessId -Force }"; exit; fi; done ) &
watch=$!
rm -f build-copies/hidden-desktop.log
powershell.exe -NoProfile -File tools/run-hidden.ps1 -Command '.\gradlew.bat --no-daemon --console=plain --init-script tools/copies-build.gradle runClientGameTest -Ptests='"$test" -Log 'build-copies\hidden-desktop.log' -TimeoutSeconds "${2:-$([ "$test" = copyfight ] && echo 4800 || echo 1500)}"
code=$?; kill $watch 2>/dev/null; echo "exit $code"
grep -E '\[copies\]|\[copyplay\]|\[copyfight\]|^Caused|AssertionError|IllegalState|IllegalArgument|/ERROR\]|crash' build-copies/hidden-desktop.log | cut -c1-600 | sort -u | head -60
find . -name 'copy-*.png' -newer tools/copies-test.sh 2>/dev/null | head -40
