## Current status — 1578

- MediaHelp, pinned media-session actions/audio-focus request, silent-audio asset, system TTS helper and playback Status constants are present; androidx.media 1.8.0 and the TTS failure string are registered.
- Source-contract test is present but unexecuted. Active reader state/text/paragraph host, BaseReadAloudService and HttpReadAloudService remain open; no read-aloud UI was changed.
- No Gradle, CI, APK, artifact download or server action. Next: close the real reader-host contract before migrating the read-aloud services.


## Current status — 1577

- Pinned cancellable HTTP TTS downloader and atomic temporary-file cache are present with regression sources for empty streams, cancellation, partial-file cleanup and concurrent publication.
- Tests are unexecuted. This is only the download/cache leaf slice; the HttpReadAloudService/BaseReadAloudService/ReadAloud execution and reader integration remain open.
- No Gradle, CI, APK, artifact download or server action. Next: close the pinned playback service dependency graph using existing HTTP, CookieStore, BaseService, ExoPlayer and reader owners.


## Current status — 1576

- RSS feed/article-content execution and both default/rule parsers are migrated onto the shared AnalyzeUrl, AnalyzeRule, StrResponse and existing FlowExtensions.mapAsync path. Sequential pagination loop protection and concurrent multi-page content are retained.
- Pagination and default XML parser regression sources are present but unexecuted. RSS management/article UI is deferred to Phase 6; existing Badcat UI is unchanged.
- No Gradle, CI, APK, artifact download or server action. Next: continue non-UI core service closure, beginning with the HTTP TTS download/cache/read-aloud service dependency graph.


## Current status — 1575

- AutoTask model, dual-slot persisted JobScheduler, JobService, Manifest binding and startup bootstrap are present. AutoTask import now routes through the model owner and refreshes scheduling after its transaction; duplicate web_service resource declaration removed.
- Regression sources are present but unexecuted. Task management/edit/debug UI and the visible autoTaskService preference remain absent; third-stage completion is not claimed.
- No Gradle, CI, APK, artifact download or server action. Next: finish remaining core/runtime differences before final task UI integration.


## Current status — 1573

- Pinned TXT chapter parsing/default TOC rules are connected to LocalBook and the existing txtTocRuleDao; an empty-TOC guard prevents refreshToc from replacing stored chapters with an empty list.
- Source-contract regression source is present but unexecuted. No Gradle, CI, APK or server action. Third-stage completion remains open.
- Next: migrate AutoTask dual-slot JobScheduler/JobService and persisted Manifest lifecycle, then task management/debug UI and the service preference.


## Current status — 1572

- AutoTaskRunner and notify/refreshToc action protocol are now present on main and reuse the registered Rhino runtime, SourceHelp raw-JSON source catalog, existing Book/Chapter DAO facade and BookHelp cache owner.
- Regression sources are present but unexecuted. First-layer/second-layer validation remains pending; no workflow was changed and no CI, Gradle, APK or server action was started.
- Remaining: local TXT TOC parser dispatch, then AutoTask JobService/Scheduler/Manifest and task UI integration. Third-stage completion is not claimed.


## 1571 — Add pinned AnalyzeUrl network-option and login-header regressions

- 日期：2026-12-18。
- Migrated the pinned `AnalyzeUrlNetworkOptionsTest` coverage for cookie-domain selection, synthetic source namespaces, timeout/redirect parsing, DNS IP validation/scoping, proxy incompatibility, redirect-before-WebView, bounded client timeouts and interceptor removal. Adapted the private-field assertion to the current `cookieDomain` property name.
- Migrated the pinned `AnalyzeUrlLoginHeaderContractTest` source-site restriction contract. These tests complement the existing URL-option, mutable-header and shared-transport regressions.
- Test sources only; not executed. No Gradle, CI, APK, artifact download or server action.

## 1570 — Reconcile the six PoC-3 gate labels with existing tests

- 日期：2026-12-18。
- Mapped all six deterministic gates to the existing Rhino runtime, AJAX adapter, shared transport, HTTP bridge, request-policy and helper-ABI test sources. The three prose-only test labels are not separate classes; equivalent coverage already exists under the mapped names, so no duplicate test suites were added.
- All mapped tests remain unexecuted. Gate status remains NOT VERIFIED and PoC-3 remains NOT APPROVED; the 1568 static-only nested-AJAX guard does not count as a passed gate.
- Documentation only. No Gradle, CI, APK, artifact download or server action.

## 1569 — Complete nested-AJAX regression test imports

- 日期：2026-12-18。
- Corrected the shared AnalyzeUrl transport test's missing OkHttp `toRequestBody` import used by its multipart fixture. This keeps the newly added static/dynamic nested-AJAX request-count cases alongside the existing upload contract in one compilable test source.
- Test source only; not executed. No production behavior, Gradle, CI, APK, artifact download or server action.

## 1568 — Keep nested java.ajax JS/WebView behind the PoC-3 gate

- 日期：2026-12-18。
- After migrating pinned `AnalyzeRule`, found that its upstream `ajax` and the shared `JsExtensions.ajax/ajaxAll/ajaxTestAll` helpers could call `AnalyzeUrl` and accidentally enable nested URL-js/bodyJs/WebView execution before the PoC-3 gates were approved.
- Added an explicit nested-AJAX call marker. Static URL options continue through the existing shared HTTP transport; URL-js/embedded scripts fail before any request, bodyJs fails after exactly one request, and webView=true fails before transport. No production `sourceAjaxHostCall` callback or nested Rhino evaluator is wired.
- Added request-count regression sources for URL-js, bodyJs and WebView rejection; also corrected missing byte-array/null assertion imports in the shared-transport test and set the static-option case to prove it remains allowed. Tests are not executed.
- Updated the PoC-3 service-contract audit: nested AJAX remains NOT APPROVED until all six deterministic gates are executed and pass. No Gradle, CI, APK, artifact download or server action.

## 1567 — Strengthen AnalyzeUrl initialization and WebView contract regressions

- 日期：2026-12-18。
- Added a direct JVM regression source that constructs AnalyzeUrl, calls the restored public `initUrl()` method again, and checks the normalized URL remains stable without issuing a request.
- Corrected Kotlin escaping in the WebView bridge source-contract assertion so the expected literal matches the injected JavaScript prelude without accidentally interpolating test-scope variables.
- Test sources only; not executed. No production behavior, Gradle, CI, APK, artifact download or server action.

## 1566 — Route AnalyzeUrl WebView options through the shared WebView host

- 日期：2026-12-18。
- Restored the public pinned \`AnalyzeUrl.initUrl()\` entry point while keeping the existing resolver-based initialization pipeline.
- Removed the explicit unsupported-WebView failure. URL options with \`webView=true\` now dispatch to the existing pooled \`BackstageWebView\`, passing \`webJs ?: jsStr\`, \`sourceRegex\`, source headers/tag, delay and source context. POST requests first use the already installed shared \`SourceRequestClient\`; pinned redirect-before-WebView behavior is retained.
- Ordinary HTTP requests continue through the same installed transport and source limiter; XML declaration and \`bodyJs\` response transformation remain in the non-WebView branch. No second OkHttp client, CookieStore or WebView pool is created.
- Added source-contract coverage for the public init API and WebView dispatch; test source is not executed. Android WebView execution remains unverified. No Gradle, CI, APK, artifact download or server action.

## 1565 — Restore source-aware WebView rule JavaScript bridge

- 日期：2026-12-18。
- Removed the fail-closed placeholder in `BackstageWebView.getStrResponse()` and restored the pinned rule-mode JavaScript interface lifecycle: `WebCacheManager`, active source, `WebJsExtensions`, shared interface names and the pinned injection prelude.
- The active `BaseSource` is now passed directly from `AnalyzeRule`; the WebView host no longer attempts to look it up through the removed legacy `bookSourceDao`. It applies the pinned `withSourceNavigationContext` wrapper so source navigation restrictions remain scoped to the active rule context.
- Added the pinned `SourceNavigationBridge` adapter and a source-contract regression covering source injection, interface registration, and the JavaScript prelude. Test source is not executed.
- This closes the source-aware `AnalyzeRule.getWebJsResult` host wiring at source level; Android WebView execution/lifecycle remains unverified. No Gradle, CI, APK, artifact download or server action.

## 1564 — Connect JS-source execution and unified WebBook flow

- 日期：2026-12-18。
- Migrated pinned `JsSourceEngine`, `JsSourceBook`, `WebBook` and `RuleData` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. This connects ordinary-source search/explore, detail, TOC, single/batch content and precise-search orchestration, and dispatches JS sources through their real script functions and result marshaller.
- `WebBook` now reads explore-filter state from the existing `ExploreInfoMapStore` instead of importing the ExploreAdapter UI class; no reader/home/shelf UI was changed.
- JS execution preserves pinned shared `RhinoScriptEngine` APIs and the existing `SharedJsScope`, `CookieStore`, and `CacheManager` owners; it does not construct a second runtime manager or parallel HTTP/cookie/cache store.
- Added the pinned `Book` type-bit mutation helpers required by WebBook/JsSourceBook and extended the media-type regression source to cover add/remove/reset semantics. Existing `Book.isWebFile`, source-type and navigation-policy helpers are reused.
- Added pinned `RuleData` implementation needed by WebBook's discovery rules. Tests are source-only and unexecuted.
- This closes source-level wiring for the search→detail→TOC→content path, but compile/runtime/E2E status remains unverified; no Gradle, CI, APK, artifact download or server action.

## 1563 — Migrate the pinned AnalyzeRule execution class

- 日期：2026-12-18。
- Migrated the complete 37,489-byte `AnalyzeRule.kt` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`, including SourceRule parsing/evaluation, XPath/Jsoup/JSONPath/regex dispatch, JS bindings, source shared-scope lookup, bounded per-instance compiled-script cache, AJAX, `reGetBook`, `refreshTocUrl`, and the `setCoroutineContext` / `setChapter` / `setBatchContext` extensions required by the migrated content and batch paths.
- The class retains pinned host ownership: it uses the existing `CookieStore`, `CacheManager`, `SharedJsScope`, `JsExtensions`, `BackstageWebView`, and `AnalyzeUrl`; it does not instantiate another Rhino engine/runtime manager. Pinned `RhinoScriptEngine` compile/eval and fresh per-evaluation scope behavior are preserved.
- Added the pinned `AnalyzeRuleElementsNormalizationTest` source covering JavaScript array normalization. Test source is not executed.
- Remaining compile boundary: `AnalyzeRule` imports `WebBook`, which is still absent; the real `WebBook` / JS-source orchestration chain remains the next closure task. This source migration alone is not a compile or end-to-end pass. No Gradle, CI, APK, artifact download or server action.

## 1562 — Migrate bounded map helpers required by AnalyzeRule

- 日期：2026-12-18。
- Migrated pinned `MapExtensions.kt` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. This supplies the exact bounded `getOrPutLimit` cache behavior imported by the pending full `AnalyzeRule`, plus pinned case-insensitive `HashMap.has/get` helpers. The helper computes but does not retain new entries once the configured map size is reached; existing entries remain reusable.
- Added focused regression source for case-insensitive lookup and cache-cap behavior. Test source is not executed.
- This closes a concrete AnalyzeRule leaf dependency only; AnalyzeRule itself, WebBook and JS-source execution remain open. No Gradle, CI, APK, artifact download or server action.

## 1561 — Migrate typed batch chapter-content context

- 日期：2026-12-18。
- Migrated pinned `BatchContentContext` and its focused regression test source from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. The context resolves chapter object identity and unambiguous URL aliases, rejects ambiguous duplicate-URL callbacks, applies the source's content replacement rules, saves only with the request-start `ContentSaveToken`, tracks saved indexes under a lock, and exposes the missing-chapter fallback set.
- This is a real typed batch contract; no `Any?` placeholder or marker class was introduced. It reuses the existing `BookHelp` cache owner and token API.
- Dependency boundary: the migrated source references the still-pending full `AnalyzeRule` and its `setChapter` / `setCoroutineContext` host extensions. This closes the batch-context source slice, not compilation or end-to-end batch execution. Tests remain unexecuted.
- Next: integrate the full pinned `AnalyzeRule` against the existing shared Rhino runtime rather than constructing a competing script engine; then connect `JsSourceEngine` / `JsSourceBook` / `WebBook`. No Gradle, CI, APK, artifact download or server action.

## 1560 — Migrate pinned rule tokenizer and selector parser dependencies

- 日期：2026-12-18。
- Migrated pinned `RuleAnalyzer`, `SourceHtmlParser`, `AnalyzeByXPath`, `AnalyzeByJSoup`, `AnalyzeByJSonPath` and `AnalyzeByRegex` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. These are the real selector/tokenization implementations required by the upcoming full `AnalyzeRule`; no CSS-only or marker substitute was introduced.
- Migrated the pinned `AnalyzeByJSoupDomTest` regression source covering legacy self-closing-link text nodes, nested text-node semantics, DOM identity/non-mutation, chained selection and exclusion-index behavior. Test source is not executed.
- `RuleDataInterface` was compared against the pinned source and is already present in `legado-model-runtime` with matching method/threshold semantics; it was not duplicated.
- Boundary: this closes selector/tokenizer leaf dependencies only. The 38 KB service-bearing `AnalyzeRule`, typed `BatchContentContext`, Rhino/HTTP/WebView host wiring, `JsSourceEngine`, `JsSourceBook` and `WebBook` remain open. No Gradle, CI, APK, artifact download or server action.

## 1559 — Identify blocking upstream runtime dependencies before WebBook integration

- 日期：2026-12-18。
- Dependency-closure review found that pinned `AnalyzeRule.kt` and `BatchContentContext.kt` are absent from current `main`, although migrated `BookInfo`, `BookList`, `BookChapterList` and `BookContent` import/use `AnalyzeRule`; `BookContent` and `JsExtensions` also import/use `BatchContentContext` and `setBatchContext`. The pinned `AnalyzeRule.kt` is a 38 KB service-bearing runtime class, not a small helper.
- This means the recent parser migrations are present as source but their dependency closure is not yet compile-verified. Do not claim those migrations build or pass tests. Do not add marker stubs or `Any?` substitutes.
- WebBook/JS-source integration is gated on migrating the real pinned AnalyzeRule/typed host ABI and its required dependencies, plus the real BatchContentContext contract. This is a prerequisite repair to complete the current third-category chain, not a UI change or a CI authorization.
- Next: close the real missing runtime dependency chain against the pinned SHA, then resume `JsSourceEngine` → `JsSourceBook` → `WebBook`. No Gradle, CI, APK, artifact download or server action.

## 1558 — Correct JS-source marshaller regression expectations

- 日期：2026-12-18。
- Static review caught two fixture expectation errors before validation: pinned search marshalling preserves the supplied `bookUrl` (it does not resolve relative search-result URLs at this layer), and the volume chapter fixture must assert its explicit `isVolume=true` flag. Corrected those assertions; production migration unchanged.
- Regression source remains unexecuted. No Gradle, CI, APK, artifact download or server action.

## 1557 — Migrate pinned JS-source result marshalling and debug formatting

- 日期：2026-12-18。
- Migrated pinned `JsSourceMarshaller` and `JsSourceDebugFormatter` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. Search/explore results retain source identity/order and validated type bits; detail merges preserve rename policy, variables and download URL filtering; chapter results resolve relative URLs and receive stable indices. Debug summaries use the existing URL/log sanitizer and remain gated by the existing source-debug state.
- Added focused regression source for malformed/partial result entries, source metadata, type fallback, detail merge/URL normalization, and chapter URL/index behavior. Test source is not executed.
- Boundary: this closes only JS-source result marshalling/summary formatting. `JsSourceEngine`, `JsSourceBook` and `WebBook` orchestration remain open; no end-to-end JS-source execution is claimed. No Gradle, CI, APK, artifact download or server action.

## 1556 — Migrate pinned BookList search/explore result parsing

- 日期：2026-12-18。
- Migrated pinned `BookList.analyzeBookList`, detail-page fallback, search/explore field extraction, filter/early-break behavior, URL normalization, field-level failure isolation and URL-based result de-duplication from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`.
- Preserved the existing BookInfo detail parser and BookHelp metadata formatters as shared owners. Extracted the exact LinkedHashSet URL de-duplication plus optional reverse ordering into a pure helper and added focused regression test source; not executed.
- Explicit host limitation: the pinned Explore JSON warning is emitted only when a source-debug callback is attached. This host has no Debug callback/UI, so that debug-only warning path is omitted; normal search/explore parsing is retained. No substitute callback is fabricated.
- Boundary: BookList parser is present, but WebBook network orchestration and its JS-source dispatch still need migration; JsSourceBook/Engine/Marshaller and AutoTask refreshToc remain open. No Gradle, CI, APK, artifact download or server action.

## 1555 — Migrate pinned BookContent single/batch chapter execution

- 日期：2026-12-18。
- Migrated pinned `BookContent.analyzeContent`, its paginated-content helper and `analyzeContentBatch` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. This includes HTML sanitization/image preservation, next-page traversal and concurrent pages, subtitle/lyric/danmaku extraction, whole-content replacement, title/image metadata extraction, empty-content errors, cancellation checkpoints and batch JS execution with per-chapter save tokens.
- Closed required host dependencies: pinned audio/video/online-text type-bit predicates, `ContentEmptyException`, one-slot batch concurrency admission, and BookHelp's source-aware save overload with version-fenced chapter metadata persistence. BookHelp remains the sole content-cache owner; batch token identity and stale-write protection are retained.
- Added media-type predicate regression test source; not executed.
- Boundary: BookContent parser now exists, but WebBook still does not connect network request orchestration/search/detail/TOC/content into one public flow; BookList and JsSourceBook/Engine/Marshaller remain open. AutoTask refreshToc and its actions/service/scheduler remain unconnected. No Gradle, CI, APK, artifact download or server action.

## 1554 — Migrate pinned BookChapterList TOC parsing and ordering

- 日期：2026-12-18。
- Migrated pinned `BookChapterList.analyzeChapterList` and `updateBookTocInfo` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`: source TOC rules, paginated next-TOC requests, concurrent page fetches, reverse markers, volume/VIP/pay/update-time/word-count metadata, title-format JS, cancellation checkpoints, title replacement and preserved chapter metadata.
- Added pinned `TocEmptyException` and exact default/Chinese `chapter_list_empty` resources. Added `Debug.log(sourceUrl, msg, print)` compatibility so upstream's print gate is honored; the absent source-debug callback/state UI remains explicitly out of scope.
- Extracted the pinned source-order/dedup/index operation into a pure helper and added focused regression test source. Test source is not executed.
- Boundary: BookChapterList parser is now present but WebBook request orchestration and its JS-source branch remain open; BookContent, BookList, JsSourceBook/Engine/Marshaller and AutoTask refreshToc are not closed. No Gradle, CI, APK, artifact download or server action.

## 1553 — Migrate pinned BookInfo metadata extraction

- 日期：2026-12-18。
- Migrated the pinned `BookInfo.analyzeBookInfo` implementation from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`, retaining rule initialization, cancellation checkpoints, rename policy, author/name normalization, category/word-count/latest-chapter/intro/cover extraction, TOC URL fallback and web-file download URL validation.
- Closed the host-side dependencies required by this file: added the exact web-file bit predicate, a Debug.log state overload that safely falls back to AppLog while explicitly not claiming the absent source-debug panel, and the missing website-content error resource in default and Chinese resource sets.
- Added focused web-file type regression test source; not executed. The detail extraction itself remains unexecuted because no authorized Gradle/Robolectric validation has been run.
- Boundary: this migrates BookInfo detail parsing only. WebBook request orchestration, BookChapterList, BookContent, JsSourceBook/Engine/Marshaller, and the complete refreshToc chain remain open. No Gradle, CI, APK, artifact download or server action.

## 1552 — Restore pinned StringUtils word-count formatting required by BookInfo

- 日期：2026-12-18。
- Migrated both pinned `StringUtils.wordCountFormat(Int)` and `wordCountFormat(String?)` overloads, including the strict `> 10000` threshold, one-decimal `DecimalFormat("#.#")`, non-numeric passthrough, null/zero/negative handling and upstream numeric parsing behavior.
- Added focused regression test source for integer/string inputs and threshold boundaries; not executed.
- Boundary: this closes a shared BookInfo metadata leaf dependency only. It does not claim BookInfo/WebBook/BookChapterList/BookContent or AutoTask refreshToc execution is connected. No Gradle, CI, APK, artifact download or server action.

## 1551 — Restore pinned BookHelp metadata formatting needed by BookInfo

- 日期：2026-12-18。
- Added the exact pinned `BookHelp.formatBookName` and `formatBookAuthor` transformations: `AppPattern.nameRegex` / `authorRegex`, followed by the upstream `trim { it <= ' ' }` behavior. These are shared metadata helpers required by the real `BookInfo.analyzeBookInfo` path, not a CSS-service substitute.
- Added focused metadata-format regression test source; not executed.
- Boundary: this closes only two BookInfo leaf helpers. `BookInfo`, `BookChapterList`, `BookContent`, `WebBook`, `JsSourceBook` and the full AutoTask `refreshToc` path remain unconnected. No Gradle, CI, APK, artifact download or server action.
## 1550 — Connect AutoTask rule configuration to the factory-owned Rhino BaseSource runtime

- 日期：2026-12-18。
- Added AutoTaskScriptExecutor, matching pinned AutoTask.buildSource() source identity (auto_task:{id}) and forwarding login URL/UI/check script, header, jsLib, concurrency and cookie-jar settings into the real pinned BookSource.
- Added pinned script wrapper normalization (@js: and complete <js>…</js>) and an execution method that resolves the already factory-registered RhinoSourceScriptRuntime and calls its real BaseSource.evalJS() bridge. No parallel runtime, CookieStore or cache owner is created.
- Added regression sources for source construction and script normalization; not executed.
- Boundary: this is the concrete script-execution seam for the Runner, not the Runner itself. Action protocol, full refreshToc detail/TOC/content execution, JobService/Scheduler/Manifest and preference/UI wiring remain open; imported tasks still do not run end-to-end. No Gradle, CI, APK, artifact download or server action.
## Current third-category status — 1549 — Establish the pinned AutoTask BaseSource Rhino execution bridge

- Added a real pinned `BookSource` → `BaseSource.evalJS()` execution entry point on the existing factory-created Rhino runtime. It reuses the runtime's cache stores, restores the previous process CacheManager backend, and serializes CacheManager backend switching with ordinary source Rhino execution.
- Factory cold-start setup installs a default backend only when none exists, allowing AutoTask legacy-rule migration to access CacheManager before the first script runs. A runtime registry exposes this exact runtime for the upcoming Runner.
- Focused regression test source covers BaseSource cache access, backend restoration and install-if-absent; not executed. No Gradle, CI, APK, artifact download or server action.
- Boundary: AutoTaskRunner/action protocol, full refreshToc dependencies, JobService/Scheduler/Manifest, service preference and management UI are still not connected. Imported tasks still do not execute.

## Current third-category status — 1548 — Migrate pinned AutoTask schedule policy

- Migrated `AutoTaskSchedulePolicy` and its focused regression tests from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. Preserves the five-field CronSchedule next-occurrence semantics, first-run five-minute grace window, disabled/invalid-rule filtering, next-batch scheduling and alternating persisted JobScheduler slots.
- Reuses the existing `CronSchedule` implementation and `AutoTaskRule` Room DAO; no new scheduler, storage or clock owner was introduced. Tests are source-only and have not been executed.
- Boundary: this is the pure scheduling policy only. `AutoTaskRunner`, action protocol, JobService/Scheduler, persisted-job Manifest wiring, service preference control and management UI remain unconnected; imported tasks still do not execute. No Gradle, CI, APK, artifact download or server action.
## Current third-category status — 1547 — Migrate AutoTaskRule persistence, cron validation and import

- Migrated the pinned `AutoTaskRule` entity and complete `AutoTaskRuleDao`; added the pinned five-field `CronSchedule` parser; registered `auto_task_rules` and its `enable/customOrder` index in the sole `LegadoCoreDatabase` (schema v11, migration 10→11), exposed through `appDb.autoTaskRuleDao`.
- Routed the existing `autoTask` import classifier through `OnLineImportActivity`; JSON object/array and nested URL/URI inputs use the shared HTTP owner, cron/name/script validation is applied, imports compare by id/configuration, and transactional upsert preserves local order and run-state fields.
- Added parser/validation/comparison and Room/DAO contract test sources; not executed. Boundary: this migrates task configuration persistence/import only; `AutoTask` execution, scheduler/job service and task-management UI are not connected, so imported tasks are stored but not scheduled or run. No Gradle, CI, APK, artifact download or server action.
## Current third-category status — 1546 — Migrate dictionary rule storage and import

- Migrated the pinned `DictRule` model (including its AnalyzeUrl/AnalyzeRule search and button-click behavior) and complete `DictRuleDao`; registered `dictRules` in the sole `LegadoCoreDatabase` (schema v10, migration 9→10) and exposed `appDb.dictRuleDao`.
- Routed the existing `dictRule` classifier through `OnLineImportActivity`; JSON object/array and nested URL/URI inputs reuse the shared HTTP owner, existing names are compared using the upstream default (not selected automatically), and selected rules are transactionally persisted.
- Added parser/comparison and Room/DAO contract test sources; not executed. Boundary: dictionary configuration can be imported and the model's search methods exist, but the dictionary query UI/flow is not connected. No Gradle, CI, APK, artifact download or server action.
## Current third-category status — 1545 — Migrate TXT TOC rule storage and import

- Migrated the pinned `TxtTocRule` entity, complete `TxtTocRuleDao` and content-aware `hasSameImportContent` comparison; registered `txtTocRules` in the sole `LegadoCoreDatabase` (schema v9, migration 8→9) and exposed `appDb.txtTocRuleDao`.
- Routed the existing `txtRule` import classifier through `OnLineImportActivity`; JSON object/array and nested URL/URI inputs use the shared HTTP owner, compare existing rules by full import content, present a multi-select confirmation, and write selected rules transactionally.
- Added parser/comparison and Room/DAO contract test sources; not executed. Boundary: this migrates TXT TOC rule configuration import/storage only; the local text-file TOC parser has not yet been connected to the rule DAO. No Gradle, CI, APK, artifact download or server action.
## Current third-category status — 1544 — Migrate HTTP TTS model, DAO and import persistence

- Migrated the pinned `HttpTTS` entity and full `HttpTTSDao`; registered the table in the sole `LegadoCoreDatabase` (schema v8, migration 7→8) and exposed `appDb.httpTTSDao`.
- Added object/array parsing, nested URL/URI resolution through the shared HTTP/Cookie request owner (including the existing `#requestWithoutUA` contract), new/update comparison, multi-select confirmation and transactional persistence in `OnLineImportActivity`.
- Added import/parser/selection and Room/DAO contract tests; not executed. Boundary: this migrates HTTP TTS configuration import/storage only; reader read-aloud playback/service/settings UI is not connected. No Gradle, CI, APK, artifact download or server action.
## Current third-category status — 1543 — Migrate RSS source rule selection and source-import Rhino context

- Added selectable source-scope replacement rules to RSS import options. The selected rule set is applied in pinned order through `LegadoLiteralReplacement`, while the selected source list is retained when opening/closing the options dialog. The current selection scope is global to the import batch; upstream per-source manual rule selection is not claimed.
- Added a restricted RSS source-import Rhino evaluator using the existing `RhinoScriptEngine` and `LegadoRegexJsExtensions`; bindings match the pinned source-import contract (`result` and `java` only, no book/chapter/Android/network context). Regex and JS evaluation share the rule deadline; cancellation propagates, failed/timed-out candidates cannot be imported.
- Added source-level regression for the JS replacement contract; not executed. RSS management/article reading UI and feed-fetch orchestration remain open. No Gradle, CI, APK, artifact download or server action.
## Current third-category status — 1542 — Complete RSS source import preferences and bounded replacement

- Added the pinned import preference facade over the existing `PreferKey` entries: preserve name/group/enabled state, show comments, automatic source replacement, remember group and append/replace group behavior. Added `FileBackedReplaceRuleDao.findEnabledBySourceScope()` using the existing `LegadoReplaceRuleSelector` and sole AtomicFile replacement-rule owner.
- Migrated RSS source-scope matching and sequential source JSON replacement through the existing bounded `LegadoLiteralReplacement` engine. The import options UI now exposes these preferences, retains the user's current multi-selection when options are opened, and keeps existing custom order. Invalid, timed-out or unsupported replacement candidates fail closed; `@js:` source replacement is rejected because the pinned source-import JS context is not present (no fake context added).
- Added regression source for source-scope replacement and fail-closed behavior; not executed. Manual per-rule selection remains open. No Gradle, CI, APK, artifact download or server action.
## Current third-category status — 1541 — Migrate RSS source persistence and import host

- Added the pinned `RssSourceDao` query/group/enable/delete API and registered the already-present, byte-for-byte pinned `RssSource` and `RssArticle` entities plus migrated `RssStar` and `RssReadRecord` in the sole `LegadoCoreDatabase` (schema v7, migration 6→7 with all four pinned RSS tables and source/read-record indexes); exposed the four DAO owners through `appDb`.
- Migrated RSS source JSON/array/`sourceUrls` parsing and existing/newer comparison. `OnLineImportActivity` now resolves nested source URLs through the shared HTTP owner, previews sources in a multi-select confirmation, and writes selected sources transactionally through the RSS DAO. Existing `customOrder` is retained on replacement.
- Boundary: source replacement-rule preview/manual rule selection and import preference controls are not yet migrated; RSS source management/article reading UI and feed-fetch orchestration remain open. Regression source added for parsing, selection and Room/DAO wiring; not executed. No Gradle, CI, APK, artifact download or server action.
## Current third-category status — 1540 — Connect persisted highlight rules to the WebView reader

- Connected the current `SourceChapterActivity` to the existing `appDb.highlightRuleDao`: chapter content is matched off the UI thread using the pinned `HighlightRuleMatcher`; the current reader's script-free HTML document receives escaped, bounded inline spans for title/body ranges. Navigation loads compute rules with the chapter; returning from import/editor triggers an asynchronous DAO refresh in `onResume`, fenced by chapter identity and refresh generation while preserving scroll position.
- Added a focused `ReaderHighlightMarkupTest` source for escaped HTML, body/title scope and cancellation. It is source-only and has not been executed.
- Host boundary: this WebView renderer maps supported style fields to CSS; `fontPath`/reserved text geometry are not reproduced by the upstream Canvas renderer, and are not claimed. This does not replace upstream ReadBook/Canvas. No Gradle, CI, APK, artifact download or server action.
## Current third-category status — 1539 — Migrate pinned highlight matching and text-anchor helpers

- Migrated the pinned `HighlightRuleMatcher`, `HighlightMatcher`, `HighlightTextBuilder` and `HighlightAnchor` implementations from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. This closes the pure matching/layout-range/anchor helper dependency: literal and regex matching, title/body scope, cancellation/deadline handling, the shared 10,000-match cap, per-column style resolution and stable text anchors.
- Added the pinned `HighlightRuleMatcherTest` source. It is source-only and has not been executed.
- Boundary: the current Badcat `SourceChapterActivity` is a separate WebView reader, not upstream `ReadBook`/Canvas page pipeline. This record does not claim live Room rule observation, WebView markup/style application, or reader refresh. Those remain the next reader integration task. No Gradle, CI, APK, artifact download or server action.
## Current third-category status — 1538

Book-source and replace-rule import require explicit confirmation after payload read and before writing to the existing catalog owners; cancel/back performs no write. Shared HTTP transport and existing storage owners are reused. No Gradle, CI or APK.

## Current third-category status — 1537

Import dialog adapters now use standard AndroidX CheckBox and View click listeners matching the migrated layouts; no upstream-only ThemeCheckBox or Splitties click extension is required. Static binding IDs reviewed. No Gradle, CI or APK.

## Current third-category status — 1536

Single-book bookshelf JSON now resolves its bookUrl and uses the real AddToBookshelfDialog/ReadingEngine/Book DAO path; multi-book JSON fails closed before writes. No UI layout change, independent HTTP client, Gradle, CI or APK.

## Current third-category status — 1535

Supported online-import host/dialog chain is migrated: HighlightRule and Theme dialogs/ViewModels, AddToBookshelfDialog, and transparent OnLineImportActivity. HighlightRule uses the single Room v6 owner; ThemeConfig persists validated presets atomically; AddToBookshelf resolves through the existing ReadingEngine and saves via the existing Book DAO. Book-source and replace-rule imports reuse their existing catalogs. RSS, HTTP TTS, TXT TOC, dictionary and auto-task types fail closed; live reader highlight application remains open. Theme import stores presets without auto-applying. Regression sources are not executed. No Gradle, CI or APK.

## Current third-category status — 1534

OnLineImportViewModel remote text/read-config/type detection now use SharedHttpHelperAdapter.newCallResponseHandle over the already installed AnalyzeUrlHttpRuntime SourceRequestClient and close the real response owner after consumption. Non-2xx statuses are surfaced; #requestWithoutUA maps to User-Agent: null with the shared CookieJar enabled. Cold start initializes the normal engine runtime only if absent. Request regression source is present but not executed. OnLineImportActivity and the import-dialog/data-owner graph remain open. No Gradle, CI or APK.

## Current third-category status — 1533

BaseAssociationViewModel JSON intake/classification, HighlightStyle and HighlightRule/HighlightRuleFile interchange model are migrated. They reuse JsonPath and the existing URI stream helper; pinned classifier order and ambiguous-pattern rejection are preserved. JVM regression source is added but not executed. HighlightRule is not registered in the current AppDatabase/DAO. OnLineImportActivity and its Import*Dialog graph remain open. No tests, Gradle, CI or APK were run.

## Current third-category status — 1532

PhotoViewScaleTest regression source is added, covering fit-center scale bounds, invalid dimensions and single-tap/double-tap dispatch. Source is not executed. No tests, Gradle, CI or APK were run.

## Current third-category status — 1532

HighlightRule/HighlightStyle/HighlightRuleFile and the pinned DAO are integrated into the existing LegadoCoreDatabase (v6, migration 5→6) and appDb facade. Regression sources are present but unexecuted; ReadBook live application and import UI remain open. No Gradle, CI or APK.

## Current third-category status — 1531

VerificationCodeDialog/ViewModel/Activity, PhotoDialog, the pinned zoom/rotate PhotoView widget/helpers, layouts/menu and non-exported activity host are migrated. Captcha bitmap handoff uses a bounded VerificationImageCache because the full ImageProvider's reader-global ReadBook/BookCover dependencies are absent; PhotoDialog supports remote/source-origin images and zoom but does not claim the full book-image provider. PhotoDialog uses AppCompatEditText with theme accent tint because upstream ThemeEditText is not part of this host. SourceVerificationUiHostRegistry remains fail-closed until BottomWebViewDialog provides a real host. No tests, Gradle, CI or APK were run.

## Current third-category status — 1530

Repaired the BaseDialogFragment onStart/onCreate method boundary introduced during the 1529 E-Ink host adaptation. The onCreate override declaration and braces are restored; no runtime validation was run.

## Current third-category status — 1529

BaseDialogFragment is migrated with lifecycle/show-dismiss guards, configuration-safe finishOnDismiss, keyboard adaptation, coroutine execution and TextInputLayout parent lookup. setBackgroundKeepPadding is added. E-Ink-specific dim/border behavior is omitted because the host has no E-Ink mode/assets; ordinary theme background and keyboard behavior remain. No tests, Gradle, CI or APK were run.

## Current third-category status — 1529

ReadConfigImport.kt is migrated from the pinned upstream transaction contract. The operation uses the ReadBookConfig owner lock, restores defaults for undersized lists, replaces/appends by preset name and rolls back the in-memory list on failure. Regression source covers rollback and concurrency but is not executed; OnLineImportViewModel/activity remain open. No Gradle, CI or APK were run.

## Current third-category status — 1528

DownloadService/Download.start are migrated with DownloadManager progress polling, cancellation, result notifications, Android 16 promoted progress, stable IDs and app-update handling. Context service/PendingIntent/file-open helpers, FileProvider resources/manifest, notification icons/strings and dataSync service declaration are included. The download channel is lazily created in the service because this host has no upstream App Application initializer. Regression source is added but not executed. No tests, Gradle, CI or APK were run.

## Current third-category status — 1527

BaseService is migrated with LifecycleService, permission preflight, foreground-start denial handling, timeout/task-removal shutdown and coroutine helper. lifecycle-service dependency and PermissionRationaleGate regression source are included (not executed). The host has no io.legado.app.App subclass, so AppLog replaces LogUtils and unavailable LifecycleHelp global callbacks are omitted; permission runtime is closed. No tests, Gradle, CI or APK were run.

## Current third-category status — 1526

Request/RequestManager/PermissionsCompat.Builder/PermissionActivity are migrated, covering request queue, rationale and runtime/notification/all-files/battery/overlay settings routes. PermissionActivity is registered non-exported with translucent AppCompat theme and required rationale strings. Missing permissions extras are safely treated as empty for TYPE_REQUEST_SETTING. BaseService is no longer blocked on PermissionsCompat. No tests, Gradle, CI or APK were run.

## Current third-category status — 1525

Pinned IntentType, IntentAction/NotificationId constants and Android 16 promoted-progress notification helpers are migrated. AppConfig.liveUpdateNotifications uses the existing preference key with the upstream false default. IntentType regression source is added but not executed. DownloadService/BaseService and notification channel/Manifest dependencies remain open. No tests, Gradle, CI or APK were run.

## Current third-category status — 1525

Quick-start status and next-step pointers are synchronized with the latest 1524 utility migration. No code, tests, Gradle, CI or APK changes.

## Current third-category status — 1524

BottomWebViewDialog UI utility leaves are migrated: Snackbar overloads, main-thread Handler/runOnUI, DialogWebViewBinding layout and Context.openUrl ACTION_VIEW adapter. The dialog itself remains blocked on OnLineImportActivity/import dialogs and DownloadService. No tests, Gradle, CI or APK were run.

## Current third-category status — 1524

Pinned Snackbars extensions (all overloads, duration variants, action callbacks and JVM names) are migrated using the existing Material Components dependency. This closes BottomWebViewDialog's longSnackbar helper only; Download service, OnLineImportActivity/import-dialog graph and BottomWebViewDialog itself remain open. No Gradle, tests, CI or APK were run.

## Current third-category status — 1523

Pinned JsonExtensions and JsonPath 3.0.0 dependency are migrated; typed reader/suppressed missing-path contract source is added but not executed. This prepares BaseAssociationViewModel/online-import classification; online import remains open. No tests, Gradle, CI or APK were run.

## Current third-category status — 1522

Pinned Android Context.selector overloads are migrated and delegate to AndroidAlertBuilder. This closes the selector leaf for BottomWebViewDialog. OnLineImportActivity remains blocked on its import-dialog graph; Download service and BottomWebViewDialog UI/helper dependencies remain open. No tests, Gradle, CI or APK were run.

## Current third-category status — 1522

The pinned dialog_web_view.xml layout prerequisite is present with the two ViewBinding container IDs used by BottomWebViewDialog. This closes only the resource/binding layout dependency; the dialog class, online-import flow and browser lifecycle remain open. No tests, Gradle, CI or APK were run.

## Current third-category status — 1521

HandleFileContract/HandleFileActivity and the real non-exported Manifest host are migrated. ActivityTranslucenceBinding layout and RotateLoading/attrs, required strings and translucent scrim color are present. The flow reuses existing IntentData/JSON, SelectItem, RealPathUtil, FilePickerDialog/ViewModel, permissions, SelectImageContract, alert DSL and URI/file helpers. Persistable URI grant regression source is added but not executed. BottomWebViewDialog remains open. No tests, Gradle, CI or APK were run.

## Current third-category status — 1520

BaseActivity/VMBaseActivity are migrated. AppConfig now projects theme, transparent status bar, immersive navigation bar and predictive-back settings; ThemeConfig restores day/night cached background loading, nine-patch decode and optional blur with the pinned MD5 helper. Android ViewBinding generation and the pinned BitmapUtils stack-blur toolkit dependency are enabled. HandleFileContract/HandleFileActivity still need host resource and Manifest closure. No tests, Gradle, CI or APK were run.

## Current third-category status — 1519

Pinned TitleBar, its light/dark layouts and styleable/style/string/color resources are migrated. View.activity and WindowInsetsCompat listener helpers are available. Host adaptations omit the unsupported E-Ink border branch and use Material default app-bar elevation because no user elevation preference exists. BaseActivity still awaits background-image provider and lifecycle/VM host wiring. No tests, Gradle, CI or APK were run.

## Current third-category status — 1518

Corrected the source placement from 1517: ToolbarOverflowMenuExtensions.kt now contains the pinned toolbar overflow implementation, while MenuExtensions.kt owns shared tint/transaction/long-click behavior. No tests, Gradle, CI or APK were run.

## Current third-category status — 1517

PopupAction, ToolbarOverflowMenuExtensions and shared MenuExtensions are migrated. Their binding layouts, icon/shape resources, toolbar state ID, popup style/placement helpers and missing color/theme accessors are included. FilePickerDialog uses the shared default tint API. DropDownPosition regression source is added but not executed. BaseActivity still awaits TitleBar and background/host dependencies. No tests, Gradle, CI or APK were run.

## Current third-category status — 1516

Pinned DrawableUtils and drawable tint mutation extensions are migrated for shared TitleBar/PopupAction icon tinting. TitleBar/PopupAction still await popup, binding/layout and Context/WindowInsets dependencies. No tests, Gradle, CI or APK were run.

## Current third-category status — 1515

Pinned Intent JSON extra helpers (putJson/getJsonObject/getJsonArray) are migrated and reuse the shared legado-model-runtime GSON. They are a leaf prerequisite only; HandleFileContract/HandleFileActivity remain open pending BaseActivity, bindings/layout and host registration. No tests, Gradle, CI or APK were run.

## Current third-category status — 1514

Shared pinned MenuExtensions now owns theme-aware toolbar menu tinting and the existing file-picker menu call. Toolbar contrast and transparent-navigation-bar accessors are present. BaseActivity still awaits TitleBar, PopupAction, background-image loading and host integration. No tests, Gradle, CI or APK were run.

## Current third-category status — 1513

Pinned Activity window/system-bar helpers and View.hideSoftInput are migrated; status-bar scrim color is added. BaseActivity still awaits TitleBar, background-image loading and toolbar/menu helpers. No tests, Gradle, CI or APK were run.

## Current third-category status — 1512

Pinned AppContextWrapper locale/font-scale handling, ConfigurationExtensions and Theme enum are migrated; AppConst now exposes the exact upstream popup menu view names while retaining the existing host implementation. BaseActivity still awaits its actual TitleBar, theme/background, toolbar/menu, system-bar and window utility dependencies. No tests, Gradle, CI or APK were run.

## Current third-category status — 1511

FilePickerDialog and its resource closure are on main. Record 1511 closes the missing imports for Context.isNightTheme and GradientDrawable. BaseActivity/VMBaseActivity, HandleFileContract, HandleFileActivity, ActivityTranslucenceBinding/layout and host Manifest registration remain open. No tests, Gradle, CI or APK were run.


## Previous dependency snapshot — 1507

Pinned VerticalDivider, divider drawable/color, AccentBgTextView and its radius styleable migrated. The remaining custom text widgets were subsequently migrated by record 1508. No tests, Gradle, CI or APK were run.

## Previous dependency snapshot — 1506

Pinned alert DSL and lifecycle-safe ViewBinding delegates migrated; the AlertDialog E-Ink border branch is deferred because this host has no E-Ink mode setting or matching resources. VerticalDivider and AccentBgTextView dependencies were subsequently migrated by record 1507. No tests, Gradle, CI or APK were run.

## Previous dependency snapshot — 1505

Pinned BaseDialogFragment and autofill exclusion helper migrated; its vw_bg view-ID resource contract and R import are now present. The alert DSL and ViewBinding delegates were subsequently migrated by record 1506. No tests, Gradle, CI or APK were run.

## Previous dependency snapshot — 1504

Pinned BaseDialogFragment and the narrow autofill exclusion helper migrated. The vw_bg ID resource contract was subsequently closed by record 1505. The optional E-Ink border branch remains deferred. No tests, Gradle, CI or APK were run.

## Previous dependency snapshot — 1503

Pinned BaseViewModel, HandleFileViewModel, FilePickerViewModel, RecyclerAdapter, ItemViewHolder, ItemAnimation, CoroutineExtensions and FilePickerIcon migrated. RecyclerAdapter uses the platform long-click listener equivalent instead of the unavailable Splitties Views extension. BaseDialogFragment was subsequently migrated by record 1504. No tests, Gradle, CI or APK were run.

## Previous dependency snapshot — 1502

Pinned BaseViewModel, HandleFileViewModel and FilePickerViewModel migrated. BaseViewModel resolves context from the AndroidViewModel Application owner because this host has no io.legado.app.App subclass. Request runtime/PermissionActivity remain migrated. The reusable RecyclerView adapter/animation/icon substrate was subsequently migrated by record 1503. No tests, Gradle, CI or APK were run.

## Previous dependency snapshot — 1501

Pinned Request, RequestManager, PermissionsCompat and PermissionActivity migrated. Manifest registration, required special/runtime permission declarations, four UI strings and the translucent AppCompat DayNight activity theme are present. Reuses the migrated tint stack and existing AppLog/toast/startActivity/NoStackTraceException helpers. The ViewModel layer was subsequently migrated by record 1502. No tests, Gradle, CI or APK were run.

## Previous dependency snapshot — 1500

Pinned TintHelper and DialogExtensions (including AlertDialog.applyTint) migrated with the required 20 tint color resources, Context theme extensions and narrow View tint entry points. The View tint default resolves Android uiMode because the current host AppConfig does not expose upstream isNightTheme. Permission runtime and Activity host were subsequently migrated by record 1501. No tests, Gradle, CI or APK were run.

## Previous dependency snapshot — 1499

Pinned Selector, ThemeStore, ThemeUtils and ThemeStorePrefKeys migrated as the theme preference/selector substrate for PermissionActivity's AlertDialog.applyTint dependency. The tint helper, context theme extensions and required resources were subsequently closed by record 1500. No tests, Gradle, CI or APK were run.

## Current third-category status — 1498

Pinned ActivityResult.kt coroutine-await adapter migrated. It supplies the suspendable registerForActivityResult API used by PermissionActivity. PermissionActivity remains open because AlertDialog.applyTint and its upstream theme/selector dependencies are absent. No runtime tests, Gradle, CI or APK were run.

## Current third-category status — 1497

Pinned DirectLinkUpload and its default JSON rules are migrated and reuse the existing AnalyzeUrl.upload multipart transport and shared cache/serialization/file helpers. Rule contract source added but not executed. Permission runtime classes, activity host, file-picker UI/viewmodel/resources remain open. No Gradle, CI or APK was run.

## Current third-category status — 1496

Pinned permission callback contracts, RequestPlugins registry and Permissions constants/groups migrated. Permission API contract test source added but not executed. Permission runtime classes, activity host, file picker UI/viewmodel/resources and upload chain remain open. No Gradle, CI or APK was run.

## Current third-category status — 1495

Pinned IntentData and ActivityResultContracts (including SelectImageContract) are migrated. IntentData contract source is unexecuted; ActivityResultContracts has no runtime test evidence. HandleFileActivity/HandleFileContract remain open pending the actual activity host, permission APIs, file-picker UI/viewmodel/resources and upload chain. No Gradle, CI or APK was run.

## Current third-category status — 1494

Pinned IntentData handoff store is migrated; contract regression source added but not executed. HandleFileContract remains open pending HandleFileActivity and its actual UI/file-picker dependencies. Existing RealPathUtil, externalFiles, URI helpers and SelectItem are reused. No Gradle, CI or APK was run.

## Current third-category status — 1493

Pinned generic SelectItem<T> has been migrated into the app module and a JVM contract regression source added (not executed). No selector UI implementation is claimed. Existing NoStackTraceException, HTTP helper pieces, ACache/GSON and Coroutine infrastructure must be reused rather than duplicated. HandleFileContract and BottomWebViewDialog remain open; SourceVerificationUiHost remains uninstalled and fail-closed. No Gradle, CI or APK was run.

## Current third-category status — 1492

Pinned BottomWebViewDialog and verification UI dependencies were re-audited. Existing WebViewPool, PooledWebView and WebCacheManager are already present and share current ownership/cache facades. Dialog and verification UI are not yet migrated because their required bindings/layouts, file picker, online-import flow, HTTP helpers, download/cache/serialization helpers, base dialog/activity and image/view utility dependencies are missing. No placeholders or duplicate owners added; SourceVerificationUiHost remains uninstalled and fail-closed. No tests, Gradle, CI or APK were run.

## Current third-category status — 1491

The pinned WebJsExtensions asynchronous bridge is migrated and its four JavaScript interface names now share the WebViewPool cleanup registry. Async request dispatch, CacheManager memory handoff, callback completion, synchronous wrappers and both bridge injection scripts are present. Contract regression source added but not executed. BottomWebViewDialog installation and verification UI host lifecycle remain open; rule-mode BackstageWebView remains fail-closed. No Gradle, CI, APK, artifact download or server action has occurred.

## Current third-category status — 1490

The pinned RssJsExtensions host superclass is migrated, including source helpers, navigation actions, login routing, RSS/search/explore actions, active reader Book/Chapter selection and AnalyzeRule content/URL APIs. The WebJsExtensions callback bridge and interactive verification UI host remain open. Regression source added but not executed. No Gradle, CI, APK, artifact download or server action has occurred.

## Current third-category status — 1489

Pinned verification attempt/result coordination is restored: source/host flight keys, owner/waiter coalescing, timeout, cancellation, retry-on-abandon, failure propagation and attempt result cleanup. Direct Activity launches were replaced with a lifecycle-bound SourceVerificationUiHost seam. No UI host is installed yet, so browser/captcha operations explicitly fail closed. Regression sources were added but not executed. No Gradle, CI, APK, artifact download or server action has occurred.

## Current third-category status — 1488

The JavaScript ThemeConfig day/night projection is restored with the pinned Config fields, toMap keys and fallback color resources. The broader theme editor/apply lifecycle is still open. Unused SourceVerificationHelp/VerificationResult imports were removed from JsExtensions; the actual verification attempt/result lifecycle and interactive UI host remain open/fail-closed. Regression source added but not executed. No Gradle, CI, APK, artifact download or server action has occurred.

## Current third-category status — 1487

The BookSource portion of SourceHelp now uses the existing Room-backed FileBookSourceCatalog for source lookup, 18+ filtered import, enable, single/bulk delete and order repair. Bulk delete validates all requested source/raw/SearchBook snapshots before the first cascade; order repair uses the lossless persistence path and preserves unknown JSON. Successful deletion clears SourceConfig keys, shared JS globals and AppCacheManager source variables. RSS CRUD and video UI remain explicitly unsupported; active ReadBook/AudioPlay/ReadManga source fallback is not claimed. Regression sources were added but not executed. No Gradle, CI, APK, artifact download or server action has occurred.

## Current third-category status — 1486

Pinned SourceConfig score and source-owned preference cleanup are restored. Cleanup obtains protected source identities from the existing Room-backed FileBookSourceCatalog and fails closed if that catalog cannot be read. Regression sources for overlapping source-name ownership were added but not executed. SourceHelp source CRUD/active reader selection, SourceVerificationHelp UI correlation, BatchContentContext Phase-5 behavior, ThemeConfig and online-import/browser UI remain open. No Gradle, CI, APK, artifact download or server action has occurred.

## Current third-category status — 1485

The non-rule WebView host now uses the pinned pooled BackstageWebView stack. RhinoSafeSourceJavaExtensions passes retained source JSON/navigation context; the app host materializes the real BookSource, preserves getHeaderMap(true), source tag/CookieStore synchronization and WebView redirect/sniffer behavior. WebView rule mode still fails closed until the pinned WebJsExtensions/RssJsExtensions bridge is migrated. Several JsExtensions app-service dependencies remain absent and require real closure. Regression sources were added but not executed; no Gradle, CI, APK, artifact download or server action has occurred.

## Current third-category status — 1484

GlideImageGetter is restored for HTML inline SVG/data URIs, URL-option sizing/alignment, sourceOrigin, cached Glide targets and GIF lifecycle, using the installed real BookSource context rather than inventing an appDb DAO. The repository still lacks an active manga/HTML reader call site to install/clear that context and own the getter. WebView/webJs host dependency closure and remaining JsExtensions call-site review remain open. Regression sources were added but not executed; no Gradle, CI, APK, artifact download or server action has occurred.

## Current third-category status — 1483

Pinned Glide public option/loader names and ImageLoader path/Bitmap/File/Fragment lifecycle APIs are now restored over the shared loader. Data-URI loading follows upstream null-vs-false mangaOption semantics. Async bitmap recycling and manga progress callbacks are in place. The current repository still has no GlideImageGetter/HTML reader call site or manga-reader lifecycle hook; WebView/webJs host integration and remaining JsExtensions call-site review remain open. Regression sources were added but not executed; no Gradle, CI, APK, artifact download or server action has occurred.

## Current third-category status — 1482

Glide parity now includes pinned async single-thread bitmap recycling, memory-pool sizing/ImageDecoder options, URL-option-aware ProgressManager/ProgressResponseBody callbacks on the main looper, and shared per-source rate limiting for manga image requests. Regression sources were added but not executed. The manga context still requires an actual reader lifecycle caller; ImageLoader utility/call-site parity and WebView/webJs host integration remain open. No Gradle, CI, APK, artifact download or server action has occurred.

## Current third-category status — 1481

Glide manga image decoding now uses the actual app Book/BookSource models, pinned ImageUtils script bindings and the shared owned-response transport; the source is materialized from retained raw BookSource JSON. LegadoDataUrlLoader is registered for manga-option data URIs. A manga-reader UI call site has not yet installed/cleared the context; full ReadManga reader lifecycle is not migrated. AsyncRecycleBitmapPool and Glide progress callbacks remain open. Regression sources were added but not executed; no Gradle, CI, APK, artifact download or server action has occurred.

## Current third-category status — 1480

GlideUrl loading now uses the shared owned-response transport and CookieStore; sourceOrigin delegates to the installed ReadingEngine cover pipeline, and String-to-File loading is restored. Regression sources were added but not executed. Manga/ReadManga book-aware decoding, LegadoDataUrlLoader, async bitmap-pool recycling and progress callbacks remain open; no Gradle, CI, APK, artifact download or server action has occurred.

## Current third-category status — 1479

Media3 DataSpec GET/POST/HEAD now dispatches through the same shared owned-response transport; POST uses a replayable raw-byte request body with explicit Content-Type only. Regression sources were added but not executed. Glide fetcher/decoder option parity, WebView/webJs host integration and remaining AnalyzeUrl call-site parity remain open; no Gradle, CI, APK, artifact download or server action has occurred.

## Current third-category status — 1478

Media3 playback now uses the existing shared `SourceRequestClient.executeOwned()` path, with synchronous-open cancellation, Range/status/response metadata handling and the pinned 100 MiB cache chain. Regression sources were added but not executed. DataSpec POST/HEAD and binary-body parity remain open; no Gradle, CI, APK, artifact download or server action has occurred.

## 1477 — Restore pinned ResolvingDataSource URL/header resolution

- Added a production ResolvingDataSource.Factory adapter that unwraps the pinned 🚧 + Gson header payload before the supplied upstream DataSource opens. It merges MediaItem headers over existing DataSpec headers and preserves position, length, key, flags and customData. Malformed header JSON follows upstream behavior: strip the encoded suffix and continue without decoded headers.
- The factory accepts its upstream DataSource.Factory from the caller and owns no HTTP client. This does not yet supply the required shared SourceRequestClient network factory, Range/status/response-owner lifecycle or the 100 MiB cache chain; those remain open.
- Added unit regression sources for delimiter removal, header precedence, metadata preservation, plain URLs and malformed JSON. Tests have not been executed; no Gradle, CI, APK, artifact download or server action.

## 1476 — Restore pinned MediaItem URL+headers encoding

- Replaced AnalyzeUrl.getMediaItem()'s URI-only result with the pinned ExoPlayerHelper.createMediaItem(url, headers) contract. The URL is followed by the upstream 🚧 delimiter and Gson JSON Map<String,String>; AnalyzeUrl first applies its existing CookieStore/header merge.
- Added the original-package ExoPlayerHelper.createMediaItem() adapter and regression tests for ordered headers and empty headers. This is the MediaItem encoding slice only: ResolvingDataSource, shared SourceRequestClient-backed Media3 network DataSource, Range/close cancellation and the 100 MiB cache chain remain open. No independent OkHttp client is created.
- Static source review only. Tests have not been executed; no Gradle, CI, APK, artifact download or server action.

## 1475 — Migrate pinned InputStreamDataSource and Media3 dependency baseline

- Migrated the pinned Legado `InputStreamDataSource` implementation under the original package, preserving DataSpec position/length handling, transfer lifecycle callbacks, unknown-length EOF behavior and known-length truncation errors. The DataSource owns only the supplied InputStream; it does not create an HTTP client.
- Added the pinned Media3 1.10.1 `media3-exoplayer` and `media3-datasource-okhttp` dependencies, matching the fixed upstream version catalog. Added Android instrumentation regression source for range reads, unknown-length streams and premature EOF.
- This closes the reusable stream adapter/dependency foundation only. It does not yet migrate `ExoPlayerHelper`, the URL+headers MediaItem encoding/ResolvingDataSource, HTTP/cache lifecycle, or the shared-transport-backed Media3 network DataSource. Do not wire Media3's stock OkHttpDataSource.Factory to a new client; the next step must adapt the existing `SourceRequestClient.executeOwned()` response lifecycle.
- Static source review only; instrumentation tests have not been executed. No Gradle, CI, APK, artifact download or server action.

## 1474 — Preserve source login headers for caller-owned live responses

- Extended `SourceLoginSessionRequestClient` to apply the same pinned source/login/URL-option header merge before delegating `executeOwned()`. This keeps authentication semantics intact for streaming consumers that take ownership of the live OkHttp Call/ResponseBody, including the upcoming Media3 DataSource host.
- Added regression source asserting saved login headers reach the owned request and the exact live response owner is returned unchanged. No additional client is created by the production adapter.
- Static source review only; tests have not been executed. No Gradle, CI, APK, artifact download or server action.

## 1473 — Restore AnalyzeUrl GlideUrl headers over the shared image request path

- Migrated the pinned public `AnalyzeUrl.getGlideUrl(): GlideUrl` behavior and `GlideHeaders` adapter. It calls the same AnalyzeUrl cookie merge and exposes the resolved URL plus source/URL-option headers to Glide without copying away the live header map.
- Added a focused regression source covering the resolved image URL, source Referer/User-Agent headers and URL-option headers. The app's existing `SourceCoverModel → ReadingEngine.fetchCoverImage → SourceHttpGateway` image path remains the production shared-transport route; no parallel OkHttp client or CookieStore was added.
- Media3 playback is still not closed: the current local `getMediaItem()` returns a URI-only MediaItem and the pinned ExoPlayer header transport/cache stack has not been migrated. Full pinned Glide fetcher/decoder option parity also remains open.
- Static source review only; tests have not been executed. No Gradle, CI, APK, artifact download or server action.

## 1472 — Migrate AnalyzeUrl multipart upload through the shared transport

- Added a typed multipart-part contract to SourceHttpRequest at the end of the data class to preserve existing positional constructor compatibility. File-backed parts are reopened for each write; ByteArray and String payloads are replayable across retries; ordinary fields, names, filenames, MIME types and multipart subtype are retained.
- The existing OkHttpSourceRequestClient builds MultipartBody and executes it through its existing per-proxy client, CookieStore/CookieJar, redirect, timeout and retry path. Ambiguous simultaneous string-body and multipart requests are rejected.
- AnalyzeUrl.upload() parses the pinned JSON form map, replaces the exact fileRequest marker with supplied file metadata, preserves other file/map and scalar fields, forces POST, enters the shared source limiter and returns the actual StrResponse through SharedHttpHelperAdapter. No second client or one-shot stream is introduced.
- Added transport-body and app-dispatch regression sources. Static source review only; tests have not been executed. No Gradle, CI, APK, artifact download or server action. Glide/media, WebView/webJs and remaining response/error timing parity remain open.

## 1471 — AnalyzeUrl mutable header and CookieStore semantics (not executed)

- Request dispatch now honors JS-visible headerMap mutations and preserves the upstream distinction between source proxy metadata and URL-option headers. CookieStore values and CookieJar marker use the existing app store/transport.
- Added focused regression source and test backend cleanup; no tests or Gradle tasks were executed. Glide/media, multipart and WebView/webJs remain open; first-layer CI remains blocked.

## 1470 — AnalyzeUrl UrlOption ABI source migrated (not executed)

- Added the pinned nested UrlOption accessors and AnalyzeUrl.paramPattern, plus timeout/boolean and dnsIp helper functions.
- Added focused UrlOption regression source. No Gradle/test/CI/APK run. Mutable headerMap, multipart, Glide/media and WebView/webJs remain open; first-layer CI remains blocked.

## 1469 — AnalyzeUrl call-site adapter source added (not executed)

- Restored the fixed-package AnalyzeUrl entry point used by the existing JsExtensions network/download/archive/font helpers. URL JS/template/options and ordinary/binary/response/stream calls route through the existing installed SourceRequestClient and limiter.
- BadcatReadingEngineFactory installs the same durable SourceLoginSessionRequestClient used by reading services; no second OkHttp client or CookieStore is created.
- Added focused regression source; no Gradle/test/CI/APK run. UrlOption ABI, mutable headerMap, Glide/media, multipart, WebView/webJs and full upstream exception/timing parity remain open. First-layer CI remains blocked.

## 1468 — Cronet engine/callback/interceptor source migrated (not executed)

- Added Cronet engine setup, callback/redirect/body streaming and upload providers, plus the Cronet interceptor adapter into the existing source transport. Proxy clients remain OkHttp-only; CookieStore is shared.
- Added provider/dispatcher regression source; no artifact download, Gradle test, CI or APK run. AnalyzeUrl call sites remain open; first-layer CI remains blocked.

## 1467 — Correct Cronet version BuildConfig string literals

- Corrected the Kotlin DSL escaping for the two Cronet BuildConfig string fields. The generated Java constants now receive quoted string literals, rather than embedded backslash characters.
- Static source review only. No Gradle/configuration execution, artifact download, tests, CI or APK. The Cronet loader and runtime remain unverified.

## 1466 — Cronet 152 dynamic loader source migrated (not executed)

- Added the pinned SHA-256-guarded ASM adaptation and wired Cronet 152 Java artifacts, Loader, BuildConfig fields and release shrinker rules. No artifact download, Gradle execution, CI or APK run.
- CronetHelper, callback/upload chain, interceptor and shared per-proxy CookieStore integration remain open; first-layer CI remains blocked.

## 1465 — Cronet AppConfig host settings source added (not executed)

- Added the pinned Cronet preference switch and String/List custom-host map facade with Android regression source. No instrumentation, Gradle, CI or APK run.
- Cronet runtime/loader/interceptor integration remains open; first-layer CI remains blocked.

## 1464 — Cronet 152 artifact provisioning source added (not executed)

- Pinned versions, explicit seven-JAR/five-ABI download task and upstream ABI MD5 manifest are in main; no downloads, Gradle run, CI, APK or server action occurred.
- Stage 3 remains open. Cronet Loader/runtime/interceptor integration and AnalyzeUrl call sites remain prerequisites; first-layer CI is still blocked.

## 1463 — Close an owned response if coroutine cancellation wins handoff dispatch

- Hardened the caller-owned response handoff with the cancellable-continuation `onCancellation` callback. If the coroutine is cancelled after the response is resumed but before the caller receives it, the transferred handle is closed instead of leaking the live response body/socket.
- Removed an unused response reference from the handoff path; cancellation while waiting for headers still cancels the active Call, and the callback closes a response that arrives after cancellation.
- Static source review only. No Gradle/test/CI/APK/server action; the existing lifecycle regression sources remain unexecuted.

## 1462 — Add raw byte and caller-owned InputStream APIs

- Added raw byte and live InputStream adapter APIs over the same caller-owned OkHttp response; close/cancel ownership is explicit. Regression sources are not executed. No Gradle/CI/APK/server action; first-layer CI remains blocked pending full Stage 3 closure.

