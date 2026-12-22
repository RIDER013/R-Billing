#!/usr/bin/env bash
set -Eeuo pipefail

SERIAL="${ANDROID_SERIAL:-emulator-5554}"
adb -s "$SERIAL" wait-for-device

BOOTED=""
for attempt in $(seq 1 60); do
  BOOTED="$(adb -s "$SERIAL" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
  if [[ "$BOOTED" == "1" ]]; then
    break
  fi
  sleep 2
done

if [[ "$BOOTED" != "1" ]]; then
  echo "Android emulator did not finish booting."
  adb -s "$SERIAL" logcat -d -t 500 || true
  exit 1
fi

gradle :app:installDebug
adb -s "$SERIAL" shell am start -n com.rider.invoxa/.MainActivity
sleep 10

if ! adb -s "$SERIAL" shell pidof com.rider.invoxa >/dev/null 2>&1; then
  echo "R-Billing process was not running after launch."
  adb -s "$SERIAL" logcat -d -t 1000 || true
  exit 1
fi

echo "R-Billing installed and launched successfully on Android API 36."
