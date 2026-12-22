## Current first-layer status — record 484

- First-layer scope remains `:integration-contract:test`, pinned Rhino artifact and 12 extension-source integrity checks, and `:app:testDebugUnitTest`.
- Records 479–480 correct the batch and single-request timeout test fixtures. Records 481–482 connect raw AnalyzeUrl streaming callbacks in the two direct-runtime `downloadFile` fixtures. Record 483 aligns missing raw JSON snapshots, full-width number vectors, and Hutool Sign.verify byte[] arguments with the pinned model/API.
- Static review of record 483 caught one additional test-only ABI mistake: the safe helper exposes base64Encode(String), not base64Encode(ByteArray). Record 484 now verifies exact AES output length via the existing copyByteRange bounds contract, without adding an unsupported overload.
- Changes through record 484 are source-reviewed only; none has been compiled or executed. First layer remains **NOT VERIFIED**.
- Workflow `.github/workflows/legado-stage1-tests.yml` (ID `448736911`) and its 45-minute job limit are unchanged. Second-layer acceptance remains unstarted; PoC-3 remains NOT VERIFIED / NOT APPROVED and production nested AJAX/WebView stays fail-closed.
- No server access, APK build, original APK/data modification, workflow edit, CI start/cancel, or second-layer run.
