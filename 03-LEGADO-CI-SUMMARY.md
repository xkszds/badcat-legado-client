# Third-category Legado runtime and validation boundary summary

## Purpose

This file records only the current third-category scope, concise implementation status, and validation authorization boundary. Detailed implementation records belong in 03-LEGADO-RUNTIME-INDEX.md and docs/task-registers/03-LEGADO-RUNTIME.md.

## Current status — record 455

- Fixed upstream: LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9.
- Active scope: third-category item 6 — Android Legado host integration and end-to-end engine data path.
- Host composition: production search/detail/TOC/content and source helpers reuse the application-owned factory, engine, catalog, request gateway, and source script runtime (records 448–451).
- Single-chapter content: SourceChapterContentService delegates to pinned WebBook.getContentAwait(needSave=true) using persisted Book/BookSource/BookChapter identity; rendered text/image anchors flow through the existing ContentProcessor. Native single-chapter reads bypass the auxiliary ChapterContentCache so BookHelp remains the sole token/version/cache owner (record 455).
- Error propagation: native single/batch and ContentProcessor boundaries preserve wrapped RhinoHostFailure codes, cancellation, NETWORK, RULE_TIMEOUT, NOT_FOUND and UNSUPPORTED_RULE instead of flattening all exceptions to PARSE (record 454). Regression sources added, NOT RUN.
- Batch fallback: the existing WebBook.getContentBatchAwait batch path is unchanged; chapters not saved by the batch rule fall back through the same native single-chapter path.
- Regression sources for the native loader, request bypass, chapter identity, image-anchor preservation, and native-vs-auxiliary cache isolation are added. All remain NOT RUN.
- PoC-3 nested AJAX/WebView host capabilities not approved by the user remain fail-closed. Native WebBook integration does not approve or bypass those gates.

## Validation boundary

- No Gradle/JUnit, Android instrumentation, compilation, first-layer validation, CI, APK build, device test, or real-source E2E was run.
- Do not start/cancel CI, modify workflows, build APKs, or begin the separate second-layer eight-category acceptance without the required explicit authorization.
- No server was accessed. The original APK and original local data remain untouched and read-only.
