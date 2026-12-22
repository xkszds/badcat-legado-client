# Third-category Legado runtime and validation boundary summary

## Purpose

This file records only the current third-category scope, concise implementation status, and validation authorization boundary. Detailed implementation records belong in 03-LEGADO-RUNTIME-INDEX.md and docs/task-registers/03-LEGADO-RUNTIME.md.

## Current status — record 458

- Fixed upstream: LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9.
- Active scope: third-category item 6 — Android Legado host integration and end-to-end engine data path; item 4 TOC semantics remain a dependency being closed.
- TOC parity: SourceTocService now deduplicates chapter records by BookChapter equality like pinned BookChapterList/LinkedHashSet, not URL; same-URL distinct chapter records survive and receive stable indexes (record 458). Regression source added, NOT RUN.
- Host composition: production search/detail/TOC/content and source helpers reuse the application-owned factory, engine, catalog, request gateway, and source script runtime (records 448–451).
- Single-chapter content: SourceChapterContentService delegates to pinned WebBook.getContentAwait(needSave=true) using persisted Book/BookSource/BookChapter identity. Native reads bypass the auxiliary ChapterContentCache so BookHelp remains the sole token/version/cache owner (record 455).
- Error propagation: native single/batch and ContentProcessor boundaries preserve wrapped RhinoHostFailure codes, cancellation, NETWORK, RULE_TIMEOUT, NOT_FOUND and UNSUPPORTED_RULE (record 454). Regression sources added, NOT RUN.
- Chapter identity: Activity entry points carry BookChapter index + URL; URL-only legacy lookup is accepted only when unique (record 456).
- Resume/bookmark state: saved progress index fallback requires current URL to equal persisted progress URL; bookmark keys include chapter index, while old URL-only keys remain available only when their stored index matches or a complete catalog proves URL uniqueness (record 457). Regression sources added, NOT RUN.
- Batch fallback: WebBook.getContentBatchAwait returns unsaved chapters for the same native single-chapter fallback. Reader prefetch releases failed fallback reservations for retry.
- PoC-3 nested AJAX/WebView host capabilities not approved by the user remain fail-closed. Native WebBook integration does not approve or bypass those gates.

## Validation boundary

- No Gradle/JUnit, Android instrumentation, compilation, first-layer validation, CI, APK build, device test, or real-source E2E was run.
- Do not start/cancel CI, modify workflows, build APKs, or begin the separate second-layer eight-category acceptance without the required explicit authorization.
- No server was accessed. The original APK and original local data remain untouched and read-only.
