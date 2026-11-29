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


## Pinned DAO operation / caller follow-up — Book, TOC, history and restore (2026-11-29)

This follow-up reconciles additional exact pinned Legado declarations and production call paths discovered through GitHub code search and fetched from the immutable upstream ref. It supersedes the earlier open item to inspect the direct Book replacement/deletion, TOC refresh, ReadRecord/Bookmark rename/delete and restore phases, but does not claim whole-repository alias/reflection closure.

### Snapshot identity and exact pinned blobs

- Badcat integration branch HEAD: `248f1e3f1c634eb2821e2b701c0e330671593802`; comparison with the prior checkpoint is identical (0 ahead / 0 behind).
- Comparison from audited Badcat code baseline `0b908512268602b78878527d994df4399fff143b` to current branch reports 41 commits and only documentation paths; no product source/test/build code drift was reported.
- Legado source ref: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- The following are Git blob SHAs returned by GitHub for files at that pinned ref (not SHA-256 file digests):

| Pinned source file | Git blob SHA |
|---|---|
| `app/src/main/java/io/legado/app/data/dao/BookDao.kt` | `1bbdd64cfe9ee60254837aef795a2063125cea82` |
| `app/src/main/java/io/legado/app/data/dao/BookChapterDao.kt` | `91c812847908e637343613d7ef43248611efd3e9` |
| `app/src/main/java/io/legado/app/data/dao/BookmarkDao.kt` | `be19d56f2c0a7a5245573c146bfd359a78970747` |
| `app/src/main/java/io/legado/app/data/dao/ReadRecordDao.kt` | `5a34a0ec5f491cb3208ec351d5c2300f00862d04` |
| `app/src/main/java/io/legado/app/data/entities/Book.kt` | `05024a6c71404eb49c23cd1df0482df365bc63fe` |
| `app/src/main/java/io/legado/app/data/entities/BookChapter.kt` | `9798267c77c9e14d0a673a822930491cd6e44cc1` |
| `app/src/main/java/io/legado/app/data/entities/Bookmark.kt` | `1093970423bc64d7405a142a75befd23c09ec163` |
| `app/src/main/java/io/legado/app/data/entities/ReadRecord.kt` | `961637a9da8cf1197afe1c53a76dd9a4da02ba1d` |
| `app/src/main/java/io/legado/app/data/entities/BookSourceChange.kt` | `9a257e1d77aa763def0160e2b39c0a0dc927efb2` |
| `app/src/main/java/io/legado/app/ui/main/MainViewModel.kt` | `feb8d15067c05af068b1db8b55c3bd0063619135` |
| `app/src/main/java/io/legado/app/ui/book/toc/TocViewModel.kt` | `e0e49ba80e0fc6d5489b686ddc1e88545541577b` |
| `app/src/main/java/io/legado/app/ui/book/info/edit/BookInfoEditViewModel.kt` | `9c5d624096a120e82bdc0c27c9c810ad2c3497b0` |
| `app/src/main/java/io/legado/app/ui/book/audio/AudioPlayViewModel.kt` | `9a78fdba4cf63f56d97134493ebebca8df75b65b` |
| `app/src/main/java/io/legado/app/ui/book/read/ReadBookViewModel.kt` | `2aaf3822c05d169e326c0c2073c0e2298151703f` |
| `app/src/main/java/io/legado/app/model/ReadBook.kt` | `2e83d46de8c4351580f0f65e13fe01310d99f3ee` |
| `app/src/main/java/io/legado/app/service/ExportBookService.kt` | `e5a4b96b69ab1e902705be31d0c5b5701f6574ad` |
| `app/src/main/java/io/legado/app/help/book/BookHelp.kt` | `78e9e82b67145b835678c7aa1111eaf1631b77d2` |
| `app/src/main/java/io/legado/app/help/storage/Backup.kt` | `174a721b30ea2e52d9cdd4fe01f4cc0bb4a8e7f8` |
| `app/src/main/java/io/legado/app/help/storage/Restore.kt` | `bc41f8d8b01d07232c039c7fab1dc3593e66986b` |
| `app/src/main/java/io/legado/app/ui/book/manage/BookshelfManageViewModel.kt` | `209075e87a4c999018c8bd308fa0be2f7154a99e` |
| `app/src/main/java/io/legado/app/ui/book/info/BookInfoViewModel.kt` | `eb0b5853a7e880eb62e33ea1cca4210262adbbb0` |
| `app/src/main/java/io/legado/app/model/localBook/LocalBook.kt` | `05054759f908c1af8ddec6163b7556f46bc9e0b8` |

### Book replacement, deletion and chapter identity

- `BookDao.replace(oldBook, newBook)` is itself `@Transaction`. It selects the persisted cover owner using the new URL if already present (otherwise the old URL), preserves custom/persisted cover URLs and old `ReadConfig`, deletes the old Book row, inserts the replacement, and when the URL changes copies the newer memo to the new URL and deletes the old memo. The replacement operation is therefore atomic for the Book row and memo operations within that DAO method; it does not by itself include caller-side TOC writes or filesystem cache-folder moves.
- `BookDao.delete(vararg)` is `@Transaction`: it deletes each book memo then deletes the Book rows. `BookChapter` declares composite primary key `(url, bookUrl)` and a foreign key to Book.bookUrl with `onDelete = CASCADE`; deleting the Book row therefore cascades its chapter rows. This corrects any interpretation that Book deletion necessarily leaves orphan chapter rows.
- Chapter-body files are not part of the Room cascade. `BookHelp.clearCache(book)` removes the per-book filesystem folder; local-book deletion calls it through `LocalBook.deleteBook`. The ordinary online `Book.delete()` path snapshots history and calls BookDao.delete but does not directly call `BookHelp.clearCache`; stale derived folders are instead eligible for the separate `BookHelp.clearInvalidCache()` sweep, which derives retained folders from the current Book rows. The DB cascade and file cleanup are separate owners and are not one transaction.
- `Book.delete()` first clears the active ReadBook reference when matching, then calls `saveReadRecordSnapshot()`, then BookDao.delete. The snapshot helper has its own transaction and only updates an existing local-device ReadRecord; it does not create a missing history row. Snapshot persistence and Book/memo deletion are therefore two transactions, not one atomic delete. The retained cover request also occurs after the snapshot transaction.
- `BookDao.deleteNotShelfBook()` is a transaction for memo and Book row deletion. Its MainViewModel caller first iterates non-shelf books and snapshots each history record individually, then invokes the DAO deletion; the batch of snapshots is not one transaction with the final deletion.
- `BookSourceChange.replaceBookAfterSourceChange` snapshots the old book first, then wraps Book insert/replace plus chapter insertion in one `appDb.runInTransaction`; the DAO replace handles memo transfer. Active-reader clearing happens after that transaction. This is the strongest observed shared source-change helper and is used by audio, manga, reader, book-info, bookshelf source migration and URL-add paths.
- Exact additional replacement call paths remain heterogeneous. MainViewModel's TOC update wraps current-book validation, Book replace/update, old-URL chapter deletion and new chapter insertion in one outer transaction; cache-folder move and reader notification happen after commit. By contrast ReadBookViewModel, ReadBook, ReadMangaViewModel/ReadManga, AudioPlayViewModel, BookInfoViewModel and local TOC paths contain direct replace/update plus chapter delete/insert sequences outside one caller-wide transaction. A BookDao.replace transaction alone does not make those later TOC operations atomic. GitHub search also surfaced AudioCacheService, AutoTaskProtocol and BookController TOC refresh callers; their complete method-level bodies remain to be reconciled.
- TocViewModel local rule refresh and ExportBookService local-modified refresh both perform `delByBook` followed by chapter insert without an enclosing caller transaction in the inspected methods. MainViewModel and AutoTaskProtocol are examples of explicitly transaction-wrapped TOC replacement; the caller family must be preserved rather than generalized to one behavior.
- Cache-folder rename via `BookHelp.updateCacheFolder(oldBook, newBook)` is a filesystem move and is outside the Room transaction in the inspected reader/main/book-info callers. Failure or process death after DB commit can therefore leave a mismatch between the persisted Book URL/folder identity and the derived file-cache location; no cross-store journal/recovery proof is present.
- `BookHelp.delContent(book, chapter)` invalidates the chapter's content-save fence before deleting the normal and reversed files. Reader refresh paths also invalidate in-memory CacheBook chapter ranges and resource chapters. These per-chapter invalidations are distinct from whole-book cache-folder deletion and from BookChapter DAO deletion.

### Bookmark and ReadRecord identity, rename and deletion

- `Bookmark` primary key is `time`; the entity stores bookName/bookAuthor and chapter fields but no source URL or Book URL. `BookmarkDao.renameBook` updates every row matching old bookName + bookAuthor. BookInfoEditViewModel invokes it only when metadata synchronization is enabled and the name/author changed, inside an outer DB transaction that also updates Book and highlight metadata. This is not source-scoped; same-name/same-author bookmarks from multiple sources are all in the match set. Bookmark deletion is by supplied Bookmark row(s); no Book foreign-key cascade is declared in the inspected entity.
- `ReadRecord` physical primary key is `(deviceId, bookName, author)`. It additionally stores displayBookName/displayAuthor and metadataEditedAt. `ReadRecordDao.renameBook` is `@Transaction` and updates display metadata for every row matching the old display name/author; it does not rewrite physical keys. The BookInfoEditViewModel caller groups Book update, highlight metadata, Bookmark rename and ReadRecord display rename in one DB transaction when synchronization is enabled. It then performs a second ReadRecord rename in a NonCancellable queued-writer completion path; this is explicitly intended to finish metadata after an active interval may have been queued, and must not be simplified into an unrelated duplicate write.
- `ReadRecordDao.deleteByBook(bookName, author)` deletes by display identity, not one device's physical key. The ReadRecord history UI calls it for the selected displayed book and then prunes cover files. Thus the deletion scope can cover all device rows represented by that display identity; it is not a source-ID deletion.
- ReadRecord snapshot creation/update is transactional per record, and `ReadRecordDao.insert` groups and merges metadata by the physical identity dimensions before updating display metadata. Backup/restore must retain both physical identity and display identity; mapping only a displayed book name/author is lossy.
- User-owned bookmarks and ReadRecord history are not cascaded by the Book deletion operation. Deleting a bookshelf Book preserves history through the snapshot path and leaves bookmark rows untouched; this is a distinct policy from chapter-row cascade.

### Backup/restore operation details

- Backup reads Books + BookMemos together in one `appDb.runInTransaction(Callable)`, then serializes them; Bookmark, highlight, groups, BookSource, ReadRecord and other domains are read in later independent calls. It is not a cross-domain point-in-time snapshot.
- Restore is phased, not wrapped in one whole-restore transaction. For Books, LAN transfer calls `upsertPreservingVariable`; normal restore updates an existing URL (falling back to insert on unique conflict) and collects missing rows for DAO insert. BookMemo restore is restricted to URLs in `restoredBookUrls`. Bookmark restore uses BookmarkDao.insert (REPLACE conflict strategy) as a separate phase.
- ReadRecord restore normalizes legacy blank device IDs, remaps cover paths, then performs a per-record transaction for lookup + merge + insert. This protects an individual row merge but does not make the restore as a whole atomic. Cookie restoration and runtime-source Cache restore occur in later phases; cache insertion is followed by clearing source variables.
- No fault injection, rollback, process-death/restart, multiprocess, or Android runtime test was run in this audit. The source evidence describes declared transaction boundaries only.

### Updated closure and remaining blockers

- **Closed for the inspected exact paths:** BookDao replacement/delete method semantics; BookChapter cascade relationship; shared source-change helper; MainViewModel atomic TOC refresh path; representative non-atomic TOC refresh paths; BookInfo metadata rename; Bookmark and ReadRecord identities/rename/delete semantics; Book/BookMemo backup snapshot and per-record ReadRecord restore behavior.
- **Still open:** full production caller closure for aliases/method references/reflection/generated accessors; exact bodies for every search-discovered TOC caller (including AudioCacheService, AutoTaskProtocol and BookController); all chapter-content/cache helper callers and failure handling; source/Book URL collision edge cases; Book cache-folder move crash recovery; whole backup/restore crash consistency and idempotent replay; typed HostPort ownership contracts.
- The previous host source cleanup finding remains: source removal can clear a whole effective-domain CookieStore bucket shared by sibling sources, and physical cache deletion errors can be suppressed. These are separate blockers and are not closed by this Book/TOC audit.
- No product source/test/Gradle/DB/schema/UI/data change; no test/build/CI/device/network/live-source execution. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- **Next:** reconcile exact remaining TOC caller bodies and the direct BookHelp/cache cleanup callers against the qualified matrix; retain dynamic/reflection and recovery gaps explicitly. Do not select a provider or start Stage-1.


## Remaining TOC and chapter-cache caller follow-up — exact pinned bodies (2026-11-29)

This follow-up closes the three TOC callers previously surfaced only by search and expands the direct chapter-cache lifecycle map. It remains a read-only static audit at the fixed upstream pin.

### Additional exact pinned blobs

| Pinned source file | Git blob SHA |
|---|---|
| `app/src/main/java/io/legado/app/service/AudioCacheService.kt` | `0aad76b80657f2518cde6b4ab4c2caa53fb86054` |
| `app/src/main/java/io/legado/app/model/AutoTaskProtocol.kt` | `a577244d0e88eed65ee2265a6787ccc71e3c8e65` |
| `app/src/main/java/io/legado/app/api/controller/BookController.kt` | `7e4755c255b4aaca0f540ec3591f092280dc4392` |
| `app/src/main/java/io/legado/app/model/CacheBook.kt` | `f1c24dc905664b592a04daccc4e09ae6e8578409` |
| `app/src/main/java/io/legado/app/App.kt` | `71b83735b9a41fe0a459fee3a2175fa7518215b8` |
| `app/src/main/java/io/legado/app/ui/main/MainActivity.kt` | `d708dd549c94f879ffee4fed71db23126da370b1` |
| `app/src/main/java/io/legado/app/ui/book/manga/ReadMangaViewModel.kt` | `4bc94bae4d241218f778eeaccee4b87d62be439e` |
| `app/src/main/java/io/legado/app/ui/book/read/ContentEditDialog.kt` | `6b15cd0ced819ef6ee250ed0aa11533f57bd10b0` |

### TOC refresh caller closure additions

- `AudioCacheService.ensureChapterList`: returns immediately when chapters already exist; otherwise optionally fetches Book info and updates Book while preserving ReadConfig, then performs `delByBook` + chapter insert outside a caller-wide transaction. Cancellation is rethrown; other errors are logged and converted to false. A failure after deletion but before successful insert can leave the persisted TOC empty/partial; no transaction is shown around the pair.
- `AutoTaskProtocol`: obtains local/remote chapters first, checks coroutine cancellation, then wraps `delByBook`, chapter insert and `book.update()` in one `appDb.runInTransaction`. This path has a stronger DB atomic boundary than the direct refresh callers.
- `BookController.refreshToc`: both local and remote branches call `delByBook`, insert the new TOC and update Book without a caller-wide transaction. Exceptions are caught and returned as API error text; this does not roll back a previously committed delete.
- These exact methods confirm that TOC replacement atomicity is caller-specific. The existence of transaction-wrapped MainViewModel/AutoTaskProtocol paths cannot be generalized to AudioCacheService, BookController, TocViewModel, ExportBookService, or all reader paths.

### Chapter-body and in-memory cache ownership

- `BookHelp.clearCache(book)` deletes the whole per-book directory under `book_cache`; global `clearCache()` deletes the whole cache root. Explicit product callers include book-info cache clear, bookshelf batch clear, reader full-content refresh, configuration-wide cache clear and local-book deletion. These are filesystem operations, not Room transactions.
- `BookHelp.clearInvalidCache()` obtains a transactional Book/BookCacheInfo cleanup snapshot, derives retained book-folder and EPUB-origin names from current Book rows, and removes unreferenced book-cache and EPUB folders; it also clears selected temporary/shared files and applies image-retention cleanup. It is invoked during App initialization and asynchronously from MainActivity.onDestroy. This is a later reconciliation sweep, not an atomic side effect of BookDao.delete.
- `CacheBook.invalidateChapters(bookUrl, indexes)` is synchronized but only looks up an existing in-memory `cacheBookMap[bookUrl]` and invalidates its active download-range state. It is not a durable disk-cache delete and has no effect when no model is present in that map.
- `BookHelp.delContent(book, chapter)` uses the process-local content-save fence for key `(bookUrl, chapter.index)`, then deletes the selected chapter body file and its `.reversed` companion. Reader refresh paths may additionally call CacheBook.invalidateChapters and clear Reader resource chapters. The disk file, in-flight save fence, CacheBook download state and Reader resource state are separate layers.
- Exact caller search found BookHelp.delContent in ReadBookViewModel, ReadMangaViewModel, ContentEditDialog and reader purchase/refresh paths. The inspected ReadBookViewModel refresh path pairs disk deletion with CacheBook range invalidation; the manga refresh path deletes the disk body then reopens the chapter; ContentEditDialog reset deletes the disk body and fetches content without an explicit CacheBook.invalidateChapters call in that method. Do not treat these paths as identical.
- `BookHelp.updateCacheFolder` remains a filesystem move after DB writes in the inspected Book metadata/URL migration paths. No durable move journal, retry marker or crash-recovery proof is present.

### Updated result

- **Closed for inspected direct methods:** AudioCacheService, AutoTaskProtocol and BookController TOC refresh transaction/error boundaries; App/MainActivity invalid-cache sweep entrypoints; CacheBook active in-memory invalidation; BookHelp per-book/global folder clear and per-chapter save-fence deletion behavior; representative UI callers.
- **Still open:** all BookHelp/CacheBook/ACache callers in the 885-row matrix are not yet reconciled method-by-method; all aliases/method references/reflection/generated accessors remain open; filesystem failure semantics and crash/restart recovery for cache moves/deletes are untested; exact consistency between chapter-body files, resource files, active downloads and Reader caches is not proven for every caller.
- No source/test/Gradle/DB/schema/UI/data changes and no test/build/CI/device/runtime/network/live-source execution. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Stage-0 remains IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED.
- **Next:** reconcile the remaining helper caller families and map every direct deletion/clear path to owner, key, invalidation layer and failure behavior; keep runtime/recovery proofs as blockers. Do not select a provider or start Stage-1.


## Generic CacheManager / ACache / source-variable caller-family reconciliation (2026-11-29)

This section records exact pinned helper implementations and representative production callers. The receiver-qualified 885-row inventory is still not fully reconciled method-by-method; this is a concrete caller-family slice, not an exhaustive proof over reflection, aliases or generated call sites.

### Exact pinned blobs inspected

| Pinned source file | Git blob SHA |
|---|---|
| `app/src/main/java/io/legado/app/help/CacheManager.kt` | `9575697d8ed60c0864aa3fd52d548ba059054205` |
| `app/src/main/java/io/legado/app/utils/ACache.kt` | `0c5f9d052d00cca1932e6eb058be25bc09969f2c` |
| `app/src/main/java/io/legado/app/data/dao/CacheDao.kt` | `2d6ababf7c317367c9d0fc71034e060ef6bc2ce3` |
| `app/src/main/java/io/legado/app/data/entities/BaseSource.kt` | `9f5174d7ad6cb74a7e6b2d1f9260d90e3e8e6baa` |
| `app/src/main/java/io/legado/app/help/source/SourceHelp.kt` | `09145629dfb8d92772cf5fa339fda5ed33fb555d` |
| `app/src/main/java/io/legado/app/help/source/BaseSourceExtensions.kt` | `4b70e9848dde0c3adad44f8cc5147a2abe128cb1` |
| `app/src/main/java/io/legado/app/model/SharedJsScope.kt` | `dab7770d746c851c06ad05c08a35a2866a6100b3` |
| `app/src/main/java/io/legado/app/help/source/BookSourceExtensions.kt` | `e81118c3dc32b6c708d5c762f44739a0346f53e5` |
| `app/src/main/java/io/legado/app/help/source/RssSourceExtensions.kt` | `79d1a96b91f073125250b6cd8be3cccf8f3e07aa` |
| `app/src/main/java/io/legado/app/utils/InfoMap.kt` | `8c7b3515ada5e39e51aa83b61b81c6b81ecfb0a0` |
| `app/src/main/java/io/legado/app/help/DirectLinkUpload.kt` | `43f488b224f56dfb77d8796e8258997caf90062d` |
| `app/src/main/java/io/legado/app/model/BookCover.kt` | `cda1c7ba87aa350a2742502abfdd5b93c3ef5434` |
| `app/src/main/java/io/legado/app/help/http/HttpHelper.kt` | `2b69aae0123972a5b62e89e6d0b5ea99313d67b4` |
| `app/src/main/java/io/legado/app/help/http/BackstageWebView.kt` | `285f229ff2f9f00e7588b221a8543a2879bafe86` |
| `app/src/main/java/io/legado/app/help/http/CookieStore.kt` | `09720d79f7009db052c080b54fc5fa2805257b64` |

### CacheManager is a shared multi-owner service, not a Runtime-only cache

- `CacheManager.put(key, value, saveTime)`: non-ByteArray values are converted with `toString()` and upserted into Room CacheDao; no-expiry entries (`saveTime == 0`) are also put in the process memory LRU, while timed entries evict the memory copy. ByteArray values instead go directly to default ACache. `putFile/getFile/getByteArray` also use ACache.
- `CacheManager.get` checks memory first, then Room, and returns null for an expired Room row; the inspected get path does not itself delete that expired row. `get(key, onlyDisk=true)` bypasses memory. Typed getters check memory for their exact boxed type before parsing the Room string.
- `CacheManager.delete(key)` sequentially deletes the Room row, memory LRU entry and default ACache file. This is one synchronized helper method but not a cross-store transaction; ACache remove's Boolean result is ignored. A failure between stores or a failed physical file deletion can leave stale state in one layer.
- The memory LRU is process-wide and bounded by 50 MiB. `AppCacheManager` is a separate object with query-TTF memory cache and `clearSourceVariables()`; it removes all memory keys with prefixes `v_`, `userInfo_`, `loginHeader_`, `sourceVariable_`, `infoMap_`, not only a supplied source.
- The same CacheManager is used by source runtime login headers/userInfo/variables and JS `cache` binding, but also by CheckSource settings, BookCover rules, VideoPlay position, AutoTask legacy rules, webReadConfig, BackstageWebView's `webview_result`, HttpHelper domain cookieJar scratch values, CookieStore and WebView/JS bridges. It cannot be modeled as one source-owned cache namespace.

### ACache file semantics and actual caller namespaces

- Default `ACache.get()` stores under `appCtx.cacheDir/ACache`; `cacheDir=false` stores under `appCtx.filesDir/ACache`; named caches create independent subdirectories under the selected root. Instances are memoized per absolute path + process ID.
- ACache derives each physical filename from `key.hashCode().toString()`; distinct String keys with equal Java hash codes therefore address the same file. This is an implementation-level collision possibility; no collision occurrence was runtime-tested here.
- Default capacity is 50 MB with effectively unlimited count. Files are touched on access and eviction uses oldest last-access time. Save-time metadata is embedded in file content; expired reads remove the file lazily. `remove` returns a Boolean, but several callers ignore it; `clear` and internal eviction catch exceptions, and per-file delete results during clear are not checked.
- Confirmed named namespaces:
  - `explore`: BookSource explore-kind result, key MD5(`bookSourceUrl + exploreUrl`); helper removes both ACache entry and in-memory `exploreKindsMap`. `InfoMap` is a separate CacheManager/Room key `infoMap_<sourceUrl>` and a static in-memory ExploreAdapter map.
  - `rssSortUrl`: RSS JS sort URL result, key MD5(`sourceUrl + sortUrl`); explicit remove helper exists and RSS source edit calls it when sortUrl changes.
  - `shareJs`: downloaded external JS library bodies, key MD5(library URL); SharedJsScope.remove deletes the corresponding file, removes the compiled scope LRU entry and shared global state.
  - `filesDir/ACache`: DirectLinkUpload rule config is persisted here without TTL.
  - Default ACache also holds ByteArray/file values and UI transient URI keys (e.g. image save/export path) unrelated to source ownership.

### Source-scoped persistence cleanup and wildcard risk

- BaseSource source-owned keys are `loginHeader_<getKey>`, `userInfo_<getKey>`, `sourceVariable_<getKey>`, `v_<getKey>_<userKey>`; InfoMap uses `infoMap_<sourceUrl>`. The source JS binding exposes the generic CacheManager object, so script calls can use the shared keyspace as well as the BaseSource convenience methods.
- CacheDao.deleteSourceVariables(key) deletes exact equality keys for userInfo/loginHeader/sourceVariable/infoMap, but the `v_` branch is SQL `LIKE 'v_' || :key || '_%'` with no ESCAPE clause. In SQLite LIKE, underscore and percent are wildcards. The fixed literal prefix and separator underscores are also unescaped. Therefore this predicate is not a strict exact source-key namespace boundary; source URLs/keys containing wildcard characters can match additional variable rows. This is a source-level semantic risk, not a runtime-confirmed deletion incident.
- SourceHelp.deleteBookSourceKeys wraps source DAO deletion + CacheDao.deleteSourceVariables in a Room transaction, then removes SourceConfig and calls AppCacheManager.clearSourceVariables() after commit. The SQL deletion is source-key-filtered (subject to the LIKE issue), while the memory clear is deliberately broad and invalidates all in-memory source-variable/infoMap keys. RSS bulk deletion similarly wraps RSS source/article/cache-row deletion, then globally clears source-variable memory; single RSS deletion calls the internal deletes and then clears memory.
- SourceHelp.deleteBookSourceInternal calls clearSharedGlobalStateBySourceKey (class + MD5 source key), deletes the source row and CacheDao source-variable rows. The inspected helper itself does not call SharedJsScope.remove(jsLib), BookSource.clearExploreKindsCache(), RSS removeSortCache(), or clear the named ACache folders. Other edit/upsert paths explicitly remove explore/JS-library/RSS-sort entries when those respective configuration fields change; that is not proof that every ordinary source-deletion path reclaims all named file-cache entries.
- `SharedJsScope.remove(jsLib)` removes each external URL's MD5-named file from shareJs, removes the in-memory scope entry and shared globals. ACache remove failure is not surfaced by this caller. `BookSource.clearExploreKindsCache` removes both named disk entry and in-memory exploreKindsMap entry. RSS sort removal removes its named disk entry. These invalidation operations are distinct from generic source-variable row deletion.
- SourceHelp deletion and Restore call AppCacheManager.clearSourceVariables; Restore's cache phase inserts runtime source cache rows with REPLACE and then globally clears the source-variable memory subset. Neither operation proves a single cross-store snapshot/transaction over Room Cache rows, memory LRU, ACache files, SharedJsScope and source configuration.

### Representative cross-owner callers found

| Caller / owner | Cache operations and identity | Boundary / caveat |
|---|---|---|
| BaseSource login | CacheManager keys by getKey; CookieStore receives cookie header | login header/userInfo/variable are separate Room rows; cookie domain bucket is separate |
| BaseSource JS `cache` binding | arbitrary caller key through shared CacheManager | not source-prefixed automatically; scripts can collide with app/shared keys |
| BookSourceExtensions | named explore cache + source URL/explore URL MD5; InfoMap persisted by source URL | explicit clear removes explore disk+memory; InfoMap map is separate |
| RssSourceExtensions | named RSS sort cache keyed by source URL + sortUrl MD5 | explicit clear on sortUrl edit; not CacheManager DAO row |
| SharedJsScope | named shareJs cache keyed by URL MD5 | disk file and weak compiled-scope/global-state layers separately removed |
| BackstageWebView/WebCacheManager | shared `webview_result` and generic JS cache bridge | process-wide memory + Room + ACache layers; lifecycle/test snapshots do not establish production cross-store atomicity |
| HttpHelper/CookieStore | domain-keyed cookieJar scratch and cookie memory keys | shared effective-domain namespace, not sourceId namespace |
| BookCover / CheckSource / VideoPlay / AutoTask / DirectLinkUpload | application settings/rules/playback state | demonstrates generic helper is shared app service, not Runtime-only |

### Updated closure and remaining gaps

- **Closed for inspected exact helper semantics:** CacheManager read/write/delete layer order and TTL behavior; ACache roots, key-to-file mapping, expiry/eviction and delete return handling; CacheDao source-variable deletion SQL; SourceHelp source deletion transaction and global memory invalidation; named explore/RSS-sort/shareJs caches and representative caller invalidation; InfoMap and several unrelated app-level CacheManager owners.
- **Still open:** all 285 helper receiver-qualified caller rows are not reconciled individually; full WebCacheManager/JS-extension method/overload caller matrix; all ACache namespace creators and cleanup owners; full source-key wildcard collision impact against real stored keys; hash-collision/runtime file-failure/restart/fault-injection tests; source deletion cleanup completeness for named caches; CacheManager cross-store crash consistency; aliases/reflection/generated call sites.
- No runtime/build/test/CI/device/network/live-source execution and no source/test/Gradle/DB/schema/UI/data change. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- **Next:** continue exact caller closure for CacheManager/WebCacheManager JS bridge, remaining ACache namespaces, CookieManager/CookieStore and InfoMap owner transitions; then reconcile the resulting gaps against the HostPort contract. Do not select a provider or start Stage-1.


## CookieManager / CookieStore and InfoMap owner-transition follow-up (2026-11-29)

### Additional exact pinned blobs

| Pinned source file | Git blob SHA |
|---|---|
| `app/src/main/java/io/legado/app/help/http/CookieManager.kt` | `5d90e52d008f7b71540a402d3e6dec4d6e501dba` |
| `app/src/main/java/io/legado/app/help/http/CookieStore.kt` | `09720d79f7009db052c080b54fc5fa2805257b64` |
| `app/src/main/java/io/legado/app/data/dao/CookieDao.kt` | `f08cb75969e964ab4f2494f6ec720f9164bc8b89` |
| `app/src/main/java/io/legado/app/utils/InfoMap.kt` | `8c7b3515ada5e39e51aa83b61b81c6b81ecfb0a0` |
| `app/src/main/java/io/legado/app/ui/main/explore/ExploreAdapter.kt` | `c0337fe4c6afe744839582e84e1d788fe1d84534` |
| `app/src/main/java/io/legado/app/ui/main/explore/ExploreViewModel.kt` | `f5df0209389ac6d0fafcf57b029a33d15c0c5c50` |
| `app/src/main/java/io/legado/app/ui/main/explore/ExploreFragment.kt` | `598aefa18a38c3ada964b012b9ddec4b7f58c02c` |

### Cookie persistence and session layers

- `CookieManager.saveResponse` parses OkHttp or Jsoup response headers, groups cookies by `NetworkUtils.getSubDomain(url)`, places non-persistent/session cookies in process memory under `<domain>_session_cookie`, and sends persistent cookies through CookieStore into Room + `<domain>_cookie` memory.
- `CookieStore.setCookie` persists a row keyed by effective subdomain/domain bucket, not source ID, and mirrors it to CacheManager memory. CookieStore.getCookie merges persistent and session cookies. Multiple source descriptors resolving to the same effective domain therefore share these buckets; source-scoped deletion cannot be assumed from the storage key.
- Session cookies are memory-only and intentionally disappear on process restart. Persistent cookies are in Room and memory. CookieStore.removeCookie(url) deletes the entire effective-domain Room row, removes both persistent and session memory keys, and calls Android WebView CookieManager.removeCookie(url); it is not a source-specific single-cookie removal.
- CookieManager.removeCookie(url, key) removes a named key from the session map and persistent cookie map, but only persists the persistent rewrite when the resulting map is non-null. CookieManager.loadRequest merges request Cookie with the domain bucket; if request construction fails it calls CookieStore.removeCookie(url), clearing the entire domain bucket.
- CookieManager.applyToWebView(url) and CookieStore.setWebCookie(url, cookie) call WebView CookieManager.removeSessionCookies(null) before setting cookies for the target base URL. That API call is global to WebView session cookies, not visibly scoped to one source descriptor/domain in these methods.
- CookieStore.getCookie truncates an oversized merged header (>4096 chars) by randomly removing cookie names via CookieManager.removeCookie; the resulting deletion can touch both session and persistent layers. This is a behavioral detail, not an exact deterministic eviction policy.
- CookieStore.clear() delegates to CookieDao.deleteOkHttp(), whose predicate only deletes rows where url LIKE '%|%'. It does not clear all normal effective-domain CookieStore rows. This must not be confused with deleting every persisted source cookie.
- HttpHelper's `<domain>_cookieJar` is another process-memory scratch key; it is distinct from CookieStore's `<domain>_cookie` and `<domain>_session_cookie`.

### InfoMap / ExploreAdapter ownership and deletion ordering

- ExploreAdapter owns a static process-memory `LruCache<String, InfoMap>(99)` keyed by sourceUrl. InfoMap loads from generic CacheManager key `infoMap_<sourceUrl>`, stores mutable values in its own map, and only persists via `saveNow()` after its save/needSave flags are set.
- ExploreAdapter.onPause clears sourceKinds, cancels its previous save job, then launches saveNow for every cached InfoMap whose needSave flag is true. It does not filter that snapshot against currently existing BookSource rows.
- ExploreViewModel.deleteSource calls SourceHelp.deleteBookSource. SourceHelp removes the Room `infoMap_<sourceUrl>` row through CacheDao.deleteSourceVariables and clears AppCacheManager's generic memory LRU prefixes, but it does not remove the matching entry from ExploreAdapter.exploreInfoMapList.
- GitHub exact search for production `exploreInfoMapList.remove` returned no production caller; the only returned explicit removal was in ExploreRefreshUiTest cleanup. This is search evidence, not a proof that no reflective/indirect removal exists.
- Consequently, if a deleted source still has a cached InfoMap with needSave=true, a later ExploreAdapter.onPause may persist that in-memory map again after SourceHelp removed the Room row. This is a conditional source-level lifecycle race to test, not a runtime-observed incident. No source deletion callback or invalidation of this LruCache was found in the inspected ExploreFragment/ViewModel path.
- SourceHelp deletion's global AppCacheManager clear does not clear ExploreAdapter's separate LruCache; the two memory owners must remain distinct in any HostPort mapping.

### Revised owner / invalidation distinctions

- Cookie rows, session cookies, WebView cookies, HttpHelper scratch cookieJar, generic CacheManager values, InfoMap persistent rows, InfoMap static LRU, explore-kind ACache files and exploreKindsMap are distinct stores with different key scopes and invalidation calls.
- Existing earlier conclusion remains: effective-domain CookieStore deletion may affect sibling source descriptors sharing a domain. The additional WebView session-cookie clear calls widen the global side-effect surface; exact Android WebView behavior and process/restart interactions require runtime tests.
- **Still open:** CookieManager/CookieStore callers outside the inspected response/request helpers; source-level CookieJar enabled/disabled option paths; WebView cookie lifecycle and API behavior on supported Android versions; exact ACache/InfoMap invalidation on all source deletion/import/replace flows; conditional InfoMap resurrection race; multiprocess/restart/fault-injection proof. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED.


## CookieJar option / transport caller closure and WebCacheManager bridge inventory (2026-11-29)

### Additional exact pinned source blobs

| Pinned source file | Git blob SHA |
|---|---|
| `app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt` | `d898c88dfd844d73f06d9396d0b46f39939f7e6c` |
| `app/src/main/java/io/legado/app/help/http/HttpHelper.kt` | `2b69aae0123972a5b62e89e6d0b5ea99313d67b4` |
| `app/src/main/java/io/legado/app/help/http/CookieManager.kt` | `5d90e52d008f7b71540a402d3e6dec4d6e501dba` |
| `app/src/main/java/io/legado/app/help/http/CookieStore.kt` | `09720d79f7009db052c080b54fc5fa2805257b64` |
| `app/src/main/java/io/legado/app/help/CacheManager.kt` | `9575697d8ed60c0864aa3fd52d548ba059054205` |
| `app/src/main/java/io/legado/app/help/JsExtensions.kt` | `f6808edd2a0d312e8bd13649935dea444cb82581` |
| `app/src/main/java/io/legado/app/help/http/BackstageWebView.kt` | `285f229ff2f9f00e7588b221a8543a2879bafe86` |
| `app/src/main/java/io/legado/app/lib/cronet/CronetInterceptor.kt` | `1c2da0527f2467fe0e27c8cf017b6509aa0175b7` |
| `app/src/main/java/io/legado/app/lib/cronet/AbsCallBack.kt` | `9942befde1fe17bd01e8684c1b780fa716fedd14` |
| `app/src/main/java/io/legado/app/lib/cronet/CronetHelper.kt` | `3a1f0e80b9f95674ec21ac58a4ef36e3c3c050d6` |
| `app/src/main/java/io/legado/app/help/http/ObsoleteUrlFactory.kt` | `51a992f66f823ae0d1a3eb76b7dfe543bd0f5fe7` |
| `app/src/main/java/io/legado/app/help/webView/WebViewRequestConfig.kt` | `8a1f0895f1a3f95f536d40d56e16566e4a02de7b` |
| `app/src/main/java/io/legado/app/data/entities/BaseSource.kt` | `9f5174d7ad6cb74a7e6b2d1f9260d90e3e8e6baa` |
| `app/src/main/java/io/legado/app/data/entities/BookSource.kt` | `7f63496ebf25c820b7d0c715d2fbce8e7bd29b9c` |
| `app/src/main/java/io/legado/app/data/entities/RssSource.kt` | `a166a890cb67188f3411060cf6574f062ceee152` |
| `app/src/main/java/io/legado/app/data/entities/HttpTTS.kt` | `288b19c93053130ff4286097e4acbe28f866ba65` |
| `app/src/main/java/io/legado/app/data/entities/AutoTaskRule.kt` | `ec7f13a3b5d1c07419de11cd106f1364e8807122` |
| `app/src/main/java/io/legado/app/model/AutoTask.kt` | `2001bf9589cf0611ec744d8848369685208798c0` |
| `app/src/main/java/io/legado/app/ui/main/explore/ExploreAdapter.kt` | `c0337fe4c6afe744839582e84e1d788fe1d84534` |
| `app/src/main/java/io/legado/app/ui/main/explore/ExploreViewModel.kt` | `f5df0209389ac6d0fafcf57b029a33d15c0c5c50` |
| `app/src/main/java/io/legado/app/ui/main/explore/ExploreFragment.kt` | `598aefa18a38c3ada964b012b9ddec4b7f58c02c` |
| `app/src/main/java/io/legado/app/ui/login/WebViewLoginFragment.kt` | `fd9674c11e76d96bdcd476a2eba26ceac48c26da` |
| `app/src/main/java/io/legado/app/ui/rss/source/edit/RssSourceEditViewModel.kt` | `5e4598fc7a12430e87c8bd1770673a17cd818cfa` |
| `app/src/main/java/io/legado/app/ui/book/source/edit/BookSourceEditViewModel.kt` | `f6b6bff60998be80b6edb985d600ee4607179305` |
| `app/src/main/java/io/legado/app/web/mcp/McpToolServer.kt` | `19d491675c2836c93f5e9ff76ef212eb292300d6` |
| `app/src/main/java/io/legado/app/ui/browser/WebViewActivity.kt` | `fec705d67831e07f6e25a94d94ede9b000ca088f` |
| `app/src/main/java/io/legado/app/ui/video/VideoPlayerActivity.kt` | `55cb088e9aae21ecfd3f5a3a94c33857d32b3b95` |
| `app/src/main/java/io/legado/app/ui/rss/read/ReadRssActivity.kt` | `f87efffeef8462e66a46874916f1f8fcc6f00999` |
| `app/src/main/java/io/legado/app/ui/book/info/BookInfoActivity.kt` | `85be4a69b42f26b0d3710730c668dfeb22223c50` |
| `app/src/main/java/io/legado/app/ui/widget/dialog/BottomWebViewDialog.kt` | `5d354092597502bafe26424b3c39cdca667d33f6` |

### Source-level CookieJar option and transport matrix

- `BaseSource.enabledCookieJar` is nullable. Pinned `BookSource` and `RssSource` declare default `true`; `HttpTTS` declares default `false`; `AutoTaskRule.enabledCookieJar` is a non-null Boolean defaulting true and `AutoTask` copies it into its generated BookSource. The actual AnalyzeUrl gate is strict `source?.enabledCookieJar == true`; null is therefore disabled.
- `AnalyzeUrl.setCookie()` merges the effective-domain CookieStore value with any URL-option Cookie header, then adds the internal `CookieJar: 1` marker only when enabled. String-response and Response request entrypoints call setCookie; the same header preparation is used for Glide/media URL construction.
- The marker is a transport control header, not an outbound HTTP header: HttpHelper, CronetInterceptor/AbsCallBack and ObsoleteUrlFactory remove it before sending and use it to decide whether to load/save cookies. HttpHelper's network interceptor calls CookieManager.loadRequest before proceed and CookieManager.saveResponse after a successful response. ObsoleteUrlFactory mirrors this. CronetInterceptor loads request cookies; AbsCallBack saves response cookies both on redirect and response-start, and reloads cookies for redirect requests.
- `JsExtensions.get/head/post` adds the marker when its BaseSource has enabledCookieJar=true. `WebViewRequestConfig` explicitly strips the marker (along with proxy and the UA pseudo-header) before building WebView additional headers. BackstageWebView separately copies Android WebView cookies back into CookieStore on page-finished.
- HttpHelper also declares a standard OkHttp CookieJar whose saveFromResponse writes a domain `_cookieJar` memory scratch key, but the pinned client builder's `.cookieJar(cookieJar = cookieJar)` call is commented out. AnalyzeUrl's read of that scratch key is itself commented out, and its private saveCookie() method has no call sites in the pinned file. Treat this as a retained/legacy path, not proof of the active CookieJar persistence route. The active marker/interceptor route persists through CookieManager.saveResponse.
- CookieManager.saveResponse(Connection.Response) exists as an overload, but exact pinned receiver-qualified search found no production caller; the active call sites found are HttpHelper, ObsoleteUrlFactory and AbsCallBack. This overload remains an exposed/uncalled candidate until reflection/indirect paths are excluded.
- Exact search caller set for CookieStore.removeCookie includes CookieManager's loadRequest failure path, BaseSource.removeLoginHeader, BookSourceEditViewModel.clearCookie, RssSourceEditViewModel.clearCookie and the MCP clear-cookies tool. CookieStore.setCookie direct callers include CookieManager internals, BackstageWebView, WebViewLoginFragment, WebViewActivity and ReadRssActivity. These operations remain domain-keyed and can affect sibling sources sharing an effective domain.
- CookieStore.setWebCookie and applyToWebView both invoke WebView CookieManager.removeSessionCookies(null) before writing target-URL cookies. This is a global WebView session-cookie clearing call in the inspected source; actual platform behavior and version-specific callback timing still require Android runtime tests.

### WebCacheManager / WebView JavaScript bridge closure

- Pinned `WebCacheManager` exposes nine Kotlin methods with `@JavascriptInterface`: `put(key,value,saveTime=0)`, `putMemory(key,value)`, `getFromMemory(key)`, `deleteMemory(key)`, `get(key)`, `get(key,onlyDisk)`, `putFile(key,value,saveTime=0)`, `getFile(key)`, and `delete(key)`. `@JvmOverloads` on put/putFile adds Java-visible reduced-arity overloads; the overloaded get is explicit. The interface is a shared app cache bridge, not a Runtime-private store.
- These methods share the file-level process memory LRU with CacheManager and AppCacheManager; persistent put/get/delete also reach Room CacheDao, while putFile/getFile reach default ACache. WebCacheManager therefore exposes the same mixed ownership, keyspace and cross-store failure boundaries already described above.
- Exact production WebCacheManager injection hosts found: BackstageWebView (rule HTML path), WebViewActivity (local HTML), VideoPlayerActivity, ReadRssActivity, BookInfoActivity and BottomWebViewDialog. Search also found CacheManagerTtlContractTest, but no tests were executed in this audit. BackstageWebView uses the bridge for `webview_result` and source-script HTML rendering; the other hosts attach it to their respective WebViews.
- Search for `WebCacheManager` in the pinned repository returned the declaration, these six production hosts and the contract test; this is a bounded search result, not proof against reflection/generated access.

### Revised findings and remaining gaps

- The CookieJar option-to-transport marker path is now source-mapped across AnalyzeUrl, JsExtensions, HttpHelper, Cronet, ObsoleteUrlFactory and WebView header filtering. The previous “source-level CookieJar option paths open” item is closed for these inspected direct paths.
- The old HttpHelper CookieJar object / `_cookieJar` scratch-key path is not wired through the inspected OkHttp builder and AnalyzeUrl consumer; do not treat it as the active cookie persistence path. This is a source-level dead/legacy-path observation, not a runtime proof that no alternate construction installs it.
- **Still open:** exact full receiver-qualified caller reconciliation for all 285 helper rows; all remaining ACache namespace creation/cleanup paths; source deletion/import/replace invalidation completeness; CookieManager.saveResponse(Connection.Response) indirect/reflection reachability; WebView cookie lifecycle across supported Android versions; InfoMap resurrection race test; domain-sharing effects under real multi-source use; multiprocess/restart/fault-injection and cross-store failure proof.
- No tests/build/CI/device/runtime/network/live-source execution and no source/test/Gradle/DB/schema/UI/data change. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.


## ACache namespace census and source deletion/import/replace invalidation matrix (2026-11-29)

### Additional exact pinned source blobs

| Pinned source file | Git blob SHA |
|---|---|
| `app/src/main/java/io/legado/app/help/source/SourceHelp.kt` | `09145629dfb8d92772cf5fa339fda5ed33fb555d` |
| `app/src/main/java/io/legado/app/web/mcp/McpSourceStore.kt` | `e8f783931ec3516ee7abf8ed0520899d092c14d2` |
| `app/src/main/java/io/legado/app/model/jsSource/JsSourceUpsert.kt` | `cc4120734510dfcf2c5b45b5fbc5e0f8e4c26a9e` |
| `app/src/main/java/io/legado/app/ui/association/BookSourceImport.kt` | `fe2ba68fd934571d6ea2949b2da86306c9406203` |
| `app/src/main/java/io/legado/app/ui/association/ImportBookSourceViewModel.kt` | `65ef5602476f145e1f95a95eead1ac0551378549` |
| `app/src/main/java/io/legado/app/ui/association/ImportRssSourceViewModel.kt` | `bb8be4343f7d0d76d01ed746764d707f480f674f` |
| `app/src/main/java/io/legado/app/api/controller/RssSourceController.kt` | `51d5f5dada4c9f907ad86d9337acfe69bd7e70fe` |
| `app/src/main/java/io/legado/app/data/dao/BookSourceDao.kt` | `1c4fbe213aceb96393f1795abe46be6d09249154` |
| `app/src/main/java/io/legado/app/data/dao/RssSourceDao.kt` | `c39de5107f8a0e58720a1a9c02c651aa2da09501` |
| `app/src/main/java/io/legado/app/ui/book/source/edit/BookSourceEditViewModel.kt` | `f6b6bff60998be80b6edb985d600ee4607179305` |
| `app/src/main/java/io/legado/app/ui/rss/source/edit/RssSourceEditViewModel.kt` | `5e4598fc7a12430e87c8bd1770673a17cd818cfa` |
| `app/src/main/java/io/legado/app/help/source/BookSourceExtensions.kt` | `e81118c3dc32b6c708d5c762f44739a0346f53e5` |
| `app/src/main/java/io/legado/app/help/source/RssSourceExtensions.kt` | `79d1a96b91f073125250b6cd8be3cccf8f3e07aa` |
| `app/src/main/java/io/legado/app/model/SharedJsScope.kt` | `dab7770d746c851c06ad05c08a35a2866a6100b3` |
| `app/src/main/java/io/legado/app/help/DirectLinkUpload.kt` | `43f488b224f56dfb77d8796e8258997caf90062d` |
| `app/src/main/java/io/legado/app/help/storage/Restore.kt` | `bc41f8d8b01d07232c039c7fab1dc3593e66986b` |
| `app/src/main/java/io/legado/app/ui/book/cache/CacheActivity.kt` | `a85d5eae0d29878abd3e7a9de50e087658d1bdae` |
| `app/src/main/java/io/legado/app/ui/dict/rule/DictRuleActivity.kt` | `2950d6ce8599cd4d4a84ee374f021455f6380f2a` |
| `app/src/main/java/io/legado/app/ui/autoTask/AutoTaskActivity.kt` | `9531f6c474a81690158d9bb36ffff17382c75592` |

### ACache namespace census

- Confirmed separate cache roots: default `appCtx.cacheDir/ACache`; `cacheDir=false` -> `appCtx.filesDir/ACache`; explicit `File(appCtx.cacheDir, "shareJs")`; named default-root folders `explore` and `rssSortUrl`. The named folders are distinct from the generic CacheManager Room/memory keyspace.
- Runtime/source-related named owners:
  - `explore`: BookSource explore result, key MD5(`bookSourceUrl + exploreUrl`), plus process `exploreKindsMap`. Clear helper removes both named ACache file and map entry.
  - `rssSortUrl`: RSS sort-rule result, key MD5(`sourceUrl + sortUrl`). Clear helper removes only the named ACache entry.
  - `shareJs`: downloaded external jsLib content keyed by MD5(URL); SharedJsScope.remove also clears compiled scope LRU and shared global state.
- Other confirmed ACache consumers are app/UI-owned rather than source-runtime stores: `filesDir/ACache` DirectLinkUpload rule config and restore; import-URL history for book/RSS sources, dictionary rules, replace rules, text-TOC rules, auto tasks and TTS; transient image-save URI and export-book path keys; generic CacheManager ByteArray/file methods. These must not be silently folded into a Runtime-only cache owner.
- The pinned search for `ACache.get(` returned the above roots plus the listed app-level callers; this is a source search census, not proof against reflection/generated access or dynamically assembled cache names.

### Source deletion and replacement paths

- `SourceHelp.deleteBookSourceKeys` wraps BookSource DAO deletion and CacheDao.deleteSourceVariables in one Room transaction; after commit it removes SourceConfig entries and broadly clears AppCacheManager's source-variable memory prefixes. `deleteBookSourceInternal` clears shared JS global state and deletes source/cache DAO rows. It does not call CookieStore.removeCookie, BookSource.clearExploreKindsCache, SharedJsScope.remove(jsLib), or remove an InfoMap entry from ExploreAdapter's static LRU.
- `SourceHelp.deleteRssSourceInternal` clears shared JS global state, deletes RSS source/article/cache-variable rows; caller then broadly clears AppCacheManager memory. It does not call CookieStore.removeCookie or RssSource.removeSortCache / SharedJsScope.remove(jsLib).
- Therefore ordinary SourceHelp deletion can leave named explore/RSS-sort/shareJs files and effective-domain cookie buckets behind. Some are orphaned rather than immediately reused; cookie buckets can remain actively shared by another source on the same effective domain. InfoMap's independent static LRU and conditional onPause resurrection remain as recorded above.
- `BookSourceEditViewModel` invalidates old explore cache when exploreUrl changes and removes old jsLib when jsLib changes. If source URL changes it delegates old-source deletion to SourceHelp; if the key is unchanged it directly deletes the DAO row and SourceConfig entry before inserting the replacement. It does not explicitly remove the old CookieStore domain bucket or InfoMap static LRU.
- `JsSourceUpsert` similarly clears explore cache when source URL/exploreUrl changes and SharedJsScope when jsLib changes. A source-key change delegates old-key cleanup to SourceHelp; same-key replacement directly deletes the row/SourceConfig then inserts the new source.
- `McpSourceStore.upsert` clears explore cache when exploreUrl changes and SharedJsScope when jsLib changes, then DAO delete/insert; no source-variable/cache-row deletion or CookieStore cleanup is visible in that same-key upsert body.
- `RssSourceEditViewModel` removes RSS sort cache only when sortUrl changes, and removes SharedJsScope only when jsLib changes. On sourceUrl change it clears shared global state, updates RSS star/article origins, deletes old CacheDao source-variable rows and globally clears AppCacheManager memory. Because the sort-cache key includes sourceUrl, changing sourceUrl while sortUrl stays identical leaves the old named cache entry orphaned; CookieStore's effective-domain bucket is not explicitly removed.
- BookSource import selection calls `SourceHelp.insertBookSource`; that helper performs the DAO insert and sort adjustment but no explore/jsLib/CookieStore/InfoMap invalidation. BookSourceDao.insert uses REPLACE for the source row and a Room transaction for associated check-state insertion; that transaction does not include the other cache stores.
- RSS import selection calls `SourceHelp.insertRssSource`, which inserts via RssSourceDao without named sort/jsLib/CookieStore/InfoMap invalidation. RssSourceDao.insert uses REPLACE. The RSS API controller saveSource/saveSources writes directly to RssSourceDao and bypasses SourceHelp entirely; those direct replace writes likewise have no cache invalidation in the inspected methods.
- Manual replacement rules are applied to imported source JSON before selection; they do not themselves establish source-runtime cache cleanup. Import/replace success must not be treated as invalidation or cross-store atomicity.

### Revised closure and remaining gaps

- **Closed for exact inspected paths:** the named ACache namespace set (explore, rssSortUrl, shareJs) and known default/filesDir app-level ACache use; Book/RSS import and source-edit/upsert/delete entrypoints above; BookSourceDao/RssSourceDao conflict strategy and their boundary relative to cache stores.
- **Still open:** all 285 helper receiver-qualified caller rows remain unreconciled; search-complete inventory of every dynamic ACache key/name and all import/export cleanup paths; all remaining source catalog import/replace/delete call paths including legacy migration/restore; cookie bucket deletion policy and cross-source shared-domain effects; InfoMap LRU eviction/invalidation and resurrection runtime test; named-cache cleanup failures and restart/fault-injection proof; reflection/generated/indirect callers.
- No tests/build/CI/device/runtime/network/live-source execution and no source/test/Gradle/DB/schema/UI/data change. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.


## ACache literal-key and source-default contract follow-up (2026-11-29)

- The `filesDir/ACache` import-history key strings found in exact pinned UI sources are: `bookSourceRecordKey`, `rssSourceRecordKey`, `dictRuleUrls`, `replaceRuleRecordKey`, `tocRuleUrl`, `autoTaskRecordKey`, and `ttsUrlKey`. These are URL-history conveniences for import dialogs, not source-runtime state. Their writers update the list after add/remove; their cache root is shared with the DirectLinkUpload config stored under a separate key.
- The default `cacheDir/ACache` transient URI keys include `imagePath` (shared by browser, RSS reader, manga reader, book reader and BottomWebViewDialog image-save flows) and the CacheActivity export-book path key. Image-save error handlers remove `imagePath`; these keys are UI workflow state, not chapter-body or source cache.
- `DirectLinkUpload` and Restore use `ACache.get(cacheDir=false)` for its rule config; this shares the filesDir/ACache root with import-history records but uses a different key. Restore's direct write is not a source-import cache invalidation.
- Search coverage for direct ACache calls now includes `ACache.get(`, `ACache.get().put/remove`, `ACache.get(cacheDir=false)`, `ACache.get(cacheFolder)`, `aCache.put` and `aCache.remove`. Known named runtime namespaces remain `explore`, `rssSortUrl` and `shareJs`; remaining uncertainty is dynamically assembled names/keys, reflection and generated callers, not an additional named folder established by this source search.
- **Default-value contract nuance:** BookSource and RssSource declare Kotlin `enabledCookieJar: Boolean? = true` while their Room `@ColumnInfo(defaultValue = "0")` is false at the schema-default layer. HttpTTS declares Kotlin false and Room default 0. AnalyzeUrl's strict `== true` means null is disabled. This is a real source-level constructor-vs-schema default distinction; actual absent-field JSON/import and migrated-row outcomes still need serialization/schema tests and must not be inferred from either default alone.
- The WebCacheManager bridge is nine annotated Kotlin declarations; `@JvmOverloads` generates reduced-arity Java overloads for put and putFile, but exact Android WebView exposure of generated overloads was not runtime-tested. Do not count those overloads as independently verified JavaScript-visible API contracts without bytecode/runtime reflection evidence.
- This follow-up is static search/source inspection only. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.


## Legacy restore, subscription refresh, default-source reset and API upsert caller follow-up (2026-11-29)

### Additional exact pinned source blobs

| Pinned source file | Git blob SHA |
|---|---|
| `app/src/main/java/io/legado/app/model/RuleUpdate.kt` | `6e7e635c6fb6b69df57f443cb1c7750d5ff84230` |
| `app/src/main/java/io/legado/app/help/storage/ImportOldData.kt` | `d4a2a6e91b6eb78d32a94c219a766dcd34de3236` |
| `app/src/main/java/io/legado/app/help/DefaultData.kt` | `439773431bcfe86af9e97c2adfd0cb022d5596c2` |
| `app/src/main/java/io/legado/app/api/controller/BookSourceController.kt` | `cc5dccf4b38abf9c9d229e7753a712aa751ef391` |
| `app/src/main/java/io/legado/app/api/controller/RssSourceController.kt` | `51d5f5dada4c9f907ad86d9337acfe69bd7e70fe` |
| `app/src/main/java/io/legado/app/help/storage/Backup.kt` | `174a721b30ea2e52d9cdd4fe01f4cc0bb4a8e7f8` |
| `app/src/main/java/io/legado/app/help/storage/Restore.kt` | `bc41f8d8b01d07232c039c7fab1dc3593e66986b` |

### Additional source mutation and restoration paths

- **Rule subscription auto-update:** `RuleUpdate` downloads BookSource/RssSource JSON and, for silent updates whose `lastUpdateTime` is newer, calls `SourceHelp.insertBookSource/insertRssSource` directly. It preserves the local group field but does not run the UI edit/upsert-specific explore/jsLib/RSS-sort/CookieStore/InfoMap invalidation branches. Non-silent updates are queued in process maps for user confirmation. This adds another active replace caller family beyond manual import.
- **Legacy restore:** `Restore` falls back to `ImportOldData.importOldSource` when the backup source JSON cannot be parsed as the current BookSource list; `ImportOldData.importOldSource` converts legacy source objects and calls `bookSourceDao.insert` directly. It bypasses SourceHelp and has no inspected named-cache, CookieStore or InfoMap invalidation.
- **Current-format restore:** Restore inserts BookSource and RssSource lists directly via their DAOs. It then separately restores cookie rows/domain cookies and runtime-source CacheDao rows; the latter triggers broad AppCacheManager source-variable memory clearing. No encompassing transaction spans source rows, cookies, CacheDao rows, ACache, SharedJsScope, InfoMap LRU and source configuration. Restored domain cookies are therefore still domain-bucket state rather than source-key state. Restore also writes DirectLinkUpload config to filesDir/ACache under its own key.
- **Backup consistency:** Backup reads Books+BookMemos in one Room transaction, but writes BookSource/RssSource, bookmarks, read history, cookies and runtime-source caches in separate reads. The cache/cookie export phases are separate from source export; this is not a single cross-domain point-in-time snapshot.
- **Default RSS source reset:** `DefaultData.importDefaultRssSources` clears shared JS global state for existing default-group RSS sources, then deletes default-group rows and inserts bundled defaults. The inspected method does not call RSS sort-cache removal, SharedJsScope.remove(jsLib), CookieStore.removeCookie or Explore/InfoMap invalidation. It is a separate reset path, not the regular RSS editor.
- **Direct API upserts:** BookSourceController.saveSource/saveSources and RssSourceController.saveSource/saveSources validate JSON and write DAO rows directly; they bypass SourceHelp and UI edit/upsert invalidation. Their matching delete endpoints use SourceHelp deletion. Thus API add/replace and API delete have different cache-cleanup behavior in the inspected methods.
- **Ordinary UI imports:** ImportBookSourceViewModel and ImportRssSourceViewModel call SourceHelp insert helpers after user selection. RuleUpdate subscription refresh uses the same helper; current and legacy Restore plus API save endpoints are distinct direct-DAO paths.

### Revised source mutation path inventory

| Mutation path | Source-row writer/deleter | Inspected cache / state side effects | Remaining concern |
|---|---|---|---|
| Manual Book/RSS import | SourceHelp -> DAO insert(REPLACE) | sort adjustment only for Book; no broad source cache invalidation | stale named caches, domain cookies, InfoMap |
| Rule subscription silent update | SourceHelp -> DAO insert(REPLACE) | preserves local group; no editor invalidation | stale explore/jsLib/sort/cookie/InfoMap |
| Book/RSS UI edit | ViewModel -> DAO delete + insert | field-dependent explore/jsLib/sort/global-state cleanup; RSS source-key change updates stars/articles and CacheDao vars | no universal cleanup; direct same-key replacement remains distinct |
| JS/MCP BookSource upsert | JsSourceUpsert/McpSourceStore -> DAO delete + insert | selected explore/jsLib/global state cleanup | direct same-key path does not clear every source-variable/cache layer |
| Book/RSS API save | Controller -> DAO insert(REPLACE) | validation only in inspected save methods | bypasses SourceHelp and UI invalidation |
| Current backup restore | Restore -> DAO insert(REPLACE) | separately restores cookies, runtime CacheDao rows and DirectLinkUpload config | no cross-store snapshot/transaction/invalidation |
| Legacy backup restore | ImportOldData -> BookSourceDao.insert | legacy JSON conversion only | bypasses SourceHelp; no cache/cookie/InfoMap cleanup |
| Default RSS reset | DefaultData -> DAO deleteDefault + insert | clears shared JS globals for existing default RSS sources | no sort/jsLib/cookie cache invalidation observed |
| Source delete (UI/API/MCP) | SourceHelp -> DAO delete + CacheDao source vars | Room transaction; global JS state + broad AppCacheManager memory clear | no universal named ACache/CookieStore/InfoMap invalidation |

### Closure limits

- These are exact pinned source-body findings, not runtime observations. The direct controller/API source writes, legacy import and bundled default reset were inspected at the declaration/caller bodies above; search result lists are not treated as proof of complete call closure.
- **Still open:** all 285 helper receiver-qualified rows; dynamic ACache names/keys and any remaining cache namespaces; every Book/RSS source writer/deleter not yet individually reconciled (including indirect/reflective paths); cookie domain bucket policy and cross-source sharing; InfoMap LRU invalidation/resurrection; ACache deletion failure and restart/fault-injection; restore/backup cross-store consistency under process death; runtime/Android-version behavior.
- No tests/build/CI/device/runtime/network/live-source execution and no source/test/Gradle/DB/schema/UI/data change. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.


## Chapter-body helper caller follow-up — save-token and reader/export consumers (2026-11-29)

This is a bounded exact-pinned caller slice added after the source-writer follow-up. It distinguishes durable chapter-body writes from read-only consumers and from in-memory reader/download state. It does not close the remaining 285 receiver-qualified helper rows.

### Exact pinned source blobs read

| Pinned source file | Git blob SHA | Scope |
|---|---|---|
| app/src/main/java/io/legado/app/help/book/BookHelp.kt | 78e9e82b67145b835678c7aa1111eaf1631b77d2 | saveContent fence/token, file write, optional DAO metadata update, read/delete APIs |
| app/src/main/java/io/legado/app/model/webBook/BookContent.kt | cbc353920315db9810f57aec935faeaca5310a13 | single-chapter AnalyzeRule result and conditional save |
| app/src/main/java/io/legado/app/model/BatchContentContext.kt | 68cad877f048b171e4f0f6cf22b1e0dd1e6481f9 | batch callback identity, save token and synchronized persistence |
| app/src/main/java/io/legado/app/ui/book/searchContent/SearchContentViewModel.kt | 955d7f8ce0bf7953d22f91fbdc01507c760f0cf6 | cached body read for content search |
| app/src/main/java/io/legado/app/ui/book/changesource/ChangeBookSourceViewModel.kt | fa54127de1365b405363f14f64b4d4c8a5a3f296 | old cached body word-count reference and candidate-source fetch |
| app/src/main/java/io/legado/app/service/BaseReadAloudService.kt | 8ee89f2024614c8274c9fe4d935ed2f61f1ed95e | read-aloud cached-body lookup, CacheBook fallback and stale-token guard |
| app/src/main/java/io/legado/app/service/ExportBookService.kt | e5a4b96b69ab1e902705be31d0c5b5701f6574ad | cached chapter body and image reads during export |

### Confirmed body-write contract

- BookContent runs the pinned content rule/AnalyzeRule pipeline, rejects blank non-volume content, and calls BookHelp.saveContent(bookSource, book, chapter, contentStr, saveChapterMetadata = true) only when its needSave argument is true. Returning a content string is distinct from persisting it.
- BookHelp.saveContent first checks that the token's book URL, chapter index and folder name match the supplied objects. It then uses contentSaveFence.writeIfCurrent(key, version, fileName) to serialize the write against the current chapter-content generation. The body is stored as a chapter file; optional chapter title/image metadata is a separate Room DAO update executed inside the fence callback, not one filesystem+Room transaction. It posts SAVE_CONTENT only when the fence accepts the write. Exceptions are logged and converted to false.
- BatchContentContext snapshots a token per chapter index at batch start. Its saveContent(identifier, content) is synchronized, resolves a BookChapter object by index or a URL only when that URL uniquely identifies one chapter, applies the source content replacement rule, checks coroutine activity, and calls the token-bearing BookHelp.saveContent. Duplicate chapter URLs are intentionally ambiguous for string callbacks; a chapter object is required. The batch tracks successful chapter indexes and rejects callbacks after close.
- Batch identity is chapter index rather than URL because multiple TOC rows may share one URL. This is a material persistence-key rule and must not be flattened to URL-only identity in a HostPort contract.

### Additional consumers and ownership distinctions

- SearchContentViewModel reads the existing chapter file through BookHelp.getContent, checks coroutine cancellation, and passes the text through ContentProcessor for the selected search scope. This is a read/processing consumer, not a second body owner.
- ChangeBookSourceViewModel uses BookHelp.getContent for the existing book's reference word count; the candidate source's comparison count instead fetches content through WebBook.getContentAwait. These are two different inputs and must not be conflated as a cache hit or as a durable write.
- BaseReadAloudService snapshots a content-save token, reads BookHelp's cached file first, and falls back to CacheBook download when an active matching source is available. Before publishing the prepared text chapter it checks the token is still current and the active book identity still matches. This is an explicit stale-result guard across the file cache and in-memory reader pipeline.
- ExportBookService reads chapter bodies and image files from BookHelp for export. Its output/export flow is a consumer of the chapter cache, not the cache's canonical owner; export failure or omission must not be interpreted as chapter-body deletion.

### Updated result and remaining gaps

- Closed for these exact methods: single and batch body-save entrypoints; token validation and chapter-index identity; file-write vs optional Room metadata boundary; batch callback ambiguity for duplicate URLs; representative content-search, source-change comparison, read-aloud and export consumers.
- Still open: exhaustive caller closure for all BookHelp/CacheBook/ACache/CacheManager receiver-qualified rows; all indirect/alias/reflection/generated call sites; filesystem write/delete/move failure and process-death recovery; consistency of body, reversed companion, resources, image files, CacheBook range and Reader resource state across every caller; cross-store durability between chapter file and Room metadata. No runtime test or crash/fault-injection evidence is added by this static slice.
- No tests/build/CI/device/runtime/network/live-source execution and no production/test/Gradle/DB/schema/UI/data change. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- Next: continue method-level reconciliation of the remaining helper caller families, then close the exact writer/deleter manifest and preserve runtime/recovery gaps as blockers. Do not select a provider or start Stage-1.

## Book cache-folder move caller family and rename failure boundary (2026-11-29)

This bounded slice reconciles the exact pinned BookHelp.updateCacheFolder callers and the underlying filesystem move contract. It is not a runtime or crash-recovery test.

### Exact pinned source blobs read

| Pinned source file | Git blob SHA | Scope |
|---|---|---|
| app/src/main/java/io/legado/app/help/book/BookHelp.kt | 78e9e82b67145b835678c7aa1111eaf1631b77d2 | folder derivation and updateCacheFolder |
| app/src/main/java/io/legado/app/utils/FileUtils.kt | 6cf3255d242c70f0700fcdea83f5c9660d5196c3 | move -> rename -> File.renameTo return contract |
| app/src/main/java/io/legado/app/help/book/BookExtensions.kt | a223699d6399c1a1caddff501968ed8a0458ed1a | getFolderNameNoCache identity |
| app/src/main/java/io/legado/app/data/entities/Book.kt | 05024a6c71404eb49c23cd1df0482df365bc63fe | Book.migrateTo field preservation |
| app/src/main/java/io/legado/app/data/entities/BookSourceChange.kt | 9a257e1d77aa763def0160e2b39c0a0dc927efb2 | source-change DB transaction helper |
| app/src/main/java/io/legado/app/ui/book/info/edit/BookInfoEditViewModel.kt | 9c5d624096a120e82bdc0c27c9c810ad2c3497b0 | metadata edit and post-transaction move |
| app/src/main/java/io/legado/app/model/ReadManga.kt | eeaf776896ffc63f16ff408485d82be308998d28 | manga TOC auto-refresh caller |
| app/src/main/java/io/legado/app/model/ReadBook.kt | 2e83d46de8c4351580f0f65e13fe01310d99f3ee | text-reader TOC auto-refresh caller |
| app/src/main/java/io/legado/app/ui/main/MainViewModel.kt | feb8d15067c05af068b1db8b55c3bd0063619135 | transaction-wrapped TOC refresh and post-commit move |
| app/src/main/java/io/legado/app/ui/book/info/BookInfoViewModel.kt | eb0b5853a7e880eb62e33ea1cca4210262adbbb0 | book-info TOC refresh and source-change entrypoint |
| app/src/main/java/io/legado/app/ui/book/read/ReadBookViewModel.kt | 2aaf3822c05d169e326c0c2073c0e2298151703f | reader TOC refresh and source-change entrypoint |
| app/src/main/java/io/legado/app/ui/book/manga/ReadMangaViewModel.kt | 4bc94bae4d241218f778eeaccee4b87d62be439e | manga TOC refresh and source-change entrypoint |

### Confirmed folder identity and move behavior

- Book.getFolderNameNoCache() removes characters matched by the pinned filename regex from the Book name, keeps at most the first nine remaining characters, then appends the 16-character MD5 of bookUrl. Both display-name and URL changes can therefore change the derived cache-folder name.
- BookHelp.updateCacheFolder(oldBook, newBook) returns immediately when the two derived folder names match. Otherwise it builds the old/new paths under the external-files book_cache root and calls FileUtils.move(oldFolderPath, newFolderPath).
- FileUtils.move(String, String) delegates to move(File, File), then rename(File, File), which returns File.renameTo's Boolean. The helper call in BookHelp.updateCacheFolder discards that Boolean. No copy fallback, durable retry marker or move journal is present in the inspected method.
- This is stronger than merely saying “filesystem move is outside Room”: a false return is not surfaced to the caller. Whether a move succeeds on a particular filesystem/device remains untested.

### Caller-specific ordering and transaction matrix

| Caller | DB ordering / transaction | Move placement | Static consequence |
|---|---|---|---|
| BookInfoEditViewModel.saveBook | Book + highlight metadata + optional Bookmark/ReadRecord rename in one Room transaction | after commit | metadata-derived folder rename can leave the committed Book pointing at the new derived folder while the old folder remains if rename fails |
| ReadBook and ReadManga automatic TOC refresh | Book replace/update then chapter delete/insert are separate operations; no caller-wide transaction in these methods | after Book replace, before old TOC delete/insert | move failure is ignored and the TOC operation continues; partial TOC replacement remains a separate existing risk |
| ReadBookViewModel.loadChapterListAwait and ReadMangaViewModel.loadChapterListAwait | same direct Book replace/update followed by chapter delete/insert; no caller-wide transaction | after Book replace, before TOC delete/insert | same ignored move result and non-atomic TOC sequence |
| BookInfoViewModel TOC refresh | BookDao.replace is called, then TOC delete/insert outside one caller-wide transaction | conditional on old/new bookUrl, after replace and before TOC operations | move failure is not reported; later TOC writes are separate |
| MainViewModel TOC refresh | one outer appDb.runInTransaction contains Book replace/update and chapter delete/insert | after transaction commit | DB snapshot is committed before filesystem move; process death or false move can leave old folder path |
| BookInfoEditViewModel metadata edit | Book/highlight/optional history rename transaction | after transaction commit | name-derived folder changes are outside that transaction |

- Pinned GitHub search found the six production caller files above plus the additional ReadMangaViewModel caller; a source-level BookHelp.updateCacheFolder search also surfaced the import-path migration test asserting that its unrelated local-file path does not call this helper. This is bounded search evidence, not proof against reflection/generated calls.
- The shared replaceBookAfterSourceChange helper commits Book and chapter rows in one Room transaction but does not call BookHelp.updateCacheFolder. Its inspected callers include reader/manga source changes and bookshelf batch source changes. The helper's omission is recorded as a distinct path; this audit does not infer whether retaining the old derived cache folder is intentional or a defect. The separate clearInvalidCache sweep later removes folders not represented by current Book rows.
- clearInvalidCache derives retained folder names from a transactional Book cleanup snapshot and deletes unreferenced book_cache folders. Combined with a failed or interrupted move after the Book row changes, this creates a plausible later cleanup path for the old folder; no runtime reproduction or recovery guarantee is established.

### Updated result and remaining gaps

- Closed for this exact family: folder-name inputs; helper move path; Boolean failure propagation (none); all search-discovered production caller bodies and their caller-specific DB ordering; source-change helper distinction.
- Still open: exact complete caller closure for all BookHelp.clearCache, clearInvalidCache, delContent, CacheBook, ACache and CacheManager rows; aliases/method references/reflection/generated accessors; file rename behavior across supported Android filesystems, pre-existing target folders, permissions and storage exhaustion; process-death recovery and cache-vs-DB reconciliation tests; full reader resource/image/cache consistency.
- No tests/build/CI/device/runtime/network/live-source execution and no production/test/Gradle/DB/schema/UI/data change. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- Next: reconcile remaining direct BookHelp.clearCache callers and their associated reader/resource state; do not select a provider or start Stage-1.


## BookHelp.clearCache caller matrix and whole-folder invalidation boundary (2026-11-29)

This bounded slice reconciles direct production callers found by receiver-qualified search at the fixed Legado pin. It does not claim reflection/generated/alias closure or runtime behavior.

### Exact pinned source blobs read

| Pinned source file | Git blob SHA | Scope |
|---|---|---|
| app/src/main/java/io/legado/app/help/book/BookHelp.kt | 78e9e82b67145b835678c7aa1111eaf1631b77d2 | clearCache(), clearCache(Book), clearInvalidCache(), delContent() |
| app/src/main/java/io/legado/app/utils/FileUtils.kt | 6cf3255d242c70f0700fcdea83f5c9660d5196c3 | recursive delete and Boolean return behavior |
| app/src/main/java/io/legado/app/ui/book/info/BookInfoViewModel.kt | eb0b5853a7e880eb62e33ea1cca4210262adbbb0 | detail-page cache clear and reader reset |
| app/src/main/java/io/legado/app/ui/book/read/ReadBookViewModel.kt | 2aaf3822c05d169e326c0c2073c0e2298151703f | single/range refresh and refreshContentAll |
| app/src/main/java/io/legado/app/ui/book/read/ReadBookActivity.kt | 29d3c6dd3cf75178569416e5e97ec1005d1b1c1b | all-content refresh wrapper and EPUB TOC menu path |
| app/src/main/java/io/legado/app/model/ReadBook.kt | 2e83d46de8c4351580f0f65e13fe01310d99f3ee | in-memory text/resource chapter clearing and load path |
| app/src/main/java/io/legado/app/model/ReadManga.kt | eeaf776896ffc63f16ff408485d82be308998d28 | in-memory manga chapter clearing |
| app/src/main/java/io/legado/app/model/CacheBook.kt | f1c24dc905664b592a04daccc4e09ae6e8578409 | per-book prefetch/download state and invalidation API |
| app/src/main/java/io/legado/app/model/ChapterDownloadState.kt | 45c07eb6030a010819e908f6bcfa3c1253df3ebf | chapter-scoped in-flight download invalidation |
| app/src/main/java/io/legado/app/ui/book/manage/BookshelfManageViewModel.kt | 209075e87a4c999018c8bd308fa0be2f7154a99e | batch clear and delete ordering |
| app/src/main/java/io/legado/app/model/localBook/LocalBook.kt | 05054759f908c1af8ddec6163b7556f46bc9e0b8 | local-book cache/file deletion |
| app/src/main/java/io/legado/app/ui/config/ConfigViewModel.kt | fa6372c2d070a0a59790d08541dc35a3b37a652d | global cache clear |
| app/src/main/java/io/legado/app/ui/book/info/BookInfoActivity.kt | 85be4a69b42f26b0d3710730c668dfeb22223c50 | detail-page menu entry and source callback |
| app/src/main/java/io/legado/app/ui/book/manage/BookshelfManageActivity.kt | a9687fb8563f80cfce3e4cdd4526f35e81125cc9 | selected-book menu entry |
| app/src/main/java/io/legado/app/ui/config/OtherConfigFragment.kt | ceadc9d00b0d663fa7429f01ebef8e2d08dcca35 | global-clear confirmation entry |
| app/src/main/java/io/legado/app/App.kt | 71b83735b9a41fe0a459fee3a2175fa7518215b8 | startup invalid-cache sweep |
| app/src/main/java/io/legado/app/ui/main/MainActivity.kt | d708dd549c94f879ffee4fed71db23126da370b1 | activity-destroy invalid-cache sweep |

### Direct production caller matrix

| Entry/caller | Disk scope | Reader / in-memory / prefetch side effects visible in the inspected path | Static caveat |
|---|---|---|---|
| BookInfoActivity -> SourceCallBack.CLICK_CLEAR_CACHE -> BookInfoViewModel.clearCache(Book) | one book folder | clears ReadBook text chapters and ReadManga manga chapters when bookUrl matches | does not explicitly call CacheBook.invalidateChapters or stop/remove the CacheBookModel; whole-folder deletion and reader reset are separate from the prefetch download-state owner |
| ReadBookActivity.refreshContentAll -> ReadBookViewModel.refreshContentAll(Book) | one book folder | activity wrapper resets review-summary state, calls ReadBook.clearTextChapter(), updates view, then VM reloads current content | this route does not explicitly invalidate CacheBook chapter tickets or call ReadBook.clearResourceChapters; contrast with refreshContentDur/After, which explicitly invalidate CacheBook indexes and clear reader resource chapters |
| ReadBookActivity menu_update_toc (EPUB branch) | one book folder | calls EpubFile.clear(); MOBI branch separately calls MobiFile.clear() | the handler itself does not explicitly invalidate CacheBook chapter tickets; subsequent loadChapterList behavior is a separate stage and not treated as equivalent to explicit cache invalidation |
| BookshelfManageViewModel.clearCache(selectedBooks) | each selected book folder | no active ReadBook/ReadManga state reset and no CacheBook invalidation in this method | selecting the currently open book can leave in-memory reader/prefetch state outside the direct deletion path |
| LocalBook.deleteBook(Book, deleteOriginal) | one local-book folder, then cover and optional original document | no reader/prefetch invalidation in this method | caller deletes Book DAO row first; cleanup is wrapped in runCatching, so deletion exceptions are swallowed |
| ConfigViewModel.clearCache() | entire book_cache root plus app cacheDir | no explicit reader-state, CacheBook, or content-save-fence invalidation | global filesystem clear does not itself establish that in-flight saves/prefetch jobs have stopped |

- Production search found the direct entrypoints above. UI entries are BookInfoActivity, BookshelfManageActivity and OtherConfigFragment; they delegate to the ViewModels listed. `LocalBook.deleteBook` is only selected by BookshelfManageViewModel for local books; non-local deletion instead invokes the source DEL_BOOK_SHELF callback and relies on later cleanup rather than a direct per-book BookHelp.clearCache call in that branch.
- `BookHelp.clearInvalidCache()` is a separate sweep, not a direct `clearCache` overload: App startup and MainActivity.onDestroy call it. It snapshots current books, removes unreferenced book_cache directories and stale EPUB extraction folders, then clears several transient share/temp files. It is not a synchronous completion guarantee for the delete-book operation.

### Whole-folder delete vs chapter invalidation

- `BookHelp.clearCache(Book)` and `BookHelp.clearCache()` only call `FileUtils.delete` on the selected book folder or entire book_cache root. They do not call `contentSaveFence.replace`, increment a content-save token, or call `CacheBook.invalidateChapters` in the inspected method bodies.
- By contrast, `BookHelp.delContent(Book, BookChapter)` uses `contentSaveFence.replace` for the chapter key and removes both the body file and `.reversed` companion. `ReadBookViewModel.refreshContentDur/After` additionally call `CacheBook.invalidateChapters` and `ReadBook.clearResourceChapters` before reloading. This establishes three distinct invalidation layers: durable chapter files, in-flight save fencing, and in-memory/prefetch reader state. The whole-folder clear helper only performs the first layer.
- Because `saveContent`/local EPUB materialization writes through `contentSaveFence`, while whole-folder clear does not mutate that fence, an already-authorized in-flight write is not explicitly made stale by the clear operation. A subsequent write could recreate cache content; this is a source-level race possibility, not a reproduced runtime defect.
- `FileUtils.delete` returns Boolean, but both BookHelp clearCache overloads discard it. The inspected recursive delete also does not aggregate every child result robustly (the local result is overwritten while iterating); `deleteResolveEBUSY` ignores the result of the preliminary rename and returns the renamed-path delete result. Therefore a caller's success toast is not proof that every file was deleted. No permission/storage/full-disk/fault-injection test was run.

### Updated result and remaining gaps

- Closed for this exact search slice: all search-discovered direct production clearCache overload callers; per-book vs global disk scope; reader-state/prefetch differences; contrast with fenced chapter deletion and explicit CacheBook range invalidation; FileUtils delete-result propagation boundary.
- Still open: alias/import/static-reference/reflection/generated caller closure; CacheBookService and reader-prefetch lifecycle under whole-folder deletion; exact downstream TOC reload behavior for EPUB menu path; remote-book delete cleanup timing; image/reversed/resource/EPUB extraction consistency; filesystem deletion failure, concurrent writer, and process-death recovery evidence.
- No tests/build/CI/device/runtime/network/live-source execution and no production/test/Gradle/DB/schema/UI/data change. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- Next: reconcile the remaining `clearInvalidCache`, `delContent`, CacheBook/ACache/CacheManager caller families and close the exact cache mutation manifest; do not select a provider or start Stage-1.


## clearInvalidCache / delContent / CacheBook lifecycle reconciliation (2026-11-29)

This bounded slice follows the exact pinned cache cleanup, per-chapter deletion and prefetch/download lifecycle. GitHub search/body inspection only; it is not an execution or race reproduction.

### Exact pinned source blobs read

| Pinned source file | Git blob SHA | Scope |
|---|---|---|
| app/src/main/java/io/legado/app/help/book/BookHelp.kt | 78e9e82b67145b835678c7aa1111eaf1631b77d2 | clearInvalidCache, clearComicCache, delContent, ContentSaveFence, imageVersions |
| app/src/main/java/io/legado/app/data/dao/BookDao.kt | 1bbdd64cfe9ee60254837aef795a2063125cea82 | transactional cache-cleanup snapshot |
| app/src/main/java/io/legado/app/model/CacheBook.kt | f1c24dc905664b592a04daccc4e09ae6e8578409 | model registry, tickets, foreground read and batch/manual download lifecycle |
| app/src/main/java/io/legado/app/model/ChapterDownloadState.kt | 45c07eb6030a010819e908f6bcfa3c1253df3ebf | per-index waiting/running ticket and invalidation semantics |
| app/src/main/java/io/legado/app/service/CacheBookService.kt | 44e6df5a7b678c0f1e4f9da5ba938614536eb4f4 | service stop/remove/destroy lifecycle |
| app/src/main/java/io/legado/app/model/ReadBook.kt | 2e83d46de8c4351580f0f65e13fe01310d99f3ee | reader release and CacheBook.close gate |
| app/src/main/java/io/legado/app/ui/book/read/ReadBookViewModel.kt | 2aaf3822c05d169e326c0c2073c0e2298151703f | current/range content refresh invalidation |
| app/src/main/java/io/legado/app/ui/book/manga/ReadMangaViewModel.kt | 4bc94bae4d241218f778eeaccee4b87d62be439e | manga current-chapter deletion caller |
| app/src/main/java/io/legado/app/ui/book/read/ContentEditDialog.kt | 6b15cd0ced819ef6ee250ed0aa11533f57bd10b0 | manual content reset caller |
| app/src/main/java/io/legado/app/ui/book/read/ReadBookActivity.kt | 29d3c6dd3cf75178569416e5e97ec1005d1b1c1b | EPUB TOC and purchased-chapter refresh entrypoints |
| app/src/main/java/io/legado/app/App.kt | 71b83735b9a41fe0a459fee3a2175fa7518215b8 | startup cleanup invocation |
| app/src/main/java/io/legado/app/ui/main/MainActivity.kt | d708dd549c94f879ffee4fed71db23126da370b1 | asynchronous activity-destroy cleanup invocation |

### clearInvalidCache behavior and consistency boundary

- Exact direct production invocations found: App startup initialization and MainActivity.onDestroy, the latter launched asynchronously. No other production direct caller was found by the pinned receiver-qualified search.
- It obtains BookDao.getCacheCleanupSnapshot(includeImageBooks) under a Room @Transaction. The snapshot contains all cache-retained BookCacheInfo rows and, when image retention is enabled, a separate image-book list. Filesystem deletion then happens after that DB snapshot returns; the Room transaction does not cover external-files operations or serialize later book inserts/cache writers.
- It removes book_cache child folders whose names are absent from the snapshot; removes extracted epub folders whose names are absent from the snapshot's EPUB originName set; clears ArchiveUtils.TEMP_PATH and three transient share JSON files. FileUtils.delete results are not collected or returned.
- Comic retention keeps image references found in chapter bodies from current chapter minus imageRetainNum through current chapter plus preDownloadNum, then directly calls File.delete on other image files. Those deletes do not use BookHelp.delImage and therefore do not increment imageVersions.
- Image writes are protected by per-path imageVersions during saveImage publication; delImage increments the version before deletion. clearComicCache's raw File.delete bypasses that version fence. Thus an image fetch already in flight can, at source level, still publish after cleanup has removed the old image. This is a static race possibility, not a runtime reproduction.
- Startup and activity-destroy callers can overlap other app work; no global cache-cleanup mutex, book-row generation token, writer drain, or filesystem/Room transaction is visible in the inspected path. A book inserted or a cache writer publishing after the snapshot may race with deletion. No process-death/fault-injection evidence is claimed.

### delContent and caller-specific ticket invalidation

- BookHelp.delContent computes the folder/file identity, then calls ContentSaveFence.replace(key,fileName) and deletes both the chapter body and its .reversed companion inside the fence. replace increments the per-(bookUrl,chapterIndex) version even when the delete callback throws; writeIfCurrent rejects a save token from an earlier version. The underlying File.delete Boolean values are ignored, so the fence prevents stale authorized publication but does not prove the files were physically removed.
- Pinned production callers found: ReadBookViewModel.refreshContentDur; ReadBookViewModel.refreshContentAfter; ReadMangaViewModel.refreshContentDur; ContentEditDialog reset; ReadBookActivity purchased-chapter refresh. Other search matches were test setup/teardown.
- ReadBookViewModel's single/range refresh calls delContent, then CacheBook.invalidateChapters; for an active matching text book it also clears ReadBook resource chapters and reloads content. This is the strongest coordinated path in this slice.
- ReadMangaViewModel.refreshContentDur calls delContent and reopens the chapter but does not call CacheBook.invalidateChapters or a text Reader resource clear in this method. ContentEditDialog reset calls delContent then obtains new content through WebBook.getContentAwait; it does not explicitly invalidate a CacheBook ticket. ReadBookActivity's purchased-chapter path clears curTextChapter, calls delContent and reloads the TOC; it likewise does not explicitly invalidate the matching CacheBook ticket in the inspected handler.
- Therefore the disk write fence and download-ticket invalidation are separate mechanisms. A delContent caller that omits CacheBook.invalidateChapters still rejects the old save token, but an in-flight CacheBook producer is not necessarily cancelled; it may observe the stale token, finish its old ticket, and retry through its normal loop. Whether that retry is desirable for each UI path requires behavior tests; no claim of a reproduced defect is made.

### CacheBook / service lifecycle findings

- CacheBook.cacheBookMap is keyed by bookUrl. getOrCreate refreshes Book/BookSource references; CacheBookModel owns one ChapterDownloadState and manual task CompositeCoroutine.
- ChapterDownloadState.invalidate removes running tickets for the selected indexes, removes batch fallback state, requeues a ticket only when it carried manual intent, and completes its result with null. The old ticket's later finish is identity-checked and cannot release a newer ticket. This is ticket invalidation, not a general cancellation of the producer coroutine or its underlying HTTP operation.
- CacheBookModel.downloadAwait shares a per-chapter ticket between foreground reader and manual cache work. It captures a content token, verifies it before publishing, and retries when a ticket/result is obsolete. Manual jobs are tracked in CompositeCoroutine; read-owned jobs are launched through the reader scope and are not the same task set.
- CacheBookService.removeDownload stops one model; onDestroy closes its dispatcher and calls CacheBook.close, which stops all current models and clears success/error summaries. ReadBook.releaseAndCancel also calls CacheBook.close when the service is not running. Neither BookHelp.clearInvalidCache nor BookHelp.clearCache invokes these lifecycle methods.
- CacheBookService's service and model lifecycle is thus distinct from disk cleanup. Whole-folder cleanup does not itself drain or stop active downloads; per-chapter delContent's save fence protects chapter-body publication but not every image/EPUB extraction path.

### Updated result and remaining gaps

- Closed for this exact slice: clearInvalidCache direct callers and cleanup scopes; transactional DB snapshot boundary; comic image retention deletion path; delContent body/reversed deletion and save-fence semantics; all search-discovered production delContent callers and their explicit CacheBook invalidation differences; CacheBook ticket invalidation and service/model stop lifecycle.
- Still open: exhaustive aliases/reflection/generated helper callers; complete CacheBook/ACache/CacheManager receiver-qualified rows and dynamic keys; image deletion vs imageVersions race under actual concurrency; cleanup vs new book/cache writer races; EPUB extraction and MOBI lifecycle; deletion failures and restart recovery; reader resource/image/body coherence under concurrent refresh and service stop.
- No tests/build/CI/device/runtime/network/live-source execution. Existing pinned tests were not executed in this audit. No product/test/Gradle/DB/schema/UI/data changes. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- Next: continue the cache namespace split—ACache and CacheManager dynamic/runtime cache rows, including key construction, expiry and invalidation callers—without conflating those APIs with book_cache chapter files. Do not select a provider or start Stage-1.


## ACache / CacheManager namespace and caller reconciliation (2026-11-29)

This bounded static slice separates ACache files, CacheManager's Room + memory + ACache stores, and the book_cache chapter namespace. Evidence is from the fixed upstream SHA and pinned GitHub source search/body reads; no execution, tests, or runtime behavior is claimed.

### Core pinned source blobs

| Source | Blob SHA | Inspected responsibility |
|---|---|---|
| app/src/main/java/io/legado/app/utils/ACache.kt | 0c5f9d052d00cca1932e6eb058be25bc09969f2c | ACache directory selection, key-to-file mapping, TTL payload, LRU/size/count eviction |
| app/src/main/java/io/legado/app/help/CacheManager.kt | 9575697d8ed60c0864aa3fd52d548ba059054205 | Room-backed CacheManager, memory LRU, AppCacheManager, WebCacheManager JS facade |
| app/src/main/java/io/legado/app/data/dao/CacheDao.kt | 2d6ababf7c317367c9d0fc71034e060ef6bc2ce3 | persistent key/deadline CRUD, source-key queries, startup expiry deletion |
| app/src/main/java/io/legado/app/App.kt | 71b83735b9a41fe0a459fee3a2175fa7518215b8 | startup CacheDao.clearDeadline invocation |
| app/src/main/java/io/legado/app/model/SharedJsScope.kt | dab7770d746c851c06ad05c08a35a2866a6100b3 | remote jsLib disk cache and shared-scope invalidation |
| app/src/main/java/io/legado/app/help/source/BookSourceExtensions.kt | e81118c3dc32b6c708d5c762f44739a0346f53e5 | explore JS result cache and explicit invalidation |
| app/src/main/java/io/legado/app/help/source/RssSourceExtensions.kt | 79d1a96b91f073125250b6cd8be3cccf8f3e07aa | RSS sort-script result cache and explicit invalidation |
| app/src/main/java/io/legado/app/help/DirectLinkUpload.kt | 43f488b224f56dfb77d8796e8258997caf90062d | filesDir-backed direct-link upload config |
| app/src/main/java/io/legado/app/help/JsExtensions.kt | f6808edd2a0d312e8bd13649935dea444cb82581 | JS cacheFile URL-to-downloaded-path mapping |
| app/src/main/java/io/legado/app/data/entities/BaseSource.kt | 9f5174d7ad6cb74a7e6b2d1f9260d90e3e8e6baa | login header, encrypted login info and source variable keys |
| app/src/main/java/io/legado/app/utils/InfoMap.kt | 8c7b3515ada5e39e51aa83b61b81c6b81ecfb0a0 | per-source infoMap persistence |
| app/src/main/java/io/legado/app/help/http/CookieStore.kt | 09720d79f7009db052c080b54fc5fa2805257b64 | persistent cookie DB + memory cache synchronization |
| app/src/main/java/io/legado/app/help/http/CookieManager.kt | 5d90e52d008f7b71540a402d3e6dec4d6e501dba | in-memory session-cookie namespace |
| app/src/main/java/io/legado/app/help/http/HttpHelper.kt | 2b69aae0123972a5b62e89e6d0b5ea99313d67b4 | per-domain in-memory cookieJar snapshot |
| app/src/main/java/io/legado/app/help/http/BackstageWebView.kt | 285f229ff2f9f00e7588b221a8543a2879bafe86 | WebCacheManager injection in rule WebView and webview_result persistence |
| app/src/main/java/io/legado/app/help/webView/WebJsExtensions.kt | dd6532396b8f02e37376885aa2c6c1e430af1ad9 | randomized JS cache alias and bridge injection string |
| app/src/main/java/io/legado/app/help/source/SourceHelp.kt | 09145629dfb8d92772cf5fa339fda5ed33fb555d | source deletion and memory/disk source-variable invalidation |
| app/src/main/java/io/legado/app/ui/rss/source/edit/RssSourceEditViewModel.kt | 5e4598fc7a12430e87c8bd1770673a17cd818cfa | RSS source rename invalidation |
| app/src/main/java/io/legado/app/help/storage/Backup.kt | 174a721b30ea2e52d9cdd4fe01f4cc0bb4a8e7f8 | source-runtime cache backup selection and export |
| app/src/main/java/io/legado/app/help/storage/Restore.kt | bc41f8d8b01d07232c039c7fab1dc3593e66986b | source-runtime cache restore and direct-link config restore |

### ACache storage identity, TTL and eviction semantics

- ACache.get() defaults to app cacheDir/ACache. A named cache creates cacheDir/<cacheName>; inspected names include explore, rssSortUrl and the SharedJsScope custom cacheDir/shareJs. Passing cacheDir=false selects filesDir/ACache, used by direct-link config and import-history lists.
- ACacheManager.newFile(key) maps a key to File(cacheDir, key.hashCode().toString()). The original key is not stored alongside the file. Distinct keys with the same Java hash therefore share one physical filename; this is a source-level identity/collision risk, not a reproduced collision.
- String/byte TTL is embedded as a timestamp-duration prefix in the stored payload. getAsString/getAsBinary check expiry and remove expired entries on read. ACache.file(key) only checks physical existence and does not apply that TTL check. ACache.put(String, ..., saveTime=0) is non-expiring.
- Default size limit is 50 MB and count limit is Integer.MAX_VALUE. Startup size/count accounting is initialized on a background Thread. The inspected put/eviction loops have no explicit no-progress exit when removeNext returns 0; if a write exceeds the size limit while there is no evictable entry, the size loop has no source-visible progress condition. This is a static algorithm risk only; no oversized-file or filesystem-failure test was run.
- ACacheManager.clear clears lastUsageDates and cacheSize and deletes files, but does not reset cacheCount in the inspected method. No production ACache.clear() caller was found by the bounded direct-call search. No general ACache sweep/clear caller was established.
- removeNext subtracts the selected file's size at the caller even if File.delete fails; the failed file remains in lastUsageDates. The cache counters may therefore diverge from actual disk contents under deletion failure. No fault injection was run.

### Direct ACache caller matrix

| Production caller family | Directory / key construction | Read/write/delete behavior |
|---|---|---|
| SharedJsScope | cacheDir/shareJs; MD5(remote jsLib URL) | fetches and caches remote JS library text without TTL; remove(jsLib) removes its files and in-memory shared-scope entry |
| BookSourceExtensions | cacheDir/explore; MD5(bookSourceUrl + exploreUrl) | caches evaluated @js/<js> explore result without TTL; clearExploreKindsCache removes disk entry and exploreKindsMap entry |
| RssSourceExtensions | cacheDir/rssSortUrl; MD5(sourceUrl + sortUrl) | caches evaluated RSS sort script without TTL; removeSortCache removes the disk entry |
| DirectLinkUpload | filesDir/ACache; ruleFileName | persistent config get/put/remove; Restore rewrites this cache from backup |
| Import-history UIs | filesDir/ACache; importRecordKey/importTocRuleKey/ttsUrlKey | BookSourceActivity, RssSourceActivity, DictRuleActivity, AutoTaskActivity, ReplaceRuleActivity, TxtTocRuleActivity/Dialog and SpeakEngineDialog read/write URL lists; no TTL specified |
| Image-save folder preference | cacheDir/ACache; imagePathKey | Browser, RSS reader, Manga reader, Book reader and BottomWebViewDialog persist selected folder URI/path; error paths remove the key |
| Book export folder preference | cacheDir/ACache; exportBookPathKey | CacheActivity stores and reads export destination URI/path |

The search-discovered concrete UI source blobs for these groups include CacheActivity a85d5eae0d29878abd3e7a9de50e087658d1bdae; WebViewActivity fec705d67831e07f6e25a94d94ede9b000ca088f; WebViewModel 29ec42f2f1e7eee534a6d26a9a3daa3812062f31; ReadRssActivity f87efffeef8462e66a46874916f1f8fcc6f00999; ReadRssViewModel efed61c360891760413f02162dacfde7d5930c14; ReadMangaActivity a07384cbfcad1d05ebdc24e70eb953a77a5d75a0; ReadMangaViewModel 4bc94bae4d241218f778eeaccee4b87d62be439e; ReadBookActivity 29d3c6dd3cf75178569416e5e97ec1005d1b1c1b; BottomWebViewDialog 5d354092597502bafe26424b3c39cdca667d33f6; DictRuleActivity 2950d6ce8599cd4d4a84ee374f021455f6380f2a; AutoTaskActivity 9531f6c474a81690158d9bb36ffff17382c75592; ReplaceRuleActivity 2b799a4b28f3093d25ce5086ab8469a436e32a12; TxtTocRuleActivity e9a41ed95f12ed07ad064e709e4653af4f76b008; TxtTocRuleDialog 1268fe3cceb495df43c5d39e13288b4d57f17cdb; SpeakEngineDialog 21dc9f542781235a81bb87dee98e861c674f50fd; RssSourceActivity 5db71f1942d0c692ed35a4690a7d352343d99a8c; BookSourceActivity d766d43011b7f6af51f3b3d5f6657534b5f7dfea.

### CacheManager stores and invalidation

- CacheManager.put(key, value, saveTime) routes ByteArray values to default ACache; all other values are stringified and persisted as Room Cache(key,value,deadline). saveTime=0 means deadline 0/non-expiring and also populates the shared memory LRU; positive saveTime writes a deadline and removes the memory entry.
- CacheManager.get first checks memory for a String, then Room; expired Room rows return null but are not deleted by the read. get(key, onlyDisk=true) bypasses memory. Typed getters check typed memory values and otherwise parse disk strings. getByteArray/putFile/getFile use ACache. CacheManager.delete deletes the Room row, memory entry and same key in ACache.
- CacheDao.clearDeadline deletes expired Room rows only at App startup. There is no periodic sweep shown in the inspected direct caller set. CacheManager.delete is not a global clear.
- AppCacheManager is a separate helper over a shared 50-MB memoryLruCache plus a four-entry QueryTTF LRU. clearSourceVariables removes memory keys beginning v_, userInfo_, loginHeader_, sourceVariable_ or infoMap_; it does not clear QueryTTF entries or ACache files.
- SourceHelp.deleteBookSource/deleteRssSource deletes the corresponding Room source-cache rows and then clears matching-prefix memory entries. RssSourceEditViewModel does the same for the old RSS source key during origin change. Backup exports unexpired Room rows with those source prefixes; Restore inserts restored rows with REPLACE and clears source-variable memory afterward.
- BaseSource uses dynamic source-keyed Room entries: loginHeader_<sourceKey>, userInfo_<sourceKey>, sourceVariable_<sourceKey>. Login info is encrypted before persistence; login header removal also clears cookies. InfoMap uses infoMap_<sourceUrl>. These are not book_cache chapter files.
- CookieStore persists domain cookies in cookieDao and mirrors them in memory under <domain>_cookie; CookieManager keeps <domain>_session_cookie only in memory. HttpHelper stores <domain>_cookieJar in memory. CookieStore.removeCookie removes DB and both cookie memory entries, while source deletion and cache expiry are separate operations.
- Other discovered keys: CheckSource's fixed check* settings; BookCover's cover-rule config; AutoTask's legacy rule migration key; BookController's webReadConfig; VideoPlay's VIDEO_POS_NAME + URL with VIDEO_POS_SAVE_TIME; RSS image aspect ratio img_ar_<URL> with 20-day TTL; BackstageWebView's shared webview_result; CodeEditViewModel/TextDialog temporary memory keys.
- JsExtensions.cacheFile uses MD5(url) as a Room CacheManager key whose value is a downloaded file path. The saveTime applies to that mapping. The downloaded file's own deletion/expiry coupling is not closed by this slice.

### JavaScript bridge surface and caller closure

- WebJsExtensions defines a randomized nameCache and injects it as the JS variable cache. WebCacheManager is attached to rule BackstageWebView and to WebViewActivity, ReadRssActivity, VideoPlayerActivity, BookInfoActivity and BottomWebViewDialog.
- Exposed methods are put, putMemory, getFromMemory, deleteMemory, get(key), get(key, onlyDisk), putFile, getFile and delete. The facade delegates to CacheManager or the shared memory LRU. It does not expose CacheManager.getByteArray in the inspected bridge.
- jsHelp documents cache as a source-rule helper object. The JS bridge is therefore part of the upstream source-runtime host contract, not merely an internal application cache.
- The search was bounded to exact receiver/class/method spellings and source files at the pinned SHA. It does not prove closure over reflection, obfuscated JS names, generated access, arbitrary string-based invocation or all runtime-created keys.

### Updated result and remaining gaps

- Closed for this slice: core ACache implementation semantics; discovered direct production ACache caller families and their key/directory strategy; CacheManager Room/memory/ACache routing and TTL semantics; source-variable backup/restore/delete callers; cookie/session memory vs DB split; WebCacheManager method surface and discovered WebView injection sites.
- Still open: exhaustive reflection/alias/generated JS invocation closure; all dynamically generated key strings and key collisions; cacheFile downloaded-file cleanup; ACache oversized-write/no-progress and filesystem-failure behavior under execution; App startup/backup/restore/cache invalidation ordering under concurrency; all other caches outside ACache/CacheManager such as image, EPUB/MOBI, audio and video caches.
- No tests/build/CI/device/runtime/network/live-source execution. Pinned tests were not run. No product/test/Gradle/DB/schema/UI/data changes. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- Next: reconcile remaining independent cache families and helper access paths (including CacheBook/reader resources, EPUB/MOBI and image/audio cache namespaces) only after this slice is reread and verified. Do not select a provider or start Stage-1.


## EPUB / MOBI parser and extraction cache lifecycle reconciliation (2026-11-29)

This bounded static slice distinguishes the local EPUB/MOBI parser's open-file/resource cache from BookHelp's separate EPUB copy directory and from the per-book extracted image cache. Evidence is read from the fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a. GitHub code search was used to discover direct call sites, then exact pinned files were fetched. Search remains bounded; it does not prove reflection, aliases or generated access.

### Exact pinned source blobs inspected

| Source | Blob SHA | Responsibility |
|---|---|---|
| app/src/main/java/io/legado/app/model/localBook/EpubFile.kt | ad38784197313681b6c0d6ff03e113c255f5e457 | EPUB parser, lazy ZIP/PFD ownership, parser cache clear |
| app/src/main/java/io/legado/app/model/localBook/MobiFile.kt | f553f46ffa6b590e4bfd15f98a0562a95d562aee | MOBI/AZW parser, PFD and MobiBook ownership |
| app/src/main/java/io/legado/app/model/localBook/CloseableCache.kt | 9f61d49ca95a98d7581af42feafbfce2b2c0b0fd | Single-entry closeable parser cache |
| app/src/main/java/io/legado/app/model/localBook/LocalBook.kt | 05054759f908c1af8ddec6163b7556f46bc9e0b8 | Local-file import, parser invalidation, deletion and restore paths |
| app/src/main/java/io/legado/app/help/book/BookHelp.kt | 78e9e82b67145b835678c7aa1111eaf1631b77d2 | EPUB copy directory, file descriptors, chapter/image cache cleanup |
| app/src/main/java/io/legado/app/model/ImageProvider.kt | 570d30f1da7fd8adc2b4aa694fd7abfca7485431 | EPUB/MOBI resource image extraction and bitmap LRU |
| app/src/main/java/io/legado/app/lib/mobi/MobiBook.kt | a2917517fd30ae4d1bc5caa5705c4b1b4f5a41c8 | MOBI parsed-book resource and close delegation |
| app/src/main/java/io/legado/app/lib/mobi/PDBFile.kt | c26230228bbf7f8f556d1f9ec64a74eacb25964a | MOBI FileChannel and PFD ownership |
| app/src/main/java/io/legado/app/lib/mobi/MobiReader.kt | 2a8b3eeca415e3ac3a2e30866b2503f1c614118b | PDB-to-KF6/KF8 parser construction |
| app/src/main/java/io/legado/app/ui/book/read/ReadBookActivity.kt | 29d3c6dd3cf75178569416e5e97ec1005d1b1c1b | Reader TOC refresh invalidation |
| app/src/main/java/io/legado/app/ui/book/read/BaseReadBookActivity.kt | 86df912a874c9ac433b464e8d44be5e4204c3759 | Reader local-file URI rebind |
| app/src/main/java/io/legado/app/ui/book/import/local/ImportBookActivity.kt | ce40e3daff3534f744ffb9bb72577fb6e42707ed | Import-screen file rebind |
| app/src/main/java/io/legado/app/ui/association/FileAssociationViewModel.kt | 073995864ec720f6c657adb6a8b5eaf6f4f8e44b | Pending shared-import parser cleanup |

### Parser and descriptor ownership

- EpubFile and MobiFile each use a static CloseableCache with one retained parser object, not a multi-book map. The cache matches the openedBookUrl. Reusing the same book URL reuses the parser and updates its Book reference; switching to another URL closes the prior parser before creating the next one.
- CloseableCache.getOrCreate, clear and clearIf are synchronized. Replacement clears the stored slot before closing the previous value. clearIf closes only the matching book URL; clear closes the one current parser.
- EpubFile opens BookHelp.getBookPFD(book), constructs AndroidZipFile and lazily parses the EPUB. Its close resets cached resources, reading-boundary state and per-chapter checked-content markers, then closes AndroidZipFile (or the PFD if ZIP construction did not complete). readEpub closes the previous descriptor before opening and closes again on failure.
- MobiFile opens BookHelp.getBookPFD(book) and passes the descriptor to MobiReader. MobiReader constructs PDBFile; PDBFile owns a FileChannel and the PFD. MobiBook.close delegates to PDBFile.close, and MobiFile.close closes the MobiBook or the raw descriptor if parsing did not finish. readMobi also closes before opening and on failure.
- The active EpubFile/MobiFile parser path therefore reads the original local URI through a retained PFD. It does not use BookHelp.getEpubFile's extracted-copy path.

### Parser invalidation and production caller matrix

- LocalBook.getChapterList/getContent/upBookInfo dispatch EPUB to EpubFile and MOBI/AZW variants to MobiFile. ImageProvider.cacheImage obtains embedded resources through EpubFile.getImage or MobiFile.getImage when the per-book image file is absent.
- LocalBook.withParserCacheInvalidated clears by book URL before replacing a local-file URI. The extension branches cover EPUB, UMD, PDF and MOBI/AZW3/AZW. Search-discovered production paths include: existing-book LocalBook.importFile replacement; archive restore; WebDAV/remote-book restoration; BaseReadBookActivity folder/URI rebind; ImportBookActivity start-read file rebind; and FileAssociationViewModel cleanup of pending shared-import parser state.
- ReadBookActivity's manual TOC refresh is a distinct global invalidation path: EPUB calls BookHelp.clearCache(book) and EpubFile.clear(); MOBI calls MobiFile.clear(); then the reader reloads the chapter list. The inspected MOBI branch does not also call BookHelp.clearCache.
- LocalBook.deleteBook clears the book_cache folder, deletes the cover file and optionally deletes the original document. It does not itself call EpubFile.clear(bookUrl) or MobiFile.clear(bookUrl). Existing-book replacement wraps deleteBook(book, false) in withParserCacheInvalidated, but the ordinary local-book deletion helper has no parser-cache invalidation in its body. The parser's PFD can therefore remain retained until a later parser replacement or explicit clear; this is a resource-lifetime possibility, not a reproduced failure.
- The bounded direct clear search found the reader's global EpubFile.clear()/MobiFile.clear() calls and LocalBook's per-book clear calls. It did not find a general Activity/Application teardown clear for these two parser caches.

### EPUB extracted-copy directory is a separate helper path

- BookHelp.getEpubFile handles content-scheme URIs by copying the source into externalFiles/epub/<originName> and returning a ZipFile over that copy. For ordinary file URIs it returns a ZipFile over the original URI path.
- The content-URI copy key is originName only, not bookUrl or URI. Freshness is decided by comparing DocumentFile.lastModified() with Book.latestChapterTime. The copy is written directly through FileOutputStream to the final path, without a temp-file/atomic replacement in this method.
- clearInvalidCache separately builds the retained EPUB originName set from the Room cleanup snapshot and deletes entries in externalFiles/epub whose names are not retained. This is a filename-based sweep, not a parser-cache close or a URI-identity check.
- The exact pinned search for getEpubFile( / BookHelp.getEpubFile found the declaration in BookHelp.kt but no production call site. Accordingly, the extracted-copy path is recorded as an exposed helper with unresolved reachability, not asserted to be an active production path. If reached indirectly, same-originName URI collisions, timestamp freshness and interrupted direct-to-final-path copies remain unverified risks.
- No separate MOBI extraction directory was found in the inspected MobiFile/MobiReader path; MOBI parsing retains the source PFD and parsed record reader instead.

### Embedded image relationship

- ImageProvider.cacheImage copies EPUB/MOBI resource streams into BookHelp.getImage(book, src), under the per-book book_cache/<book-folder>/images namespace. The physical filename is derived from MD5(src) plus the selected image suffix. ImageProvider's bitmap LRU uses the absolute cached-file path as its key, avoiding the previously documented collision caused by using a relative EPUB href alone.
- ImageProvider.clearImage removes the durable image through BookHelp.delImage and removes the corresponding bitmap and image-size entries. EPUB TOC refresh clears the book folder before parser invalidation; the MOBI TOC refresh path only clears MobiFile's parser object in the inspected branch. This records the caller difference; whether any particular MOBI refresh requires image-cache invalidation is not inferred.
- This slice does not repeat the previously audited imageVersions/saveImage and clearComicCache paths. It only connects embedded EPUB/MOBI resource streams to the per-book image cache.

### Updated result and remaining gaps

- Closed for this slice: fixed-pin EPUB/MOBI parser ownership and close delegation; single-entry parser cache behavior; search-discovered per-book/global invalidation entrypoints; local-file replacement/rebind call families; the distinct EPUB extracted-copy helper and its cleanup namespace; embedded image-resource handoff to ImageProvider.
- Still open: exhaustive parser clear/invalidation closure across reflection/aliases/generated calls; deletion while a parser PFD is retained; concurrency between parser invalidation and resource extraction; getEpubFile indirect reachability and URI/freshness collision behavior; image-copy vs whole-folder clear races; fault-injection and process-restart evidence.
- Search evidence is bounded to the exact method/class spellings at the pinned SHA. No tests/build/CI/device/runtime/network/live-source execution. No product/test/Gradle/DB/schema/UI/data changes. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- Next: audit the independent audio cache/service namespace and its resource ownership/cleanup callers, without repeating the completed chapter-body, ACache/CacheManager, or EPUB/MOBI parser slices. Do not select a provider or start Stage-1.


## Audio cache manager / service ownership and cleanup reconciliation (2026-11-29)

This is a bounded static audit of the independent offline audio cache discovered in the prior cache-family inventory. It is not evidence that audio playback/TTS is part of the required source-runtime product surface. It records the pinned upstream helper and its caller/lifecycle boundaries because the current Task 026FK cache/DAO-helper inventory explicitly carried this unresolved cache family. Source pin: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`. Exact-name GitHub searches discovered callers; exact pinned blobs were then fetched. Search is bounded and does not prove reflection, aliases or generated access.

### Exact pinned source blobs inspected

| Source | Blob SHA | Responsibility |
|---|---|---|
| app/src/main/java/io/legado/app/help/audio/AudioCacheManager.kt | 327a0718a9dabd82f855e740a7b55a2d7da8fe88 | SAF-backed cache files, staging, completion markers, lookup and removal |
| app/src/main/java/io/legado/app/help/audio/AudioCachePolicy.kt | e0ffa2b8c8d82b30c8f12b7e28b9d87cc93578b7 | chapter key/file-name/extension/metadata policy |
| app/src/main/java/io/legado/app/model/AudioCacheKey.kt | 15317df2453b4a48743e14bdbb97bdf3bdcc765c | chapter cache identity |
| app/src/main/java/io/legado/app/model/AudioCacheStateChanged.kt | source inspected via exact pinned search | event payload for TOC cache-state projection |
| app/src/main/java/io/legado/app/service/AudioCacheService.kt | 0aad76b80657f2518cde6b4ab4c2caa53fb86054 | foreground range worker, queue and cancellation |
| app/src/main/java/io/legado/app/model/AudioPlay.kt | 44d7617fb6c3e39ee2fb99ebe4ba2e71a6f72478 | cached playback, preload, corrupt-cache fallback and single-chapter removal |
| app/src/main/java/io/legado/app/ui/book/audio/AudioPlayActivity.kt | f55c2e972ef6ba4a779096316df8ca554c393ef8 | SAF folder selection, range enqueue and current-chapter clear |
| app/src/main/java/io/legado/app/ui/book/toc/ChapterListFragment.kt | d5849add19ad691dcf0bc0d3b751f1e7aab32d13 | cached chapter-key scan and event reconciliation |
| app/src/main/java/io/legado/app/ui/book/toc/ChapterListAdapter.kt | 8239739c2de20cfdd928075b06ace68e4ab7ce40 | cache-presence UI projection |
| app/src/main/java/io/legado/app/help/config/AppConfig.kt | 4a6ac37e3c1ce33c036af28c63395e07c261a1eb | persisted SAF tree URI preference |
| app/src/main/java/io/legado/app/service/AudioPlayService.kt | 8fc292d08346006bcf6437567aeda96997f282e3 | ExoPlayer local content/file URI consumption and player release |
| app/src/main/AndroidManifest.xml | exact pinned search result | AudioCacheService and AudioPlayService foreground service declarations |
| app/src/test/java/io/legado/app/help/audio/AudioCachePolicyTest.kt | exact pinned search result | policy tests present; not executed |
| app/src/test/java/io/legado/app/service/AudioCacheServiceQueueTest.kt | exact pinned search result | queue idle-stop tests present; not executed |
| app/src/test/java/io/legado/app/service/AudioOfflineCachePlaybackTest.kt | exact pinned search result | static playback/cache lifecycle tests present; not executed |

### Storage namespace and identity

- Audio cache is not stored in the app's internal `cacheDir/ACache`, Room `Cache`, or the per-book `book_cache` chapter-body directory. The user selects a Storage Access Framework tree URI; AppConfig persists that URI in a preference.
- Under that tree, AudioCacheManager creates `LegadoAudioCache/book_<MD5-16(bookUrl)>/`. Chapter identity is `MD5-16(chapter.url)`, falling back to chapter title only when URL is blank.
- A committed media filename encodes chapter index, chapter key, sanitized title, MD5-16(playUrl), random 8-hex revision and extension. Supported extension policy includes common audio formats; JSON multi-segment URLs and HLS playlists are explicitly rejected.
- Each media file is considered committed only when a same-name `.complete` marker exists and the media file has positive size. The marker contains version, MD5-16(playUrl) and the raw playUrl. The metadata hash is checked on read, but the raw URL is persisted as plaintext in the user-selected folder; signed query parameters or other URL credentials could therefore remain in that folder. No encryption or redaction is performed by this helper.
- The folder name/key are hashes, not durable globally unique IDs. Chapter URL identity changes can orphan an older cache entry; blank-URL chapters fall back to title identity, which can collide for duplicate titles. These are identity limitations inferred from the key policy, not reproduced collisions.

### Write, commit, concurrency and recovery behavior

- AudioCacheManager uses 16 striped coroutine Mutex instances selected from bookUrl + chapter key. Cache and remove operations for a matching stripe serialize in-process; unrelated keys can share a stripe and serialize unnecessarily. This is not a cross-process or cross-device lock.
- cacheChapter resolves the play URL through WebBook.getContentAwait(needSave=false), then fetches media through AnalyzeUrl. It writes to a uniquely named `tmp_<key>_<revision>_<UUID>.part`, copies with coroutine cancellation checks, flushes, validates positive size and Content-Length when available, then installs the final filename.
- Installation first attempts rename (File.renameTo or DocumentFile.renameTo); if rename is unavailable it copies staged data into the final file, validates again, and deletes the stage. A completion marker is written only after the media file is installed and validated; marker contents are read back and checked. Only then are prior files for the same chapter key best-effort removed.
- On failure after installation, cleanup of installed media, marker and staged file is wrapped in runCatching; deletion failure is swallowed. Stale uncommitted/temporary files are removed only when the same chapter key is cached again and only when older than one hour. No global startup sweep, age-based whole-tree sweep, or all-book reconciliation path was found in the bounded AudioCacheManager caller search.
- removeCachedChapter takes the same chapter stripe lock, removes data/temp/marker files for that key, and then rechecks whether any matching files remain. It returns false if the book folder/key is absent and true only when the post-delete check finds no matching remnants. Lower-level removeCacheFiles itself ignores each FileDoc.delete result and its count is a target count, not a confirmed deletion count.
- The manager's cache root availability check validates existence and optional writability, but not persistent URI permission survival across reboot, provider behavior, quota, or cross-process ownership. Those require platform/runtime tests and are not inferred from static code.

### Service queue and caller lifecycle

- Exact caller search found AudioCacheService.start only in AudioPlayActivity's range-cache action. AudioCacheService.stop is called when the user changes the configured SAF tree URI. The service is declared as a foreground data-sync service.
- AudioCacheService keeps an in-memory FIFO task queue and one worker Job. Each range task resolves Book and BookSource from Room, verifies audio-book type, loads the TOC if empty, snapshots the currently committed chapter keys, then caches missing non-volume chapters serially. It posts AUDIO_CACHE_CHANGED only after cacheChapter returns success.
- stopAndClear/onDestroy clear queued tasks and cancel the worker; AudioCacheManager's copy loop checks coroutine cancellation, and cacheChapter wraps work in cancellable handling. The HTTP response/body/provider cancellation behavior and cancellation during rename/marker I/O are not runtime-proven. The existing queue tests were found but not run.
- ensureChapterList's empty-TOC fallback updates Book metadata, then deletes and inserts chapter rows without a caller-wide transaction in this method. This agrees with the previously recorded AudioCacheService TOC refresh boundary; no new transaction guarantee is inferred.
- Changing the selected tree URI stops the active range service before updating the preference, but does not delete the old tree's cache. No automatic migration from the old tree or cleanup of its folder was found. The old cache remains at its original user-selected location unless separately deleted outside this helper.

### Playback, TOC projection and deletion callers

- AudioPlay.loadPlayUrl checks the current chapter's committed offline cache before resolving a remote play URL. It validates that bookUrl/chapter index/key are still current after the async lookup; a hit records the cache key, book URL and tree URI as the active playback-cache reference and uses the content URI as media URI. The marker's playUrl is retained for source context, with chapter.resourceUrl as fallback.
- AudioPlay preloads the next chapter's remote play URL only when no committed cached URI exists for that next chapter and the book/source identity remains current.
- AudioPlayService converts content:// and existing file:// paths to local MediaItems and releases ExoPlayer/media session on service destruction. Player teardown is separate from AudioCacheService and does not clear persistent audio cache files.
- If playback of a cached item errors, retryAfterCachedPlaybackError records a one-shot cache bypass, removes the matching cache through AudioCacheManager, posts a cache-state event on confirmed removal, and reloads from the remote source. If removal fails, the error is logged and remote playback is still attempted.
- The explicit UI clear action removes only the current chapter's cache and posts a false cache-state event when the manager confirms no matching remnants. Exact direct-call search found no whole-book/all-tree audio cache delete entrypoint. ChapterListFragment scans the current book's committed keys and reconciles events that arrive during the scan; it rejects events for a different book or tree URI. ChapterListAdapter projects audio cache state separately from chapter-body cache filenames.
- No direct audio-cache invalidation/cleanup was found in BookHelp.clearCache, clearInvalidCache, LocalBook.deleteBook, BookSource/RssSource deletion or generic CacheManager/ACache cleanup. Therefore book/source deletion or app-level chapter-cache clearing does not establish deletion of SAF audio files. Orphan retention is possible; no runtime reproduction or product cleanup policy was added.

### Updated result and remaining gaps

- Closed for this slice: pinned audio-cache namespace and identity; staged-write/commit-marker protocol; per-key in-process lock; service FIFO/worker cancellation entrypoints; playback hit/miss/corrupt-cache fallback; TOC cache-state projection; exact discovered explicit deletion and tree-URI-change callers.
- Still open: all-tree/all-book retention/deletion policy; URI permission loss and provider-specific SAF behavior; raw playback URL metadata privacy/redaction; duplicate-title fallback and chapter URL changes; process-death during staging/rename/marker write; delete failure and provider consistency; cancellation/HTTP resource closure; cross-process coordination; exhaustive indirect/reflection caller closure. No test/build/CI/device/runtime/network/live-source execution.
- Scope note: this is an independent audiobook offline-cache audit, not a claim that TTS/audio UI belongs in the Runtime-3.0 source-runtime compatibility surface. Any future inclusion in the runtime closure must be justified by an actual source-runtime dependency/caller, not by the directory name.
- No product/test/Gradle/DB/schema/UI/data changes. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- Next: resume the unfinished Task 026FK DAO/helper closure and dynamic key/alias inventory, or audit another independent cache family only where the current task ledger still identifies it as an open helper/resource dependency. Do not select a provider or start Stage-1.


## ResourceRefresh staged publication and reader/shelf caller reconciliation (2026-11-29)

This slice resumes the registered Task 026FK helper closure. It audits the shared staged chapter-body/image/resource-metadata helper and its reader, shelf-prefetch and manual-cache callers. It does not repeat the earlier saveContent, imageVersions, CacheBook ticket, whole-folder clear or audio/EPUB cache findings. Fixed upstream pin: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`. Direct callers were discovered by exact-name GitHub search and verified against exact pinned blobs; the search remains bounded and does not prove arbitrary reflection/alias/generated invocation.

### Exact pinned source blobs inspected

| Source | Blob SHA | Responsibility |
|---|---|---|
| app/src/main/java/io/legado/app/help/book/ResourceRefresh.kt | e0575685d81c066b6264729fc00758b0425e28d9 | staged body/image fetch, generation check and publication coordinator |
| app/src/main/java/io/legado/app/help/book/ResourceCacheFiles.kt | 7f68b03a2f06d436804e296c736a8c0c49d1b43f | filesystem replacement and compensating rollback |
| app/src/main/java/io/legado/app/help/book/BookHelp.kt | 78e9e82b67145b835678c7aa1111eaf1631b77d2 | content tokens, image versions, resource commit and metadata transaction |
| app/src/main/java/io/legado/app/help/book/ResourceThemeGeneration.kt | d5d52f0c11ee50abb306b9f8d2f44c43b90c33bb | local theme/resource generation and publication gate |
| app/src/main/java/io/legado/app/model/ImageProvider.kt | 570d30f1da7fd8adc2b4aa694fd7abfca7485431 | bitmap and image-size cache invalidation after replacement |
| app/src/main/java/io/legado/app/model/CacheBook.kt | f1c24dc905664b592a04daccc4e09ae6e8578409 | shelf/manual download and reader resource-refresh ownership |
| app/src/main/java/io/legado/app/model/ChapterDownloadState.kt | 45c07eb6030a010819e908f6bcfa3c1253df3ebf | range-scoped resource-refresh intent and ticket lifecycle |
| app/src/main/java/io/legado/app/ui/book/read/ReadBookViewModel.kt | 2aaf3822c05d169e326c0c2073c0e2298151703f | reader range refresh and post-publication reader invalidation |
| app/src/main/java/io/legado/app/ui/book/read/ReadBookActivity.kt | 29d3c6dd3cf75178569416e5e97ec1005d1b1c1b | menu and current-chapter refresh entrypoints |
| app/src/main/java/io/legado/app/ui/main/MainViewModel.kt | feb8d15067c05af068b1db8b55c3bd0063619135 | TOC-refresh-triggered shelf prefetch |
| app/src/main/java/io/legado/app/service/CacheBookService.kt | 44e6df5a7b678c0f1e4f9da5ba938614536eb4f4 | explicit user-requested chapter download service |
| app/src/test/java/io/legado/app/help/book/ResourceCacheFilesTest.kt | 02f7fb1fc6960d5e79db385be64b6e80e57a4aba | filesystem rollback tests present; not executed |
| app/src/androidTest/java/io/legado/app/help/book/ContentReversalCacheTest.kt | 448b4e492a505dd211dfc799e7c6fe6d1ff44ced | resource generation, stale response and cache-owner tests present; not executed |
| app/src/androidTest/java/io/legado/app/ui/book/read/ContentReversalUiTest.kt | 496085c8d9ae975be8f522a977bedee2c5e542d1 | reader resource refresh UI/position/failure tests present; not executed |
| app/src/test/java/io/legado/app/model/ChapterDownloadStateTest.kt | 5bc468f9efddaa5a359f252edd6e991a84f32c0a | queue intent/ticket state tests present; not executed |

### Helper contract and publication sequence

- `refreshBookResources` snapshots a ContentSaveToken for every target chapter, creates a temporary staging directory under that book's `externalFiles/book_cache/<book-folder>`, then fetches each chapter body with `needSave=false`. It derives the required image set from chapter metadata, raw body and processed reader content, fetches/validates each image, and writes bodies/images into staging files.
- Before publication it switches to Main, checks coroutine activity and the caller's `canPublish` predicate, then enters `ResourceThemeGeneration.publish(generation)`. That synchronized gate rejects a request whose captured theme/resource generation is no longer current.
- `ImageProvider.replaceResources` serializes the replacement callback with bitmap-cache readers/invalidation. It first calls the durable replacement, then removes bitmap LRU and image-size entries for `oldImages + newly fetched images`. It does not itself delete old image files that are no longer referenced by the new body.
- `BookHelp.commitResources` validates all chapter save tokens, book URL/folder/index identity and image save-version tokens before mutation. It constructs one replacement set covering chapter body files, obsolete body names, `.reversed` companions, per-chapter `.resources` generation markers and newly fetched image files.
- `replaceResourceFiles` keeps existing targets by renaming them to same-directory `.resource-backup-*.tmp` files, renames staged files into place (or removes targets when the replacement value is null), and only then calls the metadata callback. The callback updates chapter title/image/variable metadata and optional online word counts inside one Room transaction. On a caught Throwable, the helper walks the target map in reverse and tries to delete new targets and restore backups.
- After file replacement and Room metadata callback return, `commitResources` advances chapter save-fence versions and image versions and returns refreshed tokens. The caller's `onPublished` callback then updates download tickets and/or Reader resource state. ResourceRefresh intentionally runs this callback after leaving the theme-generation lock to avoid lock-order inversion and to keep cancellation from splitting accepted file publication from ticket/Reader publication.
- The helper's `finally` calls `staging.deleteRecursively()`; the result is not checked. Successful replacement likewise calls backup `delete()` without checking its Boolean result. Rollback failures are attached as suppressed exceptions, but no durable rollback journal or restart recovery protocol appears in these inspected helpers.

### Direct caller and intent matrix

| Caller | How refresh is requested | Publication callback / boundary |
|---|---|---|
| CacheBook.download (manual queued chapter path) | ChapterDownloadState records range intent; the caller refreshes only when `requestsResourceRefresh(index)` and `BookHelp.resourcesOutdated` are both true | Per-book `resourceRefreshMutex`; `canPublish` requires the same ticket still be current; callback updates ticket/result |
| CacheBook.downloadAwait (reader/read-aloud shared owner path) | Same range intent + outdated-generation predicate; ordinary read without shelf intent stays on cached body/normal WebBook path | Same per-book mutex and current-ticket predicate; callback updates shared ticket and lets waiters receive the accepted content |
| ReadBookViewModel.refreshResources | Reader menu, including current chapter theme mismatch and explicit refresh-resources action; target range is current chapter ± configured preload | Captures theme generation and old image sources; cancels previous refresh; callback invalidates CacheBook tickets, clears active Reader resource chapters and reloads current content if still in range |
| MainViewModel.addDownload | Called after a TOC refresh is persisted only when TocUpdatePolicy is ALLOW_PRE_DOWNLOAD and preDownloadNum > 0; enqueues current chapter through configured preload range with `refreshResources=true` | Work is later consumed by CacheBook.startProcessJob / CacheBook.download |
| CacheBookService.addDownloadData | Explicit service request from user download UI; calls `addDownload(start, end)` with default `refreshResources=false` | Ordinary chapter/body/image cache path; does not by itself request theme-generation refresh |

The exact search for `refreshBookResources` found the declaration, the two CacheBook production call sites, the ReadBookViewModel production call site and the inspected instrumentation-test call sites. `ReadBookActivity` reaches the ViewModel through its resource menu and current-chapter refresh path. The exact `refreshResources=true` search found the shelf TOC-refresh caller; the explicit CacheBookService path uses the default false value.

### Failure, cleanup and cross-layer limits

- The filesystem helper provides compensating rollback for ordinary caught rename/install/metadata exceptions. Its unit test explicitly checks failed replacement and metadata-callback failure restore old body/image/reversed marker and remove a newly added file. This is test-source evidence only; the test was not run in this audit.
- The instrumentation tests contain cases for stale theme generations, body/image fetch failure, book switching, cancellation immediately after accepted publication, stale chapter response rejection and reader position/image preservation. ChapterDownloadState tests cover range-scoped intent, invalidation, replacement tickets and manual intent preservation. These tests were located but not executed.
- Filesystem changes precede the Room transaction. The helper can compensate when the process remains alive and catches the failure, but no cross-filesystem/Room ACID transaction is established. Process death between target backup/rename, Room commit, fence/version advancement or backup cleanup can leave a partially published state; no journal/replay mechanism was found in this slice.
- The staging directory is nested inside the retained per-book cache folder. `clearInvalidCache` only enumerates top-level book-cache directories and deletes a whole folder when its book is absent; for retained books it does not recurse into the folder to sweep abandoned `.resource-refresh-*` staging directories or `.resource-backup-*` files. Normal completion removes staging in finally, but process-death leftovers are not covered by that top-level sweep.
- `oldImages + newImages` invalidates bitmap and image-size memory entries, but durable old image files not present in the new image map are not deleted by this replacement path. Their retention/garbage-collection policy remains open.
- Resource generation is persisted via SharedPreferences `apply()`; `publish` checks the current generation while synchronized, but process-death durability/order relative to cache files and Room metadata is not proven by static inspection.
- CacheBook's ticket invalidation remains separate from producer cancellation. The reader refresh callback invalidates affected chapter tickets after accepted resource publication; the ticket state completes obsolete waiters with null, but this does not itself prove the underlying network producer was cancelled. This reconciles with the earlier CacheBook service lifecycle audit and does not replace it.
- No alias/reflection/generated caller closure or fault-injection/process-restart proof is added. The original 285 helper receiver-qualified hits across 94 files remain not individually reconciled; this is one additional concrete method/caller slice, not a claim that the 285-row set is closed.

### Updated result and remaining blockers

- Closed for this slice: ResourceRefresh helper's staged body/image/metadata publication order; direct reader, shelf and CacheBook callers; the distinction between shelf resource-refresh intent and explicit user cache requests; generation and content/image token checks; bitmap invalidation; caught-error file rollback behavior and its current test coverage.
- Still open: the remaining 285 BookHelp/CacheManager/ACache receiver-qualified rows; arbitrary dynamic key/alias/reflection/generated calls; durable cleanup of orphaned staging/backup files and stale image files; process-death/multiprocess/fault-injection behavior; filesystem rename semantics across supported Android filesystems; SharedPreferences generation durability; typed HostPort ownership contracts.
- No tests/build/CI/device/runtime/network/live-source execution. No product/test/Gradle/DB/schema/UI/data changes. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- Next: close the outstanding `JsExtensions.cacheFile` downloaded-file mapping/file-lifecycle callers and its dynamic CacheManager key, then continue the remaining receiver-qualified helper rows. Do not select a provider or start Stage-1.


## JsExtensions.cacheFile downloaded-file mapping and lifecycle reconciliation (2026-11-29)

**Task 026FK bounded continuation.** Start HEAD: `16110e8e33ab4b2423a6ff1de78e878674f2dfc9`; branch: `integration/legado-upstream-runtime`; fixed upstream: `330e606c4d57e08adc056ff8ab7a4132c784da9a`. This slice is static source/caller audit only. Allowed write scope remains this audit note and the third-category overview; no product, test, Gradle, workflow, database/schema, UI or data changes.

### Exact pinned source blobs

| Source | Blob SHA | Responsibility |
|---|---|---|
| `app/src/main/java/io/legado/app/help/JsExtensions.kt` | `f6808edd2a0d312e8bd13649935dea444cb82581` | cacheFile/importScript/downloadFile/getFile/readTxtFile/deleteFile |
| `app/src/main/java/io/legado/app/help/CacheManager.kt` | `9575697d8ed60c0864aa3fd52d548ba059054205` | Room + memory CacheManager, ACache delegation, WebCacheManager JS facade |
| `app/src/main/java/io/legado/app/utils/FileUtils.kt` | `6cf3255d242c70f0700fcdea83f5c9660d5196c3` | path construction and recursive file deletion |
| `app/src/main/assets/web/help/md/jsHelp.md` | `17f51c144ccfeb33bb228df29f0e5600206a1a98` | documented Java file/cache APIs and WebView cache API |
| `app/src/main/java/io/legado/app/help/webView/WebJsExtensions.kt` | `dd6532396b8f02e37376885aa2c6c1e430af1ad9` | WebView JS bridge dispatch, including downloadFileAwait/readTxtFileAwait |

### cacheFile execution and key identity

- `cacheFile(urlStr)` delegates to `cacheFile(urlStr, 0)`; the two-argument overload computes `key = md5Encode16(urlStr)`, then reads `CacheManager.get(key)`.
- On a missing/blank mapping, or when `getFile(cachePath)` reports that the mapped file does not exist, it calls `downloadFile(urlStr)`, logs the resulting relative path, stores that path with `CacheManager.put(key, path, saveTime)`, and returns `readTxtFile(path)`. A valid existing mapping returns `readTxtFile(cachePath)` without a network request.
- The key is URL-only: no source key, source identity, request headers, Cookie/session identity, or response type is included. However, `downloadFile` creates `AnalyzeUrl(url, source=getSource(), coroutineContext=context)`, so the actual HTTP request can depend on the active source. This creates a source-level cross-source cache-sharing risk when the same URL is requested with different source credentials/headers; no runtime reproduction or proof of an affected real source is claimed.
- The physical filename is also URL-derived (`md5(url)` plus response-derived type/suffix). If the same URL produces a different response type, the metadata key remains the same while the physical extension can change; the prior extension file is not explicitly removed by this mapping flow.

### CacheManager store distinction and TTL

- `CacheManager.put` routes ByteArray values to ACache. Other values, including the downloaded relative path string, become Room `Cache(key,value,deadline)` rows. Non-expiring values are also placed in the memory LRU; expiring values remove the memory entry.
- `CacheManager.get` checks memory first, then the Room row, and returns the row only if deadline is zero or still in the future. The inspected get path does not delete an expired row; startup `CacheDao.clearDeadline` is the separate expiry cleanup already recorded in the prior cache audit.
- `CacheManager.getFile/putFile` are ACache string-file operations, distinct from `cacheFile`'s Room-stored relative path and externalCache downloaded file. `CacheManager.delete(key)` deletes the Room row, memory entry and same-key ACache entry; it does not resolve and delete the externalCache file whose relative path was stored as the Room value.
- Default `cacheFile(url)` uses saveTime=0 and therefore a non-expiring mapping. Explicit saveTime is seconds and applies to the mapping deadline, not an independent filesystem TTL/deletion policy for the downloaded file.

### Downloaded file path and lifecycle

- `downloadFile(url)` uses the active source's AnalyzeUrl, derives the extension from response type or URL suffix, and writes to `FileUtils.getCachePath()/md5(url).<type>`. It deletes the existing target before opening/copying the new response; a copy exception deletes the partial target and is rethrown. The returned value is relative to the cache root.
- `getFile(path)` resolves the relative path under `appCtx.externalCache` (also accepting a leading separator) and rejects paths not equal to or descending from `appCtx.externalCache.parentFile`. `readTxtFile` reads the file using detected or caller-specified charset and returns an empty string when absent.
- `deleteFile(path)` resolves through the same getFile guard and calls `FileUtils.delete(file, true)`; it returns the physical deletion result but does not delete the URL-to-path Room mapping. If a source script deletes a cacheFile result, the next cacheFile call detects the missing file and downloads again, while the stale mapping remains until replaced/expired.
- Conversely, expiry or `CacheManager.delete(md5(url))` removes mapping/cache-store state but does not delete the externalCache downloaded file. Expired mappings and URL-extension changes can therefore leave unreferenced downloaded files. No dedicated cacheFile orphan sweep was found in this bounded caller search.
- The API documentation describes `java.cacheFile(url[,saveTime])`, `java.downloadFile(url)`, `java.readTxtFile(path)` and `java.deleteFile(path)`; the documented usage evaluates the returned text. `importScript(http...)` internally calls cacheFile, while local import uses readTxtFile.

### Caller search and limits

- Exact fixed-pin repository search for `cacheFile(` found the JsExtensions declaration/internal importScript call and the JS help documentation; no additional statically indexed production Kotlin caller was returned. The completion-language method list also advertises cacheFile.
- Exact searches for `downloadFile(` and `deleteFile(` found their JsExtensions declarations, API documentation, and the WebView asynchronous bridge path for downloadFileAwait/readTxtFileAwait. The JS source-rule corpus is external/user-provided and is not enumerable from this repository search; therefore the universe of dynamic rule-script callers remains open.
- `WebCacheManager.delete` is a WebView bridge that delegates to generic `CacheManager.delete`; it is not the same operation as `java.deleteFile(path)`, and neither operation is a demonstrated externalCache file garbage collector for cacheFile artifacts.
- Do not conflate the URL-to-downloaded-path mapping in Room, ACache's own file namespace, WebCacheManager's generic API, chapter-body `book_cache`, or the independent audio cache.

### Updated result and remaining blockers

- Closed for this slice: pinned cacheFile overload and URL key construction; internal importScript caller; downloadFile physical naming/write/delete-on-failure behavior; relative path resolution/security guard; read/delete helper semantics; Room/memory/ACache routing and TTL interaction; statically indexed API/documentation/bridge caller families.
- Confirmed static risks / unresolved behavior: URL-only cache key can share source-dependent responses; mapping expiry/deletion does not remove downloaded externalCache files; deleteFile does not invalidate the mapping; same-URL response-type changes can strand the prior extension file; dynamic third-party book-source JS callers and cache cleanup behavior remain unenumerated. These are source-level observations, not reproduced defects.
- No tests, build, CI, device, runtime, network or live-source execution. No production/test/Gradle/DB/schema/UI/data changes. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- Next: continue the already-open receiver-qualified helper reconciliation and dynamic-key/alias/reflection/generated-call inventory, prioritizing concrete unresolved source-runtime cache invalidation and ownership edges. Do not select a provider or start Stage-1.


## Documentation-commit CI snapshot — cacheFile audit checkpoint (2026-11-29)

- **Exact tested HEAD:** `61336f5c38f9f1f0c7386c50492c3a0610f59f49`; branch `integration/legado-upstream-runtime`. These runs were triggered by the documentation checkpoint commit, not by a production-code change.
- **Android debug build:** run #3828, Run ID `46248251488`, Job ID `141300239063`, job `assemble-debug`, URL https://github.com/xkszds/badcat-legado-client/actions/runs/46248251488. Last inspected: `in_progress`; 10 steps completed successfully; `Run authentic Legado runtime model contract tests` in progress; no failed steps observed; all later steps pending/not yet executed.
- **Pinned upstream Room and model persistence contracts:** workflow run #117, Run ID `46248251489`, Job ID `141300239118`, job `room-model-persistence`, URL https://github.com/xkszds/badcat-legado-client/actions/runs/46248251489. Last inspected: `in_progress`; 11 steps completed successfully; `Run exact pinned Room and RuleData instrumentation probe on API 35` in progress; no failed steps observed; evidence finalization/upload steps pending.
- **HtmlUnit SlotMap API 28 compatibility source PoC:** workflow run #103, Run ID `46248251490`, Job ID `141300239363`, job `slotmap-api28-poc`, URL https://github.com/xkszds/badcat-legado-client/actions/runs/46248251490. Last inspected: `in_progress`; 5 steps completed successfully; `Install Maven and Android SDK packages` in progress; no failed steps observed; source patch, tests and emulator proof not yet executed.
- All three runs have the same exact HEAD above. These are separate workflows with independent run-number sequences; do not confuse #3828, #117 and #103 or merge their coverage.
- **Current conclusion:** pending/in_progress, not passed. No final conclusion, test report, APK, emulator proof or live-source result is available yet. The successful setup/checkout/toolchain steps prove only those setup operations. Continue polling these exact run IDs and inspect final jobs/steps/logs/artifacts; do not transfer any result to a later SHA.
- This is a documentation-only CI status addendum. It does not change the static source-audit result or upgrade Task 026FK acceptance.


## Chapter cache presence and directory-enumeration caller reconciliation (2026-11-29)

This bounded continuation maps `BookHelp.getChapterFiles`, `hasContent` and `hasImageContent` to their exact pinned callers. It remains static source evidence under Task 026FK; no code/test/build/CI changes are included in this slice.

### Exact pinned source blobs

| File | Git blob SHA | Inspected role |
|---|---|---|
| `app/src/main/java/io/legado/app/help/book/BookHelp.kt` | `78e9e82b67145b835678c7aa1111eaf1631b77d2` | directory listing, body-presence and image-presence predicates |
| `app/src/main/java/io/legado/app/ui/book/cache/CacheViewModel.kt` | `2453879c0472eb79abc17fc91f9c897314088bc9` | bookshelf cache-management chapter status projection |
| `app/src/main/java/io/legado/app/help/book/ContentProcessor.kt` | `4afcd448d4d02d121a2160ac1b1768b8bdd2d6ae` | persisted duplicate-title removal cache |
| `app/src/main/java/io/legado/app/ui/book/toc/ChapterListFragment.kt` | `d5849add19ad691dcf0bc0d3b751f1e7aab32d13` | TOC chapter offline indicator and SAVE_CONTENT event update |
| `app/src/main/java/io/legado/app/ui/book/searchContent/SearchContentActivity.kt` | `362a7a3df6b50ed82f42d055d1089d01808f3630` | chapter-content search candidate filtering |
| `app/src/main/java/io/legado/app/model/AutoTaskProtocol.kt` | `a577244d0e88eed65ee2265a6787ccc71e3c8e65` | automated chapter caching postcondition |
| `app/src/main/java/io/legado/app/model/CacheBook.kt` | `f1c24dc905664b592a04daccc4e09ae6e8578409` | batch candidate and image-resource cache decisions |
| `app/src/main/java/io/legado/app/model/ReadManga.kt` | `eeaf776896ffc63f16ff408485d82be308998d28` | manga reader downloaded-chapter projection |
| `app/src/main/java/io/legado/app/model/ReadBook.kt` | `2e83d46de8c4351580f0f65e13fe01310d99f3ee` | text reader downloaded-chapter and batch-prefetch projection |

### Helper semantics

- `getChapterFiles(book)` returns an empty set for local TXT books. For other books it creates the per-book cache directory if necessary, calls `File.list()`, and returns every entry name without filtering by file type or extension. It is a directory snapshot, not a canonical chapter-cache database query.
- `hasContent(book, chapter)` returns true for local TXT and synthetic volume chapters whose URL starts with the title. Otherwise it chooses the current content-save-fence filename when present (falling back to `chapter.getFileName()`) and checks filesystem existence under `book_cache/<book-folder>`. It does not read/parse the body or validate nonzero length.
- `hasImageContent` first requires `hasContent`, then scans the stored body for image sources. Missing image files make the result false. Existing images are checked for raster dimensions; SVG dimensions are accepted through SvgUtils; an image with neither supported size result is deleted and marks the result false. If `getContent` returns null after the initial existence check, the initialized true result is returned; this is recorded as exact source behavior, not a reproduced defect.
- These predicates are derived-cache observations, not DAO facts. A caller's in-memory `downloadedChapters` set or UI cache indicator must not be treated as proof of durable chapter metadata or successful full resource caching.

### Direct caller / ownership matrix

| Helper | Caller | Use and boundary |
|---|---|---|
| `getChapterFiles` | `CacheViewModel.loadCacheFiles` | Lists the directory, then intersects names with DAO chapter rows using `chapter.getFileName()`; volume rows are treated as cached. It stores a per-book in-memory set for the cache-management UI. |
| `getChapterFiles` | `ContentProcessor.upRemoveSameTitle` | Filters listed names ending in `nr` into an in-memory duplicate-title-removal cache. This is a derived marker/file lookup, not a BookChapter row update. |
| `getChapterFiles` | `ChapterListFragment` | Loads filenames off the main thread into the adapter's offline indicator set; subsequent SAVE_CONTENT events add the standard chapter filename. Audio books use a separate audio-cache key path. |
| `getChapterFiles` | `SearchContentActivity.initCacheFileNames` | Loads filenames into an in-memory set; content search skips chapters whose standard chapter filename is absent (except the explicit local-book branch). |
| `hasContent` | `AutoTaskProtocol` | Checks before network fetch and again after `WebBook.getContentAwait`; failure of the second check throws a cache failure. This is a task postcondition, not a transaction joining the body file and task record. |
| `hasContent` | `CacheBook` | Filters batch candidates and updates skip/claim behavior for ordinary body download. It excludes volumes and separately consults `needsResourceRefresh`. |
| `hasContent` | `ReadBook`, `ReadManga` | Projects file existence into in-memory downloaded chapter indexes before deciding whether to fetch; those sets are process-local reader state. |
| `hasImageContent` | `CacheBook` | Determines whether a chapter with existing body content can skip image/resource work, unless resource-generation refresh is required. |
| `hasImageContent` | test callers | Existing BatchContentDownload and cache/resource tests assert behavior; these tests were located but not executed in this audit. |

### Consistency limits and remaining questions

- `getChapterFiles` returns raw directory entry names, while its UI/search callers compare against `chapter.getFileName()`; `hasContent` can use the content-save-fence filename. The inspected `saveContent` path currently writes `chapter.getFileName()` through the fence, but arbitrary legacy files, reversed companions and non-chapter entries remain in the directory listing. No false-positive UI or search result was reproduced.
- TOC and content-search indicators are populated from a directory snapshot and then incrementally updated by SAVE_CONTENT events. The snapshot is not synchronized with concurrent deletes/refreshes; the event path shown adds a filename on save, while delete/refresh invalidation is handled through separate UI paths. Full cross-screen convergence is not proven here.
- `hasContent` is only a presence predicate; it does not validate readable content, freshness, content-save token, image completeness or chapter metadata. `hasImageContent` is stronger but still does not establish a transactional all-resource snapshot.
- `getChapterFiles` creates the directory as a side effect even when called only to inspect cache status. It is not an orphan-file cleanup mechanism and does not identify which entries correspond to live DAO chapters.
- No new tests were run and no runtime behavior was reproduced. No product/test/Gradle/DB/schema/UI/data changes. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- Next: continue the remaining receiver-qualified helper rows, particularly unclosed direct cache deletion/read/export and dynamic-key/alias/reflection/generated paths; keep directory snapshots and in-memory indicators separate from canonical ownership. Do not select a provider or start Stage-1.


## Exact-SHA CI completion reconciliation — documentation checkpoint 61336f5 (2026-11-29)

**Branch HEAD at this audit continuation:** `bba7d20b6c21efdd5da73ed8f676084b424b965e` (latest branch commit inspected before this append). The three previously pending workflows all completed successfully against the same immutable documentation checkpoint SHA `61336f5c38f9f1f0c7386c50492c3a0610f59f49`. This is a documentation-only checkpoint; do not transfer these results to another SHA.

### Run/job identity and actual coverage

| Workflow | Run / Job | Result | Exact evidence / boundary |
|---|---|---|---|
| Android debug build #3828 | Run `46248251488`; Job `141300239063` (`assemble-debug`) | workflow/job success | Exact pin verification; contract tests; authentic Legado model contract tests; generated JS API inventory and pinned source dependency closure; Rhino artifact restore/verify; RuleAnalyzer Android runtime classpath; G2d authentic rule/model source compile probe; third-category app unit suite (fourth-category tests excluded); real API 28 CookieManager + WebView provider / RuleAnalyzer instrumentation; API 35 WebView provider / RuleAnalyzer instrumentation; compiled JVM ABI; Debug APK and DEX class-definition check; live probes. |
| Room/model persistence #117 | Run `46248251489`; Job `141300239118` (`room-model-persistence`) | workflow/job success | Exact pinned upstream Room/RuleData instrumentation probe on API 35, 3 tests; transient minSdk test override only; cleanup verified pinned submodule clean. |
| HtmlUnit SlotMap API 28 PoC #103 | Run `46248251490`; Job `141300239363` (`slotmap-api28-poc`) | workflow/job success | Rebuilt patched HtmlUnit core-js from exact fork source; source concurrency tests; original-vs-patched runtime probes on API 28 and API 35; root third-category unit suite 353 tests, 0 failures/errors/skips; ephemeral source/dependency override removed and worktree cleanup checked. |

#### Android debug build #3828 details

- Run URL: https://github.com/xkszds/badcat-legado-client/actions/runs/46248251488
- Exact APK: `app/build/outputs/apk/debug/app-debug.apk`; 32,024,793 bytes; SHA-256 `a8e38bb6b2e37cd276e36fc619ba7b633b2cc100c137cef6a71896e6b4d634d3`.
- APK DEX verification found the authentic pinned RuleAnalyzer class definition. API 28 provider report identified Chrome 69.0.3497.100; API 35 identified Google WebView 124.0.6367.219. Both API-level provider/RuleAnalyzer steps ultimately succeeded after transient emulator/ADB retries.
- Runtime dependency closure artifact ID `15305221072`; JS ABI inventory `15304589108`; compiled Rhino host surface `15304404892`; RuleAnalyzer runtime classpath `15305082262`; G2d source probe `15305117152`; API 28 instrumentation `15305197328`; API 35 instrumentation `15305580298`; JVM ABI `15305605138`; unit reports `15305217492`; APK artifact `15305029221`; DEX class-definition report `15305450740`.
- Live probes are **external Python/network smoke scripts**, not the Android app or the pinned Legado runtime. Nyasama returned usable results for 3/5 candidates. Feisuzhong Python smoke passed GBK POST search → detail → AJAX TOC page → chapter content. Pinshuzhai Python smoke passed search → detail → TOC (1,650 chapters) → first chapter content. Public-source probing had HTTP 403, 444 and timeout failures among candidates. Reports: general live smoke artifact `15304399285`; Pinshuzhai report `15305276331`. These do not count as Runtime E2E or prove full book-source compatibility.

#### Room/model persistence #117 details

- Run URL: https://github.com/xkszds/badcat-legado-client/actions/runs/46248251489
- Three API 35 instrumentation cases passed:
  1. `roomSqlDefaultsDifferFromKotlinAndDaoDefaults`
  2. `chapterBigVariableUsesFileAtTenThousandAndSupportsObjectRecreationAndDeletion`
  3. `chapterCompositeIdentityAndUniqueIndexUseReplaceSemantics`
- The probe used an in-memory Room database and a CI-only minSdk override; product build files and pinned upstream submodule were left clean. Artifact ID `15304373681`, ZIP SHA-256 `2feda8538380e591bffa76537da49b4f339a5a28715747938c6e70dec468c3cf`.
- This proves only those three bounded persistence contracts. It does not prove all migrations, multi-process behavior, process-death recovery, backup/restore, production schema ownership, or authorize a persistence provider.

#### HtmlUnit SlotMap API 28 PoC #103 details

- Run URL: https://github.com/xkszds/badcat-legado-client/actions/runs/46248251490
- Exact original artifact reproduced the preregistered API 28 VarHandle verifier failure (including `VerifyError` / `NoClassDefFoundError`) and the expected API 35 private-lookup failure. These are the expected negative controls, not unexpected workflow failures.
- Patched artifact rebuilt from the patched fork source passed API 28 runtime (3 instrumentation tests, 0 failures/errors/skips) and API 35 runtime; source-level fork concurrency tests passed. Root app suite: 353 tests, 0 failures, 0 errors, 0 skipped. API 35 patched result was PASS; original failure classification was EXPECTED_PRIVATE_LOOKUP_FAILURE.
- Ephemeral test source, debug probe source, original dependency override and submodule state were removed; cleanup step succeeded. Artifact ID `15305093493`.
- This closes the bounded dependency compatibility PoC only. It is not proof of complete Rhino/Legado Java ABI or complete Runtime Stage-1.

### Layered CI conclusion

- All 3 workflow runs and their single jobs concluded success; the exact job logs and artifact indexes were inspected.
- Android debug build, bounded unit/contract tests, API 28/35 instrumentation, APK packaging/DEX identity, Room contracts and patched SlotMap PoC passed on the exact SHA.
- The two fixed-site live smoke paths passed only as external Python HTTP/HTML scripts. Nyasama was partial (3/5); public-source probes were mixed. No Android Runtime-driven source execution, login/Cookie rule lifecycle or broad source corpus E2E was established by those Python scripts.
- No CI result upgrades Task 026FK acceptance, Stage-0 GO, Stage-1 GO, Task 027 authorization or full pinned compatibility. No CI was run on the later docs-only branch HEAD `bba7d20...`.

## BookHelp chapter cache delete/read/export helper closure (2026-11-29)

This continuation closes a further receiver-qualified subset of Task 026FK. It is pinned static source/caller analysis only; no test/build/runtime execution or production changes.

### Exact pinned blobs inspected

| File | Blob SHA | Role |
|---|---|---|
| `app/src/main/java/io/legado/app/help/book/BookHelp.kt` | `78e9e82b67145b835678c7aa1111eaf1631b77d2` | clearCache, clearInvalidCache, updateCacheFolder, getContent/readContent, delContent, image file helpers |
| `app/src/main/java/io/legado/app/model/ImageProvider.kt` | `570d30f1da7fd8adc2b4aa694fd7abfca7485431` | image bitmap/size-cache invalidation and delImage caller |
| `app/src/main/java/io/legado/app/model/CacheBook.kt` | `f1c24dc905664b592a04daccc4e09ae6e8578409` | body/resource cache decisions and invalidation |
| `app/src/main/java/io/legado/app/model/ReadBook.kt` | `2e83d46de8c4351580f0f65e13fe01310d99f3ee` | reader body reads and downloaded-chapter projection |
| `app/src/main/java/io/legado/app/model/ReadManga.kt` | `eeaf776896ffc63f16ff408485d82be308998d28` | manga body reads and downloaded-chapter projection |
| `app/src/main/java/io/legado/app/model/webBook/WebBook.kt` | `d7a924c2d687bc99d6e25099cefacc9d920e1386` | token-aware body read and network save flow |
| `app/src/main/java/io/legado/app/service/ExportBookService.kt` | `e5a4b96b69ab1e902705be31d0c5b5701f6574ad` | TXT/PDF export body and image reads |
| `app/src/main/java/io/legado/app/api/controller/BookController.kt` | `7e4755c255b4aaca0f540ec3591f092280dc4392` | API body read and ContentProcessor projection |
| `app/src/main/java/io/legado/app/service/BaseReadAloudService.kt` | `8ee89f2024614c8274c9fe4d935ed2f61f1ed95e` | read-aloud body read and fallback download |
| `app/src/main/java/io/legado/app/ui/book/read/ReadBookViewModel.kt` | `2aaf3822c05d169e326c0c2073c0e2298151703f` | per-chapter, range and all-content refresh |
| `app/src/main/java/io/legado/app/ui/book/manga/ReadMangaViewModel.kt` | `4bc94bae4d241218f778eeaccee4b87d62be439e` | manga current-chapter refresh and image export |
| `app/src/main/java/io/legado/app/ui/book/read/ContentEditDialog.kt` | `6b15cd0ced819ef6ee250ed0aa11533f57bd10b0` | edit/reset/read caller |
| `app/src/main/java/io/legado/app/ui/book/read/ReadBookActivity.kt` | `29d3c6dd3cf75178569416e5e97ec1005d1b1c1b` | purchase-triggered body refresh caller |
| `app/src/main/java/io/legado/app/ui/book/searchContent/SearchContentViewModel.kt` | `955d7f8ce0bf7953d22f91fbdc01507c760f0cf6` | search reads chapter body |
| `app/src/main/java/io/legado/app/ui/book/changesource/ChangeBookSourceViewModel.kt` | `fa54127de1365b405363f14f64b4d4c8a5a3f296` | candidate-source chapter content projection |
| `app/src/main/java/io/legado/app/ui/config/ConfigViewModel.kt` | `fa6372c2d070a0a59790d08541dc35a3b37a652d` | global cache clear |
| `app/src/main/java/io/legado/app/model/localBook/LocalBook.kt` | `05054759f908c1af8ddec6163b7556f46bc9e0b8` | local-book deletion/cache clear |
| `app/src/main/java/io/legado/app/ui/book/info/BookInfoViewModel.kt` | `eb0b5853a7e880eb62e33ea1cca4210262adbbb0` | per-book cache clear and reader projection reset |
| `app/src/main/java/io/legado/app/ui/book/manage/BookshelfManageViewModel.kt` | `209075e87a4c999018c8bd308fa0be2f7154a99e` | batch cache clear |
| `app/src/main/java/io/legado/app/App.kt` | `71b83735b9a41fe0a459fee3a2175fa7518215b8` | startup invalid-cache cleanup caller |
| `app/src/main/java/io/legado/app/ui/main/MainActivity.kt` | `d708dd549c94f879ffee4fed71db23126da370b1` | activity-destroy invalid-cache cleanup caller |

### Helper semantics and receiver-qualified caller matrix

- `delContent(book, chapter)` computes the current content-save-fence filename (falling back to `chapter.getFileName()`), then executes a `contentSaveFence.replace(contentSaveKey(...), fileName)` operation. Inside the fence it deletes the chapter body file and its `.reversed` companion. It does **not** delete the BookChapter DAO row, update chapter metadata, delete image files, or post a generic delete event.
- Direct production callers found by exact pinned search:
  - `ReadBookViewModel.refreshContentDur`: delContent + `CacheBook.invalidateChapters` + clear reader resource-chapter projection + reload.
  - `ReadBookViewModel.refreshContentAfter`: deletes the selected chapter range, then invalidates the same CacheBook range and reloads.
  - `ReadMangaViewModel.refreshContentDur`: deletes the current body and calls `openChapter`; no adjacent explicit `CacheBook.invalidateChapters` call appears in this method (whether openChapter transitively reconciles state remains unclosed).
  - `ContentEditDialog` reset flow: deletes the selected body before re-fetch/re-edit handling.
  - `ReadBookActivity` purchase-success flow: deletes the chapter body and reloads chapter list; no adjacent explicit CacheBook invalidation in the matched block.
- `clearCache(book)` recursively deletes the entire per-book cache folder; global `clearCache()` recursively deletes the entire book-cache root. Neither helper itself updates DAO rows or explicitly invalidates content-save-fence tokens / CacheBook in-memory state.
- Per-book clear production caller families: local-book deletion; book-info manual cache clear (also clears the current reader's text-chapter projection); reader “refresh all content”; bookshelf batch cache clear. EPUB/MOBI TOC update also clears the book folder before clearing the local parser cache. Global clear is invoked by ConfigViewModel and additionally deletes app cacheDir.
- `clearInvalidCache()` runs on IO using a DAO cleanup snapshot. It deletes cache folders whose folder names are absent from the surviving-book snapshot, removes stale EPUB extraction folders, prunes manga image files outside the configured retained/pre-download chapter window, and removes temp/share-export files. It is called from App startup cleanup and MainActivity destruction. This is orphan cleanup based on a snapshot, not per-chapter transactionality.
- `updateCacheFolder(oldBook,newBook)` moves the whole old folder to the new folder when derived folder names differ. Pinned direct callers include ReadBook/ReadManga source/TOC replacement paths, BookInfo metadata/source update, BookInfoEdit save, and MainViewModel persisted TOC update. The move itself is not a DAO transaction and this audit has not established rollback/recovery if a process stops between owner update and folder move.
- `getContent(book,chapter)` uses the current fence filename or canonical chapter filename and delegates to an exclusive read. The token overload checks book URL, chapter index, folder name and current token before reading. For local EPUB, a cache miss may materialize parsed local content back to the chapter cache under the token fence.
- Current direct read caller families include CacheBook/WebBook network/cache paths; ReadBook and ReadManga readers; ContentEditDialog and SearchContentViewModel; BookController API projection; ExportBookService TXT/PDF content and image export; BaseReadAloudService; and ChangeBookSourceViewModel source-comparison length projection. These are not all equivalent owners: export/API/search/speech are readers/projections, not canonical body writers.
- `delImage(book,src)` increments the image-save version and deletes the physical file. The direct production caller found is `ImageProvider.clearImage`, which also removes the bitmap LRU and BitmapUtils image-size cache entries. Resource replacement uses ImageProvider cache invalidation separately.
- `clearInvalidCache` and `clearCache(book)` are filesystem ownership/cleanup operations, while BookChapter DAO and reader downloaded-index sets are separate state domains. Do not model a directory deletion as a DAO deletion or a cache projection update.

### Unresolved consistency questions / non-claims

- Whole-folder `clearCache(book)` does not itself take the per-chapter content-save fence. Some callers reset reader state or subsequently reload; the inspected `ReadBookViewModel.refreshContentAll` block does not show an adjacent explicit `CacheBook.invalidateChapters`. A late in-flight save or stale in-memory claim is a candidate race to trace, **not a reproduced defect**.
- The `delContent` helper fences body deletion, but caller-side projection invalidation is not uniform in the directly matched blocks. Manga `openChapter` and purchase-triggered TOC reload may reconcile transitively; this needs a targeted call-graph/test proof before any defect claim.
- Image files can be shared by multiple chapter bodies through URL-derived names, so `delContent` deliberately cannot be equated with deleting all images referenced by the removed body. The current audit did not prove a full reference-counted image ownership scheme.
- `clearInvalidCache` uses a snapshot of live book folders. Concurrent book insert/rename/delete while cleanup runs, startup-vs-destroy duplicate invocation, and recovery after interrupted folder move remain runtime/fault-injection questions.
- Search results are static repository-indexed matches at the fixed pin. Dynamic JS calls, reflection, generated bridges and third-party source scripts are not enumerable from this search; do not claim global caller closure.
- No tests were run in this slice; the three CI results above belong to exact SHA `61336f5...` and do not validate these static findings on a later branch HEAD. No source/test/Gradle/DB/schema/UI/data change. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- Next: trace CacheBook invalidation and reader-open call paths for the non-uniform delContent/clearCache callers; then continue remaining DAO/helper import/export and dynamic-key/alias/reflection/generated caller inventory. App.kt and MainActivity cleanup caller blob identities are now captured above. Do not select a provider or start Stage-1.


## CacheBook invalidation and reader refresh path follow-up (2026-11-29)

### Exact pinned coordinator source

- `app/src/main/java/io/legado/app/model/ChapterDownloadState.kt` — blob SHA `45c07eb6030a010819e908f6bcfa3c1253df3ebf`.
- `app/src/main/java/io/legado/app/model/CacheBook.kt` — blob SHA `f1c24dc905664b592a04daccc4e09ae6e8578409`.
- `app/src/main/java/io/legado/app/model/ReadBook.kt` — blob SHA `2e83d46de8c4351580f0f65e13fe01310d99f3ee`.
- `app/src/main/java/io/legado/app/model/ReadManga.kt` — blob SHA `eeaf776896ffc63f16ff408485d82be308998d28`.

### Coordinator and reader-state semantics

- `CacheBook.invalidateChapters(bookUrl,indexes)` delegates only to the currently registered `CacheBookModel.downloads.invalidate(indexes)`. `ChapterDownloadState.invalidate` removes each running ticket, removes batch fallback, re-queues a ticket only when it had an explicit manual request, then completes the obsolete ticket result with null. A late `finish(ticket,...)` cannot finish/remove a newer ticket because it checks object identity against the current running ticket.
- The invalidation method does not itself cancel the underlying network coroutine. For refresh paths that also call `BookHelp.delContent`, the per-chapter content-save fence advances/replaces the file generation so a stale response cannot publish its body through the old token. The reader then retries against a new ticket/token.
- `ReadBook.clearResourceChapters(indexes)` is stronger than `clearTextChapter()`: it cancels pre-download and matching chapter loading jobs, removes matching indexes from `loadingChapters`, `downloadedChapters`, and `downloadFailChapters`, invalidates text layout/highlight state, and clears matching prev/current/next chapter objects.
- `ReadBook.clearTextChapter()` only cancels expired loading jobs and clears pending jump/highlight/PDF state plus prev/current/next text chapter objects. It does not clear the process-local downloaded-index sets.
- `ReadBook.loadContent(index)` reads `BookHelp.getContent` first; on a miss it invokes the reader download path, which obtains a content-save token and uses CacheBook/WebBook for online sources. Prefetch consults `downloadedChapters` and filesystem presence, so those process-local sets are not interchangeable with durable cache files.
- `ReadManga.loadContent(index)` likewise reads BookHelp directly and falls back to its manga download path. `ReadMangaViewModel.refreshContentDur` calls delContent then openChapter; the chapter read re-checks the physical body file. Its adjacent method does not explicitly call CacheBook.invalidateChapters.

### Refresh-path reconciliation

| Entry path | Disk action | Reader projection action | CacheBook ticket action | Static result |
|---|---|---|---|---|
| ReadBook per-chapter refresh | `delContent` (fenced) | `clearResourceChapters(index)` | `invalidateChapters(index)` | Explicitly invalidates file generation, reader state and ticket |
| ReadBook refresh-after range | `delContent` per chapter (fenced) | `clearResourceChapters(range)` | `invalidateChapters(range)` | Explicit range invalidation |
| ReadBook refresh-all | `clearCache(book)` (folder delete, no per-chapter fence) | Activity calls `clearTextChapter()`; ViewModel reloads current/adjacent chapters | No adjacent `invalidateChapters` found | Whole-folder delete is not equivalent to per-chapter fenced refresh |
| BookInfo manual clear | `clearCache(book)` | `clearTextChapter()` only for currently read book | No adjacent `invalidateChapters` found | Disk and process-local downloaded-index state are not shown to be synchronized |
| Manga current-chapter refresh | `delContent` (fenced) | `openChapter` clears manga chapter objects and reloads current | No adjacent `CacheBook.invalidateChapters` in this method | Body fence protects old save; cross-coordinator/background ticket interaction remains unproven |
| Purchase-success body refresh | `delContent` (fenced) | Reloads chapter list | No adjacent explicit ticket invalidation in matched block | Old content token is fenced; whether TOC reload also resets ticket state remains open |

### Falsifiable risk, not a defect claim

- Whole-folder `clearCache(book)` does not advance each chapter's `ContentSaveToken`, unlike `delContent`. The refresh-all path can therefore overlap a network response that began before the directory deletion. The same token may still be current when that response later calls the normal save path; a pending CacheBook ticket is also not explicitly invalidated in the inspected refresh-all / BookInfo clear blocks. This is a source-level candidate for stale-response repopulation or reuse, **not runtime-reproduced**.
- Those whole-folder clear paths call `clearTextChapter`, not `clearResourceChapters`; the latter is what removes indexes from ReadBook's in-memory `downloadedChapters` set. A subsequent prefetch may therefore consult stale in-memory indexes after a full disk clear. Whether the user-visible flow schedules prefetch in a way that exposes this is not established.
- The exact static proof for the stronger per-chapter path is present: `delContent` changes the fence, and the existing ContentReversalCache tests exercise stale-response rejection around per-chapter refresh. No equivalent in-flight refresh-all/BookInfo-clear test was found in this bounded search; tests were not run here.
- Do not “fix” by blindly invalidating all CacheBook state: preserve explicit manual cache requests and resource-refresh intent semantics in `ChapterDownloadState.invalidate`; any correction needs a dedicated task, race test and proof of manual-queue behavior.
- No source/test/Gradle/DB/schema/UI/data changes and no tests executed in this follow-up. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- Next: trace export/backup/import paths for Book/BookChapter/ReadRecord/Bookmark identity and delete/replace semantics; then close dynamic-key/alias/reflection/generated caller inventory and remaining transaction ownership rows. Do not select a provider or start Stage-1.


## Backup/restore and export/import identity closure — Book / BookChapter / Bookmark / ReadRecord (2026-11-29)

### Bounded continuation registration

- **Parent task:** Task 026FK — Runtime-3.0 pinned DAO/helper caller closure.
- **Start Badcat HEAD:** `5128b5e7024ecd396503aa548b6ec4da281b1486`; branch `integration/legado-upstream-runtime`; fixed Legado pin `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** trace the pinned backup/restore and reader-provider/export boundaries for Book, BookChapter, Bookmark and ReadRecord identities, destructive/merge semantics and host-side counterparts; explicitly separate product favorites from upstream Book/Chapter entities.
- **Allowed writes:** this Task 026FK audit note and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md` only. Upstream and host source/test reads are evidence gathering.
- **Exclusions:** no production/test/fixture/Gradle/module/dependency/workflow/DB/schema/catalog format/UI/Reader/data changes; no import/export mutation, test/build/CI/device/runtime/network/live-source execution; no provider choice, schema freeze, Stage-1 or Task 027 authorization.
- **Acceptance for this slice:** exact pinned source/blob identities; backup file selection and entity inclusion/exclusion; Book/BookChapter/Bookmark/ReadRecord identity and cascade/merge rules; restore write ordering and transaction boundary; exact host owner/export paths; confirmed facts vs unverified behavior.

### Exact pinned upstream source blobs

| File | Blob SHA | Inspected boundary |
|---|---|---|
| `app/src/main/java/io/legado/app/help/storage/Backup.kt` | `174a721b30ea2e52d9cdd4fe01f4cc0bb4a8e7f8` | selected files and backup serialization |
| `app/src/main/java/io/legado/app/help/storage/BackupConfig.kt` | `2b63f5e0725114a859af203721e62de6061ece3a` | user-selectable backup content domains |
| `app/src/main/java/io/legado/app/help/storage/Restore.kt` | `bc41f8d8b01d07232c039c7fab1dc3593e66986b` | restore order, identity normalization and DAO writes |
| `app/src/main/java/io/legado/app/data/dao/BookDao.kt` | `1bbdd64cfe9ee60254837aef795a2063125cea82` | Book delete/replace/memo ownership |
| `app/src/main/java/io/legado/app/data/dao/BookChapterDao.kt` | `91c812847908e637343613d7ef43248611efd3e9` | chapter replace/delete APIs |
| `app/src/main/java/io/legado/app/data/dao/BookmarkDao.kt` | `be19d56f2c0a7a5245573c146bfd359a78970747` | bookmark insert/update/delete and rename |
| `app/src/main/java/io/legado/app/data/dao/ReadRecordDao.kt` | `5a34a0ec5f491cb3208ec351d5c2300f00862d04` | physical identity, merge, delete and rename |
| `app/src/main/java/io/legado/app/data/entities/Book.kt` | `05024a6c71404eb49c23cd1df0482df365bc63fe` | Book primary key and delete snapshot |
| `app/src/main/java/io/legado/app/data/entities/BookChapter.kt` | `9798267c77c9e14d0a673a822930491cd6e44cc1` | composite chapter identity and FK cascade |
| `app/src/main/java/io/legado/app/data/entities/Bookmark.kt` | `1093970423bc64d7405a142a75befd23c09ec163` | time-keyed chapter-position annotation |
| `app/src/main/java/io/legado/app/data/entities/ReadRecord.kt` | `961637a9da8cf1197afe1c53a76dd9a4da02ba1d` | per-device history identity and snapshot |
| `app/src/main/java/io/legado/app/data/entities/ReadRecordMerge.kt` | `b36c3190887e97bbf06286a9911d84920c6ead8a` | restore merge semantics |
| `app/src/androidTest/java/io/legado/app/ui/about/ReadRecordHistoryTest.kt` | `8c17216e92f7c23975ce160382650ddadf531225` | history/metadata sync and restore integration coverage (not run here) |
| `app/src/test/java/io/legado/app/data/entities/ReadRecordMergeTest.kt` | `b1b88c048e20841c0c33105b68d2f62ead2b1909` | duration/snapshot merge contracts (not run here) |
| `app/src/test/java/io/legado/app/data/entities/ReadRecordMetadataTest.kt` | `28919420cadf144daaeeee397219ff431d6cb00e` | old-backup metadata preservation (not run here) |

### Pinned backup selection and entity coverage

- The backup content switches are independent domains: bookshelf, annotations, sources, rules, history, covers, settings, cookies and source runtime variables. Selected bookshelf files include `bookshelf.json`, `bookGroup.json`, `bookMemo.json`; annotation files include `bookmark.json`, `highlight.json`, `highlightRule.json`; history includes `readRecord.json` and `searchHistory.json`.
- Bookshelf export serializes all `BookDao.all` rows (with selected persisted-cover field and LAN-transfer variable redaction) plus memos. It does **not** serialize BookChapter rows or a chapter TOC file. The selected file list and inspected backup writer contain no chapter entity file; chapter rows are therefore not restored from this backup path and must be rebuilt/refetched through their normal TOC path.
- Annotation backup serializes `BookmarkDao.all`; history backup serializes `ReadRecordDao.all` through `prepareReadRecordBackup`, optionally carrying local cover assets. These are separate selectable domains; there is no single transaction that snapshots Book, BookChapter, Bookmark and ReadRecord together.
- The backup code snapshots Books and memos together inside one Room transaction, but then writes the JSON domains separately. Bookmark and ReadRecord reads occur outside that Book/memo snapshot transaction. The backup/restore mutex serializes Backup/Restore entry points within the process; it does not make all database/file domains one atomic snapshot.
- ReaderProvider exposes BookController bookshelf/content/TOC APIs and BookSourceController operations, but it is not the backup archive mechanism and does not supply a complete Book/BookChapter/Bookmark/ReadRecord export format.

### Pinned identity and ownership matrix

| Domain | Pinned identity / relationship | Export/restore behavior |
|---|---|---|
| Book | `bookUrl` primary key; unique secondary `(name,author)` index | bookshelf JSON upserts by bookUrl; existing rows update, with insert fallback on SQLite uniqueness conflict; new rows inserted afterward |
| BookChapter | composite primary key `(url,bookUrl)`; unique `(bookUrl,index)`; FK to Book with `ON DELETE CASCADE` | not included in bookshelf backup; normal TOC fetch/rebuild writes chapters; DAO exposes insert REPLACE, update, delete-by-book |
| Bookmark | `time` primary key; non-unique index `(bookName,bookAuthor)`; no Book FK and no source/bookUrl/chapterUrl fields | all bookmark rows exported in annotation JSON and restored by insert(REPLACE); restore does not filter them against `restoredBookUrls` |
| ReadRecord | composite physical key `(deviceId,bookName,author)`; display metadata is separate from physical identity | history JSON restored row-by-row; blank legacy deviceId maps to current androidId; merge keyed by the physical identity and performed in a transaction per row |

- Book deletion first calls `saveReadRecordSnapshot()` and then `BookDao.delete`; BookDao transaction deletes its memo and Book row. BookChapter FK cascade removes chapter rows. ReadRecord intentionally remains as a displayable history snapshot after the Book row is gone. Bookmark has no FK cascade and is not deleted by BookDao.delete.
- BookDao.replace is transactional: preserves the stored custom/persisted cover and ReadConfig, deletes the old Book row and inserts the replacement; if bookUrl changes it copies the newer memo and deletes the old memo. The inspected method does not itself migrate BookChapter rows or rewrite Bookmark/ReadRecord physical keys. Do not infer those related transitions from the Book replacement alone.
- Bookmark metadata rename is a separate explicit DAO update by old bookName/bookAuthor. It is not keyed by bookUrl. Bookmark insertion uses REPLACE on its time key; import is additive/replace-by-time rather than a full-table replacement.
- ReadRecord restore merges only rows with exactly matching deviceId/bookName/author. For the local device, duration uses max(current,incoming), lastRead uses max, chapter snapshot follows the newer usable snapshot, cover falls back to the other row, resolvedAuthor is retained, and edited display metadata is preserved. For remote devices incoming duration replaces current duration under the established rule. Legacy blank deviceId is normalized to the local device before lookup/merge.
- ReadRecord DAO insert groups incoming records by (bookName,author,resolvedAuthor-for-blank-author), selects latest metadata, inserts REPLACE rows and reapplies physical display metadata in one transaction. Rename and unknown-author resolution are also transactional. This is a substantially richer model than one “last-read item per book” preference record.

### Restore ordering and atomicity boundary

- Restore reads/validates some encrypted cookie/source-cache inputs first, then restores bookshelf Books, then BookMemo filtered to the restored Book URLs, then Bookmark rows, highlights/rules/groups/sources, and later ReadRecord rows. Restored Book URLs are used for memo filtering, but the observed Bookmark restore call inserts the full bookmark array without filtering by restored Book membership.
- Each ReadRecord is normalized, cover paths remapped, current row fetched by exact physical key, merged and inserted inside an individual Room transaction. The overall restore is not a single Room transaction across Book, memo, Bookmark, ReadRecord, sources, preferences, external files and caches; partial restore is possible if a later stage fails.
- The Android integration test includes legacy blank-deviceId ReadRecord restore and Book metadata rename choices; the unit tests cover local duration max, newer snapshot selection, legacy metadata preservation, distinct author/device/name isolation, and old-backup idempotence. These test sources were inspected, not executed in this slice.
- Static limits: BookChapter TOC and chapter cache content are not present in the inspected bookshelf archive writer; there is no proof that restoring Book rows alone reconstructs the old chapter cache. Bookmark restore can retain bookmarks even when the corresponding Book was omitted/ignored from the restore set. This is a static consequence of the observed unfiltered insertion, not a runtime-reproduced defect.

### Badcat host counterpart and non-isomorphic state

Exact host blobs at Badcat branch HEAD `5128b5e7024ecd396503aa548b6ec4da281b1486`:

| File | Blob SHA | Responsibility |
|---|---|---|
| `app/src/main/java/app/badcat/client/BadcatReadingStateRepository.kt` | `916465a757f4430bd17975b4986c352c07d6d413` | SharedPreferences reading progress, bookmark and latest-history state |
| `app/src/main/java/app/badcat/client/FavoritesActivity.kt` | `f541e0338f74605e2e86cddaf7b6411b03433ee1` | sourceId+bookUrl favorite owner and folder model |
| `app/src/main/java/app/badcat/client/FavoriteSyncActivity.kt` | `b3c76389ee275021ffda88209e4d2936b72fd235` | favorites-only JSON export/import |
| `app/src/main/java/app/badcat/client/ReadingHistoryActivity.kt` | `afdb5dbf6d04a11f8005610ee14375fbe0c0c9bb` | UI projection over the latest per-book history record |
| `app/src/test/kotlin/app/badcat/client/BadcatReadingStateRepositoryTest.kt` | `cee7fddaaf4a80966dcb2195b48770782977656a` | host SharedPreferences persistence/identity tests (not run here) |

- The current host tree has no Book/BookChapter DAO or backup/restore archive implementation. Its durable book-level favorite records live in SharedPreferences as `FavoriteBook(sourceId,bookUrl,...)`; chapter catalog is fetched through the engine and is not persisted as an upstream BookChapter entity.
- Host `FavoriteSyncActivity` exports/imports **favorites and folders only** (`badcat-favorites`, version 1). It replaces the entire local favorite/folder lists with the imported set; it is not a merge and does not export reading history, bookmarks, last-chapter progress, chapter-scroll positions, Book/BookChapter models, TOC or chapter bodies. Export omits `FavoriteBook.status`, so status is not round-tripped by this file format.
- Host bookmark identity is the triple `(sourceId,bookUrl,chapterUrl)`, encoded into separate SharedPreferences keys; it stores one scrollY position plus book/chapter display labels and savedAt per chapter identity. The pinned Bookmark is a time-keyed list of annotations with chapterIndex/chapterPos/bookText/content and no sourceId/bookUrl/chapterUrl. These models are not losslessly interchangeable: one is a chapter-scroll marker, the other supports multiple positional/text annotations.
- Host history is a JSON array upserted to one latest chapter per `(sourceId,bookUrl)`; it stores source identity and chapter URL/title/time. Pinned ReadRecord is a per-device accumulated-duration/history snapshot keyed by (deviceId,bookName,author), supports multiple device rows, author-resolution/display metadata and historical duration merging. Host latest-history cannot be treated as an equivalent ReadRecord without a deliberate mapping/loss policy.
- Host last-chapter URL, per-chapter scroll position, bookmark keys and history JSON are separate SharedPreferences writes; they are not one transaction. The existing host tests cover repository recreation, identity isolation, bookmark companion-key deletion and history upsert/clear behavior, but no test here proves cross-store atomicity or backup/restore.
- `FileBookSourceCatalog.exportJson()` exports only the source descriptor catalog. It is not a user-data backup and does not bridge these data domains.

### Closed facts, remaining unknowns and conclusion

- **Closed in this slice:** pinned backup file/domain selection; Book and BookChapter identity/FK; Bookmark and ReadRecord physical identities; restore order and per-row transaction boundaries; Book deletion snapshot/cascade behavior; host favorites-only export/import and host reading-state identity differences.
- **Static risks / not reproduced:** restore may add orphan Bookmark rows when Books are skipped/not included; a partial failure can leave some restored domains updated and others unchanged; favorites import is destructive replace-all and its exported representation omits status; host reading state has no archive export/restore. No data was imported or mutated.
- **Not closed:** backup consistency under concurrent readers/writers; process-death during restore; cover/media remap failure recovery; chapter TOC/cache rebuild after Book-only restore; cross-store transaction/restart semantics; dynamic/reflective/generated callers; full host-to-upstream ReadRecord/Bookmark mapping and any explicit policy for unsupported annotation fields.
- **No tests/build/CI/device/runtime/network/live-source execution.** No production/test/Gradle/DB/schema/catalog/UI/Reader/data changes. This is static source evidence only; tests were located but not run.
- Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- **Next:** continue the registered dynamic-key/alias/reflection/generated caller inventory and remaining DAO/helper ownership rows; do not choose a persistence provider, change user data, or start Stage-1.


## Dynamic cache-key / Java reflection / generated WebView bridge census (2026-11-29)

### Bounded continuation registration

- Parent task: Task 026FK; start Badcat HEAD: 50ccf8033adddd9d4aa79dfa25f3f867d0769014; fixed Legado pin unchanged.
- Goal: classify dynamic ACache/CacheManager key families and distinguish actual runtime dispatch/reflection/generated bridge sites from UI/framework reflection and test-only reflection.
- Allowed writes: this audit note and the third-category overview only. Static GitHub search/fetch only; no execution.
- Acceptance: exact pinned declarations and host snapshot; classify discovered dynamic dispatch sites and reflection; preserve explicit unknowns for user-supplied source JS and generated bytecode reachability.

### Exact pinned source blobs

| File | Blob SHA | Finding |
|---|---|---|
| app/src/main/java/io/legado/app/help/webView/WebJsExtensions.kt | dd6532396b8f02e37376885aa2c6c1e430af1ad9 | generated random JS aliases and string-dispatched async bridge |
| modules/rhino/src/main/java/com/script/rhino/RhinoWrapFactory.kt | 4a3d8c30329664e725cb64ae89a88a5dfe4ebc6a | refuses Java-object wrapping when class shutter says invisible |
| modules/rhino/src/main/java/com/script/rhino/RhinoClassShutter.kt | e9033fa47753038751191926a4f898bf5680c05b | protected class/package matcher |
| app/src/main/java/io/legado/app/utils/FileDocExtensions.kt | b0bc9f2765bc98cf4d39aa8da68c49623497b4fd | SAF TreeDocumentFile constructor reflection |
| app/src/main/java/io/legado/app/utils/MenuExtensions.kt | a4e550b9b6e9292fc5dbb89d47e577838caa9420 | AndroidX menu implementation reflection |
| app/src/main/java/io/legado/app/App.kt | 71b83735b9a41fe0a459fee3a2175fa7518215b8 | optional GMS provider installer reflection and Rhino registration |
| Host legado-rhino/src/main/java/com/script/rhino/RhinoClassShutter.kt | e9033fa47753038751191926a4f898bf5680c05b | same pinned class-shutter blob in host module |
| Host legado-rhino/src/main/java/com/script/rhino/RhinoWrapFactory.kt | 4a3d8c30329664e725cb64ae89a88a5dfe4ebc6a | same pinned wrap-factory blob in host module |
| Host app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt | 879d6ed978894b16271cf5207348176fd040eda7 | host source runtime boundary and explicit reflection/Android API exclusion |

### Dynamic key and dispatch classification

- Existing §24.53 / §24.27.457 already records known dynamic key families: BaseSource loginHeader_<getKey>, userInfo_<getKey>, sourceVariable_<getKey>, v_<getKey>_<userKey>; InfoMap infoMap_<sourceUrl>; cacheFile MD5(URL); explore MD5(source URL + explore URL); video position URL key; RSS image ratio URL key; WebView request IDs; and the named explore, rssSortUrl, shareJs ACache roots. This search did not establish another named ACache folder beyond those already recorded.
- Generic source JS cache APIs accept caller-supplied arbitrary keys, so statically listing all future/user-authored strings is impossible from the checked-in repository. The keyspace is shared rather than automatically namespaced by source; this is already recorded as a cross-owner collision risk, not a new runtime finding.
- WebJsExtensions.request(funName, jsParam, id) is a real dynamic string-dispatch boundary. It is not reflection: the implementation uses an explicit when(funName) allow-list for run, ajaxAwait, connectAwait, getAwait, headAwait, postAwait, webViewAwait, webViewGetSourceAwait, crypto/sign helpers, downloadFileAwait, readTxtFileAwait, importScriptAwait and getStringAwait; unknown names fail with error funName. Arguments are projected into a fixed six-slot array. Completion is returned through CacheManager's memory store and a generated callback name.
- The same WebJsExtensions class creates per-process randomized JS identifiers for java, cache, source, URL and callback symbols, injects them into WebView JS, then deletes the temporary window properties. This is generated aliasing, not generated JVM methods. It is a bridge surface whose public aliases are not stable literals.
- Rhino class access is guarded by RhinoClassShutter: protected names include Class/ClassLoader/Runtime/ProcessBuilder/File and other sensitive Android/runtime classes; package blocks include java.lang.reflect, java.lang.invoke, Room/SQLite/DAO and internal runtime packages. RhinoWrapFactory consults the shutter before wrapping Java objects/classes. The upstream source explicitly identifies Class.forName/class-loader access as a script escape concern.
- The pinned app's production reflection search hits are bounded and mostly platform/UI helpers: FileDocExtensions reflects the AndroidX TreeDocumentFile constructor; MenuExtensions reflects menu implementation methods; App.kt optionally loads the GMS ProviderInstaller. Other getDeclaredField matches are Android preferences/theme/Cronet/UI internals. Search results for several additional reflection patterns were test-only (ReadRecord/reader UI tests) or ordinary non-reflective method names. These are not DAO/helper dynamic invocation sites.
- Pinned source search for getDeclaredMethod, getMethod, Class.forName, loadClass, java.lang.reflect.Method, Method.invoke, getDeclaredField and related patterns found no production reflection path that dynamically invokes Book/BookChapter/Bookmark/ReadRecord DAOs or CacheManager helpers by method name. This is a repository-indexed static census, not proof against arbitrary obfuscation, generated accessors, bytecode-generated calls or third-party source scripts.
- Host source search at the current HEAD found no getDeclaredMethod, Class.forName, Method.invoke, loadClass or getDeclaredField matches in app production code; java.lang.reflect appears in the vendored Rhino class shutter's protected-package list. The host RhinoSourceScriptRuntime documentation explicitly says Java package reflection, Android Context, WebView and process APIs remain unavailable, but that comment is not a substitute for runtime sandbox tests.

### Result and limits

- Closed in this census: exact known dynamic source/cache key families already registered; explicit WebJsExtensions function-name allow-list; randomized WebView alias mechanism; pinned Rhino class/package reflection guard; discovered production reflection sites classified as platform/UI rather than DAO/cache reflection; host checked-in source reflection search results.
- Still open: all arbitrary caller keys supplied by external BookSource JS; exact generated JVM overload exposure of every @JvmOverloads/@JavascriptInterface method on each supported Android WebView/Rhino runtime; bytecode/DEX-generated and obfuscated callsites; reflection or alias access through dependencies not covered by text search; exhaustive receiver-qualified 285/885 helper-row reconciliation; dynamic cache invalidation and process-death/multiprocess behavior. Do not convert “no indexed match” into a proof of absence.
- No tests/build/CI/device/runtime/network/live-source execution; no production/test/Gradle/DB/schema/catalog/UI/Reader/data changes. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- Next: continue the remaining receiver-qualified DAO/helper operation rows and explicit transaction/owner map; dynamic third-party source-script calls remain an external-universe unknown. Do not select a provider or start Stage-1.


## BookSourceCheckState / source-check revision and service caller closure (2026-11-29)

### Bounded continuation registration and identity

- Parent: Task 026FK, receiver-qualified DAO/helper operation closure. Start branch HEAD: `d1557829a9b371f6806dded83691455ed1a7d617`; branch `integration/legado-upstream-runtime`; pinned upstream `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Scope: close the previously unclassified BookSourceDao check-state operations and their model/service/API/test callers; distinguish local source-diagnostic state from the canonical BookSource JSON/entity and from Runtime-3.0 source execution.
- Allowed tracked files: this audit note and the third-category overview only. Static GitHub source/caller reads. No code, tests, Gradle, workflow, DB/schema, UI, data, runtime, network or CI changes/execution.
- Stop conditions: missing exact pinned bodies, source/pin drift, need for runtime/fault-injection proof, or a required source/schema/host behavior change.

### Exact pinned and host blobs

| File | Blob SHA | Role |
|---|---|---|
| Pinned `app/src/main/java/io/legado/app/data/dao/BookSourceDao.kt` | `1c4fbe213aceb96393f1795abe46be6d09249154` | insert/update/beginCheck/finishCheck/completeCheck/delete |
| Pinned `app/src/main/java/io/legado/app/data/entities/BookSource.kt` | `7f63496ebf25c820b7d0c715d2fbce8e7bd29b9c` | checkContent projection |
| Pinned `app/src/main/java/io/legado/app/data/entities/BookSourcePart.kt` | `4424d7f75162317a73b1c9784e0d504a64e65109` | source+check-state read projection |
| Pinned `app/src/main/java/io/legado/app/data/entities/BookSourceCheckState.kt` | `566c08c196d256e11531837f07c824d35f4b181b` | local check-state row/FK |
| Pinned `app/src/main/java/io/legado/app/model/CheckSource.kt` | `97fcdbe9c391a30fdd909d3e717a335ed83737f8` | session start/stop and persisted settings |
| Pinned `app/src/main/java/io/legado/app/service/CheckSourceService.kt` | `396bf953edbea0c54a9daf16b3934f001d688d1f` | parallel validation, stale-result guard, completion |
| Pinned `app/src/main/java/io/legado/app/api/controller/BookSourceCheckController.kt` | `ac7e32dce39a59c8e071144198303f259b5b88c9` | web/API snapshot, start/stop token |
| Pinned `app/src/androidTest/java/io/legado/app/data/BookSourceCheckStateTest.kt` | `eb7ce7d6315d595c977dfcf666daae7b5e2a1cc9` | persistence, stale result, migration tests (not run) |
| Pinned `app/src/androidTest/java/io/legado/app/data/BookSourceCheckApiTest.kt` | `24a501a384419f3e60b9f82516e6ae4d7991ca7b` | API snapshot/validation tests (not run) |
| Pinned `app/src/androidTest/java/io/legado/app/ui/book/source/BookSourceCheckUiTest.kt` | `b01ab78f1893525b4e888d182171634761a7d32a` | UI/service integration tests (not run) |
| Pinned `app/src/test/java/io/legado/app/service/CheckSourcePersistenceContractTest.kt` | `23e9c4eb0062aa7ec32b3796ff403ba05fbcff50` | source-level session/DAO contract tests (not run) |
| Badcat `app/src/main/java/app/badcat/client/FileBookSourceCatalog.kt` | `815c081940767dc3ab156f07fc94d3688dab1257` | host source descriptor owner |
| Badcat `app/src/main/java/app/badcat/client/SourceCatalogActivity.kt` | `20ca409aa192ce4e2f7a7d6e41de9a8fac059e6b` | host source management entrypoints |

### DAO state and revision contract

- `BookSourceCheckState` is a separate device-local row keyed by `bookSourceUrl`, with a cascading FK to BookSource. It stores two independent random UUIDs: `sourceRevision` (source-content generation) and `revision` (check attempt generation), plus `status`, `checkedAt` and `detail`. Its entity comment explicitly separates it from source import/export JSON.
- `BookSourcePart` is a Room view joining BookSource and check state; absent state projects as `NEEDS_CHECK` with empty revisions, zero timestamp and empty detail. It is a read projection, not a second source entity.
- `BookSourceDao.insert(vararg)` is transactional: REPLACE source rows then REPLACE fresh default check-state rows. Re-import/restore through this path intentionally resets the device-local validation state.
- `BookSourceDao.update(vararg)` is transactional: update each existing source; if `current.checkContent() != source.checkContent()`, replace the check-state row with a new default `NEEDS_CHECK` state (thereby changing both UUID revisions). The `checkContent` JSON zeroes `customOrder`, `enabled`, `enabledExplore`, `lastUpdateTime`, `respondTime` and `weight`; the remaining source fields participate. Consequently ordering, enabled toggles, exploration toggles, ranking and response-time updates do not invalidate this check contract, while source fields retained in the JSON (including group/comment metadata) do. This is the exact current source rule, not a claim that every retained field affects rule execution.
- `beginCheck(sources)` is transactional and commits the entire check queue before network work. For each selected row it compares the current `lastUpdateTime` and `checkRevision` to the selection; a stale selection is returned unchanged. A current selection writes a fresh state with `NEEDS_CHECK`, new attempt `revision`, preserved `sourceRevision`, zero checkedAt and empty detail, then returns a BookSourcePart carrying that attempt revision.
- `finishCheck` is a conditional SQL update requiring the same source URL, attempt revision and current status `NEEDS_CHECK`. `completeCheck` is transactional: only if that compare-and-set updates one row does it update BookSource.respondTime; stale/deleted/replaced/duplicate completions return false and do not update respondTime.
- Source deletion cascades the device-local check-state row via the FK. The list delete overload is transactional; primitive delete paths still rely on the entity FK cascade. No separate check-state delete call is needed in the inspected DAO path.

### Receiver-qualified caller and service/API boundary

| Operation | Exact production caller family | Semantics |
|---|---|---|
| `beginCheck` | `CheckSource.start`; `BookSourceCheckController.start` -> CheckSource.start | DB queue/revision snapshot is committed before service/network start |
| `completeCheck` | `CheckSourceService.check` | conditional persisted completion and response-time update; false is surfaced as NOT_COMPLETED |
| `getCheckState` / `allCheckStates` | CheckSourceService stale guard; BookSourceCheckController sources/states | current revision/state read; controller sources() reads source rows and states in one Room transaction |
| `saveCheckStates` | BookSourceDao.insert/update/beginCheck internal helpers | only through the transactional source DAO methods in the inspected caller set |
| `finishCheck` / `updateRespondTime` | BookSourceDao.completeCheck internal calls | not independent service-level writes in the indexed production caller results |
| `delete` | BookSourceDao direct/list delete callers | source row deletion, with check-state FK cascade |

- `CheckSource.start` opens the in-memory Debug session, calls `beginCheck` on IO, places the selected revision-bearing rows in IntentData, then starts CheckSourceService. If startup throws, it releases the IntentData value and finishes the Debug session; this error path does not roll back the already committed NEEDS_CHECK queue.
- CheckSourceService re-reads the current BookSource and check-state revision before executing each selected source; deleted or changed sources are reported NOT_COMPLETED. It runs checks with configured parallelism/timeout, then calls `completeCheck`; a stale compare-and-set is reported as “source changed/deleted; result not written”. Session completion is emitted only after the service job and destruction/release sequence; the contract test checks cancellation-before-stop and release-before-done ordering.
- BookSourceCheckController.start validates posted source descriptors against the saved source's `checkContent()` in one DB snapshot, then starts a process-scoped session and returns a process token plus sourceRevision map. stop requires the exact active process/session token. The API's `sources()` endpoint returns source objects and matching state rows from one transaction, avoiding a mixed-revision response.
- Existing upstream tests cover completed/interrupted state across DB reopen; stale result rejection after edit/delete/import/restart/duplicate callback; ranking/order changes preserving state; source JSON not being polluted by status; old-schema migration initialization; API deduplication/invalid inputs and revision pairing; and real service/UI outcomes. All were located and source-read only; none were executed in this audit.

### Runtime-3.0 boundary, host crosswalk and remaining gaps

- This is an upstream app-level source-health/diagnostic workflow (CheckSource service, status UI and optional Web API), not the core BookSource execution contract itself. The check-state row is local operational metadata, separate from BookSource fields and source JSON. It must not be mistaken for a required runtime cache or a canonical source model.
- Bounded Badcat source search for `CheckSource`, `checkStatus`, `checkRevision`, `checkBookSource` and source-health-check terms returned no matching host implementation. The inspected host catalog persists the original source JSON, enabled flag and import/export/remove; SourceCatalogActivity has a login-check service but no equivalent general source-health state/session/revision DAO. This is a host product-feature delta, not evidence that the pinned source execution engine is incomplete.
- No tests/build/CI/device/runtime/network/live-source execution and no product/test/Gradle/DB/schema/catalog/UI/Reader/data changes. Static source audit only.
- **Closed in this slice:** BookSourceCheckState entity/identity/FK; DAO insert/update/begin/complete/delete transitions; revision compare-and-set; service/API/test caller families; distinction between source diagnostic metadata and runtime BookSource semantics.
- **Still open:** remaining receiver-qualified DAO/helper rows and full operation/transaction matrix; process-death behavior between queue commit, IntentData publication and service startup; cancellation/crash recovery for rows left NEEDS_CHECK; cross-process API/session token behavior beyond the process token guard; dynamic/alias/generated caller unknowns. These are not inferred from source inspection and require separately registered runtime/fault-injection evidence if pursued.
- Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- Next: continue the remaining receiver-qualified DAO/helper operation rows, prioritizing the explicit transaction/owner matrix for the remaining BookSourceDao metadata mutation overloads and DAO read projections. Do not select a provider or start Stage-1.


## BookSourceDao metadata mutation overloads and read-projection caller closure (2026-11-29)

### Bounded continuation registration

- Parent: Task 026FK. Start branch HEAD: `a6341f49cda46c610ef877b52e4690f6f62408c7`; fixed upstream pin unchanged.
- Scope: reconcile remaining BookSourceDao management mutation overloads and the distinction between full BookSource reads and BookSourcePart database-view projections; map direct UI/helper callers and their transaction/invalidation behavior.
- Allowed tracked files: this audit note and third-category overview only. Static source/caller reads. No source/test/Gradle/workflow/DB/schema/UI/data changes or test/build/CI/runtime execution.

### Exact pinned and host blobs

| File | Blob SHA | Role |
|---|---|---|
| Pinned `app/src/main/java/io/legado/app/data/dao/BookSourceDao.kt` | `1c4fbe213aceb96393f1795abe46be6d09249154` | query projections and metadata mutation overloads |
| Pinned `app/src/main/java/io/legado/app/data/entities/BookSourcePart.kt` | `4424d7f75162317a73b1c9784e0d504a64e65109` | joined BookSource/check-state view and computed fields |
| Pinned `app/src/main/java/io/legado/app/ui/book/source/manage/BookSourceViewModel.kt` | `f0d1230b2baef6573f958bbdf2bbfeac6c20a9d0` | source list management mutations |
| Pinned `app/src/main/java/io/legado/app/help/source/SourceHelp.kt` | `09145629dfb8d92772cf5fa339fda5ed33fb555d` | source enable helper and order normalization |
| Pinned `app/src/main/java/io/legado/app/ui/main/explore/ExploreViewModel.kt` | `f5df0209389ac6d0fafcf57b029a33d15c0c5c50` | single-source pin-to-top ordering |
| Pinned `app/src/main/java/io/legado/app/ui/book/manage/SourcePickerDialog.kt` | `9bd7a7d7ca043dc915ed2fc842cd02923f24daaa` | enabled-source selector projection |
| Pinned `app/src/main/java/io/legado/app/ui/book/source/manage/BookSourceActivity.kt` | `d766d43011b7f6af51f3b3d5f6657534b5f7dfea` | source-management list/filter projection |
| Pinned `app/src/main/java/io/legado/app/ui/book/search/SearchScopeDialog.kt` | `89d4093624c9cc1508930ecec618bd820b3086d7` | full BookSource search-scope projection |
| Badcat `app/src/main/java/app/badcat/client/FileBookSourceCatalog.kt` | `815c081940767dc3ab156f07fc94d3688dab1257` | JSON catalog persistence and enabled mutation |
| Badcat `app/src/main/java/app/badcat/client/SourceCatalogActivity.kt` | `20ca409aa192ce4e2f7a7d6e41de9a8fac059e6b` | host catalog UI |

### Mutation semantics and transaction boundaries

- `enable(url, enabled)`, `enableExplore(url, enabled)` and `upOrder(url, order)` are direct single-row SQL updates. Their list overloads are `@Transaction` loops; a one-item `upOrder(BookSourcePart)` delegates to the direct SQL overload and has no explicit wrapper.
- `BookSourceViewModel.enable/enableSelection/disableSelection` call the list enable overload; `enableExplore/enableSelectExplore/disableSelectExplore` call the list explore overload. `SourceHelp.enableSource` is a type-dispatch helper and calls the single-row enable method for BookSource.
- `BookSourceViewModel.topSource/bottomSource` compute min/max order and write selected rows with the list `upOrder` transaction. Drag `move` wraps its read/reorder/write in an outer `appDb.runInTransaction`. `ExploreViewModel.topSource` computes min order then uses the single-row direct update. `SourceHelp.upOrderIfNeeded` normalizes the entire order list when bounds or duplicate order require it, using the list transaction.
- `upGroup(url, group)` is transactional and resolves the full current BookSource before calling `update(current.copy(bookSourceGroup=...))`; the list overload is also transactional and loops the per-source operation. `BookSourceViewModel.selectionAddToGroups/selectionRemoveFromGroups` use this path. Group rename/delete in the ViewModel reads `getByGroup`, mutates full BookSource objects, then calls the transactional vararg `update`.
- Check-state interaction follows the DAO implementation: enabled/enabledExplore/order fields are normalized out by `checkContent()`, so their dedicated SQL mutation paths preserve check state. Group changes flow through `update`; because group remains in `checkContent()`, a changed group resets the local check state to NEEDS_CHECK and rotates revisions. This is a confirmed behavior difference between group edits and enable/order toggles, not a runtime-reproduced defect.
- These metadata operations update the BookSource row only. They do not update a Badcat catalog record or any source-runtime CacheManager/ACache/BookChapter state; cross-domain invalidation is not part of these DAO methods.

### Read projection and caller families

- `BookSourcePart` is a Room `DatabaseView` left-joining BookSource with BookSourceCheckState. It projects selected management fields plus computed `hasLoginUrl`, `hasExploreUrl`, `hasJs`, status, attempt/source revisions, checkedAt and detail. Missing state is coalesced to NEEDS_CHECK/empty revisions/zero time/empty detail.
- Management list APIs such as `flowAll`, `flowSearch`, `flowSearchEnabled`, `flowGroupSearch`, enabled/disabled/explore/login/no-group flows, `allPart`, `allEnabledPart` and `getBookSourcePart` return BookSourcePart, not full BookSource entities. They are projections for list/filter/selection and cannot be used as full source rule/request state without resolving the BookSource row.
- Full entity APIs such as `search`, `groupSearch`, `getByGroup`, `getEnabledByGroup`, `getBookSource(s)`, `all`, `allEnabled`, `allDisabled`, `allLogin` and `getBookSourceAddBook` return BookSource. They do not include the separate check-state row unless joined explicitly.
- `BookSourceActivity` consumes the management flows, filters status in memory and optionally sorts by host/update time; `SourcePickerDialog` consumes enabled BookSourcePart rows; `SearchScopeDialog` consumes full BookSource rows. These caller families use different projections for different purposes; do not treat BookSourcePart as a second authoritative BookSource model.
- Group flows derive unique group names from source rows and normalize/sort them in Kotlin; they are projections, not persisted group entities.

### Host comparison and remaining gaps

- Badcat's `FileBookSourceCatalog` persists imported source JSON and exposes import/replace, setEnabled, remove and export. The inspected host management screen includes enabled toggle, import/export/remove, exploration/login entrypoints, but no equivalent DAO-backed customOrder/group/enableExplore mutation model or BookSourcePart/check-state view. This is a host source-management surface delta, not evidence that the underlying source JSON codec cannot preserve those fields.
- No tests/build/CI/device/runtime/network/live-source execution; no production/test/Gradle/DB/schema/UI/data changes. Static source/caller audit only.
- **Closed in this slice:** BookSourceDao enabled/explore/order/group mutation overloads and direct caller families; check-state invalidation effects; full entity vs BookSourcePart view semantics and primary management/search projections.
- **Still open:** remaining BookSourceDao read/caller rows beyond the indexed representative UI families; BookSource import/replace/delete caller convergence across API, legacy restore and subscription paths (partially covered in prior sections); receiver-qualified rows across other DAOs/helpers; runtime/process-death/transaction fault-injection proof; dynamic/alias/generated unknowns.
- Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- Next: reconcile the remaining BookSourceDao source-identity/read and mutation callers against source import/replace/delete paths, then continue receiver-qualified BookDao/BookChapterDao and ReadRecord/Bookmark operation rows. Do not select a provider or start Stage-1.


## Task 026FK continuation registration — BookSource import/replace/delete caller convergence (2026-11-29)

- **Parent:** Task 026FK, receiver-qualified DAO/helper caller closure.
- **Registration branch / start HEAD:** `integration/legado-upstream-runtime` / `28fb838db73a37431a4066c5ddf6743352499526`.
- **Fixed upstream:** `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** reconcile the remaining BookSource import, subscription-update, restore, API/MCP save, editor replacement and delete caller families against exact DAO transaction boundaries, source identity changes, local check-state reset/cascade, source-variable/cache/login/JS runtime cleanup and Badcat catalog behavior.
- **Scope:** pinned BookSourceDao, BookSourceController, SourceHelp, Restore, ImportOldData, RuleUpdate, BookSourceEditViewModel, JsSourceUpsert, McpSourceStore, ReaderProvider/HTTP routes and directly reached test callers; current Badcat FileBookSourceCatalog, SourceCatalogActivity and shared factory/entrypoint callers. Search for direct/indirect receiver-qualified writers and delete paths; separate import/upsert semantics from replacement and delete semantics.
- **Allowed tracked files:** this audit note and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md` only. No product/source/test/Gradle/workflow/DB/schema/UI/data modifications.
- **Evidence method:** static GitHub reads at the fixed upstream SHA and current Badcat branch snapshot; exact blob SHAs, caller locations, transaction/side-effect matrix and tests-existing/not-run status will be recorded. No runtime, build, test, CI, device, network or live-source execution.
- **Risks to classify, not presume:** same-URL REPLACE versus delete+insert; changed-URL rename/replacement; subscription silent update and manual confirmation; restore/import legacy conversion; source-scoped Cookie/variable/cache/JS global cleanup; derived catalog cache invalidation; partial failure between persistence and side-effect cleanup; duplicate imported IDs and order preservation.
- **Acceptance:** all statically indexed production caller families are mapped or explicitly marked unknown; identity/owner transition and side effects reconcile; Room and file AtomicFile boundaries are not conflated; no unsupported claim of cross-domain atomicity; source/output hashes and docs-only diff/readback pass.
- **Stop conditions:** branch or pin drift; exact source/caller evidence unavailable; runtime/fault-injection proof needed; data-loss or cross-source cleanup ambiguity requiring implementation; file-scope overlap; or tracked diff outside the two allowed documents.
- **Gate unchanged:** Task 026FK PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- **Next:** perform this bounded caller/transaction/owner audit; do not select a provider or start Stage-1.

## BookSource import/replace/delete caller convergence (2026-11-29)

### Exact source and host evidence

Fixed upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.

| File | Exact blob SHA | Evidence role |
|---|---|---|
| `data/dao/BookSourceDao.kt` | `1c4fbe213aceb96393f1795abe46be6d09249154` | REPLACE insert wrapper, update, delete overloads |
| `api/controller/BookSourceController.kt` | `cc5dccf4b38abf9c9d229e7753a712aa751ef391` | HTTP/provider save and delete API |
| `help/source/SourceHelp.kt` | `09145629dfb8d92772cf5fa339fda5ed33fb555d` | filtered insert and canonical source delete cleanup |
| `help/storage/Restore.kt` | `bc41f8d8b01d07232c039c7fab1dc3593e66986b` | current backup restore and legacy fallback |
| `help/storage/ImportOldData.kt` | `d4a2a6e91b6eb78d32a94c219a766dcd34de3236` | legacy JSON conversion and direct insert |
| `model/RuleUpdate.kt` | `6e7e635c6fb6b69df57f443cb1c7750d5ff84230` | silent subscription update and pending import cache |
| `ui/association/ImportBookSourceViewModel.kt` | `65ef5602476f145e1f95a95eead1ac0551378549` | candidate comparison, user selection and publication |
| `ui/book/source/edit/BookSourceEditViewModel.kt` | `f6b6bff60998be80b6edb985d600ee4607179305` | manual editor replace/rename |
| `model/jsSource/JsSourceUpsert.kt` | `cc4120734510dfcf2c5b45b5fbc5e0f8e4c26a9e` | serialized JS-source save, rename guard and cleanup |
| `ui/book/source/edit/JsSourceEditActivity.kt` | `9167a9805535b18444b337a2bff035613466ede4` | JS editor caller of JsSourceUpsert |
| `web/mcp/McpSourceStore.kt` | `e8f783931ec3516ee7abf8ed0520899d092c14d2` | MCP declarative source upsert |
| `web/mcp/McpToolServer.kt` | `19d491675c2836c93f5e9ff76ef212eb292300d6` | MCP save/delete entrypoints |
| `api/ReaderProvider.kt` | `c32c3f9bc9545dddc1ad088706b12ed4148f9206` | external ContentProvider insert/delete dispatch |
| `web/HttpServer.kt` | `b084fed70521977fee81c58326a4bb59883b8187` | HTTP save/delete routes |
| `help/source/BaseSourceExtensions.kt` | `4b70e9848dde0c3adad44f8cc5147a2abe128cb1` | source-keyed shared-global-state clearing |
| `help/config/SourceConfig.kt` | `6ee84f8ffa0d92902be4b7c8041f3fec16303b49` | source-owned preference cleanup and shared-origin protection |
| `data/dao/CacheDao.kt` | `2d6ababf7c317367c9d0fc71034e060ef6bc2ce3` | persisted source-variable/cache key-family deletion |
| `model/SharedJsScope.kt` | `dab7770d746c851c06ad05c08a35a2866a6100b3` | jsLib shared-scope cache |
| `help/CacheManager.kt` | `9575697d8ed60c0864aa3fd52d548ba059054205` | memory/Room/ACache ownership distinction |
| `data/entities/BookSourceCheckState.kt` | `566c08c196d256e11531837f07c824d35f4b181b` | local check-state FK cascade |
| `test/model/jsSource/JsSourceUpsertTest.kt` | `64ce6e8dc89f83f85b37e55fd6f6ac2de6dd44d2` | JS upsert contract tests (not run) |
| `androidTest/ui/association/SourceImportFilterUiTest.kt` | `3984262105dda2cde0040a8b02e14ad36a0e93ce` | import candidate/filter/recreation tests (not run) |
| `androidTest/ui/association/SourceManualReplacementUiTest.kt` | `587b3f2325992505043c3665150243eebb649227` | manual/effective replacement UI tests (not run) |
| `androidTest/ui/book/read/ReaderSourceReimportUiTest.kt` | `5a6ad327ce3b13c3e73c9f0424fa9572d728fca6` | confirmed/cancelled reader re-import tests (not run) |
| `androidTest/help/storage/BackupRestoreConcurrencyTest.kt` | `0066b87a06eb4b9c265081c36a8e6e4110085d1d` | backup/restore mutex/concurrency tests (not run) |

Current Badcat snapshot:

| File | Exact blob SHA | Evidence role |
|---|---|---|
| `app/src/main/java/app/badcat/client/FileBookSourceCatalog.kt` | `815c081940767dc3ab156f07fc94d3688dab1257` | AtomicFile catalog merge/replace/remove and runtime invalidation callback |
| `app/src/main/java/app/badcat/client/SourceCatalogActivity.kt` | `20ca409aa192ce4e2f7a7d6e41de9a8fac059e6b` | local/network import, export, enabled toggle, remove and cleanup wiring |
| `app/src/main/java/app/badcat/client/runtime/BadcatReadingEngineFactory.kt` | `cd8946aaaffacef3d2a748a537736cf2798c96c8` | runtime factory's shared catalog instance |
| `app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt` | `879d6ed978894b16271cf5207348176fd040eda7` | source runtime cleanup implementation |

### Pinned DAO identity and state effects

- `BookSourceDao.insert(vararg)` is a Room `@Transaction` wrapper: `insertSources` uses `@Insert(REPLACE)`, then `saveCheckStates` writes fresh default `BookSourceCheckState` rows for each inserted source. A same-URL import/upsert therefore replaces the source row and resets its device-local check state/revisions; the check-state FK also cascades on source replacement/deletion before the new default row is written.
- `delete(vararg BookSource)` is the Room entity delete; `delete(url)` is a SQL delete; the `delete(List<BookSourcePart>)` wrapper is `@Transaction` and loops URLs. The check-state FK uses `ON DELETE CASCADE`.
- Source identity is `bookSourceUrl`. A changed URL is a delete-old/insert-new identity transition, not an in-place primary-key update. It can affect source-keyed caches, cookies/login, JS shared state, concurrent rate entries and any book whose `origin` still references the old URL; the DAO itself does not migrate books or chapter content.
- The check-state reset is confirmed by the DAO wrapper and entity FK, not runtime-reproduced in this slice. No import/replace tests were executed.

### Caller families and transaction/side-effect matrix

| Caller family | Persistence path | Transaction / identity behavior | Explicit side effects and gaps |
|---|---|---|---|
| User-confirmed import UI `ImportBookSourceViewModel.importSelect` | `SourceHelp.insertBookSource(*selected)` | DAO insert wrapper is transactional for the selected batch. Publication runs in `NonCancellable` after confirmation. | Optional keep-name/group/enable/order settings are applied before insert; current Reader source snapshot is refreshed only for matching re-import book/source. SourceHelp filters listed 18+ domains and schedules order normalization asynchronously. |
| Subscription `RuleUpdate.cacheSource` | silent update calls `SourceHelp.insertBookSource(list)` per changed source; non-silent update caches the complete list for later UI selection | Each source insert is its own DAO transaction; no transaction spans a subscription list. Existing group is copied on silent update; non-silent path flows through ImportBookSourceViewModel. | Silent update does not copy the other local managed fields in this method; SourceHelp applies 18+ filter and schedules order normalization. The subscription timestamp is updated before fetching the remote list. |
| Legacy import `ImportOldData.importOldSource` | direct `BookSourceDao.insert(*sources)` | One DAO insert wrapper transaction for the converted array. | Bypasses SourceHelp's 18+ filter/order normalization and its source-scoped cleanup. Old JSON fields are explicitly converted to current BookSource fields. |
| Backup restore `Restore.restore` | direct DAO insert for `bookSource.json`; falls back to `ImportOldData.importOldSource` when current typed decode does not produce a list | Source array insert itself is DAO-transactional; the whole restore spans separate DAO/file/config operations and is not one cross-domain transaction. | Restored source rows reset check state. Runtime source cache archive is restored later through CacheDao and then clears AppCacheManager's source-variable memory; no SourceHelp deletion/SourceConfig/shared-global cleanup is called for replaced source URLs in the inspected source restore path. |
| HTTP / ContentProvider `BookSourceController.saveSource(s)` | direct DAO insert | Single source uses one DAO insert transaction. Array save loops and inserts each valid item separately; no batch transaction. Invalid/blank name or URL entries in array are skipped; successful items are returned. | Plain REPLACE semantics; no SourceHelp 18+ filter, managed-field preservation, source cache/config/shared-global cleanup or order normalization. Routes are exposed by HttpServer and ReaderProvider. |
| HTTP / ContentProvider delete | `BookSourceController.deleteSources` -> `SourceHelp.deleteBookSources` | SourceHelp deduplicates URLs and wraps per-source DB deletion + CacheDao source-variable deletion in one Room transaction. | After DB commit, removes source-owned SourceConfig keys (protecting still-present origins) and clears source-variable memory. |
| MCP delete | `McpToolServer` -> `SourceHelp.deleteBookSources` | Same canonical SourceHelp batch-delete transaction. | Same cache/config/shared-global cleanup as above. |
| Explore / source-change delete | `ExploreViewModel` / `ChangeBookSourceViewModel` -> `SourceHelp.deleteBookSource` | Same single-key SourceHelp transaction. | Same cache/config/shared-global cleanup; caller-specific search-book deletion is separate in ChangeBookSourceViewModel. |
| Manual declarative editor | `BookSourceEditViewModel.save` | Same URL: direct delete then insert, not one enclosing DB transaction. Changed URL: SourceHelp deletes old identity, then inserts new row. | Editor clears explore cache and removes old SharedJsScope library when those fields change. Same-URL branch only calls SourceConfig.removeSource between delete/insert; it bypasses SourceHelp's CacheDao source-variable deletion and source-keyed shared-global clearing. No explicit target-URL conflict guard is visible in this save path; a target collision would be subject to DAO REPLACE semantics. |
| JS source editor / Web API | `JsSourceUpsert.save` via JsSourceEditActivity or BookSourceController | Process-local save Mutex serializes this helper; DB delete and insert are sequential, not one Room transaction. Rename rejects an already-existing target URL; same URL uses direct delete+insert. | Preserves enabled/enabledExplore/order/weight/respondTime and blank-group fallback; stamps managed update time only on content change. Changed jsLib removes old SharedJsScope library; changed URL uses SourceHelp delete. Same-URL replacement only removes SourceConfig and bypasses SourceHelp's persisted source-variable deletion/shared-global cleanup. |
| MCP declarative upsert | `McpSourceStore.saveDeclarative` via McpToolServer | Uses JsSourceUpsert save Mutex; same-URL target lookup, prepare/preserve user state, then direct delete+insert; no single Room transaction. | Clears changed explore cache/jsLib and SourceConfig; does not call SourceHelp's CacheDao source-variable deletion or source-keyed shared-global cleanup. |

- Canonical `SourceHelp.deleteBookSourceKeys` distincts keys, then in one `appDb.runInTransaction` clears source-keyed SharedGlobalState, deletes the BookSource row (and FK-cascaded check state), and deletes CacheDao rows in the explicit source-variable key families: `v_<source>_…`, `userInfo_<source>`, `loginHeader_<source>`, `sourceVariable_<source>`, and `infoMap_<source>`. After DB commit it calls `SourceConfig.removeSources` and globally clears the in-memory source-variable key prefixes in AppCacheManager. SourceConfig scans current origins and protects keys still owned by another source; the DB transaction does not include SharedPreferences or memory cleanup.
- The explicit CacheDao cleanup is not a blanket ACache/file purge: CacheManager also has independent ACache file entries and generic memory/Room namespaces. The previous CacheManager/ACache audit remains authoritative for those distinct stores.
- `SharedJsScope.remove(jsLib)` and `clearSharedGlobalStateBySourceKey(sourceClass, sourceKey)` are distinct operations. Some edit/upsert paths remove a changed jsLib scope; SourceHelp deletes source-keyed SharedGlobalState. Do not equate either operation with clearing all source caches.
- The pinned API delete route and MCP delete route use SourceHelp; the plain save API, restore and legacy import use direct DAO insert. The codebase therefore has multiple intentional persistence entrypoints with different validation, user-state preservation, filtering and cleanup behavior; they are not one unified import transaction.

### Badcat host catalog comparison

- `FileBookSourceCatalog` uses a process-wide Mutex and app-private AtomicFile. `importJson` decodes the incoming object/array, indexes existing entries by sourceId, then merges into a LinkedHashMap: matching IDs are replaced in place, new IDs append, and existing IDs omitted from the import remain present. It is merge/upsert, not replace-all. It returns incoming item count.
- For changed existing descriptors, the file is written first and then `onSourceStateInvalidated(id)` is invoked. `remove(id)` likewise writes the reduced file before invalidation. If runtime cleanup fails, the API returns Failure even though the AtomicFile update has already committed; no rollback of the catalog write is evidenced. AtomicFile protects the file write, not the later multi-store cleanup.
- `SourceCatalogActivity` passes `RhinoSourceScriptRuntime.clearSourceState` as the invalidation callback. That method removes source JS globals/scopes, Java/source/cache extensions, source KV, file cache/physical source cache, login session and Cookie state across live runtime instances. The delete UI explicitly says favorite books and reading progress are retained. The Activity's import/export/delete actions use this callback-enabled catalog instance.
- `setEnabled` rewrites only the enabled field and does not invalidate source runtime state. The factory also constructs a catalog with the default no-op invalidation callback; its `sourceCatalog()` accessor had no other call site in the bounded current-host search, while the management Activity constructs the callback-enabled instance.
- Host catalog identity is sourceId (mapped from Legado bookSourceUrl), raw source JSON is retained for unknown fields, and list/export order is sorted by customOrder. It does not use Room, BookSourceCheckState or the upstream SourceHelp cleanup path. Host import does not expose upstream's per-field keep-name/group/enable/order selection contract in the inspected UI path.
- No dedicated FileBookSourceCatalog import/remove contract test was found in the bounded host test search. Existing Rhino runtime tests exercise source-state clearing; no tests/build/CI/device/runtime/network/live-source execution was performed in this audit.

### Closed and unresolved

- **Closed in this slice:** statically indexed BookSource import/replace/delete production caller families; DAO identity/check-state semantics; canonical SourceHelp delete transaction and cache/config/shared-global side effects; differing API/restore/legacy/subscription/editor/MCP upsert behavior; current host AtomicFile merge/remove/invalidation semantics and caller wiring.
- **Still open:** prove all callers outside indexed search scope (third-party/dependency/reflection/obfuscated/generated/source-JS callers); runtime failure injection between DB delete/insert and non-DB cleanup; process-death behavior during restore/import; whether editor same-URL replacement should invalidate persisted source variables/shared globals; target URL collision behavior in manual BookSourceEditViewModel; complete cross-domain owner/transaction matrix for Book/BookChapter/ReadRecord/Bookmark/cache; remaining receiver-qualified DAO/helper rows.
- Existing upstream tests located but not run: JsSourceUpsert payload/managed-state/idempotence/target-conflict/timeout/lock tests; source import filtering and recreation UI tests; manual replacement UI tests; Reader re-import/cancellation/recreation tests; backup/restore concurrency tests; previously inventoried BookSourceCheckState persistence/stale-result tests.
- No production/test/Gradle/workflow/DB/schema/UI/data changes. Static GitHub source/caller audit only. No test/build/CI/device/runtime/network/live-source execution.
- **Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.**
- **Next:** continue receiver-qualified BookDao and BookChapterDao operation/caller/transaction rows, then ReadRecord/Bookmark and chapter-cache ownership; keep the import/replace gaps and runtime fault-injection requirements open. Do not select a provider or start Stage-1.


## Task 026FK continuation registration — BookDao / BookChapterDao operation and caller closure (2026-11-29)

- **Parent:** Task 026FK, receiver-qualified DAO/helper caller closure; prior BookSource import/replace/delete slice is closed statically with remaining runtime gaps retained.
- **Registration branch / start HEAD:** `integration/legado-upstream-runtime` / `2ff161e935ab06d237c0a1d3c16faf21be2253bb`.
- **Fixed upstream:** `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** close exact pinned BookDao and BookChapterDao declarations, operation/transaction semantics, receiver-qualified production callers, book/source identity changes, TOC replacement, chapter-body and resource-cache effects, backup/restore and export paths, and current Badcat canonical/derived owner crosswalk.
- **Scope:** BookDao, BookChapterDao, Book/BookChapter entities and relevant BookHelp/cache helpers; direct/transitive production callers in import/restore, source change, search/detail/TOC/content, reader, export, cleanup/background jobs and host Badcat book/TOC/content/progress/cache services. Keep canonical records distinct from SearchBook/temporary DTOs, reader state and derived chapter files.
- **Required evidence:** exact pinned and host blob SHAs; receiver + overload + caller family; insert/upsert/update/delete/clear/replace semantics; primary/composite identity and FK; transaction boundary; TOC ordering/index invariants; content/image/cache side effects; user-owned progress/bookmark/history preservation; backup/export behavior; existing tests and unverified crash/concurrency cases.
- **Allowed tracked files:** this audit note and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md` only. No production/upstream source, test, Gradle/module/dependency/workflow, DB/schema, UI/Reader or user-data changes.
- **Evidence method:** static GitHub reads at fixed upstream SHA and current Badcat snapshot; no test/build/CI/device/runtime/network/live-source execution.
- **Stop conditions:** pin/branch drift; incomplete exact caller evidence; need for runtime/fault-injection proof; ambiguity risking cross-source/user-owned data; overlap requiring another task; or tracked diff outside the two allowed documents.
- **Gate unchanged:** Task 026FK PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- **Next:** inventory DAO declarations and receiver-qualified callers, then build operation/transaction and host owner matrices. Do not select a provider or start Stage-1.


## BookDao / BookChapterDao core identity, transaction and owner crosswalk (2026-11-29)

### Exact pinned source and caller blobs

Fixed upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.

| File | Exact blob SHA | Role |
|---|---|---|
| `data/dao/BookDao.kt` | `1bbdd64cfe9ee60254837aef795a2063125cea82` | all book query, write, replace, delete and cache-cleanup snapshot operations |
| `data/dao/BookChapterDao.kt` | `91c812847908e637343613d7ef43248611efd3e9` | TOC row queries, insert/update/delete and metadata mutations |
| `data/entities/Book.kt` | `05024a6c71404eb49c23cd1df0482df365bc63fe` | book identity, unique name/author, save/delete/migrateTo |
| `data/entities/BookChapter.kt` | `9798267c77c9e14d0a673a822930491cd6e44cc1` | composite chapter identity/FK and metadata update helpers |
| `data/entities/BookSourceChange.kt` | `9a257e1d77aa763def0160e2b39c0a0dc927efb2` | transaction wrapper for book+TOC source replacement |
| `help/book/BookHelp.kt` | `78e9e82b67145b835678c7aa1111eaf1631b77d2` | chapter body files, image/EPUB cache, cache folder migration and save fence |
| `help/book/BookExtensions.kt` | `a223699d6399c1a1caddff501968ed8a0458ed1a` | common update/save wrappers |
| `model/ReadBook.kt` | `2e83d46de8c4351580f0f65e13fe01310d99f3ee` | reader TOC refresh and direct persistence caller |
| `model/ReadManga.kt` | `eeaf776896ffc63f16ff408485d82be308998d28` | manga TOC refresh and direct persistence caller |
| `ui/book/read/ReadBookViewModel.kt` | `2aaf3822c05d169e326c0c2073c0e2298151703f` | local/remote TOC refresh |
| `ui/book/manga/ReadMangaViewModel.kt` | `4bc94bae4d241218f778eeaccee4b87d62be439e` | manga TOC refresh |
| `ui/book/info/BookInfoViewModel.kt` | `eb0b5853a7e880eb62e33ea1cca4210262adbbb0` | detail/TOC refresh and shelf publication |
| `ui/book/toc/TocViewModel.kt` | `e0e49ba80e0fc6d5489b686ddc1e88545541577b` | local TOC regeneration and display preferences |
| `ui/main/MainViewModel.kt` | `feb8d15067c05af068b1db8b55c3bd0063619135` | background TOC refresh and non-shelf cleanup |
| `ui/book/manage/BookshelfManageViewModel.kt` | `209075e87a4c999018c8bd308fa0be2f7154a99e` | shelf metadata, order, delete and source migration |
| `ui/book/info/edit/BookInfoEditViewModel.kt` | `9c5d624096a120e82bdc0c27c9c810ad2c3497b0` | metadata update + highlight/bookmark/read-record rename transaction |
| `api/controller/BookController.kt` | `7e4755c255b4aaca0f540ec3591f092280dc4392` | external bookshelf and TOC API |
| `help/storage/Backup.kt` | `174a721b30ea2e52d9cdd4fe01f4cc0bb4a8e7f8` | bookshelf/memo/bookmark/read-record export |
| `help/storage/Restore.kt` | `bc41f8d8b01d07232c039c7fab1dc3593e66986b` | restore/upsert and bookmark/memo import |
| `help/storage/ImportOldData.kt` | `d4a2a6e91b6eb78d32a94c219a766dcd34de3236` | legacy bookshelf conversion/import |
| `model/localBook/LocalBook.kt` | `05054759f908c1af8ddec6163b7556f46bc9e0b8` | local import identity and TOC invalidation |
| `service/CacheBookService.kt` | `44e6df5a7b678c0f1e4f9da5ba938614536eb4f4` | chapter pre-download and metadata update |
| `service/ExportBookService.kt` | `e5a4b96b69ab1e902705be31d0c5b5701f6574ad` | TOC refresh/export chapter traversal |
| `ui/book/audio/AudioPlayViewModel.kt` | `9a78fdba4cf63f56d97134493ebebca8df75b65b` | temporary audio book and TOC replacement |
| `ui/video/VideoPlayerViewModel.kt` | `f1a43d57bad6912ee766acf4c45fdb716093a426` | video shelf deletion |
| `help/book/SearchBookShelfHelp.kt` | `e631bd936781dbfe95e5acd7bf80ac83451db780` | identity-aware shelf insertIgnore/update adapter |

Tests located (not run):

| Test | Exact blob SHA | Coverage |
|---|---|---|
| `androidTest/data/BookMemoTest.kt` | `048cf41519defb968f4b783051a6420ac4bf631f` | memo migration/reimport/reopen, URL replacement, destination-newer conflict, deletion and transaction rollback |
| `test/help/book/ContentSaveFenceTest.kt` | `345872018dc4722047513166fd0a355ec48c7a32` | stale body-write rejection and chapter metadata write fence |
| `test/data/ReadRecordSnapshotContractTest.kt` | `ad9043f64f361ccaae23b3b1d1b165c3171cdaff` | read-record schema/migration and caller snapshot contract |
| `test/data/entities/BookCacheInfoTest.kt` | `739b71d92ea7e7c26c6d99f259abd1d675a2fa0c` | cache cleanup projection and transaction/flag behavior |
| `test/help/book/BookCoverPersistenceTest.kt` | `b3bf49c990b66b59e3542bd2854ddded7f1be2f0` | cover preservation, replacement and conditional writes |
| `test/ui/main/TocUpdateRequestsTest.kt` | `a43fc867cc0068667d974943a94e06c947d6a846` | concurrent/merged TOC update request policy |
| `test/model/localBook/LocalBookReaderLifecycleTest.kt` | `75bc7504f04efaffab940db7d4c297802355ec2a` | local parser/cache invalidation lifecycle |

### Canonical identity and DAO operation matrix

- `Book` primary key is `bookUrl`; a unique index also exists on `(name, author)`. Entity equality/hash use only `bookUrl`. A new book insert can therefore conflict either on URL or on the unique name/author pair.
- `BookChapter` primary key is composite `(url, bookUrl)`; a unique index enforces `(bookUrl, index)`. It has a foreign key to Book.bookUrl with `ON DELETE CASCADE`. Chapter entity equality/hash compare URL only, which is not identical to the database composite identity.
- `BookDao.insert(vararg)` is an explicit `@Transaction`: it looks up a previous memo owner for same name+author/different URL, performs `insertRows(REPLACE)`, then copies the previous memo only when newer and deletes the old memo. A REPLACE on a different URL under the unique name/author index replaces the old Book row and cascades its chapter rows; memo transfer is the explicit preservation path here.
- `insertIgnore` uses `OnConflictStrategy.IGNORE` and returns the inserted row id or -1. Local-file import uses it to reject name/author identity collision, optionally adding a suffix only for confirmed shared copies. Audio's temporary not-shelf book path uses the same conflict result to resolve an existing book.
- `update` is a direct Room entity update. `updateOrder(List)` wraps per-book order updates in `@Transaction`. `updatePreservingCustomCoverUrl` is transactional and reads current custom/persisted cover fields before updating; `Book.update()` routes through this helper. `upsertPreservingVariable` transactionally keeps variable data from same URL or same name+author, then update-or-insert fallback on uniqueness conflict.
- `updatePreservingReadConfig` transactionally keeps persisted readConfig and cover overrides. Audio mode/speed, TOC-expanded, reverse-TOC and reverse-display helpers are read-modify-write transactions. Conditional cover URL mutations compare expected origin/URL/custom/persisted fields before changing the row.
- `delete(vararg)` is transactional: deletes BookMemo rows then Book rows; BookChapter rows cascade from the Book FK. It does not itself snapshot ReadRecord, remove Bookmark rows, or delete BookHelp body/image/EPUB files. Snapshot and external cache cleanup are caller/helper responsibilities.
- `replace(old,new)` is transactional: chooses cover fields from the existing destination URL if present, otherwise old URL; preserves old readConfig; deletes old row and inserts the new row; when URL changes it copies the newer memo to the new URL and deletes the old memo. It does not itself snapshot read history or move BookHelp cache folders; callers use `Book.migrateTo`, `saveReadRecordSnapshot` and/or `BookHelp.updateCacheFolder` as applicable.
- `deleteNotShelfBook` transactionally removes memos for not-shelf rows and deletes those books; chapter FK cascade applies. MainViewModel snapshots their read records before invoking it.
- Read/query families include shelf/group/audio/video/local flows, search and update-error flows, full entity lookup by URL/name+author/origin/file, lightweight `BookshelfBook` projection, used source list, last-read/count/order queries and an explicit `@Transaction` cache-cleanup snapshot. Cache cleanup reads a stable Book/BookCacheInfo set before sweeping files.

### BookChapter DAO and chapter-body ownership

- `BookChapterDao` has no explicit multi-operation `@Transaction` wrapper. It exposes ordered search/list/range/index/title/count reads; REPLACE insert; entity update; metadata-only title/imgUrl update; resource metadata title/imgUrl/variable update; whole-book `delByBook`; and word-count update by bookUrl+chapter URL.
- `delByBook` and subsequent `insert(*chapters)` are separate DAO calls unless the caller adds an outer `appDb.runInTransaction`. A single TOC replacement that performs delete then insert without that outer transaction has an interruption window in which the book has no chapter rows or only a partial new TOC. Several production callers use this two-call pattern; see matrix below.
- Chapter rows contain TOC/resource metadata, not chapter body text. `BookHelp` stores body files under its book cache folder, handles images/EPUB extracted resources, moves cache folders on selected URL/name changes and later sweeps orphaned folders with a transactional Book cleanup snapshot. Content save uses a per-book/chapter version fence; accepted writes may update chapter metadata in the same fence, rejecting stale network content after authoritative replacement.
- `BookChapter.update()` delegates to DAO update unless deferred; image/lyric/danmaku setters persist through that path. Large chapter variables use RuleBigDataHelp rather than being equivalent to the BookChapter.variable JSON field.

### Caller and transaction crosswalk

| Caller family | Path | Persistence boundary / semantics |
|---|---|---|
| Canonical source/book replacement | `replaceBookAfterSourceChange` | Snapshots old ReadRecord before one `appDb.runInTransaction` that inserts/replaces Book and inserts all chapters. Used by ReadBook/ReadManga/Audio source change, BookInfo, bookshelf URL-add/migration, and reader/activity source-change entrypoints. |
| Background bookshelf TOC update | `MainViewModel` | One outer DB transaction re-reads current Book and source identity, syncs metadata, updates/replaces Book, deletes old TOC and inserts new TOC. Cache-folder move and reader notification occur after DB commit. |
| Reader/manga TOC refresh | `ReadBookViewModel`, `ReadMangaViewModel`, `ReadBook`, `ReadManga` | Several refresh branches update/replace Book then call `delByBook` and `insert` as separate DAO calls, without an enclosing transaction in the inspected methods. Some changed-URL branches move BookHelp cache folders afterward. |
| Book info / TOC UI refresh | `BookInfoViewModel`, `TocViewModel` | Local/remote TOC refresh often performs Book update/replace, delete TOC, insert TOC as separate calls; `saveChapterList` inserts only. No cross-call transaction in the inspected methods. |
| External Book API | `BookController.refreshToc` | Reads book/source, obtains local or remote TOC, then delete+insert chapter rows and update Book as separate calls. |
| Cache / export / background | `CacheBookService`, `ExportBookService`, `AutoTaskProtocol` and cache/read callers | Read TOC by bookUrl/index; cache pre-download inserts or updates metadata; export traverses chapter rows and content files; these are not canonical book+TOC transaction owners. |
| Local file import/update | `LocalBook`, `ImportBookViewModel`, shared local import | Uses insertIgnore for identity conflicts; on local file update, deletes old TOC before parsing/publishing regenerated TOC. Parser invalidation and local file ownership are separate from Room row operations. |
| Book delete | `Book.delete`, `BookshelfManageViewModel`, audio/video shelf actions, MainViewModel not-shelf cleanup | Book.delete and BookshelfManage/audio paths snapshot ReadRecord before DAO delete; video delete path directly calls DAO. BookDao handles memo and FK chapter rows; local source files, callbacks, body/cache folder cleanup and ReadRecord/Bookmark ownership remain separate. |
| Backup/restore | `Backup`, `Restore`, `ImportOldData` | Backup snapshots Book rows + BookMemo rows in one Room transaction, then writes bookshelf/memo JSON and separately exports Bookmark, ReadRecord, highlights and other tables. TOC BookChapter rows are not serialized by the inspected bookshelf backup. Restore updates existing Book rows, uses LAN `upsertPreservingVariable`, batches new Books through DAO insert, and restores memo/bookmark/read-record data separately. |

- `Book.migrateTo` maps the current chapter position into the new TOC and carries progress time, group/order, custom and persisted covers, custom intro/tag, canUpdate and readConfig. This is caller-level migration, not an automatic BookDao side effect.
- `BookInfoEditViewModel` wraps Book metadata update, highlight metadata update, and optional Bookmark/ReadRecord name-author rename in one DB transaction; cache-folder move and active-reader object refresh happen after commit.
- BookDao delete does not imply deletion of user-owned bookmarks/read records. Snapshot/rename/restore paths use separate DAOs; their full owner/identity closure remains a separate ReadRecord/Bookmark audit.

### Badcat host owner crosswalk

| Host owner | Identity / persistence | Relationship to upstream Book/BookChapter |
|---|---|---|
| `SourceBookActivity` / nested `SourceChapterActivity` | Fetches Book detail and chapter lists from SourceReadingEngine using `sourceId + bookUrl`; it does not persist canonical Book/BookChapter Room rows. | UI/runtime descriptors, not upstream DAO entities. |
| `FavoriteBooks` in FavoritesActivity | SharedPreferences JSON, keyed by `sourceId + bookUrl`; supports manual remove and folder organization. | Separate favorite owner; source/book removal does not cascade automatically. |
| `BadcatReadingStateRepository` | SharedPreferences progress/history/bookmarks; identities are `sourceId + bookUrl` and `sourceId + bookUrl + chapterUrl`. | Separate progress/history/bookmark owner; no Room FK to source/book descriptors. |
| `FileChapterContentCache` | AtomicFile JSON cache keyed by SHA-256 of length-prefixed sourceId/bookUrl/chapter URL or chapter index; 4 MiB entry cap and 64 MiB total prune budget; stale content may be used as offline fallback. | Derived chapter content cache, not TOC metadata or canonical BookChapter persistence. |
| `RhinoSourceScriptRuntime.clearSourceState` via SourceCatalogActivity | Clears per-source JS globals/scopes, extensions, KV, source file cache, login session and Cookie state across live runtimes. | Does not clear FavoriteBooks, BadcatReadingStateRepository or FileChapterContentCache. |

- Host `FileChapterContentCache.invalidate` is per `sourceId + bookUrl + chapterIndex`; no source-wide/book-wide clear operation was found in the inspected cache implementation. SourceCatalogActivity's source-removal callback clears Rhino state but does not invoke chapter-cache invalidation. Old chapter-cache entries can remain until shared size pruning; same-ID/same-book/same-chapter re-import may therefore encounter old offline fallback content. This is a bounded static risk, not a reproduced stale-read defect.
- Host source deletion deliberately retains favorites and reading progress per SourceCatalogActivity confirmation copy; bookmarks/history are stored in the same separate progress repository and are not cleared by the runtime callback. This is an ownership difference, not a BookDao cascade.
- No dedicated BookDaoTest/BookChapterDaoTest or FileChapterContentCache contract test was found in the bounded GitHub search. Existing named tests above were source-read only; none were run.

### Closed and unresolved

- **Closed in this slice:** Book/BookChapter primary and unique identities/FK; BookDao insert/ignore/update/replace/delete and preservation helpers; BookChapterDao operation set; memo, cover, readConfig, progress migration and chapter body/cache separation; primary TOC replacement caller families; backup/restore inclusion boundary; Badcat progress/favorite/chapter-cache owner crosswalk.
- **Still open:** exhaustive receiver-qualified read caller inventory (the broad `bookDao.` code search reached its 100-result cap); remaining chapter read/update callers and dynamic/reflection/generated callers; direct TOC delete+insert fault injection/process-death behavior; source-change cache-folder migration consistency across all helper callers; Book/BookChapter-to-ReadRecord/Bookmark/highlight/export/cache ownership and deletion semantics; cross-DAO Book/BookChapter/ReadRecord/Bookmark transaction matrix.
- No production/test/Gradle/workflow/DB/schema/UI/data changes. Static GitHub source/caller audit only. No test/build/CI/device/runtime/network/live-source execution.
- **Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.**
- **Next:** continue ReadRecordDao and BookmarkDao owner/identity/snapshot/rename/restore/delete closure, then reconcile the remaining read-only Book/BookChapter receiver rows and chapter-cache invalidation. Do not select a provider or start Stage-1.


## Task 026FK continuation registration — ReadRecordDao / BookmarkDao owner and lifecycle closure (2026-11-29)

- **Parent:** Task 026FK, receiver-qualified DAO/helper caller closure; BookDao/BookChapterDao core identity slice recorded at 82416be0702126c3eceb800815e3ef33032c0aaa.
- **Registration branch / start HEAD:** `integration/legado-upstream-runtime` / `82416be0702126c3eceb800815e3ef33032c0aaa`.
- **Fixed upstream:** `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** reconcile ReadRecord and Bookmark schema/identity/DAO operations, snapshot creation, chapter/source rename, delete, backup/restore, device identity and Book/BookChapter caller boundaries; compare Badcat's SharedPreferences progress/history/bookmark owner without conflating schemas.
- **Scope:** ReadRecordDao, BookmarkDao, ReadRecord/Bookmark entities, Book snapshot/rename extensions, Book/BookChapter delete and source-change callers, backup/restore, history/bookmark UI, and current BadcatReadingStateRepository/FavoritesActivity/SourceBookActivity owner methods and tests.
- **Required evidence:** exact pinned/host blob SHAs; owner key and uniqueness; snapshots vs live progress; bookUrl/name-author/chapterIndex/chapterUrl identity mapping; rename/replace behavior; delete/cascade behavior; device ID and cross-device semantics; transaction boundary; backup/restore filtering and cover payload; caller coverage and unresolved orphan cleanup.
- **Allowed tracked files:** this audit note and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md` only. No product/source/test/Gradle/workflow/DB/schema/UI/data modifications.
- **Evidence method:** static GitHub reads at fixed upstream SHA and current Badcat snapshot; no tests/build/CI/device/runtime/network/live-source execution.
- **Stop conditions:** branch/pin drift; unclear user-data ownership or migration semantics; exact source/caller evidence unavailable; runtime/fault-injection proof needed; or tracked diff outside the two allowed documents.
- **Gate unchanged:** Task 026FK PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- **Next:** inventory DAO operations and direct caller families, then build identity/snapshot/rename/delete/backup transaction matrix. Do not select a provider or start Stage-1.


## ReadRecordDao / BookmarkDao identity, snapshot, rename, delete and backup closure (2026-11-29)

### Exact pinned source and caller evidence

Fixed upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.

| File | Exact blob SHA | Role |
|---|---|---|
| `data/dao/ReadRecordDao.kt` | `5a34a0ec5f491cb3208ec351d5c2300f00862d04` | history aggregation, physical/display metadata, insert/rename/delete/resolve |
| `data/dao/BookmarkDao.kt` | `be19d56f2c0a7a5245573c146bfd359a78970747` | bookmark read/insert/update/rename/delete |
| `data/entities/ReadRecord.kt` | `961637a9da8cf1197afe1c53a76dd9a4da02ba1d` | per-device identity, elapsed-time merge, snapshots, combined-author compatibility |
| `data/entities/Bookmark.kt` | `1093970423bc64d7405a142a75befd23c09ec163` | timestamp identity and chapter/book label snapshot |
| `data/entities/ReadRecordMerge.kt` | `b36c3190887e97bbf06286a9911d84920c6ead8a` | backup restore merge |
| `help/book/ReadRecordCoverCache.kt` | `73bed6193eae367131a28f2729108aba6a653fc6` | persistent history cover copy/request/conditional attach/prune |
| `help/storage/ReadRecordBackup.kt` | `a5f7f4f042d1a9363bd0823c9a17bca6c9c8646f` | history cover backup staging/remapping |
| `ui/book/info/edit/BookInfoEditViewModel.kt` | `9c5d624096a120e82bdc0c27c9c810ad2c3497b0` | transactional Book/Highlight/Bookmark/ReadRecord metadata rename |
| `model/ReadBook.kt` | `2e83d46de8c4351580f0f65e13fe01310d99f3ee` | text-reader elapsed time and snapshot persistence |
| `model/ReadManga.kt` | `eeaf776896ffc63f16ff408485d82be308998d28` | manga elapsed time and snapshot persistence |
| `ui/about/ReadRecordActivity.kt` | `b4c029f2ca1e13fab438ff1252f67ae4499375df` | history aggregation, deletion, legacy-author management |
| `ui/about/ReadRecordEditDialog.kt` | `cbb52a90911badf2616f232fd66145b1a0905868` | display-label rename |
| `ui/book/bookmark/BookmarkDialog.kt` | `25d7f31d2d1254bee4ac5f4b9d786e7f708ec8a4` | bookmark content edit and delete |
| `ui/book/bookmark/AllBookmarkViewModel.kt` | `b2557d3b67bf4348820673e8bdf089c4ee3e70a9` | all-bookmark export |
| `ui/book/toc/TocViewModel.kt` | `e0e49ba80e0fc6d5489b686ddc1e88545541577b` | per-book bookmark export |
| `ui/book/read/ReadBookActivity.kt` | `29d3c6dd3cf75178569416e5e97ec1005d1b1c1b` | create/toggle/delete reader bookmarks |
| `help/storage/Backup.kt` | `174a721b30ea2e52d9cdd4fe01f4cc0bb4a8e7f8` | bookmark/history files and optional cover media |
| `help/storage/Restore.kt` | `bc41f8d8b01d07232c039c7fab1dc3593e66986b` | bookmark insert and per-record merge/identity normalization |

Tests located (not run):

| Test | Exact blob SHA | Coverage |
|---|---|---|
| `androidTest/data/ReadRecordAuthorIdentityTest.kt` | `10b6b01ba4637f88e7412a637cf21c3e2e2b2815` | author/device identity, restore, snapshots and cover lifecycle |
| `androidTest/ui/about/ReadRecordHistoryTest.kt` | `8c17216e92f7c23975ce160382650ddadf531225` | history UI, snapshot, rename/delete and restore |
| `test/data/ReadRecordDeviceScopeTest.kt` | `cb4bec3127275f0d5aaed850a0d322a5048af31c` | device scope and legacy device normalization |
| `test/data/ReadRecordSnapshotContractTest.kt` | `ad9043f64f361ccaae23b3b1d1b165c3171cdaff` | snapshot/deletion/backup caller contract |
| `test/data/entities/ReadRecordMergeTest.kt` | `b1b88c048e20841c0c33105b68d2f62ead2b1909` | restored duration/snapshot/author merge rules |
| `test/data/entities/ReadRecordMetadataTest.kt` | `28919420cadf144daaeeee397219ff431d6cb00e` | old JSON and metadata edit idempotence |
| `test/help/storage/ReadRecordBackupTest.kt` | `5b8cb6278d0ee5d1b521c199969c7fa70635dd9a` | history cover omission/copy/remap |
| `test/data/dao/BookmarkDaoSearchContractTest.kt` | `ca70f12709e660ae883941940a8bef5462137c89` | search content constrained to selected book |
| `test/ui/book/search/SearchReadRecordContractTest.kt` | `b6d40de34ec2996f1f85cff6b992a87a351fd670` | search read-record observation and author identity |
| `test/ui/book/explore/ExploreReadRecordContractTest.kt` | `a9c4c5b73d586d6a29d9675b8895e6c01c3102d5` | discover read-record indicator contract |

Current Badcat snapshot:

| File | Exact blob SHA | Role |
|---|---|---|
| `app/src/main/java/app/badcat/client/BadcatReadingStateRepository.kt` | `916465a757f4430bd17975b4986c352c07d6d413` | progress/history/bookmark SharedPreferences owner |
| `app/src/main/java/app/badcat/client/FavoritesActivity.kt` | `f541e0338f74605e2e86cddaf7b6411b03433ee1` | favorite identity and persistence |
| `app/src/main/java/app/badcat/client/SourceBookActivity.kt` | `15c0585b3a4f6dd44f49792563601caaa39158a0` | book/chapter navigation and progress/bookmark calls |
| `app/src/main/java/app/badcat/client/BookmarkActivity.kt` | `ad301ad390e89e300d0fe4523b0abd1c230ce8bc` | bookmark UI and explicit removal |
| `app/src/main/java/app/badcat/client/ReadingHistoryActivity.kt` | `afdb5dbf6d04a11f8005610ee14375fbe0c0c9bb` | history UI and explicit removal |
| `app/src/main/java/app/badcat/client/SourceCatalogActivity.kt` | `20ca409aa192ce4e2f7a7d6e41de9a8fac059e6b` | source removal and retained-user-data notice |

### ReadRecord identity, transaction and lifecycle

- `ReadRecord` has no Book foreign key. Its physical primary key is `(deviceId, bookName, author)`; indexes support display aggregation and physical name/author lookup. The table stores elapsed readTime, lastRead and snapshot fields (chapter title/index/position/cover), plus `resolvedAuthor`, `displayBookName`, `displayAuthor` and monotonic `metadataEditedAt`.
- `ReadRecordDao.insert(vararg)` is an explicit `@Transaction`. It groups records by physical name/author and, for blank-author rows, resolvedAuthor; selects the newest display metadata; inserts physical rows with REPLACE; and propagates the selected display metadata to matching physical rows. `allShow` groups by display name/author, sums durations across devices, selects max lastRead and displays the newest snapshot.
- `ReadRecord.saveWithCover(book, elapsed)` wraps resolveUnknownAuthor, current-row read, elapsed-time accumulation and DAO insert in one DB transaction. It adds elapsed time to the stored total instead of replacing it with a stale in-memory total; when another session has a later lastRead it retains that session's snapshot. Cover request occurs after commit.
- `Book.saveReadRecordSnapshot` runs a transaction for the current Android device + Book name/author row. It updates chapter index/position/title and display cover from the Book/BookChapter snapshot and retains a local cover copy before the bookshelf row is deleted/replaced. It does not delete the history row.
- `ReadRecordDao.renameBook` changes displayBookName/displayAuthor only, not the physical primary key. It uses a strictly increasing metadataEditedAt so older device backups cannot undo a later label edit. `removeLegacyAuthor` edits a combined legacy author bucket without splitting its historical duration; `resolveUnknownAuthor` fills resolvedAuthor when a later read establishes the author.
- `deleteByBook` deletes all physical device rows sharing display name/author; `clear` removes all history. The UI prunes ReadRecordCoverCache after either operation. Exact-row `delete(vararg)` and generic update remain DAO operations but no separate production direct-delete caller was found in the bounded receiver search.
- `ReadRecordCoverCache` owns persistent copies under externalFiles/readRecordCovers, independent of BookHelp and Glide cache. It bounds concurrent cover downloads, checks the current row still references the expected URL before attaching a downloaded copy, retains local covers during snapshots, and prunes files not referenced by remaining ReadRecord rows. The cover copy/file lifecycle is not a Room foreign key or one atomic DB+filesystem transaction.

### Bookmark identity and caller matrix

- `Bookmark` has no Book/BookChapter foreign key. Its primary key is timestamp `time`; bookName/bookAuthor are non-unique indexed labels; chapterIndex/chapterPos/chapterName and selected text/content are saved as user-owned snapshot data. It does not store bookUrl, source URL or chapter URL.
- `BookmarkDao.insert` uses REPLACE by timestamp; `renameBook` updates all rows matching old bookName/bookAuthor; `delete` removes selected rows. It has no delete-by-book or clear-all helper and no explicit multi-operation transaction wrapper.
- Reader `ReadBookActivity` creates bookmarks from the current Book and chapter position, toggles/removes a selection by chapterIndex/chapterPos range, and observes `flowByBook(name,author)`. `BookmarkDialog` updates saved text/content by reinserting the same timestamp identity or deletes that row. Bookmark list/search/export callers use bookName/bookAuthor; all-bookmark and per-book exports serialize the separate Bookmark rows.
- `BookInfoEditViewModel` wraps Book metadata update, BookHighlight metadata update and optional Bookmark + ReadRecord rename in one outer Room transaction when synchronizeMetadata is enabled. It later repeats ReadRecord display rename in a NonCancellable block after queued reader writes, so a delayed active reading interval cannot restore the old display label. When the user disables metadata synchronization, Bookmark/ReadRecord labels intentionally remain independent of the edited Book labels.
- Book deletion/source replacement does not cascade Bookmark rows or ReadRecord rows. Book.delete/BookshelfManage/audio paths snapshot the current device's ReadRecord before deleting the Book; history and bookmarks remain separately owned user data. Bookmark labels are not automatically migrated by BookDao.replace or replaceBookAfterSourceChange; only the explicit metadata-sync editor path renames them.

### Backup / restore boundaries

- Backup selection separates bookshelf (bookshelf.json/bookGroup.json/bookMemo.json), annotations (bookmark.json/highlight.json/highlightRule.json), and history (readRecord.json/searchHistory.json). ReadRecord cover media is included only when both history and the optional read-record-cover option are enabled.
- Backup snapshots Book rows + BookMemo rows together in one Room transaction, but Bookmark and ReadRecord are read/exported separately. `prepareReadRecordBackup` copies owned readRecordCovers into the archive when selected; otherwise local owned cover paths and inline data URLs are nulled while remote URLs are retained. The archive is not one cross-table snapshot transaction.
- Restore inserts Bookmark rows with REPLACE independently of Book rows and does not filter bookmarks against restored Book URLs (Bookmark has no bookUrl FK). Older ReadRecord JSON with blank deviceId is normalized to the current device ID. Each restored record is merged with the existing physical identity and inserted inside a DB transaction; local-device duration uses max(current,incoming), lastRead uses max, the newest usable chapter snapshot/cover wins, and existing display metadata wins over older backup metadata.
- ReadRecord cover paths are remapped from the archive's readRecordCovers directory into the current installation. History rows intentionally remain meaningful after the Book row is removed; BookMemo restore, by contrast, is filtered to restoredBookUrls.
- Backup/restore concurrency is guarded by the shared backupRestoreMutex, but restore across Books, Bookmarks, ReadRecords, covers and preferences is not one database/filesystem transaction. Process death between the separate restore phases remains unverified.

### Badcat host owner comparison

- `BadcatReadingStateRepository` uses SharedPreferences `badcat_reading_progress`. Last chapter and scroll position are keyed by sourceId+bookUrl(+chapterUrl); bookmarks include sourceId+bookUrl+chapterUrl; history keeps a latest row per sourceId+bookUrl. It has no deviceId/readTime aggregation or Book-name/author snapshot semantics.
- `FavoriteBooks` is a separate SharedPreferences JSON store `badcat_favorites`, keyed by sourceId+bookUrl. It is not part of progress/history/bookmarks.
- `SourceBookActivity` and its nested chapter reader save last chapter, scroll, bookmark and history values; BookmarkActivity and ReadingHistoryActivity offer explicit user removal/clear. SourceCatalogActivity's delete callback clears Rhino runtime state/login/Cookie, while its confirmation explicitly retains favorites and reading progress; the callback does not clear BadcatReadingStateRepository or FavoriteBooks.
- Badcat identity therefore differs from upstream: favorite/progress/bookmark/history include sourceId and bookUrl, whereas upstream Book is keyed by bookUrl, ReadRecord by deviceId+bookName+author, and Bookmark by timestamp plus display labels. They are separate persistence owners and must not be collapsed into a single "book row".
- No BadcatReadingStateRepository/FavoriteBooks dedicated contract test was found in the bounded host search. No host state data or user preferences were changed.

### Closed and unresolved

- **Closed in this slice:** ReadRecord and Bookmark schema/identity/DAO operation sets; device and display identity distinction; elapsed-time/snapshot merge; metadata rename and legacy-author behavior; Book delete/source-change ownership; persistent history-cover lifecycle; backup/restore and optional cover-media rules; primary UI callers; Badcat progress/favorite/bookmark/history owner comparison.
- **Still open:** exhaustive indirect/dynamic/reflection callers; Bookmark behavior under TOC reorder and same-name/author books from different sources; user choice to disable metadata synchronization and resulting orphan-label handling; restore process-death/failure injection across independent data phases; ReadRecordCoverCache file/DB race behavior under concurrent delete/restore; cross-DAO highlight/memo/export/cache owner matrix; remaining receiver-qualified Book/BookChapter read callers and other DAO/helper rows.
- Existing upstream tests listed above were located but not run. No production/test/Gradle/workflow/DB/schema/UI/data changes. Static GitHub source/caller audit only; no test/build/CI/device/runtime/network/live-source execution.
- **Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.**
- **Next:** continue the remaining Book/BookChapter read and mutation caller closure, then BookHighlight/memo and chapter resource/cache ownership; keep cross-domain restore/fault-injection gaps open. Do not select a provider or start Stage-1.


## Task 026FK continuation registration — BookMemoDao / BookHighlightDao owner and lifecycle closure (2026-11-29)

- **Parent:** Task 026FK, receiver-qualified DAO/helper caller closure; ReadRecord/Bookmark slice recorded at 214ca4abcc27eb6de9313db9d605e702c419896e.
- **Registration branch / start HEAD:** `integration/legado-upstream-runtime` / `214ca4abcc27eb6de9313db9d605e702c419896e`.
- **Fixed upstream:** `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** reconcile BookMemoDao and BookHighlightDao schema/identity, insert/update/delete/restore/export behavior, Book replace/delete and BookInfo metadata rename callers, cover/resource ownership, and current Badcat equivalents or explicit product-feature gaps.
- **Scope:** BookMemo/BookHighlight entities and DAOs; Highlight/HighlightRule/Anchor helpers and UI; BookMemo dialog/export; BookDao insert/replace/delete and BookInfoEditViewModel metadata transactions; Backup/Restore and existing migration/contract tests; current Badcat reader selection/bookmark/favorite and source-content cache owner map.
- **Required evidence:** exact pinned/host blob SHAs; primary keys and FKs; owner identity (bookUrl vs bookName/author vs chapter URL/anchor); replacement/delete/rename semantics; transaction boundaries; restore filtering and conflict resolution; highlight anchor migration/rebind behavior; memo timestamp merge and tombstone semantics; file/cover/cache dependencies; production caller families and tests.
- **Allowed tracked files:** this audit note and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md` only. No product/source/test/Gradle/workflow/DB/schema/UI/data modifications.
- **Evidence method:** static GitHub reads at fixed upstream SHA and current Badcat snapshot; no tests/build/CI/device/runtime/network/live-source execution.
- **Stop conditions:** branch/pin drift; unclear annotation/memo ownership or data migration; exact caller evidence unavailable; runtime/fault-injection proof needed; or tracked diff outside the two allowed documents.
- **Gate unchanged:** Task 026FK PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- **Next:** inventory entity/DAO declarations and receiver-qualified callers, then build replace/delete/rename/backup transaction matrix. Do not select a provider or start Stage-1.


## BookMemoDao / BookHighlightDao owner, replacement and anchor closure (2026-11-29)

### Exact pinned source and caller/test evidence

Fixed upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.

| File | Exact blob SHA | Role |
|---|---|---|
| `data/dao/BookMemoDao.kt` | `ff4c8d6cdc03cf92804f092c142889d24d03486a` | memo read/save/restore/tombstone operations |
| `data/dao/BookHighlightDao.kt` | `a1ed57af637bc24149d32befa232e382e71d9b8f` | annotation read/search/insert/update/delete/anchor mutations |
| `data/entities/BookMemo.kt` | `83f4e358e58fdc19274c747ff8b74f815bdd12e0` | bookUrl identity and intentional no-FK owner |
| `data/entities/BookHighlight.kt` | `7532c6de312b1f4553463919aea945a17bc9e2c9` | time identity, book/chapter URL owner, text/layout anchor |
| `data/entities/HighlightRule.kt` | `6a82c004f4700b69dcc6f08c91907c317a02a7eb` | separate automatic-rule entity (not a manual BookHighlight) |
| `ui/widget/dialog/BookMemoDialog.kt` | `c40917073debb49a2ffc2525e564b53a1726ce0f` | live memo editor/save/clear |
| `ui/book/toc/HighlightFragment.kt` | `20da96dae7bb165ef535d89867fe96cb11aa467c` | per-book annotation flow/search and chapter URL mapping |
| `model/ReadBook.kt` | `2e83d46de8c4351580f0f65e13fe01310d99f3ee` | manual highlight insert/update/delete, legacy anchor binding |
| `ui/book/read/page/ContentTextView.kt` | `57c2dfa1d05fe83e5cfba3fe2259968432c23811` | selection/tap/long-press annotation creation and interaction |
| `ui/book/info/edit/BookInfoEditViewModel.kt` | `9c5d624096a120e82bdc0c27c9c810ad2c3497b0` | Book/Highlight/Bookmark/ReadRecord metadata transaction |
| `help/storage/Backup.kt` | `174a721b30ea2e52d9cdd4fe01f4cc0bb4a8e7f8` | memo/highlight export |
| `help/storage/Restore.kt` | `bc41f8d8b01d07232c039c7fab1dc3593e66986b` | memo filter/restore and legacy highlight owner/style conversion |
| `data/dao/BookDao.kt` | `1bbdd64cfe9ee60254837aef795a2063125cea82` | Book REPLACE/delete and memo copy/delete SQL |

Tests located (not run):

| Test | Exact blob SHA | Coverage |
|---|---|---|
| `androidTest/data/BookMemoTest.kt` | `048cf41519defb968f4b783051a6420ac4bf631f` | memo replacement/migration, restore timestamp, orphan rejection, delete and rollback |
| `androidTest/ui/widget/dialog/BookMemoDialogTest.kt` | `3b58e236b8d7e4524da93f7d3dc55b200fe994bb` | markdown edit/clear, recreation and LAN restore without tombstone resurrection |
| `test/data/entities/BookHighlightTest.kt` | `568ab2aeb72c4e13f488cdee85842d5a66497f1e` | style serialization, legacy owner binding and pinned title-length anchors |
| `test/model/ReadBookHighlightIsolationTest.kt` | `889bf4dea7d3a22e770d991fd9d938381743d48f` | book/chapter owner isolation, stable chapter URL after reorder, legacy binding |
| `test/ui/book/toc/HighlightTocIntegrationTest.kt` | `0e59c9467514f6210985966ff7aa0dd41f8cf173` | TOC reorder, stable anchor resolution, highlight search and navigation |
| `test/help/storage/HighlightBackupCompatibilityTest.kt` | `a71daa165fe140cfae593fc017b704ef85489bd8` | legacy style/rule conversion and automatic rule backup |
| `test/ui/book/read/ManualHighlightActivityTest.kt` | `e620ec1a37b97217fa795534d2ad250feb7e895c` | highlight editor lifecycle, metadata sync and legacy chapter rebinding |
| `androidTest/ui/book/read/HighlightTriggerUiTest.kt` | `23d6130564a39baaf3a0565ab7ca9b564f3ca3b0` | tap/long-press selection, notes, duplicate text positions and UI behavior |
| `androidTest/ui/book/read/ReaderSourceReimportUiTest.kt` | `5a6ad327ce3b13c3e73c9f0424fa9572d728fca6` | memo retained across source reimport/recreation |

### BookMemo owner and transaction contract

- `BookMemo` is keyed by `bookUrl` and intentionally has no cascading FK: import REPLACE of a Book row must not erase the memo automatically. `BookMemoDao.get/flow` read by URL; `all()` inner-joins Books, so only memos whose Book currently exists are included in backup.
- `BookMemoDao.save` is `@Transaction`: it requires the Book to exist, reads the prior memo and writes `updatedAt = max(now, previous.updatedAt + 1)`. Clearing content writes an empty but newer dated row (tombstone), preventing an older backup from restoring text the user explicitly cleared.
- `BookMemoDao.restore` is `@Transaction` and accepts a memo only if its Book exists and incoming updatedAt is strictly newer than the current memo. The caller additionally filters the archive to `restoredBookUrls`.
- `BookDao.insert(REPLACE)` and `BookDao.replace` explicitly copy the newer memo from old URL to new URL when a same-name/author book identity moves; old memo is deleted only after copy. `BookDao.delete` manually deletes the memo before deleting Book. This is why the missing FK is intentional rather than an orphan-cleanup omission.
- BookMemo is included in bookshelf backup `bookMemo.json`; restore is sequenced after Book rows so `hasBook` succeeds. The memo dialog uses the transactional save API, not direct entity insertion. Empty tombstones are retained by backup because they are real dated rows.

### BookHighlight owner, anchor and transaction contract

- `BookHighlight` is keyed by timestamp `time`, indexed by `bookUrl`, and has no Book/BookChapter FK. It stores stable `bookUrl` and `chapterUrl` owners plus mutable chapterIndex, chapterPos/chapterPosEnd, chapterName, selected text, note and style. It is not the same table as automatic `HighlightRule`.
- `BookHighlightDao` exposes all/by-book/flow/search reads; REPLACE insert; entity update/delete; metadata update by bookUrl; conditional chapterUrl binding for selected timestamps where chapterUrl is blank; and one-time pinning of layoutTitleLength where the stored value is unknown. No explicit multi-operation `@Transaction` wrapper or delete-by-book operation is present.
- `ReadBook.addHighlight/updateHighlight/removeHighlight` persist manual annotations and update the active in-memory list. `HighlightFragment` observes only the current bookUrl, maps chapterUrl to the current TOC index and orders by body position/time. Tests confirm chapterUrl wins after TOC reorder; mutable directory index is only a legacy fallback.
- `BookHighlight.layoutTitleLength` pins the rendered chapter-title prefix so stored layout positions can be converted back to body positions after title/layout changes. `pinLayoutTitleLength` only changes an unknown value. `ReadBook` binds legacy highlights with missing bookUrl/chapterUrl only when the current book/chapter metadata matches, then persists chapterUrl asynchronously. Restore resolves a missing bookUrl by exact bookName/author and a missing chapterUrl by chapterIndex plus exact chapterName; unresolved owners remain blank rather than being guessed.
- `BookInfoEditViewModel` updates BookHighlight bookName/bookAuthor by bookUrl inside the Book metadata transaction. Book URL replacement does not migrate BookHighlight.bookUrl; BookDao.replace only moves memo. Book deletion does not cascade highlights, and the DAO has no delete-by-book helper. Highlights can therefore remain stored under an old bookUrl and are included in the global highlight backup; whether this retention is intended for removed/replaced books remains a product-owner decision.
- `BookHighlightDao.insert` is used by ReadBook manual annotation and Restore; update/delete by ReadBook; metadata rename by BookInfoEditViewModel; legacy anchor bind/pin by ReadBook. Backup serializes all highlight rows; restore applies legacy style/owner mapping and inserts rows without filtering to currently restored books. This differs from BookMemo's explicit existing-book filter.

### Badcat host feature boundary

- Bounded host search found no equivalent persistent book memo or text-highlight/annotation entity/DAO/UI. Badcat has chapter-position bookmarks and reading progress in `BadcatReadingStateRepository`, plus FavoriteBooks; those are not equivalent to BookMemo markdown notes or BookHighlight text ranges/styles/notes.
- Host source content cache stores rendered chapter content, not annotation records. SourceCatalogActivity source removal clears runtime state but does not manage a BookMemo or BookHighlight owner because neither host feature is present in the inspected implementation.
- No host memo/highlight data was created or modified. No Badcat contract tests for these absent features were found in the bounded search.

### Closed and unresolved

- **Closed in this slice:** BookMemo/BookHighlight identity and DAO operation sets; memo tombstone/restore/URL migration semantics; Book deletion cleanup for memos; manual highlight chapterUrl/layout anchor semantics; metadata rename caller; legacy restore owner/style conversion; backup inclusion; current Badcat feature delta.
- **Still open:** whether BookHighlight should migrate or be pruned on Book URL replacement/deletion; whether orphaned highlight rows are intentionally retained and how export/import should represent them; BookMemo backup/restore crash window across Book and memo phases; concurrent BookMemo edit vs URL replacement; all automatic HighlightRule DAO and runtime owner/caller rows; dynamic/reflection callers; remaining Book/BookChapter read callers and chapter resource/cache cleanup.
- Existing upstream tests listed above were located but not run. No production/test/Gradle/workflow/DB/schema/UI/data changes. Static GitHub source/caller audit only; no test/build/CI/device/runtime/network/live-source execution.
- **Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.**
- **Next:** inventory HighlightRuleDao and remaining Book/BookChapter read/cleanup callers, then reconcile chapter resource/cache owner lifecycle. Do not select a provider or start Stage-1.


## Task 026FK continuation registration — HighlightRuleDao and chapter resource/cache lifecycle (2026-11-29)

- **Parent:** Task 026FK, receiver-qualified DAO/helper caller closure; BookMemo/BookHighlight slice recorded at 8bbab30d52856a9057a8b9d669832bf3bdf61ebb.
- **Registration branch / start HEAD:** `integration/legado-upstream-runtime` / `8bbab30d52856a9057a8b9d669832bf3bdf61ebb`.
- **Fixed upstream:** `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** close automatic HighlightRule DAO and runtime caller families; reconcile Book/BookChapter resource metadata, image/EPUB/lyric/danmaku/large-variable stores, BookHelp body/cache-folder operations, cache cleanup snapshot callers and Badcat chapter content cache invalidation.
- **Scope:** HighlightRuleDao/entity/editor/matcher/restore; BookChapter metadata mutations and body/resource helpers; BookHelp, CacheManager, RuleBigDataHelp, image/EPUB cache, cache cleanup jobs, reader TOC refresh and export/cache service callers; host FileChapterContentCache and Rhino source-state invalidation.
- **Required evidence:** exact pinned/host blob SHAs; rule identity/replaceAll/delete behavior; chapter URL/index ownership; resource metadata write callers; cache key and filesystem owner; save-fence/version behavior; invalidation/prune/delete call graph; process-death and stale-write boundaries; tests and CI evidence (if any).
- **Allowed tracked files:** this audit note and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md` only. No product/source/test/Gradle/workflow/DB/schema/UI/data modifications.
- **Evidence method:** static GitHub reads at fixed upstream SHA and current Badcat snapshot; no tests/build/CI/device/runtime/network/live-source execution.
- **Stop conditions:** branch/pin drift; unclear resource ownership or stale-data safety; exact caller evidence unavailable; runtime/fault-injection proof needed; or tracked diff outside the two allowed documents.
- **Gate unchanged:** Task 026FK PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- **Next:** inventory HighlightRule and resource/cache operations/callers; separate persistent data from derived files and runtime memory. Do not select a provider or start Stage-1.


## HighlightRuleDao and chapter resource/cache owner lifecycle (2026-11-29)

### Exact pinned source and caller evidence

Fixed upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.

| File | Exact blob SHA | Role |
|---|---|---|
| `data/dao/HighlightRuleDao.kt` | `a897b197924629190f71a90da8bd48552153a4b9` | rule CRUD, import merge, reorder and restore replaceAll |
| `data/entities/HighlightRule.kt` | `6a82c004f4700b69dcc6f08c91907c317a02a7eb` | rule identity, UUID, scope, style and sort order |
| `help/HighlightRuleMatcher.kt` | `8e251482117c4551732d597ed2ef5552d8a2170c` | regex execution, cancellation, timeout and match cap |
| `ui/highlight/HighlightRuleViewModel.kt` | `bbdc90764636593f24b35c10570976bb412f8420` | rule mutation and reader reload |
| `ui/highlight/HighlightRuleActivity.kt` | `8842607124e24ce399fe07d8b2d01fb50ffd0df9` | rule import/export and activity lifecycle |
| `ui/association/ImportHighlightRuleViewModel.kt` | `4a05ea97a2a850b404ba575d3420e7e39d5ffd31` | UUID-based import preview/selection |
| `model/ReadBook.kt` | `2e83d46de8c4351580f0f65e13fe01310d99f3ee` | enabled rule scope loading and in-reader version invalidation |
| `data/entities/BaseBook.kt` | `a469dcd99da68d3951a034c5715327e9f4c91900` | large variable access bridge |
| `help/RuleBigDataHelp.kt` | `d17e10d9f02f1346725ca4b439a5192ba6e70696` | per-book/per-chapter big variable file owner and cleanup |
| `help/book/BookChapterExtensions.kt` | `56127ba09c4f6edc4141c285715b27b98afdf497` | chapter danmaku/big-variable helpers |
| `help/book/BookHelp.kt` | `78e9e82b67145b835678c7aa1111eaf1631b77d2` | body/image/EPUB cache, save fence, clear/move/sweep |
| `help/book/ResourceCacheFiles.kt` | `7f68b03a2f06d436804e296c736a8c0c49d1b43f` | staged file replacement and exception rollback |
| `help/book/ResourceRefresh.kt` | `e0575685d81c066b6264729fc00758b0425e28d9` | staged reader/shelf body+image+metadata refresh |
| `model/CacheBook.kt` | `f1c24dc905664b592a04daccc4e09ae6e8578409` | batch/single chapter cache and resource generation |
| `help/CacheManager.kt` | `9575697d8ed60c0864aa3fd52d548ba059054205` | distinct generic memory/Room/ACache stores |
| `App.kt` | `71b83735b9a41fe0a459fee3a2175fa7518215b8` | startup invalid-book cleanup |
| `ui/book/read/page/provider/TextChapterLayout.kt` | `c60ed69d6a78201f2e918471d53f7147f25db083` | chapter word-count persistence |
| `data/dao/BookChapterDao.kt` | `91c812847908e637343613d7ef43248611efd3e9` | chapter content/resource metadata writes |
| `data/dao/BookDao.kt` | `1bbdd64cfe9ee60254837aef795a2063125cea82` | cache cleanup snapshot |

Tests located (not run):

| Test | Exact blob SHA | Coverage |
|---|---|---|
| `test/data/dao/HighlightRuleDaoContractTest.kt` | `4655da2d5a39192cec53b6be0abbc87fae5aaf04` | empty-scope safety, replaceAll restore, stable rule order |
| `androidTest/data/HighlightRuleGroupTest.kt` | `7640556f03fae875502e4bf4d2bc5a1d8cdc3cec` | group mutation and reorder |
| `test/help/book/ResourceCacheFilesTest.kt` | `02f7fb1fc6960d5e79db385be64b6e80e57a4aba` | staged file rollback on replacement/metadata failure |
| `test/help/book/ContentSaveFenceTest.kt` | `345872018dc4722047513166fd0a355ec48c7a32` | authoritative version fence and chapter metadata write guard |
| `androidTest/help/book/ContentReversalCacheTest.kt` | `448b4e492a505dd211dfc799e7c6fe6d1ff44ced` | resource generation, stale response, image invalidation and cache state |
| `androidTest/ui/book/read/ContentReversalUiTest.kt` | `496085c8d9ae975be8f522a977bedee2c5e542d1` | reader refresh/reversal lifecycle |
| `androidTest/model/webBook/BatchContentDownloadTest.kt` | `81e4debe9194d3a9c6590be29c4fdcc5565349f7` | single/batch download queue and cancellation |

Current Badcat cache/runtime evidence:
- `app/src/main/java/app/badcat/client/runtime/FileChapterContentCache.kt` blob `5859e7d2a92e5a8b30c0d8cde7f36a24f0d7b921` (sourceId/bookUrl/chapterUrl-or-index cache key, per-chapter invalidation, no bulk source/book clear).
- `app/src/main/java/app/badcat/client/SourceCatalogActivity.kt` blob `20ca409aa192ce4e2f7a7d6e41de9a8fac059e6b` (source removal callback).
- `app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt` blob `879d6ed978894b16271cf5207348176fd040eda7` (runtime state clear; does not own FileChapterContentCache).

### Automatic HighlightRule contract

- `HighlightRule` uses auto id plus unique UUID. UUID is the stable import/move identity; local id is preserved when imported rule UUID matches. Rules are ordered by sortOrder/id and scoped by name/origin substring; empty name/origin do not accidentally match every non-empty scope.
- `importRules` is `@Transaction`: validates canonical unique UUIDs, merges imported rows by UUID, preserves local IDs and unimported local rules, inserts new rules with id=0, and normalizes order. `move` is transactional. `moveGroup` and `deleteGroup` are single SQL statements. `replaceAll` is transactional full replacement and is used by backup restore; it is not the same as user import merge.
- Import UI parses/normalizes rules and previews by UUID; selected rules call importRules. Rule activity exports JSON and calls reader reload after mutation. Backup stores automatic rules separately in `highlightRule.json`; restore uses replaceAll.
- `ReadBook.loadHighlightRules(book)` invalidates prior match jobs, queries enabled rules for current book name/origin, stores bookUrl and increments highlightRulesVersion. TextChapter match work is versioned/cancellable; HighlightRuleMatcher applies bounded regex execution, disables or reports timed-out rules, and caps match output to prevent unbounded rendering. This automatic rule engine is distinct from manually persisted BookHighlight rows.

### Chapter resource, body and large-variable ownership

- `BookChapterDao.updateContentMetadata` is used by accepted BookHelp content saves; `updateResourceMetadata` is used by staged resource commit; `upWordCount` is called by content/layout processing. These update chapter metadata rows only. Chapter body text, reverse markers, image resources and EPUB extraction remain files under BookHelp's book cache folder; BookChapter is TOC/resource metadata, not body storage.
- Content files use `BookChapter.getFileName()` = zero-padded chapter index + title MD5 + suffix. ContentSaveFence tokens are keyed by bookUrl + chapterIndex and include folder/file identity. `saveContent` checks the current token before publishing body/metadata; `delContent` advances the fence before deleting body and reverse marker. `saveText`/authoritative replacement advances the fence and prevents older network writes from restoring old content.
- `refreshBookResources` stages chapter bodies and images, verifies the request/generation is still current, then swaps files through ResourceCacheFiles while committing chapter metadata/word counts in a Room transaction. ResourceCacheFiles restores old files on caught exceptions. This is exception-safe staging, not proof against process death between filesystem moves and DB commit.
- `CacheBook` serializes per-book download queues and resource refresh, validates content tokens before publishing, and invalidates chapter tickets after accepted refresh. The reader and shelf share this resource-refresh path for explicit body/image refresh.
- `BookHelp.clearInvalidCache` uses BookDao's transactional cache-cleanup snapshot and removes whole-book body/image/EPUB folders for books no longer present; App startup invokes it and RuleBigDataHelp.clearInvalid. `BookHelp.updateCacheFolder` moves the folder when book display folder identity changes. `BookHelp.clearCache(book)` deletes the folder directly; no explicit contentSaveFence-wide invalidation is visible in that method.
- `RuleBigDataHelp` stores large book variables and chapter variables in a separate per-book/per-chapter file tree keyed by MD5(bookUrl), MD5(chapterUrl) and variable key. Small variables remain in BookChapter.variable JSON; danmaku uses the chapter big-variable path. `clearInvalid` runs at app startup and removes book directories whose bookUrl no longer exists. It does not prune individual chapter directories for a still-existing Book, and BookChapterDao.delByBook does not itself delete these files.
- TOC replacement callers do not share one cleanup policy. MainViewModel wraps Book+TOC rows in one DB transaction, then updates reader state; direct reader/info/API/local TOC paths often perform Book update/replace, delByBook and insert as separate calls. The TOC refresh callback clears in-memory TextChapter/loading state, but it does not itself clear BookHelp disk content or advance per-chapter content fence tokens.
- Because body filenames and content tokens use bookUrl/index/title rather than chapterUrl, a same-index/same-title chapter URL change can potentially reuse prior body cache or leave an older in-flight response eligible until a path explicitly invalidates that chapter. This is a static stale-content risk to test, not a reproduced defect. Explicit resource refresh and delContent paths have stronger per-chapter fencing.
- `BookHelp.clearCache(book)` is a filesystem deletion and does not visibly invalidate all outstanding content tokens; a concurrent old save could recreate cache after a clear. Whole-book cache cleanup uses a stable DB snapshot but is not synchronized with every external file writer. Process-death/concurrent-write proof remains open.
- `RuleBigDataHelp.clearInvalid` is book-level only: deleting a Book is eventually cleaned at app startup, but deleting/replacing TOC rows for a still-live Book can leave chapter-scoped big variables/danmaku until explicitly overwritten or the whole Book disappears.
- Generic CacheManager memory/Room/ACache namespaces remain separate from BookHelp body files and RuleBigDataHelp variable files; do not treat any one cleanup helper as a global cache purge.

### Badcat comparison and unresolved lifecycle

- Badcat FileChapterContentCache is a separate AtomicFile content cache keyed by sourceId + bookUrl + chapterUrl/index, with per-chapter invalidation and bounded size pruning. It has no bulk clearSource/clearBook method in the inspected implementation. SourceCatalogActivity removal calls RhinoSourceScriptRuntime.clearSourceState, which clears script globals/extensions/KV/files/login/Cookie but does not invoke FileChapterContentCache invalidation.
- Badcat's chapter cache therefore has a more source-aware key than upstream BookHelp's index/title file key, but it can retain stale offline fallback entries after source removal/replacement until pruning or explicit per-chapter invalidation. This is an unverified stale-cache risk; no live reproduction was run.
- No dedicated RuleBigDataHelp cleanup test or Badcat FileChapterContentCache invalidation contract test was found in the bounded search. Tests listed above were located but not run.

### Closed and unresolved

- **Closed in this slice:** automatic HighlightRule DAO import/replace/move/group operations and reader scope invalidation; chapter content/resource metadata write callers; BookHelp staged file+DB replacement; content save fence; RuleBigDataHelp key ownership and startup pruning; whole-book cache cleanup snapshot; Badcat chapter-cache owner/callback crosswalk.
- **Still open:** whether all HighlightRule mutation callers refresh active readers; process death during staged resource file swap; clearCache/updateCacheFolder races with in-flight content saves; stale chapter cache after same-index/same-title URL change; chapter-level RuleBigDataHelp cleanup when TOC changes; source/book bulk invalidation in Badcat; exhaustive Book/BookChapter read callers and dynamic/reflection paths.
- Existing upstream tests listed above were located but not run. No production/test/Gradle/workflow/DB/schema/UI/data changes. Static GitHub source/caller audit only; no test/build/CI/device/runtime/network/live-source execution.
- **Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.**
- **Next:** finish remaining receiver-qualified Book/BookChapter read/cleanup and HighlightRule callers, then reconcile CacheDao/ACache and export/restore owner matrix. Do not select a provider or start Stage-1.


## Task 026FK continuation registration — CacheDao / ACache and book/chapter export-restore owner matrix (2026-11-29)

- **Parent:** Task 026FK, receiver-qualified DAO/helper caller closure; HighlightRule/resource/cache slice recorded at 3bd3bfbb8a7586f3d2b1cef18aeb894f6aa8a02d.
- **Registration branch / start HEAD:** `integration/legado-upstream-runtime` / `3bd3bfbb8a7586f3d2b1cef18aeb894f6aa8a02d`.
- **Fixed upstream:** `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** reconcile CacheDao and ACache operation families with owner/key namespaces, TTL/eviction, source/book/chapter cleanup callers, backup/restore inclusion, export/import, and Badcat file-cache/runtime-state stores; finish the receiver-qualified read/cleanup matrix for Book/BookChapter.
- **Scope:** CacheDao, Cache entity/ACache wrappers, BookHelp/CacheManager/RuleBigDataHelp callsites, BookMemo/ReadRecord/Bookmark/Highlight/Book/BookChapter backup/restore, chapter export/cache services, source cache invalidation and current Badcat FileChapterContentCache/SourceScriptRuntime/reading state stores.
- **Required evidence:** exact pinned/host blob SHAs; cache key owner and namespace; persistence tier (memory/Room/ACache/file/preferences); read/write/delete/clear/expiry operations; transaction boundary; cleanup call graph; export/restore filters and conflict handling; orphan/stale data behavior; test and CI status.
- **Allowed tracked files:** this audit note and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md` only. No product/source/test/Gradle/workflow/DB/schema/UI/data modifications.
- **Evidence method:** static GitHub reads at fixed upstream SHA and current Badcat snapshot; no tests/build/CI/device/runtime/network/live-source execution.
- **Stop conditions:** branch/pin drift; unclear owner/key namespace or destructive cleanup semantics; exact caller evidence unavailable; runtime/fault-injection proof needed; or tracked diff outside the two allowed documents.
- **Gate unchanged:** Task 026FK PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- **Next:** inventory cache DAO declarations, direct callers, backup/restore and cleanup/expiry paths; separate memory, Room, ACache, book files, rule variables and host file cache. Do not select a provider or start Stage-1.


## CacheDao / ACache and book/chapter export-restore owner matrix (2026-11-29)

### Exact pinned upstream evidence

Fixed upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`.

| File | Exact blob SHA | Evidence role |
|---|---|---|
| `data/dao/CacheDao.kt` | `2d6ababf7c317367c9d0fc71034e060ef6bc2ce3` | Room cache CRUD, source-variable prefix queries and expiry delete |
| `data/entities/Cache.kt` | `f9687dea7c8d909b6f8062a670762312bb301b9c` | unique key, value, epoch-ms deadline |
| `help/CacheManager.kt` | `9575697d8ed60c0864aa3fd52d548ba059054205` | Room/memory/ACache tier router and WebCacheManager JS bridge |
| `utils/ACache.kt` | `0c5f9d052d00cca1932e6eb058be25bc09969f2c` | named file caches, embedded TTL, size/LRU eviction |
| `data/AppDatabase.kt` | `d3d516c7b3e73ef4ab3beb373e8e8ec3d03c204c` | Cache entity/DAO registration |
| `App.kt` | `71b83735b9a41fe0a459fee3a2175fa7518215b8` | startup expired Cache row cleanup |
| `help/source/SourceHelp.kt` | `09145629dfb8d92772cf5fa339fda5ed33fb555d` | canonical BookSource/RssSource cache-variable deletion transaction |
| `data/entities/BaseSource.kt` | `9f5174d7ad6cb74a7e6b2d1f9260d90e3e8e6baa` | source variable, userInfo, loginHeader and `v_<source>_<key>` owners |
| `utils/InfoMap.kt` | `8c7b3515ada5e39e51aa83b61b81c6b81ecfb0a0` | `infoMap_<source>` persistent owner |
| `help/JsExtensions.kt` | `f6808edd2a0d312e8bd13649935dea444cb82581` | downloaded-file path mapping in CacheManager plus physical file cache |
| `help/http/BackstageWebView.kt` | `285f229ff2f9f00e7588b221a8543a2879bafe86` | WebCacheManager JS bridge caller |
| `help/source/BookSourceExtensions.kt` | `e81118c3dc32b6c708d5c762f44739a0346f53e5` | named `explore` ACache plus process-memory explore map |
| `help/source/RssSourceExtensions.kt` | `79d1a96b91f073125250b6cd8be3cccf8f3e07aa` | named `rssSortUrl` ACache |
| `model/SharedJsScope.kt` | `dab7770d746c851c06ad05c08a35a2866a6100b3` | named `shareJs` ACache for downloaded jsLib |
| `help/DirectLinkUpload.kt` | `43f488b224f56dfb77d8796e8258997caf90062d` | filesDir ACache config with explicit backup/restore |
| `help/storage/Backup.kt` | `174a721b30ea2e52d9cdd4fe01f4cc0bb4a8e7f8` | selected archive members, Room snapshots, runtime cache encryption |
| `help/storage/Restore.kt` | `bc41f8d8b01d07232c039c7fab1dc3593e66986b` | cache parser, source cache merge, book/memo/bookmark/read-record restore |
| `help/storage/BackupConfig.kt` | `2b63f5e0725114a859af203721e62de6061ece3a` | opt-in backup keys and ignore controls |
| `help/storage/BackupMedia.kt` | `87cd10b15759c281ca1c1c5b646df614c53a6148` | covers/background/read-record-cover media only |
| `help/book/BookHelp.kt` | `78e9e82b67145b835678c7aa1111eaf1631b77d2` | book_cache/epub/images folder and cleanup |
| `data/dao/BookDao.kt` | `1bbdd64cfe9ee60254837aef795a2063125cea82` | transactional cache-cleanup snapshot |
| `data/entities/BookCacheInfo.kt` | `acb989b5f8c93155464e4db19049a78f5b08310b` | book cache folder identity projection |
| `ui/book/cache/CacheViewModel.kt` | `2453879c0472eb79abc17fc91f9c897314088bc9` | cached chapter file/TOC projection |
| `ui/book/cache/CacheActivity.kt` | `a85d5eae0d29878abd3e7a9de50e087658d1bdae` | manual chapter download and book export UI |
| `model/localBook/LocalBook.kt` | `05054759f908c1af8ddec6163b7556f46bc9e0b8` | explicit book-file backup omission note |
| Tests (located, not run): `CacheManagerTtlContractTest.kt` | `ae3272729de72dd688922f39af64806d32e0cafb` | deadline/memory promotion/monitor contract |
| Tests (located, not run): `RuntimeSourceCacheBackupTest.kt` | `ce63f2682193f7154d57570af73dd84440946de3` | source cache parser/encryption/opt-in/merge/LAN contract |
| Tests (located, not run): `BackupMediaTest.kt` | `cf29236fe118681c922c653e08e547bbb187970f` | selected media archive/restore |
| Tests (located, not run): `BackupOptionsTest.kt` | `020697699e45703155bff40a0f0c000a13f3add2` | archive restore/options/history |
| Tests (located, not run): `LanBackupTransferTest.kt` | `ad902eaf8943b89124d0e35b5560da75197cb81c` | LAN backup exclusion and archive validation |

### Cache owner / tier / operation matrix

| Owner / API | Persistence tier and key shape | Read/write/expiry | Delete/cleanup and caller closure |
|---|---|---|---|
| `CacheDao` / `Cache` | Room table `caches`, unique primary key `key`, nullable string value, deadline epoch-ms; `0` means no expiry | DAO raw `get(key)`; deadline-filtered `get(key, now)`; REPLACE insert; CacheManager reads manually check deadline | exact-key delete; `clearDeadline(now)` deletes expired rows at app startup; source-variable prefix delete below |
| `CacheManager` ordinary values | Room + 50 MiB process LRU | permanent values (`saveTime=0`) write Room and promote string to memory; timed values write Room and evict memory; reads promote only non-expiring values; `onlyDisk` bypasses memory | synchronized put/get/delete. Delete clears Room row, memory key and only the default ACache directory key |
| `CacheManager` byte/file APIs | default `ACache.get()` at cacheDir/ACache | ByteArray `put`/getByteArray and `putFile`/getFile; TTL is embedded in the file payload | CacheManager.delete removes same key from default ACache; no relationship to Room row transaction |
| `AppCacheManager` | process-only 50 MiB LRU for generic memory values; separate 4-entry QueryTTF LRU | source variables may be duplicated in memory after Room reads/writes | `clearSourceVariables()` globally removes keys beginning `v_`, `userInfo_`, `loginHeader_`, `sourceVariable_`, `infoMap_`; it is not per-source |
| `BaseSource` / `InfoMap` | Room Cache keys `userInfo_<source>`, `loginHeader_<source>`, `sourceVariable_<source>`, `v_<source>_<name>`, `infoMap_<source>` | BaseSource exposes these values to source rules; InfoMap persists its JSON map via CacheManager | canonical SourceHelp source deletion removes these key families from Room and then clears all matching memory prefixes |
| Web/JS `WebCacheManager` and `BaseSource.cache` | WebView JS interface and source-script binding; arbitrary caller-provided keys route into CacheManager | attached in BackstageWebView, browser, video, RSS read, book info and bottom WebView; JS may choose arbitrary key names and TTL | generic keys are not intrinsically source-scoped; complete ownership/deletion closure is open for dynamic source scripts and aliases |
| ACache default | app cacheDir/ACache; default 50 MB, max count Integer.MAX_VALUE; files named by key hashCode | file/string/byte/bitmap/Serializable; TTL header embedded and checked lazily on read; read updates last-use timestamp; size LRU eviction | remove(key), clear(); no single global callsite for clear found |
| ACache named directories | `explore`, `rssSortUrl`, `shareJs`, and `cacheDir=false` filesDir/ACache | independent ACache instances/budgets; explore kinds keyed by MD5(sourceUrl+exploreUrl); RSS sort script result keyed by MD5(sourceUrl+sortUrl); jsLib file keyed by MD5(remote URL); DirectLinkUpload config lives under filesDir | BookSource/RSS editor helpers remove their own explore/sort key; SharedJsScope.remove(jsLib) removes its jsLib hash; these are distinct from CacheDao deletion and generic CacheManager.delete. SourceHelp deletion does not call all named ACache removers in the inspected path |
| JsExtensions downloaded-file mapping | Room CacheManager key = MD5(URL), value = physical path; file bytes under app externalCache root | cacheFile reads mapping and reuses an existing file or downloads and writes a new mapping/file | deleting the Room mapping does not itself prove the physical file is deleted; source-level owner is URL hash, not explicit sourceId |
| BookHelp chapter body/resource | app externalFiles/book_cache/<book-folder>/; filenames use chapter index + title hash; separate epub and image folders | body/reverse markers/images/EPUB extraction are files, not Cache rows or BookChapter body columns; CacheViewModel derives cached chapter labels by matching file names to BookChapter rows | BookHelp clearCache(book), clearInvalidCache startup sweep; cache folder identity uses sanitized book name + MD5(bookUrl); BookDao snapshot is transactional, filesystem deletion is not one DB transaction |
| RuleBigDataHelp | separate per-book/per-chapter file tree keyed by MD5(bookUrl), MD5(chapterUrl), variable | large variables/danmaku are file-backed; small variables may remain in BookChapter.variable JSON | startup clearInvalid is book-level; chapter-row deletion does not by itself prune per-chapter variable files (previous audit remains applicable) |

### CacheDao and ACache semantics / risks

- `Cache` is registered in Room AppDatabase and has a unique key index. `deadline` is absolute milliseconds; zero means permanent. `CacheManager.get` and its disk-only overload reject expired rows but do not delete them on each read; `App.onCreate` calls `clearDeadline(now)`. ACache TTL is separate: expiry metadata is embedded in each file and expired files are removed lazily when read.
- `CacheDao.getRuntimeSourceCaches(now)` selects only unexpired rows whose keys begin with the five source-variable prefixes. Backup is opt-in under `backupSourceVariables`, password-required and AES encrypted; LAN transfer explicitly excludes it. Restore accepts encrypted payloads and legacy plaintext JSON arrays, validates allowed prefixes/value/deadline, collapses duplicate keys to the last entry, then uses REPLACE insert. This is a merge: local-only rows not present in the archive remain. The in-memory source-variable prefixes are cleared after insertion.
- SourceHelp deletion wraps SharedGlobalState clearing, BookSource/RssSource deletion and CacheDao source-variable key deletion in one Room transaction. SourceConfig and AppCacheManager cleanup run after DB commit. RSS editor replacement has a separate direct CacheDao delete + memory clear path.
- **Static SQL risk:** `deleteSourceVariables` uses `LIKE 'v_' || :key || '_%'` without escaping SQL LIKE metacharacters. Underscores and percent signs in a source URL are wildcards; even the fixed `v_` prefix contains an unescaped underscore. This can broaden the matched key set. No SQL runtime reproduction or regression test was run; exact-match/escaped-pattern tests are required before treating deletion isolation as proven.
- **Static ACache accounting risk:** ACache startup size/count scan is asynchronous. `put(file)` increments count and size for every write, including overwrite of the same hashed file; `remove(key)` deletes the file without removing its lastUsageDates entry or decrementing counters; `clear()` resets lastUsageDates and size but does not reset cacheCount. These code paths can desynchronize eviction bookkeeping. This is a source-level risk, not a reproduced eviction failure; no ACache-specific behavioral test was found in the bounded search.
- ACache instances are directory-scoped. `CacheManager.delete(key)` only targets Room, memory and default cacheDir/ACache; it does not delete same-key entries from named `explore`, `rssSortUrl`, `shareJs`, or filesDir/ACache. SourceHelp deletion likewise does not call all of those named-cache removers in the inspected path. Explore/RSS editor helpers and SharedJsScope.remove perform targeted invalidation on their own edit paths; source deletion/rename and dynamic JS cache keys remain incomplete owner closure.
- WebCacheManager and the source `cache` binding accept arbitrary keys, so a source script may persist values without a source-qualified key. Static search cannot infer those dynamic key owners. The downloaded-file helper additionally stores a URL-hash mapping in Room and physical bytes in externalCache; the mapping and file have distinct deletion paths.

### Book / BookChapter backup, restore and content export

- Full backup selection includes `bookshelf.json`, `bookGroup.json`, `bookMemo.json`; `bookmark.json`, `highlight.json`, `highlightRule.json`; source/rule/history/config files; optional cookies and optional encrypted `runtimeSourceCache.json`. Book rows and BookMemo rows are read together in one Room transaction; the other DAO lists are read independently. The backup/restore mutex serializes backup against restore but does not create one snapshot transaction across all app writers.
- No `BookChapter`/TOC JSON file is selected or restored. BookChapter remains Room TOC/resource metadata; chapter body/reverse markers/images/EPUB extraction are files under BookHelp's book_cache/epub folders. `BackupMedia.kt` packages selected covers, backgrounds and read-record covers only; it does not package book_cache or epub. LocalBook's source comment explicitly states that official backup contains shelf metadata but not the book file itself. Manual CacheActivity/ExportBookService content export is a separate user action, not backup/restore of BookChapter or cache state.
- Restore inserts BookSource/BookChapter-related domains through separate DAO/file/config operations, not one cross-domain transaction. BookMemo is filtered to restored Book URLs; bookmarks/highlights/read records follow their own restore rules already documented in the earlier owner slices. A process death between database rows, preferences, files and cache restoration has not been fault-injected here.

### Current Badcat owner crosswalk

| Host file | Exact blob SHA | Owner/tier and closure |
|---|---|---|
| `runtime/FileChapterContentCache.kt` | `585b3fb96b70d2d84536d507dd67112b5a0d312c` | filesDir/legado_chapter_cache; AtomicFile, process-wide Mutex, 4 MiB entry/64 MiB total, SHA-256 source+book+chapter key, LRU prune |
| `runtime/SourceScriptFileCacheStore.kt` | `e2e6ca097ca837926851aae09b81291db28ac583` | cacheDir/legado_source_file_cache; AtomicFile, source/key SHA-256, 50 MiB global, explicit clearSource |
| `runtime/SharedPreferencesSourceScriptKeyValueStore.kt` | `008996bf594f4e71a397bf6c886f7ac3876d609e` | SharedPreferences `badcat_legado_script_storage`, Base64 source namespace/key, clearSource |
| `runtime/SourceLoginSession.kt` | `47707cce281d9cdaf79da53d16237334261f69a0` | SharedPreferences login header/info; login info AES with Android ID |
| `runtime/SharedPreferencesSourceCookieJar.kt` | `2f389d365128529813020b2bd81e242298c298a5` | SharedPreferences durable domain cookie bucket plus process-only session cookie store |
| `runtime/RhinoSourceScriptRuntime.kt` | `879d6ed978894b16271cf5207348176fd040eda7` | clearSourceState clears script scopes, KV, source file cache, physical source cache, login and cookie state across live runtimes |
| `runtime/BadcatReadingEngineFactory.kt` | `cd8946aaaffacef3d2a748a537736cf2798c96c8` | injects FileChapterContentCache and source script file/KV stores |
| `BadcatReadingStateRepository.kt` | `916465a757f4430bd17975b4986c352c07d6d413` | SharedPreferences progress/bookmarks + JSON history, keyed by source/book/chapter |
| `FavoritesActivity.kt` | `f541e0338f74605e2e86cddaf7b6411b03433ee1` | separate SharedPreferences favorite books/folders |
| `FavoriteSyncActivity.kt` | `b3c76389ee275021ffda88209e4d2936b72fd235` | local JSON export/replace-restore of favorites/folders only |

- Host chapter content cache is not cleared by Rhino `clearSourceState` or the source-catalog remove callback; it has per-chapter invalidation but no bulk source/book clear. Stale cache after source removal/replacement is therefore an explicit unresolved owner edge; it is not evidence of cross-source key collision because sourceId is part of the digest.
- Host reading progress/history/bookmarks and favorites are independent user-owned preferences. Source runtime cleanup does not clear them. FavoriteSync exports/restores favorites and folders only; it does not include chapter content, reading progress, history or bookmarks.
- Host tests located (not run): `BadcatReadingStateRepositoryTest` `cee7fddaaf4a80966dcb2195b48770782977656a`; `FileChapterContentCacheTest` `03d92206fe7bfcdbac02ab50041edf09281b633e`; `FileChapterContentCacheAtomicFileTest` `8179bd26b9808c7397311454b4d83b46febb2ca0`; `SourceScriptFileCacheStoreTest` `9bb517a38f2c4d8d2f909912759c08678c137c27`. The latter currently tests the in-memory implementation, not FileSourceScriptCacheStore's Android AtomicFile persistence/eviction. No test/build/CI/device/runtime execution was performed in this slice.

### Closed and unresolved

- **Closed statically in this slice:** CacheDao/Cache entity and CacheManager tier routing; source-owned Cache key families; ACache directory/TTL/eviction model and direct named namespaces; source deletion/cache cleanup caller paths; opt-in encrypted source-cache backup/merge restore; Book/BookChapter vs body-file/media backup boundaries; Badcat cache/progress/favorite persistence tiers and known cleanup callers.
- **Still open:** dynamic WebCacheManager/source-script arbitrary cache keys; exhaustive ACache callers beyond bounded search; SQL LIKE metacharacter isolation; ACache eviction counter consistency; named ACache invalidation on source deletion/rename; host chapter-cache bulk source/book invalidation; host persistent FileSourceScriptCacheStore disk tests; process-death/fault-injection across restore and file/DB/preference cleanup; exhaustive Book/BookChapter callers and generated/reflection aliases.
- Existing tests listed above were located but not run. No product/test/Gradle/workflow/DB/schema/UI/data changes. Static GitHub source/caller audit only; no test/build/CI/device/runtime/network/live-source execution.
- **Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.**
- **Next:** continue the registered dynamic-key/alias/ACache invalidation caller closure, then reconcile the remaining read-only Book/BookChapter callers and chapter-cache recovery/cleanup edges. Do not select a provider or start Stage-1.


## Task 026FK continuation registration — dynamic cache-key ownership and ACache invalidation closure (2026-11-29)

- Parent: Task 026FK receiver-qualified DAO/helper caller closure; CacheDao/ACache matrix at checkpoint 4.27.476.
- Registration branch/start HEAD: `integration/legado-upstream-runtime` / `637cff25651703d8bfbaa5b8b9335875c6679afe`.
- Fixed upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Goal: close statically enumerable dynamic cache-key owners, named ACache invalidation paths, downloaded-file mapping/physical-file cleanup, and remaining Book/BookChapter read-only caller aliases. Separate bounded source evidence from arbitrary user JS keys and external dependencies.
- Scope: pinned CacheManager/WebCacheManager/BaseSource.cache/JsExtensions.cacheFile, ACache directory construction and clear/remove APIs, explore/RSS/jsLib/direct-link callers, Book/BookChapter DAO read callsites beyond closed write/TOC paths, host FileChapterContentCache source/book lifecycle and catalog/runtime invalidation.
- Allowed tracked files: this audit note and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md` only. No product/source/test/Gradle/workflow/DB/schema/UI/data modifications.
- Evidence: static GitHub reads at fixed upstream SHA and current host snapshot; exact blob SHAs, receiver-qualified callers, key owner/tier and alias limits. No tests/build/CI/device/runtime/network/live-source execution.
- Acceptance: map all statically indexed key construction and named ACache read/write/expiry/delete/clear callers; distinguish downloaded mapping from physical bytes; enumerate remaining Book/BookChapter read callers or bounded limits; document host chapter cache source/book invalidation gap; docs-only diff/readback.
- Stop: branch/pin drift, ambiguous destructive key ownership, unavailable caller evidence, unbounded external script key space, runtime/fault-injection requirement, or files outside allowed scope.
- Gate unchanged: Task 026FK PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- Next: bounded static key/alias/cache invalidation closure; retain SQL LIKE, ACache counter, arbitrary dynamic key and process-death risks absent runtime proof. Do not select provider or start Stage-1.


## Dynamic cache-key, named ACache and remaining Book/BookChapter read-caller closure (2026-11-29)

### Exact pinned evidence

Fixed upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.

| File | Blob SHA | Closure |
|---|---|---|
| `help/CacheManager.kt` | `9575697d8ed60c0864aa3fd52d548ba059054205` | Room/memory/default ACache tiers and WebCacheManager JS bridge |
| `help/JsExtensions.kt` | `f6808edd2a0d312e8bd13649935dea444cb82581` | `cacheFile(url,saveTime)` URL-MD5 mapping and file download |
| `help/source/BookSourceExtensions.kt` | `e81118c3dc32b6c708d5c762f44739a0346f53e5` | named explore ACache + process-memory map |
| `help/source/RssSourceExtensions.kt` | `79d1a96b91f073125250b6cd8be3cccf8f3e07aa` | named rssSortUrl ACache |
| `model/SharedJsScope.kt` | `dab7770d746c851c06ad05c08a35a2866a6100b3` | named shareJs ACache and scope/global-state invalidation |
| `help/DirectLinkUpload.kt` | `43f488b224f56dfb77d8796e8258997caf90062d` | filesDir/ACache direct-link rule config |
| `help/http/BackstageWebView.kt` | `285f229ff2f9f00e7588b221a8543a2879bafe86` | WebCacheManager injection into rule WebView |
| `data/dao/BookDao.kt` | `1bbdd64cfe9ee60254837aef795a2063125cea82` | Book read projections and identity queries |
| `data/dao/BookChapterDao.kt` | `91c812847908e637343613d7ef43248611efd3e9` | all TOC read queries and mutations |
| `utils/ACache.kt` | `0c5f9d052d00cca1932e6eb058be25bc09969f2c` | underlying directory-specific file cache; prior exact implementation audit remains applicable |

Current Badcat branch at registration execution:
- `FileChapterContentCache.kt` blob `585b3fb96b70d2d84536d507dd67112b5a0d312c`.
- `SourceCatalogActivity.kt` blob `20ca409aa192ce4e2f7a7d6e41de9a8fac059e6b`.
- `BadcatReadingEngineFactory.kt` blob `cd8946aaaffacef3d2a748a537736cf2798c96c8`.

### Dynamic key and ACache owner closure

- `CacheManager.put/get/get(key,onlyDisk)/delete` routes string values through Room Cache plus memory for permanent values; byte arrays and `putFile/getFile` route to the default `ACache.get()`. `delete(key)` removes exact Room row, memory key and only the default ACache key. Timed Room values are not memory-promoted; ACache has its own embedded TTL. `WebCacheManager` exposes the same generic key API to JavascriptInterface, including putMemory/getFromMemory/deleteMemory, put/get, putFile/getFile and delete.
- WebCacheManager is attached in BackstageWebView rule execution and in browser, video, RSS read, book-info and bottom-WebView UI callsites. Its key is supplied by JS, not source-qualified by the bridge. Static source search cannot enumerate runtime keys chosen by third-party scripts or content. Therefore generic WebCacheManager/BaseSource.cache keys cannot be safely assigned to a source owner or selectively purged without a key namespace contract.
- `JsExtensions.cacheFile` uses MD5(URL) as the Room Cache key and stores the downloaded physical file path as value; file bytes are downloaded separately under externalCache. CacheManager.delete can remove the mapping but does not establish physical-file deletion. Mapping identity is URL-global, not sourceId; callers can share a URL across sources. No exact source-owner association or mapping-to-file garbage collector was identified in this bounded caller slice.
- Named ACache namespaces are distinct directory owners:
  - `explore`: MD5(bookSourceUrl + exploreUrl); paired with process-memory `exploreKindsMap`. BookSource editor clear helpers remove both, but generic SourceHelp source deletion does not enumerate every ACache namespace.
  - `rssSortUrl`: MD5(sourceUrl + sortUrl); `RssSource.removeSortCache` removes the file. Source deletion/rename needs its own caller to invoke this helper; no universal cross-source namespace sweep is evidenced.
  - `shareJs`: MD5(remote jsLib URL) files; `SharedJsScope.remove(jsLib)` removes referenced remote files, scopeMap entry and shared-global prefix. It is targeted to changed/removed jsLib and is not a global CacheManager.delete.
  - filesDir/ACache direct-link upload rule: fixed key `directLinkUploadRule.json`, with explicit get/put/delete config methods. It is user configuration, not source-owned cache.
  - Other ACache.get() callsites include browser image path and export-book path preferences, speech-engine selection, replace/dictionary/TXT TOC rules and activity-local settings. These are app/UI state, not automatically source-owned cache.
- ACache default/named instances are directory scoped. A CacheManager.delete or SourceHelp deletion does not fan out to named ACache instances. Existing ACache size/count bookkeeping and SQL LIKE wildcard risks remain static risks; no runtime reproduction was done.

### Book / BookChapter remaining read operation closure

- Pinned `BookDao` exposes Flow reads (root/all/shelf/group/type/local/search/update-error), scalar/list reads (get by URL/name+author/origin/file name, group/name/type/source origin, cache cleanup snapshot, custom/persisted cover, read config, last-read, order/count/existence and replaced memo owner). This is a wider API than shelf display: `flowBookshelfBooks` is a projection, while most other queries return Book entities. The full DAO source SHA is recorded above.
- Bounded receiver search `bookDao.` returned 100 results (search cap reached), spanning MainViewModel, BookshelfViewModel/fragments, Toc/BookInfo/Group/Manage/Import/ChangeSource flows, SearchBookShelfHelp, BookExtensions, BookHelp, CacheBook/ReadBook/ReadManga/AudioPlay/VideoPlay, local-book readers, HTTP controllers, Backup/Restore and tests. The result cap means this is not exhaustive; remaining read callers require narrower per-method searches.
- `BookChapterDao` exposes title search (whole book and index range), searchIndexes, ordered chapter lists (whole/range), get by index/title, count, plus insert/update/content metadata/resource metadata/delete-by-book/word-count update. Bounded `bookChapterDao.` search returned 66 results across CacheViewModel, BookController, AudioCacheService, BookSourceChange, ReadManga, ReadBook, TocViewModel, BookInfoViewModel, BookHelp, CacheBook, Restore, export, chapter-list/read UI, manga/PDF/EPUB/local-book paths and tests. This is a broad indexed caller list, not yet a method-by-method exhaustive closure.
- The BookChapter read surface is TOC/resource metadata; chapter body/image/EPUB bytes remain BookHelp files, RuleBigDataHelp variables, or Badcat FileChapterContentCache. A row read or delete does not imply corresponding body/resource/cache cleanup.
- Host `FileChapterContentCache` only exposes per-chapter `invalidate(sourceId,bookUrl,chapterIndex)` in the inspected implementation; no bulk source/book clear exists. SourceCatalogActivity removal calls `RhinoSourceScriptRuntime.clearSourceState(sourceId)`; the runtime factory's chapter cache is injected separately, and the source-removal callback does not invoke it. Thus source removal/replacement may leave source-keyed offline chapter bytes until pruning; sourceId in the key prevents cross-source key collision but does not solve stale owner retention.

### Closed and unresolved

- **Closed statically in this slice:** CacheManager/WebCacheManager API tiers and generic bridge callsites; JsExtensions URL-hash mapping vs physical file distinction; named explore/rssSortUrl/shareJs/filesDir ACache owners and targeted invalidation helpers; BookDao/BookChapterDao read API surface; bounded receiver caller families; Badcat source-removal vs chapter-cache invalidation gap.
- **Still open:** arbitrary source-JS/WebCacheManager keys; URL-MD5 downloaded-file mapping physical-file reclamation; exhaustive BookDao search beyond 100 cap and BookChapter per-method callers; exact source deletion fan-out to rssSortUrl/explore/shareJs and ACache named directories; host bulk source/book chapter cache invalidation; process-death/concurrent cleanup proof; existing SQL LIKE wildcard and ACache counter risks.
- Tests/build/CI/device/runtime/network/live-source execution were not performed. Exact source evidence is static only; no source/test/Gradle/workflow/DB/schema/UI/data modifications.
- **Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.**
- **Next:** continue method-specific BookDao/BookChapterDao receiver caller closure and inspect direct link/cacheFile cleanup/backup callers; preserve dynamic arbitrary JS keys and process-death as explicit unknowns. Do not select a provider or start Stage-1.


## Task 026FK continuation registration — DAO read callers and export/restore cleanup closure (2026-11-29)

- **Task checkpoint:** 4.27.479; parent Task 026FK; start HEAD `664d1b30a24f86fb5b989ce3f8060bd484009151`; branch `integration/legado-upstream-runtime`; fixed upstream `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** method-specific receiver-qualified closure of BookDao and BookChapterDao reads, generated/reflection/extension aliases within bounded static search, plus JsExtensions.cacheFile and DirectLinkUpload cleanup/backup/restore callers.
- **Allowed tracked files:** this audit note and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md` only. No product/source/test/Gradle/workflow/DB/schema/UI/data modifications; no tests/build/CI/device/runtime/network/live-source execution.
- **Evidence:** pinned upstream source at exact SHA, indexed code search plus targeted caller searches, full method declarations and host backup/restore implementations; record query caps and unsearched aliases. Do not equate search results with exhaustive closure.
- **Acceptance:** every BookDao/BookChapterDao read method is paired with caller families or explicit no-caller/search-limit evidence; direct-link rule config and cacheFile mapping/file cleanup are traced through backup/restore/deletion; distinguish DB row, physical file, preferences and runtime cache ownership; docs-only diff and readback.
- **Stop:** branch/pin drift, code-search cap preventing a reliable claim, unavailable source blob/caller, destructive ownership ambiguity, or discovered need for code/runtime proof.
- **Gate unchanged:** Task 026FK PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- **Next:** execute bounded method-by-method DAO and cacheFile/direct-link backup caller audit. Keep unresolved search caps and process-death behavior explicit; do not select provider or start Stage-1.


## DAO method-specific read callers and cacheFile / DirectLinkUpload recovery closure (Task 026FK checkpoint 4.27.480, 2026-11-29)

### Exact fixed-upstream evidence

Pinned upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.

| Source | Blob SHA | Inspected surface |
|---|---|---|
| `data/dao/BookDao.kt` | `1bbdd64cfe9ee60254837aef795a2063125cea82` | complete DAO declaration, 435 lines |
| `data/dao/BookChapterDao.kt` | `91c812847908e637343613d7ef43248611efd3e9` | all TOC read methods and mutations |
| `help/JsExtensions.kt` | `f6808edd2a0d312e8bd13649935dea444cb82581` | cacheFile and downloadFile |
| `help/DirectLinkUpload.kt` | `43f488b224f56dfb77d8796e8258997caf90062d` | rule config get/put/delete and upload |
| `help/storage/Backup.kt` | `174a721b30ea2e52d9cdd4fe01f4cc0bb4a8e7f8` | selection, backup content, DirectLink rule export |
| `help/storage/Restore.kt` | `bc41f8d8b01d07232c039c7fab1dc3593e66986b` | DirectLink rule restore |
| `data/dao/CacheDao.kt` | `2d6ababf7c317367c9d0fc71034e060ef6bc2ce3` | runtime-source backup key prefix filter |
| `data/entities/Cache.kt` | `f9687dea7c8d909b6f8062a670762312bb301b9c` | Cache key/value/deadline schema |
| `utils/FileUtils.kt` | `6cf3255d242c70f0700fcdea83f5c9660d5196c3` | externalCache root and file deletion helpers |
| `help/book/BookHelp.kt` | `78e9e82b67145b835678c7aa1111eaf1631b77d2` | chapter body/resource file owner |
| `ui/book/manage/BookshelfManageViewModel.kt` | `209075e87a4c999018c8bd308fa0be2f7154a99e` | book deletion and source callback; used-source export |
| `ui/file/HandleFileViewModel.kt` | `6eb110db1c37255299e38b62b3a560e129d82494` | upload caller and independent local file replacement |
| `test/help/storage/BackupMediaTest.kt` | `cf29236fe118681c922c653e08e547bbb187970f` | backup selection contract test |
| `help/audio/AudioCacheManager.kt` | `327a0718a9dabd82f855e740a7b55a2d7da8fe88` | separate audio cache; not BookChapter text-body storage |

### BookDao read-method caller families (bounded exact-name code search)

- Flow family: `flowByGroup` dispatches root/all/local/audio/video/no-group/user-group/update-error queries; `flowBookshelfBooks` is consumed by `BookshelfFragment2`; `flowBookshelfSourceOrigins` by `BookSourceActivity`. Flow method declarations are DAO-owned and several specialized methods are only reached through `flowByGroup`, not by direct DAO receiver call. `flowSearch`/specialized flows were not all independently observed at callsites; no assumption of direct use.
- Group/name/local import: `findByName` -> `ReadRecordActivity`, `SearchActivity`; `getBookByFileName` -> `BaseImportBookActivity`, `SharedLocalBookImport`, `RemoteBookActivity`, `ImportBookActivity`; `localBookFileNames` and `localBookAlternateOrigins` -> `ImportBookViewModel`; `getBooksByGroup` had no indexed non-DAO caller in the exact-name search.
- Identity lookups: `getBook(bookUrl)` / `getBook(name,author)` appear in broad caller families including `SearchBookShelfHelp`, `BookController`, `SourceLoginViewModel`, `MainViewModel`, `BookInfoViewModel`, `TocViewModel`, `AudioPlayViewModel`, `BookshelfViewModel`, `ReadBookViewModel`, `ReadMangaViewModel`, `VideoPlay`, `CacheBook`, `LocalBook`, `Restore`, and export/API paths. Search returns 51 matching files/results for the generic token; this is a family list, not exhaustive overload attribution.
- Source/maintenance: `getAllUseBookSource` -> `BookshelfManageViewModel.saveAllUseBookSourceToFile`; `getBookByOrigin` -> `ContentProcessor`; `hasUpdateBooks` -> `MainViewModel`; `allShelfByOrder` -> `BookshelfManageViewModel`; `getCacheCleanupSnapshot` -> `BookHelp`; `getNotShelfBooks` -> `MainViewModel`.
- Last-read/progress: `lastReadBook` -> `WelcomeActivity`, `ReadBookViewModel`, `ReadMangaViewModel`, `BaseBookshelfFragment`, `MediaButtonReceiver`; `lastReadBookOnShelf`, `flowShelfBookCount`, `readingCount` -> `BaseBookshelfFragment` (plus focused bookshelf tests); `allBookUrls` -> `ImportOldData`; `findExistingBookUrls` -> `RuleBigDataHelp`; `hasFile` -> `LocalBook` and `BackupMedia`; `findByName` also supports search/history.
- Other scalar projections/properties (`noGroupSize`, `webBooks`, `all`, `allBookCount`, `minOrder`, `maxOrder`, `getByTypeOnLine`, `getCustomCoverUrl`, `getPersistedCoverUrl`, `getReadConfigJson`, `getReplacedMemoBookUrl`) are either DAO transaction internals, property receivers or search-index hits with no confirmed production caller in this bounded exact-token pass. `getReplacedMemoBookUrl`, cover getters and read-config getter are directly consumed by DAO transaction methods; do not mistake self-calls for external callers. `getByTypeOnLine` and `getBooksByGroup` had no non-DAO indexed caller.
- This search uses exact identifiers and the GitHub code index; generated Room implementations, reflection, method references, aliases, indirect wrappers and truncated index results are not fully enumerable. No claim of exhaustive receiver closure.

### BookChapterDao method-by-method read closure

- `search(bookUrl,key)` and range overload: no production DAO receiver caller surfaced in exact-name searches; possible dead/indirect surface remains unproven.
- `searchIndexes(bookUrl,key,start,end)`: `ChapterListFragment.queryChapterIndexes`; EPUB uses `TocListState.searchIndexes` instead.
- `getChapterList(bookUrl)`: callers include `CacheViewModel`, `VideoPlay`, `HighlightFragment`, `AutoTaskProtocol`, `ExportBookService`, `BookController`, `BookChapterList`, `ReadBookViewModel`, `BookInfoViewModel`, `TocViewModel`, `ChapterListFragment`, `SearchContentActivity`, `ChangeChapterSourceViewModel`, `BookHelp`, and API/web-server reader surfaces. Local parser `getChapterList(book)` is a distinct API, not the DAO.
- `getChapterList(bookUrl,start,end)`: `ChapterListFragment` TOC range and `BookHelp` resource retention; additional results may appear under the shared overload token.
- `getChapter(bookUrl,index)`: reader and service families include `ReadBook`, `ReadManga`, `AudioPlay`, `CacheBook`, `BookContent`, `BookController`, `ReadBookViewModel`, `ReadMenu`, `ReadBookActivity`, `BaseReadAloudService`, `ReviewController`, login/RSS extensions and restore/highlight recovery.
- `getChapter(bookUrl,title)`: no exact title-overload caller surfaced in the bounded search; do not conflate with the index overload.
- `getChapterCount(bookUrl)`: `ReadBook`, `ReadManga`, `AudioPlay`, `AudioCacheService`, `CacheBookService`, `ExportBookService`.
- DAO read methods expose TOC/resource metadata, not body bytes. Body and resources use BookHelp file paths, and audio cache is a separate storage domain. Delete-by-book removes TOC rows only; it is not proof of deleting body/resource/audio files.

### cacheFile and DirectLinkUpload ownership/recovery

- `JsExtensions.cacheFile(url,saveTime)` uses `md5Encode16(url)` as the Room Cache key and stores the downloaded path as value. `downloadFile(url)` writes bytes to `FileUtils.getCachePath()` (= app externalCache), filename MD5(URL)+extension; it deletes/replaces only the same target before download and deletes partial target on write failure.
- `CacheDao.getRuntimeSourceCaches` backs up only key prefixes `v_`, `userInfo_`, `loginHeader_`, `sourceVariable_`, `infoMap_`. The raw MD5 URL key created by `cacheFile` is outside these prefixes; therefore the inspected opt-in runtime-source-cache backup does not include cacheFile mapping or physical bytes. No dedicated cacheFile mapping/file export was found in the inspected Backup path.
- `CacheManager.delete(key)` removes Room mapping and default cache entries; it does not by itself establish deletion of the externalCache file referenced by the mapping. A subsequent `downloadFile` of the same URL replaces that physical target. No URL-MD5 cacheFile orphan collector or source-scoped owner was identified in this slice. Global OS/app cache reclamation is outside this code-path proof.
- `DirectLinkUpload.Rule` is a user config stored under fixed key `directLinkUploadRule.json` in `ACache.get(cacheDir=false)`, with explicit get/put/delete. UI config calls put; file upload goes through `HandleFileViewModel` -> `DirectLinkUpload.upLoad`. The temporary compressed upload file is deleted after successful upload response processing; error/cancellation cleanup is not comprehensively proven here.
- Full backup includes the rule JSON only when config exists and the rule content group is enabled; LAN transfer excludes it. Restore writes it back to the same named ACache only for non-LAN restore. `BackupMediaTest` asserts it appears in the selected rule-file group. This is config backup, not backup of uploaded user files or remote upload targets.
- `BookshelfManageViewModel.deleteBook` removes Book row/memo and calls local delete or source callback; this DAO path does not own cacheFile external files. DirectLink config is not tied to book/source deletion.

### Closed and unresolved at 4.27.480

- **Closed statically in this slice:** method surface and main indexed caller families for BookDao/BookChapterDao; cacheFile URL key, externalCache physical target, mapping-vs-file cleanup and backup filter; DirectLinkUpload config storage/UI/upload/backup/restore boundaries.
- **Still open:** generated/reflection/alias DAO callers; exact all-callers closure for generic BookDao.getBook and shared overload searches; unindexed/indirect search/getChapter overload usage; cacheFile physical file reclamation and orphan cleanup; direct-link upload temp-file cleanup on failure/cancellation; full BookChapter body/resource/audio cleanup coupling and source/book lifecycle; runtime crash/process-death behavior.
- Static GitHub inspection only. Tests listed/located but not run; no build/CI/device/runtime/network/live-source execution and no product/test/Gradle/workflow/DB/schema/UI/data modifications.
- **Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.**
- **Next:** inspect exact deletion/export/import paths for BookChapter body/resource files and host chapter-cache owner lifecycle; do not start Stage-1.


## Task 026FK continuation registration — BookChapter body/resource file lifecycle and host chapter-cache owner closure (2026-11-29)

- **Task checkpoint:** 4.27.481; parent Task 026FK; start HEAD `03c740ba9d00c5516458f18066a99df4643f3a69`; branch `integration/legado-upstream-runtime`; fixed upstream `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** statically trace BookChapter body/resource file creation, read, deletion, backup/export/import/restore and source/book replacement callers; inspect Badcat host chapter-content cache key/owner/invalidation/pruning lifecycle, including source removal and book replacement. Distinguish TOC rows, body files, resource files, audio cache, and host offline chapter cache.
- **Allowed tracked files:** this audit note and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md` only. No product/source/test/Gradle/workflow/DB/schema/UI/data modifications; no tests/build/CI/device/runtime/network/live-source execution.
- **Evidence:** exact pinned upstream SHA for Legado sources and current branch HEAD for Badcat host sources; inspect concrete file path helpers, callers, backup/restore selection, import/export paths, deletion helpers and cache invalidation/pruning implementations. Record blob SHAs and bounded search limitations. Do not infer physical deletion from DAO row deletion or infer exhaustive cleanup from a single caller.
- **Acceptance:** document method/path-level lifecycle for body and resource files, backup/export/import/restore coverage, source/book delete/replace behavior, and host cache owner key/invalidation/pruning coverage; separate confirmed behavior from unknown failure/process-death behavior; docs-only diff and readback.
- **Stop:** branch/pin drift, source blob/caller unavailable, code-search cap preventing reliable ownership claim, ambiguous destructive cleanup, or need for code/runtime proof.
- **Gate unchanged:** Task 026FK PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- **Next:** execute bounded static file/cache lifecycle audit only. Do not select provider or start Stage-1.


## BookChapter body/resource file and host chapter-cache lifecycle closure (Task 026FK checkpoint 4.27.481, 2026-11-29)

### Exact source evidence

Pinned upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.

| Source | Blob SHA | Inspected lifecycle |
|---|---|---|
| `help/book/BookHelp.kt` | `78e9e82b67145b835678c7aa1111eaf1631b77d2` | body files, resource staging/commit, image cache, EPUB materialization, clear and orphan sweep |
| `data/dao/BookChapterDao.kt` | `91c812847908e637343613d7ef43248611efd3e9` | TOC row deletion and metadata updates |
| `help/storage/Backup.kt` | `174a721b30ea2e52d9cdd4fe01f4cc0bb4a8e7f8` | selected backup JSON and media-directory inclusion |
| `help/storage/Restore.kt` | `bc41f8d8b01d07232c039c7fab1dc3593e66986b` | restored media directories |
| `help/storage/BackupMedia.kt` | `87cd10b15759c281ca1c1c5b646df614c53a6148` | exact backup/restore media directory allowlist |
| `model/localBook/LocalBook.kt` | `05054759f908c1af8ddec6163b7556f46bc9e0b8` | local-book deletion and parser cache invalidation |
| `ui/book/manage/BookshelfManageViewModel.kt` | `209075e87a4c999018c8bd308fa0be2f7154a99e` | bookshelf delete and source-change path |
| `App.kt` | `71b83735b9a41fe0a459fee3a2175fa7518215b8` | scheduled invalid-cache sweep caller |
| `ui/main/MainActivity.kt` | `d708dd549c94f879ffee4fed71db23126da370b1` | activity-destroy invalid-cache sweep caller |
| `ui/book/read/ReadBookViewModel.kt` | `2aaf3822c05d169e326c0c2073c0e2298151703f` | per-chapter body invalidation and chapter-cache caller |
| `ui/book/info/edit/BookInfoEditViewModel.kt` | `9c5d624096a120e82bdc0c27c9c810ad2c3497b0` | book cache-folder rename/move caller |
| `help/book/ResourceRefresh.kt` | `e0575685d81c066b6264729fc00758b0425e28d9` | resource refresh staged publication caller |

Current Badcat branch sources:

| Source | Blob SHA | Inspected lifecycle |
|---|---|---|
| `app/src/main/java/app/badcat/client/runtime/FileChapterContentCache.kt` | `585b3fb96b70d2d84536d507dd67112b5a0d312c` | file identity, atomic get/put, per-chapter invalidation and pruning |
| `app/src/main/java/app/badcat/client/runtime/CacheFilePruner.kt` | `e7931b71ec194d6417c03b0f641e1c891395df78` | LRU eviction implementation |
| `integration-contract/src/main/kotlin/app/badcat/engine/ChapterContentCache.kt` | `95135a2cdd2b79ee0994b328012f25000ba07ad5` | host cache contract |
| `integration-contract/src/main/kotlin/app/badcat/engine/ChapterContentSaveFence.kt` | `88fe8e5bdf8ee2ad685376d4a0d1d724c383f9ab` | process-wide in-memory generation fence |
| `integration-contract/src/main/kotlin/app/badcat/engine/SourceChapterContentService.kt` | `8e2da87c300784fe4a0ca96e161c9597590e6e0f` | 12-hour cache TTL and chapter URL validation |
| `app/src/main/java/app/badcat/client/runtime/BadcatReadingEngineFactory.kt` | `cd8946aaaffacef3d2a748a537736cf2798c96c8` | cache construction/injection |
| `app/src/main/java/app/badcat/client/FileBookSourceCatalog.kt` | `815c081940767dc3ab156f07fc94d3688dab1257` | source replacement/removal invalidation callback |
| `app/src/main/java/app/badcat/client/SourceCatalogActivity.kt` | `20ca409aa192ce4e2f7a7d6e41de9a8fac059e6b` | source catalog callback wiring |
| `app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt` | `879d6ed978894b16271cf5207348176fd040eda7` | source runtime-state cleanup |

### Legado BookChapter body/resource ownership

- `BookHelp` stores downloaded text and per-book resources below `appCtx.externalFiles/book_cache/<book.getFolderName()>/`. Chapter text uses `BookChapter.getFileName()`; save paths write text and clear the associated `.reversed` marker. `getContent` reads this file; `delContent(book, chapter)` advances the in-memory save fence and deletes the text file plus its reversed marker.
- Resource refresh stages image/resource replacements under the same per-book cache tree. Image paths are MD5(source URL)+extension below `images/`; `commitResources` replaces staged chapter/resource/image files and updates TOC resource metadata in a Room transaction. The metadata row is not the resource bytes.
- EPUB materialization for content-scheme local books is stored separately under `externalFiles/epub/<originName>`. This is a separate local-file cache, not BookChapter text.
- `clearCache(book)` deletes the whole `book_cache/<book folder>` subtree. `clearInvalidCache()` obtains the live-book cleanup snapshot, removes book-cache folders whose folder names are no longer represented, and removes EPUB cache files whose origin names are no longer represented. It is called by the app maintenance path and from `MainActivity.onDestroy`; this is eventual sweep behavior, not an atomic part of every DAO deletion.
- `BookshelfManageViewModel.deleteBook` deletes Book rows first. Local books then call `LocalBook.deleteBook`, which calls `BookHelp.clearCache`; non-local books call the source delete callback and do not directly clear the BookHelp folder in that method. The orphan sweep is the observed fallback for unreferenced book-cache/EPUB directories.
- Book replacement/rename flows call `BookHelp.updateCacheFolder(oldBook,newBook)` to move the old folder when the folder identity changes; TOC rows may be deleted/reinserted separately. Other source-change paths also call this helper. The move is folder-name based and does not prove a cache-content revalidation against changed source rules.
- `BookChapterDao.delByBook(bookUrl)` deletes chapter rows only. It does not itself delete BookHelp body/resource files. Body/resource cleanup requires the separate BookHelp operations above.

### Backup / restore boundary

- `Backup.selectedBackupFileNames` selects JSON data/config groups; media inclusion is separately delegated to `prepareBackupMediaDirectories`.
- `BackupMedia.backupMediaDirectoryNames` is exactly `covers`, `bg`, and the read-record cover directory. Backup staging includes selected covers/backgrounds/read-record covers, not `book_cache` or `epub`.
- `Restore` restores those same allowed media directories. No corresponding body text, per-book images/resources, reversed-body markers, or materialized EPUB cache restoration path was found in the inspected Backup/Restore implementation.
- Therefore the inspected full backup/restore path preserves bookshelf/TOC metadata according to selected groups and selected media, but does not preserve the BookHelp chapter-body/resource file tree or the EPUB materialization cache. This is a code-path finding, not a claim about external device/cloud backups.

### Badcat host chapter-cache ownership and invalidation

- `FileChapterContentCache` stores already parsed/purified chapter content under `context.filesDir/legado_chapter_cache`. Active index-keyed files use a length-prefixed SHA-256 identity over `sourceId`, `bookUrl`, and `index:<chapterIndex>`; legacy URL-keyed overloads use `url:<chapterUrl>`. The active getter also checks stored `chapterUrl` metadata against the requested chapter URL.
- Each entry is limited to 4 MiB; the directory budget is 64 MiB. Successful reads touch last-modified time. `CacheFilePruner` evicts oldest modified files until under budget while protecting the just-written target. The prune call is best-effort (`runCatching`); this is bounded LRU capacity management, not source/book ownership cleanup.
- Writes use Android `AtomicFile`; the file cache and its instances share a process-wide coroutine Mutex. The save fence is process-wide and in-memory, keyed by source/book/index; its generations are intentionally retained for the process lifetime. These mechanisms fence concurrent stale writes and protect a previously committed file on interrupted writes, but do not constitute a durable source/book deletion registry.
- The public host cache contract exposes only `invalidate(sourceId, bookUrl, chapterIndex)`; the implementation deletes one index-keyed file and advances that key's save generation. No source-wide or book-wide invalidation API exists in this cache.
- `FileBookSourceCatalog.importJson` identifies changed existing source IDs and `remove` identifies removed IDs; both invoke the configured invalidation callback after writing the catalog. `SourceCatalogActivity` wires that callback to `RhinoSourceScriptRuntime.clearSourceState(sourceId)`.
- `clearSourceState` clears source JS scopes, bridge instances, script key/value and source-file caches, login session and cookies. It does not receive or call `FileChapterContentCache`. The reading-engine factory constructs the chapter cache independently and injects it into `SourceChapterContentService`; no linkage from source removal/replacement callback to chapter-cache invalidation was found.
- Bounded receiver/call search for `ChapterContentCache.invalidate`, `cache.invalidate`, and `FileChapterContentCache` surfaced construction and implementation but no production invalidation caller. Search is not proof against reflection/indirect aliases; the contract's lack of bulk operations and callback's explicit cleanup list are direct evidence of the missing owner path in this slice.
- The service uses a 12-hour TTL and validates chapter URL. If a source is replaced under the same source ID and a book/chapter keeps the same book URL, index and chapter URL, the old cached content can remain eligible until TTL expiry; source-script cleanup alone does not invalidate it. If identity changes, old files remain until LRU eviction. This is a stale-retention risk, not runtime reproduction.

### Closed and unresolved at 4.27.481

- **Closed statically in this slice:** upstream body/resource/EPUB paths; explicit chapter body deletion and per-book folder clear; eventual orphan sweep; rename/source-change folder move callers; selected backup/restore media allowlist; host chapter cache identity, per-entry/directory limits, LRU pruning, per-chapter invalidation and source catalog callback boundary.
- **Still open:** runtime timing/atomicity of maintenance sweep; failures or process death during folder moves/deletes; whether all indirect Book replacement flows invoke folder migration; source/book-wide host chapter-cache invalidation and stale-entry reclamation; multi-process behavior; backup/restore of chapter bodies/resources if another path exists outside inspected Backup/Restore; generated/reflection/indirect invalidation callers beyond bounded search.
- Static GitHub inspection only. No tests/build/CI/device/runtime/network/live-source execution; no product/source/test/Gradle/workflow/DB/schema/UI/data modifications.
- **Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.**
- **Next:** resolve any remaining book-replacement caller gaps and determine whether an explicit host source/book cache invalidation contract is required. Do not select provider or start Stage-1.


## Task 026FK continuation registration — book replacement caller closure and host chapter-cache invalidation ownership (2026-11-29)

- **Task checkpoint:** 4.27.482; parent Task 026FK; start HEAD `8e05bc4ea2f41f391d80212d5a3db2567fcc1c2e`; branch `integration/legado-upstream-runtime`; fixed upstream `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`.
- **Goal:** close bounded caller paths for Book replacement/rename/source-change and cache-folder migration; trace all host source catalog mutation entry points and chapter-cache invalidation wiring; determine whether the current typed host cache contract needs source-wide/book-wide invalidation and whether any existing lifecycle owner can safely invoke it.
- **Allowed tracked files:** this audit note and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md` only. No product/source/test/Gradle/workflow/DB/schema/UI/data modifications; no tests/build/CI/device/runtime/network/live-source execution.
- **Evidence:** inspect current branch source at exact blob SHA for Book replacement/catalog mutation/cache service paths; inspect pinned upstream only where replacement semantics depend on it. Use receiver-qualified bounded searches and record exact callers, callback order, cache identity fields, and source/book identity transitions. Distinguish observed call paths from inferred/unindexed paths.
- **Acceptance:** method/path-level map of replacement and rename entry points; prove whether each reaches `updateCacheFolder` or leaves old host entries; map source add/import/update/remove callback ownership; establish whether source/book-wide invalidation exists and who calls it; document safe/unsafe invalidation conclusions and remaining limits; docs-only diff/readback.
- **Stop:** branch or pin drift; unavailable source/caller evidence; bounded search cannot support ownership claims; destructive invalidation could erase valid content without identity proof; or resolution requires production-code/runtime proof. Do not implement the contract in this task.
- **Gate unchanged:** Task 026FK PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- **Next:** execute this static caller/ownership audit only. Do not select provider or start Stage-1.


## Book replacement callers and host chapter-cache invalidation ownership (Task 026FK checkpoint 4.27.482, 2026-11-29)

### Exact current-branch evidence

| Source | Blob SHA | Inspected surface |
|---|---|---|
| `app/src/main/java/app/badcat/client/FileBookSourceCatalog.kt` | `815c081940767dc3ab156f07fc94d3688dab1257` | import/replace/remove/enable/export and post-commit invalidation callback |
| `app/src/main/java/app/badcat/client/SourceCatalogActivity.kt` | `20ca409aa192ce4e2f7a7d6e41de9a8fac059e6b` | local/network import, remove and enable UI callers; callback wiring |
| `app/src/main/java/app/badcat/client/SourceLoginUiV2Activity.kt` | `e165f541f269bf75db96610cb77e85f39c4dfc5b` | read-only catalog lookup |
| `app/src/main/java/app/badcat/client/runtime/BadcatReadingEngineFactory.kt` | `cd8946aaaffacef3d2a748a537736cf2798c96c8` | default catalog construction and independent chapter-cache construction |
| `app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt` | `879d6ed978894b16271cf5207348176fd040eda7` | source runtime-state cleanup domains |
| `integration-contract/src/main/kotlin/app/badcat/engine/ChapterContentCache.kt` | `95135a2cdd2b79ee0994b328012f25000ba07ad5` | cache API and only per-chapter invalidation method |
| `app/src/main/java/app/badcat/client/runtime/FileChapterContentCache.kt` | `585b3fb96b70d2d84536d507dd67112b5a0d312c` | flat digest-keyed file implementation and per-chapter delete |
| `app/src/main/java/app/badcat/client/runtime/CacheFilePruner.kt` | `e7931b71ec194d6417c03b0f641e1c891395df78` | global LRU size pruning |
| `integration-contract/src/main/kotlin/app/badcat/engine/ChapterContentSaveFence.kt` | `88fe8e5bdf8ee2ad685376d4a0d1d724c383f9ab` | process-wide per-key generation fence |
| `integration-contract/src/main/kotlin/app/badcat/engine/SourceChapterContentService.kt` | `8e2da87c300784fe4a0ca96e161c9597590e6e0f` | active index-keyed cache read/write call path |
| `app/src/test/java/app/badcat/client/FileBookSourceCatalogLifecycleTest.kt` | `6c8e47dcc13cefc8cfa18d128db14f1b39e7da0a` | existing callback-order/changed-ID/failure assertions (read only; not run) |

### Book replacement and source-catalog mutation closure

- The recursive tracked-file tree at this branch contains no Badcat-owned Book/BookChapter DAO, repository, bookshelf-management ViewModel or Book replacement/edit ViewModel. It contains source-detail and bookmark surfaces, but those do not establish a host Book persistence/replacement owner. The earlier `BookHelp.updateCacheFolder`/upstream Book replacement paths in 4.27.481 belong to the pinned Legado upstream, not to this Badcat host tree. Do not attribute those upstream callers to the host.
- `FileBookSourceCatalog.importJson` compares imported records against existing records by `sourceId`; only changed records with an already-existing ID enter `replacedIds`. It commits the merged catalog via `writeSources` before invoking `onSourceStateInvalidated`. New IDs and unchanged records do not trigger cleanup.
- `remove(sourceId)` writes the filtered catalog first, then invokes the callback only if the ID existed. Removing a missing ID is a no-op success and does not invalidate.
- `setEnabled` writes the enabled flag but does not invoke source-state invalidation. `exportJson` is read-only.
- `SourceCatalogActivity` constructs its catalog with a callback to `RhinoSourceScriptRuntime.clearSourceState(sourceId)`; its local-file and network import paths both call `catalog.importJson`, and its delete action calls `catalog.remove`. The enable switch calls `setEnabled`.
- `BadcatReadingEngineFactory` constructs a separate `FileBookSourceCatalog(context)` with the default no-op callback and independently constructs/injects `FileChapterContentCache` into `SourceChapterContentService`. Its `sourceCatalog()` accessor exists, but no production mutation caller was surfaced in the bounded call search. `SourceLoginUiV2Activity` constructs another catalog instance for read-only `all()` lookup.
- `clearSourceState` serializes by source ID and clears Rhino globals/scopes, Java/source/cache extensions, source KV, source file-cache store and physical source-file directory, login session and cookies across live runtime instances. It does not receive or call the chapter-content cache.
- The lifecycle test source asserts callback-after-catalog-commit, invalidation only for changed existing IDs/removal of an existing source, and that cleanup failure is reported after the catalog mutation remains committed. Tests were inspected only, not executed.

### Host chapter-cache invalidation caller and owner closure

- The typed `ChapterContentCache` contract exposes only `invalidate(sourceId, bookUrl, chapterIndex)`; it has no source-wide or book-wide invalidation operation. The implementation deletes only the index-keyed file and advances that exact key's process-wide save-fence generation.
- `SourceChapterContentService` uses the index-keyed fenced methods for normal content reads/writes. The factory creates the cache independently from the catalog callback; there is no injected source lifecycle callback or shared owner object connecting the two.
- The recursive tracked-file tree identifies the interface, one production implementation, service, factory and focused tests. Bounded exact searches for `ChapterContentCache.invalidate`, `cache.invalidate`, and `FileChapterContentCache(` surfaced the implementation/construction but no production invalidation call. This is bounded evidence, not proof against reflection or unindexed aliases.
- The existing flat SHA-256 file format cannot be enumerated by source/book owner: the digest is one-way and payload JSON omits sourceId/bookUrl/index; legacy URL-keyed and active index-keyed files are separate identities. The LRU pruner is global capacity eviction, not source/book cleanup. AtomicFile sidecars and unowned legacy files also prevent a safe blind directory purge.
- Historical audits `legado-runtime-3.2f.22-legacy-chapter-cache-callers.md` (blob `38aa329b4af8f8652a86fa7e2443574667d91ec3`) and `legado-runtime-3.2f.27-source-chapter-cache-purge-design.md` (blob `1252dc3b8b1af8d137ef3708d2db150118997e42`) already document the legacy/index split and the NO-GO for source-wide purge without verified ownership metadata. This checkpoint re-confirms their conclusion against the current branch; it does not reopen or implement that design.

### Closed and unresolved at 4.27.482

- **Closed statically in this slice:** current host catalog mutation callers and callback ordering; changed-existing-ID vs new/unchanged/enable semantics; distinction between SourceCatalogActivity's callback-enabled catalog and the factory's default no-op catalog; exact cleanup domains of `clearSourceState`; absence of a host Book/BookChapter replacement persistence owner in the current tracked tree; chapter-cache API/caller/owner boundary.
- **Still open:** a safe source/book chapter-cache purge requires a separately preregistered ownership-manifest or equivalent versioned storage design, including legacy unowned-file policy, AtomicFile sidecar recovery, source/book save-fence invalidation, concurrency and process-restart tests. No host Book replacement lifecycle exists here to close; any future host persistence implementation must define its owner/callback before claiming cache cleanup.
- Static GitHub inspection only. No tests/build/CI/device/runtime/network/live-source execution; no product/source/test/Gradle/workflow/DB/schema/UI/data modifications.
- **Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.**
- **Next:** if implementation is authorized later, preregister a dedicated source/book ownership-manifest and cache-purge task with focused AtomicFile/concurrency/restart tests. Do not implement purge here; do not select provider or start Stage-1.


## Task 026FK continuation registration — host chapter-cache ownership-manifest design and migration feasibility (2026-11-29)

- **Task checkpoint:** 4.27.483; parent Task 026FK; exact start HEAD `a48de8e22c86e74ed63d0010b4d547ee70ee2578`; branch `integration/legado-upstream-runtime`; fixed Legado upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** define a safe, testable ownership-manifest design for the host `FileChapterContentCache` before any source/book-wide purge implementation. Resolve owner identity, manifest/data-file consistency, AtomicFile sidecars, legacy unowned entries, stale asynchronous writes, process restart, concurrency and failure recovery. This is a static design-feasibility task, not implementation authorization.
- **Scope:** inspect exact current cache interface/implementation, service/factory/catalog callback wiring, save-fence implementation, existing cache/catalog tests and repository conventions; compare manifest placement/format and commit ordering; specify migration, reconciliation, idempotency, partial-failure and legacy-retention policy; produce an explicit GO/NO-GO and a bounded implementation/test file list for a separately registered follow-up.
- **Allowed tracked files:** this audit note and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md` only.
- **Dependencies:** Task 026FK checkpoints 4.27.481–4.27.482; historical Runtime-3.2f.22/.27 cache purge design findings. Reuse existing evidence and do not repeat DAO/body-resource inventories.
- **Acceptance:** exact current-branch blob SHAs and method/caller evidence; explicit owner key and manifest schema proposal; ordering and crash-recovery analysis for data file + manifest + save fence; safe treatment of legacy URL-keyed/index-keyed files and AtomicFile sidecars; source replacement/removal callback integration proposal; concurrency/process-restart/failure test matrix; precise implementation file list and falsifiable acceptance/rollback criteria; docs-only diff and readback.
- **Exclusions:** no production/source/test/fixture/Gradle/workflow/DB/schema/UI/data edits; no tests/build/CI/device/runtime/network/live-source execution; no physical cache deletion or migration; no provider selection, schema freeze, Stage-1 or Task 027 authorization.
- **Stop conditions:** branch/pin drift; unavailable exact source/test evidence; inability to prove manifest/data reconciliation and safe legacy behavior; any purge that could delete unowned or still-valid content; or a design that requires runtime/fault-injection proof before a safe implementation boundary can be stated.
- **Status at registration:** REGISTERED / IN PROGRESS (static design feasibility only). Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- **Next:** inspect exact current host cache and focused test files at this branch HEAD; do not implement cache ownership or purge in this task.


## Host chapter-cache ownership-manifest design feasibility — Task 026FK checkpoint 4.27.483 (2026-11-29)

### Exact current-branch evidence

All files below were fetched from `integration/legado-upstream-runtime` after the task registration commit; the branch HEAD at audit start was `5a281bfc31b5cfc025d09726fc31d4fa7cdfa657`. These are Git blob SHAs, not SHA-256 file digests.

| File | Blob SHA | Relevant evidence |
|---|---|---|
| `app/src/main/java/app/badcat/client/runtime/FileChapterContentCache.kt` | `585b3fb96b70d2d84536d507dd67112b5a0d312c` | flat digest-named files; indexed payload stores chapterUrl/content/time but no sourceId/bookUrl/index; legacy URL payload has no owner metadata; one process-wide Mutex and AtomicFile per entry |
| `app/src/main/java/app/badcat/client/runtime/CacheFilePruner.kt` | `e7931b71ec194d6417c03b0f641e1c891395df78` | LRU scans `*.json`, counts file bytes and deletes oldest files except protected target; no owner-aware metadata update |
| `integration-contract/src/main/kotlin/app/badcat/engine/ChapterContentCache.kt` | `95135a2cdd2b79ee0994b328012f25000ba07ad5` | only per-chapter `invalidate(sourceId, bookUrl, chapterIndex)`; no source/book invalidation or source revision |
| `integration-contract/src/main/kotlin/app/badcat/engine/ChapterContentSaveFence.kt` | `88fe8e5bdf8ee2ad685376d4a0d1d724c383f9ab` | process-wide per-chapter generation map; `token()` reads absent key as generation 0 without registering it; no owner-wide generation |
| `integration-contract/src/main/kotlin/app/badcat/engine/SourceChapterContentService.kt` | `8e2da87c300784fe4a0ca96e161c9597590e6e0f` | captures per-chapter token before network work and validates it before cache use/publication; no source descriptor revision or lifecycle lease |
| `app/src/main/java/app/badcat/client/runtime/BadcatReadingEngineFactory.kt` | `cd8946aaaffacef3d2a748a537736cf2798c96c8` | constructs a default-callback `FileBookSourceCatalog`; constructs a separate `FileChapterContentCache` for the content service; exposes the default catalog accessor |
| `app/src/main/java/app/badcat/client/FileBookSourceCatalog.kt` | `815c081940767dc3ab156f07fc94d3688dab1257` | catalog callback runs after the AtomicFile catalog commit for changed existing IDs/removals |
| `app/src/main/java/app/badcat/client/SourceCatalogActivity.kt` | `20ca409aa192ce4e2f7a7d6e41de9a8fac059e6b` | creates a separate catalog instance with callback to `RhinoSourceScriptRuntime.clearSourceState`; it does not share the factory's catalog/cache owner |
| `app/src/test/kotlin/app/badcat/client/runtime/FileChapterContentCacheTest.kt` | `03d92206fe7bfcdbac02ab50041edf09281b633e` | bounded read, digest separation and legacy/index namespace tests |
| `app/src/test/kotlin/app/badcat/client/runtime/FileChapterContentCacheAtomicFileTest.kt` | `8179bd26b9808c7397311454b4d83b46febb2ca0` | legacy/index round-trip, URL mismatch, per-index invalidation and interrupted AtomicFile write recovery |
| `app/src/test/kotlin/app/badcat/client/runtime/CacheFilePrunerTest.kt` | `42726e80a5f291d0e43455eb8db9686dc07349d8` | protected-target and LRU ordering |
| `integration-contract/src/test/kotlin/app/badcat/engine/ChapterContentSaveFenceTest.kt` | `2a172c9be06f9891f6b2f2969a834e3ecf2ecbc9` | per-key invalidation, concurrent generation changes, process-wide fence and publication serialization |

### Design findings

1. **A separate global sidecar index is not the safest first implementation.** It would introduce a second durable file whose contents must be committed consistently with every cache entry, LRU eviction and deletion. Two independent AtomicFiles cannot provide one atomic transaction. Data-first ordering can leave unindexed orphan data after a crash; index-first ordering can leave dangling references. Both need reconciliation and more failure states.
2. **Preferred ownership record: versioned metadata embedded in each new indexed cache entry.** Retain the current digest filename and add a versioned owner object (at minimum `sourceId`, source descriptor revision/fingerprint, `bookUrl`, `chapterIndex`) inside the same JSON payload as chapter content. One AtomicFile then commits body and owner metadata together. LRU eviction deletes the complete self-describing entry without a second index to update.
3. **Legacy policy must fail closed.** Existing indexed entries contain `chapterUrl` but not sourceId/bookUrl/index; legacy URL-keyed entries contain no reversible owner metadata. Do not infer ownership from the one-way digest and do not bulk-delete either format. Keep them readable under existing APIs and allow only the existing global LRU to reclaim them. New writes become owner-aware; migration is lazy and does not claim legacy entries were migrated.
4. **Owner scan/delete policy.** For a future source/book invalidation, enumerate only cache `.json` base entries under the known cache directory; open each through `AtomicFile.openRead()` so interrupted writes can recover their committed backup; parse within the existing 4 MiB bound; delete only when the embedded schema and every owner field exactly match. Corrupt, unknown-version, missing-owner and ambiguous entries are retained, not guessed. Use `AtomicFile.delete()` for a matched base entry so AtomicFile-managed recovery state is handled with it. Orphan sidecars without a safely recoverable base remain a test/recovery case and must not be blindly removed.
5. **The save fence needs an owner generation, not only a file scan.** A scan cannot find a request that captured a token but has not written a file. Add source/book generation values to the captured token (or an equivalent owner-epoch token) and increment the relevant generation before scanning/deleting. Keep per-chapter generations for precise invalidation. The current `token()` does not register absent keys, so a bulk invalidation cannot safely be implemented by iterating the existing chapter map alone.
6. **A source descriptor revision is required to reject stale retained source objects.** SourceId alone is not enough when an existing ID is replaced. Capture a stable fingerprint/revision of the full imported descriptor when resolving a source and include it in cache identity/token/payload. A request holding an old descriptor then cannot publish into the new descriptor's cache namespace after replacement. This revision must come from the retained full descriptor, not a reduced display projection.
7. **The callback owner must be unified.** Today the factory's catalog has a default no-op callback and creates the cache independently, while SourceCatalogActivity creates a different callback-enabled catalog for source mutation. A follow-up must define one application-scoped owner/graph that wires catalog replacement/removal to both source-runtime cleanup and cache invalidation, aggregating failures without skipping either cleanup. The service must receive the same cache/fence owner.
8. **Current service lifecycle is not yet sufficient for destructive purge.** The content service accepts a source object and captures a cache token before network work, but there is no explicit source revision or lifecycle lease in the service boundary. A retained old source object could begin a request after a catalog callback and capture a post-invalidation token unless the descriptor revision is part of the key/token. Therefore merely adding `invalidateSource(sourceId)` and deleting matching files is not safe.

### Feasibility decision and follow-up boundary

- **GO for a separately registered implementation** of self-describing indexed entries, source descriptor revision, source/book owner epochs, owner-aware scan/delete, and one shared application-scoped catalog/cache invalidation owner.
- **NO-GO for a separate global manifest file** in the first implementation; prefer an embedded per-entry owner record so content and ownership share one AtomicFile commit.
- **NO-GO for deleting legacy/unowned entries** or any entry whose owner metadata is missing, corrupt, unknown-version or mismatched.
- Implementation must preserve the existing 4 MiB per-entry and 64 MiB total limits, LRU behavior, URL mismatch checks, offline fallback, legacy URL-keyed compatibility and current per-chapter invalidation.
- Required focused tests for the follow-up: source replacement with unchanged sourceId/book/index/URL; old descriptor token cannot publish after replacement even if request starts late; source invalidation fences active requests with no existing file; book invalidation is isolated to one source/book; new owner metadata survives interrupted AtomicFile writes; legacy entries are retained; corrupt/unknown metadata is retained; matched purge removes base plus recovery sidecar; prune/delete cannot desynchronize a second index (none should exist); two factory/catalog instances share one owner; cleanup failures are aggregated and retries are idempotent; process restart reconstructs owner identity from files.
- Candidate implementation files (must be re-confirmed at implementation registration): `ChapterContentCache.kt`, `ChapterContentSaveFence.kt`, `SourceChapterContentService.kt`, `FileChapterContentCache.kt`, `BadcatReadingEngineFactory.kt`, `FileBookSourceCatalog.kt`, `SourceCatalogActivity.kt`, and the four focused cache/fence test files listed above. No code change is authorized by 4.27.483.
- Static inspection only. No tests/build/CI/device/runtime/network/live-source execution; no source/test/Gradle/workflow/DB/schema/UI/data modifications.
- **Task 4.27.483 result:** static design feasibility completed; recommended implementation boundary is clear, but no implementation has begun. Parent Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- **Next:** after rereading the updated overview, separately preregister the implementation and focused test task with these exact candidate files. Do not start Stage-1 or select a persistence provider.




## Task 026FK continuation registration — host chapter-cache owner metadata and lifecycle invalidation implementation (2026-11-29)

- **Task checkpoint:** 4.27.484; parent Task 026FK; exact start HEAD `8fc9381dc4ca2529e4ef17b141ba6999f2572527`; branch `integration/legado-upstream-runtime`; fixed Legado upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** implement the approved embedded owner metadata and source/book invalidation design for Badcat's host parsed-chapter cache, so source replacement/removal cannot reuse stale content or allow a request from an obsolete source descriptor to publish into the current cache namespace.
- **Scope:** version the indexed cache payload with exact owner identity; derive source revision from the complete retained `BookSource.rawJson`; carry source/book lifecycle epochs through save tokens; reject stale descriptor requests before cache read and after network fetch; implement exact-owner source/book invalidation using bounded AtomicFile reads and deletion; wire source catalog replacement/removal to both runtime-state and chapter-cache cleanup; preserve current per-chapter invalidation, legacy URL-keyed API, offline fallback, LRU and size limits.
- **Allowed tracked files:**
  - `integration-contract/src/main/kotlin/app/badcat/engine/ChapterContentCache.kt`
  - `integration-contract/src/main/kotlin/app/badcat/engine/ChapterContentSaveFence.kt`
  - `integration-contract/src/main/kotlin/app/badcat/engine/SourceChapterContentService.kt`
  - `integration-contract/src/main/kotlin/app/badcat/engine/ReadingEngine.kt` (only if the source revision contract requires a model accessor; preserve existing positional compatibility)
  - `integration-contract/src/main/kotlin/app/badcat/engine/SourceRevisionRegistry.kt` (new, if needed)
  - `app/src/main/java/app/badcat/client/runtime/FileChapterContentCache.kt`
  - `app/src/main/java/app/badcat/client/runtime/BadcatReadingEngineFactory.kt`
  - `app/src/main/java/app/badcat/client/FileBookSourceCatalog.kt`
  - `app/src/main/java/app/badcat/client/SourceCatalogActivity.kt`
  - `app/src/test/kotlin/app/badcat/client/runtime/FileChapterContentCacheTest.kt`
  - `app/src/test/kotlin/app/badcat/client/runtime/FileChapterContentCacheAtomicFileTest.kt`
  - `app/src/test/kotlin/app/badcat/client/runtime/CacheFilePrunerTest.kt`
  - `app/src/test/java/app/badcat/client/FileBookSourceCatalogLifecycleTest.kt`
  - `integration-contract/src/test/kotlin/app/badcat/engine/ChapterContentSaveFenceTest.kt`
  - `integration-contract/src/test/kotlin/app/badcat/engine/SourceChapterContentServiceTest.kt` (required for stale-descriptor service tests)
  - `integration-contract/src/test/kotlin/app/badcat/engine/SourceRevisionRegistryTest.kt` (new, if registry is introduced)
  - this audit note and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Dependencies:** completed Task 4.27.483 design feasibility; exact source/test blobs recorded in its checkpoint. No dependency on Stage-1 or provider selection.
- **Required invariants:** (1) new indexed entry body and owner metadata commit in one AtomicFile; (2) owner match requires exact sourceId + descriptor revision + bookUrl + chapterIndex; (3) source/book epoch increments before scanning/deleting and fences every pre-invalidation token, including requests with no existing file; (4) obsolete descriptor revision is rejected even if a request begins after replacement callback; (5) missing/corrupt/unknown-version/legacy entries are never bulk-deleted; (6) pruning has no separate manifest/index to desynchronize; (7) all catalog instances share revision state and cache invalidation ownership; (8) cleanup failures are surfaced/aggregated and retries are idempotent.
- **Acceptance tests:** source replacement with unchanged sourceId/book/index/URL; obsolete descriptor rejected before cache access and after in-flight network; owner epochs isolate source and book; in-flight no-file requests are fenced; exact owner purge removes only matching new-format entries; legacy/missing/corrupt/unknown metadata retained; AtomicFile interrupted-write recovery retains committed payload and owner metadata; purge handles base/backup sidecars; concurrent instances share fence/lock; catalog cleanup order/failure/retry semantics; existing digest, TTL/offline fallback, URL validation, LRU and per-chapter invalidation tests remain green.
- **Validation:** run focused integration-contract and app unit tests for the listed suites, then relevant module test/build tasks if the environment permits. Record exact commands and results. Do not claim tests/build/CI passed unless actually executed against the resulting exact HEAD.
- **Exclusions:** no Legado upstream changes; no DB/Room/schema or persistence-provider selection; no broad cache rewrite; no deleting legacy/unowned files; no UI redesign; no network/live-source/device testing; no Stage-1, Task 027 or full compatibility claim.
- **Stop conditions:** branch/pin drift; source revision cannot be derived from the full retained descriptor; no safe shared lifecycle owner can be established within listed files; any implementation would delete ambiguous/legacy entries; process/multiprocess or crash safety cannot be made testable; tracked diff outside the allowlist.
- **Status at registration:** REGISTERED / IN PROGRESS. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- **Next:** inspect exact source and tests at this registered HEAD, implement only the listed ownership/cache lifecycle slice, run focused tests, review the complete diff and update this checkpoint. Do not start Stage-1 or select a persistence provider.


## Task 4.27.484 implementation source-review checkpoint (2026-11-29)

- Review HEAD: 7319e3134526735af6b869d8b160d2de6a04ba25. Re-read ChapterContentCache.kt (95135a2cdd2b79ee0994b328012f25000ba07ad5), ChapterContentSaveFence.kt (88fe8e5bdf8ee2ad685376d4a0d1d724c383f9ab), SourceChapterContentService.kt (8e2da87c300784fe4a0ca96e161c9597590e6e0f), ReadingEngine.kt (4777ceae6af13633c2561c7fc77c4cbde3a87480), FileChapterContentCache.kt (585b3fb96b70d2d84536d507dd67112b5a0d312c), BadcatReadingEngineFactory.kt (cd8946aaaffacef3d2a748a537736cf2798c96c8), FileBookSourceCatalog.kt (815c081940767dc3ab156f07fc94d3688dab1257), SourceCatalogActivity.kt (20ca409aa192ce4e2f7a7d6e41de9a8fac059e6b), and focused tests.
- Current indexed cache lacks source revision/owner metadata; service does not check descriptor revision before cache read; save fence tracks only per-chapter generation. BookSource.rawJson is the available full-descriptor revision input for catalog-backed sources.
- Catalog callback runs after commit for changed imports/removals but not setEnabled. Factory and SourceCatalogActivity construct separate catalog/runtime/cache graphs. SourceLoginUiV2Activity constructs a catalog only for read-only all(). Catalog all() is the natural revision-registry observation point; post-commit mutation paths must publish the new complete descriptor set.
- **Allowlist amendment required before implementation:** add integration-contract/src/test/kotlin/app/badcat/engine/SourceChapterContentServiceTest.kt (blob a8592ea9c645c28e25240169282c6eab146982ca) because acceptance requires stale-descriptor checks before cache access and after in-flight network work. Existing cache/fence/catalog tests remain in the registered scope.
- Preserve existing ChapterContentCache implementors/fakes via source-compatible overloads where possible; do not introduce no-op invalidation. Unsupported owner-wide invalidation must fail closed.
- No implementation started; no source/test/Gradle/workflow/DB/schema/UI/data file changed; no tests/build/CI/device/runtime/network/live-source execution. Task 4.27.484 remains REGISTERED / IN PROGRESS.


### 4.27.484 implementation boundary re-review — catalog revision and lifecycle fan-out (2026-11-29)

- Re-review HEAD: `f660cbc3ed22a350a4a2d5b2dec1f30834f9c15e` (branch remained unchanged during this pass); fixed upstream unchanged.
- Exact host/contract evidence:
  - `SourceReadingEngine.kt` blob `70f1e0036a17b6d582744d612564842831b623f2`: `findSource()` resolves every operation through `catalog.all()`, including chapter-content entry. This is a viable synchronization point for publishing the complete current source-descriptor revision set before service invocation.
  - `ReadingEngine.kt` blob `4777ceae6af13633c2561c7fc77c4cbde3a87480`: `BookSource.rawJson` retains the full imported descriptor and is carried through `LegadoBookSource.toEngineSource()`; source revision can be derived from this complete JSON rather than a reduced display projection.
  - `FileBookSourceCatalog.kt` blob `815c081940767dc3ab156f07fc94d3688dab1257`: `all()` reads the current AtomicFile catalog; `importJson()` and `remove()` call the invalidation callback after commit; `setEnabled()` writes a changed descriptor but does not publish a revision or call invalidation. Callback failures are currently collapsed to source IDs.
  - `BadcatReadingEngineFactory.kt` blob `cd8946aaaffacef3d2a748a537736cf2798c96c8`: factory catalog has the default no-op invalidation callback; each `create()` constructs its own active script runtime and chapter-cache instance.
  - `SourceCatalogActivity.kt` blob `20ca409aa192ce4e2f7a7d6e41de9a8fac059e6b`: management UI creates another catalog whose callback clears only that Activity's lazily-created `sourceScriptRuntime`; it does not invalidate the factory-created chapter cache or other factory runtime instances.
  - `SourceLoginUiV2Activity.kt` blob `e165f541f269bf75db96610cb77e85f39c4dfc5b`: login screen reads the catalog through another instance; it does not mutate catalog state.
  - `SourceChapterContentService.kt` blob `8e2da87c300784fe4a0ca96e161c9597590e6e0f`: cache token is captured and cache read occurs before any source-descriptor freshness check; after network awaits, no source revision check occurs before parsing/return/publication.
  - `FileChapterContentCache.kt` blob `585b3fb96b70d2d84536d507dd67112b5a0d312c`: indexed file identity is sourceId + bookUrl + chapterIndex; payload stores chapterUrl but no source revision/owner tuple; source-wide/book-wide invalidation does not exist.
- **Required implementation refinement:** introduce one process-wide revision registry (current full descriptor revision by sourceId, including a catalog-initialized/removed state), and one process-wide lifecycle fan-out for all active source-script runtimes plus the chapter cache. Catalog `all()` must publish a complete snapshot; post-commit import, remove and setEnabled must publish the new snapshot before cleanup. Old source objects must fail closed if the registry is initialized and their revision is absent/different. Cache keys/tokens/payloads must include the same descriptor revision; source/book owner epochs must fence requests independently of whether a cache file exists.
- **Cleanup semantics:** mutation callback must fan out to every registered runtime and cache even if one cleanup throws; preserve all failures in the returned EngineResult rather than silently skipping later cleanup. Increment owner epochs before file scanning/deletion. Exact owner metadata is required for physical deletion; legacy URL-keyed entries, pre-owner indexed entries, corrupt JSON and unknown schema versions remain untouched.
- **Concurrency boundary:** current catalog mutex is process-wide and serializes AtomicFile access; cache has a process-wide Mutex and save fence. This is in-process only. No multiprocess guarantee is established. Tests must cover multiple factory/catalog instances in one process, catalog replacement racing content fetch, setEnabled changes, removed-source late requests, callback fan-out with multiple cleanup failures, and retry idempotency.
- **No implementation in this checkpoint:** no source/test/Gradle/workflow/DB/schema/UI/data file changed; no test/build/CI/device/runtime/network/live-source command executed. Static GitHub review only.
- **Task 4.27.484 remains IN PROGRESS.** Before code changes, the implementation must cover the shared lifecycle owner and all mutation paths above; if that cannot be done within the registered allowlist, amend the allowlist first. Do not implement only a cache file purge or only per-chapter fence extension. Parent gates unchanged.



### 4.27.484 current-HEAD recheck and implementation clarification — 2026-11-29

- Rechecked the mandatory master workflow and this third-category overview at exact branch HEAD `763b3e0c353dc45a1f28e37c81fc4e305fa62f9c`. Commit `763b3e0c353dc45a1f28e37c81fc4e305fa62f9c` changes only this audit note and this overview relative to `f660cbc3ed22a350a4a2d5b2dec1f30834f9c15e`; all registered product/test source blobs are unchanged.
- Exact additional source evidence: `integration-contract/src/main/kotlin/app/badcat/engine/SourceRuntime.kt` blob `c99001865c1c4eaeae7979af7d5c85daabe9f09c` confirms `SourceScriptRuntime` has no generic lifecycle-clear method. However `app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt` blob `879d6ed978894b16271cf5207348176fd040eda7` already keeps weak references to all live Rhino runtime instances and `clearSourceState(sourceId)` fans cleanup out to every live instance, aggregating failures. Existing `RhinoSourceScriptRuntimeTest.kt` blob `803831e73835409155629a3255776cc3c808a8cf` includes `clearingSourceStateFromOneRuntimeInvalidatesEveryLiveRuntimeInstance`. Reuse this existing Rhino fan-out; do not broaden the generic contract or edit Rhino internals unless a concrete gap is demonstrated.
- Factory-created and catalog-created paths still need one common invalidation entry point. Register the factory's live Rhino runtime and every FileChapterContentCache instance with one process-wide host lifecycle coordinator; use an active Rhino runtime to invoke the existing process-wide fan-out. If an injected non-Rhino SourceScriptRuntime cannot provide cleanup, fail closed and surface that cleanup failure rather than silently treating it as cleared.
- **No new file is needed for the lifecycle coordinator:** keep it within the already allowed `BadcatReadingEngineFactory.kt` and/or `FileBookSourceCatalog.kt`. Keep `SourceRevisionRegistry.kt` and `SourceRevisionRegistryTest.kt` as conditional new files already permitted by the registration. `SourceChapterContentServiceTest.kt` remains explicitly allowed.
- Implementation sequence is cohesive and serialized: add descriptor revision registry + fence token epochs + owner metadata/cache scan; wire all catalog mutation paths (import/replacement/remove/setEnabled and retry after committed cleanup failure) to the same coordinator; then add/extend the registered focused tests. No cache-only or runtime-only partial commit.
- Current task allowlist remains sufficient; no additional tracked path is authorized. All exact source/test evidence above was read at `763b3e0c353dc45a1f28e37c81fc4e305fa62f9c`. Task remains REGISTERED / IN PROGRESS; no product/test file has been modified and no tests/build/CI/device/runtime/network/live-source command was executed. Parent gates unchanged.


### Task 4.27.484 implementation + validation handoff — 2026-11-29

- Implementation source commit: `e66a5414be44ba2020421e438d55af721caee651`; focused cache-owner retention test: `62d7b8476f3cf73b52fafdcd6cc9d7a74d58f430`; documentation checkpoint: `bf24cd05283c2cd867b5f88273c560087713f28b`.
- Changed product/contract files: `ChapterContentCache.kt`, `ChapterContentSaveFence.kt`, `SourceChapterContentService.kt`, new `SourceRevisionRegistry.kt`, `FileChapterContentCache.kt`, `BadcatReadingEngineFactory.kt`, `FileBookSourceCatalog.kt`, `SourceCatalogActivity.kt`. Tests: `ChapterContentSaveFenceTest.kt`, `SourceChapterContentServiceTest.kt`, new `SourceRevisionRegistryTest.kt`, `FileBookSourceCatalogLifecycleTest.kt`, and `FileChapterContentCacheAtomicFileTest.kt`.
- Implemented descriptor revision snapshot publication, source/book epochs, cache owner schema v1, exact-owner invalidation, retained ambiguous entries, shared cache/runtime cleanup fan-out, `setEnabled` invalidation, and absent-source removal retry. The source/book epoch and cache scan are in-process only.
- CI at source commit `e66a5414...`: Android debug build run `46281524738` reached the Third-category Runtime app unit-suite step, which failed; the job was still active at the last observation. Failure logs were not retrievable at that moment. This is a real failure signal, not a pass. The follow-up cache-owner test and documentation commits occurred after that run and have no validation evidence yet.
- The source commit's combined status was empty; the Actions REST query showed three push runs on `e66a5414...`: Android debug build `46281524738`, pinned Room/model PoC `46281524590`, and HtmlUnit API-28 PoC `46281524576`. These workflows test different scopes; neither pinned PoC substitutes for chapter-cache focused validation.
- **Acceptance not met:** focused test result and failure cause are unresolved; no exact-HEAD successful app test/build result; no cache owner test run; no proof of all acceptance cases (notably multiple factory/catalog instances, source/book purge sidecars, runtime/cache multi-consumer failure aggregation, and committed import/setEnabled cleanup retry). Do not mark Task 4.27.484 complete.
- Next: inspect exact-head Actions logs and test reports, fix all failures, run focused integration-contract + app suites, then re-run relevant CI against the resulting exact SHA. Preserve parent gate states: Task 026FK PARTIAL / IN PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### 4.27.484 cleanup retry correction — 2026-11-29

- Source/test correction commit: `438010fdb7f4f3ae15372a7a67a6dd65e3ca40a6` (parent `9de20a739fc16654c2b11ef98e9f592e0614ec72`). Changed only `app/src/main/java/app/badcat/client/FileBookSourceCatalog.kt` and `app/src/test/java/app/badcat/client/FileBookSourceCatalogLifecycleTest.kt`.
- Exact-HEAD CI evidence at parent `9de20a7...`: Android debug run `46282066524` completed the Kotlin compile steps and executed 356 app unit tests; one failure was `FileBookSourceCatalogLifecycleTest.removeInvalidatesOnlyAfterCatalogCommitAndOnlyWhenSourceExists`. The old test expected an absent-source remove not to invoke cleanup, contradicting the new retry contract. Retry diagnostic artifact classified this as a non-retryable Gradle test failure, not a transient Maven 429.
- Correction: retain failed source cleanup IDs in a process-wide pending set protected by the existing process-wide catalog mutex. Subsequent import, setEnabled (including an idempotent same-value call), or remove operations retry pending IDs. Successful cleanup clears the pending ID; failures remain queued. This is process-local retry state; it does not claim process-death durability or multiprocess coordination.
- Updated the absent-remove assertion and added focused catalog tests for import-replacement retry and setEnabled retry after the catalog mutation has committed but cleanup fails. Updated the existing cleanup-failure test to complete its retry and avoid leaving pending state behind.
- New Android debug CI run `46282809512` targets exact source/test SHA `438010fdb7f4f3ae15372a7a67a6dd65e3ca40a6`. At this checkpoint, contract unit tests were still running and the app unit suite had not started; no result is claimed. Combined status is empty. No local tests/build were run.
- Task 4.27.484 remains IN PROGRESS pending exact-SHA focused/app tests and remaining acceptance review. Parent gates remain Task 026FK PARTIAL / IN PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### 4.27.484 cancellation-safe cleanup retry correction — 2026-11-29

- **Source/test commit:** `33acdcc8a91cf5885e1959190ee893124a1a8649`, parent `73304ef342f1ff91dd4436aa962e0143a5f2534b`. Changed only `FileBookSourceCatalog.kt` and `FileBookSourceCatalogLifecycleTest.kt`.
- **Finding fixed:** after a catalog mutation had committed, a coroutine cancellation during runtime/cache cleanup was rethrown before the source ID entered the pending retry set. A subsequent idempotent `setEnabled` could therefore miss the interrupted cleanup. The correction queues every cleanup target before propagating cancellation; re-running cleanup remains idempotent.
- **Regression test added:** `cancellationDuringCommittedCleanupIsQueuedForRetry`; it verifies cancellation propagates and a later same-value `setEnabled` retries cleanup successfully. This test has been committed but has not yet been executed on this exact SHA.
- **Prior exact-SHA CI:** Android run `46282809512` targets `438010fdb7f4f3ae15372a7a67a6dd65e3ca40a6`. Contract unit tests, authentic Legado runtime model contract tests, and Third-category app unit suite all completed successfully; the job then remained active in real Android CookieManager instrumentation (API 28). The run is not complete, and these successes do not validate the new cancellation regression test on `33acdcc8...`.
- **Current exact-SHA CI:** Android debug run `46283450825` targets `33acdcc8a91cf5885e1959190ee893124a1a8649` and is in progress. Separate pinned Room/model run `46283450815` and HtmlUnit SlotMap run `46283450917` also target this SHA; they do not substitute for the Android task acceptance.
- **Remaining acceptance review:** tests still need explicit proof for multi-instance lifecycle fan-out/consumer aggregation and cache owner purge sidecar behavior. Cache/catalog revision and epoch coordination remains process-local; no multiprocess guarantee is claimed.
- **Status:** Task 4.27.484 remains IN PROGRESS. Task 026FK PARTIAL / IN PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete pinned Legado compatibility NOT ESTABLISHED.


### 4.27.484 cancellation and owner-purge regression coverage — 2026-11-29

- **Cancellation-safe retry source/test commit:** `33acdcc8a91cf5885e1959190ee893124a1a8649`. If cleanup is cancelled after the catalog mutation commits, all current and pending cleanup targets are now queued before cancellation propagates. Added `cancellationDuringCommittedCleanupIsQueuedForRetry`.
- **Owner purge regression tests:** `7a105167de8226cca7cb0cd48a52c57338fd6b50` added `sourcePurgeRemovesOwnedBackupSidecarAcrossCacheInstances`; follow-up `6f01c9f22246c6325e76fc80bc16e7d618cff157` made the assertion explicitly verify shared cache visibility from both cache instances. `def90c5f755f8315080d1aec61cf9d8c36265e7a` added `bookPurgeDeletesOnlyExactOwnerBookAndPreservesSiblingBook`.
- These tests are within the existing Task 4.27.484 allowlist. They have been committed but are not yet confirmed passing on the current exact HEAD.
- **CI:** exact current source/test SHA `def90c5f755f8315080d1aec61cf9d8c36265e7a` has Android debug run `46283809974` in progress. Its separate pinned Room/model and HtmlUnit PoC runs are `46283810021` and `46283810025`. Earlier Android runs for intermediate commits remain active; their results cannot substitute for current exact SHA.
- Prior Android run `46282809512` on `438010f...` has already completed Contract unit tests, authentic Legado runtime model contract tests, and the Third-category app unit suite successfully; it is still running later API 28/API 35 instrumentation and best-effort live-source steps. The cancellation and owner-purge regression tests were added after that SHA and are not covered by those successes.
- **Remaining review:** no dedicated assertion yet proves host lifecycle coordinator fan-out aggregation across every live runtime/cache consumer. Process-death persistence and multiprocess coordination remain out of scope/unproven.
- **Status:** Task 4.27.484 remains IN PROGRESS; Task 026FK PARTIAL / IN PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete pinned Legado compatibility NOT ESTABLISHED.


### 4.27.484 lifecycle fan-out aggregation coverage — 2026-11-29

- **Coordinator change/test commit:** `3a9f950c250017ffe88b69ccbad813b92ed25977`. Added explicit `unregisterRuntime` so tests and host lifecycle owners can remove a registered runtime; added `lifecycleCoordinatorAggregatesEveryUnsupportedRuntimeConsumer`, which registers two distinct unsupported runtimes, verifies both failures are aggregated, and unregisters them in `finally`.
- **Current implementation/test chain:** cancellation retry `33acdcc8...`; source owner backup-sidecar and cross-instance cache visibility `7a105167...` + `6f01c9f...`; exact book-owner purge `def90c5f...`; runtime failure aggregation `3a9f950c...`. These commits stay within the existing Task 4.27.484 allowlist.
- **Current exact-SHA CI:** Android debug run `46283966717`, pinned Room/model run `46283966722`, and HtmlUnit SlotMap run `46283966714` target `3a9f950c250017ffe88b69ccbad813b92ed25977`; all were queued at last check. No test result is claimed for this SHA.
- Previous Android run `46282809512` on `438010f...` has passed its Contract, authentic Legado runtime model, and Third-category app unit-suite steps, but remains in progress in later instrumentation/live-source steps. It does not cover the later cancellation, sidecar, book-purge or coordinator aggregation tests.
- **Remaining acceptance review:** source/book owner metadata deletion and preservation cases have targeted tests committed; exact-SHA execution remains pending. The lifecycle coordinator still has only process-local ownership; process-death durability and multiprocess safety are not established.
- **Status:** Task 4.27.484 remains IN PROGRESS. Task 026FK PARTIAL / IN PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### 4.27.484 cache/runtime cleanup fan-out regression and exact-SHA validation — 2026-11-30

- **Test/source commit:** `c133a9a6a0ac2b9f48da31466953a145ee529f76` (parent `a5565b83841f58154fb28396e61d1266790bedef`). Changes are confined to the already registered allowlist: `BadcatReadingEngineFactory.kt` and `FileBookSourceCatalogLifecycleTest.kt`.
- Added `HostSourceLifecycleCoordinator.unregisterCache` for deterministic test cleanup and `lifecycleCoordinatorContinuesAfterCacheFailuresAndAggregatesEveryConsumer`. The test registers two cache instances whose cache-directory enumeration deliberately fails, then two runtimes without source-state cleanup support. It asserts all four failures are aggregated (two cache + two runtime), demonstrating cache failures do not short-circuit later runtime consumers.
- **Exact-SHA Android CI:** run [46287079686](https://github.com/xkszds/badcat-legado-client/actions/runs/46287079686), job `141422065119`, exact SHA `c133a9a6a0ac2b9f48da31466953a145ee529f76`, completed SUCCESS. Steps `:integration-contract:verifyPinnedLegadoRuntimeJar :integration-contract:test`, `:legado-runtime:testDebugUnitTest`, `:app:testDebugUnitTest`, API 28 and API 35 real-emulator instrumentation, debug APK assembly, DEX class-definition verification, and both live-source E2E smoke steps all completed successfully.
- App unit result: **363/363 pass**, 0 failures/errors/skips. `FileBookSourceCatalogLifecycleTest`: 14/14 pass, including the new four-consumer aggregation test. `FileChapterContentCacheAtomicFileTest`: 7/7 pass, including owner metadata retention, AtomicFile recovery, source sidecar purge across cache instances, and exact book-owner purge. `legado-runtime:testDebugUnitTest`: 24/24 pass (3 model + 3 UI model + 18 host-port contract tests). Integration-contract test task completed successfully.
- Android instrumentation: API 28 **5/5 pass**; API 35 **5/5 pass**. Both RuleAnalyzer packaging reports say pass. Debug APK artifact `15320657871`, 32,057,561 bytes, SHA-256 `597c9553a58b9ef7eda4b961eb92fa27356c0eeda70c8e431bc249fa83217669`; DEX report confirms `io.legado.app.model.analyzeRule.RuleAnalyzer` is defined in the APK.
- Live source smoke: Bixiange GBK POST search → detail → 114-page TOC → content passed; Pinshuzhai search → detail → 1,650-chapter TOC → content passed. These are two real-source samples, not complete source compatibility proof.
- Parallel exact-SHA workflows also completed SUCCESS: pinned Room/model run `46287079651` (job `141422063713`) and HtmlUnit SlotMap API 28 run `46287079620` (job `141422063584`). G2d source-group compile probe succeeded but remains a probe only, not Stage-1 acceptance.
- **Limitations / status:** revision registry, owner epochs and cleanup retry remain process-local; multiprocess coordination and process-death durability are not established. This CI proves the registered tests and build at the exact source/test SHA only. Task 4.27.484 remains IN PROGRESS pending final source/diff and acceptance-matrix review. Parent gates unchanged: Task 026FK PARTIAL / IN PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### 4.27.484 cross-catalog revision/cache integration test and exact-SHA validation — 2026-11-30

- **Source/test commit:** `a5ac2a2aec965804c7c13c86c104694e0dcc251a` (parent `11e2a5806f1a52b50fafd633b1bd9f66d5a2130a`). The only changed path is the already allowlisted `app/src/test/java/app/badcat/client/FileBookSourceCatalogLifecycleTest.kt`; no production source, build, workflow, DB/schema, or UI file changed.
- Added `separateCatalogInstancesShareRevisionRegistryAndInvalidateSharedCache`: instantiate two independent `FileBookSourceCatalog` objects; import and resolve a source through the first; create an indexed cache entry with its descriptor revision; replace the same source ID through the second catalog; assert the process-wide registry rejects the old descriptor, the shared cache no longer returns the old entry, and the new descriptor has a distinct current revision. Cleanup unregisters the cache and removes the test source/cache directory.
- **Exact-SHA Android debug CI:** run [46310149116](https://github.com/xkszds/badcat-legado-client/actions/runs/46310149116), job `141494458647`, exact SHA `a5ac2a2aec965804c7c13c86c104694e0dcc251a`, completed SUCCESS. All 49 substantive job steps completed successfully, including pinned-source verification, contract tests, authentic Legado model tests, `:integration-contract:verifyPinnedLegadoRuntimeJar :integration-contract:test`, app unit suite, API 28/API 35 instrumentation, debug APK assembly, DEX class-definition verification, and live-source smoke steps.
- **App JUnit:** `:app:testDebugUnitTest` **364/364 pass**, 0 failures/errors/skips; report summary lists 41 JUnit files/suites. `FileBookSourceCatalogLifecycleTest` is **15/15 pass** and its XML explicitly contains `separateCatalogInstancesShareRevisionRegistryAndInvalidateSharedCache` with no failure. `FileChapterContentCacheAtomicFileTest` remains included in the successful app suite. `:legado-runtime:testDebugUnitTest` contributes 24/24 passing contract tests (3 model + 3 UI model + 18 host-port); combined archived XML totals 388 tests with 0 failures/errors/skips.
- **Android instrumentation:** API 28 **5/5 pass** and API 35 **5/5 pass**. Each report confirms `authenticPinnedRuleAnalyzerIsPresentAndCallableFromTargetApk`. Debug APK artifact `15330051315`, 32,057,561 bytes, SHA-256 `3d83a429e69c563e0d133065f9fbbfb9c61c74e62503855bfd58587d3e9ce745`. DEX verification artifact `15329731918` reports status pass and confirms `io.legado.app.model.analyzeRule.RuleAnalyzer` is defined in the APK.
- **Live-source smoke:** Bixiange GBK POST search → detail → 114-page TOC → content passed (artifact `15329916661`). Pinshuzhai search → detail → 1,650-chapter TOC → content passed (artifact `15329238445`). These are two concrete source samples only; they do not establish complete source compatibility.
- **Parallel exact-SHA workflows:** pinned Room/model run [46310149107](https://github.com/xkszds/badcat-legado-client/actions/runs/46310149107), job `141494458578`, SUCCESS; API 35 instrumentation ran 3/3 tests with 0 failures/errors/skips. HtmlUnit SlotMap API 28 PoC run [46310149174](https://github.com/xkszds/badcat-legado-client/actions/runs/46310149174), job `141494458832`, SUCCESS; its report deliberately reproduces the unpatched pinned-jar verifier/private-lookup failure on API 28 and API 35, then verifies the patched fork runtime 3/3 on each API. This is a scoped dependency compatibility PoC, not full Legado acceptance.
- G2d stage-1 authentic source-group compiler probe completed successfully in the Android workflow, but remains a compiler probe only and is not Stage-1 acceptance.
- **Limitations / status:** the process-wide revision registry, owner epochs and cleanup retry are process-local; multiprocess coordination and process-death durability remain unestablished. This validation is bound to source/test SHA `a5ac2a2...`; subsequent documentation-only commits do not inherit CI validation. Task 4.27.484 remains IN PROGRESS pending final acceptance-matrix and source/caller review. Parent gates unchanged: Task 026FK PARTIAL / IN PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### 4.27.484 final acceptance-matrix and caller-closure review — 2026-11-30

- Re-read the registered Task 4.27.484 acceptance criteria and reviewed the exact source/test snapshot `a5ac2a2aec965804c7c13c86c104694e0dcc251a`, including catalog, factory, lifecycle coordinator, cache, revision registry, save fence, chapter service, all focused tests, and all catalog callers.
- **Caller closure:** `SourceCatalogActivity` registers its Rhino runtime and constructs `FileBookSourceCatalog` with the shared `HostSourceLifecycleCoordinator.invalidateSource` callback; its import, setEnabled, and remove paths use that catalog. `BadcatReadingEngineFactory` uses the same callback and registers the active runtime plus each created file cache. `SourceLoginUiV2Activity` only reads `FileBookSourceCatalog.all()`; it has no mutation path.
- **Runtime closure:** `RhinoSourceScriptRuntime.clearSourceState` clears process-wide source globals and every live Rhino instance's source-scoped Java/source/cache extensions, key-value store, file cache, login session, and Cookie state while holding the source lock; cleanup errors are aggregated. Existing `clearingSourceStateFromOneRuntimeInvalidatesEveryLiveRuntimeInstance` test covers cross-instance clearing.
- **Acceptance matrix:** descriptor snapshot/replacement/removal and setEnabled publication; stale descriptor rejection before cache read and during fetch; process-wide source/book save epochs; complete versioned owner tuple written atomically with indexed content; exact known-owner source/book purge; legacy, corrupt, and unknown-version retention; AtomicFile recovery and backup sidecar deletion; separate catalog/cache instances; cache/runtime fan-out despite ordinary cleanup failures; committed cleanup retry for import/setEnabled/remove and cancellation; and rawJson-less manual sources remaining untracked are all represented by implementation plus focused tests. Exact-SHA JUnit and instrumentation results are recorded immediately above in the `a5ac2a2...` validation checkpoint.
- **Scope decision:** Task 4.27.484 is **COMPLETE for its registered process-local lifecycle/cache-owner scope**. The retry queue, revision registry, epochs, and synchronization are process-local. Process-death durability of pending cleanup and multiprocess coordination are explicitly not established and are not claimed as completed capabilities. No additional source change was necessary after the exact-SHA validation.
- **Parent gates remain unchanged:** Task 026FK PARTIAL / IN PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full fixed-SHA Legado compatibility NOT ESTABLISHED. The documentation-only completion checkpoint is not covered by the earlier CI runs, which validate source/test SHA `a5ac2a2...` only.


### 4.27.484 current-branch reconciliation — 2026-11-30 (source/diff only; no CI audit)

- Current branch HEAD before this documentation update: `e2d6579fe3689d98efe7d0769ef71687791cc714`.
- Compared the registered validated source/test SHA `a5ac2a2aec965804c7c13c86c104694e0dcc251a` to current HEAD. The net changed-file list contains documentation paths only; no production or test source path changed. This confirms the exact implementation/test snapshot reviewed in the final acceptance-matrix checkpoint is still the current source/test snapshot.
- This reconciliation did not query Actions, inspect CI logs/artifacts, run tests/builds, or treat subsequent documentation commits as inherited CI validation.
- **Disposition reaffirmed:** Task 4.27.484 is COMPLETE for its registered process-local source/book revision, cache-owner and lifecycle cleanup scope. Process-death durability and multiprocess coordination remain explicitly unproven/out of scope. Parent Task 026FK remains PARTIAL / IN PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full fixed-SHA Legado compatibility NOT ESTABLISHED.
