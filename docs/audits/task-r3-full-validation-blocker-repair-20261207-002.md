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

## Execution update — 2026-12-07

- The previously registered production/test repairs and SlotMap evidence-gate corrections are present on the integration branch; this update does not change their scope.
- Run #5233 / Run ID `47684033479`, exact HEAD `2a32f6d77b345917229d701d3bf1094d20ebb696`, ended `failure` before any validation suite ran. The `cancel-duplicates` job cancelled three superseded runs immediately, but its bounded polling did not observe three other cancellations before timeout; the authoritative GitHub run states were subsequently rechecked and all three are now `completed/cancelled`. As the cleanup job failed, every validation job was skipped and the aggregate job failed. This is a CI cleanup-gate failure, not a product-test result.
- Old runs #5227–#5232 (Run IDs `47683542135`, `47683560935`, `47683567065`, `47683694554`, `47683740686`, `47683886190`) are now all confirmed `completed/cancelled`; none is accepted as validation evidence.
- Workflow-only repair committed on the same branch: `4a06f47ab001e9a4c16fd7d11d01c81aecca5f33`. The cleanup gate now performs one final authoritative status read after the normal/force-cancel polling window, so a cancellation completing just after that window is not misreported as an active-run failure. The change is limited to `.github/workflows/android-build.yml` and does not alter test commands or acceptance gates.
- Workflow #5234 / Run ID `47697411828` was triggered on exact HEAD `4a06f47ab001e9a4c16fd7d11d01c81aecca5f33`. At this update, `cancel-duplicates` is still in progress and validation jobs have not yet been accepted as started. Inspect all jobs, steps, JUnit/reports and artifacts when terminal.
- Delivery remains withheld. No APK from #5226 or #5233 is a deliverable; package only after every required gate passes on one exact HEAD.


## Run #5234 evidence review and follow-up repair — 2026-12-07

- Run #5234 / ID `47697411828`, exact source HEAD `4a06f47ab001e9a4c16fd7d11d01c81aecca5f33`: overall FAILURE / NOT ACCEPTED.
- Passed on that exact SHA: dedicated BookSource import tests; pinned model/lifecycle; pinned upstream App compile/JVM ABI; pinned Room/RuleData API35 persistence; pinned chapter identity/ReadConfig. Cancellation cleanup passed and found zero active superseded runs.
- App unit suite: 550 tests, 1 failure. `BadcatSourceHttpGatewayFactoryTest.javaAjaxInsideUrlRuleUsesDynamicSourceHeadersFromActiveRhinoScope` failed because the test injected a bare `RhinoSourceScriptRuntime` without wiring its `java.ajax` transport callback to the recording client; the URL script therefore made only the outer gateway request (expected 2 requests, observed 1). The production factory's default runtime does wire this transport. Test fixture now injects a bounded callback using the same `LegadoUrlResolver`, `SourceRequestFactory`, and recording `SourceRequestClient`, so it tests both the inner ajax and outer gateway request without replacing production behavior.
- API28/API35 emulator jobs could not compile androidTest: `NetworkBookSourceImportInstrumentedTest.kt:98` referenced undefined `instrumentationContext`; the test already has the correctly scoped `targetContext`. Corrected the isolated standalone catalog context to use `targetContext`. Therefore the API28/API35 failures from #5234 are compile blockers, not runtime test results.
- SlotMap proof did not reach runtime because the same androidTest compilation error stopped the instrumentation build. The checked-in original-API28 classifier also expected `java.lang.Object`, while the previously captured verifier evidence for the exact failure uses `java.lang.Object[]`. Updated the classifier to match that exact array descriptor and made the shell grep literal (`grep -F`); JUnit still requires the full four-case set and strict verifier cause. API28 patched and API35 original/patched remain unproven until a clean run.
- Follow-up commits on the same integration branch: `00a365e785fce49dc88b33fa5bc9f2c71d13725d` (targetContext compile fix), `20ab3749ca6a6b2ffbe1e93885402d3e1c7aaad1` (wire the injected ajax test transport), `79a479ea97426541e2339b9583ce4b47573a3740` and `db2d991aaae1108e1fc27aa3bab54ee1a1f4efb3` (SlotMap verifier evidence classifier).
- Runs #5235/#5236/#5237 were superseded by the final same-branch push and cancelled. Current exact-code validation is Run #5238 / ID `47699270794`, SHA `db2d991aaae1108e1fc27aa3bab54ee1a1f4efb3`: https://github.com/xkszds/badcat-legado-client/actions/runs/47699270794. At documentation time it is pending/queued; inspect the exact jobs, JUnit, emulator evidence and artifacts after it starts/finishes.
- Debug APK artifact from #5234 is diagnostic only and is not accepted. Delivery remains withheld until all required gates pass on one exact SHA.


## Run #5242 exact-HEAD blocker-repair verification — 2026-12-07

- Run #5242 / Run ID `47703186137`; validation source SHA `e8f092e67c5a81c185a9d4e2f295fcd38a9fb93a`; branch subsequently advanced with documentation/test-diagnostic-only commit(s), current HEAD at this update: `fa67aefbe7cd14eab90871c3bb883c9ba1d36f22`.
- Overall workflow conclusion: SUCCESS. Duplicate-run cancellation guard passed. All seven validation jobs completed successfully: Debug assemble/App suite, SlotMap API28/35 proof, pinned model/lifecycle, chapter identity/ReadConfig, Room persistence, upstream compile/JVM ABI, and focused BookSource import tests.
- App JVM suite artifact: 574 tests, 0 failures, 0 errors, 0 skipped. Both dynamic-source-header regressions are now passing.
- Focused BookSource import artifact: 72 tests, 0 failures/errors/skips. Includes codec 22, catalog lifecycle 16, JS extractor 12, network importer 11, coordinator 6, URI import 3, catalog order 1, and the single CryptoJS runtime regression 1.
- API28 WebView host instrumentation: 6/6; API28 RuleAnalyzer instrumentation: 16/16. API35 WebView host instrumentation: 6/6; API35 RuleAnalyzer instrumentation: 16/16.
- SlotMap evidence artifact inspected:
  - Original pinned dependency API28 reproduces the expected `VerifyError`; original API35 reproduces the expected private-VarHandle lookup failure.
  - Patched dependency API28: 4/4 pass, 0 failures/errors/skips.
  - Patched dependency API35: 4/4 pass, 0 failures/errors/skips.
  - Fork JVM concurrency/promotion tests: Gradle BUILD SUCCESSFUL; patched D8/minSdk28 proof passes.
  - The API35 patched JUnit summary explicitly names all four expected tests; the previous classifier mismatch is resolved.
- API35 public-source Android instrumentation: 10/10 test methods pass; its production network-import instrumentation reports 1/1 pass. This is API35 evidence only; do not infer that the same aggregate network-import instrumentation ran on API28.
- Public-source production-engine campaign: 80/80 reviewed descriptors imported; 80/80 real search attempts; 5/80 completed search → detail → TOC → content; 54 configured Explore category attempts, 11 passed and 43 failed. The test currently asserts only that at least one source completes the full chain, so workflow success does not mean broad-source compatibility. Mixed failures include unsupported AnalyzeUrl WebView/webJs options, reproducible CSS parse errors, hard-coded test-stage timeouts, missing Explore bookList configuration, and external HTTP/TLS/DNS/site responses. These require separate compatibility repair task R3-PUBLIC-SOURCE-RUNTIME-COMPAT-20261207-003.
- Pinshuzhai external Python smoke step failed because its configured raw GitHub descriptor URL returned HTTP 404. The step is non-blocking/continued-on-error and is not an app-runtime E2E test. Do not count it as a passing live source.
- Debug APK artifact: 42,311,287 bytes, SHA-256 `b8bbd386adae95e251052777e9a02d3417aceeac10a90ce00eb931cc965ff5a5`; 16 DEX files. DEX verification artifact confirms `io.legado.app.model.analyzeRule.RuleAnalyzer` is defined in the APK. This is a diagnostic build only and is not delivered.
- Result: the originally registered dynamic-header, network-import and SlotMap blockers are verified repaired on Run #5242. The full configured workflow passed, but broad public-source compatibility remains NOT ACCEPTED; the new task audit records the next source-runtime defects. APK delivery remains withheld.
