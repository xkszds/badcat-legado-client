

### 4.27.481 Task 026FK continuation registration — BookChapter body/resource file lifecycle and host chapter-cache owner closure (2026-11-29)

- Registered from start HEAD `03c740ba9d00c5516458f18066a99df4643f3a69`; registration commit is recorded in the paired audit note. Fixed upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Scope: static trace of BookChapter body/resource file creation, read, deletion, backup/export/import/restore and source/book replacement callers; inspect Badcat host chapter-content cache key/owner/invalidation/pruning lifecycle. Distinguish TOC rows, body files, resource files, audio cache and host offline chapter cache.
- Allowed tracked files: paired audit note and this overview only. No source/product/test/Gradle/workflow/DB/schema/UI/data edits; no tests/build/CI/device/runtime/network/live-source execution.
- Acceptance: record exact upstream/host blob evidence, path-level lifecycle and backup/restore coverage, source/book delete/replace cleanup, host cache owner/invalidation/pruning, bounded search limitations, docs-only diff and readback.
- Stop on branch/pin drift, unavailable evidence, bounded search preventing reliable ownership claims, destructive cleanup ambiguity or need for runtime proof. Do not select provider or start Stage-1.
- Gate unchanged: Task 026FK PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.


### 4.27.481 Task 026FK checkpoint — BookChapter body/resource files and host chapter-cache owner lifecycle (2026-11-29)

- Static audit traced pinned Legado `BookHelp` body files and resource/image subtrees under `externalFiles/book_cache/<book-folder>`, separate EPUB materialization under `externalFiles/epub`, explicit `delContent`/per-book clear, orphan sweep, and folder moves during book rename/source replacement. `BookChapterDao.delByBook` only deletes TOC rows; it does not delete these files.
- Backup/restore inspection: selected backup data plus media allowlist (`covers`, `bg`, read-record covers) excludes `book_cache` body/resources, reversed markers and `epub` materialization. No chapter-body/resource file restore path was found in the inspected Backup/Restore implementation.
- Host cache is separate: `filesDir/legado_chapter_cache`, source/book/index SHA-256 identity, 4 MiB per-entry and 64 MiB total LRU budget, AtomicFile writes and process-wide in-memory save fence. Contract exposes only per-chapter invalidation; no bulk source/book invalidation API or production invalidation caller surfaced in bounded search.
- Source catalog remove/replacement invokes `RhinoSourceScriptRuntime.clearSourceState`, which clears script/bridge/KV/source-file/login/Cookie state, but does not connect to the separately constructed `FileChapterContentCache`. A replaced source with unchanged sourceId/bookUrl/chapter index/URL can therefore retain a still-TTL-valid old parsed chapter; changed identities leave old files for LRU eviction. Static risk only.
- Evidence and exact blob SHAs are recorded in `docs/audits/task026fk-runtime3-dao-helper-caller-closure.md`, section 4.27.481.
- **Still open:** maintenance sweep timing/failure/process-death; all indirect replacement paths; explicit host source/book-wide invalidation and stale-entry reclamation; multi-process behavior; any backup path outside inspected Backup/Restore. No tests/build/CI/device/runtime/network/live-source execution.
- Gate unchanged: Task 026FK PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- Next: close remaining replacement caller gaps and decide whether host source/book cache invalidation contract is required. Do not select provider or start Stage-1.
