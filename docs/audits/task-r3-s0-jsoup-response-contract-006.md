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


## Downstream `parse()` / Document / Element / Elements object-graph closure

The `parse()` mismatch is not just a different Kotlin return class. The pinned Jsoup 1.23.2 object graph is much larger than the current host wrappers.

Pinned source at `jhy/jsoup@fbc7775c462f5b023d8db54c9a73d7ec17d53300`:

- `Document.java`, blob `fccb2ed2a3cde358986920e91382b24c3c49d080`, 597 lines: public document operations include location/connection, head/body, forms/expectForm, title get/set, createElement, text, charset, clone/shallowClone, output settings, parser and quirks mode.
- `Element.java`, blob `b91e8e608c88d10290eacc1f0da8fffd1cf19082`, 2,203 lines: public operations include attributes/dataset, tag/id/class mutation, parent/parents, indexed child and children, text/data nodes, CSS/XPath selection, node selection, DOM append/prepend/insert/before/after/wrap/empty, sibling traversal, getElementsBy* families, text/wholeText/ownText, class list, val, html get/set, clone, remove attributes, root, traverse and node visitors.
- `Elements.java`, blob `aaca336fd1657107cd18719e5e780e12d3ccbc74`, 794 lines: collection-wide attribute/class/value/text/HTML operations, eachAttr/eachText, append/prepend/before/after/wrap/unwrap/empty/remove, select/not/eq/is, next/prev/nextAll/prevAll, parents, traversal, forms/comments/textNodes/dataNodes and indexed mutation.

Current host wrapper:

- `integration-contract/src/main/kotlin/app/badcat/engine/LegadoSourceElement.kt`, blob `768cd47e61cff1f4778c757126134749af191e7b`.
- `LegadoSourceElement` currently exposes a limited read-oriented subset: text/html/attr/hasAttr/val/data/select/selectFirst/first/last/parent/parents/next/prev/siblings/size/getLength/get/toArray/ownText/tagName/className/id/hasClass/absUrl/children/toString.
- `LegadoSourceElementList` extends `java.util.AbstractList` and exposes only list indexing/size/first/last/getLength; it is not Jsoup `Elements` and does not expose its collection-wide methods.
- Each call reconstructs Jsoup `Elements` from stored HTML fragments via `Jsoup.parseBodyFragment`; selected nodes are serialized back to HTML and reparsed. This does not preserve live node identity, document head/title/forms/location, DOM mutation state, all parent/sibling relationships or the full Jsoup collection API.
- The wrapper's selection-context bookkeeping preserves a few common `.first().next()` / `.last().prev()` cases, but it is not a replacement for Jsoup's actual node tree and traversal semantics.
- `LegadoSourceElementTest.kt`, blob `d7c095630d3eb77ffa333da8eea835e29bc7d634`, covers common read/traversal helpers only; it does not test the full Document/Element/Elements surface, mutations, repeated selection after mutation, XPath/XPath node selection, forms or parser/output settings.

**Conclusion:** the host's current `parse()` / `select()` return graph is a deliberately narrow shadow facade, not the pinned Jsoup `Document` / `Element` / `Elements` ABI. This affects `java.get/head/post(...).parse()` as well as any JS extension that returns a `LegadoSourceElement`. Full compatibility requires either using the actual pinned Jsoup objects through a reviewed Rhino-safe boundary, or proving a complete behaviorally equivalent adapter. Extending the current wrapper with a few more convenience methods is not sufficient evidence.


## Corrective path distinction — real Jsoup Document path vs host shadow element path (2026-11-30)

A closer caller-to-return-type trace narrows the earlier statement that the host's `parse()/select()` graph is a shadow facade. That statement is true for the response/helper paths below, but **not for every HTML parsing entry point**.

### Four distinct entry paths

| Entry point | Exact host implementation / return type | Compatibility classification |
|---|---|---|
| `java.parseHtml(content)` | `RhinoSafeSourceJavaExtensions.parseHtml(String): org.jsoup.nodes.Document` → `org.jsoup.Jsoup.parse(content)` | Real Jsoup `Document`, not a host shadow DTO |
| `java.parseHtml(content, baseUri)` | `parseHtml(String, String): org.jsoup.nodes.Document` → `Jsoup.parse(content, baseUri)` | Real Jsoup `Document`; base URI is retained by Jsoup |
| `java.getElement(rule[, content])` / `java.getElements(rule[, content])` | Returns `LegadoSourceElement` / `LegadoSourceElementList` | Narrow host wrapper/list, not Jsoup `Element` / `Elements` |
| `java.get/head/post(...).parse()` / response `.select(selector)` | `RhinoSourceHttpResponse.parse(): LegadoSourceElement`; `select(): LegadoSourceElement` | Host wrapper path; differs from pinned `Connection.Response.parse(): Document` |

### Dependency and source proof

- Host app `app/build.gradle.kts`, blob `c7b26e4d025f8b247d421050c32fe122987046b1`, declares `implementation("org.jsoup:jsoup:1.23.2")` at line 142. Host `:integration-contract`, blob `07ddcb75674723c31bbf43b44435670c44387e24`, also declares Jsoup 1.23.2 at line 49.
- Host `RhinoSafeSourceJavaExtensions.kt`, blob `6a00e649895c4c1d223b768c6b288632ec033de9`, declares `getElement` / `getElements` at lines 250–261 and the two authentic `parseHtml` overloads at lines 263–268. Both parseHtml methods return `org.jsoup.nodes.Document` directly.
- The same host file declares `RhinoSourceHttpResponse.parse()` and `select()` at lines 2074–2075; both return `LegadoSourceElement`. Its body is already eagerly buffered by the host transport, and the wrapper reparses it as a body fragment.
- `LegadoSourceElement.kt`, blob `768cd47e61cff1f4778c757126134749af191e7b`, stores serialized HTML fragments and reconstructs a fresh `Elements` collection through `Jsoup.parseBodyFragment` on access. Selection serializes `outerHtml()` and constructs new wrappers. This confirms the wrapper does not preserve live Jsoup node identity or mutation state.
- Pinned Jsoup `Connection.java`, blob `ad92c46c8530cc77765e8f59d3d1df7e01c50dbc`, declares `Response.parse(): Document`; pinned `Document.select(...)` returns `Elements`, and `Elements.first()/last()` return `Element`. Therefore response `.parse()` is a return-type mismatch even though the host separately exposes a genuine Jsoup Document through `java.parseHtml`.
- Existing exact-code-SHA Debug Rhino inventory (artifact `15290636061`, code SHA `0b908512268602b78878527d994df4399fff143b`) already records Jsoup `Document` and `Elements` as Rhino-returned object classes. It does not contain a separate `Element` object record. This is consistent with the direct parseHtml path but is not proof that every nested `Element` return/call chain was dynamically invoked and inventoried.

### Corrected conclusion and remaining gap

1. Do **not** claim that Badcat has no real Jsoup Document/Elements support: `java.parseHtml` exposes the pinned Jsoup 1.23.2 classes directly, and the dependency version matches the pinned upstream Jsoup version.
2. Do **not** claim that this closes response parsing or the `getElement(s)` helpers: those still return `LegadoSourceElement` / `LegadoSourceElementList`, with a reduced read-oriented API and fragment-reparse semantics.
3. `java.get/head/post(...).parse()` still does not return the pinned `Document`, and its response facade still lacks Jsoup response body/stream/cookie/header mutators. The real parseHtml helper is not a substitute because source scripts expect the response's final URL, headers and response lifecycle to remain attached to the parsed Document.
4. The actual Jsoup `Element` object reached through `Document.select()` → `Elements.first()/get()` needs an explicit nested-return Rhino inventory and differential invocation proof. The current artifact's Document/Elements rows alone do not establish this.
5. No source/test/Gradle changes, test/build/CI/device/network/live-source execution were performed. This is a static correction only; Stage-0 remains IN PROGRESS / NOT ACCEPTED and Stage-1 remains NO-GO.

**Supersedes:** any unqualified reading of the earlier sentence “the host's current `parse()` / `select()` return graph is a deliberately narrow shadow facade”. The precise statement is: the HTTP response `parse()/select()` and the `getElement(s)` rule-helper paths are shadow wrappers; the separate `java.parseHtml()` path returns authentic Jsoup `Document` / `Elements`.


## Addendum — static Rhino eligibility of authentic Jsoup nested Element returns (2026-11-30)

The previous statement that nested `Element` visibility is unproven can be refined using the exact current Rhino wrapper source. The static class/wrap path is permissive for Jsoup; the remaining gap is invocation-level evidence, not an explicit class-shutter denial.

- `RhinoClassShutter.kt`, blob `e9033fa47753038751191926a4f898bf5680c05b`, protected class/package list at lines 49–120 blocks Java reflection/process/file/database/Android internals, `com.script`, `org.mozilla`, `sun`, etc. It does **not** block `org.jsoup.nodes.Document`, `org.jsoup.nodes.Element` or `org.jsoup.select.Elements`.
- `RhinoWrapFactory.kt`, blob `4a3d8c30329664e725cb64ae89a88a5dfe4ebc6a`, `wrapAsJavaObject` at line 53 sends ordinary permitted objects through `CatchableNativeJavaObject`; it special-cases Jsoup `Elements` at lines 58–74 as a Rhino Java list.
- `CatchableNativeJavaObject.kt`, blob `d53d606745c8e31a9feeff96b87c2c835b1dfcaa`, `CatchableNativeJavaList.get(index)` at lines 71–78 uses the declared generic element type and calls `context.wrapFactory.wrap(..., elementType)`. The wrapper therefore has an explicit static path to wrap an `Elements` indexed item as its declared `Element` type.
- Combined with the authentic `java.parseHtml` overloads and Jsoup `Document.select()` / `Elements.first()/get()` signatures, the code is **statically eligible** to expose real Jsoup `Element` objects and their public methods to Rhino. This is stronger than saying the class is blocked or wholly unavailable.
- The exact-code-SHA artifact `15290636061` still has no separate `Element` object record, and no source script was dynamically executed through `parseHtml().select().first()` or `get()` in this read-only audit. Thus method dispatch, returned wrapper identity and actual property access remain **not dynamically demonstrated**.
- **Security note:** this is not a per-method allowlist. Once a Jsoup object is returned, its public methods are exposed through the generic wrapper subject to class-level visibility. Keep the real parseHtml path separate from the restricted response/helper wrappers when designing the eventual compatibility boundary.

**Corrected status:** actual Jsoup `Element` is not explicitly denied by the class shutter and the wrapper contains a generic-element wrapping path. The remaining uncertainty is whether the exact nested return chain behaves as expected in the running Rhino version; it requires a separately registered focused runtime contract test, not a broad CI audit.


## R3-S0-JSOUP-RHINO-ELEMENT-INVOCATION-008 — registration (2026-11-30)

The current static evidence shows that Jsoup classes are not denied by the class shutter and that the wrapper contains a typed `Elements` index-to-`Element` path. It does not prove that Rhino successfully invokes the nested return chain.

- Start HEAD: `f404d37131bcce2bd407c244017bfc446eea3483`; branch `integration/legado-upstream-runtime`; upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Allowed test file: `app/src/test/kotlin/app/badcat/client/runtime/RhinoSourceScriptRuntimeTest.kt`; add a focused test that evaluates `java.parseHtml(...).select(...).first()/get(0)` and nested `Element.select(...).first()` through the real source runtime. Compare tag, attribute, text, parent/child and absolute-URL method results with direct Jsoup 1.23.2 for the same fixture.
- Documentation files allowed: this note and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- No production, Gradle, dependency, workflow, UI, DB/schema or data changes. No HTTP-response facade, shadow-element wrapper or security-policy changes.
- Acceptance is limited to the nested real Element Rhino invocation path; it does not establish complete Jsoup ABI compatibility. A failure blocks acceptance and requires a separately registered production-fix task.
- Validation command: `:app:testDebugUnitTest --tests app.badcat.client.runtime.RhinoSourceScriptRuntimeTest`; all broader results must be tied to the exact resulting SHA.
- Status: REGISTERED / IN_PROGRESS. Stage-0 remains IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


## Addendum — dynamic nested Jsoup Element invocation verified on exact CI SHA (2026-11-30)

The registered test was present and did execute; an earlier report review looked only at `RhinoSourceScriptRuntimeTest.xml` and therefore missed its actual JUnit class. The two Jsoup tests are members of `BadcatSourceHttpGatewayFactoryAjaxTest` (the class begins at line 2429 in source blob `a714926e2fa4b9841770471c18274c2dde4538d5`).

- Exact current source/test SHA: `4388850cfe1e5b0c9958a03400e9cdf8fb15c844` (#3918, run ID `46322861891`).
- Artifact `15334723912` contains `TEST-app.badcat.client.runtime.BadcatSourceHttpGatewayFactoryAjaxTest.xml`: 4 tests, 0 skipped, 0 failures, 0 errors.
- The XML explicitly lists `authenticJsoupElementReturnsRemainCallableAcrossNestedRhinoWrappers` (0.015s) and `supportsLegadoOrgJsoupParseSelectSiblingAndRemoveFacade` (0.326s) as passing testcases. The same two testcases also appear in #3916 artifact `15335061064` and #3917 artifact `15335246791`.
- Therefore the focused contract test dynamically exercised `java.parseHtml` → real Jsoup `Document.select` → `Elements.first/get` → nested real `Element.select().first()`, parent/child traversal and primitive method results against Jsoup 1.23.2; the exact source/test SHA #3918 run's entire Third-category suite also passed (365 JUnit tests, 0 failures/errors/skips per retry summary).
- **Validation-selector correction:** the registered test class is `app.badcat.client.runtime.BadcatSourceHttpGatewayFactoryAjaxTest`, not `RhinoSourceScriptRuntimeTest`. The correct isolated command is `:app:testDebugUnitTest --tests app.badcat.client.runtime.BadcatSourceHttpGatewayFactoryAjaxTest`. The broad suite evidence proves the target test passed on #3918, but a separate isolated invocation has not been run.
- **Conclusion:** the nested real Element Rhino invocation contract is dynamically demonstrated on #3918's exact SHA. This is not complete Jsoup ABI parity: HTTP response parse/select and `java.getElement(s)` still use shadow wrappers, and the full Document/Element/Elements surface remains unaudited.

