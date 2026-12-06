#!/usr/bin/env python3
import base64
import json
import re
import sys

log_path, report_path = sys.argv[1:3]
with open(log_path, encoding="utf-8", errors="replace") as stream:
    lines = list(stream)
parts = {}
part_count = None
for line in lines:
    if "REPORT_PART=" not in line:
        continue
    value = line.split("REPORT_PART=", 1)[1].strip()
    header, separator, chunk = value.partition(":")
    if not separator or "/" not in header:
        continue
    index_text, count_text = header.split("/", 1)
    index, count = int(index_text), int(count_text)
    if part_count is not None and count != part_count:
        raise SystemExit("Inconsistent source E2E report chunk count")
    part_count = count
    parts[index] = chunk
if part_count is None or set(parts) != set(range(part_count)):
    raise SystemExit("Source E2E report is missing logcat chunks")
encoded = "".join(parts[index] for index in range(part_count))
report = json.loads(base64.b64decode(encoded, validate=True))
expected = report.get("expectedSources")
sources = report.get("sources")
if report.get("task") != "R3-PUBLIC-SOURCE-CAMPAIGN-20261206-001" or report.get("sdkInt") != 35:
    raise SystemExit("Unexpected source E2E task marker or emulator API")
if expected != 80 or not isinstance(sources, list) or len(sources) != expected:
    raise SystemExit("Source E2E report does not cover all 80 reviewed descriptors")
if report.get("sourcesImported") != expected or report.get("searchAttempts") != expected:
    raise SystemExit("Not all 80 sources were imported and searched")
if report.get("securityBlocked") != 0 or report.get("fullE2ePasses", 0) < 1:
    raise SystemExit("Security preflight or full-chain acceptance condition failed")

explore_expected = 0
explore_attempted = 0
for source in sources:
    if not re.fullmatch(r"[0-9a-f]{64}", source.get("sourceDescriptorSha256", "")):
        raise SystemExit("Source descriptor SHA-256 is missing or malformed")
    stages = source.get("stages")
    if not isinstance(stages, list) or not source.get("e2eStatus"):
        raise SystemExit("Source outcome is missing stages or final status")
    if source.get("exploreConfigStatus") == "invalid":
        raise SystemExit("A source has an invalid ExploreKind configuration")
    expected_for_source = source.get("exploreTargetsExpected", 0)
    attempted_for_source = source.get("exploreTargetsAttempted", 0)
    if not isinstance(expected_for_source, int) or not isinstance(attempted_for_source, int):
        raise SystemExit("Explore target counters are malformed")
    if expected_for_source != attempted_for_source:
        raise SystemExit("The first valid Explore URL category was not attempted for an enabled source")
    explore_expected += expected_for_source
    explore_attempted += attempted_for_source
    for stage in stages:
        if stage.get("status") == "fail":
            if not stage.get("classification") or not stage.get("errorCode") or not stage.get("diagnostic"):
                raise SystemExit("A failed source stage is missing a sanitized diagnostic")
            if not isinstance(stage.get("elapsedMillis"), int):
                raise SystemExit("A failed source stage is missing elapsed time")
if explore_attempted != explore_expected or report.get("exploreCategoryAttempts") != explore_expected:
    raise SystemExit("Explore category attempt totals do not match the reviewed source descriptors")
if report.get("exploreCategoryFailures") != report.get("exploreCategoryAttempts") - report.get("exploreCategoryPasses"):
    raise SystemExit("Explore category pass/failure totals are inconsistent")

with open(report_path, "w", encoding="utf-8") as stream:
    json.dump(report, stream, ensure_ascii=False, indent=2)
print("PUBLIC_SOURCE_E2E_REPORT_VALIDATED")
print(json.dumps({
    "expectedSources": expected,
    "sourcesImported": report["sourcesImported"],
    "searchAttempts": report["searchAttempts"],
    "exploreCategoryAttempts": report["exploreCategoryAttempts"],
    "exploreCategoryPasses": report["exploreCategoryPasses"],
    "exploreCategoryFailures": report["exploreCategoryFailures"],
    "fullE2ePasses": report["fullE2ePasses"],
    "securityBlocked": report["securityBlocked"],
    "report": report_path,
}, ensure_ascii=False, indent=2))
