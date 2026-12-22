# Third-category Legado runtime and validation boundary summary

## Purpose

This file records the current third-category six-item aggregate and its two-layer validation boundary. Detailed implementation records belong in 03-LEGADO-RUNTIME-INDEX.md and docs/task-registers/03-LEGADO-RUNTIME.md.

## Current status — record 466

- Fixed upstream: LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9.
- Scope reviewed together: third-category items 1–6, in their fixed order; item 6 remains the latest active implementation item.
- Review: the six-item source aggregate remains the reviewed baseline. Record 464 closes an additional sync-API gap: pinned upstream AnalyzeRule.getStringList applies @put/@get through RuleData state, while CssTocParser.parse() has no such runtime; the synchronous API now rejects JS/interpolation/stateful directives explicitly and leaves them to parseWithScripts().
- Item 1: pinned models, raw JSON projection, lossless import/export and Room raw companion path reviewed.
- Item 2: AnalyzeRule/AnalyzeUrl and Phase 2 exclusions reviewed; no recorded reopen condition triggered. Selector/rule compatibility remains partial where the compatibility matrix says so.
- Item 3: BaseSource blob matches pinned upstream; JsExtensions ABI/source binding and lifecycle reviewed. PoC-3 six gates remain NOT VERIFIED / NOT APPROVED; production nested AJAX/WebView stays fail-closed.
- Item 4: shared search/detail/TOC/content engine/runtime/request chain, direct-detail response reuse, pagination, URL identity and typed stage failures reviewed. Record 466 closes nextTocUrl regex capture extraction and selector error classification; test expectations now follow pinned URL resolution and TOC duplicate-order semantics.
- Item 5: native batch dispatch, BatchContentContext, request-start cache tokens, BookHelp sole cache owner, fallback and invalidation/release paths reviewed.
- Item 6: application-owned factory/engine, shared source catalog/login/runtime, native WebBook single/batch content and chapter index resume/bookmark wiring reviewed.

## Current first-layer execution status — Run 552

- Run 551 (`50948359072`, SHA `2fb88daa1072a956b894f5358ab906676b81fdc8`) completed with FAILURE: 1,250 tests ran, 6 failed. Two were implementation gaps in nextTocUrl regex capture extraction and selector error classification; four were stale expectations that disagreed with pinned `NetworkUtils.getAbsoluteURL` and `BookChapterList` ordering/deduplication semantics.
- Record 466 fixes the two implementation gaps and updates the four stale expectations against upstream source. Commit: `e9b60418f303ac1fe118c23c93fc771cf5b543ee`.
- Run 552 (`50949610107`, same exact SHA, workflow ID `448736911`, event `push`) is IN PROGRESS. No test outcome is available yet; Rhino artifact/source checks and `:app:testDebugUnitTest` remain pending until the contract test task succeeds.
- This commit triggered only the first-layer workflow. The Android workflow excludes `integration-contract/src/main/**` and `integration-contract/src/test/**`; no Android debug run was created for this SHA. Second layer is not started.
- The earlier extra Android Run 6029 was caused by Markdown files not being excluded. Commit `3ca1c4edb656aac6f045666a5babfa9d1e9306c1` added `*.md` and `**/*.md` to Android `paths-ignore` while preserving `workflow_dispatch`. No run was cancelled.

## First layer — one aggregate run

- Included: `:integration-contract:test`, pinned Rhino artifact and 12 extension-source integrity checks, and `:app:testDebugUnitTest` (restricted Rhino host plus third-category app unit regressions).
- Workflow: `.github/workflows/legado-stage1-tests.yml` (workflow ID `448736911`).
- Supported triggers: `workflow_dispatch`, or a push to `main` with at least one real changed path matching that workflow's `on.push.paths` filter.
- Fallback startup method recovered from successful historical runs: when dispatch is unavailable, a genuine necessary code/regression-test change in a matched path can trigger the workflow via one atomic push to `main`; the commit message must not contain `[skip ci]` / `[ci skip]`. Empty commits, dummy tests, unrelated edits and workflow changes solely to trigger CI are prohibited. Documentation-only changes do not match the current path filter.
- Startup confirmation requires querying Actions runs by the exact commit SHA and `event=push`, then confirming workflow ID 448736911. Runs on old SHAs are not current validation evidence.
- Source baseline before record 464: `main` HEAD `3da4f533c7451422f9364b3122e6bbf836c9e874`. Record 464 changes `integration-contract/src/main/**` and `integration-contract/src/test/**`, both matched by the first-layer push filter. The intended single atomic push is the validation trigger; confirm the exact resulting SHA with `event=push` and workflow ID 448736911 before claiming startup. Source changes remain unverified until the run completes.
- Run 548 (`50943565983`, commit `50767bf0d4e3a8bfd7fbd87d18a65ca2480cb581`): FAILURE during `:integration-contract:compileKotlin` at `CssTocParser.kt:414`; synchronous `parse()` called a suspend next-page evaluator. Rhino artifact/source checks and `:app:testDebugUnitTest` were skipped by fail-fast. Records 462–463 address the defect; verification remains pending.

## Second layer — separate extra acceptance

- Room KSP/schema export and API 35 Room instrumentation are isolated in the manual-only `.github/workflows/legado-stage2-room-tests.yml`.
- The remaining eight-category full acceptance, API 28/35 WebView/RuleAnalyzer emulator coverage and real-source end-to-end acceptance remain second-layer work.
- This workflow is not started.

## Safety and authorization

- The first-layer run 548 was user-started and failed; it was not cancelled or rerun. No second-layer run or APK build was started.
- No server was accessed. The original APK and original local data remain untouched and read-only.
- Current-source regressions remain unverified until a subsequent authorized validation run.
