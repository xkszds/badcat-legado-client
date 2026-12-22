## Current first-layer status — record 488

- Latest completed run: `51089538998`, workflow 448736911, exact SHA `095e499aeeba62ba49544ad837a106224072bc7a`; integration-contract, pinned Rhino artifact and 12 extension-source checks passed; `:app:testDebugUnitTest` failed after ~2m11s (1,311 tests, 157 failures), not a 45-minute timeout.
- Failure scope spans Rhino/BaseSource and host fixtures, AppConfig initialization, Room/model contracts, reader/media tests and static source-path assumptions; do not collapse these into one timeout cause.
- Record 488 corrects three confirmed Rhino gaps: Java-visible one-argument BaseSource `evalJS`, two `downloadFile` direct-runtime fixtures now inject Raw AnalyzeUrl streaming, and Java String length assertions explicitly convert to JS String.
- The changes are source-reviewed and synchronized with record 488. First-layer revalidation is triggered only by this real app source/test change; verify the exact pushed SHA and workflow ID 448736911 before treating it as active or complete.
- Workflow `.github/workflows/legado-stage1-tests.yml` and 45-minute limit unchanged. Second-layer eight-category acceptance remains unstarted; PoC-3 remains NOT VERIFIED / NOT APPROVED and production nested AJAX/WebView remains fail-closed.
- No server access, APK build, original APK/data modification, workflow edit, CI cancellation, or second-layer run.
