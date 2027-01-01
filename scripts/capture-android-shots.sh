#!/usr/bin/env bash
# Captures the app's screens on the running emulator. The emulator action runs
# each line of an inline script in its own shell, so this lives in a file and is
# called once.
set -euo pipefail

APK=$(ls android/app/build/outputs/apk/debug/*.apk | head -1)
echo "apk=$APK"
adb install -r "$APK"
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0

mkdir -p shots
adb shell pm clear com.bloodlang.recall || true
adb shell am start -n com.bloodlang.recall/com.example.MainActivity
sleep 6
adb exec-out screencap -p > shots/android-onboarding.png

for s in library import progress settings examDetail quizRunner quizResults languagePicker; do
  adb shell am force-stop com.bloodlang.recall
  adb shell am start -n com.bloodlang.recall/com.example.MainActivity --es recallShot "$s"
  sleep 8
  adb exec-out screencap -p > "shots/android-$s.png"
  echo "captured $s"
done
ls -la shots
