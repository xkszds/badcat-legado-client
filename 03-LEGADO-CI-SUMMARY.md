## Current first-layer status — record 490

- Source baseline before record 490: `c5cd74530f231123e94b924ef88be6a9eec8c24e`; record 490 adds a real third-category host-registry fix and App JVM regressions. The resulting commit SHA is tracked by the exact-SHA Actions query after the atomic main push.
- Current first-layer status: PENDING for the record 490 source/test commit; no historical run is substituted for this commit.
- Historical Run 51113476535 belongs to SHA `e22fd19d7aae326b41ac23e18d0833d2f6fc760`; App JVM reported 1,311 tests completed, 154 failed. Historical evidence only.
- Record 489 classification remains corrected: reader layout/pagination/geometry/font/image fixtures belong to second-category record 1905; BottomWebViewDialog theme belongs to first-category record 1; SourceVerification/RSS JS contracts remain third-category record 489.
- First-layer workflow: `.github/workflows/legado-stage1-tests.yml` (ID `448736911`); runs `:integration-contract:test`, pinned Rhino artifact/source integrity checks, and `:app:testDebugUnitTest`. This App JVM suite includes second-category tests, covered by the user's existing authorization for this round.
- The separate second-layer eight-category acceptance remains NOT STARTED. No workflow edits, server access, APK build, original APK/data modification, or CI cancellation.
