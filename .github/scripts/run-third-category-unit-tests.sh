#!/usr/bin/env bash
set -uo pipefail

mode="${1:-third-category}"
if [ "$mode" = "--self-test" ]; then
  work_dir=""
elif [ "$mode" = "--full" ]; then
  work_dir="build/app-unit-test-retry"
elif [ "$mode" = "--book-source-import" ]; then
  work_dir="build/booksource-import-test-retry"
elif [ "$mode" = "third-category" ]; then
  work_dir="build/third-category-unit-test-retry"
else
  echo "Usage: $0 [third-category|--full|--book-source-import|--self-test]" >&2
  exit 64
fi
if [ "$mode" != "--self-test" ]; then
  mkdir -p "$work_dir"
  summary="$work_dir/retry-summary.txt"
fi

should_retry_exact_robolectric_429() {
  local log_file="$1"
  local junit_dir="${2:-app/build/test-results/testDebugUnitTest}"

  if grep -Fq 'nativeruntime-dist-compat-1.0.16.jar' "$log_file" &&
    grep -Eq 'HTTP 429|status code 429' "$log_file"; then
    return 0
  fi

  # Gradle's console summary omits the nested IOException message for Robolectric
  # sandbox setup failures; the exact artifact and HTTP status are retained in JUnit XML.
  if [ -d "$junit_dir" ]; then
    while IFS= read -r -d '' report; do
      if grep -Fq 'org.robolectric:android-all-instrumented:9-robolectric-4913185-2-i7' "$report" &&
        grep -Fq 'HTTP response code: 429' "$report"; then
        return 0
      fi
    done < <(find "$junit_dir" -type f -name 'TEST-*.xml' -print0)
  fi

  # Kotlin compiler/Parcelize plugins are resolved before tests execute.
  # Retry only when those exact plugin coordinates are paired with HTTP 429.
  if grep -Eq 'HTTP 429|status code 429|Too Many Requests' "$log_file" &&
    grep -Eq 'kotlin-parcelize-compiler|org\.jetbrains\.kotlin\.android\.gradle\.plugin' "$log_file"; then
    return 0
  fi

  return 1
}

if [ "${1:-}" = "--self-test" ]; then
  temp_dir="$(mktemp -d)"
  trap 'rm -rf "$temp_dir"' EXIT
  mkdir -p "$temp_dir/junit-robolectric" "$temp_dir/junit-unrelated"
  printf '%s\n' "Could not download nativeruntime-dist-compat-1.0.16.jar" "Received status code 429 from server" > "$temp_dir/exact-429.log"
  printf '%s\n' "Could not download unrelated-library.jar" "Received status code 429 from server" > "$temp_dir/other-429.log"
  printf '%s\n' "Execution failed for task" "AssertionError: expected true" > "$temp_dir/assertion.log"
  printf '%s\n' "Could not resolve org.jetbrains.kotlin:kotlin-parcelize-compiler:2.4.20" "Could not download org.jetbrains.kotlin.android.gradle.plugin-2.4.20.jar" "Received status code 429 from server" > "$temp_dir/plugin-429.log"
  printf '%s\n' "Could not download unrelated-plugin.jar" "Received status code 429 from server" > "$temp_dir/unrelated-plugin-429.log"
  cat > "$temp_dir/junit-robolectric/TEST-robolectric.xml" <<'XML'
  <testsuite>
    <failure message="Failed to fetch maven artifact org.robolectric:android-all-instrumented:9-robolectric-4913185-2-i7">
      Caused by: java.io.IOException: Server returned HTTP response code: 429
    </failure>
  </testsuite>
XML
  cat > "$temp_dir/junit-unrelated/TEST-unrelated.xml" <<'XML'
  <testsuite>
    <failure message="unrelated artifact">
      Caused by: java.io.IOException: Server returned HTTP response code: 429
    </failure>
  </testsuite>
XML
  should_retry_exact_robolectric_429 "$temp_dir/exact-429.log" "$temp_dir/no-junit" || { echo "Exact native-runtime 429 must be retryable"; exit 1; }
  should_retry_exact_robolectric_429 "$temp_dir/assertion.log" "$temp_dir/junit-robolectric" || { echo "Exact Robolectric SDK 429 in JUnit XML must be retryable"; exit 1; }
  ! should_retry_exact_robolectric_429 "$temp_dir/other-429.log" "$temp_dir/no-junit" || { echo "Unrelated 429 must not be retryable"; exit 1; }
  ! should_retry_exact_robolectric_429 "$temp_dir/assertion.log" "$temp_dir/junit-unrelated" || { echo "Unrelated JUnit 429 must not be retryable"; exit 1; }
  ! should_retry_exact_robolectric_429 "$temp_dir/assertion.log" "$temp_dir/no-junit" || { echo "Assertion failure must not be retryable"; exit 1; }
  should_retry_exact_robolectric_429 "$temp_dir/plugin-429.log" "$temp_dir/no-junit" || { echo "Exact Kotlin Parcelize/plugin 429 must be retryable"; exit 1; }
  ! should_retry_exact_robolectric_429 "$temp_dir/unrelated-plugin-429.log" "$temp_dir/no-junit" || { echo "Unrelated Maven 429 must not be retryable"; exit 1; }
  echo "RETRY_CLASSIFIER_SELF_TEST=PASS"
  exit 0
fi

if [ "$mode" = "--book-source-import" ]; then
  max_attempts=3
  {
    echo "task=Badcat-owned BookSource import focused tests"
    echo "profile=badcatBookSourceImportFocused"
    echo "max_attempts=$max_attempts"
    echo "status=running"
  } > "$summary"
  for attempt in $(seq 1 "$max_attempts"); do
    rm -rf integration-contract/build/test-results/test app/build/test-results/testDebugUnitTest
    contract_log="$work_dir/contract-attempt-$attempt.log"
    app_log="$work_dir/app-attempt-$attempt.log"
    echo "BOOKSOURCE_IMPORT_ATTEMPT=$attempt/$max_attempts"

    gradle --no-daemon :integration-contract:test \
      --tests 'app.badcat.engine.LegadoBookSourceCodecTest' > "$contract_log" 2>&1
    contract_status=$?
    cat "$contract_log"
    if [ "$contract_status" -ne 0 ]; then
      if [ "$attempt" -lt "$max_attempts" ] && should_retry_exact_robolectric_429 "$contract_log" "integration-contract/build/test-results/test"; then
        delay=$((attempt * 15))
        echo "RETRY_REASON=exact_dependency_http_429"
        echo "RETRY_DELAY_SECONDS=$delay"
        sleep "$delay"
        continue
      fi
      {
        echo "attempts=$attempt"
        echo "status=fail"
        echo "exit_code=$contract_status"
        echo "failure_class=integration_contract_test_failure"
      } >> "$summary"
      exit "$contract_status"
    fi

    gradle --no-daemon :app:testDebugUnitTest \
      --tests 'app.badcat.client.BookSourceNetworkImporterTest' \
      --tests 'app.badcat.client.BookSourceImportCoordinatorTest' \
      --tests 'app.badcat.client.FileBookSourceCatalogLifecycleTest' \
      --tests 'app.badcat.client.FileBookSourceCatalogOrderTest' \
      --tests 'app.badcat.client.runtime.LegadoJsBookSourceExtractorTest' \
      --tests 'app.badcat.client.runtime.RhinoSourceScriptRuntimeTest.sourceRuntimeInstallsPinnedCryptoJsForMainJsAndRuleExecution' \
      --tests 'app.badcat.client.runtime.SourceBookImportUriTest' > "$app_log" 2>&1
    app_status=$?
    cat "$app_log"

    if [ "$app_status" -eq 0 ]; then
      if ! python3 - "$work_dir" <<'PY'
import json
import shutil
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

work_dir = Path(sys.argv[1])
reports = {
    "integration-contract": Path("integration-contract/build/test-results/test"),
    "app": Path("app/build/test-results/testDebugUnitTest"),
}
summary = {}
total_tests = total_failures = total_errors = total_skipped = 0
for module, report_dir in reports.items():
    xml_files = sorted(report_dir.glob("TEST-*.xml")) if report_dir.exists() else []
    if not xml_files:
        raise SystemExit(f"No JUnit XML reports found for {module}: {report_dir}")
    tests = failures = errors = skipped = 0
    destination = work_dir / "junit" / module
    destination.mkdir(parents=True, exist_ok=True)
    for path in xml_files:
        root = ET.parse(path).getroot()
        suites = [root] if root.tag == "testsuite" else (
            list(root.findall("testsuite")) if root.tag == "testsuites" else list(root.findall(".//testsuite"))
        )
        for suite in suites:
            tests += int(suite.attrib.get("tests", "0"))
            failures += int(suite.attrib.get("failures", "0"))
            errors += int(suite.attrib.get("errors", "0"))
            skipped += int(suite.attrib.get("skipped", "0"))
        shutil.copy2(path, destination / path.name)
    if tests <= 0:
        raise SystemExit(f"JUnit reports contain no executed tests for {module}")
    summary[module] = {
        "tests": tests,
        "failures": failures,
        "errors": errors,
        "skipped": skipped,
        "xmlFiles": [path.name for path in xml_files],
    }
    total_tests += tests
    total_failures += failures
    total_errors += errors
    total_skipped += skipped

if total_failures or total_errors:
    raise SystemExit(f"JUnit reports contain {total_failures} failures and {total_errors} errors")
report = {
    "task": "Badcat-owned BookSource import focused tests",
    "status": "pass",
    "tests": total_tests,
    "failures": total_failures,
    "errors": total_errors,
    "skipped": total_skipped,
    "modules": summary,
}
(work_dir / "junit-summary.json").write_text(
    json.dumps(report, ensure_ascii=False, indent=2) + "\n",
    encoding="utf-8",
)
print(f"BOOKSOURCE_IMPORT_JUNIT_TESTS={total_tests} FAILURES={total_failures} ERRORS={total_errors} SKIPPED={total_skipped}")
PY
      then
        {
          echo "attempts=$attempt"
          echo "status=fail"
          echo "exit_code=1"
          echo "failure_class=junit_report_missing_or_inconsistent"
        } >> "$summary"
        exit 1
      fi
      sed -i 's/^status=running$/status=pass/' "$summary"
      {
        echo "attempts=$attempt"
        echo "exit_code=0"
      } >> "$summary"
      exit 0
    fi

    if [ "$attempt" -lt "$max_attempts" ] && should_retry_exact_robolectric_429 "$app_log"; then
      delay=$((attempt * 15))
      echo "RETRY_REASON=exact_robolectric_or_native_runtime_dependency_http_429"
      echo "RETRY_DELAY_SECONDS=$delay"
      sleep "$delay"
      continue
    fi

    {
      echo "attempts=$attempt"
      echo "status=fail"
      echo "exit_code=$app_status"
      if should_retry_exact_robolectric_429 "$app_log"; then
        echo "failure_class=external_maven_429_retry_budget_exhausted"
      else
        echo "failure_class=non_retryable_gradle_failure"
      fi
    } >> "$summary"
    exit "$app_status"
  done
  echo "status=fail" >> "$summary"
  exit 1
fi

max_attempts=3
{
  echo "task=:app:testDebugUnitTest"
  if [ "$mode" = "--full" ]; then
    profile_label="fullAppUnitTestSuite"
  elif [ "$mode" = "--book-source-import" ]; then
    profile_label="badcatBookSourceImportFocused"
  else
    profile_label="badcatThirdCategoryTestProfile"
  fi
  echo "profile=$profile_label"
  echo "max_attempts=$max_attempts"
  echo "retry_condition=exact nativeruntime-dist-compat 429, exact Robolectric android-all-instrumented 429 in JUnit XML, or exact Kotlin Parcelize/compiler plugin 429"
  echo "status=running"
} > "$summary"

for attempt in $(seq 1 "$max_attempts"); do
  log_file="$work_dir/attempt-$attempt.log"
  echo "UNIT_TEST_ATTEMPT=$attempt/$max_attempts"
  if [ "$mode" = "--full" ]; then
    gradle --no-daemon :app:testDebugUnitTest 2>&1 | tee "$log_file"
    status=${PIPESTATUS[0]}
  else
    gradle --no-daemon :app:testDebugUnitTest -PbadcatThirdCategoryTestProfile=true 2>&1 | tee "$log_file"
    status=${PIPESTATUS[0]}
  fi

  if [ "$status" -eq 0 ]; then
    if ! python3 - "$work_dir" "$profile_label" <<'PY'
import json
import shutil
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

work_dir = Path(sys.argv[1])
profile = sys.argv[2]
report_dir = Path("app/build/test-results/testDebugUnitTest")
xml_files = sorted(report_dir.glob("TEST-*.xml")) if report_dir.exists() else []
if not xml_files:
    raise SystemExit("No JUnit XML reports found for :app:testDebugUnitTest")

tests = failures = errors = skipped = 0
for path in xml_files:
    root = ET.parse(path).getroot()
    suites = [root] if root.tag == "testsuite" else (
        list(root.findall("testsuite")) if root.tag == "testsuites" else list(root.findall(".//testsuite"))
    )
    for suite in suites:
        tests += int(suite.attrib.get("tests", "0"))
        failures += int(suite.attrib.get("failures", "0"))
        errors += int(suite.attrib.get("errors", "0"))
        skipped += int(suite.attrib.get("skipped", "0"))
if tests <= 0:
    raise SystemExit("JUnit reports contain no executed tests")
if failures or errors:
    raise SystemExit(f"JUnit reports contradict Gradle success: {failures} failures, {errors} errors")

junit_dir = work_dir / "junit"
junit_dir.mkdir(parents=True, exist_ok=True)
for path in xml_files:
    shutil.copy2(path, junit_dir / path.name)
report = {
    "task": ":app:testDebugUnitTest",
    "profile": profile,
    "status": "pass",
    "tests": tests,
    "failures": failures,
    "errors": errors,
    "skipped": skipped,
    "xmlFiles": [path.name for path in xml_files],
}
(work_dir / "junit-summary.json").write_text(
    json.dumps(report, ensure_ascii=False, indent=2) + "\n",
    encoding="utf-8",
)
print(f"JUNIT_TESTS={tests} JUNIT_FAILURES={failures} JUNIT_ERRORS={errors} JUNIT_SKIPPED={skipped}")
PY
    then
      sed -i 's/^status=running$/status=fail/' "$summary"
      {
        echo "attempts=$attempt"
        echo "exit_code=1"
        echo "failure_class=junit_report_missing_or_inconsistent"
      } >> "$summary"
      exit 1
    fi
    sed -i 's/^status=running$/status=pass/' "$summary"
    {
      echo "attempts=$attempt"
      echo "exit_code=0"
    } >> "$summary"
    exit 0
  fi

  if [ "$attempt" -lt "$max_attempts" ] && should_retry_exact_robolectric_429 "$log_file"; then
    delay=$((attempt * 15))
    if grep -Eq 'HTTP 429|status code 429|Too Many Requests' "$log_file" && grep -Eq 'kotlin-parcelize-compiler|org\.jetbrains\.kotlin\.android\.gradle\.plugin' "$log_file"; then
      echo "RETRY_REASON=exact_kotlin_parcelize_plugin_http_429"
    else
      echo "RETRY_REASON=exact_robolectric_or_native_runtime_dependency_http_429"
    fi
    echo "RETRY_DELAY_SECONDS=$delay"
    sleep "$delay"
    continue
  fi

  {
    echo "attempts=$attempt"
    echo "status=fail"
    echo "exit_code=$status"
    if should_retry_exact_robolectric_429 "$log_file"; then
      echo "failure_class=external_maven_429_retry_budget_exhausted"
    else
      echo "failure_class=non_retryable_gradle_failure"
    fi
  } >> "$summary"
  exit "$status"
done

echo "status=fail" >> "$summary"
exit 1