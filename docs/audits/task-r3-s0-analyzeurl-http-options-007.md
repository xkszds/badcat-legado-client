# R3-S0-ANALYZEURL-HTTP-OPTIONS-007 — pinned AnalyzeUrl request configuration and execution-context gap

## Status

**Static source/call-chain comparison complete; Stage-0 overall remains IN PROGRESS / NOT ACCEPTED.** No production implementation, dynamic behavior or compatibility acceptance is claimed.

## Immutable baseline

- Badcat repo/branch: `xkszds/badcat-legado-client` / `integration/legado-upstream-runtime`
- Start HEAD: `03ada35646f3045bfe40713fe928c95f5eae7861`
- Pinned upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`

## Pinned AnalyzeUrl contract

Source: `app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt`, blob `d898c88dfd844d73f06d9396d0b46f39939f7e6c`, 1,053 lines.

- Constructor and source/header/context initialization: lines 82–186.
- `@js:` / `<js>` chain evaluation: line 188 onward.
- `{{...}}` embedded-rule evaluation and one-based page-token replacement: line 216 onward.
- URL resolution and URL-option dispatch: line 248 onward.
- Query/form encoding: line 333 onward.
- `evalJS` bindings and shared source scope: line 395 onward.
- HTTP/WebView response path: `getStrResponseAwait` line 454; `executeStrRequest` line 472.
- Direct response, byte-array and input-stream paths: `getResponseAwait` line 581; client policy line 638; `getByteArrayAwait` around line 700; `getInputStreamAwait` line 715.
- URL-option model: `UrlOption` line 829 onward.

Pinned `UrlOption` fields include method, charset, headers, body, origin, retry, type, webView, webJs, timeout, followRedirects, dnsIp/resolveIp, js, bodyJs, serverID and webViewDelayTime. The execution path applies these fields at different points; they are not all static transport options.

Important pinned behavior:
- URL processing order is `@js/<js>` → embedded `{{...}}` → page tokens → URL/options parse → method-dependent query/form encoding.
- The URL option's method maps POST to POST, HEAD to HEAD, and other values to GET in this pinned `AnalyzeUrl` implementation.
- `js` transforms the resolved URL before request dispatch; `bodyJs` transforms the HTTP response body after the non-WebView request path.
- `type != null` changes `getStrResponseAwait` to return hex-encoded response bytes.
- `webView`/ `webJs` select a distinct BackstageWebView path; POST may first fetch the response body and then load it into WebView, with redirect handling and delay semantics.
- `dnsIp`/alias `resolveIp` changes DNS resolution and has proxy compatibility validation.
- `getResponseAwait`, `getByteArrayAwait`, `getInputStreamAwait`, `upload`, `getGlideUrl` and `getUserAgent` are distinct public paths; a text-only HTTP helper is not a substitute for all of them.
- `evalJS` binds `java=this`, `baseUrl`, `cookie=CookieStore`, `cache=CacheManager`, `page`, `key`, `speakText`, `speakSpeed`, `book`, `source`, `result`, `infoMap` and `extraParams`, and participates in source shared-scope behavior.

## Current Badcat call chain

1. `BookSourceSearchUrlResolver` returns the source's raw `searchUrl`; it does not itself resolve URL syntax (blob `3c7d2adfb89319b27c7a324ea80f75372e835dfd`).
2. `SourceHttpGateway.execute` (blob `8dde6479650379b280d7d237b25366654d69210b`) runs:
   - `LegadoUrlScriptRule.resolve` for `@js:` / `<js>` (line 33);
   - `LegadoEmbeddedRuleTemplate.resolve` for `{{...}}` (line 48);
   - `LegadoUrlResolver.resolve` for URL and options;
   - option `js` before dispatch (line 68);
   - `SourceRequestFactory.create` and the injected transport;
   - option `bodyJs` after response (line 98).
   Therefore option `js` and `bodyJs` are present in this gateway path; do not mislabel them as wholly unimplemented.
3. `LegadoUrlResolver` (blob `7c70fe697d6ed1ce68967cdf70f22d1db5182599`) parses the URL option object and page tokens. It currently explicitly rejects `dnsIp/resolveIp` and `type` (line 83), `webView/webJs` (line 93), and `charset=escape` (line 99). It stores only URL, method, headers, body, timeout, redirects, retry, charset, js and bodyJs in `LegadoResolvedUrl` (line 300). `origin` and `serverID` are App product metadata per the caller-backed Task 026AT matrix, not generic transport fields; their add-to-bookshelf/WebDAV callers must preserve them in the App product flow. `webViewDelayTime` is a source-runtime request field and is not represented by the current resolver/request model.
4. `SourceRequestFactory` (blob `cd70c32bc933a6716692e6043d9634dbcbf10e7e`) merges static source/request headers, applies `LegadoUrlParameterEncoder.prepareRequest` and builds `SourceHttpRequest`. Its supported method set includes PUT/PATCH/PROPPATCH/REPORT in addition to GET/HEAD/POST; this differs from the pinned AnalyzeUrl URL-option method mapping (unknown values fall back to GET).
5. `LegadoUrlParameterEncoder` (blob `1ac60b2a6c136156aae247896ddc7443df8cb7c8`) implements query/form encoding and request preparation. The current resolver/factory still rejects the pinned `escape` charset mode before the encoder can apply its escape behavior.
6. `RhinoEmbeddedUrlScriptEvaluator` (blob `2dd147ae0342c56b8433f9da6bd8de159830423a`) supplies key/page/result/baseUrl/source URL/id/name primitives. The underlying `RhinoSourceScriptRuntime` additionally installs bounded `java`, `cookie`, `source` and `cache` objects at lines 458–476 (blob `879d6ed978894b16271cf5207348176fd040eda7`). Thus it is inaccurate to say the host URL evaluator has no Java/network bindings at all; it has a bounded host facade, but not the pinned `AnalyzeUrl` object or complete upstream API/context.
7. The host `java` value is `RhinoSafeSourceJavaExtensions`, not the actual upstream `AnalyzeUrl : JsExtensions` instance. The host binding does not establish parity for AnalyzeUrl's response/byte/stream/upload/media helpers, and the URL evaluator does not bind upstream `book`, `speakText`, `speakSpeed`, `infoMap` or `extraParams`. The source and cache values are host facades, not the pinned BaseSource and CacheManager objects.

## Confirmed gaps and mismatches

- **Explicitly unsupported:** `webView`, `webJs`, `dnsIp/resolveIp`, `type`, `charset=escape`. WebView is tracked separately in `R3-S0-PLATFORM-WEBVIEW-VERIFY-005`.
- **Silently dropped option fields:** `origin`, `serverID`, `webViewDelayTime` are not represented in `LegadoResolvedUrl`; their actual source callers and observable effects still require closure before deciding whether each is relevant to the book-source contract.
- **Method mismatch:** URL option values outside GET/HEAD/POST can reach transport as PUT/PATCH/PROPPATCH/REPORT, while pinned AnalyzeUrl maps all non-POST/non-HEAD values to GET.
- **Encoding mismatch:** upstream supports `charset=escape` in query/form encoding; the host currently rejects it.
- **Context/API mismatch:** URL scripts run with a bounded host facade and partial context, not the full AnalyzeUrl instance, Book/Source model and all extra bindings.
- **Documentation mismatch:** `BadcatSourceHttpGatewayFactory.kt` comment at line 20 says full bodyJs is unsupported, but the current `SourceHttpGateway.execute` executes `resolved.bodyJs` at line 98. The implementation is ahead of that comment; update the comment only in a separately preregistered source task.
- **Dynamic behavior remains unverified:** no source script, URL option, HTTP fixture or real book source was executed in this audit.

## Acceptance work required before implementation can be called complete

- Fixed-SHA differential fixtures for every URL option, null/default/malformed values, option order, query/form encoding, method fallback, redirect, timeout, retry, charset and source headers.
- Tests for URL `js` and response `bodyJs` using the exact AnalyzeUrl binding context and source shared-scope behavior.
- Explicit tests for `type`, `dnsIp/resolveIp`, `webView/webJs`, `webViewDelayTime`, `serverID` and `origin` caller relevance/behavior.
- Verify byte-array, input-stream, upload and media request paths if they are reachable from book-source scripts or book-source business callers.
- Compare the actual upstream JsExtensions/AnalyzeUrl method signatures and return values rather than accepting same-name helpers.
- Preserve bounded security policy; if an upstream capability is restricted, make it a typed, explicit failure with a source-compatibility decision, not a silently ignored option.

## Scope / exclusions for this Stage-0 slice

- Read-only source and call-chain comparison plus task registration only.
- No production/test source changes, Gradle/dependency changes, UI or database work.
- No CI, build, unit test, device, live HTTP or real-source execution.
- No change to the pinned Legado SHA, no Stage-1 GO, and no full compatibility claim.
- Keep WebView/browser/verification and Jsoup Response ABI as separate registered technical slices.

## Next action

Continue Stage-0 closure of the AnalyzeUrl/JsExtensions object surface and the Jsoup Document/Elements/selector object graph, including all reachable source-script callers. Then consolidate the exact Runtime-3.0 boundary PoC scope and file allowlist. Stage-0 remains IN PROGRESS / NOT ACCEPTED; Stage-1 remains NO-GO; Task 027 remains BLOCKED; full pinned Legado compatibility remains NOT ESTABLISHED.

No CI was queried or audited for this task.


## Reconciliation with the existing Task 026AT authoritative URL-option matrix

The Runtime-3.0 Phase-B addendum §5.5 / Stage-0 audit §24.195 contains a more detailed caller-backed option matrix than this task's initial static pass. This addendum supersedes any overbroad wording above:

- `method`: pinned AnalyzeUrl URL options special-case only POST and HEAD; every other value becomes GET. `getResponseAwait()` treats HEAD as GET, unlike the `getStrResponseAwait()` string-response path. Host resolver/transport accepting PUT/PATCH/PROPPATCH/REPORT is a compatibility mismatch, not an upstream extension to count as parity.
- `charset`: pinned option charset controls query/form encoding; response decoding uses the underlying ResponseBody text behavior, not the URL-option charset. The host currently applies `responseCharset` to response decoding, which is a mismatch. Pinned `escape` is a supported legacy UTF-16-code-unit query/form encoding mode; the host rejects it before dispatch.
- `headers` and `proxy`: upstream source headers include same-site-gated login headers; the source header key `proxy` is extracted into proxy client configuration, then URL-option headers override source headers. The host currently has no proxy field/extraction and may send `proxy` as an ordinary HTTP header. Same-site login-header gating is also not established.
- `body`: upstream accepts `Any?`; blank becomes null; JSON object/array values are serialized; POST defaults to form encoding unless JSON/XML or Content-Type applies; non-POST request builders ignore the body. The host request DTO is String-only and rejects GET/HEAD bodies, so both input shape and behavior differ.
- `retry`: pinned defaults to zero, clamps negative values to zero, and retries every non-success/non-3xx HTTP response regardless of method; it does not retry IOException in the audited `newCallResponse` path. Host retry policy is limited to selected transient status/I/O cases and GET/HEAD. This is a mismatch.
- `timeout`: pinned uses read timeout plus a derived call timeout (at least 60 seconds or twice the read timeout); constructor call timeout can override. Host applies one timeout to connect/read/write/call and rejects some integral floating JSON values. This is a mismatch.
- `followRedirects`: pinned applies the option to both ordinary and SSL redirects. Host deliberately refuses HTTPS downgrade. This is an explicit security divergence and must remain a separately approved policy; do not silently claim exact upstream parity or weaken the normal-source transport.
- `dnsIp/resolveIp`: pinned supports IPv4/IPv6 literal lists, target-host-only DNS override and rejects incompatible proxy combinations. Host explicitly rejects the option and has no DNS HostPort.
- `js/bodyJs`: pinned `js` executes in the live AnalyzeUrl receiver before dispatch. Pinned `bodyJs` transforms the StrResponse body only after XML-prefix handling and only on the non-WebView path. Host SourceHttpGateway has option-js/bodyJs stages, but uses the generic source evaluator rather than the live AnalyzeUrl binding; bodyJs currently transforms the gateway response body too broadly. Direct production `java.ajax` callbacks in the gateway and reading-engine factories use resolver/factory/client lambdas and bypass SourceHttpGateway's js/bodyJs stages.
- `webView/webJs/webViewDelayTime`: pinned dispatches through Hidden/BackstageWebView with page JS and nonnegative delay. Host rejects active WebView options and does not carry the delay. See the separate WebView task.
- `type`: pinned is not only a string-response flag: it selects hex byte-response mode and is also used by upload MIME / download suffix-path callers. Host rejects it; the file/download/upload security contract remains a separate required proof.
- `origin/serverID`: the existing caller audit classifies these as product metadata, not transport fields: `origin` selects a source in the add-to-bookshelf flow and `serverID` selects a WebDAV server in `WebDav.fromPath`. Preserve them in their App product callers; do not label their absence from `SourceHttpRequest` as a generic HTTP transport bug. Their product callers remain outside the source-runtime-only task unless a book-source execution caller is proven.

### Corrected disposition

The earlier note's statement that `origin/serverID` were simply "silently discarded" is too broad; treat them as App product metadata per the caller-backed 026AT result. `webViewDelayTime` remains a source-runtime request gap. Likewise, option-js/bodyJs are present in SourceHttpGateway, but they are not yet upstream-equivalent because their execution receiver/order/branch scope differs and direct `java.ajax` paths bypass them.

**Reference:** `docs/audits/legado-runtime-3.0-phase-b-implementation-addendum.md` §5.5 (Task 026AT), with caller inventory and exact source hashes in Stage-0 audit §24.195. This task remains static/read-only and does not authorize any source/transport change.
