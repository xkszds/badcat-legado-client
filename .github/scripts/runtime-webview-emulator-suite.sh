#!/usr/bin/env bash
# Run the complete emulator-side acceptance sequence in one Bash process.
# android-emulator-runner splits multiline script inputs into separate shells;
# keeping state and heredocs in this checked-in script prevents lost statuses.
set +e

api_level="${1:-}"
if [[ "$api_level" != "28" && "$api_level" != "35" ]]; then
  echo "Usage: $0 <28|35>" >&2
  exit 64
fi

diagnostics_dir="build/runtime-2.3-webview-api${api_level}"
mkdir -p "$diagnostics_dir"

preserve_android_test_results() {
  local destination="$1"
  rm -rf "$destination"
  mkdir -p "$destination"
  if [[ -d "app/build/outputs/androidTest-results/connected" ]]; then
    cp -a "app/build/outputs/androidTest-results/connected" "$destination/output-connected" || return 1
  else
    echo "Missing Android connected-test XML output before the next instrumentation invocation" >&2
    return 1
  fi
  if [[ -d "app/build/reports/androidTests/connected" ]]; then
    cp -a "app/build/reports/androidTests/connected" "$destination/reports-connected" || return 1
  fi
}

# Wait for ADB transport and Android boot completion instead of treating the
# emulator's brief startup 'offline' state as a product/test failure.
device_ready=0
for attempt in $(seq 1 90); do
  state="$(adb -s "$ANDROID_SERIAL" get-state 2>&1)"
  state_status=$?
  if [[ $state_status -eq 0 && "$state" == "device" ]]; then
    boot="$(adb -s "$ANDROID_SERIAL" shell getprop sys.boot_completed 2>&1)"
    boot_status=$?
    if [[ $boot_status -eq 0 && "$boot" == "1" ]]; then
      device_ready=1
      break
    fi
  fi
  sleep 2
done
adb version > "$diagnostics_dir/adb-version.txt" 2>&1
adb devices -l > "$diagnostics_dir/adb-devices.txt" 2>&1
printf 'serial=%s\nready=%s\nlast_state=%s\nlast_boot=%s\n' \
  "$ANDROID_SERIAL" "$device_ready" "$state" "$boot" > "$diagnostics_dir/adb-readiness.txt"
if [[ $device_ready -ne 1 ]]; then
  adb -s "$ANDROID_SERIAL" logcat -d -b all -t 4000 \
    > "$diagnostics_dir/adb-boot-failure-logcat.txt" 2>&1
  echo "Android emulator did not become ready within 180 seconds"
  exit 1
fi

RUNTIME_WEBVIEW_REPORT_DIR="$diagnostics_dir" EXPECTED_WEBVIEW_SDK="$api_level" \
  SKIP_PUBLIC_LEGADO_E2E=1 bash .github/scripts/runtime-webview-provider-probe.sh
probe_status=$?

bash .github/scripts/verify-rule-analyzer-instrumentation-results.sh "$api_level"
rule_status=$?
rule_evidence_status=0
preserve_android_test_results "$diagnostics_dir/rule-analyzer-results" || rule_evidence_status=$?

gradle --no-daemon :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=app.badcat.client.runtime.SlotMapApi28CompatibilityProbeTest
slotmap_status=$?
slotmap_evidence_status=0
preserve_android_test_results "$diagnostics_dir/slotmap-api28-compatibility-results" || slotmap_evidence_status=$?

gradle --no-daemon :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=app.badcat.client.runtime.AndroidSourceWebViewHostInstrumentedTest
webview_status=$?
webview_evidence_status=0
preserve_android_test_results "$diagnostics_dir/webview-host-results" || webview_evidence_status=$?

source_e2e_status=0
source_report_status=0
source_evidence_status=0
network_import_status=0
network_import_report_status=0
network_import_evidence_status=0
if [[ "$api_level" == "35" ]]; then
  source_dir="build/public-source-e2e-api35"
  mkdir -p "$source_dir"
  adb logcat -c
  gradle --no-daemon :app:connectedDebugAndroidTest \
    -Pandroid.testInstrumentationRunnerArguments.class=app.badcat.client.runtime.PublicLegadoSourcesEndToEndInstrumentedTest
  source_e2e_status=$?
  preserve_android_test_results "$source_dir/instrumentation-results" || source_evidence_status=$?
  adb logcat -d -s BadcatLegadoE2E:I > "$source_dir/logcat-report.txt" 2>&1
  capture_status=$?
  if [[ $capture_status -ne 0 || ! -s "$source_dir/logcat-report.txt" ]]; then
    echo "Public-source E2E logcat report capture failed"
    source_report_status=1
  else
    python3 .github/scripts/validate-public-source-e2e-report.py \
      "$source_dir/logcat-report.txt" "$source_dir/report.json"
    source_report_status=$?
  fi

  network_dir="$source_dir/network-import"
  mkdir -p "$network_dir"
  adb logcat -c
  gradle --no-daemon :app:connectedDebugAndroidTest \
    -Pandroid.testInstrumentationRunnerArguments.class=app.badcat.client.NetworkBookSourceImportInstrumentedTest
  network_import_status=$?
  preserve_android_test_results "$network_dir/instrumentation-results" || network_import_evidence_status=$?
  adb logcat -d -s BadcatBookSourceImport:I > "$network_dir/logcat-report.txt" 2>&1
  network_capture_status=$?
  if [[ $network_capture_status -ne 0 || ! -s "$network_dir/logcat-report.txt" ]] || \
     ! grep -q "REPORT_PART=" "$network_dir/logcat-report.txt"; then
    echo "Network aggregate import report capture failed"
    network_import_report_status=1
  fi
fi

printf 'API%s_PROBE_STATUS=%s RULE_ANALYZER_STATUS=%s RULE_EVIDENCE_STATUS=%s SLOTMAP_STATUS=%s SLOTMAP_EVIDENCE_STATUS=%s WEBVIEW_INSTRUMENTATION_STATUS=%s WEBVIEW_EVIDENCE_STATUS=%s SOURCE_E2E_STATUS=%s SOURCE_EVIDENCE_STATUS=%s SOURCE_REPORT_STATUS=%s NETWORK_IMPORT_STATUS=%s NETWORK_IMPORT_EVIDENCE_STATUS=%s NETWORK_IMPORT_REPORT_STATUS=%s\n' \
  "$api_level" "$probe_status" "$rule_status" "$rule_evidence_status" "$slotmap_status" "$slotmap_evidence_status" "$webview_status" "$webview_evidence_status" "$source_e2e_status" "$source_evidence_status" "$source_report_status" "$network_import_status" "$network_import_evidence_status" "$network_import_report_status"

if [[ $probe_status -ne 0 || $rule_status -ne 0 || $rule_evidence_status -ne 0 || \
      $slotmap_status -ne 0 || $slotmap_evidence_status -ne 0 || \
      $webview_status -ne 0 || $webview_evidence_status -ne 0 || \
      $source_e2e_status -ne 0 || $source_evidence_status -ne 0 || $source_report_status -ne 0 || \
      $network_import_status -ne 0 || $network_import_evidence_status -ne 0 || $network_import_report_status -ne 0 ]]; then
  adb -s "$ANDROID_SERIAL" logcat -d -b all -t 5000 \
    > "$diagnostics_dir/adb-failure-logcat.txt" 2>&1
  exit 1
fi
exit 0
