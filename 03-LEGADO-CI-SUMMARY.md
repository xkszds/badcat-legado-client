## Current first-layer status — record 486

- First-layer scope remains `:integration-contract:test`, pinned Rhino artifact and 12 extension-source integrity checks, and `:app:testDebugUnitTest`.
- Records 479–480 repair batch/single request timeout test fixtures. Records 481–482 add raw AnalyzeUrl streaming hosts to direct-runtime downloadFile fixtures. Records 483–485 align BaseSource raw snapshots, pinned number/crypto/byte APIs, and pure-JS refresh through the runtime navigation host.
- Production explicit HTTP call-timeout path is source-reviewed end to end: Rhino `java.ajax(url, callTimeout)` → shared adapter → SourceRequestFactory → SourceHttpRequest.callTimeoutMillis → OkHttp per-request callTimeout. Runtime coroutine RULE_TIMEOUT and transport NETWORK timeout are distinct semantics.
- Record 486 adds a local ServerSocket integration regression that withholds the response, verifies the explicit 200ms OkHttp call timeout aborts the request, returns NETWORK with timeout InterruptedIOException, and completes within a bounded window. No external network is used.
- Changes through record 486 are source-reviewed only and have not been compiled or executed. First layer remains **NOT VERIFIED**.
- Workflow `.github/workflows/legado-stage1-tests.yml` (ID `448736911`) and its 45-minute job limit are unchanged. Second-layer acceptance remains unstarted; PoC-3 remains NOT VERIFIED / NOT APPROVED and production nested AJAX/WebView stays fail-closed.
- No server access, APK build, original APK/data modification, workflow edit, CI start/cancel, or second-layer run.
