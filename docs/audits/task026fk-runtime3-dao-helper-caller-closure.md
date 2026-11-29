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

## Static caller/owner checkpoint — PARTIAL / IN_PROGRESS (2026-11-29)

- **Execution source snapshot:** Badcat code baseline `0b908512268602b78878527d994df4399fff143b`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`. The fetched remote branch diff after this code baseline contains documentation-only changes; no source/test/build code changed after the audited code snapshot.
- **Evidence directory:** `/tmp/task026fk-runtime3-dao-helper-callers/`.
- **Inventory:** 282 declarations across six DAOs and two helpers; 535 receiver-qualified DAO call hits across 138 unique upstream source/test files; 285 `BookHelp`/`CacheManager`/`ACache` hits across 94 unique files; 65 Badcat host owner/caller hits across 13 files. The receiver-qualified matrix has 885 path/line rows. Broad unqualified method-name matching produced 21,324 noisy hits and was explicitly discarded, not used as evidence.
- **DAO annotation inventory:** `BookSourceDao` 10 `@Transaction` methods; `BookDao` 14; `BookChapterDao` 0; `ReadRecordDao` 4; `BookmarkDao` 0; `CacheDao` 0. This is annotation count only: Room primitive insert/update/delete calls may have per-method transaction semantics; absence of `@Transaction` is not evidence that each primitive write is non-atomic. Cross-method/cross-domain atomicity remains separate.
- **Backup/restore:** Backup groups Book + BookMemo in one `appDb.runInTransaction`, but reads Bookmark, BookSource, ReadRecord and runtime-source Cache in separate operations, so it is not a cross-domain snapshot. Restore is phased across Book, BookMemo, Bookmark, BookSource, ReadRecord, Cookie and runtime-source Cache; only each ReadRecord lookup/merge/insert is explicitly wrapped in a per-record transaction. Cache restore then calls `AppCacheManager.clearSourceVariables()`. No whole-restore transaction is evidenced.
- **Export/TOC:** `ExportBookService` contains direct `BookChapterDao.delByBook` then `insert` operations and reads chapter bodies/images via `BookHelp`; a caller-wide transaction across the sequence is not established.
- **Shared helper ownership:** `CacheManager`/ACache has callers for BaseSource login headers/userInfo/source variables, CookieStore/CookieManager session/cookie memory, WebView results, InfoMap, cover rules and other App/media/config cache entries. It is a shared App service, not one Runtime-owned cache and not the chapter-body cache.
- **Badcat owner crosswalk:** source JSON import/export/remove is in `FileBookSourceCatalog`; `FavoriteSyncActivity` backs up favorites/folders only; `BadcatReadingStateRepository` owns progress/bookmark/history preferences; `FileChapterContentCache` owns derived chapter files. Task 026FJ found no canonical durable Book/BookChapter owner in the inspected source-reading path. No cross-domain transaction is established.
- **Input manifest SHA-256:** `b6ddce70992a2a4f92c3182ee12b649d72a84b5e0b2a316fb98342f250a1e991`; 26/26 source inputs passed `sha256sum -c`.
- **Caller matrix SHA-256:** `79ddd3d1ba197c771dfc1a0a6e7495471a8cba763d2e58a107a03debdff0a936`.
- **Result checkpoint SHA-256:** `f4237e15e7cebcaf2f269a3f1bc8f66fe124fd28274f1b3a30df22c26ce6ae48`; all six evidence output hashes passed.
- **Not accepted yet:** per-method closure against aliases/method references/generated accessors/reflection is incomplete; detailed import/export/replace/delete and rename/cleanup effects need path-by-path reconciliation; backup/restore crash safety, migration, process death/restart and multiprocess behavior are untested; typed HostPort contracts remain unresolved. No test/build/CI/device/network/live-source execution or source/test/Gradle/DB/schema/UI/data change.
- **Gate unchanged:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- **Next:** finish method-level caller/operation closure and source/book owner-transition matrix, then record the remaining recovery and HostPort blockers; do not choose a provider or begin Stage-1.


## Host owner-transition follow-up — GitHub source readback (2026-11-29)

This follow-up narrows the Badcat host-side import/export/delete and user-state transitions from the exact files read from the registered integration branch. It is still static source evidence; no execution or mutation was performed.

### Exact host source blobs read

| File | Git blob SHA | What was inspected |
|---|---|---|
| `app/src/main/java/app/badcat/client/FileBookSourceCatalog.kt` | `815c081940767dc3ab156f07fc94d3688dab1257` | catalog import/replace, enable, remove, export, invalidation callback, AtomicFile, Mutex |
| `app/src/main/java/app/badcat/client/SourceCatalogActivity.kt` | `20ca409aa192ce4e2f7a7d6e41de9a8fac059e6b` | catalog construction, import/export entrypoints, source removal UI, explicit login/Cookie clearing |
| `app/src/main/java/app/badcat/client/FavoritesActivity.kt` | `f541e0338f74605e2e86cddaf7b6411b03433ee1` | favorite identity and CRUD, folder moves/deletes, replaceAll |
| `app/src/main/java/app/badcat/client/FavoriteSyncActivity.kt` | `b3c76389ee275021ffda88209e4d2936b72fd235` | favorites-only JSON backup/restore |
| `app/src/main/java/app/badcat/client/BadcatReadingStateRepository.kt` | `916465a757f4430bd17975b4986c352c07d6d413` | progress, bookmark and history keys/operations |
| `app/src/main/java/app/badcat/client/ReadingHistoryActivity.kt` | `afdb5dbf6d04a11f8005610ee14375fbe0c0c9bb` | history-only removal/clear and navigation |

These are Git blob SHAs returned by GitHub, not SHA-256 file digests. The upstream DAO/Restore/ExportBookService paths were not available through the GitHub Contents endpoint at the attempted repository paths; the previously verified local pinned-source excerpts and input manifest remain the evidence for those upstream paths. Do not treat the 404 as evidence that upstream callers do not exist.

### Confirmed host transition matrix

| Operation | Current owner / identity | Side effect and atomicity evidence | Stage-0 implication |
|---|---|---|---|
| Import source JSON | `FileBookSourceCatalog`, keyed by `sourceId` | Decodes one object/array; merges by ID; existing ID is replaced in place in a LinkedHashMap; persists catalog with Android `AtomicFile`; only after write invokes invalidation for changed IDs | Catalog write and runtime-state invalidation are not one transaction |
| Remove source | `FileBookSourceCatalog`, keyed by `sourceId` | Writes filtered catalog first, then invokes per-source invalidation; cleanup failures return Failure after the catalog has already changed; no rollback of the catalog is shown | Caller can receive failure despite durable deletion; retry/idempotency and partial-cleanup recovery need explicit contract |
| Enable/disable source | same catalog | Rewrites enabled flag in source JSON; no runtime invalidation callback in this method | Enabled-state transition semantics for already-created runtime objects remain unproven |
| Export sources | same catalog | Exports only ordered source descriptor JSON; does not export runtime session/cookie state | Descriptor export is not a full runtime-state backup |
| Source management UI | `SourceCatalogActivity` | Constructs catalog with callback `sourceScriptRuntime.clearSourceState(sourceId)`; UI copy explicitly says source deletion preserves favorites and reading progress; login/Cookie can also be explicitly cleared through separate stores | Source removal must not cascade into user-owned favorite/progress/bookmark/history data |
| Favorite CRUD | `FavoriteBooks`, identity `(sourceId, bookUrl)` | Separate SharedPreferences JSON for books and folders; source deletion has no direct FavoriteBooks cascade in the inspected path | Favorite is user-owned, not source-owned |
| Delete favorite folder | `FavoriteBooks` | Reassigns books to default folder in one preference write, then deletes folder in another write | Crash between writes can leave an orphan folder reference or stale folder; no cross-pref transaction |
| Replace favorite backup | `FavoriteSyncActivity` → `FavoriteBooks.replaceAll` | Parses and validates full payload, then writes folders and books separately; restore replaces all current favorites/folders. Export contains sourceId/bookUrl/name/folderId/coverUrl/addedAt but omits the optional status field | Restore is not atomic across the two preference keys; status is not round-tripped by this backup format |
| Progress | `BadcatReadingStateRepository`, source+book key; chapter state adds chapter URL | Last chapter and scroll offsets use separate encoded preference keys; save/clear are individual SharedPreferences edits | Progress is not a single transactional record with favorites/history |
| Bookmark | same repository, identity `(sourceId, bookUrl, chapterUrl)` encoded as URL-safe Base64 of newline-separated fields | Scroll/title/book-name/time are stored under four distinct keys in one editor batch; remove similarly removes four keys; clear scans bookmark-prefixed keys | Bookmark is user-owned; its storage is distinct from progress/history and has no demonstrated source-delete cascade |
| History | same repository, identity `(sourceId, bookUrl)` | History is a JSON array in a separate SharedPreferences file; save replaces prior entry for same source+book; remove/clear only affect history | History is not transactionally coupled to progress/bookmark/favorite |
| History UI removal | `ReadingHistoryActivity` | Per-row removal calls `removeHistory`; clear calls `clearHistory`; UI explicitly says it does not delete favorites, bookmarks or progress | User-facing delete semantics preserve other user-owned state |

### Additional exact conclusions

- `FileBookSourceCatalog` uses a process-global coroutine `Mutex` to serialize catalog instances in one process and `AtomicFile` for the source JSON file. This is not evidence of cross-process/multiprocess serialization or atomicity with the callback-owned runtime stores.
- For import and remove, source JSON is committed before runtime invalidation. If invalidation throws, the API returns Failure while the source descriptor change remains persisted. The caller must not interpret Failure as “nothing changed”.
- Source removal's invalidation callback in the current UI is `RhinoSourceScriptRuntime.clearSourceState(sourceId)`; the exact complete set of stores cleared by that method still needs method-level inspection before claiming all login, cookie, JS key/value, file-cache and session state is covered.
- The UI has a separate explicit clear-login action that calls login-session clear and cookie removal as separate operations. No atomic transaction across those stores is shown.
- Favorite backup is deliberately favorites/folders only; it is not a whole-app backup and does not include progress, bookmarks, history, source descriptors, login state or cookies.
- Favorite backup export omits `FavoriteBook.status`; restore constructs records without status, so this optional field is lost on a backup/restore round trip.
- Favorite folder deletion and `replaceAll` persist two preference keys sequentially. The inspected code contains no transaction spanning those keys.
- Reading progress, bookmark and history remain separate SharedPreferences domains. The repository centralizes access but does not establish a single durable Book/BookChapter owner or a cross-domain transaction.

### Updated unresolved items

- Inspect `RhinoSourceScriptRuntime.clearSourceState` and the exact stores it clears; prove cleanup idempotency and partial-failure recovery.
- Reconcile source import replacement behavior for same-ID descriptor changes with in-flight runtime instances and cached source-derived data.
- Complete exact pinned DAO operation-by-operation caller reconciliation for Book replace/delete, TOC refresh, chapter cache cleanup, ReadRecord/Bookmark rename/delete and Restore phases. The local receiver-qualified matrix remains a candidate inventory, not full alias/reflection closure.
- No crash injection, process death/restart, multiprocess test, migration rehearsal, backup rollback, or real Android execution was performed.
- The GitHub Contents API returned 404 for the attempted upstream `Restore.kt` and `ExportBookService.kt` paths; retain prior pinned-source local evidence and do not infer absence from that endpoint result.
- Status remains **PARTIAL / IN_PROGRESS / NOT ACCEPTED**. Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


## Runtime source-state cleanup — method-level GitHub closure (2026-11-29)

This follow-up closes the previously open direct cleanup path for the current Badcat source catalog UI. It is static source inspection only; no runtime, tests, build, CI, device, network or live-source execution was performed.

### Exact current-branch source blobs

| File | Git blob SHA | Verified behavior |
|---|---|---|
| `FileBookSourceCatalog.kt` | `815c081940767dc3ab156f07fc94d3688dab1257` | Replaces same-ID descriptors and removes descriptors by writing the AtomicFile catalog first, then invoking invalidation callback(s); returns Failure if callback cleanup fails, without rolling back the already committed catalog |
| `SourceCatalogActivity.kt` | `20ca409aa192ce4e2f7a7d6e41de9a8fac059e6b` | Supplies `sourceScriptRuntime.clearSourceState(sourceId)` as catalog invalidation callback; the remove UI reports success only after callback returns |
| `RhinoSourceScriptRuntime.kt` | `879d6ed978894b16271cf5207348176fd040eda7` | Serializes clear with per-source evaluation mutex; clears process-wide scope/hash/global maps, then all live runtime instances' Java/source/cache extensions, KV, file cache, physical cache, login session and Cookie callbacks; aggregates caught cleanup exceptions |
| `BadcatReadingEngineFactory.kt` | `cd8946aaaffacef3d2a748a537736cf2798c96c8` | Wires one shared cookie store; clear callback resolves source URL through `clearDomain(sourceId)`; cookie state is domain-bucketed, not source-ID partitioned |
| `SharedPreferencesSourceCookieJar.kt` | `2f389d365128529813020b2bd81e242298c298a5` | Stores persistent name/value cookies by effective registrable domain and session cookies in process memory; `clearDomain(sourceKey)` delegates to whole-domain `removeCookie`, clearing persistent bucket, WebView import metadata and session bucket |
| `SharedPreferencesSourceScriptKeyValueStore.kt` | `008996bf594f4e71a397bf6c886f7ac3876d609e` | Prefix-encoded source namespace; `clearSource` removes all keys under that source prefix in one SharedPreferences editor apply |
| `SourceScriptFileCacheStore.kt` | `e2e6ca097ca837926851aae09b81291db28ac583` | Source-prefixed in-memory keys and digest-namespaced AtomicFile cache; disk `clearSource` iterates matching files and calls delete without checking each return value |
| `SourceLoginSession.kt` | `47707cce281d9cdaf79da53d16237334261f69a0` | Login header and encrypted login-info entries are removed by source ID in one SharedPreferences editor apply; in-memory implementation removes both maps |

### Confirmed cleanup sequence and consequences

1. Source import replacement computes changed same-ID descriptors, persists the merged catalog, then invalidates only those changed IDs. New IDs do not trigger cleanup; unchanged descriptors do not trigger cleanup.
2. Source removal persists the filtered catalog, then invalidates the removed source ID. A cleanup failure is reported as Failure even though the descriptor deletion is durable. There is no catalog rollback or durable cleanup journal, so callers must not interpret Failure as “no change”.
3. `clearSourceState` takes the same process-wide per-source mutex used by evaluation, removes global scope/hash state, and attempts cleanup across every currently live runtime instance. Exceptions from individual cleanup actions are accumulated and rethrown after the loop; earlier successful deletions are not rolled back.
4. The physical cache helper wraps filesystem deletion in `runCatching` and suppresses its error; therefore that particular deletion failure is not represented in the aggregate cleanup failure count. The disk script-cache `clearSource` also ignores individual `File.delete()` return values. A successful callback is not proof that every cache file was physically deleted.
5. Cookie storage is shared by effective registrable domain rather than by source ID. Clearing one source URL maps to clearing that entire domain bucket, including persistent and in-memory session cookies plus WebView import metadata. Other source descriptors on the same effective domain can therefore lose their shared cookie state. This may match the pinned CookieStore domain-bucket semantics, but it is a cross-source side effect and cannot be described as strictly source-isolated cleanup.
6. Login header/info and source-script KV/file cache use source-ID namespaces; these are distinct from the shared cookie-domain owner. Runtime scope state is process-wide; source-keyed runtime maps are cleared across the live runtime registry. Weakly reachable runtime instances are not a durable inventory, and process death/restart semantics remain untested.
7. Favorites, progress, bookmarks and history are not called by this cleanup path; their preservation remains consistent with the user-owned-state boundary in the earlier host owner map.

### Updated method-level result

- **Closed for inspected direct path:** source catalog import replacement/removal → callback → runtime scope and bridge state → source KV/file cache/login state → shared domain CookieStore. This is not proof of alias/method-reference/reflection closure across the whole repository or complete cleanup of all possible dynamic owners.
- **New explicit blocker:** cookie cleanup has effective-domain scope, so source removal may clear cookies used by sibling sources sharing that domain. The domain-shared semantics and deletion policy need an explicit typed owner contract before any data-owner PoC.
- **New explicit blocker:** cleanup success under-reports physical cache deletion failures because both the physical cache helper and per-file deletion suppress/ignore errors.
- **Existing blocker remains:** catalog persistence and runtime cleanup are not atomic; partial cleanup has no durable retry journal/rollback; no crash/restart/multiprocess proof; no typed HostPort contract; no method-level closure of every upstream DAO/helper alias/reflection caller.
- No product source/test/Gradle/DB/schema/UI/data changes; no test/build/CI/device/network/live-source execution. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
