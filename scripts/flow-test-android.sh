#!/usr/bin/env bash
# End-to-end probe, the Android twin of the iOS flow test: import a live Google
# Form, learn its answers, kill the app, cold start it and confirm the answers
# are still saved. Needs FORM_URL in the environment.
set -euo pipefail

PKG=com.bloodlang.recall
ACT=$PKG/com.example.MainActivity
FORM_URL="${FORM_URL:?FORM_URL is required}"
OUT=flow-results
mkdir -p "$OUT"

read_file() {
  adb shell run-as "$PKG" cat "files/$1" 2>/dev/null | tr -d '\r'
}

wait_for_file() {
  local name=$1 tries=$2
  for _ in $(seq 1 "$tries"); do
    local body
    body=$(read_file "$name")
    if [ -n "$body" ]; then echo "$body"; return 0; fi
    sleep 3
  done
  return 1
}

echo "== fresh install state"
adb shell pm clear "$PKG" >/dev/null || true
adb shell run-as "$PKG" rm -f files/flowtest.json files/flowcheck.json 2>/dev/null || true

echo "== learn: importing $FORM_URL"
adb shell am start -n "$ACT" --es recallFlowTest "$FORM_URL" >/dev/null
FLOWTEST=$(wait_for_file flowtest.json 60) || { echo "flowtest.json never appeared"; exit 1; }
echo "$FLOWTEST" | tee "$OUT/android-flowtest.json"
adb exec-out screencap -p > shots/android-flow-learned.png || true

echo "== cold start: reading the saved store back"
adb shell am force-stop "$PKG"
sleep 2
adb shell am start -n "$ACT" --es recallFlowCheck 1 >/dev/null
FLOWCHECK=$(wait_for_file flowcheck.json 30) || { echo "flowcheck.json never appeared"; exit 1; }
echo "$FLOWCHECK" | tee "$OUT/android-flowcheck.json"
adb exec-out screencap -p > shots/android-flow-after-relaunch.png || true

python3 - "$OUT/android-flowtest.json" "$OUT/android-flowcheck.json" <<'PY'
import json, sys
learned = json.load(open(sys.argv[1]))
saved = json.load(open(sys.argv[2]))
print("learned:", learned.get("answersFound"), "of", learned.get("totalQuestions"))
print("after relaunch:", saved.get("answersInSavedExam"), "of", saved.get("totalQuestions"))
assert learned.get("answersFound", -1) > 0, "no answers learned"
assert saved.get("answersInSavedExam") == learned.get("answersFound"), "answers did not survive the relaunch"
print("OK: learned and persisted")
PY
