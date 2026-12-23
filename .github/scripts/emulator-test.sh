#!/usr/bin/env bash
# Eseguito dentro l'emulatore di GitHub Actions: installa l'app, lancia la prova in inglese e in italiano
# e scarica gli screenshot in shots/<lingua>/.
set -euo pipefail
PKG=com.marcosbox.boxsentry
APK=app/build/outputs/apk/debug/app-debug.apk
TEST=app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk

adb root || true
sleep 3
adb wait-for-device
for L in en-US it-IT; do
  adb uninstall "$PKG" >/dev/null 2>&1 || true
  adb install -r -g "$APK"
  adb install -r -g "$TEST"
  OUT=$(adb shell am instrument -w -e lang "$L" "$PKG.test/androidx.test.runner.AndroidJUnitRunner")
  echo "$OUT"
  mkdir -p "shots/$L"
  adb pull "/sdcard/Android/data/$PKG/files/screenshots/." "shots/$L/" || true
  ls -la "shots/$L" || true
  if ! echo "$OUT" | grep -q "^OK ("; then
    echo "::error::La prova sull'emulatore ($L) non è riuscita"
    adb logcat -d -s BoxSentrySmoke:* | tail -200 || true
    adb logcat -d -t 400 '*:E' || true
    exit 1
  fi
done
