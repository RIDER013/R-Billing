#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="${GITHUB_WORKSPACE:-$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)}"
cd "$REPO_ROOT"
pwd
ls -la gradlew

SERIAL="${ANDROID_SERIAL:-emulator-5554}"
adb -s "$SERIAL" wait-for-device

for attempt in $(seq 1 120); do
  boot_state="$(adb -s "$SERIAL" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
  if [[ "$boot_state" == "1" ]] &&
     adb -s "$SERIAL" shell cmd package list packages >/dev/null 2>&1 &&
     adb -s "$SERIAL" shell settings get global window_animation_scale >/dev/null 2>&1; then
    echo "Android emulator system services are ready."
    break
  fi
  if [[ "$attempt" -eq 120 ]]; then
    echo "Emulator system services did not become ready in time." >&2
    adb -s "$SERIAL" devices -l || true
    adb -s "$SERIAL" logcat -d -t 500 || true
    exit 1
  fi
  sleep 5
done

./gradlew :app:connectedDebugAndroidTest --stacktrace
