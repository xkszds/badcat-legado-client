## Current first-layer status — record 489 (classification-corrected)

- Current main HEAD: `bc62fd66f88e59b19686f84f2cbf87ea34e6933d`; this commit only corrects task-category documentation. Source baseline remains `6f4b5d8630cac31b56862f0f2dcf384cafd4b331`.
- No first-layer Actions run exists for current main HEAD `bc62fd66f88e59b19686f84f2cbf87ea34e6933d`. Old Run `51113476535` belongs to SHA `e22fd19d7aae326b41ac23e18d0833d2f6fc760`, failed in `:app:testDebugUnitTest`; its logs report 1,311 tests completed, 154 failed. Historical evidence only.
- Record 489 classification corrected: reader layout/pagination/geometry/font/image fixtures moved to second-category index record 1905; BottomWebViewDialog theme moved to first-category registry record 1; only SourceVerification/RSS JS host-contract fixtures remain in third-category record 489.
- Current main has later Rhino source/fixture changes through `6f4b5d8`, but none is verified by a run on that SHA. First layer remains NOT VERIFIED.
- First-layer workflow: `.github/workflows/legado-stage1-tests.yml` (448736911). It runs `:integration-contract:test`, pinned Rhino artifact/source integrity checks, and `:app:testDebugUnitTest`. The App JVM suite includes second-category tests; user explicitly authorized this round to include second and third categories. The separate second-layer eight-category acceptance remains unstarted.
- Workflow and 45-minute limit unchanged. No server access, APK build, original APK/data modification, workflow edit, CI cancellation, or second-layer run.
