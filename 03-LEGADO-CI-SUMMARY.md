## Current status — 1584

- Added ReadAloudParagraphMapper to convert reader UTF-16 text/image anchors into existing ParagraphItem/ParagraphPositionRange data for ParagraphSpeechQueue.
- Mapper regression sources cover image ordering, emoji offsets, unresolved image URLs and speech text continuity; not executed.
- BaseReadAloudService/HttpReadAloudService still not migrated. No Gradle, CI, APK, artifact download or server action.


## Current status — 1583

- Migrated ChapterStopTimer count bounds, natural chapter completion and sleep-timer increment policy. Focused unit test source added but unexecuted.
- BaseReadAloudService media/session lifecycle and playback are still open. No Gradle, CI, APK, artifact download or server action.


## Current status — 1582

- ChapterContent now carries typed image anchors with resolved URL/alt text/UTF-16 offsets and an explicit completeness flag. HTML parser preserves DOM order without injecting visible markers; pagination offsets are composed; text replacement invalidates stale anchors.
- ReadAloudReaderSession and reader snapshots carry image anchors. Parser, pagination, replacement-invalidation and session regression sources are present but unexecuted.
- Reader UI remains unchanged and does not render images. BaseReadAloudService/HttpReadAloudService remain open. No Gradle, CI, APK, artifact download or server action.


## Current status — 1581

- Added a process-scoped ReadAloudReaderSession retaining the existing ReadingEngine, TOC BookChapter list, current text/paragraph snapshot and UTF-16 progress. The registry exposes retain/release so a foreground service can continue chapter loads after Activity destruction.
- SourceChapterActivity publishes TOC and chapter updates. Regression sources cover session next-chapter loading and progress clamping; not executed.
- Image anchors remain open; BaseReadAloudService/HttpReadAloudService do not yet consume/retain the session. No Gradle, CI, APK, artifact download or server action.


## Current status — 1580 (PARTIAL)

- Added stable UTF-16 paragraph ranges, matching data attributes in the existing WebView DOM, spoken-offset scroll synchronization, previous/next chapter host methods and a last-snapshot/hostAvailable registry state.
- Regression sources cover emoji/UTF-16 offsets, registry detach/host-loss state and paragraph markup; not executed.
- Image anchors remain unavailable because current ChapterContent is text-only. Activity destruction also loses the live ReadingEngine/TOC session, so background playback cannot yet continue into the next chapter. BaseReadAloudService/HttpReadAloudService remain open. No Gradle, CI, APK, artifact download or server action.


## Current status — 1579 (PARTIAL)

- Added a typed reader-host adapter and connected SourceChapterActivity to expose its current source/book/chapter/text snapshot, main-thread chapter-load callback and status reporting. Existing WebView layout is unchanged.
- Missing: paragraph/image UTF-16 mapping, previous/next chapter helpers, read-aloud progress synchronization, process-scoped session continuity after Activity destruction and host-loss recovery. Do not claim the reader-host contract or read-aloud playback closed.
- Registry/Activity source-contract tests are present but unexecuted. No Gradle, CI, APK, artifact download or server action.


# Third-category CI summary

## Purpose

- This file records only the third-category validation scope, authorization boundaries and current status. It is not a per-run ledger; inspect GitHub Actions history only when a specific run is relevant.
- Detailed implementation history belongs in 03-LEGADO-RUNTIME-INDEX.md and docs/project-completion-checklist.md.

## Current status — 1579

- HTTP TTS cancellable download/atomic file cache, MediaHelp/system TTS primitives, paragraph item/collector, speech chunk queue, event-driven prefetch and follow-state helpers are source-connected.
- Regression sources are present but NOT EXECUTED. Full BaseReadAloudService/HttpReadAloudService/ReadAloud/TTSReadAloudService and real reader-host integration remain open.
- No Gradle, CI, APK, artifact download or server action was started. Third-stage completion is not claimed.

## Validation contract

- The user's first layer is limited to implemented-function/contract tests, pinned Rhino dependency verification, restricted Rhino host tests and third-category app unit tests.
- The existing legado-stage1-tests.yml additionally runs Room KSP/schema export and Android Room instrumentation; do not trigger it as a first-layer-only run unless those extra checks are explicitly authorized or a genuinely scoped execution path exists.
- Only after the entire first layer is complete may the separate eight-category second-layer acceptance begin.
- Do not modify workflows, start/cancel CI, build APKs or use a server without explicit authorization. Current commits use [skip ci].
- Never report tests as passed unless they were actually executed and results inspected.
