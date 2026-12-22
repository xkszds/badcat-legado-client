## Current first-layer status — record 480

- Scope remains limited to :integration-contract:test, pinned Rhino artifact and 12 extension-source integrity checks, and :app:testDebugUnitTest.
- Latest source diagnosis: the batch-timeout regression advances beyond its test; the remaining timeout hang was caused by a single-request test fixture that called java.ajax('/slow') without a timeout while its fake transport awaited cancellation forever.
- Record 480 changes that regression to call java.ajax('/slow', 1_000) through sourceAjaxWithTimeout, with the fixture producing a TimeoutCancellationException and asserting request cancellation.
- This is a source/test correction only. It has not been compiled or executed. First layer remains NOT VERIFIED; no new CI run has been started.
- Workflow .github/workflows/legado-stage1-tests.yml (ID 448736911) and its 45-minute job limit are unchanged. Second-layer acceptance remains unstarted; PoC-3 remains NOT VERIFIED / NOT APPROVED and production nested AJAX/WebView stays fail-closed.
- No server access, APK build, original APK/data modification, workflow edit, CI start/cancel, or second-layer run.
