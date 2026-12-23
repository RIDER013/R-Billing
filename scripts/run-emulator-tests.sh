#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="${GITHUB_WORKSPACE:-$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)}"
cd "$REPO_ROOT"
pwd

SERIAL="${ANDROID_SERIAL:-emulator-5554}"
adb start-server
adb reconnect offline || true

for attempt in $(seq 1 180); do
  device_state="$(adb -s "$SERIAL" get-state 2>/dev/null || true)"
  if [[ "$device_state" == "offline" ]]; then
    adb reconnect offline || true
  fi
  if [[ "$device_state" == "device" ]]; then
    boot_state="$(adb -s "$SERIAL" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
    if [[ "$boot_state" == "1" ]] &&
       adb -s "$SERIAL" shell cmd package list packages >/dev/null 2>&1 &&
       adb -s "$SERIAL" shell settings get global window_animation_scale >/dev/null 2>&1; then
      echo "Android emulator and system services are ready on $SERIAL."
      break
    fi
  fi
  if [[ "$attempt" -eq 180 ]]; then
    echo "Emulator/ADB did not become ready in time (last state: ${device_state:-unknown})." >&2
    adb devices -l || true
    adb -s "$SERIAL" logcat -d -t 500 || true
    exit 1
  fi
  sleep 5
done

gradle :app:connectedDebugAndroidTest --no-daemon --stacktrace
