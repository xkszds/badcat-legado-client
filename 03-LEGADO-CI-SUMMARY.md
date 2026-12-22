## Current first-layer status — record 485

- First-layer scope remains `:integration-contract:test`, pinned Rhino artifact and 12 extension-source integrity checks, and `:app:testDebugUnitTest`.
- Records 479–480 correct timeout test fixtures; 481–482 add raw AnalyzeUrl streaming hosts to direct-runtime downloadFile fixtures; 483–484 align raw source snapshots and byte/crypto test assertions with pinned model/API semantics.
- Run 568 also showed the pure-JS refresh fixture calling `source.refreshJSLib()` on the raw pinned BookSource, which enters Android CacheManager/Looper code in a plain JVM test and bypasses the runtime lifecycle callback. Record 485 changes the test to call the navigation-bound host via `java.getSource().refreshJSLib()`, preserving `source/sourceApi` identity.
- Changes through record 485 are source-reviewed only and have not been compiled or executed. First layer remains **NOT VERIFIED**.
- Workflow `.github/workflows/legado-stage1-tests.yml` (ID `448736911`) and its 45-minute job limit are unchanged. Second-layer acceptance remains unstarted; PoC-3 remains NOT VERIFIED / NOT APPROVED and production nested AJAX/WebView stays fail-closed.
- No server access, APK build, original APK/data modification, workflow edit, CI start/cancel, or second-layer run.
