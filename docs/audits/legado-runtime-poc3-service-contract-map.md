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
| Cookie: `getCookie(url)`, `getCookie(url,key)` | Reads cookies matching URL domain/path/secure/session semantics. | Source-isolated persistent cookie jar and session cookie integration. | Read-only source-scoped lookup exists; upstream CookieStore mutation and WebView cookie integration remain incomplete. |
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
