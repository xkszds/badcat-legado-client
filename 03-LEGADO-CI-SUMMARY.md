# Third-category CI summary

## Purpose

- This file records only the third-category validation scope, authorization boundaries and current status. It is not a per-run ledger; inspect GitHub Actions history only when a specific historical fact is necessary.
- Detailed implementation history belongs in 03-LEGADO-RUNTIME-INDEX.md and docs/project-completion-checklist.md.

## Current status — 1585

- HTTP TTS cancellable download/cache, system TTS primitives, reader host/session, image/UTF-16 mapping, paragraph speech queue and a foreground platform-TTS service are source-connected.
- Regression sources are present but NOT EXECUTED. Full pinned BaseReadAloudService parity, HttpReadAloudService, ReadAloud facade and reader UI entry point remain open.
- No Gradle, CI, APK, artifact download or server action was started. Third-stage completion is not claimed.

## Validation contract

- The user's first layer is limited to implemented-function/contract tests, pinned Rhino dependency verification, restricted Rhino host tests and third-category app unit tests.
- The existing legado-stage1-tests.yml additionally runs Room KSP/schema export and Android Room instrumentation; do not trigger it as a first-layer-only run unless those extra checks are explicitly authorized or a genuinely scoped execution path exists.
- Only after the entire first layer is complete may the separate eight-category second-layer acceptance begin.
- Do not modify workflows, start/cancel CI, build APKs or use a server without explicit authorization. Current commits use [skip ci].
- Never report tests as passed unless they were actually executed and results inspected.
