# Task 026FK — Runtime-3.0 pinned DAO/helper caller closure

## Registration (2026-11-29)

- **Task ID:** `R3-S0-T026-PHASE-A-RUNTIME3-DAO-HELPER-CALLER-CLOSURE-026FK`.
- **Status:** registered / in_progress; read-only static source and caller audit.
- **Registration branch:** `integration/legado-upstream-runtime`.
- **Registration HEAD:** `03fd699752ae3b6239f127348be088036d36a97c` (latest branch tip fetched from origin before registration).
- **Fixed Legado pin:** `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Predecessor:** Task 026FJ scoped result; this task addresses its first explicit remaining Stage-0 gap.
- **Trigger:** 026FJ established a static cross-domain Badcat/upstream owner map, but it did not close the complete current-pinned DAO/helper production caller sets or all owner transitions. The master plan requires actual caller/transaction/identity evidence, not just entity/DAO schema descriptions.
- **Goal:** close the pinned upstream BookSource, Book, BookChapter, ReadRecord, Bookmark and chapter/generic-cache DAO/helper caller graph, and map the corresponding Badcat entrypoints and owner transitions. This is a static Stage-0 evidence task only; it does not select or implement a persistence provider.
- **Scope:**
  1. Reconcile exact pinned declarations, DAO methods, annotations/transactions, helper methods and source/product callers for BookSource, Book, BookChapter, ReadRecord, Bookmark, chapter-body cache and generic CacheManager/ACache.
  2. Trace direct and transitive production callers, receiver/overload, operation semantics (insert/upsert/update/delete/clear/import/export/replace), transaction boundary and caller family. Separate App/product UI, source-runtime, import/export, cleanup and background/service call paths.
  3. Compare current Badcat source catalog, book/detail/TOC/content services, progress/favorites/bookmarks/history/chapter cache, and import/export entrypoints. Record owner changes and projections without treating transient DTOs or caches as canonical records.
  4. Reconcile identity/key semantics and deletion/replace/clear effects, including cross-source and user-owned state preservation.
  5. Record exact blob/source hashes, caller manifests, transaction matrix, host-delta matrix, tests that exist (not executed), unresolved reflection/dynamic callers, and falsifiable Stage-0 closure requirements.
- **Required outputs:** exact branch/HEAD/pin identity; pinned DAO/helper declaration inventory; receiver-qualified production/test caller matrix; transaction/atomicity and operation matrix; import/export/owner-transition map; Badcat host owner/caller crosswalk; identity and cache-key reconciliation; user/source/shared/derived state classification; evidence manifests and SHA-256; explicit remaining gaps and stop conditions.
- **Allowed tracked files:** this note and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md` only. Temporary evidence under `/tmp/task026fk-runtime3-dao-helper-callers/`.
- **Dependencies/reuse:** Task 026FJ note and overview §4.27.436; Task 026FG/026FH/026FI notes; prior BookSource, Book/BookChapter, CacheManager/ACache and chapter-cache audits; Runtime-3.0 architecture master plan §§5–7. Reuse existing evidence where exact source blobs match; do not repeat completed field/schema audits.
- **Exclusions:** no production/upstream source, test/fixture, Gradle/module/dependency/workflow, DB/Room/schema/catalog format, migration, data, manifest/license/notice, UI/Reader changes; no import/export mutation; no runtime/build/test/CI/device/network/live-source execution; no provider selection, dual-write, schema freeze, Stage-1 or Task 027 authorization; no full compatibility claim.
- **Acceptance:** exact current branch and pinned source identity; all in-scope DAO/helper production callers are mapped or explicitly classified as dynamic/unknown; caller operations reconcile with transactions and owner boundaries; Badcat projections/caches are not mislabeled authoritative; user-owned state and shared-domain state are protected; import/export/replace/delete paths and missing recovery proofs are explicit; source and output checksums pass; docs-only diff and readback pass.
- **Stop conditions:** branch/pin/source drift; missing exact caller evidence; any required runtime/fault-injection proof; need for source/test/schema/provider changes; unsafe user-data or cross-source deletion; scope overlap requiring an earlier audit to be reopened; or tracked diff outside the two allowed files.
- **Gate at registration:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- **Next:** perform the bounded static caller/transaction/owner audit from the exact pinned source and current Badcat snapshot; record unresolved backup/restore, process-death/multiprocess and typed HostPort questions as explicit gaps rather than inferring proof.
