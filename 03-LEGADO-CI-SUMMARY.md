# Third-category Legado runtime and validation boundary summary

## Purpose

This file records only the current third-category scope, concise implementation status, and validation authorization boundary. Detailed implementation records belong in 03-LEGADO-RUNTIME-INDEX.md and docs/task-registers/03-LEGADO-RUNTIME.md.

## Current status — record 453

- Fixed upstream: LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9.
- Active scope: third-category item 6 — Android Legado host integration and end-to-end engine data path.
- Host composition: production search/detail/TOC/content and source helpers reuse the application-owned factory, engine, catalog, request gateway, and source script runtime (records 448–451).
- Single-chapter content: SourceChapterContentService now delegates to the production native loader, which resolves persisted Book, full BookSource JSON, and the unique BookChapter index+URL pair before calling pinned WebBook.getContentAwait(needSave=true). The rendered result is converted to reader text/image anchors and passed through the existing Legado ContentProcessor.
- Batch fallback: the existing WebBook.getContentBatchAwait batch path is unchanged; chapters not saved by the batch rule fall back through the same native single-chapter path.
- Regression sources for the native loader, request bypass, chapter identity, and image-anchor preservation are added. All remain NOT RUN.
- PoC-3 nested AJAX/WebView host capabilities not approved by the user remain fail-closed. Native WebBook integration does not approve or bypass those gates.

## Validation boundary

- No Gradle/JUnit, Android instrumentation, compilation, first-layer validation, CI, APK build, device test, or real-source E2E was run.
- Do not start/cancel CI, modify workflows, build APKs, or begin the separate second-layer eight-category acceptance without the required explicit authorization.
- No server was accessed. The original APK and original local data remain untouched and read-only.
