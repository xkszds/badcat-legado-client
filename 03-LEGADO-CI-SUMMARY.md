# Third-category Legado runtime and validation boundary summary

## Purpose

This file records only the current third-category six-item aggregate status and the separation between first-layer and second-layer validation. Detailed implementation records belong in 03-LEGADO-RUNTIME-INDEX.md and docs/task-registers/03-LEGADO-RUNTIME.md. Historical run-by-run diagnoses remain in the task register, not in this summary.

## Current status — record 472

- Fixed upstream: LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9.
- Third-category items 1–6 remain the aggregate reviewed scope; item 6 is the latest active implementation item.
- Records 471–472 close residual App JVM test-source compilation defects found after Run 558. Record 472 removes the duplicate top-level tail left after the record 471 WebJsExtensionsContractTest correction.
- Source-only review; no Gradle/JUnit execution has occurred after these edits. First layer remains NOT VERIFIED.
- PoC-3 six gates remain NOT VERIFIED / NOT APPROVED; production nested AJAX/WebView stays fail-closed.
- Second layer remains NOT STARTED.

## First layer — one aggregate run

- Scope: :integration-contract:test, pinned Rhino artifact and 12 extension-source integrity checks, and :app:testDebugUnitTest (restricted Rhino host plus third-category app JVM regressions).
- Workflow: .github/workflows/legado-stage1-tests.yml (workflow ID 448736911).
- Startup: use workflow_dispatch when explicitly authorized and available; otherwise a real necessary code/test change matching the workflow's on.push.paths may trigger one atomic push to main. Confirm the exact pushed SHA with event push and workflow ID 448736911.
- Do not use empty commits, dummy tests, unrelated edits or workflow changes to manufacture a run. Documentation-only commits do not match the first-layer path filter.
- Do not start/cancel CI or validation without the user's explicit validation authorization.

## Second layer — separate extra acceptance

- Room KSP/schema export, API 35 Room instrumentation, API 28/35 WebView/RuleAnalyzer emulator coverage and the remaining eight-category full acceptance are separate second-layer work.
- The manual-only .github/workflows/legado-stage2-room-tests.yml is not part of the first-layer run and remains unstarted.

## Safety and authorization

- No server access; original APK and original local data remain untouched and read-only.
- No APK build, workflow modification, CI start/cancel or second-layer run is authorized by the source-edit scope.
