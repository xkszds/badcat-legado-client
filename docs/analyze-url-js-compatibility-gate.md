## Current parity correction — third-category record 378 (2026-12-21)

- The constructor-time login-header eligibility decision uses the original unexpanded `mUrl`; template expansion and URL-option `js` run later. The nested adapter now carries that original string separately through `LegadoUrlResolver` and `SourceRequestFactory`, so the login-session wrapper cannot recompute eligibility from the rewritten transport URL.
- The resulting behavior intentionally follows pinned upstream even when URL-option `js` rewrites a same-site URL to a cross-site destination after the initial credential decision. This is not a post-redirect credential policy.
- Regression source added for both original-cross-site → rewritten-same-site and original-same-site → rewritten-cross-site. NOT RUN; production nested host remains gated and PoC-3 remains NOT VERIFIED / NOT APPROVED.

## Current parity correction — third-category record 376 (2026-12-21)

- `webJs` without an active `webView` and `webJs` on a binary `type` response are ignored by pinned `AnalyzeUrl`; they are not standalone executable script stages. The nested adapter now ignores them rather than rejecting the request.
- Binary `type != null` returns before `bodyJs`; XML declaration insertion precedes `bodyJs` for ordinary text responses. The nested adapter now follows this order.
- This does not enable the production nested host. PoC-3 gates remain NOT VERIFIED / NOT APPROVED; tests are authored but NOT RUN.

# AnalyzeUrl JavaScript compatibility gate

Pinned upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`

Inspected upstream source:
- `app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt`
- `app/src/main/java/io/legado/app/model/analyzeRule/RuleAnalyzer.kt`
- `modules/rhino/src/main/java/com/script/ScriptBindings.kt`
- `modules/rhino/src/main/java/com/script/rhino/RhinoScriptEngine.kt`

## Upstream URL processing order

Pinned `AnalyzeUrl.initUrl()` runs:

1. `analyzeJs()`: handles `@js` / `<js>...</js>` and `@result` chaining.
2. `replaceKeyPageJs()`: passes every balanced `{{...}}` expression directly to `evalJS(it)`, then replaces page-list tokens.
3. `analyzeUrl()`: separates the URL and optional JSON options, resolves the URL, applies options, and encodes query/form parameters.

Important boundaries:
- In AnalyzeUrl, every `{{...}}` expression is JavaScript. A leading `@` does not switch it to AnalyzeRule CSS/XPath/JSONPath selector evaluation.
- AnalyzeUrl does not expand AnalyzeRule's persistent `@get:{...}` / `@put:{...}` directives in the URL string.
- Template evaluation happens before query/form encoding. Query and form use distinct encoding paths, charset selection, existing-escape checks, and the special `escape` mode.
- Embedded expression conversion maps null to empty text, preserves strings, formats integral doubles without a decimal suffix, and otherwise uses `toString()`.

## Current bounded integration

- `SourceHttpGateway` expands `@js` / `<js>` first, then the URL's `{{...}}` expressions, then calls the static URL resolver and request factory.
- `BadcatSourceHttpGatewayFactory.create()` injects a per-request evaluator for the actual `BookSource`; the app's `BadcatReadingEngineFactory` constructs its gateway through this factory.
- URL-mode templates explicitly use `analyzeUrlMode`: all `{{...}}` expressions go through the JavaScript evaluator; AnalyzeRule `@get/@put` expansion is disabled. The gateway enters this stage only when `{{` is present.
- Parser-owned SourceRule templates use the separate default mode, retaining their selector dispatch, JSONPath expansion, and persistent `@get/@put` behavior.
- The bounded source runtime supplies the request/source bindings it supports. `java.ajax` is routed through the bounded source HTTP adapter; this is not the unrestricted upstream Java/Android host ABI.
- URL-option `js` and `bodyJs` are routed through the same source runtime. XML-prolog handling and binary `type` responses retain their upstream-specific branch ordering: XML without a declaration is prefixed before bodyJs and skips bodyJs; XML with a declaration continues to bodyJs; binary `type` returns before WebView/bodyJs (records 376–377).

## Remaining compatibility boundaries

This is not full upstream Rhino parity. In particular, the full upstream host object graph and lifecycle are not reproduced: `cookie`, `cache`, `source`, `book`, `infoMap`, shared-global scope semantics, every `java.*` extension, login/session state, WebView and `webJs` remain incomplete or unsupported. URL-mode `@get/@put` are intentionally not run because pinned AnalyzeUrl does not run them; parser-owned rules may still use them.

Do not enable unrestricted host APIs or WebView merely to make a script pass. Complete the Phase 2 URL/rule semantics first; full Rhino extension APIs, BaseSource, and JS lifecycle belong to Phase 3.

## Parameter encoding

`LegadoUrlParameterEncoder` ports the pinned `AnalyzeUrl.encodeParams` / `NetworkUtils.encodedQuery` / `encodedForm` behavior: query-safe characters, upstream already-encoded detection, segment-wise form encoding, charset selection, and legacy `escape` mode. It is wired into `SourceRequestFactory` after URL-template and URL-option JS processing. Non-POST query strings are encoded before request dispatch; POST bodies are form-encoded only when the exact `Content-Type` header is absent and the body is neither JSON nor XML. The resolver keeps a URI-safe query for URL resolution and restores the raw query for URL-option JS so encoding is applied after that script stage.

## Task 1055 — AnalyzeUrl template-mode parity

Pinned upstream `AnalyzeUrl.replaceKeyPageJs()` always calls `evalJS()` for each `{{...}}`. The local shared template helper previously routed leading-`@` expressions to AnalyzeRule and expanded `@get/@put` before URL evaluation. Added explicit AnalyzeUrl mode, disabled persistent variable expansion in that mode, and restricted the gateway's template entry condition to `{{`. Parser-owned SourceRule template behavior remains separate. Regression source covers leading-`@` JavaScript dispatch and the non-expansion of URL-stage `@get/@put`.

Commits: production `448e65c8`, `4aef75a7`, `7885908b`, `5b3192cc`, `2c9cc153`; tests `1bb706f5`, `0a3046a3`.

## Verification

Task 1055 was checked against the pinned upstream source and current GitHub call chain; changed files were read back from GitHub. The new repository tests have **not** been executed. No Gradle build, CI validation, device test, or APK build is claimed. The historical standalone `kotlinc` encoder smoke check does not validate this task or the full Android project.


## Task 1469 — Restore the app AnalyzeUrl entry point

- Added the fixed-package app adapter used by existing `JsExtensions.kt` calls. It evaluates URL `@js` / `<js>`, AnalyzeUrl-mode `{{...}}`, static UrlOption parsing and URL-option `js` before shared request encoding.
- Text responses, binary `type`, raw Response and InputStream paths use the factory-installed `SourceLoginSessionRequestClient` through `SharedHttpHelperAdapter`; the app-owned source CookieStore and request limiter are reused.
- This restores the missing call-site type and its current network surface, not the complete upstream ABI. Nested UrlOption, mutable header map, Glide/media, multipart, WebView/webJs and full exception/timing parity remain open. Tests are source-only and unexecuted.


## Task 1471 — Mutable AnalyzeUrl headers and CookieStore

- The app AnalyzeUrl adapter now replays live JS mutations to `headerMap` into the shared SourceRequestFactory, including edits, additions and removals. Source-level proxy metadata is kept separate from URL-option/script-added ordinary headers.
- Per-request cookie merging and the CookieJar marker use the app's existing CookieStore facade and shared transport; no parallel cookie owner is created. Regression source was added but not executed.


## 2026-12-21 — Nested java.ajax URL-option scripts connected (record 295)

The production BadcatSourceHttpGatewayFactory now supplies the previously dormant nested host callback. Within an active Rhino source evaluation, nested java.ajax expands AnalyzeUrl-mode {{...}} expressions, evaluates URL-option js before transport and bodyJs after the response, and sends only the network operation through the suspend bridge. This preserves the existing source scope and avoids re-entering the per-source mutex. The direct adapter remains fail-closed when no approved nested evaluator is supplied. Tests are authored but NOT RUN; webView/webJs are supported by the opt-in BackstageWebView host path only when an actual source-bound BaseSource is supplied; production roots remain gated pending PoC-3. webJs without an active webView is ignored by pinned AnalyzeUrl (record 376); this supersedes the earlier statement in this historical section. dnsIp/resolveIp and binary type are supported by the shared SourceRequestFactory/transport path.
