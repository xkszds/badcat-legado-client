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

## 1426 — Restore pinned Book.migrateTo() and chapter-position matching

- Migrated the pinned BookHelp.getDurChapter() algorithm into a focused BookChapterMigration owner: chapter-number extraction, normalized-title Jaccard matching, nearest-index tie-breaking, bounded number fallback and pinned empty/early-index behavior.
- Restored Book.migrateTo(): chapter progress is mapped to the new TOC, the target Book's title-replacement rules render the new current title using the old Book replacement context, and read time/group/order/custom cover/persisted cover/intro/tag/update/readConfig state is transferred.
- Added the exact upstream Apache Commons Text 1.13.1 dependency used by upstream JaccardSimilarity.
- Added JVM regression source for early/empty TOC behavior, normalized title matching and chapter-number fallback, plus Android instrumentation source for Book.migrateTo() state transfer. Tests remain unexecuted.
- Remaining: atomic old-Book/new-Book/TOC replacement and full BookChapter TOC DAO; ReadRecord state is closed at the DAO contract level, while active ReadBook detachment and full ReadBook owner remain open. No build/CI/APK/server action.

# 第三类验证摘要

- 最新登记：1425。ReadRecord 标量查询增加 typed/raw 校验，vararg update/delete 恢复整批原子语义；新增 Android instrumentation 回归源码未执行。1424 已补齐 ReadRecord 查询/聚合/metadata API 与跨设备 metadata merge；1423 已补齐 saveWithCover、阅读时长累计和持久封面缓存。

- 1420 在唯一 LegadoCoreDatabase 中新增 ReadRecord typed/raw owner 与 3→4 migration，恢复 ReadRecord runtime model、实体映射及同步读写/unknown-author store；未执行测试。appDb DAO 与 Book 删除前快照接线留待 1421。

- 1419 1419 修正同步 Book store 与 BookChapter.getDisplayTitle() 中 Kotlin 字符串模板的误转义，并修正 nullable JS-book 测试断言；未执行测试。1418 接通同步 Book DAO/store 与 Book.save()，不使用 runBlocking，保留 raw JSON、ReadConfig、自定义封面并验证 TOC cascade；新增 Android instrumentation 回归源码未执行。Book.delete() 仍等待真实 ReadBook/read-history owner，Book.migrateTo() 仍等待 BookHelp/ContentProcessor 与 TOC 迁移依赖。

## 目的
第三类验证用于覆盖 Legado 核心运行时与 Android 宿主集成的实现/契约测试。它是第一层验证的组成部分，不是独立的开发阶段，也不等同于第二层八大类完整验收。

## 覆盖范围
- 固定上游版本：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- Rhino JavaScript helper ABI、BaseSource/JsSourceEngine 生命周期、AnalyzeRule/AnalyzeUrl 请求与规则执行契约。
- Cookie、HTTP、jsLib、缓存、文件/归档、字体和 Android host adapters。
- 第三类 app 单元测试与对应 contract regressions。

## 当前状态（2026-12-17）
- 1414 修正 1413 的 BookChapter URL option fixture 为合法 Kotlin raw string，并扩展 SearchBook↔Book 的转换回归，覆盖 infoHtml/tocHtml 缓存传递；测试源码仍未执行。1413 迁入 pinned SearchBook runtime 类型、Book.toSearchBook()/SearchBook.toBook() 与完整字段 mapper，并恢复 BookChapter.getAbsoluteURL() 的 pinned option suffix 解析；新增 JVM 回归源码，未执行。SearchBook 仍复用唯一 projection/raw JSON owner。BookChapter.getDisplayTitle() 的超时替换依赖及 Book save/delete/migrate/typed DAO、BookHelp/ContentProcessor、ReadBook 服务仍未闭合。1411 迁入 pinned Book/BookChapter 运行时数据模型首段、完整字段与 Book.ReadConfig 映射，并接通 BookChapter.update() 到现有唯一 Room/raw-JSON store；新增 JVM mapper 与 Android instrumentation 回归源码，均未执行。此为初始 runtime model slice，不代表 Book/BookChapter API 完整闭合。1410 将现有唯一 LegadoCoreDatabase/LegadoCoreModelStore 接入 appDb 进程级生产门面，扩展 singleton instrumentation 回归源码（未执行）；未新增数据库/实体/占位 DAO。Book/BookChapter runtime 类型已迁入首段并建立显式 mapper；完整方法、BookDao/TOC DAO 与剩余服务依赖仍未闭合。1409 静态核对 pinned ReadBook 为完整 coroutine-backed 阅读生命周期 owner，并修正依赖顺序：先 Book/BookChapter runtime 类型及单一 Room/raw-JSON store/DAO 桥接，再支持模型与 BookHelp/ContentProcessor，最后迁移 ReadBook；本条仅审计，无代码/测试改动。1408 恢复 AppConfig.optimizeRender 的 pinned API 24+ 能力判断与偏好读取，并扩展 Android instrumentation 回归源码；未执行。CanvasRecorder 绘制实现仍未迁入。
- 1407 补齐 pinned ReadBook 使用的六个 AppConfig 偏好属性并扩展 Android instrumentation 回归源码；未执行。optimizeRender 所需 CanvasRecorderFactory 与真实 ReadBook 状态 owner 仍未迁入。
- 1406 补齐 BookHelp/ContentProcessor 使用的五个 AppConfig default-preference 属性（图片保留数、预下载数、目录字数统计、简繁转换类型、特殊样式适配），扩展 Android instrumentation 回归源码；未执行。真实 ReadBook 状态 owner、Book/BookChapter 和 Room store/DAO 桥接仍未闭合。
- 1405 补齐 pinned Book 直接依赖的三个 AppConfig default-preference 属性（净化默认开关、音频片头/片尾跳过），并新增 Android instrumentation 回归源码；未执行。
- 1401 新增固定包名 appDb 生产门面，接入现有 FileBackedReplaceRuleDao/AtomicFile owner；新增 Android singleton/no-op 回归源码，未执行。Book/BookChapter DAO 尚未实现。
- 1400 迁入 FileDoc/DocumentUtils/RealPathUtil/ArchiveUtils 和核心 Uri 文件访问操作，新增 Android 回归源码；未执行。UI Uri.readUri 权限选择器仍未迁入。
- 1399 补齐 pinned Splitties 3.0.0 app-context/system-services 依赖；新增 Android 宿主服务回归源码，未执行。
- 1398 迁入 pinned LibArchiveUtils，复用现有 libarchive 1.1.6 和 ArchivePathUtils 路径保护；新增 Android ZIP 读取/解压回归源码，未执行。ArchiveUtils 仍依赖尚未迁入的 FileDoc。
- 1397 迁入 pinned SvgUtils 与 androidsvg-aar 1.4，新增 SVG 尺寸/像素限制 JVM 回归源码；未执行。BookHelp/Book/BookChapter 服务闭包仍未完成。
- 1396 补入 pinned parseJsRequestHeaders 共享请求头解析 helper，Rhino Scriptable 输入仍由宿主先转换；新增 JVM 回归源码，未执行。
- 1395 新增 FileReplaceRuleCatalog/LegadoReplaceRuleSelector 的同步 ReplaceRule DAO 宿主适配器及 Android 回归源码；未执行，尚未接入 appDb。
- 1394 迁入 pinned ReadBookConfig/ReadTipConfig/ReaderInfoTemplate 与默认阅读预设资产，补齐 reader-tip 资源并新增 JVM/Android 回归源码；未执行。Book/BookChapter 服务闭包仍未完成。
- 1393 迁入 pinned Coroutine/CoroutineContainer/CompositeCoroutine/ActivelyCancelException，增加成功、失败回调和组合取消 JVM 回归源码；未执行。
- 1392 迁入 PreferencesExtensions、ColorUtils，并扩展 ContextExtensions/FileExtensions 的偏好、颜色、外部目录和文件路径能力；新增 Android 回归源码，未执行。
- 1391 迁入 pinned BitmapUtils 与 renderscript-intrinsics-replacement-toolkit 依赖，增加 JitPack 仓库及图像处理 Android 回归源码；未执行。
- 1390 迁入 pinned ZipUtils、ArchivePathUtils、DebugLog，增加归档路径穿越/符号链接/ZIP 解压回归源码；未执行。BitmapUtils 与 ReadBookConfig 其余依赖仍未闭合。
- 1389 迁入 pinned PreferKey、PunctuationCompressMode、ResourceThemeGeneration，并新增 JVM/Android 回归源码（未执行）；为 ReadBookConfig/Book 服务闭包提供真实叶依赖。
- 1388 迁入 pinned Bookmark Parcelable 模型及全字段 parcel round-trip 回归源码（未执行）；确认 Book/BookChapter typed projection 与 raw JSON lossless Room store 已存在，不重复创建数据库 owner。真实 Book/BookChapter app-runtime 服务与现有 store 的桥接仍未闭合。
- 1387 修复 FileUtils instrumentation 断言的缺失右括号；未执行。
- 1386 修正 FileUtils Android instrumentation 源码的 nullable ByteArray 断言和文件名映射表达式；未执行。
- 1385 迁入 pinned FileUtils/ConvertUtils app-runtime utility，并新增 Android instrumentation 回归源码，覆盖文件 IO、排序、大小格式化与基础转换；未执行。此依赖为 RuleBigDataHelp/BookHelp 与 Book/BookChapter 服务闭包的前置，不代表服务类型已迁入。
- 1373 将纯 ExploreKind 模型迁入 legado-model-runtime，保留 pinned equality/hash/default-style 行为；新增 JVM 回归源码，未执行。
- 1372 对 pinned BaseSource/BookSource 扩展导入做静态闭包盘点，列出真实缺失接口/扩展/类型；未运行测试。
- 1371 将 CookieStore session cookie 改由共享 LegadoCacheMemoryStore 按 `<domain>_session_cookie` 管理，匹配上游 CacheManager 50 MiB LRU 生命周期；新增 Android instrumentation 回归源码，未执行。
- 1370 静态确认 BookSource、Book、BookChapter 的现有无损 projection 分别覆盖固定上游全部构造属性 33/33、34/34、17/17；不代表真实 runtime/service 迁移完成，未运行测试。
- 1369 更正 BookSource 依赖闭包：固定上游 BookSource.kt 的 AudioPlay 只有未使用 import，不应作为 BookSource 迁移依赖；未运行测试。
- 1368 将 SharedPreferencesSourceCookieJarOwner 设为进程级单一 owner，并让阅读、书源目录和 Login UI v2 三个生产 runtime 共用；新增 owner identity Android instrumentation 回归源码，未执行。
- 1367 将 BadcatReadingEngineFactory 的 CookieStore 后端固定为单个 app-owned SharedPreferencesSourceCookieJar 实例，供 OkHttp 与 JavaScript cookie callbacks 共同使用；回归未执行，未启动 CI/APK/服务器。
- 1366 记录第三阶段真实上游核心依赖闭包与实现顺序；仅为待实施依赖清单，不代表代码已迁移或验证。没有启动 CI、APK 构建或服务器访问。
- 最新登记：1418；完整逐项记录仅维护在 03-LEGADO-RUNTIME-INDEX.md，不在本文件复制历史日志。
- 1361 补回 CookieStore.restoreCookie/mergeCookieValues 固定上游 helper 与 JVM 回归源码，未执行。
- 1362 复核 CookieManager/CookieStore/CacheManager/AppCacheManager API 名称差异；未发现其他缺失的公开方法名，CI 摘要已与 1361 同步。
- 1358 对齐 CookieStore.replaceCookie 空 URL/空 cookie 的 pinned no-op 合同，新增 JVM 回归源码，未执行。1359 将登录默认字段 map 持久化切换为固定共享 GSON，覆盖 pretty-print 与 HTML escaping 语义，新增 JVM 回归源码，未执行。
- 1360 覆盖 CookieStore.clear() 仅清持久化 cookie bucket、不清迁移标记/会话 cookie/其他偏好项的 Android instrumentation 回归；未执行。
- 1361 补回 CookieStore.restoreCookie/mergeCookieValues 固定上游 helper 与 JVM 回归源码，未执行。
- 1363 对齐 pinned `BookSource.getKey() = bookSourceUrl`：修正 bridge 误用 `baseUrl`，并同步 Rhino bridge fallback source key；新增 source identity / concurrency / variable namespace JVM 回归源码，未执行。
- 1364 对齐 pinned `BaseSource.getSharedGlobalStateKey()`：jsLib global-state handle 与 cleanup hash 均使用 `BookSource.getKey()` / `id`，不再误用 `baseUrl`；新增不同 source URL 共用 baseUrl 时仍隔离全局状态的 runtime 回归源码，未执行。
- 1365 补齐 shared-global cleanup hash 的 source identity，并将 1364 的隔离回归放回真实 JUnit 测试类；测试源码仍未执行。
- 当前工作焦点：第三阶段上游差异补齐。1231–1309 有源码改动和回归测试源码；均未完成当前 HEAD 的 Gradle/App 验证。1276/1277 分别补齐 production refreshExplore 无缓存 no-op 与现有 light/dark 外观到 Legado getThemeMode 的宿主映射；1278 修正 11 个 fail-closed Unit host callback 的 Nothing 推断签名，仅通过本地最小 Kotlin 签名检查；1279 新增大于 2 MiB Rhino byte-helper 回归源码；1287 新增 RowUi/FlexChildStyle，1288 新增 LoginUiV2，1289 新增 BaseSource/BookChapter exception dependencies 与 JVM 回归源码；1290 重新审计剩余真实模型依赖闭包；1291 确定 Room 单一 owner 与模型/runtime 模块边界；1292 修正快速入口中已过期的 Glide 图片链缺口说明；1293 盘点 JsExtensions 函数名/重载及对象身份差异；1294 修复首次 Login UI 默认字段 map 的行顺序；1295 恢复 BaseSource 动态 header 异常日志；1296 对齐 java.cacheContent 非批量调用的 NoStackTraceException 类型/消息；1297 恢复 base64Decode nullable 输入与 hex/UTC helper nullable 返回合同；1298 修正 malformed stored login-info 不应触发默认值重新初始化；1299 对齐 SharedJsScope jsLib map 的 Gson 字符串化、null 与 key 顺序；1300 补齐 Jsoup Response.streamParser()；1301 对齐 ajax/htmlFormat 的非空参数合同；1302 建立无 app 依赖的 model/runtime module 并迁入 model-only 类型；1303 将 BaseBook/RuleDataInterface 移入模块并通过 RuleBigDataStore 注入 app 文件宿主；1304 将 OkHttp-backed StrResponse 移入模块；1305 将 QueryTTF 字体解析模型移入模块；1306 将 JsEncodeUtils/MD5Utils/crypto helpers 移入模块并使 Rhino bridge 实现接口；1307 将 JsURL 包装类型移入模块；1308 核对并更正 reading/catalog/login 三个生产 Runtime 的 host 注入清单，明确剩余 fail-closed 能力；1309 固定纯 JS JsSourceEngine 的上游 scope、对象身份与执行生命周期合同；1310 区分 wire descriptor、字段投影与 runtime DTO，确认真实 BookSource/BaseSource 及 Book/BookChapter 服务依赖闭包仍未迁移。均未运行 Gradle/App tests。
- 1314–1315 新增固定包名 CookieStore facade，复用现有域名级 SharedPreferences cookie jar，并修正 backend 可见性/域名 key 测试夹具；未执行 Gradle 验证。
- 1316 新增固定包名 CacheManager facade，接入现有 Rhino 全局缓存适配器；1317–1318 静态修正 adapter 的 override/default-argument 与 JVM overload 合同；1319 补齐固定包名 CookieManager marker 与 AppCacheManager QueryTTF cache/source-variable cleanup；1320 恢复固定包名 WebCacheManager 的 `@JavascriptInterface` 方法/overload；1321 补齐 CookieStore 的 `@Keep` 与 WebView 异常处理合同；1322 修正重复 CacheManager adapter overload，并将 WebCacheManager.putFile 的 JVM overload 形态对齐固定上游，增加 CacheManager.put 两参数 overload、WebCacheManager.put 注解及 putFile 不生成两参数 overload 的 ABI 回归源码；均未执行 Gradle 验证。以上仅闭合基础 app-runtime facade，不代表完整 Room/ACache backing、CookieStore 生命周期或上游依赖闭包已完成。
- 1325 补齐 JsExtensions 当前直接使用的固定包名 utility dependency surfaces；1326 将生产 reader refresh 三个宿主方法接入固定 EventBus 事件；1327 修正 EncodingDetect 缺失的 Android TextUtils import；1328 恢复来源导航抑制策略与视频默认悬浮窗转发；1329 补齐 HtmlFormatter/SSLHelper/OpenUrlConfirmActivity 依赖面；1330 将 Jsoup 1.23.2 声明为 app 直接依赖；1331 对齐 HtmlFormatter 图片 URL resolver；1332 让 Badcat URL 确认 Activity 接受上游 extras；1333 补齐 CookieManager 请求/响应与 session-cookie helpers；1334 恢复 Rhino 原生 Packages/JavaImporter 并由固定上游 ClassShutter 过滤敏感类；1335 补齐 JsExtensions 使用的 Context/File/Flow/UI 工具依赖；1336 对齐 BaseSource shared-global-state key 中的 pinned BookSource 类名，并新增 JVM 回归源码；1337 修正 Context/File/Flow/UI 工具的上游边界语义；1338 提取固定上游 ReplaceBook 纯模型并新增 Gson 默认值/往返回归源码；1339 静态盘点 Book/BookChapter/BookSource 的 app 服务依赖与 ReplaceRule 持久化边界；1340 将 SharedJsScope 的 scope cache、CryptoJS cache、随机源与创建锁改为跨 runtime manager 共享，并新增 JVM 回归源码；1341 扩展 RuleBigDataStore 的 BookChapter 章节级大变量 host contract，并新增 provider dispatch Android 回归源码；1342 将并发工具 source key 对齐活动来源对象 getKey()，删除重复锁 owner，测试改为覆盖固定包名生产 SourceLock，并新增动态来源 key 回归源码；1343 新增单章节 Room typed/raw 原子更新入口与 Android instrumentation 回归源码，尚未运行；1344 增加同步 updateChapterBlocking() 与同一事务的 suspend wrapper，匹配 pinned allowMainThreadQueries，新增 Android instrumentation 回归源码，未运行；真实 BookChapter host wiring 仍未闭合。 1345 恢复固定包名 SharedJsScope facade 并接入进程级 runtime manager，新增复用/失效回归源码，未运行。相关新测试/修正均未运行；事件发布不代表阅读器 UI 订阅或端到端刷新完成。
- 1313 明确 service-bearing JsExtensions / BaseSource / BookSource 与 Book / BookChapter 先归属 app runtime 层；:legado-model-runtime 保持无 app 依赖。该记录为架构放置决策，不代表生产迁移或验证完成。
- main HEAD 每次任务开始实时读取 refs/heads/main；本摘要不固定 SHA。
- 1349 对齐 pinned JsExtensions.getThemeMode() 的 AppConfig.themeMode ?: "0" 回退，修复未知 appearance 值被误映射成 light；新增 Android instrumentation 回归源码，未执行。 1350 修复 java.getCookie(tag,key) 重复 cookie 名称应由后项覆盖的偏差，改用固定包名 CookieStore.cookieToMap 并新增 JVM 回归源码，未执行。 1351 恢复并发 key 校验的 NoStackTraceException 类和固定消息，新增 JVM 回归源码，未执行。 1352 删除遗留的重复 singleFlight/lock/tick/sourceConcurrencyKey/callSourceFunction 声明及旧 LegadoSourceLock 引用；复用现有 SourceLock 并发回归源码，未执行。 1353 恢复 importScript 的 http->cacheFile、本地路径->readTxtFile 分派，新增 JVM 回归源码，未执行。 1354 接通 ajax(url,callTimeout)/connect(url,header,callTimeout) 的显式 AnalyzeUrl callTimeout，新增请求模型、gateway、OkHttp 与 Rhino 回归源码，未执行。 1355 新增 SourceHttpGateway callTimeout 独立透传和负值拒绝回归源码，未执行。 1356 让不具备完整 AnalyzeUrl 请求客户端的 fallback 对显式 callTimeout 返回 UNSUPPORTED_RULE，新增 Rhino 回归源码，未执行。 1357 恢复 log() 对活动来源导航 Job 的取消检查、Debug.log 与 AppLog.putDebug，新增 JVM 回归源码，未执行。1348 对齐 pinned JsExtensions.parseJsRequestHeaders：JSON 请求头经共享 GSON 反序列化为 Map<String, Any?>，非空值统一 toString()，覆盖嵌套对象/数组；保留 Rhino Scriptable 宿主输入适配。新增 JVM 回归源码，未执行。- 1347 更正 source/sourceApi 的实际绑定对象审计；当前 root/nested scope 将 java/source/sourceApi 折叠为同一 RhinoSafeSourceJavaExtensions bridge，仍不是真实 BaseSource/BookSource 对象。
- 1346 已强制 main 单主线和清单同步：代码/回归/索引/快速入口/完成清单/CI 摘要/相关审计同一原子提交，expected-SHA 快进更新后逐项复核；历史 integration 分支不作为开发基线。该记录未启动 CI。
- 本轮连续 GitHub Contents 提交意外触发了 push Actions：Stage 1 runs #49777015517（HEAD `b7864912`）与 #49777020753（HEAD `a88f3363`）均在 `Run integration contract tests` 失败；Android debug run #49777055395（HEAD `fbe7f0ae`）在 `Run contract unit tests` 失败。它们均早于当前最终文档/宿主补丁，且未到第三阶段 App runtime 测试步骤；不作为第一层验证通过证据。未手动取消任何运行。当前没有运行中或排队中的 CI；旧 HEAD 的通过/失败均不能证明当前 HEAD。
- 不得将 .github/workflows/legado-stage1-tests.yml 视为纯第一层入口：该 workflow 还包含 Room KSP/schema export 与 Android Room instrumentation。未经明确授权不得启动。

## 验证边界
- 第三阶段差异全部补齐前，不启动第一层 CI。
- 不启动或取消 CI、不修改 workflow、不构建 APK；不启动第二层八大类完整验收。
- 源码提交、静态 diff 和测试源码均不等于测试通过。只在实际执行并检查结果后更新验证状态。
- 原版 APK 与原始本地数据始终只读保护。
