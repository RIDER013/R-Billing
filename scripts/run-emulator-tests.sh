#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="${GITHUB_WORKSPACE:-$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)}"
cd "$REPO_ROOT"
pwd

SERIAL="${ANDROID_SERIAL:-emulator-5554}"
EXPECTED_API="${ANDROID_EXPECTED_API_LEVEL:-}"
READY=false

# android-emulator-runner owns emulator and ADB startup; do not restart or
# reconnect its device here, because that can race device discovery.
for attempt in $(seq 1 180); do
  device_state="$(adb -s "$SERIAL" get-state 2>/dev/null || true)"
  if [[ "$device_state" == "device" ]]; then
    boot_state="$(adb -s "$SERIAL" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
    api_level="$(adb -s "$SERIAL" shell getprop ro.build.version.sdk 2>/dev/null | tr -d '\r' || true)"
    if [[ "$boot_state" == "1" ]] && [[ -n "$api_level" ]] &&
       adb -s "$SERIAL" shell cmd package list packages >/dev/null 2>&1; then
      if [[ -n "$EXPECTED_API" && "$api_level" != "$EXPECTED_API" ]]; then
        echo "Connected emulator API mismatch: expected $EXPECTED_API, got $api_level." >&2
        exit 1
      fi
      echo "Android emulator is ready: serial=$SERIAL api=$api_level."
      READY=true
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

if [[ "$READY" != "true" ]]; then
  echo "Emulator readiness check did not complete." >&2
  exit 1
fi

gradle --no-daemon --max-workers=2 :app:connectedDebugAndroidTest --stacktrace
