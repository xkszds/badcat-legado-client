# Legado upstream baseline

## Pinned revision

- Repository: https://github.com/LegadoTeam/legado
- Commit: `330e606c4d57e08adc056ff8ab7a4132c784da9a`
- Commit subject: paragraph-reader background synchronization fix
- License: GPL-3.0
- Pin file: `gradle/legado-upstream.properties`

The pin is immutable. Do not silently move the integration to the upstream default branch. Any upgrade must update the pin, re-review dependency and license changes, and pass the adapter tests.

## Verified upstream build facts at this revision

- Gradle wrapper distribution: 8.14.4
- Android Gradle Plugin: 8.13.2
- Kotlin: 2.4.20
- Compile SDK: 36
- App minimum SDK: 23
- `:modules:book` and `:modules:rhino` minimum SDK: 21
- Gradle modules: `:app`, `:modules:book`, `:modules:rhino`
- `:modules:rhino` exposes the HtmlUnit fork of Rhino, coroutines, OkHttp and AndroidX collection.
- `:modules:book` is a local parsing library; it is not the complete online book-source engine.

## Source model and engine boundary

The upstream `BookSource` model uses `bookSourceUrl` and `bookSourceName` as identity fields and includes enabled/type/group metadata, nested search/detail/TOC/content rules, JavaScript libraries, and `mainJs`. This project now has a JSON codec that retains the entire source object instead of dropping unknown nested fields.

Online book-source execution lives in the Legado `:app` layer, not just the two library modules. The upstream application initializes Rhino in its Application startup. The online search/detail/catalog/content pipeline includes app-layer components such as `BookList`, `BookInfo`, `BookChapterList`, `BookContent`, `AnalyzeRule` and `AnalyzeUrl`, and depends on source entities, rule models, HTTP/network helpers, database/cache, coroutine context and app initialization.

Therefore, adding only `:modules:book` and `:modules:rhino` as dependencies would not deliver Legado-compatible online book sources. A valid in-process integration must either:
1. port the necessary app-layer engine slice together with its real dependencies and initialization, or
2. adopt the Legado app as the build base and migrate the Badcat host UI into it.

The first option preserves this repository's current host direction but requires careful dependency extraction and parity tests. The second is a larger architecture change and must not discard the Badcat UI behavior.

## Current state

The upstream commit and build versions are recorded. The source JSON import/export codec is implemented with tests, but no upstream runtime rule engine has been copied or compiled into this project. No engine functionality is claimed complete.


## Current integration status correction (2026-11-30)

The statement above that “no engine functionality is claimed complete” refers to the **full upstream online source engine**, not to the absence of all parser/transport implementation. The host repository now contains a bounded, independently implemented subset and deterministic tests. It has **not** copied or built the complete upstream `:app` AnalyzeRule/AnalyzeUrl engine.

Verified bounded implementation in this repository:

- Search/explore collection roots and scalar fields dispatch among supported CSS, XPath, JSONPath and bounded regex modes; legacy selector syntax and top-level combination operators have explicit adapters and contract tests.
- Search, detail, TOC and chapter-content parsing paths include bounded embedded-template and JavaScript integration points backed by a source-scoped Rhino host. This does not implement every upstream `SourceRule`, `RuleAnalyzer`, `AnalyzeRule`, extension, scope, or initialization behavior.
- `@put` / `@get` variable directives, selected replacement helpers, static URL options and a limited `AnalyzeUrl`-style URL script subset are implemented separately. The HTTP host uses production OkHttp with per-source cookie isolation, redirect controls and credential boundaries.
- A deterministic production-transport fixture verifies search → 302 detail redirect → detail → paginated TOC → paginated chapter content. Separate tests exercise selected real-OkHttp URL options and bounded Rhino AJAX.
- Latest relevant code validation at the time of this update: Actions [#46405687670](https://github.com/xkszds/badcat-legado-client/actions/runs/46405687670), code HEAD `40b40abc13befe78e2e1e42390d30aa6fe2bc872`, passed contract tests, bounded Rhino tests, Debug APK assembly and API 28 emulator install/launcher smoke. The later documentation-only HEAD `79440716d9064facb121f05464f725c984e945f2` has its own CI run #46408418214 still in progress at the time this section was written.
- Uploaded 235-source live probe remains 1/4 complete and is implemented with Python `urllib`/BeautifulSoup rather than this Android/Kotlin engine. It is not source-corpus acceptance.

Therefore, the architecture decision above remains in force: adding only `:modules:book` and `:modules:rhino` does not provide online source execution. The present adapters are an incremental bridge, not a substitute for extracting or adopting the complete pinned upstream app-layer engine. Full compatibility, real-source E2E, original Badcat UI/purification parity, physical-device acceptance, GPL corresponding-source delivery and signed Release remain open.

## 2026-12-02 WebView adapter parity progress

The Android host now follows several concrete behaviors from the pinned AnalyzeUrl/BackstageWebView path:

- POST requests execute once through the configured source HTTP client and then render the returned body at the final response URL with loadDataWithBaseURL. A disabled-follow-redirects 3xx response is returned without WebView handoff.
- GET requests navigate through WebView with source headers and source-scoped saved login headers. Explicit credential-like headers are restricted to the exact original origin; automatic login headers are restricted to the source base URL's registrable domain. Cross-origin main-frame navigation is re-issued with filtered headers.
- webJs output is returned as the response body; when webJs is absent the upstream outerHTML expression is used. Null/undefined results use the bounded BackstageWebView retry cadence. An empty string is a valid result, matching upstream's encoded-result check.
- Browser cookie read-back is merged into the source CookieJar. Known cookie attributes are preserved; newly observed cookies are host-only/current-path/session-only because Android CookieManager does not expose their original attributes. Session cookies remain process-memory only and are cleared when the owning app process restarts.
- WebView instances are isolated between queued requests; stale callbacks are ignored. TLS errors and HTTPS-to-HTTP downgrades fail closed rather than copying the upstream permissive SSL-error handler.

Remaining gaps include exact SameSite/domain/path/expiry metadata for newly created browser cookies, successful GET main-frame response headers and actual HTTP status/reason phrase (not exposed by Android WebViewClient), and the broader app-layer AnalyzeRule/AnalyzeUrl/JS host surface. For ordinary HTTP responses, URL-option charset is now modelled as parameterCharset and used only for query/form encoding; response bodies decode from Content-Type charset with UTF-8 fallback. The nonstandard escape mode is now supported for POST form bodies; non-POST query URLs that require `%uXXXX` remain rejected until the HTTP URL model can preserve them safely. Redirect handling now records the pinned synthetic 302/Found prior response and final 200/OK shape; POST HTTP metadata is preserved from the HTTP-first request. AnalyzeUrl invokes BackstageWebView without a custom encode argument, so POST rendering uses its UTF-8 default while GET HTML is decoded by WebView. The pinned upstream commit is unchanged. All new code remains uncompiled and untested by explicit user instruction; this is not a full compatibility or runtime acceptance claim.

## 2026-12-02 AnalyzeByRegex collection capture behavior

At the pinned revision, AnalyzeByRegex.getElements() returns List<List<String>>; each record contains group 0 followed by every capture group. AnalyzeRule.getElements() preserves those per-record lists, and SourceRule.makeUpRule() uses them to expand $n references before rule evaluation.

The host adapter now preserves this shape in a capture-aware collection result, with the old string-list API retained as a compatibility wrapper. Capture metadata survives collection || fallback, %% interleaving and regex && stage chaining. Both synchronous and script-enabled search/explore parsers consume the capture-aware results and resolve row-specific $n field references. CSS/XPath/JSONPath rows carry no synthetic regex metadata. Ordinary search field rules are dispatched by their own rule mode, rather than being forced into regex evaluation because the collection root used regex.

Full SourceRule.makeUpRule() parity remains open for mixed rule parameters, @get, interpolation, JS/WebJS bindings and all AnalyzeRule stages. The increment has not been compiled or tested.
A subsequent correction applies SourceRule's ordering for direct `$n` field rules: only the rule-expression portion is expanded from the capture list; the `##regex##replacement###` suffix remains intact and runs afterward. The regression test covers direct captured URL replacement. Validation has not been run.
The script-enabled search adapter also mirrors the upstream tokenization boundary around variables: capture placeholders are expanded only after `@put` directives have been separated and before `@get` values are inserted. A `$1` sequence contained inside a stored variable value therefore remains literal rather than being re-expanded.

## 2026-12-02 WebView rule-mode source/cache bridge

The pinned BackstageWebView adds rule-mode interfaces to the HTML handoff branch. This increment mirrors the `source` and `cache` portion using source-scoped host stores. It does not yet implement WebJsExtensions' `java` object or its asynchronous callback protocol, so WebView rule-host parity remains incomplete. Validation was not run.

## 2026-12-02 WebView `java` utility bridge increment

A limited `java` object is now registered for the HTML handoff and delegates only to the reviewed `RhinoSafeSourceJavaExtensions` allow-list. This is not the upstream WebJsExtensions implementation: async `request` and callback injection, network methods, current AnalyzeRule selectors, WebView helpers and download/import APIs are still missing. No validation was run.


## 2026-12-02 WebView asynchronous network helper parity

The host now supports a partial subset of the pinned WebJsExtensions.request callback flow. ajaxAwait routes through LegadoUrlResolver plus SourceRequestFactory, so supported AnalyzeUrl URL options are honored. getAwait, headAwait and postAwait use the same source-scoped HTTP transport and intentionally do not auto-follow redirects, matching the pinned Jsoup helper behavior. The BookSource stays in the foreground process and is not sent over WebView IPC.

This remains incomplete compared with upstream: run and its live AnalyzeRule context, connectAwait's StrResponse object, WebView await helpers, crypto await helpers, file/download/import APIs and inherited synchronous RssJsExtensions methods are not implemented. The new regression tests and code have not been executed or compiled.


## 2026-12-02 WebView connectAwait mapping

At the pinned WebJsExtensions revision, connectAwait calls JsExtensions.connect(url, header, timeout) and returns StrResponse.toString(), which delegates to the underlying OkHttp Response.toString(). The host now routes this call through the source-scoped request client, uses the 9000 ms default call timeout, preserves AnalyzeUrl's normal redirect behavior, and retains the original OkHttp protocol token and reason phrase for the response string. The response model extension is additive and defaults to HTTP_1_1 for non-OkHttp producers. This remains code-only and unvalidated.


## 2026-12-02 WebView run/getStringAwait bounded parity

The pinned WebJsExtensions run calls the active AnalyzeRule evalJS and getStringAwait calls its getString(rule, optionalContent). The host now forwards the current HTML handoff response in-process and implements a bounded subset: run evaluates with source jsLib/mainJs plus baseUrl and result bindings in the existing isolated Rhino source runtime; getStringAwait uses the common selector dispatcher on the handoff or explicit content. This is not the same as a live AnalyzeRule instance. Rule context such as key/page/book/chapter/infoMap, mutable @put/@get state and JS-mode selector evaluation are still missing. No validation was run.


## 2026-12-02 WebView Promise helper exposure audit

The pinned WebJsExtensions.request dispatcher includes run, ajaxAwait, connectAwait, getAwait, headAwait, postAwait, webViewAwait, webViewGetSourceAwait, decryptStrAwait, encryptBase64Await, encryptHexAwait, createSignHexAwait, downloadFileAwait, readTxtFileAwait, importScriptAwait and getStringAwait. A review found that the host had foreground handlers for run/connectAwait/getStringAwait but the injected rule-mode JavaScript wrapper did not expose those Promise helpers. The wrapper now exposes run/connectAwait/getStringAwait in addition to the previously exposed HTTP helpers. A contract test asserts the injection names. The other listed async operations remain open; this is only a wiring correction, not full parity. No validation was run.


## 2026-12-02 WebView crypto await subset

At pinned WebJsExtensions, decryptStrAwait/encryptBase64Await/encryptHexAwait pass transformation, key, optional IV and data to the inherited symmetric-crypto helper. The host now routes these methods through foreground RPC and injects matching Promise functions. The bounded adapter currently supports AES CBC with PKCS5/PKCS7 padding and DES CBC with PKCS5 padding and requires an explicit UTF-8 IV; decrypt input follows hex-first then Base64 decoding, and encryption returns Base64 or lowercase hex. This is not complete Hutool SymmetricCrypto parity. createSignHexAwait, arbitrary algorithms and omitted-IV modes remain unsupported. Code and regression tests are unverified.


## 2026-12-02 WebView symmetric crypto follow-up

The pinned `JsEncodeUtils.createSymmetricCrypto` accepts an optional IV, converts string key/IV with UTF-8 `encodeToByteArray()`, and only calls `setIv` when a non-empty IV is supplied. The host's bounded adapter now covers AES, DES and DESede/3DES in CBC and ECB modes with PKCS5 padding (AES PKCS7 alias), requiring a correctly sized IV for CBC and permitting no IV for ECB. This is still not full Hutool parity: arbitrary transformations and `createSignHexAwait` remain unsupported. Regression tests were added but not run; code is uncompiled/unverified.


## 2026-12-02 regex fallback timeout propagation

The host collection dispatcher previously replaced a fallback regex `RULE_TIMEOUT` with the initial selector failure. It now preserves the timeout so parser diagnostics reflect the actual failed stage. A deterministic short-deadline regression test was added. This host-side correctness fix does not change the pinned upstream revision and does not imply complete AnalyzeRule parity. Not compiled or tested.


## 2026-12-02 nested WebView-await adapter

Pinned upstream `WebJsExtensions` calls `JsExtensions.webView` and `webViewGetSource`, which instantiate a separate `BackstageWebView`. The host now dispatches both helpers to a separate child WebView within its dedicated service process, not through the foreground request queue, to avoid a nested-await deadlock. It supports the upstream argument positions for HTML, URL, JS, cacheFirst, sourceRegex and delayTime; sourceRegex matching uses full URL matching against WebView resource callbacks. Bounded result retries follow the pinned `EvalJsRunnable` cadence. This is not exact `BackstageWebView` parity: WebViewPool, exact StrResponse metadata, nested-origin cookie persistence and full AnalyzeRule context remain incomplete. Not compiled or tested.


## 2026-12-02 nested WebView cookie return

Nested child WebViews now send the CookieManager header for the matched resource URL or final page URL to the foreground source owner through a dedicated request-scoped IPC message. The foreground merges it into that source's CookieJar. This prevents child-origin cookies from being omitted merely because the outer parent WebView finishes at a different URL. It is an asynchronous one-way handoff without acknowledgement; CookieManager's missing Domain/Path/expiry/SameSite metadata remains an approximation. Uncompiled/unverified.


## 2026-12-02 nested WebView cookie acknowledgement

The previous one-way cookie handoff has been upgraded to a request/callback-correlated acknowledgement. The foreground merges the URL-scoped CookieManager header into the owning source CookieJar on an IO dispatcher and replies to the dedicated WebView service. The service waits up to five seconds before resolving the nested helper Promise; merge failures, send failures and timeout fail the RPC. Parent cancellation/completion removes pending acknowledgement state.

This ensures the host merge call completes before the JS helper resolves, but does not recover Domain/Path/expiry/SameSite attributes that Android CookieManager does not expose. No compile/test/CI/device validation has been run; this is code-only and unverified.


## 2026-12-02 nested WebView resource-loading parity check

The pinned `BackstageWebView.createWebView()` explicitly sets `settings.blockNetworkImage = true` before choosing `SnifferWebClient` for `sourceRegex`. The host nested WebView also blocks network images. This is therefore intentional upstream parity, not a local regression to “fix” by enabling images. `SnifferWebClient.onLoadResource()` still matches resource URLs observed by WebView; image resources are not guaranteed to load under the pinned behavior. No code change was made for this item.


## 2026-12-03 WebView cross-origin navigation loop guard

The primary WebViewClient now tracks cross-origin main-frame targets per request. It re-issues each target once with the existing filtered header set, then allows the re-issued target to continue on a subsequent callback. This closes a potential repeated-load loop while preserving exact-origin explicit credentials, source-registrable-domain automatic login headers, and HTTPS-to-HTTP fail-closed behavior. The guard has deterministic JVM tests; it is not a substitute for API 28 WebView redirect/login integration testing.


## 2026-12-03 WebView signing helper parity

The pinned `WebJsExtensions` request dispatcher calls `createSign(algorithm)`, sets the public and private keys, then returns `signHex(data)`. The host now exposes the matching `createSignHexAwait` Promise wrapper and foreground RPC handler with the same argument order. The bounded JCA adapter supports a fixed allow-list of standard RSA, ECDSA, DSA digest algorithms and Ed25519/Ed448, using PKCS#8 private keys and X.509 public keys supplied as Base64 DER or PEM text. Output is lowercase hexadecimal; malformed keys, unsupported algorithms and oversized inputs fail closed.

Generated-key tests independently verify the produced RSA signature and cover PEM, malformed-key and unsupported-algorithm behavior. This does not reproduce all Hutool KeyUtil key containers/provider algorithms. Compilation and CI validation remain pending.


## 2026-12-03 WebView async file helpers

The rule-mode Promise wrapper now includes the pinned `downloadFileAwait`, `readTxtFileAwait` and `importScriptAwait` names. Downloads preserve raw response bytes through an opt-in request flag and save into a source-isolated app-private cache; read/import accept only the opaque relative paths returned by this adapter. Remote script imports use the source-scoped HTTP client and per-source persistent text cache. The URL option `type` is retained as a validated file extension. URL `js`/`bodyJs` transforms and WebView-rendered downloads fail closed until the corresponding AnalyzeUrl execution context is available. This is a bounded compatibility slice, not arbitrary filesystem parity or exact upstream EncodingDetect parity. The new code requires a fresh current-head CI run.


## 2026-12-03 WebView AnalyzeRule request context — bounded increment

- [x] Carry the active request key/page from search and explore into WebView RPC; carry available book identity for detail/TOC/content and chapter identity/title/page for content parsing.
- [x] Preserve request-scoped mutable variables across successive WebView RPC calls. `getStringAwait` now applies Legado @put/@get expansion to the active document and reads/writes this request-local state before falling back to the existing source variable store.
- [x] `run` receives key/page/title/src/fromBookInfo scalar bindings and object-shaped `book`, `chapter`, `chapters` and `infoMap` values built from metadata currently available (empty objects/arrays when the host has no corresponding data).
- [ ] Full upstream AnalyzeRule parity remains open: concrete BaseBook/BookChapter instances and their methods, durable book/chapter variable scopes, `java.get/put` AnalyzeRule delegation, local paraIndex/paraData bindings, complete SourceRule.makeUpRule() interpolation/capture/replace sequencing, JS/WebJS selectors and full inherited RssJsExtensions surface.
- [ ] Add/complete regression tests and validate this increment with current-head contract/app tests, Rhino tests, Debug APK assembly and Android API 28 emulator. No validation result is claimed for this code-only increment.


## 2026-12-03 AnalyzeRule variable scope and TOC context — implementation pending validation

- [x] Persist `@put/@get` values in chapter scope first, then book scope, then source scope, following the pinned AnalyzeRule lookup order. Scope keys are URL-safe encoded and stored in the existing source-private durable key-value store.
- [x] Carry accumulated TOC chapter rows into subsequent paginated WebView requests; provide only fields known to the current engine models.
- [x] Pass stable book/chapter identities into the WebView RPC rule-expansion path; content requests expose current chapter URL and known chapter flags.
- [ ] Full upstream `BaseBook` / `BookChapter` object parity and methods remain unimplemented. `nextChapterUrl` is intentionally not fabricated because the current content-service contract does not receive the next chapter in the book catalog.
- [ ] `java.get/put` inside source JavaScript still uses the source-level bridge and is not delegated to active AnalyzeRule book/chapter objects. Full JS/WebJS selectors, paraIndex/paraData, and SourceRule.makeUpRule() sequencing remain open.
- [ ] Current-head contract/app tests, Rhino tests, Debug APK assembly and API 28 emulator validation are required; no pass is claimed until reports complete.


## 2026-12-03 AnalyzeRule live JS object and variable bridge — code pending CI

- [x] Add a dedicated `evaluateAnalyzeRule` runtime entry point so normal source JavaScript stays isolated from per-book/per-chapter state.
- [x] WebView `run` and JavaScript-valued `@put` assignments now execute with request-scoped `book`, `chapter`, `chapters`, and `infoMap` objects plus a contextual `java` facade.
- [x] Implement `java.put/get` semantics with chapter → book → source write/read precedence; expose `book.putVariable/getVariable`, `putCustomVariable/getCustomVariable`, `getKindList`, and chapter variable methods. Durable keys are source-isolated and URL-scope encoded.
- [x] Bind `paraIndex` and `paraData` when supplied by the active context; `java.get('bookName')` and `java.get('title')` resolve from known book/chapter metadata.
- [x] Expand TOC chapter JS objects with the known upstream fields `baseUrl`, `bookUrl`, `isVolume`, `isVip`, and `isPay`; preserve source origin metadata on book context.
- [ ] These are compatibility adapters, not actual upstream `BaseBook` / `BookChapter` JVM instances. Remaining methods, `BatchContentContext` production of `paraIndex/paraData`, `nextChapterUrl` propagation, full inherited `RssJsExtensions`, and complete `SourceRule.makeUpRule()` sequencing remain open.
- [ ] New Rhino regression coverage exercises variable scopes, metadata access and batch bindings. Current-head contract/app tests, bounded Rhino tests, Debug APK assembly and Android API 28 emulator validation are still required; no pass is claimed until CI completes.


## 2026-12-03 AnalyzeRule regression test placement correction

The AnalyzeRule book/chapter variable test was mistakenly placed inside the private loopback HTTP fixture class, which caused JUnit initialization failure in CI #4587 after Kotlin compilation. It has been moved to RhinoSourceScriptRuntimeTest. This is a test-structure correction only; no runtime compatibility result is claimed until a fresh CI run passes.


## 2026-12-03 AnalyzeRule Java bridge runtime correction

CI #4588 moved the regression into the correct test class and reached it, but the test found a genuine Rhino interoperability problem: Java method properties are not writable on an object inheriting from a Java bridge via Object.create. The implementation now routes AnalyzeRule variable reads/writes through optional callbacks on the existing RhinoSafeSourceJavaExtensions object, leaving the native Java bridge intact and preserving HTTP URL overloads. The script wrapper no longer shadows Java methods. nextChapterUrl is also exposed/cleaned up when the request context provides it. This is a code correction pending a fresh current-head test/build.


## 2026-12-03 AnalyzeRule nextChapterUrl propagation — implementation pending CI

- The reading-engine contract now has an additive overload accepting the actual TOC `BookChapter` plus an optional next chapter URL; legacy engine implementations remain source-compatible through the URL-based default method.
- The production source adapter passes the chapter title/index and known next URL into `SourceChapterContentService`, which exposes the value as `SourceAnalyzeRuleContext.nextChapterUrl` for AnalyzeRule/WebView JS evaluation.
- The reader supplies the successor URL for chapter turns and retries when the TOC is already available. Initial chapter rendering remains independent of the asynchronous TOC load and therefore does not wait or invent a successor URL.
- A contract regression test checks that the actual request context receives the known next URL. Full TOC object fidelity and actual upstream `BookChapter` JVM model parity remain open. Current-head CI has not yet validated this change.


## 2026-12-03 nextChapterUrl test fixture correction

Android Debug CI #4590 compiled the production contract module but failed at `:integration-contract:compileTestKotlin`: the new test attempted to read `ruleContext` from `SourceHttpRequest`, while the pinned architecture carries AnalyzeRule context on `SourceWebViewRequest`. The fixture now explicitly exercises the WebView URL-option path and captures the context from that adapter boundary. This was a test-fixture compile error; no APK assembly or emulator step ran. The corrected test is pending a fresh CI run.


## 2026-12-03 nextChapterUrl-aware chapter cache identity

Chapter content parsing can depend on AnalyzeRule's `nextChapterUrl`. The parsed-content cache identity now includes that context when present, preventing a prior chapter parse with no successor (or a different successor) from masking the current rule context. A regression test verifies distinct cache lookups for two successor URLs. This change is pending the current-head CI run.


## 2026-12-03 AnalyzeRule model primitive and kind-list parity — code pending CI

- The request adapter serializes known `BookChapter.index` as a JavaScript number and `isVolume/isVip/isPay` as booleans, avoiding truthy string values such as `"false"`. Unknown metadata is preserved unchanged.
- `BaseBook.getKindList()` trims comma/newline-separated categories and removes blank entries while retaining nonblank `wordCount` first, matching the pinned upstream implementation.
- Rhino regression coverage checks primitive types and kind-list normalization. This remains a JS object adapter, not an upstream Room `BaseBook`/`BookChapter` instance; persistence and model side effects are not claimed. Await current-head CI.


## 2026-12-03 BookChapter helper-method compatibility increment — code pending CI

Compared against pinned Legado `BookChapter.kt` at `330e606c4d57e08adc056ff8ab7a4132c784da9a`. The JS chapter adapter now exposes `primaryStr()`, `getAbsoluteURL()`, `getFileName(suffix = "nb")`, and `getFontName()`. Absolute URL resolution preserves the comma + JSON AnalyzeUrl option suffix and the volume-heading special case, using the app's credential-free HTTP(S) URL resolver. Filename generation matches upstream's MD5-16 slice (hex digest chars 8..23) and five-digit index format.

This is method-level JS adapter parity only. `getDisplayTitle()`, `putImgUrl()`, persisted variable-map behavior, Room entity lifecycle and other model side effects are not emulated. The test currently checks these helper outputs and is awaiting current-head CI.


## 2026-12-03 BaseBook custom-variable regression coverage — code pending CI

The existing AnalyzeRule adapter already implements the pinned `BaseBook.putCustomVariable/getCustomVariable` methods through the book-scoped durable variable store. Added a direct Rhino regression assertion that writes and reads the custom value from the `book` object. This closes a test-coverage gap only; it does not add Room entity persistence or imply full BaseBook model parity. Await current-head CI.


## 2026-12-03 Android Debug #4597 compile failure and correction

Android Debug run #4597 for `fef412eafa8ffb0c95ea8f297063464ff37478fe` failed at `:app:compileDebugKotlin`: `analyzeRuleObjectJson` and `analyzeRuleObject` were referenced by the AnalyzeRule wrapper but their helper declarations were absent. This is a genuine production Kotlin compile defect, not an emulator or source-network failure. The current correction adds the missing serializer helpers and maps only upstream-known `BookChapter` primitive fields: `index` to Int, `start/end` to Long, and `isVolume/isVip/isPay` to Boolean; invalid or unknown values remain unchanged. The new head requires fresh contract/Rhino tests and Debug APK CI before validation can be claimed.


## 2026-12-03 AnalyzeUrl option delimiter normalization

A pinned-upstream comparison found a small URL-options mismatch: `BookChapter.getAbsoluteURL()` strips whitespace matched around the comma delimiter and re-emits exactly one comma before the JSON options. The adapter now follows that delimiter normalization while preserving the JSON payload verbatim. The Rhino fixture now supplies whitespace on both sides of the delimiter. Current-head CI is pending.

## 2026-12-03 BookChapter.getDisplayTitle() default JS bridge — code pending CI

Pinned upstream BookChapter.getDisplayTitle() first removes only [\\r\\n], then applies configured Chinese conversion, then applies supplied title rules in list order. Literal replacements use the literal pattern; regex replacements receive the actual chapter and optional ReplaceBook context. A blank result is ignored. A regex timeout disables the offending rule and processing continues; cancellation returns the current partial title; other failures are logged and processing continues.

The client now precomputes the active WebView chapter's default display title using the persisted title-scope rule catalog, the existing bounded regex/@js: executor, and book/chapter snapshots. The Rhino chapter adapter exposes the no-argument getDisplayTitle() method. Timeout persistence and continuation are handled per rule. Regression tests cover line-break removal, DAO scope/order, timeout disable-and-continue, JS context and JS binding.

Remaining differences: no app-level chineseConverterType preference is wired; explicit method arguments (replaceRules, useReplace, chineseConvert, replaceBook) and concrete upstream model objects are not implemented; only the active chapter in the WebView request is precomputed. This is an incremental adapter, not full model parity. Await current-head CI.

## 2026-12-03 #4610 display-title test fixture correction

The CR/LF regression now supplies actual carriage-return/newline characters. The timeout regression now anchors the pathological expression after the literal `Chapter ` prefix so it exercises the same title value passed to the title-rule executor. #4610 did not reach APK or emulator validation; this correction remains pending CI.


## AnalyzeRule SourceRule behavior checked against pinned upstream

At pinned revision `330e606c4d57e08adc056ff8ab7a4132c784da9a`, `AnalyzeRule.getString/getStringList` calls `putRule`, then `SourceRule.makeUpRule`, then dispatches by mode and applies the per-rule regex replacement. `makeUpRule` resolves `@get:{key}`, nested `{{rule}}` expressions, and list capture references before splitting the `##regex##replacement` suffix; `isUrl` scalar and list results intentionally differ (empty scalar falls back to baseUrl, nonempty results resolve against redirectUrl, and lists deduplicate). The new WebView adapter implements the synchronous string/list subset of this ordering with bounded recursion and regex evaluation.

The same upstream source distinguishes getElement/getElements from string extraction: regex element rules return capture groups, while CSS/XPath/JSON/JS paths can return structured parser values. The current host adapter preserves CSS element wrappers and regex capture arrays, but it does not claim XPath/JSONPath object parity, NativeObject/LinkedTreeMap behavior, or JS/WebJS execution. These gaps remain release blockers for full Legado compatibility.

## 2026-12-03 HTTP response charset behavior

Pinned upstream `EncodingDetect.getHtmlEncode(bytes)` first scans HTML meta tags for `charset` or `http-equiv=content-type` declarations, then falls back to its ICU4J CharsetDetector. The host OkHttp client now honors an explicit HTTP Content-Type charset, checks HTML meta declarations when the header omits one, validates UTF-8, and uses GB18030 for undeclared non-UTF-8 HTML. This fixes the confirmed mojibake class from the #4617 万层中文 response. The GB18030 fallback is deliberately documented as a bounded approximation; full upstream statistical charset detection remains open.


## 2026-12-03 Charset decoder CI evidence

Implementation commit `e7ecd2db3e0ad6f6b9de2875e040066cb4ea4fb9` passed the local GBK/meta-charset fixture and Android API 28 install/launch in CI #4619. The live 万层中文 response now displays readable Chinese, but the server search page reports zero results for the test keyword. This verifies the observed decoding defect is addressed for that response shape; it does not establish full statistical charset-detection parity with upstream ICU4J.

## 2026-12-03 SourceRule capture-reference parity correction

At pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`, `regexPattern` is `\\$\\d{1,2}`. `SourceRule.makeUpRule(result)` uses the matched one-/two-digit number as an index into a prior list result. A non-list prior value preserves the literal `$n`; a list with no such index inserts nothing. This is separate from the `##regex##replacement` suffix, which is parsed after rule interpolation.

The app's `LegadoPutRule.resolve()` now follows these cases and includes regression fixtures. Full SourceRule sequencing and JS/WebJS execution are still not claimed.


## 2026-12-03 WebView AnalyzeRule variable-scope handoff

The pinned upstream `AnalyzeRule.get(key)` checks request-local bindings, then special `bookName`/`title`, then chapter, book, ruleData and source variables. `put(key,value)` writes to chapter, else book, else ruleData, else source. The app's dedicated WebView process now receives the bounded active `SourceAnalyzeRuleContext`, copies local variables into its request-local context, and persists supported chapter/book/source values using the same scoped key encoder as `LegadoPutRule`. RuleData persistence is not represented because the current request model does not carry a RuleData object.

This closes the synchronous WebView adapter's previous source-only variable-scope gap for supplied book/chapter identities; it does not emulate Room entities or their methods. Await current-head CI.


## 2026-12-03 SourceRule stage segmentation baseline

At pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9, splitSourceRule() first extracts <js>([\\w\\W]*?)</js> and @js:([\\w\\W]*), then extracts @webjs:([\\w\\W]{5,}), preserving the intervening ordinary segments. SourceRule mode inference recognizes explicit @XPath: / @Json:, implicit /… XPath and $. / $[ JSONPath, @CSS:, @@ escape, and regex state/leading-colon all-in-one behavior.

The app now has a dedicated ordered stage parser and focused contract tests for these boundaries. It does not execute Rhino or WebView scripts, and does not yet carry typed HTML/JSON/XPath/JS objects between stages; those remain explicit compatibility gaps.


## 2026-12-03 Stage parser regex correction

CI #4627 demonstrated that doubled backslashes inside Kotlin raw regex literals prevented the script markers from matching. The implementation now uses scoped DOTALL regex flags and combines marker matches in source order, while retaining the pinned upstream marker syntax and mode inference. The correction has a mixed WebJS/JS ordering regression and awaits CI.


## 2026-12-03 WebJS terminal semantics

The pinned upstream pattern @webjs:([\\w\\W]{5,}) is greedy and captures through the end of the expression. Therefore WebJS is terminal in the combined expression; a later-looking marker is part of the WebJS payload, not a separate stage. The stage-parser regression now tests inline JS before the terminal WebJS segment.

## 2026-12-03 Rhino java.getString HTML4 scalar decoding

The Rhino `java.getString()` callbacks now apply the pinned Legado scalar HTML4 entity decoding after rule evaluation, both for the current AnalyzeRule document and the overload receiving explicit content. `java.getStringList()` remains unchanged and does not decode list items. Regression coverage checks current-content scalar decoding, explicit-content scalar decoding and raw list values. This is a bounded bridge-parity correction; it does not imply full AnalyzeRule object or JS/WebJS selector parity.


## 2026-12-03 getElement/getElements typed-result handoff

Pinned upstream AnalyzeRule distinguishes element selection from string extraction. The app now keeps JSONPath values and JsoupXpath node objects in an additive typed result model until the Rhino host boundary. CSS continues through the safe element wrapper and regex element selections retain capture groups. Legacy string consumers still receive their previous representation. The current XPath facade is intentionally narrow and does not claim all upstream JXNode methods; WebView getElement/getElements exposure remains unimplemented.


## 2026-12-03 typed dispatcher correction

The first typed-selection commit was incomplete: it added the Rhino adapters and typed evaluator entry points, but its committed dispatcher still used the old string result type while one regex branch passed a third typed argument. CI #4634 confirmed this compile failure before tests. The correction completes the typed result field and all CSS/XPath/JSON/regex dispatch branches. It also distinguishes an array-valued JSONPath result from a multi-match JSONPath expression and preserves explicit JSON null in the typed path.


## 2026-12-03 XPath typed-node regression fixture

The typed XPath production adapter compiled in #4635. The test task then stopped because the expected HTML string in the new test used an invalid extra escaping layer. The fixture is corrected with a Kotlin raw triple-quoted string; #4635 provides no test-pass or APK evidence.


## 2026-12-03 JSON collection expansion and JX_TEXT node-kind correction

The previous typed JSON implementation preserved a selected collection-root array as a single value. This broke upstream bookList behavior: selected arrays such as `$.data` are expanded into individual records, while nested arrays inside each record remain native list values. Explicit JSON null is retained in the typed model. JsoupXpath uses the synthetic tag name `JX_TEXT` for XPath text() results; this pseudo-element must be classified as a text node rather than a normal element. CI #4636 confirmed both compatibility defects; the new corrections await validation.


## 2026-12-03 JSON collection regression test correction

CI #4637 confirmed the prior imported JSON source and XPath pseudo-text regressions passed. One new test still expected `$.books` to produce one array item, contradicting Legado's collection-root expansion behavior. The test now expects two object rows. The Android/Rhino gates were skipped because the contract test task stopped on that assertion.


## 2026-12-03 Rhino collection facade integration

The app-side compatibility wrapper must preserve the collection methods used by imported Legado scripts: size/get/toArray, bracket indexing and length, while keeping CSS sibling context. CI #4638 passed contract tests but failed app compilation because the wrapper declaration order, visibility and runtime fallback return types were inconsistent. These are host integration defects, not parser failures.


## 2026-12-03 XPath Rhino accessor and scalar typing

The Rhino facade's Boolean accessors are Java methods, not JavaScript boolean properties. CI #4639 confirmed the rest of the app unit tests passed; the single failing assertion is corrected to call `isElement()` and `isText()`. The next increment extends the facade to preserve XPath string/number/boolean/date scalar categories and their underlying scalar value instead of relying only on the string representation.


## 2026-12-03 JsoupXpath scalar value adapter note

The pinned JsoupXpath JXDocument converts numeric XPath results to Long for integer values and Double for decimal values before creating JXNode. `JXNode.value()` dispatches according to those types. Its `asDouble()`/`asLong()` methods use strict casts, so the host wrapper converts the captured Number value rather than calling a mismatched accessor. The function registry includes `not()` but not XPath `boolean()`.

## 2026-12-03 JXNode numeric scalar correction

The earlier assumption that JXDocument produces Integer-backed JXNode results was incorrect. Its selN() converts integer-valued XValue results through XValue.asLong() and stores Long; decimal results are stored as Double. JXNode.value() then calls the matching asLong()/asDouble() method. The app therefore retains value() for parser-produced nodes and avoids calling asDouble() directly on Long-backed nodes.


## 2026-12-03 AnalyzeRule getElement/getElements return semantics

Pinned `AnalyzeRule.kt` at `330e606c4d57e08adc056ff8ab7a4132c784da9` confirms distinct contracts:

- `getElement()`: applies `SourceRule.makeUpRule()`, dispatches Regex to the first match's capture list, WebJS to a JSON object, JS to its raw result, JSONPath to `getObject()`, XPath to a `List<JXNode>`, and JSoup to an `Elements` collection. If a replacement suffix exists, it replaces against the string form of the whole result after the stage.
- `getElements()`: dispatches Regex to a list of capture lists, WebJS to a list of maps, JS to its result, JSONPath to `getList()`, XPath to a list of JXNode, and JSoup to Elements. It does not call `makeUpRule()` and does not apply the scalar replacement suffix. The final result is normalized to a list.
- Consequently, getElement() must not be implemented as the first item of getElements(). JSON getElement() must preserve a selected root array as one native value, while JSON getElements() expands only list results and returns empty for scalar selections.


The app-side getElement adapter is being aligned with these return shapes and replacement timing, but its `SourceRule.makeUpRule()` preprocessing is not yet complete: `@put` map extraction/scope writes, `@get:key`, `{{JavaScript}}` and `$1`–`$99` capture interpolation remain tracked compatibility gaps. Do not claim full getElement parity until those behaviors have bounded implementations and regression coverage.

## 2026-12-03 WebView native CSS/XPath object bridge

Compared with pinned Legado revision `330e606c4d57e08adc056ff8ab7a4132c784da9`, the WebView rule-mode object bridge now retains request-local native parser objects behind bounded opaque handles:

- CSS elements and collections delegate supported accessors, `select/selectFirst`, `children`, `parent/parents`, `next/prev/siblings`, `size/get/toArray`, and string/HTML operations to the Jsoup-backed wrappers. This avoids browser-DOM selector semantics being substituted for the pinned Jsoup selector engine.
- XPath node `sel()` and `selOne()` execute on the original pinned JsoupXpath `JXNode`, not on a browser XPath evaluation over serialized HTML.
- Original CSS parent/ancestor information is recovered from the source response document. `setContent()` invalidates CSS/XPath handles from the previous document.
- `getElements()` performs `putRule(sourceRule.putMap)` assignment writes without `SourceRule.makeUpRule()` interpolation or scalar replacement, matching the pinned method boundary.

CI #47099969710 passed for commit `ac28fabb15c07c1052a45f32fd4ccb684a43187c` (contract tests, 269 app unit tests with 4 skipped, bounded Rhino host tests). The bridge is still a bounded adapter, not concrete upstream `Elements` / `JXNode` JVM objects exposed directly to JavaScript. Full `{{JavaScript}}` preprocessing, complete capture-reference handoff, and full ordered JS/WebJS stage execution remain open.

## 2026-12-03 WebView SourceRule capture-reference handoff

Pinned `SourceRule.makeUpRule()` capture-reference handling is now partially mirrored in the WebView `getElement()` path:

- The JS facade forwards `window.result` through a bounded JSON argument to native `getElement()`.
- When the previous result is a list of strings/nulls, `$n` resolves by list index. A non-list result preserves literal `$n`; an out-of-range list index contributes an empty string.
- `getElements()` deliberately does not perform this preprocessing, matching pinned `AnalyzeRule.getElements()`.
- `@put` writes and `@get` variable reads are already handled in the WebView context; nested rule interpolation is supported for selector rules. `{{JavaScript}}` still fails closed because the isolated WebView service has not yet been wired to the pinned Rhino AnalyzeRule expression host.

Core CI #47103102662 passed on `1f1cd85a572f5ffbd0dc79e8bbbc53d4cfd08e14` (529 contract tests, 271 app tests with 4 skipped, bounded Rhino host tests); workflow lint #47103102725 passed. This is partial SourceRule preprocessing parity, not full `makeUpRule()` parity.


## 2026-12-03 WebView interpolation host correction

A temporary WebView-side `eval()` expansion for `{{JavaScript}}` was removed. It executed expressions in the Android WebView JavaScript engine, not the pinned Legado Rhino AnalyzeRule host, so it did not satisfy upstream semantics and could produce different globals/results. `SourceWebViewAnalyzeRuleContext.prepareRule()` remains fail-closed with an explicit unsupported-host error for JavaScript interpolation. Do not count `{{JavaScript}}` compatibility as implemented until an isolated, bounded callback reaches the pinned Rhino host with the correct source scope and request bindings. The nested regex capture-list handoff and `$1`–`$99` behavior remain separate and are not reverted by this correction.


## 2026-12-04 WebView JavaScript interpolation result conversion

Pinned `AnalyzeRule.SourceRule.makeUpRule()` inserts no text when the Rhino expression result is null. For any other result, including Rhino Undefined, it appends the result's string representation. The WebView callback adapter now uses strict JavaScript null comparison so Undefined becomes the literal `undefined`. Regression tests exercise the actual pinned Rhino runtime, typed previous-result restoration and exception propagation. This closes only the null/undefined conversion discrepancy; it does not establish complete AnalyzeRule model, Android WebView IPC or source-runtime parity.


## 2026-12-04 AnalyzeRule collection normalization and isEmpty bridge

At pinned revision `330e606c4d57e08adc056ff8ab7a4132c784da9a`, `AnalyzeRule.getElements()` removes null and Rhino `Scriptable.NOT_FOUND` entries from its final list result. The WebView host now filters top-level null collection entries while retaining nested null JSON properties; `getElement()` preserves a selected scalar JSON null. The WebView JavaScript facade exposes `.isEmpty()` on hydrated arrays and CSS collections, with CSS collection calls delegated to the native request-local collection. Focused tests are pending Core CI; no real WebView IPC/device behavior is claimed.


## 2026-12-04 WebView synchronous network helper batch

The pinned `WebJsExtensions` exposes synchronous `java.ajax`, `java.connect`, `java.get`, `java.head` and `java.post` in addition to Promise helpers. The isolated WebView Java bridge now routes these calls through the request-correlated foreground RPC path; waits occur only on the JavaScript-interface worker thread, are cancelled with their owning WebView request, and use bounded arguments/results plus a network-specific deadline. The request factory parses `connectAwait` with the pinned AnalyzeUrl URL-option resolver (method/body/headers/timeout/redirect/retry) and honors explicit `headerMapF` replacement semantics. Jsoup-style get/head/post requests now use only their explicit header map, do not follow redirects, and fail on HTTP 4xx/5xx rather than silently returning an error body. Regression tests cover argument forwarding, URL-option parsing and header isolation. Await Core CI; no real Android WebView worker/Messenger roundtrip is claimed.


## 2026-12-04 AnalyzeUrl network parity correction after Core CI #47310523970

Core CI #47310523970 failed during Kotlin compilation because the previous edit inserted a duplicate request-factory block at the wrong anchor; no unit-test report was produced. Replaced the request factory as a complete, structured implementation. AnalyzeUrl-backed `ajaxAwait`/`connectAwait` now use the pinned zero-retry default while preserving explicit URL-option retry values. Explicit `connectAwait` headerMapF replaces source headers and automatic-login headers; when omitted, source and automatic-login headers remain. Jsoup-style get/head/post use only explicit headers plus CookieJar behavior and no automatic-login headers. Added regression coverage for these defaults and argument forwarding. A new Core CI run is required before this correction can be considered passing; real Android WebView IPC/device behavior remains unverified.


## 2026-12-04 Core CI #47311237748 test-compile correction

Core CI #47311237748 compiled production code and passed contract tests, then failed compiling the new bridge regression test because Kotlin could not infer the nullable list element type in the expected argument list. The assertion now declares `List<Pair<String, List<String?>>>` explicitly. The same upstream audit corrected the default timeout for WebJsExtensions get/head/post helpers from 30 seconds to their pinned 9000 ms; regression tests cover all three defaults and confirm no automatic-login headers are injected into Jsoup-style calls. A new Core CI run is required to validate this correction. No APK, emulator or real WebView IPC/device test was run.


## 2026-12-04 Core CI #47311754243 assertion overload correction

Core CI #47311754243 passed production compilation, contract tests and pinned Rhino dependency/source verification. The bounded host-test step then failed at test compilation because two JUnit `assertEquals` calls supplied a third message parameter in an unsupported overload. Removed the two message arguments; no production source change was required. The report artifact was not emitted because test compilation stopped before test execution. New Core CI is required to validate the correction; no APK or real WebView IPC/device validation was run.


## 2026-12-04 Core CI #47312233206 stale Jsoup login-header assertion

Core CI #47312233206 completed production compilation, contract tests, pinned Rhino artifact verification and bounded Rhino host test compilation/execution, but the app unit suite had one failure: 322 tests ran, 1 failed and 4 were skipped. The failing test `SourceWebViewRpcStructuredHeadersTest.getAwaitCarriesJavascriptHeaderObjectThroughCodecIntoHttpRequest` still expected automatic-login headers on `getAwait`. The pinned WebJsExtensions implementation parses only the explicitly supplied Jsoup header map and calls the Jsoup helper; it does not inject the source's automatic-login header map. Updated the regression to assert explicit headers are retained, source headers are absent and automatic-login headers are empty. Workflow lint for the same commit passed. This test-only correction needs a fresh Core CI; no APK assembly, emulator or actual Android WebView IPC/device test was run.


## 2026-12-04 WebJsExtensions timeout and header argument details

At pinned revision 330e606c4d57e08adc056ff8ab7a4132c784da9, the WebJsExtensions helpers use a 9000 ms default for ajax/connect/get/head/post. The async dispatcher converts timeout strings with toLongOrNull() / toIntOrNull(); invalid numeric text therefore becomes null and uses the default. The Jsoup get/head/post helpers require a non-null header argument, but parse it with fromJsonObject<Map<String, String>>().getOrNull() ?: emptyMap(), so malformed JSON yields an empty header map. Keep this distinct from AnalyzeUrl connect's optional headerMapF replacement semantics.


## 2026-12-04 structured header primitive coercion

The pinned WebJsExtensions parses Jsoup helper headers through Gson Map<String, String>. Gson coerces primitive number/boolean values to strings (for example 123 to "123", true to "true"); null and nested JSON values are not valid string header values. The local RPC header parser now mirrors that primitive coercion and has regression coverage. This is distinct from malformed header JSON, which the upstream Jsoup helper falls back to an empty map.


## 2026-12-04 WebView getString unescape overload parity

The pinned `RssJsExtensions` exposes both `getString(rule, content, isUrl)` and the distinct `getString(rule, unescape)` overload. The WebView bridge previously treated a Boolean second argument as content text, which could return a misparsed result. The native AnalyzeRule adapter now honors the Boolean as the final HTML4-unescape switch, and the JS facade routes Boolean arguments separately while preserving the current request's capture-reference context. Contract tests cover enabled and disabled entity decoding. Await Core CI; this remains host-level validation, not Android WebView IPC/device acceptance.
## 2026-12-04 inherited RssJsExtensions UI method contract

The pinned upstream source file is app/src/main/java/io/legado/app/ui/rss/read/RssJsExtensions.kt at revision 330e606c4d57e08adc056ff8ab7a4132c784da9. Its JavaScript-exposed methods are:
- searchBook(key: String, searchScope: String? = null)
- addBook(bookUrl: String)
- showPhoto(src: String)
- open(name: String, url: String? = null, title: String? = null, origin: String? = null)

open dispatches only the named routes login, sort, rss, search, and explore. The app-side WebView bridge now forwards these actions through request-correlated, bounded host events and validates route names and payloads. The app has not yet implemented foreground consumers for these actions; the event layer therefore reports unsupported behavior rather than silently claiming success. This is not full RssJsExtensions parity.


## 2026-12-04 RssJsExtensions addBook scoped host consumer

The pinned addBook(bookUrl) method now has one bounded host implementation in SourceBookActivity: it adds only the exact book already open in that Activity, and only when the event source ID also matches. The callback reuses the app's existing FavoriteBooks persistence. Cross-book/cross-source requests fail closed. Other inherited UI methods remain transport-only or unsupported until their actual host destinations and parameter behavior are implemented.


## 2026-12-04 RssJsExtensions search routing contract

Pinned `RssJsExtensions.searchBook(key, searchScope)` forwards the scope string to `SearchActivity.start`. Upstream `SearchScope` encodes a single source as `displayName::bookSourceUrl`, group scopes as comma-separated exact group names, and an empty or unresolved scope as all enabled sources. Pinned `open("search", url, title, origin)` uses `title` as the keyword; when `origin` resolves to a book source it performs source-scoped search, otherwise it falls back to the current/global search scope. The host now maps these two actions to SourceSearchActivity and applies the source/group scope before rendering source tabs. This does not implement the remaining RSS, login, sort, explore, or photo UI routes.


## 2026-12-04 pinned RssJsExtensions open(explore) semantics

At pinned commit `330e606c4d57e08adc056ff8ab7a4132c784da9a`, `open("explore", url, title, origin)` requires a nonblank `url`; resolves `origin` with `bookSourceDao.getBookSource(origin)` and falls back to the current source cast as BookSource; then launches ExploreShowActivity with `exploreName=title`, `sourceUrl=resolvedSource.bookSourceUrl`, and `exploreUrl=url`. ExploreShowViewModel reads that exact URL and passes it to WebBook.exploreBook. The direct route does not gate on `enabledExplore`. The host now preserves the custom URL at the engine boundary and provides a paginated bounded results Activity. Source enabled-state remains guarded locally. Upstream category tabs, read-record merge, source book-type behavior and add-loaded-books-to-bookshelf actions remain unimplemented.


## 2026-12-04 Core CI #4840 Explore route validation note

The custom explore URL engine/service changes passed the contract test step in Core CI #4840. The run then stopped at app production compilation because a test-only origin resolver file was placed in the production source set. No evidence of app unit test, Rhino host test, APK, or real WebView IPC success was produced. The file is moved to the app test source set for the next run.


## 2026-12-04 WebView host UI routes — consumer boundaries

The current branch does implement foreground consumers; the earlier blanket statement that all UI actions were transport-only is superseded. On the book-detail screen, `showPhoto`, exact-current-book `addBook`, `searchBook`, `open(search)`, Login UI v2 `open(login)`, and custom-URL paginated `open(explore)` are wired. The photo preview uses absolute credential-free HTTP(S), a full-screen black image surface and the existing source-isolated bounded cover loader.

The search-screen consumer is now being added with exact enabled-source validation, search/explore/login-v2 routing, photo preview and addBook limited to an exact result visible in the current search snapshot. The pinned upstream `sort` and `rss` cases require RSS source/article models and screens; because this client does not yet contain those models, they remain fail-closed rather than being routed to an unrelated screen. Legacy login and `upConfig` remain unsupported.


## 2026-12-04 SourceSearchActivity inherited UI method consumer

The search screen now installs a host event listener. `searchBook` preserves its scope string; `open(search)` maps title to keyword and origin to the upstream source scope; `open(explore)` passes the explicit URL and origin into the existing paginated route; `open(login)` is restricted to Login UI v2; `showPhoto` uses the bounded source-scoped image loader; and `addBook` is restricted to an exact candidate currently visible in search results. These new foreground consumers are covered by pure route-policy unit tests but await Core CI. RSS/sort and upConfig remain unsupported.


## 2026-12-04 Search/explore screen host-action parity update

Pinned UI methods are now consumed on three app screens:

- SourceBookActivity: exact current-book addBook; showPhoto; searchBook/open(search); Login UI v2 open(login); custom-URL paginated open(explore).
- SourceSearchActivity: source-validated searchBook/open(search)/open(explore)/Login UI v2/showPhoto; addBook only when the exact source/book pair exists in the current visible search snapshot.
- SourceExploreActivity: source-validated searchBook/open(search)/open(explore)/Login UI v2/showPhoto; addBook only for a candidate in the loaded exploration result pages.

Core CI #4842 passed the search-screen implementation and Core CI #4843 passed the explore-screen implementation. Both ran integration contract tests, app unit tests, pinned Rhino artifact/source verification, bounded Rhino host tests and report upload. Workflow lint #659/#660 passed. Neither CI assembled an APK or verified Android WebView/Messenger IPC.

The pinned upstream `sort` and `rss` branches remain unsupported because the client has no RSS source/article models or reader. Legacy login WebView and `upConfig` also remain unsupported. Do not claim complete inherited UI extension parity.


## 2026-12-05 WebView java.toNumChapter compatibility increment

- Core CI #4856 (run 47396287405) passed on `dd4bb9dbc9bbcb5eccdfb1c4bdd5e7933a8408f0`: integration contract tests, production Kotlin compilation, pinned Rhino artifact checksum verification, extension-source restoration, bounded Rhino host tests and report upload. Despite the historical `assemble-debug` job name, this workflow did not assemble an APK or validate Android WebView/Messenger IPC or a physical device.
- Added the pinned `JsExtensions.toNumChapter(String?)` helper to the allow-listed source Java helper and exposed it through the Android `@JavascriptInterface` bridge. The implementation follows pinned `AppPattern.titleNumPattern` and `StringUtils.stringToInt/chineseNumToInt` behavior, including full-width normalization and the upstream `-1` fallback for unsupported numerals.
- Added regression coverage for Arabic/Chinese/financial numerals, full-width digits, whitespace, unmatched text, embedded chapter matches, null and bridge delegation. Await fresh Core CI; no APK, real WebView IPC or device acceptance is claimed.


## 2026-12-05 WebView Java time-format overload parity

Pinned Legado `JsExtensions` exposes `timeFormat(Long)` and `timeFormatUTC(Long, String, Int)`. The safe helper already had numeric timestamp formatting, but the Android `@JavascriptInterface` bridge exposed only String timestamp overloads. Added the upstream Long overloads while retaining the existing String overloads for compatibility, with regression coverage for epoch-zero formatting and equivalence between overloads. This is a focused Java bridge signature correction; await Core CI and do not infer real Android WebView JavaScript overload dispatch or device acceptance from host tests.


## 2026-12-05 WebView synchronous ajax signature parity

At pinned revision `330e606c4d57e08adc056ff8ab7a4132c784da9`, `WebJsExtensions.ajax(url, callTimeout: Int = 9000)` uses an integer millisecond timeout. The host bridge now mirrors the two-argument `Int` signature rather than exposing `Long`; a JVM contract test guards the reflected method type and verifies timeout forwarding. This is API-signature parity only, not validation of actual Android WebView JavaScript dispatch.


## 2026-12-05 WebView RPC timeout integer-width parity

At pinned Legado revision `330e606c4d57e08adc056ff8ab7a4132c784da9`, `ajaxAwait` parses its explicit timeout with `toLongOrNull()`; `connectAwait`, `getAwait`, `headAwait`, and `postAwait` parse with `toIntOrNull()`. The RPC request factory now preserves that per-method distinction. Malformed text and values outside the respective numeric type fall back to the pinned 9000 ms helper default; values that parse successfully still pass through the client's existing 1–120000 ms safety bound. Regression tests cover the Long-versus-Int overflow boundary and valid Int timeout forwarding. This is host-level request-factory validation only; Android WebView/Messenger IPC and device behavior remain unverified.


## 2026-12-05 WebView readTxtFile charset detector parity

Pinned Legado EncodingDetect.getEncode(bytes) calls its ICU-derived CharsetDetector and falls back to UTF-8; readTxtFile(path) then decodes the original bytes with that charset. The local source-private download reader now honors explicit charset arguments, recognizes UTF-8/16/32 BOMs, uses Android platform ICU charset detection for no-BOM data, and falls back to UTF-8 if no match is returned. It deliberately preserves the BOM code point in the resulting String, matching upstream's direct String(bytes, charset) conversion. Unit tests inject the detector to verify GBK and deterministic fallback without depending on Android framework stubs. The platform ICU adapter is compile-checked but not yet device-validated. The general upstream getFile() mapping to external cache is still not implemented; the local source-isolated namespace remains a security boundary.


## 2026-12-05 WebView charset detector and online import correction

The Android SDK compile failure in Core CI #4861 confirmed that android.icu.text.CharsetDetector cannot be used from this project. The client now vendors the eight ICU-derived Java files from pinned Legado revision 330e606c4d57e08adc056ff8ab7a4132c784da9, retaining the byte-array detection implementation and removing only the unused ParcelFileDescriptor overload/AndroidX annotations. Original per-file copyright headers remain; Unicode/ICU licenses and the local modification notice are in third_party/legado/icu4j. Online importScriptAwait now requests response.bodyBytes, decodes them with the shared detector, and uses a versioned source-scoped cache key. This restores the upstream downloadFile -> readTxtFile encoding path more closely; fresh Core CI and actual device/WebView validation are still required.


## 2026-12-05 explicit readTxtFile charset semantics confirmed

Pinned `JsExtensions.readTxtFile(path, charsetName)` at revision 330e606c4d57e08adc056ff8ab7a4132c784da9 directly returns `String(file.readBytes(), charset(charsetName))`; it does not run BOM detection when the caller supplies a charset. Thus an explicit charset overrides a BOM prefix, and those bytes are interpreted using the explicit charset. Core CI #4862 exposed a fixture that incorrectly expected a UTF-8 BOM to become U+FEFF while the payload was decoded as GBK. The test expectation is corrected to the exact Java String(bytes, GBK) behavior; the production decoder already follows upstream. General `getFile()` path mapping and exact AnalyzeUrl type/suffix behavior remain open.

 
## 2026-12-05 AnalyzeUrl file download default and suffix rules

Pinned `JsExtensions.downloadFile(url)` creates `AnalyzeUrl(url, source, coroutineContext)` without an explicit retry override; `AnalyzeUrl.retry` therefore defaults to zero. `importScript(path)` uses `cacheFile(url)` for HTTP paths, and `cacheFile()` invokes this same `downloadFile()` implementation. The downloaded file suffix is `analyzeUrl.type ?: UrlUtil.getSuffix(url)`. `UrlUtil.getSuffix()` first removes URL-option metadata via `CustomUrl`, then strips query and fragment, takes the last path segment suffix, accepts only 1–5 ASCII alphanumeric characters, and otherwise returns `ext`. The local WebView async download/import policy now matches these defaults and has regression coverage. The upstream `downloadFile()` also accepts base64 data URIs through `AnalyzeUrl.getByteArrayIfDataUri()`; local async download currently remains HTTP(S)-only. The synchronous inherited `JsExtensions` file helpers are also not yet fully surfaced in the local bridge.


## 2026-12-05 synchronous JsExtensions file ABI comparison

Pinned JsExtensions exposes synchronous `downloadFile(url)`, deprecated `downloadFile(content,url)`, `cacheFile(url[,saveTime])`, `importScript(path)`, `readTxtFile(path[,charset])`, and `deleteFile(path)`. The WebView bridge now exposes these signatures. `downloadFile`/network `importScript`/cacheFile run through the request-correlated foreground transport; local read/delete operate only on the source-private download namespace. `cacheFile` saveTime is measured in seconds and zero means no expiry, matching CacheManager. Base64 data-URI download is supported for the pinned Base64 form with bounded payload size and URL-option type handling. The upstream ZIP/7z/RAR archive helpers and archive text readers remain open. The broader upstream getFile() external-cache-parent mapping is deliberately not copied because it would widen cross-source file access.


## 2026-12-05 Core CI #4865 test typing correction

The synchronous file helper implementation compiled as production Kotlin, and integration-contract tests passed. Core CI #4865 stopped at app unit-test compilation because the expected RPC call list in the new bridge contract test lacked an explicit nullable generic type. The test now uses `List<Pair<String, List<String?>>>`; production behavior is unchanged. A fresh Core CI run is required.


## 2026-12-05 Base64 AnalyzeUrl data URI compatibility

Pinned Legado `AnalyzeUrl.getByteArrayIfDataUri()` accepts `data:...;base64,...` and returns decoded bytes through `getInputStreamAwait()`; non-Base64 data URLs are not decoded by that method. The WebView sync/async downloadFile dispatch now handles this form before HTTP URL resolution, uses the source-private download store, and honors the trailing AnalyzeUrl URL-option `type` override. The decoder tolerates Base64 whitespace, rejects malformed payloads and caps encoded input at 512 KiB / decoded data at 384 KiB to keep synchronous Messenger/Binder requests bounded. The default suffix remains `ext`, matching pinned `UrlUtil.getSuffix()` for data URLs. ZIP/7z/RAR archive helpers remain open. Await fresh Core CI and Workflow lint; no Android WebView IPC or device test is claimed.


## 2026-12-05 WebView ZIP archive helpers — partial implementation

Pinned Legado JsExtensions unzipFile() and unArchiveFile() delegate to archive extraction and return an extraction-folder path; getTxtInFolder() reads direct regular files and deletes that folder. The local implementation now returns an opaque source-scoped archive alias, extracts ZIP entries with strict path and expansion limits, aggregates direct child text files using the existing ICU-based decoder, and removes the temporary extraction folder after reading. This intentionally does not copy upstream's broader external-cache path mapping. un7zFile and unrarFile remain fail-closed; the upstream native library has not yet passed complete ABI and bundled-license verification. Await Core CI; no Android WebView/Messenger IPC/device acceptance is claimed.


## 2026-12-05 WebView archive helper ABI delta

At pinned Legado revision 330e606c4d57e08adc056ff8ab7a4132c784da9, the inherited JsExtensions archive surface includes unzipFile, un7zFile, unrarFile, unArchiveFile, getTxtInFolder, getZipStringContent (2- and 3-argument forms), getRarStringContent (2- and 3-argument forms), and get7zStringContent (2- and 3-argument forms). The local bridge implements the ZIP subset only. RAR/7z remain fail-closed pending native dependency license and ABI review; see docs/licensing.md. Do not mark archive compatibility complete based on ZIP tests.


## 2026-12-05 WebView synchronous importScript data-URI compatibility

At pinned Legado revision 330e606c4d57e08adc056ff8ab7a4132c784da9, synchronous `JsExtensions.importScript(path)` distinguishes absolute URL inputs from local file paths. The local bridge previously recognized HTTP(S) only and incorrectly sent Base64 `data:` URLs to `readTxtFile()` as if they were local paths. It now routes `data:` through the existing bounded source-aware `downloadFile` RPC, then reads the returned opaque source-private path with the shared text decoder. A bridge regression covers RPC dispatch and source-private read. Non-Base64 data URLs and other upstream absolute schemes remain unsupported unless separately verified.


## 2026-12-05 synchronous importScript data-URI regression test correction

Core CI #4885 confirmed the bridge production source compiled and the integration contract suite passed, but app unit-test compilation failed on nullable generic inference in the new `importScript(data:)` RPC assertion. The expected call list now has an explicit `List<Pair<String, List<String?>>>` type. Await a new Core CI before claiming validation; no APK or real WebView/Messenger/device test was performed by #4885.


## 2026-12-05 WebView override-URL capture — host adapter boundary

Pinned BackstageWebView semantics intercept a main-frame navigation whose complete target URL matches `overrideUrlRegex`, stop that navigation, and return the URL. The local WebView service now implements this inside its source-isolated nested-WebView lifecycle and exposes `webViewGetOverrideUrlAwait(...)` as a Promise adapter with a bounded full-match regex policy. It does not yet expose the exact synchronous upstream `webViewGetOverrideUrl(...)` ABI; do not mark that overload as complete. Core CI #4897 and Workflow lint #714 passed on HEAD `88bda40874093d05ef9b602600f8ee9fd26f2f15`; these host tests do not validate Android WebView callbacks, JavaScript-interface dispatch, Messenger IPC or device behavior. The bounded host-side `ajaxAll` / `ajaxTestAll` bridge has since been added and passed Core CI #4924. Remaining WebView gaps include batch URL-option `webView=true`, embedded default-selector URL expressions, full raw OkHttp Response/Request metadata, exact synchronous override-URL ABI review, verification-code UI integration and real Android WebView/Messenger/device validation.


## 2026-12-05 WebView ajaxAll / ajaxTestAll host parity

At pinned revision \`330e606c4d57e08adc056ff8ab7a4132c784da9\`, \`JsExtensions.ajaxAll(urlList, skipRateLimit)\` creates one AnalyzeUrl per URL and returns ordered \`StrResponse[]\`; \`ajaxTestAll(urlList, timeout, skipRateLimit)\` additionally passes the explicit timeout as AnalyzeUrl \`callTimeout\` and invokes \`getStrResponseAwait(isTest = true)\`. The local bridge now implements both signatures through a bounded synchronous RPC batch path. It preserves result ordering, applies the source's concurrent-rate policy unless \`skipRateLimit\` is true, and keeps request count, concurrency and Messenger payloads bounded.

URL-option \`timeout\` is now represented as a read-timeout override, separate from \`callTimeoutMillis\`; this preserves the pinned distinction between AnalyzeUrl's URL option and the \`ajaxTestAll\` constructor argument. The supported batch URL pipeline uses the shared \`SourceHttpGateway\` and bounded source Rhino runtime for \`@js\`, URL-option \`js\` / \`bodyJs\`, and \`type\` binary-to-hex conversion. The test-mode error response follows the upstream synthetic \`200 OK\` and negative \`callTime\` convention.

This is partial host compatibility, not full WebView parity. Embedded default-selector URL expressions and URL-option \`webView=true\` remain fail-closed in the batch path; the \`StrResponse.raw()\` object is a JavaScript facade rather than a real OkHttp \`Response\`, with simplified Request metadata. Core CI #4924 and Workflow lint #741 passed on commit \`71cfaf25\`; these workflows do not assemble an APK or verify Android WebView callbacks, JavaScript-interface overload dispatch, Messenger IPC, emulator behavior or API 28+ physical-device acceptance.


## 2026-12-05 synchronous webViewGetOverrideUrl ABI parity

Pinned `JsExtensions.kt` at revision `330e606c4d57e08adc056ff8ab7a4132c784da9` exposes synchronous `webViewGetOverrideUrl(html, url, js, overrideUrlRegex)`, a five-argument overload adding `cacheFirst`, and a six-argument overload adding `delayTime: Long`. The method rejects main-thread use and blocks on a dedicated BackstageWebView until a matching main-frame navigation is intercepted or its navigation timeout expires. The local bridge now exposes the same overload family and sends a synchronous foreground RPC; the engine dispatches it over the already-active parent's dedicated nested-child IPC channel to avoid the ordinary request-queue deadlock. The child retains source-scoped cookies and origin-filtered headers, bounded regex/delay, cancellation and CookieJar acknowledgement. When no override URL is matched, the child must not return the initial page's outerHTML; it waits for interception/timeout as the pinned helper does. Host bridge regression tests are added. Await fresh Core CI and Workflow lint; this does not establish actual Android WebView JavaScript-interface or Messenger IPC behavior.

## 2026-12-05 StrResponse.raw() OkHttp metadata parity

Pinned Legado `StrResponse.raw()` returns the actual OkHttp `Response`; its Request and response-chain methods are not placeholders. The batch WebView facade previously returned null for `networkResponse()`, `cacheResponse()`, and `priorResponse()`, hard-coded timestamps to zero, and reused only flattened top-level request metadata. The host now snapshots the immutable OkHttp response chain before closing the response body and transports bounded metadata through the StrResponse record. The JS facade rebuilds nested read-only response/request views and exposes final-hop URL/method/headers/body metadata, response headers/status/protocol, body length/type, and send/receive timestamps. The snapshot depth is capped to prevent unbounded recursive Messenger payloads. Regression coverage includes a real local HTTP redirect and nested batch serialization. This remains a facade, not a live OkHttp Response or ResponseBody; streaming/socket APIs are intentionally not exposed. Await Core CI and lint.


## 2026-12-05 batch URL-option webView=true regression clarification

The earlier ajaxAll / ajaxTestAll status paragraph saying URL-option webView=true is unsupported is superseded: the current SourceWebViewBatchExecutor supplies a nested WebView adapter from the active parent session, and SourceHttpGateway routes WebView URL options through it. GET and POST routing are covered by SourceWebViewBatchExecutorTest; the GET fixture now also asserts webJs and webViewDelayTime forwarding. This is not proof of device-side WebView behavior. Embedded selector-template compatibility, verification-code UI, live OkHttp ResponseBody APIs, archive RAR/7z and API 28+ device validation remain open.


## 2026-12-05 verification dialog compile correction

The verification-code dialog uses Android `EditText.isSingleLine`; a first compile attempt incorrectly used `singleLine` and was rejected by Core CI #4943 before app tests. The property typo is corrected in the following commit. This does not validate WebView JavaScript-interface dispatch or the foreground RPC on device.


## 2026-12-05 AnalyzeRule nested-rule prefix parity

At pinned revision `330e606c4d57e08adc056ff8ab7a4132c784da9`, `SourceRule.isRule()` recognizes `@`, `$.`, `$[`, and `//`, but not an arbitrary leading `/`. Local `{{...}}` interpolation classification now matches those prefixes, with a regression for JavaScript regex-literal expressions. This is a narrow host semantic correction; broader AnalyzeRule and WebView runtime parity remain incomplete.


## 2026-12-05 WebView startBrowser foreground UI increment — pending CI

- Added the pinned `JsExtensions.startBrowser(url, title[, html])` bridge overloads as a request-scoped foreground action. The detail, search and explore hosts now open the existing source-isolated WebView login surface in a generic browser mode, preserving the source CookieJar and source request headers.
- The host action accepts only credential-free HTTP(S) URLs, caps URL/title/preloaded HTML sizes, and rejects script/data schemes. Preloaded HTML is loaded with the requested URL as its base; normal requests load the URL. The browser mode provides back navigation and a completion action, and saves source cookies on exit.
- Added bridge ABI and host-action policy tests. This is only the non-blocking `startBrowser` overload family; `startBrowserAwait` result/refetch semantics remain open. Await fresh Core CI; no Android WebView/Messenger/device acceptance is claimed.


## 2026-12-05 Core CI #4946 test typing failure

The pinned getVerificationCode(imageUrl) bridge contract compiled in production, but Core CI #4946 failed compiling its app unit-test assertion because Kotlin could not infer the nested nullable list type. The expected RPC call fixture now explicitly uses List<Pair<String, List<String?>>>. This does not alter the upstream ABI or production behavior. The next Core CI must validate the correction.


## 2026-12-05 AnalyzeRule regex-literal test expectation correction

The local nested-rule classifier matches pinned SourceRule.isRule() prefixes. Core CI #4947 exposed a bad regression expectation: a JavaScript interpolation result is fed back into selector parsing, not returned as final text. The test now uses a selector-valued JS result (p@text) and checks both the captured expression and final text. This does not change the pinned upstream behavior or production implementation; fresh CI is required.

## 2026-12-05 WebView startBrowserAwait end-to-end increment — Core CI #4949 passed; device validation pending

- Added the three pinned startBrowserAwait(url, title[, refetchAfterSuccess[, html]]) bridge overloads and a rule-mode JavaScript facade that hydrates the returned JSON into the existing StrResponse facade.
- Added a request-correlated foreground browser-await callback. The existing source-isolated login/browser Activity now returns the final HTTP(S) URL and rendered outerHTML when the user taps 完成, flushes WebView cookies and merges the final URL's cookies into the selected source CookieJar before resuming the blocked RPC.
- Browser dismissal, Activity destruction, parent RPC cancellation and continuation cancellation terminate the wait and close the pending browser UI. Browser UI use is serialized; same-source/same-origin default-refetch requests share a flight, and followers skip a second UI and refetch.
- Default refetchAfterSuccess=true with no supplied HTML now uses the original URL through SourceHttpGateway with useWebView=false and the pinned zero-retry default. Explicit non-refetch and supplied-HTML calls return the browser page as a StrResponse-shaped record.
- Added host tests for overload argument/default parity, JavaScript facade wiring, same-origin flight coalescing and forced ordinary-HTTP refetch despite a webView=true URL option. Browser HTML and serialized StrResponse payloads are bounded to protect Messenger/Binder transactions.
- Core CI #4949 and Workflow lint #766 passed on commit 9b4d8abc. Core CI completed contract tests, production Kotlin compilation, app unit tests, pinned Rhino artifact/source verification, bounded Rhino host tests and Debug APK assembly. Android WebView JavaScript-interface dispatch, Messenger IPC, API 28 emulator/device behavior and real-site verification remain unverified.

## 2026-12-05 WebView startBrowserAwait verification-flight parity follow-up — pending validation

Pinned upstream `SourceVerificationHelp.kt` uses a per-source-type, per-source-key, canonical HTTP-origin flight key after removing the `AnalyzeUrl.paramPattern` URL-option suffix. Concurrent followers wait up to five minutes. A completed browser flow makes followers skip the UI and refetch; ordinary failures are shared; cancellation/interruption abandons the flight so followers may retry. All browser UI flows are serialized by one lock.

The next local increment now passes `BookSource.sourceType` through the foreground callback, canonicalizes the URL with OkHttp after stripping URL options using the shared `LegadoUrlResolver` separator, and models the three upstream outcomes (completed, retry-after-abandonment, shared failure). Regression tests cover source type separation, URL-option stripping, successful coalescing, shared failures, cancellation retry and UI serialization. This follow-up batch is not yet committed or tested by CI.

## 2026-12-05 WebView browser-await host coverage expansion — pending CI

The reader chapter-content engine and the source-catalog exploration host now receive a source-scoped SourceWebViewHostEventListener, in addition to search, explore and book-detail hosts. The reader and catalog hosts validate the active source before forwarding getVerificationCode, startBrowser and startBrowserAwait to the existing cancellable foreground UI. This closes the gap where a chapter content rule or catalog exploration rule could invoke a browser helper while its engine had no foreground listener. This host expansion is not yet covered by a successful Core CI or Android device run.

## 2026-12-05 startBrowserAwait cancellation and result parity follow-up

Pinned `SourceVerificationHelp.waitForVerification()` cancels its verification attempt when the waiting coroutine is cancelled, and the result contract rejects only an empty body. Pinned `JsExtensions.startBrowserAwait()` falls back to the requested URL when the returned URL is empty. The local browser result policy now mirrors these semantics while retaining credential-free HTTP(S) URL validation and a bounded HTML payload. The foreground RPC cancellation path also must complete the synchronous WebView waiter with a terminal error; otherwise dismissing the UI would strand the JavaScript-interface worker until the five-minute timeout. A non-cancellable terminal Messenger delivery and regression test are now included. Await the next cohesive Core CI/lint batch; no device validation is claimed.
