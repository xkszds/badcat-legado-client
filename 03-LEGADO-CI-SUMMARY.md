## Current first-layer status — record 481

- Scope remains limited to `:integration-contract:test`, pinned Rhino artifact and 12 extension-source integrity checks, and `:app:testDebugUnitTest`.
- Record 480 corrected the single-request timeout fixture so it now invokes the explicit timeout-aware AJAX transport and produces a timeout event.
- The next App JVM failure was a separate fixture gap: the Source file helpers test created a bare Rhino runtime without the raw AnalyzeUrl streaming callback. The pinned `downloadFile` path correctly uses the streaming host seam.
- Production wiring was source-reviewed in `BadcatReadingEngineFactory` and `BadcatSourceHttpGatewayFactory`: both connect `sourceConnectAnalyzeUrlBytesStream` to `SourceHttpGateway.execute(... rawBytes=true, streamBody=...)`. Record 481 injects the matching stream fixture into the focused runtime test; production transport code is unchanged.
- Record 481 has not been compiled or executed. First layer remains **NOT VERIFIED**.
- Workflow `.github/workflows/legado-stage1-tests.yml` (ID `448736911`) and its 45-minute job limit are unchanged. Second-layer acceptance remains unstarted; PoC-3 remains NOT VERIFIED / NOT APPROVED and production nested AJAX/WebView stays fail-closed.
- No server access, APK build, original APK/data modification, workflow edit, CI start/cancel, or second-layer run.
