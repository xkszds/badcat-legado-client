## 1460 — Repair HTTP adapter regression test discovery

- Corrected the SharedHttpHelperAdapterTest annotations: removed the duplicate @Test on the callback-scoped streaming test and added the missing @Test to the fail-closed raw-response test. Before this correction, the source could fail Kotlin test compilation and the raw-response refusal case was not discoverable by JUnit.
- This is test-source hygiene only. It does not close caller-owned live ResponseBody lifecycle or expand raw byte/stream ABI. No test/Gradle/CI/APK/server action; verification remains source inspection only.
- Next: implement a true caller-owned response handle through the existing shared OkHttpSourceRequestClient, with cancellation and close ownership; then complete raw byte/stream APIs, Cronet runtime/loader/init, and AnalyzeUrl.

## 1459 — Migrate pinned ResponseBody text/BOM and ZIP decompression helpers

- Added the pinned `Utf8BomUtils` byte/string helpers in the existing `io.legado.app.utils` package, preserving the upstream BOM length boundary and behavior.
- Added `ResponseBody.text(encode)`: consume bytes, remove UTF-8 BOM, then prefer explicit charset, HTTP content-type charset, and finally the existing `EncodingDetect.getHtmlEncode` fallback, matching pinned `OkHttpUtils.kt`.
- Added `ResponseBody.decompressed()`: return non-ZIP bodies unchanged; for exact `application/zip`, open the first ZIP entry and expose a streaming metadata-empty body with unknown length. The wrapper's source owns/closes the ZipInputStream.
- Added JVM regression source for BOM helpers, explicit/header charset paths, and first-entry ZIP streaming. Not executed. The HTML charset-detection fallback is wired to the existing EncodingDetect but not independently executed.
- Remaining HTTP gaps: caller-owned live ResponseBody call/cancel lifetime, full raw byte/stream ABI, Cronet runtime artifact/loader/init and AnalyzeUrl. No Gradle/test/CI/APK/server action.

## 1458 — Migrate pinned OkHttp Request.Builder construction helpers

- Migrated the request-construction portion of pinned `OkHttpUtils.kt` into `OkHttpRequestBuilderExtensions.kt`: `addHeaders`, both GET query overloads, raw/Map form POST, multipart POST (File/ByteArray/String/GSON fallback), and nullable JSON POST.
- These extensions only construct OkHttp `Request` objects. They do not create a client or execute requests; the existing shared `SourceRequestClient` remains the sole source transport owner.
- Reused the already-present shared `io.legado.app.utils.GSON` from `:legado-model-runtime`; no second Gson configuration was added. Multipart follows the pinned `Map<String, Any>` shape and its `fileName` / `file` / optional `contentType` keys.
- Added JVM regression source for query encoding/replacement, addHeader semantics, form encoding, JSON body, and multipart field/file variants. Not executed.
- Still open: pinned `ResponseBody.text()` BOM/charset semantics (Utf8BomUtils dependency), ZIP decompression wrapper, caller-owned live ResponseBody lifecycle, full raw byte/stream ABI, Cronet runtime artifacts/loader/init, and AnalyzeUrl. No Gradle/test/CI/APK/server action.

## 1457 — Expose callback-scoped live response consumption through the shared HTTP owner

- Added `SharedHttpHelperAdapter.consumeResponseStream`, delegating to the existing `SourceRequestClient.executeStreaming` rather than buffering the complete response or creating another OkHttp client.
- The callback receives the live `InputStream` only for the callback duration. The stream must not be retained; after callback completion the returned `SourceHttpResponse` contains response metadata only, with no fabricated raw `Response` or replayable body.
- Added a JVM regression source proving the streaming path is used instead of buffered `execute`, bytes are consumed inside the callback, and the returned metadata does not claim a raw response. Test source is not executed.
- This is a safe callback-scoped streaming capability, **not** parity with pinned `newCallResponseBody()` returning a caller-owned live `ResponseBody`. That API requires an owned call/response handle whose close/cancel lifecycle can outlive the suspending adapter call. Request.Builder helpers, multipart upload, full raw-byte/stream response ABI, Cronet and AnalyzeUrl remain open. No Gradle/test/CI/APK/server action.

## 1456 — Add response-returning HttpHelper bridge over the shared source transport

- Added `SharedHttpHelperAdapter` for the pinned `newCallResponse`, `newCallResponseBody` and `newCallStrResponse` response-returning API slice. It delegates to the injected `SourceRequestClient`, forwards the pinned non-negative retry count, preserves the decoded body/call-time in `StrResponse`, and returns only the transport's buffered raw OkHttp response snapshot.
- Raw responses remain caller-owned and must be closed. The adapter fails explicitly when a transport path (for example a data-URI fast path or a host fake) has no raw OkHttp response; it does not fabricate a network response or create another OkHttpClient.
- Added JVM regression source for retry forwarding, StrResponse metadata/body and fail-closed raw-response behavior. Test source is not executed. This is only the response-returning helper slice: Request.Builder construction helpers, raw InputStream/binary/multipart upload, Cronet and AnalyzeUrl remain open. No Gradle/test/CI/APK/server action.

## 1455 — Reconcile pinned HttpHelper/Cronet dependencies with the existing shared HTTP runtime

- Audited pinned `HttpHelper.kt` and `CronetHelper.kt` against current `main`. The existing `OkHttpSourceRequestClient` already owns source-request timeout, redirect/TLS policy, User-Agent/default headers, cookie-store integration, proxy-scoped clients, retries, response decoding/decompression, data-URI handling and cancellation; `LegadoSharedJsLibHttpFetcher` separately preserves the pinned no-cookie jsLib request shape. `CookieManager`, `SSLHelper` and pinned `RequestMethod` are already present.
- The upstream global `okHttpClient` / `getProxyClient` / manga progress client and Cronet interceptor/loader are not present as app APIs. Blindly copying `HttpHelper.kt` would create a second HTTP client owner and duplicate transport policy; Cronet migration also requires the pinned loader/runtime artifact and initialization lifecycle, not only `CronetHelper.kt`.
- Therefore the next implementation is an app-facing pinned HttpHelper API adapter over the existing shared request owner, preserving separate NO_COOKIES jsLib behavior; then migrate Cronet only with its real loader/runtime dependency closure. Do not claim AnalyzeUrl is closed. Static source/reference review only; no production code or test changed, no Gradle/test/CI/APK/server action.

## 1454 — Migrate the pinned AnalyzeUrl RequestMethod leaf model

- Migrated the exact upstream `io.legado.app.help.http.RequestMethod` enum (GET, POST, HEAD) into `:legado-model-runtime`, preserving the pinned public package, names and order required by AnalyzeUrl.
- Added an app JVM regression for the exposed enum values/order. Test source is authored but not executed. This closes one leaf model only; it does not claim HttpHelper, Cronet, BackstageWebView or AnalyzeUrl runtime completion. No Gradle compile/test, CI, APK build or server access.

## 1453 — Connect the pinned BaseSource rate-limit API to the shared request limiter

- Added the app-facing ConcurrentRateLimiter wrapper with pinned `withLimit`, `withLimitBlocking` and `updateConcurrentRate` entry points. It delegates to the existing process-wide LegadoConcurrentRateLimiter, preserving source-keyed frequency windows without a second counter map or a premature AnalyzeUrl.ConcurrentRecord placeholder.
- This closes the direct ConcurrentRateLimiter dependency imported by BaseSource/AnalyzeUrl. Existing integration-contract limiter tests cover the shared algorithm; this wrapper has not been compiled or independently tested. No CI, APK build or server access.

## 1452 — Connect real BookSource model resolution and source extensions

- Migrated the pinned RssSource model and BaseSourceExtensions/BookSourceExtensions. The UI-owned explore-info map was replaced with the already-extracted ExploreInfoMapStore; no duplicate UI cache owner was introduced.
- Added a lossless BookSource raw-JSON lookup on LegadoCoreModelStore. It validates the typed/raw Room identity pair before returning JSON, and BookSourcePart.getBookSource() now deserializes the actual pinned BookSource model rather than the app.badcat.engine DTO. Explore-kind parsing and cache invalidation use that real model.
- Static source/reference review only. No Gradle compile/test, CI, APK build or server access. ConcurrentRateLimiter, SourceHelp/SourceVerificationHelp, BackstageWebView, BatchContentContext, AnalyzeRule/AnalyzeUrl, WebBook and UI host dependencies remain open.

## 1451 — Migrate pinned BookSource/BaseSource/JsExtensions runtime model types

- Migrated the pinned JsExtensions default JavaScript API surface, BaseSource contract, BookSource entity/model and RssArticle model from fixed upstream commit 330e606c4d57e08adc056ff8ab7a4132c784da9. Removed only the unused AudioPlay import from BookSource; BookSource is not registered as a second Room owner because the existing raw-JSON source catalog remains the persistence owner.
- This closes the actual type definitions consumed by the already-present JsSourceEngine and rule models. The cluster is not yet compile-closed: SourceHelp/SourceVerificationHelp, BackstageWebView, ConcurrentRateLimiter, BaseSource/BookSource extensions, BatchContentContext, AnalyzeRule/AnalyzeUrl, RssSource/WebBook and UI host dependencies remain to be migrated. No Gradle compile/test, CI, APK build or server access.

## 1450 — Close the pinned BookListRule model dependency

- Migrated the pinned BookListRule interface into legado-model-runtime. This closes the direct supertype referenced by the already-migrated ExploreRule and SearchRule models; the shared property names and mutability match the fixed upstream contract.
- Static source/reference check only. No Gradle compile/test, CI, APK build or server access. Real app BookSource/BaseSource/JsExtensions/AnalyzeUrl runtime remains open and is the next dependency chain.

## 1449 — Expose image cache generation snapshots for stale-write fencing

- Added the pinned imageSaveVersion snapshot API over the per-image generation counter and extended the Android instrumentation source to assert generation increments on publication, replacement and invalid-cache deletion.
- This completes the local image-cache invalidation token surface needed by the next multi-resource transaction step; no remote fetch or multi-file transaction is claimed. Test source remains unexecuted; no Gradle compile/test, CI, APK build or server access.

## 1448 — Migrate per-book image cache validation and atomic single-image publication

- Added the pinned per-book image cache key/path and suffix contract, AtomicFile-backed image publication, image-size-cache invalidation, version increments on image replacement/deletion, and bitmap/SVG validation for chapter image resources.
- Added Android instrumentation source covering SVG acceptance, atomic byte-for-byte publication, malformed-image rejection and invalid-cache deletion. Test source has not been executed.
- This is the image-cache primitive slice only. AnalyzeUrl/real BookSource-backed remote fetch, source-specific ImageUtils decode, multi-file chapter+image resource transaction, image retention cleanup and global invalid-cache cleanup remain open. No Gradle compile/test, CI, APK build or server access.

## 1447 — Migrate pinned Server, CustomUrl and per-server WebDAV authorization

- Migrated the pinned Server Parcelable/Room model and WebDavConfig contract, added the servers table with a non-destructive 4-to-5 Room migration, and exposed the synchronous Server DAO through the existing appDb singleton.
- Migrated CustomUrl URL/attribute parsing and connected WebDAV-origin serverID metadata to the Basic Authorization construction path. The existing global WebDAV preference fallback remains for origins without serverID.
- Added JVM CustomUrl attribute round-trip and Android Room Server DAO regression sources; neither test has been executed. Static source review only. No Gradle compile, Room migration execution, CI, APK build or server access. Remote WebDAV per-server runtime behavior remains unverified.

## 1446 — Close the WebDAV recovery runtime URI cache reference

- Static post-commit review found that the direct-file WebDAV branch called the existing Book.cacheLocalUri extension without importing its package. Added the explicit extension import so the production source resolves the runtime URI cache write.
- No behavior change beyond resolving the missing symbol. Static reference review only; no Gradle compile/test, CI, APK build or server access. Per-server serverID authorization remains open.

## 1445 — Connect missing local-book recovery to configured WebDAV

- Added a bounded WebDAV recovery transport using the existing Legado WebDAV URL/account/password/directory/auto-restore preferences. It supports explicit WebDAV-origin file URLs and exact-name lookup under the configured default `books/` directory.
- PROPFIND listing is parsed as XML; the selected download URL is constrained to the same scheme/host/port as the configured WebDAV root. GET downloads stream directly into the configured local-book directory. Archive downloads feed the existing archive restore path; direct book downloads invalidate the matching reader cache and update only the runtime URI cache.
- Added AppConfig accessors for already-existing preference keys and URL-option stripping for WebDAV-origin values. No new external dependency; OkHttp and Jsoup are already declared.
- Scope limitation: per-server `serverID` authorization lookup still requires the pinned Server entity/DAO and AnalyzeUrl/CustomUrl host, which are not present in this app source tree. This record does not claim that branch is closed. Static source review only; no Gradle compile/test, CI, APK build or server access.

## 1444 — Keep local archive recovery independent of the not-yet-migrated CustomUrl host

- Removed the premature dependency on the unported `CustomUrl` runtime from archive filename resolution. Local archive restoration now resolves the final path segment through Android Uri parsing, with a plain-path fallback.
- Explicit WebDAV-origin archive URL option/attribute normalization remains deferred until the pinned WebDAV/CustomUrl host is migrated; this avoids a false claim that WebDAV recovery is already complete.
- Static reference check only. No Gradle compile/test, CI, APK build or server access.

## 1443 — Restore missing local books from their original archive

- Added the pinned archive-name/URI resolution contract and local-book stream recovery: only recognized missing-file failures trigger recovery; permission/security errors and cancellation are propagated without being mistaken for deleted files.
- Restores the matching archived entry through the existing ArchiveUtils/libarchive path, writes it to the configured SAF or filesystem book directory with canonical-path confinement, clears the affected reader caches, and updates only the runtime URI cache (persistent book identity remains unchanged).
- Added JVM regression source for missing-file classification, including permission-denied, cancellation, SAF missing-file and existing-file cases. Test source has not been executed.
- Static source review only; no Gradle compile/test, CI, APK build or server access. WebDAV remote-file recovery and image/resource fetch/atomic commit plus invalid-cache cleanup remain open.

## 1442 — Migrate the pinned MOBI/KF6/KF8 reader and parser dependency closure

- Migrated the pinned `MobiFile` reader and the complete in-app MOBI parser source tree: PDB/MOBI headers, KF6/KF8 sections, NCX/TOC/index metadata, resource extraction and PalmDOC/HUFF/CDIC decompression.
- Connected MOBI chapter list/content/image/metadata and per-book parser-cache invalidation through the production `LocalBook` entry point. The parser uses existing `BookHelp.getBookPFD()`, BitmapUtils, FileUtils, HtmlFormatter and Jsoup APIs.
- Dependency review: parser sources use Android SparseArray, AndroidX Core Pools, Java NIO/IO and the already-declared Jsoup dependency; no additional external dependency was added.
- Static source/import/API review only. No Gradle compile, JVM/Android tests, CI, APK build or server access. Archive restore/WebDAV recovery, image/resource fetch/atomic commit and invalid-cache cleanup remain open.

## 1441 — Migrate the pinned PDF local-book reader and display metrics

- Migrated the pinned `PdfFile` implementation, including PdfRenderer descriptor ownership, bounded page batching (10 pages/chapter), page-image streaming, cover generation, metadata fallback and closeable per-book cache.
- Migrated the exact pinned `SystemUtils` display/power service helper used by PDF rendering; its Splitties system-service dependency is already declared. Existing BitmapUtils.toInputStream, FileUtils file creation and Uri.isContentScheme host methods satisfy the PDF reader calls.
- Wired PDF chapter-list/content/image/metadata dispatch and parser-cache invalidation through the production LocalBook entry point. No duplicate dependencies were introduced.
- Static API/source comparison only. No Gradle compile, JVM/Android tests, CI, APK build or server access. MOBI parser/runtime, archive restore/WebDAV recovery, image/resource fetch/atomic commit and invalid-cache cleanup remain open.

## 1440 — Migrate the pinned UMD local-book reader and dispatch

- Migrated the exact pinned `UmdFile` reader implementation from `330e606c4d57e08adc056ff8ab7a4132c784da9`, including UmdReader parsing, metadata/cover extraction, chapter list/content, image contract and per-book parser cache invalidation.
- Extended the production `LocalBook` entry point to dispatch EPUB/UMD chapter lists, content, images and metadata, while retaining the existing local-TXT content reader and cover-path convention.
- UMD parser sources were already present in the app source set; no duplicate UMD dependency was added. The UMD reader uses the existing URI resolver and file input stream.
- Static API/source comparison only. No Gradle compile, JVM/Android tests, CI, APK build or server access. PDF/MOBI readers, archive restore/WebDAV recovery, image/resource fetch/atomic commit and invalid-cache cleanup remain open.

## 1439 — Align BookHelp local-TXT predicate with Book URI extensions

- Corrected BookHelp.hasContent() to use the Book.isLocalTxt extension introduced by 1437; removed the stale BookType import. This prevents a compile-time unresolved reference after the local-file predicate moved into BookLocalUriExtensions.
- The EPUB/EPUBL runtime implementation remains at 1438; Android instrumentation and builds remain unexecuted. No CI/APK/server action.

## 1438 — Restore local EPUB parser and BookHelp file-descriptor services

- Migrated the pinned EpubFile/EpubToc/CloseableCache/BaseLocalBookParse runtime and wired the pinned epublib ZIP/OPF/NCX parser source into the app source set.
- Added BookHelp.getBookPFD() for file and SAF Content URIs, getEpubFile() with the pinned externalFiles/epub materialization path, and EPUB-aware chapter cache read/repair/materialization. LocalBook now provides local TXT/EPUB content dispatch, URI-backed input streams and the pinned cover-path convention.
- Added Android instrumentation source constructing a minimal EPUB package and exercising OPF/NCX chapter extraction, chapter content, BookHelp cache and ZipFile access. Tests remain unexecuted; no Gradle/build/CI/APK/server action.
- Explicit remaining LocalBook gap: pinned archive restoration and WebDAV remote-file recovery are not migrated. UMD/PDF/MOBI reader dispatch, image/resource fetch/atomic commit and invalid-cache cleanup remain open.

## 1437 — Restore pinned local Book URI resolution and file-type dispatch

- Added AppConfig.defaultBookTreeUri/importBookPath preference hosts and Book local-file extensions for TXT/UMD/PDF/MOBI/archive identity.
- Added Book.getLocalUri() with direct URI/path validation, SAF default-book-tree lookup, import-directory fallback, bounded FileDoc search and runtime-only URI caching; cache invalidation leaves the persistent Book URL unchanged.
- Routed LocalTextBookReader through Book.getLocalUri(), so relocated local TXT files and SAF Content URIs use the same production resolver.
- Added Android instrumentation regression source for direct URI caching, stale-path recovery from both configured roots, local file-type dispatch and BookHelp/LocalTextBookReader integration. Tests remain unexecuted; no build/CI/APK/server action.

## 1436 — Harden local TXT descriptor ownership and fixture identity

- Use ParcelFileDescriptor.AutoCloseInputStream for Content URI reads so the descriptor has one explicit owner and is closed exactly once after the byte-range read.
- Corrected the local TXT instrumentation fixture to include the pinned filename identity (originName ending in .txt), ensuring the BookHelp local-TXT dispatch branch is actually exercised.
- Android instrumentation source updated but not executed; no Gradle/build/CI/APK/server action. EPUB parser dependencies remain the next item.

## 1435 — Wire local TXT reads and close cache-token invalidation

- Connected the previously added LocalTextBookReader to both BookHelp.getContent entry points as a cache-miss fallback; local TXT hasContent/getChapterFiles now distinguish local TXT files from remote chapter-cache files using the pinned local/type/extension contract.
- Corrected ContentSaveFence.writeIfCurrent() to materialize state on the first successful write. Added invalidateAll() and invoke it before global cache deletion, so outstanding tokens cannot publish after clearCache().
- Added/updated Android instrumentation regressions for local TXT file byte ranges and first-write/global-invalidation behavior. Tests remain unexecuted; no Gradle/build/CI/APK/server action.
- Remaining in this BookHelp sequence: EPUB/UMD/PDF/MOBI readers and file descriptor/archive dependencies, image/resource fetch and atomic commit, then invalid-cache cleanup.

## 1434 — Correct local TXT type checks and instrumentation context

- Parenthesized the local TXT bit-mask check so Kotlin evaluates the BookType mask before comparing it with zero.
- Corrected the local TXT instrumentation fixture to use the app application context instead of an undefined test variable.
- No other production behavior changed. Tests remain unexecuted; no build/CI/APK/server action.
## 1433 — Restore local TXT chapter byte-range reading

- Added LocalTextBookReader for the pinned local-TXT chapter contract: resolve file/content URIs, seek to BookChapter.start, read exactly the stored byte range, decode with the Book charset and normalize leading padding.
- BookHelp.getContent() now falls back to this local TXT reader when no cached chapter file exists; hasContent/getChapterFiles distinguish local TXT books from remote cached chapters.
- Added Android instrumentation source covering a real temporary TXT file, byte offsets, UTF-8 decoding, local cache semantics and chapter content retrieval. Tests remain unexecuted; no build/CI/APK/server action.
- EPUB/UMD/PDF/MOBI readers, image/resource services and invalid-cache cleanup remain open.

## 1432 — Ensure first content writes materialize save-fence state

- Fixed ContentSaveFence.writeIfCurrent(): the first successful write now creates a state record with the expected version and published filename instead of leaving the map entry absent. This is required so later cache-folder migration and book invalidation can see and invalidate tokens created before the first write.
- Added invalidateAll() and wired global cache clear to invalidate outstanding tokens before deleting files.
- Added Android instrumentation regression source for first-write token state followed by cache-folder migration invalidation. Tests remain unexecuted; no build/CI/APK/server action.

## 1431 — Restore BookHelp content cache, save fencing and same-title controls

- Added BookHelp's per-book chapter content-cache owner in the pinned externalFiles/book_cache/<book-folder> location: read/has/save/delete, AtomicFile writes, cache-folder migration, chapter file listing, same-title markers and per-chapter save tokens.
- Added ContentSaveFence versioning keyed by (bookUrl, chapterIndex). Save writes publish only when the token is current; delete/cache-folder migration invalidates outstanding tokens so late chapter responses cannot repopulate stale content.
- Unified ContentProcessor's .nr markers with BookHelp's book_cache folder through a compatibility facade; there is one marker/cache directory and no separate filesDir cache.
- Moved Android-dependent ContentProcessor tests out of local JVM tests into Android instrumentation. Added instrumentation source for literal content replacement, marker state, late-write rejection and cache-folder migration. Tests remain unexecuted; no build/CI/APK/server action.
- Local TXT/EPUB readers, image/resource fetch/commit and broader invalid-cache cleanup remain open.

## 1430 — Align same-title markers with the pinned BookHelp cache directory

- Corrected the 1429 marker owner to use the pinned appCtx.externalFiles/book_cache/<book-folder> location. The previous filesDir/legado_book_content directory was not visible to upstream BookHelp.getChapterFiles() and therefore did not preserve the upstream same-title toggle contract.
- getChapterFiles() now mirrors pinned behavior for local TXT books (empty set) and lists the shared per-book chapter-cache directory for other books.
- Removed the broad per-book recursive clear helper: deleting the marker owner must never erase parsed/offline chapter content. Added a regression source that places a sentinel chapter-cache file beside the marker and asserts it survives marker removal.
- Static source review against pinned BookHelp.kt lines 614–625 and 768–804. JVM test source added but not executed; no Gradle/build/CI/APK/server action.

## 1429 — Restore ContentProcessor and durable same-title rule state

- Migrated the pinned ContentProcessor lifecycle: weak per-book processor reuse, replace-rule cache refresh, same-title cache reload, optional heading removal, optional paragraph re-segmentation, Chinese conversion, special-HTML preservation, scoped content replacement, effective-rule reporting, timed-rule disable, title reinsertion and Android 8 NBSP handling.
- Regex/JS content rules reuse the existing deadline-bounded LegadoLiteralReplacement and the app's RhinoLegadoJsReplacementEvaluator; no second regex engine or JS host was introduced. Timed-out rules are disabled through the existing ReplaceRuleDao.
- Added BookContentProcessorFiles for durable per-book .nr marker state. It is deliberately separate from FileChapterContentCache, which stores parsed/offline chapter payloads; the two cache purposes no longer get conflated.
- Added JVM regression source for paragraph/title metrics, title-prefix matching, literal replacement/effective-rule reporting and persistent same-title markers. Tests remain unexecuted; no build/CI/APK/server action.

## 1428 — Migrate pinned paragraph re-segmentation and BookContent result model

- Migrated the complete pinned ContentHelp.reSegment paragraph reconstruction algorithm and its quote/dialogue-aware splitting helpers without simplifying the upstream behavior or replacing the random split heuristic.
- Migrated BookContent with same-title-removal status, rendered paragraph list, effective replacement rules, title length and display title; its string form retains newline joining.
- Added deterministic JVM regression source for repeated chapter-heading removal, paragraph text retention and BookContent rendering. Tests remain unexecuted.
- Updated the live checklist: BookHelp.getDurChapter/Book.migrateTo and atomic Book+TOC/TOC DAO are now closed; the next dependency is ContentProcessor's file-backed same-title cache and content-rule lifecycle. No build/CI/APK/server action.

## 1427 — Add synchronous atomic Book/TOC replacement and TOC DAO host

- Added blocking Room chapter insert/delete/search-index methods and a single-transaction replaceBookAndChaptersBlocking() owner. It validates target/previous Book and every affected Chapter typed/raw snapshot before FK cascades, retains old Book local read settings and unknown Book JSON, merges unknown chapter JSON by exact identity then chapter URL, and commits the replacement Book plus complete TOC/raw rows together.
- Restored BookChapter TOC DAO query/search/count/insert/update/metadata/delete host methods on the existing LegadoCoreRoomStore. Vararg chapter updates run in one transaction; insert uses index/URL replacement semantics and routes through the validated atomic Book/TOC owner.
- Added BookDaoAdapter.replace(oldBook,newBook,chapters) to connect Book.migrateTo() output to the atomic store operation.
- Added Android instrumentation source for old/new Book replacement, complete TOC transfer and future Book/Chapter JSON preservation. Tests remain unexecuted; no build/CI/APK/server action.

## 1425 — Enforce typed/raw validation on scalar reads and vararg DAO mutations

- Changed per-device read-time lookup and latest metadata timestamp to validate the typed ReadRecord row(s) against raw JSON before returning scalar values.
- Restored pinned vararg update/delete transaction boundaries: all existing rows are validated before any mutation, preventing partial batches when one raw extension is corrupt. Missing update keys remain no-ops.
- Added Android instrumentation regression source for corrupt-row scalar reads and all-or-nothing vararg update/delete. Tests remain unexecuted; no build/CI/APK/server action.

## 1424 — Restore the ReadRecord DAO query and display-metadata contract

- Added pinned ReadRecordBook/ReadRecordShow models and the DAO surface for device rows, grouped history summaries, total reading time, search, per-device duration, latest metadata, display-name lookup, metadata timestamps, rename, legacy-author removal and clear/delete operations.
- Added Room observation of ReadRecord rows; flow emissions validate typed/raw parity before exposing runtime models. Grouped summaries aggregate duration across devices and select the newest snapshot using the pinned tie-break order.
- Bulk insert now groups rows by physical title/author identity, resolves the newest display metadata across devices, merges unknown JSON fields, and propagates metadata to existing device rows without losing raw extensions. Destructive bulk operations validate every affected row before deleting.
- Corrected the ReadRecord cover downloader to retain non-null FutureTarget handles locally before awaiting them, avoiding nullable mutable-target smart-cast issues.
- Added Android instrumentation source for multi-device aggregation and display metadata rename. Tests remain unexecuted; no build/CI/APK/server action.

## 1423 — Restore ReadRecord elapsed-time persistence and durable cover ownership

- Restored pinned ReadRecord.saveWithCover(): chapter-title refresh, blank-author resolution for elapsed sessions, additive non-negative elapsed-time accumulation against the stored total, preservation of a newer stored snapshot, metadata merge, and post-transaction cover request.
- Added the appDb transaction host and a typed/raw-validated conditional cover-URL update in the existing LegadoCoreRoomStore. The downloaded cover is attached only if the stored row still references the URL that was fetched; raw unknown fields are merged and parity remains checked.
- Added ReadRecordCoverCache using the existing source-aware SourceCoverModel/ReadingEngine fetch path, Wi-Fi-only setting, Glide decode validation, bounded request timeout, atomic file installation under externalFiles/readRecordCovers, local-file retention, and reference-based pruning. It does not introduce another network stack or cache database.
- Updated Book.saveReadRecordSnapshot() to refresh the rendered title and retain local cover files inside the snapshot transaction, then queue a remote cover copy after commit.
- Added Android instrumentation source for elapsed-time accumulation/unknown-field preservation and local cover retention across Book deletion. Tests remain unexecuted; no build/CI/APK/server action.

## 1422 — Enforce ReadRecord typed/raw validation on every write and delete

- Hardened ReadRecord insert/update/delete so an existing row must pass typed-column/raw-JSON parity validation before it can be overwritten or removed. Snapshot updates and unknown-author resolution already used the same guard.
- Added Android instrumentation source that seeds a future unknown JSON field, updates a typed ReadRecord field, and verifies the unknown field survives the write.
- Clarified remaining behavior gaps: Book.delete() now preserves the ReadRecord snapshot before database cascade, but active ReadBook detachment is still pending the real ReadBook owner; ReadRecord.saveWithCover/read-time aggregation/persistent cover cache and full DAO metadata/query methods remain open.
- Tests remain unexecuted; no CI/build/APK/server action.

## 1421 — Connect ReadRecord DAO and snapshot-before-delete behavior

- Registered LegadoReadRecordEntity in the existing LegadoCoreDatabase and corrected the 3→4 migration SQL to use the exact unescaped table/index identifiers; the table remains in the same single Room database.
- Added the process-singleton appDb.readRecordDao adapter, BookChapterDao.getChapter(bookUrl,index), and Book.saveReadRecordSnapshot(). Snapshot refresh uses the current chapter's rendered title, existing title replacement rules, chapter index/position and display cover, with one atomic typed/raw ReadRecord update.
- Restored Book.delete(): save the existing device/book/author ReadRecord snapshot first, then delete the Book and TOC through the validated cascade owner. No history row is fabricated when none exists.
- Added Android instrumentation source for snapshot-before-cascade and singleton adapter identity. Tests remain unexecuted. ReadRecord.saveWithCover/read-time aggregation/persistent cover cache, full ReadRecordDao metadata/query methods and Book.migrateTo() remain open. No CI/build/APK/server action.

## 1420 — Add the ReadRecord snapshot persistence owner

- Added the pinned ReadRecord runtime model, display-metadata helpers, combined-author codec and progress/cover snapshot fields. The runtime model retains its pinned Entity metadata but is not registered as a second Room owner.
- Added LegadoReadRecordEntity and its DAO to the existing LegadoCoreDatabase (version 4) with a 3→4 migration. The existing database is still the only Room owner; its readRecord row stores rawJson alongside typed fields so unknown backup fields survive edits.
- Added blocking read-record read/insert/update/delete/unknown-author operations with typed/raw round-trip checks and atomic snapshot-transform support. Added explicit runtime/entity mapping.
- This is the persistence foundation only; appDb.readRecordDao, Book.saveReadRecordSnapshot(), Book.delete(), and their integration regression are the next task. ReadRecord.saveWithCover/read-time aggregation and persistent cover-file cache remain open. No tests/build/CI/APK/server action.

## 1419 — Correct Kotlin interpolation in the synchronous Book store and host

- Removed unintended escape backslashes from Kotlin string templates in the new synchronous Book/Chapter store validation paths and BookChapter.getDisplayTitle() error messages; these messages now interpolate actual identities/rule names instead of printing literal template text.
- Fixed the nullable JS-book integration test's final assertion and synchronized the appDb facade comment and singleton assertion for the Book DAO adapter.
- Updated the CI summary latest-record pointer and current quick-start open-item summary to 1419. No behavior changes beyond correcting the string templates; tests remain unexecuted and no CI/build/APK/server action.

## 1418 — Add synchronous Book persistence and the pinned Book DAO host

- Added blocking Room DAO queries/inserts/updates for Book and raw Book snapshots, plus blocking chapter/raw reads required to validate cascade safety. Added synchronous store operations for Book lookup/list/save/delete and chapter snapshots; all use Room runInTransaction with blocking DAO methods, never runBlocking.
- The synchronous save path mirrors the lossless suspend path: validates typed/raw identity sets, retains local ReadConfig/custom cover state, merges unknown raw fields, checks child TOC raw rows before a name/author REPLACE cascade, and updates same-URL rows without deleting their chapters.
- Added the pinned appDb.bookDao host for has/get/insert/update/delete and Book.save(). Update preserves Room @Update no-op behavior for missing primary keys; delete validates all parent/child raw snapshots before allowing FK cascade.
- Added Android instrumentation source for insert/update and unknown-field preservation. Tests are not executed. Book.delete() still waits for the real ReadBook/read-history snapshot owner; Book.migrateTo() still waits for BookHelp/ContentProcessor and TOC migration dependencies. No CI/build/APK/server action.

## 1417 — Complete pinned JS replacement quoting and nullable-context test compile fixes

- Replaced the remaining Matcher.quoteReplacement call with the pinned quoteReplacementJs helper so JavaScript replacement output escapes backslashes only and keeps dollar capture expansion active.
- Updated the integration regression to safely read the now-nullable JS book context and clarified the BookChapter dependency comment. These are source-level corrections to the 1416 implementation.
- No tests executed; no CI/build/APK/server action.

## 1416 — Restore BookChapter display-title replacement on the existing bounded Rhino host

- Implemented pinned BookChapter.getDisplayTitle(): newline normalization, AppConfig-selected Chinese conversion, caller-ordered title rules, blank-result retention, per-rule timeout disable, cancellation return, logging and toast behavior.
- Reused the existing LegadoLiteralReplacement deadline-aware matcher and RhinoLegadoJsReplacementEvaluator instead of adding a second regex/JS engine. Added a nullable JS-book binding flag so the pinned optional ReplaceBook=null call still binds JavaScript book as null.
- Restored the pinned quoteReplacementJs rule (escape backslashes only, leaving dollar capture references active) and added focused regressions for null-book JS, backslash/dollar handling, and title replacement.
- Also corrected the prior malformed URL-option fixture with full-line replacement. Tests remain unexecuted; no Gradle/build/CI/APK/server action.

## 1415 — Fix the absolute-URL test literal and latest CI index

- Rewrote the embedded URL-option JSON fixture as valid Kotlin triple-quoted strings. The previous automated replacement did not match the stored doubled-quote literal, so this follow-up explicitly replaces the full source lines and verifies the old malformed form is absent.
- Synchronized the CI summary's latest-record pointer to 1415. No production code changed; JVM regression source remains unexecuted and no CI/build/APK/server action was started.

## 1414 — Correct the SearchBook and absolute-URL regression source

- Corrected the BookChapter option-suffix fixture to use valid Kotlin raw strings, preserving the embedded JSON literally. Extended the SearchBook conversion regression to exercise SearchBook.toBook() and Book.toSearchBook(), including the transient infoHtml/tocHtml transfer.
- Clarified BookChapter's remaining dependency boundary: absolute URL resolution is now wired through the shared pinned option-pattern leaf; timed replacement/display remains open.
- This is a regression-source correction and checklist reconciliation only. JVM/Android tests remain unexecuted; no Gradle/build/CI/APK/server action.

## 1413 — Add SearchBook runtime mapping and BookChapter absolute-URL behavior

- Migrated the pinned SearchBook runtime model with all 18 persisted fields, Parcelable/BaseBook variable behavior, origin aggregation, equality/order semantics, intro/title helpers and SearchBook.toBook(). Added Book.toSearchBook() using the pinned field selection and HTML cache transfer.
- Added explicit SearchBook ↔ LegadoSearchBook projection mapping. The existing SearchBook projection/raw JSON tables remain the sole persistence owner; the runtime SearchBook class is not registered as a Room entity.
- Restored BookChapter.getAbsoluteURL() with the exact pinned option delimiter pattern (whitespace/comma followed by an object) and NetworkUtils relative URL resolution. The pattern is exposed from one shared leaf so the later full AnalyzeUrl implementation can delegate to the same Pattern instead of duplicating parsing.
- Added JVM mapper round-trip and absolute URL regression source. Tests have not been executed. BookChapter.getDisplayTitle() and its timed JS/regex replacement dependency remain open, as do Book save/delete/migrate/read-history, typed BookDao, BookHelp/ContentProcessor and reader/source services. No CI/build/APK/server action.

## 1411 — Migrate pinned Book/BookChapter runtime data models and the chapter update seam

- Added pinned-package io.legado.app.data.entities.Book and BookChapter runtime data classes with their persisted constructor fields/defaults, Parcelable contracts, identity equality, variable maps, and Book read-configuration/audio-skip semantics. Retained upstream Entity metadata without registering either class in Room; the existing projection entities remain the only table owners.
- Added explicit Book ↔ LegadoBook and BookChapter ↔ LegadoBookChapter field-by-field mappers, including every nested ReadConfig/paragraph-anchor field. Raw JSON remains separately owned by the existing companion rows and is passed into the mapper/store boundary rather than added as a competing entity field.
- Connected the pinned BookChapter.update() path through appDb.bookChapterDao to LegadoCoreModelStore.updateChapterBlocking(). The existing transaction validates typed/raw identity, merges unknown JSON fields, and writes the projection plus raw extension atomically.
- Added JVM mapper round-trip regression source and Android instrumentation source for the real BookChapter.update() → appDb → existing Room/raw-JSON store path. Neither test has been executed.
- This is an initial real runtime-model slice, not full Book/BookChapter API closure. Still open: Book save/delete/migrate/read-history methods and typed BookDao; BookChapter display-title/replacement and absolute-URL methods; SearchBook runtime type; BookHelp/ContentProcessor and remaining reader/source services. No Gradle/build/CI/APK/server action.

## 1410 — Connect the existing lossless Book/Chapter store to appDb

- Extended the fixed-package process singleton `io.legado.app.data.appDb` composition root to own the existing `LegadoCoreDatabase` and a single `LegadoCoreModelStore` instance.
- This is production wiring to the already-existing Room projection/raw-JSON store; it does not add a database, entity, table, DAO owner, duplicate model or placeholder API. `LegadoBookEntity`/`LegadoBookChapterEntity` and their raw-extension rows remain the only persisted owners.
- Extended `LegadoAppDatabaseFacadeTest` to assert the facade, database and model-store identities remain process singletons. Test source added but not executed.
- This exposes the lossless persistence service to the pinned-package host composition root; it does not yet provide pinned `Book`/`BookChapter` runtime types, their explicit domain↔projection mapper, or the upstream synchronous typed DAO methods. Those remain open alongside their service dependency closure. No Gradle/build/CI/APK/server action.

## 1409 — Reconcile the real ReadBook owner dependency order

- Compared the complete pinned `ReadBook.kt` at `330e606c4d57e08adc056ff8ab7a4132c784da9` with current `main`. It is a 90,913-byte / 2,293-line coroutine-backed singleton, not a data-only state holder: it owns active book/chapter state, content loading and cancellation, progress persistence, pre-download jobs, highlights, PDF jumps and the reader callback lifecycle.
- The current app has no production `ReadBook.kt`; its `appDb` facade currently exposes only `replaceRuleDao`. The pinned owner directly requires typed `Book`, `BookChapter`, `BookSource`, `BookProgress`, `ReadRecord`, highlight/replacement models, `BookHelp`, `ContentProcessor`, local/web book readers, read-aloud/cache services, `TextChapter`/`TextPage`/chapter providers and the typed chapter DAO. A direct copy now would not compile and would require fake owners, so no placeholder was added.
- Corrected the execution dependency order: first migrate the real `Book`/`BookChapter` runtime types and their exact leaf contracts; next bridge them losslessly to the existing single `LegadoBookEntity`/`LegadoBookChapterEntity` Room owner and raw-JSON store, then expose typed DAO methods from the existing `appDb` facade; next close the Book/Chapter support models and `BookHelp`/`ContentProcessor` services; only then migrate the full pinned `ReadBook` lifecycle owner. Keep CanvasRecorder rendering as a separate reader dependency, not a direct ReadBook import.
- This is a dependency-audit/order correction only: no production source or regression test changed; no test/build/CI/APK/server action. The next implementation task remains OPEN.

## 1408 — Restore pinned optimizeRender capability semantics

- Added AppConfig.optimizeRender using the exact pinned capability predicate (API 24+) and the existing default preference key, defaulting to false. This inlines the factory's `isSupport` predicate without introducing an incomplete CanvasRecorder implementation.
- Extended Android instrumentation regression source to verify disabled-by-default and API-gated enabled behavior. Test source remains unexecuted.
- This closes the AppConfig property contract only. Actual CanvasRecorder implementations remain required by reader rendering call sites; the real ReadBook state owner and its remaining dependencies are still open. No Gradle/build/CI/APK/server action.

## 1407 — Add the pinned ReadBook preference leaves

- Added the six remaining direct AppConfig preference properties used by pinned ReadBook: manualReplaceRule, readBarStyleFollowPage, syncBookProgress, enableReadRecord, readAloudFollowManualPage, and paragraphReadMode, with exact upstream keys/defaults and mutability.
- Extended Android instrumentation regression source to cover their defaults and persisted preference behavior. Test source remains unexecuted.
- ReadBook still has an unresolved optimizeRender dependency on CanvasRecorderFactory, which is not present in the current app; this record does not substitute a hardcoded capability. The full ReadBook state owner and its remaining model/service dependencies remain open. No Gradle/build/CI/APK/server action.

## 1406 — Close BookHelp/ContentProcessor AppConfig preference leaves

- Added pinned AppConfig settings used by BookHelp/ContentProcessor: imageRetainNum (default 0), preDownloadNum (default 2), tocCountWords (default true), chineseConverterType (default 0), and adaptSpecialStyle (default true). They use the existing default SharedPreferences and exact PreferKey identifiers; setter behavior matches upstream without added clamping.
- Extended the Android instrumentation regression source to cover defaults, persistence, and boolean/int round trips. Test source remains unexecuted.
- This closes these five preference leaves only. The real ReadBook state owner, remaining BookHelp/ContentProcessor dependencies, Book/BookChapter runtime classes and lossless store/DAO bridge remain open. No Gradle/build/CI/APK/server action.

## 1405 — Restore the pinned Book model's AppConfig preference leaves

- Added the exact replaceEnableDefault, audioSkipOpenCredits, and audioSkipCloseCredits AppConfig properties used by pinned Book; all read/write through the app's existing default SharedPreferences and pinned PreferKey names. Audio skip setters retain the upstream non-negative clamp.
- Kept the Badcat-specific badcat_app_config and appearance stores unchanged; no preference migration or replacement of existing owners.
- Added Android instrumentation regression source for upstream defaults, key-backed round trips, and negative-value clamping. Test source is not executed.
- This closes only the three AppConfig leaves directly used by Book; broader BookHelp/ContentProcessor settings, the real ReadBook state owner, Book/BookChapter runtime classes and their store/DAO bridge remain open. No Gradle/build/CI/APK/server action.

## 1401 — Wire the production appDb replacement-rule DAO facade

- Added the pinned-package `io.legado.app.data.appDb` process singleton facade and wired its `replaceRuleDao` to the existing `FileBackedReplaceRuleDao` / AtomicFile catalog owner.
- This provides the exact `findEnabledByTitleScope`, `findEnabledByContentScope`, and `enable` calls used by pinned `ContentProcessor` and `BookChapter`; it does not add a duplicate Room `replace_rules` table.
- Added Android instrumentation regression source for singleton identity and missing-ID update no-op behavior. Not executed.
- The facade intentionally exposes no fake Book/BookChapter DAO yet. Those will be added only with the real pinned types and existing lossless Room projection/store bridge. No Gradle/CI/APK/server action.

## 1400 — Migrate the FileDoc and archive file-access host

- Ported pinned FileDocExtensions, DocumentUtils, RealPathUtil and ArchiveUtils, plus the core Uri stream/byte/PFD/request-body operations required by FileDoc and archives.
- Added the Context.checkSelfUriPermission host helper and Android instrumentation source for local FileDoc read/write/list plus ZIP listing/extraction through the archive facade.
- UI picker/permission-driven Uri.readUri(Activity/Fragment) overloads remain explicitly outside this core file-access slice; they are not represented as migrated. Tests not executed; no Gradle/CI/APK/server action.
- This closes the SAF/local-file/archive facade dependency, not BookHelp/local-book integration or the Book/BookChapter/AnalyzeUrl/BaseSource/JsExtensions service cycle.

## 1399 — Close the pinned Splitties host dependencies

- Added the exact upstream Splitties 3.0.0 app-context and system-services artifacts to the Android app. Existing source imports already use appCtx; the FileDoc/SAF path additionally needs downloadManager.
- Added Android instrumentation regression source for application-context identity and DownloadManager service resolution. Not executed.
- This closes the missing library dependency, not the FileDoc/UriExtensions runtime itself. FileDoc, RealPathUtil, DocumentUtils and ArchiveUtils facade migration remain open. No Gradle/CI/APK/server action.

## 1398 — Port the pinned native archive reader utility

- Ported pinned LibArchiveUtils using the existing libarchive 1.1.6 app dependency and the already-migrated ArchivePathUtils path-containment guard.
- Added Android instrumentation regression source for ZIP entry reads/listing, safe extraction and rejection of parent-directory traversal. Not executed.
- This closes the native archive-reader leaf used by BookHelp/JsExtensions; ArchiveUtils still awaits the FileDoc storage abstraction, and Book/BookChapter/AnalyzeUrl/BaseSource/JsExtensions remain open. No Gradle/CI/APK/server action.

## 1397 — Add the pinned SVG rendering utility dependency

- Ported pinned SvgUtils, including bounded SVG text input and bitmap sizing limits, and added the exact upstream androidsvg-aar 1.4 runtime dependency.
- Added JVM regression sources for aspect-ratio scaling, target bounds, maximum bitmap dimensions/pixels and invalid dimensions. Not executed.
- This closes one independent BookHelp media utility dependency only; ImageUtils, local-book readers, BookHelp/ContentProcessor, Book/BookChapter and the AnalyzeUrl/BaseSource/JsExtensions cycle remain open. No Gradle/CI/APK/server action.

## 1396 — Restore the pinned JS request-header parser helper

- Added the exact pinned parseJsRequestHeaders contract in io.legado.app.help for null, Map and JSON-string inputs, including strict rejection of invalid JSON and null keys/values.
- Refactored the existing Rhino host bridge to share that helper while preserving its Scriptable-to-Map adaptation; no behavior was removed from the Rhino-specific input path.
- Added JVM regression sources for JSON/map coercion, empty input, invalid JSON, null entries and unsupported types. Not executed.
- This closes one internal helper dependency for AnalyzeUrl/JsExtensions, not the public JavaScript API or runtime cycle. Book/BookChapter, appDb wiring, AnalyzeUrl, BaseSource/BookSource and JsExtensions remain open. No Gradle/CI/APK/server action.

## 1395 — Add the file-backed replacement-rule DAO host adapter

- Added a synchronous DAO-shaped adapter over the existing AtomicFile-backed FileReplaceRuleCatalog and LegadoReplaceRuleSelector. It maps stored records to the existing ReplaceRule model, preserves title/content scope filtering and order, and mirrors Room UPDATE no-op behavior for missing IDs.
- Added Android instrumentation regression source for title/content selection, enabled-state persistence and missing-ID updates. Not executed.
- This is a reusable production adapter, not yet wired into the appDb facade; no second Room replace_rules table was added. Book/BookChapter runtime services and the complete AnalyzeUrl/BaseSource/JsExtensions cycle remain open. No Gradle/CI/APK/server action.

## 1394 — Migrate the pinned reader configuration runtime

- Ported pinned ReadBookConfig, ReadTipConfig and ReaderInfoTemplate, plus the exact upstream default read-config asset. Adapted the generated R package to app.badcat.client and isolated DefaultData.readConfigs behind ReadBookConfigDefaults so unrelated Room owners are not imported.
- Reused the now-present 1390–1393 ZIP, bitmap, preference, color, file-context and Coroutine dependencies; added only the reader-tip arrays/strings and background color resources required by the pinned config API.
- Added JVM regression sources for legacy underline import, shared-style normalization, bounds and config serialization, plus Android asset-loading coverage. Not executed.
- ReadBookConfig runtime/preset loading is migrated but unverified. Real Book/BookChapter service types and their AnalyzeUrl/BaseSource/JsExtensions dependency cycle remain open. No Gradle/CI/APK/server action.

## 1393 — Add pinned coroutine lifecycle runtime

- Ported pinned Coroutine, CoroutineContainer, CompositeCoroutine and ActivelyCancelException into app runtime. The implementation uses the existing kotlinx-coroutines-android dependency and existing printOnDebug helper; no substitute executor or marker type was added.
- Added JVM regression source for success/error callback delivery and composite cancellation/removal. Test source not executed.
- This closes the Coroutine.async lifecycle dependency used by ReadBookConfig/DefaultData; AppConfig, DefaultData/readConfig assets and the remaining reader runtime services remain open. No Gradle/CI/APK/server action.

## 1392 — Add preference, color and file-context utility dependencies

- Ported pinned PreferencesExtensions and ColorUtils. Extended the existing ContextExtensions/FileExtensions owners with the pinned preference accessors, color-resource helpers, externalFiles root, File.getFile/exists, directory creation/replacement and write-check behavior; existing local externalCache/startActivity and canonical containment helpers are preserved.
- Added Android instrumentation regression source for legacy string-boolean migration, nested file path operations and color/alpha semantics. Test source not executed.
- The full UI-heavy ContextExtensions and FileDoc/SAF surface remain separate; this batch only closes the concrete utility functions required by ReadBookConfig and later Book service work. No Gradle/CI/APK/server action.

## 1391 — Add pinned BitmapUtils and the RenderScript replacement toolkit

- Ported the pinned upstream BitmapUtils implementation and its exact renderscript-intrinsics-replacement-toolkit dependency. Added the pinned JitPack repository required to resolve the GitHub-hosted artifact.
- Added Android instrumentation regression source for PNG detection/image-size cache behavior and Toolkit resize/blur dimensions. Test source not executed.
- BitmapUtils and ZipUtils are now available as ReadBookConfig utility dependencies; ReadBookConfig's DefaultData/assets, preference extensions and remaining service dependencies are still open. No Gradle/CI/APK/server action.

## 1390 — Add pinned ZIP utilities and shared archive path validation

- Ported pinned ZipUtils, ArchivePathUtils and DebugLog into app runtime. DebugLog only adapts the generated BuildConfig package to this app's namespace; archive path canonicalization and ZIP extraction semantics remain pinned.
- Added the upstream ArchivePathUtils regression suite covering same-prefix sibling traversal, absolute paths, normalized child paths, symlink escape and safe ZIP extraction. Test source not executed.
- ZipUtils now closes one ReadBookConfig dependency branch; BitmapUtils, DefaultData/readConfig assets and the remaining reader configuration services remain open. No Gradle/CI/APK/server action.

## 1389 — Add pinned reader-configuration leaf dependencies

- Ported pinned PreferKey, PunctuationCompressMode and ResourceThemeGeneration into app runtime. These are concrete leaves of the upcoming ReadBookConfig/Book service closure, not substitute config objects.
- Added JVM regression source for punctuation mode key parsing/flags and Android instrumentation regression source for theme-generation invalidation/publication. Neither test was executed.
- ReadBookConfig, its default-data/assets dependencies and Book/BookChapter service integration remain open. No Gradle/CI/APK/server action.

## 1388 — Add the pinned Bookmark Parcelable model and reconcile Book/Chapter persistence coverage

- Ported the pinned upstream Bookmark entity/Parcelable model into app runtime. It is not registered in LegadoCoreDatabase, so it does not create a second Room owner or change the current database schema.
- Added Android instrumentation regression source for a full Parcelable round-trip of all Bookmark fields. Test source not executed.
- Re-audited the existing Book/BookChapter persistence path: LegadoRoomEntityMapper maps every projected field, while LegadoCoreModelStore atomically pairs typed Room rows with raw JSON, validates identity sets and exports losslessly. This is already covered; do not duplicate the projection or add another Book/Chapter Room owner.
- Remaining gap is the actual pinned app-runtime Book/BookChapter classes and their service/DAO bridge to the existing projection store. No Gradle/CI/APK/server action.

## 1387 — Fix FileUtils instrumentation assertion syntax

- Closed the missing assertion-call delimiter in the FileUtils Android instrumentation source after static read-back. No production source changed.
- Test source remains unexecuted. No Gradle/CI/APK/server action.

## 1386 — Tighten FileUtils regression assertion types

- Corrected the new Android instrumentation source to unwrap the nullable readBytes() result and use a Kotlin-safe filename projection; production upstream utility sources are unchanged.
- Test source remains unexecuted. No Gradle/CI/APK/server action.

## 1385 — Add pinned FileUtils and ConvertUtils runtime dependencies

- Ported the pinned upstream FileUtils and ConvertUtils implementations into app runtime. This supplies the real file, directory, byte/text IO, sorting, MIME, size-formatting and conversion helpers imported by RuleBigDataHelp and required by the Book/BookChapter service closure.
- Kept the utility API at the pinned app-cache boundary; it does not replace or duplicate SourceScriptLocalFileStore, which remains the JavaScript helper's app-external-cache virtual store.
- Added Android instrumentation regression source for nested create/write/read/delete, sorted listing, file-size formatting and primitive conversion behavior. Test source not executed.
- This is a prerequisite dependency tranche only; Book/BookChapter runtime services, AnalyzeUrl and their Room projection mapper remain open. No Gradle/CI/APK/server action.

## 1384 — Preserve existing Throwable helper and simplify the live quick-start

- Restored the pre-existing Throwable.stackTraceStr property while retaining the new debug-only printOnDebug helper; no existing utility API is removed.
- Rewrote the quick-start status block into a concise current-state/next-step guide, removing stale repeated 1363–1373 status lines and recording the current dependency closure and explicit validation boundary.
- Static review only. No tests or CI were run.

## 1383 — Add pinned upstream AndroidX runtime dependencies

- Added explicit versions from the pinned Legado version catalog for AppCompat, Core KTX, Collection, Fragment, Activity, Lifecycle Runtime, DocumentFile, Preference, WebKit, RecyclerView and Material. This avoids relying on accidental transitive dependencies for the migrated source/runtime helpers and upcoming JsExtensions/UI host closure.
- Gradle dependency resolution and compilation were not run; no CI was triggered.

## 1382 — Complete pinned StringExtensions utility dependencies

- Replaced the partial app StringExtensions file with the pinned upstream helper set, retaining the already-existing splitNotBlank implementation in legado-model-runtime to avoid duplicate JVM owners. This adds safeTrim, URI parsing, JSON/XML shape predicates, isTrue/isHex, Unicode-aware toStringArray, Chinese comparison, escapeRegex, file-name normalization and IP parsing.
- Expanded JVM contract source for JSON/XML, truthiness, hex validation, trim and regex escaping. Test source not executed.
- These utilities close source/AnalyzeUrl helper leaves; the Book/BookChapter/AnalyzeUrl service-bearing runtime types remain open.

## 1381 — Add the real ReplaceRule model dependency

- Ported the pinned ReplaceRule Parcelable/Room-metadata model into the app runtime without registering it as a Room entity, so it cannot become a second owner or alter the current database schema. Preserved ID equality, lazy regex, group mutation, validity checks and timeout fallback.
- Replaced only the unavailable Android string-resource lookup in checkValid() with the exact simplified-Chinese resource text; the rule validation/error contract remains explicit.
- Added JVM regression source for identity, grouping, timeout fallback and invalid-regex rejection. Test source not executed.
- This supplies the ReplaceRule type required by BookChapter/ContentProcessor, but those service-bearing runtime classes and their appDb/replace-rule storage closure remain open.

## 1380 — Add pinned JSON-shape and source-type leaf dependencies

- Added the pinned nullable String JSON/object/array/XML shape predicates used by BookSourceExtensions and AnalyzeUrl, with focused JVM contract source.
- Added the pinned SourceType.book/rss constants and @IntDef model to legado-model-runtime for BaseSourceExtensions source-type dispatch.
- Test source added but not executed. This closes utility/model leaves only; RssSource, BaseSource, BookSource, JsExtensions and source resolution remain open.

## 1379 — Add the pinned ACache dependency used by BookSourceExtensions

- Ported the pinned ACache implementation used by BookSourceExtensions to persist explore-rule results. Replaced the unavailable Splitties appCtx singleton with the existing AppConfig application-context owner and routed its sole DebugLog call through AppLog; cache layout, keying, expiration and value APIs remain upstream.
- Added an Android instrumentation regression for string cache round-trip and removal. Test source not executed.
- This closes the ACache helper dependency only. BookSourceExtensions still awaits real BookSource resolution, BaseSource/JsExtensions, and production JS execution wiring.

## 1378 — Correct NetworkUtils suppression and form-encoding regression expectations

- Kept the pinned deprecated-network API suppressions on isAvailable() itself after moving connectivity lookup behind AppConfig, and corrected the form-encoding test to match the pinned safe-character set (plus is not accepted as already encoded form data; %20 is).
- Test source only; not executed.

## 1377 — Add the pinned NetworkUtils URL and host-network dependency

- Ported the pinned NetworkUtils URL/domain/encoding/IP helpers. Replaced its Splitties global connectivity accessor with the existing AppConfig application-context owner; this preserves Android connectivity checks without introducing an uninstalled dependency.
- Added the pinned isAbsUrl/isDataUrl string predicates and debug-only Throwable.printOnDebug helper required by NetworkUtils. These are prerequisite services for Book, BookChapter and AnalyzeUrl runtime types.
- Added JVM contract source for relative URL resolution, js-wrapped source base URL extraction, URL classification and query/form encoding. Test source not executed.
- This does not close AnalyzeUrl transport, Book/BookChapter persistence or the remaining BaseSource/JsExtensions dependency chain.

## 1376 — Verify BookSourcePart pure model behavior and bind its Room view query

- Bound the BookSourcePart DatabaseView annotation to the shared SQL constant used by the app-owned Room migration and added focused JVM contract tests for source-URL identity, display naming, ordered group mutation, and 900-key chunking.
- This closes the pure BookSourcePart view-model surface only. getBookSource()/toBookSource() still require the real BookSource runtime class and a lossless raw-JSON mapper; no placeholder resolver was added.
- Test source added but not executed; Room KSP/schema and migrations remain unverified.

## 1375 — Add the real BookSourcePart Room view dependency

- Ported the pinned BookSourcePart view model and its exact projection fields/equality/group operations into the app runtime. Added the matching book_sources_part Room view, including login/explore/JS flags and the check-state join introduced in 1374.
- Added a typed DAO for the view and a Room 2→3 migration that creates the view without adding another owner for book_sources. The original source projection entity remains the sole table owner.
- Added the pinned 900-key chunking helper used by BookSourcePart list resolution. The getBookSource()/toBookSource() operations remain open until the real BookSource runtime type and lossless raw-JSON projection mapper exist; no DTO return type or null-success placeholder was introduced.
- Extended the Android instrumentation regression to verify view status/revision projection. Test source not executed; Room migration and view validation remain unverified.

## 1374 — Add the real source-check metadata persistence dependency

- Located the pinned upstream BookSourcePart dependency closure: BookSourceCheckState is a separate device-local Room table with a foreign key to book_sources; its view projection also joins this table. The prior 1372 inventory did not identify this concrete table dependency.
- Added the pure BookSourceCheckState runtime model, an app-owned LegadoBookSourceCheckStateEntity projection table (FK targets the existing LegadoBookSourceEntity, which remains the sole book_sources owner), typed model/entity mappers and store, DAO access, and an explicit Room 1→2 migration. No upstream BookSource entity was registered and no existing table owner/schema was replaced.
- Added the upstream InfoMap helper, a UI-independent shared 99-entry ExploreInfoMapStore owner, and ConcurrentException required by the source-aware limiter dependency chain.
- Added an Android instrumentation regression for metadata persistence and source-delete cascade. Test source not executed; migration/Room schema not runtime-validated. BookSourcePart, real BookSource/BaseSource, JsExtensions, and source-to-projection mapper remain open; this record closes only these prerequisite dependencies.

## 1373 — Migrate the pure ExploreKind model dependency

- Added the pinned upstream `ExploreKind` model to `:legado-model-runtime`; it depends only on the already-migrated `FlexChildStyle` and introduces no app dependency or Room owner.
- Preserved the upstream equality/hash contract (title/type/url/action/default only), type constants, optional chars/viewName/style fields, and default-style behavior.
- Added JVM regression source for identity and default-style behavior. Test not executed. The service-bearing `BookSourceExtensions` and its `BookSourcePart`/Room dependencies remain open.

## 1372 — Record the exact remaining BaseSource/BookSource extension dependency set

- Static import/extension audit of pinned `BaseSource.kt`, `BaseSourceExtensions.kt`, and `BookSourceExtensions.kt` against current main:
  - Already present: Rhino `ScriptBindings`/binding builder/`RhinoScriptEngine`; `AppConst`, `AppLog`, `AppPattern`, `RowUi`, `NoStackTraceException`, `CacheManager`, `AppConfig`, `SymmetricCryptoAndroid`, `CookieStore`, `SharedJsScope`, `LoginUiV2`, GSON/fromJson helpers, and `isMainThread`.
  - Still absent: the real `JsExtensions` interface; upstream `ConcurrentRateLimiter` class contract (the current `LegadoConcurrentRateLimiter` is only the request-gateway adapter); `BaseSourceExtensions` (`getShareScope`, shared-global key/clear helpers, source-type helper); `BookSourceExtensions` (explore-kind cache and source-type helpers); and production `JsSourceEngine`.
  - The full BookSource extension closure additionally references `BookSourcePart`, `ExploreKind`, and upstream explore-info cache ownership. Do not replace these with DTO/helper placeholders.
- This is a dependency inventory, not a completion claim. It narrows the next migration after JsExtensions and real BaseSource/BookSource types. No tests, CI, APK build or server access.

## 1371 — Put session cookies in the shared upstream CacheManager memory LRU

- The cookie jar previously kept session cookies in a separate process-global `ConcurrentHashMap`. Pinned upstream `CookieManager` stores `<domain>_session_cookie` through `CacheManager.putMemory`, sharing the same 50 MiB access-ordered LRU and eviction lifecycle as other memory cache values.
- Replaced the separate map with the existing `LegadoCacheMemoryStore` owner used by `RhinoSourceCacheExtensions`. Session-cookie merge, lookup, per-key removal, whole-domain removal, and legacy migration now use the exact upstream cache key and shared memory owner. The pinned empty-map removal no-op is preserved.
- Added an Android instrumentation regression asserting the session-cookie value is visible through the shared CacheManager memory store. Test source not executed; no CI, APK build or server access.

## 1370 — Confirm complete constructor-field coverage in the existing upstream projections

- Compared the pinned upstream constructors against the current lossless projections: `BookSource` 33/33 properties, `Book` 34/34, and `BookChapter` 17/17. No constructor property names are missing or extra in `LegadoUpstreamBookSource`, `LegadoBook`, or `LegadoBookChapter`.
- This closes only static constructor-field coverage. It does not turn the projections into real upstream runtime types and does not close appDb/BookHelp/ContentProcessor/ReadBook/AnalyzeUrl services, lifecycle behavior, typed BatchContentContext, or Room ownership.
- Static audit only; no tests, CI, APK build or server access.

## 1369 — Exclude the unused AudioPlay import from BookSource dependencies

- Pinned `BookSource.kt` contains one `AudioPlay` import and no reference to `AudioPlay` anywhere else in the file. It is an unused upstream import, not a BookSource model/runtime dependency.
- Correct the 1366 dependency map: the real BookSource closure is BaseSource/JsExtensions, six rule models, BookSourceType/AppPattern, shared GSON converters, group helpers, and source identity/default behavior. Do not migrate the large AudioPlay service as a prerequisite for BookSource; track it separately only if an actual production call path requires it.
- Static source audit only. No tests, CI, APK build or server access.

## 1368 — Share one CookieStore owner across every production runtime

- Follow-up to 1367: a factory-local singleton was insufficient because the source-catalog and Login UI v2 Activities construct independent production Rhino runtimes. Each could still instantiate a new jar and replace the process-global `CookieStore` backend.
- Added `SharedPreferencesSourceCookieJarOwner`, a process-wide lazy owner keyed only by the application context. The reading-engine factory, source-catalog login-check runtime, and Login UI v2 runtime now all reuse that exact backend for OkHttp and JavaScript cookie read/write/remove callbacks.
- Added an Android instrumentation regression asserting repeated lookups through an Activity context and its application context return the identical owner instance.
- Test not executed. No CI, APK build or server access.

## 1367 — Keep the process-global CookieStore backend stable

- The production factory previously constructed a new `SharedPreferencesSourceCookieJar` in the OkHttp cookie-jar provider and again in each JavaScript cookie read/write/remove callback. Every constructor replaces the process-global `CookieStore` backend via `CookieStore.install(this)`, so backend identity and WebView-cookie callback ownership depended on whichever request callback ran most recently.
- `BadcatReadingEngineFactory` now lazily owns one application-context jar for its lifetime and shares that exact instance with OkHttp and all source-cookie callbacks. Persistent and session cookie operations therefore use one stable app-owned backend rather than repeatedly swapping facade owners.
- Scope is the factory's CookieStore backend lifecycle only. It does not claim the complete upstream WebView CookieManager/BackstageWebView lifecycle or real BaseSource migration is closed.
- Regression/test execution not performed. No CI, APK build or server access was intentionally initiated.

## 1366 — Close the real upstream runtime dependency graph before type migration

- Fixed upstream remains `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. This record is a concrete dependency closure, not a completion claim; no placeholder types or parallel runtime path are accepted.
- **`JsExtensions` → HTTP/AnalyzeUrl:** real `AnalyzeUrl` construction and execution, request/header overrides, timeout and cancellation propagation, typed `StrResponse`, stream consumers, source-origin image requests, and the existing single HTTP gateway.
- **`JsExtensions` → persistence/state:** one app-owned `CookieStore` + WebView `CookieManager` lifecycle; complete `CacheManager`/ACache backing and invalidation; process-wide `SharedJsScope`; source-variable and chapter big-data storage through the existing owners. The current facades do not by themselves close these backing/lifecycle dependencies.
- **`JsExtensions` → Android host:** actual AppConfig/theme/reader refresh subscribers; WebView/BackstageWebView, browser and verification/captcha lifecycle; media/video; archive/file/font; UI/activity/dialog; logging/debug/event sinks; crypto/encoding/URL helpers. Every production runtime constructor must receive the real capability provider; unsupported capabilities remain explicitly fail-closed until implemented.
- **`BaseSource` → source lifecycle:** full `JsExtensions` interface; real source identity/tag; login URL/UI parsing and login action evaluation; encrypted login-info/default-map persistence; header evaluation and login-header merge; source variables; shared-scope creation/refresh/cleanup; navigation CoroutineContext and cancellation.
- **Real `BookSource` → model closure:** six source rule models, `AudioPlay`, Gson converters/group helpers, source defaults and identity. Preserve upstream Room/Parcelable annotations only as model metadata; do not register duplicate Room entities.
- **Real `Book` / `BookChapter` → service closure:** appDb access, BookHelp/ContentProcessor, ReadBook/read configuration, NetworkUtils, AnalyzeUrl/RuleDataInterface, RuleBigDataHelp, ChineseUtils/MD5, Android context/toast, chapter identity and save-token lifecycle. Implement app host adapters and explicit lossless projection/raw-JSON mappers; keep existing projection entities as the sole Room owners.
- **Typed batch boundary:** `BatchContentContext` requires the real `BookSource`, `Book`, `BookChapter`, `ContentSaveToken`, BookHelp, online-text detection, NetworkUtils, AnalyzeRule context and coroutine cancellation. Introduce the actual class/type dependency so `getBatchContext(): BatchContentContext?` is honest; defer batch download/save-token behavior to Phase 5.
- **Pure-JS `JsSourceEngine`:** real BookSource object, engine-as-`java`, source/sourceApi identity, ScriptBindings/RhinoScriptEngine, shared jsLib lifecycle, function lookup/invocation and upstream result normalization. Do not collapse these objects into the helper bridge.
- **Required implementation order:** (1) finish and compile the full pinned `JsExtensions` service closure in app runtime; (2) migrate real `BaseSource` and wire exact source identity in ordinary and pure-JS scopes; (3) migrate real `BookSource` with rule/default/converter closure and lossless mapper; (4) close Book/BookChapter services and typed mappers; (5) add the real BatchContentContext type boundary and typed bridge while leaving Phase-5 behavior deferred; (6) connect pure-JS engine and all production host factories; (7) focused regression tests for each public path.
- **Guardrails:** no `:app` dependency from `:legado-model-runtime`; no duplicate Room table owners/schema change; no `Any?` in pinned typed contracts; no marker/stub implementations; no DTO masquerading as upstream runtime objects; no CI/APK/server access. All regression sources remain unverified until explicitly run.
- Main currently has no real upstream `JsExtensions`, `BaseSource`, `BookSource`, `Book`, `BookChapter`, `BatchContentContext`, or production `JsSourceEngine` migration. The existing Rhino bridge still implements `JsEncodeUtils`, and `source/sourceApi` identity remains collapsed into the helper bridge. These are open implementation gaps, not audit-only closure.

## 1365 — Complete source-identity shared-global cleanup alignment

- Corrected the remaining `sourceKeyHash` used by `clearSourceState()` to hash `source.id`, matching the `BookSource.getKey()` identity used by shared-global creation. Record 1364 had corrected the handle but left cleanup keyed by `baseUrl`.
- Moved the two-source/same-baseUrl isolation regression into the actual `RhinoSourceScriptRuntimeTest` class; it had initially been appended to the file-cache fixture class.
- Regression source corrected; no Gradle/JVM execution, CI, APK build or server access.

## 1364 — Key shared JS globals by pinned BookSource identity

- Pinned `BaseSource.getSharedGlobalStateKey()` uses `getKey()` (`BookSource.bookSourceUrl`). The app runtime incorrectly used `baseUrl` for both the per-source shared-global handle and cleanup hash.
- Changed both values to use `BookSource.id`, the current integration contract representation of `bookSourceUrl`. This prevents two source identities with the same request base URL from sharing mutable jsLib globals and keeps cleanup aligned with creation.
- Added a runtime regression for two distinct source URLs sharing one baseUrl. Regression source added; no Gradle/JVM execution, CI, APK build or server access.

## 1363 — Use pinned BookSource identity for BaseSource.getKey()

- Pinned `BookSource.getKey()` returns `bookSourceUrl`; the app bridge incorrectly returned `baseUrl`, which is only the request base URL and can differ from source identity.
- `RhinoSourceLoginExtensions.getKey()` now returns the active source model's `id` (the integration contract's `bookSourceUrl` field); both runtime bridge constructors pass `source.id` as the fallback key. This aligns `putConcurrent()` and source-variable namespaces with the pinned source identity.
- Added a JVM regression with distinct source identity/base URL values. Regression source added; no Gradle/JVM execution, CI, APK build or server access.

## 1362 — Reconcile Cookie/Cache ABI audit and CI summary

- Re-compared the fixed upstream CookieManager, CookieStore, CacheManager and AppCacheManager surfaces against the app facades. CookieManager's absent saveCookiesFromHeaders/updateSessionCookie names are private implementation helpers covered by the app backend's saveResponseCookies path; CacheManager's sizeOf is private, while AppCacheManager's QueryTTF put/get and source-variable cleanup methods are present.
- Record 1361 restores the only missing CookieStore internal helper surface, restoreCookie/mergeCookieValues. The public Cookie/Cache facade API inventory now has no additional missing methods by name.
- Synchronized the third-category CI summary with record 1361 and corrected the reused 1358 number: the later CookieStore migration-state preservation entry is 1360; 1358 remains the replaceCookie empty-input no-op entry.
- Audit/documentation correction only. No Gradle/JVM tests, CI, APK build or server access were performed.

## 1361 — Restore CookieStore restore/merge API contracts

- Pinned CookieStore exposes internal restoreCookie(url, cookie) and mergeCookieValues(oldCookie, cookie) helpers. The app facade lacked both, leaving the upstream restore path unavailable despite already having persistent/session cookie backend operations.
- Added restoreCookie using the single app-owned persistent cookie backend, with the pinned empty-input no-op and last-write-wins map merge; added mergeCookieValues with the upstream empty-old-header fast path.
- Added JVM regressions for persistent restore merging, empty-input no-op, duplicate-key overwrite and empty-old-header behavior. No Gradle/JVM tests, CI, APK build or server access were performed.

## 1360 — Preserve CookieStore migration state when clearing persistent cookies

- `CookieStore.clear()` now deletes only persisted domain-cookie buckets instead of clearing the entire SharedPreferences file. This preserves the one-time legacy migration marker, preventing deleted legacy cookies from being imported again after runtime recreation.
- Session cookies and unrelated preference values remain untouched; storage-key prefix is shared by writes and clearing.
- Added Android instrumentation regression for persistent removal, session retention, unrelated preference retention and migration-marker retention. Not executed; no Gradle/App tests, CI, APK build or server access.

## 1359 — Use the shared Legado Gson for login defaults

- Pinned BaseSource.getLoginInfoMap() serializes initialized login-form defaults with the shared Legado GSON instance. The local session bridge used a fresh Gson(), which compacted JSON and HTML-escaped values instead of honoring the shared pretty-printing and disableHtmlEscaping configuration.
- Switched default login-info persistence to the shared GSON serializer; stored user-supplied login JSON remains unchanged and encrypted by the existing store.
- Added a JVM regression for the pinned pretty JSON and literal HTML-character output. No Gradle/JVM tests, CI, APK build or server access were performed.

## 1358 — Match pinned CookieStore.replaceCookie empty-input no-op

- Pinned upstream `CookieStore.replaceCookie(url, cookie)` returns immediately when either argument is empty. The app facade previously forwarded empty input to the backend; an empty cookie could be treated as an empty merge and a blank key could throw, rather than following the upstream no-op contract.
- Added the same empty-string guard before backend dispatch and a JVM regression proving empty URL/value do not mutate existing cookie state or throw.
- Scope: CookieStore app-runtime compatibility only. Whitespace-only strings remain non-empty, matching Android `TextUtils.isEmpty`; no cookie storage owner or session lifecycle was changed.
- Regression source added; Gradle/JVM tests, CI, APK build and server access were not performed.

## 1357 — Restore pinned source log lifecycle and debug sinks

- Pinned JsExtensions.log() first checks the active Rhino coroutine context, writes the source-key-tagged message through Debug.log(), and writes the source-name-prefixed debug entry through AppLog.putDebug(). The bridge previously wrote only to the host's Android log buffer and skipped cancellation propagation and the pinned debug sinks.
- Restored active source-navigation Job cancellation checking, Debug.log(sourceKey, message), and AppLog.putDebug(sourceName + 调试输出). Retained the existing host log callback as an additional local diagnostic sink.
- Added a JVM regression proving a cancelled source-navigation context aborts log() before any host logging. No Gradle/JVM tests, CI, APK build or server access were performed.

## 1356 — Fail closed when the fallback runtime cannot apply callTimeout

- The production factories now pass explicit callTimeout through the full SourceHttpGateway, but RhinoSourceScriptRuntime's lightweight default sourceConnectAnalyzeUrl callback has no request-client timeout control. It previously ignored a non-null callTimeout and issued a normal request, falsely appearing to honor the API.
- The fallback callback now returns UNSUPPORTED_RULE for explicit callTimeout rather than silently dropping it. Production factories remain fully connected through record 1354.
- Added a Rhino regression asserting the fallback reports the missing timeout-capable gateway instead of silently running the request. No Gradle/JVM tests, CI, APK build or server access were performed.

## 1355 — Cover AnalyzeUrl callTimeout request propagation

- Added integration-contract regressions proving SourceHttpGateway forwards explicit callTimeoutMillis as a distinct SourceHttpRequest field without changing URL-option read timeout, and rejects negative values before transport dispatch.
- Together with the 1354 OkHttp builder and Rhino runtime tests, this covers the explicit callTimeout path from JavaScript helper through AnalyzeUrl gateway to the per-request client.
- Test sources only; no Gradle/JVM tests, CI, APK build or server access were performed.

## 1354 — Wire explicit AnalyzeUrl callTimeout through production Java helpers

- Pinned JsExtensions.ajax(url, callTimeout) and connect(url, header, callTimeout) construct AnalyzeUrl with an explicit OkHttp callTimeout, separate from the URL-option read timeout. The production host capability methods were fail-closed, and SourceHttpRequest/SourceRequestFactory/SourceHttpGateway had no explicit callTimeout field.
- Added a distinct callTimeoutMillis request property, validation, factory/gateway propagation and per-request OkHttp override. The read-timeout-derived call timeout remains unchanged when no explicit constructor timeout is supplied.
- Bound the runtime ajax/connect timeout overloads to the same full AnalyzeUrl gateway used by normal connect, preserving source headers, URL options, headerMapF override and synthetic StrResponse failure behavior. Both production gateway factories now pass the explicit timeout through.
- Added contract regressions for OkHttp override precedence and Rhino ajax/connect dispatch. No Gradle/JVM tests, CI, APK build or server access were performed.
- Corrected the quick-start latest-record pointer to 1354; record 1353's implementation and index/checklist/CI-summary entries remain in place.

## 1353 — Restore local/remote importScript dispatch

- Pinned JsExtensions.importScript(path) calls cacheFile(path) for HTTP paths and readTxtFile(path) for local cache paths. The bridge previously sent every path through ajaxRequest(), so a local helper script was incorrectly treated as a network URL and remote helpers bypassed the upstream file-cache path.
- Restored the exact HTTP-prefix dispatch and local file read behavior; remote scripts now use the existing cacheFile/downloadFile implementation.
- Added a JVM regression proving a local helper path is read from the app-private file store without issuing an HTTP request. No Gradle/JVM tests, CI, APK build or server access were performed.

## 1352 — Remove stale duplicate concurrency bridge declarations

- A full class-scope scan found a second copy of singleFlight/lock/tick/sourceConcurrencyKey/callSourceFunction still present below the chapter-number helper. It referenced the removed LegadoSourceLock owner, while the first copy already delegates to the pinned io.legado.app.help.SourceLock.
- Removed the obsolete duplicate block. The surviving methods are the single production SourceLock path, including the active-source key and pinned NoStackTraceException behavior from 1342/1351.
- Existing RhinoSourceJavaExtensionsConcurrencyTest covers shared counters across bridges and now targets the sole remaining implementation. This is a compile-blocker source correction; no Gradle/JVM tests, CI, APK build or server access were performed.

## 1351 — Restore pinned concurrency-key exception contract

- Pinned JsExtensions.sourceConcurrencyKey() throws NoStackTraceException for blank/overlong counter names and for a missing source key. The local implementation used require(), exposing IllegalArgumentException instead.
- Restored the exact exception class and messages while retaining the already-correct active-source getKey() identity from record 1342.
- Added JVM regressions for blank names, names over 256 characters and absent source keys. No Gradle/JVM tests, CI, APK build or server access were performed.

## 1350 — Match CookieStore duplicate-key lookup semantics

- Pinned JsExtensions.getCookie(tag, key) delegates to CookieStore.getKey(), which converts the merged cookie header to a map; repeated cookie names therefore resolve to the last occurrence.
- The local bridge scanned the header and returned the first matching occurrence. It now uses the fixed-package CookieStore.cookieToMap() implementation, retaining the injected merged-cookie reader while matching the upstream map overwrite behavior.
- Added a JVM regression covering duplicate names, ordinary lookup, and unchanged raw-header lookup. No Gradle/JVM tests, CI, APK build or server access were performed.

## 1349 — Preserve pinned unknown theme-mode fallback

- Compared the production theme-mode host callback with pinned JsExtensions.getThemeMode(), which returns AppConfig.themeMode ?: "0". The host previously mapped every non-dark appearance value to "1", incorrectly converting unknown/system values to light mode.
- Delegated directly to the already-installed AppConfig.themeMode so light, dark and fallback values use the same persisted mapping as the upstream helper.
- Extended the Android instrumentation regression source to assert light="1", dark="2", and an unrecognized "system" value="0". No Gradle/Android test, CI, APK build or server access was performed.

## 1348 — Restore pinned Gson request-header coercion

- Compared the production java.get / java.head / java.post header parser with JsExtensions.parseJsRequestHeaders at the pinned upstream SHA. The local JSON-string path accepted only JSON primitives and rejected nested object/array values, while upstream deserializes Map<String, Any?> through the shared Legado Gson mapper and stringifies each non-null value with toString().
- Restored the pinned Gson map conversion, null-key/value validation and malformed-JSON exception contract. Retained the existing Rhino Scriptable adapter as a host-side input adaptation; Map and JSON string inputs now share the same pinned coercion path.
- Added app JVM regression sources for nested object, array and integer header value coercion plus null-value rejection, exercising the production get bridge and captured HTTP transport arguments.
- Source and regression test were committed together with this index, quick-start, completion checklist and CI-summary update on main. No Gradle/JVM tests, CI, APK build or server access were performed; this is an implementation plus unexecuted regression source, not a validation pass.

## 1347 — Correct the source-binding identity audit

- Re-read the current main runtime scope construction against pinned upstream `BaseSource.evalJS` and `JsSourceEngine.buildScope`.
- Correction to record 1346: the active root scope assigns `java`, `source`, and `sourceApi` to the same `RhinoSafeSourceJavaExtensions` instance. The nested AnalyzeUrl and BaseSource-login scopes also assign those three names to `connectJavaBridge`. They are not bound directly to the `app.badcat.engine.BookSource` DTO.
- `RhinoSourceLoginExtensions` is retained separately as the internal source-context/login provider; it stores the active `app.badcat.engine.BookSource` transport DTO, but is not the root `source`/ `sourceApi` binding.
- Pinned upstream semantics differ: ordinary `BaseSource.evalJS` binds all three names to the real `BaseSource` object, while pure-JS `JsSourceEngine` binds `java` to the engine and `source`/`sourceApi` to the real `BookSource`. Current main collapses these identities into the Java bridge, which implements `JsEncodeUtils` rather than the full `JsExtensions` contract.
- This correction supersedes only the inaccurate source-binding sentence in 1346; the dependency-closure conclusion remains unchanged. No production code or regression source changed; no Gradle/build/APK/CI ran, and no server or original APK/data was accessed.
- Mainline guard remains active: this record and its checklist pointers are updated together on `main` using an expected-SHA fast-forward commit.

## 1346 — Enforce single-mainline and checklist synchronization

- Re-read the current repository instructions and the active quick-start/index/CI/checklist state. The authoritative development branch is `main`; its task-start HEAD was `ba009b67d6690ed96fce0deda6d5ccc6240d1bea`, and the current third-category registration was 1345.
- Compared the historical `integration/legado-upstream-runtime` branch with `main`: GitHub reports a diverged history (3,621 commits ahead and 5,698 behind, with merge base `24d0aa36b89a78c76eb3c16dde9f27bdbcafd6d2`). It is reference material only, not a development base. Other work/audit branches are likewise not authorized by the current checklist.
- Added a mandatory branch guard: before every task and before every write, resolve the live `refs/heads/main` HEAD and confirm the quick-start/index/latest record agree; do not write to another branch, merge a historical branch wholesale, or proceed from a stale HEAD.
- Added an atomic-update rule: implementation, regression sources, third-category record, quick-start, completion checklist, CI summary and relevant audit must be prepared together and landed as one fast-forward commit on `main`; update the ref with the expected previous SHA, then re-fetch and verify the branch HEAD and all checklist pointers. If the expected SHA changed or any checklist disagrees, stop and reconcile before another edit. Use `[skip ci]`; do not start CI.
- This record is a governance/audit correction only. No production code or regression source changed, no Gradle/build/APK/CI ran, and no server or original APK/data was accessed. The next implementation remains the real app-runtime `JsExtensions` / `BaseSource` / `BookSource` / `Book` / `BookChapter` dependency closure; no placeholder types or `Any?` substitutions are accepted.

## 1345 — Restore the fixed-package SharedJsScope facade

- Added the pinned public package entry point io.legado.app.model.SharedJsScope for getScope, getCryptoScope, and remove, delegating to the existing Rhino manager rather than creating a second cache owner.
- The first manager lazily created by an active RhinoSourceScriptRuntime is registered once as the process-wide facade backend; later runtime instances reuse the same process-global manager owner and cache lifecycle.
- Added a JVM regression source proving facade calls use the first installed manager, preserve shared scope identity, and invalidate/recreate the scope through the fixed-package remove entry point.
- This restores the public facade only. Real BaseSource.getShareScope() wiring and real BookSource object identity remain open; no Gradle/JVM tests were run.

## 1344 — Preserve the synchronous BookChapter update contract at the Room host seam

- Pinned upstream AppDatabase enables allowMainThreadQueries(), and BookChapter.update() performs a synchronous DAO update. The local persistence layer previously exposed only suspend chapter writes, which could not directly satisfy that host contract without runBlocking or deferred-write semantics.
- Added synchronous chapter/raw DAO accessors and a shared transactional update implementation used by both the suspend repository method and updateChapterBlocking(). The blocking path updates the typed chapter projection and lossless raw extension atomically, preserving unknown fields and identity validation.
- Matched the pinned database builder's allowMainThreadQueries() behavior for the dedicated LegadoCoreDatabase. This intentionally preserves upstream blocking semantics and carries the same UI-thread blocking/ANR trade-off; it does not affect the original app database or data.
- Added Android instrumentation regression source for the synchronous host path and unknown-field preservation. No Gradle or Android tests were run. The actual BookChapter class and host-provider wiring remain open.

## 1343 — Add atomic single-chapter typed/raw update to the Room store

- Pinned BookChapter.update() updates one existing chapter row. The app Room store previously exposed full-TOC replacement and snapshot reads, but no single-chapter write that kept the typed projection and raw JSON extension synchronized.
- Added chapter-key lookups for both tables and a transactional updateChapter() path. It preserves existing unknown JSON fields, validates incoming and persisted identity/projection consistency, updates both rows atomically, and retains @Update's no-op behavior when the chapter key does not exist.
- Added Android instrumentation regression source for typed edits, unknown-field retention, mismatched raw identity rejection, and missing-row no-op behavior.
- This is a suspend repository capability only; it does not bridge the upstream synchronous BookChapter.update() contract or introduce runBlocking. Android tests and Gradle were not run.

## 1342 — Align source concurrency identity and test the production lock owner

- Pinned JsExtensions.sourceConcurrencyKey() reads the active source object's getKey(). The bridge previously used its constructor-captured sourceKey, which could diverge from the active BaseSource key after source-model rebinding; it now resolves through effectiveSourceKey().
- The runtime bridge calls the fixed-package io.legado.app.help.SourceLock, but an older duplicate LegadoSourceLock implementation and its tests remained. Removed that unused second lock owner and replaced its tests with pinned SourceLock concurrency, retry, serialization, timeout, counter-sequence and wait-bound coverage.
- Added a bridge regression proving two bridges with stale/different fallback keys share the counter namespace of the active source model's baseUrl.
- Regression sources only; no Gradle/JVM tests were run. This does not complete the real BaseSource migration or the broader third-stage lifecycle closure.

## 1341 — Extend the large rule-data host contract to chapter variables

- Extended the existing model-runtime `RuleBigDataStore` host contract with the pinned `BookChapter` chapter-scoped put/get operations; the existing app-owned `RuleBigDataHelp` remains the sole file-storage owner and now implements those methods explicitly.
- Updated the Android regression source to exercise chapter-variable put/get/delete through the installed host provider as well as the existing facade, confirming the model-facing service path is wired to the same store.
- This closes only the large-variable service seam needed by the real `BookChapter` runtime model. It does not migrate `BookChapter`, change persistence format, or claim the Book/Chapter service closure is complete. No Gradle or Android tests were run.

## 1340 — Make SharedJsScope caches process-global across runtime instances

- Pinned upstream `SharedJsScope` is a process-global object; the local `RhinoSharedJsScopeManager` previously owned its weak LRU scope maps, CryptoJS compile cache, secure random and creation locks per runtime instance.
- Moved those caches/locks to the manager companion so separate `RhinoSourceScriptRuntime` instances now reuse the same jsLib scope and owner/thread CryptoJS scope; removing a jsLib through any manager invalidates the shared scope and namespaced global state.
- Added JVM regression source proving cross-manager jsLib scope identity, single remote fetch, cross-manager remove/recreate and CryptoJS scope reuse. Not compiled or executed. The first manager's app-private remote-jsLib cache store remains the process-wide backing store; full real BaseSource/SharedJsScope public facade and source object identity remain open.

## 1339 — Close the Book/BookChapter runtime dependency inventory before model migration

- Compared pinned `Book.kt`, `BookChapter.kt`, and `BookSource.kt` imports and class responsibilities against current `main` and `:legado-model-runtime`.
- `Book` remains service-bearing: it depends on appDb, BookHelp/ContentProcessor, folder and media helpers, AppConfig/ReadBookConfig/ReadBook, Gson and NetworkUtils. `BookChapter` remains service-bearing: it depends on appDb, AnalyzeUrl, NetworkUtils, Gson, and UI toast dispatch. `BookSource` remains service-bearing because it implements BaseSource and its full runtime contract.
- Confirmed `ReplaceBook` (1338) was the remaining small pure model leaf in the inspected Book dependency surface. `ReplaceRule` is not a model-only leaf: pinned upstream makes it a Room entity with AppLog/resource validation; do not duplicate the existing file-based replacement-rule owner or move it into the model-only module.
- Static dependency inventory only; no source migration, Gradle or tests. Next complete migration must keep Room projection/raw JSON as the single persistence owner while introducing real app-runtime Book/BookChapter/BookSource types and their service adapters.

## 1338 — Extract the pinned ReplaceBook runtime model

- Added the exact pinned `io.legado.app.data.entities.ReplaceBook` data model to `:legado-model-runtime`; it is a pure model dependency of the upstream `Book.toReplaceBook()` contract and has no app-service or Room-owner behavior.
- Added an app JVM regression source covering pinned defaults and Gson round-trip of every field.
- This is one leaf dependency only. It does not claim that the service-bearing `Book`/`BookChapter`, `ReplaceRule`, `BookHelp`, or the real `BaseSource` closure has migrated. No Gradle or tests were run.

## 1337 — Correct Context/File/Flow/UI utility edge semantics against pinned upstream

- Static comparison found several observable differences in the new helper dependency surface. Restored unconditional `FLAG_ACTIVITY_NEW_TASK` in generic `Context.startActivity`, pinned internal visibility for the canonical descendant helper, asynchronous main-Looper Handler creation (API 28+ with the upstream reflective fallback), and `mapAsync`'s exact `concurrency == 1` sequential branch.
- Restored `toStringArray`'s upstream exception fallback, removed extra lifecycle guards from `showDialogFragment`, and added reusable/legacy Toast overloads while retaining the existing standard Toast presentation because the upstream themed toast resources are not present in this app.
- Added JVM regression source asserting negative mapAsync concurrency follows the pinned Semaphore failure path. No Gradle/App tests were run. The Activity task flag, dialog-state and Toast presentation differences carry UI behavior trade-offs; custom upstream Toast styling remains open.

## 1336 — Match BaseSource shared-global-state key identity

- Pinned `BaseSourceExtensions.getSharedGlobalStateKey()` builds `md5(jsLib):javaClass.name:md5(getKey())`. The current source runtime's transport descriptor class name was `app.badcat.engine.BookSource`, not the pinned runtime class name.
- Added a single pinned `io.legado.app.data.entities.BookSource` runtime-class identity constant and reused it for both shared-global handles and source cleanup namespace matching. The key still uses the pinned MD5 of the exact jsLib text and source key.
- Added JVM regression sources for the exact key layout and for `clearSourceState()` invalidating the same pinned source-class namespace. Not compiled or executed; this fixes the current BookSource-only runtime identity, not the still-missing real upstream BaseSource/BookSource objects.

## 1335 — Add the small Context/File/Flow/UI utility dependencies used by JsExtensions

- Added fixed-package FileExtensions (`createFileReplace`, canonical descendant check), ContextExtensions (`externalCache`, generic Activity launch), HandlerUtils (`isMainThread`/main-thread dispatch), ToastUtils, FlowExtensions.mapAsync, ThrowableExtensions.stackTraceStr, StringExtensions.toStringArray, and ActivityExtensions.showDialogFragment.
- Kept these adapters narrow to the exact JsExtensions import/use surface; did not import unrelated upstream app UI/resources or file-browser behavior.
- Added JVM regression source for Unicode code-point splitting, file replacement/containment and concurrent Flow mapping. Not compiled or executed.
- No CI/workflow/APK/server/original APK-data access.

## 1334 — Restore native Rhino Packages/JavaImporter and pinned ClassShutter behavior

- The local `LEGADO_CRYPTO_COMPAT_JS` previously replaced Rhino's native `Packages` and `JavaImporter` with a narrow JavaScript shim exposing only selected Base64/Arrays/AES operations. This blocked other Java classes that the pinned `RhinoClassShutter` explicitly allows.
- Removed those two overrides and retained only the `String.prototype.getBytes` compatibility helper, now backed by native `Packages.java.lang.String.getBytes()` rather than a source `java` binding captured from the shared scope. Verified the local `RhinoClassShutter.kt` is byte-for-byte source-equivalent to the pinned upstream file; native package access is therefore filtered by the same upstream protected-class/package rules.
- Updated AES fixtures to use native Java `Cipher`/byte-array/String behavior. Added regression source for `JavaImporter.importClass`, `importPackage`, allowed `ArrayList`/`ByteArrayInputStream`, and blocked `Runtime`/`File`.
- This intentionally restores the broader Java access allowed by pinned upstream; it does not remove upstream's protected-class boundary. No Gradle or tests were run.

## 1333 — Restore CookieManager request/response and session-cookie helpers

- Replaced the fixed-package marker-only `CookieManager` with the pinned OkHttp/Jsoup response adapters, request Cookie-header merge, persistent/session lookup, per-key removal, merge helpers and WebView cookie import.
- Extended the existing `CookieStoreBackend` contract for persistent/session reads, response-cookie persistence and per-key removal. `SharedPreferencesSourceCookieJar` remains the single cookie owner and preserves the pinned domain-global name/value namespace, persistent/session distinction and 4096-character trimming; no Room entity or parallel store was added.
- Added Android instrumentation regression source for Set-Cookie parsing, session vs persistent separation, explicit Cookie precedence, and per-key removal; updated the CookieStore fake backend contract. Not compiled or executed.
- Compatibility trade-off: cookies are intentionally shared across sources on the same registrable domain, matching pinned upstream; this is weaker isolation than source-partitioned cookies. Persistent storage remains SharedPreferences rather than upstream Room, and BackstageWebView page-completion cookie writeback is still not connected.

## 1332 — Accept pinned URL confirmation activity extras in the Badcat host screen

- The upstream JsExtensions call site supplies `uri` and `mimeType` extras, while the existing Badcat confirmation activity originally read only `source_open_url` and `source_open_mime_type`.
- Added fallback reads for the pinned Legado extra keys so the fixed-package `OpenUrlConfirmActivity` typealias reaches the existing confirmation UI without silently dropping the requested URL or MIME type.
- Source-only compatibility correction; no Activity instrumentation, Gradle, CI or APK validation was run.

## 1331 — Match HtmlFormatter image URL resolution to pinned NetworkUtils semantics

- Static comparison found the initial HtmlFormatter port used a local `URL(base, value)` shortcut and preserved every `data:` URI, while pinned upstream delegates to `NetworkUtils.getAbsoluteURL` (including its base-null, data-base64 and javascript handling).
- Reused the existing `LegadoAnalyzeRuleUrl.getAbsoluteUrl` implementation, which already mirrors the pinned URL resolver, rather than adding a second URL policy.
- Extended the formatter regression source to cover AnalyzeUrl option suffix preservation and javascript URL rejection. Tests not executed.

## 1330 — Declare Jsoup as a direct app runtime dependency

- The fixed-package `EncodingDetect` and Rhino helper use `org.jsoup`; app source compilation must not depend on `:integration-contract`'s implementation-only transitive dependency.
- Added the pinned repository version `org.jsoup:jsoup:1.23.2` directly to `app/build.gradle.kts`.
- Dependency/source review only; no Gradle resolution, compile, tests, CI or APK build was run.

## 1329 — Add HtmlFormatter, SSLHelper and open-URL activity dependencies

- Added fixed-package HtmlFormatter formatting and image-preservation behavior, including relative image URL resolution and preservation of AnalyzeUrl-style option suffixes without introducing a fake AnalyzeUrl model.
- Added the fixed-package unsafe TLS socket factory/hostname verifier required by upstream JsExtensions' legacy Jsoup helpers. This remains limited to those helper paths; the main source HTTP transport continues using its existing host policy.
- Added a Kotlin typealias from the upstream OpenUrlConfirmActivity symbol to Badcat's existing confirmation Activity, preserving the actual host screen rather than adding a duplicate Activity.
- Corrected escaped-line-break normalization and tab-character trimming in the formatter after source review.
- Added JVM regression source for HTML formatting/image URL resolution. Not compiled or executed.

## 1328 — Restore source-navigation suppression and default video-window behavior

- Ported the pinned `SuppressSourceNavigation` coroutine-context marker and `shouldSuppressSourceNavigation(enabled, context)` policy into the fixed package.
- `RhinoSafeSourceJavaExtensions` now checks the active source-navigation context plus `AppConfig.blockSourceNavigation` before `openUrl`, video playback, browser launch and browser display. Suppressed fire-and-forget operations are no-ops; `startBrowserAwait` throws the pinned `NoStackTraceException` message. The two-argument video helper now forwards `VideoPlay.defaultFloatWindow` to the three-argument host method.
- Added Android instrumentation regression source for operation-scoped suppression and default floating-window forwarding. Not compiled or executed; production WebView/browser/video UI providers remain fail-closed/unconnected.

## 1327 — Restore the Android TextUtils dependency in EncodingDetect

- Static compile-path review of the newly ported pinned `EncodingDetect.getHtmlEncode()` found its `TextUtils.isEmpty` call lacked the Android `TextUtils` import.
- Added the exact `android.text.TextUtils` import used by pinned upstream. This is a source-level missing-import correction only; no Android Gradle compile or tests were run.

## 1325 — Add pure utility dependencies used by JsExtensions

- Added fixed-package `Debug` and the `VideoPlay.defaultFloatWindow` preference surface consumed by JsExtensions; actual video playback remains a host capability and is not faked.
- Added fixed-package `StringUtils.stringToInt` with upstream full-width normalization and Chinese numeral conversion, `UrlUtil.getSuffix`, Android Base64 `EncoderUtils`, QuickTransfer-backed `ChineseUtils`, and ICU/Jsoup-backed `EncodingDetect`.
- Added JVM regression source for numeric conversion and URL suffix parsing. It has not been compiled or executed.
- These are the helper methods actually used by JsExtensions, not a claim that every unrelated method from the larger upstream utility classes has been migrated.

## 1326 — Wire production reader refresh helpers to pinned EventBus events

- Compared pinned `JsExtensions.refreshBookInfo/refreshBookToc/refreshContent`: each publishes its distinct `EventBus` event with payload `true`.
- The three Rhino helper methods already delegated through `RhinoSourceHostCapabilities`, but the production SharedPreferences host inherited fail-closed defaults. Added production overrides that publish the exact upstream event names/payloads through the app EventBus.
- Added Android instrumentation regression source that subscribes to all three events and asserts distinct names, order and `true` payloads. Not compiled or executed; event delivery is wired, but reader UI subscribers/observable end-to-end refresh remain separate integration work.
- No CI/workflow/APK/server/original APK-data access.

## 1324 — Use the Java deque implementation for AppLog retention

- Minimal Kotlin compilation of the AppLog collection operations found that the default Kotlin `ArrayDeque` in the configured compiler does not expose the Java-style `addFirst` method used by the upstream-compatible newest-first log buffer.
- Explicitly imported `java.util.ArrayDeque`, whose `addFirst`/ `removeLast` operations match the intended retention behavior.
- Local syntax check only; no Android Gradle compile or test run.

## 1323 — Add AppConst/AppConfig/AppLog/EventBus runtime dependencies

- Added the fixed-package AppConst surface used by JsExtensions/BaseSource: User-Agent header name, Android ID from the installed app context, and date formatting.
- Added the narrow AppConfig properties actually consumed by JsExtensions/BaseSource: threadCount, userAgent, blockSourceNavigation, themeMode and recordLog. The production Rhino host-capability adapter initializes AppConst/AppConfig from the app context; settings read from existing Badcat HTTP/appearance preferences or a dedicated app-config preference namespace.
- Added the fixed EventBus event names and an in-process listener registry, plus the upstream `postEvent(event, data)` utility entry point. Added AppLog buffering/export/debug-gating and event notification.
- Added JVM regression source for event delivery/unsubscription and log retention/export. Not compiled or executed. This does not migrate the full upstream AppConfig or implement reader UI subscribers; events with no subscribers remain fire-and-forget.
- No CI/workflow/APK/server/original APK-data access.

## 1321 — Restore CookieStore keep and WebView error-handling contracts

- Static comparison with pinned upstream `CookieStore` found the fixed-package facade lacked the upstream `@Keep` retention annotation, and `setWebCookie()` did not contain the upstream exception boundary.
- Added `@Keep`/unused suppression to the fixed-package CookieStore object and wrapped WebView CookieManager setup in the same catch-and-log behavior as upstream. Cookie domain/session storage remains backed by the existing app-owned SharedPreferences jar; no duplicate Room owner is introduced.
- Source-only parity correction. No Gradle compilation, JVM/instrumentation tests, CI, APK, server, or original APK/data access was performed.

## 1322 — Correct duplicate cache overload and WebCacheManager JVM parity

- Static review of the newly added CacheManager adapter found an identical duplicate Kotlin `put(key, value)` convenience declaration in `RhinoSourceCacheExtensions`; removed the duplicate to avoid a redeclaration compile failure.
- Compared `WebCacheManager` directly with the pinned upstream `CacheManager.kt`: upstream applies `@JvmOverloads` to `put`, but not to `putFile`. Removed the extra generated two-argument `putFile` JVM overload and extended the ABI regression source to assert CacheManager's two-argument Kotlin/JVM `put` overload, WebCacheManager's generated two-argument `put` annotation, and the absence of an upstream-incompatible two-argument `putFile` JVM overload.
- Static source review only. No Gradle compilation or test execution; do not mark the cache facade validated. The larger upstream appDb/ACache cache persistence implementation and complete runtime lifecycle remain open.

## 1319 — Complete the small CookieManager/AppCacheManager dependencies

- Added the exact upstream `CookieManager.cookieJarHeader` marker constant used by `JsExtensions` request-header construction.
- Added `io.legado.app.help.AppCacheManager` with the pinned four-entry QueryTTF cache and source-variable memory cleanup. `RhinoSourceFontExtensions` now uses that one process-global QueryTTF cache instead of maintaining a parallel private cache.
- Extended the existing CacheManager facade/backend with source-variable memory cleanup; the existing access-ordered LRU remains the sole memory-cache owner.
- Added no second Room owner or persistent cache. JVM regression source is updated but unexecuted; no Gradle/test/CI/APK/server validation.

## 1320 — Restore the pinned WebCacheManager JavaScript facade

- Fixed-upstream `JsExtensions.kt` exposes the separate `WebCacheManager` object to WebView scripts. The app runtime previously had the shared CacheManager backend and cache implementation, but no fixed-package `io.legado.app.help.WebCacheManager` object, leaving the WebView-facing API surface absent.
- Added the fixed-package `@Keep` object with the pinned `@JavascriptInterface` methods and JVM overloads for put/putFile, plus memory, disk-read, file-read and delete delegation to the existing app-global CacheManager backend. This preserves the separate WebCacheManager facade without creating another cache owner.
- Extended `LegadoCacheManagerFacadeTest` to cover shared-store delegation, TTL argument forwarding, disk-read overload forwarding, deletion and representative JavaScript-interface annotations.
- Static upstream/source review only. The new JVM regression source has not been compiled or executed; no Gradle, CI, APK, server, or original APK/data access was performed. The full upstream Room/ACache backing and lifecycle semantics remain unverified.

## 1318 — Correct CacheManager adapter override signatures

- Final static signature review corrected the implementation declarations: interface overrides now omit inherited default argument values, `get(key, onlyDisk)` is explicitly overridden, and two-argument `put`/`putFile` convenience methods preserve the existing Kotlin/JVM call shape.
- This is a source correction to 1316/1317. No Gradle compile or tests have run; treat the facade as unverified.

## 1317 — Preserve Kotlin/JVM overloads on the CacheManager adapter

- Static post-change review found that implementing an interface cannot redeclare default parameter values in override methods, and the two-argument disk-read overload also needed an explicit override.
- Removed inherited defaults from the override declarations, added explicit two-argument convenience overloads for `put` and `putFile`, and marked `get(key, onlyDisk)` as the interface override. This preserves the Kotlin call shape while avoiding illegal override defaults.
- Static source correction only; no Gradle compile/test or CI.

## 1316 — Add the pinned CacheManager app-runtime service facade

- Added `io.legado.app.help.CacheManager` and a narrow backend contract for upstream public cache operations: memory operations, typed reads, persistent reads/writes, byte arrays, file cache and deletion.
- The existing `RhinoSourceCacheExtensions` now implements this contract and is installed as the active facade backend when the runtime prepares the cache binding. It remains backed by existing app-global key/value and ACache stores; no duplicate cache database/storage owner is introduced.
- Added JVM regression source for typed/memory/file facade delegation and TTL argument propagation. This source is not yet executed.
- This does not port upstream CacheManager's appDb/ACache implementation, QueryTTF side cache, or all app lifecycle/clear-source semantics; those remain separate dependencies.
- Static source wiring only; no Gradle compilation/tests, CI, APK, server, or original APK/data access.

## 1315 — Close CookieStore facade visibility and domain-key fixture defects

- Post-change review found the backend interface was internal while implemented by a public app cookie-jar class, which would violate Kotlin public-supertype visibility. Promoted the narrow backend contract to public visibility; its installer remains internal.
- Corrected the facade JVM fixture to key fake persistent/session data by the same URL→registrable-domain mapping used by the real jar, so URLs on the same site share one cookie bucket in the test.
- Source-level correction only. Gradle compilation and tests remain unexecuted; no CI/workflow/APK/server action.

## 1314 — Expose the existing domain CookieStore through the pinned app-runtime package

- Added the upstream-package `io.legado.app.help.http.CookieStore` service facade and a narrow backend contract. It delegates persistence/session behavior to the existing `SharedPreferencesSourceCookieJar`; the jar installs itself as the active backend when constructed by the reading, catalog, or login runtime.
- The facade exposes the upstream-used set/replace/get/getKey/remove, cookie string↔map conversion, WebView cookie setter, and persistent clear operations. Nullable setCookie input becomes an empty replacement, matching the pinned upstream implementation. The backend remains the existing domain-scoped preference store; no Room entity/table or second cookie owner is introduced.
- Added JVM regression source for facade delegation, merge/overwrite behavior, malformed pairs, values containing '=' and nullable replacement. This is source-only until executed.
- Scope is deliberately limited to the CookieStore dependency family. It does not complete JsExtensions/BaseSource, WebView login lifecycle, CacheManager facade, CookieStore's complete session/WebView lifecycle parity, or the full service closure.
- No Gradle compile/test, CI, APK, server, or original APK/data access was performed. Do not treat this record as a validation pass.

## 1313 — Resolve the placement of service-bearing upstream runtime types

对照固定上游 JsExtensions.kt、BaseSource.kt、BookSource.kt 及当前 :legado-model-runtime 的依赖边界，确认上一条 1312 已识别真实类型缺失，但尚未明确这些类型应落在哪个模块。当前 :legado-model-runtime 的职责是无 :app 依赖的 model-only foundation；而真实 JsExtensions 不只是方法签名，默认实现直接依赖 AnalyzeUrl、CookieStore、CacheManager、SharedJsScope、AppConfig、来源验证、WebView、reader/theme、媒体和 Android UI。真实 BaseSource 又实现该接口并持有登录、header、变量、并发、缓存失效和 JS scope 行为。因此不能把它们直接塞进 model-only 模块，也不能以签名接口/marker/Any 代替。

**模块放置决策：**
- :legado-model-runtime 继续只承载可独立复用的模型/工具和窄 host contract，不反向依赖 :app。
- 服务型真实运行时类型先放在 :app，保持固定上游包名：完整 io.legado.app.help.JsExtensions、io.legado.app.data.entities.BaseSource，以及继承 BaseSource 的真实 BookSource；完整保留上游默认行为，再通过显式 host adapters 接入当前 Badcat 服务。
- 真实 Book / BookChapter 同样先在 app runtime 层按真实依赖闭包迁移；只有在其服务依赖被完整抽成 host contracts 后，才考虑移动到 model/runtime 模块。
- 上游 BookSource / Book / BookChapter 即使保留原 @Entity 注解，也不得注册为第二个 Room owner。现有 projection entities 与 raw JSON extension rows 继续唯一持有 Room 表；新增显式 projection↔domain mapper，保证未知字段无损。
- BatchContentContext 不能用 Any? 或空壳类型代替；第五阶段批量保存/缓存行为不提前实现。真实类型与其依赖应在具备 Book/Chapter/Source 真实类型后整体接入。
- 真实纯 JS JsSourceEngine 依赖上述 app runtime 类型与 host services，待 source identity 和 scope binding 正确后再接通。

本记录只解决模块放置与迁移顺序，不表示任何真实上游类型已迁入，也不表示 ABI 已闭合。当前仍缺少 Gradle 项目 checkout/执行环境；未运行 Gradle、测试、CI、APK 或服务器。下一段最小生产改动应是把固定上游完整 JsExtensions 行为接口及其直接依赖按 app-layer 归属迁入，并以真实类型可赋值测试守住 bridge 契约；不得先创建缩减接口。
## 1312 — Audit the real BaseSource/JsExtensions behavior and type boundary

固定上游 BaseSource.kt 定义的是 interface BaseSource : JsExtensions，不是可单独搬入 model-only 模块的简单数据类；其默认行为覆盖 source key、登录脚本选择、Login UI v2/action、登录/请求头、登录信息加密存储、来源变量、并发率、Explore/jsLib 失效及 evalJS 作用域。固定上游 JsExtensions.kt 是 118 个方法的行为型接口，不只是方法名清单；其依赖包含真实 BaseSource/BatchContentContext、StrResponse/QueryTTF/JsURL、CookieStore/CacheManager/SharedJsScope、AppConfig、BookHelp、来源验证、浏览器/WebView、reader/theme 配置、媒体与 Android UI 等服务。

当前 main 的 RhinoSafeSourceJavaExtensions 已按 1218 的静态审计覆盖 118 个方法名、参数和 overload，并实现已迁移的 JsEncodeUtils；BaseSource 的登录、header、变量、scope、并发和缓存语义由 RhinoSourceScriptRuntime、RhinoSourceLoginExtensions、RhinoSourceCacheExtensions 与 host capabilities 分层承载。但它不是 JsExtensions 的实现类型，getSource() 仍返回 bridge 自身，getBatchContext() 仍为 Any?；仓库没有固定上游 io.legado.app.help.JsExtensions、io.legado.app.data.entities.BaseSource 或真实 BookSource : BaseSource 类型。故“118 个方法都存在”不等于类型可赋值、对象身份或默认行为完全等价。

实施约束：不能仅复制一份签名接口、用 marker/Any/缩减 DTO 冒充真实类型，也不能把上游 BookSource 注册为第二个 Room 表 owner。下一步应在 app runtime 层同时闭合真实 JsExtensions 与 BaseSource 的服务依赖宿主合同，使 bridge 的 getSource() 返回真实 BaseSource；随后迁入真实 BookSource : BaseSource 并建立 projection↔domain 无损 mapper，保留 1291 的 Room 单一 owner/raw JSON 扩展行。Book/BookChapter 与 BatchContentContext 仍按各自依赖闭包和阶段边界处理；纯 JS JsSourceEngine 依赖真实类型后再接通。

本条为固定上游/当前 main 的静态依赖与对象类型审计，不宣称完成迁移；未运行 Gradle、测试、CI、APK 或服务器。

## 1311 — Unify BaseSource JavaScript result normalization with pinned JsSourceEngine

对照固定上游 `JsSourceEngine.normalizeJsResult()` 与 `BaseSource.getHeaderMap()`、`evalLoginUiV2()`、`evalLoginActionV2()`、`getLoginInfoMap()`。此前本地三个 BaseSource 结果入口分别把非 Scriptable Java 对象直接调用 `toString()`，而固定上游对普通 Java 对象使用 Gson；Java Map/Collection 因而可能生成非 JSON 文本，导致动态请求头和登录脚本结果解析失败。另此前 Scriptable 的 NativeJSON 序列化若返回 null/失败，缺少上游 Gson fallback。

现将动态请求头、Login UI v2/action 与 legacy Login UI defaults 统一接入同一归一化函数：先 unwrap Wrapper/Undefined；null 保留 null；String 原样返回；CharSequence 转 String；Scriptable 使用 NativeJSON.stringify 并在无结果/异常时回退 GSON；其他 Java 对象直接 GSON 序列化。NativeJSON 异常路径继续传播协程取消，不吞掉 cancellation。新增 Java Map 返回值回归，覆盖动态 header、Login UI v2 与 loginAction 三个入口。Legacy defaults 已复用同一 helper，尚未添加独立 Java List RowUi fixture。

静态审查与固定上游源码对照完成；未运行 Gradle、测试、CI、APK 或服务器。第三阶段仍未完成，真实 BaseSource/BookSource/Book/BookChapter 依赖闭包及纯 JS JsSourceEngine 等主线继续开放。

## 1310 — Separate wire/projection/runtime source models from the real upstream BookSource

对照固定上游 `BookSource.kt`（`data class BookSource : Parcelable, BaseSource`）与当前 main 的真实数据流，确认仓库里存在三种不同用途、不能混称为上游实体的类型：

1. `LegadoBookSource` 是导入/导出 wire descriptor，`toEngineSource()` 会构造 integration-contract 的 `app.badcat.engine.BookSource`。
2. `LegadoUpstreamBookSource` 是字段投影/序列化模型；其注释明确不包含 BaseSource 服务、Room/Parcelable 行为和规则执行。
3. `app.badcat.engine.BookSource` 是 ReadingEngine 的平台无关 runtime DTO，承载当前搜索/详情/目录/正文链路字段，但不是固定上游的 `io.legado.app.data.entities.BookSource`。

因此，现有 codec、DTO 与 Room mapper 只证明 wire/字段投影和持久化边界，不证明真实 `BookSource : BaseSource` 已迁移或可供 Rhino 调用。上游 BookSource 还依赖 Parcelable、六类规则模型、GSON/converters（AudioPlay 仅为未使用 import，不属于 BookSource 的实际依赖闭包），并继承 BaseSource；BaseSource 又依赖 JsExtensions、CacheManager、ConcurrentRateLimiter、AppConfig、CookieStore、SharedJsScope、JsSourceEngine、来源共享作用域和主线程/日志服务。真实 Book/BookChapter 的直接依赖更深：Book 依赖 appDb、BookHelp、ContentProcessor、ReadBookConfig/ReadBook、网络与本地/EPUB/图片文件能力；BookChapter 依赖 appDb、AnalyzeUrl、RuleBigDataHelp、AppConfig、网络/文本工具及 UI toast。BatchContentContext 又直接引用真实 Book/BookChapter/BookSource 和第五阶段内容保存 token。

安全迁移顺序：保留现有 Room projection entities 为唯一表 owner 和 raw JSON 扩展行；先在 app runtime 层闭合真实 BaseSource/JsExtensions 服务宿主合同，再迁入真实 BookSource 并提供明确的 projection↔domain mapper；Book/BookChapter 必须按实际服务依赖拆分 host interfaces 后再迁入，不能复制 Android app service 依赖或添加 marker/Any 占位。纯 JS JsSourceEngine 与 BatchContentContext 的行为仍未实现；第五阶段批量正文行为不提前启动。静态源码/调用图审查；未改生产代码，未运行 Gradle、测试、CI、APK 或服务器。

## 1309 — Pin the pure-JS JsSourceEngine scope and lifecycle contract

对照固定上游 `model/jsSource/JsSourceEngine.kt` 与当前 main，确认纯 JS 执行器不能由普通规则 Runtime 的 `mainJs` 预执行分支替代。上游真实合同为：`JsSourceEngine : JsExtensions` 持有真实 `BookSource`；`getSource()` 返回该来源的 `BaseSource` 视图；每次函数调用新建 scope；`java` 绑定当前 JsSourceEngine，`source` 与 `sourceApi` 绑定同一真实 BookSource，`baseUrl` 为来源 key，另注入 CookieStore/CacheManager；scope 挂接来源共享全局状态或 SharedJsScope crypto scope；每次调用先执行 mainJs，再执行命名函数表达式；可选函数缺失返回 exists=false；返回值按 Wrapper unwrap、null/Undefined、String/CharSequence、Scriptable JSON.stringify、其他值 Gson 的顺序归一化。编译缓存为进程级 LruCache(64)。

当前 main 没有 `io.legado.app.model.jsSource.JsSourceEngine`；`RhinoSourceScriptRuntime` 普通规则绑定仍将 `java`、`source`、`sourceApi` 指向同一个 Rhino bridge，现有 mainJs 逻辑只覆盖登录脚本组合/特殊执行分支，不构成纯 JS 函数执行器。上游执行器还直接依赖真实 BookSource/BaseSource、JsExtensions、BatchContentContext、CookieStore、CacheManager、SharedJsScope 与来源共享作用域 helpers；这些服务不能用 integration-contract DTO 或同名局部 bridge 冒充。保持非空 mainJs fail-closed，不提前实现第五阶段批量正文行为。静态上游源码/本地调用图对照；未改生产代码，未运行 Gradle/测试/CI/APK。

## 1308 — Correct the production host-capability wiring inventory

复核当前 main 的全部生产 Runtime 构造入口，纠正 1229/1293 的过时描述：`BadcatReadingEngineFactory` 已将 `SharedPreferencesRhinoSourceHostCapabilities` 注入实际 reading Runtime；`SourceCatalogActivity` 与 `SourceLoginUiV2Activity` 也分别为目录登录检查和 Login UI Runtime 注入该 production host。reading gateway 复用已注入的 `activeScriptRuntime`，不应重复记为未注入；测试/独立构造默认 Runtime 仍保持 unavailable/fail-closed。当前 host 已实现 threadCount、refreshExplore（当前 Explore 无对应缓存的成功 no-op）、toast/longToast、source log buffer/Android Log、openUrl 确认页与受限主题模式映射；WebView、verification browser/await、captcha、video、reader refresh、read-book config/theme config 等仍 fail-closed。故本次只撤销“生产入口全部未注入”的错误结论，不把 host 注入等同于能力完整，也不虚报尚无对应 app service 的功能。静态调用图审查；未改产品代码，未运行 Gradle/测试/CI/APK。

## 1307 — Move pinned JsURL wrapper into model/runtime

将固定上游 io.legado.app.utils.JsURL 按原包名迁入 :legado-model-runtime。该类型只依赖 AndroidX Keep 与 Java URL/URLDecoder；app 的 Rhino Java helper 继续使用原 JVM 类型，模块无 app 依赖。未运行 Gradle/compile/App tests、CI 或 APK。

## 1306 — Move JsEncodeUtils and crypto helper types into model/runtime

将固定上游 JsEncodeUtils 接口、MD5Utils、AsymmetricCrypto、Sign 与 SymmetricCryptoAndroid 迁入 :legado-model-runtime；新增 Hutool Crypto 5.8.22 API 依赖。RhinoSafeSourceJavaExtensions 现直接实现 JsEncodeUtils，27 个方法名/30 个 overload 均按上游接口声明 override；bridge 的有效实现保留在 app composition layer，接口和返回 crypto types 不依赖 :app。未运行 Gradle/compile/App tests、CI 或 APK。

## 1305 — Move pinned QueryTTF font model into model/runtime

将固定上游 Java QueryTTF 字体解析模型按原包名迁入 :legado-model-runtime。该类仅依赖 AndroidX Keep 与 Java 标准库，无 app service 依赖；app 侧 JsExtensions bridge 继续通过原包名访问，JVM 类型保持一致。未运行 Gradle/Java compile/App tests、CI 或 APK。

## 1304 — Move pinned StrResponse into the model/runtime module

将固定上游 io.legado.app.help.http.StrResponse 按原包名迁入 :legado-model-runtime；新增 OkHttp 5.4.0 API 依赖以保留 raw Response、Headers、ResponseBody 与 constructors 的真实类型。app 的 RhinoStrResponseAdapter 继续通过原包名使用该类，JVM 可见类型不变，模块不依赖 :app。此项为后续 JsExtensions 接口和真实 BaseSource 模型闭合 StrResponse 类型依赖；未运行 Gradle/App tests、CI 或 APK。

## 1303 — Move BaseBook and rule-variable contract behind a model host interface

将 RuleDataInterface、BaseBook 与 splitNotBlank 按原包名迁入 :legado-model-runtime；新增无 app 依赖的 RuleBigDataStore/Provider host contract。app 的 RuleBigDataHelp 实现该接口，并在 install(context) 时注册；BaseBook 不再直接 import app 帮助类。保留原 10,000 字符阈值、变量 map/JSON 同步与文件路径实现。现有 Android 回归源码继续覆盖 BaseBook 大变量读写/删除，但未运行。BaseSource、Book/BookChapter/BookSource 与 BatchContentContext 仍未迁入；未运行 Gradle/KSP/App tests、CI 或 APK。

## 1302 — Extract the pinned model-only foundation into a no-app-dependency module

创建 Android library :legado-model-runtime，按原包名迁入 AppPattern、BookSourceType、BookType、PageAnim、六类 BookSource rule models、RowUi/FlexChildStyle、LoginUiV2、NoStackTraceException/RegexTimeoutException 与 GsonExtensions；:app 改为依赖该模块。模块只依赖 AndroidX annotation/Room、Flexbox 与 Gson，不反向依赖 :app；保留现有 Room projection entities 为唯一 table owners。此项只建立模型模块边界，不宣称 BaseSource/BookSource/Book/BookChapter、BatchContentContext 或 JsSourceEngine 已迁入/实现。未运行 Gradle/KSP/App tests、CI 或 APK。

## 1301 — Match non-null JsExtensions helper parameters

固定上游 JsExtensions.ajax(url: Any) 与 htmlFormat(String[, String]) 使用非空 Kotlin 参数；本地 bridge 此前接受 null，并把 null ajax URL 转成字符串或把 null HTML 当空串处理。现收窄为固定上游非空参数合同，保留有效输入的既有行为；新增反射回归确认 null 调用触发 Kotlin 参数检查。未运行 Gradle/App tests、CI 或 APK。

## 1300 — Restore Jsoup Response.streamParser() over the source snapshot

固定上游 java.get/head/post 返回的 Jsoup Connection.Response 支持 streamParser()；本地 RhinoJsoupConnectionResponse 此前对该方法直接抛 UnsupportedOperationException，导致使用 Jsoup 流式 DOM API 的书源失败。现基于已由 SourceHttpGateway 获取并缓冲的 response body，创建 HTML StreamParser 并使用 response URL 作为 base URI，不绕过来源 HTTP transport、不发起第二次请求。新增回归验证 StreamParser.complete() 能读取原响应文档。未运行 Gradle/App tests、CI 或 APK。

## 1299 — Match SharedJsScope jsLib JSON-map coercion and iteration order

固定上游 `SharedJsScope.parseJsLibMap()` 使用 `GSON.fromJson<Map<String,String>>`：Gson 默认 `LinkedTreeMap` 按 key 排序，注册的 `StringJsonDeserializer` 将 object/array 值转为 JSON 文本、null 保留为 null；随后只执行 `String?.isAbsUrl()==true` 的项。本地此前用 `JsonObject.entrySet().associate` 保留 JSON 文本顺序，并对 object/array 调用 `asString()` 使整张 map 解析失败，退化为把 JSON 当 inline JS 执行。现改为 sortedMap、primitive 字符串化、object/array JSON 字符串化和 nullable URL 判定；null 与非 URL 值按上游跳过。新增回归覆盖 key 顺序及 nested/null value 忽略。未运行 Gradle/App tests、CI 或 APK。

## 1298 — Match malformed stored login-info fallback semantics

固定上游 `BaseSource.getStoredLoginInfoMap()` 在登录信息 JSON 已存在但解析失败时返回空 MutableMap，随后直接结束 `getLoginInfoMap()`；不会回退重新执行 legacy RowUi 默认值脚本。本地 `RhinoSourceLoginExtensions.getLoginInfoMap()` 此前在解析失败后继续调用 initializer，可能覆盖/重写用户已有的损坏原始登录信息并呈现默认值。现改为“stored raw 存在即返回解析结果或空 map”，不修改原始存储；新增回归验证 initializer 不执行且原始 malformed JSON 保留。测试源码未运行；未启动 CI/APK。
## 1297 — Align nullable Java-helper contracts with pinned JsExtensions

固定上游 JsExtensions 的 base64Decode(String?) 接受 nullable 输入；hexDecodeToString、hexEncodeToString 与 timeFormatUTC 声明 nullable 返回。本地 bridge 此前收窄了这些 Kotlin nullability contracts。现恢复 nullable 参数/返回声明，null Base64 输入按空输入解码；JVM descriptor 不变。新增 JVM 回归覆盖 null Base64、hex helper 与 UTC formatter。未运行 Gradle/App tests、CI 或 APK；真实 getSource(): BaseSource?、getBatchContext(): BatchContentContext? 和模型/宿主依赖闭包仍未解决。

## 1296 — Match the pinned cacheContent missing-batch exception

固定上游 `JsExtensions.cacheContent()` 在 `getBatchContext()` 为空时抛出 `NoStackTraceException("java.cacheContent 只能在批量正文规则中调用")`。本地桥此前抛通用 `IllegalStateException` 且消息不同。现使用已移植的真实 `io.legado.app.exception.NoStackTraceException` 并对齐消息；新增直接桥回归核对异常类型与消息。该修复只对齐非批量调用错误，不实现第五阶段批量正文行为；测试源码未运行，未启动 CI/APK。
## 1295 — Preserve BaseSource dynamic-header error logging

固定上游 `BaseSource.getHeaderMap()` 对动态 header JS 的非取消异常调用 `AppLog.put("执行请求头规则出错", error)`，随后继续构造默认 UA/登录头；取消异常仍传播。本地 `evaluateBaseSourceHeaderRules()` 此前只吞异常并返回空 map，丢失诊断。现对非取消异常通过当前 source Java host 的 `log` 能力记录错误消息与堆栈，再按上游继续使用空动态 header；新增 Rhino connect 回归验证请求继续执行且日志包含原始异常。源码/测试已提交，未运行 Gradle/App tests、CI 或 APK。
## 1294 — Preserve legacy Login UI RowUi default insertion order

固定上游 `BaseSource.getLoginInfoMap()` 对静态/动态 RowUi 列表使用 `associate`，首次生成的 MutableMap 保留表单行顺序；此前本地 `evaluateLegacyLoginUiDefaults()` 使用 `sortedMapOf`，会按字段名排序，首次读取时改变来源表单字段顺序。现改为 `linkedMapOf`，空/非法配置也返回空 linked map；已添加 Rhino 回归，使用 zeta→alpha 行序验证 `keySet()` 顺序。后续已持久化 JSON 再读取仍沿用 Gson map adapter 的 key-order 语义，不改变存储格式。源码与测试已提交；未运行 Gradle/App tests、CI 或 APK。
## 1293 — Inventory the pinned JsExtensions surface against the current bridge

按固定上游 `JsExtensions.kt`（1390 行、121 个公开/私有函数声明）与本地 `RhinoSafeSourceJavaExtensions.kt`（1416 行、236 个函数声明）做函数名/重载数量静态盘点：本地桥包含全部上游函数名，但不能据此判定 ABI 或行为相等。当前重载数量不同的公开入口包括 `ajax`、`ajaxAll`、`ajaxTestAll`、`connect`、`get`、`timeFormat`、`timeFormatUTC`；需逐项对照参数 JVM 类型、可空性、返回类型、默认参数生成的 JVM overload、Rhino 可见性与异常/取消语义。更根本的对象身份差异仍未解决：上游 `BaseSource` 实现 `JsExtensions`，`java/source/sourceApi` 分别按 BaseSource/BookSource 生命周期绑定；本地桥 `getSource()` 返回自身，sourceApi 仍是桥对象，尚非真实 `BaseSource` / `BookSource`。`getBatchContext(): Any?` 也仍不符合真实 `BatchContentContext?` ABI。生产宿主中 WebView、browser verification、video、reader refresh/config/theme config、verification-code 等 capability 仍未接入，保持 fail-closed；不可把接口方法齐全或函数名覆盖当成完整兼容。此次仅静态盘点，未改生产代码，未运行 Gradle/测试/CI/APK。
## 1292 — Reconcile the current Phase 3 navigation with completed image work

复核当前 main 与快速入口的上下文后，发现快速入口末尾“唯一下一步”仍保留 1247 时的旧状态，将 Glide loader/cache/动图/lifecycle 标为缺失，与 1253、1259、1260 及当前 1291 状态冲突。现将该段修正为：图片请求、coverDecodeJs、Glide loader/cache/动图/lifecycle 与 loadOnlyWifi 已有实现登记；不再重复列为缺口。第三阶段当前真实阻塞仍是固定上游真实 BaseSource/BookSource/Book/BookChapter 类型及其服务依赖闭包、真实 source identity 与纯 JS JsSourceEngine 生命周期、剩余生产宿主能力和逐项 ABI/行为差异。仅修正文档导航，不代表代码差异已补齐；未运行 Gradle/测试/CI/APK。
## 1291 — Decide the single Room owner for upstream runtime models

明确采用 `docs/audits/legado-model-runtime-boundary.md`：现有 LegadoCoreDatabase 与 projection entities 继续作为唯一 Room table owners；上游真实 BookSource/Book/BookChapter 可以保留原 `@Entity` 元数据，但不得同时注册；未知字段继续由原子 raw JSON extension rows 保留。模型/runtime 模块不得反向依赖 app，Android 服务经宿主接口注入；不使用 `Any?`/marker stub，BatchContentContext 行为仍按第五阶段顺序。该决策不改数据库 schema/版本/迁移，也未实现模型模块或运行测试。

## 1290 — Re-audit the remaining real model dependency closure

复核 1287–1289 后，RowUi/FlexChildStyle、LoginUiV2、NoStackTraceException/RegexTimeoutException 已按固定上游包名加入；GsonExtensions、splitNotBlank、六类规则模型、AppPattern/BookSourceType/BookType/PageAnim、BaseBook/RuleDataInterface 与 RuleBigDataHelp 也已存在。当前不能安全地直接复制 BaseSource/Book/BookChapter：

- `BaseSource` 仍直接依赖真实 `JsExtensions`、`CacheManager`、`ConcurrentRateLimiter`、`AppConfig`、`CookieStore`、`SharedJsScope`、`JsSourceEngine`、`AppConst`/`AppLog`、来源共享作用域 helpers 与 `isMainThread`；其中 `JsExtensions` 的 `getSource(): BaseSource?` 和 `getBatchContext(): BatchContentContext?` 类型必须保持真实。第五阶段 `BatchContentContext` 行为继续延后，不用 `Any?` 或占位类型替代。
- `Book` 仍依赖 `appDb`、`BookHelp`、`ContentProcessor`、`ReadBookConfig`、`ReadBook`、`AppConfig`、`NetworkUtils` 与本地/EPUB/图片书籍 helpers。
- `BookChapter` 仍依赖 `appDb`、`AnalyzeUrl`、`AppConfig`、`ChineseUtils`、`MD5Utils`、`NetworkUtils`、`replace`、`toastOnUi` 与 `AppLog`。
- 当前 Room 已注册 `LegadoBookSourceEntity` / `LegadoBookEntity` / `LegadoBookChapterEntity` projection owners，表名与上游实体相同；不得同时注册上游 `@Entity`，必须先确定单一实体 owner、映射边界与 schema/migration 保留策略。

结论：下一步先设计并落地真实 Android 模型/宿主服务依赖边界及 Room 单一 owner，再逐类移入上游实体和方法；不做 signature-only stub、假 BaseSource、缩减 DTO 冒充或整包复制。纯 JS JsSourceEngine 继续等待真实 BookSource/BaseSource 与 SharedJsScope 接通。仅静态依赖审查；未运行 Gradle/测试/CI/APK。

## 1289 — Add pinned source exception types

按固定上游加入 `NoStackTraceException` 与 `RegexTimeoutException`，保留无堆栈异常的 fillInStackTrace 行为及正则超时异常继承关系，供真实 BaseSource/BookChapter 类型依赖使用。新增 JVM 回归源码，未运行 Gradle/测试/CI/APK。


## 1288 — Add pinned LoginUiV2 parser model

按固定上游加入 `io.legado.app.model.login.LoginUiV2`，保留版本识别、RowUi 校验、重复 key/action 拒绝、action result shape 校验、未知字段保留和 render/session/stored 优先级。新增 JVM 回归源码，未运行 Gradle/测试/CI/APK。

## 1287 — Add pinned Login UI row model dependencies

固定上游 `RowUi` 直接依赖 `FlexChildStyle`；现按原包名加入两项真实模型，保留字段默认值、`RowUi.equals/hashCode` 仅比较 name/type/action/default 的语义、style fallback 和 alignSelf 映射。加入固定上游 Flexbox 3.0.0 依赖，并新增 JVM 回归覆盖 identity 与样式默认/映射。该项补齐 `BaseSource` 的 RowUi 编译依赖，不代表 BaseSource/JsExtensions 依赖闭包已完成。未运行 Gradle/测试/CI/APK。

## 1286 — Add pinned PageAnim type used by the Book model

按固定上游加入 `io.legado.app.constant.PageAnim` 原始 IntDef 类型与五种动画 ID，作为真实 `Book` 模型字段依赖，不以数字散落或本地枚举替代。新增 JVM 常量回归；未运行 Gradle/测试/CI/APK。

## 1285 — Complete Book/RSS big-variable presence and round-trip helpers

扩展 1284 的文件宿主适配器，补齐固定上游 `RuleBigDataHelp.hasBookVariable` 的存在性语义，并为已实现的 RSS origin/link/key 路径增加读写删除回归。测试同时核对 book big-variable 存在/删除、chapter/danmaku 路径、RSS 变量读回与删除。此处仍不实现会删除用户数据的 `clearInvalid` orphan cleanup；未运行 instrumentation/Gradle/CI/APK。

## 1284 — Add BaseBook and the Book/Chapter large-variable host store

按固定上游加入真实 `BaseBook` 接口，补齐其 `RuleDataInterface` / `GSON` / `splitNotBlank` 依赖。新增 Android `RuleBigDataHelp` host store，按 `externalFiles/ruleData/book/<md5BookUrl>/<md5Key>.txt` 与章节子目录保存/读取/删除大变量，并支持 danmaku 文件定位；`BadcatReadingEngineFactory.create()` 初始化该 store。该实现明确只覆盖 Book/BaseBook/BookChapter 变量路径，DB orphan cleanup 与 RSS owner cleanup 仍未闭合。新增 instrumentation 回归覆盖 book/chapter 变量、删除、danmaku 路径及 BaseBook 10,000 字符大变量路径。未运行 Gradle/Instrumentation/CI/APK。

## 1283 — Add pinned source rule models and Gson runtime

固定上游 BookSource 的六类规则模型（BookInfoRule/ContentRule/ExploreRule/ReviewRule/SearchRule/TocRule）依赖 Parcelable、INITIAL_GSON/GSON 与 splitNotBlank。现按 pinned revision 加入六个真实规则模型、GsonExtensions、精确的 splitNotBlank overload，并启用 Kotlin Parcelize plugin；没有用 JSON DTO 替代规则类。新增 JVM 回归覆盖六类模型解码/序列化、GSON 注册和 split 语义。当前仅源码变更，未运行 Gradle/KSP/测试；不启动 CI/APK。

## 1282 — Add pinned source/book type constants and AppPattern

为后续真实 `BookSource` / `Book` 类型建立固定上游直接依赖，按 pinned revision 加入完整 `AppPattern`、`BookSourceType` 与 `BookType` 源文件，保留原包名、IntDef 位标志、正则与分组分隔符；没有以本地简化常量代替。新增 JVM 回归覆盖来源类型值、书籍位标志、分组分隔符及 JS 规则模式。测试源码未编译/运行；不启动 CI/APK。

## 1281 — Add the pinned RuleDataInterface model dependency

第三阶段真实模型依赖闭包中的 `RuleDataInterface` 是固定上游 Book / BookChapter 的直接接口依赖；其阈值和返回语义不可由简化 DTO 替代。现按 pinned `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` 加入真实包名接口：小于 10,000 字符保留在 variableMap，达到阈值的值交由 big-variable owner，null 删除并按原有 map-key existence 返回。新增 JVM 回归覆盖 9,999/10,000 边界、大值替换、null 删除。尚未 Gradle 编译/运行；未启动 CI/APK。

## 1280 — Route BaseSource.put through the same source-key namespace as get

Pinned BaseSource.put(key, value) stores under `v_${getKey()}_${key}`, returns the original value, and has no local 256-character key or 16 KiB value ceiling. The local Rhino bridge exposed `java.put` by delegating to the unrelated raw `putString` store, while `java.get` read the BaseSource-prefixed namespace; this made put/get asymmetric and imposed extra limits. Now `put` delegates to the active BaseSource-compatible source context, matching the existing get path and upstream key namespace. Added Rhino regression using a 257-character key and 16,385-character value. Test source added; no Gradle/App tests, CI or APK run.

## 1279 — Remove non-upstream 2 MiB ceilings from Java-compatible byte helpers

固定上游 Java/crypto helper 对 UTF-8 byte conversion、byte-range copy 和 AES Cipher 输入/输出没有本地 2 MiB 上限。此前本地 JavaImporter compatibility shim 在 utf8Encode/utf8Decode/copyByteRange/aesCrypt 处额外拒绝更大 payload，导致合法大书源数据失败。现仅移除这些非上游 size checks；AES key/IV/mode 校验及 caller/runtime cancellation 保持不变。新增真实 Rhino 2 MiB + 1 byte 回归，覆盖 encode、decode、range copy 和 AES encrypt。测试源码已添加，未运行 Gradle/App tests；不启动 CI/APK。

## 1278 — Declare Unit return types for fail-closed host callbacks

静态 Kotlin ABI 审查发现 RhinoSourceHostCapabilities 中 11 个以表达式体直接 throw 的无返回类型声明会推断为 Nothing；公开 Nothing 返回类型需要显式声明，且 production host 的 Unit override 不满足 Nothing override。现为 refreshExplore/refreshBookInfo/refreshBookToc/refreshContent、两个 openVideoPlayer overload、startBrowser、toast/longToast、openUrl、showBrowser 明确声明 Unit，保持未接线时仍抛 UnsupportedOperationException 的 fail-closed 行为，并使 1276 的 production refreshExplore Unit no-op 与接口签名一致。未运行 Gradle/CI；本地最小 Kotlin 语义检查确认原签名会拒绝 Unit override。

## 1277 — Map getThemeMode to the supported Badcat appearance modes

固定上游 JsExtensions.getThemeMode() 返回 AppConfig.themeMode 的字符串枚举（0 系统、1 亮色、2 暗色、3 墨水屏）。当前 Badcat 外观设置只提供显式 light/dark 两种模式，生产 host 此前未实现而抛 UnsupportedOperationException。现从既有 badcat_appearance/appearance_mode 读取配置，light 映射为 "1"、dark 映射为 "2"；不伪造系统/墨水屏模式，也不改动用户现有偏好。新增 Android instrumentation 回归源码，未编译/运行。

## 1276 — Match refreshExplore when no Explore-kind cache is present

固定上游 BaseSource.refreshExplore() 在后台线程清理 BookSource 的 Explore-kind cache。当前 Badcat SourceExploreService 不实现 Explore-kind 缓存，因此不存在可失效的数据；但 production SharedPreferencesRhinoSourceHostCapabilities 此前继承默认 UnsupportedOperationException，导致来源脚本调用 source.refreshExplore() 失败。现 production host 明确实现成功 no-op；SourceLoginSession 原有主线程拒绝仍负责保持上游线程约束，接口默认实现继续 fail-closed，避免未接线 host 伪装成功。新增 Android instrumentation 回归验证 production host 调用不抛错。未编译/运行；不启动第一层验证或第二层验收。

## 1275 — Reserve legado/yuedu import schemes case-insensitively

固定上游在线导入 URI 的 scheme 解析按 URI 语义不区分大小写；1274 为匹配 openUrl 的宽 URI 接受范围，将 legado/yuedu 留给已识别的导入分派，但 isSupported() 之前直接比较原始 scheme。大写或混合大小写的 LEGADO://import/rssSource、YueDu://import/theme 会绕过保留检查并进入 ACTION_VIEW，而不是对未实现的导入类型 fail-closed。现将 URI scheme 规范化为小写后再执行保留判断；新增大写/混合大小写回归，已有已知 bookSource/replaceRule 导入分派保持不变。测试源码未运行；不启动 CI/APK。

## 1274 — Match pinned openUrl URI acceptance after explicit confirmation

固定上游 JsExtensions.openUrl() 仅限制 URL 字符串长度小于 64 KiB，随后交给 OpenUrlConfirmDialog；用户确认后直接构造 ACTION_VIEW Intent，不额外限制 HTTP(S)、userinfo 或 URI scheme。Badcat 先前只允许无凭据 HTTP(S)，会拒绝 mailto/file/其他应用深链。现将 scheme allowlist 改为上游长度门槛，保留 legado/yuedu 的已知导入 URI 专用分派，未实现的其他导入类别仍 fail-closed；通用 URI 均先显示确认页再交给 ACTION_VIEW，Intent/handler 异常按上游捕获。新增多 scheme、userinfo、relative URI、未支持导入 scheme 和 64 KiB 边界回归源码。未编译/运行；不启动 CI/APK。

## 1273 — Avoid evaluating Login UI v2 mainJs twice

固定上游 BaseSource.evalLoginUiV2() 将 getLoginJs()（纯 JS BookSource 时为 mainJs）与 loginUi(...) 拼成一个脚本，在同一新 scope 内只执行一次。Badcat Login UI v2 service 同样传入了 mainJs + loginUi 调用，但 RhinoSourceScriptRuntime.evaluate() 又先独立执行 mainJs，导致顶层 const/let 重复声明，纯 JS 来源登录表单渲染失败。现识别调用脚本已以内嵌 mainJs 开头的情况，跳过额外预执行，仍在同一新 scope 中执行完整组合脚本；其他 source-rule Runtime 调用仍按既有 mainJs 初始化路径处理。新增真实 Rhino + Login UI v2 回归，使用顶层 const 捕获重复执行。未编译/运行；不启动 CI/APK。

## 1272 — Preserve AnalyzeUrl initialization errors in connect status mapping

固定上游 JsExtensions.connect() 先构造 AnalyzeUrl，再仅将 getStrResponse() 请求执行阶段包入 runCatching；URL @js、{{...}}、URL-option js、URL/参数初始化失败必须向调用脚本传播，不能伪装成合成 HTTP 200/OK。此前 RhinoSourceScriptRuntime 将 SourceHttpGateway 的所有非取消失败都转换成 200/OK StrResponse，混淆了初始化失败与请求/正文阶段失败。现对 URL 初始化阶段的 Gateway failures 加 AnalyzeUrlInitializationException 标记，保留原错误码/消息和底层 cause；参数编码异常继续保留原类型。connect host 只对初始化标记及参数编码失败重新抛出，网络、请求构造、响应读取和 bodyJs 执行失败仍按上游返回合成 StrResponse。新增 Gateway 与 Rhino runtime 回归源码。未编译/运行；不启动 CI/APK。

## 1271 — Apply Jsoup helper timeout to connect and read phases

固定上游 JsExtensions.get/head/post 使用 Jsoup Connection.timeout(timeout ?: 30000)，该 timeout 同时约束连接建立与响应读取。Badcat 之前只把 30 秒写入 OkHttp readTimeout，connectTimeout 仍为默认 15 秒，慢连接可能比上游更早失败。现为 SourceHttpRequest 增加独立可选 connectTimeoutMillis（追加字段以保持既有构造器位置兼容），Jsoup 专用请求同时设置 connect/read timeout；普通 AnalyzeUrl 请求不变。新增 request factory 与 OkHttp client 配置断言。未编译/运行；不启动 CI/APK。

## 1270 — Restore online replacement-rule import URI flow

固定上游 `OnLineImportActivity` 支持 `legado://import/replaceRule?src=...` 与旧式 `yuedu://replace/importonline?src=...`。本地已具备 `FileReplaceRuleCatalog` 与 LegadoReplaceRuleCodec，但在线导入 URI 此前被拒绝。现扩展 `SourceExternalUrlPolicy` 解析两种 URI，仍只接受安全 HTTP(S) src；Android VIEW/BROWSABLE intent filter 接收 legado/yuedu 外部深链，用户在 SourceOpenUrlConfirmActivity 明确确认“导入在线替换规则”后，进入 ReplaceRuleActivity，在 IO worker 下载 JSON（15s connect/read timeout、自动 HTTP redirect、5MiB 上限），通过 codec 校验并按 ID 合并入 AtomicFile 本地规则库。新增 current/legacy URI policy 回归源码，未编译/运行。

**边界：** 仅补齐书源与正文替换规则两种在线导入；RSS/highlight/theme/httpTTS/txtToc/dict/autoTask/readConfig/bookshelf 等上游导入类别尚未实现。

## 1269 — Populate StrResponse callTime from HTTP elapsed duration

固定上游 `StrResponse.callTime` 表示本次请求耗时；本地 OkHttpSourceRequestClient 此前始终保留 SourceHttpResponse 默认 `0`，导致 java.ajaxAll/ajaxTestAll/connect 的 StrResponse timing 字段失真。现围绕 `awaitResponseWithRetry` 记录 `System.nanoTime()`，将包含网络等待、响应体读取和 retry 的总耗时毫秒写入 `SourceHttpResponse.callTime`；data URI 无网络路径仍为 0。新增延迟 HTTP server 回归验证 callTime 包含响应等待，未编译/运行。

## 1268 — Apply static AnalyzeUrl URL options in batch Java helpers

batch ajaxAll/ajaxTestAll 的 direct request factory 此前只把原始 URL 交给 SourceRequestFactory，未解析 AnalyzeUrl URL-option JSON。现新增 `createBatchAnalyzeUrlRequest`：先用固定版 `LegadoUrlResolver` 解析，再用 `SourceRequestFactory.create(source, resolved)` 构造请求，保留 URL-option method/headers/body/timeout/followRedirects/retry/charset/type/origin/serverID/dnsIp 与 source/login header 层；ajaxTestAll 的显式 callTimeout 覆盖 URL-option timeout。URL-option `js/bodyJs/webJs` 与 webView 仍明确 fail-closed，不静默忽略或当作普通 HTTP。新增静态 options、timeout 覆盖和动态 JS 拒绝回归源码，未编译/运行。

## 1267 — Preserve literal plus signs in Legado online-import query values

固定上游 OnLineImportActivity 使用 Android Uri.getQueryParameter("src")，其 percent-decoding 不会把未转义的加号改为空格。本地 1266 使用 java.net.URLDecoder 的表单解码语义，会破坏含加号的嵌套 token/query URL。现对 query component 的加号先转义再 percent-decode，保留上游 URI 语义；新增书源导入链接 token=a+b 回归源码。未编译/运行。

## 1266 — Restore pinned Legado book-source online-import links

固定上游 `OnLineImportActivity` 接受 `legado://` / `yuedu://` 在线导入 URI，书源导入路径为 `/bookSource?src={url}`，旧式 `/importonline` host=`booksource` 也进入书源导入。此前 1262 的外链 host 仅允许 HTTP(S)，将合法书源导入 URI 一并拒绝。现识别上述两种书源导入格式，严格校验 src 必须为无凭据的 HTTP(S) URL；经用户确认后打开现有 SourceCatalogActivity 并复用既有 5 MiB、重定向与 JSON 导入流程。其他上游导入类别（RSS/替换规则/主题等）仍未在本 App 实现，继续拒绝，不伪装成功。新增纯 JVM URI 解析与拒绝用例；未编译/运行。

## 1265 — Preserve source and saved-login headers in batch AnalyzeUrl helpers

`ajaxAll` 的 production request factory 此前使用 `headerMapOverride=true` + 空 headers，导致源头 header 与已保存 login header 被抑制；固定上游 `AnalyzeUrl(url, source)` 不传 headerMapF override，应保留 BaseSource header/login header 层。现 normal 与 skipRateLimit 的 `sourceHttpRequest` 均使用 `headerMapOverride=false`，与 `ajaxTestAll` 保持一致；显式 `java.connect(headerMapF)` 仍保留 override 行为。新增 SourceRequestFactory 回归验证 source headers、default UA layering 与 login-header eligibility 不被清空；未编译/运行。

## 1264 — Place batch limiter admission after request construction

1263 已恢复 skipRateLimit bypass，但 1258 的 limiter callback 位于 transport bridge 外层，在 SourceRequestFactory 构造请求前 admission；这与 SourceHttpGateway 的请求阶段顺序不一致。现移除 bridge-level admission callback，将正常 ajaxAll/ajaxTestAll 的 `requestRateLimiter.acquire(source.id, source.concurrentRate)` 移到 production factory：先完成 URL resolve 与 SourceRequestFactory.create，成功后再 admission，随后执行 transport；两个 skipRateLimit callback 使用同样的 request construction/transport，但不 admission。回归源码将 limiter计数放入正常 request callback，bypass callback不计数；未编译/运行。

## 1263 — Restore ajaxAll/ajaxTestAll skipRateLimit overloads

固定上游暴露 `ajaxAll(urls, skipRateLimit)` 与 `ajaxTestAll(urls, timeout, skipRateLimit)`。本地此前把 `true` 委托给未接线 host capability 并 fail-closed。现增加独立 skip-rate transport callback，仍经同一个 `RhinoSyncHttpBridge` 与同一 source transport，但只跳过 source limiter；`ajaxTestAll` 保留显式 timeout。新增 21 URL 两种 bypass overload 回归，断言正常 limiter admission 数不增加、timeout 参数仍传递；未编译/运行。

**仍未闭合：** skipRateLimit 仅绕过限流，不代表已完成 AnalyzeUrl URL-option js/bodyJs、完整 header/Cookie/proxy、StrResponse callTime/error 等语义；nested `java.ajax` 仍受 PoC-3 §21.6 gates 限制。

## 1262 — Implement confirmed external HTTP(S) openUrl host behavior

固定上游 `JsExtensions.openUrl(url, mimeType)` 会请求宿主打开外部链接；本地此前 fail-closed。现由 production host capabilities 启动 `SourceOpenUrlConfirmActivity`，先展示目标 URL 并要求用户确认，再按 MIME type 调用 ACTION_VIEW；仅允许 http/https，javascript/file/其他 scheme 拒绝，避免导入书源直接触发任意 URI handler。新增纯 JVM scheme allowlist 回归源码，未编译/运行。

**边界：** 不支持上游可能允许的非 HTTP(S) scheme；外部浏览器/系统 handler 由 Android 选择，尚未实现上游浏览器 Activity 与内部 WebView host。

## 1261 — Restore the bounded source debug-log buffer

固定上游 AppLog 保留最近 100 条日志；本地此前只有 Android Log sink，没有可供运行时/调试界面读取的列表。现新增线程安全的 `LegadoSourceLogBuffer`，保留最近 100 条并按插入顺序提供 snapshot/clear；source host log 与净化替换 `RegexJsExtensions.log` 都写入该 buffer，同时继续写 Android Log。新增 105 条滚动保留与顺序回归源码，未编译/运行。

## 1260 — Restore loadOnlyWifi source-cover request option

固定上游 Glide `loadOnlyWifi` 是请求级 Option，AppConfig.loadCoverOnlyWifi 提供持久偏好；非 Wi-Fi 时 DataFetcher 在发请求前失败，不把该状态加入 failed-URL 集合。现为 SourceCoverModelLoader 增加同名 Option，SourceCoverDataFetcher 在 transport 前检查 Wi-Fi；SharedPreferencesSourceHttpSettings 保存 loadCoverOnlyWifi，BookCoverLoader 按设置应用 RequestOptions，ReaderSettingsActivity 增加开关，Manifest 声明 ACCESS_NETWORK_STATE。新增非 Wi-Fi 不触发 ReadingEngine 与偏好持久化 instrumentation 回归源码，未编译/运行。

## 1259 — Include source identity in the cover disk-cache key

Glide ModelLoader 的 disk-cache ObjectKey 改为 sourceId + URL 复合键，避免相同 URL 在不同书源 headers/Cookie 下复用错误图片。内存模型 identity 原已包含 sourceId；failed-URL 集合仍按 URL 保持 pinned 上游语义。新增同 URL 双书源 instrumentation 回归，未编译/运行。

## 1258 — Apply source-rate admission to normal ajaxAll/ajaxTestAll requests

固定上游 `ajaxAll/ajaxTestAll` 对每个 URL 构造 AnalyzeUrl，并在请求阶段进入同一个 source-keyed `ConcurrentRateLimiter`；本地 1248 虽恢复了并发/顺序/timeout，但其直接 `httpRequest` / `httpRequestWithTimeout` 路径未经过来源限流。现新增 runtime suspend rate-admission callback，在 `RhinoSyncHttpBridge` 的 child IO coroutine 内、transport 前调用；reading engine factory 注入与 SourceHttpGateway 相同的 `requestRateLimiter` 实例。21 URL 的 ajaxAll 与 21 URL 的 ajaxTestAll 回归现在断言共 42 次 source admission。未编译/运行。

**仍未闭合：** 普通 batch request 仍是直接 request helper，不是完整 AnalyzeUrl（URL-option js/bodyJs、动态 headers、完整 Cookie/header policy 等）；`skipRateLimit=true` overload 仍 fail-closed host capability。PoC-3 nested `java.ajax` 的生产 wiring/gates 不变。

## 1257 — Match Glide failed-URL caching boundaries

固定上游 OkHttpStreamFetcher 只把非成功 HTTP 响应和图片二次解密失败/空流加入 failed-URL 集合；普通网络 IOException 不缓存，后续请求仍可重试。当前 SourceCoverDataFetcher 曾把所有异常（包括临时网络/本地文件 I/O）永久加入集合，且 SourceReadingEngine 把 HTTP 状态失败与网络异常都折叠成 NETWORK。现增加 SourceCoverHttpStatusException 保留 HTTP 状态来源；Glide 只缓存 PARSE、明确 HTTP 状态失败和空封面，普通异常不缓存。新增 HTTP 404 分类及临时网络重试回归源码，未编译/运行。


## 1255 — Implement the non-navigation Android toast host methods

固定上游 `JsExtensions.toast/longToast` 使用主线程 Toast 展示消息。本地 host capabilities 此前默认 fail-closed；现由 production `SharedPreferencesRhinoSourceHostCapabilities` 将短/长 Toast 投递到 main looper，并用 Android Log 作为 source log sink。该 host 已注入 reading engine、catalog、login UI roots。UI 导航、WebView、browser、captcha、video 和 reader config 仍 fail-closed；日志仍未接入上游 AppLog 的 100 条内存列表/EventBus/debug preference。源码未编译/运行。

## 1254 — Restore deprecated hex downloadFile URL-option type semantics

固定上游 `JsExtensions.downloadFile(content, url)` 从 `AnalyzeUrl(url, source).type` 读取 URL-option 类型；类型为空返回空字符串，否则以 URL 的 MD5-16 文件名和该 type 扩展名写入 app cache，hex payload 使用 Hutool HexUtil 解码。此前本地直接委托一个未接线 host capability，所有调用 fail-closed。现由 Rhino runtime 使用当前 source/baseUrl 调用固定版 `LegadoUrlResolver` 解析 URL-option type；type 存在时用同一 Hutool 兼容 hex decoder 写入 SourceScriptLocalFileStore，并返回相同格式的 cache-relative path；无 type 返回空字符串，不发网络请求。新增 URL-option type / hex payload / missing-type 回归源码，未编译/运行。

**边界：** 仅恢复已解析 URL-option type 的同步 helper；URL-option 动态 JS 修改 type 的完整 AnalyzeUrl 构造/执行语义仍需另行核对。

## 1253 — Route source-aware covers through the pinned Glide pipeline

固定上游使用 Glide 5.0.7、自定义 OkHttp InputStream fetcher、Glide lifecycle 和缓存；本地之前使用临时文件 + BitmapFactory 手工解码，缺少 Glide request lifecycle、memory/disk cache 和动图解码。现引入 pinned Glide 5.0.7/KSP，注册 SourceCoverModel → File ModelLoader；fetcher 在 Dispatchers.IO 调用既有 ReadingEngine.fetchCoverImage（仍走 sourceId/AnalyzeUrl/Cookie/coverDecodeJs），将响应流写入临时文件，交给 Glide 标准 File 解码/缓存。Glide.with(ImageView) 管理 view 重用与 lifecycle，取消 job 并清理临时文件；默认 1GB disk cache。新增 Android instrumentation 测试，从 fake ReadingEngine 流式返回 1×1 PNG 并验证注册 loader 能解码；另覆盖 clear request 取消 transport。源码/测试未编译运行。

**仍未完全对齐：** 当前只接入封面路径；未实现上游 loadOnlyWifi Option 和 manga 专用 client/解码路径。封面路径已按 coverDecodeJs 是否为空实现 `ImageUtils.skipDecode(source, isCover=true)` 等价分支；当前产品未提供漫画阅读流程，manga 分支暂不纳入小说阅读路径。

## 1252 — Use the configured host threadCount for batch Java helpers

固定上游 `AppConfig.threadCount` 的默认值为 32，并允许通过偏好配置调整。1248 已移除 URL 数量/4-worker 限制，但 production runtime 此前仍只使用硬编码默认值，未接入宿主配置；同时本地 `coerceAtLeast(1)` 会静默改写无效配置。现新增 `SharedPreferencesSourceHttpSettings.threadCount/setThreadCount`，默认 32；新增 `SharedPreferencesRhinoSourceHostCapabilities` 从该 host setting 读取 worker 数，并注入 reading engine、source catalog、login UI 三个生产 Rhino root；gateway factory 支持显式注入 host capability。批量执行器不再本地钳制值，保持配置值语义。新增 Android instrumentation 回归验证默认值与修改后 runtime host 读取一致；未编译/运行。

**边界：** 这是 Badcat 宿主对 pinned `threadCount` 的可配置映射，不是完整移植 Legado `AppConfig`/偏好设置页面；用户偏好 UI 尚未实现。PoC-3 nested `java.ajax` 的 §21.6 gates 和 NOT APPROVED 状态不变。

## 1251 — Match replacement rule debug-log payload

固定上游 `RegexJsExtensions.log(msg)` 将调试日志写为 `替换净化规则 {name} 输出: {msg}`，并返回原始 msg。本地 helper 此前只输出 `{name}: {msg}`。现对齐日志 payload 格式，保留 Android Log sink（项目没有 pinned AppLog 宿主）；新增 JS 返回值回归源码，未编译/运行。日志持久化/调试面板 sink 仍是宿主差异，不宣称完全等价。

## 1250 — Freeze the replacement-script Java helper ABI

`LegadoRegexJsExtensions` is the actual `java` object exposed to `@js:` replacement scripts; it is distinct from the source-rule `RhinoSafeSourceJavaExtensions`. The existing ABI inventory previously froze only the source-rule bridge and therefore did not protect the new replacement helper's JVM surface. Added `LegadoRegexJsExtensions` to `LegadoJavaHelperAbiInventoryTest` and froze all 36 public JVM method signatures in `legado-java-helper-abi.txt` (27 inherited `JsEncodeUtils` overloads plus RegexJsExtensions methods). Static upstream signature comparison confirms no missing method descriptors; ABI test remains uncompiled/unexecuted.

## 1249 — Match upstream batch fail-fast cancellation

固定上游 `mapAsync(AppConfig.threadCount)` 在任一请求抛错/取消时会取消同一批次其余子协程；本地此前用 `ExecutorService.invokeAll` 等待全部 Future 完成后才读取异常，单个请求失败时可能继续等待其它挂起请求。现改用 `ExecutorCompletionService` 按完成顺序收集并按原索引还原结果；首个请求异常/取消时立即 cancel(true) 所有兄弟 Future，外层线程中断也取消全部请求并恢复 interrupt 标志。新增一个请求失败后验证另一挂起请求 finally 被触发的回归源码；未编译/运行。

## 1248 — Restore upstream ajaxAll/ajaxTestAll batch size and concurrency

固定上游 `JsExtensions.ajaxAll/ajaxTestAll` 均通过 `mapAsync(AppConfig.threadCount)` 并发执行并保持输入顺序，默认 `AppConfig.threadCount=32`。本地此前把两者限制为最多 20 个 URL、最多 4 个 worker，且 `ajaxTestAll` 串行请求。现删除 URL 数量硬上限，统一使用宿主 `threadCount()`（默认 32，可由 host override）并发执行两种批量方法，保留输入顺序、显式 timeout、异常解包和线程中断传播。新增 21 URL 的 ajaxAll/ajaxTestAll 并发与顺序回归源码；未编译/运行。

**边界仍未闭合：** 当前默认 32 尚未读取固定上游 `AppConfig.threadCount` 的用户偏好；`skipRateLimit=true` 仍依赖未实现的 host capability；普通批量请求仍未完全复用 AnalyzeUrl/source limiter/header/cookie path。此记录只关闭 URL 数量、默认 worker 数和串行/并行差异，不启用 PoC-3 nested `java.ajax` URL-option `js/bodyJs` 生产路径；§21.6 gates 与 PoC-3 NOT APPROVED 状态不变。

## 1247 — Match pinned replacement JS timeout and cancellation behavior

固定上游 `ReplacePreview.applyRegex` 用 `DeadlineCharSequence` 限制正则扫描，并在每次匹配前检查 caller `coroutineContext.ensureActive()`；JS 分支直接调用 `RhinoScriptEngine.eval(script, bindings, coroutineContext)`，不在 JS eval 外另包 `withTimeout`，也不把 JS 超时映射成正则规则超时。本地此前将 `context.timeoutMillisecond` 再套一层 `withTimeout`，会在 JS 正常执行过程中提前中断，且把任务取消/JS 中断混同为可禁用规则的 timeout。现移除 JS eval 的墙钟 timeout 和空脚本拒绝，直接沿用调用方 coroutineContext 与 Rhino instruction observer；父 Job 取消原样传播，正则 deadline 仍由 `LegadoLiteralReplacement.DeadlineCharSequence` 在匹配阶段处理。回归改为验证 caller timeout 取消能中断 Rhino 且同一 session 可继续执行；删除错误的“JS 自身按 regex deadline 超时”测试。提交 `f8876df0`；未运行 Gradle/测试/CI/APK。


## 1246 — Preserve pinned Hutool digest and HMAC dispatch in replacement scripts

固定上游 `JsEncodeUtils.digestHex/digestBase64Str/HMacHex/HMacBase64` 分别委托 Hutool `DigestUtil` 与 `HMac`，支持其算法别名/Provider 分派。本地 `LegadoRegexJsExtensions` 此前自行使用 JCA `MessageDigest` / `Mac`，可能拒绝 Hutool 接受的算法名称或产生不同分派。现改为委托同一个已对齐 pinned ABI 的 `RhinoSafeSourceJavaExtensions` 实现，并将 md5 helper 也统一委托。新增 SHA-224/HmacSHA224 别名回归源码；未编译/运行。

## 1245 — Propagate caller cancellation through replacement Rhino

固定上游 `ReplacePreview.apply` 在 suspend coroutine 中执行 Regex 与 `RhinoScriptEngine.eval(script, bindings, coroutineContext)`；导航/任务取消会通过当前 Job 进入 Rhino instruction observer。此前本地 `LegadoJsReplacementSession.evaluate` 是同步 API，`RhinoLegadoJsReplacementEvaluator` 自建 `runBlocking`，无法接收读取流程的 parent Job。现将 session evaluation 改为 suspend，`LegadoLiteralReplacement.replaceSuspend` 贯穿调用链，`CatalogLegadoBookTextReplacement` 使用该 suspend 路径；Rhino 在 `Dispatchers.Default` 使用真实调用 coroutineContext，正确区分父任务取消与规则自身 deadline，并将 Rhino 包装的超时中断映射回规则 timeout。同步 `BookTextReplacement.replace` 保留 runBlocking 兼容入口。新增 parent cancellation 回归源码；未编译/运行。

## 1244 — Remove non-upstream replacement script and binding caps

固定上游替换预览 `ReplacePreview.apply` 以 `ReplaceRule.getValidTimeoutMillisecond()` 对完整正则替换过程执行 deadline/cancellation；传给 `RhinoScriptEngine.eval` 的 JS 脚本和 `result/book/chapter` bindings 没有额外字符数或规则名长度上限。此前本地 `RhinoLegadoJsReplacementEvaluator` 额外限制 JS 脚本 128 KiB、单个 binding 64 KiB、binding 总量 128 KiB、ruleName 256 字符，并把配置的剩余执行预算截断到 10 秒。现删除这些本地大小限制及 10 秒上限，保留从同一规则 deadline 计算的剩余超时（最小 1 ms），不延长规则总预算。新增超 128 KiB 脚本、超 64 KiB result 与 257 字符 ruleName 回归源码；未编译/运行。

## 1243 — Restore the full pinned JsEncodeUtils surface in replacement scripts

固定上游 `RegexJsExtensions` 继承 `JsEncodeUtils`，因此净化替换脚本中的 `java` 除 `log/logType/get/put/t2s/s2t` 外，还可调用全部对称/非对称加密、签名、AES/DES/3DES legacy helper、摘要与 HMAC API。此前本地 `LegadoRegexJsExtensions` 只暴露 md5/digest/HMAC 子集，缺少 20 个公开方法。现由 per-session helper 委托现有、已对齐 pinned `JsEncodeUtils` ABI 的 source bridge，补齐 `createSymmetricCrypto` 全部 overload、`createAsymmetricCrypto`、`createSign` 和所有 legacy cipher helpers；同时补齐上游继承而来的 `t2s/s2t`，并保持 get/put 的每条净化规则独立状态。新增 Chinese conversion 与 AES factory/legacy round-trip 回归源码；静态方法名对比确认 pinned 27 个 JsEncodeUtils 方法全部出现，未编译/运行。

**边界：** 仅补齐 RegexJsExtensions 的编码/加密继承面；不代表 BaseSource/Book/BookChapter 模型闭包、纯 JS JsSourceEngine、生产宿主能力或 Glide 图片管线已完成。

## 1242 — Remove non-upstream AnalyzeUrl embedded-template size caps

固定上游 `RuleAnalyzer.innerRule("{{", "}}")` 不设置模板总长、表达式长度、表达式数量或展开输出长度限制。本地 `LegadoEmbeddedUrlTemplate` 曾对普通模板额外限制 256 KiB 模板、64 KiB 表达式、512 个表达式和 512 KiB 输出；AnalyzeUrl 模式虽绕过部分限制，普通规则书源仍可能被拒绝。现删除上述本地限制，保留上游 marker/表达式扫描与失败传播顺序。新增 256 KiB+ 字面模板、64 KiB+ 表达式、513 个表达式及 512 KiB+ 展开结果回归源码。提交 `f2558838`；未运行 Gradle/测试/CI/APK。`LegadoEmbeddedRuleTemplate` 当前 main 已无 put/get 模板、变量键值或操作数长度上限；1244 已删除 replacement JS 的额外脚本/绑定/规则名大小限制与 10 秒截断，保留规则配置的剩余 deadline。


## 1241 — Execute coverDecodeJs against the live response stream

固定上游 ImageUtils.decode(src, inputStream, isCover=true, source) 将响应体 InputStream 直接绑定为脚本 result，脚本返回 byte[]；原始流由图片 fetcher 的 responseBody cleanup 负责关闭。本地 1238 虽以 InputStream 作为 Rhino binding，但此前 SourceReadingEngine 先将整个响应复制进 ByteArrayOutputStream，再构造 ByteArrayInputStream，造成额外完整响应缓冲。

现增加 SourceScriptRuntime.decodeCoverImageStream 默认适配，并由 Android Rhino runtime 覆盖为直接消费活动响应 InputStream；SourceHttpGateway 在 transport 前通知已完成 URL-option 的请求 URL，SourceReadingEngine 在响应流仍打开时运行解密脚本并把解密 byte[] 交给图片消费者。保留旧 bytes API 兼容非流式调用方。回归测试改为直接覆盖 Rhino InputStream 解密入口。提交 93e714af、f425e053；未编译/运行，不能视为验证通过。

## 1240 — Preserve AnalyzeUrl URL-option result for coverDecodeJs

固定上游 OkHttpStreamFetcher 将 AnalyzeUrl.getGlideUrl() 得到的请求 URL（含 URL-option js 改写）传给 ImageUtils.decode(src, ...)，不是 HTTP redirect 后的 response.request.url。当前封面解密此前传入原始 imageUrl；相对 URL 或 URL-option 改写时，依赖 src 提取密钥/参数的 coverDecodeJs 会拿到错误地址。

现由 SourceHttpGateway 在 URL-option 执行后保留 AnalyzeUrl 请求 URL，并由 SourceReadingEngine 将该 URL 作为解密脚本 src；不使用 redirect 后的 finalUrl。新增覆盖 URL-option 改写且 transport 返回另一 redirect URL 的回归源码。提交 f4df7887；未编译/运行。

## 1239 — Restore pinned Rhino cancellation and remove extra runtime caps

固定上游 `RhinoScriptEngine` 不设墙钟脚本超时；`RhinoContext.observeInstructionCount` 检查协程取消，`maximumInterpreterStackDepth=1000` 与 `recursiveCount >= 10` 负责执行栈/递归保护。本地 `RhinoSourceScriptRuntime` 之前额外设置 15 秒默认/30 秒最大墙钟超时，并对脚本/jsLib/mainJs/嵌套脚本、绑定值/总量、返回数组/对象深度/属性数、持久变量 key/value 设置上游不存在的硬上限，可能拒绝合法书源。现移除 Runtime 自身墙钟超时，改由固定 Rhino instruction observer 与调用方协程取消终止执行；保留上游递归/解释器栈行为及独立 HTTP/规则超时。移除上述脚本、绑定内容、结果结构和变量长度上限，仍保留当前宿主可表示类型/绑定名称检查，直到真实 BaseSource/Book/BookChapter 类型闭包完成。新增超 128 KiB 脚本、超 64 KiB binding、超 1000 数组结果、超 16 KiB 变量值和长 key 回归源码。提交 `87760a89`、`5b4ed52b`、`529cf442`；未运行 Gradle/测试/CI/APK。


## 1238 — Restore source coverDecodeJs byte-stream decryption

固定上游图片加载在 `OkHttpStreamFetcher` 检测到来源的 `coverDecodeJs` 后调用 `ImageUtils.decode(src, responseBody.byteStream(), isCover=true, source)`；JS 的 `result` 是 InputStream，返回值必须是 ByteArray。此前 1237 已把封面请求接入来源感知 AnalyzeUrl，但未执行 `coverDecodeJs`，加密封面仍无法显示。

现将 `coverDecodeJs` 从 LegadoBookSource projection 传入运行时 BookSource；`SourceScriptRuntime.decodeCoverImage` 新增默认 fail-closed 契约，Android Rhino 实现按上游绑定 `book=null`、`result=ByteArrayInputStream`、`src` 和来源宿主，并要求脚本返回 byte[]。有解密脚本时，SourceReadingEngine 先暂存原始流，执行 Rhino 解密后再把解密字节流交给图片消费者；没有脚本时仍直接透传 HTTP InputStream。缺少 Rhino 解密宿主时在请求前失败，不静默显示密文。新增 BookSource projection、Rhino InputStream/byte[] 往返及 SourceReadingEngine 解密链回归源码。提交 `5d37bbd3`、`aa8a7629`、`a7ec96e5`；未运行 Gradle/测试/CI/APK。

**尚未闭合：** 当前显示仍用临时文件 + BitmapFactory，未接入上游 Glide 自定义 loader 的磁盘/内存缓存、动图、loadOnlyWifi、失败 URL 缓存和完整 Activity lifecycle cleanup；1237–1238 关闭来源请求和 coverDecodeJs 差异，不代表 Glide 图片管线全量等价。


## 1237 — Route book covers through source-origin AnalyzeUrl streaming

固定上游 `OkHttpStreamFetcher` 会读取 `sourceOrigin`，选取真实来源并通过 `AnalyzeUrl(url, source).getGlideUrl()` 生成含来源 headers/Cookie/URL-option 的图片请求；成功后将 InputStream 交给图片解码器，cleanup 关闭 stream/ResponseBody，cancel 取消 OkHttp Call 与协程。此前 Badcat 的搜索/收藏封面和详情页封面都直接使用 `HttpURLConnection`，无法携带书源上下文。

现新增 `ReadingEngine.fetchCoverImage` 流式接口；`SourceReadingEngine` 从已加载来源快照选取来源，并通过共享 `SourceHttpGateway` 的 raw-byte/streamBody 通道请求图片，保留 AnalyzeUrl URL 解析、来源请求头、同站登录头、CookieJar、URL-option 和来源限流。封面加载统一使用 sourceId + ReadingEngine；搜索、收藏、详情页均已接线。响应流写入 cacheDir 临时文件后离主线程解码，完成/失败均清理临时文件；同一 ImageView 的旧任务会取消，token 防止过期结果覆盖新封面。新增相对 URL、sourceId、CookieJar 和禁用来源回归源码。提交 `6e0e4ddb`、`d011a527`、`aa485df8`；未运行 Gradle/测试/CI/APK。

**尚未闭合：** 尚未实现上游 `ImageUtils.decode(..., source.coverDecodeJs)` 图片二次解密；当前用临时文件和 BitmapFactory，而不是上游 Glide 自定义 loader/缓存/动图管线。1237 只关闭了 sourceOrigin 请求上下文差异，不代表图片链全部完成。


## 1236 — Stream AnalyzeUrl downloadFile responses to disk

固定上游 JsExtensions.downloadFile(url) 使用 AnalyzeUrl.getInputStream() 流式复制到文件，并在完成/失败时关闭或删除不完整文件。本地此前由 HTTP transport 完整物化 bodyBytes 后再写盘。现新增 SourceRequestClient.executeStreaming 默认适配与 OkHttp 原生流式实现；OkHttp 在可取消 continuation 内保持 Call/Response 生命周期，直接将 ResponseBody InputStream 交给消费者，不创建 bodyBytes/rawResponse 快照。SourceHttpGateway 增加 rawBytes streamBody 通道，SourceLoginSessionRequestClient 保留登录头，RhinoSourceScriptRuntime 与两处 Android gateway composition root 接入该通道。java.downloadFile 先写临时文件，依据 AnalyzeUrl type/URL suffix 决定最终扩展名，再移动到目标路径；异常时清理临时和不完整目标文件。新增 512 KiB transport stream 回归及 Rhino bridge 文件内容/扩展名回归。提交 d958249d、3bc07b80、c859606b、bd564335、b2cf34a0、20ccec16、8671bfab、25ee46ef；未运行 Gradle/测试/CI/APK。

## 1235 — Fix AnalyzeUrl type metadata response-parser scope

静态复核 OkHttpSourceRequestClient.readResponse() 时发现其独立方法体引用了 execute() 的局部 request.type，未通过参数传入，属于编译错误。现由 execute() 将 AnalyzeUrl type 显式传给 awaitResponseWithRetry() 和 readResponse()，普通文本与 type/hex 响应均从该参数写入 SourceHttpResponse.analyzeUrlType。已有 binary/type regressions 覆盖该字段，但未运行。提交 065bb679、16f4af31；未运行 Gradle/测试/CI/APK。

## 1234 — Preserve Jsoup raw POST body, URL and source limiter semantics

继续核对固定上游 JsExtensions.get/head/post：三者通过 ConcurrentRateLimiter(getSource())；仅使用调用方 headers，并在来源启用 CookieJar 时添加内部 CookieJar marker；Jsoup.connect(urlStr) 不按来源 baseUrl 解析相对 URL；POST 使用 requestBody(body)，不根据 JSON/form 内容自动推断 Content-Type。现为 Jsoup 专用路径接入来源并发限流与 CookieStore marker，保留传入 URL 原样（相对 URL 由 OkHttp URL builder 拒绝），并通过 preserveExplicitBodyContentType 仅发送显式 Content-Type，不继承 AnalyzeUrl 的表单/JSON 推断。新增真实本地 HTTP 请求回归验证无显式 Content-Type 时不注入类型，并检查 30 秒 read timeout 与 HTTP/HTTPS redirect 均关闭。提交 85b80288、acb6aa0a、18c6c2ca；未运行 Gradle/测试/CI/APK。

## 1233 — Match Jsoup java.get/head/post request options

固定上游 JsExtensions.get/head/post 使用 Jsoup Connection：默认 timeout 30,000 ms，可由显式 timeout 覆盖；followRedirects(false)；ignoreContentType(true)。本地 1216 已恢复 Connection.Response ABI，但之前仍走通用 AnalyzeUrl/OkHttp 请求路径，默认 60 秒且自动跟随重定向。现为 Jsoup helper 建立独立 transport callback：不复用 AnalyzeUrl URL-option，明确使用调用方传入 headers，固定/显式 timeout，并设置 followRedirects=false；OkHttp response adapter 本身不按 Content-Type 拒绝响应，满足 ignoreContentType。新增 Java bridge timeout 默认值/覆盖回归及 SourceHttpRequest 请求选项回归。提交 7c763bf6、2495c929；源码静态复核，未运行 Gradle/测试/CI/APK。

## 1232 — Restore WebView CookieManager removal side effect

固定上游 CookieStore.removeCookie(url) 除清理持久 Cookie、会话 Cookie 和缓存外，还调用 android.webkit.CookieManager.getInstance().removeCookie(url)。本地 SharedPreferencesSourceCookieJar.removeForUrl() 此前只清理自身持久/会话存储。现新增可注入的 WebView cookie-removal callback，默认调用 Android CookieManager，并在本地清理后对同一 URL 执行；空 URL 仍 no-op。新增 Android instrumentation 回归源码覆盖正常 URL 回调和空 URL 不回调。提交 0ee83c3b；未编译/运行 instrumentation，未启动 CI/APK。

## 1231 — Match pure-JS BookSource login script selection

固定上游 BookSource.getLoginJs() 在 isJsSource()（mainJs 非空）时返回 mainJs，否则回退 BaseSource.getLoginJs() 的 loginUrl。现修复 RhinoSourceLoginExtensions.getLoginJs()、RhinoSourceScriptRuntime 的登录默认值脚本选择，以及 LegadoSourceLoginUiV2Service 的 Login UI v2 脚本选择；普通书源仍使用 loginUrl。新增 BaseSource fallback 与纯 JS mainJs 优先回归，并强化 Login UI v2 render/action 对 mainJs 脚本前缀的断言。提交 3c116331、2d93ae79；仅静态 diff 复核，未编译/运行测试，未启动 CI/APK。

## 1230 — Correct AnalyzeUrl stream consumers and source-aware image host boundary

固定上游 `AnalyzeUrl.getInputStreamAwait()` 的消费者不止 `LocalBook.saveBookFile`：`JsExtensions.downloadFile(url)` 通过同步 `AnalyzeUrl.getInputStream()` 包装同一流式路径；两者都以 `use` 关闭输入流。此前 1001 “唯一调用点”结论不完整，已更正。当前本地 `RhinoSafeSourceJavaExtensions.downloadFile(url)` 通过 `httpConnectBytesRequest` 读取完整 `SourceHttpResponse.bodyBytes` 后再写文件，仍是全量物化而非上游流式复制，较大下载有额外峰值内存成本。

图片路径另有独立上游宿主：`OkHttpStreamFetcher` 读取可选 `sourceOrigin`，经 `SourceHelp.getSource` 选中来源，再由 `AnalyzeUrl(..., source).getGlideUrl()` 应用 URL/来源请求头与 Cookie；响应以 InputStream 交给 Glide 或 source-aware `ImageUtils.decode`，cleanup 关闭 stream/ResponseBody，cancel 取消 OkHttp Call 与协程。当前 Badcat 的 `BookCoverLoader`、`SourceBookActivity.loadCover` 使用直接 `HttpURLConnection`，没有 sourceId/sourceOrigin、AnalyzeUrl、来源 headers/Cookie、URL-option 或 source-aware 图片解密；当前另设 8 秒超时、2 MiB 响应上限、8000 像素尺寸上限和手动重定向策略，且没有等价的单请求 Call.cancel 生命周期。搜索列表 `BookStatusBadge` 只传原始封面 URL。该实现有意采用更严格的图片安全边界，但不等价于固定上游来源感知图片管线。

同时复核纯 JS 执行器合同：上游 `JsSourceEngine` 每次调用创建新 bindings scope，注入 `java/source/sourceApi/baseUrl/cookie/cache` 和命名参数，链入来源共享 JS scope，执行 `mainJs` 后调用顶层函数；必需/可选函数分派与 `normalizeJsResult` 的 Scriptable JSON.stringify 语义不能由普通 AnalyzeRule per-field Runtime 代替。上游编译缓存 64 项 LRU 与本地 `RhinoSourceScriptCompileCache` 一致，无新增差异。搜索/发现/详情/目录/正文仍由 1223 的 guard 对非空 mainJs fail-closed；review 函数入口缺失与 Review 执行链缺口沿用 1228，不重复登记。

静态源码对照；未改生产代码、未运行 Gradle/测试/CI、未构建 APK、未修改 workflow。

## 1229 — Audit Phase 3 login, host capabilities and request behavior parity

对照固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a` 和当前 main，确认多项仍未闭合的第三阶段差异：

1. **纯 JS 登录脚本选择语义：** 上游 `BaseSource.getLoginJs()` 默认读取 `loginUrl`；`BookSource` 对纯 JS 书源另有覆盖，优先返回 `mainJs`。本地 `RhinoSourceLoginExtensions.getLoginJs()`、`RhinoSourceScriptRuntime.getBaseSourceLoginJs()`、`LegadoSourceLoginUiV2Service.loginScript()` 目前只读 `loginUrl`，未复现纯 JS 覆盖，会影响 login() 与登录 UI 初始化。由此纠正 1188：其结论只描述 BaseSource 默认实现，不能代表 BookSource 的完整行为。
2. **生产宿主能力注入：** 六处生产 Runtime 构造入口（`BadcatReadingEngineFactory`、`BadcatSourceHttpGatewayFactory`、`RhinoEmbeddedUrlScriptEvaluator` 默认 Runtime、`LegadoSourceLoginUiV2Service` 默认 Runtime、`SourceLoginUiV2Activity`、`SourceCatalogActivity`）均未传入真实 `sourceHostCapabilitiesProvider`，因此默认的 WebView、浏览器验证、视频、阅读器/主题配置及 UI 能力保持 unavailable/fail-closed。独立 HTTP、文件、归档、缓存和字体桥接已存在，不将它们误报为全部缺失。
3. **Cookie 删除副作用：** 上游 `CookieStore.removeCookie()` 除持久/会话 Cookie 外，还清理 Android WebView CookieManager 对应 URL 的 Cookie；本地 `SharedPreferencesSourceCookieJar.removeForUrl()` 只清理自身持久和会话存储，未接 WebView 清理。
4. **`java.get/head/post` 请求语义：** 1216 已修正 Jsoup Response 返回 ABI，但请求行为仍不同。固定上游 Jsoup 请求设置 30 秒 timeout、`followRedirects(false)` 和 `ignoreContentType(true)`；本地共享 OkHttp transport 默认自动跟随重定向，默认 read timeout 为 60 秒。需保留为请求行为差异，不能把返回类型修复等同于完整兼容。
5. **Rhino 执行限制：** 本地 source Runtime 仍有额外脚本超时、脚本/Binding/变量/返回数组数量与尺寸限制；固定上游主要依靠协程取消和递归深度控制，没有本地同等限制。需逐项区分上游限制与本地额外限制，不能默认为无影响。
6. **响应流与图片生命周期：** 当前来源 HTTP Gateway 将响应完整物化为快照；Jsoup Response 的 `bodyStream()` 是快照适配层。它不自动证明上游 `getInputStreamAwait` 与图片宿主的流式/关闭生命周期已等价，继续审查真实消费点和资源关闭路径。

以上为静态源码对照和差异登记，不代表修复或验证通过；未修改生产代码、未运行 Gradle/测试/CI、未构建 APK、未修改 workflow。

## 1228 — Audit the source-faithful Android model/runtime integration boundary for Phase 3

- Rechecked 1227 against current `main`: the app already has Room 2.8.4, KSP and a version-1 `LegadoCoreDatabase`. The gap is not a missing Room dependency. The database currently registers local projection entities (`LegadoBookSourceEntity`, `LegadoBookEntity`, `LegadoBookChapterEntity`, `LegadoSearchBookEntity`) using the same pinned table names (`book_sources`, `books`, `chapters`, `searchBooks`). Registering the upstream `@Entity` classes beside them would duplicate table names; a canonical-owner replacement/migration decision is required first.
- The runtime contract still uses reduced `app.badcat.engine.BookSource` / `BookChapter` DTOs. Lossless `LegadoUpstreamBookSource` / `LegadoBook` / `LegadoBookChapter` projections live in the JVM-only `:integration-contract`; Room persistence uses separate app-side entities plus raw JSON extension rows. None is the real pinned `io.legado.app.data.entities` runtime type.
- Pinned `BookSource` depends on the six rule models, constants, `AudioPlay`, Room and Parcelable. Pinned `Book` methods reach `appDb`, `BookHelp`, `ContentProcessor`, `AppConfig`, `ReadBookConfig` and network utilities. `BookChapter` methods reach `appDb`, `RuleBigDataHelp`, `AppConfig`, `AnalyzeUrl` and related utilities. Copying only constructor fields would not reproduce the upstream runtime objects.
- Pinned `BaseSource` is not a passive model: its default methods depend on CacheManager, CookieStore, ConcurrentRateLimiter, AppConfig, SharedJsScope, LoginUiV2, crypto and the upstream JsSourceEngine. `JsExtensions` adds network, WebView/browser, cache/file/archive, font, reader-config and UI host services. `JsSourceEngine` additionally requires the real source object, shared-scope/cache/cookie services and the real `BatchContentContext?` type.
- `:integration-contract` cannot own these Android/Room/Parcelable types; `:legado-rhino` is only the low-level script engine. The current app is the only existing Android composition root, but importing the upstream interfaces/entities there still requires an explicit host-service adapter and a single Room entity owner. A new Android module is viable only after its service dependencies are extracted; it must not depend back on `:app`.
- No safe signature-only or DTO substitution patch exists. Preserve the current Room owner and engine DTOs until the model/runtime boundary and conversion points are deliberately designed; do not register duplicate upstream Room entities, import the full upstream AppDatabase, or fabricate `BaseSource` / `Book` / `BookChapter` / `BatchContentContext` types. Keep nonblank `mainJs` fail-closed. Phase-5 batch behavior remains deferred.
- Static source/dependency audit only. No production changes, tests, Gradle, CI, workflow, APK or database operations.

## 1227 — Audit the real upstream model dependency closure for Phase 3

- Compared the pinned upstream `JsSourceEngine`, `BaseSource`, `JsExtensions`, `BookSource`, `Book`, `BookChapter`, `BaseBook`, and `RuleDataInterface` with the current runtime and module graph.
- The two execution contexts have different object identity contracts: pure-JS `JsSourceEngine` binds `java=this` and `source/sourceApi=BookSource`; ordinary `BaseSource.evalJS()` binds `java/source/sourceApi=this`. The current per-field bridge scope cannot be reused as the pure-JS source scope.
- `BaseSource` extends `JsExtensions`; the inherited `getBatchContext(): BatchContentContext?` is a Phase-5 compile-time dependency. Do not replace it with `Any?`, a marker, or a fake class; defer its behavior and do not claim the full ABI closed until the real type dependency is available.
- Pinned `BookSource` is a Room/Parcelable entity depending on six rule models, `AudioPlay`, constants and upstream utilities. `Book` / `BookChapter` depend on `BaseBook` / `RuleDataInterface`, Room/Parcelable, app database, reading/configuration helpers and rule/network utilities. The local `integration-contract` is JVM-only; the current app module has some common dependencies (Room, Gson, coroutines, OkHttp) but not the pinned entity/service package closure.
- No safe isolated signature-only patch was identified. Keep `mainJs` fail-closed; next work must establish a source-faithful Android model/runtime module boundary and include real upstream dependencies, not trimmed DTOs or fake types. Static source/dependency audit only; no production changes, tests, Gradle, CI, workflow or APK action.

## 1223 — Keep unsupported pure-JS sources fail-closed

- Fixed the guard so any nonblank `mainJs` remains `UNSUPPORTED_RULE` until the dedicated upstream-compatible pure-JS executor is connected. A generic per-field Rhino runtime is not sufficient evidence of support.
- Removed the misleading `scriptRuntimeAvailable` bypass from search, explore, book-detail, TOC and chapter-content services, preventing these sources from falling through to declarative URL/CSS parsing.
- Added guard regressions for nonblank `mainJs` and ordinary sources. Source-only; not compiled or run. This is an interim safety correction, not pure-JS source support or phase completion.

## 1222 — Unify BaseSource bridge identity in login and nested AnalyzeUrl scopes

- Fixed the two secondary Rhino script environments: legacy login-UI default evaluation and nested AnalyzeUrl URL-option/body scripts now bind `java`, `source`, and `sourceApi` to the same `RhinoSafeSourceJavaExtensions` instance, matching the main source-script scope and pinned upstream `BaseSource : JsExtensions` identity contract. The login/session adapter remains the private state provider behind that facade.
- Added regressions for login-UI default evaluation and both nested AnalyzeUrl script stages. Source/test only; not compiled or run. This does not close the separate 1220 JVM descriptor gaps for the upstream `BaseSource?`, `Book?`/`BookChapter?`, or Phase-5 `BatchContentContext?` types.

## 1221 — Cover ZIP CRC failure propagation in the native archive reader

- Added an Android instrumentation regression based on the official libarchive ZIP fixture: file1 must read as hello\nhello\nhello\n; file2 has an intentionally invalid CRC and must propagate ArchiveException while reading.
- This closes a missing archive failure-boundary regression only; static comparison did not establish a production-code mismatch. The fixture is source-only and has not been compiled or run. Exact v1.1.6 AAR JNI ABI payload and merged APK ABI remain unverified.

## 1220 — Audit BaseSource own-method type compatibility

- Compared 29 pinned `BaseSource.kt` declarations after 1219; no other method name/parameter overload is missing.
- Remaining structural type gaps: `getSource()` return type (`BaseSource?` vs local bridge class); `evalLoginUiV2` / `evalLoginActionV2` book/chapter parameters (`Book?` / `BookChapter?` vs `Any?`); inherited `getBatchContext()` (`BatchContentContext?` vs `Any?`).
- These model types are not yet present under the pinned package names. Do not fabricate marker/data stubs; port the real models/contracts as the smallest dependency when resolving. Static only; no Gradle/test/CI/APK run.

## 1219 — Restore BaseSource.get(key) return and lookup semantics

- Pinned `BaseSource.get(key: String): String` reads the source-scoped value written by `put`; it does not infer HTTP from a URL-shaped key.
- Changed local one-argument `get(String)` from `Any` + URL/HTTP heuristic to `String` delegated to the active source context. `get(url, headers)` remains the distinct JsExtensions HTTP method.
- Updated frozen JVM ABI and added a regression proving a URL-shaped key reads stored data without making a request. Source-only; no Gradle/test/CI/APK run.

## 1218 — Complete static JsExtensions declaration comparison

- Compared all 118 pinned `JsExtensions.kt` declarations with `RhinoSafeSourceJavaExtensions`, normalizing nullability and local typealiases. No parameter signature or overload is missing.
- The remaining return descriptor differences are `getSource(): BaseSource?` (local bridge class) and `getBatchContext(): BatchContentContext?` (local `Any?`). 1216 and 1217 corrected the previously found HTTP Response and JsURL return mismatches. BatchContentContext is a real Phase 5 model dependency; do not add a fake `Any` adapter.
- Static source comparison only; no Gradle/test/CI/APK run.

## 1217 — Restore pinned JsURL type and URL metadata semantics

- Pinned `JsExtensions.toURL` returns `io.legado.app.utils.JsURL`, with `host`, `origin`, `pathname`, and nullable `searchParams`; local `RhinoLegadoUrl` had a different return descriptor and incomplete property surface.
- Ported the pinned `JsURL` behavior, including `URL(baseUrl, url)` resolution and UTF-8 query decoding; both helper overloads now return `JsURL`.
- Removed `RhinoLegadoUrl`, updated `LegadoJavaHelperAbiInventoryTest` and the frozen manifest, and added property/relative URL regressions. Source-only; no Gradle/test/CI/APK run.

## 1216 — Restore Jsoup Connection.Response ABI for java.get/head/post

- Pinned `JsExtensions.get/head/post` return `org.jsoup.Connection.Response`; local methods previously returned the `StrResponse` typealias.
- Added `RhinoJsoupConnectionResponse` over the existing `SourceHttpResponse` snapshot, retaining the source gateway path and exposing Jsoup status/URL/method/headers/cookies/charset (including Content-Type header fallback)/body/parse APIs without a second request.
- Changed the six `get/head/post` overload JVM return descriptors to `org.jsoup.Connection$Response`; updated `legado-java-helper-abi.txt` and added adapter + bridge regressions.
- Source-only; no Gradle compile/test/CI/APK run.

## 1215 — Keep source-specific Java bridge out of shared jsLib scope

- Pinned SharedJsScope is cached by jsLib hash; BaseSource injects `java/source/sourceApi` into the per-invocation child bindings after chaining to the shared scope.
- Removed the local write of the active source's `javaBridge` into the cached shared scope. The child scope still exposes its own bridge. This prevents one source's helper object from being retained/observed by another source with the same jsLib.
- Added `sharedJsLibDoesNotCaptureSourceSpecificJavaBridge`. Source-only; no Gradle/test/CI/APK run.

## 1214 — Correct BaseSource Java bridge identity regression

- Pinned `JsExtensions.getSource()` returns the same object exposed as `java`/`source`/`sourceApi`; local runtime binds one `RhinoSafeSourceJavaExtensions` instance to those names and its `getSource()` returns `this`.
- Corrected `RhinoSourceContextCompatibilityTest` to assert `java.getSource() === java`, not the private login-session adapter. No production behavior changed. Source-only; not compiled/run.

# 第三类 Legado Runtime 总索引

## 1213 — Match AES Base64 helper's upstream input dispatch

- Pinned `aesBase64DecodeToString` delegates the original string to `SymmetricCrypto.decryptStr(String)`, whose Android adapter chooses hex when every character is hexadecimal and Base64 otherwise. The local helper had pre-decoded Base64 unconditionally; it now delegates the untouched string and preserves upstream hex/Base64 detection.
- Added a regression using AES/ECB/NoPadding ciphertext represented as a hex-only string, which distinguishes the upstream dispatch from unconditional Base64 decoding. Source-only; no Gradle/test/CI/APK run.


## 1212 — Restore upstream SymmetricCrypto return type and adapter

- The 1209 JCA facade still returned a local wrapper type, while pinned JsEncodeUtils declares all createSymmetricCrypto overloads as Hutool `SymmetricCrypto`. Replaced the facade with a pinned-Hutool `SymmetricCryptoAndroid` adapter and changed all four factory JVM return descriptors to `cn.hutool.crypto.symmetric.SymmetricCrypto`.
- Restored the upstream Android adapter behavior for transformation/key initialization, optional IV, hex-vs-Base64 string decryption, and no-wrap Base64 encryption. Updated the frozen ABI manifest. Existing AES/DESede/ECB runtime regressions remain source-only; no Gradle/test/CI/APK run.


## 1211 — Restore pinned Hutool digest and HMAC dispatch

- Replaced the local digest/HMAC allow-lists and custom HMAC restrictions with pinned Hutool `DigestUtil` and `HMac` dispatch, matching upstream algorithm-name handling and removing local input/key caps from these helpers.
- Added SHA-224 and HmacSHA224 runtime regression source for hex and Base64 output. Source-only; no Gradle/test/CI/APK run.


## 1210 — Restore pinned asymmetric crypto and signature factories

- Ported the pinned Legado AsymmetricCrypto and Sign wrappers with their key setters and public/private key selection semantics; added createAsymmetricCrypto(String) and createSign(String) to the Rhino java bridge with the exact upstream wrapper return types.
- Added pinned Hutool Crypto 5.8.22 and Bouncy Castle 1.86 dependencies, plus RSA encrypt/decrypt and SHA256withRSA sign/verify runtime regression source.
- Updated the frozen JVM ABI manifest for the factory and wrapper methods. Source-only; no Gradle compile/test/CI/APK run.


## 1209 — Restore pinned symmetric crypto helper surface

- Compared pinned JsEncodeUtils with the local Rhino java bridge and found missing legacy AES/DES/3DES helper entry points and missing createSymmetricCrypto key/IV overloads.
- Restored the legacy AES/DES/3DES methods and factory overloads. Registration 1212 later replaced the local JCA facade with the upstream Hutool SymmetricCrypto return ABI and Android adapter.
- Added a Rhino runtime regression for AES legacy decode, DESede CBC decode and the two-argument AES/ECB factory, and extended the frozen JVM ABI manifest.
- 1210 subsequently restored createAsymmetricCrypto and createSign using upstream-compatible wrappers. No Gradle/test/CI/APK run.

## 1208 — Match BaseSource getHeaderMap JVM return type

- Compared pinned BaseSource's own public method names/overloads with the local source bridge; no missing own method names were found.
- Changed `getHeaderMap(boolean)` and its no-argument overload to return `HashMap` rather than `Map`, copying provider values and preserving nullable entries; updated frozen ABI and regression source.
- Remaining structural differences: `getSource()` returns the local bridge class, `getBatchContext()` is `Any?` pending fifth-stage BatchContentContext/Book models, and inherited JsExtensions helpers remain exposed on the separate `java` bridge. No Gradle/test/CI/APK run.


## 1207 — Cover truncated native archive failure propagation

- Compared current archive reader setup, callback handling, readNextHeader/readData exception behavior and entry/path handling with pinned LibArchiveUtils, ArchiveUtils and ArchivePathUtils; no new production mismatch was established in this static pass.
- Added an Android instrumentation regression using a truncated pinned RAR5 fixture. It asserts the native ArchiveException propagates instead of being converted to an empty/missing-entry result.
- This test is source-only and has not been compiled or run. The exact published AAR jni/<abi>/libarchive-jni.so payload and merged APK ABI list remain unverified; upstream tag build configuration has no explicit ABI filter and therefore does not replace inspection of the published binary.
- Final test source commit `fb9150a8c6dd45b74e1452df9659142d8f37a9b6` includes the truncated fixture and a JUnit-version-independent exception assertion; earlier source-only test commits are superseded. No production code change, Gradle/test/CI/APK run.

## 1206 — Avoid LRU access registration before ACache writes

- Pinned ACache uses `ACacheManager.newFile(key)` for string/binary puts and only calls `put(file)` after the file write succeeds. The local store previously used the access-touching `get(key)` path before I/O, leaving stale `lastUsageDates` entries when writes failed.
- Added a non-touching `newFile(key)` path and switched both string and binary writes to it. Read/remove paths continue using access-touching `get(key)`.
- Added a deterministic regression with a failed write to a non-empty directory, then verified later LRU eviction still selects the actual oldest cache file.
- Commits: production `6bb6f1a9b052cb2d79460168fbb2f1d982d6fc12`; regression `cd115ba81e23fdc69c1ec81dd7c258b699bb1e8f`. No Gradle compile/test/CI/APK run.

## 1205 — Close StrResponse fallback and ABI details

- Corrected synthetic Request.Builder URL fallback typing.
- Added `StrResponse.setCallTime(int)` to the frozen JVM ABI inventory and a regression source asserting retained OkHttp Response identity.
- Static review only; no Gradle compile/test/CI/APK run.


## 1204 — Restore upstream StrResponse and real OkHttp response APIs

- Ported pinned `io.legado.app.help.http.StrResponse` and changed the Java helper JVM return ABI from the local `RhinoSourceHttpResponse` wrapper to `StrResponse`.
- Transport retains a cloned OkHttp `Response` with a fresh readable body and original request/response metadata, duplicate headers, protocol, redirect/cache metadata and request body text; synthetic responses use a Response.Builder adapter.
- `raw()` returns a real OkHttp `Response`; `errorBody()` returns a real `ResponseBody`. Removed local-only response facade methods/classes. Updated frozen ABI and added response/body regression sources. No Gradle compile/test/CI/APK run. Raw body/stream exposure intentionally follows pinned upstream semantics.


## 1203 — Match pinned ACacheManager directory LRU state

- Replaced repeated directory size scans/mtime sorting with a canonical-directory shared ACacheManager state.
- Mirrors async initialization, atomic size/count accounting, lastUsageDates touch on get/remove and post-write removeNext eviction; preserves upstream same-key replacement accounting quirk.
- Adds a no-progress guard for stale/non-deletable zero-byte entries to avoid an infinite loop; this is a narrow failure-path divergence. Added deterministic access-order, initialization, replacement, stale-entry and successful zero-byte eviction regressions. No Gradle compile/test/CI/APK run.

## 1202 — Preserve raw AnalyzeUrl transport failures

- Raw-byte `getByteArray/getInputStream` requests now propagate transport/AnalyzeUrl exceptions; they no longer convert them into a synthetic text-style 500 response.
- Ordinary text `connect()` retains its existing failure-response behavior. Static correction only; no Gradle/test/CI/APK run.


## 1201 — Add the AnalyzeUrl raw-byte response path

- Added `SourceHttpGateway.execute(rawBytes=true)` to preserve URL/header/request setup and rate limiting while bypassing text-only XML/bodyJs and WebView handling.
- Added a separate `sourceConnectAnalyzeUrlBytes` runtime callback, wired from the Android reading-engine composition root.
- Routed QueryTTF remote fonts, downloadFile and ZIP/RAR/7z archive byte fetches through the raw-byte path. Added gateway and Java-bridge regression sources. No Gradle compile/test/CI/APK run.


## 1200 — Implement the pinned QueryTTF parser and font helpers

- Ported pinned upstream `QueryTTF.java` into its original app package and replaced the `Any` host capability seam with exact `QueryTTF` return/parameter types.
- `queryTTF` accepts ByteArray, Base64 strings and absolute HTTP(S) URLs; URL bytes go through the active source's complete AnalyzeUrl callback. Process cache matches upstream four-entry access-ordered capacity.
- `replaceFont` now maps Unicode code points through real glyph data and supports filtering missing glyphs. Added pinned `number.ttf` test fixture and parser/cache/input/replacement regression sources. No Gradle compile/test/CI/APK run.


## 1199 — Inject SharedJsScope fetcher into every Android runtime entry point

- Centralized Android fetcher creation with the live app-wide User-Agent setting and ICU charset detector.
- Wired the same fetcher into the reading-engine factory, SourceCatalogActivity login checks and Login UI v2; removed the two UI paths' silent fallback to generic fetcher defaults.
- Source-only composition fix; no Gradle compile/test/CI/APK run.

## 1198 — Match SharedJsScope HTTP exception interceptor behavior

- Added the pinned HttpHelper exception-normalizing application interceptor before the remaining client interceptors.
- Existing IOException passes through; other Throwable values are wrapped in IOException, matching `OkHttpExceptionInterceptor`.
- Added a focused regression source. Source/tests only; no Gradle compile/test/CI/APK run.


## 1197 — Restore SharedJsScope remote jsLib HTTP behavior

- Replaced the production bare OkHttpClient/body.string() downloader with a dedicated integration-contract fetcher.
- Matches pinned timeout, TLS, connection-spec, redirect, default UA and keep-alive/cache headers, decompression and no-cookie behavior; response decoding reuses the shared BOM/charset/meta/ICU decoder.
- Exposes address-cache and additional-interceptor hooks. Android host Cronet/logging/addressCache wiring remains unavailable; not claimed as complete parity. Added request/header/cookie/status/decode regression sources. Source/tests only; no Gradle compile/test/CI/APK run.


## 1196 — Match AndroidX LruCache insertion and eviction semantics

- The process-global memory cache now inserts/replaces first and trims eldest entries afterwards, matching pinned AndroidX LruCache.put().
- Oversized entries evict prior entries and are then evicted themselves; replacing a key updates access order before trimming.
- Added deterministic small-capacity tests for access-order eviction, oversized values and same-key replacement. Source/tests only; no Gradle compile/test/CI/APK run.

## 1195 — Match ACache direct File I/O and failure semantics

- Replaced AtomicFile wrappers with the pinned ACache direct File read/write/delete behavior.
- String writes still swallow storage exceptions; binary writes propagate them. String reads suppress IOException, binary reads suppress Exception, and remove touches the file before deletion.
- Shared per-directory locking from 1194 remains in place for the host-side shared ACache directory implementation. Source only; no Gradle compile/test/CI/APK run.
## 1194 — Share ACache directory locks across runtime instances

- ACacheManager is process-global per canonical cache directory; FileSourceScriptCacheStore instances for the same directory now share one lock registry entry.
- The default ACache directory and the dedicated shareJs directory receive separate locks, preserving their independent cache ownership.
- Added a canonical-path lock identity regression. Source/tests only; no Gradle compile/test/CI/APK run.
## 1193 — Add native RAR/7z and archive cleanup instrumentation fixtures

- Added Android instrumentation fixtures adapted from libarchive's BSD-2-Clause test suite: RAR5 stored entry, 7z copy entry and encrypted 7z entry.
- Tests assert RAR/7z content parity, the pinned empty encrypted-entry result, and that an input read failure remains primary while a close failure is retained as a suppressed exception.
- Kept these tests under app/src/androidTest rather than app/src/test because the AAR ships Android JNI binaries; they require an Android ABI/device. Not executed; no Gradle compile/test/CI/APK run.
## 1194 — Wire per-source batch and Explore host capabilities

- Added a per-source RhinoSourceHostCapabilities provider to the runtime; currentBatchContext() supplies BaseSource.getBatchContext(), refreshExplore() is wired through the upstream background-thread guard, and cacheContent() delegates only when an active batch context exists.
- cacheContent unwraps Rhino Wrapper chapter values before host writeback. Added runtime regression for batch cache write and Explore invalidation. Default host methods remain fail-closed.
## 1193 — Expose remaining JsExtensions methods through explicit host capabilities

- Added missing reader refresh, batch cache, WebView/browser/verification, font/media, toast/openUrl, reader/theme config and deprecated hex-download signatures to RhinoSafeSourceJavaExtensions.
- Added per-source RhinoSourceHostCapabilities injection. Unconnected capabilities throw UnsupportedOperationException; no dummy success values are returned. WebView extraction and verification wait/code methods enforce background-thread use; log/logType return semantics, toast source-tag prefix and openUrl URL-length validation align with pinned behavior.
- The local response and QueryTTF adapters are not exact upstream concrete classes. ABI manifest and focused capability tests updated. Source/tests only; no Gradle compile/test/CI/APK run.
## 1192 — Remove fake refreshExplore success without an explore cache

- Pinned refreshExplore invalidates the source's explore-kind cache. The current host has no explore-kind cache or invalidation adapter; removed the empty callback that returned success without effect.
- The method retains the background-thread guard and now explicitly throws UnsupportedOperationException when no invalidation capability is connected. Added a regression. This is an explicit Phase-4 dependency; not marked as completed parity.
## 1191 — Add direct HTTP helper timeout overloads

- Added pinned direct get(url, headers, timeout), head(url, headers, timeout) and post(url, body, headers, timeout) overloads.
- Non-null timeout values use the existing timeout-aware transport callback; null keeps the existing default request path. Added callback-forwarding regression and ABI manifest signatures.
- Source/tests only; no Gradle compile/test/CI/APK run.
## 1190 — Restore pinned charset, Base64 flags and encodeURI overloads

- Added the pinned charset overloads for strToBytes/bytesToStr/base64Decode, Base64 flags overloads (URL_SAFE, NO_PADDING, NO_WRAP, CRLF), nullable blank-input byte-array decoding and flags variant.
- Added exact primitive Long timeFormat/timeFormatUTC overloads while retaining existing host conveniences.
- Corrected encodeURI from JavaScript URI-reserved-character semantics to pinned JsExtensions URLEncoder semantics: delimiters are encoded and spaces become '+'. Added the charset overload and kept encodeURIComponent/decodeURI as distinct helper APIs.
- Removed the local Base64 decode size cap; bounded AES and unrelated host controls remain separate.
- Added runtime regressions and updated the frozen JVM ABI manifest. Source/tests only; no Gradle compile/test/CI/APK run.
## 1189 — Complete CacheManager typed, object and binary cache APIs

- Pinned CacheManager.put(key, Any, saveTime) stores ByteArray through ACache and all other values as toString(); putMemory/getFromMemory preserve Any; getInt/getLong/getDouble/getFloat first consult typed memory and then disk; getByteArray reads ACache binary data.
- RhinoSourceCacheExtensions now exposes matching Any overloads, typed getters and binary getter. SourceScriptFileCacheStore supports binary ACache entries; both disk and in-memory implementations add/remove the timestamp/TTL prefix and use the pinned strict-greater expiry comparison.
- String put/get, onlyDisk, file put/get, global namespace and memory LRU behavior remain intact. Frozen JVM ABI manifest now covers these public methods.
- Added binary round-trip, numeric Any and typed-memory regressions. Source/tests only; no Gradle compile/test/CI/APK run.
## 1188 — Correct BaseSource URL-key and login-script parity

- Pinned BaseSource.getKey() returns BookSource.bookSourceUrl; the contract BookSource maps this to baseUrl, not its local id. The BaseSource evalJS binding named baseUrl also receives getKey().
- Updated evaluateSourceHeaderScript and BaseSource login scopes to use source.baseUrl; the active source facade getKey() follows the current model URL. Java helper getKey(), putConcurrent() and source lock namespace resolve the active facade key dynamically.
- BaseSource sourceVariable_/v_ storage keys and login CookieStore callbacks now use getKey(), not the local source id. SourceId remains the app-private namespace for per-source persisted storage.
- Re-read the pinned login-script contract: BaseSource.getLoginJs() defaults to loginUrl, but BookSource overrides this for pure-JS sources and returns mainJs. The earlier conclusion that loginUrl alone determines getLoginJs() was incomplete; registration 1229 records the missing local override behavior. mainJs remains a distinct source-runtime initialization lifecycle outside that getter.
- Added regressions for dynamic URL-key propagation and loginUrl behavior on the BaseSource default path. Source/tests only; no Gradle compile/test/CI/APK run.
## 1187 — Reconcile the frozen Rhino helper ABI inventory

- Corrected stale RhinoSourceCacheExtensions method signatures/overloads and removed obsolete clear/remove entries.
- Repaired the concatenated ajaxTestAll/RAR entry and duplicate RAR line; added public getKey/putConcurrent, BaseSource context aliases, getFile, androidId, evalJS ScriptBindings overload and BaseSource property accessor signatures.
- The exact reflection inventory remains unexecuted; no compile/test/CI/APK run.
## 1186 — Complete BaseSource context and getFile compatibility

- Added java.getSource/getTag/getSourceNavigationContext/getBatchContext aliases backed by the active per-source BaseSource facade.
- The cached source bridge refreshes both its BookSource model and active coroutine context on every Rhino evaluation.
- Exposed java.getFile through SourceScriptLocalFileStore.resolveFile using the same app-private externalCache-relative and safeDir boundary semantics; BaseSource mutable properties delegate to the active BookSource model.
- BaseSource login JS follows pinned loginUrl-only semantics; refreshExplore/refreshJSLib enforce the upstream main-thread guard.
- Added focused context, property/model refresh, getFile, loginUrl-only login semantics, refresh-guard, evalJS ScriptBindings configurator and androidId regressions. Added native RAR5/7z/encrypted-entry and input-close-suppression fixtures under app/src/androidTest (not JVM tests); not executed. No Gradle compile/test/CI/APK run.
## 1185 — Match ACache disk identity and CacheManager synchronization

- ACache disk entries now use String.hashCode filenames; get touches last-used time before checking existence; remove touches the file before deletion; put storage failures are swallowed and get suppresses IOException only.
- CacheManager get/put/delete (including ByteArray put) share a process-global monitor. String ACache put failures are swallowed, binary put failures propagate, getAsString suppresses IOException and getAsBinary suppresses Exception. ACache date parsing strips leading zeroes from the saved timestamp, while parsing TTL directly (including zero-padded TTL).
- Added hash-collision and leading-zero/zero-TTL regressions. Source/tests only; no Gradle compile/test/CI/APK run.
## 1184 — Match pinned Hutool HexUtil decoding

- Compared fixed upstream Hutool 5.8.22 HexUtil/Base16Codec: empty input returns null; blank characters are removed; odd-length input receives a leading zero nibble; invalid digits throw; non-empty whitespace-only input decodes to an empty byte array.
- Updated the shared hex byte helper and hex string helper; removed the local even-length/size restriction so archive URL-or-hex helpers preserve the pinned decoding contract.
- Added regression coverage for empty, odd-length, embedded whitespace, whitespace-only and invalid input. Source/tests only; no Gradle compile/test/CI/APK run.
## 1183 — Match pinned ZIP entry iteration

- Compared pinned JsExtensions.getZipByteArrayContent: after each nonmatching entry, the body advances once and the nextEntry loop condition advances again. This skips every second nonmatching entry; the local helper now deliberately preserves that upstream behavior.
- Added a three-entry ZIP regression: first and third entries are found, while the second is skipped. Source/tests only; no Gradle compile/test/CI/APK run.
## 1182 — Match Android File.name for ArchiveTemp MD5 identity and wire cleanup scopes

- Pinned JsExtensions.unArchiveFile computes MD5 from zipFile.name. On Android/Linux, File.name splits only on '/'; backslashes remain part of the filename. Replaced manual slash/backslash stripping with File(path).name and added a regression.
- Wired withArchiveInput/ArchiveHandle.use into SourceScriptArchiveSupport.forEachEntry. The archive handle is closed before the input stream; nested use preserves the primary exception and records free/close failures as suppressed.
- Updated the 1179 implementation note: production non-truncating archive writes use a write-only FileChannel positioned at zero, not RandomAccessFile, matching ParcelFileDescriptor.MODE_WRITE_ONLY access semantics.
- Source/tests only; no Gradle compile/test/CI/APK run.
- Remaining: exact v1.1.6 AAR native ABI payload/packaging; ZIP/RAR/7z directory/symlink/encryption/corrupt-input/error parity; final cache/ABI/Runtime review.
## 1181 — Match ArchivePathUtils directory-entry preparation

- Pinned prepareArchiveEntryFile does not reject an existing regular file when the archive entry is marked as a directory; it only throws FileNotFoundException when mkdirs fails and the path is still not a directory. Parent-directory creation for regular entries has the same mkdirs/isDirectory condition.
- Added prepareArchiveEntryFile to preserve those exact creation/error conditions while re-canonicalizing the child against the original extraction root after each filesystem mutation.
- Production directory creation and regular entry preparation now share the helper; in-memory directory handling preserves existing files.
- Added regressions for nested parent creation, an existing regular-file directory target, and in-memory-store failure when a file is used as an archive parent. Source/tests only; no Gradle compile/test/CI/APK run.
- Remaining: exact v1.1.6 AAR native ABI payload/packaging; final cache/ABI/Runtime review and native archive format fixtures.
## 1180 — Match libarchive reader cleanup and InputStream ownership

- Compared pinned LibArchiveUtils.openArchive: callback data is null; read/skip callbacks capture the InputStream. InputStream ownership remains with the outer use block.
- ArchiveHandle.use calls Archive.free() directly; the outer InputStream.use closes the input. Nested use preserves the primary failure and suppresses archive-free/input-close failures instead of swallowing them.
- Added a focused regression for close order and suppressed exceptions. Source/tests only; no Gradle compile/test/CI/APK run.
- Remaining: exact v1.1.6 AAR native ABI payload/packaging; final cache/ABI/Runtime review and native archive format fixtures.
## 1179 — Match upstream archive write-only non-truncation

- Pinned LibArchiveUtils opens each prepared entry with ParcelFileDescriptor.MODE_WRITE_ONLY, without MODE_TRUNCATE. Existing files therefore start writing at offset zero but retain any old trailing bytes if the new entry is shorter.
- Added writeArchiveEntryWithoutTruncating using a write-only FileChannel positioned at zero; the in-memory test store preserves the old tail as well. Production archive extraction uses this specialized writer; ordinary download/file writes remain truncating.
- Added regression: overwrite existing 'abcdef' with 'xy' and retain 'xycdef'. Source/tests only; no Gradle compile/test/CI/APK run.
- Remaining: exact v1.1.6 AAR native ABI payload/packaging; ZIP/RAR/7z directory/symlink/encryption/corrupt-input/error parity; final cache/ABI/Runtime review.
## 1178 — Match libarchive InputStream callback and archive path revalidation

- Matched pinned LibArchiveUtils.openArchive: InputStream read callback returns EOF only for -1; a zero-byte read returns an empty buffer. Reader cleanup uses Archive.free() without an extra readClose().
- Matched ArchivePathUtils repeated canonical resolution: archive directory creation revalidates the child after mkdirs; regular entry writing revalidates after parent creation, before createNewFile, and after file creation, always relative to the original extraction root. This closes a symlink/directory swap window in the previous path-only write adapter.
- Existing source-only regressions cover absolute path forms, canonical traversal, symlink escape, and archive file creation permissions. No Gradle compile/test/CI/APK run.
- Remaining: exact v1.1.6 AAR native ABI payload/packaging; ZIP/RAR/7z directory/symlink/encryption/corrupt-input/error parity; final cache/ABI/Runtime review.
## 1177 — Match ArchivePathUtils new-file permission behavior

- Pinned upstream prepareArchiveEntryFile sets readable/executable only when createNewFile() succeeds; existing entry files keep their prior flags.
- Added SourceScriptLocalFileStore.writeArchiveEntry(). The production file store creates a new entry file, sets readable/executable, then streams the archive entry; existing files are not chmod'd. In-memory store retains deterministic stream behavior.
- Added a regression for new-file readable/executable flags and the no-op existing-file path. Source/tests only; no Gradle compile/test/CI/APK run.
- Remaining: exact v1.1.6 AAR native ABI payload/packaging; ZIP/RAR/7z directory/symlink/encryption/corrupt-input/error parity; final cache/ABI/Runtime review.
## 1176 — Match archive entry absolute-path and name-decoding semantics

- Compared pinned ArchivePathUtils.resolveArchiveEntryFile: reject leading POSIX slash, leading backslash, Windows drive path and platform absolute paths before canonical child resolution. Preserve canonical traversal and symlink-to-outside rejection.
- Compared pinned LibArchiveUtils.getEntryString/newStringFromBytes: entry pathnameUtf8 remains preferred; fallback bytes use CharsetDetector.detectAll().first().name.
- Restored pinned JsExtensions.unArchiveFile("") == "".
- Added regressions for POSIX/backslash/drive absolute paths, symlink escape, UTF-8 entry-name decoding and empty archive path. Source/tests only; no Gradle compile/test/CI/APK run.
- v1.1.6 official release metadata: library-release.aar, 3,980,193 bytes, SHA-256 06d97a37872a9574ceb2bf94a3ad8dc38fcc89a60f2424067b20eb5efaa62189. Pinned tag build declares minSdk 21 and NDK 28.1.13356709, with no explicit ABI filters; exact AAR jni/<abi> contents and merged app package remain unverified.
- Remaining: inspect exact AAR native ABI payload/packaging; compare archive directory/symlink/encryption/corrupt-input/error behavior; final cache TTL/onlyDisk/global LRU/source-clear and ABI/Runtime parity review.
## 1175 — Separate SharedJsScope ACache and restore archive/helper edge semantics

- Compared pinned `SharedJsScope`: its remote JSON-map jsLib files use a distinct `ACache.get(File(cacheDir, "shareJs"))` instance, independent of WebCacheManager/CacheManager's default `cacheDir/ACache`. `FileSourceScriptCacheStore` now accepts a directory name; production reading, source-catalog and Login UI v2 runtimes inject separate `ACache` and `shareJs` stores, each with its own 50,000,000-byte LRU. Remote jsLib get/put/remove use only the dedicated store.
- Matched `SharedJsScope.evaluateJsLib` response behavior: accept any completed HTTP status if a response body exists; fail only when body is absent. Added a test using separate cache-store instances and verifying refresh removes only the SharedJsScope entry.
- Restored pinned `ArchiveUtils` input-directory and `.zip|.rar|.7z` checks. `java.get` and ZIP/RAR/7z bytes helpers now classify only absolute HTTP(S) strings as network URLs, matching upstream `isAbsUrl`; other values remain source keys/hex input. Removed additional blank URL and 2xx gates from download helpers, switched cacheFile existence probing to `File.exists` semantics, and aligned getTxtInFolder empty-path/empty-directory behavior.
- Source/tests only; no Gradle compile/test/CI/APK run.
- Remaining: inspect exact libarchive 1.1.6 AAR native ABI/packaging; finish ZIP/RAR/7z entry-name, directory/symlink, encryption/corrupt-archive and error parity; final ABI/Runtime regression and static review.

## 1174 — Match WebCacheManager, ACache, UrlUtil and EncodingDetect helper semantics

- Aligned the Rhino `cache` object with pinned `WebCacheManager`: String/Int overloads, Unit/String? return types, `get(key, onlyDisk)`, app-global key ownership, and the global CacheManager 50 MiB memory LRU. Source cleanup does not clear global CacheManager/ACache entries.
- Matched `ACache` file TTL metadata: 13-digit saved timestamp, hyphen, seconds, separator space, and strict `now > savedAt + ttl` expiry. The global file cache retains its 50,000,000-byte disk LRU.
- Matched `UrlUtil.getSuffix(CustomUrl(url).getUrl())`: strip AnalyzeUrl URL-option metadata, then use only legal suffixes of at most five characters; otherwise return `ext`. Matched file-based `EncodingDetect.getEncode(file)` sampling of up to 8,000 non-ASCII bytes.
- Archive traversal and unsafe app-private paths now throw `SecurityException`, matching pinned `ArchivePathUtils`/file helpers. Added corresponding cache, suffix, file-store and path regression source. Source/tests only; no Gradle compile/test/CI/APK run.
- Remaining: inspect exact libarchive 1.1.6 AAR native ABI/packaging; finish ZIP/RAR/7z entry-name, directory/symlink, encryption/corrupt-archive and error parity; final ABI/Runtime regression and static review.

## 1173 — Stream archive extraction through app-private file storage

- Added stream input/output operations to `SourceScriptLocalFileStore`. Production extraction now reads the archive from a file stream and writes each archive entry directly to its target file; the in-memory test store buffers only for deterministic JVM assertions.
- Kept RAR/7z entry byte/text helpers on the AnalyzeUrl response-byte path, matching upstream `getByteArrayContent(InputStream, path)`.
- The archive reader stops at the first matching entry, matching upstream lookup order. Entry path resolution accepts the extraction directory itself as a valid same-directory target but rejects parent/absolute traversal.
- Added file-store streaming input/output regression. Source/tests only; no Gradle compile/test/CI/APK run.
- Remaining after 1175: exact libarchive 1.1.6 AAR native ABI/packaging inspection; entry-name encoding, directory/symlink, encryption/corrupt-archive and exception parity; final ABI/Runtime regression and static review.

## 1172 — Restore app-global CacheManager/ACache semantics and ArchiveTemp lifecycle regression

- Compared the pinned `CacheManager`, `ACache`, and `JsExtensions.cacheFile`: ordinary CacheManager string keys and cacheFile path mappings now share one app-global durable namespace; cache.putFile/getFile use one app-global ACache namespace and the shared 50,000,000-byte disk LRU; putMemory/getFromMemory use the app-global 50 MiB LRU. Source-scope disposal no longer deletes these global entries.
- Fixed remote jsLib cache lookup to use the same `REMOTE_JS_LIB_CACHE_NAMESPACE` and URL-MD5 key as the existing put/remove paths; the previous lookup referenced an undefined key and a different namespace.
- Confirmed `FileSourceScriptLocalFileStore` initialization clears and recreates `ArchiveTemp` once per cache root/process; added a lifecycle regression that verifies stale contents are cleared once and current-process files survive later calls.
- Added cross-source CacheManager/ACache/TTL/memory regression source. Source/tests only; no Gradle compile/test/CI/APK run.
- Remaining: inspect the exact 1.1.6 AAR native ABI payload and packaged ABIs; compare ZIP/RAR/7z directory/symlink/entry/error behavior with pinned upstream; complete final ABI/Runtime regression and static parity review.

## 1171 — Add libarchive-backed ZIP/RAR/7z helpers and AnalyzeUrl type suffix parity

- Added the pinned `me.zhanghai.android.libarchive:library:1.1.6` AAR dependency. The published artifact is an Android AAR; the library source build uses Android CMake/native JNI and currently declares minSdk 21, below this app's minSdk 28. Maven Central is already configured. Exact 1.1.6 AAR native ABI contents and packaged APK contents have not been inspected/built.
- Added `SourceScriptArchiveSupport` using libarchive read callbacks for all formats/filters; extraction streams archive and entry data through the app-private file store. Rhino now exposes `unzipFile/un7zFile/unrarFile/unArchiveFile`, RAR/7z entry byte reads, and default-detected/explicit-charset text overloads. Extraction returns `ArchiveTemp/<MD5(archive filename)>`; canonical child-path resolution rejects traversal outside that extraction directory.
- `SourceHttpResponse` now carries the original `AnalyzeUrl.type` request option through OkHttp transport. `downloadFile` prefers that value and otherwise uses the URL suffix, matching the pinned upstream decision order.
- Added transport/runtime/path-confinement regressions and updated frozen Java-helper ABI. Source/tests only; no Gradle compile/test/CI/APK run.
- Remaining after 1173: inspect exact 1.1.6 native ABI packaging; compare ZIP/RAR/7z entry-name encoding, directory/symlink, encryption/corrupt-archive and error behavior with pinned upstream; run the authorized first-layer validation only after all third-stage differences and final review are complete.

## 1170 — Restore externalCache-relative file helpers

- Added a dedicated app-private `SourceScriptLocalFileStore`, separate from the source-scoped string cache; production reading runtime uses `externalCacheDir` with `cacheDir` fallback.
- `downloadFile` writes response bytes under an MD5(URL)-based externalCache-relative path; `readFile`, both `readTxtFile` overloads, and `deleteFile` now operate on ordinary paths. Added `getTxtInFolder` and froze its Java helper ABI.
- Removed the local 8 MiB limits from download/cache/ZIP-entry reads. Runtime regressions cover injected local storage, download/read/delete, and folder concatenation/deletion. Tests authored only; no Gradle compile/test/CI run.
- Path compatibility note: The path resolver follows the pinned upstream boundary: absolute-looking paths are rooted under externalCache, and canonical targets are allowed anywhere within externalCacheDir.parentFile (not only inside externalCacheDir). This intentionally preserves upstream sibling-directory reachability; it is broader than an externalCache-only sandbox. Symlink targets are canonicalized before the boundary check.
- Remaining differences: explicit AnalyzeUrl `type` suffix selection is not yet represented (current fallback uses URL suffix or txt); full ZIP/RAR/7z archive extraction and entry overloads, ArchiveTemp lifecycle, libarchive 1.1.6 Android native packaging/minSdk compatibility, and the source-scoped cache's 50 MiB cap/eviction semantics remain open. The local cache's 50 MiB policy was not changed.

## 1169 — Route file helpers through AnalyzeUrl and restore file helper semantics

- downloadFile, cacheFile and network ZIP-entry reads now use the runtime's AnalyzeUrl connect callback rather than the direct java.get-style request callback, preserving the production URL-template/options/header/body processing path.
- readTxtFile(path) and cacheFile decode retained response bytes through the pinned CharsetDetector; deleteFile now returns Boolean and reports whether the source-owned download token existed.
- Updated runtime regressions to inject the AnalyzeUrl connect callback and cover Boolean deletion. Tests authored only; no Gradle/test/CI run. The 8 MiB caps, filesystem-relative path API, full archive extraction and RAR/7z remain open.

## 1168 — Restore ajaxTestAll explicit timeout path

- Added java.ajaxTestAll(urls, timeoutMillis) with sequential input-order GETs and per-request timeout override. The Android factory creates SourceHttpRequest with the supplied timeout and executes through the durable client; the test path bypasses the source request-rate limiter, matching upstream isTest/skipRateLimit behavior.
- Added a synchronous Rhino bridge callback and ABI/runtime regression for timeout propagation and response order.
- Tests authored only; no Gradle/test/CI run. Full StrResponse callTime/error metadata parity remains open.


## 1167 — Restore file cache, byte reads and ZIP content helpers

- downloadFile now retains raw response bytes beside decoded text; readFile reads those bytes, readTxtFile accepts an explicit charset, and deleteFile removes both representations.
- cacheFile(url[, saveTimeSeconds]) uses a global URL-MD5 cache namespace with upstream zero-or-expiring TTL semantics.
- Added getZipByteArrayContent(urlOrHex, path) and charset-detected/explicit getZipStringContent overloads.
- Added runtime/ABI regression. Tests authored only; no Gradle/test/CI run. The existing 8 MiB download/ZIP input bound remains a safety deviation; full archive extraction and RAR/7z remain open.


## 1166 — Restore toNumChapter source helper

- Added the pinned 第…章 title pattern, full-width-to-half-width normalization and Chinese numeral conversion matching StringUtils.stringToInt.
- Added runtime regression and frozen Java-helper ABI entry. Test source only; no Gradle/test/CI run.


> **【历史术语警告｜防止任务跑偏】** 旧分支/历史审计中的 `Stage-0`、`Stage-1`、`Runtime-3.0 Stage 0/1`、`Task 026/027` 等，只是旧架构审计或旧验证工作流标签，**不是当前开发阶段编号，也不是当前数字任务记录号**。不得因看到这些词就切换到 Stage-0、恢复旧门禁、暂停当前记录，或要求先取得旧架构 GO/NO-GO。当前开发顺序只按 `AGENTS.md` 的六阶段；第三类任务只按 `03-LEGADO-RUNTIME-INDEX.md` 的数字记录顺序推进。数字编号（例如 **1051**）是任务记录，不得改称 Stage-0。历史中的 `Stage 1 Run/workflow` 仅是旧 CI 名称，不等于“第一阶段”或“第一层验证”。历史条目只作证据，状态以 main 当前最新记录为准；旧条目的待办/阻断状态不得覆盖后续记录。若用户明确指定某个旧记录，则按该记录本身处理，不自行换成阶段门禁。

## 1165 — Restore SourceLock singleFlight/lock/tick helpers

- Added the pinned SourceLock keyed singleFlight epoch behavior, reentrant lock, 0..300000ms timeout validation, reference-counted lock entries and 4096-entry LRU tick counter.
- Exposed java.singleFlight(name, action[, timeoutMs]), java.lock(name, action[, timeoutMs]) and java.tick(name) using the active Rhino Context and source-key namespace.
- Added ABI inventory and runtime helper regression. Tests authored only; no Gradle/test/CI run.


## 1164 — Restore remote SharedJsScope jsLib map loading and refresh cache eviction

- Pinned SharedJsScope accepts a JSON map of library names to absolute URLs, downloads each URL in map order, caches script text, and evaluates each script into the shared scope. Badcat now distinguishes that JSON-map form from inline JS, fetches remote libraries through the source HTTP adapter, and persists them in the source-private script file cache.
- refreshJSLib now removes each remote URL cache entry before invalidating in-memory source/jsLib scopes. Login credentials, cookies, variables, arbitrary source data and unrelated file-cache entries are preserved.
- Added a deterministic runtime test for one-time remote fetch, cache reuse, explicit refresh eviction and re-download. Test source is not compiled or executed. refreshExplore remains an empty invalidation because no explore-kind cache exists in this host.


## 1163 — Restore JsExtensions navigation context and source refresh lifecycle

- Added getSourceNavigationContext() with the active evaluation CoroutineContext and getBatchContext() returning null when no batch-content context exists.
- Added refreshExplore()/refreshJSLib() with background-thread guards. This host has no explore-kind cache, so refreshExplore is a documented no-op. refreshJSLib invalidates only in-memory rule/jsLib scopes and shared globals; login info, login headers, cookies, source variables, arbitrary key/value data and file cache are preserved.
- Added direct callback and runtime persistence/reinitialization regressions plus ABI inventory entries. Tests authored only; no Gradle/test/CI run. Remote jsLib cache invalidation and typed batch context remain open.


## 1162 — Complete callable BaseSource header and login UI v2 helpers

- Added getTag/getSource, getHeaderMap(), evalJS(), evalLoginUiV2()/evalLoginActionV2() overloads and frozen ABI entries. putConcurrent is wired separately to the shared rate limiter.
- getHeaderMap evaluates static or inline-JS source headers on the active Rhino thread, adds the persisted app-wide User-Agent only when no case-insensitive variant exists, then merges saved login headers only when hasLoginHeader=true. Directory and Login UI runtime roots now pass the same WebView UA.
- Login UI v2 evaluation binds state/action/form JSON plus book/chapter and normalizes Scriptable results with NativeJSON.stringify. evalJS uses a fresh source/jsLib-linked binding scope.
- refreshExplore, refreshJSLib scope invalidation and remote jsLib cache refresh remain open. Tests authored only; no Gradle/test/CI run.


## 1161 — Restore BaseSource login-info vault, legacy defaults and source data helpers

- SharedPreferences login-info storage now matches pinned BaseSource Android-ID AES/ECB/PKCS5Padding + Base64.NO_WRAP behavior; old Badcat plaintext entries migrate once without losing readable values.
- getLoginInfoMap now reads stored maps first, derives legacy RowUi defaults from static or inline-JS loginUi, excludes button rows, persists non-empty defaults, returns an empty map for Login UI v2, and prevents recursive initialization by source instance.
- Added getLoginJs/getLoginUiJs/isLoginUiV2/hasLoginForm/hasLogin/login; login() executes the source login function in a fresh jsLib-linked scope on the active Rhino context. Added BaseSource put/get key-value methods and exact sourceVariable_/v_ namespaces.
- Added deterministic AES vector, legacy-default/re-entry, v2-empty, namespace, and runtime login lifecycle regressions; expanded the frozen ABI.
- These tests are authored only. No Gradle/test/CI. Remaining BaseSource gaps include evalLoginUiV2/evalLoginActionV2, refreshExplore/refreshJSLib/putConcurrent and broader JsExtensions lifecycle callbacks.


## 1160 — Restore BaseSource login-info and variable helper ABI parity

- Pinned BaseSource signatures: getLoginInfo(): String?, putLoginInfo(String): Boolean, getLoginInfoMap(): MutableMap, setVariable(String?): Unit and putVariable(String?): Unit. Local code previously returned empty text for missing login info, normalized/size-limited input JSON, returned String values, and omitted putVariable.
- Updated nullable/raw/Boolean/MutableMap semantics, StringJsonDeserializer primitive/null/object/array coercion, and void variable setters with null clearing. Updated frozen JVM ABI and direct + Rhino invocation regressions.
- Legacy loginUi-derived getLoginInfoMap defaults and AES-at-rest storage parity remain open. No Gradle/test/CI run.

## 1159 — Route java.connect through the full AnalyzeUrl pipeline

- Both production composition roots route java.connect(url) through SourceHttpGateway, with fresh per-stage ScriptBindings on the owning Rhino thread and only source jsLib/crypto shared scope.
- The gateway now supplies @js, {{...}}, URL-option js, HTTP options/request construction, bodyJs and source rate-limiter behavior. Dynamic BaseSource headers run after source-enabled validation and before URL scripts. No source Mutex re-entry, caller rule-local inheritance or mainJs execution.
- Explicit non-null headerMapF bypasses BaseSource/login headers/default UA but still merges URL-option headers after the explicit map; only headerMapF participates in proxy extraction. java.ajax URL-option js/bodyJs remains fail-closed under PoC-3 gates.
- Regression sources cover full connect pipeline, dynamic header handoff, jsLib scope, synthetic failure, headerMapF merge/bypass, and raw response null/repeated-header behavior. Not compiled or run.


## 1159 — Route java.connect through the full AnalyzeUrl pipeline

- Both production composition roots now route java.connect(url) through SourceHttpGateway, using a per-call evaluator that runs on the active Rhino thread. Fresh script scopes link only to source jsLib/crypto shared scope; caller rule locals and mainJs are excluded, and the source Mutex is not re-entered.
- BaseSource dynamic headers are evaluated lazily after source-enabled validation and before URL scripts. Connect now reuses @js, {{...}}, URL-option js, HTTP request options, bodyJs, and the shared source request limiter.
- Explicit non-null headerMapF bypasses BaseSource headers/login headers/default UA, but URL-option headers still merge after it. The request factory now preserves that order and limits proxy extraction to headerMapF.
- Added end-to-end Rhino connect coverage for active-context URL/body scripts, jsLib/mainJs isolation, dynamic headers and gateway failure; contract tests cover headerMapF bypass plus URL-option headers/js/bodyJs.
- Run #486 (49374669312, commit 0d04c411) was an early pre-final check and failed at App Kotlin compilation with two errors in the first connect-header patch; both were fixed before the full AnalyzeUrl path was added. Current code has not been compiled or run. java.ajax nested URL-option js/bodyJs remains gated by PoC-3 and separate authorization.

## 1158 — Complete safe raw-response metadata and error-body text facade

- `SourceHttpResponse` now retains final request method/headers and HTTP protocol from OkHttp. `RhinoSourceRawResponse` exposes response URL/protocol/status/headers/success; `RhinoSourceRawRequest` exposes request URL/method/headers. `RhinoSourceHttpResponse.errorBody()` returns a text-only `RhinoSourceErrorBody` with `string/contentLength/contentType`.
- Updated `legado-java-helper-abi.txt` and `LegadoJavaHelperAbiInventoryTest`; added a 206 response fixture covering raw request/response metadata and error-body text. No raw bytes, stream, socket, or close methods are exposed; this is the bounded safe subset, not the full OkHttp Response/ResponseBody API.
- Commits: model `c93dea30`, transport `6d0d3450`, facade `06bee810`, ABI `80d0cc0f` / `3b3ce854`, regression `5048c2be`. Not compiled or run.

## 1157 — Evaluate dynamic BaseSource headers in java.connect without lock re-entry

- `java.connect(url)` now evaluates dynamic BaseSource header JS synchronously on the owning Rhino thread, using a fresh `ScriptBindings` linked to the source jsLib/crypto shared scope and only the BaseSource host bindings. It does not execute mainJs, inherit caller rule locals, or reacquire the per-source Mutex.
- The evaluated map is passed to the full production AnalyzeUrl gateway (completed in 1159). Explicit non-null headerMapF overrides remain separate; direct `java.get/head/post` remain caller-header-only. Non-cancellation connect setup/transport failures now return the pinned synthetic 200/OK StrResponse shape with stack trace body; cancellation propagates.
- Fixed two Run #485 test failures: Java-backed string equality now compares coerced values; login-header persistence test now matches pinned BaseSource behavior for malformed and empty JSON. Commits: runtime `3f6bd74b`, factory `172f0a73`, tests `bc2622d6`, `38658700`, `72346018`, `493fd818`, failure mapping `a25391c8`. Not compiled or run.

## 1156 — Use fresh jsLib-linked scope for BaseSource header scripts

- `evaluateSourceHeaderScript()` uses a new `ScriptBindings` chained to the source jsLib/crypto shared scope; it does not reuse persistent rule scope or execute `mainJs`. 1157 reuses the same scope contract for `java.connect(url)` while already on the owning Rhino thread, avoiding source Mutex re-entry.
- Added regressions for jsLib visibility, mainJs/rule-scope isolation and connect header handoff. Run #485 failed two tests; both test expectations were corrected in 1157. No post-fix compile/test/CI evidence yet. `java.ajax` URL-option js/bodyJs remains gated.

## 1155 — Separate direct Java HTTP helpers from AnalyzeUrl connect

- `java.get/head/post` use caller-header-only overrides. `java.connect(url)` and null/invalid header-map fallback use the separate AnalyzeUrl callback; explicit non-null maps retain headerMapF override. 1157 completes dynamic BaseSource header evaluation in the active Rhino scope and passes the evaluated map into the production request builder. `java.ajax` URL-option js/bodyJs remains gated.

## 1154 — Evaluate BaseSource headers before AnalyzeUrl URL scripts

- Moved per-request `evaluateSourceHeaders()` before URL `@js`/`{{...}}` expansion and URL-option `js`, matching pinned AnalyzeUrl initialization order.
- Added an event-order regression covering source-header → URL template → URL-option JS. Commits `8ec9a96f`, `cbac4214`, strengthened by `[skip ci]` commit `858cdedc`; not compiled or run, no CI evidence. Request-origin split was completed in 1155 and connect dynamic-header handoff in 1157.

## 1153 — Partially correct BaseSource dynamic-header default bindings

- Corrected the 1147 assumption: ordinary BaseSource.getHeaderMap() uses evalJS(js), not login UI configureScriptBindings(); removed the incorrect result/book/chapter injection and updated the regression.
- The 1156 follow-up now uses a fresh ScriptBindings chained only to the source jsLib/crypto shared scope and skips mainJs; see 1156. Not compiled or run; no CI evidence.

## 1152 — Restore AnalyzeUrl StrResponse call-time and success metadata

- The public HTTP response wrapper exposes `callTime()` and `isSuccessful()` plus safe raw response/request metadata and a text-only error-body wrapper. The ABI manifest now includes response/request headers, protocol, method and error-body methods.
- Added focused regressions for 204/503/call time and 206 raw metadata/error text. No raw bytes, streams, sockets or close methods are exposed. Not compiled or run; no CI evidence.


## 1151 — Fail closed when direct BaseSource login extension lacks CookieStore removal

- The public RhinoSourceLoginExtensions default remover now throws instead of silently skipping CookieStore removal; added a direct-construction regression.
- Not compiled or run; 1144–1151 remain unverified.

## 1150 — Match BaseSource login-header getter and StringJsonDeserializer semantics

- getLoginHeader returns nullable raw storage; getLoginHeaderMap returns nullable Map and maps primitive/null/object/array values per StringJsonDeserializer.
- Request injection converts null values to literal "null" as AnalyzeUrl does. Frozen JVM ABI updated; regression added, not compiled or run.

## 1149 — Match BaseSource.putLoginHeader storage and return semantics

- putLoginHeader now returns Unit, preserves the original JSON string, and only best-effort parses Cookie/cookie for CookieStore replacement; malformed JSON is still persisted like pinned BaseSource.
- Frozen JVM helper ABI updated; added raw-persistence/void-return regression. Not compiled or run; 1144–1149 remain unverified.

## 1148 — Match pinned JsSourceEngine.normalizeJsResult for dynamic headers

- Dynamic-header Scriptable results now use Rhino NativeJSON.stringify, matching upstream arrays, getters and toJSON behavior; context flags and coroutine cancellation are restored/preserved.
- Fallback JSON distinguishes NativeArray from ordinary objects; added numeric-length/toJSON and array regressions. Not compiled or run; 1144–1148 remain unverified.

## 1147 — Correct BaseSource default evalJS bindings for dynamic headers

- Correction: pinned `BaseSource.getHeaderMap()` calls ordinary `evalJS(js)` and does not call login-UI-only `configureScriptBindings()`. Header-script scope therefore binds `baseUrl=source.getKey()` but does not define `result`, `book`, or `chapter`.
- Runtime entry and regression assertion corrected in 1153 (`133ba4ba`, `50dfb18b`). Not compiled or run; no CI evidence.

## 1146 — Wire CookieStore callbacks into login UI runtimes

- Audited every production `RhinoSourceScriptRuntime` construction site. Reading-engine factory already wired CookieJar read/remove/set/replace; source-catalog and Login UI v2 Activity only wired reads.
- Both login UI runtimes now wire source-scoped CookieJar remove/set/replace as well. Missing remove host now fails closed rather than silently skipping CookieStore removal; added a regression for that default.
- No Gradle compile/test/CI evidence. 1144–1146 remain unverified.

## 1145 — Evaluate dynamic BaseSource header scripts

- Compared pinned `BaseSource.getHeaderMap()` / `BaseSourceHeaderTest`: whole-value `<js>…</js>` and `@js:…` are recognized case-insensitively; JS result is parsed as a source-header JSON map; default User-Agent follows source headers; saved login headers are merged afterward; cancellation propagates and other errors fall back to defaults.
- Ordinary `SourceHttpGateway` requests now evaluate dynamic source headers through the bounded per-source Rhino runtime before request creation. Native JS object results are serialized as JSON, with `baseUrl = source.getKey()`. Existing same-site login-header and URL-option-header ordering remains unchanged.
- Regression sources cover gateway header-map handoff, fail-closed behavior without a host, and Rhino native-object serialization. Not compiled or executed.
- Direct nested `java.ajax/java.get/connect` callbacks still bypass the ordinary gateway; dynamic source headers remain fail-closed there. This is not full BaseSource ABI completion. Non-cancellation header errors currently fall back to empty source headers/default UA; AppLog-compatible diagnostics remain open.
- Code commit `11ada939`; regex/`baseUrl` correction `539f14fc`; `sourceApi` alias and nested-scope inheritance `2d99607b` / `ee3ca86a`; default `baseUrl` binding and mixed-case `@JS:` regression `5c949c46`. No Gradle/test/CI evidence. 1144 and 1145 remain unverified.

## 1144 — Restore BaseSource login-header CookieStore side effects

- Pinned `BaseSource.putLoginHeader()` selects exact `Cookie` before lowercase `cookie`, replaces the CookieStore value using `getKey()`, then persists the header JSON. `removeLoginHeader()` deletes the saved header and removes cookies for the same source key.
- Added injectable cookie callbacks to `RhinoSourceLoginExtensions`, wired them from `RhinoSourceScriptRuntime` to its existing source cookie adapters, and added `loginHeaderMutationMirrorsCookieStoreSideEffects` for precedence/removal.
- Commits `9dc00171`, `288d747d`, `ff53996a`. Regression source is not compiled or executed. Ordinary-request dynamic `BaseSource.header` evaluation is now registered in 1145; nested direct Java HTTP callbacks remain open. Do not repeat 1041/1042 headerMapF and merge-order work.


## 1143 — Correct Stage 1 app-test mock signature

- Run #469 on main HEAD `ba71545a` passed integration contract tests, pinned Rhino artifact/source restoration, and Room KSP/schema export, then failed at app unit-test Kotlin compilation. The test double in `RhinoSourceScriptRuntimeTest.downloadFileUsesTheRuntimeInjectedSourceFileStore` declared `key: String?`, but `SourceScriptFileCacheStore.put` requires `String`. Updated only the test override signature; production code is unchanged. Await first-layer validation.

## 1142 — Correct remaining Stage 1 SourceRule and reading-flow regression fixtures

- Run #468 on validation baseline `4a2a5863` compiled and executed 1153 contract tests; 5 failed. The remaining failures are test expectation/fixture mismatches against the pinned contracts, not evidence for a new production-code change:
  - NativeObject `{{empty-rule}}##old##new` returns the expanded rule text `script` through the multi-parameter shortcut; it does not perform property lookup. Expect `listOf("script")`; with the suffix present the property callback must not run.
  - The outer `@XPath:` declaration selects XPath mode once. An inner `@XPath:` prefix is literal XPath text, so the combined expression fails rather than switching mode again.
  - OkHttp 5.4.0 strips cross-host `Authorization`, but retains an explicitly supplied `Cookie`. Clear the process-wide in-memory CookieStore at test start, then assert the explicit Cookie remains on both requests; correct the 1140 audit record.
  - The single-source reading fixture duplicated `@text`, producing an invalid selector; the paginated fixture matched `/chapter/?page=2` against the broader TOC `/?page=2` branch first. Use one suffix and test the chapter-specific route before the generic TOC route.
- Test-only correction; no production implementation change. Run #468's Android debug companion #5975 failed at contract tests and skipped APK assembly. Authorized first-layer validation remains pending on the next commit.

## 1141 — Run Gzip cancellation regression on an independent dispatcher

- The Gzip cancellation test launched `async { client.execute(...) }` on the `runBlocking` event loop, then blocked that same thread in `CountDownLatch.await`; the request could not start, so the test timed out before exercising response cancellation. Launch the request on `Dispatchers.IO`; this changes only the test harness, not production cancellation behavior.

## 1140 — Correct cross-host redirect Cookie expectation

- Correct the later 1140 reversal: OkHttp 5.4.0 removes the `Authorization` header on a cross-host redirect but retains an explicitly supplied `Cookie` header. The earlier 0991 conclusion that explicit Cookie survives was correct. Restore the regression to assert Cookie is present and Authorization absent on the redirected request; clear the process-wide in-memory CookieStore at test start to prevent cross-test leakage. No production change.

## 1139 — Reject dynamic SourceRule in static resolver

- `resolveSourceRule()` previously passed only the already-stripped rule expression to the static leaf resolver, losing `putValues`, dynamic parts and replacement-suffix metadata. It could therefore accept `@put`, `@get`, embedded JS and replacement rules while silently misrouting them as static selectors. Check `isStaticSourceRule(parsed)` before resolving. The full context-aware AnalyzeRule path remains responsible for dynamic execution.

## 1138 — Preserve native JSON object for BookInfo init

- Pinned `BookInfo` initialization calls `AnalyzeRule.getElement(init)`, which returns the selected JSON object. The local `CssBookInfoParser` called the string-list evaluator instead, losing object semantics before subsequent field rules and `@put`. Use the JSON object adapter and serialize the selected object as valid JSON for the string-backed document.

## 1137 — Restore SourceRule.putMap HashMap iteration semantics

- Pinned `AnalyzeRule.SourceRule.putMap` is `HashMap<String, String>`. Local `parsePutValues()` used `mapValues()`, which materializes insertion-ordered `LinkedHashMap` and changes observable `@put` evaluation order. Convert the parsed entries to `HashMap` before storing.
- Repaired 0981's earlier audit claim: the intended behavior was documented, but the current parser still retained JSON insertion order. Convert parsed entries to HashMap. The original test fixture placed `@js:` inside the `@put` JSON value, causing SourceRule segmentation before map evaluation; it is now rewritten to record nested-rule visitation order directly. Run #462 still had 25/1153 failures; validation pending. Also corrected tests whose expected values contradicted pinned upstream null key/page defaults, search page=1, Java URL query-only resolution, user-info preservation and Android Base64 decoder padding. 

## 1136 — Preserve null for empty XPath SourceRule stages

- Pinned `AnalyzeByXPath.getElements("")` returns null. The local `getElement` dispatcher now returns null for an empty XPath SourceRule; collection execution preserves a null intermediate and skips subsequent selector/JS stages while still preparing each later stage and applying `@put` first. Lower-level XPath node queries and `getStringList` empty-list semantics remain unchanged.
- Added focused `getElement` and collection regressions. Both 1136 regressions passed in Stage 1 Run #461; the full 1153-test suite still had 36 failures. Run #462 repeated the suite after the compile fix and had 25 failures; 1137–1139 follow-up validation is pending.

> 本文件只负责第三类范围、当前状态和任务入口。历史 CI 的用途与简要范围见 [03-LEGADO-CI-SUMMARY.md](03-LEGADO-CI-SUMMARY.md)；不再维护逐条 CI 历史分册。

## 1135 — Match AnalyzeUrl limiter admission for request-setup failures

- Pinned ordinary text requests enter the limiter before request construction; type HTTP requests enter `getResponseAwait()`'s limiter regardless of `skipRateLimit`. AnalyzeUrl parameter-encoding errors occur during initialization and fail before the limiter.
- Gateway setup failures now consume a source slot according to the type/skip rules; only matching type Base64 Data URIs bypass. Non-matching type Data URIs and type-null Data URIs follow the limiter path. Focused regressions cover invalid headers, Data URI match/fallthrough, skip behavior and unsupported charset. Source/test commits `12051636`, `17bd8daa`, `92631470`; no Gradle/tests/CI/APK run; first-layer validation remains pending.

## 1134 — Restore AnalyzeUrl type HTTP limiter parity

- Pinned `getStrResponseAwait(type != null)` delegates to `getByteArrayAwait()` before the text limiter; HTTP bytes then call `getResponseAwait()`, which always acquires the source limiter. `skipRateLimit` does not reach that nested call. Base64 data URIs return before `getResponseAwait()` and bypass the limiter.
- Current gateway condition is restored: all non-data type HTTP requests are limited, while normal text requests honor `skipRateLimit`. Regression covers text default/skip, type HTTP default/skip, and data URI bypass. Source/test commits `5e5d5624` / `0ad1f908`; no Gradle/tests/CI/APK run; first-layer validation remains pending.

## 1133 — Preserve nullable AnalyzeUrl key

- Pinned `AnalyzeUrl.key` and `page` default to null. Book-detail, TOC pagination, and chapter-content call sites do not pass either value; the local gateway previously substituted empty key, book name, and pagination counters.
- Gateway, URL script/template interfaces, and Rhino typed bindings now preserve null. TOC/chapter HTTP requests no longer inject book name or page count into AnalyzeUrl; parser-owned page/book-name context remains unchanged. Non-Rhino hosts that cannot represent null fail closed. Added detail, TOC, chapter URL and Rhino null-binding regressions. Key commits `9e56cb80`, `9f9a631a`, `eeadc570`, `29e6fee9`, `62ab4389`, `ed9e26cd`, `f71edfb1`, `76d8c969`, `0caf715e`; no Gradle/tests/CI/APK run; first-layer validation remains pending.

## 1132 — Preserve nullable AnalyzeUrl page and result bindings

- Pinned `AnalyzeUrl.page` is nullable and defaults to null; `evalJS(jsStr, result = null)` preserves null page/result values. The `{{...}}` path does not pass a result argument; other URL JS forms pass the current URL or response body. Local code previously defaulted page to 1, stringified it, and used an empty result for `{{...}}`.
- Added typed runtime bindings; Rhino now retains Int/null page and null/string result, gateway phases pass nullable page, and unsupported hosts fail closed when they cannot represent null. Regression sources cover all URL script entry points and actual Rhino null/numeric values. Key commits `e1d99967`, `5b5351cb`, `dad98125`, `f9e8ad63`, `03efba39`; no Gradle/tests/CI/APK run; first-layer validation remains pending.

## 1131 — Initial type HTTP limiter audit was incomplete (corrected in 1134)

- The initial audit stopped at `getStrResponseAwait()` and missed that its type branch calls `getByteArrayAwait()`, whose HTTP path calls `getResponseAwait()` and unconditionally acquires the source limiter. Thus type HTTP requests are limited even with `skipRateLimit=true`; only Base64 data URIs return before `getResponseAwait()` and bypass the limiter.
- The 1131 conclusion and implementation were corrected in 1134; the authoritative regression covers text default/skip, type HTTP default/skip, and data URI bypass. See the 1134 entry.

## 1130 — Correct false-positive XPath null audit for non-element JXNode payloads

- Compared the complete pinned `AnalyzeByXPath.parse(Any)` call path: a non-element `JXNode` is converted with `toString()` and reparsed as a `JXDocument`; it is not retained as the active `JXNode` passed to `getResult()` / `JXNode.sel()`. The 1129 null assertion therefore described an unreachable state in the public evaluator path.
- Reverted the nullable-selection production change and corrected the regression to assert upstream behavior: the stringified text payload produces an empty scalar result for `//p`, while the list result is empty. The element-backed JXNode native-context regression remains intact.
- Revert commit `8ee3047`; corrected test commit `0ce038b`. No Gradle/tests/CI/APK run; first-layer validation remains pending.

## 1128 — Preserve Android Base64.DEFAULT padding positions (validation pending)

- Rechecked the Android Open Source Project Base64 decoder state machine. It processes the original input stream: '=' is valid only after two or three alphabet symbols in the current tuple; after padding, only non-alphabet bytes may be skipped. The previous local implementation filtered first and then counted '=' characters, losing their original positions and accepting malformed forms such as `Y=Q=` and `=YQ=`.
- Replaced filter-then-count with a stateful scan that preserves the Android DEFAULT decoder's padding-position rules, then delegates decoded output to the JVM Base64 decoder. Added regressions for misplaced padding, data after terminal padding, incomplete padding, and ignored non-alphabet bytes after terminal padding.
- Source commit `517ddec`; test commit `6c2946a`. No Gradle/tests/CI/APK run; current-main first-layer validation remains pending.

## 1127 — Correct AnalyzeUrl data URI predicate to the actual upstream call chain (validation pending)

- Pinned `AnalyzeUrl.getByteArrayIfDataUri()` checks `urlNoQuery.startsWith("data:")` then uses `AppPattern.dataUriRegex.find()`. `StringExtensions.isDataUrl().matches()` is a separate helper and is not this execution path. Reverted the 1125 whole-input `matches()` change; `isBase64()` again checks `find(...) != null`. The real-LF regression now asserts upstream prefix capture. Source/test commits `1e2ead5` / `4dec659`, test-name clarification `93fb918`; no Gradle/tests/CI/APK run.

## 1126 — Correct the data URI regression fixture to contain a real LF (validation pending)

- Replaced a literal backslash+n with Kotlin `\\n` so the test input contains an actual runtime LF. 1127 then corrected the assertion to match AnalyzeUrl's actual `Regex.find()` call path. Test-only commit `d0fa685`; no Gradle/tests/CI/APK run.


## 第三类范围与作用

第三类用于补齐 Legado 核心运行时，并确保坏坏猫接入时不丢失上游行为。范围包括：

1. 官方模型、BookSource/Book/BookChapter/ReadConfig 与无损导入导出。
2. AnalyzeRule / AnalyzeUrl、CSS、XPath、JSONPath、正则、变量、替换和集合/标量规则。
3. Rhino、java.*、BaseSource、jsLib/mainJs、JS bridge、隔离、取消和执行限制。
4. HTTP/URL、headers、Cookie、登录会话、TLS、重试和超时。
5. 搜索、分页、详情、目录、章节 URL、正文、换源和上下章。
6. WebView/Android 宿主、API 兼容、缓存、持久化和 Badcat 集成。
7. 契约/单元/集成/Instrumentation 测试、固定上游校验和真实书源分阶段验证。

**作用：** 以固定 Legado 上游为基准，识别缺失语义、建立可复现测试、区分应用缺陷与站点/网络故障，并避免重复实现或误报通过。

## 1125 — AnalyzeUrl data URI regex whole-string matching (validation pending)

- Pinned `StringExtensions.isBase64()` uses `AppPattern.dataUriRegex.matches()`; local `LegadoBase64DataUri.isBase64()` used `find()`, which could accept a matching prefix before a newline and trailing content. Changed to whole-input `matches()` and added a newline-suffix regression. Payload bytes are still not prevalidated, matching upstream. Source/test commits `8beca9f` / `78881d9`. No Gradle/tests/CI/APK run.

## 1124 — AnalyzeUrl Android Base64.DEFAULT explicit padding parity correction (validation pending)

- `LegadoBase64DataUri.decode()` previously accepted two explicit `=` characters after a complete four-symbol tuple (for example `AAAA==`) because the local remainder check allowed remainder 0 with paddingCount 2. Pinned Android `Base64.DEFAULT` decoder rejects `=` in state 0 after a complete tuple; two padding characters are valid only after a two-symbol tail.
- Restricted the accepted two-padding case to remainder 2 and added `AAAA==` / `YWJj==` regressions. Source/test commits `b30f14d` / `f34f8e0`. No Gradle/tests/CI/APK run.

## 1123 — CSS SourceDocument collection entrypoint uses upstream XML/HTML parser (validation pending)

- `CssRuleEvaluator.evaluateElementNodes(SourceDocument)` now routes through `parsePayloadRoot(document.body)` rather than default `Jsoup.parse(body, url)`. This matches pinned `AnalyzeByJSoup.parse(Any)` for XML prolog detection and ordinary HTML's pinned self-closing TagSet; it also avoids injecting a base URI absent in the upstream parser.
- Extended the XML regression to assert case-sensitive `<Catalog><Book>` tag names through both scalar and collection entrypoints. Source/test change only; no Gradle/tests/CI/APK run.

## 1122 — AnalyzeByJSoup typed payload and XML/HTML parse parity audit (static; validation pending)

- Compared pinned `AnalyzeByJSoup.parse(Any)` / `SourceHtmlParser.parseSourceHtml` with local CSS payload entry points: Element and element-backed JXNode identity, stringification of other payloads, XML-declaration parsing, and ordinary HTML self-closing TagSet behavior match. Existing focused CSS tests cover these cases.
- Exclusion recorded as `EX-RULE-04`. Static review only; no Gradle/tests/CI/APK run.

## 1121 — AnalyzeUrl parameter encoding and Regex SourceRule parity audit (static; validation pending)

- `LegadoUrlParameterEncoder` compared with pinned `AnalyzeUrl.encodeParams`, `NetworkUtils.encodedQuery/encodedForm`, and `EncoderUtils.escape`: no new delta across safe characters, valid percent escapes, field splitting, charset/escape handling, empty segments, query/fragment order, and POST body-shape gates. Existing focused tests cover these boundaries.
- `LegadoRegexElementEvaluator` compared with pinned `AnalyzeByRegex.getElement/getElements` and `AnalyzeRule.replaceRegex`: no new delta in intermediate-stage concatenation, scalar/collection result shapes, nullable captures, uncapped SourceRule execution, or replacement fallback. Existing focused tests cover these boundaries.
- Exclusions recorded as `EX-URL-04` and `EX-REGEX-01`. Static review only; no Gradle/tests/CI/APK run.
## 1120 — HTTPS CONNECT fixture valid CRLF response (validation pending)

- Corrected the 1119 fixture response literal to emit actual CRLF bytes (`\\r\\n`) for `200 Connection Established`; the test no longer sends literal backslash characters in the HTTP status line.
- Test-only wire-format correction. No production change or Gradle/test/CI run; validation remains pending.
## 1119 — HTTPS CONNECT preemptive proxy authentication fixture (validation pending)

- OkHttp's proxy authenticator contract invokes proxyAuthenticator with a synthetic 407 challenge (`Proxy-Authenticate: OkHttp-Preemptive`) before HTTPS CONNECT. The current local authenticator attaches Basic credentials to the first CONNECT; this is preemptive authentication, not a reactive second-request flow.
- The 1118 fixture still returned 407 to the first CONNECT and expected a second authenticated CONNECT. That contradicted the OkHttp contract. The regression now asserts Basic credentials on the first CONNECT, responds `200 Connection Established`, and deliberately closes before TLS completes so the test can assert the CONNECT request without a live origin.
- Test-fixture-only correction; no production change and no Gradle/test/CI run. Proxy behavior remains unverified until current-main validation.
## 1118 — HTTPS CONNECT proxy-auth fixture correction (validation pending)

- This intermediate fixture revision removed forced Connection: close but still expected a reactive unauthenticated first CONNECT and a second authenticated CONNECT. That assumption was incorrect for OkHttp's preemptive HTTPS CONNECT contract and was superseded by 1119–1120.
- No production change; no Gradle/test/CI run. Proxy behavior remains unverified.

## 1117 — Correct unsupported XPath scalar test functions (validation pending)

- Run #459's XPath scalar failures were traced to test expressions using `boolean()` and `string()`, neither of which is registered by the pinned JsoupXpath 2.5.3 `Scanner`. The tests now use supported native Boolean (`1=1`) and String (`'Alpha'`) expressions; no production XPath code changed.
- The fourth old failure used a repeated `@xpath:` mode prefix on the second `||` branch; current main now uses the raw XPath branch, matching the pinned outer-mode dispatch. All four historical failures are explained as test-contract mismatches; current-main Gradle/test/CI validation is still pending.

## 1116 — Close active response during cancellable decompression read (validation pending)

- `awaitResponseWithRetry` now retains the active `Response` while consuming its body. Cancellation cancels the OkHttp `Call` and explicitly closes the active response, with a second active-state check covering the race where cancellation occurs as `onResponse` begins.
- Reuses the existing `cancellationDuringTransparentGzipReadClosesDecompressorAndResponseBody` regression. This is a source-only repair; no Gradle/test/CI run has verified it. The authenticated HTTP proxy CONNECT failure remains open. The four historical XPath failures are explained as test-contract mismatches; current-main tests remain unverified.

## 1115 — Run #459 Stage 1 failure triage (validation pending)

- Run #459 remains evidence for the older source HEAD `409481a2c14f3b67c0e888236f74a56bf6f2a5a4` (1145 contract tests, 58 failures); no Stage 1 run has validated current main.
- Compared failing areas with the pinned Legado source. Corrected malformed CSS selector error handling, preserved the outer explicit CSS marker until selector dispatch, fixed the empty forced-CSS marker and BookInfo JSON init scalar extraction. Updated test expectations only where pinned upstream behavior was confirmed: selector-branch whitespace, outer SourceRule mode/prefix handling, Regex mode persistence, collection getElements behavior without makeUp/replacement, and synthetic type/hex response metadata.
- The four XPath native-collection failures were traced to invalid test assumptions: three used unsupported `boolean()` / `string()` functions and one repeated the outer `@xpath:` mode prefix inside an OR branch; current main has corrected these test expressions. Authenticated HTTP proxy CONNECT and transparent-gzip cancellation failures also remain open; source review matches the pinned upstream shape but Run #459 failed the focused tests, so static review is not sufficient.
- No Gradle/tests/CI/APK run on current main; no workflow changes or server use. First-layer validation remains incomplete.

## 历史记录

## 1114 — Stage 1 Kotlin compile blockers

- Fixed the CSS evaluator's `runCatching` early return to return `EngineResult.Success(emptyList())`, aligning the lambda result type with its successful evaluation branch.
- Removed the duplicate narrow `scalarString(JsonElement)` helper; retained the implementation matching pinned upstream `StringJsonDeserializer` (`JsonPrimitive.asString`, compact JSON for arrays/objects, null preserved by the nullable field adapter).
- Extended the UrlOption string-field regression to cover Boolean primitive coercion. No Gradle/tests/CI/APK run; this is source-level repair only, and the previous Stage 1 runs failed before later jobs executed.

## 1113 — HTTP redirect Cookie / authenticated proxy CONNECT / gzip cancellation static recheck

- Current-main source review found no new production delta in the three previously flagged areas. The network interceptor stores cookies from each redirect response and reloads URL-domain cookies for the follow-up exchange; HTTP proxy 407 Basic authentication is bounded by the consecutive challenge count; cancellable response reads close the decompressor/stream.
- Focused regression source exists: `redirectResponseCookieIsSavedBeforeFollowingSameDomainRedirect`, `authenticatedHttpProxySendsBasicCredentialsOnHttpsConnectOnly`, and `cancellationDuringTransparentGzipReadClosesDecompressorAndResponseBody`.
- Corrected the stale PoC-3 note that claimed `followSslRedirects(false)`: current main enables SSL redirects by default and toggles `followSslRedirects` together with `followRedirects`, matching the pinned upstream.
- Static review only; Gradle/tests/CI/APK were not run. First-layer validation remains pending an available workflow-dispatch path.

## 1112 — AnalyzeUrl UrlOption Any LONG_OR_DOUBLE finite-number parity

- Pinned `INITIAL_GSON` configures `ToNumberPolicy.LONG_OR_DOUBLE` for `Any?` values. Direct object-adapter numbers beyond Long become Double; non-finite Double values are rejected by the non-lenient reader, invalidating the whole UrlOption object.
- Local resolver recursively validates finite numbers in direct `headers`, `body`, `webView`, `timeout` and `followRedirects` Any fields, and replays every duplicate Any occurrence so an invalid earlier value cannot be hidden by a later one. JSON-string headers remain on the separate `MapDeserializerDoubleAsIntFix` path and retain its coercion behavior.
- Added regression source for `1e309` in each Any field. No Gradle/tests/CI/APK run.


## 1111 — AnalyzeUrl UrlOption Long Gson nextLong boundary parity

- Pinned nullable `serverID:Long?` / `webViewDelayTime:Long?` use Gson's default Long adapter: try `Long.parseLong`, then `Double.parseDouble`, cast to Long and require the Double round-trip to compare equal. This accepts some boundary values that `BigDecimal.longValueExact()` rejects; non-integral fractions still fail the whole UrlOption object.
- Local `longValue` now mirrors `JsonReader.nextLong()` conversion and retains strict typed-field/duplicate validation.
- Added regression source for numeric strings, integral decimals, overflow-boundary behavior and fractional rejection. No Gradle/tests/CI/APK run.


## 1110 — AnalyzeByJSoup ElementsSingle index whitespace and integer parsing

- Pinned `ElementsSingle.findIndexSet()` trims only ASCII characters `<= ' '` at the rule edges and skips only literal spaces during index scanning. NBSP/internal tabs are not whitespace here; `+1` is not an index token; numeric overflow throws through `String.toInt()`.
- Local `LegadoElementIndex` now uses ASCII-only trimming/space handling, rejects plus-sign and Unicode-whitespace pseudo-indexes, preserves overflow exceptions, and accepts ASCII spaces before bracket exclusion markers. SourceRule collection no longer Unicode-trims the whole rule before `ElementsSingle`; `CssRuleEvaluator.selectLegadoStep` also uses ASCII-only trimming.
- Added regression sources for NBSP, tabs, plus sign, overflow, ordinary spaces and bracket exclusion marker spacing. No Gradle/tests/CI/APK run.


## 1109 — AnalyzeUrl UrlOption Gson typed-field and duplicate-field parity

- Pinned Gson 2.14 reads nullable `retry:Int?` through the boxed Integer adapter and `JsonReader.nextInt()`: numeric strings and exact integral decimal/exponent values are accepted; fractions, overflow and incompatible types reject the entire UrlOption object. String fields use the app's `StringJsonDeserializer`: primitives use `asString`, null remains null, and objects/arrays become compact JSON text. Long fields retain the default typed Long adapter.
- Local resolver validates boxed retry/Long fields, preserves StringJsonDeserializer coercion (primitive asString; object/array compact JSON), and streams typed numeric fields in original JSON order so an invalid earlier retry/Long duplicate cannot be hidden by a later value. The dnsIp/resolveIp alias still takes the last occurrence.
- Added regression sources for numeric-string retry, integral decimals, invalid fractional/overflow values, StringJsonDeserializer primitive/object/array coercion and invalid earlier retry duplicate fields. No Gradle/tests/CI/APK run.


## 1108 — WebUrlResolver non-HTTP scheme canonicalization

- Fixed upstream NetworkUtils.getAbsoluteURL(URL, relativePath) returns HTTP(S) absolute URLs and Base64 data URLs early, but resolves other schemes through java.net.URL(baseURL, relativePath). Local WebUrlResolver had an extra URL(relativePath) success shortcut, preserving file:///etc/passwd instead of upstream file:/etc/passwd.
- Removed the generic absolute-URL shortcut; retain the upstream HTTP(S), Base64 data URL and javascript branches, and resolve all other schemes against the base URL. Updated the file URL regression.
- No Gradle/tests/CI/APK run.

## 1107 — SourceRule href/src raw attribute / TOC URL wording / binary redirect metadata

- Fixed a remaining 1105 edge: upstream getResultLast() reads href/src suffixes as raw attributes for default SourceRule and explicit @CSS:; it does not resolve them with JSoup absUrl. SourceRule semantics now normalize HREF/SRC suffixes to ATTRIBUTE while non-SourceRule CSS URL resolution remains unchanged.
- Removed stale TOC error wording that incorrectly required credential-free HTTP(S); added a credential-bearing chapter URL regression alongside the existing next-page case.
- Added a type-response redirect regression: bytes are hex-encoded, but synthetic StrResponse metadata retains the original AnalyzeUrl URL rather than the redirect target, with 200/OK and no response headers/contentType.
- Focused regression source added; no Gradle/tests/CI/APK run. DNS mapped IPv6 remains deferred; HTTP redirect Cookie header/proxy CONNECT/decompression cancellation remain unverified.

## 1106 — SourceRequestFactory URL canonicalization / TOC URL parity

- Normalize ordinary prepared URLs with the already-validated OkHttp HttpUrl.toString(), matching upstream Request.Builder for uppercase schemes and extra authority slashes. Preserve raw URL text when it contains legacy %uXXXX escapes so the later OkHttp request builder retains the pinned escape-charset path.
- Fixed upstream NetworkUtils.getAbsoluteURL uses java.net.URL(base, relativePath), preserving absolute credential-bearing URLs, returning empty for javascript:, retaining data:, and resolving relative/protocol-relative links. Correct the TOC next-page credential test to preserve user-info and remove stale credential-free error wording.
- Added/updated focused regression source. No Gradle/tests/CI/APK run.

## 1105 — Phase 2 CSS root leaf / header JSON strictness / binary response metadata

- CSS root leaf: pinned AnalyzeByJSoup.getResultList() starts with the current root Element and only executes selector stages before the final @ token. With no selector stage, getResultLast() runs on the root: exact text, textNodes, ownText, html, all special tokens; all other tokens including href/src are literal root attributes (not tag selectors and not absolute-URL extraction). Empty intermediate Elements returns empty before getResultLast(). Default div.missing@all is empty; explicit @CSS: .missing@all retains its existing [""] behavior. This corrects the earlier 1086 @href selector conclusion; 1090's exact special-token recognition remains valid but its test context was wrong.
- Source headers: reuse LegadoGsonCompatibility default LEGACY_STRICT Gson and StringJsonDeserializer for BaseSource.getHeaderMap() typed Map parsing. Malformed/fully-lenient-only syntax falls back to default headers; valid null/primitive/object/array values retain upstream stringification.
- AnalyzeUrl type: HTTP type != null reads bytes and returns synthetic StrResponse(url, hex) metadata (200/OK, original AnalyzeUrl URL, no headers/contentType), while preserving raw bytes internally. Data URI synthetic response also exposes no MIME contentType.
- Added/updated focused regression source. No Gradle/tests/CI/APK run. DNS IPv4-mapped IPv6 remains deferred. Historical Run #456 is from 7cd507d and is 330 commits behind current main 88eccda0; its 45 failures are not current-main test evidence. Proxy/redirect/cancellation failure cases are not declared passed and await first-layer revalidation.


- **1104（AnalyzeUrl dnsIp/resolveIp 重复字段顺序）：** 保留 STRICT → LEGACY_STRICT 完整校验，增加顶层 JsonReader 流式读取，按原始 token 顺序取最后出现的 dnsIp/resolveIp；覆盖交错重复、反向交错、末尾 null、嵌套同名字段。未运行 Gradle/测试/CI。

- **1103（WebJS JSON 解码上游 Gson 语义）：** 对齐 getElements null-entry 整体失败、LEGACY_STRICT 语法、getElement Map 数值转换/LinkedTreeMap identity 与 getStringList StringJsonDeserializer；修正相关回归源码与 getElements/getElement 注释。未运行测试/CI。

- **1102（AnalyzeUrl headers JSON-string strictness）：** 固定上游字符串 headers 由默认 GSON（LEGACY_STRICT）解析；本地此前 JsonParser.parseString() fully LENIENT 接受单引号、注释和未加引号 key。现改用 LEGACY_STRICT Gson tree parse，保留 MapDeserializerDoubleAsIntFix 等价数值转换；新增回归源码，未运行测试/CI。
- **1101（纠正 AnalyzeRule / AnalyzeUrl 变量 owner 混淆）：** AnalyzeRule.get() 使用 localBindings → bookName/title 特殊值 → chapter → book → ruleData → source；put() 按 chapter → book → ruleData → source。1098 将 AnalyzeUrl.extraParams 错套到 AnalyzeRule，现已纠正 KDoc 与登记；未实现 Android host，未运行测试/CI。
- **1100（纠正 1097 的 LEGACY_STRICT 回归预期）：** Gson 2.14 LEGACY_STRICT 不等同 fully LENIENT，单引号与未加引号 key 被拒绝；将 1097 回归改为 STRICT 失败后 LEGACY_STRICT 接受大写 TRUE，并增加拒绝 fully-lenient-only 语法测试。生产实现不变，未运行测试/CI。
- **1099（AnalyzeUrl URL-option Gson strictness）：** 固定上游先用 GSONStrict 解析 UrlOption，失败后用默认 GSON（LEGACY_STRICT）重试；本地 JsonParser.parseString() 是 LENIENT，额外接受注释、未加引号 key、单引号等上游拒绝的语法。现改为 STRICT → LEGACY_STRICT 两阶段 Gson，移除单引号预处理；新增 fallback 与拒绝非上游语法回归源码。未运行测试/CI。
- **1098（旧变量 owner 契约记录，已由 1101 纠正）：** 原记录把 AnalyzeUrl.extraParams 错套到 AnalyzeRule.get()，并遗漏 book/source owner；以 1101 的固定上游复核结果为准，不按 1098 旧描述实现。
- **1097（SourceRule @put 非规范 JSON 回退）：** 固定上游先以 GSONStrict 解析 Map<String, String>，失败后以默认 GSON（LEGACY_STRICT）重试；该模式不等同 fully LENIENT，单引号和未加引号 key 会被拒绝。生产实现为 strict + LEGACY_STRICT 两阶段解析及 StringJsonDeserializer 等价转换；1097 回归预期已由 1100 纠正。提交 2a210b07d8a6cb1e4cde47670550c3652237aae1；未运行 Gradle/测试/CI。
- **1096（NativeObject JSONPath 空规则返回值）：** 固定上游 getString("") 返回 null、getStringList("") 返回空列表，均不执行 reader；本地 NativeObject JSON mode 现按 STRING / STRING_LIST 返回相应空值并跳过 callback。新增 scalar/list 空规则回归源码；未运行 Gradle/测试/CI。
- **1095（NativeObject JSONPath getString / getStringList 分离契约）：** 固定上游 AnalyzeByJSonPath.getString() 与 getStringList() 使用不同入口：scalar 仅组合 &&/||，List 结果换行连接，其他值（含 null）调用 toString()；list 组合 &&/||/%%，List 元素逐项字符串化，标量（含 null）成为单元素列表；两者读取异常分别回退空文本/空列表。当前 NativeObjectPayload 增加分离的 typed host callbacks；旧 raw callback 仅保留单一路径转换，遇到组合/内嵌规则且无 typed callback 时 fail-closed，避免伪装成完整上游行为。scalar/list 分别调用对应 callback，replacement 仍由既有 SourceRule 层执行。修正 JSONPath null/List/标量及异常回归预期，新增 typed callback 分流与错误回退测试。JS、属性访问、LinkedTreeMap 与 collection raw/final pipeline 未改。尚无 Android 生产 Rhino host 调用点接入这两个 typed callbacks；新增测试源码未执行。未运行 Gradle/测试/CI，未构建 APK；所有提交带 [skip ci]。

- **1094（AnalyzeUrl useWebView 调用参数语义）：** 固定上游 getStrResponseAwait() 以 this.useWebView && useWebView 决定普通文本请求是否进入 WebView；调用参数 false 时，即使 URL-option webView=true 也走普通 HTTP。现 resolved request factory 增加默认 true 的 useWebView 参数，普通 gateway 透传；有效门禁为 resolved.webView && useWebView。默认行为仍 fail-closed；type != null 二进制旁路不变；普通 HTTP 保留 bodyJs，不执行 webJs；嵌套 java.ajax 保持默认 true。新增 GET/POST、body/headers、bodyJs 与默认拒绝回归源码。未运行 Gradle/测试/CI，不能视为通过。
- **1093（AnalyzeUrl WebView 请求未接入时 fail-closed）：** 固定上游 `AnalyzeUrl.getStrResponseAwait()` 对 `type != null` 的二进制响应先走 `getByteArrayAwait()`，不会进入 WebView；普通文本请求若 `webView=true` 则进入 WebView 分支。当前 Badcat 仅保留 `webView` / `webJs` / `webViewDelayTimeMillis` 元数据，尚无 WebView 宿主执行能力，而 `SourceRequestFactory.create(source, resolved)` 此前丢弃 `webView` 并继续生成普通 OkHttp 请求，造成静默降级。现将 `webView` 传入共享 request factory：仅在 `type == null && webView` 时返回 `UNSUPPORTED_RULE`，在任何 transport 前 fail-closed；`type != null` 保留上游二进制快速路径。新增 factory 回归覆盖普通文本拒绝与 binary bypass，并新增普通 gateway 与嵌套 `java.ajax` 零请求回归。WebView 真正执行仍归第三阶段；测试源码未运行，不代表通过。
- **1092（CSS SourceRule 单层组合分派与 mode-specific analyzer 直达）：** 固定上游 `AnalyzeByJSoup.getStringList()` / `getElements()` 仅调用一次 `RuleAnalyzer.splitRule("&&", "||", "%%")`；各 CSS 分支内部的混合操作符必须保留给 CSS selector 解析，不能递归当成新组合规则。此前本地底层 CSS evaluator 已改为单层 split，但 SourceRule dispatcher 仍先递归 `evaluateCombined()` 再调用 CSS evaluator，形成二次拆分，真实 scalar、URL-list、collection 和配置 selector 路径仍有差异。现将完整表达式直接交给对应 analyzer：CSS 由 `CssRuleEvaluator` 单层拆分；XPath / JSONPath 由各自 evaluator 按上游递归；Regex 保留独立 `&&` stage 运行；generic dispatcher 与 `SelectorLegadoRuleRuntime` 同样按外层 mode 直达，避免 double-split。保留 CSS/XPath selector Failure 立即传播、JSONPath 普通 path-read error 转空结果后 fallback 的既有边界。新增 tokenizer、CSS scalar/collection、SourceRule static/context、generic dispatcher、configured CSS runtime 回归源码。生产提交 `d131ddfa27bf523c45faadfe43f7e6654d4f57b1`、`ccad7e7969d231f5cd256da6760a74e7f980ac66`、`6aa5ce0b690f4b5a2dca57840ffe7b50b8bd41bc`、`16c9a3949de237e694fe81d255b69650ee521a7f`、`0a959543c5ee78c8e9cf725549d4c20ef6b4961a`、`dfae66240e5dfe70bbaf4aa4432c72c0c68d5b7e`、`c949081d6d5ad2c214cad24d2f6df33a3a85d5fd`、`f5fc999bdc2bbff9213725e0d9c11a53ac4ad78d`；测试提交 `77fcb80e2e2a71c25370abbe9f3ff5cc8e72ef51`、`fa7029645aa73e097b7f99438f2954626a03a180`、`1bdd8be707fe8053ffb0130ac90b9ee3dab3be88`、`a5a0c32b19cd0d9a8158b9e422f10e75150bde2d`、`2dae5e2caea4f2eb262c1c6354e9fbf8b61697cd`、`542ebe7233957379556ee035d970b1ae4fde7dd9`。未运行 Gradle/测试/CI。

- **1085（CSS RuleAnalyzer 链式拆分与 raw branch 空白）：** 固定上游 `RuleAnalyzer.splitRule("@")` 先找下一个 `@`，再平衡它之前第一个 `[` / `(`；普通规则只追踪当前括号类型，组外反斜杠不转义 `@`，无后续 `@` 时不提前验证尾部未闭合组。现本地 `splitRuleChain()` 按此算法执行；组合 tokenizer 保留普通分支原始空白，CSS default mode 仅执行上游 `RuleAnalyzer.trim()` 前缀清理，suffix 尾部空白不 trim；显式 `@CSS:` 标量路径使用 `lastIndexOf('@')`。1086 已纠正 leading-@：普通规则开头的 `@` 会被 `RuleAnalyzer.trim()` 移除，不能作为根属性后缀；元素属性通过 `li@data-volume` 读取。生产 `8bef02284ba26bf4776b3361605861d874abfd0b`、`5cbb04fb8692cd07408a03b193d5cff6819d201b`、`84ab8986809d`、`c6c8e58f2a98`、`42efffcb82e4`、`403640bda346`、`f1d53a6f982c`、`23080414b771`、`a0a13c663065`；未运行 Gradle/测试/CI。
- **1086（撤销非上游 root-attribute shortcut）：** 固定上游 `RuleAnalyzer.trim()` 会跳过普通规则开头全部 `@` 与 ASCII 空白；因此 `@href` 规范化为选择器 `href`，不读取当前 root 的 `href` 属性。此前 root-attribute 保留 shortcut 与上游不符，现从 `CssRuleEvaluator.normalizeLegacyRootMarker()` / `resolveStaticSourceRuleLeaf()` 移除；保留元素属性规则 `li@data-volume`。更新 CSS 与 dispatcher 回归验证 `@href` 命中 `<href>` 元素并读取其属性。生产 `b2b0eb40455ab79fbc623f1bf2e8ea47c8c219e7`；测试 `208a69be1bb8e5f05162b6900fd8e68353aac192`、`ab54008998a97a4d04867ae213d8f8e6e86dbabf`。未运行 Gradle/测试/CI。
- **1088（AnalyzeUrl UrlOption WebView delay metadata）：** 固定上游 `UrlOption.webViewDelayTime: Long?` 通过 `max(0, value ?: 0)` 提供非负毫秒值。此前 resolver 只校验 Long 类型但丢弃值；现 `LegadoResolvedUrl.webViewDelayTimeMillis` 保留正值、数字字符串和负值钳制（默认 0）。新增 resolver regression 源码；实际 WebView 延时执行仍归第三阶段。生产 `4aa0d2890d0cf5ce770adf69bcfdeea6fc8673b7`；测试 `a765a00bc7d23e546198568a57251be3c773a2a9`。未运行 Gradle/测试/CI。
- **1089（AnalyzeUrl baseUrl 与 login-header 决策时序纠正）：** 上游构造器 `init` 先以原始 `mUrl` 和 source baseUrl 判定 login headers；`initUrl()/analyzeUrl()` 随后解析 `urlNoOption` 并更新运行时 baseUrl；URL-option JS 仅改写 url，不再更新 baseUrl。现 resolver 保存运行时 `baseUrl = resolvedBaseUrl ?: normalizedBaseUrl`，而 `loginHeaderBaseUrl = normalizedBaseUrl`；gateway 执行 URL-option JS 后只更新 url 与清除 urlForScript。修正 relative/protocol-relative login-header 及 URL-option JS 后 bodyJs baseUrl 回归源码。生产 `ee10be443292e863d8a71d29fb436adfae37f627`、`cd9861d3c21077103e2ac68ed0ecc98f8d050def`；测试 `42d32a67388abf7e5be384177b3c66f79eedad85`、`2d9c53fdcde34649e6627691e83b383192af3a19`、`be5d360d396ec308b8416f86d31b59b3b54b7e86`。未运行 Gradle/测试/CI。
- **1090（CSS default SourceRule leading-@ special mode）：** `RuleAnalyzer.trim()` 去除普通规则开头 `@` 后，`AnalyzeByJSoup.getResultLast()` 仍按最后 token 识别 `text` / `textNodes` / `ownText` / `html` / `all` 等模式；其他 token 按属性名读取。本地此前无 suffix 分支一律读 `element.attr(branchExpression)`，现改为先调用 `parseValueMode()` 再使用统一提取路径，保留末尾空白的精确匹配。新增 `@text` / `@all` regression 源码。生产 `e5be9c12293e0142c8e5341606753ae6ed302323`；测试 `dcb3271ee835991d44e084bdf4f7bc8d97f7d4a2`。未运行 Gradle/测试/CI。
- **1091（CSS getResultLast 模式大小写与 raw branch 尾空白）：** 上游特殊 token `text` / `textNodes` / `ownText` / `html` / `all` 大小写精确匹配；本地 parseValueMode/parseExpression 改为 exact compare。SourceRule default CSS dispatcher 不再经 `resolve()` 整体 trim 分支，而是只做 leading `@`/ASCII whitespace trim，保留 trailing whitespace。新增 XML 大小写属性与 OR fallback raw branch regression。生产 `5afd099e965f6436fe888f920eec01b648759a15`、`c405b9cd1453099447affab8044c70c8824c1032`；测试 `4c2495158feda937047d877f6f3ec025b00a72fe`、`9d007fefdbe3ad6fa2de35c23bff51ff5636fda2`。未运行 Gradle/测试/CI。

- **1084（Dispatcher 显式 `@CSS:` 空规则的数据回退）：** 固定上游 `AnalyzeRule.SourceRule` 对 `@CSS:` 保留 Default mode，并由 `AnalyzeByJSoup.SourceRule` 将空 `elementsRule` 解释为当前 Element 的 `data()`；因此 `getStringList("@CSS:")` 返回元素数据。此前 dispatcher 在 `splitOuterExplicitCss()` 后遇到空表达式直接返回空列表，绕过了已对齐的 `CssRuleEvaluator` 数据回退。现将该分支交给 `CssRuleEvaluator.evaluateFromPayload()`，保留原生 Element data 语义；新增 dispatcher 级 script data 回归。生产提交 `c45163a552297c7e836edb509e4de21c1986d9c5`；测试提交 `e45a4e19432fa05d11c8e08b3a12d68167a505aa`。未运行 Gradle/测试/CI。
- **1083（JSONPath SourceRule 空 getStringList 结果）：** 固定上游 `AnalyzeByJSonPath.getStringList("")` 在构造 RuleAnalyzer 前直接返回空列表。本地 `evaluateSourceRuleFromPayload()` 走 `evaluateInternal(..., allowRulePrefix=false)`，此前把空规则错误映射为 `UNSUPPORTED_RULE` Failure；现仅 SourceRule 路径映射为空列表，通用 selector API 的 blank-rule Failure 保留。新增 SourceRule 空规则回归。生产提交 `932ede8a2f4da6d4f8bea4c5a6b41af3eddb1ed6`；测试提交 `c552e6e015e7fc8db26866f4d947aed977bad0e4`。未运行 Gradle/测试/CI。
- **1082（CSS SourceRule 空 elementsRule 的元素数据回退）：** 固定上游 `AnalyzeByJSoup.getStringList()` 对非空 `ruleStr` 先解析 `SourceRule`；若 `elementsRule` 为空（如 `@CSS:`），返回当前 Element 的 `data()`；只有整个 `ruleStr` 为空才返回空列表。本地 `CssRuleEvaluator.evaluateFromPayload()` 此前把两种情况都当成空集合/错误。现按 `sourceRuleSemantics` 区分：空输入返回空列表，非空 SourceRule 但空 elementsRule 返回 `root.data()`。新增 `@CSS:`、`@@` 与空输入回归。生产提交 `cdcd3e50486b6fedb99df9c63a42addc93605a0a`；测试提交 `4af9527ef88a722f8ad359c78e9f8ace58e025dd`。未运行 Gradle/测试/CI。
- **1081（JSONPath getStringList / getList 内嵌规则语义回归）：** 固定上游 `AnalyzeByJSonPath.getStringList()` 在单一路径时先执行 `innerRule("{$.")`；若有成功替换，直接将替换后的规则文本作为单个字符串项返回，不再二次读取该路径。`getList()` 则直接 `ctx.read<List<Any>>(rule)`，不做 innerRule 插值，读取异常按上游返回空集合。当前 main 的 `evaluateSourceRuleFromPayload()` 与 `evaluateSourceRuleValuesFromPayload()` 已分别实现这两种语义，无需生产代码修改；新增回归锁定两者差异，防止未来把 getStringList 的插值误套到 getList。测试提交 `bed9ad43fd4eff042440bb77ae89a868c4cf1db0`。未运行 Gradle/测试/CI。
- **1080（通用 collection dispatcher `||` 错误传播）：** 固定上游 CSS/XPath collection selector 在已执行分支发生解析异常时直接传播；只有正常空结果才继续 `||`。此前 `LegadoRuleExpressionDispatcher.evaluateCollectionBranches()` 使用 `evaluateNestedResult` 默认设置，可能吞掉 CSS/XPath Failure 并继续 fallback。现启用 `failOnOrBranchError=true`；selector-first Regex fallback 仍保留在单分支 callback 内，只有 callback 最终 Failure 才中断。新增 CSS invalid-first-branch 回归。生产提交 `82a2bb0f072f35eb3ef8c14df45ba73ffce2608c`；测试提交 `aa38751fa0f288174cf66214ebfb6707f087cd87`。未运行 Gradle/测试/CI。
- **1079（SelectorLegadoRuleRuntime CSS/XPath fallback 错误传播）：** 固定上游 `AnalyzeByJSoup` / `AnalyzeByXPath` 对已执行 selector branch 的 parse exception 不做 fallback catch；`||` 只在前一 branch 正常返回空结果时继续。configured selector path 启用 `failOnOrBranchError=true`；JSONPath path-read errors 仍由 adapter 转为 `Success(emptyList())`，空结果 fallback 保留。生产提交 `6421267136f0e0465d90edade4c54473c386ff5b`；测试提交 `1e6bea32b82f6ff4a499a994b21c9b033ee0e418`。未运行测试/CI。
- **1079（SelectorLegadoRuleRuntime CSS/XPath fallback 错误传播）：** 固定上游 `AnalyzeByJSoup` / `AnalyzeByXPath` 对已执行 selector branch 的 parse exception 不做 fallback catch；`||` 只在前一 branch 正常返回空结果时继续。此前 selector-only runtime 使用 `RuleCombinationEvaluator` 默认设置，可能把 CSS/XPath `Failure` 落入后续 branch。现 configured selector path 设置 `failOnOrBranchError=true`；JSONPath path-read errors 由 adapter 转成 `Success(emptyList())`，空结果 fallback 仍保留。测试修正：无效 CSS selector 的 fallback 应 Failure；普通空匹配的 fallback 仍 Success；union error 仍 Failure。生产提交 `6421267136f0e0465d90edade4c54473c386ff5b`；测试提交 `1e6bea32b82f6ff4a499a994b21c9b033ee0e418`。未运行测试/CI。

- **1078（CSS scalar `||` 解析失败立即中断）：** 固定上游 AnalyzeByJSoup 的 CSS selector exception 不会被 fallback 吞掉；失败分支抛错后不会执行后续 `||` 分支。本地 Task 1075 虽最终返回首个 Failure，却先把失败转成空列表交给 `evaluateNested()`，因此仍会继续运行后续分支。现将 scalar CSS 路径改用 `evaluateNestedResult(failOnOrBranchError = true)`，让已执行分支失败立即传播并停止后续分支；collection CSS 路径此前已使用该 fail-fast 入口，无需重复修改。新增组合 evaluator 回归，记录分支访问序列只包含失败的首分支。生产提交 `05f9d0b709245e8534b7e320947b440a96782a39`；测试提交 `8795593670fd0c999789fd0003f4935ceaaa7531`。未运行 Gradle/测试/CI。
- **1077（Dispatcher 跨 SourceRule 分支错误传播）：** 进一步核对固定上游 `AnalyzeRule`：外层 SourceRule 选择 selector mode 后，CSS/XPath selector exception 不会被 `||` 后续分支吞掉；JSONPath 的普通 path-read error 则已在其自身 adapter 转成空结果，仍可按上游 fallback。此前 dispatcher 通用 `evaluateCombined()` 默认允许任何 `EngineResult.Failure` 落入后续 fallback，导致 CSS/XPath 首分支异常可能返回后续成功值。现 dispatcher 所有 SourceRule combined paths 设置 `failOnOrBranchError=true`；JSONPath read errors 仍以 `Success(emptyList())` 进入 fallback，结构/解析异常继续传播。另补齐 XPath scalar `getString` 的 ordered `&&`,`||` splitter，避免提前校验未执行 fallback 分支。新增 dispatcher CSS invalid-first-branch 与 XPath scalar lazy-fallback 回归源码。生产提交 `64dfb9e86704f46eb20f8c0c4c2996f0182598cb`、`bb67d3f451e9a77404e1fe4a61912fe7494cdb73`；测试 `20fa3fa7a45846768b18d213b942f044a3d489a9`、`1a3d8442088c90d762394b5dd0164b589d25f8f2`。未运行测试/CI。

- **1075（CSS scalar `||` selector 异常传播）：** 固定上游 `AnalyzeByJSoup.getStringList/getString/getElements` 不捕获 selector parse exception；错误 fallback branch 不会被后续分支掩盖。此前本地 scalar CSS 在 `||` 中记录首个 Failure 后仍接受后续非空 branch，错误地返回 Success。现只要已执行分支出现 selector Failure 就传播该 Failure；后续 branch 仍遵循上游 `||` 惰性，不会在前一 branch 成功时执行。新增 CSS scalar fallback 无效伪类回归。生产提交 `8cb6930ece9c99a043747a8177ce5646f76a395e`、清理 `5ce6fcfa96b7b466eefe19f70182f055a65fe32d`；测试 `b2a2c8bcde33dd6ceb4f6aae9d9b1222456cbd26`。未运行测试/CI。
- **1076（CSS XML parser 失败回退 HTML）：** 固定上游 `AnalyzeByJSoup.parse(Any)` 对 XML 声明文本尝试 XML parser，只有成功才返回；失败继续 `parseSourceHtml()`。本地此前 XML parser 异常直接向外传播。现改为 `runCatching`，成功返回 XML Document，失败继续原 HTML parser；新增 XML 声明内容仍走 XML parser 的回归源码。生产提交 `49c3824875643b2269d6f5bda80b24d0a0f00f45`；测试 `24a36cef8b422623efd38cced60c879504c73207`。未运行测试/CI。

- **1072（RuleAnalyzer 首个组合符优先与分支惰性解析）：** 固定上游 `splitRule(vararg)` 先在整条表达式中选最早出现的组合符，再只按该组合符拆分；后续分支中的其他组合符仅在递归执行该分支时才解析。本地此前分别扫描 `&&/||/%%` 后再选最早项，可能提前验证后续未执行分支并错误失败。现新增按显式 delimiter 列表执行的上游顺序扫描，并将 JSONPath `getString` /独立 adapter 改为 `&&`,`||` 顺序入口；补充“首个 fallback 成功，后续分支含不完整 selector”回归源码。生产提交 `7e8fba6afcdceb88dd0c11c9aa7ce27b625beb4f`、`157457e98f6c66f8fdd764711f2c11c47e3d79a8`、`455317dfa918f53056fb80f5c0f4cf7fb00119d2`；测试提交 `8d489915e6c7e03818ddd8f01557099368de9082`、`a2d66c88fb`、`a6f559889e`。未运行测试/CI。
- **1073（XPath `||` 分支错误传播）：** 固定上游 `AnalyzeByXPath.getElements/getStringList/getString` 不在分支层吞掉 XPath selector 异常；前一 fallback branch 抛错时，不应继续尝试后续分支。本地 `RuleCombinationEvaluator` 此前允许 `||` 错误落入下一分支。现 XPath 路径启用 `failOnOrBranchError=true`，保留 JSONPath 自身 catch-and-empty 的独立语义；新增无效 XPath fallback 分支回归源码。生产提交 `8ca43abf5a7ba1a41592250ddcc0f8073b4752ab`；测试 `e1a04ed84dac2b0c31cac14e32462fbb3b32b2e9`、fixture 修正 `59d33b699255aa2af80c11dfbdcfcfa007c8e5fc`。未运行测试/CI。
- **1074（XPath XML parser 失败回退 HTML）：** 固定上游 `AnalyzeByXPath.strToJXDocument()` 仅在 XML 声明输入的 Jsoup XML parse 成功时直接返回；若 XML parse 抛错，继续使用 `parseSourceHtml()` HTML parser。本地此前只要以 `<?xml` 开头就直接返回 XML parse，错误时不再回退。现使用 `runCatching` 成功才 return，失败继续 HTML fallback；XML 声明检测也改为 `trim()` 而非仅 `trimStart()`。生产提交 `754a0af1455093afdc1d900cda9fc943774f7a98`。未运行测试/CI。

- **1072（RuleAnalyzer 最早组合符与 OR 延迟分支验证）：** 上游先找最早的 && / || / %%，然后按该操作符切分；后续 || 分支在前序分支已有结果时不会执行。本地多操作符候选扫描此前会分别完整扫描所有分隔符，导致后续未执行分支里的未闭合 selector 抢先报错。现新增带允许分隔符集合的 splitByFirstTopLevelOperator：非 Regex 路径先确定最早操作符，再仅对其之前的 selector 组做上游平衡验证；JSONPath scalar nested getString 和独立合同 adapter 改用此入口。新增 tokenizer、scalar/list evaluator、adapter 回归。生产提交 7e8fba6afcdceb88dd0c11c9aa7ce27b625beb4f、157457e98f6c66f8fdd764711f2c11c47e3d79a8、455317dfa918f53056fb80f5c0f4cf7fb00119d2；测试提交 8d489915e6c7e03818ddd8f01557099368de9082、a2d66c88fbfffe00794c54a9de7a221d53034e2b、a6f559889ed5ed8cc44d22bc28dbdf8d000b3cc8。未运行测试/CI。
- **1071（SourceRule capture mode 按 literal segment 推断）：** 固定上游 `SourceRule.splitRegex()` 对每个非 JS/@get literal segment 单独扫描 `$\d{1,2}`，且只扫描该 segment 第一个 `##` 之前；动态 `{{...}}` / `@get:{...}` token 本身不会因内部 `$1` 改变 mode。此前本地仅扫描整条原始 rule 第一个 `##` 前的文本，会漏掉更早的 `##` / JS token 之后、后续 literal segment 中的 capture group。现按 parsed literal parts 检查，保留 `$0` 的 mode 推断和参数形状，排除动态 token 内的 `$1`。新增两项回归源码覆盖 suffix 后的 literal capture 与 JS token 内 capture 不应触发 Regex。生产提交 `726364bfbabaf876ed45738094a4a4419e9b58b9`；测试提交 `4319a63597b62d15ec8ccdaea97573cd0088efd8`；fixture 修正 `cffbb23ab399369a93d450322e5c24d80a4b4c2f`。未运行测试/CI。

- **1070（RuleAnalyzer selector-specific + lazy balancing）：** 继续对照 `RuleAnalyzer.splitRule()` 与 `chompCodeBalanced/chompRuleBalanced`：上游只在发现分隔符后、且 selector `[` / `(` 位于该分隔符之前时才平衡该组；没有后续分隔符的残缺 selector 会原样交给选择器引擎。上游平衡也不是通用跨类型栈：普通模式只计当前 selector 的开/闭字符；codeMode 另计方括号深度，并只在方括号深度为零时计当前 selector 的括号。本地现采用 selector-specific balance helper，并先比较 separator 与 selector 的位置，避免提前拒绝尾部残缺规则。测试源码覆盖无分隔符的未闭合组、分隔符前/后的未闭合组，以及 codeMode 与普通模式对交叉括号的不同处理。生产提交 `c19e519b`、lazy 修正 `ddb10bb2`；测试提交 `3a062f32`。未运行测试/CI。

- **1069（RuleAnalyzer 顶层分隔符扫描）：** 顶层 `consumeToAny()` / `findToAny()` 不识别反斜杠转义；`splitRule()` 只对 `[` / `(` selector group 执行平衡跳过，不保护普通 `{...}`。本地 tokenizer 此前在顶层跳过转义字符、codeMode 额外保护花括号。现限定反斜杠跳过到 selector group 内，并移除花括号对顶层 operator 的屏蔽。生产提交 `1e7b6ffec90db3e873c62882765eeeda62836087`；测试 `a7bdea552ea934b888c0bf78a4481b3deaf466bc`；注释修正 `6259b84085b4cd85ac561c13e480943dd8c3d8f5`。未运行测试/CI。
- **1068（JSONPath 未解析内嵌规则游标推进）：** 上游 `innerRule()` 在平衡 token 的回调为空时，仍从闭合位置再跳过 `inner.length`；本地此前只跳到 `close + 1`，可能重扫 token 内部 marker。现空结果分支使用 `cursor = close + 1 + marker.length`，成功替换路径不变。生产提交 `67570b30`；测试 `b72928cf`。未运行测试/CI。
- **1067（JSONPath 内嵌规则未闭合恢复）：** 固定上游 `RuleAnalyzer.innerRule("{$.")` 遇未闭合规则时跳过当前 marker 后继续扫描。本地 `JsonPathRuleEvaluator.interpolateEmbeddedRules()` 此前 `close < 0` 直接结束；现改为 `cursor = open + marker.length` 后继续。生产提交 `12f43be3`；测试 `ac834760`。未运行测试/CI。

- **1067（JSONPath 内嵌规则未闭合恢复）：** 固定上游 `RuleAnalyzer.innerRule("{$.")` 遇未闭合规则时跳过当前 marker 后继续扫描。本地 `JsonPathRuleEvaluator.interpolateEmbeddedRules()` 此前 `close < 0` 直接结束；现改为 `cursor = open + marker.length` 后继续，保留 `startX` 和输出拼接。新增首个未闭合、成功替换后未闭合、后续多个有效 marker 三组回归源码。生产提交 `12f43be3`；测试提交 `ac834760`。未运行测试/CI，不代表通过。
- **1066（JSONPath 内嵌规则平衡扫描）：** 固定上游 `RuleAnalyzer.chompCodeBalanced('{', '}')` 同时追踪方括号与外层花括号；只在方括号深度为零时计数外层花括号，并在引号内外都跳过反斜杠后的字符。本地扫描器此前只追踪花括号，遇到 JSONPath filter 中转义的 `]` 或花括号时可能提前结束/错误配平。现按上游扫描顺序实现 `squareDepth` / `braceDepth`、双引号/单引号状态和 ESC 跳过；新增 regex 转义方括号、引号内 `}`、连续内嵌规则回归源码。生产提交 `e6799a69`；测试提交 `c16b6344`、fixture 修正 `8d6ec4f2`。未运行 Gradle/测试/CI，不代表验证通过。
- **1065（CSS record-root Element 类型修复）：** 第一层 Run #452 在 CssRuleEvaluator.kt 报 `Element.body()` 不存在，导致 `:integration-contract:compileKotlin` 失败。该路径的 root 静态类型为 Jsoup `Element`，但此前错误调用 `Document.body()`；现仅当 payload 实际是 `Document` 时取 body 的首个 record child，否则直接使用当前 Element，保持 native Element payload 语义。新增 CSS root-attribute 回归覆盖文本 fragment 与原生 Element。生产提交 `532caa57`；测试提交 `c7097378`。Run #452（Actions ID `49056642912`）失败，测试未执行；本修复尚未验证。
- **1064（RuleAnalyzer 顶层引号与组合分隔符范围）：** 固定上游 `RuleAnalyzer` 仅在平衡 `[]` / `()`（JSONPath code mode 还包括内嵌代码块）时追踪引号；顶层引号不会屏蔽 `&&/||/%%`。本地 tokenizer 此前全局保护顶层引号，现按上游限定 quote scope，新增顶层 `'left && right'` 分隔回归源码。生产提交 `90b10da8`；测试提交 `1dc47d6a`。未运行测试。
- **1063（AnalyzeUrl 内嵌模板分隔、evalJS 参数与本地上限）：** 固定上游 `RuleAnalyzer.innerRule("{{", "}}")` 使用下一个 `}}`，不解析 JavaScript 字符串/正则/注释中的括号；`AnalyzeUrl.replaceKeyPageJs()` 调用 `evalJS(it)`，不传当前 URL 作为 `result`。本地此前使用 JavaScript-aware end scanner 并向 `{{...}}` 注入当前 URL，还额外限制模板/表达式/表达式数/输出大小。现仅 AnalyzeUrl mode 改为 first-`}}`、调用 evaluator 无 result 参数，并跳过 16 KiB/256 KiB/64 KiB/512 项/512 KiB 本地模板限制；Parser-owned 模板仍保留既有限制。生产提交 `770a09c9`、`b40f2254`；测试提交 `3516cf9d`、`cb198e35`。未运行测试；Android Rhino adapter 的 result-null 绑定仍属于第三阶段宿主 ABI，不冒充已完成。
- **1062（AnalyzeUrl page token ASCII trim）：** 固定上游对选中的页码片段使用 `trim { it <= ' ' }`，不会删除 NBSP 等 Unicode 空白。本地此前使用 Kotlin `trim()`，会额外剥除 Unicode whitespace。现改为 ASCII `<= ' '` 清理，新增 NBSP 页码回归源码。生产提交 `35be0c2f`；测试提交 `1a5161bf`。未运行测试。
- **1061（RuleAnalyzer 表达式长度）：** 固定上游 `RuleAnalyzer.splitRule()` 不限制表达式长度；本地共享 `RuleExpressionTokenizer` 曾拒绝超过 16 KiB 的规则，在组合选择器进入 CSS/XPath/JSONPath 前就截断上游可执行范围。现移除该人为长度上限，新增 16 KiB 以上组合表达式回归源码。生产提交 `618fd054`；测试提交 `58160480`。未运行测试。

- **1060（AnalyzeUrl page token 惰性尖括号匹配）：** 固定上游 `pagePattern = Pattern.compile("<(.*?)>")` 的惰性匹配允许 token 内容包含额外 `<`；本地 `Regex("<([^<>]*)>")` 额外排除内部尖括号。现对齐 matcher，并新增 page=1 嵌套尖括号回归源码。生产提交 `7063c591`；测试提交 `9b3add10`。未运行 Gradle/测试/CI，不代表验证通过。

- **1059（AnalyzeUrl URI 预编码与最终 query suffix 一致性）：** 1058 修正最终请求 first-`?` 编码后，发现 URL resolver 预编码仍先按 `#` 截断，raw query 恢复也遗漏 fragment 后缀，导致 `?q=中文#chapter` 在最终阶段可能把 `%` 双重编码，且 URL-option JS 输入不完整。现统一按第一个 `?` 编码/恢复整个后缀并保留空 query marker；新增 resolver 三项与 gateway JS→transport 端到端回归源码。生产提交 `9d182fb0`；resolver 测试 `a1838885`；gateway 测试 `11a9bbe6`。未运行 Gradle/测试/CI，不能视为验证通过。

- **1058（AnalyzeUrl GET/HEAD query 与 fragment 分割顺序）：** 固定上游先取第一个 `?`，把其后全部文本（包括其后的 `#fragment`）交给 `analyzeQuery()`；OkHttp `encodedQuery()` 再将 query 安装在 fragment 前。`...?q=x#chapter` 会把 `#chapter` 编为 query 的 `%23chapter`；`...#chapter?q=x` 会把 query 移到 fragment 前；空 `?` 保留。本地此前先按 `#` 截断 query，现已按 first-`?` 语义修正，并新增三项回归源码。生产提交 `bd736576`；测试提交 `491928b6`，HEAD 覆盖扩展 `eb9870c3`。未运行 Gradle/测试/CI，不能视为验证通过。

- **1057（AnalyzeUrl URL-option headers 数值反序列化分支）：** 固定上游 `UrlOption.headers` 为 `Any?`；直接 JSON object 经 Gson `ObjectTypeAdapter` 使用 `LONG_OR_DOUBLE`（如 `3.0` 保留为 Double，header 文本为 `3.0`），JSON-string headers 经 `getHeaderMap()` 重新解析为 `Map<String, Any>` 并命中 `MapDeserializerDoubleAsIntFix`（如 `3.0` 转 Long，header 文本为 `3`）。本地此前统一使用 Map adapter 数值投影，导致直接对象格式被改写。现按输入形态分流并新增回归源码。生产提交 `eab9e6af`；测试提交 `e2b98955`，fixture 修正 `cb1ab243`。未运行 Gradle/测试/CI，不能视为验证通过。

- **1056（AnalyzeUrl POST body JSON/XML 识别边界）：** 固定上游 `String.isJson()` 仅检查 trim 后 `{...}` / `[...]` 首尾字符，不解析 JSON；`String.isXml()` 要求 trim 后同时以 `<` 开头、`>` 结尾。本地此前用 Gson 真解析 JSON，且 XML 只检查 startsWith(`<`)，会对 malformed-but-bracketed JSON 误做表单编码，并把未闭合 XML 误判为 XML。现按上游边界检查，新增 malformed JSON object/array、incomplete XML 与完整 XML 回归源码。生产提交 `83eb6f60`；测试提交 `a5bd660c`。未运行 Gradle/测试/CI，不能视为验证通过。

- **1055（AnalyzeUrl 内嵌模板与 AnalyzeRule 变量语义分离）：** 固定上游 `AnalyzeUrl.replaceKeyPageJs()` 对每个 `{{...}}` 直接调用 `evalJS()`；URL 阶段不把 leading-@ 表达式改派 AnalyzeRule，也不执行 AnalyzeRule `@get/@put`。本地 gateway 此前复用 parser 模板路径，导致两种语义串线。现增加 `analyzeUrlMode`：URL 模板始终走 JavaScript、跳过持久变量展开；gateway 仅对 `{{` 调用该阶段；parser-owned 模板保持原语义。新增 helper/gateway 回归源码。生产提交 `448e65c8`、`4aef75a7`、`7885908b`、`5b3192cc`、`2c9cc153`；测试提交 `1bb706f5`、`0a3046a3`。固定上游与 GitHub 回读完成；未运行 Gradle/测试/CI，不代表验证通过。

- **1054（AnalyzeUrl method/retry 默认值与旧合同记录复核）：** 对照当前 `main` 的 `LegadoUrlResolver`、`SourceRequestFactory`、`SourceHttpRequest` 与 `OkHttpSourceRequestClient`，确认普通请求仅 POST→POST、HEAD→HEAD、其余方法→GET；binary `type` 请求的 HEAD→GET；`retryCount` 默认 0，显式次数原样传递，transport 仅对可重试的已完成 HTTP 响应（非成功且非 3xx）按次数重试并关闭响应，不额外增加应用层 I/O retry，OkHttp 自带 `retryOnConnectionFailure` 仍启用。**未发现当前源码缺口**；修正 PoC-3 合同映射中仍声称支持额外 method、retry 默认 1，以及误称 `js/bodyJs`、`dnsIp/type` 被静默丢弃的过期条目。仅文档修正；未运行 Gradle/测试/CI，不能视为验证通过。

- **1053（AnalyzeRule Regex 资源限制上游一致性）：** 固定上游 `AnalyzeByRegex.getElement/getElements` 与 `AnalyzeRule.replaceRegex` 不限制输入长度、正则长度、`&&` 阶段数、匹配数、捕获组数、替换输出长度或执行时间。本地 SourceRule 专用入口此前套用 8 MiB、2,000 字符、8 阶段、10,000 匹配、64 捕获组和 250 ms 上限，会拒绝上游可执行的书源。现 `evaluateSourceRuleRows`、`evaluateSourceRuleElementRow` 与 `replaceSourceRule` 按上游直接执行；通用非 SourceRule helper 与净化 URL matcher 仍保留独立限制。新增超限输入/表达式/阶段/匹配/捕获组/替换输出回归源码。**风险：** 恢复上游行为会重新暴露灾难性回溯、长时间占用 CPU 与大结果集内存耗尽风险；这是明确的兼容性取舍。生产提交 `142a56093883f8fae8d771e9417f595dea5f1534`、`17b8301c32ec2bc1748ec86f78b952c13e2fee0a`；测试提交 `20e9aae3b46f3cd038fdd427fccf7d3ac7908705`、`323b7daecac487d425de989cb40e4b18220d51d1`。固定上游源码与 GitHub diff 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

- **1052（AnalyzeRule Regex 多段无匹配短路）：** 固定上游 `AnalyzeByRegex.getElement/getElements` 在每一段 `&&` 执行前先检查 `matcher.find()`；中间阶段没有匹配时立即返回 null/空集合，不会把空字符串传给下一段继续匹配。本地 `evaluate`、`evaluateScalar`、`evaluateRowsWithStages` 和 `evaluateSourceRuleElementRow` 此前在中间阶段无匹配时仍继续下一段；当第一段无匹配而下一段能匹配空输入时，会凭空生成结果。现四条执行路径均在中间阶段匹配数为 0 时按各自上游结果形状短路；新增回归源码覆盖普通 collection、scalar、capture rows、SourceRule rows 和 SourceRule element row。生产提交 `1f0e6a30bca2087786a812a0a22134582da96f31`；测试提交 `360455a4b6363699f259d1809f3e77b39fb08c75`。固定上游源码对照与 GitHub diff 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

- **1051（AnalyzeUrl enabledCookieJar nullable 语义）：** 固定上游 `AnalyzeUrl` 初始化 `enabledCookieJar = source?.enabledCookieJar == true`；只有严格为 `true` 才启用 CookieStore，`false`、显式 `null` 或无 source 都禁用。本地 `SourceRequestFactory` 原先使用 `source.enabledCookieJar != false`，会把显式 `null` 错误当作启用。现改为 `== true`，新增 `null` 回归测试；已有 true 默认和 false 测试共同覆盖三态。生产提交 `51f8847d5f1a4871a61aebee511dba2c1b7279ca`；测试提交 `5a09c34c0fc3e438515f9990f28a136029cac8dd`。固定上游源码对照和 GitHub 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

- **1050（AnalyzeRule 默认 CSS HTML 解析器上游语义）：** 固定上游 `AnalyzeByJSoup.parse(doc: Any)` 对非 Element/JXNode 的文本输入使用共享 `parseSourceHtml()`；该解析器将 HTML namespace 的标签设为 self-closing，尤其让书源常见的 `<a/>` 立即闭合。本地 CSS payload parser 此前使用默认 Jsoup HTML parser，会忽略非 void 标签的 self-closing 标记，导致 `<a/>tail<a>two</a>` 等旧书源 HTML 的 DOM 结构与上游不同。现 CSS HTML 文本解析改为 pinned `TagSet.Html + Parser.htmlParser().tagSet(tags)`，XML 仍走 XML parser，并保留本地 baseUri；新增 JS 返回 HTML 字符串后进入 CSS scalar/list SourceRule 的回归源码。生产提交 `5e56ccd6eadb0afaa7d9890d8a2f205f9e472f10`、`48b941f8ea10ec543da75fb57f07b7756c25bf60`；测试提交 `ca0522b7f4168bfe471fe45ff6be419c40980a0e`。固定上游源码对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

- **1049（AnalyzeRule 默认 CSS 原生 DOM payload 传递）：** 固定上游 `AnalyzeByJSoup.parse(doc: Any)` 对 `Element` 直接复用、对元素型 `JXNode` 使用其 `asElement()`，其他类型才按 `toString()` 解析。本地 context-enabled scalar/list SourceRule 默认 CSS 分支此前统一从 `SourceDocument.body` 重建 DOM，JS 返回的 Element/JXNode 会丢失原节点上下文。现将 `CssRuleEvaluator` 的 scalar 选择路径重构为基于既有 root Element 执行，并新增 `evaluateFromPayload()`；dispatcher scalar/list 两条默认 CSS 分支均直接传递原生 payload，普通文本输入仍保留原 URL baseUri。新增 JS→JXNode→CSS scalar/list 回归源码。生产提交 `4ab737882f39747388b5507eef203f3009effc1a`、`551eaad8a2eb5115cf25cbe4206a731223e174c3`；测试提交 `d80f753cedd36e3f005aaa4cfd264c80dfd9fe4f`。固定上游源码对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

- **1048（AnalyzeRule JS→XPath 原生 payload 传递）：** 固定上游 `AnalyzeByXPath.parse(doc: Any)` 对 `JXNode`（元素节点保持原节点）、Jsoup `Document`、`Element`、`Elements` 有专门分派，其他类型才按 `toString()` 解析。本地完整 scalar/list SourceRule dispatcher 此前将中间值写入 `SourceDocument.body` 后调用仅接受文本的 XPath 入口，导致 JS 返回的原生 `JXNode` 丢失节点上下文。现新增 payload-aware XPath scalar/list 入口：scalar 复用 `AnalyzeByXPath.getString` 的 `&&/||` 语义，list 复用原生节点选择并映射 `asString()`；两条完整 SourceRule 链均直接传递当前 payload。新增 JS→JXNode→XPath scalar/list 回归源码。生产提交 `6631e36ab37f6021e92f55fa16ad79f798ea6e14`、`3a76d2da772670b75f65ed840d0ddb8c7bb49b37`；测试提交 `d6dc628ece6f85264b5ebc7cd79aa1ed38c6f7cf`、`ecefb5a3687b169e763c039966062867c52e3ef8`。固定上游源码对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

- **1047（AnalyzeRule JS→JSONPath 原生 payload 传递）：** 固定上游 `AnalyzeByJSonPath.parse(json: Any)` 对非 String 输入直接 `JsonPath.parse(json)`；JS SourceRule 返回的 Map/List 会原样作为下一 JSON SourceRule 的输入。本地 scalar/list 链此前把中间 `Any` 转成 `current.toString()` 塞进 `SourceDocument.body`，Kotlin Map/List 文本不是 JSON，导致 `@Json:` 后续阶段解析失败或取空。现新增 payload-aware JSON scalar/list 入口，并让两条完整 SourceRule 链将当前原生值直接交给 JSONPath；新增 JS→Map→JSON scalar、JS→List<Map>→JSON list 回归源码。生产提交 `2ce9210a026bc8b9162f2200456e53126e9c617d`、`b1c71e3454e88d3835be8b5e55583371c88d72bd`、`f13d9e1681a3111e91139dbba21ba77ba93e45ff`；测试提交 `ba0e608c04411df190504f3a62f93269c21285e9`。固定上游源码对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

- **1043（AnalyzeRule `@put` 非 primitive JSON 值投影）：** 对齐固定上游 `StringJsonDeserializer`；本地 parser 现保留数组/对象的紧凑 JSON 文本，新增数组、primitive、null 回归源码。仅源码回读，未运行测试/CI。

- **1042（BaseSource 登录头同站门禁与 URL-option 覆盖顺序）：** 已实现原始 mUrl 同站判断、relative/baseUrl fallback、registrable-domain fail-open、source/default → login → URL-option 精确键名合并；跨站不自动带 saved login headers，显式 URL-option headers 保留；保留 1041 headerMapF bypass。新增模型/解析器/factory/session 桥接与回归源码；未运行测试，未验收。

- 第三类登记范围：0601–1113，共 513 条。
- 历史记录混合包含 Actions 运行、代码提交、测试和审计任务；纳入序号不是 Actions 次数，也不是通过数量。已取消的 Actions 运行不列入必读摘要。
- 原四册逐条历史文件已删除，当前只保留简表；Git 历史仍保留删除前版本。

## 历史索引锚点（1043–1056；最新登记见文件顶部 1113）

- **1056（AnalyzeUrl POST body JSON/XML 识别边界）：** 固定上游 `String.isJson()` 仅检查 trim 后 `{...}` / `[...]` 首尾字符，不解析 JSON；`String.isXml()` 要求 trim 后同时以 `<` 开头、`>` 结尾。本地此前用 Gson 真解析 JSON，且 XML 只检查 startsWith(`<`)，会对 malformed-but-bracketed JSON 误做表单编码，并把未闭合 XML 误判为 XML。现按上游边界检查，新增 malformed JSON object/array、incomplete XML 与完整 XML 回归源码。生产提交 `83eb6f60`；测试提交 `a5bd660c`。未运行 Gradle/测试/CI，不能视为验证通过。

- **1053（AnalyzeRule Regex 资源限制上游一致性）：** 固定上游 `AnalyzeByRegex.getElement/getElements` 与 `AnalyzeRule.replaceRegex` 不限制输入长度、正则长度、`&&` 阶段数、匹配数、捕获组数、替换输出长度或执行时间。本地 SourceRule 专用入口此前套用 8 MiB、2,000 字符、8 阶段、10,000 匹配、64 捕获组和 250 ms 上限，会拒绝上游可执行的书源。现 `evaluateSourceRuleRows`、`evaluateSourceRuleElementRow` 与 `replaceSourceRule` 按上游直接执行；通用非 SourceRule helper 与净化 URL matcher 仍保留独立限制。新增超限输入/表达式/阶段/匹配/捕获组/替换输出回归源码。**风险：** 恢复上游行为会重新暴露灾难性回溯、长时间占用 CPU 与大结果集内存耗尽风险；这是明确的兼容性取舍。生产提交 `142a56093883f8fae8d771e9417f595dea5f1534`、`17b8301c32ec2bc1748ec86f78b952c13e2fee0a`；测试提交 `20e9aae3b46f3cd038fdd427fccf7d3ac7908705`、`323b7daecac487d425de989cb40e4b18220d51d1`。固定上游源码与 GitHub diff 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

## 上一项登记：1049

- **1049（AnalyzeRule 默认 CSS 原生 DOM payload 传递）：** 固定上游 `AnalyzeByJSoup.parse(doc: Any)` 对 `Element` 直接复用、对元素型 `JXNode` 使用其 `asElement()`，其他类型才按 `toString()` 解析。本地 context-enabled scalar/list SourceRule 默认 CSS 分支此前统一从 `SourceDocument.body` 重建 DOM，JS 返回的 Element/JXNode 会丢失原节点上下文。现将 `CssRuleEvaluator` 的 scalar 选择路径重构为基于既有 root Element 执行，并新增 `evaluateFromPayload()`；dispatcher scalar/list 两条默认 CSS 分支均直接传递原生 payload，普通文本输入仍保留原 URL baseUri。新增 JS→JXNode→CSS scalar/list 回归源码。生产提交 `4ab737882f39747388b5507eef203f3009effc1a`、`551eaad8a2eb5115cf25cbe4206a731223e174c3`；测试提交 `d80f753cedd36e3f005aaa4cfd264c80dfd9fe4f`。固定上游源码对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

## 上一项登记：1048

- **1048（AnalyzeRule JS→XPath 原生 payload 传递）：** 固定上游 `AnalyzeByXPath.parse(doc: Any)` 对 `JXNode`（元素节点保持原节点）、Jsoup `Document`、`Element`、`Elements` 有专门分派，其他类型才按 `toString()` 解析。本地完整 scalar/list SourceRule dispatcher 此前将中间值写入 `SourceDocument.body` 后调用仅接受文本的 XPath 入口，导致 JS 返回的原生 `JXNode` 丢失节点上下文。现新增 payload-aware XPath scalar/list 入口：scalar 复用 `AnalyzeByXPath.getString` 的 `&&/||` 语义，list 复用原生节点选择并映射 `asString()`；两条完整 SourceRule 链均直接传递当前 payload。新增 JS→JXNode→XPath scalar/list 回归源码。生产提交 `6631e36ab37f6021e92f55fa16ad79f798ea6e14`、`3a76d2da772670b75f65ed840d0ddb8c7bb49b37`；测试提交 `d6dc628ece6f85264b5ebc7cd79aa1ed38c6f7cf`、`ecefb5a3687b169e763c039966062867c52e3ef8`。固定上游源码对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

## 上一项登记：1047

- **1047（AnalyzeRule JS→JSONPath 原生 payload 传递）：** 固定上游 `AnalyzeByJSonPath.parse(json: Any)` 对非 String 输入直接 `JsonPath.parse(json)`；JS SourceRule 返回的 Map/List 会原样作为下一 JSON SourceRule 的输入。本地 scalar/list 链此前把中间 `Any` 转成 `current.toString()` 塞进 `SourceDocument.body`，Kotlin Map/List 文本不是 JSON，导致 `@Json:` 后续阶段解析失败或取空。现新增 payload-aware JSON scalar/list 入口，并让两条完整 SourceRule 链将当前原生值直接交给 JSONPath；新增 JS→Map→JSON scalar、JS→List<Map>→JSON list 回归源码。生产提交 `2ce9210a026bc8b9162f2200456e53126e9c617d`、`b1c71e3454e88d3835be8b5e55583371c88d72bd`、`f13d9e1681a3111e91139dbba21ba77ba93e45ff`；测试提交 `ba0e608c04411df190504f3a62f93269c21285e9`。固定上游源码对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

## 上一项登记：1046

- **1046（AnalyzeRule 捕获组非字符串 List 元素类型语义）：** 固定上游 SourceRule.makeUpRule() 将结果按 List<String?> 读取捕获组；List 元素按 String 类型访问，null 不插入文本，非字符串元素不会被主动 toString() 转换；非 List 输入仍回退原始 $n token。本地此前使用 List<*> 并调用 toString()，额外接受并字符串化任意对象。现改为 List<String?> typed access；新增 null 捕获与非字符串元素类型转换失败的回归源码。生产提交 167045d796dd4f56c61b7662f808b7de112f834e；测试提交 8f6bd0a79a3d8de799c061c251a66887e9dd3785。固定上游静态对照与 GitHub 回读完成；未运行测试/Gradle/CI。

## 上一项登记：1045

- **1045（AnalyzeRule `$01` 前导零捕获编号回退）：** 固定上游 `splitRegex()` 将 `$01` 的数字部分解析为索引 1，但仍把原始 token `$01` 存入 `ruleParam`；`makeUpRule()` 在输入不是 List 时回退插入原 token，因此结果保留 `$01`。本地 parser 此前只保存规范化索引 `1`，preparer 回退时会错误输出 `$1`。现改为保留原始捕获 token，执行列表捕获时再解析索引；新增 parser/preparer 回归覆盖 `$01` 对 List 与 scalar 的不同结果。仅固定上游静态对照与 GitHub 回读；测试未执行。

## 上一项登记：1044

- **1044（AnalyzeRule `$0` 参数计数与 NativeObject 快捷分支）：** 固定上游 `SourceRule.splitRegex()` 会把每个 `$n`（包括 `$0`）记录为独立 ruleParam；仅索引大于 0 的项作为 capture 引用替换，`$0` 仍按普通字面文本保留，但计入 `getParamSize()`。本地 parser 此前将 `$0` 与相邻字面量合并，导致 `NativeObject` 的 `getString/getStringList` 可能误走 property lookup，而非在参数数大于 1 时返回展开规则。现保留独立 literal part，新增 parser 与 NativeObject list 回归源码。仅固定上游静态对照和 GitHub 回读；未运行 Gradle/测试/CI。

## 上一项登记：1043

- **1043（AnalyzeRule `@put` 非 primitive JSON 值投影）：** 固定上游 `StringJsonDeserializer` 对 JSON primitive 使用 `asString`、null 映射为空值（随后 `getString(null)` 写入空字符串）、对象/数组映射为紧凑 JSON 文本。本地 `LegadoSourceRuleParser` 此前忽略数组值，导致 `@put:{"items":[1,"two",null]}` 丢失变量；现按上游投影保留 object/array JSON 文本（当前 `@put` 正则语法可直接覆盖数组；嵌套对象值仍受上游相同捕获语法限制）。新增 parser 回归覆盖数组、primitive、null。仅源码静态对照与 GitHub 回读；未运行 Gradle/测试/CI。

- **1041（AnalyzeUrl 显式 `headerMapF` / `proxy` 兼容修复，含获准跨阶段桥接）：** 已将非 null override（含空 map）与 null/解析失败区分；override 整体替代 source headers、默认 UA 和 saved login headers。精确小写 `proxy` 只从选中的 headerMapF/source map 提取，URL-option `proxy` 保留普通 header。新增 factory、login-session、Rhino connect 回归源码并接入生产桥接；GitHub 回读完成，未运行测试/CI，不能报通过。

- **1040（AnalyzeUrl 显式 `headerMapF` 覆盖语义审计；审计完成，桥接修复延后第三阶段）：** 固定上游 `AnalyzeUrl` 构造器先执行 `(headerMapF ?: source?.getHeaderMap(hasLoginHeader && isLoginHeaderSite(mUrl)))`，因此任何非 null `headerMapF`（包括空 Map）整体替代 BaseSource source headers、默认 User-Agent 与 login headers；null 才回退 BaseSource headers。选中的 map 中精确小写 `proxy` 在初始化时提取为代理配置并从普通 header 移除；之后 URL-option `headers` 仍按精确键名写入/覆盖该 map。固定上游 `JsExtensions.ajax(url)`、`connect(url)` 不传 `headerMapF`，应继承 source headers；`connect(url, header, timeout)` 将可解析 JSON header map 作为非 null override 传入，`{}` 也会清空 BaseSource headers，null/解析失败则回退 source headers。当前本地 `RhinoSafeSourceJavaExtensions.connect(url, headers)` 将 `null` 与 `{}` 都解析成空 Map，再经 `RhinoSourceScriptRuntime.sourceHttpRequest` → `BadcatReadingEngineFactory` → `SourceRequestFactory.create`；factory 始终合并 source headers 与显式 headers，故非空 override 仍错误保留 source headers，空 override 也无法表达“清空”。`java.ajax(url)` 无显式 header-map 参数，继承 source headers 属正确方向，不应误改为 override。该缺口位于 Rhino Java bridge 与 login-session policy 的联动：若仅修改 request factory 而不同时抑制 `SourceLoginSessionRequestClient` 注入的 login headers，仍无法复现上游完整 override 语义。因此本轮只完成静态审计，不改产品代码/测试，不提前进入第三阶段。无 Gradle、测试、CI、APK、服务器操作；原版 APK/数据保持只读。

- **1039（AnalyzeUrl 默认 User-Agent 与 URL-option header 顺序）：** 固定上游 BaseSource.getHeaderMap() 先解析 source headers；若不存在任何大小写变体的 User-Agent，先插入 AppConfig.userAgent；再按 hasLoginHeader 与初始 URL 同站判断合并 login header；AnalyzeUrl.analyzeUrl() 最后按精确键名应用 URL-option headers。此前本地 transport 在所有 headers 合并后才尝试补默认 UA，导致仅提供小写 user-agent 的 URL-option header 错误抑制默认 UA。现为 SourceHttpRequest 增加显式默认 UA 插入时序标记：默认 UA 在 URL-option headers 之前加入；精确 User-Agent option 替换默认值，大小写不同的 option key 与默认 UA 并存；直接 transport 调用保留原 fallback。新增 factory 与真实 socket transport 回归源码。生产提交 ba3ad8d5e98d1a7d3db0161bcf7fd67b99b80dd5、6542b08f7bf4a90a1b5ab9a7e988ea7db58326ab、3bea0e1da8d22929de2b5d24fe6cb6415aa14623；测试提交 a8ef49ac00402aabe305d92ea8d73064942f7139、bfae02067e7cba02f99946ed29e24d527a5e45c5。固定上游对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不视为验证通过。**阶段边界：** 当前 SourceLoginSessionRequestClient 仍把 login headers 以大小写不敏感方式在 URL-option headers 之后覆盖，并未实现上游 isLoginHeaderSite() 同站门禁；动态 source header JS 与 putLoginHeader() 的 CookieStore side-effect 也尚未接入。这些属于第三阶段 BaseSource/Rhino host adapter，不在本次第二阶段改动范围，必须在第三阶段按固定上游一并修正。
- **1038（AnalyzeUrl source header JSON null 值）：** 固定上游 `BaseSource.getHeaderMap()` 使用 `StringJsonDeserializer`，JSON null 先成为 nullable String；`AnalyzeUrl.init()` 再对 header entry 的 value 调用 `toString()`，因此最终请求头值为字面字符串 `"null"`，并非拒绝整份书源。此前本地 `SourceRequestFactory.parseHeaders()` 主动拒绝 null header value，导致上游可运行的书源被判为 `INVALID_SOURCE`。现改为将 JSON null 映射为 `"null"`，保留 primitive `asString`、object/array 紧凑 JSON 字符串行为；新增回归覆盖 null `User-Agent` 与普通 header。另核对 `HttpHelper` 的 User-Agent sentinel：值为 `"null"` 时移除该头，不添加默认 UA，本地 transport 已有相同分支，无需重复改造。生产提交 `5389a073130e6c78b6037deb8b7c142b15b8a709`；测试提交 `ddf8489868df3d9daa1f91b556ce81f880726b0a`。固定上游对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不视为验证通过。
- **1037（AnalyzeUrl POST Content-Type 精确键名与空白分支）：** 固定上游 `AnalyzeUrl` 用 `headerMap["Content-Type"]` 精确键名决定是否 `analyzeFields`（`isNullOrEmpty`），请求阶段则按 `encodedForm 非空 || body.isNullOrBlank()` 选择 `postForm`，否则仅对精确且非空白的 Content-Type 使用自定义媒体类型，剩余情况走 `postJson`。此前本地 encoder 用 `isNullOrBlank`，把空白 Content-Type 当作缺省并错误 form 编码；transport 又忽略大小写查找 Content-Type、对空白值也当作显式媒体类型，并以 `toMediaTypeOrNull` 静默吞掉非法媒体类型。现统一精确键名、区分 empty 与 blank，空 body 固定 form，whitespace-only exact Content-Type 保留原 body 并走 JSON media；form media 使用上游无 charset 的 `application/x-www-form-urlencoded`，JSON 使用 `application/json; charset=UTF-8`，非法媒体类型按上游抛错。新增 factory 与真实 socket transport 回归源码。另复核 retry：0988 已覆盖 Int 字段数字/default coercion，0989 已覆盖 status retry 在 body 消费前、IO failure 不重试；当前实现已覆盖，本轮不重复改造。生产提交 `607f708994a51b56bb9254463d535ef4c2dc0200`、`5286bf7670e2c84b6fc39a13b34632d0401218b2`；测试提交 `b6a9f760b0722077f1c71186e112217beed00d4a`、`232e795f923eb9a79443764469b563517ee65612`。固定上游对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不视为验证通过。
- **1036（AnalyzeUrl charset 惰性校验与 dnsIp alternate 顺序）：** 固定上游 `UrlOption.charset` 只在实际 query/form 编码时被 `encodeParams` 使用；AnalyzeUrl 先运行 URL-option `js`，之后才对最终 URL/body 编码。本地此前在 resolver 与 request factory 无条件校验 charset，并在 URL-option `js` 前用指定 charset预编码中间 URL，导致无参数请求、JSON/XML/显式 Content-Type body、或由 URL js 删除 query 的请求也错误失败。现将中间 URL 编码降为 URI-safe 预处理，遇非法 charset仅用 UTF-8 暂存；真正的 post-js query/form 编码仍按指定 charset校验，且编码异常保留为 AnalyzeUrl 初始化阶段失败，不被 `isTest` 转成合成 HTTP 响应。另对齐 `@SerializedName(value="dnsIp", alternate=["resolveIp"])`：两别名同时出现时按 JSON 出现顺序由最后一个值生效，不再固定优先 `dnsIp`。新增 resolver、factory、gateway 回归源码。生产提交 `a420125a8dd6317f48d995577e4e2d32d2bd8747`、`f59349d83490fec4b3097cf3aa12578507bf8730`、`12779fcf7fa4e9e0fbc23e2d2ef0ce8bd0d75cad`、`a0e858e23e0f824e24e915bf839f80a4431c9508`、`b3e3292326d5d1814904095a4de505aa494f8503`、`a6fc865ce8a283958e48c54c24855c703f59f7d8`；测试提交 `3cbc2b1c1098ac3d29ccc9b6b875f25990df8a1e`、`1c3f17d74b4c0970712d7fcf5b5c5323582627f8`、`1ea900c5f74a38bbc439d4c0b938cb25a5aecbb4`、`12779fcf7fa4e9e0fbc23e2d2ef0ce8bd0d75cad`、`5415fe1049be66e34d4b38e5e055c15d844bc483`、`a9b6056e0c8d42c844516b20bb3a8710a10e2ca5`。固定上游对照及 GitHub 回读完成；未运行 Gradle/测试/CI，不视为验证通过。
- **1035（AnalyzeUrl JSON body Gson Any 往返序列化）：** 固定上游 `UrlOption.body` 在 JSON object/array 输入时由 Gson `Object` adapter 读成 `LinkedTreeMap/List` 与 `LONG_OR_DOUBLE` 数值，再由 `getBody()` 通过项目 `GSON.toJson()` 重新序列化（pretty printing、禁用 HTML escaping、保留插入顺序、默认省略对象 null 字段）。本地此前直接返回 `JsonElement.toString()`，会保留 `1.00`/`1e3` 原始数字字面量并输出紧凑 JSON，和上游请求体不同。现按 `LONG_OR_DOUBLE` 转换为 Long/Double、使用插入顺序 Map，并按上游 GSON 配置重新序列化；普通 String body 仍原样保留。新增 JSON object body 与 String body 回归源码。生产提交 `4565f341ead189538dcad487fc7c3e57f9295cd3`；测试提交 `19b5d7ec8b31154284322975d8ca2c560bc87e06`、`781e074190cf4b411f331d2af59c6eb1efd7c3f6`。静态对照与源码回读已完成；未运行 Gradle/测试/CI，不视为验证通过。
- **1034（AnalyzeUrl UrlOption Long 字段精确整数转换）：** 固定上游 `UrlOption.serverID/webViewDelayTime` 为 `Long?`，由 Gson 的 Long adapter 解析；本地此前使用 `JsonPrimitive.asLong`，对 `42.5` 等数值可能截断为 `42`，未能按上游拒绝整个 URL-option 对象。现改为 `toBigDecimal().longValueExact()`，只接受范围内精确整数，保留 `42.0 → 42L`，拒绝小数与 Long 溢出；增加 serverID/webViewDelayTime 的回归源码。生产提交 `6b928230c7a10cce5f9f23ce16e6995e6b75ec13`；测试提交 `59dd4541ef874a564d9bb3609afba3cef8810032`。静态对照与源码回读已完成；未运行 Gradle/测试/CI，不视为验证通过。
- **1033（AnalyzeUrl UrlOption Gson 字段直读与空白值）：** 固定上游先用 `GSONStrict/GSON` 反射反序列化 `UrlOption`，JSON 字段不会调用类中的 setter；`StringJsonDeserializer` 保留空字符串和空白字符串。此前本地解析器用 `isNotBlank` 把 `type/charset/origin/js/bodyJs` 等值清空、trim `dnsIp/resolveIp`，并把空白 body 转成 null；请求工厂还用 `type.isNullOrBlank()` 拒绝空白 `type` 的 data URI。现按上游保留 Gson 直读值，只有 `type == null` 才关闭 type 模式，data URI 同样只检查 null；新增/修正 resolver 与 factory 回归，覆盖空白 type、data URI、charset、origin、JS、bodyJs、dnsIp 与 body。生产提交 `2b70703b7564e9521b124488bba42c479fcfc55e`、`a9de0db35a7578460488dfc2569f4816a11e2cf6`；测试提交 `db0476c54e1cb48599dfab331b9342da0d980d15`、`20f6b085cd0c37f14461a50bc7132f698825abef`、`f23494a39f558087663baee9223f488f07206c9b`。静态对照与源码回读已完成；未运行 Gradle/测试/CI，不视为验证通过。
- **1032（AnalyzeUrl URL-option 嵌套 header Map 顺序）：** 固定上游 `GSON` 的 `MapDeserializerDoubleAsIntFix` 使用 `LinkedTreeMap`，其遍历顺序保留 JSON 属性插入顺序；本地 `LegadoUrlResolver` 此前用 `TreeMap` 对嵌套 header 对象按键名排序，改变 `AnalyzeUrl.init()` 最终写入 header 的字符串值。现改为 `LinkedHashMap`，并将回归期望从排序结果 `{enabled=true, token=abc}` 修正为上游插入顺序 `{token=abc, enabled=true}`。生产提交 `3df3b057a405bba2d17a95612c5a77527202d81b`；测试提交 `d928bc544940ba8c737866cf9d8f3b2598c7e1ea`。静态对照并回读已完成；未运行 Gradle/测试/CI，不视为验证通过。
- **1031（AnalyzeByJSoup scalar 后缀按字面属性名提取）：** 固定上游 `AnalyzeByJSoup.getResultLast` 仅对 `text`、`textNodes`、`ownText`、`html`、`all` 使用专门分支；其余所有后缀均直接调用 `element.attr(lastRule)`。本地此前把 `@tag` 当标签名提取、把 `@attr(name)` 解包成属性名，均偏离上游。现统一为未知后缀按完整字面属性名读取；`@href/@src` 在 AnalyzeRule 路径保持原始属性值（`resolveUrls=false`），集合选择器链中的 `tag.name` 语法不变。同步移除 TOC/书籍详情/搜索/正文适配器对 `@href/@src` 的 `@attr(...)` 重写，并将默认属性后缀改为 `@name`。回归覆盖 `@tag`、`@attr(data-id)`、根元素属性、搜索字段与 TOC URL。生产提交 `2c74ac6`、`8eb1808`、`f296d48`、`b9d5714`、`fc0604d`、`b72e709`、`43d5f5a`、`417baef`、`2a576df`、`05882e0`、`38a780f`、`5a79816`；测试提交 `a81d789`、`ff50a87`、`48f9749`、`998fca7`、`4bf2d88`、`8c8ecd5`。未执行 Gradle/测试/CI；本条纠正并取代旧记录中将 `@tag`/`@attr(...)` 视作特殊标量提取器的本地扩展说明。
- **1030（AnalyzeByJSoup ElementsSingle 多点号索引语义复核）：** 对照固定上游 `ElementsSingle.findIndexSet` 逐行确认：扫描从规则尾部开始，遇到第一个 `.`/`!` 分隔符即设置 `beforeRule` 并返回；因此 `tag.div.1.0` 只把末尾 `.0` 作为索引，`tag.div.1` 保留给 special-head 解析（`rules[0]`/`rules[1]`），并不会把 `.1.0` 合并为多个索引。本地 `LegadoElementIndex.parse` 的最后分隔符解析与该行为一致，**没有兼容缺口**。本轮曾尝试的多点号索引扩展及两项回归测试已撤回，净变更为零；撤回提交：生产 `5696490`、索引测试 `a4d244b`、CSS 测试 `8b15a32`。未执行 Gradle/测试/CI。
- **1029（AnalyzeByJSoup collection `@` 链与 ElementsSingle 特殊头交互）：** 对照固定上游 `AnalyzeByJSoup.getElements` 的递归 `@` 链和 `ElementsSingle.getElementsSingle/findIndexSet`，发现本地 `selectLegadoStep` 对裸 `text`/`class`/`tag`/`id` 特殊头使用 `getOrNull(1).orEmpty()`，将上游直接访问缺失 `rules[1]` 的失败行为静默改成空集合。现改为按上游直接访问第二段参数；`div.book@text` 返回 typed Failure，`a.title@href` 仍是合法标签选择且结果为空。另新增 `div.book.9@a.title || div.book.1@a.title` 回归，覆盖组合分支内索引先于下一 `@` 选择阶段执行。生产提交 d3c2128，测试提交 e9ffa54；未执行 Gradle/测试/CI。
- **1028（AnalyzeByJSoup.getElements `||` selector failure 边界）：** 固定上游 CSS collection `getElements` 对 `||` 仅在前一分支成功但结果为空时继续 fallback；`temp.select`/ElementsSingle 抛出的 selector 解析错误会直接中止，不会被后续分支吞掉。发现共享 RuleCombinationEvaluator 的 result-aware `||` 默认把 Failure 当作可 fallback 分支，导致 CSS collection 错误地允许 malformed/unsupported selector 后继续。现新增 `failOnOrBranchError` 策略参数，CSS typed collection 路径启用 fail-fast；空结果分支仍允许 fallback，其他调用默认行为不变。回归测试覆盖 `div:unsupported-pseudo || div.book` 失败，以及 `div.missing || div.book` 成功 fallback。源码提交 b47eea5、724fb0c，测试提交 8be60a5；未执行 Gradle/测试/CI。
- **1027（AnalyzeByJSoup.getElements @ 链与标量提取后缀边界）：** 固定上游 AnalyzeByJSoup.getElements 对非显式 @CSS: 规则按 @ 拆分，并对每一段递归执行元素选择；@text、@textNodes、@ownText、@html、@all、@href、@src、@tag、@attr(...) 是 scalar getStringList 的结果提取后缀，不会在 collection-root getElements 中被剥除。发现本地 CssRuleEvaluator.evaluateElementNodesFromRoot 错误把这些终段当成标量后缀并删除，导致集合结果错误保留父节点。已移除 isCollectionValueSuffix 特判，所有 @ 段均进入 collection selector chain；新增回归 collectionRootsTreatScalarExtractionSuffixesAsFurtherElementStages，覆盖 div.book@text 与 a.title@href 的上游空集合行为。scalar getStringList 提取行为不变。源码提交 1c9eaea，测试提交 813be76；未执行 Gradle/测试/CI。
- **1026（AnalyzeRule getElement/getElementsRaw/getElements mode result shape 与 raw/final unwrap 分界）：固定上游矩阵：getElement 的 CSS→Jsoup Elements、XPath→List<JXNode>、JSON→getObject 原始值、JS→原始 Any、WebJS→Map/null、Regex→首个 capture row；getElementsRaw 的 CSS→Elements、XPath→JXNode 列表、JSON→getList 列表（非 List/读取失败为空）、JS→原始 Any、WebJS→Map 数组/null、Regex→capture rows。getElements 仅在最终阶段展开 List/Array/NativeArray，过滤 null 与 Scriptable.NOT_FOUND；标量/普通对象/null 返回空列表。当前 getElement typed dispatcher 已保留上述各模式原生形状；新增 LegadoCollectionPipelineEvaluator.evaluateRaw 作为多段 getElementsRaw 对应入口，返回最终 mode-native stage envelope，evaluate 统一调用 unwrapFinalValues 对应 getElements。发现旧 evaluateSourceRuleElements(context) 是有损 List<String> 投影而非 getElements 等价入口，且无法表达 initialPayload；现对 typed initialPayload fail-closed，要求使用 typed collection pipeline。新增3项 pipeline raw/final 边界测试、1项 getElement 六模式结果形状测试、1项 legacy projection 门禁测试；LegadoCollectionPipelineEvaluatorTest 40项、LegadoRuleExpressionTypedCollectionTest 11项，均未执行。未接第三阶段宿主 ABI。**
- **1024（AnalyzeByRegex SourceRule scalar/collection parity）：** 固定上游 getElement/getElements 对 && 使用 splitNotBlank，逐段将前一阶段 full match 无分隔拼接后再匹配；scalar 最终阶段只取首个 match 并返回 group0+captures（null optional capture 触发 NPE），collection 返回全部 rows 且 null capture 转空字符串；空白 stage 丢弃。当前 evaluateSourceRuleElementRow/evaluateSourceRuleRows 与固定上游一致，已有27项 regex 测试覆盖，无生产代码缺口。timeout、输入/模式/输出上限属于本地执行资源保护，明确保留为宿主安全边界，不宣称为上游行为。
- **1023（initial-payload getStringList result shape / URL finalization）：** 固定上游先保留 null 为 null；String 在最终阶段按换行拆分；非 List 非 String 在普通模式返回 null、URL 模式返回 emptyList；URL List 对每项 toString()、按 redirectUrl 绝对化、过滤空 URL 并按首次出现顺序去重。NativeObject 与 LinkedTreeMap shortcut 的当前 adapter 均一致，无生产代码缺口。新增1项 initial-payload 回归，覆盖两种 payload 的 String newline、List null item→字面 null URL、relative URL 与 dedup。LegadoInitialPayloadTest 42项，未执行。
- **1022（initial-payload getStringList blank rule / replacement / first-rule-only）：** 固定上游 NativeObject shortcut 只处理首个 SourceRule，先 put/makeUp，再按 JS/JSON/多参数/属性访问分派，非 null 结果仍应用 replacement；其中空 JS/JSON 仍进入对应 callback，Default/XPath/Regex/WebJS 等走 property lookup。LinkedTreeMap shortcut 只用首个 SourceRule 构造后的 rule 直接取 key，不执行 put/makeUp、mode dispatch 或 replacement，后续规则忽略。当前 LegadoInitialPayloadEvaluator 与固定上游一致，无生产代码缺口。新增2项 initial-payload 回归，覆盖六类空规则路径、replacement 开/关、NativeObject 空 key replacement、LinkedTreeMap empty/suffix key 与 first-rule-only。LegadoInitialPayloadTest 41项，未执行。
- **1021（getStringList blank SourceRule mode dispatch 与 replacement）：** 固定上游 AnalyzeRule.getStringList 对普通 content 逐段先 putRule/makeUpRule，result ?: continue 后，仅在 rule.isNotEmpty() 时执行 mode dispatch；空规则不执行 CSS/XPath/JSON/JS/WebJS/Regex evaluator，原值保持不变，但 suffix replacement 仍在该段应用。无 replacement 则原值直接进入后续段；replacement 则先按上游字符串化/逐项替换，再进入后续段。当前 evaluateSourceRuleStringList 已符合，无生产代码缺口。新增1项 dispatcher 回归 getStringListBlankSourceRuleSkipsEveryModeButStillAppliesReplacement，覆盖 @@ Default/CSS、XPath、JSON、JS、Regex 的 pipeline 无 suffix/有 suffix及后续 JS 输入；WebJS 空表达式及 suffix 开/关另覆盖 preparer 边界。LegadoRuleExpressionDispatcherTest 99项，未执行。
- **1020（getStringList JS native List pipeline）：** no suffix preserves native List identity across SourceRule segments; suffix stringifies/replaces each item into a new String List; String newline split occurs only after the full chain. Added1 dispatcher test; 98项，未执行。
- **1019（JS native List vs WebJS JSON array）：** JS native List keeps null/primitive items and URL mode stringifies each item; WebJS JSON array null item rejects the entire Gson String-list decode and falls back to raw text. Added1 dispatcher regression; 97项，未执行。
- **1018（WebJS getStringList Gson decode）：** `GSON.fromJsonArray<String>` coerces number/boolean primitives, rejects null items and complex items; non-array/malformed/decode failure falls back to raw string. Local null item now triggers raw fallback instead of emitting a `"null"` URL. Final URL list keeps toString→redirect-relative absolute→empty filter→first-seen dedup. Added1 dispatcher test; 96项，未执行。
- **1017（scalar URL replacement/unescape order）：** Nested `getString` defaults `isUrl=false, unescape=true`; outer SourceRule replacement runs after mode evaluation, then outer final HTML4 unescape, then blank→baseUrl fallback or redirect-relative URL resolution. Current preparer/dispatcher/URL adapter match; added1 ordering regression; dispatcher95 tests,未执行。

## 下一步（第一层专用验证）
1105–1108 的 CSS root/suffix、Source header strictness、type synthetic response metadata、TOC credential URL 与 WebUrlResolver scheme canonicalization 差异已修复并完成静态复核；其余已排除区域按 `docs/audits/legado-core-exclusions.md` 记录保持，不重复审计。DNS IPv4-mapped IPv6 继续按用户此前决定暂缓。

用户已授权第一层专用 Stage 1 test-only 验证，但当前 GitHub connector 没有 workflow_dispatch 操作，且当前会话无本地 Gradle checkout，因此尚未启动/执行。该 workflow 覆盖 integration-contract、固定 Rhino artifact、Room JVM contract 与 Room instrumentation，但不覆盖完整 app unit suite 和独立完整 Rhino host tests；android-build workflow 会构建 APK 并执行 live-source probes，超出当前授权，不得启动。当前 HEAD 未有第一层验证证据；不得宣称第一层通过，也不得进入八大类完整验收。

## 第三类范围与作用

第三类用于补齐 Legado 核心运行时，并确保坏坏猫接入时不丢失上游行为。范围包括：

1. 官方模型、BookSource/Book/BookChapter/ReadConfig 与无损导入导出。
2. AnalyzeRule / AnalyzeUrl、CSS、XPath、JSONPath、正则、变量、替换和集合/标量规则。
3. Rhino、java.*、BaseSource、jsLib/mainJs、JS bridge、隔离、取消和执行限制。
4. HTTP/URL、headers、Cookie、登录会话、TLS、重试和超时。
5. 搜索、分页、详情、目录、章节 URL、正文、换源和上下章。
6. WebView/Android 宿主、API 兼容、缓存、持久化和 Badcat 集成。
7. 契约/单元/集成/Instrumentation 测试、固定上游校验和真实书源分阶段验证。

**作用：** 以固定 Legado 上游为基准，识别缺失语义、建立可复现测试、区分应用缺陷与站点/网络故障，并避免重复实现或误报通过。

## 历史记录

- 第三类登记范围：0001–1007。
- 历史记录混合包含 Actions 运行、代码提交、测试和审计任务；纳入序号不是 Actions 次数，也不是通过数量。已取消的 Actions 运行不列入必读摘要。
- 原四册逐条历史文件已删除，当前只保留简表；Git 历史仍保留删除前版本。

## 历史登记快照（截至1007）

 branch 误切 XPath/JSONPath，以及 XPath inner `@XPath:` 被剥前缀；新增 scalar/collection/getElement 回归源码，dispatcher 测试80项，未执行。0987 fail-closed 复核：输入/配置校验、便捷 API 限制、第三阶段 JS/WebJS/mainJs/变量 host、后续 service 边界仍分类有效；本次确认一个真实第二阶段 branch-mode gap 并修正。下一步继续核对 AnalyzeRule / AnalyzeUrl 的剩余确定性上游差异；1073–1077 的 XPath/CSS 分支错误传播与 XML parser fallback 已登记，均未运行验证。
- **1004（AnalyzeUrl isTest 异常与负 callTime）：** 对照 pinned AnalyzeUrl.executeStrRequest / StrResponse，普通文本请求与 bodyJs 异常在 isTest=true 时转为合成 HTTP 200/OK StrResponse，callTime 按 SocketTimeout -2、UnknownHost -3、Connect -4、Socket -5、SSL -6、InterruptedIOException timeout -1/其他 -7 映射；type/hex 与 URL 初始化/URL js 阶段不在 catch 内；OkHttp URL/header/proxy 请求构造位于 try 内。当前 gateway 新增默认关闭的 isTest 适配，普通文本请求构造/transport/bodyJs 异常生成 SourceHttpResponse 错误投影；默认模式仍保留 EngineResult.Failure，type 路径不转换；SourceRequestFactory 为 in-try request setup failure 保留 cause 供 test-mode 映射；type-null data URI 仍按普通文本请求限流后映射 -7；错误响应以 AnalyzeUrl.url 原始值构造，url 由 OkHttp Request.Builder canonicalize，不取编码后的 request URL/redirect final URL。新增3项 gateway 测试源码，29项总数，未执行。
- **1003（AnalyzeUrl StrResponse.callTime）：** SourceHttpResponse 新增 callTime；普通文本在限流后开始计时，覆盖 transport/body 消费和 bodyJs，type/hex response 固定0。确定性测试验证7ms transport+13ms bodyJs=20ms及type 99→0；SourceHttpGatewayTest 26项，未执行。raw OkHttp Response 完整对象仍留后续宿主 ABI 接线，不暴露已关闭 body。
- **1002（AnalyzeUrl XML prolog / bodyJs / StrResponse metadata）：** 固定上游 XML prolog 缺失时前置 declaration 并跳过 bodyJs；已有 declaration/非 XML 才执行 bodyJs，null 按 toString() 变为字符串 null；type response 提前返回。当前 gateway 分支顺序一致，response.copy 仅替换 body 并保留 HTTP metadata/bodyBytes。新增 gateway 回归源码，SourceHttpGatewayTest 25项，未执行；无生产差异。
- **1001（AnalyzeUrl response body lifecycle / streaming boundary，1230 更正调用点）：** 固定上游 `AnalyzeUrl.getInputStreamAwait()` 命中 data URI 时返回 `ByteArrayInputStream`，HTTP 返回 `getResponseAwait().body.byteStream()`。`LocalBook.saveBookFile` 直接使用该 await 路径；`JsExtensions.downloadFile(url)` 通过同步 `AnalyzeUrl.getInputStream()` 包装调用同一流路径，两个消费者均以 `use` 关闭。图片另走独立的 `OkHttpStreamFetcher`：sourceOrigin 选中 BaseSource，`AnalyzeUrl.getGlideUrl()` 应用来源 URL/headers/Cookie，再将响应流交给 Glide/ImageUtils，并在 cleanup/cancel 关闭 stream、ResponseBody 和 Call。当前 main 的 `SourceHttpGateway` 仍返回完整物化的 `SourceHttpResponse`；本地 `downloadFile(url)` 读取 bodyBytes 后写文件，不等价于上游流式复制；本地 `BookCoverLoader` / `SourceBookActivity.loadCover` 直接 HttpURLConnection，不携带来源上下文或 AnalyzeUrl/image-decode 生命周期。transport 读取取消与资源关闭回归源码仍未执行。此能力不要求第二阶段新增伪 streaming API；真实 InputStream/image host 接线留第三阶段。
- **0974（initial-payload URL-list shortcut 边界与重复执行路径收敛）：** 对照固定上游 `AnalyzeRule.getStringList` / `SourceRule`，确认 NativeObject 与 LinkedTreeMap 仅消费首个 SourceRule；NativeObject 按 put→makeUpRule→JS/JSON/多参数/属性顺序分派，LinkedTreeMap 只按首规则构造后 key 直接取值。当前 main 已具备各分支语义，本轮只消除 scalar/list 两处重复的首规则 cache 读取与 NativeObject prepare/dispatch 代码，抽取共享 helper。新增4项测试源码覆盖 first-rule-only、contentIsJson/session cache 和多参数展开；`LegadoInitialPayloadTest` 37项，未执行 Gradle/单测/CI。collection-root getElements 仍不调用 makeUpRule/replacement；未进入 Rhino/BaseSource。
- **1000（getInputStreamAwait boundary）：** 上游输入流路径为 data URI→ByteArrayInputStream，否则 HTTP response.body.byteStream；与 type/hex StrResponse 分开。本地 SourceHttpGateway 无 InputStream API，bodyBytes 完整物化；type-null string request 仍不放宽 data URI gate。InputStream/image host contract 属 Phase 3 BaseSource 接线，无生产改动。
- **0999（data URI query/type response）：** method-aware `urlNoQuery`（POST保留、其他首个?截断）、fragment不移除；type response对齐 StrResponse 200/OK、hex、localhost fallback、空 headers/null Content-Type。新增 query/fragment/method/metadata测试；Base64 URI8项、factory35项、transport61项，未执行。
- **0998（Base64.DEFAULT parity）：** Android 9/API28 Base64.DEFAULT 与 Java MIME decoder 在 non-alphabet SKIP、optional padding、invalid/excess padding 上一致；保留 pinned dataUriRegex 换行截断与 marker-only `isBase64`。新增5项 data URI 测试源码，未执行；无生产行为改动。
- **0997（test-source compile / response error / cancellation）：** 修复Run #207报告的8个测试源 overload/generic/import/escape问题及OkHttp fixtures；解压/response stream非取消异常归类NETWORK，取消传播并关闭资源。移除HTTP与Base64 data URI本地8 MiB限制，按上游完整读取；新增 malformed Brotli NETWORK、gzip取消和>8MiB回归源码。transport60项，未执行；Run #207未重跑。
- **0996（decompression integration audit）：** 对齐 `promisesBody()`/`ResponseBody.EMPTY`、gzip/raw-deflate/Brotli、Content-Type 保留、解压后 Content-Encoding/Length 移除、显式 Accept-Encoding/Range 不接管、完整解压后 HTTP body 与 data URI 读取（0997移除本地8 MiB上限）；新增3项测试，transport60项，未执行。0944 deflate 旧结论已由0995/0996 supersede。
- **0995（AnalyzeUrl transparent decompression）：** 固定上游在无显式 Accept-Encoding 且无 Range 时协商 gzip/deflate/br；解压后移除 Content-Encoding/Length。当前 main 已接入 GZIP、raw Deflate、Brotli 0.1.2，并按上游完整读取解压后 HTTP body 与 base64 data URI，不设本地 8 MiB cap。新增 gzip、deflate、Range 测试源码，未执行；Brotli 现有静态压缩 fixture，由0996覆盖。纠正旧 0944 对 pinned upstream 不做 deflate 解压的错误结论。
- **0994（AnalyzeUrl text response charset fallback）：** 固定上游 `ResponseBody.text()` 顺序为 UTF-8 BOM→HTTP Content-Type charset→精确小写 `<head>`/`</head>` byte pair→大小写不敏感 head regex→ICU4J→UTF-8；`http-equiv` meta charset 原样交给 `Charset.forName`，不 trim/截断。Android 默认 Gateway 注入固定版本 ICU4J `CharsetDetector`；`LegadoResponseTextDecoderTest` 11项，未执行。`bodyBytes` 保留 OkHttp 解压后的 entity bytes；透明压缩门禁由0995/0996单独审计。
- **0993（final HTTP response status/metadata）：** HTTP 4xx/5xx 在 retry 额度耗尽后仍返回 Response data，不转换为 transport failure；保留最终 status/message/URL、重复 headers、body 与 bytes。新增404回归测试，transport 47项，未执行；无生产差异。
- **0992（redirect response metadata / multi Set-Cookie）：** 每个带 marker 的 exchange 保存全部 `Cookie.parseAll` 结果；两个 Set-Cookie 字段在同域 redirect follow-up 均被携带。最终响应保留 status/final URL/repeated headers/body bytes。新增测试扩展，transport 46项，未执行；无生产差异。上游 registrable-domain name/value CookieStore 会忽略 path/Secure 隔离。
- **0991（redirect follow-up；由 1140 更正）：** POST 301/302/303→GET/drop body，307/308 保留 method/body，HTTPS→HTTP 允许；跨 host 会剥离 Authorization 与显式 Cookie。旧记录中“显式 Cookie 继续合并”的判断错误，现按 OkHttp 5.4.0 与固定上游 AnalyzeUrl 的一次性 setCookie 调用修正测试预期。
- **0990（CookieStore redirect lifecycle）：** 对齐 source-key/explicit/URL-domain Cookie merge 顺序、redirect 每 exchange 加载与保存、CookieJar marker、persistent/session 和4096限制；新增同域302 Set-Cookie follow-up 测试，OkHttp transport 45项，未执行；无生产差异。
- **0989（AnalyzeUrl status retry）：** retry status 检查提前到 ResponseBody 消费之前；retryable 4xx/5xx 先 close unread response 再重发，IO failure 不进入 status retry。新增截断 503 body 回归测试，OkHttp transport 44项，未执行。type/hex、XML prolog/bodyJs 优先级由现有测试覆盖。
- **0988（AnalyzeUrl/BaseSource header 与 URL-option coercion）：** URL-option headers 的 nested object/array 按 Gson `LinkedTreeMap`/`List` `toString()` 字符串化；malformed options/header root 按上游忽略，retry 非 numeric 回退0，invalid Long-typed option 使整个 UrlOption 失效，string typed fields 接受 primitive/object/array 的 Gson StringJsonDeserializer 文本。BaseSource headers 按 `StringJsonDeserializer` 对 scalar/object/array 转换，malformed JSON 忽略、null value 失败。`LegadoUrlResolverTest` 41项、`SourceRequestFactoryTest` 34项，未执行。
- **0987（method fallback / regex null capture）：** AnalyzeUrl 未知 method 统一回退 GET；AnalyzeByRegex scalar null optional capture 按上游 NPE 传播，collection 仍为空字符串。Fail-closed 按输入校验、便捷适配器、第三阶段 host、后续 service 分层。测试源码计数：request factory 33、regex 27、dispatcher 79；未执行。
- **0986（getElement replacement）：** 对齐 mode dispatch 后 `result.toString()` replacement；null→`"null"` 也参与 replacement；第三个 `##` first-match 只返回被替换的首个匹配子串。实现顺序已覆盖，无生产改动；新增1项 dispatcher test，78项，未执行。
- **0985（getElement WebJS）：** 对齐上游 `fromJsonObject<Map>(...).getOrNull()`：malformed JSON、非 object root、JSON null 均为 null 中间值，不再返回 PARSE/UNSUPPORTED。Host callback Failure/Cancellation 边界保留。新增1项测试源码，dispatcher test 78项，未执行。
- **0985（scalar getElement WebJS decode）：** 对齐固定上游 GSON.fromJsonObject(...).getOrNull()；malformed JSON、array/scalar root、JSON null 返回 null 中间值，后续段仍执行 @put 后跳过 selector。WebJS host callback Failure/cancellation 不变。新增1项 dispatcher 测试覆盖 malformed/array/null，77项测试源码，未执行。
- **0984（collection-root Array/NOT_FOUND）：** 对齐 Java Array copy/filter 与顶层 Scriptable.NOT_FOUND→empty collection；NativeArray 精确类型 wrapper/延迟最终读取已覆盖。新增2项测试源码，pipeline test 35项，未执行；本轮无生产代码改动。
- **0984（collection-root Array/NativeArray/NOT_FOUND final unwrap）：** 对照固定上游 getElements 最终分支，当前 main 已覆盖 clean List identity、List null/NOT_FOUND 过滤、Array copy、精确 Rhino NativeArray adapter 与延迟读取、scalar/object empty result，以及 CSS/XPath/JSON/Regex/WebJS typed outputs。StageValue 11 项、pipeline 35 项测试源码覆盖；无新增代码，未执行。
- **0983（collection-root List identity）：** 对齐上游 `getElements`：干净 List 原样返回；含 null/NOT_FOUND 才过滤复制；Java Array/NativeArray 始终新建列表。CSS Elements 与 JS List 保留原对象 identity；NativeArray 仍延迟最终读取。新增1项 identity 测试，pipeline test 33项，未执行。
- **0982（collection-root WebJS JSON）：** 对齐上游 `fromJsonArray<Map>(...).getOrNull()`：无效 JSON/非数组/不兼容项为 null stage，null array item 延至最终 unwrap 过滤。typed payload 改为 nullable list；host Failure 传播、CancellationException 原样传播。新增3项测试源码，pipeline test 32项，未执行。
- **0981（AnalyzeRule collection-root `@put`）：** 对齐固定上游 `SourceRule.putMap` 的 HashMap iteration；JSON null/空白 valueRule 经 `getString` 得到空字符串，空白规则不调用 nested evaluator。collection-root 每段先 @put 再 null-check；不调用 makeUpRule，不展开 `@get`/`{{...}}`/capture，不执行 replacement，继续保留 raw mode input 与 typed stage payload。另修复 raw JS/WebJS host callback 普通异常逃逸为 UNKNOWN Failure，CancellationException 原样传播。新增 HashMap/null-put 与 callback exception/cancellation 测试源码，pipeline 当前29项，未执行。
- **0980（AnalyzeUrl URL `{{...}}` JavaScript dispatch）：** 对照固定上游 `AnalyzeUrl.replaceKeyPageJs()`，确认 URL 内所有双花括号表达式均进入 JS evaluator。Gateway 移除可误配的 JSONPath 开关并固定关闭 URL 级 JSONPath 扩展；JSONPath/SourceRule 模板仍在非 URL 字段解析阶段执行。Search/Explore/Detail/TOC/ChapterContent URL 请求统一。Gateway 回归测试改为默认调用，未执行。
- **0980（AnalyzeUrl URL-template entry semantics）：** gateway 入口默认将 {{...}} 按 AnalyzeUrl JavaScript 处理，不在 URL 字符串上做 JSONPath expansion；search/explore/detail/TOC/content 全部显式关闭 gateway JSONPath；parser source+runtime overload 继续负责 AnalyzeRule 字段的 JSONPath 模板。新增1项 gateway 回归测试源码，未执行。
- **0979（AnalyzeUrl URL reference resolution parity）：** 新增 LegadoAnalyzeUrlAddressResolver，按固定上游 NetworkUtils.getAbsoluteURL/getBaseUrl 的 java.net.URL 语义解析 URL reference；LegadoUrlResolver 将解析与 HTTP(S) transport gate 分离；SourceRequestFactory 在脚本/编码后才限制 HTTP(S)，并按上游允许 userinfo。明确记录 URL userinfo 凭据发送风险，WebUrlResolver 外部链接 gate 保持严格。新增 address resolver 5 项测试，resolver/factory 分别 38/33 项测试源码，未执行。
- **0978（AnalyzeUrl resolved baseUrl script lifecycle）：** resolver 记录 URL 解析后的 origin baseUrl；新增 evaluateWithContext，URL-option js/bodyJs 及 Android bounded Rhino adapter 使用该更新值，前置 @js/嵌入模板继续使用 source baseUrl；URL-option js 返回值不再 trim。新增2项回归测试源码，未执行。
- **0977（AnalyzeUrl escape charset 与 query 单次编码）：** `charset=escape` 是请求 query/form 编码模式，不覆盖响应解码；resolver 允许该精确 sentinel，request factory 使用 raw-query absolute URL 并在脚本执行后只编码一次。修正过时的 DNS/type unsupported 测试；新增 resolver 与 factory 回归源码，均未执行。
- **0976（SourceRule JSON 字段投影去重）：** 将 `SourceRuleResolver` 与 `SelectorLegadoRuleRuntime` 重复的 JSON string-field 筛选抽取到 `SourceRuleObject.parseStringFields`；调用方保留各自错误上下文。URL 审计确认 `LegadoAnalyzeRuleUrl` 的上游宽松解析与 `WebUrlResolver` 的安全目的地校验不同，保留分离。新增1项测试源码，未执行 Gradle/单测/CI。
- **0975（dispatcher 组合表达式递归 reducer 去重）：** 将 dispatcher 内 `evaluateCombined` 与 `evaluateCollectionBranches` 的重复 operator 递归、fallback、flatten/interleave 和 Failure 传播委托给 `RuleCombinationEvaluator.evaluateNestedResult`；新增并递归透传 `allowLeadingColonRegex`。集合 leaf 的 selector-first regex fallback 保留在调用方。新增2项测试源码（dispatcher 76 项、组合 reducer 14 项）；未运行 Gradle/单测/CI。全仓库重复逻辑审查仍在继续。
- 历史结论不能替代当前代码和当前验证结果。需要追查某次具体运行时，直接查 GitHub Actions 原始记录或仓库提交历史。

## 当前总状态

- **0973（getStringList URL 完整 SourceRule 链）：** context-enabled `evaluateSourceRuleUrls` 接入完整多段 pipeline，按上游顺序执行 `@put`、`makeUpRule`（`@get`/nested/inline JS）、selector/JS/WebJS；每段后对 List 每项或标量 String 应用 replacement。最终 String 按换行拆分，之后逐项按 redirectUrl 绝对化、过滤空结果并按首次出现顺序去重；不做 HTML4 unescape、不回退 baseUrl。无 context static selector path 与 NativeObject/LinkedTreeMap initial-payload 快捷分支独立保留；collection-root `getElements` 不调用 `makeUpRule`/replacement。新增5项 dispatcher 测试源码（累计75项）；未运行 Gradle/单测/CI，不能视为通过。
- **0967（nested @get/@put 回调与共享 SourceRule cache 接线）：** 在 `LegadoSourceRulePreparer.prepare` 中，遇到 nested rule reference 时先调用 `Session.getOrCreateSingleSourceRule(rule, contentIsJson)` 再进入 host callback；`applyPutValues` 则先调用 `splitSourceRuleCacheString(valueRule, contentIsJson)`，对应上游 `putRule -> getString`，不能误用 nested single-rule cache。`contentIsJson` 已从 scalar/element/collection/initial-payload 调用链传递到 prepare/applyPutValues，确保首次 cache miss 按当前 JSON mode 解析，后续 cache hit 仍遵循 raw-rule key。更新 `LegadoSourceRuleContext` 契约，要求 host 从同一 session 读取预热后的缓存项。新增2项 preparer 测试：nested helper 只缓存单个 JSON SourceRule；@put 普通 getString 缓存保留 JSON+JS 两段。`LegadoSourceRulePreparerTest` 21 项；未运行 Gradle/单测/CI，不能视为通过。
- **0966（缓存 SourceRule 的 mutable replacement execution state）：** 为每个 `ParsedLegadoSourceRule` 增加独立 `LegadoSourceRuleExecutionState`，由缓存中的 parsed 对象持有；`LegadoSourceRulePreparer.prepare` 每次重新展开动态片段，但仅在本次展开结果包含相应 `##` 段时更新 `replaceRegex`、`replacement`、`replaceFirst`，缺失段沿用此前值，匹配上游 `SourceRule.makeUpRule` 的 sticky 字段赋值。缓存 scalar/string-list 同一 parsed 对象跨调用保留状态；allInOne getElement/getElements 每次重新 parse，获得新状态，不会串到其他规则。新增2项 preparer 测试覆盖首次带 suffix 后续不带、首次无 suffix 后续再带。`LegadoSourceRulePreparerTest` 17 项；未运行 Gradle/单测/CI，不能视为通过。
- **0965（AnalyzeRule nested SourceRule cache sharing 与 replacement state gap audit）：** 对照固定上游 `getOrCreateSingleSourceRule`：它与 `splitSourceRuleCacheString` 共用同一个 `stringRuleCache` 和原始规则文本 key，但缓存值不同——普通 getString 解析可产生多段 SourceRule，nested helper 只构造一个 SourceRule。先后调用顺序会影响同 key 返回单段还是多段；`getOrPutLimit(key,16)` 只在 map 当前 size<16 时插入，不淘汰、不限制普通 `getOrPut` 增长。新增 `Session.getOrCreateSingleSourceRule` 复现共享 key/值与16项插入门槛，并在 `LegadoSourceRuleContext` 约定 nested host callback 通过该 API 取缓存；新增2项 parser 测试。另审计发现缓存 `SourceRule.makeUpRule` 的 `replaceRegex/replacement/replaceFirst` 在后续 expanded rule 缺少对应 `##` 段时不会清空，旧 replacement 会跨调用保留；该差异在0966实现。
- **0964（AnalyzeRule `stringRuleCache` 缓存键、生命周期与 sticky Regex 交互）：** 固定上游 `stringRuleCache` 是 `AnalyzeRule` 实例级 `HashMap<String, List<SourceRule>>`，键仅为原始规则文本；`getString/getStringList` 走 `splitSourceRuleCacheString`，`getElement/getElements/getElementsRaw` 走不缓存的 `splitSourceRule(allInOne=true)`。缓存 miss 使用当时的 `isRegex/isJSON` 状态解析；cache hit 直接复用首次解析结果，不会因后续 `isRegex` sticky 变更或 content JSON 标志变化而重解析。`setContent` 会更新 `isJSON` 但不清空该缓存。当前本地 `Session` 采用相同 raw-text-only key；scalar/string-list/URL/initial-payload 入口走缓存，allInOne element/collection 入口绕过缓存。新增 parser 2 项、dispatcher 1 项测试，覆盖精确键、content flag 不入键、sticky mode hit/miss 与 getElement uncached 分派。测试源码计数：parser 21、dispatcher 63、collection pipeline 24。未运行 Gradle/单测/CI。
- **0963（AnalyzeRule JS/WebJS 双阶段扫描、重叠与空脚本边界）：** 对照固定上游 `AppPattern.JS_PATTERN` / `WebJS_PATTERN` 与 `AnalyzeRule.splitSourceRule`：先完整扫描 JS pattern，再独立扫描 WebJS pattern；不是按字符位置统一排序。`@js:` 分支贪婪捕获至规则末尾，因此第二轮 WebJS 仍可能从已被 JS 捕获的文本中再次命中，产生重叠/非时间顺序的段；WebJS 至少需要 5 个字符；空 `<js></js>` 和尾部 `@js:` 都会产生空 JS 段。当前 parser 已保留上游双 matcher 顺序和正则，未改生产解析代码；新增 3 项 parser 测试覆盖 greedy overlap、WebJS 第二轮晚于后续 JS 的顺序、空脚本与 4/5 字符门槛；新增 scalar dispatcher 与 collection pipeline 各 1 项集成测试，确认重叠分段的回调顺序及输入传递。测试源码计数：parser 19、dispatcher 62、collection pipeline 24。未运行 Gradle/单测/CI，不能视为通过。

- **0972（outer scalar URL 完整 SourceRule 链）：** context-enabled evaluateSourceRuleUrl 接入完整 scalar pipeline；Default mode 采用 getString0 首项语义，XPath/JSON 保持 getString 多结果合并；无 context static URL 路径同样按 mode 区分首项/合并；nested getString 保持 isUrl=false/unescape=true，outer pipeline 最后才执行 HTML4 unescape 与 URL fallback/resolution。新增4项 dispatcher 测试源码，累计70项；未运行 Gradle/单测/CI。
- **0971（nested getString HTML unescape 与 outer URL/string 时序）：** nested getString(ruleList) 固定使用 isUrl=false、unescape=true，先完成自身 replacement 和一次 HTML4 unescape，不做 URL 绝对化；outer scalar string 再执行一次自身 unescape，outer URL 则在自身 unescape 后才做 baseUrl fallback/redirectUrl resolution。修正 LegadoSourceRuleContext KDoc，并新增 dispatcher 与 URL adapter 两项回归测试源码。LegadoRuleExpressionDispatcherTest 66 项、LegadoAnalyzeRuleUrlTest 11 项。动态 nested outer-URL 端到端链仍未接入，保持 fail-closed；未运行 Gradle/单测/CI。
- **0970（nested `{{rule}}` content scope、@put 顺序与 replacement 时机）：** 对照固定上游 `getString(ruleList)`：`@put` 先于 `makeUpRule` 执行并使用 AnalyzeRule 原始 content；随后 `makeUpRule` 的 `@get`/inline JS 使用当前 stage result，但 nested `getString(ruleList)` 不传 `mContent`，仍使用原始 content。修正 Preparer nested callback 从 current content 改用 `putContent`，并修正 scalar dispatcher 的 `putContent` 从 `document.body` 改为 `document.initialPayload?.raw ?: document.body`，保留 typed initial payload。nested callback contract 明确必须返回 nested getString 已完成自身 replacement 的结果；outer `##` suffix 在 nested 文本插入后解析，并在 outer selector 输出后应用。已有异常转 typed Failure 与 CancellationException 原样传播边界；新增 preparer 2 项（current-stage/original-content 分离、nested/outer replacement 时机）及 dispatcher 1 项（typed initial payload 传给 @put）测试源码。当前 `LegadoSourceRulePreparerTest` 25 项、`LegadoRuleExpressionDispatcherTest` 65 项；未运行 Gradle/单测/CI。
- **0969（scalar getString 传递 contentIsJson 到 makeUpRule/@put nested cache）：** 修正 `evaluateSourceRuleString` 调用 `LegadoSourceRulePreparer.prepare` 时遗漏 `contentIsJson` 的差异；此前 outer SourceRule 在 JSON 内容下执行 `@put` 时，valueRule 的 `splitSourceRuleCacheString` 可能按 DEFAULT 而非 JSON mode 缓存，导致 nested host callback 看到错误模式。现将同一 JSON 标志传入 prepare，使 `@put` ordinary string cache 与 `{{rule}}` single-rule cache 都继承上游 `AnalyzeRule.isJSON`。新增 dispatcher 回归测试：JSON 文档中的 `@put` valueRule `items` 在 host callback 读取缓存时必须为 JSON mode，并确认变量写入与后续 scalar 结果。测试源码计数：parser 24、dispatcher 64、preparer 21、collection pipeline 24。未运行 Gradle/单测/CI。
- **0968（nested `{{rule}}` callback 与 cached SourceRule 对象复用）：** 新增4项 `LegadoSourceRulePreparerTest`：同一 Session 中重复执行嵌套 XPath rule 时，host callback 通过 `getOrCreateSingleSourceRule` 两次取得同一个 ParsedSourceRule 及同一 `executionState`；当原始规则已由 `splitSourceRuleCacheString` 缓存为多段时，nested callback 也返回并复用该既有多段列表，而不会改成单段；另覆盖 `makeUpRule` 的 nested token 与 `putRule` 的 `@put` 在 host callback 前分别预填 single-rule cache / ordinary split cache 的时机。`LegadoSourceRulePreparerTest` 21 项。未运行 Gradle/单测/CI。










- **0962（AnalyzeRule `isRegex` 跨 dispatcher 调用状态回归）：** 在 0960 的 `Session` 基础上，确认 `LegadoRuleExpressionDispatcher` 与 `LegadoCollectionPipelineEvaluator` 通过同一 `LegadoSourceRuleContext.sourceRuleParserSession` 读取状态。新增跨入口测试：同一 context 先执行 allInOne `:Book` 后，后续 `@XPath:` 按上游 sticky Regex mode 作为字面规则；新 context 则正常识别 XPath。该行为要求宿主 override `sourceRuleParserSession` 并返回稳定实例；默认 getter 每次新建 Session，不会自动跨调用持久化。`LegadoRuleExpressionDispatcherTest` 增至 61 项。未运行 Gradle/单测/CI。
- **0961（AnalyzeRule collection-root raw SourceRule semantics correction）：** 对照固定上游 `AnalyzeRule.getElement/getElements` 与 `SourceRule` 构造器，collection-root 只执行 `putRule`，不调用 `makeUpRule`；`@get`、`{{ }}`、`$n`、`##replacement` 保留在构造后的 `SourceRule.rule` 中并原样交给对应 mode。修正 `LegadoCollectionPipelineEvaluator`、`evaluateSourceRuleCollectionStage`、带 context 的 `evaluateSourceRuleElements` 和 `evaluateSourceRuleRegexRows`：移除错误的 parts/suffix fail-closed 门禁，各 mode 改用 `rawRule`；`@put` 仍在 null 检查前执行。新增4项回归测试覆盖 Regex `$1` 字面保留、`##...` 后缀保留及 pipeline/typed-stage/dispatcher 三个入口。测试源码计数：collection pipeline 23、typed collection 7、dispatcher 61；均未运行 Gradle/单测/CI，不能视为通过。
- **0960（AnalyzeRule `isRegex` parser session）：** 对照固定上游确认 `isRegex` 是 `AnalyzeRule` 实例字段：allInOne 规则以 `:` 开头时置 true，后续同实例解析继续继承，新实例重置。新增 `LegadoSourceRuleParser.Session` 保存该状态；`LegadoSourceRuleContext.sourceRuleParserSession` 为宿主提供 session，dispatcher、initial-payload 和 collection pipeline 从 context 取用。默认 getter 每次返回新 Session；复用同一 AnalyzeRule 生命周期的宿主必须 override 为稳定实例。新增 parser session/脚本分段测试；`LegadoSourceRuleParserTest` 16 项。未运行 Gradle/单测/CI。
- **0959（AnalyzeByRegex SourceRule `&&` stage split semantics correction）：** 重新逐行核对固定上游 `AnalyzeRule.getElement/getElementsRaw/getElements`：Regex 分支明确调用 `rule.splitNotBlank("&&")`，再将 stages 交给 `AnalyzeByRegex.getElement/getElements`；因此前导、尾随和纯空白 stage 均会被丢弃，全部为空时本地返回 typed `UNSUPPORTED_RULE`，避免上游空数组索引异常。此前 0954 将其误记为字面 `split("&&")` 且保留空 pattern，结论错误；本次以 0959 更正并覆盖旧结论。本地 `evaluateSourceRuleRows` 与 `evaluateSourceRuleElementRow` 已按 trim + filter-not-blank 对齐，generic convenience API 保持独立限制；新增前导/尾随/重复空 stage、scalar 和全空规则回归测试源码。未运行 Gradle/单测/CI，不能视为通过。


- **0958（RuleAnalyzer trim/splitRule 空阶段与 codeMode 语义补齐）：** 对照固定上游 `RuleAnalyzer.trim()/splitRule()`，补齐组合 branch 的重复前置 `@`/ASCII 控制空白清理；连续或尾随 `@` 的空 selector stage 与空 final suffix 返回空结果，不再错误映射为 `children()`；空组合 branch 不执行 selector callback。`RuleExpressionTokenizer` 增加 `codeMode`，普通规则模式遵循上游引号内反斜杠不转义引号，JSONPath code mode 遵循反斜杠转义；codeMode 由 `RuleCombinationEvaluator` 递归保留并接入 JSONPath scalar/list/collection；不匹配 closing delimiter 按上游保留为字面字符。新增 CSS 2 项、tokenizer 2 项、组合 evaluator 2 项测试源码；当前 `CssRuleEvaluatorTest` 33 项、`RuleExpressionTokenizerTest` 11 项、`RuleCombinationEvaluatorTest` 13 项。未运行 Gradle/单测/CI。
- **0957（AnalyzeRule replacement suffix 在 scalar/getElement/collection-root 的时机审计；collection-root 细节已由 0961 更正）：** 固定上游 `getString/getStringList` 在每个 SourceRule stage 后对 scalar 字符串或 list item 应用 replacement；`getElement` 对单个原生结果 `toString()` 后整体替换。`getElements/getElementsRaw` 不调用 `makeUpRule`，所以不执行 replacement 处理，但 `##...` 后缀不会被剥离，而是仍留在原始 `SourceRule.rule` 并作为 mode 输入。0961 已修正本地 collection pipeline：传递 `rawRule`，不把 suffix 或动态 token 误判为需执行的 makeUpRule 阶段。0956 已修正 `###` first-match 返回仅匹配子串的语义。静态审计与后续源码修正，未执行测试。

- **0956（AnalyzeRule `##` / `###` SourceRule replacement 输出语义）：** 固定上游 `AnalyzeRule.replaceRegex`：普通 `##regex##replacement` 全局替换；第三个 `##` 使 `replaceFirst=true`，只对第一条匹配子串执行替换并返回该子串（不保留原输入前后缀）；无匹配返回空串；正则编译失败时 first 模式返回 replacement，普通模式退回 literal replace。本地 `ParsedLegadoRule.apply` 此前调用通用 `replace(replaceFirst=true)`，会保留未匹配前后缀；现改为调用专用 `replaceSourceRule`，并新增首匹配子串/无匹配两项测试。`LegadoRuleReplacementTest` 增至 5 项；未执行 Gradle/单测/CI。

- **0955（AnalyzeByRegex scalar/collection capture group 差异审计）：** 固定上游 `getElement` 只取 final stage 第一条 match，输出 group 0 与所有 capture；可选 group 未参与匹配时通过 `!!` 抛异常。`getElements` 则输出所有 match rows，未匹配的可选 group 转为空串。当前本地 `evaluateSourceRuleElementRow` 取首行、对 null capture 返回 typed `PARSE` failure（不复现上游 NPE crash）；`evaluateSourceRuleRows` 输出所有 rows 并用 `orEmpty()`，两条分支未混用。此处只保留更可诊断的 typed error，不改变成功结果语义。静态审计，无代码修改、未执行测试。

- **0954（AnalyzeByRegex SourceRule `&&` stage split 初次审计；结论已由 0959 更正）：** 初次误将上游视为字面 `split("&&")` 并保留空 pattern。0959 重新核对 `AnalyzeRule.getElement/getElementsRaw/getElements` 调用点后确认，实际上游传入 `rule.splitNotBlank("&&")`；空白 stage 会被过滤。请以 0959 为准，不再沿用本条原结论。

- **0953（@CSS: 显式 CSS 与 @@ default-mode parser 分派）：** 对照固定上游 `AnalyzeByJSoup.SourceRule/getStringList/getElements`：`@CSS:` 进入直接 Jsoup selector 路径，collection 直接 `Element.select`；scalar 仅把最后一个 `@suffix` 当 extraction，不应用 ElementsSingle index/chained selector。普通/default 模式经 `RuleAnalyzer.trim` 后走 ElementsSingle 与 `@` 链；`@@` 作为多余根标记清理后仍走 default mode。当前 `CssRuleEvaluator` 的 `explicitCss` 禁用 chained/index parser，保留末尾 extraction；`@@` 进入 default chain；既有回归测试覆盖两种路径。静态审计，无代码修改、未执行测试。

- **0952（RuleAnalyzer top-level operator 分割与递归组合语义）：** 固定上游 `RuleAnalyzer.splitRule("&&", "||", "%%")` 在最早的 top-level 分隔符处确定当前 operator，只继续切分同类 operator；`AnalyzeByJSoup.getStringList/getElements` 随后递归处理各 branch。组合语义为 `&&` 合并所有非空结果、`||` 首个非空结果短路、`%%` 按位置交错且行数由第一个非空结果限定。本地 `RuleExpressionTokenizer.splitByFirstTopLevelOperator` 与 `RuleCombinationEvaluator.evaluateNested/evaluateNestedResult` 的递归、优先级和交错边界一致；嵌套括号/方括号/引号/转义保护覆盖现有测试。静态对照，无代码修改、未执行测试。

- **0951（RuleAnalyzer.trim 前缀清理语义）：** 对照固定上游 `RuleAnalyzer.trim()`，普通 legacy 根标记会连续消耗所有前导 `@` 与 ASCII 控制/空白字符，而非只去掉一个标记。本地 `normalizeLegacyRootMarker` 和 `@@` forced-default CSS 路径现统一使用相同 `dropWhile` 规则；保留显式 `@css/@xpath/@json/@regex/@js` 分派和根元素字面属性后缀；`@attr(...)` 按完整属性名读取，不作包装器解包（1031）。新增重复 `@@@` 与 `@ + tab + space` 两项输入的等价回归测试；`CssRuleEvaluatorTest` 累计 30 项。未执行 Gradle/单测/CI。

- **0950（AnalyzeByJSoup scalar 输出与 URL 属性原始值审计）：** 对照固定上游 `getResultLast`：`@html` 会移除 script/style 后输出所选 Elements 的 outerHtml；`@all` 保留完整 outerHtml；`@text/@ownText` 直接用 Jsoup 提取；普通属性（包括 href/src）先返回原始 attr 值并去重。当前 `CssRuleEvaluator` 的 `@html/@all/text/ownText` 行为一致；主 `LegadoRuleExpressionDispatcher` 明确传 `resolveUrls=false`，所以 AnalyzeRule 的 href/src 保留原始相对值；可选 `resolveUrls=true` 仅用于 convenience selector API，不提前改变主规则链语义。0949 已对齐 textNodes ASCII trim。静态审计，无代码修改、未执行测试。

- **0949（AnalyzeByJSoup scalar textNodes trim 语义）：** 固定上游 `AnalyzeByJSoup.getResultLast("textNodes")` 对每个 direct TextNode 使用 `trim { it <= ' ' }`，只裁剪 ASCII 控制字符/空格；本地此前使用 Kotlin `trim()`，会额外裁剪 NBSP 等 Unicode whitespace。现改为与上游相同的 predicate，并新增 `&nbsp;alpha&nbsp;` 回归测试，确保 U+00A0 保留。`CssRuleEvaluatorTest` 增至 29 项；未执行 Gradle/单测/CI。

- **0948（AnalyzeByJSoup ElementsSingle 根索引与 special selector head 对齐）：** 固定上游 `ElementsSingle.getElementsSingle/findIndexSet` 对照本地 `LegadoElementIndex/CssRuleEvaluator`，补齐 `.0`、`!0`、`[0]` 等空 selector 根索引（空 head 取 `parent.children()`）；允许 `step=0` 并按上游归一化为窗口长度，因此只选 start；`class/tag/id/text` special head 按 `beforeRule.split('.')` 只取 `rules[0]/rules[1]`，分别调用 Jsoup `getElementsByClass/getElementsByTag/Collector(Evaluator.Id)/getElementsContainingOwnText`，移除此前非上游的多 class 交集扩展。新增 index root/zero-step 2 项、CSS special head/root index 1 项测试源码；未执行 Gradle/单测/CI。

- **0947（BaseSource.putConcurrent / source key 更新契约审计）：** 固定上游 `BaseSource.putConcurrent(value)` 只调用 `updateConcurrentRate(getKey(), value)` 更新进程级记录，不直接改写 `concurrentRate` 属性；`BookSource.getKey()` 对应 `bookSourceUrl`，本地 engine `BookSource.id` 从 `LegadoBookSource.sourceId` 原样投影，非 URL/TTS key 也不做归一化。当前 `LegadoConcurrentRateLimiter.updateConcurrentRate` 已对齐 N/M、正整数、无效输入保留旧记录、保留既有窗口时间/频次的行为；`LegadoBookSourceCodec.toEngineSource()` 已透传 concurrentRate。**未完成边界：** Rhino/BaseSource 的 `java.putConcurrent` ABI 和来源管理更新时的调用仍在第三阶段；本阶段只提供 limiter 与更新入口，不伪造 BaseSource。静态对照，无代码修改、未执行测试。

- **0946（AnalyzeUrl per-source concurrentRate limiter）：** 按固定上游 `ConcurrentRateLimiter.kt` 移植进程级 source-keyed request-frequency window：`N/M` 表示 M 毫秒窗口内最多 N 次；正整数表示 1 次/M 毫秒；空值/`0` 关闭；首请求占用一次，后续按频率计数、窗口到期重置，超额时 suspend `delay` 后循环重试，支持取消；新增 `updateConcurrentRate` 静态入口，保留既有窗口时间/频次。`SourceHttpGateway` 默认接入 `SourceRequestRateLimiter`，普通文本请求可通过 `skipRateLimit` 绕过；HTTP `type` 二进制请求仍限流，Base64 data URI 快速路径不占用限流记录。新增 gateway 1 项、limiter 5 项及 BookSource codec projection 1 项测试源码；`SourceHttpGatewayTest` 累计 22 项，`LegadoConcurrentRateLimiterTest` 5 项，`LegadoBookSourceCodecTest` 22 项；`BookSource.concurrentRate` 由 `LegadoBookSource.toEngineSource()` 无损透传；未执行 Gradle/单测/CI。**阶段边界：** `batch` 级预占位、blocking API、`java.ajaxAll` 的 skipRateLimit ABI 和 BaseSource.putConcurrent host wiring 仍留在第三阶段，不宣称已完成。

- **0945（AnalyzeUrl URL-option 执行门禁审计）：** 对照固定上游 `AnalyzeUrl.init/analyzeUrl/getStrResponseAwait/getByteArrayIfDataUri`，URL option `js` 在 type/data URI 分支前执行；`type` 响应跳过 `bodyJs`、WebView 与 `webJs`，但 HTTP type 仍经过 `getResponseAwait`；Base64 data URI 需要 `type`，在 HTTP/CookieStore/并发限流之前直接返回；普通文本的 `webView/webJs` 在本地保持 fail-closed，避免伪装成已实现。以上执行顺序与当前 resolver/gateway 门禁一致。发现 per-source `concurrentRate` limiter 尚未接入，作为独立 AnalyzeUrl gap 登记到 0946 处理；不提前接生产 WebView/Rhino/BaseSource。

- **0944（OkHttp 自动解压与 bounded response 上限审计；部分结论已被0995 supersede）：** 固定上游与本地均使用 OkHttp 5.4.0；旧结论“deflate 不做额外自定义解压”与 pinned `DecompressInterceptor` 不符，已由0995/0996纠正；旧 8 MiB HTTP/data URI cap 已由0997按用户上游兼容要求移除；大 payload 内存风险明确记录。当前 main 已按固定上游移除 HTTP response 与 base64 data URI 的本地 8 MiB 限制；大 payload 内存风险明确记录。未改源码、未运行测试/CI。

- **0943（AnalyzeUrl HTTP status/retry/redirect response 元数据审计）：** 固定上游 `OkHttpUtils.newCallResponse` 与 `StrResponse` 对照本地 transport：2xx 直接返回；300–399 作为 redirect 结果不重试；其他已完成 HTTP status 在 retry 额度内重试；中间响应体消费并关闭后再重试；IOException 不由该 wrapper 重试。最终 `SourceHttpResponse` 保留 status code/message、最终 request URL、全部 response header values（含重复字段/Location）、解码 body 与原始 bytes；0939 已新增最终 redirect URL、Location 和重复 header 值回归测试。当前 `shouldRetryHttpResponse` 条件与上游一致，未发现需修改的代码差异。静态审计；未执行 Gradle/单测/CI。

- **0942（固定上游 ICU charset detector 与 encodedQuery/encodedForm 静态审计）：** 复核固定上游 `NetworkUtils.encodedQuery/encodedForm` 的 256 字符 allowlist、合法 `%HH` 跳过规则及 `AnalyzeUrl.queryEncoder` RFC3986 safe set，与本地 encoder 完全一致，无需改动。为避免 0940 使用 Android ICU 与上游 fork 检测结果不一致，改为 vendoring 固定 commit 的 8 个 `io.legado.app.lib.icu4j` Java 源文件（保留 Unicode/IBM copyright/license 头），Android factory 改用该上游同包 `CharsetDetector`；新增 GB18030 HTML 检测 Android Instrumentation 测试源码 1 项。`LegadoResponseTextDecoder` 的注入式检测顺序不变；新增的 ICU 实现为固定上游源代码，不代表已编译或运行。未运行 Gradle/单测/Instrumentation/CI。

- **0941（AnalyzeUrl charset 特殊值 escape 与空值语义）：** 固定上游 `AnalyzeUrl.encodeParams` 明确：charset 为 null/空串时按 UTF-8 并启用 already-encoded 检查；精确小写 `escape` 时不创建 Charset，按 UTF-16 code unit 使用 `EncoderUtils.escape` 输出 `%XX/%uXXXX`，且不跳过已有百分号编码。本地 encoder 已实现该规则，但 factory 之前错误地用 `Charset.forName()` 拒绝 `escape` 和空串。现仅对非空且非 `escape` 值调用 `Charset.forName()` 校验，保留 exact-case 上游行为；factory 回归测试覆盖 query、POST form、空 charset。修改现有 1 项测试源码，`SourceRequestFactoryTest` 仍为 30 项；未执行 Gradle/单测/CI。

- **0940（AnalyzeUrl response charset 与 BOM/HTML 编码检测）：** 固定上游 `OkHttpUtils.ResponseBody.text()` 证明 `UrlOption.charset` 只用于 query/form 参数编码，不覆盖响应正文解码；响应顺序为移除 UTF-8 BOM → HTTP Content-Type charset → `<head>` 内 meta charset/http-equiv → `EncodingDetect` fallback → UTF-8。此前本地把 request charset 直接用于响应解码，且未移除 BOM/做 meta 检测。现将 `SourceHttpRequest.responseCharset` 明确改为 `requestCharset`（只表示请求参数编码），transport 响应解码不再读取该值；新增 `LegadoResponseTextDecoder`，按上游顺序解析，并由 Android factory 注入固定上游 `io.legado.app.lib.icu4j.CharsetDetector` fallback；source factory 对 text/type 两条路径都验证 request charset，type 仍走 hex 原始字节分支。新增 decoder 6 项、transport 1 项测试源码，factory 原有 charset 测试扩展为 text/type 双路径；当前 factory 30、transport 43、decoder 6，均未执行 Gradle/单测/CI。

- **0938（AppConfig.userAgent 持久化与默认值接入）：** 对照固定上游 `PreferKey.userAgent`、`AppConfig.getPrefUserAgent()` 和 pinned `CronetMainVersion=152.0.0.0`，新增 Android `SharedPreferencesSourceHttpSettings`，持久化键名 `userAgent`，空白值回退到上游默认 Windows/Chrome UA；`BadcatReadingEngineFactory` 将该设置作为 live `defaultUserAgentProvider` 接入默认 OkHttp transport，并暴露 `sourceHttpSettings()` 供后续设置 UI 调用。新增 1 项 Android Instrumentation 测试源码，覆盖默认值、自定义持久化和空白回退，未执行。自定义注入的 `requestClient` 由调用者自行负责 UA 策略。

- **0937（AnalyzeUrl HTTP 默认请求头与 User-Agent sentinel）：** 对照固定上游 `HttpHelper`，OkHttp application interceptor 现在按上游追加 `Keep-Alive: 300`、`Connection: Keep-Alive`、`Cache-Control: no-cache`；`User-Agent: null` 精确 sentinel 会移除显式 UA，允许 OkHttp 后续 fallback；新增可选 `defaultUserAgentProvider`，仅在请求未提供 UA 时调用，显式 source UA 优先。新增 transport 2 项测试源码，`OkHttpSourceRequestClientTest` 累计 41 项，未执行。**未完成项：** 上游 `AppConfig.userAgent` 的持久化设置和默认值尚未接入本地 Android 设置；当前未配置 provider 时仍使用 OkHttp 自身 UA fallback，不能宣称全局 UA 已完全兼容。

- **0936（AnalyzeUrl XML response 与 bodyJs 分支顺序）：** 对照固定上游 `AnalyzeUrl.executeStrRequest` 与 `AppPattern.xmlContentTypeRegex`，补齐 XML Content-Type 匹配 `(application|text)/\\w*\\+?xml.*`；普通文本响应若为 XML 且 body 去空白后不以 `<?xml` 开头，则在原始 body 前加 `<?xml version="1.0"?>` 并直接返回，不执行 `bodyJs`；已有 XML declaration 时才继续执行 `bodyJs`。`type` 二进制响应不进入该分支。新增 `SourceHttpGatewayTest` 2 项测试源码，累计 21 项；未执行 Gradle/单测/CI。

- **0935（AnalyzeUrl 非 URL 书源 CookieStore 命名空间）：** 固定上游 `AnalyzeUrl.init/setCookie` 在 source key 不是 URL 时以 `source.getKey()` 作为 CookieStore domain fallback；先合并该 source-key Cookie 与显式请求 Cookie（显式值覆盖 source-key 值），再由网络层合并请求 URL registrable-domain Cookie（URL-domain 值最终覆盖同名项）。本地此前只读取 URL 域名 Cookie，漏掉 TTS/非 URL source key。现为 `SourceHttpRequest` 增加可选 `cookieStoreKey`，factory 对非 HTTP(S) source id 透传；transport 通过内部 request tag 注入一次 source-key Cookie，并在发出首个 network request 前清除 tag，避免跨 redirect 重复注入；URL-domain Cookie 仍逐 network exchange 加载。Android CookieStore 的 get/set/replace/remove 与 memory fallback 支持非 URL namespace。新增 SourceRequestFactory 1 项、OkHttp transport 1 项、Android CookieStore helper 1 项测试源码；测试源码累计分别为 factory 30、transport 39、Android CookieStore 7，均未执行。固定上游静态对照 `AnalyzeUrl.kt`、`CookieManager.kt`、`CookieStore.kt`、`HttpHelper.kt`；未运行 Gradle/单测/CI。

- **0934（AnalyzeUrl 代理与 CookieStore 残留上游对齐）：** `followRedirects` 与 `followSslRedirects` 按上游同步开关；proxy cache 仅按 ProxyConfig 复用跨 source/client cookie policy；CookieStore 无论保存开关都加载，只有 CookieJar marker 存在才保存响应；自动 CookieJar 回调 no-op；对齐 Cookie map 空名称/空值及 clear persistent-only。OkHttp transport 测试源码 38 项、Cookie adapter 5 项、proxy parser 8 项、SOCKS5 3 项、unsafe TLS 2 项、Android CookieStore 6 项；均未执行 Gradle/单测/CI。
- **0933（AnalyzeUrl 代理/TLS/redirect/Cookie 上游兼容收尾）：** 已对齐 HTTPS downgrade/followSslRedirects、trust-all TLS/hostname verifier、registrable-domain 全局 CookieStore、persistent/session 分层、显式 Cookie 合并、CookieJar marker、每跳 response cookie 保存、4096 字符裁剪、set/replace/remove 语义、旧 source cookie 一次性迁移及 proxy client 跨 source cache。新增 transport/Cookie/TLS/app 测试源码；静态检查，未执行 Gradle/单测/CI。明确风险：证书/hostname 不验证、HTTPS 可降级、同域 Cookie 跨 source 共享。0934 又修正 redirect 开关耦合与 Cookie 保存/读取门禁。
- **0932（AnalyzeUrl 代理/DNS/timeout/redirect/Cookie 组合审计）：** 固定上游静态对照确认 proxy+dnsIp 互斥、dnsIp 仅覆盖原始 host、redirect 其他 host 回退基础 DNS、proxy 路由跨 redirect 保持、timeout 派生一致，CONNECT/SOCKS5 取消与超时分别已有 0931/0927 测试源码。0933 已按用户要求修正上述两项差异并补齐 TLS/CookieStore 上游行为。未改源码、未新增测试、未执行 Gradle/单测/CI。
- **0931（HTTP CONNECT 握手取消与超时）：** 新增 2 项 transport 测试源码，覆盖取消挂起 CONNECT 后关闭 proxy socket，以及 CONNECT 响应等待受 read timeout 限制；`OkHttpSourceRequestClientTest` 36 项。静态审查，未执行 Gradle/单测/CI。
- **0930（HTTP proxy HTTPS CONNECT 与连接复用）：** 对照 OkHttp proxyAuthenticator/ConnectionPool 语义，新增 HTTPS CONNECT 407→Basic 认证与同一 source/proxy keep-alive 复用测试源码；`OkHttpSourceRequestClientTest` 34 项。静态审查，未执行 Gradle/单测/CI。
- **0929（HTTP proxy 认证与跨 host 请求头）：** 对照固定上游 CookieManager 与 OkHttp redirect/authenticator 行为，跨 host redirect 移除 Authorization、保留显式 Cookie；HTTP proxy 首个 407 后发送 Basic，第二次 407 停止重试。新增 2 项 transport 测试源码，`OkHttpSourceRequestClientTest` 32 项。静态审查，未执行 Gradle/单测/CI。
- **0928（代理重定向与 Cookie 域隔离）：** 审计上游与本地 OkHttp proxy client 的 redirect 路由；source-scoped proxy 在跨 host redirect 后保持生效，CookieJar 对每个 redirect URL 按域匹配，source cookie store 隔离。新增 1 项跨 host proxy redirect/Cookie domain 测试源码；`OkHttpSourceRequestClientTest` 30 项。静态审查，未执行 Gradle/单测/CI。
- **0927（SOCKS5 代理连接生命周期）：** 对照固定上游 `Socks5Proxy.kt` 核对 connect timeout、握手 `SO_TIMEOUT`、delegate socket close、OkHttp `Call.cancel()` 与 SOCKS5 远端 DNS；本地实现保持上游语义，未发现生产 transport 修复缺口。新增 3 项 SOCKS5 tunnel 测试源码，`OkHttpSourceRequestClientTest` 29 项；factory 29 项、proxy parser 8 项、SOCKS5 protocol 3 项。均未执行 Gradle/单测/CI。
- **0926（AnalyzeUrl HTTP/SOCKS 代理客户端）：** 对照固定上游 `HttpProxyConfig.kt`、`HttpHelper.getProxyClient/parseProxyConfig` 与 `Socks5Proxy.kt`，实现 HTTP/SOCKS4/SOCKS5 配置解析、HTTP 407 首次 Basic 认证、SOCKS5 RFC 1929 认证与远端 DNS。SourceHttpRequest 携带 proxy config；factory 消费精确小写 source-header `proxy` 并拒绝与 dnsIp 并用；OkHttp client 按 sourceId/cookie policy/proxy config 隔离。新增 parser 8 项、SOCKS5 protocol 3 项测试源码；factory 29 项、transport 26 项，均未执行 Gradle/单测/CI。
- **0925（AnalyzeUrl source proxy header 边界）：** 消费精确小写 source-header `proxy`，空白值移除，非空值在代理 transport 未实现时 fail-closed；与 dnsIp 并用返回 INVALID_SOURCE，大小写行为与上游一致。新增 4 项 factory 测试源码，SourceRequestFactoryTest 26 项，未执行。
- **0924（AnalyzeUrl dnsIp/resolveIp 主机限定 DNS）：** 对照固定上游 `AnalyzeUrlNetworkOptions.kt`，补齐逗号分隔 IPv4/IPv6 literal 解析、`resolveIp` 别名、仅对请求 URL 原始 host 覆盖 DNS、其他 host 回退基础 DNS；`dnsIp` 从 resolver 透传到 OkHttp request，并按请求创建 scoped `Dns`。新增 DNS helper 4 项、resolver 1 项、factory 透传断言和 OkHttp client 集成测试源码；LegadoUrlResolverTest 37 项、SourceRequestFactoryTest 22 项、OkHttpSourceRequestClientTest 20 项。仅静态检查，未运行 Gradle/单测/CI。
- **0923（AnalyzeUrl type 请求方法语义）：** 对照固定上游 `getStrResponseAwait(type != null) → getByteArrayAwait() → getResponseAwait()`，确认二进制响应不走普通字符串请求分支；上游 `getResponseAwait()` 仅 POST 发 POST，其余方法（包括 HEAD）均发 GET。本地 `SourceRequestFactory` 原先把 type+HEAD 透传成 HEAD，已修正为 GET；普通文本 HEAD 仍保持 HEAD。新增 1 项 factory 回归测试，`SourceRequestFactoryTest` 累计 22 项。仅静态核对和源码检查，未运行 Gradle/单测/CI。
- **0922（AnalyzeUrl type 二进制响应与 base64 data URI）：** 对照固定上游 `getStrResponseAwait/getByteArrayAwait`：非空 type 走原始字节路径并输出小写 hex，绕过 WebView/webJs/bodyJs，但保留 URL-option js 在取字节前执行；空白 type 归一为 null。`SourceHttpResponse` 新增可选 `bodyBytes`，普通文本响应仍按 charset 解码并同时保留原始 bytes；type HTTP 响应不做文本解码。base64 `data:` URI 在 transport 内联解码，不创建 HTTP 请求，按固定上游完整解码，不设本地 8 MiB 限制。data URI 工厂分支提前返回，跳过 headers/cookies/HTTP 参数构造；HTTP type 分支仍按 charset 编码 query/form，但不使用 charset 解码响应。新增 resolver 3 项、gateway 1 项、OkHttp transport 3 项测试源码；分别累计 36/19/19，均未执行 Gradle/单测/CI。
- **0921（AnalyzeRule scalar HTML4 unescape 时序）：** 普通 scalar/string 链在最终字符串化后执行 HTML4 unescape；scalar URL 在 baseUrl/redirectUrl 处理前解码一次。initial payload URL 路径统一传原始值，避免双重解码；getStringList URL 列表不受 scalar 解码影响。新增 3 项回归测试源码，未执行 Gradle/单测/CI。
- **0920（AnalyzeUrl 重试执行边界审计）：** resolver 默认 retry=0、负数归零且无 0–5 上限；transport 仅对非 2xx/非 3xx 的已完成 HTTP 响应重试，不在 wrapper 层重试 IOException；每次重试前响应已被消费并关闭。与固定上游 retry 合同一致。静态审计，未改代码、未运行测试/CI。
- **0919（AnalyzeRule.getElements 初始 payload 保真）：** collection-root pipeline 原先以 `document.body` 初始化并将 body 字符串传给每段 @put；现以显式 `initialPayload.raw` 作为初始 Any?，并统一传入 CSS/XPath/JSONPath typed payload consumers 与 @put。新增 1 项 LinkedTreeMap JSONPath/原始对象 identity 回归测试源码；未运行 Gradle/单测/CI。
- **0918（AnalyzeRule.getElement 初始 payload 与 CSS/XPath 组合结果审计）：** CSS typed combination 保留原生 Jsoup Elements，XPath typed combination 保留 JXNode 列表；replacement 对整个 stage result 的 toString() 统一执行。发现并修复 getElement adapter 未使用 initialPayload.raw 且 @put 引用未定义 originalContent 的缺口；current 与每段 @put 现共用显式原始 payload。仅静态审计/修复，未运行 Gradle、单测或 CI；不代表验证通过。
- **0917（AnalyzeRule.getElement 初始 Any payload 与 Regex 首匹配）：** 起始 current 使用显式 initialPayload.raw；@put 使用原始对象；新增 Regex first-match API，未匹配返回 null、null capture 转 typed PARSE failure；新增两项回归测试源码，未执行。
- **0916（AnalyzeRule.getElement 多段原生对象链）：** 实现多段 SourceRule 顺序循环，按上游执行 @put/makeUpRule/null 检查/mode dispatch/replacement；CSS Elements、XPath JXNode list、JSON raw object、Regex 首条 capture row、JS raw callback、WebJS object/null decode 均保留类型，replacement 才转 String。新增两项多段链回归测试源码；dispatcher 测试源码更新为 53 项，未执行。
- **0914（AnalyzeUrl retry）：** 对齐固定上游 nullable Int 默认 0、负数 clamp 到 0、无 5 次上限；resolver/factory/transport 0–5 校验已移除，新增回归测试源码；未执行 Gradle/单测/CI。
- **0913（AnalyzeUrl 空白 body/headers）：** 对齐固定上游 `UrlOption.setBody/setHeaders` 的空白归一化；空白 body→null、空白 headers→空配置，新增 1 项 resolver 回归测试源码；未运行 Gradle/单测/CI。
- **最新 Stage 1 CI：** Run #85（Actions ID `48827754610`）失败于 `integration-contract:compileKotlin`；dispatcher 空规则分支结果类型与 XPathRuleEvaluator 的 Jsoup `Tag` 导入错误已在当前 main 修复，修复后未重新编译/验证。测试步骤和后续 Rhino/KSP/Room/Instrumentation 步骤均未执行。

- 唯一开发分支：`main`；exact HEAD 每次开始任务时从 GitHub 实时读取。用户已明确停止重复代码审查/去重，当前唯一目标为完成第二阶段。
- Run #5795（Actions ID `48879557006`）已结束，Android debug build 失败；由文档 push 自动触发，不是 Legado Stage 1/兼容性验证证据。
- 固定 Legado 上游：`330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 最新第三类登记：0931（0601–0931 共 331 条）。
- **第 1 阶段已正式验收通过：** Run #32 attempt 2（Actions ID `48662230003`，SHA `20d20e29`）完整成功；集成契约 524/524、Room JVM 15/15、Android Room Instrumentation 65/65，全部 0 failures/errors/skipped；Rhino 固定依赖/扩展源码校验、KSP/schema export、Instrumentation 编译成功，artifact 含真实生成的 `LegadoCoreDatabase/1.json`。
- **当前开发阶段：六阶段第 2 阶段——完整 AnalyzeRule / AnalyzeUrl。0902 已增加显式初始 payload typed contract，并实现 NativeObject / LinkedTreeMap scalar 与 list 快捷分支及 dispatcher 路由；0903 已核对 NativeObject 参数数量/分派顺序并保护 host callback 异常和取消边界；0904 已修正 getStringList nullable 输出与 LinkedTreeMap pre-makeUpRule raw key 语义；0905 已补 scalar HTML entity unescape、NativeObject JS/JSONPath list 保真、逐项 replacement 和 URL list 测试；initial payload adapter 测试源码累计 32 项，未执行；0906 已修正 NativeArray/NOT_FOUND adapter 与 getStringList 返回类型契约。** 0850–0851 新增 syntax-only parser 与边界 fixtures；0852 接入静态 selector 子集。parser 13 项、dispatcher 58 项、preparer 15 项、Regex evaluator 25 项、CSS evaluator 27 项、XPath evaluator 14 项、JSONPath evaluator 20 项、JSONPath result adapter 7 项、JSONPath scalar/list rule adapter 6 项、组合 evaluator 11 项、collection pipeline 21 项、collection stage value 11 项测试源码；AnalyzeRule URL adapter 10 项、LegadoUrlResolver 37 项、SourceHttpGateway 19 项、SourceRequestFactory 26 项、LegadoUrlParameterEncoder 13 项、OkHttpSourceRequestClient 20 项；均未执行。当前 selector-only bounded adapter 仍不是完整上游实现；0857 已新增 callback-driven SourceRule preparer，0858 补齐混合运算符/捕获组边界，0859 已接入受控 scalar/string 与 collection-root dispatcher；0860 新增独立 Regex collection 二维捕获行 API。0861 修正 @CSS direct mode 与 SourceRule href/src raw/dedup；0862 补 JSONPath innerRule 插值与空字符串保序；0867 修复 CSS collection `&&`/`%%` 分支失败传播并保留 `||` fallback；0868 对齐 JSONPath collection 列表/null 语义；0869 对齐 XPath XML/HTML 解析上下文与表格片段包装；0870 新增原始 JXNode typed collection API 和 XPath-only SourceRule 分派入口。0892 已新增多段 collection pipeline；JS raw Any?/WebJS object-list callback contract 已定义，但默认 fail-closed，生产 Rhino/WebView host 尚未接入。collection 的 makeUp token 与 replacement suffix 仍不执行。XPath evaluator 已新增返回 List<JXNode> 的 typed collection API，保留 Element/String/Number/Boolean/Date 等节点值类型；旧 List<String> API 作为兼容层保留。XPath-only SourceRule 分派入口已新增，但尚未接入生产 AnalyzeRule.getElements 全链路。0871 已对齐 AnalyzeRule scalar URL 结果首项选择、空值回退 baseUrl、redirectUrl 绝对化和 javascript/data URL 边界；新增 6 项测试源码未执行，尚未接入生产 dispatcher/gateway。0872 修复 SourceRequestFactory 对 origin/serverId 的 named-argument 签名不匹配，并将元数据写入 SourceHttpRequest；既有测试包含对应断言但未执行。0873 对齐 AnalyzeUrl 可选网络 options 的 timeout/followRedirects/webView truthiness、dnsIp/resolveIp/type/webJs 空值边界及 charset/origin/js/bodyJs 空白归一化；新增 5 项 resolver 测试源码，LegadoUrlResolverTest 累计 28 项，未执行。0874 对齐 AnalyzeUrl.init 对 source baseUrl 的首个逗号+对象 options 后缀剥离；新增 2 项 resolver 测试源码，LegadoUrlResolverTest 累计 30 项，未执行。0875 对齐 URL option headers 的 null/字符串/数字/布尔标量字符串化；新增 1 项测试源码，LegadoUrlResolverTest 累计 31 项，未执行，复杂对象/数组仍 fail-closed。0876 对齐 URL option js null 时保留已解析 URL、bodyJs null 时转换为字符串 null；新增 2 项 SourceHttpGateway 测试源码，累计 13 项，未执行。0877 对齐 URL option js/query 编码时序；0878 对齐 header 大小写敏感覆盖与 addHeader 追加；0879 对齐 GET/HEAD query、POST form/body、Content-Type 和空 body；0880 补齐 URL js/bodyJs Failure 与 CancellationException 传播。新增测试源码分别为：SourceRequestFactory 21 项、encoder 13 项、OkHttp transport 15 项、gateway 18 项；均未执行。0881 新增 evaluateSourceRuleUrl 静态 SourceRule URL-mode 入口，将 selector dispatcher 输出接入 scalar URL 首项/baseUrl/redirectUrl 适配；新增 3 项 dispatcher 测试源码，累计 44 项，未执行。0882 新增 resolveListResults/evaluateSourceRuleUrls，对齐 getStringList(isUrl=true) 的逐项绝对化、空绝对结果过滤与绝对化后去重；空列表不回退 baseUrl。新增 3 项 URL adapter + 2 项 dispatcher 测试源码，adapter 9 项、dispatcher 46 项，未执行。0883 固定上游审计确认 collection-root 只执行逐段 @put，不调用 makeUpRule 或 replacement suffix。0884 新增 LegadoCollectionStageValue、原生 CSS Elements/JSON Any? 结果适配和单段 typed dispatcher；新增 12 项测试源码未执行。JS/WebJS raw host values 与组合 typed branches fail-closed。0885 固定上游消费者审计确认 CSS/XPath/JSON/Regex 的 typed 输入规则；0886 纠正清单中“先做多段 dispatcher”的旧指令。0888–0890 已分别补齐 CSS/XPath/Regex typed payload consumers；0891 复核四种模式输入矩阵；0892 新增多段 collection pipeline 与 raw JS/WebJS typed callback contract，并补 JSONPath typed payload 组合规则。生产 Rhino/WebView host 尚未实现 raw callback；所有新增测试源码均未执行。
- Book/BookChapter/SearchBook DAO 尚未接入 search/detail/TOC 生产读写路径，归属第 4 阶段统一执行链。
- Rhino 扩展 API、BaseSource 与 JS lifecycle 属第 3 阶段；PoC-3 仍 NOT APPROVED，生产 nested `java.ajax` 保持 fail-closed。
- 不进入第二层八大类完整验收；仍受单独授权约束。
- **最新实现 0922：** type 非空时执行 raw-byte lowercase-hex 响应，忽略 WebView/webJs/bodyJs 和响应 charset 解码，但保留 URL-option js；普通文本响应保持解码并额外保留原始 bytes。base64 data URI 在 transport 内联解码，按固定上游完整解码，不设本地 8 MiB 限制，不发起 HTTP 请求。新增 resolver/gateway/OkHttp 测试源码 3/1/3 项，累计 36/19/19，未执行 Gradle/单测/CI。
- **最新审计 0921：** 对照固定上游 AnalyzeRule.getString 的最终返回路径，补齐普通 scalar 链末尾 HTML4 unescape 与 scalar URL 在 URL 解析前单次 unescape；initial payload URL 分支避免重复解码。新增 3 项回归测试源码，未执行 Gradle/单测/CI。

当前测试源码尚未运行。AnalyzeUrl 的 getInputStreamAwait、getErrResponse/getErrStrResponse、upload、Glide/Media 与 getSource/getTag/put/get/isPost 等未接 API 依赖 BaseSource/Rhino/Android host ABI，留第三阶段；第二阶段下一步核对 `@CSS:` 显式前缀在 scalar 与 object/collection 路径的语义差异。

## 最新任务简记

- **0911（AnalyzeRule collection-root 最终解包审计）：** 固定上游 List/Array/NativeArray 解包与 null/NOT_FOUND 过滤时序已静态对照；中间阶段保留原始对象身份，NativeArray 延迟读取。发现生产 Rhino runtime 未接入 `fromRhinoResult`/真实 NOT_FOUND reader，真实 NativeArray 可能在最终解包被丢弃。未改代码、未运行测试/CI。下一步 0914 继续盘点第二阶段剩余静态缺口；生产 host adapter 延后至第三阶段。
- **0910（AnalyzeByJSonPath getObject/getList 与 collection 入口）：** 固定上游 `getObject` 原样返回 `ctx.read(rule)`，不转换类型；`getList` 严格接受 List 并复制 ArrayList，非 List/数组/标量/null/读取异常回退空列表。`getList` 组合 `&&/||/%%` 跳过空分支、`||` 首个非空短路、`%%` 按首个非空列表长度交错并跳过 null；`getElement` JSON mode 用 getObject，`getElementsRaw/getElements` 用 getList。collection pipeline 已统一复用 `LegadoJsonPathResultAdapter.parse/getList`，ReadContext复用、String/原生对象解析遵循上游，不再接受 Java Array。补充 getObject raw typed API；在现有测试中扩展异常/空值/Array边界，无新增测试方法。未运行 Gradle/测试/CI，生产 Rhino host 未接线。
- **0909（AnalyzeByJSonPath innerRule 与 scalar/list 组合）：** 固定上游 splitRule 先选最早顶层运算符，再按同一运算符切分并递归；scalar getString 只识别 &&/||，list getStringList 识别 &&/||/%%。scalar && 顺序拼接非空分支并换行，|| 首个非空短路；list && 顺序拼接、|| 首个非空短路、%% 按位置交错且受首个非空列表长度限制。innerRule 仅替换返回非空值的平衡 {$...} token，未解析 token 按上游 innerRule 游标推进规则保留，无成功替换时回退完整原规则。读取异常按 API 回退空字符串/空列表。新增隔离 LegadoJsonPathRuleAdapter 和 6 项测试源码，未执行 Gradle/测试/CI；生产 Rhino host 未接线。
- **0908（AnalyzeByJSonPath raw result 与 scalar/list 解包）：** 固定上游 parse 对 ReadContext/String/其他对象的处理；新增 raw JSONPath read 保留 Any?，并分别对齐 getString（List 换行拼接、scalar/null toString）、getStringList（List 逐项 stringify、scalar/null 单项列表）与 getList（仅 List，复制 ArrayList；非 List 返回空列表）的结果形状。raw read 保留 typed Failure，便于诊断；各转换 API 对读取错误回退上游默认空结果。确认 NOT_FOUND 过滤只属于 AnalyzeRule.getElements 的 JS collection 最终解包，不属于 JSONPath analyzer。新增 7 项测试源码，未执行 Gradle/测试/CI。
- **0907（第二阶段 NativeObject raw result 与 preparer callback 边界）：** 固定上游 `getString/getStringList` 与 `SourceRule.makeUpRule`：NativeObject scalar JS/JSONPath 结果按对象 `toString()`、null 为空串；list 路径 String 拆行、List 仅执行擦除后的 `as? List<String>`，非 List/null/Undefined/NOT_FOUND/数组普通模式返回 null、URL 模式返回空列表。修正 preparer 的 @put、@get、nested-rule 与 JS 插值回调异常为 typed Failure，CancellationException 原样传播。新增 initial payload 3 项（累计32）和 preparer 3 项（累计15）测试源码，未执行 Gradle/测试/CI。
- **0906（第二阶段 Rhino typed result adapter 与 getStringList 类型契约）：** 固定上游 `getStringList` 最终分支：null→null；String→按换行拆分；URL 模式只对 List 逐项绝对化、非 List→空列表；非 URL 模式为擦除后的 `as? List<String>`，不 stringify 列表项。NativeArray/Array/Scriptable.NOT_FOUND 等非 List 值不会被当作 Java List。initial payload evaluator/URL dispatcher 已对齐 nullable List<String> 返回。新增显式 Rhino collection adapter：固定 NativeArray 精确类名、host 注入 NOT_FOUND identity 与元素读取 callback；原生 NativeArray 保持跨段 identity，元素读取 callback 延迟到最终解包以观察后续 JS 修改，再过滤 null/NOT_FOUND；异常 typed Failure、取消原样传播。pipeline 支持 adapter wrapper。新增测试源码：initial payload 29、collection stage 11、pipeline 20；未执行 Gradle/测试/CI。

- **0905（第二阶段初始 payload 标量解包与列表结果矩阵）：** 对照固定上游 `AnalyzeRule.getString/getStringList`，补齐 NativeObject/LinkedTreeMap scalar stringification 后 HTML entity unescape；固定 jsoup Parser entity decoder，覆盖 named/numeric entities。补齐 NativeObject JS/JSONPath List 原样保留、list replacement per-item、URL list absolute/dedup tests。测试源码累计 29 项；未运行 Gradle/测试/CI。

- **0904（第二阶段 getStringList nullable 与 LinkedTreeMap 原始键语义）：** 对齐固定上游 null/非 List/String/List/URL list 输出契约；String 先按换行拆分，非 URL 非 List 返回 null，URL 非 List 返回空列表，URL List 绝对化/过滤空项/去重。新增 `ParsedLegadoSourceRule.rawRule` 保存 SourceRule 构造后、makeUpRule 前的原始 key（剥离 mode prefix/@put，但保留 suffix 和动态 token）；LinkedTreeMap scalar/list shortcut 改按 rawRule 直接取值。新增 4 项测试，initial payload adapter 测试累计 20 项；未执行 Gradle/测试/CI。 

- **0903（第二阶段 NativeObject 参数数量与 host callback 边界）：** 对照固定上游 `330e606c` 的 `getParamSize() == ruleParam.size` 与 NativeObject 首段顺序，确认 put→makeUpRule→JS/JSON→paramCount>1 返回展开规则→property lookup；补参数数量矩阵测试。为 makeUpRule、JS、JSONPath、property callbacks 增加 typed exception boundary，CancellationException 原样传播。新增 6 项测试源码，initial payload adapter 测试累计 16 项；未运行 Gradle/测试/CI，生产 Rhino host 未接线。

- **0902（第二阶段 NativeObject / LinkedTreeMap 初始 payload 快捷分支）：** `SourceDocument.initialPayload` 增加显式分类类型；仅接受固定 Rhino NativeObject / Gson LinkedTreeMap 精确运行时类型。LinkedTreeMap 按首条 SourceRule key 直接访问，跳过 @put/makeUpRule/selector/replacement；NativeObject 通过 host callbacks 执行属性/JSONPath/JS，并保留 raw 对象身份。scalar getString 与 list getStringList 均实现，URL scalar/list 语义分别沿用已有 URL adapter。dispatcher 已接 scalar string、scalar URL、URL-list 入口。新增 10 项测试源码；未运行 Gradle/单元测试/CI，生产 Rhino host 尚未接线。


- **0901（第二阶段 scalar JS 原始结果保真）：** 新增 raw `Any?` scalar JS callback；JS mode 保留 null 与原始对象，null 跳过 replacement，未替换对象可原样传递至下一 JS segment；新增 2 项 dispatcher 测试源码，累计 49 项，未执行。0902 已完成 SourceDocument 初始 payload typed contract、NativeObject/LinkedTreeMap scalar 与 list 快捷分支及 dispatcher 路由。

- **0900（第二阶段 @get 变量作用域与初始 payload 分支审计）：** 固定上游变量读取优先级 localBindings（含显式空值）→ bookName/title → chapter/book/ruleData/source 首个非空值；写入优先级 chapter→book→ruleData→source。当前只有 context callbacks，无生产变量 owner；补接口契约和 1 项 @get 委托/空值测试源码，未执行。NativeObject 与 LinkedTreeMap 的初始内容快捷分支要求保留 Any?，当前 SourceDocument String body 无法表达；scalar JS callback 也无法表达 null/原始对象。replacement 顺序确认 put→makeUpRule→null 检查→selector→suffix（suffix-only 跳过 selector）；LinkedTreeMap 例外直接取首 key。未运行 Gradle/测试/CI。

- **0899（第二阶段标量 @put 原始内容作用域）：** scalar preparer 分离 @put 的原始 content 与 makeUpRule 当前阶段 content；dispatcher 每段以 document.body 作为 putContent。新增 1 项 dispatcher 测试源码，累计 47 项，未执行。
- **0898（第二阶段标量 JS 插值原始值语义）：** 新增原始标量插值回调 contract，按上游规则省略 null、保留 String、格式化整数 Double、对其他对象调用 toString()；新增 1 项 preparer 测试源码，累计 11 项，未执行。
- **0897（第二阶段标量 makeUpRule 动态片段顺序）：** 对齐上游逆序求值、正序拼接；修正嵌套规则前缀识别，单斜杠路径不再误判为嵌套规则。新增 2 项 preparer 测试源码，未执行。
- **0896（第二阶段 NativeArray collection 中间态身份与最终解包）：** 对照固定上游 `AnalyzeRule.getElements` 的 List/Array/NativeArray/null/`Scriptable.NOT_FOUND` 最终分支；新增跨段测试验证 host-confirmed NativeArray 原始对象身份传给下一 JS stage，并由显式 wrapper 在最终阶段解包。新增 1 项 pipeline 测试源码，累计 18 项，未执行；生产 Rhino adapter 尚未接线。
- **0895（第二阶段各 selector mode collection 组合语义）：** 完整 pipeline 入口新增 CSS/XPath/JSONPath 的 `||` fallback 与 `%%` interleave 回归，以及 Regex `&&` 多段抽取语义回归。新增 4 项 pipeline 测试源码，累计 17 项，未执行；生产 Rhino/WebView callbacks 仍 fail-closed。
- **0894（第二阶段跨模式 typed collection pipeline 输入矩阵）：** 新增 CSS Elements → raw JS identity → XPath JXNode，以及 JSONPath Map 列表 → raw JS HTML 转换 → CSS Element 两条跨段测试链路。新增 2 项 pipeline 测试源码，累计 13 项，未执行；生产 Rhino/WebView raw callbacks 仍未接入。
- **0893（第二阶段 SourceRule collection 多段切分与 @put 时序核对）：** 固定上游 `splitSourceRule` 先扫 JS_PATTERN、再扫 WebJS_PATTERN；`getElements` 对每段先执行 putRule，再判断当前 result 是否为 null；putRule 的 value 由 `getString(valueRule)` 求值，使用 AnalyzeRule 原始 content。当前 pipeline 已在每段 null-check 前以原始 `document.body` 执行 @put。新增 2 项测试源码，覆盖跨段 @put 原始 content 作用域与 null 中间结果后仍执行 @put；pipeline 测试源码累计 11 项，未执行。
- **0892（第二阶段 typed collection pipeline）：** 新增 `LegadoCollectionPipelineEvaluator` 与 dispatcher 入口，按 SourceRule 段逐段执行 `@put`，分派 DEFAULT/XPATH/JSON/REGEX/JS/WEB_JS 并传递原生 typed payload；collection-root 不执行 makeUpRule/replacement suffix。增加 raw JS `Any?` 与 WebJS object-list callback contract，默认 fail-closed，生产 Rhino/WebView 尚未接入。JSONPath typed payload 增加 `&&`/`||`/`%%` 组合支持。新增 pipeline 9 项、stage value 7 项、JSONPath 2 项测试源码，未执行；补齐 null 中间值跳过后续阶段及 host-confirmed NativeArray 对象身份保留/最终解包。
- **0891（第二阶段 typed consumer 输入矩阵审查）：** 核对 CSS/XPath/JSONPath/Regex 各自 typed payload consumers；没有名为 `evaluateCollectionPayloadStage` 的通用方法，统一执行入口由 0892 pipeline 提供。
- **0890（第二阶段 Regex typed payload consumer）：** 新增 `evaluateSourceRuleRowsFromPayload`，按上游 `res.toString()` 处理输入并保留二维捕获行；新增 1 项测试源码，未执行。
- **0889（第二阶段 XPath typed payload consumer）：** 新增 `evaluateNodesFromPayload`，原生接受 JXNode、Document、Element、Elements；新增 3 项测试源码，未执行。
- **0888（第二阶段 CSS typed payload consumer）：** 新增 `evaluateElementNodesFromPayload`，原生复用 Element/Element-backed JXNode，其他输入按上游 `toString()` 解析；新增 3 项测试源码，未执行。
- **0887（第二阶段 JSONPath typed payload consumer）：** 新增 Any 原生 payload 输入入口，ReadContext 复用、String 解析、其他对象直接 JsonPath.parse(Any)，新增 3 项测试源码未执行；CSS/XPath/Regex 的后续 typed consumer 已分别登记于 0888–0890。
- **0886（第二阶段 collection typed consumer 实施门槛）：** 统一 Quick Start/CI Summary 的顺序，先实现 typed consumer adapters 与输入矩阵测试，后实现多段 dispatcher；禁止把 typed payload 通用字符串化。仅文档纠偏与源码边界复核，无代码/测试执行。
- **0885（第二阶段 collection typed consumer audit）：** 对照固定上游确认 CSS、XPath、JSONPath、Regex 消费前一阶段 Any typed payload 的构造器行为；本地仍需 mode-specific adapters，未改代码/未运行测试。
- **0884（第二阶段 AnalyzeRule typed collection stage）：** 新增类型化中间值 contract，保留 Jsoup Elements、JXNode、JSON Any?、Regex capture rows、WebJS object list、JS raw value/NativeArray adapter；CSS 增加原生 Elements API，JSONPath 增加 raw values API，dispatcher 新增单段 typed stage 入口。支持静态 CSS/XPath/JSONPath 与 Regex，逐段 @put；不执行 makeUpRule/replacement。JS/WebJS 和 mixed-type combination fail-closed。新增 12 项测试源码，未执行。
- **0883（第二阶段 AnalyzeRule collection-root 上游语义审计）：** 固定上游 getElements 逐段 putRule 后按 Mode 生成 Any typed 中间结果；不调用 makeUpRule、不执行 replacement suffix；最终解包 List/Array/NativeArray 并过滤 null/NOT_FOUND。仅静态对照，未改代码/未运行测试。
- **0882（第二阶段 AnalyzeRule URL 列表结果）：** 新增 URL 列表适配与 SourceRule dispatcher 入口，对齐逐项绝对化、空结果过滤、绝对化后去重；新增 3 项 adapter + 2 项 dispatcher 测试源码，未执行。
- **0881（第二阶段 AnalyzeRule scalar URL 结果接入）：** 新增静态 SourceRule URL-mode dispatcher 入口，连接 selector 输出与首项/baseUrl/redirectUrl 适配；新增 3 项 dispatcher 测试源码，未执行。
- **0880（第二阶段 AnalyzeUrl 脚本失败/取消传播）：** 新增 4 项 gateway 测试源码，覆盖 URL js/bodyJs Failure 和 CancellationException 原样传播，未执行。
- **0879（第二阶段 AnalyzeUrl GET/HEAD/POST 编码）：** 对齐 query/form 编码、精确 Content-Type、null/空白 body 与 JSON/XML 默认媒体类型；新增 3 项 encoder + 2 项 factory 测试源码，未执行。
- **0878（第二阶段 AnalyzeUrl header 大小写语义）：** 精确键名覆盖、大小写不同的 header 并存，transport 使用 addHeader；新增 transport 测试并更新 factory 断言，未执行。
- **0877（第二阶段 AnalyzeUrl URL js/query 编码时序）：** 新增 urlForScript 原始 query 通道，URL js 在 query 编码前读取原值，脚本返回后再由请求工厂按 charset 编码；新增 1 项 resolver + 1 项 gateway 测试源码，未执行。
- **0876（第二阶段 AnalyzeUrl URL js/bodyJs null 语义）：** URL js null 保留原 URL，bodyJs null 转字符串 null；新增 2 项 SourceHttpGateway 测试源码，累计 13 项，未执行。
- **0875（第二阶段 AnalyzeUrl URL option headers 值转换）：** headers null/字符串/数字/布尔标量值按上游 toString 语义转成文本，复杂对象/数组 fail-closed；新增 1 项测试源码，resolver 测试累计 31 项，未执行。
- **0874（第二阶段 AnalyzeUrl baseUrl options 边界）：** 对齐 source baseUrl 首个逗号+JSON 对象 options 后缀剥离，不把 baseUrl options 当作当前请求 options；新增 2 项测试源码，resolver 测试累计 30 项，未执行。
- **0873（第二阶段 AnalyzeUrl 可选网络 options 语义）：** 对齐 timeout/followRedirects/webView 与可选 dnsIp/resolveIp/type/webJs、charset/origin/js/bodyJs 的空值边界；新增 5 项 resolver 测试源码，LegadoUrlResolverTest 共 28 项，未执行。
- **0872（第二阶段 AnalyzeUrl 元数据请求透传修复）：** 修复 SourceRequestFactory 私有 createRequest 缺少 origin/serverId 参数及 SourceHttpRequest 构造漏传的问题；既有 factory 测试包含对应断言，未执行。
- **0871（第二阶段 AnalyzeRule scalar URL 结果语义）：** 新增独立 URL 结果适配器，复现 JSoup getString0 首项/空串与 AnalyzeRule isUrl 空值回退 baseUrl、非空值按 redirectUrl 绝对化；HTTP(S)/base64 data URL 保留，redirectUrl 存在时 javascript 前缀返回空串；新增 6 项测试源码，未执行，尚未接生产 dispatcher/gateway。
- **0870（第二阶段 XPath typed collection 节点保真）：** 新增 evaluateNodes 原始 JXNode 列表 API、旧字符串兼容层与 XPath-only SourceRule 分派；新增 4 项测试源码，XPath evaluator 共 11 项，均未执行；生产 AnalyzeRule.getElements 链尚未连接。
- **0869（第二阶段 XPath 解析上下文与 collection 回归）：** 对照固定上游 `AnalyzeByXPath.strToJXDocument` 与 `SourceHtmlParser`，XML 声明使用 XML parser，HTML 使用 Legado TagSet，补齐 `</td>`/`</tr>`/`</tbody>` 表格片段外壳；新增 3 项 XPath 测试源码，XPath evaluator 测试源码累计 7 项。JXNode collection 仍字符串化，未实现上游原始节点列表语义；未执行测试。

- **0868（第二阶段 JSONPath collection 列表语义）：** 按固定上游 `getList()` 只接受列表/数组结果，拒绝将标量/对象包装为单元素列表；保留 null 槽位和重复项，`%%` 合并时跳过 null。新增 2 项 JSONPath evaluator 测试源码，未执行。

- **0867（第二阶段 CSS collection 组合错误传播）：** collection 选择器改用结果感知组合执行；`&&`/`%%` 分支失败向上传播，`||` 继续允许有效 fallback。新增 1 项 CSS evaluator 测试源码，未执行 Gradle/测试/CI。

- **0866（第二阶段 AnalyzeUrl 元数据贯通）：** 将 origin/serverID 从 LegadoResolvedUrl 传递到 SourceHttpRequest，保留为上层来源/WebDAV 元数据，不映射 HTTP header/body。新增 factory 传播测试源码，未执行 Gradle/测试/CI。

- **0865（第二阶段 AnalyzeUrl 元数据保真）：** 按固定上游保留 URL option origin 与 serverID 到 LegadoResolvedUrl，作为上层元数据而非 HTTP 请求字段；非整数 serverID fail-closed。新增 2 项测试源码，未执行 Gradle/测试/CI。

- **0864（第二阶段 CSS SourceRule 值后缀边界）：** 对齐上游 `AnalyzeByJSoup.getResultLast`：scalar SourceRule 的默认 CSS 规则若无最终 `@value` 后缀返回空结果，不再擅自把裸 selector 当作 text；显式 `@CSS:` direct selector 必须带最终 value suffix，否则 fail-closed。通用 `CssRuleEvaluator` 继续保留旧版 bare-selector-to-text 便捷行为，避免破坏既有非 SourceRule 调用。新增 dispatcher 1 项测试源码；未执行测试。
- **0863（第二阶段 JSONPath collection 值类型）：** 对照上游 `AnalyzeByJSonPath.getList` 的对象返回语义，collection adapter 对 String/Number/Boolean primitive 输出不再添加 JSON 引号，Map/List/Array 等复合值仍序列化为独立 JSON fragment，保持原始顺序和重复项；避免把字符串章节/书名误传成带引号的 JSON 文本。新增 JSONPath evaluator 1 项测试源码；未执行测试。
- **0862（第二阶段 JSONPath 内嵌规则与空项保序）：** 对照固定上游 `AnalyzeByJSonPath.innerRule("{$.")`，补齐平衡 `{...}` 内嵌 JSONPath 求值、多 token 顺序替换、组合分支内插值和无成功替换时回退原 JSONPath；scalar JSONPath 列表保留空字符串项与原顺序，不再提前过滤；tokenizer 结构错误转换为受控 Failure，空 SourceRule scalar/collection 入口返回空结果。新增 JSONPath 5 项、dispatcher 2 项测试源码；未执行测试。
- **0861（第二阶段 CSS selector 上游模式与属性值）：** 在解析结果中保留 `@CSS:` direct-CSS 标记，避免被误当成默认模式的 `@` 链式 selector；SourceRule scalar 提取 `href/src` 返回原始属性值，URL 绝对化留给 `AnalyzeRule.getString(isUrl)` / AnalyzeUrl；`href/src` 与普通属性一样过滤空值并去重。通用 CSS evaluator 保留默认 URL 归一化行为以兼容既有调用。新增 CSS 1 项、dispatcher 3 项测试源码；未执行测试。
- **0860（第二阶段 Regex collection 捕获行）：** 对照固定上游 `AnalyzeByRegex.getElements`，新增二维捕获组行 API（group 0 + 全部捕获组），中间 `&&` 阶段拼接 full matches；加入 deadline/数量/输出上限。SourceRule 入口仅接受 all-in-one 冒号 Regex 单段规则并先执行 @put；动态 makeUp token/替换后缀/非 Regex 模式 fail-closed。Regex evaluator 新增 4 项、dispatcher 新增 2 项测试源码；未运行 Gradle/测试/CI。
- **0858（第二阶段混合规则与 SourceRule 边界）：** 对照固定上游 `RuleAnalyzer.splitRule`，补充首个顶层分隔符驱动的混合 `&&`/`||`/`%%` 递归顺序夹具；修正 `$0` 必须保留字面量、`$1–$99` 才是捕获引用，并对齐捕获列表缺项/非列表回退；修正 `###` 首次替换无匹配返回空、无效正则返回 replacement。新增组合规则 2 项、parser 1 项、preparer 3 项测试源码；未运行 Gradle/测试/CI。
- **0857（第二阶段 SourceRule 动态预处理登记，未验证）：** 新增回调驱动的 SourceRule preparer，按上游顺序执行 @put、@get、捕获组、{{ }} JS/规则引用，并在展开后解析替换后缀；新增 5 项测试源码。新增 ### 首次替换语义适配。未运行 Gradle/测试/CI，未接生产链。
- **0856（第二阶段组合行数对齐登记，未验证）：** 对照固定上游修正 `RuleCombinationEvaluator` 三条 `%%` 路径，统一以首个非空分支长度限定交错行数；新增空首分支结果感知回归测试，修正 SourceRule 组合预期。未运行 Gradle/测试/CI。
- **0855（第二阶段组合 SourceRule 执行登记，未验证）：** 静态 SourceRule scalar/collection-root 入口逐分支执行 `||` fallback、`&&` 拼接、`%%` 交错（行数受首个非空分支限制），并支持分支模式继承/覆盖；补充 CSS、XPath、JSON 组合测试。dispatcher 第二阶段新增测试源码累计 6 项，parser 11 项；未运行 Gradle/测试/CI。动态/脚本/正则/替换仍 fail-closed。
- **0854（第二阶段组合规则边界登记，未验证）：** 静态 SourceRule 适配器检测顶层组合运算符，未接上游分支语义前拒绝误入单 selector evaluator；新增 1 项拒绝边界测试，dispatcher 测试源码累计 5 项。未运行 Gradle/测试/CI。
- **0853（第二阶段集合根适配登记，未验证）：** 新增 evaluateSourceRuleElements，将静态 SourceRule 的 collection-root 结果分别交给 CSS/XPath/JSONPath 集合 evaluator；与 scalar 入口分离。新增 1 项集合根测试，dispatcher 测试源码累计 4 项；未运行 Gradle/测试/CI。
- **0852（第二阶段静态适配登记，未验证）：** 将单段静态 SourceRule 映射到 CSS/XPath/JSONPath selector evaluator；动态变量、JS/WebJS、Regex、替换后缀和多段规则 fail-closed。补充 JSON 上下文跨片段传递、1 项 parser 和 3 项 dispatcher 测试源码。未运行 Gradle/测试/CI；完整 AnalyzeRule 仍未完成。
- **0851（第二阶段测试源码登记，未验证）：** 新增 4 项固定上游 SourceRule 边界 fixture：malformed @put 清理、多段 @put 后值覆盖、capture-group 与 replacement suffix 隔离、额外 ## 尾段保留。parser fixture 总数 10 项；未运行 Gradle/测试/CI，未接 dispatcher。AnalyzeRule 仍未完成。
- **0850（第二阶段源码登记，未验证）：** 对照固定上游 AnalyzeRule.splitSourceRule / SourceRule 与 AppPattern，新增 syntax-only parser，识别 Mode、JS/WebJS 片段、put/get/内嵌 JS、capture-group 和 replacement suffix；新增 6 项测试源码。未运行 Gradle/测试/CI，未接入生产 dispatcher；AnalyzeRule 仍未完成。

- **0842：** 修复 ReplaceRule codec 缺省 `order` 错用 0 的问题，改为固定上游模型默认 `Int.MIN_VALUE`；新增缺省/显式 0 回归测试。ReplaceRule codec 测试源码 9 项，未执行，无 CI 通过证据。
- **0843（验证证据）：** 专用 Stage 1 Run #24 的 539 项集成/JVM 测试全部通过，KSP/schema export 与 Android Instrumentation Kotlin 编译成功；Android Instrumentation 因模拟器安装完整性验证超时而 0 项运行。专用测试 workflow 已加入临时模拟器关闭包验证设置，Run #25 进行中；不能据此宣布第一阶段完成。
- **0844（验证与修复）：** 专用 Stage 1 Run #25 实际运行 Android Instrumentation 64 项，35 通过、29 失败；539 项集成/JVM、KSP/schema export、Instrumentation Kotlin 编译成功。定位 Book/SearchBook 动态时间默认值重复解码导致 typed/raw 假阳性，以及测试夹具的 REPLACE 外键级联、缺失来源父行和断言错误。已补齐稳定 projection snapshot、动态字段校验、DAO UPDATE 与回归夹具；Android Instrumentation 源码 65 项，Run #26 正在验证。

- **0840：** 对照固定上游六类 Rule 默认值/deserializer 语义，新增缺省属性、空对象、显式 null、legacy JSON-string 的完整契约矩阵；覆盖 ReviewRule.enabled=false 与 BookSource 规则属性整体 null。模型契约测试源码 63 项，未执行，无 CI 通过证据。
- **0841（整轮静态审查，不是 CI 运行）：** 复核模型/规则/无损序列化/Room mapper 与 DAO/导入导出/迁移边界；未发现可由 pinned upstream 与当前源码直接证实的新缺陷。模型契约 63 项、Room JVM 15 项、Android Instrumentation 64 项均未执行；KSP/schema export 无产物；第一阶段仍 PARTIAL / NOT VERIFIED。


- **0828：** 扩展 BookChapter/SearchBook 身份相等边界测试，补充不同章节 URL、不同搜索结果 bookUrl 不相等断言；测试源码未执行。
- **0829：** 新增 `LegadoCoreModelStore.books()` 完整集合读取入口，单一事务验证全量 Book typed/raw 身份及字段投影后按 DAO 顺序返回；新增 future 字段与缺失 raw 拒绝测试源码，未执行。
- **0830：** 新增 `LegadoCoreModelStore.bookSnapshot(bookUrl)`，同一事务读取 Book 与有序 TOC，校验全量 Book 与目标章节 typed/raw 完整性，避免分开读取造成跨刷新快照混合；新增无损/顺序/null 回归源码，未执行。
- **0831：** 新增 `LegadoCoreModelStore.searchBook(bookUrl)` 单条 SearchBook 原子读取，校验全量 typed/raw 身份、来源父项及已知字段投影；新增 future 字段保留与 null 边界测试源码，未执行。
- **0832：** 复核当前 Room 与迁移 owner：书源 facade 已委托 Room；Book/Chapter/SearchBook 仓储读取 API 已存在但尚未接入统一生产链；Badcat 收藏/文件夹/进度/书签/历史仍未迁移。`hhmss.db` 无仓库 schema 证据，原版数据只读。仅静态审计，无测试/CI 结果。
- **0835：** 静态重新计数 Android Room Instrumentation 源码：核心持久化类 58 项、独立书源迁移类 5 项，合计 63 项；模型契约 59 项、Room JVM 契约 15 项不变。仅计数审计，未执行测试/Gradle/KSP/schema export，无 CI 通过证据。
- **0836：** 修复显式 previousBookUrl 换源替换在目标 Book 已存在时漏校验旧 Book raw JSON 已知字段投影的问题；新增拒绝损坏旧快照并保留两侧 Book/TOC 的 Android Instrumentation 测试源码。核心 Room 测试源码 59 项、迁移 5 项，合计 64 项；未执行，无 CI 通过证据。
- **0837：** 对照固定上游 `BookSource.kt` 修复本地 `LegadoUpstreamBookSource` 的身份相等/hashCode，改为仅按 `bookSourceUrl` 判断；新增相同 URL 元数据变化、hashCode、Set 去重及不同 URL 边界契约测试源码。模型契约测试源码 60 项，未执行，无 CI 通过证据。
- **0838：** 对照固定上游 `ContentRule.toString()`，修复本地 `LegadoContentRule` 自动字符串表示泄漏 `rawJson` 且无条件输出批量字段的问题；按上游格式实现，并新增普通/批量规则回归契约测试源码。模型契约测试源码 61 项，未执行，无 CI 通过证据。
- **0839：** 修复六类规则模型的 `equals/hashCode` 将内部 `rawJson` 纳入身份的问题；按 pinned upstream 持久字段计算相等和 hashCode，并新增六类规则回归契约测试源码。模型契约测试源码 62 项，未执行，无 CI 通过证据。

- **0726：** 六类 BookSource Room rule converter typed round-trip、legacy JSON-string 和跨列错配测试。
- **0727：** 六类规则编辑后无损导出与未知字段保留测试。
- **0728：** Room 单一数据所有者、身份键、事务和迁移边界审计。
- **0729：** 独立四实体 LegadoCoreDatabase、DAO、BookSource 单一 repository 和旧 AtomicFile 幂等迁移；源码已提交，未验证。
- **0730：** 修复同 URL Book 普通更新误用 REPLACE 导致章节级联删除；Room 回归源码覆盖 TOC/future field 保留、raw 扩展级联与搜索结果过期清理，未执行。
- **0731：** app 层四实体 Room 注解、主键/索引/外键/defaultValue 与 pinned manifest 对照测试，未执行。
- **0732：** Book+TOC 替换触发唯一索引冲突时的事务回滚及 future raw 保留测试，未执行。
- **0733：** 文件数据库 close/reopen 后四类模型记录及 future JSON 持久化测试，未执行。
- **0734：** 对照上游 AppDatabase schema 113，修正 Book 五个字符串 SQL 默认值的 pinned manifest 与测试期望；未执行。
- **0735：** 修正 Book.origin 的 SQL 默认值 manifest/测试期望为 `'loc_book'`；生产实体已匹配上游；未执行。
- **0736：** 静态对照 pinned manifest 与上游 schema 113，四表列/类型/nullability/主键/索引/default/FK 全匹配；Room 实际 schema export 尚未执行。
- **0737：** 增加 Room 数据库九表注册、版本/schema export 标志及四类 raw JSON 扩展精确父子键/CASCADE 契约测试；未执行。
- **0738：** 新增四实体富字段 mapper 往返契约测试，覆盖 BookSource 规则、Book/ReadConfig、Chapter、SearchBook 非默认字段和嵌套值；未执行。
- **0739：** 修复新 Book/BookSource 快照替换旧快照时旧未知字段丢失；增加递归顶层/嵌套字段合并，覆盖 JSON 字符串规则与对象规则切换，并新增模型及 Room 回归测试；未执行。
- **0740：** 修复书源启用状态更新误用 REPLACE、级联删除 SearchBook 的问题；对已有书源改用与上游一致的 UPDATE，并新增搜索结果/raw 扩展保留测试；未执行。
- **0741：** 修复 BookChapter 与 SearchBook 新快照替换时旧未知字段丢失；目录替换前捕获旧章节 raw 扩展，搜索结果更新按 bookUrl 合并未知字段；新增 Android Room 回归测试，未执行。
- **0742：** 修复 previousBookUrl 换源/身份变更时旧章节 raw 扩展未迁移；替换前捕获目标与旧身份的章节扩展，按 URL+bookUrl 精确匹配、按 URL 回退；新增 Android Room 回归测试，未执行。
- **0743：** 修复新 bookUrl 因 `(name, author)` 唯一索引隐式替换旧 Book 时，旧章节未知字段未被捕获的问题；将实际旧 Book URL 加入 raw 扩展候选并定义稳定回退优先级；新增 Android Room 回归测试，未执行。
- **0744：** 修复父 Book 快照把 `readConfig` 显式置 null、但存储层保留旧本地 ReadConfig 时，嵌套 future 字段可能丢失的问题；在父对象替换嵌套模型时回退使用嵌套模型自己的 raw JSON，并新增模型层及 Room 回归测试，未执行。
- **0745：** 对齐固定上游 `INITIAL_GSON` 的无类型 Map 转换，补充递归对象/数组适配及 Long/Double 数值策略；新增嵌套 Map 数值语义测试源码，未执行。
- **0746：** 修复无修改模型往返仍重新格式化 JSON 的问题；当 typed baseline 与当前已知字段一致时直接返回原始 rawJson 文本，并新增精确文本往返测试，未执行。
- **0747：** 修复 ReadConfig Room 列 converter 在校验后重新序列化 JSON、提前丢失原始文本格式的问题；改为直接从原始列文本解码并新增精确往返测试，未执行。
- **0748：** 修复 Book/BookChapter/SearchBook 数组元素经 JsonElement.toString() 规范化的问题，新增原始对象切片扫描与测试，未执行。
- **0749：** 修复 BookSource 数组导入丢失元素原始 JSON 文本的问题，新增原始对象切片与边界测试，未执行。
- **0750：** 修复快照合并无字段补入时仍重写 incoming JSON；递归合并返回变更标记，no-op 保留原文，新增顶层/嵌套精确文本测试，未执行。
- **0751：** 主 BookSource codec 复用共享受限导入器，保留单对象/数组元素原始文本；导出只重建外层数组分隔符，withEnabled no-op 与 engine projection 保留原文，新增 codec 回归测试，未执行。
- **0752：** 修复无类型 Map 数字转换在 Long 边界的 Double 精度越界误判；改用 BigDecimal 精确判断整数与 Long 范围，新增上下界、越界和指数值测试，未执行。
- **0753：** 六类 BookSource Room 规则 converter 增加 transient rawJson；解码保留原文/legacy JSON-string 内文，编码走 lossless，编辑已知规则字段时保留 future 字段；反射过滤 transient rawJson，避免与同名 future wire 字段冲突；新增回归测试，未执行。
- **0754：** 修复同批次重复 bookUrl 的 SearchBook 快照只与数据库旧 raw JSON 合并、未与批次前项合并而丢失 future 字段的问题；按输入顺序合并、最后快照覆盖已知字段并保留前项未知字段，新增 Android Room 回归测试源码，未执行。
- **0755：** 修复 SearchBook typed row 存在但 raw JSON 扩展缺失时仍继续覆盖、可能静默丢失 future 字段的问题；新增身份查询与 fail-closed 保护，并新增 Android Room 回归测试源码，未执行。
- **0756：** 将 raw extension 缺失保护扩展到 Book/Chapter/SearchBook 读取、Book/TOC 更新和 BookSource catalog 读写；缺失扩展时显式失败而非返回不完整对象或静默隐藏 typed row，新增四组 Android Room 回归测试源码，未执行。
- **0757：** 校验四类 raw JSON 扩展内容解码后的身份字段与 Room 行主键一致；空/非法 JSON 或身份错配时 fail-closed，新增 Android Room 回归测试源码，未执行。
- **0758：** BookSource 启用/删除/catalog 读写前校验 typed/raw 全字段投影一致；raw 缺失、身份或已知列分歧时拒绝破坏性操作；旧 AtomicFile 迁移恢复仅剩 .bak 的最后提交版本，新增 Android Room 回归测试源码，未执行。
- **0759：** Book、BookChapter、SearchBook 读写扩展 typed/raw 全部已知列投影一致性校验；BookSource 写入事务内二次校验；新增三类模型已知字段错配及 AtomicFile 损坏输入重试 Android Room 测试源码，未执行。
- **0760：** BookSource setEnabled 的 typed/raw 读取、校验、状态变更和保存并入同一 Room transaction；catalog 双表集合/投影校验读取固定在同一只读事务快照；新增状态切换保留元数据/future 字段、AtomicFile 迁移幂等/重复 sourceId 处理 Android Room 测试源码，未执行。
- **0761：** 修复 INITIAL_GSON 无类型数字转换 Double 回退路径引用未定义局部变量；扩展 `9007199254740993` 整数/整值小数精度测试，未执行。
- **0762：** 修复 SearchBook 同批重复快照前项 rawJson 为空时跳过 Room 旧 raw extension 读取/完整性校验的问题；增加 future 字段保留与重复批次 fail-closed Android Room 测试，未执行。
- **0763：** 对照固定上游 BookType.text=8，补齐 Book、BookChapter、SearchBook、ReadConfig 省略字段默认值契约测试；明确 Kotlin 模型默认值与 SQL 列 default 的区别，未执行。
- **0764：** 新增 Book 安全删除入口；单一 Room transaction 内校验 Book 与全部 Chapter typed/raw 完整性后才允许 FK cascade，新增缺失/错配拒删及正常级联测试源码，未执行。
- **0765：** SearchBook 过期清理前在单一事务内预校验所有待删 typed/raw 快照，缺失/错配时整批 fail-closed；新增 Android Room 测试源码，未执行。
- **0766：** BookSource 删除前校验该来源全部 SearchBook typed/raw 完整性，避免不完整子记录随 FK cascade 静默丢失；新增 Android Room 测试源码，未执行。
- **0767：** 旧书源 pre-Room 备份延后到 JSON/模型验证后，损坏输入不再占用唯一备份槽；新增修复重试测试源码，未执行。
- **0768：** 新增 SQLite 故障注入覆盖迁移 Room 事务回滚、marker 未提交和恢复重试，并校验 SHA-256；未执行。
- **0769：** legacy 迁移已有书源改用 UPDATE 而非 REPLACE，避免 FK 级联删除 SearchBook，并合并两侧 future 字段；新增 Android Room 回归测试源码，未执行。
- **0770：** migration marker 写入前逐条读回校验 BookSource typed/raw 身份与已知字段投影；不一致时事务整体回滚；新增 SQLite trigger 故障注入测试源码，未执行。
- **0771：** Book 不同 bookUrl 命中相同 (name, author) 唯一索引时，REPLACE 前验证旧 TOC typed/raw 身份集合与已知字段投影；缺失/错配 fail-closed，新增 Android Room 测试源码，未执行。
- **0772：** BookSource importJson 对重复 sourceId 按输入顺序合并 future 字段、最后快照覆盖已知字段；新增重复导入 Android Room 测试源码，未执行。
- **0773：** 对照固定上游 INITIAL_GSON，新增 primitive→String、对象→JSON 文本、数值 Int 截断与非数值 Int→null 契约测试源码，未执行。
- **0774：** 新增 omitted/explicit null 差异测试，覆盖 BookSource.enabledCookieJar 缺省 true 与显式 null，以及 Book nullable 字段的原始 wire 文本保留，未执行。
- **0775：** 六类 BookSource rule adapter primitive→String/Int/null 契约测试源码，未执行。
- **0776：** ReadConfig.startDate ISO/旧对象/非法值与导出契约测试源码，未执行。
- **0777：** BookSource 全字段 constructor default matrix 测试源码，未执行。
- **0778：** 增加 pinned BookType bit flags/union mask 与 BookSourceType 常量及回归测试源码，未执行。
- **0779：** 新增 Book/Chapter/SearchBook/ReadConfig 默认值矩阵与 Book runtime ReadConfig fallback 测试，并补齐 pinned `loc_book` / `webDav::` 标识常量；未执行。
- **0780：** 新增四类上游模型/Room entity 持久字段集合反射守卫测试，防止模型字段新增时 mapper/Room 列漏映射；未执行。
- **0781：** 新增六类 BookSource rule 空对象默认值矩阵测试，覆盖 Review.enabled=false 与 Content.maxBatchSize=null；未执行。
- **0782：** 修复 Room typed/raw 比较误把 BookSource 规则/Book ReadConfig 的 transient rawJson 当成业务字段；新增 Android 回归，未执行。
- **0783：** mapper 字段守卫升级为四类模型/Room Entity 双向逐字段值映射断言，未执行。
- **0784：** 新增文件数据库重开后嵌套 ReadConfig/ParagraphAnchor/BookSource rule future 字段持久化测试，未执行。
- **0785–0786：** 六类 Room rule converter legacy JSON-string 原文/编辑保留矩阵与 malformed/wrong-root fail-closed 矩阵；未执行。
- **0787–0788：** ReadConfig Room converter 原始 JSON/嵌套 future 字段编辑保留与 null/wrong-root 输入矩阵；未执行。
- **0789：** Android Room 书源 legacy JSON-string 读取、覆盖更新和导出闭环回归；未执行。
- **0790：** 修正 Book/BookSource typed/raw 比较两侧的嵌套 transient rawJson 归一化；避免模型侧原始文本仍造成误判，未执行回归。
- **0791–0792：** SearchBook 批量写入与 BookSource 批量导入的 SQLite 中途失败故障注入，验证 typed/raw 双表事务回滚；未执行。
- **0793：** BookSource `setEnabled` typed UPDATE 后 raw 扩展写入故障注入，验证双表事务整体回滚；未执行。
- **0794–0795：** 修复六类 Room rule legacy JSON-string 解析错误；新增固定模型契约测试覆盖内层 JSON 解包、原文保留及错误输入 fail-closed；未执行。
- **0796–0797：** 新增 Book 保存和 Book+TOC 替换在 raw 扩展写入失败时的 SQLite 事务回滚测试；未执行。
- **0798：** Map untyped number conversion 恢复固定上游 ceil(Double)/Long 比较语义，增加近整数与指数下溢边界测试；未执行。
- **0799：** 六类 Rule adapter primitive 分派对齐上游：所有 primitive 都经 asString 重解析；增加数值/布尔 primitive 的 source-boundary 失败测试；未执行。
- **0800：** 新父模型无 rawJson 时，递归保留嵌套规则/ReadConfig 的原始快照与 future 字段；新增模型测试；未执行。
- **0801–0802：** 修复 OkHttp 重试循环的 Kotlin 返回类型编译错误；新增 503→200 的真实本地 HTTP 重试回归，未执行。Run #5790 已证实旧代码编译失败，修复后尚未重编译。

详细的当前实现状态和唯一下一步以 `docs/LEGADO-CORE-QUICK-START.md` 为准。测试授权、CI/APK 边界和六阶段顺序以 `AGENTS.md` 为准。

- **0805：** 新增固定上游 BookSource、Book、BookChapter、SearchBook、ReadConfig、ParagraphAnchor 核心投影的 Java 持久字段类型守卫，并核对 ReadConfig.manualReplaceRuleIds 的 List<Long> 泛型元素类型；固定上游源码静态对照完成，测试尚未执行。

- **0806：** 新增新建模型 wire JSON 边界测试：BookSource/Book/Rule/ReadConfig 的 transient rawJson 不得泄漏；ParagraphAnchor 仅输出固定三字段；已知业务字段仍需正常输出。测试源码未执行。


- **0807：** Room 持久化 Book、BookChapter、SearchBook 新增事务快照无损 JSON 导出入口；导出前校验 typed/raw 身份和已知字段投影一致性，异常时 fail-closed。新增 future 字段保留与 raw 扩展缺失拒绝导出的 Android Instrumentation 测试源码，尚未执行。

- **0808：** Book/BookChapter/SearchBook JSON 导入入口补齐；Book 数组批量导入使用单一 Room 事务，Book+TOC 快照沿用原子替换，SearchBook 导入复用批量未知字段合并；新增 future 字段往返、TOC 归属校验和批量失败回滚测试源码，未执行。

- **0809：** 新增 Book+TOC 同事务快照 JSON 导出接口；同一 Room transaction 内校验 Book 与所有 Chapter typed/raw，再输出原生 Book 对象和 Chapter 数组 wire JSON，防止分开导出时跨事务混合快照；补充 future 字段/缺失 Book 回归源码，未执行。
- **0810：** 新增 BookSource/Book/BookChapter/SearchBook 四类完整模型统一事务快照导出；逐表核对 typed/raw 身份集合与已知字段投影，保留 future 字段，任一 raw extension 缺失时 fail-closed；新增 Instrumentation 回归源码，覆盖四类 future 字段和四类缺失扩展拒绝，未执行。
- **0811：** 修复 BookSource raw DAO INNER JOIN 隐藏孤立扩展行；补齐 Book/Chapter/SearchBook 读、导出和目标身份写入的 raw-only orphan 检查；新增 JVM DAO 查询契约与 Android SQLite 故障注入回归源码，未执行。

- **0812：** 修复 BookSource 删除仅遍历 `SearchBook.bySource()` typed 子行、可能漏掉 raw-only orphan 的缺口；删除前全量检查 SearchBook typed/raw 身份集合及已知字段投影，并扩展 Android SQLite 故障注入回归验证拒删与原数据保留；测试尚未执行。

- **0813：** Book `deleteBook` 与 BookSource `remove` 在 typed 父行缺失时不再无条件返回 false；检查 raw-only 扩展/关联章节，损坏记录触发 fail-closed。扩展 Android 故障注入测试源码，未执行。

- **0814：** 书源覆盖导入执行 Room REPLACE 前，增加 SearchBook typed/raw 全量身份集合与已知字段投影校验，阻止损坏快照在父行级联时被静默丢弃；扩展 Android Instrumentation 回归源码，未执行。

- **0815：** BookSource 删除改为按当前来源精确校验 SearchBook typed/raw cascade 子集，同时识别当前来源 raw-only orphan；新增跨来源隔离与删除保留回归源码，未执行。

- **0816：** BookSource 缺失 typed/raw 父记录时，额外检查仍指向该来源的 SearchBook typed/raw 子记录；存在孤儿子记录时拒绝把删除视为幂等 no-op。新增回归源码，未执行。

- **0817：** BookSource 覆盖导入/REPLACE 的 SearchBook 完整性门禁按实际覆盖 sourceId 范围执行，避免无关来源 orphan 阻断；新增回归源码，未执行。

- **0818：** BookSource typed/raw 孤立身份双向 fail-closed，覆盖正常导入与 AtomicFile migration；新增 raw-only migration 故障注入测试，并强化真实 FK cascade 的来源隔离回归源码，未执行。

- **0819：** 新增 BookSource 父记录前，按新来源批次一次性检查是否存在孤儿 SearchBook typed/raw 子记录；普通导入与 legacy migration 均拒绝隐式重新挂接。新增两项 Android FK bypass 回归源码，未执行。

- **0820：** 换源替换前核对显式 previousBookUrl 的 Book typed/raw identity 双向一致；raw-only/typed-only 旧身份 fail-closed，新增 FK bypass 测试源码，未执行。
- **0821：** 新建 Book 父行前拒绝隐式接管 orphan Chapter typed/raw rows，覆盖 metadata-only save 和完整快照替换；新增 Android 故障注入源码，未执行。
- **0822：** SearchBook 过期清理前改为校验全量 typed/raw 身份集合与已知字段投影，避免 raw-only orphan 因缺少 typed `time` 字段而逃过 `olderThan()` 筛选；新增 FK bypass Android Instrumentation 回归源码，未执行。
- **0823：** AtomicFile legacy migration 重复 sourceId 改为按输入顺序递归合并 unknown fields，最后快照覆盖已知字段；扩展迁移回归断言，未执行。


- **0824：** 完整快照导出新增 Chapter→Book 与 SearchBook→BookSource 父项存在性校验；FK 关闭注入孤儿子记录的 Android Instrumentation 回归源码已补，未执行。

- **0825：** 将父子引用 fail-closed 扩展到单书目录/单来源搜索结果的读取与导出；回归断言合并进 0824 的 Instrumentation 方法，未执行。

- **0826：** `replaceBookAndChapters(previousBookUrl)` 在旧父 Book 缺失时新增孤儿 Chapter typed/raw 阻断，防止换源接管损坏 TOC；复用既有 Instrumentation 方法扩展断言，未执行。

- **0827：** 对照固定上游实体行为，修复 Book/BookChapter/SearchBook 的 equals/hashCode 身份键（`bookUrl` / `url` / `bookUrl`），并补齐 SearchBook `Comparable` 的 `originOrder` 降序语义；新增契约测试源码，未执行。


- **0833：** 对照 pinned 上游四个实体构造器与本地投影，BookSource/Book/BookChapter/SearchBook 的 33/34/17/18 个持久字段名集合一致；KSP schemaLocation 与 Room exportSchema 已配置，但没有 `app/schemas` 实际生成文件。仅静态核对，未运行测试/CI。

- **0834：** 重新审查第一阶段模型/Room 源码与现有测试覆盖，确认当前主要阻塞是尚未执行的模型/Room 测试和缺失的实际 KSP schema export 产物；校正 Quick Start 中过时的下一步。Badcat 旧 preferences owner 仍未迁移，原版 hhmss.db 继续只读。仅静态审查/文档修正，未执行测试或 CI。


- **0846（Run #30 失败分析与修复）：** 专用 Stage 1 Run #30 实际运行 Android Room Instrumentation 65 项，64 通过、1 失败、0 跳过；失败测试 nestedTransientRawJsonDoesNotBreakRoomValidationAndParentSnapshotsStayLossless，断言位于 LegadoCoreRoomPersistenceTest.kt:2068。根因是 incomingWire 缺失时无条件保留 Room 旧 ReadConfig，覆盖了非 null 的类型化编辑。提交 8b4d32b 修正：无 wire 快照时仅当输入 ReadConfig 为 null 才保留旧值；有 wire 快照时仍对缺省/null 字段保留本地状态。集成/JVM、Rhino 校验、KSP/schema export、Instrumentation 编译均成功；修复后的专用验证待检查。第一阶段仍 PARTIAL / NOT VERIFIED。


## 0922 — AnalyzeUrl type byte-response and base64 data URI (implemented; source-only)

- Starting main HEAD: `1e3c6610b7a92b742fb4f9df3b4db36c37279e3d`; pinned upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Scope: implement the bounded `AnalyzeUrl` `type != null` string-response path. Pinned upstream `getStrResponseAwait` bypasses the normal string/WebView/bodyJs path, obtains raw bytes through `getByteArrayAwait`, then returns lowercase hex; base64 `data:` URLs are decoded inline before any HTTP request. Preserve raw HTTP response bytes alongside the existing decoded text and expose the hex body only for the type path.
- Allowed source paths: `integration-contract/src/main/kotlin/app/badcat/engine/LegadoUrlResolver.kt`, `SourceRuntime.kt`, `SourceRequestFactory.kt`, `SourceHttpGateway.kt`, and `OkHttpSourceRequestClient.kt`. Allowed tests: `LegadoUrlResolverTest.kt`, `SourceHttpGatewayTest.kt`, and `OkHttpSourceRequestClientTest.kt`. Documentation: this index, `docs/LEGADO-CORE-QUICK-START.md`, `03-LEGADO-CI-SUMMARY.md`, and `docs/project-completion-checklist.md`.
- Compatibility boundaries: blank `type` is null; any nonblank value selects byte-to-hex behavior. The type path ignores `bodyJs`, WebView and `webJs` as the upstream branch does, while URL-option `js` still runs before byte retrieval. Binary transport must retain original bytes without changing the existing charset-decoded body path. Base64 data URI handling must not invoke HTTP transport; the former local 8 MiB cap was removed in 0997 to match pinned upstream full-read behavior.
- Explicit exclusions: DNS overrides (`dnsIp`/`resolveIp`), raw OkHttp `Response`/InputStream public APIs, multipart `upload`, production Rhino/WebView/BaseSource integration, workflow edits, CI start/re-run/cancel, APK builds, server builds, and original APK/data access. Tests remain source-only unless separately authorized and actually run.
- Implemented within the registered paths: `LegadoUrlResolver` retains nonblank `type` and permits base64 data URIs only on that path; `SourceRequestFactory` carries type, preserves charset for request encoding, and short-circuits data URIs before HTTP preparation; `SourceHttpGateway` runs URL js but skips bodyJs for type responses; `OkHttpSourceRequestClient` retains raw response bytes, emits lowercase hex for type responses, and decodes base64 data URIs inline under `maxResponseBytes` (8 MiB default). `SourceHttpRequest.type` and `SourceHttpResponse.bodyBytes` were appended to preserve positional constructor compatibility. Added 7 test methods across the 3 allowed test files; not executed.

## 0924 — AnalyzeUrl dnsIp/resolveIp scoped DNS (implemented; source-only)

- Starting main HEAD: `fee0815db84e751427da126afadbaad51813417e`; pinned upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Upstream contract: `UrlOption.dnsIp` accepts the `resolveIp` JSON alias; the value is split on commas, trimmed, empty entries removed, and each remaining token must be an IPv4 or IPv6 literal. The override applies only to the original request URL host; other hosts use the base DNS resolver.
- Implemented: resolver preserves the trimmed option; the resolved URL, request factory and request model carry it to OkHttp. Each request with an override receives a scoped `Dns` instance; only the matching hostname returns the configured address list. Numeric literal parsing does not resolve hostnames.
- Regression source: 4 DNS helper tests, 1 resolver test, a factory propagation assertion, and 1 OkHttp client integration test. Current test-source counts: DNS helper 4, resolver 37, factory 22, transport 20.
- Static source review only. Gradle/tests/CI not run. No workflow changes, CI actions, APK/server builds, production Rhino/WebView/BaseSource integration, or original APK/data access.
- Next: 0925 continues the remaining Phase 2 AnalyzeRule/AnalyzeUrl upstream gaps; do not cross into production Rhino/WebView/BaseSource.

## 0923 — AnalyzeUrl type request-method parity (implemented; source-only)

- Starting main HEAD: `4b271ca2ea235539461bac9dd89769a1dbfc7f2a`; pinned upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Audit: upstream `getStrResponseAwait(type != null)` calls `getByteArrayAwait()`, whose HTTP branch calls `getResponseAwait()`. `getResponseAwait()` sends POST only when method is POST; HEAD and other non-POST enum values use GET. The local factory previously passed HEAD through to the binary transport.
- Implemented: `SourceRequestFactory` maps only `type != null && method == HEAD` to GET. Ordinary text HEAD remains HEAD. Added one regression test; `SourceRequestFactoryTest` now contains 22 test methods.
- Static source review only. Gradle/tests/CI not run. No workflow changes, CI actions, APK/server builds, production Rhino/WebView/BaseSource integration, or original APK/data access.

 
## 1087 — AnalyzeUrl URL preprocessing and context parity

- Fixed upstream order: URL @js / <js> → {{...}} innerRule (only when both delimiters are present; first closing delimiter) → page-token replacement → URL-option JS. The embedded template result is not rescanned, and incomplete markers remain literal.
- `baseUrl` is updated while resolving `urlNoOption` before URL-option JS. URL-option JS replaces only `url`; it does not update `baseUrl`. The constructor-time login-header check runs before `initUrl()` and uses original `mUrl` plus the normalized source base for relative/protocol-relative URLs.
- Empty URL rules resolve against baseUrl. Page values are not globally rejected when no page token is present; page-token indexing retains upstream behavior.
- 1089 corrects the initial base/login-header timing interpretation; regression fixtures cover the final behavior. No test/CI run performed.

