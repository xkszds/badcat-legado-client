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



## Addendum — complete 87-name shared declaration/overload map (static source layer)

- **Snapshot:** pinned `JsExtensions.kt` blob `f6808edd2a0d312e8bd13649935dea444cb82581`, `JsEncodeUtils.kt` blob `c75b61650db2abdd64a09d2bd8340ef14c2947b3`; host `RhinoSafeSourceJavaExtensions.kt` blob `6a00e649895c4c1d223b768c6b288632ec033de9`. The host code snapshot remains `0b908512268602b78878527d994df4399fff143b`; the docs branch HEAD before this corrected append was `1c5893477a8f22da69ef4cc0be3a083a1b8ba04d`.
- The host extraction is restricted to the `RhinoSafeSourceJavaExtensions` class body (source lines before the following top-level response wrapper classes). It does not count methods from `RhinoSourceHttpResponse`, file/URL/crypto wrappers or other later classes in the same Kotlin file.
- This matrix maps every shared source-declaration name and all extracted overload declarations to source line/signature. It retains explicit source signatures, but it is **not** a compiled JVM descriptor table: Kotlin synthetic `$default` methods, bridge methods, package/file facades, inherited methods, fully-qualified type identity, Kotlin metadata, DEX/R8 and runtime overload selection require separate evidence.
- Annotation labels record only a directly adjacent `@JavascriptInterface` found in source; absence is not proof of Rhino invisibility. The pinned class-level `@Keep` and generic Rhino wrapper behavior remain separate concerns.
- **Corrected count reconciliation:** 148 pinned declarations / 104 unique names; 150 host class-level declarations / 110 names; 87 shared names; 17 pinned-only names; 23 host-only source names. This agrees with the prior 148/104 vs 150/110 inventory. The normalized source-shape summary remains 67 same-shape names / 20 shape-delta names.

| Name | Pinned declarations (file:line, signature, direct annotation) | Host class declarations (line, signature, direct annotation) | Simple source-shape |
|---|---|---|---|
| `HMacBase64` | JsEncodeUtils.kt:506 fun HMacBase64( data: String, algorithm: String, key: String ): String { [@JavascriptInterface] | 1347 fun HMacBase64(data: String, algorithm: String, key: String): String = | same simple shape |
| `HMacHex` | JsEncodeUtils.kt:488 fun HMacHex( data: String, algorithm: String, key: String ): String { [@JavascriptInterface] | 1342 fun HMacHex(data: String, algorithm: String, key: String): String = | same simple shape |
| `aesBase64DecodeToByteArray` | JsEncodeUtils.kt:170 fun aesBase64DecodeToByteArray( str: String, key: String, transformation: String, iv: String ): ByteArray? { | 1512 fun aesBase64DecodeToByteArray( str: String, key: String, transformation: String, iv: String ): ByteArray? { | same simple shape |
| `aesBase64DecodeToString` | JsEncodeUtils.kt:188 fun aesBase64DecodeToString( str: String, key: String, transformation: String, iv: String ): String? { [@JavascriptInterface] | 1530 fun aesBase64DecodeToString( str: String, key: String, transformation: String, iv: String ): String? { [@JavascriptInterface] | same simple shape |
| `aesDecodeArgsBase64Str` | JsEncodeUtils.kt:145 fun aesDecodeArgsBase64Str( data: String, key: String, mode: String, padding: String, iv: String ): String? { [@JavascriptInterface] | 1487 fun aesDecodeArgsBase64Str( data: String, key: String, mode: String, padding: String, iv: String ): String? { [@JavascriptInterface] | same simple shape |
| `aesDecodeToByteArray` | JsEncodeUtils.kt:106 fun aesDecodeToByteArray( str: String, key: String, transformation: String, iv: String ): ByteArray? { | 1448 fun aesDecodeToByteArray( str: String, key: String, transformation: String, iv: String ): ByteArray? { | same simple shape |
| `aesDecodeToString` | JsEncodeUtils.kt:124 fun aesDecodeToString( str: String, key: String, transformation: String, iv: String ): String? { [@JavascriptInterface] | 1466 fun aesDecodeToString( str: String, key: String, transformation: String, iv: String ): String? { [@JavascriptInterface] | same simple shape |
| `aesEncodeArgsBase64Str` | JsEncodeUtils.kt:280 fun aesEncodeArgsBase64Str( data: String, key: String, mode: String, padding: String, iv: String ): String? { [@JavascriptInterface] | 1622 fun aesEncodeArgsBase64Str( data: String, key: String, mode: String, padding: String, iv: String ): String? { [@JavascriptInterface] | same simple shape |
| `aesEncodeToBase64ByteArray` | JsEncodeUtils.kt:240 fun aesEncodeToBase64ByteArray( data: String, key: String, transformation: String, iv: String ): ByteArray? { | 1582 fun aesEncodeToBase64ByteArray( data: String, key: String, transformation: String, iv: String ): ByteArray? { | same simple shape |
| `aesEncodeToBase64String` | JsEncodeUtils.kt:258 fun aesEncodeToBase64String( data: String, key: String, transformation: String, iv: String ): String? { [@JavascriptInterface] | 1600 fun aesEncodeToBase64String( data: String, key: String, transformation: String, iv: String ): String? { [@JavascriptInterface] | same simple shape |
| `aesEncodeToByteArray` | JsEncodeUtils.kt:205 fun aesEncodeToByteArray( data: String, key: String, transformation: String, iv: String ): ByteArray? { | 1547 fun aesEncodeToByteArray( data: String, key: String, transformation: String, iv: String ): ByteArray? { | same simple shape |
| `aesEncodeToString` | JsEncodeUtils.kt:223 fun aesEncodeToString( data: String, key: String, transformation: String, iv: String ): String? { [@JavascriptInterface] | 1565 fun aesEncodeToString( data: String, key: String, transformation: String, iv: String ): String? { [@JavascriptInterface] | same simple shape |
| `ajax` | JsExtensions.kt:176 fun ajax(url: Any): String? {<br>JsExtensions.kt:180 fun ajax(url: Any, callTimeout: Long?): String? { | 1248 fun ajax(urlAndOptions: String): String = ajax(urlAndOptions as Any?)<br>1251 fun ajax(url: Any?): String = runCatching { | shape delta |
| `ajaxAll` | JsExtensions.kt:200 fun ajaxAll(urlList: Array<String>): Array<StrResponse> {<br>JsExtensions.kt:203 fun ajaxAll(urlList: Array<String>, skipRateLimit: Boolean): Array<StrResponse> { | 940 fun ajaxAll(urls: Any?, skipRateLimit: Boolean = false): Array<RhinoSourceHttpResponse> { | shape delta |
| `ajaxTestAll` | JsExtensions.kt:219 fun ajaxTestAll(urlList: Array<String>, timeout: Int): Array<StrResponse> {<br>JsExtensions.kt:222 fun ajaxTestAll(urlList: Array<String>, timeout: Int, skipRateLimit: Boolean): Array<StrResponse> { | 968 fun ajaxTestAll(urls: Any?, timeout: Int, skipRateLimit: Boolean = false): Array<RhinoSourceHttpResponse> { | shape delta |
| `androidId` | JsExtensions.kt:1234 fun androidId(): String { [@JavascriptInterface] | 97 fun androidId(): String = androidIdProvider() | same simple shape |
| `base64Decode` | JsExtensions.kt:676 fun base64Decode(str: String?): String { [@JavascriptInterface]<br>JsExtensions.kt:681 fun base64Decode(str: String?, charset: String): String { [@JavascriptInterface]<br>JsExtensions.kt:686 fun base64Decode(str: String, flags: Int): String { [@JavascriptInterface] | 1358 fun base64Decode(value: String): String = base64Decode(value, Charsets.UTF_8.name())<br>1360 fun base64Decode(value: String, charset: String): String =<br>1363 fun base64Decode(value: String, flags: Int): String = | shape delta |
| `base64DecodeToByteArray` | JsExtensions.kt:690 fun base64DecodeToByteArray(str: String?): ByteArray? {<br>JsExtensions.kt:697 fun base64DecodeToByteArray(str: String?, flags: Int): ByteArray? { | 1368 fun base64DecodeToByteArray(value: String?): ByteArray? =<br>1371 fun base64DecodeToByteArray(value: String?, flags: Int): ByteArray? = | same simple shape |
| `base64Encode` | JsExtensions.kt:705 fun base64Encode(str: String): String? { [@JavascriptInterface]<br>JsExtensions.kt:710 fun base64Encode(str: String, flags: Int): String? { [@JavascriptInterface] | 1353 fun base64Encode(value: String): String = base64Encode(value, BASE64_NO_WRAP)<br>1355 fun base64Encode(value: String, flags: Int): String = | shape delta |
| `bytesToStr` | JsExtensions.kt:664 fun bytesToStr(bytes: ByteArray): String {<br>JsExtensions.kt:668 fun bytesToStr(bytes: ByteArray, charset: String): String { | 1374 fun bytesToStr(value: ByteArray): String = bytesToStr(value, Charsets.UTF_8.name())<br>1376 fun bytesToStr(value: ByteArray, charset: String): String = | same simple shape |
| `cacheContent` | JsExtensions.kt:149 fun cacheContent(chapter: Any?, content: String): Boolean { [@JavascriptInterface] | 201 fun cacheContent(chapter: Any?, content: String): Boolean { | same simple shape |
| `cacheFile` | JsExtensions.kt:470 fun cacheFile(urlStr: String): String { [@JavascriptInterface]<br>JsExtensions.kt:479 fun cacheFile(urlStr: String, saveTime: Int): String { [@JavascriptInterface] | 1277 fun cacheFile(url: String): String = cacheFile(url, 0)<br>1279 fun cacheFile(url: String, saveTime: Int): String { | same simple shape |
| `connect` | JsExtensions.kt:240 fun connect(urlStr: String): StrResponse {<br>JsExtensions.kt:256 fun connect(urlStr: String, header: String?): StrResponse {<br>JsExtensions.kt:260 fun connect(urlStr: String, header: String?, callTimeout: Long?): StrResponse { | 917 fun connect(url: String): RhinoSourceHttpResponse = connect(url, null, null)<br>919 fun connect(url: String, headers: Any?): RhinoSourceHttpResponse = connect(url, headers, null)<br>921 fun connect(url: String, headers: Any?, callTimeout: Long?): RhinoSourceHttpResponse = try { | shape delta |
| `createAsymmetricCrypto` | JsEncodeUtils.kt:80 fun createAsymmetricCrypto( transformation: String ): AsymmetricCrypto { | 1422 fun createAsymmetricCrypto( transformation: String ): AsymmetricCrypto { | same simple shape |
| `createSign` | JsEncodeUtils.kt:87 fun createSign( algorithm: String ): Sign { | 1429 fun createSign( algorithm: String ): Sign { | same simple shape |
| `createSymmetricCrypto` | JsEncodeUtils.kt:45 fun createSymmetricCrypto( transformation: String, key: ByteArray?, iv: ByteArray? ): SymmetricCrypto {<br>JsEncodeUtils.kt:54 fun createSymmetricCrypto( transformation: String, key: ByteArray ): SymmetricCrypto {<br>JsEncodeUtils.kt:61 fun createSymmetricCrypto( transformation: String, key: String ): SymmetricCrypto {<br>JsEncodeUtils.kt:68 fun createSymmetricCrypto( transformation: String, key: String, iv: String? ): SymmetricCrypto { | 1385 fun createSymmetricCrypto( transformation: String, key: ByteArray?, iv: ByteArray? ): SymmetricCrypto {<br>1396 fun createSymmetricCrypto( transformation: String, key: ByteArray ): SymmetricCrypto {<br>1403 fun createSymmetricCrypto( transformation: String, key: String ): SymmetricCrypto {<br>1410 fun createSymmetricCrypto( transformation: String, key: String, iv: String? ): SymmetricCrypto { | same simple shape |
| `deleteFile` | JsExtensions.kt:848 fun deleteFile(path: String): Boolean { [@JavascriptInterface] | 761 fun deleteFile(path: String): Boolean { | same simple shape |
| `desBase64DecodeToString` | JsEncodeUtils.kt:307 fun desBase64DecodeToString( data: String, key: String, transformation: String, iv: String ): String? { [@JavascriptInterface] | 1649 fun desBase64DecodeToString( data: String, key: String, transformation: String, iv: String ): String? { [@JavascriptInterface] | same simple shape |
| `desDecodeToString` | JsEncodeUtils.kt:296 fun desDecodeToString( data: String, key: String, transformation: String, iv: String ): String? { [@JavascriptInterface] | 1638 fun desDecodeToString( data: String, key: String, transformation: String, iv: String ): String? { [@JavascriptInterface] | same simple shape |
| `desEncodeToBase64String` | JsEncodeUtils.kt:329 fun desEncodeToBase64String( data: String, key: String, transformation: String, iv: String ): String? { [@JavascriptInterface] | 1671 fun desEncodeToBase64String( data: String, key: String, transformation: String, iv: String ): String? { [@JavascriptInterface] | same simple shape |
| `desEncodeToString` | JsEncodeUtils.kt:318 fun desEncodeToString( data: String, key: String, transformation: String, iv: String ): String? { [@JavascriptInterface] | 1660 fun desEncodeToString( data: String, key: String, transformation: String, iv: String ): String? { [@JavascriptInterface] | same simple shape |
| `digestBase64Str` | JsEncodeUtils.kt:471 fun digestBase64Str( data: String, algorithm: String, ): String { [@JavascriptInterface] | 1336 fun digestBase64Str(data: String, algorithm: String): String { | same simple shape |
| `digestHex` | JsEncodeUtils.kt:456 fun digestHex( data: String, algorithm: String, ): String { [@JavascriptInterface] | 1333 fun digestHex(data: String, algorithm: String): String = | same simple shape |
| `downloadFile` | JsExtensions.kt:518 fun downloadFile(url: String): String { [@JavascriptInterface]<br>JsExtensions.kt:554 fun downloadFile(content: String, url: String): String { [@JavascriptInterface] | 301 fun downloadFile(url: String): String {<br>328 fun downloadFile(content: String, url: String): String { | same simple shape |
| `encodeURI` | JsExtensions.kt:752 fun encodeURI(str: String): String { [@JavascriptInterface]<br>JsExtensions.kt:761 fun encodeURI(str: String, enc: String): String { [@JavascriptInterface] | 1867 fun encodeURI(value: String, charset: String): String = runCatching {<br>1872 fun encodeURI(value: String): String = runCatching { | same simple shape |
| `get` | JsExtensions.kt:575 fun get(urlStr: String, headers: Any?): Connection.Response {<br>JsExtensions.kt:579 fun get(urlStr: String, headers: Any?, timeout: Int?): Connection.Response { | 851 fun get(urlOrKey: String): Any =<br>881 fun get(url: String, headers: Any?): RhinoSourceHttpResponse = get(url, headers, null)<br>883 fun get(url: String, headers: Any?, timeout: Int?): RhinoSourceHttpResponse = | shape delta |
| `get7zByteArrayContent` | JsExtensions.kt:1030 fun get7zByteArrayContent(url: String, path: String): ByteArray? { | 677 fun get7zByteArrayContent(url: String, path: String): ByteArray? = | same simple shape |
| `get7zStringContent` | JsExtensions.kt:966 fun get7zStringContent(url: String, path: String): String { [@JavascriptInterface]<br>JsExtensions.kt:973 fun get7zStringContent(url: String, path: String, charsetName: String): String { [@JavascriptInterface] | 690 fun get7zStringContent(url: String, path: String): String {<br>695 fun get7zStringContent(url: String, path: String, charsetName: String): String { | same simple shape |
| `getBatchContext` | JsExtensions.kt:135 fun getBatchContext(): BatchContentContext? = null | 194 fun getBatchContext(): Any? = null | shape delta |
| `getCookie` | JsExtensions.kt:499 fun getCookie(tag: String): String { [@JavascriptInterface]<br>JsExtensions.kt:504 fun getCookie(tag: String, key: String?): String { [@JavascriptInterface] | 1314 fun getCookie(tag: String): String = cookieReader(tag)<br>1316 fun getCookie(tag: String, key: String?): String { | same simple shape |
| `getFile` | JsExtensions.kt:802 fun getFile(path: String): File { | 389 fun getFile(path: String): RhinoSourceFileHandle = | shape delta |
| `getRarByteArrayContent` | JsExtensions.kt:1012 fun getRarByteArrayContent(url: String, path: String): ByteArray? { | 673 fun getRarByteArrayContent(url: String, path: String): ByteArray? = | same simple shape |
| `getRarStringContent` | JsExtensions.kt:947 fun getRarStringContent(url: String, path: String): String { [@JavascriptInterface]<br>JsExtensions.kt:954 fun getRarStringContent(url: String, path: String, charsetName: String): String { [@JavascriptInterface] | 680 fun getRarStringContent(url: String, path: String): String {<br>685 fun getRarStringContent(url: String, path: String, charsetName: String): String { | same simple shape |
| `getSource` | JsExtensions.kt:127 fun getSource(): BaseSource? | 211 fun getSource(): Map<String, Any?> = sourceDescriptor.toMap() | shape delta |
| `getSourceNavigationContext` | JsExtensions.kt:129 fun getSourceNavigationContext(): CoroutineContext = EmptyCoroutineContext | 206 fun getSourceNavigationContext(): CoroutineContext = EmptyCoroutineContext | same simple shape |
| `getTag` | JsExtensions.kt:128 fun getTag(): String? | 209 fun getTag(): String = sourceTag | shape delta |
| `getTxtInFolder` | JsExtensions.kt:903 fun getTxtInFolder(path: String): String { [@JavascriptInterface] | 586 fun getTxtInFolder(path: String): String { | same simple shape |
| `getWebViewUA` | JsExtensions.kt:791 fun getWebViewUA(): String { [@JavascriptInterface] | 1311 fun getWebViewUA(): String = webViewUserAgent | same simple shape |
| `getZipByteArrayContent` | JsExtensions.kt:984 fun getZipByteArrayContent(url: String, path: String): ByteArray? { | 636 fun getZipByteArrayContent(url: String, path: String): ByteArray? { | same simple shape |
| `getZipStringContent` | JsExtensions.kt:928 fun getZipStringContent(url: String, path: String): String { [@JavascriptInterface]<br>JsExtensions.kt:935 fun getZipStringContent(url: String, path: String, charsetName: String): String { [@JavascriptInterface] | 723 fun getZipStringContent(url: String, path: String): String {<br>728 fun getZipStringContent(url: String, path: String, charsetName: String): String { | same simple shape |
| `head` | JsExtensions.kt:602 fun head(urlStr: String, headers: Any?): Connection.Response {<br>JsExtensions.kt:606 fun head(urlStr: String, headers: Any?, timeout: Int?): Connection.Response { | 886 fun head(url: String, headers: Any?): RhinoSourceHttpResponse = head(url, headers, null)<br>888 fun head(url: String, headers: Any?, timeout: Int?): RhinoSourceHttpResponse = | shape delta |
| `hexDecodeToByteArray` | JsExtensions.kt:715 fun hexDecodeToByteArray(hex: String): ByteArray? { | 1146 fun hexDecodeToByteArray(hex: String): ByteArray? { | same simple shape |
| `hexDecodeToString` | JsExtensions.kt:721 fun hexDecodeToString(hex: String): String? { [@JavascriptInterface] | 1156 fun hexDecodeToString(hex: String): String? = | same simple shape |
| `hexEncodeToString` | JsExtensions.kt:727 fun hexEncodeToString(utf8: String): String? { [@JavascriptInterface] | 1159 fun hexEncodeToString(value: String): String = | shape delta |
| `htmlFormat` | JsExtensions.kt:770 fun htmlFormat(str: String): String { [@JavascriptInterface]<br>JsExtensions.kt:775 fun htmlFormat(str: String, redirectUrl: String): String { [@JavascriptInterface] | 1179 fun htmlFormat(value: String?): String = formatKeepImages(value, null)<br>1181 fun htmlFormat(value: String?, redirectUrl: String?): String { | shape delta |
| `importScript` | JsExtensions.kt:455 fun importScript(path: String): String { [@JavascriptInterface] | 1304 fun importScript(path: String): String { | same simple shape |
| `lock` | JsExtensions.kt:1327 fun lock( name: String, action: Function, timeoutMs: Long ) {<br>JsExtensions.kt:1338 fun lock( name: String, action: Function ) = lock(name, action, 15_000L) | 1091 fun lock(name: String, action: Function) = lock(name, action, 15_000L)<br>1093 fun lock(name: String, action: Function, timeoutMs: Long) { | same simple shape |
| `log` | JsExtensions.kt:1205 fun log(msg: Any?): Any? { | 1328 fun log(value: Any?): String = value?.toString().orEmpty() | shape delta |
| `logType` | JsExtensions.kt:1217 fun logType(any: Any?) { | 1162 fun logType(value: Any?): String = value?.javaClass?.name ?: "null" | shape delta |
| `longToast` | JsExtensions.kt:1197 fun longToast(msg: Any?) { | 104 fun longToast(msg: Any?) { | same simple shape |
| `md5Encode` | JsEncodeUtils.kt:22 fun md5Encode(str: String): String { [@JavascriptInterface] | 1330 fun md5Encode(value: String): String = digest("MD5", value) | same simple shape |
| `md5Encode16` | JsEncodeUtils.kt:27 fun md5Encode16(str: String): String { [@JavascriptInterface] | 1350 fun md5Encode16(value: String): String = md5Encode(value).substring(8, 24) | same simple shape |
| `post` | JsExtensions.kt:629 fun post(urlStr: String, body: String, headers: Any?): Connection.Response {<br>JsExtensions.kt:633 fun post(urlStr: String, body: String, headers: Any?, timeout: Int?): Connection.Response { | 891 fun post(url: String, body: String, headers: Any?): RhinoSourceHttpResponse =<br>894 fun post(url: String, body: String, headers: Any?, timeout: Int?): RhinoSourceHttpResponse = | shape delta |
| `queryBase64TTF` | JsExtensions.kt:1052 fun queryBase64TTF(data: String?): QueryTTF? { | 114 fun queryBase64TTF(data: String?): QueryTTF? = queryTTF(data) | same simple shape |
| `queryTTF` | JsExtensions.kt:1063 fun queryTTF(data: Any?, useCache: Boolean): QueryTTF? {<br>JsExtensions.kt:1107 fun queryTTF(data: Any?): QueryTTF? { | 112 fun queryTTF(data: Any?): QueryTTF? = queryTTF(data, true)<br>116 fun queryTTF(data: Any?, useCache: Boolean): QueryTTF? { | same simple shape |
| `randomUUID` | JsExtensions.kt:1229 fun randomUUID(): String { [@JavascriptInterface] | 1270 fun randomUUID(): String = UUID.randomUUID().toString() | same simple shape |
| `readFile` | JsExtensions.kt:817 fun readFile(path: String): ByteArray? { | 363 fun readFile(path: String): ByteArray? { | same simple shape |
| `readTxtFile` | JsExtensions.kt:826 fun readTxtFile(path: String): String { [@JavascriptInterface]<br>JsExtensions.kt:836 fun readTxtFile(path: String, charsetName: String): String { [@JavascriptInterface] | 351 fun readTxtFile(path: String): String {<br>357 fun readTxtFile(path: String, charsetName: String): String { | same simple shape |
| `replaceFont` | JsExtensions.kt:1117 fun replaceFont( text: String, errorQueryTTF: QueryTTF?, correctQueryTTF: QueryTTF?, filter: Boolean ): String {<br>JsExtensions.kt:1154 fun replaceFont( text: String, errorQueryTTF: QueryTTF?, correctQueryTTF: QueryTTF? ): String { | 159 fun replaceFont( text: String, errorQueryTTF: QueryTTF?, correctQueryTTF: QueryTTF?, filter: Boolean, ): String {<br>187 fun replaceFont( text: String, errorQueryTTF: QueryTTF?, correctQueryTTF: QueryTTF?, ): String = replaceFont(text, errorQueryTTF, correctQueryTTF, false) | same simple shape |
| `s2t` | JsExtensions.kt:786 fun s2t(text: String): String { [@JavascriptInterface] | 1937 fun s2t(value: String): String = QuickChineseUtils.s2t(value) | same simple shape |
| `singleFlight` | JsExtensions.kt:1305 fun singleFlight( name: String, action: Function, timeoutMs: Long ) {<br>JsExtensions.kt:1322 fun singleFlight( name: String, action: Function ) = singleFlight(name, action, 15_000L) | 1083 fun singleFlight(name: String, action: Function) = singleFlight(name, action, 15_000L)<br>1085 fun singleFlight(name: String, action: Function, timeoutMs: Long) { | same simple shape |
| `strToBytes` | JsExtensions.kt:655 fun strToBytes(str: String): ByteArray {<br>JsExtensions.kt:659 fun strToBytes(str: String, charset: String): ByteArray { | 1379 fun strToBytes(value: String): ByteArray = strToBytes(value, Charsets.UTF_8.name())<br>1381 fun strToBytes(value: String, charset: String): ByteArray = | same simple shape |
| `t2s` | JsExtensions.kt:781 fun t2s(text: String): String { [@JavascriptInterface] | 1934 fun t2s(value: String): String = LegadoChineseConversion.traditionalToSimple(value) | same simple shape |
| `tick` | JsExtensions.kt:1343 fun tick(name: String): Int { | 1099 fun tick(name: String): Int = LegadoSourceLock.tick(sourceConcurrencyKey(name)) | same simple shape |
| `timeFormat` | JsExtensions.kt:747 fun timeFormat(time: Long): String { [@JavascriptInterface] | 1129 fun timeFormat(timestamp: Number): String =<br>1132 fun timeFormat(timestamp: String): String = | shape delta |
| `timeFormatUTC` | JsExtensions.kt:735 fun timeFormatUTC(time: Long, format: String, sh: Int): String? { [@JavascriptInterface] | 1136 fun timeFormatUTC(timestamp: Number, format: String, sh: Int): String =<br>1142 fun timeFormatUTC(timestamp: String, format: String, sh: Int): String = | shape delta |
| `toNumChapter` | JsExtensions.kt:1167 fun toNumChapter(s: String?): String? { [@JavascriptInterface] | 1789 fun toNumChapter(source: String?): String? { | same simple shape |
| `toURL` | JsExtensions.kt:1178 fun toURL(urlStr: String): JsURL {<br>JsExtensions.kt:1182 fun toURL(url: String, baseUrl: String? = null): JsURL { | 1800 fun toURL(value: String): RhinoLegadoUrl = RhinoLegadoUrl(value)<br>1803 fun toURL(value: String, baseUrl: String?): RhinoLegadoUrl = | shape delta |
| `toast` | JsExtensions.kt:1189 fun toast(msg: Any?) { | 100 fun toast(msg: Any?) { | same simple shape |
| `tripleDESDecodeArgsBase64Str` | JsEncodeUtils.kt:376 fun tripleDESDecodeArgsBase64Str( data: String, key: String, mode: String, padding: String, iv: String ): String? { [@JavascriptInterface] | 1718 fun tripleDESDecodeArgsBase64Str( data: String, key: String, mode: String, padding: String, iv: String ): String? { [@JavascriptInterface] | same simple shape |
| `tripleDESDecodeStr` | JsEncodeUtils.kt:351 fun tripleDESDecodeStr( data: String, key: String, mode: String, padding: String, iv: String ): String? { [@JavascriptInterface] | 1693 fun tripleDESDecodeStr( data: String, key: String, mode: String, padding: String, iv: String ): String? { [@JavascriptInterface] | same simple shape |
| `tripleDESEncodeArgsBase64Str` | JsEncodeUtils.kt:432 fun tripleDESEncodeArgsBase64Str( data: String, key: String, mode: String, padding: String, iv: String ): String? { [@JavascriptInterface] | 1774 fun tripleDESEncodeArgsBase64Str( data: String, key: String, mode: String, padding: String, iv: String ): String? { [@JavascriptInterface] | same simple shape |
| `tripleDESEncodeBase64Str` | JsEncodeUtils.kt:406 fun tripleDESEncodeBase64Str( data: String, key: String, mode: String, padding: String, iv: String ): String? { [@JavascriptInterface] | 1748 fun tripleDESEncodeBase64Str( data: String, key: String, mode: String, padding: String, iv: String ): String? { [@JavascriptInterface] | same simple shape |
| `un7zFile` | JsExtensions.kt:869 fun un7zFile(zipPath: String): String { [@JavascriptInterface] | 461 fun un7zFile(zipPath: String): String = unArchiveFile(zipPath) | same simple shape |
| `unArchiveFile` | JsExtensions.kt:889 fun unArchiveFile(zipPath: String): String { [@JavascriptInterface] | 465 fun unArchiveFile(zipPath: String): String = | same simple shape |
| `unrarFile` | JsExtensions.kt:879 fun unrarFile(zipPath: String): String { [@JavascriptInterface] | 462 fun unrarFile(zipPath: String): String = unArchiveFile(zipPath) | same simple shape |
| `unzipFile` | JsExtensions.kt:859 fun unzipFile(zipPath: String): String { [@JavascriptInterface] | 460 fun unzipFile(zipPath: String): String = unArchiveFile(zipPath) | same simple shape |

### Names outside the shared 87

- **Pinned-only (17):** `getReadBookConfig`, `getReadBookConfigMap`, `getThemeConfig`, `getThemeConfigMap`, `getThemeMode`, `getVerificationCode`, `openUrl`, `openVideoPlayer`, `refreshBookInfo`, `refreshBookToc`, `refreshContent`, `showBrowser`, `startBrowser`, `startBrowserAwait`, `webView`, `webViewGetOverrideUrl`, `webViewGetSource`.
- **Host-only (23):** `aesCrypt`, `base64DecodeBytes`, `base64DecodeToString`, `copyByteRange`, `decodeURI`, `decodeURIComponent`, `encodeURIComponent`, `functionThisObj`, `getElement`, `getElements`, `getStoredString`, `getString`, `getStringList`, `getVariable`, `parseHtml`, `parseJsRequestHeaders`, `put`, `putString`, `setContent`, `urlDecode`, `urlEncode`, `utf8Decode`, `utf8Encode`.
- Source declaration line numbers and signatures are bound to the three blob IDs above; do not transfer them to a later source SHA without re-extraction.


## Addendum — AnalyzeRule `getElement(s)` / `getStringList` dynamic return-type and parser-mode mismatch

The class-specific receiver comparison is not only about missing method names. The same names exposed on the host helper have different owners, signatures, result types and parser-mode reachability.

### Pinned AnalyzeRule contract

Pinned `AnalyzeRule.kt`, blob `7591a026a072ac8a6fe4902add0795812fe0a0a6`:

- `getStringList(rule: String?, mContent: Any? = null, isUrl: Boolean = false): List<String>?` at line 205, plus a `List<SourceRule>` overload at line 212. It returns null for a blank rule or null evaluation result; string results are split into lines; `isUrl` resolves each item against redirectUrl and deduplicates.
- `getElement(ruleStr: String): Any?` at line 387 evaluates each SourceRule and its result type depends on parser mode:
  - Regex → `AnalyzeByRegex.getElement`, whose pinned return is `List<String>?` (`7e41eba6a3967746338f12a22ef4ea64dee8254e`, line 9).
  - WebJs → JSON-deserialized `Map<String, Any?>`.
  - JS → arbitrary `evalJS` result.
  - JSONPath → object result.
  - XPath → `List<JXNode>?` (`747886a80e3d367b5db39b6c9843db928ebc5623`, line 52).
  - default Jsoup → actual Jsoup `Elements` (`060cb745126aed3cf2fd9991a12ca11cb115fba7`, `AnalyzeByJSoup.getElements` lines 39/127/298).
- `getElements(ruleStr: String): List<Any>` at line 453 has a similarly mode-dependent intermediate result:
  - Regex → `List<List<String>>` (`AnalyzeByRegex.getElements`, `7e41eba6a3967746338f12a22ef4ea64dee8254e`, line 32).
  - WebJs → `List<Map<String, Any?>>`.
  - JS → arbitrary JS result, subsequently normalized from List/Array/Rhino NativeArray while removing null/NOT_FOUND values.
  - JSONPath → JSON list.
  - XPath → `List<JXNode>`.
  - default Jsoup → actual Jsoup `Elements`.
  The public Kotlin return is `List<Any>`, but this does not erase the mode-specific runtime element types.
- All of these methods run on the live `AnalyzeRule` receiver. In its evaluator context, upstream binds `java=this`, so its mutable `content`, `baseUrl`, `redirectUrl`, rule state, BaseSource, Book/Chapter and `evalJS` are the same execution context.

### Host implementation and caller path

- Host `RhinoSafeSourceJavaExtensions.kt`, blob `6a00e649895c4c1d223b768c6b288632ec033de9`, lines 232–261 exposes:
  - `getStringList(rule: String): Array<String>`, `getStringList(rule: String, content: String): Array<String>`, and `getStringList(rule: String, content: Any?, isUrl: Boolean): Array<String>`.
  - `getElement(rule: String): LegadoSourceElement` and a two-argument content overload.
  - `getElements(rule: String): LegadoSourceElementList` and a two-argument content overload.
- Host `RhinoSourceScriptRuntime.kt`, blob `879d6ed978894b16271cf5207348176fd040eda7`, lines 338–445, injects callbacks that call `LegadoRuleExpressionDispatcher.evaluate` / `evaluateElements`; both are wrapped in `runCatching` and convert failures to empty String/list/null or an empty wrapper list.
- `LegadoRuleExpressionDispatcher.kt`, blob `c81c67147fa59b8fb0cd424d5aae01e82b6f1303`, documents and implements a selector-oriented collection path: CSS, XPath, JSONPath and bounded regex branches return `List<String>`; its resolver explicitly rejects `@js:` as requiring the dedicated Legado runtime. It does not implement AnalyzeRule's WebJs branch or arbitrary JS result branch.
- The host then converts the returned strings to `LegadoSourceElement` / `LegadoSourceElementList`; the latter is a Java `AbstractList` over wrapper objects. It cannot preserve the upstream `List<JXNode>`, nested regex capture lists, JSON maps/lists, arbitrary JS values or actual Jsoup `Elements` object identity.
- The host `getElement` returns only the first wrapper from `evaluateElements`; upstream `getElement` may return a list, map, JSON object, JXNode list, Jsoup Elements or arbitrary JS result. This is a material return-shape mismatch even before method receiver identity is considered.
- The host bridge is a separate `RhinoSafeSourceJavaExtensions` instance, not the live upstream AnalyzeRule. A helper with the same name does not preserve AnalyzeRule's rule state, content mutation, result object, BaseSource, Book/Chapter and `java=this` receiver contract.

### Corrected compatibility classification

| Surface | Pinned upstream | Host current | Classification |
|---|---|---|---|
| `AnalyzeRule.getStringList` | nullable `List<String>?`, overloads for String/List<SourceRule>, optional content/isUrl/unescape semantics | `Array<String>` helper overloads on a different object | signature, nullability, overload and receiver mismatch |
| `AnalyzeRule.getElement` | mode-dependent `Any?` result (Regex/WebJs/JS/JSON/XPath/Jsoup) | first `LegadoSourceElement` wrapper or null | parser-mode and return-object graph mismatch |
| `AnalyzeRule.getElements` | `List<Any>` with mode-dependent item classes and JS array normalization | `LegadoSourceElementList` of serialized HTML wrappers | collection element type, identity and parser-mode mismatch |
| `AnalyzeRule.evalJS` | runs on AnalyzeRule itself with result/context/rule state | generic host evaluator binding | receiver/context mismatch |

**Disposition:** these are confirmed static source/call-chain deltas, not runtime invocation results. Full compatibility requires the actual pinned AnalyzeRule receiver or a behaviorally equivalent typed object graph; expanding `LegadoSourceElement` with convenience methods cannot fix arbitrary JSON/JS/XPath/Regex return types. No production/test source, Gradle, CI, build, device, network or live-source action was performed.
