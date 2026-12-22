## Current first-layer status — record 491

- Previous exact-SHA run `51131986713` (workflow `448736911`, event `push`, SHA `b2cfc66972d1cbdb636057f2a091028a3a02c71d`) completed with failure. `:integration-contract:test`, pinned Rhino artifact verification and extension-source integrity checks passed; `:app:testDebugUnitTest` stopped during `:app:compileDebugKotlin` before executing JVM tests.
- Compiler failure: `SourceNavigationBridge.kt:410` declared non-upstream `get(urlStr: String): Connection.Response`, conflicting with pinned `BaseSource.get(key: String): String`. Fixed upstream `JsExtensions` exposes network GET only as `get(urlStr, headers)` and `get(urlStr, headers, timeout)`. Record 491 removes the conflicting convenience overload and adds reflection ABI regression coverage.
- Record 491 source/test commit is the only current first-layer revalidation candidate; track by its exact SHA after the atomic main push. Do not treat Run 511319 as validation of the repaired source.
- Historical Run 51113476535 remains evidence only (old SHA `e22fd19d7aae326b41ac23e18d0833d2f6fc760`; 1,311 tests completed, 154 failed).
- First-layer workflow: `.github/workflows/legado-stage1-tests.yml` (ID `448736911`), covering integration contract tests, pinned Rhino artifact/source checks and `:app:testDebugUnitTest`. Existing authorization includes second-category App JVM tests in this first-layer run.
- Second-layer eight-category acceptance remains NOT STARTED. No workflow edits, server access, APK build, original APK/data modification, or CI cancellation.
