# Legado adapter integration gates

## Integration options

1. **In-process engine** — intended direction for a self-contained client. It requires the Legado app-layer models, persistence, initialization, rule execution environment and transitive dependencies. The book/rhino Android libraries alone are not the full source engine.
2. **Legado app HTTP API** — requires a separately installed/running Legado app with its Web service enabled; it is a service integration, not an embedded engine.
3. **Legado ContentProvider** — requires the Legado app to be installed and provider permissions; it is not an in-process SDK.

The intended direction is an in-process adapter, subject to source, license and dependency review.

## Implemented groundwork

- Immutable upstream revision and build versions are recorded in `gradle/legado-upstream.properties`.
- `LegadoBookSourceCodec` imports single-object or array JSON exports, validates `bookSourceUrl` and `bookSourceName`, reads basic source metadata, and preserves the entire raw source object for round-trip export.
- The codec deliberately does not attempt to execute rules. Nested search/detail/TOC/content rules and JavaScript fields are retained intact for the future runtime adapter.


## Bounded source execution currently available

- The host has a CSS selector evaluator for `@text`, `@ownText`, `@html`, `@href`, `@src`, `@tag` and `@attr(name)`, plus the currently tested top-level `&&`, `||` and `%%` combination operators. This is a limited selector subset, not full Legado AnalyzeRule grammar.
- The search-result parser supports a CSS `bookList` and per-item CSS fields for name, book URL, author, cover, last chapter and intro. Combined `bookList` branches are normalized independently to element HTML before per-card parsing; scalar extraction suffixes on `bookList` are rejected rather than misread as card markup. Per-item fields support the bounded CSS suffix set above, including `@ownText` and `@tag`. Other parser types, filters, JS interpolation and complex rule chains remain unsupported unless explicitly handled by a separate adapter.
- Embedded `{{...}}` URL expressions can be evaluated through the bounded injected Rhino evaluator; `@js` URL rules and full Legado request bindings are still fail-closed.
- Book-source JSON import uses strict UTF-8 decoding and a 5 MiB byte limit. Local catalog reads and writes enforce the same limit; unknown JSON fields are retained for round-trip export.

These boundaries are intentionally explicit: an imported source can be stored even when some of its rules cannot yet be executed. A successful import is not a compatibility guarantee.

## Pinning checklist

- Record a full immutable upstream commit SHA; do not rely on a floating branch for a release.
- Review that commit's GPL-3.0 license and all bundled dependency licenses.
- Trace initialization required by source parsing and JavaScript execution.
- Trace persistence/database migrations and model serialization.
- Identify Android components and app globals that cannot be reused directly.
- List required network, parser, script-engine and coroutine dependencies.
- Build a minimal adapter proof before connecting it to host UI.

## Adapter acceptance tests

- Import/export source fixtures without losing rule fields.
- Search/detail/catalog/content parsing with deterministic HTML fixtures.
- JavaScript rule execution with a controlled test environment.
- Replacement rule ordering and scope.
- Network errors, empty results, invalid rules and cancellation map to typed engine errors.
- Page/video/catalog rules are not run against chapter text unless explicitly configured for that domain.

## Current status

The platform-neutral engine port, purification boundaries and source JSON codec are present. The Android host has a bounded Rhino evaluator with string bindings, but no complete Legado online rule runtime (AnalyzeUrl / AnalyzeRule host environment) or original Badcat UI integration yet. CI contract tests and debug APK assembly passed in [run #43707974288](https://github.com/xkszds/badcat-legado-client/actions/runs/43707974288); device installation and runtime validation remain outstanding.
## 2026-11-16: rule-mode dispatch expansion

- Added a shared Legado rule-expression dispatcher for explicit `@css:`, `@xpath:`, `@jsonpath:` / `@json:` prefixes.
- Unprefixed selectors default to CSS; unambiguous XPath (`/`, `//`) and JSONPath (`$`) expressions are inferred. Ambiguous expressions are not guessed as XPath or JSONPath.
- Search result item fields, book-detail scalar fields, TOC chapter scalar fields, and chapter-content/title scalar fields now use this dispatcher. The selector-stage adapter also infers parser modes when no explicit per-field override is supplied.
- Collection roots `bookList` and `chapterList` remain CSS element collections in this iteration. XPath/JSONPath collection-root semantics, regex extraction, JS rule execution, Legado chained rule operations, filters, variable state, and full `AnalyzeRule` behavior are not claimed.
- Tests cover default CSS, explicit XPath, explicit JSONPath, and fail-closed JS/regex dispatch, plus book-detail XPath/JSONPath fields.
- This is an incremental compatibility improvement, not complete Legado engine parity. The next gate is connecting the script runtime to the full source rule pipeline and broadening collection/pagination semantics.


## 2026-11-30 implementation status correction

This section supersedes older statements above that describe all collection roots as CSS-only or imply that no JavaScript execution is wired into stage parsers. The implementation remains bounded and is **not** full upstream AnalyzeRule/AnalyzeUrl parity.

### Current bounded parser and runtime coverage

- Collection-root dispatch in `LegadoRuleExpressionDispatcher.evaluateElements` supports CSS, XPath, JSONPath and bounded regex branches, including the supported top-level combination operators. Search/explore `bookList` and TOC `chapterList` use this dispatcher for non-JavaScript roots. Search and TOC also have script-aware parsing entry points for bounded `@js:` / `javascript:` collection results.
- Search/explore item fields and book-detail, TOC and chapter-content scalar fields dispatch among explicitly supported CSS/XPath/JSONPath modes, with bounded regex paths where configured. Script-aware parser methods can execute supported `@js:` / `javascript:` fields and embedded `{{...}}` URL/rule templates using the injected per-source script runtime.
- The platform-neutral `SourceReadingEngine` has a real deterministic integration fixture using the production `OkHttpSourceRequestClient`: search → HTTP 302 detail redirect → detail → two-page TOC → two-page chapter content. It verifies static source headers and source CookieJar propagation. This fixture currently uses controlled CSS rule fixtures; it does not prove compatibility with arbitrary imported sources or every parser mode.
- Static Legado URL option handling now covers supported HTTP methods, request body, headers, timeout, redirect preference and response charset. The app-layer real-OkHttp tests verify POST/body/header, GBK response decoding and redirect policy; a bounded Rhino `java.ajax` test reaches a loopback HTTP server through the production source HTTP gateway.
- The Android host has a bounded Rhino runtime with tested helpers for HTTP access, response metadata, cookie/source variables, Jsoup element access, digest/HMAC and selected crypto/Chinese conversion helpers. This is a controlled allow-list and source-scoped host, not an unrestricted Java environment or a claim that every upstream extension is present.
- HTTP transport applies bounded response sizes/timeouts, per-source CookieJar isolation, redirect safety and credential scoping. Automatic login headers are constrained to the source registrable domain; explicit credential-like headers are constrained to the original origin. The tested redirect-security boundary is separate from full Legado login/session UI and source compatibility.

### Still unsupported or not accepted as complete

- Full upstream `AnalyzeRule` / `AnalyzeUrl` behavior, all rule filters and chained rule semantics, all JS libraries/extensions, all `mainJs` initialization patterns, complete source-variable semantics and every request helper are not implemented.
- A parser mode passing an isolated unit test does not prove that a real third-party source using that mode works end-to-end. The current full reading-engine fixture is deterministic and CSS-based; the separate Rhino/URL-option tests exercise bounded runtime and transport behavior rather than a full real-source script pipeline.
- The uploaded 235-source corpus probe completed only 1/4 candidates, and that probe uses Python `urllib`/BeautifulSoup with copied rule snippets rather than the app engine. Public live probes also encounter website-side HTTP errors, empty results, timeouts and redirect loops.
- Full original Badcat UI integration, complete AdMark/PPRule/WebView purification, physical-device acceptance, GPL corresponding-source package and reproducible signed Release remain separate P0/P1 gates.

Latest directly relevant CI evidence: [run #46405687670](https://github.com/xkszds/badcat-legado-client/actions/runs/46405687670), code HEAD `40b40abc13befe78e2e1e42390d30aa6fe2bc872`; its contract tests, bounded Rhino tests, Debug APK build and API 28 emulator startup smoke passed. See `docs/build-status.md` for exact scope and artifact metadata.


## Book-source editing implementation (pending CI verification)

The source catalog now has an in-app editor with two modes:

- **Structured fields:** all editable fields in the pinned upstream `BookSource` model are represented, including metadata, type, grouping/order/weight, request settings, explore settings, all five core rule objects plus `ruleReview`, JavaScript/login settings, `eventListener` and `customButton`. The stable `bookSourceUrl` is displayed as read-only.
- **Advanced JSON:** the complete original source object can be edited when a field is not represented by the structured form, including fields added by future upstream versions.
- **Validation and persistence:** the editor validates the single-source JSON, known field types, source type range (0–4), rule-object shape and immutable source identity before replacing the stored record. Validation/save failures leave the dialog open and do not overwrite the stored source.
- **Round-trip preservation:** fields not exposed in the structured form are retained from the original JSON; the advanced mode is the escape hatch for those fields.

Contract tests cover the pinned upstream-only fields, malformed values, source identity changes and unknown-field retention. These changes are code-complete but remain pending the next GitHub Actions run; no build or device acceptance is claimed here.


## 2026-12-01 reader UI integration increment

The existing `SourceChapterActivity` now has a request-generation guard so a delayed response from an earlier chapter selection cannot overwrite a newer selection, and pending UI callbacks are invalidated on Activity destruction. Three-zone tap navigation is also wired into the reader: left/right edge taps scroll within the chapter and switch to the adjacent chapter only at the document boundary; a center tap toggles the reader chrome. The WebView retains native vertical scrolling and fling behavior. Pure Kotlin tests cover request ordering and tap-navigation decisions. These changes are pending CI validation and do not establish original Badcat visual parity or physical-device acceptance.


## 2026-12-01 reader chapter retry

When a chapter-content request fails, the reader status line becomes an explicit tap-to-retry action for that chapter. Retrying does not reload the TOC or silently alter timeout/retry policy. The retry callback is protected by the chapter request generation guard and is cleared after a successful render. CI validation is pending; physical-device behavior remains unverified.


## 2026-12-01 reader failure-state isolation

A failed chapter turn no longer leaves the previous chapter visible under a failure message. The reader clears prior content and pending restoration targets, binds a non-executable escaped diagnostic document to the requested chapter URL, and keeps the retry action. Failure does not write successful progress/history. Unit coverage checks diagnostic HTML escaping; GitHub Actions validation is pending.


## 2026-12-01 reader bookmark callback guard

Jump-to-bookmark now captures the active document generation and chapter URL. Both queued UI callbacks verify that the same document is still current and ready before changing scroll position, preventing a delayed bookmark jump from moving a later chapter. Existing ReaderDocumentSession stale-generation tests cover the identity guard; CI validation is pending.


## 2026-12-01 reader chapter re-selection race fix

- Selecting the chapter already displayed now invalidates any outstanding chapter request before restoring the displayed chapter's status and retry target. A late response from the superseded selection therefore cannot replace the user's latest choice.
- Added `ReaderChapterRequestGateTest` coverage for cancellation invalidation, subsequent request validity and latest-request-wins behavior. Physical-device interaction remains pending.
- This focused fix does not close full Legado compatibility, original UI/purification parity or physical-device acceptance.


## [历史/已撤销] Android VPN and default-network compatibility

> This section describes an intermediate implementation that was removed. It is not current behavior or a requirement.

- The Android host uses OkHttp's normal Android socket routing and `Dns.SYSTEM`; it does not bind source traffic to a stale `Network` or attempt to bypass a user VPN. The VPN app's per-app routing and node policy remain authoritative.
- The host declares `ACCESS_NETWORK_STATE` and records a privacy-limited network snapshot at the start of a source call: whether the active default network is a VPN, whether it advertises Internet/validation, and whether it is metered. Per-request lifecycle logs retain DNS/TCP/TLS/HTTP phase and failure type but never include source URLs, query strings, headers, cookies, bodies or credentials.
- A process-wide default-network callback evicts idle OkHttp pooled connections when Android reports default-network availability/loss/capability changes. This makes subsequent source calls establish fresh sockets and DNS lookups after VPN connect/disconnect or network handover. It does not forcibly migrate an already active socket or override VPN routing.
- HTTP/SOCKS proxy remains an explicit source-level transport option; it is separate from the device VPN. Do not set both Legado `dnsIp` and a proxy for the same request.
- Validation must cover a VPN on/off transition on an Android device or emulator with a VPN test profile, and compare the same source request before/after transition. A green emulator build without an actual VPN tunnel is not VPN acceptance.


## [历史/已撤销] 2026-12-02 network compatibility completion batch

> All project-invented VPN/default-network diagnosis, custom DNS, client rotation and adaptation described below were removed. Legado-native dnsIp and header.proxy remain supported.

The Android source transport now covers the following code-level network compatibility paths:

- Android default-network/VPN observation is process-wide. DNS lookups use the current Android `Network.getAllByName` resolver whenever an active default network exists; only the absence of an active network permits the system resolver fallback. A DNS failure on an active network is propagated rather than silently resolving outside VPN DNS policy.
- Default-network availability/loss/capability changes rotate the transport's client generation and evict idle pools. Subsequent calls create new clients/sockets and perform fresh DNS lookups; active calls are not forcibly migrated.
- Per-source `header.proxy` is extracted as a transport setting, never sent as an origin HTTP header. HTTP, SOCKS4a, and SOCKS5 routes use separate transport handling; both authenticated and unauthenticated SOCKS5 use the current-network resolver for the proxy host while preserving remote DNS for the origin hostname.
- HTTP proxy Basic authentication responds to one explicit 407 challenge only; it does not send proxy credentials pre-emptively and does not answer Digest/other challenge schemes. Proxy configuration, including credentials, is part of the client-cache identity; credential values are redacted from config string representations.
- `dnsIp` and an explicit proxy are rejected when configured together. Retry is bounded and limited to idempotent GET/HEAD transient network failures; TLS validation errors, malformed protocol responses, and POST/PUT actions are not retried.
- Deterministic local transport fixtures cover HTTP proxy forwarding, HTTP 407 Basic challenge behavior, non-Basic challenge rejection, authenticated SOCKS5 handshake/failure, unauthenticated SOCKS5 handshake/current-network proxy DNS, SOCKS4a remote hostname forwarding, proxy credential cache isolation, DNS changes and client-pool rotation.

These are source/contract-level compatibility checks. They do not prove that every third-party VPN client, proxy provider, network policy, or imported source is compatible. Real-device VPN on/off and proxy-provider acceptance remain separate gates; CI/API 28 emulator tests without an active VPN tunnel cannot close them.


## [历史阶段记录/后续已更新] Android WebView request adapter (2026-12-02)

> The initial limitations below were subsequently addressed in part by the later CookieStore, GET-header and lifecycle increments. Consult the latest dated sections at the end for current status.

The Android host now supplies a concrete SourceWebViewClient through AndroidSourceWebViewClient, backed by SourceWebViewService in the dedicated :source_webview process. The engine factory injects it by default. Requests are serialized through Messenger IPC; request and HTML payloads use app-private cache files rather than large Binder bundles.

The service imports the current source-scoped OkHttp CookieJar snapshot, navigates with WebView, runs the supplied webJs, waits webViewDelayTime, and returns the final document HTML. Source changes clear WebView cookies, WebStorage, cache, history and form data. The service retains browser-created cookies within its own process for subsequent requests by that same source.

Important compatibility and security limits are explicit rather than silently ignored:

- Browser-created cookies are not copied back into OkHttp storage. CookieManager.getCookie() does not expose enough attributes to reconstruct Domain, Path, expiry, Secure, HttpOnly and SameSite safely.
- Saved login headers, custom proxy/DNS overrides, redirect-disable mode and custom non-allowlisted headers are rejected for WebView requests because redirect credential scoping cannot be guaranteed by loadUrl/postUrl.
- Only GET and form POST are currently supported by the WebView adapter. TLS errors fail closed; only HTTP(S) navigation is allowed; file/content access, mixed content and JavaScript bridge exposure are disabled.
- The service follows Android's default network and per-app VPN routing. It does not bind to an underlying network or bypass VPN policy.

This is a concrete WebView execution slice, not full upstream Legado runtime parity or original Badcat purification. The implementation has not yet been compiled, tested, run in an API 28 emulator, or verified on the vivo device. All acceptance gates remain open until those checks are explicitly resumed.


## 2026-12-02 correction — network diagnostics superseded; WebView parity remains active

The earlier sections describing Android VPN/default-network snapshots, network-event diagnosis, active-network DNS, client-generation rotation and per-source Smart/Manual transport profiles are historical and superseded. The custom implementation has been removed. Normal transport uses OkHttp `Dns.SYSTEM` and Android's default routing. Legado's own request-level `dnsIp`/resolveIp and `header.proxy` remain supported in the HTTP request pipeline, including the existing proxy authentication and redirect safeguards.

Do not reintroduce custom VPN detection, routing judgement, bypass, diagnostics or automatic transport tuning. This does **not** mean pausing Legado book sources or WebView work.

At this point in the implementation history, POST response handoff, webJs retry behavior, CookieStore synchronization and login/custom-header handling were still open. The later dated sections below record the subsequent code changes and remaining platform limitations. Do not treat this historical paragraph as the current status. Preserve TLS certificate validation; do not copy upstream behavior that would accept certificate errors.

Cleanup commits: `b1d1a4be696da9dd1ebfb15678476a49b75ea784` and `b1f5aee9688fa56ebb2ed6650af1fd1244944a63`. No build/test/CI/device validation was run; code remains unverified.

## 2026-12-02 WebView POST handoff and script-result parity — initial stage (later sections supersede remaining gaps)

Compared against pinned upstream `AnalyzeUrl.executeStrRequest` and `BackstageWebView`:

- For WebView-enabled POST, the gateway now executes the POST through the configured source HTTP client first. This preserves the Legado HTTP request path for body encoding, source headers, saved-login origin guards, proxy, request-level dnsIp, timeout and redirect policy.
- When `followRedirects=false` and that HTTP request returns a 3xx response, the gateway returns the redirect response without rendering it in WebView, matching the upstream redirect decision.
- Otherwise the HTTP response body is handed to Android WebView with `loadDataWithBaseURL(finalUrl, html, ...)`; the POST is not replayed through `WebView.postUrl`. Cookies are snapshotted for the final response URL after the HTTP request.
- WebView execution now returns the actual `webJs` evaluation result. When no script is supplied it defaults to the document outerHTML expression. null/undefined script results are retried with the pinned BackstageWebView delay pattern, bounded by the request timeout.
- TLS certificate errors continue to fail closed rather than copying the pinned upstream's permissive SSL-error handler.

At this stage, CookieStore synchronization, GET header/login handling and response metadata remained open; the later dated sections below supersede those interim gaps. This stage was code-only and was not built or tested.

## 2026-12-02 WebView CookieStore synchronization — code staged, validation pending

- On successful WebView completion, the service reads CookieManager's cookie header for the final page URL and returns it through the bounded IPC response.
- The Android host merges that header into the matching source's CookieJar. Existing cookies keep their known Domain/host-only, Path, expiry, Secure and HttpOnly attributes when values change; cookies no longer visible for that URL are removed from that URL's applicable scope.
- New cookies, whose attributes Android does not expose, are created with host-only domain scope, the current URL path, Secure when the page is HTTPS, and session lifetime. Session cookies are held in process memory and excluded from persistent SharedPreferences serialization; source isolation is retained.
- This is deliberately conservative and not a lossless SameSite/browser-cookie model. Ambiguous same-name cookies with multiple possible values are not rewritten. No parent-domain or root-path scope is inferred for new cookies.
- A contract helper and regression tests cover attribute preservation, removal of missing applicable cookies, source/path scoping and session-cookie shape. Tests have not been run; build/CI/emulator/device validation remains pending.

## 2026-12-02 WebView GET headers and saved-login scope — code staged, validation pending

- GET navigation now passes the source's ordinary custom headers and obtains saved login headers from the same per-source login-session store used by the HTTP client.
- Explicit credential-like headers are retained only for the exact initial origin. Saved automatic login headers are limited to the source base URL's registrable domain. Cross-origin main-frame navigations are re-issued with filtered headers; User-Agent remains a WebSettings property and is not duplicated as a request header.
- Non-HTTP(S) navigation and HTTPS-to-HTTP main-frame downgrades are blocked. TLS certificate errors remain fail-closed.
- The pinned upstream GET WebView branch navigates directly with WebView and does not dispatch through the HTTP transport's proxy/dnsIp/followRedirects controls (the upstream WebView request config explicitly removes the proxy pseudo-header). The host follows that upstream boundary; POST still uses the HTTP transport first, where proxy, dnsIp, login headers and redirect policy apply.
- This improves request-header/login parity but does not make WebView a general HTTP transport. WebView redirect status/previous-response metadata and exact browser cookie attributes remain constrained by Android APIs. No build/tests/CI/emulator/device validation has been run.

## 2026-12-02 WebView session/callback isolation — code staged, validation pending

- The dedicated WebView process now flushes CookieManager before returning its cookie header, and the app process merges that state into the matching source CookieJar.
- Session cookies are retained only in the app process's source-keyed in-memory jar and are not serialized into persistent preferences; a process restart drops session-only entries as expected.
- Each completed/failed navigation now stops and destroys its WebView instance while retaining process CookieManager/WebStorage state. Callback handlers verify the current WebView identity so late callbacks from a previous queued request cannot complete or overwrite the next request.
- This is still code-only. No Gradle build, contract test, CI, API 28 emulator or physical-device validation was run.

## 2026-12-02 WebView owner-process session reset — code staged, validation pending

The IPC request now carries a random identifier scoped to the owning app process. If the main app process restarts while the dedicated WebView process survives, the service detects the changed identifier, clears its old CookieManager session cookies, destroys the old WebView instance, and re-imports the current source CookieJar snapshot. It retains WebStorage in this specific process-restart path; changing book sources still clears WebStorage/cache/history as before. This prevents stale browser session cookies from surviving a main-process restart while preserving persistent source cookies.

## 2026-12-02 WebView redirect response metadata — code staged, validation pending

- Main-frame redirect detection now records the pinned BackstageWebView response shape: final rendered page as 200/OK, plus a synthetic 302/Found prior response referencing the original navigation URL.
- POST's HTTP-first response retains its original status code, reason phrase, headers and content type across IPC and the subsequent WebView render.
- Main-frame HTTP error callbacks retain the status and available headers; the adapter leaves the reason phrase empty because Android does not provide it.
- Android WebView does not expose successful main-frame HTTP response headers or exact status/reason phrase through WebViewClient. GET therefore follows upstream's synthetic response contract rather than inventing network metadata.
- GET document charset is handled by WebView's own HTML decoding. AnalyzeUrl calls BackstageWebView without a non-default encode argument for POST, so loadDataWithBaseURL uses its upstream UTF-8 default. No custom response charset is inferred.
- Added a pure contract test for the pinned synthetic 302/Found prior-response mapping. No build/tests/CI/emulator/device validation was run.

## 2026-12-02 URL-option charset semantics — code staged, validation pending

- Pinned AnalyzeUrl's charset option is for encoding URL query and form fields; it is not an override for decoding the HTTP response body.
- SourceHttpRequest now carries this as parameterCharset, and the request factory applies it only through LegadoUrlParameterEncoder. The legacy escape mode is accepted and uses the existing UTF-16-code-unit-compatible %u escape encoder.
- OkHttp response text is decoded from the response Content-Type charset, falling back to UTF-8, independently of parameterCharset. This matches the upstream response-body string decoding behavior and prevents a source's form charset from corrupting response text.
- Added regression coverage for POST form escape encoding, non-POST `%u` query rejection, POST query non-encoding, and an ISO-8859-1 response body when the request parameter charset is UTF-16. Tests have not been run; no build/CI/emulator/device validation was performed.

## 2026-12-02 CSS/XPath parser repeated-DOM-parse reduction — code staged, validation pending

- SourceDocument now lazily parses its HTML once and returns isolated DOM clones to CSS and XPath rule evaluations. Search result cards reuse the same SourceDocument while evaluating name, author, intro, cover and other fields, so CSS/XPath fields no longer each reparse the same fragment from raw HTML.
- Table/list/select fragment insertion contexts (tr/td/li/option and related roots) are retained in the cached CSS root; XPath caches its own Legado-normalized HTML/XML document, including table-fragment and XML-parser behavior.
- Clones prevent mutating @html extraction (which removes script/style nodes from its working selection) from contaminating later rules on the same source document.
- Added regression tests for mutating @html clone isolation, collection-root selection and independent cached XPath document clones.
- This removes avoidable CSS parse overhead; it does not prove every reported source timeout is fixed. Regex deadline budgets and JSONPath parsing are unchanged. No tests/build/CI/device validation was run.


## 2026-12-02 JSONPath response parse reuse — code staged, validation pending

- `SourceDocument` now lazily creates one pinned Jayway JsonPath `DocumentContext` per HTTP response. Scalar and collection JSONPath rules read from that same context, including multiple search-result fields and nested combination branches, rather than reparsing the response body for every field.
- Reads are synchronized against the shared context; the evaluator does not mutate it. Existing JSONPath not-found handling and typed parse failures remain unchanged.
- This removes repeated JSON parsing work from JSON-heavy search/TOC responses. It does not implement missing upstream AnalyzeRule filters, interpolation, or JavaScript semantics, and it does not prove every source timeout is fixed.
- No tests, Gradle build, CI, emulator or device validation was run, per the current instruction. Compilation/runtime status remains unverified.

## 2026-12-02 regex collection capture propagation — code staged, validation pending

The pinned AnalyzeByRegex.getElements() returns one List<String> per matched record: index 0 is the full match and subsequent indexes are capture groups. SourceRule.makeUpRule() expands $n references against that record list before applying the rule mode.

The adapter now exposes a capture-aware collection result while retaining the previous string-list API. The Legado collection dispatcher carries each regex row's group list through || fallback, %% interleaving and regex && stage chaining; CSS/XPath/JSONPath rows remain ordinary values without fabricated capture groups. Synchronous and script-enabled search/explore parsing both consume this representation and expand row-specific $n references. Non-capture field rules are evaluated using their own rule mode, so a regex collection root does not incorrectly force ordinary CSS/XPath/JSONPath fields through the regex evaluator. Captured book/cover URLs still pass through the existing HTTP(S)-only URL resolver.

Regression cases cover multiple matches, operator propagation, interleaved search rows and ordinary selector fields on regex-selected cards. This remains an incremental compatibility layer, not full SourceRule.makeUpRule() parity: mixed parameter rules, @get, interpolation, complete JS/WebJS host semantics and all AnalyzeRule stages remain open. No tests/build/CI/device validation was run.
A follow-up correction aligns direct `$n` fields with upstream `SourceRule`: capture placeholders are expanded only in the pre-`##` rule expression; the regex/replacement suffix is preserved and applied afterward. Direct captured URL fields therefore no longer bypass their configured `##` replacement stage. A regression case covers a direct URL capture with first-only replacement. Validation remains pending.
The script-enabled search path now performs capture expansion after `@put` directives have been extracted and before `@get` values are inserted. This follows the upstream SourceRule tokenization boundary: `$n` text inside a stored variable value is data, not a new capture placeholder. The regression fixture stores the literal text `$1` and verifies it remains unchanged when the result row also has capture groups.

## 2026-12-02 WebView rule-mode source/cache bridge

The POST/HTML handoff now installs `source` and `cache` JavaScript interfaces before rendering the preloaded document. Their operations delegate to the same source-scoped persistent stores used by the foreground runtime: key/value data, login header/info state, TTL cache, in-memory bridge results and bounded file cache. Interfaces are deliberately not installed for direct GET navigation, matching the pinned BackstageWebView branch where rule interfaces are attached only when an HTML body is handed off. The `java` interface (including async `request`/`JSBridgeResult`, AnalyzeRule selector helpers, transport methods and crypto helpers) remains outstanding; this is only a partial host bridge.

## 2026-12-02 WebView `java` utility bridge increment

The HTML handoff now also registers a `java` interface backed by the existing restricted `RhinoSafeSourceJavaExtensions`. Exposed methods are limited to deterministic utilities (URI/Base64/hex, digest/HMAC, time, UUID, HTML formatting, Chinese conversion, WebView UA and source-scoped string storage). It intentionally does not expose reflection, class lookup, arbitrary filesystem access or unrestricted networking. The pinned upstream asynchronous `java.request` dispatcher and `JSBridgeResult` promise callback, current AnalyzeRule selector context, HTTP methods, WebView helpers and download/import operations remain unimplemented pending a source-scoped transport/RPC design.


## 2026-12-02 WebView rule-script alias injection

- The HTML handoff evaluation now creates lexical `cache`, `source` and `java` aliases immediately before the configured rule script, matching the pinned BackstageWebView rule-mode injection boundary.
- Aliases are scoped inside an IIFE and are not injected for ordinary direct GET navigation. Repeated null-result retries do not redeclare global lexical bindings.
- This does not implement the upstream asynchronous `java.request` / `JSBridgeResult` dispatcher or its HTTP await methods. No build, tests, CI, emulator or device validation was run.


## 2026-12-02 WebView JavaScript asynchronous RPC — code only

- Added request-correlated Promise callbacks for `ajaxAwait`, `getAwait`, `headAwait` and `postAwait`. JavaScript-interface calls are forwarded over Messenger to the foreground process; the result is delivered to the owning WebView on its UI thread.
- The original `BookSource` context stays in-process on `SourceWebViewRequest`; it is not serialized into the isolated WebView service. Supported HTTP-await methods use `SourceRequestFactory` and the same durable per-source HTTP client as normal source requests, preserving source headers, cookies and saved-login handling.
- `run`, `connectAwait`, WebView-await helpers, crypto await helpers, download/import APIs and the full AnalyzeRule selector context remain unsupported. Unknown RPC names fail explicitly. This is an incremental bridge, not full `WebJsExtensions` parity.
- Added contract coverage for RPC parameter forwarding and malformed/oversized request rejection, plus Promise helper injection coverage.
- No build, tests, CI, emulator or device validation was run, per current instruction.


## 2026-12-02 WebView RPC source-context contract correction

- The WebView request model now explicitly carries the original `BookSource` as an in-process-only field. The gateway populates it, and the Android IPC client uses it to dispatch supported asynchronous HTTP-await calls through the existing source-aware request factory. The source model is not serialized into the isolated WebView process.
- Added a gateway contract assertion that the exact source context is propagated with the WebView request.
- Supported asynchronous methods remain limited to `ajaxAwait`, `getAwait`, `headAwait` and `postAwait`; `connectAwait`, `run`, WebView helpers, crypto, file/download/import and AnalyzeRule-bound selector methods remain unsupported.
- Code only. No build, tests, CI, emulator or device validation was run.


## 2026-12-02 WebView RPC request-option parity — code staged, validation pending

This update supersedes earlier statements in this document that the async RPC dispatcher itself was still absent. The current supported methods are ajaxAwait, getAwait, headAwait and postAwait.

- ajaxAwait is now resolved with the pinned AnalyzeUrl URL-option parser and SourceRequestFactory, rather than treating its URL as a plain GET. This preserves supported method/body/header/timeout/followRedirects/retry/charset/proxy/dnsIp options.
- getAwait, headAwait and postAwait are source-scoped requests. They deliberately disable automatic redirects, matching the pinned Jsoup helper behavior so scripts can inspect redirect responses.
- All four methods execute in the foreground process through the durable per-source request client. The original BookSource context never crosses WebView IPC.
- Regression tests were added for option parsing, request method/body, merged source/rule headers, timeout precedence and redirect policy.
- Still unsupported: run and current AnalyzeRule selector state, connectAwait response-object semantics, nested WebView await methods, crypto await methods, file/download/import operations and the full inherited RssJsExtensions surface.
- Code only. No test/build/CI/emulator/device validation was run.


## 2026-12-02 WebView connectAwait response parity — code only

connectAwait is now dispatched through the existing asynchronous RPC channel. Its parameters follow the pinned WebJsExtensions order (URL, optional header JSON, optional call timeout), with the upstream 9000 ms default. It uses the same source-aware HTTP client and preserves AnalyzeUrl's normal redirect-following behavior. SourceHttpResponse retains the actual OkHttp protocol token and reason phrase so the returned Response.toString() string carries the original response metadata.

This does not expose a live OkHttp Response object to JavaScript; upstream itself returns its toString() representation for connectAwait. Other missing WebJsExtensions features remain open. No build/test/CI/device validation was run.


## 2026-12-02 WebView run/getStringAwait document-context increment

The RPC client now carries the exact in-process HTML handoff response into the foreground callback executor. run uses the existing per-source Rhino runtime and binds the handoff final URL as baseUrl and HTML as result; it reuses source jsLib/mainJs and the existing restricted source bridges. getStringAwait uses the same handoff document (or the explicit content argument) with the shared Legado selector dispatcher.

This is deliberately a bounded increment. It does not synthesize the live upstream AnalyzeRule object or claim its key/page/book/chapter/infoMap, mutable variables, @put/@get, JS-mode selector or full rule-chain behavior. Unsupported selector modes remain explicit failures. A Rhino binding regression case was added. No test/build/CI/device validation was run.


## 2026-12-02 WebView Promise helper exposure correction

A wiring gap was found during the pinned WebJsExtensions audit: the foreground RPC dispatcher already handled connectAwait, run and getStringAwait, but the injected rule-mode wrapper did not expose corresponding Promise functions. The wrapper now exposes window.run, window.connectAwait and window.getStringAwait, in addition to ajaxAwait/getAwait/headAwait/postAwait. The injection contract test asserts these names. This fixes helper reachability only; it does not make the live AnalyzeRule context or the remaining WebView/crypto/file APIs complete. No validation was run.


## 2026-12-02 WebView symmetric crypto await subset

The pinned WebJsExtensions async dispatcher passes transformation, key, optional IV and data to decryptStrAwait, encryptBase64Await and encryptHexAwait. The host now dispatches these three methods in the foreground RPC executor and exposes their Promise helpers in rule-mode JavaScript. The implementation reuses the bounded RhinoLegadoSymmetricCrypto primitive, including hex-or-Base64 input decoding for decryption and Base64/hex output for encryption. The bounded JCE adapter now supports AES, DES and DESede/3DES in CBC and ECB modes with PKCS5 padding (PKCS7 alias for AES), matching the upstream helper's UTF-8 string-to-byte conversion. CBC requires a correctly sized explicit IV; ECB accepts an omitted IV. Decryption retains Hutool's hex-first/Base64 fallback and encryption returns Base64 or lowercase hex. Arbitrary Hutool algorithms, non-PKCS5 paddings outside the AES PKCS7 alias, and createSignHexAwait remain unsupported. Regression coverage includes AES-CBC, AES-ECB and DESede-CBC round trips. No build, tests, CI or device validation was run.


## 2026-12-02 regex fallback timeout propagation

When a mixed collection expression enabled unprefixed-regex fallback, the dispatcher previously discarded a `RULE_TIMEOUT` from the fallback regex and returned the earlier CSS/XPath/JSONPath selector failure. This obscured a real parser execution timeout as a selector error. The dispatcher now preserves the timeout failure, and the regex deadline is injectable for a deterministic regression test. This is a diagnostic/correctness fix, not a claim that all source timeouts are resolved. The test was added but not run.


## 2026-12-02 nested WebView-await implementation — code only

The pinned `WebJsExtensions.request` routes `webViewAwait(html, url, js, cacheFirst)` and `webViewGetSourceAwait(html, url, js, sourceRegex, cacheFirst, delayTime)` to `JsExtensions.webView` / `webViewGetSource`, each of which creates a separate `BackstageWebView`. The host now exposes both Promise wrappers and starts a separate child WebView inside the dedicated WebView service. It does not submit the child through the foreground WebView queue, because the parent page is awaiting the Promise and such re-queuing would deadlock. The child supports HTML/base-URL or URL loading, source-scoped filtered navigation headers, cache-first mode, optional JS result extraction with bounded retries, and resource URL regex matching for `webViewGetSourceAwait`. Child views have bounded concurrency, size/timeout limits inherited from the parent request, TLS fail-closed handling, and cleanup on completion/cancellation.

This is a functional bounded increment, not full BackstageWebView parity. WebViewPool reuse/cache invalidation, exact `StrResponse` redirect/status metadata, cookie persistence for every nested child origin, and the full upstream AnalyzeRule/JS host context remain open. The code and injection contract test were not compiled or run.


## 2026-12-02 nested WebView cookie return path — code only

Nested `webViewAwait` / `webViewGetSourceAwait` child views now capture the cookie header applicable to the matched resource URL (source-sniffing path) or completed page URL (HTML result path). The service sends a dedicated cookie-sync IPC message containing the parent request ID, URL and cookie header; the foreground client checks the request ID and merges the header only into that request's source CookieJar. This avoids relying on the parent page's final URL to discover cookies created by a nested child on another URL. The message is currently one-way/asynchronous: the child Promise is not held open for a foreground persistence acknowledgement. Existing CookieManager attribute limitations remain. No compile or test was run.


## 2026-12-03 WebView async file helpers

The Android host now exposes the pinned `downloadFileAwait`, `readTxtFileAwait` and `importScriptAwait` Promise names. Download requests opt into raw response bytes and save them atomically in a source-isolated app-private cache. Read/import use opaque relative paths generated by the adapter; arbitrary paths are rejected. Remote script imports use the normal source-scoped HTTP client and per-source cache. URL-option `type` is preserved as a validated extension. The current implementation deliberately fails closed for `js`/`bodyJs` URL transforms and WebView-rendered downloads, and it does not yet reproduce all upstream encoding detection or legacy external-cache paths.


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


## 2026-12-03 AnalyzeRule test fixture correction

The new book/chapter variable and batch-context regression method was accidentally appended to the private LoopbackHttpFixture helper instead of RhinoSourceScriptRuntimeTest. Android Debug CI #4587 compiled successfully but JUnit failed test discovery with LoopbackHttpFixture > initializationError (221 tests, 1 failed). The method has been moved into its owning runtime test class. Re-run current-head tests and build before marking the regression validated.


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


## 2026-12-03 Android Debug #4607 API 28 install timeout

Android Debug run #4607 (`46970202553`, head `6a053e04671c54e87d254d9edb8dd22c5c7eac34`) passed contract tests, pinned Rhino artifact and extension-source restoration/integrity checks, bounded Rhino host tests, Kotlin compilation, Debug APK assembly and APK artifact upload. The API 28 emulator booted successfully (`sys.boot_completed=1`, reported boot duration about 104 seconds). The subsequent `adb install -r app/build/outputs/apk/debug/app-debug.apk` command then remained unresolved until its 120-second timeout; no `INSTALL_FAILED_*` or package-manager install error was captured. The job stopped before force-stop, launcher invocation, process check, version check, or live-source probes. This is an emulator install-stage timeout, not evidence of an app launch crash, and API 28 install/launch acceptance remains unverified. Workflow lint #424 passed. Runs #4603/#4604/#4606 cancelled after replacement commits are not failures.

## 2026-12-03 BookChapter display-title JS adapter

The Android WebView AnalyzeRule host now precomputes the active chapter's display title from the durable replacement-rule catalog before run evaluates. The adapter removes CR/LF only, applies title-scoped rules in DAO order with book-name/origin filtering, preserves the current title if a rule yields blank, and disables a timed-out rule before continuing with later rules. Rhino exposes this result as chapter.getDisplayTitle().

This is the default no-argument helper path only. The host still lacks the pinned app's Chinese-converter preference, explicit getDisplayTitle override arguments, and actual upstream Room ReplaceRule/ReplaceBook instances. Contract/app tests and a fresh API 28 CI run are required; no validation is claimed yet.


## 2026-12-03 WebView Cookie utility regression fixture (#4612)

Android Debug #4612 (run 46982596978, commit `186db8442c538519a2bb5ae4e4e43ee8cec97f24`) passed integration contract tests, pinned Rhino artifact restore/integrity and extension-source restore, and compiled the Android app and unit tests. It then failed one app unit test: `SourceWebViewJavaBridgeContractTest.utilityDelegateSupportsUriEncodingAndSourceScopedStorage`. The fixture asserted CookieManager output but had omitted the injected `cookieReader`, so the bridge correctly returned its default empty cookie string. This is a test-fixture wiring error, not evidence of a CookieManager runtime failure. The fixture now supplies the same deterministic cookie string as the other bridge test. APK assembly, API 28 emulator install/launch and live-source probes were skipped. A fresh current-head CI is required.


## WebView synchronous AnalyzeRule selector adapter

The isolated rule-mode WebView now receives a request-scoped document context for synchronous getString/getStringList and setContent/setBaseUrl/setRedirectUrl. It delegates supported CSS/XPath/JSONPath/regex selection to the shared dispatcher and rejects unsupported JS/WebJS, @put/@get interpolation and URL-fetch overloads rather than returning fabricated results. Element-object APIs and full upstream SourceRule sequencing remain open pending further compatibility work and CI validation.


## WebView AnalyzeRule SourceRule pipeline increment

The rule-mode WebView's synchronous getString/getStringList adapter now includes pinned-upstream SourceRule preparation: source-scoped `@put:{...}` writes, `@get:{key}` reads, recursive nested selector interpolation, the upstream `##regex##replacement` suffix (including replace-first), and the `isUrl` overload semantics. The same bounded regex engine used by the source runtime enforces time and output limits. The WebView process reads/writes AnalyzeRule variables through its existing app-private source-keyed store with a separate key prefix.

Host-side getElement/getElements now preserve CSS element wrappers and regex capture-group arrays instead of flattening them. These object values are not exported through the Android JavaScript bridge. JavaScript rule segments, WebJS execution, XPath/JSONPath element model fidelity, NativeObject/LinkedTreeMap paths, and upstream Room model side effects remain open. A fresh full CI run is required before treating this increment as validated.

## 2026-12-03 HTML response charset compatibility increment

The production HTTP client previously decoded response bodies using only the HTTP Content-Type charset and defaulted to UTF-8 when the header omitted it. This diverged from pinned Legado EncodingDetect, which checks HTML meta charset declarations and then performs charset detection. The client now honors explicit HTTP charset, recognizes HTML meta charset/http-equiv declarations, detects UTF-8 validity, and uses GB18030 as a bounded fallback for undeclared non-UTF-8 HTML. A local GBK fixture covers the observed mojibake class. Full ICU4J statistical charset detection is still not implemented; current-head CI is required.


## 2026-12-03 CI #4619 live-source validation

The charset decoder passed the current CI's contract tests and Android API 28 install/launch. The 16-source production-engine corpus completed 4 full reading flows. Ten failures were HTTP/transport outcomes before selector parsing. The two HTTP 200 zero-candidate cases were 万层中文 (the returned page is now readable Chinese but says the probe keyword has zero results) and 晋江书斋 (JSON code 1055 with no items). These outcomes do not establish a common selector-parser defect. Full source compatibility remains unproven.

## 2026-12-03 AnalyzeRule capture-reference semantics

Pinned upstream `AnalyzeRule.SourceRule.splitRegex()` tokenizes only `$\\d{1,2}`. During `makeUpRule(result)`, a capture token reads the corresponding index from a preceding `List<String?>`; if the preceding result is not a list, the original token is retained, while an out-of-range index on a list contributes an empty string. The replacement suffix is parsed after token expansion and must not be rewritten as capture input.

The runtime adapter now follows those distinctions in `LegadoPutRule.resolve()`, with regression tests for zero-/one-/two-based capture indices, missing entries, non-list inputs, two-digit token boundaries and suffix preservation. This closes only the capture-expansion semantic gap; ordered JS/WebJS rule stages and typed XPath/JSONPath element objects remain incomplete. Current-head CI is required.


## 2026-12-03 WebView AnalyzeRule context and variable-scope handoff

The isolated WebView process previously received only the source ID and document/request metadata, so synchronous `java.getString` and `@put/@get` could see only source-scoped variables. The WebView IPC payload now carries the active typed `SourceAnalyzeRuleContext` (bounded key/page/book/chapter/chapter-list/info/local-variable fields) into the service process. The context's request-local variables are copied into the synchronous adapter.

A new variable-store adapter reads chapter → book → source and writes to the nearest available chapter/book scope before falling back to source scope, using the same URL-safe scope key scheme as `LegadoPutRule`. It also resolves the special `bookName` and `title` values from the active context. Regression tests cover scope precedence and request-local values. This is metadata/variable-scope parity only; concrete Room `BaseBook`/`BookChapter` instances, JS/WebJS selector stages and full upstream model side effects remain incomplete. Await current-head CI.


## 2026-12-03 Ordered SourceRule stage segmentation

The pinned upstream AnalyzeRule.splitSourceRule() extracts <js>…</js> / @js: segments, then @webjs: segments, and retains intervening ordinary selector text as distinct ordered stages. Each segment has its own mode: default/CSS, XPath, JSONPath, Rhino JavaScript, WebView JavaScript, or regex. Leading-colon regex is special only for all-in-one element APIs; the existing AnalyzeRule regex state can also be inherited.

A dedicated LegadoSourceRuleStageParser now models these stage boundaries and mode tags, with tests for both script forms, WebJS separation, explicit/implicit selector modes, all-in-one regex and empty inputs. This is segmentation only: no script execution is performed by this parser, and full cross-stage typed-result semantics are not yet implemented. Current-head CI is pending.


## 2026-12-03 Stage parser CI correction

CI #4627 failed four newly added stage-parser tests because the Kotlin raw regex strings contained doubled backslashes; the marker patterns therefore matched literal backslashes rather than arbitrary characters. The patterns now use scoped DOTALL mode, and independent JS/WebJS markers are merged by source offset to preserve the textual order. A mixed-order regression was added. This is a test correction only; the parser still does not execute either script runtime. Fresh CI is pending.


## 2026-12-03 WebJS terminal-stage fixture

CI #4628 passed the script-marker corrections except for one fixture that expected a <js> stage after @webjs:. The pinned upstream WebJS_PATTERN captures at least five characters greedily through the end of the expression, making WebJS terminal; text following it is part of its payload. The fixture was corrected to test inline JS followed by a final WebJS stage. This records upstream behavior rather than weakening the parser to split a WebJS payload.



## 2026-12-03 AnalyzeRule HTML4 scalar entity decoding

Pinned `AnalyzeRule.getString()` applies Apache Commons Text `StringEscapeUtils.unescapeHtml4` after scalar rule execution. The same behavior occurs when `putRule()` evaluates assignment values through `getString()` and when `SourceRule.makeUpRule()` resolves nested `{{rule}}` expressions through `getString()`. The WebView synchronous adapter now mirrors those decode boundaries with Commons Text 1.13.1, matching the pinned Legado version. `getStringList()` intentionally keeps its collection values unchanged. Regression coverage includes JSONPath scalar values, @get, @put, nested JSONPath interpolation and list semantics. Await current-head CI.

## 2026-12-03 Rhino java.getString HTML4 scalar decoding

The Rhino `java.getString()` callbacks now apply the pinned Legado scalar HTML4 entity decoding after rule evaluation, both for the current AnalyzeRule document and the overload receiving explicit content. `java.getStringList()` remains unchanged and does not decode list items. Regression coverage checks current-content scalar decoding, explicit-content scalar decoding and raw list values. This is a bounded bridge-parity correction; it does not imply full AnalyzeRule object or JS/WebJS selector parity.


## Typed AnalyzeRule element selections (2026-12-03; pending CI)

The collection dispatcher now has an additive typed result model. JSONPath preserves parsed JSON values instead of serializing them before the Rhino boundary; XPath retains the original JsoupXpath node object; CSS retains the safe element-fragment representation; regex retains capture groups. The legacy string collection API remains available.

The Rhino adapter exposes JSON values without converting them to JSON text, wraps XPath selections in a restricted node facade, and continues to use `LegadoSourceElement` for CSS. This is incremental host compatibility, not full upstream node-method parity. WebView getElement/getElements exposure remains a separate gap. Await current-head CI.


## 2026-12-03 typed dispatcher compile correction

CI #4634 caught an incomplete dispatcher conversion: the new regex branch carried a typed value before `CollectionElement` and the selector-result branch had been converted. The repair completes the typed field and typed selector/fallback mapping, while preserving the legacy string adapter. JSON array-valued paths are retained as one array value unless the path explicitly selects multiple matches; explicit JSON null remains typed null while the legacy string API continues to omit null results. Fresh CI is required.


## 2026-12-03 XPath typed-node test fixture correction

CI #4635 compiled the production contract module and stopped at test-source compilation. The new XPath typed-node regression contained an over-escaped quote in the expected HTML fragment; the assertion now uses a Kotlin triple-quoted string. No test execution or Android validation is claimed for #4635.


## 2026-12-03 JSON collection and XPath pseudo-text compatibility correction

CI #4636 exposed a compatibility regression in four imported JSON search sources: collection-root arrays such as `$.data` and `data.books` were preserved as one array row, but Legado's bookList collection path expands those arrays into independent records. The typed evaluator now expands the selected root collection while recursively retaining nested arrays inside each selected object. Explicit JSON null remains typed null; the legacy string API still omits it.

The same run showed JsoupXpath models XPath `text()` results as synthetic `JX_TEXT` Elements. The adapter now identifies that tag as a text pseudo-node, not a real element, and exposes `isText` separately in the Rhino node facade. Await fresh CI.


## 2026-12-03 collection-root JSON assertion correction

CI #4637 passed the four imported JSON search regressions and the XPath JX_TEXT node-kind regression. Its only failure was a new test calling `single()` on `$.books`, despite the collection contract expanding the root array into multiple book rows. The test now asserts the expected two rows and checks that each row remains an object value. #4637 did not proceed to app/Rhino validation.


## 2026-12-03 Rhino list wrapper compile correction

The Rhino collection facade now uses a Java-compatible list wrapper to retain `size()`, `get()`, `toArray()`, index access and the legacy `length` property, while CSS collections preserve sibling-selection context. CI #4638 passed contract tests but caught app-level integration mistakes in this wrapper (import ordering, public visibility and fallback return types). Those compile corrections are prepared; Rhino tests and APK validation remain pending.


## 2026-12-03 XPath Rhino boolean accessor correction

CI #4639 validated the JSON object/null adapter, CSS sibling selection context, and legacy collection wrapper. Its sole app-test failure was an XPath facade assertion using Java Boolean getter names as JavaScript properties. The Rhino wrapper exposes these as callable methods, so scripts/tests use `node.isElement()` and `node.isText()`. The next increment also exposes the remaining XPath scalar type flags and native scalar value.


## 2026-12-03 XPath scalar accessor compatibility

The typed XPath adapter preserves scalar categories and values from parser-produced JXNode objects. JXDocument normalizes integer XPath results to Long and decimal results to Double; `JXNode.value()` dispatches to the matching accessor. The Rhino facade converts the captured Number safely for JavaScript `asDouble()` and `asLong()` calls.

## 2026-12-03 Rhino JXNode facade method parity

The Rhino XPath facade now delegates to the retained original JsoupXpath `JXNode` for element/string/number/boolean/date accessors, `sel()` and `selOne()`, while preserving a safe numeric `value()` path that avoids the upstream Integer cast defect. The app declares the same pinned JsoupXpath 2.5.3 dependency directly so the host adapter can expose the actual JXNode/Jsoup element API. This is an adapter surface, not a claim that every upstream AnalyzeRule stage or every parser model is complete; the new Rhino test is awaiting CI.


## 2026-12-03 JXNode numeric accessor correction

The pinned JXDocument normalizes integer XPath results to Long and decimal results to Double before creating JXNode. Since JXNode.asDouble()/asLong() are strict casts, the typed evaluator must retain JXNode.value(), which dispatches according to the actual scalar class. The Rhino wrapper then performs numeric conversion from the captured Number value instead of calling a potentially mismatched strict accessor.


## 2026-12-03 getElement/getElements native result-shape correction

Pinned AnalyzeRule distinguishes the two APIs. `getElement()` returns the parser's complete native result: CSS returns an Elements collection, XPath returns a list of JXNode, JSON returns the raw selected object (including an array as one value), and regex returns the first match's capture list. It applies `##regex##replacement` to the string form of the whole result. `getElements()` returns the list form, expands JSON list results into rows, and does not apply the scalar replacement suffix.

The app adapter now follows these result shapes. CSS's safe element-list wrapper exposes collection-level text/HTML/attribute/select operations, XPath remains a list of JXNode facades, JSON getElement preserves root arrays and objects, and getElements uses array-only JSON list semantics. These changes are pending CI.


Remaining getElement preparation gap: the current adapter has not yet ported the full `SourceRule.makeUpRule()` preprocessing phase. In particular, `@put` extraction/scope writes, `@get:key` interpolation, `{{JavaScript}}` interpolation and `$1`–`$99` capture interpolation still require an explicit implementation and tests. The result-shape and replacement corrections in this batch do not claim those stages are complete.


Element-selector parse failures are no longer converted into an empty element/list result by the Rhino adapter: invalid JSONPath and regex evaluation failures propagate through the script runtime as an engine failure. A valid selector with no matches still returns an empty collection; explicit JSON null remains JavaScript null.


## 2026-12-03 imported-source live-smoke classification

The #4644 live Kotlin corpus passed full reads for 4/16 sources. Ten of the remaining 12 source failures were transport or remote HTTP status failures (including connect timeouts, 522/520/502/403 and HTTP/2 PROTOCOL_ERROR); request traces show HTTP consuming ~40–44 seconds while rule/orchestration used only 4–10 ms, so those requests timed out before parsing began. Two sources returned HTTP 200 but no candidates: one returned an explicit zero-results HTML page for the smoke keyword, and one returned API error code 1055 without an items array. These are not yet proven parser defects and should be investigated against the exact response and source rule before changing parser behavior.


## 2026-12-03 SourceRule stage metadata and capture interpolation

The ordered stage parser now preserves each stage's regex replacement suffix (`replaceRegex`, `replacement`, and first-match mode) instead of leaving it embedded in the selector text. Capture references `$1`–`$99` mark a non-JS stage as Regex mode. The capture interpolator follows pinned `SourceRule.makeUpRule()`: it expands against a previous list result, leaves the token literal for non-list input, and expands an out-of-range reference to an empty string for list input.

This increment is intentionally limited to parsing/preprocessing and unit coverage. The production executor has not yet been wired to execute all parsed stages in order, and JS/WebJS stage execution and native object handoff remain open.


## 2026-12-03 capture-reference regex correction required

CI #4648 exposed that the raw-string patterns for `$1`–`$99` had an extra escaping layer and did not match capture references. The next patch corrects the Kotlin raw regex patterns and the test's replacement-regex input. The parser remains preprocessing groundwork; production ordered-stage execution is still not complete.


## 2026-12-03 ordered AnalyzeRule pipeline executor

A contract-level host-injected executor now consumes the ordered stages produced by `LegadoSourceRuleStageParser`. It carries `Any?` values between stages so a host can preserve JSON objects/arrays, XPath nodes, CSS elements and regex capture values. It applies capture interpolation before the next stage, applies stage-local replacement before handing the result onward, and stops on the first execution failure.

The host interface intentionally does not merge Rhino and WebView execution: Android wiring must dispatch `JAVASCRIPT` to the pinned Rhino host and `WEB_JAVASCRIPT` to the isolated WebView service. This is a contract-layer execution increment only; production search/detail/TOC/content parser integration and complete `@put/@get` preprocessing remain open pending follow-up work and CI.

## 2026-12-03 WebView native element bridge increment

The rule-mode WebView's typed result codec now attaches bounded request-local handles to CSS element and collection wrappers. The JavaScript facade delegates element/collection operations to the existing Jsoup-backed `LegadoSourceElement` / `LegadoSourceElementList` implementations, including selector evaluation, accessors, parent/ancestor navigation, children, siblings, and collection indexing. This removes the browser `querySelectorAll()` approximation from the production CSS object methods.

XPath node facades similarly retain request-local handles to the original JsoupXpath `JXNode`; nested `sel()` and `selOne()` calls execute against that node in the pinned parser. CSS parent/ancestor context is associated with the original response document. Replacing WebView rule content invalidates prior CSS and XPath handles.

The getElements path follows the pinned upstream boundary: execute `@put` assignments, but do not run `makeUpRule()` interpolation or scalar replacement. getElement and getElements remain distinct.

Core CI #47099969710 passed on `ac28fabb15c07c1052a45f32fd4ccb684a43187c`: contract tests, 269 app unit tests (4 skipped), and bounded Rhino host tests passed. The CI scope is contract + Rhino only. This does not establish full AnalyzeRule parity, APK/device acceptance, or live-source compatibility. Outstanding work includes `{{JavaScript}}` interpolation, complete capture-reference handoff, and the full ordered multi-host stage pipeline.

## 2026-12-03 WebView getElement capture-list handoff

The rule-mode WebView facade now passes `window.result` through a size-bounded JSON bridge to native `getElement()`. When the previous result is a JSON string list, capture references `$1`–`$99` are interpolated using the corresponding list index. A non-list previous result keeps the literal reference; a list with a missing index expands that reference to an empty string. This follows the pinned `SourceRule.makeUpRule()` capture-list boundary. `getElements()` intentionally does not receive this interpolation because upstream does not call `makeUpRule()` for that API.

Core CI #47103102662 passed on `1f1cd85a572f5ffbd0dc79e8bbbc53d4cfd08e14`: 529 contract tests; 271 app unit tests (4 skipped); fixed Rhino artifact/source verification and bounded Rhino host tests. Workflow lint #47103102725 passed. Full `{{JavaScript}}` interpolation and complete ordered Rhino/WebJS execution remain outstanding.


## 2026-12-03 WebView interpolation host correction

A temporary WebView-side `eval()` expansion for `{{JavaScript}}` was removed. It executed expressions in the Android WebView JavaScript engine, not the pinned Legado Rhino AnalyzeRule host, so it did not satisfy upstream semantics and could produce different globals/results. `SourceWebViewAnalyzeRuleContext.prepareRule()` remains fail-closed with an explicit unsupported-host error for JavaScript interpolation. Do not count `{{JavaScript}}` compatibility as implemented until an isolated, bounded callback reaches the pinned Rhino host with the correct source scope and request bindings. The nested regex capture-list handoff and `$1`–`$99` behavior remain separate and are not reverted by this correction.

## 2026-12-03 typed value handoff into ordered Rhino stages

The Android production stage host now preserves bounded JSON object/array values, JSON typed values, numeric/Boolean/null primitives and regex capture groups when a preceding stage hands them to Rhino. Structured values are JSON-encoded at the host boundary and restored before evaluating the Rhino expression; ordinary string values remain strings. CSS/XPath native wrappers still fail closed rather than being flattened into lossy strings.

Core CI #47142741010 passed with 279 app unit tests (4 skipped), contract tests and bounded Rhino host tests; workflow lint #47142740904 passed. This does not yet close the mixed stage pipeline: selector stages still need to consume prior typed JSON values, and native CSS/XPath wrappers need a supported handoff if scripts are expected to call their methods in a later Rhino stage. No Android WebView runtime round trip, APK build or device acceptance was run.


## 2026-12-04 WebView CSS typed initial-result handoff

- The foreground WebJS executor serializes native CSS element collections as bounded typed descriptors. The isolated service process reconstructs Jsoup-backed selection objects using its preloaded HTML, registers local native handles and passes handle-bearing wrappers to `window.result`.
- CSS collection access therefore returns to the native bridge rather than relying on browser-DOM fallbacks. Unsupported XPath node handoff remains fail-closed until the original pinned JXNode can be retained across processes.
- Tests cover the service-side rehydration and native selection access. The implementation and test commits are not yet fully CI-verified; no real Android WebView IPC/device acceptance is claimed.


## 2026-12-04 CSS selection-context snapshot

- CSS element descriptors now preserve ordered selection members, current index, and per-element parent/ancestor chains across IPC. The WebView service restores each collection member from this explicit snapshot, including selections detached from the original page DOM.
- The ordered AnalyzeRule stage host also passes its source HTML to the CSS selection wrapper builder. Focused regression coverage was added; awaiting Core CI.


## 2026-12-04 WebView XPath typed IPC restoration

The foreground WebJS stage now preserves LegadoXPathNodeValue as a typed descriptor. The isolated service reconstructs real JXNode values through the pinned JsoupXpath 2.5.3 API: element and JX_TEXT pseudo-element nodes are parsed as Jsoup Elements; String, Long, Double, Boolean and Date values use JXNode.create(Object). Long values carry a separate exact string and numeric kind to avoid precision loss in JSON serialization. The service registers fresh request-local handles before hydrating window.result, so chained sel() / selOne() dispatches to the native pinned JXNode. This is pending Core CI and does not claim a real Android WebView IPC/device round trip.

## 2026-12-04 XPath IPC regression fixture correction

Core CI #47293016685 for the typed XPath handoff compiled the app and passed contract tests, then failed one app unit test. The fixture queried `//item/text()` even though the `item` elements had only nested `child` elements and no direct text nodes; the resulting empty selection was correct XPath behavior. The fixture now adds direct text nodes in commit `ed25bddc64267106431d1340e1a39a5dfbdcbc90`. A fresh Core CI run is still required. The bounded Rhino host tests did not execute in the failed run, and no APK was assembled or device IPC tested.

## 2026-12-04 production ordered WebView pipeline regression

The production Android stage executor now has a focused integration regression that executes a single parsed rule through CSS selection, pinned Rhino with the native Jsoup-backed CSS collection as `result`, and terminal WebJS with the Rhino output restored as `window.result`. The test asserts the CSS nodes remain native at the Rhino boundary and that WebJS receives the exact serialized prior-stage value and the original preloaded document. This is a host-level production-pipeline test, not an actual Android WebView process/IPC acceptance test; it awaits Core CI.


## 2026-12-04 JavaScript interpolation callback boundary

The isolated service's SourceWebViewAnalyzeRuleContext receives a javascriptEvaluator callback that forwards the trimmed expression and JSON previous-result payload through requestRpcSync("analyzeRuleExpression") to the foreground BadcatReadingEngineFactory.executeWebViewRpc() handler. That handler restores result from JSON and evaluates the expression with the pinned Rhino AnalyzeRule host plus the active source/chapter bindings. Regression coverage is being added for exact expression forwarding, null-containing capture arrays, null-versus-empty previous-result values, and the fail-closed no-callback path. This verifies the service-context callback contract only; real Android WebView threading/Messenger IPC remains unverified.


## 2026-12-04 JavaScript interpolation callback error semantics

The WebView AnalyzeRule adapter intentionally propagates exceptions raised by the pinned Rhino callback instead of substituting a local JavaScript engine or silently returning a fallback value. The callback runs on the Android JavaScript-interface worker thread, performs a bounded synchronous RPC to the foreground AnalyzeRule Rhino host, and surfaces RPC timeout, interruption, unavailable channel, failed host result, or oversized result as an explicit failure. The request-scoped pending latch is completed on result delivery or request cancellation; late responses after timeout are ignored by the removed pending callback entry. This behavior is currently covered by host-context tests only, not Android thread/IPC instrumentation.


## 2026-12-04 WebView {{JavaScript}} interpolation fixture correction

Core CI #4803 verified that the callback receives the expression and typed previous-result JSON, and that the callback failure/missing-host tests compile and run. One fixture expected `Title` after applying `##Book: ##Title` to `Book: Novel`; the replacement contract changes only the matched prefix, so the correct output is `TitleNovel`. The assertion is corrected. This does not yet validate the actual Android Messenger/Rhino/WebView roundtrip; the next Core CI must pass before moving to RPC lifecycle tests.


## 2026-12-04 synchronous WebView-to-Rhino callback lifecycle

Core CI #4804 passed with 304 app tests, 0 failures, 0 errors and 4 intentionally skipped live-source tests. The synchronous WebView-worker → foreground Rhino callback currently uses a request-ID/callback-ID keyed pending map and CountDownLatch. Its coordination logic is now isolated in a host-testable registry used by SourceWebViewService. New tests cover callback/request identity, duplicate callback IDs, single-shot completion, cancellation wake-up, request-scoped cancellation, timeout cleanup, late-response rejection, oversized result rejection and service shutdown. These tests validate the registry contract only; actual Android Messenger delivery and WebView JavaScript-interface thread scheduling remain unverified until Android instrumentation/device validation is authorized.


## 2026-12-04 WebView interpolation null/undefined parity

Pinned upstream `AnalyzeRule.SourceRule.makeUpRule()` omits a JavaScript `null` result but sends every other non-null Rhino value through its string conversion. JavaScript `undefined` is therefore the literal `undefined`, not an empty string. The previous WebView-to-Rhino callback wrapper used loose null comparison and incorrectly collapsed both values to empty text. The wrapper now uses strict null comparison and the bounded script builder is covered against the pinned Rhino host for null, undefined, strings, integral/fractional numbers, booleans, objects, arrays, typed previous-result JSON, and thrown exceptions. This is host-side semantic coverage only; Android WebView worker/Messenger delivery remains unverified.


## 2026-12-04 WebView collection semantics and CSS isEmpty

The pinned `AnalyzeRule.getElements()` final normalization drops top-level null and Rhino `Scriptable.NOT_FOUND` entries. The WebView context now drops top-level null collection members but preserves null properties inside JSON objects and keeps `getElement()` scalar JSON null semantics unchanged. The JS hydration layer adds `isEmpty()` to ordinary returned arrays and native CSS collections, and the service-side CSS handle dispatcher delegates this method to the native collection. Regression tests cover these boundaries. This does not validate a real WebView process/IPC roundtrip.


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


## 2026-12-04 WebView RPC argument fallback parity

The pinned WebJsExtensions converts timeout text with nullable numeric parsing and defaults to 9000 ms when conversion fails. Jsoup get/head/post require a non-null header parameter, but invalid header JSON is treated as an empty map. The WebView RPC request factory now mirrors these argument boundaries while rejecting parsed timeout values outside the host safety range. Regression coverage is added; await CI for this follow-up.


WebJsExtensions header decoding uses the pinned Gson Map<String, String> adapter. JSON primitive values (including numeric and boolean values) are coerced to their string form; JSON null and nested objects/arrays remain invalid. Keep this distinct from malformed whole-header JSON, which the Jsoup helpers fall back to an empty map.


## 2026-12-04 malformed Jsoup header fallback and default User-Agent

The pinned WebJsExtensions converts malformed header JSON to an empty explicit header map. The shared Legado request factory still injects its default User-Agent when no User-Agent is supplied, so “empty explicit map” does not mean “zero transport headers.” Core CI #47316617222 exposed a stale assertion that expected the final request headers to be empty; the test now checks for exactly the pinned default User-Agent and no source-specific or automatic-login headers. This is a test correction only; the next Core CI must verify it.


Core CI #47318619658 verified production Kotlin compilation and contract tests, but failed compiling the new toast callback assertion because Kotlin could not infer the nullable String element type. The test now declares `List<Pair<String?, Boolean>>` explicitly. The app unit suite did not execute; rerun Core CI before treating the UI-helper increment as validated.


## 2026-12-04 WebView getString unescape overload parity

The pinned `RssJsExtensions` exposes both `getString(rule, content, isUrl)` and the distinct `getString(rule, unescape)` overload. The WebView bridge previously treated a Boolean second argument as content text, which could return a misparsed result. The native AnalyzeRule adapter now honors the Boolean as the final HTML4-unescape switch, and the JS facade routes Boolean arguments separately while preserving the current request's capture-reference context. Contract tests cover enabled and disabled entity decoding. Await Core CI; this remains host-level validation, not Android WebView IPC/device acceptance.


## 2026-12-04 Core CI #47320034544 test-source correction

Core CI #47320034544 passed production compilation, contract tests, pinned Rhino artifact restore/checksum, and extension-source restore. It then failed compiling `SourceWebViewScriptInjectionTest.kt`: a JavaScript snippet assertion used a Kotlin single-quoted character literal containing multiple characters. Changed it to a Kotlin string literal; this is a test-source syntax correction, not a production-code failure. A fresh Core CI is required. No APK assembly or Android WebView IPC/device validation was run.


## 2026-12-04 Core CI #47320417259 getString unescape fixture correction

Core CI [#47320417259](https://github.com/xkszds/badcat-legado-client/actions/runs/47320417259) passed production compilation, contract tests, pinned Rhino artifact verification and extension-source restoration. The app unit suite ran 330 tests (1 failed, 4 skipped): `SourceWebViewJavaBridgeContractTest.analyzeRuleGetStringSupportsPinnedUnescapeBooleanOverload` incorrectly used a Jsoup text selector as the raw entity fixture. Jsoup text extraction decodes HTML entities before AnalyzeRule's final `unescape` switch, so the test could not distinguish the overload. Replaced the fixture with a JSONPath-selected string containing literal HTML4 entities; this isolates the final unescape behavior and does not require a production change. No APK assembly or real Android WebView IPC/device validation was run. A fresh Core CI is required.


## 2026-12-04 WebView upConfig foreground-event failure visibility

The foreground Messenger receiver previously accepted a valid request-correlated `upConfig` event but silently discarded it when no screen had registered a `SourceWebViewHostEventListener`, and swallowed consumer exceptions. Delivery now returns an explicit unsupported/failed status and the Android client presents a foreground Toast instead of implying the configuration was applied. The event is still not applied on screens without a consumer; this is an honest failure path, not full `upConfig` UI integration. Regression tests cover missing, successful and throwing consumers. SearchBook/addBook/showPhoto/open remain unimplemented host UI actions, and real Android Messenger/WebView delivery remains outside the current CI gate.
## 2026-12-04 WebView inherited RssJsExtensions UI-action bridge

Compared with the pinned RssJsExtensions.kt at revision 330e606c4d57e08adc056ff8ab7a4132c784da9, the Java bridge now exposes the exact JavaScript-facing signatures for searchBook(key, searchScope?), addBook(bookUrl), showPhoto(src), and open(name, url?, title?, origin?). These calls are sent from the isolated WebView process to the foreground process as request-ID-scoped Messenger host events containing only bounded string/null arguments; no Android object or arbitrary Intent crosses IPC.

The event policy validates argument counts and sizes and allowlists the upstream open routes (login, sort, rss, search, explore). Unknown routes, malformed payloads, stale request IDs and unsupported event types are rejected. The foreground dispatcher reports a visible unsupported/failure Toast if no page consumer is registered or a consumer throws.

Important limitation: this increment implements bridge exposure, safe event transport and explicit failure reporting only. The existing app screens still do not register consumers for these actions, so search navigation, add-to-bookshelf dialog, photo dialog, and the five open routes are not yet executed by the host UI. upConfig also still has no consumer. Actual Android Messenger/WebView delivery remains outside the current Core CI gate.

Core CI #47322030012 (run #4824) passed the existing contract tests, pinned Rhino artifact/source restoration and bounded Rhino host tests on parent commit de0fba8; it does not validate this new change and did not assemble an APK. A fresh Core CI is required for this event-bridge increment.

## 2026-12-04 Core CI #4826 host-action compile correction

Core CI #4826 failed before unit tests at SourceWebViewHostEvent.kt:117 because Kotlin parsed the adjacent Chinese suffix as part of the interpolated identifier in "$subject处理失败". The message now uses explicit braced interpolation "\${subject}处理失败". This is a production-source compile correction; the host-action bridge remains pending fresh Core CI, and foreground page consumers plus real Android Messenger/WebView acceptance remain incomplete.


## 2026-12-04 SourceBookActivity addBook consumer (scoped partial integration)

The existing book-detail Activity now registers a foreground WebView host-event listener for the pinned addBook(bookUrl) action. It accepts the event only when both the event source ID and book URL exactly match the currently displayed detail page, then writes the existing FavoriteBooks record and updates the visible favorite button/toast. A mismatch fails closed; this does not perform an arbitrary book lookup or accept a URL from another source. Regression tests cover exact match, source mismatch, URL mismatch and blank URL. searchBook, showPhoto, open routes and upConfig remain unsupported in this Activity. This is host-side code and contract coverage only; actual Messenger/WebView IPC remains outside the Core CI gate.


## 2026-12-04 RssJsExtensions searchBook and open(search) consumers

Compared with pinned Legado revision `330e606c4d57e08adc056ff8ab7a4132c784da9`, the detail-page host now consumes `searchBook(key, searchScope)` and `open("search", ..., title, origin)`. Both route to the existing SourceSearchActivity without changing its UI. The raw SearchScope string is preserved: `displayName::bookSourceUrl` selects one exact source, comma-separated values select exact source groups, and an unknown scope falls back to all enabled sources as upstream does. The request source ID must match the currently open detail source before either action is accepted. This is a host Activity contract increment; real Android WebView/Messenger delivery remains unverified.


## 2026-12-04 RssJsExtensions showPhoto foreground consumer

The existing book-detail Activity now consumes `showPhoto(src)` only when the event source ID exactly matches the detail page's active source. The target must be an absolute credential-free HTTP(S) URL; relative paths, data/javascript schemes and embedded URL credentials are rejected. A full-screen black preview uses the existing bounded image loader (2 MiB response cap, 8,000-pixel dimension cap, five validated redirects) and closes on image tap or dialog dismissal. Source-specific cookies are looked up against each current redirect URL, so cookie domain/path/secure rules are reapplied after redirects and cookies from other source IDs are never consulted.

The same loader now serves book covers, replacing the duplicate detail-page image transport. This is a foreground host consumer and bounded loader integration only; it does not validate actual Android WebView/Messenger delivery, nor does it claim support on screens without a registered consumer.


## 2026-12-04 RssJsExtensions open(login) Login UI v2 consumer

The detail-page host now handles `open("login", ..., origin)` by resolving a blank origin to the current source and a nonblank origin to the exact requested source ID, matching the pinned upstream `resolveLoginSource` behavior for book sources. It loads the source catalog off the UI thread and launches the existing `SourceLoginUiV2Activity` only when the selected source declares Login UI v2 and has a login script. Missing sources, legacy/non-v2 login configurations and missing scripts produce explicit user-visible messages. The implementation does not claim legacy WebView login-page support or RSS-source login support.


## 2026-12-04 WebView open(explore) custom URL route

Pinned upstream `RssJsExtensions.open("explore", url, title, origin)` requires a nonblank URL, resolves origin as a book-source key and falls back to the current BookSource when origin does not resolve. It launches the explore screen with title as the display name and the exact supplied URL as the explore rule URL; it does not substitute the source's default `exploreUrl`. The host now forwards these values into SourceExploreActivity, resolves known origin IDs with the same current-source fallback, and passes the explicit URL through ReadingEngine to SourceExploreService. The direct custom route may run while the ordinary discovery toggle is off; disabled sources remain rejected. Results support page-by-page loading and open candidates in the existing detail Activity. This is bounded host routing and engine-level validation, not real WebView/Messenger IPC acceptance.


## 2026-12-04 Core CI #4840 test-source placement failure

Core CI #4840 compiled the integration contract and passed the pinned Rhino dependency/source restoration, then failed during `:app:compileDebugKotlin` because the Explore origin policy test was placed under `app/src/main/java` and imported `kotlin.test`. Move the test to `app/src/test/kotlin/app/badcat/client/runtime`; production code and the contract tests were not reported failing. The app unit suite and Rhino host tests did not run. A new Core CI is required.


## 2026-12-04 WebView host actions — actual consumer coverage

The current branch has these foreground consumers in `SourceBookActivity`:

- `showPhoto(src)`: exact current-source check, safe absolute HTTP(S) URL validation, full-screen FIT_CENTER dialog, and `BookCoverLoader.load(..., sourceId)`. The loader uses the source-scoped CookieJar for each redirect target and enforces redirect, byte, dimension and queue bounds.
- `addBook(bookUrl)`: only the exact book already open in the current detail Activity and matching source ID is added to favorites.
- `searchBook(key, searchScope)` and `open("search", ...)`: route to SourceSearchActivity with the upstream search scope semantics.
- `open("login")`: routes only to the supported declarative Login UI v2 native form. Legacy login pages are explicitly unsupported.
- `open("explore", url, title, origin)`: forwards the exact custom URL into the explore engine path and paginated SourceExploreActivity.

The search-screen consumer is being extended to support the same relevant host actions without broadening trust: it checks the emitting source against the enabled-source snapshot; addBook resolves only an exact currently displayed source/book pair; photo uses the same safe source-cookie image loader; search/explore/login preserve their bounded routes. The pinned upstream `sort` and `rss` branches require RssSource/RSS reader models not present in this client and remain unsupported. `upConfig` remains unsupported. Core CI #4841 validates the preceding detail/explore implementation, not the new search-screen increment; await the next Core CI. No real Android WebView/Messenger round-trip is claimed.


## 2026-12-04 SourceSearchActivity host consumer

SourceSearchActivity now constructs its ReadingEngine with a request-scoped `SourceWebViewHostEventListener`. It handles `searchBook`, `open(search)`, custom-URL `open(explore)`, Login UI v2 `open(login)`, `showPhoto`, and constrained `addBook`. The source must be in the screen's enabled-source snapshot. The addBook consumer only adds a candidate whose exact source ID and URL are in the current visible result snapshot; it does not accept arbitrary URLs. Photo previews use the same CoverUrlPolicy and BookCoverLoader source cookie isolation as the detail screen. Tests cover source validation, search-scope mapping and exact result matching. Await Core CI for this increment.


## 2026-12-04 Search and explore WebView host consumers

The search and explore Activities now attach request-scoped host listeners to their ReadingEngine instances.

- Search page: searchBook preserves its supplied scope; open(search) uses title as the keyword and origin as the upstream source scope; open(explore) forwards the custom URL; open(login) supports Login UI v2 only; showPhoto uses the safe source-cookie loader; addBook requires an exact source ID/book URL match in the current visible search results.
- Explore page: the same routes are supported, and each event must match the resolved current source. addBook is limited to candidates already loaded in the current paginated result set. The resolved source ID is stored before the engine evaluates the rule so synchronous host callbacks see the correct scope.
- Core CI #4842 and #4843 passed, including contract unit tests, app unit tests, pinned Rhino artifact/source restoration, bounded Rhino host tests and report upload. Workflow lint #659 and #660 passed. Neither workflow assembled an APK or exercised real WebView/Messenger IPC.

Still unsupported: legacy login WebView, RSS/sort routes, and upConfig. The RSS routes are not redirected to unrelated book-source screens because this client has no RssSource/RSS article model or reader destination.


## 2026-12-04 SourceCatalogActivity manual Explore host callbacks

The source-catalog utility also executes the selected source's explore rule, so it now attaches a request-scoped host listener instead of silently losing UI callbacks. The listener requires the event source ID to equal the source selected for the manual exploration. It routes searchBook to SourceSearchActivity while preserving its original scope, maps open(search) origin to the pinned single-source scope, forwards the exact custom URL for open(explore), and opens only Login UI v2 for open(login) after loading and checking the exact target BookSource. Unknown routes and unsupported upConfig, showPhoto, and addBook callbacks fail visibly through the existing host-event delivery path. Added focused pure-policy tests. This does not add legacy login WebView, RSS/sort models, or real Android WebView/Messenger IPC validation.


## 2026-12-04 pinned legacy login WebView contract and host

Upstream evidence at pinned revision `330e606c4d57e08adc056ff8ab7a4132c784da9`:
- `SourceLoginActivity.initView` selects `WebViewLoginFragment` only when `BaseSource.hasLoginForm()` is false; otherwise it opens `SourceLoginDialog`.
- `WebViewLoginFragment` resolves `loginUrl` against the source key, loads it with `source.getHeaderMap(true)`, synchronizes CookieManager cookies into the source CookieStore on page start/finish, and its check action reloads the login URL before closing.
- Legacy RowUi and Login UI v2 belong to the native dialog branch; `SourceLoginJsExtensions` callbacks are not injected into the WebView login page.

The host now mirrors the WebView branch for sources with no login form. It resolves a safe HTTP(S) URL, evaluates static/inline-JS request headers and saved login headers, imports/merges cookies through the source-isolated CookieJar, and drops source-specific headers on cross-origin main-frame navigation. TLS failures are rejected. Legacy RowUi, full callback parity, and actual Android WebView/Messenger/device acceptance remain incomplete; current Core CI is contract/host testing only.


## 2026-12-04 legacy login WebView host compile correction

Core CI #4846 exposed a production Kotlin compile error in the safe-URL predicate: the resolved OkHttp `HttpUrl` was passed directly to a String-based validator. The call now validates its canonical string form. The same correction batch fixes HTTP token underscore acceptance, cookie-name CR/LF validation (without rejecting ordinary `r`/`n` characters), and moves default User-Agent resolution fully onto the main-thread WebView setup. Regression tests cover these boundaries. A fresh Core CI is required; no real WebView/Messenger/device validation is implied.


## 2026-12-04 legacy login CookieManager session boundary

Android CookieManager is process-global. To prevent two legacy login screens from concurrently clearing/reseeding the same browser cookie store, SourceLegacyLoginActivity is declared singleTask. A new login intent reuses the existing Activity, stops the old page, cancels its source-load coroutine, clears the previous navigation/check state, validates the requested source and reloads its session. The source CookieJar remains the durable per-source owner; this Activity serialization protects only the shared transient WebView CookieManager. Core CI #4847 passed before this follow-up; a new Core CI and Android source-switch/device verification are required.


## 2026-12-04 legacy login Cookie source ownership hardening

The legacy login Activity now binds browser-cookie synchronization to a dedicated active-source owner. During a source switch, it flushes the outgoing URL's cookies while the old source is still active, clears that ownership before mutating the selected source ID, destroys/replaces the WebView, and ignores callbacks from the detached WebView instance. The incoming source owns CookieManager only immediately before its first navigation. This closes the mutable-source-ID write race at the host-code level; it does not make Android CookieManager expose complete cookie attributes or establish real device lifecycle correctness. Focused owner tests are added; wait for the new Core CI and API 28+ device validation.


## 2026-12-05 legacy login WebView check-flow failure handling

The previous host implementation already stopped the check flag for main-frame network and TLS errors, but an HTTP error did not stop the check, and `onPageFinished` could still close the Activity without a shared failure-state guard. The next increment centralizes top-level load/check state: main-frame network, HTTP and TLS errors record a failure and cancel the pending check; page completion preserves that failure instead of treating it as success; repeated check taps are rejected while a reload is in flight; and the current page CookieManager contents are merged into the source CookieJar immediately before the check reload. Subresource errors do not mark the login document as failed. Focused pure state tests cover duplicate checks, failure gating, retry reset and source reset. Await the new Core CI; this does not establish Android WebView callback ordering or device acceptance.


## 2026-12-05 Core CI #4851 — legacy login check-flow validation

Core CI #4851 (run `47391404310`) passed for commit `a5d9de2cb65b818e067f0d1b6f02c3b745035a8f`: contract tests, production Kotlin compilation, pinned Rhino artifact restore/checksum verification, extension-source restoration, bounded Rhino host tests and report upload all succeeded. Workflow lint #668 passed. The workflow's historical `assemble-debug` job name is not evidence of APK assembly; this run did not assemble an APK or exercise Android WebView callbacks, Messenger IPC, an emulator or a physical device.

A follow-up read-only audit found that `WebChromeClient.onReceivedTitle()` could overwrite a main-frame network/HTTP/TLS failure already displayed by `WebViewClient`. The next small correction gates title updates while a failure is active and adds a state regression test. This preserves the actionable failure message; it does not alter the navigation/check success decision.



## 2026-12-05 WebView AnalyzeRule interpolation context parity increment

Pinned AnalyzeRule.evalJS() at Legado revision 330e606c4d57e08adc056ff8ab7a4132c784da9 binds book, chapter, chapters, title, nextChapterUrl and fromBookInfo alongside the previous result. The WebView {{JavaScript}} RPC already evaluates the expression in the pinned Rhino host, but the previous adapter restored only result and omitted the request's book/chapter objects.

The interpolation script now reconstructs bounded JSON property objects for book, chapter and chapters, and derives title from chapter.title as upstream does. The additional context is capped at 64 KiB. A Rhino host regression test covers book fields, chapter fields, chapter-list indexing, title, nextChapterUrl and fromBookInfo. This is property-level context compatibility only; it does not recreate every upstream model method or prove Android WebView/Messenger IPC/device behavior. Await Core CI for this increment.


## 2026-12-05 WebView java encoding helper parity correction

Pinned `JsExtensions.kt` confirms `java.encodeURI` uses `URLEncoder` form encoding, not ECMAScript `encodeURI`; the prior app helper had the wrong semantics. Pinned `base64Encode` defaults to Android `NO_WRAP` and exposes explicit Android flag overloads; `base64Decode` exposes both charset and flag overloads. The WebView Java bridge now mirrors these public overloads with a bounded JVM implementation, including URL-safe/no-padding/wrapping flags and explicit charset decoding. Regression tests cover form encoding and the overloads. This closes only these utility overloads; filesystem/archive APIs, app UI/config helpers and the complete upstream JS extension surface remain separately gated or intentionally unsupported for security/host-model reasons. Await Core CI; no real Android WebView IPC/device acceptance is claimed.


## 2026-12-05 Core CI #4854 — Base64 helper import-order correction

Core CI #4854 (run `47394697791`) passed contract tests and pinned Rhino artifact/source restoration, then failed during `:app:compileDebugKotlin`: `RhinoSafeSourceJavaExtensions.kt` placed private Base64 constants before the import block. The constants are moved below all imports. The failure occurred before app unit tests and bounded Rhino host tests; no APK assembly or Android WebView/Messenger/device validation occurred. A new Core CI is required to validate the correction.


## 2026-12-05 Core CI #4855 — stale encodeURI expectation

Core CI #4855 (`47395601864`, commit `92a90c8f26e03169d75abe1c7eb57607439b81b6`) passed integration-contract tests, pinned Rhino artifact verification, extension source restoration, and Kotlin compilation. The app unit-test task then failed one assertion in `RhinoSourceScriptRuntimeTest.exposesOnlyAllowListedSourceJavaHelpers`: its expected `java.encodeURI` output still used ECMAScript URI semantics. Pinned Legado uses Java `URLEncoder` form encoding, which is the implementation now provided; the stale expected string is corrected in the follow-up. The run did not complete the remaining bounded Rhino host validation and did not assemble an APK or validate Android WebView/Messenger IPC/device behavior.


## 2026-12-05 WebView java.toNumChapter compatibility increment

- Core CI #4856 (run 47396287405) passed on `dd4bb9dbc9bbcb5eccdfb1c4bdd5e7933a8408f0`: integration contract tests, production Kotlin compilation, pinned Rhino artifact checksum verification, extension-source restoration, bounded Rhino host tests and report upload. Despite the historical `assemble-debug` job name, this workflow did not assemble an APK or validate Android WebView/Messenger IPC or a physical device.
- Added the pinned `JsExtensions.toNumChapter(String?)` helper to the allow-listed source Java helper and exposed it through the Android `@JavascriptInterface` bridge. The implementation follows pinned `AppPattern.titleNumPattern` and `StringUtils.stringToInt/chineseNumToInt` behavior, including full-width normalization and the upstream `-1` fallback for unsupported numerals.
- Added regression coverage for Arabic/Chinese/financial numerals, full-width digits, whitespace, unmatched text, embedded chapter matches, null and bridge delegation. Await fresh Core CI; no APK, real WebView IPC or device acceptance is claimed.


## 2026-12-05 WebView Java time-format overload parity

Pinned Legado `JsExtensions` exposes `timeFormat(Long)` and `timeFormatUTC(Long, String, Int)`. The safe helper already had numeric timestamp formatting, but the Android `@JavascriptInterface` bridge exposed only String timestamp overloads. Added the upstream Long overloads while retaining the existing String overloads for compatibility, with regression coverage for epoch-zero formatting and equivalence between overloads. This is a focused Java bridge signature correction; await Core CI and do not infer real Android WebView JavaScript overload dispatch or device acceptance from host tests.


## 2026-12-05 WebView ajax timeout signature correction

The pinned `WebJsExtensions.ajax` overload accepts `callTimeout: Int` (default 9000 ms). The Android JavaScript bridge now exposes the matching `Int` parameter rather than a local `Long` variant; the forwarded RPC value remains decimal milliseconds and is still bounded by the existing host timeout policy. A JVM contract test checks the exposed parameter type and forwarding. This does not verify Android WebView's JavaScript-to-Java overload dispatch or device behavior.


## 2026-12-05 WebView RPC timeout integer-width parity

At pinned Legado revision `330e606c4d57e08adc056ff8ab7a4132c784da9`, `ajaxAwait` parses its explicit timeout with `toLongOrNull()`; `connectAwait`, `getAwait`, `headAwait`, and `postAwait` parse with `toIntOrNull()`. The RPC request factory now preserves that per-method distinction. Malformed text and values outside the respective numeric type fall back to the pinned 9000 ms helper default; values that parse successfully still pass through the client's existing 1–120000 ms safety bound. Regression tests cover the Long-versus-Int overflow boundary and valid Int timeout forwarding. This is host-level request-factory validation only; Android WebView/Messenger IPC and device behavior remain unverified.


## 2026-12-05 WebView readTxtFile charset detection increment

Pinned EncodingDetect.getEncode(bytes) uses the ICU charset detector and falls back to UTF-8. The local source download store previously decoded all no-BOM text as UTF-8, which could corrupt GBK and other legacy-encoded imported/downloaded scripts. SourceWebViewTextDecoder now honors an explicit charset, detects UTF-8/16/32 BOMs, delegates no-BOM detection to Android ICU (android.icu.text.CharsetDetector), and falls back to UTF-8 when no match is returned. It retains BOM characters when decoding, matching upstream String(bytes, charset) behavior. Tests inject a detector for deterministic GBK coverage; actual Android ICU runtime behavior still requires API 28+ validation. The source-private path namespace remains intentionally narrower than upstream getFile() and has not been widened.


## 2026-12-05 WebView charset detector source correction

Core CI #4861 showed that android.icu.text.CharsetDetector is unavailable in the compile SDK. The decoder now uses the same ICU-derived eight-class subset shipped by pinned Legado revision 330e606c4d57e08adc056ff8ab7a4132c784da9. Only the unused ParcelFileDescriptor overload and AndroidX nullability annotations are removed; the byte-array detector and recognizers are retained. Online importScriptAwait now preserves raw HTTP bytes and uses this shared decoder instead of the transport's already-decoded response.body. Its cache key version was advanced so old potentially misdecoded script strings are not reused. The vendored code retains original headers and has separate Unicode/ICU license and modification notices. Await fresh Core CI; no Android WebView/Messenger/device behavior is claimed.


## 2026-12-05 Core CI #4862 explicit charset fixture correction

Core CI #4862 reached app unit tests after production compilation and contract/Rhino dependency restoration. Its only reported app test failure was an incorrect expected value in explicitCharsetOverridesBom: a UTF-8 BOM prefix was combined with GBK payload bytes, then the test expected the BOM to survive as U+FEFF under GBK decoding. Pinned Legado's explicit charset overload directly constructs String(bytes, charset(charsetName)); therefore the explicit charset overrides BOM detection and the prefix bytes decode according to GBK. The test now asserts the exact Java String(bytes, GBK) result. No production decoder change was needed. The bounded Rhino host test suite and device/WebView IPC remain unverified until fresh CI and device acceptance.

 
## 2026-12-05 WebView file helper retry and suffix parity

Pinned `JsExtensions.downloadFile(url)` creates `AnalyzeUrl` with its zero-retry default; `importScript(path)` routes network URLs through `cacheFile()` and then the same download method. The local WebView download/import path now uses a dedicated zero-retry default while retaining explicit URL-option retry counts within the existing bounded parser/transport policy. Download file suffix selection now mirrors `UrlUtil.getSuffix()`: strip custom URL options, query and fragment; accept only 1–5 alphanumeric characters; fall back to `ext`. Explicit safe `type` still wins. Regression tests cover the policy.

At the time of this audit, the WebView bridge exposed only async Await file helpers; the subsequent synchronous file helper increment below fills the core download/read/import/cache/delete signatures. Archive helpers and base64 data-URI download remain open. Keep file access source-isolated rather than copying upstream's broader external-cache path mapping.


## 2026-12-05 WebView synchronous file helper ABI increment

The local WebView bridge now exposes the pinned inherited synchronous file helpers `downloadFile(url)`, deprecated `downloadFile(hex,url)`, `cacheFile(url[,saveTime])`, `importScript(path)`, `readTxtFile(path[,charset])`, and `deleteFile(path)`. URL downloads and script imports use the request-correlated foreground RPC; source-private reads and deletes execute against the same app-private hashed directory from the dedicated WebView process. Cache saveTime is represented in the source script cache, including expiry and legacy plain-text cache compatibility. The bridge preserves the source-private path boundary and does not copy upstream's wider external-cache parent-directory access. Hex input is capped at 512 KiB of characters and synchronous script text at 512 KiB for IPC safety. Base64 data-URI download is supported for `data:...;base64,` inputs with bounded payload size and URL-option `type` handling. The upstream ZIP/7z/RAR archive helpers remain open.


## 2026-12-05 Core CI #4865 test compilation correction

The first CI for the synchronous file helper increment reached app unit-test compilation but failed at the new RPC-argument assertion because Kotlin could not infer the nullable generic element type. The test now declares `List<Pair<String, List<String?>>>` explicitly. Production Kotlin compilation and integration-contract tests had already passed; this correction changes only test typing. Await fresh Core CI.


## 2026-12-05 WebView ZIP helper compatibility increment — pending CI

The pinned Legado Java bridge exposes unzipFile/unArchiveFile and getTxtInFolder over its download-file namespace. The local bridge now provides bounded ZIP extraction and direct-child text aggregation inside the hashed source-private namespace. RAR/7z helper calls remain explicitly unsupported until the pinned native archive library's ABI and bundled dependency notices are audited. This is a partial archive compatibility increment, not full ZIP/RAR/7z parity. Await fresh Core CI.

## 2026-12-05 ZIP archive accounting and string-content overloads

A read-only audit after Core CI #4868 found skipped ZIP entries and directory-entry payloads could be drained without contributing to expansion accounting. Extraction and selected-entry reading now count every decompressed byte consumed, enforce per-entry and total expansion caps, and reject duplicate normalized paths. Added strict bounded hexadecimal archive input and source-private binary reads. The Java bridge now exposes both pinned getZipStringContent(url, path) and explicit-charset overloads: absolute HTTP(S) URLs use the existing source-aware download RPC and same-source private file store; non-URL inputs are parsed as bounded hexadecimal bytes. Missing entries return an empty string. RAR/7z remain fail-closed pending native ABI and bundled-license verification. Await Core CI; this is host/contract coverage, not Android WebView/Messenger IPC/device validation.

## 2026-12-05 ZIP text helper Base64 data-URI parity

Pinned `JsExtensions.getZipByteArrayContent()` tests `isAbsUrl()` before passing the input to `AnalyzeUrl`; therefore a Base64 `data:` URI is an absolute URL input, not hexadecimal text. The bridge now routes `data:` ZIP inputs through the same bounded `downloadFile` RPC and source-private byte store used for HTTP(S), reusing the existing Base64 payload limits and decoder. Hexadecimal inputs remain strictly validated. A bridge regression verifies the data-URI dispatch. This closes only the input-classification gap; it does not imply support for every scheme accepted by upstream `isAbsUrl()`.


## 2026-12-05 WebView archive bridge status

- ZIP support is a bounded partial implementation: unzipFile / unArchiveFile, getTxtInFolder, and both getZipStringContent(url, path) overloads are wired through the current source-private namespace. Base64 data: URI ZIP input is forwarded through the source-aware download RPC. Core CI #4874 passed on the exact implementation commit, but that workflow did not build an APK or exercise Android WebView/Messenger IPC.
- Pinned upstream also exposes un7zFile, unrarFile, get7zStringContent (two overloads), and getRarStringContent (two overloads). These remain unsupported. Do not add stubs that imply archive compatibility.
- The candidate native wrapper's submodule/license/ABI audit is incomplete; see docs/licensing.md. RAR/7z must remain fail-closed until the native dependency is approved and safe extraction has bounded entry counts, expanded bytes, paths, file types and output storage.


## 2026-12-05 WebView synchronous importScript Base64 data-URI parity

Pinned AnalyzeUrl recognizes Base64 `data:` URLs as absolute inputs. The synchronous Java bridge previously routed only HTTP(S) `importScript()` inputs through the foreground import RPC and treated `data:` as a local file path. It now sends Base64 data URIs through the existing bounded `downloadFile` RPC, then decodes the returned source-private file with the normal text decoder. The regression test verifies both dispatch and same-source read. This does not expand support to non-Base64 data URLs or arbitrary schemes.


## 2026-12-05 synchronous importScript Base64 data-URI test follow-up

The first Core CI for the synchronous `importScript(data:...;base64,...)` routing change passed production Kotlin compilation but exposed a Kotlin nullable-generic inference error in the regression assertion, not in production code. The test now explicitly types the expected recorded RPC calls as `List<Pair<String, List<String?>>>`. A fresh Core CI is required; until it passes, this bridge behavior remains implementation-pending-validation. Non-Base64 data URLs and arbitrary absolute schemes remain outside the supported subset.


## 2026-12-05 WebView override-URL capture increment

The Android WebView host now exposes the Promise-based adapter `webViewGetOverrideUrlAwait(html, url, js, overrideUrlRegex, cacheFirst, delayTime)`. It runs in the existing isolated nested-WebView task, intercepts matching main-frame HTTP(S) navigation, and resolves with the full target URL without following that navigation. The regex uses bounded full-match semantics (maximum 2048 characters; invalid patterns fail closed). This mirrors the pinned navigation-interception behavior at the host level, but is an async adapter: the original synchronous `webViewGetOverrideUrl` signature is not yet exposed. Core CI #4897 (run 47420456453, HEAD `88bda40874093d05ef9b602600f8ee9fd26f2f15`) passed integration contracts, production Kotlin compilation, app unit tests, pinned Rhino artifact/source checks and bounded Rhino host tests; Workflow lint #714 (run 47420456344) passed. Neither workflow assembled an APK or validated Android WebView JavaScript dispatch, Messenger IPC, emulator or device behavior. The bounded `ajaxAll` / `ajaxTestAll` host bridge has since been added and validated by Core CI #4924; see the 2026-12-05 batch entry below. Remaining gaps include URL-option `webView=true` within batch calls, complete StrResponse.raw/OkHttp Request metadata, the user-interactive verification-code flow, and real Android WebView/Messenger IPC/device validation.


## 2026-12-05 WebView ajaxAll / ajaxTestAll batch and timeout semantics

Pinned \`JsExtensions.ajaxAll(urlList, skipRateLimit)\` and \`ajaxTestAll(urlList, timeout, skipRateLimit)\` create one AnalyzeUrl per URL, preserve input order, and return \`StrResponse[]\`. The local WebView bridge now exposes both synchronous signatures through the existing request-correlated RPC. The batch runner is bounded by URL count, URL length, concurrency, per-response size and total serialized result size; it uses the shared source-aware HTTP gateway and the current source's bounded Rhino runtime.

The host implementation now runs the supported \`@js\` URL rule path, URL-option \`js\` and \`bodyJs\`, and URL-option \`type\` binary-to-hex conversion. URL-option \`timeout\` is a read-timeout override; \`ajaxTestAll\`'s explicit timeout is a separate call-timeout override. The batch AnalyzeUrl default retry count is zero. \`ajaxTestAll\` maps transport errors to the upstream synthetic \`200 OK\` response shape with negative \`callTime\` values; \`ajaxAll\` propagates transport failures. The current JavaScript StrResponse facade supports the common access methods and a Response-like \`raw()\` wrapper, but is not an actual OkHttp Response object.

Known incomplete cases remain fail-closed: embedded default-selector expressions in URL templates and URL-option \`webView=true\` are not yet executed by the batch route. Full raw Response/Request metadata, verification-code user interaction, Android WebView JavaScript-interface dispatch, Messenger IPC and API 28+ device acceptance remain open. Core CI #4924 and Workflow lint #741 passed; these workflows do not assemble an APK or validate a physical device.


## 2026-12-05 synchronous BackstageWebView override-URL bridge

The Java bridge now adds the pinned synchronous `webViewGetOverrideUrl` 4/5/6-argument overloads. The foreground engine routes this synchronous call to the current active service session using the dedicated batch-child transport; it does not enqueue a new parent request. The child carries the original source context, URL, optional HTML/JS, bounded regex, cache-first flag, delay and source cookie snapshot. Service completion occurs only on a matching main-frame navigation interception (or timeout), not merely when the initial page finishes. Bridge contract tests cover overload defaults and RPC argument order. Await CI; no real Android WebView/Messenger/device verification is claimed.

## 2026-12-05 WebView StrResponse.raw() response metadata

The batch WebView StrResponse adapter now carries immutable OkHttp metadata captured before the response body is closed. The snapshot retains the final response code/message/protocol/headers, the actual final-hop Request URL/method/headers/body metadata, response body length/type, request/response timestamps, and bounded network/cache/prior-response chains. The injected JavaScript facade reconstructs nested `networkResponse()`, `cacheResponse()`, and `priorResponse()` objects rather than returning constant nulls. The source-side Kotlin raw facade also exposes request details and nested response metadata without exposing live sockets or streams. A local redirect fixture and batch JSON serialization assertions cover this path. Await CI; no Android WebView JavaScript-interface or Messenger IPC validation is implied.

## 2026-12-05 synchronous BackstageWebView rendering and source-capture ABI — pending CI

Pinned Legado exposes inherited `webView(html,url,js[,cacheFirst])` and `webViewGetSource(html,url,js,sourceRegex[,cacheFirst[,delayTime]])`. The local JavaScript bridge now exposes those synchronous overloads and routes them through the active parent's dedicated nested-WebView child IPC, rather than the ordinary queue. The service reuses its existing source-resource regex capture path and keeps the request's source-scoped CookieJar, timeout, cancellation, cross-origin header filtering and two-child capacity. Source-regex capture returns the matched resource URL, matching the pinned SnifferWebClient behavior; plain webView returns the JavaScript result or document HTML. Host bridge tests assert overload defaults and exact RPC argument order. Await fresh Core CI and lint; no Android WebView/Messenger/device validation is claimed.

## 2026-12-05 synchronous WebView RPC allowlist correction

The first implementation review found the synchronous RPC gate still allowed only network, file and Rhino helpers; the newly wired `webView()`, `webViewGetSource()` and existing `webViewGetOverrideUrl()` calls would therefore be rejected before reaching the foreground executor. Added all three to the allowlist, set their six-argument ceiling and apply a 256 KiB per-argument cap so inline HTML cannot approach Binder's transaction limit. This is a runtime gate correction; await fresh Core CI and lint. Real Android IPC/device validation remains open.


## 2026-12-05 batch AnalyzeUrl WebView URL-option correction

The current batch path supports URL-option webView=true when ajaxAll / ajaxTestAll is invoked from an active source WebView session. SourceWebViewBatchExecutor injects a SourceWebViewClient adapter backed by the parent's dedicated nested-child IPC channel; SourceHttpGateway then routes the resolved URL option through that adapter. POST requests are fetched first and their final HTML/URL are preloaded into the nested WebView. Regression tests cover the GET child route, parent correlation, AnalyzeRule context, POST prefetch, and now webJs plus webViewDelayTime forwarding. Without an active parent session/adapter, the gateway remains fail-closed. Embedded selector-template behavior is still a separate compatibility gate. This host test does not validate actual Android WebView callbacks or Messenger IPC.


## 2026-12-05 interactive WebView verification-code bridge

Pinned Legado `JsExtensions.getVerificationCode(imageUrl)` is synchronous from the source rule's perspective: it opens a verification UI, waits for user input, and returns the submitted text. The Android JavaScript bridge now forwards this helper through the request-correlated synchronous RPC path. The foreground listener displays a source-scoped image and text-entry dialog; submit returns the value to the blocked RPC, while cancel, dismissal, parent-request cancellation and activity teardown terminate the wait rather than leaving a pending callback. The dialog accepts only credential-free absolute HTTP(S) image URLs and uses the bounded source-cookie-aware image loader. Host bridge ABI coverage is added. This is not yet evidence of Android WebView JavaScript-interface dispatch or cross-process Messenger behavior on API 28+ devices; await Core CI and device validation.


## 2026-12-05 verification dialog compile correction

Core CI #4943 compiled the integration-contract suite and restored/verified pinned Rhino inputs, then failed during app production Kotlin compilation because the dialog used `EditText.singleLine` instead of Android's `isSingleLine`. Corrected the property. Await a fresh Core CI; no app unit-test pass, APK, Android WebView/Messenger IPC or device acceptance is claimed.


## 2026-12-05 AnalyzeRule nested-rule prefix parity

Pinned `SourceRule.isRule()` uses `@`, `$.`, `$[`, and `//` prefixes. The local adapter no longer treats every leading single slash as a nested selector rule, so JavaScript regex literals are evaluated by Rhino. A dispatch regression was added; await Core CI.


## 2026-12-05 WebView startBrowser foreground UI increment — pending CI

- Added the pinned `JsExtensions.startBrowser(url, title[, html])` bridge overloads as a request-scoped foreground action. The detail, search and explore hosts now open the existing source-isolated WebView login surface in a generic browser mode, preserving the source CookieJar and source request headers.
- The host action accepts only credential-free HTTP(S) URLs, caps URL/title/preloaded HTML sizes, and rejects script/data schemes. Preloaded HTML is loaded with the requested URL as its base; normal requests load the URL. The browser mode provides back navigation and a completion action, and saves source cookies on exit.
- Added bridge ABI and host-action policy tests. This is only the non-blocking `startBrowser` overload family; `startBrowserAwait` result/refetch semantics remain open. Await fresh Core CI; no Android WebView/Messenger/device acceptance is claimed.


## 2026-12-05 Core CI #4946 follow-up — verification-code bridge test typing

Core CI #4946 reached successful production Kotlin compilation but failed app unit-test compilation because the expected RPC-call assertion inferred a non-null nested list where the recorded calls use nullable string arguments. The fixture now declares the expected value as List<Pair<String, List<String?>>>. This changes test typing only. A fresh CI run is required; startBrowserAwait remains unimplemented, and no Android WebView/Messenger/device behavior is claimed.


## 2026-12-05 AnalyzeRule regex-literal regression fixture correction

Core CI #4947 compiled production sources but failed one app unit test because its JavaScript stub returned true, while the fixture incorrectly expected that intermediate string to be the final extracted text. Pinned AnalyzeRule evaluates {{...}} and then parses the resulting string as a selector. The fixture now returns p@text and asserts the selected page text plus the exact JavaScript expression. This is a test expectation correction, not a production behavior change. Await fresh CI.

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

## 2026-12-05 WebView terminal cancellation and browser Activity race follow-up — pending CI

- Synchronous WebView RPC cancellation now sends a terminal failed `RPC_RESULT` from a non-cancellable delivery section before the foreground coroutine exits. This covers both `getVerificationCode()` and `startBrowserAwait()`: dismissing the foreground UI no longer leaves the JavaScript-interface worker waiting for the five-minute RPC timeout. If the parent request itself was already cancelled, the service safely ignores the late terminal message.
- The `singleTask` browser Activity now registers itself only while its request-correlated continuation remains pending, with a second state check to close the cancellation race between `startActivity()` and Activity creation / `onNewIntent()`. Host tests cover cancellation-before-registration, cancellation-during-registration and duplicate callback IDs.
- Browser completion validation now follows pinned Legado: an absent final URL falls back to the requested URL; only an empty HTML body is rejected, while whitespace-only HTML is accepted. URL scheme/credential and 128 KiB body limits remain enforced.
- Regression tests cover terminal cancellation delivery, Activity registration races and browser result parity. These changes are not yet committed or CI-validated; Android WebView JavaScript-interface dispatch, Messenger IPC timing and API 28+ device behavior remain open.


## WebView JavaScript bridge: getTag()

The bridge exposes the pinned `BaseSource.getTag()` getter as a zero-argument JavaScript interface and returns the current book-source display name. It uses the existing request-correlated `sourceTag` field (falling back to the source identifier only when the display name is absent); it does not return the source key or expose the full source model. Regression coverage checks both the value and the `@JavascriptInterface` annotation. Android WebView runtime dispatch still requires device validation.


## WebView JavaScript bridge: openUrl()

The pinned `JsExtensions.openUrl(url[, mimeType])` overloads are exposed as a request-correlated foreground host action. The current source display name accompanies the action. Search, explore, book-detail, source-catalog and chapter-reader hosts verify the event's source identity and ask the user before opening the external link through Android `ACTION_VIEW`. To avoid arbitrary scheme dispatch, this initial compatibility slice permits only credential-free HTTP(S) URLs and validates an optional MIME type. The upstream `legado://` / `yuedu://` import routes are deliberately not treated as ordinary external links and remain a separate gap. Device-level intent resolution and WebView-to-host IPC remain unverified until physical-device testing.
