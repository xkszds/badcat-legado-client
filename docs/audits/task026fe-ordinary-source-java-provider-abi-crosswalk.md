# Task 026FE — ordinary source java provider ABI crosswalk


## 4.27.425 Task 026FE preregistration — ordinary source `java` provider ABI and caller delta (2026-11-29)

- **Task ID:** R3-S0-T026-PHASE-A-ORDINARY-SOURCE-JAVA-PROVIDER-ABI-CALLER-DELTA-026FE
- **Status:** registered; read-only pinned-provider crosswalk not yet started.
- **Registration HEAD:** b52afa1e69fa3255f4a74271c47034ca180b112c; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Task 026FD established the host Debug `scope.java` surface (154 declared public methods, 119 Rhino-callable names) but the existing report is not an upstream descriptor comparison. Prior 026EA and 026EQ–026FC audits cover selected helper declarations/owners, but do not provide a single exact ordinary-source invocation-provider matrix across pinned BaseSource/AnalyzeRule call contexts and the host bridge.
- **Goal:** read-only, source-backed crosswalk of the pinned ordinary source-rule `java` provider(s) and host `RhinoSafeSourceJavaExtensions`, preserving the distinction between BaseSource.evalJS, AnalyzeRule.evalJS and other callers. Resolve exact declarations, overloads, default arguments, return types, annotations/Keep, receiver identity, direct callers and method ownership; reconcile every known host Rhino-callable method against the pinned source API inventory.
- **Scope:** pinned `JsExtensions`, BaseSource and AnalyzeRule source/runtime call paths; host `RhinoSafeSourceJavaExtensions`, its direct production construction/injection and the existing Debug/Rhino inventory artifact. Reuse prior 026EA method candidate hashes and the completed 026EQ–026FD evidence; do not repeat completed per-helper body audits except to reconcile exact descriptors and caller identity. Exclude cookie/source/cache binding classes and WebView page RPC; they require separate follow-up tasks.
- **Required outputs:** (1) exact pinned source and host snapshot hashes; (2) caller-context matrix identifying actual `java` receiver for each upstream evaluator; (3) complete pinned declaration/overload/descriptor matrix with default/synthetic/annotation facts; (4) host declared/inherited/Rhino-visible matrix from artifact 15290636061; (5) one-to-one method delta table: exact match, signature/return mismatch, host-only, upstream-only, unresolved/dynamic; (6) returned-object types and their provider/source ownership; (7) HostPort/App-only/Runtime-facing classification; (8) explicit dynamic-source and Release/R8 limits; (9) deterministic manifests/checksums and docs-only diff verification.
- **Allowed tracked files:** this overview and `docs/audits/task026fe-ordinary-source-java-provider-abi-crosswalk.md` only. Temporary evidence under `/tmp/task026fe-ordinary-source-java-abi/`.
- **Exclusions:** no production/test/fixture edits; no Gradle/module/dependency/workflow/DB/schema/UI changes; no build/test/CI/device/network/live-source execution; no wrapper exposure changes, broad upstream import, adapter migration or Stage-1 authorization.
- **Acceptance:** every pinned ordinary-source `java` declaration in the registered scope is mapped to a host implementation or explicit missing/unresolved status; all host Rhino-callable names are reconciled to pinned declarations or explicitly classified host-only; caller-specific receiver identity and returned-object types are path-backed; prior task findings are not contradicted or silently overwritten; only the two allowed docs change; registration/result and overview are reread and self-reviewed.
- **Stop conditions:** pin/source hash drift; a method requiring runtime execution to resolve but no registered dynamic test scope; dependency provenance missing; source/test/build changes needed; or any tracked diff outside the allowed docs. Record the blocker and stop without broadening scope.
- **Gate at registration:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- **Next:** fetch the exact pinned upstream providers and compare their declarations/callers to the exact host snapshot and existing compiled/Rhino inventory; record static parity and all unknowns without changing code.


## Result — pinned ordinary-source provider and host name-level ABI comparison (2026-11-29)

- **Identity:** pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`; current Badcat implementation snapshot remains code SHA `0b908512268602b78878527d994df4399fff143b`; branch `integration/legado-upstream-runtime`. Existing compiled/Rhino artifact `15290636061` from run `46212831907` / job `141190145513` / exact code SHA above was reused. No new build or CI was run.
- **Pinned source Git blob IDs:** `JsExtensions.kt` `f6808edd2a0d312e8bd13649935dea444cb82581`; `JsEncodeUtils.kt` `c75b61650db2abdd64a09d2bd8340ef14c2947b3`; `BaseSource.kt` `9f5174d7ad6cb74a7e6b2d1f9260d90e3e8e6baa`; `AnalyzeRule.kt` `7591a026a072ac8a6fe4902add0795812fe0a0a6`; `AnalyzeUrl.kt` `d898c88dfd844d73f06d9396d0b46f39939f7e6c`. Host blobs: `RhinoSourceScriptRuntime.kt` `879d6ed978894b16271cf5207348176fd040eda7`; `RhinoSafeSourceJavaExtensions.kt` `6a00e649895c4c1d223b768c6b288632ec033de9`.
- **Pinned API inventory:** `JsExtensions` is an `@Keep` interface extending `JsEncodeUtils`; `BaseSource`, `AnalyzeRule` and `AnalyzeUrl` all implement `JsExtensions`. Pinned `JsExtensions.kt` contains 118 function declarations / 77 unique method names; inherited `JsEncodeUtils.kt` contributes 30 declarations / 27 unique names. Their union is **104 unique JS API names** (148 declarations including overloads; the name count is not an overload count). The source files include nullable/default argument distinctions and 48 `@JavascriptInterface` annotations on JsExtensions declarations; the inherited JsEncodeUtils audit records 20 more annotated declarations.
- **Caller-specific upstream `java` identity is confirmed:**
  - `BaseSource.evalJS`: `java`, `source` and `sourceApi` are the same live BaseSource instance; `cookie=CookieStore`, `cache=CacheManager`.
  - `AnalyzeRule.evalJS`: `java=this` (the AnalyzeRule receiver); `source` is its BaseSource; cookie/cache remain the upstream singleton objects; book/chapter/result/batch and rule-context bindings are additional values.
  - `AnalyzeUrl.evalJS`: `java=this` (the AnalyzeUrl receiver); `source` is its BaseSource; cookie/cache are upstream objects; URL/page/key/infoMap and related request context are additional values.
  - Thus upstream does not use one universal Java helper object across all evaluation contexts.
- **Name-level crosswalk against the exact host Debug Rhino inventory:** upstream 104 unique names vs host `scope.java` 119 Rhino-callable names; **87 names overlap**, **17 upstream names are absent**, and **32 host names are additional**. Of the 32 extras, 23 are host-specific helpers, seven are inherited Java Object names (`equals/getClass/hashCode/notify/notifyAll/toString/wait`), and two are Kotlin synthetic default bridges (`ajaxAll$default`, `ajaxTestAll$default`). The 17 upstream-only names are `getReadBookConfig`, `getReadBookConfigMap`, `getThemeConfig`, `getThemeConfigMap`, `getThemeMode`, `getVerificationCode`, `openUrl`, `openVideoPlayer`, `refreshBookInfo`, `refreshBookToc`, `refreshContent`, `showBrowser`, `startBrowser`, `startBrowserAwait`, `webView`, `webViewGetOverrideUrl`, and `webViewGetSource`. These missing names cluster around product UI/browser/WebView/verification and reader/theme context; their host ports remain unimplemented or absent from this scope.
- **Common names are not descriptor/behavior parity:** representative exact deltas include pinned `getSource(): BaseSource?` vs host `getSource(): Map<String, Any?>`; pinned `getBatchContext(): BatchContentContext?` vs host `Any?` returning null; pinned `cacheContent(Any?,String): Boolean` with live batch save semantics vs host always throwing outside a batch and returning no working batch context; pinned `getFile(String): java.io.File` vs host `RhinoSourceFileHandle`; pinned `toURL` returns `JsURL` vs host `RhinoLegadoUrl`; pinned HTTP methods return Jsoup `Connection.Response` / `StrResponse` as applicable while host returns `RhinoSourceHttpResponse`; pinned time methods use `Long` while host provides `Number`/String overloads. `ajaxAll`/connect/request headers and several content/element helpers also differ in argument and return classes. These are source-backed examples, not a completed 87-row descriptor matrix.
- **Host binding mismatch:** current `RhinoSourceScriptRuntime` always injects one `RhinoSafeSourceJavaExtensions` as `java`, a separate `RhinoSourceLoginExtensions` as `source`, a separate cookie adapter and source-scoped cache adapter. It does not install `sourceApi` and does not preserve the upstream caller-specific `java` receiver identity. Host `source` is not BaseSource; host `java.getSource()` returns a Map. This is an architectural contract delta, not a small method alias gap.
- **Reflection boundary:** the host compiled inventory reports 154 declared public methods and 119 Rhino-callable names for `scope.java`, but only 14 methods carry `@JavascriptInterface`. The generic `CatchableNativeJavaObject` wrapper exposes a broader method surface; `RhinoClassShutter` is class/package-level, not a per-method allowlist. Do not equate Android's JavascriptInterface annotation set with Rhino's callable set.
- **Disposition:** source provider identity and the 104-name union are reconciled; the 87 shared names have not all been descriptor/overload/body-differentially closed, and 17 upstream names are missing from the host scope. Task 026FE is **PARTIAL / NOT ACCEPTED** for the full ordinary-source ABI crosswalk. No method exposure or production behavior was changed; no test/build/CI/device/network/live-source execution was performed.
- **Next:** separately register the cookie/source/cache provider and identity crosswalk (including upstream singleton vs host per-source adapters, lifecycle, namespace and return types); keep Stage-0 and Task 027 blocked.


## Addendum — normalized source declaration type-shape crosswalk (2026-11-30)

- **Current docs HEAD before addendum:** `10b519ca6d0050b6a2cc0c099d86dbec1329ac37`.
- **Exact code snapshot unchanged:** `0b908512268602b78878527d994df4399fff143b`; pinned upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Re-extracted the public class-level Kotlin declarations from pinned `JsExtensions.kt` + `JsEncodeUtils.kt` and host `RhinoSafeSourceJavaExtensions.kt`, normalizing parameter names, whitespace and trailing commas while retaining parameter/return types and nullability.
- **Counts:** 148 pinned declarations / 104 unique names; 150 host class-level declarations / 110 unique names (the earlier compiled artifact has 154 declared public JVM methods and 119 Rhino-callable names because it also records compiler-generated/inherited/reflected entries). 87 names overlap, 17 pinned names are absent, 23 host source-declaration names are additional. Of the 87 overlapping names, **67 have the same simple source type-shape** and **20 have a type/overload/return mismatch**. This is not a JVM descriptor proof: simple names do not prove fully-qualified type identity, Kotlin metadata, nullability annotations, default/synthetic overloads, @Keep/R8 retention, receiver identity or behavior.
- **20 overlapping names with source type-shape deltas:**

| Name | Pinned declaration shape | Host declaration shape | Main delta |
|---|---|---|---|
| `ajax` | `Any -> String?`; `Any, Long? -> String?` | `Any? -> String`; `String -> String` | Nullability/return and overload meaning differ |
| `ajaxAll` | `Array<String> -> Array<StrResponse>`; plus Boolean overload | `Any?, Boolean(default=false) -> Array<RhinoSourceHttpResponse>` | Input and returned response types differ |
| `ajaxTestAll` | `Array<String>, Int -> Array<StrResponse>`; plus Boolean overload | `Any?, Int, Boolean(default=false) -> Array<RhinoSourceHttpResponse>` | Input and returned response types differ |
| `base64Decode` | nullable String input overloads | non-null String input overloads | Null input behavior/overload differs |
| `base64Encode` | returns `String?` | returns `String` | Return nullability differs |
| `connect` | header `String?`; returns `StrResponse` | header `Any?`; returns `RhinoSourceHttpResponse` | Parameter and return types differ |
| `get` | headers Any?; returns `Connection.Response` | returns `RhinoSourceHttpResponse`; extra `get(String): Any` | Response type and overload set differ |
| `getBatchContext` | returns `BatchContentContext?` | returns `Any?` | Concrete context type is erased |
| `getFile` | returns `java.io.File` | returns `RhinoSourceFileHandle` | Return object differs |
| `getSource` | returns `BaseSource?` | returns `Map<String, Any?>` | Source identity/type differs |
| `getTag` | returns `String?` | returns `String` | Nullability differs |
| `head` | returns `Connection.Response` | returns `RhinoSourceHttpResponse` | Return object differs |
| `hexEncodeToString` | returns `String?` | returns `String` | Return nullability differs |
| `htmlFormat` | non-null String arguments | nullable String arguments | Null input contract differs |
| `log` | returns `Any?` | returns `String` | Return type/side-effect value differs |
| `logType` | returns Unit | returns String | Return contract differs |
| `post` | returns `Connection.Response` | returns `RhinoSourceHttpResponse` | Return object differs |
| `timeFormat` | Long input | Number and String overloads | Input overload set differs |
| `timeFormatUTC` | Long input; nullable String result | Number/String inputs; non-null String result | Input and return contract differ |
| `toURL` | returns `JsURL` | returns `RhinoLegadoUrl` | Return object differs |

- **67 same simple source type-shape names:** `HMacBase64`, `HMacHex`, `aesBase64DecodeToByteArray`, `aesBase64DecodeToString`, `aesDecodeArgsBase64Str`, `aesDecodeToByteArray`, `aesDecodeToString`, `aesEncodeArgsBase64Str`, `aesEncodeToBase64ByteArray`, `aesEncodeToBase64String`, `aesEncodeToByteArray`, `aesEncodeToString`, `androidId`, `base64DecodeToByteArray`, `bytesToStr`, `cacheContent`, `cacheFile`, `createAsymmetricCrypto`, `createSign`, `createSymmetricCrypto`, `deleteFile`, `desBase64DecodeToString`, `desDecodeToString`, `desEncodeToBase64String`, `desEncodeToString`, `digestBase64Str`, `digestHex`, `downloadFile`, `encodeURI`, `get7zByteArrayContent`, `get7zStringContent`, `getCookie`, `getRarByteArrayContent`, `getRarStringContent`, `getSourceNavigationContext`, `getTxtInFolder`, `getWebViewUA`, `getZipByteArrayContent`, `getZipStringContent`, `hexDecodeToByteArray`, `hexDecodeToString`, `importScript`, `lock`, `longToast`, `md5Encode`, `md5Encode16`, `queryBase64TTF`, `queryTTF`, `randomUUID`, `readFile`, `readTxtFile`, `replaceFont`, `s2t`, `singleFlight`, `strToBytes`, `t2s`, `tick`, `toNumChapter`, `toast`, `tripleDESDecodeArgsBase64Str`, `tripleDESDecodeStr`, `tripleDESEncodeArgsBase64Str`, `tripleDESEncodeBase64Str`, `un7zFile`, `unArchiveFile`, `unrarFile`, `unzipFile`.
- **17 pinned-only names remain:** `getReadBookConfig`, `getReadBookConfigMap`, `getThemeConfig`, `getThemeConfigMap`, `getThemeMode`, `getVerificationCode`, `openUrl`, `openVideoPlayer`, `refreshBookInfo`, `refreshBookToc`, `refreshContent`, `showBrowser`, `startBrowser`, `startBrowserAwait`, `webView`, `webViewGetOverrideUrl`, `webViewGetSource`.
- **23 host-only source declaration names:** `aesCrypt`, `base64DecodeBytes`, `base64DecodeToString`, `copyByteRange`, `decodeURI`, `decodeURIComponent`, `encodeURIComponent`, `functionThisObj`, `getElement`, `getElements`, `getStoredString`, `getString`, `getStringList`, `getVariable`, `parseHtml`, `parseJsRequestHeaders`, `put`, `putString`, `setContent`, `urlDecode`, `urlEncode`, `utf8Decode`, `utf8Encode`.
- **Interpretation:** 67 matching source type-shapes do not mean 67 behaviorally compatible APIs. Examples already known from the pinned bodies include `cacheContent` lacking a working BatchContentContext in the host, `getCookie`/cache/source objects using different owners, and file/archive helpers using different providers and bounds. The 20 mismatches above are source-declaration differences even before returned-object recursive ABI and caller-context semantics are considered.
- **Remaining to close Task 026FE:** exact JVM descriptors/metadata and default-argument bridges for pinned upstream classes; fully qualified returned-object class identity; all AnalyzeRule/AnalyzeUrl receiver-specific methods beyond the shared JsExtensions union; source caller and behavior for all common names; Release/R8 retention; dynamic invocation by external source scripts. No upstream compiled artifact or Release/R8 observation was generated in this task.
- **Disposition:** Task 026FE advances from name-level comparison to normalized source type-shape comparison but remains **PARTIAL / NOT ACCEPTED**. This is not a complete 87-row caller/body differential or a complete JVM/DEX/Rhino crosswalk. No production/test source changed and no build/test/CI/device/network/live-source command was run.


## Addendum — caller-specific `java=this` receiver classes beyond the 104-name interface union

The previous 104-name comparison covers `JsExtensions` + inherited `JsEncodeUtils`. It is not the complete public surface available to scripts, because upstream BaseSource, AnalyzeRule and AnalyzeUrl each install themselves as the `java` receiver in their own evaluation context. The exact pinned class files were re-extracted at the same upstream SHA and compared to the main host `RhinoSafeSourceJavaExtensions` source snapshot.

### BaseSource-specific public declarations

Pinned `BaseSource.kt`, blob `9f5174d7ad6cb74a7e6b2d1f9260d90e3e8e6baa`: 30 public class-level declarations / 27 names beyond or in addition to the shared interface. Of these, only `getVariable` and `put` have same-name declarations in the main host `java` class. The following 25 names are not declared by the host main `java` class:

`run`, `getKey`, `getLoginUiJs`, `isLoginUiV2`, `evalLoginUiV2`, `evalLoginActionV2`, `getLoginJs`, `hasLoginForm`, `hasLogin`, `login`, `getHeaderMap`, `getLoginHeader`, `getLoginHeaderMap`, `putLoginHeader`, `removeLoginHeader`, `getLoginInfo`, `getLoginInfoMap`, `putLoginInfo`, `removeLoginInfo`, `setVariable`, `putVariable`, `refreshExplore`, `refreshJSLib`, `putConcurrent`, `evalJS`.

Some login/variable names have related methods on the separate host `scope.source = RhinoSourceLoginExtensions` object, but that does not restore upstream identity: upstream BaseSource binds `java === source === sourceApi` to one BaseSource instance. Host binds `java` and `source` to different objects, does not install `sourceApi`, and the main Java bridge's `getSource()` returns a Map. Related method names on a different object do not satisfy the receiver/alias contract.

### AnalyzeRule-specific public declarations

Pinned `AnalyzeRule.kt`, blob `7591a026a072ac8a6fe4902add0795812fe0a0a6`: 22 public class-level declarations / 14 names. Six names overlap the main host bridge (`getElement`, `getElements`, `getString`, `getStringList`, `put`, `setContent`), but their presence on the host helper does not prove the same AnalyzeRule receiver, state or result behavior.

The following eight AnalyzeRule-specific names are not declared by the host main `java` class:

- `setRuleName(name: String)`
- `setBaseUrl(baseUrl: String?): AnalyzeRule`
- `setRedirectUrl(url: String): URL?`
- `splitSourceRule(ruleStr: String?, allInOne: Boolean = false): List<SourceRule>`
- `setLocal(key: String, value: String): AnalyzeRule`
- `evalJS(jsStr: String, result: Any? = null): Any?`
- `reGetBook()`
- `refreshTocUrl()`

Upstream AnalyzeRule's `java=this` receiver is a stateful AnalyzeRule instance with rule name/base URL/redirect URL/result/local state and access to its BaseSource. A generic helper exposing similarly named element/string methods is not the same evaluator object.

### AnalyzeUrl-specific public declarations

Pinned `AnalyzeUrl.kt`, blob `d898c88dfd844d73f06d9396d0b46f39939f7e6c`: 20 public class-level declarations / 17 names. Only `put` overlaps the main host bridge. The following 16 names are absent from the host main `java` class:

- `initUrl()`
- `evalJS(jsStr: String, result: Any? = null): Any?`
- `getStrResponseAwait(jsStr: String? = null, sourceRegex: String? = null, useWebView: Boolean = true, isTest: Boolean = false, skipRateLimit: Boolean = false): StrResponse`
- `getStrResponse(jsStr: String? = null, sourceRegex: String? = null, useWebView: Boolean = true): StrResponse`
- `getResponseAwait(): Response`
- `getErrResponse(e: Throwable): Response`
- `getErrStrResponse(e: Throwable): StrResponse`
- `getResponse(): Response`
- `getByteArrayAwait(): ByteArray`
- `getByteArray(): ByteArray`
- `getInputStreamAwait(): InputStream`
- `getInputStream(): InputStream`
- `upload(fileName: String, file: Any, contentType: String): StrResponse`
- `getGlideUrl(): GlideUrl`
- `getUserAgent(): String`
- `isPost(): Boolean`

This is the actual URL/HTTP execution object used by upstream AnalyzeUrl JS context. Badcat's `SourceHttpGateway` and `RhinoSafeSourceJavaExtensions` provide a different bounded transport pipeline; they do not expose the same AnalyzeUrl instance or its response/byte/stream/upload/WebView methods. The separate URL-option audit `R3-S0-ANALYZEURL-HTTP-OPTIONS-007` covers the request semantics and explicit WebView/DNS/type gaps.

### Consequence for Task 026FE and Stage-0

- The 104-name interface union is a useful shared contract inventory, but not a complete upstream `java` receiver inventory. The class-specific BaseSource/AnalyzeRule/AnalyzeUrl declarations must be included in the caller-context matrix.
- **Known source-side additional surfaces:** BaseSource 25 names absent from the main host java class; AnalyzeRule 8; AnalyzeUrl 16. Some BaseSource login methods have separate host source-facade analogues, but object identity, aliasing, return type and lifecycle remain different.
- These are static declarations only. Dynamic script reachability, overloaded JVM descriptors, default bridges, full returned-object graph, Release/R8 and actual source execution remain unresolved.
- **Disposition:** Task 026FE remains **PARTIAL / NOT ACCEPTED**. No method exposure or source implementation was changed; no build/test/CI/device/network/live-source execution was performed.
