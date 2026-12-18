# Third-category CI summary

## Purpose

- This file records only the third-category validation scope, authorization boundaries and current status. It is not a per-run ledger; inspect GitHub Actions history only when a specific historical fact is necessary.
- Detailed implementation history belongs in 03-LEGADO-RUNTIME-INDEX.md and docs/project-completion-checklist.md.

## Current status — 1602

- HTTP TTS cancellable download/cache, system TTS primitives, reader host/session, image/UTF-16 mapping, paragraph speech queue a foreground platform-TTS service and active-session media-button/headset routing are source-connected.
- Incoming-call pause/resume now follows both pinned preferences and live preference changes; READ_PHONE_STATE permission handling and teardown are source-connected. Regression sources are present but NOT EXECUTED. The chapter-stop and pause-aware minute timer are now connected to service lifecycle, notification and EventBus; tests remain NOT EXECUTED. A typed ReadAloud control facade now routes the current-session command subset to the single playback service. HTTP TTS is connected to the retained-session ExoPlayer path using per-book then global numeric HttpTTS selection, with both cached sequential playback and a bounded Media3 streaming playlist. Retry/silent-fallback policy, bounded same-chapter and next-chapter prefetch, and basic follow/EventBus state are source-connected but runtime-unverified; reader UI entry and upstream paragraph-reader entry/exit parity remain open. Named Android system TTS engine selection now follows per-book/global settings with generation-fenced initialization. Bounded file prefetch of up to eleven following paragraph items is connected and cancellation-fenced; this is not the pinned Media3 streaming playlist. Streaming DataSource/Downloader factory is now connected to the retained-session ExoPlayer playlist with a 12-item player bound and bounded cancellable downloader channel. Runtime tests remain NOT EXECUTED. Next-chapter HTTP TTS file prefetch and basic follow/EventBus state are now source-connected; runtime behavior remains unverified. READ_ALOUD_PLAY Bundle entry is now connected for page zero with lifecycle-safe subscription cleanup; non-zero page offsets are rejected until a page map exists. The existing WebView reader now subscribes to paragraph start/stop, playback stop and follow-detached events with lifecycle cleanup, and applies a transient active-paragraph highlight through its existing UTF-16 progress bridge. Paragraph-item playback and chapter commands enter the retained-session service with stable item-ID/UTF-16 positioning; chapter transitions now track waiting state, cancel detached load jobs and reject stale generation results, with an explicit cancellation entry point. Follow-attached host callbacks are generation-fenced but not cancellable through the current host interface. Original paragraph-reader viewport/session and page-level paging semantics remain open. Regression sources NOT EXECUTED.
- No Gradle, CI, APK, artifact download or server action was started. Third-stage completion is not claimed.

## Validation contract

- The user's first layer is limited to implemented-function/contract tests, pinned Rhino dependency verification, restricted Rhino host tests and third-category app unit tests.
- The existing legado-stage1-tests.yml additionally runs Room KSP/schema export and Android Room instrumentation; do not trigger it as a first-layer-only run unless those extra checks are explicitly authorized or a genuinely scoped execution path exists.
- Only after the entire first layer is complete may the separate eight-category second-layer acceptance begin.
- Do not modify workflows, start/cancel CI, build APKs or use a server without explicit authorization. Current commits use [skip ci].
- Never report tests as passed unless they were actually executed and results inspected.
