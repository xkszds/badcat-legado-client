

### 4.27.481 Task 026FK continuation registration — BookChapter body/resource file lifecycle and host chapter-cache owner closure (2026-11-29)

- Registered from start HEAD `03c740ba9d00c5516458f18066a99df4643f3a69`; registration commit is recorded in the paired audit note. Fixed upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Scope: static trace of BookChapter body/resource file creation, read, deletion, backup/export/import/restore and source/book replacement callers; inspect Badcat host chapter-content cache key/owner/invalidation/pruning lifecycle. Distinguish TOC rows, body files, resource files, audio cache and host offline chapter cache.
- Allowed tracked files: paired audit note and this overview only. No source/product/test/Gradle/workflow/DB/schema/UI/data edits; no tests/build/CI/device/runtime/network/live-source execution.
- Acceptance: record exact upstream/host blob evidence, path-level lifecycle and backup/restore coverage, source/book delete/replace cleanup, host cache owner/invalidation/pruning, bounded search limitations, docs-only diff and readback.
- Stop on branch/pin drift, unavailable evidence, bounded search preventing reliable ownership claims, destructive cleanup ambiguity or need for runtime proof. Do not select provider or start Stage-1.
- Gate unchanged: Task 026FK PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
