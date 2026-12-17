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

## 1426 — Restore pinned Book.migrateTo() and chapter-position matching

- Migrated the pinned BookHelp.getDurChapter() algorithm into a focused BookChapterMigration owner: chapter-number extraction, normalized-title Jaccard matching, nearest-index tie-breaking, bounded number fallback and pinned empty/early-index behavior.
- Restored Book.migrateTo(): chapter progress is mapped to the new TOC, the target Book's title-replacement rules render the new current title using the old Book replacement context, and read time/group/order/custom cover/persisted cover/intro/tag/update/readConfig state is transferred.
- Added the exact upstream Apache Commons Text 1.13.1 dependency used by upstream JaccardSimilarity.
- Added JVM regression source for early/empty TOC behavior, normalized title matching and chapter-number fallback, plus Android instrumentation source for Book.migrateTo() state transfer. Tests remain unexecuted.
- Remaining: atomic old-Book/new-Book/TOC replacement and full BookChapter TOC DAO; ReadRecord state is closed at the DAO contract level, while active ReadBook detachment and full ReadBook owner remain open. No build/CI/APK/server action.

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

## 1404 — Migrate the pinned PageAnim leaf dependency

- Added `io.legado.app.constant.PageAnim` to `:legado-model-runtime` with the exact pinned upstream integer constants (`coverPageAnim`, `slidePageAnim`, `simulationPageAnim`, `scrollPageAnim`, `noAnim`) and source-retained `@IntDef` annotation.
- This closes one genuine leaf dependency used by the real pinned `Book` model; it does not close Book/BookChapter or their service graph.
- Reused the existing AndroidX annotation dependency already exported by `:legado-model-runtime`; no new dependency, Room entity, DTO, fallback behavior or duplicate owner was introduced.
- Source presence was verified from the main branch after the write. Compilation/tests remain unexecuted; no CI/APK/server action. Continue with the remaining Book model dependencies and exact production state/store bridge.
 
## 1403 — Close the Book model leaf-dependency inventory

- Confirmed reusable migrated dependencies already present: `AppPattern` and `BookType` live in `:legado-model-runtime`; `NetworkUtils.getAbsoluteURL` and `ChineseUtils.s2t/t2s` exist in app runtime; `ReplaceRule` and the real file-backed replacement-rule DAO are present. These must be reused, not duplicated.
- Confirmed important Book model dependencies are not yet production-ready: pinned `Book` uses `PageAnim`, the static `ReadBook` owner, numerous `AppConfig` settings not exposed by the current minimal host, and book extensions/services (`isEpub`, `isImage`, `getFolderNameNoCache`, `simulatedTotalChapterNum`, etc.). Its nested `ReadConfig` and Parcelable/Room converter semantics must be retained exactly.
- Pinned `BookChapter` requires `AnalyzeUrl.paramPattern` plus the real chapter DAO and replacement/runtime helpers; it cannot be compiled safely before those dependencies are migrated. Its `update()`, `putImgUrl()`, `putLyric()`, and `putDanmaku()` persist through `appDb.bookChapterDao`, so a no-op adapter is not acceptable.
- Current `AppConfig` only exposes threadCount/userAgent/navigation/theme/logging and application-context installation; it does not yet expose the Book/reader settings referenced by pinned Book/BookHelp/ContentProcessor. `PageAnim` and `ReadBook` are not present as production runtime owners.
- Next dependency closure must preserve upstream behavior rather than add defaults that silently change reading behavior: migrate the missing pinned reader/app-config leaves and ReadBook state owner, then Book service helpers and DAO bridge; retain the sole Room owner and raw JSON extension tables.
- No source code or runtime dependency was changed in this inventory pass; no tests/build/CI/APK/server action. Record is intentionally still OPEN and does not advance the six-item execution order.
 
## 1402 — Re-audit the real Book/BookChapter runtime closure against the pinned upstream

- Re-read the current main checklist (1401) and compared the live repository against pinned upstream `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`; this record is an audit checkpoint, not a completion claim.
- Confirmed the real upstream `Book.kt` (548 lines), `BookChapter.kt` (210 lines), `BookDao.kt` (460 lines), and `BookChapterDao.kt` (56 lines) are still absent from the app runtime. The similarly named `LegadoBook`/`LegadoBookChapter` types in `:integration-contract` remain serialization/projection DTOs and must not be used as production substitutes.
- Confirmed `appDb` currently exposes only `replaceRuleDao`; production `BookChapter` needs `bookChapterDao.update`, while `ContentProcessor` needs `bookDao.getBookByOrigin`. The real DAO contract must be backed by the existing `LegadoCoreModelStore` and its lossless raw-JSON rows.
- Confirmed `LegadoCoreDatabase` remains the sole Room owner for `books`/`chapters` through `LegadoBookEntity`/`LegadoBookChapterEntity`; upstream model annotations/foreign keys must not register a second owner or replace these projection entities.
- Dependency closure still required before safely landing the model/service files: pinned `Book` depends on `BookHelp`, `ContentProcessor`, book extensions, `AppConfig`, `ReadBookConfig`, `ReadBook`, `NetworkUtils`, `GSON` and `BookType/AppPattern/PageAnim`; pinned `BookChapter` additionally depends on `AnalyzeUrl.paramPattern`, `RuleBigDataHelp`, `ChineseUtils`, regex replacement helpers, toast host and the typed chapter DAO. `BookHelp` and `ContentProcessor` themselves also require the real DAO/model chain, so placeholder implementations or a premature partial copy would leave a broken production graph.
- Next execution order remains unchanged: close the real Book/BookChapter models and their exact leaf dependencies; implement lossless adapters to the existing store; then expose typed DAO methods from the single `appDb` facade; only then migrate the dependent book services. Do not start AnalyzeUrl/BaseSource/BookSource/JsExtensions ahead of this sequence.
- No source code was changed and no tests were run in this audit pass. Updated checklist only; commit message uses `[skip ci]` to avoid starting CI before third-stage closure. No server, APK or CI action.
 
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

- Ported pinned Coroutine, CoroutineContainer, CompositeCoroutine and ActivelyCancelException using the existing kotlinx-coroutines-android dependency.
- Added JVM regression source for success/error callbacks and composite cancellation/removal. Not executed.
- AppConfig, DefaultData/readConfig assets and the remaining Book/BookChapter services remain open. No Gradle/CI/APK/server action.

## 1392 — Add preference, color and file-context utility dependencies

- Ported pinned PreferencesExtensions and ColorUtils; extended existing ContextExtensions/FileExtensions owners with preference accessors, color helpers, externalFiles and filesystem helper functions without replacing existing app host behavior.
- Added Android instrumentation regression source for legacy boolean migration, nested path operations and color semantics. Not executed.
- Full UI-heavy ContextExtensions and FileDoc/SAF support remain open. No Gradle/CI/APK/server action.

## 1391 — Add pinned BitmapUtils and the RenderScript replacement toolkit

- Ported pinned BitmapUtils and the exact RenderScript replacement toolkit dependency; added JitPack as a dependency repository.
- Added Android instrumentation regression source for PNG detection/image-size cache and resize/blur behavior. Not executed.
- ReadBookConfig DefaultData/assets and remaining app services remain open. No Gradle/CI/APK/server action.

## 1390 — Add pinned ZIP utilities and shared archive path validation

- Ported pinned ZipUtils, ArchivePathUtils and DebugLog into app runtime; only DebugLog's generated BuildConfig import is adapted to app.badcat.client.
- Added the pinned archive-path regression suite for traversal, absolute paths, same-prefix siblings, symlink escapes and ZIP extraction. Not executed.
- This closes the ZIP utility dependency only; BitmapUtils and ReadBookConfig/default-data/assets remain open. No Gradle/CI/APK/server action.

## 1389 — Add pinned reader-configuration leaf dependencies

- Ported pinned PreferKey, PunctuationCompressMode and ResourceThemeGeneration into app runtime as prerequisites for ReadBookConfig and Book service migration.
- Added JVM and Android instrumentation regression sources for punctuation mode semantics and theme-generation lifecycle; not executed.
- ReadBookConfig/default-data/assets and Book/BookChapter services remain open. No Gradle/CI/APK/server action.

## 1388 — Add the pinned Bookmark Parcelable model and reconcile Book/Chapter persistence coverage

- Ported the pinned Bookmark Parcelable model into app runtime without registering it as a new Room entity owner.
- Added Android instrumentation regression source for full-field Parcelable round-trip; not executed.
- Confirmed Book/BookChapter projection mapping and lossless raw JSON persistence already exist in LegadoRoomEntityMapper/LegadoCoreModelStore. Do not duplicate those projections or add another Room owner.
- Remaining work is real app-runtime Book/BookChapter models/services and their production bridge to the existing store. No Gradle/CI/APK/server action.

## 1387 — Fix FileUtils instrumentation assertion syntax

- Closed the missing assertion-call delimiter in the FileUtils Android instrumentation source after static read-back. No production source changed.
- Test source remains unexecuted. No Gradle/CI/APK/server action.

## 1386 — Tighten FileUtils regression assertion types

- Corrected the new Android instrumentation source to unwrap the nullable readBytes() result and use a Kotlin-safe filename projection; production upstream utility sources are unchanged.
- Test source remains unexecuted. No Gradle/CI/APK/server action.

## 1385 — Add pinned FileUtils and ConvertUtils runtime dependencies

- Ported pinned upstream FileUtils and ConvertUtils into app runtime, resolving the real utility dependency imported by RuleBigDataHelp and needed by the upcoming Book/BookChapter service closure.
- Added Android instrumentation regression source for nested file create/write/read/delete, sorted listing, size formatting and primitive conversions. Test source not executed.
- This does not replace SourceScriptLocalFileStore or complete Book/BookChapter services, AnalyzeUrl, or the Room projection mapper. No Gradle/CI/APK/server action.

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

- Follow-up review of 1364 found the shared-global handle had been corrected to `BookSource.id`, but the cleanup identity hash still used `baseUrl`; the authored regression was also placed outside the JUnit test class.
- Changed the cleanup hash to `source.id` so creation and invalidation use the same pinned `getKey()` identity. Moved the two-source/same-baseUrl isolation regression into `RhinoSourceScriptRuntimeTest` so it is discoverable by the test runner.
- Test not executed; no CI, APK build or server access.

## 1364 — Key shared JS globals by pinned BookSource identity

- Pinned `BaseSource.getSharedGlobalStateKey()` hashes `getKey()` (`BookSource.bookSourceUrl`). The runtime instead keyed shared global state and cleanup by `baseUrl`, so two distinct sources sharing a request base could leak globals into one another and cleanup the wrong namespace.
- Changed both the shared-global handle key and source cleanup hash to use the integration contract's `BookSource.id` (the `bookSourceUrl` identity). Corrected the adjacent source-key comment to distinguish identity from request base URL.
- Added a runtime regression using two different source URLs with the same baseUrl; their shared-js global state must remain isolated. Test not executed; no CI, APK build or server access.

## 1363 — Use pinned BookSource identity for BaseSource.getKey()

- Pinned `BookSource.getKey()` returns `bookSourceUrl`. The runtime bridge incorrectly derived the key from DTO `baseUrl`, which is a request base URL and can differ from source identity.
- Changed the source-session bridge to use the active source model's `id` (the integration contract's `bookSourceUrl` field) and corrected both Rhino bridge constructors to pass the same identity as their fallback source key. This aligns `putConcurrent()` and source-variable namespaces with the pinned source identity.
- Added a JVM regression where `id` and `baseUrl` differ. Test not executed; no CI, APK build or server access.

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

## 1316 — Add the pinned CacheManager app-runtime service facade

- Added `io.legado.app.help.CacheManager` and a narrow backend contract for upstream public cache operations: memory operations, typed reads, persistent reads/writes, byte arrays, file cache and deletion.
- The existing `RhinoSourceCacheExtensions` now implements this contract and is installed as the active facade backend when the runtime prepares the cache binding. It remains backed by existing app-global key/value and ACache stores; no duplicate cache database/storage owner is introduced.
- Added JVM regression source for typed/memory/file facade delegation and TTL argument propagation. This source is not yet executed.
- This does not port upstream CacheManager's appDb/ACache implementation, QueryTTF side cache, or all app lifecycle/clear-source semantics; those remain separate dependencies.
- Static source wiring only; no Gradle compilation/tests, CI, APK, server, or original APK/data access.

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

复核当前 main 的全部生产 Runtime 构造入口：`BadcatReadingEngineFactory`、`SourceCatalogActivity` 与 `SourceLoginUiV2Activity` 均已注入 `SharedPreferencesRhinoSourceHostCapabilities`；reading gateway 复用已注入的 `activeScriptRuntime`。当前 host 已实现 threadCount、refreshExplore（当前无对应 Explore cache 的成功 no-op）、toast/longToast、source log buffer/Android Log、openUrl 确认页与受限主题模式映射；WebView、verification browser/await、captcha、video、reader refresh、read-book config/theme config 等仍 fail-closed。此次只纠正生产入口注入清单，不把 host 注入等同于能力完整。静态调用图审查；未改生产代码，未运行 Gradle/测试/CI/APK。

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

固定上游 `JsExtensions.kt` 与本地 `RhinoSafeSourceJavaExtensions.kt` 的函数名盘点未发现缺失的上游函数名，但重载数量不同（ajax/ajaxAll/ajaxTestAll/connect/get/timeFormat/timeFormatUTC）；必须继续逐项核对 JVM 参数/返回类型、nullability、默认参数 overload、Rhino 可见性和异常/取消语义。上游 `BaseSource`/`BookSource` 对象身份尚未实现：本地 `getSource()` 返回 bridge 自身，`source/sourceApi` 不是上游真实模型；`getBatchContext(): Any?` 也不是 `BatchContentContext?`。生产 WebView/browser/video/reader/verification-code 宿主能力仍未接入并 fail-closed。函数名存在不等于 ABI/行为闭合。仅静态盘点，未改生产代码或运行 Gradle/测试/CI/APK。
## 1292 — Reconcile the current Phase 3 navigation with completed image work

快速入口末尾的旧“唯一下一步”仍按 1247 状态把 Glide loader/cache/动图/lifecycle 列为缺失，与 1253、1259、1260 及 1291 的当前记录冲突。已将其纠正为已登记实现，不再重复排查。第三阶段真实阻塞仍为固定上游真实 BaseSource/BookSource/Book/BookChapter 类型和服务依赖闭包、source identity/纯 JS JsSourceEngine 生命周期、剩余生产宿主能力与 ABI/行为差异。此次只同步文档导航，不代表代码差异补齐；未运行 Gradle/测试/CI/APK。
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

固定上游 BaseSource.put(key, value) 写入 `v_${getKey()}_${key}`，返回原值，且没有本地 256 字符 key / 16 KiB value 限制。本地 Rhino bridge 的 `java.put` 此前委托到另一个 raw `putString` store，而 `java.get` 读取 BaseSource 前缀 namespace，导致 put/get 不对称并额外限制长度。现改为 `put` 委托当前 BaseSource-compatible source context，与既有 get 路径共用相同 key namespace，匹配上游语义。新增 Rhino 回归：257 字符 key、16,385 字符 value 写入后由 get 读回。测试源码已添加；未运行 Gradle/App tests、CI 或 APK。

## 1279 — Remove non-upstream 2 MiB ceilings from Java-compatible byte helpers

固定上游 Java/crypto helper 对 UTF-8 byte conversion、byte-range copy 和 AES Cipher 输入/输出没有本地 2 MiB 上限。此前本地 JavaImporter compatibility shim 在 utf8Encode/utf8Decode/copyByteRange/aesCrypt 处额外拒绝更大 payload，导致合法大书源数据失败。现仅移除这些非上游 size checks；AES key/IV/mode 校验及 caller/runtime cancellation 保持不变。新增真实 Rhino 2 MiB + 1 byte 回归，覆盖 encode、decode、range copy 和 AES encrypt。测试源码已添加，未运行 Gradle/App tests；不启动 CI/APK。

## 1278 — Declare Unit return types for fail-closed host callbacks

静态 Kotlin ABI 审查发现 RhinoSourceHostCapabilities 中 11 个以表达式体直接 throw 的无返回类型声明会推断为 Nothing；公开 Nothing 返回类型需要显式声明，且 production host 的 Unit override 不满足 Nothing override。现为 refreshExplore/refreshBookInfo/refreshBookToc/refreshContent、两个 openVideoPlayer overload、startBrowser、toast/longToast、openUrl、showBrowser 明确声明 Unit，保持未接线时仍抛 UnsupportedOperationException 的 fail-closed 行为，并使 1276 的 production refreshExplore Unit no-op 与接口签名一致。未运行 Gradle/CI；本地最小 Kotlin 语义检查确认原签名会拒绝 Unit override。

## 1277 — Map getThemeMode to the supported Badcat appearance modes

固定上游 JsExtensions.getThemeMode() 返回 AppConfig.themeMode 的字符串枚举（0 系统、1 亮色、2 暗色、3 墨水屏）。当前 Badcat 外观设置只提供显式 light/dark 两种模式，生产 host 此前未实现而抛 UnsupportedOperationException。现从既有 badcat_appearance/appearance_mode 读取配置，light 映射为 "1"、dark 映射为 "2"；不伪造系统/墨水屏模式，也不改动用户现有偏好。新增 Android instrumentation 回归源码，未编译/运行。

## 1276 — Match refreshExplore when no Explore-kind cache is present

固定上游 BaseSource.refreshExplore() 在后台线程清理 BookSource 的 Explore-kind cache。当前 Badcat SourceExploreService 不实现 Explore-kind 缓存，因此不存在可失效的数据；但 production SharedPreferencesRhinoSourceHostCapabilities 此前继承默认 UnsupportedOperationException，导致来源脚本调用 source.refreshExplore() 失败。现 production host 明确实现成功 no-op；SourceLoginSession 原有主线程拒绝仍负责保持上游线程约束，接口默认实现继续 fail-closed。新增 Android instrumentation 回归源码，未编译/运行；不启动第一层验证或第二层验收。

## 1275 — Reserve legado/yuedu import schemes case-insensitively

修正 1274 的保留 scheme 判断：LEGADO/YueDu 大小写变体此前可绕过 legado/yuedu 导入协议保留规则，被误交给 ACTION_VIEW。现先将 scheme 小写化再判断；新增 uppercase/mixed-case 未支持导入 URI 回归。未编译/运行；不启动 CI/APK。

## 1274 — Match pinned openUrl URI acceptance after explicit confirmation

固定上游 JsExtensions.openUrl() 仅限制 URL 字符串长度小于 64 KiB，随后交给 OpenUrlConfirmDialog；用户确认后直接构造 ACTION_VIEW Intent，不额外限制 HTTP(S)、userinfo 或 URI scheme。Badcat 先前只允许无凭据 HTTP(S)，会拒绝 mailto/file/其他应用深链。现将 scheme allowlist 改为上游长度门槛，保留 legado/yuedu 的已知导入 URI 专用分派，未实现的其他导入类别仍 fail-closed；通用 URI 均先显示确认页再交给 ACTION_VIEW，Intent/handler 异常按上游捕获。新增多 scheme、userinfo、relative URI、未支持导入 scheme 和 64 KiB 边界回归源码。未编译/运行；不启动 CI/APK。

## 1273 — Avoid evaluating Login UI v2 mainJs twice

固定上游 BaseSource.evalLoginUiV2() 将 getLoginJs()（纯 JS BookSource 时为 mainJs）与 loginUi(...) 拼成一个脚本，在同一新 scope 内只执行一次。Badcat Login UI v2 service 同样传入了 mainJs + loginUi 调用，但 RhinoSourceScriptRuntime.evaluate() 又先独立执行 mainJs，导致顶层 const/let 重复声明，纯 JS 来源登录表单渲染失败。现识别调用脚本已以内嵌 mainJs 开头的情况，跳过额外预执行，仍在同一新 scope 中执行完整组合脚本；其他 source-rule Runtime 调用仍按既有 mainJs 初始化路径处理。新增真实 Rhino + Login UI v2 回归，使用顶层 const 捕获重复执行。未编译/运行；不启动 CI/APK。

## 1272 — Preserve AnalyzeUrl initialization errors in connect status mapping

固定上游 connect() 在 AnalyzeUrl 构造完成后才捕获请求执行异常；URL 脚本/模板/解析/参数初始化失败应传播，不得转换成 200/OK StrResponse。现增加初始化异常标记和类型判定，保留参数编码异常原类型；Rhino connect 仅对请求/响应阶段失败合成 StrResponse。新增 Gateway 与 Rhino runtime 回归源码，未编译/运行。

## 1271 — Apply Jsoup helper timeout to connect and read phases

java.get/head/post 的固定上游 Jsoup .timeout(timeout ?: 30000) 同时约束 connect/read；此前本地只设置 readTimeout，connect 仍为 15 秒。新增 SourceHttpRequest.connectTimeoutMillis 并只在 Jsoup 请求路径应用；更新 request factory 与 OkHttp client 配置回归源码。未编译/运行。

## 1270 — Restore online replacement-rule import URI flow

新增 legado/yuedu replaceRule 当前/旧式 URI 解析，并注册 VIEW/BROWSABLE 外部深链；用户确认后由 ReplaceRuleActivity 下载 JSON，限制 15s connect/read timeout 和 5MiB，使用 LegadoReplaceRuleCodec 校验并按 ID 合并入 AtomicFile 规则库。新增 URI policy 单测源码，未编译/运行。RSS/highlight/theme/httpTTS/txtToc/dict/autoTask/readConfig/bookshelf 等在线导入类型仍未实现。

## 1269 — Populate StrResponse callTime

OkHttpSourceRequestClient 现在围绕 awaitResponseWithRetry 计时，并把含网络等待/响应体读取/retry 的耗时毫秒写入 SourceHttpResponse.callTime；data URI 无网络路径保持 0。新增延迟 HTTP server 回归源码，未编译/运行。StrResponse error/status semantics 仍需逐项对照。

## 1268 — Resolve static AnalyzeUrl URL options for batch helpers

ajaxAll/ajaxTestAll normal/bypass transport 现通过 LegadoUrlResolver + SourceRequestFactory(resolved) 处理静态 URL-option method/headers/body/timeout/redirect/retry/charset/type/origin/serverID/dnsIp，保留 source/login headers；ajaxTestAll 显式 timeout 优先。js/bodyJs/webJs/webView 仍 fail-closed，等待 nested AnalyzeUrl gate。新增静态 options/timeout/JS fail-closed 回归源码，未编译/运行。

## 1267 — Preserve literal plus signs in Legado online-import query values

修正在线导入 URI 的 query decode：对齐 Android Uri.getQueryParameter 的百分号解码，不将字面加号转为空格；增加嵌套 src URL 中 token=a+b 回归源码。未编译/运行。

## 1266 — Restore pinned Legado book-source online-import links

为 source host 的 openUrl 补齐固定上游 `legado://import/bookSource?src=...`、`yuedu://import/bookSource?src=...` 和旧式 `/importonline` booksource URI。校验内嵌 src 为无 userInfo 的 HTTP(S) URL，先由用户确认，再复用 SourceCatalogActivity 现有网络导入流程。其他导入类型仍 fail-closed。新增纯 JVM URI 回归源码；未编译/运行。

## 1265 — Preserve source/login header layers in batch requests

ajaxAll normal 与 skipRateLimit request factory 改用 headerMapOverride=false，避免空 headers 抹掉 BaseSource header 和 saved login header；ajaxTestAll 已使用该策略，显式 connect headerMapF 仍保留 override。新增 SourceRequestFactory 契约回归源码，未编译/运行。

## 1264 — Move batch source admission after request construction

将 normal ajaxAll/ajaxTestAll source limiter 从 Rhino bridge 外层移入 production factory；先 WebUrlResolver/SourceRequestFactory.create 成功，再 acquire source-keyed limiter，最后 transport。skipRateLimit callback 保留同一 request construction/transport 但不 acquire。更新回归源码分别验证 normal admission 与 bypass 不增加计数，未编译/运行。

## 1263 — Restore ajaxAll/ajaxTestAll skipRateLimit overloads

增加独立 bypass callback：仍走 source transport 与 RhinoSyncHttpBridge，但跳过 source limiter；ajaxTestAll 保留 timeout。新增 21 URL 两种 bypass overload 回归，断言 admission 不增加且 timeout 保留，未编译/运行。完整 AnalyzeUrl URL-option/header/Cookie 语义仍未闭合。

## 1262 — Implement confirmed external HTTP(S) openUrl host behavior

production host 的 openUrl(url,mimeType) 现启动确认 Activity，用户确认后按 MIME 调用 ACTION_VIEW；仅允许 http/https，其他 scheme 拒绝。新增 scheme allowlist 单测源码，未编译/运行。上游浏览器 Activity、内部 WebView 与非 HTTP(S) scheme 仍未实现。

## 1261 — Restore bounded source debug-log retention

新增线程安全的 LegadoSourceLogBuffer，保留最新 100 条、支持 snapshot/clear；source host log 与净化替换 log(msg) 均写入 buffer 并继续 Android Log。新增 105 条容量/顺序单测源码，未编译/运行。EventBus/debug preference/UI 日志面板仍未实现。

## 1260 — Restore loadOnlyWifi source-cover request option

Glide source-cover loader 增加 loadOnlyWifi Option；SharedPreferencesSourceHttpSettings 持久化偏好，ReaderSettingsActivity 提供开关，BookCoverLoader 读取并应用。Wi-Fi 网络检测在请求前执行，非 Wi-Fi 不触发 ReadingEngine；Manifest 增加 ACCESS_NETWORK_STATE。新增 instrumentation 回归源码，未编译/运行。

## 1259 — Isolate source-aware cover disk-cache identity

Glide ModelLoader disk-cache ObjectKey 使用 sourceId + URL 复合键，防止同 URL 不同来源 headers/Cookie 产生缓存串用；failed-URL 集合仍按 URL 保持 pinned 上游语义。新增同 URL 双来源 instrumentation 回归，未编译/运行。

## 1258 — Apply source-rate admission to ajaxAll/ajaxTestAll

runtime 新增 suspend source limiter callback，在同步 Rhino bridge 的 child IO coroutine 内、transport 前执行；reading engine factory 注入与 SourceHttpGateway 共享的 requestRateLimiter。21 URL ajaxAll + 21 URL ajaxTestAll 回归断言 42 次 admission，未编译/运行。完整 AnalyzeUrl URL-option js/bodyJs/header/cookie 语义与 skipRateLimit host path 仍未闭合。

## 1257 — Match Glide failed-URL caching boundaries

只缓存明确 HTTP 状态失败、解析/解密失败和空封面；普通网络异常及本地 I/O 异常不污染 failed-URL 集合。SourceReadingEngine 用 SourceCoverHttpStatusException 保留 HTTP 状态失败类型。新增 404 分类与临时网络重试回归源码，未编译/运行。

## 1255 — Implement Android toast host methods

生产 host capabilities 现将 toast/longToast 通过 main Handler 投递到 Android Toast，并将 source log 写入 Android Log；reading/catalog/login 三个 runtime roots 已注入。openUrl/WebView/browser/captcha/video/reader APIs 仍未实现；log 尚未复刻 AppLog 列表/EventBus。未编译/运行。

## 1254 — Restore deprecated hex downloadFile URL-option type semantics

移除 downloadFile(content,url) 对未实现 host capability 的依赖；从当前 source/baseUrl 通过固定版 LegadoUrlResolver 读取 URL-option type，按 MD5-16 文件名和 type 扩展名将 Hutool 兼容 hex 解码结果写入 SourceScriptLocalFileStore；type 缺失返回空字符串。新增 URL-option type/hex payload/missing type 回归源码，未编译/运行。动态 URL-option JS 改写 type 的语义仍需核对。

## 1253 — Restore Glide lifecycle/cache/animation for source covers

引入 pinned Glide 5.0.7/KSP 与 SourceCoverModel File loader；复用 ReadingEngine.fetchCoverImage 的来源感知 AnalyzeUrl/coverDecodeJs 流，将临时文件交给 Glide 标准解码/缓存，使用 Glide.with(ImageView) 管理生命周期、重用、取消及动图；设置 1GB disk cache。新增 fake ReadingEngine PNG instrumentation 回归和 clear request 取消 transport 回归，未编译/运行。尚缺 loadOnlyWifi、manga client/解码；封面路径已按 coverDecodeJs 是否为空实现 ImageUtils.skipDecode 等价分支。

## 1252 — Use configured host threadCount for batch Java helpers

新增 host-level threadCount 持久设置，默认 32；reading engine、source catalog、login UI 的 Rhino runtime 注入该配置，gateway factory 可显式传入 host capability。批量执行器移除本地 coerceAtLeast(1)，不静默改写配置值。新增 Android instrumentation 覆盖默认/自定义值，未编译/运行。此为 Badcat host 配置映射，不等于移植 Legado AppConfig/设置 UI；PoC-3 gates 不变。

## 1251 — Match replacement rule debug-log payload

净化替换 helper 的 log(msg) 现输出 pinned 格式“替换净化规则 {name} 输出: {msg}”并返回原始 msg；Android Log 仍是本地 sink，尚无 pinned AppLog 调试面板。新增返回值回归源码，未编译/运行。

## 1250 — Freeze the replacement-script Java helper ABI

将实际暴露给净化替换脚本的 `LegadoRegexJsExtensions` 加入 `LegadoJavaHelperAbiInventoryTest` 与冻结 manifest，登记 36 个 public JVM 方法签名（包含完整 JsEncodeUtils overload 与 RegexJsExtensions 自有方法）。此前 ABI manifest 只覆盖 source-rule bridge，未保护替换脚本独立 helper。静态对照 pinned 上游未发现缺失 descriptor；ABI 测试未编译/运行。

## 1249 — Match upstream batch fail-fast cancellation

将批量请求从 invokeAll 等待全部结果改为 CompletionService 按完成顺序收集、按输入索引恢复顺序；任一请求异常/取消即取消同批次其它 Future，外部线程中断同样取消所有请求并恢复 interrupt。新增 ajaxAll 单请求失败后 sibling 请求 finally 退出的回归源码；未编译/运行。

## 1248 — Restore upstream ajaxAll/ajaxTestAll batch size and concurrency

删除本地 ajaxAll/ajaxTestAll 最多 20 URL 与 4 worker 限制；两者统一通过 threadCount() 并发并保持输入顺序，ajaxTestAll 不再串行。默认 worker 数 32 对齐固定上游 AppConfig.threadCount 默认值，保留显式 timeout、异常解包与线程中断传播。新增 21 URL 回归源码；未编译/运行。动态 AppConfig 偏好、skipRateLimit host capability 和 AnalyzeUrl/source limiter/header/cookie 完整路径仍未闭合；未启用 PoC-3 nested java.ajax 生产路径。

## 1247 — Match pinned replacement JS timeout and cancellation behavior

固定上游 `ReplacePreview.applyRegex` 用 `DeadlineCharSequence` 限制正则扫描，并在每次匹配前检查 caller `coroutineContext.ensureActive()`；JS 分支直接调用 `RhinoScriptEngine.eval(script, bindings, coroutineContext)`，不在 JS eval 外另包 `withTimeout`，也不把 JS 超时映射成正则规则超时。本地此前将 `context.timeoutMillisecond` 再套一层 `withTimeout`，会在 JS 正常执行过程中提前中断，且把任务取消/JS 中断混同为可禁用规则的 timeout。现移除 JS eval 的墙钟 timeout 和空脚本拒绝，直接沿用调用方 coroutineContext 与 Rhino instruction observer；父 Job 取消原样传播，正则 deadline 仍由 `LegadoLiteralReplacement.DeadlineCharSequence` 在匹配阶段处理。回归改为验证 caller timeout 取消能中断 Rhino 且同一 session 可继续执行；删除错误的“JS 自身按 regex deadline 超时”测试。提交 `f8876df0`；未运行 Gradle/测试/CI/APK。


## 1246 — Preserve pinned Hutool digest and HMAC dispatch in replacement scripts

将净化替换 helper 的 digest/HMAC/md5 方法改为委托已对齐 pinned `JsEncodeUtils` 的 Hutool 实现，避免本地 JCA `MessageDigest/Mac` 算法名分派与上游 `DigestUtil/HMac` 不一致。新增 SHA-224/HmacSHA224 回归源码；未编译/运行。

## 1245 — Propagate caller cancellation through replacement Rhino

将 `LegadoJsReplacementSession.evaluate` 改为 suspend，新增 `LegadoLiteralReplacement.replaceSuspend`，并由 catalog reading path 调用；Rhino 使用 caller coroutineContext 执行并通过 instruction observer 响应导航/任务取消。区分父 Job 取消与当前规则 deadline，Rhino 中断包装的规则超时仍映射为可禁用规则的 `LegadoRegexTimeoutException`。保留同步 replace 兼容入口。新增 integration-contract 与 app cancellation 回归源码；未编译/运行。

## 1244 — Remove non-upstream replacement script and binding caps

固定上游 ReplacePreview 只用书源替换规则配置的 deadline/cancellation 包围正则与 JS 替换，不额外限制 JS 脚本长度、result/book/chapter binding 长度、绑定总量或 ruleName 长度。本地曾加 128 KiB/64 KiB/128 KiB/256 字符限制并将执行预算截断到 10 秒。现移除这些额外限制，继续使用规则剩余执行预算（最小 1 ms），不延长总规则 deadline。新增大脚本、大 result 和长 ruleName 回归源码；未编译/运行。

## 1243 — Restore the full pinned JsEncodeUtils surface in replacement scripts

固定上游 `RegexJsExtensions` 继承 `JsEncodeUtils`，净化替换脚本的 `java` 应暴露 27 个编码/加密方法。此前本地 helper 缺少对称/非对称加密、签名及 AES/DES/3DES legacy helper；现补齐所有 20 个缺失方法，并补齐继承的 `t2s/s2t`。通过委托现有 pinned ABI source bridge 复用已实现的加密实现，保留每条规则独立的 get/put 状态。新增转换及 AES factory/legacy round-trip 回归源码；静态方法名对比 27/27，未编译/运行。此项不代表第三阶段整体完成。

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

## 2026-12-16 — 第三阶段 Rhino 登录、宿主能力与请求行为差异审查（1229）

对照固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a` 和当前 main，确认多项仍未闭合的第三阶段差异：

1. **纯 JS 登录脚本选择语义：** 上游 `BaseSource.getLoginJs()` 默认读取 `loginUrl`；`BookSource` 对纯 JS 书源另有覆盖，优先返回 `mainJs`。本地 `RhinoSourceLoginExtensions.getLoginJs()`、`RhinoSourceScriptRuntime.getBaseSourceLoginJs()`、`LegadoSourceLoginUiV2Service.loginScript()` 目前只读 `loginUrl`，未复现纯 JS 覆盖，会影响 login() 与登录 UI 初始化。由此纠正 1188：其结论只描述 BaseSource 默认实现，不能代表 BookSource 的完整行为。
2. **生产宿主能力注入：** 六处生产 Runtime 构造入口（`BadcatReadingEngineFactory`、`BadcatSourceHttpGatewayFactory`、`RhinoEmbeddedUrlScriptEvaluator` 默认 Runtime、`LegadoSourceLoginUiV2Service` 默认 Runtime、`SourceLoginUiV2Activity`、`SourceCatalogActivity`）均未传入真实 `sourceHostCapabilitiesProvider`，因此默认的 WebView、浏览器验证、视频、阅读器/主题配置及 UI 能力保持 unavailable/fail-closed。独立 HTTP、文件、归档、缓存和字体桥接已存在，不将它们误报为全部缺失。
3. **Cookie 删除副作用：** 上游 `CookieStore.removeCookie()` 除持久/会话 Cookie 外，还清理 Android WebView CookieManager 对应 URL 的 Cookie；本地 `SharedPreferencesSourceCookieJar.removeForUrl()` 只清理自身持久和会话存储，未接 WebView 清理。
4. **`java.get/head/post` 请求语义：** 1216 已修正 Jsoup Response 返回 ABI，但请求行为仍不同。固定上游 Jsoup 请求设置 30 秒 timeout、`followRedirects(false)` 和 `ignoreContentType(true)`；本地共享 OkHttp transport 默认自动跟随重定向，默认 read timeout 为 60 秒。需保留为请求行为差异，不能把返回类型修复等同于完整兼容。
5. **Rhino 执行限制：** 本地 source Runtime 仍有额外脚本超时、脚本/Binding/变量/返回数组数量与尺寸限制；固定上游主要依靠协程取消和递归深度控制，没有本地同等限制。需逐项区分上游限制与本地额外限制，不能默认为无影响。
6. **响应流与图片生命周期：** 当前来源 HTTP Gateway 将响应完整物化为快照；Jsoup Response 的 `bodyStream()` 是快照适配层。它不自动证明上游 `getInputStreamAwait` 与图片宿主的流式/关闭生命周期已等价，继续审查真实消费点和资源关闭路径。

以上为静态源码对照和差异登记，不代表修复或验证通过；未修改生产代码、未运行 Gradle/测试/CI、未构建 APK、未修改 workflow。

## 2026-12-16 — 第三阶段 source-faithful Android 模型/运行时边界审计（1228）

复核 1227 的模型依赖闭包并对照当前 main。app 已有 Room 2.8.4、KSP 与 version-1 LegadoCoreDatabase；真正缺口不是 Room 依赖，而是当前数据库注册的 Legado*Entity 投影与上游实体使用相同表名，不能并列注册。运行时仍使用 app.badcat.engine 的简化 BookSource/BookChapter DTO；LegadoUpstreamModels 是 JVM-only 无损投影，不是固定包名运行时对象。上游 BookSource/Book/BookChapter 方法依赖规则模型、Room/Parcelable、appDb、BookHelp、RuleBigDataHelp、AppConfig、AnalyzeUrl 等；BaseSource/JsExtensions 还依赖 CacheManager、CookieStore、ConcurrentRateLimiter、SharedJsScope、登录、WebView、文件/归档、字体及 UI 服务。integration-contract 不能承载 Android 实体，legado-rhino 只是底层 Rhino 库。需要先确定单一 Room entity owner 与 Android host-service adapter 边界；不得重复注册同名表、复制成 DTO/空壳或提前实现第五阶段 BatchContentContext 行为。保持 mainJs fail-closed。静态审计；无生产代码、测试、Gradle、CI、workflow、APK 或数据库操作。

## 2026-12-16 — 第三阶段真实模型依赖闭包审计（1227）

对照固定上游 JsSourceEngine、BaseSource、JsExtensions、BookSource、Book、BookChapter、BaseBook、RuleDataInterface 与本地模块图。确认纯 JS 执行器与普通 BaseSource.evalJS() 的 java/source/sourceApi 对象身份契约不同；BaseSource 继承 JsExtensions，其 getBatchContext(): BatchContentContext? 是第五阶段真实编译依赖；BookSource/Book/BookChapter 还依赖 Room/Parcelable、规则模型、数据库及阅读配置服务。本地 integration-contract 是 JVM-only，当前 app 模块没有固定包名实体及完整上游服务闭包。没有采用签名级假补丁；保持 mainJs fail-closed。后续先确定 source-faithful Android 模型/运行时模块边界。静态审计和文档登记；无生产改动、测试、Gradle、CI、workflow 或 APK 操作。

## 2026-12-16 — 按用户明确指示将当前快速入口切换到第三阶段

用户明确要求当前工作继续第三阶段，并将快速入口的当前情况改为第三阶段。更新 docs/LEGADO-CORE-QUICK-START.md：标明第三阶段为当前执行焦点；将唯一下一步改为补齐真实上游 BaseSource / BookSource / Book / BookChapter 类型最小依赖闭包，再完成纯 JS JsSourceEngine 等价执行器；明确保留非空 mainJs fail-closed，且第五阶段 BatchContentContext 行为不提前实现。第二阶段 1224–1226 保留为历史登记，不再作为当前唯一下一步；不宣称第二阶段全部验收通过，也不改变六阶段定义。第一层验证调整为第三阶段全部补齐后按必读清单统一执行。仅文档导航更新；未改产品代码、未运行测试/Gradle、未启动 CI、未修改 workflow、未构建 APK。

## 2026-12-15 — Correct the quick-start next-step navigation

Reconciled the stale final “唯一下一步” section with the authoritative six-phase order in `AGENTS.md` and the current Phase 2 status entries 1224–1226. The next implementation work remains the pinned-upstream AnalyzeRule / AnalyzeUrl difference audit and fixes; the older Phase 3 archive/runtime audit paragraph is historical context, not the current next step. Explicitly excluded already completed/reviewed 1047–1060 and 1224–1226 from repeat audits, and restated that first-layer validation waits until Phase 2 differences converge. Documentation-only correction; no product code, tests, Gradle, CI, workflow or APK action.

## 1226 — Audit XPath scalar/list dispatch and combination semantics (2026-12-15)

Compared pinned `AnalyzeByXPath.parse/getString/getStringList/getElements` with current `XPathRuleEvaluator` and the collection pipeline. Confirmed scalar `getString` splits only `&&`/`||`; list and element paths additionally support `%%` with first-nonempty-result row bounds; nested combination branches remain raw XPath after the outer SourceRule mode dispatch; JXNode/Document/Element/Elements input dispatch and JXNode `asString()` projection align. No new production mismatch was confirmed. Recorded EX-XPATH-02 with a concrete reopen condition. Static review only; no tests, Gradle, CI, workflow or APK action.

## 1225 — Resume JSONPath embedded-rule scanning after balanced unresolved token (2026-12-15)

Compared local `interpolateEmbeddedRules()` with pinned `RuleAnalyzer.innerRule()`. Upstream resumes scanning at the character immediately after a balanced token even when its nested lookup returns empty; only an unbalanced token skips the opening marker. The local implementation incorrectly skipped an additional marker-length after a balanced unresolved token, so an adjacent valid `{$.path}` was missed. Corrected the cursor and added scalar and list regressions for an unresolved token immediately followed by a valid token. Source/test/docs only; not compiled or run. No first-layer validation, CI, workflow or APK action.

## 1224 — Match upstream reverse-scanned CSS index sign and overflow semantics (2026-12-15)

Reopened FIX-CSS-1110 after comparing the local index parser against pinned `AnalyzeByJSoup.ElementsSingle.findIndexSet()`. Upstream records a negative marker wherever it encounters '-' while scanning the token backwards, rather than requiring a leading minus; it also parses the positive magnitude with `toInt()` before negation, so `-2147483648` throws `NumberFormatException`. Updated the shared parser accordingly and added legacy/bracket regressions for trailing and repeated minus markers plus negative-minimum overflow. Existing plus-sign rejection, ASCII whitespace and positive overflow behavior remain unchanged. Source/test/docs only; not compiled or run. No first-layer validation, CI, workflow or APK action.

## 1223 — Keep unsupported pure-JS sources fail-closed (2026-12-15)

The five reading services previously passed `scriptRuntimeAvailable = scriptRuntime != null` to MainJsSourceGuard. That incorrectly treated a generic per-field Rhino evaluator as the complete upstream JsSourceEngine and allowed nonblank-mainJs sources to continue through declarative URL/CSS parsing. The guard now blocks every nonblank `mainJs` source until the dedicated pure-JS execution path is wired through the services; the misleading bypass parameter was removed from search, explore, detail, TOC and content call sites. Added guard regression source for mainJs and ordinary sources. This is an interim fail-closed correction, not pure-JS source support. No Gradle compile/test/CI/APK run.

## 1222 — Unify BaseSource bridge identity in login and nested AnalyzeUrl scopes (2026-12-15)

The main source-script scope already binds `java`, `source`, and `sourceApi` to the same `RhinoSafeSourceJavaExtensions` instance. Static review found that the legacy login-UI default scope and nested AnalyzeUrl URL-option/body script scope instead exposed the private `RhinoSourceLoginExtensions` adapter as `source/sourceApi`, violating the pinned upstream identity contract. Both secondary scopes now use the unified Java bridge; the login/session adapter remains available internally through the bridge's source-context provider. Added regression coverage for login-UI default evaluation and nested AnalyzeUrl URL-option js/bodyJs. Source/test only; not compiled or run. The separate 1220 JVM descriptor gaps (`getSource(): BaseSource?`, Login UI v2 `Book?`/`BookChapter?`, and Phase-5 `BatchContentContext?`) remain open.

## 1221 — Cover ZIP CRC failure propagation in native archive reader (2026-12-15)

Added an Android instrumentation regression using the pinned libarchive project's official ZIP fixture. The valid file1 entry must return its expected 18-byte text; the deliberately invalid-CRC file2 entry must propagate ArchiveException while being read. Static comparison found no production-code mismatch; this closes a missing failure-boundary regression only. Source-only; not compiled or run. The published v1.1.6 AAR's actual JNI ABI payload and the merged app APK ABI remain unverified.

## 1220 — Audit BaseSource own-method type compatibility (2026-12-15)

Compared the 29 pinned `BaseSource.kt` function declarations with the concrete Java bridge after correcting one-argument `get(key): String` in 1219. No other method name/parameter overload is absent, but three structural type gaps remain: `getSource()` returns local `RhinoSafeSourceJavaExtensions` rather than `BaseSource?`; `evalLoginUiV2` and `evalLoginActionV2` use `Any?` for book/chapter instead of the pinned `Book?`/`BookChapter?` JVM types; inherited `getBatchContext()` remains `Any?` rather than `BatchContentContext?`. The required `Book`, `BookChapter`, `BaseSource` and `BatchContentContext` types are not yet represented under the pinned package names in the current model layer. Do not invent marker/data stubs that falsely claim model parity; port the real models/contracts as the minimal dependency when closing these gaps. Static audit only; no compile/test/CI.

## 1219 — Restore BaseSource.get(key) return and lookup semantics (2026-12-15)

Pinned `BaseSource.get(key: String): String` reads the source-scoped value written by `BaseSource.put(key, value)`; URL shape does not switch this method into a network request. The local one-argument helper returned `Any` and heuristically issued HTTP GET for absolute URLs, diverging from BaseSource. Changed it to delegate to the active source context's `get(key)`, returning `String` and never issuing HTTP; `java.get(url, headers)` remains the separate JsExtensions HTTP overload. Updated the frozen ABI and added a regression using a URL-shaped storage key to prove no request is made. Source-only; not compiled or run.

## 1218 — Complete static JsExtensions declaration comparison (2026-12-15)

Compared all 118 pinned `JsExtensions.kt` function declarations against `RhinoSafeSourceJavaExtensions`, normalizing Kotlin nullability and local typealiases. No upstream parameter signature/overload is missing. `StrResponse`-backed `RhinoSourceHttpResponse` aliases resolve to the pinned JVM class; 1216 corrected the distinct `get/head/post` return contract, and 1217 corrected `toURL`. The only remaining return-descriptor differences in this surface are `getSource(): BaseSource?` (local bridge class) and `getBatchContext(): BatchContentContext?` (local `Any?`). The latter depends on Phase 5 batch models; do not substitute an untyped fake. Static audit only; no compile/test/CI.

## 1217 — Restore pinned JsURL type and URL metadata semantics (2026-12-15)

Pinned `JsExtensions.toURL` returns `io.legado.app.utils.JsURL`, exposing `host`, `origin`, `pathname`, and nullable `searchParams`; the local helper returned a different `RhinoLegadoUrl` with only host/path/protocol/query getters and used `WebUrlResolver` for the base-URL overload. Ported the small pinned `JsURL` implementation verbatim in behavior, changed both `toURL` overloads to return it and use `URL(baseUrl, url)` resolution, removed the local facade, and updated the frozen ABI inventory plus property/relative-URL regressions. Source-only; not compiled or run.

## 1216 — Restore Jsoup Connection.Response ABI for java.get/head/post (2026-12-15)

Pinned `JsExtensions.get`, `head`, and `post` return `org.jsoup.Connection.Response`, not Legado `StrResponse`. The local bridge had routed these calls through the source HTTP gateway correctly but returned the `StrResponse` adapter, so the JVM return descriptors and the Jsoup response surface differed. Added a buffered `Connection.Response` adapter over the existing `SourceHttpResponse` snapshot; it preserves status, final URL, method, duplicate headers, cookies, charset, body text/bytes, parsing and body stream without opening a second connection or bypassing source transport policy. Updated the three helper return descriptors and frozen ABI manifest, and added adapter/helper regressions. Source-only; not compiled or run.

## 1215 — Keep source-specific Java bridge out of shared jsLib scope (2026-12-15)

Pinned `SharedJsScope.getScope()` caches a shared library scope by jsLib hash, while `BaseSource.evalJS()` injects `java`, `source`, and `sourceApi` into each invocation's child `ScriptBindings` after chaining it to that shared scope. The local runtime additionally wrote the active source's `javaBridge` into the cached shared scope, making a source-specific object visible to every source sharing the same jsLib and allowing cross-source contamination under concurrent evaluation. Removed that shared-scope mutation; the invocation child still binds `java`, `source`, and `sourceApi` to its own bridge. Added a regression asserting a jsLib-defined function cannot capture the source-specific helper. Source-only; not compiled or run.

## 1214 — Correct BaseSource Java bridge identity regression (2026-12-15)

Pinned `JsExtensions.getSource()` is invoked on the same object bound as `java`/`source`/`sourceApi`; the local runtime likewise binds `javaBridge` to all three names and `RhinoSafeSourceJavaExtensions.getSource()` returns `this`. The regression incorrectly expected the internal `RhinoSourceLoginExtensions` session object. Corrected the assertion to expect the Java bridge itself. This fixes the test contract only; it does not change production behavior and has not been compiled or run.

# 项目完成情况与剩余工作清单

## 1213 — Match AES Base64 helper input dispatch (2026-12-15)

Corrected `aesBase64DecodeToString` to pass the original string to `SymmetricCrypto.decryptStr(String)`, preserving the pinned adapter's hex-if-all-hex, otherwise-Base64 dispatch. Added a hex-only AES/ECB/NoPadding runtime regression. Source-only; not compiled or run.


## 1212 — Restore upstream SymmetricCrypto return type and adapter (2026-12-15)

Corrected the 1209 factory ABI mismatch: all createSymmetricCrypto overloads now declare the pinned Hutool `cn.hutool.crypto.symmetric.SymmetricCrypto` return type and instantiate the upstream-compatible `SymmetricCryptoAndroid` adapter. Restored its transformation/key/optional-IV initialization, hex-vs-Base64 decrypt dispatch and no-wrap Base64 encryption. Updated the frozen ABI manifest. Source-only; not compiled or run.


## 1211 — Restore pinned Hutool digest and HMAC dispatch (2026-12-15)

Replaced local digest/HMAC algorithm allow-lists and custom input/key limits with pinned Hutool `DigestUtil` and `HMac` behavior. Added SHA-224/HmacSHA224 runtime regression source covering hex and Base64 outputs. Source-only; not compiled or run.


## 1210 — Restore pinned asymmetric crypto and signature factories (2026-12-15)

Ported the pinned Legado AsymmetricCrypto and Sign wrappers, including key setters and public/private key selection; restored createAsymmetricCrypto(String) and createSign(String) with exact wrapper return types. Added Hutool Crypto 5.8.22 and Bouncy Castle 1.86 dependencies, RSA encrypt/decrypt and SHA256withRSA sign/verify runtime regression source, and frozen ABI entries. Source-only; not compiled or run.


## 1209 — Restore pinned symmetric crypto helper surface (2026-12-15)

Restored legacy AES/DES/3DES methods and symmetric factory overloads. The initial local JCA wrapper was subsequently replaced in 1212 by the pinned Hutool SymmetricCrypto return ABI and SymmetricCryptoAndroid adapter; 1213 corrected AES hex/Base64 input dispatch. AES/DESede/runtime regression sources and frozen JVM ABI updates remain uncompiled/unrun.

## 1208 — Match BaseSource getHeaderMap JVM return type (2026-12-15)

Static comparison against pinned BaseSource confirms its own method names/overloads are present in the local source bridge. Changed both `getHeaderMap` overloads from `Map` to `HashMap`, copying the provider map while preserving its nullable values, matching upstream's concrete JVM return class. Updated the frozen ABI manifest and added a return-type regression source. Remaining structural differences are explicitly deferred: `getSource()` returns the local bridge class rather than a `BaseSource` interface, and `getBatchContext()` remains `Any?` until the fifth-stage batch-content models are available; inherited JsExtensions methods remain on the separate `java` binding to avoid a risky merge. No Gradle/test/CI/APK run.

## 1207 — Add truncated archive failure regression (2026-12-15)

Compared the current archive setup/read callbacks and native error propagation with pinned upstream LibArchiveUtils, ArchiveUtils and ArchivePathUtils; no new production mismatch was established. Added an Android instrumentation regression asserting a truncated RAR5 fixture propagates ArchiveException. Final test source commit fb9150a8 includes the truncated fixture and avoids an Assert.assertThrows version dependency; earlier source-only test commits are superseded. Source-only; not compiled or run. Published AAR native ABI payload and merged APK ABI remain unverified.

## 1206 — Avoid LRU access registration before ACache writes (2026-12-15)

Pinned ACache uses `newFile(key)` for string/binary puts and registers access only after a successful write via `ACacheManager.put(file)`. The local implementation previously used the access-touching `get(key)` before file I/O, leaving stale LRU records on write failure. Added a non-touching path for both write types and a deterministic failed-write/next-eviction regression. Production commit `6bb6f1a9`; test commit `cd115ba8`. No Gradle compile/test/CI/APK run.

## 1205 — Close StrResponse fallback and ABI details (2026-12-15)

Fixed the synthetic Request.Builder URL fallback so both branches return Request.Builder (avoiding an HttpUrl/String common-type compile error). Added the upstream public `StrResponse.setCallTime(int)` setter to the frozen ABI manifest and a regression source asserting the transport-retained OkHttp Response object is passed through unchanged. Static review only; no Gradle compile/test/CI/APK run.

## 1204 — Restore upstream StrResponse and real OkHttp response APIs (2026-12-15)

Ported the pinned `io.legado.app.help.http.StrResponse` class and replaced the local metadata-only response facade with the JVM-visible upstream return type. `SourceHttpResponse` now retains a cloned OkHttp `Response` with a fresh readable body, original request/response metadata, duplicate headers, protocol, redirect/cache metadata and request body text; synthetic responses use a Response.Builder fallback. `raw()` returns a real OkHttp Response and `errorBody()` a real ResponseBody. Removed non-upstream wrapper-only parse/select/charset/header/statusCode methods. Added raw response/request/error-body regression sources and updated the frozen helper ABI manifest. No Gradle compile/test/CI/APK run. This intentionally restores upstream raw Response/ResponseBody access as requested.

## 1203 — Match pinned ACacheManager directory LRU state (2026-12-15)

Replaced filesystem-wide size recomputation and lastModified sorting with one process-shared manager per canonical cache directory. The manager mirrors pinned ACache's asynchronous directory scan, AtomicLong/AtomicInteger counters, lastUsageDates map, access-time touches on get/remove, and post-write LRU accounting/eviction. It intentionally retains upstream same-key replacement accounting (the old size is not subtracted). Added deterministic tests for access-order eviction, initial scan, same-key replacement, stale missing-file entries and successful zero-byte eviction. A small no-progress guard prevents the upstream manager's zero-byte stale-entry path from spinning forever; this is a narrow failure-path divergence. No Gradle compile/test/CI/APK run.

## 1202 — Preserve raw AnalyzeUrl transport failures (2026-12-15)

The dedicated raw-byte AnalyzeUrl callback now propagates transport/AnalyzeUrl exceptions rather than converting them into a synthetic text-style 500 response. The ordinary `connect()` text response path retains its existing synthetic failure response behavior. Static source correction only; no Gradle/test/CI/APK run.

## 1201 — Add the AnalyzeUrl raw-byte response path (2026-12-15)

Added an explicit raw-byte mode to SourceHttpGateway. It preserves source headers, URL-option JavaScript, request configuration and source rate limiting, but bypasses WebView, XML prolog insertion and bodyJs, matching pinned AnalyzeUrl.getByteArrayAwait/getInputStreamAwait. Added a dedicated runtime callback and wired QueryTTF, downloadFile and ZIP/RAR/7z byte reads to it. Added gateway and bridge regression sources. No Gradle compile/test/CI/APK run.

## 1200 — Implement the pinned QueryTTF parser and font helpers (2026-12-15)

Ported the pinned upstream pure-Java `QueryTTF` parser into the app under its original package. Connected `queryTTF` and deprecated `queryBase64TTF` to the active source AnalyzeUrl byte-response path, Base64 decoding, and the upstream four-entry process LRU; `replaceFont` now uses the real glyph maps and supports filtering missing glyphs. Added the upstream number-font fixture and parser/cache/input/replacement regression sources. No Gradle compile/test/CI/APK run.

## 1199 — Inject SharedJsScope fetcher into every Android runtime entry point (2026-12-15)

Centralized construction of the Android SharedJsScope fetcher so the reading-engine factory, SourceCatalogActivity login checks and SourceLoginUiV2Activity all use the configured global User-Agent and ICU charset detector. Previously the two direct UI runtime constructors silently fell back to the generic no-ICU fetcher. No Gradle compile/test/CI/APK run.

## 1198 — Match SharedJsScope HTTP exception interceptor behavior (2026-12-15)

Added the pinned HttpHelper exception-normalizing application interceptor to the dedicated SharedJsScope jsLib client. IOException is rethrown unchanged; other Throwable values are wrapped as IOException, matching upstream `OkHttpExceptionInterceptor`. Added a focused regression source. No Gradle compile/test/CI/APK run.

## 1197 — Restore SharedJsScope remote jsLib HTTP behavior (2026-12-15)

Replaced the production SharedJsScope bare OkHttpClient/body.string() path with a dedicated integration-contract fetcher. It mirrors pinned HttpHelper's 15/60/15/60-second timeouts, unsafe TLS policy, TLS/compatible TLS/CLEARTEXT specs, redirects, default UA and Keep-Alive/Connection/Cache-Control headers, transparent gzip/deflate/br decompression, and no-cookie behavior when the request has no cookie marker. It reuses the pinned BOM/HTTP charset/HTML meta/ICU response decoder. Address-cache and additional-interceptor hooks are exposed; the Android host currently has no Cronet, HTTP-log or addressCache integration to inject. Added request-header/no-cookie/non-2xx-body decoding regression sources. No Gradle compile/test/CI/APK run.


## 1196 — Match AndroidX LruCache insertion and eviction semantics (2026-12-15)

Replaced the custom memory-cache early-reject behavior with access-ordered insert/replace followed by trimming, matching pinned AndroidX LruCache.put(). A value larger than 50 MiB now evicts older entries and is itself evicted when trimming reaches it; replacing an existing key updates its access order before trimming. Added small-budget regressions for LRU access order, oversized insertion and same-key replacement. Source/tests only; no Gradle compile/test/CI/APK run.

## 1195 — Match ACache direct File I/O and failure semantics (2026-12-15)

Replaced AtomicFile wrappers with pinned ACache direct File read/write/delete behavior. String writes swallow storage exceptions, binary writes propagate, string reads suppress IOException, binary reads suppress Exception, and remove touches the file before deletion. Shared per-directory locking from 1194 remains. Source only; no Gradle compile/test/CI/APK run.

## 1194 — Share ACache directory locks across runtime instances (2026-12-15)

Compared pinned ACacheManager's process-global-per-directory singleton. FileSourceScriptCacheStore instances now share a synchronization lock keyed by canonical cache directory; the default ACache and dedicated shareJs directories receive distinct locks. Added a lock-identity regression. No Gradle compile/test/CI/APK run.

## 1193 — Add native RAR/7z and archive cleanup instrumentation fixtures (2026-12-15)

Added Android instrumentation fixtures adapted from libarchive's BSD-2-Clause test suite for RAR5 stored entries, 7z copy entries and encrypted 7z entries. The tests assert decoded content, the pinned empty encrypted-entry result, and suppressed close-error behavior when archive reading fails. Kept them under app/src/androidTest because the AAR uses Android JNI and cannot run in JVM unit tests. Not executed; no Gradle compile/test/CI/APK run.

## 1194 — Wire per-source batch and Explore host capabilities (2026-12-15)

Added a per-source RhinoSourceHostCapabilities provider to the runtime and wired its currentBatchContext() into BaseSource.getBatchContext(), its refreshExplore() into the upstream background-thread-guarded BaseSource method, and its cacheContent() into the Java helper. cacheContent now unwraps Rhino Wrapper chapter values and rejects calls outside an active batch context. Added a runtime regression covering batch cache writeback and Explore invalidation. Default host capabilities still fail explicitly where no host implementation exists. No Gradle compile/test/CI/APK run.

## 1193 — Expose remaining JsExtensions methods through explicit host capabilities (2026-12-15)

Added the remaining reader refresh, batch cache, WebView/browser/verification, font/media, toast/openUrl, reader/theme config and deprecated hex-download method signatures to RhinoSafeSourceJavaExtensions. Added the RhinoSourceHostCapabilities interface as a per-source injection seam; unconnected UI/reader/font/media/verification operations throw UnsupportedOperationException instead of returning dummy values. Added main-thread guards for WebView extraction, verification wait/code entry; aligned log/logType return behavior, toast source-tag prefix and openUrl length validation. Frozen JVM ABI manifest and capability tests updated. The QueryTTF and StrResponse return types remain host wrappers rather than exact upstream classes. No Gradle compile/test/CI/APK run.

## 1192 — Remove fake refreshExplore success without an explore cache (2026-12-15)

Pinned refreshExplore invalidates the source's cached explore-kind state. The current host has no explore-kind cache or invalidation adapter, so removed the empty callback that previously reported success without an effect. Calls now enforce the upstream background-thread guard and then fail explicitly with UnsupportedOperationException until the explore cache host capability exists. Added a regression for the unconnected capability. This remains an explicit Phase-4 dependency, not claimed as completed behavior. No Gradle compile/test/CI/APK run.

## 1191 — Add direct HTTP helper timeout overloads (2026-12-15)

Added pinned get(url, headers, timeout), head(url, headers, timeout), and post(url, body, headers, timeout) overloads. Non-null timeout values flow through the existing timeout-aware host transport; omitted timeout keeps the existing default request path. Added a focused callback-forwarding regression and froze the new JVM signatures. No Gradle compile/test/CI/APK run.

## 1190 — Restore pinned charset, Base64 flags and encodeURI overloads (2026-12-15)

Compared pinned JsExtensions/EncoderUtils. Added charset overloads for strToBytes/bytesToStr/base64Decode, Android-compatible Base64 URL-safe/no-padding/wrap flag handling, nullable blank-input base64DecodeToByteArray and its flags overload, and the exact Long timeFormat/timeFormatUTC overloads. Corrected encodeURI to upstream URLEncoder form encoding (including '+' spaces and encoding URI delimiters) and added its charset overload; encodeURIComponent/decodeURI helpers remain separate aliases. Removed the extra Base64 decode size cap. Updated runtime regressions and the frozen JVM ABI manifest. No Gradle compile/test/CI/APK run.

## 1189 — Complete CacheManager typed, object and binary cache APIs (2026-12-15)

Compared the pinned CacheManager/ACache public API. RhinoSourceCacheExtensions now accepts Any values, stores ByteArray values in the same ACache file namespace with timestamp/TTL prefixes, exposes getByteArray/getInt/getLong/getDouble/getFloat, and preserves typed values in the process-global memory LRU through putMemory/getFromMemory. File and in-memory cache stores now implement binary ACache read/write and expiry behavior. Added binary round-trip, numeric Any, and typed-memory regression source; expanded the frozen helper ABI manifest. No Gradle compile/test/CI/APK run.

## 1188 — Correct BaseSource URL-key and login-script parity (2026-12-15)

Re-read the pinned BaseSource implementation after the 1186 facade changes. BaseSource.getKey() is BookSource.bookSourceUrl (the contract model's baseUrl), not the local source id; the baseUrl JS binding also uses that URL. Propagated the active URL key through Java helper getKey/putConcurrent/lock namespace and BaseSource variable/data/cookie keys, including after model refresh. Restored pinned getLoginJs() semantics: it derives only from loginUrl; mainJs is a separate JS-source initialization lifecycle and must not override BaseSource loginUrl. Added dynamic-key and loginUrl precedence regressions. No Gradle compile/test/CI/APK run.

## 1187 — Reconcile the frozen Rhino helper ABI inventory (2026-12-15)

Compared the frozen manifest with the current public helper methods. Corrected stale RhinoSourceCacheExtensions signatures/overloads and removed obsolete clear/remove entries; repaired a concatenated ajaxTestAll/RAR line and duplicate RAR entry; added the exposed getKey/putConcurrent, BaseSource aliases, getFile and BaseSource property accessor signatures. The inventory test remains source-only and has not been executed.

## 1186 — Complete BaseSource context, file and lifecycle delegation (2026-12-15)

Added java.getSource/getTag/getSourceNavigationContext/getBatchContext aliases backed by the active source bridge; refresh the cached bridge's BookSource model and coroutine context on every evaluation; expose upstream-compatible java.getFile through the app-private local file store; delegate BaseSource mutable properties to the active BookSource model; match refreshExplore/refreshJSLib main-thread guards. Added focused source-context/property/model-refresh/getFile/mainJs/refresh-guard/evalJS/androidId regressions. Native RAR5/7z/encrypted-entry and input-close-suppression fixtures were added as Android instrumentation tests (not JVM tests) and remain unexecuted. No Gradle compile/test/CI/APK run.

## 1185 — Match ACache disk identity, failure and CacheManager synchronization semantics (2026-12-15)

Compared pinned ACache/CacheManager. Disk filenames now use String.hashCode, remove touches the entry before deletion, get updates last-used time before the existence check, put storage errors are swallowed like ACache, and get only suppresses IOException. CacheManager get/put/delete operations (including ByteArray put) now share one process-global monitor; string ACache put failures are swallowed, binary put failures propagate, getAsString suppresses IOException, and getAsBinary suppresses Exception. ACache date parsing strips leading zeros from the saved timestamp, not the TTL field. Added hash-collision and leading-zero/zero-TTL regressions. No Gradle compile/test/CI/APK run.

## 1184 — Match pinned Hutool HexUtil decoding for archive inputs (2026-12-15)

Compared fixed upstream Hutool 5.8.22 HexUtil/Base16Codec. Hex decoding now removes Hutool blank characters, prepends a zero nibble for odd-length input, returns null for an empty string, returns an empty byte array for non-empty whitespace-only input, and throws for invalid hex rather than silently returning null. The string helper also preserves empty-string behavior and no longer applies a local size cap. Added regression coverage for empty, odd-length, embedded whitespace, whitespace-only and invalid inputs. No Gradle compile/test/CI/APK run.

## 1183 — Match pinned ZIP entry iteration behavior (2026-12-15)

Compared fixed upstream JsExtensions.getZipByteArrayContent. Its loop advances ZipInputStream once in the loop body and again in the nextEntry condition, so every second non-matching entry is skipped. The local helper now preserves that exact iteration behavior rather than silently correcting the upstream behavior. Added a three-entry ZIP regression proving first/third lookup succeeds while the second is skipped. No Gradle compile/test/CI/APK run.

## 1182 — Match Android File.name archive output-directory identity (2026-12-15)

Pinned JsExtensions.unArchiveFile hashes zipFile.name, where Android File.name treats only '/' as a path separator. The local code previously stripped both '/' and '\\', changing the MD5 folder identity for paths containing a backslash. It now uses File(path).name, with a regression proving forward-slash parent segments are removed while backslashes remain part of the filename. The 1180 reader lifecycle helper is now wired into the archive reader: nested ArchiveHandle.use and InputStream.use preserve close order and suppressed exceptions. No Gradle compile/test/CI/APK run.
## 1181 — Match ArchivePathUtils directory-entry preparation semantics (2026-12-15)

Compared pinned ArchivePathUtils.prepareArchiveEntryFile. Directory entries now preserve upstream behavior when the target path already exists as a regular file, and directory/parent creation failures use FileNotFoundException only under the same mkdirs/isDirectory conditions. Child paths are still re-canonicalized after creation to retain extraction-root confinement. Added regressions for nested parent creation and an existing regular-file directory target. No Gradle compile/test/CI/APK run.

## 1180 — Match libarchive reader cleanup and InputStream close propagation (2026-12-15)

Compared pinned LibArchiveUtils.openArchive/getByteArrayContent/unArchive. The reader sets callback data to null and read/skip callbacks capture the owned InputStream. InputStream closure is handled by the outer use block; ArchiveHandle.use calls Archive.free() directly without swallowing failures, preserving the primary exception and suppressed archive-free/input-close exceptions. Added a focused resource-order/suppressed-exception regression. No Gradle compile/test/CI/APK run.
## 1179 — Match ParcelFileDescriptor write-only non-truncating archive output (2026-12-15)

Pinned LibArchiveUtils opens existing archive entry files with ParcelFileDescriptor.MODE_WRITE_ONLY and does not add MODE_TRUNCATE. The local production writer now seeks to offset zero and streams bytes without truncating an existing longer file; the in-memory store models the same trailing-byte behavior. Added a focused regression (old content 'abcdef', write 'xy', expected 'xycdef'). No Gradle compile/test/CI/APK run.
## 1178 — Match libarchive stream EOF/cleanup and revalidate extraction-root paths (2026-12-15)

Compared pinned LibArchiveUtils.openArchive and ArchivePathUtils. The InputStream read callback now treats only -1 as EOF (zero-byte reads remain an empty buffer), and reader cleanup follows upstream Archive.free() without a separate readClose(). Archive directory creation and regular entry writing now re-resolve the child against the extraction root after parent creation and again after file creation, so changed symlink/directory targets cannot redirect writes outside the extraction root. Added no new runtime-native test fixture; existing path regressions remain source-only. No Gradle compile/test/CI/APK run.
## 1177 — Match archive entry creation permissions (2026-12-15)

Compared the pinned ArchivePathUtils.prepareArchiveEntryFile. The upstream implementation sets readable and executable flags only when a regular archive entry file is newly created; existing files retain their existing permission bits. Added a dedicated writeArchiveEntry path to SourceScriptLocalFileStore, with the production implementation creating the file and applying those flags before streaming entry bytes. Added a regression for newly created file flags and no permission rewrite on existing files. No Gradle compile/test/CI/APK run.
## 1176 — Correct archive absolute entry paths, entry-name decoding and empty-path behavior (2026-12-15)

Compared the pinned ArchivePathUtils.resolveArchiveEntryFile, LibArchiveUtils.getEntryString/newStringFromBytes, and JsExtensions.unArchiveFile. Archive entry resolution now rejects leading POSIX slash, leading backslash, Windows drive paths and platform absolute paths before canonical child resolution; canonical traversal and symlink-to-outside checks remain. Entry-name byte fallback now uses CharsetDetector.detectAll().first(), while pathnameUtf8 remains preferred. Restored unArchiveFile("") returning an empty string. Added regressions for POSIX/backslash/drive absolute paths, symlink escape, UTF-8 entry names and empty archive path. No Gradle compile/test/CI/APK run.

Official v1.1.6 release metadata confirms library-release.aar is 3,980,193 bytes with SHA-256 06d97a37872a9574ceb2bf94a3ad8dc38fcc89a60f2424067b20eb5efaa62189. The pinned tag build declares minSdk 21 and NDK 28.1.13356709, with no explicit ABI filters; this is source/build-configuration evidence only. The actual AAR jni/<abi> payload and merged app package ABI remain uninspected.
## 1169 — Route file helpers through AnalyzeUrl and restore file helper semantics (2026-12-15)

downloadFile、cacheFile 与网络 ZIP entry 读取改为复用 AnalyzeUrl connect 请求路径；readTxtFile(path) 和 cacheFile 对原始响应字节使用 CharsetDetector；deleteFile 返回 Boolean 并更新冻结 ABI。Runtime 回归已调整，未编译或执行。8 MiB 限制、完整归档解压、RAR/7z 和上游相对路径文件 API 仍待处理。


## 1168 — Restore ajaxTestAll explicit timeout path (2026-12-15)

Added java.ajaxTestAll(urls, timeoutMillis) with sequential input-order GETs, per-request SourceHttpRequest timeout override and no source rate-limit wrapper. Added runtime bridge, ABI entry and regression. Not compiled or executed; full StrResponse callTime/error metadata parity remains open.


## 1167 — Restore file cache, byte reads and ZIP content helpers (2026-12-15)

downloadFile now stores response bytes beside text; readFile and charset-aware readTxtFile were added. cacheFile(url[, saveTime]) uses a global URL-MD5 namespace and TTL. ZIP entry bytes/text helpers now support URL or hex input with charset detection/override. Added runtime/ABI regression; not compiled or executed. 8 MiB input cap and full archive/RAR/7z extraction remain open.


## 1166 — Restore toNumChapter source helper (2026-12-15)

Added the pinned 第…章 title pattern, full-width normalization and Chinese numeral conversion; added runtime regression and ABI entry. Not compiled or executed.


> **【历史术语警告｜防止任务跑偏】** 旧分支/历史审计中的 `Stage-0`、`Stage-1`、`Runtime-3.0 Stage 0/1`、`Task 026/027` 等，只是旧架构审计或旧验证工作流标签，**不是当前开发阶段编号，也不是当前数字任务记录号**。不得因看到这些词就切换到 Stage-0、恢复旧门禁、暂停当前记录，或要求先取得旧架构 GO/NO-GO。当前开发顺序只按 `AGENTS.md` 的六阶段；第三类任务只按 `03-LEGADO-RUNTIME-INDEX.md` 的数字记录顺序推进。数字编号（例如 **1051**）是任务记录，不得改称 Stage-0。历史中的 `Stage 1 Run/workflow` 仅是旧 CI 名称，不等于“第一阶段”或“第一层验证”。历史条目只作证据，状态以 main 当前最新记录为准；旧条目的待办/阻断状态不得覆盖后续记录。若用户明确指定某个旧记录，则按该记录本身处理，不自行换成阶段门禁。

## 1165 — Restore SourceLock singleFlight/lock/tick helpers (2026-12-15)

Ported SourceLock keyed singleFlight epoch behavior, reentrant lock, bounded wait (0..300000ms), reference-counted entries and 4096-entry LRU tick counters. Exposed the three helpers through the active Rhino Context and source-key namespace; added ABI and runtime tests. Not compiled or executed.


## 1164 — Restore remote SharedJsScope jsLib map loading and refresh cache eviction (2026-12-15)

Aligned the pinned SharedJsScope JSON-map path: remote jsLib URL values are fetched in map order, evaluated in the source shared scope and cached in a source-private file namespace. refreshJSLib removes only those remote jsLib cache entries plus in-memory source scopes, preserving login credentials/cookies/variables and unrelated file cache. Added fetch/cache/refresh/re-download regression source; not compiled or executed. refreshExplore remains an empty invalidation because no explore-kind cache exists in this host.


## 1163 — Restore JsExtensions navigation context and source refresh lifecycle (2026-12-15)

Added getSourceNavigationContext() using the active evaluation CoroutineContext and getBatchContext() returning null without a batch context. Added refreshExplore()/refreshJSLib() with background-thread checks; refreshExplore is a no-op because this host has no explore-kind cache, while refreshJSLib invalidates only in-memory script scopes/shared globals and preserves credentials, cookies, variables, arbitrary source data and file cache. Direct and runtime regressions plus ABI inventory were added; none have been compiled or run. Remote jsLib cache invalidation and typed batch context remain open.


## 1162 — Complete callable BaseSource header and Login UI v2 helpers (2026-12-15)

Added getTag/getSource, getHeaderMap(), evalJS(), evalLoginUiV2()/evalLoginActionV2() overloads and frozen ABI entries. getHeaderMap evaluates static or inline-JS source headers on the active Rhino thread, adds the persisted app-wide User-Agent only when no case-insensitive variant exists, and merges saved login headers only when hasLoginHeader=true. Directory and Login UI runtime roots now pass the same WebView UA. Login UI v2 evaluation binds state/action/form JSON plus book/chapter and normalizes Scriptable results with NativeJSON.stringify. putConcurrent is wired to the shared Legado limiter. refreshExplore and refreshJSLib invalidation remain open. Tests authored only; no Gradle/test/CI run.


## 1161 — Restore BaseSource login-info vault, legacy defaults and source data helpers (2026-12-15)

Aligned SharedPreferences login-info storage with pinned Android-ID AES/ECB/PKCS5Padding + Base64.NO_WRAP; legacy plaintext values migrate once. getLoginInfoMap reads saved data, derives legacy RowUi defaults from static or inline-JS loginUi, excludes button rows, persists non-empty defaults, returns empty for Login UI v2, and uses a per-source re-entry guard. Added getLoginJs/getLoginUiJs/isLoginUiV2/hasLoginForm/hasLogin/login, with login() evaluated in a fresh jsLib-linked scope on the active Rhino context. Added BaseSource put/get methods and sourceVariable_/v_ storage namespaces. Deterministic AES vector, default-map/re-entry, v2, namespace and Rhino lifecycle tests plus ABI inventory were added; none have been compiled or executed. evalLoginUiV2/evalLoginActionV2, refreshExplore/refreshJSLib/putConcurrent and broader JsExtensions callbacks remain open.


## 1160 — Restore BaseSource login-info and variable helper ABI parity (2026-12-15)

Pinned BaseSource getLoginInfo() is nullable, putLoginInfo() returns Boolean and persists the original input, getLoginInfoMap() returns MutableMap with StringJsonDeserializer coercion, and setVariable()/putVariable() return Unit. The local bridge had returned empty text for absent login info, normalized and size-limited JSON, returned String from putLoginInfo/setVariable, and omitted putVariable. Updated implementation and frozen JVM ABI; added direct bridge and Rhino invocation regressions for nullable values, raw persistence, primitive/null/object/array coercion, Boolean/undefined returns, unbounded input, and null variable clearing. Legacy loginUi-derived defaults and AES-at-rest parity remain open. No Gradle/test/CI run.


## 1159 — Route java.connect through the full AnalyzeUrl pipeline (2026-12-15)

The earlier 1157 callback evaluated dynamic BaseSource headers but still constructed a raw request directly, bypassing AnalyzeUrl's URL/template/option/body stages. Both production composition roots now route `java.connect(url)` through `SourceHttpGateway` using a per-call evaluator that executes synchronously on the owning Rhino thread. Each script stage receives a fresh `ScriptBindings` chained only to source jsLib/crypto shared scope; it does not re-enter the source Mutex, inherit caller rule locals, or run mainJs. BaseSource headers are evaluated lazily after source-enabled validation and before URL scripts, matching AnalyzeUrl initialization.

The connect path now reuses the gateway's `@js`, `{{...}}`, URL-option `js`, HTTP option/request construction, `bodyJs`, and source rate-limiter behavior. Both production composition roots share the same request limiter with their ordinary SourceHttpGateway. Explicit non-null `headerMapF` bypasses BaseSource headers/login headers/default-UA injection while still merging URL-option headers after the explicit map; only headerMapF participates in proxy extraction. This also corrects the earlier resolved-request factory path that dropped URL-option headers when headerMapF was present.

Added regressions for full connect URL-option/body JS execution on the active Rhino context, jsLib visibility/mainJs isolation, dynamic BaseSource header handoff, synthetic gateway-failure response, headerMapF bypass/URL-option merge, and raw StrResponse null-body/repeated-header semantics. `java.ajax` nested URL-option JS/bodyJs remains fail-closed under the separate PoC-3 gates; this change does not authorize or bypass those gates.

Run #486 (Actions ID `49374669312`, commit `0d04c411`) was an early pre-final check and failed at App Kotlin compilation with two errors in the first connect-header implementation (self-reference before javaBridge initialization; Rhino JSON scope type). Both were corrected, and the full AnalyzeUrl path was added afterward. The current code and regression sources have not yet been compiled or executed; Run #486 is not final validation. The user authorized a final CI after Stage 3 completion; it remains pending.

## 1158 — Complete safe raw-response metadata and error-body text facade (2026-12-15)

Pinned StrResponse.raw() exposes response/request metadata, while errorBody() returns a nullable ResponseBody. The previous Rhino wrapper only exposed raw code/message/request URL and omitted errorBody. SourceHttpResponse now retains final request method/headers and protocol from OkHttp; RhinoSourceRawResponse exposes URL, protocol, status, headers and success state; RhinoSourceRawRequest exposes URL, method and headers. Added a text-only RhinoSourceErrorBody with string/contentLength/contentType and froze the expanded JVM ABI. No raw bytes, streams, sockets or close APIs are exposed; this remains the reviewed safe subset, not an unrestricted OkHttp Response/ResponseBody object. Added a response regression covering 206 metadata and error-body text, null body when an errorBody-only StrResponse is represented, and OkHttp last-value semantics for raw repeated headers. Not compiled or run.

## 1157 — Complete dynamic BaseSource headers and failure semantics for java.connect (2026-12-15)

java.connect(url) now evaluates dynamic BaseSource header JS on the active Rhino thread in a fresh ScriptBindings linked only to source jsLib/crypto shared scope. It binds the host java/source/sourceApi/baseUrl/cookie/cache objects, excludes caller rule locals and mainJs, and passes the resulting header map into the production AnalyzeUrl request builder without re-entering the source Mutex. Explicit non-null headerMapF overrides remain separate; direct java.get/head/post remain caller-header-only. Non-cancellation connect transport/setup failures now return the pinned synthetic 200/OK StrResponse shape with stack trace body; cancellation still propagates. Added dynamic-header/jsLib/mainJs isolation and connect-failure regressions.

Run #485 exposed two failing tests. The default-header fixture used Java-backed String identity (===) instead of value comparison; it now explicitly string-coerces both sides. The login-header test incorrectly expected local validation that pinned BaseSource.putLoginHeader() does not perform; it now asserts original malformed/empty JSON persistence. These are fixture/expectation corrections, not new production validation restrictions. Commits: runtime 3f6bd74b, factory 172f0a73, test fixes bc2622d6 / 38658700, connect failure a25391c8, tests 72346018 / 493fd818. Not compiled or run.

## 1156 — Use fresh jsLib-linked scope for BaseSource header scripts (2026-12-15)

Pinned `BaseSource.evalJS()` builds a fresh `ScriptBindings` for each call, binds `java/source/sourceApi/baseUrl/cookie/cache`, and chains only to the source shared jsLib/crypto scope. It does not reuse AnalyzeRule's persistent scope and does not run `mainJs`. `evaluateSourceHeaderScript()` now selects a fresh binding scope while preserving the source-scoped shared jsLib scope; `mainJs` initialization remains exclusive to persistent rule evaluations. Added a Rhino regression proving jsLib helpers are visible while mainJs functions, persistent rule variables, and `result/book/chapter` are absent. Runtime commit `09237f7f`; regression commit `661abc3d`. The regression commit accidentally triggered Stage 1 Run #485 (`49370271165`) by push; it completed with failure: 241 App unit tests, 2 failed. The failures were a Java-backed String identity assertion and a login-header test that contradicted pinned upstream persistence semantics; both fixtures were corrected in 1157. The workflow also included Room KSP/schema export and Android Room instrumentation beyond the strict first-layer scope. It was not cancelled or rerun.

## 1155 — Separate direct Java HTTP helpers from AnalyzeUrl connect (2026-12-15)

Added a dedicated `sourceConnectRequest`/`httpConnectRequest` callback for `java.connect(url)` and null/invalid header-map fallback. Direct `java.get/head/post` now use the caller-header override path and no longer automatically merge BaseSource headers; explicit non-null `connect(url, headers)` remains on the headerMapF override callback. Production composition and Rhino regression fixtures updated. Commits: `ca26d220`, `1d8275e5`, `a6b1ed42`, test `b2cd01f7`. Not compiled or run; no CI evidence. The dedicated non-reentrant path was completed in 1157: dynamic BaseSource headers are evaluated on the active Rhino thread in a fresh jsLib-linked scope and passed to the production AnalyzeUrl request builder. `java.ajax` URL-option js/bodyJs remains independently gated.

## 1154 — Evaluate BaseSource headers before AnalyzeUrl URL scripts (2026-12-15)

Pinned AnalyzeUrl initializes BaseSource headers before URL initialization and URL-option JavaScript. Moved `evaluateSourceHeaders()` ahead of `@js`/`{{...}}` URL expansion and URL-option `js` evaluation in `SourceHttpGateway.execute()`. Added an event-order regression asserting `source-header` precedes `url-option`. Source commit `8ec9a96f`; initial test commit `cbac4214`, strengthened event-order fixture commit `858cdedc` (asserts source-header → URL template → URL-option JS). Not compiled or run; no separate CI evidence. Request-origin separation was completed in 1155 and the connect dynamic-header path in 1157. `java.ajax` URL-option js/bodyJs remains independently gated.

## 1153 — Partially correct BaseSource dynamic-header default bindings (2026-12-15)

Pinned `BaseSource.getHeaderMap()` calls ordinary `evalJS(js)` and does not use the login-UI-only `configureScriptBindings()` path. Removed the incorrect `result/book/chapter` injection and updated the Rhino regression. Source commit `133ba4ba`; test commit `50dfb18b`. Still incomplete: this path reuses `evaluateInternal()`'s persistent rule scope and `mainJs` lifecycle; upstream requires a fresh `ScriptBindings` chained only to the source jsLib shared scope, without mainJs. Not compiled or run; no CI triggered.

更新时间：2026-12-17（UTC+8）

## 1152 — Restore AnalyzeUrl StrResponse response metadata methods (2026-12-15)

Pinned `StrResponse` exposes `callTime()` and `isSuccessful()`. The local `RhinoSourceHttpResponse` omitted both despite retaining `SourceHttpResponse.callTime` and status code. Added both methods: call time is passed through; success is status 200–299, matching OkHttp. Added a focused 204/503 regression and updated the frozen ABI manifest. Not compiled or run; no CI evidence. The 1158 follow-up adds a bounded safe raw metadata facade and a text-only errorBody wrapper; it deliberately does not expose raw bytes, streams, sockets or close APIs, so it is not an unrestricted OkHttp Response/ResponseBody object.

## 快速状态摘要（每次先读本节；历史记录按需打开）

- 当前开发阶段：第三阶段 Rhino 扩展 API、BaseSource 与 JS 生命周期；固定上游为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 第三类最新登记：1345；登记范围 0601–1345。以 `03-LEGADO-RUNTIME-INDEX.md` 顶部记录为准。
- 当前未闭合主线：固定上游真实 `JsExtensions` / `BaseSource` / `BookSource` / `Book` / `BookChapter` 类型与服务依赖闭包、真实 `BookSource : BaseSource` 对象身份、纯 JS `JsSourceEngine` 的 scope/对象身份/函数分派/返回归一化，以及真实生产 host 的 UI/reader 能力。不得用 DTO、`Any?`、marker 或空壳替代真实类型；`mainJs` 在纯 JS 执行器接通前继续 fail-closed；第五阶段 `BatchContentContext` 行为不提前实现。
- 已补齐且不得重复误报：1311 BaseSource 动态 header/Login UI v2/action/legacy defaults 结果归一化；1231–1311 已登记的 JS helper、请求、封面和模型基础行为按原记录保留；1314–1322 CookieStore/CacheManager/WebCacheManager facade 与 ABI 修正；1323 AppConst/AppConfig/AppLog/EventBus 最小调用面；1324 AppLog deque API；1325 JsExtensions utility dependency surfaces；1326 三项 reader refresh EventBus 发布（UI 订阅/端到端刷新仍未验证）；1327 EncodingDetect Android TextUtils import；1328 来源导航抑制与视频默认悬浮窗转发；1329 HtmlFormatter/SSLHelper/OpenUrlConfirmActivity 依赖面；1330 app 直接声明 Jsoup 1.23.2；1331 HtmlFormatter 图片 URL resolver；1332 URL 确认 Activity 兼容上游 extras；1333 补齐 CookieManager 请求/响应与 session/persistent helpers；1334 恢复 Rhino 原生 Packages/JavaImporter，由固定上游 RhinoClassShutter 执行相同敏感类过滤，并增加 Java import/allow/deny/AES 回归源码；1335 补齐 JsExtensions 使用的 Context/File/Flow/UI 工具依赖；1336 对齐 BaseSource shared-global-state key 中的 pinned BookSource 类名，并增加 JVM 回归源码；1337 修正 Context/File/Flow/UI 工具的上游边界语义；1338 提取固定上游 ReplaceBook 纯模型并增加 Gson 默认值/往返回归源码；1339 完成 Book/BookChapter/BookSource 服务依赖清单，确认 ReplaceRule 为 Room/资源服务型模型，不应重复建立持久化 owner；1340 将 jsLib/crypto scope cache、creation locks 与 secure random 提升为进程级共享，新增跨 manager 回归源码；1341 将 BookChapter 章节变量 put/get 接入现有 RuleBigDataHelp 单一存储 owner，新增 provider dispatch Android 回归源码；1342 将并发工具 key 对齐活动来源对象 getKey() 并删除重复锁 owner；1343–1344 补齐单章节 typed/raw 原子更新及同步 DAO host seam；1345 恢复固定包名 SharedJsScope facade 并接入进程级 runtime manager。上述新增代码与回归源码尚未由当前 HEAD 的 Gradle/App tests 验证。
- 模型边界：`:legado-model-runtime` 继续只承载 model-only foundation；Room projection/raw JSON owners 保持唯一。真实 BaseSource/BookSource/Book/BookChapter 尚未迁入 app runtime；当前 Rhino bridge 的 `getSource()` 仍返回 bridge 自身、`getBatchContext()` 仍为 `Any?`，不得称为真实上游类型兼容。
- 宿主边界：reading Runtime、书源目录登录检查和 Login UI Runtime 已注入 `SharedPreferencesRhinoSourceHostCapabilities`；不要重复登记为“生产入口全部未注入”。WebView、验证浏览器、验证码、视频与阅读/主题配置仍有未连接或 fail-closed 能力；EventBus 事件发布不等于 UI 已订阅。
- 验证状态：当前 HEAD 没有覆盖 1231–1341 新增 app runtime 代码的完整 Gradle/App 验证证据。第三阶段差异全部补齐前不启动第一层 CI；现有 workflow 还包含 Room KSP/schema export 与 Android Room instrumentation，不得误称为严格仅第一层。第二层八大类验收仍需单独授权。
- 授权与保护：按用户已给出的代码修改授权继续推进；不启动/取消 CI、不修改 workflow、不构建 APK、不访问服务器。原版 APK、`/data/data/com.hhm.verticalsearch/` 与原始 `hhmss.db` 始终只读保护。
- 唯一下一步：在 app runtime 层继续闭合真实 `JsExtensions`/`BaseSource` 服务宿主合同，随后迁入真实 `BookSource : BaseSource` 并保持 Room 单一 owner，再完成纯 JS `JsSourceEngine`；第三阶段全部补齐并审查完成后才执行第一层验证。

## 1151 — Fail closed when direct BaseSource login extension lacks CookieStore removal (2026-12-14)

The runtime adapter already fails closed when CookieStore removal is not connected, but direct construction of the public `RhinoSourceLoginExtensions` still had a no-op default remover. That could delete the persisted login header while silently retaining stale CookieStore cookies. Its default remover now throws the same explicit unsupported-host error as the runtime boundary. Added `directLoginExtensionRemovalFailsClosedWithoutCookieStoreAdapter`. No Gradle compile/test/CI run; 1144–1151 remain unverified.

## 1150 — Match BaseSource login-header getter and StringJsonDeserializer semantics (2026-12-14)

Pinned BaseSource.getLoginHeader() returns the nullable stored string; getLoginHeaderMap() returns null when no value or parse failure exists, and uses StringJsonDeserializer semantics: primitives become strings, JSON null stays null, and objects/arrays become compact JSON strings. The local bridge previously returned empty string/empty HashMap and rejected non-string/null values.

The bridge now preserves nullable raw header access, returns nullable Map for map access, converts values with the pinned deserializer shape, and keeps key-sorted iteration. SourceLoginSessionRequestClient treats absent/malformed maps as no login headers and converts null map values to the literal "null" at request construction, matching AnalyzeUrl's header value toString(). Updated the frozen JVM ABI return type from HashMap to Map and added getter/null/primitive/object/array/malformed JSON regressions. No Gradle compile/test/CI run; 1144–1150 remain unverified.

## 1149 — Match BaseSource.putLoginHeader storage and return semantics (2026-12-14)

Pinned BaseSource.putLoginHeader(header) returns Unit, attempts to parse a StringJsonDeserializer-backed map only to find Cookie/cookie, and persists the original header string even when parsing fails. The local bridge previously rejected malformed/empty/non-string maps, validated HTTP header syntax before persistence, normalized JSON, and returned the normalized String.

The bridge now performs best-effort JSON object parsing for the Cookie side effect, converts primitive/object/array values with the upstream string-deserializer shape, selects exact Cookie then lowercase cookie, and always persists the caller's original JSON. The method now returns Unit and the frozen JVM ABI manifest is updated. Added a regression for raw JSON preservation, void return, and malformed JSON persistence. No Gradle compile/test/CI run; 1144–1149 remain unverified.

## 1148 — Match pinned JsSourceEngine.normalizeJsResult for dynamic headers (2026-12-14)

Pinned JsSourceEngine.normalizeJsResult unwraps Rhino Wrapper/Undefined results, returns strings directly, and serializes every Scriptable through Rhino NativeJSON.stringify (including arrays, getters and toJSON hooks), with Gson fallback. The prior 1145 serializer classified any Scriptable with numeric length as an array and used a manual object walk, so an ordinary object with a length property or a custom toJSON could diverge.

Dynamic header result normalization now uses NativeJSON.stringify in a fresh RhinoContext, restoring the prior allowScriptRun/coroutineContext/recursion state and carrying cancellation into getters/toJSON. The bounded fallback distinguishes NativeArray from ordinary Scriptable objects and retains depth/property/item limits. Added regressions for an object with numeric length plus toJSON and for top-level arrays. No Gradle compile/test/CI run; 1144–1148 remain unverified.

## 1147 — Match BaseSource default evalJS bindings for dynamic headers (2026-12-14)

Pinned BaseSource.configureScriptBindings() adds result = mutableMapOf<String, String>(), book = null, and chapter = null to each evalJS() call. The 1145 dynamic-header evaluator previously supplied only baseUrl = getKey(), so scripts relying on those standard bindings could diverge from upstream.

The Rhino header-script entry now supplies the empty string map plus null book/chapter values, while preserving baseUrl = source.getKey() and the already wired java/source/sourceApi/cookie/cache host objects. The bounded binding validator now accepts string maps for this typed internal binding. Added dynamicHeaderUsesBaseSourceDefaultEvalJsBindings covering the three defaults and source-key base URL. No Gradle compile/test/CI run; 1144–1147 remain unverified.

## 1146 — Wire CookieStore callbacks into login UI runtimes (2026-12-14)

Reviewing all `RhinoSourceScriptRuntime` production construction sites found that `BadcatReadingEngineFactory` injected source CookieJar callbacks, but `SourceCatalogActivity` and `SourceLoginUiV2Activity` only injected the cookie reader. Thus Login UI scripts invoking `source.putLoginHeader()` or `source.removeLoginHeader()` could fail on replacement or silently leave stale cookies on removal; `cookie.setCookie` was also unconnected in these login runtimes.

Both login UI construction sites now inject source-scoped CookieJar read/remove/set/replace callbacks. The runtime's default remove callback now throws when no CookieStore host is connected, matching the existing fail-closed default for cookie replacement instead of silently dropping the side effect. Added `loginHeaderRemovalFailsClosedWhenCookieStoreIsNotConnected`. No Gradle compile/test/CI run; 1144–1146 remain unverified. No workflow, APK, or second-layer validation was started.

## 1145 — BaseSource dynamic header JavaScript (2026-12-14)

Compared the exact pinned `BaseSource.getHeaderMap()` and `BaseSourceHeaderTest` at `330e606c4d57e08adc056ff8ab7a4132c784da9`. It recognizes whole-value `<js>…</js>` and `@js:…` wrappers case-insensitively, trims the extracted script, evaluates it through the source JS environment, parses the returned JSON map, inserts default User-Agent when absent, then conditionally merges saved login headers. Cancellation propagates; other evaluation/parse errors fall back to default headers.

Ordinary `SourceHttpGateway` requests now resolve source headers before request construction through the per-source Rhino runtime. Native JS object results are serialized as JSON; the header script receives `baseUrl = source.getKey()`. The resolved map is passed to `SourceRequestFactory`, preserving default-UA, same-site login-header, and URL-option-header ordering. Dynamic scripts fail closed when no script host is available; explicit `headerMapOverride` continues to bypass source headers.

Regression sources cover gateway header-map handoff, fail-closed behavior without a host, and real Rhino object serialization. Direct nested `java.ajax/java.get/connect` callbacks still bypass the ordinary gateway and do not evaluate dynamic source headers; they remain fail-closed for dynamic source headers and are not claimed complete. Non-cancellation header errors currently fall back to empty source headers/default UA; an AppLog-compatible diagnostic sink is not wired.

Code commit `11ada939eacc9050364dd8a7de6bc1d442183d07`; regex and `baseUrl` correction `539f14fc`; sourceApi alias and regression update are included in current main. No Gradle compile/test/CI run. 1144 and 1145 remain unverified.

## 1142 — Correct remaining Stage 1 regression expectations and fixtures (2026-12-14)

Run #468 on validation baseline `4a2a5863` executed 1153 integration-contract tests; five failed. The remaining failures were traced to test expectations/fixtures, not a confirmed production-code regression:

- NativeObject `{{empty-rule}}##old##new` has more than one SourceRule parameter after suffix parsing, so pinned shortcut dispatch returns the expanded `script` rule text without calling the property accessor. Expect `listOf("script")`; the property callback must not run when the replacement suffix creates the second parameter.
- The outer `@XPath:` selects XPath mode once; an inner `@XPath:` prefix remains literal XPath and must not trigger a second mode dispatch.
- OkHttp 5.4.0 removes cross-host `Authorization` but preserves the explicit `Cookie` header. Clear the process-wide in-memory CookieStore at test start to isolate the explicit header; assert it remains on the redirected request.
- Remove the duplicate `@text` suffix from the one-source content fixture.
- Match the chapter-specific `/chapter/?page=2` route before the broader TOC `/?page=2` route so the fixture returns chapter HTML rather than TOC HTML.

No production implementation changes were made in this correction. Stage 1 #468's Android debug companion #5975 failed at contract tests and skipped APK assembly. The user-authorized next commit will trigger the dedicated first-layer Stage 1 workflow; no APK build or second-layer acceptance is included.

## 1133 — Preserve nullable AnalyzeUrl key

Pinned `AnalyzeUrl.key` and `page` default to null. Book-detail, TOC pagination, and chapter-content requests in the upstream call sites do not supply these values; JS must not receive an empty key, book name, or pagination counter. The local gateway now preserves nullable key/page; TOC and chapter-content HTTP calls no longer inject the book name or pagination page into AnalyzeUrl. Parser-owned page and book-name context remains unchanged. Rhino binds null directly, and non-Rhino hosts that cannot represent null fail closed. Added detail, TOC, chapter URL and Rhino null-binding regressions. Key commits: `9e56cb80`, `9f9a631a`, `eeadc570`, `29e6fee9`, `62ab4389`, `ed9e26cd`, `f71edfb1`, `76d8c969`, `0caf715e`; supporting interface/adapter commits are also on main. No Gradle/tests/CI/APK run.

## 1136 — Preserve null for empty XPath SourceRule stages

Pinned AnalyzeByXPath.getElements("") returns null. The local getElement path previously wrapped the empty expression's XPath result as an empty node list, and the collection pipeline wrapped it as XPathNodes(emptyList()); both shapes allowed later JS stages to execute when upstream skips them after a null result. The getElement SourceRule dispatcher now returns null for an empty XPath expression. The collection pipeline now preserves a null intermediate and skips later selector/JS execution while still preparing later stages and applying @put first. The lower-level XPath node query API and getStringList empty-list behavior remain unchanged. Added regressions for getElement and collection execution, including later @put side effects. First-layer Stage 1 CI is triggered by this source/test commit; result pending.

## 1135 — Match AnalyzeUrl limiter admission for request-setup failures

Pinned ordinary text requests enter the source limiter before `executeStrRequest` constructs the HTTP request; type HTTP requests enter `getResponseAwait`'s limiter regardless of `skipRateLimit`. Query/form parameter-encoding errors occur during AnalyzeUrl initialization and fail before the limiter. Local `SourceRequestFactory.create()` could fail before the gateway acquired a slot, so normal-mode setup failures skipped admission; its previous `data:` prefix check also treated non-matching type Data URIs as bypasses. The gateway now applies upstream limiter admission to request-setup failures using the type/skip rules and the exact Base64 Data URI predicate; initialization-time parameter-encoding failures remain pre-limiter, and only matching type Base64 Data URIs bypass. Regression covers invalid headers, type HTTP with skip, non-matching type Data URI, type-null Data URI, valid type Data URI, and unsupported-charset initialization failure. Source commit `12051636`; test commits `17bd8daa` / `92631470`. No Gradle/tests/CI/APK run.

## 1134 — Correct AnalyzeUrl type HTTP source-limiter call-chain parity

Pinned `getStrResponseAwait(type != null)` returns `getByteArrayAwait()` before the ordinary text limiter, but the HTTP byte path calls `getResponseAwait()`, which unconditionally acquires the source limiter. `skipRateLimit` does not bypass that nested call. Base64 data URIs return before `getResponseAwait()` and remain unthrottled. Current main restores the correct condition: all non-data type HTTP requests are limited; ordinary text requests are limited only when `skipRateLimit=false`. Regression covers normal text default/skip, type HTTP default/skip, and Base64 data URI. Source/test commits `5e5d5624` / `0ad1f908`; no Gradle/tests/CI/APK run.

## 1132 — Preserve nullable AnalyzeUrl page and result bindings

Pinned `AnalyzeUrl.page` is `Int?` and defaults to null. `evalJS(jsStr, result = null)` binds the page and result values directly; `{{...}}` calls `evalJS` without a result argument, while `@js/<js>`, URL-option `js`, and `bodyJs` pass the current URL or response body. Local gateway code previously normalized an absent page to 1, stringified the page binding, and changed the `{{...}}` null result to an empty string. Added a typed `SourceScriptRuntime.evaluateAnalyzeUrl` boundary; the Rhino host now preserves Int/null page and null/string result values; all URL script phases pass nullable page through, and `{{...}}` binds null result. Non-Rhino hosts that cannot represent null fail closed. Added gateway coverage for all four script entry points, Rhino null/numeric binding tests, and a default-page-null regression. Key commits: `e1d99967`, `5b5351cb`, `dad98125`, `f9e8ad63`, `03efba39` (supporting interface, adapter, template, and test commits are also on main). No Gradle/tests/CI/APK run.

## 1131 — Initial type HTTP limiter audit was incomplete (corrected in 1134)

The initial review stopped at `getStrResponseAwait()` and missed the nested HTTP byte path: `getByteArrayAwait()` calls `getResponseAwait()`, which unconditionally acquires the source limiter. Therefore HTTP type requests remain limited even when `skipRateLimit=true`; only Base64 data URIs return before `getResponseAwait()` and bypass the limiter. The 1131 conclusion was corrected in 1134; see the 1134 entry for the authoritative call-chain and regression.

## 1130 — Correct false-positive XPath null audit for non-element JXNode payloads

- Compared the complete pinned `AnalyzeByXPath.parse(Any)` call path: a non-element `JXNode` is converted with `toString()` and reparsed as a `JXDocument`; it is not retained as the active `JXNode` passed to `getResult()` / `JXNode.sel()`. The 1129 null assertion therefore described an unreachable state in the public evaluator path.
- Reverted the nullable-selection production change and corrected the regression to assert upstream behavior: the stringified text payload produces an empty scalar result for `//p`, while the list result is empty. The element-backed JXNode native-context regression remains intact.
- Revert commit `8ee3047`; corrected test commit `0ce038b`. No Gradle/tests/CI/APK run; first-layer validation remains pending.

## 1128 — Preserve Android Base64.DEFAULT padding positions (validation pending)

- Rechecked the Android Open Source Project Base64 decoder state machine. It processes the original input stream: '=' is valid only after two or three alphabet symbols in the current tuple; after padding, only non-alphabet bytes may be skipped. The previous local implementation filtered first and then counted '=' characters, losing their original positions and accepting malformed forms such as `Y=Q=` and `=YQ=`.
- Replaced filter-then-count with a stateful scan that preserves the Android DEFAULT decoder's padding-position rules, then delegates decoded output to the JVM Base64 decoder. Added regressions for misplaced padding, data after terminal padding, incomplete padding, and ignored non-alphabet bytes after terminal padding.
- Source commit `517ddec`; test commit `6c2946a`. No Gradle/tests/CI/APK run; current-main first-layer validation remains pending.

## 1127 — Correct AnalyzeUrl data URI predicate to the actual upstream call chain (validation pending)

- Re-read pinned `AnalyzeUrl.getByteArrayIfDataUri()`: it checks `urlNoQuery.startsWith("data:")` and then calls `AppPattern.dataUriRegex.find(urlNoQuery)`. `StringExtensions.isDataUrl()` separately uses `matches()`, but it is not the predicate used by this AnalyzeUrl execution path. The 1125 change incorrectly transferred that unrelated helper's whole-input semantics into `SourceRequestFactory`, rejecting a data URI that upstream captures up to the LF. Restored `LegadoBase64DataUri.isBase64()` to `find(...) != null` and changed the real-LF regression to expect prefix capture; the decode regression already asserts the captured first payload decodes. Source/test commits: `1e2ead5` / `4dec659`; test-name clarification: `93fb918`. No Gradle/tests/CI/APK run.

## 1126 — Correct the data URI regression fixture to contain a real LF (validation pending)

- The test literal was changed from two literal characters (backslash + `n`) to Kotlin `\\n`, producing a runtime LF. 1127 then corrected the asserted behavior against AnalyzeUrl's actual `Regex.find()` call path. Test-only commit `d0fa685`; no Gradle/tests/CI/APK run.

## 1125 — AnalyzeUrl data URI whole-string matching (incorrect; superseded by 1127)

- This change incorrectly applied the separate `StringExtensions.isDataUrl().matches()` helper to AnalyzeUrl's data-URI fast path. `AnalyzeUrl.getByteArrayIfDataUri()` actually calls `AppPattern.dataUriRegex.find()`; 1127 restored that behavior. Do not treat 1125 as a valid upstream-parity fix.

## 1124 — AnalyzeUrl Android Base64.DEFAULT explicit padding parity correction (validation pending)

- Fixed `LegadoBase64DataUri.decode()` accepting two explicit padding characters after a complete four-character Base64 tuple (for example `AAAA==`). Pinned Android `Base64.DEFAULT` decoder enters state 0 after a complete tuple and rejects `=` there; only optional padding at the valid two-/three-symbol tail positions is accepted.
- Added regression assertions for `AAAA==` and `YWJj==` while preserving valid `YQ==`, omitted padding, and ignored non-alphabet input behavior. Source/test commits: `b30f14d` and `f34f8e0`. No Gradle/tests/CI/APK run; current-main validation remains pending.

## 1123 — CSS SourceDocument collection entrypoint uses upstream XML/HTML parser (validation pending)

- Fixed `CssRuleEvaluator.evaluateElementNodes(SourceDocument)` to use the same `parsePayloadRoot(document.body)` path as typed payload parsing instead of `Jsoup.parse(body, url)` with the default HTML parser. This matches pinned `AnalyzeByJSoup.parse(Any)`: XML declarations retain case-sensitive element names through the XML parser; ordinary HTML uses the pinned `SourceHtmlParser` self-closing TagSet and no injected base URI.
- Extended the XML regression to use `<Catalog><Book>` and assert case-preserving tag names through both scalar and collection entrypoints. No Gradle/tests/CI/APK run; current-main validation remains pending.

## 1122 — AnalyzeByJSoup typed payload and XML/HTML parse parity audit (static; validation pending)

- Compared pinned `AnalyzeByJSoup.parse(Any)` and `SourceHtmlParser.parseSourceHtml` with local CSS payload entry points. Native Jsoup Element and element-backed JXNode are retained; other payloads stringify then parse; XML declarations use the XML parser and ordinary HTML uses the pinned self-closing-tag TagSet. No new mismatch found.
- Existing `CssRuleEvaluatorTest` covers XML parsing, native Element/JXNode identity, and other-object string parsing. Added exclusion `EX-RULE-04` to prevent duplicate audits. Static review only; no Gradle/tests/CI/APK run.

## 1121 — AnalyzeUrl parameter encoding and Regex SourceRule parity audit (static; validation pending)

- Compared pinned `AnalyzeUrl.encodeParams`, `NetworkUtils.encodedQuery/encodedForm`, and `EncoderUtils.escape` with `LegadoUrlParameterEncoder`: query/form safe-character sets, valid percent escapes, first-equals and ampersand splitting, UTF-8/explicit charset handling, legacy escape mode, empty segments, query/fragment ordering, and POST body-shape gates show no new mismatch. Existing `LegadoUrlParameterEncoderTest` covers these boundaries.
- Compared pinned `AnalyzeByRegex.getElement/getElements` and `AnalyzeRule.replaceRegex` with `LegadoRegexElementEvaluator`: intermediate full-match concatenation, scalar first-match/capture behavior, collection row/null-capture behavior, SourceRule no-cap execution, and replacement fallback semantics show no new mismatch. Existing `LegadoRegexElementEvaluatorTest` covers these boundaries.
- Added `EX-URL-04` and `EX-REGEX-01` to the Phase 2 exclusions index to prevent repeated audits. Static review only; no Gradle/tests/CI/APK run. First-layer validation remains pending.

## 1120 — HTTPS CONNECT fixture emits a valid CRLF response (validation pending)

- Corrected the 1119 test fixture's response literal from double-escaped backslash text to actual HTTP CRLF bytes (`\\r\\n`). The proxy now sends a syntactically valid `200 Connection Established` before closing the socket and causing the expected TLS-handshake failure.
- Test-fixture-only correction; no production change and no Gradle/test/CI run. Current-main validation remains pending.
## 1119 — HTTPS CONNECT proxy authentication uses preemptive credentials (validation pending)

- OkHttp's proxy authenticator contract invokes proxyAuthenticator with a synthetic 407 challenge (Proxy-Authenticate: OkHttp-Preemptive) before an HTTPS CONNECT. The local authenticator sees the first unauthenticated challenge and attaches Proxy-Authorization to the first CONNECT; a real rejected challenge after credentials are present is not retried.
- The 1118 fixture still expected an unauthenticated first CONNECT followed by a second authenticated CONNECT. That expectation contradicted OkHttp's preemptive HTTPS proxy-auth contract. The regression now expects Basic credentials on the first CONNECT, returns 200 Connection Established, and then lets the deliberately closed fixture cause TLS setup to fail; the test asserts the CONNECT credentials directly.
- Test fixture only; no production change, Gradle/test/CI run, or workflow change. Current-main validation remains pending. 1118's persistent-retry fixture expectation is superseded.
## 1117 — XPath native scalar tests use supported JsoupXpath expressions

- Run #459 logs plus the pinned JsoupXpath 2.5.3 `Scanner` registry show that `boolean()` and `string()` are not registered functions in the exact upstream dependency. Three native-value tests had used those unsupported functions, so their failures did not demonstrate a local XPath collection defect.
- Replaced those test expressions with supported XPath expressions that still yield native scalar types: `1=1` for Boolean and the XPath string literal `'Alpha'` for String. `count()` remains the supported Number case. No production XPath behavior was changed.
- The fourth historical failure used a repeated `@xpath:` mode prefix on the second `||` branch; the test now uses a raw XPath branch because the outer SourceRule selects the mode once. All four historical failures are explained as test-contract mismatches; current-main validation remains pending. No Gradle/tests/CI were run; current-main verification remains pending.

## 2026-12-14 Stage 1 compile blocker 修复（1114）

Run #457/#458 均在旧 HEAD `aaab8fa3d71569fc24c73a8e309c249ea8839c01` 的 `:integration-contract:compileKotlin` 失败。CSS evaluator 的 `runCatching` lambda 将裸 `emptyList()` 与 `EngineResult.Success(values)` 混合，导致返回类型推断错误；现将提前返回改为 `EngineResult.Success(emptyList())`。`LegadoUrlResolver` 中两份同签名 `scalarString(JsonElement)` 冲突：保留与固定上游 `StringJsonDeserializer` 一致的 helper（primitive 使用 `asString`，object/array 使用紧凑 JSON，null 保持 null），删除只接受 string/number 的窄化重复版本。扩展 UrlOption 回归测试，覆盖 Boolean primitive 字符串化。

这是针对编译阻塞的最小修复，没有修改 workflow。源码和回归测试已更新；没有运行 Gradle、单元测试、CI 或 APK 构建。Run #457/#458 的后续步骤因前置编译失败而 skipped；修复后仍须由用户在专用 Stage 1 workflow 手动启动并检查全流程结果。

## 2026-12-13 第二阶段 HTTP redirect Cookie / proxy CONNECT / gzip cancellation 静态复核（1113）

按固定上游复核当前 main 的三个历史待验证边界。`OkHttpSourceRequestClient` network interceptor 在每个 network exchange 保存带 CookieJar marker 的 response cookies，并在 redirect follow-up 时重新按目标 URL 加载 Cookie；HTTP proxy authenticator 使用 `consecutiveProxyChallengeCount()` 与 `shouldRetryLegadoProxyAuthentication()` 限制 407 Basic 重试；响应 body 在可取消的 OkHttp call 内完整读取，`byteStream().use` 关闭响应流，取消路径保留 `CancellationException`。对应专项回归源码已存在：`redirectResponseCookieIsSavedBeforeFollowingSameDomainRedirect`、`authenticatedHttpProxyPreemptivelySendsBasicCredentialsOnHttpsConnect`、`cancellationDuringTransparentGzipReadClosesDecompressorAndResponseBody`。静态复核未发现新的生产代码差异；没有运行 Gradle/测试/CI，不能宣称这些用例通过。

同时纠正 `docs/audits/legado-runtime-poc3-service-contract-map.md` 中过时的 SSL redirect 差异说明：当前 main 的基础客户端默认启用 `followRedirects(true)` 与 `followSslRedirects(true)`，每请求的 `followRedirects` 会同步切换两者，符合固定上游。文档已修正。第一层验证仍待可用的 workflow_dispatch 启动路径；不运行 APK 构建、不修改 workflow。

## 2026-12-13 第二阶段 URL canonicalization 与 TOC credential URL parity（1106）

SourceRequestFactory 先用 OkHttp HttpUrl 作为 transport capability gate。对普通 URL，将解析后的 HttpUrl.toString() 存入 SourceHttpRequest，恢复大写 scheme 与多余 authority slash 的上游规范化；含 legacy %uXXXX 的 URL 保留 preparedUrl 原文，交给后续 Request.Builder 按上游方式 canonicalize，避免破坏 escape charset 语义。已有 escape charset 回归保持原样，扩展 uppercase scheme 与 malformed-but-OkHttp-normalizable authority 断言。

固定上游 NetworkUtils.getAbsoluteURL(baseURL, relativePath) 使用 java.net.URL(base, relativePath)，absolute URL（含 user-info）保留原样；javascript: 返回空字符串，data: 保留，relative/protocol-relative URL 按 Java URL 解析。当前 WebUrlResolver 已按此语义实现；TOC nextTocUrl 回归预期改为保留 user:pass user-info，并清理 TOC/BookInfo 错误提示中与上游不符的 credential-free HTTP(S) 限制描述。

未运行 Gradle/单元测试/CI/APK。Run #456 的 SourceRequestFactory URL normalization 与 TOC credential URL 失败属于旧 HEAD 的历史线索；1106 已修正代码/测试预期，仍需第一层当前 HEAD 验证。HTTP proxy CONNECT、redirect Cookie header 与 gzip cancellation 继续等待获准验证，不宣告通过。

## 2026-12-13 第二阶段 WebUrlResolver 非 HTTP scheme canonicalization（1108）

固定上游 `NetworkUtils.getAbsoluteURL(URL, relativePath)`：HTTP(S) 绝对 URL 与 Base64 data URL 有提前返回；其他 scheme 仍交给 `java.net.URL(baseURL, relativePath)` 解析。此前本地额外对任何 `URL(relativePath)` 可解析的 scheme 提前返回，导致 `file:///etc/passwd` 保持三斜杠，而上游会规范化为 `file:/etc/passwd`。现移除非 HTTP scheme 的提前返回，并更新 file URL 回归。

未运行 Gradle、单元测试、CI 或 APK 构建；用户已授权第一层专用验证，但当前会话无 workflow_dispatch 操作和本地 Gradle checkout，验证仍待启动；新增回归源码不代表通过。

## 2026-12-13 第二阶段 SourceRule href/src 原始属性与 TOC URL 语义补齐（1107）

固定上游 `AnalyzeByJSoup.getResultLast()` 对最终 token 的处理：无论是默认 SourceRule 的 `selector@href/src`，还是显式 `@CSS:` 路径，href/src 都走普通属性读取，返回 HTML 中的原始属性值；不调用 JSoup absUrl。此前 1105 已修正无 selector stage 的 root leaf，但链式/显式 CSS suffix 仍沿用本地 HREF/SRC URL 绝对化分支。现 SourceRule semantics 下将 HREF/SRC suffix 统一映射为 ATTRIBUTE；非 SourceRule CSS API 的 URL 解析行为保持不变。新增默认链式、嵌套链式与显式 `@CSS:` 回归。

1106 的 TOC URL 修复仍按固定上游 `NetworkUtils.getAbsoluteURL` 保留 credential-bearing URL；进一步清理残留的 “credential-free HTTP(S)” 错误提示，并补充 credential-bearing chapter URL 回归。另为 type 二进制响应增加 HTTP redirect 回归，锁定 synthetic StrResponse 使用原始 AnalyzeUrl URL，而不是 redirect target。

未运行 Gradle、单元测试、CI 或 APK 构建；新增回归源码不代表通过。DNS IPv4-mapped IPv6 继续按此前决定暂缓。HTTP redirect Cookie header、代理 CONNECT 与 gzip cancellation 的历史失败项仍未声明通过，等待第一层当前 HEAD 验证。

## 2026-12-13 第二阶段 URL canonicalization 与 TOC credential URL parity（1106）

普通 prepared URL 在 OkHttp HttpUrl 校验后保存其规范化结果，匹配 Request.Builder 对大写 scheme 与额外 authority slash 的行为；含历史 `%uXXXX` escape 的 URL 保留原文，避免破坏 AnalyzeUrl escape charset 路径。固定上游 `NetworkUtils.getAbsoluteURL` 保留 credential-bearing absolute URL；修正 next-page URL 回归预期。未运行 Gradle/测试/CI。

## 2026-12-13 第二阶段 CSS 根节点、Source header strictness 与 type 响应元数据纠正（1105）

固定上游 AnalyzeByJSoup.getResultList() 的 Elements 初始值为当前根元素；RuleAnalyzer.trim() 后，只有最后 token 之前的 @ 分段才调用 ElementsSingle.getElementsSingle()。因此无中间 selector stage 的普通 SourceRule（包括 @href）直接对根元素执行 getResultLast()：text / textNodes / ownText / html / all 是精确匹配的特殊模式，其余 token（包括 href、src、大写/带尾空白 token）均作为根元素属性名读取。此前 1086 将 @href 当成 <href> selector 的结论错误；1090 的特殊模式识别保留，但测试对象/上下文错误。若中间 selector stage 返回空 Elements，上游在调用 getResultLast() 前直接返回 null/empty；默认 div.missing@all 不应产生 [""]。显式 @CSS: 分支仍独立，.missing@all 的空 HTML 项保留。

本地 CssRuleEvaluator 现区分默认 SourceRule root leaf 与 selector suffix：无 suffix 时在 root 上执行精确特殊模式或普通属性读取；href/src root leaf 不进行 URL 绝对化；链式规则中间结果为空时提前返回空列表。修正 @text / @all / @TEXT / @href、无 suffix root attr、默认空中间结果测试；保留显式 @CSS: 空项和 1091 尾空白/大小写规则。

固定上游 BaseSource.getHeaderMap() 使用默认 GSON（LEGACY_STRICT）及 StringJsonDeserializer。本地 SourceRequestFactory.parseHeaders() 现复用 LegadoGsonCompatibility 的同一 Gson typed Map parser；单引号、未加引号 key、注释等 fully-lenient-only 语法失败时回退空 header map，保留默认 User-Agent 注入；合法 primitive、null、object、array 值按上游字符串化。

固定上游 AnalyzeUrl.getStrResponseAwait(type != null) 返回 StrResponse(url, hex)，因此 HTTP 二进制响应对 JS 暴露合成的 200/OK、原 AnalyzeUrl URL、空 headers、null contentType；原始响应字节仍保留在内部 bodyBytes，但原 HTTP status、redirect URL、headers 不进入 StrResponse。当前 OkHttp type 路径现按此构造合成元数据；data URI 路径同样不暴露 MIME contentType。

新增/修正回归源码。未运行 Gradle、单元测试、CI 或 APK 构建；不得将测试源码视为通过。DNS IPv4-mapped IPv6 继续按此前决定暂缓。Run #456 的 45 项失败来自 7cd507d（当前 main 已领先 330 个提交），不作为当前 HEAD 的失败清单；代理/重定向/Cancellation 等历史失败未在本条中宣告通过，等待获准的第一层验证以当前 HEAD 复核。
## 2026-12-13 第二阶段 AnalyzeUrl dnsIp/resolveIp 重复字段顺序（1104）

固定上游 UrlOption 将 dnsIp 与 resolveIp 声明为同一属性的主名称和 alternate。直接反序列化时 Gson 按原始 JSON token 顺序逐次赋值，因此交错重复字段以最后一次出现的值为准。本地此前先转为 JsonObject，重复键折叠后无法恢复交错顺序，随后按 entrySet 顺序选别名会产生差异。

现保留 STRICT → LEGACY_STRICT 的完整对象语法校验与 Long 字段校验；在已确定采用的同一 Gson strictness 下，另用 JsonReader 顺序读取顶层字段，记录最后一次 dnsIp / resolveIp 的值，再按现有 String 转换规则投影。嵌套对象中的同名字段不会参与；最后出现的 null 会清空前值。新增两种交错重复顺序、末尾 null、嵌套字段隔离回归源码。

未运行 Gradle/测试/CI；新增回归源码不代表通过。第二阶段剩余差异审计尚未完成，第一层验证仍暂缓。

## 2026-12-13 第二阶段 WebJS JSON 解码上游 Gson 语义（1103）

固定上游 AnalyzeRule：
- getElements 对 WebJS 结果调用 GSON.fromJsonArray<Map<String, Any?>>()；该 helper 使用默认 GSON（LEGACY_STRICT），任何 null 数组项都会使整个解析失败并返回 null，最终 collection 为空，不会保留其余非 null 项继续运行。
- getElement 调用 GSON.fromJsonObject<Map<String, Any?>>()，使用带 MapDeserializerDoubleAsIntFix 的参数化 Map adapter；整数型小数（例如 1.0）按上游特殊规则转成 Long，并返回 Gson LinkedTreeMap，保留后续 AnalyzeRule fast-path 所依赖的运行时类型。
- getStringList 调用 GSON.fromJsonArray<String>()；StringJsonDeserializer 将 primitive 转成字符串、object/array 转成紧凑 JSON 文本；null 数组项或不合法 JSON 使解析失败，回退原始 WebJS 字符串。

此前本地 WebJS 解码使用 JsonParser.parseString()（fully LENIENT），集合路径保留 null 项后再过滤，Map 数值默认 Double，String 数组对 object/array 直接拒绝。现增加共享固定上游 Gson 兼容解码器，分别用于三个入口；新增 null-entry、fully-lenient-only JSON、Map 数值类型及 StringJsonDeserializer 回归源码。另纠正 collection pipeline 注释：getElements 不调用 makeUpRule，但 getElement 会调用。

未运行 Gradle/测试/CI；新增回归源码不代表通过。此修正只覆盖 contract 执行路径，不代表 WebView/Android 生产宿主已接通。

## 2026-12-13 第二阶段 AnalyzeUrl headers JSON-string strictness（1102）

固定上游 `AnalyzeUrl.UrlOption.getHeaderMap()`：headers 字段若为 Map，直接返回；若为 String，则通过默认 `GSON.fromJsonObject<Map<String, Any>>()` 解析。该 GSON 使用 Gson 默认 LEGACY_STRICT，并注册 `MapDeserializerDoubleAsIntFix`。本地此前对字符串调用 `JsonParser.parseString()`，Gson 2.14 会强制 fully LENIENT，因此额外接受注释、单引号和未加引号字段名。

现将字符串分支改为 `legacyOptionsGson.fromJson(..., JsonObject::class.java)`，随后仍使用既有 `legadoUrlOptionValue` 保留整数/小数映射；直接 JSON object 继续走独立 LONG_OR_DOUBLE 路径。新增有效 JSON 字符串 map、单引号、注释、未加引号 key 回归源码。生产代码与测试源码已更新；未运行 Gradle/测试/CI，不能视为验证通过。

## 2026-12-13 第二阶段纠正 AnalyzeRule / AnalyzeUrl 变量 owner 混淆（1101）

复核固定上游 AnalyzeRule.kt 的实际实现后，发现 1098 登记及 LegadoSourceRuleContext KDoc 把 AnalyzeUrl.extraParams 错套到了 AnalyzeRule：
- AnalyzeRule.get()：先查实例 localBindings；再处理 bookName（book 为 BaseBook 时）与 title（chapter 存在时）特殊值；随后依次取 chapter、book、ruleData、source 的非空变量；均无值返回空字符串。这里没有 extraParams。
- AnalyzeRule.put()：按 chapter → book → ruleData → source 顺序使用 Elvis owner 链，第一个存在的 owner 写入后停止；保留空字符串写入。
- AnalyzeUrl.get() 才先查 extraParams，并且它的 put owner 链也与 AnalyzeRule 不同。

现修正 LegadoSourceRuleContext 的 host contract KDoc，并更正 quick-start 与 1098 历史登记。没有实现 Android host；现有抽象 callback 没有独立 owner 实现，因此不虚构行为测试，也未运行 Gradle/测试/CI。第三阶段 host ABI 接线仍未完成。

## 2026-12-13 第二阶段纠正 1097 的 LEGACY_STRICT 回归预期（1100）

复核 Gson 2.14 JsonReader：`LEGACY_STRICT` 只允许有限旧格式例外，不等同 `LENIENT`；单引号与未加引号字段名会触发 `checkLenient()` 并被拒绝。1097 原回归输入 `@put:{page:2, token:'abc', ...}` 不符合固定上游 GSONStrict → GSON（LEGACY_STRICT）行为，测试预期错误，生产解析代码的两阶段配置无需改变。

现将有效 fallback 用例改为 JSON 双引号字段 + 大写 `TRUE`（STRICT 失败、LEGACY_STRICT 接受），并新增单引号/未加引号字段被拒绝且 @put 块仍按上游移除的回归源码。未运行 Gradle/测试/CI；测试源码不代表通过。

## 2026-12-13 第二阶段 AnalyzeUrl URL-option Gson strictness（1099）

固定上游 AnalyzeUrl.analyzeUrl() 先使用 GSONStrict 解析 UrlOption，失败后使用应用默认 GSON（LEGACY_STRICT）重试。Gson 2.14 的 JsonParser.parseString() 明确切换到 LENIENT，因此本地原实现会接受上游拒绝的注释、未加引号 key、单引号等语法；额外的单引号转换也扩大了接受范围。

现将 URL-option 解析改为 STRICT → LEGACY_STRICT 两阶段 Gson，删除单引号专用预处理；新增严格失败后 legacy fallback、以及单引号/注释/未加引号 key 应被拒绝的回归源码。此修正收窄到固定上游的解析范围。未运行 Gradle/测试/CI；回归源码不代表通过。


## 2026-12-13 第二阶段 SourceRule @put 非规范 JSON 回退（1097）

固定上游 splitPutRule 对每个 @put:{...} 块先执行 GSONStrict.fromJsonObject<Map<String, String>>()，严格解析失败后再以应用默认 GSON（LEGACY_STRICT）重试。StringJsonDeserializer 对 primitive 使用 asString，对 object/array 使用紧凑 JSON 文本，null 最终经 getString(null) 写为空字符串。LEGACY_STRICT 不是 fully LENIENT；单引号和未加引号字段名仍会被拒绝。

本地已增加严格 Gson 与 LEGACY_STRICT Gson 两阶段解析，复用等价字符串值转换；无效块仍按上游移除且不写入变量。原 1097 回归源码误用未加引号 key/单引号并期待解析成功，现于 1100 更正为 STRICT 失败后 LEGACY_STRICT 接受大写 TRUE，并新增拒绝 fully-lenient-only 语法回归。1097 生产提交 2a210b07d8a6cb1e4cde47670550c3652237aae1。未运行 Gradle、测试、CI；回归源码不代表通过。
## 2026-12-13 第二阶段 NativeObject JSONPath getString / getStringList 契约分离（1095）

**1095（NativeObject JSONPath getString / getStringList 分离契约）：** 固定上游 AnalyzeByJSonPath.getString() 与 getStringList() 使用不同入口：scalar 仅组合 &&/||，List 结果换行连接，其他值（含 null）调用 toString()；list 组合 &&/||/%%，List 元素逐项字符串化，标量（含 null）成为单元素列表；两者读取异常分别回退空文本/空列表。当前 NativeObjectPayload 增加分离的 typed host callbacks；旧 raw callback 仅保留单一路径转换，遇到组合/内嵌规则且无 typed callback 时 fail-closed，避免伪装成完整上游行为。scalar/list 分别调用对应 callback，replacement 仍由既有 SourceRule 层执行。修正 JSONPath null/List/标量及异常回归预期，新增 typed callback 分流与错误回退测试。JS、属性访问、LinkedTreeMap 与 collection raw/final pipeline 未改。尚无 Android 生产 Rhino host 调用点接入这两个 typed callbacks；新增测试源码未执行。未运行 Gradle/测试/CI，未构建 APK；所有提交带 [skip ci]。

## 2026-12-13 第二阶段 AnalyzeUrl useWebView 调用参数语义（1094）

固定上游 AnalyzeUrl.getStrResponseAwait() 的 useWebView 参数默认 true；只有 URL-option this.useWebView 与调用参数 useWebView 同时为 true，普通文本请求才进入 WebView。若调用参数为 false，即使 URL-option webView=true，也应走普通 HTTP；type != null 仍在 WebView 判断前走二进制快速路径。

当前本地 SourceRequestFactory.create(source, resolved) 只看 resolved.webView，无法表达上游调用方关闭 WebView 的语义。现为 resolved overload 增加末尾默认参数 useWebView=true，以 resolved.webView && useWebView 决定有效 WebView 门禁；SourceHttpGateway.execute() 增加同名末尾默认参数并透传。嵌套 LegadoJavaAjaxRequestAdapter.prepare() 不传参，继续保持默认 true；字符串 URL overload 不受影响。

新增回归源码覆盖 factory 显式 false 与默认 fail-closed，以及 gateway GET/POST、POST body/headers、普通 HTTP bodyJs 执行。普通 HTTP 分支不执行 WebView 专属 webJs；二进制旁路保持原样。未运行 Gradle/测试/CI，测试源码不代表通过。提交带 [skip ci]。

## 2026-12-13 第二阶段 AnalyzeUrl URI 预编码与最终 query suffix 一致性（1059）

**1059（first-question-mark query suffix across URL resolution, URL js and transport）：**
- 1058 已修正最终请求编码器，但 `LegadoUrlResolver.encodeQueryForUri()` 仍先按 `#` 截断，`restoreRawQueryForScript()` 也只恢复 fragment 前 query。对 `?q=中文#chapter`，中间 URI 会变成 `q=%E4...#chapter`；最终编码器看到 `#` 后不能将整段判为已编码，进而把 `%` 再编码成 `%25`。URL-option JS 输入也丢失 `#chapter`。
- 现两处统一为 pinned AnalyzeUrl 的 first-`?` 规则：整个后缀（包含其后的 `#` 文本）作为 query 编码；URL-option JS 收到完整原始后缀；显式空 `?` 不被预编码阶段丢弃。query 位于 fragment 后时仍保留给 1058 最终请求阶段按 first-`?` 重排。
- 新增 resolver 回归：query-before-fragment 原始/编码 URL、query-after-fragment 原始/中间 URL、空 query marker；新增 gateway 端到端回归：URL-option JS 输入保持原始后缀，最终 transport 只编码一次，且空 `?` 保留。
- 生产提交：`9d182fb0388d2d15e5e67cdb3f70aacd70625e70`；resolver 测试：`a1838885ebfa14dbb4ae2ce178f468428a09905f`；gateway 测试：`11a9bbe65433147a83cdb04c9ad01b720200a096`。
- GitHub 文件回读完成；未运行 Gradle/测试/CI，测试源码不代表验证通过。

## 2026-12-13 第二阶段 AnalyzeUrl GET/HEAD query 与 fragment 分割顺序（1058）

**1058（AnalyzeUrl first-question-mark query extraction）：**
- 固定上游 `AnalyzeUrl.analyzeUrl()` 对非 POST 请求仅查找第一个 `?`，将 `url.substring(pos + 1)` 全部交给 `analyzeQuery()`，并把 `url.substring(0, pos)` 保存为 `urlNoQuery`；不先排除 `#fragment`。随后 OkHttp `get(urlNoQuery, encodedQuery)` 调用 `HttpUrl.Builder.encodedQuery()`，会把 query 安装在 fragment 前。
- 因此 `...?q=中文#chapter` 会把 `#chapter` 当作 query 文本编码为 `%23chapter`；`...#chapter?q=中文` 会将 query 放到 fragment 前；空 `?` 仍保留。本地此前先按 `#` 截断，偏离上述顺序。
- 现修正 `LegadoUrlParameterEncoder.prepareRequest()`：按首个 `?` 提取全部后缀，再把 prefix 中已有 fragment 拆出并放回 query 后；新增 query-before-fragment、query-after-fragment、empty-query-marker 三项回归源码。
- 生产提交：`bd73657645cba3b3bfb6d26e13c86f916427fabb`；测试提交：`491928b65134c69abd3468aeea54b2883ba5423d`；HEAD 同分支回归扩展：`eb9870c358f6c646663eace11d9a722ec4053b9e`。
- GitHub 文件回读完成；未运行 Gradle/测试/CI，测试源码不代表验证通过。

## 2026-12-13 第二阶段 AnalyzeUrl URL-option headers 数值反序列化分支（1057）

**1057（URL-option headers direct-object vs JSON-string numeric coercion）：**
- 固定上游 `UrlOption.headers` 是 `Any?`。直接 JSON object 通过 Gson `ObjectTypeAdapter` / `LONG_OR_DOUBLE`，`3.0` 保留为 Double，header 值文本为 `3.0`；headers 若为 JSON 字符串，`getHeaderMap()` 重新解析为 `Map<String, Any>`，命中注册的 `MapDeserializerDoubleAsIntFix`，`3.0` 转为 Long，header 值文本为 `3`。
- 本地此前对两种形态统一使用 `legadoUrlOptionValue()`，会错误地把直接对象的 `3.0` 改为 `3`。现按来源形态分流：直接对象走 `gsonAnyValue()`，JSON 字符串走 Map adapter 投影。
- 新增 `directHeaderObjectsAndJsonStringHeadersKeepDistinctUpstreamNumberCoercion` 回归源码，覆盖 `3.0` 与整数 `3` 两种值。
- 生产提交：`eab9e6af3fd4f80165243ec4555d944931813a85`；测试提交：`e2b989552f5805061690b700307033a3452146ff`；测试 fixture 转义修正：`cb1ab243d0b218e196cc0d34f0e7a88897c61966`。
- GitHub 文件回读完成；未运行 Gradle/测试/CI，测试源码不代表验证通过。

## 2026-12-13 第二阶段 AnalyzeUrl POST body JSON/XML 识别边界（1056）

**1056（POST body JSON/XML shape detection）：**
- 固定上游 `String.isJson()` 只对 trim 后文本检查 `{...}` 或 `[...]` 的首尾字符，不尝试 JSON 解析；`String.isXml()` 检查 trim 后文本同时以 `<` 开头、`>` 结尾。
- 本地 `LegadoUrlParameterEncoder.prepareRequest()` 此前使用 Gson 严格解析 JSON，且 XML 只检查 `trimStart().startsWith("<")`。因此 `{not-valid-json}` / `[not-valid-json]` 会被错误转为表单字段，`<query>unfinished` 会被错误当作 XML 原样发送；两者均偏离上游。
- 现改为固定上游的首尾形状判断。新增 malformed JSON object/array、未闭合 XML 应表单编码、完整 XML 不编码的回归源码。
- 生产提交：`83eb6f60954a786f81e6051a8fc82b03be6a65be`；测试提交：`a5bd660c3a282527727aab514208cb697ed3caf9`。
- 修改文件已从 GitHub 回读；提交使用 `[skip ci]`。未运行 Gradle/测试/CI，回归源码尚未执行，不代表通过。

## 2026-12-13 第二阶段 AnalyzeUrl 内嵌模板与 AnalyzeRule 变量边界（1055）

**1055（AnalyzeUrl `{{...}}` 与 parser-owned AnalyzeRule 模板分流）：**
- 固定上游 `AnalyzeUrl.initUrl()` 顺序为 `analyzeJs()` → `replaceKeyPageJs()` → `analyzeUrl()`；`replaceKeyPageJs()` 对每个 `{{...}}` 直接执行 `evalJS(it)`，不按首字符 `@` 改派 CSS/XPath/JSONPath 等 AnalyzeRule selector。
- URL-option 处理也不执行 AnalyzeRule 的 `@get:{...}` / `@put:{...}` 持久变量指令。它们属于 parser-owned SourceRule 语义，不应在 AnalyzeUrl URL 字符串阶段被额外展开。
- 本地此前共用 parser 模板执行路径：leading-@ 表达式会走 `evaluateRule()`，URL 字符串里的 @get/@put 也会被读取/写入。现增加显式 `analyzeUrlMode`，URL 的 `{{...}}` 一律交给 JavaScript evaluator，并跳过持久变量展开；gateway 只有在存在 `{{` 时才进入该模板阶段。parser-owned 模板保持原有 selector、JSONPath 与 @get/@put 行为。
- 回归源码：新增模板 helper AnalyzeUrl 模式测试；新增 gateway leading-@ 表达式调用 JS evaluator 测试，以及 URL 阶段不读取/写入 @get/@put、按普通 URL 字符编码保留其文本的测试。
- 生产提交：`448e65c8`、`4aef75a7`、`7885908b`、`5b3192cc`、`2c9cc153`；测试提交：`1bb706f5`、`0a3046a3`。
- 固定上游源码、调用链与 GitHub 文件回读完成；**未运行 Gradle/测试/CI**，回归源码尚未执行，不代表通过。未修改 workflow、未启动/取消 CI、未构建 APK、未使用服务器；原版 APK/数据只读。

## 2026-12-13 第二阶段 AnalyzeUrl method/retry 默认值合同复核（1054）

- **1054（AnalyzeUrl method/retry 默认值与旧合同记录复核）：** 对照当前 `main` 的 `LegadoUrlResolver`、`SourceRequestFactory`、`SourceHttpRequest` 与 `OkHttpSourceRequestClient`，确认普通请求仅 POST→POST、HEAD→HEAD、其余方法→GET；binary `type` 请求的 HEAD→GET；`retryCount` 默认 0，显式次数原样传递，transport 仅对可重试的已完成 HTTP 响应（非成功且非 3xx）按次数重试并关闭响应，不额外增加应用层 I/O retry，OkHttp 自带 `retryOnConnectionFailure` 仍启用。**未发现当前源码缺口**；修正 PoC-3 合同映射中仍声称支持额外 method、retry 默认 1，以及误称 `js/bodyJs`、`dnsIp/type` 被静默丢弃的过期条目。仅文档修正；未运行 Gradle/测试/CI，不能视为验证通过。

## 2026-12-13 第二阶段 AnalyzeUrl headerMapF / proxy 跨阶段兼容修复（1041）

**1041（跨阶段修复 AnalyzeUrl 显式 `headerMapF` 覆盖与精确 `proxy` 提取）：** 用户明确授权为修补兼容错误越阶。本轮按固定上游 `AnalyzeUrl(headerMapF=...)` 和 `JsExtensions.connect(url, header, callTimeout)` 修复此前 1040 审计确认的缺口，并覆盖 1041 的 proxy 顺序：
- `SourceRequestFactory.create(..., headerMapOverride=true)` 将显式 map（包括空 map）作为唯一选中的 header map，不解析/合并 BaseSource source headers；null/无效 JSON 在 Rhino bridge 处回退普通 connect 路径。
- 精确小写 `proxy` 在选中的 map 中先被提取为代理配置并从普通 headers 移除；普通 URL-option headers 是在 source proxy 提取后再合并，因此 URL-option 的 `proxy` 保留为普通 HTTP header；大小写不同的 `Proxy` 也不触发提取。
- 显式 override 不注入默认 User-Agent，并在 `SourceHttpRequest.bypassLoginHeaders` 标记下阻止 `SourceLoginSessionRequestClient` 重新注入保存的 login headers。
- `RhinoSafeSourceJavaExtensions.connect(url, headers)` 区分 null/解析失败与合法空 map：前者继承 source headers，后者清空 source headers；非空 map 完全替代 source headers。通过专用 override callback 接入生产 `BadcatReadingEngineFactory`；未接线的 override callback fail-closed。
- 新增/扩展 SourceRequestFactory 回归：非空 override、空 map 清除、source proxy 不泄漏到 override、override proxy 提取、URL-option proxy 保留普通 header、精确大小写、malformed source header 不参与 override；新增 login session bypass 回归和 Rhino connect null/empty/non-empty 区分回归。
- 生产提交：`020912ee2bc70c245914ab4aa6a9e2a9d6a5c813`、`5adc8073061c870016f0436ba162dc9035fce0b7`、`4216169af10a3b6b725acc0a18af2f38fa089d45`、`a384a765cb002a33a0487089162a22c5255de63e`、`ba6738d89b0a3619fa36e26d27096d2ec9fc1ca3`、`46ed8e62d4b06e572f99be89207d614626f45dda`、`be68dabb6ca5f062f10272229ce9cf906702c647`、`0481ed23613332b265e754bcb45ecbcfd0fe0f5e`；测试提交：`3b46ddf17e0fd9d881e7ad60f0b51d182a03db39`、`faeeb06e268735b82ff2ae21ae95fdced78310d5`、`e1572a05927270bb9bb7c050dc4205e69115b0c2`、`f7095ccffbffc4a3e5b1872f052d6bded7bb4c66`。
- 已从 GitHub 回读修改文件并核对接线；未运行 Gradle、测试、CI 或 APK 构建，因此新增回归源码**尚未执行，不代表通过**。未启动/取消 CI，未改 workflow，未用服务器；原版 APK/数据保持只读。

## 2026-12-13 第二阶段 AnalyzeUrl 显式 `headerMapF` 覆盖语义审计（1040）

- **固定上游合同：** nalyzeUrl` 构造器先执行 `(headerMapF ?: source?.getHeaderMap(hasLoginHeader && isLoginHeaderSite(mUrl)))`，因此任何非 null `headerMapF`（包括空 Map）整体替代 BaseSource source headers、默认 User-Agent 与 login headers；null 才回退 BaseSource headers。选中的 map 中精确小写 `proxy` 在初始化时提取为代理配置并从普通 header 移除；之后 URL-option `headers` 仍按精确键名写入/覆盖该 map。固定上游 `JsExtensions.ajax(url)`、`connect(url)` 不传 `headerMapF`，应继承 source headers；`connect(url, header, timeout)` 将可解析 JSON header map 作为非 null override 传入，`{}` 也会清空 BaseSource headers，null/解析失败则回退 source headers。当前本地 `RhinoSafeSourceJavaExtensions.connect(url, headers)` 将 `null` 与 `{}` 都解析成空 Map，再经 `RhinoSourceScriptRuntime.sourceHttpRequest` → `BadcatReadingEngineFactory` → `SourceRequestFactory.create`；factory 始终合并 source headers 与显式 headers，故非空 override 仍错误保留 source headers，空 override 也无法表达“清空”。`java.ajax(url)` 无显式 header-map 参数，继承 source headers 属正确方向，不应误改为 override。该缺口位于 Rhino Java bridge 与 login-session policy 的联动：若仅修改 request factory 而不同时抑制 `SourceLoginSessionRequestClient` 注入的 login headers，仍无法复现上游完整 override 语义。因此本轮只完成静态审计，不改产品代码/测试，不提前进入第三阶段。无 Gradle、测试、CI、APK、服务器操作；原版 APK/数据保持只读。
- **下一步：** **1041（第二阶段 AnalyzeUrl：`headerMapF` 与 `proxy` 的提取时序/精确键名审计）：** 继续只读对照固定上游 `AnalyzeUrl.init()`，核实 override map 中精确小写 `proxy` 的提取、删除与 URL-option `proxy` header 的区别，并检查当前 request factory 是否只从 source headers 提取 proxy。仅记录第二阶段请求模型可表达的差异；任何需要改动 Rhino bridge 或 login-session 注入的部分仍留第三阶段。

## 2026-12-12 第二阶段 AnalyzeByJSoup ElementsSingle 多段 legacy 索引后缀（1030）

- **固定上游合同：** `ElementsSingle.findIndexSet` 从规则尾部逆向扫描索引表达式；`tag.div.1.0` 的 `beforeRule` 为 `tag.div`，索引按原始书写顺序 `[1,0]` 应用。索引阶段完成后才进入下一 `@` 阶段。
- **差异与修正：** 本地 `LegadoElementIndex.parse` 只读取最后一个 `.`/`!` 后的数字，前面的数字残留在 selector，导致多段 legacy 索引与上游不一致。现解析整个连续尾部数字表达式，支持点号/冒号分隔的 legacy 索引列表，并保留 bracket range 与排除路径。
- **回归源码：** `LegadoElementIndexTest.supportsMultipleLegacyDotSeparatedIndexesInSourceOrder` 验证 `li.item.1.0` 结果 `[b,a]`；`CssRuleEvaluatorTest.collectionSpecialHeadAppliesAllLegacyIndexesBeforeNextAtStage` 验证 `tag.div.1.0@a.title` 的节点顺序。生产提交 `7ae780a`、`6408efa`、`34b3bcd`；单测 `7637dbf`；集成测试 `263e406`。
- **验证边界：** 已静态对照固定上游 `ElementsSingle.findIndexSet/getElementsSingle` 并回读当前 main；未运行 Gradle/测试/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 1031 继续第二阶段 AnalyzeRule / AnalyzeUrl 固定上游差异审计，先从当前 main 与现有测试确认具体缺口，排除 0948–0950、1027–1030 已覆盖项。

## 2026-12-12 第二阶段 AnalyzeByJSoup collection `@` 链与 ElementsSingle 特殊头交互（1029）

- **固定上游合同：** `getElements` 对非 `@CSS:` 规则按组合运算拆分；每个分支再按 `@` 递归调用 `getElements`。单段进入 `ElementsSingle.getElementsSingle/findIndexSet`，索引应用于当前阶段选出的节点，然后才进入下一 `@` 阶段。`class/tag/id/text` 特殊头直接读取 `beforeRule.split('.')[1]`，缺少第二段会抛出异常。
- **差异与修正：** 本地 `selectLegadoStep` 曾用 `getOrNull(1).orEmpty()` 将裸 `text/class/tag/id` 的上游异常改成空集合。现改为直接访问 `rules[1]`，由外层 typed evaluator 转为 Failure；普通 `href` 仍按标签选择器处理。组合+索引+链 `div.book.9@a.title || div.book.1@a.title` 增加回归。
- **提交：** 生产代码 `d3c2128`；测试 `e9ffa54`。此前 0948–0950 索引基础行为、1027 `@` 链、1028 `||` 错误传播保持独立，不重复实现。
- **验证边界：** 已对照固定上游 `AnalyzeByJSoup.getElements` 与 `ElementsSingle` 并回读 main；未运行 Gradle/测试/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 1030 继续第二阶段 AnalyzeRule / AnalyzeUrl 固定上游差异审计，先确认当前 main 中具体缺口，排除 0948–0950、1027–1029 已覆盖项。

## 2026-12-12 第二阶段 AnalyzeByJSoup.getElements `||` selector failure 边界（1028）

- **固定上游合同：** CSS collection `getElements` 的 `||` 仅在前一分支成功且结果为空时继续；`temp.select` / `ElementsSingle` 抛出的 selector 解析错误直接中止，不会当成空结果继续 fallback。
- **差异与修正：** 通用 `RuleCombinationEvaluator.evaluateNestedResult` 原先在 `||` 中把 Failure 暂存并允许后续分支成功覆盖。新增 `failOnOrBranchError` 策略参数，CSS typed collection 启用 fail-fast；其他调用保持默认行为，成功但空的分支仍可 fallback。
- **回归源码：** 更新 CSS collection 组合测试：`div:unsupported-pseudo || div.book` 必须失败；`div.missing || div.book` 仍返回后续分支。提交 `b47eea5`、`724fb0c`、`8be60a5`。
- **验证边界：** 固定上游 `AnalyzeByJSoup.getElements` 与本地组合器对照并回读当前 main；未运行 Gradle/测试/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 1029 核对 collection `@` 链、组合运算与 ElementsSingle 索引的交互边界，排除 0948–0950、1027–1028 已覆盖项。

## 2026-12-12 第二阶段 AnalyzeByJSoup.getElements @ 链与标量后缀边界（1027）

- **固定上游合同：** `AnalyzeByJSoup.getElements` 对非显式 `@CSS:` 规则按 `@` 拆分并递归执行每一段元素选择；`@text/@textNodes/@ownText/@html/@all/@href/@src/@tag/@attr(...)` 是 scalar `getStringList` 的值提取后缀，不会在 collection-root `getElements` 中剥除。
- **差异与修正：** 本地 `CssRuleEvaluator.evaluateElementNodesFromRoot` 曾将上述终段识别为标量后缀并删除，造成 `div.book@text` 错误返回父节点。现移除 `isCollectionValueSuffix` 特判，所有 `@` 段均按 collection selector stage 处理；scalar 提取路径未改。
- **回归源码：** 新增 `collectionRootsTreatScalarExtractionSuffixesAsFurtherElementStages`，覆盖 `div.book@text` 与 `a.title@href` 应继续作为选择器阶段、在无匹配标签时返回空集合。源码提交 `1c9eaea`，测试提交 `813be76`。
- **验证边界：** 已回读固定上游 `AnalyzeByJSoup.getElements/getResultList`、当前 main 实现与测试源码；未运行 Gradle/测试/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 1028 核对 `AnalyzeByJSoup.getElements` 中 `@` 链与 `&&/||/%%` 组合、ElementsSingle 索引的交互边界，只补固定上游对照后确认的缺口。

## 2026-12-12 第二阶段 initial-payload shortcut 的 `@@` 前缀语义（1008）

- **固定上游合同：** `AnalyzeRule.getString/getStringList` 对 NativeObject 先取得首个 SourceRule，执行 `putRule/makeUpRule`，再按 `mode` 分派；`@@` 在 contentIsJson/selector inference 前设置 `Mode.Default` 并移除前缀，NativeObject shortcut 随后按 prepared rule 直接 property lookup，而不执行 CSS selector。LinkedTreeMap shortcut 更窄：直接用首个 SourceRule 的已解析 `rule` 作为 key，不执行 mode-specific selector、@put 或 makeUpRule。
- **当前实现核对：** `firstSourceRule` 通过固定 parser 解析 `@@`；NativeObject `evaluateNativeObjectValue` 在 Default mode 走 `readProperty`，LinkedTreeMap scalar/list 分别使用 `first.rawRule` 直接读取。与 pinned shortcut 一致，无生产代码缺口。
- **回归源码：** 新增 `linkedTreeMapForcedDefaultMarkerUsesStrippedFirstRuleKey` 与 `nativeObjectForcedDefaultMarkerUsesPropertyLookupNotJsonPath`，覆盖 `contentIsJson=true`、scalar/list、原始对象 identity、NativeObject 不调用 JSONPath。`LegadoInitialPayloadTest` 当前39项，未执行。
- **验证边界：** 固定上游 `AnalyzeRule.getString/getStringList/SourceRule` 对照与 GitHub 回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 1009 核对显式 `@Json:` 与 `contentIsJson` 在 scalar、collection 和组合分支中的优先级；以 pinned upstream 为准，覆盖 NativeObject/LinkedTreeMap shortcut 与普通 payload 的差异。

## 2026-12-12 第二阶段 getStringList JS native List identity / replacement / final newline split（1020）

- **固定上游合同：** `AnalyzeRule.getStringList` 的 JS mode 可返回 native List；无 replacement suffix 时，`result` 原对象直接传给下一 SourceRule 段，保持 identity。存在 suffix 时逐项 `toString()` 后应用 replacement，生成新的 String List。若某段结果是 String（JS scalar 或 WebJS raw fallback），保持 String 穿过后续 SourceRule 段，只有整条 loop 结束后才执行 `split("\n")`。
- **实现核对：** local `evaluateSourceRuleStringList` 无 suffix 时直接 `current = value`，保留 List identity；List + suffix 时创建 `ArrayList<String>` 并逐项 applyReplacement；String + suffix 仍保持 String；newline split 位于 pipeline finalization。无生产代码缺口。
- **回归源码：** 新增 `jsStringListPipelinePreservesNativeIdentityAndDefersStringSplittingUntilFinalization`，覆盖两段 JS 间同一 native List identity、replacement 后新 String List（null→`"null"`）以及中间 String 含 newline 时第二段仍收到 String、最终才拆分为 URL 列表。`LegadoRuleExpressionDispatcherTest` 当前98项，未执行。
- **验证边界：** 固定上游 `AnalyzeRule.getStringList` 与 local list pipeline 对照、GitHub 回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 1021 核对 getStringList 中空/blank SourceRule rule 在无 replacement 与有 replacement 两种情况下的 mode dispatch，逐项比较 CSS/XPath/JSON/JS/WebJS/Regex 的空结果与后续段门禁。

## 2026-12-12 第二阶段 JS native List 与 WebJS Gson JSON-array 结果差异（1019）

- **固定上游合同：** JS mode `evalJS` 返回 native List 时，`AnalyzeRule.getStringList(isUrl=true)` 不做 Gson JSON 解码，逐项 `toString()`；因此 null→`"null"`，number/boolean→primitive 文本，再按 redirectUrl 解析并去重。WebJS mode 返回 String 后才调用 `GSON.fromJsonArray<String>`；null item 导致整体解码失败并回退 raw String（1018 已对齐）。
- **实现核对：** local JS `evaluateJavaScriptResult` 保留原生 List，直到 URL list finalization；WebJS string 先经 `decodeWebJsStringListOrRaw`，null item fallback 为 raw String；`resolveListResults` 对 List 与 String 分别执行 item `toString()` / newline split，统一 redirect-relative resolution、空项过滤与首次出现顺序去重。无生产代码缺口。
- **回归源码：** 新增 `jsNativeListKeepsNullItemsWhileWebJsJsonArrayFallsBackAsRawString`，验证 JS native List 的 null/number/boolean 逐项 URL 化，WebJS 含 null JSON array 整体作为 raw string fallback。`LegadoRuleExpressionDispatcherTest` 当前97项，未执行。
- **验证边界：** 固定上游 `AnalyzeRule.getStringList` WebJS/JS mode 对照、GitHub 源码与测试回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 1020 核对 JS native List 在 replacement suffix 前后的类型转换/引用保留，以及 raw String newline splitting 是否严格发生在所有 SourceRule 段完成之后。

## 2026-12-12 第二阶段 WebJS getStringList Gson string-array 解码与 URL-list fallback（1018）

- **固定上游合同：** `AnalyzeRule.getStringList` 的 WebJS mode 调用 `GSON.fromJsonArray<String>(result).getOrNull() ?: result`。固定上游 `GsonExtensions.fromJsonArray` 显式拒绝 List 中任何 null 元素；Gson `TypeAdapters.STRING` 将 number/boolean primitive 转成 String，object/array item 无法按 String adapter 解码；非数组根、malformed JSON、null item 或 complex item 均整体回退原始 WebJS 字符串。
- **差异与修正：** 本地 `decodeWebJsStringListOrRaw` 原先把 JSON null element 保留为 null，随后 `resolveListResults` 会将其 `toString()` 为字面 `"null"` URL；现改为 null element 触发 decode failure 并回退完整 raw string。number/boolean primitive 的 `JsonPrimitive.asString` 与 Gson coercion 一致；object/array item 仍触发 raw fallback。
- **最终 URL list：** `resolveListResults` 对 List 每项 `toString()`，按 redirectUrl 绝对化，过滤空 URL 并用 LinkedHashSet 保留首次出现顺序去重；raw String 仍按换行拆分后逐项处理。与上游 getStringList URL path 一致；不做 HTML4 unescape、不回退 baseUrl。
- **回归源码：** 新增 `webJsStringListMatchesGsonStringAdapterAndRawFallbackForNullOrComplexItems`，覆盖 number/boolean coercion、duplicate removal、null item fallback、object item fallback、non-array root 与 malformed JSON raw fallback。`LegadoRuleExpressionDispatcherTest` 当前96项，未执行。
- **验证边界：** 固定上游 `AnalyzeRule.getStringList`、`GsonExtensions.fromJsonArray`、Gson `TypeAdapters.STRING` 与本地 URL-list resolver 对照，GitHub 修改与回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 1019 对照 AnalyzeRule.getStringList 的 JS native List 与 WebJS JSON-array 两条结果链，核对 null/primitive 元素、replacement 前后 native identity、String newline fallback 与 URL 去重差异。

## 2026-12-12 第二阶段 scalar URL replacement / nested getString unescape / 最终 URL 解析顺序（1017）

- **固定上游合同：** `SourceRule.makeUpRule` 对 `{{rule}}` 调用 `getString(ruleList)`，默认 `isUrl=false, unescape=true`；嵌套结果先独立 HTML4 unescape，不按 URL 处理。外层 SourceRule 完成 mode dispatch 后先应用自身 replacement suffix；整条 scalar 链完成后再执行 outer HTML4 unescape。outer URL 只有在 unescape 后仍 blank 才回退 `baseUrl`；非空值按 `redirectUrl` 执行 `NetworkUtils.getAbsoluteURL`。
- **当前实现核对：** `LegadoSourceRuleContext.evaluateNestedRule` KDoc 明确 nested callback 必须返回已 unescape 的 nested getString 结果且不得 absolutize；`LegadoSourceRulePreparer` 不重复 unescape nested 值；`evaluateSourceRuleString` 在每段 selector/script 之后应用 replacement，最后才调用 `LegadoAnalyzeRuleUrl.resolveStringResult`；`resolveStringResult` 先 unescape，再 blank→baseUrl fallback 或 redirect-relative resolution。`getAbsoluteUrl` 与固定上游 `NetworkUtils.getAbsoluteURL(URL?, String)` 的 http/https、data URI、javascript empty、`URL(base, relative)` 及 parse-failure fallback 一致，无生产代码修改。
- **回归源码：** 新增 `nestedGetStringUnescapesBeforeOuterReplacementAndFinalUrlResolution`：nested callback 模拟 nested `getString` 先把 `&amp;lt;` 解为 `&lt;`，外层 JS 结果先由 `##&lt;##X` 替换，再执行最终 unescape，最后将 `../book?x=1X` 按 redirectUrl 解析为绝对 URL。`LegadoRuleExpressionDispatcherTest` 当前95项，未执行。
- **验证边界：** 固定上游 `AnalyzeRule.SourceRule.makeUpRule/getString`、`NetworkUtils.getAbsoluteURL` 源码对照及 GitHub 回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 1018 核对 WebJS `getStringList` 的 Gson `List<String>` 解码、primitive/null 元素与非数组/解析失败 raw-string fallback，并确认最终 URL 列表字符串化及去重边界。

## 2026-12-12 第二阶段 scalar URL mode null/empty 与最终 URL 解析（1016）

- **固定上游合同：** `AnalyzeRule.getString(isUrl=true)` 只在 Default/CSS mode 使用 `getString0`（首项或空字符串）；XPath/JSON 仍调用 `getString`，其 null/empty 语义不被 URL mode 覆盖。JS 原生 null 仍停止后续段，JS 空字符串、WebJS 空字符串和 Regex 字面值继续；JSON 空规则仍为 null。所有 SourceRule 段完成后才做 HTML4 unescape；空结果回退 `baseUrl`，非空结果使用 `redirectUrl` 进行绝对化。
- **当前实现核对：** context scalar URL dispatcher 仅对 `LegadoRuleMode.DEFAULT` 取 `firstOrNull().orEmpty()`；XPath/JSON 保留其 scalar helper 返回值；JS/WebJS/Regex 沿用统一 null gate。最终 `LegadoAnalyzeRuleUrl.resolveStringResult` 先 HTML4 unescape，再 blank/baseUrl 判断，最后调用宽松上游 `getAbsoluteUrl(redirectUrl, value)`。已修正 Default/CSS blank URL 应返回空字符串而非 null、XPath blank scalar 应返回 null、whitespace-only JSON scalar 应返回 null；baseUrl/redirectUrl 最终解析顺序保持一致。
- **回归源码：** 新增 `scalarUrlModePreservesModeSpecificNullEmptyGatesAndResolvesOnlyFinalValue` 与 `blankCssAndXPathScalarRulesKeepUrlModeSpecificNullGates`，覆盖 CSS no-match/blank、XPath no-node/blank、JSON missing/blank、JS null/empty、WebJS empty、Regex literal、baseUrl fallback、CSS URL blank 后续段继续和 redirect-relative URL 解析。`LegadoRuleExpressionDispatcherTest` 当前95项，未执行。
- **验证边界：** 固定上游 `AnalyzeRule.getString` 与本地 URL adapter/dispatcher 静态对照、GitHub 修改与回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 1017 核对 scalar URL replacement、nested getString HTML4 unescape 与最终 URL 绝对化的严格时序，补齐实体字符和相对 URL 回归。

## 2026-12-12 第二阶段 scalar SourceRule 各 mode null/empty 中间值矩阵（1015）

- **固定上游合同：** `AnalyzeRule.getString` 在每段先执行 `putRule/makeUpRule`，再对当前 null 进行 gate；null 时跳过该段 mode dispatch 和 replacement，但后续段仍会 prepare。CSS `getString` 无匹配返回 null，URL `getString0` 无匹配返回空字符串；XPath 无节点返回空字符串；JSONPath missing path 返回空字符串、空规则返回 null、JSON null 值经 `toString()` 成为 `"null"`；JS 原生 null 保持 null，空字符串保持非 null；WebJS scalar 返回字符串，空字符串保持非 null；Regex scalar `getString` 返回规则字面值。
- **发现与修正：** 当前 dispatcher 对空表达式且有 replacement suffix 的 JS/WebJS/Regex 仍调用 mode evaluator；固定上游在 `rule.isNotBlank() || replaceRegex.isEmpty()` 判断中会跳过 mode 执行，直接对上一阶段值应用 replacement。现将该 gate 提到 mode dispatch 之前，保留当前 native value，之后沿用统一 replacement。另修正 JSON mode 空表达式应返回 null，而非空字符串；XPath 空表达式在1015时返回空字符串，1016已修正为 null；JSON whitespace-only rule 也在1016归一为 null。
- **回归源码：** 新增 `scalarModeNullAndEmptyResultsKeepTheirOwnNextStageSemantics`，覆盖 CSS no-match、XPath no-node、JSON missing/null/empty-rule、JS null/empty、WebJS empty string、Regex literal mode，以及 null 后续段仍执行 `@put` 但不执行 JS；新增 `blankJsWebJsAndRegexRulesWithReplacementSkipModeExecution`，覆盖三种 mode 的空规则 suffix。`LegadoRuleExpressionDispatcherTest` 当前92项，未执行。
- **验证边界：** 固定上游 `AnalyzeRule.getString`、`AnalyzeByJSoup`、`AnalyzeByXPath`、`AnalyzeByJSonPath`、`AnalyzeByRegex` 对照；GitHub 修改与回读。未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 1016 对照 pinned AnalyzeRule，核对 `isUrl=true` 时各 mode 的 null/empty 中间值、后续段门禁与 baseUrl fallback/URL 绝对化顺序。

## 2026-12-12 第二阶段 Default/CSS scalar 空结果与后续 SourceRule 段门禁（1014）

- **固定上游合同：** `AnalyzeByJSoup.getString` 调用 `getStringList`；列表为空时返回 null，列表非空时单项原样返回、多项以换行合并。`getString0` 则在列表为空时返回 `""`，否则取首项。AnalyzeRule 每段先执行 `makeUpRule`（含 @put/nested 插值），再检查当前 result 是否为 null；null 时跳过该段 selector/script/replacement，但后续段的 prepare 仍会发生。
- **差异与修正：** context scalar Default/CSS 原先把空列表直接 `joinToString` 成空字符串，导致后续 SourceRule 段继续执行。现非 URL Default/CSS 且 selector 结果列表为空时返回 null；URL Default/CSS 仍按 `getString0` 取首项或空字符串。后续 Preparer 先执行、null gate 后跳过的既有顺序未变；`getStringList` 列表入口不受影响。
- **回归源码：** 新增 `emptyDefaultCssScalarResultStopsLaterStagesButUrlModeKeepsGetString0Fallback`，验证无匹配 CSS 后续 JS 不执行、URL scalar 的 getString0 空字符串仍允许后续 JS 执行，以及纯 URL 无匹配回退 baseUrl。`LegadoRuleExpressionDispatcherTest` 当前89项，未执行。
- **验证边界：** 固定上游 `AnalyzeByJSoup.getString/getString0/getStringList` 与 `AnalyzeRule.getString` 对照、GitHub 修改与回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 XPath scalar getString/getStringList 运算符差异（1013）

- **固定上游合同：** `AnalyzeByXPath.getString` 使用 `RuleAnalyzer.splitRule("&&", "||")`；单条 XPath 直接调用 `getResult` 并将节点 `toString()` 按换行连接，组合分支仅对 `&&/||` 递归并对 `||` 首个非空结果短路。`getStringList/getElements` 额外分割 `%%`，按第一组结果的行数交错。
- **差异与修正：** context scalar XPath 原先复用支持 `%%` 的通用 `evaluateCombined`；无 context static scalar URL XPath 则通过 `evaluateSourceRule` 走列表语义后再 join。新增 `XPathRuleEvaluator.evaluateSourceRuleString`，仅拆 `&&/||`，保留 `%%` 在单条 XPath 表达式内；并将 context scalar 与 static scalar URL 路径接入该方法。`getStringList/getElements` 路径继续支持 `%%`。
- **回归源码：** 新增 `xpathScalarGetStringExcludesPercentPercentButStringListInterleavesIt`，覆盖 scalar `&&` 合并、`||` fallback、`%%` 不拆、list `%%` 交错，以及 context/static scalar URL 路径；`LegadoRuleExpressionDispatcherTest` 当前88项，未执行。
- **验证边界：** 固定上游 `AnalyzeByXPath`、`AnalyzeRule.getString` 对照，GitHub 修改与回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 1014 核对 Default/CSS scalar `getString` 在无匹配时的 null/empty 中间值语义，以及后续 SourceRule 段是否应跳过；区分 URL `getString0` 的空字符串回退。

## 2026-12-12 第二阶段 JSON mode getString/getStringList 运算符差异（1012）

- **固定上游合同：** `AnalyzeByJsonPath.getString` 只 `splitRule("&&", "||")`，`%%` 留在单条 JSONPath 文本中；`getStringList/getList` 才识别 `&&/||/%%`，其中 `%%` 交错结果。标量 `getString` 的单条 List 结果仍以换行合并；`||` 取首个非空字符串，`&&` 合并非空字符串。
- **差异与修正：** 本地 `evaluateSourceRuleString` JSON mode 原先复用支持 `%%` 的 `evaluateCombined`，误将 scalar getString 当作 getStringList。新增 `JsonPathRuleEvaluator.evaluateSourceRuleString`，直接使用 nested getString helper；context scalar JSON mode 与 no-context static URL scalar JSON mode 改走该入口。`evaluateSourceRuleStringList` 继续使用 getStringList 运算符集合，保留 `%%` interleave。XPath mode 暂未在本项改动，登记到1013继续核对。
- **回归源码：** 新增 `jsonGetStringAndGetStringListUseDifferentTopLevelOperators`，覆盖 scalar `%%` 不拆、list `%%` interleave、scalar `&&/||`、空 List fallback 与 static URL baseUrl fallback；另新增 `jsonPathGetStringIgnoresPercentPercentWhileGetStringListInterleavesIt`，以两组双行结果验证 scalar `%%` 作为单条 JSONPath 失败后回退空字符串，list 则交错输出 L1/R1/L2/R2。`LegadoRuleExpressionDispatcherTest` 当前87项，未执行。
- **验证边界：** 固定上游 `AnalyzeByJSonPath.getString/getStringList`、`AnalyzeRule.getString` 对照与 GitHub 回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **后续完成（1013）：** XPath scalar `getString` 已对齐仅支持 `&&/||`，`getStringList/getElements` 保留 `%%`；context/static scalar URL 路径均已接入专用 helper。

## 2026-12-12 第二阶段 AnalyzeByJsonPath innerRule 嵌套 getString（1011）

- **固定上游合同：** `getStringList` 的 `innerRule("{$.")` callback 调用 `getString(it)`。nested `getString` 只分割 `&&/||`，不分割 `%%`；忽略 null/empty string branch，`&&` 把非空结果用换行连接，`||` 返回首个非空结果。nested null `toString()` 为 `"null"`；missing/empty nested path 不替换 token；若没有任何 token 成功替换，外层回退读取原始规则；若部分 token 成功，未解析 token 保留原文。
- **实现：** 新增 `evaluateNestedGetString` 递归 helper，使用固定上游 `getString` 的 operator subset 与 newline/fallback 规则；`interpolateEmbeddedRules` 使用该 helper。JSON mode SourceRule 的 outer `evaluateCombined` 启用 codeMode；`RuleExpressionTokenizer` 在 codeMode 下平衡 `{}`，保护嵌入式 `{$.…}` 内的 `&&/||`，未闭合 brace 不升级为 tokenizer failure，保留原规则供上游式 fallback。
- **回归源码：** 新增 `sourceRuleNestedJsonGetStringSupportsAndOrAndUpstreamFallback`，覆盖 nested `||` fallback、`&&` newline、List newline、null 字符串化、missing-only fallback、missing+resolved 保留原 token、`%%` 不分割及 unmatched brace fallback。`LegadoRuleExpressionDispatcherTest` 当前85项，未执行。
- **验证边界：** 固定上游 `AnalyzeByJSonPath.getStringList/getString` 与 `RuleAnalyzer.innerRule/chompCodeBalanced/splitRule` 对照、GitHub 回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 1012 对照 `AnalyzeByJsonPath.getString` 与 `getStringList` 的顶层组合运算符差异，重点核验 JSON mode 下 `%%` 是否只属于 getStringList，并检查当前 scalar SourceRule 的组合分派。

## 2026-12-12 第二阶段 AnalyzeByJsonPath getStringList/getList 结果形状（1010）

- **固定上游合同：** `getStringList` 对 JSONPath 结果 List 逐项 `toString()`；scalar/null/object 结果各包装为一个 `toString()` 字符串；path read exception 记错后返回空列表。`getList` 仅把 List 复制成 ArrayList，scalar/null/object/Array/path read exception 均返回空集合；List 内 null 保留在中间集合，最终 `AnalyzeRule.getElements` unwrap 才过滤 null。`getObject` 返回未转换的 raw selected value，包括 null、scalar、Map/List。
- **当前实现核对：** `LegadoJsonPathResultAdapter.getStringList/getList/getObject` 与 `JsonPathRuleEvaluator.evaluateSourceRule/evaluateSourceRuleValuesFromPayload`、`LegadoCollectionPipelineEvaluator`、`evaluateSourceRuleElement` 的返回形状符合 pinned upstream；无生产代码缺口。
- **回归源码：** 新增 `getStringListStringifiesObjectAndGetListRejectsNullScalarAndObject`，覆盖 object `toString()`、null/scalar/object getList empty、getObject null；新增 `jsonSourceRulePreservesStringListListAndObjectResultShapes`，覆盖 SourceRule scalar/list/object/null 与 collection final null filtering。`LegadoJsonPathResultAdapterTest` 当前8项，`LegadoRuleExpressionDispatcherTest` 当前84项，未执行。
- **验证边界：** 固定上游 `AnalyzeByJSonPath.getStringList/getList/getObject` 对照、当前 main 源码审查与 GitHub 回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 1011 核对 `AnalyzeByJsonPath.getStringList` 的 `{$.…}` innerRule 插值与嵌套 getString 的结果回退/错误边界；覆盖 null、List、标量和嵌套缺失路径，不接第三阶段 host。

## 2026-12-12 第二阶段 AnalyzeByJsonPath outer-only `@Json:` mode（1009）

- **固定上游合同：** `AnalyzeRule.SourceRule` 只在外层识别 `@Json:` 并进入 JSON mode；`AnalyzeByJsonPath.getStringList/getList` 对组合规则拆分后递归调用自身的 JSON 读取逻辑，inner branch 原样传给 `ctx.read`，不再构造 SourceRule，也不剥除 inner `@Json:`。
- **缺口与修正：** 本地 `JsonPathRuleEvaluator` 原先在 scalar/collection 每个 branch 上剥除 `@json:`/`@jsonpath:`，会把 inner prefix 错误当成第二个模式声明。新增 SourceRule 专用 raw-branch scalar、collection-string 与 typed-payload 入口，通用 JSONPath API 保留原显式前缀行为；接入 static/context scalar、static/context collection 与 typed collection pipeline。
- **回归源码：** `jsonModePrefixIsConsumedOnlyByTheOuterSourceRule` 覆盖 inner prefix 分支读取失败后空结果，以及 outer-only prefix 的 scalar、collection、typed pipeline 正常结果，并覆盖 `contentIsJson=true` 继承 JSON mode 的同一边界。`LegadoRuleExpressionDispatcherTest` 83 项，未执行。
- **验证边界：** 对照 pinned `AnalyzeRule.SourceRule`、`AnalyzeByJsonPath.getStringList/getList` 并回读 GitHub main；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 AnalyzeRule `@@` 强制默认 CSS 模式（1007）

- **固定上游合同：** `AnalyzeRule.SourceRule` 只在外层构造时识别前缀 `@@`，强制 `Mode.Default` 并移除两个字符；之后同一 SourceRule 的 `&&/||/%%` 分支继续由 default JSoup engine 处理。内层 `@@` 仅由 `RuleAnalyzer.trim()` 清理为普通根标记，不会创建新 SourceRule，也不切换当前 mode。
- **当前实现核对：** `LegadoSourceRuleParser.parseSingle` 在 JSON/XPath 推断前处理 outer `@@`；`resolveStaticSourceRuleLeaf` 以 outer inherited mode 分派；CSS evaluator 在组合分支清理 legacy `@` 标记；context scalar、collection typed pipeline 与 getElement 均保持 default CSS 语义。与固定上游一致，无生产代码修改。
- **回归源码：** 新增 `forcedDefaultCssModeSurvivesOuterAndInnerCombinedBranches`，覆盖 `contentIsJson=true` 时 outer `@@` 覆盖 JSON mode、scalar/context string-list、静态 collection、typed collection、typed getElement，以及 inner `@@` 组合分支。`LegadoRuleExpressionDispatcherTest` 当前82项，未执行。
- **验证边界：** 固定上游 `AnalyzeRule.SourceRule` / `AnalyzeByJSoup` / `RuleAnalyzer.trim` 对照与 GitHub 回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 继续核对第二阶段 AnalyzeRule 纯引擎路径中尚未闭环的 SourceRule mode/selector 交互；以固定上游与当前 main 为准，只补可复现差异，不接第三阶段 host。

## 2026-12-12 第二阶段 AnalyzeByJSoup outer @CSS prefix semantics（1006）

- **固定上游合同：** `AnalyzeByJSoup.SourceRule` 仅在外层构造时识别 `@CSS:`。标量 `getStringList` 的 inner branch 进入 `getResultList` 后由 `RuleAnalyzer.trim()` 清理前导 `@`，不会重新创建 SourceRule；`getElements` 有独立的元素/递归处理，但裸 inner `@CSS:` 也不会被当作新的模式声明。外层显式 CSS 前缀剥离一次，随后同一 CSS 语义覆盖全部 `&&/||/%%` branches。
- **修正：** static 与 context-enabled scalar/string-list、collection getElements 以及 getElement branch 均区分 outer `@CSS:` 与 inner literal selector text；typed object `getElements` 通过 collection pipeline 增加 outer-prefix 与 inner-prefix 测试。此前认为 collection 会识别裸 inner `@CSS:` 的推断已由固定上游 `AnalyzeByJSoup.kt` 复核并撤销。
- **测试：** `LegadoRuleExpressionDispatcherTest` 81 项源码；未运行 Gradle/单测/CI，不构成通过证据。未启动 Actions、未构建 APK、未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 AnalyzeRule combined branch mode inheritance（1005）

- **固定上游合同：** pinned AnalyzeRule 先由外层 SourceRule 确定一次 mode，再把该 SourceRule 的表达式交给 CSS/XPath/JSON 对应引擎；`&&`、`||`、`%%` 的内层 branch 是同一引擎的表达式，不会重新按 branch 首字符推断 SourceRule mode。AnalyzeByXPath 的 inner branch 也不会把 `@XPath:` 再当作新的 SourceRule mode declaration。
- **发现的真实 Phase 2 缺口：** `resolveStaticSourceRuleLeaf()` 对每个组合 branch 再调用 `parseSingle()`，导致默认 CSS SourceRule 中以 `/` 或 `# 项目完成情况与剩余工作清单

更新时间：2026-12-13（UTC+8）

## 快速状态摘要（每次先读本节；历史记录按需打开）

- 当前主线：第 2 阶段 AnalyzeRule / AnalyzeUrl；第三类登记至 1007（0601–1007 共 407 条）。第一阶段正式验收通过；第二阶段新增源码/测试尚未执行，不能视为通过。0963–0973 的 SourceRule parser/session、nested cache/replacement、scalar/URL-list 完整链仍以当前 main 为准；0974 已核对并统一 initial-payload NativeObject/LinkedTreeMap 快捷路径中的重复首规则解析与 NativeObject prepare/dispatch，并新增4项回归测试源码；0975 已将 dispatcher 内重复的递归组合/错误传播 reducer 收敛到 RuleCombinationEvaluator，保留 leaf-level regex fallback 和 leading-colon 模式；0976 将 SourceRuleResolver 与 SelectorLegadoRuleRuntime 重复的 JSON string-field 投影收敛到 SourceRuleObject.parseStringFields，并确认两种 URL resolver 语义不同而保留分离。新增1项回归测试源码。生产 Rhino/WebView/BaseSource 仍延后至第三阶段。用户已明确停止重复代码审查/去重，当前只推进第二阶段闭环。0980 已固定 AnalyzeUrl URL 中 `{{...}}` 一律按 JavaScript 求值；JSONPath/SourceRule 模板扩展保留在非 URL 规则字段解析阶段。0981 已对齐 collection-root HashMap/@put null/空白语义，并补齐 JS/WebJS callback 异常转 Failure 与取消传播；0982 对齐 WebJS nullable JSON array；0983 修复干净 List identity；0984 核验 Array/NativeArray/NOT_FOUND final unwrap 与上游一致；0985 修正 scalar getElement WebJS malformed/non-object/JSON-null 响应应变为 null 中间值；0987 对齐 AnalyzeUrl method fallback 与 Regex scalar null capture 异常；0988 对齐 URL-option header 任意值的上游 Gson Map/List toString；0989 修正 status retry 在 response body 消费前执行；0990 核验 CookieStore redirect 生命周期并增加同域 Set-Cookie follow-up 测试；0991 核验 OkHttp 5.4.0 redirect follow-up 的 POST method/body 与 header 语义。0994 已补齐 Android 默认 Gateway 的固定 ICU4J charset detector 注入；0995 已接入固定上游 gzip/deflate/Brotli 解压门禁；0996 已复核 explicit Accept-Encoding/Range、Brotli、Content-Type/headers 与解压语义，新增3项测试源码；0997 已移除与固定上游不符的 HTTP/data URI 8 MiB 限制，并修复 Run #207 报告的测试源码编译问题；0998 对齐 Android Base64.DEFAULT；0999 对齐 data URI method/query/fragment 与 StrResponse metadata；1000 将 getInputStreamAwait 单独归入第三阶段 BaseSource/image host。当前 `OkHttpSourceRequestClientTest` 61项、`SourceRequestFactoryTest`35项、`LegadoBase64DataUriTest`8项，均未执行。1001 已核对 response body 生命周期与流式边界：当前 gateway 完整物化响应；transport 在读取期保持取消钩子并通过 response/stream use 关闭；真实 InputStream/image host 仍属第三阶段。第二阶段新增测试源码仍未执行，不能视为通过。 1002 已对齐 XML prolog/bodyJs 互斥顺序、type 跳过 bodyJs、bodyJs null→\"null\" 字符串化，并新增元数据与原始 bodyBytes 保留回归；SourceHttpGatewayTest 25项，未执行。 1003 已补 SourceHttpResponse.callTime：普通文本覆盖 transport+bodyJs、不含限流等待；type response 固定0。SourceHttpGatewayTest 26项，未执行。1004 已补普通文本 isTest 异常到合成错误响应的兼容映射与负 callTime；type/URL预处理边界保留，SourceHttpGatewayTest 29项，未执行。1005 修正组合 branch 重新推断 selector mode 的差异，`LegadoRuleExpressionDispatcherTest` 80项，未执行。

- 当前主线补充：0971 已核对 nested getString(ruleList) 默认 isUrl=false/unescape=true；nested 结果先自身 HTML4 unescape、保持相对 URL；outer string/URL 再各自完成最终 unescape，outer URL 最后才做 baseUrl/redirectUrl 处理。已修正 KDoc 并新增2项测试源码；未运行 Gradle/单测/CI。

- 当前主线补充：0972 已将 context-enabled outer scalar URL 接入完整 SourceRule 链；Default URL selector 使用 getString0 首项语义，XPath/JSON 保持 getString 合并语义；无 context 的 static URL 路径也按 SourceRule mode 区分首项与合并；nested 仍使用默认非 URL/unescape 行为，outer 最后解码和 URL 归一化。新增4项 dispatcher 测试源码（累计70项），未运行 Gradle/单测/CI。

- 当前主线补充：0973 已将 context-enabled getStringList(isUrl=true) 接入完整多段 SourceRule pipeline，按上游顺序执行 @put、makeUpRule（@get/nested/JS 插值）、selector/JS/WebJS；每段后对 List 每项或标量 String 应用 replacement。最终 String 按换行拆分，最后才按 redirectUrl 绝对化、过滤空结果并按首次出现顺序去重；不做 HTML4 unescape、不回退 baseUrl。无 context static path 和 initial-payload 快捷分支保持独立，collection-root getElements 不调用 makeUpRule/replacement。新增5项 dispatcher 测试源码（累计75项），未运行 Gradle/单测/CI。

 开头的 branch 被错误切换为 XPath/JSONPath；XPath branch 中的内层 `@XPath:` 又被 XPath adapter 剥掉前缀，造成非上游的跨 mode fallback。
- **当前修正：** 静态 branch 保留外层 inheritedMode；默认 mode 即使遇到 `/`、`# 项目完成情况与剩余工作清单

更新时间：2026-12-13（UTC+8）

## 快速状态摘要（每次先读本节；历史记录按需打开）

- 当前主线：第 2 阶段 AnalyzeRule / AnalyzeUrl；第三类登记至 1007（0601–1007 共 407 条）。第一阶段正式验收通过；第二阶段新增源码/测试尚未执行，不能视为通过。0963–0973 的 SourceRule parser/session、nested cache/replacement、scalar/URL-list 完整链仍以当前 main 为准；0974 已核对并统一 initial-payload NativeObject/LinkedTreeMap 快捷路径中的重复首规则解析与 NativeObject prepare/dispatch，并新增4项回归测试源码；0975 已将 dispatcher 内重复的递归组合/错误传播 reducer 收敛到 RuleCombinationEvaluator，保留 leaf-level regex fallback 和 leading-colon 模式；0976 将 SourceRuleResolver 与 SelectorLegadoRuleRuntime 重复的 JSON string-field 投影收敛到 SourceRuleObject.parseStringFields，并确认两种 URL resolver 语义不同而保留分离。新增1项回归测试源码。生产 Rhino/WebView/BaseSource 仍延后至第三阶段。用户已明确停止重复代码审查/去重，当前只推进第二阶段闭环。0980 已固定 AnalyzeUrl URL 中 `{{...}}` 一律按 JavaScript 求值；JSONPath/SourceRule 模板扩展保留在非 URL 规则字段解析阶段。0981 已对齐 collection-root HashMap/@put null/空白语义，并补齐 JS/WebJS callback 异常转 Failure 与取消传播；0982 对齐 WebJS nullable JSON array；0983 修复干净 List identity；0984 核验 Array/NativeArray/NOT_FOUND final unwrap 与上游一致；0985 修正 scalar getElement WebJS malformed/non-object/JSON-null 响应应变为 null 中间值；0987 对齐 AnalyzeUrl method fallback 与 Regex scalar null capture 异常；0988 对齐 URL-option header 任意值的上游 Gson Map/List toString；0989 修正 status retry 在 response body 消费前执行；0990 核验 CookieStore redirect 生命周期并增加同域 Set-Cookie follow-up 测试；0991 核验 OkHttp 5.4.0 redirect follow-up 的 POST method/body 与 header 语义。0994 已补齐 Android 默认 Gateway 的固定 ICU4J charset detector 注入；0995 已接入固定上游 gzip/deflate/Brotli 解压门禁；0996 已复核 explicit Accept-Encoding/Range、Brotli、Content-Type/headers 与解压语义，新增3项测试源码；0997 已移除与固定上游不符的 HTTP/data URI 8 MiB 限制，并修复 Run #207 报告的测试源码编译问题；0998 对齐 Android Base64.DEFAULT；0999 对齐 data URI method/query/fragment 与 StrResponse metadata；1000 将 getInputStreamAwait 单独归入第三阶段 BaseSource/image host。当前 `OkHttpSourceRequestClientTest` 61项、`SourceRequestFactoryTest`35项、`LegadoBase64DataUriTest`8项，均未执行。1001 已核对 response body 生命周期与流式边界：当前 gateway 完整物化响应；transport 在读取期保持取消钩子并通过 response/stream use 关闭；真实 InputStream/image host 仍属第三阶段。第二阶段新增测试源码仍未执行，不能视为通过。 1002 已对齐 XML prolog/bodyJs 互斥顺序、type 跳过 bodyJs、bodyJs null→\"null\" 字符串化，并新增元数据与原始 bodyBytes 保留回归；SourceHttpGatewayTest 25项，未执行。 1003 已补 SourceHttpResponse.callTime：普通文本覆盖 transport+bodyJs、不含限流等待；type response 固定0。SourceHttpGatewayTest 26项，未执行。1004 已补普通文本 isTest 异常到合成错误响应的兼容映射与负 callTime；type/URL预处理边界保留，SourceHttpGatewayTest 29项，未执行。1005 修正组合 branch 重新推断 selector mode 的差异，`LegadoRuleExpressionDispatcherTest` 80项，未执行。

- 当前主线补充：0971 已核对 nested getString(ruleList) 默认 isUrl=false/unescape=true；nested 结果先自身 HTML4 unescape、保持相对 URL；outer string/URL 再各自完成最终 unescape，outer URL 最后才做 baseUrl/redirectUrl 处理。已修正 KDoc 并新增2项测试源码；未运行 Gradle/单测/CI。

- 当前主线补充：0972 已将 context-enabled outer scalar URL 接入完整 SourceRule 链；Default URL selector 使用 getString0 首项语义，XPath/JSON 保持 getString 合并语义；无 context 的 static URL 路径也按 SourceRule mode 区分首项与合并；nested 仍使用默认非 URL/unescape 行为，outer 最后解码和 URL 归一化。新增4项 dispatcher 测试源码（累计70项），未运行 Gradle/单测/CI。

- 当前主线补充：0973 已将 context-enabled getStringList(isUrl=true) 接入完整多段 SourceRule pipeline，按上游顺序执行 @put、makeUpRule（@get/nested/JS 插值）、selector/JS/WebJS；每段后对 List 每项或标量 String 应用 replacement。最终 String 按换行拆分，最后才按 redirectUrl 绝对化、过滤空结果并按首次出现顺序去重；不做 HTML4 unescape、不回退 baseUrl。无 context static path 和 initial-payload 快捷分支保持独立，collection-root getElements 不调用 makeUpRule/replacement。新增5项 dispatcher 测试源码（累计75项），未运行 Gradle/单测/CI。

 也留在 CSS selector engine；XPath/JSON branch 不重新推断 mode；XPath adapter 不再剥离 inner branch 的 `@XPath:`。保留单个外层 SourceRule 前缀解析及专用 JS/Regex/WebJS host 分派。
- **回归源码：** 新增 `combinedDefaultSourceRuleBranchesKeepTheOuterCssMode`，覆盖 scalar、collection 和 getElement 三个入口；扩展同一测试验证 XPath 内层前缀不会切换 mode；将此前错误允许的 XPath→CSS branch fallback 断言改为失败。`LegadoRuleExpressionDispatcherTest` 当前 80 项，未执行。
- **0987 fail-closed inventory 复核：** 空/畸形规则、缺失配置、payload 类型校验及 Regex 执行预算仍是有效门禁；单段静态/XPath-only/string-collection/typed-stage 便捷入口的限制由完整 scalar、object、URL-list 与 collection pipeline 覆盖；JS raw value、WebJS、mainJs、持久变量及 URL-option 脚本仍依赖第三阶段 host；搜索/详情/目录/正文能力仍按后续阶段处理。此次确认并修正的是内层 branch 被错误重新判定 mode，不把第三阶段 host 缺口提前接入。
- **验证边界：** 对照固定上游 AnalyzeRule、AnalyzeByJSoup、AnalyzeByXPath 与当前 main；GitHub 回读完成。未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；测试源码不等于通过。
- **下一步：** 继续核对 `@CSS:` 显式 CSS 前缀在 scalar `getStringList` 与 object/collection `getElements` 的内外层 branch 语义，避免将 collection 的递归 SourceRule 行为错误套用到 scalar 路径。
## 2026-12-12 第二阶段 AnalyzeUrl isTest 异常与负 callTime（1004）

- **固定上游合同：** pinned AnalyzeUrl.getStrResponseAwait() 的 type != null 分支在 executeStrRequest() 之外，直接返回 hex StrResponse；因此不进入 isTest 异常转换。普通文本请求在 executeStrRequest() 内先 setCookie()、启动计时，再进入 try；HTTP 请求、普通文本 response body 消费、XML/bodyJs 分支均在 try 内。catch (Exception) 仅当 isTest == true 时转换，否则原样抛出。URL 初始化、URL option js、参数解析发生在该 try 之外，不转换；OkHttp URL/header/proxy request setup 位于 try 内，需映射。
- **负 callTime 映射：** SocketTimeoutException=-2；UnknownHostException=-3；ConnectException=-4（必须先于其父类 SocketException）；SocketException=-5；SSLException=-6；InterruptedIOException 的 message 含精确小写 timeout 时为 -1，否则 -7；其他 Exception 为 -7。返回 StrResponse(url, e.message)，其合成 raw response 为 HTTP 200/OK、HTTP/1.1、无 headers/body stream；错误 StrResponse 以 AnalyzeUrl.url 原始值构造；暴露的 url 由 OkHttp Request.Builder 按该输入 canonicalize，不取已执行 charset/query 编码的 request URL 或 redirect final URL；非法 URL 时 request URL fallback 为 http://localhost/。负值不是 transport HTTP status。
- **当前 main：** EngineResult.Failure 原有 code/message/cause 保留结构化错误，但不能单独表示上游 test-mode 的成功返回对象。SourceHttpGateway.execute 新增默认 isTest=false：普通文本请求构造、transport 与 bodyJs 执行异常路径，在 isTest=true 时投影为 SourceHttpResponse(statusCode=200,statusMessage=OK,body=error message,callTime=negative code)；默认模式继续返回 typed Failure，type/hex 路径与 URL 初始化/URL-option js 预处理失败不转换；OkHttp URL/header/proxy request setup 的失败通过 SourceRequestFactory 保留 cause 后按 -7 转换。上游 catch(Exception) 在 test mode 会捕获 bodyJs 内 CancellationException 并映射 -7；默认模式仍按本地正常取消语义传播。SourceHttpResponse.body 非 nullable，异常 message 为 null 时用空字符串承载，这是当前投影模型的明确限制。
- **回归源码：** 新增 isTestMapsPinnedAnalyzeUrlExceptionsToSyntheticErrorResponses，覆盖八种异常/映射；新增 isTestMapsBodyJsExceptionButDoesNotConvertTypeOrPreflightFailures，覆盖 bodyJs failure、test-mode cancellation、type 路径、URL js 预处理失败、请求构造 header failure、type-null data URI 的 -7 及限流顺序；新增 normalModeKeepsTypedTransportFailure，确认默认模式不回退为合成响应。SourceHttpGatewayTest 当前 29 项。
- **验证边界：** 固定上游 AnalyzeUrl.kt / StrResponse.kt 与当前 main 静态对照；GitHub 提交与回读完成。未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。测试源码不等于通过。
- **AnalyzeUrl 剩余 API 边界复核：** getInputStreamAwait、getErrResponse/getErrStrResponse、upload、Glide/Media 对象与 getSource/getTag/put/get/isPost 等尚无当前 gateway API，但均依赖 BaseSource/Rhino/Android host ABI，归第三阶段；不在第二阶段提前接线。HTTP User-Agent/Cookie/普通文本/type 请求路径已有相应实现。
- **下一步：** 重新核对 0987 fail-closed inventory 与当前 main，筛出不依赖第三阶段宿主的 AnalyzeRule 纯引擎缺口。
## 2026-12-12 第二阶段 AnalyzeUrl StrResponse.callTime（1003）

- **固定上游合同：** pinned StrResponse 的 callTime 默认0；普通 HTTP 文本执行 executeStrRequest 时，在 setCookie 与并发限流之后开始计时，包含 HTTP 请求、最终 response body 消费及 bodyJs 处理，在成功返回前写入 elapsed milliseconds。getStrResponseAwait 的 type != null 分支直接返回 StrResponse(url, hex)，不经过 executeStrRequest，因此 callTime 保持0。
- **当前 main：** SourceHttpResponse 新增 callTime: Int，默认0。SourceHttpGateway 在 per-source rate limiter 之后、client.execute 之前开始计时；普通文本在 XML prolog、bodyJs 或原样 body 的所有成功返回分支写入耗时，覆盖 transport/body 消费和 bodyJs，排除限流等待；type response 强制 callTime=0，不继承底层 transport 的任意值。通过可注入 currentTimeMillis 保持生产默认 System.currentTimeMillis，并支持确定性测试。
- **回归源码：** 新增 textResponseCallTimeIncludesTransportAndBodyJsWhileTypeResponseKeepsZero：fake transport 推进时钟7ms、bodyJs推进13ms，断言 callTime=20；另让 type transport 返回 callTime=99，断言 gateway 按上游归零。SourceHttpGatewayTest 当前26项。
- **raw Response 边界：** SourceHttpResponse 仍是已消费响应的 metadata/body/bytes 投影，不暴露 OkHttp Response 或其关闭后的 body。StrResponse.raw()/raw()、协议、缓存响应、priorResponse、握手等完整对象语义属于后续真实宿主对象桥接；本项不新增伪 raw Response API。可投影字段 code/message/headers/url 已由现有字段表达，isSuccessful 可由 statusCode 派生，但是否需要对脚本暴露须在 host ABI 阶段按固定上游核对。
- **验证边界：** 对照 pinned StrResponse.kt、AnalyzeUrl.kt 与当前 main 源码；GitHub 回读确认新增字段、计时路径和确定性测试。未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；新增测试源码不等于通过。
- **下一步：** 基于当前 main 与固定上游重新核对第二阶段剩余 AnalyzeUrl 缺口，再登记唯一下一项；不预设旧 Task 的实现细节。
## 2026-12-12 第二阶段 AnalyzeUrl XML prolog / bodyJs / StrResponse metadata（1002）

- **固定上游合同：** pinned AnalyzeUrl.executeStrRequest 的普通 HTTP 文本分支先检查 Content-Type 是否匹配 AppPattern.xmlContentTypeRegex。若是 XML 且 body.trim() 不以 <?xml（忽略大小写）开头，则返回 StrResponse(raw, XML prolog + body)，此分支跳过 bodyJs；否则若配置了 bodyJs，执行 evalJS(bodyJs, body).toString() 并以新 body 包装同一个 raw Response。type != null 在 getStrResponseAwait 顶部提前返回 hex StrResponse，不进入普通文本、XML 或 bodyJs 分支。
- **当前 main：** SourceHttpGateway.execute 的分支顺序与上游一致：仅 resolved.type == null 进入 XML/bodyJs；XML prolog 缺失时立即返回并跳过 bodyJs；已有 prolog 或非 XML 才执行 bodyJs。Kotlin evaluated.value.toString() 对 null 返回字符串 null，与上游 Kotlin 调用 toString() 的结果一致。两个分支都通过 response.copy(body = ...) 只替换字符串 body，保留 statusCode、finalUrl、headers、contentType、statusMessage 和原始 bodyBytes；不伪造 raw OkHttp Response。
- **回归源码：** 新增 xmlAndBodyJsBranchesPreserveResponseMetadataAndOriginalBytes：XML 无 declaration 时验证 prolog 添加、bodyJs 未调用、状态/最终 URL/headers/contentType/reason phrase/原始 bytes 保留；XML 已有 declaration 时验证 bodyJs 收到原始 body、null 结果变为字符串 null，并保留同一组 metadata/bytes。SourceHttpGatewayTest 当前25项。
- **验证边界：** 固定上游 AnalyzeUrl.kt、AppPattern.kt、StrResponse.kt 与当前 main 源码静态对照；GitHub 提交后回读测试源码与文档。未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。新增测试源码不等于测试通过。
- **下一步：** 1003 审计 pinned StrResponse 的 callTime、raw Response 派生 URL/协议/缓存/redirect 元数据与当前 SourceHttpResponse 投影的差异；只补真实缺口，不新增伪 raw Response API。
## 2026-12-12 第二阶段 AnalyzeUrl response body lifecycle / streaming boundary（1001）

- **固定上游合同：** `AnalyzeUrl.getInputStreamAwait()` 先执行 `getByteArrayIfDataUri()`；命中 data URI 时返回 `ByteArrayInputStream(bytes)`，否则返回 `getResponseAwait().body.byteStream()`。它返回的是调用方负责消费/关闭的流，不等同于 `getByteArrayAwait()` 的完整物化字节数组。
- **上游调用点（1230 更正）：** 固定 SHA 全仓搜索确认 `LocalBook.saveBookFile` 直接调用 await 路径；`JsExtensions.downloadFile(url)` 通过同步 `AnalyzeUrl.getInputStream()` 包装调用同一流路径；两个消费者都以 `use` 关闭。图片没有直接调用 getInputStreamAwait，而是独立走 `OkHttpStreamFetcher` → sourceOrigin → `AnalyzeUrl.getGlideUrl()` → Glide/ImageUtils 的来源感知流式管线。
- **当前 main：** `SourceHttpGateway.execute()` 只返回完整物化的 `SourceHttpResponse`，不泄漏 OkHttp `Response` 或活动 InputStream。`RhinoSafeSourceJavaExtensions.downloadFile(url)` 通过 `httpConnectBytesRequest` 取完整 `bodyBytes` 后写文件，没有上游的流式复制。封面 `BookCoverLoader` / `SourceBookActivity.loadCover` 直接使用 `HttpURLConnection`，没有 sourceOrigin/AnalyzeUrl headers/Cookie/URL-option 或 ImageUtils 解密，也没有 per-request Call.cancel；当前 8 秒超时、2 MiB 上限和手动 redirect policy 是本地额外边界。transport 的 `awaitResponseWithRetry` 在读取最终响应体期间仍处于 `suspendCancellableCoroutine`；取消回调执行 active `Call.cancel()`。最终 response 使用 `response.use`，读取流再使用 `byteStream().use`；透明解压失败会关闭原 response body。
- **已有回归源码：** `cancellationDuringResponseBodyReadCancelsUnderlyingCall` 覆盖普通 body 读取期间取消底层 Call；`cancellationDuringTransparentGzipReadClosesDecompressorAndResponseBody` 覆盖 gzip 解压读取期间取消及资源关闭。transport 测试源码61项，未执行；不将源码存在视为通过。
- **阶段边界：** 第二阶段不新增原始 Response/InputStream API，也不把完整 `bodyBytes` 伪装成可取消流。第三阶段接入 BaseSource/image host 时，应保持上游 InputStream 消费语义，并确保调用方在成功、异常、取消路径都关闭流；HTTP 流关闭必须释放对应 ResponseBody/socket，data URI 流关闭其 ByteArrayInputStream。若宿主需要显式取消句柄，应由同一 owned-stream adapter 管理 Call 与 stream 生命周期。
- **验证边界：** 固定上游源码/调用点与当前 main 源码、回归测试静态对照；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 1002 审计 `getStrResponseAwait` 的 XML prolog 与 `bodyJs` 优先级、返回值字符串化及原始 Response metadata/bytes 保留语义。

## 2026-12-12 第二阶段 AnalyzeUrl getInputStreamAwait boundary（1000）

- **上游合同：** 固定上游 `getInputStreamAwait()` 先调用 `getByteArrayIfDataUri()`，命中时返回 `ByteArrayInputStream(bytes)`；否则返回 `getResponseAwait().body.byteStream()`。它独立于 `getStrResponseAwait(type != null)` 的 hex/StrResponse 分支。
- **本地边界：** 当前 `SourceHttpGateway` 仅暴露 `execute(): EngineResult<SourceHttpResponse>`，`SourceHttpResponse.bodyBytes` 是完整物化 entity bytes，没有可关闭/取消的 InputStream API。type-null data URI 在 string-response path 不会走 `getByteArrayIfDataUri`，而是走 `getResponseAwait`；因此 `SourceRequestFactory` 对 type-null data URI 的拒绝不能简单放宽，否则会改变 string-response 行为。
- **阶段归属：** 独立 `getInputStreamAwait` / image stream contract 需要 BaseSource、image consumer 与 HTTP response 生命周期接线，属于第三阶段 host/BaseSource integration；第二阶段保留当前 string/binary response boundary，不新增伪 streaming API。
- **验证边界：** 固定上游 AnalyzeUrl 源码与当前 SourceHttpGateway API 静态对照；无生产代码修改，未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 1001 审计 SourceHttpGateway 与后续 BaseSource/image host 对 HTTP response body 的取消、关闭与流式消费契约，明确 Phase 3 接线所需的最小接口。

## 2026-12-12 第二阶段 AnalyzeUrl data URI query/type response parity（0999）

- **上游合同：** `AnalyzeUrl.urlNoQuery` 对 POST 保留完整 URL，其他方法在首个 `?` 截断；data URI `getByteArrayIfDataUri` 从 `urlNoQuery` 读取，`#` fragment 不在该属性中移除，后续由 Base64.DEFAULT 的 SKIP 规则处理。`getStrResponseAwait(type != null)` 使用 `StrResponse(url, HexUtil.encodeHexStr(bytes))`；`StrResponse` 对 `data:` scheme 的 `Request.Builder().url` 失败后回退 `http://localhost/`，无 HTTP headers/Content-Type，status 200/OK，body 为小写 hex。
- **实现修正：** `SourceRequestFactory` 在 data URI 快捷路径前执行 AnalyzeUrl method normalization（POST保留、HEAD/type→GET、其他→GET），`LegadoBase64DataUri.isBase64/decode` 按 method 派生 `urlNoQuery`；`OkHttpSourceRequestClient` 用该 method 解码，response finalUrl 设为 localhost fallback，不再从 data URI 合成 Content-Type。
- **回归源码：** `LegadoBase64DataUriTest` 当前8项，覆盖 GET/POST query、marker-before-query、fragment；`SourceRequestFactoryTest`35项，覆盖 GET/POST/HEAD normalization；`OkHttpSourceRequestClientTest`61项，覆盖 query 解码与 200/OK/localhost/empty headers/null Content-Type/raw bytes。未执行。
- **边界：** 当前快捷路径仍要求显式 AnalyzeUrl `type`；`getInputStreamAwait` 的 type-null data URI 消费链另列为1000，不在本项扩大 API。
- **验证边界：** 固定上游 SHA源码与 `StrResponse` 构造对照、GitHub 修改/回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 1000 审计 AnalyzeUrl.getInputStreamAwait 与 type-null data URI fast path，确认图片/流式消费者是否需要独立的 data URI 输入流适配。

## 2026-12-12 第二阶段 AnalyzeUrl Base64.DEFAULT parity（0998）

- **上游合同：** 固定 Legado 使用 `AppPattern.dataUriRegex = Regex("^data:.*?;base64,(.*)")` 与 Android 9/API28 `Base64.decode(payload, Base64.DEFAULT)`。AOSP Decoder 的非 alphabet 字节为 SKIP；padding 可省略，但若出现必须数量正确；额外/错误 padding 失败。Regex 未启用 DOT_MATCHES_ALL，因此 payload 在换行处截断；`isBase64` 只检查 marker 匹配，不验证 payload 是否可解码。
- **实现审计：** 当前 JVM adapter 使用 `Base64.getMimeDecoder()`，其 MIME 非 alphabet skip、optional padding、invalid padding 语义与 AOSP DEFAULT 一致；保留相同 URI regex/capture 边界。仅澄清 `SourceRuntime` 注释，无生产行为变更。
- **回归源码：** 新增 `LegadoBase64DataUriTest` 5项，覆盖 punctuation skip、optional padding、wrong/excess padding、newline capture boundary 与 marker-only detection；未执行 Gradle/单测/CI。
- **验证边界：** 对照 Android 9 AOSP `Base64.java` 与 Java decoder API 文档/实现语义；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 0999 审计 data URI 的 Content-Type 推导、type/binary response 返回字段和 URL query/fragment 处理与固定上游的一致性。

## 2026-12-12 第二阶段 test-source compile / response error and cancellation parity（0997）

- **Run #207 依据：** 既有 Actions Run #207（head `11b67a6`）`compileKotlin` 成功、`compileTestKotlin` 失败；错误包括 AnalyzeUrl overload null 歧义、多个 test `assertEquals/assertSame` 泛型推断、缺少 `assertSame` import、非法 Kotlin `\d` escape 与异构数组类型。未重新启动 CI。
- **测试源码修正：** 在 `LegadoAnalyzeUrlAddressResolverTest`、`LegadoCollectionPipelineEvaluatorTest`、`LegadoCollectionStageValueTest`、`LegadoInitialPayloadTest`、`LegadoJsonPathResultAdapterTest`、`LegadoRuleExpressionDispatcherTest`、`LegadoSourceRuleParserTest`、`LegadoSourceRulePreparerTest` 共8个测试源显式类型/修复 import 与 raw regex string；另修复 OkHttp transport fixtures 的 CRLF、重复 test 名及无效 Brotli encoder 引用，改用静态 Brotli fixture。静态回读确认 Run #207 所列源码模式已修正，但未重新编译，不能声称 compileTestKotlin 已通过。
- **错误阶段：** `LegadoDecompressInterceptor` 在关闭原 response body 后保留 IOException/CancellationException/Error；其他解压 RuntimeException 包为 IOException。`readResponse` 对 response-body stream 与 charset decode 的非取消异常包为 IOException，映射为 NETWORK；CancellationException 原样传播。`response.use`、decompressor failure close 与 active Call cancellation 共同负责资源关闭。
- **回归源码：** 新增 malformed Brotli response→NETWORK 与透明 gzip body read cancellation 测试；`OkHttpSourceRequestClientTest` 当前60项。既有 invalid response charset→NETWORK 测试保留，均未执行。
- **上游大小语义：** 当前 main 的 HTTP response `readBytes()` 与 Base64 data URI decoder 均按固定上游完整读取，不再保留本地 8 MiB cap；大 payload 会增加内存压力，这是用户明确要求上游语义兼容的安全权衡。新增大于旧 8 MiB 的 HTTP/data URI 测试源码。不要把 0944/0996 的旧 bounded-response 记录当作当前行为。
- **验证边界：** 只检查既有 Run #207 日志与 GitHub 源码回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 0998 核对 base64 data URI 的 Android Base64.DEFAULT 与 Java MIME decoder 在非法字符、padding、换行空白及 URI 语法上的差异。

## 2026-12-12 第二阶段 AnalyzeUrl decompression integration audit（0996）

- **上游合同：** `DecompressInterceptor` 仅在无显式 `Accept-Encoding` 且无 `Range` 时协商 `gzip, deflate, br`；`decompressResponse` 使用 `response.promisesBody()` 与 `ResponseBody.EMPTY` 门禁；gzip/raw-deflate/Brotli 解压后移除 `Content-Encoding`/`Content-Length`，保留 `Content-Type`。显式 `Accept-Encoding` 或 Range 不接管解压，原压缩 bytes 与 headers 保留。
- **生产复核/修正：** 当前 `LegadoDecompressInterceptor` 与上游顺序一致；将手写 HEAD/1xx/204/304 条件替换为同一 OkHttp 5.4.0 `response.promisesBody()`，并增加 `ResponseBody.EMPTY` 检查，覆盖上游 no-body 语义。Brotli decoder 依赖为 pinned `org.brotli:dec:0.1.2`。
- **回归源码：** 新增显式 `Accept-Encoding` 不解压、Brotli 静态 fixture 解压、解压后 >8 MiB 完整读取三项测试；既有 gzip 协商/解压/Content-Type/bytes/header、raw-deflate、Range 不协商不解压测试覆盖其余分支。`OkHttpSourceRequestClientTest` 当前60项，未执行。
- **边界：** 0996 当时记录的 8 MiB `maxResponseBytes` HTTP/data URI 限制已由0997按固定上游完整读取语义移除；当前透明解压后 `bodyBytes` 保存完整 entity bytes，Content-Type 保留，Content-Encoding/Length 在解压分支移除。大 payload 内存风险已明确记录。

- **历史结论 supersede：** 旧 0944 曾记载 pinned upstream 不做自定义 deflate 解压；此说法与固定 SHA 的 `DecompressInterceptor.kt` 不符，已由 0995/0996 更正。0944 的 8 MiB 安全上限结论也已由0997按用户上游兼容要求 supersede；当前不再保留 HTTP/data URI 本地 cap。
- **GitHub 验证证据：** 自动 Actions Run #207（head `11b67a6`）的 `:integration-contract:compileKotlin` 成功，但 `compileTestKotlin` 失败，因此未执行测试。失败集中在现有测试源码：AnalyzeUrlAddressResolverTest 重载歧义、多个 SourceRule/InitialPayload/Collection 测试泛型推断失败、JsonPathResultAdapterTest 缺少 `assertSame`、SourceRuleParserTest 非法转义；未报告 `OkHttpSourceRequestClientTest` 的编译错误。Run #204/#205 更早在生产 Kotlin 编译阶段失败；对应 nullable replacement、XPath session context、Cookie parser 模块边界及 public proxy API 问题已在后续 main 修正，但未由 Run #207 单独验证。以上 Actions 均为 push 自动触发，未手动重跑或取消。
- **验证边界：** 固定上游源码、OkHttp 5.4.0 与 Brotli 0.1.2 依赖对照，GitHub 修改/回读；未手动运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 0997 已完成源码修正；当前唯一下一步为 0998 核对 base64 data URI 的 Android Base64.DEFAULT 与 Java MIME decoder 差异。

## 2026-12-12 第二阶段 AnalyzeUrl transparent decompression（0995）

- **固定上游合同：** pinned `DecompressInterceptor` 只在请求未显式设置 `Accept-Encoding` 且无 `Range` 时，追加 `Accept-Encoding: gzip, deflate, br`；收到 gzip/deflate/br 时分别使用 `GZIPInputStream`、`InflaterInputStream(Inflater(true))`、`BrotliInputStream` 解压，并移除响应 `Content-Encoding` 与 `Content-Length`。若调用方显式设置编码或 Range，则不接管解压。上游解压发生在 `ResponseBody.bytes()` 之前，因此正文 bytes 是解压后的 entity bytes。
- **历史差异纠正：** 旧 0944 记录称固定上游不做自定义 deflate 解压；与 pinned `app/src/main/java/io/legado/app/help/http/DecompressInterceptor.kt` 的实际源码不符，现以固定 SHA 源码为准，0995 覆盖旧结论。此前的 bounded response 8 MiB 上限已由0997按用户上游兼容要求移除；HTTP/data URI 完整读取可能增加内存压力。
- **生产实现：** `OkHttpSourceRequestClient` 新增应用层 `LegadoDecompressInterceptor`，仅在相同门禁下协商三种编码；解压后清除 Content-Encoding/Length，保留 Content-Type，后续 `readResponse` 对解压后 bytes 完整读取并保存 bodyBytes，不设本地大小上限。`integration-contract` 添加固定上游 Brotli decoder `org.brotli:dec:0.1.2`。
- **回归源码：** 新增 gzip 协商/解压/bytes/header、raw-deflate 解压，以及 Range 请求不协商/不解压 3 项 transport 测试。Brotli 分支实现已接入但尚无本地 encoder fixture；全部测试未执行。
- **验证边界：** 固定上游 `DecompressInterceptor.kt` 与 `gradle/libs.versions.toml` 对照；GitHub 提交及回读；未运行 Gradle/单测/CI/APK，未手动启动或取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 AnalyzeUrl text response charset fallback（0994）

- **上游合同：** 固定上游 `ResponseBody.text()` 顺序为 UTF-8 BOM 清理、HTTP Content-Type charset、`EncodingDetect.getHtmlEncode`、`Charset.forName`；`getHtmlEncode` 先查精确小写 `<head>`/`</head>` bytes，未找到完整 pair 才回退大小写不敏感 head regex；`http-equiv` charset 原样返回，不 trim/截断；meta parse 异常或无声明时回退 ICU，ICU 空结果回退 UTF-8。
- **生产修正：** `LegadoResponseTextDecoder` 恢复 pinned byte-pair-first / regex-fallback 与 raw charset declaration；Android 默认 Gateway 注入固定版本 ICU4J `CharsetDetector`，确保无 header/meta 时执行真实 ICU fallback。`UrlOption.charset` 只用于请求参数编码，不覆盖响应解码。
- **回归源码：** `LegadoResponseTextDecoderTest` 当前11项，覆盖 HTTP/meta/ICU 优先级、大小写 head fallback、空 ICU fallback、精确小写 head byte 优先与非法 raw charset；未执行。
- **边界：** `bodyBytes` 保留 OkHttp 解压后的 entity bytes，不被文本解码重写；透明压缩行为由 0995/0996 单独审计。HTTP response 与 base64 data URI 均按上游完整读取，不设本地 8 MiB cap；大 payload 内存风险由0997明确记录。
- **验证边界：** 固定上游源码与 ICU 依赖对照、GitHub 回读；未运行 Gradle/单测/CI/APK。



## 2026-12-12 第二阶段 AnalyzeUrl final HTTP response status/metadata（0993）

- **上游合同：** 固定上游 `newCallResponse(retry)` 在重试额度耗尽后仍返回最终 HTTP `Response`，不会因为 4xx/5xx status 自身抛错；调用方可继续读取 body、headers 与 status。300..399 也不重试，但若 followRedirects 关闭则作为最终 Response 返回。
- **实现审计：** 当前 `OkHttpSourceRequestClient.execute` 对最终 HTTP response 统一返回 `EngineResult.Success(SourceHttpResponse)`；`readResponse` 保留 statusCode、statusMessage、最终 request URL、重复 header values、解码 body 与原始 bytes。OkHttp 自动 follow-up 后只暴露最终 response，与上游 `getResponseAwait`/`StrResponse` 使用的最终 Response 一致。未发现生产差异。
- **回归源码：** 新增 `exhaustedRetryBudgetReturnsHttpErrorResponseAsResponseData`，验证 retryCount=0 时 404 仍以成功的 transport result 携带 status 404、body 与 header 返回。`OkHttpSourceRequestClientTest` 当前47项，未执行；既有 `finalRedirectResponsePreservesFinalUrlLocationAndRepeatedHeaders` 覆盖最终 redirect URL、Location 和重复 headers。
- **验证边界：** 固定上游源码对照、GitHub 回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 0996 复核 charset 与 decompression 集成后的响应大小上限、Content-Type/headers 保留、显式 Accept-Encoding 与 Range 的端到端交互，并标记 0944 被新上游审计 supersede。

## 2026-12-12 第二阶段 AnalyzeUrl redirect response metadata / multi Set-Cookie（0992）

- **上游合同：** 固定上游 `CookieManager.saveResponse` 对每个带 CookieJar marker 的 network exchange 执行 `Cookie.parseAll(response.url, response.headers)`；Set-Cookie 多字段均参与解析。CookieStore 将 cookie name/value 写入 registrable-domain bucket，后续请求不按原始 Cookie path/Secure/source 维度隔离，而按当前 URL domain merge；这是上游行为与隐私权衡。
- **实现审计：** 当前 main 在每个 redirect exchange 的 network interceptor 中保存 `Cookie.parseAll`；后续 exchange 再加载目标 URL-domain store。`readResponse` 通过 `response.headers.names()` + `headers.values(name)` 保留最终 response 的重复 header values，并保留最终 URL/status/message/body bytes。未发现生产差异。
- **回归源码：** 扩展 `redirectResponseCookieIsSavedBeforeFollowingSameDomainRedirect`，302 响应含两个独立 Set-Cookie 字段，验证 follow-up 请求同时携带 `sid` 与 `theme`。`OkHttpSourceRequestClientTest` 当前46项，未执行。
- **安全说明：** registrable-domain CookieStore 以 name/value 共享 Cookie，忽略 Cookie 原有 path/Secure 限制，会跨同 registrable domain 的书源/路径共享；这是 pinned upstream compatibility 行为，不是浏览器标准 CookieJar 隔离模型。
- **验证边界：** 固定上游源码对照、GitHub 回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 0993 审计 response metadata、重复响应头和 redirect 最终响应/错误状态的边界。

## 2026-12-12 第二阶段 AnalyzeUrl redirect follow-up method/body/header（0991）

- **上游合同：** 固定上游与本地均锁定 OkHttp 5.4.0。默认 `followRedirects` 与 `followSslRedirects` 均开启；URL option false 同时关闭。OkHttp follow-up 对 POST 的 301/302/303 改为 GET 并移除 body；307/308 保留 method/body。跨 host 时 OkHttp 剥离 Authorization 等敏感头；显式 Cookie header 与 CookieStore network interceptor 合并逻辑继续生效，目标 URL-domain Cookie 在 follow-up exchange 重新加载。Pinned `followSslRedirects=true` 允许 HTTPS→HTTP downgrade。
- **实现审计：** 当前 `OkHttpSourceRequestClient` 与上游 OkHttp 版本一致，默认与 per-request redirect builder 配置一致；不自行重写 follow-up method/header 逻辑，交由相同 OkHttp 版本处理。既有测试覆盖跨 host Authorization 移除、显式 Cookie 保留、proxy 路由跨 redirect 与 URL-domain Cookie 不泄漏。
- **回归源码：** 新增 `redirectFollowUpMatchesPinnedOkHttpPostMethodAndBodyRules`，本地 loopback fixture 覆盖 302 POST→GET/body drop 与 307 POST/body preserve。`OkHttpSourceRequestClientTest` 当前46项，未执行；本轮无生产代码修改。
- **验证边界：** 固定上游版本/源码对照、GitHub 回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 0992 核对 redirect chain 的响应元数据/Set-Cookie 多值解析与跨协议跳转后的 Cookie 域作用域。

## 2026-12-12 第二阶段 AnalyzeUrl CookieStore redirect 生命周期（0990）

- **上游合同：** 固定上游 `AnalyzeUrl.setCookie` 先按 `source.getKey()`/初始最终 URL 域读取 CookieStore，再合并显式 Cookie；`HttpHelper` network interceptor 对每个 exchange 按当前请求 URL 域再次加载 Cookie，存储 Cookie 覆盖请求 header 同名项；只有 CookieJar marker 存在时才保存当前 exchange 的 response cookies。`CookieManager.saveResponse` 在每个 redirect exchange 结束后执行，因此 302 的 Set-Cookie 可供 follow-up exchange 使用。
- **实现审计：** 当前 main 的 `SourceRequestFactory.cookieStoreKey` 对非 URL source key 透传；transport network interceptor 先 merge synthetic source cookie + explicit header，再 merge 当前 URL-domain cookie，清除内部 tag 防止 source-key cookie 被重复注入；每个 redirect exchange 重新 load URL-domain cookie；marker 仅控制 save，关闭保存时仍加载已有 CookieStore；每个带 marker 的 exchange 保存 Cookie.parseAll 结果。SharedPreferences jar 保留 persistent/session 分层、session 覆盖 persistent、4096 字符裁剪、上游空值/null/key merge/remove 语义。未发现生产代码差异。
- **回归源码：** 新增 `redirectResponseCookieIsSavedBeforeFollowingSameDomainRedirect`，用同域 302 设置 `sid=from-redirect`，验证第二次请求带上该 Cookie。`OkHttpSourceRequestClientTest` 当前45项，未执行。既有测试覆盖跨域 URL-domain Cookie 不泄漏、显式 source Cookie 保留、synthetic source namespace 与请求域 Cookie 合并、CookieJar marker 行为。
- **边界：** WebView Android CookieManager 同步/回写属于第三阶段 WebView host；本轮不改原版 APK/data，不运行 Gradle/单测/CI/APK，不启动/取消 CI，不修改 workflow，不使用服务器。
- **下一步：** 0991 核对 redirect follow-up 的请求头保留/剥离、POST method/body 转换与 HTTPS→HTTP 行为。

## 2026-12-12 第二阶段 AnalyzeUrl status retry 与 response body 时序（0989）

- **上游合同：** 固定上游 `OkHttpUtils.newCallResponse(retry)` 先等待 HTTP `Response`，若 `response.isSuccessful`（2xx）、status 属于 300..399 或 retriesRemaining 为0则直接返回；否则关闭未消费的 Response 并扣减 retry，再发起下一次请求。IO failure 由 `await()` 抛出，不进入 status retry loop。
- **生产修正：** 本地此前在 `awaitResponse` callback 内先消费完整 body，返回 `SourceHttpResponse` 后才按 status 重试；retryable 4xx/5xx body 若 Content-Length 截断，会先抛 NETWORK 而错过上游的 status retry。现新增 `awaitResponseWithRetry`，在 callback 收到 Response 后先检查 status；retry response 直接 close、不读 body，再 enqueue 下一次；最终 response 才读取 body。保留 `retryCount.coerceAtLeast(0)`、CancellationException 传播及 cancellation 对当前 active Call 的 cancel。
- **回归源码：** 新增 `retriesRetryableStatusBeforeConsumingTruncatedErrorBody`：第一次返回带截断 body 的 503，第二次返回 200，验证 status retry 发生在 body consumption 之前。`OkHttpSourceRequestClientTest` 当前44项，未执行。
- **分流核对：** 固定上游 `getStrResponseAwait(type != null)` 走 `getByteArrayAwait()` 并输出小写 hex；gateway 保留 URL-option js，但跳过 bodyJs/WebView；普通响应在 XML 缺 prolog 时先加 prolog 并跳过 bodyJs，否则才执行 bodyJs。现有 gateway/transport 测试已覆盖 type 原始 bytes、hex、XML/bodyJs 优先级与文本 bytes 保留；本轮未发现额外生产差异。
- **验证边界：** 固定上游源码对照、GitHub 修改与回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 0990 对照 AnalyzeUrl 请求执行与 CookieStore/响应关闭生命周期，审计重定向链上的 cookie 注入/保存、取消与资源释放边界。

## 2026-12-12 第二阶段 AnalyzeUrl URL-option 字段与请求构造时序（0988）

- **上游合同：** 固定上游 `UrlOption.getHeaderMap()` 返回任意 `Map<*, *>`；`AnalyzeUrl.analyzeUrl()` 对每项执行 `headerMap[key.toString()] = value.toString()`。因此嵌套 object/array header value 不应被拒绝，而应先按上游 `MapDeserializerDoubleAsIntFix` 转成 `LinkedTreeMap`/`List`，再执行 Kotlin `toString()`（如 `{enabled=true, token=abc}`、`[1, two]`）；JSON null 转为 `"null"`。
- **生产修正：** `LegadoUrlResolver.parseHeaders` 按上游 `Map<String, Any>` 的 Gson 数值策略构造嵌套 `LinkedTreeMap`/`List`，再执行 Kotlin `toString()`；URL-option malformed JSON 与 headers 非 object/无效 JSON 字符串按上游忽略，StringJsonDeserializer 风格字段将 object/array 转为 JSON 文本，非 numeric retry 回退默认0，serverID/webViewDelayTime Long 字段类型错误使整个 UrlOption 失效。另对照 `BaseSource.getHeaderMap()`：source header 的 primitive 使用 `asString`、object/array 使用 compact JSON，malformed source-header JSON 忽略，null header value 在 request factory 处失败；精确大小写 header merge 与 transport `addHeader` 行为不变。
- **回归源码：** `LegadoUrlResolverTest` 当前41项，覆盖 nested Map/List toString、malformed URL options/header、StringJsonDeserializer object/array 和 invalid Long options；`SourceRequestFactoryTest` 当前34项，覆盖 source-header numeric/boolean/object/array coercion、malformed JSON fallback 与 null value fail。均未执行。
- **字段核对：** 对照固定上游 `AnalyzeUrl.kt` / `AnalyzeUrlNetworkOptions.kt`，复核 method POST/HEAD/other→GET、body JSON/XML/form/blank 与 exact `Content-Type`、retry default 0/负数 transport clamp、timeout read/call timeout、nullable followRedirects、charset/escape、dnsIp/resolveIp、origin/serverID。当前静态实现与已接入 transport 顺序一致，未发现其他静态 URL-option 差异。`webViewDelayTime` 只对 WebView 执行路径生效，WebView/WebJS 宿主继续归第三阶段。
- **验证边界：** 固定上游源码对照、GitHub 修改与回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 0989 对照 AnalyzeUrl response/status/retry 与 type/non-type 分流，核验请求完成后的重试条件、bodyJs/XML 优先级、二进制 hex 和响应原始字节保留。

## 2026-12-12 第二阶段 fail-closed 盘点与上游边界修正（0987）

- **AnalyzeUrl method：** 固定上游 `AnalyzeUrl` 只识别 POST/HEAD，其他 method 字符串一律回退 GET。`SourceRequestFactory` 原先额外接受 PUT/PATCH/PROPPATCH/REPORT 并拒绝 DELETE/OPTIONS；现改为 POST、HEAD（type response 下 HEAD→GET）、其他→GET。`SourceRequestFactoryTest` 保持33项，未知 method 测试改为验证 GET fallback。
- **AnalyzeByRegex scalar capture：** 固定上游 `getElement` 对 null optional capture 通过 `!!` 抛 NPE；collection `getElements` 用 `orEmpty()`。本地 scalar 之前返回 typed PARSE，现通过 `LegadoUpstreamNullCaptureException : NullPointerException` 在 regex evaluator 和 dispatcher 两层原样传播；collection 继续输出空字符串。新增 evaluator/dispatcher 对照测试，regex test 27项、dispatcher test 79项。
- **Fail-closed 分类：** 空白/畸形规则、缺失 source 字段、初始 payload 类型不符、无效 URL 与 transport protocol、未知 PPRule type 均属输入/配置校验；单段静态解析器、XPath-only、string collection adapter 的限制属于便捷适配 API，完整 SourceRule object/typed pipeline 另有入口；JS raw value、WebJS、mainJs、持久变量、URL-option script evaluator 属第三阶段 Rhino/WebView/BaseSource host binding；search/detail/TOC/content 特性属于后续阶段。混合 selector 类型门禁按各 SourceRule mode 的上游 selector engine 分界保留。
- **执行保护边界：** Regex 输入、pattern、stage、match、capture、output 与 deadline 限制仍作为独立执行保护，不在本轮 request/network parity 范围内更改；scalar null capture 则按用户要求恢复上游异常类型。
- **验证边界：** 固定上游源码对照、GitHub 修改与回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 0988 对照 AnalyzeUrl URL-option 字段与请求构造时序，核对 type、charset、body、headers、retry、redirect、timeout、DNS/proxy 的上游默认值与边界。

## 2026-12-12 第二阶段 AnalyzeRule.getElement 标量 replacement 时序（0986）

- **上游合同：** 固定上游 `getElement` 在每段 mode dispatch 之后，如 `sourceRule.replaceRegex` 非空，则对 `result.toString()` 执行 replacement；因此 null 结果也会以字符串 `null` 进入 replacement。普通 `##regex##replacement` 全局替换；第三个 `##` 触发 first-match，且返回被替换的首个匹配子串，不保留输入前后缀。
- **实现审计：** 当前 `evaluateSourceRuleElement` 顺序为 `prepare(@put/makeUpRule) → null gate → mode dispatch → value.toString() → PreparedLegadoSourceRule.applyReplacement`；`replaceSourceRule` 的全局/first-match 行为与固定上游一致。`@put` 和 makeUpRule 仍在 null gate 前执行；mode result 为 null 时跳过 selector，但后续 @put 仍执行。无生产代码缺口。
- **回归源码：** 新增 `getElementAppliesReplacementToStringifiedNativeAndNullResults`，覆盖全局替换、first-match 子串返回和 null→`"null"` replacement；`LegadoRuleExpressionDispatcherTest` 当前78项，未执行。
- **验证边界：** 固定上游源码对照、GitHub 回读；本轮无生产代码修改；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 0987 盘点第二阶段 AnalyzeRule/AnalyzeUrl 当前全部 fail-closed 与 UNSUPPORTED_RULE 分支，区分引擎本身缺口与第三阶段 Rhino/WebView/BaseSource 宿主能力。

## 2026-12-12 第二阶段 AnalyzeRule.getElement 标量 WebJS 解码（0985）

- **上游合同：** 固定上游 `AnalyzeRule.getElement` 的 `Mode.WebJs` 分支调用 `GSON.fromJsonObject<Map<String, Any?>>(getWebJsResult(...)).getOrNull()`。Malformed JSON、非 object 根节点及 JSON null 均得到 null 中间值；后续 SourceRule 段仍先执行 `putRule`，再因 result null 跳过 selector；最终返回 null。
- **实现：** `decodeWebJsElementResult` 对 JSON object 解码为 Map，其余所有 parse/root shape 结果映射为 `EngineResult.Success(null)`，不再将上游 getOrNull 语义升级为 PARSE/UNSUPPORTED_RULE。WebJS host callback 自身返回 Failure 仍传播；抛出 CancellationException 仍原样传播。
- **回归源码：** 新增 `webJsGetElementMalformedOrNonObjectJsonMatchesUpstreamNullResult`，覆盖 malformed JSON 与 array root；`LegadoRuleExpressionDispatcherTest` 当前78项，未执行。
- **验证边界：** 固定上游源码对照、GitHub 修改与回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 0986 继续核对 getElement 标量路径中 replacement suffix、null 中间值和 mode-specific 原生结果的处理时序。

## 2026-12-12 第二阶段 AnalyzeRule scalar getElement WebJS decode parity（0985）

- **0985（标量 getElement WebJS 解码）：** 固定上游 AnalyzeRule.getElement 的 WebJS 分支使用 GSON.fromJsonObject<Map<String, Any?>>(..).getOrNull()；malformed JSON、array/scalar root、JSON null 均返回 null 中间值，不抛 PARSE/UNSUPPORTED failure。此前本地 decodeWebJsElementResult 对 malformed JSON 返回 PARSE、非 object 返回 UNSUPPORTED_RULE。现统一为 Success(null)，后续 SourceRule 段仍先执行 @put，再按 null 跳过 selector；WebJS host callback 自身 Failure 与 CancellationException 传播边界保持不变。
- **回归源码：** 新增/扩展 LegadoRuleExpressionDispatcherTest.webJsGetElementMalformedOrNonObjectJsonMatchesUpstreamNullResult，覆盖 malformed JSON、array root 与 JSON null；该文件当前77项测试源码，未执行。
- **验证边界：** 固定上游源码对照与 GitHub 回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 0986 审计 AnalyzeRule.getElement 标量路径与 getElements collection 路径的 CSS/XPath/JSON/Regex/JS/WebJS mode-specific 返回类型、replacement 后类型和中间值语义。

## 2026-12-12 第二阶段 AnalyzeRule collection-root Array/NOT_FOUND final unwrap（0984）

- **上游合同：** 固定上游 `getElements` 最终分支对 Java Array 逐项过滤 null/`Scriptable.NOT_FOUND` 并创建新 ArrayList；顶层 Scriptable.NOT_FOUND 不匹配 List/Array/NativeArray 分支，返回空集合。NativeArray 则按长度读取、过滤并创建新列表。
- **实现审计：** 本地 `JavaScriptValue` 的 Array 分支通过 `toList()` 后过滤，必然返回新 List；顶层 `Scriptable.NOT_FOUND` 作为非集合值返回空 List。0983 已对齐普通 List identity；NativeArray wrapper 仍只在宿主确认精确 Rhino 类型后构建，后续阶段使用原始对象，最终再读取。
- **回归源码：** 新增 Java Array 含 null/NOT_FOUND 时过滤并确认返回副本，以及顶层 NOT_FOUND 返回空集合两项测试；`LegadoCollectionPipelineEvaluatorTest` 当前35项。未执行。
- **验证边界：** 固定上游源码对照与 GitHub 回读；本轮无生产代码修改；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 0986 审计 AnalyzeRule.getElement 与 getElements 的 CSS/XPath/JSON/Regex/JS/WebJS mode-specific 返回类型、replacement 后类型和中间值语义。

## 2026-12-12 第二阶段 collection-root final unwrap parity audit（0984）

- **0984（固定上游最终解包核验）：** 对照 AnalyzeRule.getElements 确认当前 main 的最终 unwrap 与上游一致：干净 List 原样返回；含 null/Scriptable.NOT_FOUND 时按 identity 过滤并复制；Java Array 始终创建新 List；精确识别的 HtmlUnit Rhino NativeArray 保留原对象给后续 JS stage，并在全部 stage 结束后读取最终元素；null 与 NOT_FOUND 被过滤；标量/普通对象返回空集合。CSS Elements、XPath JXNode、JSON values、Regex capture rows、WebJS nullable object maps 各自保留原生 collection 形态。
- **结果：** 当前 main 已覆盖，无需新增生产代码。LegadoCollectionStageValueTest 11 项、LegadoCollectionPipelineEvaluatorTest 35 项包含对应回归源码；未运行。
- **验证边界：** 固定上游源码对照与 GitHub 回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 0985 盘点第二阶段 AnalyzeRule/AnalyzeUrl 所有 fail-closed/UNSUPPORTED_RULE 分支，区分纯引擎缺口与第三阶段 Rhino/WebView/BaseSource 宿主能力。

## 2026-12-12 第二阶段 AnalyzeRule collection-root 最终 List identity（0983）

- **上游合同：** 固定上游 `AnalyzeRule.getElements`：当最终值是 List 且不含 null/`Scriptable.NOT_FOUND` 时，直接返回同一 List 实例；只有需要过滤时才 `mapNotNull`。Java Array 总是创建新 List，NativeArray 总是逐项读取并创建新 ArrayList；标量/普通对象返回空集合。
- **实现：** `LegadoCollectionStageValue.unwrapFinalValues` 保留 CSS `Elements`、XPath/JSON/Regex/WebJS Lists 和原始 JS List 的身份；无 null/NOT_FOUND 时直接返回原 List，需过滤才创建新 List。CSS 不再调用 `toList()`。Java Array 仍复制，NativeArray 仍延迟到最终 unwrap 读取；后续 JS stage 继续收到原始 NativeArray host object。
- **回归源码：** JS List 无过滤时 `assertSame` 原对象；CSS collection 断言最终对象仍为 Jsoup `Elements`。`LegadoCollectionPipelineEvaluatorTest` 当前33项，未执行。
- **验证边界：** 固定上游源码对照、GitHub 修改与回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 0985 盘点第二阶段 AnalyzeRule/AnalyzeUrl 的全部 fail-closed/UNSUPPORTED_RULE 分支，区分纯引擎缺口与第三阶段宿主能力。

## 2026-12-12 第二阶段 AnalyzeRule collection-root WebJS JSON 结果（0982）

- **上游合同：** 固定上游 `AnalyzeRule.getElements` 的 WebJS 分支执行 `GSON.fromJsonArray<Map<String, Any?>>(getWebJsResult(...)).getOrNull()`。解析失败、根节点非数组或数组项无法反序列化为 Map 时，`getOrNull()` 产生 null 中间值；后续阶段按 `result ?: continue` 跳过 selector，最终 public `getElements` 返回空列表。JSON 数组内的 null 项则留在 List 中，最终 unwrap 才过滤。
- **实现：** `LegadoSourceRuleContext.evaluateWebJavaScriptObjects` 返回 nullable list；JSON 解析失败/非数组/不兼容元素映射为 `EngineResult.Success(null)`，JSON null 项保留为 null。`LegadoCollectionStageValue.WebJavaScriptObjects` 保留 nullable typed payload，下一阶段可收到 null，最终 unwrap 将 null stage 映射为空列表并过滤列表内 null。WebJS host callback 自身 Failure 仍作为 typed Failure 传播；CancellationException 原样传播。
- **回归源码：** 新增 malformed JSON→null final result、array null entry→final filter、WebJS CancellationException 原样传播 3 项测试；`LegadoCollectionPipelineEvaluatorTest` 当前32项，未执行。
- **验证边界：** 固定上游源码对照、GitHub 修改与回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 0983 复核 collection-root JavaScript Array/NativeArray/Scriptable.NOT_FOUND 的最终解包边界及 host wrapper 身份保留。

## 2026-12-12 第二阶段 AnalyzeRule collection-root `getElements` `@put` 语义（0981）

- **上游合同：** 固定上游 `AnalyzeRule.SourceRule.putMap` 是 `HashMap<String,String>`；`getElements` 对每个 SourceRule 先 `putRule`，之后才检查当前 payload 是否为 null。`putRule` 对每个值调用 `getString(valueRule)`；null/空/空白规则最终得到空字符串并写入变量，不会进入 nested selector evaluator。Collection-root 不调用 `makeUpRule`，因此 `@get`、`{{...}}`、capture token 和 `##replacement` 仍作为原始规则交给对应 mode，不执行展开或 replacement。
- **实现：** `LegadoSourceRuleParser.parseSingle` 的 `putValues` 从 `LinkedHashMap` 改为 `HashMap`，匹配上游 map iteration；JSON null 值投影为空字符串；`LegadoSourceRulePreparer.applyPutValues` 对空白 valueRule 直接写空字符串，不调用 nested callback。保留每段 @put 在 null payload 检查前执行、所有 @put/nested getString 使用原始 typed AnalyzeRule content、collection stage selector 使用前一段原生 payload 的现有路径。
- **回归源码：** `LegadoCollectionPipelineEvaluatorTest` 新增 HashMap 迭代顺序测试和 null value/空白规则不触发 nested evaluator 测试，当前29项；已有测试继续覆盖 raw `##` suffix、makeUpRule token 字面保留、initial payload 原始对象身份、跨 mode typed payload、null 中间结果、callback Failure 与 CancellationException。未执行。
- **验证边界：** 固定上游源码对照、GitHub 修改与回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 0982 审计 WebJS collection JSON 解码、null/无效数组返回与后续 typed stage 的上游边界。

## 2026-12-12 第二阶段 AnalyzeUrl 双花括号脚本与 SourceRule 模板分界（0980）

- **上游合同：** 固定上游 `AnalyzeUrl.init()` 依次执行 `analyzeJs()` 与 `replaceKeyPageJs()`；后者对 URL 规则中的每个 `{{...}}` 调用 `evalJS`，不根据 `- 当前主线补充：0971 已核对 nested getString(ruleList) 默认 isUrl=false/unescape=true；nested 结果先自身 HTML4 unescape、保持相对 URL；outer string/URL 再各自完成最终 unescape，outer URL 最后才做 baseUrl/redirectUrl 处理。已修正 KDoc 并新增2项测试源码；未运行 Gradle/单测/CI。

- 当前主线补充：0972 已将 context-enabled outer scalar URL 接入完整 SourceRule 链；Default URL selector 使用 getString0 首项语义，XPath/JSON 保持 getString 合并语义；无 context 的 static URL 路径也按 SourceRule mode 区分首项与合并；nested 仍使用默认非 URL/unescape 行为，outer 最后解码和 URL 归一化。新增4项 dispatcher 测试源码（累计70项），未运行 Gradle/单测/CI。

- 当前主线补充：0973 已将 context-enabled getStringList(isUrl=true) 接入完整多段 SourceRule pipeline，按上游顺序执行 @put、makeUpRule（@get/nested/JS 插值）、selector/JS/WebJS；每段后对 List 每项或标量 String 应用 replacement。最终 String 按换行拆分，最后才按 redirectUrl 绝对化、过滤空结果并按首次出现顺序去重；不做 HTML4 unescape、不回退 baseUrl。无 context static path 和 initial-payload 快捷分支保持独立，collection-root getElements 不调用 makeUpRule/replacement。新增5项 dispatcher 测试源码（累计75项），未运行 Gradle/单测/CI。

 前缀切换 JSONPath。
- **实现：** `SourceHttpGateway.execute` 不再公开 `resolveJsonPathUrlTemplates` 选项，调用 `LegadoEmbeddedRuleTemplate.resolve` 时固定关闭 URL 级 JSONPath 展开；`LegadoEmbeddedUrlTemplate` 仍负责把 `{{...}}` 交给 JavaScript evaluator（保留现有明确的 `@` selector 兼容分支）。移除 Search/Explore 调用方已失效的开关参数。BookDetail、TOC、ChapterContent 和 Search/Explore 请求因此统一遵守 AnalyzeUrl URL 语义。
- **边界保留：** JSONPath/SourceRule 模板扩展仍由非 URL 字段解析器处理，包括搜索结果字段、详情字段、目录字段和正文规则字段；例如字段规则中的 `{{$.bookId}}` 仍由其 SourceDocument JSONPath 上下文解析，不受 gateway 改动影响。
- **回归源码：** 将 `SourceHttpGatewayTest` 中原本显式传 `resolveJsonPathUrlTemplates=false` 的 `{{$.filter}}` 测试改为默认 gateway 调用，并更名为 `analyzeUrlDollarTemplateIsEvaluatedAsJavaScriptNotJsonPathByDefault`；验证脚本接收 `$.filter` 且请求 URL 使用 JS 结果。此为测试覆盖范围调整，不声称新增测试已执行。
- **验证边界：** GitHub 源码审查、固定上游对照、修改及回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 0981 继续对齐 AnalyzeUrl `@js`、内嵌 `{{...}}`、URL-option `js` 的执行顺序、result/baseUrl 绑定与 page token 时序。

## 2026-12-12 第二阶段 AnalyzeUrl URL-template entry semantics（0980）

- **0980（AnalyzeUrl 与 AnalyzeRule 模板边界）：** 固定上游 AnalyzeUrl.replaceKeyPageJs 在所有 AnalyzeUrl URL 请求上把 {{...}} 作为 JavaScript 执行；JSONPath 模板展开属于上游 AnalyzeRule/parser 阶段，不应在 gateway 将 URL 字符串作为 JSON 文档再次解析。
- **实现：** SourceHttpGateway 与 LegadoEmbeddedRuleTemplate 的 evaluator overload 默认关闭 resolveJsonPathUrlTemplates；SourceSearchService/SourceExploreService 原本已关闭，SourceBookDetailService、SourceTocService、SourceChapterContentService 现在也显式关闭。Parser 使用的 source+runtime overload 仍保留 JSONPath 扩展，以便在拿到上游 result body 时先处理 bookList/bookInfo/TOC/content 字段。
- **回归源码：** 新增 SourceHttpGatewayTest.defaultAnalyzeUrlDoubleBraceExpressionsUseJavaScriptNotJsonPath，SourceHttpGatewayTest 当前24项，未执行。
- **验证边界：** 固定上游源码对照、GitHub 修改与回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。测试源码不等于通过。
- **下一步：** 0981 核对 collection-root getElements 多段 SourceRule 的 @put/makeUpRule token、replacement suffix、raw payload、typed selector 输出与错误/取消顺序，按固定上游补齐真实缺口。

## 2026-12-12 第二阶段 AnalyzeUrl URL reference resolution parity（0979）

- **0979（固定上游 URL 解析语义）：** 对照 pinned NetworkUtils.getAbsoluteURL/getBaseUrl，新建 LegadoAnalyzeUrlAddressResolver，按 java.net.URL 的 reference resolution 实现 absolute HTTP(S)、base64 data URL、javascript 特殊返回、relative path、query-only、fragment-only、invalid base fallback 及 base origin 提取。LegadoUrlResolver 不再将 URL parsing 与 HTTP transport policy 混为一体；data URL 即使缺 type 也先保留解析结果，type/base64 约束由 request factory 执行。
- **Transport gate：** SourceRequestFactory 在 URL-option js 与 query/form encoding 之后，才要求最终目的地为 HTTP(S)。按用户明确的 upstream parity 要求，不再拒绝来源 URL 中的 userinfo；OkHttp 将按 URL 语义处理凭据。此项有明确隐私风险：导入来源中的 URL 凭据可能随请求发送。外部不可信链接仍使用严格 WebUrlResolver，不改变该边界。为保留 AnalyzeUrl escape 的 `%uXXXX` legacy encoding，factory 仅在校验副本中将 `%u` mask 为 `%25u`，实际 request URL 不改写。
- **回归源码：** 新增 LegadoAnalyzeUrlAddressResolverTest 5 项；更新 LegadoUrlResolverTest 38 项、SourceRequestFactoryTest 33 项。覆盖 query/fragment-only、invalid base、javascript、data URL、credentialed origin、HTTP-only transport gate 与 escape 编码。未执行。
- **验证边界：** 仅固定上游源码对照、GitHub 修改与回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。测试源码不等于通过。
- **下一步：** 0980 审计所有 SourceHttpGateway 调用方的 URL 预处理模式，区分 AnalyzeUrl `{{...}}` JavaScript 与非搜索字段的 JSONPath/SourceRule 模板扩展，并按上游调用点校准。

## 2026-12-12 第二阶段 AnalyzeUrl resolved baseUrl script lifecycle（0978）

- **0978（URL-option js/bodyJs 的 baseUrl 上下文）：** 固定上游 AnalyzeUrl.analyzeUrl 先用 NetworkUtils.getAbsoluteURL 得到初始 URL，再用 NetworkUtils.getBaseUrl(url) 更新 baseUrl，随后才执行 URL-option js；bodyJs 在请求完成后仍使用同一个更新后的 baseUrl。本地先前 RhinoEmbeddedUrlScriptEvaluator 对所有阶段固定绑定 source.baseUrl，绝对跨域 URL 会拿到错误的 host origin。
- **实现：** LegadoResolvedUrl 新增可选 baseUrl 字段（追加到构造参数末尾，保留既有位置参数兼容），resolver 在 HTTP(S) URL 解析后记录 scheme://authority；LegadoEmbeddedScriptEvaluator.evaluateWithContext 新增默认兼容入口，Android Rhino adapter 用传入 baseUrl 建立 bindings；gateway 对 URL-option js 与 bodyJs 传递解析后 baseUrl。@js 与前置 {{...}} 仍在 URL 解析前运行，继续使用 source.baseUrl。并移除 URL-option js 返回值的 trim，保持上游 .toString() 原样赋值。
- **回归源码：** 新增 SourceHttpGatewayTest.urlOptionJsAndBodyJsReceiveBaseUrlUpdatedFromResolvedRequestUrl 与 RhinoEmbeddedUrlScriptEvaluatorTest.usesAnalyzeUrlResolvedOriginForOptionScripts；测试源码计数分别为 23、2，未执行。
- **验证边界：** 固定上游源码对照、GitHub 修改与回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。不能将测试源码视为通过。
- **下一步：** 0979 审计 AnalyzeUrl URL 解析与固定上游 NetworkUtils.getAbsoluteURL 的相对/查询/fragment/scheme/userinfo 边界，并将 URL 解析合同与网络层 HTTP(S) transport gate 分开处理。

## 2026-12-12 第二阶段 AnalyzeUrl escape charset 与 query 单次编码（0977）

- **0977（AnalyzeUrl 请求编码语义纠正）：** 固定上游 `AnalyzeUrl.encodeParams` 将 `charset` 用于 query/form 编码；响应正文 `ResponseBody.text()` 不读取该选项，仍执行 BOM→HTTP Content-Type charset→HTML meta/ICU 检测。精确小写 `escape` 是合法编码模式，不是响应 charset；删除 `LegadoUrlResolver` 中错误的 unsupported gate。
- **URL 编码时序：** resolver 保留 URI-safe `url` 与绝对化后 raw-query `urlForScript`；request factory 现在优先消费 raw-query URL，使 URL-option JS 后的 query/form 只经过一次 charset 编码。JS 返回非 null 时 gateway 清空旧 raw-query 输入并使用脚本返回 URL，仍由 factory 编码一次。此举避免 `escape` 的 `%uXXXX` 再次被百分号转义，同时维持普通 charset 的 already-encoded 语义。
- **过时测试修正：** 删除“DNS/resolveIp/type 尚不支持”的错误断言；这些选项已在当前 main 分别由 0922/0924 实现。保留既有 DNS alias 矩阵，新增 binary type 解析断言；新增 resolver→factory `escape` 单次编码测试。测试源码计数：`LegadoUrlResolverTest` 37 项、`SourceRequestFactoryTest` 31 项。
- **验证边界：** 仅固定上游源码对照、GitHub 源码修改与回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。测试源码不等于通过。
- **下一步：** 0981 核对 collection-root getElements 多段 SourceRule 的 @put/makeUpRule token、replacement suffix、raw payload、typed selector 输出与错误/取消顺序。

## 2026-12-12 第二阶段书源规则字段投影去重（0976）

- **0976（SourceRule JSON string-field projection 去重）：** 对照 `SourceRuleResolver.resolveObject` 与 `SelectorLegadoRuleRuntime.evaluate`，确认两处重复解析 JSON object 并将 string primitive 字段映射为规则名/表达式；number、boolean、null、nested object 均不作为执行规则。抽取 `SourceRuleObject.parseStringFields(rawJson)`，供规则对象解析、对象有效性检查和 selector runtime 共用；两处调用方继续保留各自的 stage/source 错误上下文。
- **回归源码：** 新增 `SourceRuleResolverTest.projectsOnlyStringValuedFieldsFromImportedRuleJson`，覆盖 string、number、boolean、nested object、null 混合字段。该测试文件当前 7 项，未执行。
- **URL 差异审计：** `LegadoAnalyzeRuleUrl.getAbsoluteUrl` 对齐 pinned upstream `NetworkUtils.getAbsoluteURL`，保留相对路径、data/javascript 和解析失败的宽松返回；`WebUrlResolver` 用于不可信链接的请求目的地校验，限制为无凭据 HTTP(S)。两者目的与接受范围不同，明确保留，不机械合并。SelectorRuleEvaluator 的 type switch 也继续作为基础 selector facade，不替代 SourceRule mode-specific dispatcher。
- **验证边界：** 仅源码审查、修改与 GitHub 回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。全仓库重复逻辑审查仍未完成。
- **当前优先级：** 用户已明确停止重复代码审查/去重，继续完成第二阶段 AnalyzeRule/AnalyzeUrl。0977 修正 escape charset；0978 补齐 resolved baseUrl 脚本上下文；0979 对齐 URL reference resolution；0980 校准所有 gateway URL-template 入口；下一步 0981 审计 collection-root getElements 多段执行语义。

## 2026-12-12 第二阶段组合表达式 reducer 去重（0975）

- **0975（dispatcher 组合表达式递归 reducer 去重）：** 对照当前 main 的 `RuleCombinationEvaluator.evaluateNestedResult` 与 `LegadoRuleExpressionDispatcher`，确认 `evaluateCombined` 和 `evaluateCollectionBranches` 各自重复实现了 top-level operator 递归、`||` fallback、`&&` flatten、`%%` interleave 以及 Failure 传播。现将两条 dispatcher 路径统一委托共享 result-aware reducer，并为其增加 `allowLeadingColonRegex` 参数，递归时持续透传给 tokenizer；集合路径仍在 leaf callback 保留 selector-first、失败后再尝试 unprefixed regex 的既有策略。此收敛也修正空组合分支：按 RuleAnalyzer 已确认语义作为空结果跳过，不再把空 selector 送入 evaluator。没有合并 `evaluateNested`（List-only、无 Failure contract）与 `evaluateNestedResult`，两者职责不同。
- **回归源码：** 新增 `RuleCombinationEvaluatorTest.resultAwareEvaluatorPropagatesLeadingColonRegexModeAcrossNestedBranches` 与 `LegadoRuleExpressionDispatcherTest.collectionCombinationSkipsEmptyBranchesThroughSharedResultReducer`。仅源码静态检查和 GitHub 回读；未运行 Gradle、单元测试、CI 或 APK，不构成通过证据。
- **保留差异：** collection regex fallback 属于 leaf dispatch，不移入通用组合 reducer；List-only reducer 与 result-aware reducer 的错误传播语义不同，暂不合并。全仓库重复逻辑审查仍未完成。
- **验证边界：** 未启动/取消 CI，未修改 workflow，未构建 APK，未使用服务器；原版 APK/数据只读。
- **下一步：** 0976 审查 AnalyzeUrl URL 归一化与 selector adapter 的跨模块重复候选；区分 pinned upstream 的宽松 URL 解析与请求目的地安全校验，不因代码相似而错误合并。

## 2026-12-12 第二阶段 getStringList URL full SourceRule chain parity（0973）

- **0973（getStringList(isUrl=true) 完整 SourceRule 链与最终 URL 处理）：** 对照固定上游 `AnalyzeRule.getStringList(ruleList, mContent, isUrl=true)`：普通内容按 cached SourceRule segments 顺序逐段执行；每段先 `@put`，再 `makeUpRule`（`@get`、nested `{{rule}}`、inline JS），随后按 WebJS/JS/JSON/XPath/Default/Regex mode 分派；Default/selector 列表保留列表结果，JS 原生值在无 replacement 时继续以原类型传给后续阶段。每段 replacement 按上游分别作用于 List 的每个 item，或对非 List 标量的 `toString()` 结果整体替换。最终 null 保持 null，String 才按换行拆成列表，List 保留元素；之后才逐项调用 `NetworkUtils.getAbsoluteURL(redirectUrl, value.toString())`，过滤空绝对 URL 并按绝对化后的首次出现顺序去重。此路径不做 HTML4 unescape，也不使用 scalar `baseUrl` fallback。`evaluateSourceRuleUrls` 在有 host context 时接入新完整 pipeline；无 context 静态 selector path 保留；NativeObject/LinkedTreeMap initial-payload 仍走专用快捷分支；collection-root `getElements` 仍独立，不调用 `makeUpRule`/replacement。新增5项 `LegadoRuleExpressionDispatcherTest` 回归源码：多段 @put+nested rule+JS list replacement/typed pass-through/去重；@get 在 JS 中展开并拆分 String；标量 String replacement 后拆分且不 HTML-unescape；WebJS JSON string-array 与原始 String fallback；context 下空 selector 仍为空列表。测试源码计数 75 项。未运行 Gradle/单测/CI。
- **验证边界：** 已更新 URL-list dispatcher 与测试源码；仅完成固定上游静态对照和 GitHub 文件回读，未运行 Gradle/单测/CI/APK。未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 0974 审计固定上游 `getStringList` 的 NativeObject/LinkedTreeMap initial-payload 快捷分支与 context-enabled URL-list dispatcher 边界，包括 first-SourceRule-only、属性/JSON/JS 分派、空值/标量/List 转换、contentIsJson 与 session cache；补充针对性回归测试。保持 collection-root `getElements` 不调用 `makeUpRule`/replacement，不进入 Rhino/BaseSource。

## 2026-12-12 第二阶段 outer scalar URL full SourceRule chain parity（0972）

- **0972（outer scalar URL 完整 SourceRule 链与 mode-specific getString0）：** 在固定上游 AnalyzeRule.getString 对照下，补齐 context-enabled outer URL 路径：evaluateSourceRuleUrl 在有 LegadoSourceRuleContext 时转入完整 scalar SourceRule pipeline，支持 nested rule、@put/@get、inline JS、逐段 replacement 和 typed initial payload；无 context 时保留既有 static selector-only 路径。evaluateSourceRuleString 增加 isUrl/baseUrl/redirectUrl 参数；outer URL 的 Default mode 采用 getString0 语义只取首项，XPath/JSON/JS/WebJS 保持各自 getString 语义（XPath/JSON 多结果仍按换行合并），nested getString 仍按默认 isUrl=false/unescape=true，不提前绝对化；整条 outer pipeline 结束后只执行 outer HTML4 unescape，再执行 baseUrl fallback 或 redirectUrl resolution。新增4项 dispatcher 回归测试：nested dynamic rule 返回 CSS selector 后由 outer URL 提取首个 href；Default URL 与普通 string 的多结果差异；XPath URL 模式仍保留 getString 多结果合并。LegadoRuleExpressionDispatcherTest 70 项。未运行 Gradle/单测/CI。
- **验证边界：** 已修改 scalar dispatcher 并新增4项测试源码；仅完成固定上游源码静态对照，未运行 Gradle/单测/CI/APK。未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 0973 审计并补齐 getStringList(isUrl=true) 的完整 SourceRule 链：多段 nested/@put/@get/JS/replacement 的执行顺序、每段 list/string replacement、URL absolute resolution 后去重与顺序；保持空列表不回退 baseUrl，并与 collection-root getElements 严格分离。

## 2026-12-12 第二阶段 nested getString HTML unescape and URL mode parity（0971）

- **0971（nested getString(ruleList) 默认 URL/unescape 语义与 outer scalar 顺序）：** 对照固定上游 SourceRule.makeUpRule 与 AnalyzeRule.getString(ruleList, mContent=null, isUrl=false, unescape=true)，确认 nested {{rule}} 调用不继承 outer URL mode：nested getString 先在原始 AnalyzeRule content 上完成自身规则、replacement 与一次 HTML4 unescape，但不做 URL absolute resolution；outer scalar string 随后再做自己的最终 unescape，outer URL 路径则在自己的 unescape 后才执行 baseUrl fallback / redirectUrl resolution。因此嵌套结果可能经历两次有序 unescape，这不是重复错误；URL normalization 只能发生在 outer URL 层。修正 LegadoSourceRuleContext KDoc，明确 nested callback 必须返回 isUrl=false/unescape=true 的 nested getString 结果，避免把 URL normalization 提前到 nested callback。新增 dispatcher 回归测试，验证 nested unescape 后的 &lt; 经 outer scalar unescape 变为 <；新增 URL adapter 回归测试，验证 nested 已解码的相对 URL 在 outer URL unescape 后再按 redirectUrl 绝对化。测试源码计数：LegadoRuleExpressionDispatcherTest 66 项、LegadoAnalyzeRuleUrlTest 11 项。当前 dynamic/nested SourceRule 尚未接入完整 outer URL dispatcher，仍按现有 fail-closed 边界；本次不宣称该端到端能力已完成。
- **验证边界：** 已对照固定上游源码并更新 KDoc、增加2项回归测试源码；未运行 Gradle/单测/CI/APK。未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。
- **下一步：** 0972 审计并补齐 outer scalar URL 的完整 SourceRule 链：保留 nested getString 默认 isUrl=false，outer isUrl=true 的 Default selector 使用 getString0，并在整条 outer pipeline 结束后仅执行 outer HTML4 unescape、baseUrl fallback 和 redirectUrl resolution；继续保持 collection-root 不调用 makeUpRule/replacement。

## 2026-12-12 第二阶段 nested content scope、@put 顺序与 replacement timing（0970）

- **0970（nested `{{rule}}` content scope、@put 顺序与 replacement 时机）：** 对照固定上游 `getString(ruleList)`：`@put` 先于 `makeUpRule` 执行并使用 AnalyzeRule 原始 content；随后 `makeUpRule` 的 `@get`/inline JS 使用当前 stage result，但 nested `getString(ruleList)` 不传 `mContent`，仍使用原始 content。修正 Preparer nested callback 从 current content 改用 `putContent`，并修正 scalar dispatcher 的 `putContent` 从 `document.body` 改为 `document.initialPayload?.raw ?: document.body`，保留 typed initial payload。nested callback contract 明确必须返回 nested getString 已完成自身 replacement 的结果；outer `##` suffix 在 nested 文本插入后解析，并在 outer selector 输出后应用。已有异常转 typed Failure 与 CancellationException 原样传播边界；新增 preparer 2 项（current-stage/original-content 分离、nested/outer replacement 时机）及 dispatcher 1 项（typed initial payload 传给 @put）测试源码。当前 `LegadoSourceRulePreparerTest` 25 项、`LegadoRuleExpressionDispatcherTest` 65 项；未运行 Gradle/单测/CI。
- **验证边界：** 已修改 preparer/context contract、scalar dispatcher 原始 payload 传递和测试源码；未运行 Gradle/单测/CI/APK。未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 scalar contentIsJson propagation to SourceRule prepare（0969）

- **0969（scalar getString 传递 contentIsJson 到 makeUpRule/@put nested cache）：** 修正 `evaluateSourceRuleString` 调用 `LegadoSourceRulePreparer.prepare` 时遗漏 `contentIsJson` 的差异；此前 outer SourceRule 在 JSON 内容下执行 `@put` 时，valueRule 的 `splitSourceRuleCacheString` 可能按 DEFAULT 而非 JSON mode 缓存，导致 nested host callback 看到错误模式。现将同一 JSON 标志传入 prepare，使 `@put` ordinary string cache 与 `{{rule}}` single-rule cache 都继承上游 `AnalyzeRule.isJSON`。新增 dispatcher 回归测试：JSON 文档中的 `@put` valueRule `items` 在 host callback 读取缓存时必须为 JSON mode，并确认变量写入与后续 scalar 结果。测试源码计数：parser 24、dispatcher 64、preparer 21、collection pipeline 24。未运行 Gradle/单测/CI。
- **验证边界：** 已修改 scalar dispatcher 实现并新增1项回归测试源码；未运行 Gradle/单测/CI/APK。未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 nested rule callback cache reuse（0968）

- **0968（nested `{{rule}}` callback 与 cached SourceRule 对象复用）：** 新增4项 `LegadoSourceRulePreparerTest`：同一 Session 中重复执行嵌套 XPath rule 时，host callback 通过 `getOrCreateSingleSourceRule` 两次取得同一个 ParsedSourceRule 及同一 `executionState`；当原始规则已由 `splitSourceRuleCacheString` 缓存为多段时，nested callback 也返回并复用该既有多段列表，而不会改成单段；另覆盖 `makeUpRule` 的 nested token 与 `putRule` 的 `@put` 在 host callback 前分别预填 single-rule cache / ordinary split cache 的时机。`LegadoSourceRulePreparerTest` 21 项。未运行 Gradle/单测/CI。
- **验证边界：** 已补 nested callback cache identity/multi-stage reuse 测试源码；未运行 Gradle/单测/CI/APK。未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 nested SourceRule cache identity boundary（0967）

- **验证边界：** 已补 nested cache identity 回归测试源码；未运行 Gradle/单测/CI/APK。未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 nested @get/@put SourceRule cache wiring（0967）

- **0967（nested @get/@put 回调与共享 SourceRule cache 接线）：** 在 `LegadoSourceRulePreparer.prepare` 中，遇到 nested rule reference 时先调用 `Session.getOrCreateSingleSourceRule(rule, contentIsJson)` 再进入 host callback；`applyPutValues` 则先调用 `splitSourceRuleCacheString(valueRule, contentIsJson)`，对应上游 `putRule -> getString`，不能误用 nested single-rule cache。`contentIsJson` 已从 scalar/element/collection/initial-payload 调用链传递到 prepare/applyPutValues，确保首次 cache miss 按当前 JSON mode 解析，后续 cache hit 仍遵循 raw-rule key。更新 `LegadoSourceRuleContext` 契约，要求 host 从同一 session 读取预热后的缓存项。新增2项 preparer 测试：nested helper 只缓存单个 JSON SourceRule；@put 普通 getString 缓存保留 JSON+JS 两段。`LegadoSourceRulePreparerTest` 21 项；未运行 Gradle/单测/CI，不能视为通过。
## 2026-12-12 第二阶段 cached SourceRule mutable replacement state（0966）

- **0966（缓存 SourceRule 的 mutable replacement execution state）：** 为每个 `ParsedLegadoSourceRule` 增加独立 `LegadoSourceRuleExecutionState`，由缓存中的 parsed 对象持有；`LegadoSourceRulePreparer.prepare` 每次重新展开动态片段，但仅在本次展开结果包含相应 `##` 段时更新 `replaceRegex`、`replacement`、`replaceFirst`，缺失段沿用此前值，匹配上游 `SourceRule.makeUpRule` 的 sticky 字段赋值。缓存 scalar/string-list 同一 parsed 对象跨调用保留状态；allInOne getElement/getElements 每次重新 parse，获得新状态，不会串到其他规则。新增2项 preparer 测试覆盖首次带 suffix 后续不带、首次无 suffix 后续再带。`LegadoSourceRulePreparerTest` 17 项；未运行 Gradle/单测/CI，不能视为通过。

- **验证边界：** 已修改 parser/preparer 实现与 2 项测试源码；未运行 Gradle/单测/CI/APK。未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 cached SourceRule mutable replacement state audit（0965）

- **0965（AnalyzeRule nested SourceRule cache sharing 与 replacement state gap audit）：** 对照固定上游 `getOrCreateSingleSourceRule`：它与 `splitSourceRuleCacheString` 共用同一个 `stringRuleCache` 和原始规则文本 key，但缓存值不同——普通 getString 解析可产生多段 SourceRule，nested helper 只构造一个 SourceRule。先后调用顺序会影响同 key 返回单段还是多段；`getOrPutLimit(key,16)` 只在 map 当前 size<16 时插入，不淘汰、不限制普通 `getOrPut` 增长。新增 `Session.getOrCreateSingleSourceRule` 复现共享 key/值与16项插入门槛，并在 `LegadoSourceRuleContext` 约定 nested host callback 通过该 API 取缓存；新增2项 parser 测试。另审计发现缓存 `SourceRule.makeUpRule` 的 `replaceRegex/replacement/replaceFirst` 在后续 expanded rule 缺少对应 `##` 段时不会清空，旧 replacement 会跨调用保留；该差异在0966实现。

- **验证边界：** 固定上游与本地静态对照；未改代码/测试，未运行 Gradle/单测/CI/APK。未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 AnalyzeRule stringRuleCache semantics（0964）

- **0964（AnalyzeRule `stringRuleCache` 缓存键、生命周期与 sticky Regex 交互）：** 固定上游 `stringRuleCache` 是 `AnalyzeRule` 实例级 `HashMap<String, List<SourceRule>>`，键仅为原始规则文本；`getString/getStringList` 走 `splitSourceRuleCacheString`，`getElement/getElements/getElementsRaw` 走不缓存的 `splitSourceRule(allInOne=true)`。缓存 miss 使用当时的 `isRegex/isJSON` 状态解析；cache hit 直接复用首次解析结果，不会因后续 `isRegex` sticky 变更或 content JSON 标志变化而重解析。`setContent` 会更新 `isJSON` 但不清空该缓存。当前本地 `Session` 采用相同 raw-text-only key；scalar/string-list/URL/initial-payload 入口走缓存，allInOne element/collection 入口绕过缓存。新增 parser 2 项、dispatcher 1 项测试，覆盖精确键、content flag 不入键、sticky mode hit/miss 与 getElement uncached 分派。测试源码计数：parser 21、dispatcher 63、collection pipeline 24。未运行 Gradle/单测/CI。

- **验证边界：** 已对照固定上游缓存实现，确认 parser/session 与 dispatcher/initial-payload 缓存入口及回归测试源码；未运行 Gradle/单测/CI/APK。未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 AnalyzeRule JS/WebJS dual matcher semantics（0963）

- **0963（AnalyzeRule JS/WebJS 双阶段扫描、重叠与空脚本边界）：** 对照固定上游 `AppPattern.JS_PATTERN` / `WebJS_PATTERN` 与 `AnalyzeRule.splitSourceRule`：先完整扫描 JS pattern，再独立扫描 WebJS pattern；不是按字符位置统一排序。`@js:` 分支贪婪捕获至规则末尾，因此第二轮 WebJS 仍可能从已被 JS 捕获的文本中再次命中，产生重叠/非时间顺序的段；WebJS 至少需要 5 个字符；空 `<js></js>` 和尾部 `@js:` 都会产生空 JS 段。当前 parser 已保留上游双 matcher 顺序和正则，未改生产解析代码；新增 3 项 parser 测试覆盖 greedy overlap、WebJS 第二轮晚于后续 JS 的顺序、空脚本与 4/5 字符门槛；新增 scalar dispatcher 与 collection pipeline 各 1 项集成测试，确认重叠分段的回调顺序及输入传递。测试源码计数：parser 19、dispatcher 62、collection pipeline 24。未运行 Gradle/单测/CI，不能视为通过。

- **验证边界：** 已核对固定上游 pattern 与 parser 实现，并新增 parser/scalar/collection 测试源码；未运行 Gradle/单测/CI/APK。未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 AnalyzeRule `isRegex` 跨 dispatcher 调用状态回归（0962）

- **0962（AnalyzeRule `isRegex` 跨 dispatcher 调用状态回归）：** 在 0960 的 `Session` 基础上，确认 `LegadoRuleExpressionDispatcher` 与 `LegadoCollectionPipelineEvaluator` 通过同一 `LegadoSourceRuleContext.sourceRuleParserSession` 读取状态。新增跨入口测试：同一 context 先执行 allInOne `:Book` 后，后续 `@XPath:` 按上游 sticky Regex mode 作为字面规则；新 context 则正常识别 XPath。该行为要求宿主 override `sourceRuleParserSession` 并返回稳定实例；默认 getter 每次新建 Session，不会自动跨调用持久化。 `LegadoRuleExpressionDispatcherTest` 增至 61 项。未运行 Gradle/单测/CI。
- **验证边界：** 已新增跨 dispatcher 状态回归测试源码；未运行 Gradle/单测/CI/APK。未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 AnalyzeRule collection-root raw SourceRule semantics correction（0961）

- **0961（AnalyzeRule collection-root raw SourceRule semantics correction）：** 对照固定上游 `AnalyzeRule.getElement/getElements` 与 `SourceRule` 构造器，collection-root 只执行 `putRule`，不调用 `makeUpRule`；`@get`、`{{ }}`、`$n`、`##replacement` 保留在构造后的 `SourceRule.rule` 中并原样交给对应 mode。修正 `LegadoCollectionPipelineEvaluator`、`evaluateSourceRuleCollectionStage`、带 context 的 `evaluateSourceRuleElements` 和 `evaluateSourceRuleRegexRows`：移除错误的 parts/suffix fail-closed 门禁，各 mode 改用 `rawRule`；`@put` 仍在 null 检查前执行。新增4项回归测试覆盖 Regex `$1` 字面保留、`##...` 后缀保留及 pipeline/typed-stage/dispatcher 三个入口。测试源码计数：collection pipeline 23、typed collection 7、dispatcher 61；均未运行 Gradle/单测/CI，不能视为通过。
- **验证边界：** 已核对固定上游源码并修改实现/测试源码；未运行 Gradle/单测/CI/APK。未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。


## 2026-12-12 第二阶段 AnalyzeRule `isRegex` parser session（0960）

- **0960（AnalyzeRule `isRegex` parser session）：** 对照固定上游确认 `isRegex` 是 `AnalyzeRule` 实例字段：allInOne 规则以 `:` 开头时置 true，后续同实例解析继续继承，新实例重置。新增 `LegadoSourceRuleParser.Session` 保存该状态；`LegadoSourceRuleContext.sourceRuleParserSession` 为宿主提供 session，dispatcher、initial-payload 和 collection pipeline 从 context 取用。默认 getter 每次返回新 Session；复用同一 AnalyzeRule 生命周期的宿主必须 override 为稳定实例。新增 parser session/脚本分段测试；`LegadoSourceRuleParserTest` 16 项。未运行 Gradle/单测/CI。
- **验证边界：** 新增 parser/session 源码与测试；未运行 Gradle/单测/CI/APK。未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 AnalyzeByRegex SourceRule `&&` stage split semantics correction（0959）

- **0959（AnalyzeByRegex SourceRule `&&` stage split semantics correction）：** 重新逐行核对固定上游 `AnalyzeRule.getElement/getElementsRaw/getElements`：Regex 分支明确调用 `rule.splitNotBlank("&&")`，再将 stages 交给 `AnalyzeByRegex.getElement/getElements`；因此前导、尾随和纯空白 stage 均会被丢弃，全部为空时本地返回 typed `UNSUPPORTED_RULE`，避免上游空数组索引异常。此前 0954 将其误记为字面 `split("&&")` 且保留空 pattern，结论错误；本次以 0959 更正并覆盖旧结论。本地 `evaluateSourceRuleRows` 与 `evaluateSourceRuleElementRow` 已按 trim + filter-not-blank 对齐，generic convenience API 保持独立限制；新增前导/尾随/重复空 stage、scalar 和全空规则回归测试源码。未运行 Gradle/单测/CI，不能视为通过。
- **验证边界：** 已核对固定上游源码并修改实现/测试源码；未运行 Gradle/单测/CI/APK。未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。


- **第一阶段（官方上游模型与无损序列化）：已正式验收通过。** Run #32 attempt 2（Actions ID `48662230003`，SHA `20d20e29afc6af4f02b56c44b626ce83705cb668`）完整成功；artifact XML 核验集成契约 524/524、Room JVM 15/15、Android Room Instrumentation 65/65，均 0 failures/errors/skipped；固定 Rhino artifact/扩展源码校验、KSP/schema export、Instrumentation 编译成功，生成 `LegadoCoreDatabase/1.json`。Run #31 也在前一修复 SHA `8b4d32b` 通过；Run #32 证明后续嵌套 ReadConfig typed/raw 同步修复也通过。

- 当前主线：补齐 Legado 核心，严格按六阶段顺序推进；当前为第 2 阶段 AnalyzeRule / AnalyzeUrl。第三类登记至 0970（0601–0970 共 370 条）。0963 对齐 JS/WebJS 双阶段扫描与重叠命中；0964 对齐 AnalyzeRule stringRuleCache 精确键和 sticky 状态缓存；0965 发现缓存 SourceRule 重复 makeUpRule 时 replacement 字段残留差异；0966 已补 per-SourceRule sticky replacement state。0921 补齐 scalar HTML entity unescape；0922 补齐 AnalyzeUrl type 二进制响应、原始 response bytes 保留与 base64 data URI 内联解码；0923 修正 type+HEAD 请求方法；0924 补齐 dnsIp/resolveIp 的 IPv4/IPv6 literal 列表与主机限定 DNS；0925 消费书源专用 proxy header；0926 实现 HTTP/SOCKS4/SOCKS5 proxy config、HTTP 407 Basic 与 SOCKS5 RFC1929 认证、proxy+dnsIp 互斥；0933 对齐上游 SSL downgrade/trust-all TLS、Cookie domain-global/session/persistent/explicit-header merge、CookieJar marker、redirect response cookie capture、4096 字符裁剪、CookieStore set/replace/remove 语义和 proxy client 跨 source 缓存，并迁移旧 source-scoped cookie 偏好；0934 修正 redirect 两开关耦合、proxy cache key 与 CookieJar 读取/保存门禁残留；0935 补齐非 URL source-key CookieStore namespace；0936 对齐 XML response prolog/bodyJs 分支；0937 对齐默认 HTTP headers 与 User-Agent null sentinel；0938 接入 AppConfig.userAgent 持久化和上游默认值；0940 对齐响应 BOM/HTTP charset/HTML meta/ICU 检测顺序；0941 修正 `escape` 与空 charset 的 factory 校验；0942 以固定上游 ICU detector 替换 Android ICU 近似实现，并确认 encodedQuery/encodedForm safe set 一致。新增 Cookie/TLS/transport/app 回归测试源码；第二阶段测试源码均未执行。第二阶段所有测试源码仍未执行，不能视为通过；生产 Rhino/WebView/BaseSource 仍按阶段门禁延后。
- main 的 exact HEAD 每次开始任务时从 GitHub `refs/heads/main` 实时读取。第三类登记范围 0601–0970，共 370 条；第一阶段已通过 Run #32 attempt 2 正式验收，第二阶段 SourceRule parser、静态 selector dispatcher、collection-root、组合分支、动态预处理及受控执行链已登记，详见最新日期记录。
- 0704 nested AJAX child bindings 已实现：source-specific jsLib/crypto shared scope、每阶段独立 child ScriptBindings、source shared-global handle、调用者 lexical/rule-scope 隔离、jsLib hash 失效处理及 timeout-bound initialization。仍未 Gradle 编译/执行。
- Run #5362（ID `48439854707`）失败于 app:compileDebugKotlin，实际 bounded Rhino host tests 未执行；已修复 EngineResult import 和 resolved.js smart cast，但修复后尚未重新验证。APK/live probes skipped。
- Run #85（Actions ID `48827754610`，SHA `6660efb2`）最新 Stage 1 运行失败于 `integration-contract:compileKotlin`；两个错误为 dispatcher 空规则分支泛型不匹配及 XPathRuleEvaluator 缺少 Jsoup `Tag` 导入。当前 main 已修复这两处，但未重新编译/验证；集成测试及后续 Rhino/KSP/Room/Instrumentation 步骤均未执行。
- Gate #1/#2 有应用层集成测试源码，Gate #3 typed error/cancellation 测试源码本轮补齐 parent-cancel-active-transport 组合路径，Gate #5 ABI manifest/reflection 测试源码已存在，Gate #6 cancellation precedence 测试源码已存在；Gate #4 两个 Android composition roots 的真实 request-policy parity 仍未充分覆盖。全部尚未执行，不能标记通过。
- production composition roots 未接 nested evaluator；nested java.ajax 继续 fail-closed。PoC-3 NOT APPROVED。
- 已有专用 Layer-1-only test workflow；Run #32 attempt 2 已实际运行并逐项核验报告。第一阶段已验收；下一步进入六阶段第 2 阶段 AnalyzeRule / AnalyzeUrl。不得触发 APK 构建 workflow、构建/交付 APK、取消其他运行或进入第二层八大类验收。
- 用户已明确规定大规模补齐顺序：①官方模型与无损序列化；②完整 AnalyzeRule/AnalyzeUrl；③Rhino 扩展 API、BaseSource 与 JS 生命周期；④统一搜索/详情/目录/正文链；⑤批量正文、缓存令牌与持久化；⑥最后才做坏坏猫 UI 集成与完整验收。此顺序覆盖旧建议中的 UI 优先方案。
- 原版 APK/数据只读；固定书源 JSON 不变；优先 GitHub；不擅自启动/取消 CI。

- **0922（AnalyzeUrl type 二进制响应与 base64 data URI）：** 对照固定上游 `getStrResponseAwait/getByteArrayAwait`：非空 type 走原始字节路径并输出小写 hex，绕过 WebView/webJs/bodyJs，但保留 URL-option js 在取字节前执行；空白 type 归一为 null。`SourceHttpResponse` 新增可选 `bodyBytes`，普通文本响应仍按 charset 解码并同时保留原始 bytes；type HTTP 响应不做文本解码。base64 `data:` URI 在 transport 内联解码，不创建 HTTP 请求，按固定上游完整解码，不设本地 8 MiB 限制。data URI 工厂分支提前返回，跳过 headers/cookies/HTTP 参数构造；HTTP type 分支仍按 charset 编码 query/form，但不使用 charset 解码响应。新增 resolver 3 项、gateway 1 项、OkHttp transport 3 项测试源码；分别累计 36/19/19，均未执行 Gradle/单测/CI。

- **0921（AnalyzeRule scalar HTML4 unescape 时序）：** 普通 scalar/string 链在最终字符串化后执行 HTML4 unescape；scalar URL 在 baseUrl/redirectUrl 处理前解码一次。initial payload URL 路径统一传原始值，避免双重解码；getStringList URL 列表不受 scalar 解码影响。新增 3 项回归测试源码，未执行 Gradle/单测/CI。

- **0920（AnalyzeUrl 重试执行边界审计）：** 静态复核 resolver→factory→OkHttp transport：retry 默认 0、负数归零且无 0–5 人为上限；只对非 2xx/非 3xx 已完成响应重试，不对 IOException 做 wrapper 层重试；重试前响应体在 awaitResponse 中消费并关闭。与固定上游 retry 合同登记一致。未改代码，未运行 Gradle/单测/CI。
- **0919（AnalyzeRule.getElements 初始 payload 保真）：** collection-root pipeline 原先以 `document.body` 初始化并将 body 字符串传给每段 @put；现以显式 `initialPayload.raw` 作为初始 Any?，并统一传入 CSS/XPath/JSONPath typed payload consumers 与 @put。新增 1 项 LinkedTreeMap JSONPath/原始对象 identity 回归测试源码；未运行 Gradle/单测/CI。

- **0905（第二阶段初始 payload 标量解包与列表结果矩阵）：** 继续对照固定上游 `AnalyzeRule.getString/getStringList`。补齐 NativeObject 与 LinkedTreeMap 标量结果在字符串化后执行 HTML entity unescape 的行为；当前使用固定 jsoup Parser 的实体解码 API，覆盖 named/numeric entity。补齐 NativeObject JS/JSONPath list 原始 List 保真、列表 replacement 按项执行、URL list 绝对化/去重测试。initial payload adapter 测试源码累计 26 项；未运行 Gradle/单元测试/CI，不能记为通过。生产 Rhino host 仍未接线。

- **0904（第二阶段 getStringList nullable 与 LinkedTreeMap 原始键语义）：** 对照固定上游 `getStringList` 确认 null 结果必须保持 null；String 结果先按换行拆分；非 URL 模式下非 List 标量返回 null，URL 模式下非 List 标量返回空列表；URL List 继续绝对化、过滤空项并去重。修正 `evaluateList` 与 URL dispatcher 的 nullable result contract。进一步发现 LinkedTreeMap 快捷分支使用的是 SourceRule 构造后、makeUpRule 前的 `rule`，即已剥离 mode prefix/@put、但仍保留 `##replacement` 后缀和动态 token 的原始键；新增 `ParsedLegadoSourceRule.rawRule` 并让 scalar/list 快捷分支读取该键。回归测试覆盖 null/missing、标量与 URL 空列表差异、字符串拆行和带 suffix 的原始键；initial payload adapter 测试源码累计 20 项。未运行 Gradle/单元测试/CI。 

- **0903（第二阶段 NativeObject 参数数量与 host callback 边界）：** 对照固定上游 `330e606c` 的 `SourceRule.getParamSize() == ruleParam.size`、`makeUpRule` 逆序展开和 `getString/getStringList` 分支，确认 NativeObject 先 put→makeUpRule，再按 JS→JSON→paramCount>1→属性读取分派；新增参数数量矩阵测试，验证多参数规则返回展开文本而不触发属性读取。为 NativeObject 的 makeUpRule、JS、JSONPath、property host callbacks 增加异常转 typed Failure 的保护，并保持 CancellationException 原样传播；新增 6 项测试源码，initial payload adapter 测试累计 16 项。未运行 Gradle/单元测试/CI，生产 Rhino host 仍未接线。

- **0902（第二阶段 NativeObject / LinkedTreeMap 初始 payload 快捷分支）：** 为 `SourceDocument` 增加可选、显式分类的 `LegadoInitialPayload`。Gson `LinkedTreeMap` 只按第一条 SourceRule key 直接取值，严格跳过 @put、makeUpRule、selector 和 replacement；固定 Rhino `NativeObject` 通过明确的 property / JSONPath host callbacks 保留 raw object identity，并按上游顺序执行 @put、makeUpRule、JS/JSON/直接属性分支及 replacement。scalar getString 与 list getStringList 均实现；scalar URL 保留 baseUrl/redirectUrl 空值回退与绝对化，URL list 保留逐项绝对化和去重。dispatcher 已接 scalar string、scalar URL、URL-list 入口；无显式 payload 时 fail-closed，普通 Map 不自动分类。新增 10 项测试源码，覆盖类型识别、LinkedTreeMap 快捷分支、NativeObject 原始对象传递、list/URL 语义及 fail-closed。仅静态检查，未运行 Gradle、单元测试或 CI；生产 Rhino host 尚未接线。

## 2026-12-12 第二阶段 AnalyzeByJSoup ElementsSingle 根索引与 special selector head（0948）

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
- **验证边界：** 仅固定上游源码对照、代码修改和静态检查；未运行 Gradle/单测/Instrumentation/CI/APK。未修改 workflow、未启动/取消 CI、未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 BaseSource.putConcurrent / source key 更新契约审计（0947）

## 2026-12-12 第二阶段 BaseSource.putConcurrent / source key 更新契约审计（0947）

- **0947（BaseSource.putConcurrent / source key 更新契约审计）：** 固定上游 `BaseSource.putConcurrent(value)` 只调用 `updateConcurrentRate(getKey(), value)` 更新进程级记录，不直接改写 `concurrentRate` 属性；`BookSource.getKey()` 对应 `bookSourceUrl`，本地 engine `BookSource.id` 从 `LegadoBookSource.sourceId` 原样投影，非 URL/TTS key 也不做归一化。当前 `LegadoConcurrentRateLimiter.updateConcurrentRate` 已对齐 N/M、正整数、无效输入保留旧记录、保留既有窗口时间/频次的行为；`LegadoBookSourceCodec.toEngineSource()` 已透传 concurrentRate。**未完成边界：** Rhino/BaseSource 的 `java.putConcurrent` ABI 和来源管理更新时的调用仍在第三阶段；本阶段只提供 limiter 与更新入口，不伪造 BaseSource。静态对照，无代码修改、未执行测试。
- **验证边界：** 仅固定上游源码对照和静态检查；未运行 Gradle/单测/Instrumentation/CI/APK。未修改 workflow、未启动/取消 CI、未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 AnalyzeUrl per-source concurrentRate limiter（0946）

## 2026-12-12 第二阶段 AnalyzeUrl per-source concurrentRate limiter（0946）

- **0946（AnalyzeUrl per-source concurrentRate limiter）：** 按固定上游 `ConcurrentRateLimiter.kt` 移植进程级 source-keyed request-frequency window：`N/M` 表示 M 毫秒窗口内最多 N 次；正整数表示 1 次/M 毫秒；空值/`0` 关闭；首请求占用一次，后续按频率计数、窗口到期重置，超额时 suspend `delay` 后循环重试，支持取消；新增 `updateConcurrentRate` 静态入口，保留既有窗口时间/频次。`SourceHttpGateway` 默认接入 `SourceRequestRateLimiter`，普通文本请求可通过 `skipRateLimit` 绕过；HTTP `type` 二进制请求仍限流，Base64 data URI 快速路径不占用限流记录。新增 gateway 1 项、limiter 5 项及 BookSource codec projection 1 项测试源码；`SourceHttpGatewayTest` 累计 22 项，`LegadoConcurrentRateLimiterTest` 5 项，`LegadoBookSourceCodecTest` 22 项；`BookSource.concurrentRate` 由 `LegadoBookSource.toEngineSource()` 无损透传；未执行 Gradle/单测/CI。**阶段边界：** `batch` 级预占位、blocking API、`java.ajaxAll` 的 skipRateLimit ABI 和 BaseSource.putConcurrent host wiring 仍留在第三阶段，不宣称已完成。
- **验证边界：** 仅固定上游源码对照、代码修改和静态检查；未运行 Gradle/单测/Instrumentation/CI/APK。未修改 workflow、未启动/取消 CI、未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 AnalyzeUrl URL-option 执行门禁审计（0945）

- **0945（AnalyzeUrl URL-option 执行门禁审计）：** 对照固定上游 `AnalyzeUrl.init/analyzeUrl/getStrResponseAwait/getByteArrayIfDataUri`，URL option `js` 在 type/data URI 分支前执行；`type` 响应跳过 `bodyJs`、WebView 与 `webJs`，但 HTTP type 仍经过 `getResponseAwait`；Base64 data URI 需要 `type`，在 HTTP/CookieStore/并发限流之前直接返回；普通文本的 `webView/webJs` 在本地保持 fail-closed，避免伪装成已实现。以上执行顺序与当前 resolver/gateway 门禁一致。发现 per-source `concurrentRate` limiter 尚未接入，作为独立 AnalyzeUrl gap 登记到 0946 处理；不提前接生产 WebView/Rhino/BaseSource。


## 2026-12-12 第二阶段 OkHttp 自动解压与 bounded response 上限审计（0944，已由0995 supersede）

- **0944（OkHttp 自动解压与 bounded response 上限审计；部分结论已被0995 supersede）：** 固定上游与本地均使用 OkHttp 5.4.0；未显式设置 `Accept-Encoding` 时由 BridgeInterceptor 自动 gzip，并在上层读取 body 前解压、移除 `Content-Encoding/Content-Length`；显式 source `Accept-Encoding` 时沿用 OkHttp 原生透明解压门禁；旧结论“deflate 不做额外自定义解压”错误，已由固定上游 DecompressInterceptor 确认并在0995/0996纠正。旧 8 MiB bounded HTTP/data URI 限制已由0997按用户上游兼容要求移除；大 payload 内存风险明确记录。
- **验证边界：** 仅固定上游源码对照和静态检查；未运行 Gradle/单测/Instrumentation/CI/APK。未修改 workflow、未启动/取消 CI、未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 AnalyzeUrl HTTP status/retry/redirect response 元数据审计（0943）

## 2026-12-12 第二阶段 AnalyzeUrl HTTP status/retry/redirect response 元数据审计（0943）

- **0943（AnalyzeUrl HTTP status/retry/redirect response 元数据审计）：** 固定上游 `OkHttpUtils.newCallResponse` 与 `StrResponse` 对照本地 transport：2xx 直接返回；300–399 作为 redirect 结果不重试；其他已完成 HTTP status 在 retry 额度内重试；中间响应体消费并关闭后再重试；IOException 不由该 wrapper 重试。最终 `SourceHttpResponse` 保留 status code/message、最终 request URL、全部 response header values（含重复字段/Location）、解码 body 与原始 bytes；0939 已新增最终 redirect URL、Location 和重复 header 值回归测试。当前 `shouldRetryHttpResponse` 条件与上游一致，未发现需修改的代码差异。静态审计；未执行 Gradle/单测/CI。
- **验证边界：** 仅固定上游源码对照和静态检查；未运行 Gradle/单测/Instrumentation/CI/APK。未修改 workflow、未启动/取消 CI、未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 固定上游 ICU charset detector 与 encodedQuery/encodedForm 审计（0942）

## 2026-12-12 第二阶段 固定上游 ICU charset detector 与 encodedQuery/encodedForm 审计（0942）

- **0942（固定上游 ICU charset detector 与 encodedQuery/encodedForm 静态审计）：** 复核固定上游 `NetworkUtils.encodedQuery/encodedForm` 的 256 字符 allowlist、合法 `%HH` 跳过规则及 `AnalyzeUrl.queryEncoder` RFC3986 safe set，与本地 encoder 完全一致，无需改动。为避免 0940 使用 Android ICU 与上游 fork 检测结果不一致，改为 vendoring 固定 commit 的 8 个 `io.legado.app.lib.icu4j` Java 源文件（保留 Unicode/IBM copyright/license 头），Android factory 改用该上游同包 `CharsetDetector`；新增 GB18030 HTML 检测 Android Instrumentation 测试源码 1 项。`LegadoResponseTextDecoder` 的注入式检测顺序不变；新增的 ICU 实现为固定上游源代码，不代表已编译或运行。未运行 Gradle/单测/Instrumentation/CI。
- **验证边界：** 仅固定上游源码对照、代码修改和静态检查；未运行 Gradle/单测/Instrumentation/CI/APK。未修改 workflow、未启动/取消 CI、未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 AnalyzeUrl charset 特殊值 escape 与空值语义（0941）

## 2026-12-12 第二阶段 AnalyzeUrl charset 特殊值 escape 与空值语义（0941）

- **0941（AnalyzeUrl charset 特殊值 escape 与空值语义）：** 固定上游 `AnalyzeUrl.encodeParams` 明确：charset 为 null/空串时按 UTF-8 并启用 already-encoded 检查；精确小写 `escape` 时不创建 Charset，按 UTF-16 code unit 使用 `EncoderUtils.escape` 输出 `%XX/%uXXXX`，且不跳过已有百分号编码。本地 encoder 已实现该规则，但 factory 之前错误地用 `Charset.forName()` 拒绝 `escape` 和空串。现仅对非空且非 `escape` 值调用 `Charset.forName()` 校验，保留 exact-case 上游行为；factory 回归测试覆盖 query、POST form、空 charset。修改现有 1 项测试源码，`SourceRequestFactoryTest` 仍为 30 项；未执行 Gradle/单测/CI。
- **验证边界：** 仅固定上游源码对照、代码修改和静态检查；未运行 Gradle/单测/CI/APK。未修改 workflow、未启动/取消 CI、未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 AnalyzeUrl response charset 与 BOM/HTML 编码检测（0940）

## 2026-12-12 第二阶段 AnalyzeUrl response charset 与 BOM/HTML 编码检测（0940）

- **0940（AnalyzeUrl response charset 与 BOM/HTML 编码检测）：** 固定上游 `OkHttpUtils.ResponseBody.text()` 证明 `UrlOption.charset` 只用于 query/form 参数编码，不覆盖响应正文解码；响应顺序为移除 UTF-8 BOM → HTTP Content-Type charset → `<head>` 内 meta charset/http-equiv → `EncodingDetect` fallback → UTF-8。此前本地把 request charset 直接用于响应解码，且未移除 BOM/做 meta 检测。现将 `SourceHttpRequest.responseCharset` 明确改为 `requestCharset`（只表示请求参数编码），transport 响应解码不再读取该值；新增 `LegadoResponseTextDecoder`，按上游顺序解析，并由 Android factory 注入固定上游 `io.legado.app.lib.icu4j.CharsetDetector` fallback；source factory 对 text/type 两条路径都验证 request charset，type 仍走 hex 原始字节分支。新增 decoder 6 项、transport 1 项测试源码，factory 原有 charset 测试扩展为 text/type 双路径；当前 factory 30、transport 43、decoder 6，均未执行 Gradle/单测/CI。
- **验证边界：** 仅固定上游源码对照、代码修改和静态检查；未运行 Gradle/单测/CI/APK。未修改 workflow、未启动/取消 CI、未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 AppConfig.userAgent 持久化与默认值接入（0938）

## 2026-12-12 第二阶段 AppConfig.userAgent 持久化与默认值接入（0938）

- **0938（AppConfig.userAgent 持久化与默认值接入）：** 对照固定上游 `PreferKey.userAgent`、`AppConfig.getPrefUserAgent()` 和 pinned `CronetMainVersion=152.0.0.0`，新增 Android `SharedPreferencesSourceHttpSettings`，持久化键名 `userAgent`，空白值回退到上游默认 Windows/Chrome UA；`BadcatReadingEngineFactory` 将该设置作为 live `defaultUserAgentProvider` 接入默认 OkHttp transport，并暴露 `sourceHttpSettings()` 供后续设置 UI 调用。新增 1 项 Android Instrumentation 测试源码，覆盖默认值、自定义持久化和空白回退，未执行。自定义注入的 `requestClient` 由调用者自行负责 UA 策略。
- **验证边界：** 仅固定上游源码对照、代码修改和静态检查；未运行 Gradle/单测/CI/APK。未修改 workflow、未启动/取消 CI、未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 AnalyzeUrl HTTP 默认请求头与 User-Agent sentinel（0937）

## 2026-12-12 第二阶段 AnalyzeUrl HTTP 默认请求头与 User-Agent sentinel（0937）

- **0937（AnalyzeUrl HTTP 默认请求头与 User-Agent sentinel）：** 对照固定上游 `HttpHelper`，OkHttp application interceptor 现在按上游追加 `Keep-Alive: 300`、`Connection: Keep-Alive`、`Cache-Control: no-cache`；`User-Agent: null` 精确 sentinel 会移除显式 UA，允许 OkHttp 后续 fallback；新增可选 `defaultUserAgentProvider`，仅在请求未提供 UA 时调用，显式 source UA 优先。新增 transport 2 项测试源码，`OkHttpSourceRequestClientTest` 累计 41 项，未执行。**未完成项：** 上游 `AppConfig.userAgent` 的持久化设置和默认值尚未接入本地 Android 设置；当前未配置 provider 时仍使用 OkHttp 自身 UA fallback，不能宣称全局 UA 已完全兼容。
- **验证边界：** 仅固定上游源码对照、代码修改和静态检查；未运行 Gradle/单测/CI/APK。未修改 workflow、未启动/取消 CI、未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 AnalyzeUrl XML response 与 bodyJs 分支顺序（0936）

## 2026-12-12 第二阶段 AnalyzeUrl XML response 与 bodyJs 分支顺序（0936）

- **0936（AnalyzeUrl XML response 与 bodyJs 分支顺序）：** 对照固定上游 `AnalyzeUrl.executeStrRequest` 与 `AppPattern.xmlContentTypeRegex`，补齐 XML Content-Type 匹配 `(application|text)/\\w*\\+?xml.*`；普通文本响应若为 XML 且 body 去空白后不以 `<?xml` 开头，则在原始 body 前加 `<?xml version="1.0"?>` 并直接返回，不执行 `bodyJs`；已有 XML declaration 时才继续执行 `bodyJs`。`type` 二进制响应不进入该分支。新增 `SourceHttpGatewayTest` 2 项测试源码，累计 21 项；未执行 Gradle/单测/CI。
- **验证边界：** 仅固定上游源码对照、代码修改和静态检查；未运行 Gradle/单测/CI/APK。未修改 workflow、未启动/取消 CI、未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 AnalyzeUrl 非 URL 书源 CookieStore 命名空间（0935）

## 2026-12-12 第二阶段 AnalyzeUrl 非 URL 书源 CookieStore 命名空间（0935）

- **0935（AnalyzeUrl 非 URL 书源 CookieStore 命名空间）：** 固定上游 `AnalyzeUrl.init/setCookie` 在 source key 不是 URL 时以 `source.getKey()` 作为 CookieStore domain fallback；先合并该 source-key Cookie 与显式请求 Cookie（显式值覆盖 source-key 值），再由网络层合并请求 URL registrable-domain Cookie（URL-domain 值最终覆盖同名项）。本地此前只读取 URL 域名 Cookie，漏掉 TTS/非 URL source key。现为 `SourceHttpRequest` 增加可选 `cookieStoreKey`，factory 对非 HTTP(S) source id 透传；transport 通过内部 request tag 注入一次 source-key Cookie，并在发出首个 network request 前清除 tag，避免跨 redirect 重复注入；URL-domain Cookie 仍逐 network exchange 加载。Android CookieStore 的 get/set/replace/remove 与 memory fallback 支持非 URL namespace。新增 SourceRequestFactory 1 项、OkHttp transport 1 项、Android CookieStore helper 1 项测试源码；测试源码累计分别为 factory 30、transport 39、Android CookieStore 7，均未执行。固定上游静态对照 `AnalyzeUrl.kt`、`CookieManager.kt`、`CookieStore.kt`、`HttpHelper.kt`；未运行 Gradle/单测/CI。
- **验证边界：** 仅固定上游源码对照、代码修改和静态检查；未运行 Gradle/单测/CI/APK。未修改 workflow、未启动/取消 CI、未使用服务器；原版 APK/数据只读。

## 2026-12-12 第二阶段 AnalyzeUrl 代理与 CookieStore 残留上游对齐（0934）

- **固定上游：** `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；逐项复核 `AnalyzeUrlNetworkOptions.buildRequestClient`、`HttpHelper.getProxyClient`、`HttpProxyConfig`、`Socks5Proxy`、`CookieManager`、`CookieStore` 与 `NetworkUtils.getSubDomain`。
- **redirect 残留修正：** 0933 曾将 `followSslRedirects(true)` 固定开启，这是对上游的误读。上游在 URL option 提供 `followRedirects` 时同时调用 `followRedirects(it)` 与 `followSslRedirects(it)`；当前 main 已同步修正，默认两者均开启，显式 false 时两者均关闭。新增默认/true/false 三态配置测试。
- **proxy client cache 修正：** 上游 `proxyClientCache` 仅以完整 `ProxyConfig` 为 key。当前 cache 不再包含 `sourceId` 或 `useCookieJar`；同一 proxy 配置跨书源、跨 CookieJar 保存开关复用同一 OkHttpClient/ConnectionPool，不同 proxy 配置分离。Cookie provider 改为无 source 参数的应用级 `LegadoCookieStoreJar`。
- **Cookie 读取/保存门禁修正：** 上游 `AnalyzeUrl.setCookie()` 总是读取 CookieStore 并与显式 Cookie 合并，`enabledCookieJar` 只决定是否添加 `CookieJar` marker 保存响应 Cookie。当前 network interceptor 无论 marker 是否存在都读取 registrable-domain persistent/session Cookie 并合并显式 header（存储值覆盖同名项）；只有 marker 存在才保存响应 Cookie。`LegadoCookieStoreJar.saveFromResponse` 的 OkHttp 自动回调设为 no-op，防止 marker 关闭时绕过门禁写入。若合并结果为空，保留原始显式 Cookie header，与上游 `CookieManager.loadRequest` 返回原 request 一致。
- **CookieStore 细节：** 对齐 `cookieToMap` 的首个等号切分、空名称保留、空值过滤及 literal `null` 保留；`CookieStore.clear()` 只清 persistent store，保留 session cookies。此前已完成跨 source registrable-domain、session/persistent 分层、4096 字符限制、set/replace/remove 与旧 source cookie 一次性迁移。
- **代理协议复核：** `LegadoProxyConfig` 与固定上游 `HttpProxyConfig` 的协议、legacy/standard auth、IPv6、IDN、端口和认证拒绝语义一致；HTTP 407 仅首次 Basic challenge；无认证 SOCKS4/SOCKS5 使用系统 SOCKS route，有认证 SOCKS5 使用远端 hostname + RFC1929 自定义 socket；proxy 与 dnsIp 互斥。`retryOnConnectionFailure(true)` 显式与上游一致。
- **回归测试源码：** `OkHttpSourceRequestClientTest` 38 项（覆盖 redirect 三态、proxy cache 跨 source/cookie policy、stored Cookie 在关闭保存时仍发送、响应 Cookie 保存门禁）；`LegadoCookieStoreJarTest` 5 项；`LegadoProxyConfigTest` 8 项；`LegadoSocks5ProtocolTest` 3 项；`LegadoUnsafeTlsTest` 2 项；Android `SharedPreferencesSourceCookieJarTest` 6 项。均为测试源码，未执行。
- **验证边界/剩余：** 固定上游与 main 静态审查；未运行 Gradle/单测/CI/APK。WebView Cookie 双向同步、`setWebCookie/applyToWebView`、login-header 与 synthetic source namespace 的 Cookie side effects 仍留待对应宿主阶段，不虚报完成。未改 workflow、未启动/取消 CI、未用服务器；原版 APK/数据只读。
- **下一步：** 0935 继续第二阶段 AnalyzeUrl/AnalyzeRule 的其他上游差异，重点检查 redirect/response/header 组合与可独立完成的 CookieStore side effects；不接生产 Rhino/WebView/BaseSource。

## 2026-12-12 第二阶段 AnalyzeUrl 代理/TLS/redirect/Cookie 上游兼容收尾（0933）

- 固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；核对 HttpHelper、SSLHelper、HttpProxyConfig、CookieManager、CookieStore 和 NetworkUtils.getSubDomain。
- HTTPS redirect/TLS：0933 初版曾误将 followSslRedirects(true) 固定开启；0934 已按上游改为由 followRedirects 同步控制两类 redirect。新增 LegadoUnsafeTls，按上游 SSLContext.getInstance("SSL") trust-all manager 与始终通过的 hostname verifier 配置 transport，并保留 MODERN_TLS/COMPATIBLE_TLS/CLEARTEXT connection specs。证书链与 hostname 不再验证，redirect 开启时 HTTPS→HTTP 允许；这是用户明确要求的上游兼容行为，风险为中间人攻击与明文传输。
- CookieStore：Android SharedPreferencesSourceCookieJar 改为按 Public Suffix registrable domain 存储，不再按 sourceId/host/path/scheme 隔离；persistent cookies 写入 app-private preferences，session cookies 只保留在进程内；explicit Cookie 与存储 Cookie 合并，存储值覆盖同名显式值。0933 初版将 marker 用于加载/保存；0934 已修正为始终加载、仅 marker 存在时保存响应，且 OkHttp 自动 CookieJar 回调 no-op；4096 字符裁剪、set/replace/remove 与 persistent-only clear 按上游处理。旧 badcat_legado_source_cookies 一次性迁移到新域名 bucket，旧偏好保留作恢复副本。
- Proxy cache：0933 先从 transport client cache key 移除 sourceId；0934 再移除 CookieJar 保存开关，最终仅以完整 proxy config 为 key；固定上游 proxy parser 的 HTTP/SOCKS4/SOCKS5、认证格式和 SOCKS4 auth rejection 已逐项静态核对一致。
- 回归测试源码：OkHttpSourceRequestClientTest 35 项；新增 LegadoCookieStoreJarTest 4 项、LegadoUnsafeTlsTest 2 项、Android SharedPreferencesSourceCookieJarTest 5 项；均为源码，未执行。
- 验证边界/剩余：仅固定上游源码与 main 静态核对；未运行 Gradle、单元测试、CI 或 APK。CookieStore 与 WebView 的双向同步、login header 对 CookieStore 的副作用属于 Android/WebView/BaseSource 后续阶段，当前不冒充已完成。未修改 workflow、未启动/取消 CI、未构建 APK/使用服务器；原版 APK/数据只读。
- 当时下一步：0934；已由 0934 完成 redirect/CookieStore/proxy cache 残留修正，当前下一步为 0935。

## 2026-12-12 第二阶段 AnalyzeUrl 代理/DNS/timeout/redirect/Cookie 组合审计（0932）

- **固定上游：** 对照 `AnalyzeUrl.getClient()`、`AnalyzeUrlNetworkOptions.buildRequestClient()`、`HttpHelper.getProxyClient()`、`CookieManager` 与 `OkHttpSourceRequestClient`。
- **已确认一致的组合边界：** proxy 与非空 dnsIp 互斥；dnsIp 只覆盖原始请求 URL host，redirect 到其他 host 回退基础 DNS；source proxy client 在 redirect 后继续生效；HTTP CONNECT 的 proxy auth 在 tunnel 建立前处理；SOCKS5 认证/远端 hostname 解析由自定义 socket 路径承载；请求 timeout 按 read timeout 设置，derived call timeout 为 max(60s, 2×read timeout) 并受 Int.MAX_VALUE 限制；CONNECT/SOCKS5 握手的取消、connect/read timeout 已分别在 0927/0931 留有测试源码。
- **两项明确兼容差异：** ①固定上游 `buildRequestClient` 将 `followSslRedirects(followRedirects)` 与普通 redirect 开关绑定；本地始终禁止 HTTPS→HTTP 降级，并由 `SafeRedirectInterceptor` 阻断该跳转。这是有意安全加固，但会改变部分书源行为。②上游 CookieStore 按域/subdomain 维度读取/保存 Cookie；本地 CookieJar 按 sourceId 隔离，同域不同 source 不共享 Cookie。这是有意隔离策略，但与上游共享语义不同。当前不擅自放宽降级策略或跨 source 共享 Cookie。
- **结论：** 未发现 proxy/DNS 互斥、目标 host DNS、代理 redirect 路由、timeout 派生或 CONNECT 生命周期的新生产代码缺口；两项差异应单独做兼容影响与安全决策，不混入 transport bug 修复。
- **验证状态：** 固定版本上游与 main 源码静态审查；未改生产代码/测试源码，未运行 Gradle、单元测试或 CI。未修改 workflow、未启动/取消 CI、未构建 APK、未使用服务器；原版 APK/数据只读。
- **下一步：** 0933 形成 HTTPS downgrade 与 Cookie source/domain 隔离的兼容决策矩阵，再继续第二阶段 AnalyzeUrl/AnalyzeRule 的其他独立语义；不接生产 Rhino/WebView/BaseSource。

## 2026-12-12 第二阶段 HTTP CONNECT 握手取消与超时（0931）

- **本地生命周期审计：** HTTP proxy CONNECT 由 OkHttp 的连接建立流程管理；call cancellation 应关闭等待中的底层 proxy socket，CONNECT 响应等待受 read timeout 限制。与 SOCKS5 自定义 socket 的 connect-timeout/close 处理分开记录，避免把 CONNECT read timeout 误记为 TCP connect timeout。
- **回归测试源码：** 新增 2 项 `OkHttpSourceRequestClientTest`：取消挂起的 HTTPS CONNECT 后 proxy socket 收到 EOF；proxy 不返回 CONNECT 响应时，read timeout 到期并关闭连接。该测试文件累计 36 项。
- **验证状态：** 仅静态审查；未运行 Gradle/单元测试/CI。新增 fixtures 尚未执行，不能据此宣称运行时行为已通过。未修改 workflow、未启动/取消 CI、未构建 APK、未使用服务器；原版 APK/数据保持只读。
- **下一步：** 0932 继续第二阶段 AnalyzeUrl / AnalyzeRule 上游差异盘点；优先回看 HTTP 代理与 DNS 互斥、超时、redirect 和 cookie 的端到端组合边界，再选下一个可独立补齐的语义；不接生产 Rhino/WebView/BaseSource。

## 2026-12-12 第二阶段 HTTP proxy HTTPS CONNECT 与连接复用（0930）

- **固定上游/本地审计：** HTTP proxy 的 Basic 认证由 OkHttp `proxyAuthenticator` 处理，HTTPS 请求在 CONNECT 隧道建立前完成 407 challenge；认证头附着于 CONNECT 请求，不作为隧道内的 origin HTTP header。相同 sourceId/cookie policy/proxy config 命中同一 OkHttpClient 与 ConnectionPool，允许 HTTP proxy keep-alive 连接复用。
- **回归测试源码：** 新增 2 项 `OkHttpSourceRequestClientTest`：HTTPS CONNECT 首次不带 Proxy-Authorization，407 后第二次 CONNECT 带 Basic 认证（fixture 在 200 tunnel 后关闭连接，因此请求按预期以 TLS 网络失败结束）；同一 source/proxy 的两次 HTTP 请求复用单个 proxy TCP 连接。测试文件累计 34 项。
- **验证状态：** 静态源码审查；未运行 Gradle/单元测试/CI。新增 fixtures 尚未执行；未修改 workflow、未启动/取消 CI、未构建 APK、未使用服务器；原版 APK/数据保持只读。
- **下一步：** 0931 检查 HTTP CONNECT 握手期间的取消/超时传播与代理连接池隔离，再回到第二阶段 AnalyzeUrl / AnalyzeRule 剩余差异；不接生产 Rhino/WebView/BaseSource。

## 2026-12-12 第二阶段 HTTP proxy 认证重试与跨 host 请求头边界（0929）

- **固定上游/本地审计：** 固定 Legado `CookieManager.loadRequest()` 会将显式请求 Cookie 与目标 URL 对应域名的 Cookie 合并；OkHttp 跨 host redirect 会移除 `Authorization`，而显式 `Cookie` 请求头仍保留。proxy auth 由 `proxyAuthenticator` 处理：首个无 Proxy-Authorization 的 407 返回 Basic header；带认证头再次收到 407 时停止重试。proxy client 继续作用于 redirect 后的请求。
- **回归测试源码：** 新增 2 项 `OkHttpSourceRequestClientTest` 测试：跨 host redirect 时 Authorization 被移除、显式 Cookie 保留；HTTP proxy 第二次 407 后停止，不产生第三次请求。该测试文件累计 32 项。
- **验证状态：** 静态源码审查；未运行 Gradle/单元测试/CI。新增测试尚未执行；未修改 workflow、未启动/取消 CI、未构建 APK、未使用服务器；原版 APK/数据保持只读。
- **下一步：** 0930 检查 HTTP proxy 在 HTTPS CONNECT 场景中的认证头边界、连接复用和取消行为，再继续第二阶段 AnalyzeUrl/AnalyzeRule 上游差异；不接生产 Rhino/WebView/BaseSource。

## 2026-12-12 第二阶段代理重定向与 Cookie 域隔离（0928）

- **固定上游/本地审计：** 上游 proxy client 作为 OkHttpClient 配置，followRedirects 开启，proxy 路由随 client 保留；本地同样在同一 proxy client 上跟随允许的 HTTP(S) redirect。OkHttp CookieJar 在每个 redirect target 上重新按 URL 匹配 Cookie；本地 MemorySourceCookieJar 使用 Cookie.matches(url)，且 client/cookie store 按 sourceId 隔离。HTTPS downgrade 与 redirect URL credentials 仍由本地安全策略拒绝，属于有意的安全限制。
- **回归测试源码：** 新增 1 项 `OkHttpSourceRequestClientTest` 测试，使用本地 HTTP proxy 返回跨 host redirect，并设置只属于 `reader.example` 的 Cookie；验证第二跳仍通过 proxy（absolute-form request target 指向 `cdn.example`），但不向 `cdn.example` 发送 reader 域 Cookie。该测试文件累计 30 项。
- **验证状态：** 静态源码审查；未运行 Gradle/单元测试/CI。未修改 workflow、未启动/取消 CI、未构建 APK、未使用服务器；原版 APK/数据保持只读。
- **下一步：** 0929 继续检查 HTTP proxy 认证在重定向与重复 407 challenge 下的凭据边界，并核对跨 host Authorization/Cookie 的 OkHttp 行为；不接生产 Rhino/WebView/BaseSource。

## 2026-12-12 第二阶段 SOCKS5 代理连接生命周期与取消边界（0927）

- **固定上游审计：** 对照 pinned `Socks5Proxy.kt` 的 `Socks5Socket.connect()`：代理 TCP connect 使用 OkHttp connect timeout；SOCKS5 方法协商、RFC 1929 认证和 CONNECT 握手期间将 delegate socket 的 `SO_TIMEOUT` 设为该 connect timeout（未传入时 15 秒），完成后恢复原值；关闭 wrapper 会关闭 delegate。OkHttp `Call.cancel()` 关闭连接 socket，因此握手阻塞时应能解除等待。SOCKS5 authenticated path 使用保留目标 hostname 的 synthetic DNS，避免在本机解析目标站点。
- **本地核对：** 本地 `LegadoSocks5Socket` 保留上述 timeout/close/hostname 行为；HTTP proxy auth 仅对首个无 Proxy-Authorization 的 407 challenge 返回 Basic header，重复挑战停止；client cache key 包含 sourceId、cookie policy 与 proxy config。未发现需要改变生产 transport 的语义差异。
- **回归测试源码：** `OkHttpSourceRequestClientTest` 从 26 项增至 29 项，新增三项本地 SOCKS5 tunnel fixtures：验证认证后通过远端 hostname 建立 HTTP 请求、取消期间关闭握手 socket、握手等待受 connect timeout 限制。`SourceRequestFactoryTest` 29 项、proxy parser 8 项、SOCKS5 protocol 3 项。
- **验证状态：** 仅源码静态审查；未运行 Gradle、单元测试或 CI，新增 fixtures 尚未执行。未修改 workflow、未启动/取消 CI、未构建 APK、未使用服务器；原版 APK/数据保持只读。
- **下一步：** 0928 继续第二阶段 AnalyzeUrl / AnalyzeRule 差异审计，优先核对代理重定向、Cookie 与跨 host 连接边界，再选择下一个可独立补齐的上游语义；不接生产 Rhino/WebView/BaseSource。

## 2026-12-12 第二阶段 AnalyzeUrl HTTP/SOCKS 代理客户端（0926）

- **固定上游：** 对照 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a` 的 `HttpProxyConfig.kt`、`HttpHelper.getProxyClient/parseProxyConfig`、`Socks5Proxy.kt` 与 `ProxyConfigTest.kt`。支持 HTTP、SOCKS4、SOCKS5；标准 URI 用户信息与旧式 `scheme://host:port@user@password` 格式；IDN/IPv6 host、1–65535 端口；HTTP 407 首次挑战 Basic 认证；SOCKS5 RFC 1929 用户名/密码认证与远端域名解析。SOCKS4 不支持认证；凭据字符串化必须脱敏。
- **实现：** 新增 `LegadoProxyConfig` 解析/校验合同与 SOCKS5 认证 SocketFactory/握手协议。SourceHttpRequest 携带已解析 proxy 配置；SourceRequestFactory 消费精确小写 source-header `proxy`、验证格式并拒绝与 `dnsIp` 并用；OkHttp transport 按 sourceId、cookie policy、proxy config 隔离客户端，配置 HTTP/SOCKS4/SOCKS5 路由、HTTP 407 Basic 认证及 SOCKS5 认证/远端 DNS。URL-option headers 不会被误判为 source proxy。
- **回归测试源码：** 新增 proxy parser 8 项、SOCKS5 protocol 3 项；`SourceRequestFactoryTest` 累计 29 项，`OkHttpSourceRequestClientTest` 累计 26 项。覆盖协议解析、认证编码/兼容旧格式、IPv6/IDN、端口边界、错误脱敏、SOCKS5 握手、HTTP 407 一次性认证、client 隔离及 proxy+dnsIp 互斥。
- **验证状态：** 仅静态源码审查；未运行 Gradle、单元测试、CI 或 APK 构建，因此这些测试源码不代表通过。未修改 workflow、未启动/取消 CI、未使用服务器；未接生产 Rhino/WebView/BaseSource；原版 APK/数据保持只读。
- **下一步：** 0927 审计已实现 HTTP proxy 与 DNS、SOCKS5 socket lifecycle/timeout/cancellation 边界，再选下一个第二阶段 AnalyzeRule/AnalyzeUrl 缺口；不越级接生产 Rhino/WebView/BaseSource。

## 2026-12-12 第二阶段 AnalyzeUrl source proxy header 边界（0925）

- **固定上游：** 对照 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a` 的 `AnalyzeUrl.init()` 与 `getClient()`：书源 header map 中精确小写 `proxy` 会被取出作为客户端配置并从普通请求头移除；`dnsIp` 与非空 proxy 组合会抛出 `IllegalArgumentException`。
- **本地边界：** 当前 OkHttp transport 尚未实现上游 proxy config，因此不能静默把 proxy 发送给目标站点或忽略它。SourceRequestFactory 现消费精确小写 source-header `proxy`；空白值移除后继续请求，非空值返回 `UNSUPPORTED_RULE`；若同时配置 dnsIp 则返回 `INVALID_SOURCE`，并保持大小写敏感行为。URL-option headers 的同名字段未混同为 source proxy 配置。
- **回归测试源码：** 新增 4 项，覆盖空白 proxy 消费、非空 proxy fail-closed、proxy+dnsIp 互斥、大小写敏感；`SourceRequestFactoryTest` 累计 26 项。
- **验证状态：** 静态源码审查；未运行 Gradle、单元测试或 CI。代理协议实现仍缺失；未修改 workflow、未启动/取消 CI、未构建 APK、未使用服务器，原版 APK/数据保持只读。
- **下一步：** 0926 对照固定上游 `HttpHelper.getProxyClient/parseProxyConfig`，实现可注入的 HTTP/SOCKS5 proxy contract、认证、client 隔离与 DNS 互斥；不接生产 Rhino/WebView/BaseSource。

## 2026-12-12 第二阶段 AnalyzeUrl dnsIp/resolveIp 主机限定 DNS（0924）

- **固定上游：** 对照 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a` 的 `AnalyzeUrlNetworkOptions.kt` 与 `AnalyzeUrl.getClient()`。`dnsIp` 字符串按逗号拆分、trim、过滤空项，只接受 IPv4/IPv6 literal；`resolveIp` 是同一字段的旧 JSON 别名。DNS 覆盖仅作用于原始请求 URL host，其他 host 回退基础 DNS。
- **实现：** resolver 保留 trim 后的 `dnsIp` / `resolveIp`；`LegadoResolvedUrl` → `SourceRequestFactory` → `SourceHttpRequest` 透传；OkHttp 为该请求构造 scoped `Dns`，只替换匹配 host 的 lookup，不改 TLS 主机名或其他 host 的解析。IPv4/IPv6 literal 校验不触发域名解析。
- **回归测试源码：** 新增 `LegadoUrlNetworkOptionsTest` 4 项（IPv4/IPv6 顺序、非法/空值、host 精确匹配与 fallback、构造参数边界）；`LegadoUrlResolverTest` 新增 1 项覆盖 dnsIp/resolveIp/blank；`SourceRequestFactoryTest` 增加透传断言；`OkHttpSourceRequestClientTest` 新增 scoped DNS client 测试。当前计数分别为 4/37/22/20。
- **验证状态：** 仅静态源码审查；未运行 Gradle、单元测试或 CI，不构成通过证据。未修改 workflow、未启动/取消 CI、未构建 APK、未使用服务器，原版 APK/数据保持只读。
- **下一步：** 0925 继续第二阶段 AnalyzeRule/AnalyzeUrl 剩余上游语义缺口；不接生产 Rhino/WebView/BaseSource。

## 2026-12-12 第二阶段 AnalyzeUrl type 请求方法语义（0923）

- 对照固定上游 `AnalyzeUrl.getStrResponseAwait(type != null)`：type 分支直接调用 `getByteArrayAwait()`，其 HTTP 路径调用 `getResponseAwait()`；该方法只对 `RequestMethod.POST` 发 POST，其余方法（包含 HEAD）都走 GET。此前本地 `SourceRequestFactory` 对 type+HEAD 沿用普通文本 HEAD，产生方法不一致。
- 修正为仅当 `type != null` 且请求方法为 HEAD 时映射 GET；普通文本 HEAD 保持 HEAD。新增 1 项 factory 回归测试，验证 binary HEAD→GET、ordinary HEAD→HEAD；`SourceRequestFactoryTest` 当前 22 项。
- 仅静态上游对照与源码检查；未运行 Gradle/单元测试/CI，不能记为验证通过。未启动/取消 CI、未构建 APK、未使用服务器，原版 APK/数据保持只读。

## 2026-12-12 第二阶段 AnalyzeUrl type 二进制响应与 base64 data URI（0922）

- 固定上游 `AnalyzeUrl.getStrResponseAwait` 在 `type != null` 时绕过普通字符串响应/WebView/bodyJs 分支，调用 `getByteArrayAwait` 后输出小写 hex；URL-option js 仍在取字节前执行。空白 type 不启用该分支。type 路径忽略 WebView、webJs、bodyJs 和响应 charset 解码。
- `SourceHttpResponse` 追加可选 `bodyBytes`，保持原有构造参数位置；OkHttp 普通文本路径保持 charset 解码，同时保留原始 bytes；type HTTP 路径直接输出 hex 并保留 bytes，不尝试解码文本。`SourceRequestFactory` 将 type 透传；type HTTP 请求仍保留 query/form charset 编码，但 responseCharset 置空。`SourceHttpGateway` 对 type 响应跳过 bodyJs。
- base64 `data:` URL 在 `OkHttpSourceRequestClient` 内联解码，绕过 Request.Builder/HTTP transport，并按固定上游完整解码，不设本地 8 MiB 限制。工厂对 data URI 提前返回，跳过 headers/cookies/HTTP 参数和 query/form 编码；仅允许非空 type + base64 data URI。
- 新增 resolver 3 项、gateway 1 项、OkHttp transport 3 项测试源码，当前计数分别为 36/19/19。仅静态检查，未运行 Gradle/单元测试/CI；不构成验证通过证据。未启动/取消 CI，未构建 APK，未使用服务器。

## 2026-12-12 第二阶段 AnalyzeRule scalar HTML4 unescape 时序修复（0921）

- 对照固定上游 `AnalyzeRule.getString` 的最终返回路径，确认完整 scalar/string 结果在字符串化后执行 HTML4 entity unescape；`isUrl=true` 的 scalar 也先 unescape，再执行 baseUrl 空值回退或 redirectUrl 绝对化。`getStringList(isUrl=true)` 是独立列表路径，不增加该 scalar unescape。
- 普通 `evaluateSourceRuleString` 原先直接返回 `current.toString()`，遗漏最终 unescape；`LegadoAnalyzeRuleUrl.resolveStringResult` 原先也未负责 URL scalar 的 unescape。现统一使用 `LegadoAnalyzeRuleUrl.unescapeHtml4`：普通 scalar 链在末尾调用，URL scalar 在绝对化前调用。`LegadoInitialPayloadEvaluator` 的 URL 分支改传入原始字符串，避免先解码后由 URL adapter 二次解码；非 URL initial payload 仍只解码一次。
- 新增 3 项回归测试源码：URL scalar 一次解码、普通多段 scalar 链最终解码、LinkedTreeMap URL initial payload 不重复解码。代码与测试已提交，但未运行 Gradle/单元测试/CI；不构成验证通过证据。提交：`ac8b6467`、`f7ec54ac`、`9e41dd88`、`e6f9485c`、`ea11470f`、`0e46fe05`。

## 2026-12-12 第二阶段 AnalyzeRule.getElement 初始 payload 与 CSS/XPath 组合结果审计（0918）

- 对照固定上游 `AnalyzeRule.getElement`（`330e606c`）与本地 typed evaluators：CSS 组合分支通过 `RuleCombinationEvaluator` 返回原生 `Elements` 顺序结果；XPath 组合分支返回原生 `JXNode` 列表。两者的组合运算在各自 mode-specific evaluator 内完成，不能先转换成字符串列表再包装。
- replacement 时序核对：上游对整个 mode 结果调用一次 `result.toString()` 后执行 replacement；本地多段 element pipeline 同样在单段结果边界统一字符串化，不应按 CSS/XPath 子元素逐项替换。
- 发现 0917 所述 initial payload 修复没有完整落到 `evaluateSourceRuleElement`：该方法仍以 `document.body` 初始化 current，且 @put 参数引用未定义的 `originalContent`。已修正为 `val originalContent = document.initialPayload?.raw ?: document.body`，current 与每段 @put 均使用该原始对象。
- 变更提交：`64809a91`（文档）与前序代码修复提交 `40b87978`。本轮未运行 Gradle、单元测试或 CI；dispatcher 测试源码计数仍为 55，不能记为通过。生产 Rhino/WebView/BaseSource 接线仍按阶段顺序延后。
- 下一步 0921：继续盘点第二阶段不依赖生产宿主的 AnalyzeRule/AnalyzeUrl 上游语义缺口；不启动/取消 CI、不构建 APK、不进入第三阶段。

## 2026-12-12 第二阶段 AnalyzeRule.getElement 初始 Any payload 与 Regex 首匹配边界（0917）

- getElement 起始 current 改为显式分类 initialPayload.raw（普通 HTTP 文档仍用 body），每段 @put 的 putContent 也固定为该原始初始值，避免 NativeObject/LinkedTreeMap 被占位 body 字符串替代。
- 对照 AnalyzeByRegex.getElement：新增独立首匹配 API，保留 group0 与 capture row，未匹配返回 null；上游对 null capture 使用强制解包，本地改为 typed PARSE failure，避免崩溃但不再错误返回空 capture。多段 Regex 的中间 && 阶段仍按完整匹配串拼接。
- 新增两项回归测试源码：LinkedTreeMap initial payload 直接 JSONPath 读取且 @put 收到原始对象；Regex 无匹配/null optional capture 边界。dispatcher 测试源码 55 项。未运行 Gradle/单元测试/CI，不构成通过证据。

## 2026-12-12 第二阶段 AnalyzeRule.getElement 多段原生对象链（0916）

- 对照固定上游 AnalyzeRule.getElement 的循环顺序，实现多段 SourceRule 链：每段先对原始 source content 执行 @put，再基于上一段原生值执行 makeUpRule；随后检查中间值 null，非 null 时按 Regex/WebJS/JS/JSON/XPath/Default 分派；最后仅在 suffix 存在时将 result.toString() 送入 replacement 并转成 String。null 中间值仍会执行下一段 @put/makeUpRule，但跳过该段 selector 与 replacement。
- CSS 阶段返回 Jsoup Elements，XPath 返回 List<JXNode>，JSONPath 返回原始 Any?，Regex 返回首个 group0+capture row，JS 保留 host raw Any?，WebJS 解码 JSON object/null。跨段不经通用字符串化，原生对象身份传递给下一阶段。
- 新增两项回归测试源码：CSS Elements→JS identity→XPath JXNode；JS null→后续 @put 仍执行而 selector 跳过。dispatcher 测试源码当前 53 项。未运行 Gradle/单元测试/CI，不构成通过证据。

## 2026-12-12 第二阶段 AnalyzeRule.getElement 单元素原生结果（0915）

- 对照固定上游 `AnalyzeRule.getElement` 与 `AnalyzeByRegex.getElement`：该 API 不等同于 `getElements` 的最终集合解包。CSS 返回原生 Elements，XPath 返回原生 JXNode 列表，JSON mode 返回 `getObject` 原始对象，Regex 返回首个匹配的 group0+capture row；JS 返回原始脚本值，WebJS 将结果解为对象 Map。若 SourceRule 带 `##` replacement，上游对 `result.toString()` 做替换并把结果转为 String。
- 新增 `evaluateSourceRuleElement` 单段入口：复用 SourceRule preparer 的 @put/makeUpRule，静态 CSS/XPath/JSON/Regex 分派保留原生结果；JS 使用 raw result host callback，WebJS 仅接受 JSON object/null；replacement 按上游字符串化边界处理。多段 SourceRule object pipeline 继续 fail-closed。
- 新增 CSS/XPath/JSON 原生结果与 Regex 首条捕获行测试源码；未运行 Gradle/单元测试/CI，不作为通过证据。

## 2026-12-12 第二阶段 AnalyzeUrl retry 上游语义（0914）

- 对照固定上游 `UrlOption.retry: Int?` 与 `OkHttpUtils.newCallResponse`：默认值为 0；负数通过 `coerceAtLeast(0)` 变为不重试；没有 0–5 的人为上限。此前本地 resolver、factory、transport 三处共同限制 `0..5`，会拒绝合法的 retry=6，并拒绝上游可安全归零的负值。
- 修正 resolver 使用整数语义保留 retry（null→0），移除 factory/transport 的 0–5 校验；现有重试循环对负值自然执行 0 次重试，HTTP 状态重试条件保持不变。
- 调整 resolver/factory 回归测试，并新增负数 retry 经真实本地 HTTP transport 只请求一次的测试源码。`LegadoUrlResolverTest` 仍 33 项、`SourceRequestFactoryTest` 仍 21 项、`OkHttpSourceRequestClientTest` 增至 16 项。
- 未运行 Gradle/单元测试/CI；不作为通过证据。

## 2026-12-12 第二阶段 AnalyzeUrl 空白选项归一化（0913）

- 对照固定上游 `AnalyzeUrl.UrlOption.setBody/setHeaders`：`body.isNullOrBlank()` 时归一为 null；`headers.isNullOrBlank()` 时归一为 null。此前本地 resolver 保留空白 body 并尝试 form 编码，空白 headers 字符串则被误判为格式错误。
- 修正 `LegadoUrlResolver`：空白 body 归一为 null，空白 headers 字符串归一为空 map；新增 1 项回归测试。`LegadoUrlResolverTest` 测试源码计数为 33；未运行 Gradle/单元测试/CI，不能记为通过。

## 2026-12-12 必读清单门禁与阶段顺序纠正（0912）

- 重新核对 `AGENTS.md`、Quick Start、总清单、第三类 Runtime 索引与 CI 摘要，发现 0911 后“立即接入生产 Rhino NativeArray/NOT_FOUND adapter”的下一步指令越过六阶段顺序；该生产宿主接线属于第三阶段，与当前第二阶段门禁冲突。已统一修正导航：0912 先盘点并补齐不依赖生产 Rhino/WebView/BaseSource 的 AnalyzeRule/AnalyzeUrl 上游语义缺口，生产 host adapter 延后至第三阶段。
- Run #5795（Actions ID `48879557006`）由前次文档 push 自动触发，现已结束且 `failure`。它是 Android debug build，不是 Legado Stage 1 或兼容性验证；本轮未启动/取消 CI，未运行 Gradle/单元测试，也未改运行时代码。

## 2026-12-12 第二阶段 AnalyzeRule collection-root 最终解包审计（0911）

- **0911：** 对照固定上游 `330e606c4d57e08adc056ff8ab7a4132c784da9a` 的 `AnalyzeRule.getElements` 最终分支及本地 `LegadoCollectionStageValue` / `LegadoCollectionPipelineEvaluator`。确认上游只将 List、Java Array、Rhino NativeArray 解包为结果列表；普通标量/对象返回空列表。List/Array/NativeArray 中的 null 与 `Scriptable.NOT_FOUND` 均按身份/空值过滤；NativeArray 按 length 逐索引读取。中间阶段必须将原始值原样交给下一 SourceRule，不能提前复制、字符串化或解包。
- 本地 typed stage 对应关系：JavaScriptValue 保留 List/Array 原对象用于下一阶段；Array 仅在最终 unwrap 转为 List；NativeArrayValues 保留原始宿主对象 identity，并延迟到最终 unwrap 调用 host reader，以捕获后续 JS 阶段对数组的修改；最终过滤 null、`MissingScriptValue` 和 host 注入的精确 NOT_FOUND 单例。reader 普通异常转 typed Failure，CancellationException 原样传播。现有 stage-value 与 pipeline 测试源码已覆盖这些契约。
- **发现的生产接线缺口：** `RhinoSourceScriptRuntime` 当前执行脚本后只返回普通 Rhino 结果，生产路径未调用 `LegadoCollectionStageValue.fromRhinoResult`，也未注入真实 `Scriptable.NOT_FOUND` 与 NativeArray reader。因而真实 Rhino NativeArray 若未经显式适配，会被包装成普通 JavaScriptValue，最终解包时被当作标量而丢弃。隔离 adapter 测试不能证明生产书源链已兼容。
- 本轮为固定上游与本地代码静态审计；未改运行时代码、未运行 Gradle/单元测试/CI，也未启动 APK 构建。Run #85 与 Run #5362 的失败/未验证状态保持不变。
- **下一步 0916：** 继续盘点第二阶段静态 AnalyzeRule/AnalyzeUrl 剩余上游语义缺口，只推进不依赖生产 Rhino/WebView/BaseSource 的契约和实现。生产 Rhino NativeArray/NOT_FOUND adapter 延后至第三阶段；不启动/取消 CI、不构建 APK。

## 2026-12-12 第二阶段 AnalyzeByJSonPath getObject/getList 与 collection 入口（0910）

- **0910：** 对照固定上游 `AnalyzeByJSonPath.getObject/getList` 和 `AnalyzeRule.getElement/getElementsRaw/getElements`。`getObject` 直接返回 `ctx.read(rule)` 原始对象，不做集合转换；`getList` 单路径严格按 `List<Any>` 读取并复制为 `ArrayList`，不接受 Java Array、标量或 null；空规则、路径读取异常及非 List 均回退空列表。组合规则按 `&&/||/%%` 递归分支，空列表跳过，`||` 首个非空短路，`%%` 按首个非空列表长度交错且跳过 null 项。`getElement` 的 JSON mode 使用 getObject；`getElementsRaw/getElements` 的 JSON mode 使用 getList。当前本地 collection pipeline 每个 JSON stage 已统一经 `LegadoJsonPathResultAdapter.parse/getList`，ReadContext 复用、String/其他对象按上游方式解析；不再将 Java Array 当作 List。原始 `getObject` 入口与 collection getList 分别保留 typed Failure/上游空列表回退。测试源码在现有 JSONPath evaluator/result-adapter 测试中扩展类型、异常与parse边界；测试总数未增加。未运行 Gradle、单元测试或 CI；生产 Rhino host 未接线。

## 2026-12-12 第二阶段 AnalyzeByJSonPath innerRule 与 scalar/list 组合语义（0909）

- **0909：** 对照固定上游 `AnalyzeByJSonPath.getString/getStringList` 与 `RuleAnalyzer.splitRule/innerRule`。确认 splitRule 先选最早出现的顶层运算符，再按该运算符切分并递归；scalar `getString` 只识别 `&&/||`，`%%` 不作为 scalar 组合符；`getStringList` 识别 `&&/||/%%`。scalar `&&` 按分支顺序拼接非空结果并以换行连接，`||` 在首个非空分支短路；list `&&` 顺序拼接，`||` 首个非空分支短路，`%%` 按位置交错且行数由首个非空结果限制。
- `innerRule("{$.")` 使用平衡花括号；只有 nested getString 返回非空文本才替换 token，未解析 token 按上游 innerRule 游标推进规则保留；若没有任何 token 成功替换，则回退读取完整原始规则。scalar 单路径 List 以换行拼接，scalar/null 调用 `toString()`；list 单路径 List 逐项 `toString()`，scalar/null 包成单项列表。路径读取异常按上游分别回退空字符串/空列表。
- 新增隔离 `LegadoJsonPathRuleAdapter`，只提供 scalar `getString` 与 list `getStringList` 契约，不接生产 Rhino host、不改 collection-root pipeline；新增 6 项测试源码覆盖 nested token、未解析 token、null、List、&&/||/%% 和读取异常默认值。未运行 Gradle、单元测试或 CI；不构成通过证据。
- **下一步 0911：** 审计 collection-root 最终解包与固定上游 `AnalyzeRule.getElements` 的 List/Array/NativeArray/null/`Scriptable.NOT_FOUND` 过滤时序及跨阶段对象身份；仍不接生产 Rhino host。

## 2026-12-12 第二阶段 AnalyzeByJSonPath raw result 与 scalar/list 解包契约（0908）

- **0908：** 对照固定上游 `AnalyzeByJSonPath.parse/getString/getStringList/getList`：输入为 `ReadContext` 时复用原 context，String 解析为 JSON，其余对象直接交给 `JsonPath.parse(Any)`；raw `read` 结果保持 Any?，不提前字符串化或转换 Rhino sentinel。成功读取后，`getString` 对 List 用换行拼接、其他值（含 null）调用 `toString()`；`getStringList` 对 List 逐项 `toString()`，标量（含 null）包装成单元素字符串列表；`getList` 只接受 List 并复制为 ArrayList，scalar/array/非 List 不强转成集合。上游读取异常由各 API 捕获并分别回退空字符串/空列表；隔离 adapter 保留 raw read 的 typed Failure，便于边界诊断。
- 新增独立 `LegadoJsonPathResultAdapter`，仅实现单路径 raw/string/string-list/list 结果形状，不接 SourceRule 组合、innerRule 或生产 Rhino host；新增 7 项测试源码覆盖 ReadContext 复用、String/原生对象解析、null/标量/异构 List/Map/Array 与异常默认值。未运行 Gradle、单元测试或 CI；不能记为通过。
- 本轮确认 `Scriptable.NOT_FOUND` 的过滤属于 `AnalyzeRule.getElements` 最终 JS collection unwrap，不属于 `AnalyzeByJSonPath` 的 JSONPath 结果转换；JSONPath adapter 不做 NOT_FOUND identity 过滤，也不把 Rhino NativeArray 猜测成 List。

## 2026-12-12 第二阶段 NativeObject raw result 与 preparer callback 边界（0907）

- **0907：** 对照固定上游 `AnalyzeRule.getString/getStringList`、`SourceRule.makeUpRule` 与 `evalJS`：NativeObject 的 JS/JSONPath 标量结果按原始对象 `toString()`，null 最终变为空字符串；`getStringList` 对 String 按换行拆分，对 List 仅做擦除后的 `as? List<String>`，不逐项 stringify，null/Undefined/NOT_FOUND/数组/其他非 List 结果保持 null（URL 模式非 List 则为空列表）。新增矩阵源码覆盖 JS/JSONPath 标量 null、Undefined、NOT_FOUND、数组值，以及 list 路径对非 List 值的 null 结果；保留异构 List 原对象与元素类型。
- 修正 `LegadoSourceRulePreparer` 的 callback 边界：@put nested-rule 求值、变量写入、@get 读取、nested-rule 插值和 JS 插值抛出的普通异常均转 typed `EngineResult.Failure(UNKNOWN)`；`CancellationException` 原样传播。动态插值仍按上游 null 省略、其他原始值字符串化；增加反向求值时序与 null/Undefined/NOT_FOUND/数组字符串化测试。
- 新增 initial payload 3 项测试源码（累计 32 项）及 preparer 3 项测试源码（累计 15 项）。未运行 Gradle、单元测试或 CI；本轮没有新增通过证据，生产 Rhino/WebView host 仍未接线。

## 2026-12-12 第二阶段 Rhino typed result adapter 与 getStringList 类型契约（0906）

- **0906：** 对照固定上游 `AnalyzeRule.getStringList` 确认最终返回不是通用 List 转换：null 保持 null，String 先按换行拆分，URL 模式只对 List 逐项转绝对 URL（非 List 返回空列表），非 URL 模式执行 JVM 擦除后的 `result as? List<String>`，不把 List 元素逐个 stringify；因此 JS/JSONPath 返回 Rhino NativeArray、Array、Scriptable.NOT_FOUND 或其他非 List 对象时，getStringList 非 URL 返回 null，URL 返回空列表。修正 initial payload evaluator 的 nullable `List<String>?` API 与 URL dispatcher，保留 List 原对象和元素类型。
- 新增显式 Rhino collection host adapter：只按固定上游 NativeArray 精确类名识别，host 提供 `Scriptable.NOT_FOUND` 单例及 NativeArray 元素读取 callback；中间阶段继续传递原始 NativeArray identity，元素读取 callback 延迟到最终解包才调用，以观察后续 JS 阶段的数组修改；最终过滤 null/NOT_FOUND。普通 List/Array 不复制，NOT_FOUND 按对象 identity 过滤；callback 异常转 typed Failure，CancellationException 原样传播。collection pipeline 接受该显式 wrapper，不二次包装。
- 新增 3 项 initial payload 测试、4 项 collection stage adapter 测试、2 项 collection pipeline 集成测试；源码计数分别为 29、11、20。另加 test-only NativeArray class-name fixture。未运行 Gradle、单元测试或 CI；生产 Rhino/WebView host 尚未接线，不得记为通过。

## 2026-12-12 第二阶段 scalar JS 原始结果保真（0901）

- **0901：** 为 `LegadoSourceRuleContext` 增加 `evaluateJavaScriptResult(script, content): EngineResult<Any?>`，默认适配既有 String callback，生产宿主可覆盖返回原始 JS 值。scalar dispatcher 的 JS mode 改用 raw callback；null 保留为 null、跳过 replacement；非 null 对象不经提前 `toString()`，可原样传入下一 JS segment；仅 replacement 时按上游 `toString()` 语义转换。最终 API 仍返回 String。新增 2 项 dispatcher 测试源码，覆盖 null + 后续 @put/null selector skip 边界、Map 跨 JS segment 的对象身份；dispatcher 测试源码累计 49 项。未运行 Gradle、单元测试或 CI。

## 2026-12-12 第二阶段 @get 变量作用域与初始 payload 分支审计（0900）

- **0900：** 对照固定上游 `AnalyzeRule.get/put` 确认 @get 读取优先级：localBindings（显式存在的空字符串也直接返回）→ bookName/title 特殊值（对应 owner 存在时直接返回）→ chapter、book、ruleData、source 的首个非空值 → 空字符串；@put 写入优先级为 chapter→book→ruleData→source。当前 `LegadoSourceRuleContext` 只有 get/put callbacks，没有生产 owner，实现层不虚构存储对象；补充接口契约说明与 1 项 preparer 测试源码，验证 @get 委托和显式空值保留，未执行。
- 固定上游 `getString/getStringList` 对初始 `NativeObject` 与 `LinkedTreeMap` 有独立首段快捷分支：NativeObject 执行首段 put/makeUpRule/JS或JSON或属性访问及替换；LinkedTreeMap 直接按首段 rule 取 key，跳过 put/makeUpRule/selector/suffix 和后续段。当前 `SourceDocument.body` 仅 String，不能保真承载两种初始对象；scalar JS callback 返回 String，也不能表达 JS null/原始对象。暂不伪造兼容。
- scalar 通用分支时序核对为 put→makeUpRule→result null 检查→selector（规则空且存在替换后缀时跳过 selector）→replacement；collection-root 保持独立，不执行 makeUpRule/replacement。
- 未运行 Gradle、单元测试或 CI。

## 2026-12-12 第二阶段标量 @put 原始内容作用域（0899）

- **0899：** 对照固定上游 AnalyzeRule.putRule，确认它调用 getString(valueRule) 时不传 mContent，因此标量每个 SourceRule 的 @put 都针对 AnalyzeRule 原始 content 求值；makeUpRule 的 @get、捕获组与 JS 插值仍针对当前阶段 result。将 preparer 的 putContent 与动态 content 分离，scalar dispatcher 每段传 document.body。新增 1 项 dispatcher 回归测试，dispatcher 测试源码累计 47 项。未运行 Gradle/单元测试/CI。

## 2026-12-12 第二阶段标量 makeUpRule 动态插值语义（0897–0898）

- **0898：** 为标量 makeUpRule 插值增加原始 JS 值回调 contract；默认适配既有 String callback，允许宿主返回原始 Any?。按固定上游规则格式化：null 不追加，String 原样，整数 Double 使用无小数格式，其他对象调用 toString()。新增 1 项 preparer 测试源码，累计 11 项。未运行 Gradle/单元测试/CI。
- **0897：** 对照固定上游 SourceRule.makeUpRule，修正动态片段按逆序执行副作用、最终按原文本顺序拼接；嵌套规则识别前缀限定为 @、$.、$[、//，单斜杠 XPath 样式不视为嵌套规则引用而交给 JS。新增 2 项 preparer 测试源码。未运行 Gradle/单元测试/CI。

## 2026-12-12 第二阶段 typed collection pipeline 与 @put 时序审计（0888–0896）

- **0896：** 对照固定上游 `AnalyzeRule.getElements` 最终解包分支：List/Array/NativeArray 转为列表并过滤 null/`Scriptable.NOT_FOUND`，其他标量返回空列表；NativeArray 只能由宿主精确识别后包装。新增 pipeline 跨段测试，验证 host-confirmed NativeArray 原始对象身份传递到下一 JS stage，最终再从 wrapper 解包；pipeline 测试源码累计 18 项。未运行 Gradle/单元测试/CI，生产 Rhino adapter 尚未接入。
- **0895：** 在完整多段 collection pipeline 测试入口覆盖各 mode 的组合规则：CSS、XPath、JSONPath 各自验证 `||` 首个非空 fallback 与 `%%` 按首个非空结果长度交错；Regex 验证 `&&` 保持 Regex 子阶段抽取语义，不误套列表组合逻辑。新增 4 项 pipeline 测试源码，累计 17 项。未运行 Gradle/单元测试/CI；生产 Rhino/WebView raw callbacks 仍未接入。
- **0894：** 新增跨模式 typed collection pipeline 回归夹具：CSS Elements 经 raw JS identity 后交给 XPath JXNode consumer；JSONPath 原生 Map 列表经 raw JS 转 HTML 后交给 CSS Element consumer。覆盖 CSS→JS→XPath 与 JSON→JS→CSS 两条多段链路，确认 typed payload 由各 mode-specific consumer 原生消费，未通过通用字符串化中转。新增 2 项 pipeline 测试源码，pipeline 测试源码累计 13 项；未运行 Gradle/单元测试/CI，生产 Rhino/WebView callbacks 仍未接入。
- **0893：** 对照固定上游 `AnalyzeRule.splitSourceRule`、`getElements`、`putRule` 核对 collection 多段行为：先按 JS_PATTERN 分段，再按 WebJS_PATTERN 分段（保持固定上游实现顺序）；每个 SourceRule stage 都先执行自己的 putMap，再判断当前 result 是否为 null；putMap 的 value 通过 `getString(valueRule)` 求值，默认使用 AnalyzeRule 原始 content，不使用当前中间 payload。当前 pipeline 已按原始 `document.body` 执行 @put，并在 null 检查前执行。新增 2 项 pipeline 测试源码，覆盖跨段 @put 原始 content 作用域，以及前段 JS 返回 null 后后续 stage 的 @put 仍执行；pipeline 测试源码累计 11 项。未运行 Gradle/单元测试/CI。
- **0892：** 新增 `LegadoCollectionPipelineEvaluator` 与 `LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionPipeline`，按 SourceRule 段逐段执行 `@put`，按 DEFAULT/XPATH/JSON/REGEX/JS/WEB_JS 分派，并将前一阶段的原生 typed payload 交给下一阶段；collection-root 不执行 makeUpRule 或 replacement suffix。新增 raw JS `Any?` callback 与 WebJS 对象列表解码 callback contract，默认实现 fail-closed，尚未连接生产 Rhino/WebView。补齐 JSONPath typed payload 的 `&&`/`||`/`%%` 组合读取和类型保真。新增 pipeline 9 项、stage value 7 项、JSONPath 2 项测试源码，未执行；补齐 JS null 中间值跳过后续阶段和 host-confirmed NativeArray 原生对象身份保留/最终解包测试。
- **0891：** 复核并登记 CSS/XPath/JSONPath/Regex 四种 mode-specific typed payload consumers；它们分别使用 `evaluateElementNodesFromPayload`、`evaluateNodesFromPayload`、`evaluateValuesFromPayload`、`evaluateSourceRuleRowsFromPayload`。不存在通用 `evaluateCollectionPayloadStage` 方法；统一 SourceRule 多段执行入口由 0892 提供。
- **0890：** 新增 Regex `evaluateSourceRuleRowsFromPayload`，按固定上游 `res.toString()` 消费任意前序对象，最终仍保留 group 0 与所有捕获组的二维行；新增 1 项测试源码。
- **0889：** 新增 XPath `evaluateNodesFromPayload`，对 JXNode、Document、Element、Elements 使用上游对应原生上下文；JXNode Element 保持节点上下文，其他对象走 `toString()` + SourceHtmlParser 语义；新增 3 项输入矩阵测试源码。
- **0888：** 新增 CSS `evaluateElementNodesFromPayload`，Element 与 Element-backed JXNode 原样复用，其余对象按上游 `toString()` 后解析；新增 3 项输入矩阵测试源码。
- 0887 JSONPath typed consumer 后续在 0892 补齐组合运算。当前源码计数：CSS evaluator 27、XPath evaluator 14、Regex evaluator 25、JSONPath evaluator 20、collection pipeline 9、stage value 7；均未执行 Gradle/单元测试/CI。

## 2026-12-12 第二阶段 JSONPath typed payload consumer（0887）

- **0887（第二阶段 JSONPath typed payload consumer）：** 新增 `JsonPathRuleEvaluator.evaluateValuesFromPayload(payload, expression)`，直接消费前一阶段的原生 `ReadContext`、JSON 字符串、Map/List 等 Any 对象；字符串按 JSON 文本解析，非字符串对象直接交给 `JsonPath.parse(Any)`，返回原生 List 值，不经 `SourceDocument.body` 中转。新增 3 项测试源码，覆盖 Map、原生 List、JSON String、数字/布尔/字符串类型保真和缺失路径空列表。仅新增源码与静态检查，未运行 Gradle/测试/CI；CSS、XPath、Regex typed consumers 和多段 dispatcher 仍未完成。
- 新增测试源码 3 项；JSONPath evaluator 测试源码累计 18 项，未执行。
- CSS/XPath/JSONPath/Regex typed payload consumers 已接入多段 collection pipeline；默认 JS/WebJS host callbacks fail-closed，生产 Rhino/WebView 尚未接线。

## 2026-12-12 第二阶段 collection typed consumer 实施门槛纠偏（0886）

- **0886（第二阶段 collection typed consumer implementation gate）：** 复核 0885 后发现 Quick Start 与 CI Summary 仍保留“直接实现多段 dispatcher”的旧指令，与 0885 已确认的 mode-specific typed consumer adapters 前置步骤冲突。本轮先冻结多段 dispatcher 的实现入口，统一唯一下一步为 adapters + 输入类型矩阵测试。实现时 CSS/XPath/JSONPath/Regex 必须分别消费上游原生类型；不得以 `SourceDocument(body = payload.toString())` 作为通用适配。JS/WebJS 继续等待 raw host value contract。仅完成文档顺序纠偏与源码边界复核；未改生产/测试代码，未执行 Gradle、测试或 CI。
- 统一实施顺序：先补 mode-specific typed consumer adapters 和输入矩阵测试，再接多段 collection dispatcher。禁止把 typed payload 通用字符串化后塞入 `SourceDocument.body`。
- 本轮没有生产/测试代码改动；没有运行 Gradle、单元测试或 CI。

## 2026-12-12 第二阶段 collection typed consumer 上游审计（0885）

- **0885（第二阶段 collection typed consumer audit）：** 对照固定上游 `AnalyzeByJSoup`、`AnalyzeByXPath`、`AnalyzeByJSonPath`、`AnalyzeByRegex` 构造器确认跨阶段输入不能统一转字符串：CSS 对 `Element` 直接复用节点，对 `JXNode` 仅在其为 Element 时复用、否则解析其文本；其他对象（包括 `Elements`）经 `toString()` 后按 HTML 解析。XPath 对 `JXNode` 保留节点（非 Element 节点改解析其文本），对 `Document/Element/Elements` 原生建树，其他对象按字符串解析。JSONPath 对 `ReadContext` 复用，对 String 解析文本，对其他对象直接 `JsonPath.parse(Any)`。Regex 的输入是上游 `res.toString()`。这确定了后续按 Mode 建立 typed consumer adapter 的准确边界；本次仅静态审计，未改源码、未运行测试。
- 明确了各模式的跨阶段输入契约：CSS 优先保留 Element/JXNode Element，其他值按 `toString()` 解析 HTML；XPath 原生接受 JXNode、Document、Element、Elements；JSONPath 对非 String/ReadContext 输入直接解析 Any；Regex 按上游 `res.toString()` 消费。
- 发现当前本地 typed stage evaluators 主要仍以 `SourceDocument(body: String)` 为输入，尚未提供完整的 typed payload consumer adapter；因此本轮不虚构多段执行，不把 typed 值先序列化再假称保真。
- 本轮只完成固定上游源码与本地输入边界静态审计；未改生产源码/测试源码，未运行 Gradle、单元测试或 CI。
- **下一步：** 先补 mode-specific typed consumer adapters 和输入矩阵测试，再接多段 collection dispatcher。

## 2026-12-11 第二阶段 AnalyzeRule typed collection stage（0884）

- 新增 `LegadoCollectionStageValue`，按上游 collection-root 的中间值类型分别表达 CSS `Jsoup Elements`、XPath `List<JXNode>`、JSONPath `List<Any?>`、Regex 二维捕获行、WebJS 对象列表、JS 原始返回值及经宿主识别的 NativeArray 列表。
- 新增 `CssRuleEvaluator.evaluateElementNodes`：集合解析保留原生 Jsoup Element 对象；原有 `evaluateElements` 作为 outerHtml 字符串兼容适配层。
- 新增 `JsonPathRuleEvaluator.evaluateValues`：保留字符串/数字/布尔/Map/List 等原始值，不在 collection stage 边界序列化。
- 新增 `LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionStage`：支持单段静态 CSS/XPath/JSONPath 与 all-in-one Regex typed 分派；先逐段执行 @put，不调用 makeUpRule，不执行 replacement suffix。
- JS/WebJS 因当前宿主 callback 只返回 String，尚不能提供上游 raw Any/NativeArray；typed stage 入口明确 fail-closed。组合表达式在 native stage values 的组合规则完成前也 fail-closed；多段 collection 尚未开放。
- 新增 12 项测试源码（stage value 6 项、typed dispatcher 6 项）；未执行 Gradle、单元测试或 CI。仅完成静态代码检查；不构成验证通过。
- **下一步：** 实现多段 collection dispatcher，逐段把前一阶段 typed payload 原样传给下一阶段，逐步接通可证明类型兼容的消费路径，并保持最终集合解包/过滤与上游一致。

## 项目定位

目标是制作独立安装的坏坏猫 1.5.0.5 增强客户端，尽量保留原版 UI 和操作流程并接入 Legado 能力。当前仍是可构建增强原型，不是已完成原版复刻或可发布成品。

## 已完成（代码/文档层面）

- [x] Android 工程、独立客户端包结构和 GitHub Actions Debug 构建流程。
- [x] Legado 上游版本固定、部分依赖与许可证记录。
- [x] 书源 JSON 导入/导出和原始字段保留（旧 AtomicFile 为只读迁移输入；Room writer 尚待验证）。
- [x] 有边界的 HTTP(S) 请求、重定向校验、URL 模板处理。
- [x] Android 默认书源 HTTP 客户端按书源隔离并持久化 Cookie（应用私有存储；不等于完整 Legado 登录系统）。
- [x] 正文解析后缓存到应用私有磁盘（64 MiB 总上限、12 小时新鲜期，网络失败时可回退到过期缓存）。
- [x] CSS/XPath/JSONPath 混合嵌套组合递归解析；搜索/发现列表支持 JSONPath 根及逐条 JSONPath 字段。
- [x] CSS 书源规则的受限解析子集，搜索、详情、目录、章节内容路径。
- [x] 目录与章节分页、重复 URL/重定向/fragment 循环保护及对应回归测试。
- [x] Legado 替换规则本地目录、JSON 编解码、启用/范围筛选、字面量与受限正则替换。
- [x] 有边界的 Rhino 替换规则执行器；仅支持受限上下文，不等同完整 Legado JS 环境。
- [x] 开发阅读页的章节阅读、进度/书签基础能力与 CSS 自定义方案管理。
- [x] 独立阅读历史页与历史记录持久化；历史记录页长按仅删除阅读历史（不删除书签/收藏）。首页不再显示未经用户要求添加的最近阅读面板。
- [x] 阅读 CSS 多方案、子选择器命名/备注、启停、复制、排序、预览、冲突提示、导入导出和资源上限。
- [x] CSS 选择器、净化器、规则顺序与输出大小的单元测试。
- [x] 先前基线提交 `e226dd6b559c` 的 CI 曾全部通过：契约测试、受限 Rhino 宿主测试、Android Debug APK 组装和产物上传均成功。Actions：[run #43845483951](https://github.com/xkszds/badcat-legado-client/actions/runs/43845483951)。该产物不是当前分支构建。
- [x] 历史分支 `fix/favorites-search-ui` 的提交 `106134128b648b57579cfb86431a1aef63b07d2d` 曾通过完整 CI：362 项契约测试、受限 Rhino 宿主测试、Android Debug APK 组装及产物上传均成功。Actions：[run #44173422055](https://github.com/xkszds/badcat-legado-client/actions/runs/44173422055)。该历史结果不代表当前 main 的验证状态。

## 尚未完成（主要交付阻塞项）

### P0：必须完成才能称为目标客户端

- [ ] **原版 UI 还原**：逐页重建搜索首页/结果、书籍详情、目录、书架/文件夹、阅读页和设置页；以原 APK 资源和参考截图逐屏比对。首页搜索栏位置设置位于「设置 → 布局」，当前不显示最近阅读面板；整页结构和截图仍未达到原版验收。
- [ ] **完整 Legado 规则运行时**：补齐上游模型和规则实体、AnalyzeRule/AnalyzeUrl、CSS/XPath/JSONPath 等解析、JS 绑定、请求头/Cookie/缓存/代理等宿主环境，以及初始化/持久化依赖。当前 CSS 解析器和 Rhino 都只是有界子集。
- [ ] **端到端适配**：将完整引擎接入原版搜索、详情、目录、阅读和书架 UI，验证来源切换、错误呈现、章节导航和离线/缓存策略。
- [ ] **原版净化功能迁移**：通过方法级证据确认 ADBlockUtils、AdBlockPresenter、AdMark 服务、PPRule 的真实数据结构、调用时机与行为；分别实现 WebView/页面广告过滤、AdMark、目录/分页/视频规则。现有 Legado 正文替换不能代替这些功能。
- [ ] **真机验收**：在目标 Android 设备安装独立包，完成导入书源、搜索、详情、目录翻页、章节分页、阅读、CSS、书签、进度、异常/断网、净化开关等回归测试；截图核对 UI。
- [ ] **发布包**：完成包名/版本/权限/崩溃检查、正式签名流程、可复现 Release 构建和安装升级验证。当前产物是 Debug APK。

### P1：分发前必须完成

- [ ] **GPL-3.0 对应源码交付**：将 CI 下载的上游 Rhino JAR/扩展源码及修改记录纳入可复现的源码交付方案，提供构建脚本、许可证、版权和修改声明。
- [ ] **第三方资产与许可证审查**：核对图标、字体、图片、依赖库和原版资源使用边界。
- [ ] **安全与稳定性验收**：审计 JS 沙箱逃逸面、资源上限、网络重定向、文件导入、WebView、存储迁移和异常恢复。

## 重要差距说明

- CI 通过只说明自动化测试和 Debug APK 打包成功，不代表 APK 已在手机安装运行。
- 已有书源导入不代表所有 Legado 书源都能运行。
- 已有 CSS 阅读自定义仅针对客户端生成的阅读 DOM，不是任意网站原始页面 DOM。
- 已有 Legado 替换规则不代表坏坏猫原有广告净化、AdMark、PPRule 已移植。
- 已有书签/进度为开发阅读器基础能力，不代表原版阅读体验和完整数据模型。
- 原 APK 必须保持只读；新客户端使用独立包身份，不覆盖原应用或其数据。

## 执行顺序（以 AGENTS.md 六阶段为准）

1. 官方上游模型与无损序列化。
2. 完整 AnalyzeRule / AnalyzeUrl。
3. Rhino 扩展 API、BaseSource 与 JS 生命周期。
4. 统一搜索、详情、目录、正文执行链。
5. 批量正文、缓存令牌与持久化。
6. 最后进行坏坏猫 UI 集成与完整验收；保留原版 UI。

原版净化、GPL 源码交付、许可证审查、正式签名和 Release 交付仍是后续交付事项，按各自门槛处理，不得提前打乱上述核心开发顺序。测试“两层”与上述“六阶段开发顺序”是两套不同维度：第一层测试整体完成后，才进入第二层八大类验收。


## Latest batch status (2026-11-16)

- Working branch: `fix/favorites-search-ui`; latest inspected head: `05e3a0238e077f011cfa5a7486078038f49d6f9a`.
- Pull request: [#2](https://github.com/xkszds/badcat-legado-client/pull/2), still open and mergeable at the last inspection.
- New code in this batch includes recursive mixed CSS/XPath/JSONPath scalar rules, JSONPath collection extraction for search/TOC, per-item JSONPath search fields, and explicit `@js:` marker disambiguation.
- Latest current-head CI run failed. Workflow log retrieval was unavailable in the latest attempt; do not infer that current-head tests or APK assembly passed.
- The full second category remains incomplete: full upstream AnalyzeRule/AnalyzeUrl semantics and JS host bindings, login/session helpers, source corpus compatibility, original UI integration, purification migration, device acceptance and release signing are still open gates.


## 2026-11-17 current batch update

- Working branch: `fix/favorites-search-ui`.
- Home layout settings now use three positions (8/24/40dp); MainActivity re-reads the saved position on return and applies the margin to the live search-bar view. Device verification is still required.
- The dedicated search page aligns the back control and search bar to the same 48dp row. Initial state shows search history only; source chips (without a separate “全部” chip) and pagination are hidden until an actual search is submitted.
- The home screen no longer adds a recent-reading panel that the user did not request.
- Bottom navigation uses a shared 24dp custom line-icon family and tap ripple/scale feedback. Personal-page feature icons use the same custom family; duplicate正文替换 entry, favorite count and avatar-top “我的” label are removed.
- Favorites overflow is a larger horizontal three-dot action.
- Legado runtime increment in progress: upstream `@@` forced-default CSS mode is now dispatched explicitly and covered by scalar and collection tests. This is not full AnalyzeRule compatibility.
- Badcat purification increment in progress: AdMark matching now rejects non-HTTP(S) schemes while preserving the verified exact-host + integer-array URL regex behavior; regression tests cover scheme and host boundaries. Original `markRules` DOM deletion semantics remain unimplemented because their exact contract is not recovered.
- The remaining parallel tracks are: complete more upstream AnalyzeRule/AnalyzeUrl semantics; recover and implement AdMark DOM deletion only from verified method-level evidence; continue PPRule/page-video runtime; and finish original UI/device parity, source corpus and release gates.
- The latest fully verified UI-only build was commit `1cdf5604380038b275e49f8b85a6a35f6391a20e`, Actions run [#44076883907](https://github.com/xkszds/badcat-legado-client/actions/runs/44076883907). Later parallel commits are not yet covered by that run; wait for a fresh build of the current HEAD before distributing another APK.


## 2026-11-17 parallel category work

- Legado: `@@` forced-default JSoup mode is dispatched; default-mode `@` chained selector stages, legacy `children/class/tag/id/text` heads and bounded numeric index suffixes are supported by the selector adapter. Contract tests cover chained and scalar forms. Remaining upstream AnalyzeRule gaps remain substantial.
- Badcat AdMark: the original APK/DEX ZIP were re-materialized read-only and their hashes verified. DEX method inspection confirms the `adMark` bridge handler, confirmation flow, one-item JSON payload sent to `onDeleteAd`, and `getInfoFromJS` callback for the page URL-pattern list. The client models/tests that payload and now imports both the original nested `markItems/ruleItems` JSON subset and the previous flat export; export uses the original nested shape. Server `adBlockJsInject` is intentionally not auto-installed. The client still does not call the page callback or remove DOM nodes.
- AdMark URL matching is restricted to HTTP(S), with exact host matching and the confirmed integer-array-to-regex `find()` semantics. `markRules` remains opaque until the page-side deletion contract is recovered.
- PPRule remains a separate pending track: DEX consumers now confirm the novel/comic/video dispatch paths, regex/XPath extraction, comic image URL fallback, and video path/episode selectors. The wire-compatible decoder and complete execution semantics remain unimplemented; see `docs/badcat-pp-rule-runtime-evidence.md`.
- These parallel changes are committed on `fix/favorites-search-ui`; they still require a fresh CI run against the current branch HEAD and, later, device-level validation.


## 2026-11-17 all-category parallel batch

- The shared main and fix/favorites-search-ui line is anchored at the unified CI-tested baseline; the active development branch now advances all workstreams together rather than waiting for one category to finish.
- Home/favorites/search UI: removed the two requested home shortcuts (排行榜、今日抽奖), retained the earn-cash shortcut, and kept the explicit-source-status cover badge in search results and favorites. Badge priority is 完结 → 连载 → 更新; missing/unrecognized source metadata produces no badge.
- Reader CSS: added regression coverage that rejects script-like declaration values and at-rules while retaining safe declarations.
- Legado rule runtime: added regression coverage for selector attribute values containing && and ||; this is a guard against incorrectly splitting quoted CSS attribute content, not a claim of full AnalyzeRule support.
- Badcat PPRule: added a bounded href/title extraction helper for the verified XPath/regex video element subset. It resolves relative HTTP(S) targets, deduplicates by URL and rejects unsafe schemes/blank labels. The caller supplies the specific rule; original video path/episode grouping and JavaScript semantics remain unimplemented.
- Badcat AdMark: the verified data codec, URL filtering and WebView injection preference path remain active; DOM deletion/long-press marking are still blocked on recovering the exact original callback semantics. No guessed DOM script was added.
- Validation gate: run the complete contract tests, bounded Rhino host tests and Android Debug APK assembly on the newest commit before calling this batch green. CI success does not replace Android device acceptance.


## 2026-11-17 parallel continuation (PPRule safety + UI/reader/Legado tracks)

- PPRule video href extraction now resolves links through URI resolution and accepts only absolute HTTP/HTTPS targets with a host and without embedded user credentials. Protocol-relative links are supported; malformed scheme-relative values and credential-bearing URLs are rejected.
- Added regression tests for malformed HTTP URI forms, credential-bearing links, protocol-relative links and duplicate resolved episode URLs.
- The existing novel-cover status badge is wired into both search results and favorites, and the favorite JSON model persists the source status; labels are based on explicit source metadata only (完结 > 连载 > 更新).
- The active branch continues to carry CSS safety regressions, quoted selector-operator regressions and bounded PPRule video extraction from the previous parallel batch. AdMark DOM deletion remains deliberately unimplemented until exact original semantics are recovered.
- The latest main-line build is still being checked independently; the next branch CI run must validate this new PPRule hardening before it is treated as green. Device/UI acceptance remains outstanding.


## 2026-11-17 all-workstream parallel batch (continued)

- Latest previously verified baseline `9f12c7c311aca66cb7a2067d90297412944bb03a` passed its contract/Rhino/Debug APK workflow and was fast-forwarded to `main` and `automation/chapter-redirect-cycle-guard-20261116`.
- New UI regression tests cover novel cover badge precedence (完结 > 连载 > 更新) and ensure unrelated source metadata does not produce invented labels.
- New reader CSS tests cover malformed nested selectors, commas inside `:not()`/attribute values, and scoping of comma-separated selector groups while retaining valid declarations.
- These tests join the PPRule video URL hardening/tests already included in `9f12c7c`; no DOM-removal behavior is inferred for opaque AdMark `markRules`.
- The current working branch contains this additional UI/CSS test batch; wait for its own CI before syncing it to the unified main line or publishing a new APK.
- Remaining project gates are still substantial: full upstream Legado AnalyzeRule/AnalyzeUrl and JS host compatibility, original UI page-by-page parity, complete Badcat AdMark/PPRule behavior, end-to-end source corpus testing, Android device acceptance, and release/source-license delivery.


## 2026-11-18 unified parallel continuation

- All five workstreams continue on the shared `fix/favorites-search-ui` branch; the verified unified CI baseline is `106134128b648b57579cfb86431a1aef63b07d2d` (run #44173422055).
- Legado contract tests (362), bounded Rhino host tests, Android Debug APK assembly and artifact upload all passed for that exact commit. Artifact SHA-256: `a0227b5b66675954a12e8b544a1d788a1b836bf00e5a57fa8999fcc3007b5339`.
- Reader/UI stability: cover image loading now needs a bounded pending-work queue; this is being added with an executor contract test to prevent unbounded task accumulation during rapid list scrolling.
- Passing CI does not close the remaining P0 gates: full upstream Legado compatibility, full original UI parity, complete AdMark/PPRule behavior, real-device acceptance and release signing remain incomplete.


## 2026-12-08 搜索详情返回故障与 Legado 核心补齐记录

### 已登记故障（待修复/待验证）

- [ ] **搜索结果详情返回闪退/错误回主页**：故障入口明确为「搜索小说 → 点击搜索结果 → 进入 SourceBookActivity → 返回」。不是书架中的小说入口。用户反馈返回时闪退，或错误跳回主页。
- 当前代码检查：搜索结果卡片通过普通显式 Intent 启动 SourceBookActivity，没有发现该处主动清空任务栈的 flag；详情页应由 finish() 返回原搜索页。
- SourceSearchActivity 已实现 onSaveInstanceState/onRestoreSearchState 保存关键词、页码、选中书源、最多 60 条结果和失败信息；onDestroy 会取消搜索任务并关闭 worker。仅凭静态片段尚不能确定闪退根因，不能把 Bundle 恢复、任务栈或 WebView 生命周期猜测写成已证实原因。
- 下一步必须核对完整 Activity 生命周期、Manifest task/launchMode/noHistory 配置、SourceBookActivity 异步回调和崩溃栈；补充搜索→详情→系统返回/页面返回的回归测试。当前未修复、未运行验证、未提交 CI。

### 本轮 Legado 核心补齐启动基线

- 当前检查基线：main，commit `909080199ead01623114740439f8e20b7a3e6a03`。
- 必读清单、Legado 兼容矩阵和上游移植图已检查。
- 已确认当前 `SelectorLegadoRuleRuntime` 仍是 selector-only bounded adapter；`LegadoRuleRuntime` 接口只提供 stage/ruleJson/source/document 的窄入口，不能代表完整上游 AnalyzeRule。
- 已确认上游固定基线为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。上游完整链路横跨 BookSource/Book/BookChapter 与规则实体、AnalyzeRule/AnalyzeUrl、BookList/BookInfo/BookChapterList/BookContent、网络/Cookie/缓存/JS 宿主及初始化依赖；不能只加一个解析器或只接 Rhino JAR 就宣称完成。
- 本轮完成的工作：读取并核对项目清单、当前主线 SHA、兼容矩阵、移植图、SourceRuntime 接口、搜索详情跳转及搜索状态保存代码；建立本故障的准确描述和未证实边界。
- 本轮尚未完成代码修复或 Legado 功能实现；尚未运行测试/构建，也未手动触发 CI。
- 后续按移植图顺序推进：①完整上游模型/规则实体与序列化契约；②AnalyzeRule/解析模式和规则链；③AnalyzeUrl/请求选项与脚本绑定；④搜索/详情/目录/正文端到端纵向切片；⑤持久化、初始化及真实书源兼容性。每完成一个有代码和测试证据的子项，立即在本清单追加完成记录及验证范围；未验证项继续标为进行中。


### 2026-12-08 Legado 模型层首个代码增量

- 新增 `LegadoUpstreamModels.kt`：按固定上游 revision 的字段定义建立独立的 typed projection，覆盖 BookSource 元数据与 Explore/Search/BookInfo/TOC/Content/Review 六类规则对象；保留上游原字段命名和默认值。
- 解码器支持嵌套规则对象及旧格式 JSON 字符串规则对象，并校验书源身份字段。
- 新增 `LegadoUpstreamModelsTest.kt`，覆盖五类主要执行规则、Review 规则、上游默认值、旧格式嵌套 JSON 与缺失身份字段。
- 代码提交：`46ac1a37047473b8de4a7f469d9abfea78286817`（包含模型文件和测试文件）。
- **状态：代码与测试已写入仓库，尚未执行测试/编译；因此不标记为完成或兼容通过。** 下一步先验证模型契约测试，再将 typed projection 与现有 `LegadoBookSourceCodec` / `BookSource` 映射接通；随后继续补齐 Book、BookChapter 和完整规则实体。
- 本次没有手动触发 CI；任何自动触发的 Actions 结果必须按对应 commit 单独核实，不能套用旧提交的通过记录。


### 2026-12-09 新增故障：书籍目录加载失败

- [ ] **书籍目录加载失败**：用户新增反馈，搜索结果进入小说详情页后，书籍章节目录也无法加载。与「搜索详情返回闪退/错误回主页」并列登记，两个故障分别追踪，不混为同一根因。
- 当前 UI 路径：`SourceBookActivity.loadBook()` 并行请求书籍详情与 `engine.chaptersIncrementalWithFallback(sourceId, bookUrl, bookName)`；目录失败时 UI 会显示 `目录加载失败（错误码）：错误信息`。因此必须拿到该失败码和具体书源/规则/响应才能确认故障点。
- 当前目录实现为自建的受限 `SourceTocService/CssTocParser`，不是上游完整 `AnalyzeRule`。已有实现覆盖有限的 CSS/正则/JS 入口和分页处理，但仍存在上游规则操作、变量、formatJs、卷/VIP/付费字段及其他目录语义缺口；不能仅凭现有单测宣称兼容。
- 本轮已确认详情页会调用目录增量加载，且目录失败被单独展示；尚未获得用户端具体失败码/消息，也未完成端到端真实书源复现，根因未确认。
- 下一步检查 `BadcatReadingEngineFactory` 到 `SourceTocService` 的实际调用链、TOC 请求 URL/请求头/Cookie/重定向、规则 JSON 解码与字段映射、章节列表/章节名/章节 URL 提取，以及分页终止条件；补充与固定上游版本一致的契约测试。
- 状态：**已登记，待定位与修复**；本轮未修改目录运行时代码、未运行测试/构建、未触发 CI。


### 2026-12-09 搜索详情返回故障第二轮排查

- 用户再次明确预期路径：正常搜索书籍 → 点击搜索结果 → 查看小说简介/详情 → 返回必须回到原搜索结果页，而不是主页。
- 重新核对当前 main 的完整相关路径：`MainActivity.openSearch()` 启动 `SourceSearchActivity`；`SourceSearchActivity.createResultCard()` 以普通显式 Intent 启动 `SourceBookActivity`；详情页顶部返回按钮调用 `finish()`。
- 重新核对 Manifest：搜索页和详情页均未声明 `launchMode`、`noHistory`、自定义 `taskAffinity` 或 parent activity。
- 全仓搜索未发现 `finishAffinity()`、`finishAndRemoveTask()`、`FLAG_ACTIVITY_NEW_TASK`、`moveTaskToBack()`；搜索→详情路径也未设置 `CLEAR_TOP`。`CLEAR_TOP | SINGLE_TOP` 只出现在 `MainBottomNavigation` 从其他主页面切换回主页的导航分支；搜索结果页和详情页当前均未挂载该底部导航，因此这段代码不是本路径的直接触发点。
- 新发现的恢复薄弱点：搜索页的 `onSaveInstanceState()` 会保存搜索关键词和结果，但 `restoreSearchState()` 在 `saved_search_has_snapshot=false` 时直接返回；搜索尚未完整结束时，增量结果已经可点击，但快照标志仍可能为 false。若搜索页在详情页期间被系统销毁并重建，这种时序可能造成结果状态无法恢复。它能解释搜索结果丢失/恢复异常，不能单独解释 Activity 任务栈为何会直接回到主页，暂列待验证风险，不认定为根因。
- `SourceSearchActivity.onDestroy()` 会取消搜索任务、移除 Handler 回调并关闭 worker；正常压栈进入详情不会调用 `onDestroy()`，只有搜索页实际被销毁/重建时才需要进一步查明原因。
- 当前结论：源码中未找到应用主动清空搜索→详情任务栈的直接指令。剩余关键证据是运行时 Activity 生命周期和任务栈状态（搜索页 `onStop/onDestroy/onCreate/onSaveInstanceState`，详情页 `taskId/isTaskRoot`，返回时的目标 Activity）。必须通过诊断日志或复现设备记录确认搜索页是否被销毁、是否重建以及返回时任务栈是否仍保留搜索页。
- 本轮仅静态排查；未修改运行时代码，未运行测试/构建，未手动触发 CI。故障仍标记为未解决，不能声称已修复。


### 2026-12-09 搜索详情返回故障第三轮排查

- 再次从当前 main 检查 `SourceSearchActivity` 创建/恢复、结果卡片点击、详情页加载与销毁路径；确认搜索页没有实现 `onPause()`/`onStop()` 中主动 finish 或跳主页，也没有覆写返回键处理。
- 全仓引用检查：从 `MainActivity` 启动搜索页的入口存在；搜索结果点击启动详情页的入口存在；没有其他代码路径在搜索详情期间再次启动 `MainActivity`。`SourceSearchActivity` 不包含底部导航组件；因此底部导航中切回主页的 `CLEAR_TOP | SINGLE_TOP` 分支不在该页面的可见操作路径内。
- 详情页 `SourceBookActivity.loadBook()` 的详情/目录请求回调均通过 Handler 回到主线程，并在更新 UI 前检查 `isFinishing/isDestroyed`；`onDestroy()` 仅关闭工作线程池，没有调用 finish 父页面、启动主页或改变任务栈的操作。静态检查未发现其异步回调直接导致返回主页的代码。
- 最近 main 提交历史中，搜索详情故障登记之前的近期提交主要是诊断配置和 Legado 模型/docs 记录；最近两次提交仅修改项目清单，没有改动 Activity 运行时代码。因此当前故障不能归因于最近两次提交引入的导航变更。
- 再次确认状态恢复缺口：搜索进行中 `hasSearchSnapshot=false`，但增量结果卡片已经可点击；此时若 Activity/进程被销毁，Bundle 恢复会因该标志为 false 而跳过结果恢复。该缺陷可能导致重建后搜索列表丢失，但不能解释任务栈直接返回主页，也不能解释未提供堆栈的闪退。
- 本轮静态排除结果：没有找到应用显式清理搜索页任务栈、详情页主动跳主页、搜索页 onPause/onStop 主动结束、或近期导航代码变更的证据。剩余必须依赖运行时证据：复现时的崩溃堆栈、Activity 生命周期日志、taskId/isTaskRoot、进程是否被系统杀死。静态代码审查已不足以确认根因。
- 状态仍为未解决；本轮只更新清单，未改运行时代码，未运行测试/构建，未手动触发 CI。


### 2026-12-09 搜索详情返回故障第四轮排查

- 复核当前 main 的 `SourceSearchActivity`完整实现：`screenDestroyed` 仅在 `onDestroy()` 中置为 true；全文件检索没有其他写入点。`postToUi()` 会在页面销毁后丢弃回调，未发现它会启动主页或结束 Activity。
- 复核 `SourceBookActivity`：返回按钮仍只调用 `finish()`；该 Activity 的 `onDestroy()` 仅关闭详情与封面线程池，`onResume()` 仅应用主题，没有 `onPause()` 中结束页面、重建页面或跳转主页的实现。详情/目录加载回调有 `isFinishing/isDestroyed` 检查。
- 复核 Manifest：应用未声明自定义 `Application` 类、独立 `android:process`、`launchMode`、`noHistory`、`taskAffinity` 或 `configChanges`；全仓检索未发现 `ActivityLifecycleCallbacks`、`onTaskRemoved`、`onConfigurationChanged`、`onLowMemory` 等全局生命周期接管逻辑。
- 复核主题重建路径：搜索页 `onResume()` 在外观设置发生变化时调用 `recreate()`。`BadcatTheme.isDark()` 与页面 `darkMode` 属性读取同一 SharedPreferences 键 `badcat_appearance/appearance_mode`，正常情况下二者值一致；目前没有证据表明它会在打开详情后无故触发重建。
- 新的静态排查仍未找到能解释“返回主页”或“闪退”的确定根因。Manifest/应用级生命周期钩子/详情页生命周期已基本排除；搜索快照恢复缺口仍只解释潜在结果丢失，不解释任务栈跳转。
- 下一步不再重复无证据的静态导航猜测，转向可观测性：为搜索页与详情页加入最小生命周期/任务栈诊断（`taskId`、`isTaskRoot`、`isFinishing`、`isChangingConfigurations`、Intent flags、保存/恢复状态及返回路径），并修复搜索进行中可点击结果却未保存快照的状态恢复缺口；同时设计 phone-only 可导出的诊断记录。该步骤尚未实施。
- 本轮只做静态源码检查与清单记录；未修改运行时代码，未运行测试/构建，未手动触发 CI。故障仍未解决。


### 2026-12-09 搜索详情返回故障第五轮核查

- 本轮先重新读取 main 必读清单，再检查导航相关调用的全仓索引：没有 `FLAG_ACTIVITY_CLEAR_TASK`；`FLAG_ACTIVITY_CLEAR_TOP | SINGLE_TOP` 仍只命中 `MainBottomNavigation` 的主页面切换逻辑；没有 `onBackPressed` / `OnBackPressedDispatcher` 覆写或分发器接管。
- 搜索页和详情页的可见返回控件均只调用各自 Activity 的 `finish()`；搜索结果卡片只启动 `SourceBookActivity`，未附加任务栈 flags。再次未发现应用代码主动清空任务栈的证据。
- 搜索快照代码没有独立的状态模型/单元测试；当前 `hasSearchSnapshot` 只在搜索完整结束时设为 true，而增量结果可能早已展示并可点击。`onSaveInstanceState()` 虽会写入当前列表，但恢复函数先检查该标志，故在搜索尚未完成时保存的结果状态会被整体忽略。这是源码可直接确认的恢复缺陷。
- 该缺陷不等于已找到返回主页或闪退根因。当前静态审查已经覆盖 Activity 生命周期、Manifest、应用级生命周期钩子、任务栈 flags、返回键分发和详情页异步回调；没有新证据支持继续猜测导航根因。
- 下一步必须进入运行时诊断实施：为 `SourceSearchActivity` / `SourceBookActivity` 记录生命周期与 task 状态，并提供不含搜索关键词原文的手机端诊断导出；同时把搜索状态保存标志改为表达“当前有可恢复状态”，而不是“搜索已完整结束”，并补充状态恢复测试。实施前需确认诊断数据大小/隐私边界和测试可行性；不能只改 flag 而不验证恢复流程。
- 本轮仅静态核查并更新清单；没有修改运行时代码，没有运行测试/构建，没有手动触发 CI。故障仍未解决。


### 2026-12-09 搜索详情返回故障：运行时诊断与状态恢复改动

- 按清单要求重新核对故障范围后，开始从静态猜测转向可收集的运行时证据。
- `SourceSearchActivity` 已增加 onCreate/onStart/onResume/onPause/onStop/onDestroy、onSaveInstanceState、restore、点击搜索结果进入详情等事件记录；每条记录包含时间、taskId、isTaskRoot、isFinishing、isDestroyed、isChangingConfigurations、Intent flags，以及必要的结果数量/状态标志。
- `SourceBookActivity` 已增加 onCreate/onStart/onResume/onPause/onStop/onDestroy、系统返回和详情页返回按钮事件记录。
- 新增 `ActivityDiagnosticLog`（暂放在 `SourceBookActivity.kt` 文件末尾）：使用应用私有 SharedPreferences 保存最近 120 条事件，并同步写入 Logcat；搜索页返回按钮长按可通过 Android 分享面板导出记录。日志不记录搜索关键词、书名、书源 ID、书籍 URL 或正文。
- 搜索状态恢复改动：搜索开始时即标记存在可恢复状态；保存时额外记录是否仍在搜索；若保存时搜索尚未完成，恢复后先显示已保存的结果，再在书源加载后重新执行该次搜索，避免因旧 `hasSearchSnapshot` 仅在完整结束时置 true 而跳过结果恢复。
- 代码提交：`7cd087d4bc47815a2688b92ccd764e65af110d23`、`a73df0c08dcdbc4a81332de11b2e9111c6fd2be7`、`4d5060fe3eb8a0dcff428fa9f7d91ed8df663e49`。第三个提交修正了详情生命周期记录的作用域，确保详情 onPause 记录位于 `SourceBookActivity` 而非阅读页。
- **验证状态：尚未有 CI 通过结论；未安装真机验证；故障根因尚未确认。** 等待 run #5343 对当前代码编译/测试；通过后再用手机复现一次并长按搜索页返回按钮导出诊断记录。


### 2026-12-09 书籍目录加载故障：首轮代码修复

- 故障与搜索详情返回闪退继续分开追踪。
- 查实详情页原先并行发起详情请求与目录请求，而目录接口内部又会重新请求同一详情页，造成同一详情 URL 被重复并行请求。详情页现改为先请求一次详情，再通过新增的 chaptersIncrementalFromDetail() 复用已取得的 tocUrl 和书名，不再重复抓取详情页。
- 当详情请求失败时，详情页仍会尝试从原始 bookUrl 加载目录，避免详情字段解析/请求失败直接阻断可能独立可用的目录规则。
- 对照固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a 的 BookChapterList.analyzeChapterList()：上游在章节标题有效但 chapterUrl 为空时会使用目录请求页 URL 作为回退；本项目旧解析器则跳过该章节或报错。现在脚本与非脚本目录解析都保留该章节，并用当前目录请求 URL 作为回退地址。
- 新增契约测试：详情只请求一次并复用 TOC URL；详情请求失败后仍尝试原书籍 URL；缺少 chapterUrl 规则及提取为空时均按上游回退行为保留章节。
- **验证状态：测试已添加但尚未执行；未运行构建、未安装真机验证。按用户既有要求，本次提交标记 [skip ci]，不触发 GitHub Actions；不能据此宣称目录故障已完全修复。** 仍需用实际失败书源/错误码与真机流程验证剩余规则兼容缺口。


### 2026-12-09 书籍目录加载故障：第二轮上游语义补齐（代码待验证）

- 已重新读取本清单；本轮开始时 main 基线为 `e5d8f56f47ad5ac87654375343c36d633e1f31f7`。
- 对照固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a` 的 `BookChapterList.kt`，补充章节模型字段：卷目录、VIP、付费、目录附加信息（tag）及可选字数字段。
- CSS/脚本目录解析两条路径均开始提取 `isVolume/isVip/isPay/updateTime`；卷目录缺少 URL 时按上游方式用“标题 + 当前列表位置”生成内部标识，普通章节继续使用目录请求 URL 回退。
- 目录规则 `chapterList` 的前缀处理增加：`-` 标记反转来源章节顺序，`+` 作为显式正序标记；分页服务在合并后统一处理反转，避免逐页反转造成页间顺序错乱。
- 修正两个与首轮 URL 回退逻辑相冲突的旧测试，并新增元数据、卷目录回退和 `-` 前缀契约测试。
- 尚未完成：`formatJs` 仍需受限 Rhino 对象绑定设计；字数提取配置、章节对象脚本上下文、目录分页多链接并发语义及与书籍 `reverseToc` 状态的完整交互仍需继续对照上游。
- **验证状态：本轮改动尚未运行测试或编译，未进行真机验证；没有手动触发 CI。** 不得据此标记目录兼容完成。


### 2026-12-09 书籍目录加载故障：第三轮固定上游逐项核对

- 重新读取本清单后，确认当前 main 基线为 `e5d8f56f47ad5ac87654375343c36d633e1f31f7`；本轮没有触发 CI。
- 直接读取固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a` 的 `BookChapterList.kt`、`BookChapter.kt`、`TocRule.kt`，核对到的上游目录语义：
  - `chapterList` 前缀 `-` 表示跳过第一阶段反转；`+` 表示移除显式正序前缀。之后还会根据书籍级 `reverseToc` 再决定是否反转。因此仅实现源规则前缀但没有书籍级 `reverseToc` 状态，尚不等于完整顺序兼容。
  - 目录项按上游 `AnalyzeRule` 逐项执行 `chapterName/chapterUrl/isVolume/isVip/isPay/updateTime`；卷目录与普通章节的 URL 回退不同：卷目录用“标题 + 列表位置”作为内部 URL，普通章节用该页 `baseUrl`。卷目录的绝对 URL 还应回退到该目录页。
  - `updateTime` 不只是 `tag`：当全局 `tocCountWords` 打开时，上游会从文本识别字数，并把剩余信息保存在 `tag`。当前项目还没有这项设置/提取行为。
  - 上游在目录全部合并、反转、去重、重编号后执行 `formatJs`；每章绑定 `gInt/index/chapter/title`，并允许脚本格式化标题。当前项目尚未执行 `preUpdateJs` 或 `formatJs`，且脚本运行时接口目前只支持字符串绑定，未提供可变章节对象绑定。
  - 上游对单个 nextTocUrl 和多个 nextTocUrl 分别采用顺序跟进与并发获取；当前项目队列统一顺序请求多个下一页 URL，尚未对齐多链接并发语义。
- 已确认生产工厂 `BadcatReadingEngineFactory` 默认注入固定 Rhino `RhinoSourceScriptRuntime`，因此生产目录调用会走 `parseWithScripts()`；但当前脚本宿主仍将 `chapter` 等绑定限制为字符串，不能直接等价于上游的 `BookChapter` 对象。
- 当前已提交的卷目录元数据、VIP/付费和 tag 提取只是部分字段投影；此前新增的 `wordCount` 字段尚未由解析器填充，也没有上游 `tocCountWords` 设置映射。不得把这部分描述成完整字段兼容。
- 下一轮实施顺序：先扩展安全 Rhino 宿主，增加最小可变章节对象桥接和逐章 `formatJs` 契约测试；再实现 `preUpdateJs` 执行时机；然后补充 `tocCountWords` 与字数正则语义；最后把书籍级 `reverseToc` 纳入目录排序，并增加多 nextTocUrl 顺序/并发契约测试。每项先写测试与契约，再接入实现。
- 本轮仅做固定上游源码对照与当前调用链静态核对；未修改目录运行时代码，未运行测试/构建，未进行真机验证，未手动触发 CI。目录故障仍未解决。


### 2026-12-09 书籍目录兼容：formatJs 章节对象桥接首个实现批次（待验证）

- 本批次开始前已重新读取本清单；实现目标限定为固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a 的 TOC formatJs 行为，不扩展到八大类完整验收。
- 新增 SourceScriptRuntime.formatTocChapter(...) 契约：将 BookChapter 序列化为 JSON，在 Rhino 中构造普通可变 JavaScript 对象；不向脚本暴露真实 JVM/Android BookChapter 实例、反射或方法。绑定 chapter、title、一基 index 和上游固定 gInt=0。
- 桥接按上游规则处理脚本返回值：脚本返回非 null/undefined 时用返回值更新标题；脚本只修改 chapter.title 时保留对象修改。脚本执行失败按上游逐章容错原则保留原章节标题，不中断整份目录。
- SourceTocService 在目录页合并、排序、去重、重编号之后读取 formatJs 并逐章执行；格式化完成后发布最终目录快照，避免 UI 只收到格式化前的增量目录。
- 新增契约测试，覆盖最终排序后逐章调用、一基 index、章节对象字段传递和标题格式化；新增 Rhino 宿主测试，覆盖可变 chapter 投影、gInt=0、返回值更新标题以及章节其他字段保持不变。
- 代码提交（均标记 [skip ci]）：3f8f8a6（TOC 格式契约测试）、bb7a71c（SourceScriptRuntime 安全对象桥接）、69e741b / f31d924（目录格式化时机与最终快照）、a943ba1 / 5bd1085（Rhino 宿主测试及断言修正）。
- **验证状态：测试源码已添加，但尚未执行 Gradle 测试或编译；没有手动触发 GitHub Actions；没有真机验证。** 不能标记为 formatJs 已验证通过或目录故障已解决。
- 兼容边界：当前提供的是 BookChapter JSON 字段投影，不是上游真实 Room 实体/RuleDataInterface/Java 方法对象；依赖章节字段以外的 formatJs 脚本仍需继续核对。目录服务的书籍级 reverseToc、preUpdateJs、tocCountWords 字数识别和多 nextTocUrl 并发语义仍未实现。
- 下一步：先在用户允许的验证时机执行契约测试与固定 Rhino 宿主测试；确认后再继续 preUpdateJs 执行时机和字数识别。未获明确授权前不手动触发 CI。


### 2026-12-09 书籍目录兼容：formatJs 静态复核与 preUpdateJs 接入边界

- 本轮先重新读取 main 的本清单，再对照固定上游 BookChapterList.kt 与 WebBook.kt，复核上一批 formatJs 桥接。
- 上游确认：`formatJs` 在最终目录顺序确定、去重和 index 赋值后逐章运行；每次绑定 `gInt=0`、一基 `index`、真实 `chapter` 与 `title`；脚本返回非空值时覆盖标题，执行异常仅记录并继续处理其他章节。当前实现对应其中的字段投影与标题更新，但不是上游真实 BookChapter 实体，不应声称完全对象兼容。
- 复核新加的目录契约测试时发现 HTML fixture 顺序与断言不一致（原 fixture 是 second/first，断言却按 first/second）；已修正 fixture 为 first/second，提交 `b1d5e85`。这是静态发现并修正的测试数据问题，不代表测试已执行或通过。
- `preUpdateJs` 上游执行点已确认：`WebBook.getChapterListAwait()` 仅在 `runPerJs=true` 时先调用 `runPreUpdateJs()`；脚本以完整 `Book`、`BookSource` 和 AnalyzeRule 上下文执行，允许脚本影响后续目录获取所使用的书籍状态（例如 TOC URL/书籍字段）。当前 `SourceTocService.load()` 只有 source、bookUrl、tocUrl、key，没有上游 Book 状态模型或 `runPerJs` 开关；直接在这里执行脚本并构造临时对象会改变上游语义，故本轮不做猜测式接入。
- 下一步应先对照上游 `Book` 实体与本项目 `BookDetail`/目录调用链，定义最小但有明确字段契约的 TOC 更新上下文，并把 `runPerJs` 执行开关从引擎入口传递至目录服务；契约测试需验证脚本在 TOC 请求前执行、失败容错与状态变更确实影响请求 URL。随后才实现 `preUpdateJs`。
- 验证状态：没有运行 Gradle 测试/编译、没有真机验证、没有手动触发 CI。formatJs 与测试修正仍为待验证状态；目录故障未解决。未完成事项仍包括 `preUpdateJs`、`tocCountWords`、书籍级 `reverseToc`、多 `nextTocUrl` 并发和真实书源端到端验证。

### 2026-12-09 书籍目录兼容：preUpdateJs 上下文模型核对（设计阶段）

- 本轮先重新读取 main 必读清单，再读取固定上游 `Book.kt`、`WebBook.kt`，以及本项目 `ReadingEngine.kt`、`SourceReadingEngine.kt`、`SourceTocService.kt`、`SourceBookDetailService.kt`、`SourceBookActivity.kt`。
- 上游 `Book` 的 TOC 相关状态已核实：`bookUrl`、`tocUrl`、`origin`、`originName`、`name`、`author`、`kind`、`coverUrl`、`intro`、`latestChapterTitle`、`wordCount`、`variable`，以及 `ReadConfig.reverseToc`。Book 还含有大量阅读进度/偏好字段，但不应全部暴露给当前目录脚本宿主。
- 上游执行契约已从固定 revision 的 `WebBook.kt` 直接确认：`getChapterListAwait(bookSource, book, runPerJs=false, isFromBookInfo=false)` 先设置书籍类型；只有 `runPerJs=true` 才调用 `runPreUpdateJs(bookSource, book, isFromBookInfo)`；该脚本通过 `AnalyzeRule(book, bookSource, true, isFromBookInfo)` 运行，随后才读取 `book.tocUrl` 并构造 `AnalyzeUrl` 发起目录请求。脚本失败通过上游 Result/日志处理，取消状态仍会传播。
- 本项目当前调用链已确认：`SourceBookActivity.loadBook()` 先请求 `BookDetail`，随后调用 `ReadingEngine.chaptersIncrementalFromDetail(sourceId, bookUrl, tocUrl, bookName)`；`SourceReadingEngine` 仅将这些值传给 `SourceTocService.load(source, bookUrl, tocUrl, key)`。当前 `BookDetail` 没有 author/kind/cover/intro/latestChapter/wordCount/variable 的完整 TOC 脚本状态承载，也没有 `runPerJs` 或 `isFromBookInfo` 参数。
- 因此已排除“在 SourceTocService 临时 new 一个只有 bookUrl/tocUrl 的 Book 形状对象并执行脚本”的做法：这会丢失上游脚本可读写状态，也无法正确处理脚本修改后的 tocUrl。
- 下一步实现边界：新增平台无关、字段白名单明确的 `TocUpdateContext`（至少包含上游上述书籍规则字段、书源身份/规则字段、`reverseToc` 配置及 `runPerJs/isFromBookInfo` 控制）；详情解析结果需能填充该上下文；`ReadingEngine` 的 TOC 入口显式传递上下文与开关；`preUpdateJs` 在首次 TOC 请求前执行，并将脚本修改后的 `tocUrl` 作为实际请求地址。不得把 Room/Parcelable/Android Book 实体直接暴露给 Rhino。
- 必须先添加契约测试覆盖：默认 `runPerJs=false` 不执行脚本；开启时脚本在 TOC 网络请求前执行；脚本修改 `tocUrl` 后请求新 URL；脚本异常按上游容错策略记录/处理且不吞取消；`isFromBookInfo` 正确传入；书籍字段修改不会丢失。随后再接入 Rhino 实现。
- 本轮为上游/本项目调用链静态核对和设计边界确认；没有修改运行时代码，没有运行 Gradle 测试/编译，没有真机验证，也没有手动触发 CI。preUpdateJs 仍未实现，formatJs 仍待验证；目录故障仍未解决。

### 2026-12-09 大量书源后的搜索加载缓慢：首轮性能修复（待验证）

- 用户反馈：导入大量书源后，搜索小说等待加载太慢。本轮先重新读取 main 必读清单，再核对 `SourceSearchActivity`、`SourceReadingEngine`、`FileBookSourceCatalog`、`LegadoBookSourceCodec` 和搜索计划器。
- 已查实的主要重复开销：`SourceSearchActivity` 启动每个搜索入口后，`SourceReadingEngine.searchPage()/explore()` 都会调用 `findSource()`；旧实现每次 `findSource()` 都执行 `catalog.all()`。Android 目录实现会重新读取并解码整份本地书源 JSON，而且多个并发搜索会在同一文件 Mutex 上排队。这使 N 个搜索入口重复读取/解析 N 次全量目录，是大量书源搜索变慢的确定代码路径。
- 修复：`SourceReadingEngine.sources()` 作为显式刷新边界，成功时更新不可变内存快照；`findSource()` 复用该快照，首次并发查找通过 Mutex 只加载一次；目录加载失败仍保留原始 EngineResult 错误，不改写为虚假的“未找到”。搜索页从书源管理返回时会调用 `loadSources()` / `engine.sources()`，因此导入或启停后的快照会刷新。
- 新增回归测试：构造 120 个书源，先加载一次目录，再逐个执行 120 次搜索查找，断言底层 catalog 只读取一次。测试源码已提交，尚未执行。
- 搜索 UI 优化：原先每个启用书源都会立即创建一个横向筛选 TextView；现改为常驻显示“全部”、前 24 个书源和“更多书源”选择入口，选中 24 名以外书源时仍保留其选中状态。避免导入上千书源时在搜索页一次性创建上千个视图。
- 首屏结果优化：原先仅每完成 3 个入口才发布结果快照；现增加“第一个非空成功结果立即发布”条件，其后仍按每 3 个入口/全部完成批量刷新，降低首个结果被其他慢书源拖延显示的概率。
- 代码提交：`06d7e0450f28d5c7ae5fc341bf1f2a00287b89de`（目录快照缓存）、`5b89acb0d64d369159fcef6f92694f3eda0245f1`（120 书源缓存回归测试）、`51ec12feb979b646b82e42d5255cb41bc797d37a`（筛选视图与首个结果发布优化）、`cd769b36f78002037572ee21ddb0ee0f595d9cd4`（保留目录加载错误语义）。
- 尚未处理：书源管理页导入后仍会为所有书源创建管理条目；网络搜索并发上限仍为 6，单个入口超时为 15 秒，搜索全部数百/上千个书源时总耗时仍受慢源数量影响。需结合设备实测决定是否增加管理页分页/懒加载及按书源并发配置调度，不能盲目提高并发以免压垮手机或触发站点限流。
- **验证状态：本轮只做代码和调用链修改；未运行 Gradle 测试/编译、未打包 APK、未真机计时、未手动触发 CI。** 不能宣称性能问题已完全解决。所有本轮代码提交标记 `[skip ci]`，Actions 未作为验证手段。
- 下一步：在用户允许的验证窗口，对 120 源缓存测试、现有契约测试、固定 Rhino 宿主测试和 Android Debug 构建做一次完整验证；随后用同一份大规模书源集合记录导入耗时、首次搜索首条结果时间和全部完成时间，比较修复前后。


### 2026-12-09 固定书源验证数据集入库

- 用户已将大规模书源 JSON 提交到 main，提交说明为“书源验证”，提交 SHA：`dab11a64e53349a7a770690812be961543e2e3d9`。
- 仓库文件路径：`legado-book-sources (1).json`（当前位于仓库根目录；不是此前建议的 `test-data/book-sources/` 路径）。
- 已从 GitHub 读回该文件并核对原始字节：6,920,402 bytes；SHA-256：`ccd8ab5a045a25e96ee2bcd1714be4031bac02ac8709a124544695df965c772c`，与用户上传文件的 SHA-256 一致，确认仓库版本是原样文件。
- 原始上传文件此前已解析确认顶层为 JSON 数组、共 1,572 个书源对象；本次通过哈希一致性确认 GitHub 文件内容与该已解析文件完全一致。
- 使用规则：今后每次书源验证均以此文件为固定基准输入；不得在验证过程中改写、删减或覆盖原始文件。需要派生/过滤测试集时另存新文件并记录来源，不改变此基准。
- 本次只确认数据集已入库并记录清单；未运行书源验证、未手动触发 CI。


### 2026-12-09 大量书源搜索性能：第二轮瓶颈定位（待实施）

- 本轮先读取当前 main 必读清单，并确认用户提交说明为“书源验证”的固定数据集已在仓库根目录 `legado-book-sources (1).json`；共 1,572 个源，原始文件 SHA-256 已核对一致。后续书源验证必须继续使用该只读基准，不得改写/删减。
- 复核当前 `SourceSearchActivity`：`MAX_PARALLEL_SEARCHES=6`、单入口 `SOURCE_SEARCH_TIMEOUT_MS=15_000`；搜索会对计划中的每个入口创建一个 `async(Dispatchers.IO)`，再用 Semaphore 限制最多 6 个同时执行，最后 `awaitAll()` 等待全部入口完成。
- 1,572 个入口在最坏情况下若全部达到 15 秒超时，按 6 路并发估算尾部完成时间约为 1,572 / 6 × 15 秒 = 3,930 秒（约 65.5 分钟）。这是极端上界估算，不是实测耗时；首条非空结果已有立即发布逻辑，因此该上界主要影响“全部搜索完成”，不等于首条结果也要等待 65 分钟。
- 已有首条非空结果立即发布、每 3 个入口批量刷新、最多 60 条结果显示、24 个常驻书源筛选标签，以及 `SourceReadingEngine` 的内存目录快照缓存，应保留，避免重复退化。
- 新定位的实现缺口：一次性为所有入口创建协程会形成大规模待调度任务；当前固定 6 路并发对大量慢源的尾部等待较长；搜索完成状态仍需等待所有入口，因此用户感知的“搜索结束”会很慢。不能通过只搜索前 N 个源或直接丢弃慢源来伪造加速。
- 下一步实施方向：将“每个入口一个协程 + Semaphore”改为固定数量的 worker 拉取任务（有界调度，避免一次创建上千协程）；在不漏掉任何启用书源的前提下，评估设备安全的并发度与连接/读取超时分层；保留首条结果即时展示和取消语义；避免每个入口完成都全量重绘结果列表。并补充 1,572 源规模的调度单测，断言入口全部执行且最大并发不超过配置值。
- 书源管理页当前 `refreshCatalog()` 仍对全部源逐个创建复杂管理卡片；这属于管理页卡顿的独立优化项，不应与搜索请求调度混为一谈。
- 本轮仅完成源码复核和瓶颈定位，未修改运行时代码、未运行测试/构建、未真机计时、未触发 CI。上述 65.5 分钟为理论最坏上界估算，不能作为实测结论；搜索性能问题仍未解决。


### 2026-12-09 大量书源搜索性能：固定 worker 调度首批实现（待验证）

- 本轮开始前重新读取 main 必读清单；固定书源验证基准仍为仓库根目录 `legado-book-sources (1).json`（1,572 个源、原始 SHA-256 已核对），本轮未改动该文件。
- 修改 `SourceSearchActivity`：将“对每个 operation 创建 async，再由 Semaphore 限流”改为固定 worker 数量（`minOf(MAX_PARALLEL_SEARCHES, operations.size)`），worker 通过原子索引逐个领取 operation。任务计划中的每个搜索/发现入口仍会被消费一次；最大并发仍保持原配置 6，没有跳过书源，也没有擅自提高网络并发。
- 保留单入口 15 秒超时、首个非空结果立即发布、每 3 个入口批量刷新、结果去重、失败汇总和 generation 检查。该改动主要消除上千个协程同时创建/排队的调度开销，不会改变慢源网络响应时间，因此不能据此声称 65.5 分钟理论尾部上界已消除。
- 运行时代码提交：`acd13e941c6faf3774bee121a5cf1869e8a2f67e`（标记 `[skip ci]`）。
- **验证状态：** 尚未运行 Gradle 编译/测试，未进行 1,572 源规模调度测试、未构建 APK、未真机计时；没有手动触发 CI。该实现尚待验证。
- 下一步：补充平台无关的有界 worker 调度契约测试，覆盖 1,572 个 operation 全部执行一次、最大并发不超过 worker 数、失败不阻断其他 worker、取消能停止领取新任务；再核对 Android 端网络连接/读取超时是否能安全分层配置。只有有测试证据后才评估是否调整并发值。


### 2026-12-09 大量书源搜索性能：有界任务队列与调度契约测试（待验证）

- 重新读取 main 必读清单并复核 SourceSearchActivity；确认固定 worker 循环已存在，但实现内仍直接使用局部 AtomicInteger，且保留了不再需要的 Semaphore imports。
- 新增平台无关 BoundedOperationQueue：只负责线程安全地分配每个 operation 的唯一索引，不创建协程或线程；Android 搜索页继续由固定数量的 coroutine worker 消费队列，并在领取任务前检查协程取消状态。
- 新增 1,572 项调度契约测试：全部索引恰好领取一次、并发 worker 上限、单项异常隔离、取消后停止继续领取、空队列边界。
- SourceSearchActivity 改为使用该队列，清理 Semaphore/withPermit imports；网络并发仍为 6，单入口超时仍为 15 秒，未缩减搜索计划，保留首条结果即时发布与批量 UI 刷新。
- 本批次不修改固定书源文件 legado-book-sources (1).json。
- 验证状态：仅提交代码与测试；未运行 Gradle 测试/编译，未构建 APK、未真机计时，未手动触发 CI。测试结果仍未知。
- 下一步：在获准的验证窗口执行 :integration-contract:test、受限 Rhino 测试与 Android Debug 构建；之后继续检查连接/读取超时的实际配置和书源管理页的独立卡顿。

### 2026-12-09 大量书源搜索：HTTP 超时与 Rhino 同步桥接二次排查（待修复）

- 本轮先重新读取 main 必读清单，再复核 OkHttpSourceRequestClient、SourceHttpRequest、SourceRequestFactory、BadcatReadingEngineFactory 与 SourceSearchActivity.search()。
- HTTP transport 默认值已确认：连接 20 秒、读取 45 秒、写入 30 秒、完整 call 60 秒；若 SourceHttpRequest.timeoutMillis 有值，则该值同时覆盖 connect/read/write/call。现有 transport 测试只验证 client timeout 配置，没有真实慢连接/慢响应/取消场景。
- Android 工厂的 Rhino 同步宿主回调存在关键限制：sourceGet、sourceHttpRequest、sourceAjax 均通过 runBlocking(Dispatchers.IO) { durableRequestClient.execute(request) } 把挂起 HTTP 调用变成同步 JS host 调用。外层 SourceSearchActivity 的 withTimeout(15_000) 只能取消外层 coroutine，不能可靠中断正在执行的同步 Rhino 调用及其独立 runBlocking；因此“每个入口 15 秒”不是严格的端到端上限。
- 已确认重试会放大阻塞时间：sourceGet 为 GET 至少设置 1 次重试；sourceHttpRequest 的 GET/HEAD 至少 1 次重试；sourceAjax 可把 timeout 提到最多 30 秒、retryCount 最多 3。每次重试会重新执行完整 HTTP call，因此实际同步阻塞可能超过搜索页标注的 15 秒；多次 JS HTTP 调用还会串行累加。
- 这解释了为何仅把协程调度改为固定 worker，仍不能保证慢书源迅速释放 worker；当前不能简单缩短全局 OkHttp 默认值或直接禁用 Legado 重试，否则可能破坏合法书源兼容。
- 下一步应先为 Rhino 同步 HTTP bridge 设计可取消的等待机制：同步 JS 调用等待独立 HTTP job 时，必须在外层取消/超时/线程中断时取消对应 OkHttp Call，并确保重试与多个 ajax 请求共享可追踪的预算；补充测试覆盖外层超时能实际取消底层 call、重试不突破预算、正常重定向/响应仍遵守 Legado per-request timeout。完成前不应宣称 15 秒入口超时有效。
- 本轮只做静态源码调用链核对并记录发现；没有修改运行时代码，没有运行 Gradle 测试/构建，没有真机计时，也没有手动触发 CI。搜索性能问题仍未解决。

### 2026-12-09 大量书源搜索：取消链路进一步核对（修正上一条表述，待实施）

- 重新读取 main 必读清单后，继续核对 SourceRequestClient/SourceHttpRequest、OkHttpSourceRequestClient.awaitResponse、SourceLoginSessionRequestClient、RhinoSourceScriptRuntime、BadcatReadingEngineFactory 与 BadcatSourceHttpGatewayFactory。
- 重要修正：底层 OkHttp transport 并非完全不可取消。awaitResponse 使用 suspendCancellableCoroutine，并在 continuation 取消时调用 okhttp3.Call.cancel()；OkHttp call 本身具备协程取消钩子。此前“外层取消不能可靠中断底层 OkHttp”的表述过于绝对，应精确限定在同步 Rhino bridge 的调用边界。
- 真正断开的链路是 Rhino 的同步 Java 扩展回调：sourceGet/sourceHttpRequest/sourceAjax 是同步函数类型，内部用 runBlocking(Dispatchers.IO) 等待 suspend SourceRequestClient.execute()。搜索层的 withTimeout 位于 SourceSearchActivity 的另一个 coroutine 作用域，不能自动向这个独立 runBlocking 作用域传播取消；因此入口超时后，Rhino 同步调用可能仍继续占用线程并持有 HTTP 请求。
- 用户主动取消/重新搜索走 activeSearch.cancel(true)，其 Java Future 中断与 runBlocking 的线程中断行为需要专门测试，不能等同于协程 withTimeout 已能取消 Rhino 内部网络请求。
- `BadcatSourceHttpGatewayFactory` 还有一条独立 sourceAjax -> runBlocking(client.execute(request)) 路径；不仅要修复 `BadcatReadingEngineFactory` 中的三种回调，也要覆盖此工厂，避免只修一半。
- 推荐实施边界：建立显式、可追踪的同步桥接请求作用域/句柄，在每次 Rhino 规则执行期间登记当前底层 OkHttp Call 或 request job；外层搜索 operation 超时、取消或 Future 中断时，向该作用域发出取消并等待请求终止。若采用线程中断传播，必须验证 runBlocking 在 Android/协程版本下的行为；若采用 request scope/token，则需保证并发 source operation 的 token 隔离，不能误取消同一书源的其他请求。
- 需要新增测试：transport coroutine cancel -> Call.cancel；Rhino 同步回调在 operation timeout 时确实停止底层 call；Future interrupt 主动取消能停止请求；sourceGet/sourceHttpRequest/sourceAjax 与 BadcatSourceHttpGatewayFactory 两条路径都覆盖；重试 delay/下一次 attempt 遵守取消；并发同源不同 operation 不互相取消。保留每请求 Legado timeout、重定向、Cookie、重试策略，不通过全局缩短 timeout 或禁用重试来规避问题。
- 本轮仅做源码调用链核对并修正前一条清单中的绝对化描述；没有修改运行时代码，没有运行测试/构建、没有真机计时，也没有手动触发 CI。搜索性能问题仍未解决。

 
### 2026-12-09 大量书源搜索：Rhino 同步 HTTP 取消桥接实现（待验证）

- 在 Rhino 每次 `evaluate()` 的本地脚本超时作用域内建立独立 `RhinoSyncHttpBridge`。桥接使用该次规则执行 timeout Job 创建子 SupervisorJob；sourceAjax/sourceGet/sourceHttpRequest 的 suspend HTTP 操作由子任务执行，Rhino 同步 host 方法等待对应 Deferred。
- 外层搜索 operation 超时或取消会取消本次规则执行 Job，进而取消该桥接下所有正在进行的 HTTP 子任务；本地 Rhino 脚本 timeout 也会取消桥接子任务。OkHttp `suspendCancellableCoroutine` 的取消钩子会调用对应 `Call.cancel()`。每次 evaluate 独立桥接，不按 sourceId 全局取消，避免同一书源不同任务互相干扰。
- 桥接关闭时释放其 CoroutineScope 引用并取消子 Job，避免持久 Rhino source scope 中的 java 扩展对象长期保留已结束的搜索协程上下文。用户主动中断同步 host 线程时，桥接取消对应 Deferred、恢复线程中断标志并抛出 CancellationException；脚本的 `java.ajaxAll` 对并行请求异常进行解包，使取消异常不被 ExecutionException 包装成普通解析失败。
- 将 Rhino HTTP 回调改为 suspend 函数，由桥接统一转换为同步 Java 扩展调用；`BadcatReadingEngineFactory` 与 `BadcatSourceHttpGatewayFactory` 不再各自创建独立 `runBlocking`，两条生产路径统一受当前规则执行 Job 管理。
- 将 Rhino 自身脚本时间限制改用 `withTimeoutOrNull` 区分本地脚本超时与父任务取消：仅本地脚本执行超时映射为 `RULE_TIMEOUT`；父搜索取消继续向上抛出，不再被错误吞成普通规则失败。
- 新增桥接单测：父 Job 取消后同步 host 等待解除且挂起请求 finally 执行；线程中断会取消请求并恢复中断标志。新增 gateway 级测试：搜索外层 timeout 会取消 `java.ajax` 中的挂起 SourceRequestClient。
- 保留请求本身 timeoutMillis、重定向、Cookie、重试策略与 OkHttp transport 实现；没有通过缩短全局超时或禁用重试来规避问题。搜索页 15 秒是 operation 预算；一个规则内的多个 HTTP 子请求共同受该 operation Job 的剩余时间约束。
- **验证状态：** 仅完成源码改动与测试源码添加；尚未运行 Gradle 测试/编译、未运行 CI、未构建 APK、未真机计时。不能标记为已验证修复。固定书源基准文件 `legado-book-sources (1).json` 未改动。


### 2026-12-09 大量书源搜索：HTTP 响应体阶段取消覆盖补齐（待验证）

- 继续审查上一批 Rhino 取消桥接后，发现 OkHttp transport 之前在收到响应头时就恢复 suspend continuation，随后才在协程线程同步读取响应体。取消处理器虽然能取消“等待响应头”的 Call，但不能可靠覆盖 continuation 已恢复后的阻塞式响应体读取阶段。
- 调整 `OkHttpSourceRequestClient.awaitResponse`：将完整响应体读取和解析移动到 OkHttp `onResponse` 回调中，只有响应体读取完成后才恢复 continuation。这样外层 coroutine 在慢响应体读取期间取消时，`invokeOnCancellation { call.cancel() }` 仍处于有效挂起阶段，可以关闭当前 Call/响应流。
- 新增本地 ServerSocket 慢响应体回归测试：服务端先返回响应头和少量数据，再持续缓慢发送大响应体；测试在响应体读取期间取消请求，并断言服务端观察到客户端连接关闭。该测试用于验证真正的底层连接取消，而不只是 fake SourceRequestClient 的 finally 回调。
- 保持原有请求重试、每请求 timeout、响应大小限制、Cookie、重定向和字符集处理语义；响应体仍在 `Response.use` 内读取，失败/取消路径会关闭响应。
- **验证状态：** 本轮只写入 transport 改动和测试源码；未运行 Gradle 测试/编译、未运行 CI、未构建 APK、未真机验证。测试结果未知，不能宣称响应体取消已通过。没有手动触发 CI；所有改动计划放入一个 `[skip ci]` 提交。固定书源验证文件未改动。


### 2026-12-09 大量书源搜索：取消链路测试断言收紧（待验证）

- 重新审查取消桥接测试后，发现父 Job 取消测试对“请求已启动”的等待没有超时保护；补上 2 秒测试等待上限，避免实现回归时测试套件无限挂起。
- Rhino 本地脚本超时测试此前只断言返回任意 `EngineResult.Failure`，可能把错误的 PARSE/其他失败误判为超时成功；现明确断言错误码必须为 `EngineErrorCode.RULE_TIMEOUT`，并继续断言挂起 HTTP 回调的 finally 确实执行。
- 这是测试质量加固，不代表测试已经执行或取消链路已通过。没有修改运行时代码、没有触发 CI、没有构建 APK、没有真机验证。


### 2026-12-09 大量书源搜索：Rhino 执行上下文与 HTTP 取消路径复核（待验证）

- 继续核对固定版本 Rhino 的 `evalSuspend`、`RhinoContextElement` 与 `RhinoContext.ensureActive()`：规则执行使用当前协程上下文，指令观察器会周期性检查 Job 是否仍 active；因此规则执行期间发生父任务取消/超时，不只依赖 HTTP bridge 的子请求取消，也有 Rhino 脚本指令级取消检查。
- 再次读取 main 上 `BadcatReadingEngineFactory` 与 `BadcatSourceHttpGatewayFactory`：当前 HTTP host 回调已通过 `RhinoSyncHttpBridge`，未发现这两条生产 HTTP 路径仍使用独立 `runBlocking(client.execute())` 的旧实现。仓库代码搜索索引可能落后于 main，判断以本轮直接读取的 main 文件为准。
- 补充 `java.ajaxAll(['/one', '/two'])` 的本地 Rhino 超时回归测试：两个 HTTP 子请求必须都已启动，并在本地规则超时后都执行取消清理；明确断言错误码为 `RULE_TIMEOUT`。该测试覆盖 `ajaxAll` 的 executor/invokeAll 同步等待路径，不只覆盖单次 `java.ajax`。
- 代码与测试仍待运行；没有触发 CI、没有构建 APK、没有真实书源计时或真机验证。固定书源 JSON 未修改。


### 2026-12-09 OkHttp 响应体取消测试确定性加固（待验证）

- 复核慢响应体测试后发现，原先依赖 `delay(150)` 推断客户端已经开始读取响应体，存在时序竞态：在慢机器/调度拥塞时，取消可能发生在响应头到达后、真正读取响应体之前。
- 为 OkHttp transport 增加仅供模块内部测试使用的 EventListener factory 注入点；默认仍为 `EventListener.NONE`，生产行为不变。
- 慢响应体测试现在等待 OkHttp 明确触发 `responseBodyStart` 事件后才取消请求，不再用固定延迟猜测阶段。仍断言服务端观察到客户端断开连接。
- 本轮仅增强测试可证伪性；未运行 Gradle 测试/编译、未触发 CI、未构建 APK、未进行真机或 1,572 书源计时。固定书源 JSON 未修改。


### 2026-12-09 大量书源搜索：worker 与取消链路静态复核（待验证）

- 本轮开始前重新读取 main 上的本清单；随后从 main 直接读取当前生产代码与测试，未依赖可能滞后的 GitHub 代码搜索索引。
- 复核 `SourceSearchActivity`：任务计划仍完整传入 `BoundedOperationQueue`；固定 6 个 worker 循环领取索引；每次领取前调用 `ensureActive()`；单入口 15 秒 `withTimeout` 包围实际 search/explore 调用；父取消继续抛出，不会被当成普通书源超时吞掉。首条非空结果即时发布、每 3 项/全部完成批量刷新、generation 检查均仍保留。
- 复核 `BoundedOperationQueue`：索引由 AtomicInteger 单调分配，每个有效索引最多返回一次；队列不创建线程/协程，worker 数量由搜索页控制。现有测试覆盖 1,572 个索引恰好一次、最多 6 个 worker、单项异常隔离、取消后停止继续领取及空队列。
- 复核 `RhinoSafeSourceJavaExtensions.ajaxAll`：并发数有上限；`invokeAll` 在中断时按 JDK 契约取消未完成任务；异常解包会重新抛出 CancellationException；finally 调用 `shutdownNow()`。Rhino 本地超时测试要求两个并发 HTTP 子请求都启动并执行取消清理。
- 复核 `RhinoSyncHttpBridge`：每次 evaluate 独立子 Job；父任务取消会取消所有对应 HTTP Deferred；host 线程中断测试断言请求清理与中断标志恢复。没有发现按 sourceId 全局取消其他并发任务的逻辑。
- 复核 OkHttp 响应体读取：continuation 在完整 body 读取完成前保持挂起，取消 handler 仍连接当前 Call.cancel；慢响应体测试现等待 `responseBodyStart` 再取消，并检查服务端连接断开。
- **本轮结论仅为静态代码复核，没有发现需要立即追加的生产代码修正；不等于运行验证通过。** 尚未运行 Gradle 测试/编译、未触发 CI、未构建 APK、未进行设备测试，也未对固定 1,572 源文件执行真实搜索计时。后续仍需在获准验证窗口先运行契约/transport/Rhino 测试，再统一构建，最后用原始固定数据集全量实测；不得把理论估算当作实测。


### 2026-12-09 Android 最低版本配置对齐

- 本轮继续检查当前 GitHub Actions 验证入口及 app Gradle 配置，确认统一工作流包含 `:integration-contract:test`、`:app:testDebugUnitTest` 和 `:app:assembleDebug`；但本轮未触发工作流。
- 发现 `app/build.gradle.kts` 的 `minSdk` 仍为 26，与项目既定最低支持 Android API 28 的要求不一致。
- 已将 `minSdk` 调整为 28；不改变 compileSdk 36、targetSdk 36、Java/Kotlin 21，也不触碰书源基准 JSON。
- **验证状态：** 仅修改 Gradle 配置并提交；尚未运行 Gradle 配置/编译、测试或 APK 构建。后续统一验证时需确认依赖和 Manifest 没有更高版本要求，并确认 API 28 安装兼容性。


### 2026-12-09 经用户授权启动完整 GitHub Android 验证

- 用户明确授权触发一次 GitHub `android-build.yml` 完整验证。
- 为避免改动任何业务代码或固定书源数据，先创建仅用于启动验证的空提交；该提交没有文件变更。由于空提交没有产生可见 Actions run，随后以本清单的真实记录更新作为 push 触发提交。
- 本次目标工作流步骤：`:integration-contract:test`、固定 Rhino 依赖恢复及哈希校验、`:app:testDebugUnitTest`、`:app:assembleDebug`，并上传测试报告与 Debug APK。
- **状态：** 已获授权并开始触发；等待 GitHub Actions 创建 run 后读取具体结果。不得在 run 完成前宣称测试或 APK 构建通过。

### 2026-12-09 GitHub 完整验证 #5346 首次失败与编译修正（待重新验证）

- 已在 GitHub Actions 找到此前授权触发的 Android debug build，run #5346，head commit `1a3525343a093a0bac41e5643ba75c93d65e591d`，结果为 failure。
- 失败发生在第一步 `:integration-contract:compileKotlin`，尚未进入契约测试执行；后续 Rhino 依赖恢复、App 单测和 APK 组装均因前置失败而跳过。
- 唯一明确编译错误：`OkHttpSourceRequestClient.kt:49` 将 `EventListener.NONE`（EventListener 实例）赋给 `EventListener.Factory`，类型不匹配。
- 已将测试观察 hook 的默认值改为 `EventListener.Factory { EventListener.NONE }`；仍保持生产默认不添加监听逻辑，测试可继续注入自定义 Factory。
- 本次只修正该类型错误并记录 CI 证据；尚未验证后续是否还有编译/测试问题。没有触发新的 Actions run、没有构建 APK、没有真机测试，也没有改动固定书源验证文件。


### 2026-12-09 完整 Android 验证修复后重试（等待 Actions）

- 在 run #5346 的编译错误修正后，已复核 main 上 OkHttp transport 的 EventListener.Factory 默认值及慢响应体取消测试注入代码；静态签名现一致。
- 按用户此前对完整 `android-build.yml` 验证的明确授权，提交本次清单记录作为一次修复后完整验证触发点。预期先运行 `:integration-contract:test`，再进行固定 Rhino 依赖校验、`:app:testDebugUnitTest` 和 `:app:assembleDebug`。
- 当前仅等待 GitHub Actions 为本提交创建 run；在读取实际结果前，不把编译、测试或 APK 构建标为通过。若仍未出现 run，需如实说明触发限制，不再制造空提交。
- 固定书源验证文件 `legado-book-sources (1).json` 未修改。


### 2026-12-09 完整 Android 验证 #5347 测试失败定位与夹具修正（待验证）

- 修复后的完整工作流已成功通过 Kotlin 主代码编译与测试代码编译；:integration-contract:test 执行 446 项测试时失败 1 项：CssTocParserTest.parsesLegadoTocMetadataAndVolumeFallback。
- 定位到该测试夹具把独立字段写成 @attr(data-volume) 等形式。按固定上游 Legado AnalyzeByJSoup 语义，属性提取应先选中当前记录元素，再使用 @attr(...) 后缀；测试夹具现改为 li@attr(data-volume)、li@attr(data-vip)、li@attr(data-pay)、li@attr(data-update)。
- 日志中的 BadcatPpRuleEvaluatorTest ... STANDARD_ERROR 是测试输出标记，不是第二个失败；唯一明确的失败栈指向上述 TOC 元数据测试。
- run #5347 未进入 Rhino 依赖恢复、App 单测或 APK 组装；不能标记完整验证通过。夹具修正已提交为 d8609da5714e0aa8ed07518e002e19f9c54b95c5（[skip ci]）；尚未运行修正后的测试，也未触发新 CI。固定 1,572 书源验证 JSON 未改动。


### 2026-12-09 TOC 根记录属性提取修正（待完整验证）

- 根据 run #5347 的实际失败栈，复核固定上游 Legado `AnalyzeByJSoup.getStringList/getResultLast`：字段规则的属性后缀作用于当前记录元素本身；上轮将规则改成 `li@attr(...)` 只是错误地继续查找子元素，不能作为修复。
- 修正 `CssRuleEvaluator`：允许默认模式以 `@属性名` 开始的规则；当选择器为空且提取模式为属性时，从当前隔离记录 HTML 的根元素读取属性；避免把空选择器拆成无效链式 CSS 步骤。
- TOC 回归夹具改用上游风格 `@data-volume`、`@data-vip`、`@data-pay`、`@data-update`，验证卷标识、VIP/付费标识和更新时间字段。
- 本批生产代码提交 `048c8e9dd584a98878243061e468b417e99ddcd4`；测试夹具提交 `c4b8959d02aed38558832047e4c58f71021703d1`。均使用 `[skip ci]` 暂存，避免中间版本触发并发构建。
- 当前只完成静态差异复核；修正尚未运行。下一步按此前授权的完整 Android 验证入口检查契约测试、固定 Rhino 依赖、App 单测和 Debug APK 组装；结果必须按实际 run 记录。固定 1,572 书源验证 JSON 未改动。

### 2026-12-09 完整验证 #5348 失败根因复核与根属性规则修正（待验证）

- run #5348（head `bc97a3efa4865db82b875dae395dda26a3b33e0b`）已结束，结果为 failure。Kotlin 主代码和测试代码编译通过；446 项契约测试中 1 项失败：`CssTocParserTest.parsesLegadoTocMetadataAndVolumeFallback`，断言位置 `CssTocParserTest.kt:337`。
- 失败根因已明确：虽然上一批 `parseExpression` 已支持空选择器的根属性后缀，但更早执行的 `normalizeLegacyRootMarker` 会把 `@data-volume` 无条件去掉开头的 `@`，导致规则变成普通 `data-volume` 选择器；因此根属性解析分支根本没有收到原始规则。上一批修正不完整，不能视为修复。
- 修正 `normalizeLegacyRootMarker`：对 `@data-volume` 这种裸属性后缀和 `@attr(data-update)` 这种显式属性后缀保留开头标记；仍继续规范化 `@.w_txt` 等上游旧式根选择器写法。
- 新增直接回归测试 `readsAttributesFromTheCurrentRecordRootWithLeadingAtSuffix`，分别验证 `@data-volume` 与 `@attr(data-update)` 从当前隔离记录根元素读取属性；原 TOC 端到端测试同时覆盖卷标识、VIP/付费标识及更新时间。
- 生产修正提交：`74be41acb1174a0ea8aaf80ecfaae7a2f1f065ea`（`[skip ci]`）；直接回归测试提交：`9730e62bb6a6b7a1f1cbc054316913a029a2b129`（`[skip ci]`）。
- #5348 在契约测试失败后跳过固定 Rhino 依赖恢复/校验、受限 Rhino 宿主测试、App 单测及 Debug APK 组装/上传；没有生成 APK，也没有完整验证通过。该 run 的测试报告上传步骤未找到 App 单测报告，不代表 App 单测执行过。
- 下一步：将本次修正记录提交后，按此前用户授权的完整 `android-build.yml` 验证流程检查全部阶段；不并发启动，不取消运行中的 Actions。固定书源验证文件 `legado-book-sources (1).json` 未修改。


### 2026-12-09 完整验证 #5349 失败复核与根属性分派修正（待验证）


- 进一步沿 TOC 同步解析链路追踪后，确认上一轮根因分析仍不完整：`CssTocParser.parse()` 对每条记录调用 `LegadoRuleExpressionDispatcher.evaluate()`；其 `resolve()` 会先把所有单个前导 `@` 当作旧式 CSS 根标记去掉，再交给 `CssRuleEvaluator`。因此 `@data-volume` 在到达 CSS evaluator 前已变成 `data-volume`，此前只修改 `CssRuleEvaluator.normalizeLegacyRootMarker()` 无法修复真实调用链。直接调用 CSS evaluator 的回归测试通过不了解这个分派缺口。
- 本次修正 `LegadoRuleExpressionDispatcher.resolve()`：在剥离旧式根标记之前，先识别仅由裸属性名组成的 `@data-volume` 或显式 `@attr(data-update)`，将原始表达式保留为 CSS 规则交给根元素属性提取路径；原有 `@.w_txt...` 旧式 CSS 规则仍继续剥离标记。
- 新增 dispatcher 端到端回归测试，直接通过 `LegadoRuleExpressionDispatcher.evaluate()` 验证 `@data-volume` 和 `@attr(data-update)` 从当前记录根元素取值；不再只测试绕过 dispatcher 的底层 evaluator。
- 生产修正提交：`3c650ba651ed38f35b1bb43861120fe9389446b7`（`[skip ci]`）；回归测试提交：`a5d6c04fe8e71195efc373bff18d34400dd417ce`（`[skip ci]`）。
- #5349 的契约测试失败后，固定 Rhino 依赖恢复/校验、受限 Rhino 宿主测试、App 单测和 Debug APK 组装均跳过；没有生成 APK。#5349 不能标记为完整验证通过。
- 当前分派修正与新测试仅已提交，尚未执行。下一步按此前授权的完整 `android-build.yml` 验证流程统一检查；不并发启动、不取消运行中的 Actions。固定书源验证文件 `legado-book-sources (1).json` 未修改。
- 已在确认 #5349 结束且没有活动 Android build 后，将本次修正后的主线快照作为完整验证触发点；等待 GitHub Actions 创建新 run，再按实际步骤与日志逐项核对。


### 2026-12-09 完整验证 #5350 失败复核、搜索 worker 修正与 Legado 上游对照（待验证）

- run #5350（head `8d34195e52dd6e16c859a622cffa8a68092104c9`）已结束，结果 failure。此前失败的 TOC 契约测试已全部通过；固定 Rhino JAR 恢复、哈希校验和扩展源码恢复均成功。
- 失败发生在工作流步骤 `Run bounded Rhino replacement host tests` 执行的 `:app:testDebugUnitTest` 编译阶段，尚未进入单测执行和 APK 组装。实际阻塞是 `:app:compileDebugKotlin`。
- `SourceSearchActivity.search()` 使用 `repeat(workerCount) { async { ... } }.awaitAll()`：`repeat` 返回 Unit，内部 async 返回的 Deferred 未被收集，故 `awaitAll` 接收者类型错误；后续解析器错误导致局部变量和 Activity 成员被误判为类外引用。修正为 `List(workerCount) { async { ... } }.awaitAll()`，明确收集固定数量 worker 的 Deferred 并等待全部完成。仍由 `BoundedOperationQueue` 分配任务，每个入口只领取一次，最大 worker 数不变。
- `RhinoSyncHttpBridge.kt` 错误从 `kotlin.coroutines.Job` 导入 Job；协程 Job 的正确包为 `kotlinx.coroutines.Job`，已修正。
- 代码提交：`756853f772ebea3a586872019590eaadf86112b9`（搜索 worker）；`97f18e2a5a3432eeb59aac46206b4b1d6270d9ee`（Job import）。均为 `[skip ci]` 暂存。
- 已对照固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a` 的 `AnalyzeByJSoup.kt`、`RuleAnalyzer.kt`、`AnalyzeRule.kt`。上游 JSoup 解析区分显式 `@CSS:` 与默认规则模式；默认模式由 RuleAnalyzer 进行带括号/方括号平衡的组合切分，再按 `@` 链逐级执行 ElementsSingle，最后一个阶段才做 text/attribute/html 等提取。当前客户端的 bounded selector adapter 仍只是子集；后续规则兼容应按这个真实分阶段语义补齐，不能把整个规则串直接当成一条 CSS selector，也不能把上游类名/接口投影误称为完整 AnalyzeRule。
- 本次未改动上游代码、固定 1,572 书源 JSON 或用户原 APK/数据。#5350 没有生成 APK。
- 下一步：在本次修正后运行完整既定 `android-build.yml`；先确认 App Kotlin 编译与 Rhino host/App 单测，再确认 Debug APK 组装和产物上传。所有结果按新 run 记录，未通过前不发布 APK。

- 已确认 #5350 及此前 Android build 均结束；搜索 worker 与协程 Job 导入修正已提交并写入本清单。现以本次清单记录作为修正后完整验证触发点，等待新的 GitHub Actions run；不并发启动或取消任何运行。


### 2026-12-09 完整验证 #5351 编译失败复核与搜索协程作用域修正（待验证）

- run #5351（head `b519793cf12164204db45176f3db5cb122db52ff`，run ID `48149897960`）已结束，结果 failure。契约测试、固定 Rhino JAR 恢复与哈希校验、扩展源码恢复均通过；失败发生于 `:app:compileDebugKotlin`，App 单测没有执行，Debug APK 组装/上传跳过。
- 编译日志显示 `SourceSearchActivity.kt` 中 Activity 成员（如 `sourcesLoaded`、`refreshSourcesOnResume`）被识别为类外引用，多个 `override` 被识别为顶层函数。逐段检查搜索协程结构后确认：`supervisorScope` 结束后多出一个右花括号，提前关闭 `worker.submit` lambda，导致后续结果归并与 Activity 方法落在错误作用域。
- 已删除该多余右花括号；保留 `runBlocking → supervisorScope → 固定数量 async worker` 的嵌套结构，并使结果去重、失败汇总和 UI 发布仍位于 worker lambda 内。
- 修正提交：`675fb5ea4988ac2bf379c955c4e86b0e5562689f`（`[skip ci]`）。本轮只完成源码结构修正；尚未重新编译、运行 App 单测或组装 APK。固定书源验证 JSON 未修改。
- 已确认 main 上没有活动 Android build；修正后的作用域边界已复核。现以本清单记录提交作为修正后的完整 GitHub Android 验证触发点；等待 Actions 创建新 run，并按实际步骤/日志核对，未得到结果前不得标记通过或交付 APK。


### 2026-12-09 #5352 App 单测失败复核与修正（待验证）

- run #5352（run ID `48150682034`，head `fc85d814131bb9bd9942c1b6977d10434dcbc987`）已结束，结果 failure。契约测试 447 项通过，固定 Rhino JAR 恢复与哈希校验、扩展源码恢复均通过；App 主代码与测试代码编译成功。
- `:app:testDebugUnitTest` 共执行 168 项，4 项失败：2 项 Rhino 本地超时取消测试（`java.ajax` / `java.ajaxAll`），2 项 TOC `formatJs` 章节对象/返回值测试。Debug APK 组装与上传因单测失败跳过，没有 APK 产物。
- `formatJs` 根因：章节 JSON 对象被直接拼入 `JSON.parse(...)`，传入 Rhino 的是对象而非 JSON 字符串。修正为先将章节序列化成 JSON 字符串，再由 Gson 对该字符串进行 JS 字面量编码后传给 `JSON.parse`，避免对象类型错误和字符串转义问题。
- 超时测试根因边界：同步 Rhino Java host 方法抛出的取消异常可能被 Rhino 包装；原 `evaluate()` 只在最外层识别直接 `CancellationException`，包装后的取消会被误判为普通 `PARSE`。在 Rhino evaluation 边界沿 cause 链恢复取消异常并重新抛给 `withTimeoutOrNull`，使本地脚本超时继续映射为 `RULE_TIMEOUT`，父任务取消仍向上传播。
- 本批修正已写入生产代码；测试与构建尚未重新运行。固定书源 JSON、原 APK 与原应用数据均未修改。下一步只在本批改动完整复核后进行一次 GitHub 完整 Android 验证；不得并发触发或取消 CI。


### 2026-12-09 Legado PoC-3 方法级服务契约映射（第一轮，未完成）

- 本轮开始前重新读取 main 最新必读清单、Legado 固定上游兼容矩阵、runtime porting map 与 PoC-2 架构门槛；当前 main 基线为 `f37e0ccdc7aa0d768f4ceb0392a63e1ecb7e6832`，固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 对照上游源码完成第一轮方法族映射：`BaseSource` 的身份、登录 UI v1/v2、动态请求头、登录头/Cookie、副作用、加密登录信息、来源变量、JS 库刷新、并发率与 JS 绑定；`JsExtensions` 的 HTTP、WebView/浏览器、验证、文件/压缩包、Cookie、编码、缓存、字体/媒体及批量正文接口；`SharedJsScope` 的 CryptoJS/远程 jsLib、缓存、作用域 key、线程归属、共享全局状态和清理；`JsSourceEngine` 的 mainJs 初始化、参数绑定、函数缺失语义、批量上下文和返回值归一化；`AnalyzeRule` 的状态隔离、解析模式、规则阶段、变量优先级和 JS bindings；`AnalyzeUrl` 的 URL options、HTTP 执行、Cookie、代理/DNS/WebView、响应体与错误处理；另核对 CookieStore、CacheManager、登录和验证生命周期。
- 关键结论：当前 Badcat 已有的 source-scoped Cookie jar、有限 HTTP gateway、章节缓存和受限 Rhino runtime 是可复用基础，但不等价于上游全局 CookieStore、完整 CacheManager、完整 JsExtensions ABI、SharedJsScope 或 AnalyzeUrl 全部选项。WebView/浏览器/验证码/交互登录/媒体等能力不能用空实现冒充。
- 新增审计文档：`docs/audits/legado-runtime-poc3-service-contract-map.md`。记录方法族行为、副作用、状态归属、所需宿主服务、当前差距及线程/取消不变量。
- **状态仍为第一轮映射，PoC-3 未通过，也未获准进入源码编译切片。** 尚缺直接调用点逐项定位、全部 JsExtensions overload 的精确参数/返回与错误语义、AnalyzeUrl 完整 option/response 矩阵、Badcat 服务复用/适配/缺失逐项判定及每项确定性测试映射。
- 本轮只更新审计文档和必读清单；未修改生产 Kotlin/Java、原版 APK/数据或固定 1,572 书源 JSON；未运行 Gradle 测试/构建，未触发 CI，未构建 APK或真机验收。
- 下一步继续完成上述第二轮调用点与方法级契约映射；在该门槛完成前，不新增 PoC-3 生产源码、不迁移生产调用方、不修改数据库 schema、不启动 CI。


### 2026-12-09 Legado PoC-3 方法级服务契约映射（第二轮，静态审计，未通过门槛）

- 本轮先重新读取 main 最新必读清单，再固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a` 逐项核对 `JsExtensions.kt`、`AnalyzeUrl.kt`、`CookieStore.kt`、`CacheManager.kt` 及直接调用方。
- 已补全 JS ABI 主要 overload 与语义：`ajax/ajaxAll/ajaxTestAll/connect/get/head/post` 的不同返回类型、错误映射、并发/限流；WebView/sourceRegex/overrideUrlRegex、浏览器等待和验证码；批量正文 cacheContent；文件、压缩包、Cookie、编码/格式、字体/媒体、导航与锁等 helper 家族。特别纠正 `getCookie(tag,key)` 的 tag 是上游 CookieStore lookup key/domain 字符串，不等同于 Badcat sourceId。
- 已定位关键上游调用链：普通源批量正文 `BookContent.analyzeContentBatch`；JS 源批量正文 `JsSourceBook.getContentBatchAwait`；统一分流 `WebBook.getContentBatchAwait`；验证 UI `SourceVerificationHelp.getVerificationResult`；AnalyzeUrl 还被 WebBook、RSS、WebViewModel、Glide 图片加载、VideoPlay、WebDAV 与书架来源选择使用。
- 对照当前 Badcat main 的 `RhinoSafeSourceJavaExtensions`、`RhinoSourceScriptRuntime`、`RhinoSyncHttpBridge`、`SourceRequestFactory`、`LegadoUrlResolver`、`SharedPreferencesSourceCookieJar`、`SourceLoginSessionStore` 后，形成 reuse/adapter/missing 矩阵：HTTP transport、有限 URL resolver、source-scoped cookie、登录存储、受限 Rhino 可复用为基础；但都不能直接宣称完整上游兼容。UI/WebView/验证码、完整文件/压缩包、全局 CookieStore/session merge、完整 CacheManager、refresh reader events、完整 SharedJsScope/jsLib 等仍缺失。
- 发现必须先处理的 URL adapter 语义差异：当前 resolver 解析出 `js/bodyJs` 后，`SourceRequestFactory` 并未把它们传入 `SourceHttpRequest`，存在静默丢失风险；当前 retry 默认 1，而 pinned upstream UrlOption.getRetry() 默认 0；当前 factory 接受额外 HTTP method，但 upstream AnalyzeUrl 仅 POST/HEAD 特殊处理、其余回退 GET；`origin` 与 `serverID` 是来源/WebDAV 元数据，不应误当普通请求参数。此处只记录差异，未改生产代码。
- 新增第二轮详细审计章节，记录 exact JS ABI overload、caller map、服务复用/适配/缺失矩阵、URL option/response matrix 和确定性测试命名：`docs/audits/legado-runtime-poc3-service-contract-map.md`。
- **PoC-3 仍未通过。** 还需核对上游 ConcurrentRateLimiter、重试/client builder、CookieManager session store、BackstageWebView 生命周期、文件/压缩包工具实现；并解决 silent-drop/retry/method/cookie 语义差异，完成服务方法与测试逐项映射后再审架构门槛。
- 本轮只更新审计文档和必读清单；未修改生产代码、数据库 schema、原版 APK/数据或固定 1,572 书源 JSON；未运行 Gradle 测试/构建，未启动/取消 CI，未构建 APK，未进行真机测试。
- 下一步继续第三轮依赖行为审计和差异定位；不得在 PoC-3 门槛通过前移植生产源码或修改调用方。


### 2026-12-09 Legado PoC-3 依赖行为第三轮审计（静态，门槛仍未通过）

- 本轮开始前重新读取 main 最新必读清单；固定上游仍为 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a。
- 核对 ConcurrentRateLimiter.kt：上游按 source key 保存独立记录，支持 N/M 次/毫秒与普通整数 1 次/毫秒；suspend 路径用可取消 delay，blocking 路径用 Thread.sleep；批量正文先占一个 source slot，批内 AnalyzeUrl 请求再次独立限流；ajaxAll(skipRateLimit) 可显式跳过。当前 Badcat 六 worker 只是全局任务并发上限，HTTP gateway 尚未承接 source.concurrentRate，因此不能以 worker 数量代替上游限流语义。
- 核对 OkHttpUtils.kt 与 HttpHelper.kt：上游 newCallResponse(retry=0) 仅对非成功且非 3xx 的 HTTP 响应重试，并关闭被丢弃响应；该 helper 本身不重试 IOException。共享客户端默认 connect/write 15s、read/call 60s；URL option timeout 调整 read timeout，并在未指定 call timeout 时按 max(60s, 2×readTimeout) 派生。当前 Badcat transport 对选定 IOException 和部分临时状态码重试，默认 connect/read/write/call 为 20/45/30/60s，单项 timeout 覆盖全部四个维度；运行时 wrapper 还对 ajax/sourceGet/sourceHttpRequest 加了不同默认 timeout/retry。这些是可观察差异。
- 纠正并细化 retry 结论：SourceRequestFactory 自身默认 retryCount=0，但 LegadoUrlResolver 对未指定 retry 的 option 明确默认 1；BadcatReadingEngineFactory 的 sourceAjax/sourceGet/sourceHttpRequest 又会施加各自的默认值、上限或至少一次 GET/HEAD retry。兼容判断必须以实际调用链为准，不能只看 factory 构造默认值。
- 核对 AnalyzeUrlNetworkOptions.kt：上游支持校验 IPv4/IPv6 地址列表、仅对目标 host 覆盖 DNS、禁止 dnsIp 与 proxy 同用；read timeout 与派生 call timeout 分离。Badcat 当前尚不支持 dnsIp，HTTPS→HTTP downgrade 被明确阻断，与上游 redirect 策略不同；需列为有意安全限制还是必须兼容，不能隐去差异。
- 核对 CookieStore.kt、CookieManager.kt、HttpHelper.kt：上游网络拦截器通过内部 CookieJar marker 开关 cookie；持久 Cookie 写数据库/缓存，session cookie 独立内存缓存；请求前合并数据库 cookie、session cookie 与显式 Cookie header；响应后按 Set-Cookie 属性拆分保存；WebView 入口导入 cookie，页面完成后回写 CookieStore。Badcat sourceId 隔离的持久 CookieJar 有域/路径/过期/secure 等匹配与跨 engine instance merge，但不等于上游 domain-global persistent/session CookieStore + WebView 同步。
- 核对 BackstageWebView.kt：上游 WebView 在 UI thread 创建/加载，通过可取消 continuation 等待，默认 60s timeout；取消会在 UI thread 销毁并释放 pooled WebView；导航 coroutine context 与 view ownership 检查防止旧 callback 写入新任务；支持 HTML/URL、headers、JS 注入、cache-first、delay、sourceRegex、overrideUrlRegex、cookie round-trip 与 redirect response 合成。当前 Badcat source host 不提供 WebView/browser/verification UI。
- 核对 JsExtensions.kt、ArchiveUtils.kt：上游文件路径根植于 external cache 并验证安全目录包含；readFile 缺失返回 null，readTxtFile 缺失返回空字符串，deleteFile 返回 Boolean；ZIP/RAR/7z 解压进入临时目录并返回相对目录；网络 URL 或 hex bytes 可读取压缩包内条目，缺条目 byte API 返回 null、string API 返回空字符串。Badcat 目前只有 source-owned opaque text download token，不能宣称文件/压缩包 ABI 兼容。
- 更新第三轮依赖行为、限流/重试/超时、Cookie/WebView、文件归档差异与测试要求：docs/audits/legado-runtime-poc3-service-contract-map.md。
- **PoC-3 仍未批准。** 下一步先把所有差异分成：必须上游一致、明确保留的安全限制（并记录兼容影响）、当前范围外且必须显式失败；再逐项映射服务与确定性测试，之后才能评审有限架构切片。当前未修改生产代码/调用方/schema，未运行 Gradle、未启动/取消 CI、未构建 APK、未真机验证；固定 1,572 书源 JSON 与原 APK/数据均未修改。


### 2026-12-09 Legado PoC-3 第四轮差异分类与测试门槛（静态审计，未批准）

- 本轮先读取 main 最新必读清单（blob SHA `10ab1a9969570344c8bf365a44dca8d1da827acf`），并复核固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a` 的第三轮服务契约审计及移植图。
- 对照当前 main 的 `LegadoUrlResolver`、`SourceRequestFactory`、`OkHttpSourceRequestClient` 与 `SharedPreferencesSourceCookieJar`。确认 resolver 当前保留 `js/bodyJs` 字段，但 factory 构造 `SourceHttpRequest` 时没有传递或执行这两个字段，构成明确的静默丢失风险；在修复前必须于网络请求前返回 `UNSUPPORTED_RULE`，不能声称已经支持。
- 完成差异分类：A（必须上游一致）包括 source.concurrentRate 限流、retry 默认与响应重试边界、AnalyzeUrl timeout 维度、js/bodyJs 阶段、上游 method fallback；B（明确保留安全限制）包括 HTTPS 降级阻断、sourceId Cookie 隔离及未来 WebView 证书错误默认取消；C（当前 PoC-3 切片范围外、必须显式失败）包括 WebView/浏览器/验证码/交互登录/reader refresh、文件归档、proxy/DNS/Cronet、流/上传/特殊响应模式、媒体字体与完整 SharedJsScope/CacheManager/AnalyzeRule 未实现能力。
- 新增逐服务确定性测试映射：限流、重试/超时、URL options、HTTP transport、Cookie、AnalyzeRule、SharedJsScope、WebView/login/verification、文件归档、batch content/reader callback；记录各自最低断言与 A/B/C gate。
- 相关详细表格写入 `docs/audits/legado-runtime-poc3-service-contract-map.md` 第 18 节。该表是待执行验收契约，不代表测试已创建或通过。
- **PoC-3 仍 NOT APPROVED。** 下一步先审查每项 service→implementation→lifecycle/state owner→error mapping→test 的闭环，并确认静默丢失在边界上被显式拒绝；之后才能提出有限架构切片评审。不得直接迁移生产代码或调用方。
- 本轮只准备审计文档与清单记录；未修改生产 Kotlin/Java、数据库 schema、固定 1,572 书源 JSON、原版 APK/数据；未运行 Gradle/测试、未启动或取消 CI、未构建 APK、未真机验收。


### 2026-12-09 Legado PoC-3 第五轮服务闭环审查（静态，未批准）

- 本轮先重新读取 main 最新《必读清单》，并复核第四轮审计文档；main 基线为 `cff2f4ccfcd0b75ddea846950b857142c448cc95`。
- 追踪 `SourceHttpGateway.execute()` 后纠正第四轮表述：普通书源规则路径已经在请求前执行 URL option `js`、请求后执行 `bodyJs`，且 `SourceHttpGatewayTest.executesUrlOptionJsBeforeRequestAndBodyJsAfterResponse` 覆盖成功顺序。因此不能再笼统声称所有 SourceRequestFactory 调用都丢失 js/bodyJs。
- 真正未闭环的是嵌套 `java.ajax(urlAndOptions)`：`BadcatSourceHttpGatewayFactory` 和 `BadcatReadingEngineFactory` 的回调直接走 resolver→factory→client，绕过 SourceHttpGateway 的 js/bodyJs 阶段；`SourceHttpRequest` 不携带这两个字段，当前回调也未显式拒绝。已有测试覆盖普通嵌套 ajax 和取消，但没有覆盖嵌套 js/bodyJs，因此该路径仍存在静默忽略风险。
- 完成主要服务闭环表：Source*Service/SourceHttpGateway、普通 URL JS/bodyJs、嵌套 java.ajax、Rhino runtime、SourceRequestFactory、持久 Cookie/Login/HTTP transport 与 UI caller，分别记录实现路径、状态/生命周期 owner、当前错误映射、已有测试及缺口。
- 发现另一个错误语义缺口：两个 java.ajax 回调把 EngineResult.Failure 转成 IllegalArgumentException/IllegalStateException；Rhino runtime 随后将 IllegalArgumentException 映射 UNSUPPORTED_RULE、其他普通异常映射 PARSE。网络失败等原始 NETWORK 类型可能因此丢失。需要稳定的 typed host error envelope；取消仍必须作为 CancellationException 传播。
- 审计详细内容写入 `docs/audits/legado-runtime-poc3-service-contract-map.md` 第 19 节。尚未改生产代码、尚未新增/执行测试；不把已存在测试误记为本轮通过。
- **PoC-3 仍 NOT APPROVED。** 下一步先设计并补齐嵌套 java.ajax 的 js/bodyJs 顺序、失败前无网络、typed error preservation、来源隔离和取消测试；随后完成全部已暴露 Rhino Java helper 的 method inventory。未通过门槛前不迁移生产调用方、不改 schema、不启动 CI。
- 本轮只修改审计文档与清单；固定 1,572 书源 JSON、原版 APK/数据、生产 Kotlin/Java 均未修改；未运行 Gradle/CI、未打包 APK、未真机验收。


### 2026-12-09 Legado PoC-3 第六轮 Rhino helper 方法盘点（静态审计，未批准）

- 本轮先读取 main 最新《必读清单》（blob `9f8edab17be5266a62289413b4ebc948acd61d2b`），按第五轮要求盘点所有已暴露 Rhino Java helper。
- 盘点 `RhinoSafeSourceJavaExtensions`：selector/content overload、setContent/baseUrl、ajax/ajaxAll、get/head/post/connect、HTTP response/raw/request wrappers、opaque text download token、变量/缓存、Cookie、UUID/log/time/digest/HMAC/Base64/AES/DES/byte/hex/URI/URL/中文转换。
- 盘点 `RhinoSourceCookieExtensions`、`RhinoSourceCacheExtensions`、`SourceLoginSession.kt`：记录 source-scoped cookie/cache/login 状态 owner、公开方法、持久化/内存边界、配额和差异。特别记录 `cache.remove` 当前只删除内存项，不等同 durable `delete`；`getCookie(tag,key)` 当前 reader 按 sourceId 隔离，不等同上游 domain/tag CookieStore。
- 复核两个组合根：`BadcatSourceHttpGatewayFactory` 与 `BadcatReadingEngineFactory` 各自实现 ajax/HTTP 回调并覆盖 timeout/retry；两处把 typed `EngineResult.Failure` 转成普通异常，可能导致 NETWORK 被 Rhino runtime 映射成 PARSE。需要统一 request policy/error adapter。
- 普通 gateway 的 URL option js/bodyJs 已实现；嵌套 java.ajax 仍绕过这两个阶段。工厂注释关于 bodyJs 的描述也需在后续实现时纠正。
- 新增第 20 节方法盘点、所有权/错误映射和待补测试清单。测试名称只是建议验收契约，尚未创建或执行。
- **PoC-3 仍 NOT APPROVED。** 下一步先统一组合根请求策略、嵌套 ajax option/error 语义，并冻结公开 helper ABI manifest；未过门槛前不改生产代码/调用方/schema、不启动 CI。
- 本轮仅准备审计文档与清单；未修改生产代码、固定书源 JSON、原 APK/数据；未运行 Gradle/测试、未触发或取消 CI、未构建 APK、未真机验收。


### 2026-12-09 Legado PoC-3 第七轮嵌套 ajax 架构与错误边界设计（静态审查，未批准）

- 本轮先读取 main 最新《必读清单》（blob `9bd9b2e0c0125ca905aeffa3af2b1fd502d3cf10`），依第六轮门槛继续统一组合根请求策略、嵌套 ajax 阶段与 typed error 设计。
- 重新追踪 `RhinoSourceScriptRuntime.evaluate`：外层脚本持有 `sourceLocks[source.id]`；`java.ajax` 通过同步 `RhinoSyncHttpBridge` 阻塞 Rhino 调用线程、在子协程执行 HTTP。若 worker 再调用普通 `SourceHttpGateway.execute()` 的 evaluator，会再次调用 runtime.evaluate 并申请同一非重入 Mutex，构成死锁风险；worker 线程直接访问当前共享 Rhino scope 也未证明线程安全。
- 检查 `RhinoScriptEngine.kt`：存在同步 `eval(js, scope, coroutineContext?)`，但当前 finally 无条件设置 `cx.allowScriptRun=false`。不能未经改造与测试就在 `evalSuspend` 外层执行期间递归调用；需要专用 nested eval API，保存/恢复原 coroutine context、allowScriptRun 和递归计数，并验证同线程/同 scope。
- 形成可验证的三阶段设计：Rhino 当前线程预解析并执行 URL js → 同步 bridge 只执行不可变 HTTP request → Rhino 当前线程执行 bodyJs。不得从 bridge worker 递归调用 SourceHttpGateway 的 evaluator；在 nested evaluator 未验证前，含 js/bodyJs 的 nested ajax 必须显式 fail-closed，不得静默忽略。
- 设计统一 request policy 边界，供两个组合根注入不同 client/store 但共享 URL 解析、method fallback、retry=0 默认、timeout 维度、source header/cookie、资源上限与错误规范化。宿主限制需作为显式 policy，不得伪装成上游默认值。
- 设计同步 Rhino host typed exception envelope：保留 INVALID_SOURCE/UNSUPPORTED_RULE/NETWORK/PARSE/RULE_TIMEOUT；CancellationException 保持控制流并取消活动 OkHttp Call；Runtime 需先解包 Rhino 包装链中的 typed error，再走通用异常映射。
- 发现 `findCancellationCause` 目前按 cause 链返回第一个 CancellationException；必须新增嵌套 TimeoutCancellationException 与父 JobCancellationException 优先级测试，防止超时被误分类或外部取消被误报超时。
- 设计公开 ABI reflection manifest，覆盖 java/source/cache/cookie/URL/HTTP response/raw wrapper 的公开方法名、JVM 参数类型、返回类型、重载与 alias；新增/删除/改变签名必须显式审查。
- 审计文档新增第 21 节和六个确定性 gate 测试。均为设计与静态发现，尚未新增/执行测试。
- **PoC-3 仍 NOT APPROVED。** 下一个可执行门槛是先证明 nested eval API 的同线程上下文恢复契约，再实现上述六项第一层测试；未通过前不迁移生产调用方、不修改 schema、不启动 CI。
- 本轮只修改审计文档与清单；未修改生产 Kotlin/Java、固定书源 JSON、原 APK/数据；未运行 Gradle/测试、未触发或取消 CI、未打包 APK、未真机验收。


### 2026-12-09 Legado PoC-3 第八轮：Rhino 嵌套执行引擎契约核实（静态，未批准）

- 开始前读取 main 最新必读清单、PoC-3 服务契约审计、兼容矩阵和上游移植图；本轮代码基线为 `3e3064551b8f4007a8e26017526b298c5b58d520`，固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 直接读取固定 Rhino 模块的 `RhinoScriptEngine.kt`、`RhinoContext.kt`、`RhinoContextElement.kt`，并复核 `RhinoSourceScriptRuntime`、`RhinoSyncHttpBridge` 与现有桥接测试。
- 确认 `evalSuspend` 使用 `RhinoContextElement` 将同一 RhinoContext 绑定到执行线程；该元素允许当前线程已绑定的正是同一 context，并拒绝不同 context。RhinoContext 的 `ensureActive/checkRecursive` 分别承担协程取消检查与递归深度上限。
- 确认普通同步 `eval()` 虽会恢复 coroutineContext、递增/递减 recursion count，但 finally 无条件把 `allowScriptRun` 设为 false；若从外层 `evalSuspend` 的同步 host 回调内递归调用，可能提前关闭外层脚本执行闸门。因此普通 `eval()` 不能直接用作嵌套执行 API。
- 明确专用 nested eval 必须复用当前线程、当前 RhinoContext 和同一个 VarScope；保存/恢复原 allowScriptRun 与 coroutineContext；递归计数 finally 精确回退；沿用相同兼容编译器和 top-level-this；禁止 worker 访问 Rhino scope、禁止重新申请 source Mutex。
- 本轮只完成静态契约核实与文档补充；没有新增 nested eval API、没有新增测试、没有修改生产 Kotlin/Java 或调用方。所有上述测试仍未执行。
- **PoC-3 仍 NOT APPROVED。** 下一步先在 Rhino 模块实现专用 nested eval API 并建立引擎级上下文恢复测试；该测试通过后，再按第 21.6 节完成六项第一层 gate。未通过前不启用嵌套 ajax 的 js/bodyJs、不迁移生产调用方、不改 schema、不启动/取消 CI。
- 固定 1,572 条书源 JSON、原版 APK/数据均保持只读；本轮未运行 Gradle、未启动 CI、未构建 APK、未进行真机验收。


### 2026-12-09 Legado 核心补齐：Rhino nested eval 首个代码切片（待验证）

- 本轮开始前先读取总必读清单、第三类 Legado Runtime 总索引、第四册分册、AGENTS.md、Legado 兼容矩阵、移植图及 PoC-3 服务契约审计；代码基线为 `7ea8aaa8913045fa3e282faa38c1f19ebea0c44d`。
- 按第三类第 0690 项登记：在固定 Rhino 模块新增独立 `RhinoScriptEngine.evalNested(js, scope)`，只允许当前线程已有活动 RhinoContext 且外层脚本执行闸门开启时调用；不重新 enter/exit Context、不调用 evalSuspend、不获取 source Mutex。
- nested eval 使用原兼容编译器、同一 VarScope、同一 RhinoContext；递归深度检查并在 finally 恢复原 coroutineContext、allowScriptRun 和递归计数。
- 新增 `RhinoNestedEvaluationContextTest`，覆盖同 Context/同 scope、源变量可见及修改回写、外层脚本继续运行、嵌套异常后状态恢复、无活动 Context 时 fail-closed、递归上限及深度恢复。
- **尚未运行测试或编译。** 没有启动 CI；本次提交使用 `[skip ci]`。因此该测试只是新增待执行测试，不代表引擎契约已通过。
- 这只是 PoC-3 的 Rhino 引擎前置切片；尚未接入 nested java.ajax 的 URL js/bodyJs，也未完成 typed host error、统一 request policy 或六项 §21.6 gate。
- 固定上游版本不变；固定 1,572 条书源 JSON、原版 APK/数据、数据库 schema、生产调用方均未修改。
- 下一步：执行并修正该引擎级测试；通过后再完成六项第一层 gate，整个第一层全部通过前不进入第二层八大类完整验收。


- 代码复核修正：保留原 `evalSuspend(String, VarScope)` 的 `@Throws(ScriptException::class)` 注解归属，并将递归上限测试断言收紧为 `RhinoRecursionError`（该类型继承 `Error`，不是 `RuntimeException`）。仍未运行测试/编译。


### 2026-12-09 必读清单复核与第三类序号校正
- 本轮开始前重新读取总清单、第三类总索引、第四册 0601–0800 分册和 PoC-3 审计。核对第四册全部标题发现原有 0601–0689 已连续登记，本轮新增 nested eval 代码切片应为 0690，不是 0648；第四册和总索引已校正为 0601–0690，共 90 条。
- 复核 nested eval 代码后增加 `cx.ensureActive()`，避免所属书源协程已取消时仍开始嵌套执行；测试增加 nested eval 内部的同线程、同 RhinoContext 断言。
- 该测试仍是 Rhino 引擎级测试，不包含 `RhinoSourceScriptRuntime` 的 source Mutex，因此不能声称已验证“无第二次 source Mutex 获取”。该项仍需单独的应用 runtime 测试。
- PoC-3 §21.6 六项 gate 仍未通过；本轮未运行 Gradle、未启动/取消 CI、未构建 APK、未进行真机测试。未改书源固定 JSON、原 APK/数据或数据库 schema。


## 2026-12-09 必读清单瘦身与防卡顿规则

- 新增唯一短入口 `docs/LEGADO-CORE-QUICK-START.md`，明确每次会话的最小读取顺序、当前主线、PoC-3 gate、禁止越权事项和唯一下一步。
- `AGENTS.md` 增加强制按需读取规则：不再默认整份加载总清单、第三类 CI 分册或完整审计报告；先看索引，再按当前问题打开相关编号/章节。
- 总清单保留全部历史内容，只增加快速状态摘要与导航；不删除、不重排历史 CI 证据，不改变原始序号。
- 本次仅做文档整理；未改 Kotlin/Java、测试源码、工作流或依赖；未运行 Gradle/测试；未启动/取消 CI；未构建 APK；未开始第二层验收。
- 下一任务仍是第一层 Rhino nested evaluation 测试缺口，不得因为清单整理而提前进行 nested AJAX 生产接线。


## 2026-12-09 Rhino nested evaluation 第一层测试扩展

- 按新快速入口读取总规则、当前状态、第三类索引和 0690 记录；当前代码基线为文档整理提交 `2a9fd13f492e8caaac84e5b0631946cf6d4b4d43`。
- 在 `RhinoNestedEvaluationContextTest` 新增三项测试源码：同一活动 scope 中的顶层 `let` 词法绑定读写；其他线程调用 nested eval 时 fail-closed；外层 Rhino 执行期间父 Job 取消必须以 `CancellationException` 传播。
- 这是测试源码扩展，不代表行为已通过。尚未执行 Gradle 编译/测试；未启动/取消 CI；未改工作流、生产 Rhino 代码、nested AJAX 接线、书源文件或 APK。
- 尚未证明应用层不会二次获取 `sourceLocks[source.id]`；PoC-3 仍 NOT APPROVED。下一步先审查新测试与引擎语义，再补齐六项 §21.6 gate。


## 2026-12-09 Rhino nested gate 源码复核（未改代码）

- 按快速入口重新读取 AGENTS、快速入口、总清单摘要、第三类索引与 0690 条目；当前检查基线 `58132235794c76689157161367b6012f909ae791`。
- 复核 `RhinoNestedEvaluationContextTest` 与 `RhinoScriptEngine.evalNested`：测试源码包含词法绑定、跨线程拒绝、父协程取消传播；测试尚未编译/执行。
- 明确应用层 Mutex 缺口：`RhinoSourceScriptRuntime.evaluate` 在外层持有 `sourceLocks[source.id]`；当前 nested test 没有构造 runtime，也没有证明不会二次获取同一 Mutex。
- 按 §21.6 精确名称搜索，未找到 `LegadoNestedAjaxOptionParityTest`、`LegadoRhinoHostTypedErrorTest`、`SourceRequestPolicyParityTest` 的独立实现；§21.5 的 Java helper ABI 也尚无冻结 manifest/反射 gate。不能将审计表格当作测试已存在。
- 本轮只做源码/文档审查，没有修改代码或生产行为；没有运行 Gradle、没有触发/取消 CI、没有改工作流、没有构建 APK、没有开始第二层验收。
- 下一步：根据实际注入到 Rhino scope 的 `java/source/cache/cookie` 对象及 HTTP/URL wrapper，冻结 §21.5 public helper ABI manifest，并新增 `LegadoJavaHelperAbiInventoryTest`；在完成完整签名清单前，不提交不完整的半套 manifest。


## 2026-12-09 Java helper ABI manifest/test source slice

- Re-read mandatory project instructions and current main docs before work. Main base: `bf68718cf72fffccffdff89b6db146e34dca635d`.
- Added `app/src/test/resources/legado-java-helper-abi.txt`, a frozen exact JVM-signature inventory for the four scope-injected helper classes (`java`, `source`, `cache`, `cookie`) and the HTTP/raw/URL/crypto/selector wrappers returned to scripts.
- Added `LegadoJavaHelperAbiInventoryTest`, which reflects declared public non-static instance methods, filters synthetic/bridge methods, canonicalizes ordered JVM parameter and return types, and compares the sorted set with the resource manifest.
- This is authored source only. No Gradle compile/test was run; no CI was triggered. The manifest may need correction if Kotlin/JVM emitted signatures differ from the source-level inventory; the test is specifically intended to detect that. Do not claim ABI gate passed.
- No production helper, runtime wiring, workflow, source corpus, APK or original app data was changed. PoC-3 remains NOT APPROVED.

- ABI manifest review correction: `LegadoSourceElementList` extends `java.util.AbstractList`; its inherited public Collection/List/Iterable methods are also reachable through the returned wrapper. The reflection test now uses `Class.methods`, excludes only `Object`-declared methods plus synthetic/bridge/static methods, and the manifest includes the inherited Java 21 List/Collection/Iterable surface. Still unexecuted.

- ABI manifest final static review: normalized the inherited `Iterable.forEach` signature to the exposed `LegadoSourceElementList` owner used by the reflection test. Full exact manifest equality remains unverified until Gradle executes.


## 2026-12-09 Legado request retry policy correction

- `LegadoUrlResolver` previously defaulted URL option `retry` to 1 and had a regression test asserting that behavior. The Legado `UrlOption.retry` contract defaults to 0; see the source-rule reference. (The reference is descriptive support, not a substitute for the pinned upstream source diff.)
- Changed resolver default to 0 and updated the regression test. Updated `BadcatReadingEngineFactory` Java helper request closures to preserve the retry count returned by `SourceRequestFactory`, rather than forcing one retry or capping explicit retry values.
- Added `SourceRequestPolicyParityTest` for factory-level default GET/retry=0, explicit method/timeout/redirect/retry propagation, and transient response retry boundaries. It does not yet prove complete parity of both Android composition roots; that remains an open gate.
- Source/test changes are authored only. No Gradle test or CI run. No workflow change, no APK build, no nested AJAX wiring. PoC-3 remains NOT APPROVED.


### 2026-12-09 Legado java.ajax composition-root 请求策略对齐（源码修改，未执行）

- 开始前读取 `AGENTS.md`、快速入口、总清单快速摘要、第三类索引、0691–0692 和 PoC-3 审计 §21.4–§24。main 起始 HEAD：`a142f3f6ba67f925434380e7016cd2bd1865d666`。
- 发现 `BadcatReadingEngineFactory` 的 `sourceAjax` 在 `SourceRequestFactory.create(source, resolved)` 后，仍把 timeout 强制设为默认 15,000ms 并截断到 30,000ms；而 `BadcatSourceHttpGatewayFactory` 保留 resolver 的 timeout/followRedirects/retry 原值。两根对同一 URL option 输入的 request 不一致。
- 移除 reading root 的 java.ajax timeout 覆盖；现在两个根对 java.ajax 都直接使用同一 `LegadoUrlResolver` 与 `SourceRequestFactory` 请求契约。显式 timeout 不再被 30 秒截断；缺省 timeout 保持 null，由 transport policy 决定。
- 扩展 `BadcatSourceHttpGatewayFactoryTest`：默认请求断言 GET/retry=0/timeout=null/followRedirects=null；显式请求断言 POST、body、header、timeout=7200、followRedirects=false、retry=4 原样透传。
- **验证边界：** 仅源码修改和测试源码；未运行 Gradle 编译/测试。新增测试覆盖 gateway root；reading root 尚无独立可注入的 JVM integration seam，因此两根完整 parity 仍待实际同输入测试，不标记 gate 通过。
- 未触发/取消 CI、未改工作流、未构建 APK、未进行真机或真实书源验收；固定书源 JSON、原 APK/数据未改。PoC-3 仍 NOT APPROVED。
- 第三类纳入序号登记为 0693；下一步抽出可注入的 app-level request adapter，再补齐两根同输入同请求的集成测试。


## 2026-12-09 java.ajax 共享请求适配器（第三类 0694）

- 开始前读取当前 main 的 `AGENTS.md`、快速入口、总清单快速状态摘要与最新记录、第三类索引、0691–0693 和 PoC-3 审计 §21.4–§24。起始 HEAD：`7d1ba8c1cc55e5508dee08a13f9526801883d4ba`。
- 新增 `LegadoJavaAjaxRequestAdapter`，将 URL option 解析、`SourceRequestFactory` 请求构造、HTTP 2xx 状态检查、8 MiB 响应字符上限集中到一个实现。reading root 与 gateway root 均通过该 adapter 执行 `java.ajax`；reading root 传入 durable login-session request client，gateway root 传入其 client。
- 发现并统一了此前遗漏的响应策略差异：reading root 会拒绝非 2xx 与超限 body，gateway root 原先直接返回 body。现在两根共享相同拒绝语义。
- 新增四项测试源码：默认请求选项、显式 method/body/header/timeout/redirect/retry 透传、非 2xx 拒绝、超限 body 拒绝。
- **验证状态：** 尚未运行 Gradle 编译或测试；adapter 和测试均为源码级变更，不能标记 gate 通过。共享实现统一了请求/响应策略，但两个 client 的登录态/Cookie 包装不同，仍需单独验证其预期差异。
- 未启动/取消 CI、未修改工作流、未构建 APK、未接入 nested ajax、未进行真实书源或真机验收。PoC-3 仍 NOT APPROVED。
- 第三类纳入序号 0694。下一步仅做窄范围本地 Gradle 验证，不启动 GitHub Actions。


## 2026-12-09 Rhino typed host error envelope（第三类 0695）

- 起始 main HEAD：`0a94f121d6d77789f68214e42ea430fc9117d17c`；开始前读取必读清单与 PoC-3 §21.4–§24。
- 修复 0694 adapter 的错误分类缺陷：resolver/request/transport 的 `EngineResult.Failure` 不再变成泛化 IllegalArgumentException/IllegalStateException，而包装为 `RhinoHostFailure` 并保留原 code/message/cause；HTTP 非 2xx 为 NETWORK，响应超过 8 MiB 字符上限为 UNSUPPORTED_RULE。
- runtime 在 generic script error 分类前遍历 cause chain 恢复 Rhino 包装的 typed host failure；CancellationException 仍优先恢复并传播。
- 测试源码覆盖 transport NETWORK 与原始 cause、HTTP 503 NETWORK、超限 UNSUPPORTED_RULE，以及通过 Rhino java.ajax 包装后恢复 NETWORK/cause。
- **验证状态：** 未运行 Gradle 编译/测试；当前会话没有仓库本地构建工作区，未以 CI 代替；未触发/取消 Actions。代码和测试仍 unverified。
- 未改工作流、未构建 APK、未接入 nested AJAX、未进行真机/真实书源验收。PoC-3 仍 NOT APPROVED。
- 第三类纳入序号 0695；下一步在可用的本地仓库工作区运行窄范围测试。


## 2026-12-09 Rhino typed host error gate coverage（第三类 0696）

- 起始 main HEAD：`1717259df3fcc9cd2fe2f3aa6432cbc32825deab`。
- 扩展 Rhino runtime 测试源码：`java.ajax` 经 Rhino wrapper 后保留 INVALID_SOURCE、UNSUPPORTED_RULE、RULE_TIMEOUT；父取消异常经 Rhino wrapper 后仍作为 CancellationException 传播。
- 0695 的 NETWORK + 原始 cause 测试继续保留。
- **验证状态：** 测试源码未编译/执行；无 Gradle、无 CI。当前会话无仓库本地 Gradle 工作区。
- PoC-3 NOT APPROVED；不接 nested AJAX，不做第二层验收，不打 APK。
- 第三类纳入序号 0696；下一步仅为本地窄范围 Gradle 验证。


## 2026-12-09 第三类 0697 更新

- 修正 RhinoSourceScriptRuntime 的 cancellation cause precedence：先检查当前 evaluation Job；父 Job 已取消时优先传播父取消；父 Job 仍活动时，cause chain 中的嵌套 TimeoutCancellationException 映射为 RULE_TIMEOUT。
- 新增两项 Rhino host wrapper 回归测试源码，分别覆盖嵌套 host timeout 和 parent Job cancellation 优先级。
- 静态检查代码与文档差异；未运行 Gradle/测试，未使用服务器，未启动/取消 Actions，未修改工作流，未构建 APK。PoC-3 仍 NOT APPROVED。


## 2026-12-09 第三类 0698 更新

- 源码审查确认：`LegadoUrlResolver` 已解析 URL option `js`/`bodyJs`，但 `LegadoJavaAjaxRequestAdapter` 未执行或拒绝这两个字段，`SourceRequestFactory` 只消费静态 HTTP 请求字段，造成脚本选项被静默忽略。
- 对 `java.ajax` adapter 增加 fail-closed：nested evaluator 未批准/接线时，`js` 或 `bodyJs` 返回 typed `UNSUPPORTED_RULE`，不发起请求；新增测试源码断言两个选项均 request count=0。普通 `SourceHttpGateway` 的 URL js/bodyJs 路径已有单独处理，不能替代 nested java.ajax gate。
- 仅源码静态检查；未运行 Gradle/测试，未使用服务器，未启动/取消 Actions，未修改工作流，未构建 APK。PoC-3 NOT APPROVED。


## 2026-12-09 第三类 0699：Gate #1 应用层嵌套执行架构审查

- 起始 main HEAD：`dd06c9d736e04faa251ebbceedf4b23f8ba73733`；开始前重读总必读清单、快速入口、第三类索引、0694–0698 与 PoC-3 §21.4–§24。
- 源码调用链确认：`RhinoSafeSourceJavaExtensions.ajaxRequest` 作为同步 host callback 在 Rhino 线程执行；当前 callback 内调用 `RhinoSyncHttpBridge.execute` 后，才将 suspend transport 派发至 IO。`RhinoScriptEngine.evalNested` 可在当前活动 Context/执行闸门下复用传入 scope，且不申请 source Mutex。
- 明确正确设计：同步 callback 捕获当前 scope；URL-js 在原 Rhino 线程执行；IO bridge 仅执行纯 HTTP transport；bodyJs 在 response 返回 Rhino 线程后执行。adapter 必须拆分同步准备与 suspend transport；不得从 nested callback 调用 `runtime.evaluate()`。
- Gate #1 真实测试要求：构造 `RhinoSourceScriptRuntime` 并从 JS 调用 `java.ajax`，覆盖同线程/Context/scope、lexical/global state 读写、外层继续执行、source Mutex 不二次获取（带超时）及 URL-js-before-transport。
- **本轮仅架构审查，没有修改生产代码或新增测试。** 未运行 Gradle/单测，未启动/取消 Actions，未改 workflow，未使用服务器，未构建 APK。0698 fail-closed 保持；PoC-3 NOT APPROVED。
- 第三类纳入序号 0699；第四册 0601–0699，共 99 条，剩余 101 条。下一步唯一主线：实现上述可注入的分阶段 adapter seam，并补真实 runtime-level Gate #1 测试。


## 2026-12-09 第三类 0700：应用层 Rhino nested-eval seam 与 Gate #1 测试源码

- 起始 main HEAD：`a9bd2cf46d6a00ca1e122bb953e6562086fab68a`。
- `RhinoSourceScriptRuntime` 增加可选 `sourceAjaxHostCall` 同步 seam，向 callback 提供绑定当前 `scope` 的 `RhinoScriptEngine.evalNested` evaluator；增加 `onSourceEvaluationLockRequested` 观测点。没有注入 seam 时，默认生产路径保持原样，仍经 `RhinoSyncHttpBridge` 执行原 `sourceAjax`。
- 新增测试源码：通过真实 runtime 执行 `java.ajax('/nested')`，检查 callback 参数、active Rhino Context/线程保持、外层 lexical `let` 读写、source evaluation lock 请求次数为 1。
- 该 seam 未接入两个 production composition roots，不实现 URL-js/bodyJs transport；0698 fail-closed 保持。未执行 Gradle/单测，Gate #1 仍未通过。未启动 Actions、未用服务器、未改 workflow、未构建 APK。PoC-3 NOT APPROVED。


## 2026-12-09 第三类 0701：java.ajax adapter 三阶段拆分与时序契约源码

- 起始 main HEAD：`13b64480136cb92f6d1f6d884302f05f857f4e2f`。
- `LegadoJavaAjaxRequestAdapter` 拆为同步 `prepare`、suspend `executeTransport`、同步 `complete`。URL-js 在 prepare 中执行并改写请求 URL；transport 阶段仅发请求、校验 HTTP 状态及响应上限；bodyJs 在 complete 阶段处理响应体。旧 `execute()` 不提供 evaluator，继续 fail-closed。
- 新增契约测试源码：URL-js-before-transport；bodyJs-after-response；URL-js 异常时 0 请求；bodyJs 异常时恰好 1 请求；原有未支持脚本选项 0 请求测试保留。
- 这些测试只覆盖 adapter 阶段和请求计数，不证明真实 Rhino scope/Context/thread 集成，不代表 §21.6 Gate #2 通过。生产 composition roots 未接入 evaluator。
- 未运行 Gradle/单测、未启动 Actions、未使用服务器、未改 workflow、未构建 APK。PoC-3 NOT APPROVED。


## 2026-12-10 第三类 0702：nested java.ajax 应用层三阶段集成测试源码

- 起始代码 HEAD：`2737d527dcad2d2b5e75957f9c0de75cf26ebfd7`；固定 Legado 上游 SHA 不变。
- `RhinoSourceScriptRuntime` 的可选测试 seam 现在同时提供 `evaluateNested(script,result)` 与经 `RhinoSyncHttpBridge` 的 suspend transport callback；同一活动 `ScriptBindings` 中临时注入 result，并在 finally 精确恢复原有 own property。
- 发现并收紧线程上下文：runtime 原先将完整 coroutineContext 传给 `RhinoSyncHttpBridge`，其 IO scope 会继承 `RhinoContextElement`。现在只把当前 evaluation Job 交给 bridge，保留父取消/timeout 链接，不把 Rhino Context 绑定到 transport worker。
- 新增 `nestedAjaxAdapterStagesReuseActiveRhinoScopeAndBridgeOnlyTransport`，静态源码断言覆盖 URL-js、单次内存 HTTP、bodyJs 顺序，URL 改写、response result、lexical 变量、外层 result 恢复、nested 两阶段同一 thread/Context、transport worker 无 Rhino Context、source Mutex 仅请求一次。0701 adapter tests 已覆盖 URL-js 失败零请求和 bodyJs 失败一次请求。
- **验证：BLOCKED / NOT RUN。** 当前唯一 `.github/workflows/android-build.yml` 包含 APK assemble 与 best-effort live-source probes；没有独立 Layer-1-only workflow。为遵守第一层封闭范围，未触发该 workflow；本轮无本地 Gradle 工作区，未运行 Gradle/CI/APK/设备/真实书源。
- production composition roots 未设置 `sourceAjaxHostCall`，生产 nested AJAX 仍未启用；PoC-3 NOT APPROVED，Gate #1/#2 尚未通过（需要实际执行），Gate #3–#6 也尚未执行。


- **0702 回归补充：** success fixture 分离 URL-js/bodyJs evaluator，遵循上游 URL-js null 返回时保留原 URL、bodyJs nullable `toString()` 的区别；新增 bodyJs 抛错后只发送一次 HTTP，并在下一次同 source evaluate 中验证 outer `result` 与 lexical 状态恢复。测试仍未执行，不能记为通过。


### 2026-12-10 第三类 0703：nested AJAX binding parity 静态审计

固定上游 `AnalyzeUrl.evalJS(jsStr, result)` 的实现是每次新建 `ScriptBindings`，填入阶段 result 与 Java/source 等 host bindings，再 chain 到 source jsLib shared scope 或 crypto fallback；不是在调用者持久 lexical scope 上覆盖 result。发现 0702 的同 scope 注入只验证普通 `var result`，对 `let/const result` 不充分；现有 nested fixture 还要求 nested JS 读写外层 lexical `let`，与上游 scope 边界未对齐。已在审计 §24.10 登记 0703 后续：建立 per-stage child bindings、source shared-state 连接与隔离测试。仅静态对比，未执行测试/Gradle/CI；未修改 workflow、未打 APK、未做设备或真实书源测试。PoC-3 仍 NOT APPROVED。


### 2026-12-10 Actions 触发异常补记

0703 文档提交意外触发 Android debug workflow Run #5362（ID `48439854707`）。检查 job steps 确认该运行除第一层测试外还会组装 APK 并执行 live-source probes，因此不计作第一层专用验证；后续文档提交使用 `[skip ci]` 避免重复触发。Run 地址：https://github.com/xkszds/badcat-legado-client/actions/runs/48439854707。


## 2026-12-10 第三类 0704：nested AJAX child binding parity（源码实现，未验证）

- 开始前回读总必读清单、快速入口、第三类索引、第四册 0703/0704 上下文，以及 PoC-3 审计 §21.4–§21.6、§24.8–§24.11；起始 main HEAD：3d0f8f6c6bce6075400e687f84816439462320a8。
- 按 pinned upstream AnalyzeUrl.evalJS(jsStr, result) 作用域拓扑，新增 source-specific nested shared scope，初始化 restricted crypto compatibility shim 与 jsLib。它先于 source persistent rule scope 创建，确保 source shared-global object 的 prototype 包含 jsLib。
- source persistent rule scope 改为 chainTo nested shared scope + source shared-global handle；jsLib 不再重复安装在 rule scope，mainJs 仍在 rule scope 初始化。源配置变化与 clearSourceState 同时清理 nested shared scope/hash。
- 每次 nested URL-js/bodyJs 新建 child ScriptBindings，链到 source nested shared scope + 同一 source shared-global handle；只复制安全 host bindings 与当前请求注入 bindings，独立设置 baseUrl/result；不访问 caller lexical VarScope 和普通 rule-scope var。
- 更新应用层测试源码：var/let/const result shadowing、caller lexical isolation、child local declaration、jsLib helper、shared globalThis、URL/body 两阶段同名 let local、单次 source Mutex 与 IO worker 无 Rhino Context。
- 验证：未运行 Gradle 编译/测试；没有安全的 Layer-1-only GitHub workflow，未启动 broad Android workflow；未改 workflow/branch、未使用服务器、未构建 APK、未做设备或真实书源验证。生产 composition roots 仍未接 nested evaluator。PoC-3 NOT APPROVED。
- 风险：Badcat source shared-global key 仍是 badcat-source:$source.id，不是上游完整 BaseSource key 公式；mainJs 只在 persistent rule scope 初始化。需在实际测试和后续上游对照中确认。
- 第三类纳入序号 0704；第四册 0601–0704，共 104 条，剩余 96 条。


- 0704 review correction: the nested jsLib hash itself now participates in source-scope invalidation. This handles an initially empty jsLib becoming non-empty, where the legacy non-null-only hash guard would otherwise leave the persistent rule scope chained to an old shared parent. Added regression test source; still unexecuted.


## 2026-12-10 Run #5362 编译失败修复（未验证）

- 复核 Actions Run #5362（ID 48439854707）：contract unit tests、pinned Rhino artifact restore/hash verify、extension source restore 成功；app:compileDebugKotlin 失败，bounded Rhino host tests 尚未真正执行。APK assemble 与所有 live-source probes 均 skipped。
- 修复 BadcatReadingEngineFactory 缺失的 EngineResult import；修复 LegadoJavaAjaxRequestAdapter 对跨模块 resolved.js 属性的非法 smart cast，改用局部 val。
- 本次修复未运行 Gradle/CI；未启动或取消任何 workflow。PoC-3 仍 NOT APPROVED。


- 0704 timeout safety correction: moved nested crypto/jsLib execution into the existing bounded source-evaluation timeout. A partial initializer failure clears source rule/nested scopes, shared-global state and hashes before propagating. Static review only; no Gradle execution.


## 2026-12-10 第三类 0705：nested AJAX parent cancellation transport regression（源码未验证）

- 开始前回读 AGENTS.md、快速入口、总必读摘要与最新记录、第三类索引、第四册 0702–0704、PoC-3 §21.4–§21.6 和 §24.8–§24.11；起始 main HEAD：f86aba6f29e3fe4a6c468ef677a803b173ca70c1。
- 新增 `parentCancellationThroughNestedAjaxBridgeCancelsActiveTransport`：从真实 `RhinoSourceScriptRuntime.evaluate("java.ajax(...)")` 的可选 nested host seam 进入 `RhinoSyncHttpBridge.executeTransport`，让 transport 挂起，再取消 owning parent Job；断言 transport 的 finally 被执行、上层仍收到 CancellationException 而非 RULE_TIMEOUT。
- 该用例把 Gate #3 的 typed host errors / parent cancellation 要求与 Gate #1/#2 的真实 runtime bridge path 连接起来；不接 production roots，不改变 nested java.ajax fail-closed。
- 仅新增测试源码与同步快速入口、总清单、第三类索引/分册、PoC-3 审计。未运行 Gradle/测试/CI；未启动/取消 workflow；未使用服务器、未构建 APK、未进行真机/真实书源验收。Gate #3 未验证，六 gate 均未通过，PoC-3 NOT APPROVED。
- 第三类纳入序号 0705；第四册范围 0601–0705，共 105 条，剩余 95 条。

- 0706 对齐固定上游 HTTP method fallback：仅 POST/HEAD 特殊处理，其余值回退 GET；新增 resolver/request-policy 和 adapter-instance request equality 测试源码。Gate #4 仍未直接实例化 Android factories，且所有测试未执行。

## 2026-12-10 第三类 0706：Legado HTTP method fallback parity（源码未验证）

- 开始前回读 AGENTS、快速入口、总清单摘要/最新记录、第三类索引、第四册 0702–0705 与 PoC-3 §21.5–§21.6、§24.12；起始 main HEAD：cbe1f48ff7a1bec6336bb23032a4bc46d3f7ac3d。
- 对照固定上游 AnalyzeUrl 的 method 分派，修正 resolver：仅 POST/HEAD 特殊映射，其余值（含 PUT/PATCH/PROPPATCH/REPORT/DELETE/OPTIONS/未知值）回退 GET；更新 resolver 与 SourceRequestPolicyParityTest 覆盖。
- 新增 app adapter-instance parity 测试：模拟 reading root durable-session client wrapper 与 gateway root 注入 client，两套独立 adapter 在同一 source/options 下必须产出完全相同 SourceHttpRequest。该测试验证共享 adapter 的请求构造，不冒充直接实例化 Android factories；Gate #4 仍部分缺口。
- 未运行 Gradle/单测/CI；未启动/取消 workflow、未改 workflow、未使用服务器、未打 APK、未做设备/真实书源验证。PoC-3 NOT APPROVED。
- 第三类纳入序号 0706；第四册 0601–0706，共 106 条，剩余 94 条。

- 0707 对齐上游 HTTP retry/timeout：默认 connect/read/write/call=15s/60s/15s/60s；URL timeout 仅覆盖 read，call=max(60s,2×read)；显式 retry 只针对非 2xx/非 3xx 完成响应，不再由包装层重试 IOException。HTTPS downgrade 阻断仍为明确安全差异。测试源码未执行。

## 2026-12-10 第三类 0707：AnalyzeUrl retry/timeout policy parity（源码未验证）

- 起始 main HEAD：928916d19ce6a3c07c6d53329047d781b04f4e9a；对照固定上游 HttpHelper/newCallResponse，修正 OkHttp defaults 为 connect 15s/read 60s/write 15s/call 60s；URL option timeout 只改变 read timeout，derived call=max(60s,2×read)，上限 Int.MAX_VALUE。
- 移除 BadcatReadingEngineFactory 的 java.get/java.request 隐式 15s timeout 与 forced followRedirects=true；保留 transport 默认值和显式 source option。
- retry 只对完成的非 2xx、非 3xx 响应执行；response body 已消费并关闭后再重试；移除额外的 application-level IOException retry。OkHttp 自身 retryOnConnectionFailure 仍启用。HTTPS downgrade 阻断继续作为显式安全差异。
- 更新 OkHttp 与 SourceRequestPolicyParity 测试源码。未运行 Gradle/测试/CI；未改 workflow、未构建 APK、未做设备/真实书源验收。Gate #4 未验证，PoC-3 NOT APPROVED。
- 第三类纳入序号 0707；第四册 0601–0707，共 107 条，剩余 93 条。


## 2026-12-10 用户确认的大规模 Legado 核心补齐顺序

## User-defined large-scale Legado completion order (authoritative)

The user explicitly set this sequence; it overrides any older suggested ordering that puts UI reconstruction or vertical-slice integration first. Complete each phase with upstream-version-pinned contracts, fixtures, regression tests and evidence before advancing; do not claim completion from source presence or compilation alone.

1. Official upstream models and lossless serialization: reproduce pinned upstream data models, defaults, nullable/unknown fields, enum/union behavior, nested objects, and import/export round-trip without dropping or rewriting source data.
2. Full AnalyzeRule / AnalyzeUrl execution: implement upstream rule dispatch and semantics, selector engines, collection/scalar behavior, variables, URL construction/options, scripts and rule replacement.
3. Rhino extension APIs, BaseSource and JS lifecycle: complete Java helper ABI and extension APIs, BaseSource-compatible source context, jsLib/mainJs, nested scopes, source isolation, lifecycle, cancellation and bounded execution.
4. Unified search, detail, TOC and chapter-content execution chain: connect the same source/runtime/request context through search -> detail -> TOC -> content, including pagination and stage-specific errors.
5. Batch chapter content, cache tokens and persistence: implement batch loading, cache identity/token semantics, invalidation, durable state, recovery and bounded storage.
6. Only after the core phases: Badcat UI integration and complete acceptance. Preserve the existing UI; UI integration must not be used to mask incomplete engine semantics.

Do not reorder these phases for convenience. The first five are engine/core completion; the sixth is the final integration and acceptance phase. Existing CI authorization boundaries remain unchanged: do not start/cancel CI, modify workflows, build APKs, or enter the separate second-layer eight-category acceptance without explicit authorization.


- 本次仅同步持久要求和任务入口文档；未修改运行时代码，未启动/取消 CI，未修改 workflow，未构建 APK，未进行第二层八大类验收。
- 下一项唯一主线：第一阶段——官方上游模型与无损序列化。先建立上游模型清单、字段/默认值/nullable/未知字段差异矩阵，再补齐 JSON round-trip 与导入导出契约测试；测试未运行前状态保持待验证。


## 2026-12-10 第一阶段开始：官方模型与无损序列化（源码未验证）

- 对照固定上游 BookSource.kt：扩展本地 LegadoBookSource typed projection，补齐此前未显式投影的元数据、时间/权重、发现筛选、Review 规则与事件/自定义按钮字段；保留 enabledCookieJar nullable 语义。
- ruleReview 加入 JSON object / legacy JSON-string rule object 验证及 typed JSON 映射；原始 rawJson 继续承担未知字段无损往返，测试断言导出 JSON 结构与输入一致，并检查 engine projection 保留原始文档。
- 新增测试源码：projectsAllPinnedBookSourceMetadataAndReviewRuleWithoutDroppingRawFields。未运行 Gradle/测试/CI；未改 workflow、未构建 APK、未进行 UI 或第二层验收。
- 当前阶段仍未完成：Book、BookChapter、SearchBook、ReadConfig 和全部 rule entity 的字段/默认值/nullable/序列化差异矩阵待建立。下一步继续第一阶段，不进入第二阶段。


## 2026-12-10 第一阶段扩展：Book / BookChapter / SearchBook / ReadConfig 模型投影（源码未验证）

- 固定上游版本：LegadoTeam/legado revision `330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 已直接读取该 revision 的 `BookSource.kt`、`Book.kt`、`BookChapter.kt`、`SearchBook.kt` 及六个 rule entity 文件（ExploreRule/SearchRule/BookInfoRule/TocRule/ContentRule/ReviewRule），并逐字段对照本地投影。
- 新增 `LegadoBook`、`LegadoBookChapter`、`LegadoSearchBook`、`LegadoReadConfig`、`LegadoParagraphAnchor` typed projection；覆盖上游实体构造属性、默认值、nullable 字段及嵌套 ReadConfig/ParagraphAnchor。Book/Chapter/SearchBook 的 runtime-only HTML、lazy map、folder/cache/Room/Parcelable 行为不纳入 JSON model。
- 新增 `LegadoUpstreamModelJson` 解码入口，LocalDate 采用 ISO-8601 字符串适配；原始 JSON 通过 transient rawJson 保留，`encodeLossless` 在原始文档存在时直接返回原文，避免未知顶层/嵌套字段和显式 null 因 typed projection 被丢弃。
- 新增契约 fixture 源码覆盖 Book + ReadConfig + ParagraphAnchor、BookChapter nullable start/end/fragment、SearchBook 默认 chapterWordCount、六类规则字段及未知嵌套属性。
- 当前状态：仅源码变更，尚未运行 Gradle 编译或测试；不代表 Gson/Room/Parcelable 全部语义等价，也不代表第一阶段完成。未启动/取消 CI，未修改 workflow，未构建 APK，未进入第二层验收。
- 下一步仍在第一阶段：统一各实体的导入/导出入口，逐项校验 Gson converter 的旧格式兼容、默认值/null/畸形字段行为和序列化往返，再补齐对应测试证据。


## 2026-12-10 第一阶段追加：类型校验与集合导入导出（源码未验证）

- 对 BookSource、Book、BookChapter、SearchBook、ReadConfig 的已知 JSON 字段增加字符串/整数/长整数/小数/布尔/对象/数组类型校验；嵌套 ReadConfig 与 ParagraphAnchor 也校验结构，拒绝 Gson 静默强制转换的错误输入。
- 新增 Book、BookChapter、SearchBook 单对象/数组解码与数组导出函数；每个实体的原始 JSON 继续作为无损载体，集合导出保留每条记录的未知字段。
- 新增畸形字段类型拒绝、数组/单对象导入和未知嵌套字段回导 fixtures。
- 状态仍为源码待验证：未执行 Gradle 编译/单测；未主动启动/取消 CI，未修改 workflow，未构建 APK。第一阶段仍未完成，后续需核对真实上游 converter/import/export 细节和默认值边界。


## 2026-12-10 第一阶段追加：六类规则对象字段类型约束（源码未验证）

- 对固定上游 ExploreRule、SearchRule、BookInfoRule、TocRule、ContentRule、ReviewRule 的全部已知字符串字段增加类型校验；ContentRule.maxBatchSize 增加整数校验，ReviewRule.enabled 增加布尔校验。object 和 legacy JSON-string 两种规则格式均在解析后走同一校验。
- 新增六类规则实体各自错误类型的拒绝测试源码；未知字段不参与 typed 校验，仍由 BookSource rawJson 保留。
- 未运行 Gradle/测试/CI；第一阶段继续进行中。


## 2026-12-10 第一阶段追加：非空属性、nullable 与默认值矩阵（源码未验证）

- 已按固定上游 Kotlin 构造签名补充显式 null 边界：非空属性显式 null 拒绝，字段缺失仍应用上游构造默认值；可空属性允许显式 null。覆盖 Book、BookChapter、SearchBook、ReadConfig、BookSource 与 ReviewRule.enabled。
- 新增默认值测试源码：Book origin/type/canUpdate/group/时间、BookChapter 标志/index、SearchBook type/chapterWordCount/respondTime、ReadConfig 默认设置；另测非空与可空字段对照。
- 所有新增测试均未运行。第一阶段仍不能标记完成，仍需实测上游 Gson/Room converter 及真实导入导出行为。


## 2026-12-10 第一阶段追加：固定上游 Gson 转换器与书源导入包装（源码未验证）

- 固定版本 GsonExtensions.kt 核对确认：上游 INITIAL_GSON 的 StringJsonDeserializer 接受 primitive、把 object/array 保存为 JSON 字符串；IntJsonDeserializer 对数值执行 Number.toInt()，其他值返回 null；LocalDateTypeAdapter 同时接受 ISO 日期字符串与旧 {year,month,day} 对象，非法日期回退 null。六类规则各自接受 JSON object 或 JSON-string，并对其他 JSON 形态返回 null。
- 将模型层解码器改为上述 pinned Gson 语义；保留 rawJson 以便未知字段/null/原始 wire 数据导出。移除先前过度严格、与上游 Gson 不一致的类型/非空拒绝逻辑。应用导入安全 codec 的输入大小/深度/重复 URL 限制仍独立保留。
- 新增 sourceUrls 包装导入模型与 allowSourceUrls 控制，按上游导入逻辑拒绝 null/空 URL；增加 BookSource 数组无损导出和 LocalDate 旧对象/Gson coercion 测试源码。
- 发现并修复此前模型测试源码缺少 JsonParser import 的编译问题（仅静态修正，未实际编译）。
- 当前仍未运行 Gradle/单测/CI；未修改 workflow，未主动启动/取消 CI，未构建 APK。第一阶段继续进行中。


## 2026-12-10 第一阶段追加：BookSource codec 接入上游模型转换器（源码未验证）

- 将实际使用的 LegadoBookSourceCodec.decodeObject 接入 LegadoUpstreamBookSource 与 pinned Gson adapters，不再维护一套与上游不同的字符串/整数/规则对象 coercion；仍保留 5 MiB、64 层、来源数/字段数、重复 source URL 等本地安全限制。
- 字段映射覆盖上游 BookSource 元数据、登录脚本、发现/搜索 URL、六类规则、事件/自定义按钮；原始 source JSON 保留未知字段、显式 null 和规则原始 wire 值。
- 新增 codec 层数值/对象转字符串、整数 Number.toInt、ContentRule.maxBatchSize、规则数组回退 null、非法 legacy JSON-string 抛错 fixtures；修正模型层测试为“模型默认值可解码、实际导入边界要求 bookSourceUrl”。
- 之前追加的“模型层严格拒绝错误类型/非空 null”策略已由 pinned Gson parity 取代，不再作为当前模型契约；历史记录保留。应用安全输入边界与上游转换行为分离。
- 未运行 Gradle/单测/CI；未启动/取消 workflow、未改 workflow、未构建 APK。第一阶段仍未完成。


- 0708 codec 规则 JSON 进一步对齐：先按固定上游 Gson 解析规则对象，再把已知 typed 字段规范化回运行时 JSON，同时合并未知嵌套字段；source rawJson 仍保留原始规则 wire 结构。测试未执行。


- 0708 codec null safety补充：原始 JSON 保留显式 null；本地非空投影字段在 Gson 反射产生 null 时安全回落到上游构造默认值，bookSourceUrl 仍是导入必需项。尚未运行测试。


## 2026-12-10 第一阶段追加：变更感知的递归无损序列化（源码未验证）

- 将 encodeLossless 从“只返回 rawJson”改为基于原始模型与当前 typed projection 的字段差异合并：仅覆盖已修改的已知字段，保留未知字段、未变更字段、显式 null 和原始 wire 值。
- 对 app.badcat.engine 包内嵌套模型递归合并，覆盖 Book.readConfig 与 ParagraphAnchor；列表/标量在字段发生变化时按 pinned Gson 输出替换。主动将字段置 null 时移除 JSON 字段，遵循上游默认不 serializeNulls 的行为。
- ReadConfig 增加 transient rawJson 和 encodeReadConfigLossless 独立入口；新增 Book 与 ReadConfig 字段变更、未知嵌套字段、显式 null 保留测试源码。
- 未运行 Gradle/单测/CI；未启动/取消 workflow、未改 workflow、未构建 APK。第一阶段仍未完成。


## 2026-12-10 第一阶段追加：BookSource typed 修改回写与 LocalDate 序列化（源码未验证）

- 修复 BookSource 导出只读 `rawJson` 的问题：`LegadoBookSourceCodec.encode` 现在从 typed projection 生成 pinned `LegadoUpstreamBookSource`，将变更字段合并回原始 JSON；未知字段、未变更字段、显式 null 保留。`toEngineSource().rawJson` 复用相同导出路径。
- `encodeLossless` 的嵌套递归合并扩展到 legacy JSON-string rule 节点：变更规则字段时保留未知规则字段，并维持原始 JSON object / JSON-string 的 wire 形态。
- LocalDate 适配器补齐序列化：修改/新建 ReadConfig 将日期写成上游 ISO-8601 字符串，同时保留旧 `{year,month,day}` 输入读取。
- 新增对应模型/codec 契约测试源码；未运行 Gradle/单测/CI，不能宣称通过。第一阶段仍在进行中。

- 固定上游 `BookSourceImport.kt` 明确只校验 `bookSourceUrl`，不要求 `bookSourceName`；已将 codec 回归预期改为缺失名称可导入且不擅自补写 wire 字段。未执行。

- 本轮（0710）补齐 BookSource typed projection 回写、legacy rule JSON-string 递归合并、LocalDate 双向序列化，并按上游修正 bookSourceName 可选导入；仍是源码待验证。CI 查询无运行记录，未触发/取消工作流。

- 0711 新增 Book/BookChapter/SearchBook 数组级变更导出、ReadConfig 列表字段、sourceUrls String coercion 与未知类型位掩码 fixtures；全部未运行，第一阶段仍待验证。

- 本轮补充 0711：增加 Book/BookChapter/SearchBook 集合变更导出、ReadConfig 列表字段、sourceUrls coercion、未知类型/位掩码 round-trip fixtures；仍未运行测试。

- 0712 对照固定上游 `Book.Converters.readConfigToString/stringToReadConfig`，补 ReadConfig 列转换器兼容入口及 null、JSON null、畸形 JSON、Int coercion、LocalDate、未知字段修改回写测试源码；未运行。

- 0713 修正 ParagraphAnchor 投影构造签名：上游 chapterUrl、itemId、chapterPosition 均为无默认值参数；不再人为注入空字符串/0 默认值。新增缺字段 Gson 兼容 fixture，未执行。

- 0714 对照 Book.config getter 补充运行时默认：Book.readConfig 为 null 时 effective config 的 useGlobalAudioSkip=true；独立 ReadConfig 默认仍为 false。新增区分两种默认的 fixture，未执行。

- 0715 新增实体字段清单契约，逐项固定 BookSource、Book、BookChapter、SearchBook、ReadConfig、ParagraphAnchor 的 pinned upstream 属性名；尚未执行。
- 持久化边界复核：固定上游 `BookSource` 与 `Book` 均声明 Room TypeConverters：前者转换六类规则对象，后者转换 `readConfig`；BookChapter/SearchBook 使用 Room 实体列。当前 Badcat app 仅有文件型 BookSourceCatalog，未建立这三类阅读实体的 Legado DB store；不得把 model codec fixtures 描述为真实数据库接线完成。

- 代码复核修正：ReadConfig nullable Int 测试按固定上游 Gson 对 `Int?` 的实际 wrapper adapter 调整为数值输入；`encodeReadConfigColumn(null)` 固定输出 JSON `null`，避免 Kotlin/Java Gson 多重重载对 null 的编译歧义；修正 BookSource 重复 ID 错误消息中的字符串插值转义。以上仅源码静态修正，未运行。


## 2026-12-10 第一阶段追加：pinned Room schema 与实体关系契约（源码未验证）

- 固定上游 revision：`330e606c4d57e08adc056ff8ab7a4132c784da9a`。新增 `LegadoPinnedRoomSchema`，记录四个 Room entity：`book_sources`、`books`、`chapters`、`searchBooks`。
- 锁定主键：BookSource.bookSourceUrl；Book.bookUrl；BookChapter(url, bookUrl)；SearchBook.bookUrl。锁定 Book(name, author) 唯一索引、BookChapter(bookUrl) 与 (bookUrl,index) 索引、SearchBook(bookUrl) 唯一索引与 origin 索引。
- 锁定外键级联：BookChapter.bookUrl → books.bookUrl ON DELETE CASCADE；SearchBook.origin → book_sources.bookSourceUrl ON DELETE CASCADE。
- **修正前序文档边界错误：** 上游并非只有 Book.ReadConfig 声明 TypeConverter。BookSource 同样声明 BookSource.Converters，覆盖 ruleExplore/ruleSearch/ruleBookInfo/ruleToc/ruleContent/ruleReview；Book 声明 Book.Converters，覆盖 readConfig。BookChapter/SearchBook 无独立 converter。
- 新增 4 个 schema contract 测试源码。未运行 Gradle/单测；不代表真实 Room 数据库已接线。当前 app 仍无 Book/BookChapter/SearchBook 的 Room store；不新增伪造的 JSON converter 代替实体列。
- 未启动/取消 CI，未修改 workflow，未构建 APK，未进入第二层八大类验收。第一阶段仍未完成。


## 2026-12-10 第一阶段追加：Room SQL 默认值与模型构造默认值差异契约（源码未验证）

- 固定上游 330e606c4d57e08adc056ff8ab7a4132c784da9a，逐项提取 BookSource/Book/BookChapter/SearchBook 的 @ColumnInfo(defaultValue=...)。新增 schema contract 的 columnDefaults，区分数据库迁移/SQL 默认值与 Kotlin/Gson 模型构造默认值。
- 特别锁定两个容易混淆的差异：BookSource.enabledCookieJar 的 Kotlin 默认值为 true，但 Room SQL default 为 "0"；Book.type 的 Kotlin 默认值为 BookType.text（8），但 Room SQL default 为 "0"。不把 SQL 默认值误用为新对象构造默认值。
- 与既有模型默认值 fixture 配合，锁定 Room SQL default 与 Kotlin/Gson constructor default 的差异；未运行测试或编译。
- 未新增 Room runtime 依赖或伪造数据库接线；当前 app 仍无阅读实体 Room store。未启动/取消 CI，未修改 workflow，未构建 APK，未进入第二层验收。


## 2026-12-10 第一阶段追加：六类规则模型字段清单契约（源码未验证）

- 固定上游 revision 330e606c4d57e08adc056ff8ab7a4132c784da9a，逐一对照 ExploreRule/SearchRule/BookInfoRule/TocRule/ContentRule/ReviewRule 构造器字段。
- 静态字段清单核对结果：六类规则 projection 与上游字段数量分别为 10/11/12/10/13/30，字段名集合完全一致；新增反射契约测试，锁定六类规则字段，防止后续字段遗漏或自创字段。
- 同时复核 Book/BookSource/BookChapter/SearchBook 四个主实体的构造字段集合与 projection 完全一致；该结论来自本轮固定上游静态提取，不等于测试已执行。
- 未运行 Gradle/单测；未启动/取消 CI、未修改 workflow、未构建 APK。第一阶段仍未完成。


## 2026-12-10 第一阶段追加：BookSource 重复 URL 导入/导出上游语义（源码未验证）

- 固定上游 BookSourceImport.kt 允许数组中重复 bookSourceUrl；SourceHelp.insertBookSource 最终调用 BookSourceDao.insert，且 DAO 明确 @Insert(onConflict = REPLACE)。此前 Badcat codec 在 decode 与 encode 两端拒绝重复 URL，与上游行为不一致。
- 修正 LegadoBookSourceCodec：允许重复 source URL 条目并保持导入/导出顺序和每条 rawJson；现有 FileBookSourceCatalog 的 LinkedHashMap 合并在同 ID 时由后项替换前项，与上游 REPLACE 的最后写入效果一致。
- 新增重复 URL 数组双记录 round-trip fixture，覆盖各自不同的未知字段不会混合或丢失；测试未运行。
- 未启动/取消 CI、未修改 workflow、未构建 APK；第一阶段继续进行中。


## 2026-12-10 第一阶段追加：BookSource import helper 与实际 codec 的安全边界一致性（源码未验证）

- 发现 LegadoUpstreamModelJson.decodeBookSourceImport 是独立公开导入入口，之前没有复用实际 LegadoBookSourceCodec 的 5 MiB 与 64 层 JSON 边界，sourceUrls/数组也未限制 2000 条，单来源对象未限制 512 个字段。
- 新增共享 validateImportDocumentBounds，并在 decodeBookSourceImport 入口复用；为数组来源、sourceUrls 列表和单来源对象字段数补齐同一限制。保留上游空 sourceUrls 数组合法、JSON primitive/object 到 String 的 pinned Gson coercion。
- 新增 oversized document、超量 sourceUrls 和超量字段 fixtures；测试未运行。未改 workflow/未启动 CI/未构建 APK。


## 2026-12-10 第一阶段追加：四类 Room entity 全列/SQLite affinity 契约（源码未验证）

- 固定上游 revision 330e606c4d57e08adc056ff8ab7a4132c784da9a，逐个提取 BookSource、Book、BookChapter、SearchBook 的持久化构造属性，补入 LegadoPinnedRoomSchema。
- 每列锁定字段名、SQLite affinity（TEXT/INTEGER/REAL）与 Kotlin nullable 标记；包括 BookSource 六类规则转换列、Book.readConfig 转换列，以及 BookChapter/SearchBook 直接列。
- 新增契约测试，将完整列清单与四个 typed projection 的非 transient 实例字段集合交叉核对；这只证明静态 schema manifest 与当前 projection 一致，不代表已生成/运行 Room 数据库或完成 app 存储接线。
- 当前四类实体列数：BookSource 33、Book 34、BookChapter 17、SearchBook 18；合计 102 列。
- 测试源码未运行，Gradle 未编译；未启动/取消 CI、未修改 workflow、未构建 APK。第一阶段继续进行中。


## 2026-12-10 第一阶段追加：BookSource import wrapper 字段上限与 UTF-8 预检（源码未验证）

- validateImportDocumentBounds 先检查 String 字符数（UTF-8 字节数不会小于 UTF-16 code unit 数），明显超限时不再分配完整 UTF-8 byte array；字符数未超限时仍严格按真实 UTF-8 byte size 判定 5 MiB 上限。
- decodeBookSourceImport 的 sourceUrls wrapper 根对象增加 512 字段限制，避免包装入口绕过单个 BookSource 对象的字段数边界。
- 新增超量 wrapper 字段和多字节 UTF-8 超限 fixture；既有中文大 payload fixture 同时覆盖字节数而非字符数限制。
- 测试源码未运行，Gradle 未编译；无 CI/workflow/APK 操作。第一阶段继续进行中。


## 2026-12-10 第一阶段追加：Room 列 Kotlin/JVM 类型精确契约（源码未验证）

- 在 0721 的 102 列 manifest 上增加 Kotlin→JVM 字段类型名；将 non-null primitive 与 nullable boxed 类型区分，例如 Int/int 与 Int?/Integer、Long/long 与 Long?/Long、Boolean/boolean 与 Boolean?/Boolean。
- 对 String、六类规则模型、ReadConfig 记录其实际 JVM 字段类型；测试反射读取四个 projection 字段 type.simpleName，与 pinned 上游逐列类型映射比对。
- 该测试继续属于静态契约，不代替 Room schema export、SQLite 实际建库或迁移验证。未运行 Gradle/单测，未启动 CI/修改 workflow/构建 APK。


## 2026-12-10 第一阶段追加：BookSource 六类 Room rule converter contract（源码未验证）

- 固定上游 BookSource.Converters 使用 GSON.toJson 与 GSON.fromJsonObject；新增 LegadoBookSourceRuleKind 和统一 decode/encode 列入口，对应 Explore/Search/BookInfo/TOC/Content/Review 六类规则。
- 读取复用 pinned rule deserializer：JSON object 与 JSON-string rule 均可解析；null、JSON null、malformed/不兼容输入回落 null。写入 null 输出 JSON 字符串 null，并校验 rule 对象与列类型匹配。
- 该 Room converter 只复刻上游 typed rule 转换，不声称自身保留未来未知字段；BookSource rawJson/change-aware merge 仍负责整个导入导出文档的未知字段保留。
- 新增六类列读写、null/malformed 和类型错配测试源码；未运行 Gradle/测试，未启动 CI/改 workflow/构建 APK。


## 2026-12-10 第一阶段追加：Room rule converter legacy-string 与 primitive 边界（源码未验证）

- 扩展六类 BookSource Room rule converter 测试：legacy JSON-string（JSON 字符串内嵌规则对象）能按 pinned rule adapter 解析；数组与数字 primitive 不形成规则对象，返回 null。
- 与 null、JSON null、malformed、typed encode、类型错配测试共同锁定 converter 的接受边界。
- 测试源码未运行，Gradle 未编译；未启动/取消 CI、未修改 workflow、未构建 APK。


## 2026-12-10 分支收敛与第一阶段任务登记

- 已核对 \`main\` 与 \`integration/legado-upstream-runtime\` 的共同祖先及双向差异：共同祖先 \`24d0aa36b89a78c76eb3c16dde9f27bdbcafd6d2\`；integration 独有 3,605 commits，main 独有 270 commits，无法安全快进合并。
- 按当前 \`AGENTS.md\`、快速入口和最新 0725 模型任务记录，正式选择 \`main\` 为唯一后续 Legado 核心开发基线；integration 保留为旧 Runtime-3.0 架构审计快照，不合并、不改写、不删除。
- 当前 main HEAD：\`6c8a5f27eac5eab4053f4d7d65d14e58e8d7eaa1\`。固定 Legado 上游仍为 \`330e606c4d57e08adc056ff8ab7a4132c784da9a\`。
- 第三类任务 0726 已登记：补齐六类 BookSource Room rule converter 的 typed encode/decode round-trip 和跨列类型拒绝矩阵；仅限契约测试文件及本任务记录。未运行 Gradle/测试、未触发 CI、未改 workflow、未构建 APK。


## 2026-12-10 第一阶段补齐：六类 Room rule converter typed round-trip（源码未验证）

- Task 0726 在 \`LegadoUpstreamModelsTest.kt\` 新增六类 BookSource rule converter 的 typed encode→decode round-trip、六类 legacy JSON-string decode round-trip，以及 30 个跨列类型错配拒绝断言。
- 覆盖 ExploreRule、SearchRule、BookInfoRule、TocRule、ContentRule、ReviewRule；额外锁定 ContentRule.maxBatchSize 与 ReviewRule.enabled。
- 仅测试源码变化，生产 helper、Room schema、数据库/DAO、Gradle 和 workflow 均未修改。
- 未运行 Gradle/测试；未触发 CI、未构建 APK。第一层仍未验证通过，真实 Room 数据库接线与迁移仍未完成。


## 2026-12-10 第一阶段任务登记：六类 BookSource 规则编辑无损导出（0727）

- Task ID：\`R3-LEGADO-BOOKSOURCE-SIX-RULE-LOSSLESS-EDIT-ROUNDTRIP-20261210-0727\`；起始 main HEAD \`6c8a5f27eac5eab4053f4d7d65d14e58e8d7eaa1\`。
- 目标：为 Explore/Search/BookInfo/TOC/Content/Review 六类规则补齐导入→编辑已知字段→导出回归矩阵，验证未知嵌套属性与顶层 future fields 保留，object 与 legacy JSON-string 原 wire 形态不被改变。
- 现有测试只对 Search 规则编辑路径做完整断言，Review 有未修改投影覆盖；其余四类缺少编辑后无损导出闭环。
- 仅允许修改 \`integration-contract/src/test/kotlin/app/badcat/engine/LegadoBookSourceCodecTest.kt\` 与本任务记录。生产代码、Room/DAO、schema、Gradle、workflow 均不在范围。
- 验收：六类规则各自的已知字段均更新；六类 future nested field 均保留；Search 的 legacy JSON-string 形态保持字符串，其他 object 形态保持对象；导出结果可重新 decode；\`toEngineSource().rawJson\` 与导出同源。
- 不运行 CI、不构建 APK；测试源码存在不代表通过。
- 状态：REGISTERED；测试未运行。


## 2026-12-10 第一阶段补齐：BookSource 六类规则编辑后无损导出（源码未验证）

- Task 0727 新增六类规则导入→编辑→导出回归矩阵，覆盖已知字段更新、每类独立未知嵌套字段保留、顶层 future field 保留，以及 object / legacy JSON-string 原始 wire 形态保持。
- 重新 decode 导出结果核对六类规则的更新值，并核对 \`toEngineSource().rawJson\` 与同一 source 导出一致。
- ContentRule.maxBatchSize 和 ReviewRule.enabled 增加显式数字/布尔修改断言。
- 仅修改测试源码；未运行 Gradle/单测，未触发 CI、未改 workflow、未构建 APK。真实 Room 存储接线仍未完成。


- Task 0727 source/test commit：\`90f2c30cee4ac5c4e1d19a12dfecc7e3d6efaab1\`；六类规则编辑后无损导出回归源码已提交，尚未运行测试。


## 2026-12-10 第一阶段任务登记：Legado Room 实体单一所有者与迁移边界（0728）

- Task ID：\`R3-LEGADO-ROOM-ENTITY-OWNER-MIGRATION-AUDIT-20261210-0728\`；起始 main HEAD \`fe44aa4329f949615da005e58e0fdceceaa2a749\`。
- 只读对照固定上游 BookSource/Book/BookChapter/SearchBook Room schema、DAO/事务/外键，与 Badcat 当前 FileBookSourceCatalog、FavoriteBooks、reader progress/bookmark/history、chapter cache、search/detail/TOC transient state。
- 目标是明确单一数据 owner、身份键差异、旧数据迁移源/格式/幂等标记、原子提交边界和不可丢数据清单；不在本任务中直接接入 Room 或改变现有写入路径。
- 仅允许更新新审计文档、快速入口、总进度、第三类索引与本任务登记。禁止生产/测试/Gradle/依赖/数据库/Manifest/workflow/UI 修改；不触发 CI、不构建 APK。
- 状态：REGISTERED；源码盘点未完成。


## 2026-12-10 第一阶段数据持久化边界审计完成（0728）

- 新增 \`docs/audits/legado-model-storage-owner-migration-audit.md\`，完成 pinned Room 四实体 schema/DAO/事务与 Badcat 当前 AtomicFile、SharedPreferences、内存态、章节缓存的 owner matrix。
- 确认 Badcat 当前没有 Room runtime/database；\`LegadoPinnedRoomSchema\` 仅为契约元数据。
- 明确 Book/Chapter/SearchBook 的身份约束、Book+Chapter 原子事务、source cascade，以及 Badcat FavoriteBook、文件夹、像素书签、阅读历史与上游 BookGroup/Bookmark/ReadRecord 的语义差异。
- 给出唯一 owner + 幂等迁移方案；没有新增第二 writer，没有改动用户数据或生产代码。
- 仅文档审计；未运行测试/Gradle、未触发 CI、未构建 APK。真实 Room DB、DAO 和迁移实现仍未开始。


- Task 0728 audit snapshot：\`18b6fb1c6bfe5d153775d74eda191e94558724fd\`。下一步是按审计方案实现真实 Room core store 与单一 writer 迁移；目前仍无 Room runtime/database。


## 2026-12-10 第三类 0729 初始登记状态（历史快照，已被下方实施进展更新）

- 任务登记起始基线：`94de16c4c074882d4d5c0bcd797a7aa4cfe9982a`；第三类登记至 0729（0601–0729 共 129 条）。
- 当时仅完成任务登记，尚无 Room runtime/database/DAO；此状态随后已推进为下方记录的 PARTIAL IMPLEMENTATION。
- 本段只保留登记时快照，不代表当前代码状态。当前状态以本节下方 0729 实施进展和 `docs/LEGADO-CORE-QUICK-START.md` 为准。


## 2026-12-10 第三类 0729 实施进展（PARTIAL IMPLEMENTATION / NOT VERIFIED）

- 0729 已从任务登记推进到部分生产源码实施：独立 Room DB、四实体映射、DAO/converters、raw JSON extension、BookSource repository 与旧 AtomicFile 幂等迁移已提交。
- Book/BookChapter/SearchBook 的 Room API 尚未接入 search/detail/TOC 生产读写链；Badcat 专有收藏、文件夹、进度、书签、历史及 Cookie/session/script KV、正文缓存不在本次迁移范围。
- 测试源码已补充，但 Gradle/KSP、schema export、JVM/Android 测试、迁移故障注入、CI、真机均未执行；不得标记通过。
- 0729 的当前实施状态与作用见 `03-LEGADO-CI-SUMMARY.md`；不再保留逐条历史 CI 分册。
- 当前结论：0729 为 PARTIAL IMPLEMENTATION / NOT VERIFIED；第一阶段仍未完成。唯一下一步是静态复核 Room schema/DAO/迁移并补齐生产读写接线；不擅自启动 CI、构建 APK 或进入第二层验收。


## 2026-12-10 第三类历史 CI 文档精简

- 按用户要求，删除第三类四份逐条历史 CI 分册（0001–0200、0201–0400、0401–0600、0601–0800）。仓库 Git 历史仍保留删除前版本；日常必读不再加载这些流水账。
- 新增 `03-LEGADO-CI-SUMMARY.md`，只保留第三类覆盖范围、用途、历史登记范围、0726–0729 最新任务简记和当前验证边界。
- 更新 `AGENTS.md`、快速入口和第三类总索引：后续只读简表，不再新增逐 CI 长篇分册。需要追溯具体 Run 时查 GitHub Actions 原始运行记录；需要追溯代码时查 Git 历史。
- 此次仅整理文档；未改生产代码、未启动 CI、未构建 APK。当前核心阶段与 0729 未验证状态不变。


## 2026-12-10 第一阶段补齐：Book 普通更新不得级联删除目录（0730）

- Task 0730：复核固定上游 `BookDao` 的普通更新与替换边界，发现本地 `LegadoCoreModelStore.saveBook` 对已存在同 `bookUrl` 的实体调用 `@Insert(REPLACE)`，SQLite 会先删除父行并触发 `chapters` 的 `ON DELETE CASCADE`，导致只更新书名/简介等元数据也可能清空 TOC。
- 为 `LegadoBookDao` 增加 `@Update`；`saveBook` 对同 URL 既有书籍走 UPDATE，保留章节关系；只有新 URL 或 `(name, author)` 唯一键冲突时才走 REPLACE，与 pinned 上游插入/更新语义区分。
- 新增 Android Room 回归测试：先保存书籍与目录，再更新同 URL 书名，断言书籍字段更新、原章节仍可读取、Book future field 仍保留；同时增加 Book/Chapter/SearchBook raw 扩展父行级联清理断言，以及 SearchBook 过期删除时 raw 扩展同步清理测试。
- 已提交源码与测试；未运行 Gradle/KSP、JVM/Android 测试、schema export、CI、APK 或真机验证。该回归测试当前为源码级待验证，第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：Room schema 注解契约与 Book+TOC 原子回滚（0731–0732）

- Task 0731：在 app 层 `LegadoCoreRoomContractTest` 增加生产实体注解检查，直接比较四个实体的表名、主键列顺序、索引列/唯一性、外键父子列与 CASCADE 策略，以及所有显式 `@ColumnInfo.defaultValue`；对照固定上游 `LegadoPinnedRoomSchema` manifest。此前测试只检查 JVM 字段名/类型，不能证明 Room 注解与 SQL schema 一致。
- Task 0732：增加 Android Room 事务回滚测试。先持久化带 future 字段的书籍和章节，再尝试替换为两个相同章节 index 的目录，利用 pinned `(bookUrl,index)` 唯一索引触发失败，断言事务回滚后旧 Book、旧 TOC、Book future JSON 和 Chapter future JSON 全部保留。
- 本轮仅新增测试源码与更新必读记录；未运行 Gradle/KSP、JVM/Android 测试、Room schema export、CI、APK 或真机验证。第一阶段仍未完成；不得将测试源码记为通过。


## 2026-12-10 第一阶段补齐：四类模型跨数据库重开持久化（0733）

- Task 0733：新增文件型 Room 数据库 close/reopen 回归测试，写入 Book、BookChapter、SearchBook、BookSource 及其各自未知 future JSON 字段，关闭数据库后重新打开，再读取并验证四类未知字段仍完整存在。
- 该测试补足此前仅使用 `Room.inMemoryDatabaseBuilder` 的局限，开始覆盖真实 SQLite 文件持久化边界；仍未覆盖旧 AtomicFile 数据迁移的真实设备故障注入。
- 本轮未执行 Gradle/KSP、JVM/Android 测试或 Room schema export；未启动 CI、未构建 APK、未进行真机验证。测试源码不等于通过，第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：对齐固定上游 Room schema 113 默认值（0734）

- Task 0734：直接读取固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a` 的 `app/schemas/io.legado.app.data.AppDatabase/113.json`，核对 Book 表 SQL。`bookUrl`、`tocUrl`、`originName`、`name`、`author` 五列的导出 `defaultValue` 均为 `''`；本地生产实体的 `@ColumnInfo(defaultValue = "''")` 已正确，错误在 `LegadoPinnedRoomSchema` manifest 和其测试原先登记为空文本 `""`。
- 已将 pinned manifest 与 `LegadoPinnedRoomSchemaTest` 的五项期望修正为 SQL 字符串字面量 `''`，并由 app 层 Room 注解契约测试直接对照 manifest，防止再次漂移。
- 证据来源：固定上游 `app/schemas/io.legado.app.data.AppDatabase/113.json`，不是根据 Kotlin 注解猜测 SQL 默认值。
- 未运行 Gradle/KSP 或测试；未执行本地 Room schema export、CI、APK 或真机验证。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：修正 Book.origin SQL 默认值契约（0735）

- Task 0735：继续将本地 pinned manifest 与上游 `AppDatabase/113.json` 逐项对照，发现 `books.origin` 的上游 `defaultValue` 是 `\'loc_book\'`（SQL 字符串字面量，包含单引号），manifest 原值漏了单引号。生产实体 `@ColumnInfo(defaultValue = "'loc_book'")` 本身正确。
- 已修正 `LegadoPinnedRoomSchema` 与 `LegadoPinnedRoomSchemaTest` 对 `origin` 的期望值；后续 app 层注解测试会将实际生产实体默认值与修正后的 pinned manifest 比较。
- 未运行 Gradle/KSP/测试或 schema export；未触发 CI、未构建 APK。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：四实体 pinned schema 静态逐项核对（0736）

- Task 0736：读取固定上游 `app/schemas/io.legado.app.data.AppDatabase/113.json`，将四张表与本地 `LegadoPinnedRoomSchema` manifest 做结构化静态比较。
- 对 `book_sources`、`books`、`chapters`、`searchBooks` 分别核对列名、affinity/nullability、primary key、indices（列顺序/unique）、SQL defaultValue、foreign keys（父表/父列/子列/onDelete）；六项在四张表均匹配。
- 本轮确认 0734/0735 修正后 manifest 与上游 schema 113 的静态比较结果一致。该结果不等同于 app 生产 Room 注解测试已执行，也不等同于本地 KSP schema export。
- 未运行 Gradle/KSP/JVM/Android 测试；未启动 CI、未构建 APK、未进行真机验证。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：Room 数据库注册与 raw JSON 级联契约（0737）

- Task 0737：扩展 `app/src/test/java/app/badcat/client/storage/LegadoCoreRoomContractTest.kt`，新增数据库注册契约，检查 `LegadoCoreDatabase` 的 schema version=1、`exportSchema=true`，以及四张上游实体表、四张 raw JSON 扩展表和迁移标记表共九张表均已注册。
- 新增四类 raw JSON 扩展表外键契约检查：BookSource raw → book_sources.bookSourceUrl；Book raw → books.bookUrl；Chapter raw → chapters.(url, bookUrl)；SearchBook raw → searchBooks.bookUrl。逐项核对父实体、父列、子列和 CASCADE 删除策略，防止 typed 行与未知字段扩展行失去原子生命周期关联。
- 本轮只新增契约测试源码并更新总清单/第三类索引；未执行 Gradle、KSP、JVM/Android 测试或 Room schema export；未启动 CI、未构建 APK、未进行真机验证。测试源码不等于通过，第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：四实体富字段 Room mapper 往返契约（0738）

- Task 0738：扩展 `app/src/test/java/app/badcat/client/storage/LegadoCoreRoomContractTest.kt`，新增 `fourEntityMappersRoundTripRichPinnedValuesWithoutColumnLoss`。
- 使用非默认值构造 BookSource、Book、BookChapter、SearchBook，覆盖 BookSource 六类 rule 对象、nullable 字段、Book 的 ReadConfig/LocalDate/ParagraphAnchor、章节边界字段、SearchBook 响应时间/字数等；逐一执行 entity mapper → projection，断言全部 typed 字段完整往返。新增四份 JSON fixture 已单独通过静态 JSON.parse 校验。
- 验证环境探测：远程 Ubuntu 有 OpenJDK 21 和 Android SDK，但无系统 Gradle；仓库 checkout 需要访问 GitHub，HTTPS 请求在 8 秒超时，浅克隆未完成且已清理临时目录。未能取得 Gradle Wrapper 所需源码/依赖，因此本轮没有运行 Gradle、KSP、JVM/Android 测试或 schema export。此项是环境连接阻塞，不是测试失败，也不是通过。
- 本轮未启动 GitHub Actions、未修改 workflow、未构建 APK、未进行真机验证。0738 测试源码不等于通过，第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：快照替换时保留未知模型字段（0739）

- Task 0739：复核 Room 书籍更新路径时发现，`saveBook` / `replaceBookAndChapters` 在收到新的非空 `rawJson` 时直接替换旧原始 JSON；若新快照不含旧版本未知字段，会在保存时丢失这些字段。原有“同一 rawJson 修改已知字段”测试未覆盖新快照替换旧快照。
- 在 `LegadoUpstreamModelJson` 新增 `mergeUnknownFields(existingRawJson, incomingRawJson, projectedValue)`：新快照中存在的字段（包括显式 null）优先；仅把旧快照中缺失的未知字段补入；对已知嵌套模型递归合并，并兼容规则列 JSON 对象/JSON 字符串两种形态。Room `saveBook`、`replaceBookAndChapters` 和书源目录 `persist`（导入/启用状态更新）均接入该合并逻辑；书源更新也在同一 Room 事务中读取旧 raw JSON 并写入合并后的 typed/raw 行。
- 新增模型层测试覆盖 BookSource 旧 JSON 字符串规则到新 JSON 对象规则的嵌套未知字段保留，以及 Book/ReadConfig/ParagraphAnchor 的未知字段保留；新增 Android Room 回归测试覆盖书籍新快照替换和书源重复导入更新后顶层与嵌套未知字段保留。
- 静态检查：修复后的旧规则 JSON fixture 已由 `JSON.parse` 成功解析；源码与测试通过 GitHub Contents API 提交到 main。未运行 Gradle/KSP/JVM/Android 测试或 Room schema export；远程 Ubuntu GitHub 出站超时仍阻断本地验证。未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：BookSource 状态更新避免级联清理搜索结果（0740）

- Task 0740：对照固定上游 `BookSourceDao.update`，确认更新已有书源配置/状态使用 `@Update`，而非 `@Insert(REPLACE)`。本地 `setEnabled` 复用 `persist` 的 REPLACE 写入；由于 `searchBooks.origin` 对 `book_sources.bookSourceUrl` 有 `ON DELETE CASCADE` 外键，切换书源启用状态会先删除书源父行并级联清空该书源的搜索结果与 raw 扩展。
- 为 `LegadoBookSourceDao` 增加按 URL 查询和 `@Update`；`persist` 增加更新/替换模式，`setEnabled` 对已存在书源走 UPDATE，导入新增/覆盖仍保留 pinned 上游 REPLACE 行为。typed 书源与 raw JSON 仍在同一 Room 事务内更新，未知字段合并逻辑继续生效。
- 新增 Android Room 回归测试：导入书源并保存 SearchBook 后切换 enabled，断言搜索结果、SearchBook raw 扩展和书源未知字段均保留，且 enabled 值更新。
- 本轮只完成源码与测试提交；未运行 Gradle/KSP/JVM/Android 测试或 Room schema export。未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：BookChapter 与 SearchBook 快照刷新保留未知字段（0741）

- Task 0741：继续沿 Room 写入链审查快照更新，发现 replaceBookAndChapters 会先对父 Book 执行 INSERT OR REPLACE，SQLite 级联删除旧 chapters/raw rows；原先在删除后才读取旧章节 raw 扩展，无法保留旧章节未知字段。现将旧章节 raw rows 提前到父 Book 写入前读取，再按 (url, bookUrl) 与 incoming 章节匹配，使用 mergeUnknownFields 合并后写入 typed/raw 行。
- 同时发现 saveSearchBooks 对同 bookUrl 的搜索结果刷新直接覆盖 raw JSON。现按 bookUrl 先读取旧 raw 文档，再合并未知字段；incoming 已知字段（含显式 null）仍优先，typed 行与 raw 行在同一 Room 事务内写入。
- 新增 Android Room 回归测试 refreshingChapterAndSearchSnapshotsPreservesPreviouslyUnknownFields：同一章节更新标题、同一搜索结果更新名称与 TOC URL，同时验证旧版未知嵌套字段仍保留。
- 已提交生产源码与测试源码。未运行 Gradle/KSP/JVM/Android 测试或 Room schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。当前仍是第一阶段，0741 测试源码不代表通过。


## 2026-12-10 第一阶段补齐：换源身份变更时迁移章节未知字段（0742）

- Task 0742：继续审查 replaceBookAndChapters(previousBookUrl=...)。发现书籍换源/身份变更时，旧章节 raw 扩展只从新 bookUrl 查询；随后删除 previousBookUrl 对应旧书并触发级联清理，导致 URL 相同的章节无法继承旧版本未知字段。
- 现于父 Book 写入和旧书删除之前，同时读取新 bookUrl 与 previousBookUrl 的章节 raw 扩展。章节合并先按 (url, bookUrl) 精确匹配；目标身份没有旧行时，再按章节 URL 回退匹配旧身份章节。新快照已提供的已知值仍优先，旧未知字段由 mergeUnknownFields 补回。
- 新增 Android Room 回归测试 changingBookSourceIdentityCarriesForwardMatchingChapterUnknownFields：先保存旧来源书籍及含 futureChapter 的章节，再切换到新 bookUrl 并保存同 URL 新章节，断言章节标题更新、futureChapter 字段保留且旧书记录删除。
- 已提交生产源码与测试源码。未运行 Gradle/KSP/JVM/Android 测试或 Room schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。0742 测试源码不代表通过。


## 2026-12-10 第一阶段补齐：唯一索引隐式替换时迁移章节未知字段（0743）

- Task 0743：继续审查 `replaceBookAndChapters` 的所有父 Book 删除路径。发现除显式 `previousBookUrl` 外，插入新 `bookUrl` 时还可能因 pinned 上游 `(name, author)` 唯一索引触发 REPLACE，级联删除旧书及其章节/raw 扩展；原逻辑未把该隐式冲突 Book 纳入章节 raw 候选。
- 修复：在父 Book REPLACE 前，按目标 Book URL、显式 previousBookUrl、实际选中的旧 Book URL 顺序读取章节 raw 扩展；精确身份仍按 `(url, bookUrl)` 匹配，URL 回退按上述候选优先级稳定选择。候选章节扩展只查询一次，避免重复 DAO 读取。
- 新增 Android Room 回归测试 `nameAuthorIdentityReplacementCarriesForwardChapterUnknownFieldsWithoutPreviousUrl`：创建旧书/章节 future 字段，再不传 previousBookUrl、以相同 name/author 写入新 bookUrl，断言旧书被替换、新章节标题更新且 future 字段保留。
- 已提交生产源码、Android 回归测试和清单。仅完成静态源码检查；未运行 Gradle/KSP、Room schema export、JVM/Android 测试或真机验证。未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：父快照显式 null 时保留本地 ReadConfig 的嵌套未知字段（0744）

- Task 0744：沿 Book 的 Room 保存/快照刷新路径发现一个特殊冲突：存储层明确保留旧本地 `ReadConfig`，但 incoming Book wire JSON 可能显式包含 `readConfig:null`。通用 `mergeUnknownFields` 按约定让 incoming 显式 null 优先；随后 `encodeLossless` 又用保留的旧 typed ReadConfig 覆盖 null，但原先只从父 JSON 字段读取嵌套基线，因父字段为 null 而丢失 ReadConfig 内部未来字段。
- 修复：当待写入嵌套模型本身带有非空 `rawJson`，而父 JSON 对应字段缺失/null/不可解析为对象时，使用嵌套模型自身 raw JSON 解码为基线，再合并当前已知字段；原有对象/JSON 字符串形态仍按父 JSON 原始形态保留。
- 新增模型层测试 `retainedNestedReadConfigKeepsItsUnknownFieldsWhenParentSnapshotSetsNull`，验证 ReadConfig 的 futureConfig 嵌套字段与父 Book future 字段同时保留；新增 Android Room 测试 `savingBookWithExplicitNullReadConfigRetainsStoredConfigUnknownFields`，覆盖旧配置经 Room 存储/读取后再遇到显式 null 快照的生产路径。
- 静态检查：确认 fallback 仅在嵌套 typed projection 提供 rawJson 时启用，原有嵌套对象/字符串路径不变；新增测试源码已提交。未运行 Gradle/KSP/JVM/Android 测试或 Room schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：对齐固定上游 INITIAL_GSON 的无类型 Map 数值语义（0745）

- Task 0745：逐项对照固定上游 `GsonExtensions.kt`，发现当前模型 Gson 已覆盖 String、Int、LocalDate 和六类规则适配器，但遗漏 `INITIAL_GSON` 的 `MapDeserializerDoubleAsIntFix` 与 `ToNumberPolicy.LONG_OR_DOUBLE`。这会使经无类型 `Map<String, Any?>` 读取的整数值按普通 Gson 行为退化为 Double，和上游 Long/Double 规则不一致。
- 生产修复：注册递归 Map 适配器，对象转有序 Map、数组转 List、null/布尔/字符串保持原类型；数值按固定上游规则将整值（含 `3.0`）转 Long，非整值转 Double；并显式设置 `LONG_OR_DOUBLE`。
- 新增模型契约测试 `matchesPinnedGsonUntypedMapIntegerAndNestedValueSemantics`，覆盖顶层整数、整值小数、非整小数、大于 Int 上限的 Long、嵌套对象/数组及 null。
- 本轮完成固定上游源码对照、生产源码和测试源码提交；仅做静态检查，未运行 Gradle/JVM/KSP/Android 测试。未生成 Room schema export，未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：无修改模型往返保留原始 JSON 文本（0746）

- Task 0746：审查 `encodeLossless` 发现，即使模型完全未修改，也会将 raw JSON parse 后再 `JsonObject.toString()`，导致缩进/空格、转义写法和数值字面形式被重写；这与“无修改导入导出不改写源数据”的目标不符。
- 修复：先将 raw JSON 解码为 pinned typed baseline，再比较 baseline 与当前投影的 Gson JSON 树（transient rawJson 不参与）；若所有已建模字段均未变化，直接返回原始 rawJson 文本。若确有已知字段变化，仍走原有字段级合并路径，以保留未知字段。
- 新增模型层测试 `unchangedModelRoundTripPreservesExactOriginalJsonText`，覆盖多行缩进、空格、Unicode 转义、3.00 数值字面形式和嵌套数组格式。
- 本轮仅完成源码/测试提交与静态检查；未运行 Gradle/JVM/KSP/Android 测试。未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：ReadConfig Room 列保留原始 JSON 文本（0747）

- Task 0747：沿 0746 的原始文本精确保留路径继续追踪 Room ReadConfig TypeConverter。发现 decodeReadConfigColumn 虽然先解析 JSON 以识别 JSON null，但随后把 JsonElement 转回字符串再解码，已提前抹掉 Room 列原始空白、转义和数字字面形式，导致 encodeReadConfigColumn 无法原样回传。
- 修复：仍先解析并将 JSON null 映射为 null；对非 null 值直接将原始列字符串传给 decodeReadConfig，由其对象根校验拒绝不兼容形态，保留 rawJson 原文。
- 新增模型层回归测试 readConfigRoomColumnPreservesExactJsonTextOnUnchangedExport，覆盖多行缩进、数组空格、未来字段和 3.00 数值字面形式。
- 本轮完成固定代码路径审查、生产修复、测试源码提交；未运行 Gradle/JVM/KSP/Android 测试，未生成 Room schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：模型数组解码保留每个元素的原始 JSON 切片（0748）

- Task 0748：继续追踪 Book、BookChapter、SearchBook 的批量导入导出。发现 decodeArrayOrSingle 对数组元素调用 JsonElement.toString() 后再解码，会把元素内部空白、转义和数值字面形式规范化；因此即使元素本身未修改，0746 的 rawJson 精确保留也拿不到原始输入文本。
- 修复：数组根先由 Gson JsonParser 完整校验；限定元素必须是对象，再用字符串/转义/嵌套容器感知的边界扫描提取每个对象的原始文本切片，作为对应模型 rawJson。单对象路径直接使用原始输入文本。扫描器只负责切片，JSON 语法仍由 JsonParser 验证。
- 新增模型层测试 arrayDecodingRetainsExactRawJsonForEachModelEntry，覆盖数组对象缩进、tab、空格、嵌套对象/数组和 3.00 数值字面形式。
- 本轮完成生产修复和测试源码提交；未运行 Gradle/JVM/KSP/Android 测试。未生成 Room schema export，未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：BookSource 批量导入保留原始 JSON 元素文本（0749）

- Task 0749：继续沿 0748 的数组原始切片问题检查模型导入入口，发现 `decodeBookSourceImport` 的数组分支仍将每个 `JsonElement` 传入 `decodeBookSourceObject`，后者通过 `value.toString()` 重建输入文本；BookSource 虽保留未知字段语义，但仍会丢失元素原始空白、转义写法和数字字面形式。
- 生产修复：BookSource 数组导入复用已由 Gson `JsonParser` 完整校验的 `rawArrayItems` 边界扫描，逐项传递原始 JSON 子串；单对象导入也直接传递原始输入文本。保留原有源数量、字段数量、对象根和必填 URL 校验。
- 新增测试源码：覆盖两个 BookSource 数组元素的原始文本精确保留；测试字符串包含逗号、花括号、方括号、转义引号、嵌套对象/数组和反斜杠；另覆盖空数组及数组中出现 null/非对象时拒绝。尚未运行 Gradle/JVM 测试。
- 本轮仅完成 GitHub main 源码/测试提交和静态代码审查；未执行 Gradle/KSP/Room schema export/Android 测试，未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：快照合并 no-op 保留 incoming JSON 原文（0750）

- Task 0750：沿 0746–0749 的原始文本保留路径继续检查 Room 快照更新，发现 `mergeUnknownFields` 即使没有任何旧未知字段需要补入，也无条件返回 `incoming.asJsonObject.toString()`；嵌套模型分支同样无条件重写嵌套 JSON。这样即使 incoming 本身包含完整字段且不需要合并，格式化/转义/数字字面形式仍会被改写。
- 生产修复：递归 `mergeUnknownObjectFields` 现在返回是否实际新增了缺失字段；仅在顶层或嵌套对象确实补入旧字段时才序列化合并结果。完全 no-op 时直接返回原始 `incomingRawJson`，并且嵌套无变化时不再重写嵌套对象。
- 新增模型层测试 `mergeUnknownFieldsPreservesIncomingRawTextWhenNoFieldsNeedCarryingForward`，分别覆盖 Book 的顶层/ReadConfig 嵌套 future 字段已存在，以及 BookSource 顶层 future 字段已存在的情况，断言 incoming 多行缩进、空格和原始文本逐字不变。原有真正需要补入未知字段的合并测试继续覆盖实际 merge 行为。
- 本轮完成生产源码、回归测试源码和必读记录提交；只完成静态代码/文本审查，未运行 Gradle/JVM/KSP/Android 测试或 Room schema export。未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：主 BookSource codec 保留单对象/数组原始 JSON 文本（0751）

- Task 0751：发现 0749 虽已修复 `LegadoUpstreamModelJson.decodeBookSourceImport`，但实际主入口 `LegadoBookSourceCodec.decode` 仍自行解析数组，再把 `JsonObject` 传给 `decodeObject`；后者使用 `source.toString()` 生成 `rawJson`，导致主书源导入路径仍丢失单对象/数组元素的原始空白、转义与数字字面形式。
- 生产修复：主 codec 复用带 5 MiB、64 层、2000 条来源、512 字段限制的共享导入器；单对象和数组元素都把原始 JSON 文本切片传入 `decodeObject`。`withEnabled` 改为从原始 BookSource 模型执行 lossless projection，未改变 enabled 时不重写原文；`encodeSingle` 改为返回已校验的原始/合并 JSON 文本，避免 engine projection 再经 JsonObject.toString() 规范化。
- 新增测试源码：单对象原文精确保留；数组两条来源分别保留复杂 header 字符串（含逗号、括号、转义引号）、嵌套 future 数组及 3.00 数字字面形式；toEngineSource 继续保留原文；withEnabled 设置为原值时精确返回原文，改变状态时仍保留未知字段与规则。
- 静态检查：修复后的复杂 JSON fixture 已通过 JavaScript JSON.parse；确认主 decode 不再从 source JsonObject.toString() 重建 rawJson，withEnabled 使用 encodeLossless，encodeSingle 直接使用字符串投影。未运行 Gradle/JVM/KSP/Android 测试或 Room schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：无类型 JSON Map 数字边界精确转换（0752）

- Task 0752：回看 0745 的 pinned `INITIAL_GSON` 无类型 Map 数字转换。旧实现先把数字转 Double，再用 `ceil(value) == value.toLong().toDouble()` 判断是否为整数；在 Long 上下边界附近，Double 精度舍入会把范围外的 (2^{63}) 等值误判为 Long.MAX_VALUE / Long.MIN_VALUE，导致 Map 数值被静默改写。
- 生产修复：使用 `BigDecimal(原始数字 token)` 精确判断是否为整数；只有 `longValueExact()` 成功时才产出 Long。非整数、超出 Long 范围或 BigDecimal 无法解析的极端 token 均回退到原 Number 的 Double 转换，避免边界饱和误判。
- 新增/扩展测试源码：保留整数、整值小数、普通小数和嵌套 Map/数组既有语义；新增 Long.MAX_VALUE、Long.MIN_VALUE、上下界之外的数、科学计数法整值与小数断言。
- 上游字段核对：对固定 SHA 的 BookSource、Book、BookChapter、SearchBook、ReadConfig 及 Explore/Search/BookInfo/TOC/Content/Review 六类规则构造属性做静态对照，字段/default 的模型投影目前与所查看的 pinned 上游定义相符；这是源码审计，不是自动化编译/反射测试。
- 验证边界：仅完成代码静态检查与数字夹具逻辑核对；未运行 Kotlin/Gradle/JVM/KSP/Android 测试或 Room schema export。未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：六类 BookSource Room 规则列无损转换（0753）

- Task 0753：Room 的六类 BookSource 规则列 converter 原先只调用 typed Gson decode/encode。规则数据类不保留原始 JSON，且 `encodeBookSourceRuleColumn` 直接 `gson.toJson`；Room 读取后编辑一个已知规则字段再写回时，当前版本未建模的 future rule 字段会丢失，原始缩进/数字字面形式也会被规范化。
- 生产修复：Explore/Search/BookInfo/TOC/Content/Review 六类规则模型增加 `@Transient rawJson`，不进入上游 JSON wire shape。规则列解码区分普通 JSON 对象与 legacy JSON-string wrapper，并把对象原文/字符串内文保存到对应模型；规则列编码改用通用 `encodeLossless`，no-op 保留原文，已知字段变化时只写回已知变化并保留未知字段。BookSource 嵌套规则的上游 raw JSON 仍由父 BookSource raw extension 作为最终完整来源；规则列 rawJson 用于 converter 自身的独立 round-trip。
- 新增测试源码：六类规则列分别覆盖多行原文 no-op 精确往返、编辑各自已知字段后保留对应 future 字段；额外覆盖 legacy JSON-string wrapper 解码后仍保留内部 JSON 文本；Android Room converter 契约测试更新为同时检查 rawJson provenance；BookSource ruleJson 反射过滤同步排除 transient 字段，并用名为 rawJson 的真实 future 字段覆盖回归。
- 静态核对：六类规则 adapter 均绑定各自 typed copy(rawJson)，列解码覆盖六个明确类型，列编码走 lossless；检查新增 fixture JSON 可解析。未运行 Kotlin/Gradle/JVM/KSP/Android 测试或 Room schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：同批次重复 SearchBook 快照无损合并（0754）

- Task 0754：审计 Room mapper 与 raw JSON 扩展表的批量写入一致性时，发现 `saveSearchBooks(items)` 对每条输入都只查询数据库中已有 raw JSON。若同一批次包含相同 `bookUrl` 的多份快照，后一个快照不会继承本批次前一个快照刚带入的未知字段；数据库原本无该记录时，这些 future 字段会被最后一次 REPLACE 静默丢弃。
- 生产修复：改为按输入顺序使用 `LinkedHashMap<bookUrl, SearchBook>` 暂存合并结果；重复身份的后续快照以批次内已合并 raw JSON 为优先基线，否则回退读取数据库旧 raw JSON。已知字段遵循最后一条快照优先，未知字段递归保留，最终每个 bookUrl 只写入一条 typed row 和一条 raw extension。
- 新增 Android Room 回归测试源码：同批次两条同 bookUrl SearchBook，第一条携带 futureFromFirst，第二条只携带 futureFromLast；断言最后已知字段来自第二条，同时两个 future 字段都保留。
- 静态检查：确认生产逻辑先合并、后按唯一 bookUrl 去重写入；回归用例覆盖“数据库初始无记录、同批次重复身份”的具体丢字段路径。未运行 Kotlin/Gradle/Android Instrumentation 测试、KSP 或 Room schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：SearchBook 原始扩展缺失时拒绝有损覆盖（0755）

- Task 0755：继续审计 Room typed row/raw extension 双表一致性。发现 `saveSearchBooks` 在已有 `searchBooks` typed row、但 `legado_search_book_raw` 扩展行缺失时，会把缺失扩展当作空 JSON 基线继续保存；这会把无法恢复的 future 字段缺失伪装成正常更新。
- 生产修复：SearchBook DAO 增加按 `bookUrl` 查询；批量保存时若当前批次尚无该身份的已合并项、数据库 typed row 已存在但 raw extension 不存在，则抛出明确错误并由 Room transaction 回滚，拒绝有损覆盖。新身份仍可正常首次插入；同批次重复身份仍沿用 0754 的顺序合并规则。
- 新增 Android Room 回归测试源码：先写入含 future 字段的 SearchBook，再模拟 raw extension 缺失，提交已知字段更新；断言更新被拒绝且原 typed row 保持不变。raw DAO 增加删除接口仅用于该完整性测试/显式维护。
- 静态检查：确认 fail-closed 分支只在数据库 typed row 已存在且本批次没有此前合并快照时触发；批次内已有合并 raw JSON 时仍优先使用它。未运行 Kotlin/Gradle/Android Instrumentation 测试、KSP 或 Room schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：四类模型 raw JSON 扩展缺失时 fail-closed（0756）

- Task 0756：扩展 0755 的双表一致性审计。此前 Book、BookChapter、SearchBook 的读取路径对缺失 raw extension 使用空字符串回退，调用方会拿到不完整模型；Book/TOC 更新也可能在旧扩展缺失时继续覆盖。BookSource catalog 的 raw 表读取使用 INNER JOIN，可能把缺少 raw 的 typed source 静默隐藏。
- 生产修复：
  - Book、Chapter、SearchBook 投影读取遇到缺失 raw extension 时抛出带身份键的明确错误，不再伪装为完整对象。
  - Book 快照更新和 Book+TOC 替换在旧 Book raw 缺失时拒绝写入；TOC 替换前枚举所有可能被级联替换的章节 typed rows，逐一核对 raw extension，缺失则拒绝整个事务。
  - BookSource catalog 读取/导入/导出先对比 typed source IDs 与 raw extension IDs，防止 INNER JOIN 隐藏缺失记录；持久化已有 typed source 时若 raw extension 缺失，拒绝覆盖。
- 新增 Android Room 回归测试源码：Book 缺 raw 的读取/更新拒绝；Chapter 缺 raw 的读取/目录替换拒绝；SearchBook 缺 raw 的读取拒绝（并保留 0755 写入拒绝测试）；BookSource catalog 缺 raw 时读取和导入拒绝。raw DAO 增加测试所需的定向删除方法。
- 静态核对：生产读取路径不再对 Book/Chapter/SearchBook 缺失扩展使用空文本兜底；BookSource catalog 统一经过身份集合核对；写入路径在事务内检查旧扩展完整性。未运行 Kotlin/Gradle/Android Instrumentation 测试、KSP 或 Room schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：raw JSON 内容身份与 Room 主键一致性（0757）

- Task 0757：0756 已处理扩展行缺失，但扩展行存在并不代表内容可靠。发现 raw JSON 可能为空/非法，或 JSON 内身份字段与其 Room 扩展行主键不一致；若不校验，读取和后续 lossless merge 可能把另一条记录的未知字段带入当前实体。
- 生产修复：增加 Book、BookChapter、SearchBook、BookSource 四类 raw JSON 校验器。每次读取/复用 raw 基线前先通过固定模型/书源 codec 解码，再校验 JSON 内主键与 Room 行主键完全一致；非法/空对象由 decoder 拒绝。覆盖 Book 读取/更新、Chapter 读取/TOC 替换、SearchBook 读取/批量更新、BookSource catalog 读取/导入/导出和持久化旧基线。
- 新增 Android Room 回归测试源码：分别将四类 raw 扩展行的 JSON 身份改成另一条记录，断言所有四类读取和快照更新/catalog 导入均失败关闭，不会跨实体串用 future 字段。
- 静态核对：确认四类 checked raw helper 在各自读写路径接入；身份校验使用上游模型解码器和精确键比较。未运行 Kotlin/Gradle/Android Instrumentation 测试、KSP 或 Room schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：BookSource 状态更新原子性与 catalog 一致快照（0760）

- Task 0760：审计发现 setEnabled 在 Room 事务外分别读取 typed row/raw JSON，校验后再调用独立事务持久化。若同一 source 在两步之间被其他写入者更新，状态切换可能以旧 raw 投影覆盖较新的已知字段。另 validatedRawSources 分别读取 typed/raw 列表且没有共享只读事务，无法保证两组列表来自同一数据库快照。
- 生产修复：
  - setEnabled 将 typed/raw 读取、全字段一致性校验、withEnabled 转换和保存全部放入同一 db.withTransaction。
  - 抽出 persistInTransaction，供 setEnabled 在现有事务中复用；普通导入仍由 persist 开启自己的事务，避免嵌套写事务。
  - validatedRawSources 在单一 Room 只读事务中读取 typed rows/raw rows，核对身份集合并逐项比较全部已知列投影。
- 新增 Android Room 回归测试源码：导入包含元数据与 future 字段的书源，执行启用状态切换，断言只有 enabled 改变，名称、searchUrl 和 future JSON 均保留；新增迁移幂等测试，覆盖重复 sourceId 的最后快照胜出、marker 去重计数，以及 marker 写入后旧 legacy 文件不再覆盖 Room 后续编辑。
- 静态核对：状态切换路径不再调用事务外 persist；typed/raw 目录验证读取共享事务；测试断言覆盖已知元数据与未知字段。Kotlin/Gradle/Android Instrumentation 测试、KSP 和 Room schema export 均未执行；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。

## 2026-12-10 第一阶段补齐：三类模型 typed/raw 投影一致性与迁移损坏重试（0759）

- Task 0759：0757 已检查四类 raw JSON 的身份键，0758 已检查 BookSource 的全部已知字段投影；但 Book、BookChapter、SearchBook 仍只检查身份。若 raw JSON 存在且身份正确、但某个已知字段与 Room typed row 不一致，读取可能返回一份数据、后续更新又以另一份作为未知字段合并基线。
- 生产修复：
  - 新增 Book、BookChapter、SearchBook typed/raw 一致性校验：固定上游模型解码 raw JSON 后映射回对应 Room entity，逐字段比较已知列；身份错误、非法 JSON、已知列分歧均 fail-closed。
  - Book 读取/保存、Chapter 读取/TOC 替换、SearchBook 读取/批量保存均使用上述校验；TOC 替换前逐条检查所有可能被级联删除的旧章节 typed/raw 对。
  - BookSource catalog persist 在同一 Room transaction 内重新检查旧 typed row 与 raw JSON 全字段投影一致，避免只依赖事务外 catalog 预检查。
- 新增 Android Room 回归测试源码：分别人为修改 Book、Chapter、SearchBook typed 已知列而保持 raw 不变，断言读取与对应覆盖/TOC 替换拒绝；新增 AtomicFile 迁移损坏 JSON 首次失败后修复源文件可重试，失败期间不写 migration marker、不部分导入，成功后保留 future 字段。
- 静态核对：生产 helper 接入点与测试断言均已检查；未运行 Kotlin/Gradle/Android Instrumentation 测试、KSP 或 Room schema export。未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。

## 2026-12-10 第一阶段补齐：BookSource 生命周期双表校验与 AtomicFile 备份恢复（0758）

- Task 0758：审计 BookSource 的启用/删除路径与旧 AtomicFile 迁移。发现 setEnabled 直接从 raw 表读取后更新，未检查 typed row 与 raw JSON 是否一致；remove 直接删除 typed row，缺少 raw 扩展时会级联删除 SearchBook，可能在数据不完整时继续破坏性操作。另发现迁移只检查 AtomicFile.baseFile.exists()，若上次写入中断仅留下 .bak，会误判旧数据不存在并写入空迁移标记。
- 生产修复：
  - 新增 checkedBookSourceEntity：通过固定上游模型解码 raw JSON，核对 source identity，并将解码模型映射回 Room typed entity，与当前实体全字段比较；不一致则 fail-closed。
  - setEnabled 在更新前要求 typed/raw 两行均存在且完整一致；remove 在级联删除书源及 SearchBook 前也执行同样校验，缺失或错配不执行破坏性操作。
  - validatedRawSources 对每条 raw 行核对对应 typed 行，并比较所有已知列投影，防止 catalog 读/导入/导出只依据 raw 而忽略 typed 已知字段偏差。
  - 旧迁移检查 AtomicFile base 和 .bak；若仅存在 .bak，仍调用 AtomicFile.openRead() 恢复最后提交的旧数据，而不是误标记为空迁移。
- 新增 Android Room 回归测试源码：BookSource raw 缺失时启用/删除拒绝；raw identity、enabled 或其他已知字段与 typed row 不一致时 catalog 读/导入/导出、启用和删除拒绝；模拟仅存在 legado-book-sources.json.bak 时迁移恢复原书源、future 字段和 migration marker。测试尚未执行。
- 静态核对：检查 setEnabled/remove/validatedRawSources 均调用 typed/raw 一致性校验；迁移识别 .bak 后再调用 AtomicFile.openRead。未运行 Kotlin/Gradle/Android Instrumentation 测试、KSP 或 Room schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：INITIAL_GSON 无类型数字转换编译缺陷与精度回归（0761）

- Task 0761：复核 0752 的 BigDecimal Long 边界修复时发现，`readUntypedValue` 的数值分支在三个 Double 回退分支引用 `number`，但未声明该局部变量。这是明确的 Kotlin 源码编译缺陷，既有 Long 边界测试虽覆盖运行语义，但尚未执行。
- 生产修复：在数字分支从 Gson `JsonPrimitive.asNumber` 取得原始 Number 对象；BigDecimal 仍负责精确判断整数性及 Long 范围，非整数、超出 Long 范围或解析回退时统一使用该 Number 的 `toDouble()`，不经过额外 Double 比较。
- 测试扩展：在既有 Long 上下界、越界和指数测试外，新增 `9007199254740993` 与 `9007199254740993.0`，确认超过 IEEE-754 精确整数范围但仍处于 Long 范围的整数/整值小数都保留精确 Long 值。
- 静态验证：检查数字分支现在声明并使用 `val number = primitive.asNumber`，三个 Double 回退点均有定义来源；检查测试断言覆盖上述两个精度边界输入。未运行 Gradle/JVM/KSP/Android 测试或 schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：SearchBook 批量快照空 raw 保护与模型默认值矩阵（0762–0763）

- Task 0762：审计 `saveSearchBooks` 的同批重复 `bookUrl` 合并。发现批次前项已存在但其 `rawJson` 为空字符串时，旧逻辑只检查 Map 是否存在，不检查 raw 文本是否有效；后续重复项会把空字符串当作已取得的历史快照，跳过 Room 中已持久化 raw extension 的校验/读取。该路径可能丢失已存 future 字段，也可能让同批重复项绕过 typed row 有 raw extension 缺失时的 fail-closed 保护。
- 生产修复：只有非空白的批次 raw JSON 才作为批次前序快照；否则回退读取 Room typed row 与 raw extension，并用 `checkedSearchBookEntity` 核验。缺失/错配仍在同一 `db.withTransaction` 内失败，批次不会部分写入。
- Task 0762 测试：新增 Android Room 回归测试，先保存带 future 字段的 SearchBook，再用两个 `rawJson=""` 的重复 typed 快照更新，断言最后已知字段胜出且原 future 字段保留；随后删除 raw extension，再次执行重复批次，断言 fail-closed 且 typed 数据不变。测试尚未执行。
- Task 0763：逐项对照固定上游 `BookType.kt` 与 `Book.kt` / `SearchBook.kt` 默认值。确认 `BookType.text=8`，所以 Kotlin Book/SearchBook 模型的 `type=8` 正确；Book Room 列的 SQL `defaultValue="0"` 是另一层 schema 语义，不应误改模型默认值。新增 Book、BookChapter、SearchBook、ReadConfig 的省略字段默认值矩阵测试，覆盖 `origin=loc_book`、type、目录/章节布尔与索引、搜索字数默认 -1、阅读配置默认值和 Book.effectiveReadConfig 行为。
- 静态验证：核对上游 BookType 常量为 8；核对新增 SearchBook 逻辑将空白批次 raw 回退 Room 并保持事务边界；核对新增 Room/模型测试源码与登记号。未运行 Gradle/Kotlin/Android Instrumentation 测试、KSP 或 Room schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：Book 级联删除前的 raw 完整性保护（0764）

- 生产实现：在 `LegadoCoreModelStore` 增加 `deleteBook(bookUrl)`。在单一 Room transaction 内读取 Book typed/raw 行并调用完整字段投影校验；再读取该书全部 Chapter typed/raw 行，要求身份键集合完全相等，并逐章调用 `checkedChapterEntity` 校验 JSON 身份及所有已知字段。任一 raw 缺失、孤立或 typed/raw 已知字段不一致时，拒绝执行破坏性删除；通过校验后才调用 Book DAO delete，由既有 FK cascade 一并清理章节和 raw 扩展。
- 测试源码：新增 Android Room 测试，覆盖章节 raw 缺失时父书和章节仍保留、章节 typed/raw 字段分歧时拒绝删除、恢复一致后正常级联清理 Book/Chapter/raw，并验证重复删除返回 false。测试尚未执行。
- 静态核对：检查删除前 Book 全字段校验、Chapter typed/raw 集合相等及逐条投影校验均在同一事务中；检查测试调用 DAO 参数顺序与定义一致。未运行 Gradle/Kotlin/Android Instrumentation 测试、KSP 或 Room schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。

## 2026-12-10 第一阶段补齐：SearchBook 过期清理与 BookSource 删除的级联完整性保护（0765–0766）

- Task 0765：发现 clearExpiredSearchBooks 原本直接按 time 删除 SearchBook typed 行，SQLite FK 会同时级联删除 raw extension，但清理前没有检查 raw 行是否存在、身份是否匹配、已知字段是否与 typed 列一致。这样会把损坏/缺失的未来字段快照静默删除。
- 生产修复：SearchBook DAO 增加按过期边界读取的 olderThan；清理方法在同一 db.withTransaction 中先读取全部待删除行，逐条要求 raw extension 存在并通过 checkedSearchBookEntity 全字段校验，所有行通过后才执行原批量删除。任意一行失败，事务回滚且整批不删。
- 测试源码：新增多条过期 SearchBook 的 Android Room 测试，覆盖缺失一条 raw 时整批保留、另一条 typed/raw 已知字段分歧时整批保留、恢复一致后同时删除 typed/raw。测试尚未执行。
- Task 0766：发现 BookSource 删除仅校验来源自身 typed/raw，就直接删除父行；外键会级联删除该来源所有 SearchBook 与 raw extension。若子记录 raw 缺失或 typed/raw 分歧，原逻辑仍会静默清理不完整记录。
- 生产修复：在同一删除事务中读取来源全部 SearchBook，对每条记录检查 raw extension 存在并通过 checkedSearchBookEntity 完整字段投影校验；全部通过后才删除 BookSource 父行。任一子记录不完整则返回失败，父行和其他子记录均保留。
- 测试源码：新增 BookSource 删除回归测试，覆盖子 SearchBook raw 缺失、typed/raw 已知字段错配时拒绝删除，以及恢复一致后成功级联清理来源、SearchBook 和 raw。测试尚未执行。
- 静态核对：确认两种清理均先完成全量待删除子集校验，再执行父/批量删除，且校验与删除处于单一 Room transaction。新增 Room 测试源码已写入；未运行 Gradle/Kotlin/Android Instrumentation、KSP 或 schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。

## 2026-12-10 第一阶段补齐：AtomicFile 迁移备份顺序、事务失败恢复与 FK 安全（0767–0769）

- Task 0767：发现 migrateLegacyOnce 在读取字节后、解析 JSON 之前就创建一次性 legado-book-sources.json.pre-room.bak。若第一次遇到损坏 JSON，失败输入会永久占用备份槽；用户修复原文件后，成功版本不会被备份。
- 生产修复：先完成 legacy bytes 解码、BookSource codec 验证、重复 sourceId 最后快照收敛及 BookSource codec/model 解码验证，再创建 pre-Room AtomicFile 备份。非法 JSON/无效模型在备份之前失败；有效输入备份仍在 Room 导入事务之前完成。
- 测试源码：扩展 corrupt-input retry 测试，断言首次失败没有创建 pre-Room 备份；修复后重试成功，备份字节与修复后的完整源文件完全一致。未执行。
- Task 0768：新增 SQLite trigger 故障注入测试，在迁移父表插入阶段主动 RAISE(ABORT)。断言有效 legacy 源快照已完成备份，但 Room typed source、raw extension 和 migration marker 全部事务回滚；移除触发器后再次调用迁移成功，future 字段保留，marker SHA-256 等于原始 UTF-8 字节摘要，importedCount 等于去重后来源数。未执行。
- Task 0769：发现 legacy 迁移原本使用 BookSource DAO REPLACE 插入。若 marker 缺失但 Room 已存在同 ID 来源，REPLACE 会触发 book_sources -> searchBooks 的外键级联，可能删除现有搜索结果。
- 生产修复：迁移事务复用 persistInTransaction(..., replaceExisting=false)，已有来源走 UPDATE，新来源才 INSERT；保留既有 raw 快照中的未知字段，并把 legacy 新快照的未知字段合并进来。marker 仍与所有 typed/raw 写入位于同一 Room transaction。
- 测试源码：新增预置 Room BookSource + SearchBook/raw 子记录、再迁入同 sourceId legacy 快照的回归测试，断言 source 已知字段更新、Room 和 legacy 两侧 future 字段保留、SearchBook 及 raw extension 不被级联删除、marker 去重计数正确。未执行。
- 静态核对：迁移顺序现在是读取 AtomicFile generation -> 解码/验证/去重 -> 备份有效原始字节 -> 单一 Room transaction 内 UPDATE/INSERT typed+raw -> 写 marker。未运行 Gradle/Kotlin/Android Instrumentation、KSP 或 schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。

## 2026-12-10 第一阶段补齐：迁移 marker 提交前的 typed/raw 读回校验（0770）

- Task 0770：0769 已将旧来源迁移写入改为 UPDATE/INSERT，并将数据写入与 marker 放在同一事务，但仍需证明 Room 实际写入后的 typed/raw 投影完全一致后才提交迁移完成标记。
- 生产修复：persistInTransaction 完成后、marker insert 之前，在同一 Room transaction 内逐个按 sourceId 重新读取 BookSource typed row 与 raw extension；要求两者都存在，并调用 checkedBookSourceEntity 校验 raw JSON 身份及所有已知字段投影与 typed row 一致。任何缺失或错配都会抛错，回滚全部迁移写入和 marker。
- 测试源码：新增 SQLite AFTER INSERT trigger，在写入 raw extension 后故意篡改 JSON 内 sourceId。断言迁移失败、typed source/raw extension/marker 均不存在；移除 trigger 后重试成功并生成 marker。测试未执行。
- 静态核对：确认 marker 写入严格位于 persistInTransaction 和所有 migrated source readback validation 之后，三者均处于同一 Room transaction。未运行 Gradle/Kotlin/Android Instrumentation、KSP 或 schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：Book 身份替换级联门禁与重复书源导入无损合并（0771–0772）

- **Task 0771：** 审计 `LegadoCoreModelStore.saveBook` 的不同 bookUrl 保存路径。固定上游 `Book` 表有 `(name, author)` 唯一索引；当新 bookUrl 与已有书籍同名同作者时，Room `OnConflictStrategy.REPLACE` 会先删除旧 Book，再通过外键级联删除旧 TOC 和章节 raw 扩展。此前只检查旧 Book 自身 raw JSON，没有在该破坏性 REPLACE 前检查旧章节扩展。
- **生产修复：** 新增 `validateChapterSnapshotBeforeCascade`，在 saveBook 的同名作者身份替换路径中、执行 REPLACE 之前，在同一 Room transaction 内读取旧书全部 Chapter typed/raw 行，要求身份键集合完全相等，并逐条核验 raw JSON 身份和所有已知字段投影。缺失、孤立或已知字段错配均 fail-closed；同 URL 的普通 UPDATE 不触发不必要的 TOC 校验。
- **Task 0771 测试源码：** 新增 Android Room 测试覆盖旧章节 raw 缺失、raw 已知字段与 typed row 分歧时拒绝替换且旧书/TOC 保留；恢复完整数据后仍遵循固定上游 REPLACE 语义，完成身份替换并级联清除旧 TOC。测试未执行。
- **Task 0772：** 审计 `LegadoRoomBookSourceCatalog.importJson` 的重复 sourceId 处理。原逻辑先用 Map 直接让最后一个输入覆盖前项，再把去重结果写入 Room；同批较早 source 快照独有的 future/unknown 字段会在持久化前丢失。
- **生产修复：** importJson 现在按输入顺序逐项合并同 sourceId 的 raw JSON 未知字段，后续快照的已知字段（包括显式 null）仍优先，最后一项继续决定已知字段结果；完成合并后再按 sourceId 去重并走既有 Room 持久化事务。
- **Task 0772 测试源码：** 新增重复来源导入测试，第一项与最后一项分别带有不同 future 字段，断言最终 typed 已知字段来自最后一项、两项未知字段均保留在 raw JSON。测试未执行。
- **静态核对：** 检查 Book REPLACE 前的旧 TOC 读取、身份集合比较、逐行 `checkedChapterEntity` 投影校验及 Room 事务边界；检查 importJson 合并顺序、最终去重和 persist 调用顺序，并检查两项回归测试的断言。未运行 Kotlin/Gradle/Android Instrumentation、KSP 或 Room schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：固定 Gson primitive coercion 与 null/default wire 契约（0773–0774）

- **Task 0773：** 对照固定上游 GsonExtensions.kt 的 StringJsonDeserializer 与 IntJsonDeserializer，补充 INITIAL_GSON 的 primitive coercion 测试源码：数字/布尔 primitive 转 String、对象转 JSON 文本、数值 Int 使用 Number.toInt() 截断，以及非数值 Int 转换为 null。
- **Task 0774：** 补充 omitted 与 explicit null 的区分测试。BookSource.enabledCookieJar 缺省沿用上游 true，显式 null 保留为 null；Book 的 nullable kind/readConfig 在类型投影上均为 null，但 explicit-null 输入必须在无修改导出时保留原始 wire 文本。
- **测试范围：** 新增 2 个 LegadoUpstreamModelsTest JVM 契约测试源码；不改变生产模型实现，不代表已运行或通过。
- **静态核对：** 对照固定上游 GsonExtensions.kt、BookSource.kt、Book.kt 的相关适配器/默认值；检查新增断言与当前 pinned model adapters 对应。未运行 Gradle/Kotlin 测试、Room/KSP/schema export、Android Instrumentation；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：规则 adapter、日期与类型联合语义（0775–0778）

- **Task 0775：** 新增六类 BookSource rule adapter 的 primitive→String、数值 Int 截断和 explicit null 契约矩阵；覆盖 Explore/Search/BookInfo/TOC/Content/Review。
- **Task 0776：** 新增 ReadConfig.startDate 的 ISO 日期字符串、旧版 year/month/day 对象、非法日期/错误 JSON 类型回退 null，以及编辑后 ISO 日期序列化测试。
- **Task 0777：** 新增 BookSource 构造字段完整缺省矩阵，覆盖 enabled/enabledExplore/cookie jar、响应时间、规则 nullable 字段、事件监听与自定义按钮默认值。
- **Task 0778：** 对照固定上游 constant/BookType.kt 与 BookSourceType.kt，增加 `LegadoBookType` bit flag 常量、`ALL_BOOK_TYPE` / `ALL_BOOK_TYPE_LOCAL` union mask 和 `sameBookTypeLocal`；增加 `LegadoBookSourceType` 独立来源类别常量。测试覆盖混合 media/local/status/archive 位、mask 比较和 source category 与 Book media flag 不混淆。
- **验证边界：** 新增 5 个 JVM 契约测试源码；未运行 Gradle/Kotlin 测试。类型常量静态对照固定上游文件；Room/KSP/schema export/Instrumentation 仍未执行；未启动 Actions、未改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：四类模型默认值与 Room mapper 字段完整性守卫（0779–0780）

- **Task 0779：** 对照固定上游 `Book.kt`、`BookChapter.kt`、`SearchBook.kt` 和 `BookType.kt`，新增 Book/Chapter/SearchBook/ReadConfig 构造默认值矩阵；明确 `Book.readConfig == null` 时 `effectiveReadConfig()` 返回 `useGlobalAudioSkip=true` 的运行时 fallback，而 ReadConfig 自身缺省仍为 false；增加 `loc_book` 与 `webDav::` 固定来源标识常量。新增 4 个 JVM 契约测试源码，未执行。
- **Task 0780：** 新增 app 层反射契约测试，比较四类上游模型与对应 Room entity 的持久字段集合（排除 static/transient/synthetic 字段），让新增模型属性未进入 Room 列/mapper 时在契约测试中显式失败。新增 1 个 JVM 测试源码，未执行。
- **验证边界：** 静态对照固定上游 `BookType.kt`、`BookSourceType.kt`、`Book.kt`、`BookChapter.kt`、`SearchBook.kt`、`ReadConfig`；核对新增断言和生产 mapper/entity 声明。未运行 Gradle/Kotlin/JVM/Room Instrumentation、KSP 或 schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：六类书源规则空对象默认值（0781）

- **Task 0781：** 新增固定上游六类 BookSource rule 的空对象解码契约测试，覆盖 Explore、Search、BookInfo、TOC、Content、Review；将解码结果与各规则 Kotlin 构造默认值逐项比较，并明确 `Review.enabled=false`、`Content.maxBatchSize=null`。不改变生产规则模型或 converter。
- **测试范围：** 新增 1 个 JVM 契约测试源码；未执行。
- **验证边界：** 仅静态检查模型构造字段和新增断言；未运行 Gradle/Kotlin/JVM/Room Instrumentation、KSP 或 schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：嵌套 transient 元数据、mapper 双向值映射与数据库重开（0782–0784）

- **Task 0782：** 修复 `checkedBookSourceEntity` / `checkedBookEntity` 的 typed/raw 投影比较。Room TypeConverter 读取嵌套规则和 ReadConfig 时会为各自的 transient `rawJson` 保存列原文；从父 BookSource/Book JSON 解码时，嵌套 transient `rawJson` 默认为空。此前直接比较 data class 会把这类非 wire、非 Room 业务字段差异误判为 typed/raw 不一致。新增比较前归一化函数，仅将六类规则和 ReadConfig 的 transient `rawJson` 置空；所有已知字段仍严格比较。新增 Android Instrumentation 回归覆盖规则读取/导出/启用状态更新、Book ReadConfig 编辑与 future 字段保留，未执行。
- **Task 0783：** 将 0780 的字段集合检查升级为实际双向 mapper 值映射测试：对 BookSource、Book、BookChapter、SearchBook 的每个非 static/transient/synthetic 字段，检查 model→Room Entity 与 Entity→model 的字段名集合和值完全一致。新增 1 个 JVM 契约测试源码，未执行。
- **Task 0784：** 新增文件型 Room 数据库 close/reopen Instrumentation 测试，持久化 Book.ReadConfig/ParagraphAnchor future 字段、BookSource ruleSearch future 字段及父对象 future 字段；重开后读取/导出并核对所有字段。扩展内存数据库回归：编辑 `reverseToc` 与 ParagraphAnchor.chapterPosition 后，验证未知的 ReadConfig/ParagraphAnchor/Book 字段保留。新增 2 个 Android Instrumentation 测试源码，未执行。
- **修改文件：** `LegadoCoreRoomStore.kt`、`LegadoCoreRoomContractTest.kt`、`LegadoCoreRoomPersistenceTest.kt`、本快速入口、总清单和第三类简表/索引。
- **验证边界：** 仅完成源码静态核对、diff 路径核对和测试断言结构检查；未运行 Gradle/Kotlin/JVM/Android Instrumentation、KSP 或 Room schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：Room converter legacy wire 与错误输入矩阵（0785–0789）

- **Task 0785：** 在 app Room 契约测试中新增六类规则列 legacy JSON-string 输入矩阵。分别覆盖 Explore/Search/BookInfo/TOC/Content/Review，验证字符串内 JSON 的空白/原文进入 transient rawJson、无修改写回精确保留；编辑各自一个已知字段时，嵌套 future 字段仍保留。测试未执行。
- **Task 0786：** 六类规则列 converter 增加统一错误输入矩阵，覆盖损坏 JSON、数组、数字、布尔、普通字符串根及 JSON null；与 pinned rule adapter 的 null/fail-closed 语义对齐。测试未执行。
- **Task 0787：** ReadConfig Room converter 增加精确空白 JSON no-op round-trip 测试，并在编辑 dailyChapters 与 ParagraphAnchor.chapterPosition 后验证 ParagraphAnchor 内部和 ReadConfig 顶层 future 字段均保留。测试未执行。
- **Task 0788：** ReadConfig Room converter 增加 null、JSON null、损坏 JSON、数组、数字、布尔及字符串根输入矩阵；这些输入映射为无 per-book ReadConfig override。测试未执行。
- **Task 0789：** 新增 Android Room 集成回归，使用 legacy JSON-string 规则写入 BookSource typed/raw 两表，经 catalog 读取、导入覆盖已知规则字段、再导出，验证规则 future 字段和父 BookSource future 字段均保留。测试未执行。
- **修改文件：** `LegadoCoreRoomContractTest.kt`、`LegadoCoreRoomPersistenceTest.kt`、`LegadoUpstreamModelsTest.kt`（移除误放在 integration-contract 模块的 Room-only 测试，保持模块依赖方向），本快速入口、总清单和第三类简表/索引。
- **源码测试规模：** integration-contract 模型测试 51 个；app Room JVM 契约测试 14 个；Android Room Instrumentation 测试 36 个。它们是源码中的方法数，不代表执行或通过。
- **验证边界：** 静态核对测试归属模块、导入、JSON fixture、方法结构与文件边界；未运行 Gradle/Kotlin/JVM/Android Instrumentation、KSP 或 Room schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：修正嵌套 transient 比较两侧归一化（0790）

- **Task 0790：** 复核 0782 后发现比较表达式只将 Room Entity 一侧的嵌套 transient `rawJson` 归一化，而 `LegadoRoomEntityMapper.book(decoded)` / `bookSource(decoded)` 生成的模型侧仍保留父 JSON 解码出的嵌套原始文本；因此仍会在嵌套 rawJson 非空时误判 typed/raw 不一致。新增 `LegadoBook` 与 `LegadoUpstreamBookSource` 的模型侧归一化，并在 Book/BookSource 两边都仅清空 ReadConfig/六类规则的 transient rawJson，再比较所有业务字段。Chapter/SearchBook 无嵌套模型 rawJson，不改变其校验。
- **回归覆盖：** 0789 Android Room 测试使用 legacy JSON-string rule，经 Room 插入/读取、catalog import 覆盖和 export，正好覆盖 BookSource 模型侧/Entity 侧 rawJson 表示不同的情况；0784 与 0782 的 Book ReadConfig/普通规则路径也继续覆盖。新增生产修复 1 个文件；测试源码尚未执行。
- **验证边界：** 静态检查两侧归一化调用和 Kotlin 结构；未运行 Gradle/Kotlin/Android Instrumentation、KSP 或 schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：Room 批量写入中途失败的双表事务回滚（0791–0792）

- **Task 0791：SearchBook 批量写入回滚。** 先持久化一条既存 SearchBook（带 future 字段），安装 SQLite BEFORE INSERT trigger，在批次第二条记录触发 ABORT；同批次第一条更新先执行后，验证事务整体回滚：既存 typed 行恢复原名称、raw JSON 恢复旧 future 字段，失败的新书 typed/raw 两表均不存在。测试未执行。
- **Task 0792：BookSource 批量导入回滚。** 先导入既存来源（带 future 字段），安装 SQLite BEFORE INSERT trigger，在批次第二个来源触发 ABORT；导入批次先更新既存来源后失败，验证 catalog 返回 EngineResult.Failure，整个批次回滚，既存来源 typed/raw 均保留旧名称和 future 字段，失败来源 typed/raw 两表均不存在。测试未执行。
- **目的：** 将此前对 `withTransaction` 的源码审查提升为实际 SQLite 故障注入回归，覆盖 SearchBook 与 BookSource 两条独立写链的 typed/raw 一致提交边界。
- **修改文件：** `app/src/androidTest/java/app/badcat/client/storage/LegadoCoreRoomPersistenceTest.kt`，本快速入口、总清单和第三类简表/索引。
- **源码测试规模：** Android Room Instrumentation 测试 38 个；Room JVM 契约测试 14 个；上游模型契约测试 51 个。仅为源码方法数量，未执行。
- **验证边界：** 静态检查新增 trigger SQL、断言、导入和 Kotlin 结构；未运行 Gradle/Kotlin/Android Instrumentation、KSP 或 schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：BookSource 状态切换双表写入失败回滚（0793）

- **Task 0793：** 新增 Android Room 故障注入回归。先导入 enabled=true 且带 future 字段的 BookSource；安装 SQLite BEFORE INSERT trigger，让 `setEnabled(false)` 中的 typed `UPDATE` 已完成后，raw extension `INSERT` 抛出 ABORT。断言 API 返回 EngineResult.Failure，导出仍为 enabled=true，Room typed 行仍为 true，raw JSON 中的 future 字段保持原值。验证状态更新的 typed/raw 双表写入处于同一事务。
- **修改文件：** `app/src/androidTest/java/app/badcat/client/storage/LegadoCoreRoomPersistenceTest.kt`，本快速入口、总清单和第三类简表/索引。
- **源码测试规模：** Android Room Instrumentation 测试 39 个；Room JVM 契约测试 14 个；上游模型契约测试 51 个。仅为源码方法数量，未执行。
- **验证边界：** 静态检查 trigger SQL、断言和 Kotlin 结构；未运行 Gradle/Kotlin/Android Instrumentation、KSP 或 schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：修复 legacy rule 解码并扩展四类模型事务回滚（0794–0797）

- **Task 0794：修复六类 Room rule legacy JSON-string 解码。** `decodeBookSourceRuleColumn` 已解析出外层 JSON string 内的 `raw`，但六个分支仍调用 `gson.fromJson(json, ...)`，将外层字符串 token 传给对象适配器，导致合法双重编码旧规则解码失败并返回 null。六类 Explore/Search/BookInfo/TOC/Content/Review 统一改为 `gson.fromJson(raw, ...)`；rawJson 仍保存内层原文，普通对象输入路径不变，损坏内层 JSON 继续 fail-closed。对照固定上游 GsonExtensions.kt 的 `GSON.fromJsonObject` 和 BookSource.kt 的六类 Room converter。
- **Task 0795：** 新增上游模型契约测试，直接覆盖六类规则列 JSON-string 解包、内层空白/文本精确保留，以及损坏内层 JSON 的 fail-closed。
- **Task 0796：** 新增 Book `saveBook` SQLite 故障注入测试：typed UPDATE 后 raw 扩展 INSERT 触发 ABORT，验证原书名、父模型 future 字段及 raw 扩展恢复。
- **Task 0797：** 新增 `replaceBookAndChapters` 故障注入测试：新父书/章节 typed 写入及旧目录删除后，chapter raw 扩展 INSERT 触发 ABORT；验证事务回滚恢复原父书、原目录、原章节 future 字段及父模型 future 字段。
- **修改文件：** `integration-contract/src/main/kotlin/app/badcat/engine/LegadoUpstreamModels.kt`、`integration-contract/src/test/kotlin/app/badcat/engine/LegadoUpstreamModelsTest.kt`、`app/src/androidTest/java/app/badcat/client/storage/LegadoCoreRoomPersistenceTest.kt`，快速入口、总清单和第三类简表/索引。
- **源码测试规模：** Android Room Instrumentation 41 个；Room JVM 契约 14 个；上游模型契约 52 个。仅为源码方法数，均未执行。
- **验证边界：** 静态检查六个规则分支均从内层 `raw` 解码，检查新增 SQLite trigger、future 字段回滚断言和 Kotlin 结构；未运行 Gradle/Kotlin/JVM/Android Instrumentation、KSP 或 schema export；未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：严格对齐 Gson 边界并修复嵌套快照丢失（0798–0800）

- **Task 0798：** 对照固定上游 `GsonExtensions.kt` 的 `MapDeserializerDoubleAsIntFix.read()`，发现 0752 使用 BigDecimal 精确判断虽然改善了数学精度，却偏离 pinned 上游的 `ceil(num.toDouble()) == num.toLong().toDouble()` 行为。改回上游算法，保留 Long 边界/超范围 Double 回退；新增近整数舍入与极小指数下溢夹具（例如 `3.0000000000000001`、`1e-1000`），锁定上游实际行为。
- **Task 0799：** 对照六类上游 Rule 的 `jsonDeserializer`，发现 primitive 分支针对所有 JsonPrimitive 调用 `INITIAL_GSON.fromJson(json.asString, Rule)`，本地却只接受 JSON string、把数值/布尔 primitive 直接当 null。现对齐上游分派：object 直接解码，任何 primitive 都按 `asString` 再解码，array/null 返回 null；因此 BookSource 顶层规则数值/布尔输入按上游失败，Room converter 外层捕获后返回 null。新增上游模型边界回归。
- **Task 0800：** 修复 `encodeLossless(rawJson="", parent)` 直接 `gson.toJson(parent)` 时忽略嵌套 rule/ReadConfig 的 transient rawJson、丢失嵌套 future 字段的问题。新增 `encodeFreshModel`：序列化新父对象后，逐个对带 rawJson 的嵌套模型递归走 lossless 编码，再回填 JSON 树；新增 BookSource 嵌套规则和 Book ReadConfig 已知字段修改/future 字段保留测试。
- **修改文件：** `integration-contract/src/main/kotlin/app/badcat/engine/LegadoUpstreamModels.kt`、`integration-contract/src/test/kotlin/app/badcat/engine/LegadoUpstreamModelsTest.kt`，以及快速入口、总清单、第三类索引和 CI 简表。
- **源码测试规模：** 上游模型契约 54 个 `@Test`；Room JVM 契约 14 个；Android Room Instrumentation 41 个。仅为源码数量，均未执行。
- **验证边界：** 静态复核固定上游 `GsonExtensions.kt`、BookSource 六类 Rule adapter 和本地实现；核对新增回归源码与函数调用。未运行 Gradle/Kotlin/JVM/Android Instrumentation、KSP 或 Room schema export；`app/schemas` 目录目前不存在。未启动 Actions、未修改 workflow、未构建 APK、未进入第二层验收。第一阶段仍未完成。


## 2026-12-10 第一阶段验证阻塞修复：HTTP transport 编译错误（0801–0802）

- **Run #5790 / Actions ID `48499839177`：** 本轮普通 GitHub 文件提交误触发原有 `push` 工作流（此前 9 个被仓库 concurrency 自动取消；按用户规则不保留已取消运行）。最新运行在 `:integration-contract:compileKotlin` 失败，编译器报 `OkHttpSourceRequestClient.kt:57` 的 `EngineResult<SourceHttpResponse>` / `Any` 返回类型不匹配。该错误是 try 表达式中 `while(true)` 与内部 `return` 混合导致的表达式类型推断问题。
- **Task 0801：** 将 HTTP 重试逻辑改为先读取初始响应，再按 retryCount/status 条件循环更新响应，最后显式返回 `EngineResult.Success(parsed)`；不改变原重试条件、重试次数和响应消费关闭行为。
- **Task 0802：** 新增本地 ServerSocket 回归，第一请求返回 503，第二请求返回 200，验证执行两次且最终返回 Success。测试源码未执行。
- **工作流边界：** Run #5790 在 contract 模块编译阶段停止；contract unit tests 未开始，Rhino tests、APK assemble、APK upload、live-source probes 全部 skipped，因此本次未产出 APK。为避免继续误触发，后续文档提交均使用 `[skip ci]`；没有修改 workflow，也没有手动取消运行。
- **验证状态：** 0801 修复尚未重新编译，0802 回归尚未执行。Room Android Instrumentation、KSP 和 Room schema export 仍未执行。第一阶段不能标记完成；当前完整 workflow 同时包含 APK 和 live probes，未经明确授权不重跑。


## 2026-12-10 第一阶段 Rule 模型字段守卫（0803）

- **Task 0803：** 对照固定上游 `ExploreRule`、`SearchRule`、`BookInfoRule`、`TocRule`、`ContentRule`、`ReviewRule` 六个构造器，新增反射字段集合契约测试；排除 transient/rawJson、static 与 synthetic 字段，只校验实际持久字段名称。
- **目的：** 上游新增/重命名任一规则字段时，契约测试应立即暴露模型投影漏字段，避免未知字段虽可保留在 raw JSON、但无法进入 typed 模型/Room 列映射。
- **变更文件：** `integration-contract/src/test/kotlin/app/badcat/engine/LegadoUpstreamModelsTest.kt`。
- **验证状态：** 已静态逐项比对固定上游六个 Rule 构造器与新增字段集合；新增测试源码尚未执行。未启动 Actions、未修改 workflow、未构建 APK。第一阶段仍未完成。


## 2026-12-10 第一阶段 Rule 模型字段类型守卫（0804）

- **Task 0804：** 新增六类 Rule 投影字段 Java 类型契约测试；Explore/Search/BookInfo/TOC 字段要求 String，ContentRule 的 maxBatchSize 要求 nullable Integer，其余字段 String；ReviewRule 的 enabled 要求 primitive boolean，其余字段 String。
- **目的：** 与 0803 字段名称守卫配套，防止同名字段被误声明成不同 Java 类型，导致固定 Gson coercion、Room converter 或上游模型互操作出现静默偏差。
- **变更文件：** `integration-contract/src/test/kotlin/app/badcat/engine/LegadoUpstreamModelsTest.kt`。
- **验证状态：** 已静态对照固定上游六类 Rule 构造器字段类型；新增测试源码尚未执行。未启动 Actions、未修改 workflow、未构建 APK。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：核心模型字段类型守卫（0805）

- 对固定上游 revision `330e606c4d57e08adc056ff8ab7a4132c784da9a` 的 BookSource、Book、BookChapter、SearchBook、ReadConfig、ParagraphAnchor 构造字段，新增 Java 持久字段类型对照测试。
- 类型矩阵明确区分 primitive 与 nullable boxed 类型（例如 `enabledCookieJar: Boolean?`、ReadConfig 的 nullable Int、BookChapter 的 nullable Long），并核对规则模型/ReadConfig/ParagraphAnchor 嵌套字段类型。
- 对 `ReadConfig.manualReplaceRuleIds` 额外检查泛型参数必须为 `Long`，防止 raw List 类型表面匹配但元素类型漂移。
- 静态对照固定上游源码完成；该测试仅新增源码，尚未执行。此前 0801 编译修复仍未重新编译，Room Instrumentation、Gradle、KSP 和 schema export 仍未验证。
- 本批仅更新模型契约测试与必读文档；未改生产运行代码、未启动/取消 Actions、未修改 workflow、未构建 APK，第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：rawJson 运行时快照与 wire JSON 隔离（0806）

- 新增 `transientRawSnapshotsNeverLeakIntoFreshUpstreamWireJson`。
- 覆盖新建 BookSource、Book、SearchRule、ReadConfig、ParagraphAnchor 对象的序列化边界：BookSource/Book/Rule/ReadConfig 内部用于保留未知字段和原始文本的 `rawJson` 快照不得作为上游业务 JSON 字段输出；ParagraphAnchor 没有 rawJson 快照，必须只输出固定的 `chapterUrl`、`itemId`、`chapterPosition` 三个字段。
- 同时断言已知规则字段、ReadConfig 属性仍被序列化，嵌套 future 字段继续保留，避免通过整体忽略嵌套对象而产生假阳性。
- 依据固定上游 Gson/模型 transient 语义进行源码静态对照；测试源码尚未执行。当前模型契约测试源码共 58 项，不代表通过数。
- 未改生产代码；未启动/取消 Actions、未修改 workflow、未构建 APK。第一阶段仍未完成，Gradle/KSP/Room schema export 和 Android Instrumentation 仍阻塞。


## 2026-12-10 第一阶段 Room 模型无损导出（0807）

- **生产实现：** `LegadoCoreModelStore` 新增 `exportBooksJson()`、`exportChaptersJson(bookUrl)`、`exportSearchBooksJson(sourceId)`，在单一 Room transaction 快照中读取 typed rows 与 raw JSON extensions。
- **数据保护：** 每条导出记录均先核对 raw 扩展存在、身份键匹配及所有已知字段投影一致；任何缺失/错配均 fail-closed，避免导出静默丢失未来字段。
- **回归源码：** 新增 Room Instrumentation 测试，覆盖 Book/Chapter/SearchBook 导出保留 future 字段，以及 Book raw 扩展缺失时拒绝导出。
- **验证状态：** 仅完成 GitHub 源码审查与静态检查；Instrumentation/Gradle/KSP/schema export 尚未执行。未启动 Actions、未修改 workflow、未构建 APK。第一阶段仍未完成。


## 2026-12-10 第一阶段 JSON 导入闭环补齐（0808）

- **生产实现：** `LegadoCoreModelStore` 新增 `importBooksJson(json)`、`importBookSnapshotJson(bookJson, chaptersJson)`、`importSearchBooksJson(json)`。
- **原子性：** Book 对象/数组先完整解码，再在单一 Room transaction 内逐条写入；任意 typed/raw 写入失败整批回滚。Book+TOC JSON 导入复用现有父子替换事务，并在写入前验证每个章节的 `bookUrl` 与父 Book 一致。SearchBook JSON 导入复用既有批量合并逻辑，保留重复项顺序语义和 future 字段。
- **回归源码：** 新增导入后导出 future 字段往返、错误 TOC 归属拒绝且旧快照不变，以及 Book JSON 批次第二条 raw 写入失败时第一条也整体回滚的 Android Instrumentation 测试。
- **验证状态：** 仅完成 GitHub 源码审查和静态结构核对；新增/既有 Instrumentation、Gradle/KSP/Room schema export 均未执行。未启动 Actions、未修改 workflow、未构建 APK。第一阶段仍未完成。


## 2026-12-10 第一阶段 Book+TOC 一致快照导出（0809）

- **生产实现：** 新增 `LegadoBookSnapshotJson(bookJson, chaptersJson)` 与 `LegadoCoreModelStore.exportBookSnapshotJson(bookUrl)`。在单个 `db.withTransaction` 中读取 Book typed/raw 和全部 Chapter typed/raw，分别执行身份/已知字段投影校验，再输出上游原生 Book 对象 JSON 与 Chapter 数组 JSON。
- **一致性：** 旧的独立 `exportBooksJson()` / `exportChaptersJson()` 仍可用于批量/单独导出；新配对接口为详情/目录备份提供同一数据库快照，避免两个独立事务之间发生目录刷新导致父书和章节来自不同时间点。缺失 Book 或任一 raw 扩展均 fail-closed。
- **回归源码：** 扩展 Room Instrumentation round-trip 用例，使用配对导出验证 Book/Chapter 内容和 future 字段，并检查不存在的 Book 会拒绝导出。测试尚未执行。
- **验证状态：** 仅完成 GitHub 源码审查和静态核对；Gradle/Instrumentation/KSP/Room schema export 未执行。未启动 Actions、未修改 workflow、未构建 APK。第一阶段仍未完成。


## 2026-12-10 第一阶段四类模型完整快照导出（0810）

- **生产实现：** 新增 `LegadoCoreSnapshotJson` 与 `LegadoCoreModelStore.exportCompleteSnapshotJson()`，将 BookSource、Book、BookChapter、SearchBook 四类上游模型 wire JSON 放入一个统一导出结果。
- **一致性与防丢失：** 所有四类 typed rows 与 raw JSON extension 均在同一个 `db.withTransaction` 快照内读取；逐表检查 typed/raw 身份键集合完全一致，并对每条记录校验身份及全部已知字段投影。缺失、孤立或分歧数据均 fail-closed；输出仍保持四类模型各自原生 JSON 数组结构，future/unknown 字段由 raw 快照保留。
- **DAO 补齐：** 为 Chapter、SearchBook 及三类 raw extension DAO 增加全量读取入口，供统一快照审计/导出使用；未改数据库 schema/version。
- **回归源码：** 新增 Android Instrumentation 用例，先导入带 future 字段的书源、Book、Chapter、SearchBook，再从统一接口导出并逐类断言 future 字段仍存在；随后分别删除四类 raw extension，断言任一类缺失都会阻止完整导出，并恢复原始扩展。
- **验证状态：** 已完成 GitHub 源码静态检查与变更路径核对；新增 Instrumentation 测试尚未执行，Gradle/KSP/Room schema export 尚未执行。未启动/取消 Actions、未修改 workflow、未构建 APK。第一阶段仍未完成。


## 2026-12-10 第一阶段 typed/raw 孤立扩展完整性修复（0811）

- **BookSource DAO 全量查询：** 修复 `LegadoBookSourceRawDao.all()` 使用 `INNER JOIN book_sources` 的缺陷。原查询只返回能匹配父行的 raw extension，孤立 raw 行被过滤，导致 typed/raw 身份集合比较产生假一致。改为直接扫描 raw 表；`validatedRawSources()` 显式比较两侧身份集合，并按 typed BookSource 的 customOrder/name 顺序重建返回列表，保持原目录排序。
- **完整快照导出：** `exportCompleteSnapshotJson()` 对 BookSource 采用独立全表 raw 扫描，检查身份集合完全一致后按 typed 目录顺序输出。
- **Book 数据：** 新增全量 Book typed/raw 身份集合校验 helper，并用于 Book 读取、全量导出和 Book+TOC 配对导出；目标 bookUrl 已有 raw-only 行时，普通保存/替换拒绝覆盖。
- **Chapter 数据：** chapters 读取、单书目录导出和 Book+TOC 配对导出均比较所选书籍下 typed/raw 复合身份集合，缺失或孤立行均拒绝；原删除/替换门禁继续保留。
- **SearchBook 数据：** 新增全量 SearchBook typed/raw 身份集合校验 helper，并用于来源搜索结果读取和来源导出；批量写入遇到目标 bookUrl raw-only 行时拒绝覆盖。
- **回归源码：** Room JVM 契约测试检查 BookSource raw DAO 的全量查询不得 INNER JOIN；Android Instrumentation 通过关闭测试连接的 SQLite foreign_keys 注入孤立 raw 行，验证 BookSource catalog/完整导出以及 Book、Chapter、SearchBook 读写/导出路径 fail-closed。测试源码总数：Room JVM 契约 15 项、Android Room Instrumentation 48 项；均未执行。
- **验证边界：** 已完成 GitHub 源码静态核对和 diff 路径检查；未执行 Gradle、Kotlin/JVM、Android Instrumentation、KSP 或 Room schema export；未启动/取消 Actions、未修改 workflow、未构建 APK。第一阶段仍未完成。


## 2026-12-10 第一阶段书源删除的 SearchBook 完整性门禁（0812）

- **问题定位：** `LegadoRoomBookSourceCatalog.remove(sourceId)` 原本只遍历 `searchBooks().bySource(sourceId)` 返回的 typed 子行。若 SQLite 外键异常关闭、外部损坏或中断恢复留下 raw-only SearchBook 扩展行，该行不会出现在 `bySource()` 结果中；删除书源时就可能留下与父书源脱离的孤立 raw 数据。
- **生产修复：** 删除前在同一 Room transaction 中全量读取 SearchBook typed rows 与 raw extension rows，比较 `bookUrl` 身份集合；任何缺失/孤立扩展均拒绝删除。随后逐条用 raw JSON 校验模型身份和所有已知字段投影一致，只有完整通过才允许书源外键级联。
- **回归源码：** 扩展 `modelStoreRejectsOrphanedBookChapterAndSearchBookRawRows`，注入 SearchBook raw-only 行后调用书源删除，断言返回 Failure，书源 typed 行和原有搜索结果仍保留，孤立 raw 行也未被误清理。
- **验证状态：** 生产逻辑与测试源码已提交；Android Instrumentation、Gradle/KSP/Room schema export 均未执行。未启动/取消 Actions、未修改 workflow、未构建 APK。第一阶段仍未完成。


## 2026-12-10 第一阶段孤立 raw-only 父记录删除门禁（0813）

- **Book 删除缺陷：** `LegadoCoreModelStore.deleteBook` 原先先查询 typed Book；不存在即返回 `false`。若 SQLite 外键被关闭或数据库被外部损坏，`legado_book_raw` 可能仍存在，调用方会误以为删除已安全完成。
- **BookSource 删除缺陷：** `LegadoRoomBookSourceCatalog.remove` 同样在 typed BookSource 不存在时提前返回 `false`，未检查 raw-only source extension。
- **生产修复：** Book 删除只有在 typed parent、Book raw、关联 Chapter typed rows 和 Chapter raw rows 全部不存在时才返回 false；只要存在孤立扩展/章节数据就 fail-closed。BookSource 删除在 typed parent 缺失时检查 source raw extension，孤立行拒绝作为 no-op。
- **回归源码：** 扩展 `modelStoreRejectsOrphanedBookChapterAndSearchBookRawRows`，注入 raw-only Book 后断言 `deleteBook` 失败；扩展 `completeSnapshotAndCatalogRejectOrphanedBookSourceRawRows`，注入 raw-only BookSource 后断言 `remove` 失败且原 raw 行保留。测试仍是已有两项 Instrumentation 用例的扩展，测试总数不变。
- **验证状态：** 代码及测试源码已提交；Gradle/Instrumentation 未执行。未启动/取消 CI、未修改 workflow、未构建 APK。第一阶段未完成。


## 2026-12-10 第一阶段书源覆盖导入级联完整性门禁（0814）

- **问题定位：** `LegadoRoomBookSourceCatalog.persistInTransaction` 的书源覆盖导入使用 Room `REPLACE`。该操作先删除既有 BookSource 父行，SQLite 会级联删除其 SearchBook typed 子行及 raw 扩展；此前覆盖导入未像删除入口一样校验 SearchBook typed/raw 完整性，可能在损坏数据状态下静默丢失/遗留扩展。
- **生产修复：** 对已存在书源执行覆盖导入前，在同一 Room transaction 内读取 SearchBook typed/raw 全表，比较 `bookUrl` 身份集合，并逐条验证 raw JSON 身份与全部已知字段投影；任一缺失、孤立或错配均拒绝覆盖。状态更新仍走 UPDATE，不触发父行级联。
- **回归源码：** 扩展既有 `modelStoreRejectsOrphanedBookChapterAndSearchBookRawRows`，注入 SearchBook raw-only 行后执行同 sourceId 覆盖导入，断言返回 Failure，原书源名称、typed SearchBook 和孤立 raw 行均保留；测试方法总数不变。
- **验证状态：** 仅提交生产源码与 Instrumentation 测试源码；Gradle/Instrumentation/KSP/Room schema export 未执行。未启动/取消 Actions、未修改 workflow、未构建 APK。第一阶段仍未完成。


### 2026-12-10 Legado BookSource 级联删除校验范围修正（0815）

- 复核 0812 为防止 SearchBook raw-only orphan 被级联遗留而加入的删除前检查，发现其全局比较所有 SearchBook typed/raw 身份集合，会让其他书源的无关损坏记录阻断当前书源删除，超出了本次 destructive operation 的影响范围。
- 生产修正：删除前仍在同一 Room transaction 内校验当前 source 的 typed SearchBook 子集，以及 raw JSON 中 `origin` 指向当前 source 的扩展记录；两侧身份集合必须一致，且每条 typed/raw 必须通过完整已知字段投影检查。属于其他来源的合法 raw-only orphan 不再阻断当前来源删除；raw JSON 损坏或无法识别归属时继续 fail-closed。
- 回归测试源码：当前来源 raw-only SearchBook orphan 必须阻止删除并保留父来源；移除该故障行后，当前来源正常 typed/raw 子记录随 FK cascade 同步删除；另一来源 raw-only orphan 不阻断当前来源删除且仍被保留。
- 验证状态：源码和测试已提交；Android Instrumentation、Gradle、KSP、Room schema export 均未执行。未启动/取消 Actions、未修改 workflow、未构建 APK。第一阶段仍未完成。


### 2026-12-10 BookSource 缺失父行时的 SearchBook 孤儿保护（0816）

- 继续审计 `remove(sourceId)` 的幂等删除分支。发现当 BookSource typed parent 与 raw extension 都缺失时，原逻辑直接返回 `false`，没有确认是否仍存在 `origin=sourceId` 的 SearchBook 子记录；在外部 SQLite 绕过 FK 的损坏状态下，会把孤儿子记录误判为安全 no-op。
- 生产修正：抽取按上游 SearchBook raw JSON `origin` 识别来源子集的校验函数。缺失父行时，必须同时确认该来源 typed SearchBook 和 raw-only SearchBook 子记录均为空；有任何子记录即 fail-closed。正常删除路径复用同一来源范围校验，检查 typed/raw identity set 和已知字段投影。
- 回归测试源码：注入不存在父来源但仍存在 typed/raw SearchBook 子记录，验证删除失败且数据保留；同时保留 0815 的当前来源 raw-only 子记录拒删、其他来源 orphan 不阻断，以及正常 FK cascade 清理断言。
- 验证状态：源码和测试已提交；Android Instrumentation、Gradle、KSP、Room schema export 未执行。未启动/取消 Actions、未修改 workflow、未构建 APK。第一阶段仍未完成。


### 2026-12-10 BookSource 覆盖导入的级联校验按来源隔离（0817）

- 复核 0814 的 BookSource 覆盖导入保护时发现，它虽然避免重复全表扫描，但仍通过全局 SearchBook typed/raw 集合校验；其他来源的 raw-only orphan 会阻断当前导入批次，校验范围仍大于 REPLACE 的实际影响范围。
- 生产修正：覆盖导入先确定本批次中确实已存在、会被 REPLACE 的 sourceId 集合，再逐来源复用 0815/0816 的 SearchBook 子集完整性校验。当前来源 typed 子集与 raw JSON `origin` 归属子集必须身份一致，并逐条检查已知字段投影；其他来源的孤立 raw 记录不阻断当前来源覆盖。raw JSON 无法解析或无法识别 owner 时继续 fail-closed。
- 回归测试源码：在另一个来源存在 raw-only SearchBook orphan 的情况下，当前来源覆盖导入仍成功且保留其 typed/raw 搜索子记录；后续正常删除仍验证 cascade 行为。测试未执行。
- 验证状态：源码和测试已提交；Android Instrumentation、Gradle、KSP、Room schema export 未执行。未启动/取消 Actions、未修改 workflow、未构建 APK。第一阶段仍未完成。


### 2026-12-10 BookSource 导入与旧迁移拒绝 raw-only 孤立身份（0818）

- 审计 `persistInTransaction` 发现此前只拒绝“typed BookSource 存在但 raw extension 缺失”，却允许“typed parent 缺失、raw extension 存在”的反向不一致。该路径会把 raw-only orphan 当作可合并的旧快照，并在导入/legacy migration 时重新创建父记录、覆盖扩展行；与删除路径的 fail-closed 规则不一致，也可能把损坏数据库状态静默重新挂接。
- 生产修正：要求 `(existingEntity == null) == (existingRawRow == null)`；任一方向身份不一致均拒绝写入，正常存在的旧记录仍逐字段校验 typed/raw 后合并未知字段。该门禁同时保护 BookSource 导入、状态相关写入复用路径和 AtomicFile legacy migration。
- 回归测试源码：使用 SQLite FK bypass 注入 raw-only BookSource 扩展，再提供同身份 legacy JSON；断言迁移失败、typed parent 不被重新创建、原始 raw JSON 原文不变、migration marker 不提交。
- 同时强化 0817 覆盖测试：在制造无关来源 raw-only orphan 后恢复 FK enforcement，再执行目标来源 REPLACE，断言正常级联删除目标来源 SearchBook typed/raw，同时保留无关来源孤立 raw 行。
- 当前 Android Room Instrumentation 测试源码共 49 项；Room JVM 契约测试源码 15 项；模型契约测试源码 58 项。以上均为源码数量，不是执行结果。
- 验证状态：源码已推送；本轮未执行 Gradle/Android Instrumentation/KSP/Room schema export，未启动 Actions、未修改 workflow、未构建 APK。第一阶段仍未完成。


### 2026-12-10 新书源导入/迁移拒绝重新挂接孤儿 SearchBook（0819）

- 继续审计 BookSource 的新增父记录路径。发现当某来源的 BookSource 父行不存在、但外部 SQLite 绕过 FK 后仍留有 `SearchBook.origin` 指向该来源的 typed/raw 子记录时，普通导入或 AtomicFile migration 插入父行会让这些孤儿搜索记录重新变成可见的关联数据，形成未经用户确认的隐式重新挂接。
- 生产修正：`persistInTransaction` 在新增父来源前，按本批次全部新 sourceId 一次性扫描 SearchBook typed/raw 子记录；只要存在任何归属该来源的子记录，或 raw JSON 归属无法安全识别，就拒绝创建父行。覆盖导入已有父来源仍沿用 0815/0817 的级联影响范围校验；新来源批量检查只扫描一次，避免大批量导入按来源重复全表扫描。
- 回归测试源码：新增普通书源导入拒绝孤儿 SearchBook 重新挂接测试，以及 AtomicFile legacy migration 同类拒绝测试；均通过 FK bypass 注入 typed/raw 搜索记录，断言新父行和 migration marker 不创建、原搜索记录保留。
- 当前 Android Room Instrumentation 测试源码共 51 项；Room JVM 契约测试源码 15 项；模型契约测试源码 58 项。以上均为源码数量，不是执行结果。
- 验证状态：生产代码和测试源码已提交；Android Instrumentation、Gradle、KSP、Room schema export 尚未实际执行。未启动/取消 Actions、未修改 workflow、未构建 APK。第一阶段仍未完成。


### 2026-12-10 换源旧 Book 身份完整性门禁（0820）

- 审计 `replaceBookAndChapters(previousBookUrl=...)`，发现目标 Book 的 typed/raw 已校验，但显式 previousBookUrl 只读取 typed parent；若旧身份仅剩 raw extension 或 typed parent 缺 raw extension，路径会将 previous 视为不存在，仍继续写入新 Book/TOC，掩盖损坏身份。
- 生产修正：读取显式 previous URL 时同时读取 Book typed parent 与 raw extension，要求两者同时存在或同时不存在；任一侧孤立即 fail-closed。正常 previous Book 仍由后续完整投影检查。
- 新增 Android Instrumentation 故障注入回归源码，覆盖 previous URL 的 raw-only 与 typed-only 不一致；未执行。

### 2026-12-10 新 Book 父记录拒绝隐式接管孤儿 TOC（0821）

- 继续审计 Book/Chapter FK 生命周期。发现新建 Book 父记录时，SQLite 外部 FK bypass 留下的 Chapter typed/raw 孤儿可能在 `saveBook` 或 `replaceBookAndChapters` 创建父记录后重新变为有效子记录；metadata-only save 甚至没有显式 TOC 输入，却可能隐式接管旧章节。
- 生产修正：当目标 Book typed parent 不存在时，`saveBook` 和 `replaceBookAndChapters` 均要求该目标 bookUrl 下 Chapter typed 与 raw rows 同时为空；有任何孤儿行均拒绝创建父记录。换源时旧 Book 的显式 previousBookUrl 仍可正常迁移，门禁只作用于新目标身份。
- 新增 Android Instrumentation 故障注入回归源码：FK bypass 注入 typed+raw orphan，验证 metadata-only save 失败并保留两表；注入 raw-only orphan，验证完整 Book+TOC replacement 失败且不创建父记录。
- 当前 Android Room Instrumentation 测试源码共 53 项；Room JVM 契约测试源码 15 项；模型契约测试源码 58 项。以上仅为源码方法数，不代表执行或通过。
- 验证状态：本轮完成 GitHub 源码静态复核；Gradle/KSP/Room schema export/Android Instrumentation 尚未执行。未启动 Actions、未修改 workflow、未构建 APK。第一阶段仍未完成。

## 2026-12-10 SearchBook 过期清理补齐 raw-only orphan 门禁（0822）

- **问题定位：** `clearExpiredSearchBooks(before)` 之前只遍历 `searchBooks().olderThan(before)` 返回的 typed 行，并逐条检查对应 raw 扩展。若数据库因外部 FK bypass/损坏而存在 raw-only SearchBook orphan，该行没有 typed `time` 可供过期查询筛选，清理会继续删除其他过期记录而不报告全局 typed/raw 身份集合已损坏。
- **生产修复：** 过期删除前先调用 `validatedSearchBookRawByUrl()`，在当前 Room transaction 中扫描全部 SearchBook typed/raw 行，核对完整身份集合并校验每条 raw JSON 的身份及已知字段投影；只有全量快照一致后才执行过期删除。正常过期记录仍由外键同步清理 raw 扩展。
- **回归源码：** 新增 `expiredSearchCleanupRejectsRawOnlyOrphanOutsideTypedExpiryRows`，先创建有效过期 SearchBook，再关闭 FK 插入没有 typed 父行的 raw-only SearchBook，恢复 FK 后断言清理失败、过期 typed 行未删除、raw-only 原文仍保留。
- **源码统计：** Android Room Instrumentation 测试方法 54 项（从源码 `@Test` 注解计数）；这只是测试源码数量，不是执行数量。
- **验证状态：** 已完成生产/测试源码静态检查与 GitHub 提交；未执行 Gradle、KSP、Room schema export 或 Android Instrumentation；未启动 Actions、未修改 workflow、未构建 APK。第一阶段仍未完成。

## 2026-12-10 AtomicFile 重复书源迁移保留前序未知字段（0823）

- **问题定位：** `migrateLegacyOnce()` 将 legacy JSON 中重复 `sourceId` 记录直接赋值到 `lastWriteWins`，已知字段确实由最后一条胜出，但前序记录中的 future/unknown 字段没有进入最后快照。普通 `importJson()` 已有按输入顺序递归合并逻辑，旧迁移路径却未复用，造成迁移与普通导入语义不一致。
- **生产修复：** legacy migration 遇到重复 `sourceId` 时，使用前一条已合并模型的原始 JSON 作为基线，对当前记录调用 `mergeUnknownFields`；已知字段仍由当前/最后一条记录覆盖，之前记录独有的未知字段递归保留。去重数量和 migration marker 计数仍按唯一 sourceId 计算。
- **回归源码：** 扩展 `legacyMigrationMergesFutureFieldsAcrossDuplicateSourceSnapshotsAndIsIdempotent`：两条相同 sourceId 的记录分别带有 `futureFirst` 与 `futureLast`，断言最终已知名称取 Last、两个 future 字段都保留；原有 marker 幂等与 Room 后续编辑不被 stale legacy 覆盖的断言继续保留。
- **源码统计：** Android Room Instrumentation `@Test` 方法仍为 54 项；本次扩展既有用例，没有新增方法。该数字仅为源码统计。
- **验证状态：** 已完成生产源码与测试源码静态检查并提交；Gradle、KSP、Room schema export、Android Instrumentation 均未执行。未启动 Actions、未修改 workflow、未构建 APK。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：完整快照导出的父子引用完整性（0824）

- 审查固定上游四类模型的 Room 完整快照导出时发现：原实现分别校验四组 typed/raw 身份集合及已知字段投影，但没有验证 Chapter 的 `bookUrl` 一定指向当前 Book 表，也没有验证 SearchBook 的 `origin` 一定指向当前 BookSource 表。
- 当数据库曾在关闭 SQLite foreign-key enforcement 的情况下被外部写入，可能出现 typed/raw 自身完全一致、但父项缺失的孤儿子记录。此前 `exportCompleteSnapshotJson()` 仍可能把这类不完整关系导出成“完整快照”。
- 生产修复：完整导出在映射 Chapter 前核对全部章节父 Book 身份；映射 SearchBook 前核对全部来源父 BookSource 身份。任一父项缺失即 fail-closed，不输出不完整快照。
- 回归测试源码：新增 FK 关闭后分别注入 typed/raw 一致的孤儿 Chapter、孤儿 SearchBook，验证完整快照导出均拒绝。测试尚未执行。
- 修改文件：`LegadoCoreRoomStore.kt`、`LegadoCoreRoomPersistenceTest.kt`、快速入口、总清单、第三类索引和 CI 简表。
- 验证边界：已通过 GitHub 读取确认源代码与测试文件提交；未运行 Gradle、KSP、Room schema export 或 Android Instrumentation；未启动 Actions、未构建 APK。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：孤儿子记录读取与导出 fail-closed（0825）

- 在 0824 父子引用审计基础上继续检查单项 API，发现 `chapters(bookUrl)`、`searchBooks(sourceId)` 及各自 JSON 导出入口只核对 typed/raw 身份与字段投影，未核对其父 Book/BookSource 是否仍存在。若 SQLite 外部写入关闭 FK 后产生孤儿记录，这些 API 仍可能将其作为有效目录/搜索结果返回。
- 生产修复：当查询到子记录时，目录读取/导出必须存在对应 Book；搜索结果读取/导出必须存在对应 BookSource。无子记录时仍允许返回空集合，不改变空查询语义。完整快照导出继续执行全表父子关系门禁。
- 回归测试：扩展 0824 新增的同一 Android Instrumentation 测试方法，分别验证孤儿 Chapter 的读取/导出和孤儿 SearchBook 的读取/导出均失败关闭。测试方法总数不变，当前 Android Instrumentation 测试源码共 55 项；测试未执行。
- 验证边界：GitHub 源码/测试静态复核完成；未运行 Gradle、KSP、Room schema export 或 Android Instrumentation；未启动 Actions、未构建 APK。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：换源时拒绝采用缺失父 Book 的孤儿目录（0826）

- 审查 `replaceBookAndChapters(previousBookUrl=...)` 时发现：若显式指定的旧 Book 已不存在，且其 Book typed/raw 行均不存在，但外部 SQLite 写入曾绕过 FK 留下旧身份 Chapter typed/raw 行，旧逻辑仍会读取这些孤儿章节并按 URL 合并到新书目录。该行为与 `saveBook` / 新 Book 快照创建时拒绝隐式接管孤儿 TOC 的保护不一致，也会让损坏数据被误认为有效换源历史。
- 生产修复：指定 previousBookUrl 后，如果旧 Book 父项不存在，必须同时确认该身份下 Chapter typed 与 raw 集合均为空；任一残留即 fail-closed。旧父项确实存在时，原有 typed/raw 一致性及字段投影校验继续生效；previousBookUrl 未提供时不改变原有换源路径。
- 回归测试：扩展现有 `bookReplacementRejectsMissingPreviousBookRawOrTypedIdentity`，通过关闭 FK 注入孤儿 Chapter typed/raw 对，验证替换失败、新 Book 不创建、孤儿章节原样保留。测试方法总数不变，Android Room Instrumentation 源码仍为 55 项；测试未执行。
- 验证边界：GitHub 生产/测试源码静态复核；未运行 Gradle/KSP/Room schema export/Instrumentation；未启动 Actions、未修改 workflow、未构建 APK。第一阶段仍未完成。


## 2026-12-10 固定上游实体身份相等语义（0827）

- **问题定位：** 直接读取固定上游 `Book.kt`、`BookChapter.kt`、`SearchBook.kt`，确认三类实体分别重写 `equals/hashCode`：Book 按 `bookUrl`、BookChapter 按 `url`、SearchBook 按 `bookUrl`。本地三个投影虽然字段和 JSON 序列化已对齐，却仍使用 Kotlin `data class` 自动生成的全字段相等；同一数据库身份在元数据变化后会被错误视为不同对象，集合去重行为也偏离上游。
- **生产修复：** `LegadoBook`、`LegadoBookChapter`、`LegadoSearchBook` 显式实现固定上游的身份相等与 hashCode；`LegadoSearchBook` 同时实现 `Comparable`，按 `originOrder` 降序排列。不改变 wire JSON、字段映射或 rawJson 保留行为。
- **回归源码：** 新增 `matchesPinnedUpstreamBookChapterAndSearchBookIdentityEquality`，分别验证相同身份但不同元数据仍相等、hashCode 一致、Set 去重，以及 Book 不同 bookUrl 不相等。
- **源码统计：** 模型契约测试 `@Test` 方法 59 项；这是源码数量，不代表执行或通过。
- **验证状态：** 已通过 GitHub 直接读取固定上游源码、生产修改、测试源码和文档的静态核对；未执行 Gradle/Kotlin 测试，未启动 Actions，未修改 workflow，未使用服务器，未构建 APK。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：上游模型身份相等边界测试（0828）

- 对照固定上游 BookChapter.equals 与 SearchBook.equals，扩展 0827 的身份契约测试：章节 URL 不同必须不相等，搜索结果 bookUrl 不同必须不相等；同时保留相同身份、不同元数据仍相等及 hashCode/Set 行为断言。
- 生产模型实现未变化；这是测试边界补齐，不是新运行时功能。
- 模型契约测试方法数仍为 59 项；测试源码尚未执行。未启动 Actions、未修改 workflow、未使用服务器、未构建 APK。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：Book 完整集合读取与 typed/raw 校验（0829）

- **缺口：** `LegadoCoreModelStore` 原有 `book(bookUrl)` 只提供单本读取，调用方若直接使用 DAO `all()` 会绕过 raw JSON 扩展完整性检查；第一阶段缺少受保护的完整 Book 集合读取入口。
- **生产实现：** 新增 `books()`，在单一 Room transaction 中复用全量 `validatedBookRawByUrl()`，先验证 typed/raw 身份集合及所有已知字段投影，再按 Book DAO 的 `order` 排序映射模型，附带原始 raw JSON，保留未知字段。
- **回归源码：** 新增 `completeBookReadReturnsOrderedLosslessRowsAndRejectsMissingRawExtension`，覆盖 DAO 顺序、future Book 字段往返，以及 raw 扩展缺失时整个集合读取 fail-closed。Android Room Instrumentation 测试源码共 56 项；本方法尚未执行。
- **验证边界：** 仅静态复核 GitHub 上的生产代码和测试源码；未运行 Gradle/KSP/Room schema export/Android Instrumentation，未启动 Actions，未使用服务器，未构建 APK。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：Book 与 TOC 原子读取（0830）

- **缺口：** `book(bookUrl)` 与 `chapters(bookUrl)` 各自开启 Room transaction；若调用方连续读取，期间发生目录刷新，可能组合出不同时间点的 Book/TOC。原有 `exportBookSnapshotJson` 只提供 JSON 导出，不提供类型化的原子读取结果。
- **生产实现：** 新增 `LegadoStoredBookSnapshot` 与 `LegadoCoreModelStore.bookSnapshot(bookUrl)`。单一 transaction 内验证全量 Book typed/raw 身份集合、目标 Book 已知字段投影、TOC typed/raw 身份集合及每章已知字段投影；返回同一数据库快照中的 Book 和有序章节。不存在且没有孤立扩展/章节行时返回 null；发现孤立数据时 fail-closed。
- **回归源码：** 新增 `bookSnapshotReadsBookAndOrderedTocAsOneLosslessSnapshot`，覆盖 TOC 顺序、Book/Chapter future 字段保留、空缺书籍返回 null。Android Room Instrumentation 测试源码共 57 项；本方法尚未执行。
- **验证边界：** 仅静态复核 GitHub 生产代码与测试源码；未运行 Gradle/KSP/Room schema export/Android Instrumentation，未启动 Actions，未使用服务器，未构建 APK。第一阶段仍未完成。


## 2026-12-10 第一阶段补齐：SearchBook 单条无损读取（0831）

- **缺口：** 现有 `searchBooks(sourceId)` 只能按来源批量读取；调用方若按 SearchBook 的上游唯一身份 `bookUrl` 取单条记录，直接访问 DAO 会绕过 raw JSON 扩展完整性和来源父项校验。
- **生产实现：** 新增 `LegadoCoreModelStore.searchBook(bookUrl)`。在单一 Room transaction 内先验证全量 SearchBook typed/raw 身份集合及已知字段投影，再读取目标行并确认其 `origin` 对应 BookSource 父项存在，最后映射并保留原始 raw JSON；不存在的记录返回 null。
- **回归源码：** 新增 `singleSearchBookReadReturnsLosslessModelAndNullWhenAbsent`，覆盖来源父项、future 字段无损保留和不存在记录返回 null。Android Room Instrumentation 测试源码共 58 项；本方法尚未执行。
- **验证边界：** 仅静态复核 GitHub 生产代码与测试源码；未运行 Gradle/KSP/Room schema export/Android Instrumentation，未启动 Actions，未使用服务器，未构建 APK。第一阶段仍未完成。


## 2026-12-10 第一阶段 Room owner 与旧数据迁移边界复核（0832）

- **Room 现状校正：** 当前 `LegadoCoreDatabase` 已存在，数据库名 `legado-core-v1.db`、schema version 1，含四个 pinned 核心实体、四张 raw JSON 扩展表和迁移 marker。`FileBookSourceCatalog` 是委托 `LegadoRoomBookSourceCatalog` 的兼容 facade；旧 `legado-book-sources.json` 是一次性 AtomicFile 迁移输入，不是当前 live writer。
- **模型仓储现状：** `LegadoCoreModelStore` 已有 `books()`、`bookSnapshot()`、`searchBook()`、`searchBooks(sourceId)` 及导入/导出入口。Book/Chapter/SearchBook 的统一生产链读写接线尚未完成，属于后续阶段，不重复添加现有 API。
- **旧 Badcat 数据边界：** 收藏/文件夹、阅读进度、书签、历史、Cookie/session/script KV 和正文 cache 仍在原有 owner 中；未迁移到 Room 扩展表。Badcat 的 `(sourceId,bookUrl)`、UUID folderId、WebView 像素 `scrollY`、多 key bookmark 与上游 Book/BookGroup/Bookmark/ReadRecord 语义不等价，必须保留扩展身份并定义映射，不能直接字段复制。
- **原版数据库：** 仓库没有 `hhmss.db` 的 schema 或迁移证据；不得猜表结构或把原版数据库作为当前迁移输入。原版 APK/数据保持只读。
- **验证边界：** 本次仅 GitHub 源码静态审查；未运行 Gradle/KSP/Room schema export/Instrumentation，未启动或取消 Actions，未改 workflow，未构建 APK，未使用服务器。第一阶段仍未完成。
- **下一步：** 继续补齐第一阶段的可验证 schema/model/迁移闭环；在第一阶段完成前不进入 AnalyzeRule。


## 2026-12-10 第一阶段：固定上游四实体字段清单复核（0833）

- 直接读取 pinned revision `330e606c4d57e08adc056ff8ab7a4132c784da9a` 的 `BookSource.kt`、`Book.kt`、`BookChapter.kt`、`SearchBook.kt`，与本地 `LegadoUpstreamModels.kt` 逐项比对构造器持久字段：分别为 33、34、17、18 项，字段名集合一致；现有 `pinnedEntityProjectionFieldNamesMatchUpstreamConstructors` 契约测试也覆盖四类字段集合。
- `app/build.gradle.kts` 已配置 KSP `room.schemaLocation` 指向 `app/schemas`，生产 `@Database` 设置 `exportSchema = true`；但当前仓库树没有 `app/schemas` 生成文件。故 schema export 仍未取得实际产物，不能把静态 manifest 对照当作 Room 生成 schema 的证据。
- 本轮仅 GitHub pinned 上游与本地源码静态比对；未运行 Gradle/KSP/Room schema export/Instrumentation，未启动 Actions、未构建 APK、未使用服务器。第一阶段仍为 PARTIAL / NOT VERIFIED。
- 下一步阻塞：在授权且可用的 GitHub 验证环境中执行受限的第一层 Gradle/KSP/schema 生成与测试；当前 workflow 还会继续 APK assemble/live-source probes，未获单独授权前不启动该 workflow，也不修改 workflow。

## 2026-12-10 第一阶段验证阻塞与入口校正（0834）

- **复核范围：** 刷新 main 并重读五份必读文件；再次静态检查 LegadoUpstreamModels.kt、LegadoUpstreamModelsTest.kt、LegadoCoreRoomStore.kt、收藏/书签/阅读历史 owner 与迁移审计边界。
- **模型/Room 现状：** 四个 pinned 核心实体的字段名/类型守卫、默认值/nullable/primitive coercion、规则嵌套对象、future 字段与原始 JSON 保留、数组原始切片、导入导出及 typed/raw 双表完整性检查已有源码和回归覆盖；不重复添加已有的 books()、bookSnapshot()、searchBook() 等读取 API。
- **当前未关闭项：** 模型契约 59 项、Room JVM 契约 15 项、Android Room Instrumentation 58 项均未执行；KSP/Room schema export 尚无 app/schemas 实际产物。0833 的 33/34/17/18 字段集合比对仅是静态证据，不能替代 Gradle/KSP/Room 实际执行。
- **迁移边界复核：** 当前 Room 迁移只覆盖旧 legado-book-sources.json。Badcat 收藏/文件夹/阅读进度/书签/阅读历史仍由各自 SharedPreferences owner 管理；其身份键、像素 scrollY 和多 key 书签语义不能直接映射为上游模型。原版 hhmss.db 没有仓库 schema 证据，继续只读，不猜表结构。
- **文档修正：** 将 docs/LEGADO-CORE-QUICK-START.md 的“唯一下一步”从过时的 0811 状态更新为当前 0833 后的实际阻塞：取得授权的 Layer-1-only 验证路径、真实 KSP/Room schema 生成和现有测试执行；没有授权前不启动包含 APK/live probes 的 workflow、不改 workflow、不构建 APK。
- **验证边界：** 本轮为 GitHub 源码静态审查与文档入口校正；未运行 Gradle/KSP/Room schema export/Instrumentation，未启动或取消 Actions，未修改 workflow，未构建 APK，未使用服务器。第一阶段仍为 PARTIAL / NOT VERIFIED。
- **唯一下一步：** 继续第一阶段中可由 pinned 上游和现有源码直接证明、且不重复已有覆盖的缺口审查；实际完成门槛仍是获授权的 Layer-1-only 验证与 schema export。不得提前进入 AnalyzeRule。

## 2026-12-10 第一阶段补齐：Android Room Instrumentation 测试清单计数核对（0835）

- 静态统计 `app/src/androidTest` 两个 Room 测试类：`LegadoCoreRoomPersistenceTest` 有 58 个 `@Test` 方法，`LegadoBookSourceMigrationTest` 有 5 个 `@Test` 方法，均使用 AndroidJUnit4，合计 63 项。此前快速摘要的 58 项仅统计核心持久化类，未包含独立书源迁移类；现已校正总数并保留分项。
- `integration-contract` 模型契约测试仍为 59 项；`app/src/test` Room JVM 契约测试仍为 15 项。
- 本轮只检查 GitHub 源码并计数 `@Test` 注解/方法；没有运行 Gradle、KSP、Room schema export、Instrumentation、Actions 或 APK 构建。不能据此宣称测试通过；第一阶段仍被真实执行验证和 `app/schemas` 产物阻塞。



## 2026-12-10 第一阶段补齐：换源替换前校验旧 Book 完整快照（0836）

- **缺口：** `replaceBookAndChapters(previousBookUrl)` 在目标 Book 已存在时，使用目标 Book 作为合并基线；显式 previous Book 虽检查 typed/raw 是否同时存在，却未验证其 raw JSON 的身份及全部已知字段投影，就可能在删除旧父行时触发级联清除损坏快照。
- **生产修复：** 在同一 Room transaction 内，若显式 previous Book 存在，先调用 `checkedBookEntity` 校验 raw JSON 身份与完整已知字段投影；校验失败即中止，目标和旧 Book 均不发生写入/级联删除。
- **回归源码：** 新增 `bookReplacementRejectsDivergentPreviousBookRawWhenTargetAlreadyExists`，覆盖目标 Book 已存在、旧 Book raw 字段与 typed 行分歧时拒绝替换，并断言目标、旧 Book、旧目录及 raw 扩展均保留。Android Room Instrumentation 源码计数更新为 64 项（核心持久化 59 + 书源迁移 5）。
- **验证边界：** 仅提交生产代码与测试源码并静态复核；未执行 Gradle/KSP/Room schema export/Instrumentation，未启动 Actions，未构建 APK，未使用服务器。第一阶段仍为 PARTIAL / NOT VERIFIED。


## 2026-12-11 第一阶段追加：六类规则默认值与 null 兼容矩阵（0840）

- **上游依据：** 固定上游六类规则 `ExploreRule`、`SearchRule`、`BookInfoRule`、`TocRule`、`ContentRule`、`ReviewRule` 的构造器字段均为 nullable 且默认 null；`ReviewRule.enabled` 单独默认为 false。六类自定义 deserializer 对 JSON object 直接解析、对 primitive 按 `asString` 再解析，其他形态返回 null。
- **补齐内容：** 新增单一契约矩阵，覆盖 BookSource 中六类规则属性缺省、六个空对象、六个显式 null、六个 legacy JSON-string `{}`；断言规则整体 null 与空规则对象的差异、各模型默认值、ReviewRule.enabled=false，并验证空对象/显式 null 的原始 BookSource JSON 无修改 round-trip。
- **源码统计：** 模型契约测试源码由 62 项增至 63 项；未执行测试。未启动 Actions、未改 workflow、未构建 APK。第一阶段仍未完成。
## 2026-12-11 第一阶段追加：六类规则模型身份语义（0839）

- **上游依据：** 固定上游 ExploreRule、SearchRule、BookInfoRule、TocRule、ContentRule、ReviewRule 均为普通 Kotlin data class，`equals/hashCode` 只基于其持久构造字段；上游模型不存在本地新增的 `rawJson` 字段。
- **问题：** 本地六类规则投影把 `rawJson` 放在 data class 主构造器中，自动生成的 `equals/hashCode` 会把内部原始 JSON 文本纳入对象身份。规则值完全相同、但原始 JSON 空白/格式不同的对象因此不相等，偏离上游。
- **修复：** 六类规则统一按非 static、非 transient、非 synthetic 的上游投影字段计算相等和 hashCode，排除仅供无损序列化使用的 `rawJson`；保留各自的规则字段和值语义。
- **回归源码：** 新增 `sixRuleModelsExcludeLosslessRawJsonFromUpstreamDataClassIdentity`，覆盖六类规则在 rawJson 文本格式不同但业务字段相同时相等且 hashCode 一致，并检查持久字段变化仍影响相等结果。
- **源码统计：** 模型契约测试源码由 61 项增至 62 项；未执行测试。未启动 Actions、未改 workflow、未构建 APK。第一阶段仍未完成。
## 2026-12-11 第一阶段追加：ContentRule 字符串兼容（0838）

- **上游依据：** 固定上游 `ContentRule.kt` 显式覆盖 `toString()`，按固定字段顺序输出规则内容；只有 `contentBatch` 或 `maxBatchSize` 至少一个非 null 时才输出这两个批量字段。
- **问题：** 本地 `LegadoContentRule` 使用 data class 自动生成 `toString()`，会额外暴露内部 `rawJson`，并始终输出批量字段（包括 null）；与上游规则字符串不同。上游源码注释明确该字符串被 Rhino 侧 `JSON.stringify(rule)` 兼容路径使用。
- **修复：** 实现与 pinned upstream 相同的 `ContentRule(...)` 字符串格式，保持字段顺序和批量字段条件；不改变 JSON wire 字段、默认值或 Room schema。
- **回归源码：** 新增 `contentRuleToStringMatchesPinnedUpstreamAndExcludesLosslessRawJson`，覆盖普通规则、批量规则以及 rawJson 不泄漏。
- **源码统计：** 模型契约测试源码由 60 项增至 61 项；未执行测试。未启动 Actions、未改 workflow、未构建 APK。第一阶段仍未完成。
## 2026-12-11 第一阶段追加：BookSource 身份相等语义（0837）

- **上游依据：** 固定上游 `BookSource.kt` 显式重写 `equals/hashCode`，只比较 `bookSourceUrl`；书源名称、分组、启用状态及规则变化不改变书源身份。
- **问题：** 本地 `LegadoUpstreamBookSource` 是 Kotlin `data class`，此前使用全字段自动相等，与 pinned 上游不一致；同一 URL 的书源元数据更新会被 Set/集合操作误判为不同书源。
- **修复：** 显式按 `bookSourceUrl` 实现 `equals/hashCode`，不改变 JSON 字段、默认值或序列化。
- **回归源码：** 新增 `matchesPinnedBookSourceIdentityByUrlOnly`，覆盖同 URL 不同名称/分组/启用状态仍相等、hashCode 一致、Set 去重，以及不同 URL 不相等。
- **源码统计：** 模型契约测试由 59 项增至 60 项；测试未运行。未启动 Actions、未改 workflow、未构建 APK。第一阶段仍未完成。


## 2026-12-11 第一阶段 ReplaceRule 默认值修复（0842）

- **上游依据：** 固定上游 `ReplaceRule.kt` 的构造属性 `order: Int = Int.MIN_VALUE`；本地 `LegadoReplaceRuleCodec.decodeObject` 原先在 JSON 缺少 `order` 时使用 `0`，与模型默认值不一致。
- **修复：** 将 codec 缺省值改为 `Int.MIN_VALUE`，显式 `order=0` 仍保持 0；新增 `defaultsMissingOrderToPinnedReplaceRuleConstructorValue` 回归测试。
- **测试源码计数：** 模型契约 63 项；ReplaceRule codec 9 项；Room JVM 15 项；Android Room Instrumentation 64 项（核心 59 + 迁移 5）。全部未执行。`app/schemas` 无 KSP 生成产物，Gradle/KSP/Instrumentation 未执行。
- **状态与边界：** 本次为静态审查发现的真实模型默认值缺口修复，不代表运行验证通过。未启动/取消 Actions，未修改 workflow，未构建 APK，未使用服务器或访问原版数据；第一阶段仍 PARTIAL / NOT VERIFIED。
## 2026-12-11 第一阶段整轮静态审查（0841）

- **复核范围：** 刷新 `main` 并重读五份必读文件；检查固定上游 revision、四类核心模型与六类 Rule 投影字段/类型/默认值、Gson primitive 与 legacy JSON-string 分派、嵌套未知字段合并、原始 JSON 文本精确保留、BookSource codec、Room 九表/DAO/mapper、typed/raw 身份及字段投影校验、导入导出一致快照、AtomicFile 迁移和旧数据 owner 边界。
- **静态结论：** 已有源码/契约覆盖四类实体字段与类型守卫、六类规则默认值与旧格式、BookType bitmask、ReadConfig/LocalDate、嵌套 future fields、数组元素原始切片、Room 事务/级联/损坏数据 fail-closed、迁移 marker/重试/回滚及四类模型导入导出。未发现可由固定上游和当前源码直接证实、且尚未覆盖的新缺陷；不重复增加模型字段守卫或读取 API。Book/Chapter/SearchBook 的 Room API 仍未接入统一 search/detail/TOC 生产链，该项属于后续阶段。
- **真实阻塞：** 模型契约 63 项、Room JVM 15 项、Android Room Instrumentation 64 项均只有测试源码，未执行；Gradle/KSP/Room schema export 未执行，仓库无 `app/schemas` 生成产物。当前 HEAD `7eefd33daa5a10fffc784825525307494a1751d5` 对应的 push workflow runs 与 commit status 均为空，不代表测试通过。
- **边界：** 未启动/取消 Actions，未修改 workflow，未构建 APK，未使用服务器；原版 APK、`/data/data/com.hhm.verticalsearch/` 与 `hhmss.db` 未访问或修改。第一阶段仍为 PARTIAL / NOT VERIFIED，不进入 AnalyzeRule。

## 2026-12-11 第一阶段验证追加：专用测试 Run #24（0843）

- **成功步骤：** 固定 Rhino artifact/扩展源码校验、集成契约测试、Room KSP 与 `LegadoCoreDatabase/1.json` schema 导出、Room JVM 契约测试、Android Instrumentation Kotlin 编译均成功。Artifact 中集成契约与 Room JVM 测试合计 539 项，failures/errors/skipped 均为 0；其中模型契约 63 项、ReplaceRule codec 9 项、Room JVM 15 项。
- **阻塞步骤：** `:app:connectedDebugAndroidTest` 在安装 `app-debug.apk` 时发生 `INSTALL_FAILED_VERIFICATION_FAILURE`，错误为 package integrity verification timeout；报告明确显示 0 项测试开始。因此 Android Room Instrumentation 64 项仍未验证，不能计为通过。
- **处理：** 仅调整专用 `legado-stage1-tests.yml`，在一次性 GitHub 模拟器中关闭 `package_verifier_enable` 与 `verifier_verify_adb_installs`，并在执行前断言设置生效。新验证 Run #25 已启动；不修改 APK 发布 workflow、不构建可分发 APK、不使用服务器或原版数据。第一阶段仍 PARTIAL / NOT VERIFIED。

## 2026-12-11 第一阶段验证追加：专用测试 Run #25（0844）

- **成功步骤：** 固定 Rhino artifact/扩展源码校验、集成契约测试、Room KSP/schema export、Room JVM 契约测试、Android Instrumentation Kotlin 编译全部成功；539 项集成/JVM 测试全通过。
- **Instrumentation：** API 35 模拟器成功安装并运行全部 64 项 Android Room 测试；35 项通过、29 项失败、0 项跳过。主要失败集中于 Book `latestChapterTime`/`lastCheckTime`/`durChapterTime` 和 SearchBook `time` 的 `System.currentTimeMillis()` 动态默认值：原始 JSON 缺少这些字段，Room 读回后重新解码产生新时间，造成合法 typed/raw 行被误判不一致。另有测试夹具使用 REPLACE 模拟字段更新而意外触发外键级联、SearchBook fixture 缺少来源父项，以及若干错误的断言参数/节点访问和过时迁移备份预期。
- **修复：** Book 与 SearchBook Room projection 现在保留稳定 `rawProjectionJson` 基线；typed/raw 校验只对 wire 实际提供的动态字段值做比较；DAO 增加明确 UPDATE 用于非破坏性行修改；修正对应测试夹具和迁移断言。新增动态默认值精确导出回归测试。Android Instrumentation 源码增至 65 项（核心 60 + 书源迁移 5）。
- **当前验证：** 专用 Run #26 正在运行；以上修复均尚未由 Run #26 验证。第一阶段仍 PARTIAL / NOT VERIFIED；不进入 AnalyzeRule、不构建 APK、不使用服务器或原版数据。


## 2026-12-11 第一阶段验证追加：专用测试 Run #29 / #30（0845）

- **Run #29 结果：** 集成/JVM 测试 539 项通过，固定 Rhino 依赖校验、Room KSP/schema export、Android Instrumentation Kotlin 编译成功；Android Room Instrumentation 65 项中 64 项通过、1 项失败。唯一失败为 `bookReplacePreservesLocalReadConfigAndCoverOverrides`：类型化 Book 刷新时本地 ReadConfig 未保留。
- **修复：** `9458cb8` 将无原始 JSON 的类型化 Book 刷新纳入保留本地 ReadConfig 的条件；`58ccd33` 在同 URL 更新后增加中间状态断言，防止仅靠后续换源步骤掩盖状态丢失。
- **Run #30 当前状态：** 专用 Stage 1 workflow 正在执行 Android Room Instrumentation。集成契约测试、固定 Rhino artifact/扩展源码校验、KSP/schema export、Room JVM 契约测试和 Android Instrumentation Kotlin 编译均成功；模拟器测试结果尚未产生。不得提前宣称通过。
- **阶段门槛：** 第一阶段仍 PARTIAL / NOT VERIFIED；Run #30 完成并检查报告前，不进入 AnalyzeRule。没有构建可分发 APK、没有使用服务器、没有访问或修改原版 APK/数据。


## 2026-12-11 第一阶段验证追加：Run #30 失败分析与修复（0846）

- **运行结果：** 专用 Stage 1 Run #30（Actions ID 48653001274）已完成。集成/JVM 测试、固定 Rhino artifact/extension 校验、KSP/Room schema export、Android Instrumentation Kotlin 编译均成功；Android Room Instrumentation 实际运行 65 项，64 通过、1 失败、0 跳过。失败测试为 nestedTransientRawJsonDoesNotBreakRoomValidationAndParentSnapshotsStayLossless，失败断言位于 LegadoCoreRoomPersistenceTest.kt:2068。
- **根因：** LegadoCoreRoomStore.saveBook 将 incomingWire == null 一概视为保留 Room 已存 ReadConfig，导致无父级 rawJson 的类型化编辑（ReadConfig 非 null、reverseToc=true）被旧值覆盖。该行为与本地 ReadConfig 的显式类型化编辑语义冲突。
- **修复：** 提交 8b4d32b 将规则收紧为：incomingWire 存在时，仅 wire readConfig 缺省或显式 null 才保留旧值；incomingWire 不存在时，仅当 input.readConfig 为 null 才保留旧值。非 null 类型化 ReadConfig 现在作为明确编辑写入。
- **证据与边界：** Run #30 artifact 已下载并检查，含 65 项 Instrumentation 结果、集成/JVM XML 报告和真实生成的 LegadoCoreDatabase/1.json schema。未构建可分发 APK、未使用服务器、未访问或修改原版 APK/数据。修复后的专用 CI #31（ID 48661744450）已启动；前置集成/JVM、Rhino、KSP/schema export、Room JVM 均成功，Android Instrumentation Kotlin 编译正在执行。第一阶段继续 PARTIAL / NOT VERIFIED，不进入 AnalyzeRule。


## 2026-12-11 第一阶段补齐：嵌套 ReadConfig typed/raw 同步修复（0847）

- **问题与修复：** Run #30 的失败测试在 Book 类型化编辑后发现嵌套 ReadConfig 旧 rawJson 仍可能覆盖 `reverseToc` 等 typed 字段。`20d20e2` 在写入 Room 前，将当前 typed ReadConfig 相对于嵌套 wire 基线执行 lossless merge，再保存合并后的嵌套 rawJson；目标是同时保持 typed 列、父 Book 快照与 future 字段一致。
- **验证状态：** Run #31（ID `48661744450`）基于前一修复 `8b4d32b` 正在执行 Instrumentation；Run #32（ID `48662230003`）针对本次修复处于 pending。当前尚无本次修复通过证据，第一阶段仍 PARTIAL / NOT VERIFIED。
- **边界：** 仅改 Room 持久化实现；未构建可分发 APK、未使用服务器、未访问或修改原版 APK/数据，不进入 AnalyzeRule。

## 2026-12-11 第一阶段验证记录更新（0848）

- **Run #31 结果：** Actions ID `48661744450`，提交 `8b4d32b301e9757e60abe02548e25c15a76ea48b`。完整成功；集成契约 524/524、Room JVM 15/15、Android Room Instrumentation 65/65，均 0 failures / 0 errors / 0 skipped。KSP/Room schema export 成功并生成 `LegadoCoreDatabase/1.json`，Android Instrumentation Kotlin 编译成功。该运行验证的是 `8b4d32b`，不包含 `20d20e2`。
- **Run #32 当前状态：** Actions ID `48662230003`，提交 `20d20e29afc6af4f02b56c44b626ce83705cb668`，attempt 2 已启动；专门验证嵌套 ReadConfig typed/raw lossless merge。此前 artifact 只有 524 项集成契约和 15 项 Room JVM 结果，没有 Android Instrumentation XML，日志显示 `connectedDebugAndroidTest` 被取消，因此不能作为测试结果；当前 attempt 2 尚在启动阶段，等待最终报告。
- **阶段判断：** Run #31 的 65 项 Instrumentation 全通过是重要进展，但只证明 `8b4d32b`；`20d20e2` 尚未被完整验证，Stage 1 继续 PARTIAL / NOT VERIFIED，不进入 AnalyzeRule。
- **边界：** 只使用专用 test-only workflow；未构建可分发 APK、未使用服务器、未访问或修改原版 APK/数据。

## 2026-12-11 第一阶段正式验收通过（0849）

- **验收提交：** `20d20e29afc6af4f02b56c44b626ce83705cb668`（Run #32，Actions ID `48662230003`，attempt 2）。Workflow/job 均为 success，所有步骤完成。
- **Artifact：** `badcat-legado-stage1-test-evidence`，ID `16470006334`。已下载并检查全部 XML 与 schema 文件。
- **真实测试结果：** integration-contract 51 份 XML 合计 524/524；Room JVM 15/15；Android Room Instrumentation 65/65；全部 0 failures、0 errors、0 skipped。模型契约 `LegadoUpstreamModelsTest` 63/63；ReplaceRule codec 9 项包含在集成总数内；关键嵌套 ReadConfig typed/raw 快照同步回归通过。
- **构建/依赖证据：** 固定 Rhino artifact 与扩展源码校验成功；Room KSP/schema export 成功，artifact 含 `app/schemas/app.badcat.client.storage.LegadoCoreDatabase/1.json`（29,599 bytes）；Android Instrumentation Kotlin 编译成功；模拟器实际运行完成 65 项。此 workflow 是 test-only，不是可分发 APK 构建。
- **阶段结论：** 第一阶段“官方上游模型与无损序列化”正式验收通过，按 AGENTS 顺序进入第二阶段“完整 AnalyzeRule / AnalyzeUrl”。Book/Chapter/SearchBook Room API 尚未接入统一 search/detail/TOC 生产链，归属后续第 4 阶段，不与第一阶段验收混淆。
- **边界：** 未触发 APK build workflow、未构建/交付 APK、未使用服务器、未访问或修改原版 APK/数据；第二层八大类验收仍未授权。


## 2026-12-11 第二阶段组合结果交错行数对齐（0856）

- **上游核对：** 固定版 `AnalyzeByJSoup`、`AnalyzeByXPath`、`AnalyzeByJSonPath` 的 `%%` 均遍历 `results[0].indices`；`results` 已过滤空分支。因此交错行数由第一个非空分支限定，后续更长分支的额外尾项不会追加。
- **实现：** 修正 `RuleCombinationEvaluator.evaluateNested`、`evaluateNestedResult` 与普通 `evaluate` 三条路径；此前按所有分支最大长度交错会多返回上游不返回的尾项。0855 的 SourceRule scalar/collection 组合入口也同步遵循该边界。
- **测试源码：** 更新普通/递归 `%%` 预期，新增结果感知路径中首个空分支后以第一个非空分支限定行数的回归测试；SourceRule CSS scalar/collection 组合夹具同步断言不追加后续尾项。
- **验证状态：** 未运行 Gradle、单元测试或 CI；未启动 workflow。
- **下一步：** 继续对照 RuleAnalyzer 的混合运算符优先切分、XPath/JSONPath/CSS 的递归组合、去重与结果类型转换，尤其核对上游 evaluator 的错误吞吐差异。

## 2026-12-11 第二阶段组合 SourceRule 静态执行（0855）

- **上游依据：** 固定版 `RuleAnalyzer.splitRule("&&", "||", "%%")` 与 `AnalyzeByJSoup`、`AnalyzeByXPath`、`AnalyzeByJSonPath` 的组合处理：`||` 在首个非空结果处停止；`&&` 合并各分支结果；`%%` 按索引交错各分支结果，且只迭代第一个非空分支的索引范围（后续分支超出的尾部不追加）。组合分支逐支进入 selector evaluator，而不是将整个组合表达式交给单一 selector。
- **实现：** SourceRule scalar 与 collection-root 两个入口均改为逐分支解析；分支继承外层 CSS/XPath/JSON 模式，但显式分支前缀可覆盖模式。`contentIsJson` 继承到 JSON 分支；SourceRule 路径关闭 `:regex` allInOne 推断，避免把合法 CSS 伪类误判为正则。
- **测试源码：** 将原组合规则拒绝夹具改为执行语义测试，覆盖 CSS fallback/concat/interleave（断言第一个分支限定交错行数）、scalar 与 collection-root 结果、XPath→CSS 混合模式回退、JSON 模式继承，以及属性引号内 `&&`/`||` 不被误切分；新增 JSON SourceRule 组合测试。dispatcher 第二阶段新增测试源码累计 6 项，parser 仍 11 项。
- **边界：** 仅实现静态 CSS/XPath/JSONPath 组合；变量写入、@get、内嵌 JS、JS/WebJS、Regex 和替换后缀仍 fail-closed。未声称所有上游错误/去重/排序及标量细节已完全一致。
- **验证状态：** 未运行 Gradle、单元测试或 CI；未启动 workflow。
- **下一步：** 逐项对照 RuleAnalyzer 与三种 evaluator，核验多层组合切分优先顺序、结果去重/排序、标量拼接及错误分支行为。

## 2026-12-11 第二阶段组合 SourceRule fail-closed 边界（0854）

- **实现：** 静态 SourceRule 适配器在分派前调用组合表达式 tokenizer；顶层存在 ||、&&、%% 等组合运算符时拒绝进入单一 selector evaluator，避免把组合规则误当成一个 CSS/XPath/JSONPath 表达式。
- **测试源码：** 新增 1 项组合规则拒绝测试；dispatcher 本阶段新增测试源码累计 5 项。
- **边界：** 组合分支仍未按上游 AnalyzeRule 语义执行；本次只建立安全拒绝门槛，不代表组合规则兼容完成。
- **验证状态：** 未运行 Gradle、单元测试或 CI；未启动 workflow。
- **下一步：** 对照 pinned upstream 实现组合 selector 的 || 首个非空分支、&& 结果拼接、%% 交错合并，并覆盖嵌套/引号/括号边界。

## 2026-12-11 第二阶段静态 SourceRule 集合根适配（0853）

- **实现：** 新增 evaluateSourceRuleElements，与 evaluateSourceRule 的 scalar 入口分离；依据解析出的 CSS/XPath/JSONPath 类型分别调用既有 collection evaluator，避免把 collection-root 规则错误送入 scalar 路径。
- **测试源码：** 新增 1 项 collection-root 回归测试，验证静态 CSS SourceRule 可提取多个元素；dispatcher 本阶段新增测试源码累计 4 项（0852 的 3 项 + 本项）。
- **边界：** 仍只支持单段静态 selector；变量、JS/WebJS、Regex、替换后缀和多段 SourceRule 继续 fail-closed。未声称完整 collection/scalar 上游等价。
- **验证状态：** 未运行 Gradle、单元测试或 CI；未启动 workflow。
- **下一步：** 对照固定上游 AnalyzeRule 继续核对组合 selector、XPath/JSONPath collection、空值与多值返回语义，再进入变量/脚本执行和 AnalyzeUrl。

## 2026-12-11 第二阶段静态 SourceRule dispatcher 适配（0852）

- **实现：** 新增 resolveSourceRule/evaluateSourceRule，将单段、静态的 SourceRule 安全映射到既有 CSS/XPath/JSONPath selector evaluator；保留 contentIsJson 上下文并传入 SourceRule 分段解析。
- **拒绝边界：** 多段规则、@put 变量写入、@get、{{ }}、JS、WebJS、Regex、正则替换后缀均返回 UNSUPPORTED_RULE，避免当前受限 selector evaluator 冒充完整 AnalyzeRule。
- **测试源码：** 新增 3 项 dispatcher 测试（静态规则映射与执行、动态/执行模式拒绝、多段规则拒绝）；parser 另新增 JSON 上下文跨 JS/WebJS 分段测试，parser fixture 共 11 项。
- **验证状态：** 未运行 Gradle、单元测试或 CI；仅完成 GitHub 源码静态核对，未启动 workflow。
- **下一步：** 继续核对 collection/scalar 语义和 CSS/XPath/JSONPath 的上游边界；之后再实现变量/脚本执行、替换语义与 AnalyzeUrl。

## 2026-12-11 第二阶段 SourceRule 边界夹具（0851）

- **固定上游：** LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；继续依据 AnalyzeRule.SourceRule 的 @put 清理、参数分段、capture-group 和 replacement suffix 行为。
- **新增测试源码：** 在既有 6 项 parser fixtures 上增加 4 项：malformed @put 块按上游行为移除但不写入变量；多个 @put 按出现顺序合并且后值覆盖；$1 捕获引用与 ##...## 替换段分离；超过三个 ## 分隔字段时保留后续尾段并启用 replaceFirst。parser fixture 总数 10 项。
- **边界：** 仅增加语法边界测试，不改变执行语义；parser 仍未接入 dispatcher，不执行 JS/变量，也不代表完整 AnalyzeRule。
- **验证状态：** 未运行 Gradle、单元测试或 CI；未启动任何 workflow。
- **下一步：** 继续逐项核对固定上游 SourceRule 的边界行为，随后设计仅对可静态判定的 selector 规则开放的 dispatcher 适配；JS、变量、WebJS 和动态拼接规则必须明确 fail-closed，不能误走 selector。
## 2026-12-11 第二阶段规则解析基础（0850）

- **固定上游：** LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9，依据 AnalyzeRule.splitSourceRule、SourceRule 构造/拆分逻辑及 AppPattern.JS_PATTERN / WebJS_PATTERN。
- **新增实现：** LegadoSourceRuleParser 作为独立语法层，识别 XPath/JSON/Default/JS/Regex/WebJS 模式；按上游形式拆分 <js>...</js>、@js:、@webjs:；提取 @put:{...} 字符串变量、@get:{...}、{{...}}、$1–$99 与 ##regex##replacement### 后缀。
- **新增测试源码：** 6 项 parser fixtures，覆盖模式推断、变量/内嵌表达式语法、替换后缀、JS/WebJS 分段与 allInOne 前导冒号正则。
- **边界：** 当前只完成 syntax-only parser foundation，不执行 JavaScript、不解析/运行变量求值、不接入 selector dispatcher/生产 search/detail/TOC/content 链；不代表 AnalyzeRule 已完成。
- **验证状态：** 本轮未运行 Gradle、单元测试或 CI；源码与测试已提交，需在获准的验证路径中实际编译执行后才能报告通过。
- **下一步：** 对照 pinned upstream 补齐边界 fixtures，审查 parser 输出与上游 SourceRule 的行为差异，再接入 dispatcher；之后依次实现完整选择器分派/集合标量、变量与脚本、AnalyzeUrl URL/options。


## 2026-12-11 第二阶段 SourceRule 动态预处理与混合规则边界（0857–0858）

- **0857（SourceRule 动态预处理）：** 新增 `LegadoSourceRulePreparer` 与回调接口，按 pinned upstream 顺序执行 `@put` 值规则求值/变量写入、`@get` 读取、捕获组引用、`{{ }}` 内嵌 JS 或规则引用；动态展开完成后才解析 `##` 替换后缀。新增 5 项 preparer 测试源码。另新增 `replaceSourceRule` 以匹配上游 `###` 首次替换语义（仅返回首个匹配片段、无匹配返回空；普通替换保留整串）。
- **0858（混合规则与 SourceRule 边界）：** 对照固定上游 `RuleAnalyzer.splitRule`，补充首个顶层分隔符驱动的混合 `&&`/`||`/`%%` 递归顺序夹具；修正 `$0` 必须保留字面量、`$1–$99` 才是捕获引用，并对齐捕获列表缺项/非列表回退；修正 `###` 首次替换无匹配返回空、无效正则返回 replacement。新增组合规则 2 项、parser 1 项、preparer 3 项测试源码。
- **边界与验证：** preparer 仍是回调驱动的独立准备层，尚未接入生产 selector 链，JS/变量宿主由后续运行时提供；没有声称完整 AnalyzeRule 已完成。未运行 Gradle、单元测试或 CI；未启动 workflow、未构建 APK、未使用服务器，原版 APK/数据仍只读。
- **下一步：** 将 preparer 接入受控 SourceRule 执行链，再对照 pinned upstream 补齐 CSS/XPath/JSONPath scalar/collection 转换、去重/顺序和错误传播；之后继续 AnalyzeUrl。


## 2026-12-11 第二阶段 SourceRule 执行链接入（0859）

- **0859（第二阶段 SourceRule 执行链接入，源码登记非验证）：** 将 preparer 接入 scalar/string dispatcher，按 segment 顺序执行 @put、@get、{{ }}、捕获组、JS/WebJS 回调、CSS/XPath/JSONPath 选择及替换后缀；补齐仅替换后缀 segment 继续使用前段结果的行为。新增 collection-root context overload：按上游 getElements 仅执行 @put，不执行 makeUpRule 或替换；支持静态 CSS/XPath/JSONPath 和 JSON 数组形式的 JS/WebJS 返回，显式拒绝无法保真表达的 Regex 捕获行、动态 makeUp token、替换后缀和多段 collection。新增空替换后缀识别，避免 `##` 被误判为静态规则。新增 dispatcher 11 项、parser 1 项测试源码；未运行 Gradle/测试/CI，JS/WebJS 仍需宿主回调，未接生产 Rhino。
- **验证与边界：** 当前测试源码计数：dispatcher 46、parser 13、preparer 9、组合 evaluator 11、collection pipeline 18、collection stage value 7；这些均为源码数量，不是测试通过数。未运行 Gradle、单元测试或 CI。collection 多段 typed pipeline 已有代码与跨模式测试源码；JS raw Any? / WebJS object-list callback contract 已定义，但默认 fail-closed，尚未接生产 Rhino/WebView。collection-root 不执行 @get/{{ }}/capture expansion 或 replacement suffix。未启动 workflow、未构建 APK、未使用服务器，原版 APK/数据仍只读。
- **下一步：** 实现 Regex collection 的二维捕获组结果模型，再核对 CSS/XPath/JSONPath 标量/集合转换与错误传播，之后继续 AnalyzeUrl。


## 2026-12-11 第二阶段 Regex collection 捕获行（0860）

- **0860（第二阶段 Regex collection 捕获行）：** 对照固定上游 `AnalyzeByRegex.getElements`，新增 `evaluateRows`，保留每次匹配的二维结构（group 0 + 所有捕获组），并按 `&&` 中间阶段先拼接完整匹配、最后阶段逐条输出捕获行；通用 Regex 保留平衡字符类分段，SourceRule 专用入口按上游字面 `&&` 拆段；加入匹配数、捕获组数、输出量、阶段数与共享 deadline 限制。新增 `evaluateSourceRuleRegexRows`，仅接受 all-in-one 前置冒号 Regex 单段规则，执行 `@put` 后返回二维捕获行；无法保真表达的动态 makeUp token、替换后缀和非 Regex 模式明确拒绝。新增 Regex evaluator 5 项、dispatcher 3 项测试源码；未运行 Gradle/测试/CI。
- **验证与边界：** 当前测试源码计数：parser 13、dispatcher 35、preparer 8、Regex evaluator 24、组合 evaluator 11；均未运行 Gradle/单元测试/CI。二维 Regex 行 API 只用于 all-in-one 前置冒号 Regex 单段规则；未接入多段 collection 的通用对象流水线。原版 APK/数据只读，未启动 workflow、未构建 APK、未使用服务器。
- **下一步：** 核对 CSS/XPath/JSONPath scalar/collection 返回值转换、去重/顺序及错误传播，再继续 AnalyzeUrl。


## 2026-12-11 第二阶段 selector 与 JSONPath 语义补齐（0861–0862）

- **0861（第二阶段 CSS selector 上游模式与属性值）：** 在解析结果中保留 `@CSS:` direct-CSS 标记，避免被误当成默认模式的 `@` 链式 selector；SourceRule scalar 提取 `href/src` 返回原始属性值，URL 绝对化留给 `AnalyzeRule.getString(isUrl)` / AnalyzeUrl；`href/src` 与普通属性一样过滤空值并去重。通用 CSS evaluator 保留默认 URL 归一化行为以兼容既有调用。新增 CSS 1 项、dispatcher 3 项测试源码；未执行测试。
- **0862（第二阶段 JSONPath 内嵌规则与空项保序）：** 对照固定上游 `AnalyzeByJSonPath.innerRule("{$.")`，补齐平衡 `{...}` 内嵌 JSONPath 求值、多 token 顺序替换、组合分支内插值和无成功替换时回退原 JSONPath；scalar JSONPath 列表保留空字符串项与原顺序，不再提前过滤；tokenizer 结构错误转换为受控 Failure，空 SourceRule scalar/collection 入口返回空结果。新增 JSONPath 5 项、dispatcher 2 项测试源码；未执行测试。
- **验证与边界：** 相关测试源码计数：parser 13、dispatcher 40、preparer 8、Regex evaluator 24、CSS evaluator 23、XPath evaluator 4、JSONPath evaluator 12、组合 evaluator 11；全部未运行 Gradle/单元测试/CI。SourceRule URL 绝对化仍待 AnalyzeUrl；JS/WebJS 宿主、多段 collection 对象流水线仍未完成。原版 APK/数据只读，未启动 workflow、未构建 APK、未使用服务器。
- **下一步：** 继续核验 CSS/XPath/JSONPath 集合对象形状、重复值/顺序和错误传播，之后补 AnalyzeUrl。


## 2026-12-11 第二阶段 JSONPath collection 值类型（0863）

- **0863（第二阶段 JSONPath collection 值类型）：** 对照上游 `AnalyzeByJSonPath.getList` 的对象返回语义，collection adapter 对 String/Number/Boolean primitive 输出不再添加 JSON 引号，Map/List/Array 等复合值仍序列化为独立 JSON fragment，保持原始顺序和重复项；避免把字符串章节/书名误传成带引号的 JSON 文本。新增 JSONPath evaluator 1 项测试源码；未执行测试。
- **验证与边界：** JSONPath evaluator 测试源码 13 项，未运行 Gradle/单元测试/CI。Collection adapter 仍以 String 作为边界：复合 JSON 值为 JSON fragment，原始 JSON 对象模型和多段通用 collection pipeline 尚未接通。
- **下一步：** 继续核验 CSS/XPath/JSONPath collection 结果形状、去重/顺序与错误传播，再推进 AnalyzeUrl。


## 2026-12-11 第二阶段 CSS SourceRule 值后缀边界（0864）

- **0864（第二阶段 CSS SourceRule 值后缀边界）：** 对齐上游 `AnalyzeByJSoup.getResultLast`：scalar SourceRule 的默认 CSS 规则若无最终 `@value` 后缀返回空结果，不再擅自把裸 selector 当作 text；显式 `@CSS:` direct selector 必须带最终 value suffix，否则 fail-closed。通用 `CssRuleEvaluator` 继续保留旧版 bare-selector-to-text 便捷行为，避免破坏既有非 SourceRule 调用。新增 dispatcher 1 项测试源码；未执行测试。
- **验证与边界：** dispatcher 测试源码 41 项，未运行 Gradle/单元测试/CI。此规则仅作用于 SourceRule scalar 适配；通用 CSS helper 维持既有行为。原版 APK/数据只读，不启动 workflow、不构建 APK、不使用服务器。
- **下一步：** 继续核验 XPath/JSONPath/CSS collection 的对象形状、顺序/重复与错误传播，再推进 AnalyzeUrl。


### 2026-12-11 第三类 0865 AnalyzeUrl 元数据保真（未验证）

- 对照固定上游 AnalyzeUrl.UrlOption，补齐 origin 与 serverID 在 URL 解析结果中的保留；两者是来源/WebDAV 等上层流程使用的元数据，不作为普通 HTTP 请求字段、header 或 body 传输。
- serverID 解析为 Long；非整数输入明确返回 INVALID_SOURCE，避免静默丢失或误解释。新增 2 项 LegadoUrlResolverTest 测试源码，覆盖元数据保留及类型错误。
- 未运行 Gradle、单元测试或 CI；未构建 APK。下一步继续 AnalyzeUrl 的 URL/JS 顺序、选项和请求 transport 边界对照，再回到 AnalyzeRule selector collection 结果形状与错误传播。


### 2026-12-11 第三类 0868 JSONPath collection 列表语义（未验证）

- 对照固定上游 `AnalyzeByJSonPath.getList()`，collection 路径现在只接受列表/数组结果；标量或对象结果明确返回 UNSUPPORTED_RULE，不再包装成单元素列表。
- 列表中的 null 槽位与重复项保留；边界序列化将 null 表示为 `null`。组合 `%%` 在合并阶段沿用上游行为跳过 null，其他元素顺序不变。
- 新增 2 项 JSONPath evaluator 测试源码：null/重复项/交错规则，以及标量/对象拒绝。JSONPath evaluator 测试源码计数 15 项。
- 未运行 Gradle、单元测试或 CI；未构建 APK。下一步核对 XPath collection 节点类型、XML/HTML 上下文和错误传播。

### 2026-12-11 第三类 0867 CSS collection 组合错误传播（未验证）

- CSS collection evaluator 从无结果感知的列表组合切换为 `evaluateNestedResult`：`&&` / `%%` 中任一 selector 分支失败时返回 Failure，不再把错误分支吞成空列表；`||` 保留“前项失败或空结果时继续 fallback，后续有效结果胜出”的行为。
- 新增 1 项 CSS evaluator 回归测试源码，覆盖拼接失败、交错失败和 fallback 成功。CSS evaluator 测试源码计数 24 项。
- 未运行 Gradle、单元测试或 CI；未构建 APK。下一步继续核对 XPath/JSONPath collection 的空值/重复项/对象形状与错误传播，再继续 AnalyzeUrl。

### 2026-12-11 第三类 0866 AnalyzeUrl 元数据贯通（未验证）

- 将 0865 已解析的 origin 与 serverID 从 LegadoResolvedUrl 继续传递到 SourceHttpRequest，避免 URL option 元数据在 resolver 与 transport contract 之间再次丢失；它们仍是上层来源/WebDAV 元数据，不作为 HTTP header/body。
- 新增 SourceRequestFactoryTest 覆盖两个字段的端到端 request-contract 传递。未运行 Gradle、单元测试或 CI；未构建 APK。
- 下一步继续对照固定上游 AnalyzeUrl 的选项解析边界和请求编码顺序；嵌套 java.ajax 属 PoC-3 审计门槛，未获批准前不接 production composition roots。


### 2026-12-11 第三类 0869 XPath 解析上下文与 collection 回归（未验证）
- 对照固定上游 `AnalyzeByXPath.strToJXDocument` 与 `SourceHtmlParser`：XML 声明使用 XML parser；HTML 使用 Legado 的 HTML TagSet（HTML namespace 新 tag 设置 SelfClose）；以 `</td>` 结尾的片段先包 `tr`，以 `</tr>`/`</tbody>` 结尾再包 `table`。标记不依赖 contentType，和上游字符串输入路径一致。
- 新增 3 项 XPath evaluator 测试源码：XML 标签大小写敏感、td 表格片段解析、collection 分支顺序/重复保留及错误传播。XPath evaluator 测试源码由 4 项增至 7 项。
- collection adapter 目前仍把 JXNode 转成字符串（Element 为 outerHtml、非 Element 为 asString）；上游 `JXNode.value()` 可返回 Element、String、Number、Boolean、Date 等类型，`getElements()` 保留 JXNode 列表，当前 `List<String>` 会丢失非字符串值类型，节点对象到下游消费者的兼容边界尚未完成。
- 未运行 Gradle、单元测试或 CI；不构成验证通过证据。未构建 APK、未使用服务器，原版 APK/数据保持只读。


### 2026-12-11 第三类 0870 XPath typed collection 节点保真（未验证）
- 新增 `XPathRuleEvaluator.evaluateNodes`，直接返回固定 JsoupXpath 的 `List<JXNode>`，组合规则按原始节点对象拼接/交错；保留 `JXNode.value()` 的 Element、String、Number、Boolean、Date 等类型，不在 collection evaluator 边界统一字符串化。
- 既有 `evaluateElements` 保留为兼容层：Element 继续输出 outerHtml，非 Element 继续使用 `asString()`。
- 新增 `LegadoRuleExpressionDispatcher.evaluateSourceRuleXPathNodes`，只接受静态 XPath SourceRule；混合 CSS/JSON/Regex 结果类型明确拒绝，避免强制转换。尚未接入生产 `AnalyzeRule.getElements` 全链路。
- 新增 4 项 XPath 测试源码：数字/布尔/字符串值类型、组合节点类型保真、SourceRule 分派、旧字符串适配。XPath evaluator 测试源码由 7 项增至 11 项。
- 未运行 Gradle、单元测试或 CI；不构成验证通过证据。未构建 APK、未使用服务器，原版 APK/数据保持只读。


### 2026-12-11 第三类 0871 AnalyzeRule scalar URL 结果语义（未验证）

- 对照固定上游 AnalyzeByJSoup.getString0、AnalyzeRule.getString(isUrl=true)、NetworkUtils.getAbsoluteURL(URL?, String) 与 StringExtensions.isAbsUrl/isDataUrl。
- 新增 LegadoAnalyzeRuleUrl.resolveStringResult：只取 selector 结果首项；无结果或空白结果回退 baseUrl；非空结果按 redirectUrl 解析。无 redirectUrl 时仅 trim；有 redirectUrl 时保留 HTTP(S) 与匹配上游 base64 data URL 的值，javascript 前缀按上游行为返回空串，其他值使用 java.net.URL(base, relative)；解析异常回退 trim 后原值。
- 新增 6 项测试源码，覆盖首项、空值回退、redirect URL 相对解析、HTTP(S)/data URL、javascript 分支及无 redirectUrl 行为。未运行 Gradle/测试/CI；该适配器目前是独立语义层，尚未接入生产 AnalyzeRule dispatcher/gateway。
- 验证与边界：仅完成固定上游源码对照和仓库文件审阅；没有执行测试、构建、CI 或 APK。原版 APK/数据只读，未使用服务器。
- 下一步：继续核对固定上游 AnalyzeUrl 的 URL 解析、header 合并优先级、options 字段默认值与请求编码时序，再补齐当前 LegadoUrlResolver 中可独立表达的静态子集；JS 仍保持 fail-closed。


### 2026-12-11 第三类 0872 AnalyzeUrl 元数据请求透传修复（未验证）

- 静态审查发现 SourceRequestFactory.create(source, resolved) 已传入 origin/serverId named arguments，但私有 createRequest 签名未声明这两个参数，且 SourceHttpRequest 构造未设置对应字段；这与 0866 已登记的元数据贯通意图不一致，并会造成 Kotlin 编译失败。
- 修复 createRequest 参数签名，接收 origin/serverId，并将其传递到 SourceHttpRequest.origin/serverId。没有更改 URL headers/body，也没有把元数据伪装成 HTTP 请求头。
- 既有 SourceRequestFactoryTest 的 resolvedUrlOptionsArePassedIntoTransportRequest 已包含 origin/serverId 断言（当前 factory 测试源码 18 项）；未新增重复测试。未运行 Gradle/单元测试/CI，因此只确认静态调用签名与构造字段已对齐，不宣称编译通过。
- 原版 APK/数据只读；未启动/取消 CI、未构建 APK、未使用服务器。
- 下一步：继续逐项核对 AnalyzeUrl URL 解析、header 合并优先级、options 字段默认值与请求编码时序，重点检查 timeout、followRedirects、webView、dnsIp/resolveIp 和 type 的兼容边界。


### 2026-12-11 第三类 0873 AnalyzeUrl 可选网络 options 语义（未验证）

- 对照固定上游 AnalyzeUrlNetworkOptions.kt 与 AnalyzeUrl.UrlOption getter，修正本地可选网络 options 的空值/类型边界。
- timeout 接受正整数、整数字符串和整数值浮点；非法、非整数、非正数、超 Int 范围及 null 按上游变为未配置（null）。followRedirects 采用 nullable Boolean 解析：Boolean、0/1 数字和 true/false/0/1 字符串可识别，非法/null 保持 null。
- webView 按上游 truthiness：仅 null、空字符串、Boolean false、字符串精确值 false 视为关闭；数字 0、字符串 0、False/no 等仍视为启用。当前 WebView runtime 不可用，启用时继续明确 UNSUPPORTED_RULE，不会误当普通 HTTP 请求。
- dnsIp/resolveIp/type/webJs 仅在非空配置时触发当前 transport 的 fail-closed；null/空白值按上游可选字段语义忽略。charset/origin/js/bodyJs 的空白值归一化为未配置。
- 新增 5 项 resolver 回归测试源码，LegadoUrlResolverTest 累计 28 项。未运行 Gradle/单元测试/CI；仅完成固定上游源码对照和仓库静态审阅，不宣称测试通过。
- 原版 APK/数据只读；未启动/取消 CI、未构建 APK、未使用服务器。
- 下一步：核对 AnalyzeUrl baseUrl options 剥离、URL option headers 合并时序和值类型转换，再核对 query/form 编码与 js/bodyJs 阶段边界。


### 2026-12-11 第三类 0874 AnalyzeUrl baseUrl options 边界（未验证）

- 对照固定上游 AnalyzeUrl.init：构造时使用 paramPattern 在 source baseUrl 中查找首个逗号+JSON 对象 options 分隔符，并在后续 URL 解析前截去该后缀。
- 本地 LegadoUrlResolver 现先剥离 source baseUrl 的同类后缀，再用清理后的 baseUrl 验证和解析相对 ruleUrl；baseUrl 后缀不被误当成当前请求的 method/headers/body options。
- 新增 2 项 resolver 回归测试，覆盖 baseUrl 带 method/header 对象后缀（这些值不应用于当前请求）及首个匹配分隔符。LegadoUrlResolverTest 累计 30 项；未运行 Gradle/单元测试/CI。
- 原版 APK/数据只读；未启动/取消 CI、未构建 APK、未使用服务器。
- 下一步：核对 URL option headers 的值类型转换与 source/header override 合并，再核对 query/form 编码、URL js 和 bodyJs 的精确阶段边界。


### 2026-12-11 第三类 0875 AnalyzeUrl URL option headers 值转换（未验证）

- 对照固定上游 AnalyzeUrl.UrlOption.getHeaderMap 与 analyzeUrl 的 headerMap 写入：每个 Map entry 的 value 通过 toString() 转为 header 字符串。
- 本地 URL option headers parser 现在接受 JSON primitive 和 null；null 映射为字符串 null，字符串/数字/布尔值保留标量文本。复杂对象/数组仍 fail-closed，避免在未证明 Kotlin/Gson Map.toString() 等价前错误改写 header 内容。
- 新增 1 项 resolver 回归测试，覆盖 string/number/boolean/null。LegadoUrlResolverTest 累计 31 项；未运行 Gradle/单元测试/CI。
- 原版 APK/数据只读；未启动/取消 CI、未构建 APK、未使用服务器。
- 下一步：核对 AnalyzeUrl 与 SourceRequestFactory 的 header 覆盖/大小写语义和请求编码先后顺序，再核对 URL js、bodyJs 的精确执行阶段及失败传播。


### 2026-12-11 第三类 0876 AnalyzeUrl URL js/bodyJs null 结果语义（未验证）

- 对照固定上游 AnalyzeUrl.analyzeUrl：URL option js 的 evalJS 结果只有非 null 时才覆盖当前 URL；null 结果保留先前已解析 URL。本地 SourceHttpGateway 现按此行为处理，非 null 空白字符串仍 fail-closed，不发送空 URL。
- 对照固定上游 executeStrRequest：bodyJs 结果通过 Any?.toString() 写回响应 body，因此 null 的结果为字符串 null，而不是空字符串。本地 gateway 已对齐。
- 新增 2 项 SourceHttpGateway 回归测试源码，覆盖 URL js null 保留原 URL、bodyJs null 转为字符串 null；SourceHttpGatewayTest 累计 13 项。未运行 Gradle/单元测试/CI。
- 原版 APK/数据只读；未启动/取消 CI、未构建 APK、未使用服务器。
- 下一步：核对 AnalyzeUrl 与 SourceRequestFactory 的 header 覆盖/大小写语义和请求编码先后顺序，并审查 URL js/bodyJs 的错误、取消和空结果传播边界。


### 2026-12-11 第三类 0877 AnalyzeUrl URL js 与 query 编码时序（未验证）

- 对照固定上游 AnalyzeUrl.analyzeUrl：URL option js 在 URL 解析后执行，query/form 参数编码发生在 js 完成之后。此前本地 LegadoUrlResolver 为满足 URI 解析会先编码 query，导致 URL option js 观察到已编码文本，与上游顺序不同。
- LegadoResolvedUrl 新增尾部兼容字段 urlForScript：保存绝对路径解析后的原始 query 供 URL option js 使用；原 url 仍保留 URI 安全编码版本，供无脚本路径/空脚本结果使用。SourceHttpGateway 将 urlForScript 传给 URL js evaluator；非 null 脚本结果写回 url 并清除 urlForScript，随后 SourceRequestFactory 再按配置 charset 编码请求 query。
- 新增 1 项 LegadoUrlResolverTest，验证 GBK transport URL 与原始脚本 URL 并存；新增 1 项 SourceHttpGatewayTest，验证 URL js 看到 raw Unicode/space query，脚本返回后请求按 GBK 编码。LegadoUrlResolverTest 累计 32 项、SourceHttpGatewayTest 累计 14 项；未运行 Gradle/单元测试/CI。
- 原版 APK/数据只读；未启动/取消 CI、未构建 APK、未使用服务器。
- 下一步：核对 header 覆盖/大小写语义、GET/HEAD query 与 POST form/body 实际编码路径，并继续审查 URL js/bodyJs 的错误和取消传播。


### 2026-12-11 第三类 0878 AnalyzeUrl header 大小写与追加语义（未验证）

- 对照固定上游 AnalyzeUrl：headerMap 是区分大小写的 LinkedHashMap；source header 与 URL option header 通过 putAll/按原键赋值，只有完全相同的键名覆盖，大小写不同的键并存。上游 Request.Builder.addHeaders 使用 addHeader，保留重复/不同大小写 header 行。
- 本地 SourceRequestFactory 改为精确键名覆盖，保留不同大小写的 header；OkHttpSourceRequestClient 改用 addHeader；POST 表单分支对 Content-Type 的判断改为精确的 Content-Type 键。
- 新增 1 项真实本地 HTTP transport 测试源码，验证 X-Token 与 x-token 两行均发送；调整并新增 factory 测试断言。SourceRequestFactoryTest 20 项、OkHttpSourceRequestClientTest 15 项，未运行 Gradle/单元测试/CI。

### 2026-12-11 第三类 0879 AnalyzeUrl GET/HEAD/POST 编码语义（未验证）

- 对照固定上游 AnalyzeUrl.initUrl/encodeParams/getResponseAwait：GET 与 HEAD 均对 query 编码；POST 在精确 Content-Type 缺失且 body 非 JSON/XML 时表单编码；JSON/XML 走 postJson 默认媒体类型；POST null body 仍发送空表单 body；存在精确 Content-Type 时空白 body 走空 postForm。
- 本地 encoder 对齐精确 Content-Type 查找、POST null body -> 空 body、显式 Content-Type 下空白 body归空；transport 的 XML/JSON 默认媒体类型均对齐 postJson。
- 新增 4 项 encoder、2 项 SourceRequestFactory 测试源码，覆盖精确键名、null/空白 body、XML 与 HEAD query；LegadoUrlParameterEncoderTest 13 项、SourceRequestFactoryTest 21 项。未运行 Gradle/单元测试/CI。

### 2026-12-11 第三类 0880 AnalyzeUrl 脚本失败与取消传播（未验证）

- 新增 4 项 SourceHttpGateway 测试源码：URL option js 返回 Failure 时请求不发送；bodyJs 返回 Failure 时保留已发生的 HTTP 阶段并返回脚本错误；URL js 和 bodyJs 抛出 CancellationException 时均原样向上传播，不转换成普通 EngineResult.Failure。
- SourceHttpGatewayTest 累计 18 项。未运行 Gradle/单元测试/CI。
- 原版 APK/数据只读；未启动/取消 CI、未构建 APK、未使用服务器。
- 下一步：将 0871 AnalyzeRule scalar URL 结果适配器接入生产 SourceRule dispatcher/gateway，并补固定上游 baseUrl/redirectUrl 结果回退测试。


### 2026-12-11 第三类 0881 AnalyzeRule scalar URL 结果接入 SourceRule dispatcher（未验证）

- 新增 LegadoRuleExpressionDispatcher.evaluateSourceRuleUrl：静态单段 SourceRule 先经既有 selector dispatcher 求值，再调用 LegadoAnalyzeRuleUrl.resolveStringResult，复现 scalar URL 结果首项选择、无结果/空白结果回退 baseUrl、非空结果按 redirectUrl 绝对化。
- 空规则保留上游 getString(ruleStr) 的直接空字符串返回；动态变量、JS/WebJS、替换后缀与多段 SourceRule 仍明确 fail-closed，不伪装成完整 AnalyzeRule。
- 新增 3 项 dispatcher 测试源码，覆盖多匹配时首项 href、无匹配时 baseUrl 回退、空规则行为和动态脚本拒绝；LegadoRuleExpressionDispatcherTest 累计 44 项。未运行 Gradle/单元测试/CI。
- 原版 APK/数据只读；未启动/取消 CI、未构建 APK、未使用服务器。
- 下一步：补齐 AnalyzeRule getStringList(isUrl=true) 的 URL 列表绝对化、空项过滤和去重语义。


### 2026-12-11 第三类 0882 AnalyzeRule URL 列表结果语义（未验证）

- 对照固定上游 AnalyzeRule.getStringList(isUrl=true)：逐项调用 NetworkUtils.getAbsoluteURL(redirectUrl, value.toString())，过滤绝对化后空字符串，按绝对 URL 去重并保留首次出现顺序；与 scalar getString(isUrl=true) 的 baseUrl 空结果回退明确分离。
- 新增 LegadoAnalyzeRuleUrl.resolveListResults 与 LegadoRuleExpressionDispatcher.evaluateSourceRuleUrls，静态 SourceRule selector 结果可走 URL 列表语义；空列表不回退 baseUrl，动态/脚本/多段规则仍 fail-closed。
- 新增 3 项 URL adapter + 2 项 dispatcher 测试源码，覆盖相对 URL、绝对化后重复项、javascript/data URL、空值及空列表。LegadoAnalyzeRuleUrlTest 累计 9 项、LegadoRuleExpressionDispatcherTest 累计 46 项；未运行 Gradle/单元测试/CI。
- 原版 APK/数据只读；未启动/取消 CI、未构建 APK、未使用服务器。
- 下一步：补齐 AnalyzeRule collection-root 多段流水线与 typed node 消费，按上游阶段执行 @get/模板展开、makeUpRule 和 replacement suffix，避免不同结果类型提前字符串化。


## 2026-12-11 第二阶段 AnalyzeRule collection-root 多段语义审计（0883）

- **固定上游：** 对照 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` 的 `AnalyzeRule.getElements(ruleStr)` 与 `AnalyzeRule.getElementsRaw(ruleStr)`。
- **确认的执行顺序：** 按 `splitSourceRule(ruleStr, true)` 产生的每个 SourceRule 依次执行 `putRule(sourceRule.putMap)`；若当前 result 非 null，再按 Mode 分派：Regex 使用 `AnalyzeByRegex.getElements(result.toString(), ...)`，WebJS 结果解析为 `List<Map<String, Any?>>`，JS 直接返回 `evalJS` 对象，JSON 调用 `getList`，XPath 调用 `getElements` 返回 JXNode 列表，Default 调用 JSoup `getElements` 返回 Elements。各阶段的原始 Any 结果直接交给下一阶段，不应在 dispatcher 边界提前统一字符串化。
- **关键纠偏：** collection-root 的 `getElements` 路径不调用 `SourceRule.makeUpRule(result)`，也不执行 `replaceRegex`。因此不得把 scalar 的 `@get`、`{{...}}`、capture expansion 或 replacement suffix 流程移植到 collection-root；它们属于其他上游路径。collection-root 的 `@put` 仍会逐段执行。
- **结果解包：** 最终仅对 List、Array、Rhino NativeArray 解包，并过滤 null 与 `Scriptable.NOT_FOUND`；其他单值结果返回空集合。
- **本地差距：** 当前 collection dispatcher 仍限单段；CSS/XPath/JSONPath API 多数返回字符串列表，XPath 另有单段 JXNode API；JS/WebJS 受限宿主接口只返回 String/JSON array，不能代表完整 Any/Rhino 对象管线。现阶段继续 fail-closed，不把字符串化结果冒充上游 typed compatibility。
- **验证状态：** 仅固定上游源码与本地实现静态对照；未修改运行时代码，未执行 Gradle、单元测试或 CI。
- **下一步：** 建立 Mode-specific typed intermediate value contract，明确 Elements、JXNode、JSON ReadContext/object、Regex capture rows、JS/WebJS raw values 的生产与消费边界，再实现多段 collection dispatcher 和针对性 fixtures。

## 2026-12-12 Task 4.27.484 与第三类 0973+ 单主线整合决策

- 用户明确要求两项任务整合，不允许在两种实现方式之间反复切换。现统一为一个 `main` 主线、一个 Legado 核心完成工作流、一个公开 SourceRule 执行入口和一个生命周期失效协调器目标。
- 任务职责：0973+ 属于第 2 阶段 AnalyzeRule/AnalyzeUrl；Task 4.27.484 属于第 5 阶段批量正文、缓存令牌与持久化。共用同一来源/书籍/章节身份和最终端到端验收链，按六阶段顺序推进，不跳阶段。
- Task 4.27.484 历史实现提交 `e66a5414be44ba2020421e438d55af721caee651` 的改动范围包括 ChapterContentCache/SaveFence/SourceChapterContentService、SourceRevisionRegistry、FileChapterContentCache、Factory/Catalog wiring 与生命周期测试。它实现过 descriptor revision、source/book epochs、owner metadata、精确 owner invalidation、cache/runtime cleanup fan-out 与清理重试，但历史 Android debug CI 在 app unit-suite 步骤失败，后续 focused test 与 exact-HEAD 成功验证未得到证据；不得标记通过。
- 历史分支 `integration/legado-upstream-runtime` 与当前 main 严重分叉（本次实时比较快照 ahead 3621 / behind 2540（2026-12-12；后续分支变化会使数字过期）），不可整分支合并或切回。仅把经审查仍有效的单项实现移植并重整到 main。
- 当前 main 尚未包含上述 Task 4.27.484 的完整生命周期实现；当前阶段继续完成 0974 及后续 AnalyzeRule/AnalyzeUrl。待第 3、4 阶段完成后，在第 5 阶段将 4.27.484 要求一次性整合到当前 main，再进行同一搜索→详情→目录→正文链组合验证。
- 本次已更新 `AGENTS.md` 与 `docs/LEGADO-CORE-QUICK-START.md`，固定上述单主线规则；仅提交文档，未改产品代码、未启动/取消 CI、未构建 APK、未运行测试。当前任务不构成代码合并或验收完成。


## 2026-12-12 Task 4.27.484 与 0973+ 差异/遗漏审计补充

- **合并状态校正：** 单主线/单执行入口/单生命周期协调器的决策已写入规则文档，但这只是计划统一，不是代码合并。main 当前已具备 0973 的 context-enabled URL-list SourceRule pipeline；其新增测试源码未执行。Task 4.27.484 的完整实现仍未进入 main。
- **当前 main 逐项核对：** `ChapterContentCache.kt` 只有简单 `get(sourceId, bookUrl, chapterUrl)` / `put(...)`；没有 `ChapterContentSaveToken`、`beginSave`、`isCurrent`、章节/书籍/来源失效接口。当前 `SourceChapterContentService.load` 在缓存读取前、网络请求/解析后和写缓存前没有 descriptor revision/currentness 检查；缓存写入直接 put，无 token fencing。当前 `FileChapterContentCache` 只用 sourceId+bookUrl+chapterUrl 的 SHA-256 作为文件键，存储 title/text/nextPageUrl/previousChapterUrl/savedAt；没有 ownerVersion/ownerSourceId/ownerRevision/ownerBookUrl/ownerChapterIndex/ownerChapterUrl，也没有 source/book owner purge。main 未发现 `ChapterContentSaveFence`、`SourceRevisionRegistry`、`HostSourceLifecycleCoordinator`。
- **4.27.484 历史候选能力（逐项核实后决定是否保留）：** (1) 完整书源 descriptor revision 快照和稳定摘要；(2) 请求开始时捕获 descriptor revision、chapter generation、source epoch、book epoch；(3) cache hit 必须匹配完整 owner identity；(4) 在途请求在 descriptor 被替换/删除或 source/book/chapter 被失效后，不得返回旧内容或提交旧缓存；(5) cache publication 与 fence 检查原子化；(6) owner metadata 持久化和精确 owner cleanup；(7) 一个 coordinator 对所有缓存与脚本运行时进行失效扇出；(8) descriptor 已提交但清理失败时返回可诊断失败，并允许后续操作重试清理。
- **当前架构差异：** 历史提交 `e66a5414be44ba2020421e438d55af721caee651` 的 catalog wiring 面向旧 AtomicFile catalog；main 当前 `FileBookSourceCatalog` 是兼容 facade，Room `LegadoRoomBookSourceCatalog` 是唯一实时书源写入者。必须把 revision snapshot publication、descriptor变更通知和 cleanup retry 放在 Room 的真实提交边界；不得把旧 catalog 当成当前写入源。
- **历史实现不能照抄的缺口：** 历史 `HostSourceLifecycleCoordinator` 只清理第一个 Rhino runtime（`firstOrNull()`），多实例会漏清；应逐一清理全部存活实例并聚合错误/正确传播 cancellation。历史 `SourceRevisionRegistry` 对 rawJson 缺失的手工 source 直接判为 current，实质是未跟踪；新实现必须区分 verified / untracked / stale，不能把 untracked 当作已验证。清理失败重试需覆盖导入替换、启用状态变化、删除等所有 descriptor mutation。
- **缓存兼容性遗漏：** 历史 owner 采用 sourceId+revision+bookUrl+chapterIndex+chapterUrl，而现有 main 文件键按 chapterUrl。实施前需明确 cache key canonical identity、TOC 重排/章节 URL 改变的处理、旧无 owner metadata 缓存的兼容策略、AtomicFile .bak 恢复与清理、损坏/超限条目处理，以及 cache TTL/offline fallback 在 source revision 变化时必须失效的规则。不可只加 owner 字段而忽略旧条目。
- **候选回归范围（仅针对经核实确实缺失的能力）：** descriptor import/replace/enable/disable/remove 的快照更新；网络前旧 descriptor 拒绝；请求中途替换/删除；章节/书籍/来源 epoch fence；同一章节不同 descriptor revision 不串写；缓存命中 owner 精确匹配；cache write 与 invalidate 竞争；多个 runtime/cache 实例 fan-out；清理失败后重试；legacy cache 无 owner 字段；Room 提交成功但清理失败的恢复路径。当前 main 已覆盖的场景沿用现有实现和测试，不再另建一套。历史 Android debug CI 曾在 app unit-suite 失败，且后续 focused validation / exact-HEAD 成功证据不足，不能当通过。
- **分支比较快照：** 2026-12-12 本次 GitHub compare：`integration/legado-upstream-runtime` 相对 `main` ahead 3621 / behind 2540。该值只代表本次快照；继续禁止整分支合并，仅逐项移植。
- **本次审计边界：** 只读取 main 当前文档/接口/实现和历史提交 diff；仅更新本清单与 quick-start 审计说明；未改产品代码，未运行 Gradle/单测/CI，未构建 APK，未使用服务器，未启动或取消 CI。下一步仍是 0974，完成第 2 阶段后依序进入第 3、4 阶段；第 5 阶段仅实施经当前 main 全面核查后确认确实缺失且仍有价值的生命周期/缓存能力，已覆盖部分不重复实现。


## 2026-12-12 用户澄清：历史 Task 只保留增量价值，当前 main 优先

- 用户明确说明：历史 Task 中有帮助的信息可以记录；如果当前 main 已覆盖旧 Task 的要求，则以当前 main 为准，不需要保留旧实现或再次补做。
- 因此，Task 4.27.484、0973 及其他历史 Task 都按增量差异处理，而非整项任务搬运。分类规则：**已覆盖/被当前实现取代**（记录覆盖，不重复开发）；**部分覆盖**（只记录精确缺口）；**当前确实缺失且仍有价值**（保留候选）；**过时/冲突/重复/不再需要**（舍弃，不进入当前待办）。
- 当前 main、当前测试和固定上游契约优先于旧 Task 文档、旧分支和历史提交；不得为了匹配旧 Task 而降级 main、恢复旧路径、引入重复实现，历史实现细节也不自动等于产品需求。
- 本次差异审计中列出的 4.27.484 缓存/生命周期项目统一视为“待逐项核实的候选能力”，不能一概标成必须移植。实施前需再核对 main 的所有相关模块、接口与测试；如果已有其他模块覆盖，应归为已覆盖并删除重复待办。
- 后续汇报仅列：当前已覆盖、部分覆盖、真正缺失、明确舍弃。不得把旧任务的历史失败或未完成状态直接套到当前 main 已有实现上；也不得把历史测试失败当作当前实现失败的证据。


## 2026-12-12 当前 main 重复代码清理

- 审查基准：本次任务开始时实时读取的 `main` HEAD `f6402cfb7406a829b2196eba24063af61435d5dc`；修改均直接提交到唯一 `main`。
- 完全重复文件扫描未发现项目代码文件的相同内容副本。`third_party/legado-rhino/LICENSE` 与 `third_party/legado/LICENSE` 是完全相同的第三方许可文本，保留两份以维持各 vendored 目录的许可声明。
- 已消除 `CssChapterContentParser` / `CssTocParser` 重复的 link selector normalizer：提取到 `LegadoLinkRuleNormalizer.kt`，两个调用方直接使用共享函数，避免以后两处语义漂移。
- 已删除 `CssBookInfoParser.splitPutAssignments` 未使用私有函数；没有删除仍承担兼容职责的 `parse`/`parseWithScripts` 两种入口。
- `normalizeJsonRule` 等同名函数暂不合并：当前各处对 JSON body 检测、裸路径规范化和上游阶段的约束不同，机械合并可能改变语义。
- 验证边界：静态源码审查；未运行 Gradle、单元测试、CI 或 APK 构建。后续仍按 0974 继续，不启动/取消 CI。


## 2026-12-12 第二阶段 initial-payload shortcut reconciliation（0974）

- **固定上游对照：** `AnalyzeRule.getStringList(ruleList, ...)` 在 NativeObject 与 LinkedTreeMap 两条特殊分支都只取 `ruleList.first()`。NativeObject 先执行 `putRule`、`SourceRule.makeUpRule`，再按 JS、JSON、`getParamSize()>1` 返回展开规则文本、否则 property lookup；replacement 对 List 每项或标量整体执行。LinkedTreeMap 只按首个 SourceRule 构造后的 `rule` key 直接取值，不执行 @put/makeUpRule/selector/replacement。最终 null、String 换行拆分、List 保留，以及 URL 模式非 List→空列表/逐项绝对化去重的边界沿用上游。
- **当前 main 已覆盖：** `LegadoInitialPayloadEvaluator.evaluateList` 已有上述 NativeObject/LinkedTreeMap 快捷路径；URL-list dispatcher 在 initialPayload 存在时独立路由，不进入 context-enabled 普通多段 SourceRule pipeline；`contentIsJson` 传给 parser/preparer；context session 使用同一 raw-rule cache。原有测试已覆盖空值、null、非 List、String/List、replacement、URL normalization、异常/取消传播和原始对象 identity。
- **本轮消除重复：** scalar/list 分支原先各自重复首个 SourceRule 的 cache/parser 获取；NativeObject list 还内联了一份与 scalar 分支相同的 prepare + JS/JSON/property dispatch。现统一为 `firstSourceRule(...)` 和 `evaluateNativeObjectValue(...)`；scalar/list 只保留各自结果转换差异，不建立第二套执行流程。
- **新增4项回归源码：** LinkedTreeMap first-SourceRule-only；NativeObject first-SourceRule-only；`contentIsJson=true` 首次解析后，同一 Session 的 scalar/list 复用缓存 mode；NativeObject list 多参数 makeUpRule 返回展开表达式，不误做 property lookup。`LegadoInitialPayloadTest` 当前37个 `@Test`，未执行。
- **未发现需改变的上游边界：** collection-root `getElements` 仍独立，不调用 `makeUpRule`/replacement；普通 Map 不升级为 LinkedTreeMap shortcut；NativeArray/NOT_FOUND 的宿主识别门禁不在本阶段擅自放宽。
- **验证边界：** 仅固定上游静态对照、源码修改与 GitHub 回读；未运行 Gradle/单测/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。下一步0975继续第2阶段重复逻辑审查。


## 2026-12-12 历史 Task 0601–1003 阶段归属核查

- 新增 `docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md`，记录六阶段归属与错位项。
- 发现明确跨阶段/提前项：0801–0802 是第二阶段 AnalyzeUrl/HTTP 重试，虽插在第一阶段模型任务编号区间；Task 4.27.484 是第五阶段章节缓存令牌/持久化，不能插队实施；0946–0947 中 BaseSource 的 `java.putConcurrent`、batch/blocking/`java.ajaxAll` host ABI 留第三阶段；1000–1001 的 InputStream/image host 真实接线留第三阶段，当前只做了第二阶段边界审计。
- 0832–0846 的静态审计、计数、CI 运行与失败分析属于阶段辅助验证，不是独立开发阶段；0846 的代码修复仍属第一阶段。
- 其余主体：0601–0800（剔除 0801–0802）及 0805–0842 属第一阶段；0850–0999、1002–1003 属第二阶段。1000–1001 的审计归第二阶段，宿主实现归第三阶段。
- 继续按 AGENTS.md 六阶段顺序推进第二阶段；历史 Task 只作为候选需求，逐项对照当前 main，已覆盖不重做、部分覆盖只补精确缺口、过时冲突项丢弃。测试源码/静态审计不等于测试通过。
- 本次只做归属审计与文档更新，未启动/取消 CI、未运行 Gradle/测试、未构建 APK、未使用服务器，原版 APK 与原始数据保持只读。


## 2026-12-12 第二阶段 getStringList 空 SourceRule mode dispatch 与 replacement（1021）

- **固定上游合同：** pinned AnalyzeRule.getStringList(ruleList) 对普通 content 逐段执行 putRule、makeUpRule，随后 result ?: continue；只有 rule.isNotEmpty() 才进入 WebJS/JS/JSON/XPath/Default mode dispatch。空/blank rule 不执行 mode evaluator，保留前一阶段 result；该段若有 replaceRegex，仍对保留值执行 replacement（List 逐项 toString() 后替换，非 List 对整体 toString() 替换），再进入下一段。无 replacement 时原值直接进入下一段。
- **模式核对：** Default/CSS（@@ 强制空 selector）、XPath、JSON、JS 的空表达式及 Regex 空 nested {{empty-rule}} 均在 pipeline 中跳过 mode dispatch；后续 JS segment 收到原值或 replacement 后的新值。WebJS 的空表达式与 suffix 开/关在 WEB_JS preparer 边界单独验证；未将 WebJS callback 行为误写成已端到端执行测试，且保留固定上游 JS/WebJS 双扫描顺序。
- **当前实现：** evaluateSourceRuleStringList 已在 prepare/null gate 后以空表达式保留 current，随后统一执行 replacement；与固定上游一致，未发现生产代码缺口，不新增第二条执行路径。
- **回归源码：** 新增 getStringListBlankSourceRuleSkipsEveryModeButStillAppliesReplacement，覆盖六种模式、replacement 开/关及后续 JS 输入；LegadoRuleExpressionDispatcherTest 由98项增至99项。
- **验证边界：** 固定上游静态对照与 GitHub 源码回读；未运行 Gradle/单测/CI，未启动/取消 CI，未构建 APK，未修改 workflow，未使用服务器；原版 APK/数据只读。下一步1022核对 NativeObject/LinkedTreeMap shortcut 的空规则与 replacement 边界。


## 2026-12-12 第二阶段 initial-payload getStringList 空规则、replacement 与首规则-only（1022）

- **固定上游合同：** NativeObject shortcut 只消费首个 SourceRule，先执行 putRule/makeUpRule；JS mode 即使 rule 为空仍调用 evalJS，JSON mode 即使 rule 为空仍调用 getStringList；其他 mode 按 getParamSize() 决定返回展开 rule 或直接 property lookup。只对非 null 结果应用 replacement，List 按 item.toString() 逐项替换，scalar 整体字符串化后替换。后续 SourceRule 不执行。
- **LinkedTreeMap 合同：** 只按首个 SourceRule 构造后的 rule 直接查 key，不执行 putRule、makeUpRule、mode dispatch 或 replacement；即使规则含 replacement suffix，该 suffix 仍属于 lookup key；后续 SourceRule 忽略。
- **当前实现：** LegadoInitialPayloadEvaluator 的 NativeObject evaluateNativeObjectValue/evaluateList 与 LinkedTreeMap first.rawRule lookup 对齐 pinned upstream；无生产代码缺口，不新增第二条 pipeline。
- **回归源码：** 新增 nativeObjectGetStringListBlankRulesKeepShortcutDispatchAndApplyReplacement，覆盖 Default/CSS、XPath、JSON、JS、WebJS、Regex 空规则与 replacement 开/关；新增 initialPayloadEmptyFirstRuleUsesOnlyItsShortcutAndKeepsReplacementBoundary，覆盖 LinkedTreeMap 空 key/suffix key、NativeObject replacement 和后续规则忽略。LegadoInitialPayloadTest 由39项增至41项。
- **验证边界：** 固定上游静态对照与 GitHub 源码回读；未运行 Gradle/单测/CI，未启动/取消 CI，未构建 APK，未修改 workflow，未使用服务器；原版 APK/数据只读。下一步1023核对 initial-payload null/非 List/String newline/isUrl finalization 结果形状。


## 2026-12-12 第二阶段 initial-payload getStringList 结果形状与 URL finalization（1023）

- **固定上游合同：** AnalyzeRule.getStringList 在 pipeline 结束时先对 null 返回 null；String 按换行拆分；isUrl=false 直接执行 unchecked List<String> cast（非 List 返回 null，不逐项字符串化）；isUrl=true 对 List 每项执行 toString()，按 redirectUrl 解析相对 URL，过滤空 URL，并按首次出现顺序去重。非 List 非 String 在 URL 模式返回 emptyList。
- **当前实现：** NativeObject 与 LinkedTreeMap shortcut 最终共用相同的 split/type/finalization 分支，null、String、List、非 List 及 URL 处理均与固定上游一致；不增加 shortcut 专用 URL pipeline。
- **回归源码：** 新增 initialPayloadStringAndNullListUrlResultsSplitResolveAndDeduplicate，覆盖两种 initial payload 的 String newline split、List null→字面 null URL、relative resolution 与 dedup。LegadoInitialPayloadTest 由41项增至42项。
- **验证边界：** 固定上游静态对照与 GitHub 源码回读；未运行 Gradle/单测/CI，未启动/取消 CI，未构建 APK，未修改 workflow，未使用服务器；原版 APK/数据只读。下一步1024继续第二阶段普通 SourceRule URL-list finalization 与 shortcut 一致性审计。


## 2026-12-12 第二阶段 AnalyzeByRegex SourceRule scalar/collection parity（1024）

- **固定上游合同：** AnalyzeRule getElement/getElements 对 Regex mode 使用 splitNotBlank("&&")；中间 stage 对每个 match 的 group0 无分隔拼接后传给下一 stage。最终 scalar getElement 只取第一个 match 并返回 group0 与所有 capture；optional null capture 通过 !! 触发 NPE。最终 collection getElements 遍历所有 match，每行保留 group0 与 captures，null capture 转为空字符串。空白 stage 在 splitNotBlank 时丢弃。
- **当前实现：** evaluateSourceRuleElementRow 与 evaluateSourceRuleRows 的 stage 分割、拼接、first/all match、capture null 差异与固定上游一致；现有 LegadoRegexElementEvaluatorTest 27项源码覆盖相关边界，无生产代码缺口。
- **安全边界：** 本地 Regex timeout、输入/模式/输出/捕获上限作为执行资源保护保留；它们不是固定上游语义，不将其描述为上游兼容行为，也不在本任务擅自移除。
- **验证边界：** 固定上游静态对照与 GitHub 源码/测试回读；未运行 Gradle/单测/CI，未启动/取消 CI，未构建 APK，未修改 workflow，未使用服务器；原版 APK/数据只读。下一步1026核对 getElement/getElements 在各 mode 下的单元素/集合结果形状与最终 unwrap 分界。


## 1026（2026-12-12）

- 1026（AnalyzeRule getElement/getElementsRaw/getElements mode result shape 与 raw/final unwrap 分界）：固定上游矩阵：getElement 的 CSS→Jsoup Elements、XPath→List<JXNode>、JSON→getObject 原始值、JS→原始 Any、WebJS→Map/null、Regex→首个 capture row；getElementsRaw 的 CSS→Elements、XPath→JXNode 列表、JSON→getList 列表（非 List/读取失败为空）、JS→原始 Any、WebJS→Map 数组/null、Regex→capture rows。getElements 仅在最终阶段展开 List/Array/NativeArray，过滤 null 与 Scriptable.NOT_FOUND；标量/普通对象/null 返回空列表。当前 getElement typed dispatcher 已保留上述各模式原生形状；新增 LegadoCollectionPipelineEvaluator.evaluateRaw 作为多段 getElementsRaw 对应入口，返回最终 mode-native stage envelope，evaluate 统一调用 unwrapFinalValues 对应 getElements。发现旧 evaluateSourceRuleElements(context) 是有损 List<String> 投影而非 getElements 等价入口，且无法表达 initialPayload；现对 typed initialPayload fail-closed，要求使用 typed collection pipeline。新增3项 pipeline raw/final 边界测试、1项 getElement 六模式结果形状测试、1项 legacy projection 门禁测试；LegadoCollectionPipelineEvaluatorTest 40项、LegadoRuleExpressionTypedCollectionTest 11项，均未执行。未接第三阶段宿主 ABI。

- **验证边界：** 固定上游 AnalyzeRule/AnalyzeByJSoup/AnalyzeByXPath/AnalyzeByJSonPath/AnalyzeByRegex 静态对照；GitHub 源码与测试回读。未运行 Gradle/单测/CI，未构建 APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。此前 Run #345 编译失败仍未有后续验证证据。
- **下一步：** 1027，继续第二阶段 AnalyzeRule/AnalyzeUrl，按当前 main 与固定上游核对下一项实际差异；不进入第三阶段宿主 ABI，不重复已覆盖的返回形状/最终解包合同。


## 2026-12-13 第二阶段 AnalyzeUrl URL-option 嵌套 header Map 顺序（1032）

- **固定上游合同：** `GSON` 的 `MapDeserializerDoubleAsIntFix` 将 JSON object 读入 `LinkedTreeMap`，其 entry iteration 保留输入插入顺序；`AnalyzeUrl.init()` 对每个 header value 调用 `toString()`，因此嵌套对象的键顺序会影响最终 header 文本。
- **差异与修正：** 本地 `LegadoUrlResolver.legadoUrlOptionValue` 曾用 `TreeMap` 排序嵌套对象键，偏离固定上游。现改用 `LinkedHashMap` 保留 JSON 输入顺序；同步修正已有测试对 `{token=abc, enabled=true}` 的期望。
- **提交：** 生产 `3df3b057a405bba2d17a95612c5a77527202d81b`；测试 `d928bc544940ba8c737866cf9d8f3b2598c7e1ea`。
- **验证边界：** 已对照固定上游 `GsonExtensions.MapDeserializerDoubleAsIntFix` 与 `AnalyzeUrl.UrlOption.getHeaderMap/init` 并回读 main；未运行 Gradle/测试/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。


## 2026-12-13 第二阶段 AnalyzeUrl UrlOption Gson 字段直读与空白值（1033）

- **固定上游合同：** `AnalyzeUrl.analyzeUrl()` 通过 `GSONStrict.fromJsonObject<UrlOption>`（失败再用 `GSON`）直接反射填充私有字段，不调用 `UrlOption.setType/setCharset/setDnsIp/setJs/setBodyJs` 等 setter。固定上游 `StringJsonDeserializer` 对 JSON primitive 原样返回字符串，因此 `""` 与 `" "` 不会自动归一化；`getStrResponseAwait()` 以 `type != null` 选择二进制分支，data URI 解码本身不要求 type 非空白，只要求 URL 命中 data URI 规则。
- **差异与修正：** 本地此前把多个字段按 setter 语义用 `isNotBlank` 清空、trim `dnsIp/resolveIp`，并将空白 body 转 null；工厂又以 `type.isNullOrBlank()` 阻断 data URI。现保留 Gson 直读字段值、只用 `type == null` 关闭 type 分支，并同步修正 data URI gate；空 charset 仍按上游默认编码，纯空格 charset 保持非法。
- **回归源码：** resolver 测试覆盖空/空白 charset、origin、js、bodyJs、type、dnsIp 与 body；factory 测试覆盖空白 type 的 data URI 与 HEAD→GET 语义。
- **提交：** 生产 `2b70703b7564e9521b124488bba42c479fcfc55e`、`a9de0db35a7578460488dfc2569f4816a11e2cf6`；测试 `db0476c54e1cb48599dfab331b9342da0d980d15`、`20f6b085cd0c37f14461a50bc7132f698825abef`、`f23494a39f558087663baee9223f488f07206c9b`。
- **验证边界：** 固定上游源码对照与 GitHub 回读；未运行 Gradle/测试/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。


## 2026-12-13 第二阶段 AnalyzeUrl UrlOption Long 字段精确整数转换（1034）

- **固定上游合同：** `UrlOption.serverID` 与 `webViewDelayTime` 是 `Long?`；Gson Long adapter 只接受能精确表示为 Long 的整数值，非整数或溢出会使整个 UrlOption 反序列化失败，随后 AnalyzeUrl 按无有效 options 处理。
- **差异与修正：** 本地 `JsonPrimitive.asLong` 对小数可能调用 Number.longValue 并截断，导致 `42.5` 被错误接受为 `42`。现改用 `BigDecimal.longValueExact()`，保留 `42.0 → 42L`，拒绝小数、非数字和 Long 溢出。
- **回归源码：** 新增 `longTypedOptionsRequireAnExactInRangeIntegerLikeGson`，覆盖整数小数表示、fractional number/string、Long overflow 与 `webViewDelayTime` 类型错误。
- **提交：** 生产 `6b928230c7a10cce5f9f23ce16e6995e6b75ec13`；测试 `59dd4541ef874a564d9bb3609afba3cef8810032`。
- **验证边界：** 固定上游字段类型与 Gson 转换合同对照并回读 main；未运行 Gradle/测试/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。


## 2026-12-13 第二阶段 AnalyzeUrl JSON body Gson Any 往返序列化（1035）

- **固定上游合同：** `UrlOption.body` 是 `Any?`；JSON object/array 经 Gson Object adapter 读取为 insertion-ordered map/list，数值使用 `LONG_OR_DOUBLE`，`getBody()` 再调用项目 `GSON.toJson(it)`。该 GSON 配置启用 pretty printing、禁用 HTML escaping，默认不序列化对象 null 字段。JSON 字符串 body 则直接原样返回，不再二次解析。
- **差异与修正：** 本地此前对 object/array 直接 `JsonElement.toString()`，保留原始数值词法形式并输出紧凑 JSON。现先按 Long-or-Double 语义转换为 Kotlin 值，再用 pretty/disableHtmlEscaping Gson 序列化；Map 使用 LinkedHashMap 保留属性插入顺序，普通 String body 不变。
- **回归源码：** 新增 `jsonObjectBodyMatchesPinnedGsonAnyDeserializationAndSerialization`，覆盖 `1.00`→`1.0`、`1e3`→`1000.0`、HTML 字符不转义及 null 对象字段省略；新增 `bodyStringIsPreservedWithoutParsingAsJson`。
- **提交：** 生产 `4565f341ead189538dcad487fc7c3e57f9295cd3`；测试 `19b5d7ec8b31154284322975d8ca2c560bc87e06`、`781e074190cf4b411f331d2af59c6eb1efd7c3f6`。
- **验证边界：** 固定上游 `GsonExtensions` 与 `AnalyzeUrl.UrlOption.getBody()` 对照并回读 main；未运行 Gradle/测试/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。


## 2026-12-13 第二阶段 AnalyzeUrl charset 惰性校验与 dnsIp alternate 顺序（1036）

- **固定上游合同：** `UrlOption.charset` 在 `AnalyzeUrl.encodeParams` 中仅用于实际 query/form 编码；URL-option `js` 在编码前执行。无 query、POST JSON/XML body、显式 Content-Type body、或 URL js 移除 query 时，不会因为未使用的 charset 而失败。`dnsIp` 使用 Gson `@SerializedName(value="dnsIp", alternate=["resolveIp"])`，两个名称都出现时按 JSON 字段处理顺序最后写入值生效。
- **差异与修正：** 本地此前在 resolver/factory 无条件校验 charset，并在 URL-option js 前用指定 charset 编码中间 URL。现中间 URL 仅做 URI-safe 预处理；非法 charset 仅在实际编码阶段才报告。实际编码失败使用专用 `AnalyzeUrlParameterEncodingException` 标记，避免 `isTest` 把初始化阶段异常转成 HTTP 200 合成响应。dnsIp 别名改为按 JSON entry 顺序取最后一个值。
- **回归源码：** resolver 覆盖无 query/带 query 的延迟校验和两个 dnsIp 别名顺序；factory 覆盖仅在 query/form 编码时失败；gateway 覆盖 URL js 删除 query 后请求成功，以及 `isTest` 不吞掉初始化编码错误。
- **提交：** 生产 `a420125a8dd6317f48d995577e4e2d32d2bd8747`、`f59349d83490fec4b3097cf3aa12578507bf8730`、`12779fcf7fa4e9e0fbc23e2d2ef0ce8bd0d75cad`、`a0e858e23e0f824e24e915bf839f80a4431c9508`、`b3e3292326d5d1814904095a4de505aa494f8503`、`a6fc865ce8a283958e48c54c24855c703f59f7d8`；测试 `3cbc2b1c1098ac3d29ccc9b6b875f25990df8a1e`、`1c3f17d74b4c0970712d7fcf5b5c5323582627f8`、`1ea900c5f74a38bbc439d4c0b938cb25a5aecbb4`、`5415fe1049be66e34d4b38e5e055c15d844bc483`、`a9b6056e0c8d42c844516b20bb3a8710a10e2ca5`。
- **验证边界：** 固定上游 `AnalyzeUrl.kt`、`AnalyzeUrlNetworkOptions.kt` 与 `GsonExtensions.kt` 对照并回读 main；未运行 Gradle/测试/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。


## 2026-12-13 第二阶段 AnalyzeUrl POST Content-Type 精确键名与空白分支（1037）

- **固定上游合同：** `AnalyzeUrl.initUrl()` 通过 `headerMap["Content-Type"].isNullOrEmpty()` 决定是否对普通 POST body 执行 `analyzeFields`；请求阶段先判断 `encodedForm` 非空或 `body.isNullOrBlank()`，满足即 `postForm`；否则精确 Content-Type 非空白时使用其 `toMediaType()`，其余情况 `postJson`。上游 form media 为 `application/x-www-form-urlencoded`（无 charset），JSON media 为 `application/json; charset=UTF-8`。
- **差异与修正：** 本地 encoder 误用 `isNullOrBlank`，导致 whitespace-only Content-Type 被当成缺省并 form 编码；transport 又大小写不敏感地读取 Content-Type，并用 `toMediaTypeOrNull` 静默吞掉非法媒体类型。现对齐 exact key、`isNullOrEmpty`/`isNullOrBlank` 两阶段差异、blank body 的 form 分支、上游 media type 字符串及严格媒体类型解析。
- **回归源码：** factory 覆盖小写 `content-type` 被忽略、空白精确 Content-Type 不触发 form 编码；socket transport 覆盖小写 header、空白 exact header、显式 Content-Type 下空 body 的最终媒体类型。
- **历史项分类：** retry 数字/default 转换由 0988 覆盖；HTTP status retry 在 body 消费前、IO failure 不重试由 0989 覆盖。当前 main 已具备，不重复实现。
- **提交：** 生产 `607f708994a51b56bb9254463d535ef4c2dc0200`、`5286bf7670e2c84b6fc39a13b34632d0401218b2`；测试 `b6a9f760b0722077f1c71186e112217beed00d4a`、`232e795f923eb9a79443764469b563517ee65612`。
- **验证边界：** 固定上游 `AnalyzeUrl.kt` / `OkHttpUtils.kt` 对照并回读 main；未运行 Gradle/测试/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。


## 2026-12-13 第二阶段 AnalyzeUrl source header JSON null 值（1038）

- **固定上游合同：** `BaseSource.getHeaderMap()` 通过 `GSON.fromJsonObject<Map<String, String>>` 解析 header；`StringJsonDeserializer` 对 JSON null 返回 null。`AnalyzeUrl.init()` 随后将每个 entry 的 value 调用 `toString()`，最终 header 值为字符串 `"null"`。`HttpHelper` 对 `User-Agent` 值 `"null"` 的分支会移除该头，不添加默认 UA。
- **差异与修正：** 本地 `SourceRequestFactory.parseHeaders()` 此前主动拒绝 null header value，导致本应按上游转成字符串的书源直接返回 `INVALID_SOURCE`。现将 JSON null 映射为字面字符串 `"null"`；primitive 仍按 `asString`，object/array 仍按紧凑 JSON 字符串。
- **回归源码：** `SourceRequestFactoryTest` 将“拒绝 null header”用例更正为“null 值字符串化”，覆盖 `User-Agent` 与普通 header 两个字段。User-Agent transport 的 `"null"` sentinel 移除分支已存在，本轮核实为已覆盖，不重复修改。
- **提交：** 生产 `5389a073130e6c78b6037deb8b7c142b15b8a709`；测试 `ddf8489868df3d9daa1f91b556ce81f880726b0a`。
- **验证边界：** 固定上游 `BaseSource.kt`、`GsonExtensions.kt`、`AnalyzeUrl.kt`、`HttpHelper.kt` 对照并回读 main；未运行 Gradle/测试/CI/APK，未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。

## 2026-12-13 第二阶段 AnalyzeUrl 默认 User-Agent 与 URL-option header 顺序（1039）

**1039（AnalyzeUrl 默认 User-Agent 与 URL-option header 顺序）：** 固定上游 BaseSource.getHeaderMap() 先解析 source headers；若不存在任何大小写变体的 User-Agent，先插入 AppConfig.userAgent；再按 hasLoginHeader 与初始 URL 同站判断合并 login header；AnalyzeUrl.analyzeUrl() 最后按精确键名应用 URL-option headers。此前本地 transport 在所有 headers 合并后才尝试补默认 UA，导致仅提供小写 user-agent 的 URL-option header 错误抑制默认 UA。现为 SourceHttpRequest 增加显式默认 UA 插入时序标记：默认 UA 在 URL-option headers 之前加入；精确 User-Agent option 替换默认值，大小写不同的 option key 与默认 UA 并存；直接 transport 调用保留原 fallback。新增 factory 与真实 socket transport 回归源码。生产提交 ba3ad8d5e98d1a7d3db0161bcf7fd67b99b80dd5、6542b08f7bf4a90a1b5ab9a7e988ea7db58326ab、3bea0e1da8d22929de2b5d24fe6cb6415aa14623；测试提交 a8ef49ac00402aabe305d92ea8d73064942f7139、bfae02067e7cba02f99946ed29e24d527a5e45c5。固定上游对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不视为验证通过。**阶段边界更新（1042）：** 登录头同站门禁与精确键名优先级已作为获准的跨阶段最小桥接实现；动态 source header JS 与 putLoginHeader() 的 CookieStore side-effect 仍属第三阶段待办。


## 2026-12-13 Task 1042（source-only）

- 对齐 AnalyzeUrl.init() 原始 mUrl 同站门禁、BaseSource source/default/login headers 顺序与 URL-option 最后精确键名覆盖；保留显式 headerMapF bypass。
- SourceHttpRequest / LegadoResolvedUrl 追加兼容字段；factory 计算同站 eligibility；login-session 重建 source/default → login → URL-option 三层 headers。@js: 后缀剥离与 public-suffix null/fail-open 语义已补齐。
- 新增回归源码：同站子域、跨站、相对 URL、非 URL source key、初始 URL 与 URL-option JS 改写、exact-key precedence、跨站抑制、UA 顺序、public suffix。
- 提交：19e635ee7d6c2427a0a3a512c4517597e742bfb5、5011a51ea24e7d6729c26776f838852eee524812、1b155bc814feac19b8180e826400930f1adf5720、54fe19b5831b40fccedd5a045ef5140da7383361、a25b51fdabb0a7f04878170eff81cec764a12846、357e5274eb15845f19e9b1840f5ea949dd502e8f、c552d22196a5247bb38d4e4031775f7bc201c532、b560658ff33d06e6180585a3fd3088312df321ea。
- 只做固定上游静态对照与 GitHub 回读；本地 Gradle/测试未运行。自动 push Actions 49003853731 与 49003872739 因 LegadoRuleExpressionDispatcher.kt 编译错误失败；其余 push 触发的运行有取消、运行中和排队状态。未手动启动/取消 CI。1042 未验收。


## 2026-12-13 Task 1043（source-only）

- 对照固定上游 `AnalyzeRule.SourceRule.splitPutRule()` 与 `StringJsonDeserializer`：primitive 转为 `asString`，JSON null 由后续 `getString(null)` 写入空字符串，数组/对象转为紧凑 JSON 文本。
- 本地解析器原先只保留 primitive/null，忽略非 primitive JSON 值；修复为保留 object/array 的紧凑 JSON 文本。由于固定上游与本地 `putPattern` 都使用不跨越 `}` 的捕获语法，当前可直接覆盖的回归边界是数组值；嵌套对象值不扩大语法范围。
- 新增 parser 回归：数组值紧凑序列化、primitive 与 null 语义。dispatcher 的 `3fd67f2` 修复本轮已静态复核，仍未编译验证。
- 仅 GitHub 源码回读；未运行 Gradle/测试/CI，未构建 APK，未使用服务器；未手动 dispatch/cancel CI。文档提交使用 `[skip ci]`。


## 2026-12-13 Task 1044（source-only）

- 对照固定上游 `AnalyzeRule.SourceRule.splitRegex()`：`regexPattern` 匹配的每个 `$n` 都加入 `ruleParam/ruleType`；`$0` 的 type 为 default，因此不做 capture substitution，但仍计入 `getParamSize()`。
- 本地 parser 原先跳过 `$0` token，导致其与相邻文字合并成单个 part。NativeObject 快捷分支按 `parts.size > 1` 对应上游 `getParamSize() > 1`，因此会在例如 `prefix$0suffix` 上误做 property lookup。
- 现将 `$0` 保留为独立 literal part，最终展开文本不变；新增 parser parts 结构测试与 NativeObject list 快捷分支回归。
- 仅 GitHub 源码回读；未运行 Gradle/测试/CI，未构建 APK，未使用服务器；未手动 dispatch/cancel CI。文档提交使用 `[skip ci]`。


## 2026-12-13 — Task 1045

- **1045（AnalyzeRule `$01` 前导零捕获编号回退）：** 固定上游 `splitRegex()` 将 `$01` 的数字部分解析为索引 1，但仍把原始 token `$01` 存入 `ruleParam`；`makeUpRule()` 在输入不是 List 时回退插入原 token，因此结果保留 `$01`。本地 parser 此前只保存规范化索引 `1`，preparer 回退时会错误输出 `$1`。现改为保留原始捕获 token，执行列表捕获时再解析索引；新增 parser/preparer 回归覆盖 `$01` 对 List 与 scalar 的不同结果。仅固定上游静态对照与 GitHub 回读；测试未执行。 固定上游源码路径：`AnalyzeRule.SourceRule.splitRegex()` / `makeUpRule()`。本次仅修改 SourceRule parser/preparer 与对应 JVM 回归源码，并同步快速入口、Runtime 索引和 CI 简表。未运行 Gradle、测试、CI 或 APK 构建；原版 APK/数据保持只读。

## 2026-12-13 第二阶段 AnalyzeRule 捕获组 List 元素类型语义（1046）

- 上游合同：固定上游 AnalyzeRule.SourceRule.makeUpRule() 使用 result as? List<String?> 读取 $n 捕获组；List 元素按 String 类型访问，null 不插入文本，越界为空文本；非 List 输入回退原始 token。
- 差异与修复：本地 LegadoSourceRulePreparer 原先使用 List<*> 并对捕获元素调用 toString()，额外接受并字符串化任意对象。现改为 List<String?> typed access，保留 $01 与标量回退行为。
- 回归源码：新增 null 捕获保持空文本、非字符串捕获触发类型转换失败的测试。
- 提交：生产 167045d796dd4f56c61b7662f808b7de112f834e；测试 8f6bd0a79a3d8de799c061c251a66887e9dd3785。
- 验证边界：仅固定上游静态对照与 GitHub 回读；未运行 Gradle/测试/CI。未手动启动/取消 CI、未构建 APK、未使用服务器；原版 APK 与数据继续只读。
- 下一步：继续第二阶段固定上游 AnalyzeRule / AnalyzeUrl 差异审计，优先检查尚未覆盖的 SourceRule 执行边界；不得把源码测试存在当作验证通过。

## 2026-12-13 — AnalyzeUrl UrlOption 字段覆盖审计（不新增 Task）

- 对照固定上游 `AnalyzeUrl.UrlOption` 完整字段列表核查本地 `LegadoUrlResolver` 与 `SourceRequestFactory`：method、charset、headers、body、origin、retry、type、webView/webJs、timeout、followRedirects、dnsIp/resolveIp、js、bodyJs、serverID 均有解析或对应传递；其中 WebView 相关字段仅在第二阶段边界内做类型/门禁处理。
- `webViewDelayTime` 已参与 Gson Long 字段类型校验，但未传入 WebView 执行器；其实际等待行为属于第三阶段 WebView 宿主能力，不能记为第二阶段已完成。未发现新的第二阶段缺口，不新增重复 Task。
- 仅固定上游静态对照与 GitHub 源码回读；未运行 Gradle/测试/CI，未构建 APK，未使用服务器；未手动 dispatch/cancel CI。原版 APK 与数据继续只读。
- 下一步：继续第二阶段尚未覆盖的 AnalyzeRule / AnalyzeUrl 执行边界审计；保留 Run #345 / dispatcher 编译修复未验证状态。

## 2026-12-13 — SourceRule 动态展开执行边界审计（不新增 Task）

- 对照固定上游 `AnalyzeRule.SourceRule.makeUpRule()` 与 `isRule()`，核查 `@get`、`{{...}}`、capture group、内嵌 JS 的逆序执行/正序拼接；JS null、Double 整数格式化与其他对象字符串化；nested rule 前缀分类；nested rule 与 `@put` 使用原始 AnalyzeRule content；replacement 在动态展开后执行及 cached SourceRule replacement sticky state。
- 当前 `LegadoSourceRulePreparer` / parser session 已实现对应行为，现有回归源码覆盖逆序副作用、nested rule 与 inline JS 的分流、原始 content 传递、replacement 时序、null/数组/对象转换、缓存复用和 sticky state。与固定上游对照未发现新的第二阶段差异，不新增重复 Task。
- 仅固定上游静态对照和 GitHub 源码/测试回读；未运行 Gradle、测试、CI 或 APK 构建；未使用服务器、未手动 dispatch/cancel CI。原版 APK 与数据继续只读。

## 2026-12-13 — NativeObject 参数计数与 AnalyzeUrl type 请求路径审计（不新增 Task）

- 对照固定上游 `SourceRule.splitRegex()/getParamSize()` 和 NativeObject `getString/getStringList`，核对 literal/capture/`$0`/`$01`/`$1–$99`/`@get`/`{{...}}` 的参数个数、makeUp 展开和 property lookup 分界。本地 parser 的 `parts.size` 与上游 `ruleParam.size` 一一对应；scalar/list 共享 `evaluateNativeObjectValue` 分派，已有测试覆盖 `$0` 与多参数展开；未发现新的计数或分派差异。
- 对照固定上游 `AnalyzeUrl.getStrResponseAwait()/getByteArrayAwait()/getResponseAwait()`：HTTP `type` 二进制响应经 `getResponseAwait` 仍进入 per-source concurrent limiter，且不受普通文本 `skipRateLimit` 绕过；Base64 data URI 在 HTTP/限流前直接返回；type 响应跳过 bodyJs/WebView/webJs 并保持 callTime=0。当前 `SourceHttpGateway`、`SourceRequestFactory` 与 `OkHttpSourceRequestClient` 的分支顺序一致，已有 gateway/transport 回归源码覆盖这些路径。
- 未发现确定性第二阶段差异，不新增重复 Task。仅固定上游静态对照与 GitHub 源码/测试回读；未运行 Gradle、测试、CI 或 APK 构建；未修改 workflow、未使用服务器、未手动 dispatch/cancel CI；原版 APK/数据继续只读。


## 2026-12-13 — Task 1047：AnalyzeRule JS→JSONPath 原生 payload 传递

- **固定上游合同：** `AnalyzeByJSonPath.parse(json: Any)` 对 `ReadContext` 原样复用、String 才按 JSON 文本解析、其他对象直接交给 `JsonPath.parse(json)`。因此 JS SourceRule 产出的 Map/List 必须以原生对象进入下一 JSON SourceRule，不能先转换为 Kotlin `toString()` 文本。
- **差异与修复：** 本地 scalar/list SourceRule 链此前将中间 `Any` 转成 `current.toString()` 并写入 `SourceDocument.body`，Map/List 会成为 `{title=Alpha}` / `[{title=Alpha}]` 这类非 JSON 文本。现为 `JsonPathRuleEvaluator` 增加 payload-aware scalar/list 入口；dispatcher 的 context-enabled scalar/list 链将当前原生 payload 直接传给 JSONPath。原始字符串响应路径保持不变。
- **回归源码：** 新增 JS→Map→JSON scalar 与 JS→List<Map>→JSON list 两条完整 SourceRule 链测试。
- **提交：** 生产 `2ce9210a026bc8b9162f2200456e53126e9c617d`、`b1c71e3454e88d3835be8b5e55583371c88d72bd`、`f13d9e1681a3111e91139dbba21ba77ba93e45ff`；测试 `ba0e608c04411df190504f3a62f93269c21285e9`。
- **验证边界：** 固定上游源码对照与 GitHub main 回读完成；未运行 Gradle/测试/CI、未构建 APK、未使用服务器、未手动 dispatch/cancel CI；原版 APK 与数据继续只读。dispatcher 历史编译修复仍未验证。
- **下一步：** 继续第二阶段 AnalyzeRule / AnalyzeUrl 剩余原生值跨 selector 边界及请求执行语义审计；不重复已覆盖的 1047。

## 2026-12-13 — Task 1048：AnalyzeRule JS→XPath 原生 payload 传递

- **固定上游合同：** `AnalyzeByXPath.parse(doc: Any)` 对 `JXNode`（元素节点保留原节点）、Jsoup `Document`、`Element`、`Elements` 分别处理，其他对象才按 `toString()` 解析。
- **差异与修复：** 本地 context-enabled scalar/list SourceRule dispatcher 此前把中间 payload 转成 `current.toString()` 写入 `SourceDocument.body`，再调用仅接受文本的 XPath 入口；JS 返回的原生 JXNode 因此失去节点上下文。现新增 payload-aware XPath scalar/list API，完整链路将当前 payload 直接传递；scalar 保留上游 `&&/||`，list 保留节点 `asString()` 语义。
- **回归源码：** 新增 JS→JXNode→XPath scalar 与 list 两条完整 SourceRule 链测试。
- **提交：** 生产 `6631e36ab37f6021e92f55fa16ad79f798ea6e14`、`3a76d2da772670b75f65ed840d0ddb8c7bb49b37`；测试 `d6dc628ece6f85264b5ebc7cd79aa1ed38c6f7cf`、`ecefb5a3687b169e763c039966062867c52e3ef8`。
- **验证边界：** 固定上游源码对照与 GitHub main 回读完成；未运行 Gradle/测试/CI、未构建 APK、未使用服务器、未手动 dispatch/cancel CI；原版 APK/数据继续只读。此前 dispatcher 编译修复仍未验证。
- **下一步：** 继续核对 JS 原生值进入默认 CSS SourceRule 的上下文保持，以及 AnalyzeUrl 余下执行边界；不重复 1047/1048。

## 2026-12-13 — Task 1049：AnalyzeRule 默认 CSS 原生 DOM payload 传递

- **固定上游合同：** `AnalyzeByJSoup.parse(doc: Any)` 对 `Element` 直接复用，对元素型 `JXNode` 使用 `asElement()`；其他对象才按 `toString()` 解析。
- **差异与修复：** 本地 context-enabled scalar/list SourceRule 默认 CSS 分支此前从 `SourceDocument.body` 重建 DOM，JS 返回的 Element/JXNode 丢失原节点上下文。现 `CssRuleEvaluator.evaluateFromPayload()` 按上游类型矩阵选择原生 root，scalar 选择路径基于该 root 执行；dispatcher scalar/list 两条默认 CSS 分支均传递当前 payload，普通文本路径保留 document URL baseUri。
- **回归源码：** 新增 JS→JXNode→默认 CSS scalar 与 list 两条完整 SourceRule 链测试。
- **提交：** 生产 `4ab737882f39747388b5507eef203f3009effc1a`、`551eaad8a2eb5115cf25cbe4206a731223e174c3`；测试 `d80f753cedd36e3f005aaa4cfd264c80dfd9fe4f`。
- **验证边界：** 固定上游源码对照与 GitHub main 回读完成；未运行 Gradle/测试/CI、未构建 APK、未使用服务器、未手动 dispatch/cancel CI；原版 APK/数据继续只读。
- **下一步：** 继续审计 AnalyzeRule 原生值跨模式边界与 AnalyzeUrl 尚未覆盖的执行行为；不重复 1047–1050。

## 2026-12-13 — Task 1050：AnalyzeRule 默认 CSS HTML 解析器上游语义

- **固定上游合同：** `AnalyzeByJSoup.parse(doc: Any)` 对普通 HTML 文本调用共享 `parseSourceHtml()`；该 helper 将 HTML namespace 的标签设为 self-closing，以兼容书源中的 `<a/>` 等旧写法。XML 声明仍使用 XML parser；原生 Element/JXNode 继续直接复用。
- **差异与修复：** 本地 CSS payload parser 此前对普通 HTML 使用默认 Jsoup HTML parser，忽略非 void 标签的 self-closing 标记，可能改变后续 CSS selector 的节点层级和文本归属。现 `CssRuleEvaluator.parsePayloadRoot()` 对 XML 保持 XML parser，对 HTML 使用与固定上游一致的 `TagSet.Html + Parser.htmlParser().tagSet(tags)`；保留本地 baseUri 行为。原生 Element/JXNode 路径不重建 DOM。
- **回归源码：** 新增 JS 返回 `<a/>` HTML 字符串后进入默认 CSS scalar/list SourceRule 的测试，覆盖上游 self-closing 行为。
- **提交：** 生产 `5e56ccd6eadb0afaa7d9890d8a2f205f9e472f10`、`48b941f8ea10ec543da75fb57f07b7756c25bf60`；测试 `ca0522b7f4168bfe471fe45ff6be419c40980a0e`。
- **验证边界：** 固定上游源码对照与 GitHub main 回读完成；未运行 Gradle/测试/CI、未构建 APK、未使用服务器、未手动 dispatch/cancel CI；原版 APK/数据继续只读。此前 dispatcher 编译修复仍未验证。
- **下一步：** 继续第二阶段 AnalyzeRule/AnalyzeUrl 其余确定性差异审计；不重复 1047–1050。

## 2026-12-13 — Task 1051：AnalyzeUrl enabledCookieJar nullable 语义

- **固定上游合同：** `AnalyzeUrl` 将 `enabledCookieJar` 初始化为 `source?.enabledCookieJar == true`；CookieStore 仅在严格为 `true` 时启用，false/null/无 source 均禁用。
- **差异与修复：** 本地 `SourceRequestFactory` 原先采用 `source.enabledCookieJar != false`，导致显式 null 仍启用 CookieStore。现改为 `source.enabledCookieJar == true`，保持上游三态行为。
- **回归源码：** 新增 `nullCookieJarFlagMatchesPinnedAnalyzeUrlAndDisablesCookieJar`；现有 true 默认和 false 测试共同覆盖 true/false/null。
- **提交：** 生产 `51f8847d5f1a4871a61aebee511dba2c1b7279ca`；测试 `5a09c34c0fc3e438515f9990f28a136029cac8dd`。
- **验证边界：** 固定上游源码对照与 GitHub main 回读完成；未运行 Gradle/测试/CI、未构建 APK、未使用服务器、未手动 dispatch/cancel CI；原版 APK/数据继续只读。
- **下一步：** 继续第二阶段 AnalyzeRule/AnalyzeUrl 尚未覆盖的确定性差异审计，不重复 1047–1051；保留 dispatcher 编译修复未验证状态。

## 2026-12-13 — Task 1052：AnalyzeRule Regex 多段无匹配短路

- **固定上游合同：** `AnalyzeByRegex.getElement/getElements` 每段执行前先检查 `matcher.find()`；中间阶段无匹配时直接返回 null/空集合，不再执行后续正则阶段。
- **差异与修复：** 本地多段执行器此前在中间阶段无匹配时将空字符串交给下一段，导致 `missing&&^$` 在空字符串上产生虚假匹配。现 `LegadoRegexElementEvaluator.evaluate`、`evaluateScalar`、`evaluateRowsWithStages`、`evaluateSourceRuleElementRow` 均在中间阶段零匹配时按上游结果形状短路。
- **回归源码：** 新增 `chainedRegexStopsWhenAnIntermediateStageHasNoMatches`，覆盖普通 collection、scalar、capture rows、SourceRule rows 和 SourceRule element row。
- **提交：** 生产 `1f0e6a30bca2087786a812a0a22134582da96f31`；测试 `360455a4b6363699f259d1809f3e77b39fb08c75`。
- **验证边界：** 固定上游源码对照和 GitHub diff 回读完成；未运行 Gradle/测试/CI、未构建 APK、未使用服务器、未手动 dispatch/cancel CI；原版 APK/数据继续只读。
- **下一步：** 继续第二阶段 AnalyzeRule/AnalyzeUrl 尚未覆盖的确定性差异审计，不重复 1047–1052；Run #345 dispatcher 编译修复仍未验证。

## 2026-12-13 — Task 1053：AnalyzeRule Regex 资源限制上游一致性

- **固定上游合同：** `AnalyzeByRegex.getElement/getElements` 与 `AnalyzeRule.replaceRegex` 直接执行 Java/Kotlin Regex，不设输入长度、表达式长度、阶段数、匹配数、捕获组数、替换输出长度或执行时间上限。
- **差异与修复：** 本地 SourceRule Regex 提取和替换此前沿用通用 evaluator 的 8 MiB 输入/输出、2,000 字符 pattern、8 阶段、10,000 匹配、64 捕获组和 250 ms deadline。现 `evaluateSourceRuleRows`、`evaluateSourceRuleElementRow`、`replaceSourceRule` 改为无上述本地限制；非 SourceRule 通用 helper 与净化 URL matcher 保留各自独立边界。
- **回归源码：** 新增超长输入/正则、9 阶段、65 捕获组、10,001 匹配，以及超长替换输入/表达式/输出的测试。
- **安全取舍：** 与上游一致意味着书源正则可触发灾难性回溯、长时间 CPU 占用或大结果集内存耗尽；这项风险按用户要求不以本地限额改变上游行为。
- **提交：** 生产 `142a56093883f8fae8d771e9417f595dea5f1534`、`17b8301c32ec2bc1748ec86f78b952c13e2fee0a`；测试 `20e9aae3b46f3cd038fdd427fccf7d3ac7908705`、`323b7daecac487d425de989cb40e4b18220d51d1`。
- **验证边界：** 固定上游源码与 GitHub diff 回读完成；未运行 Gradle/测试/CI、未构建 APK、未使用服务器、未手动 dispatch/cancel CI；原版 APK/数据继续只读。

## 2026-12-13 第二阶段 AnalyzeUrl page token 惰性尖括号匹配（1060）

- 固定上游 `AnalyzeUrl.pagePattern` 为 `Pattern.compile("<(.*?)>")`，其中惰性 `.*?` 不排除 token 内容中的额外 `<`。本地 `PAGE_TOKEN = Regex("<([^<>]*)>")` 额外排除了内部尖括号，遇到 `search?page=<a<b,c>` 时无法按上游拆分页码并替换。
- 现将本地 matcher 改为 `Regex("<(.*?)>")`，与固定上游的匹配边界一致；新增 `pageTokenUsesPinnedUpstreamLazyAngleBracketMatching` 回归源码，验证 page=1 将 `<a<b,c>` 替换为 `a<b`，再由 query 编码器编码内部 `<`。
- 固定上游 `AnalyzeUrl.kt` 与本地 `LegadoUrlResolver.kt` 静态对照；生产提交 `7063c591e4c971254719efb9fcec057760350c4e`，测试提交 `9b3add1023a8128c78f920b9916da76eef3b129b`。
- GitHub 文件回读待完成；未运行 Gradle/测试/CI，回归源码尚未执行，不代表通过。提交均使用 `[skip ci]`；未启动/取消 CI、未修改 workflow、未构建 APK、未使用服务器。

- **1064（RuleAnalyzer 顶层引号与组合分隔符范围）：** 固定上游 `RuleAnalyzer` 仅在平衡 `[]` / `()`（JSONPath code mode 还包括内嵌代码块）时追踪引号；顶层引号不会屏蔽 `&&/||/%%`。本地 tokenizer 此前全局保护顶层引号，现按上游限定 quote scope，新增顶层 `'left && right'` 分隔回归源码。生产提交 `90b10da8`；测试提交 `1dc47d6a`。未运行测试。
- **1063（AnalyzeUrl 内嵌模板分隔、evalJS 参数与本地上限）：** 固定上游 `RuleAnalyzer.innerRule("{{", "}}")` 使用下一个 `}}`，不解析 JavaScript 字符串/正则/注释中的括号；`AnalyzeUrl.replaceKeyPageJs()` 调用 `evalJS(it)`，不传当前 URL 作为 `result`。本地此前使用 JavaScript-aware end scanner 并向 `{{...}}` 注入当前 URL，还额外限制模板/表达式/表达式数/输出大小。现仅 AnalyzeUrl mode 改为 first-`}}`、调用 evaluator 无 result 参数，并跳过 16 KiB/256 KiB/64 KiB/512 项/512 KiB 本地模板限制；Parser-owned 模板仍保留既有限制。生产提交 `770a09c9`、`b40f2254`；测试提交 `3516cf9d`、`cb198e35`。未运行测试；Android Rhino adapter 的 result-null 绑定仍属于第三阶段宿主 ABI，不冒充已完成。
- **1062（AnalyzeUrl page token ASCII trim）：** 固定上游对选中的页码片段使用 `trim { it <= ' ' }`，不会删除 NBSP 等 Unicode 空白。本地此前使用 Kotlin `trim()`，会额外剥除 Unicode whitespace。现改为 ASCII `<= ' '` 清理，新增 NBSP 页码回归源码。生产提交 `35be0c2f`；测试提交 `1a5161bf`。未运行测试。
- **1061（RuleAnalyzer 表达式长度）：** 固定上游 `RuleAnalyzer.splitRule()` 不限制表达式长度；本地共享 `RuleExpressionTokenizer` 曾拒绝超过 16 KiB 的规则，在组合选择器进入 CSS/XPath/JSONPath 前就截断上游可执行范围。现移除该人为长度上限，新增 16 KiB 以上组合表达式回归源码。生产提交 `618fd054`；测试提交 `58160480`。未运行测试。

**验证授权更新（2026-12-13）：** 用户已明确授权第一层验证。现有 `.github/workflows/legado-stage1-tests.yml` 可安全执行 integration-contract tests、固定 Rhino artifact hash 校验、Room JVM contract 与 Android Room instrumentation，且不生成 distributable APK；但它没有执行完整 `:app:testDebugUnitTest`，也没有单独运行完整 restricted Rhino host test suite。`android-build.yml` 虽运行完整 app unit suite，但后续会 assemble/upload APK，当前授权不包含 APK，因此不得触发。若无法在不改 workflow、不构建 APK 的条件下完成剩余第一层项目，应如实标记 BLOCKED，不把部分 Stage 1 结果称为第一层整体通过。

- **1065（CSS record-root Element 类型修复）：** 第一层 Run #452 在 CssRuleEvaluator.kt 报 `Element.body()` 不存在，导致 `:integration-contract:compileKotlin` 失败。该路径的 root 静态类型为 Jsoup `Element`，但此前错误调用 `Document.body()`；现仅当 payload 实际是 `Document` 时取 body 的首个 record child，否则直接使用当前 Element，保持 native Element payload 语义。新增 CSS root-attribute 回归覆盖文本 fragment 与原生 Element。生产提交 `532caa57`；测试提交 `c7097378`。Run #452（Actions ID `49056642912`）失败，测试未执行；本修复尚未验证。

**第一层验证记录（2026-12-13）：** Run #452 / Actions ID `49056642912` 由获授权的 test-only Stage 1 workflow 触发。JDK、Android SDK 与 Gradle setup 成功；`:integration-contract:compileKotlin` 在 `CssRuleEvaluator.kt:317` 因 `Element.body()` 未定义失败，integration contract tests 未执行，后续 Rhino artifact restore/hash、Room KSP/JVM/Instrumentation 均 skipped。未启动/取消其他运行、未修改 workflow、未构建 APK。1065 已修复该类型错误并增加 native Element 回归；需在修复后的新 HEAD 再执行专用 workflow。完整 app unit suite / restricted Rhino host suite 仍无法通过当前 test-only workflow 独立执行；android-build 会继续 assemble APK，因此本轮不触发。


## 2026-12-13 第二阶段 JSONPath 内嵌规则平衡扫描（1066）

- 固定上游 `RuleAnalyzer.chompCodeBalanced('{', '}')` 同时维护方括号深度与外层花括号深度；方括号深度为零时才计数花括号；单/双引号内忽略分隔符；反斜杠会跳过下一个字符，且不限于引号内。本地 `findBalancedBraceEnd()` 此前只追踪花括号，且仅在引号内处理转义，属于明确上游差异。
- 现按上游顺序实现 square/brace 双深度、互斥引号状态、全域 ESC 跳过，并保持上游对负深度/EOF 的停止语义；新增 regex 中转义 `]`、引号内 `}`、连续内嵌规则回归。
- 生产提交：`e6799a69a979ea32602cec3fd97cf67e32c78fd2`；测试提交：`c16b63443a175b4a913f7a8c57e585b3d2429c3a`；测试 fixture 单反斜杠修正：`8d6ec4f2c9fd76cf46657afc236746249451f091`。
- GitHub 文件回读完成；未运行 Gradle/测试/CI。第一层验证授权仍待剩余上游差异审计完成后使用；所有提交使用 `[skip ci]`。


## 2026-12-13 第二阶段 JSONPath 内嵌规则未闭合恢复（1067）

- 固定上游 `RuleAnalyzer.innerRule("{$.")` 在 `chompCodeBalanced('{', '}')` 失败时，局部扫描位置不会提交；随后从当前 marker 起点跳过 `inner.length` 并继续寻找下一个 marker。成功替换时仅追加 `queue.substring(startX, posPre) + value`，更新 `startX` 到闭合位置之后，最后追加剩余尾部。
- 本地生产 `JsonPathRuleEvaluator.interpolateEmbeddedRules()` 此前在 `findBalancedBraceEnd()` 返回 `-1` 时直接 `break`，导致未闭合 marker 阻断后续有效内嵌规则。现仅将 `cursor` 推进到当前 marker 之后并 `continue`；不改变平衡扫描器、嵌套回调、`startX` 或输出拼接逻辑。
- 新增三组回归源码：首个 marker 未闭合后有一个有效 marker；先成功替换、再遇未闭合 marker、后续再成功；未闭合 marker 后连续两个有效 marker。`getStringList` 的上游入口同样使用 `innerRule`；独立 `LegadoJsonPathRuleAdapter.getStringList()` 已在未闭合时跳过 marker 并继续扫描，且其空值分支 `close + 1 + marker.length` 等价于上游在闭合后执行 `pos += inner.length`，本轮无需修改。生产提交 `12f43be3efc2708193a6667cabb64ee0629cea14`；测试提交 `ac8347607b8e394493d3a76699840127ee36b90b`。
- GitHub 回读确认两次提交各只修改目标生产/测试文件；未运行 Gradle/测试/CI。第二阶段剩余上游差异审计尚未完成，第一层验证授权暂不使用；不修改 workflow、不构建 APK、不使用服务器，原版 APK/数据只读。


## 2026-12-13 第二阶段 RuleAnalyzer / JSONPath 差异修复（1068–1069）

1068：复核固定上游 `RuleAnalyzer.innerRule()` 的失败回调路径，确认平衡成功但结果为空时，上游在 `chompCodeBalanced` 结束位置之后还会执行 `pos += inner.length`。本地生产扫描器此前只推进至 `close + 1`，与 `LegadoJsonPathRuleAdapter` 已对齐的实现不同。现生产路径在 unresolved 分支推进 `close + 1 + marker.length`，成功替换仍推进 `close + 1`。新增回归覆盖未解析外层 token 内含嵌套 marker、其后仍有有效 token。生产 `67570b30ba72dee6acdc3b27550dd1a5210996b5`；测试 `b72928cff65b15f3ffc72c1ca34217a04fa3ac64`。

1069：复核固定上游 `RuleAnalyzer.splitRule()`：顶层 `consumeToAny()` / `findToAny()` 不跳过反斜杠；只有进入 `[` / `(` selector group 后才调用 `chompBalanced()`，且普通 `{...}` 不属于 selector group。本地 tokenizer 此前顶层反斜杠跳过下一字符，并以 codeMode 花括号深度屏蔽分隔符。现仅在 selector group 内跳过转义，并移除普通花括号对顶层分隔符的屏蔽。新增顶层反斜杠与 codeMode 花括号内 `&&` 两项回归。生产 `1e7b6ffec90db3e873c62882765eeeda62836087`；测试 `a7bdea552ea934b888c0bf78a4481b3deaf466bc`；注释修正 `6259b84085b4cd85ac561c13e480943dd8c3d8f5`。

以上均仅源代码和回归测试提交，所有提交消息含 `[skip ci]`；未运行 Gradle、测试、CI、APK 构建。第一层验证授权仅在第二阶段差异审计完成后使用，当前审计仍继续；第二层验收未获授权。


## 2026-12-13 第二阶段 RuleAnalyzer selector balance 对齐（1070）

固定上游 `RuleAnalyzer.splitRule()` 先查找 separator，再定位 `[` / `(` selector；只有 selector 位于 separator 之前才调用 `chompBalanced()`。因此无后续 separator 的残缺 selector 会直接作为原规则交给底层解析器，separator 之后的残缺 selector 也不会在当前分支被预先拒绝。`chompRuleBalanced()` 只平衡当前 selector 的 open/close；`chompCodeBalanced()` 追踪方括号深度，并仅在 square depth 为零时追踪当前 selector 的 otherDepth。本地 tokenizer 先前采用通用栈，交叉类型括号行为不同，且对尾部残缺 selector 提前失败。现采用 `findBalancedSelectorEnd()` 复刻两种上游扫描模式，并先比较 selector 与 separator 位置，实现 lazy balance。新增测试覆盖无 separator、separator 前后 malformed group、codeMode 与普通模式交叉括号行为。生产 `c19e519b90082d8df74d6e8e295cab687f276145`；lazy 修正 `ddb10bb2bb3e8b0ee35097b211389b9ca4f0d8c9`；测试 fixture `3a062f3206420092b97fb2d9e187a71ec1fb2fe4`。未运行 Gradle/测试/CI。


## 2026-12-13 第二阶段 SourceRule capture mode 推断对齐（1071）

固定上游 `SourceRule.splitRegex()` 在构造 SourceRule 时，对每个非动态 literal segment 单独扫描 capture regex，并且只检查该 segment 第一个 `##` 之前的文本。`@get:{...}` 和 `{{...}}` 是独立 ruleParam，不会因为 token 内的 `$1` 触发 Regex mode。此前本地 `parseSingle()` 只检查原始 rule 的第一个 `##` 前缀，遗漏更早 `##` / JS token 之后的后续 literal segment capture。现从解析后的 literal parts 推断：`CAPTURE_GROUP` 与 literal `$0` 均计入，先按各 literal part 的首个 `##` 截断，动态 token parts 排除。新增两项回归：replacement 分隔符与 JS token 后的 literal `$1` 会启用 Regex；JS token 内的 `$1` 不会。生产 `726364bfbabaf876ed45738094a4a4419e9b58b9`；测试 `4319a63597b62d15ec8ccdaea97573cd0088efd8`；fixture 修正 `cffbb23ab399369a93d450322e5c24d80a4b4c2f`。未运行 Gradle/测试/CI。

## 2026-12-13 第二阶段 RuleAnalyzer 最早组合符与 OR 延迟分支验证（1072）

- **固定上游合同：** RuleAnalyzer.splitRule("&&", "||") 先用 consumeToAny() 找到最早分隔符，再按该分隔符切分；AnalyzeByJSonPath.getString/getStringList 对 || 分支惰性求值，前序分支已有非空结果时不执行后续分支。
- **发现的差异：** 本地 splitByFirstTopLevelOperator() 此前分别调用每种操作符的完整扫描器，再比较首段长度。若首个 || 已有有效结果，而后续分支含 [unclosed && ...，&& 候选扫描会先对尚未执行的分支抛出未闭合 selector 错误，破坏上游短路语义。
- **修复：** 增加允许分隔符集合的有序入口。非 Regex 分支先定位最早操作符，只平衡该操作符之前的 [ / ( selector group，再按选中的同一种操作符切分。JSONPath nested scalar getString、collection/list 执行器和独立合同 adapter 均统一调用此入口；Regex 专用分支保留原有分阶段扫描策略。
- **回归源码：** 新增 tokenizer 最早操作符测试；新增 JSONPath scalar/list 与 adapter 测试，验证首个 || 分支返回 Alpha 时，不解析后续包含未闭合 selector 和 && 的分支。
- **提交：** 生产 7e8fba6a、157457e9、455317df；测试 8d489915、a2d66c88、a6f55988。所有提交含 [skip ci]。
- **验证边界：** 仅完成 GitHub 源码提交与 diff 回读；未运行 Gradle/测试/CI，不能声称回归通过。第一层授权尚未使用；第二层八大类验收仍未授权。未修改 workflow、未构建 APK、未使用服务器；原版 APK/数据保持只读。
- **下一步：** 继续第二阶段 AnalyzeRule/AnalyzeUrl 上游差异审计；审计全部结束后再执行已授权的第一层验证。



## 2026-12-13 第二阶段 RuleAnalyzer operator 与 XPath fallback 对齐（1072–1074）

1072：固定上游 `RuleAnalyzer.splitRule(vararg)` 先定位最早组合符，再只按该组合符拆分；后续其他 operator 只在递归执行该分支时解析。此前本地对 `&&/||/%%` 分别扫描后选最早项，可能提前验证 fallback 后续分支。现新增按显式 delimiter 列表的 ordered scanner，JSONPath nested `getString` 和独立 adapter 均使用 `&&`,`||` 有序入口；增加后续 fallback malformed selector 回归。生产 `7e8fba6afcdceb88dd0c11c9aa7ce27b625beb4f`、`157457e98f6c66f8fdd764711f2c11c47e3d79a8`、`455317dfa918f53056fb80f5c0f4cf7fb00119d2`；测试 `8d489915e6c7e03818ddd8f01557099368de9082`、`a2d66c88fb`、`a6f559889e`。

1073：固定上游 XPath 分支解析异常不被 fallback 隐藏；XPath collection/scalar 的 `||` 发生 selector exception 时直接传播。本地启用 `failOnOrBranchError=true`，不改变 JSONPath catch-and-empty 行为。生产 `8ca43abf5a7ba1a41592250ddcc0f8073b4752ab`；测试 `e1a04ed84dac2b0c31cac14e32462fbb3b32b2e9`；fixture `59d33b699255aa2af80c11dfbdcfcfa007c8e5fc`。

1074：固定上游 XPath XML parse 仅在成功时直接返回，失败继续 HTML parser fallback；XML 声明检测采用 trim 后前缀。本地改为 `runCatching` 成功 return，失败落入 `parseSourceHtml`，并用 `trim()` 检测。生产 `754a0af1455093afdc1d900cda9fc943774f7a98`。

1072–1074 均为 source/test/doc only；未运行 Gradle、测试或 CI，不能视为通过。


## 2026-12-13 第二阶段 CSS selector fallback 与 XML parse 对齐（1075–1076）

1075：固定上游 `AnalyzeByJSoup` 不捕获 CSS selector exception；已执行的 `||` branch 发生解析错误时直接向外传播，不会落到后续 fallback。本地 scalar `CssRuleEvaluator.evaluateFromRoot()` 此前在首 branch Failure 后仍接受后续非空结果。现任何已执行分支 Failure 均返回原 Failure；由于 `RuleCombinationEvaluator.evaluateNested()` 对 `||` 仍是惰性，成功首分支后的后续 branch 不执行。新增 scalar 无效伪类 fallback 回归。生产 `8cb6930ece9c99a043747a8177ce5646f76a395e`、清理 `5ce6fcfa96b7b466eefe19f70182f055a65fe32d`；测试 `b2a2c8bcde33dd6ceb4f6aae9d9b1222456cbd26`。

1076：固定上游 `AnalyzeByJSoup.parse()` XML 声明输入先尝试 XML parser；只有成功才直接返回，失败继续 HTML `parseSourceHtml()`。本地此前 XML parse 异常直接抛出。现改为成功 return / 失败 HTML fallback；新增 XML 声明输入使用 XML parser 的回归。生产 `49c3824875643b2269d6f5bda80b24d0a0f00f45`；测试 `24a36cef8b422623efd38cced60c879504c73207`。

1075–1076 仅源码/测试/文档提交；未运行 Gradle、测试、CI 或 APK 构建。


## 2026-12-13 第二阶段 Dispatcher 分支错误传播对齐（1077）

固定上游 `AnalyzeRule` 先确定外层 SourceRule mode；CSS/XPath selector exception 在已执行的 `||` 分支中直接传播，不会被后续 branch 隐藏。JSONPath 的普通 path-read exception 则在其 reader adapter 内按上游 catch-and-empty 转为成功空值。此前 dispatcher 的统一 `evaluateCombined()` 默认允许 `EngineResult.Failure` 进入后续 fallback，可能把 CSS/XPath 首分支错误吞掉。现统一对 SourceRule combined 执行设置 `failOnOrBranchError=true`；JSONPath read error 仍为 `Success(emptyList())`，因此 fallback 不变，结构/解析异常保持 fail-fast。另将 XPath scalar `getString` 的 operator selection 改为 ordered `&&`,`||`，只在找到最早 operator 后处理对应分支，避免提前校验未执行的后续 branch。新增 CSS 首分支无效 selector 与 XPath scalar 成功 fallback 后接 malformed branch 的回归源码。生产 `64dfb9e86704f46eb20f8c0c4c2996f0182598cb`、`bb67d3f451e9a77404e1fe4a61912fe7494cdb73`；测试 `20fa3fa7a45846768b18d213b942f044a3d489a9`、`1a3d8442088c90d762394b5dd0164b589d25f8f2`。未运行 Gradle/测试/CI。

## 2026-12-13 第二阶段 CSS scalar fallback fail-fast 修复（1078）

- **固定上游合同：** AnalyzeByJSoup.getStringList/getString 对每个 CSS 组合分支直接调用 element.select()/提取函数，不捕获 selector parse exception；异常会直接中断当前调用，后续 || fallback 不会执行。
- **Task 1075 后续审计发现的残留：** scalar CSS 虽然已记住首个 Failure 并在最后返回错误，但通过 evaluateNested() 把失败分支转换为空列表继续递归，仍会执行后续 fallback。最终错误看似正确，但执行顺序与上游不一致。Collection CSS 已通过 evaluateNestedResult(failOnOrBranchError = true) 实现 fail-fast。
- **修复：** scalar CssRuleEvaluator.evaluateFromRoot() 改用 evaluateNestedResult(..., failOnOrBranchError = true)，将 evaluateSingle() 的 EngineResult 原样交给组合器；失败立即返回，不再运行后续分支。保留外层异常到 EngineErrorCode.PARSE 的映射。
- **回归源码：** RuleCombinationEvaluatorTest.failFastOrDoesNotEvaluateLaterFallbackAfterBranchFailure 使用访问序列断言失败后续分支未执行；CSS 现有 scalarFallbackPropagatesAnEarlierCssSelectorError 覆盖实际 CSS selector error。
- **提交：** 生产 05f9d0b709245e8534b7e320947b440a96782a39；测试 8795593670fd0c999789fd0003f4935ceaaa7531。均含 [skip ci]。
- **验证边界：** 完成固定上游源码对照、生产/测试 diff 回读；未运行 Gradle/测试/CI，不能声称回归通过。第一层验证授权仍保留待第二阶段差异审计完成后使用；第二层八大类验收仍未授权。未修改 workflow、未构建 APK、未使用服务器；原版 APK/数据保持只读。
- **下一步：** 继续第二阶段 AnalyzeRule / AnalyzeUrl 剩余确定性上游差异审计；审计全部完成后再执行已授权的第一层验证。


## 2026-12-13 第二阶段 selector-only runtime fallback 错误传播（1078）

固定上游 `AnalyzeByJSoup` / `AnalyzeByXPath` 对已执行 selector branch 的 parse exception 不捕获；`||` 只在前一 branch 正常返回空结果时继续。此前 `SelectorLegadoRuleRuntime` 的 configured selector path 使用 `RuleCombinationEvaluator` 默认 `failOnOrBranchError=false`，可能把 CSS/XPath `Failure` 隐藏在后续 branch 后。现设置 `failOnOrBranchError=true`；JSONPath read errors 仍由 `JsonPathRuleEvaluator` adapter 变为 `Success(emptyList())`，故正常空结果 fallback 保留。修正测试：无效 CSS selector fallback 预期 Failure；有效但空的 selector fallback 仍 Success；union error 保持 Failure。生产 `6421267136f0e0465d90edade4c54473c386ff5b`；测试 `1e6bea32b82f6ff4a499a994b21c9b033ee0e418`。未运行 Gradle/测试/CI。


## 2026-12-13 第二阶段通用 collection dispatcher 错误传播（1079）

复核全仓 `RuleCombinationEvaluator.evaluateNestedResult` 调用点时，发现 `LegadoRuleExpressionDispatcher.evaluateCollectionBranches()` 仍使用默认 `failOnOrBranchError=false`。通用 collection API 对已执行 CSS/XPath branch 的 selector exception 可能继续后续 `||` fallback，与固定上游不捕获 selector exception 不一致。现设置 `failOnOrBranchError=true`；已有 selector-first regex fallback 仍在单 branch callback 内先尝试，只有 callback 最终返回 Failure 才向外 fail-fast。新增通用 collection dispatcher CSS invalid-first-branch 回归。生产 `82a2bb0f072f35eb3ef8c14df45ba73ffce2608c`；测试 `aa38751fa0f288174cf66214ebfb6707f087cd87`。未运行 Gradle/测试/CI。


## 2026-12-13 第二阶段通用 collection dispatcher `||` 错误传播（1080）

固定上游 CSS/XPath collection selector 在已执行分支发生解析异常时直接传播；正常空结果才继续 `||`。本地 `LegadoRuleExpressionDispatcher.evaluateCollectionBranches()` 此前使用 `evaluateNestedResult` 默认 `failOnOrBranchError=false`，可能吞掉 selector Failure 后继续 fallback。现设置 `failOnOrBranchError=true`；selector-first Regex fallback 仍在单分支 callback 内执行，最终 Failure 才中断。新增 CSS invalid-first-branch 回归源码。生产提交 `82a2bb0f072f35eb3ef8c14df45ba73ffce2608c`；测试提交 `aa38751fa0f288174cf66214ebfb6707f087cd87`。未运行 Gradle/测试/CI。

## 2026-12-13 第二阶段 JSONPath getStringList / getList 内嵌规则差异审计（1081）

- 固定上游 `AnalyzeByJSonPath.getStringList()` 单一路径先调用 `innerRule("{$.")`；有任意成功替换时，直接返回替换后的整条规则文本作为一个字符串项，不会把它再送回 JSONPath reader。`getList()` 不调用 `innerRule`，直接读取 `ctx.read<List<Any>>(rule)`；path read error 由上游 catch 转为空集合。
- 审查当前 main：`evaluateSourceRuleFromPayload()` 经 `evaluateInternal()` / `evaluateScalarPath()`，有成功 innerRule 替换时返回替换后的规则文本单项；`evaluateSourceRuleValuesFromPayload()` 直接调用 `LegadoJsonPathResultAdapter.getList()`，不插值。两条生产路径已符合固定上游，无需生产修改。
- 新增 `sourceRuleGetStringListInterpolatesEmbeddedRulesButGetListDoesNot` 回归，使用同一过滤表达式区分两种 API 语义，防止后续将 getStringList 的 innerRule 插值错误复用到 getList。
- 测试提交 `bed9ad43fd4eff042440bb77ae89a868c4cf1db0`。未运行 Gradle/测试/CI；仅增加测试源码，不代表通过。
- 下一步继续第二阶段剩余 AnalyzeRule / AnalyzeUrl 固定上游差异审计；全部审计结束后再执行已授权第一层验证。第二层八大类验收仍需单独授权。


- **1082（CSS SourceRule 空 elementsRule 的元素数据回退）：** 固定上游 `AnalyzeByJSoup.getStringList()` 对非空 `ruleStr` 先解析 `SourceRule`；若 `elementsRule` 为空（如 `@CSS:`），返回当前 Element 的 `data()`；只有整个 `ruleStr` 为空才返回空列表。本地 `CssRuleEvaluator.evaluateFromPayload()` 此前把两种情况都当成空集合/错误。现按 `sourceRuleSemantics` 区分：空输入返回空列表，非空 SourceRule 但空 elementsRule 返回 `root.data()`。新增 `@CSS:`、`@@` 与空输入回归。生产提交 `cdcd3e50486b6fedb99df9c63a42addc93605a0a`；测试提交 `4af9527ef88a722f8ad359c78e9f8ace58e025dd`。未运行 Gradle/测试/CI。
- **1083（JSONPath SourceRule 空 getStringList 结果）：** 固定上游 `AnalyzeByJSonPath.getStringList("")` 在构造 RuleAnalyzer 前直接返回空列表。本地 `evaluateSourceRuleFromPayload()` 走 `evaluateInternal(..., allowRulePrefix=false)`，此前把空规则错误映射为 `UNSUPPORTED_RULE` Failure；现仅 SourceRule 路径映射为空列表，通用 selector API 的 blank-rule Failure 保留。新增 SourceRule 空规则回归。生产提交 `932ede8a2f4da6d4f8bea4c5a6b41af3eddb1ed6`；测试提交 `c552e6e015e7fc8db26866f4d947aed977bad0e4`。未运行 Gradle/测试/CI。
- **1084（Dispatcher 显式 `@CSS:` 空规则的数据回退）：** 固定上游 `AnalyzeRule.SourceRule` 对 `@CSS:` 保留 Default mode，并由 `AnalyzeByJSoup.SourceRule` 将空 `elementsRule` 解释为当前 Element 的 `data()`；因此 `getStringList("@CSS:")` 返回元素数据。此前 dispatcher 在 `splitOuterExplicitCss()` 后遇到空表达式直接返回空列表，绕过了已对齐的 `CssRuleEvaluator` 数据回退。现将该分支交给 `CssRuleEvaluator.evaluateFromPayload()`，保留原生 Element data 语义；新增 dispatcher 级 script data 回归。生产提交 `c45163a552297c7e836edb509e4de21c1986d9c5`；测试提交 `e45a4e19432fa05d11c8e08b3a12d68167a505aa`。未运行 Gradle/测试/CI。


## 2026-12-13 第二阶段 CSS RuleAnalyzer 链式拆分与 raw branch 对齐（1085）

固定上游 `RuleAnalyzer.splitRule("@")` 先定位下一个 `@`，再找其之前第一个 `[` / `(` 并只平衡该 selector group；普通模式仅追踪当前 open/close，组外反斜杠不转义 `@`，没有后续 `@` 时不提前验证尾部未闭合 group。现 `CssRuleEvaluator.splitRuleChain()` 采用该算法；组合 tokenizer 普通分支保留原始空白，不 trim；CSS default mode 只执行 `RuleAnalyzer.trim()` 的前缀清理，suffix 空白保留；explicit `@CSS:` scalar 路径用 `lastIndexOf('@')`。后续 1086 纠正了此前误判：普通规则开头的 `@` 会由 `RuleAnalyzer.trim()` 移除，不能作为 root-attribute shortcut；`@href` 会被当作 `href` selector，真实元素属性通过 `li@data-volume` 读取。相关生产提交 `8bef02284ba26bf4776b3361605861d874abfd0b`、`5cbb04fb8692cd07408a03b193d5cff6819d201b`、`84ab8986809d`、`c6c8e58f2a98`、`42efffcb82e4`、`403640bda346`、`f1d53a6f982c`、`23080414b771`、`a0a13c663065`。未运行 Gradle/测试/CI。


## 2026-12-13 第二阶段 leading-@ trim 语义复核（1086）

固定上游 `RuleAnalyzer.trim()` 在普通规则模式下会跳过开头全部 `@` 与 ASCII 空白。因此 `@href` 会被规范化为 selector `href`，而不是读取当前 root 的 `href` 属性；此前新增的 root-attribute shortcut 与上游不符。现从 `CssRuleEvaluator.normalizeLegacyRootMarker()` 与 `resolveStaticSourceRuleLeaf()` 移除该 shortcut，恢复 leading-@ trim。CSS / dispatcher 回归改为使用 `<a href="/root"></a><href href="/tag-value"></href>`，断言 `@href` 选择 `href` 元素并读取 `/tag-value`；显式元素属性读取仍通过 `li@data-volume`。生产 `b2b0eb40455ab79fbc623f1bf2e8ea47c8c219e7`；测试 `208a69be1bb8e5f05162b6900fd8e68353aac192`、`ab54008998a97a4d04867ae213d8f8e6e86dbabf`。未运行 Gradle/测试/CI。

 
## 2026-12-13 — AnalyzeUrl preprocessing/context parity (1087)

- Matched pinned upstream AnalyzeUrl ordering: URL @js / <js> first, then {{...}} only when both delimiters exist, then page tokens, then URL-option JS. Embedded-template results are not rescanned; incomplete markers stay literal. Runtime baseUrl is updated when resolving urlNoOption, before URL-option JS; URL-option JS changes url only.
- Constructor-time login-header eligibility is evaluated before initUrl using original mUrl and normalized source baseUrl. Absolute mUrl uses its own host; relative/protocol-relative mUrl falls back to the original source baseUrl. URL-option JS does not alter that decision or the runtime baseUrl.
- Blank rule URLs resolve against the configured baseUrl; page values are not globally range-checked when the rule contains no page token.
- 1089 corrected the prior post-URL-option base/login-header interpretation. Added focused regression test sources. No Gradle/CI tests have been run; first-layer authorization remains reserved until the remaining second-phase upstream audit is complete.

## 2026-12-13 第二阶段 AnalyzeUrl WebView delay metadata（1088）

固定上游 `UrlOption.webViewDelayTime` 为 `Long?`，读取时通过 `max(0, value ?: 0)` 得到非负毫秒值。此前 `LegadoUrlResolver` 只校验该字段类型但未把值保存进解析结果，导致后续 WebView host 无法取得等待时长。现 `LegadoResolvedUrl` 新增 `webViewDelayTimeMillis`，保存数字 Long、数字字符串 Long，并将负值钳制为 0；未提供时默认为 0。新增 resolver 回归覆盖正值、数字字符串和负值。该字段已保留为元数据，实际 WebView 延时执行仍属于第三阶段。生产提交 `4aa0d2890d0cf5ce770adf69bcfdeea6fc8673b7`；测试提交 `a765a00bc7d23e546198568a57251be3c773a2a9`。未运行 Gradle/测试/CI。


## 2026-12-13 第二阶段 AnalyzeUrl baseUrl 与 login-header 时序纠正（1089）

固定上游 `AnalyzeUrl` 构造器 `init` 阶段先以原始 `mUrl` 与 source `baseUrl` 决定 login-header eligibility；absolute `mUrl` 使用自身 host，relative/protocol-relative `mUrl` 使用去掉 URL-option suffix 后的 source baseUrl。之后 `initUrl()/analyzeUrl()` 才解析 `urlNoOption` 并更新运行时 `baseUrl`；URL-option JS 只替换 `url`，不更新 `baseUrl`。此前本地错误地在 URL-option JS 后把最终 host 写回运行时 baseUrl 和 login-header fallback。现 `LegadoUrlResolver` 保存 `baseUrl = resolvedBaseUrl ?: normalizedBaseUrl` 与 `loginHeaderBaseUrl = normalizedBaseUrl`；`SourceHttpGateway` 在 URL-option JS 后只更新 url 并清除 urlForScript。修正 relative/protocol-relative 登录头与 URL-option JS 跨域改写后 bodyJs 上下文回归。生产 `ee10be443292e863d8a71d29fb436adfae37f627`、`cd9861d3c21077103e2ac68ed0ecc98f8d050def`；测试 `42d32a67388abf7e5be384177b3c66f79eedad85`、`2d9c53fdcde34649e6627691e83b383192af3a19`、`be5d360d396ec308b8416f86d31b59b3b54b7e86`。未运行 Gradle/测试/CI。


## 2026-12-13 第二阶段 CSS default SourceRule leading-@ special mode（1090）

固定上游 `RuleAnalyzer.trim()` 会去掉普通规则开头的 `@`，但 `AnalyzeByJSoup.getResultLast()` 随后仍按最后 token 精确识别 `text` / `textNodes` / `ownText` / `html` / `all` 等特殊模式；其余 token 按属性名读取。此前本地 `sourceRuleSemantics && !hasSourceRuleSuffix` 分支一律执行 `element.attr(branchExpression)`，导致 `@text`、`@all` 等先被 trim 后仍被错误当作属性名。现该分支先用 `parseValueMode(branchExpression)` 确定特殊模式或普通属性，再复用统一提取路径；尾部空白不 trim，保持上游精确匹配。新增 `@text` 多元素文本与 `@all` outerHtml 回归源码。生产 `e5be9c12293e0142c8e5341606753ae6ed302323`；测试 `dcb3271ee835991d44e084bdf4f7bc8d97f7d4a2`。未运行 Gradle/测试/CI。

## 2026-12-13 第二阶段 CSS SourceRule 组合规则单层拆分（1092）

**1092（CSS SourceRule 单层组合分派与 mode-specific analyzer 直达）：** 固定上游 `AnalyzeByJSoup.getStringList()` / `getElements()` 仅调用一次 `RuleAnalyzer.splitRule("&&", "||", "%%")`；各 CSS 分支内部的混合操作符必须保留给 CSS selector 解析，不能递归当成新组合规则。此前本地底层 CSS evaluator 已改为单层 split，但 SourceRule dispatcher 仍先递归 `evaluateCombined()` 再调用 CSS evaluator，形成二次拆分，真实 scalar、URL-list、collection 和配置 selector 路径仍有差异。现将完整表达式直接交给对应 analyzer：CSS 由 `CssRuleEvaluator` 单层拆分；XPath / JSONPath 由各自 evaluator 按上游递归；Regex 保留独立 `&&` stage 运行；generic dispatcher 与 `SelectorLegadoRuleRuntime` 同样按外层 mode 直达，避免 double-split。保留 CSS/XPath selector Failure 立即传播、JSONPath 普通 path-read error 转空结果后 fallback 的既有边界。新增 tokenizer、CSS scalar/collection、SourceRule static/context、generic dispatcher、configured CSS runtime 回归源码。生产提交 `d131ddfa27bf523c45faadfe43f7e6654d4f57b1`、`ccad7e7969d231f5cd256da6760a74e7f980ac66`、`6aa5ce0b690f4b5a2dca57840ffe7b50b8bd41bc`、`16c9a3949de237e694fe81d255b69650ee521a7f`、`0a959543c5ee78c8e9cf725549d4c20ef6b4961a`、`dfae66240e5dfe70bbaf4aa4432c72c0c68d5b7e`、`c949081d6d5ad2c214cad24d2f6df33a3a85d5fd`、`f5fc999bdc2bbff9213725e0d9c11a53ac4ad78d`；测试提交 `77fcb80e2e2a71c25370abbe9f3ff5cc8e72ef51`、`fa7029645aa73e097b7f99438f2954626a03a180`、`1bdd8be707fe8053ffb0130ac90b9ee3dab3be88`、`a5a0c32b19cd0d9a8158b9e422f10e75150bde2d`、`2dae5e2caea4f2eb262c1c6354e9fbf8b61697cd`、`542ebe7233957379556ee035d970b1ae4fde7dd9`。未运行 Gradle/测试/CI。

## 2026-12-13 第二阶段 CSS getResultLast exact token 与 raw branch whitespace（1091）

固定上游 `AnalyzeByJSoup.getResultLast()` 对 `text` / `textNodes` / `ownText` / `html` / `all` 使用大小写精确匹配；例如 `TEXT` / `HTML` 应按普通属性名读取。本地 `parseValueMode()` 与 `parseExpression()` 原先忽略大小写，现改为 exact compare。另修复 dispatcher default CSS branch 经过通用 `resolve()` 时整体 `.trim()` 的差异：SourceRule default CSS 直接保留 `RuleAnalyzer.trim()` 后的 raw branch，仅清理开头 `@` / ASCII 空白，不移除尾部空白。新增 XML 大小写属性与 `@text || @missing` 尾空白 OR fallback 回归源码。生产 `5afd099e965f6436fe888f920eec01b648759a15`、`c405b9cd1453099447affab8044c70c8824c1032`；测试 `4c2495158feda937047d877f6f3ec025b00a72fe`、`9d007fefdbe3ad6fa2de35c23bff51ff5636fda2`。未运行 Gradle/测试/CI。

## 2026-12-13 第二阶段 AnalyzeUrl WebView 请求未接入时 fail-closed（1093）

固定上游 `AnalyzeUrl.getStrResponseAwait()`：`type != null` 时先走二进制 `getByteArrayAwait()`，不会进入 WebView；普通文本请求在 `webView=true` 时进入 WebView 分支。当前 Badcat 只保留 `webView`、`webJs` 与 `webViewDelayTimeMillis` 元数据，WebView 宿主执行仍属于第三阶段；此前 `SourceRequestFactory.create(source, resolved)` 未消费 `webView`，会把本应进入 WebView 的普通文本请求静默发送到 OkHttp。

现将 `resolved.webView` 传入共享 `SourceRequestFactory`，仅在 `type == null && webView` 时返回 `UNSUPPORTED_RULE`，在任何网络请求前 fail-closed；`type != null` 仍保留上游二进制快速路径。新增 `SourceRequestFactoryTest` 覆盖普通文本请求拒绝和 type 二进制旁路，新增 `SourceHttpGatewayTest` 与 `LegadoJavaAjaxRequestAdapterTest` 确认普通 gateway 和嵌套 AJAX 均不会在 WebView 未接入时发出 transport 请求。

本次仅修改共享请求工厂、回归测试源码和状态文档；没有实现 WebView，没有修改 Rhino 生产接线、网络传输策略、workflow 或 APK。未运行 Gradle、测试、CI 或构建；回归源码未验证，不能视为通过。


## 2026-12-13 第二阶段 NativeObject JSONPath 空规则返回值（1096）

固定上游 `AnalyzeByJSonPath.getString("")` 在读取前直接返回 null；外层 `AnalyzeRule.getString()` 最终将 null 转为空文本。`getStringList("")` 同样在读取前直接返回空列表。此前 NativeObject JSON mode 对空表达式仍调用 raw/typed callback；raw callback 返回 null 时还会通过 `toString()` 变成 `"null"`，且 callback 可能产生非上游副作用。

现仅在 `prepared.expression.isEmpty()` 时按调用类型直接返回 null 或 emptyList，完全跳过 JSONPath reader callback；非空规则仍走现有 typed callback / raw single-path fallback。新增 scalar 空规则不调用 callback 回归，并更新 list 空规则及 replacement 预期。未运行 Gradle/测试/CI；回归源码不代表通过。

## 2026-12-13 第二阶段 AnalyzeUrl UrlOption Gson typed-field parity（1109）

固定上游 `AnalyzeUrl.UrlOption` 使用 Gson 2.14 typed adapters：nullable `retry:Int?` 走 boxed Integer adapter，数字字符串及可精确表示为 Int 的小数/指数形式可通过 `JsonReader.nextInt()`；非整数、越界与错误类型使整个 UrlOption 对象解析失败。String 字段走项目 `StringJsonDeserializer`：primitive 取 `asString`，null 保持 null，object/array 转紧凑 JSON 文本；不能误判为只接受 string/number。Long 字段按上游 Long adapter 校验。此前本地仅从 JsonObject 读取最后值，遗漏 retry 的数字字符串/整数小数 coercion，并可能让无效的早期 retry/Long 重复字段被后值掩盖。

现按 JsonReader.nextInt 精确整数语义处理 retry，支持数字字符串与精确整数小数/指数，非整数/越界/错误类型使整个 options 对象回退；String 字段按 StringJsonDeserializer 保留 primitive asString 与 object/array 紧凑 JSON coercion。再通过 JsonReader 按原始顺序重放 retry/Long typed fields，防止无效的早期重复字段被后值覆盖，同时保留 dnsIp/resolveIp 最后出现值语义。新增数字字符串、整数小数、分数/越界、primitive/object/array String coercion 及重复字段回归源码。提交：`f7b95f39`、`4f05cf48`、`b299e394`、`10705c13`。未运行 Gradle/测试/CI；不代表通过。

## 2026-12-13 第二阶段 AnalyzeByJSoup ElementsSingle 索引空白与整数解析（1110）

固定上游 `ElementsSingle.findIndexSet()`：整体只 trim ASCII `<= ' '`；索引扫描只跳过字面空格；`+` 不是索引符号，溢出数字由 `toInt()` 抛出。此前本地 `LegadoElementIndex` 的 Unicode `trim()/isBlank()`、`toIntOrNull()` 会额外接受 NBSP/内部 tab、正号索引，并把越界数字当普通 CSS。现改为 ASCII-only whitespace、ASCII 数字与上游溢出异常语义，方括号排除标记前仅允许普通空格。新增 NBSP、tab、正号、溢出、带空格排除标记及 collection 入口保留 Unicode whitespace 回归源码。

涉及 `LegadoElementIndex.kt`、`CssRuleEvaluator.kt` 与 `LegadoElementIndexTest.kt`。提交：`9e081c50`、`9c990690`、`2bc6102e`、`d3564ba2`。未运行 Gradle/测试/CI；不代表通过。

追加回读：`CssRuleEvaluator.evaluateElementNodesFromRoot` 此前在进入 `ElementsSingle` 前对整条 SourceRule 做 Kotlin Unicode `trim()`，会先删除 NBSP，抵消索引解析层的 ASCII-only 语义。现保留原始规则文本；显式 `@CSS:` 只按上游 ASCII `<= ' '` trim。新增 collection payload 回归源码。补充提交：`f57a9583`。仍未运行测试。

## 2026-12-13 第二阶段 AnalyzeUrl UrlOption Long 字段 Gson nextLong 边界（1111）

固定上游 `serverID:Long?` 与 `webViewDelayTime:Long?` 使用 Gson 默认 Long adapter：先尝试 `Long.parseLong`，失败后使用 `Double.parseDouble`，将结果转 Long 并要求回转 Double 相等。此前本地 `BigDecimal.longValueExact()` 对超出 Long 原生解析范围但通过上游 Double 回转检查的边界值过于严格。现按 `JsonReader.nextLong()` 两段转换对齐；非整数 fraction 仍使整个 UrlOption 对象解析失败。新增 numeric-string、integral decimal、overflow-boundary 与 fraction 回归源码。提交：`82a29f20`。未运行 Gradle/测试/CI；不代表通过。

## 2026-12-13 第二阶段 AnalyzeUrl UrlOption Any 字段 LONG_OR_DOUBLE finite 语义（1112）

固定上游 `INITIAL_GSON` 设置 `ToNumberPolicy.LONG_OR_DOUBLE`；`UrlOption` 的 `headers/body/webView/timeout/followRedirects` 为 `Any?`，直接 JSON number 超出 Long 时转 Double，但非 lenient reader 遇到 Infinity/NaN 会拒绝整份 UrlOption。此前本地 JsonElement 手动转换没有 finite guard，可能让 `1e309` 产生 Infinity 后仍应用同一对象的其他选项。现对 direct Any 值递归校验有限数值，并按原始顺序验证每个 Any 字段出现值，防止无效早期重复值被后值掩盖；`headers` JSON-string 仍走 `MapDeserializerDoubleAsIntFix`，保持其独立 coercion 行为（包括非 finite 数值的原有投影）。新增五类 direct Any field 的 `1e309` whole-options fallback、顶层/嵌套重复 Any 字段顺序校验，以及 JSON-string headers 独立路径回归源码。提交：`df982ddd`、`100750b1`、`415c3854`、`dd66f792`、`471caee6`。未运行 Gradle/测试/CI；不代表通过。


## 2026-12-14 第二阶段 Run #459 failure triage（1115）

Run #459 是旧 HEAD `409481a2c14f3b67c0e888236f74a56bf6f2a5a4` 的证据，不代表当前 main。对照固定上游后，修正 CSS malformed selector 从宽泛 `Error` 捕获改为具体非法规则异常、显式/强制 CSS marker 的消费边界、BookInfo JSON init 的 scalar 读取；并更正测试对 RuleAnalyzer 外层模式、raw branch whitespace、Regex sticky mode、collection getElements 不执行 makeUp/replacement、AnalyzeUrl type hex 合成响应无 headers 等行为的错误预期。XPath 相关 4 项失败已增加 Failure.message 诊断，但尚无新运行结果；HTTP proxy CONNECT 与 gzip cancellation 仍需进一步定位。所有本轮提交使用 `[skip ci]`；没有运行 Gradle/CI、没有修改 workflow、没有构建 APK 或使用服务器。当前第一层仍未通过。


## 1143 — Fix Stage 1 app-test compilation fixture signature (2026-12-14)

- Inspected Stage 1 Run #469 [#49177236454](https://github.com/xkszds/badcat-legado-client/actions/runs/49177236454) on main HEAD `ba71545a`. Integration contract tests, pinned Rhino artifact checksum/source restoration, and Room KSP/schema export completed successfully.
- App unit-test Kotlin compilation failed only in `RhinoSourceScriptRuntimeTest.downloadFileUsesTheRuntimeInjectedSourceFileStore`: the anonymous `SourceScriptFileCacheStore` test double declared `put(sourceId, key: String?, value)`, while the interface contract requires non-null `String`. This also caused the captured `writes` list and map key type mismatches.
- Changed only the test double parameter to `String`, preserving production API and implementation. App tests, Rhino host tests, and Room instrumentation have not yet executed on this correction; await the authorized first-layer CI.


## 1144 — Restore BaseSource login-header CookieStore side effects (2026-12-14)

Pinned upstream `BaseSource.putLoginHeader()` selects exact `Cookie` before lowercase `cookie`, calls `CookieStore.replaceCookie(getKey(), value)`, then persists the login-header JSON. `removeLoginHeader()` deletes the saved header and calls `CookieStore.removeCookie(getKey())`. Added injectable callbacks to `RhinoSourceLoginExtensions`, wired them from `RhinoSourceScriptRuntime` to existing source cookie adapters, and added `loginHeaderMutationMirrorsCookieStoreSideEffects` for exact-key precedence and removal. Commits: `9dc00171`, `288d747d`, `ff53996a`. No Gradle/test/CI/APK run yet; Stage 1 #475 predates this change. Dynamic BaseSource header-script evaluation remains open.


## 2026-12-15 — Third-stage 1170 externalCache file API foundation

Added a separate app-private local file store and wired the production reading runtime to `externalCacheDir` (fallback `cacheDir`). `downloadFile` now writes bytes to an MD5(URL)-named externalCache-relative path; `readFile`, both `readTxtFile` overloads, `deleteFile`, and `getTxtInFolder` use ordinary paths. Removed the local 8 MiB caps from download/cache/ZIP entry reads. Updated runtime regression source and frozen Java-helper ABI. The file suffix currently follows the URL suffix with `txt` fallback; explicit AnalyzeUrl `type` option parity remains open. Path resolution intentionally mirrors upstream `externalCache.parentFile` safety boundary, so sibling app-private cache directories remain reachable; it is not an externalCache-only sandbox. Full ZIP/RAR/7z extraction, ArchiveTemp lifecycle, libarchive native packaging/minSdk compatibility, and the 50 MiB source cache policy remain open. No Gradle compile/test/CI run; no APK build.


## 2026-12-15 — Third-stage 1171 libarchive and AnalyzeUrl type parity

Added the pinned `me.zhanghai.android.libarchive:library:1.1.6` AAR dependency and a libarchive-backed archive adapter. The Rhino helper now exposes `unzipFile`, `un7zFile`, `unrarFile`, `unArchiveFile`, RAR/7z byte-array readers, and both charset-detected and explicit-charset text overloads. Extraction targets `ArchiveTemp/<MD5(archive filename)>`; archive entry paths are canonicalized under that extraction directory to reject traversal. `SourceHttpResponse` now retains the original AnalyzeUrl type option from the transport so `downloadFile` uses the explicit type before URL suffix fallback. Added transport, runtime, path-confinement and ABI regression source. No Gradle compile/test/CI/APK run. ArchiveTemp startup cleanup and inspection of the exact 1.1.6 AAR native ABI payload remain open; 50 MiB source-cache policy remains open.


## 2026-12-15 — Third-stage 1172 CacheManager global semantics and ArchiveTemp lifecycle

Compared the pinned `CacheManager`, `ACache`, and `JsExtensions.cacheFile` paths. Corrected the runtime cache host to use app-global CacheManager string keys, a process-global 50 MiB memory LRU, and app-global ACache file keys under one 50,000,000-byte disk LRU. `cacheFile` now shares the same global key/TTL mapping as `cache.put/get`; `cache.delete` also removes the matching ACache entry. Source-scope cleanup no longer clears app-global cache entries. Corrected remote jsLib cache lookup to use the same global namespace and URL-MD5 key as its write/removal paths. The production local file store already clears/recreates `ArchiveTemp` once per cache root at initialization; added a lifecycle regression. Added cross-source cache/TTL/memory regression sources. No Gradle compile/test/CI/APK run.


## 2026-12-15 — Third-stage 1173 streaming archive extraction

Changed archive extraction to stream the source archive from the app-private file store and stream each extracted entry directly to its destination file. The RAR/7z entry byte/text helpers still consume AnalyzeUrl response bytes, matching the upstream helper path. The shared archive reader now stops at the first matching entry, preserving duplicate-entry lookup order; extraction path resolution accepts the extraction root itself while continuing to reject traversal outside it. Added in-memory file-store streaming input/output regression. No Gradle compile/test/CI/APK run.


## 2026-12-15 — Third-stage 1174 WebCacheManager and file helper parity

Compared the pinned `WebCacheManager`, `CacheManager`, `ACache`, `UrlUtil.getSuffix`, `CustomUrl`, and `EncodingDetect.getEncode(file)`. The Rhino cache bridge now matches WebCacheManager's String/Int overloads, Unit/String? return types, and `get(key, onlyDisk)`; ACache file values use the original 13-digit timestamp/TTL prefix and strict greater-than expiration boundary. `downloadFile` now strips AnalyzeUrl URL-option metadata before suffix selection and falls back to `ext` for invalid/empty/overlong suffixes. File-based text detection follows EncodingDetect's first 8,000 non-ASCII-byte sample. Archive traversal now throws SecurityException like the pinned ArchivePathUtils. Added suffix, cache TTL/onlyDisk, file-store stream and path-boundary regression sources. No Gradle compile/test/CI/APK run.


## 2026-12-15 — Third-stage 1175 SharedJsScope cache isolation and archive helper boundaries

Compared pinned `SharedJsScope`, `ACache.get()`, `ArchiveUtils`, and `isAbsUrl` behavior. Split the production file cache into independent `cacheDir/ACache` (WebCacheManager/CacheManager) and `cacheDir/shareJs` (SharedJsScope) instances, each with its own 50,000,000-byte LRU; the reading runtime, source catalog and Login UI v2 runtime now inject both. Remote jsLib cache reads/writes/removals use the dedicated store and no longer reject non-2xx response bodies when a body is present, matching `newCallStrResponse`. Restored ZIP/RAR/7z suffix and directory-input checks from `ArchiveUtils`; absolute HTTP(S)-only URL classification matches `isAbsUrl` for `java.get` and archive byte helpers. Removed extra blank-URL/status gates from download helpers, changed cacheFile path checking to File.exists semantics, and matched getTxtInFolder empty-path/empty-directory behavior. Added separate-store remote jsLib regression source. No Gradle compile/test/CI/APK run.
