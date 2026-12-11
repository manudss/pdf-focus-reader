#!/usr/bin/env bash
set -euo pipefail
mkdir -p combined-test-smoke
stable="$(mktemp --suffix=.apk)"
trap 'rm -f "$stable"' EXIT
curl -fLsS --retry 2 --max-time 60 'https://github.com/manudss/pdf-focus-reader/releases/download/v1.0.7/pdf-focus-reader-1.0.7-x86_64.apk' -o "$stable"
BT="$ANDROID_HOME/build-tools/36.0.0"
TEST=signed-test/pdf-focus-test-0.10.19-x86_64.apk
"$BT/apksigner" verify --print-certs "$TEST" | tee combined-test-smoke/test-signature.txt
grep -q 'certificate SHA-256 digest: bbdae9f61a83de058513b89ba9e57af2ac2e29831a5c25e7445a30c7e8f0ea16' combined-test-smoke/test-signature.txt
adb install "$stable"
adb install --no-incremental "$TEST"
for package in com.pdffocus.reader.test com.pdffocus.reader; do
  adb shell pm path "$package" | grep '^package:'
  adb shell dumpsys package "$package" > "combined-test-smoke/$package.txt"
  adb shell am start -W -n "$package/com.pdffocus.reader.MainActivity" | tee "combined-test-smoke/$package-launch.txt"
  grep -q 'Status: ok' "combined-test-smoke/$package-launch.txt"
done
grep -q 'versionName=0.10.19-test' combined-test-smoke/com.pdffocus.reader.test.txt
grep -q 'versionCode=20 ' combined-test-smoke/com.pdffocus.reader.test.txt
grep -q 'versionName=1.0.7' combined-test-smoke/com.pdffocus.reader.txt
adb shell am force-stop com.pdffocus.reader
adb shell am start -W -n com.pdffocus.reader.test/com.pdffocus.reader.MainActivity
for attempt in $(seq 1 25); do
  adb shell uiautomator dump /sdcard/combined-test.xml || true
  adb pull /sdcard/combined-test.xml combined-test-smoke/test-ui.xml || true
  if grep -q 'package="com.pdffocus.reader.test"' combined-test-smoke/test-ui.xml; then break; fi
  sleep 1
done
grep -q 'package="com.pdffocus.reader.test"' combined-test-smoke/test-ui.xml
adb exec-out screencap -p > combined-test-smoke/test-installed.png
