## Current first-layer status — record 483

- Scope remains limited to `:integration-contract:test`, pinned Rhino artifact and 12 extension-source integrity checks, and `:app:testDebugUnitTest`.
- Timeout fixtures were corrected in records 479–480. Direct-runtime `downloadFile` tests now inject raw streaming hosts in records 481–482.
- Run 568 also exposed test-contract issues, not all production defects: BaseSource fixtures omitted the raw JSON required to materialize the pinned BookSource; the chapter-number vector mixed full-width Arabic and Chinese digits contrary to pinned `StringUtils.stringToInt`; Hutool `Sign.verify` expects byte[] arguments; and Rhino exposes ByteArray `length()` as a Java method rather than the JS numeric property assumed by the test. Record 483 aligns those fixtures/assertions with the pinned model and ABI.
- Record 483 is source-reviewed only and has not been compiled or executed. First layer remains **NOT VERIFIED**.
- Workflow `.github/workflows/legado-stage1-tests.yml` (ID `448736911`) and its 45-minute job limit are unchanged. Second-layer acceptance remains unstarted; PoC-3 remains NOT VERIFIED / NOT APPROVED and production nested AJAX/WebView stays fail-closed.
- No server access, APK build, original APK/data modification, workflow edit, CI start/cancel, or second-layer run.
