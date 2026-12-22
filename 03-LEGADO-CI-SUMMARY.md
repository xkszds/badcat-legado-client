# Third-category Legado runtime and validation boundary summary

## Purpose

This file records the current third-category six-item aggregate and its two-layer validation boundary. Detailed implementation records belong in 03-LEGADO-RUNTIME-INDEX.md and docs/task-registers/03-LEGADO-RUNTIME.md.

## Current status — record 461

- Fixed upstream: LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9.
- Scope reviewed together: third-category items 1–6, in their fixed order; item 6 remains the latest active implementation item.
- Review: no new production implementation gap was found in the reviewed six-item call chain. Record 460's upstream-default blank chapter title correction remains part of the aggregate.
- Item 1: pinned models, raw JSON projection, lossless import/export and Room raw companion path reviewed.
- Item 2: AnalyzeRule/AnalyzeUrl and Phase 2 exclusions reviewed; no recorded reopen condition triggered. Selector/rule compatibility remains partial where the compatibility matrix says so.
- Item 3: BaseSource blob matches pinned upstream; JsExtensions ABI/source binding and lifecycle reviewed. PoC-3 six gates remain NOT VERIFIED / NOT APPROVED; production nested AJAX/WebView stays fail-closed.
- Item 4: shared search/detail/TOC/content engine/runtime/request chain, direct-detail response reuse, pagination, URL identity and typed stage failures reviewed.
- Item 5: native batch dispatch, BatchContentContext, request-start cache tokens, BookHelp sole cache owner, fallback and invalidation/release paths reviewed.
- Item 6: application-owned factory/engine, shared source catalog/login/runtime, native WebBook single/batch content and chapter index resume/bookmark wiring reviewed.

## First layer — one aggregate run

- Included: `:integration-contract:test`, pinned Rhino artifact and extension-source integrity checks, and `:app:testDebugUnitTest` (restricted Rhino host plus third-category app unit regressions).
- Workflow: `.github/workflows/legado-stage1-tests.yml`.
- Status: workflow scope separated; execution pending manual dispatch. The connected GitHub actions do not expose a workflow-dispatch action in this session. No run is claimed.

## Second layer — separate extra acceptance

- Room KSP/schema export and API 35 Room instrumentation are now isolated in the manual-only `.github/workflows/legado-stage2-room-tests.yml`.
- The remaining eight-category full acceptance, API 28/35 WebView/RuleAnalyzer emulator coverage and real-source end-to-end acceptance remain second-layer work.
- This workflow is not started in this task.

## Safety and authorization

- No CI run was started or cancelled; no APK was built.
- No server was accessed. The original APK and original local data remain untouched and read-only.
- Source regressions remain unexecuted until the first-layer workflow actually runs.
