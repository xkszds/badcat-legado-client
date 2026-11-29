# R3-S0-ANALYZEURL-RECEIVER-OBJECT-GRAPH-010 — caller-qualified AnalyzeUrl receiver and returned-object graph

## Status

**STATIC AUDIT COMPLETE / RUNTIME PARITY NOT ESTABLISHED.** This closes only the registered Stage-0 documentation slice. No production or test source was changed; no build, test, CI, device, network, WebView or live-source execution was performed.

## Immutable evidence baseline

- Registration start HEAD: `dab94e0cb134c52f03d1f27112ca409880c23bcc`, branch `integration/legado-upstream-runtime`.
- Fixed upstream Legado commit: `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Pinned upstream blobs:
  - `AnalyzeUrl.kt`: `d898c88dfd844d73f06d9396d0b46f39939f7e6c` (1,053 lines).
  - `AnalyzeRule.kt`: `7591a026a072ac8a6fe4902add0795812fe0a0a6`.
  - `BaseSource.kt`: `9f5174d7ad6cb74a7e6b2d1f9260d90e3e8e6baa`.
  - `JsExtensions.kt`: `f6808edd2a0d312e8bd13649935dea444cb82581`.
  - `StrResponse.kt`: `ee9d52e3486cc54d7cf1abda8d6d30ed0756457b`.
- Host snapshot blobs at registration HEAD:
  - `RhinoSourceScriptRuntime.kt`: `879d6ed978894b16271cf5207348176fd040eda7`.
  - `RhinoSafeSourceJavaExtensions.kt`: `6a00e649895c4c1d223b768c6b288632ec033de9`.
  - `BadcatSourceHttpGatewayFactory.kt`: `042bc1401e4b667e903ded5f03a34c27f70cb561`.
  - `SourceHttpGateway.kt`: `8dde6479650379b280d7d237b25366654d69210b`.
  - `SourceRuntime.kt`: `c99001865c1c4eaeae7979af7d5c85daabe9f09c`.
  - `SourceRequestFactory.kt`: `cd70c32bc933a6716692e6043d9634dbcbf10e7e`.
  - `OkHttpSourceRequestClient.kt`: `25de6e42eec8146629060a6c1a142fa0befeacb2`.
- Existing evidence reconciled, not duplicated:
  - Task 026FE audit `docs/audits/task026fe-ordinary-source-java-provider-abi-crosswalk.md`, blob `98d2157c8f4fab0827749f4be2261f7b46959a61`.
  - Task 007 audit `docs/audits/task-r3-s0-analyzeurl-http-options-007.md`, blob `039fe428bba48871299408652388f897e9f47771`.
  - Jsoup Response/Document gap Task 006 audit `docs/audits/task-r3-s0-jsoup-response-contract-006.md`.

## 1. Receiver identity is part of the API contract

Pinned source confirms three distinct ordinary-source evaluator receivers:

| Evaluator | Actual `java` | Other bindings relevant to receiver identity |
|---|---|---|
| `BaseSource.evalJS` | the live `BaseSource` instance | `source` and `sourceApi` are the same instance; `baseUrl`, `cookie`, `cache` are also bound |
| `AnalyzeRule.evalJS` | the live `AnalyzeRule` instance | `source` is its BaseSource; `book`, `chapter`, `chapters`, `src`, `result`, `baseUrl`, `nextChapterUrl`, `rssArticle`, `fromBookInfo` and local rule state are contextual |
| `AnalyzeUrl.evalJS` | the live `AnalyzeUrl` instance | `source` is its BaseSource; `baseUrl`, `page`, `key`, `speakText`, `speakSpeed`, `book`, `result`, `infoMap`, `extraParams`, `cookie` and `cache` are contextual |

Evidence:
- `BaseSource.kt` lines 414–434 explicitly bind `java=this`, `source=this`, `sourceApi=this`.
- `AnalyzeRule.kt` lines 896–932 explicitly bind `java=this` and a different set of rule/result/book/chapter bindings.
- `AnalyzeUrl.kt` lines 82–99 define a stateful request object with key/page/speech/source/ruleData/chapter/timeouts/coroutine context/header/infoMap/extraParams constructor context; lines 395–424 bind `java=this` and its URL-specific variables.

This means an API with the same method name on a generic helper is not receiver parity. A single helper cannot be described as the upstream AnalyzeUrl receiver merely because it has `get`, `connect`, or `ajax`.

The host currently does something materially different:
- `RhinoSourceScriptRuntime.evaluate` creates a `RhinoSafeSourceJavaExtensions` bridge and installs it as `scope["java"]` (host blob above, lines 274–477; the assignment is at lines 457–458).
- It installs separate `RhinoSourceCookieExtensions`, `RhinoSourceLoginExtensions` as `scope["source"]`, and `RhinoSourceCacheExtensions` as `scope["cache"]`; it does not install upstream `sourceApi`.
- The bridge's `getSource()` returns a descriptor `Map<String, Any?>`, not a `BaseSource`. The source/login facade is a different object.
- The bridge is constructed in the per-evaluation path, not as an upstream `AnalyzeUrl` object. The source's lexical/global scope persists, but the Java receiver is a host facade, not the same stateful upstream evaluator instance.

Task 026FE already counted the shared `JsExtensions + JsEncodeUtils` surface (148 declarations / 104 names) and the class-specific surfaces. Its pinned AnalyzeUrl inventory is 20 public declarations / 17 names; only `put` overlaps the main host Java bridge, while 16 AnalyzeUrl-specific names are absent. This audit focuses on what those missing names return and how callers use those objects.

## 2. Pinned AnalyzeUrl return-object graph

The pinned `AnalyzeUrl` class-specific API has distinct object families; they must not be collapsed into one “HTTP response” abstraction.

| Method family | Pinned result type | Object semantics / caller-visible graph |
|---|---|---|
| `getStrResponseAwait` / `getStrResponse` | `StrResponse` | Text response wrapper with nullable decoded `body`, raw OkHttp `Response`, optional `errorBody`, `callTime`, URL/code/message/headers helpers |
| `getResponseAwait` / `getResponse` | `okhttp3.Response` | Real OkHttp response/request/headers/body object graph; caller can inspect headers, request URL and consume `ResponseBody` |
| `getErrResponse` | `okhttp3.Response` | Synthetic HTTP 500 response with request URL, reason/message and stack-trace response body |
| `getErrStrResponse` | `StrResponse` | `StrResponse` combining the synthetic error Response and stack-trace text |
| `getByteArrayAwait` / `getByteArray` | `ByteArray` | Original response octets; data URI path is decoded locally, otherwise `ResponseBody.bytes()` consumes the body |
| `getInputStreamAwait` / `getInputStream` | `InputStream` | Data URI yields `ByteArrayInputStream`; HTTP path returns `ResponseBody.byteStream()`; caller owns stream closure |
| `upload` | `StrResponse` | Multipart request result; file part accepts an arbitrary file value and content type |
| `getGlideUrl` | `GlideUrl` | URL plus resolved request headers/cookie state for image loading |
| `getUserAgent`, `isPost` | `String`, `Boolean` | Derived request metadata; `getSource` and `getTag` retain BaseSource/tag context |

Evidence:
- `AnalyzeUrl.kt` lines 454–589: string response path; `getStrResponseAwait` returns `StrResponse`, and the synchronous overload delegates through `runBlocking`.
- Lines 594–681: `getResponseAwait` and `getResponse` return OkHttp `Response`; `getErrResponse` creates a 500 Response; `getErrStrResponse` wraps it in `StrResponse`.
- Lines 683–726: byte-array and stream paths, including the data-URI branch.
- Lines 731–746: multipart `upload` returns `StrResponse`.
- Lines 795–815: `getGlideUrl`, `getUserAgent`, `isPost`, `getSource`, `getTag`.
- `StrResponse.kt` lines 16–87: `raw` is an OkHttp Response; `body` is decoded text; `errorBody` is an OkHttp ResponseBody; `headers()` returns OkHttp Headers; `raw()` returns the raw Response. The URL/body constructor synthesizes a code-200 response, while the error constructor can retain a real error Response and error body.

### Important distinction: three different Response families

1. `AnalyzeUrl.getResponse()` returns **OkHttp `okhttp3.Response`**.
2. Inherited `JsExtensions.get/head/post` return **Jsoup `org.jsoup.Connection.Response`**. The pinned implementation builds a Jsoup connection, disables automatic redirects, executes the requested method and returns the real Jsoup Response (JsExtensions.kt lines 575–651). Its `.parse()` path is a real Jsoup Document; see Task 006 for the current host shadow-wrapper delta.
3. Inherited `JsExtensions.connect()` returns **Legado `StrResponse`**, not either raw Response class (JsExtensions.kt lines 237–277).

These are not interchangeable aliases. In particular, a Jsoup `Connection.Response` can provide Jsoup parsing/selection behavior, whereas an OkHttp `Response` exposes OkHttp's request, headers and one-shot ResponseBody lifecycle, and `StrResponse` combines a text body with an OkHttp raw response.

## 3. Reachable upstream caller paths

The pinned call-site search and exact source reads identify these concrete uses:

| Returned object | Caller / source path | Contract actually consumed |
|---|---|---|
| OkHttp `Response` | `HttpReadAloudService.kt` line 778 onward | `AnalyzeUrl.getResponseAwait()`, then passes the raw Response into `AnalyzeUrl.evalJS(checkJs, response)` |
| OkHttp `Response` from JavaScript | `defaultData/httpTTS.json` line 28 | Imported `loginCheckJs` reads `response.headers().get("Content-Type")`, consumes `response.body().string()`, logs in and calls `java.getResponse()` again |
| OkHttp `Response` / body stream | `AudioCacheManager.kt` lines 154–158 onward | Checks status/header/request URL and copies `ResponseBody.byteStream()`; closes the Response with `use` |
| `ByteArray` | `BookHelp.kt` lines 553–557 | Fetches image bytes before image decoding |
| `ByteArray` | `LegadoDataUrlLoader.kt` (search result at pinned SHA) | Loads data URL bytes before image decoding |
| `InputStream` | `JsExtensions.kt` lines 510–539 | `downloadFile` copies `AnalyzeUrl.getInputStream()` into a source-cache file and closes the stream with `use` |
| `InputStream` | `LocalBook.kt` (pinned search result) | Uses `getInputStreamAwait()` for remote local-book import |
| `StrResponse` from upload | `DirectLinkUpload.kt` lines 59–64 | Calls `AnalyzeUrl.upload`, then parses returned body/URL to derive a download link |
| `GlideUrl` | `OkHttpStreamFetcher.kt` lines 72–78 | Uses resolved URL and headers to build an OkHttp image request |
| Error `Response` | `HttpReadAloudService.kt` | Calls `getErrResponse`, evaluates login-check JS against that Response, and may return a replacement Response |
| Error `StrResponse` | `Rss.kt` and `WebBook.kt` (pinned search results) | Calls `getErrStrResponse` for source login/check handling |
| `StrResponse` | `BookContent.kt`, `BookChapterList.kt`, `WebBook.kt`, `Rss.kt`, `DictRule.kt`, `BookCover.kt`, review and dialog callers | Consumes decoded text body and response URL/status as the source content input |

This establishes that the AnalyzeUrl surface is not only a URL resolver. Its response, bytes, stream, upload and image objects are consumed by distinct product paths, including reader audio, local-book import, images and direct upload. The App layer must own file, audio, image, Android and network resources; the Runtime contract must still preserve the upstream result types and lifecycle semantics exposed to source scripts.

## 4. Host response graph and exact deltas

### 4.1 Core transport DTOs are buffered values, not Response objects

At the host snapshot:
- `SourceHttpRequest` (SourceRuntime.kt lines 14–26) carries source ID, URL, method, headers, **String? body**, cookie policy, timeout, redirects, retry count and response charset.
- `SourceHttpResponse` (lines 28–39) carries status, final URL, multi-value headers, **String body**, content type, reason phrase, call time and optional retained `bodyBytes`.
- `SourceRequestClient.execute` returns `EngineResult<SourceHttpResponse>`, not an OkHttp or Jsoup Response.
- `OkHttpSourceRequestClient` lines 158–173 executes the request and wraps response handling in `response.use { readResponse(...) }`. Its `readResponse` (lines 265–299) drains the response stream into a bounded byte array, decodes a String, records headers/status/final URL and returns the DTO. The live OkHttp Response and ResponseBody are closed before the DTO is returned. Optional `bodyBytes` preserves octets as a byte array, not a live stream.

### 4.2 Rhino-facing facade is a separate read-only object

`RhinoSafeSourceJavaExtensions.kt` lines 2055–2078 defines `RhinoSourceHttpResponse`:
- `body()/getBody()` return String.
- status/code/message/callTime/url/header/headers expose scalar or Map metadata.
- `raw()/getRaw()` return `RhinoSourceRawResponse`, not the underlying OkHttp Response.
- `parse()` returns `LegadoSourceElement`; `select()` returns the same shadow element family, not Jsoup Document/Element/Elements.
- `RhinoSourceRawResponse` lines 2080–2087 exposes request URL, code, message, headers Map and success flag only; `RhinoSourceRawRequest` lines 2089–2091 exposes only URL.

Consequently the facade cannot satisfy source code that expects `response.body().string()`, `response.headers().get(...)`, an actual `ResponseBody`, `Response.close()`, stream consumption, or the full raw request/response graph. The optional host `bodyBytes` field is not exposed through this Rhino facade.

### 4.3 Method/return-type and wiring matrix

| Upstream entry | Pinned contract | Host snapshot | Result |
|---|---|---|---|
| AnalyzeUrl `getResponse()` / `getResponseAwait()` | OkHttp Response | No same method on `RhinoSafeSourceJavaExtensions` | Missing raw Response contract |
| AnalyzeUrl `getStrResponse()` / `getStrResponseAwait()` | StrResponse | No same method; `connect` is the nearest name | Different owner and return object |
| AnalyzeUrl `getByteArray()` / `getByteArrayAwait()` | ByteArray | No same public Java bridge method | Missing script-visible byte result |
| AnalyzeUrl `getInputStream()` / `getInputStreamAwait()` | InputStream | No same public Java bridge method | Missing stream and close lifecycle |
| AnalyzeUrl `upload(fileName,file,contentType)` | Multipart upload, StrResponse | No upload method; request DTO body is String? | Missing multipart/file object path |
| AnalyzeUrl `getGlideUrl()` | GlideUrl | No same Java bridge method | App image path is separate |
| JsExtensions `get/head/post` | Jsoup Connection.Response | RhinoSourceHttpResponse | Wrong Response class; parse/select return shadow wrappers |
| JsExtensions `connect` | StrResponse | RhinoSourceHttpResponse | Wrong wrapper; raw response semantics differ |
| JsExtensions `ajaxAll/ajaxTestAll` | Array<StrResponse> | Array<RhinoSourceHttpResponse> | Array element type/behavior differs |
| AnalyzeRule `get(String)` / JsExtensions `get(url,headers)` | local variable lookup vs Jsoup Response on different receivers | host one-arg `get(urlOrKey): Any` performs heuristic URL-vs-key dispatch | Overload and receiver collision; not upstream parity |

### 4.4 The default factory does not wire every declared HTTP facade method

This is an additional concrete wiring fact, not merely a signature comparison:
- `BadcatSourceHttpGatewayFactory` lines 22–61 constructs `RhinoSourceScriptRuntime` with `sourceAjax` and `sourceHttpRequestWithTimeout`.
- It does **not** pass `sourceGet`, `sourceHttpRequest` or `sourceHttpRequestNoRedirectWithTimeout`; those retain the runtime constructor's fail-closed defaults (RhinoSourceScriptRuntime.kt lines 183–195).
- Therefore direct `java.ajax` is connected to the bounded `SourceRequestFactory → SourceRequestClient` path and returns only a body String.
- `connect(url, headers, callTimeout)` reaches the wired `sourceHttpRequestWithTimeout` path when a non-null timeout is supplied. The no-timeout path delegates to the unconnected `sourceGet` default; `connect` catches that failure and returns a synthetic status-200 `RhinoSourceHttpResponse` containing the stack trace.
- `get/head/post` use the no-redirect callback. With no timeout they fall through `sourceHttpRequest` (whose default only permits GET and then calls the unconnected `sourceGet`); with a timeout they use the unconnected `sourceHttpRequestNoRedirectWithTimeout` default. The default factory therefore does not establish successful HTTP transport for these methods.
- `SourceHttpGateway.execute` has its own URL-js/bodyJs stages, but the direct `sourceAjax` callback resolves URL and calls the request client directly; it returns response.body and does not apply the gateway's post-response bodyJs stage. This distinction is already identified in Task 007 and is retained here as a caller-path fact.
- The factory KDoc says full bodyJs is unsupported, while the gateway has a bodyJs stage. The correct conclusion remains Task 007's: that stage exists on one gateway path but is not equivalent to AnalyzeUrl's live receiver/order/branch semantics, and direct java.ajax paths bypass it.

## 5. Ownership split for Runtime-3.0

| Responsibility | Correct owner/boundary | Evidence-based current state |
|---|---|---|
| AnalyzeUrl/AnalyzeRule evaluator identity, context, mutable request state and source-script method contracts | Runtime-owned semantic objects | Host currently substitutes a generic bridge and partial bindings |
| HTTP sockets, OkHttp client, cookie jar, DNS/proxy policy, timeouts, cancellation, response buffering | App HostPort / transport adapter | Host has bounded request DTO and OkHttp client; no live Response/stream crosses the boundary |
| Response/StrResponse/Jsoup Response/Document/Element compatibility and conversion rules | Runtime contract with typed transport/parser ports | Host collapses HTTP results to SourceHttpResponse/RhinoSourceHttpResponse and shadow element wrappers |
| Files, multipart file source, image loader, audio output, WebView/browser/UI callbacks | App-owned capabilities exposed through explicit ports | Host currently lacks AnalyzeUrl upload/stream/GlideUrl/WebView object graph |
| Source/book/chapter/rule state and variable stores | Runtime semantic state with App persistence adapters | Current source/cache/login facades are separate objects, not pinned BaseSource/CacheManager identities |

Do not move Android Activity/WebView/SAF/File/Glide/MediaPlayer objects into the pure Runtime. Preserve the upstream source-visible contracts using typed App-owned ports and explicit lifetime/close/cancellation ownership.

## 6. Remaining proof gaps and disposition

Static source inspection now confirms the receiver identity and the principal return-object families/callers. It does **not** prove:
- complete JVM descriptors, Kotlin default/synthetic overload bridges, reflection/Rhino method selection or Release/R8 retention;
- dynamic source-script behavior for the real `AnalyzeUrl` receiver and each response/stream/upload family;
- exact one-shot `ResponseBody`/InputStream closure, cancellation and redirect behavior under every source rule;
- full `StrResponse`, OkHttp Response, Jsoup Connection.Response and Jsoup Document/Elements ABI parity in the current host;
- complete cookie, WebView, DNS, proxy, upload, byte and stream integration.

**Disposition:** Task 010 is COMPLETE as a static Stage-0 receiver/returned-object graph audit. Task 026FE remains PARTIAL / NOT ACCEPTED for the full ordinary-source ABI. Task 007 remains a separate URL-option semantic gap audit. No source implementation is authorized by this result.

Stage-0 remains **IN PROGRESS / NOT ACCEPTED**; Stage-1 remains **NO-GO**; Task 027 remains **BLOCKED**; full pinned Legado compatibility remains **NOT ESTABLISHED**.
