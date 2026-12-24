#!/usr/bin/env bash
# Eseguito dentro l'emulatore di GitHub Actions: registra i video dimostrativi per le dichiarazioni
# dei permessi su Google Play (scheda App e strumento Foto GPS) in video/raw-*.mp4.
set -euo pipefail
PKG=com.marcosbox.boxsentry
APK=app/build/outputs/apk/debug/app-debug.apk
TEST=app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
mkdir -p video

adb root || true
sleep 3
adb wait-for-device
sleep 20
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS || true
adb shell input keyevent KEYCODE_HOME || true

# Tre foto di esempio con le coordinate GPS nella Galleria.
for f in demo/*.jpg; do adb push "$f" /sdcard/Pictures/; done
adb shell content call --method scan_volume --uri content://media --arg external_primary || true
for f in demo/*.jpg; do
  adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d "file:///sdcard/Pictures/$(basename "$f")" || true
done
sleep 5

adb install -r -g "$APK"
adb install -r -g "$TEST"
# Interfaccia in inglese per i revisori di Google.
adb shell cmd locale set-app-locales "$PKG" --locales en-US || true

record() {
  local name=$1 test=$2
  adb shell rm -f /sdcard/rec.mp4
  adb shell screenrecord --size 720x1600 --bit-rate 6000000 --time-limit 170 /sdcard/rec.mp4 &
  local rec=$!
  sleep 2
  OUT=$(adb shell am instrument -w -e class "$PKG.PlayVideoTest#$test" "$PKG.test/androidx.test.runner.AndroidJUnitRunner")
  echo "$OUT"
  sleep 1
  adb shell pkill -INT screenrecord || true
  wait $rec || true
  sleep 3
  adb pull /sdcard/rec.mp4 "video/raw-$name.mp4"
  if ! echo "$OUT" | grep -q "^OK ("; then
    echo "::error::Registrazione $name non riuscita"
    adb logcat -d -t 300 '*:E' || true
    exit 1
  fi
}

record apps appsTab
record photos photosTool
ls -la video
