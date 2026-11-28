# Task 026FB — JsEncodeUtils inherited replacement-helper ABI and ownership audit

**Task ID:** R3-S0-T026-PHASE-A-JSENCODEUTILS-REPLACEMENT-ABI-OWNERSHIP-AUDIT-026FB  
**Status:** registered; read-only audit not yet started.  
**Start branch:** `integration/legado-upstream-runtime`  
**Start HEAD:** `c321a8f2d04156d5f3d5547701567a4ed765c93f`  
**Pinned Legado:** `330e606c4d57e08adc056ff8ab7a4132c784da9a`

## Registration

### 4.27.413 Task 026FB preregistration — JsEncodeUtils inherited replacement-helper ABI and ownership audit (2026-11-29)

- **Task ID:** R3-S0-T026-PHASE-A-JSENCODEUTILS-REPLACEMENT-ABI-OWNERSHIP-AUDIT-026FB
- **Status:** registered; read-only audit not yet started.
- **Start HEAD:** c321a8f2d04156d5f3d5547701567a4ed765c93f; branch `integration/legado-upstream-runtime`; pinned Legado submodule `330e606c4d57e08adc056ff8ab7a4132c784da9a` (verified from the Git tree entry `upstream/legado`).
- **Trigger/dependency:** Task 026FA §4.27.412 found that upstream `RegexJsExtensions` inherits 30 `JsEncodeUtils` declarations/overloads, while the host replacement helper exposes only a 10-method subset and lacks 24 inherited declarations/overloads. This task closes that exact dependency boundary; it does not re-audit RegexExtensions matching/timeout semantics.
- **Goal:** read-only exact audit of the pinned `JsEncodeUtils` declarations and implementations reachable from replacement JS; reconcile signatures, overloads, annotations/keep behavior, argument coercion, return types, encoding/crypto algorithms, errors/null/empty behavior, mutable state and thread/lifecycle requirements with all host implementations, bridges, callers and tests.
- **Target evidence:** pinned source `upstream/legado/app/src/main/java/io/legado/app/help/JsEncodeUtils.kt` (confirm exact path before audit); upstream `RegexJsExtensions` inheritance; host `LegadoRegexJsReplacementExtensions`, Rhino evaluator and any shared encode/crypto helpers; all direct/indirect production and test callers. Include supporting dependencies only where required to close exact method semantics.
- **Allowed tracked files:** this registration/result overview and the dedicated evidence note `docs/audits/task026fb-jsencodeutils-replacement-abi-ownership.md`. Read-only source/test/Gradle inspection only. No production or test source edits.
- **Acceptance:** exact pinned source SHA and per-declaration/body hashes; complete signature/overload/annotation matrix; caller/receiver and dynamic-dispatch matrix; host implementation/semantic delta matrix; crypto/encoding provider and platform dependency ownership; test coverage mapped to assertions; exact Runtime-facing vs typed HostPort vs App-owned decision; explicit unknown/dynamic-script caveats; deterministic input/output checksums and docs-only diff.
- **Risks to examine:** overload dispatch and JavaScript coercion; byte/string charset and Base64/hex conventions; digest/HMAC algorithm/provider availability; null/empty and malformed input behavior; exception propagation; @Keep/R8 ABI; shared helper state and concurrent invocation; accidentally treating a similarly named normal source-rule bridge as the replacement-only helper.
- **Verification plan:** hash pinned source and host files; inspect all exact declarations/callers/tests; produce static contract tables and checksums; re-read the updated overview and task evidence note. No executable behavior claim without differential runtime tests.
- **Explicit exclusions:** no helper implementation/migration, no behavior fixes, no test changes or test execution, no Gradle/dependency/module/workflow/DB/schema/UI changes, no build/CI/device/live-source execution, no Stage-1 GO or full-compatibility claim.
- **Next action:** perform the registered read-only audit using GitHub source snapshots and the exact pinned submodule SHA; retain all gates unchanged (Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED).

## Evidence and result

## Evidence and result

**Audit status:** completed for static source/API/ownership review only. This does **not** establish Rhino runtime parity or complete Legado compatibility.

### 1. Exact source baseline and immutable identities

- Execution branch: `integration/legado-upstream-runtime`
- Execution HEAD: `ba463927cb29f3a40b716804eca607a35b08df3c` (the task registration was committed from prior HEAD `c321a8f2d04156d5f3d5547701567a4ed765c93f`; this audit starts at the resulting registration commit).
- Pinned submodule gitlink: `upstream/legado -> 330e606c4d57e08adc056ff8ab7a4132c784da9a` (re-read from the current branch tree).
- Upstream `JsEncodeUtils.kt`: Git blob `c75b61650db2abdd64a09d2bd8340ef14c2947b3`, 518 lines / 15,581 UTF-8 bytes, SHA-256 `4213330217d095a55e2a509775e9479780946836bb446b5514e1d9541eff4b0a`.
- Upstream `RegexJsExtensions.kt`: Git blob `b01d0bbc6b606832b390723269e4dbcbb834de69`, 48 lines / 1,081 bytes, SHA-256 `efd8e5025e58b749ac8bf21fb9a31faaaa90d7946c94ccec79fbf8c23d9d8cd6`.
- `RegexJsExtensions` is annotated `@Keep` and implements `JsEncodeUtils` directly. Therefore all 30 inherited declarations (including overloads) are part of the replacement JS object's declared upstream API. The six methods owned by `RegexJsExtensions` itself (log/logType/t2s/s2t/get/put) are outside this task; the t2s/s2t host gap remains recorded in 026FA.

### 2. Full inherited declaration and body hash matrix

Hash rule: SHA-256 over the exact declaration header from the `fun` line through the opening `{`, and separately over the exact balanced method body including its braces. The source-file hash above anchors the complete input. The method matrix is 30 declarations / 30 body hashes.

| # | Pinned line | Declaration descriptor | `@JavascriptInterface` | `@Deprecated` | Header SHA-256 | Body SHA-256 |
|---:|---:|---|:---:|:---:|---|---|
| 1 | 22 | `md5Encode(String): String` | yes | no | `27d12e17d6d27471871d1e7b5b55c7e39babcfe9d2764be26daa3c1ad7ed7512` | `d80063772e97d36a0d02e6421f5fd02c5114c58a39c94a9c60f797c31f779bdf` |
| 2 | 27 | `md5Encode16(String): String` | yes | no | `c5e3457a69a228945fdb1663cbcb43ae2301cdcd8a91d330134ae72e300d9388` | `6f83203dfad7ca58060244a7de88f35d3372001e981ea601580aa7014fe2aecd` |
| 3 | 45 | `createSymmetricCrypto(String, ByteArray?, ByteArray?): SymmetricCrypto` | no | no | `c103805b613ac0639a2adbc0011b4cc76ac41e95f3f2d3dc88667fa0b7455565` | `8676bc6b7230931aaafbf953bb737c5cbf5610243d3a7a2cb7e5ec0789d34548` |
| 4 | 54 | `createSymmetricCrypto(String, ByteArray): SymmetricCrypto` | no | no | `e37df6a86f730f61be60484e50203401be04ceb74866141ca8cdd2a59b0cef64` | `2062f0e729799543101e64aac90bc28f663470afa3bdc4351a5394d301952bdb` |
| 5 | 61 | `createSymmetricCrypto(String, String): SymmetricCrypto` | no | no | `26a3756baad27d667a7846f8ea37b67b8b30af94f5c6c8014d21b8d077a9e2c5` | `2062f0e729799543101e64aac90bc28f663470afa3bdc4351a5394d301952bdb` |
| 6 | 68 | `createSymmetricCrypto(String, String, String?): SymmetricCrypto` | no | no | `679d984ebafde23caf86af78f91af0f1442de0bd6ec006bf6543b70c3d2fbccc` | `9059c7685919878a9c3652ff686cc5613d9d99d1f13a0e0e6860a558c156817c` |
| 7 | 80 | `createAsymmetricCrypto(String): AsymmetricCrypto` | no | no | `d2b4e7aad99640d5bbdb95052d7ed47ada2de7eefed189e5b43e5f727ca00074` | `1874da8204a506d01900f58a177c3ee7cf91d964ccb0b66002e2bac00deefa4f` |
| 8 | 87 | `createSign(String): Sign` | no | no | `9f3ce7770fa1388dfe78969cbf4daba48b958368011481b21c26a438fefa3dae` | `04eb833fa5202d59af943123248173901c4a65f1e67d55e7296176c61c9c9e42` |
| 9 | 106 | `aesDecodeToByteArray(String,String,String,String): ByteArray?` | no | yes | `98f06c0a6ddc80019e76bd44fa88d6b8780dd5730f9e01d3676da0ab7875e503` | `422357d115813dbc394a71ab20df0ab99a090d82907a73a66b86b773966f9def` |
| 10 | 124 | `aesDecodeToString(String,String,String,String): String?` | yes | yes | `68af8c0e23fd5cc1e70ffe50dc967f8874cd27dad95dbb106227e4cc67e496e9` | `4349a30a07546e1e994b956d4b1558bf9b7e1c40566de3166f654febdab3f45f` |
| 11 | 145 | `aesDecodeArgsBase64Str(String,String,String,String,String): String?` | yes | yes | `4873ea0dcd0018c05a079e5f538567910e99da22fe871c24dfc2f0974a2f65c7` | `ba24bb089ad0a7fc1028210945576cb0a252083574d808b7d1960f8f90ac7c1e` |
| 12 | 170 | `aesBase64DecodeToByteArray(String,String,String,String): ByteArray?` | no | yes | `95f2d1acb62def93dd1d42d28634473c67d322c953f145e7e68dc09e10efc134` | `422357d115813dbc394a71ab20df0ab99a090d82907a73a66b86b773966f9def` |
| 13 | 188 | `aesBase64DecodeToString(String,String,String,String): String?` | yes | yes | `abc494ab5589261e3a520ebafafa4c0f39896aa6d92f25242cf067f67bb4c018` | `4349a30a07546e1e994b956d4b1558bf9b7e1c40566de3166f654febdab3f45f` |
| 14 | 205 | `aesEncodeToByteArray(String,String,String,String): ByteArray?` | no | yes | `4ad3e964bc252885b8b88904e649974d4b6cc035161af5e8a4b620a7160d94eb` | `b094f04d3f9b7a68d451a5eb07603bcf00879272b820e47fb9de6efdec9f6e15` |
| 15 | 223 | `aesEncodeToString(String,String,String,String): String?` | yes | yes | `e666804ffb841db3629081aeacf0f92c2ffa7b0fd9f01f784e2bf498f2aac766` | `5ccd270867b21f0b6582877d0ff12aa52707d64a51a37fb19d59f58ddf9f1ddf` |
| 16 | 240 | `aesEncodeToBase64ByteArray(String,String,String,String): ByteArray?` | no | yes | `cbfc1ad19e088ffc4c252cc7a8ef04b5298be1b18852c52ce9a24e566bb5fe51` | `adee1ea0602a0bcf05886e9c8bc0e3fac59287656d863f00b6c7aacceaa728f6` |
| 17 | 258 | `aesEncodeToBase64String(String,String,String,String): String?` | yes | yes | `f063a095116f57697097cfe7fbe1fd3fd569e5160f93a838da200f0e7db14309` | `f35f5e38a818cdb788ac7ecd43301821ea05285413bf102665eb3cb9e688c375` |
| 18 | 280 | `aesEncodeArgsBase64Str(String,String,String,String,String): String?` | yes | yes | `88ddaed2c483ef5c6eb1f2582003322fd63533394d409897b052b2036134e313` | `c7ce2eb5fce8cbc34fda97b10f97e8b8e512a1343adafc1168bf029ce1d0ae17` |
| 19 | 296 | `desDecodeToString(String,String,String,String): String?` | yes | yes | `be00b4b5fc6c3b45805d83891d9c459aafd17ca3bbd788059271dd1a774163ca` | `5ccd270867b21f0b6582877d0ff12aa52707d64a51a37fb19d59f58ddf9f1ddf` |
| 20 | 307 | `desBase64DecodeToString(String,String,String,String): String?` | yes | yes | `8dff83df63aaeb29de8ceb3a5de77e436a02bf1779cbe9fcb083f6c4afe1c306` | `5ccd270867b21f0b6582877d0ff12aa52707d64a51a37fb19d59f58ddf9f1ddf` |
| 21 | 318 | `desEncodeToString(String,String,String,String): String?` | yes | yes | `5f15bccb176df787daa9ccc255de3025e7297d24c52223909c7d1531c147bf74` | `705143c4704cb5be3a017e15f8d00e73b1d112fe5ea4e8c01a3f6a521d46c067` |
| 22 | 329 | `desEncodeToBase64String(String,String,String,String): String?` | yes | yes | `fe91ae23946b351ce052e5b33e41ee79a4b826200062e7060bdb2388ea4bda2c` | `f35f5e38a818cdb788ac7ecd43301821ea05285413bf102665eb3cb9e688c375` |
| 23 | 351 | `tripleDESDecodeStr(String,String,String,String,String): String?` | yes | yes | `28e7f6805f3fed86e29d4bfc32e9dd2eba66adb5b9417d003c5eff90b255d729` | `30aaa36dcddead748cf476668ac4bf62b1488de51af790bf72c7101aa45de5fc` |
| 24 | 376 | `tripleDESDecodeArgsBase64Str(String,String,String,String,String): String?` | yes | yes | `91fb469dad9b2131a91f8da175c3da3bfaf38799886a95b339d2d57f63c14648` | `b814d68ecad04ea4db216d97164267336c71259a3bf9c434ac13ee7d0953bf49` |
| 25 | 406 | `tripleDESEncodeBase64Str(String,String,String,String,String): String?` | yes | yes | `b7ac1b6ddb23f53d26bd448e680214952c25e9e66186ebd876a39f8794c501c6` | `7b4c16813a896a09c0d3a3dfd91381e6e5681853c0502e598ffcc83fb90e8826` |
| 26 | 432 | `tripleDESEncodeArgsBase64Str(String,String,String,String,String): String?` | yes | yes | `adfbc9e9375e326d0ffeb25b0782b48abc23cad6f99eada361ccb8bce6e18818` | `52c3996f73498de2c175b959758ebb65ea4e5eb94d16f29163d997749ba94a32` |
| 27 | 456 | `digestHex(String,String): String` | yes | no | `79171a47ced72c7e1e5e108f8c2d0e012c966d6ffdb136b29500df3fc6b9e4bf` | `e93424a2813a331c48aa6a1ee2d5d5bacd3c3f769f9664d24efb5393ab59420f` |
| 28 | 471 | `digestBase64Str(String,String): String` | yes | no | `af5bfc7c3b299a09c2b9c7becc7e9695633943baa19c6b2a18838e2cd7f8e246` | `98c5940559b773da0ae32b10f1b488cc9269c4313e5e4f78beb07a738b00ebaf` |
| 29 | 488 | `HMacHex(String,String,String): String` | yes | no | `bcde3eb21f40316976bd4ad17569147dbdcc9b2a0e39f609c1efbac4e9538fb3` | `a2de20c9ef04f1edb45ccf201310facf419947127d698c8d85a8ef39153f0eef` |
| 30 | 506 | `HMacBase64(String,String,String): String` | yes | no | `162572503f57a3a12423cea443f440d3df2dc44bbdb54fe644006f70e92b0772` | `df4e85af44aaef37a57849d031009c6852a24fea59daa1333aeb9ebc71fb2f07` |

Counts: 30 declarations; 4 `createSymmetricCrypto` overloads; 20 declarations carry `@JavascriptInterface`; 18 carry `@Deprecated`. The method header/body hashes above are anchored to the pinned source file SHA, not to a host copy.

### 3. Host declaration and binding reconciliation

| Host location | Result |
|---|---|
| `LegadoRegexJsExtensions` injected as `java` by `RhinoLegadoJsReplacementEvaluator.Session` | 10 public methods total: own log/logType/get/put plus six crypto helpers (md5Encode, md5Encode16, digestHex, digestBase64Str, HMacHex, HMacBase64). No `JsEncodeUtils` interface, no crypto factory/returned-object methods, and no t2s/s2t. |
| `RhinoSafeSourceJavaExtensions` injected as `java` by `RhinoSourceScriptRuntime` | All 30 inherited method names/overload shapes are present with matching source-level parameter and return descriptors. This is a different, source-scoped bridge, not the replacement evaluator's object. It also exposes network/cookie/file/source state and other APIs, so injecting it wholesale into replacement scripts would violate the replacement isolation boundary. |
| `AsymmetricCrypto`, `Sign`, `SymmetricCryptoAndroid` | Host crypto return-object classes exist and extend the same Hutool base classes; `RhinoBoundedSymmetricCryptoAndroid` is the source bridge's bounded symmetric implementation. Existence elsewhere in the app does not make these objects reachable from replacement `java`. |

The replacement evaluator's actual binding is explicit: `this["java"] = javaExtensions`, where `javaExtensions = LegadoRegexJsExtensions(ruleName)`. It does not use `RhinoSafeSourceJavaExtensions`. Thus 6/30 inherited methods are partial duplicates in the replacement bridge and 24/30 are absent there:

- Four `createSymmetricCrypto` overloads.
- `createAsymmetricCrypto`, `createSign`.
- Ten AES legacy methods.
- Four DES legacy methods.
- Four 3DES legacy methods.

The six duplicated helpers do not prove equivalent semantics:

- Upstream `md5Encode` delegates to `MD5Utils` → Hutool `DigestUtil` with a thread-local Digester; replacement host uses JCA `MessageDigest` directly.
- Upstream `digestHex` uses Hutool `DigestUtil.digester(algorithm)`; replacement host uses `MessageDigest.getInstance(algorithm)` and UTF-8 bytes. The replacement host does not normalize or explicitly allow-list algorithms. The separate source-script bridge does normalize and allow-list MD5/SHA-1/SHA-256/SHA-384/SHA-512, which is itself a policy difference from the upstream arbitrary provider-backed algorithm argument.
- Upstream `digestBase64Str` and HMAC Base64 use Android `Base64.NO_WRAP`; replacement host uses `java.util.Base64.getEncoder()`. These are expected to agree for ordinary standard padded Base64 output, but no differential test has established edge/provider parity.
- Upstream `HMacHex/HMacBase64` use Hutool `HMac(algorithm, key.toByteArray())`; replacement host uses JCA `Mac.getInstance(algorithm)` and `SecretKeySpec` with explicit UTF-8. Provider aliases, algorithm normalization and error behavior have not been differentially tested.
- Replacement helper digest/HMAC paths do not apply the source bridge's input/key limits. The source bridge limits HMAC key length and input size; the replacement helper currently has no corresponding per-call crypto cap.

### 4. Factory and legacy-wrapper contract findings

- `createSymmetricCrypto` overloads return Hutool `SymmetricCrypto`, instantiated upstream as `SymmetricCryptoAndroid`; null key is allowed for the upstream random-key path, and null/empty IV leaves the default IV unchanged. Host source bridge returns a `RhinoBoundedSymmetricCryptoAndroid` subtype and applies 2 MiB key/IV/input/output bounds.
- `createAsymmetricCrypto` returns custom `AsymmetricCrypto`; `createSign` returns custom `Sign`. Host classes exist, but add bounded input/output/key behavior that is not present in the pinned upstream wrappers.
- Legacy AES/DES/3DES methods are not interchangeable by name alone: they preserve historical implementation quirks. In particular upstream `aesEncodeToString` calls `decryptStr(data)` rather than encrypt; `desEncodeToString` returns `String(encrypt(data))` (raw encrypted bytes interpreted as a String); `aesDecodeArgsBase64Str` Base64-decodes both key and IV; the 3DES *ArgsBase64* methods Base64-decode the key but encode the IV as ordinary UTF-8 bytes. Host source bridge copies these quirks, but the replacement bridge exposes none of these legacy wrappers.
- Upstream `SymmetricCryptoAndroid` decodes a String as hex when `isHex()`, otherwise Base64; methods named *Base64* therefore retain that implementation behavior. Host `SymmetricCryptoAndroid` mirrors the same branch and adds a bounded subclass.
- Supporting pinned classes were inspected: `MD5Utils`, `AsymmetricCrypto`, `Sign`, `SymmetricCryptoAndroid`. Host equivalents were inspected. The project and pinned upstream both declare Hutool 5.8.22 and Bouncy Castle 1.86; dependency version drift is not the present blocker, but the host resource caps and replacement binding gap remain.

### 5. Annotation, keep and Android boundary

- Upstream `RegexJsExtensions` is `@Keep`; host `LegadoRegexJsExtensions` is not. The host app Gradle configuration currently has no explicit `minifyEnabled`/release shrinker configuration, so no present shrinker failure was demonstrated. A future R8/minified build needs an explicit keep/ABI check for reflection-exposed replacement methods and returned crypto classes.
- Upstream `JsEncodeUtils` marks 20/30 declarations with `@JavascriptInterface`; host source-scoped bridge marks the legacy AES/DES/3DES wrappers but omits the upstream annotation on md5/digest/HMAC helpers. These annotations are a WebView bridge concern; the current replacement evaluator is Rhino, not WebView. The missing `@Keep` and missing methods remain relevant to reflective Rhino exposure.
- Runtime ownership: the full method contracts, digest/HMAC behavior, factory overloads and returned crypto-object APIs are Runtime-facing. Android Base64/provider integration and bounded crypto construction belong behind a narrow typed crypto adapter/HostPort; they do not justify exposing the general source bridge's HTTP, Cookie, file or source-state capabilities to replacement JS. Do not substitute the broad `RhinoSafeSourceJavaExtensions` instance as the fix.
- The upstream and host crypto source files are Android/Hutool/JCA coupled. A faithful replacement adapter must preserve method overloads, nullable key/IV, returned object methods, legacy quirks, exception/provider behavior and source per-rule lifecycle, while making any resource limits an explicit documented policy rather than silently claiming exact parity.

### 6. Test/caller coverage map (static inspection only)

- Upstream replacement caller is the `RegexExtensions` replacement path audited in 026FA; dynamic replacement scripts can call inherited public methods on `RegexJsExtensions`. Arbitrary external script usage is not enumerable from repository source alone.
- `RhinoLegadoJsReplacementEvaluatorTest` covers result/book/chapter bindings, per-session variables, timeout/cancellation recovery, script/context limits and class-shutter restrictions. Its only inherited crypto assertion is `md5Encode('abc')`; it has no digest/HMAC, symmetric/asymmetric/sign factory, overload, AES, DES or 3DES assertions.
- `RhinoCryptoCompatibilityTest` exercises the *normal source-script runtime*, not replacement JS: symmetric Base64/hex, AES legacy quirks, DES/3DES, asymmetric/sign factories, selected symmetric overloads and resource bounds. It is annotated for Robolectric API 35 only.
- `RhinoSourceScriptRuntimeTest` has separate source-runtime assertions for MD5, DES and digest/HMAC. These do not execute `LegadoRegexJsExtensions`.
- No differential test compares the pinned upstream `RegexJsExtensions` object to the host replacement `java` object. No API 28 crypto test, compiled replacement ABI test, or R8 test was run or found in the inspected scope.

### 7. Evidence manifest and deterministic checksums

| File | Git blob | SHA-256 | UTF-8 bytes / lines |
|---|---|---|---:|
| Pinned `JsEncodeUtils.kt` | `c75b61650db2abdd64a09d2bd8340ef14c2947b3` | `4213330217d095a55e2a509775e9479780946836bb446b5514e1d9541eff4b0a` | 15581 / 518 |
| Pinned `RegexJsExtensions.kt` | `b01d0bbc6b606832b390723269e4dbcbb834de69` | `efd8e5025e58b749ac8bf21fb9a31faaaa90d7946c94ccec79fbf8c23d9d8cd6` | 1081 / 48 |
| Pinned `MD5Utils.kt` | `261626aa8fef5295d0070c4e9b4b83028d9d7aab` | `0024dda5817bf7500aca1991846b0d7e2f632aa584b06a6faf8b53583586520d` | 768 / 35 |
| Pinned `AsymmetricCrypto.kt` | `2d9724f8ccdc0c480c2556fb0b7129d7cda2d5c8` | `967bf4e8489a3495fac8d4db43a781c0bd65b82ef81765f1d35602636891363e` | 3083 / 87 |
| Pinned `Sign.kt` | `8c671d920acf1275c4a1049dd4184a7cf44748ce` | `e931d96f245d10b5efce3f3f2fcf609f4720eb22272019c78a43bbef64fc7d71` | 678 / 27 |
| Pinned `SymmetricCryptoAndroid.kt` | `c98eb68d4f067edc5221c800cfb8701fd8a1f77b` | `7931f52d94435f9fdca29b6a060f668a51341890422ba49847d412295d9f2db7` | 1318 / 48 |
| Host replacement evaluator | `bc20e8b378ce65c8455b6d2763c881c66979dc47` | `157abd4e97734f02b7cb39c524e86bf1a3c938132f0848625beb747c8cffa54b` | 6296 / 152 |
| Host source-script bridge | `6a00e649895c4c1d223b768c6b288632ec033de9` | `c4f84d403d877c283b1ec57d015bef243e6090332491669f43dde9ea97f5004b` | 96197 / 2181 |
| Host `AsymmetricCrypto.kt` | `72e0c07ab089f3c08b5183d537548edfea77507f` | `63fc266f5cfc968c8f688a7143920de2ee8a4b2fa08851663005e56b9d4906f3` | 4144 / 101 |
| Host `Sign.kt` | `2180ed91a6948ed6b2cd0cba260828edf245ee85` | `72a8c86a4b6a6f703527627042aea03420d807d57d1a34543530c20f4af2eefa` | 1562 / 43 |
| Host `SymmetricCryptoAndroid.kt` | `6770d94f9e9dad2cb072b878fa443831e8a87020` | `8b15c644c421bde33d8a38f0a0a3ce8aaad75bc441b241a38a84be9ae78b6b4b` | 1153 / 25 |
| Host bounded symmetric adapter | `978131cbea54325271c20c7d8c50a53d7fbe9c73` | `e245635832506a6fca2436e355f2c7963092ad7c0821cdd71c48f60a678f90e7` | 2575 / 71 |
| Host crypto bounds | `f840ffaeeafe744f6456db68a98f78cc683c3ef5` | `d5a4da57589cfe4e7f1bb18226a57b9c8066803ec9f5d176a4988395fda6b746` | 1691 / 51 |
| Replacement evaluator tests | `e238315418a1a54407047148654eb5d9ed9b0a1c` | `8aacfb987f9d3fa6a3786aa5e9cb5594e181d252dee8d34e39381c21fe765de7` | 5319 / 148 |
| Crypto compatibility tests | `b77557a1ed86dc6419f047b467a453dbb7c7d2a2` | `6f8115779f9214fb77ea826cd09f5b8e994124846316a16484774b74ae8252f7` | 16722 / 254 |
| Source runtime tests | `803831e73835409155629a3255776cc3c808a8cf` | `6d87469af5d5831adfe26da8a0ea864f4e8c22e50b03e69a153d3974b55d5c73` | 112462 / 2541 |

- Canonical input-manifest table SHA-256 (16 file rows, exact Markdown table including header and newline): `4ea6d1b475234925df8482335004290163998de570361165c30eca3c0fe45d4f`.
- Canonical 30-row declaration/header/body matrix SHA-256 (exact Markdown table including header and newline): `3bdc32f0dbe0999d439ecb22cd5e2c6e1bf493eb3e706571ae75e156d0ca59af`.
- No temporary evidence files were written because this audit used GitHub snapshots only; the immutable source hashes and these two canonical table checksums make the input/output evidence reproducible.

### 8. Verification and conclusion

- Performed: source/tree reads, exact pinned SHA verification, 30 declaration/overload inventory, source-vs-host static comparison, caller/test mapping and deterministic SHA-256 calculations.
- Not performed: runtime/differential tests, Gradle tests, build, GitHub Actions, device/API 28/35 execution, live-source/network checks, APK inspection.
- Tracked changes allowed by preregistration: this evidence note and the third-category overview only. No application/test/Gradle/dependency/module/workflow/schema/UI changes.
- **Task 026FB conclusion:** accepted for static ABI/ownership audit only. The replacement helper remains incomplete (24 inherited declarations absent; six partial duplicates); full behavior parity is NOT established.
- **Gates unchanged:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- **Next action:** separately preregister the replacement-only crypto/helper ABI implementation and differential-test task; do not expand the current audit into a source edit.
