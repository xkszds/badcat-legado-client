## Current first-layer status — record 482

- Scope remains limited to `:integration-contract:test`, pinned Rhino artifact and 12 extension-source integrity checks, and `:app:testDebugUnitTest`.
- Timeout fixtures were corrected in records 479–480. The next run log also exposed two direct `RhinoSourceScriptRuntime` tests that exercised pinned `java.downloadFile` but injected only text AnalyzeUrl transport, not the required raw streaming callback.
- Records 481–482 add the missing `sourceConnectAnalyzeUrlBytesStream` test seam to both direct-runtime fixtures (`sourceFileHelpersUseAnalyzeUrlAndGlobalCacheManagerPathMapping` and `downloadFileUsesUpstreamExtFallbackWhenUrlHasNoLegalSuffix`). Production factory streaming callbacks were source-reviewed and remain unchanged.
- The record 482 changes have not been compiled or executed. First layer remains **NOT VERIFIED**.
- Workflow `.github/workflows/legado-stage1-tests.yml` (ID `448736911`) and its 45-minute job limit are unchanged. Second-layer acceptance remains unstarted; PoC-3 remains NOT VERIFIED / NOT APPROVED and production nested AJAX/WebView stays fail-closed.
- No server access, APK build, original APK/data modification, workflow edit, CI start/cancel, or second-layer run.
