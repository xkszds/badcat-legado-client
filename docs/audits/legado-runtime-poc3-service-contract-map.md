# Legado runtime PoC-3 service contract map

Pinned upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`

Status: **first method-level audit tranche; not a completed PoC-3 gate and not an implementation approval.** This document records observed upstream behavior and the required host seam. It deliberately does not replace upstream implementations with same-name stubs.

## 1. BaseSource contract

Source: `app/src/main/java/io/legado/app/data/entities/BaseSource.kt`.

| Method family | Upstream behavior / side effects | State owner and dependencies | Host seam required | Badcat status / gap |
|---|---|---|---|---|
| Identity: `getKey()`, `getTag()`, `getSource()` | Stable source identity and source tag are exposed to JS extensions and rate limiting. | Concrete BookSource/RssSource model and source identity. | Immutable source identity + source-kind/tag provider. | Basic source identity exists; must prove parity for all source types and tag semantics. |
| Login script: `getLoginJs()`, `getLoginUiJs()`, `isLoginUiV2()`, `hasLogin()`, `hasLoginForm()`, `login()`, `evalLoginUiV2()`, `evalLoginActionV2()` | Extracts inline JS or accepts direct login script; supports legacy login function and Login UI v2 state/action calls; binds `book`, `chapter`, state/form/action JSON and `java/source/sourceApi/baseUrl/cookie/cache`. | Login UI schema, Rhino runtime, source-scoped bindings, book/chapter context, UI callback lifecycle. | Typed login-form model + script invocation contract + UI interaction callbacks; preserve missing-function errors and return normalization. | Login-status check exists, but Login UI v2 form/action and interactive login flow are not complete. |
| Request headers: `getHeaderMap()`, `getLoginHeaderMap()`, `putLoginHeader()`, `removeLoginHeader()` | Evaluates dynamic header JS; merges default UA; optionally merges saved login headers; saving Cookie header also replaces CookieStore cookies; removal clears both login header and source cookies. Cancellation is rethrown, other header errors logged. | User-agent config, source login-header store, CookieStore, JS runtime and cancellation context. | Header evaluator + source-scoped credential store + cookie mutation transaction; preserve merge precedence and cancellation/error distinctions. | Header and per-source cookie support exist in reduced form; dynamic header script, precedence and atomic side effects need upstream fixtures. |
| Login info: `getLoginInfo()`, `getLoginInfoMap()`, `putLoginInfo()`, `removeLoginInfo()` | Reads/writes AES-encrypted source login info; derives legacy UI defaults from RowUi JSON; excludes button rows; Login UI v2 starts with an empty map; prevents recursive initialization by source key. | Encryption/key provider, durable cache, RowUi schema, LoginInfoMapInitialization lock, JS runtime. | Secure credential vault + login-form default initializer + per-source single-flight/re-entry guard. | Basic login info storage exists; exact encryption compatibility, legacy RowUi initialization and v2 behavior are not yet proven. |
| Variables/data: `setVariable()`, `putVariable()`, `getVariable()`, `put()`, `get()` | Source custom variable stored under source identity; arbitrary key/value storage uses a separate `v_<source>_<key>` namespace; absent values return empty string. | Durable source-keyed key/value store. | Namespaced durable store with exact empty/null and overwrite behavior. | Source string store exists; namespace, null deletion, migration and JS ABI need fixture coverage. |
| Refresh/lifecycle: `refreshExplore()`, `refreshJSLib()`, `putConcurrent()` | Explore refresh clears source explore-kind cache; JS-lib refresh removes cached scope and remote library cache; concurrency update changes source rate-limit record. Refresh calls reject main-thread use. | Explore cache, SharedJsScope, remote JS cache, ConcurrentRateLimiter and thread policy. | Explicit source invalidation API and source concurrency policy service. | No demonstrated complete parity for shared-scope invalidation, remote library cache and source rate limiter. |
| JS execution: `evalJS()` | Creates bindings `java`, `source`, `sourceApi`, `baseUrl`, `cookie`, `cache`; chains source shared scope or CryptoJS scope; evaluates in Rhino. | Rhino bindings, source state, cookie/cache services, shared globals, coroutine context. | A single canonical source-script environment factory used by every execution path. | Bounded Rhino exists, but it is not yet the full upstream BaseSource ABI/environment. |

## 2. JsExtensions contract

Source: `app/src/main/java/io/legado/app/help/JsExtensions.kt`. This interface is a JS ABI, not a utility bag. Preserve overloads and return shapes; do not silently omit methods.

| Method family | Observable contract | Required service / lifecycle | Current host assessment |
|---|---|---|---|
| Context: `getSource()`, `getTag()`, `getSourceNavigationContext()`, `getBatchContext()` | Supplies current source identity, logging tag, navigation coroutine context and optional batch-content context. | Per-evaluation execution context, source context and batch context. | Source and batch concepts exist; navigation context and all implementations must be unified across runtime entry points. |
| Batch cache: `cacheContent(chapter, content)` | Resolves wrapped JS chapter object, validates against active batch context and caches content to the correct chapter. | Chapter identity projection, batch operation, cache/persistence. | Badcat has parsed chapter cache and batch-related types; upstream-compatible chapter object matching and writeback remain unproven. |
| Reader control: `refreshBookInfo()`, `refreshBookToc()`, `refreshContent()` | Requests refresh of current book/detail/TOC/content state. | Reader lifecycle, UI dispatch, book/TOC persistence and active task cancellation. | No equivalent complete UI callback contract demonstrated; cannot be no-op. |
| HTTP: `ajax()`, `ajaxAll()`, `ajaxTestAll()`, `connect()`, `get()`, `head()`, `post()` | Supports source-aware URL evaluation, request headers, CookieStore, rate limiting, timeout/retry, response wrappers and concurrent request arrays. | AnalyzeUrl, HTTP client selection, headers/cookies, proxy/DNS/redirect, rate limiter, response decoding and coroutine cancellation. | Bounded HTTP gateway and Rhino synchronous cancellation bridge exist; complete overload/option/response parity still needs local fixture matrix. |
| WebView/browser: `webView()`, `webViewGetSource()`, `webViewGetOverrideUrl()`, `startBrowser()`, `startBrowserAwait()` | Executes JS in WebView, optionally extracts source or intercepts override URL, can wait for user interaction and refetch. | Android WebView, UI thread, navigation interception, user consent, lifecycle cancellation and result handoff. | Not fully implemented; must be represented as explicit asynchronous host capability, not fake success. |
| Verification: `getVerificationCode()` | Opens/coordinates verification-code UI and returns the user-provided result. | Verification activity/browser, per-attempt correlation, cancellation and timeout. | Login/verification UI is not complete. |
| Script/file: `importScript()`, `getFile()`, `readFile()`, `readTxtFile()`, `deleteFile()`, archive extraction and archive-entry reads | Resolves permitted files, reads bytes/text with charset detection, imports scripts and extracts ZIP/RAR/7z contents. | Sandboxed file roots, archive libraries, charset detection, path traversal protection, quotas and cleanup. | Partial file/import capabilities exist; archive formats, exact path semantics and resource budgets require explicit adapter/tests. |
| Download/cache: `downloadFile()`, `cacheFile()`, `getZipByteArrayContent()`, `getRarByteArrayContent()`, `get7zByteArrayContent()` | Downloads or materializes content, infers type, stores files and retrieves archive entries. | HTTP gateway, cache/file store, MIME/type resolution, size/time quotas. | Parsed chapter cache exists; generic source download/cache ABI is incomplete. |
| Cookie: `getCookie(tag)`, `getCookie(tag,key)` | Reads the cookie header/key from CookieStore for the supplied tag/domain string; URL-specific matching is provided by CookieStore's domain logic, not by a sourceId-only map. | Global/domain CookieStore, session-cookie merge and WebView cookie integration. | Badcat's `getCookie(url)` is sourceId-isolated and URL-applicable via OkHttp matching; it is not the same storage namespace or global/session merge behavior. |
| Encoding/format: byte/string conversion, Base64, hex, URI, HTML formatting, time formatting, t2s/s2t | Exposes exact JS helper signatures and charset/flag behavior. | Codec/charset/locale/timezone and HTML formatting helpers. | Some helpers exist; must compare overload-by-overload, including flags, null handling and malformed input. |
| Font/media: `queryBase64TTF()`, `queryTTF()`, `openVideoPlayer()` | Font query/metadata and video-player launch helpers. | Font parsing/cache, Media3/player UI and activity lifecycle. | Not complete; should be explicitly capability-gated and not return fabricated results. |

## 3. SharedJsScope contract

Source: `app/src/main/java/io/legado/app/model/SharedJsScope.kt`.

- `getScope(jsLib, context)`: returns null for blank library; hashes the library text; loads a cached shared scope or serializes creation per library key; installs CryptoJS, evaluates inline or remote JS libraries, prevents later global extensions, and stores a weak reference.
- Remote library map values are fetched over HTTP and cached by URL hash. A failed download raises a source-visible error; it is not silently ignored.
- `getCryptoScope(owner, context)`: CryptoJS scope is separated by owner identity **and thread identity**, serialized during creation, weakly held and patched so random bytes use SecureRandom.
- `remove(jsLib)`: removes remote library cache files, the compiled/shared scope entry and namespaced shared-global state.
- Creation locks are reference-counted and released in finally; stale weak references are removed. Scope extension prevention is part of the observable lifecycle.
- Required host services: remote JS fetch/cache, per-source/per-thread scope ownership, shared-global-state namespace, secure random provider, compile cache, lifecycle invalidation and coroutine cancellation.
- Current Badcat Rhino source runtime has per-source state and bounded execution, but equivalent JS-lib scope identity, remote library loading/cache invalidation, cross-evaluation global state and thread ownership have not been proven.

## 4. JsSourceEngine contract

Source: `app/src/main/java/io/legado/app/model/jsSource/JsSourceEngine.kt`.

- Each function call builds a fresh bindings scope; requires nonblank `mainJs`; binds `java`, `source`, `sourceApi`, `baseUrl`, `cookie`, `cache` and named arguments.
- Chains the source shared JS scope (or CryptoJS scope), evaluates `mainJs`, then invokes the requested top-level function using the supplied argument names.
- Required call behavior: mandatory function absence throws a clear error; optional function absence returns `exists=false`; optional invocation is a single scope build/evaluation path rather than a separate probe followed by a second run.
- Normalization: null/Undefined -> null; strings/CharSequence -> string; Scriptable objects/arrays -> Rhino-native JSON.stringify with cancellation-aware context; other wrappers are unwrapped or Gson serialized.
- Batch content sets a temporary BatchContentContext only for the call and clears it in finally.
- Current Badcat JS runtime has bounded Rhino and a limited set of source bindings. Main-script evaluation, complete JsExtensions ABI, shared scope, overload semantics and all optional/batch functions remain gaps.

## 5. AnalyzeRule contract

Source: `app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeRule.kt`.

- Instance state includes source/rule data, chapter, next-chapter URL, batch context, content/base URL/redirect URL, JSON/regex mode, parser instances, rule/regex/script caches, local bindings, weak top-scope reference, coroutine context and rule name. This is intentionally stateful and must not be shared across unrelated concurrent operations.
- `setContent(content, baseUrl)` rejects null, detects JSON vs DOM input, sets base URL and resets CSS/XPath/JSONPath parser instances.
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

- CookieStore is a durable app-wide domain cookie service backed by Room Cookie rows plus in-memory/session cookie merging; it supports set, replace, get, get-by-key, remove, clear and WebView cookie writes. Cookie parsing preserves values containing additional '=' and merges session cookies with persistent domain cookies.
- CacheManager is not a single string map: it has typed get helpers (Int/Long/Double/Float/ByteArray), persistent key/value cache with expiry, in-memory cache, file cache and delete operations; other objects such as WebCacheManager/AppCacheManager have distinct ownership.
- Badcat has a source-isolated persistent OkHttp cookie jar and bounded parsed-chapter disk cache. These are useful services but not equivalent to upstream domain/global CookieStore or the complete typed CacheManager/ACache contracts. Adapter design must preserve the distinction between source-scoped and global cookie calls instead of merging them accidentally.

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
- Badcat currently has opaque per-source downloaded-text tokens, bounded text downloads, safe rule selector helpers, a restricted HTTP facade, and a subset of encoders/crypto helpers. It does **not** expose arbitrary filesystem, ZIP/RAR/7z archive APIs, WebView/browser, verification UI, font APIs, refresh events, live Jsoup Response, or all upstream helper overloads. This is intentional fail-closed behavior, not full compatibility.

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
| HTTP transport | `SourceRequestClient`, `SourceHttpRequest`, `OkHttpSourceRequestClient`, `SourceRequestFactory` | Reuse as the transport kernel, but add a richer request/response model before claiming AnalyzeUrl parity. Current model is decoded text + status/headers/final URL; upstream also exposes raw Response, byte array, InputStream and multipart upload. |
| Static URL option subset | `LegadoUrlResolver`, `LegadoResolvedUrl`, `SourceRequestFactory` | Adapter only. Current supported fields include method, headers, body, timeout, redirect, retry, charset and page token. Scripted URL preprocessing is rejected. |
| URL option gaps | same | Explicitly unsupported today: `dnsIp/resolveIp`, `type`, `webView/webJs`, escape charset. `js/bodyJs` are parsed into `LegadoResolvedUrl` but are not passed by `SourceRequestFactory` into `SourceHttpRequest`; this is a silent-drop defect in the adapter contract and must be fixed or explicitly rejected before use. |
| Method semantics | `SourceRequestFactory` accepts GET/HEAD/POST/PUT/PATCH/PROPPATCH/REPORT | Not exact upstream parity: pinned AnalyzeUrl maps POST -> POST, HEAD -> HEAD, all other method strings -> GET. Do not silently claim same semantics; preserve upstream behavior in the Legado compatibility adapter while keeping broader methods only as a separate explicit API if desired. |
| Retry defaults | `LegadoUrlResolver` currently defaults retryCount to 1 | Pinned `AnalyzeUrl.UrlOption.getRetry()` defaults to 0. This discrepancy needs resolution against `newCallStrResponse(retry)` semantics and tests; do not assume 1 is upstream default. |
| Source cookies | `SharedPreferencesSourceCookieJar` | Reuse for source-isolated HTTP cookie persistence; adapter needed for upstream CookieStore domain/global/session merge, getCookie(tag) namespace, replace semantics and WebView cookie synchronization. |
| Login header/info | `SourceLoginSessionStore`, `RhinoSourceLoginExtensions`, `SourceLoginSessionRequestClient` | Reuse as durable storage foundation. Adapter still needed for upstream AES-encrypted login info, RowUi legacy default generation, dynamic header JS evaluation, Cookie side-effect when storing login header, and exact merge precedence. |
| JS execution | `RhinoSourceScriptRuntime`, `RhinoSyncHttpBridge`, `RhinoSafeSourceJavaExtensions` | Reuse bounded Rhino and per-evaluation cancellable HTTP bridge. Do not expose unreviewed Java/Android reflection. Current ABI is an allow-listed subset; it lacks upstream SharedJsScope/jsLib loading and many Java helpers. |
| Rule selection | `LegadoRuleExpressionDispatcher`, `CssRuleEvaluator`, XPath/JSONPath adapters | Reuse only for supported selector subset. Full AnalyzeRule state/modes/put/regex/WebJS and complete JS bindings remain separate work. |
| Source login UI | login-session store only | Missing interactive Login UI v1/v2, UI state/action protocol and source-scoped login form renderer. |
| Browser/WebView/verification | none in source-script host | Missing asynchronous UI capability adapter, BackstageWebView, verification flight coordination and attempt cleanup. Must not return dummy strings. |
| Files and archives | opaque token text cache only | Missing upstream private-cache path model, canonical path semantics, binary read, delete Boolean, folder read and ZIP/RAR/7z extraction/entry APIs. |
| Cache | source key-value and opaque file token stores | Missing typed global CacheManager, TTL semantics, memory/disk tiers, file cache and distinct WebCacheManager. |
| Refresh and reader actions | none in source host | Missing event/reader callback bridge for book info, TOC and content refresh. |
| Font/media/navigation | limited URL/HTML/time/crypto helpers; no player | Missing TTF query/replacement, toast/browser/openUrl, Media3 player and activity lifecycle adapters. |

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
| Response outputs | StrResponse with timing, raw OkHttp Response, ByteArray, InputStream, multipart upload; data URI can return bytes without HTTP. | Text-only SourceHttpResponse for ordinary transport; no raw response stream/multipart/data URI parity. |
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
| `LegadoSharedJsScopeParityTest` | jsLib inline/remote load, URL cache, owner/thread Crypto scope, weak-reference recreation, global-state namespace and refresh invalidation. |
| `LegadoAnalyzeRuleContextIsolationTest` | Per-operation mutable state, all binding names, variable precedence, parser modes, @put, WebJS, source/ruleData side effects and cancellation. |
| `LegadoBatchContentIntegrationTest` | Ordinary and JS batch source path, chapter identity by index, partial cache write, missing chapter fallback, context close and cancellation. |

## 16. Second-pass audit status

This second pass now records exact overload families, public caller paths, request-option mismatches and a reuse/adapter/missing decision for current Badcat services. It remains a static source audit, not runtime verification.

Open before PoC-3 approval:
1. Inspect the exact pinned implementations of `ConcurrentRateLimiter`, HTTP retry helper/client builder, CookieManager session store, WebView Backstage lifecycle and all file/archive utilities to close the remaining behavior details.
2. Resolve the concrete adapter defects/gaps identified above (`js/bodyJs` silent drop, retry default mismatch, method mapping mismatch, source/global cookie namespace).
3. Add direct local call-site links/line references and map each existing Badcat service method to the tests above.
4. Only after these are closed may the architecture gate be reviewed for a bounded source slice. No production code migration is authorized by this audit document.
