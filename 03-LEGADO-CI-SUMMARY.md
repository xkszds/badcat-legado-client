## Current first-layer status — record 493

- Exact-SHA run `51149272187` (workflow `448736911`, event `push`, SHA `839823247a793845800067861ded7635f84a365b`) completed with failure. Production `:app:compileDebugKotlin` passed after record 492; failure occurred at `:app:compileDebugUnitTestKotlin` before JUnit execution.
- Four third-category App JVM test-source defects were confirmed: ContentTest still treated one-argument BaseSource.get(key) as a Jsoup Response; one pure-JS runtime test called suspend clearSourceState outside a coroutine; a BatchContentContext fixture converted pinned upstream BookSource into the app engine model; SourceScriptLocalFileStoreTest had a stray top-level `.toByteArray()` expression.
- Record 493 fixes those test sources only. No production behavior, pinned upstream contract, workflow, timeout, second-category reader implementation, or second-layer scope is changed.
- Next first-layer run must be verified against the exact SHA pushed for record 493. Run 511492 is evidence of production compile success only, not unit-test validation.
- First-layer workflow: `.github/workflows/legado-stage1-tests.yml` (ID `448736911`), covering integration contract tests, pinned Rhino artifact/source checks and `:app:testDebugUnitTest`; includes the previously authorized second-category App JVM tests.
- Second-layer eight-category acceptance remains NOT STARTED. No workflow edits, server access, APK build, original APK/data modification, or CI cancellation.
