#!/usr/bin/env bash
set -Eeuo pipefail

SERIAL="${ANDROID_SERIAL:-emulator-5554}"
adb -s "$SERIAL" wait-for-device

BOOTED=""
for attempt in $(seq 1 90); do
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

# sys.boot_completed can become 1 while framework services are still unavailable.
# Verify PackageManager and ActivityManager before Gradle tries to install the test APK.
SERVICES_READY="false"
for attempt in $(seq 1 90); do
  PACKAGE_SERVICE="$(adb -s "$SERIAL" shell service check package 2>/dev/null | tr -d '\r' || true)"
  ACTIVITY_SERVICE="$(adb -s "$SERIAL" shell service check activity 2>/dev/null | tr -d '\r' || true)"
  if [[ "$PACKAGE_SERVICE" == *"found"* && "$ACTIVITY_SERVICE" == *"found"* ]] &&
     adb -s "$SERIAL" shell cmd package list packages >/dev/null 2>&1 &&
     adb -s "$SERIAL" shell am get-current-user >/dev/null 2>&1; then
    SERVICES_READY="true"
    break
  fi
  sleep 2
done

if [[ "$SERVICES_READY" != "true" ]]; then
  echo "Android emulator boot property completed, but PackageManager/ActivityManager did not become ready."
  echo "Package service: ${PACKAGE_SERVICE:-unavailable}"
  echo "Activity service: ${ACTIVITY_SERVICE:-unavailable}"
  adb -s "$SERIAL" logcat -d -t 500 || true
  exit 1
fi

echo "Android framework services are ready. Running R-Billing feature tests..."
gradle :app:connectedDebugAndroidTest --stacktrace

echo "Re-installing and launching the app for a final smoke check..."
gradle :app:installDebug
adb -s "$SERIAL" shell am force-stop com.rider.invoxa || true
adb -s "$SERIAL" shell am start -n com.rider.invoxa/.MainActivity
sleep 5

if ! adb -s "$SERIAL" shell pidof com.rider.invoxa >/dev/null 2>&1; then
  echo "R-Billing process was not running after feature tests."
  adb -s "$SERIAL" logcat -d -t 1000 || true
  exit 1
fi

echo "R-Billing instrumented feature tests and final launch check completed."
