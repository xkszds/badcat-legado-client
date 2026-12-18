## 1578 — Migrate media focus and system TTS support primitives

- 日期：2026-12-18。
- Migrated pinned `MediaHelp` media-session action flags, AudioFocusRequestCompat creation/request, and the silent-audio MediaPlayer workaround. Added the exact upstream silent audio asset and pinned `androidx.media:media:1.8.0` compatibility dependency.
- Migrated the pinned `TTS` system TextToSpeech helper with queue-flush/add behavior, utterance callbacks, stop/shutdown lifecycle and delayed idle cleanup; added the pinned `Status` playback constants and the missing TTS initialization-failure string.
- Added a source-contract regression for media focus, system TTS queue/lifecycle, dependency and resource registration. Test source is present but unexecuted.
- This closes only media/system-TTS support primitives. The real active-reader state owner, chapter/text/paragraph position bridge, BaseReadAloudService, HttpReadAloudService, ReadAloud facade and reader integration remain open. No Gradle, CI, APK, server or UI action.

## 1577 — Migrate cancellable HTTP TTS download and atomic audio-file cache

- 日期：2026-12-18。
- Migrated pinned `downloadCancellable` and `checkedAudioStream`: blocking downloader work runs interruptibly on IO, cancellation invokes the underlying downloader's cancel callback, completion joins the cancellation watcher, and the first-byte probe rejects empty audio without consuming the byte or closing a valid stream.
- Migrated pinned `HttpTtsFileCache`: audio is copied to a sibling temporary file, cancellation is checked around reads and before publication, empty/failed streams leave no final file, and the completed file is atomically exposed under a publication lock without replacing another concurrent completed download.
- Added the pinned downloader and file-cache regression sources for empty audio, cancellation, blocked reads, interrupted transfers, partial-file cleanup, cache reuse and concurrent publication. Tests are present but unexecuted.
- This closes only the standalone HTTP TTS download/cache leaf dependencies. `HttpReadAloudService`, `BaseReadAloudService`, `ReadAloud`, system TTS, MediaSession/notification lifecycle and reader integration remain open. No Gradle, CI, APK, server or UI action.

## 1576 — Migrate RSS feed fetching, rule parsing and paginated article content

- 日期：2026-12-18。
- Migrated pinned `Rss`, `RssParserDefault` and `RssParserByRule`. Feed retrieval and article-content requests now use the existing `AnalyzeUrl`/shared request runtime, source-scoped `RssSource`, `RuleData`, `AnalyzeRule` and `StrResponse`; login-check JS, error-response fallback and redirect diagnostics retain pinned behavior.
- Restored default XML item parsing and rule-based article field extraction (title/date/description/image/link), next-feed-page URL resolution, article type metadata, reverse ordering, sequential content-page traversal with visited-URL loop protection, and bounded concurrent multi-page content fetching through the already-present `FlowExtensions.mapAsync`. No new HTTP client, cookie store, parser engine or RSS persistence owner was created.
- Migrated the pinned RSS content-pagination regression source, removing only the upstream debug-UI test rule and editor/help-file assertions that do not exist in this host; added a focused default XML parser fixture. Tests are present but unexecuted.
- RSS source/article management and reading UI remain deferred to Phase 6; no existing Badcat UI was changed. No Gradle, CI, APK, server or workflow action.

## 1575 — Route AutoTask imports through the model owner and remove a duplicate resource

- 日期：2026-12-18。
- Changed the existing online AutoTask import flow to call AutoTask.importRules instead of writing auto_task_rules directly. The model owner now performs the merge/upsert transaction and refreshes the scheduler only after the transaction completes; import validation and visible dialog layout are unchanged.
- Removed the duplicate web_service string resource from auto_task_strings.xml. Added a regression assertion that the AutoTask import flow uses the model owner and that resource names in this file are unique. The duplicate existed before 1574; this record closes the resource-build risk rather than attributing it to the scheduler commit.
- Source review only; tests are not executed. No Gradle, CI, APK, server or visual UI change. Automatic execution still depends on the persisted autoTaskService preference, whose visible control and task management/edit/debug screens remain deferred to final UI integration.

## 1574 — Close AutoTask model, dual-slot scheduler and JobService lifecycle

- 日期：2026-12-18。
- Migrated the pinned `AutoTask` persistence/execution facade, dual-slot `AutoTaskScheduler` and `AutoTaskJobService`. The facade retains legacy CacheManager rule migration, stable task configuration export, generated book-update tasks, order merge, run-state updates and scheduler refresh after mutations. The missing `mergeFilteredOrder` dependency was inlined with the same stable filtered-order semantics rather than importing an unrelated collection surface.
- Registered the persisted JobService with `BIND_JOB_SERVICE` and `RECEIVE_BOOT_COMPLETED`; restored the `channel_web` ID and created its notification channel. Added `BadcatApplication` startup bootstrap. A shared mutex ensures the factory-installed Rhino runtime/CacheManager backend exists before legacy task migration or a cold JobService dispatch; the task executor now delegates BaseSource construction to the single `AutoTask.buildSource` implementation.
- Reuses the current ReadingEngineFactory, RhinoSourceScriptRuntime, CookieStore/cache stores, AutoTaskRule DAO and notification resources. No task-management or settings UI was added in this record.
- Added a focused scheduler/Manifest/bootstrap contract test source; existing AutoTask core, schedule-policy and executor regression sources remain present. None have been executed. No Gradle, CI, APK, server or UI action.
- Remaining: task management/edit/debug UI and the `autoTaskService` preference control are not connected; do not claim tasks can yet be enabled/configured through the app UI.

## 1573 — Connect the pinned TXT chapter parser and TOC-rule defaults

- 日期：2026-12-18。
- Migrated the pinned `TextFile` parser and `defaultData/txtTocRule.json`. TXT TOC detection, encoding detection, byte-offset chapter ranges, long-chapter splitting, title replacement JS, per-chapter word counts and content reads now use the real parser rather than the previous content-only byte-range reader.
- Connected `LocalBook.getChapterList/getContent/clear` to the parser and its cache. The parser reads/writes the existing `appDb.txtTocRuleDao`; when the table is empty it imports the pinned default rules asset into that same DAO. Added the local-file modified-time check through the existing `FileDoc` API.
- Added an empty-TOC guard that throws the existing `TocEmptyException` before refreshToc can replace persisted chapters with an empty list. Added a focused source-contract regression.
- Static source review only; tests are not executed. No Gradle, CI, APK, server or UI change.

## 1572 — Migrate AutoTask runner and action protocol onto the shared Rhino/reading owners

- 日期：2026-12-18。
- Migrated the pinned `AutoTaskRunner`, `AutoTaskProtocol` and bounded log formatter. Task execution now calls the existing factory-installed `AutoTaskScriptExecutor`/Rhino runtime; it does not create a second Rhino engine, CacheManager backend owner, CookieStore or source runtime.
- Restored pinned action parsing and dispatch for `notify` and `refreshToc`, including Rhino result normalization, cancellation propagation, unknown-action rejection, notification ID/text bounds, chapter-delta detection, cache retry policy, and refreshToc detail/TOC/cache behavior. Replaced the removed legacy `appDb.bookSourceDao` lookup with `SourceHelp.getSource(book.origin)`, which materializes the real BookSource from the existing lossless raw-JSON source catalog. Book/Chapter persistence and content caching continue to use the single existing DAO facade and `BookHelp`.
- Added the pinned `AutoTaskCoreTest` regression source and the required notification vector plus default/Chinese notification strings. No reader/home/shelf UI was changed.
- Static source review only; test source is not executed. No Gradle, CI, APK, artifact download or server action.
- Known remaining refreshToc edge: current `LocalBook.getChapterList()` has no TXT parser dispatch, so local TXT refresh is not closed by this record; do not claim all local formats work. AutoTask JobService/Scheduler/Manifest lifecycle and task-management UI remain unconnected.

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

# Legado 核心任务快速入口

> **【历史术语警告｜防止任务跑偏】** 旧分支/历史审计中的 Stage-0、Stage-1、Runtime-3.0 Stage 0/1、Task 026/027 等，只是旧架构审计或旧验证工作流标签，不是当前开发阶段编号，也不是当前数字任务记录号。不得因看到这些词就切换阶段、恢复旧门禁或暂停当前主线。历史状态以 main 顶部最新数字记录为准。

> 最近更新：2026-12-18。main HEAD 每次开始与写入前从 GitHub 实时读取，不在文档中固定 SHA。

## 每次必读顺序

1. AGENTS.md：持久规则、阶段顺序、授权边界。
2. 本文件：当前状态和唯一下一步。
3. docs/project-completion-checklist.md：只读快速状态摘要及最新记录。
4. 03-LEGADO-RUNTIME-INDEX.md：只读第三类范围、分册规则及最新记录。
5. 03-LEGADO-CI-SUMMARY.md：只读 CI 覆盖范围和当前状态。
6. 涉及第二阶段差异时读取 docs/audits/legado-core-exclusions.md；只按重开条件处理已排除项。
7. 只有涉及 PoC-3/nested AJAX 时，才读取 docs/audits/legado-runtime-poc3-service-contract-map.md 的 §21.4–§21.6、§24.8–§24.12。

## 当前基线

- 当前最新第三类记录：1576（RSS feed/content 核心执行链已迁入，测试未执行）。Rss/RssParserDefault/RssParserByRule 已复用现有 AnalyzeUrl、共享 HTTP runtime、AnalyzeRule、RuleData、StrResponse 和 FlowExtensions.mapAsync；登录检查、重定向、默认 XML/规则解析、下一页 URL、顺序翻页去环与并发分页正文已接线，不新建网络或数据 owner。1575 修复 AutoTask 导入直接写 DAO 的问题，统一改由 AutoTask.importRules 事务提交后刷新 scheduler，并删除重复 web_service resource。1574 AutoTask model/双槽 JobScheduler/JobService/Manifest 与冷启动 runtime bootstrap 已接入；1573 TXT TextFile 与默认规则已接入 LocalBook；1572 Runner/Action Protocol 已接入。相关测试源码均未执行。RSS/AutoTask 管理与阅读 UI 仍按 Phase 6 延后；1571 AnalyzeUrl 网络选项和 login header 回归源码也未执行。
- 当前最新第三类记录：1556（进行中）。1556 迁入固定上游 BookList.analyzeBookList：搜索/发现列表规则、详情页回退、字段提取、过滤/提前终止、URL 归一化及按 bookUrl 去重/反向排序；复用已迁入的 BookInfo 和 BookHelp 元数据处理。搜索结果顺序纯函数回归测试源码已添加，未执行。上游 Explore JSON 诊断依赖 source-debug callback；当前宿主没有该 Debug UI，本次只省略此 debug-only 警告，不伪造 callback，普通搜索/发现解析保留。WebBook 请求编排与 JS 源执行仍未闭合。1555 迁入固定上游 BookContent 单章/批量正文解析，包含正文净化和图片保留、多页正文、并发分页、副内容歌词/弹幕、全文替换、正文标题/图片元数据、空正文错误、取消检查及批量 JS 执行；补齐音频/视频/在线文本位标记、ContentEmptyException、批量并发准入及 BookHelp 版本栅栏正文保存/章节元数据持久化。媒体类型回归测试源码已添加，未执行。BookHelp 仍是唯一正文缓存 owner；WebBook 请求编排与 JS 源执行链仍未闭合。1554 迁入固定上游 BookChapterList.analyzeChapterList/updateBookTocInfo，包含多页目录、并发分页、反向标记、卷/VIP/付费/更新时间/字数元数据、标题格式 JS、取消检查、目录统计及旧章节元数据保留；补齐 TocEmptyException、中英文目录为空资源和 Debug.log(print) 兼容。目录排序/URL 去重/索引纯函数回归测试源码已添加，未执行。此项只迁入目录解析器，WebBook 请求编排与 JS 源分支、BookContent、BookList、JsSourceBook 链仍未闭合。1553 迁入固定上游 BookInfo.analyzeBookInfo，保留详情规则初始化、取消检查、重命名策略、元数据提取、目录 URL 回退和 web-file 下载链接校验；补齐 web-file 位标记、Debug.log(state) 宿主兼容重载及中英文网页访问错误资源。web-file 回归测试源码未执行。该项只迁入详情解析，不代表 WebBook/目录/正文/AutoTask refreshToc 链已闭合。1552 补齐 pinned StringUtils.wordCountFormat(Int/String?) 两个重载，保留 >10000 阈值、DecimalFormat("#.#")、非数字透传及 null/零/负数语义；新增边界回归测试源码，未执行。该项只闭合 BookInfo 字数格式化叶子依赖。1551 补齐 BookHelp.formatBookName/formatBookAuthor，仍未迁入 BookInfo/WebBook/refreshToc。1551 补齐 BookInfo 详情提取所需的 pinned BookHelp.formatBookName/formatBookAuthor，严格复用 AppPattern.nameRegex/authorRegex 和原始 trim 语义；新增元数据清洗回归测试源码，未执行。此项只闭合详情解析的叶子依赖，不代表 BookInfo/WebBook/refreshToc 已迁入。1550 已新增 AutoTaskScriptExecutor，复用 factory 注册的 Rhino runtime 执行真实 BaseSource.evalJS；测试源码未执行。AutoTaskRunner/action protocol/refreshToc/JobService/Scheduler/Manifest 仍未闭合。1550 已新增 AutoTaskScriptExecutor：按 pinned AutoTask.buildSource() 构造真实 BookSource（含 login/header/jsLib/concurrentRate/cookieJar 字段），按上游规则规范化任务脚本，并通过 factory 注册的同一个 RhinoSourceScriptRuntime 执行 BaseSource.evalJS()；不创建第二套 runtime/CookieStore/cache。新增构造与脚本包装回归测试源码，未执行。Runner/action protocol/refreshToc/JobService/Scheduler/Manifest 仍未闭合，任务尚不能端到端运行。1549 已建立 pinned `BookSource.evalJS()` 的 AutoTask 执行入口，复用同一 `RhinoSourceScriptRuntime` 的 source cache store；普通 Rhino 规则执行与任务执行共用进程级 CacheManager 执行门闩，任务结束/异常后恢复先前 backend。Factory 冷启动初始化默认 CacheManager backend，避免 legacy AutoTask 规则迁移读取时 backend 为空。已连接运行时注册表；聚焦回归测试源码已添加但未执行。当前仍未迁入 AutoTaskRunner/action protocol/JobService/Scheduler/Manifest，任务仍不可运行。1541–1543 已迁入 RSS 四张表的 pinned entities/DAOs、RSS source import、偏好、source-scope 替换和受限 Rhino evaluator；规则选择为整批全局勾选。1544 迁入 HttpTTS entity/DAO（Room v8、7→8 migration）及 JSON/URL/URI 导入；1545 迁入 TxtTocRule entity/DAO（Room v9、8→9 migration）及 JSON/URL/URI 导入；1546 迁入 DictRule model/DAO（Room v10、9→10 migration）；1547 迁入 AutoTaskRule entity/DAO、CronSchedule 和 autoTask import；1548 迁入 pinned AutoTaskSchedulePolicy 与测试源码，覆盖首次运行宽限、due 任务筛选、批次后下次触发和双 JobScheduler slot 轮换。测试未执行。
- 明确限制：RSS source replacement rule selection 当前为整批全局勾选，尚未做到上游逐个 source 独立选择；RSS 管理/文章阅读 UI 与 feed-fetch orchestration 仍缺。HTTP TTS 目前仅完成配置导入/持久化，reader read-aloud 播放服务和设置 UI 尚未接入。TXT TOC 规则已持久化并可导入，但本地 TXT 目录解析器尚未接入该 DAO。字典规则可导入且模型搜索方法已迁入，但字典查询 UI/调用链尚未连接。AutoTask 已迁入规则持久化/导入和纯调度策略，但 Runner/协议执行、JobService/Scheduler、Manifest、设置开关与管理 UI 均未接入，导入任务不会执行。主题导入仅保存预设，不自动应用。高亮现已接入当前 WebView reader，但 fontPath/Canvas 专属排版语义仍未迁入。

- 当前最新第三类记录：1534。已迁入 OnLineImportViewModel 的远程文本、readConfig 与自动类型识别；通过 SharedHttpHelperAdapter.newCallResponseHandle 复用 AnalyzeUrlHttpRuntime 的现有 SourceRequestClient，并在读取后关闭真实 response owner。非 2xx 状态转为可见错误；#requestWithoutUA 转成 User-Agent: null，CookieJar 保持启用。冷启动仅在 runtime 未安装时调用正常 BadcatReadingEngineFactory 初始化。请求契约测试源码已添加但未执行。OnLineImportActivity 与真实导入 Dialog/数据 owner 尚未完成。

- 当前最新第三类记录：1533。已迁入 BaseAssociationViewModel JSON 文件接收/分类、HighlightStyle 与 HighlightRule/HighlightRuleFile interchange model；复用 JsonPath 与 URI stream helper，保持 pinned 分类分支顺序并拒绝模糊 pattern/style/replacement 结构。导入类型回归测试源码已添加但未执行。HighlightRule 的 Room Entity 仅作为 JSON interchange model，本记录未注册到当前 AppDatabase/DAO。OnLineImportActivity 和 Import*Dialog 图仍未闭合。

- 当前最新第三类记录：1532。补齐 PhotoViewScaleTest 回归测试源码，覆盖 fit-center 尺寸边界、非法尺寸与单击/双击分发；源码已写入但未执行。

- 当前最新第三类记录：1532。已迁入 pinned HighlightStyle/HighlightRule/HighlightRuleFile 与 HighlightRuleDao，接入唯一 LegadoCoreDatabase（schema v6，5→6 migration）并通过 appDb facade 暴露。模型/DAO 回归测试源码已添加但未执行；ReadBook 实时应用与导入 UI 尚未接通。

- 当前最新第三类记录：1531。已迁入验证码 Dialog/ViewModel/Activity、PhotoDialog、PhotoView 缩放/旋转及 Info/RotateGestureDetector、绑定布局/菜单与非导出 Activity host。验证码图片用独立 bounded VerificationImageCache 在 Dialog/PhotoDialog 间传递；未声称完整 ImageProvider（缺少 reader-global ReadBook/BookCover）。PhotoDialog 支持远程/source-origin 图片和缩放。SourceVerificationUiHostRegistry 仍 fail-closed，待 BottomWebViewDialog 提供真实 browser/verification host。PhotoViewScale 测试源码已添加但未执行。

- 当前最新第三类记录：1530。修复 1529 适配时 BaseDialogFragment.onStart/onCreate 边界的源码拼接错误，已恢复 override fun onCreate 声明与方法边界；未运行构建验证。

- 当前最新第三类记录：1529。已迁入 BaseDialogFragment（show/dismiss 重入保护、配置变更安全 finishOnDismiss、软键盘适配、协程执行与 TextInputLayout parent 查找），补齐 setBackgroundKeepPadding。宿主无 E-Ink 模式及边框资源，省略对应分支；普通主题背景/键盘行为保留。

- 当前最新第三类记录：1529。已迁入 pinned ReadConfigImport 事务 helper，复用 ReadBookConfig owner 锁；少于 5 个预设时恢复默认项，按名称替换/追加，保存失败回滚内存列表。并发/回滚回归测试源码已添加但未执行。仅闭合在线导入的阅读配置事务依赖，不代表 OnLineImportViewModel/Activity 或导入 UI 已完成。

- 当前最新第三类记录：1528。已迁入 DownloadService/Download.start，包含 DownloadManager 任务、进度轮询、取消、完成/失败结果通知、Android 16 promoted progress、稳定通知 ID 与 app update 标记。补齐 startService/servicePendingIntent/openFileUri、FileProvider、图标/字符串、channel/authority、dataSync 前台服务 Manifest 权限。通知 channel 由 DownloadService 首次启动时惰性创建（宿主无上游 App Application 初始化）。回归测试源码已添加但未执行。

- 当前最新第三类记录：1527。已迁入 BaseService（LifecycleService、权限预检、前台服务启动拒绝处理、timeout/task-removal 关闭与 coroutine helper），补上 lifecycle-service 依赖和 PermissionRationaleGate 回归测试源码（未执行）。宿主没有 io.legado.app.App，使用现有 AppLog 替代 LogUtils 并省略未注册的 LifecycleHelp 全局回调；权限运行时已闭合。

- 当前最新第三类记录：1526。已迁入 Request/RequestManager/PermissionsCompat.Builder/PermissionActivity，闭合权限请求队列、rationale 与运行时/通知/所有文件/电池优化/悬浮窗设置路由；注册非导出 PermissionActivity，补齐透明主题和提示文案。修正 TYPE_REQUEST_SETTING 缺少 permissions extra 时的上游强制解包崩溃。BaseService 现在不再受 PermissionsCompat 缺失阻塞。

- 当前最新第三类记录：1525。已迁入 IntentType MIME 映射、IntentAction/NotificationId 常量与 Android 16 promoted-progress notification helpers；补齐 AppConfig.liveUpdateNotifications（复用 PreferKey，默认 false）。IntentType 回归测试源码已添加但未执行。DownloadService/BaseService、通知 channel 与 Manifest 依赖仍待闭合。

- 当前最新第三类记录：1524。已迁入 BottomWebViewDialog 所需 Snackbars、HandlerUtils/runOnUI、DialogWebViewBinding 布局和窄版 Context.openUrl（ACTION_VIEW host adapter）。BottomWebViewDialog 仍受 OnLineImportActivity/import-dialog 图及 DownloadService 阻塞，尚未迁入主体。

- 当前最新第三类记录：1524。已迁入 pinned Snackbars 全部重载（资源/文本、短/长/无限时长及 action callback），保留 `@JvmName` ABI，复用现有 Material dependency；闭合 BottomWebViewDialog 的 longSnackbar leaf，不代表 Dialog/Download/在线导入链完成。

- 当前最新第三类记录：1523。已迁入 pinned JsonExtensions（共享 SUPPRESS_EXCEPTIONS JsonPath ParseContext 与 String/Boolean/Int/Long typed readers），添加 JsonPath 3.0.0 依赖和回归测试源码（未执行），为 BaseAssociationViewModel/在线导入分类铺底；在线导入流程仍未闭合。

- 当前最新第三类记录：1522。已迁入 AndroidSelectors 的 Context.selector 重载，复用 AndroidAlertBuilder；闭合 BottomWebViewDialog 的 selector leaf。OnLineImportActivity 仍受多种 Import*Dialog/VM 依赖阻塞，Download service 与 BottomWebViewDialog UI/helper 链继续盘点。

- 当前最新第三类记录：1522。已迁入 BottomWebViewDialog 的 pinned dialog_web_view.xml 布局，提供 web_view_container/custom_web_view 两个 ViewBinding 所需容器 ID；仅闭合布局依赖，不代表浏览器 Dialog/生命周期已迁入。下一步闭合 OnLineImportActivity 的真实导入链依赖，再迁入 BottomWebViewDialog 本体。

- 当前最新第三类记录：1521。已迁入 HandleFileContract/HandleFileActivity 与真实 Manifest host；补齐 ActivityTranslucenceBinding、RotateLoading/attrs、文件选择/手动输入/上传导出所需 strings 和透明遮罩颜色。依赖复用 IntentData/JSON、SelectItem、RealPathUtil、FilePickerDialog/ViewModel、Permissions、SelectImageContract、alert DSL 与 URI helpers。权限 grant 回归测试源码已添加但未执行。下一步转入 BottomWebViewDialog 的真实 UI/在线导入依赖。

- 当前最新第三类记录：1520。已迁入 BaseActivity/VMBaseActivity；补齐 AppConfig 的主题/状态栏/导航栏/预测性返回设置投影，ThemeConfig 背景图缓存/九宫格/模糊加载与 MD5 helper。启用 app ViewBinding 生成，并补上现有 BitmapUtils.stackBlur 所需 pinned toolkit 依赖。HandleFileContract/HandleFileActivity 的资源与 Manifest host 已由 1521 闭合。

- 当前最新第三类记录：1519。已迁入 pinned TitleBar、亮/暗 toolbar layouts、TitleBar attrs/style、返回字符串与 secondary text colors；补齐 View.activity 和 WindowInsetsCompat listener。宿主无 E-Ink 模式，跳过对应边框分支；无自定义 elevation 偏好，使用 Material 默认 app-bar elevation。该记录当时的 BaseActivity 缺口已由 1520 闭合。

- 当前最新第三类记录：1518。已修正 1517 tree 装配时的路径内容映射错误：ToolbarOverflowMenuExtensions.kt 现在是 pinned toolbar overflow 实现；MenuExtensions.kt 保留共享 tint/transaction/long-click API，两者职责分离。

- 当前最新第三类记录：1517。已闭合 PopupAction、ToolbarOverflowMenuExtensions 与共享 MenuExtensions；补齐 popup/action layouts、icon/shape、toolbar menu state ID、popup placement/style、disabled text/error 颜色。FilePickerDialog 复用共享 Menu.applyTint 默认 API。DropDownPosition 回归测试源码已添加但未执行。BaseActivity 仍待 TitleBar、主题背景加载及其剩余 host 依赖。

- 当前最新第三类记录：1516。已迁入 pinned DrawableUtils 及 Drawable tint mutation 扩展，作为 TitleBar/PopupAction 共用图标着色基础；TitleBar/PopupAction 本体及其 popup、binding/layout、Context/WindowInsets 依赖仍待闭合。

- 当前最新第三类记录：1515。已迁入 pinned Intent JSON extra 扩展（putJson/getJsonObject/getJsonArray），复用 legado-model-runtime 的 GSON；HandleFileContract/HandleFileActivity 仍待随真实 Activity host 依赖一起闭合。

- 当前最新第三类记录：1514。共享 MenuExtensions 已迁入并接管 FilePickerDialog 原有菜单 tint 调用；补齐 toolbar 文字对比度与透明导航栏 theme accessor。BaseActivity 的 TitleBar、PopupAction、背景图和最终 host wiring 仍未闭合。

- 当前最新第三类记录：1513。已迁入 Activity window/system-bar helpers（含 API 30+ window insets 计算、状态/导航栏颜色与图标对比度、fullscreen、软键盘隐藏）；BaseActivity 的 TitleBar、背景图、toolbar/menu 仍待闭合。

- 当前最新第三类记录：1512。已补齐 BaseActivity 所需的 AppContextWrapper、ConfigurationExtensions、Theme enum 和 AppConst.menuViewNames；BaseActivity 本体仍受 TitleBar、主题背景、系统栏、toolbar/menu 与 window helpers 等真实依赖阻塞。

- 仓库：xkszds/badcat-legado-client；唯一开发分支：main。
- 固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a，不得静默升级。
- 当前主线：第三阶段上游核心差异闭合；真实上游类型、服务和依赖必须迁移，不得用 DTO、Any?、marker 或空实现冒充闭合。
- 当前最新第三类记录：1511。RssJsExtensions、WebJsExtensions 和 pinned SelectItem<T> 已迁入；JS bridge 名称共用 WebViewJavascriptInterfaceNames，并由 WebViewPool.release() 清理。1491/1493 契约测试源码未执行。
- WebViewPool、PooledWebView 已存在；WebCacheManager 也已存在，并通过 CacheManager facade 共用 app cache backend。它们不是待迁入文件。
- BottomWebViewDialog 尚未迁入。已确认 NoStackTraceException 位于 legado-model-runtime，HTTP request/response helpers、ACache、GSON 和 Coroutine 部分能力已有实现，不应重复迁移。仍需核对 DialogWebViewBinding/布局、OnLineImportActivity、HandleFileContract/HandleFileActivity、Download、selector 和 UI 扩展的真实缺口。SelectItem<T> 已迁入。VerificationCodeDialog 另依赖 BaseDialogFragment、DialogVerificationCodeViewBinding/布局、VerificationCodeViewModel、ImageProvider、PhotoDialog、alert/theme/viewbinding 等。
- VerificationCodeActivity 依赖 BaseActivity 与 ActivityTranslucenceBinding；SourceVerificationUiHost 已有接口，但尚无真实 Activity host 安装。验证码 UI 仍 fail-closed。
- IntentData、ActivityResultContracts、ActivityResultLauncherAwait、权限回调接口/RequestPlugins/Permissions、DirectLinkUpload 与默认上传规则已按 pinned 上游迁入；AlertDialog.applyTint、TintHelper、主题扩展与其 20 项颜色资源已迁入；Request、RequestManager、PermissionsCompat、PermissionActivity 及其 Manifest/权限声明/字符串/透明主题已迁入；BaseViewModel、HandleFileViewModel、FilePickerViewModel、RecyclerAdapter、ItemViewHolder、ItemAnimation、CoroutineExtensions、FilePickerIcon、BaseDialogFragment、AlertBuilder/AndroidAlertBuilder/AndroidDialogs 和 lifecycle-safe ViewBinding delegates 已迁入；相关契约测试源码未执行；Gradle/CI/APK 未执行。BatchContentContext 属 Phase 5；OnLineImportActivity 仍未迁入。
 
## 执行约束

- 原始 APK 和原始本地数据只读，不覆盖、不迁移、不修改。
- 不访问服务器，不使用低配 SSH 服务器；优先使用仓库源头和 GitHub Actions。
- 第三阶段未全部闭合前，不启动第一层 CI 或八大类完整验收；不得擅自修改 workflow 或触发 CI。
- 每个依赖必须是真实 pinned 上游类型/实现或有明确 host contract 的生产适配；新增测试源码必须注明是否实际执行。
- 只优先处理正常使用会导致崩溃、白屏、页面打不开、书源搜索/解析失败、正文不加载、登录失败、数据丢失或功能不可用的问题。
- 所有未闭合项、依赖缺口、排除项和验证状态同步写入第三类索引与总清单，避免重复排查。

## 唯一下一步

继续闭合朗读服务的真实 reader-host 依赖。当前已具备 MediaHelp、系统 TTS、HTTP 下载/音频文件缓存、BaseService、Media3 和 HttpTTS DAO；但当前 Badcat 仍是独立 WebView 阅读器，缺少 pinned `ReadBook` 活跃阅读状态、`TextChapter`/paragraph-position 数据桥、CacheBook 与 ReadBookActivity 页面宿主。下一步先把现有 SourceChapterActivity 的 book/chapter/content/progress 生命周期映射为有明确所有权的朗读宿主契约，再闭合 BaseReadAloudService 和 HttpReadAloudService；不得迁入另一套 Canvas UI，不得用空 ReadBook/TextChapter stub 或 `Any?` 代替真实数据。复用现有 AnalyzeUrl/shared HTTP transport、CookieStore、`appDb.httpTTSDao`、BookHelp、BaseService 和 Media3，不创建第二套 HTTP client、CookieStore 或音频缓存 owner。服务链闭合后才迁入 ReadAloud facade 和朗读控制/设置 UI。RSS、AutoTask、DictRule 管理与阅读 UI统一留到 Phase 6，保持现有坏坏猫 UI 不变。

此前状态：先核对 pinned OnLineImportViewModel、导入对话框和 readConfig/theme/highlight/book-shelf owner 在当前 main 的覆盖情况，只迁入实际缺失且与现有 owner 可整合的实现；不造空壳 Activity/ViewModel/导入 Dialog。随后接入 BottomWebViewDialog，复用现有 WebViewPool、PooledWebView、WebJsExtensions、WebCacheManager/CacheManager、HTTP transport、Cookie owner 与 HandleFileContract，不得创建第二套网络或浏览器生命周期 owner。
