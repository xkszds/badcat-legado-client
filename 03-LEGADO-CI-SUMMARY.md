# Third-category CI summary

## Purpose

- This file records only the third-category validation scope, authorization boundaries and current status. It is not a per-run ledger; inspect GitHub Actions history only when a specific historical fact is necessary.
- Detailed implementation history belongs in 03-LEGADO-RUNTIME-INDEX.md and docs/project-completion-checklist.md.

## Current status — 1590

- HTTP TTS cancellable download/cache, system TTS primitives, reader host/session, image/UTF-16 mapping, paragraph speech queue a foreground platform-TTS service and active-session media-button/headset routing are source-connected.
- Incoming-call pause/resume now follows both pinned preferences and live preference changes; READ_PHONE_STATE permission handling and teardown are source-connected. Regression sources are present but NOT EXECUTED. The chapter-stop and pause-aware minute timer are now connected to service lifecycle, notification and EventBus; tests remain NOT EXECUTED. A typed ReadAloud control facade now routes the current-session command subset to the single playback service. The pinned HTTP TTS request/validation/cache-preparation provider and queue/pause helpers are source-present but NOT YET connected to ExoPlayer playback or per-book/global engine selection. Full HttpReadAloudService parity, upstream follow/event-bus control and reader UI entry point remain open. Regression sources NOT EXECUTED.
- No Gradle, CI, APK, artifact download or server action was started. Third-stage completion is not claimed.

## Validation contract

- The user's first layer is limited to implemented-function/contract tests, pinned Rhino dependency verification, restricted Rhino host tests and third-category app unit tests.
- The existing legado-stage1-tests.yml additionally runs Room KSP/schema export and Android Room instrumentation; do not trigger it as a first-layer-only run unless those extra checks are explicitly authorized or a genuinely scoped execution path exists.
- Only after the entire first layer is complete may the separate eight-category second-layer acceptance begin.
- Do not modify workflows, start/cancel CI, build APKs or use a server without explicit authorization. Current commits use [skip ci].
- Never report tests as passed unless they were actually executed and results inspected.
