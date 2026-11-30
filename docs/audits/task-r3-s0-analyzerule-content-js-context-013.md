# Task 013 — AnalyzeRule content, rule-data and JavaScript context audit

- **Task ID:** R3-S0-ANALYZERULE-CONTENT-JS-CONTEXT-013
- **Status:** COMPLETE — STATIC SOURCE / HOST-BOUNDARY AUDIT ONLY
- **Branch:** integration/legado-upstream-runtime
- **Registration HEAD:** 8570c33866ba55f47531e74ad354323f92736bb3
- **Audited documentation HEAD:** 6038e2804787eacfd15d30d0cb7eb5b82979e60c
- **Pinned Legado revision:** 330e606c4d57e08adc056ff8ab7a4132c784da9a
- **Scope:** read-only pinned upstream and current host source/test inspection. No production/test/Gradle/workflow edits, builds, tests, CI, device, network or live-source execution.

## 1. Evidence baseline and source hashes

### Pinned upstream

| Source | Blob SHA | Relevant lines / role |
|---|---|---|
| AnalyzeRule.kt | 7591a026a072ac8a6fe4902add0795812fe0a0a6 | 58–96 state; 103–135 setters; 205–296 getStringList; 302–382 getString; 387–501 element/list returns; 507–568 put/replacement; 583–851 rule splitting/SourceRule; 856–954 variables/JS; 1032–1055 context setters |
| RuleDataInterface.kt | c7a58ce4020d198b9edaaf788c82aea598437421 | 3–36 variable threshold and big-value contract |
| RuleData.kt | ba17c882ede5e1a3dd4de4d7a0598f9f27527efd | 5–27 in-memory rule data implementation |
| BaseSource.kt | 9f5174d7ad6cb74a7e6b2d1f9260d90e3e8e6baa | 343–375 source-variable CacheManager keys |
| BaseBook.kt | a469dcd99da68d3951a034c5715327e9f4c91900 | 8–40 Book variable JSON + large-variable owner |
| Book.kt | 05024a6c71404eb49c23cd1df0482df365bc63fe | 142–148 variable map restored from persisted JSON |
| BookChapter.kt | 9798267c77c9e14d0a673a822930491cd6e44cc1 | 42–67 model/variable map; 101–114 writes and reads large chapter variables |
| RuleAnalyzer.kt | 5fd91e15d077d83aa89772ee9306d943640017de | source-rule tokenizer and combined-rule splitting |
| AnalyzeByJSoup.kt | 060cb745126aed3cf2fd9991a12ca11cb115fba7 | CSS extraction and Elements operations; object graph cross-referenced to Task 011 |
| AnalyzeByXPath.kt | 747886a80e3d367b5db39b6c9843db928ebc5623 | XPath result path |
| AnalyzeByJSonPath.kt | 3e9e0871207788d9c3e8af7161f44bfa0e50e14c | JSONPath result path |
| AnalyzeByRegex.kt | 7e41eba6a3967746338f12a22ef4ea64dee8254 | regex element/list result path |

Pinned production callers inspected:

| Caller | Blob SHA | Relevant usage |
|---|---|---|
| webBook/BookInfo.kt | e8c062baaccbe7a27b8ea9b9507b6fad036b5ff1 | 41–43 creates AnalyzeRule with Book/BaseSource and distinct body/base/redirect; 62 chains setContent(getElement); fields and URL extraction 68–165 |
| webBook/BookList.kt | c542264ebe0fbaba8bbd47fb939f51cd67dd6df1 | 55–57 creates with RuleData/BaseSource; 98 gets element collection; 217 onward evaluates each card as new content |
| webBook/BookChapterList.kt | dd2ae3950cee55a9c8e7880dc2c034d6f4c6f33d | 200–207 creates with Book/BaseSource; 214 next-TOC URL list; 239 onward evaluates each chapter item |
| webBook/BookContent.kt | cbc353920315db9810f57aec935faeaca5310a13 | 65–67 content/base/redirect; 133 onward content/replacement; 234–265 next-page handling; 299–325 batch context and JS |
| rss/RssParserByRule.kt | e56b458879392c195cd784e8ea8676dff63b108a | 44–47 creates with RuleData/RssSource and distinct base/redirect; 54 onward article collection and field rules |
| AnalyzeRuleElementsNormalizationTest.kt | d9e7473a29858560c1aa42824ae2f4a87ac4370a | one focused JS-array-to-element-list contract test |
| AnalyzeByJSoupDomTest.kt | 037048a1ae300c4a2cd18aa52a6e84b6ff59e94b | DOM identity, parent identity and mutation-preservation assertions; cross-reference Task 011 |

### Host at audited HEAD

| Source | Blob SHA | Relevant role |
|---|---|---|
| SourceRuntime.kt | c99001865c1c4eaeae7979af7d5c85daabe9f09c | 67–75 SourceDocument; 78–91 SourceScriptRuntime string-map API and default variable failures |
| ReadingEngine.kt | 4777ceae6af13633c2561c7fc77c4cbde3a87480 | 94–180 host projection models; no AnalyzeRule context object |
| RhinoSourceScriptRuntime.kt | 879d6ed978894b16271cf5207348176fd040eda7 | 219–534 evaluation and binding lifecycle; 281–284 request context; 285–456 java bridge callbacks; 457–476 scope facades; 497–510 result normalization; 536–552 source KV |
| SelectorLegadoRuleRuntime.kt | 829813b3f34233a6c973633b89047c6de0d6f7b5 | 11–90 stage JSON fields and limited script bindings |
| LegadoRuleExpressionDispatcher.kt | c81c67147fa59b8fb0cd424d5aae01e82b6f1303 | 18–294 selector/combined-rule dispatch returning string lists |
| LegadoEmbeddedRuleTemplate.kt | ac491a75e418bf09192fe74d4d6a70c0da067e45 | 20–67 and 70–175 embedded JS/URL template and source-variable expansion |
| LegadoPutRule.kt | 1effb1441ada6c59ee7c9e19298d6ef19f5da3a7 | 8–128 separate @put/@get resolver |
| SourceBookDetailService.kt | 45e951b551301b537964076fc933284fefca8d33 | detail response and parser entry |
| SourceChapterContentService.kt | 6fe95e8a9e0e9f8d123a1f6a749df9ea16ffa03c | chapter pagination, parser and replacement pipeline |
| CssBookInfoParser.kt | 75fd40819827bd164749e5d09128d60c5f06b68c | detail field script/selector pipeline |
| CssSearchResultsParser.kt | f474fabfc57109dac7ad057944b9247e7ed55669 | search card parsing and script bindings |
| CssTocParser.kt | 29ac90c3fc74546d52839e2479424890f9619de1 | TOC item parsing and page bindings |
| CssChapterContentParser.kt | 206f5627319b92baa14e0466f8ed869c19a52013 | content/title/next-page script fields |
| BadcatReadingEngineFactory.kt | fd83183b2570371fca20b0f8b1a7b9a31066c774 | 63–67 wires SharedPreferences source KV and file cache into the Android runtime |

Host regression tests inspected (not executed):

- RhinoSourceScriptRuntimeTest.kt — a714926e2fa4b9841770471c18274c2dde4538d5
- LegadoPutRuleTest.kt — 14ec53d61fc55dc97d8d33caafc018e612f9194b
- CssBookInfoParserTest.kt — 148bc5c5c8d14944b193c602c03b472381e675e8
- CssSearchResultsParserTest.kt — 26d827473acea2808412f5d1a0f742d03ffed9e9
- CssTocParserTest.kt — 0326c2d2ad66b4c482619f9897bde504fd59bfc6
- CssChapterContentParserTest.kt — cc699be53f8f944fa0f937de60d01ffa5f01272f
- SourceRuleResolverTest.kt — 2c27637456b6f4928c1f067a2af9c71a19d0ebab

The compare from registration HEAD 8570c33866ba55f47531e74ad354323f92736bb3 to audited HEAD 6038e2804787eacfd15d30d0cb7eb5b82979e60c reports five commits and only three changed paths, all documentation/audit records for Task 012 and the category overview/ledger. No production, test, Gradle or workflow path changed during this task's evidence window.

## 2. Pinned AnalyzeRule state and content lifecycle

The upstream object is not a stateless selector utility. Its constructor accepts nullable RuleDataInterface, nullable BaseSource, preUpdateJs and isFromBookInfo (AnalyzeRule lines 58–69). It additionally owns:

- current BookChapter, nextChapterUrl, BatchContentContext;
- arbitrary content: Any?, separate nullable baseUrl and parsed redirectUrl: URL?;
- JSON/regex mode flags and cached Jsoup/XPath/JSONPath parser objects;
- source-rule, regex and compiled-script caches, local bindings, weak top-scope reference, JS call count, coroutine context and rule name (lines 73–96).

setContent(content, baseUrl) rejects null with AssertionError, stores the actual object (not only HTML text), infers JSON mode unless it is a Jsoup Node, updates base URL when supplied, and clears the three parser caches (103–116). setBaseUrl(null) does not clear a previously set base URL (118–123). setRedirectUrl stores a parsed URL; a data URL returns the previous redirect URL, and parse failure logs while leaving the previous value in place (125–135).

This creates two distinct URL roles. getString(..., isUrl=true) returns baseUrl when the extracted value is blank, otherwise resolves against redirectUrl (374–379). getStringList(..., isUrl=true) resolves each result against redirectUrl, discards empty resolutions and deduplicates the resulting URLs (278–295). This behavior is not equivalent to using one response URL for both roles.

## 3. Rule chaining, result types and replacement order

The string/list APIs have distinct contracts:

- getStringList(String?, Any? = null, isUrl = false) returns null for a blank rule (205–209). The parsed-rule overload returns nullable List<String>; it can return null when content or the final result is null. A String result is split on newline before the list cast; URL mode then normalizes and deduplicates entries (211–296).
- getString(String?, Any? = null, isUrl = false) returns an empty string for a blank rule (302–306). Its separate unescape: Boolean overload and parsed-rule overload preserve HTML4 unescape control; URL mode returns baseUrl for blank output or resolves the value against redirectUrl (308–382).
- The parsed rule chain iterates SourceRule instances over the prior stage's actual result. Depending on mode, the intermediate value may be a Rhino object/property, JS result, JSONPath value, XPath result, CSS/Jsoup value or WebJS response. It is not normalized to String after every step (221–275, 325–365).
- getElement returns Any?; getElements returns a normalized List<Any> and handles null/NOT_FOUND values (387–501). Task 011 already inventories the mode-dependent object graph; this audit does not duplicate that selector ABI.
- Each SourceRule has its own putMap, replacement regex, replacement text and replace-first flag (647–660). splitSourceRule recognizes JS/WebJS segments, CSS/default, explicit XPath/JSON, JSON auto-detection and slash-prefixed XPath (593–635, 662–698). The parser extracts @put directives into that rule's map; each rule evaluates its @put values before executing its own mode (507–538 and 776 onward). Regex replacement occurs after that rule's result, with distinct first-match and global replacement paths (544–568).

Host dispatch instead centers on SourceDocument(url, body, contentType, key, page) and returns EngineResult<List<String>> or lists of row maps. LegadoRuleExpressionDispatcher handles combined selector branches and selector adapters, while LegadoEmbeddedRuleTemplate and LegadoPutRule perform separate template and variable expansion. These are useful compatibility slices but do not preserve the upstream per-step Any? object chain, nullable-list contract, or the complete single AnalyzeRule lifecycle.

## 4. Rule-data ownership and variable semantics

Pinned RuleDataInterface.putVariable uses a strict 10,000-character boundary: values shorter than 10,000 are stored in variableMap; values at or above the boundary are delegated to putBigVariable; null removes both ordinary and big values (interface lines 3–36). Ownership is selected by AnalyzeRule:

1. current chapter;
2. current book;
3. supplied ruleData;
4. source-level BaseSource.

AnalyzeRule.put uses this priority (856–865). get first checks local bindings and special bookName/title, then chapter, book, ruleData and source in that order (875–890).

Concrete owners differ:

- RuleData uses an in-memory HashMap and its big-value getter returns null (RuleData lines 5–27).
- BaseBook serializes its variableMap into the model's variable JSON and delegates large values to RuleBigDataHelp keyed by bookUrl (BaseBook lines 8–40; Book's lazy variableMap at 142–148).
- BookChapter similarly serializes variableMap and delegates large values to RuleBigDataHelp keyed by bookUrl plus chapter URL (BookChapter lines 42–67 and 101–114).
- BaseSource.put/get stores under CacheManager keys v_<sourceKey>_<key> (BaseSource lines 343–375).

Host SourceScriptRuntime.getString/putString is source-scoped only. The concrete Rhino runtime reads/writes the injected SourceScriptKeyValueStore under source.id and a per-source mutex (runtime lines 536–552); the Android factory injects SharedPreferences-backed storage (factory lines 63–67). LegadoPutRule expands @put/@get using this source store. It does not reproduce chapter → book → ruleData → source ownership, the 10,000-character split, or the Book/BookChapter persistence owners. The interface defaults fail closed when no variable store is provided (SourceRuntime lines 85–91).

## 5. JS bindings, scope and WebJS lifecycle

Pinned AnalyzeRule.evalJS binds (AnalyzeRule lines 896–935):

| Binding | Upstream value |
|---|---|
| java | this AnalyzeRule instance |
| cookie, cache | CookieStore and CacheManager |
| source | BaseSource |
| book | current BaseBook, if ruleData is a BaseBook |
| result | current intermediate rule result, retaining its object type |
| baseUrl | AnalyzeRule base URL |
| chapter, title | current BookChapter and title |
| chapters | current batch context chapter list |
| src | original/current AnalyzeRule content |
| nextChapterUrl | next chapter URL context |
| rssArticle, fromBookInfo | RSS model and BookInfo execution flag |
| local paraIndex, paraData, page | added only when set in localBindings |

Scope selection uses source shared scope when available, otherwise a weakly retained top-level scope after repeated calls, or a crypto scope fallback (916–932). Compiled scripts are cached up to 16 entries per AnalyzeRule instance (938–942). Coroutine context is stored on the instance with its continuation interceptor removed; setters exist for RuleData, chapter, nextChapterUrl and batchContext (1032–1055). The JS result is returned as Any?, not stringified here.

Host SourceScriptRuntime.evaluate accepts Map<String, String> and returns EngineResult<String> (SourceRuntime lines 78–91). Its Rhino implementation creates a per-source persistent scope and binds request fields such as result/baseUrl/sourceUrl/sourceId/sourceName/ruleName/key/page. It installs java as RhinoSafeSourceJavaExtensions, source as a separate RhinoSourceLoginExtensions, and separate cookie/cache facades (runtime lines 260–284, 285–456, 457–476). Request binding names are deleted after each script call (497–500). Result normalization returns primitives as strings, arrays as bounded HTML, and rejects unsupported object results (501–510).

Consequently the Host does not bind the actual AnalyzeRule object as java, does not bind upstream BaseSource as source, and does not pass live Book/BookChapter/BatchContentContext/RssArticle objects or arbitrary intermediate result objects. The shared names result, baseUrl, key and page do not establish receiver or lifecycle parity. The host's persistent per-source Rhino scope is also not the same ownership/lifetime as an AnalyzeRule instance's source-shared/weak-top-scope plus per-instance compiled-script cache.

WebJS is a separate upstream execution mode: getWebJsResult requires a background thread and uses BackstageWebView with baseUrl, HTML content, source headers/tag, JSON result and a 10-second timeout (AnalyzeRule lines 138–156). The inspected Host chapter-content parser explicitly rejects rule fields requiring unavailable WebView/image/payment/batch runtime (CssChapterContentParser lines 25–34). No WebJS parity is established.

## 6. Caller-qualified context matrix

| Upstream stage/caller | Upstream construction/context | Host path and observed context |
|---|---|---|
| Search cards — BookList | AnalyzeRule(ruleData, bookSource); response body + base URL; then each card becomes new content (BookList lines 55–57, 217 onward) | SourceSearchService → CssSearchResultsParser; script bindings include result/baseUrl/source metadata/key/page; card is reduced to HTML/string values |
| Book detail — BookInfo | AnalyzeRule(book, bookSource); body, baseUrl and redirectUrl separately; init may replace content with getElement result (BookInfo lines 41–43, 62) | SourceBookDetailService → CssBookInfoParser; SourceDocument uses response.finalUrl as url and body string; detail scripts receive scalar/string-map bindings, not Book or AnalyzeRule |
| TOC — BookChapterList | AnalyzeRule(book, bookSource); body/baseUrl/redirectUrl; element list; each item becomes new content; next TOC URL is resolved (BookChapterList lines 200–214, 239 onward) | SourceTocService → CssTocParser; SourceDocument carries finalUrl/body/contentType/page; item scripts use page and result; no live Book, chapter or redirectUrl context |
| Chapter content — BookContent | AnalyzeRule(book, bookSource); body/baseUrl/redirectUrl; chapter and next URL; batch context can be installed and JS receives chapters (BookContent lines 65–67, 234–265, 299–325) | SourceChapterContentService → CssChapterContentParser; SourceDocument uses finalUrl/body/page; current chapter is reduced to host BookChapter; parser rejects unavailable batch/WebView-dependent fields |
| RSS — RssParserByRule | AnalyzeRule(ruleData, rssSource); sortUrl/baseUrl and redirectUrl distinct; RssArticle becomes ruleData (RssParserByRule lines 44–47, 106 onward) | No equivalent RSS AnalyzeRule context object is present in the audited host engine path |

Host stage scripts are not fully uniform: search explicitly passes key/page; TOC/content paths pass page but generally no keyword key; detail field scripts pass result/baseUrl/source metadata/ruleName without a full Book/RuleData object. This is an observed per-parser binding map, not a claim that no other helper can supply any of those values.

## 7. Tests and evidence boundary

Existing host tests cover selected isolated behavior: source rule document key/page retention; bounded source JS scope and metadata; @put/@get parsing and source-store writes; scripted detail/search/TOC/content fields; and page/key template expansion. These are mostly parser fixtures or fake SourceScriptRuntime implementations whose assertions concern string-map inputs. They do not instantiate the pinned upstream AnalyzeRule and compare its live object bindings, per-step result types, book/chapter variable owners, WebJS, batch context or compiled-scope lifecycle against the host.

The upstream tests inspected include a focused JS-array result normalization test and Jsoup DOM identity tests. Task 011 already records the latter selector/object-graph evidence. No test/build/CI/device/live-source command was run in this registered static audit; all test files were read as source evidence only.

## 8. Findings and remaining proof

### Confirmed host contract gaps

1. No host AnalyzeRule state object corresponding to upstream content/baseUrl/redirectUrl/ruleData/chapter/nextChapterUrl/batchContext and parser/script cache lifecycle.
2. Host SourceDocument is a string-body projection with one URL, content type, key and page; it cannot represent arbitrary upstream content or independent base and redirect URLs.
3. Host JS receiver/object bindings differ: java is a safe helper facade; source is a login extension facade; Book/Chapter/chapters/src/nextChapterUrl/rssArticle/fromBookInfo are not passed as their upstream objects.
4. Host rule processing is split among selector dispatcher, parser-specific script adapters and @put/@get template expansion. It returns string lists/row maps rather than the upstream chained Any?/nullable List/typed model behavior.
5. Host variables are source-KV scoped; upstream variables are layered across chapter, book, RuleData and source with a 10,000-character large-value path and different persistence owners.
6. Host does not establish upstream WebJS BackstageWebView execution, batch chapter context or AnalyzeRule's per-instance script/cache/coroutine lifecycle.

### Explicitly unproven / dynamic

- Rhino overload selection and Java reflection behavior for all upstream object types under release/R8.
- Full CSS/XPath/JSONPath/regex/JS/WebJS chained result identity and null/empty/error semantics across the complete pinned source set.
- Scope identity and state leakage under concurrent scripts, cancellation and source edits.
- Full @put/@get behavior with nested rules, all model owners, large values and cross-stage persistence.
- BatchContentContext and WebJS live behavior.
- End-to-end behavior on real sources and Android devices.

### Deduplication

- Task 010 remains the receiver identity and HTTP/AnalyzeUrl response-family audit.
- Task 011 remains the mode-dependent getElement(s)/Jsoup result-object graph audit.
- Task 026FE remains the wider AnalyzeRule/JsExtensions Java API inventory.
- Task 007/026FK remain HTTP URL-option semantics.
- This task adds stateful AnalyzeRule content/context, string/list chain, variable ownership and JS binding lifecycle; it does not replace or promote any of those tasks.

## 9. Conclusion

**COMPLETE — STATIC AUDIT ONLY.** The audit identifies a structural contract mismatch between upstream AnalyzeRule and the host's SourceDocument + parser-specific adapters + source-scoped Rhino helper model. This is not a small missing-binding patch and is not evidence of full Legado compatibility. No production code was changed and no runtime parity is claimed.

- Phase A: OPEN.
- Stage-0: IN PROGRESS / NOT ACCEPTED.
- Stage-1: NO-GO.
- Task 027: BLOCKED.
- Full pinned Legado compatibility: NOT ESTABLISHED.
