## Current first-layer status — record 487

- Scope remains `:integration-contract:test`, pinned Rhino artifact and 12 extension-source integrity checks, and `:app:testDebugUnitTest`.
- Records 479–485 address timeout fixture correctness, direct-runtime streaming hosts, pinned BaseSource/model/byte API contracts, and runtime refresh lifecycle.
- Record 486 adds a local ServerSocket regression for explicit whole-call timeout: 10s read timeout, 200ms call timeout, NETWORK + timeout IOException.
- Record 487 adds the complementary local ServerSocket regression for read timeout: 200ms read timeout, 2s whole-call timeout, NETWORK + timeout IOException. This distinguishes a stalled response body from the whole-call deadline and verifies the read timeout wins.
- Both transport regressions are source-reviewed only and not yet executed. First layer remains **NOT VERIFIED** until the exact-SHA workflow completes.
- Workflow `.github/workflows/legado-stage1-tests.yml` (ID `448736911`) and its 45-minute limit are unchanged. Second-layer acceptance remains unstarted; PoC-3 remains NOT VERIFIED / NOT APPROVED and production nested AJAX/WebView stays fail-closed.
- No server access, APK build, original APK/data modification, workflow edit, CI cancellation, or second-layer run.
