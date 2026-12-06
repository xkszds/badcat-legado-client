# R3 Full Validation Blocker Repairs — 2026-12-07

- Task ID: R3-FULL-VALIDATION-BLOCKER-REPAIR-20261207-002
- Branch: integration/legado-upstream-runtime
- Starting exact HEAD: d780249f0383e673b3ee6bc5737339401edd8e76
- Fixed Legado behavior baseline: LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a
- Parent acceptance task: R3-FULL-ANDROID-VALIDATION-APK-20261207-001
- User delivery constraint: do not deliver/package an APK to the user until every required validation gate passes on the same exact HEAD. Diagnostic/CI build outputs are not delivery artifacts.
- Status: REGISTERED / INVESTIGATION AND REPAIR IN PROGRESS.

## Goal

Resolve the three blocking failures recorded from Run #5226, then rerun the full exact-HEAD validation graph. No APK will be packaged for delivery unless the full acceptance gate passes.

## Evidence baseline

Run #5226 / Run ID 47679416698, tested source SHA 9c5c88746fd140dce9818922c5d08d6c203409b8 (documentation-only commits subsequently advanced branch HEAD to d780249f0383e673b3ee6bc5737339401edd8e76).

1. App JVM suite: 550 tests, 2 failures:
   - BadcatSourceHttpGatewayFactoryAjaxTest.dynamicSourceHeadersAreResolvedInTheActiveScopeForAllJavaHttpHelpers; assertion at RhinoSourceScriptRuntimeTest.kt:2975.
   - BadcatSourceHttpGatewayFactoryTest.javaAjaxInsideUrlRuleUsesDynamicSourceHeadersFromActiveRhinoScope; assertion at BadcatSourceHttpGatewayFactoryTest.kt:54.
2. API 28 and API 35 combined emulator runs: NetworkBookSourceImportInstrumentedTest.attemptsPublicAggregateBundlesThroughProductionNetworkImporter failed with “No public aggregate descriptor bundle could be imported”. Exact per-bundle failure causes must be recovered from reports/logcat before choosing a production fix; do not assume response size, parsing, or network failure.
3. SlotMap API 28 proof: original pinned artifact reproduced the API 28 VarHandle verifier failure. Patched fork's four API 28 probe methods reported 4/4 passing, but the workflow's JUnit evidence parser expected three different test names/counts and rejected the evidence; patched API35/root proof did not run. The patch is not yet accepted.

## Scope and allowed files

A. Dynamic source-header execution context:
- app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt
- app/src/main/java/app/badcat/client/runtime/BadcatSourceHttpGatewayFactory.kt
- app/src/main/java/app/badcat/client/runtime/RhinoSafeSourceJavaExtensions.kt
- app/src/test/kotlin/app/badcat/client/runtime/RhinoSourceScriptRuntimeTest.kt
- app/src/test/kotlin/app/badcat/client/runtime/BadcatSourceHttpGatewayFactoryTest.kt
- Additional directly-called production/test files only if source review proves they are part of this exact defect; amend this allowlist before editing them.

B. Production network aggregate BookSource import:
- app/src/main/java/app/badcat/client/BookSourceNetworkImporter.kt
- app/src/main/java/app/badcat/client/BookSourceImportCoordinator.kt
- app/src/main/java/app/badcat/client/FileBookSourceCatalog.kt
- integration-contract/src/main/kotlin/app/badcat/engine/LegadoBookSourceCodec.kt
- app/src/androidTest/kotlin/app/badcat/client/NetworkBookSourceImportInstrumentedTest.kt
- app/src/test/kotlin/app/badcat/client/BookSourceNetworkImporterTest.kt
- app/src/test/java/app/badcat/client/BookSourceImportCoordinatorTest.kt
- integration-contract/src/test/kotlin/app/badcat/engine/LegadoBookSourceCodecTest.kt
- Additional directly-called production/test files only if source review proves they are part of this exact defect; amend this allowlist before editing them.

C. HtmlUnit SlotMap API 28/35 evidence gate:
- .github/workflows/pinned-htmlunit-slotmap-api28-compatibility-poc.yml
- .github/workflows/android-build.yml (only branch-scoped concurrency and superseded-run cancellation matching; no unrelated job/test-scope changes).
- app/src/androidTest/java/app/badcat/client/runtime/SlotMapApi28CompatibilityProbeTest.java
- app/src/androidTest/java/org/htmlunit/corejs/javascript/SlotMapApi28CompatibilityProbe.java
- third_party/htmlunit-core-js-5.3.0-legado.4/SlotMapOwner.patch
- Additional directly-called proof scripts/files only if source review proves they are part of this exact gate; amend allowlist before editing them.

## Required investigation and implementation sequence

1. Recover the Run #5226 per-bundle Android import report, full failure messages, source JSON shape/count/bytes and device/logcat context. Compare each bundle to pinned Legado import semantics and host codec/catalog path. Determine whether failures are network, response decoding, unsupported format, validation, duplicate identity, catalog persistence, or isolated-context/test setup. 
2. Trace the active Rhino scope and header resolution call graph for all failing helpers. Determine exactly where java.put state is held and whether header evaluation uses the same source-scoped Java bridge/global state as the active rule scope. Preserve source isolation, cancellation and bounded execution. Add regression tests for every helper path; do not relax script sandboxing.
3. Reconcile SlotMap proof expectations against the actual checked-in instrumentation methods and actual JUnit output for both original and patched artifacts. Keep original failure classification strict; require the full intended patched test set to pass on API 28 and API 35 plus fork JVM/concurrency tests and exact dependency checksum/provenance.
4. Run focused tests first; then the full required Android validation workflow on a new exact HEAD. Verify every job, step, JUnit/report, device evidence, dependency checksum, and branch snapshot.
5. Do not package or deliver an APK unless all required gates pass on that same exact HEAD. If any required gate remains failed/skipped/inconclusive, report blockers and keep delivery withheld.

## Safety and exclusions

- No new branch; all source and documentation work stays on integration/legado-upstream-runtime.
- No force-push, reset, rebase or history rewrite.
- No changes to original Badcat app, original APK, original local user data, or signing material.
- No TLS certificate verification relaxation, HTTPS downgrade, source-specific hardcoding, arbitrary JS execution during import, or removal of bounded response/count/storage limits without evidence.
- No unrelated UI/Reader/AdBlock/PPRule changes.
- Do not convert infrastructure/site/network failures into production defects without evidence.
- Do not treat a diagnostic APK build or a partial test suite as acceptance.

## Acceptance

- Both dynamic-header JVM regressions pass and the broader App suite has zero failures.
- API28/API35 production importer instrumentation passes with per-bundle evidence and at least one public descriptor bundle imported through the same production importer/catalog used by the UI; each unavailable public endpoint is classified separately and is not confused with importer failure.
- SlotMap original failure classification is exact; patched proof passes all required fork tests and API28/API35 instrumentation with the full expected test-name set and no skipped/missing evidence.
- Full required validation workflow passes on one exact HEAD, with all required jobs/steps completed successfully and artifacts/reports inspected.
- Only after the above, build and verify the deliverable APK from that same exact HEAD, record package/version metadata and SHA-256, and provide it to the user.

## Result log

Pending. No source code changes have been made in this task at registration time.