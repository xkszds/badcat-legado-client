# R3-S0-JSOUP-DOCUMENT-ELEMENTS-SELECTOR-GRAPH-011 — static audit

- Audit date: 2026-11-30
- Registered from: `85cb304f06113b009a851ae928d8096156668b5b`
- Audited branch: `integration/legado-upstream-runtime`
- Pinned Legado revision: `330e606c4d57e08adc056ff8ab7a4132c784da9a`
- Audit scope: read-only Stage-0 source/host boundary audit. No source, test, Gradle, workflow or runtime changes; no build/test/CI/device/network/live-source execution.

## 1. Exact dependency and source evidence

| Evidence | Pinned blob / commit | Relevant lines |
|---|---|---|
| Legado `gradle/libs.versions.toml` | `88170041bfea4b98b3269955f5db3704691134aa` | 53–56: Jsoup pinned to 1.23.2; comment warns of breaking selector behavior changes |
| Legado `app/build.gradle` | `eb26ab098e63401a3c506fbd21ca8fdc95616aa7` | 303–305: `implementation(libs.jsoup)` and JsoupXpath |
| Legado `AnalyzeRule.kt` | `7591a026a072ac8a6fe4902add0795812fe0a0a6` | 387–416, 422–449, 452–490 |
| Legado `AnalyzeByJSoup.kt` | `060cb745126aed3cf2fd9991a12ca11cb115fba7` | 20–34, 39–55, 127–190 |
| Legado `AnalyzeByXPath.kt` | `747886a80e3d367b5db39b6c9843db928ebc5623` | 52–90, 133–155 |
| Legado `AnalyzeByJSonPath.kt` | `3e9e0871207788d9c3e8af7161f44bfa0e50e14c` | 34–110 |
| Legado `JsExtensions.kt` | `f6808edd2a0d312e8bd13649935dea444cb82581` | Entire 42,899-character source inspected; no `parseHtml`, `getElement` or `getElements` declaration |
| Legado JS help | `17f51c144ccfeb33bb228df29f0e5600206a1a98` | 143–148 documents `java.getElement(ruleStr)` and `java.getElements(ruleStr)` |
| Legado `BookInfo.kt` | `e8c062baaccbe7a27b8ea9b9507b6fad036b5ff1` | 57–64 |
| Legado `RssJsExtensions.kt` | `8e01035e8d5802ed931ac46050cd45cfb0254701` | 315–321 |
| Legado `RssParserByRule.kt` | `e56b458879392c195cd784e8ea8676dff63b108a` | 49–61 |
| Legado `BookList.kt` | `c542264ebe0fbaba8bbd47fb939f51cd67dd6df1` | 93–105 |
| Legado `BookChapterList.kt` | `dd2ae3950cee55a9c8e7880dc2c034d6f4c6f33d` | 202–214 |
| Legado `AnalyzeByJSoupDomTest.kt` | `037048a1ae300c4a2cd18aa52a6e84b6ff59e94b` | 73–118 |
| Legado `AnalyzeRuleElementsNormalizationTest.kt` | `d9e7473a29858560c1aa42824ae2f4a87ac4370a` | 8–17 |
| Legado `SourceCompatibilityTest.kt` | `d49e8001d3058e7fe6c8a9f619d0e75539b6e4b5` | 78–99, 147–158 |
| Legado `JsTest.kt` | `e61f1b8b0c81b211c8881ce4339e82ee35e696e2` | 123–144 |

Host evidence:

| Evidence | Blob | Relevant lines |
|---|---|---|
| `RhinoSafeSourceJavaExtensions.kt` | `6a00e649895c4c1d223b768c6b288632ec033de9` | 61–76 callback contracts; 249–267 element helpers and real Document parser; 2054–2078 HTTP response parse/select |
| `RhinoSourceScriptRuntime.kt` | `879d6ed978894b16271cf5207348176fd040eda7` | 394–446 callbacks serialize selector results into wrappers; 759–765 JSoup alias to `java.parseHtml` |
| `LegadoSourceElement.kt` | `768cd47e61cff1f4778c757126134749af191e7b` | 1–153 wrapper/list implementation |
| `RhinoWrapFactory.kt` | `4a3d8c30329664e725cb64ae89a88a5dfe4ebc6a` | 63–85 runtime-type handling for real Jsoup `Elements` |
| `RhinoClassShutter.kt` | `e9033fa47753038751191926a4f898bf5680c05b` | 146–165 object visibility gate |
| `PinnedLegadoJsoupBridge.kt` | `42b4af2e689764cad0d6b7af552566e964075791` | 8–34 exposes Document and string/tag/html projections, not live Element/Elements |
| `RhinoSourceScriptRuntimeTest.kt` | `a714926e2fa4b9841770471c18274c2dde4538d5` | 1230–1263 helper wrapper tests; 2542–2580 authentic nested Jsoup Element test |
| `LegadoSourceElementTest.kt` | `d7c095630d3eb77ffa333da8eea835e29bc7d634` | common wrapper traversal test |

## 2. Pinned upstream contract

### 2.1 These are AnalyzeRule APIs, not JsExtensions declarations

The pinned `JsExtensions.kt` does not declare `getElement(s)` or `parseHtml`. The documented `java.getElement(s)` calls are exposed by the AnalyzeRule execution object; Task 010 already establishes that in the AnalyzeRule evaluator `java=this` is the live `AnalyzeRule` receiver, distinct from the BaseSource receiver. The pinned JS help lists the two helper methods at lines 143–148.

The pinned public `AnalyzeRule.getElement(ruleStr): Any?` is deliberately mode-dependent (lines 387–416):
- Regex → regex element result;
- WebJs → parsed map;
- JS → arbitrary evaluated JS result;
- JSON → JSON object;
- XPath → XPath node collection;
- default/CSS → Jsoup `Elements`.

Therefore the singular method name does **not** promise one Jsoup `Element`. Empty rule returns null. Callers may pass the result to `setContent` or inspect its actual runtime type.

The pinned `getElements(ruleStr): List<Any>` (lines 452–490) is also mode-dependent:
- Regex → strings;
- WebJs → list of maps;
- JS → arbitrary JS result, then list/array/native-array normalization;
- JSON → JSON list;
- XPath → XPath nodes;
- default/CSS → Jsoup `Elements`.

When the result already is a List with no null / `Scriptable.NOT_FOUND` entries, the implementation returns that same List instance (lines 477–484). Because Jsoup `Elements` is a List subtype, its concrete collection and collection-wide methods are retained on the CSS path. Arrays and Rhino NativeArray are converted to ordinary lists; null/NOT_FOUND entries are filtered. The upstream normalization test covers JS array `[1, null, 2]` becoming `[1, 2.0]`.

The internal `getElementsRaw` (422–449) returns the raw mode result without the public list normalization. It is a separate internal contract and must not be conflated with the public method.

### 2.2 Real DOM graph and identity

Pinned `AnalyzeByJSoup.parse(doc)` preserves an incoming Jsoup `Element` by returning it directly; a JsoupXpath JXNode is converted to its Element when possible (lines 20–34). Its `getElements` returns a real Jsoup `Elements`; CSS selectors use `Element.select()`, and chained rule traversal accumulates actual node references into Elements (lines 127–190).

The pinned DOM tests establish:
- repeated chained selection returns the same Element object and the same parent object, not serialized copies (test lines 73–87);
- positive/negative index selection preserves order and underlying node identity without removing nodes from the Document (lines 90–118);
- selection does not mutate the source Document in these tested cases.

Pinned `SourceCompatibilityTest` exercises the collection as a Jsoup `Elements`: `.attr()`, `.text()`, `.html()`, `.length`, indexed Element methods and indexed assignment are callable (lines 78–99). It separately binds a real `AnalyzeRule` as `java` and calls `java.getElements(...).attr('href')` (lines 147–158). These tests are direct evidence that the actual AnalyzeRule CSS result is expected to retain the Jsoup Elements collection surface through Rhino.

### 2.3 Production callers

- `BookInfo.kt` passes `analyzeRule.getElement(init)` to `analyzeRule.setContent` (57–64), so the dynamic result is part of the next rule's input.
- `BookList.kt` and `BookChapterList.kt` iterate `getElements` results for search/explore and TOC extraction (BookList 93–105; BookChapterList 202–214).
- `RssParserByRule.kt` consumes the list for RSS article extraction (49–61).
- `RssJsExtensions.kt` directly delegates its `getElement(s)` methods to AnalyzeRule (315–321).
- Repository-wide pinned code search found the declarations plus these production delegators/callers and the source compatibility / normalization tests. No broader runtime caller inventory is inferred beyond those search results.

## 3. Host object graph and confirmed deltas

### 3.1 Authentic Document path exists, but is a host addition

Host `RhinoSafeSourceJavaExtensions.parseHtml(String)` and its two-argument overload return the real `org.jsoup.nodes.Document` (lines 262–267). The JS compatibility alias `org.jsoup.Jsoup.parse(...)` delegates to this helper (RhinoSourceScriptRuntime 759–765). The exact-SHA nested Rhino test invokes Document → Elements → Element → nested Element operations, including parent/children and absolute URL handling (RhinoSourceScriptRuntimeTest 2542–2580). This is positive evidence for that specific live Jsoup path.

However, `parseHtml` is a host extension; it is not declared by the pinned `JsExtensions` or `AnalyzeRule` API in the audited sources. Its success does not prove the separate upstream `java.getElement(s)` contract.

### 3.2 Host getElement(s) are shadow wrappers, not AnalyzeRule results

Host `RhinoSafeSourceJavaExtensions` declares:
- `getElement(rule)` and `getElement(rule, content)` → non-null `LegadoSourceElement`; null selector result is replaced by an empty wrapper (lines 249–255).
- `getElements(rule)` and `getElements(rule, content)` → `LegadoSourceElementList` (lines 256–260).

The injected runtime callbacks use `LegadoRuleExpressionDispatcher.evaluateElements`, whose output is converted to serialized HTML fragments via `LegadoSourceElement.fromSelection` (RhinoSourceScriptRuntime 394–446). The host wrapper then reconstructs Jsoup DOM objects from those fragments on each access (LegadoSourceElement 18–28); `select` serializes selected nodes to `outerHtml()` and stores fragments again (37–47). The list wrapper extends `AbstractList` but exposes only size/index/first/last/getLength (143–153).

Consequences confirmed from source:
1. Host `getElement` always returns one wrapper object, while pinned `AnalyzeRule.getElement` may return a Jsoup Elements collection, XPath nodes, JSON object, regex result, JS object or null.
2. Host `getElements` always returns the wrapper list, while pinned `getElements` preserves mode-specific values and, for CSS, the real Jsoup Elements instance.
3. The host wrapper loses live node identity and mutation continuity because it serializes/reparses HTML. Parent/sibling context is reconstructed from stored serialized fragments and covers selected common cases only.
4. The wrapper list lacks collection-wide Jsoup Elements methods such as `.attr()`, `.text()`, `.html()`, filtering/traversal and collection mutation.
5. Host `getElement` converts a missing selection to an empty wrapper rather than preserving upstream null semantics.
6. The current host focused tests cover basic `.size()`, `.get()`, `.toArray()`, indexed access and `.length`; they do not cover the complete mode-specific return graph, Elements collection methods, live node identity, mutation, clone/remove, XPath JXNode, JSON/regex/JS result families or null/empty parity.

### 3.3 Real Elements wrapping is partially supported elsewhere

Host `RhinoWrapFactory` detects an actual runtime `org.jsoup.select.Elements` even when the declared static type is List, resolves the runtime type and enables index-override preservation (63–85). This is a useful compatibility mechanism for authentic Elements values; it does not convert `LegadoSourceElementList` into Elements and does not repair the `java.getElement(s)` callback return types.

Task 006 already records the HTTP response branch: `RhinoSourceHttpResponse.parse()` returns `LegadoSourceElement` and `select()` returns the shadow wrapper, not Jsoup Document/Elements (its corrective path matrix, lines 103–115). This audit does not repeat the response API inventory.

## 4. Consolidated return-shape matrix

| Entry / mode | Pinned result | Host result / status |
|---|---|---|
| `AnalyzeRule.getElement`, CSS/default | Jsoup `Elements` | host `java.getElement` returns one `LegadoSourceElement`; mismatch |
| `AnalyzeRule.getElement`, XPath | XPath JXNode collection | host returns shadow element wrapper; mismatch |
| `AnalyzeRule.getElement`, JSON | JSON object | host wrapper; mismatch |
| `AnalyzeRule.getElement`, Regex/WebJs/JS | regex result / map / arbitrary JS | host wrapper; mismatch |
| `AnalyzeRule.getElements`, CSS/default | actual Jsoup `Elements` preserved as List | host `LegadoSourceElementList`; mismatch |
| `AnalyzeRule.getElements`, XPath/JSON/Regex/WebJs/JS | mode-specific node/value list | host wrapper list; mismatch |
| `java.parseHtml` | no matching declaration found in audited pinned APIs | host returns authentic Jsoup Document; host-only extension, nested Element slice tested |
| HTTP response `.parse()` / `.select()` | Jsoup Document / Elements | host shadow wrapper; already audited by Task 006 |

## 5. Evidence boundary and conclusion

**Confirmed static gap:** the host's custom `java.getElement(s)` bridge is not behaviorally equivalent to the pinned AnalyzeRule return-object contract. The largest difference is not a missing convenience method: it is the concrete return-type graph and its mode-dependent behavior. The host has a genuine Jsoup Document route and a runtime wrapper path capable of preserving authentic Elements values, but its selector callbacks deliberately convert results to HTML-fragment shadow wrappers before returning them to scripts.

**Not established by this audit:** runtime overload selection for every source script, full Rhino ABI parity, all mutation and traversal behaviors on Android/R8, complete XPath JXNode wrapping, all JSON/regex/JS result semantics, and real-source execution. No build/test/CI was run for this read-only audit.

**Deduplication:** Task 006 remains the HTTP response facade audit; Task 008 remains the nested real Jsoup Element Rhino invocation test; Task 010 remains the receiver/object ownership audit. This task adds the AnalyzeRule mode-specific selector return graph and the host callback serialization boundary. None of these slices establishes full Jsoup ABI or full Legado compatibility.

**Result:** COMPLETE — STATIC AUDIT ONLY. Stage-0 remains IN PROGRESS / NOT ACCEPTED; Stage-1 remains NO-GO; Task 027 remains BLOCKED; full pinned Legado compatibility remains NOT ESTABLISHED.


### 3.2.1 Host collection evaluator also erases non-DOM value types

The host dispatcher contract is `EngineResult<List<String>>` (`LegadoRuleExpressionDispatcher.kt`, blob `c81c67147fa59b8fb0cd424d5aae01e82b6f1303`, lines 20–95). Its adapters flatten distinct upstream result families to strings:
- CSS bridge emits each selected element's `outerHtml()` (`PinnedLegadoJsoupBridge.kt`, blob `42b4af2e689764cad0d6b7af552566e964075791`, lines 20–33).
- XPath bridge emits `outerHtml()` for element nodes but `JXNode.asString()` for non-element nodes (`PinnedLegadoXPathBridge.kt`, blob `f484c73352b9bc703ffd71a1a91f72cce96e15c1`, lines 11–13).
- JSONPath collection adapter stringifies primitive values and JSON-serializes other objects (`UpstreamLegadoJsonPathRuleEvaluator.kt`, blob `0d24ef5d5fbe38a458aa35421a4238d34a891a85`, lines 10–28).
- The dispatcher then supplies these strings to `LegadoSourceElement.fromSelection`, which treats them as HTML fragments.

This confirms a second loss beyond the wrapper's DOM identity loss: XPath text/attribute nodes and JSON values do not retain their native upstream JXNode / JSON object types through the host `java.getElement(s)` return path. A text result may be reparsed as a fragment, and a JSON object becomes serialized text before the wrapper is created. This is a static contract delta; no dynamic source script was executed in this audit.
