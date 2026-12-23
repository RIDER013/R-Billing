#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="${GITHUB_WORKSPACE:-$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)}"
cd "$REPO_ROOT"
pwd

SERIAL="${ANDROID_SERIAL:-emulator-5554}"
EXPECTED_API="${ANDROID_EXPECTED_API_LEVEL:-}"
READY_STABLE_CHECKS=6
READINESS_TIMEOUT_SECONDS=900

adb_shell() {
  adb -s "$SERIAL" shell "$@"
}

system_server_pid() {
  adb_shell pidof system_server 2>/dev/null | tr -d '\r' | awk '{print $1}'
}

boot_event_pid() {
  adb -s "$SERIAL" logcat -b events -d -v threadtime 2>/dev/null |
    awk '$6 ~ /^boot_progress_enable_screen:?$/ { pid=$3 } END { print pid }'
}

service_is_ready() {
  local service_name="$1"
  local result
  result="$(adb_shell service check "$service_name" 2>/dev/null || true)"
  [[ "$result" == *"found"* ]]
}

package_manager_is_ready() {
  local output
  output="$(adb_shell cmd package list packages 2>&1)" || return 1
  [[ "$output" == *"package:"* ]] && [[ "$output" != *"Service package: not found"* ]]
}

dump_framework_diagnostics() {
  echo "----- Android framework diagnostics -----" >&2
  echo "sys.boot_completed: $(adb_shell getprop sys.boot_completed 2>&1 || true)" >&2
  echo "system_server PID: $(system_server_pid || true)" >&2
  echo "zygote state: $(adb_shell getprop init.svc.zygote 2>&1 || true)" >&2
  echo "zygote64 state: $(adb_shell getprop init.svc.zygote64 2>&1 || true)" >&2
  adb_shell service list 2>&1 | grep -E 'settings|package|activity' | tail -30 >&2 || true
  echo "----- Framework boot events -----" >&2
  adb -s "$SERIAL" logcat -b events -d -v threadtime 2>&1 |
    grep -E 'boot_progress_(start|system_run|ams_ready|enable_screen)' | tail -40 >&2 || true
  echo "----- Crash buffer -----" >&2
  adb -s "$SERIAL" logcat -b crash -d -t 500 2>&1 | tail -200 >&2 || true
  echo "----- System server failures -----" >&2
  adb -s "$SERIAL" logcat -b system -d -t 1000 2>&1 |
    grep -Ei 'FATAL EXCEPTION IN SYSTEM PROCESS|system_server.*(died|crash|fatal)|watchdog|lowmemorykiller|lmkd' |
    tail -120 >&2 || true
  echo "----- End diagnostics -----" >&2
}

wait_for_framework_ready() {
  local start_time
  start_time="$(date +%s)"
  local stable_checks=0
  local stable_pid=""
  local last_reason="framework not ready"

  echo "Waiting for a fully started, stable Android framework generation..."
  while (( $(date +%s) - start_time < READINESS_TIMEOUT_SECONDS )); do
    local device_state boot_state api_level current_pid ready_event_pid
    device_state="$(adb -s "$SERIAL" get-state 2>/dev/null || true)"

    if [[ "$device_state" == "device" ]]; then
      boot_state="$(adb_shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
      api_level="$(adb_shell getprop ro.build.version.sdk 2>/dev/null | tr -d '\r' || true)"
      current_pid="$(system_server_pid || true)"
      ready_event_pid="$(boot_event_pid || true)"

      if [[ -n "$EXPECTED_API" && -n "$api_level" && "$api_level" != "$EXPECTED_API" ]]; then
        echo "Connected emulator API mismatch: expected $EXPECTED_API, got $api_level." >&2
        return 1
      fi

      if [[ "$boot_state" == "1" && -n "$current_pid" && "$ready_event_pid" == "$current_pid" ]] &&
         service_is_ready settings &&
         service_is_ready package &&
         service_is_ready activity &&
         package_manager_is_ready; then
        if [[ "$current_pid" == "$stable_pid" ]]; then
          ((stable_checks+=1))
        else
          echo "Framework generation ready event confirmed for system_server PID $current_pid."
          stable_pid="$current_pid"
          stable_checks=1
        fi

        if (( stable_checks >= READY_STABLE_CHECKS )); then
          echo "Android framework is stable: serial=$SERIAL api=$api_level system_server_pid=$current_pid."
          return 0
        fi
        last_reason="framework has not remained stable for ${READY_STABLE_CHECKS} checks"
      else
        stable_checks=0
        stable_pid=""
        last_reason="boot/service readiness incomplete (boot=$boot_state pid=${current_pid:-none} ready_event_pid=${ready_event_pid:-none})"
      fi
    else
      stable_checks=0
      stable_pid=""
      last_reason="ADB device state is ${device_state:-unknown}"
    fi

    sleep 5
  done

  echo "Android framework did not become stable within ${READINESS_TIMEOUT_SECONDS}s: $last_reason" >&2
  dump_framework_diagnostics
  return 1
}

run_instrumentation_tests() {
  local attempt=1
  local max_attempts=2
  local log_file="${RUNNER_TEMP:-/tmp}/r-billing-connected-android-test.log"

  while (( attempt <= max_attempts )); do
    wait_for_framework_ready || return $?
    local before_pid after_pid gradle_status
    before_pid="$(system_server_pid || true)"
    echo "Starting connected instrumentation tests (attempt $attempt/$max_attempts, system_server PID $before_pid)."

    set +e
    gradle --no-daemon --max-workers=2 :app:connectedDebugAndroidTest --stacktrace 2>&1 | tee "$log_file"
    gradle_status=${PIPESTATUS[0]}
    set -e

    after_pid="$(system_server_pid || true)"
    if (( gradle_status == 0 )); then
      echo "Connected instrumentation tests completed successfully."
      return 0
    fi

    if (( attempt < max_attempts )) && [[ -n "$before_pid" && -n "$after_pid" && "$before_pid" != "$after_pid" ]]; then
      echo "Detected system_server restart during instrumentation (PID $before_pid -> $after_pid)." >&2
      echo "Waiting for the new framework generation before one controlled retry." >&2
      attempt=$((attempt + 1))
      continue
    fi

    if (( attempt < max_attempts )) &&
       grep -Eq 'ShellCommandUnresponsiveException|Unknown API Level|No compatible devices connected' "$log_file"; then
      echo "Detected transient ADB/device-property unresponsiveness during instrumentation." >&2
      echo "Rechecking framework and device responsiveness before one controlled retry." >&2
      attempt=$((attempt + 1))
      continue
    fi

    echo "Instrumentation failed with exit code $gradle_status; system_server PID before=$before_pid after=$after_pid." >&2
    tail -200 "$log_file" >&2 || true
    dump_framework_diagnostics
    return "$gradle_status"
  done
}

run_instrumentation_tests
