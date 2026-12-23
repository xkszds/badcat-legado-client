## 2026-12-23 — PoC-3 六项确定性门禁第一层执行证据（Run #585）

- 精确 SHA：`3394aa3341ed550cc87090e85d6fc70fc8ddbaf4`；workflow `448736911`，event `push`，Run ID `51226671160`，run #585。全部 job/step success。Integration contract 1,252/1,252；App JVM 1,313/1,313；failures/errors/skipped 均为 0。报告 artifact：`17616694774`。
- 按 §21.6.1 的真实测试映射核对 XML：
  1. Gate 1：`RhinoNestedEvaluationContextTest` 7/7，及 `RhinoSourceScriptRuntimeTest.nestedAjaxEvaluationUsesCurrentRhinoContextWithoutReacquiringSourceMutex`，均通过。
  2. Gate 2：`LegadoJavaAjaxRequestAdapterTest` 31/31、`AnalyzeUrlSharedTransportTest` 11/11；同一 runtime suite 中 URL-js/transport/bodyJs 顺序、当前 scope 与失败请求数回归均执行通过。
  3. Gate 3：`RhinoSourceScriptRuntimeTest` 中 typed host failure、parent cancellation/active transport cancellation 回归，以及 `RhinoSyncHttpBridgeTest` 2/2，均通过。
  4. Gate 4：`SourceRequestPolicyCompositionParityTest` 1/1 与新增 `BadcatFactoryCompositionRequestParityTest` 1/1；后者从两个实际 factory 根经 Rhino `java.ajax` 到 recording transport，比较实际收到的请求策略，均通过。
  5. Gate 5：`LegadoJavaHelperAbiInventoryTest` 1/1，通过。
  6. Gate 6：`RhinoSourceScriptRuntimeTest` 中 `nestedHostTimeoutWrappedByRhinoBecomesRuleTimeout`、`nestedTimeoutBehindGenericCancellationWrapperBecomesRuleTimeout`、`parentJobCancellationWinsOverNestedTimeoutInRhinoCauseChain` 均通过。
- 证据边界：上述六项确定性测试映射已在同一精确 SHA 的第一层 App JVM 套件中执行通过。它们证明当前门禁回归，不等同于生产 nested AJAX 已启用，也不自动批准 PoC-3。§16 服务契约审计的剩余审查项仍需逐项确认；生产 composition roots 的 `sourceAjaxHostCall` 继续 unset，nested AJAX URL-option JS/bodyJs/WebView 保持 fail-closed，直至明确完成 PoC-3 审批。
- 第二层八大类及 Android instrumentation 的真实 Room → Search → Detail → TOC → WebBook Content → BookHelp persistence E2E 未启动；未构建 APK、未访问服务器、未修改原始 APK/数据。

### 第三类专属编号 337｜第三阶段 — CookieStore 域名键遵循固定上游 @js: URL 解析

- 日期：2026-12-21；承接记录 336；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 336 只修正 `setWebCookie()` 的 transport origin。其余 CookieStore 读写、删除和请求合并仍经 `cookieStoreKeyForUrl()` 直接调用 OkHttp `HttpUrl` 解析；固定上游 `NetworkUtils.getSubDomain()` 会先调用 `getBaseUrl()` 剥离 `@js:` 载荷。对 `https://host@js:'data:...'`，本地普通 Cookie 路径仍可能把包装地址作为错误键，导致同一 transport host 的 cookie 读写/删除/请求合并不一致。
- 修复：`cookieStoreKeyForUrl()` 统一委托固定上游 `NetworkUtils.getSubDomain(value)`。普通 HTTP(S)、IP、无效/非 URL 合成键及 `@js:` 包装地址均沿用同一上游解析规则；响应 Set-Cookie 仍按实际 HTTP 响应 `HttpUrl` 归桶，不新增第二个持久化 owner。
- 回归：新增 `@js:` 包装地址与普通 transport URL 得到相同 registrable-domain 键的契约用例，并保留非 URL 合成键用例。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；SharedPreferences 单一持久层与上游 Room 的实现差异、真实进程死亡/重启及 WebView Cookie 全生命周期仍未验证；PoC-3 仍 NOT APPROVED。

### 第三类专属编号 336｜第三阶段 — CookieStore WebView cookie origin 遵循固定上游 URL 解析

- 日期：2026-12-21；承接记录 335；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `CookieStore.setWebCookie` 使用 `NetworkUtils.getBaseUrl(url)`，该方法会先剥离 `@js:` 规则载荷，再提取 HTTP(S) transport origin。本地 CookieStore 曾用 `Uri.parse` 直接取 scheme/host/port；对 `https://host@js:'data:...'` 等合法书源地址，WebView cookie 写入 origin 会解析错误或被拒绝。
- 修复：统一改用与固定上游相同的 `NetworkUtils.getBaseUrl`，并使用上游 `splitNotBlank(";")` 分割 cookie 项；保留先清除 WebView session cookies、再逐项 setCookie 的既有行为。
- 回归：新增 WebView cookie origin 解析契约用例，覆盖 @js 包裹 URL、普通带路径/查询 URL 和非 HTTP(S) 输入。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；CookieStore 持久后端仍为 SharedPreferences，与上游 Room 的存储实现差异及真实进程重启/WebView 端到端生命周期仍未验证，PoC-3 仍 NOT APPROVED。

## 2026-12-21 — Pure-JS JsSourceEngine root BookSource identity correction (record 335)

- Pinned `JsSourceEngine.buildScope()` binds `java=this`, `source=source` and `sourceApi=source`, where `source` is the retained `BookSource`. Badcat's adapter adds a separate `sourceBinding: BaseSource` for request navigation, `java.getSource()` and Jsoup helpers; it must not replace the root source model.
- The local `buildScope()` had assigned `source/sourceApi` to `sourceBinding`, so the pure-JS runtime root differed from the pinned upstream contract even though the outer `RhinoSourceScriptRuntime` scope had already selected the pinned BookSource.
- Restored the root bindings to the real BookSource while retaining the navigation-bound BaseSource for Java/Jsoup request helpers. Added a regression with distinct BookSource and navigation-view instances, asserting both identity separation and BookSource mainJs access.
- Regression source authored, NOT RUN. This does not change production nested AJAX/WebView activation or any PoC-3 gate status.

## 2026-12-21 — Archive extraction failure cleanup (record 334)

- A first extraction that exceeded record 330's entry/output budget could leave earlier entries under the stable ArchiveTemp/<md5(filename)> path; a later same-name extraction could mistake the partial tree for a complete result.
- SourceScriptArchiveSupport.extract now removes the newly-created output directory on open/extraction failure, preserving any pre-existing successful directory already referenced by source JS. Added a regression that exceeds aggregate output budget after the first entry and verifies partial output removal.
- Corrected the CookieStore Android test's missing toHttpUrl extension import. No tests were run.
- Remaining PoC-3 differences: production nested callback disabled; SharedPreferences vs pinned Room cookie persistence and real WebView/process-restart lifecycle unverified; native archive Android packaging/fixtures unverified. PoC-3 NOT APPROVED.

## 2026-12-21 — Retire per-evaluation Rhino source callbacks and navigation state (record 333)

- `RhinoSourceLoginExtensions` is retained per source, while its source-bound BaseSource wrappers may also be retained by persistent JS globals. The previous implementation captured each invocation's Job, HTTP bridge, Jsoup/nested-AJAX callbacks and evaluator closures in those long-lived objects; closing the HTTP bridge alone did not retire those references.
- Added shared `SourceNavigationRuntimeState`; runtime-created wrappers dynamically resolve navigation context and host callbacks through that state. The Rhino evaluation `finally` path closes the bridge and clears the callbacks/context, so an older JS-retained wrapper no longer retains the completed invocation's Job/transport closures; its nested-host entrypoints become unavailable/fail-closed while pinned source identity remains intact. Also removed the unused per-source `javaExtensions` map, which had no read sites and unnecessarily kept each evaluation's `RhinoSafeSourceJavaExtensions`/`javaBridge` and closed-transport closures strongly reachable.
- Added `SourceLoginSessionTest.retainedSourceWrapperRetiresInvocationCallbacksAndNavigationContext`. Authored, NOT RUN. Static/non-runtime WebView wrappers retain their existing fixed-context behavior. PoC-3 remains NOT APPROVED and production nested AJAX/WebView remains disabled.

## 2026-12-21 — Atomic verification cancellation/UI callback handoff (record 332)

- Cancellation now publishes its terminal result and detaches the registered UI close callback while holding the same attempt lock used by late attachment and cleanup. Only after callback capture does it unpark the waiting thread and invoke UI closure. This prevents a woken waiter from clearing the attempt/callback before the Activity or WebView UI is closed.
- Added a 64-iteration waiter-cleanup race regression. Authored, NOT RUN. Together with record 331 this covers source-level cancellation/late-attachment ordering, not full Android Activity/WebView lifecycle. PoC-3 remains NOT APPROVED.

## 2026-12-21 — Verification UI late-attachment cancellation race (record 331)

- `SourceVerificationHelp.attachVerificationUi` now checks, under the attempt lock, both that the attempt is still the current map entry and that no result/terminal cancellation has been recorded. A late Activity attachment is rejected, allowing the existing Activity owner to finish instead of binding UI to an already-ended request.
- Added a regression for cancellation-before-attach. The test is authored but NOT RUN. This closes only the late-attachment race; Activity/WebView end-to-end lifecycle and PoC-3 remain unverified/unapproved.

## 2026-12-21 — Archive extraction resource quotas (record 330)

- `SourceScriptArchiveSupport` now enforces a default 10,000-entry ceiling (directories included) and a 64 MiB aggregate decompressed-output budget. The same bounded stream protects file extraction and JS archive-entry reads; limits are injectable for deterministic regression fixtures.
- Added regressions for entry-count overflow, per-read decompressed-byte overflow, and aggregate output overflow across multiple extracted entries.
- Source and test changes are committed on `main`; tests have not been run. Native archive packaging and Android fixture execution remain unverified. PoC-3 remains NOT APPROVED and production nested AJAX/WebView remains disabled.

## 2026-12-21 — File/archive capability and CookieStore lifecycle audit correction (record 329)

- Rechecked the current public helper implementation rather than relying on historical §18/§20 snapshots. The full file helper surface is present in `RhinoSafeSourceJavaExtensions`: app-cache-relative `getFile/readFile/readTxtFile/deleteFile/getTxtInFolder/downloadFile/cacheFile`; ZIP/RAR/7z URL-or-hex entry readers; and `unzipFile/un7zFile/unrarFile/unArchiveFile`. The production store uses canonical containment and the archive adapter uses libarchive; traversal/symlink and RAR/7z/ZIP failure fixtures are authored. The former “file/archive ABI absent; reject all calls” C disposition is superseded.
- Remaining file/archive differences are explicit: the host blocks arbitrary absolute filesystem escape and HTTP archive input inherits the shared response ceiling. Record 330 now adds a default 10,000-entry limit and 64 MiB aggregate decompressed-output quota to both extraction and JS entry reads. Native archive packaging and Android fixture execution remain unverified; do not claim this area fully accepted.
- Added Android CookieStore lifecycle regressions proving same-registrable-domain sharing across independently-created source-facing instances, persistent+session merge, session loss after simulated process-memory reset while persistent cookies remain, and removal of both tiers plus WebView-removal callback. This improves the cookie gate evidence but does not prove actual process-death durability or WebView import/export end-to-end.
- Cookie persistence intentionally remains on the single app-owned SharedPreferences backend because the current Room ownership boundary forbids a parallel Cookie Room entity/store. This is a storage-backend divergence from pinned upstream and must remain visible as an explicit architecture decision, not be reported as exact backend parity.
- Source/test/doc changes only. No Gradle/JUnit/instrumentation/compile/CI/APK/emulator/device validation was run; PoC-3 remains NOT APPROVED and production nested AJAX/WebView remains disabled.

## 2026-12-21 — Archive/font source receiver parity follow-up (record 328)

Record 327's source-bound wrapper dispatch inventory is now extended to deprecated `downloadFile(content,url)`, ZIP/RAR/7z string and byte-array extraction, `queryBase64TTF` and both `queryTTF` overloads. Those helpers create AnalyzeUrl requests or call other helper overloads, so they must execute on the wrapper receiver too. A reflection contract test asserts the complete source-sensitive override set. NOT RUN; PoC-3 remains unapproved.

## 2026-12-21 — BaseSource wrapper dispatch correction (record 327)

The current source-bound BaseSource wrapper now overrides receiver-sensitive pinned defaults to execute through the wrapper itself rather than Kotlin's delegated original receiver. This is required for the `JsExtensions` implementation to observe the wrapper's `getSource()`, navigation context and optional `SourceNestedAjaxHost`. It covers single/batch AJAX, connect, WebView/browser/verification, login/header script evaluation, download/cache and `cacheContent`; fallback Jsoup requests also use the wrapper receiver. Original BookSource identity is retained for source type, shared-global key and CryptoScope ownership. This closes a previously missed wrapper dispatch issue but does not enable production nested AJAX/WebView or approve PoC-3. Regression source NOT RUN.

## 2026-12-21 — Current source model closure correction (record 326)

The original sections 1–18 below are historical audit snapshots. Current `main` has since closed the concrete source model identity/ABI gap: `BaseSource` is byte-identical to pinned upstream; `BookSource` matches pinned fields/behavior; `JsExtensions` retains the full pinned interface/default methods with only the nested AJAX host seam additions. The actual BookSource object is materialized from the source raw-JSON snapshot, and the navigation-bound BaseSource wrapper preserves `getSource() === this`. `BatchContentContext?` is typed at the current host/session boundary. See record 326 and `legado-model-runtime-boundary.md` for the exact comparison and regression.

This does not make PoC-3 approved. The gate still requires implementation and deterministic evidence for each remaining A/B/C discrepancy in sections 18 and later: exact URL-option/response behavior, cookie persistence and WebView lifecycle, file/archive policy, cache and reader callback ownership, typed fail-closed behavior, complete method-to-owner/test mapping, and execution of the relevant test suites. Historical matrix rows saying the real BookSource/BaseSource types are absent are superseded; historical behavior gaps remain open unless a later source record explicitly closes them.

## 1584 — Reader snapshot to paragraph speech queue adapter

- `ReadAloudParagraphMapper` converts reader text ranges and typed image anchors into the existing `ParagraphItem` and `ParagraphPositionRange` contracts. Text is split around zero-width image items so canonical UTF-16 offsets remain accurate.
- The existing `ParagraphSpeechQueue` remains the sole chunking/silent-text filter. This is a service adapter only; no playback service is wired yet.

## 1583 — Chapter stop timer policy

- Added the pinned pure ChapterStopTimer helper and focused tests. It is not yet wired to a playback service or notification controls.

## 1582 — Typed chapter image-anchor mapping

- `ChapterContent` now carries ordered image anchors with source URL, alt text and UTF-16 text offsets. HTML extraction uses zero-width metadata markers internally and does not insert visible characters into chapter text.
- Fragment/page offsets are composed; text-changing replaceRegex or book purification invalidates anchors and sets `imageAnchorsComplete=false`. ReadAloudReaderSession and reader snapshots carry the same metadata.
- Current reader remains text-only; image metadata is for read-aloud position synchronization. Playback services remain open.

## 1581 — Process-scoped read-aloud session

- `ReadAloudReaderSession` retains the current ReadingEngine instance, source/book identity, BookChapter TOC, current immutable chapter snapshot and UTF-16 progress without retaining an Activity. Chapter loads are serialized and can continue after the reader is destroyed.
- The host registry has explicit `retainSession`/`releaseSession` semantics. The future foreground read-aloud service must retain on start and release on stop; Activity detach alone removes an unretained session.
- Image anchors are still missing from ChapterContent; BaseReadAloudService/HttpReadAloudService are not yet migrated.

## 1580 — Read-aloud text-position and host-loss boundary

- The current reader now publishes normalized UTF-16 paragraph ranges and invisible paragraph DOM attributes; `syncReadAloudProgress` scrolls the existing WebView to a spoken offset. Previous/next chapter callbacks are exposed.
- The weak registry retains the last immutable snapshot after Activity detach and reports host availability. This only permits finishing the current chapter; no process-scoped engine/TOC session exists yet.
- Image anchors remain unsupported: `ChapterContent` is plain text and the current parser strips image nodes. Do not claim image-position parity until typed image anchors are added to the parser/content contract.

## 1579 — Partial read-aloud reader host

- `ReadAloudReaderHost` is the typed bridge from the current Badcat `SourceChapterActivity` to a future read-aloud service. It exposes the real source/book/chapter/text snapshot, callback-based chapter loading and status reporting; the registry weakly references the Activity and identity-checks detach.
- The current chapter content model remains text-only. Stable paragraph/image UTF-16 mapping, progress synchronization, previous/next semantics and a process-scoped background session/lost-host policy are still open. Do not treat this as upstream `ReadBook`/Canvas parity or playback service closure.

## 1489 — Verification attempt/result lifecycle update

- The pinned `VerificationFlightRegistry` and `SourceVerificationHelp` attempt state are now present: source/host flight key, owner/waiter coalescing, timeout, cancellation, retry after abandoned owner, error propagation, result-key wakeup and cleanup.
- Activity launch is abstracted behind `SourceVerificationUiHost`; no host is currently installed, so browser/captcha calls fail closed. End-to-end support still requires `WebJsExtensions`, `BottomWebViewDialog`, `VerificationCodeActivity` and lifecycle install/clear wiring.

## 1488 — ThemeConfig and verification import update

- The current `JsExtensions.getThemeConfig()/getThemeConfigMap()` calls now resolve through the migrated pinned `ThemeConfig.getDurConfig(context)` projection and `Config.toMap()`; the full theme editor/apply/background-image lifecycle is not claimed.
- `SourceVerificationHelp` and `VerificationResult` were unused imports in the current `JsExtensions` interface and have been removed. This does not imply the upstream verification flow is complete: attempt correlation/result cleanup and interactive browser/verification UI remain open behind fail-closed host methods.

## 1487 — SourceHelp BookSource service update

- The supported BookSource portion of `SourceHelp` now uses the existing Room-backed `FileBookSourceCatalog`: explicit-key lookup from retained rawJson, 18+ filtered import, enable, single/bulk delete and custom-order repair.
- Bulk deletion validates all requested source/raw/SearchBook snapshots before any FK cascade in one transaction. Order repair uses the lossless persist path, retaining unknown JSON. Successful deletion clears SourceConfig keys, shared JS globals and AppCacheManager source variables.
- This does not claim full upstream SourceHelp parity: active reader lookup through ReadBook/AudioPlay/ReadManga remains unavailable; RSS catalog/article CRUD and video playback UI remain explicitly fail-closed until their real owners are migrated.

## 1486 — SourceConfig service update

- `SourceConfig` now preserves pinned score APIs and source-owned key cleanup. The protected-origin set is obtained from the existing Room-backed `FileBookSourceCatalog`; longest-known-prefix ownership matching is retained, and cleanup fails closed if the catalog cannot be read.
- `SourceHelp` remains the next source-service migration: its active reader contexts, BookSource CRUD/import/sort, 18+ filter, cache/shared-global invalidation and RSS path must be mapped to the existing source owner. No second source writer or empty same-name substitute is allowed.
- `SourceVerificationHelp` remains a separate UI/attempt-correlation lifecycle; `BatchContentContext` is Phase-5 and stays deferred.

# Legado runtime PoC-3 service contract map

Pinned upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`

Status: **first method-level audit tranche; not a completed PoC-3 gate and not an implementation approval.** This document records observed upstream behavior and the required host seam. It deliberately does not replace upstream implementations with same-name stubs.

## 1. BaseSource contract

Source: `app/src/main/java/io/legado/app/data/entities/BaseSource.kt`.

| Method family | Upstream behavior / side effects | State owner and dependencies | Host seam required | Badcat status / gap |
|---|---|---|---|---|
| Identity: `getKey()`, `getTag()`, `getSource()` | Stable source identity and source tag are exposed to JS extensions and rate limiting. | Concrete BookSource/RssSource model and source identity. | Immutable source identity + source-kind/tag provider. | Basic source identity exists; record 345 now preserves nullable getTag() instead of substituting sourceId when the tag/context is absent. |
| Login script: `getLoginJs()`, `getLoginUiJs()`, `isLoginUiV2()`, `hasLogin()`, `hasLoginForm()`, `login()`, `evalLoginUiV2()`, `evalLoginActionV2()` | Extracts inline JS or accepts direct login script; supports legacy login function and Login UI v2 state/action calls; binds `book`, `chapter`, state/form/action JSON and `java/source/sourceApi/baseUrl/cookie/cache`. | Login UI schema, Rhino runtime, source-scoped bindings, book/chapter context, UI callback lifecycle. | Typed login-form model + script invocation contract + UI interaction callbacks; preserve missing-function errors and return normalization. | 1161 adds legacy login metadata/defaults/login(); 1162 adds evalLoginUiV2/evalLoginActionV2 and active-context evalJS. Book/BookChapter remain opaque host values; full typed UI callback lifecycle is not yet proven. |
| Request headers: `getHeaderMap()`, `getLoginHeaderMap()`, `putLoginHeader()`, `removeLoginHeader()` | Evaluates dynamic header JS; merges default UA; optionally merges saved login headers; saving Cookie header also replaces CookieStore cookies; removal clears both login header and source cookies. Cancellation is rethrown, other header errors logged. | User-agent config, source login-header store, CookieStore, JS runtime and cancellation context. | Header evaluator + source-scoped credential store; preserve merge precedence and cancellation/error distinctions. | 1041/1042 already cover headerMapF bypass, default-UA timing, same-site login-header gate and URL-option precedence. 1144/1146 wire login-header CookieStore replacement/removal into all production runtime entry points; 1149 restores original JSON persistence and Unit return semantics; 1150 restores nullable getters and StringJsonDeserializer value semantics; 1151 makes the public extension's default cookie remover fail closed. 1145 evaluates dynamic BaseSource.header on ordinary gateway requests; 1147 adds upstream result/book/chapter default evalJS bindings; 1148 uses NativeJSON.stringify for Scriptable normalization. All new regressions remain unverified; nested direct Java HTTP callbacks are not yet integrated. |
| Login info: `getLoginInfo()`, `getLoginInfoMap()`, `putLoginInfo()`, `removeLoginInfo()` | Reads/writes AES-encrypted source login info; derives legacy UI defaults from RowUi JSON; excludes button rows; Login UI v2 starts with an empty map; prevents recursive initialization by source key. | Encryption/key provider, durable cache, RowUi schema, LoginInfoMapInitialization lock, JS runtime. | Secure credential vault + login-form default initializer + per-source single-flight/re-entry guard. | 1161 adds Android-ID AES/ECB/PKCS5-compatible persistence with plaintext migration, legacy RowUi defaults, button exclusion, Login UI v2 empty-map behavior and per-source re-entry protection. Cipher vector and runtime fixtures are authored but not executed. |
| Variables/data: `setVariable()`, `putVariable()`, `getVariable()`, `put()`, `get()` | Source custom variable stored under source identity; arbitrary key/value storage uses a separate `v_<source>_<key>` namespace; absent values return empty string. | Durable source-keyed key/value store. | Namespaced durable store with exact empty/null and overwrite behavior. | 1161 aligns sourceVariable_<sourceKey> and v_<sourceKey>_<key> namespaces, adds put/get and tests null deletion. Persistence migration and broader BaseSource lifecycle methods remain to audit. |
| Refresh/lifecycle: `refreshExplore()`, `refreshJSLib()`, `putConcurrent()` | Explore refresh clears source explore-kind cache; JS-lib refresh removes cached scope and remote library cache; concurrency update changes source rate-limit record. Refresh calls reject main-thread use. | Explore cache, SharedJsScope, remote JS cache, ConcurrentRateLimiter and thread policy. | Explicit source invalidation API and source concurrency policy service. | putConcurrent is wired to the shared Legado limiter; 1163 invalidates in-memory jsLib scopes and preserves source data; 1164 loads remote jsLib URL maps through sourceGet, caches them in the source-private file store, and refreshJSLib removes those remote cache entries. refreshExplore is wired through the per-source host capability and fails explicitly when no Explore cache adapter is supplied; no empty success callback remains. |
| JS execution: `evalJS()` | Creates bindings `java`, `source`, `sourceApi`, `baseUrl`, `cookie`, `cache`; chains source shared scope or CryptoJS scope; evaluates in Rhino. | Rhino bindings, source state, cookie/cache services, shared globals, coroutine context. | A single canonical source-script environment factory used by every execution path. | Bounded Rhino now uses a retained pinned BaseSource/BookSource binding, wrapped only to carry navigation context; `java`, `source` and `sourceApi` share that binding and `getSource()` returns the typed BaseSource. The Java helper ABI is frozen in the manifest. Full AnalyzeUrl nested URL-option JS/WebView behavior and PoC-3 gates remain open. |

## 2. JsExtensions contract

Source: `app/src/main/java/io/legado/app/help/JsExtensions.kt`. This interface is a JS ABI, not a utility bag. Preserve overloads and return shapes; do not silently omit methods.

| Method family | Observable contract | Required service / lifecycle | Current host assessment |
|---|---|---|---|
| Context: `getSource()`, `getTag()`, `getSourceNavigationContext()`, `getBatchContext()` | Supplies current source identity, logging tag, navigation coroutine context and optional batch-content context. | Per-evaluation execution context, source context and batch context. | The active batch context is owned per invocation by AnalyzeRule for ordinary contentBatch and JsSourceEngine for getContentBatch; WebBook dispatches to the matching owner. The nullable host-capability provider remains null outside those batch calls and is not the batch owner. |
| Batch cache: `cacheContent(chapter, content)` | Resolves wrapped JS chapter object, validates against active batch context and caches content to the correct chapter. | Chapter identity projection, batch operation, cache/persistence. | Java helper unwraps Rhino Wrapper chapter values and calls the active AnalyzeRule/JsSourceEngine BatchContentContext. The new engine batch entry reaches pinned WebBook for ordinary and JS sources; unsaved chapters are returned for single-chapter fallback. BatchContentContext captures request-start ContentSaveToken values and persists through BookHelp's existing write fence. |
| Reader control: `refreshBookInfo()`, `refreshBookToc()`, `refreshContent()` | Requests refresh of current book/detail/TOC/content state. | Reader lifecycle, UI dispatch, book/TOC persistence and active task cancellation. | All three JS methods delegate to per-source host capabilities. The production SharedPreferences host now publishes the pinned distinct EventBus events with payload `true`; other hosts remain fail-closed by default. Reader UI subscribers and observable end-to-end refresh behavior remain unconnected/unverified. |
| HTTP: `ajax()`, `ajaxAll()`, `ajaxTestAll()`, `connect()`, `get()`, `head()`, `post()` | Supports source-aware URL evaluation, request headers, CookieStore, rate limiting, timeout/retry, response wrappers and concurrent request arrays. | AnalyzeUrl, HTTP client selection, headers/cookies, proxy/DNS/redirect, rate limiter, response decoding and coroutine cancellation. | Exact overloads are exposed, including ajax callTimeout, ajaxAll/ajaxTestAll skipRateLimit, connect header/callTimeout and direct get/head/post timeout signatures. ajaxAll and ajaxTestAll accept unbounded URL arrays, run concurrently through host threadCount() (default 32), preserve input order, cancel sibling requests on first failure, and admit each normal request through the same source-keyed limiter as SourceHttpGateway; ajaxTestAll forwards its explicit timeout. Both skipRateLimit=true overloads now use a dedicated transport callback through the same bridge while bypassing only the source limiter; normal and bypass ajaxAll request factories preserve BaseSource and saved-login header layers and resolve static AnalyzeUrl URL options (method/headers/body/timeout/redirect/retry/type); URL-option js/bodyJs/webJs/WebView remain fail-closed pending nested Rhino execution gates. StrResponse callTime is now measured from the full transport/retry/response-body duration; StrResponse HTTP status/body metadata is preserved; `java.ajax` returns response bodies for non-2xx statuses instead of treating HTTP status as transport failure; ajaxTestAll maps test-mode network failures to pinned callTime error codes while ajaxAll continues to propagate transport exceptions. Full AnalyzeUrl URL-option js/bodyJs/header/cookie parity remains open. Batch worker count now reads and writes the pinned Legado AppConfig default preference key `PreferKey.threadCount` (default 32); legacy `legado_http_settings` values migrate only when the pinned key is absent. |
| WebView/browser: `webView()`, `webViewGetSource()`, `webViewGetOverrideUrl()`, `startBrowser()`, `startBrowserAwait()` | Executes JS in WebView, optionally extracts source or intercepts override URL, can wait for user interaction and refetch. | Android WebView, UI thread, navigation interception, user consent, lifecycle cancellation and result handoff. | Non-rule webView/webViewGetSource/webViewGetOverrideUrl route through pooled BackstageWebView; the host materializes retained BookSource rawJson, preserves dynamic/login headers and source tag, and writes page-completion cookies back through the existing CookieStore. `isRule=true` attaches the migrated WebJsExtensions/RssJsExtensions bridge; Activity-null asynchronous dispatch is bound to the active navigation Job and WebView.post. `startBrowser/startBrowserAwait` launch WebViewActivity with source identity, HTML preload, save/refetch policy and attempt key; `showBrowser` uses BottomWebViewDialog. These UI calls fail closed without a resumed BaseActivity/AppCompatActivity host. The pinned operation-scoped SuppressSourceNavigation policy still gates browser/openUrl/video calls when AppConfig.blockSourceNavigation is enabled. |
| Verification: `getVerificationCode()` | Opens/coordinates verification-code UI and returns the user-provided result. | Verification activity/browser, per-attempt correlation, cancellation and timeout. | BaseActivity/AppCompatActivity installs a lifecycle-bound SourceVerificationUiHost while resumed. Captcha launches VerificationCodeActivity; browser verification launches WebViewActivity with source identity and attempt key; `showBrowser` uses BottomWebViewDialog. SourceVerificationHelp retains attempt correlation, timeout, cancellation and result cleanup. Calls fail closed without a live Activity host; Android/UI E2E remains unverified. |
| Script/file: `importScript()`, `getFile()`, `readFile()`, `readTxtFile()`, `deleteFile()`, archive extraction and archive-entry reads | Resolves permitted files, reads bytes/text with charset detection, imports scripts and extracts ZIP/RAR/7z contents. | Sandboxed file roots, archive libraries, charset detection, path traversal protection, quotas and cleanup. | Private cache path/canonical boundary, binary read, delete Boolean, folder read and ZIP/RAR/7z extraction/entry APIs exist. Native archive ABI payload and real ZIP/RAR/7z read-entry fixtures are present; record 361 adds Android instrumentation source for ZIP extraction through production FileSourceScriptLocalFileStore + native libarchive. The test is NOT RUN; RAR/7z extraction, API28/API35 ABI and exact resource-budget boundary behavior remain unverified. |
| Download/cache: `downloadFile()`, `cacheFile()`, `getZipByteArrayContent()`, `getRarByteArrayContent()`, `get7zByteArrayContent()` | Downloads or materializes content, infers type, stores files and retrieves archive entries. | HTTP gateway, cache/file store, MIME/type resolution, size/time quotas. | URL download/cache and archive-entry helpers exist; deprecated hex download overload is exposed through an explicit AnalyzeUrl type-resolution capability and fails closed until connected. ACache binary/string TTL, typed CacheManager and memory/disk tiers are implemented; WebCacheManager remains distinct. |
| Cookie: `getCookie(tag)`, `getCookie(tag,key)` | Reads the cookie header/key from CookieStore for the supplied tag/domain string; URL-specific matching is provided by CookieStore's domain logic, not by a sourceId-only map. | Global/domain CookieStore, session-cookie merge and WebView cookie integration. | `SharedPreferencesSourceCookieJar` now uses the registrable-domain namespace, persistent + in-memory session merge, 4096-character pruning and one-time migration from legacy source-isolated cookies. BackstageWebView page-completion CookieManager-to-CookieStore writeback is now wired to the existing domain-global jar; full WebView login lifecycle and instrumentation remain unverified. |
| Concurrency: `singleFlight()`, `lock()`, `tick()` | Per-source keyed single-flight, reentrant lock and bounded counter semantics. | Shared SourceLock service, timeout bounds and LRU counter lifecycle. | 1165 ports pinned SourceLock semantics with 300-second maximum wait, reference-counted lock entries and 4096-entry LRU tick counters; runtime methods and ABI regressions authored, not executed. |
| Chapter number: `toNumChapter()` | Converts 第…章 titles with full-width normalization and Chinese numeral conversion. | Pinned title-number pattern and StringUtils.stringToInt semantics. | 1166 ports the pinned converter and adds runtime/ABI regression; authored, not executed. |
| File/cache/ZIP: `cacheFile()`, `readFile()`, `getZipByteArrayContent()`, `getZipStringContent()` | Caches URL text with TTL, reads opaque download bytes and extracts named entries from ZIP input (URL or hex). | Source-private file store, URL-MD5 cache key, TTL and charset detection. | URL cache, file helpers and ZIP/RAR/7z entry helpers are present; the 8 MiB archive-input cap remains a documented safety difference and requires an explicit parity decision. |
| Encoding/format: byte/string conversion, Base64, hex, URI, HTML formatting, time formatting, t2s/s2t | Exposes exact JS helper signatures and charset/flag behavior. | Codec/charset/locale/timezone and HTML formatting helpers. | Added charset overloads, Android Base64 flags, nullable byte-array decoding and Long time-format signatures; encodeURI now matches pinned URLEncoder semantics. Malformed input and remaining hex/HTML locale edge cases still need fixture-by-fixture comparison. |
| Font/media: `queryBase64TTF()`, `queryTTF()`, `openVideoPlayer()` | Font query/metadata and video-player launch helpers. | Font parsing/cache, Media3/player UI and activity lifecycle. | `queryBase64TTF/queryTTF` return the pinned QueryTTF model and use the shared four-entry AppCacheManager QueryTTF cache; `replaceFont` applies the pinned glyph mapping. `openVideoPlayer` is source-aware and launches SourceVideoPlayerActivity backed by Media3 and SharedTransportHttpDataSource. Full VideoPlayService overlay/notification/playlist-rule parity belongs to fifth-category PPRule; UI/real-media E2E remains unverified. |

## 3. SharedJsScope contract

Source: `app/src/main/java/io/legado/app/model/SharedJsScope.kt`.

- Local `RhinoSharedJsScopeManager` now stores the weak LRU jsLib scopes, CryptoJS compile cache, owner/thread Crypto scopes, secure random and creation locks in its companion object. Distinct `RhinoSourceScriptRuntime` manager instances therefore share one process-global scope cache; remove through any manager invalidates the same jsLib scope and shared-global namespace (record 1340).
- The first manager instance supplies the app-private remote-jsLib file-cache store used by the process-global manager. Production runtime instances use the same app-private namespace; test seams can inject isolated stores only before a shared scope is created.
- Record 1345 restores the public fixed-package `io.legado.app.model.SharedJsScope` facade and registers the first active runtime manager as its process-wide backend. The pinned `BaseSource.getShareScope()` extension now resolves through this facade; ordinary and pure-JS source bindings retain the pinned BaseSource/BookSource identity through the source-bound wrapper. Record 1669 keys CryptoScope ownership to the retained pinned BookSource rather than a transport DTO. Remaining open work is full nested AnalyzeUrl URL-option JS/WebView behavior and PoC-3 gate validation, not absence of the extension or source identity.

- `getScope(jsLib, context)`: returns null for blank library; hashes the library text; loads a cached shared scope or serializes creation per library key; installs CryptoJS, evaluates inline or remote JS libraries, prevents later global extensions, and stores a weak reference.
- Remote library map values are fetched over HTTP and cached by URL hash. A failed download raises a source-visible error; it is not silently ignored.
- `getCryptoScope(owner, context)`: CryptoJS scope is separated by owner identity **and thread identity**, serialized during creation, weakly held and patched so random bytes use SecureRandom.
- `remove(jsLib)`: removes remote library cache files, the compiled/shared scope entry and namespaced shared-global state.
- Creation locks are reference-counted and released in finally; stale weak references are removed. Scope extension prevention is part of the observable lifecycle.
- Required host services: remote JS fetch/cache, per-source/per-thread scope ownership, shared-global-state namespace, secure random provider, compile cache, lifecycle invalidation and coroutine cancellation.
- 1164 now parses JSON jsLib maps, fetches absolute URL values in map order through sourceGet, caches scripts under the shared URL-MD5 namespace, and evicts those entries on refreshJSLib. Remaining differences: compiled/shared-scope weak-reference lifecycle, CryptoJS owner+thread identity, extension-prevention boundary and cross-runtime global-state ownership are not yet proven.

## 4. JsSourceEngine contract

Source: `app/src/main/java/io/legado/app/model/jsSource/JsSourceEngine.kt`.

- Each function call builds a fresh bindings scope; requires nonblank `mainJs`; binds `java`, `source`, `sourceApi`, `baseUrl`, `cookie`, `cache` and named arguments.
- Chains the source shared JS scope (or CryptoJS scope), evaluates `mainJs`, then invokes the requested top-level function using the supplied argument names.
- Required call behavior: mandatory function absence throws a clear error; optional function absence returns `exists=false`; optional invocation is a single scope build/evaluation path rather than a separate probe followed by a second run.
- Normalization: null/Undefined -> null; strings/CharSequence -> string; Scriptable objects/arrays -> Rhino-native JSON.stringify with cancellation-aware context; other wrappers are unwrapped or Gson serialized.
- Batch content sets a temporary BatchContentContext only for the call and clears it in finally.
- Current Badcat runtime has bounded Rhino, persistent mainJs, nested source/jsLib scope, remote jsLib map loading, source identity/header/login helpers and context accessors. Complete JsSourceEngine fresh-call scope semantics, optional-function behavior, exact overload ABI and batch-context lifecycle remain gaps.

## 5. AnalyzeRule contract

Source: `app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeRule.kt`.

- Instance state includes source/rule data, chapter, next-chapter URL, batch context, content/base URL/redirect URL, JSON/regex mode, parser instances, rule/regex/script caches, local bindings, weak top-scope reference, coroutine context and rule name. This is intentionally stateful and must not be shared across unrelated concurrent operations.
- `setContent(content, baseUrl)` rejects null, detects JSON vs DOM input, sets base URL and resets CSS/XPath/JSONPath parser instances; Scriptable input now serializes with its true top-level Rhino scope before selector dispatch (record 363).
- Public extraction surface includes `getStringList`, `getString`, `getElement`, `getElements`; these support multiple parser modes and stage dispatch. The pinned source also has mode switching for Default/CSS, XPath, JSON, JS, Regex and WebJS; rule splitting, `@put`, replacement, chained extraction and URL-aware handling are part of semantics.
- JS binding contract includes `java`, `cookie`, `cache`, `source`, `book`, `result`, `baseUrl`, `chapter`, `chapters`, `title`, `src`, `nextChapterUrl`, `rssArticle`, `fromBookInfo`, plus optional paragraph/page locals.
- Variable write precedence: chapter -> book -> ruleData -> source. Read precedence: local bindings -> special `bookName/title` -> chapter -> book -> ruleData -> source -> empty string.
- `ajax(url)` uses AnalyzeUrl with current source/book/coroutine context. `reGetBook()` and `refreshTocUrl()` are preUpdateJs-only operations with network and book-state side effects.
- Current Badcat dispatcher covers a bounded subset of CSS/XPath/JSONPath/regex and some stage chains. Full AnalyzeRule modes, source-rule tokenization, @put ordering, WebJS, complete JS bindings and operation callbacks are not complete.

## 6. AnalyzeUrl contract

Source: `app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt`.

- Constructor retains raw rule URL, source, optional rule data and coroutine context; initialization resolves script interpolation, page parameters, URL option suffix and URL encoding semantics.
- URL option model includes method, charset, origin, retry, type, WebView use, headers, body, WebJS, timeout, redirect policy, DNS IP, JS/body-JS, server ID and WebView delay. These are behavior-bearing options, not decorative JSON fields.
- Request execution exposes string response, raw response, byte array, input stream and upload paths. It also handles data URI, proxy client selection, DNS override, Cronet selection, source headers/cookies, per-source concurrency limiting, retries, redirects, content-type/charset decoding and error response conversion.
- JS interpolation uses source shared scope and request-specific bindings. Persistent put/get storage is source-keyed. Body JS may transform outgoing request body; response processing can decode JSON/XML and run response/body transformations.
- Required host seam: parsed URL/request specification + injectable transport + source cookie/session jar + rate limiter + proxy/DNS policy + WebView capability + response decoder + script context + cancellation budget.
- Current Badcat HTTP gateway supports bounded HTTP(S), request headers, per-source Cookie jar, redirects and cancellation. Full URL option matrix, proxy/DNS/Cronet/WebView, upload/input-stream/raw response semantics and every retry/charset/error mapping remain unproven.

## 7. CookieStore and CacheManager contracts

Sources: `help/http/CookieStore.kt`, `help/CacheManager.kt`.

- CookieStore is an app-wide domain cookie service backed here by `SharedPreferencesSourceCookieJar` (persistent name/value maps in app-private preferences plus in-process session maps), not a second Room entity. It supports set, replace, get, get-by-key, remove, clear and WebView cookie writes. The fixed-package CookieManager now adapts OkHttp/Jsoup response cookies, request Cookie-header merge, per-key removal and WebView import to that same owner.
- CacheManager is not a single string map: it has typed get helpers (Int/Long/Double/Float/ByteArray), persistent key/value cache with expiry, in-memory cache, file cache and delete operations; other objects such as WebCacheManager/AppCacheManager have distinct ownership. Badcat's RhinoSourceCacheExtensions now exposes Any put, typed getters, ByteArray storage/read, typed memory entries, TTL and the ACache file namespace; the fixed-package WebCacheManager facade and JavaScript annotations are restored over the same backend, but no WebView addJavascriptInterface host is wired yet. Room-backed persistence and end-to-end WebView lifecycle remain unverified.
- Badcat's `SharedPreferencesSourceCookieJar` now uses the same registrable-domain namespace as pinned upstream: cookies are shared across sources for the same domain, with persistent and in-process session values merged and the 4096-character pruning behavior retained. The persistence backend differs from upstream Room (SharedPreferences instead), and BackstageWebView page-completion writeback is now wired but unverified. Do not reintroduce sourceId partitioning; this intentionally restores upstream cross-source cookie sharing.

## 8. Login and verification contract

Sources: `model/login/LoginUiV2.kt`, `help/source/SourceVerificationHelp.kt`, `ui/login/SourceLoginJsExtensions.kt`.

- Login UI v2 is a structured state/action protocol, not merely evaluation of a login URL. It requires form schema, current state JSON, action name, submitted form JSON, book/chapter context and normalized JS result.
- Legacy login UI derives default values from RowUi entries; button entries are excluded from persisted credential map.
- Verification is correlated by a unique attempt key and calling thread; it can coordinate concurrent callers, wait for UI/browser result, refetch after successful user interaction, propagate failures, abandon/release leases and clean up attempts.
- UI-dependent login/verification must be exposed as asynchronous host capabilities with explicit cancellation and lifecycle ownership. A background JS host thread cannot directly create/own an Activity.
- Current Badcat status: login status check and source-scoped cookie/header storage exist in reduced form; interactive login form, browser verification, attempt correlation and exact legacy UI compatibility remain open.

## 9. Threading, cancellation and error invariants

- Rule and source JS evaluations must receive the caller's coroutine context; timeout/cancellation must interrupt Rhino execution and cancel all HTTP child calls owned by that evaluation.
- Source scopes and mutable AnalyzeRule instances must not be shared across unrelated concurrent operations. Shared JS library state is separate and must follow the upstream source/thread/global-state key rules.
- UI callbacks (login, WebView, browser, verification, video) must be marshalled to the Android UI lifecycle and must complete/fail/cancel exactly once.
- CancellationException is not a normal parse/network error. It must propagate through all wrappers and release locks, request handles, verification leases and file/cache resources in finally.
- Error conversion must preserve upstream distinctions between malformed rule, unsupported mode, network failure, timeout, missing function, empty result and user cancellation.

## 10. PoC-3 gate status

This first tranche provides a concrete method-family contract map for the core source/runtime boundary. It is **not yet a complete call-site map**: direct caller locations, all overload parameter/return contracts, exact exception behavior for each JsExtensions method, and the full AnalyzeUrl option matrix still need a second source pass.

Do not register a compile source slice yet. The next audit pass must add:
1. direct caller paths for each contract family (BookList, BookInfo, BookChapterList, BookContent, login UI, source verification and browser/WebView);
2. exact JsExtensions overload signatures and JS-visible return shapes, including null/empty/error behavior;
3. the remaining AnalyzeUrl URL option and response transformations;
4. a per-service table showing which existing Badcat service can be reused unchanged, which needs an adapter, and which capability is missing;
5. deterministic fixture/test names for each contract before any source is compiled into a PoC-3 slice.


## 11. Second pass: exact JS ABI overloads and return/error semantics

Pinned source: `JsExtensions.kt` at the upstream commit above. The list below records the overloads that must remain distinct at the JS boundary. Kotlin default/overload convenience methods are part of the effective ABI where Rhino exposes them.

### 11.1 Context and batch

- `getSource(): BaseSource?`, `getTag(): String?`, `getSourceNavigationContext(): CoroutineContext`, `getBatchContext(): BatchContentContext?`.
- `cacheContent(chapter: Any?, content: String): Boolean`: requires an active batch context; accepts a wrapped chapter object or chapter URL; throws outside batch mode; ensures Rhino context active before write.
- `refreshBookInfo()`, `refreshBookToc()`, `refreshContent()`: post distinct EventBus events with refresh flag true. These are observable reader actions, not status setters or no-op methods.

### 11.2 HTTP method-by-method ABI

| JS-visible signature | Return / behavior | Error / rate-limit details |
|---|---|---|
| `ajax(url: Any): String?`; `ajax(url: Any, callTimeout: Long?): String?` | Accepts string or list (uses first element); constructs AnalyzeUrl and returns response body. | Logs request failure and returns stack-trace text; after failure it calls Rhino context ensureActive so cancellation is not swallowed. |
| `ajaxAll(urlList: Array<String>): Array<StrResponse>`; `ajaxAll(urlList: Array<String>, skipRateLimit: Boolean): Array<StrResponse>` | Runs concurrent requests using `mapAsync(AppConfig.threadCount)`; each URL gets its own AnalyzeUrl; preserves list order in returned array. | Each request's AnalyzeUrl can fail; cancellation propagates through runBlocking/context. Optional flag skips per-source rate limit only. |
| `ajaxTestAll(urlList: Array<String>, timeout: Int): Array<StrResponse>`; overload with `skipRateLimit: Boolean` | Concurrent probe requests with explicit timeout; returns StrResponse for each, using callTime error codes rather than throwing ordinary request errors. | -1 configured timeout, -2 socket timeout, -3 DNS, -4 connection refused, -5 socket, -6 SSL, -7 other; cancellation still must not be treated as a probe error. |
| `connect(urlStr: String): StrResponse`; `connect(urlStr: String, header: String?): StrResponse`; `connect(urlStr: String, header: String?, callTimeout: Long?): StrResponse` | Returns StrResponse and supports explicit JSON headers and optional call timeout. | Ordinary failures become StrResponse containing stack trace; cancellation is rechecked and propagated. |
| `get(urlStr: String, headers: Any?): Connection.Response`; overload with `timeout: Int?` | Jsoup GET with redirect following disabled, content type unrestricted, source concurrency limiter and optional timeout (default 30,000 ms). | Returns live Jsoup Response semantics including headers/body/status; this is specifically used for redirect interception and is not the same as ajax. |
| `head(urlStr: String, headers: Any?): Connection.Response`; overload with `timeout: Int?` | Same request policy as get, but HEAD and no response body expected. | Source rate limiter, redirects disabled, optional 30,000 ms default timeout. |
| `post(urlStr: String, body: String, headers: Any?): Connection.Response`; overload with `timeout: Int?` | Jsoup POST with caller-supplied body/headers; redirects disabled and content type unrestricted. | Same source rate limiter and optional timeout policy. |
| `webView(html: String?, url: String?, js: String?): String?`; overload with `cacheFirst: Boolean` | Loads supplied HTML or URL in BackstageWebView, injects JS, returns JS result or source text. | Rejects main-thread call; uses source headers/tag and optional cache-first. |
| `webViewGetSource(html,url,js,sourceRegex)`; overloads add `cacheFirst` and `delayTime: Long` | WebView page load plus source URL regex extraction. | Rejects main-thread call; delay and cache flags affect extraction lifecycle. |
| `webViewGetOverrideUrl(html,url,js,overrideUrlRegex)`; overloads add `cacheFirst` and `delayTime: Long` | Captures an intercepted/overridden navigation URL. | Rejects main-thread call; not equivalent to HTTP redirect following. |
| `startBrowser(url,title)`, overload with `html: String?` | Opens in-app browser for manual anti-bot verification. | UI may be blocked depending on operation/source state; this is an asynchronous UI capability. |
| `startBrowserAwait(url,title)`; overloads add `refetchAfterSuccess: Boolean`, `html: String?` | Waits for user verification; returns `StrResponse`, or refetches original URL when verification result requests it. | Requires background thread and source; correlated verification flight, timeout/poll/cancellation and UI lock semantics. |
| `getVerificationCode(imageUrl: String): String` | Opens verification-code UI and waits for entered text. | Requires source and background execution; cancellation must release verification attempt. |

**Important:** `ajax`, `ajaxAll`, `ajaxTestAll`, `connect`, Jsoup `get/head/post`, and WebView/browser are not interchangeable. A single transport facade cannot claim parity unless it deliberately preserves each return model and failure policy.

### 11.3 File, archive, cookie and helper overloads

- Script import/cache: `importScript(path): String`, `cacheFile(url): String`, `cacheFile(url, saveTime: Int): String`, `downloadFile(url): String`, deprecated `downloadFile(content,url): String`.
- Cookie: `getCookie(tag): String`, `getCookie(tag,key: String?): String`. `tag` is the CookieStore lookup key/domain string used by the upstream implementation, not the Badcat sourceId. A key lookup returns the matching cookie value or empty string.
- Encoding: `strToBytes(str)`, `strToBytes(str,charset)`; `bytesToStr(bytes)`, `bytesToStr(bytes,charset)`; `base64Decode(str?)`, overload with charset and overload with flags; `base64DecodeToByteArray(str?)`, overload with flags; `base64Encode(str)`, overload with flags; `hexDecodeToByteArray(hex)`, `hexDecodeToString(hex)`, `hexEncodeToString(utf8)`.
- Formatting: `timeFormatUTC(time: Long, format: String, sh: Int)`, `timeFormat(time: Long)`, `encodeURI(str)`, overload with charset; `htmlFormat(str)`, overload with redirect URL; `t2s(text)`, `s2t(text)`, `getWebViewUA()`.
- Files: `getFile(path)`, `readFile(path): ByteArray?`, `readTxtFile(path)`, overload with charset, `deleteFile(path): Boolean`; archive extraction `unzipFile`, `un7zFile`, `unrarFile`, `unArchiveFile`; folder read `getTxtInFolder(path)`.
- Archive entries: `getZipStringContent(url,path)`, overload with charset; corresponding RAR and 7z string overloads; `getZipByteArrayContent(url,path)`, `getRarByteArrayContent(url,path)`, `get7zByteArrayContent(url,path)`.
- Font: `queryBase64TTF(data)`, `queryTTF(data,useCache)`, `queryTTF(data)`, and text replacement overloads. Navigation/diagnostics also include `toNumChapter`, `toURL` overloads, `toast`, `longToast`, `log`, `logType`, `randomUUID`, `androidId`, `openUrl` overloads, `showBrowser` overloads, `singleFlight`, `lock`, `tick`, and reader/theme config getters.
- Path behavior is part of the contract: upstream resolves relative paths under app external cache, checks canonical descendant of safe parent, and rejects traversal. ZIP/RAR/7z helpers accept either absolute URL or hex-encoded bytes and return null/empty when entry is missing according to the specific overload.
- Badcat now exposes the method-name/overload surface for source files, ZIP/RAR/7z archives, CacheManager, encoders, browser/WebView/verification, font/media, reader refresh and theme/config helpers. Pure file/archive/cache/encoding helpers have implementations; UI/reader/font/media/verification and selected HTTP variants route through explicit per-source host capabilities and fail closed until a real host provider is connected. HTTP response wrappers and QueryTTF remain local adapters, not the pinned concrete types.

## 12. Second pass: concrete upstream caller map

| Upstream caller / path | Runtime contracts exercised | Why it matters for porting |
|---|---|---|
| `model/webBook/BookContent.kt::analyzeContentBatch` | AnalyzeRule, currentCoroutineContext, BatchContentContext, `java.cacheContent`, per-source ConcurrentRateLimiter, JS evaluation. | Normal book-source batch content and fallback of unsaved chapters; chapter object identity is by index, not URL alone. |
| `model/jsSource/JsSourceBook.kt::getContentBatchAwait` | JsSourceEngine, optional `getContentBatch`, `java.cacheContent`, batch context cleanup. | JS source missing optional batch function returns all chapters for ordinary single-chapter fallback; context closes in finally. |
| `model/webBook/WebBook.kt::getContentBatchAwait` | Dispatches ordinary sources to BookContent and JS sources to JsSourceBook. | This is the orchestration join; implementing only one path misses the other source kind. |
| `model/webBook/WebBook.kt` search/detail/TOC/content operations | AnalyzeUrl and AnalyzeRule through search/detail/catalog/content rules. | The same URL engine is reused across all book lifecycle stages; do not implement search-only semantics and assume reader parity. |
| `help/source/SourceVerificationHelp.kt::getVerificationResult` | `startBrowser`, `startBrowserAwait`, `getVerificationCode` lifecycle, verification-flight lease, UI lock and attempt key. | Verification is coordinated across threads/callers and must propagate cancellation/abandon leases. |
| `model/rss/Rss.kt` | AnalyzeUrl for RSS sort/feed retrieval. | URL/runtime semantics are shared beyond book sources. |
| `ui/browser/WebViewModel.kt` | AnalyzeUrl and WebView response path. | Browser UI and AnalyzeUrl are coupled; WebView cannot be substituted by ordinary OkHttp. |
| `help/glide/LegadoDataUrlLoader.kt`, `help/book/BookHelp.kt` | AnalyzeUrl byte-array loading. | Images/covers and other binary assets need byte response semantics, not UTF-8 text only. |
| `model/VideoPlay.kt` | AnalyzeUrl for media URLs. | URL type/options and player lifecycle are relevant to video sources. |
| `lib/webdav/WebDav.kt` | AnalyzeUrl parses `serverID` used to resolve WebDAV server authorization. | `serverID` is not an ordinary HTTP header/transport field. |
| `ui/main/bookshelf/BookshelfViewModel.kt`, `ui/association/AddToBookshelfDialog.kt` | Parse UrlOption `origin` to select the original source for a book URL. | `origin` is source-routing metadata, not a request-header field. |
| `app/src/main/assets/web/help/md/jsHelp.md` | Publicly documented JS API signatures for ajax/ajaxAll/ajaxTestAll/connect/get/head/post/WebView/browser/verification/file/archive helpers. | JS help docs are part of compatibility expectations and supply fixture examples. |

## 13. Badcat service reuse / adapter / missing capability matrix

The following reflects actual current `main` source, not planned work:

| Upstream capability | Existing Badcat implementation | Decision |
|---|---|---|
| HTTP transport | `SourceRequestClient`, `SourceHttpRequest`, `OkHttpSourceRequestClient`, `SourceRequestFactory`, `SharedHttpHelperAdapter` | Reuse as the only transport kernel. The adapter exposes a live caller-owned Response/ResponseBody handle, StrResponse, raw byte-array and live InputStream APIs; request-builder helpers cover headers, GET query variants, form, multipart and JSON; ResponseBody helpers cover text/BOM/charset and ZIP decompression. Regression sources exist but remain unexecuted. Exact AnalyzeUrl call-site closure remains open; do not add a second client. |
| Static URL option subset | `LegadoUrlResolver`, `LegadoResolvedUrl`, `SourceRequestFactory` | Adapter only. Current supported fields include method, headers, body, timeout, redirect, retry, charset and page token. Scripted URL preprocessing is rejected. |
| URL option gaps | same | Current ordinary `SourceHttpGateway` path carries and executes URL-option `js` before request construction and `bodyJs` after the response; `dnsIp/resolveIp` and `type` are supported by the resolver/factory/transport path. `webView/webJs` and escape-charset behavior remain unsupported/deferred and must fail closed rather than silently pretending to execute. Nested `java.ajax` has its own bridge path and does not inherit the ordinary gateway's js/bodyJs ordering. |
| Method semantics | `SourceRequestFactory` | Current `main` uppercases the method and maps only POST→POST and HEAD→HEAD (except binary `type` requests map HEAD→GET); every other value maps to GET, matching the pinned AnalyzeUrl compatibility branch. |
| Retry defaults | `LegadoUrlResolver`, `SourceHttpRequest`, `OkHttpSourceRequestClient` | Current `main` defaults retryCount to 0 and preserves explicit counts; transport retries only completed retry-eligible HTTP responses (non-success, non-3xx), closes each response before retry, and adds no separate application-level I/O retry loop. OkHttp's own `retryOnConnectionFailure` remains enabled. This matches the pinned default and the documented transport policy; no outstanding default-1 discrepancy remains. |
| Source cookies | `SharedPreferencesSourceCookieJar`, fixed-package `CookieStore` and `CookieManager` | Domain-global persistent/session merge, request/response adapters, getCookie(tag) namespace, replace/key removal and WebView import are now wired to one store. Remaining difference: SharedPreferences rather than Room persistence; BackstageWebView page-completion cookie writeback is wired but not yet end-to-end validated. |
| Login header/info | `SourceLoginSessionStore`, `RhinoSourceLoginExtensions`, `SourceLoginSessionRequestClient` | AES-encrypted login info, RowUi legacy defaults, dynamic header evaluation and CookieStore replacement/removal are implemented in the source bridge. Remaining differences include local sourceId-backed durable login store identity vs pinned URL-key cache identity, full login UI lifecycle and exact request/response parity. |
| JS execution | `RhinoSourceScriptRuntime`, `RhinoSyncHttpBridge`, `RhinoSafeSourceJavaExtensions` | Reuse bounded Rhino and per-evaluation cancellable HTTP bridge. Do not expose unreviewed Java/Android reflection. Public helper method names/overloads are now represented in the frozen ABI manifest; host-only UI/reader/font/verification/timeout/rate-limit capabilities are explicit and fail closed when unconnected. Process-global jsLib/CryptoJS scope caches and cross-manager removal are now covered by regression source; real BaseSource/BookSource types and exact upstream concrete return types remain open. |
| Rule selection | `LegadoRuleExpressionDispatcher`, `CssRuleEvaluator`, XPath/JSONPath adapters | Reuse only for supported selector subset. Full AnalyzeRule state/modes/put/regex/WebJS and complete JS bindings remain separate work. |
| Source login UI | login-session store only | Missing interactive Login UI v1/v2, UI state/action protocol and source-scoped login form renderer. |
| Browser/WebView/verification | `RhinoSourceHostCapabilities` method-level seam | Non-rule BackstageWebView/WebViewPool and source-aware host dispatch are now migrated, including source headers/tag and CookieStore page-completion writeback. `isRule` WebJsExtensions/RssJsExtensions bridge, startBrowser/startBrowserAwait, verification-flight coordination, attempt cleanup and actual Activity lifecycle adapter remain open. |
| Files and archives | `SourceScriptLocalFileStore`, `SourceScriptArchiveSupport`, `FileSourceScriptCacheStore` | Private cache path/canonical boundary, binary file read, delete Boolean, folder read and ZIP/RAR/7z entry APIs exist; native archive ABI payload and real archive fixtures/ABI packaging still require verification. |
| Cache | `RhinoSourceCacheExtensions`, `SourceScriptFileCacheStore`, `LegadoCacheMemoryStore` | Typed global CacheManager surface, Any values, ByteArray ACache, TTL, memory/disk tiers and file cache exist; persistence and LRU runtime behavior still need first-layer verification. WebCacheManager remains a distinct unconnected surface. |
| Refresh and reader actions | `RhinoSourceHostCapabilities` | Reader refresh methods delegate to explicit host capabilities and fail closed by default; actual EventBus/reader lifecycle provider remains unconnected. Explore invalidation is similarly capability-gated. |
| Font/media/navigation | `RhinoSourceHostCapabilities` plus `RhinoSafeSourceJavaExtensions` | JS method surface and overloads exist; default provider fails closed. TTF parser, toast/browser/openUrl and Media3 player/Activity adapters remain unconnected. |

## 14. URL option and response matrix: exact behavior vs current transport

| Upstream option / output | Pinned behavior | Current Badcat state |
|---|---|---|
| `method` | POST and HEAD are explicit; other values fall back to GET in AnalyzeUrl. | Factory accepts additional methods; adapter behavior differs. |
| `charset` | Controls query/form encoding and response decoding; special `escape` mode bypasses normal charset encoding. | Normal named charset supported; `escape` rejected. |
| `origin` | Source selection metadata consumed by bookshelf/import flows. | Not represented in request transport; must be handled by book-source selection layer. |
| `retry` | URL option defaults to 0; passed to client retry helper. | Resolver default currently 1; must reconcile. |
| `type` | Binary/type path: string-response API returns hex encoding of fetched bytes; byte-array APIs return bytes. | Currently rejected. |
| `webView`, `webJs`, `webViewDelayTime` | Can load via BackstageWebView; POST first uses HTTP then may pass returned HTML to WebView; extraction regex and delay apply. | Rejected/not implemented. |
| `headers` | Map or JSON string; merged with source headers; proxy pseudo-header extracted separately. | Static header merge supported; proxy pseudo-header rejected/not represented. |
| `body` | JSON/XML body sent as corresponding content; ordinary fields form-encoded with selected charset. | Body prepared through parameter encoder and content-type; needs parity fixtures. |
| `timeout` | Sets read timeout and triggers special Cronet interceptor path; separate constructor callTimeout can also be set. | Mapped to request timeout, but not yet demonstrated exact read-vs-call timeout/Cronet behavior. |
| `followRedirects` | Optional nullable flag controls redirect behavior and Cronet path. | Mapped to OkHttp redirect policy; response equivalence needs redirect-chain tests. |
| `dnsIp/resolveIp` | Resolves target host to configured address list; validates proxy/DNS compatibility. | Rejected. |
| `js` | Runs after URL option parsing and can rewrite resolved URL. | Parsed but dropped before transport. |
| `bodyJs` | Runs after HTTP response and transforms response body in source JS context. | Parsed but dropped before transport. |
| `serverID` | Exposed as AnalyzeUrl metadata for WebDAV source/server resolution. | Not represented in LegadoResolvedUrl or SourceHttpRequest. |
| `webViewDelayTime` | Non-negative delay before WebView extraction. | Not represented in request contract. |
| Response outputs | StrResponse with timing, raw OkHttp Response, ByteArray, InputStream, multipart upload; data URI can return bytes without HTTP. | `SharedHttpHelperAdapter` exposes `newCallResponse`, `newCallResponseBody`, `newCallStrResponse`, `newCallByteArray` and `newCallInputStream`; the last two consume a real live response owner. `Request.Builder.postMultipart` builds upstream-compatible multipart request bodies, but the AnalyzeUrl upload execution/call-site path is not yet closed. Data-URI bytes remain a separate fast path and do not fabricate a raw Response. Regression sources are authored, not executed. |
| Error handling | ajax/connect may return stack text in StrResponse; ajaxTestAll maps known network errors to callTime codes; other APIs can throw. | EngineResult failure boundary exists, but JS ABI-specific conversions differ and need dedicated adapters. |

## 15. Deterministic test map required before PoC-3 source slice

| Test group / suggested test names | Contract to prove |
|---|---|
| `LegadoJsExtensionsHttpAbiTest` | Each ajax/ajaxAll/ajaxTestAll/connect/get/head/post overload, input coercion, result shape, failure conversion, callTime codes, order and rate-limit bypass. |
| `LegadoAnalyzeUrlOptionContractTest` | method fallback, charset/query/form encoding, origin/serverID metadata, retry default, type, headers/proxy, body JSON/XML/form, timeout/read vs call timeout, redirects, DNS, js/bodyJs, WebView delay. |
| `LegadoCookieStoreCompatibilityTest` | Domain/global vs source cookie scope, persistent + session merge, key lookup, cookie replacement/removal, login-header Cookie side effect, WebView synchronization. |
| `LegadoLoginUiLifecycleTest` | Legacy RowUi defaults, button exclusion, encrypted persistence, v2 state/action calls, missing login function, UI cancellation and source switching. |
| `LegadoVerificationLifecycleTest` | Concurrent flight join, owner/waiter behavior, refetch response, attempt key/thread correlation, timeout/cancel/interrupt cleanup and exactly-once release. |
| `LegadoJsExtensionsFileArchiveTest` | Safe canonical path, traversal rejection, missing file behavior, charset detection, ZIP/RAR/7z file and in-memory entry extraction, cleanup. |
| `RhinoSharedJsScopeManagerTest` | jsLib inline/remote load, URL cache, cross-manager scope identity, cross-manager remove/recreate, owner/thread Crypto scope, weak-reference recreation, global-state namespace and refresh invalidation. |
| `LegadoAnalyzeRuleContextIsolationTest` | Per-operation mutable state, all binding names, variable precedence, parser modes, @put, WebJS, source/ruleData side effects and cancellation. |
| `LegadoBatchContentIntegrationTest` | Ordinary and JS batch source path, chapter identity by index, partial cache write, missing chapter fallback, context close and cancellation. |

## 16. Second-pass audit status

This second pass now records exact overload families, public caller paths, request-option mismatches and a reuse/adapter/missing decision for current Badcat services. It remains a static source audit, not runtime verification.

Open before PoC-3 approval:
1. Inspect the exact pinned implementations of `ConcurrentRateLimiter`, HTTP retry helper/client builder, CookieManager session store, WebView Backstage lifecycle and all file/archive utilities to close the remaining behavior details.
2. Resolve the concrete adapter defects/gaps identified above (`js/bodyJs` silent drop, retry default mismatch, method mapping mismatch, source/global cookie namespace).
3. Add direct local call-site links/line references and map each existing Badcat service method to the tests above.
4. Only after these are closed may the architecture gate be reviewed for a bounded source slice. No production code migration is authorized by this audit document.


## 17. Third pass: dependency behavior and lifecycle audit

Pinned upstream remains LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a. This section is based on the exact pinned implementations of ConcurrentRateLimiter.kt, OkHttpUtils.kt, HttpHelper.kt, CookieStore.kt, CookieManager.kt, BackstageWebView.kt, ArchiveUtils.kt, AnalyzeUrl.kt and AnalyzeUrlNetworkOptions.kt.

### 17.1 Per-source concurrency is separate from the search worker pool

Upstream ConcurrentRateLimiter:
- Uses a process-wide ConcurrentHashMap keyed by BaseSource.getKey(); each source has its own synchronized record.
- A rate string N/M means at most N accesses per M milliseconds. A plain positive integer means 1 access per that many milliseconds. Empty or 0 disables the limiter.
- First access initializes the window/frequency. Later calls synchronize the record, reset frequency when the interval expires, admit calls while frequency is below the access limit, otherwise wait for the remaining interval.
- Suspending path loops with coroutine delay(waitTime); blocking path loops with Thread.sleep(waitTime). The suspend delay is cancellable.
- Batch content reserves one source slot before processing a batch, and individual requests issued by the batch are independently limited by AnalyzeUrl. JS ajaxAll can explicitly bypass the per-source limiter through skipRateLimit.

Badcat has a platform-neutral `SourceRequestRateLimiter` and `LegadoConcurrentRateLimiter` on the AnalyzeUrl gateway path. It carries `BookSource.concurrentRate`, uses the upstream process-global source-key record map and N/M or integer syntax, waits cancellably, exposes `updateConcurrentRate`, and implements the pinned blocking counterpart with `Thread.sleep`. Ordinary gateway and nested-adapter HTTP requests acquire a source slot independently. Type/binary HTTP requests follow `getByteArrayAwait() -> getResponseAwait()`, and `getResponseAwait()` acquires the source limiter unconditionally, even when `skipRateLimit=true`; Base64 Data URIs return before `getResponseAwait()` and bypass the limiter. The pinned batch reservation path is also present: both `BookContent` and `JsSourceBook` call the BaseSource-facing `ConcurrentRateLimiter.getConcurrentRecord()`; the wrapper delegates to `reserveBatch` on the same source-keyed limiter, while requests issued inside the batch remain independently admitted by AnalyzeUrl/gateway paths. The synchronous BaseSource-facing helper delegates to `reserveBatchBlocking`/ `acquireBlocking`. `ajaxAll(skipRateLimit)` uses a separate transport callback that bypasses only per-source admission. Existing regression source covers independent source keys, quota/window rollover, updates, cancellation, normal-text skip, binary HTTP default/skip, Data URI bypass, blocking wait and batch-plus-nested-request double admission; record 379 adds a source-contract assertion for both real batch entrypoints. These tests remain authored but unexecuted. Remaining gaps are not batch reservation or the blocking limiter: nested AnalyzeUrl URL-option JS/bodyJs/WebView production activation remains gated; batch content still needs its separately mapped full cache/persistence/callback contract. The six-worker UI queue remains an independent resource bound, not a substitute for source pacing.

### 17.2 HTTP retry and timeout semantics differ materially

Pinned upstream:
- newCallResponse(retry = 0) retries only completed HTTP responses that are neither successful nor 3xx, closing each discarded response before retry. The helper does not itself retry IOException; it awaits one OkHttp call and lets I/O errors escape.
- Shared client defaults in HttpHelper.kt: connect 15 s, write 15 s, read 60 s, call 60 s; retryOnConnectionFailure is enabled by OkHttp itself. The source URL option timeout sets the per-request read timeout; when there is no explicit call timeout, buildRequestClient derives call timeout as max(60 s, 2 × read timeout), capped to OkHttp's supported maximum.
- followRedirects changes both normal and SSL redirect following in the pinned upstream request client. A redirect-disabled 3xx may be returned before WebView fallback.
- Proxy and dnsIp cannot be combined. dnsIp accepts a validated list of IPv4/IPv6 literals and applies the override only to the requested target hostname; other hosts use the fallback resolver. Configured network options may use the Cronet interceptor path.

Current Badcat main after the 0707 policy correction:
- Resolver URL option retry defaults to 0; explicit retry count is preserved and validated.
- OkHttpSourceRequestClient now retries completed non-success, non-3xx HTTP responses only, closes each consumed response before retry, and does not add a separate application-level IOException retry loop. OkHttp's own retryOnConnectionFailure remains enabled, as in upstream defaults.
- Transport defaults now match pinned HttpHelper: connect 15 s, read 60 s, write 15 s, call 60 s. A source URL timeout changes read timeout only; derived call timeout is max(60 s, 2 × read timeout), capped to Int.MAX_VALUE milliseconds. Reading-root java.get/java.request helpers no longer force a hidden 15 s timeout or redirect override.
- Current `main` follows the pinned upstream redirect policy: the base client enables both `followRedirects(true)` and `followSslRedirects(true)`, and a per-request `followRedirects` option toggles both together. This was corrected in registrations 0933–0934; the earlier statement that Badcat intentionally disabled SSL redirects is stale and must not be used as a current compatibility difference.

These are observable policy differences. Before a compatibility slice, decide which are intentional security/performance restrictions and which require upstream parity. Add tests for status-code retry boundaries (including 3xx), I/O failure, retry count 0/default, request method replay safety, response closing, retry delay cancellation, connect/read/call timeout separation, HTTP-to-HTTPS and HTTPS-to-HTTP redirects, DNS/proxy incompatibility and target-host-only DNS override.

### 17.3 Cookie storage, request injection and WebView are a coordinated system

Pinned upstream cookie path:
1. OkHttp network interceptor only enables CookieManager behavior when the internal CookieJar request marker is present.
2. CookieManager.loadRequest derives the registrable/subdomain key, loads persistent CookieStore cookies, merges the request's explicit Cookie header, and injects the merged header.
3. CookieManager.saveResponse parses Set-Cookie attributes. Persistent cookies are merged into database-backed CookieStore; non-persistent/session cookies are stored separately in memory cache.
4. CookieStore.getCookie(url) merges persistent and session cookies, trims headers above 4096 characters by removing entries, and provides URL/key lookup. Remove clears DB, both cache entries and WebView cookie state.
5. CookieManager.applyToWebView imports merged cookies into Android WebView CookieManager; BackstageWebView writes cookies observed after page completion back to CookieStore by source tag.
6. Source login header persistence can call CookieStore replacement, so login state is not just a standalone Cookie header.

Badcat's `SharedPreferencesSourceCookieJar` now deliberately uses the pinned registrable-domain key and name/value cookie maps rather than sourceId partitioning or browser-style path/domain matching. Persistent values live in app-private SharedPreferences and session values in a process-global map; `CookieManager` now exposes OkHttp/Jsoup response saving, request-header merge, persistent/session reads, per-key removal and WebView import. The 4096-character pruning behavior remains in the shared jar. This restores upstream cross-source/domain sharing and can expose one source's cookies to another source on the same registrable domain; that weaker isolation is intentional compatibility behavior required by the pinned upstream. Remaining difference is SharedPreferences rather than Room persistence; BackstageWebView page-completion writeback is wired but not yet end-to-end validated. Test cross-source sharing on the same domain, session expiry on process restart, request-vs-store precedence, replace/remove side effects, WebView import/export and 4096-character handling.

### 17.4 BackstageWebView is a cancellable UI resource, not a transport flag

Pinned BackstageWebView.getStrResponse():
- Runs WebView creation/loading on the UI thread and suspends the caller with a cancellable continuation; default timeout is 60 s.
- Cancellation schedules destroy() on UI thread; destroy clears Handler callbacks and releases the pooled WebView.
- Each callback is guarded by the navigation coroutine context and ownership check so stale callbacks from a cancelled/reused pooled WebView cannot publish results.
- Supports HTML-with-base-URL or URL loading, request headers, source tag, WebView JS injection, cache-first, delayed evaluation, source-regex resource capture and override-URL capture. JS result polling retries with increasing delays and has a bounded timeout.
- Page completion syncs cookies back to CookieStore. Redirect capture can synthesize a 302 prior response. Active owned WebView SSL errors are proceeded; stale/unowned views cancel the SSL handler.
- Main-thread calls are rejected by JsExtensions wrappers. The WebView pool and lifecycle are coupled to app navigation/coroutine context.

Current Badcat source-script host now provides non-rule pooled BackstageWebView execution through the source-aware host. Interactive browser/verification UI and the isRule WebJsExtensions bridge remain absent. Those future adapters must be lifecycle-bound and cancellable, and must never substitute an empty string or ordinary OkHttp response for WebView execution. Compatibility and security review must explicitly address the upstream active-view SSL proceed behavior rather than accidentally inheriting or silently changing it.

### 17.5 File/archive helper behavior is more specific than a generic download cache

Pinned upstream:
- getFile(path) roots relative paths under external cache and validates that the resulting path is the safe cache descendant; traversal throws SecurityException.
- readFile returns null for missing files; readTxtFile returns empty string for missing files and auto-detects charset unless an explicit charset is supplied; deleteFile returns Boolean.
- unzipFile, un7zFile and unrarFile delegate to unArchiveFile; the archive utility validates zip/7z/rar suffix and extracts into the temporary ArchiveTemp/<md5(filename)> area. The JS helper returns the relative temporary directory token, not a generic absolute path.
- getTxtInFolder concatenates text files with newlines and then deletes the extracted folder.
- The pinned FileUtils/ConvertUtils utility implementations are now present in app runtime (record 1385), including file listing/IO, MIME lookup and size formatting. These generic app utilities are separate from the Rhino Java helper's SourceScriptLocalFileStore; do not create a second file-store owner.
- ZIP/RAR/7z string and byte-array helpers accept either an absolute URL (downloaded via AnalyzeUrl) or a hex-encoded archive byte string. Missing entries yield null at byte level and empty string at string level; implicit charset is detected, explicit charset overloads decode directly.

Badcat's current file capability is an opaque, source-owned text download token with an 8 MiB limit. It is intentionally not an arbitrary filesystem API and is not equivalent to upstream file/archive ABI. Do not weaken this boundary by exposing raw paths. A compatible implementation needs a virtual source-private path namespace with canonical containment, binary storage, archive entry APIs and cleanup policy; preserve opaque tokens at the JS boundary and map them to virtual paths. Required tests: traversal and encoded traversal, absolute paths, symlink/canonical escape, missing-file null/empty/Boolean differences, charset auto-detection, ZIP/RAR/7z extraction and missing entry, hex-vs-URL input, temporary-folder cleanup, and source cross-access rejection.

### 17.6 Third-pass status and gate

The dependency audit establishes the concrete upstream mechanics for per-source pacing, response retry, timeout dimensions, CookieStore/session/WebView coupling, BackstageWebView cancellation and archive path semantics. Current source confirmation (record 379) supersedes the earlier rate-limit gap statement: source-keyed request admission, batch reservation in both ordinary and JS book-content entrypoints, the synchronous blocking counterpart, and the scoped `ajaxAll(skipRateLimit)` bypass are present; their regression sources remain unexecuted. Remaining material differences in this bounded slice include:
- the HTTP retry default/response boundary and timeout dimensions match the pinned contract at the bounded OkHttp adapter; OkHttp's own retryOnConnectionFailure remains enabled as in upstream defaults;
- Cookie storage uses the single app-owned SharedPreferences persistence owner rather than upstream Room; process-death durability and full WebView lifecycle remain unverified;
- nested AnalyzeUrl URL-option JS/bodyJs/WebView production host activation remains gated by PoC-3;
- native archive packaging/fixtures and remaining platform ABI evidence are not yet verified.

**PoC-3 remains NOT APPROVED.** The next work is a discrepancy-resolution table that classifies each difference as (A) required upstream parity, (B) intentional security restriction with explicit compatibility fallout, or (C) out-of-scope capability that must fail explicitly. Then produce exact test-to-service mapping and review the bounded architecture slice. No production migration is authorized by this static audit.


## 18. Fourth pass: discrepancy disposition and test-to-service gate (static, not approved)

This pass classifies the observed differences at the pinned upstream revision. "A" means the bounded compatibility slice must reproduce the upstream observable contract before it can be called compatible. "B" means Badcat intentionally retains a stricter security boundary; the exact compatibility fallout must remain visible and covered by tests. "C" means the capability is outside the current PoC-3 HTTP/rule slice; calls must fail explicitly with a typed unsupported-capability result, never return fabricated success, an empty response, or silently drop the option. C is not a claim that the final client can omit the feature.

### 18.1 Discrepancy disposition

| Area / observed difference | Class | Required disposition before/at PoC-3 | Compatibility fallout / guard |
|---|---|---|---|
| Source-keyed `concurrentRate` is implemented for gateway/nested HTTP requests, batch reservation and synchronous blocking calls | A | Preserve one process-global source-keyed limiter; both real batch-content entrypoints reserve one batch slot, and nested requests independently acquire their own slots. Keep the explicit `ajaxAll(skipRateLimit)` bypass scoped to that overload. | Source and adapter regressions cover source isolation, window behavior, cancellation, blocking wait and batch-plus-nested double admission; record 379 adds both real batch-entrypoint source assertions. Tests remain NOT RUN; do not describe batch reservation or blocking wait as missing. |
| Retry policy | A | 0707 now matches retry default 0 and retries completed non-success/non-3xx responses only; response is consumed/closed before retry, with no separate wrapper-level IOException retry. | OkHttp's own retryOnConnectionFailure remains enabled as in upstream defaults. |
| Runtime timeout wrappers and transport dimensions | A | 0707 now matches connect 15s/write 15s/read 60s/call 60s defaults; URL option timeout changes read timeout only and derives call timeout as max(60s, 2×read), capped to Int.MAX_VALUE. | Any future host-wide duration/response ceiling must be explicit and return a distinct resource-limit error, not silently rewrite source-visible timeout. |
| `js` and `bodyJs` survive `LegadoUrlResolver` as fields but are not passed by `SourceRequestFactory` into `SourceHttpRequest` | A | Fix the silent-drop boundary before any compatibility claim: either execute URL JS before request construction and bodyJs at the correct response/body stage with the correct bindings, or reject the option before transport. Full parity requires execution; silent omission is forbidden. | Until execution is implemented, return `UNSUPPORTED_RULE` at the boundary and test that no network request is sent. |
| HTTP method behavior differs: Badcat accepts GET/HEAD/POST/PUT/PATCH/PROPPATCH/REPORT; pinned AnalyzeUrl special-cases POST and HEAD and falls back to GET for other values | A | Reproduce upstream method normalization at the AnalyzeUrl adapter boundary; keep the lower transport's broader methods inaccessible to the upstream ABI unless a separate extension contract authorizes them. | Direct construction of transport requests remains validated independently. |
| HTTPS-to-HTTP downgrade is blocked; upstream redirect handling can follow SSL redirects when configured | B | Keep downgrade blocking as an explicit security policy. Do not silently toggle it to obtain parity. | Sources relying on HTTPS-to-HTTP redirect will fail; surface a typed blocked-redirect error and document the incompatibility. HTTP-to-HTTPS and same-scheme redirects still need parity tests. |
| Cookie persistence backend differs from upstream; lifecycle parity is only partially proven | A/B | A requires the pinned domain-global semantics: registrable-domain cross-source sharing, persistent/session split, request/response merge, expiry, removal and WebView synchronization. B records the approved storage-boundary divergence: retain the single app-owned SharedPreferences jar because the current Room ownership decision forbids a parallel Cookie Room entity/store; do not create a second persistence owner. | Same-domain sharing and persistent/session merge are now covered by Android regression sources, including simulated process-memory loss and domain removal. SharedPreferences remains different from upstream Room persistence; actual process-death durability, request-header precedence and BackstageWebView/WebView import-export remain unverified. |
| Nested AnalyzeUrl WebView/`webJs` remains opt-in in production; generic source WebView/browser host exists | B/C | Do not inherit the upstream SSL-proceed behavior. BackstageWebView and source-verification browser hosts default to cancel on certificate errors; nested `java.ajax` WebView remains opt-in until all PoC-3 gates pass. | Generic `webView`/browser UI paths are wired through BackstageWebView, WebViewActivity and BottomWebViewDialog; only nested AnalyzeUrl WebView/`webJs` stays fail-closed in production. No OkHttp fallback or empty-string success. |
| Source-aware WebView/browser/verification, Login UI v2, reader refresh events, QueryTTF and single-URL Media3 player host are implemented; full upstream UI/E2E parity is separate | C | Keep broad reader UI and complete VideoPlayService parity outside the current PoC-3 service slice; preserve lifecycle-bound source host contracts and fail-closed behavior when no Activity owner exists. | Generic WebView/browser/captcha, Login UI v2, EventBus refresh publication, QueryTTF and source-aware Media3 playback entry are wired. Reader subscriber/E2E behavior and full VideoPlayService overlay/notification/playlist/GSY parity remain separate work; no success is inferred without host/result evidence. |
| Legado file/archive ABI was historically missing; current source now exposes app-cache-relative file helpers plus ZIP/RAR/7z URL/hex entry and extraction helpers | A/B | Keep the pinned app-cache-relative path model, enforce canonical containment for ordinary and archive-entry paths, and preserve exact null/empty/Boolean behavior. Treat the stricter canonical-path boundary and bounded HTTP input as explicit security restrictions; add archive-output/entry-count quotas only with a documented compatibility decision. | `FileSourceScriptLocalFileStore`, `SourceScriptArchiveSupport` and `RhinoSafeSourceJavaExtensions` now implement the public file/archive surface; ZIP/RAR/7z native fixtures and traversal/symlink tests exist. Remaining proof: native ABI packaging, end-to-end source URL/header/cookie context, archive expansion limits and test execution. Raw arbitrary absolute filesystem access remains blocked. |
| Proxy, DNS IP override, Cronet selection, upload/stream/raw-response variants and special escape decoding are not fully implemented | C | Reject each unsupported option/response mode explicitly before network execution; do not silently ignore it or substitute ordinary HTTP. | A source requiring any such option is unsupported in this slice; later adapters need isolated tests and policy review. |
| CacheManager typed values and full AnalyzeRule bindings/modes remain incomplete; jsLib/CryptoJS shared scope cache lifecycle is now process-global | C for this bounded slice; A for eventual full Legado parity | Do not claim complete runtime parity. Gate the current slice to the exact implemented subset; add explicit unsupported mode/function results. Later full-runtime work must implement the upstream contract and its state/cleanup semantics. | Sources relying on absent bindings, WebJS, remote jsLib, @put side effects or unimplemented parser modes must fail with a precise rule/capability error. |

### 18.2 Test-to-service mapping required for the next gate

| Service / adapter under review | Deterministic test suite and minimum assertions | Gate |
|---|---|---|
| Source rate limiter | `LegadoConcurrentRateLimiterContractTest`: N/M and integer syntax; zero/blank disabled; independent source keys; same-source contention; interval rollover; cancellable suspend wait; blocking wait; batch reservation plus nested request admission; skipRateLimit only on ajaxAll overload | A |
| AnalyzeUrl retry and timeout policy | `LegadoAnalyzeUrlRetryTimeoutParityTest`: default retry=0; explicit count; retry only non-success/non-3xx responses; response close; no wrapper-level IOException retry; read timeout and derived call timeout; connect/write defaults; host hard ceiling distinct error | A/B |
| URL option and request factory | `LegadoAnalyzeUrlOptionContractTest`: exact method fallback; headers precedence; body encoding; js/bodyJs execution or fail-before-network; redirect flags; charset; unsupported dnsIp/proxy/type/webView/webJs/escape options fail explicitly | A/C |
| HTTP transport | `LegadoHttpTransportParityTest`: request replay safety; response and body closure; cancellation through body consumption; status/error mapping; redirect matrix; downgrade block; response-size cap; no credential-bearing URL/redirect | A/B |
| Cookie facade + source jar | `LegadoCookieStoreFacadeTest`, `SharedPreferencesSourceCookieJarAndroidTest`, `CookieManagerFacadeAndroidTest`, `BackstageWebViewCookieSyncAndroidTest`: persistent/session merge; cross-source same-domain sharing; simulated process-memory reset; domain removal; request Cookie precedence; per-key remove/replace; login-header side effects; 4096-character trimming; platform CookieManager export; page-completion `document.cookie` writeback | JVM + Android test sources cover jar/facade contracts; records 354 and 360 add platform export and real page-completion writeback instrumentation, NOT RUN. Multi-navigation/redirect/source-login roundtrip remains unverified |
| Rhino / AnalyzeRule environment | `LegadoAnalyzeRuleContextIsolationTest`: fresh per-call bindings; required vs optional function behavior; all exposed binding names; variable precedence; parser mode dispatch; @put ordering; WebJS unsupported result; cancellation and cleanup | A/C |
| Shared JS scope | `RhinoSharedJsScopeManagerTest`: inline/remote jsLib; hash/cache and refresh invalidation; cross-manager scope identity/removal; source/thread ownership; CryptoJS scope; weak-reference recreation; global extension lock-down; failed remote load is visible | C for the cache lifecycle; A for public SharedJsScope/BaseSource facade parity |
| WebView/login/verification lifecycle | `LegadoWebViewLoginVerificationLifecycleTest`: UI-thread ownership; navigation identity; cancel destroys/recycles; stale callback ignored; timeout; exactly-once result; verification attempt key/thread correlation; SSL errors cancelled by default | C now; B security policy |
| File/archive helpers | `SourceScriptLocalFileStoreTest`, `SourceScriptArchiveSupportFixtureTest`, `RhinoSourceScriptRuntimeTest` file/archive helper cases and `LegadoJavaHelperAbiInventoryTest`: external-cache-relative path behavior; traversal/encoded traversal/symlink escape; null vs empty/Boolean semantics; charset detection; ZIP/RAR/7z and hex/URL inputs; startup cleanup; native archive failures; public ABI manifest | A/B; source exists, NOT RUN |
| Batch content and reader callbacks | `LegadoBatchContentIntegrationTest`: ordinary and JS batch routes; chapter identity; cacheContent context; partial write; fallback; refresh callbacks; cancellation and finally cleanup | A/C |

### 18.3 PoC-3 entry gate

PoC-3 may be reconsidered only when all of the following evidence exists in the same reviewed snapshot:

1. Every A item has a concrete adapter contract and deterministic tests that pass.
2. Every B item has an explicit product/security decision, visible compatibility fallout, and negative/positive regression tests.
3. Every C capability is rejected at the public ABI boundary with a typed, observable error before side effects; no silent drop or fake result.
4. Every exposed service method has one mapping to its owning implementation, lifecycle/state owner, error mapping and test suite.
5. The architecture slice has no direct access to app-global state, arbitrary filesystem paths, unbounded network or unowned UI resources; cancellation and cleanup are testable.
6. Only after this table is reviewed may a bounded compile/source slice be proposed. This document does not itself authorize production migration, schema changes, CI, or APK assembly.

**Current decision: PoC-3 NOT APPROVED.** The fourth pass classifies the discrepancies and defines the test gate, but the tests are not yet implemented/run and the service-to-test mapping is still a proposed acceptance contract, not passing evidence.


## 19. Fifth pass: concrete service ownership, error path and nested-ajax correction

This pass refines the fourth-pass finding after tracing the actual gateway caller graph. The earlier statement that `js/bodyJs` were dropped by the URL adapter in general was too broad.

### 19.1 Corrected `js/bodyJs` execution boundary

- The ordinary source-rule path `SourceHttpGateway.execute()` **does** implement URL-option `js` before request creation and `bodyJs` after the HTTP response. It has an evaluator-presence check, propagates typed `EngineResult.Failure`, and the existing `SourceHttpGatewayTest.executesUrlOptionJsBeforeRequestAndBodyJsAfterResponse` covers the successful order and transformed response body.
- The defect is narrower and still real: nested `java.ajax(urlAndOptions)` callbacks in both `BadcatSourceHttpGatewayFactory` and `BadcatReadingEngineFactory` call `LegadoUrlResolver.resolve → SourceRequestFactory.create → SourceRequestClient.execute` directly. This bypasses `SourceHttpGateway.execute()` and its `js/bodyJs` stages. `LegadoResolvedUrl` contains both fields, but `SourceHttpRequest` has no such fields and `SourceRequestFactory` does not execute or reject them. Therefore nested `java.ajax` options containing `js` or `bodyJs` can be silently ignored.
- Existing `BadcatSourceHttpGatewayFactoryTest` covers a nested `java.ajax` static GET and cancellation, but not nested `js/bodyJs`; the ordinary gateway test covers `js/bodyJs` but does not prove the nested callback path.
- Required disposition remains A: route nested ajax through a shared option-stage executor (without recursively re-entering the same Rhino evaluation lock) or reject these options before network dispatch. Add paired nested-ajax tests proving URL JS runs before the request, bodyJs after the response, and unsupported/evaluation failures never reach the transport. Preserve source identity and cancellation.

### 19.2 Service → implementation → owner/lifecycle → error → test map

| Public/service boundary | Implementation path | State / lifecycle owner | Current error behavior | Existing test evidence and remaining gap |
|---|---|---|---|---|
| Source stage HTTP (search/explore/detail/TOC/content) | `Source*Service → SourceHttpGateway.execute → LegadoUrlResolver → SourceRequestFactory → SourceRequestClient` | Gateway is request-scoped/stateless; source context is passed per call; evaluator provider selects current BookSource; transport client owns OkHttp calls and source cookie jar | Gateway returns typed `EngineResult`; disabled source and unsupported script modes fail before transport; transport errors propagate | `SourceHttpGatewayTest`, service-specific tests and transport tests exist. Need a single integration contract asserting stage identity, option semantics, response/body cleanup and cancellation for each stage. |
| URL option JS/bodyJs in ordinary rules | `SourceHttpGateway.execute` evaluates `js`, builds request, then evaluates `bodyJs` | Evaluator is selected for current source; Rhino runtime owns per-source Mutex/scope; request bridge owns cancellation hook | Typed evaluator failures return directly; blank URL result is INVALID_SOURCE; missing evaluator is UNSUPPORTED_RULE | `SourceHttpGatewayTest.executesUrlOptionJsBeforeRequestAndBodyJsAfterResponse` covers success only; add no-transport-on-failure and cancellation assertions. |
| Nested `java.ajax` | `RhinoSourceScriptRuntime → RhinoSyncHttpBridge → sourceAjax callback → resolver/factory/client` in both gateway factory and reading-engine factory | Rhino runtime serializes evaluation by source ID; sync bridge binds the active coroutine; transport call lifetime belongs to SourceRequestClient | Callback converts resolver/factory failures to exceptions; Rhino maps IllegalArgumentException to UNSUPPORTED_RULE and most other exceptions to PARSE. Typed NETWORK/INVALID_SOURCE details may be flattened; nested js/bodyJs bypass ordinary gateway stages | `BadcatSourceHttpGatewayFactoryTest` covers static nested ajax and cancellation only. Missing nested js/bodyJs ordering, no-network failure, typed error preservation and source-context tests. |
| Source script runtime | `RhinoSourceScriptRuntime.evaluate` plus `RhinoSafeSourceJavaExtensions`, login/cache/cookie adapters | Persistent Rhino source scope and source-specific Mutex; per-call bindings deleted in finally; HTTP bridge closed in finally; app-private stores own durable state; jsLib/CryptoJS scopes are process-global across runtime managers | Cancellation rethrows; timeout → RULE_TIMEOUT; IllegalArgumentException → UNSUPPORTED_RULE; other exceptions → PARSE; unsupported result type → UNSUPPORTED_RULE | Rhino host tests cover selected helpers, timeout/cancel and result projection. Real upstream BaseSource/BookSource object identity, full ABI and host lifecycle remain open; error type mapping from nested host callbacks needs dedicated tests. |
| Source request construction | `SourceRequestFactory.create` | Stateless pure adapter; BookSource passed explicitly | Returns typed INVALID_SOURCE/UNSUPPORTED_RULE before transport for invalid identity, headers, URL, method or limits | Factory tests cover static options and headers. Add exact upstream method fallback/retry defaults and verify unsupported options cannot be dropped. |
| Durable source/login/cookie services | `BadcatReadingEngineFactory.create → SourceLoginSessionRequestClient → OkHttpSourceRequestClient → SharedPreferencesSourceCookieJar` | Factory builds a graph per engine creation; login store is source-keyed, while cookie state is app-wide by registrable domain with persistent preferences and process-memory sessions | Transport failures return EngineResult at request boundary, but script callbacks may flatten them to thrown exceptions | CookieManager request/response and merge semantics now have Android regression source; remaining gap is Room-backed persistence parity; BackstageWebView page-completion writeback is wired but end-to-end validation remains pending. |
| UI/service caller | Search/detail/TOC/content Activity/ViewModel call ReadingEngine and render result | Android lifecycle scope owns operation; service should not retain Activity/View references; cancellation must reach gateway/client | UI mapping must preserve typed failure and cancellation; exact caller mapping still requires Activity/ViewModel trace | Existing navigation and service tests do not close full UI lifecycle; keep as later integration/device gate, not PoC-3 HTTP slice proof. |

### 19.3 Error-path requirements

1. Keep `EngineResult` typed across resolver → factory → gateway → transport. Do not turn a typed NETWORK failure into `IllegalStateException` and then generic PARSE.
2. At the Rhino Java host boundary, preserve a stable error envelope or typed host exception mapping for `UNSUPPORTED_RULE`, `INVALID_SOURCE`, `NETWORK`, `RULE_TIMEOUT` and `CANCELLED`; do not classify every non-`IllegalArgumentException` as PARSE. Record 340 covers wrapped unsupported-capability exceptions; record 341 covers typed request-helper failures and cancellation.
3. Cancellation remains exceptional control flow: propagate it, cancel the active OkHttp Call, close the Rhino bridge in finally, and do not convert it to a user-facing parse failure.
4. A C capability must fail before transport or other side effects. A returned empty string/list is not an acceptable substitute for unsupported capability.

### 19.4 Revised next gate

Before any production edit, finish the missing nested-`java.ajax` tests and exact callback error mapping design; then produce a method inventory for every currently exposed Rhino Java helper with implementation, source/state owner, cancellation/cleanup, typed error mapping and tests. The ordinary gateway's `js/bodyJs` implementation is existing code, not proof that the nested ajax ABI is compatible.

**Current decision remains PoC-3 NOT APPROVED.** This pass is static source review only; it does not claim that any tests were executed.


## 20. Sixth pass: exposed Rhino helper ABI inventory (static)

Inventory is based on the current Kotlin declarations, not an assertion of upstream ABI parity.

### 20.1 `java` selector and content methods

- `getString(rule)`, `getString(rule,content)`, `getString(rule,unescape)`, `getString(rule,content,isUrl)`; `getStringList` has the three AnalyzeRule overload shapes and returns a nullable Java List. Scalar and list `isUrl` modes resolve values against `redirectUrl` without GETting `mContent`; list mode also discards empty URLs and deduplicates in first-seen order (record 349). `getString` defaults to HTML unescaping.
- `getElement(rule)`, `getElement(rule,content)`, `getElements(rule)`, `getElements(rule,content)` return bounded wrappers; `getElement` is nullable on no match and `getElements` returns an empty list. Record 341 preserves dispatcher failures as typed RhinoHostFailure; record 343 aligns blank-rule and null/empty return semantics.
- `setContent(content)` and `setContent(content,baseUrl)` mutate the current evaluation's content/base URL closure and return the helper for chaining; `setBaseUrl` and `setRedirectUrl` preserve separate base/redirect URL roles. A malformed redirect URL leaves the last valid redirect URL intact, and data URLs do not replace it (record 351). String, Map, Scriptable and array content are normalized to bounded text/JSON. Per-call bindings are deleted and HTTP bridge closed in finally.
- `getStoredString/getVariable/putString/put` use `SourceScriptKeyValueStore` partitioned by sourceId, with key/value quotas.

**Gate:** test overload argument coercion, null/empty distinctions, URL resolution without unintended network fetch, selector error preservation, HTML unescape, Scriptable content conversion, chainable current-content mutation, relative URL/base mutation and no cross-evaluation/source state leakage.

### 20.2 `java` HTTP and response methods

- `ajax(urlAndOptions)` and `ajax(url)` route through synchronous injected `sourceAjax`; list/array arguments to `ajax(url)` use the first element.
- `ajaxAll(urls)` and `ajaxTestAll(urls, timeout)` accept Scriptable/Iterable/Array/JSON-array String, preserve input order, use host `threadCount()` (default 32), keep at most `threadCount()` Futures in flight (record 347), and shut down their executors in finally; there is no local URL-count cap. `ajaxTestAll` now runs concurrently and forwards its explicit per-request timeout. `skipRateLimit=true` routes through the production `httpRequestSkipRateLimit` callback and bypasses the source rate limiter only; nested URL/body JavaScript remains fail-closed until the separate PoC-3 nested-host gate passes.
- `get(urlOrKey)` heuristically chooses HTTP for URL-like strings and stored variable otherwise; `get(url,headers)`, `head(url,headers)`, `post(url,body,headers)`, `connect(url)`, `connect(url,headers)` are exposed.
- `java.connect` returns pinned `StrResponse` (`body/raw/code/message/headers/callTime/url/errorBody`). `java.get/head/post` return `RhinoJsoupConnectionResponse`, a safe Jsoup `Connection.Response` view exposing status/method/URL, duplicate headers, cookies, charset, HTML/XML `parse()`, and buffered in-memory body bytes/stream. `raw()` is a cloned buffered OkHttp response; no live socket is exposed. Record 344 adds direct adapter regressions for charset, duplicate headers, cookies, parse and byte/stream isolation.

**Gate:** verify exact upstream overload and return contracts, no URL-count cap, configured threadCount, concurrent ajaxAll/ajaxTestAll ordering and timeout, fail-fast cancellation of sibling requests, skipRateLimit source-limiter bypass, method normalization, relative URL resolution, headers/body, response closure, charset/duplicate headers, status mapping and explicit rejection of unsupported stream/raw modes.

### 20.3 File, cache, Cookie and login methods

- File: `getFile/readFile/readTxtFile/deleteFile/getTxtInFolder/downloadFile/cacheFile` now use the pinned app external-cache-relative layout through `SourceScriptLocalFileStore`; URL downloads use the shared source transport and return relative cache paths. ZIP/RAR/7z entry readers accept URL or hex bytes, and `unzipFile/un7zFile/unrarFile/unArchiveFile` extract into `ArchiveTemp/<md5(filename)>` through libarchive. Canonical containment blocks traversal and symlink escape; this is a deliberate stricter path boundary than exposing arbitrary absolute paths. HTTP input remains bounded by the shared transport response ceiling; `SourceScriptArchiveLimits` enforces both maximum archive entry count and cumulative uncompressed output bytes through `ArchiveOutputBudget`.
- Cache: `RhinoSourceCacheExtensions` exposes `getFromMemory/putMemory/deleteMemory`, durable `get/put/delete`, `putFile/getFile`, `remove`, `clear`. It is source-scoped; memory map is instance-local; saveTime is seconds with a 365-day cap. Notable semantic trap: `remove(key)` aliases `deleteMemory(key)`, not durable `delete(key)`.
- Cookie object: `getCookie(url)/getKey(url,key)/setCookie/replaceCookie/removeCookie` delegates to the app-wide registrable-domain CookieStore; same-domain cookies are intentionally shared across sources. Record 342 makes unconnected read/remove defaults fail closed instead of returning an empty cookie or silently succeeding.
- Java cookie helper: `getCookie(tag)` and `getCookie(tag,key?)` now resolve the pinned registrable-domain CookieStore key, not sourceId; same-domain cookies are shared across source runtimes.
- Login/source object: `getKey/getVariable/setVariable/getLoginHeader/getLoginHeaderMap/putLoginHeader/removeLoginHeader/getLoginInfo/getLoginInfoMap/putLoginInfo/removeLoginInfo`. State is source-scoped in app-private SharedPreferences/key-value storage; header and JSON sizes are bounded; request wrapper merges stored login headers. A missing BaseSource context now fails as typed UNSUPPORTED_RULE rather than generic PARSE.

**Gate:** prove cross-source sharing for the same registrable domain, distinct-domain separation, persistent/session behavior across process restart, login-header CookieStore side effects, request precedence and 4096-character trimming, then WebView page-completion writeback. The Android jar regression covers same-registrable-domain sharing across independently-created source-facing instances, persistent/session merge, simulated process-memory loss, and complete domain-bucket removal; request-header precedence is covered by CookieManagerFacadeAndroidTest and record 354 covers platform CookieManager export through applyToWebView. Record 360 adds BackstageWebView page-completion writeback instrumentation using a real WebView page and document.cookie; source is NOT RUN. Multi-navigation/redirect/source-login roundtrip still requires API28/API35 Android E2E. Retain cache expiry/clear/remove and explicit denial of traversal/symlink escape; file/archive helpers are no longer an unsupported C surface.

### 20.4 Utility and crypto methods

Current `java` utility declarations include UUID/log/logType; timeFormat/timeFormatUTC; MD5/digest/HMAC; Base64; AES/DES CBC crypto wrapper; byte/hex conversion; UTF-8; URI encode/decode; URL metadata wrapper (`getHost/getPath/getProtocol/getQuery`); traditional/simplified Chinese conversion. Algorithms, key lengths and byte sizes are allow-listed/bounded; general Java reflection and provider access are not exposed.

**Gate:** compare golden vectors with pinned upstream for algorithm names/casing, byte encoding, malformed input, timezone/offset, URI reserved characters, crypto transformations and Chinese conversion exclusions. Record 344 adds a dedicated URI/Base64/digest/HMAC/timezone vector suite; existing runtime tests cover AES/DES and Chinese conversion. All remain NOT RUN.

### 20.5 Composition-root, ownership and error findings

1. `BadcatSourceHttpGatewayFactory` creates a gateway and default Rhino runtime; its `sourceAjax` callback directly executes resolver → factory → client.
2. `BadcatReadingEngineFactory` injects durable source/login/cookie stores and its own `sourceAjax/sourceGet/sourceHttpRequest` callbacks. It adds separate timeout/retry overrides. Record 341 changes its request-failure rethrow boundary to `RhinoHostFailure`, preserving EngineErrorCode and cancellation rather than flattening NETWORK to PARSE.
3. `RhinoSourceScriptRuntime` owns a per-source Mutex and persistent scope; per-call bindings are deleted in finally; sync HTTP bridge is closed in finally. This ownership/cancellation boundary must be preserved.
4. Cookie/cache/login helper instances capture sourceId and app-private stores; they must never be shared across source identities.
5. `BadcatSourceHttpGatewayFactory` comment now distinguishes ordinary `SourceHttpGateway.execute()` and static `java.ajax` URL-option js/bodyJs from the separate nested `java.ajax` host bridge. Ordinary request stages are wired; the nested host bridge remains fail-closed and gated by PoC-3.

### 20.6 Missing deterministic test suites

| Suite | Required assertions | Status |
|---|---|---|
| Nested AJAX URL/body stages | `LegadoJavaAjaxRequestAdapterTest` prepare/execute/complete ordering, URL-js failure with zero transport calls and bodyJs failure after exactly one call; `RhinoSourceScriptRuntimeTest` nested-scope/thread/cancellation cases; `AnalyzeUrlSharedTransportTest` production host guard | Source + regressions present, NOT RUN |
| Typed Rhino host errors | `RhinoSourceScriptRuntimeTest.preservesAllTypedHostFailureCodesThroughRhinoAjaxWrapper`, parent-cancellation and `RhinoSyncHttpBridgeTest` cancellation cases | Source + regressions present, NOT RUN |
| `LegadoJavaHelperAbiInventoryTest` | runtime-exposed helper signatures match the frozen JVM manifest; no unreviewed public additions | Source + manifest updated in record 343, NOT RUN |
| `SourceLoginSessionTest` + `SharedPreferencesSourceLoginSessionStoreTest` | source-scoped login header/info, exact header precedence, cross-site exclusion, streaming, AES vector, durable SharedPreferences readback after store recreation and per-source clear | JVM tests cover login semantics; Android persistence instrumentation source added in record 352, NOT RUN. Cookie jar expiry/merge and WebView import/export E2E remain unverified |
| `RhinoJsoupConnectionResponseTest` + `RhinoSourceHttpResponseCompatibilityTest` | Jsoup response metadata/body/header/charset/duplicate headers/Cookie/HTML-XML parse/body bytes+stream isolation; StrResponse raw/error-body behavior | Source + regressions present in record 344, NOT RUN |
| `RhinoSourceUtilityCompatibilityVectorTest` + runtime crypto tests | digest/HMAC/Base64/AES/DES/URI/time/Chinese golden vectors | Dedicated URI/Base64/digest/HMAC/timezone vectors added in record 344; AES/DES/Chinese covered by existing runtime tests; NOT RUN |
| File/archive capability boundary | `SourceScriptLocalFileStoreTest`, `SourceScriptArchiveSupportFixtureTest`, runtime file/archive helper cases and ABI manifest: canonical containment, traversal/symlink escape, ZIP/RAR/7z, URL/hex input, cleanup and native errors | Source + fixtures present; max entry count and uncompressed output quotas enforced; record 361 adds Android ZIP extraction through production file store/native libarchive, NOT RUN. RAR/7z extraction and API28/API35 ABI remain unverified |

**Current decision remains PoC-3 NOT APPROVED.** This pass includes source, ABI, documentation and regression-test authoring; no Gradle/JUnit/CI/APK/device tests were run. The nested AJAX stage remains a separate gated item; do not enable its production host as part of this helper/response audit.


## 21. Seventh pass: nested ajax execution design, re-entrancy and unified error boundary

### 21.1 Why calling the ordinary gateway from nested java.ajax is unsafe

- The outer URL script is evaluated by `RhinoSourceScriptRuntime.evaluate()` while holding `sourceLocks[source.id]`.
- `java.ajax` is a synchronous Rhino host call. It enters `RhinoSyncHttpBridge.execute()`, which blocks the Rhino caller while a child coroutine performs suspend transport work.
- Calling the ordinary `SourceHttpGateway.execute()` from that child coroutine for nested URL-option `js/bodyJs` would invoke the injected `LegadoEmbeddedScriptEvaluator`; the Android adapter would call `RhinoSourceScriptRuntime.evaluateWithResult/evaluate()` again and attempt to acquire the same non-reentrant per-source Mutex. That deadlocks.
- Evaluating against the shared Rhino scope on the bridge worker thread is also not approved: the scope is currently executing on the Rhino caller thread, and the engine's scope/context ownership has not been proven thread-safe.
- A synchronous `RhinoScriptEngine.eval(js, scope, coroutineContext?)` API exists, but its current `finally` unconditionally sets `cx.allowScriptRun = false`; nested use inside `evalSuspend` may alter the outer execution gate. Do not call it recursively until the engine has a dedicated nested-evaluation entry point that restores prior context flags and coroutine context and has re-entrancy tests.

### 21.2 Safe staged design to validate before implementation

1. **Prepare on the active Rhino caller thread:** parse nested ajax URL/options and resolve the base URL; evaluate URL-option `js` using a dedicated synchronous nested-evaluation API against the current source scope, without reacquiring the per-source Mutex. Validate the resulting URL and build an immutable `SourceHttpRequest` before any network call.
2. **Transport only on the bridge coroutine:** pass the immutable request to the shared request executor via `RhinoSyncHttpBridge.execute { ... }`. No Rhino scope, evaluator or script callback may run on the worker thread.
3. **Finish on the active Rhino caller thread:** after transport returns, evaluate `bodyJs` with the response body in the same nested-evaluation API, then return the final string to JavaScript. If URL js fails, do not issue a request. If bodyJs fails, report its typed script error after the one completed request; do not retry the HTTP call.
4. **Fail closed until nested evaluation is safe:** if the nested evaluator is unavailable, or the engine cannot prove same-thread nested context restoration, any nested ajax containing `js/bodyJs` must return `UNSUPPORTED_RULE` before network for URL js and must not silently ignore either option. Ordinary gateway js/bodyJs remains a separate supported path.
5. **Do not recurse through `SourceHttpGateway.execute()` from inside the bridge.** Extract shared pure request preparation and transport policy into a reusable executor; keep Rhino stage evaluation outside the worker coroutine.

### 21.3 Single request-policy boundary for both composition roots

Current duplicated code in `BadcatSourceHttpGatewayFactory` and `BadcatReadingEngineFactory` independently performs resolver → request factory → client and independently applies timeout/retry overrides. The proposed common boundary is:

`source + baseUrl + raw options → resolved options → request policy → SourceHttpRequest → SourceRequestClient.execute → SourceHttpResponse`

- One shared adapter owns URL parsing, upstream method fallback, retry default and response-retry boundary, timeout mapping, source header/cookie policy, host resource ceilings and error normalization.
- Composition roots may inject different storage/client instances, but must not redefine request semantics. Any host ceiling must be explicit policy metadata, not an invisible rewrite of upstream timeout/retry values.
- Preserve upstream default `retry=0` in the compatibility layer. Do not inherit the resolver's current implicit retry=1 or factory-specific minimum retry values as Legado semantics.
- Apply upstream method mapping in the compatibility adapter: POST→POST, HEAD→HEAD, every other upstream method value→GET. Broader transport methods, if retained, must be a separate Badcat-specific API.
- Keep HTTPS downgrade blocking and source-scoped cookies as documented security policy; return a stable typed error for blocked downgrade. Do not collapse it into generic parse/network failure.
- Do not change transport retry-on-I/O to imitate upstream HTTP-response retry until the exact call boundary and discarded-response closure behavior are tested.

### 21.4 Typed exception envelope across synchronous Rhino ABI

A synchronous Java method cannot return `EngineResult` directly through the current source ABI. Use a dedicated host exception (for example, `RhinoHostFailure(code, message, cause)`) as the bridge envelope:

- Resolver/request validation failures preserve `INVALID_SOURCE` or `UNSUPPORTED_RULE`.
- Transport failures preserve `NETWORK` and the original cause.
- Rhino stage failures preserve `PARSE` or `UNSUPPORTED_RULE` as appropriate.
- Runtime timeout becomes `RULE_TIMEOUT`; parent-job cancellation remains `CancellationException` and is never translated to a source parse failure.
- The runtime catch path must unwrap Rhino's nested wrapper causes and recover the typed host envelope before its generic `IllegalArgumentException → UNSUPPORTED_RULE` / `Exception → PARSE` mapping.
- An unwrapped `UnsupportedOperationException` from a deliberately unavailable host capability is also normalized to `UNSUPPORTED_RULE`, preserving its original message and cause; it must not fall through to generic `PARSE`.
- Preserve cancellation as control flow and cancel the active OkHttp Call; always close the per-evaluation bridge in finally.
- The evaluation catch must call `currentCoroutineContext().ensureActive()` first so parent-job cancellation wins, then scan the complete Rhino cause chain for `TimeoutCancellationException`; keep an explicit regression where an intermediate generic `CancellationException` wraps the timeout, plus the parent `JobCancellationException` + nested-timeout precedence case.

### 21.5 Public helper ABI manifest

Freeze the exposed Rhino surface as a deterministic manifest, not a hand-maintained prose list alone. The manifest must include each exposed object/class (`java`, `source`, `cache`, `cookie`, URL/HTTP response/raw wrappers, and the separate `LegadoRegexJsExtensions` Java object used by replacement `@js:` rules), public method name, ordered JVM parameter types, return type, overload arity and whether it is an explicitly supported alias. Reflection test filters compiler-generated bridge/synthetic methods and inherited `Object` methods; every added/removed/changed signature requires an explicit manifest update and compatibility rationale. This prevents accidental Kotlin public-method additions from becoming callable Rhino ABI.

### 21.6 Deterministic gate before production changes

### 21.6.1 Current source mapping (2026-12-18; no execution evidence)

The six gate labels above map to existing test sources; do not create duplicate classes merely to reproduce the prose names:

| Gate | Current source coverage |
|---|---|
| 1 — nested evaluation context | `RhinoNestedEvaluationContextTest`; `RhinoSourceScriptRuntimeTest.nestedAjaxEvaluationUsesCurrentRhinoContextWithoutReacquiringSourceMutex`, `nestedAjaxChildBindingsShadowVarLetAndConstResultWithoutLeakingCallerLexicals`, `nestedAjaxBatchRunsUrlAndBodyScriptsOnTheOwningRhinoThreadWhileTransportRemainsConcurrent` |
| 2 — nested AJAX URL/body stages | `LegadoJavaAjaxRequestAdapterTest` (prepare/execute/complete order, 0-request URL-js failure, one-request bodyJs failure); `AnalyzeUrlSharedTransportTest` (production nested-host guard request counts); `RhinoSourceScriptRuntimeTest.nestedAjaxBatchRunsUrlAndBodyScriptsOnTheOwningRhinoThreadWhileTransportRemainsConcurrent` |
| 3 — typed host errors and cancellation | `RhinoSourceScriptRuntimeTest.preservesAllTypedHostFailureCodesThroughRhinoAjaxWrapper`, `parentCancellationThroughNestedAjaxBridgeCancelsActiveTransport`; `RhinoSyncHttpBridgeTest.parentOperationCancellationUnblocksHostAndCancelsRequest` |
| 4 — request policy parity | `SourceRequestPolicyParityTest`; app `SourceRequestPolicyCompositionParityTest` (executes both adapter paths through recording transports and compares delivered requests/responses); `BadcatReadingEngineFactoryNestedAjaxHostContractTest` (both production roots use the shared adapter/timeout callback and keep nested host disabled) |
| 5 — Java helper ABI | `LegadoJavaHelperAbiInventoryTest.exposedHelperMethodsMatchFrozenJvmManifest` |
| 6 — timeout/cancellation precedence | `RhinoSourceScriptRuntimeTest.nestedHostTimeoutWrappedByRhinoBecomesRuleTimeout`, `nestedTimeoutBehindGenericCancellationWrapperBecomesRuleTimeout`, and `parentJobCancellationWinsOverNestedTimeoutInRhinoCauseChain` |

The prose labels `LegadoNestedAjaxOptionParityTest`, `LegadoRhinoHostTypedErrorTest`, and `RhinoCancellationCausePrecedenceTest` are not separate current class names; the table identifies the existing equivalent coverage. All listed sources remain **unexecuted**.

Gate 4 composition-root follow-up (record 501): BadcatFactoryCompositionRequestParityTest now drives the real Rhino @js:java.ajax(...) source-rule path through both BadcatSourceHttpGatewayFactory.create() and a fully instantiated BadcatReadingEngineFactory.create(). The latter uses only an in-memory catalog fixture; its production Rhino runtime, shared gateway, Java AJAX adapter, and login-session request wrapper remain active. A recording transport captures the delivered POST request and policy fields. This is a source-level regression addition until the first-layer exact-SHA run executes; it does not itself pass Gate 4. Gate 4 still requires the test to execute successfully and its exact transport evidence to be reviewed. Gates 1–3/5–6 and the PoC-3 approval decision are unchanged.

Gate 4 inventory clarification: `SourceRequestPolicyCompositionParityTest` now executes the prepared requests through both the raw gateway client and the login-session-wrapped app client, captures the requests received by each transport, and compares the delivered requests and responses; it no longer stops at `prepare()`. `BadcatReadingEngineFactoryNestedAjaxHostContractTest` still statically checks that both production composition roots create the shared adapter, inject ordinary and timeout-aware callbacks, and leave `sourceAjaxHostCall` unset. This strengthens the live adapter/transport evidence but does not instantiate both Android factories or observe live requests through each complete root. Gate 4 therefore remains **NOT VERIFIED** until the complete composition-root integration requirement and the exact-SHA first-layer execution evidence are satisfied; do not count this test-source change alone as a pass. Gate status is NOT VERIFIED, and PoC-3 remains NOT APPROVED. The 1568 nested-host guard preserves the production boundary; it does not count as a passed gate.

| Gate test | Exact proof required |
|---|---|
| `RhinoNestedEvaluationContextTest` + `RhinoSourceScriptRuntimeTest.nestedAjaxEvaluationUsesCurrentRhinoContextWithoutReacquiringSourceMutex` | nested sync evaluation preserves outer `allowScriptRun`, coroutine context, recursion accounting, lexical/source globals and current thread; actual source runtime invokes the nested evaluator without a second source Mutex acquisition |
| `LegadoNestedAjaxOptionParityTest` | URL js runs before request; bodyJs runs after response; both use current source scope; URL js failure sends zero requests; bodyJs failure sends exactly one request; unsupported option fails closed |
| `LegadoRhinoHostTypedErrorTest` | NETWORK/INVALID_SOURCE/UNSUPPORTED_RULE/RULE_TIMEOUT remain typed through Rhino wrappers; parent cancellation remains cancellation and cancels active transport |
| `SourceRequestPolicyParityTest` | both composition roots yield identical requests for same source/options; retry default 0; method fallback; timeout semantics; response retry boundary |
| `LegadoJavaHelperAbiInventoryTest` | runtime-exposed helper signatures match the frozen manifest exactly |
| `RhinoCancellationCausePrecedenceTest` | nested timeout wrapper is recognized as RULE_TIMEOUT; parent cancellation is not misreported as timeout |

**Gate decision (superseded by §23–24):** the dedicated nested Rhino API and initial engine test source now exist, but have not been compiled or executed. Same-thread/same-Context assertions are authored; source Mutex non-reentrancy is not covered by this engine-only test. PoC-3 remains **NOT APPROVED**. No nested ajax production wiring until engine tests and all six deterministic tests pass in the first validation layer.


## 22. Nested Rhino evaluation engine contract: direct source confirmation

Pinned host baseline: Badcat `main` at `3e3064551b8f4007a8e26017526b298c5b58d520`; Rhino engine files are the exact repository versions read from that ref. This section narrows the seventh-round design using the implementation, not just API names.

### 22.1 Confirmed engine mechanics

- `RhinoScriptEngine.evalSuspend(reader, scope)` enters one `RhinoContext`, exits the initial thread binding, then runs the script inside `withContext(RhinoContextElement(cx))`. The context element binds that same `cx` to the executing thread and only calls `Context.exit()` when it performed the bind.
- `RhinoContextElement.updateThreadContext` explicitly accepts `Context.getCurrentContext() === cx` without replacing it; a different already-bound context is rejected. Therefore a synchronous host callback running on the active Rhino thread can, in principle, use the already-bound context and current scope without creating a worker-side Rhino evaluation.
- `RhinoContext` carries mutable `coroutineContext`, `allowScriptRun`, and `recursiveCount`. `ensureActive()` checks the current coroutine Job; `checkRecursive()` rejects a depth at or above 10.
- The current synchronous `RhinoScriptEngine.eval(reader, scope, coroutineContext)` does save/restore `coroutineContext` and increments/decrements `recursiveCount`, but its `finally` unconditionally assigns `cx.allowScriptRun = false`. If called synchronously from a host method while an outer `evalSuspend` is still executing, it can close the outer script gate before the outer script returns. This is a concrete reason not to reuse ordinary `eval()` as the nested API.
- The supplied `VarScope` is used for compilation and execution, so a nested entry point can retain source globals and lexical scope only if it uses the exact active scope; constructing a fresh `ScriptBindings` would not satisfy the contract.

### 22.2 Required nested entry-point contract

Implement a separate synchronous nested entry point in the pinned Rhino module. It must:

1. Require an already active `RhinoContext` on the current thread, require that script execution is currently authorized, and reject calls from a different thread or without the active context.
2. Use the caller-supplied current `VarScope` and the already-bound `RhinoContext`; it must not enter a new coroutine, call `evalSuspend`, acquire a source Mutex, or move evaluation to the HTTP worker.
3. Snapshot the previous `allowScriptRun` and `coroutineContext`; increment `recursiveCount`, enforce `checkRecursive()`, compile and execute with the same compatibility compiler and top-level-this behavior, then restore the exact previous values and decrement the recursion count in `finally`.
4. Preserve the outer execution gate even on syntax/runtime exceptions and cancellation. It must not convert a parent cancellation into a parse error.
5. Keep the existing public `eval()` behavior unchanged unless separately justified; the nested method must be a distinct, narrowly scoped API rather than silently changing every synchronous caller.

### 22.3 Required deterministic engine tests

Before using this entry point for nested ajax, add tests proving: (a) same-thread and same-`Context` identity; (b) outer `allowScriptRun` remains true after successful nested evaluation and after nested failure; (c) coroutine context identity is unchanged; (d) recursion count returns to its exact outer value and the depth limit still applies; (e) source globals and lexical bindings are visible and mutations persist in the same scope; (f) a call from a thread without the active context fails closed; and (g) the outer script can continue executing after the nested call.

The application-level `RhinoNestedEvaluationContextTest` must additionally prove no second `sourceLocks[source.id]` acquisition. The six PoC-3 gate suites in §21.6 remain required; this engine contract test is the first prerequisite, not a replacement for them.

**Current decision (superseded by §23–24):** the dedicated API and an initial test suite have since been added, but remain unexecuted. The engine contract is **not yet proven**, PoC-3 remains **NOT APPROVED**, and no production nested ajax option should be enabled.


## 23. First implementation slice: guarded synchronous nested evaluation

- Added `RhinoScriptEngine.evalNested(js, scope)` as a distinct entry point. It requires an already active `RhinoContext` on the current thread and `allowScriptRun=true`; it does not call `Context.enter/exit`, `evalSuspend`, or any source lock.
- The method compiles with the same compatibility compiler and executes against the exact caller-provided `VarScope` and existing `RhinoContext`. It snapshots/restores the previous coroutine context and execution gate, increments the recursion depth, enforces the existing recursion limit, and decrements the depth in `finally`.
- Added `RhinoNestedEvaluationContextTest` with cases for same active context/scope, source-global visibility and mutation, outer execution continuing, restoration after nested script failure, fail-closed behavior without an active context, and recursion-limit restoration.
- This is only the Rhino-engine prerequisite. It does not wire nested `java.ajax`, URL `js/bodyJs`, transport execution, typed host errors or the six §21.6 application gate suites. Those remain blocked until this engine contract is executed and reviewed.
- **Execution status:** tests were authored but not run; no Gradle compile/test or CI was started. The commit uses `[skip ci]` to honor the no-unrequested-CI rule. This change must not be described as passing or production-ready until the GitHub-first validation is explicitly run and inspected.
- No source caller, database schema, fixed source corpus, original APK or original app data was changed.


## 24. Follow-up verification boundary and ledger correction

- The first implementation slice is the code recorded in §23. Its current API now calls `cx.ensureActive()` before compilation/execution, so an already-cancelled owning coroutine cannot begin nested work.
- `RhinoNestedEvaluationContextTest` additionally invokes a probe from inside nested JS to assert that the nested script is running on the exact outer thread and sees the exact active RhinoContext. The test source also covers scope mutation, outer gate restoration, nested script exception, no active context and recursion depth.
- Important boundary: this test exercises the Rhino engine directly. It does **not** construct `RhinoSourceScriptRuntime` and therefore does not prove that nested ajax avoids reacquiring `sourceLocks[source.id]`. That remains a separate required application-level assertion in the §21.6 gate.
- The test and production module have not been compiled or executed. No CI was triggered. Status remains **implemented, unverified**; PoC-3 remains **NOT APPROVED**.
- Ledger correction: the fourth volume already contained 0601–0689. The newly appended nested-eval item is 0690, not 0648. The duplicate heading was corrected without renumbering historical items.


### 24.1 Engine test source expansion (2026-12-09)

- Extended `RhinoNestedEvaluationContextTest` with source cases for top-level lexical binding visibility/mutation, cross-thread fail-closed behavior, and parent-job cancellation propagation.
- These are authored tests only. They have not been compiled or executed; they are not evidence that the engine contract passes.
- The application-level no-second-`sourceLocks[source.id]` assertion remains absent. All six §21.6 deterministic gate suites remain mandatory. PoC-3 remains **NOT APPROVED**.


### 24.2 Gate inventory audit (2026-12-09; source review only)

- The current `RhinoNestedEvaluationContextTest` is under the app test source set and directly exercises `RhinoScriptEngine`; it does not instantiate `RhinoSourceScriptRuntime` or prove no second `sourceLocks[source.id]` acquisition.
- Exact-name repository searches did not locate independent implementations for `LegadoNestedAjaxOptionParityTest`, `LegadoRhinoHostTypedErrorTest`, or `SourceRequestPolicyParityTest`. Their contracts remain specifications, not passing tests.
- §21.5 ABI work is not yet frozen. Runtime scope injects `java` (`RhinoSafeSourceJavaExtensions`), `cookie` (`RhinoSourceCookieExtensions`), `source` (`RhinoSourceLoginExtensions`), and `cache` (`RhinoSourceCacheExtensions`); exposed response/raw/URL/crypto wrappers and selector element wrappers also need inventory review.
- Next implementation slice: finish the exact public JVM signature inventory (excluding synthetic/bridge/inherited `Object` methods), then add `LegadoJavaHelperAbiInventoryTest`. No code was changed and no tests/CI were run during this audit.


### 24.3 Frozen helper ABI source inventory (2026-12-09; unexecuted)

- Added `app/src/test/resources/legado-java-helper-abi.txt` covering the scope-injected `RhinoSafeSourceJavaExtensions`, `RhinoSourceLoginExtensions`, `RhinoSourceCacheExtensions`, `RhinoSourceCookieExtensions` plus their returned HTTP/raw/URL/crypto and selector element wrappers.
- Added `LegadoJavaHelperAbiInventoryTest`: reflection over each declared public non-static instance method; filters synthetic and bridge methods; compares exact method name, ordered canonical JVM parameter types and return type against the sorted manifest.
- The manifest and test are authored but not compiled or run. JVM/Kotlin signature correctness remains unverified until the test executes. This does not establish source-level upstream API parity; it only freezes the currently exposed Badcat ABI. Any compatibility additions/removals require an explicit manifest update and upstream rationale.
- No production wiring or nested AJAX behavior changed. PoC-3 remains NOT APPROVED.

- Manifest review correction: `LegadoSourceElementList` inherits public methods from AbstractList/AbstractCollection/List/Collection/Iterable. The test therefore inventories inherited public methods too (excluding only methods declared by `Object`, synthetic/bridge and static methods); the resource includes the Java 21 collection/list defaults. This wider surface is part of the current exposed ABI and must be reviewed before release. Not executed.


### 24.4 Request retry default correction and partial parity coverage (2026-12-09; unexecuted)

- `LegadoUrlResolver` previously defaulted URL option `retry` to 1 and had a regression test asserting that behavior. This conflicts with the Legado `UrlOption.retry` default of 0 documented in the source-rule reference.
- Changed the resolver default to 0; explicit retry values remain preserved and range-validated. Updated `BadcatReadingEngineFactory` Java helper closures to preserve the retry count returned by `SourceRequestFactory` rather than forcing one retry or capping explicit retry values.
- Added `SourceRequestPolicyParityTest` for factory-level default GET/retry=0, explicit method/timeout/redirect/retry option propagation, and transient response retry boundaries.
- **Incomplete gate:** the new test does not yet instantiate/compare both Android composition roots. Their timeout/redirect defaults and `BadcatSourceHttpGatewayFactory`'s default Java helper coverage still require a dedicated integration seam/test. No claim of full §21.6 parity.
- Tests not compiled or run; no Gradle/CI execution. No nested AJAX production wiring. PoC-3 remains NOT APPROVED.


### 24.5 java.ajax URL option script handling audit (2026-12-09)

- Pinned upstream `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` `AnalyzeUrl.kt` confirms `UrlOption.js` is evaluated after static URL/options parsing and before request dispatch; `bodyJs` is evaluated after the HTTP response body is available. Both evaluations use AnalyzeUrl's source-scoped JS bindings.
- Badcat's ordinary `SourceHttpGateway.execute` already evaluates URL option `js` before `SourceRequestFactory.create` and `bodyJs` after `client.execute`. This does not implement the synchronous nested `java.ajax` host-call semantics.
- Badcat `LegadoUrlResolver` parses both fields into `LegadoResolvedUrl`, but `SourceRequestFactory.create(source, resolved)` consumes only static request fields. The app-level `LegadoJavaAjaxRequestAdapter` previously ignored both script fields, silently issuing a request without the rule-specified transformation.
- Third-category 0698 changes the adapter to fail closed with typed `UNSUPPORTED_RULE` for either script field until the nested evaluator is approved and wired; regression tests assert zero transport requests. This is an interim safety boundary, not gate #2 completion.
- Remaining gate #1 gap: no app-level proof that nested evaluation uses the active source scope without reacquiring `sourceLocks[source.id]`. Remaining gate #2: no dedicated `LegadoNestedAjaxOptionParityTest` proving URL-js-before-request, bodyJs-after-response, same-source bindings, URL-js failure request count=0, bodyJs failure request count=1, and unsupported-option fail-closed behavior. No nested AJAX production wiring before all six §21.6 gates pass.


### 24.6 Gate #1 应用层嵌套执行架构审查（2026-12-09；仅源码审查）

- `RhinoSafeSourceJavaExtensions.ajaxRequest` 是由 Rhino 脚本同步调用的 JVM callback；当前 runtime lambda 先在该 callback 中调用 `httpBridge.execute { ... }`，后者才将 suspend transport 派发到 IO。因此嵌套脚本必须在 `httpBridge.execute` 之前、原 Rhino callback 内执行，不能放入 IO block。
- `RhinoScriptEngine.evalNested(js, scope)` 要求当前线程存在活动 `RhinoContext` 且 `allowScriptRun=true`，使用调用方传入的 scope；不 enter/exit Context、不调用 `evalSuspend`、不获取 source Mutex。应用层应捕获当前 scope，仅在同步 host callback 中调用它。
- 正确阶段顺序（待实现，不代表当前行为）：解析 URL/options → 原 Rhino 线程执行 URL `js` → 纯 HTTP request 交给 IO bridge → transport 返回原 Rhino 线程 → 原线程执行 `bodyJs` → 返回外层脚本。
- Adapter 必须拆分同步准备阶段与 suspend transport 阶段；nested callback 禁止调用 `RhinoSourceScriptRuntime.evaluate()` 或任何会获取 `sourceLocks[source.id]` 的入口，因为外层 evaluate 已持有该锁。
- Gate #1 测试必须构造真实 `RhinoSourceScriptRuntime` 并从 JS 调用 `java.ajax`，断言同线程/Context/scope、词法与 global 状态读写、外层继续执行、source lock 不会二次获取（有限超时防死锁）及 URL-js-before-transport。只测试 Rhino engine 不满足此 gate。
- 本轮未拆分 adapter、未新增 runtime-level seam/test；0698 fail-closed 保持。仅完成调用链与架构边界审查。未运行 Gradle/单测、未启动 Actions、未使用服务器、未修改 workflow、未构建 APK。PoC-3 仍 NOT APPROVED。


### 24.7 Gate #1 应用层同步 host seam 与测试源码（2026-12-09；未执行）

- `RhinoSourceScriptRuntime` 新增可选 `sourceAjaxHostCall`，该同步回调在 Rhino `java.ajax` host method 内调用；runtime 向它提供闭包 `evaluateNested`，直接调用 `RhinoScriptEngine.evalNested(normalize(js), scope)`，绑定本次 evaluation 的实际 `scope`，不会调用 `evaluate()` 或 source Mutex。
- 新增 `onSourceEvaluationLockRequested` 观测点；测试注入计数器，真实执行 `RhinoSourceScriptRuntime.evaluate(source, "...java.ajax('/nested')...")`，断言 source lock 请求一次、callback 保持同一线程/active Context、外层 lexical `let` 可读写并继续执行。
- 此 seam 默认 null；未设置时 production roots 继续走旧 `sourceAjax` → `RhinoSyncHttpBridge` 路径。没有改变 production nested AJAX 行为，0698 对 URL-js/bodyJs 的 `UNSUPPORTED_RULE` fail-closed 仍有效。
- 测试源码尚未 Gradle 编译/执行；仅静态审查。该测试覆盖 Gate #1 核心 app-runtime 上下文/锁契约，但在执行与结果审查前 Gate #1 不标记通过。Gate #2、其他 gate 未变化，PoC-3 仍 NOT APPROVED。


### 24.8 java.ajax adapter 阶段边界（第三类 0701；源码未执行）

- `LegadoJavaAjaxRequestAdapter.prepare` 是同步阶段：调用 `LegadoUrlResolver`，如有 URL-js 则调用传入 evaluator 并用结果覆盖 resolved URL；检查 bodyJs evaluator 是否可用，之后调用 `SourceRequestFactory` 生成 request。
- `executeTransport` 是 suspend 阶段：仅调用 `SourceRequestClient.execute`，保留 typed error/cause，校验 2xx 与 8 MiB 响应上限，返回 `SourceHttpResponse`。
- `complete` 是同步阶段：如有 bodyJs，使用传入 evaluator 和 response.body 计算最终字符串；否则返回原 body。
- 旧 `execute()` 仍以无 evaluator 的方式组合上述方法，因此 production 现状对 js/bodyJs 继续在请求前 fail-closed；尚未启用 nested evaluator。
- 测试源码覆盖 URL-js-before-transport、bodyJs-after-response、URL-js failure 0 request、bodyJs failure 1 request。仅 adapter-level contract；真实 Rhino scope/Context/thread 测试仍待添加。
- 未运行 Gradle/单测/CI，未使用服务器，未改 workflow，未构建 APK。Gate #2 未通过，PoC-3 NOT APPROVED。


#### 24.8 amendment — preserve the nested-AJAX production gate after AnalyzeRule migration (2026-12-18; 1568)

- The full pinned `AnalyzeRule` migration exposes `java.ajax`; its upstream implementation constructs `AnalyzeUrl` directly. To keep §21.6 / §24.9 gates authoritative, the application host now marks `AnalyzeRule.ajax`, `JsExtensions.ajax`, `ajaxAll`, and `ajaxTestAll` as nested-AJAX callers.
- Marked nested callers may still use static URL options through the existing shared transport. URL-option `js`/embedded scripts fail before transport; `bodyJs` fails after exactly one transport request; `webView=true` fails before transport. This is an explicit fail-closed boundary, not production nested-evaluation wiring.
- Focused regression source asserts request counts for all three dynamic cases and that static nested-AJAX options remain allowed. Tests remain unexecuted. No production `sourceAjaxHostCall` callback is installed; PoC-3 remains NOT APPROVED until all six §21.6 gates execute and pass.

### 24.9 Gate #1/#2 application runtime integration fixture (第三类 0702；registered, not implemented)

- **Task ID:** `R3-LEGADO-NESTED-AJAX-RUNTIME-INTEGRATION-20261210-0702`.
- **Starting exact HEAD:** `2737d527dcad2d2b5e75957f9c0de75cf26ebfd7`, branch `main`; pinned upstream remains `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** connect the already-existing optional `RhinoSourceScriptRuntime.sourceAjaxHostCall` test seam to the 0701 three-stage `LegadoJavaAjaxRequestAdapter` using a deterministic in-memory `SourceRequestClient`. Prove URL-js and bodyJs execute through `RhinoScriptEngine.evalNested` in the same active application Rhino thread/Context/source scope, while only the immutable HTTP request runs through `RhinoSyncHttpBridge` on its child IO transport.
- **Allowed paths:** `app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt` (test seam only; default production path must remain unchanged); `app/src/test/kotlin/app/badcat/client/runtime/RhinoSourceScriptRuntimeTest.kt`; `app/src/test/kotlin/app/badcat/client/runtime/LegadoJavaAjaxRequestAdapterTest.kt` only if required for focused fixture reuse; this audit section; `docs/LEGADO-CORE-QUICK-START.md`; `03-LEGADO-CI-0601-0800.md`; `03-LEGADO-RUNTIME-INDEX.md`; and the latest dated section of `docs/project-completion-checklist.md`.
- **Required behavior:** (1) URL-js receives its input as the active `result` binding and executes before transport; (2) transport executes exactly once on the bridge worker and receives the transformed request; (3) bodyJs receives the response body as `result` and executes only after transport returns to the original Rhino caller thread; (4) both nested scripts see and mutate the same outer lexical/source globals and active RhinoContext; (5) temporary `result` injection is restored exactly after each nested call; (6) the source evaluation Mutex is requested exactly once; (7) URL-js failure produces zero requests, bodyJs failure exactly one request; (8) no second `runtime.evaluate()`, no source lock reacquisition, no nested script execution on the IO worker.
- **Risks / guardrails:** upstream `AnalyzeUrl.evalJS(jsStr, result)` creates bindings with the supplied `result`; a fixture that merely closes over a constant or interpolates script text is insufficient. Do not run Rhino against a scope from the worker thread. Preserve `RhinoSyncHttpBridge` cancellation/timeout behavior and typed `RhinoHostFailure` propagation. Do not alter production composition roots or enable nested AJAX.
- **Validation:** focused `RhinoSourceScriptRuntimeTest` application callback case and `LegadoJavaAjaxRequestAdapterTest` stage/error/request-count cases; then only the four Layer-1 groups allowed by the quick-start (contract tests, pinned Rhino dependency verification, restricted Rhino host tests, third-category App unit tests), on one exact HEAD if a workflow can be proven to exclude APK/Layer-2 work. No workflow edits, no APK, no device/API matrix, no live-source or second-layer acceptance.
- **Exit criteria:** focused integration fixture passes with same-thread/Context/scope and lock count assertions; request order/count assertions pass; existing 0700 callback regression and 0701 adapter contracts remain green; no production root is wired; all Layer-2 work remains skipped. If a safe Layer-1 execution path cannot be established, record validation as BLOCKED rather than claiming success.
- **Explicit exclusions:** no production nested AJAX enablement, no changes to either composition root, no broad source/API parity claim, no workflow/Gradle/dependency/UI/database/schema changes, no APK/device/live-source acceptance, and no Layer-2/eight-category validation.
- **Status:** SOURCE IMPLEMENTATION PRESENT / REGRESSION SOURCE ADDED / NOT VERIFIED. Records 318–319 implement the nested child scope and helper-binding corrections. The Java binding remains a source-aware helper facade rather than proof of the complete AnalyzeUrl request object ABI; PoC-3 remains gated. PoC-3 remains NOT APPROVED until all six §21.6 gates are actually executed and reviewed.


#### 24.9 amendment — keep RhinoContextElement off the HTTP worker

- **Additional source finding:** `RhinoSourceScriptRuntime` currently constructs `RhinoSyncHttpBridge(currentCoroutineContext())`. The current coroutine context inside `RhinoScriptEngine.evalSuspend` contains the internal `RhinoContextElement`; `RhinoSyncHttpBridge` then creates its IO `CoroutineScope` from that full context plus `Dispatchers.IO`. `RhinoContextElement.updateThreadContext` therefore binds the same Rhino `Context` onto the HTTP worker thread even though the worker is intended to perform transport only.
- **0702 scope amendment:** construct the bridge with only the active evaluation `Job` (which the bridge uses to parent its `SupervisorJob`) rather than the full coroutine context. This retains parent cancellation/timeout propagation while preventing Rhino thread-context propagation to the transport worker. Do not change the bridge's request/cancellation mechanics or its independent direct tests.
- **Additional required assertion:** the in-memory `SourceRequestClient` must observe `Context.getCurrentContext() == null` on the transport worker; both nested JS stages must observe the original non-null Context and caller thread. After transport returns, the caller must still hold the original Context.
- **Risk:** stripping unrelated coroutine context elements could alter cancellation or diagnostics. Preserve the parent `Job` and rerun existing timeout/cancellation bridge tests in the permitted Layer-1 scope.
- This amendment does not authorize production composition-root wiring or nested AJAX enablement. It is part of the same registered 0702 test-boundary task.


#### 24.9 implementation checkpoint (2026-12-10; source added, validation blocked)

- **Code commits:** `40bc945afdb72f1b6d3bb0d939bbd90798894037` adds the test seam's two-argument nested evaluator and bridge-only suspend transport callback; `d32183b54dc83ce3389a3d5e8abbc59856ad5d82` passes only the owning evaluation Job into `RhinoSyncHttpBridge`, preventing `RhinoContextElement` from propagating to its IO worker; `f8c08058bda49c51d9436763bd1ff76aa3a72e49` adds the real runtime + adapter fixture; `d2771403e018e5b889c1d8bce306db69b768f698` asserts the transport worker has no bound Rhino Context.
- The runtime callback now supplies the nested stage's `result` value temporarily on the exact active `ScriptBindings` scope and restores the previous own property in `finally`. It also supplies a synchronous bridge function that executes only the suspend transport block through `RhinoSyncHttpBridge`.
- The new deterministic fixture runs URL-js, one in-memory HTTP request and bodyJs in order; checks URL rewriting, response-body binding, lexical source-scope mutation, restoration of the outer `result`, both nested stages' same Rhino thread/Context, transport on a different thread with no bound Rhino Context, and one source Mutex request. Existing adapter tests already contain URL-js failure = 0 requests and bodyJs failure = 1 request assertions.
- **Production boundary unchanged:** both production composition roots still leave `sourceAjaxHostCall` unset; normal `java.ajax` remains on the existing path and URL-js/bodyJs remain fail-closed there. No nested AJAX production feature has been enabled.
- **Validation blocked, not passed:** no local Gradle workspace is available. The only current `.github/workflows/android-build.yml` executes APK assembly and best-effort live-source probes after its test steps; the workflow directory has no dedicated Layer-1-only workflow. Triggering it would exceed the closed Layer-1 scope, so no Actions run was started. No Gradle test, CI, APK, device or live-source result is claimed.
- **Gate status:** test source now covers the intended app-level Gate #1/#2 path, but neither gate is marked passed until execution evidence exists. The other four §21.6 gates also remain unexecuted; PoC-3 remains NOT APPROVED.


#### 24.9 follow-up — nested bodyJs exception restoration regression (2026-12-10; unexecuted)

- Extended `RhinoSourceScriptRuntimeTest` with `nestedAjaxRestoresOuterResultWhenBodyJsThrowsAfterOneRequest`.
- The fixture performs one in-memory transport, throws from nested bodyJs, asserts exactly one request, then evaluates the same persistent source scope again and checks that the original outer `result` and lexical source variable remain intact.
- Split the success fixture's URL and body evaluators to match pinned `AnalyzeUrl.evalJS` null handling: a null URL-js result retains the input URL; bodyJs uses nullable `toString()` semantics.
- This is additional authored regression coverage only. No Gradle/test/CI execution; the validation block and PoC-3 NOT APPROVED status remain unchanged.


### 24.10.1 Shared-global namespace identity follow-up (第三类 1333；source added, unverified)

- Pinned `BaseSourceExtensions.getSharedGlobalStateKey()` composes `md5(jsLib):javaClass.name:md5(getKey())`.
- The current Badcat source runtime represents BookSource through an `app.badcat.engine.BookSource` transport descriptor. Its shared-global handle and cleanup namespace now use the pinned runtime class identity `io.legado.app.data.entities.BookSource`, together with the same MD5(jsLib) and MD5(source key) components.
- Added JVM regression sources asserting the exact key layout and proving `clearSourceState()` invalidates the corresponding shared-global namespace. No Gradle/test execution evidence exists.
- This only corrects the source-class component for the current BookSource-only runtime. It does not supply real upstream BaseSource/BookSource object identity or close §24.10's nested binding-scope/lexical-shadowing requirements. PoC-3 remains NOT APPROVED.

## 24.10 Pinned AnalyzeUrl nested binding parity correction (第三类 0703；source implementation present, not verified)

- **Task ID:** `R3-LEGADO-NESTED-AJAX-BINDING-PARITY-20261210-0703`.
- **Finding source:** pinned upstream `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`, `AnalyzeUrl.kt` → `evalJS(jsStr, result)`; `BaseSourceExtensions.kt` → `getShareScope/getSharedGlobalStateKey`; `SharedJsScope.kt` → per-jsLib shared scope and crypto fallback; repository `legado-rhino/ScriptBindings.kt`.
- **Upstream behavior confirmed:** each `AnalyzeUrl.evalJS` call constructs a fresh `ScriptBindings`, populates `java`, `baseUrl`, `cookie`, `cache`, `page`, `key`, `speakText`, `speakSpeed`, `book`, `source`, and the supplied `result`; then chains that bindings object to the source jsLib shared scope (or crypto scope fallback) with the source shared-global-state key, and calls `RhinoScriptEngine.eval`. The nested binding is not the active caller's persistent lexical `VarScope`.
- **0702 parity gap:** current test seam writes the nested `result` as an own property on the same persistent source `ScriptBindings` and calls `evalNested` against that scope. This works for the current fixture's outer `var result`, but does not prove correct shadowing when the caller declares lexical `let result`/ `const result`. The 0702 fixture also expects nested URL/body scripts to read and mutate an outer lexical `let lexicalAjaxValue`; that expectation is not established by pinned upstream `AnalyzeUrl.evalJS`, whose new bindings chain to the jsLib/crypto shared scope rather than the active caller lexical environment.
- **Required follow-up:** (1) design a per-stage child binding scope with the exact safe host binding inventory; (2) chain it to the runtime's source/jsLib shared state without exposing the caller's lexical environment or crossing source boundaries; (3) preserve the pinned upstream `result` binding and null/return semantics; (4) add tests for outer `var`/ `let`/ `const result`, nested local declarations, source shared-global reads/writes, jsLib helpers, failure isolation, and no second Mutex acquisition; (5) compare the behavior against the pinned upstream path before considering production wiring.
- **Scope boundary:** this is a first-layer compatibility correction only. No production composition-root wiring, no nested AJAX enablement, no workflow/Gradle/dependency/UI/DB/schema changes, no APK/device/live-source probes, and no Layer-2 eight-category acceptance.
- **Validation:** static source comparison only. No test or build executed. 0702's existing integration fixture remains authored but unexecuted and must not be treated as upstream-parity proof. PoC-3 remains **NOT APPROVED**.
- **Status:** REGISTERED / IMPLEMENTATION NOT STARTED / NOT VERIFIED.


### 2026-12-10 validation-trigger incident note

- The documentation-only commits registering 0703 unexpectedly matched the repository's existing `.github/workflows/android-build.yml` push trigger and started Actions run **#5362** (run ID `48439854707`) on main HEAD `7ef0b883d350d122a0183d8c64d4a0fc597a702f`.
- Inspected job `assemble-debug`: setup steps were in progress; later pending steps include contract tests, pinned Rhino verification, bounded Rhino host tests, **Assemble debug APK**, and multiple live-source probes. This run is broader than the intended closed Layer-1 scope and is not counted as authorized Layer-1-only validation. No test result is claimed.
- The available GitHub connection exposes no workflow-run cancellation action, so cancellation could not be performed from this session. User-facing run URL: `https://github.com/xkszds/badcat-legado-client/actions/runs/48439854707`.
- All subsequent documentation commits use `[skip ci]` to prevent another accidental push-triggered run. Do not rerun or treat #5362 as a clean Layer-1 gate.


## 24.11 Nested AJAX child-binding parity implementation (第三类 0704；source added, unverified)

- Task ID: R3-LEGADO-NESTED-AJAX-CHILD-BINDINGS-20261210-0704; follows §24.10 and pinned upstream AnalyzeUrl.evalJS at 330e606c4d57e08adc056ff8ab7a4132c784da9.
- RhinoSourceScriptRuntime now maintains a source-specific nested shared scope, initialized with the restricted crypto compatibility layer and source jsLib. It is created before the persistent rule scope so the source shared-global object's prototype includes the jsLib layer.
- Each nested URL-js/bodyJs evaluation creates a fresh ScriptBindings, chains it to the source nested shared scope with the same source shared-global handle, and binds only the pinned AnalyzeUrl request fields. Arbitrary caller bindings and source-only aliases are not inherited. It does not chain to the caller's persistent rule scope and cannot read caller lexical bindings or ordinary rule-scope vars.
- The persistent rule scope now chains to the same source/jsLib shared layer; jsLib is no longer evaluated a second time in that rule scope. mainJs remains initialized in the persistent source rule scope. Source edits and clearSourceState invalidate the nested shared scope and jsLib hash.
- Tests updated for outer var/let/const result shadowing, caller lexical isolation, child-local declarations, jsLib helper visibility, shared globalThis state, URL-js/bodyJs fresh scopes with same local declaration name, and source Mutex single acquisition.
- Review boundary: implementation is based on pinned upstream binding topology but is not proven equivalent by execution. Badcat's source-keyed shared-global handle is not the exact upstream BaseSource key formula. Production composition roots remain unwired; no nested AJAX production enablement.
- Validation: no Gradle compile/test, no Actions, no server, no APK, no device/live-source probes. Gate #1/#2 remain NOT VERIFIED; Gates #3–#6 remain unexecuted; PoC-3 remains NOT APPROVED.


#### 24.11 follow-up — jsLib absent-to-present invalidation

- Static review found an edit transition not covered by the older jsLib hash guard: a source first evaluated without jsLib stores an empty nested shared-scope hash, then later receives a non-empty jsLib. The previous source hash is null, so the prior guard would rebuild the child shared scope but leave the persistent rule scope linked to the old parent/global object.
- The source reset predicate now also compares the recorded nested jsLib hash against jsLibHash.orEmpty(); empty-to-present and present-to-empty transitions therefore clear source rule scope, nested shared scope, shared-global handle, and both script hashes before recreation.
- Added an application runtime regression source: evaluate once without jsLib, then evaluate the same source ID with a jsLib helper and assert the helper is visible from the rebuilt rule scope.
- Source/test only; no Gradle compile/test or Actions. This closes a static invalidation gap but remains unverified. PoC-3 NOT APPROVED.


#### 24.11 amendment — keep nested jsLib initialization inside the source timeout

- A follow-up safety review found the initial 0704 implementation evaluated the nested crypto shim/jsLib while constructing the shared scope, before entering the runtime's existing timeout. That would let a hanging jsLib initializer bypass the configured source-script execution limit.
- The shared scope is now allocated without running source code; crypto shim and jsLib initialization happen at the start of the existing withTimeoutOrNull evaluation block. If initialization throws or times out, the partial nested scope, persistent source scope, shared-global handle, and associated hashes are invalidated before propagating the failure.
- The persistent rule scope and per-stage child bindings still chain to that same shared parent, preserving the intended jsLib/shared-global topology. This is source-level hardening only; not compiled or executed.



## 24.12 Gate #3 parent-cancellation transport integration regression (第三类 0705；源码未验证)

- Task ID: R3-LEGADO-NESTED-AJAX-PARENT-CANCEL-TRANSPORT-20261210-0705.
- Existing coverage already asserts that NETWORK/INVALID_SOURCE/UNSUPPORTED_RULE/RULE_TIMEOUT host failures survive the Rhino wrapper and that direct parent cancellation remains cancellation. `RhinoSyncHttpBridgeTest` independently proves its parent operation cancellation cancels the suspended request.
- 0705 adds the missing combined runtime path: execute `java.ajax` through `RhinoSourceScriptRuntime.sourceAjaxHostCall`, enter the supplied bridge-only `executeTransport` callback, suspend the transport, cancel the owning parent Job, and assert the transport's `finally` runs while the host result remains CancellationException (not RULE_TIMEOUT).
- This connects the typed-host/cancellation gate to the actual runtime → bridge → transport path without wiring either production composition root.
- Scope: test source + audit/ledger/status docs only. No production behavior, workflow, branch, source corpus, APK or original app data changed.
- Validation: not compiled or executed. No Actions started or cancelled; no server, APK, device or live-source probes. Gate #3 remains NOT VERIFIED; all six §21.6 gates remain unpassed; PoC-3 NOT APPROVED.


## 24.13 Pinned Legado HTTP method fallback parity (第三类 0706；源码未验证)

- Task ID: ${id}.
- Pinned upstream AnalyzeUrl method mapping uses POST and HEAD as explicit special cases; all other values, including unknown methods, fall back to GET. The current resolver instead accepted PUT/PATCH/PROPPATCH/REPORT and rejected DELETE/OPTIONS, diverging from upstream behavior.
- Changed URL option method resolution to POST/HEAD/otherwise GET. Added resolver/request-policy tests for POST, HEAD, GET and fallback from PUT/PATCH/PROPPATCH/REPORT/DELETE/OPTIONS. Added an app adapter-instance comparison proving two independent adapters (the same adapter class instantiated by reading and gateway roots with different client wrappers) produce identical SourceHttpRequest values for the same source/options.
- Limitation: this does not yet instantiate the Android factories themselves; durable login-session client behavior remains a separate transport/session concern. Gate #4 remains partial and NOT VERIFIED until actual composition-root integration and execution evidence exist.
- Source/test/docs only. No Gradle compile/test or CI; no workflow edits, APK, device or live-source probes. PoC-3 remains NOT APPROVED.


## 24.14 AnalyzeUrl retry and timeout policy parity correction (第三类 0707；源码未验证)

- Task ID: R3-LEGADO-ANALYZURL-RETRY-TIMEOUT-PARITY-20261210-0707.
- Corrected `OkHttpSourceRequestClient` defaults to pinned HttpHelper dimensions: connect 15s, read 60s, write 15s, call 60s. Per-request URL timeout now changes read timeout only; call timeout is `max(60s, 2 × read timeout)`, capped at `Int.MAX_VALUE` milliseconds. Connect/write remain at their defaults.
- Removed `BadcatReadingEngineFactory`'s hidden 15s timeout and forced redirect override from the `java.get`/`java.request` helpers, so the shared client defaults and explicit request options control behavior.
- Retry semantics now match pinned `newCallResponse(retry=0)`: retry completed HTTP responses that are neither 2xx nor 3xx, close the consumed response before retry, and do not add a separate application-level IOException retry loop. OkHttp's own retryOnConnectionFailure remains enabled.
- Tests updated for default timeout dimensions, read-vs-derived-call timeout, all non-success/non-redirect response statuses, and no method-specific retry restriction. Prior I/O retry helper tests removed because that helper is no longer part of the request policy.
- Source/test/docs only; no Gradle compile/test or Actions. Gate #4 remains NOT VERIFIED; PoC-3 NOT APPROVED.


## 24.15 BaseSource login-header CookieStore side effects (第三阶段 1144；implementation added, unverified)

Pinned upstream `BaseSource.putLoginHeader(header)` parses the header map, selects `Cookie` first and lowercase `cookie` second, calls `CookieStore.replaceCookie(getKey(), cookie)` when present, then persists the original header JSON. `removeLoginHeader()` deletes the saved header and calls `CookieStore.removeCookie(getKey())`.

Badcat previously persisted/removed only the login-header record. `RhinoSourceLoginExtensions` now accepts explicit cookie remove/replace callbacks; `RhinoSourceScriptRuntime` wires them to the shared domain-global CookieStore adapter. A later all-callsite audit found the source-catalog and Login UI v2 Activity runtimes had only wired cookie reads. Registration 1146 now injects CookieJar read/remove/set/replace callbacks at both sites, and the runtime default remove callback fails closed when no CookieStore host exists. The regressions `loginHeaderMutationMirrorsCookieStoreSideEffects` and `loginHeaderRemovalFailsClosedWhenCookieStoreIsNotConnected` cover the bridge and missing-host boundary.

Commits: `9dc001710d4da703eca616515ee2f3aa51e21172`, `288d747dad25d2db83640bef99a2cb33000d709a`, `ff53996a8074324818788391194003373ff7b4c0`; runtime callsite wiring and fail-closed correction are registered in 1146. No Gradle compile/test/CI has run for 1144–1146. Stage 1 #475 validates only HEAD `6e76a035`, not these commits. Dynamic `BaseSource.header` JS remains the next gap. PoC-3 nested AJAX remains independently gated and not approved.

## 24.16 Stage 3 follow-up: connect header scope and safe response metadata (2026-12-15)

- `java.connect(url)` dynamic BaseSource headers now run on the owning Rhino thread before transport dispatch. The evaluator uses a fresh `ScriptBindings` linked only to source jsLib/crypto shared scope and binds `java/source/sourceApi/baseUrl/cookie/cache`; it does not run `mainJs`, inherit caller rule locals, or re-enter the per-source Mutex. The evaluated map is passed into the production `SourceRequestFactory` AnalyzeUrl path. Explicit headerMapF override remains a separate request path.
- Non-cancellation connect setup/transport exceptions are converted to the pinned synthetic 200/OK `StrResponse(url, stackTrace)` shape; parent cancellation remains cancellation. This does not enable nested `java.ajax` URL-option `js/bodyJs`.
- `SourceHttpResponse` now retains final request method/headers and protocol. The Rhino raw facade exposes read-only response/request metadata; `errorBody()` exposes a text-only wrapper with `string/contentLength/contentType`. Raw byte/stream/socket/close APIs remain intentionally unavailable under the current host boundary. The JVM ABI manifest and response regression were updated.
- Run #485 (`49370271165`) completed with two App unit-test failures: the dynamic-header test used strict Java String identity, and the login-header test expected validation absent from pinned `BaseSource.putLoginHeader()`. Both test expectations were corrected. No post-fix Gradle/CI evidence yet.
- These changes do not satisfy or bypass PoC-3 gates. Gate #4 Android composition-root integration remains partial; all six §21.6 gates still require execution evidence. No `java.ajax` js/bodyJs production wiring is authorized by this entry. No workflow or production ajax composition root was changed.

## 24.17 java.connect full AnalyzeUrl path is separate from nested java.ajax PoC-3 (2026-12-15)

- Both production composition roots now route java.connect(url) through SourceHttpGateway, rather than constructing a raw SourceRequestFactory request. The callback executes on the owning Rhino thread with runBlocking tied to the active evaluation Job; SourceHttpClient transport remains suspend/IO-backed. URL/template/option/body script callbacks therefore return to the original Rhino thread/context without re-entering the source Mutex.
- The per-call LegadoEmbeddedScriptEvaluator creates a fresh ScriptBindings for each AnalyzeUrl script stage, linked only to the source nested jsLib/crypto shared scope. It binds java/source/sourceApi/cookie/cache, baseUrl, nullable key/page/result, and the connect AnalyzeUrl's empty ruleData shape (book=null, infoMap={}); it does not inherit caller lexical locals or execute mainJs.
- BaseSource dynamic header evaluation is lazy: SourceHttpGateway checks source.enabled first, then invokes evaluateSourceHeaders before @js/{{...}}/URL-option js. Header evaluation uses a separate fresh BaseSource scope with baseUrl=source.getKey(), no result/book/chapter, and falls back to empty source headers/default UA on non-cancellation errors.
- java.connect now reuses SourceHttpGateway's @js, {{...}}, URL-option js, request option parsing, bodyJs, request construction, and source limiter. The same SourceRequestRateLimiter instance is shared with the ordinary gateway in both composition roots.
- Explicit non-null headerMapF bypasses BaseSource.getHeaderMap(), saved login headers, and default User-Agent. URL-option headers still merge after headerMapF, matching pinned AnalyzeUrl.analyzeUrl() order; only headerMapF is used for proxy extraction. Added SourceRequestFactory/SourceHttpGateway tests for this distinction and for retaining URL-option js/bodyJs under the override.
- Added a runtime regression that verifies dynamic BaseSource headers, jsLib visibility, mainJs isolation, URL-option js/bodyJs, and the active Rhino Context/thread through connect. Added synthetic gateway-failure and null-body/raw-header response assertions.
- Important separation: this is the synchronous AnalyzeUrl path used by BaseSource java.connect. It does not install sourceAjaxHostCall or enable nested java.ajax URL-option js/bodyJs. java.ajax remains fail-closed under the existing six §21.6 gates and requires separate explicit authorization; do not treat this entry as passing any PoC-3 gate.
- Run #486 (Actions ID 49374669312, commit 0d04c411) was an early pre-final run: integration-contract tests, pinned Rhino dependency checks and Room KSP/schema export passed, then App Kotlin compilation failed on two errors in the initial connect-header patch. Both errors were fixed; the full gateway path and additional tests were added afterward. No post-fix compile/test evidence exists yet.
- Status: java.connect implementation added; regression sources authored; not compiled/executed. PoC-3 remains NOT APPROVED.



## Source identity key alignment (record 1363)

The pinned `BookSource.getKey()` returns `bookSourceUrl`. In the integration contract this identity is represented by `BookSource.id`; `baseUrl` is a separate request-resolution base and must not be substituted for it. Record 1363 changes `RhinoSourceLoginExtensions.getKey()` and both runtime bridge fallback source keys to `source.id`, aligning `putConcurrent()` and source-variable namespaces with the pinned source identity. This does not migrate the DTO to the real upstream `BookSource` class, does not close `BaseSource`/`JsExtensions` object identity, and has not been compiled or executed.


## Shared jsLib global-state identity (record 1364)

Pinned `BaseSource.getSharedGlobalStateKey()` derives the shared-global handle from `getKey()` (`BookSource.bookSourceUrl`). Record 1364 changes both the runtime handle and the cleanup hash from `source.baseUrl` to `source.id`, matching the current integration contract's source-identity field. This prevents distinct sources sharing a request base URL from sharing or clearing one another's jsLib globals. A runtime regression is authored but not executed; this remains a DTO-level compatibility bridge, not migration to the real upstream `BookSource` class.


## Shared jsLib global-state cleanup identity correction (record 1365)

Record 1365 completes record 1364: both the `SharedGlobalStateHandle` key and the `clearSourceState()` source hash now use `BookSource.id` (`bookSourceUrl` in the integration contract), not `baseUrl`. The isolation regression is located inside the actual `RhinoSourceScriptRuntimeTest` class. It remains authored but unexecuted.


## 24.18 — HttpHelper/Cronet migration boundary (1455)

Pinned sources: `app/src/main/java/io/legado/app/help/http/HttpHelper.kt` and `app/src/main/java/io/legado/app/lib/cronet/CronetHelper.kt` at `330e606c4d57e08adc056ff8ab7a4132c784da9`.

Current main already has two deliberately distinct HTTP paths:

- `OkHttpSourceRequestClient` is the source-request transport owner. It covers the pinned request defaults, TLS/redirect behavior, source CookieStore marker integration, proxy-scoped clients, retry handling, response decompression/charset decode, data URI handling and cancellable response consumption.
- `LegadoSharedJsLibHttpFetcher` is the remote jsLib fetcher. It intentionally uses `CookieJar.NO_COOKIES` and does not touch source CookieStore, while matching the global HttpHelper timeout/TLS/default-header/decompression behavior.
- App `CookieManager`, `SSLHelper`, `RequestMethod` and the pinned cookie persistence facade already exist.

Status reconciled with later source records:

- The current WebViewModel/BottomWebViewDialog response/body call sites now use the global `okHttpClient` / `getProxyClient` compatibility facade documented in §24.64. It delegates to the installed `SourceRequestClient` and exposes only the response/body APIs used in this repository; it does not create a second OkHttpClient or CookieStore.
- Cronet 152 loader adaptation, engine initialization, callback/upload-provider and direct/no-proxy interceptor integration are implemented in §24.20–24.24. Proxy-scoped clients deliberately bypass Cronet. Artifact acquisition/adaptation remains an explicit bootstrap, not a preBuild/CI side effect.
- Manga image progress is integrated through `SharedGlideUrlModelLoader` / `ProgressResponseBody`; the separate global `okHttpClientManga` helper facade and its exact upstream rate-limiter/interceptor behavior remain unported. There are no current repository call sites for that property.
- Keep `LegadoSharedJsLibHttpFetcher` separate and no-cookie by contract. Do not port upstream HttpHelper as a second client owner. The remaining gap is the unused manga-specific global facade, not global HTTP transport or Cronet integration.


## 24.19 — Shared HTTP callback-scoped stream consumption (1457)

- `SharedHttpHelperAdapter.consumeResponseStream` delegates to `SourceRequestClient.executeStreaming`, keeping the live InputStream inside the transport consumption callback. It returns metadata only and does not synthesize an OkHttp Response or replayable body.
- The stream is callback-scoped and must not escape or be retained. This is not the pinned `newCallResponseBody()` ownership contract: returning a caller-owned ResponseBody requires a call/response handle with explicit close/cancel ownership beyond the suspending adapter call.
- Added a JVM regression source for callback lifetime, streamed bytes, and metadata-only response; not executed. No Gradle, CI, APK, or server action.


## 24.20 — Request.Builder helpers migrated from pinned OkHttpUtils (1458)

- Migrated the pure request-construction helpers from pinned `OkHttpUtils.kt`: header append, GET query-map and encoded-query overloads, raw and map form POST, multipart POST, and nullable JSON POST. These helpers do not own or execute an HTTP client; execution remains in the shared `SourceRequestClient` transport.
- Multipart preserves the upstream map contract (`fileName`, `file`, optional `contentType`) and supports `File`, `ByteArray`, `String`, and GSON fallback values. The existing shared `io.legado.app.utils.GSON` is reused; no new Gson owner is introduced.
- JVM regression source covers query encoding, existing-query replacement, header append semantics, form bodies, JSON media type/body and multipart variants. Not executed.
- Still open: `ResponseBody.text()` BOM/charset handling and `decompressed()` ZIP wrapper; caller-owned live ResponseBody lifetime; full raw-byte/stream ABI; Cronet runtime artifact/loader/init; AnalyzeUrl. No Gradle, CI, APK or server action.


## 24.21 — ResponseBody text/BOM and ZIP decompression (1459)

- Migrated pinned `Utf8BomUtils` and `ResponseBody.text(encode)` with the upstream charset precedence: explicit encoding, HTTP content-type charset, then existing `EncodingDetect.getHtmlEncode`. UTF-8 BOM removal follows the pinned helper's exact byte-length boundary.
- Migrated ZIP response decompression for exact `application/zip` bodies. Non-ZIP bodies are returned unchanged; ZIP content exposes the first entry through a streaming `ResponseBody` wrapper with null content type and unknown length. Closing the wrapper source closes the underlying ZIP stream.
- Added JVM regression source for BOM, explicit/header charset and first-entry ZIP behavior; not executed. HTML charset fallback is wired but not independently executed.
- Remaining: caller-owned live ResponseBody lifetime/cancellation, complete raw byte/stream ABI, Cronet runtime artifact/loader/init and AnalyzeUrl. No Gradle, CI, APK or server action.


## 24.20 — Pinned Cronet 152 artifact acquisition (1464)

Pinned source: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`.

- Version properties are `CronetVersion=152.0.7977.54` and `CronetMainVersion=152.0.0.0`.
- The pinned artifact set is seven Java JARs (`cronet_api`, `cronet_impl_common_java`, `cronet_impl_native_java`, `cronet_impl_native_sentinel_java`, `cronet_impl_platform_java`, `cronet_shared_java`, `httpengine_native_provider_java`) and five native ABIs (`armeabi-v7a`, `arm64-v8a`, `riscv64`, `x86`, `x86_64`). `cronet_impl_util_java.jar` is intentionally omitted because it is merged into impl-common.
- Badcat now has an explicit `downloadCronet` Gradle task and the pinned upstream `cronet.json` ABI MD5 manifest. The task validates non-empty artifacts and regenerates the manifest. It is not wired to `preBuild`, does not change CI workflows, and has not been executed.
- This closes artifact versioning/acquisition source only. Cronet 152 dynamic library load-site adaptation, Loader, engine initialization, callbacks, upload providers, interceptor, cookie behavior and integration with the existing shared per-proxy OkHttp transport are still missing. Do not claim Cronet runtime support until those pieces and AnalyzeUrl call sites are connected and regression-tested.


## 24.21 — Cronet AppConfig host settings (1465)

- Pinned `AppConfig.isCronet` reads the default preference key `PreferKey.cronet` (default false). `customHosts` is the JSON string preference `PreferKey.customHosts`; `hostMap` parses the upstream String-or-List value shape with the existing pinned GSON adapter.
- Badcat now exposes these values through its fixed-package `AppConfig` facade and reads them on demand, avoiding a stale cache when preferences change. Android regression source covers switch persistence, both host-map shapes and immediate changes; it has not been executed.
- This closes only the host settings dependency. Cronet 152 artifacts are provisioned by an explicit task but not downloaded. Loader/dynamic JAR adaptation, engine initialization, callback and upload-provider implementations, interceptor placement, cookie persistence on Cronet responses, proxy behavior and AnalyzeUrl call-site integration remain open.


## 24.22 — Cronet 152 dynamic native-loader adaptation (1466)

- Pinned source: `app/cronet-loader.gradle` and `CronetLoader.kt` at `330e606c4d57e08adc056ff8ab7a4132c784da9`.
- The app now verifies the official `cronet_impl_native_java.jar` SHA-256 (`63e84592871f3d6e0509887c6d756a9c773385ef87e287f02ebc2a9314d6ffc8`) before ASM adaptation. Only the two Cronet-specific `loadLibrary` call sites are redirected to `CronetLoader`; the AOSP branch and native/JNI implementation remain unchanged, and the loaded flag is set only after the redirected load path returns.
- Gradle includes the six unmodified JARs and the adapted native JAR; BuildConfig exposes both pinned Cronet versions; release shrinker rules preserve reflective providers and JNI methods. `adaptCronetLoader` depends on the explicit `downloadCronet` bootstrap and is not attached directly to preBuild/CI.
- Source review only; no artifact download or Gradle/test execution. This does not close engine initialization, callbacks, upload providers, interceptor/cookie/proxy integration or AnalyzeUrl. Do not report Cronet runtime as functional yet.


## 24.23 — Cronet BuildConfig literal correction (1467)

- Static review of the new Kotlin DSL wiring found the Cronet version fields were escaped twice. Corrected both values to standard quoted Java string literals so generated `BuildConfig.Cronet_Version` and `Cronet_Main_Version` constants contain the pinned version strings.
- No Gradle configuration or compilation was run; this correction is source-reviewed only. Cronet runtime remains unverified.


## 24.24 — Cronet 152 runtime and shared transport integration (1468)

- Migrated pinned `CronetHelper.kt`, `AbsCallBack.kt`, `NewCallBack.kt`, `OldCallback.kt`, `CallbackResult.kt`, `CallbackStep.kt`, `BodyUploadProvider.kt`, `LargeBodyUploadProvider.kt`, `CronetUnavailableException.kt` and `CronetInterceptor.kt`.
- The Cronet engine uses the existing app context, pinned custom-host preference map and the shared source client's Dispatcher executor. The integration-contract module exposes only the interceptor-provider seam and request tags; the app supplies Cronet. No second HTTP client is created.
- Cronet is installed only on the direct/no-proxy source client. Proxy-scoped clients remain on their own OkHttp proxy path. Requests with explicit `dnsIp` or `connectTimeoutMillis` bypass Cronet because those per-request settings cannot be honored by the current Cronet adapter; explicit call/read timeout and redirect policy are passed through the request/callback contract.
- Cronet request cookies merge source-key, explicit and domain CookieStore values using the existing `LegadoCookieStoreJar`. Redirects re-read the same jar; response cookies are persisted only when the request's existing CookieJar marker is set.
- Added provider contract tests for shared executor/jar identity, interceptor ordering and proxy bypass. Static source review only; no test execution, artifact download or Gradle run. AnalyzeUrl call-site closure and runtime validation remain open.


## 24.25 — AnalyzeUrl app call-site adapter (1469)

- Added `app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt` under the fixed upstream package. It binds the real app `BaseSource`/Book/BookChapter context and evaluates the pinned URL script order: `@js` / `<js>`, AnalyzeUrl-mode `{{...}}`, URL options and URL-option `js` before request encoding.
- The adapter uses the shared `SourceRequestFactory` and `SharedHttpHelperAdapter`; the app composition root installs the already-owned `SourceLoginSessionRequestClient` and shared limiter. Existing `JsExtensions.kt` calls no longer point at a missing AnalyzeUrl source file. No second OkHttp client is introduced.
- Implemented current call-site methods for text response, binary `type`, live Response and live InputStream. WebView requests fail closed; multipart upload remains explicitly unsupported pending the shared multipart RequestBody contract.
- Regression source covers static URL options, shared client dispatch, query encoding and skipRateLimit. Static review only; no compilation or test execution. Remaining pinned ABI: nested UrlOption public class, mutable headerMap behavior, Glide/media helper parity, multipart, WebView/webJs and full error/timing semantics.


## 24.26 — AnalyzeUrl UrlOption and network option helper ABI (1470)

- Added the fixed-package nested `AnalyzeUrl.UrlOption` public type with pinned fields/accessors and `AnalyzeUrl.paramPattern`. The option DTO preserves the upstream Gson map/body shapes and dnsIp/resolveIp alias.
- Migrated the pinned `AnalyzeUrlNetworkOptions.kt` pure helpers: request timeout and boolean coercion, IPv4/IPv6 literal parsing, scoped DNS mapping, proxy/dnsIp incompatibility, redirect-before-WebView decision and derived call timeout. The active Badcat request path continues to route through SourceRequestFactory/SourceRequestClient, not a second client owner.
- Regression source covers timeout, redirect, dnsIp and body coercion. Not executed. Mutable headerMap, multipart, Glide/media and WebView/webJs integration remain open.


## 24.27 — AnalyzeUrl mutable headers and CookieStore handoff (1471)

- The fixed-package adapter now treats `headerMap` as the live JS-facing map: changed/added/removed entries are replayed into SourceRequestFactory before dispatch. The original source-level lowercase `proxy` remains transport metadata; URL-option or script-added `proxy` remains an ordinary request header, matching upstream's separate proxy property.
- Each request merges the app CookieStore value with the current explicit Cookie header and sets/removes the CookieJar marker from the source's `enabledCookieJar` flag. The facade is the same app-owned persistent/session CookieStore used by the existing source transport.
- Added mutable-header regression source and fake CookieStore installation/reset in shared transport tests. Not executed. Glide headers/media, multipart and WebView/webJs remain open.


### 24.8 Nested java.ajax URL-js return-value parity (2026-12-21; source + regressions added)

- Pinned `AnalyzeUrl` applies `evalJS(jsStr, url)?.toString()?.let { url = it }`: a null result leaves the original URL unchanged; non-null values are converted and used without an adapter-level trim or blank-string rejection.
- `LegadoJavaAjaxRequestAdapter.prepare()` previously trimmed the callback result and raised a synthetic `INVALID_SOURCE` for blank text. This changed upstream semantics before the shared request builder saw the URL.
- Updated the callback contract to allow null and only replace `url/urlForScript` for non-null results. Empty/invalid values now continue to the normal URL/request-construction boundary. Added regressions for null preservation and exact non-trimmed URL result propagation.
- Source and regression files only; tests/compile NOT RUN. This does not wire the adapter into production `sourceAjaxHostCall`, pass the six PoC-3 gates, or approve nested AJAX/WebView activation.


### 24.9 Runtime-level nested java.ajax adapter seam regression (2026-12-21; test source added)

- Added a single app-runtime regression that composes the real `RhinoSourceScriptRuntime` host callback with `LegadoJavaAjaxRequestAdapter` and a fake request client.
- The fixture asserts URL-js → transport → bodyJs ordering; both script stages execute on the original Rhino caller thread with the same active `Context`; source-global mutations persist between stages; outer lexical/result bindings remain intact; and the source evaluation lock is requested exactly once.
- This exercises the injected host seam only. Production composition roots still do not pass `sourceAjaxHostCall`; no production nested AJAX/WebView activation is authorized before the complete six-gate set passes. Test/compile NOT RUN.

### 24.10 Nested java.ajax per-source rate-limit admission parity (2026-12-21; source + regressions added)

- Pinned upstream AnalyzeRule.ajax() constructs AnalyzeUrl and calls getStrResponse(). getStrResponseAwait() acquires the source ConcurrentRateLimiter for ordinary text requests; binary type requests acquire through getResponseAwait(), except a matching Base64 type Data URI which returns before that boundary.
- The app LegadoJavaAjaxRequestAdapter.executeTransport() previously called SourceRequestClient.execute() directly, bypassing source admission for every java.ajax request. This affected both production composition roots because both use this adapter.
- Injected the existing shared SourceRequestRateLimiter into the adapter from BadcatSourceHttpGatewayFactory and BadcatReadingEngineFactory. The prepared request retains the source concurrentRate; transport acquires once after request construction and before client execution. A matching Base64 binary type Data URI preserves the pinned bypass; other binary type requests remain limited.
- Added adapter regressions for one admission before transport, Base64 type Data URI bypass, and non-Base64 binary type admission. Request construction failures remain before admission; transport/status/bodyJs failures occur after the single admission.
- This closes the per-request admission gap only. It does not implement batch reservation, ajaxAll skipRateLimit, the blocking path, or production nested-Rhino activation. sourceAjaxHostCall remains unwired until all PoC-3 gates pass. Tests/compile NOT RUN; no CI/workflow/APK/server/device/original-app/data action.

### 24.30 Rule WebView asynchronous bridge lifecycle correction (2026-12-21; record 288; source + regression added)

- The actual `AnalyzeRule` path constructs `BackstageWebView(isRule=true)`; that host creates `WebJsExtensions(activity=null, navigationContext=block.context)`. The bridge's `request()` previously returned immediately whenever `activityRef.get()` was null, before dispatching any of the injected Promise-backed methods. Thus rule-WebView calls such as `run/ajaxAwait/connectAwait/getAwait/headAwait/postAwait/webViewAwait/webViewGetSourceAwait` never produced a result and eventually timed out.
- The bridge now chooses the active navigation Job first, falling back to an Activity lifecycleScope only for ordinary Activity-owned hosts. It executes requests on IO, rethrows cancellation, stores success/error results, and posts the JS callback through `WebView.post`; a cancelled owner or replaced view suppresses stale callbacks.
- Updated `WebJsExtensionsContractTest` to lock the Activity-null path, navigation-context propagation, cancellation preservation, UI-thread callback dispatch and BackstageWebView wiring.
- This fixes the existing rule-WebView asynchronous bridge lifecycle only. It does not enable nested `java.ajax` URL-option js/bodyJs or mark any PoC-3 gate passed. Tests/compile NOT RUN; no CI, workflow, APK, server or original-app/data action.

### 24.31 Activity-owned image verification host (2026-12-21; record 290; source + regression added)

- `SourceVerificationHelp.waitForVerification(useBrowser=false)` already registers an attempt key, waits on that attempt and cleans it up; `VerificationCodeActivity`/`VerificationCodeDialog` already accept the key and publish the entered result. The missing production link was that no Activity ever installed `SourceVerificationUiHostRegistry`, so the existing captcha UI could not be launched through the migrated API.
- `BaseActivity` now installs an Activity-owned host in `onResume` and clears that exact host in `onPause`. The host dispatches to the main thread, launches the existing `VerificationCodeActivity` with image URL, source identity/type and attempt key, waits for dispatch completion, and propagates launch errors.
- Browser verification remains explicitly unsupported and fail-closed; this change does not claim `startBrowser`, `startBrowserAwait` or `BottomWebViewDialog` parity.
- Added source-contract and registry lifecycle regression coverage. Tests/compile NOT RUN; no CI, workflow, APK, server or original-app/data action.


## 24.30 Source verification browser Activity integration

- The source-verification host now launches the pinned `WebViewActivity` on the Activity UI thread and forwards source origin/name/type, URL/title, HTML preload, save-result flag, refetch policy, and verification attempt key.
- `WebViewActivity` owns the attempt attachment/finish callback; `WebViewModel` returns either refetched HTML or current WebView DOM through `SourceVerificationHelp.setResult`. Manifest registration is explicit.
- This is the source-verification browser path only. The independent `BottomWebViewDialog` and generic rule `webView()` UI remain separate.


## 24.31 Generic BottomWebViewDialog UI owner restored

- `JsExtensions.showBrowser()` and `SourceLoginJsExtensions` now resolve to the migrated pinned `BottomWebViewDialog` implementation; the existing `dialog_web_view.xml` is reused.
- The dialog owns its pooled WebView lifecycle and browser callbacks. `ThemeOverlay.Legado.BottomWebViewDialog` is restored. Unit contract coverage includes dialog lifecycle and `BrowserDialogRequest` identity.
- This is separate from the source-verification `WebViewActivity` integration in §24.30.


## 24.32 Rhino Java browser/captcha host capability wiring

- Source-aware overloads now carry source key, retained source JSON and navigation coroutine context from `RhinoSafeSourceJavaExtensions` into the production host.
- `startBrowser` uses the source-verification Activity; `startBrowserAwait` returns the saved response or performs the pinned AnalyzeUrl refetch path; `getVerificationCode` uses the captcha Activity; `showBrowser` uses the restored `BottomWebViewDialog`.
- Read-book and theme config string/map projections now use the actual Legado config models. The video-player host remains explicitly unavailable until its player UI/service owner is migrated.

### 24.33 Production nested java.ajax script stages (2026-12-21; record 295; source + regression added)

- The previously dormant RhinoSourceScriptRuntime.sourceAjaxHostCall seam is now wired by BadcatSourceHttpGatewayFactory. The adapter first expands AnalyzeUrl-mode embedded {{...}} expressions through the current evaluation's nested Rhino callback, then resolves URL options and executes URL-js → one rate-limited HTTP transport → bodyJs in upstream order.
- Nested evaluation uses the same source/shared scope and current baseUrl/key/page bindings; it does not re-enter the per-source evaluation mutex. The transport alone crosses the suspend bridge, preserving cancellation and the existing source request limiter.
- Factory regression exercises a real @js:java.ajax(...) outer rule containing a nested embedded URL expression, URL-option js rewrite and bodyJs response rewrite, then verifies the outer request URL. Direct adapter calls without the approved host callback still fail closed.
- HTTP non-2xx behavior is aligned with pinned AnalyzeUrl: the response body remains a StrResponse result rather than being converted to a transport exception. Tests/compile NOT RUN; PoC-3 remains NOT APPROVED until authorized first-layer validation.

### 24.35 Actual BaseSource.ajax host seam and dual-root parity (record 297; source + regression added, not run)

- `JsExtensions.ajax()` now checks only the internal `SourceNestedAjaxHost` capability on its current `BaseSource` before constructing the existing gated `AnalyzeUrl`. The request-context-bound `SourceNavigationBoundBaseSource` receives that capability only when the runtime was explicitly constructed with `sourceAjaxHostCall`; a null callback preserves the existing AnalyzeUrl fail-closed behavior.
- `RhinoSourceScriptRuntime` installs the callback on the exact pinned BaseSource view used by ordinary and pure-JS source bindings. URL/body nested evaluation reuses `evaluateAnalyzeUrlNested` and the active Rhino Context/thread; only the suspend request block crosses `RhinoSyncHttpBridge`. The existing runtime regression now enters through the real `java.ajax(url, callTimeout)` method, rather than calling the seam directly.
- The explicit call timeout is forwarded through the callback and `LegadoJavaAjaxRequestAdapter.prepare()` to `SourceRequestFactory.create()`. Adapter regression locks the resulting `SourceHttpRequest.callTimeoutMillis`.
- This closes the missing application call-site connection for the optional seam, not PoC-3 approval. Both production composition roots still leave `sourceAjaxHostCall` unset; no production nested AJAX feature is enabled. All six deterministic gates remain NOT VERIFIED until authorized execution evidence exists.
- Source + regression only; NOT RUN. No workflow, CI, APK, server, device, live-source or original-app/data action.

### 24.34 Source-aware Media3 video UI owner (record 296; source + regression added, not run)

- `SourceHelp.openVideoPlayer()` now builds a source-aware immutable launch request from dynamic/login headers and the CookieStore cookie for the media URL. `SourceNavigationBoundBaseSource` executes the call inside the retained navigation context.
- The new `SourceVideoPlayerActivity` uses the existing `ExoPlayerHelper.createHttpExoPlayer()` and `createMediaItem()`; Media3 UI is added at the same pinned 1.10.1 version. `SharedTransportHttpDataSource` remains the only network transport. The player releases on Activity destruction; float mode enters Android PiP.
- `RhinoSafeSourceJavaExtensions` now calls a source-aware host overload. The production host materializes the retained source JSON with identity validation and reuses `SourceHelp` rather than using a second source/catalog owner.
- This closes the single-URL playback UI/transport entry only. Pinned `VideoPlayService` overlay, playlist/episode selection, progress persistence, media notification/MediaSession and GSY player effects remain open. Tests/build not run; no CI/APK/server/device action.

### 24.36 Video playlist, progress and media session (record 298; source + regression coverage, not run)

- `ExoPlayerHelper.getMediaSource(context, url, headers)` now applies the same source header payload to every URL in a JSON playlist; `SourceVideoPlayerActivity` uses that playlist when present and falls back to the single-URL MediaItem path otherwise.
- Activity progress is isolated by a SHA-256 key over source identity and URL; it persists media-window index and position and clears at end-of-playback. `MediaSessionCompat` exposes playback state/metadata and play/pause/seek/skip callbacks.
- The app still uses one `ExoPlayerHelper`/`SharedTransportHttpDataSource`/`SourceRequestClient` stack. PiP remains the float adaptation. Upstream foreground overlay service, notification, full episode/rule resolution and GSY gesture/effect surface remain outstanding. Tests/build not run.

### 24.37 Video playlist header resolver (record 299; source + regression added, not run)

- `ExoPlayerHelper.getMediaSource()` previously built a raw `DefaultDataSource.Factory`, bypassing the `ResolvingDataSource` that strips the `🚧` URL/header payload. The playlist's source headers were therefore not applied even though each `MediaItem` used `createMediaItem()`.
- The playlist now uses the same `resolvingDataSourceFactory(applicationContext)` as the regular player stack, so every playlist item is decoded, cached and transported through the shared `SourceRequestClient` with its source headers intact.
- Added a source contract regression tying the playlist method to the resolver and header-bearing MediaItem; existing `resolveDataSpec` tests cover the payload decode. Tests/build not run.

### 24.38 Correction: nested java.ajax remains opt-in until PoC-3 gates pass (record 300)

- Records 295/297 added the actual BaseSource.ajax call-site capability and shared nested host callback. Earlier wording that implied production factories were enabled is superseded: both BadcatSourceHttpGatewayFactory and BadcatReadingEngineFactory now deliberately leave sourceAjaxHostCall unset by default. The actual BaseSource callback is attached only when a test/explicit opt-in runtime supplies it.
- The gateway integration regression explicitly constructs an opt-in RhinoSourceScriptRuntime to exercise nested URL-js/bodyJs and timeout. A separate default-factory regression asserts nested URL-js/bodyJs fail closed before any transport request. This preserves the project gate: no production activation until all six deterministic PoC-3 gates are run and pass under authorized validation.
- Both production roots now construct their adapter through createLegadoJavaAjaxRequestAdapter; the source contract regression asserts this shared policy seam and that neither root enables the callback. An app parity regression is added separately with record 301.
- Source/test/doc changes only; no Gradle/JUnit/CI/APK/device/server validation has run.

### 24.39 Dual-root request adapter parity (record 301; source + regression added, not run)

- Both production composition roots create the Java AJAX adapter through the same createLegadoJavaAjaxRequestAdapter factory while retaining their intended raw vs login-session-wrapped SourceRequestClient. This keeps request construction independent of transport wrapper and shares the same request-rate limiter.
- SourceRequestPolicyCompositionParityTest compares the resulting SourceHttpRequest for the same source/options/callTimeout and locks method, body, headers, timeout, redirects and retries. The composition-root contract test also verifies both roots use the helper.
- Production sourceAjaxHostCall remains unset until all six PoC-3 gates pass. No tests/build/CI/device validation has run.

### 24.40 Verification UI lifecycle host and cookie/result closure (record 302; source + regressions added, not run)

- BadcatApplication now registers SourceVerificationUiHostLifecycle. The registry installs an ActivitySourceVerificationUiHost only while an Activity is resumed and clears only the same host instance, avoiding stale Activity teardown clearing a replacement.
- SourceVerificationActivity provides actual WebView browser/image UI, dynamic/login header forwarding, CookieStore→WebView cookie injection, WebView→CookieStore cookie synchronization, preload JS/config, and submit/cancel result UI. The UI host is installed only while a foreground Activity exists; absent host remains fail-closed.
- cancelVerificationAttempt now publishes an empty cancellation result and unparks the waiting thread before closing the UI; the waiter exits through its existing empty-result error path and finally removes the attempt. This avoids orphaned verification waiters.
- Added registry replacement/clear and cancel-unpark tests. Not run; no APK/CI/device/live-source verification.

### 24.41 java.ajax webJs fail-closed and network-option parity (record 303; source + regressions added, not run)

- LegadoUrlResolver carries dnsIp/resolveIp aliases and type into LegadoResolvedUrl; SourceRequestFactory already maps them to SourceHttpRequest and the shared transport. LegadoJavaAjaxRequestAdapter uses that factory, so these options are supported by the real adapter path (IPv4-mapped IPv6 dnsIp acceptance remains explicitly deferred by the exclusions register).
- Adapter now explicitly rejects webJs when webView is absent or a binary type takes precedence. Record 304 adds a real opt-in BackstageWebView path for webView + webJs; production remains gated.
- Added regressions for webJs no-network fail-closed, dnsIp/resolveIp request propagation, and binary type HEAD→GET normalization. Tests/build not run.


### 24.42 Prevent Application lifecycle from replacing the pinned verification host (record 304; source + regression added, not run)

- BaseActivity already installs the complete ActivitySourceVerificationUiHost in onResume and clears that exact host in onPause. Application.ActivityLifecycleCallbacks are dispatched after Activity.onResume; record 302 therefore installed a second host over the BaseActivity host. The duplicate SourceVerificationActivity was also a second, behaviorally incomplete browser/captcha path.
- The Application callback now skips BaseActivity instances and only supplements non-BaseActivity AppCompatActivity instances using the same ActivitySourceVerificationUiHost implementation. Existing BaseActivity ownership and source/attempt/result forwarding remain authoritative. The duplicate SourceVerificationActivity and Manifest entry are removed.
- Added a regression source asserting the skip rule, shared host implementation, and removal of the duplicate Activity. Tests/compile/API 28/35/real verification-source E2E NOT RUN. No CI/workflow/APK/server/device/original-app/data action.
 

### 24.42 opt-in java.ajax BackstageWebView host (record 304; source + regressions added, not run)

- SourceRequestFactory now requires an explicit allowWebView host flag before constructing a text WebView request. Normal adapter execution keeps the default flag off and fails closed; the opt-in nested host bridge explicitly enables it.
- SourceNestedAjaxRequest now passes the actual source-bound BaseSource wrapper to SourceAjaxHostCall. The callback resolves dynamic source headers under the retained navigation context, acquires the same source rate limiter, and routes text webView requests through pinned BackstageWebView/WebViewPool with URL, headerMap, tag, webJs, delay and timeout. Binary type requests continue through SourceRequestClient because pinned AnalyzeUrl returns bytes before its WebView branch.
- webJs without webView (or with a binary type that bypasses WebView) remains fail-closed. The normal production composition roots still do not install sourceAjaxHostCall until all six PoC-3 gates pass.
- Added SourceRequestFactory host-allowance, adapter WebView metadata and BaseSource identity/context bridge regressions. Not run; no Gradle/JUnit/CI/APK/device/live-source validation.


### 24.43 SourceHelp RSS service callback closure (record 305; source + regressions added, not run)

- Pinned SourceHelp supports both BookSource and RssSource lookup/mutation. Current main had already migrated BookSource through FileBookSourceCatalog but still threw UnsupportedOperationException for every RSS read/write path, despite the existing single Room owner exposing RssSourceDao and RssArticleDao.
- SourceHelp now resolves untyped keys as BookSource first then RSS; typed lookup dispatches directly by SourceType. RSS insert uses the same 18+ filter and the existing DAO; enable updates the existing DAO. Delete removes source and all origin articles in one Room transaction, then clears the RssSource-keyed shared JS scope and source-variable cache. Synchronous DAO access runs on Dispatchers.IO.
- Added executable unit coverage for deduplication, transactional source/article removal, invalidation after transaction failure, and empty-input no-op, plus a SourceHelp-to-existing-DAO call-site contract. Tests/compile/API 28/35/real RSS source E2E NOT RUN. No CI/workflow/APK/server/device/original-app/data action.


### 24.44 RSS helper/test scope and lifecycle reference correction (record 306; source + regression corrected, not run)

- The RSS deletion helper is an internal SourceHelp object member; its executable unit tests now call it through SourceHelp rather than as a top-level function. The CacheManager invalidation callback uses an explicit lambda to avoid callable-reference ambiguity.
- SourceVerificationUiHostLifecycle no longer imports unused Intent or claims the removed SourceVerificationActivity owns WebView/result UI; its regression asserts that the obsolete Activity reference is absent.
- Source changes and regressions only. Tests/compile/API 28/35/RSS E2E NOT RUN. No CI/workflow/APK/server/device/original-app/data action.

### 24.45 Source-bound Java batch AJAX dispatch and lifecycle retention (2026-12-21; record 307; source + regression added, not run)

- The runtime created `SourceNestedAjaxBatchRequest` and attached it to the source-bound BaseSource, but the actual `RhinoSafeSourceJavaExtensions.ajaxAll/ajaxTestAll` Java helper methods continued using their simplified direct HTTP callbacks. That bypassed the opt-in AnalyzeUrl nested host path and its URL-option js/bodyJs, test-mode, timeout and skipRateLimit semantics.
- The Java helper now checks the current pinned source for an installed `SourceNestedAjaxHost` batch capability and dispatches through it when present. The uninstalled-host fallback remains unchanged, so production stays fail-closed while `sourceAjaxHostCall` is null.
- `RhinoSourceLoginExtensions` retains runtime Jsoup/single/batch callbacks and rebuilds the active pinned source binding with those callbacks after navigation-context and raw-JSON model updates. `getPinnedSourceForRuntime` now publishes the same wrapper returned to the runtime, so `java.getSource()` and the active Rhino source share the source-bound host.
- Batch URL/body JS stages are marshalled to the synchronous Java helper's owning Rhino thread and active Context; HTTP transport remains concurrent on IO workers. The inherited source navigation context is retained except for its dispatcher, preventing runBlocking from moving the Rhino owner loop to another thread.
- Added an integration regression for java.ajaxAll/ajaxTestAll dispatch, source identity, order, skipRateLimit, test timeout and host retention after context/model refresh, plus a runtime regression for same-thread/Context JS stages and concurrent transport. Local Gradle/JUnit/compile/PoC-3 gate execution was not run. No production gate was opened.
- CI 事故说明：早期分文件 Contents 提交意外触发了 13 个 push workflow runs（9 个 Legado Stage 1、4 个 Android debug）；其中 3 个 completed failure（`50687480269`、`50687628395`、`50687749383`），10 个 completed cancelled。未手动取消这些 runs；未检查失败日志，也不将它们视为授权验证或通过证据。后续带 `[skip ci]` 的原子提交未触发 workflow。


### 24.46 BookSource catalog deletion reaches the runtime invalidation owner (2026-12-21; record 314; source + regression added, not run)

- Record 312 connected `SourceHelp.deleteBookSourceKeys` to `RhinoSourceRuntimeRegistry`, but the actual `SourceCatalogActivity` delete button still called `FileBookSourceCatalog.remove(source.id)` directly. That bypassed SourceConfig, shared JS global, live Rhino bridge/cache/login-session and AppCacheManager invalidation.
- The catalog UI now dispatches deletion to IO and calls `SourceHelp.deleteBookSource(source.id)`, so the actual user action follows the same Room + source-state cleanup path as the upstream source-management API. The single-source helper returns whether a row was actually removed; a missing row is a no-op and does not clear unrelated state.
- The confirmation text now states that the upstream domain-global CookieStore bucket is retained, rather than implying that deleting one source clears shared cookies. Bookmarks/favorites and reading progress remain outside this deletion path.
- Added a contract regression for Activity → SourceHelp → runtime registry and the missing-source no-op. Tests/compile/CI NOT RUN.


### 24.47 Durable source login cleanup without a live Rhino runtime (2026-12-21; record 315; source + regression updated, not run)

- The runtime registry only visits currently live `RhinoSourceScriptRuntime` instances. A persisted SharedPreferences login header/info record can outlive the runtime that wrote it, so deleting a source must not rely on a live runtime existing to clear durable credentials.
- `SourceHelp.deleteBookSourceKeys` now clears `SharedPreferencesSourceLoginSessionStore` directly for each successfully removed source key, then continues invalidating every live runtime. This covers durable and in-memory state independently and idempotently.
- The deletion contract regression now checks both the direct durable-store clear and the per-runtime store clear. Tests/compile/CI NOT RUN.


### 24.48 Durable source JS key/value cleanup without a live Rhino runtime (2026-12-21; record 316; source + regression updated, not run)

- `SharedPreferencesSourceScriptKeyValueStore` persists `java.getString/putString` values in a sourceId-partitioned preference file. The weak runtime registry cannot clear this durable data when no runtime instance is alive.
- `SourceHelp.deleteBookSourceKeys` now directly clears the sourceId partition through `SharedPreferencesSourceScriptKeyValueStore(appCtx)`, independently of subsequent live-runtime cleanup. Shared ACache and app external-cache files are deliberately not globally cleared because they are not source-owned stores.
- The deletion contract regression locks the direct durable key/value clear alongside durable login and live-runtime invalidation. Tests/compile/CI NOT RUN.


### 24.49 Nested AnalyzeUrl helper-object binding correction (2026-12-21; record 318; source + regression added, not run)

- Pinned `AnalyzeUrl.evalJS` binds `java` to its own `JsExtensions` helper object and binds `source` separately to the current `BaseSource`. The opt-in nested evaluator previously copied the root rule's `activeJavaBinding` into child scopes; for ordinary sources this was the BaseSource proxy, and for pure-JS sources it was JsSourceEngine. Neither is the nested AnalyzeUrl helper surface, so nested URL-option scripts could not call helper methods such as `java.getString(rule, content)`, `getElements` or `setContent`.
- Nested AnalyzeUrl child scopes now bind `java` to the current runtime's `RhinoSafeSourceJavaExtensions` facade, while `source/sourceApi` remain the same source-bound pinned BaseSource. Root-scope java identity is unchanged.
- Extended `RhinoSourceScriptRuntimeTest.nestedAjaxEvaluationUsesCurrentRhinoContextWithoutReacquiringSourceMutex` to call `java.getString(rule, content)` inside the nested evaluation while retaining assertions for source identity, same Context/thread, caller lexical isolation and one source-lock request.
- This closes the missing helper-object binding edge only. It does not claim full AnalyzeUrl request-local `get/put` semantics or pass any PoC-3 gate. Both production composition roots still leave `sourceAjaxHostCall` unset. Tests/compile/CI NOT RUN; no workflow/APK/server/device/live-source/original-app/data action.


## 24.50 Nested AnalyzeUrl default bindings, recursive helper dispatch and request-local get/put (2026-12-21; record 319; source + regressions added, not run)

- Pinned `AnalyzeUrl.evalJS` receives constructor-owned values for `page`, `key`, `speakText`, `speakSpeed`, `book`, `source`, `result`, `extraParams` and `infoMap`. For the source-owned `JsExtensions.ajax/connect` calls represented by this runtime, `speakText`, `speakSpeed`, `book` and `infoMap` are null; `key/page` are only the values explicitly supplied by the AnalyzeUrl evaluator. It does not inject `sourceUrl`, `sourceId`, `sourceName` or the Badcat-only `sourceApi` alias.
- Static review found the child scope still copied `speakText/speakSpeed` from the caller, supplied an empty map instead of null for `infoMap`, and added source identity aliases. The `RhinoSafeSourceJavaExtensions.ajaxRequest` fallback also maintained a second child-scope builder that copied arbitrary caller binding keys, so recursive `java.ajax` could diverge from the primary host path.
- `evaluateAnalyzeUrlNested` now binds the pinned defaults explicitly, omits caller/source-only extras, and runs through `withNestedAnalyzeUrlBinding`. Both the source-bound `SourceNestedAjaxHost` path and the helper-facade recursive `ajaxRequest` path reuse one typed nested evaluator, eliminating the duplicate scope builder.
- Pinned `AnalyzeUrl.get/put` are request-local: with no `extraParams`, `ruleData` or `chapter`, `get` returns an empty string and `put` returns its value without writing source variables. The helper facade now scopes this behavior with a reentrant thread-local depth guard; outside nested AnalyzeUrl evaluation, its existing source-variable get/put behavior is unchanged. Added runtime regressions for recursive nested AJAX, default bindings and request-local get/put.
- Corrected all `SourceAjaxHostCall` test lambdas to the current nine-parameter callback ABI. The added tests and corrected sources are not compiled or executed.
- Production composition roots still leave `sourceAjaxHostCall` unset. No PoC-3 gate is passed; the Java binding is still a source-aware helper facade, not proof of full request-local AnalyzeUrl object/API parity. No Gradle/JUnit/compile/CI/APK/device/server/live-source/original-app/data action.


## 24.51 Nested AnalyzeUrl script-stage baseUrl parity (2026-12-21; record 320; source + regressions added, not run)

- Pinned `AnalyzeUrl.analyzeUrl()` resolves the initial URL, updates the instance `baseUrl` from that URL, and only then evaluates URL-option `js`. The later `bodyJs` evaluation uses the same updated instance baseUrl. Embedded URL templates are evaluated earlier during `replaceKeyPageJs()` and therefore retain the constructor/original baseUrl.
- The local resolver already returns `LegadoResolvedUrl.baseUrl`, but `LegadoJavaAjaxRequestAdapter` previously dropped it when invoking the nested evaluator. Runtime nested scripts consequently fell back to `currentRuleBaseUrl`, which is wrong for an absolute cross-origin URL.
- The adapter now supplies the resolved baseUrl to URL-js and bodyJs; the prepared request retains it across transport. The nested evaluator callback carries an optional baseUrl, including recursive Java helper calls and batch worker-to-owner-thread script dispatch. Embedded URL-template callbacks explicitly use the original host baseUrl.
- Added adapter-level assertions and updated the runtime/adapter integration callback contracts.
- Source and regression files only. Tests/compile NOT RUN. Production composition roots remain unwired, all six PoC-3 gates remain NOT VERIFIED, and no production nested AJAX/WebView activation is approved.


## 24.52 Recursive nested AnalyzeUrl java.ajax baseUrl inheritance — superseded by §24.54 (record 321)

- Pinned `AnalyzeUrl.evalJS` binds `java` to the active AnalyzeUrl instance. After the initial URL is resolved, that instance's `baseUrl` changes to the resolved URL origin before URL-option JavaScript runs. A subsequent `java.ajax(relativeUrl)` therefore creates its nested request using the active AnalyzeUrl baseUrl, not the outer book-source rule baseUrl.
- Static review found the helper facade's recursive `ajaxRequest` callback always passed the outer mutable `currentRuleBaseUrl` to `sourceAjaxHostCall` (and to its fallback transport), even while executing inside a nested AnalyzeUrl child scope. This broke cross-origin recursive relative requests.
- `RhinoSafeSourceJavaExtensions` now scopes the active nested AnalyzeUrl baseUrl alongside its request-local get/put depth, restores the previous value reentrantly, and exposes the active value to the helper callback. The callback uses it for both nested host dispatch and fallback transport; outside nested evaluation it keeps the outer rule baseUrl.
- Extended the recursive nested AJAX runtime fixture to assert that a nested evaluator switched to `https://cdn.example/books/` dispatches `java.ajax('/inner')` with that same baseUrl.
- Source and regression only. Tests/compile NOT RUN. Production composition roots remain unwired, all six PoC-3 gates remain NOT VERIFIED, and no production nested AJAX/WebView activation is approved. No CI/APK/server/device/live-source/original-app/data action.


## 24.53 Recursive nested AnalyzeUrl java.ajax timeout overload uses the same host dispatch (record 322; baseUrl semantics corrected by §24.54)

- Record 321 corrected the no-timeout helper callback, but the helper's `ajax(url, callTimeout)` overload still bypassed it and called `hostCapabilities.ajax` directly. That split dispatch meant a recursive request with an explicit timeout did not retain the active nested AnalyzeUrl baseUrl or pass through the same nested host adapter.
- Added an optional timeout-aware AJAX callback to the source helper facade. Runtime dispatch now routes both no-timeout and timeout overloads through one request function: when the nested host is installed, it receives the active nested baseUrl and the exact timeout; when it is absent, the existing source-host timeout fallback remains in place.
- Extended the recursive runtime fixture to call `java.ajax('/inner', 4321)` from the nested URL-option scope and assert the nested host receives both `https://cdn.example/books/` and `4321L`, while the outer call retains a null timeout.
- Source and regression only. Tests/compile NOT RUN. Production composition roots remain unwired, all six PoC-3 gates remain NOT VERIFIED, and no production nested AJAX/WebView activation is approved. No CI/APK/server/device/live-source/original-app/data action.


## 24.54 Pinned AnalyzeUrl recursive java.ajax baseUrl semantics correction (2026-12-21; record 323; source + regression updated, not run)

- The initial record 321 assumption that nested `java.ajax(relativeUrl)` should inherit the current AnalyzeUrl instance's resolved baseUrl was not supported by pinned source. At the pinned commit, `AnalyzeUrl.evalJS` binds `java` to the current AnalyzeUrl instance, but inherited `JsExtensions.ajax(url, callTimeout)` constructs a new `AnalyzeUrl(url, source = getSource(), callTimeout = ...)` without passing the current instance's `baseUrl`; the new instance therefore uses its constructor default. URL-option/bodyJs script bindings and recursive helper request context are distinct contracts.
- Removed the nested-baseUrl ThreadLocal override and restored recursive helper dispatch to the source rule's active `currentRuleBaseUrl`. The resolved baseUrl still flows into URL-option JS/bodyJs as required by record 320.
- Record 322's timeout-aware callback remains: both timeout and no-timeout helper overloads use the same nested host dispatch when installed, and the exact timeout is preserved; without the nested host, the existing timeout host fallback remains.
- Updated the recursive runtime fixture to prove that a nested script may observe the resolved cross-origin baseUrl while its recursive `java.ajax('/inner', 4321)` request continues to use the source rule baseUrl, matching the pinned construction path.
- Source and regression only. Tests/compile NOT RUN. Production composition roots remain unwired, all six PoC-3 gates remain NOT VERIFIED, and no production nested AJAX/WebView activation is approved. No CI/APK/server/device/live-source/original-app/data action.


## 24.55 Production java.ajax timeout fallback and source-bound BaseSource handoff (2026-12-21; record 324; source + regressions added, not run)

- Pinned `JsExtensions.ajax(url, callTimeout)` always constructs a source-owned `AnalyzeUrl` with the requested call timeout. The production composition roots currently leave `sourceAjaxHostCall` unset, so the fallback path must still preserve the explicit timeout through the shared transport adapter.
- Static call-chain review found `RhinoSafeSourceJavaExtensions.ajax(url, callTimeout)` correctly reached the timeout-aware runtime callback, but `executeJavaAjax` sent the no-host case to `RhinoSourceHostCapabilities.ajax`, whose default implementation throws. This bypassed the already-injected `LegadoJavaAjaxRequestAdapter` and made explicit-timeout `java.ajax` unavailable in ordinary production runtime.
- The runtime now has a timeout-aware source transport callback; both `BadcatSourceHttpGatewayFactory` and `BadcatReadingEngineFactory` inject it through the same `LegadoJavaAjaxRequestAdapter.execute(source, baseUrl, raw, timeout)`. If no nested host is installed, only the transport is dispatched through `RhinoSyncHttpBridge`; the request retains the exact call timeout. The default timeout seam fails closed with typed `UNSUPPORTED_RULE`; custom/test runtimes must explicitly supply a timeout-aware transport rather than silently dropping the timeout.
- The optional `SourceAjaxHostCall` previously received null for its source-bound `BaseSource`, although the runtime had already constructed `activeBaseSourceBinding`. It now receives that exact active binding, allowing the adapter's WebView branch to obtain the source navigation context, source headers and source tag rather than failing for lack of owner context.
- Added runtime regressions for explicit timeout routing with the nested host disabled and for source-bound BaseSource identity in nested-host calls; expanded the production composition-root contract to require both timeout-aware adapter injections while keeping the production nested-host callback absent.
- Tests/compile NOT RUN. This does not enable production nested URL-js/bodyJs/WebView and does not pass any PoC-3 gate. No CI/workflow/APK/device/server/live-source/original-app/data action.

### 24.56 CookieStore domain-key parsing follows pinned @js: URL semantics (record 337; source + regression added, not run)

- Record 336 corrected only `CookieStore.setWebCookie()` origin extraction. A second comparison found that normal cookie operations still called `cookieStoreKeyForUrl()`, whose direct OkHttp `HttpUrl` parse did not reproduce pinned `NetworkUtils.getSubDomain()`'s initial `getBaseUrl()` normalization.
- `cookieStoreKeyForUrl()` now delegates to pinned `NetworkUtils.getSubDomain()`. This aligns source-facing get/set/replace/remove, CookieManager request merge, and other cookie-key consumers for `@js:`-wrapped URLs while preserving the pinned fallback of returning non-URL synthetic keys unchanged. Response Set-Cookie handling still uses the actual transport response `HttpUrl`.
- Added a regression asserting a wrapped source URL resolves to the same registrable-domain key as its ordinary transport URL. Source and regression authored, NOT RUN; no Gradle/JUnit/compile/CI/APK/device/server/live-source/original-app/data action. SharedPreferences remains the single cookie persistence owner; real process-death/WebView lifecycle remains unverified.

### 24.57 Source-catalog login clear must not replace or clear the global CookieStore (record 338; source + regression added, not run)

- The temporary `SourceCatalogActivity` login-clear action attempted to instantiate `SharedPreferencesSourceCookieJar(applicationContext, source.id).clear()`. The activity did not import that runtime class, and the jar has no `clear()` member. More importantly, the jar constructor installs itself into the process-global `CookieStore`; constructing a second instance from an Activity would replace the shared backend. A sourceId-scoped cookie deletion is incompatible with pinned upstream semantics because CookieStore buckets are keyed by registrable domain and shared across sources.
- The action now clears only `SharedPreferencesSourceLoginSessionStore` for that source. Confirmation/result text explicitly says shared-domain HTTP cookies are retained to avoid deleting cookies used by other sources. No second jar is created and no global CookieStore clear is invoked.
- Added `SourceCatalogDeletionLifecycleContractTest.clearingOneSourceLoginDoesNotReplaceOrClearTheGlobalDomainCookieStore`. Source and regression authored, NOT RUN; no Gradle/JUnit/compile/CI/APK/device/server/live-source/original-app/data action.

### 24.58 Source-catalog login clear follows pinned BaseSource.removeLoginHeader cookie semantics (record 339; source + regression updated, not run)

- Record 338 correctly removed an invalid second-jar construction and nonexistent `clear()` call, but its initial decision to retain shared cookies was too conservative. Direct inspection of pinned `BaseSource.removeLoginHeader()` shows that after removing the login header it calls `CookieStore.removeCookie(getKey())`. Since the pinned CookieStore is registrable-domain-global, this intentionally removes the entire shared domain bucket, including session and WebView cookies, and affects other sources on that domain.
- The action now uses `SharedPreferencesSourceCookieJarOwner.get(applicationContext).removeForUrl(source.baseUrl)`, preserving the single process-wide backend while applying the pinned URL-domain removal. Confirmation/result text explicitly warns about same-domain source impact.
- Regression updated to require the singleton owner and domain-wide removal, prohibit second jar construction, and assert the shared-domain warning. Source and regression updated, NOT RUN; no Gradle/JUnit/compile/CI/APK/device/server/live-source/original-app/data action.

### 24.59 Preserve unsupported host-capability typing through Rhino wrappers (2026-12-21; record 340; source + regression added, not run)

- The host capability interface deliberately throws `UnsupportedOperationException` when an Activity/reader/WebView or other capability is not connected. Rhino can wrap this Java exception before it reaches the runtime catch path. Record 342 extends the same fail-closed rule to the default Cookie read/remove adapters.
- `findRhinoHostFailure()` previously recognized only explicit `RhinoHostFailure`, so a wrapped unsupported-capability exception fell through to the generic `Exception → PARSE` mapping. This contradicted §19.3/§21.4 and made a C-capability failure indistinguishable from malformed source syntax.
- The cause-chain scan now converts the first `UnsupportedOperationException` into `RhinoHostFailure(UNSUPPORTED_RULE)`, retaining its message and original cause. Explicit typed host envelopes still take precedence; cancellation/timeout precedence is unchanged.
- Added a runtime-level regression that invokes the unavailable ThemeConfig host through the actual Rhino Java helper and checks the resulting error code, message and cause. Source/test authored; NOT RUN. No Gradle, CI, APK, server, device or live-source action. PoC-3 remains NOT APPROVED and production nested AJAX/WebView remains disabled.

## 24.60 Preserve selector failures and request EngineErrorCode across the Rhino helper boundary (2026-12-21; record 341; source + regressions added, not run)

- Pinned `AnalyzeRule.getString/getElement/getElements` does not convert parser exceptions into a valid empty match. Badcat's selector callbacks previously collapsed every `EngineResult.Failure` from `LegadoRuleExpressionDispatcher` into `""`, `emptyList()` or `null`, so unsupported/invalid rules were indistinguishable from valid selectors with no match.
- Selector callbacks now throw `RhinoHostFailure` with the dispatcher's exact code/message/cause. Valid no-match results remain empty, preserving normal source-rule behavior.
- `BadcatReadingEngineFactory.rethrowRequestFailure()` previously rethrew `IOException`/`IllegalArgumentException` based on cause type and discarded the originating `EngineErrorCode`. The shared `EngineResult.Failure.rethrowAsRhinoHostFailure()` now preserves INVALID_SOURCE/UNSUPPORTED_RULE/NETWORK/RULE_TIMEOUT and propagates nested cancellation causes or a CANCELLED result as cancellation control flow.
- Added runtime regressions for selector failures across scalar/list/element helpers, valid no-match behavior, request error-code preservation and cancellation identity. Source/test authored; NOT RUN. No Gradle, CI, APK, server, device or live-source action. PoC-3 remains NOT APPROVED and production nested AJAX/WebView remains disabled.

## 24.61 Fail-closed cookie defaults, typed missing source context and connect header fallback (2026-12-21; record 342; source + regressions added, not run)

- `RhinoSourceCookieExtensions` previously returned an empty string for an unconnected cookie reader and treated an unconnected remove as a no-op. `RhinoSourceScriptRuntime` also defaulted cookie reads to empty. These values were indistinguishable from a legitimate empty cookie jar and violated the C-capability fail-closed contract. Unconnected read/remove now throw `UnsupportedOperationException`, which record 340 normalizes to `UNSUPPORTED_RULE`; production's injected single CookieStore owner is unchanged.
- A missing active BaseSource login context previously threw `IllegalStateException`, which the runtime could classify as PARSE. It now raises a typed `RhinoHostFailure(UNSUPPORTED_RULE)`.
- Pinned `AnalyzeUrl.connect(url, header, callTimeout)` parses optional header JSON with `getOrNull()`. The local string overload now mirrors that behavior: malformed optional header JSON falls back to no header override, rather than failing or sending an empty override.
- Added direct regressions for unconnected cookie read/remove, missing BaseSource context and malformed connect-header fallback. Source/test authored; NOT RUN. PoC-3 remains NOT APPROVED; no CI/APK/device/server/live-source action.


## 24.62 Jsoup HTTP error-status parity for Rhino Java helpers (2026-12-21; record 348; source + regressions updated, not run)

- Pinned JsExtensions.get/head/post use Jsoup's default ignoreHttpErrors=false and followRedirects(false): HTTP responses outside 200–399 throw org.jsoup.HttpStatusException; redirects in the 300 range are returned to the caller for explicit handling.
- The source-bound SourceNavigationBoundBaseSource.executeJsoupRequest() already enforced this status boundary, but the separate RhinoSafeSourceJavaExtensions.get/head/post facade converted every status into a successful Connection.Response. This caused identical JavaScript helpers to behave differently depending on which source/runtime binding was active.
- Centralized the check in SourceHttpResponse.toJsoupConnectionResponse(requestUrl). Both the Rhino facade and source-bound BaseSource path now use it; 4xx/5xx throw with the original request URL, while 3xx remains a response. The raw no-argument adapter remains available for isolated response snapshots/tests.
- Added adapter-level 404/503 rejection and 302 acceptance tests plus runtime-level java.get/head/post error-propagation coverage. Source/test/doc changes authored; NOT RUN. No Gradle/JUnit/compile/CI/APK/device/server/live-source/original-app/data action. PoC-3 remains NOT APPROVED.


## 24.63 Jsoup default request-header parity (2026-12-21; record 350; source + regressions updated, not run)

- Pinned JsExtensions.get/head/post build a Jsoup connection, whose defaults include Jsoup's DEFAULT_UA and Accept-Encoding: gzip; caller-supplied headers then override defaults case-insensitively. The CookieJar internal marker is added separately when the source enables its cookie jar.
- The source-bound BaseSource helper path already installed these Jsoup defaults, while the separate RhinoSafeSourceJavaExtensions facade passed only caller-supplied headers to the request adapter. This made identical java.get/head/post calls send different wire headers depending on the binding route.
- Added shared jsoupRequestHeaders() to inject the pinned defaults and replace them case-insensitively. Both Rhino helper and SourceNavigationBoundBaseSource use the same function; source CookieJar selection remains owned by SourceRequestFactory and no internal marker is exposed as a user header.
- Updated the runtime GET regression to assert default headers and added explicit case-insensitive override coverage. Source/test/doc changes authored; NOT RUN. No Gradle/JUnit/compile/CI/APK/device/server/live-source/original-app/data action. PoC-3 remains NOT APPROVED.

## 24.64 Preserve ordinary WebView navigation Job in the source-bound BaseSource (record 353; source + regression added, not run)

- `BackstageWebView.getStrResponse()` passes its cancellable continuation context into `load()`; rule-mode WebView then wraps the source through `withSourceNavigationContext(navigationContext)`. The context normally contains the request Job and dispatcher even when source navigation is not suppressed.
- The previous wrapper factory returned the original BookSource whenever `SuppressSourceNavigation` was absent and no additional host callbacks were supplied. That silently replaced the continuation context with the unbound source's default `EmptyCoroutineContext`; BaseSource/JsExtensions methods composing their request context from `getSourceNavigationContext()` could no longer observe parent cancellation.
- The wrapper factory now returns the original source only for an actually empty context with no extra providers. A non-empty context is retained by `SourceNavigationBoundBaseSource`, without changing the suppression policy or installing any nested AJAX host.
- Added a focused regression using `Dispatchers.IO + Job` without `SuppressSourceNavigation`; it asserts wrapper identity, exact context/Job identity and visibility of cancellation. Test source is NOT RUN. PoC-3 remains NOT APPROVED; no Gradle/JUnit/compile/CI/APK/device/server/live-source/original-app/data action.


## 24.65 Global HttpHelper response/body compatibility facade (2026-12-21; record 356; source + regression added, not run)

- Pinned HttpHelper exposes global okHttpClient/getProxyClient, and the current app call sites in WebViewModel and BottomWebViewDialog import newCallResponseBody/newCallResponse. The global client uses the same transport policy family as the app's source client: timeout/TLS/redirect/default-UA/decompression, domain CookieStore marker and proxy-scoped client behavior.
- Badcat had the UI call-site imports but no local global facade definition. Creating another OkHttpClient would fork TLS, cookie, proxy, Cronet and lifecycle ownership. Added SharedOkHttpClientFacade over AnalyzeUrlHttpRuntime.requestClient() and SharedHttpHelperAdapter; Request.Builder inputs are translated into SourceHttpRequest through SourceRequestFactory, live response ownership remains in SourceOwnedHttpResponse, explicit CookieJar marker is converted to the request flag, source login headers are bypassed for global helper requests, and getProxyClient uses the existing per-proxy transport cache.
- Added focused tests for live Response/ResponseBody, repeated headers, CookieJar marker, login-header bypass, proxy selection and raw request-body bytes. Current facade intentionally exposes the response/body API used by the repository; the separate manga progress-client facade remains outstanding. Source/test/docs authored; NOT RUN. No Gradle/JUnit/compile/CI/APK/device/server/live-source/original-app/data action. PoC-3 remains NOT APPROVED.


## 24.66 Global HttpHelper Content-Type casing at the DTO boundary (2026-12-21; record 357; source + regression updated, not run)

- OkHttp Request headers are case-insensitive, while SourceHttpRequest.headers is a case-sensitive Map and the shared raw-body transport reads the exact Content-Type key. Directly copying a caller's lowercase content-type would therefore drop the body media type.
- SharedOkHttpClientFacade now reads the final Request.header("Content-Type") value and normalizes it to the DTO's canonical Content-Type key before dispatch. Other header names retain their original spelling; Cookie and repeated header values keep their respective merge semantics.
- The proxy POST regression now supplies lowercase content-type and asserts the shared transport still receives the explicit media type and raw body bytes. Source/test/docs updated; NOT RUN. No Gradle/JUnit/compile/CI/APK/device/server/live-source/original-app/data action.


## 24.67 Global HttpHelper RequestBody media-type propagation (2026-12-21; record 358; source + regression updated, not run)

- OkHttp's BridgeInterceptor normally forwards RequestBody.contentType() as the Content-Type request header when the caller has not set one explicitly. SharedOkHttpClientFacade bypasses BridgeInterceptor because SourceRequestClient owns execution, so it must preserve this behavior while translating Request.Builder to SourceHttpRequest.
- The facade now uses the explicit case-insensitive Request.header("Content-Type") value first, otherwise Request.body.contentType(), then stores the result under the canonical DTO key. This keeps raw body bytes and media type aligned without creating an OkHttpClient.
- Added a POST regression with no explicit header to assert RequestBody's application/json media type reaches the shared transport. Source/test/docs updated; NOT RUN. No Gradle/JUnit/compile/CI/APK/device/server/live-source/original-app/data action.

## 24.68 WebView request-local cancellation must reject the JS Promise (record 359; source + regression added, not run)

- Pinned `WebJsExtensions.request()` uses the Activity lifecycle scope and routes failures through its `onError` callback, which stores the error result and invokes the JavaScript bridge's failure callback. Badcat's rule-WebView adaptation replaces the Activity owner with the cancellable BackstageWebView navigation Job and launches each request as a child on IO.
- The local catch previously rethrew every `CancellationException`. That is correct when the owning navigation Job is cancelled (the pooled WebView is being released and no callback may touch it), but wrong for a request-local timeout/cancellation while the owner remains active: it skipped the failure result and left the corresponding JS Promise pending forever.
- Added `isWebJsNavigationOwnerCancelled(requestOwner)`. Owner cancellation still rethrows and suppresses callbacks. If the owner remains active or is absent, a request-local cancellation now stores its message and calls the existing UI-thread `deliverResult(id, success = false, requestOwner)` path, allowing the injected JS Promise to reject.
- Added a direct Job-parent/child regression for local versus owner cancellation and source-contract assertions for the failure callback. Tests are NOT RUN. No CI/workflow/APK/server/device/live-source/original-app/data action; PoC-3 remains NOT APPROVED and production nested AJAX/WebView remains disabled.


## 24.69 Pinned SharedJsScope must not inject a global String prototype shim (record 364; source + regression updated, not run)

- Pinned `SharedJsScope.getScope/getCryptoScope` initializes the CryptoJS/jsLib scope and prevents later extensions; it does not install `String.prototype.getBytes`. Badcat had injected this shim into every shared jsLib scope, CryptoJS scope and fallback scope through `RhinoSharedJsScopeManager.compatibilityScript`, making a host-only helper visible across sources sharing the process-global scope.
- Removed the compatibility-script constructor input and all three injection paths. The AES interop regression now uses the actual Java `java.lang.String.getBytes()` method, and the runtime contract assertion expects `String.prototype.getBytes` to remain undefined unless a source defines it itself.
- This restores the pinned shared-scope boundary without changing the public `JsExtensions` ABI or enabling nested AJAX. Source/test authored; NOT RUN. PoC-3 remains NOT APPROVED and production nested AJAX/WebView remains fail-closed.

## 24.70 Remove the retired SharedJsScope constructor argument from the runtime regression (record 365; test source fixed, not run)

- Record 364 removed `compatibilityScript` from `RhinoSharedJsScopeManager` and removed all shared-scope injection paths. A remaining `RhinoSourceScriptRuntimeTest.cryptoScopeUsesRetainedPinnedBookSourceOwnerAcrossRuntimeModelSnapshots` call still supplied the removed named argument, so the test source no longer matched the current production constructor.
- Removed only the stale named argument. The regression continues to assert that CryptoScope is keyed by the retained pinned BookSource owner across runtime model snapshots; no compatibility shim or shared global mutation was reintroduced.
- Test source fixed, NOT RUN. No Gradle/JUnit/compile/CI/APK/device validation. PoC-3 remains NOT VERIFIED / NOT APPROVED; production nested AJAX/WebView remains fail-closed.


## 24.71 Reclaim idle per-source Rhino mutex entries (record 366; source + regression added, not run)

- Static call-site audit found a process-lifetime `ConcurrentHashMap<String, Mutex>` in `RhinoSourceScriptRuntime.sourceLocks`. Evaluation, BaseSource script execution, get/put and clear used `computeIfAbsent`, but no path removed a source key after its final operation. Repeated source import/deletion could retain each old source ID and Mutex for the process lifetime.
- Replaced the map with a process-wide `SourceMutexRegistry` that reference-counts callers before they suspend on the per-source Mutex. Each caller releases its lease in `finally`; an entry is removed only after the final holder/waiter exits. Cancellation while waiting and exceptions release references too. Distinct source IDs retain independent mutexes; the registry remains shared across runtime instances.
- Added `SourceMutexRegistryTest` for same-source serialization, different-source concurrency, cancellation of a queued waiter, success/failure cleanup and zero retained keys after completion. Test source is NOT RUN. No Gradle/JUnit/compile/CI/APK/device/server/original-app/data action. PoC-3 remains NOT VERIFIED / NOT APPROVED; production nested AJAX/WebView remains fail-closed.

## 24.72 Persistent JS global must reuse the same BaseSource wrapper on both evaluations (record 370; regression tightened, not run)

- Record 369 introduced a real RhinoSourceScriptRuntime.evaluate regression: mainJs stores java.getSource() in the source's shared globalThis, and the next evaluation invokes that stored wrapper. Review found the first request in that test still used java.ajax(), so only the second request was proven to use the retained wrapper.
- Tightened the regression so both first and second requests call globalThis.__retainedSourceWrapper.ajax(...). The host callback records the underlying BaseSource reference and asserts identity across both calls, while checking that the active Job, base URL and timeout are invocation-specific. This proves actual reuse of the same JS wrapper/object rather than merely equivalent newly-created wrappers.
- Regression source only; NOT RUN. This is not a PoC-3 gate pass and does not enable production nested AJAX/WebView. All six gates remain NOT VERIFIED / NOT APPROVED; production composition roots remain fail-closed.

## 24.73 Nested AnalyzeUrl same-site login-header parity (record 373; source + regression added, not run)

- Pinned `AnalyzeUrl` evaluates `isLoginHeaderSite(mUrl)` in its constructor and only then calls `source.getHeaderMap(hasLoginHeader && sameSite)`. The nested host previously called `sourceBase.getHeaderMap(true)` for every URL, which could place saved source login credentials into `sourceHeaders` for a cross-site nested request before the transport's `loginHeaderEligible` guard had a chance to suppress separately injected login headers.
- The host now uses the pinned `NetworkUtils.getSubDomainOrNull` registrable-domain comparison against the original `urlAndOptions` (relative URLs fall back to the active base URL; unknown domains preserve upstream fail-open behavior) and requests `getHeaderMap(false)` for cross-site URLs. URL-option JS rewriting does not retroactively change this constructor-time decision.
- Added focused regression coverage for same-site, relative, cross-site, `@js:` wrapped and unknown-domain cases. Source/test authored; NOT RUN. This does not enable production nested AJAX. All six PoC-3 gates remain NOT VERIFIED / NOT APPROVED; production nested AJAX/URL-option JS/bodyJs/WebView remains fail-closed.

## 24.74 Nested AnalyzeUrl WebView tag and callTime boundary (record 374; source + regression added, not run)

- Pinned `AnalyzeUrl` passes `source.getKey()` to `BackstageWebView.tag`; the nested host previously passed `getTag()` (the display name). Both GET and POST WebView branches now pass the source key.
- Pinned `getStrResponseAwait` starts `StrResponse.callTime` only after source rate-limit admission. The nested host previously captured its start timestamp before `adapter.executeTransport()` acquired the limiter, counting queue wait as request time. `executeTransport` now exposes a callback after admission and before HTTP execution; GET WebView marks start after admission and before page loading. The returned duration therefore excludes the limiter wait.
- Added ordering and static WebView tag regressions. Source/test authored; NOT RUN. No production nested host activation; all six PoC-3 gates remain NOT VERIFIED / NOT APPROVED.

## 24.75 Nested AnalyzeUrl WebView default page timeout (record 375; source + regression added, not run)

- Pinned `AnalyzeUrl` constructs `BackstageWebView` without passing the URL-option HTTP read timeout; the WebView therefore uses its own 60-second default. The nested host previously passed `prepared.request.timeoutMillis` into both GET and POST WebView calls, causing a short HTTP read timeout to truncate page loading.
- Removed that argument from both WebView branches. HTTP transport timeout remains applied to the HTTP request; page loading retains the pinned WebView default.
- Added a source-contract regression that prevents reintroducing the read-timeout argument. Source/test authored; NOT RUN. Production nested host remains gated; all six PoC-3 gates remain NOT VERIFIED / NOT APPROVED.

## 24.76 Nested AnalyzeUrl XML, binary type and ignored webJs parity (record 376; source + regression added, not run)

- Pinned `AnalyzeUrl.executeStrRequest()` inserts an XML declaration for XML Content-Types before considering `bodyJs`; when the body lacks a declaration, `bodyJs` is skipped. The nested adapter now uses the pinned `AppPattern.xmlContentTypeRegex` and the same branch order.
- Pinned `type != null` returns the binary/hex response before WebView and bodyJs processing. The adapter no longer requires a bodyJs evaluator for that path and clears bodyJs/webJs from the prepared plan. `webJs` without an active WebView, or on the binary path, is ignored rather than rejected, matching upstream behavior.
- Added regressions for XML declaration precedence, binary type ignoring bodyJs/webJs, and webJs being ignored when WebView is not enabled. Source/test authored; NOT RUN. This does not activate the production nested host; all six PoC-3 gates remain NOT VERIFIED / NOT APPROVED.

## 24.77 XML-declared response still executes bodyJs (record 377; regression source added, not run)

- The pinned XML branch prepends a declaration and returns only when the response content type matches XML and the body does not already start with an XML declaration. If the body already has the declaration, control continues to `bodyJs` when present.
- Added the complementary regression for an XML response with an existing declaration, asserting that the evaluator receives the original XML and its transformed result is returned. Together with record 376 this covers both sides of the upstream branch. Source authored; NOT RUN. Production nested host remains gated; PoC-3 remains NOT APPROVED.

## 24.77 Nested AnalyzeUrl login-header eligibility remains bound to constructor mUrl (record 378; source + regression added, not run)

- Pinned `AnalyzeUrl` calls `isLoginHeaderSite(mUrl)` in its constructor before `initUrl()` expands `{{...}}` templates and URL-option `js`. The nested host had correctly selected `sourceHeaders` from the raw input, but then passed the expanded string into `LegadoUrlResolver`; `SourceRequestFactory` recomputed `loginHeaderEligible` from that later URL. The login-session wrapper could therefore undo the constructor-time decision.
- `LegadoJavaAjaxRequestAdapter.prepare` now accepts a separate `loginHeaderCheckUrl`, passes it to the resolver, and the nested host supplies the original unexpanded `urlAndOptions`. The actual transport URL continues to use the expanded/template- and js-resolved value.
- Regression covers both directions: an original cross-site URL rewritten to same-site remains ineligible; an original same-site URL rewritten cross-site retains the constructor-time eligibility, matching pinned behavior. Source/test authored; NOT RUN. No production nested host activation; all six PoC-3 gates remain NOT VERIFIED / NOT APPROVED.


### 24.40 Retire stale task Rhino runtime when the engine runtime is replaced (record 381)

- `BadcatReadingEngineFactory.create()` installs a new engine each time. Previously it updated `BadcatReadingEngineRegistry.currentTaskScriptRuntime` only for Rhino runtimes; a newly injected non-Rhino `SourceScriptRuntime` therefore left the old Rhino task runtime reachable by `AutoTaskScriptExecutor` and `SourceBookActivity`.
- The registry setter now accepts nullable Rhino runtime, and every factory creation installs the current cast result (including null). This makes task-runtime lifetime follow the active engine creation.
- Static call-site review only. Tests/compile NOT RUN. This does not alter nested AJAX activation or any PoC-3 gate; all six remain NOT VERIFIED / NOT APPROVED.


## 2026-12-22 — Batch execution owner and cache-token persistence (third-category record 410)

The current source path is now `ReadingEngine.batchChapterContent → SourceReadingEngine → SourceChapterContentService.loadBatch → LegadoBookContentProcessor.processBatch → WebBook.getContentBatchAwait`. Pinned WebBook dispatches ordinary sources to `BookContent.analyzeContentBatch` and pure-JS sources to `JsSourceBook.getContentBatchAwait`. The app processor resolves the actual persisted Book/BookChapter models, reconstructs pure-JS `config.maxBatchSize` through `JsSourceConfig`, chunks by the pinned size and returns only chapters not saved by `java.cacheContent`.

BatchContentContext request-start tokens and BookHelp remain the sole cache/persistence owner. The ordinary and JS batch entrypoints now close the context even when cancellation or rate-limit admission fails. These source and regression changes are NOT RUN; PoC-3 host gates remain separate and unapproved.
