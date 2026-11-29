# R3-S0-HTTP-RESPONSE-006 — pinned Jsoup Response ABI and host-facade gap

## Status

**Static contract comparison complete; Stage-0 overall remains IN PROGRESS / NOT ACCEPTED.** No production implementation or runtime acceptance is claimed.

## Immutable baseline

- Badcat repo/branch: `xkszds/badcat-legado-client` / `integration/legado-upstream-runtime`
- Start HEAD: `f16a678a08edc976da12a444e8d15a4163fa7482`
- Legado pin: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`
- Legado Jsoup dependency: `1.23.2`, version catalog blob `88170041bfea4b98b3269955f5db3704691134aa`
- Exact Jsoup source: `jhy/jsoup@fbc7775c462f5b023d8db54c9a73d7ec17d53300`, `Connection.java` blob `ad92c46c8530cc77765e8f59d3d1df7e01c50dbc`.

## Pinned upstream entry points

- `Legado JsExtensions.kt` blob `f6808edd2a0d312e8bd13649935dea444cb82581`:
  - `get(url, headers)` and timeout overload: lines 575–600.
  - `head(url, headers)` and timeout overload: lines 601–628.
  - `post(url, body, headers)` and timeout overload: lines 629–656.
  - All three return `org.jsoup.Connection.Response`, not a Legado-specific reduced response DTO. The calls use `followRedirects(false)`, source headers, the source rate limiter and a per-call timeout.
- Pinned Jsoup `Connection.Base` contract (source lines 505–720) includes:
  - URL and method getters/setters;
  - `header(name)`, `headers(name)`, header mutation/add/remove;
  - `hasHeader`, `hasHeaderWithValue`;
  - `headers()` as a single-value map and `multiHeaders()` as a multi-value map;
  - cookie getter/setter, `hasCookie`, `removeCookie`, and `cookies()`.
- Pinned Jsoup `Connection.Response` contract (source lines 936–1078) additionally includes:
  - status code/message, charset getter/setter, content type;
  - `parse()`, `readBody()`, `body()`, `bodyAsBytes()`;
  - `readFully()`, deprecated `bufferUp()`, `bodyStream()`, and `streamParser()`.
  The body methods have observable buffering/consumption behavior; they are not interchangeable aliases for a pre-decoded String.

## Current Badcat host implementation

- `RhinoSafeSourceJavaExtensions.kt` blob `6a00e649895c4c1d223b768c6b288632ec033de9`, line 2055 onward defines `RhinoSourceHttpResponse`.
- Current facade exposes `body()`, `getBody()`, `code()`, `statusCode()`, `isSuccessful()`, `message()`, `callTime()`, `getCallTime()`, `url()`, `getUrl()`, `header(name)`, `headers(name)`, no-arg `headers()`, `raw()`, `getRaw()`, `parse()`, `select()`, `charset()`, and `toString()`.
- Important ABI/behavior mismatches:
  1. Host `header(name)` returns only the first stored value. Jsoup `header(name)` joins multiple values per its contract.
  2. Host `headers(name)` returns a String alias. Jsoup `headers(name)` returns a list of values.
  3. Host no-arg `headers()` returns `Map<String, List<String>>`. Jsoup no-arg `headers()` returns `Map<String, String>`; the multi-value map is `multiHeaders()`.
  4. Host has no `bodyAsBytes()`, `bodyStream()`, `readBody()`, `readFully()`, `bufferUp()`, or `streamParser()`.
  5. Host has no `cookies()`, `cookie(name)`, `hasCookie(name)`, response cookie mutation, `hasHeader`, `hasHeaderWithValue`, `method()`, or charset setter.
  6. Host `parse()` returns `LegadoSourceElement`, not Jsoup `Document`; `select()` likewise returns the host selector facade rather than Jsoup `Elements`.
  7. Host `raw()` / `getRaw()` are custom additions; their request facade contains only a URL and must not be mistaken for the pinned `Connection.Response` ABI.
- `SourceHttpResponse` in `integration-contract/.../SourceRuntime.kt`, blob `c99001865c1c4eaeae7979af7d5c85daabe9f09c`, lines 27–38 stores status, final URL, multi-value headers, decoded body, content type, status message, call time and optional original body bytes. It does not store the original request URL or HTTP method.
- `OkHttpSourceRequestClient.readResponse`, blob `25de6e42eec8146629060a6c1a142fa0befeacb2`, lines 265–304 consumes the response stream eagerly, buffers all bytes, decodes the String and returns both. Therefore the current host response is fully buffered before Rhino receives it. That is safe and bounded, but differs from Jsoup's stream/buffer lifecycle and must be modeled intentionally rather than silently equated.
- Static repository search found no `bodyAsBytes` or `multiHeaders` implementation/call sites in the current host. Existing `RhinoSourceScriptRuntimeTest` does not provide a contract suite for the full Jsoup Response ABI.

## Static conclusion

**Confirmed compatibility gap:** `java.get/head/post` return a reduced custom response facade, not a behaviorally equivalent pinned Jsoup `Connection.Response`. There are both missing methods and return-shape/semantics mismatches (`header`, `headers(name)`, `headers()`, `parse()`). The existing `bodyBytes` transport field is not enough while the Rhino-visible facade does not expose the pinned byte and stream APIs.

The pinned response surface is mutable as well as readable. A future implementation must decide each mutator's exact semantics and preserve chaining/return types; silently throwing for all mutators or returning a generic map would not be full compatibility. If the safe host boundary intentionally restricts some methods, each restriction needs an explicit source-compatibility decision and tests, not a same-name placeholder.

## Required next implementation design

1. Build a typed, source-scoped response object that records request method/URL, final URL, status, ordered/multi-value headers, cookies, content type/charset, bytes and body-consumption state.
2. Preserve Jsoup 1.23.2 method names, overloads, return shapes, null behavior, case-insensitive header semantics, cookie parsing and chaining behavior where those methods are exposed to Rhino.
3. Preserve bounded transport policy and source isolation. Do not expose OkHttp `Response`, sockets, raw streams or unrestricted network objects to Rhino.
4. Define a bounded stream facade and explicit body state transitions for `bodyStream`, `bodyAsBytes`, `readBody`, `readFully`, `bufferUp`, `parse` and `streamParser`; test repeated and mixed consumption sequences against pinned Jsoup.
5. Provide a Jsoup-compatible Document/Elements surface for `parse`/selectors, or a narrowly scoped adapter with differential proof. Current `LegadoSourceElement` must not be assumed equivalent.
6. Add fixed-SHA contract tests for multi-value headers, cookie duplicates/attributes, absent/null values, non-UTF-8 bodies, binary bodies, body-stream consumption, redirect-disabled responses, HEAD/empty body, parse repeatability and mutator chaining.
7. Keep all host transport and response limits; do not wire a test fake into production.

## Scope / exclusions for this Stage-0 slice

- Read-only comparison and registration only; no production or test source edits.
- No Gradle/dependency/version changes; upstream Jsoup stays pinned at 1.23.2.
- No CI, build, unit test, device, live-network or real-source execution in this slice.
- No change to WebView/browser/verification task `R3-S0-PLATFORM-WEBVIEW-VERIFY-005`; it remains a separate platform boundary.
- No Stage-1 GO, no acceptance-gate promotion and no full Legado compatibility claim.

## Next action

Continue the Stage-0 API/ABI inventory with the remaining AnalyzeUrl/HTTP request configuration and Jsoup selector/Document surface, then consolidate the exact Runtime-3.0 boundary PoC scope and file allowlist. Stage-0 remains IN PROGRESS / NOT ACCEPTED; Stage-1 remains NO-GO; Task 027 remains BLOCKED; full pinned Legado compatibility remains NOT ESTABLISHED.

No CI was queried or audited for this task.
