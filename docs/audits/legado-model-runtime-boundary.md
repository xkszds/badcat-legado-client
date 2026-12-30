## Single-chapter Book/BookSource identity gate (third-category record 445)

The batch entry and batch token factory already require exact Book.origin == BookSource.bookSourceUrl ownership. The single-chapter WebBook.getContentAwait() previously acquired its request token and evaluated the supplied source without the same gate; the source-aware BookHelp.saveContent(BookSource,...) persistence overload also lacked a final source check. Both boundaries now fail closed for blank/mismatched source identity before token acquisition, rule execution or persistence/event publication. The non-source cache overload remains unchanged. Contract and Android regression sources were added; NOT RUN.

### 第三类专属编号 445｜第五项 — 单章正文入口与最终保存边界校验书源归属

- 日期：2026-12-22；承接记录 444；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：批量正文入口 WebBook.getContentBatchAwait() 和 BatchContentContext.createWithTokens() 已要求 Book.origin == BookSource.bookSourceUrl，但公开单章 WebBook.getContentAwait() 在获取请求 token/执行书源规则前未做同等校验；带 BookSource 的 BookHelp.saveContent() 最终持久化重载也只校验章节所属 Book。错误书源组合可执行另一来源的正文规则，并尝试写入当前 Book 的缓存。
- 修复：单章 WebBook 入口在 token 获取和规则执行前拒绝空书源 ID 或 Book.origin 不匹配；BookHelp source-aware 保存重载在创建/使用 token、写正文及发布 SAVE_CONTENT 前再次执行同一身份校验。保留无 BookSource 的本地/内部缓存重载语义，不改变有效书源规则、缓存文件格式、token owner 或事件载荷。
- 回归源码：扩展 LegadoBookContentProcessorContractTest，分别锁定 WebBook 单章入口与 BookHelp 最终保存边界均先于 token 获取执行 source identity guard；扩展 BookHelpInstrumentedTest，断言错源保存返回 false、不产生缓存正文、不发布 SAVE_CONTENT。同步修正有效 source-aware 测试夹具的 Book.origin，使原有测试继续验证其目标分支。
- 验证边界：回归源码已补，未运行；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：SINGLE-CHAPTER SOURCE OWNERSHIP GATE + FINAL PERSISTENCE SOURCE GATE + REGRESSION SOURCES ADDED; NOT RUN.

## Current main reconciliation — third-category item 3 (record 372)

The 1485–1488 and 1346–1366 paragraphs below are historical snapshots, not the current dependency inventory. Later mainline records supersede their “not migrated/absent” statements:

- The pinned `BaseSource.kt`, `BookSource.kt`, and full `JsExtensions.kt` runtime types are present in the app layer; the local `JsExtensions` delta is the source-aware nested-AJAX/call-timeout seam. `SourceLoginSession` materializes the actual pinned BookSource from its retained raw-JSON snapshot.
- `SourceHelp` has BookSource and RSS catalog/delete paths; `SourceVerificationHelp` has attempt correlation/cleanup and its Activity-owned verification/browser hosts; `ThemeConfig`, `OnLineImportActivity`, and `BottomWebViewDialog` are present and connected to their current host paths. These are not candidate “missing type” migrations.
- Ordinary and pure-JS root bindings preserve their distinct pinned identity contracts; the same retained BaseSource view is used for source-bound navigation and `java.getSource()`. `BatchContentContext` is a real typed dependency. Its batch save/cache-token/persistence behavior remains third-category item 5, not item 3.
- Source-bound wrapper receiver dispatch and archive/font overload coverage are recorded in 327–328; source identity, pure-JS engine binding and global cache/cookie bindings are recorded in 1664–1669; SourceHelp/verification/browser lifecycle corrections are recorded in 305–317; subsequent lifecycle and retained-wrapper work is recorded through 370.
- The actual open Phase-3 compatibility boundary remains nested AnalyzeUrl URL-option `js/bodyJs` and WebView behavior: production nested host stays fail-closed until all six PoC-3 gates are validated. Source/test presence is not execution evidence; all six gates remain NOT VERIFIED / NOT APPROVED.

## 2026-12-21 — Remaining source-sensitive archive/font overloads (record 328)

A complete scan of the pinned `JsExtensions` `getSource()`, `context` and `getBatchContext()` call sites found additional delegated methods beyond record 327: deprecated `downloadFile(content,url)`, ZIP/RAR/7z string and byte-array helpers, `queryBase64TTF`, and both `queryTTF` overloads. These now explicitly re-enter the pinned defaults on the navigation-bound wrapper. This ensures AnalyzeUrl-based archive/font URL retrieval and nested helper calls keep the same source receiver. A reflection contract test locks the override set. NOT RUN.

## 2026-12-21 — Navigation-bound BaseSource receiver dispatch correction (record 327)

`SourceNavigationBoundBaseSource` uses Kotlin interface delegation, which dispatches an unoverridden `JsExtensions` default method to the original BookSource receiver. Such a method then observes the original `getSource()` and loses the navigation-bound wrapper, even though the wrapper itself overrides `getSource()`. Record 327 corrects this by re-entering the relevant pinned defaults through `super<BaseSource>` on the wrapper for request, WebView/browser/verification, login/header script, download/cache, batch cache and navigation methods. Jsoup fallback also executes the pinned default on the wrapper.

The wrapper retains the original BookSource as its identity owner. `getSourceType`, shared-global state key generation and CryptoScope owner normalization use that original identity, while JS-visible `getSource()` remains the wrapper. This is distinct from enabling production nested AJAX: that callback remains opt-in until the PoC-3 gate is approved. Regression source enters through `bound.ajax(url, timeout)` and checks wrapper identity, JS `java.getSource()` and book source type. NOT RUN.

## 2026-12-21 — Source model/JS ABI dependency-closure correction (record 326)

The older extraction-boundary paragraph and older matrix rows below are historical snapshots. Current `main` was checked against `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`:

- `BaseSource.kt` is byte-for-byte identical to pinned upstream. `BookSource.kt` has the same runtime fields/behavior; the upstream-only `AudioPlay` import is unused in that file.
- `JsExtensions.kt` contains the full pinned interface/default-method ABI. Its local delta is the source-aware nested-AJAX host seam and the call-timeout/nested-host dispatch additions; it is not replaced by `JsEncodeUtils`.
- `BookSource` implements `BaseSource`, and `BaseSource` extends `JsExtensions`. `SourceLoginSession` materializes that real BookSource from the validated raw-JSON snapshot. `getPinnedSource()` returns a navigation-bound BaseSource view whose `getSource()` returns the view itself. Root source bindings now preserve the pinned ordinary/pure-JS identity split described in record 325.
- `RhinoSourceHostCapabilities.currentBatchContext()` and the login-session provider are typed as `BatchContentContext?`; the earlier `Any?` claim is stale.
- A regression now asserts the actual pinned BookSource type, BaseSource implementation, key/mainJs values and navigation-view identity. Test source is NOT RUN.

This corrects the old claim that current `main` still exposes only the transport DTO for root `source/sourceApi`, or that BaseSource/BookSource/JsExtensions themselves are absent. It does **not** close the remaining service-behavior and PoC-3 gates: exact AnalyzeUrl option/response parity, unsupported capability behavior, cookie persistence/lifecycle parity, archive/file virtual namespace, cache/reader callbacks and the complete deterministic gate evidence remain separately tracked in the PoC-3 map. No test, compile, CI, APK or device validation is claimed.

## Third-stage source binding identity follow-up (record 325)

Record 1347 described the root identity collapse before the pinned pure-JS engine was fully wired. The current correction is narrower and preserves the two upstream contracts:

- Ordinary source root scope: `java`, `source`, and `sourceApi` use the same navigation-bound `BaseSource` view, preserving the source owner and request context.
- Pure-JS source root scope: `java` is the pinned `JsSourceEngine`; `source` and `sourceApi` are the retained pinned `BookSource` itself, matching `JsSourceEngine.buildScope`. The engine's separate `sourceBinding` remains the navigation-bound `BaseSource` returned by `java.getSource()` and used by delegated Jsoup helpers.
- Nested AnalyzeUrl and BaseSource-login scopes continue to use their own source-bound BaseSource contracts; this root-only correction does not rewrite their binding rules.

The older 1347 statement that every root scope uses the same BaseSource binding is therefore superseded for pure-JS sources only. Regression source added; NOT RUN. Full real-model/JsExtensions dependency closure and PoC-3 validation remain open.

## 2026-12-21 Current-state supersession — runtime browser/UI and nested java.ajax (records 293–295)

The older findings below are historical snapshots and must not be treated as current blockers without checking the later source records:

- Record 293 restores the pinned BottomWebViewDialog with its existing layout/style/resources and connects its pooled WebView, JS bridge, cookie, custom-button, file chooser and online-import paths. HandleFileContract, HandleFileActivity, IntentData, RealPathUtil and the required URI/file helpers are present in the current tree.
- Record 294 wires RhinoSafeSourceJavaExtensions to the real SharedPreferencesRhinoSourceHostCapabilities for startBrowser, startBrowserAwait, getVerificationCode, showBrowser and ReadBookConfig/ThemeConfig access. The UI host resolves the source model from retained raw JSON, preserves source navigation context, and uses WebViewActivity/VerificationCodeActivity/BottomWebViewDialog.
- Record 295 wires the production java.ajax nested host callback: AnalyzeUrl-mode embedded URL expressions and URL-option js/bodyJs execute through the active Rhino scope, with only the HTTP transport crossing the suspend bridge. Direct adapters without the callback remain fail-closed.
- Remaining unsupported URL-option behavior includes full Java HTTP/cache object parity and complete URL-option parity; java.ajax webView/webJs is now implemented in the opt-in BackstageWebView host but remains disabled in production until PoC-3 gates pass; this update does not claim the complete upstream Java/Android host ABI. No build, test, CI, emulator or APK validation is claimed.

## 1582 — ChapterContent image-anchor extension

- Added defaulted `imageAnchors` and `imageAnchorsComplete` fields to `ChapterContent`; legacy constructors and cached JSON remain readable. Missing image URLs or text-changing replacement explicitly mark the mapping incomplete.
- The parser resolves image URLs against the final response URL and computes offsets in UTF-16 units. Pagination composes offsets; text replacement invalidates them. The reader UI is unchanged and does not yet render image nodes.

## 1577 — Migrate cancellable HTTP TTS download and atomic audio-file cache

- 日期：2026-12-18。
- Migrated pinned `downloadCancellable` and `checkedAudioStream`: blocking downloader work runs interruptibly on IO, cancellation invokes the underlying downloader's cancel callback, completion joins the cancellation watcher, and the first-byte probe rejects empty audio without consuming the byte or closing a valid stream.
- Migrated pinned `HttpTtsFileCache`: audio is copied to a sibling temporary file, cancellation is checked around reads and before publication, empty/failed streams leave no final file, and the completed file is atomically exposed under a publication lock without replacing another concurrent completed download.
- Added the pinned downloader and file-cache regression sources for empty audio, cancellation, blocked reads, interrupted transfers, partial-file cleanup, cache reuse and concurrent publication. Tests are present but unexecuted.
- This closes only the standalone HTTP TTS download/cache leaf dependencies. `HttpReadAloudService`, `BaseReadAloudService`, `ReadAloud`, system TTS, MediaSession/notification lifecycle and reader integration remain open. No Gradle, CI, APK, server or UI action.

## 1493 — Migrate pinned generic SelectItem dialog contract

- 日期：2026-12-17。
- Migrated the exact pinned upstream `io.legado.app.lib.dialogs.SelectItem<T>` data class (blob `71a8f613a45a6b57673cbe09d5352637d4cf2ef4`) into the app module. It preserves generic typed values, nullable values, title and title-based toString() behavior; no selector implementation or UI behavior is fabricated.
- Added JVM contract regression source for generic, nullable and structured values. Tests have not been executed.
- This closes only the leaf SelectItem type required by HandleFileContract and BottomWebViewDialog. HandleFileContract still requires HandleFileActivity, IntentData, RealPathUtil, externalFiles and URI/file helpers; BottomWebViewDialog still has additional missing bindings, online-import flow, HTTP/download/UI dependencies. SourceVerificationUiHost remains uninstalled and fail-closed. No Gradle, CI or APK action.
 
## 1491 — Migrate pinned WebJsExtensions asynchronous WebView bridge

- 日期：2026-12-17。
- Migrated the pinned WebJsExtensions implementation from LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a into its original package, retaining its RssJsExtensions inheritance, weak WebView/callback references, navigation coroutine context, config forwarding, asynchronous request dispatch, CacheManager in-memory result handoff, JavaScript success/error callbacks, synchronous JavaScript API wrappers and both complete injection scripts.
- Unified nameJava, nameCache, nameSource and nameBasic with WebViewJavascriptInterfaceNames, the exact registry already used by WebViewPool.release() for interface cleanup. This prevents per-class random bridge names from escaping pooled-WebView cleanup. Added a registry-owned result callback name while retaining the pinned random URL and JS injection structure.
- Added source-contract regression coverage for request dispatch, all async bridge operations, cache callback handoff, injection scripts and pool-name consistency. Tests have not been executed.
- This migrates the bridge implementation. Record 288 additionally closes the Activity-null request-dispatch gap in the actual rule-WebView host: requests now use the BackstageWebView navigation Job when no Activity exists, preserve cancellation, and return results through WebView.post. BottomWebViewDialog installation, VerificationCodeActivity and SourceVerificationUiHost lifecycle remain open. No Gradle, CI, APK, artifact download or server action.

## 1490 — RssJsExtensions host migration

- The pinned RSS/reader host superclass is present in its original package. This does not close the WebJsExtensions async bridge or browser/verification UI lifecycle.

## 1489 — Verification attempt lifecycle update

- The pinned verification result variants and owner/waiter flight coordination are migrated, including host-key normalization, timeout, cancellation, retry after abandoned owner, error propagation and lease release.
- Verification attempts now own unique result keys, waiter wakeup, UI-close callback attachment and cleanup. Direct Activity starts were replaced with a lifecycle-bound `SourceVerificationUiHost` registry.
- Record 290 installs a lifecycle-bound Activity host for image captcha entry and connects it to the existing VerificationCodeActivity/VerificationCodeDialog attempt-key result path. Browser verification remains fail-closed until the in-app browser/dialog owner is migrated.

## 1488 — JavaScript ThemeConfig projection update

- The exact `ThemeConfig.getDurConfig(context)` projection used by the current `JsExtensions` API is now migrated, including the pinned `Config` fields, `toMap()` field names and default day/night color resources.
- This is only the JavaScript theme-config read surface. Theme editor/import/export, applying themes, activity recreation and remote background-image lifecycle remain open.
- Unused `SourceVerificationHelp`/`VerificationResult` imports were removed from `JsExtensions`; the active host uses `RhinoSourceHostCapabilities`. This does not migrate the pinned verification attempt/result state machine or interactive browser/verification UI; those host methods remain fail-closed.

## 1487 — BookSource SourceHelp migration update

- `SourceHelp` now has a real BookSource catalog path backed by the existing `FileBookSourceCatalog`: retained-rawJson lookup, pinned 18+ filtered import, enable, single/bulk delete and order repair.
- Bulk removal validates all typed source rows, raw extensions and SearchBook children before any cascade in one Room transaction. Order repair uses the lossless persist path and preserves unknown JSON. Successful deletion clears SourceConfig-owned preferences, shared JS globals and AppCacheManager source variables.
- RSS operations remain unsupported until an RSS catalog/article writer exists. Video playback remains unsupported until its Activity/service owner exists. Active reader source selection through ReadBook/AudioPlay/ReadManga remains open; no global fallback is fabricated.
- The next separate dependency is SourceVerificationHelp's per-attempt result lifecycle; UI launch remains fail-closed until the verification/browser UI host is migrated.

## 1486 — SourceConfig ownership update

- The pinned `SourceConfig` score APIs and source-owned preference cleanup are now migrated. Cleanup uses the existing Room-backed `FileBookSourceCatalog` to identify still-protected source IDs and preserves the pinned longest-known-prefix matching rule for names containing underscores.
- If catalog identity lookup fails, cleanup aborts before mutating preferences. This preserves source-owned score keys and avoids inventing a second source store.
- `SourceHelp` is not yet migrated. Its pinned behavior also requires BookSource lookup/CRUD, 18+ filtering, order repair, AppCacheManager and shared-global invalidation, active reader source selection, and RSS handling. Current app lacks the pinned ReadBook/AudioPlay/ReadManga context owners and an RSS catalog writer; map and implement the supported BookSource path against the existing Room writer, and explicitly fail closed for unsupported RSS until its owner exists.
- `SourceVerificationHelp` still requires attempt correlation, lease cleanup, UI/browser lifecycle and VerificationResult; `BatchContentContext` remains Phase-5 work and is not to be prematurely implemented.

## 1485 — WebView service boundary update

- The non-rule `BackstageWebView` service is now connected to the app host through `RhinoSourceHostCapabilities`. The host materializes the real pinned app `BookSource` from retained source JSON, preserves source navigation context and `getHeaderMap(true)`, and uses the pooled WebView/CookieStore path.
- The `isRule` path attaches the migrated pinned `WebJsExtensions`/`RssJsExtensions` bridge to the source-aware pooled WebView. Record 288 repairs its Activity-null async request lifecycle by using the active navigation Job and UI-thread result callback. Interactive browser/verification UI and the full `BottomWebViewDialog` lifecycle remain fail-closed until their real host owners are connected.
- The current `JsExtensions.kt` still depends on absent app-service types/functions: `SourceHelp`, `SourceVerificationHelp`, `VerificationResult`, `BatchContentContext`, `ThemeConfig`, `OnLineImportActivity` and `BottomWebViewDialog`. Map their actual pinned method contracts, state owners and side effects before migrating them. Do not create marker or empty same-name substitutes, and do not claim the full `JsExtensions` ABI is closed.
- Regression sources exist for WebView request configuration and source-aware HTML/JavaScript execution; they remain unexecuted. No Gradle/CI/APK validation was run.

## 1449 — Expose image cache generation snapshots for stale-write fencing

- Added the pinned imageSaveVersion snapshot API over the per-image generation counter and extended the Android instrumentation source to assert generation increments on publication, replacement and invalid-cache deletion.
- This completes the local image-cache invalidation token surface needed by the next multi-resource transaction step; no remote fetch or multi-file transaction is claimed. Test source remains unexecuted; no Gradle compile/test, CI, APK build or server access.

## 1448 — Migrate per-book image cache validation and atomic single-image publication

- Added the pinned per-book image cache key/path and suffix contract, AtomicFile-backed image publication, image-size-cache invalidation, version increments on image replacement/deletion, and bitmap/SVG validation for chapter image resources.
- Added Android instrumentation source covering SVG acceptance, atomic byte-for-byte publication, malformed-image rejection and invalid-cache deletion. Test source has not been executed.
- This is the image-cache primitive slice only. AnalyzeUrl/real BookSource-backed remote fetch, source-specific ImageUtils decode, multi-file chapter+image resource transaction, image retention cleanup and global invalid-cache cleanup remain open. No Gradle compile/test, CI, APK build or server access.

# Legado real-model and Room ownership boundary

## Decision

The existing `LegadoCoreDatabase` remains the only registered Room database and the only owner of the persisted `book_sources`, `books`, `chapters`, and `searchBooks` tables.

The current app-side projection entities (`LegadoBookSourceEntity`, `LegadoBookEntity`, `LegadoBookChapterEntity`, `LegadoSearchBookEntity`) remain registered in that database. Their raw-extension companion tables remain the lossless owner for unknown/future JSON fields. The pinned upstream model classes may retain their original `@Entity` metadata, but they must not be added to `LegadoCoreDatabase.entities` while the projection entities own the same table names.

## Why

- `LegadoCoreDatabase` is version 3 after records 1374–1375; the explicit 1→2 migration adds only the separate source-check metadata table and the 2→3 migration adds the non-owning BookSourcePart view. The current DAO/store path still reads and writes the projection entities for the original source/book/chapter tables.
- The projection entities use the pinned upstream table and column names and are paired with raw JSON extension rows committed atomically.
- Registering upstream `BookSource`, `Book`, or `BookChapter` alongside the projection entity for the same table would create duplicate Room table ownership.
- Replacing the current owner now would require a schema/migration and DAO rewrite without adding runtime parity by itself; it would also risk dropping unknown-field preservation and the current parent/child identity checks.

## Mapping rule

- The pinned upstream classes are runtime/domain models, not additional registered Room entities.
- A single explicit mapper converts between the runtime model and the existing projection entity.
- Raw JSON extension rows remain paired atomically with their typed projection rows. A conversion must not serialize only known fields and discard unknown fields.
- Room database version, table names, column defaults, indices, foreign keys, and migration behavior remain unchanged for the model-port work unless a separate reviewed migration is required.

## Module/service boundary

The model/runtime module may depend on Android, Room annotations, the pinned Rhino library, and model-level libraries. It must not depend on `:app`. Android-specific services are declared as narrow host interfaces in the model/runtime module and implemented by the app composition root. No app classes are imported back into the model/runtime module.

The host contract must preserve the actual pinned types and behavior. In particular, do not substitute `Any?` for `BaseSource?`, `Book?`, `BookChapter?`, or `BatchContentContext?`; do not introduce marker stubs; and do not expose reduced `integration-contract` DTOs as if they were the upstream runtime objects. Phase-5 batch behavior remains deferred, but the real `BatchContentContext` type must be introduced at the correct phase boundary before claiming the full `JsExtensions` ABI is closed.

## Consequences

- No Room schema migration is needed merely to add unregistered runtime model classes.
- The existing projection entity owner and raw extension storage remain authoritative.
- Runtime model conversion and service injection are explicit, testable boundaries.
- Pure-JS `JsSourceEngine` remains fail-closed until real `BookSource`/`BaseSource`, shared scope, and source-host identity are connected.

## Current extraction progress

A dedicated Android library module, :legado-model-runtime, is now the owner of the pinned model-only foundation: AppPattern, BookSourceType, BookType, PageAnim, the six BookSource rule models, RowUi/FlexChildStyle, LoginUiV2, NoStackTraceException/RegexTimeoutException, and GsonExtensions. The module has no dependency on :app; :app consumes it as a library. Existing Room projection entities and raw-extension rows remain the only registered table owners. BaseBook/RuleDataInterface, splitNotBlank, and the pinned OkHttp-backed StrResponse, Java QueryTTF font-parser model, JsEncodeUtils interface, MD5Utils, JsURL, and Hutool crypto helper models are now in the module; the app-side RhinoSafeSourceJavaExtensions implements JsEncodeUtils. BaseBook reaches the Android file store only through the RuleBigDataStore host contract; that contract now also exposes chapter-scoped large-variable put/get operations used by the pinned BookChapter path (record 1341), implemented by the same RuleBigDataHelp owner. The pinned pure-data ReplaceBook model has also been extracted to this module (record 1338), as a leaf dependency of Book.toReplaceBook(). BaseSource, BookSource, Book, BookChapter, ReplaceRule, BatchContentContext, and JsSourceEngine are intentionally not claimed as migrated by this extraction; their host-service and lifecycle dependencies remain the next model/runtime closure work. Record 1345 restores the fixed-package io.legado.app.model.SharedJsScope facade over the app runtime's process-global manager; it does not yet wire the real BaseSource.getShareScope() extension or source-object identity.

## Service-bearing upstream runtime placement (record 1313)

Keep the no-:app dependency rule for :legado-model-runtime. The complete pinned JsExtensions interface and BaseSource behavior are app-service-bearing: they directly depend on HTTP, CookieStore, CacheManager, SharedJsScope, AppConfig, verification/browser/WebView, reader/theme, media and Android UI. Therefore the first faithful migration target is the app runtime layer under the pinned upstream package names, not a reduced interface copied into the model-only module.

The real BookSource : BaseSource and service-bearing Book / BookChapter types initially belong in the same app runtime layer. Their upstream @Entity annotations do not authorize Room registration: the existing projection entities and raw JSON extension rows remain the sole table owners. Use explicit lossless projection↔domain mappers. Move any of these runtime models into :legado-model-runtime only after their complete service dependency closure has been extracted behind real host contracts.

BatchContentContext remains a real typed dependency, never Any? or a marker stub; do not implement Phase-5 batch save/cache behavior during this migration. Pure-JS JsSourceEngine follows only after the real source model, source identity and host lifecycle are available.

This is a module-placement and sequencing decision only; it does not claim that the types or ABI have been migrated or verified.

## CookieStore app-runtime facade (record 1314)

The pinned package entry point `io.legado.app.help.http.CookieStore` delegates to the existing `SharedPreferencesSourceCookieJar` through a narrow backend contract. The jar remains the sole persistence/session owner; do not add a Cookie Room entity or a parallel cookie store. The facade currently covers the source-facing get/set/replace/remove/key and map/header helpers plus WebView cookie setting. Full upstream session merge/removal side effects and WebView lifecycle still require focused parity review; this facade is not the full `JsExtensions` dependency closure.


## CacheManager app-runtime facade (record 1316)

The pinned package entry point `io.legado.app.help.CacheManager` delegates to the existing `RhinoSourceCacheExtensions` adapter. Existing app-global key/value and ACache stores remain the storage owners. The runtime installs the adapter when it binds the `cache` object. This closes the basic static `BaseSource` CacheManager reference, but not upstream's QueryTTF side cache or complete appDb/ACache lifecycle.


## CookieManager marker and AppCacheManager (record 1319)

`CookieManager.cookieJarHeader` now exists at the pinned package path. `AppCacheManager` owns the four-entry process QueryTTF LRU and delegates source-variable memory cleanup to the single existing CacheManager LRU. `RhinoSourceFontExtensions` reuses this QueryTTF cache; no parallel cache is retained.


## appDb shared lossless Book/Chapter store owner (record 1410)

The fixed-package `io.legado.app.data.appDb` process singleton now exposes the existing `LegadoCoreDatabase` and one `LegadoCoreModelStore` instance. Both are created from the same `LegadoCoreDatabase.get(appCtx)` process owner. This is only composition-root wiring: `LegadoBookEntity`/`LegadoBookChapterEntity` plus their raw JSON companion rows remain the sole Room owners. The appDb facade does not yet expose the pinned `BookDao`/`BookChapterDao` API, and no upstream `Book`/`BookChapter` runtime object is claimed as migrated. The Android singleton regression source checks facade/database/store identity but has not been executed.

## Single-chapter update seam (record 1343)

The app-owned LegadoCoreModelStore now exposes a suspend updateChapter() operation that looks up the chapter projection and raw-extension rows by the composite chapter identity, validates both sides, merges retained unknown JSON fields with the incoming typed edit, and updates both rows in one Room transaction. This is a persistence capability for the future real BookChapter host adapter only. It now also exposes a synchronous updateChapterBlocking() counterpart backed by the same transaction implementation. The dedicated LegadoCoreDatabase enables allowMainThreadQueries(), matching the pinned AppDatabase configuration and its blocking/ANR trade-off. The real BookChapter class and host-provider wiring remain open; no runBlocking bridge or second Room owner was introduced.


## Third-stage source identity and dependency closure audit (record 1346)

Pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a` confirms:

- `BaseSource` is a behavior-bearing interface that extends the full `JsExtensions` contract. Its default `getSource()` returns the actual `BaseSource` instance; it also owns login UI parsing/evaluation, login-header and encrypted login-info persistence, source variables, shared-scope evaluation and refresh behavior.
- `JsExtensions` is a 1,390-line app-service interface with 118 behavior methods and direct dependencies on HTTP/AnalyzeUrl, CookieStore, CacheManager, SharedJsScope, WebView/browser/verification UI, reader/theme/media services, archive/file helpers and Android UI. It is not equivalent to the local `JsEncodeUtils` interface.
- Pinned `BookSource` is the concrete data class implementing `BaseSource`, with rule models, `AudioPlay`, Gson/group helpers and its own upstream Room annotations. Those annotations must remain unregistered while the existing projection entities own the same Room tables.
- Pinned `BatchContentContext` is a real service-bearing class referencing `BookSource`, `Book`, and `BookChapter`, plus content replacement, chapter identity and persistence/token behavior. Its Phase-5 batch save/cache behavior must not be implemented as part of this Phase-3 type migration.
- Current main still has `RhinoSafeSourceJavaExtensions : JsEncodeUtils`, not `JsExtensions`; `RhinoSourceHostCapabilities.currentBatchContext()` and login-session batch context accessors still expose `Any?`; the current source bindings use the `app.badcat.engine.BookSource` transport DTO for `source` and `sourceApi`. These are real type/identity gaps, not fixed by the 1345 `SharedJsScope` facade.

Therefore the next code change must be a dependency-closed app-runtime migration of the actual pinned types and their host services, with lossless mapper boundaries to the single existing Room projection/raw-JSON owners. Do not add marker stubs, reduced DTO aliases, `Any?` type substitutes, duplicate Room entities, or a parallel JS execution path. Do not wire a fake source object merely to make the current bridge appear to satisfy the interface.


## Source binding identity correction (record 1347)

The current `RhinoSourceScriptRuntime` root scope explicitly assigns `scope["java"] = javaBridge`, `scope["source"] = javaBridge`, and `scope["sourceApi"] = javaBridge`. Its nested AnalyzeUrl and BaseSource-login scopes likewise assign all three names to `connectJavaBridge`. The separate `RhinoSourceLoginExtensions` object is held by the runtime as the source-context/login provider and retains the active `app.badcat.engine.BookSource` DTO; it is not the root `source`/ `sourceApi` object.

Pinned upstream ordinary `BaseSource.evalJS` binds all three names to the actual `BaseSource` instance. Pinned pure-JS `JsSourceEngine` instead binds `java` to the engine and `source`/`sourceApi` to the actual `BookSource`. Thus the precise current gap is identity collapse into the Java helper bridge, not direct DTO exposure. The 1346 sentence claiming that the DTO itself is bound to `source`/`sourceApi` is superseded by this correction.


## Full upstream runtime dependency closure (record 1366)

The implementation queue and exact dependency graph are recorded in `03-LEGADO-RUNTIME-INDEX.md` record 1366. In particular, do not migrate a nominal `BaseSource` before the complete `JsExtensions` app-service closure is available; do not migrate service-bearing Book/BookChapter as model-only types; do not register upstream annotated models as duplicate Room owners; and do not expose `BatchContentContext` as `Any?`. The actual batch context type is required for the Phase-3 typed ABI, while batch execution/persistence behavior remains Phase 5. The current helper bridge and DTO remain interim and are not upstream object identity.


## Source-check metadata Room dependency (record 1374)

The pinned BookSourcePart view joins the device-local book_source_check_states table. The app now stores this metadata in LegadoBookSourceCheckStateEntity, whose foreign key targets the existing LegadoBookSourceEntity projection row. This does not register upstream BookSource as a Room entity and does not create a second owner for book_sources. Database version is 2 with an explicit 1→2 table-creation migration. The pure BookSourceCheckState model remains separate from the persistence projection. BookSourcePart.getBookSource() still requires the real runtime BookSource plus a lossless projection/raw-JSON mapper and is not closed by this table migration.


## BookSourcePart Room view (record 1375)

The pinned BookSourcePart is now represented as a Room DatabaseView over book_sources plus book_source_check_states. Room version 3 creates this view through the explicit 2→3 migration; the view is not a table owner, and LegadoBookSourceEntity remains the only owner of book_sources. The pure view model includes the pinned projection fields and grouping operations. Resolving a part to a real BookSource remains blocked on the actual BookSource runtime class and a lossless raw-JSON mapper; no projection DTO is exposed as a substitute.

## Book/BookChapter persistence reconciliation (record 1388)

The existing LegadoRoomEntityMapper and LegadoCoreModelStore already provide complete Book/BookChapter typed projection mapping, atomic typed/raw JSON persistence, identity validation and lossless export. Keep LegadoBookEntity/LegadoBookChapterEntity as the single Room owners. The remaining gap is the real app-runtime Book/BookChapter types/services and their production bridge to this store; do not add duplicate Room entities.


## Replacement-rule DAO host adapter (record 1395)

The app currently persists replacement rules through `FileReplaceRuleCatalog` (AtomicFile JSON) and selects scope matches through `LegadoReplaceRuleSelector`; the pinned upstream `ReplaceRule` model exists but is not registered as a second Room owner. Record 1395 adds a synchronous DAO-shaped adapter that maps catalog records to that existing model, delegates title/content scope selection to the existing selector, and maps enable updates back to the same catalog. It is not yet wired into the future `appDb` facade. This deliberately avoids creating a duplicate Room `replace_rules` table.


## JS request-header parser helper (record 1396)

The pinned `parseJsRequestHeaders` helper is an internal package-level contract in `io.legado.app.help`, not one of the public JsExtensions JavaScript methods. It accepts null, a Map, or a JSON string; stringifies non-null names/values; and rejects malformed JSON, unsupported types, and null entries. The app Rhino bridge now delegates its Map/JSON path to this shared helper while retaining its Rhino `Scriptable` conversion before delegation. This closes only the parser helper, not the AnalyzeUrl/JsExtensions runtime dependency graph.


## SVG media utility dependency (record 1397)

The pinned `SvgUtils` utility is now in app runtime with the exact `com.caverock:androidsvg-aar:1.4` dependency. Its existing upstream bounds on SVG text size, bitmap dimensions and total pixels are retained; the sizing contract has JVM regression source. This only closes the SVG helper leaf used by BookHelp. It does not migrate ImageUtils, BookHelp, local-book readers, Book/BookChapter or their service cycle.


## Native archive reader utility (record 1398)

The pinned `LibArchiveUtils` now uses the existing `me.zhanghai.android.libarchive:library:1.1.6` dependency. Extraction continues to route every entry through the already-migrated `ArchivePathUtils.prepareArchiveEntryFile` canonical containment guard. Android regression source covers entry reads/listing, safe extraction and parent-directory traversal rejection. The higher-level `ArchiveUtils` facade remains open because it depends on the unported `FileDoc` storage abstraction.


## Splitties host dependencies (record 1399)

The app sources already reference `splitties.init.appCtx`; the FileDoc/SAF upstream path also uses `splitties.systemservices.downloadManager`. The app module now declares the pinned upstream Splitties 3.0.0 `splitties-appctx` and `splitties-systemservices` artifacts directly rather than relying on an undeclared/transitive classpath. Android instrumentation source checks application-context and DownloadManager resolution. FileDoc/UriExtensions behavior is still not migrated.


## FileDoc and archive file-access host (record 1400)

The app runtime now has the pinned `FileDocExtensions`, `DocumentUtils`, `RealPathUtil` and `ArchiveUtils` plus the core `Uri` stream/byte/PFD/request-body operations needed by local files, SAF documents and archives. The host adds `Context.checkSelfUriPermission` to preserve the pinned `Uri.canRead` behavior. The Activity/Fragment `Uri.readUri` picker overloads and their permission-rationale UI were intentionally not included in this core file-access slice; they remain an explicit open UI integration, not a claimed migration. This does not yet connect FileDoc into BookHelp/local-book reading or close Book/BookChapter runtime services.


## appDb replacement-rule DAO host facade (record 1401)

The pinned `ContentProcessor` and `BookChapter` code calls `appDb.replaceRuleDao.findEnabledByTitleScope`, `findEnabledByContentScope`, and `enable`. Record 1401 adds the fixed-package process singleton `io.legado.app.data.appDb` facade and connects those calls to the existing `FileBackedReplaceRuleDao`, which in turn uses the single AtomicFile-backed replacement-rule catalog. No second Room `replace_rules` table is introduced. The facade currently exposes only this real DAO; Book and BookChapter DAO properties remain open until their actual upstream runtime types are migrated and wired through the existing lossless Room projection/store.


## Book/BookChapter runtime model first slice (record 1411)

The pinned-package app runtime now contains the Book and BookChapter data classes with their persisted constructor fields/defaults, Parcelable behavior, identity equality, variable-map contracts, and Book.ReadConfig/audio-skip behavior. Their original Room annotations are retained for model parity but neither class is registered in the database; LegadoBookEntity and LegadoBookChapterEntity remain the sole table owners.

The explicit runtime mapper converts every persisted Book/BookChapter field to and from the existing LegadoUpstreamBook/LegadoBookChapter projection contracts, including the complete nested ReadConfig/ParagraphAnchor fields. Unknown JSON remains in the raw companion rows. The new BookChapter DAO host adapter delegates synchronous update to the existing transaction that validates and atomically merges typed/raw chapter state.

This does not claim full model/service closure. Book save/delete/migrate/read-history and BookDao, BookChapter display-title replacement/absolute URL, SearchBook, BookHelp/ContentProcessor, and the remaining reader/source dependencies remain open. JVM mapper and Android update integration regression sources were added but not executed. No Gradle/build/CI/APK/server action.


## SearchBook and BookChapter URL runtime slice (record 1413)

The app runtime now contains the pinned SearchBook constructor model and behavior, including the complete persisted field set, BaseBook variables, origins aggregation, equality/order, and conversion to Book. Book.toSearchBook() is restored. SearchBook is deliberately not registered as a second Room entity; SearchBook ↔ LegadoSearchBook mappers bridge the existing projection/raw extension owner.

BookChapter.getAbsoluteURL() now uses the pinned option delimiter Pattern and existing NetworkUtils base-relative resolution, retaining the original URL-option suffix after the resolved URL. The delimiter is a single shared leaf for the future full AnalyzeUrl companion API.

The mapper and absolute-URL JVM regression source was added but not executed. Timed regex/JavaScript replacement for BookChapter.getDisplayTitle(), Book save/delete/migrate/read-history, BookDao, BookHelp/ContentProcessor and the full ReadBook owner remain open.


## SearchBook/Book conversion regression correction (record 1414)

The SearchBook conversion regression now covers both SearchBook.toBook() and Book.toSearchBook(), including the transient infoHtml/tocHtml transfer. The BookChapter absolute-URL fixture uses a Kotlin raw string so its embedded JSON option suffix is represented literally and the test source remains syntactically valid.

No test was executed. This is a regression-source correction only; BookChapter timed replacement/display and the remaining Book DAO/lifecycle service dependencies remain open.


## Absolute-URL regression literal correction (record 1415)

The test fixture now stores the option suffix as a valid Kotlin triple-quoted string with the JSON quotes preserved. The prior correction attempt did not match the doubled-quote line in the file; this update replaces the full source lines and checks that the malformed literal is absent. No test execution occurred.


## BookChapter display-title replacement closure (record 1416)

BookChapter.getDisplayTitle() is now wired through the existing deadline-aware LegadoLiteralReplacement and RhinoLegadoJsReplacementEvaluator. The host maps each supplied ReplaceRule in caller order, preserves the optional null ReplaceBook binding, applies Chinese conversion only when requested, keeps the previous title when a replacement is blank, disables timed-out rules through the existing appDb replacement-rule owner, and preserves cancellation/error handling.

The replacement engine now uses the pinned quoteReplacementJs semantics: escape backslashes only so dollar capture references remain active. Tests cover caller-facing title replacement, null-book @js context, and matcher quoting. Test sources remain unexecuted.


## Replacement quote helper and nullable JS context correction (record 1417)

The existing LegadoLiteralReplacement now invokes the pinned quoteReplacementJs helper rather than Java Matcher.quoteReplacement. This preserves the upstream behavior of escaping backslashes only while allowing dollar capture references to remain active. The integration test now accesses the nullable JS book binding safely. The BookChapter comment was updated to reflect that title replacement and URL resolution are now connected.


## Synchronous Book DAO/store bridge (record 1418)

The appDb facade now exposes a pinned Book DAO host for has/get/insert/update/delete. Book.save() follows the pinned has→update/insert branch. All methods use synchronous Room DAO methods inside runInTransaction; no runBlocking bridge is introduced.

The store validates the complete Book typed/raw identity set before lookup/list, merges known edits into the previous raw JSON while retaining unknown fields, preserves local ReadConfig and custom cover values during source refresh, and validates chapter typed/raw snapshots before destructive name/author REPLACE or Book deletion. Same-URL updates use @Update so existing TOC rows are not cascaded away.

Android instrumentation source covers insert/update and unknown-field preservation but has not been run. Book.delete() still requires the real ReadBook/read-history snapshot owner; Book.migrateTo() still requires BookHelp/ContentProcessor and atomic TOC migration.


## Kotlin string-template correction in Book host paths (record 1419)

The new synchronous Book store and BookChapter.getDisplayTitle() error messages now use real Kotlin string interpolation. The source previously retained an escape backslash from JavaScript template construction and would have printed literal template markers. The nullable JS-book regression's final assertion now uses a safe nullable access. The appDb facade comments and singleton regression include the Book DAO host.


## ReadRecord persistence owner foundation (record 1420)

ReadRecord now has its pinned runtime data model, display metadata helpers and combined-author codec. LegadoReadRecordEntity and its DAO were added to the existing LegadoCoreDatabase with a version 3→4 migration; no second Room database or runtime entity registration was added. The readRecord row stores raw JSON alongside typed fields and validates typed/raw parity on reads. Synchronous read/insert/update/delete/unknown-author store operations preserve unknown JSON fields.

This record establishes persistence only. The appDb facade, Book snapshot-before-delete behavior and integration test are the next closure item. ReadRecord.saveWithCover/read-time aggregation and persistent cover caching remain open.


## ReadRecord DAO and Book deletion snapshot bridge (record 1421)

LegadoReadRecordEntity is now registered in the single LegadoCoreDatabase. The 3→4 migration creates the exact table and indexes without escaped SQL identifiers. The appDb facade exposes a process-singleton ReadRecord DAO adapter, and BookChapterDao.getChapter(bookUrl,index) is backed by the existing typed/raw chapter store.

Book.saveReadRecordSnapshot() atomically updates an existing device/book/author ReadRecord with the latest chapter index, rendered title, position and display cover. Book.delete() performs that snapshot before the validated Book/TOC FK cascade; it does not fabricate a history row when none exists.

Android instrumentation source covers the snapshot-before-cascade behavior and singleton wiring, but has not been run. ReadRecord.saveWithCover/read-time aggregation/persistent cover caching and the full ReadRecordDao metadata/query API remain open.


## ReadRecord typed/raw write and delete guard (record 1422)

ReadRecord insert/update/delete now validates an existing typed row against its raw JSON before mutation. This prevents a write or delete from silently discarding an unknown-field extension or proceeding over a mismatched snapshot. The instrumentation regression seeds an unknown future field, updates a typed field and verifies the extension remains intact.

Book.delete() currently snapshots existing history before deleting Book/TOC rows. Clearing an active ReadBook state remains open until the real ReadBook lifecycle owner is migrated. ReadRecord.saveWithCover, read-time aggregation, persistent cover caching and the complete ReadRecordDao metadata/query API remain open.


## ReadRecord elapsed-time and durable cover closure (record 1423)

The app runtime now implements the pinned ReadRecord.saveWithCover() path. It refreshes the chapter display title, resolves unknown-author history for elapsed sessions, adds the non-negative elapsed interval to the stored duration, preserves a newer stored snapshot, merges display metadata, and writes within the appDb transaction host.

ReadRecordCoverCache reuses the app's source-aware SourceCoverModel and ReadingEngine fetch path rather than introducing a separate HTTP client. It validates decoded image data through Glide, installs persistent copies atomically under the app external-files directory, retains local covers before bookshelf deletion, conditionally updates only the unchanged source URL through the typed/raw-validated store, and prunes unreferenced files.

Book.saveReadRecordSnapshot() now refreshes title and local cover retention inside the history transaction, then queues remote cover persistence after commit. Instrumentation source covers elapsed-time accumulation with unknown JSON preservation and local-cover retention; neither has been executed. Full ReadRecordDao grouped/search/metadata APIs and active ReadBook detachment remain open.


## ReadRecord DAO query and display-metadata closure (record 1424)

The appDb ReadRecord adapter now exposes the pinned grouped history summary, total duration, search, per-device duration, metadata lookup/edit time, display-name lookup, rename, legacy combined-author removal, clear and delete-by-display APIs. ReadRecordBook and ReadRecordShow runtime models were added. The Room observation flow validates every typed/raw pair before emitting mapped runtime records.

Bulk insert groups device records by physical identity, selects the newest display metadata, preserves unknown raw JSON on each write, and propagates metadata across matching device rows. Grouped summaries aggregate duration and select the latest snapshot with the pinned tie-break ordering. Bulk deletes validate all affected rows before removing any row.

Instrumentation source covers cross-device aggregation and metadata rename; tests remain unexecuted. Active ReadBook detachment and Book.migrateTo() remain open.


## Book.migrateTo chapter-matching closure (record 1426)

BookChapterMigration reproduces the pinned BookHelp.getDurChapter() chapter-number parsing, title normalization, JaccardSimilarity threshold/tie-break, bounded search window, optional whole-list number search and fallback behavior. The exact upstream Apache Commons Text 1.13.1 dependency is now declared.

Book.migrateTo() restores progress mapping to the replacement TOC, target-book title replacement using the old Book's replacement context, and transfer of read time, group/order, cover overrides, intro/tag, update flag and ReadConfig. The title rules are read from the same existing replace-rule owner used by ContentProcessor; no duplicate replacement catalog or placeholder ContentProcessor was introduced.

JVM and Android regression sources were added but not executed. The next open dependency is the synchronous atomic Book/TOC replacement host and the complete BookChapter TOC DAO; active ReadBook detachment remains pending the real ReadBook owner.


## Atomic Book and TOC replacement host (record 1427)

The synchronous appDb host now replaces a Book and its complete TOC in one Room transaction. Before any REPLACE/FK cascade it validates the target, previous and same-name/author Book snapshots and every affected Chapter/raw pair. It carries forward local Book settings and unknown Book fields, merges Chapter unknown fields by exact (url, bookUrl) identity and then URL fallback, and writes the new Book, Chapter projections and raw extensions atomically.

The BookChapter DAO host now provides list/range/title/index lookup, SQL-LIKE search, count, insertion with Room-like index/URL replacement, transactional vararg updates, resource/content metadata updates, word-count updates and delete-by-book. All writes route through the single LegadoCoreDatabase/LegadoCoreRoomStore owner.

Android instrumentation source covers replacement across Book URLs and future unknown Book/Chapter fields; tests remain unexecuted.


## ContentHelp and BookContent migration (record 1428)

The complete pinned ContentHelp.reSegment algorithm and BookContent result model have been added to the app runtime. The paragraph reconstruction path retains the pinned quote/dialogue tracking, repeated quoted-term dictionary, quote correction, sentence split heuristics and randomized long-paragraph split behavior. No substitute simplified paragraph formatter was introduced.

JVM tests cover repeated chapter-heading removal, preservation of text across source paragraphs and BookContent newline rendering. Test sources remain unexecuted. The next open content dependency is ContentProcessor's same-title file cache and replacement-rule lifecycle.


## ContentProcessor runtime closure (record 1429)

ContentProcessor now reproduces the pinned content pipeline: processor reuse per (bookName, origin), title/content rule cache refresh, same-title removal with original-title then replaced-title matching, optional ContentHelp re-segmentation, Chinese conversion, special HTML placeholder protection, ordered scoped content replacements, timed-rule disable, effective-rule tracking, title reinsertion and API 26–27 NBSP handling.

Regex and @js rules reuse the existing LegadoLiteralReplacement deadline matcher and RhinoLegadoJsReplacementEvaluator. Each rule is evaluated in caller order so timeout/error behavior and effective-rule accounting remain per-rule. BookContentProcessorFiles stores .nr marker files in a dedicated per-book files directory; it is not the parsed/offline FileChapterContentCache.

Badcat hardening deliberately differs from the pinned upstream timeout catch: a timed-out rule is still disabled, but the last successfully produced chapter text is retained. The upstream implementation writes the rule name and stack trace into `mContent`, which corrupts the chapter body; the local runtime now logs the timeout instead. Regression source covers content preservation and one-time rule disable; NOT RUN.

JVM tests cover paragraph title metrics, same-title matching, literal content replacement and marker persistence; tests remain unexecuted. Remaining BookHelp file/image services and ReadBook lifecycle integration are still open.


## BookHelp content cache and save-fence slice (record 1431)

BookHelp now owns the remote per-book chapter content cache in externalFiles/book_cache. It provides cache-folder listing/migration, has/get/save/delete content operations, atomic file replacement, same-title marker persistence and per-(bookUrl,chapterIndex) save tokens. ContentSaveFence rejects stale writes after chapter deletion, manual replacement or cache-folder migration. ContentProcessor reads and writes the same BookHelp marker directory.

Android instrumentation source covers content cache round-trip, late-write rejection, cache-folder migration and marker state. Tests remain unexecuted. Local TXT/EPUB reading, image/resource acquisition and commit, and invalid-cache cleanup remain open.


## ContentSaveFence first-write state correction (record 1432)

The first successful write materializes ContentSaveState even when the key was previously absent. This lets later per-book cache migration or global cache clearing find and invalidate keys that have already reached a successful write. At this stage, however, request-start tokens for chapters not yet written were still not registered; record 411 closes that separate pre-first-write gap. The Android instrumentation regression source remains unexecuted.


## Request-start token registration and atomic cache invalidation (record 411)

`ContentSaveFence.register()` now creates the chapter fence when a single-chapter or batch request captures its start token, so deleting/replacing/clearing before the first write still advances the version and rejects the late callback. Read-only cache lookup snapshots the current state without registering a key, avoiding phantom registrations. Global/per-book cache deletion and cache-folder migration hold the same exclusive fence across both version invalidation and the filesystem mutation, preventing a new request from registering between those operations. The source-aware `BookHelp.saveContent(BookSource,...)` overload now emits the pinned `EventBus.SAVE_CONTENT` event only after an accepted write. Regression sources cover pre-write invalidation, exclusive registration ordering, read-only misses and event publication; they remain unexecuted.


## Local TXT chapter content reader (record 1433)

LocalTextBookReader resolves file and content URIs, seeks to the exact BookChapter.start/end byte range, decodes using Book.charset and normalizes leading whitespace/padding. BookHelp.getContent falls back to this reader for local TXT books when the per-book cached file is absent. Local TXT hasContent/getChapterFiles behavior is separated from remote chapter cache files.

Android instrumentation source covers a temporary TXT file, byte offsets and UTF-8 content extraction; tests remain unexecuted. EPUB/UMD/PDF/MOBI readers, image/resource services and invalid-cache cleanup remain open.


## Local TXT type-mask and test-context correction (record 1434)

The local TXT check now explicitly evaluates `(book.type and BookType.text) > 0`. The Android instrumentation fixture uses the application context's cache directory rather than an undefined test context variable. No test execution occurred.


## Local TXT instrumentation fixture correction (record 1436)

The pinned Book.isLocalTxt predicate requires a local book whose originName ends in .txt. The earlier instrumentation fixture supplied the local origin/type and file URI but omitted originName, so it did not actually exercise the fallback. Record 1436 sets originName to the temporary file name and asserts both direct and ContentSaveToken BookHelp.getContent overloads return the stored byte range. Tests remain unexecuted.


## Local Book URI resolution and file-type dispatch (record 1437)

AppConfig now exposes the pinned defaultBookTreeUri and importBookPath preferences. Book local-file extensions identify TXT/UMD/PDF/MOBI/archive files, and Book.getLocalUri() resolves the stored URI/path first, then searches the configured SAF book tree and import directory by originName with the pinned bounded FileDoc traversal. Resolved URIs are cached by bookUrl only in runtime memory; removeLocalUriCache() invalidates that cache without rewriting persistent Book identity.

LocalTextBookReader now uses Book.getLocalUri(), so TXT byte-range reads share the same direct-file/SAF relocation resolver. Android instrumentation source covers direct path caching, stale-path recovery from both configured roots, file-type predicates, and BookHelp reader integration. Tests remain unexecuted. EPUB parser/BookHelp PFD+ZipFile, UMD/PDF/MOBI readers, image/resource services and invalid-cache cleanup remain open.


## BatchContentContext typed bridge correction (record 1662)

The real app-side `io.legado.app.model.BatchContentContext` already exists and is used by `AnalyzeRule`, `BookContent` and `JsSourceEngine`. Record 1662 removes the stale `Any?` erasure from the separate Rhino host-capability/login-context bridge: `currentBatchContext()`, the login bridge's stored/provider context and `RhinoSafeSourceJavaExtensions.getBatchContext()` now all expose `BatchContentContext?`. The public `cacheContent(chapter: Any?, content: String)` parameter remains `Any?` by design because the pinned JS ABI accepts a wrapped chapter object or URL string. This does not complete the full BaseSource/JsExtensions dependency closure, change the root source/sourceApi identity, or connect a production batch owner to this Rhino host. Batch save/cache execution remains Phase 5.


## 1663 — NativeBaseSource property-access wrapper

The pinned `NativeBaseSource` wrapper is now present in its original package and registered for the runtime's `RhinoSafeSourceJavaExtensions` object through `RhinoWrapFactory`. It preserves the upstream JavaScript property contract: generated `setX` methods for ordinary source properties are hidden; `put` accepts only the special `variable` property; getters remain available. This is a compatibility wrapper around the current bridge, not proof that `java`/`source`/`sourceApi` are already the same concrete upstream `BaseSource` instance. A focused Rhino regression source was added but not executed. Full BaseSource/JsExtensions ABI and concrete object identity remain open.


## Retained BaseSource object identity (record 1664)

The active Rhino runtime now materializes the real pinned `io.legado.app.data.entities.BookSource` from the source descriptor's retained raw JSON, validates the pinned source key, and caches that model in the source-scoped login/context bridge until the raw snapshot changes or `clearSourceState` removes the bridge. Root and nested source scopes bind `source` and `sourceApi` to the same context-bound `BaseSource` instance; `RhinoSafeSourceJavaExtensions.getSource()` returns that same instance. Missing raw JSON is fail-closed for source/sourceApi rather than converted into a reduced DTO.

The named `SourceNavigationBoundBaseSource` proxy returns itself from `getSource()` and carries the current navigation policy/context. NativeBaseSource wrapping is registered for both the concrete BookSource and this proxy. This closes only source/sourceApi/getSource identity. The custom `java` helper still is not the complete pinned `JsExtensions` ABI, and the pure-JS `JsSourceEngine` java-object lifecycle remains open. Regression sources are present but NOT EXECUTED; no build or runtime verification is claimed.


## Typed BatchContentContext on the retained BaseSource view (record 1665)

The source-scoped BaseSource proxy now delegates `getBatchContext()` to the existing typed provider supplied by `RhinoSourceLoginExtensions`. The provider remains the host capability callback and can legitimately return null; this change does not create a production batch owner or complete Phase 5 cache/save semantics. Ordinary WebView use without a suppression marker and without a batch provider still returns the original BaseSource unchanged. Rhino runtime scopes retain one BaseSource view across `source`, `sourceApi`, and `java.getSource()`, including its navigation context and typed batch context.


## Pinned java object binding (record 1666)

Ordinary source execution now exposes the same context-bound BaseSource view as `java`, `source`, and `sourceApi`. Pure-JS execution exposes a pinned `JsSourceEngine` as `java`, configured with that same BaseSource view and the existing typed BatchContentContext provider; `source` and `sourceApi` share the view and `JsSourceEngine.getSource()` returns it. The engine's optional provider preserves the per-call batch context before falling back to the host capability provider. The custom Rhino helper bridge remains internal/fallback for descriptors without retained raw JSON. Cookie/cache global bindings remain a separate, unfinished lifecycle seam. No runtime verification is claimed.


## CookieStore and CacheManager global bindings (record 1667)

The Rhino root, nested AnalyzeUrl, and BaseSource-login scopes now bind the process-global pinned `CacheManager` object after the runtime installs its app-owned backend. When the app factory has installed the stable `SharedPreferencesSourceCookieJar`, scopes bind the process-global pinned `CookieStore`; direct runtime construction without an installed global backend retains the explicit `RhinoSourceCookieExtensions` fallback. The cache backend remains app-global and serialized; the cookie backend remains the single factory-owned domain-scoped jar. This restores the upstream JS global object identity without adding another persistence owner. Regression source is present but NOT EXECUTED.


## Cross-runtime source shared-global cleanup (record 1668)

`clearSourceState(sourceId)` now derives the pinned `io.legado.app.data.entities.BookSource` identity and source-key hash directly when calling `ScriptBindings.removeSharedGlobalStatesBySource`. It no longer depends on a runtime-instance-local identity map, because the shared scope and shared-global generation registries are process-global. The existing source mutex remains process-wide. A cross-runtime regression source covers runtime A creating a global and runtime B invalidating it; this test has NOT been executed.


## CryptoScope owner identity (record 1669)

The no-jsLib shared-scope selection now occurs after the source session resolves its retained upstream `io.legado.app.data.entities.BookSource`. The CryptoScope cache is identity-keyed by owner and thread in pinned upstream `SharedJsScope`; using the app transport DTO could therefore create distinct CryptoJS scopes for separate DTO snapshots of the same source. The runtime now passes the retained pinned model as owner, falling back only when no pinned model exists. Each evaluation still gets a fresh child scope. A selector-level regression source covers reuse across transport snapshots; it has NOT been executed.


## 305 — SourceHelp RSS source-service update (2026-12-21)

- The pinned RSS DAO owner already existed in the single Room database. SourceHelp now uses that owner for untyped/type-specific RSS lookup, 18+ filtered insertion, enable, and transactional source/article deletion. Deletion invalidates the RssSource shared JS scope and source-variable state. No second RSS catalog was created.
- The older 1487 snapshot's statement that RSS mutations were unsupported is historical and superseded by this record. Video remains a Media3 adapter; full pinned VideoPlayService overlay/notification/selection parity remains separate. Active ReadBook/AudioPlay/ReadManga context identity remains open.
- Regression source added; NOT RUN.


## 306 — SourceHelp RSS helper and verification lifecycle source cleanup (2026-12-21)

- RSS deletion tests now invoke the internal helper through the owning SourceHelp object; CacheManager invalidation uses an explicit callback lambda. Removed stale SourceVerificationActivity documentation/import from the lifecycle owner and added a regression assertion.
- Tests and compilation remain unexecuted.

## 307 — Source-bound java.ajax batch host and pinned binding lifecycle (2026-12-21)

- The runtime already attached a nested batch callback to the source-bound BaseSource view, but `RhinoSafeSourceJavaExtensions.ajaxAll/ajaxTestAll` did not dispatch through that host. They instead used the simplified direct HTTP callback, so the Java helper path bypassed the AnalyzeUrl nested host semantics.
- `RhinoSourceLoginExtensions.getPinnedSourceForRuntime()` now stores the runtime Jsoup/single/batch callbacks and the resulting wrapper as the active pinned source. Navigation-context and raw-source-model refreshes rebuild the wrapper with those callbacks instead of silently dropping them.
- `RhinoSafeSourceJavaExtensions` now dispatches batch calls through the source-bound host only when installed; the existing non-opt-in fallback remains and production `sourceAjaxHostCall` stays disabled pending all PoC-3 gates.
- Batch URL/body JS is pumped back to the calling Rhino thread and active Context while IO transports remain concurrent; the batch bridge strips only the ContinuationInterceptor from the inherited navigation context so runBlocking cannot migrate the Rhino owner loop to another dispatcher.
- Regression source covers Java ajaxAll/ajaxTestAll dispatch, ordering, skipRateLimit, test timeout, source identity and callback retention across source/navigation refresh. Tests/compile remain unexecuted.


## 308 — Restore pinned java.openUrl online-import dispatch (2026-12-21)

- The pinned JsExtensions.openUrl sends lowercase legado:// and yuedu:// URIs directly to OnLineImportActivity with the URI as Intent.data. The migrated host previously routed every URL through SourceOpenUrlConfirmActivity, which prevented source scripts from reaching existing RSS/theme/bookshelf/read-config import paths.
- The production SharedPreferencesRhinoSourceHostCapabilities.openUrl now uses the exact case-sensitive startsWith scheme policy and launches the existing OnLineImportActivity for those URIs. All other external URLs retain the confirmation activity and MIME type forwarding.
- Added policy and host-to-importer source contract regressions. Tests/compile NOT RUN.
- Category boundary: openVideoPlayer bridge API belongs to third-category item 3; the actual video overlay/GSY/episode rule surface belongs to fifth-category PPRule and is not a third-category blocker.


## 309 — Restore source-aware java.openUrl confirmation and source-management lifecycle (2026-12-21)

- Pinned JsExtensions.openUrl passes sourceOrigin/sourceName/sourceType to OpenUrlConfirmActivity. The migrated bridge previously discarded these fields, so the local confirmation UI could not show the source or expose the pinned disable/delete actions.
- Added a source-aware host overload carrying source ID/raw JSON/navigation context; SharedPreferencesRhinoSourceHostCapabilities resolves the pinned source name/type and forwards the metadata. SourceOpenUrlConfirmActivity now reads both local and pinned extra names, displays the source name, and calls the existing SourceHelp.enableSource/deleteSource for source actions on a worker thread.
- Corrected URI case handling: only exact lowercase legado:// and yuedu:// prefixes take the import route; uppercase variants retain the pinned ordinary external-link path.
- Added bridge context forwarding and host/activity/source-management contract regressions. Tests/compile NOT RUN.


## 310 — Route java.cacheContent to the active BatchContentContext (2026-12-21)

- Pinned JsExtensions.cacheContent unwraps the JS chapter identifier and calls the current BatchContentContext.saveContent directly. The local helper previously discarded its typed context and delegated to a host capability whose production implementation did not exist; that would fail even when a context was supplied.
- RhinoSafeSourceJavaExtensions now calls the active typed context's saveContent directly. The unsupported host capability stub was removed; calls outside a batch remain fail-closed.
- The runtime regression now uses a real BatchContentContext and asserts the bridge reaches chapter resolution instead of a fake host callback. Actual batch owner/context injection into this runtime remains Phase 5 and is not claimed complete.
- Tests/compile NOT RUN.


## 311 — Make source URL confirmation activity internal-only (2026-12-21)

- The source-aware confirmation UI accepts sourceOrigin/sourceType and can disable/delete the corresponding source. Leaving this Activity exported with an external legado/yuedu VIEW filter would allow another app to forge those extras and invoke source-management actions.
- SourceOpenUrlConfirmActivity is now non-exported and its duplicate deep-link filter is removed. The exported OnLineImportActivity remains the sole legado/yuedu VIEW handler; the internal host explicitly launches the confirmation Activity for ordinary external URLs.
- Added a manifest/host source contract regression. Manifest merge, tests and compilation NOT RUN.


## 312 — Connect BookSource deletion to all live Rhino runtime state owners (2026-12-21)

- `RhinoSourceScriptRuntime.clearSourceState` already cleared per-source bridges, key/value state, source-private file cache and login-session state, but no production call site invoked it. `SourceHelp.deleteBookSourceKeys` previously invalidated SharedJsScope/AppCacheManager only, leaving long-lived runtime instances able to retain deleted-source state.
- Added a weak-reference `RhinoSourceRuntimeRegistry`; each runtime registers at construction. The actual BookSource deletion path now invokes cleanup on every live runtime. Cleanup continues across runtime/source-key failures and still clears AppCacheManager variables before propagating aggregated errors.
- Added cross-runtime persistent-state invalidation and SourceHelp call-site contract regressions. RSS source deletion remains on its separate RssSource lifecycle path. Tests/compile NOT RUN.


## Third-category record 313 — frozen Java helper ABI return-type correction

- The runtime bridge now returns the real pinned `io.legado.app.data.entities.BaseSource` from `RhinoSafeSourceJavaExtensions.getSource()`; both the Java bridge and source-session bridge expose the typed `io.legado.app.model.BatchContentContext` from `getBatchContext()`.
- The frozen reflection manifest had retained the previous bridge-self / `Object` return descriptors after the source migration. This is a deterministic contract mismatch against `LegadoJavaHelperAbiInventoryTest`, not a production behavior change.
- Record 313 updates only those three JVM descriptors. ABI test, compile and CI remain NOT RUN.


## Third-category records 314–315 — BookSource deletion lifecycle closure

- The earlier record 312 established the `SourceHelp.deleteBookSourceKeys` → weak live-runtime registry invalidation path. A later call-site audit found the temporary `SourceCatalogActivity` delete button still called the Room catalog directly; record 314 routes that actual UI action through `SourceHelp.deleteBookSource`, so it now shares the same cleanup owner.
- Record 315 closes the no-live-runtime case: `SourceHelp` clears the durable `SharedPreferencesSourceLoginSessionStore` directly for every successfully removed source key, then clears any still-live runtime instances. Runtime registry cleanup is therefore not the sole owner of durable credential invalidation.
- The UI keeps the pinned domain-global CookieStore bucket intact; deletion removes source-owned login/session/script state, not shared-domain cookies, favorites or reading progress. Source and contract regression were added; tests/compile/CI NOT RUN.


## Third-category record 316 — durable JS key/value cleanup

- BookSource deletion now clears the sourceId-partitioned `SharedPreferencesSourceScriptKeyValueStore` directly from `SourceHelp`, so persisted `java.getString/putString` values do not survive merely because their original Rhino runtime has already been collected.
- This is separate from live-runtime registry cleanup. Shared ACache and app external-cache files remain untouched because their current owners are global/app-cache scoped, not sourceId-owned.
- Source contract regression added; tests/compile/CI NOT RUN.


## Third-category record 317 — source browser/verification/font host audit correction

- The old BaseActivity host comment is corrected: captcha uses VerificationCodeActivity, browser verification uses WebViewActivity, and the in-app browser uses BottomWebViewDialog while a BaseActivity/AppCompatActivity host is resumed.
- The current service-contract matrix now distinguishes these connected generic host paths from the still-gated nested AnalyzeUrl URL-option JS/WebView path. QueryTTF uses the pinned QueryTTF model/cache, and the source-aware single-URL Media3 player entry is connected; complete VideoPlayService overlay/notification/playlist/GSY parity remains in fifth-category PPRule.
- The pinned BaseSource.getShareScope() extension and BookSource identity are present in the current source binding; the remaining PoC-3 blocker is nested URL-option execution/gate evidence, not absence of those APIs. Static review only; tests/compile/CI NOT RUN.


## Batch execution owner and persistence path (third-category item 5, record 410)

The earlier record 1662/1665/1666 notes describe the typed Rhino ABI boundary before a production batch owner was connected. Current main now exposes the batch operation through `ReadingEngine.batchChapterContent()`, `SourceReadingEngine`, and `SourceChapterContentService.loadBatch()`; the production `LegadoBookContentProcessor.processBatch()` resolves the persisted Book/BookChapter and materializes the pinned BookSource. It dispatches both ordinary and pure-JS sources through pinned `WebBook.getContentBatchAwait()`, chunks by the pinned `contentBatchSize()`, and returns only chapters not persisted by `java.cacheContent`.

Pure-JS `config.maxBatchSize` is reconstructed with the pinned `JsSourceConfig` extractor; it cannot be inferred by decoding the raw exported BookSource JSON alone. Each pinned batch context captures request-start `ContentSaveToken` values and writes through the existing `BookHelp` fence, preserving one durable content-cache owner. Cancellation checks and source-rate reservation are inside the batch-context `try/finally` for both ordinary and JS entrypoints.

The per-call AnalyzeRule/JsSourceEngine owner creates and retires its batch context directly. A nullable `RhinoSourceHostCapabilities.currentBatchContext()` outside a batch remains expected and is not the production batch owner. Regression sources were added for engine delegation, invalid chapter groups, token-fenced persistence and late callbacks; they have not been executed. This is source-level implementation, not validation or full item-5 acceptance.


## Request-token lease identity binding (third-category record 420)

The local `ContentSaveFence` now issues and tracks the exact `ContentSaveToken` instance for each request lease. Token release, currentness checks and token-aware writes require identity membership in that fence; reconstructing a token with the same key/version cannot decrement another request's active lease or write through it. Concurrent same-key leases remain independently tracked. Regression source was added, but tests/compile/first-layer validation have not run. This is a local lifecycle ownership guard and does not change pinned upstream chapter-content or cache-file semantics.


## Cross-fence lease release and read-through cache write ownership (third-category record 423)

The local `ContentSaveFence.release(token)` now checks identity membership before changing the token's released flag, so a foreign fence cannot revoke an active lease owned elsewhere. `BookHelp.readContent()` passes through the original request token when one exists. Tokenless EPUB/read-through maintenance writes use a distinct fence method that refuses to publish while any request lease for that chapter is active; the underlying key/version writer is private. This closes the remaining production key/version bypass identified after record 420 while preserving pinned upstream EPUB repair/local materialization behavior. Regression source covers foreign-fence release, reconstructed-token state, and maintenance-write lease gating; NOT RUN.


## Batch token factory/releaser ownership alignment (third-category record 424)

`BatchContentContext` now accepts a token releaser paired with its token factory. Production defaults to `BookHelp::releaseContentSaveToken`, and both normal close and partial-acquisition rollback use the same injected owner. Tests that construct synthetic tokens supply a matching test releaser rather than asking the production BookHelp fence to release foreign tokens. This preserves the record-423 strict fence-identity rule and fixes the test seam without changing production lease semantics. Regression source updated; NOT RUN.


## Batch callback BookChapter book identity (third-category record 425)

JsExtensions.cacheContent() unwraps Rhino wrappers and forwards a chapter object to BatchContentContext. The batch resolver previously rebound any BookChapter whose index matched an entry in the active batch, without checking its owning bookUrl. Because chapter indices are unique only within a book, a stale or foreign-book object could be accepted and its body written to the current book's chapter slot. The resolver now requires both the incoming object's bookUrl and the selected batch chapter's bookUrl to equal the active Book.bookUrl, then matches by index. It deliberately does not require URL equality, preserving the established same-book index identity across TOC URL refreshes. Regression sources cover foreign-book rejection and same-book URL-refresh acceptance; NOT RUN.


## Public WebBook batch entry identity validation (third-category record 426)

SourceChapterContentService and LegadoBookContentProcessor already validate batch book/chapter ownership on the Badcat engine path. The public pinned WebBook.getContentBatchAwait entry itself previously only short-circuited an empty list before dispatching ordinary or JS sources. Direct callers could bypass the service/processor checks and reach BatchContentContext token acquisition with foreign-book, blank-URL, volume or duplicate-index chapter rows. WebBook now enforces nonblank book identity, exact chapter bookUrl ownership, nonblank chapter URL, non-volume rows and unique indexes before either source-type branch. Empty lists remain no-op. Contract regression source added; NOT RUN.


## Batch cache-lease factory ownership validation (third-category record 427)

WebBook now rejects malformed batches at its public dispatch boundary, but ordinary/JS batch helpers and future callers can reach BatchContentContext.withRequestTokens directly. createWithTokens is the final common point before request-start cache leases are acquired. It now rejects a blank Book.bookUrl, any chapter whose bookUrl differs, blank chapter URLs, and volume rows before invoking tokenFactory. Duplicate chapter-index lease deduplication remains unchanged to preserve the established context contract; the public WebBook boundary separately rejects duplicate batch indexes. Regression source asserts a foreign chapter is rejected with zero token-factory invocations; NOT RUN.


## Public batch Book-to-BookSource identity (third-category record 428)

The production LegadoBookContentProcessor already checks that the persisted Book.origin equals the requested source identity. The public WebBook.getContentBatchAwait boundary previously validated only Book/BookChapter ownership and could be called directly with a BookSource unrelated to the supplied Book. It now requires a nonblank BookSource.bookSourceUrl exactly equal to Book.origin before dispatching ordinary or JS batch rules. Empty batches remain no-op. The contract test asserts this guard precedes source-type dispatch; NOT RUN.


## Non-token cache filename snapshot and operation atomicity (third-category record 429)

BookHelp.hasContent/getContent/delContent previously resolved the cache filename via ContentSaveFence.state() before entering the fence critical section used by the actual file operation. A concurrent saveText or title/filename replacement could update the mapping and leave the old file present between that snapshot and the later read/delete, causing stale reads or deletion of the wrong file. ContentSaveFence.withCurrentFileName now resolves the current mapping/fallback and executes the callback under one synchronized transaction. All three non-token call sites use it; delContent's nested replace is reentrant on the same monitor. A concurrency regression source verifies replacement waits for the operation callback; NOT RUN.


## Chapter metadata DAO failure after body commit (third-category record 430)

The body file is committed through AtomicFile and the cache fence before optional Room chapter metadata is updated. The production code already catches metadata exceptions so they do not reverse the committed body result, but there was no dedicated failure-injection regression. BookHelp now routes the ancillary update through an internal replaceable chapterMetadataUpdater whose production default is the same Room DAO call. Android instrumentation injects an exception and asserts saveContent remains successful, the token remains current, and the committed body reads back; NOT RUN.


## Batch lease Book-to-BookSource identity (third-category record 431)

Record 428 added an identity guard at the public pinned WebBook batch dispatch boundary, but BatchContentContext.withRequestTokens/createWithTokens is independently callable and is the actual request-start cache lease acquisition boundary. Its previous guard checked only Book/BookChapter ownership. It now also requires, for non-empty batches, a nonblank BookSource.bookSourceUrl exactly equal to Book.origin before invoking tokenFactory. Empty batches acquire no leases and retain their no-op behavior. Regression source covers mismatched source URL, blank source URL and mismatched Book.origin; NOT RUN.


## Batch saved-state identity (third-category record 432)

BatchContentContext.resolveChapter/saveContent already bind callback chapters to the current Book and batch index, but markSaved/isSaved previously consulted only the integer index. A foreign-book or out-of-batch BookChapter with a colliding index could falsely mark a current chapter saved and remove it from missingChapters. The new belongsToBatch predicate requires matching bookUrl and an index present in this batch; markSaved also ignores late updates after close, and isSaved returns false for non-members. Same-book refreshed URL snapshots remain valid by index. Regression source added; NOT RUN.


## Batch context collection ownership (third-category record 434)

BatchContentContext previously retained caller-provided chapters and saveTokens collections by reference. Its URL lookup map was built once, while later membership/missing-chapter operations read the original chapter list; caller mutation could desynchronize those views. Clearing a caller-owned mutable token map could also prevent close() from releasing leases. The constructor now snapshots both collections. A regression source mutates the original list/map after construction and asserts batch membership/lookup remain stable and close still releases the issued token; NOT RUN.


## Rhino-visible batch chapter collection isolation (third-category record 435)

AnalyzeRule.evalJS() binds BatchContentContext.chapters directly as the script-visible chapters value. A constructor copy alone is insufficient if that same public List remains the internal membership collection: Rhino-wrapped Java List mutators such as clear() can desynchronize URL lookup, chapter membership, missing-chapter fallback and token ownership. The context now retains a private internal chapter-list snapshot and exposes a separate shallow List copy to scripts. BookChapter object references remain shared so upstream metadata mutation semantics are preserved. Regression source added; NOT RUN.


## BookHelp chapter-to-book cache identity (third-category record 436)

BookHelp previously keyed cache operations using the supplied Book.bookUrl and BookChapter.index without consistently checking that the chapter's own bookUrl matched that Book. A foreign chapter with a colliding index could therefore be rebound to the current book's cache for reads, writes, deletion or same-title markers. The shared identity predicate now guards content reads/writes, request-token issuance, cache deletion, manual saves and same-title marker operations. A foreign chapter fails closed before any token lease is registered. Android regression source added; NOT RUN.


## Mutable BookChapter identity exposed to Rhino (third-category record 437)

The script-visible chapters list is structurally detached, but it intentionally contains the same BookChapter objects to preserve mutable upstream metadata semantics. BookChapter.bookUrl and index are mutable; Rhino can therefore alter identity on a shared object. BatchContentContext now records (bookUrl,index) by object identity at construction, resolves callbacks and token ownership against that immutable snapshot, rejects an object whose identity fields drift, and restores only those ownership fields before returning missing chapters for single-chapter fallback. Other mutable metadata remains shared. Regression source added; NOT RUN.
