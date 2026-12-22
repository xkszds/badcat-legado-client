## Current first-layer status — record 492

- Exact-SHA run `51139072224` (workflow `448736911`, event `push`, SHA `5e883db45a77578714354bb541ba3cf497647e52`) completed with failure. Integration-contract tests, pinned Rhino artifact verification and extension-source integrity checks passed. App JVM stopped at `:app:compileDebugKotlin` before executing unit tests.
- Compiler found a second copy of the same BaseSource ABI conflict: `RhinoSafeSourceJavaExtensions.kt` declared non-upstream `get(url: String): Connection.Response` alongside `get(key: String): String`. Pinned `JsExtensions` only defines network GET with headers (two- and three-argument forms); the one-argument form belongs to BaseSource source-scoped key/value storage.
- Record 492 removes the extra one-argument network overload and adds reflection regression coverage for the BaseSource and JsExtensions method signatures. The existing two-argument network GET transport tests remain in place.
- Current-main first-layer revalidation is pending; follow only the exact SHA pushed for record 492. Do not treat run 511390 as validation of the repair.
- First-layer workflow: `.github/workflows/legado-stage1-tests.yml` (ID `448736911`), covering integration contract tests, pinned Rhino artifact/source checks and `:app:testDebugUnitTest`. This run includes the previously authorized second-category App JVM tests.
- Second-layer eight-category acceptance remains NOT STARTED. No workflow edits, server access, APK build, original APK/data modification, or CI cancellation.
