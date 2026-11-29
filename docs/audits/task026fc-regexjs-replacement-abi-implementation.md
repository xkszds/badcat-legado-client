# Task 026FC — full replacement RegexJsExtensions ABI implementation and compatibility tests

## Status

**SCOPED COMPLETE / ACCEPTED** (2026-11-29, exact final verification SHA `0b908512268602b78878527d994df4399fff143b`). The revised replacement-Rhino suite, Android API28/API35 instrumentation, Android Debug workflow, Room/model probe and supporting SlotMap compatibility PoC all passed; the typed-null ByteArray limitation and host deltas remain explicitly disclosed below. This acceptance is only for Task 026FC's registered replacement ABI and bounded-behavior scope, not full Legado compatibility or any higher gate.

## Immutable baseline

- Start HEAD: `d582675c5ae35928fe05114e8360c85f61f07004`
- Branch: `integration/legado-upstream-runtime` (never write to `main`)
- Pinned Legado submodule gitlink: `upstream/legado -> 330e606c4d57e08adc056ff8ab7a4132c784da9a`
- Upstream `JsEncodeUtils.kt`: blob `c75b61650db2abdd64a09d2bd8340ef14c2947b3`, SHA-256 `4213330217d095a55e2a509775e9479780946836bb446b5514e1d9541eff4b0a`
- Upstream `RegexJsExtensions.kt`: blob `b01d0bbc6b606832b390723269e4dbcbb834de69`, SHA-256 `efd8e5025e58b749ac8bf21fb9a31faaaa90d7946c94ccec79fbf8c23d9d8cd6`
- Upstream `MD5Utils.kt`: blob `261626aa8fef5295d0070c4e9b4b83028d9d7aab`; exact SHA-256 is recorded in 026FB evidence.
- Host evaluator: `app/src/main/java/app/badcat/client/runtime/RhinoLegadoJsReplacementEvaluator.kt` blob `bc20e8b378ce65c8455b6d2763c881c66979dc47`.
- Host normal source bridge: `app/src/main/java/app/badcat/client/runtime/RhinoSafeSourceJavaExtensions.kt` blob `6a00e649895c4c1d223b768c6b288632ec033de9`; reference only, never inject this broad object into replacement scripts.
- Existing host crypto classes: `SymmetricCryptoAndroid` blob `6770d94f9e9dad2cb072b878fa443831e8a87020`, `AsymmetricCrypto` blob `72e0c07ab089f3c08b5183d537548edfea77507f`, `Sign` blob `2180ed91a6948ed6b2cd0cba260828edf245ee85`, `RhinoBoundedSymmetricCryptoAndroid` blob `978131cbea54325271c20c7d8c50a53d7fbe9c73`, bounds blob `f840ffaeeafe744f6456db68a98f78cc683c3ef5`.
- Existing replacement tests: `RhinoLegadoJsReplacementEvaluatorTest.kt` blob `e238315418a1a54407047148654eb5d9ed9b0a1c`; source-runtime-only crypto tests: `RhinoCryptoCompatibilityTest.kt` blob `b77557a1ed86dc6419f047b467a453dbb7c7d2a2`.

## Trigger and dependency

- Task 026FA established the upstream replacement object has six own methods: `log`, `logType`, `t2s`, `s2t`, `get`, `put`. The current host replacement object has only `log`, `logType`, `get`, `put`; t2s/s2t are missing.
- Task 026FB reconciled all 30 inherited `JsEncodeUtils` declarations/overloads. The replacement helper currently has only six partial crypto duplicates and lacks 24 inherited methods. The normal source-script bridge has a wider API but also HTTP/Cookie/file/source-state access and is expressly not a safe replacement binding.
- This task implements the complete replacement helper's declared 36-method surface (six own methods + 30 inherited declarations) without broadening the replacement sandbox.

## Exact implementation scope

1. Add the pinned upstream `io.legado.app.help.JsEncodeUtils` interface as the authoritative method contract, preserving all 30 declarations, overloads, annotations, default bodies, legacy AES/DES/3DES quirks and Hutool/Android Base64 behavior. Verify the added source content hash against the pinned blob.
2. Add pinned upstream `io.legado.app.utils.MD5Utils` if absent, preserving its thread-local Hutool Digester implementation and nullable-string contract; verify its source hash.
3. Update `LegadoRegexJsExtensions` to implement that interface and expose all six upstream-owned methods. Keep its existing replacement-only logging/state behavior, add pinned-compatible t2s/s2t through the already audited `LegadoChineseConversion` and Quick Transfer converter, and add `@Keep` so reflective Rhino ABI is not stripped. Align per-instance state to upstream `RuleData`'s in-memory map semantics; state remains scoped to the replacement helper/session and must not leak across rules.
4. Keep the `java` binding replacement-specific. Do not expose `RhinoSafeSourceJavaExtensions`, HTTP, Cookie, filesystem, source state, Android Context, WebView or arbitrary reflection.
5. Do not alter upstream pin, Gradle dependency versions, existing crypto class resource limits, product minSdk 28, source-runtime bridge, UI, DB/schema, or runtime caller migration.

## Callers, ownership and compatibility risks

- Production receiver is the `java` object assigned by `RhinoLegadoJsReplacementEvaluator.Session`; it is created once per replacement session/invocation and reused across match evaluations. The direct upstream replacement caller and nullable chapter/book paths are recorded in 026FA.
- All 30 inherited methods are Runtime-facing JS ABI. The interface's crypto factories return Hutool/Legado objects; Android Base64/provider and crypto construction are host implementation dependencies.
- Host `SymmetricCryptoAndroid` mirrors pinned upstream decoding/encoding behavior. Host `AsymmetricCrypto` and `Sign` additionally enforce 2 MiB input/output/key bounds. Preserve these existing security bounds and explicitly test/document them as a host policy; they mean oversized-input behavior is not byte-for-byte upstream parity and must remain a disclosed compatibility delta. Do not call full compatibility established.
- The current replacement helper uses `ConcurrentHashMap`; upstream RuleData uses an in-memory HashMap for this replacement helper. Check the exact RuleData implementation and session concurrency before changing the map; do not introduce a concurrency regression.
- JavaScript overload selection, Rhino conversion of strings/byte arrays, nullable symmetric key/IV, return-object method dispatch, Android API 28 crypto providers, Hutool algorithm aliases, Base64 padding/wrapping, exception propagation, legacy wrapper quirks, @Keep/R8 and per-session state are explicit risks.
- Existing `RhinoCryptoCompatibilityTest` exercises only the normal source-script bridge and cannot be counted as replacement-helper coverage. Existing replacement tests cover only MD5 among inherited helpers.

## Allowed tracked files

- Add `app/src/main/java/io/legado/app/help/JsEncodeUtils.kt` (exact pinned source).
- Add `app/src/main/java/io/legado/app/utils/MD5Utils.kt` (exact pinned source, only if current tree still lacks it).
- Modify `app/src/main/java/app/badcat/client/runtime/RhinoLegadoJsReplacementEvaluator.kt`.
- Modify `app/src/test/kotlin/app/badcat/client/runtime/RhinoLegadoJsReplacementEvaluatorTest.kt`.
- Add `app/src/test/kotlin/app/badcat/client/runtime/LegadoRegexJsExtensionsCompatibilityTest.kt`.
- Update this registration/result note and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- No other tracked paths without a preregistration amendment.

## Required tests and verification

- Compile-time/reflection ABI inventory: all 30 inherited method names, four symmetric factory overloads, nullable key/IV signature, 20 `@JavascriptInterface` annotations, 18 deprecation annotations, all six own methods, and `@Keep`.
- Rhino-level tests through the actual replacement evaluator (not the source-script runtime): MD5/digest/HMAC vectors; t2s/s2t; AES/DES/3DES legacy decode/encode quirks; all four symmetric factory overloads including null/random key and byte-array/string paths; asymmetric and sign factories/returned-object dispatch; variables retained across match evaluations and isolated across sessions.
- API 28 and API 35 Robolectric coverage for crypto provider and returned-object behavior. Include null/empty, malformed Base64/hex, invalid transformation/algorithm, key/IV and exception cases where supported by the pinned contract. Test the existing 2 MiB asymmetric/sign host bound as an explicit divergence.
- Focused `:app:testDebugUnitTest` and full `:app:testDebugUnitTest`; run the Android Debug CI workflow on the exact final commit. Inspect exact run/job/HEAD, JUnit XML, build outputs and APK hashes; do not infer success from workflow dispatch.
- Re-read the pinned source copy, all changed files and complete diff after implementation. Static ABI parity, runtime tests and host policy deltas must be reported separately.

## Acceptance / exit criteria

- All 30 pinned declarations are reachable from the replacement `java` object, with correct overloads/annotations and tested Rhino dispatch; six own methods are also present.
- The added `JsEncodeUtils.kt` and `MD5Utils.kt` are exact pinned source copies (or any necessary deviation is separately registered and explicitly justified).
- All legacy helper quirks and ordinary-size crypto behavior pass replacement-specific tests on API 28 and 35; per-session state and source isolation regressions pass.
- Full test workflow passes on the exact final SHA and artifacts are inspected.
- Any known delta (including the host 2 MiB AsymmetricCrypto/Sign caps, log sink, or conversion dependency behavior) remains explicit. This task may be accepted for replacement ABI implementation and tested bounded behavior only; it cannot close full pinned Legado compatibility or any higher gate while deltas remain.

## Explicit exclusions

No broad source-script bridge injection; no source/runtime caller migration; no changes to regex matching, Matcher replacement, timeout/cancellation/crash behavior; no changes to existing crypto wrapper bounds; no dependency/module/workflow/minSdk changes; no UI, database, schema, persistence, live-source or release work; no Stage-1 GO or Task 027 unblock.

## Start condition

This registration is committed and re-read before any source/test edit. If exact upstream source inspection or the local API surface contradicts this scope, amend the registration and reread it before editing.


## Implementation checkpoint

- Production implementation commit: `6fd7490a50f0770b56f8b728700c0a58195440e9` (parent `d48acf6feaddf79abc2b93e64fd74a21c0d1b021`). Test-fixture correction commits: `9f6721df09df89f3ad833865b18a6917a52e36a0` and `78de2bba90c58bfd4d647ac89be8b5c7689d64db` (final code SHA).
- `JsEncodeUtils.kt` and `MD5Utils.kt` were added as exact pinned source copies. Their Git blob IDs are respectively `c75b61650db2abdd64a09d2bd8340ef14c2947b3` and `261626aa8fef5295d0070c4e9b4b83028d9d7aab`.
- `LegadoRegexJsExtensions` implements the full 30-method inherited interface plus its six own methods (`log`, `logType`, `t2s`, `s2t`, `get`, `put`), is `@Keep`, and remains the only replacement `java` binding. No normal source-script bridge is injected.
- Existing `RhinoLegadoJsReplacementEvaluatorTest` covers helper state across evaluations and isolation across sessions; the new `LegadoRegexJsExtensionsCompatibilityTest` covers the inherited signatures/overloads, runtime `@JavascriptInterface`, Rhino digest/HMAC/Chinese conversion, crypto factories/returned objects, AES/DES/3DES legacy behavior and explicit asymmetric/sign bounds.
- Known host deltas remain: asymmetric/sign wrappers enforce 2 MiB limits; logging uses Android Log rather than upstream AppLog; `t2s/s2t` use the audited host conversion implementations. The source contract's 18 Kotlin `@Deprecated` annotations are preserved by the exact pinned source copy; they are not counted as runtime Java `Deprecated` annotations.


## CI attempt 1 — failure diagnosis and in-scope test correction

- Android Debug run `46203226239`, job `141159933658`, exact SHA `6fd7490a50f0770b56f8b728700c0a58195440e9`. `:app:compileDebugKotlin` and `:app:compileDebugUnitTestKotlin` succeeded; third-category `:app:testDebugUnitTest -PbadcatThirdCategoryTestProfile=true` executed 347 tests: 339 passed, 8 failed.
- Four failures were in the new compatibility test, repeated under API 28 and API 35: reflection on `JsEncodeUtils.declaredMethods` observed 60 JVM declarations rather than 30 source-level ABI declarations because Kotlin/JVM compatibility/synthetic bridge declarations are also reflected; the inventory assertion must filter synthetic/bridge methods and de-duplicate exact name+parameter signatures. The MD5-16 expected fixture was incorrect: pinned upstream `MD5Utils.md5Encode16` returns substring(8,24), so `abc` yields `3cd24fb0d6963f7d`, not `900150983cd24fb0`.
- The remaining four failures were existing `BadcatReadingStateRepositoryTest` cases and failed inside Robolectric `MavenArtifactFetcher.java:129` with `HttpURLConnection` IOExceptions. This is a dependency/artifact-fetch failure, not evidence of a reading-state assertion regression; it remains separately pending retry/diagnosis.
- The new factory-overload/random-key, RSA/sign returned-object, AES, DES and 3DES legacy tests passed on both configured SDKs. The replacement Rhino crypto/Chinese test failed only at the incorrect MD5-16 expected field; the full expected/actual comparison is in the uploaded `badcat-unit-test-reports` artifact (ID `15286299501`).
- In-scope correction: filter synthetic/bridge declarations and compare unique API signatures; correct MD5-16 expected vector to the pinned upstream substring result. No production behavior change is indicated by this attempt. Re-run all tests on the next exact source SHA.


## CI attempt 2 — remaining deprecation-reflection fixture failure

- Android Debug run `46203967929`, job `141162250780`, exact source SHA `9f6721df09df89f3ad833865b18a6917a52e36a0`. Production and test Kotlin compilation succeeded; the third-category test profile executed 347 tests with 345 passing and 2 failing.
- Both failures are the same API-28/API-35 duplicate in `LegadoRegexJsExtensionsCompatibilityTest.replacementHelperImplementsAllPinnedInheritedMethodsAndOwnAbi`, at the assertion expecting 18 runtime-visible `java.lang.Deprecated` annotations. The pinned source contains 18 Kotlin `@Deprecated` source annotations (verified at source lines 102, 119, 140, 166, 183, 201, 218, 236, 253, 275, 291, 302, 313, 324, 346, 371, 401, 427); Kotlin's `kotlin.Deprecated` annotation is not a runtime `java.lang.Deprecated` reflection contract, so this test checks the wrong representation.
- The 30 inherited unique method signatures, four symmetric factories, 20 runtime `@JavascriptInterface` annotations and six own methods passed. The Rhino behavior, crypto factory/return-object, AES/DES/3DES, RSA/sign and host bound tests also passed in this run; only the duplicated deprecation reflection assertion failed.
- Corrective action: remove the invalid runtime reflection count. Keep the 18 deprecation annotations verified by the exact pinned source-copy blob SHA and source audit matrix; retain runtime reflection checks for `@JavascriptInterface`, method signatures and own methods. This is a test-only correction, no production change indicated.
- Other workflow checks and artifacts are still being inspected; this run is not a passing full workflow and Task 026FC remains in progress.


## CI attempt 3 — unit and packaging verification pass; Rhino dispatch coverage still open

- Final code SHA: `78de2bba90c58bfd4d647ac89be8b5c7689d64db`; branch `integration/legado-upstream-runtime`; pinned submodule gitlink rechecked as `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Android Debug workflow `46204479037`, job `141163873890`: **completed success**, all 53 steps succeeded. The exact third-category app unit profile `:app:testDebugUnitTest -PbadcatThirdCategoryTestProfile=true` executed 347 tests with 0 failures, 0 errors, 0 skipped; the replacement compatibility test contributed 12/12 passing cases across API 28 and API 35. The separate `:legado-runtime:testDebugUnitTest` reports 24/24 passed in the same workflow artifact set.
- API 28 connected instrumentation: 5/5 tests passed (pinned RuleAnalyzer packaging/callability, three WebView cookie invalidation cases, real-provider overload observation). API 35 connected instrumentation: 5/5 passed. Both API levels' WebView provider reports record successful String/number/null/undefined cases. Android Debug build and APK DEX verification both succeeded.
- Separate exact-head workflows: pinned upstream Room/model persistence contract run `46204479111` completed success; HtmlUnit SlotMap API 28 compatibility source PoC run `46204478987` completed success.
- Live checks in the Android workflow completed successfully: Nyasama endpoint smoke, public Legado source repository probe, Bixiange search -> detail -> paginated TOC -> chapter content, and Pinshuzhai search -> detail -> TOC -> chapter content. These are point-in-time live source observations, not a universal compatibility proof.
- APK artifact `badcat-legado-debug` (artifact ID `15286974311`) contains `app-debug.apk`, 32,024,793 bytes; inspected SHA-256: `53f83eb0bc10a1bc0f1ece4ab0c2c86ee4135d25b6cf9cd6bd4a65355f604d79`. DEX class-definition artifact `15287033404` confirms `io.legado.app.help.JsEncodeUtils` has 30 unique source methods, `LegadoRegexJsExtensions` has 36 API methods plus its constructor, and authentic `io.legado.app.model.analyzeRule.RuleAnalyzer` is defined in the APK. The APK Analyzer packaging/instrumentation proof passed on API 28 and API 35.
- JUnit artifacts: `badcat-unit-test-reports` ID `15287152678`; retry/summary bundle ID `15286839760`. The latter's `junit-summary.json` records 347 tests, 0 failures, 0 errors, 0 skipped; the new compatibility suite XML records 12 tests, all passing.
- **Acceptance status:** NOT ACCEPTED pending the Rhino-dispatch test gap recorded below. CI/build/instrumentation and direct-helper tests passed, but those results do not satisfy the registered requirement that all factory overloads and AES/DES/3DES/asymmetric/sign helper paths be exercised through the actual replacement Rhino evaluator. Physical-device validation was not performed; connected CI emulators were used.
- Gates remain unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED. No final/release APK claim.


## Post-run self-review correction — Rhino-level dispatch coverage is incomplete (2026-11-29)

- The final source review of `LegadoRegexJsExtensionsCompatibilityTest.kt` found that only MD5/digest/HMAC/Chinese conversion and one symmetric returned-object path run through `RhinoLegadoJsReplacementEvaluator.Session` (test lines 92–131). The four factory overloads, AES/DES/3DES wrappers and RSA/sign factories are exercised by direct Kotlin calls on `LegadoRegexJsExtensions` (lines 133–279), not by Rhino scripts.
- This does **not** meet the registered Required tests and Acceptance criteria, which explicitly require Rhino-level dispatch for all four factory overloads, nullable/random key paths, AES/DES/3DES quirks, asymmetric/sign returned-object dispatch and overload resolution. Reflection/DEX inventory proves the methods exist but does not prove Rhino selects/invokes the intended overloads.
- The CI results remain valid for what they tested: 347/347 third-category app unit tests, 24/24 Runtime module tests, 12/12 current compatibility cases, API28/API35 connected instrumentation, APK build/DEX and point-in-time live source flows. They are not revoked; they simply do not close the missing Rhino-dispatch acceptance item.
- The current production implementation is unchanged. Task 026FC remains **in_progress / NOT ACCEPTED** until tests invoke the missing methods through the actual replacement evaluator and pass on API28/API35, then a new exact-SHA Android Debug workflow and artifact inspection are completed.
- Remaining in-scope correction: extend the existing compatibility test file only (already allowed) with replacement-session scripts covering the inherited crypto wrapper calls, all four factory overloads (including byte-array forms and null/random keys where Rhino can represent them), returned asymmetric/sign object methods, and JavaScript overload selection. Preserve the direct Kotlin tests as lower-level helper tests. If a pinned API cannot be represented by the current Rhino bindings, record exact evidence and amend acceptance only after a source-backed contract decision; do not silently count direct calls as Rhino coverage.


## Scope amendment — Rhino cannot express a typed-null ByteArray overload (2026-11-29)

- Evidence is from the actual replacement Rhino evaluator. On exact Badcat SHA 6d911f429f96dc0ba42a316a59a4085e30b584d3, Android Debug run 46210253232 (JUnit artifact 15289792987), the Rhino expression java.getClass() evaluates to null; the attempted .getMethods() call fails with TypeError: Cannot call method getMethods of null. On exact SHA d9e0f70a1b6597e5b30bf80654201eaa003d6699, run 46211173754 (JUnit artifact 15290355789), Packages.app.badcat.client.runtime.LegadoRegexJsExtensions.class is rejected because Rhino exposes no public instance field/method named class. Earlier direct dispatch attempts with null arguments also demonstrate null/null ambiguity, while routing null through the String overload reaches upstream key.encodeToByteArray() and fails; this is not a valid random-key test.
- These observations show that the current sandboxed Rhino bindings do not expose a supported route to obtain a typed Java null for the nullable ByteArray? overload or Java reflection metadata for the injected helper. Do not work around this by changing production crypto code or injecting a broad bridge.
- Amended acceptance boundary: exercise all four representable symmetric factory overloads through the replacement Rhino script: (String, byte[], byte[]), (String, byte[]), (String, String), and (String, String, String?), with non-null values appropriate to each signature. Keep a separate Rhino assertion that an untyped null/null call remains ambiguous. Verify nullable/random-key behavior for the exact (String, ByteArray?, ByteArray?) overload through the existing direct Kotlin test using explicit null as ByteArray?; do not label this one path Rhino-covered. All AES/DES/3DES wrappers and RSA/Sign factory/returned-object calls must still pass through Rhino. This is an evidence-based representation boundary, not a production behavior waiver or a claim of full upstream Rhino parity.
- Task remains in_progress / NOT ACCEPTED until the revised Rhino suite passes on API28/API35, full exact-SHA CI and artifacts are inspected, and this amendment is re-read. All global gates remain unchanged.


## Final exact-SHA verification — scoped Task 026FC accepted (2026-11-29)

- **Final Badcat SHA:** `0b908512268602b78878527d994df4399fff143b`; branch `integration/legado-upstream-runtime`; pinned Legado gitlink `330e606c4d57e08adc056ff8ab7a4132c784da9a`. The final source delta from the prior test iteration is confined to the registered compatibility test: DES raw Java String length is explicitly queried with `length()` so Rhino/Java interop is checked correctly; no production crypto code changed.
- **Replacement Rhino coverage:** `LegadoRegexJsExtensionsCompatibilityTest` is 18/18 pass. The suite runs all four representable factory overloads through the actual replacement Rhino evaluator; untyped null/null remains explicitly asserted ambiguous. AES/DES/3DES legacy wrappers, returned symmetric objects, RSA encrypt/decrypt, Sign sign/verify and the digest/HMAC/Chinese helpers execute through the replacement session. The nullable random-key overload `(String, ByteArray?, ByteArray?)` is verified separately by the direct Kotlin strong-type test with explicit nullable ByteArray, and is not claimed as Rhino-covered because the sandboxed Rhino binding cannot express typed null for that overload. The test also retains malformed argument/error checks and source ABI/reflection checks.
- **Android Debug CI:** run `46212831907`, job `141190145513`, exact SHA above, workflow SUCCESS, 53/53 steps success, no failed or skipped steps. Third-category profile summary: 41 suites / 353 tests / 0 failures / 0 errors / 0 skipped (341 app tests plus 12 module contract tests). The uploaded aggregate unit report artifact `15290851954` contains 44 suites / 377 tests / 0 failures / 0 errors / 0 skipped, including the separate 24-test Runtime module suites. Compatibility suite XML: 18/18 pass.
- **API instrumentation:** API28 artifact `15290696177` and API35 artifact `15291061396`; each contains 5/5 tests, zero failures/errors/skips, including authentic pinned RuleAnalyzer packaging/callability, WebView cookie semantics and provider overload observation. Debug APK artifact `15291051579` contains `app-debug.apk` (32,024,793 bytes; SHA-256 `008577f2c8cfaee05ba1626df091763b34be413d321a0d2996419ef334db280b`). DEX artifact `15290757280` and APK packaging steps succeeded. This is a Debug verification APK, not a release APK.
- **Room/model supporting probe:** run `46212831892`, exact same Badcat SHA, SUCCESS; API35 instrumentation 3/3 pass for SQL/Kotlin/DAO default differences, chapter big-variable file threshold/object recreation/deletion, and composite identity/unique-index REPLACE semantics. Artifact `15290786427`, ZIP SHA-256 `1b9e17128624c91dd8478b0397626a5c52d69c64cceda7a4f886d00a75b8cffa`.
- **HtmlUnit SlotMap supporting PoC:** run `46212831927`, exact same Badcat SHA, SUCCESS. Artifact `15291215820`, ZIP SHA-256 `4d965bbd9ebe524bfb0d3165829a3be6ba7b3cdfebaf2cf21fba92437163422a`. Source patch tests and rebuilt patched artifact pass; original pinned jar reproduces the Android API28/API35 VarHandle/private-lookup verifier/runtime failure (2/3 tests fail, ordinary Rhino scope test passes), while the patched artifact passes 3/3 on both API28 and API35. This is an isolated PoC using an ephemeral rebuilt artifact; it does not mean the production pinned dependency was changed in this task.
- **Acceptance:** Task 026FC is accepted for its registered replacement ABI implementation and tested bounded behavior. Explicit residual differences remain: host AsymmetricCrypto/Sign 2 MiB limits, Android Log vs upstream AppLog sink, host t2s/s2t converter implementation, and Rhino's inability to represent typed-null ByteArray overload dispatch. No full pinned Legado compatibility claim; no Release/R8 or physical-device validation.
- **Global gates unchanged:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED. No final/release APK claim.
